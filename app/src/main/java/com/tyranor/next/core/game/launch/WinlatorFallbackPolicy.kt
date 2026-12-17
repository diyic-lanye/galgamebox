package com.tyranor.next.core.game.launch

import com.tyranor.next.core.engine.EngineType
import com.tyranor.next.core.game.model.ScanGame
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

    val engines: Set<EngineType> = setOf(
        EngineType.CMVS,
        EngineType.ETHORNELL,
        EngineType.ARTEMIS,
    )

    fun shouldUse(engine: EngineType, fallbackEngines: Set<String>): Boolean =
        engine in engines && engine.name in fallbackEngines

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
        val candidates = YurisLaunchFiles.candidates(dir, game.engine)
            .map { it.name }
            .filterNot { isAuxiliary(it) }
        return when (game.engine) {
            EngineType.CMVS -> {
                val preferred = listOf("cmvs32_chs", "cmvs32", "cmvs64_chs", "cmvs64")
                for (wanted in preferred) {
                    val hit = candidates.firstOrNull {
                        it.lowercase(Locale.ROOT).substringBeforeLast('.') == wanted
                    }
                    if (hit != null) return hit
                }
                candidates.firstOrNull { it.lowercase(Locale.ROOT).startsWith("cmvs") }
            }
            EngineType.ETHORNELL -> {
                val chinese = candidates.filter { name ->
                    val stem = name.lowercase(Locale.ROOT).substringBeforeLast('.')
                    stem.endsWith("chs") || stem.endsWith("cn") || stem.endsWith("zh")
                }
                chinese.firstOrNull() ?: candidates.firstOrNull()
            }
            else -> YurisLaunchFiles.resolveExeName(game, projectDirPath)
        }
            ?: YurisLaunchFiles.resolveExeName(game, projectDirPath)
    }

    private fun isAuxiliary(fileName: String): Boolean {
        val stem = fileName.lowercase(Locale.ROOT).substringBeforeLast('.')
        return stem.contains("check") || stem.contains("config") || stem.contains("inst") ||
            stem.contains("update") || stem.contains("uninst") || stem.contains("setup") ||
            stem.contains("start")
    }
}
