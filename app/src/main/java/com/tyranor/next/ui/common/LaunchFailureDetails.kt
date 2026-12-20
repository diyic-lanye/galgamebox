package com.tyranor.next.ui.common

import android.content.Context
import com.tyranor.next.R
import com.tyranor.next.core.game.launch.LaunchExitKind
import com.tyranor.next.core.game.launch.LaunchExitReport
import com.tyranor.next.core.game.launch.LaunchResult
import com.tyranor.next.core.game.launch.SystemNnnResourceError
import com.tyranor.next.core.game.launch.diagnosticCode
import com.tyranor.next.core.game.model.ScanGame
import com.tyranor.next.core.i18n.AppLocaleController
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 启动失败/异常退出的原因大类，用来决定展示哪一组解决方法。 */
internal enum class LaunchFailureCategory {
    PERMISSION,
    GAME_FILES,
    ENGINE,
    SAVE,
    EXTERNAL,
    SETTINGS,
    UNKNOWN,
}

internal fun LaunchResult.Failure.failureCategory(): LaunchFailureCategory = when (this) {
    LaunchResult.Failure.AllFilesAccessRequested,
    LaunchResult.Failure.AllFilesAccessMissing,
    LaunchResult.Failure.StorageAccessRequested,
    LaunchResult.Failure.StorageAccessMissing,
    -> LaunchFailureCategory.PERMISSION

    LaunchResult.Failure.GameDirUnresolved,
    LaunchResult.Failure.EngineUnknown,
    LaunchResult.Failure.YurisExeMissing,
    LaunchResult.Failure.AndroidAppMissing,
    LaunchResult.Failure.Xs4IniMissing,
    LaunchResult.Failure.CmvsGameLayoutInvalid,
    is LaunchResult.Failure.KrkrMirrorPrepareFailed,
    -> LaunchFailureCategory.GAME_FILES

    is LaunchResult.Failure.SystemNnnResourcesFailed ->
        if (error == SystemNnnResourceError.SAVE_NOT_WRITABLE) LaunchFailureCategory.SAVE
        else LaunchFailureCategory.GAME_FILES

    LaunchResult.Failure.ArtemisSettingsUnavailable -> LaunchFailureCategory.SETTINGS

    is LaunchResult.Failure.SavePreparationFailed,
    is LaunchResult.Failure.KrkrSavePathNotDirectory,
    is LaunchResult.Failure.KrkrSaveDirUnavailable,
    is LaunchResult.Failure.KrkrMirrorSaveDirFailed,
    is LaunchResult.Failure.Xs35SavePathNotDirectory,
    is LaunchResult.Failure.Xs35SaveDirUnavailable,
    is LaunchResult.Failure.Xs4SavePathNotDirectory,
    is LaunchResult.Failure.Xs4SaveDirUnavailable,
    LaunchResult.Failure.SenaSaveLocationUnavailable,
    LaunchResult.Failure.CmvsUserDataDirUnavailable,
    -> LaunchFailureCategory.SAVE

    is LaunchResult.Failure.ExternalModuleFailed,
    is LaunchResult.Failure.ExternalEmulatorFailed,
    LaunchResult.Failure.DroidDeckNotInstalled,
    LaunchResult.Failure.DroidDeckStartFailed,
    -> LaunchFailureCategory.EXTERNAL

    is LaunchResult.Failure.EthornellPrepareFailed,
    is LaunchResult.Failure.PluginBootstrapFailed,
    is LaunchResult.Failure.EngineLibraryPackFailed,
    LaunchResult.Failure.CmvsLaunchConfigUnavailable,
    is LaunchResult.Failure.CmvsInitFailed,
    LaunchResult.Failure.CmvsFontUnavailable,
    LaunchResult.Failure.CmvsVulkanUnavailable,
    LaunchResult.Failure.SenaAlreadyRunning,
    LaunchResult.Failure.CmvsAlreadyRunning,
    LaunchResult.Failure.Xs4Gles3Required,
    is LaunchResult.Failure.RuntimeModuleFailed,
    is LaunchResult.Failure.StartFailed,
    -> LaunchFailureCategory.ENGINE
}

/** 展示给用户的具体诊断信息；不把可能很长的内部路径原样塞进弹窗。 */
internal fun LaunchResult.Failure.launchDetails(context: Context, game: ScanGame?): List<String> {
    val localized = AppLocaleController.wrap(context)
    val details = mutableListOf<String>()
    if (game != null) {
        details += "${localized.getString(R.string.launch_error_detail_game)}: ${game.title}"
        details += "${localized.getString(R.string.launch_error_detail_engine)}: ${game.engine.displayName}"
        details += "${localized.getString(R.string.launch_error_detail_launch_file)}: " +
            (game.launchFile ?: localized.getString(R.string.launch_error_detail_launch_file_auto))
    }
    details += "${localized.getString(R.string.launch_error_detail_code)}: ${diagnosticCode()}"
    return details
}

internal fun LaunchExitReport.toErrorState(context: Context): LaunchErrorState {
    val localized = AppLocaleController.wrap(context)
    val exitReason = when (kind) {
        LaunchExitKind.WATCHDOG -> R.string.launch_error_exit_reason_watchdog
        LaunchExitKind.STARTUP_FAILED -> R.string.launch_error_exit_reason_startup_failed
        LaunchExitKind.PROCESS_INIT_FAILED -> R.string.launch_error_exit_reason_process_init
        LaunchExitKind.LOW_MEMORY -> R.string.launch_error_exit_reason_low_memory
        LaunchExitKind.ANR -> R.string.launch_error_exit_reason_anr
        LaunchExitKind.NATIVE_CRASH -> R.string.launch_error_exit_reason_native_crash
        LaunchExitKind.JVM_CRASH -> R.string.launch_error_exit_reason_jvm_crash
    }
    val solutions = when (kind) {
        LaunchExitKind.WATCHDOG, LaunchExitKind.STARTUP_FAILED, LaunchExitKind.ANR ->
            listOf(R.string.launch_error_solution_close_game, R.string.launch_error_solution_memory, R.string.launch_error_solution_logs)
        LaunchExitKind.PROCESS_INIT_FAILED ->
            listOf(R.string.launch_error_solution_game_files, R.string.launch_error_solution_engine_update, R.string.launch_error_solution_logs)
        LaunchExitKind.LOW_MEMORY ->
            listOf(R.string.launch_error_solution_memory, R.string.launch_error_solution_close_game, R.string.launch_error_solution_logs)
        LaunchExitKind.NATIVE_CRASH, LaunchExitKind.JVM_CRASH ->
            listOf(R.string.launch_error_solution_engine_update, R.string.launch_error_solution_engine_switch, R.string.launch_error_solution_logs)
    }
    val reason = when (kind) {
        LaunchExitKind.LOW_MEMORY, LaunchExitKind.ANR -> R.string.launch_error_category_system
        else -> R.string.launch_error_category_engine
    }
    val details = buildList {
        add("${localized.getString(R.string.launch_error_detail_game)}: ${session.gameTitle}")
        add("${localized.getString(R.string.launch_error_detail_engine)}: ${session.engine.displayName}")
        add("${localized.getString(R.string.launch_error_detail_launch_file)}: " +
            (session.launchFile ?: localized.getString(R.string.launch_error_detail_launch_file_auto)))
        add("${localized.getString(R.string.launch_error_detail_code)}: $code")
        if (process.isNotBlank()) add("${localized.getString(R.string.launch_error_detail_process)}: $process")
        exceptionType?.let { add("${localized.getString(R.string.launch_error_detail_exception)}: $it") }
        if (session.startedAt > 0) {
            val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(session.startedAt))
            add("${localized.getString(R.string.launch_error_detail_time)}: $time")
        }
        add("${localized.getString(R.string.launch_error_detail_session)}: ${session.launchId}")
        frames.take(3).forEach { add("  at $it") }
    }
    return LaunchErrorState(
        title = localized.getString(R.string.launch_error_exit_title),
        message = localized.getString(exitReason),
        reason = localized.getString(reason),
        details = details,
        solutions = solutions.map { localized.getString(it) },
    )
}

internal fun launchFailureSolutions(localized: Context, category: LaunchFailureCategory): List<String> {
    val resources = when (category) {
        LaunchFailureCategory.PERMISSION -> listOf(
            R.string.launch_error_solution_permission,
            R.string.launch_error_solution_storage,
            R.string.launch_error_solution_logs,
        )
        LaunchFailureCategory.GAME_FILES -> listOf(
            R.string.launch_error_solution_game_files,
            R.string.launch_error_solution_launch_file,
            R.string.launch_error_solution_logs,
        )
        LaunchFailureCategory.ENGINE -> listOf(
            R.string.launch_error_solution_engine_switch,
            R.string.launch_error_solution_engine_update,
            R.string.launch_error_solution_logs,
        )
        LaunchFailureCategory.SAVE -> listOf(
            R.string.launch_error_solution_save,
            R.string.launch_error_solution_close_game,
            R.string.launch_error_solution_logs,
        )
        LaunchFailureCategory.EXTERNAL -> listOf(
            R.string.launch_error_solution_external,
            R.string.launch_error_solution_engine_switch,
            R.string.launch_error_solution_logs,
        )
        LaunchFailureCategory.SETTINGS -> listOf(
            R.string.launch_error_solution_settings,
            R.string.launch_error_solution_engine_switch,
            R.string.launch_error_solution_logs,
        )
        LaunchFailureCategory.UNKNOWN -> listOf(
            R.string.launch_error_solution_generic,
            R.string.launch_error_solution_logs,
        )
    }
    return resources.map { localized.getString(it) }
}

internal fun LaunchFailureCategory.displayName(context: Context): String {
    val localized = AppLocaleController.wrap(context)
    return localized.getString(
        when (this) {
            LaunchFailureCategory.PERMISSION -> R.string.launch_error_category_permission
            LaunchFailureCategory.GAME_FILES -> R.string.launch_error_category_game_files
            LaunchFailureCategory.ENGINE -> R.string.launch_error_category_engine
            LaunchFailureCategory.SAVE -> R.string.launch_error_category_save
            LaunchFailureCategory.EXTERNAL -> R.string.launch_error_category_external
            LaunchFailureCategory.SETTINGS -> R.string.launch_error_category_settings
            LaunchFailureCategory.UNKNOWN -> R.string.launch_error_category_unknown
        },
    )
}
