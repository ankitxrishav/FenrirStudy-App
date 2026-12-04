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
    val monotonicStartMs: Long = 0L,
    val localUpdatedMs: Long = 0L,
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
    val mentions: List<String> = emptyList(),
    val forcePing: Boolean = false,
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
    val darkOwnBubbleBg: Color = ownBubbleBg,
    val darkOwnBubbleText: Color = ownBubbleText,
    val darkTintBg: Color = tintBg,
) {
    fun resolvedOwnBg(isDark: Boolean): Color = if (isDark) darkOwnBubbleBg else ownBubbleBg
    fun resolvedOwnText(isDark: Boolean): Color = if (isDark) darkOwnBubbleText else ownBubbleText
    fun resolvedTintBg(isDark: Boolean): Color = if (isDark) darkTintBg else tintBg
}

val ROOM_CHAT_THEMES = listOf(
    ChatPaletteTheme(
        id = "default",
        label = "Clay",
        ownBubbleBg = Color(0xFFF36B32),
        ownBubbleText = Color(0xFF171513),
        tintBg = Color.Transparent,
        darkOwnBubbleBg = Color(0xFFF36B32),
        darkOwnBubbleText = Color(0xFF171513),
        darkTintBg = Color.Transparent,
    ),
    ChatPaletteTheme(
        id = "midnight",
        label = "Charcoal",
        ownBubbleBg = Color(0xFF24201B),
        ownBubbleText = Color(0xFFFFF9EF),
        tintBg = Color(0x1824201B),
        darkOwnBubbleBg = Color(0xFFE7DEC8),
        darkOwnBubbleText = Color(0xFF171513),
        darkTintBg = Color(0x283A332B),
    ),
    ChatPaletteTheme(
        id = "rose",
        label = "Rosewood",
        ownBubbleBg = Color(0xFF8B4A52),
        ownBubbleText = Color(0xFFFFF9EF),
        tintBg = Color(0x1F8B4A52),
        darkOwnBubbleBg = Color(0xFFC86D78),
        darkOwnBubbleText = Color(0xFF171513),
        darkTintBg = Color(0x298B4A52),
    ),
    ChatPaletteTheme(
        id = "aurora",
        label = "Plum",
        ownBubbleBg = Color(0xFF64537A),
        ownBubbleText = Color(0xFFFFF9EF),
        tintBg = Color(0x1F64537A),
        darkOwnBubbleBg = Color(0xFFA78BFA),
        darkOwnBubbleText = Color(0xFF171513),
        darkTintBg = Color(0x2964537A),
    ),
    ChatPaletteTheme(
        id = "sunset",
        label = "Terracotta",
        ownBubbleBg = Color(0xFFD85C27),
        ownBubbleText = Color(0xFFFFF9EF),
        tintBg = Color(0x1FD85C27),
        darkOwnBubbleBg = Color(0xFFFB923C),
        darkOwnBubbleText = Color(0xFF171513),
        darkTintBg = Color(0x29D85C27),
    ),
    ChatPaletteTheme(
        id = "ocean",
        label = "Slate",
        ownBubbleBg = Color(0xFF395B72),
        ownBubbleText = Color(0xFFFFF9EF),
        tintBg = Color(0x1F395B72),
        darkOwnBubbleBg = Color(0xFF60A5FA),
        darkOwnBubbleText = Color(0xFF171513),
        darkTintBg = Color(0x29395B72),
    ),
    ChatPaletteTheme(
        id = "emerald",
        label = "Sage",
        ownBubbleBg = Color(0xFF56745D),
        ownBubbleText = Color(0xFFFFF9EF),
        tintBg = Color(0x2256745D),
        darkOwnBubbleBg = Color(0xFF4ADE80),
        darkOwnBubbleText = Color(0xFF12100E),
        darkTintBg = Color(0x264ADE80),
    ),
    ChatPaletteTheme(
        id = "galaxy",
        label = "Indigo",
        ownBubbleBg = Color(0xFF49475B),
        ownBubbleText = Color(0xFFFFF9EF),
        tintBg = Color(0x1F49475B),
        darkOwnBubbleBg = Color(0xFF818CF8),
        darkOwnBubbleText = Color(0xFF171513),
        darkTintBg = Color(0x2949475B),
    ),
)

object StudyQuotes {
    private val QUOTES = listOf(
        "Small focused blocks compound into quiet mastery.",
        "One honest hour beats ten distracted plans.",
        "Stay in the chair until the timer earns your break.",
        "Discipline is remembering what you want most right now.",
        "Clarity comes from finishing, not just planning.",
        "Protect your attention like it is your rarest resource.",
        "Begin before you feel ready; momentum follows action.",
        "Depth over speed. Every unbroken minute counts.",
        "Win the next 25 minutes and the day takes care of itself.",
        "Slow, steady sessions build unshakable confidence.",
        "Leave your phone aside and let your future self thank you.",
        "Consistency on ordinary days creates extraordinary results.",
        "Focus is saying no to a hundred good distractions.",
        "Show up today, especially when motivation feels quiet.",
        "Your future is shaped in the quiet hours nobody sees.",
    )

    val sessionQuote: String = QUOTES.random()

    fun timeOfDayGreeting(hour: Int, firstName: String?): String {
        val base = when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..20 -> "Good evening"
            else -> "Good night"
        }
        return if (!firstName.isNullOrBlank()) "$base, $firstName" else base
    }
}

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
