package fenrir.build.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fenrir.build.data.model.Habit
import fenrir.build.data.model.HabitLog
import fenrir.build.data.model.StudyRoom
import fenrir.build.data.model.StudyQuotes
import fenrir.build.data.model.StudySession
import fenrir.build.data.model.StudyTimeEngine
import fenrir.build.data.model.StudyTodo
import fenrir.build.data.model.Subject
import fenrir.build.data.model.UserProfile
import fenrir.build.data.model.calculateUserLevel
import fenrir.build.data.model.formatDurationShort
import fenrir.build.ui.theme.ClayButton
import fenrir.build.ui.theme.EditorialCard
import fenrir.build.ui.theme.EditorialOutlinedButton
import fenrir.build.ui.theme.EditorialPill
import fenrir.build.ui.theme.EditorialProgressBar
import fenrir.build.ui.theme.FenrirTheme
import fenrir.build.ui.theme.HairlineDivider
import fenrir.build.ui.theme.MonoLabel
import fenrir.build.ui.theme.TabularMonoStyle
import fenrir.build.ui.theme.parseHexColor
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    userProfile: UserProfile?,
    sessions: List<StudySession>,
    subjects: List<Subject>,
    habits: List<Habit>,
    habitLogs: List<HabitLog>,
    activeRoom: StudyRoom?,
    studyTodos: List<StudyTodo>? = null,
    onOpenRoom: () -> Unit,
    onOpenTimer: () -> Unit,
    onOpenSubjects: () -> Unit,
    onOpenHistory: () -> Unit,
    onExportCsvReport: () -> Unit = {},
) {
    val palette = FenrirTheme.palette
    var tabIdx by remember { mutableIntStateOf(0) }

    val firstName = userProfile?.displayName?.split(" ")?.firstOrNull()?.takeIf { it.isNotBlank() }
    val targetHours = userProfile?.settings?.studyTargetHours ?: 2.0
    val dayMeta = userProfile?.dayMeta ?: emptyMap()
    val todos = studyTodos ?: userProfile?.studyTodos ?: emptyList()
    val overviewStats = remember(sessions, subjects, targetHours, dayMeta, todos) {
        StudyTimeEngine.computeStudyStatistics(
            sessions = sessions,
            subjects = subjects,
            dailyTargetHours = targetHours,
            dayMeta = dayMeta,
            todos = todos,
        )
    }
    val mainDday = remember(userProfile?.ddays, userProfile?.mainDdayId) {
        StudyTimeEngine.pickMainDday(userProfile?.ddays ?: emptyList(), userProfile?.mainDdayId)
    }
    val level = calculateUserLevel(overviewStats.timeAllTime, overviewStats.totalSessions)
    val streak = overviewStats.currentStreak

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        EditorialCard(
            containerColor = palette.surface,
            contentPadding = PaddingValues(18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MonoLabel(text = "Study Overview")
                    EditorialPill(text = "Level $level", containerColor = palette.highlight)
                    EditorialPill(text = "${streak}d streak")
                    mainDday?.let { dday ->
                        val badge = StudyTimeEngine.formatDdayBadge(dday.targetDate).second
                        EditorialPill(text = "$badge · ${dday.title}", containerColor = palette.accentSoft)
                    }
                }

                val greeting = remember(firstName) {
                    StudyQuotes.timeOfDayGreeting(LocalTime.now().hour, firstName)
                }
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.headlineLarge,
                    color = palette.ink,
                )
                Text(
                    text = "\"${StudyQuotes.sessionQuote}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ClayButton(onClick = onOpenRoom, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.Groups, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = activeRoom?.name ?: "Rooms",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    EditorialOutlinedButton(onClick = onOpenTimer, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.Timer, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open Timer")
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Overview", "Deep Dive", "Habits").forEachIndexed { idx, lbl ->
                val active = tabIdx == idx
                Surface(
                    onClick = { tabIdx = idx },
                    shape = CircleShape,
                    color = if (active) palette.ink else palette.surface,
                    border = BorderStroke(1.dp, palette.line),
                ) {
                    Text(
                        text = lbl,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (active) palette.surface else palette.ink,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                    )
                }
            }
        }

        when (tabIdx) {
            0 -> OverviewStatsContent(
                stats = overviewStats,
                sessions = sessions,
                subjects = subjects,
                onOpenSubjects = onOpenSubjects,
                onOpenHistory = onOpenHistory,
            )
            1 -> YptInsightsContent(
                stats = overviewStats,
                subjects = subjects,
                onExportCsvReport = onExportCsvReport,
            )
            else -> HabitAnalyticsContent(habits = habits, logs = habitLogs)
        }
    }
}

@Composable
private fun OverviewStatsContent(
    stats: fenrir.build.data.model.StudyStatistics,
    sessions: List<StudySession>,
    subjects: List<Subject>,
    onOpenSubjects: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    val palette = FenrirTheme.palette
    val zone = remember { ZoneId.systemDefault() }
    val today = remember { LocalDate.now(zone) }
    val dayFmt = remember { DateTimeFormatter.ofPattern("EEE") }

    EditorialCard(containerColor = palette.surface) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            MonoLabel(text = "Focus Today")
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = formatDurationShort(stats.timeToday),
                    style = TabularMonoStyle.copy(fontSize = 38.sp, fontWeight = FontWeight.Bold),
                    color = palette.ink,
                )
                EditorialPill(
                    text = "${if (stats.dailyComparisonPct >= 0) "+" else "-"}${abs(stats.dailyComparisonPct.roundToInt())}% vs yest (${formatDurationShort(stats.timeYesterday)})",
                    containerColor = palette.highlight,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MiniMetric("This Week", formatDurationShort(stats.timeThisWeek), Modifier.weight(1f))
                MiniMetric("This Month", formatDurationShort(stats.timeThisMonth), Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MiniMetric("Daily Goal", "${stats.goalProgressPct.roundToInt()}%", Modifier.weight(1f))
                MiniMetric("Best Streak", "${stats.bestStreak}d", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MiniMetric("Daily Avg", formatDurationShort(stats.avgExclDayOffSeconds), Modifier.weight(1f))
                MiniMetric("Focus Quality", "${stats.focusEfficiencyPct}%", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MiniMetric("Longest Focus", formatDurationShort(stats.maxContinuousSeconds), Modifier.weight(1f))
                MiniMetric("All-Time", formatDurationShort(stats.timeAllTime), Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MiniMetric(
                    "Study Window",
                    "${StudyTimeEngine.formatMinuteOfDay(stats.avgStartMinuteOfDay)}–${StudyTimeEngine.formatMinuteOfDay(stats.avgFinishMinuteOfDay)}",
                    Modifier.weight(1f),
                )
                MiniMetric("Today Tasks", "${stats.todayTodoCompleted}/${stats.todayTodoTotal}", Modifier.weight(1f))
            }
        }
    }

    EditorialCard(containerColor = palette.surface) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Last 7 Days", style = MaterialTheme.typography.titleLarge, color = palette.ink)
                    Text("Today highlighted in clay", style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                }
                EditorialPill(text = formatDurationShort(stats.timeThisWeek))
            }

            val maxDaySec = max(60, stats.dayBars.maxOfOrNull { it.second } ?: 60)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            ) {
                val count = stats.dayBars.size
                val slotW = size.width / count
                val barW = slotW * 0.54f
                stats.dayBars.forEachIndexed { idx, (date, sec) ->
                    val ratio = (sec.toFloat() / maxDaySec.toFloat()).coerceIn(0.06f, 1f)
                    val h = size.height * ratio
                    val left = idx * slotW + (slotW - barW) / 2f
                    val top = size.height - h
                    val fill = if (date == today) palette.accent else palette.surfaceMuted
                    drawRoundRect(
                        color = fill,
                        topLeft = Offset(left, top),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(12f, 12f),
                    )
                    drawRoundRect(
                        color = palette.line,
                        topLeft = Offset(left, top),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(12f, 12f),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                stats.dayBars.forEach { (date, _) ->
                    Text(
                        text = date.format(dayFmt),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (date == today) palette.ink else palette.inkMuted,
                    )
                }
            }
        }
    }

    EditorialCard(containerColor = palette.surface) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Subject Balance", style = MaterialTheme.typography.titleLarge, color = palette.ink)
                TextButton(onClick = onOpenSubjects) { Text("Manage") }
            }
            val subTotals = stats.subjectTotals

            val maxSub = max(1, subTotals.maxOfOrNull { it.totalSeconds } ?: 1)
            if (subTotals.isEmpty()) {
                Text("Add subjects to track subject time.", style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            } else {
                subTotals.forEach { item ->
                    val sub = item.subject
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.size(9.dp).clip(CircleShape).background(parseHexColor(sub.color)))
                                Text("${sub.name} (${item.sessionCount})", style = MaterialTheme.typography.bodyMedium, color = palette.ink)
                            }
                            Text(formatDurationShort(item.totalSeconds), style = TabularMonoStyle.copy(fontSize = 13.sp), color = palette.ink)
                        }
                        EditorialProgressBar(
                            progress = item.totalSeconds.toFloat() / maxSub.toFloat(),
                            fillColor = parseHexColor(sub.color),
                            height = 8.dp,
                        )
                    }
                }
            }

            val neglected = stats.neglectedSubjectNames
            if (neglected.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.accentSoft,
                    border = BorderStroke(1.dp, palette.line),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.WarningAmber, null, tint = palette.ink, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Needs attention: ${neglected.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.ink,
                        )
                    }
                }
            }
        }
    }

    EditorialCard(containerColor = palette.surface) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("24-Hour Rhythm", style = MaterialTheme.typography.titleLarge, color = palette.ink)
                    Text("Gold cap = >=50% habit band", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                }
                EditorialPill(text = "Peak ${"%02d:00".format(stats.peakHour)}", containerColor = palette.highlight)
            }
            val maxHour = max(1, stats.hourBuckets.max())
            Row(
                modifier = Modifier.fillMaxWidth().height(90.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                stats.hourBuckets.forEachIndexed { hr, sec ->
                    val frac = if (sec > 0) (sec.toFloat() / maxHour.toFloat()).coerceIn(0.12f, 1f) else 0.06f
                    val isHabit = hr < stats.habitHourBand.size && stats.habitHourBand[hr]
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height((90f * frac).dp)
                            .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                            .background(
                                when {
                                    sec > 0 && hr == stats.peakHour -> palette.accent
                                    sec > 0 && isHabit -> palette.highlight
                                    sec > 0 -> palette.accentSoft
                                    else -> palette.surfaceMuted
                                }
                            )
                            .border(
                                width = if (isHabit) 1.dp else 0.5.dp,
                                color = if (isHabit) palette.line else palette.line.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp),
                            )
                    )
                }
            }
        }
    }

    EditorialCard(containerColor = palette.surface) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Recent Sessions", style = MaterialTheme.typography.titleLarge, color = palette.ink)
                TextButton(onClick = onOpenHistory) { Text("All History") }
            }
            if (sessions.isEmpty()) {
                Text("No recorded sessions yet.", style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            } else {
                sessions.take(5).forEachIndexed { idx, sess ->
                    if (idx > 0) HairlineDivider()
                    val sub = subjects.firstOrNull { it.id == sess.subjectId }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(parseHexColor(sub?.color)))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sub?.name ?: "General Study", style = MaterialTheme.typography.bodyMedium, color = palette.ink)
                            Text(sess.startTime.take(16).replace("T", " "), style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                        }
                        EditorialPill(text = formatDurationShort(sess.duration))
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitAnalyticsContent(habits: List<Habit>, logs: List<HabitLog>) {
    val palette = FenrirTheme.palette
    val today = remember { LocalDate.now() }

    val (todayDone, todayTotal, rates14) = remember(habits, logs) {
        val scheduledFor = { d: LocalDate ->
            val dow = d.dayOfWeek.value % 7
            habits.filter { it.frequencyType == "daily" || dow in it.weekDays }
        }
        val tKey = today.toString()
        val tSched = scheduledFor(today)
        val tDone = tSched.count { h -> logs.any { it.habitId == h.id && it.date == tKey && it.status == "completed" } }

        val r14 = (13 downTo 0).map { off ->
            val d = today.minusDays(off.toLong())
            val dk = d.toString()
            val sc = scheduledFor(d)
            if (sc.isEmpty()) 0f
            else sc.count { h -> logs.any { it.habitId == h.id && it.date == dk && it.status == "completed" } }.toFloat() / sc.size.toFloat()
        }
        Triple(tDone, tSched.size, r14)
    }

    val todayPct = if (todayTotal > 0) ((todayDone.toFloat() / todayTotal) * 100f).roundToInt() else 0
    val weeklyAvg = (rates14.takeLast(7).average() * 100.0).let { if (it.isNaN()) 0 else it.roundToInt() }

    EditorialCard(containerColor = palette.surface) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            MonoLabel(text = "Habit Summary")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MiniMetric("Today Rate", "$todayPct%", Modifier.weight(1f))
                MiniMetric("7d Average", "$weeklyAvg%", Modifier.weight(1f))
                MiniMetric("Completed", "$todayDone/$todayTotal", Modifier.weight(1f))
            }

            MonoLabel(text = "14-Day Completion Trend")
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .padding(vertical = 8.dp)
            ) {
                val path = Path()
                val stepX = if (rates14.size > 1) size.width / (rates14.size - 1) else size.width
                rates14.forEachIndexed { idx, r ->
                    val x = idx * stepX
                    val y = size.height * (1f - r.coerceIn(0f, 1f))
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    drawCircle(
                        color = palette.accent,
                        radius = 4.dp.toPx(),
                        center = Offset(x, y),
                    )
                }
                drawPath(path, color = palette.ink, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
            }
        }
    }
}

@Composable
private fun MiniMetric(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = FenrirTheme.palette
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = palette.surfaceSoft,
        border = BorderStroke(1.dp, palette.line.copy(alpha = 0.2f)),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            MonoLabel(text = label)
            Spacer(Modifier.height(4.dp))
            Text(value, style = TabularMonoStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold), color = palette.ink)
        }
    }
}
