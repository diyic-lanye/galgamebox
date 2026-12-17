package com.tyranor.next.core.game.launch

import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.core.engine.EngineSessionRegistry
import com.tyranor.next.core.engine.EngineType
import com.tyranor.next.core.engine.external.ExternalEmulatorLauncher
import com.tyranor.next.core.engine.external.ExternalEmulatorRegistry
import com.tyranor.next.core.game.model.GamePathUtils
import com.tyranor.next.core.game.model.ScanGame
import com.tyranor.next.core.settings.EngineSettingsStore
import java.io.File
import java.util.Locale

/**
 * 内置引擎的 Winlator 兜底策略。
 *
 * 仅对已有原生宿主、但在 XRING/Mali 等设备上被验证会黑屏或崩溃的三个家族开放：
 * CMVS、Ethornell/BGI、Artemis。路由开关由 Winlator 全局设置里的
 * [com.tyranor.next.core.settings.EngineSettingsStore.Winlator.fallbackEngines] 控制。
 */
object WinlatorFallbackPolicy {

    val engines: Set<EngineType> = EngineSettingsStore.WINLATOR_FALLBACK_ENGINE_NAMES
        .mapNotNull { name -> runCatching { EngineType.valueOf(name) }.getOrNull() }
        .toSet()

    fun shouldUse(engine: EngineType, fallbackEngines: Set<String>): Boolean =
        engine in engines && engine.name in fallbackEngines

    /**
     * 仅在用户已选择且 Winlator 实际安装时切换路由；Winlator 卸载/未安装时自动保留原生宿主，
     * 不在 App 升到无模拟器设备时把原本可用的 CMVS/Artemis 直接变成失败。
     */
    fun shouldUse(context: Context, engine: EngineType, fallbackEngines: Set<String>): Boolean =
        shouldUse(engine, fallbackEngines) && isWinlatorInstalled(context)

    /**
     * 一次启动的最终路由判断；SaveSyncRuntime 与启动编排共用，避免“存档已按外置无管理、
     * 实际启动却因原生宿主占用退回原生”的不一致。
     */
    fun shouldUseForGame(context: Context, game: ScanGame, fallbackEngines: Set<String>): Boolean {
        val explicit = shouldUse(game.engine, fallbackEngines)
        val automatic = when (game.engine) {
            EngineType.ETHORNELL -> isChineseBgiPackaging(context, game)
            else -> false
        }
        val installed = isWinlatorInstalled(context)
        val busy = nativeHostBusy(context, game.engine)
        if (!explicit && !automatic) return false
        if (!installed) return false
        return !busy
    }

    /**
     * BGI 中文包即使未开启“强制全部 BGI”也应自动走 Winlator，否则用户会看到原生 loader 缺失/黑屏。
     * 只看根目录 exe 名和 ENIGMA 标记，不改写任何文件；日文原版仍保留原生。
     */
    fun isChineseBgiPackaging(context: Context, game: ScanGame): Boolean {
        if (game.engine != EngineType.ETHORNELL) return false
        val path = GamePathUtils.safUriToPath(game.uri)
        return path?.let(::isChineseBgiPackaging) ?: false
    }

    fun isChineseBgiPackaging(dirPath: String): Boolean {
        val dir = File(dirPath)
        if (!dir.isDirectory) return false
        val names = dir.listFiles()?.map { it.name.lowercase(Locale.ROOT) } ?: return false
        return names.any { name ->
            name.endsWith(".enigma1") || name.endsWith(".enigma2") ||
                name.startsWith("saclet_cn") || isChineseBgiExecutableName(name)
        }
    }

    private fun isChineseBgiExecutableName(fileName: String): Boolean {
        if (!fileName.endsWith(".exe")) return false
        val stem = fileName.substringBeforeLast('.')
        return stem.endsWith("chs") || stem.endsWith("cn") || stem.endsWith("zh")
    }

    private fun nativeHostBusy(context: Context, engine: EngineType): Boolean = when (engine) {
        EngineType.ETHORNELL ->
            EngineSessionRegistry.currentLiveGame(context, EngineSessionRegistry.HOST_ETHORNELL) != null ||
                EngineSessionRegistry.isHostAlive(context, EngineSessionRegistry.HOST_ETHORNELL) ||
                EthornellOperationGate.isBusy(context)
        EngineType.CMVS -> CmvsLaunchFiles.isRunning(context)
        EngineType.ARTEMIS -> isArtemisNativeRunning(context)
        else -> false
    }

    private fun isArtemisNativeRunning(context: Context): Boolean = runCatching {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return@runCatching false
        val prefix = context.packageName
        val native = setOf(
            prefix + ":artemis",
            prefix + ":artemis.compat",
            prefix + ":artemis.v6",
            prefix + ":artemis.clean",
        )
        manager.runningAppProcesses.orEmpty().any { it.processName in native }
    }.getOrDefault(false)

    /**
     * 既校验安装包，也校验当前安装的 Winlator 是否具备外置启动入口；旧版 Winlator 仍保留原生路由，
     * 不要等启动后再收到 external_launch_unsupported。
     */
    fun isWinlatorInstalled(context: Context): Boolean {
        val target = ExternalEmulatorRegistry.winlatorFallbackTarget
        if (!ExternalEmulatorLauncher.isInstalled(context, target)) return false
        val component = ComponentName(target.packageName, target.activityName)
        return runCatching {
            context.packageManager.resolveActivity(Intent().setComponent(component), 0) != null
        }.getOrDefault(false)
    }

    /**
     * Artemis 的 Henpri 等日文游戏在默认 locale 下会在标题后异常；复用已验证的 ja_JP.UTF-8。
     * 用户显式设置的 LC_ALL 优先。
     */
    fun lcAll(engine: EngineType, configured: String): String =
        if (engine == EngineType.ARTEMIS && configured.isBlank()) "ja_JP.UTF-8" else configured

    /**
     * 兜底路径的主程序选择。CMVS 需要绕开 cmvsCheck / cmvsConfig / cmvsInst 等工具；
     * BGI 中文排版通常带 `_chs` / `_cn` / `_zh` 后缀，优先这些主程序。
     * 其它情况沿用正常 Windows 启动文件解析。
     */
    fun resolveExeName(game: ScanGame, projectDirPath: String): String? {
        val dir = File(projectDirPath)
        if (!dir.isDirectory) return null
        game.launchFile?.takeIf { it.isNotBlank() }?.let { manual ->
            val candidate = File(dir, manual.trim())
            if (candidate.isFile && YurisLaunchFiles.isLaunchableName(candidate.name, false)) {
                return manual.trim()
            }
        }
        val candidates = YurisLaunchFiles.candidates(dir, game.engine).map { it.name }
        return when (game.engine) {
            EngineType.CMVS -> {
                val filtered = candidates.filterNot { isCmvAuxiliary(it) }
                val preferred = listOf("cmvs32_chs", "cmvs32", "cmvs64_chs", "cmvs64")
                for (wanted in preferred) {
                    val hit = filtered.firstOrNull {
                        it.lowercase(Locale.ROOT).substringBeforeLast('.') == wanted
                    }
                    if (hit != null) return hit
                }
                filtered.firstOrNull { it.lowercase(Locale.ROOT).startsWith("cmvs") }
            }
            EngineType.ETHORNELL -> {
                val filtered = candidates.filterNot { isBgiAuxiliary(it) }
                val chinese = filtered.filter { name ->
                    isChineseBgiExecutableName(name.lowercase(Locale.ROOT))
                }
                chinese.firstOrNull() ?: filtered.firstOrNull()
            }
            else -> YurisLaunchFiles.resolveExeName(game, projectDirPath)
        }
            ?: YurisLaunchFiles.resolveExeName(game, projectDirPath)
    }

    private fun isCmvAuxiliary(fileName: String): Boolean {
        val stem = fileName.lowercase(Locale.ROOT).substringBeforeLast('.')
        return stem.startsWith("cmvscheck") || stem.startsWith("cmvsconfig") ||
            stem.startsWith("cmvsinst") || stem.startsWith("cmvsuninst") ||
            stem.startsWith("cmvsupdate")
    }

    private fun isBgiAuxiliary(fileName: String): Boolean {
        val stem = fileName.lowercase(Locale.ROOT).substringBeforeLast('.')
        return stem == "bhvc" || stem == "launcher" || stem == "bgiforinstalling"
    }
}
