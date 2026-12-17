package com.tyranor.next.core.engine.external

import com.tyranor.next.core.engine.EngineType

/**
 * Unity 经 Winlator 启动时使用的窗口参数。
 *
 * 低分辨率 Unity 窗口被 Winlator force-fit 铺满后，输入目标与坐标会错位；以与容器虚拟屏
 * 一致的原生窗口尺寸启动可避开该路径。未显式设置分辨率时使用项目要求的 1080p。
 */
object UnityWinlatorArgs {
    private val screenSizePattern = Regex("""^(\d+)x(\d+)$""", RegexOption.IGNORE_CASE)
    private const val DEFAULT_ARGS = "-screen-width 1920 -screen-height 1080 -screen-fullscreen 1"

    fun execArgs(engine: EngineType, screenSize: String): String {
        if (engine != EngineType.UNITY) return ""
        val match = screenSizePattern.matchEntire(screenSize.trim()) ?: return DEFAULT_ARGS
        val width = match.groupValues[1].toIntOrNull() ?: return DEFAULT_ARGS
        val height = match.groupValues[2].toIntOrNull() ?: return DEFAULT_ARGS
        if (width < 320 || height < 320) return DEFAULT_ARGS
        return "-screen-width $width -screen-height $height -screen-fullscreen 1"
    }
}
