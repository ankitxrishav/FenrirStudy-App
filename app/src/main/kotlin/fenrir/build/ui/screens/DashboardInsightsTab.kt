package fenrir.build.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fenrir.build.data.model.StudyStatistics
import fenrir.build.data.model.StudyTimeEngine
import fenrir.build.data.model.Subject
import fenrir.build.data.model.formatDurationShort
import fenrir.build.ui.theme.EditorialCard
import fenrir.build.ui.theme.EditorialOutlinedButton
import fenrir.build.ui.theme.EditorialPill
import fenrir.build.ui.theme.EditorialProgressBar
import fenrir.build.ui.theme.FenrirTheme
import fenrir.build.ui.theme.MonoLabel
import fenrir.build.ui.theme.TabularMonoStyle
import fenrir.build.ui.theme.parseHexColor
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YptInsightsContent(
    stats: StudyStatistics,
    subjects: List<Subject>,
    onExportCsvReport: () -> Unit,
) {
    val palette = FenrirTheme.palette
    var compareIdx by remember { mutableIntStateOf(0) }
    var stackedIdx by remember { mutableIntStateOf(0) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        EditorialCard(containerColor = palette.surface, contentPadding = PaddingValues(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    MonoLabel(text = "Deep Analytics")
                    Text(
                        text = "Your Study Patterns at a Glance",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                }
                EditorialOutlinedButton(
                    onClick = onExportCsvReport,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Outlined.Download, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("CSV", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            InsightKpiCard(
                label = "Daily Avg (Active)",
                value = formatDurationShort(stats.avgExclDayOffSeconds),
                sub = "All days: ${formatDurationShort(stats.avgInclDayOffSeconds)}",
                modifier = Modifier.weight(1f),
            )
            InsightKpiCard(
                label = "30d Consistency",
                value = "${stats.attendanceRate30d}%",
                sub = "${stats.studiedDays30d}d active · ${stats.dayOffCount30d} rest",
                modifier = Modifier.weight(1f),
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            InsightKpiCard(
                label = "Focus vs Break",
                value = "${stats.focusEfficiencyPct}%",
                sub = "Avg break ${formatDurationShort(stats.avgBreakPerStudiedDaySeconds)}",
                modifier = Modifier.weight(1f),
            )
            InsightKpiCard(
                label = "Avg Focus Block",
                value = formatDurationShort(stats.avgContinuousSeconds),
                sub = "Longest ${formatDurationShort(stats.maxContinuousSeconds)}",
                modifier = Modifier.weight(1f),
            )
        }

        EditorialCard(containerColor = palette.surface) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MonoLabel(text = "Period Comparison")
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("Day", "Week", "Month").forEachIndexed { idx, label ->
                            val active = compareIdx == idx
                            Surface(
                                onClick = { compareIdx = idx },
                                shape = CircleShape,
                                color = if (active) palette.ink else palette.surfaceSoft,
                                border = BorderStroke(1.dp, if (active) palette.line else palette.lineSubtle),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) palette.surface else palette.ink,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }

                when (compareIdx) {
                    0 -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Column {
                                Text(
                                    text = formatDurationShort(stats.timeToday),
                                    style = TabularMonoStyle.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold),
                                    color = palette.ink,
                                )
                                Text(
                                    text = "vs Yesterday ${formatDurationShort(stats.timeYesterday)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted,
                                )
                            }
                            val pct = stats.dailyComparisonPct.roundToInt()
                            EditorialPill(
                                text = "${if (pct >= 0) "+" else "-"}${abs(pct)}%",
                                containerColor = palette.highlight,
                            )
                        }
                        val maxCum = max(60, max(stats.cumulativeTodayByHour[23], stats.cumulativeYesterdayByHour[23]))
                        Row(
                            modifier = Modifier.fillMaxWidth().height(92.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            for (hr in 0..23) {
                                val todayFrac = (stats.cumulativeTodayByHour[hr].toFloat() / maxCum.toFloat()).coerceIn(0f, 1f)
                                val yestFrac = (stats.cumulativeYesterdayByHour[hr].toFloat() / maxCum.toFloat()).coerceIn(0f, 1f)
                                Box(
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    contentAlignment = Alignment.BottomCenter,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height((92f * yestFrac).coerceAtLeast(2f).dp)
                                            .background(palette.surfaceMuted, RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.68f)
                                            .height((92f * todayFrac).coerceAtLeast(2f).dp)
                                            .background(palette.accent, RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                                    )
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            listOf("00:00", "06:00", "12:00", "18:00", "24:00").forEach { lbl ->
                                Text(lbl, style = TabularMonoStyle.copy(fontSize = 9.sp), color = palette.inkMuted)
                            }
                        }
                    }
                    1 -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Column {
                                Text(
                                    text = formatDurationShort(stats.timeThisWeek),
                                    style = TabularMonoStyle.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold),
                                    color = palette.ink,
                                )
                                Text(
                                    text = "vs Prev 7d ${formatDurationShort(stats.timePrevWeek)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted,
                                )
                            }
                            val pct = stats.momentumPct.roundToInt()
                            EditorialPill(
                                text = "${if (pct >= 0) "+" else "-"}${abs(pct)}%",
                                containerColor = palette.highlight,
                            )
                        }
                        val maxBar = max(
                            60,
                            stats.weekBarsMonSun.maxOfOrNull { max(it.thisWeekSec, it.lastWeekSec) } ?: 60,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().height(92.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            stats.weekBarsMonSun.forEach { bar ->
                                Column(
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom,
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f).fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        verticalAlignment = Alignment.Bottom,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight((bar.lastWeekSec.toFloat() / maxBar).coerceIn(0.05f, 1f))
                                                .background(palette.surfaceMuted, RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight((bar.thisWeekSec.toFloat() / maxBar).coerceIn(0.05f, 1f))
                                                .background(palette.accent, RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(bar.label, style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                                }
                            }
                        }
                    }
                    else -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Column {
                                Text(
                                    text = formatDurationShort(stats.timeThisMonth),
                                    style = TabularMonoStyle.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold),
                                    color = palette.ink,
                                )
                                Text(
                                    text = "vs Last Month ${formatDurationShort(stats.timePrevMonth)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted,
                                )
                            }
                            val pct = stats.monthDeltaPct.roundToInt()
                            EditorialPill(
                                text = "${if (pct >= 0) "+" else "-"}${abs(pct)}%",
                                containerColor = palette.highlight,
                            )
                        }
                        val maxM = max(60, max(stats.timeThisMonth, stats.timePrevMonth))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("This Month", style = MaterialTheme.typography.bodySmall, color = palette.ink)
                                    Text(formatDurationShort(stats.timeThisMonth), style = TabularMonoStyle.copy(fontSize = 12.sp), color = palette.ink)
                                }
                                EditorialProgressBar(stats.timeThisMonth.toFloat() / maxM, fillColor = palette.accent, height = 10.dp)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Last Month", style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                                    Text(formatDurationShort(stats.timePrevMonth), style = TabularMonoStyle.copy(fontSize = 12.sp), color = palette.inkMuted)
                                }
                                EditorialProgressBar(stats.timePrevMonth.toFloat() / maxM, fillColor = palette.inkMuted, height = 10.dp)
                            }
                        }
                    }
                }
            }
        }

        EditorialCard(containerColor = palette.surface) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MonoLabel(text = "Study Window & Rest Balance (30d)")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    InsightKpiCard(
                        label = "Avg Start",
                        value = StudyTimeEngine.formatMinuteOfDay(stats.avgStartMinuteOfDay),
                        sub = "First focus block",
                        modifier = Modifier.weight(1f),
                    )
                    InsightKpiCard(
                        label = "Avg Finish",
                        value = StudyTimeEngine.formatMinuteOfDay(stats.avgFinishMinuteOfDay),
                        sub = "Closing clock",
                        modifier = Modifier.weight(1f),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Focus vs Rest Split", style = MaterialTheme.typography.bodySmall, color = palette.ink, fontWeight = FontWeight.Medium)
                        Text("${stats.focusEfficiencyPct}% Focus", style = TabularMonoStyle.copy(fontSize = 12.sp), color = palette.ink)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(CircleShape)
                            .border(1.dp, palette.line.copy(alpha = 0.35f), CircleShape),
                    ) {
                        val focusW = stats.focusEfficiencyPct.coerceIn(0, 100)
                        if (focusW > 0) {
                            Box(Modifier.weight(focusW.toFloat()).fillMaxHeight().background(palette.accent))
                        }
                        if (100 - focusW > 0) {
                            Box(Modifier.weight((100 - focusW).toFloat()).fillMaxHeight().background(palette.highlight))
                        }
                    }
                }

                if (stats.breaksByTag.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        stats.breaksByTag.take(6).forEach { bt ->
                            EditorialPill(
                                text = "${bt.tag}: ${formatDurationShort(bt.seconds)}",
                                containerColor = palette.surfaceSoft,
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Pause gaps and break tags from History appear here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkMuted,
                    )
                }
            }
        }

        EditorialCard(containerColor = palette.surface) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MonoLabel(text = "20-Min Continuous Focus Histogram")
                val maxHist = max(1, stats.focusHistogram.maxOfOrNull { it.count } ?: 1)
                Row(
                    modifier = Modifier.fillMaxWidth().height(110.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    stats.focusHistogram.forEach { b ->
                        val frac = if (b.count > 0) (b.count.toFloat() / maxHist).coerceIn(0.14f, 1f) else 0.06f
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                        ) {
                            if (b.count > 0) {
                                Text(b.count.toString(), style = TabularMonoStyle.copy(fontSize = 10.sp), color = palette.ink)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((74f * frac).dp)
                                    .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                    .background(if (b.count > 0) palette.accent else palette.surfaceMuted)
                                    .border(0.75.dp, palette.line.copy(alpha = 0.35f), RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = b.label.replace("0–", "").replace("+", "+"),
                                style = TabularMonoStyle.copy(fontSize = 8.sp),
                                color = palette.inkMuted,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        EditorialCard(containerColor = palette.surface) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MonoLabel(text = "Weekday Avg & Study Window (30d)")
                val maxWk = max(60, stats.weekdayProfile.maxOfOrNull { it.avgSeconds } ?: 60)
                stats.weekdayProfile.forEach { wp ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(wp.day, style = TabularMonoStyle.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp), color = palette.ink)
                                Text(
                                    text = if (wp.avgStartMinute != null) {
                                        "${StudyTimeEngine.formatMinuteOfDay(wp.avgStartMinute)}–${StudyTimeEngine.formatMinuteOfDay(wp.avgFinishMinute)}"
                                    } else "No study",
                                    style = TabularMonoStyle.copy(fontSize = 11.sp),
                                    color = palette.inkMuted,
                                )
                            }
                            Text(formatDurationShort(wp.avgSeconds), style = TabularMonoStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold), color = palette.ink)
                        }
                        EditorialProgressBar(
                            progress = if (wp.avgSeconds > 0) wp.avgSeconds.toFloat() / maxWk else 0f,
                            fillColor = palette.accent,
                            height = 6.dp,
                        )
                    }
                }
            }
        }

        EditorialCard(containerColor = palette.surface) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MonoLabel(text = "Stacked Subject Trend")
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("14d", "6m").forEachIndexed { idx, lbl ->
                            val active = stackedIdx == idx
                            Surface(
                                onClick = { stackedIdx = idx },
                                shape = CircleShape,
                                color = if (active) palette.ink else palette.surfaceSoft,
                                border = BorderStroke(1.dp, if (active) palette.line else palette.lineSubtle),
                            ) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) palette.surface else palette.ink,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
                val series = if (stackedIdx == 0) stats.stackedDaily14 else stats.stackedMonthly6
                val maxStacked = max(60, series.maxOfOrNull { it.totalSeconds } ?: 60)
                Row(
                    modifier = Modifier.fillMaxWidth().height(110.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    series.forEach { pt ->
                        val totalFrac = if (pt.totalSeconds > 0) (pt.totalSeconds.toFloat() / maxStacked).coerceIn(0.10f, 1f) else 0.04f
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((84f * totalFrac).dp)
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(palette.surfaceSoft)
                                    .border(0.75.dp, palette.line.copy(alpha = 0.3f), RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)),
                                verticalArrangement = Arrangement.Bottom,
                            ) {
                                pt.segments.reversed().forEach { seg ->
                                    val segFrac = if (pt.totalSeconds > 0) seg.seconds.toFloat() / pt.totalSeconds else 0f
                                    if (segFrac > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(segFrac.coerceAtLeast(0.05f))
                                                .background(parseHexColor(seg.color))
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = if (stackedIdx == 0) pt.label.substringAfter(" ") else pt.label,
                                style = TabularMonoStyle.copy(fontSize = 8.sp),
                                color = palette.inkMuted,
                                maxLines = 1,
                            )
                        }
                    }
                }
                val activeSubs = subjects.filter { !it.archived }
                if (activeSubs.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        activeSubs.forEach { sub ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(parseHexColor(sub.color)))
                                Text(sub.name, style = MaterialTheme.typography.labelSmall, color = palette.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        EditorialCard(containerColor = palette.surface) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MonoLabel(text = "4-Month Milestones (120 Days)")
                stats.thresholdRates120d.forEach { item ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${item.label} days", style = TabularMonoStyle.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp), color = palette.ink)
                            Text(
                                text = "${item.dayCount}d · ${item.shareOfStudiedPct}% studied (${item.shareOf120Pct}%)",
                                style = TabularMonoStyle.copy(fontSize = 11.sp),
                                color = palette.inkMuted,
                            )
                        }
                        EditorialProgressBar(item.shareOfStudiedPct / 100f, fillColor = palette.accent, height = 7.dp)
                    }
                }
            }
        }

        EditorialCard(containerColor = palette.surface) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MonoLabel(text = "What Your Big Days Have in Common")
                stats.bigDayTraits.forEach { tr ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(tr.label, style = MaterialTheme.typography.bodySmall, color = palette.ink)
                            Text(
                                text = "${tr.bigDayPct}% vs ${tr.otherDayPct}%",
                                style = TabularMonoStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                color = palette.ink,
                            )
                        }
                        EditorialProgressBar(tr.bigDayPct / 100f, fillColor = palette.success, height = 7.dp)
                    }
                }
            }
        }

        EditorialCard(containerColor = palette.surface) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MonoLabel(text = "Quarterly Matrix (120 Days)")
                val columns = stats.quarterly120Days.chunked(7)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    columns.forEach { col ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            col.forEach { cell ->
                                val bg = when {
                                    cell.isDayOff && cell.seconds == 0 -> palette.highlight
                                    cell.level == 0 -> palette.surfaceMuted
                                    cell.level == 1 -> palette.accentSoft.copy(alpha = 0.6f)
                                    cell.level == 2 -> palette.accentSoft
                                    cell.level == 3 -> palette.accent.copy(alpha = 0.7f)
                                    else -> palette.accent
                                }
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(bg)
                                        .border(0.5.dp, palette.line.copy(alpha = 0.2f), RoundedCornerShape(3.dp))
                                )
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Less → More focus", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(palette.highlight).border(0.5.dp, palette.line.copy(alpha = 0.4f), RoundedCornerShape(2.dp)))
                        Text("Day Off", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightKpiCard(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier,
) {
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
            Text(sub, style = MaterialTheme.typography.labelSmall, color = palette.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
