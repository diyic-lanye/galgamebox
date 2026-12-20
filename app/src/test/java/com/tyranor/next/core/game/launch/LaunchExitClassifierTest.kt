package com.tyranor.next.core.game.launch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LaunchExitClassifierTest {
    @Test fun normalEngineAndSystemExitsAreIgnored() {
        for (code in listOf(
            "ENGINE_EXIT_NORMAL",
            "ENGINE_EXIT_REPLACED",
            "APP_HOST_REPLACED",
            "SYSTEM_USER_STOPPED",
            "SYSTEM_PACKAGE_UPDATED",
            "SYSTEM_PERMISSION_CHANGED",
            "SYSTEM_EXIT_UNCONFIRMED",
        )) {
            assertTrue(code, LaunchExitClassifier.isNormal(code))
            assertNull(code, LaunchExitClassifier.kindOf(code))
        }
    }

    @Test fun abnormalCodesMapToTheirUserFacingKind() {
        assertEquals(LaunchExitKind.WATCHDOG, LaunchExitClassifier.kindOf("ENGINE_EXIT_WATCHDOG"))
        assertEquals(LaunchExitKind.STARTUP_FAILED, LaunchExitClassifier.kindOf("ENGINE_EXIT_STARTUP_FAILED"))
        assertEquals(LaunchExitKind.PROCESS_INIT_FAILED, LaunchExitClassifier.kindOf("SYSTEM_INITIALIZATION_FAILED"))
        assertEquals(LaunchExitKind.LOW_MEMORY, LaunchExitClassifier.kindOf("SYSTEM_LOW_MEMORY"))
        assertEquals(LaunchExitKind.ANR, LaunchExitClassifier.kindOf("SYSTEM_ANR"))
        assertEquals(LaunchExitKind.NATIVE_CRASH, LaunchExitClassifier.kindOf("SYSTEM_NATIVE_CRASH"))
        assertEquals(LaunchExitKind.JVM_CRASH, LaunchExitClassifier.kindOf("SYSTEM_JVM_CRASH"))
        assertEquals(LaunchExitKind.JVM_CRASH, LaunchExitClassifier.kindOf("JVM_UNCAUGHT_EXCEPTION"))
        assertFalse(LaunchExitClassifier.isNormal("SYSTEM_ANR"))
    }

    @Test fun multipleExitSignalsPreferTheMostSpecificCrash() {
        assertEquals(
            LaunchExitKind.JVM_CRASH,
            LaunchExitClassifier.classify(listOf("ENGINE_EXIT_STARTUP_FAILED", "JVM_UNCAUGHT_EXCEPTION")),
        )
        assertEquals(
            LaunchExitKind.STARTUP_FAILED,
            LaunchExitClassifier.classify(listOf("ENGINE_EXIT_WATCHDOG", "ENGINE_EXIT_STARTUP_FAILED")),
        )
        assertNull(LaunchExitClassifier.classify(listOf("ENGINE_EXIT_NORMAL", "UNKNOWN_CODE")))
    }
}
