package com.tyranor.next.ui.settings

import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tyranor.next.R
import com.tyranor.next.core.engine.external.WinlatorContract
import com.tyranor.next.ui.common.AppAlertDialog
import com.tyranor.next.ui.common.DialogActionButton
import com.tyranor.next.ui.common.DialogActionRole

private data class EnvironmentComponent(
    val labelRes: Int,
    val packageName: String,
    val minimumVersionCode: Long = 0L,
    val activityName: String? = null,
)

private enum class EnvironmentStatus { Ok, Update, ComponentMissing, Missing }

/**
 * 一次性检查播放器依赖环境；只读检查，不自动安装外部宿主。
 * 外部运行时与游戏包通常有各自许可证，安装入口由发行包或系统设置承担。
 */
@Composable
internal fun EnvironmentCheckDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val components = remember {
        listOf(
            EnvironmentComponent(R.string.environment_winlator, "com.winlator", activityName = WinlatorContract.ACTIVITY_NAME),
            EnvironmentComponent(R.string.environment_impacto, "com.tyranor.next.impacto", 3L),
            EnvironmentComponent(R.string.environment_minori, "com.tyranor.next.minori", 2L),
            EnvironmentComponent(R.string.environment_joiplay, "cyou.joiplay.runtime.renpy.v7d7d1", 10060L),
            EnvironmentComponent(R.string.environment_renpy86, "com.tyranor.runtime.renpy86", 8060003L),
            EnvironmentComponent(R.string.environment_age, "com.tyranor.next.age", 6L),
            EnvironmentComponent(R.string.environment_easyrpg, "com.tyranor.next.easyrpg", 1005L),
            EnvironmentComponent(R.string.environment_shiinario, "com.tyranor.next.shiinario", 5L),
            EnvironmentComponent(R.string.environment_yuris, "com.tyranor.next.yuris", 18L),
            EnvironmentComponent(R.string.environment_godot3, "cyou.joiplay.runtime.godot3", 10060L),
            EnvironmentComponent(R.string.environment_godot4, "cyou.joiplay.runtime.godot4", 10100L),
            EnvironmentComponent(R.string.environment_rpgmaker, "cyou.joiplay.runtime.rpgmaker", 12200L),
            EnvironmentComponent(R.string.environment_ruffle, "cyou.joiplay.runtime.ruffle", 10200L),
        )
    }
    val statuses = remember(components) {
        components.map { component ->
            val info = runCatching { context.packageManager.getPackageInfo(component.packageName, 0) }.getOrNull()
            val versionCode = if (info != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else info?.versionCode?.toLong()
            when {
                info == null -> EnvironmentStatus.Missing
                (versionCode ?: 0L) < component.minimumVersionCode -> EnvironmentStatus.Update
                component.activityName != null && runCatching {
                    context.packageManager.resolveActivity(
                        Intent().setComponent(ComponentName(component.packageName, component.activityName)),
                        0,
                    ) == null
                }.getOrDefault(false) -> EnvironmentStatus.ComponentMissing
                else -> EnvironmentStatus.Ok
            }
        }
    }
    AppAlertDialog(
        onDismissRequest = onDismiss,
        textScrollEnabled = true,
        title = { Text(stringResource(R.string.environment_title), style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    stringResource(R.string.environment_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                components.forEachIndexed { index, component ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(component.labelRes), style = MaterialTheme.typography.bodyMedium)
                        val status = statuses[index]
                        Text(
                            stringResource(
                                when (status) {
                                    EnvironmentStatus.Ok -> R.string.environment_installed
                                    EnvironmentStatus.Update -> R.string.environment_update
                                    EnvironmentStatus.ComponentMissing -> R.string.environment_component_missing
                                    EnvironmentStatus.Missing -> R.string.environment_missing
                                },
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (status == EnvironmentStatus.Ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        },
        actions = listOf(
            DialogActionButton(
                text = stringResource(R.string.environment_open_pack),
                role = DialogActionRole.Primary,
            ) {
                val launch = Intent().setClassName("com.tyranor.environment", "com.tyranor.environment.MainActivity")
                runCatching { context.startActivity(launch) }
                    .onFailure { Toast.makeText(context, R.string.environment_pack_missing, Toast.LENGTH_LONG).show() }
                onDismiss()
            },
            DialogActionButton(
                text = stringResource(R.string.common_close),
                role = DialogActionRole.Cancel,
                onClick = onDismiss,
            ),
        ),
    )
}
