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
    fun unknownWindowsSmallFilesStayUnknown() {
        val root = temporaryFolder.newFolder()
        root.resolve("game.exe").writeBytes(byteArrayOf(1, 2, 3))
        root.resolve("data.pak").writeText("small")

        assertEquals(EngineType.UNKNOWN, EngineScanner.detectEngine(root).engine)
    }
}
