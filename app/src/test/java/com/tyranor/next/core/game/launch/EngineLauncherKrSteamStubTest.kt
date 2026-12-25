package com.tyranor.next.core.game.launch

import com.tyranor.next.core.settings.EngineSettingsStore
import java.io.File
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Kirikiri overlay 脚本：Steam 兼容桩、FBF 桩、移植计划与旧托管块清理。
 */
class EngineLauncherKrSteamStubTest {
    @Test
    fun steamStubDeclaresUniqueMethodsAndCoversSteamApi() {
        val script = EngineLauncher.krSteamStubClassScript("CTyranorKrSteam", "Steam")
        val methods = Regex("""(?m)^function\s+(\w+)\s*\(""")
            .findAll(script)
            .map { it.groupValues[1] }
            .toList()

        // TJS2 不支持同名重载，重复定义会覆盖或让整段脚本加载失败。
        assertEquals(methods.size, methods.toSet().size)
        val expected = listOf(
            "CTyranorKrSteam", "requestInitialize", "RequestInitialize", "getAchievement", "GetAchievement",
            "getLanguage", "GetLanguage", "GetUserLanguage", "getCurrentGameLanguage",
            "GetCurrentGameLanguage", "getAvailableGameLanguages", "GetAvailableGameLanguages",
            "isSteamRunning", "IsSteamRunning", "IsSubscribed", "IsSubscribedApp", "isSubscribedApp",
            "isDLCInstalled", "IsDLCInstalled", "SetAchievement", "setAchievement", "ClearAchievement",
            "clearAchievement", "IndicateAchievementProgress", "StoreStats", "ResetAllStats", "Init",
            "init", "Shutdown", "shutdown", "RestartAppIfNecessary", "IsOverlayEnabled",
            "ActivateGameOverlay", "ActivateGameOverlayToWebPage",
        )
        expected.forEach { assertTrue("missing $it", it in methods) }
    }

    @Test
    fun steamStubReportsUnavailableSteamAndDispatchesAchievementByIdType() {
        val script = EngineLauncher.krSteamStubClassScript("CTyranorKrSteam", "Steam")

        assertTrue(script.contains("property initialized {\ngetter { return false; }\n}"))
        assertTrue(script.contains("property achievementsCount {\ngetter { return 0; }\n}"))
        assertTrue(script.contains("typeof arg == \"Integer\" || typeof arg == \"Real\""))
        assertTrue(script.contains("return %[ach: \"\", name: \"\", achieved: false, unlocked: false, id: arg];"))
        assertTrue(script.contains("function isSteamRunning() { return false; }"))
        assertTrue(script.contains("function setAchievement(name) { return false; }"))
        assertFalse(script.contains("function setAchievement(name) { return true; }"))
        assertTrue(script.contains("function getLanguage() { return \"schinese\"; }"))
        assertTrue(script.contains("function requestInitialize() { return true; }"))
    }

    @Test
    fun steamGlobalIsAssignedOnlyWhenAbsentOrVoid() {
        val script = EngineLauncher.krSteamStubClassScript("CTyranorKrSteam", "Steam")

        val guarded = "if (typeof global.Steam == \"undefined\" || typeof global.Steam == \"void\") {\n" +
            "global.Steam = new CTyranorKrSteam();\n}"
        assertTrue(script.contains(guarded))
        assertFalse(
            "顶层无条件赋值会覆盖游戏或补丁已建立的 global.Steam",
            Regex("""(?m)^global\.Steam = new CTyranorKrSteam\(\);""").findAll(script).count() > 1,
        )
    }

    @Test
    fun fbfStubUsesGuardAndLegacyUnguardedLiteralIsRemoved() {
        val current = EngineLauncher.krFbfSteamStubScript()
        assertTrue(current.contains("class CFBFSteam"))
        assertTrue(current.contains("if (typeof global.FBFSteam == \"undefined\" || typeof global.FBFSteam == \"void\") {\n" +
            "global.FBFSteam = new CFBFSteam();\n}"))
        assertFalse(
            "新桩不应无条件覆盖 FBFSteam",
            Regex("""(?m)^global\.FBFSteam = new CFBFSteam\(\);""").findAll(current).count() > 1,
        )

        val legacy = legacyFbfStub()
        assertTrue(legacy.contains("global.FBFSteam = new CFBFSteam();"))
        val user = "// user patch\nvar __userValue = 1;\n"
        val cleaned = EngineLauncher.stripTyranorManagedKrPatchBlocks(
            (legacy + user).toByteArray(StandardCharsets.UTF_8),
        )
        assertFalse(String(cleaned, StandardCharsets.UTF_8).contains("class CFBFSteam"))
        assertEquals(user, String(cleaned, StandardCharsets.UTF_8))
    }

    @Test
    fun currentFbfStubIsRemovedByCleanup() {
        val current = EngineLauncher.krFbfSteamStubScript()
        val user = "// user patch\n"
        val cleaned = EngineLauncher.stripTyranorManagedKrPatchBlocks(
            (current + user).toByteArray(StandardCharsets.UTF_8),
        )
        assertEquals(user, String(cleaned, StandardCharsets.UTF_8))
    }

    @Test
    fun overlayPlanFollowsModeUserContentFbfPluginAndSteamScan() {
        val off = EngineLauncher.planKrPatchOverlay(
            EngineSettingsStore.KR_PATCH_OVERLAY_OFF, hadUserContent = true,
            hasFbfSteamPlugin = true, gameUsesSteam = true,
        )
        assertTrue(off.isEmpty)

        val autoNoUser = EngineLauncher.planKrPatchOverlay(
            EngineSettingsStore.KR_PATCH_OVERLAY_AUTO, hadUserContent = false,
            hasFbfSteamPlugin = false, gameUsesSteam = false,
        )
        assertTrue(autoNoUser.includeBasicPatch)
        assertFalse(autoNoUser.includeSteamStub)
        assertFalse(autoNoUser.includeFbfSteamStub)

        val autoUserNoSteam = EngineLauncher.planKrPatchOverlay(
            EngineSettingsStore.KR_PATCH_OVERLAY_AUTO, hadUserContent = true,
            hasFbfSteamPlugin = false, gameUsesSteam = false,
        )
        assertTrue(autoUserNoSteam.isEmpty)

        // 用户自带 patch.tjs 时 AUTO 不追加基础补丁，但游戏确实引用 krkrsteam 时仍注入桩。
        val autoUserSteam = EngineLauncher.planKrPatchOverlay(
            EngineSettingsStore.KR_PATCH_OVERLAY_AUTO, hadUserContent = true,
            hasFbfSteamPlugin = false, gameUsesSteam = true,
        )
        assertFalse(autoUserSteam.includeBasicPatch)
        assertTrue(autoUserSteam.includeSteamStub)

        val forceAll = EngineLauncher.planKrPatchOverlay(
            EngineSettingsStore.KR_PATCH_OVERLAY_FORCE, hadUserContent = true,
            hasFbfSteamPlugin = true, gameUsesSteam = true,
        )
        assertTrue(forceAll.includeBasicPatch)
        assertTrue(forceAll.includeSteamStub)
        assertTrue(forceAll.includeFbfSteamStub)

        val autoFbf = EngineLauncher.planKrPatchOverlay(
            EngineSettingsStore.KR_PATCH_OVERLAY_AUTO, hadUserContent = false,
            hasFbfSteamPlugin = true, gameUsesSteam = false,
        )
        assertTrue(autoFbf.includeBasicPatch)
        assertTrue(autoFbf.includeFbfSteamStub)
        assertFalse(autoFbf.includeSteamStub)
    }

    @Test
    fun composePutsSteamStubBeforeUserPatchAndBasicPatchAfter() {
        val user = "// user patch\n".toByteArray(StandardCharsets.UTF_8)
        val plan = EngineLauncher.planKrPatchOverlay(
            EngineSettingsStore.KR_PATCH_OVERLAY_FORCE, hadUserContent = true,
            hasFbfSteamPlugin = true, gameUsesSteam = true, hasFontsDirectory = true,
        )
        val output = String(
            EngineLauncher.composeKrPatchOverlay(user, Charsets.UTF_8, plan),
            StandardCharsets.UTF_8,
        )
        val steamAt = output.indexOf("class CTyranorKrSteam")
        val fbfAt = output.indexOf("class CFBFSteam")
        val userAt = output.indexOf("// user patch")
        val basicAt = output.indexOf("// TYRANOR_NEXT_KRKR_PATCH_OVERLAY_V1")
        assertTrue("steam stub should exist", steamAt >= 0)
        assertTrue("fbf stub should exist", fbfAt >= 0)
        assertTrue("steam stub before user patch", steamAt < userAt)
        assertTrue("fbf stub after user patch", fbfAt > userAt)
        assertTrue("basic patch after user patch", userAt < basicAt)
        assertTrue("font fallback in basic patch", output.contains("Storages.dirlist(System.exePath + \"fonts/\")"))
        assertTrue("basic patch keeps kirikiroid2 link", output.contains("Plugins.link(\"kirikiroid2.dll\");"))
    }

    @Test
    fun composeNormalizesBaseEncodingToUtf8AndEmptyPlanReturnsBase() {
        val user = "// 用户补丁\n".toByteArray(StandardCharsets.UTF_16LE)
        val plan = EngineLauncher.planKrPatchOverlay(
            EngineSettingsStore.KR_PATCH_OVERLAY_AUTO, hadUserContent = false,
            hasFbfSteamPlugin = false, gameUsesSteam = true,
        )
        val output = EngineLauncher.composeKrPatchOverlay(user, Charsets.UTF_16LE, plan)
        assertFalse(
            "合成输出统一为 UTF-8，不再携带 UTF-16 BOM",
            output.size >= 2 && output[0] == 0xFF.toByte() && output[1] == 0xFE.toByte(),
        )
        val decoded = String(output, Charsets.UTF_8)
        assertTrue(decoded.contains("class CTyranorKrSteam"))
        assertTrue(decoded.contains("// 用户补丁"))
        assertTrue(decoded.contains("// TYRANOR_NEXT_KRKR_PATCH_OVERLAY_V1"))

        val base = "// 原样\n".toByteArray(StandardCharsets.UTF_16LE)
        val emptyPlan = EngineLauncher.planKrPatchOverlay(
            EngineSettingsStore.KR_PATCH_OVERLAY_OFF, hadUserContent = true,
            hasFbfSteamPlugin = true, gameUsesSteam = true,
        )
        assertTrue(base.contentEquals(EngineLauncher.composeKrPatchOverlay(base, Charsets.UTF_16LE, emptyPlan)))
    }

    @Test
    fun basicOverlayKeepsMarkerAndKirikiroidPluginLinkWithoutSteamClass() {
        val script = EngineLauncher.krBasicPatchOverlayScript()

        assertTrue(script.contains("// TYRANOR_NEXT_KRKR_PATCH_OVERLAY_V1"))
        assertTrue(script.contains("System.setArgument(\"-debugwin\",\"no\");"))
        assertTrue(script.contains("Plugins.link(\"kirikiroid2.dll\");"))
        assertFalse(
            "字体目录补偿应独立于基础补丁，由 overlay 计划按需注入",
            script.contains("System.addFont(System.exePath + \"fonts/\" + __tyranorKrFontList[__tyranorKrFontIndex], true);"),
        )
        assertFalse(
            "Steam 桩应独立于基础补丁，按需注入",
            script.contains("class CTyranorKrSteam"),
        )
    }

    @Test
    fun steamScanDetectsKrkrsteamReferencesInScriptsAndArchives() {
        val dir = Files.createTempDirectory("kr-steam-scan").toFile()
        try {
            File(dir, "plain.tjs").writeText("var x = 1;", StandardCharsets.UTF_8)
            assertFalse(EngineLauncher.krkrGameUsesSteam(dir))

            File(dir, "game_utf16.xp3").writeBytes(
                "Plugins.link(\"krkrsteam.dll\");".toByteArray(StandardCharsets.UTF_16LE),
            )
            assertTrue(EngineLauncher.krkrGameUsesSteam(dir))

            val big = ByteArray(70 * 1024) { 0x41 } + "krkrsteam".toByteArray(StandardCharsets.UTF_8)
            File(dir, "game_utf16.xp3").delete()
            File(dir, "big.xp3").writeBytes(big)
            assertTrue(EngineLauncher.krkrGameUsesSteam(dir))
        } finally {
            dir.deleteRecursively()
        }
    }

    /** 1.80 及更早版本写入用户 patch.tjs 的旧 FBF 桩精确字面量。 */
    private fun legacyFbfStub(): String = """
        |
        |
        |// TYRANOR_NEXT_FBF_STEAM_STUB_V1
        |class CFBFSteam {
        |function CFBFSteam() {}
        |function finalize() {}
        |function Init() { return true; }
        |function Shutdown() { return true; }
        |function RestartAppIfNecessary(appId) { return false; }
        |function IsSteamRunning() { return true; }
        |function IsSubscribed() { return true; }
        |function IsSubscribedApp(appId) { return true; }
        |function IsDLCInstalled(appId) { return true; }
        |function GetUserLanguage() { return "schinese"; }
        |function GetCurrentGameLanguage() { return "schinese"; }
        |function GetAvailableGameLanguages() { return "schinese,english,japanese"; }
        |function GetPersonaName() { return "Tyranor"; }
        |function GetAppID() { return 0; }
        |function GetSteamID() { return "0"; }
        |function SetAchievement(name) { return true; }
        |function ClearAchievement(name) { return true; }
        |function GetAchievement(name) { return false; }
        |function IndicateAchievementProgress(name, current, max) { return true; }
        |function StoreStats() { return true; }
        |function ResetAllStats(achievementsToo) { return true; }
        |function SetStat(name, value) { return true; }
        |function GetStat(name) { return 0; }
        |function IsOverlayEnabled() { return false; }
        |function ActivateGameOverlay(dialog) { return false; }
        |function ActivateGameOverlayToWebPage(url) { return false; }
        |}
        |global.FBFSteam = new CFBFSteam();
        |
    """.trimMargin()
}
