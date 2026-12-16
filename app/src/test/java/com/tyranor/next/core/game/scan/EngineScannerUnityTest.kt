package com.tyranor.next.core.game.scan

import com.tyranor.next.core.engine.EngineType
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Unity PC 构建识别：UnityPlayer.dll + 根 exe + Mono 的 *_Data 或 IL2CPP 的 GameAssembly.dll。 */
class EngineScannerUnityTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun folder(name: String): java.io.File {
        val dir = temporaryFolder.newFolder(name)
        dir.resolve("Aokana.exe").writeText("exe")
        dir.resolve("UnityPlayer.dll").writeText("dll")
        return dir
    }

    @Test
    fun detectsUnityFromMonoDataDirectory() {
        val dir = folder("Aokana")
        dir.resolve("Aokana_Data").mkdirs()

        val detection = EngineScanner.detectEngine(dir)

        assertEquals(EngineType.UNITY, detection.engine)
        assertEquals(92, detection.confidence)
        assertEquals(EngineScanner.LAUNCH_TARGET_GAME_DIR, detection.launchTarget)
    }

    @Test
    fun detectsUnityFromIl2CppGameAssembly() {
        val dir = folder("IL2CPP Game")
        dir.resolve("GameAssembly.dll").writeText("dll")

        assertEquals(EngineType.UNITY, EngineScanner.detectEngine(dir).engine)
    }

    @Test
    fun unityPlayerWithoutRuntimePayloadDoesNotTrigger() {
        val dir = folder("Incomplete Unity")
        assertEquals(EngineType.UNKNOWN, EngineScanner.detectEngine(dir).engine)
    }
}
