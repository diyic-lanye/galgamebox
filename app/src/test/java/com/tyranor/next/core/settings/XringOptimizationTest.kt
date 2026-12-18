package com.tyranor.next.core.settings

import com.tyranor.next.core.engine.EngineType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class XringOptimizationTest {

    @Test
    fun recognizesXringO1FromSocIdentity() {
        assertTrue(XringOptimization.isXringO1("XRing", "O1", "O1_asic"))
        assertTrue(XringOptimization.isXringO1("xring", "o1", null))
        assertTrue(XringOptimization.isXringO1("XRING", "XRING O1", "unknown"))
        assertTrue(XringOptimization.isXringO1(null, null, "O1_asic"))
    }

    @Test
    fun doesNotMisidentifyOtherSocs() {
        assertFalse(XringOptimization.isXringO1("Qualcomm", "SM8650", "kalama"))
        assertFalse(XringOptimization.isXringO1("XRing", "O2", "O2_asic"))
        assertFalse(XringOptimization.isXringO1("", "", ""))
    }

    @Test
    fun winlatorKirikiriGetsWined3dAndXringVortekZinkDefaults() {
        assertEquals(
            XringOptimization.WinlatorDefaults(graphicsDriver = "vortek,zink", dxwrapper = "wined3d"),
            XringOptimization.winlatorDefaults(EngineType.KIRIKIRI_WINLATOR, xringO1 = true),
        )
        assertEquals(
            XringOptimization.WinlatorDefaults(graphicsDriver = "", dxwrapper = "wined3d"),
            XringOptimization.winlatorDefaults(EngineType.KIRIKIRI_WINLATOR, xringO1 = false),
        )
    }

    @Test
    fun deviceDefaultsStayInsideTheExistingWinlatorValueDomains() {
        assertTrue(EngineSettingsStore.WINLATOR_GRAPHICS_DRIVERS.contains(EngineSettingsStore.WINLATOR_GRAPHICS_VORTEK_ZINK))
        assertTrue(EngineSettingsStore.WINLATOR_DXWRAPPERS.contains(EngineSettingsStore.WINLATOR_DXWRAPPER_DXVK))
        assertTrue(EngineSettingsStore.WINLATOR_DXWRAPPERS.contains(EngineSettingsStore.WINLATOR_DXWRAPPER_WINED3D))
    }

    @Test
    fun unityGetsXringVortekZinkAndDxvkDefaults() {
        assertEquals(
            XringOptimization.WinlatorDefaults(graphicsDriver = "vortek,zink", dxwrapper = "dxvk"),
            XringOptimization.winlatorDefaults(EngineType.UNITY, xringO1 = true),
        )
        assertEquals(
            XringOptimization.WinlatorDefaults(graphicsDriver = "", dxwrapper = "dxvk"),
            XringOptimization.winlatorDefaults(EngineType.UNITY, xringO1 = false),
        )
    }

    @Test
    fun cmvsGetsXringVortekZinkAndDxvkDefaults() {
        assertEquals(
            XringOptimization.WinlatorDefaults(graphicsDriver = "vortek,zink", dxwrapper = "dxvk"),
            XringOptimization.winlatorDefaults(EngineType.CMVS, xringO1 = true),
        )
        assertEquals(
            XringOptimization.WinlatorDefaults(),
            XringOptimization.winlatorDefaults(EngineType.CMVS, xringO1 = false),
        )
    }

    @Test
    fun artemisGetsXringVortekZinkAndDxvkDefaults() {
        assertEquals(
            XringOptimization.WinlatorDefaults(graphicsDriver = "vortek,zink", dxwrapper = "dxvk"),
            XringOptimization.winlatorDefaults(EngineType.ARTEMIS, xringO1 = true),
        )
        assertEquals(
            XringOptimization.WinlatorDefaults(),
            XringOptimization.winlatorDefaults(EngineType.ARTEMIS, xringO1 = false),
        )
    }

    @Test
    fun otherEnginesKeepContainerDefaults() {
        assertEquals(
            XringOptimization.WinlatorDefaults(),
            XringOptimization.winlatorDefaults(EngineType.CATSYSTEM2, xringO1 = true),
        )
        assertEquals(
            XringOptimization.WinlatorDefaults(),
            XringOptimization.winlatorDefaults(EngineType.KIRIKIRI, xringO1 = true),
        )
    }
}
