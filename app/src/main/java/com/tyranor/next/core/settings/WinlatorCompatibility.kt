package com.tyranor.next.core.settings

import java.io.File
import java.util.Locale

/**
 * 针对尚未实现原生引擎的 Windows 游戏，保持少量可验证的 Winlator 兼容默认。
 * 目前仅识别 Leaf PAK：根目录同时有 INSTALL.INF、至少两个 .pak 和一个根 exe。
 * 这些样本在 XRING 上 DXVK 会早退，WineD3D 可启动；只作为未显式覆盖时的默认。
 */
object WinlatorCompatibility {
    fun isLeafPakDirectory(dirPath: String?): Boolean {
        val dir = dirPath?.takeIf { it.isNotBlank() }?.let(::File) ?: return false
        if (!dir.isDirectory) return false
        val names = dir.listFiles()?.map { it.name.lowercase(Locale.ROOT) } ?: return false
        return "install.inf" in names &&
            names.any { it.endsWith(".exe") } &&
            names.count { it.endsWith(".pak") } >= 2
    }

    /** Silky's PLUS の旧 2D パッケージ（FileInfo.xml + Script.arc）は XRING で WineD3D が必要。 */
    fun isSilkysPlusDirectory(dirPath: String?): Boolean {
        val dir = dirPath?.takeIf { it.isNotBlank() }?.let(::File) ?: return false
        if (!dir.isDirectory) return false
        val names = dir.listFiles()?.map { it.name.lowercase(Locale.ROOT) } ?: return false
        return "fileinfo.xml" in names && "script.arc" in names
    }
}
