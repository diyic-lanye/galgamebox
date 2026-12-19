package com.tyranor.next.core.game.launch

import com.tyranor.next.core.engine.EngineType
import com.tyranor.next.core.game.model.ScanGame
import com.tyranor.next.core.game.scan.EngineScanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/** 手动引擎类型 → 条目字段推导（纯逻辑部分）。 */
class ManualEngineResolverTest {

    private fun game(engine: EngineType, launchTarget: String = "DIR", launchFile: String? = null) = ScanGame(
        title = "g",
        uri = "content://docs/tree/primary%3Agames%2Fg",
        engine = engine,
        launchTarget = launchTarget,
        launchFile = launchFile,
    )

    @Test
    fun manualEngineUsesDetectedLaunchTargetWhenEngineMatches() {
        val saved = game(EngineType.PC, launchTarget = "DIR", launchFile = "game.exe")
        val detected = EngineScanner.Detection(EngineType.KIRIKIRI, 90, "data.xp3")

        val resolved = ManualEngineResolver.resolveFields(saved, EngineType.KIRIKIRI, detected)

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

        val resolved = ManualEngineResolver.resolveFields(saved, EngineType.PC, detected)

        assertEquals(EngineType.PC, resolved.engine)
        assertEquals(EngineScanner.LAUNCH_TARGET_GAME_DIR, resolved.launchTarget)
        assertNull(resolved.launchFile)
    }

    @Test
    fun manualEngineKeepsExeLaunchFileForWindowsExeEngines() {
        val saved = game(EngineType.PC, launchTarget = "DIR", launchFile = "game.exe")
        val detected = EngineScanner.Detection(EngineType.ONS, 90, "DIR")

        val resolved = ManualEngineResolver.resolveFields(saved, EngineType.UNITY, detected)

        assertEquals(EngineType.UNITY, resolved.engine)
        assertEquals("game.exe", resolved.launchFile)
    }

    @Test
    fun manualRufflePicksSwfEntryFromDirectory() {
        val saved = game(EngineType.UNKNOWN, launchTarget = "")
        val detected = EngineScanner.Detection(EngineType.UNKNOWN, 0, "")
        val dirFiles = ManualEngineResolver.DirFiles { listOf("readme.txt", "game.swf") }

        val resolved = ManualEngineResolver.resolveFields(saved, EngineType.RUFFLE, detected, dirFiles)

        assertEquals(EngineType.RUFFLE, resolved.engine)
        assertEquals("game.swf", resolved.launchTarget)
        assertEquals("internal.flash", resolved.externalModuleAlias)
    }

    @Test
    fun manualGodotPicksLowercasePckFromDirectory() {
        val saved = game(EngineType.PC, launchTarget = "DIR", launchFile = "game.exe")
        val detected = EngineScanner.Detection(EngineType.PC, 40, "DIR")
        val dirFiles = ManualEngineResolver.DirFiles { listOf("Game.PCK", "game.pck") }

        val resolved = ManualEngineResolver.resolveFields(saved, EngineType.GODOT4, detected, dirFiles)

        assertEquals(EngineType.GODOT4, resolved.engine)
        assertEquals("game.pck", resolved.launchTarget)
        assertEquals("internal.godot4", resolved.externalModuleAlias)
        assertNull(resolved.launchFile)
    }

    @Test
    fun manualRpgMakerPicksRgssArchiveAndMatchingRuntime() {
        val saved = game(EngineType.UNKNOWN, launchTarget = "")
        val detected = EngineScanner.Detection(EngineType.UNKNOWN, 0, "")
        val dirFiles = ManualEngineResolver.DirFiles { listOf("Game.exe", "Game.rgss3a") }

        val resolved = ManualEngineResolver.resolveFields(saved, EngineType.RPGMAKER, detected, dirFiles)

        assertEquals(EngineType.RPGMAKER, resolved.engine)
        assertEquals("Game.rgss3a", resolved.launchTarget)
        assertEquals("internal.rpgmvxace", resolved.externalModuleAlias)
    }

    @Test
    fun manualRpgMakerWithoutArchiveLeavesRuntimeToHost() {
        val saved = game(EngineType.UNKNOWN, launchTarget = "")
        val detected = EngineScanner.Detection(EngineType.UNKNOWN, 0, "")

        val resolved = ManualEngineResolver.resolveFields(saved, EngineType.RPGMAKER, detected)

        assertEquals(EngineType.RPGMAKER, resolved.engine)
        assertEquals(EngineScanner.LAUNCH_TARGET_GAME_DIR, resolved.launchTarget)
        assertNull(resolved.externalModuleAlias)
    }

    @Test
    fun directoryFilesAreOnlyListedForEnginesThatNeedAnEntry() {
        var listed = false
        val dirFiles = ManualEngineResolver.DirFiles { listed = true; listOf("game.pck") }
        val saved = game(EngineType.PC, launchTarget = "DIR", launchFile = "game.exe")
        val detected = EngineScanner.Detection(EngineType.ONS, 90, "DIR")

        ManualEngineResolver.resolveFields(saved, EngineType.ONS, detected, dirFiles)

        assertFalse(listed)
    }

    @Test
    fun manualImpactoKeepsUiLanguageProfileChoice() {
        val saved = game(EngineType.PC, launchTarget = "DIR", launchFile = "game.exe")
        val detected = EngineScanner.Detection(
            EngineType.IMPACTO, 90, "mo6tw-pc",
            launchTargetChoices = listOf("mo6tw-pc", "mo6tw-pc-zhs"),
        )

        val resolved = ManualEngineResolver.resolveFields(saved, EngineType.IMPACTO, detected, uiLanguageTag = "zh-CN")

        assertEquals(EngineType.IMPACTO, resolved.engine)
        assertEquals("mo6tw-pc-zhs", resolved.launchTarget)
    }

    @Test
    fun manualRpgMakerLeavesAliasToHost() {
        val saved = game(EngineType.UNKNOWN, launchTarget = "")
        val detected = EngineScanner.Detection(EngineType.UNKNOWN, 0, "")

        val resolved = ManualEngineResolver.resolveFields(saved, EngineType.RPGMAKER, detected)

        assertEquals(EngineType.RPGMAKER, resolved.engine)
        assertNull(resolved.externalModuleAlias)
    }

    @Test
    fun resolvingBackToAutoRestoresDetection() {
        val saved = game(EngineType.PC, launchTarget = "DIR", launchFile = "game.exe")
        val detected = EngineScanner.Detection(EngineType.ONS, 90, "DIR")

        val resolved = ManualEngineResolver.resolveFields(saved, EngineType.ONS, detected)

        assertEquals(EngineType.ONS, resolved.engine)
        assertEquals("DIR", resolved.launchTarget)
        assertNull(resolved.launchFile)
    }
}
