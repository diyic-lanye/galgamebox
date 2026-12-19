package com.tyranor.next.core.game.launch

import android.content.Context
import com.tyranor.next.core.engine.EngineType
import com.tyranor.next.core.engine.external.ExternalEngineModuleRegistry
import com.tyranor.next.core.game.model.GamePathUtils
import com.tyranor.next.core.game.model.ScanGame
import com.tyranor.next.core.game.scan.EngineScanner
import com.tyranor.next.core.game.scan.EngineScanner.Detection
import com.tyranor.next.core.i18n.AppLocaleController
import java.util.Locale

/**
 * 手动引擎类型 → 游戏库条目的推导（存储见 [com.tyranor.next.core.game.manual.ManualEngineOverride]）。
 *
 * 引擎取用户选择；启动目标优先沿用目录识别命中同一引擎时的结果（MAGES. 多语言变体沿用已存 profile /
 * 界面语言的选择），其余情况由目录内容推导入口（Godot 取 `.pck`、RPG Maker 取 rgss 档并据此选子运行时、
 * Ruffle 取首个 `.swf`），再退回目录哨兵交给引擎自选。旧引擎的启动文件只在仍走 Windows exe 的引擎上保留 `.exe`。
 * 只推导启动方式，不触碰游戏目录。
 */
object ManualEngineResolver {

    /** 目录内文件名按需枚举（只有需要从目录找入口的引擎才会触发 SAF / 文件系统查询）。 */
    internal fun interface DirFiles {
        fun list(): List<String>

        companion object {
            val EMPTY = DirFiles { emptyList() }
        }
    }

    /**
     * [engine] 为 null 时改回自动：按目录重新识别恢复；目录不可达或识别不出（含未加载模块索引的
     * 第三方运行时模块游戏）时保留现有条目，不降级为未知。
     */
    fun resolve(context: Context, game: ScanGame, engine: EngineType?): ScanGame {
        val detected = detect(context, game)
        val uiLanguageTag = AppLocaleController.engineUiLanguageTag(context)
        val dirFiles = DirFiles { directoryFiles(context, game) }
        if (engine == null) {
            val detectedEngine = detected?.engine?.takeIf { it != EngineType.UNKNOWN } ?: return game
            return resolveFields(game, detectedEngine, detected, dirFiles, uiLanguageTag)
        }
        return resolveFields(game, engine, detected, dirFiles, uiLanguageTag)
    }

    internal fun resolveFields(
        game: ScanGame,
        engine: EngineType,
        detected: Detection?,
        dirFiles: DirFiles = DirFiles.EMPTY,
        uiLanguageTag: String? = null,
    ): ScanGame {
        val matched = detected?.takeIf { it.engine == engine }
        val launchTarget = matched?.let { EngineScanner.selectLaunchTarget(it, game.launchTarget, uiLanguageTag) }
            ?: directoryEntry(engine, dirFiles)
            ?: EngineScanner.LAUNCH_TARGET_GAME_DIR
        // RPG Maker 不写默认别名：按 rgss 档扩展名选子运行时（rgssad / rgss2a / rgss3a）
        val alias = matched?.externalModuleAlias
            ?: rpgMakerAlias(launchTarget)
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

    /** 需要目录内入口文件的引擎：Godot `.pck`、RPG Maker rgss 档、Ruffle `.swf`；其余返回 null。 */
    private fun directoryEntry(engine: EngineType, dirFiles: DirFiles): String? = when (engine) {
        EngineType.GODOT3, EngineType.GODOT4 ->
            dirFiles.list().firstOrNull { it.endsWith(".pck") && it.length > 4 }
        EngineType.RPGMAKER ->
            dirFiles.list().firstOrNull { rpgMakerAlias(it) != null }
        EngineType.RUFFLE ->
            dirFiles.list().firstOrNull { it.endsWith(".swf", ignoreCase = true) }
        else -> null
    }

    private fun rpgMakerAlias(fileName: String): String? = when {
        fileName.endsWith(".rgssad", ignoreCase = true) -> RPGM_ALIAS_XP
        fileName.endsWith(".rgss2a", ignoreCase = true) -> RPGM_ALIAS_VX
        fileName.endsWith(".rgss3a", ignoreCase = true) -> RPGM_ALIAS_VXACE
        else -> null
    }

    /** 目录识别：经 [GamePathUtils.gameDirectoryDocument] 取目录句柄；目录不可达返回 null。 */
    internal fun detect(context: Context, game: ScanGame): Detection? {
        val dir = GamePathUtils.gameDirectoryDocument(context, game.uri) ?: return null
        return runCatching { EngineScanner.detectEngine(context.applicationContext, dir) }.getOrNull()
    }

    private fun directoryFiles(context: Context, game: ScanGame): List<String> =
        runCatching {
            GamePathUtils.gameDirectoryDocument(context, game.uri)?.listFiles()?.mapNotNull { it.name }.orEmpty()
        }.getOrDefault(emptyList())

    /** 仍由 Windows exe 作为入口、保留旧 .exe 启动文件的引擎。 */
    private val WINDOWS_EXE_ENGINES = setOf(
        EngineType.PC, EngineType.CATSYSTEM2, EngineType.KIRIKIRI_WINLATOR, EngineType.UNITY,
    )

    private const val RPGM_ALIAS_XP = "internal.rpgmxp"
    private const val RPGM_ALIAS_VX = "internal.rpgmvx"
    private const val RPGM_ALIAS_VXACE = "internal.rpgmvxace"
}
