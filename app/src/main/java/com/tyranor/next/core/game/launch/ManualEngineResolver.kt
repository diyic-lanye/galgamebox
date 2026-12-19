package com.tyranor.next.core.game.launch

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.tyranor.next.core.engine.EngineType
import com.tyranor.next.core.engine.external.ExternalEngineModuleRegistry
import com.tyranor.next.core.game.model.ScanGame
import com.tyranor.next.core.game.scan.EngineScanner
import com.tyranor.next.core.game.scan.EngineScanner.Detection
import java.io.File
import java.util.Locale

/**
 * 手动引擎类型 → 游戏库条目的推导（存储见 [com.tyranor.next.core.game.manual.ManualEngineOverride]）。
 *
 * 引擎取用户选择；启动目标优先沿用目录识别命中同一引擎时的结果，其余情况交给引擎按目录自选入口
 * （Ruffle 取目录内首个 `.swf`）。旧引擎的启动文件只在仍走 Windows exe 的引擎上保留 `.exe`。
 * 只推导启动方式，不触碰游戏目录。
 */
object ManualEngineResolver {

    /** [engine] 为 null 时按目录重新识别恢复自动。 */
    fun resolve(context: Context, game: ScanGame, engine: EngineType?): ScanGame {
        val detected = detect(context, game)
        return resolveFields(game, engine ?: detected?.engine ?: EngineType.UNKNOWN, detected, directoryFiles(context, game))
    }

    internal fun resolveFields(
        game: ScanGame,
        engine: EngineType,
        detected: Detection?,
        dirFiles: List<String>,
    ): ScanGame {
        val matched = detected?.takeIf { it.engine == engine }
        val launchTarget = matched?.launchTarget?.takeIf { it.isNotBlank() }
            ?: when (engine) {
                EngineType.RUFFLE -> dirFiles.firstOrNull { it.endsWith(".swf", ignoreCase = true) }
                    ?: EngineScanner.LAUNCH_TARGET_GAME_DIR
                else -> EngineScanner.LAUNCH_TARGET_GAME_DIR
            }
        // RPG Maker 不写默认别名：宿主按启动目标扩展名自选子运行时（rgssad / rgss2a / rgss3a）
        val alias = matched?.externalModuleAlias
            ?: ExternalEngineModuleRegistry.moduleForEngine(engine)?.defaultAlias?.takeUnless { engine == EngineType.RPGMAKER }
        // 旧引擎的入口文件对新引擎没有意义；只有仍走 Windows exe 的引擎保留 .exe 入口
        val keepsExe = engine in WINDOWS_EXE_ENGINES &&
            game.launchFile?.trim()?.lowercase(Locale.ROOT)?.endsWith(".exe") == true
        return game.copy(
            engine = engine,
            launchTarget = launchTarget,
            externalModuleAlias = alias,
            runtimeModulePackage = null,
            launchFile = if (keepsExe) game.launchFile else null,
        )
    }

    /** 目录识别：SAF 树 / 文档 URI 走 DocumentFile，真实路径走 File；目录不可达返回 null。 */
    internal fun detect(context: Context, game: ScanGame): Detection? {
        val dir = gameDirectory(context, game) ?: return null
        return runCatching { EngineScanner.detectEngine(context.applicationContext, dir) }.getOrNull()
    }

    /** 目录内文件名（Ruffle 等「目录里找入口文件」的引擎用）；不可达返回空列表。 */
    private fun directoryFiles(context: Context, game: ScanGame): List<String> =
        runCatching {
            val uriText = game.uri.trim()
            if (uriText.startsWith("content://", ignoreCase = true)) {
                DocumentFile.fromTreeUri(context.applicationContext, Uri.parse(uriText))?.listFiles()
                    ?.mapNotNull { it.name }
                    .orEmpty()
            } else {
                File(uriText).listFiles()?.filter { it.isFile }?.map { it.name }.orEmpty()
            }
        }.getOrDefault(emptyList())

    private fun gameDirectory(context: Context, game: ScanGame): DocumentFile? {
        val uriText = game.uri.trim()
        return runCatching {
            if (uriText.startsWith("content://", ignoreCase = true)) {
                val uri = Uri.parse(uriText)
                DocumentFile.fromTreeUri(context.applicationContext, uri)
                    ?: DocumentFile.fromSingleUri(context.applicationContext, uri)?.parentFile
            } else {
                File(uriText).takeIf { it.isDirectory }?.let { DocumentFile.fromFile(it) }
            }
        }.getOrNull()
    }

    /** 仍由 Windows exe 作为入口、保留旧 .exe 启动文件的引擎。 */
    private val WINDOWS_EXE_ENGINES = setOf(
        EngineType.PC, EngineType.CATSYSTEM2, EngineType.KIRIKIRI_WINLATOR, EngineType.UNITY,
    )
}
