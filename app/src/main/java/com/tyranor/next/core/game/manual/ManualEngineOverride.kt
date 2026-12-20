package com.tyranor.next.core.game.manual

import android.content.Context
import com.tyranor.next.core.engine.EngineType
import com.tyranor.next.core.settings.PerGameSettingsStore

/**
 * 单游戏「手动引擎类型」覆盖的存储：用户在游戏详情里把某个游戏指定为另一引擎启动，或改回自动。
 *
 * 覆盖值随单游戏设置持久化（[PerGameSettingsStore]，键 [KEY]，值为 [EngineType.name]，缺键 = 自动）；
 * 生效条目（引擎 / 启动目标）由 [com.tyranor.next.core.game.launch.ManualEngineResolver] 推导并写回游戏库。
 * 本对象只依赖设置存储，供扫描层（重扫保留）与启动层共用，避免 scan ⇄ manual 包循环。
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
        // 外部兼容环境：不是游戏引擎，但用户可在「切换引擎」里选择它作为手动启动路线
        listOf(EngineType.DROIDDECK),
    )

    /** 当前覆盖；null = 自动（按扫描识别启动）。 */
    fun get(context: Context, gameId: String): EngineType? = parse(PerGameSettingsStore.getStr(context, gameId, KEY))

    /** 写入覆盖；engine = null 表示改回自动。 */
    fun set(context: Context, gameId: String, engine: EngineType?) {
        PerGameSettingsStore.setStr(context, gameId, KEY, engine?.name)
    }

    internal fun parse(value: String?): EngineType? =
        value?.trim()?.takeIf { it.isNotEmpty() }?.let { name ->
            EngineType.entries.firstOrNull { it.name == name }
        }
}
