package fenrir.build

import fenrir.build.data.model.BreakLog
import fenrir.build.data.model.DayMetaRecord
import fenrir.build.data.model.RoomMember
import fenrir.build.data.model.StudySegment
import fenrir.build.data.model.StudySession
import fenrir.build.data.model.StudyTimeEngine
import fenrir.build.data.model.StudyTodo
import fenrir.build.data.model.Subject
import fenrir.build.data.model.TimerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class StudyTimeEngineTest {
    private val zone: ZoneId = ZoneId.of("Asia/Kolkata")
    private val mathSub = Subject(id = "sub-math", userId = "u1", name = "Mathematics")
    private val physSub = Subject(id = "sub-phys", userId = "u1", name = "Physics")

    private fun localMs(y: Int, m: Int, d: Int, h: Int = 0, min: Int = 0, sec: Int = 0): Long =
        LocalDateTime.of(y, m, d, h, min, sec).atZone(zone).toInstant().toEpochMilli()

    private fun iso(y: Int, m: Int, d: Int, h: Int = 0, min: Int = 0, sec: Int = 0): String =
        Instant.ofEpochMilli(localMs(y, m, d, h, min, sec)).toString()

    @Test
    fun crossMidnightSplitsThreeHoursYesterdayAndTwoHoursToday() {
        val start = localMs(2026, 11, 27, 21, 0, 0)
        val end = localMs(2026, 11, 28, 2, 0, 0)

        val daySlices = StudyTimeEngine.splitIntervalByLocalDays(start, end, zone)
        assertEquals(2, daySlices.size)
        assertEquals("2026-11-27", daySlices[0].dateKey)
        assertEquals(3L * 3600_000L, daySlices[0].durationMs)
        assertEquals("2026-11-28", daySlices[1].dateKey)
        assertEquals(2L * 3600_000L, daySlices[1].durationMs)

        val hourSlices = StudyTimeEngine.splitIntervalByLocalHours(start, end, zone)
        assertEquals(listOf(21, 22, 23, 0, 1), hourSlices.map { it.hour })
        assertTrue(hourSlices.all { it.durationMs == 3600_000L })

        val session = StudySession(
            id = "s-midnight",
            userId = "u1",
            subjectId = "sub-math",
            mode = "stopwatch",
            startTime = Instant.ofEpochMilli(start).toString(),
            endTime = Instant.ofEpochMilli(end).toString(),
            duration = 5 * 3600,
        )

        val nowNov28 = localMs(2026, 11, 28, 10, 0, 0)
        val periodic = StudyTimeEngine.computePeriodicStats(listOf(session), "sub-math", nowNov28, zone)
        assertEquals(2 * 3600, periodic.todaySeconds)
        assertEquals(3 * 3600, periodic.yesterdaySeconds)
        assertEquals(5 * 3600, periodic.weeklySeconds)
        assertEquals(5 * 3600, periodic.monthlySeconds)
        assertEquals(5 * 3600, periodic.allTimeSeconds)
        assertEquals(2 * 3600, periodic.currentSubjectTodaySeconds)

        val full = StudyTimeEngine.computeStudyStatistics(listOf(session), listOf(mathSub), 2.0, nowNov28, zone)
        assertEquals(2 * 3600, full.timeToday)
        assertEquals(3 * 3600, full.timeYesterday)
        assertEquals(2, full.currentStreak)
        assertEquals(3 * 3600, full.calendarByDate[daySlices[0].date]?.totalSeconds)
        assertEquals(2 * 3600, full.calendarByDate[daySlices[1].date]?.totalSeconds)
    }

    @Test
    fun pausedSegmentsAttributeExactFocusedIntervalsAcrossMidnight() {
        val session = StudySession(
            id = "s-pause",
            userId = "u1",
            subjectId = "sub-math",
            mode = "stopwatch",
            startTime = iso(2026, 11, 27, 20, 0),
            endTime = iso(2026, 11, 28, 1, 0),
            duration = 2 * 3600,
            pauseCount = 1,
            segments = listOf(
                StudySegment(iso(2026, 11, 27, 20, 0), iso(2026, 11, 27, 20, 30)),
                StudySegment(iso(2026, 11, 27, 23, 30), iso(2026, 11, 28, 1, 0)),
            ),
        )
        val now = localMs(2026, 11, 28, 9, 0)
        val full = StudyTimeEngine.computeStudyStatistics(listOf(session), listOf(mathSub), 1.0, now, zone)
        assertEquals(3600, full.hourBuckets[0])
        assertEquals(1800, full.hourBuckets[20])
        assertEquals(0, full.hourBuckets[21])
        assertEquals(1800, full.hourBuckets[23])
    }

    @Test
    fun overlappingMultiDeviceSessionsDoNotDoubleCount() {
        val a = StudySession(
            id = "a", userId = "u1", subjectId = "sub-math",
            startTime = iso(2026, 11, 27, 21, 0),
            endTime = iso(2026, 11, 27, 22, 0),
            duration = 3600,
        )
        val b = StudySession(
            id = "b", userId = "u1", subjectId = "sub-math",
            startTime = iso(2026, 11, 27, 21, 30),
            endTime = iso(2026, 11, 27, 22, 30),
            duration = 3600,
        )
        val periodic = StudyTimeEngine.computePeriodicStats(listOf(a, b), "sub-math", localMs(2026, 11, 27, 23, 0), zone)
        assertEquals(5400, periodic.todaySeconds)
    }

    @Test
    fun runningTimerAndStaleRoomCacheRespectMidnightRollover() {
        val started = localMs(2026, 11, 27, 23, 50)
        val now = localMs(2026, 11, 28, 0, 10)
        val ts = TimerState(
            userId = "u1",
            status = "running",
            subjectId = "sub-math",
            startedAtMillis = started,
            currentSegmentStartMillis = started,
            sessionStartTimeMillis = started,
        )
        assertEquals(600, StudyTimeEngine.computeRunningTimerTodaySeconds(ts, now, zone))

        val member = RoomMember(
            userId = "u1",
            timerStatus = "running",
            startedAt = Instant.ofEpochMilli(started).toString(),
            todaySeconds = 10800,
            todaySessions = 2,
            todayStatsDate = "2026-11-27",
            weeklySeconds = 10800,
            weeklySessions = 2,
            weeklyStatsKey = "2026-11-23",
            monthlySeconds = 10800,
            monthlySessions = 2,
            monthlyStatsKey = "2026-11",
        )
        val (todaySec, todaySess) = StudyTimeEngine.getEffectiveMemberPeriodStats(member, "today", now, zone)
        assertEquals(600, todaySec)
        assertEquals(0, todaySess)

        val (weekSec, weekSess) = StudyTimeEngine.getEffectiveMemberPeriodStats(member, "weekly", now, zone)
        assertEquals(10800 + 1200, weekSec)
        assertEquals(2, weekSess)
    }

    @Test
    fun yptAdvancedAnalyticsComputeHistogramDayOffStreakStartEndAndCsv() {
        val s25 = StudySession(
            id = "d25", userId = "u1", subjectId = "sub-math", mode = "pomodoro",
            startTime = iso(2026, 11, 25, 8, 0), endTime = iso(2026, 11, 25, 9, 15), duration = 75 * 60, status = "completed",
        )
        val s27a = StudySession(
            id = "d27a", userId = "u1", subjectId = "sub-math", mode = "stopwatch",
            startTime = iso(2026, 11, 27, 8, 30), endTime = iso(2026, 11, 27, 9, 0), duration = 30 * 60, status = "stopped",
        )
        val s27b = StudySession(
            id = "d27b", userId = "u1", subjectId = "sub-phys", mode = "stopwatch",
            startTime = iso(2026, 11, 27, 9, 20), endTime = iso(2026, 11, 27, 11, 30), duration = 130 * 60, status = "stopped",
        )
        val dayMeta = mapOf(
            "2026-11-26" to DayMetaRecord(isDayOff = true, dayOffReason = "Rest"),
            "2026-11-27" to DayMetaRecord(
                closingRating = 5,
                breaks = listOf(BreakLog("b1", "2026-11-27", iso(2026, 11, 27, 9, 0), iso(2026, 11, 27, 9, 20), 1200, "Meal")),
            ),
        )
        val todos = listOf(
            StudyTodo("t1", "sub-math", "Ch1", "2026-11-27", completed = true),
            StudyTodo("t2", "sub-phys", "Ch2", "2026-11-27", completed = false),
        )
        val now = localMs(2026, 11, 27, 15, 0)
        val stats = StudyTimeEngine.computeStudyStatistics(listOf(s25, s27a, s27b), listOf(mathSub, physSub), 1.0, now, zone, dayMeta, todos)

        assertEquals(2, stats.currentStreak)
        assertEquals(1, stats.dayOffCount30d)
        assertEquals(2, stats.studiedDays30d)
        assertEquals(130 * 60, stats.maxContinuousSeconds)
        assertEquals(1, stats.focusHistogram[1].count)
        assertEquals(1, stats.focusHistogram[3].count)
        assertEquals(1, stats.focusHistogram[6].count)
        assertEquals(1200, stats.todayBreakSeconds)
        assertEquals("Meal", stats.breaksByTag.firstOrNull()?.tag)
        assertEquals("08:15", StudyTimeEngine.formatMinuteOfDay(stats.avgStartMinuteOfDay))
        assertEquals(50, stats.todayTodoAchievementPct)
        assertEquals(2, stats.thresholdRates120d.first().dayCount)
        assertEquals("D-10", StudyTimeEngine.formatDdayBadge("2026-12-07", "2026-11-27").second)

        val csv = StudyTimeEngine.buildStudyReportCsv(listOf(s25, s27a, s27b), listOf(mathSub, physSub), dayMeta, zone)
        assertTrue(csv.contains("2026-11-27,\"Physics\""))
    }
}
