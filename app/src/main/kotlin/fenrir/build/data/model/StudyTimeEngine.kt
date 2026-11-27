package fenrir.build.data.model

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class TimeIntervalMs(
    val startMs: Long,
    val endMs: Long,
)

data class DaySlice(
    val dateKey: String,
    val date: LocalDate,
    val startMs: Long,
    val endMs: Long,
    val durationMs: Long,
)

data class HourSlice(
    val hour: Int,
    val durationMs: Long,
)

data class CalendarSessionSlice(
    val session: StudySession,
    val dateKey: String,
    val sliceStartMs: Long,
    val sliceEndMs: Long,
    val sliceSeconds: Int,
    val isCrossMidnight: Boolean,
    val continuesFromPrevDay: Boolean,
    val continuesIntoNextDay: Boolean,
)

data class DayCalendarRecord(
    val dateKey: String,
    val date: LocalDate,
    val totalSeconds: Int,
    val sessionCount: Int,
    val firstStartMs: Long,
    val lastEndMs: Long,
    val breakSeconds: Int,
    val slices: List<CalendarSessionSlice>,
)

data class PeriodKeys(
    val todayDateKey: String,
    val yesterdayDateKey: String,
    val weekKey: String,
    val monthKey: String,
)

data class PeriodicStatsSummary(
    val periodKeys: PeriodKeys,
    val todaySeconds: Int,
    val todaySessions: Int,
    val yesterdaySeconds: Int,
    val yesterdaySessions: Int,
    val weeklySeconds: Int,
    val weeklySessions: Int,
    val monthlySeconds: Int,
    val monthlySessions: Int,
    val allTimeSeconds: Int,
    val allTimeSessions: Int,
    val currentSubjectTodaySeconds: Int,
    val todaySubjectBreakdown: Map<String, Int>,
)

data class SubjectSummaryItem(
    val subject: Subject,
    val totalSeconds: Int,
    val todaySeconds: Int,
    val sessionCount: Int,
    val consistencyPct: Double,
)

data class FocusHistogramBucket(
    val label: String,
    val minMinutes: Int,
    val maxMinutes: Int?,
    val count: Int,
    val totalSeconds: Int,
    val sharePct: Int,
)

data class StackedSubjectSegment(
    val subjectId: String,
    val name: String,
    val color: String,
    val seconds: Int,
)

data class StackedSubjectPoint(
    val key: String,
    val label: String,
    val totalSeconds: Int,
    val segments: List<StackedSubjectSegment>,
)

data class WeekdayProfileItem(
    val dayIndex: Int,
    val day: String,
    val avgSeconds: Int,
    val totalSeconds: Int,
    val activeDays: Int,
    val avgStartMinute: Int?,
    val avgFinishMinute: Int?,
)

data class ThresholdShareItem(
    val hours: Int,
    val label: String,
    val dayCount: Int,
    val shareOf120Pct: Int,
    val shareOfStudiedPct: Int,
)

data class BigDayTraitItem(
    val key: String,
    val label: String,
    val bigDayPct: Int,
    val otherDayPct: Int,
    val bigDayCount: Int,
)

data class BreakTagSummary(
    val tag: String,
    val seconds: Int,
    val count: Int,
)

data class StartFinishPoint(
    val dateKey: String,
    val startMinute: Int,
    val endMinute: Int,
    val focusSeconds: Int,
)

data class WeekBarComparison(
    val label: String,
    val thisWeekSec: Int,
    val lastWeekSec: Int,
)

data class DayHeatCell(
    val date: LocalDate,
    val seconds: Int,
    val level: Int,
    val isDayOff: Boolean,
)

data class StudyStatistics(
    val periodKeys: PeriodKeys,
    val timeToday: Int,
    val timeYesterday: Int,
    val dailyComparisonPct: Double,
    val timeThisWeek: Int,
    val timePrevWeek: Int,
    val timeThisMonth: Int,
    val timePrevMonth: Int,
    val timeAllTime: Int,
    val totalSessions: Int,
    val avgSessionDuration: Int,
    val longestSession: Int,
    val maxContinuousSeconds: Int,
    val avgContinuousSeconds: Int,
    val momentumPct: Double,
    val avgWeekDay: Int,
    val avgMonthDay: Int,
    val avgExclDayOffSeconds: Int,
    val avgInclDayOffSeconds: Int,
    val avgPerStudiedDaySeconds: Int,
    val studiedDays30d: Int,
    val dayOffCount30d: Int,
    val attendanceRate30d: Int,
    val goalTargetSeconds: Int,
    val goalProgressPct: Double,
    val currentStreak: Int,
    val bestStreak: Int,
    val bestDay: Pair<String, Int>?,
    val bestWeek: Pair<String, Int>?,
    val peakHour: Int,
    val hourBuckets: IntArray,
    val hourActiveDayPct: IntArray,
    val habitHourBand: BooleanArray,
    val dayBars: List<Pair<LocalDate, Int>>,
    val heatmap30Days: List<Pair<LocalDate, Int>>,
    val quarterly120Days: List<DayHeatCell>,
    val subjectTotals: List<SubjectSummaryItem>,
    val neglectedSubjectNames: List<String>,
    val stackedDaily14: List<StackedSubjectPoint>,
    val stackedMonthly6: List<StackedSubjectPoint>,
    val focusHistogram: List<FocusHistogramBucket>,
    val todayFirstStartMs: Long?,
    val todayLastEndMs: Long?,
    val avgStartMinuteOfDay: Int?,
    val avgFinishMinuteOfDay: Int?,
    val startFinishSeries30d: List<StartFinishPoint>,
    val weekdayProfile: List<WeekdayProfileItem>,
    val todayBreakSeconds: Int,
    val totalBreakSeconds30d: Int,
    val avgBreakPerStudiedDaySeconds: Int,
    val focusEfficiencyPct: Int,
    val breaksByTag: List<BreakTagSummary>,
    val cumulativeTodayByHour: IntArray,
    val cumulativeYesterdayByHour: IntArray,
    val weekBarsMonSun: List<WeekBarComparison>,
    val monthDeltaPct: Double,
    val thresholdRates120d: List<ThresholdShareItem>,
    val bigDayTraits: List<BigDayTraitItem>,
    val todayTodoCompleted: Int,
    val todayTodoTotal: Int,
    val todayTodoAchievementPct: Int,
    val calendarByDate: Map<LocalDate, DayCalendarRecord>,
    val insights: List<String>,
)

object StudyTimeEngine {
    private val MON_SUN_LABELS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    private val SHORT_MONTH_LABELS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    fun parseIsoMillis(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        return runCatching { Instant.parse(raw).toEpochMilli() }.getOrDefault(0L)
    }

    fun formatLocalDateKey(ms: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(ms).atZone(zone).toLocalDate().toString()

    fun formatMinuteOfDay(minuteOfDay: Int?): String {
        if (minuteOfDay == null) return "—"
        val clamped = minuteOfDay.coerceIn(0, 1440)
        if (clamped == 1440) return "24:00"
        return "%02d:%02d".format(clamped / 60, clamped % 60)
    }

    fun formatDdayBadge(
        targetDateKey: String,
        todayDateKey: String = LocalDate.now().toString(),
    ): Pair<Int, String> {
        val target = runCatching { LocalDate.parse(targetDateKey) }.getOrNull() ?: return 0 to "D-DAY"
        val today = runCatching { LocalDate.parse(todayDateKey) }.getOrNull() ?: return 0 to "D-DAY"
        val diff = ChronoUnit.DAYS.between(today, target).toInt()
        val label = when {
            diff == 0 -> "D-DAY"
            diff > 0 -> "D-$diff"
            else -> "D+${abs(diff)}"
        }
        return diff to label
    }

    fun pickMainDday(ddays: List<DdayItem>, mainDdayId: String?): DdayItem? {
        if (ddays.isEmpty()) return null
        if (!mainDdayId.isNullOrBlank()) {
            ddays.firstOrNull { it.id == mainDdayId }?.let { return it }
        }
        val todayKey = LocalDate.now().toString()
        return ddays.filter { it.targetDate >= todayKey }.minByOrNull { it.targetDate } ?: ddays.first()
    }

    fun getPeriodKeys(nowMs: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): PeriodKeys {
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        val yesterday = today.minusDays(1)
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val monthKey = "%04d-%02d".format(today.year, today.monthValue)
        return PeriodKeys(
            todayDateKey = today.toString(),
            yesterdayDateKey = yesterday.toString(),
            weekKey = weekStart.toString(),
            monthKey = monthKey,
        )
    }

    fun resolveSessionIntervals(session: StudySession): List<TimeIntervalMs> {
        val targetMs = max(0L, session.duration.toLong() * 1000L)
        if (targetMs <= 0L) return emptyList()

        if (session.segments.isNotEmpty()) {
            val raw = session.segments.mapNotNull { seg ->
                val s = parseIsoMillis(seg.startTime)
                val e = parseIsoMillis(seg.endTime)
                if (s > 0L && e > s) TimeIntervalMs(s, e) else null
            }.sortedBy { it.startMs }
            if (raw.isNotEmpty()) {
                return trimIntervalsToBudget(raw, targetMs)
            }
        }

        val startMs = parseIsoMillis(session.startTime)
        if (startMs <= 0L) return emptyList()
        return listOf(TimeIntervalMs(startMs, startMs + targetMs))
    }

    private fun trimIntervalsToBudget(sorted: List<TimeIntervalMs>, budgetMs: Long): List<TimeIntervalMs> {
        val out = mutableListOf<TimeIntervalMs>()
        var remaining = budgetMs
        for (iv in sorted) {
            if (remaining <= 0L) break
            val len = iv.endMs - iv.startMs
            if (len <= remaining) {
                out += iv
                remaining -= len
            } else {
                out += TimeIntervalMs(iv.startMs, iv.startMs + remaining)
                remaining = 0L
            }
        }
        return out
    }

    fun splitIntervalByLocalDays(
        startMs: Long,
        endMs: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<DaySlice> {
        if (endMs <= startMs) return emptyList()
        val out = mutableListOf<DaySlice>()
        var cursor = startMs
        while (cursor < endMs) {
            val date = Instant.ofEpochMilli(cursor).atZone(zone).toLocalDate()
            val nextMidnight = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val segEnd = min(endMs, nextMidnight)
            if (segEnd > cursor) {
                out += DaySlice(
                    dateKey = date.toString(),
                    date = date,
                    startMs = cursor,
                    endMs = segEnd,
                    durationMs = segEnd - cursor,
                )
            }
            if (segEnd <= cursor) break
            cursor = segEnd
        }
        return out
    }

    fun splitIntervalByLocalHours(
        startMs: Long,
        endMs: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<HourSlice> {
        if (endMs <= startMs) return emptyList()
        val out = mutableListOf<HourSlice>()
        var cursor = startMs
        while (cursor < endMs) {
            val zdt = Instant.ofEpochMilli(cursor).atZone(zone)
            val nextHour = zdt.truncatedTo(ChronoUnit.HOURS).plusHours(1).toInstant().toEpochMilli()
            val segEnd = min(endMs, nextHour)
            if (segEnd > cursor) {
                out += HourSlice(hour = zdt.hour, durationMs = segEnd - cursor)
            }
            if (segEnd <= cursor) break
            cursor = segEnd
        }
        return out
    }

    private data class TaggedInterval(
        val session: StudySession,
        val startMs: Long,
        val endMs: Long,
        val firstDate: LocalDate,
        val lastDate: LocalDate,
    )

    private fun deduplicateSessions(
        sessions: List<StudySession>,
        zone: ZoneId,
    ): List<TaggedInterval> {
        val candidates = mutableListOf<TaggedInterval>()
        for (sess in sessions) {
            val ivs = resolveSessionIntervals(sess)
            if (ivs.isEmpty()) continue
            val firstDate = Instant.ofEpochMilli(ivs.first().startMs).atZone(zone).toLocalDate()
            val lastDate = Instant.ofEpochMilli(ivs.last().endMs - 1L).atZone(zone).toLocalDate()
            for (iv in ivs) {
                candidates += TaggedInterval(sess, iv.startMs, iv.endMs, firstDate, lastDate)
            }
        }
        candidates.sortWith(compareBy<TaggedInterval> { it.startMs }.thenByDescending { it.endMs })

        val out = mutableListOf<TaggedInterval>()
        var coveredUntil = 0L
        for (item in candidates) {
            val effectiveStart = max(item.startMs, coveredUntil)
            if (item.endMs > effectiveStart) {
                out += item.copy(startMs = effectiveStart)
                coveredUntil = item.endMs
            }
        }
        return out
    }

    fun computePeriodicStats(
        sessions: List<StudySession>,
        selectedSubjectId: String? = null,
        nowMs: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): PeriodicStatsSummary {
        val keys = getPeriodKeys(nowMs, zone)
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        val todayStart = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val tomorrowStart = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val yesterdayStart = today.minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .atStartOfDay(zone).toInstant().toEpochMilli()
        val nextWeekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .plusDays(7).atStartOfDay(zone).toInstant().toEpochMilli()
        val monthStart = today.withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val nextMonthStart = today.withDayOfMonth(1).plusMonths(1).atStartOfDay(zone).toInstant().toEpochMilli()

        val deduped = deduplicateSessions(sessions, zone)

        var todayMs = 0L
        var yestMs = 0L
        var weekMs = 0L
        var monthMs = 0L
        var allMs = 0L
        val todayIds = mutableSetOf<String>()
        val yestIds = mutableSetOf<String>()
        val weekIds = mutableSetOf<String>()
        val monthIds = mutableSetOf<String>()
        val allIds = mutableSetOf<String>()
        val subjectTodayMs = mutableMapOf<String, Long>()

        for (item in deduped) {
            val sMs = item.startMs
            val eMs = item.endMs
            val sessKey = item.session.id.ifBlank { "${item.session.startTime}_${item.session.subjectId}" }
            allMs += (eMs - sMs)
            allIds.add(sessKey)

            val tOverlap = max(0L, min(eMs, tomorrowStart) - max(sMs, todayStart))
            if (tOverlap > 0L) {
                todayMs += tOverlap
                todayIds.add(sessKey)
                if (item.session.subjectId.isNotBlank()) {
                    subjectTodayMs[item.session.subjectId] = (subjectTodayMs[item.session.subjectId] ?: 0L) + tOverlap
                }
            }

            val yOverlap = max(0L, min(eMs, todayStart) - max(sMs, yesterdayStart))
            if (yOverlap > 0L) {
                yestMs += yOverlap
                yestIds.add(sessKey)
            }

            val wOverlap = max(0L, min(eMs, nextWeekStart) - max(sMs, weekStart))
            if (wOverlap > 0L) {
                weekMs += wOverlap
                weekIds.add(sessKey)
            }

            val mOverlap = max(0L, min(eMs, nextMonthStart) - max(sMs, monthStart))
            if (mOverlap > 0L) {
                monthMs += mOverlap
                monthIds.add(sessKey)
            }
        }

        val breakdown = subjectTodayMs.mapValues { (it.value / 1000.0).roundToInt() }.filterValues { it > 0 }
        return PeriodicStatsSummary(
            periodKeys = keys,
            todaySeconds = (todayMs / 1000.0).roundToInt(),
            todaySessions = todayIds.size,
            yesterdaySeconds = (yestMs / 1000.0).roundToInt(),
            yesterdaySessions = yestIds.size,
            weeklySeconds = (weekMs / 1000.0).roundToInt(),
            weeklySessions = weekIds.size,
            monthlySeconds = (monthMs / 1000.0).roundToInt(),
            monthlySessions = monthIds.size,
            allTimeSeconds = (allMs / 1000.0).roundToInt(),
            allTimeSessions = max(allIds.size, sessions.count { it.duration > 0 }),
            currentSubjectTodaySeconds = if (!selectedSubjectId.isNullOrBlank()) breakdown[selectedSubjectId] ?: 0 else 0,
            todaySubjectBreakdown = breakdown,
        )
    }

    fun computeRunningTimerTodaySeconds(
        state: TimerState,
        nowMs: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): Int {
        if (state.status != "running" && state.status != "paused") return 0
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        val todayStart = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val tomorrowStart = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        var totalMs = 0L

        if (state.completedSegments.isNotEmpty()) {
            for (seg in state.completedSegments) {
                val s = parseIsoMillis(seg.startTime)
                val e = parseIsoMillis(seg.endTime)
                if (s > 0L && e > s) {
                    totalMs += max(0L, min(e, tomorrowStart) - max(s, todayStart))
                }
            }
            if (state.status == "running") {
                val activeStart = when {
                    state.currentSegmentStartMillis > 0L -> state.currentSegmentStartMillis
                    state.startedAtMillis > 0L -> state.startedAtMillis
                    else -> state.clientStartedAtMs
                }
                if (activeStart > 0L && nowMs > activeStart) {
                    totalMs += max(0L, min(nowMs, tomorrowStart) - max(activeStart, todayStart))
                }
            }
            return (totalMs / 1000.0).roundToInt()
        }

        if (state.sessionStartTimeMillis >= todayStart && state.accumulatedTime > 0.0) {
            totalMs += (state.accumulatedTime * 1000.0).toLong()
        }
        val startedMs = if (state.startedAtMillis > 0L) state.startedAtMillis else state.clientStartedAtMs
        if (state.status == "running" && startedMs > 0L && nowMs > startedMs) {
            totalMs += max(0L, min(nowMs, tomorrowStart) - max(startedMs, todayStart))
        }
        return (totalMs / 1000.0).roundToInt()
    }

    fun sliceSessionsByDate(
        sessions: List<StudySession>,
        lookbackDays: Int,
        nowMs: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<Pair<LocalDate, Int>> {
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        val startDate = today.minusDays((lookbackDays - 1).toLong())
        val map = linkedMapOf<LocalDate, Long>()
        for (i in 0 until lookbackDays) {
            map[startDate.plusDays(i.toLong())] = 0L
        }
        val deduped = deduplicateSessions(sessions, zone)
        for (item in deduped) {
            for (sl in splitIntervalByLocalDays(item.startMs, item.endMs, zone)) {
                if (map.containsKey(sl.date)) {
                    map[sl.date] = (map[sl.date] ?: 0L) + sl.durationMs
                }
            }
        }
        return map.entries.map { it.key to (it.value / 1000.0).roundToInt() }
    }

    private fun minuteOfDay(ms: Long, date: LocalDate, zone: ZoneId): Int {
        val dayStartMs = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val mins = ((ms - dayStartMs) / 60_000.0).roundToInt()
        return mins.coerceIn(0, 1440)
    }

    fun computeStudyStatistics(
        sessions: List<StudySession>,
        subjects: List<Subject>,
        dailyTargetHours: Double = 2.0,
        nowMs: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
        dayMeta: Map<String, DayMetaRecord> = emptyMap(),
        todos: List<StudyTodo> = emptyList(),
    ): StudyStatistics {
        val periodic = computePeriodicStats(sessions, null, nowMs, zone)
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        val todayKey = today.toString()
        val yestKey = today.minusDays(1).toString()
        val tomorrowStart = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val last7Start = today.minusDays(6).atStartOfDay(zone).toInstant().toEpochMilli()
        val prev7Start = today.minusDays(13).atStartOfDay(zone).toInstant().toEpochMilli()
        val last30DateStart = today.minusDays(29)
        val last30Start = last30DateStart.atStartOfDay(zone).toInstant().toEpochMilli()
        val thisWeekMon = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val prevWeekMon = thisWeekMon.minusDays(7)
        val thisMonthStart = today.withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val prevMonthStart = today.minusMonths(1).withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()

        val deduped = deduplicateSessions(sessions, zone)

        val dayTotalMs = mutableMapOf<LocalDate, Long>()
        val weekTotalMs = mutableMapOf<LocalDate, Long>()
        val daySubjectMs = mutableMapOf<LocalDate, MutableMap<String, Long>>()
        val monthSubjectMs = mutableMapOf<String, MutableMap<String, Long>>()
        val daySlicesRaw = mutableMapOf<LocalDate, MutableList<TimeIntervalMs>>()
        val dayMaxBlockSec = mutableMapOf<LocalDate, Int>()
        val dayHoursVisited = mutableMapOf<LocalDate, MutableSet<Int>>()
        val dayTotalByHourMs = mutableMapOf<String, LongArray>()

        val hourBucketsMs = LongArray(24)
        val subjectTotalMs = mutableMapOf<String, Long>()
        val subjectSessionIds = mutableMapOf<String, MutableSet<String>>()
        val subjectWeekDays = mutableMapOf<String, MutableSet<LocalDate>>()
        val subjectLastMs = mutableMapOf<String, Long>()

        class MutableCalDay(val date: LocalDate) {
            var totalMs = 0L
            var firstStartMs = Long.MAX_VALUE
            var lastEndMs = 0L
            val sessionIds = mutableSetOf<String>()
            val slicesBySession = linkedMapOf<String, CalendarSessionSlice>()
        }

        val calMap = mutableMapOf<LocalDate, MutableCalDay>()
        var last7Ms = 0L
        var prev7Ms = 0L
        var last30Ms = 0L
        var prevMonthMs = 0L
        val active7 = mutableSetOf<LocalDate>()
        val active30 = mutableSetOf<LocalDate>()
        val thisWeekMonSunMs = LongArray(7)
        val prevWeekMonSunMs = LongArray(7)

        val continuousBlocks = mutableListOf<TimeIntervalMs>()
        for (item in deduped) {
            val prev = continuousBlocks.lastOrNull()
            if (prev != null && item.startMs - prev.endMs <= 15_000L) {
                continuousBlocks[continuousBlocks.lastIndex] = prev.copy(endMs = max(prev.endMs, item.endMs))
            } else {
                continuousBlocks += TimeIntervalMs(item.startMs, item.endMs)
            }
        }
        for (blk in continuousBlocks) {
            val blkSec = ((blk.endMs - blk.startMs) / 1000.0).roundToInt()
            for (dl in splitIntervalByLocalDays(blk.startMs, blk.endMs, zone)) {
                val curMax = dayMaxBlockSec[dl.date] ?: 0
                if (blkSec > curMax) dayMaxBlockSec[dl.date] = blkSec
            }
        }

        for (item in deduped) {
            val s = item.session
            val sessKey = s.id.ifBlank { "${s.startTime}_${s.subjectId}" }
            val isCrossMidnight = item.firstDate != item.lastDate

            if (s.subjectId.isNotBlank()) {
                subjectTotalMs[s.subjectId] = (subjectTotalMs[s.subjectId] ?: 0L) + (item.endMs - item.startMs)
                subjectSessionIds.getOrPut(s.subjectId) { mutableSetOf() }.add(sessKey)
                val prevEnd = subjectLastMs[s.subjectId] ?: 0L
                if (item.endMs > prevEnd) subjectLastMs[s.subjectId] = item.endMs
            }

            if (item.startMs < thisMonthStart && item.endMs > prevMonthStart) {
                prevMonthMs += max(0L, min(item.endMs, thisMonthStart) - max(item.startMs, prevMonthStart))
            }

            for (dl in splitIntervalByLocalDays(item.startMs, item.endMs, zone)) {
                dayTotalMs[dl.date] = (dayTotalMs[dl.date] ?: 0L) + dl.durationMs
                daySlicesRaw.getOrPut(dl.date) { mutableListOf() }.add(TimeIntervalMs(dl.startMs, dl.endMs))

                if (s.subjectId.isNotBlank()) {
                    val dSub = daySubjectMs.getOrPut(dl.date) { mutableMapOf() }
                    dSub[s.subjectId] = (dSub[s.subjectId] ?: 0L) + dl.durationMs

                    val mKey = dl.dateKey.substring(0, 7)
                    val mSub = monthSubjectMs.getOrPut(mKey) { mutableMapOf() }
                    mSub[s.subjectId] = (mSub[s.subjectId] ?: 0L) + dl.durationMs
                }

                val wkDate = dl.date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                weekTotalMs[wkDate] = (weekTotalMs[wkDate] ?: 0L) + dl.durationMs

                val monSunIdx = dl.date.dayOfWeek.value - 1
                if (wkDate == thisWeekMon) {
                    thisWeekMonSunMs[monSunIdx] += dl.durationMs
                } else if (wkDate == prevWeekMon) {
                    prevWeekMonSunMs[monSunIdx] += dl.durationMs
                }

                if (dl.startMs in last7Start until tomorrowStart) {
                    last7Ms += dl.durationMs
                    active7.add(dl.date)
                    if (s.subjectId.isNotBlank()) {
                        subjectWeekDays.getOrPut(s.subjectId) { mutableSetOf() }.add(dl.date)
                    }
                } else if (dl.startMs in prev7Start until last7Start) {
                    prev7Ms += dl.durationMs
                }

                if (dl.startMs in last30Start until tomorrowStart) {
                    last30Ms += dl.durationMs
                    active30.add(dl.date)
                }

                val cal = calMap.getOrPut(dl.date) { MutableCalDay(dl.date) }
                cal.totalMs += dl.durationMs
                cal.firstStartMs = min(cal.firstStartMs, dl.startMs)
                cal.lastEndMs = max(cal.lastEndMs, dl.endMs)
                cal.sessionIds.add(sessKey)
                val existing = cal.slicesBySession[sessKey]
                if (existing != null) {
                    cal.slicesBySession[sessKey] = existing.copy(
                        sliceStartMs = min(existing.sliceStartMs, dl.startMs),
                        sliceEndMs = max(existing.sliceEndMs, dl.endMs),
                        sliceSeconds = existing.sliceSeconds + (dl.durationMs / 1000.0).roundToInt(),
                    )
                } else {
                    cal.slicesBySession[sessKey] = CalendarSessionSlice(
                        session = s,
                        dateKey = dl.dateKey,
                        sliceStartMs = dl.startMs,
                        sliceEndMs = dl.endMs,
                        sliceSeconds = (dl.durationMs / 1000.0).roundToInt(),
                        isCrossMidnight = isCrossMidnight,
                        continuesFromPrevDay = dl.date != item.firstDate,
                        continuesIntoNextDay = dl.date != item.lastDate,
                    )
                }

                for (hl in splitIntervalByLocalHours(dl.startMs, dl.endMs, zone)) {
                    hourBucketsMs[hl.hour] += hl.durationMs
                    dayHoursVisited.getOrPut(dl.date) { mutableSetOf() }.add(hl.hour)
                    val hArr = dayTotalByHourMs.getOrPut(dl.dateKey) { LongArray(24) }
                    hArr[hl.hour] += hl.durationMs
                }
            }
        }

        // Daily break computation (explicit BreakLogs + gaps <= 3h between study slices)
        val dayBreakMs = mutableMapOf<LocalDate, Long>()
        val tagAgg30 = mutableMapOf<String, Pair<Int, Int>>() // tag -> (sec, count)
        val knownDates = (daySlicesRaw.keys + dayMeta.keys.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }).toSet()

        for (d in knownDates) {
            val dk = d.toString()
            val rawSlices = (daySlicesRaw[d] ?: emptyList()).sortedBy { it.startMs }
            val metaBreaks = dayMeta[dk]?.breaks ?: emptyList()
            val inLast30 = !d.isBefore(last30DateStart) && !d.isAfter(today)
            var dBreakMs = 0L

            for (br in metaBreaks) {
                val sec = max(0, br.durationSeconds)
                if (sec <= 0) continue
                dBreakMs += sec.toLong() * 1000L
                if (inLast30) {
                    val tag = br.tag.ifBlank { "Rest" }
                    val cur = tagAgg30[tag] ?: (0 to 0)
                    tagAgg30[tag] = (cur.first + sec) to (cur.second + 1)
                }
            }

            for (i in 1 until rawSlices.size) {
                val gStart = rawSlices[i - 1].endMs
                val gEnd = rawSlices[i].startMs
                val gMs = gEnd - gStart
                if (gMs in 15_001L..(3L * 3600_000L)) {
                    val covered = metaBreaks.any { br ->
                        val bs = parseIsoMillis(br.startTime)
                        val be = parseIsoMillis(br.endTime)
                        bs > 0L && be > bs && min(be, gEnd) > max(bs, gStart)
                    }
                    if (!covered) {
                        dBreakMs += gMs
                        if (inLast30) {
                            val tag = if (gMs <= 45L * 60_000L) "Session Pauses" else "Between Sessions"
                            val cur = tagAgg30[tag] ?: (0 to 0)
                            tagAgg30[tag] = (cur.first + (gMs / 1000.0).roundToInt()) to (cur.second + 1)
                        }
                    }
                }
            }
            if (dBreakMs > 0L) dayBreakMs[d] = dBreakMs
        }

        val calendarByDate = calMap.mapValues { (date, entry) ->
            DayCalendarRecord(
                dateKey = date.toString(),
                date = date,
                totalSeconds = (entry.totalMs / 1000.0).roundToInt(),
                sessionCount = entry.sessionIds.size,
                firstStartMs = if (entry.firstStartMs == Long.MAX_VALUE) 0L else entry.firstStartMs,
                lastEndMs = entry.lastEndMs,
                breakSeconds = ((dayBreakMs[date] ?: 0L) / 1000.0).roundToInt(),
                slices = entry.slicesBySession.values.sortedByDescending { it.sliceStartMs },
            )
        }

        // 20-minute continuous focus histogram
        val bucketDefs = listOf(
            Triple("0–20m", 0, 20),
            Triple("20–40m", 20, 40),
            Triple("40–60m", 40, 60),
            Triple("60–80m", 60, 80),
            Triple("80–100m", 80, 100),
            Triple("100–120m", 100, 120),
            Triple("120m+", 120, null as Int?),
        )
        val bCounts = IntArray(7)
        val bSec = IntArray(7)
        var maxContSec = 0
        var totalContSec = 0
        for (blk in continuousBlocks) {
            val sec = ((blk.endMs - blk.startMs) / 1000.0).roundToInt().coerceAtLeast(0)
            if (sec <= 0) continue
            totalContSec += sec
            if (sec > maxContSec) maxContSec = sec
            val idx = floor(sec / 1200.0).toInt().coerceIn(0, 6)
            bCounts[idx]++
            bSec[idx] += sec
        }
        val totalBlk = continuousBlocks.size
        val focusHistogram = bucketDefs.mapIndexed { idx, (lbl, minM, maxM) ->
            FocusHistogramBucket(
                label = lbl,
                minMinutes = minM,
                maxMinutes = maxM,
                count = bCounts[idx],
                totalSeconds = bSec[idx],
                sharePct = if (totalBlk > 0) ((bCounts[idx].toDouble() / totalBlk) * 100.0).roundToInt() else 0,
            )
        }
        val avgContSec = if (totalBlk > 0) (totalContSec.toDouble() / totalBlk).roundToInt() else 0

        // Day-off tracking, 30d Schedule & Weekday profile
        val dayOffDatesSet = dayMeta.filterValues { it.isDayOff }.keys.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toSet()
        var dayOffCount30d = 0
        var totalBreak30dSec = 0
        var sumStartMin30 = 0
        var sumEndMin30 = 0
        var countStartEnd30 = 0
        val startFinishSeries30d = mutableListOf<StartFinishPoint>()
        val hourDayCounts30d = IntArray(24)

        val wTotalMs = LongArray(7)
        val wOcc = IntArray(7)
        val wAct = IntArray(7)
        val wSumStart = IntArray(7)
        val wSumEnd = IntArray(7)

        for (off in 0 until 30) {
            val d = last30DateStart.plusDays(off.toLong())
            val monSun = d.dayOfWeek.value - 1
            wOcc[monSun]++
            val fMs = dayTotalMs[d] ?: 0L
            val fSec = (fMs / 1000.0).roundToInt()
            if (d in dayOffDatesSet && fSec == 0) dayOffCount30d++
            totalBreak30dSec += ((dayBreakMs[d] ?: 0L) / 1000.0).roundToInt()

            val cal = calendarByDate[d]
            if (fMs > 0L && cal != null && cal.firstStartMs > 0L) {
                val sMin = minuteOfDay(cal.firstStartMs, d, zone)
                val eMin = minuteOfDay(cal.lastEndMs, d, zone)
                startFinishSeries30d += StartFinishPoint(d.toString(), sMin, eMin, fSec)
                sumStartMin30 += sMin
                sumEndMin30 += eMin
                countStartEnd30++
                wTotalMs[monSun] += fMs
                wAct[monSun]++
                wSumStart[monSun] += sMin
                wSumEnd[monSun] += eMin
                dayHoursVisited[d]?.forEach { hr -> hourDayCounts30d[hr]++ }
            }
        }

        val studiedDays30d = active30.size
        val nonDayOff30 = max(1, 30 - dayOffCount30d)
        val timeMonth30 = (last30Ms / 1000.0).roundToInt()
        val avgExclDayOff = timeMonth30 / nonDayOff30
        val avgInclDayOff = timeMonth30 / 30
        val avgPerStudied = if (studiedDays30d > 0) timeMonth30 / studiedDays30d else 0
        val attendanceRate30d = min(100, ((studiedDays30d.toDouble() / nonDayOff30) * 100.0).roundToInt())

        val habitHourBand = BooleanArray(24) { hr ->
            studiedDays30d > 0 && hourDayCounts30d[hr].toDouble() / studiedDays30d >= 0.5
        }
        val hourActiveDayPct = IntArray(24) { hr ->
            if (studiedDays30d > 0) ((hourDayCounts30d[hr].toDouble() / studiedDays30d) * 100.0).roundToInt() else 0
        }

        val weekdayProfile = (0..6).map { idx ->
            WeekdayProfileItem(
                dayIndex = idx,
                day = MON_SUN_LABELS[idx],
                avgSeconds = if (wOcc[idx] > 0) ((wTotalMs[idx] / 1000.0) / wOcc[idx]).roundToInt() else 0,
                totalSeconds = (wTotalMs[idx] / 1000.0).roundToInt(),
                activeDays = wAct[idx],
                avgStartMinute = if (wAct[idx] > 0) wSumStart[idx] / wAct[idx] else null,
                avgFinishMinute = if (wAct[idx] > 0) wSumEnd[idx] / wAct[idx] else null,
            )
        }

        // Cumulative Today vs Yesterday by hour
        val tHourly = dayTotalByHourMs[todayKey] ?: LongArray(24)
        val yHourly = dayTotalByHourMs[yestKey] ?: LongArray(24)
        val cumToday = IntArray(24)
        val cumYest = IntArray(24)
        var accT = 0L
        var accY = 0L
        for (hr in 0..23) {
            accT += tHourly[hr]
            accY += yHourly[hr]
            cumToday[hr] = (accT / 1000.0).roundToInt()
            cumYest[hr] = (accY / 1000.0).roundToInt()
        }

        val weekBarsMonSun = MON_SUN_LABELS.mapIndexed { idx, lbl ->
            WeekBarComparison(
                label = lbl,
                thisWeekSec = (thisWeekMonSunMs[idx] / 1000.0).roundToInt(),
                lastWeekSec = (prevWeekMonSunMs[idx] / 1000.0).roundToInt(),
            )
        }
        val prevMonthSec = (prevMonthMs / 1000.0).roundToInt()
        val monthDeltaPct = if (prevMonthSec > 0) {
            ((periodic.monthlySeconds - prevMonthSec).toDouble() / prevMonthSec) * 100.0
        } else if (periodic.monthlySeconds > 0) 100.0 else 0.0

        val subMapById = subjects.associateBy { it.id }
        fun buildSegments(m: Map<String, Long>?): List<StackedSubjectSegment> {
            if (m == null) return emptyList()
            return m.entries.mapNotNull { (subId, ms) ->
                val sec = (ms / 1000.0).roundToInt()
                if (sec <= 0) return@mapNotNull null
                val sub = subMapById[subId]
                StackedSubjectSegment(subId, sub?.name ?: "Study", sub?.color ?: "#F36B32", sec)
            }.sortedByDescending { it.seconds }
        }

        val stackedDaily14 = (13 downTo 0).map { off ->
            val d = today.minusDays(off.toLong())
            StackedSubjectPoint(
                key = d.toString(),
                label = "${SHORT_MONTH_LABELS[d.monthValue - 1]} ${d.dayOfMonth}",
                totalSeconds = ((dayTotalMs[d] ?: 0L) / 1000.0).roundToInt(),
                segments = buildSegments(daySubjectMs[d]),
            )
        }

        val currentYm = YearMonth.from(today)
        val stackedMonthly6 = (5 downTo 0).map { off ->
            val ym = currentYm.minusMonths(off.toLong())
            val segs = buildSegments(monthSubjectMs[ym.toString()])
            StackedSubjectPoint(
                key = ym.toString(),
                label = SHORT_MONTH_LABELS[ym.monthValue - 1],
                totalSeconds = segs.sumOf { it.seconds },
                segments = segs,
            )
        }

        val timeWeek7 = (last7Ms / 1000.0).roundToInt()
        val timePrev7 = (prev7Ms / 1000.0).roundToInt()
        val momentumPct = if (timePrev7 > 0) ((timeWeek7 - timePrev7).toDouble() / timePrev7.toDouble()) * 100.0 else if (timeWeek7 > 0) 100.0 else 0.0
        val dailyCompPct = if (periodic.yesterdaySeconds > 0) {
            ((periodic.todaySeconds - periodic.yesterdaySeconds).toDouble() / periodic.yesterdaySeconds.toDouble()) * 100.0
        } else if (periodic.todaySeconds > 0) 100.0 else 0.0

        val avgWeekDay = if (active7.isNotEmpty()) timeWeek7 / active7.size else 0
        val avgMonthDay = if (studiedDays30d > 0) timeMonth30 / studiedDays30d else 0

        val validSessions = sessions.filter { it.duration > 0 }
        val totalSessions = validSessions.size
        val avgSession = if (totalSessions > 0) periodic.allTimeSeconds / totalSessions else 0
        val longestSession = validSessions.maxOfOrNull { it.duration } ?: 0

        val hourBuckets = IntArray(24) { i -> (hourBucketsMs[i] / 1000.0).roundToInt() }
        val peakHour = hourBuckets.indices.maxByOrNull { hourBuckets[it] } ?: 9

        val bestDay = dayTotalMs.entries.maxByOrNull { it.value }?.let {
            it.key.toString() to (it.value / 1000.0).roundToInt()
        }
        val bestWeek = weekTotalMs.entries.maxByOrNull { it.value }?.let {
            it.key.toString() to (it.value / 1000.0).roundToInt()
        }

        val goalTargetSec = max(0, (dailyTargetHours * 3600.0).roundToInt())
        fun qualifies(date: LocalDate): Boolean {
            val sec = ((dayTotalMs[date] ?: 0L) / 1000.0).roundToInt()
            return if (goalTargetSec > 0) sec >= goalTargetSec else sec > 0
        }

        var currentStreak = 0
        var cursor = if (qualifies(today) || today in dayOffDatesSet) today else today.minusDays(1)
        for (step in 0 until 3650) {
            if (qualifies(cursor)) {
                currentStreak++
                cursor = cursor.minusDays(1)
            } else if (cursor in dayOffDatesSet) {
                cursor = cursor.minusDays(1)
            } else {
                break
            }
        }

        val allStreakDates = (dayTotalMs.keys + dayOffDatesSet).filter { qualifies(it) || it in dayOffDatesSet }.sorted()
        var bestStreak = currentStreak
        var run = 0
        var prevDate: LocalDate? = null
        for (d in allStreakDates) {
            if (prevDate != null && prevDate.plusDays(1) != d) run = 0
            if (qualifies(d)) run++
            if (run > bestStreak) bestStreak = run
            prevDate = d
        }

        val activeSubs = subjects.filter { !it.archived }
        val subjectTotals = activeSubs.map { sub ->
            val totalSec = ((subjectTotalMs[sub.id] ?: 0L) / 1000.0).roundToInt()
            val todaySec = periodic.todaySubjectBreakdown[sub.id] ?: 0
            val count = subjectSessionIds[sub.id]?.size ?: 0
            val uniq = subjectWeekDays[sub.id]?.size ?: 0
            SubjectSummaryItem(
                subject = sub,
                totalSeconds = totalSec,
                todaySeconds = todaySec,
                sessionCount = count,
                consistencyPct = (uniq / 7.0) * 100.0,
            )
        }.sortedByDescending { it.totalSeconds }

        val threeDaysAgo = nowMs - 3L * 86_400_000L
        val neglected = activeSubs.filter { (subjectLastMs[it.id] ?: 0L) < threeDaysAgo }.map { it.name }

        val dayBars = (6 downTo 0).map { off ->
            val d = today.minusDays(off.toLong())
            d to ((dayTotalMs[d] ?: 0L) / 1000.0).roundToInt()
        }
        val heatmap30Days = (29 downTo 0).map { off ->
            val d = today.minusDays(off.toLong())
            d to ((dayTotalMs[d] ?: 0L) / 1000.0).roundToInt()
        }

        fun heatLevel(sec: Int) = when {
            sec <= 0 -> 0
            sec < 3600 -> 1
            sec < 7200 -> 2
            sec < 14400 -> 3
            else -> 4
        }

        val quarterly120Days = (119 downTo 0).map { off ->
            val d = today.minusDays(off.toLong())
            val sec = ((dayTotalMs[d] ?: 0L) / 1000.0).roundToInt()
            DayHeatCell(d, sec, heatLevel(sec), d in dayOffDatesSet)
        }

        val studied120 = quarterly120Days.filter { it.seconds > 0 }
        val thresholdRates120d = listOf(1, 2, 4, 6, 8).map { hrs ->
            val reqSec = hrs * 3600
            val cnt = studied120.count { it.seconds >= reqSec }
            ThresholdShareItem(
                hours = hrs,
                label = "${hrs}h+",
                dayCount = cnt,
                shareOf120Pct = ((cnt / 120.0) * 100.0).roundToInt(),
                shareOfStudiedPct = if (studied120.isNotEmpty()) ((cnt.toDouble() / studied120.size) * 100.0).roundToInt() else 0,
            )
        }

        val sorted120 = studied120.sortedBy { it.seconds }
        val bigCutoff = if (sorted120.isNotEmpty()) max(3600, sorted120[(sorted120.size * 0.75).toInt().coerceIn(0, sorted120.lastIndex)].seconds) else 7200
        val bigDates = studied120.filter { it.seconds >= bigCutoff }.map { it.date }.toSet()
        val otherDates = studied120.filter { it.seconds < bigCutoff }.map { it.date }.toSet()

        fun dayHasTrait(d: LocalDate, key: String): Boolean {
            val cal = calendarByDate[d] ?: return false
            return when (key) {
                "earlyStart" -> minuteOfDay(cal.firstStartMs, d, zone) < 9 * 60
                "deepBlock" -> (dayMaxBlockSec[d] ?: 0) >= 40 * 60
                "multiSubject" -> (daySubjectMs[d]?.size ?: 0) >= 2
                "eveningFocus" -> (dayHoursVisited[d] ?: emptySet()).any { it >= 20 }
                "lowBreak" -> {
                    val fSec = cal.totalSeconds.toDouble()
                    val bSec = cal.breakSeconds.toDouble()
                    fSec + bSec > 0.0 && (fSec / (fSec + bSec)) >= 0.75
                }
                else -> false
            }
        }

        val bigDayTraits = listOf(
            "earlyStart" to "Started before 9:00 AM",
            "deepBlock" to "Unbroken block ≥ 40m",
            "multiSubject" to "2+ subjects studied",
            "eveningFocus" to "Evening session (8 PM+)",
            "lowBreak" to "Focus efficiency ≥ 75%",
        ).map { (k, lbl) ->
            val bigHits = bigDates.count { dayHasTrait(it, k) }
            val otherHits = otherDates.count { dayHasTrait(it, k) }
            BigDayTraitItem(
                key = k,
                label = lbl,
                bigDayPct = if (bigDates.isNotEmpty()) ((bigHits.toDouble() / bigDates.size) * 100.0).roundToInt() else 0,
                otherDayPct = if (otherDates.isNotEmpty()) ((otherHits.toDouble() / otherDates.size) * 100.0).roundToInt() else 0,
                bigDayCount = bigDates.size,
            )
        }

        val focusEfficiencyPct = if (timeMonth30 + totalBreak30dSec > 0) {
            ((timeMonth30.toDouble() / (timeMonth30 + totalBreak30dSec)) * 100.0).roundToInt()
        } else if (timeMonth30 > 0) 100 else 0

        val breaksByTag = tagAgg30.entries.map { (tag, p) ->
            BreakTagSummary(tag, p.first, p.second)
        }.sortedByDescending { it.seconds }

        val todayTodos = todos.filter { it.dateKey == todayKey }
        val todayDone = todayTodos.count { it.completed }
        val todoPct = if (todayTodos.isNotEmpty()) ((todayDone.toDouble() / todayTodos.size) * 100.0).roundToInt() else 0

        val insights = buildList {
            if (momentumPct > 10.0) add("Weekly output is up ${momentumPct.roundToInt()}% vs last week.")
            if (maxContSec >= 2400) add("Longest unbroken block reached ${maxContSec / 60}m.")
            if (neglected.isNotEmpty()) add("Focus on ${neglected.first()} to stay balanced.")
            if (hourBuckets[peakHour] > 0) add("Peak hour sits around %02d:00 (${hourActiveDayPct[peakHour]}%% of study days).".format(peakHour))
        }.take(3)

        val goalProgressPct = if (goalTargetSec > 0) {
            min(100.0, (periodic.todaySeconds.toDouble() / goalTargetSec.toDouble()) * 100.0)
        } else 0.0

        val todayCal = calendarByDate[today]
        return StudyStatistics(
            periodKeys = periodic.periodKeys,
            timeToday = periodic.todaySeconds,
            timeYesterday = periodic.yesterdaySeconds,
            dailyComparisonPct = dailyCompPct,
            timeThisWeek = timeWeek7,
            timePrevWeek = timePrev7,
            timeThisMonth = periodic.monthlySeconds,
            timePrevMonth = prevMonthSec,
            timeAllTime = periodic.allTimeSeconds,
            totalSessions = totalSessions,
            avgSessionDuration = avgSession,
            longestSession = longestSession,
            maxContinuousSeconds = maxContSec,
            avgContinuousSeconds = avgContSec,
            momentumPct = momentumPct,
            avgWeekDay = avgWeekDay,
            avgMonthDay = avgMonthDay,
            avgExclDayOffSeconds = avgExclDayOff,
            avgInclDayOffSeconds = avgInclDayOff,
            avgPerStudiedDaySeconds = avgPerStudied,
            studiedDays30d = studiedDays30d,
            dayOffCount30d = dayOffCount30d,
            attendanceRate30d = attendanceRate30d,
            goalTargetSeconds = goalTargetSec,
            goalProgressPct = goalProgressPct,
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            bestDay = bestDay,
            bestWeek = bestWeek,
            peakHour = peakHour,
            hourBuckets = hourBuckets,
            hourActiveDayPct = hourActiveDayPct,
            habitHourBand = habitHourBand,
            dayBars = dayBars,
            heatmap30Days = heatmap30Days,
            quarterly120Days = quarterly120Days,
            subjectTotals = subjectTotals,
            neglectedSubjectNames = neglected,
            stackedDaily14 = stackedDaily14,
            stackedMonthly6 = stackedMonthly6,
            focusHistogram = focusHistogram,
            todayFirstStartMs = todayCal?.firstStartMs?.takeIf { it > 0L },
            todayLastEndMs = todayCal?.lastEndMs?.takeIf { it > 0L },
            avgStartMinuteOfDay = if (countStartEnd30 > 0) sumStartMin30 / countStartEnd30 else null,
            avgFinishMinuteOfDay = if (countStartEnd30 > 0) sumEndMin30 / countStartEnd30 else null,
            startFinishSeries30d = startFinishSeries30d,
            weekdayProfile = weekdayProfile,
            todayBreakSeconds = ((dayBreakMs[today] ?: 0L) / 1000.0).roundToInt(),
            totalBreakSeconds30d = totalBreak30dSec,
            avgBreakPerStudiedDaySeconds = if (studiedDays30d > 0) totalBreak30dSec / studiedDays30d else 0,
            focusEfficiencyPct = focusEfficiencyPct,
            breaksByTag = breaksByTag,
            cumulativeTodayByHour = cumToday,
            cumulativeYesterdayByHour = cumYest,
            weekBarsMonSun = weekBarsMonSun,
            monthDeltaPct = monthDeltaPct,
            thresholdRates120d = thresholdRates120d,
            bigDayTraits = bigDayTraits,
            todayTodoCompleted = todayDone,
            todayTodoTotal = todayTodos.size,
            todayTodoAchievementPct = todoPct,
            calendarByDate = calendarByDate,
            insights = insights,
        )
    }

    fun buildStudyReportCsv(
        sessions: List<StudySession>,
        subjects: List<Subject>,
        dayMeta: Map<String, DayMetaRecord> = emptyMap(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): String {
        val subMap = subjects.associateBy { it.id }
        val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
        val stats = computeStudyStatistics(sessions, subjects, 2.0, System.currentTimeMillis(), zone, dayMeta)
        val rows = mutableListOf(
            "Date,Subject,Mode,Source,Start Time,End Time,Focus Seconds,Focus Minutes,Pause Count,Closing Rating,Day Off"
        )
        stats.calendarByDate.entries.sortedByDescending { it.key }.forEach { (date, cal) ->
            val dk = date.toString()
            val meta = dayMeta[dk]
            cal.slices.forEach { sl ->
                val subName = (subMap[sl.session.subjectId]?.name ?: "General Study").replace("\"", "\"\"")
                val startStr = Instant.ofEpochMilli(sl.sliceStartMs).atZone(zone).format(timeFmt)
                val endStr = if (sl.continuesIntoNextDay) "24:00" else Instant.ofEpochMilli(sl.sliceEndMs).atZone(zone).format(timeFmt)
                rows += "$dk,\"$subName\",${sl.session.mode},${sl.session.source},$startStr,$endStr,${sl.sliceSeconds},${(sl.sliceSeconds / 60.0).roundToInt()},${sl.session.pauseCount},${meta?.closingRating?.takeIf { it > 0 } ?: ""},${if (meta?.isDayOff == true) "yes" else "no"}"
            }
        }
        return rows.joinToString("\n")
    }

    fun getEffectiveMemberTodaySeconds(
        member: RoomMember,
        nowMs: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): Int = getEffectiveMemberPeriodStats(member, "today", nowMs, zone).first

    fun getEffectiveMemberPeriodStats(
        member: RoomMember,
        period: String,
        nowMs: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): Pair<Int, Int> {
        val keys = getPeriodKeys(nowMs, zone)
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        val startMs = when {
            !member.startedAt.isNullOrBlank() -> parseIsoMillis(member.startedAt)
            else -> member.clientStartedAtMs
        }.let { if (it > 0L) it else member.clientStartedAtMs }

        fun liveDeltaSince(windowStartMs: Long): Int {
            if (member.timerStatus != "running" || startMs <= 0L || nowMs <= startMs) return 0
            return (max(0L, nowMs - max(startMs, windowStartMs)) / 1000.0).roundToInt()
        }

        return when (period) {
            "weekly" -> {
                val fresh = member.weeklyStatsKey.isBlank() || member.weeklyStatsKey == keys.weekKey
                val baseSec = if (fresh) member.weeklySeconds else 0
                val baseSess = if (fresh) member.weeklySessions else 0
                val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                    .atStartOfDay(zone).toInstant().toEpochMilli()
                (baseSec + liveDeltaSince(weekStart)) to baseSess
            }
            "monthly" -> {
                val fresh = member.monthlyStatsKey.isBlank() || member.monthlyStatsKey == keys.monthKey
                val baseSec = if (fresh) member.monthlySeconds else 0
                val baseSess = if (fresh) member.monthlySessions else 0
                val monthStart = today.withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()
                (baseSec + liveDeltaSince(monthStart)) to baseSess
            }
            else -> {
                val fresh = member.todayStatsDate.isBlank() || member.todayStatsDate == keys.todayDateKey
                val baseSec = if (fresh) member.todaySeconds else 0
                val baseSess = if (fresh) member.todaySessions else 0
                val todayStart = today.atStartOfDay(zone).toInstant().toEpochMilli()
                (baseSec + liveDeltaSince(todayStart)) to baseSess
            }
        }
    }

    fun getEffectiveMemberStatus(
        member: RoomMember,
        nowMs: Long = System.currentTimeMillis(),
    ): String {
        if (member.timerStatus == "running") return "studying"
        if (member.timerStatus == "paused") return "break"
        if (member.status == "offline") return "offline"
        val lastMs = parseIsoMillis(member.lastSeen)
        if (lastMs > 0L && nowMs - lastMs > 120_000L) return "offline"
        return "idle"
    }
}
