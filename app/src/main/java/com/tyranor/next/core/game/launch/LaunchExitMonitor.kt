package com.tyranor.next.core.game.launch

import android.content.Context
import com.core.diagnostics.DiagnosticEvent
import com.core.diagnostics.Diagnostics
import com.tyranor.next.core.diagnostics.DiagnosticExits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** 回到应用时找到的一次可归因异常退出。 */
internal data class LaunchExitReport(
    val session: LaunchSession,
    val kind: LaunchExitKind,
    val code: String,
    val process: String,
    val exceptionType: String?,
    val frames: List<String>,
    val wallTimeMs: Long,
)

internal object LaunchExitMonitor {
    private const val MAX_SESSION_AGE_MS = 7L * 24 * 60 * 60 * 1000
    private const val MAX_EVENTS = 512
    private const val RETRY_DELAY_MS = 250L
    private const val MAX_ATTEMPTS = 6

    /**
     * 只在回到应用时调用。外部兼容层（Winlator/DroidDeck）的进程退出信息不在
     * Android ApplicationExitInfo 可见范围内，因此这里只报告内置引擎/宿主的退出。
     */
    suspend fun check(context: Context): LaunchExitReport? = withContext(Dispatchers.IO) {
        val session = LaunchSessionStore.peek(context) ?: return@withContext null
        val age = System.currentTimeMillis() - session.startedAt
        if (age < 0 || age > MAX_SESSION_AGE_MS) {
            LaunchSessionStore.clear(context)
            return@withContext null
        }
        repeat(MAX_ATTEMPTS) { attempt ->
            DiagnosticExits.refreshNow(context)
            val events = Diagnostics.snapshot(context, MAX_EVENTS) { event ->
                event.context.launchId == session.launchId
            }.events
            // 正常退出后宿主进程的缓存摘要可能仍带旧的 launchId；之后导入的低内存/回收
            // 不应把一次正常关闭误报成游戏异常退出。只要本轮出现正常退出证据就按正常处理。
            if (events.any { LaunchExitClassifier.isNormal(it.code) }) {
                LaunchSessionStore.clearIfLaunchId(context, session.launchId)
                return@withContext null
            }
            val kind = LaunchExitClassifier.classify(events.map { it.code })
            if (kind != null) {
                val exitEvent = events
                    .filter { LaunchExitClassifier.kindOf(it.code) == kind }
                    .maxByOrNull { it.wallTimeMs }
                val evidence = events
                    .filter { it.details.exceptionType != null }
                    .maxByOrNull { it.wallTimeMs }
                val primary: DiagnosticEvent? = exitEvent ?: evidence ?: events.maxByOrNull { it.wallTimeMs }
                if (primary != null) {
                    // 报告先保留在持久化会话中；只有弹窗被真正消费/关闭后才清理，避免被取消或覆盖时丢失。
                    return@withContext LaunchExitReport(
                        session = session,
                        kind = kind,
                        code = primary.code,
                        process = primary.process,
                        exceptionType = evidence?.details?.exceptionType ?: primary.details.exceptionType,
                        frames = (evidence ?: primary).details.frames.orEmpty(),
                        wallTimeMs = primary.wallTimeMs,
                    )
                }
            }
            if (attempt < MAX_ATTEMPTS - 1) delay(RETRY_DELAY_MS)
        }
        null
    }

    /** 用户已经看到/关闭了报告；只清理同一次启动的会话。 */
    fun acknowledge(context: Context, report: LaunchExitReport) {
        LaunchSessionStore.clearIfLaunchId(context, report.session.launchId)
    }
}
