package com.tyranor.next.core.game.launch

import android.content.Context
import com.tyranor.next.core.engine.EngineType
import com.tyranor.next.core.game.model.ScanGame

/** 已成功交接给内置引擎的最近一次启动，用于回到应用时识别引擎异常退出。 */
internal data class LaunchSession(
    val gameTitle: String,
    val engine: EngineType,
    val launchFile: String?,
    val launchId: String,
    val startedAt: Long,
)

internal object LaunchSessionStore {
    private val lock = Any()
    private const val PREFS = "launch_exit_session"
    private const val KEY_TITLE = "game_title"
    private const val KEY_ENGINE = "engine"
    private const val KEY_FILE = "launch_file"
    private const val KEY_LAUNCH_ID = "launch_id"
    private const val KEY_STARTED_AT = "started_at"

    private fun prefs(context: Context) = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun record(context: Context, game: ScanGame, launchId: String, startedAt: Long = System.currentTimeMillis()) {
        if (launchId.isBlank()) return
        synchronized(lock) {
            prefs(context).edit()
                .putString(KEY_TITLE, game.title)
                .putString(KEY_ENGINE, game.engine.name)
                .putString(KEY_FILE, game.launchFile)
                .putString(KEY_LAUNCH_ID, launchId)
                .putLong(KEY_STARTED_AT, startedAt)
                .commit()
        }
    }

    fun peek(context: Context): LaunchSession? = synchronized(lock) { peekLocked(context) }

    private fun peekLocked(context: Context): LaunchSession? {
        val prefs = prefs(context)
        val title = prefs.getString(KEY_TITLE, null) ?: return null
        val engine = prefs.getString(KEY_ENGINE, null)
            ?.let { name -> runCatching { EngineType.valueOf(name) }.getOrNull() } ?: return null
        val launchId = prefs.getString(KEY_LAUNCH_ID, null) ?: return null
        return LaunchSession(
            gameTitle = title,
            engine = engine,
            launchFile = prefs.getString(KEY_FILE, null),
            launchId = launchId,
            startedAt = prefs.getLong(KEY_STARTED_AT, 0L),
        )
    }

    fun clear(context: Context) {
        synchronized(lock) { prefs(context).edit().clear().commit() }
    }

    /** 只清理报告对应的那次启动，避免清理旧报告时覆盖用户刚发起的新启动。 */
    fun clearIfLaunchId(context: Context, launchId: String): Boolean = synchronized(lock) {
        if (peekLocked(context)?.launchId != launchId) return@synchronized false
        prefs(context).edit().clear().commit()
        true
    }
}
