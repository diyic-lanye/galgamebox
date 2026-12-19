package com.tyranor.next.core.game.scan

import com.tyranor.next.core.engine.EngineType
import com.tyranor.next.core.engine.runtime.RuntimeModuleSnapshot
import com.tyranor.next.core.game.manual.ManualEngineOverride
import com.tyranor.next.core.game.model.ScanGame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 单游戏手动引擎类型：重扫保留与条目字段推导（纯逻辑部分）。 */
class EngineScannerManualEngineTest {

    private fun game(engine: EngineType, launchTarget: String = "DIR", launchFile: String? = null) = ScanGame(
        title = "g",
        uri = "content://docs/tree/primary%3Agames%2Fg",
        engine = engine,
        launchTarget = launchTarget,
        launchFile = launchFile,
    )

    @Test
    fun rescannedGameWithManualEngineKeepsSavedRow() {
        val saved = game(EngineType.KIRIKIRI, launchTarget = "data.xp3", launchFile = "data.xp3")
        val scanned = game(EngineType.PC, launchTarget = "DIR")

        val merged = EngineScanner.mergeScannedGame(scanned, saved, emptySet(), discoverySucceeded = true, keepSavedEngine = true)

        assertEquals(saved, merged)
    }

    @Test
    fun rescannedGameWithoutManualEngineTakesScanResult() {
        val saved = game(EngineType.KIRIKIRI, launchTarget = "data.xp3")
        val scanned = game(EngineType.PC, launchTarget = "DIR")

        val merged = EngineScanner.mergeScannedGame(scanned, saved, emptySet(), discoverySucceeded = true)

        assertEquals(EngineType.PC, merged.engine)
    }

    @Test
    fun mergeRescanResultsKeepsOnlyManualEngineUris() {
        val manual = game(EngineType.KIRIKIRI).copy(uri = "uri-manual")
        val automatic = game(EngineType.KIRIKIRI).copy(uri = "uri-auto")
        val scannedManual = manual.copy(engine = EngineType.PC)
        val scannedAuto = automatic.copy(engine = EngineType.PC)

        val merged = EngineScanner.mergeRescanResults(
            listOf(manual, automatic), listOf(scannedManual, scannedAuto),
            RuntimeModuleSnapshot(emptyList(), lastError = null), emptySet(), manualEngineUris = setOf("uri-manual"),
        )

        assertEquals(EngineType.KIRIKIRI, merged.first { it.uri == "uri-manual" }.engine)
        assertEquals(EngineType.PC, merged.first { it.uri == "uri-auto" }.engine)
    }

    @Test
    fun manualEngineGameNotProducedByScanStaysInLibrary() {
        val manual = game(EngineType.KIRIKIRI).copy(uri = "uri-manual")

        val merged = EngineScanner.mergeScannedWithManual(listOf(manual), emptyList(), manualEngineUris = setOf("uri-manual"))

        assertEquals(listOf(manual), merged)
    }

    @Test
    fun manualEngineUsesDetectedLaunchTargetWhenEngineMatches() {
        val saved = game(EngineType.PC, launchTarget = "DIR", launchFile = "game.exe")
        val detected = EngineScanner.Detection(EngineType.KIRIKIRI, 90, "data.xp3")

        val resolved = ManualEngineOverride.resolveFields(saved, EngineType.KIRIKIRI, detected, emptyList())

        assertEquals(EngineType.KIRIKIRI, resolved.engine)
        assertEquals("data.xp3", resolved.launchTarget)
        // 旧 PC 的 exe 启动文件对 Kirikiri 没有意义
        assertNull(resolved.launchFile)
        assertNull(resolved.externalModuleAlias)
    }

    @Test
    fun manualEngineFallsBackToDirectoryWhenDetectionDiffers() {
        val saved = game(EngineType.KIRIKIRI, launchTarget = "data.xp3", launchFile = "data.xp3")
        val detected = EngineScanner.Detection(EngineType.ONS, 90, "DIR")

        val resolved = ManualEngineOverride.resolveFields(saved, EngineType.PC, detected, emptyList())

        assertEquals(EngineType.PC, resolved.engine)
        assertEquals(EngineScanner.LAUNCH_TARGET_GAME_DIR, resolved.launchTarget)
        assertNull(resolved.launchFile)
    }

    @Test
    fun manualEngineKeepsExeLaunchFileForWindowsExeEngines() {
        val saved = game(EngineType.PC, launchTarget = "DIR", launchFile = "game.exe")
        val detected = EngineScanner.Detection(EngineType.ONS, 90, "DIR")

        val resolved = ManualEngineOverride.resolveFields(saved, EngineType.UNITY, detected, emptyList())

        assertEquals(EngineType.UNITY, resolved.engine)
        assertEquals("game.exe", resolved.launchFile)
    }

    @Test
    fun manualRufflePicksSwfEntryFromDirectory() {
        val saved = game(EngineType.UNKNOWN, launchTarget = "")
        val detected = EngineScanner.Detection(EngineType.UNKNOWN, 0, "")

        val resolved = ManualEngineOverride.resolveFields(saved, EngineType.RUFFLE, detected, listOf("readme.txt", "game.swf"))

        assertEquals(EngineType.RUFFLE, resolved.engine)
        assertEquals("game.swf", resolved.launchTarget)
        assertEquals("internal.flash", resolved.externalModuleAlias)
    }

    @Test
    fun resolvingBackToAutoRestoresDetection() {
        val saved = game(EngineType.PC, launchTarget = "DIR", launchFile = "game.exe")
        val detected = EngineScanner.Detection(EngineType.ONS, 90, "DIR")

        val resolved = ManualEngineOverride.resolveFields(saved, EngineType.ONS, detected, emptyList())

        assertEquals(EngineType.ONS, resolved.engine)
        assertEquals("DIR", resolved.launchTarget)
        assertNull(resolved.launchFile)
    }
}
