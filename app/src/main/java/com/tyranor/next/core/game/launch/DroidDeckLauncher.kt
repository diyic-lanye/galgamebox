package com.tyranor.next.core.game.launch

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.tyranor.next.core.engine.EngineType
import com.tyranor.next.core.game.model.GamePathUtils
import com.tyranor.next.core.game.model.ScanGame
import java.io.File
import java.util.Locale

/**
 * DroidDeck（SteamOS/Proton 兼容层）的可选手动路由：启动时把游戏交给 DroidDeck。
 *
 * 公开的启动协议只有 Steam 游戏：`FrontEndActivity` 的 `LAUNCH_GAME` 接收 `app_id`（Steam AppID）
 * 与 `game_source=STEAM`。因此能识别到 Steam AppID（根目录 `steam_appid.txt`、`steam_settings/`、
 * `steam_emu.ini`）时直接启动对应游戏；否则只能打开 DroidDeck 主界面，由用户在其库中启动。
 * 不读写游戏目录、不接触 DroidDeck 数据；DroidDeck 的存档与运行状态由它自己管理。
 */
object DroidDeckLauncher {

    const val PACKAGE = "com.droiddeck.launcher"
    private const val FRONT_END_ACTIVITY = "com.droiddeck.launcher.FrontEndActivity"
    private const val ACTION_LAUNCH_GAME = "com.droiddeck.launcher.LAUNCH_GAME"
    private const val EXTRA_APP_ID = "app_id"
    private const val EXTRA_GAME_SOURCE = "game_source"
    private const val GAME_SOURCE_STEAM = "STEAM"

    /** 安装状态；Android 11+ 需要应用清单里声明对应 `<queries><package>`。 */
    fun isInstalled(context: Context): Boolean = try {
        context.packageManager.getPackageInfo(PACKAGE, 0) != null
    } catch (_: PackageManager.NameNotFoundException) {
        false
    } catch (_: RuntimeException) {
        false
    }

    /** 可交给 DroidDeck/SteamOS 的 Windows 游戏引擎家族；安卓应用/主机模拟器不提供该入口。 */
    fun supports(engine: EngineType): Boolean = when (engine) {
        EngineType.PC,
        EngineType.KIRIKIRI,
        EngineType.KIRIKIRI_WINLATOR,
        EngineType.UNITY,
        EngineType.CATSYSTEM2,
        EngineType.ETHORNELL,
        EngineType.CMVS,
        EngineType.SOFTPAL,
        EngineType.ONS,
        EngineType.SIGLUS,
        EngineType.FVP,
        EngineType.YURIS,
        EngineType.SYSTEMNNN,
        -> true
        else -> false
    }

    sealed interface Outcome {
        /** DroidDeck 已被拉起；[appId] 非空表示按 Steam AppID 直接启动，否则只是打开了 DroidDeck。 */
        data class Started(val appId: Int?) : Outcome
        data object NotInstalled : Outcome
        data class Failed(val cause: Throwable? = null) : Outcome
    }

    /** 启动 DroidDeck；优先按可识别的 Steam AppID 直达，否则打开 DroidDeck 主界面。 */
    fun launch(context: Context, game: ScanGame): Outcome {
        if (!isInstalled(context)) return Outcome.NotInstalled
        val appId = detectSteamAppId(context, game)
        val intent = if (appId != null) {
            Intent(ACTION_LAUNCH_GAME)
                .setClassName(PACKAGE, FRONT_END_ACTIVITY)
                .putExtra(EXTRA_APP_ID, appId)
                .putExtra(EXTRA_GAME_SOURCE, GAME_SOURCE_STEAM)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            (context.packageManager.getLaunchIntentForPackage(PACKAGE) ?: return Outcome.Failed())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            Outcome.Started(appId)
        } catch (failure: ActivityNotFoundException) {
            Outcome.Failed(failure)
        } catch (failure: SecurityException) {
            Outcome.Failed(failure)
        } catch (failure: RuntimeException) {
            Outcome.Failed(failure)
        }
    }

    /**
     * 从游戏目录读取 Steam AppID（只读、有大小上限）：`steam_appid.txt`、`steam_settings/steam_appid.txt`、
     * `steam_emu.ini` 的 `AppId=`。读不到返回 null（此时只打开 DroidDeck）。
     */
    fun detectSteamAppId(context: Context, game: ScanGame): Int? = detectSteamAppId(launchGameDir(context, game), game.launchFile)

    /** 供测试与复用：在已解析的目录里找。 */
    internal fun detectSteamAppId(dir: File?, launchFile: String? = null): Int? {
        if (dir == null) return null
        val root = dir.takeIf { it.isDirectory } ?: return null
        val candidates = listOf(
            File(root, "steam_appid.txt"),
            File(root, "steam_settings/steam_appid.txt"),
            File(root, "steam_emu.ini"),
        )
        for (file in candidates) {
            val text = readSmallText(file) ?: continue
            parseSteamAppId(text)?.let { return it }
        }
        // 启动文件在子目录时，DroidDeck 也常把 appid 放在同一目录（只多查一层）
        launchFile?.substringBeforeLast('/', missingDelimiterValue = "")?.takeIf { it.isNotBlank() }?.let { sub ->
            val subdir = File(root, sub)
            if (subdir.isDirectory) {
                for (name in listOf("steam_appid.txt", "steam_settings/steam_appid.txt", "steam_emu.ini")) {
                    parseSteamAppId(readSmallText(File(subdir, name)) ?: continue)?.let { return it }
                }
            }
        }
        return null
    }

    /** 只读取小文件，避免把大二进制当配置读进内存。 */
    private fun readSmallText(file: File): String? {
        if (!file.isFile) return null
        if (file.length() !in 1..MAX_CONFIG_BYTES) return null
        return runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
    }

    /** `steam_appid.txt` 的纯数字，或 `steam_emu.ini` 的 `AppId=123`。 */
    internal fun parseSteamAppId(text: String?): Int? {
        if (text.isNullOrBlank()) return null
        val cleaned = text.replace("\uFEFF", "").trim()
        val assignment = Regex("""(?im)(?:^|[;\s])(?:appid|app_id)\s*=\s*(\d{1,10})""").find(cleaned)
        val digits = assignment?.groupValues?.get(1)
            ?: Regex("""^\s*(\d{1,10})\s*$""").find(cleaned)?.groupValues?.get(1)
            ?: return null
        return digits.toLongOrNull()?.takeIf { it in 1..Int.MAX_VALUE }?.toInt()
    }

    private fun launchGameDir(context: Context, game: ScanGame): File? {
        val path = GamePathUtils.resolveLocalPath(context, game.uri) ?: return null
        val file = File(path)
        return if (file.isDirectory) file else file.parentFile
    }

    private const val MAX_CONFIG_BYTES = 256L * 1024L
}
