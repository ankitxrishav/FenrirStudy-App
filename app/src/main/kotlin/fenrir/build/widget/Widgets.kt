package fenrir.build.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import fenrir.build.FenrirApplication
import fenrir.build.MainActivity
import fenrir.build.data.model.formatDurationShort
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

private val WidgetSurface = ColorProvider(Color(0xFFFFF9EF))
private val WidgetSoft = ColorProvider(Color(0xFFF2E8D8))
private val WidgetInk = ColorProvider(Color(0xFF171513))
private val WidgetMuted = ColorProvider(Color(0xFF625B52))
private val WidgetClay = ColorProvider(Color(0xFFF36B32))
private val WidgetHighlight = ColorProvider(Color(0xFFF1EE91))

class TodayTimeWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = (context.applicationContext as FenrirApplication).prefsRepo.prefsFlow.first()
        provideContent {
            val pct = ((prefs.widgetTodaySeconds / (prefs.widgetTargetHours * 3600.0)) * 100.0)
                .coerceIn(0.0, 100.0).roundToInt()

            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(WidgetSurface)
                    .cornerRadius(20.dp)
                    .clickable(
                        actionStartActivity(
                            Intent(context, MainActivity::class.java).apply {
                                putExtra(MainActivity.EXTRA_OPEN_TAB, "timer")
                            }
                        )
                    )
                    .padding(14.dp),
            ) {
                Column(modifier = GlanceModifier.fillMaxSize()) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "FOCUS TODAY",
                            style = TextStyle(
                                color = WidgetMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                        Spacer(modifier = GlanceModifier.defaultWeight())
                        Box(
                            modifier = GlanceModifier
                                .background(WidgetHighlight)
                                .cornerRadius(12.dp)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "${prefs.widgetStreakDays}d streak",
                                style = TextStyle(
                                    color = WidgetInk,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        }
                    }

                    Spacer(modifier = GlanceModifier.height(8.dp))

                    Text(
                        text = formatDurationShort(prefs.widgetTodaySeconds),
                        style = TextStyle(
                            color = WidgetInk,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )

                    Spacer(modifier = GlanceModifier.defaultWeight())

                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .background(WidgetClay)
                                .cornerRadius(14.dp)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = if (prefs.activeStudyRunning) "Studying now" else "Start Focus",
                                style = TextStyle(
                                    color = WidgetInk,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        }
                        Spacer(modifier = GlanceModifier.defaultWeight())
                        Text(
                            text = "$pct% goal",
                            style = TextStyle(color = WidgetMuted, fontSize = 11.sp),
                        )
                    }
                }
            }
        }
    }
}

class TodayTimeWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayTimeWidget()
}

class RoutineTodoWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = (context.applicationContext as FenrirApplication).prefsRepo.prefsFlow.first()
        val lines = prefs.widgetHabitsLines.split("\n").filter { it.isNotBlank() }

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(WidgetSurface)
                    .cornerRadius(20.dp)
                    .clickable(
                        actionStartActivity(
                            Intent(context, MainActivity::class.java).apply {
                                putExtra(MainActivity.EXTRA_OPEN_TAB, "routine")
                            }
                        )
                    )
                    .padding(14.dp),
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "DAILY ROUTINE",
                        style = TextStyle(
                            color = WidgetMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    Box(
                        modifier = GlanceModifier
                            .background(WidgetSoft)
                            .cornerRadius(12.dp)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "${prefs.widgetHabitsDone}/${prefs.widgetHabitsTotal}",
                            style = TextStyle(
                                color = WidgetInk,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }
                }

                Spacer(modifier = GlanceModifier.height(8.dp))

                if (lines.isEmpty()) {
                    Text(
                        text = "Tap to open your habit checklist",
                        style = TextStyle(color = WidgetMuted, fontSize = 12.sp),
                    )
                } else {
                    lines.take(3).forEach { line ->
                        Text(
                            text = line,
                            maxLines = 1,
                            style = TextStyle(color = WidgetInk, fontSize = 12.sp),
                            modifier = GlanceModifier.padding(vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

class RoutineTodoWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RoutineTodoWidget()
}

class StudyMembersWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = (context.applicationContext as FenrirApplication).prefsRepo.prefsFlow.first()
        val memberLines = prefs.widgetRoomMembersLines.split("\n").filter { it.isNotBlank() }

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(WidgetSurface)
                    .cornerRadius(20.dp)
                    .clickable(
                        actionStartActivity(
                            Intent(context, MainActivity::class.java).apply {
                                putExtra(MainActivity.EXTRA_OPEN_TAB, "room")
                            }
                        )
                    )
                    .padding(14.dp),
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = prefs.widgetRoomName.ifBlank { "STUDY ROOM" },
                        maxLines = 1,
                        style = TextStyle(
                            color = WidgetInk,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Box(
                        modifier = GlanceModifier
                            .background(WidgetHighlight)
                            .cornerRadius(10.dp)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "${prefs.widgetRoomOnlineCount} studying",
                            style = TextStyle(
                                color = WidgetInk,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }
                }

                Spacer(modifier = GlanceModifier.height(8.dp))

                if (memberLines.isEmpty()) {
                    Text(
                        text = "Open a study room to see live peers",
                        style = TextStyle(color = WidgetMuted, fontSize = 12.sp),
                    )
                } else {
                    memberLines.take(3).forEach { line ->
                        Text(
                            text = line,
                            maxLines = 1,
                            style = TextStyle(color = WidgetInk, fontSize = 12.sp),
                            modifier = GlanceModifier.padding(vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

class StudyMembersWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = StudyMembersWidget()
}

object WidgetUpdater {
    suspend fun updateAll(context: Context) {
        val manager = GlanceAppWidgetManager(context)
        runCatching {
            manager.getGlanceIds(TodayTimeWidget::class.java).forEach {
                TodayTimeWidget().update(context, it)
            }
        }
        runCatching {
            manager.getGlanceIds(RoutineTodoWidget::class.java).forEach {
                RoutineTodoWidget().update(context, it)
            }
        }
        runCatching {
            manager.getGlanceIds(StudyMembersWidget::class.java).forEach {
                StudyMembersWidget().update(context, it)
            }
        }
    }
}
