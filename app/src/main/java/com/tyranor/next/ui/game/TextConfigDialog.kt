package com.tyranor.next.ui.game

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

/**
 * Per-game text recovery window.
 *
 * It exposes the exact two knobs that fix most BGI/PC mojibake: Winlator's LC_ALL and
 * Ethornell's text encoding. The automatic detector remains the default; these overrides
 * only affect the current game and are intentionally visible in one place.
 */
@Composable
internal fun TextConfigDialog(
    game: ScanGame,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var loading by remember(game.uri) { mutableStateOf(true) }
    var saving by remember(game.uri) { mutableStateOf(false) }
    var language by remember(game.uri) { mutableStateOf(GameTextLanguage.UNKNOWN) }
    var winlatorLocale by remember(game.uri) { mutableStateOf<String?>(null) }
    var ethornellNls by remember(game.uri) { mutableStateOf<String?>(null) }
    val savedMessage = stringResource(R.string.text_fix_saved)

    LaunchedEffect(game.uri) {
        val loaded = withContext(Dispatchers.IO) {
            Triple(
                GameTextLocaleDetector.detect(context, game),
                PerGameSettingsStore.getStr(context, game.uri, PerGameSettingsStore.F_WINLATOR_LC_ALL),
                PerGameSettingsStore.getStr(context, game.uri, PerGameSettingsStore.F_ETHORNELL_NLS),
            )
        }
        language = loaded.first
        winlatorLocale = loaded.second
        ethornellNls = loaded.third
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
    val ethornellOptions = listOf(
        null to R.string.text_fix_auto,
        EngineSettingsStore.ETHORNELL_NLS_SJIS to R.string.text_fix_sjis,
        EngineSettingsStore.ETHORNELL_NLS_GBK to R.string.text_fix_gbk,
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
                    Text(
                        stringResource(R.string.text_fix_ethornell_nls),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 12.dp, bottom = 2.dp),
                    )
                    ethornellOptions.forEach { (value, label) ->
                        AppRadioRow(
                            selected = ethornellNls == value,
                            label = stringResource(label),
                            onClick = { ethornellNls = value },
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
                            PerGameSettingsStore.setStr(
                                context, game.uri,
                                PerGameSettingsStore.F_ETHORNELL_NLS, ethornellNls,
                            )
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
