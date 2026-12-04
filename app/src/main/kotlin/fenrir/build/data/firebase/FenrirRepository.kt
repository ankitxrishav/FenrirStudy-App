package fenrir.build.data.firebase

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date
import java.util.concurrent.TimeUnit
import fenrir.build.data.model.AccountabilityPair
import fenrir.build.data.model.BreakLog
import fenrir.build.data.model.DayMetaRecord
import fenrir.build.data.model.DdayItem
import fenrir.build.data.model.Habit
import fenrir.build.data.model.HabitLog
import fenrir.build.data.model.ReplyQuote
import fenrir.build.data.model.RoomChallenge
import fenrir.build.data.model.RoomChallengeProgress
import fenrir.build.data.model.RoomGoal
import fenrir.build.data.model.RoomMember
import fenrir.build.data.model.RoomMessage
import fenrir.build.data.model.SessionReaction
import fenrir.build.data.model.StudyRoom
import fenrir.build.data.model.StudySegment
import fenrir.build.data.model.StudySession
import fenrir.build.data.model.StudyTimeEngine
import fenrir.build.data.model.StudyTodo
import fenrir.build.data.model.Subject
import fenrir.build.data.model.TimerState
import fenrir.build.data.model.UserProfile
import fenrir.build.data.model.UserSettings
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class FenrirRepository {
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .build()
    }

    val firestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance().apply {
            firestoreSettings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                .build()
        }
    }

    suspend fun syncUserOnSignIn(user: FirebaseUser) {
        val ref = firestore.collection("users").document(user.uid)
        val snap = ref.get().await()
        if (!snap.exists()) {
            ref.set(
                mapOf(
                    "uid" to user.uid,
                    "displayName" to (user.displayName?.takeIf { it.isNotBlank() }
                        ?: user.email?.substringBefore("@") ?: "Scholar"),
                    "email" to (user.email ?: ""),
                    "photoURL" to (user.photoUrl?.toString() ?: ""),
                    "streak" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "lastLogin" to FieldValue.serverTimestamp(),
                )
            ).await()
        } else {
            ref.set(mapOf("lastLogin" to FieldValue.serverTimestamp()), SetOptions.merge()).await()
        }
    }

    suspend fun saveFcmToken(uid: String, token: String) {
        if (uid.isBlank() || token.isBlank()) return
        runCatching {
            firestore.collection("users").document(uid)
                .update("fcmTokens", FieldValue.arrayUnion(token)).await()
        }
    }

    fun observeUser(uid: String): Flow<UserProfile?> = callbackFlow {
        val reg = firestore.collection("users").document(uid)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                trySend(snap?.toUserProfile())
            }
        awaitClose { reg.remove() }
    }

    suspend fun updateSettings(uid: String, settings: UserSettings) {
        firestore.collection("users").document(uid)
            .set(mapOf("settings" to settings.toFirestoreMap()), SetOptions.merge())
            .await()
    }

    suspend fun updateSettingField(uid: String, field: String, value: Any) {
        firestore.collection("users").document(uid)
            .set(mapOf("settings" to mapOf(field to value)), SetOptions.merge())
            .await()
    }

    suspend fun updateStudyTarget(uid: String, targetHours: Double) {
        firestore.collection("users").document(uid)
            .set(mapOf("settings" to mapOf("studyTargetHours" to targetHours)), SetOptions.merge())
            .await()
    }

    // ---- Subjects ----

    fun observeSubjects(uid: String): Flow<List<Subject>> = callbackFlow {
        val reg = firestore.collection("subjects")
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                val items = snap?.documents?.mapNotNull { it.toSubject() } ?: emptyList()
                trySend(items)
            }
        awaitClose { reg.remove() }
    }

    suspend fun addSubject(uid: String, name: String, color: String, priority: String = "medium"): String {
        val docRef = firestore.collection("subjects").add(
            mapOf(
                "userId" to uid,
                "name" to name.trim(),
                "color" to color,
                "priority" to priority,
                "archived" to false,
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        return docRef.id
    }

    suspend fun updateSubject(subjectId: String, name: String, color: String, priority: String) {
        firestore.collection("subjects").document(subjectId).update(
            mapOf("name" to name.trim(), "color" to color, "priority" to priority)
        ).await()
    }

    suspend fun toggleArchiveSubject(subject: Subject) {
        firestore.collection("subjects").document(subject.id)
            .update("archived", !subject.archived)
            .await()
    }

    suspend fun deleteSubjectAndSessions(subjectId: String) {
        val sessSnap = firestore.collection("sessions")
            .whereEqualTo("subjectId", subjectId)
            .get()
            .await()
        val batch = firestore.batch()
        sessSnap.documents.forEach { batch.delete(it.reference) }
        batch.delete(firestore.collection("subjects").document(subjectId))
        batch.commit().await()
    }

    // ---- Sessions & Periodic Stats ----

    fun observeSessions(uid: String): Flow<List<StudySession>> = callbackFlow {
        val reg = firestore.collection("sessions")
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                val items = snap?.documents
                    ?.mapNotNull { it.toStudySession() }
                    ?.sortedByDescending { it.startTime }
                    ?: emptyList()
                trySend(items)
            }
        awaitClose { reg.remove() }
    }

    data class PeriodicStats(
        val todaySeconds: Int = 0,
        val todaySessions: Int = 0,
        val weeklySeconds: Int = 0,
        val weeklySessions: Int = 0,
        val monthlySeconds: Int = 0,
        val monthlySessions: Int = 0,
        val allTimeSeconds: Int = 0,
        val allTimeSessions: Int = 0,
        val currentSubjectTodaySeconds: Int = 0,
        val todaySubjectBreakdown: Map<String, Int> = emptyMap(),
    )

    suspend fun computeAndSyncPeriodicStats(
        uid: String,
        selectedSubjectId: String?,
        targetHours: Double = 2.0,
        dayMeta: Map<String, DayMetaRecord> = emptyMap(),
    ): PeriodicStats {
        val snap = firestore.collection("sessions").whereEqualTo("userId", uid).get().await()
        val allSessions = snap.documents.mapNotNull { it.toStudySession() }
        val nowMs = System.currentTimeMillis()
        val summary = StudyTimeEngine.computePeriodicStats(allSessions, selectedSubjectId, nowMs)
        val fullStats = StudyTimeEngine.computeStudyStatistics(allSessions, emptyList(), targetHours, nowMs, dayMeta = dayMeta)

        val stats = PeriodicStats(
            todaySeconds = summary.todaySeconds,
            todaySessions = summary.todaySessions,
            weeklySeconds = summary.weeklySeconds,
            weeklySessions = summary.weeklySessions,
            monthlySeconds = summary.monthlySeconds,
            monthlySessions = summary.monthlySessions,
            allTimeSeconds = summary.allTimeSeconds,
            allTimeSessions = summary.allTimeSessions,
            currentSubjectTodaySeconds = summary.currentSubjectTodaySeconds,
            todaySubjectBreakdown = summary.todaySubjectBreakdown,
        )

        val streakUpdates = mutableMapOf<String, Any>(
            "todaySeconds" to stats.todaySeconds,
            "todaySessions" to stats.todaySessions,
            "weeklySeconds" to stats.weeklySeconds,
            "weeklySessions" to stats.weeklySessions,
            "monthlySeconds" to stats.monthlySeconds,
            "monthlySessions" to stats.monthlySessions,
            "allTimeSeconds" to stats.allTimeSeconds,
            "allTimeSessions" to stats.allTimeSessions,
            "currentSubjectTodaySeconds" to stats.currentSubjectTodaySeconds,
            "todaySubjectBreakdown" to stats.todaySubjectBreakdown,
            "todayStatsDate" to summary.periodKeys.todayDateKey,
            "weeklyStatsKey" to summary.periodKeys.weekKey,
            "monthlyStatsKey" to summary.periodKeys.monthKey,
            "streak" to fullStats.currentStreak,
        )
        if (fullStats.currentStreak > 0 && summary.todaySeconds >= (targetHours * 3600.0).toInt()) {
            streakUpdates["lastStreakUpdate"] = summary.periodKeys.todayDateKey
        }

        runCatching {
            firestore.collection("users").document(uid).set(streakUpdates, SetOptions.merge()).await()
        }
        return stats
    }

    suspend fun updateDdays(uid: String, ddays: List<DdayItem>, mainDdayId: String?) {
        val payload = ddays.map {
            mapOf("id" to it.id, "title" to it.title, "targetDate" to it.targetDate)
        }
        firestore.collection("users").document(uid)
            .set(mapOf("ddays" to payload, "mainDdayId" to mainDdayId), SetOptions.merge())
            .await()
    }

    suspend fun updateStudyTodos(uid: String, todos: List<StudyTodo>) {
        val payload = todos.map { t ->
            buildMap<String, Any?> {
                put("id", t.id)
                put("subjectId", t.subjectId)
                put("text", t.text)
                put("dateKey", t.dateKey)
                put("completed", t.completed)
                if (t.estimatedMinutes != null) put("estimatedMinutes", t.estimatedMinutes)
                put("createdAt", t.createdAt)
                if (t.completedAt != null) put("completedAt", t.completedAt)
            }
        }
        firestore.collection("users").document(uid)
            .set(mapOf("studyTodos" to payload), SetOptions.merge())
            .await()
    }

    suspend fun updateDayMeta(uid: String, dayMeta: Map<String, DayMetaRecord>) {
        val payload = dayMeta.mapValues { (_, rec) ->
            mapOf(
                "isDayOff" to rec.isDayOff,
                "dayOffReason" to rec.dayOffReason,
                "closingRating" to rec.closingRating,
                "closingComment" to rec.closingComment,
                "breaks" to rec.breaks.map { b ->
                    mapOf(
                        "id" to b.id,
                        "dateKey" to b.dateKey,
                        "startTime" to b.startTime,
                        "endTime" to b.endTime,
                        "durationSeconds" to b.durationSeconds,
                        "tag" to b.tag,
                    )
                },
            )
        }
        firestore.collection("users").document(uid)
            .set(mapOf("dayMeta" to payload), SetOptions.merge())
            .await()
    }

    suspend fun addManualStudySession(
        uid: String,
        subjectId: String,
        dateKey: String,
        startHhMm: String,
        endHhMm: String,
    ): Boolean {
        if (subjectId.isBlank()) return false
        val date = runCatching { LocalDate.parse(dateKey) }.getOrNull() ?: return false
        val startTime = runCatching { LocalTime.parse(startHhMm.padStart(5, '0')) }.getOrNull() ?: return false
        val endTime = runCatching { LocalTime.parse(endHhMm.padStart(5, '0')) }.getOrNull() ?: return false
        val zone = ZoneId.systemDefault()
        val startInst = LocalDateTime.of(date, startTime).atZone(zone).toInstant()
        val endInst = LocalDateTime.of(date, endTime).atZone(zone).toInstant()
        val durationSec = ((endInst.toEpochMilli() - startInst.toEpochMilli()) / 1000L).toInt()
        if (durationSec < 60 || durationSec > 9 * 3600) return false

        val manualId = "man_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(5)}"
        val docId = "${uid}_${manualId}"
        val sIso = startInst.toString()
        val eIso = endInst.toString()
        firestore.collection("sessions").document(docId).set(
            mapOf(
                "userId" to uid,
                "subjectId" to subjectId,
                "mode" to "stopwatch",
                "source" to "manual",
                "startTime" to sIso,
                "endTime" to eIso,
                "duration" to durationSec,
                "pauseCount" to 0,
                "status" to "completed",
                "focusScore" to 100,
                "segments" to listOf(mapOf("startTime" to sIso, "endTime" to eIso)),
                "clientSessionId" to manualId,
            )
        ).await()
        return true
    }

    // ---- Timer State ----

    fun observeTimerState(uid: String): Flow<TimerState?> = callbackFlow {
        val reg = firestore.collection("timerStates").document(uid)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                trySend(snap?.toTimerState())
            }
        awaitClose { reg.remove() }
    }

    suspend fun pushTimerStateSnapshot(uid: String, state: TimerState) {
        val payload = hashMapOf<String, Any?>(
            "userId" to uid,
            "status" to state.status,
            "mode" to state.mode,
            "subjectId" to state.subjectId,
            "initialDuration" to state.initialDuration,
            "accumulatedTime" to state.accumulatedTime,
            "pauseCount" to state.pauseCount,
            "activeSessionId" to state.activeSessionId,
            "completedSegments" to state.completedSegments.map {
                mapOf("startTime" to it.startTime, "endTime" to it.endTime)
            },
            "localUpdatedMs" to state.localUpdatedMs,
            "startedAt" to (if (state.status == "running" && state.startedAtMillis > 0L) Timestamp(Date(state.startedAtMillis)) else null),
            "currentSegmentStart" to (if (state.status == "running" && state.currentSegmentStartMillis > 0L) Timestamp(Date(state.currentSegmentStartMillis)) else null),
            "clientStartedAtMs" to (if (state.status == "running" && state.clientStartedAtMs > 0L) state.clientStartedAtMs else null),
            "sessionStartTime" to (if (state.sessionStartTimeMillis > 0L) Timestamp(Date(state.sessionStartTimeMillis)) else null),
        )
        firestore.collection("timerStates").document(uid)
            .set(payload, SetOptions.merge())
            .await()
    }

    suspend fun uploadStudySession(docId: String, session: StudySession) {
        firestore.collection("sessions").document(docId).set(
            mapOf(
                "userId" to session.userId,
                "subjectId" to session.subjectId,
                "mode" to session.mode,
                "source" to session.source,
                "startTime" to session.startTime,
                "endTime" to session.endTime,
                "duration" to session.duration,
                "pauseCount" to session.pauseCount,
                "status" to session.status,
                "focusScore" to session.focusScore,
                "segments" to session.segments.map { mapOf("startTime" to it.startTime, "endTime" to it.endTime) },
                "clientSessionId" to (session.clientSessionId ?: docId),
            ),
            SetOptions.merge(),
        ).await()
    }

    suspend fun startOrResumeTimer(
        uid: String,
        mode: String,
        durationMinutes: Int,
        subjectId: String,
        existingState: TimerState?,
    ) {
        val ref = firestore.collection("timerStates").document(uid)
        val fallbackSessionId = UUID.randomUUID().toString().replace("-", "").take(16)
        val nowMs = System.currentTimeMillis()

        firestore.runTransaction { tx ->
            val snap = tx.get(ref)
            val cur = snap.toTimerState() ?: existingState
            if (cur?.status == "running") return@runTransaction null

            val isResuming = cur?.status == "paused"
            val accumulated = if (isResuming) cur.accumulatedTime else 0.0
            val initialDuration = if (isResuming && cur.initialDuration > 0) {
                cur.initialDuration
            } else {
                if (mode == "pomodoro") durationMinutes * 60 else 0
            }
            val sessionId = if (isResuming && !cur.activeSessionId.isNullOrBlank()) {
                cur.activeSessionId
            } else {
                fallbackSessionId
            }
            val segmentsList = if (isResuming) {
                cur.completedSegments.map { mapOf("startTime" to it.startTime, "endTime" to it.endTime) }
            } else {
                emptyList()
            }
            val pauseCount = if (isResuming) cur.pauseCount else 0

            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "status" to "running",
                "mode" to mode,
                "initialDuration" to initialDuration,
                "accumulatedTime" to accumulated,
                "startedAt" to FieldValue.serverTimestamp(),
                "currentSegmentStart" to FieldValue.serverTimestamp(),
                "clientStartedAtMs" to nowMs,
                "subjectId" to subjectId,
                "activeSessionId" to sessionId,
                "pauseCount" to pauseCount,
                "completedSegments" to segmentsList,
            )
            if (!isResuming || cur.sessionStartTimeMillis == 0L) {
                payload["sessionStartTime"] = FieldValue.serverTimestamp()
            }
            tx.set(ref, payload, SetOptions.merge())
            null
        }.await()
    }

    suspend fun pauseTimer(uid: String, state: TimerState) {
        val ref = firestore.collection("timerStates").document(uid)
        val nowMs = System.currentTimeMillis()

        firestore.runTransaction { tx ->
            val snap = tx.get(ref)
            val cur = snap.toTimerState() ?: state
            if (cur.status != "running") return@runTransaction null

            val startedMs = if (cur.startedAtMillis > 0L) cur.startedAtMillis else cur.clientStartedAtMs
            if (startedMs <= 0L) return@runTransaction null
            val segStartMs = if (cur.currentSegmentStartMillis > 0L) cur.currentSegmentStartMillis else startedMs
            val elapsedSinceStart = max(0.0, (nowMs - startedMs) / 1000.0)

            val nextSegs = cur.completedSegments.toMutableList()
            if (nowMs > segStartMs) {
                nextSegs += StudySegment(
                    startTime = Instant.ofEpochMilli(segStartMs).toString(),
                    endTime = Instant.ofEpochMilli(nowMs).toString(),
                )
            }

            tx.set(
                ref,
                mapOf(
                    "status" to "paused",
                    "accumulatedTime" to (cur.accumulatedTime + elapsedSinceStart),
                    "startedAt" to null,
                    "currentSegmentStart" to null,
                    "clientStartedAtMs" to null,
                    "pauseCount" to (cur.pauseCount + 1),
                    "completedSegments" to nextSegs.map { mapOf("startTime" to it.startTime, "endTime" to it.endTime) },
                ),
                SetOptions.merge(),
            )
            null
        }.await()
    }

    suspend fun resetTimer(uid: String, mode: String, durationMinutes: Int) {
        firestore.collection("timerStates").document(uid)
            .set(
                mapOf(
                    "userId" to uid,
                    "status" to "stopped",
                    "mode" to mode,
                    "accumulatedTime" to 0,
                    "startedAt" to null,
                    "currentSegmentStart" to null,
                    "clientStartedAtMs" to null,
                    "activeSessionId" to null,
                    "pauseCount" to 0,
                    "completedSegments" to emptyList<Map<String, Any>>(),
                    "initialDuration" to if (mode == "pomodoro") durationMinutes * 60 else 0,
                ),
                SetOptions.merge(),
            )
            .await()
    }

    suspend fun updateIdleTimerField(uid: String, updates: Map<String, Any>) {
        val ref = firestore.collection("timerStates").document(uid)
        val snap = ref.get().await()
        if (snap.exists()) {
            ref.set(updates, SetOptions.merge()).await()
        }
    }

    private data class ClaimedStopState(
        val sessionId: String,
        val subjectId: String,
        val mode: String,
        val sessionStartMs: Long,
        val totalElapsed: Double,
        val pauseCount: Int,
        val segments: List<StudySegment>,
    )

    suspend fun stopAndSaveSession(
        uid: String,
        timerState: TimerState,
        userProfile: UserProfile?,
        finalStatus: String,
        durationMinutesFallback: Int,
        activeRoomId: String?,
    ): Int {
        val ref = firestore.collection("timerStates").document(uid)
        val fallbackSessionId = UUID.randomUUID().toString().replace("-", "").take(16)
        val nowMs = System.currentTimeMillis()

        val claimed = firestore.runTransaction { tx ->
            val snap = tx.get(ref)
            val cur = snap.toTimerState() ?: return@runTransaction null
            if (cur.status == "stopped") return@runTransaction null

            var totalElapsed = cur.accumulatedTime
            val segs = cur.completedSegments.toMutableList()
            if (cur.status == "running") {
                val startedMs = if (cur.startedAtMillis > 0L) cur.startedAtMillis else cur.clientStartedAtMs
                val segStartMs = if (cur.currentSegmentStartMillis > 0L) cur.currentSegmentStartMillis else startedMs
                if (startedMs > 0L && nowMs > startedMs) {
                    totalElapsed += (nowMs - startedMs) / 1000.0
                }
                if (segStartMs > 0L && nowMs > segStartMs) {
                    segs += StudySegment(
                        startTime = Instant.ofEpochMilli(segStartMs).toString(),
                        endTime = Instant.ofEpochMilli(nowMs).toString(),
                    )
                }
            }

            tx.set(
                ref,
                mapOf(
                    "status" to "stopped",
                    "accumulatedTime" to 0,
                    "startedAt" to null,
                    "currentSegmentStart" to null,
                    "clientStartedAtMs" to null,
                    "activeSessionId" to null,
                    "pauseCount" to 0,
                    "completedSegments" to emptyList<Map<String, Any>>(),
                    "initialDuration" to if (cur.mode == "pomodoro") durationMinutesFallback * 60 else 0,
                ),
                SetOptions.merge(),
            )

            ClaimedStopState(
                sessionId = cur.activeSessionId?.takeIf { it.isNotBlank() } ?: fallbackSessionId,
                subjectId = cur.subjectId,
                mode = cur.mode,
                sessionStartMs = cur.sessionStartTimeMillis.takeIf { it > 0L }
                    ?: StudyTimeEngine.parseIsoMillis(segs.firstOrNull()?.startTime).takeIf { it > 0L }
                    ?: nowMs,
                totalElapsed = totalElapsed,
                pauseCount = cur.pauseCount,
                segments = segs,
            )
        }.await() ?: return 0

        val targetHours = userProfile?.settings?.studyTargetHours ?: 2.0
        val statsBefore = computeAndSyncPeriodicStats(uid, claimed.subjectId, targetHours)
        var finalDuration = claimed.totalElapsed.roundToInt()

        val todaySliceRatio = if (claimed.segments.isNotEmpty() && finalDuration > 0) {
            val todayPart = StudyTimeEngine.computeRunningTimerTodaySeconds(
                TimerState(
                    status = "paused",
                    subjectId = claimed.subjectId,
                    sessionStartTimeMillis = claimed.sessionStartMs,
                    accumulatedTime = finalDuration.toDouble(),
                    completedSegments = claimed.segments,
                ),
                nowMs,
            )
            (todayPart.toDouble() / finalDuration.toDouble()).coerceIn(0.0, 1.0)
        } else 1.0

        if (todaySliceRatio > 0.0) {
            val remainingSub = max(0, 21600 - statsBefore.currentSubjectTodaySeconds)
            val remainingDay = max(0, 79200 - statsBefore.todaySeconds)
            val maxTodaySec = min(remainingSub, remainingDay)
            val cappedTotal = (maxTodaySec / todaySliceRatio).roundToInt()
            if (finalDuration > cappedTotal) finalDuration = cappedTotal
        }

        if (finalDuration > 5 && claimed.sessionStartMs > 0L) {
            val startMs = StudyTimeEngine.parseIsoMillis(claimed.segments.firstOrNull()?.startTime)
                .takeIf { it > 0L } ?: claimed.sessionStartMs
            val endMs = StudyTimeEngine.parseIsoMillis(claimed.segments.lastOrNull()?.endTime)
                .takeIf { it > 0L } ?: (startMs + finalDuration * 1000L)

            val docId = "${uid}_${claimed.sessionId}"
            firestore.collection("sessions").document(docId).set(
                mapOf(
                    "userId" to uid,
                    "subjectId" to claimed.subjectId,
                    "mode" to claimed.mode,
                    "startTime" to Instant.ofEpochMilli(startMs).toString(),
                    "endTime" to Instant.ofEpochMilli(endMs).toString(),
                    "duration" to finalDuration,
                    "pauseCount" to claimed.pauseCount,
                    "status" to finalStatus,
                    "focusScore" to 100,
                    "segments" to claimed.segments.map { mapOf("startTime" to it.startTime, "endTime" to it.endTime) },
                    "clientSessionId" to claimed.sessionId,
                )
            ).await()

            computeAndSyncPeriodicStats(uid, claimed.subjectId, targetHours)
            if (!activeRoomId.isNullOrBlank()) {
                checkAndUpdateCollectiveStreak(activeRoomId)
            }
            return finalDuration
        }
        return 0
    }

    // ---- Habits ----

    fun observeHabits(uid: String): Flow<List<Habit>> = callbackFlow {
        val reg = firestore.collection("habits")
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                val list = snap?.documents?.mapNotNull { it.toHabit() }?.sortedBy { it.order } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeHabitLogs(uid: String): Flow<List<HabitLog>> = callbackFlow {
        val reg = firestore.collection("habitLogs")
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                val list = snap?.documents?.mapNotNull { it.toHabitLog() } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun toggleHabit(uid: String, habitId: String, dateKey: String, existingLog: HabitLog?) {
        val nowIso = Instant.now().toString()
        if (existingLog != null) {
            val nextStatus = if (existingLog.status == "completed") "pending" else "completed"
            firestore.collection("habitLogs").document(existingLog.id)
                .update(mapOf("status" to nextStatus, "timestamp" to nowIso))
                .await()
        } else {
            firestore.collection("habitLogs").add(
                mapOf(
                    "habitId" to habitId,
                    "userId" to uid,
                    "date" to dateKey,
                    "status" to "completed",
                    "timestamp" to nowIso,
                )
            ).await()
        }
    }

    suspend fun addHabit(
        uid: String,
        name: String,
        category: String,
        frequencyType: String,
        weekDays: List<Int>,
        startTime: String?,
        endTime: String?,
        nextOrder: Int,
    ) {
        firestore.collection("habits").add(
            mapOf(
                "userId" to uid,
                "name" to name.trim(),
                "category" to category,
                "frequencyType" to frequencyType,
                "weekDays" to weekDays,
                "reminderTime" to null,
                "startTime" to startTime,
                "endTime" to endTime,
                "order" to nextOrder,
                "createdAt" to Instant.now().toString(),
            )
        ).await()
    }

    suspend fun editHabit(
        habitId: String,
        name: String,
        category: String,
        frequencyType: String,
        weekDays: List<Int>,
        startTime: String?,
        endTime: String?,
    ) {
        firestore.collection("habits").document(habitId).update(
            mapOf(
                "name" to name.trim(),
                "category" to category,
                "frequencyType" to frequencyType,
                "weekDays" to weekDays,
                "startTime" to startTime,
                "endTime" to endTime,
            )
        ).await()
    }

    suspend fun deleteHabit(habitId: String, logs: List<HabitLog>) {
        firestore.collection("habits").document(habitId).delete().await()
        logs.filter { it.habitId == habitId }.forEach { log ->
            firestore.collection("habitLogs").document(log.id).delete().await()
        }
    }

    suspend fun swapHabitOrder(a: Habit, b: Habit) {
        val batch = firestore.batch()
        batch.update(firestore.collection("habits").document(a.id), "order", b.order)
        batch.update(firestore.collection("habits").document(b.id), "order", a.order)
        batch.commit().await()
    }

    suspend fun removeLegacySeededHabits(uid: String) {
        val snap = firestore.collection("habits").whereEqualTo("userId", uid).get().await()
        val legacyRefs = snap.documents.mapNotNull { doc ->
            val h = doc.toHabit() ?: return@mapNotNull null
            if (isLegacySeededHabit(h)) doc.reference else null
        }
        if (legacyRefs.isEmpty()) return
        val removedIds = legacyRefs.map { it.id }.toSet()
        val logsSnap = firestore.collection("habitLogs").whereEqualTo("userId", uid).get().await()
        val logRefs = logsSnap.documents.mapNotNull { doc ->
            val hid = doc.getString("habitId")
            if (hid != null && hid in removedIds) doc.reference else null
        }
        (legacyRefs + logRefs).chunked(400).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { batch.delete(it) }
            batch.commit().await()
        }
    }

    private fun isLegacySeededHabit(habit: Habit): Boolean {
        if (habit.frequencyType != "daily") return false
        if (!habit.startTime.isNullOrBlank() || !habit.endTime.isNullOrBlank()) return false
        return when (habit.name.trim().lowercase()) {
            "deep work session" -> habit.category == "work"
            "stay hydrated" -> habit.category == "health"
            "physical activity" -> habit.category == "exercise"
            else -> false
        }
    }

    // ---- Study Rooms & Social ----

    fun observeMyRoomIds(uid: String): Flow<List<String>> = callbackFlow {
        val reg = firestore.collectionGroup("members")
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                val ids = snap?.documents
                    ?.mapNotNull { it.getString("roomId") }
                    ?.distinct()
                    ?: emptyList()
                trySend(ids)
            }
        awaitClose { reg.remove() }
    }

    fun observeRoom(roomId: String): Flow<StudyRoom?> = callbackFlow {
        val reg = firestore.collection("rooms").document(roomId)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                trySend(snap?.toStudyRoom())
            }
        awaitClose { reg.remove() }
    }

    fun observeRoomMembers(roomId: String): Flow<List<RoomMember>> = callbackFlow {
        val reg = firestore.collection("rooms").document(roomId).collection("members")
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                val timerOrder = mapOf("running" to 0, "paused" to 1, "stopped" to 2)
                val statusOrder = mapOf("studying" to 0, "break" to 1, "idle" to 2, "offline" to 3)
                val list = snap?.documents?.mapNotNull { it.toRoomMember() }?.sortedWith(
                    compareBy<RoomMember> { m ->
                        m.timerStatus?.let { timerOrder[it] ?: 3 } ?: (statusOrder[m.status] ?: 4)
                    }.thenBy { it.displayName.lowercase() }
                ) ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.distinctUntilChanged()

    fun observeRoomMessages(roomId: String): Flow<List<RoomMessage>> = callbackFlow {
        val reg = firestore.collection("rooms").document(roomId).collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limit(80)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                trySend(snap?.documents?.mapNotNull { it.toRoomMessage() } ?: emptyList())
            }
        awaitClose { reg.remove() }
    }

    fun observeRoomChallenges(roomId: String): Flow<List<RoomChallenge>> = callbackFlow {
        val reg = firestore.collection("rooms").document(roomId).collection("challenges")
            .whereEqualTo("status", "active")
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                trySend(snap?.documents?.mapNotNull { it.toRoomChallenge() } ?: emptyList())
            }
        awaitClose { reg.remove() }
    }

    fun observeChallengeProgress(roomId: String): Flow<List<RoomChallengeProgress>> = callbackFlow {
        val reg = firestore.collection("rooms").document(roomId).collection("challengeProgress")
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                trySend(snap?.documents?.mapNotNull { it.toChallengeProgress() } ?: emptyList())
            }
        awaitClose { reg.remove() }
    }

    fun observeRoomGoals(roomId: String): Flow<List<RoomGoal>> = callbackFlow {
        val reg = firestore.collection("rooms").document(roomId).collection("goals")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                trySend(snap?.documents?.mapNotNull { it.toRoomGoal() } ?: emptyList())
            }
        awaitClose { reg.remove() }
    }

    fun observePairs(roomId: String): Flow<List<AccountabilityPair>> = callbackFlow {
        val reg = firestore.collection("rooms").document(roomId).collection("pairs")
            .whereEqualTo("active", true)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                trySend(snap?.documents?.mapNotNull { it.toAccountabilityPair() } ?: emptyList())
            }
        awaitClose { reg.remove() }
    }

    suspend fun fetchRecentMemberSessions(memberIds: List<String>, lookbackDays: Int = 60): List<StudySession> {
        if (memberIds.isEmpty()) return emptyList()
        val lookbackIso = LocalDate.now().minusDays(lookbackDays.toLong())
            .atStartOfDay(ZoneId.systemDefault()).toInstant().toString()
        val result = mutableListOf<StudySession>()
        for (chunk in memberIds.chunked(30)) {
            val snap = firestore.collection("sessions")
                .whereIn("userId", chunk)
                .whereGreaterThanOrEqualTo("startTime", lookbackIso)
                .get()
                .await()
            result += snap.documents.mapNotNull { it.toStudySession() }
        }
        return result.sortedByDescending { it.startTime }
    }

    fun observeRoomSessionReactions(roomId: String): Flow<List<SessionReaction>> = callbackFlow {
        val reg = firestore.collection("sessionReactions")
            .whereEqualTo("roomId", roomId)
            .addSnapshotListener { snap, err ->
                if (err != null) return@addSnapshotListener
                trySend(snap?.documents?.mapNotNull { it.toSessionReaction() } ?: emptyList())
            }
        awaitClose { reg.remove() }
    }

    suspend fun toggleSessionReaction(
        sessionId: String,
        roomId: String,
        uid: String,
        displayName: String,
        emoji: String,
        existingOwnReactionId: String?,
    ) {
        if (existingOwnReactionId != null) {
            firestore.collection("sessionReactions").document(existingOwnReactionId).delete().await()
        } else {
            firestore.collection("sessionReactions").add(
                mapOf(
                    "sessionId" to sessionId,
                    "roomId" to roomId,
                    "fromUserId" to uid,
                    "fromDisplayName" to displayName,
                    "emoji" to emoji,
                    "createdAt" to Instant.now().toString(),
                )
            ).await()
        }
    }

    private fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars.random() }.joinToString("")
    }

    suspend fun createRoom(
        user: FirebaseUser,
        name: String,
        description: String,
        password: String,
    ): String {
        val existingMembers = firestore.collectionGroup("members")
            .whereEqualTo("userId", user.uid)
            .get()
            .await()
        if (!existingMembers.isEmpty) {
            throw IllegalStateException("Leave your current study room before creating another.")
        }

        val now = Instant.now().toString()
        val code = generateRoomCode()
        val roomRef = firestore.collection("rooms").add(
            mapOf(
                "name" to name.trim(),
                "description" to description.trim(),
                "code" to code,
                "password" to password,
                "ownerId" to user.uid,
                "memberIds" to listOf(user.uid),
                "createdAt" to now,
                "totalMemberCount" to 1,
                "collectiveStreak" to 0,
                "lastCollectiveStreakUpdate" to "",
            )
        ).await()

        val roomId = roomRef.id
        val display = user.displayName ?: user.email?.substringBefore("@") ?: "Scholar"
        val photo = user.photoUrl?.toString() ?: ""

        firestore.collection("rooms").document(roomId).collection("members").document(user.uid)
            .set(
                mapOf(
                    "roomId" to roomId,
                    "userId" to user.uid,
                    "role" to "owner",
                    "joinedAt" to now,
                    "status" to "idle",
                    "displayName" to display,
                    "photoURL" to photo,
                    "lastSeen" to now,
                )
            ).await()

        firestore.collection("rooms").document(roomId).collection("messages").add(
            mapOf(
                "type" to "system",
                "text" to "Room created by $display",
                "createdAt" to now,
                "userId" to user.uid,
                "displayName" to display,
                "photoURL" to photo,
                "roomId" to roomId,
            )
        ).await()

        return roomId
    }

    suspend fun joinRoomByCode(user: FirebaseUser, code: String, password: String): String {
        val existingMembers = firestore.collectionGroup("members")
            .whereEqualTo("userId", user.uid)
            .get()
            .await()
        if (!existingMembers.isEmpty) {
            throw IllegalStateException("Leave your current study room before joining another.")
        }

        val snap = firestore.collection("rooms")
            .whereEqualTo("code", code.trim().uppercase())
            .get()
            .await()
        if (snap.isEmpty) throw IllegalArgumentException("Room not found for that code.")

        val docSnap = snap.documents.first()
        val room = docSnap.toStudyRoom() ?: throw IllegalArgumentException("Invalid room data.")
        if (room.password.isNotEmpty() && room.password != password) {
            throw IllegalArgumentException("Incorrect room password.")
        }

        val now = Instant.now().toString()
        val display = user.displayName ?: user.email?.substringBefore("@") ?: "Scholar"
        val photo = user.photoUrl?.toString() ?: ""

        firestore.collection("rooms").document(room.id).collection("members").document(user.uid)
            .set(
                mapOf(
                    "roomId" to room.id,
                    "userId" to user.uid,
                    "role" to "member",
                    "joinedAt" to now,
                    "status" to "idle",
                    "displayName" to display,
                    "photoURL" to photo,
                    "lastSeen" to now,
                )
            ).await()

        firestore.collection("rooms").document(room.id).update(
            mapOf(
                "memberIds" to FieldValue.arrayUnion(user.uid),
                "totalMemberCount" to FieldValue.increment(1),
            )
        ).await()

        firestore.collection("rooms").document(room.id).collection("messages").add(
            mapOf(
                "type" to "system",
                "text" to "$display joined the room",
                "createdAt" to now,
                "userId" to user.uid,
                "displayName" to display,
                "photoURL" to photo,
                "roomId" to room.id,
            )
        ).await()

        return room.id
    }

    suspend fun leaveRoom(user: FirebaseUser, roomId: String, targetUserId: String? = null) {
        val uid = targetUserId ?: user.uid
        val now = Instant.now().toString()
        val display = user.displayName ?: "Someone"

        if (targetUserId == null) {
            firestore.collection("rooms").document(roomId).collection("messages").add(
                mapOf(
                    "type" to "system",
                    "text" to "$display left the room",
                    "createdAt" to now,
                    "userId" to user.uid,
                    "displayName" to display,
                    "photoURL" to "",
                    "roomId" to roomId,
                )
            ).await()
        }

        firestore.collection("rooms").document(roomId).collection("members").document(uid).delete().await()
        firestore.collection("rooms").document(roomId).update(
            mapOf(
                "memberIds" to FieldValue.arrayRemove(uid),
                "totalMemberCount" to FieldValue.increment(-1),
            )
        ).await()
    }

    suspend fun updateRoomDetails(roomId: String, name: String, description: String, password: String) {
        firestore.collection("rooms").document(roomId).update(
            mapOf("name" to name.trim(), "description" to description.trim(), "password" to password)
        ).await()
    }

    suspend fun updateRoomChatTheme(roomId: String, themeId: String) {
        firestore.collection("rooms").document(roomId).update("chatTheme", themeId).await()
    }

    suspend fun deleteRoom(roomId: String) {
        val roomRef = firestore.collection("rooms").document(roomId)
        for (sub in listOf("members", "messages", "goals", "challenges", "challengeProgress", "pairs")) {
            val docs = roomRef.collection(sub).get().await()
            for (chunk in docs.documents.chunked(400)) {
                val batch = firestore.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
        }
        roomRef.delete().await()
    }

    // ---- Shared Focus ----

    suspend fun startSharedFocus(roomId: String, uid: String, workDur: Int, breakDur: Int) {
        firestore.collection("rooms").document(roomId).update(
            "sharedFocus",
            mapOf(
                "status" to "running",
                "mode" to "work",
                "startedAt" to Instant.now().toString(),
                "workDuration" to workDur,
                "breakDuration" to breakDur,
                "cycleCount" to 0,
                "startedBy" to uid,
                "pausedElapsed" to 0.0,
            ),
        ).await()
    }

    suspend fun pauseSharedFocus(roomId: String, currentElapsed: Double) {
        firestore.collection("rooms").document(roomId).update(
            mapOf(
                "sharedFocus.status" to "paused",
                "sharedFocus.pausedElapsed" to max(0.0, currentElapsed),
            )
        ).await()
    }

    suspend fun resumeSharedFocus(roomId: String) {
        firestore.collection("rooms").document(roomId).update(
            mapOf(
                "sharedFocus.status" to "running",
                "sharedFocus.startedAt" to Instant.now().toString(),
            )
        ).await()
    }

    suspend fun advanceSharedFocusPhase(roomId: String, nextMode: String, cycleCount: Int) {
        firestore.collection("rooms").document(roomId).update(
            mapOf(
                "sharedFocus.mode" to nextMode,
                "sharedFocus.startedAt" to Instant.now().toString(),
                "sharedFocus.cycleCount" to cycleCount,
                "sharedFocus.pausedElapsed" to 0.0,
            )
        ).await()
    }

    suspend fun endSharedFocus(roomId: String, uid: String, workDur: Int, breakDur: Int, cycleCount: Int) {
        firestore.collection("rooms").document(roomId).update(
            "sharedFocus",
            mapOf(
                "status" to "stopped",
                "mode" to "work",
                "startedAt" to Instant.now().toString(),
                "workDuration" to workDur,
                "breakDuration" to breakDur,
                "cycleCount" to cycleCount,
                "startedBy" to uid,
                "pausedElapsed" to 0.0,
            ),
        ).await()
    }

    // ---- Chat / Challenges / Goals / Pairs ----

    suspend fun sendChatMessage(
        roomId: String,
        user: FirebaseUser,
        text: String,
        replyTo: ReplyQuote? = null,
        mentions: List<String> = emptyList(),
        forcePing: Boolean = false,
    ) {
        val display = user.displayName ?: user.email?.substringBefore("@") ?: "Scholar"
        val cleaned = text.trim()
        val distinctMentions = mentions.filter { it.isNotBlank() && it != user.uid }.distinct()
        val payload = mutableMapOf<String, Any>(
            "roomId" to roomId,
            "userId" to user.uid,
            "displayName" to display,
            "photoURL" to (user.photoUrl?.toString() ?: ""),
            "text" to cleaned,
            "createdAt" to Instant.now().toString(),
            "type" to "message",
            "forcePing" to forcePing,
        )
        if (distinctMentions.isNotEmpty()) {
            payload["mentions"] = distinctMentions
        }
        if (replyTo != null) {
            payload["replyTo"] = mapOf(
                "id" to replyTo.id,
                "displayName" to replyTo.displayName,
                "text" to (replyTo.text ?: ""),
                "imageUrl" to (replyTo.imageUrl ?: ""),
            )
        }
        val ref = firestore.collection("rooms").document(roomId).collection("messages").add(payload).await()
        triggerChatPushNotification(
            roomId = roomId,
            messageId = ref.id,
            senderId = user.uid,
            senderName = display,
            text = cleaned,
            mentionedUserIds = distinctMentions,
            forcePing = forcePing,
        )
    }

    fun triggerChatPushNotification(
        roomId: String,
        messageId: String,
        senderId: String,
        senderName: String,
        text: String,
        mentionedUserIds: List<String>,
        forcePing: Boolean,
    ) {
        runCatching {
            val json = JSONObject().apply {
                put("roomId", roomId)
                put("messageId", messageId)
                put("senderId", senderId)
                put("senderName", senderName)
                put("text", text)
                put("forcePing", forcePing)
                put("mentionedUserIds", JSONArray(mentionedUserIds))
            }
            val body = json.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val req = Request.Builder()
                .url("https://fenrirstudy.vercel.app/api/notify")
                .post(body)
                .build()
            httpClient.newCall(req).enqueue(object : okhttp3.Callback {
                override fun onFailure(call: okhttp3.Call, e: java.io.IOException) {}
                override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                    response.close()
                }
            })
        }
    }

    suspend fun toggleMessageReaction(roomId: String, message: RoomMessage, uid: String, emoji: String) {
        val reactors = message.reactions[emoji] ?: emptyList()
        val op = if (uid in reactors) FieldValue.arrayRemove(uid) else FieldValue.arrayUnion(uid)
        firestore.collection("rooms").document(roomId).collection("messages").document(message.id)
            .update("reactions.$emoji", op)
            .await()
    }

    suspend fun createChallenge(
        roomId: String,
        uid: String,
        title: String,
        description: String,
        targetHours: Double,
        days: Int,
    ) {
        val now = Instant.now()
        val end = now.plusSeconds(days.toLong() * 86400L)
        firestore.collection("rooms").document(roomId).collection("challenges").add(
            mapOf(
                "roomId" to roomId,
                "createdBy" to uid,
                "title" to title.trim(),
                "description" to description.trim(),
                "targetHours" to targetHours,
                "startDate" to now.toString(),
                "endDate" to end.toString(),
                "participantIds" to listOf(uid),
                "status" to "active",
            )
        ).await()
    }

    suspend fun joinChallenge(roomId: String, challengeId: String, uid: String) {
        firestore.collection("rooms").document(roomId).collection("challenges").document(challengeId)
            .update("participantIds", FieldValue.arrayUnion(uid))
            .await()
    }

    suspend fun addRoomGoal(roomId: String, user: FirebaseUser, text: String, targetDate: String) {
        val display = user.displayName ?: user.email?.substringBefore("@") ?: "Scholar"
        firestore.collection("rooms").document(roomId).collection("goals").add(
            mapOf(
                "roomId" to roomId,
                "userId" to user.uid,
                "displayName" to display,
                "text" to text.trim(),
                "targetDate" to targetDate,
                "completed" to false,
                "createdAt" to Instant.now().toString(),
            )
        ).await()
    }

    suspend fun toggleRoomGoal(roomId: String, goal: RoomGoal) {
        firestore.collection("rooms").document(roomId).collection("goals").document(goal.id)
            .update("completed", !goal.completed)
            .await()
    }

    suspend fun pairUp(roomId: String, uid: String, targetUid: String) {
        firestore.collection("rooms").document(roomId).collection("pairs").add(
            mapOf(
                "roomId" to roomId,
                "userIds" to listOf(uid, targetUid),
                "checkInTime" to "21:00",
                "createdAt" to Instant.now().toString(),
                "active" to true,
            )
        ).await()
    }

    suspend fun unpair(roomId: String, pairId: String) {
        firestore.collection("rooms").document(roomId).collection("pairs").document(pairId)
            .update("active", false)
            .await()
    }

    // ---- Presence Sync ----

    suspend fun syncRoomPresence(
        roomId: String,
        uid: String,
        timerState: TimerState?,
        subjects: List<Subject>,
        userProfile: UserProfile?,
        selectedSubjectId: String?,
        mode: String,
    ) {
        val nowMs = System.currentTimeMillis()
        val keys = StudyTimeEngine.getPeriodKeys(nowMs)
        val subject = subjects.firstOrNull { it.id == selectedSubjectId }
        val timerStatus = when (timerState?.status) {
            "running" -> "running"
            "paused" -> "paused"
            else -> "stopped"
        }
        val memberStatus = when (timerStatus) {
            "running" -> "studying"
            "paused" -> "break"
            else -> "idle"
        }
        val effectiveStartMs = when {
            timerState == null -> 0L
            timerState.startedAtMillis > 0L -> timerState.startedAtMillis
            else -> timerState.clientStartedAtMs
        }
        val startedAtIso = if (timerStatus == "running" && effectiveStartMs > 0L) {
            Instant.ofEpochMilli(effectiveStartMs).toString()
        } else null

        val todayFresh = userProfile?.todayStatsDate.isNullOrBlank() || userProfile?.todayStatsDate == keys.todayDateKey
        val weekFresh = userProfile?.weeklyStatsKey.isNullOrBlank() || userProfile?.weeklyStatsKey == keys.weekKey
        val monthFresh = userProfile?.monthlyStatsKey.isNullOrBlank() || userProfile?.monthlyStatsKey == keys.monthKey

        val breakdown = if (todayFresh) {
            (userProfile?.todaySubjectBreakdown ?: emptyMap())
                .mapNotNull { (subId, secs) ->
                    val sub = subjects.firstOrNull { it.id == subId }
                    if (sub != null && secs > 0) {
                        mapOf("id" to subId, "name" to sub.name, "color" to sub.color, "seconds" to secs)
                    } else null
                }
                .sortedByDescending { (it["seconds"] as Int) }
        } else emptyList()

        val mainDday = StudyTimeEngine.pickMainDday(userProfile?.ddays ?: emptyList(), userProfile?.mainDdayId)
        val isDayOffToday = userProfile?.dayMeta?.get(keys.todayDateKey)?.isDayOff == true

        val update = mapOf(
            "status" to memberStatus,
            "lastSeen" to Instant.ofEpochMilli(nowMs).toString(),
            "timerStatus" to timerStatus,
            "timerMode" to mode,
            "subjectId" to selectedSubjectId,
            "subjectName" to subject?.name,
            "subjectColor" to subject?.color,
            "startedAt" to startedAtIso,
            "clientStartedAtMs" to (if (timerStatus == "running" && effectiveStartMs > 0L) effectiveStartMs else null),
            "accumulatedTime" to (timerState?.accumulatedTime ?: 0.0),
            "initialDuration" to (timerState?.initialDuration ?: 1500),
            "todaySessions" to (if (todayFresh) (userProfile?.todaySessions ?: 0) else 0),
            "todaySeconds" to (if (todayFresh) (userProfile?.todaySeconds ?: 0) else 0),
            "weeklySessions" to (if (weekFresh) (userProfile?.weeklySessions ?: 0) else 0),
            "weeklySeconds" to (if (weekFresh) (userProfile?.weeklySeconds ?: 0) else 0),
            "monthlySessions" to (if (monthFresh) (userProfile?.monthlySessions ?: 0) else 0),
            "monthlySeconds" to (if (monthFresh) (userProfile?.monthlySeconds ?: 0) else 0),
            "allTimeSessions" to (userProfile?.allTimeSessions ?: 0),
            "allTimeSeconds" to (userProfile?.allTimeSeconds ?: 0),
            "currentSubjectTodaySeconds" to (if (todayFresh) (userProfile?.currentSubjectTodaySeconds ?: 0) else 0),
            "todaySubjectBreakdown" to breakdown,
            "todayStatsDate" to keys.todayDateKey,
            "weeklyStatsKey" to keys.weekKey,
            "monthlyStatsKey" to keys.monthKey,
            "isDayOffToday" to isDayOffToday,
            "mainDdayTitle" to mainDday?.title,
            "mainDdayDate" to mainDday?.targetDate,
        )

        runCatching {
            firestore.collection("rooms").document(roomId).collection("members").document(uid)
                .update(update)
                .await()
        }
    }

    suspend fun broadcastTimerFinished(roomId: String, uid: String) {
        runCatching {
            firestore.collection("rooms").document(roomId).collection("members").document(uid)
                .update("finishedAt", Instant.now().toString())
                .await()
        }
    }

    suspend fun clearTimerFinished(roomId: String, uid: String) {
        runCatching {
            firestore.collection("rooms").document(roomId).collection("members").document(uid)
                .update("finishedAt", null)
                .await()
        }
    }

    suspend fun checkAndUpdateCollectiveStreak(roomId: String) {
        runCatching {
            val today = LocalDate.now()
            val todayStr = today.toString()
            val yesterdayStr = today.minusDays(1).toString()
            val lookbackIso = today.minusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toString()

            val roomSnap = firestore.collection("rooms").document(roomId).get().await()
            val room = roomSnap.toStudyRoom() ?: return
            if (room.memberIds.isEmpty()) return

            val nowMs = System.currentTimeMillis()
            var hasStudyToday = false
            for (chunk in room.memberIds.chunked(30)) {
                val sessSnap = firestore.collection("sessions")
                    .whereIn("userId", chunk)
                    .whereGreaterThanOrEqualTo("startTime", lookbackIso)
                    .get()
                    .await()
                val sessions = sessSnap.documents.mapNotNull { it.toStudySession() }
                if (StudyTimeEngine.computePeriodicStats(sessions, null, nowMs).todaySeconds > 0) {
                    hasStudyToday = true
                    break
                }
            }
            if (!hasStudyToday) return

            val last = room.lastCollectiveStreakUpdate
            if (last == todayStr) return
            val newStreak = if (last == yesterdayStr) room.collectiveStreak + 1 else 1
            firestore.collection("rooms").document(roomId).update(
                mapOf(
                    "collectiveStreak" to newStreak,
                    "lastCollectiveStreakUpdate" to todayStr,
                )
            ).await()
        }
    }
}
