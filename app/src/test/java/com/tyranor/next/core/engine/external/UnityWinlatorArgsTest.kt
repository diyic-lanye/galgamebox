package com.tyranor.next.core.engine.external

import com.tyranor.next.core.engine.EngineType
import org.junit.Assert.assertEquals
import org.junit.Test

class UnityWinlatorArgsTest {

    @Test
    fun onlyUnityReceivesWindowArgs() {
        assertEquals("", UnityWinlatorArgs.execArgs(EngineType.PC, ""))
        assertEquals("", UnityWinlatorArgs.execArgs(EngineType.KIRIKIRI_WINLATOR, "1600x900"))
        assertEquals("", UnityWinlatorArgs.execArgs(EngineType.CATSYSTEM2, "1920x1080"))
    }

    @Test
    fun defaultsTo1080pWithoutScreenSize() {
        assertEquals(
            "-screen-width 1920 -screen-height 1080 -screen-fullscreen 1",
            UnityWinlatorArgs.execArgs(EngineType.UNITY, ""),
        )
    }

    @Test
    fun followsConfiguredScreenSize() {
        assertEquals(
            "-screen-width 1600 -screen-height 900 -screen-fullscreen 1",
            UnityWinlatorArgs.execArgs(EngineType.UNITY, "1600x900"),
        )
    }

    @Test
    fun malformedScreenSizeFallsBackTo1080p() {
        for (size in listOf("", "auto", "x", "0x0", "319x200", "1920x")) {
            assertEquals(
                "-screen-width 1920 -screen-height 1080 -screen-fullscreen 1",
                UnityWinlatorArgs.execArgs(EngineType.UNITY, size),
            )
        }
    }
}
