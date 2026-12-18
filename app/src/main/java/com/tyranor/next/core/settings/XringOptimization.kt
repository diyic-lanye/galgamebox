package com.tyranor.next.core.settings

import android.os.Build
import com.tyranor.next.core.engine.EngineType

/**
 * 玄戒 XRING O1 上的运行默认值。
 *
 * 本机 XRING O1 / Winlator 11.3.cn.01 上对 CafeStella、TenshiReboot 的实测中：
 * Vortek+DXVK 失败，Vortek+Zink + WineD3D 可进入标题/正文；对 Aokana 的 Unity 构建，
 * Vortek+Zink + DXVK 可进入标题。这里据此提供默认值，不保证其他容器、驱动版本或设备上的组合结果。
 * 设备记录见 docs/Kirikiri-Winlator-XRING-验收.md 与 docs/Unity-Winlator-XRING-验收.md。
 * 这些默认值只在「跟随全局」模式，或自定义里未覆盖的空白字段上生效，且不借 save=true 写入共享容器；
 * 「跟随容器」和自定义里显式空值仍表示不下发，用户已有的非空值优先。Unity 在本机同样以
 * Vortek+Zink + DXVK 验证到标题，故在 XRING O1 上给 Unity 的图形驱动默认 Vortek+Zink、图形加速默认 DXVK；
 * 其他设备只补 Unity 的 DXVK 默认，不补图形驱动。CMVS / Artemis 的 Winlator 兜底在 XRING O1 上同样默认
 * Vortek+Zink + DXVK（《天津罪》App 路由 5 分钟复测），其他设备保持容器默认。
 */
object XringOptimization {

    data class WinlatorDefaults(
        val graphicsDriver: String = "",
        val dxwrapper: String = "",
    )

    fun winlatorDefaults(engine: EngineType): WinlatorDefaults = winlatorDefaults(engine, isXringO1())

    internal fun winlatorDefaults(engine: EngineType, xringO1: Boolean): WinlatorDefaults {
        return when (engine) {
            EngineType.KIRIKIRI_WINLATOR -> WinlatorDefaults(
                graphicsDriver = if (xringO1) EngineSettingsStore.WINLATOR_GRAPHICS_VORTEK_ZINK else "",
                dxwrapper = EngineSettingsStore.WINLATOR_DXWRAPPER_WINED3D,
            )
            EngineType.CMVS, EngineType.ARTEMIS -> if (xringO1) WinlatorDefaults(
                graphicsDriver = EngineSettingsStore.WINLATOR_GRAPHICS_VORTEK_ZINK,
                dxwrapper = EngineSettingsStore.WINLATOR_DXWRAPPER_DXVK,
            ) else WinlatorDefaults()
            EngineType.UNITY -> WinlatorDefaults(
                graphicsDriver = if (xringO1) EngineSettingsStore.WINLATOR_GRAPHICS_VORTEK_ZINK else "",
                dxwrapper = EngineSettingsStore.WINLATOR_DXWRAPPER_DXVK,
            )
            else -> WinlatorDefaults()
        }
    }

    fun isXringO1(): Boolean {
        val socManufacturer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MANUFACTURER else null
        val socModel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MODEL else null
        return isXringO1(socManufacturer, socModel, Build.HARDWARE)
    }

    internal fun isXringO1(socManufacturer: String?, socModel: String?, hardware: String?): Boolean {
        val manufacturer = socManufacturer?.trim()?.lowercase().orEmpty()
        val model = socModel?.trim()?.lowercase().orEmpty()
        val hw = hardware?.trim()?.lowercase().orEmpty()
        val modelIsO1 = model == "o1" || Regex("(^|[\\s_-])o1($|[\\s_-])").containsMatchIn(model)
        return (manufacturer.contains("xring") && modelIsO1) || hw.startsWith("o1_asic")
    }
}
