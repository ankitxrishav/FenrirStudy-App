package fenrir.build.data.model

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.abs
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

data class StudyStatistics(
    val periodKeys: PeriodKeys,
    val timeToday: Int,
    val timeYesterday: Int,
    val dailyComparisonPct: Double,
    val timeThisWeek: Int,
    val timePrevWeek: Int,
    val timeThisMonth: Int,
    val timeAllTime: Int,
    val totalSessions: Int,
    val avgSessionDuration: Int,
    val longestSession: Int,
    val momentumPct: Double,
    val avgWeekDay: Int,
    val avgMonthDay: Int,
    val goalTargetSeconds: Int,
    val goalProgressPct: Double,
    val currentStreak: Int,
    val bestStreak: Int,
    val bestDay: Pair<String, Int>?,
    val bestWeek: Pair<String, Int>?,
    val peakHour: Int,
    val hourBuckets: IntArray,
    val dayBars: List<Pair<LocalDate, Int>>,
    val heatmap30Days: List<Pair<LocalDate, Int>>,
    val subjectTotals: List<SubjectSummaryItem>,
    val neglectedSubjectNames: List<String>,
    val calendarByDate: Map<LocalDate, DayCalendarRecord>,
)

object StudyTimeEngine {
    fun parseIsoMillis(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        return runCatching { Instant.parse(raw).toEpochMilli() }.getOrDefault(0L)
    }

    fun formatLocalDateKey(ms: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(ms).atZone(zone).toLocalDate().toString()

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

    fun computeStudyStatistics(
        sessions: List<StudySession>,
        subjects: List<Subject>,
        dailyTargetHours: Double = 2.0,
        nowMs: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): StudyStatistics {
        val periodic = computePeriodicStats(sessions, null, nowMs, zone)
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        val tomorrowStart = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val last7Start = today.minusDays(6).atStartOfDay(zone).toInstant().toEpochMilli()
        val prev7Start = today.minusDays(13).atStartOfDay(zone).toInstant().toEpochMilli()
        val last30Start = today.minusDays(29).atStartOfDay(zone).toInstant().toEpochMilli()

        val deduped = deduplicateSessions(sessions, zone)

        val dayTotalMs = mutableMapOf<LocalDate, Long>()
        val weekTotalMs = mutableMapOf<LocalDate, Long>()
        val hourBucketsMs = LongArray(24)
        val subjectTotalMs = mutableMapOf<String, Long>()
        val subjectSessionIds = mutableMapOf<String, MutableSet<String>>()
        val subjectWeekDays = mutableMapOf<String, MutableSet<LocalDate>>()
        val subjectLastMs = mutableMapOf<String, Long>()

        class MutableCalDay(val date: LocalDate) {
            var totalMs = 0L
            val sessionIds = mutableSetOf<String>()
            val slicesBySession = linkedMapOf<String, CalendarSessionSlice>()
        }

        val calMap = mutableMapOf<LocalDate, MutableCalDay>()
        var last7Ms = 0L
        var prev7Ms = 0L
        var last30Ms = 0L
        val active7 = mutableSetOf<LocalDate>()
        val active30 = mutableSetOf<LocalDate>()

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

            for (dl in splitIntervalByLocalDays(item.startMs, item.endMs, zone)) {
                dayTotalMs[dl.date] = (dayTotalMs[dl.date] ?: 0L) + dl.durationMs
                val wkDate = dl.date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                weekTotalMs[wkDate] = (weekTotalMs[wkDate] ?: 0L) + dl.durationMs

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
            }

            for (hl in splitIntervalByLocalHours(item.startMs, item.endMs, zone)) {
                hourBucketsMs[hl.hour] += hl.durationMs
            }
        }

        val calendarByDate = calMap.mapValues { (date, entry) ->
            DayCalendarRecord(
                dateKey = date.toString(),
                date = date,
                totalSeconds = (entry.totalMs / 1000.0).roundToInt(),
                sessionCount = entry.sessionIds.size,
                slices = entry.slicesBySession.values.sortedByDescending { it.sliceStartMs },
            )
        }

        val timeWeek7 = (last7Ms / 1000.0).roundToInt()
        val timePrev7 = (prev7Ms / 1000.0).roundToInt()
        val timeMonth30 = (last30Ms / 1000.0).roundToInt()
        val momentumPct = if (timePrev7 > 0) ((timeWeek7 - timePrev7).toDouble() / timePrev7.toDouble()) * 100.0 else 0.0
        val dailyCompPct = if (periodic.yesterdaySeconds > 0) {
            ((periodic.todaySeconds - periodic.yesterdaySeconds).toDouble() / periodic.yesterdaySeconds.toDouble()) * 100.0
        } else if (periodic.todaySeconds > 0) 100.0 else 0.0

        val avgWeekDay = if (active7.isNotEmpty()) timeWeek7 / active7.size else 0
        val avgMonthDay = if (active30.isNotEmpty()) timeMonth30 / active30.size else 0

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
        var cursor = if (qualifies(today)) today else today.minusDays(1)
        while (qualifies(cursor)) {
            currentStreak++
            cursor = cursor.minusDays(1)
        }

        val qualifiedSorted = dayTotalMs.keys.filter { qualifies(it) }.sorted()
        var bestStreak = currentStreak
        var run = 0
        var prevDate: LocalDate? = null
        for (d in qualifiedSorted) {
            run = if (prevDate != null && prevDate.plusDays(1) == d) run + 1 else 1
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

        val goalProgressPct = if (goalTargetSec > 0) {
            min(100.0, (periodic.todaySeconds.toDouble() / goalTargetSec.toDouble()) * 100.0)
        } else 0.0

        return StudyStatistics(
            periodKeys = periodic.periodKeys,
            timeToday = periodic.todaySeconds,
            timeYesterday = periodic.yesterdaySeconds,
            dailyComparisonPct = dailyCompPct,
            timeThisWeek = timeWeek7,
            timePrevWeek = timePrev7,
            timeThisMonth = periodic.monthlySeconds,
            timeAllTime = periodic.allTimeSeconds,
            totalSessions = totalSessions,
            avgSessionDuration = avgSession,
            longestSession = longestSession,
            momentumPct = momentumPct,
            avgWeekDay = avgWeekDay,
            avgMonthDay = avgMonthDay,
            goalTargetSeconds = goalTargetSec,
            goalProgressPct = goalProgressPct,
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            bestDay = bestDay,
            bestWeek = bestWeek,
            peakHour = peakHour,
            hourBuckets = hourBuckets,
            dayBars = dayBars,
            heatmap30Days = heatmap30Days,
            subjectTotals = subjectTotals,
            neglectedSubjectNames = neglected,
            calendarByDate = calendarByDate,
        )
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
