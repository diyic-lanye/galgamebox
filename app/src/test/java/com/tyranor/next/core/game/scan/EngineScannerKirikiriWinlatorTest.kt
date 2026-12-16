package com.tyranor.next.core.game.scan

import com.tyranor.next.core.engine.EngineType
import com.tyranor.next.core.game.model.ScanGame
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * 新一代 Kirikiri 的 `.xp3.sig` 打包由外置 Winlator 承载；只有同时存在根目录 exe 才改路由，
 * 否则保留内置 Kirikiroid2 的原有识别结果。
 */
class EngineScannerKirikiriWinlatorTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun rescanDropsNativeLaunchFileWhenEngineMovesToWinlator() {
        val current = ScanGame(
            title = "CafeStella",
            uri = "content://games/cafestella",
            engine = EngineType.KIRIKIRI_WINLATOR,
            launchTarget = EngineScanner.LAUNCH_TARGET_GAME_DIR,
        )
        val saved = current.copy(engine = EngineType.KIRIKIRI, launchFile = "data.xp3")

        val merged = EngineScanner.mergeScannedGame(current, saved, emptySet(), discoverySucceeded = true)

        assertEquals(null, merged.launchFile)
    }

    @Test
    fun rescanKeepsExplicitExeWhenEngineMovesToWinlator() {
        val current = ScanGame(
            title = "CafeStella",
            uri = "content://games/cafestella",
            engine = EngineType.KIRIKIRI_WINLATOR,
            launchTarget = EngineScanner.LAUNCH_TARGET_GAME_DIR,
        )
        val saved = current.copy(engine = EngineType.KIRIKIRI, launchFile = "CafeStella.exe")

        val merged = EngineScanner.mergeScannedGame(current, saved, emptySet(), discoverySucceeded = true)

        assertEquals("CafeStella.exe", merged.launchFile)
    }

    @Test
    fun rootExeNoiseKeywordsStayInSyncWithLaunchFilter() {
        assertEquals(
            com.tyranor.next.core.game.launch.YurisLaunchFiles.EXCLUDED_KEYWORDS,
            EngineScanner.ROOT_EXE_NOISE_KEYWORDS,
        )
    }

    private fun folderWithXp3(name: String): java.io.File {
        val dir = temporaryFolder.newFolder(name)
        dir.resolve("data.xp3").writeText("xp3")
        return dir
    }

    @Test
    fun detectsWinlatorKirikiriFromXp3SigAndRootExe() {
        val dir = folderWithXp3("CafeStella")
        dir.resolve("data.xp3.sig").writeText("sig")
        dir.resolve("CafeStella.exe").writeText("exe")

        val detection = EngineScanner.detectEngine(dir)

        assertEquals(EngineType.KIRIKIRI_WINLATOR, detection.engine)
        assertEquals(95, detection.confidence)
        assertEquals(EngineScanner.LAUNCH_TARGET_GAME_DIR, detection.launchTarget)
    }

    @Test
    fun keepsNativeKirikiriWithoutXp3Sig() {
        val dir = folderWithXp3("Native KiriKiri")
        dir.resolve("game.exe").writeText("exe")

        assertEquals(EngineType.KIRIKIRI, EngineScanner.detectEngine(dir).engine)
    }

    @Test
    fun keepsNativeKirikiriWhenSignedXp3HasNoRootExe() {
        val dir = folderWithXp3("Signed but no exe")
        dir.resolve("data.xp3.sig").writeText("sig")

        assertEquals(EngineType.KIRIKIRI, EngineScanner.detectEngine(dir).engine)
    }

    @Test
    fun keepsNativeKirikiriWhenSignedXp3OnlyHasInstallerExe() {
        val dir = folderWithXp3("Signed with installer only")
        dir.resolve("data.xp3.sig").writeText("sig")
        dir.resolve("setup.exe").writeText("exe")

        assertEquals(EngineType.KIRIKIRI, EngineScanner.detectEngine(dir).engine)
    }
}
