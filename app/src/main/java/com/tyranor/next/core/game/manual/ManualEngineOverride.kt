package com.tyranor.next.core.game.manual

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.tyranor.next.core.engine.EngineType
import com.tyranor.next.core.engine.external.ExternalEngineModuleRegistry
import com.tyranor.next.core.game.model.ScanGame
import com.tyranor.next.core.game.scan.EngineScanner
import com.tyranor.next.core.game.scan.EngineScanner.Detection
import com.tyranor.next.core.settings.PerGameSettingsStore
import java.io.File
import java.util.Locale

/**
 * 单游戏「手动引擎类型」覆盖：用户在游戏详情里把某个游戏指定为另一引擎启动，或改回自动。
 *
 * 覆盖值随单游戏设置持久化（[PerGameSettingsStore]，键 [KEY]，值为 [EngineType.name]，缺键 = 自动）；
 * 同时把生效的引擎 / 启动目标写回游戏库条目，列表角标、筛选与启动编排都不必再查覆盖表。
 * 重扫时 [EngineScanner.mergeRescanResults] 按「该条目存在手动覆盖」保留原条目，不被扫描结果改回。
 * 手动切换只改变启动方式，不触碰游戏目录。
 */
object ManualEngineOverride {

    /** 与 [com.tyranor.next.core.game.storage.GameOverridePartitions.KEY_MANUAL_ENGINE] 字面量锚定。 */
    const val KEY = "manual_engine"

    /** 弹窗可选的引擎分组（不含安卓应用 / 第三方运行时模块 / 未知 / 主机模拟器）。 */
    val selectableEngines: List<List<EngineType>> = listOf(
        listOf(EngineType.PC, EngineType.KIRIKIRI_WINLATOR, EngineType.UNITY, EngineType.CATSYSTEM2),
        listOf(
            EngineType.KIRIKIRI, EngineType.ONS, EngineType.TYRANO, EngineType.RPGMAKER,
            EngineType.RPG_MV, EngineType.RPG_MZ, EngineType.VN, EngineType.WEB_OTHER, EngineType.ARTEMIS,
            EngineType.SIGLUS, EngineType.REALLIVE, EngineType.AVG32, EngineType.UK2, EngineType.FVP,
            EngineType.XSYS35, EngineType.XSYS4, EngineType.SYSTEMNNN, EngineType.ETHORNELL, EngineType.YURIS,
            EngineType.CMVS, EngineType.SOFTPAL,
        ),
        listOf(
            EngineType.RENPY, EngineType.RUFFLE, EngineType.IMPACTO, EngineType.EASYRPG, EngineType.SHIINARIO,
            EngineType.AGE, EngineType.MINORI, EngineType.GODOT3, EngineType.GODOT4,
        ),
    )

    /** 当前覆盖；null = 自动（按扫描识别启动）。 */
    fun get(context: Context, gameId: String): EngineType? =
        PerGameSettingsStore.getStr(context, gameId, KEY)?.let { name ->
            EngineType.entries.firstOrNull { it.name == name }
        }

    /** 写入覆盖；engine = null 表示改回自动。 */
    fun set(context: Context, gameId: String, engine: EngineType?) {
        PerGameSettingsStore.setStr(context, gameId, KEY, engine?.name)
    }

    /**
     * 解析手动引擎下的条目：[engine] 为 null 时按目录重新识别恢复自动；
     * 否则引擎取 [engine]，启动目标优先沿用目录识别命中同一引擎时的结果，其余情况交给引擎自选目录入口。
     */
    fun resolve(context: Context, game: ScanGame, engine: EngineType?): ScanGame {
        val detected = detect(context, game)
        val dirFiles = detectDirectoryFiles(context, game)
        return resolveFields(game, engine ?: detected?.engine ?: EngineType.UNKNOWN, detected, dirFiles)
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
        val uriText = game.uri.trim()
        return runCatching {
            if (uriText.startsWith("content://", ignoreCase = true)) {
                val uri = Uri.parse(uriText)
                val dir = DocumentFile.fromTreeUri(context.applicationContext, uri)
                    ?: DocumentFile.fromSingleUri(context.applicationContext, uri)?.parentFile
                dir?.let { EngineScanner.detectEngine(context.applicationContext, it) }
            } else {
                File(uriText).takeIf { it.isDirectory }?.let { EngineScanner.detectEngine(it) }
            }
        }.getOrNull()
    }

    /** 目录内文件名（Ruffle 等「目录里找入口文件」的引擎用）；不可达返回空列表。 */
    private fun detectDirectoryFiles(context: Context, game: ScanGame): List<String> {
        val uriText = game.uri.trim()
        return runCatching {
            if (uriText.startsWith("content://", ignoreCase = true)) {
                DocumentFile.fromTreeUri(context.applicationContext, Uri.parse(uriText))?.listFiles()
                    ?.mapNotNull { it.name }
                    .orEmpty()
            } else {
                File(uriText).listFiles()?.filter { it.isFile }?.map { it.name }.orEmpty()
            }
        }.getOrDefault(emptyList())
    }

    /** 仍由 Windows exe 作为入口、保留旧 .exe 启动文件的引擎。 */
    private val WINDOWS_EXE_ENGINES = setOf(
        EngineType.PC, EngineType.CATSYSTEM2, EngineType.KIRIKIRI_WINLATOR, EngineType.UNITY,
    )
}
