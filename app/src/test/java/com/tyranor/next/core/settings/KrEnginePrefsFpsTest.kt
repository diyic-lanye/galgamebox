package com.tyranor.next.core.settings

import com.core.engine.LaunchContract
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class KrEnginePrefsFpsTest {
    private val fpsPref = KrRenderPrefs.ALL.first { it.globalKey == EngineSettingsStore.KEY_KR_FPS_LIMIT }

    @Test
    fun `unset global fps is emitted as explicit 35`() {
        val entry = fpsEntry(globalGetter = { null }, overrideGetter = { null })

        assertEquals("35", entry.getString("v"))
        assertEquals(LaunchContract.SCOPE_GLOBAL, entry.getString("s"))
    }

    @Test
    fun `legacy empty per-game fps override is emitted as 35`() {
        val entry = fpsEntry(
            globalGetter = { key ->
                if (key == EngineSettingsStore.KEY_KR_FPS_LIMIT) "60" else null
            },
            overrideGetter = { pref ->
                if (pref == fpsPref) "" else null
            },
        )

        assertEquals("35", entry.getString("v"))
        assertEquals(LaunchContract.SCOPE_GAME, entry.getString("s"))
    }

    @Test
    fun `invalid global fps falls back to 35`() {
        val entry = fpsEntry(
            globalGetter = { key ->
                if (key == EngineSettingsStore.KEY_KR_FPS_LIMIT) "999" else null
            },
            overrideGetter = { null },
        )

        assertEquals("35", entry.getString("v"))
    }

    @Test
    fun `valid chosen fps is preserved`() {
        val entry = fpsEntry(
            globalGetter = { key ->
                if (key == EngineSettingsStore.KEY_KR_FPS_LIMIT) "45" else null
            },
            overrideGetter = { null },
        )

        assertEquals("45", entry.getString("v"))
    }

    private fun fpsEntry(
        globalGetter: (String) -> String?,
        overrideGetter: (KrRenderPref) -> String?,
    ): JSONObject {
        val json = JSONObject(
            EngineSettingsStore.buildKrEnginePrefsJson(
                globalGetter = globalGetter,
                overrideGetter = overrideGetter,
            ),
        )
        return json.getJSONObject("fps_limit")
    }
}
