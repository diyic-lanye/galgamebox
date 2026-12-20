package com.tyranor.next.core.game.launch

/** 引擎/宿主退出后可以归因给这次启动的原因类别。 */
internal enum class LaunchExitKind {
    WATCHDOG,
    STARTUP_FAILED,
    PROCESS_INIT_FAILED,
    LOW_MEMORY,
    ANR,
    NATIVE_CRASH,
    JVM_CRASH,
}

internal object LaunchExitClassifier {
    private val byCode = mapOf(
        "ENGINE_EXIT_WATCHDOG" to LaunchExitKind.WATCHDOG,
        "ENGINE_EXIT_STARTUP_FAILED" to LaunchExitKind.STARTUP_FAILED,
        "SYSTEM_INITIALIZATION_FAILED" to LaunchExitKind.PROCESS_INIT_FAILED,
        "SYSTEM_LOW_MEMORY" to LaunchExitKind.LOW_MEMORY,
        "SYSTEM_ANR" to LaunchExitKind.ANR,
        "SYSTEM_NATIVE_CRASH" to LaunchExitKind.NATIVE_CRASH,
        "SYSTEM_JVM_CRASH" to LaunchExitKind.JVM_CRASH,
        "JVM_UNCAUGHT_EXCEPTION" to LaunchExitKind.JVM_CRASH,
    )

    private val normalCodes = setOf(
        "ENGINE_EXIT_NORMAL",
        "ENGINE_EXIT_REPLACED",
        "APP_HOST_REPLACED",
        "SYSTEM_USER_STOPPED",
        "SYSTEM_PACKAGE_UPDATED",
        "SYSTEM_PERMISSION_CHANGED",
        "SYSTEM_EXIT_UNCONFIRMED",
    )

    fun kindOf(code: String): LaunchExitKind? = byCode[code]

    fun classify(codes: Iterable<String>): LaunchExitKind? = codes
        .mapNotNull { byCode[it] }
        .maxByOrNull { it.ordinal }

    fun isNormal(code: String): Boolean = code in normalCodes
}
