package com.tyranor.next.core.game.scan

import com.tyranor.next.core.engine.EngineType
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.RandomAccessFile

class EngineScannerUnknownWindowsTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun unknownWindowsGameWithLargeRootPayloadIsCollectedAsPc() {
        val root = temporaryFolder.newFolder()
        root.resolve("game.exe").writeBytes(byteArrayOf(1, 2, 3))
        RandomAccessFile(root.resolve("data.pak"), "rw").use { it.setLength(80L * 1024 * 1024) }

        assertEquals(EngineType.PC, EngineScanner.detectEngine(root).engine)
    }

    @Test
    fun unknownWindowsWithDllAndDataIsCollectedAsPc() {
        val root = temporaryFolder.newFolder()
        root.resolve("game.exe").writeBytes(byteArrayOf(1, 2, 3))
        root.resolve("engine.dll").writeBytes(byteArrayOf(1))
        RandomAccessFile(root.resolve("data.bin"), "rw").use { it.setLength(2L * 1024 * 1024) }

        assertEquals(EngineType.PC, EngineScanner.detectEngine(root).engine)
    }

    @Test
    fun unknownWindowsWithSplitRootPayloadIsCollectedAsPc() {
        val root = temporaryFolder.newFolder()
        root.resolve("game.exe").writeBytes(byteArrayOf(1, 2, 3))
        repeat(8) { index ->
            RandomAccessFile(root.resolve("part$index.bin"), "rw").use {
                it.setLength(9L * 1024 * 1024)
            }
        }

        assertEquals(EngineType.PC, EngineScanner.detectEngine(root).engine)
    }

    @Test
    fun unknownWindowsWithLargeNestedPayloadIsCollectedAsPc() {
        val root = temporaryFolder.newFolder()
        root.resolve("game.exe").writeBytes(byteArrayOf(1, 2, 3))
        val data = root.resolve("data").also { it.mkdirs() }
        RandomAccessFile(data.resolve("payload.bin"), "rw").use { it.setLength(80L * 1024 * 1024) }

        assertEquals(EngineType.PC, EngineScanner.detectEngine(root).engine)
    }

    @Test
    fun unknownWindowsWithDllAndOnlySmallDataStaysUnknown() {
        val root = temporaryFolder.newFolder()
        root.resolve("game.exe").writeBytes(byteArrayOf(1, 2, 3))
        root.resolve("engine.dll").writeBytes(byteArrayOf(1))
        root.resolve("config.ini").writeText("small")

        assertEquals(EngineType.UNKNOWN, EngineScanner.detectEngine(root).engine)
    }

    @Test
    fun unknownWindowsGameWithObbDirectoryIsCollectedAsPc() {
        val root = temporaryFolder.newFolder()
        root.resolve("game.exe").writeBytes(byteArrayOf(1, 2, 3))
        val obb = root.resolve("obb").also { it.mkdirs() }
        obb.resolve("payload.bin").writeBytes(byteArrayOf(1))

        assertEquals(EngineType.PC, EngineScanner.detectEngine(root).engine)
    }

    @Test
    fun unknownWindowsGameWithEmptyObbDirectoryStaysUnknown() {
        val root = temporaryFolder.newFolder()
        root.resolve("game.exe").writeBytes(byteArrayOf(1, 2, 3))
        root.resolve("obb").mkdirs()

        assertEquals(EngineType.UNKNOWN, EngineScanner.detectEngine(root).engine)
    }

    @Test
    fun unknownWindowsGameWithObbFileInsteadOfDirectoryStaysUnknown() {
        val root = temporaryFolder.newFolder()
        root.resolve("game.exe").writeBytes(byteArrayOf(1, 2, 3))
        root.resolve("obb").writeText("not a directory")

        assertEquals(EngineType.UNKNOWN, EngineScanner.detectEngine(root).engine)
    }

    @Test
    fun unknownWindowsGameWithObbDirectoryButNoRootExeStaysUnknown() {
        val root = temporaryFolder.newFolder()
        val obb = root.resolve("obb").also { it.mkdirs() }
        obb.resolve("payload.bin").writeBytes(byteArrayOf(1))

        assertEquals(EngineType.UNKNOWN, EngineScanner.detectEngine(root).engine)
    }

    @Test
    fun unknownWindowsGameWithUppercaseObbDirectoryIsCollectedAsPc() {
        val root = temporaryFolder.newFolder()
        root.resolve("game.exe").writeBytes(byteArrayOf(1, 2, 3))
        val obb = root.resolve("OBB").also { it.mkdirs() }
        obb.resolve("payload.bin").writeBytes(byteArrayOf(1))

        assertEquals(EngineType.PC, EngineScanner.detectEngine(root).engine)
    }

    @Test
    fun onscripterRuRuntimeIsCollectedAsPc() {
        val root = temporaryFolder.newFolder()
        root.resolve("onscripter-ru.exe").writeBytes(byteArrayOf(1, 2, 3))
        root.resolve("ons.cfg").writeText("")

        assertEquals(EngineType.PC, EngineScanner.detectEngine(root).engine)
    }

    @Test
    fun onscripterRuWithClassicOnsMarkersStaysOns() {
        val root = temporaryFolder.newFolder()
        root.resolve("onscripter-ru.exe").writeBytes(byteArrayOf(1, 2, 3))
        root.resolve("arc.nsa").writeBytes(byteArrayOf(1))

        assertEquals(EngineType.ONS, EngineScanner.detectEngine(root).engine)
    }

    @Test
    fun knownEngineWinsOverObbFallback() {
        val root = temporaryFolder.newFolder()
        root.resolve("game.exe").writeBytes(byteArrayOf(1, 2, 3))
        root.resolve("data.xp3").writeBytes(byteArrayOf(1))
        val obb = root.resolve("obb").also { it.mkdirs() }
        obb.resolve("payload.bin").writeBytes(byteArrayOf(1))

        assertEquals(EngineType.KIRIKIRI, EngineScanner.detectEngine(root).engine)
    }

    @Test
    fun unknownWindowsSmallFilesStayUnknown() {
        val root = temporaryFolder.newFolder()
        root.resolve("game.exe").writeBytes(byteArrayOf(1, 2, 3))
        root.resolve("data.pak").writeText("small")

        assertEquals(EngineType.UNKNOWN, EngineScanner.detectEngine(root).engine)
    }
}
