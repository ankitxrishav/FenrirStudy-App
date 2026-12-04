package fenrir.build.data.firebase

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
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
import fenrir.build.data.model.SharedFocus
import fenrir.build.data.model.StudyRoom
import fenrir.build.data.model.StudySegment
import fenrir.build.data.model.StudySession
import fenrir.build.data.model.StudyTodo
import fenrir.build.data.model.Subject
import fenrir.build.data.model.SubjectBreakdownItem
import fenrir.build.data.model.TimerState
import fenrir.build.data.model.UserProfile
import fenrir.build.data.model.UserSettings
import java.time.Instant

internal fun Any?.asInt(default: Int = 0): Int = when (this) {
    is Number -> this.toInt()
    is String -> this.toIntOrNull() ?: default
    else -> default
}

internal fun Any?.asDouble(default: Double = 0.0): Double = when (this) {
    is Number -> this.toDouble()
    is String -> this.toDoubleOrNull() ?: default
    else -> default
}

internal fun Any?.asLongMillis(): Long = when (this) {
    is Timestamp -> this.toDate().time
    is Number -> this.toLong()
    is String -> runCatching { Instant.parse(this).toEpochMilli() }.getOrDefault(0L)
    is Map<*, *> -> {
        val sec = (this["seconds"] as? Number)?.toLong() ?: 0L
        val nano = (this["nanoseconds"] as? Number)?.toLong() ?: 0L
        if (sec > 0L) sec * 1000L + nano / 1_000_000L else 0L
    }
    else -> 0L
}

internal fun Any?.asIsoString(): String = when (this) {
    is String -> this
    is Timestamp -> Instant.ofEpochMilli(this.toDate().time).toString()
    else -> ""
}

@Suppress("UNCHECKED_CAST")
internal fun DocumentSnapshot.toUserProfile(): UserProfile? {
    if (!exists()) return null
    val settingsMap = get("settings") as? Map<String, Any?> ?: emptyMap()
    val breakdownRaw = get("todaySubjectBreakdown") as? Map<String, Any?> ?: emptyMap()
    val ddaysRaw = get("ddays") as? List<*> ?: emptyList<Any>()
    val ddays = ddaysRaw.mapNotNull { entry ->
        val map = entry as? Map<String, Any?> ?: return@mapNotNull null
        DdayItem(
            id = map["id"] as? String ?: "",
            title = map["title"] as? String ?: "",
            targetDate = map["targetDate"] as? String ?: "",
        )
    }.filter { it.id.isNotBlank() && it.targetDate.isNotBlank() }

    val todosRaw = get("studyTodos") as? List<*> ?: emptyList<Any>()
    val studyTodos = todosRaw.mapNotNull { entry ->
        val map = entry as? Map<String, Any?> ?: return@mapNotNull null
        StudyTodo(
            id = map["id"] as? String ?: "",
            subjectId = map["subjectId"] as? String ?: "",
            text = map["text"] as? String ?: "",
            dateKey = map["dateKey"] as? String ?: "",
            completed = map["completed"] as? Boolean ?: false,
            estimatedMinutes = (map["estimatedMinutes"] as? Number)?.toInt(),
            createdAt = map["createdAt"].asIsoString(),
            completedAt = map["completedAt"] as? String,
        )
    }.filter { it.id.isNotBlank() }

    val dayMetaRaw = get("dayMeta") as? Map<String, Any?> ?: emptyMap()
    val dayMeta = dayMetaRaw.mapNotNull { (dk, rawVal) ->
        val map = rawVal as? Map<String, Any?> ?: return@mapNotNull null
        val breaksList = (map["breaks"] as? List<*> ?: emptyList<Any>()).mapNotNull { bEntry ->
            val bMap = bEntry as? Map<String, Any?> ?: return@mapNotNull null
            BreakLog(
                id = bMap["id"] as? String ?: "",
                dateKey = bMap["dateKey"] as? String ?: dk,
                startTime = bMap["startTime"].asIsoString(),
                endTime = bMap["endTime"].asIsoString(),
                durationSeconds = bMap["durationSeconds"].asInt(0),
                tag = bMap["tag"] as? String ?: "Rest",
            )
        }
        dk to DayMetaRecord(
            isDayOff = map["isDayOff"] as? Boolean ?: false,
            dayOffReason = map["dayOffReason"] as? String ?: "",
            closingRating = map["closingRating"].asInt(0),
            closingComment = map["closingComment"] as? String ?: "",
            breaks = breaksList,
        )
    }.toMap()

    return UserProfile(
        uid = getString("uid") ?: id,
        displayName = getString("displayName") ?: "",
        email = getString("email") ?: "",
        photoURL = getString("photoURL") ?: "",
        streak = get("streak").asInt(0),
        lastStreakUpdate = getString("lastStreakUpdate"),
        todaySeconds = get("todaySeconds").asInt(0),
        todaySessions = get("todaySessions").asInt(0),
        weeklySeconds = get("weeklySeconds").asInt(0),
        weeklySessions = get("weeklySessions").asInt(0),
        monthlySeconds = get("monthlySeconds").asInt(0),
        monthlySessions = get("monthlySessions").asInt(0),
        allTimeSeconds = get("allTimeSeconds").asInt(0),
        allTimeSessions = get("allTimeSessions").asInt(0),
        currentSubjectTodaySeconds = get("currentSubjectTodaySeconds").asInt(0),
        todaySubjectBreakdown = breakdownRaw.mapValues { it.value.asInt(0) },
        todayStatsDate = getString("todayStatsDate") ?: "",
        weeklyStatsKey = getString("weeklyStatsKey") ?: "",
        monthlyStatsKey = getString("monthlyStatsKey") ?: "",
        ddays = ddays,
        mainDdayId = getString("mainDdayId"),
        studyTodos = studyTodos,
        dayMeta = dayMeta,
        settings = UserSettings(
            pomodoroDuration = settingsMap["pomodoroDuration"].asInt(25),
            shortBreakDuration = settingsMap["shortBreakDuration"].asInt(5),
            longBreakDuration = settingsMap["longBreakDuration"].asInt(15),
            cyclesBeforeLongBreak = settingsMap["cyclesBeforeLongBreak"].asInt(4),
            autoStartNextPhase = settingsMap["autoStartNextPhase"] as? Boolean ?: false,
            focusSound = settingsMap["focusSound"] as? Boolean ?: true,
            sessionEndAlert = settingsMap["sessionEndAlert"] as? Boolean ?: true,
            breakReminder = settingsMap["breakReminder"] as? Boolean ?: true,
            studyTargetHours = settingsMap["studyTargetHours"].asDouble(2.0),
            dashboardDensity = settingsMap["dashboardDensity"] as? String ?: "relaxed",
            minimalMode = settingsMap["minimalMode"] as? Boolean ?: false,
            pewCatEnabled = settingsMap["pewCatEnabled"] as? Boolean ?: true,
            timerFace = settingsMap["timerFace"] as? String ?: "flip",
            startPage = settingsMap["startPage"] as? String ?: "rooms",
        ),
    )
}

internal fun UserSettings.toFirestoreMap(): Map<String, Any?> = mapOf(
    "pomodoroDuration" to pomodoroDuration,
    "shortBreakDuration" to shortBreakDuration,
    "longBreakDuration" to longBreakDuration,
    "cyclesBeforeLongBreak" to cyclesBeforeLongBreak,
    "autoStartNextPhase" to autoStartNextPhase,
    "focusSound" to focusSound,
    "sessionEndAlert" to sessionEndAlert,
    "breakReminder" to breakReminder,
    "studyTargetHours" to studyTargetHours,
    "dashboardDensity" to dashboardDensity,
    "minimalMode" to minimalMode,
    "pewCatEnabled" to pewCatEnabled,
    "timerFace" to timerFace,
    "startPage" to startPage,
)

internal fun DocumentSnapshot.toSubject(): Subject? {
    if (!exists()) return null
    return Subject(
        id = id,
        userId = getString("userId") ?: "",
        name = getString("name") ?: "",
        color = getString("color") ?: "#F36B32",
        priority = getString("priority") ?: "medium",
        archived = getBoolean("archived") ?: false,
    )
}

@Suppress("UNCHECKED_CAST")
private fun Any?.asSegmentList(): List<StudySegment> {
    val raw = this as? List<*> ?: return emptyList()
    return raw.mapNotNull { entry ->
        val map = entry as? Map<String, Any?> ?: return@mapNotNull null
        val start = map["startTime"].asIsoString()
        val end = map["endTime"].asIsoString()
        if (start.isNotBlank() && end.isNotBlank()) StudySegment(start, end) else null
    }
}

internal fun DocumentSnapshot.toStudySession(): StudySession? {
    if (!exists()) return null
    return StudySession(
        id = id,
        userId = getString("userId") ?: "",
        subjectId = getString("subjectId") ?: "",
        mode = getString("mode") ?: "pomodoro",
        startTime = get("startTime").asIsoString(),
        endTime = get("endTime").asIsoString(),
        duration = get("duration").asInt(0),
        pauseCount = get("pauseCount").asInt(0),
        status = getString("status") ?: "stopped",
        focusScore = get("focusScore").asInt(100),
        segments = get("segments").asSegmentList(),
        clientSessionId = getString("clientSessionId"),
        source = getString("source") ?: "timer",
    )
}

internal fun DocumentSnapshot.toTimerState(): TimerState? {
    if (!exists()) return null
    return TimerState(
        userId = getString("userId") ?: id,
        status = getString("status") ?: "stopped",
        mode = getString("mode") ?: "pomodoro",
        subjectId = getString("subjectId") ?: "",
        startedAtMillis = get("startedAt").asLongMillis(),
        sessionStartTimeMillis = get("sessionStartTime").asLongMillis(),
        initialDuration = get("initialDuration").asInt(1500),
        accumulatedTime = get("accumulatedTime").asDouble(0.0),
        activeSessionId = getString("activeSessionId"),
        pauseCount = get("pauseCount").asInt(0),
        currentSegmentStartMillis = get("currentSegmentStart").asLongMillis(),
        clientStartedAtMs = get("clientStartedAtMs").asLongMillis(),
        completedSegments = get("completedSegments").asSegmentList(),
        localUpdatedMs = get("localUpdatedMs").asLongMillis(),
    )
}

@Suppress("UNCHECKED_CAST")
internal fun DocumentSnapshot.toHabit(): Habit? {
    if (!exists()) return null
    val weekRaw = get("weekDays") as? List<*> ?: emptyList<Any>()
    return Habit(
        id = id,
        userId = getString("userId") ?: "",
        name = getString("name") ?: "",
        category = getString("category") ?: "custom",
        frequencyType = getString("frequencyType") ?: "daily",
        weekDays = weekRaw.mapNotNull { (it as? Number)?.toInt() },
        reminderTime = getString("reminderTime"),
        startTime = getString("startTime"),
        endTime = getString("endTime"),
        order = get("order").asInt(0),
        createdAt = get("createdAt").asIsoString(),
    )
}

internal fun DocumentSnapshot.toHabitLog(): HabitLog? {
    if (!exists()) return null
    return HabitLog(
        id = id,
        habitId = getString("habitId") ?: "",
        userId = getString("userId") ?: "",
        date = getString("date") ?: "",
        status = getString("status") ?: "pending",
        timestamp = get("timestamp").asIsoString(),
    )
}

@Suppress("UNCHECKED_CAST")
internal fun DocumentSnapshot.toStudyRoom(): StudyRoom? {
    if (!exists()) return null
    val memberIdsRaw = get("memberIds") as? List<*> ?: emptyList<Any>()
    val sfMap = get("sharedFocus") as? Map<String, Any?>
    val sharedFocus = sfMap?.let {
        SharedFocus(
            status = it["status"] as? String ?: "stopped",
            mode = it["mode"] as? String ?: "work",
            startedAt = it["startedAt"].asIsoString(),
            workDuration = it["workDuration"].asInt(25),
            breakDuration = it["breakDuration"].asInt(5),
            cycleCount = it["cycleCount"].asInt(0),
            startedBy = it["startedBy"] as? String ?: "",
            pausedElapsed = it["pausedElapsed"].asDouble(0.0),
        )
    }
    return StudyRoom(
        id = id,
        name = getString("name") ?: "",
        description = getString("description") ?: "",
        code = getString("code") ?: "",
        password = getString("password") ?: "",
        ownerId = getString("ownerId") ?: "",
        memberIds = memberIdsRaw.mapNotNull { it as? String },
        createdAt = get("createdAt").asIsoString(),
        totalMemberCount = get("totalMemberCount").asInt(memberIdsRaw.size),
        collectiveStreak = get("collectiveStreak").asInt(0),
        lastCollectiveStreakUpdate = getString("lastCollectiveStreakUpdate") ?: "",
        sharedFocus = sharedFocus,
        chatTheme = getString("chatTheme") ?: "default",
    )
}

@Suppress("UNCHECKED_CAST")
internal fun DocumentSnapshot.toRoomMember(): RoomMember? {
    if (!exists()) return null
    val breakdownRaw = get("todaySubjectBreakdown") as? List<*> ?: emptyList<Any>()
    val breakdown = breakdownRaw.mapNotNull { item ->
        val map = item as? Map<String, Any?> ?: return@mapNotNull null
        SubjectBreakdownItem(
            id = map["id"] as? String ?: "",
            name = map["name"] as? String ?: "",
            color = map["color"] as? String ?: "#F36B32",
            seconds = map["seconds"].asInt(0),
        )
    }
    return RoomMember(
        id = id,
        roomId = getString("roomId") ?: "",
        userId = getString("userId") ?: id,
        role = getString("role") ?: "member",
        joinedAt = get("joinedAt").asIsoString(),
        status = getString("status") ?: "idle",
        lastSeen = get("lastSeen").asIsoString(),
        displayName = getString("displayName") ?: "",
        photoURL = getString("photoURL") ?: "",
        timerStatus = getString("timerStatus"),
        timerMode = getString("timerMode"),
        subjectId = getString("subjectId"),
        subjectName = getString("subjectName"),
        subjectColor = getString("subjectColor"),
        startedAt = get("startedAt") as? String,
        clientStartedAtMs = get("clientStartedAtMs").asLongMillis(),
        accumulatedTime = get("accumulatedTime").asDouble(0.0),
        initialDuration = get("initialDuration").asInt(1500),
        finishedAt = getString("finishedAt"),
        todaySessions = get("todaySessions").asInt(0),
        todaySeconds = get("todaySeconds").asInt(0),
        weeklySessions = get("weeklySessions").asInt(0),
        weeklySeconds = get("weeklySeconds").asInt(0),
        monthlySessions = get("monthlySessions").asInt(0),
        monthlySeconds = get("monthlySeconds").asInt(0),
        allTimeSessions = get("allTimeSessions").asInt(0),
        allTimeSeconds = get("allTimeSeconds").asInt(0),
        currentSubjectTodaySeconds = get("currentSubjectTodaySeconds").asInt(0),
        todaySubjectBreakdown = breakdown,
        todayStatsDate = getString("todayStatsDate") ?: "",
        weeklyStatsKey = getString("weeklyStatsKey") ?: "",
        monthlyStatsKey = getString("monthlyStatsKey") ?: "",
        isDayOffToday = getBoolean("isDayOffToday") ?: false,
        mainDdayTitle = getString("mainDdayTitle"),
        mainDdayDate = getString("mainDdayDate"),
    )
}

@Suppress("UNCHECKED_CAST")
internal fun DocumentSnapshot.toRoomMessage(): RoomMessage? {
    if (!exists()) return null
    val reactionsRaw = get("reactions") as? Map<String, Any?> ?: emptyMap()
    val reactions = reactionsRaw.mapValues { entry ->
        (entry.value as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
    }
    val replyRaw = get("replyTo") as? Map<String, Any?>
    val replyTo = replyRaw?.let {
        ReplyQuote(
            id = it["id"] as? String ?: "",
            displayName = it["displayName"] as? String ?: "",
            text = it["text"] as? String,
            imageUrl = it["imageUrl"] as? String,
        )
    }
    val mentionsRaw = get("mentions") as? List<*> ?: emptyList<Any>()
    return RoomMessage(
        id = id,
        roomId = getString("roomId") ?: "",
        userId = getString("userId") ?: "",
        displayName = getString("displayName") ?: "",
        photoURL = getString("photoURL") ?: "",
        text = getString("text") ?: "",
        createdAt = get("createdAt").asIsoString(),
        type = getString("type") ?: "message",
        imageUrl = getString("imageUrl"),
        imageDeleted = getBoolean("imageDeleted") ?: false,
        cloudinaryPublicId = getString("cloudinaryPublicId"),
        reactions = reactions,
        replyTo = replyTo,
        mentions = mentionsRaw.mapNotNull { it as? String },
        forcePing = getBoolean("forcePing") ?: false,
    )
}

@Suppress("UNCHECKED_CAST")
internal fun DocumentSnapshot.toRoomChallenge(): RoomChallenge? {
    if (!exists()) return null
    val pRaw = get("participantIds") as? List<*> ?: emptyList<Any>()
    return RoomChallenge(
        id = id,
        roomId = getString("roomId") ?: "",
        createdBy = getString("createdBy") ?: "",
        title = getString("title") ?: "",
        description = getString("description") ?: "",
        targetHours = get("targetHours").asDouble(10.0),
        startDate = get("startDate").asIsoString(),
        endDate = get("endDate").asIsoString(),
        participantIds = pRaw.mapNotNull { it as? String },
        status = getString("status") ?: "active",
    )
}

internal fun DocumentSnapshot.toChallengeProgress(): RoomChallengeProgress? {
    if (!exists()) return null
    return RoomChallengeProgress(
        id = id,
        challengeId = getString("challengeId") ?: "",
        roomId = getString("roomId") ?: "",
        userId = getString("userId") ?: "",
        hoursLogged = get("hoursLogged").asDouble(0.0),
        completedAt = getString("completedAt"),
    )
}

internal fun DocumentSnapshot.toRoomGoal(): RoomGoal? {
    if (!exists()) return null
    return RoomGoal(
        id = id,
        roomId = getString("roomId") ?: "",
        userId = getString("userId") ?: "",
        displayName = getString("displayName") ?: "",
        text = getString("text") ?: "",
        targetDate = getString("targetDate") ?: "",
        completed = getBoolean("completed") ?: false,
        createdAt = get("createdAt").asIsoString(),
    )
}

internal fun DocumentSnapshot.toAccountabilityPair(): AccountabilityPair? {
    if (!exists()) return null
    val idsRaw = get("userIds") as? List<*> ?: emptyList<Any>()
    return AccountabilityPair(
        id = id,
        roomId = getString("roomId") ?: "",
        userIds = idsRaw.mapNotNull { it as? String },
        checkInTime = getString("checkInTime") ?: "21:00",
        createdAt = get("createdAt").asIsoString(),
        active = getBoolean("active") ?: true,
    )
}

internal fun DocumentSnapshot.toSessionReaction(): SessionReaction? {
    if (!exists()) return null
    return SessionReaction(
        id = id,
        sessionId = getString("sessionId") ?: "",
        roomId = getString("roomId") ?: "",
        fromUserId = getString("fromUserId") ?: "",
        fromDisplayName = getString("fromDisplayName") ?: "",
        emoji = getString("emoji") ?: "",
        createdAt = get("createdAt").asIsoString(),
    )
}
