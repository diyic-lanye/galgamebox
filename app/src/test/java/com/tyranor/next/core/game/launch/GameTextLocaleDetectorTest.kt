package com.tyranor.next.core.game.launch

import com.tyranor.next.core.engine.EngineType
import org.junit.Assert.assertEquals
import org.junit.Test

/** Locale inference used for Winlator text handling. */
class GameTextLocaleDetectorTest {
    @Test
    fun detectsChineseExecutableSuffix() {
        assertEquals(
            GameTextLanguage.CHINESE,
            GameTextLocaleDetector.detect("樱之诗", "BGI.chs.exe", "樱之诗", "BGI.chs.exe BGI.exe", EngineType.PC),
        )
    }

    @Test
    fun detectsChinesePackagingMarker() {
        assertEquals(
            GameTextLanguage.CHINESE,
            GameTextLocaleDetector.detect("【PC硬盘】【官中】某游戏", "game.exe", "某游戏", "", EngineType.PC),
        )
    }

    @Test
    fun originalEthornellDefaultsToJapanese() {
        assertEquals(
            GameTextLanguage.JAPANESE,
            GameTextLocaleDetector.detect("サクラノ詩", "BGI.exe", "サクラノ詩", "BGI.exe", EngineType.ETHORNELL),
        )
    }

    @Test
    fun explicitJapaneseAndKoreanMarkers() {
        assertEquals(
            GameTextLanguage.JAPANESE,
            GameTextLocaleDetector.detect("Game", "game_jp.exe", "Game", "", EngineType.PC),
        )
        assertEquals(
            GameTextLanguage.KOREAN,
            GameTextLocaleDetector.detect("Game", "game_kr.exe", "Game", "", EngineType.PC),
        )
    }

    @Test
    fun unknownPcStaysUnknown() {
        assertEquals(
            GameTextLanguage.UNKNOWN,
            GameTextLocaleDetector.detect("Some Game", "game.exe", "Some Game", "game.exe", EngineType.PC),
        )
    }
}
