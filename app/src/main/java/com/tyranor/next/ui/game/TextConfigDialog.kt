package com.tyranor.next.ui.game

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tyranor.next.R
import com.tyranor.next.core.engine.EngineType
import com.tyranor.next.core.game.launch.GameTextLanguage
import com.tyranor.next.core.game.launch.GameTextLocaleDetector
import com.tyranor.next.core.game.model.ScanGame
import com.tyranor.next.core.settings.EngineSettingsStore
import com.tyranor.next.core.settings.PerGameSettingsStore
import com.tyranor.next.ui.common.AppAlertDialog
import com.tyranor.next.ui.common.AppRadioRow
import com.tyranor.next.ui.common.DialogActionButton
import com.tyranor.next.ui.common.DialogActionRole
import com.tyranor.next.ui.common.notice.AppNotice
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Per-game text recovery window.
 *
 * Winlator's LC_ALL fixes desktop-engine code pages, while each native engine has its own
 * NLS/encoding override. Only the current game is changed; null always means "follow the
 * automatic/global setting".
 */
@Composable
internal fun TextConfigDialog(
    game: ScanGame,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val spec = engineEncodingSpec(game.engine)
    var loading by remember(game.uri) { mutableStateOf(true) }
    var saving by remember(game.uri) { mutableStateOf(false) }
    var language by remember(game.uri) { mutableStateOf(GameTextLanguage.UNKNOWN) }
    var winlatorLocale by remember(game.uri) { mutableStateOf<String?>(null) }
    var engineEncoding by remember(game.uri) { mutableStateOf<String?>(null) }
    val savedMessage = stringResource(R.string.text_fix_saved)

    LaunchedEffect(game.uri) {
        val loaded = withContext(Dispatchers.IO) {
            val currentEngineEncoding = when {
                spec == null -> null
                spec.ons -> PerGameSettingsStore.loadOnsOverride(context, game.uri)
                    ?.optString("encoding")
                    ?.takeIf { it.isNotBlank() }
                spec.key != null -> PerGameSettingsStore.getStr(context, game.uri, spec.key)
                else -> null
            }
            Triple(
                GameTextLocaleDetector.detect(context, game),
                PerGameSettingsStore.getStr(context, game.uri, PerGameSettingsStore.F_WINLATOR_LC_ALL),
                currentEngineEncoding,
            )
        }
        language = loaded.first
        winlatorLocale = loaded.second
        engineEncoding = loaded.third
        loading = false
    }

    val detectedLabel = stringResource(
        when (language) {
            GameTextLanguage.CHINESE -> R.string.text_fix_detected_chinese
            GameTextLanguage.JAPANESE -> R.string.text_fix_detected_japanese
            GameTextLanguage.KOREAN -> R.string.text_fix_detected_korean
            GameTextLanguage.UNKNOWN -> R.string.text_fix_detected_unknown
        },
    )
    val winlatorOptions = listOf(
        null to R.string.text_fix_auto,
        EngineSettingsStore.WINLATOR_LOCALES[1] to R.string.text_fix_zh,
        EngineSettingsStore.WINLATOR_LOCALES[0] to R.string.text_fix_ja,
        EngineSettingsStore.WINLATOR_LOCALES[4] to R.string.text_fix_ko,
        EngineSettingsStore.WINLATOR_LOCALES[3] to R.string.text_fix_en,
    )

    AppAlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(stringResource(R.string.text_fix_title), style = MaterialTheme.typography.titleMedium) },
        text = {
            if (loading) {
                Box(Modifier.fillMaxWidth().heightIn(min = 120.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 430.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        stringResource(R.string.text_fix_detected, detectedLabel),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        stringResource(R.string.text_fix_winlator_locale),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 12.dp, bottom = 2.dp),
                    )
                    winlatorOptions.forEach { (value, label) ->
                        AppRadioRow(
                            selected = winlatorLocale == value,
                            label = stringResource(label),
                            onClick = { winlatorLocale = value },
                        )
                    }
                    if (spec != null) {
                        Text(
                            stringResource(spec.titleRes),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(top = 12.dp, bottom = 2.dp),
                        )
                        spec.options.forEach { option ->
                            AppRadioRow(
                                selected = engineEncoding == option.value,
                                label = stringResource(option.labelRes),
                                onClick = { engineEncoding = option.value },
                            )
                        }
                    } else {
                        Text(
                            stringResource(R.string.text_fix_no_engine_encoding),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                    Text(
                        stringResource(R.string.text_fix_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
            }
        },
        actions = listOf(
            DialogActionButton(
                text = stringResource(R.string.common_confirm),
                role = DialogActionRole.Primary,
                enabled = !loading && !saving,
                onClick = {
                    saving = true
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            PerGameSettingsStore.setStr(
                                context, game.uri,
                                PerGameSettingsStore.F_WINLATOR_LC_ALL, winlatorLocale,
                            )
                            if (spec != null) {
                                if (spec.ons) {
                                    val ons = PerGameSettingsStore.loadOnsOverride(context, game.uri)
                                        ?: JSONObject()
                                    if (engineEncoding == null) ons.remove("encoding")
                                    else ons.put("encoding", engineEncoding)
                                    PerGameSettingsStore.setOnsOverride(context, game.uri, ons)
                                } else if (spec.key != null) {
                                    PerGameSettingsStore.setStr(context, game.uri, spec.key, engineEncoding)
                                }
                            }
                        }
                        saving = false
                        AppNotice.makeText(context, savedMessage, Toast.LENGTH_SHORT, AppNotice.Kind.Info).show()
                        onSaved()
                    }
                },
            ),
            DialogActionButton(
                text = stringResource(R.string.common_cancel),
                role = DialogActionRole.Cancel,
                enabled = !saving,
                onClick = onDismiss,
            ),
        ),
    )
}

private data class TextEncodingOption(val value: String?, @StringRes val labelRes: Int)

private data class EngineEncodingSpec(
    @StringRes val titleRes: Int,
    val options: List<TextEncodingOption>,
    val key: String? = null,
    val ons: Boolean = false,
)

/**
 * Existing engine-level NLS/encoding capabilities. Engines whose format is fixed (for example
 * Kirikiri/Tyrano/Ren'Py UTF-8 text) intentionally have no fake selector here.
 */
private fun engineEncodingSpec(engine: EngineType): EngineEncodingSpec? = when (engine) {
    EngineType.ONS -> EngineEncodingSpec(
        titleRes = R.string.text_fix_ons_encoding,
        ons = true,
        options = listOf(
            TextEncodingOption(null, R.string.text_fix_follow_global),
            TextEncodingOption("gbk", R.string.text_fix_gbk),
            TextEncodingOption("sjis", R.string.text_fix_sjis),
            TextEncodingOption("utf8", R.string.engine_settings_fvp_nls_utf8),
        ),
    )
    EngineType.ETHORNELL -> EngineEncodingSpec(
        titleRes = R.string.text_fix_ethornell_nls,
        key = PerGameSettingsStore.F_ETHORNELL_NLS,
        options = listOf(
            TextEncodingOption(null, R.string.text_fix_follow_global),
            TextEncodingOption(EngineSettingsStore.ETHORNELL_NLS_SJIS, R.string.text_fix_sjis),
            TextEncodingOption(EngineSettingsStore.ETHORNELL_NLS_GBK, R.string.text_fix_gbk),
        ),
    )
    EngineType.FVP -> EngineEncodingSpec(
        titleRes = R.string.text_fix_fvp_nls,
        key = PerGameSettingsStore.F_FVP_NLS,
        options = listOf(
            TextEncodingOption(null, R.string.text_fix_follow_global),
            TextEncodingOption(EngineSettingsStore.FVP_NLS_SJIS, R.string.engine_settings_fvp_nls_sjis),
            TextEncodingOption(EngineSettingsStore.FVP_NLS_GBK, R.string.engine_settings_fvp_nls_gbk),
            TextEncodingOption(EngineSettingsStore.FVP_NLS_UTF8, R.string.engine_settings_fvp_nls_utf8),
        ),
    )
    EngineType.SOFTPAL -> EngineEncodingSpec(
        titleRes = R.string.text_fix_sena_nls,
        key = PerGameSettingsStore.F_SENA_NLS,
        options = listOf(
            TextEncodingOption(null, R.string.text_fix_follow_global),
            TextEncodingOption(EngineSettingsStore.SENA_NLS_SJIS, R.string.engine_settings_softpal_nls_sjis),
            TextEncodingOption(EngineSettingsStore.SENA_NLS_GBK, R.string.engine_settings_softpal_nls_gbk),
            TextEncodingOption(EngineSettingsStore.SENA_NLS_UTF8, R.string.engine_settings_softpal_nls_utf8),
        ),
    )
    EngineType.REALLIVE, EngineType.AVG32, EngineType.UK2 -> EngineEncodingSpec(
        titleRes = R.string.text_fix_fb_nls,
        key = PerGameSettingsStore.F_FB_NLS,
        options = listOf(
            TextEncodingOption(null, R.string.text_fix_follow_global),
            TextEncodingOption(EngineSettingsStore.FB_NLS_AUTO, R.string.engine_settings_fb_nls_auto),
            TextEncodingOption(EngineSettingsStore.FB_NLS_SJIS, R.string.engine_settings_fb_nls_sjis),
            TextEncodingOption(EngineSettingsStore.FB_NLS_GBK, R.string.engine_settings_fb_nls_gbk),
            TextEncodingOption(EngineSettingsStore.FB_NLS_BIG5, R.string.engine_settings_fb_nls_big5),
            TextEncodingOption(EngineSettingsStore.FB_NLS_UTF8, R.string.engine_settings_fb_nls_utf8),
            TextEncodingOption(EngineSettingsStore.FB_NLS_KOREAN, R.string.engine_settings_fb_nls_korean),
        ),
    )
    EngineType.XSYS4 -> EngineEncodingSpec(
        titleRes = R.string.text_fix_xsys4_encoding,
        key = PerGameSettingsStore.F_XSYS4_ENCODING,
        options = listOf(
            TextEncodingOption(null, R.string.text_fix_follow_global),
            TextEncodingOption(EngineSettingsStore.XSYS4_ENCODING_AUTO, R.string.engine_settings_fb_nls_auto),
            TextEncodingOption(EngineSettingsStore.XSYS4_ENCODING_SJIS, R.string.engine_settings_xsys4_encoding_sjis),
            TextEncodingOption(EngineSettingsStore.XSYS4_ENCODING_GBK, R.string.engine_settings_xsys4_encoding_gbk),
        ),
    )
    EngineType.EASYRPG -> EngineEncodingSpec(
        titleRes = R.string.text_fix_easyrpg_encoding,
        key = PerGameSettingsStore.F_EASYRPG_ENCODING,
        options = listOf(
            TextEncodingOption(null, R.string.text_fix_follow_global),
            TextEncodingOption("auto", R.string.engine_settings_easyrpg_encoding_auto),
            TextEncodingOption("932", R.string.engine_settings_easyrpg_encoding_932),
            TextEncodingOption("936", R.string.engine_settings_easyrpg_encoding_936),
            TextEncodingOption("950", R.string.engine_settings_easyrpg_encoding_950),
            TextEncodingOption("949", R.string.engine_settings_easyrpg_encoding_949),
            TextEncodingOption("1252", R.string.engine_settings_easyrpg_encoding_1252),
            TextEncodingOption("1251", R.string.engine_settings_easyrpg_encoding_1251),
            TextEncodingOption("65001", R.string.engine_settings_easyrpg_encoding_65001),
        ),
    )
    EngineType.SIGLUS -> EngineEncodingSpec(
        titleRes = R.string.text_fix_siglus_language,
        key = PerGameSettingsStore.F_SIGLUS_LANGUAGE,
        options = listOf(
            TextEncodingOption(null, R.string.text_fix_follow_global),
            TextEncodingOption(EngineSettingsStore.SIGLUS_LANGUAGE_JP, R.string.engine_settings_siglus_language_value_jp),
            TextEncodingOption(EngineSettingsStore.SIGLUS_LANGUAGE_EN, R.string.engine_settings_siglus_language_value_en),
            TextEncodingOption(EngineSettingsStore.SIGLUS_LANGUAGE_ZH, R.string.engine_settings_siglus_language_value_zh),
            TextEncodingOption(EngineSettingsStore.SIGLUS_LANGUAGE_ZHTW, R.string.engine_settings_siglus_language_value_zhtw),
            TextEncodingOption(EngineSettingsStore.SIGLUS_LANGUAGE_DE, R.string.engine_settings_siglus_language_value_de),
            TextEncodingOption(EngineSettingsStore.SIGLUS_LANGUAGE_ES, R.string.engine_settings_siglus_language_value_es),
            TextEncodingOption(EngineSettingsStore.SIGLUS_LANGUAGE_FR, R.string.engine_settings_siglus_language_value_fr),
            TextEncodingOption(EngineSettingsStore.SIGLUS_LANGUAGE_ID, R.string.engine_settings_siglus_language_value_id),
        ),
    )
    else -> null
}
