package com.tyranor.next.core.game.launch

import com.tyranor.next.core.engine.EngineType
import com.tyranor.next.core.game.model.ScanGame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class WinlatorFallbackPolicyTest {

    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun onlyCmvBgiAndArtemisCanFallback() {
        assertTrue(WinlatorFallbackPolicy.shouldUse(EngineType.CMVS, setOf("CMVS")))
        assertTrue(WinlatorFallbackPolicy.shouldUse(EngineType.ETHORNELL, setOf("ETHORNELL")))
        assertTrue(WinlatorFallbackPolicy.shouldUse(EngineType.ARTEMIS, setOf("ARTEMIS")))
        assertFalse(WinlatorFallbackPolicy.shouldUse(EngineType.CMVS, setOf("ARTEMIS")))
        assertFalse(WinlatorFallbackPolicy.shouldUse(EngineType.UNITY, setOf("UNITY")))
        assertFalse(WinlatorFallbackPolicy.shouldUse(EngineType.RENPY, setOf("RENPY")))
    }

    @Test
    fun artemisDefaultsToJapaneseLocaleButExplicitValueWins() {
        assertEquals("ja_JP.UTF-8", WinlatorFallbackPolicy.lcAll(EngineType.ARTEMIS, ""))
        assertEquals("zh_CN.UTF-8", WinlatorFallbackPolicy.lcAll(EngineType.ARTEMIS, "zh_CN.UTF-8"))
        assertEquals("", WinlatorFallbackPolicy.lcAll(EngineType.CMVS, ""))
        assertEquals("ja_JP.UTF-8", WinlatorFallbackPolicy.lcAll(EngineType.ETHORNELL, "ja_JP.UTF-8"))
    }

    @Test
    fun cmvsSkipsCheckerConfigInstallerAndPrefersChineseEntry() {
        val dir = temp.newFolder("CMVS-sample")
        for (name in listOf(
            "cmvsCheck32.exe", "cmvsConfig32.exe", "cmvsInst32.exe",
            "cmvs32_CHS.exe", "cmvs32.exe", "start32.exe",
        )) {
            temp.newFile("CMVS-sample/$name")
        }
        assertEquals("cmvs32_CHS.exe", WinlatorFallbackPolicy.resolveExeName(game(EngineType.CMVS), dir.path))
    }

    @Test
    fun bgiPrefersChinesePatchedExecutable() {
        val dir = temp.newFolder("BGI-sample")
        for (name in listOf("amegure.exe", "amegure_chs.exe", "BGIForInstalling.exe", "Uninstaller.exe")) {
            temp.newFile("BGI-sample/$name")
        }
        assertEquals("amegure_chs.exe", WinlatorFallbackPolicy.resolveExeName(game(EngineType.ETHORNELL), dir.path))

        val friendDir = temp.newFolder("BGI-friend")
        for (name in listOf("フレラバ.exe", "FriendtoLoverCHS.exe", "BHVC.exe", "Uninstaller.exe")) {
            temp.newFile("BGI-friend/$name")
        }
        assertEquals(
            "FriendtoLoverCHS.exe",
            WinlatorFallbackPolicy.resolveExeName(game(EngineType.ETHORNELL), friendDir.path),
        )
    }

    @Test
    fun chineseBgiPackagingIsDetectedByNameOrEnigmaMarker() {
        val byExe = temp.newFolder("BGI-chs-auto")
        temp.newFile("BGI-chs-auto/amegure.exe")
        temp.newFile("BGI-chs-auto/amegure_chs.exe")
        assertTrue(WinlatorFallbackPolicy.isChineseBgiPackaging(byExe.path))

        val byMarker = temp.newFolder("BGI-enigma-auto")
        temp.newFile("BGI-enigma-auto/amegure.exe")
        temp.newFile("BGI-enigma-auto/scenario.enigma1")
        assertTrue(WinlatorFallbackPolicy.isChineseBgiPackaging(byMarker.path))

        val japanese = temp.newFolder("BGI-jp-auto")
        temp.newFile("BGI-jp-auto/amegure.exe")
        assertFalse(WinlatorFallbackPolicy.isChineseBgiPackaging(japanese.path))
    }

    @Test
    fun bgiWithoutChineseExecutableStillUsesApprovedMainExecutable() {
        val dir = temp.newFolder("BGI-jp")
        for (name in listOf("amegure.exe", "BHVC.exe", "Setup.exe", "Uninstaller.exe")) {
            temp.newFile("BGI-jp/$name")
        }
        assertEquals("amegure.exe", WinlatorFallbackPolicy.resolveExeName(game(EngineType.ETHORNELL), dir.path))
    }

    @Test
    fun explicitLaunchFileWinsOverEngineSpecificOrdering() {
        val dir = temp.newFolder("Manual-entry")
        for (name in listOf("cmvs32_CHS.exe", "cmvs32.exe", "player.exe")) {
            temp.newFile("Manual-entry/$name")
        }
        val game = game(EngineType.CMVS).copy(launchFile = "player.exe")
        assertEquals("player.exe", WinlatorFallbackPolicy.resolveExeName(game, dir.path))
    }

    @Test
    fun artemisUsesNormalMainExecutableResolution() {
        val dir = temp.newFolder("Henpri")
        for (name in listOf("HENPRI.exe", "start.exe", "Bhvc.exe")) {
            temp.newFile("Henpri/$name")
        }
        assertEquals("HENPRI.exe", WinlatorFallbackPolicy.resolveExeName(game(EngineType.ARTEMIS), dir.path))
    }

    private fun game(engine: EngineType): ScanGame =
        ScanGame(title = "sample", uri = "file:///sample", engine = engine, launchTarget = "")
}
