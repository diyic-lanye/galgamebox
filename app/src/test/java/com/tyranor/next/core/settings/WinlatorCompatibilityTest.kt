package com.tyranor.next.core.settings

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class WinlatorCompatibilityTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun leafPakDirectoryRequiresInstallInfExeAndMultiplePakFiles() {
        val dir = temporaryFolder.newFolder("Wa2")
        dir.resolve("INSTALL.INF").writeText("leaf")
        dir.resolve("WA2_chs.exe").writeBytes(byteArrayOf(1))
        dir.resolve("bg.pak").writeText("a")
        dir.resolve("script.pak").writeText("b")
        assertTrue(WinlatorCompatibility.isLeafPakDirectory(dir.path))

        dir.resolve("script.pak").delete()
        assertFalse(WinlatorCompatibility.isLeafPakDirectory(dir.path))
    }

    @Test
    fun silkysPlusDirectoryRequiresFileInfoAndScriptArc() {
        val dir = temporaryFolder.newFolder("Apeiria")
        dir.resolve("FileInfo.xml").writeText("silky")
        dir.resolve("Script.arc").writeText("script")
        assertTrue(WinlatorCompatibility.isSilkysPlusDirectory(dir.path))

        dir.resolve("Script.arc").delete()
        assertFalse(WinlatorCompatibility.isSilkysPlusDirectory(dir.path))
    }

    @Test
    fun prepareHuneXConfigRenamesOnlyLargeConfig() {
        val dir = temporaryFolder.newFolder("Mahoyo")
        val large = dir.resolve("Witch.gdb")
        java.io.RandomAccessFile(large, "rw").use { it.setLength(200_000L) }

        WinlatorCompatibility.prepareHuneXConfig(dir.path)

        assertFalse(large.exists())
        assertTrue(dir.resolve("Witch.gdb.bak").exists())

        val small = temporaryFolder.newFolder("MahoyoSmall")
        val compact = small.resolve("Witch.gdb")
        compact.writeText("small")
        WinlatorCompatibility.prepareHuneXConfig(small.path)
        assertTrue(compact.exists())
    }

    @Test
    fun nonLeafDirectoryIsNotMatched() {
        val dir = temporaryFolder.newFolder("Other")
        dir.resolve("game.exe").writeBytes(byteArrayOf(1))
        dir.resolve("data.pak").writeText("a")
        assertFalse(WinlatorCompatibility.isLeafPakDirectory(dir.path))
        assertFalse(WinlatorCompatibility.isLeafPakDirectory(null))
    }
}
