package fenrir.build.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import fenrir.build.data.model.StudySegment
import fenrir.build.data.model.StudySession
import fenrir.build.data.model.TimerState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

data class PendingSyncSession(
    val docId: String,
    val session: StudySession,
)

class FenrirLocalStore(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DB_NAME,
    null,
    DB_VERSION,
) {
    private val sessionsSignal = MutableStateFlow(0L)

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS local_timer_state (
                uid TEXT PRIMARY KEY,
                status TEXT NOT NULL,
                mode TEXT NOT NULL,
                subject_id TEXT NOT NULL,
                started_at_ms INTEGER NOT NULL,
                monotonic_start_ms INTEGER NOT NULL,
                session_start_ms INTEGER NOT NULL,
                initial_duration INTEGER NOT NULL,
                accumulated_time REAL NOT NULL,
                active_session_id TEXT,
                pause_count INTEGER NOT NULL,
                current_segment_start_ms INTEGER NOT NULL,
                client_started_at_ms INTEGER NOT NULL,
                completed_segments_json TEXT NOT NULL,
                updated_at_ms INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS local_sessions (
                doc_id TEXT PRIMARY KEY,
                user_id TEXT NOT NULL,
                subject_id TEXT NOT NULL,
                mode TEXT NOT NULL,
                start_time TEXT NOT NULL,
                end_time TEXT NOT NULL,
                duration INTEGER NOT NULL,
                pause_count INTEGER NOT NULL,
                status TEXT NOT NULL,
                focus_score INTEGER NOT NULL,
                segments_json TEXT NOT NULL,
                client_session_id TEXT,
                source TEXT NOT NULL,
                synced INTEGER NOT NULL DEFAULT 0,
                created_at_ms INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS idx_local_sessions_uid ON local_sessions(user_id, start_time)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        onCreate(db)
    }

    @Synchronized
    fun saveTimerState(state: TimerState) {
        if (state.userId.isBlank()) return
        val now = System.currentTimeMillis()
        val cv = ContentValues().apply {
            put("uid", state.userId)
            put("status", state.status)
            put("mode", state.mode)
            put("subject_id", state.subjectId)
            put("started_at_ms", state.startedAtMillis)
            put("monotonic_start_ms", state.monotonicStartMs)
            put("session_start_ms", state.sessionStartTimeMillis)
            put("initial_duration", state.initialDuration)
            put("accumulated_time", state.accumulatedTime)
            put("active_session_id", state.activeSessionId)
            put("pause_count", state.pauseCount)
            put("current_segment_start_ms", state.currentSegmentStartMillis)
            put("client_started_at_ms", state.clientStartedAtMs)
            put("completed_segments_json", encodeSegments(state.completedSegments))
            put("updated_at_ms", if (state.localUpdatedMs > 0L) state.localUpdatedMs else now)
        }
        writableDatabase.insertWithOnConflict("local_timer_state", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    @Synchronized
    fun loadTimerState(uid: String): TimerState? {
        if (uid.isBlank()) return null
        readableDatabase.rawQuery(
            "SELECT * FROM local_timer_state WHERE uid = ? LIMIT 1",
            arrayOf(uid),
        ).use { cursor ->
            if (!cursor.moveToFirst()) return null
            return TimerState(
                userId = cursor.getString(cursor.getColumnIndexOrThrow("uid")),
                status = cursor.getString(cursor.getColumnIndexOrThrow("status")),
                mode = cursor.getString(cursor.getColumnIndexOrThrow("mode")),
                subjectId = cursor.getString(cursor.getColumnIndexOrThrow("subject_id")),
                startedAtMillis = cursor.getLong(cursor.getColumnIndexOrThrow("started_at_ms")),
                monotonicStartMs = cursor.getLong(cursor.getColumnIndexOrThrow("monotonic_start_ms")),
                sessionStartTimeMillis = cursor.getLong(cursor.getColumnIndexOrThrow("session_start_ms")),
                initialDuration = cursor.getInt(cursor.getColumnIndexOrThrow("initial_duration")),
                accumulatedTime = cursor.getDouble(cursor.getColumnIndexOrThrow("accumulated_time")),
                activeSessionId = cursor.getString(cursor.getColumnIndexOrThrow("active_session_id")),
                pauseCount = cursor.getInt(cursor.getColumnIndexOrThrow("pause_count")),
                currentSegmentStartMillis = cursor.getLong(cursor.getColumnIndexOrThrow("current_segment_start_ms")),
                clientStartedAtMs = cursor.getLong(cursor.getColumnIndexOrThrow("client_started_at_ms")),
                completedSegments = decodeSegments(cursor.getString(cursor.getColumnIndexOrThrow("completed_segments_json"))),
                localUpdatedMs = cursor.getLong(cursor.getColumnIndexOrThrow("updated_at_ms")),
            )
        }
    }

    @Synchronized
    fun saveSessionLocally(docId: String, session: StudySession, synced: Boolean = false) {
        val cv = ContentValues().apply {
            put("doc_id", docId)
            put("user_id", session.userId)
            put("subject_id", session.subjectId)
            put("mode", session.mode)
            put("start_time", session.startTime)
            put("end_time", session.endTime)
            put("duration", session.duration)
            put("pause_count", session.pauseCount)
            put("status", session.status)
            put("focus_score", session.focusScore)
            put("segments_json", encodeSegments(session.segments))
            put("client_session_id", session.clientSessionId)
            put("source", session.source)
            put("synced", if (synced) 1 else 0)
            put("created_at_ms", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("local_sessions", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        sessionsSignal.value = System.nanoTime()
    }

    @Synchronized
    fun markSessionSynced(docId: String) {
        val cv = ContentValues().apply { put("synced", 1) }
        writableDatabase.update("local_sessions", cv, "doc_id = ?", arrayOf(docId))
        sessionsSignal.value = System.nanoTime()
    }

    @Synchronized
    fun loadSessions(uid: String): List<StudySession> {
        if (uid.isBlank()) return emptyList()
        val list = mutableListOf<StudySession>()
        readableDatabase.rawQuery(
            "SELECT * FROM local_sessions WHERE user_id = ? ORDER BY start_time DESC",
            arrayOf(uid),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val docId = cursor.getString(cursor.getColumnIndexOrThrow("doc_id"))
                list += StudySession(
                    id = docId,
                    userId = cursor.getString(cursor.getColumnIndexOrThrow("user_id")),
                    subjectId = cursor.getString(cursor.getColumnIndexOrThrow("subject_id")),
                    mode = cursor.getString(cursor.getColumnIndexOrThrow("mode")),
                    startTime = cursor.getString(cursor.getColumnIndexOrThrow("start_time")),
                    endTime = cursor.getString(cursor.getColumnIndexOrThrow("end_time")),
                    duration = cursor.getInt(cursor.getColumnIndexOrThrow("duration")),
                    pauseCount = cursor.getInt(cursor.getColumnIndexOrThrow("pause_count")),
                    status = cursor.getString(cursor.getColumnIndexOrThrow("status")),
                    focusScore = cursor.getInt(cursor.getColumnIndexOrThrow("focus_score")),
                    segments = decodeSegments(cursor.getString(cursor.getColumnIndexOrThrow("segments_json"))),
                    clientSessionId = cursor.getString(cursor.getColumnIndexOrThrow("client_session_id")),
                    source = cursor.getString(cursor.getColumnIndexOrThrow("source")),
                )
            }
        }
        return list
    }

    @Synchronized
    fun getUnsyncedSessions(uid: String): List<PendingSyncSession> {
        if (uid.isBlank()) return emptyList()
        val list = mutableListOf<PendingSyncSession>()
        readableDatabase.rawQuery(
            "SELECT * FROM local_sessions WHERE user_id = ? AND synced = 0 ORDER BY created_at_ms ASC",
            arrayOf(uid),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val docId = cursor.getString(cursor.getColumnIndexOrThrow("doc_id"))
                val session = StudySession(
                    id = docId,
                    userId = cursor.getString(cursor.getColumnIndexOrThrow("user_id")),
                    subjectId = cursor.getString(cursor.getColumnIndexOrThrow("subject_id")),
                    mode = cursor.getString(cursor.getColumnIndexOrThrow("mode")),
                    startTime = cursor.getString(cursor.getColumnIndexOrThrow("start_time")),
                    endTime = cursor.getString(cursor.getColumnIndexOrThrow("end_time")),
                    duration = cursor.getInt(cursor.getColumnIndexOrThrow("duration")),
                    pauseCount = cursor.getInt(cursor.getColumnIndexOrThrow("pause_count")),
                    status = cursor.getString(cursor.getColumnIndexOrThrow("status")),
                    focusScore = cursor.getInt(cursor.getColumnIndexOrThrow("focus_score")),
                    segments = decodeSegments(cursor.getString(cursor.getColumnIndexOrThrow("segments_json"))),
                    clientSessionId = cursor.getString(cursor.getColumnIndexOrThrow("client_session_id")),
                    source = cursor.getString(cursor.getColumnIndexOrThrow("source")),
                )
                list += PendingSyncSession(docId = docId, session = session)
            }
        }
        return list
    }

    fun observeSessions(uid: String): Flow<List<StudySession>> =
        sessionsSignal.map { loadSessions(uid) }

    private fun encodeSegments(segments: List<StudySegment>): String {
        val arr = JSONArray()
        segments.forEach { s ->
            arr.put(JSONObject().put("startTime", s.startTime).put("endTime", s.endTime))
        }
        return arr.toString()
    }

    private fun decodeSegments(raw: String?): List<StudySegment> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                val start = obj.optString("startTime")
                val end = obj.optString("endTime")
                if (start.isNotBlank() && end.isNotBlank()) StudySegment(start, end) else null
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val DB_NAME = "fenrir_ypt_local.db"
        private const val DB_VERSION = 1
    }
}
