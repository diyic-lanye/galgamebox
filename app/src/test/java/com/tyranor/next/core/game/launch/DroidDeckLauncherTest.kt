package com.tyranor.next.core.game.launch

import com.tyranor.next.core.engine.EngineType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** DroidDeck 手动兜底：Steam AppID 识别与可接管的引擎范围（纯逻辑部分）。 */
class DroidDeckLauncherTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun parsesPlainSteamAppIdTxt() {
        assertEquals(2052410, DroidDeckLauncher.parseSteamAppId("2052410\n"))
        assertEquals(2052410, DroidDeckLauncher.parseSteamAppId(" 2052410 "))
    }

    @Test
    fun parsesSteamEmuIniAssignment() {
        assertEquals(123456, DroidDeckLauncher.parseSteamAppId("[Settings]\nAppId=123456\nUserName=player"))
        assertEquals(654321, DroidDeckLauncher.parseSteamAppId("app_id = 654321"))
    }

    @Test
    fun rejectsInvalidOrMissingAppIds() {
        assertNull(DroidDeckLauncher.parseSteamAppId(null))
        assertNull(DroidDeckLauncher.parseSteamAppId(""))
        assertNull(DroidDeckLauncher.parseSteamAppId("0"))
        assertNull(DroidDeckLauncher.parseSteamAppId("2147483648"))
        assertNull(DroidDeckLauncher.parseSteamAppId("steam_appid=abc"))
    }

    @Test
    fun detectsAppIdFromRootAndSteamSettings() {
        val root = temporaryFolder.newFolder()
        root.resolve("steam_settings").mkdirs()
        root.resolve("steam_settings/steam_appid.txt").writeText("777777")

        assertEquals(777777, DroidDeckLauncher.detectSteamAppId(root))
    }

    @Test
    fun detectsAppIdFromSteamEmuIni() {
        val root = temporaryFolder.newFolder()
        root.resolve("steam_emu.ini").writeText("AppId=888888\n")

        assertEquals(888888, DroidDeckLauncher.detectSteamAppId(root))
    }

    @Test
    fun noAppIdReturnsNullAndDoesNotInventOne() {
        val root = temporaryFolder.newFolder()
        root.resolve("game.exe").writeBytes(byteArrayOf(1, 2, 3))

        assertNull(DroidDeckLauncher.detectSteamAppId(root))
    }

    @Test
    fun droidDeckSupportsWindowsEnginesButNotAndroidOrEmulators() {
        assertTrue(DroidDeckLauncher.supports(EngineType.PC))
        assertTrue(DroidDeckLauncher.supports(EngineType.DROIDDECK))
        assertTrue(DroidDeckLauncher.supports(EngineType.KIRIKIRI_WINLATOR))
        assertTrue(DroidDeckLauncher.supports(EngineType.ETHORNELL))
        assertFalse(DroidDeckLauncher.supports(EngineType.ANDROID_APP))
        assertFalse(DroidDeckLauncher.supports(EngineType.PSP))
        assertFalse(DroidDeckLauncher.supports(EngineType.RUNTIME_MODULE))
    }

    @Test
    fun computesDroidDeckAddedGameIdFromFolderNameAndGuestExe() {
        assertEquals(
            "12622736040608661504",
            DroidDeckLauncher.computeAddedGameId(
                "/root/Storage/galgame/Fate stay night REMASTERED/fsn2-win64vc14-release.exe",
                "Fate stay night REMASTERED",
            ),
        )
    }
}
