package com.tyranor.next.core.game.launch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WinlatorTextPatchTest {

    @Test
    fun formatThenParseKeepsAllFields() {
        val config = WinlatorTextPatch.LauncherConfig(
            targetExe = "BGI.chs.exe",
            cwd = "",
            dll = "",
            originalLaunchFile = "BGI.chs.exe",
        )
        assertEquals(config, WinlatorTextPatch.parseLauncherConfig(WinlatorTextPatch.formatLauncherConfig(config)))
    }

    @Test
    fun parseToleratesCrlfAndMissingLines() {
        val config = WinlatorTextPatch.parseLauncherConfig("BGI.chs.exe\r\n.\r\nshim.dll\r\n")
        assertEquals("BGI.chs.exe", config.targetExe)
        assertEquals(".", config.cwd)
        assertEquals("shim.dll", config.dll)
        assertEquals("", config.originalLaunchFile)
    }

    @Test
    fun resolveLaunchPlanUsesLauncherDirectoryForRelativeValues() {
        val plan = WinlatorTextPatch.resolveLaunchPlan(
            "U:\\樱之诗\\gb_launcher.exe",
            WinlatorTextPatch.LauncherConfig(targetExe = "BGI.chs.exe", cwd = "", dll = ""),
        )
        assertEquals("U:\\樱之诗\\BGI.chs.exe", plan.executable)
        assertEquals("U:\\樱之诗\\", plan.workingDir)
        assertEquals("U:\\樱之诗\\shim.dll", plan.dllPath)
    }

    @Test
    fun resolveLaunchPlanKeepsAbsoluteValues() {
        val plan = WinlatorTextPatch.resolveLaunchPlan(
            "W:\\game\\gb_launcher.exe",
            WinlatorTextPatch.LauncherConfig(
                targetExe = "D:\\other\\game.exe",
                cwd = "D:\\cwd",
                dll = "D:\\x\\shim.dll",
            ),
        )
        assertEquals("D:\\other\\game.exe", plan.executable)
        assertEquals("D:\\cwd", plan.workingDir)
        assertEquals("D:\\x\\shim.dll", plan.dllPath)
    }

    @Test
    fun resolveLaunchPlanFallsBackToDefaults() {
        val plan = WinlatorTextPatch.resolveLaunchPlan(
            "W:\\game\\gb_launcher.exe",
            WinlatorTextPatch.LauncherConfig(),
        )
        assertEquals("W:\\game\\BGI.chs.exe", plan.executable)
        assertEquals("W:\\game\\", plan.workingDir)
        assertEquals("W:\\game\\shim.dll", plan.dllPath)
    }

    @Test
    fun resolveLaunchPlanDotCwdMeansLauncherDirectory() {
        val plan = WinlatorTextPatch.resolveLaunchPlan(
            "V:\\rel\\gb_launcher.exe",
            WinlatorTextPatch.LauncherConfig(targetExe = "sub\\game.exe", cwd = ".", dll = "sub\\shim.dll"),
        )
        assertEquals("V:\\rel\\sub\\game.exe", plan.executable)
        assertEquals("V:\\rel\\", plan.workingDir)
        assertEquals("V:\\rel\\sub\\shim.dll", plan.dllPath)
    }

    @Test
    fun resolveLaunchPlanTreatsBackslashPrefixedValuesAsAbsolute() {
        val plan = WinlatorTextPatch.resolveLaunchPlan(
            "W:\\game\\gb_launcher.exe",
            WinlatorTextPatch.LauncherConfig(
                targetExe = "\\other\\BGI.chs.exe",
                cwd = "\\cwd",
                dll = "\\x\\shim.dll",
            ),
        )
        assertEquals("\\other\\BGI.chs.exe", plan.executable)
        assertEquals("\\cwd", plan.workingDir)
        assertEquals("\\x\\shim.dll", plan.dllPath)
    }

    @Test
    fun emptyConfigHasNoOriginalLaunchFile() {
        val config = WinlatorTextPatch.parseLauncherConfig("")
        assertEquals("", config.targetExe)
        assertNull(config.originalLaunchFile.takeIf { it.isNotBlank() })
    }
}
