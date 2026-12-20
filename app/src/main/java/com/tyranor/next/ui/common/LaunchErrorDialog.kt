package com.tyranor.next.ui.common

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.tyranor.next.R
import com.tyranor.next.core.engine.external.EmulatorTarget
import com.tyranor.next.core.engine.external.ExternalEmulatorLauncher
import com.tyranor.next.core.engine.external.ExternalEngineLauncher
import com.tyranor.next.core.game.launch.DroidDeckLauncher
import com.tyranor.next.core.game.launch.LaunchResult
import com.tyranor.next.core.game.model.ScanGame
import com.tyranor.next.core.i18n.AppLocaleController
import com.tyranor.next.ui.common.motion.BlurCrossfade
import com.tyranor.next.ui.common.motion.shakeOnTrigger
import com.tyranor.next.ui.common.motion.startActivityWithPageTransition
import com.tyranor.next.ui.common.notice.AppNotice
import com.tyranor.next.ui.settings.DiagnosticsActivity
import kotlinx.coroutines.delay

/**
 * 启动失败展示态：文案 + 可选的外置目标安装引导。
 *
 * 外置模拟器/运行时未安装（或版本不支持外置启动）时携带 [installTarget]；
 * 外置 APK 引擎模块缺失/入口不兼容时携带 [installUrl]。UI 用 [LaunchErrorDialog]
 * 渲染出「去下载」动作；其余失败只有确认按钮。
 */
data class LaunchErrorState(
    val message: String,
    val installTarget: EmulatorTarget? = null,
    val installUrl: String? = null,
    val droidDeckHint: String? = null,
    val droidDeckDownloadUrl: String? = null,
    val title: String? = null,
    val reason: String? = null,
    val details: List<String> = emptyList(),
    val solutions: List<String> = emptyList(),
)

/** 启动结果 → 展示态；成功返回 null。[game] 用于在诊断信息里标明实际启动的文件和引擎。 */
fun LaunchResult.toErrorState(context: Context, game: ScanGame? = null): LaunchErrorState? {
    val failure = this as? LaunchResult.Failure ?: return null
    val message = userMessage(context) ?: return null
    val installTarget = (failure as? LaunchResult.Failure.ExternalEmulatorFailed)
        ?.takeIf {
            when (it.result.code) {
                ExternalEmulatorLauncher.CODE_PACKAGE_NOT_INSTALLED,
                ExternalEmulatorLauncher.CODE_EXTERNAL_LAUNCH_UNSUPPORTED,
                ExternalEmulatorLauncher.CODE_ACTIVITY_NOT_FOUND,
                -> true

                else -> false
            }
        }
        ?.result?.target
    val moduleInstallUrl = (failure as? LaunchResult.Failure.ExternalModuleFailed)
        ?.result?.installUrl
    val category = failure.failureCategory()
    return LaunchErrorState(
        message = message,
        installTarget = installTarget,
        installUrl = moduleInstallUrl,
        reason = category.displayName(context),
        details = failure.launchDetails(context, game),
        solutions = launchFailureSolutions(AppLocaleController.wrap(context), category),
    )
}

/** 启动失败弹窗里的 DroidDeck 兜底提示；只在 Windows 系游戏上出现，不改变原错误。 */
fun LaunchErrorState.withDroidDeckHint(context: Context, game: ScanGame): LaunchErrorState {
    if (!DroidDeckLauncher.supports(game.engine)) return this
    val installed = DroidDeckLauncher.isInstalled(context)
    return copy(
        droidDeckHint = context.getString(
            if (installed) R.string.droiddeck_failure_hint else R.string.droiddeck_failure_hint_missing,
        ),
        droidDeckDownloadUrl = if (installed) null else DroidDeckLauncher.DOWNLOAD_URL,
    )
}

/** 标题摇一下前的等待：让弹窗与标题入场基本落稳后再摇（这是编排时序，不是动画时长）。 */
private const val LAUNCH_ERROR_SHAKE_DELAY_MILLIS = 260L

/** 统一启动失败/异常退出弹窗：展示原因、诊断信息和可操作的解决方法。 */
@Composable
fun LaunchErrorDialog(
    state: LaunchErrorState,
    onDismiss: () -> Unit,
    onRetry: (() -> Unit)? = null,
    onSwitchEngine: (() -> Unit)? = null,
    onViewLogs: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val openDownloadFailedMessage = stringResource(R.string.engine_open_download_failed)
    val droidDeckDownloadFailedMessage = stringResource(R.string.droiddeck_open_download_failed)
    val installUrl = state.installUrl ?: state.installTarget?.installUrl
    val viewLogs = onViewLogs ?: {
        onDismiss()
        startActivityWithPageTransition(context, DiagnosticsActivity.createIntent(context))
    }
    // 标题在弹窗落稳时轻轻摇一下（操作被拒绝的即时反馈）；弹窗未关又换了一条失败信息时再摇一次。
    var rejectShake by remember { mutableIntStateOf(0) }
    LaunchedEffect(state.message) {
        delay(LAUNCH_ERROR_SHAKE_DELAY_MILLIS)
        rejectShake++
    }
    val hasPrimaryAction = installUrl != null || state.droidDeckDownloadUrl != null || onRetry != null
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                state.title ?: stringResource(R.string.game_launch_failed),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.shakeOnTrigger(rejectShake, amplitude = 6.dp),
            )
        },
        // 失败信息变化（弹窗未关时再次失败）：模糊替换，不瞬间跳字
        text = {
            Column {
                state.reason?.let { reason ->
                    Text(
                        stringResource(R.string.launch_error_reason_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                }
                BlurCrossfade(targetState = state.message, label = "launchErrorMessage") { message ->
                    Text(message, style = MaterialTheme.typography.bodyMedium)
                }
                if (state.solutions.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        stringResource(R.string.launch_error_solutions_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(4.dp))
                    state.solutions.forEachIndexed { index, solution ->
                        Text(
                            "${index + 1}. $solution",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.heightIn(min = 18.dp),
                        )
                    }
                }
                if (state.details.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        stringResource(R.string.launch_error_info_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(4.dp))
                    state.details.forEach { detail ->
                        Text(
                            detail,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                state.droidDeckHint?.let { hint ->
                    Spacer(Modifier.height(10.dp))
                    Text(
                        hint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        textScrollEnabled = true,
        actions = buildList {
            if (installUrl != null) {
                add(
                    DialogActionButton(stringResource(R.string.engine_module_download), DialogActionRole.Primary) {
                        onDismiss()
                        if (!ExternalEngineLauncher.openInstallPage(context, installUrl)) {
                            AppNotice.makeText(context, openDownloadFailedMessage, Toast.LENGTH_SHORT, AppNotice.Kind.Failure).show()
                        }
                    },
                )
            } else if (state.droidDeckDownloadUrl != null) {
                add(
                    DialogActionButton(stringResource(R.string.droiddeck_download), DialogActionRole.Primary) {
                        onDismiss()
                        if (!DroidDeckLauncher.openDownloadPage(context)) {
                            AppNotice.makeText(context, droidDeckDownloadFailedMessage, Toast.LENGTH_SHORT, AppNotice.Kind.Failure).show()
                        }
                    },
                )
            } else if (onRetry != null) {
                add(
                    DialogActionButton(
                        stringResource(R.string.launch_error_retry), DialogActionRole.Primary,
                        closeBeforeClick = true, onClick = onRetry,
                    ),
                )
            }
            if (onSwitchEngine != null) {
                add(
                    DialogActionButton(
                        stringResource(R.string.launch_error_switch_engine), DialogActionRole.Secondary,
                        closeBeforeClick = true, onClick = onSwitchEngine,
                    ),
                )
            }
            add(
                DialogActionButton(
                    stringResource(R.string.launch_error_view_logs),
                    if (hasPrimaryAction) DialogActionRole.Secondary else DialogActionRole.Primary,
                    closeBeforeClick = true, onClick = viewLogs,
                ),
            )
            add(
                DialogActionButton(
                    stringResource(if (state.title != null) R.string.common_close else R.string.common_cancel),
                    DialogActionRole.Cancel, onClick = onDismiss,
                ),
            )
        },
    )
}
