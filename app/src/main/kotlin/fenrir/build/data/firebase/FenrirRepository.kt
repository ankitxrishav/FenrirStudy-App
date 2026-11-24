package fenrir.build.data.firebase

import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import fenrir.build.data.model.AccountabilityPair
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
import fenrir.build.data.model.StudySession
import fenrir.build.data.model.Subject
import fenrir.build.data.model.TimerState
import fenrir.build.data.model.UserProfile
import fenrir.build.data.model.UserSettings
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class FenrirRepository {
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

    suspend fun computeAndSyncPeriodicStats(uid: String, selectedSubjectId: String?): PeriodicStats {
        val snap = firestore.collection("sessions").whereEqualTo("userId", uid).get().await()
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val todayStartMs = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val weekStartMs = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .atStartOfDay(zone).toInstant().toEpochMilli()
        val monthStartMs = today.withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()

        var todaySec = 0
        var todayCount = 0
        var weekSec = 0
        var weekCount = 0
        var monthSec = 0
        var monthCount = 0
        var allSec = 0
        var allCount = 0
        var currentSubSec = 0
        val breakdown = mutableMapOf<String, Int>()

        snap.documents.forEach { d ->
            val session = d.toStudySession() ?: return@forEach
            val ms = runCatching { Instant.parse(session.startTime).toEpochMilli() }.getOrDefault(0L)
            if (ms <= 0L) return@forEach
            allSec += session.duration
            allCount++
            if (ms >= todayStartMs) {
                todaySec += session.duration
                todayCount++
                if (!selectedSubjectId.isNullOrBlank() && session.subjectId == selectedSubjectId) {
                    currentSubSec += session.duration
                }
                if (session.subjectId.isNotBlank()) {
                    breakdown[session.subjectId] = (breakdown[session.subjectId] ?: 0) + session.duration
                }
            }
            if (ms >= weekStartMs) {
                weekSec += session.duration
                weekCount++
            }
            if (ms >= monthStartMs) {
                monthSec += session.duration
                monthCount++
            }
        }

        val stats = PeriodicStats(
            todaySeconds = todaySec,
            todaySessions = todayCount,
            weeklySeconds = weekSec,
            weeklySessions = weekCount,
            monthlySeconds = monthSec,
            monthlySessions = monthCount,
            allTimeSeconds = allSec,
            allTimeSessions = allCount,
            currentSubjectTodaySeconds = currentSubSec,
            todaySubjectBreakdown = breakdown,
        )

        runCatching {
            firestore.collection("users").document(uid).set(
                mapOf(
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
                ),
                SetOptions.merge(),
            ).await()
        }
        return stats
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

    suspend fun startOrResumeTimer(
        uid: String,
        mode: String,
        durationMinutes: Int,
        subjectId: String,
        existingState: TimerState?,
    ) {
        val isResuming = existingState?.status == "paused"
        val accumulated = if (isResuming) existingState.accumulatedTime else 0.0
        val initialDuration = if (isResuming) existingState.initialDuration else {
            if (mode == "pomodoro") durationMinutes * 60 else 0
        }
        val payload = mutableMapOf<String, Any?>(
            "userId" to uid,
            "status" to "running",
            "mode" to mode,
            "initialDuration" to initialDuration,
            "accumulatedTime" to accumulated,
            "startedAt" to FieldValue.serverTimestamp(),
            "subjectId" to subjectId,
        )
        if (!isResuming || existingState.sessionStartTimeMillis == 0L) {
            payload["sessionStartTime"] = FieldValue.serverTimestamp()
        }
        firestore.collection("timerStates").document(uid)
            .set(payload, SetOptions.merge())
            .await()
    }

    suspend fun pauseTimer(uid: String, state: TimerState) {
        if (state.status != "running") return
        val elapsedSinceStart = if (state.startedAtMillis > 0L) {
            max(0.0, (System.currentTimeMillis() - state.startedAtMillis) / 1000.0)
        } else 0.0
        firestore.collection("timerStates").document(uid)
            .set(
                mapOf(
                    "status" to "paused",
                    "accumulatedTime" to (state.accumulatedTime + elapsedSinceStart),
                    "startedAt" to null,
                ),
                SetOptions.merge(),
            )
            .await()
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

    suspend fun stopAndSaveSession(
        uid: String,
        timerState: TimerState,
        userProfile: UserProfile?,
        finalStatus: String,
        durationMinutesFallback: Int,
        activeRoomId: String?,
    ): Int {
        firestore.collection("timerStates").document(uid)
            .set(
                mapOf(
                    "status" to "stopped",
                    "accumulatedTime" to 0,
                    "startedAt" to null,
                    "initialDuration" to if (timerState.mode == "pomodoro") durationMinutesFallback * 60 else 0,
                ),
                SetOptions.merge(),
            )
            .await()

        var finalElapsed = timerState.accumulatedTime
        if (timerState.status == "running" && timerState.startedAtMillis > 0L) {
            finalElapsed += max(0.0, (System.currentTimeMillis() - timerState.startedAtMillis) / 1000.0)
        }

        val stats = computeAndSyncPeriodicStats(uid, timerState.subjectId)
        val remainingSubject = max(0, 21600 - stats.currentSubjectTodaySeconds)
        val remainingDaily = max(0, 79200 - stats.todaySeconds)
        val effectiveLimit = min(remainingSubject, remainingDaily)
        val finalDuration = min(effectiveLimit, finalElapsed.roundToInt())

        if (finalDuration > 5 && timerState.sessionStartTimeMillis > 0L) {
            val startIso = Instant.ofEpochMilli(timerState.sessionStartTimeMillis).toString()
            val endIso = Instant.ofEpochMilli(timerState.sessionStartTimeMillis + finalDuration * 1000L).toString()

            firestore.collection("sessions").add(
                mapOf(
                    "userId" to uid,
                    "subjectId" to timerState.subjectId,
                    "mode" to timerState.mode,
                    "startTime" to startIso,
                    "endTime" to endIso,
                    "duration" to finalDuration,
                    "pauseCount" to 0,
                    "status" to finalStatus,
                    "focusScore" to 100,
                )
            ).await()

            val updatedStats = computeAndSyncPeriodicStats(uid, timerState.subjectId)
            val today = LocalDate.now().toString()
            val yesterday = LocalDate.now().minusDays(1).toString()
            val targetHours = userProfile?.settings?.studyTargetHours ?: 2.0

            val userUpdates = mutableMapOf<String, Any>(
                "todaySessions" to updatedStats.todaySessions,
                "todaySeconds" to updatedStats.todaySeconds,
                "todayStatsDate" to today,
            )

            if (updatedStats.todaySeconds >= (targetHours * 3600).toInt()) {
                val lastUpdate = userProfile?.lastStreakUpdate
                if (lastUpdate != today) {
                    val newStreak = if (lastUpdate == yesterday) (userProfile?.streak ?: 0) + 1 else 1
                    userUpdates["streak"] = newStreak
                    userUpdates["lastStreakUpdate"] = today
                }
            }
            firestore.collection("users").document(uid).update(userUpdates).await()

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

    suspend fun seedStarterHabits(uid: String) {
        val defaults = listOf(
            Triple("Deep Work Session", "work", "09:00"),
            Triple("Stay Hydrated", "health", null),
            Triple("Physical Activity", "exercise", null),
        )
        defaults.forEachIndexed { idx, (name, cat, reminder) ->
            firestore.collection("habits").add(
                mapOf(
                    "userId" to uid,
                    "name" to name,
                    "category" to cat,
                    "frequencyType" to "daily",
                    "weekDays" to emptyList<Int>(),
                    "reminderTime" to reminder,
                    "startTime" to null,
                    "endTime" to null,
                    "order" to idx + 1,
                    "createdAt" to Instant.now().toString(),
                )
            ).await()
        }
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
    }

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

    suspend fun fetchRecentMemberSessions(memberIds: List<String>): List<StudySession> {
        if (memberIds.isEmpty()) return emptyList()
        val result = mutableListOf<StudySession>()
        for (chunk in memberIds.chunked(30)) {
            val snap = firestore.collection("sessions")
                .whereIn("userId", chunk)
                .orderBy("startTime", Query.Direction.DESCENDING)
                .limit(20)
                .get()
                .await()
            result += snap.documents.mapNotNull { it.toStudySession() }
        }
        return result.sortedByDescending { it.startTime }.take(25)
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
    ) {
        val display = user.displayName ?: user.email?.substringBefore("@") ?: "Scholar"
        val payload = mutableMapOf<String, Any>(
            "roomId" to roomId,
            "userId" to user.uid,
            "displayName" to display,
            "photoURL" to (user.photoUrl?.toString() ?: ""),
            "text" to text.trim(),
            "createdAt" to Instant.now().toString(),
            "type" to "message",
        )
        if (replyTo != null) {
            payload["replyTo"] = mapOf(
                "id" to replyTo.id,
                "displayName" to replyTo.displayName,
                "text" to (replyTo.text ?: ""),
                "imageUrl" to (replyTo.imageUrl ?: ""),
            )
        }
        firestore.collection("rooms").document(roomId).collection("messages").add(payload).await()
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
        val subject = subjects.firstOrNull { it.id == selectedSubjectId }
        val timerStatus = when (timerState?.status) {
            "running" -> "running"
            "paused" -> "paused"
            else -> "stopped"
        }
        val startedAtIso = if (timerState != null && timerState.startedAtMillis > 0L) {
            Instant.ofEpochMilli(timerState.startedAtMillis).toString()
        } else null

        val breakdown = (userProfile?.todaySubjectBreakdown ?: emptyMap())
            .mapNotNull { (subId, secs) ->
                val sub = subjects.firstOrNull { it.id == subId }
                if (sub != null && secs > 0) {
                    mapOf("id" to subId, "name" to sub.name, "color" to sub.color, "seconds" to secs)
                } else null
            }
            .sortedByDescending { (it["seconds"] as Int) }

        val update = mapOf(
            "lastSeen" to Instant.now().toString(),
            "timerStatus" to timerStatus,
            "timerMode" to mode,
            "subjectId" to selectedSubjectId,
            "subjectName" to subject?.name,
            "subjectColor" to subject?.color,
            "startedAt" to startedAtIso,
            "accumulatedTime" to (timerState?.accumulatedTime ?: 0.0),
            "initialDuration" to (timerState?.initialDuration ?: 1500),
            "finishedAt" to null,
            "todaySessions" to (userProfile?.todaySessions ?: 0),
            "todaySeconds" to (userProfile?.todaySeconds ?: 0),
            "weeklySessions" to (userProfile?.weeklySessions ?: 0),
            "weeklySeconds" to (userProfile?.weeklySeconds ?: 0),
            "monthlySessions" to (userProfile?.monthlySessions ?: 0),
            "monthlySeconds" to (userProfile?.monthlySeconds ?: 0),
            "allTimeSessions" to (userProfile?.allTimeSessions ?: 0),
            "allTimeSeconds" to (userProfile?.allTimeSeconds ?: 0),
            "currentSubjectTodaySeconds" to (userProfile?.currentSubjectTodaySeconds ?: 0),
            "todaySubjectBreakdown" to breakdown,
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

    suspend fun checkAndUpdateCollectiveStreak(roomId: String) {
        runCatching {
            val today = LocalDate.now()
            val todayStr = today.toString()
            val yesterdayStr = today.minusDays(1).toString()
            val startOfTodayIso = today.atStartOfDay(ZoneId.systemDefault()).toInstant().toString()

            val roomSnap = firestore.collection("rooms").document(roomId).get().await()
            val room = roomSnap.toStudyRoom() ?: return
            if (room.memberIds.isEmpty()) return

            var hasStudyToday = false
            for (chunk in room.memberIds.chunked(30)) {
                val sessSnap = firestore.collection("sessions")
                    .whereIn("userId", chunk)
                    .whereGreaterThanOrEqualTo("startTime", startOfTodayIso)
                    .limit(1)
                    .get()
                    .await()
                if (!sessSnap.isEmpty) {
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
