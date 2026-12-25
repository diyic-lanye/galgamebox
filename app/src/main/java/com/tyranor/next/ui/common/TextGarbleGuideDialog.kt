package com.tyranor.next.ui.common

import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tyranor.next.R
import com.tyranor.next.core.game.launch.WinlatorTextPatch
import com.tyranor.next.core.game.model.ScanGame
import com.tyranor.next.ui.common.motion.DelayedProgress
import com.tyranor.next.ui.common.notice.AppNotice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * In-app guide to text garbling ("乱码") causes and their fixes.
 *
 * The cause/symptom/fix table is shared by the settings entry and the per-game text fix dialog.
 * When [game] is a Winlator-route game, the dialog also offers installing/removing the portable
 * compatibility launcher ([WinlatorTextPatch]) that makes fan-translation patches which hook
 * ntdll work under Box64.
 */
@Composable
internal fun TextGarbleGuideDialog(
    game: ScanGame? = null,
    onDismiss: () -> Unit,
    onLaunchFileChanged: (String?) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember(game?.uri) { mutableStateOf<WinlatorTextPatch.Status?>(null) }
    var busy by remember(game?.uri) { mutableStateOf(false) }
    val installedMessage = stringResource(R.string.text_garble_winlator_installed_toast)
    val uninstalledMessage = stringResource(R.string.text_garble_winlator_uninstalled_toast)
    val failedFormat = stringResource(R.string.text_garble_winlator_failed)

    LaunchedEffect(game?.uri, game?.launchFile) {
        if (game == null) return@LaunchedEffect
        status = withContext(Dispatchers.IO) {
            runCatching { WinlatorTextPatch.status(context, game) }
                .getOrElse { WinlatorTextPatch.Status.NotWinlator }
        }
    }

    val reasonNotWinlator = stringResource(R.string.text_garble_winlator_reason_not_winlator)
    val reasonDir = stringResource(R.string.text_garble_winlator_reason_dir)
    val reasonAsset = stringResource(R.string.text_garble_winlator_reason_asset)
    val reasonWrite = stringResource(R.string.text_garble_winlator_reason_write)
    val reasonTarget = stringResource(R.string.text_garble_winlator_reason_target)
    fun reasonLabel(reason: WinlatorTextPatch.Reason): String = when (reason) {
        WinlatorTextPatch.Reason.NotWinlator -> reasonNotWinlator
        WinlatorTextPatch.Reason.DirUnresolved -> reasonDir
        WinlatorTextPatch.Reason.AssetMissing -> reasonAsset
        WinlatorTextPatch.Reason.WriteFailed -> reasonWrite
        WinlatorTextPatch.Reason.NoTargetExe -> reasonTarget
    }

    AppAlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = {
            Text(
                stringResource(R.string.text_garble_guide_title),
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    stringResource(R.string.text_garble_guide_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                GarbleTableHeader()
                TextGarbleRows.forEachIndexed { index, row ->
                    GarbleTableRow(
                        cause = stringResource(row.cause),
                        symptom = stringResource(row.symptom),
                        fix = stringResource(row.fix),
                    )
                    if (index != TextGarbleRows.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }

                if (game != null) {
                    val current = status
                    Text(
                        stringResource(R.string.text_garble_winlator_title),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                    if (current == null) {
                        Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                            DelayedProgress {
                                CircularProgressIndicator()
                            }
                        }
                    } else {
                        when (current) {
                            WinlatorTextPatch.Status.NotWinlator -> Text(
                                stringResource(R.string.text_garble_winlator_status_not_winlator),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            WinlatorTextPatch.Status.DirUnresolved -> Text(
                                stringResource(R.string.text_garble_winlator_status_dir),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            is WinlatorTextPatch.Status.NotInstalled -> {
                                Text(
                                    stringResource(
                                        R.string.text_garble_winlator_status_not_installed,
                                        current.targetExe ?: stringResource(R.string.text_garble_winlator_status_unknown),
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    stringResource(R.string.text_garble_winlator_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                NoRippleTextButton(
                                    text = stringResource(R.string.text_garble_winlator_install),
                                    enabled = !busy,
                                    onClick = {
                                        busy = true
                                        scope.launch {
                                            val result = withContext(Dispatchers.IO) {
                                                runCatching { WinlatorTextPatch.install(context, game) }
                                                    .getOrElse { WinlatorTextPatch.Result.Failed(WinlatorTextPatch.Reason.WriteFailed) }
                                            }
                                            busy = false
                                            when (result) {
                                                is WinlatorTextPatch.Result.Installed -> {
                                                    onLaunchFileChanged(WinlatorTextPatch.LAUNCHER_FILE)
                                                    val updated = withContext(Dispatchers.IO) {
                                                        runCatching {
                                                            WinlatorTextPatch.status(
                                                                context,
                                                                game.copy(launchFile = WinlatorTextPatch.LAUNCHER_FILE),
                                                            )
                                                        }.getOrNull()
                                                    }
                                                    if (updated != null) status = updated
                                                    AppNotice.makeText(context, installedMessage, Toast.LENGTH_SHORT, AppNotice.Kind.Info).show()
                                                }
                                                is WinlatorTextPatch.Result.Uninstalled -> Unit
                                                is WinlatorTextPatch.Result.Failed -> AppNotice.makeText(
                                                    context,
                                                    failedFormat.format(reasonLabel(result.reason)),
                                                    Toast.LENGTH_SHORT,
                                                    AppNotice.Kind.Failure,
                                                ).show()
                                            }
                                        }
                                    },
                                )
                            }
                            is WinlatorTextPatch.Status.Installed -> {
                                Text(
                                    stringResource(R.string.text_garble_winlator_status_installed, current.targetExe),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                NoRippleTextButton(
                                    text = stringResource(R.string.text_garble_winlator_uninstall),
                                    enabled = !busy,
                                    onClick = {
                                        busy = true
                                        scope.launch {
                                            val result = withContext(Dispatchers.IO) {
                                                runCatching { WinlatorTextPatch.uninstall(context, game) }
                                                    .getOrElse { WinlatorTextPatch.Result.Failed(WinlatorTextPatch.Reason.WriteFailed) }
                                            }
                                            busy = false
                                            when (result) {
                                                is WinlatorTextPatch.Result.Uninstalled -> {
                                                    onLaunchFileChanged(result.restoreLaunchFile)
                                                    val updated = withContext(Dispatchers.IO) {
                                                        runCatching {
                                                            WinlatorTextPatch.status(
                                                                context,
                                                                game.copy(launchFile = result.restoreLaunchFile),
                                                            )
                                                        }.getOrNull()
                                                    }
                                                    if (updated != null) status = updated
                                                    AppNotice.makeText(context, uninstalledMessage, Toast.LENGTH_SHORT, AppNotice.Kind.Info).show()
                                                }
                                                is WinlatorTextPatch.Result.Installed -> Unit
                                                is WinlatorTextPatch.Result.Failed -> AppNotice.makeText(
                                                    context,
                                                    failedFormat.format(reasonLabel(result.reason)),
                                                    Toast.LENGTH_SHORT,
                                                    AppNotice.Kind.Failure,
                                                ).show()
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        stringResource(R.string.text_garble_guide_settings_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        },
        textScrollEnabled = true,
        actions = listOf(
            DialogActionButton(
                text = stringResource(R.string.common_close),
                role = DialogActionRole.Cancel,
                enabled = !busy,
                onClick = onDismiss,
            ),
        ),
    )
}

private data class GarbleRow(
    @StringRes val cause: Int,
    @StringRes val symptom: Int,
    @StringRes val fix: Int,
)

private val TextGarbleRows = listOf(
    GarbleRow(R.string.text_garble_cause_1, R.string.text_garble_symptom_1, R.string.text_garble_fix_1),
    GarbleRow(R.string.text_garble_cause_2, R.string.text_garble_symptom_2, R.string.text_garble_fix_2),
    GarbleRow(R.string.text_garble_cause_3, R.string.text_garble_symptom_3, R.string.text_garble_fix_3),
    GarbleRow(R.string.text_garble_cause_4, R.string.text_garble_symptom_4, R.string.text_garble_fix_4),
    GarbleRow(R.string.text_garble_cause_5, R.string.text_garble_symptom_5, R.string.text_garble_fix_5),
    GarbleRow(R.string.text_garble_cause_6, R.string.text_garble_symptom_6, R.string.text_garble_fix_6),
    GarbleRow(R.string.text_garble_cause_7, R.string.text_garble_symptom_7, R.string.text_garble_fix_7),
    GarbleRow(R.string.text_garble_cause_8, R.string.text_garble_symptom_8, R.string.text_garble_fix_8),
)

@Composable
private fun GarbleTableHeader() {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Text(
            stringResource(R.string.text_garble_column_cause),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(0.28f),
        )
        Text(
            stringResource(R.string.text_garble_column_symptom),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(0.26f).padding(start = 6.dp),
        )
        Text(
            stringResource(R.string.text_garble_column_fix),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(0.46f).padding(start = 6.dp),
        )
    }
}

@Composable
private fun GarbleTableRow(cause: String, symptom: String, fix: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(
            cause,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(0.28f),
        )
        Text(
            symptom,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.26f).padding(start = 6.dp),
        )
        Text(
            fix,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.46f).padding(start = 6.dp),
        )
    }
}
