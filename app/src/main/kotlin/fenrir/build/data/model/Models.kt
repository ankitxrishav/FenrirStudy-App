package fenrir.build.data.model

import androidx.compose.ui.graphics.Color
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sqrt

enum class TimerFaceStyle(val id: String, val label: String) {
    FLIP("flip", "Flip"),
    DIGITAL("digital", "Digital"),
    MINIMAL("minimal", "Minimal"),
    PROGRESS("progress", "Ring");

    companion object {
        fun fromId(raw: String?): TimerFaceStyle =
            entries.firstOrNull { it.id == raw } ?: FLIP
    }
}

enum class FullscreenTone(val id: String, val label: String) {
    CREAM("cream", "Cream"),
    WARM("warm", "Sand"),
    CHARCOAL("charcoal", "Dark");

    companion object {
        fun fromId(raw: String?): FullscreenTone =
            entries.firstOrNull { it.id == raw } ?: CREAM
    }
}

enum class StartPagePreference(val id: String, val label: String) {
    ROOMS("rooms", "Rooms"),
    OVERVIEW("overview", "Overview"),
    TIMER("timer", "Timer");

    companion object {
        fun fromId(raw: String?): StartPagePreference =
            entries.firstOrNull { it.id == raw } ?: ROOMS
    }
}

enum class HabitCategory(val id: String, val label: String, val colorHex: String) {
    EXERCISE("exercise", "Exercise", "#56745D"),
    HEALTH("health", "Health", "#D9A84E"),
    LEARNING("learning", "Learning", "#395B72"),
    WORK("work", "Work", "#64537A"),
    MINDFULNESS("mindfulness", "Mindfulness", "#8B4A52"),
    CUSTOM("custom", "Custom", "#F36B32");

    companion object {
        fun fromId(raw: String?): HabitCategory =
            entries.firstOrNull { it.id == raw } ?: CUSTOM
    }
}

data class UserSettings(
    val pomodoroDuration: Int = 25,
    val shortBreakDuration: Int = 5,
    val longBreakDuration: Int = 15,
    val cyclesBeforeLongBreak: Int = 4,
    val autoStartNextPhase: Boolean = false,
    val focusSound: Boolean = true,
    val sessionEndAlert: Boolean = true,
    val breakReminder: Boolean = true,
    val studyTargetHours: Double = 2.0,
    val dashboardDensity: String = "relaxed",
    val minimalMode: Boolean = false,
    val pewCatEnabled: Boolean = true,
    val timerFace: String = "flip",
    val startPage: String = "rooms",
)

data class StudySegment(
    val startTime: String = "",
    val endTime: String = "",
)

data class DdayItem(
    val id: String = "",
    val title: String = "",
    val targetDate: String = "",
)

data class StudyTodo(
    val id: String = "",
    val subjectId: String = "",
    val text: String = "",
    val dateKey: String = "",
    val completed: Boolean = false,
    val estimatedMinutes: Int? = null,
    val createdAt: String = "",
    val completedAt: String? = null,
)

data class BreakLog(
    val id: String = "",
    val dateKey: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val durationSeconds: Int = 0,
    val tag: String = "Rest",
)

data class DayMetaRecord(
    val isDayOff: Boolean = false,
    val dayOffReason: String = "",
    val closingRating: Int = 0,
    val closingComment: String = "",
    val breaks: List<BreakLog> = emptyList(),
)

data class UserProfile(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoURL: String = "",
    val streak: Int = 0,
    val lastStreakUpdate: String? = null,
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
    val todayStatsDate: String = "",
    val weeklyStatsKey: String = "",
    val monthlyStatsKey: String = "",
    val ddays: List<DdayItem> = emptyList(),
    val mainDdayId: String? = null,
    val studyTodos: List<StudyTodo> = emptyList(),
    val dayMeta: Map<String, DayMetaRecord> = emptyMap(),
    val settings: UserSettings = UserSettings(),
)

data class Subject(
    val id: String = "",
    val userId: String = "",
    val name: String = "",
    val color: String = "#F36B32",
    val priority: String = "medium",
    val archived: Boolean = false,
)

data class StudySession(
    val id: String = "",
    val userId: String = "",
    val subjectId: String = "",
    val mode: String = "pomodoro",
    val startTime: String = "",
    val endTime: String = "",
    val duration: Int = 0,
    val pauseCount: Int = 0,
    val status: String = "stopped",
    val focusScore: Int = 100,
    val segments: List<StudySegment> = emptyList(),
    val clientSessionId: String? = null,
    val source: String = "timer",
)

data class TimerState(
    val userId: String = "",
    val status: String = "stopped", // running | paused | stopped
    val mode: String = "pomodoro",  // pomodoro | stopwatch
    val subjectId: String = "",
    val startedAtMillis: Long = 0L,
    val sessionStartTimeMillis: Long = 0L,
    val initialDuration: Int = 1500,
    val accumulatedTime: Double = 0.0,
    val activeSessionId: String? = null,
    val pauseCount: Int = 0,
    val currentSegmentStartMillis: Long = 0L,
    val clientStartedAtMs: Long = 0L,
    val completedSegments: List<StudySegment> = emptyList(),
)

data class Habit(
    val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "custom",
    val frequencyType: String = "daily",
    val weekDays: List<Int> = emptyList(),
    val reminderTime: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val order: Int = 0,
    val createdAt: String = "",
)

data class HabitLog(
    val id: String = "",
    val habitId: String = "",
    val userId: String = "",
    val date: String = "",
    val status: String = "pending",
    val timestamp: String = "",
)

data class SharedFocus(
    val status: String = "stopped",
    val mode: String = "work",
    val startedAt: String = "",
    val workDuration: Int = 25,
    val breakDuration: Int = 5,
    val cycleCount: Int = 0,
    val startedBy: String = "",
    val pausedElapsed: Double = 0.0,
)

data class StudyRoom(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val code: String = "",
    val password: String = "",
    val ownerId: String = "",
    val memberIds: List<String> = emptyList(),
    val createdAt: String = "",
    val totalMemberCount: Int = 0,
    val collectiveStreak: Int = 0,
    val lastCollectiveStreakUpdate: String = "",
    val sharedFocus: SharedFocus? = null,
    val chatTheme: String = "default",
)

data class SubjectBreakdownItem(
    val id: String = "",
    val name: String = "",
    val color: String = "#F36B32",
    val seconds: Int = 0,
)

data class RoomMember(
    val id: String = "",
    val roomId: String = "",
    val userId: String = "",
    val role: String = "member",
    val joinedAt: String = "",
    val status: String = "idle",
    val lastSeen: String = "",
    val displayName: String = "",
    val photoURL: String = "",
    val timerStatus: String? = null,
    val timerMode: String? = null,
    val subjectId: String? = null,
    val subjectName: String? = null,
    val subjectColor: String? = null,
    val startedAt: String? = null,
    val clientStartedAtMs: Long = 0L,
    val accumulatedTime: Double = 0.0,
    val initialDuration: Int = 1500,
    val finishedAt: String? = null,
    val todaySessions: Int = 0,
    val todaySeconds: Int = 0,
    val weeklySessions: Int = 0,
    val weeklySeconds: Int = 0,
    val monthlySessions: Int = 0,
    val monthlySeconds: Int = 0,
    val allTimeSessions: Int = 0,
    val allTimeSeconds: Int = 0,
    val currentSubjectTodaySeconds: Int = 0,
    val todaySubjectBreakdown: List<SubjectBreakdownItem> = emptyList(),
    val todayStatsDate: String = "",
    val weeklyStatsKey: String = "",
    val monthlyStatsKey: String = "",
    val isDayOffToday: Boolean = false,
    val mainDdayTitle: String? = null,
    val mainDdayDate: String? = null,
)

data class ReplyQuote(
    val id: String = "",
    val displayName: String = "",
    val text: String? = null,
    val imageUrl: String? = null,
)

data class RoomMessage(
    val id: String = "",
    val roomId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val photoURL: String = "",
    val text: String = "",
    val createdAt: String = "",
    val type: String = "message",
    val imageUrl: String? = null,
    val imageDeleted: Boolean = false,
    val cloudinaryPublicId: String? = null,
    val reactions: Map<String, List<String>> = emptyMap(),
    val replyTo: ReplyQuote? = null,
)

data class RoomChallenge(
    val id: String = "",
    val roomId: String = "",
    val createdBy: String = "",
    val title: String = "",
    val description: String = "",
    val targetHours: Double = 10.0,
    val startDate: String = "",
    val endDate: String = "",
    val participantIds: List<String> = emptyList(),
    val status: String = "active",
)

data class RoomChallengeProgress(
    val id: String = "",
    val challengeId: String = "",
    val roomId: String = "",
    val userId: String = "",
    val hoursLogged: Double = 0.0,
    val completedAt: String? = null,
)

data class RoomGoal(
    val id: String = "",
    val roomId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val text: String = "",
    val targetDate: String = "",
    val completed: Boolean = false,
    val createdAt: String = "",
)

data class AccountabilityPair(
    val id: String = "",
    val roomId: String = "",
    val userIds: List<String> = emptyList(),
    val checkInTime: String = "21:00",
    val createdAt: String = "",
    val active: Boolean = true,
)

data class SessionReaction(
    val id: String = "",
    val sessionId: String = "",
    val roomId: String = "",
    val fromUserId: String = "",
    val fromDisplayName: String = "",
    val emoji: String = "",
    val createdAt: String = "",
)

data class ChatPaletteTheme(
    val id: String,
    val label: String,
    val ownBubbleBg: Color,
    val ownBubbleText: Color,
    val tintBg: Color,
)

val ROOM_CHAT_THEMES = listOf(
    ChatPaletteTheme("default", "Clay", Color(0xFFF36B32), Color(0xFF171513), Color.Transparent),
    ChatPaletteTheme("midnight", "Charcoal", Color(0xFF24201B), Color(0xFFFFF9EF), Color(0x0A24201B)),
    ChatPaletteTheme("rose", "Rosewood", Color(0xFF8B4A52), Color(0xFFFFF9EF), Color(0x0D8B4A52)),
    ChatPaletteTheme("aurora", "Plum", Color(0xFF64537A), Color(0xFFFFF9EF), Color(0x0D64537A)),
    ChatPaletteTheme("sunset", "Terracotta", Color(0xFFD85C27), Color(0xFFFFF9EF), Color(0x0DD85C27)),
    ChatPaletteTheme("ocean", "Slate", Color(0xFF395B72), Color(0xFFFFF9EF), Color(0x0D395B72)),
    ChatPaletteTheme("emerald", "Sage", Color(0xFF56745D), Color(0xFFFFF9EF), Color(0x0F56745D)),
    ChatPaletteTheme("galaxy", "Indigo", Color(0xFF49475B), Color(0xFFFFF9EF), Color(0x0D49475B)),
)

val SUBJECT_COLORS = listOf(
    "#F36B32",
    "#56745D",
    "#395B72",
    "#D9A84E",
    "#B94736",
    "#64537A",
    "#8B4A52",
    "#24201B",
)

fun calculateUserLevel(allTimeSeconds: Int = 0, allTimeSessions: Int = 0): Int {
    val allTimeMins = allTimeSeconds / 60
    val xp = (allTimeMins * 10) + (allTimeSessions * 50)
    return max(1, floor(sqrt(xp.toDouble()) / 5.0).toInt())
}

fun formatDurationShort(totalSeconds: Int): String {
    val s = max(0, totalSeconds)
    val h = s / 3600
    val m = (s % 3600) / 60
    return when {
        h > 0 -> "${h}h ${m}m"
        m > 0 -> "${m}m"
        else -> "0m"
    }
}

fun formatClockHms(totalSeconds: Int): String {
    val s = max(0, totalSeconds)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) {
        "%02d:%02d:%02d".format(h, m, sec)
    } else {
        "%02d:%02d".format(m, sec)
    }
}
