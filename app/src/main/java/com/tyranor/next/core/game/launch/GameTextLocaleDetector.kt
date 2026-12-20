package com.tyranor.next.core.game.launch

import android.content.Context
import com.tyranor.next.core.engine.EngineType
import com.tyranor.next.core.game.model.GamePathUtils
import com.tyranor.next.core.game.model.ScanGame

/** Text/locale classes that commonly cause mojibake in PC visual novels. */
enum class GameTextLanguage { CHINESE, JAPANESE, KOREAN, UNKNOWN }

/**
 * Heuristic language detection for choosing a Winlator locale when the user has not set one.
 *
 * Marker priority is explicit packaging/executable names (`*.chs.exe`, `【官中】`, `日文`, `*.kr.exe`)
 * before title text, because original titles often contain kanji even for Japanese games.
 */
object GameTextLocaleDetector {

    fun detect(context: Context, game: ScanGame): GameTextLanguage {
        val dir = GamePathUtils.resolveLocalPath(context, game.uri)
        val dirName = dir?.substringAfterLast('/')?.substringAfterLast('\\').orEmpty()
        val fileNames = dir?.let { runCatching { java.io.File(it).list()?.joinToString(" ") }.getOrNull() }.orEmpty()
        return detect(game.title, game.launchFile, dirName, fileNames, game.engine)
    }

    /** Pure detector for tests and fallback callers. */
    fun detect(
        title: String?,
        launchFile: String?,
        directoryName: String?,
        fileNames: String?,
        engine: EngineType? = null,
    ): GameTextLanguage {
        val explicit = listOf(title, launchFile, directoryName, fileNames)
            .joinToString(" ")
            .lowercase()
        if (Regex("""(^|[^a-z0-9])(chs|cht|cn|zh|zh_cn|zh_tw)([^a-z0-9]|$)""").containsMatchIn(explicit) ||
            listOf("官中", "汉化", "中文", "简体", "繁体").any { it in explicit }
        ) return GameTextLanguage.CHINESE
        if (Regex("""(^|[^a-z0-9])(jp|ja|jpn)([^a-z0-9]|$)""").containsMatchIn(explicit) ||
            listOf("日文", "日本語", "日语").any { it in explicit }
        ) return GameTextLanguage.JAPANESE
        if (Regex("""(^|[^a-z0-9])(kr|ko|kor)([^a-z0-9]|$)""").containsMatchIn(explicit) ||
            listOf("韩文", "한글").any { it in explicit }
        ) return GameTextLanguage.KOREAN
        // Ethornell/BGI original packages are overwhelmingly Japanese when no localization marker exists.
        if (engine == EngineType.ETHORNELL) return GameTextLanguage.JAPANESE
        return GameTextLanguage.UNKNOWN
    }

    /**
     * Winlator LC_ALL used for a launch. Explicit user/global Winlator settings always win;
     * otherwise choose from detected language so BGI-CHS is not decoded in an English/Japanese locale.
     */
    fun winlatorLocale(context: Context, game: ScanGame, configured: String): String {
        if (configured.isNotBlank()) return configured
        return when (detect(context, game)) {
            GameTextLanguage.CHINESE -> "zh_CN.utf8"
            GameTextLanguage.JAPANESE -> "ja_JP.UTF-8"
            GameTextLanguage.KOREAN -> "ko_KR.UTF-8"
            GameTextLanguage.UNKNOWN ->
                if (game.engine == EngineType.ARTEMIS) "ja_JP.UTF-8" else configured
        }
    }

    /**
     * Native Ethornell defaults to SJIS; Chinese BGI patches need GBK.
     * Explicit GBK is preserved; the default SJIS is upgraded for detected Chinese packages.
     */
    fun ethornellNls(context: Context, game: ScanGame, configured: String): String {
        if (configured.isNotBlank() && configured != "sjis") return configured
        return if (detect(context, game) == GameTextLanguage.CHINESE) "gbk" else configured
    }
}
