package com.tyranor.next.core.game.launch

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Environment
import com.tyranor.next.core.engine.EngineType
import com.tyranor.next.core.game.model.GamePathUtils
import com.tyranor.next.core.game.model.ScanGame
import java.io.File
import java.util.Locale
import java.util.zip.CRC32

/**
 * DroidDeck（SteamOS/Proton 兼容层）的可选手动路由：启动时把游戏交给 DroidDeck。
 *
 * 支持三种直达：
 * 1. 用户通过「关联 DroidDeck 游戏」绑定过的 gameId；
 * 2. Steam 游戏的 `LAUNCH_GAME`（`app_id` + `game_source=STEAM`）；
 * 3. 非 Steam 已添加游戏按 DroidDeck 约定自动推导的 `droiddeck://game/<gameId>`。
 * 都不可用时打开 DroidDeck 主界面。不读写游戏目录、不接触 DroidDeck 数据；
 * DroidDeck 的存档与运行状态由它自己管理。
 */
object DroidDeckLauncher {

    const val PACKAGE = "com.droiddeck.launcher"
    const val DOWNLOAD_URL = "https://github.com/Droid-Deck/DroidDeck/releases/latest"
    private const val FRONT_END_ACTIVITY = "com.droiddeck.launcher.FrontEndActivity"
    private const val ACTION_LAUNCH_GAME = "com.droiddeck.launcher.LAUNCH_GAME"
    private const val EXTRA_APP_ID = "app_id"
    private const val EXTRA_GAME_SOURCE = "game_source"
    private const val GAME_SOURCE_STEAM = "STEAM"
    private const val BINDINGS_PREFS = "droiddeck_bindings"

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
        EngineType.DROIDDECK,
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
        /** DroidDeck 已被拉起；[appId] 非空表示按 Steam AppID 直接启动，[boundGameId] 非空表示按已关联游戏直达，否则只是打开了 DroidDeck。 */
        data class Started(val appId: Int?, val boundGameId: String? = null) : Outcome {
            val direct: Boolean get() = appId != null || boundGameId != null
        }
        data object NotInstalled : Outcome
        data class Failed(val cause: Throwable? = null) : Outcome
    }

    /** 启动 DroidDeck；优先按已关联游戏直达，其次按 Steam AppID，否则打开主界面。 */
    fun launch(context: Context, game: ScanGame): Outcome {
        if (!isInstalled(context)) return Outcome.NotInstalled
        val bound = boundGameId(context, game.uri)
        val appId = if (bound == null) detectSteamAppId(context, game) else null
        val addedGameId = if (bound == null && appId == null) detectAddedGameId(context, game) else null
        val directId = bound ?: addedGameId
        val intent = when {
            directId != null -> {
                Intent(Intent.ACTION_VIEW, Uri.parse("droiddeck://game/$directId"))
                    .setClassName(PACKAGE, FRONT_END_ACTIVITY)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            appId != null -> Intent(ACTION_LAUNCH_GAME)
                .setClassName(PACKAGE, FRONT_END_ACTIVITY)
                .putExtra(EXTRA_APP_ID, appId)
                .putExtra(EXTRA_GAME_SOURCE, GAME_SOURCE_STEAM)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            else -> (context.packageManager.getLaunchIntentForPackage(PACKAGE) ?: return Outcome.Failed())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            Outcome.Started(appId, directId)
        } catch (failure: ActivityNotFoundException) {
            Outcome.Failed(failure)
        } catch (failure: SecurityException) {
            Outcome.Failed(failure)
        } catch (failure: RuntimeException) {
            Outcome.Failed(failure)
        }
    }

    /**
     * 非 Steam 游戏的自动直达：DroidDeck 会把已添加游戏的文件路径和显示名做 CRC32，
     * 作为 64 位 gameId（`((crc|0x80000000) << 32) | 0x02000000`）。
     * 这里按 DroidDeck 的默认映射（/sdcard → /root/Storage）和文件夹名尝试一次；
     * 若用户在 DroidDeck 改过名或用了自定义目录，仍可用“关联 DroidDeck 游戏”精确绑定。
     */
    internal fun detectAddedGameId(context: Context, game: ScanGame): String? {
        val dir = launchGameDir(context, game) ?: return null
        val exeName = game.launchFile?.trim()?.takeIf { it.isNotEmpty() }
            ?: WinlatorFallbackPolicy.resolveExeName(game, dir.path)
            ?: return null
        val exe = File(dir, exeName).takeIf { it.isFile } ?: return null
        val guestExe = guestPath(exe) ?: return null
        return computeAddedGameId(guestExe, dir.name)
    }

    internal fun computeAddedGameId(guestExe: String, autoName: String): String {
        val crc = CRC32().apply { update(("\"$guestExe\"" + autoName).toByteArray()) }.value
        val appId = crc or 0x80000000L
        val gameId = (appId shl 32) or 0x02000000L
        return java.lang.Long.toUnsignedString(gameId)
    }

    private fun guestPath(file: File): String? {
        val path = file.absolutePath
        for (prefix in listOf(Environment.getExternalStorageDirectory().absolutePath, "/sdcard")) {
            if (path == prefix) return "/root/Storage"
            if (path.startsWith("$prefix/")) return "/root/Storage/" + path.removePrefix("$prefix/")
        }
        return null
    }

    /** DroidDeck 的“创建快捷方式”选择器；选择结果包含游戏 ID，可一次性关联到 Tyranor 游戏。 */    fun createBindingIntent(): Intent = Intent(Intent.ACTION_CREATE_SHORTCUT)
        .setClassName(PACKAGE, FRONT_END_ACTIVITY)

    /** 从 DroidDeck 的快捷方式结果里解析 `droiddeck://game/<id>`。 */
    @Suppress("DEPRECATION")
    fun extractBoundGameId(result: Intent?): String? {
        if (result == null) return null
        val shortcutIntent = result.getParcelableExtra<Intent>(Intent.EXTRA_SHORTCUT_INTENT)
        val pinRequest = result.getParcelableExtra<LauncherApps.PinItemRequest>(LauncherApps.EXTRA_PIN_ITEM_REQUEST)
        val shortcutInfo = pinRequest?.shortcutInfo
        val shortcutId = shortcutInfo?.id?.takeIf { it.startsWith("game:") }?.removePrefix("game:")
        if (shortcutId != null && Regex("""[1-9][0-9]{0,19}""").matches(shortcutId)) return shortcutId
        val raw = shortcutInfo?.intent?.data?.toString()
            ?: shortcutIntent?.data?.toString()
            ?: result.data?.toString()
            ?: return null
        return Regex("""droiddeck://game/([1-9][0-9]{0,19})""").matchEntire(raw)?.groupValues?.get(1)
    }

    /** 关联结果只存在 Tyranor 自己的 SharedPreferences，不修改 DroidDeck 或游戏文件。 */
    fun boundGameId(context: Context, gameUri: String): String? =
        context.getSharedPreferences(BINDINGS_PREFS, Context.MODE_PRIVATE)
            .getString(gameUri, null)
            ?.takeIf { Regex("""[1-9][0-9]{0,19}""").matches(it) }

    fun saveBoundGameId(context: Context, gameUri: String, gameId: String) {
        if (!Regex("""[1-9][0-9]{0,19}""").matches(gameId)) return
        context.getSharedPreferences(BINDINGS_PREFS, Context.MODE_PRIVATE)
            .edit().putString(gameUri, gameId).apply()
    }

    fun openDownloadPage(context: Context): Boolean = try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(DOWNLOAD_URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: RuntimeException) {
        false
    }

    data class AutoBindResult(val gameId: String, val iconInstalled: Boolean)

    /**
     * 自动关联当前游戏：按 DroidDeck 的默认路径/文件名推导 gameId，并尽量把 Tyranor 封面
     * 写成游戏目录里的 `icon.png`（DroidDeck 的本地 added-game 图标约定，已存在图标时不覆盖）。
     * 自动推导不到时返回 null，由 UI 回退到 DroidDeck 选择器。
     */
    fun autoBind(context: Context, game: ScanGame): AutoBindResult? {
        val id = detectAddedGameId(context, game) ?: return null
        saveBoundGameId(context, game.uri, id)
        return AutoBindResult(id, installLocalIcon(context, game))
    }

    /** 只新增 `icon.png`，不动游戏/存档；已有 icon.png 或 icon.ico 时保持 DroidDeck 原图标。 */
    private fun installLocalIcon(context: Context, game: ScanGame): Boolean {
        val dir = launchGameDir(context, game) ?: return false
        if (File(dir, "icon.png").isFile || File(dir, "icon.ico").isFile) return true
        val cover = game.coverUri?.takeIf { it.isNotBlank() } ?: return false
        return try {
            val target = File(dir, "icon.png")
            val temp = File(dir, ".droiddeck-icon.png.tmp")
            val sourceUri = Uri.parse(cover)
            val input = when (sourceUri.scheme) {
                "content" -> context.contentResolver.openInputStream(sourceUri)
                "file" -> sourceUri.path?.let(::File)?.takeIf { it.isFile }?.inputStream()
                null -> File(cover).takeIf { it.isFile }?.inputStream()
                else -> null
            } ?: return false
            input.use { inputStream ->
                temp.outputStream().use { output -> inputStream.copyTo(output) }
            }
            if (target.exists()) {
                temp.delete()
                false
            } else {
                temp.renameTo(target).also { renamed -> if (!renamed) temp.delete() }
            }
        } catch (_: RuntimeException) {
            false
        } catch (_: java.io.IOException) {
            false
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
