package com.tyranor.next.core.game.scan

import com.tyranor.next.core.engine.EngineType
import com.tyranor.next.core.engine.runtime.RuntimeModuleSnapshot
import com.tyranor.next.core.game.model.ScanGame
import org.junit.Assert.assertEquals
import org.junit.Test

/** 单游戏手动引擎类型：重扫时保留原条目（纯逻辑部分）。 */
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
    fun manualEngineGameDroppedWhenScanNoLongerCoversItAndOverrideCleared() {
        val manual = game(EngineType.KIRIKIRI).copy(uri = "uri-manual")

        val merged = EngineScanner.mergeScannedWithManual(listOf(manual), emptyList(), manualEngineUris = emptySet())

        assertEquals(emptyList<ScanGame>(), merged)
    }
}
