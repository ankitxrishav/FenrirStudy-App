package fenrir.build.ui.screens

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PhonelinkLock
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import fenrir.build.blocker.FocusGuardManager
import fenrir.build.blocker.InstalledAppInfo
import fenrir.build.data.model.DayMetaRecord
import fenrir.build.data.model.DdayItem
import fenrir.build.data.model.StartPagePreference
import fenrir.build.data.model.StudySession
import fenrir.build.data.model.StudyTimeEngine
import fenrir.build.data.model.Subject
import fenrir.build.data.model.TimerFaceStyle
import fenrir.build.data.model.UserProfile
import fenrir.build.data.model.UserSettings
import fenrir.build.data.model.formatDurationShort
import fenrir.build.data.prefs.LocalAppPrefs
import fenrir.build.ui.SecondaryRoute
import fenrir.build.ui.theme.ClayButton
import fenrir.build.ui.theme.EditorialCard
import fenrir.build.ui.theme.EditorialOutlinedButton
import fenrir.build.ui.theme.EditorialPill
import fenrir.build.ui.theme.EditorialProgressBar
import fenrir.build.ui.theme.FenrirTheme
import fenrir.build.ui.theme.HairlineDivider
import fenrir.build.ui.theme.MonoLabel
import fenrir.build.ui.theme.SectionHeader
import fenrir.build.ui.theme.TabularMonoStyle
import fenrir.build.ui.theme.parseHexColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun MoreHubScreen(
    userProfile: UserProfile?,
    level: Int,
    prefs: LocalAppPrefs,
    subjectsCount: Int,
    sessionsCount: Int,
    onNavigate: (SecondaryRoute) -> Unit,
    onSignOut: () -> Unit,
) {
    val palette = FenrirTheme.palette
    val name = userProfile?.displayName?.ifBlank { "Student" } ?: "Student"

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SectionHeader(eyebrow = "Workspace", title = "More Tools")

        EditorialCard(containerColor = palette.surfaceSoft) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                        .border(1.dp, palette.line, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = name.take(1).uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleMedium, color = palette.ink, fontWeight = FontWeight.Bold)
                    Text(
                        text = userProfile?.email ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                EditorialPill(
                    text = "Lv.$level",
                    containerColor = palette.highlight,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EditorialPill(text = "${userProfile?.streak ?: 0}d streak")
                EditorialPill(text = "${formatDurationShort(userProfile?.allTimeSeconds ?: 0)} total")
            }
        }

        val items = listOf(
            MoreDestination(
                route = SecondaryRoute.FOCUS_GUARD,
                title = "Focus Guard & Allowed Apps",
                subtitle = if (prefs.focusGuardEnabled) {
                    "Active · ${prefs.allowedPackages.size} apps allowed"
                } else {
                    "Block distracting apps while studying"
                },
                icon = Icons.Outlined.PhonelinkLock,
                badge = if (prefs.focusGuardEnabled) "ACTIVE" else "OFF",
            ),
            MoreDestination(
                route = SecondaryRoute.SUBJECTS,
                title = "Subjects",
                subtitle = "Manage active and archived topics",
                icon = Icons.Outlined.Book,
                badge = "$subjectsCount",
            ),
            MoreDestination(
                route = SecondaryRoute.GOALS,
                title = "Daily Study Goals",
                subtitle = "Target ${userProfile?.settings?.studyTargetHours ?: 2.0}h/day · Track streak",
                icon = Icons.Outlined.Flag,
                badge = null,
            ),
            MoreDestination(
                route = SecondaryRoute.HISTORY,
                title = "Study History",
                subtitle = "30-day activity map & session logs",
                icon = Icons.Outlined.History,
                badge = "$sessionsCount",
            ),
            MoreDestination(
                route = SecondaryRoute.SETTINGS,
                title = "Settings & Export",
                subtitle = "Pomodoro timings, alerts, faces, CSV/JSON",
                icon = Icons.Outlined.Settings,
                badge = null,
            ),
        )

        items.forEach { item ->
            EditorialCard(
                onClick = { onNavigate(item.route) },
                contentPadding = PaddingValues(16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surfaceSoft,
                        border = BorderStroke(1.dp, palette.line.copy(alpha = 0.25f)),
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = palette.ink,
                            modifier = Modifier.padding(10.dp).size(20.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium, color = palette.ink)
                        Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                    }
                    if (item.badge != null) {
                        EditorialPill(
                            text = item.badge,
                            containerColor = if (item.badge == "ACTIVE") palette.highlight else palette.surfaceSoft,
                        )
                    }
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = palette.inkMuted)
                }
            }
        }

        EditorialOutlinedButton(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth(),
            borderColor = palette.danger,
            contentColor = palette.danger,
        ) {
            Icon(Icons.AutoMirrored.Outlined.ExitToApp, null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Sign Out", fontWeight = FontWeight.SemiBold)
        }
    }
}

private data class MoreDestination(
    val route: SecondaryRoute,
    val title: String,
    val subtitle: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val badge: String?,
)

@Composable
fun FocusGuardScreen(
    focusGuardEnabled: Boolean,
    allowedPackages: Set<String>,
    onToggleGuard: (Boolean) -> Unit,
    onToggleAllowedApp: (String) -> Unit,
) {
    val palette = FenrirTheme.palette
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var usagePerm by remember { mutableStateOf(FocusGuardManager.hasUsageStatsPermission(context)) }
    var overlayPerm by remember { mutableStateOf(FocusGuardManager.hasOverlayPermission(context)) }
    var apps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var onlyAllowed by remember { mutableStateOf(false) }

    fun refreshPermissions() {
        usagePerm = FocusGuardManager.hasUsageStatsPermission(context)
        overlayPerm = FocusGuardManager.hasOverlayPermission(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshPermissions()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { FocusGuardManager.loadLaunchableApps(context) }
    }

    val filteredApps = remember(apps, query, onlyAllowed, allowedPackages) {
        apps.filter { app ->
            val matchQuery = query.isBlank() ||
                app.label.contains(query, ignoreCase = true) ||
                app.packageName.contains(query, ignoreCase = true)
            val matchAllowed = !onlyAllowed || app.packageName in allowedPackages
            matchQuery && matchAllowed
        }
    }

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        EditorialCard(
            containerColor = if (focusGuardEnabled) palette.accentSoft else palette.surface,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(Icons.Outlined.Shield, null, tint = palette.ink, modifier = Modifier.size(26.dp))
                Column(modifier = Modifier.weight(1f)) {
                    MonoLabel(text = "Android Focus Blocker")
                    Text(
                        text = if (focusGuardEnabled) "Focus Guard Armed" else "Focus Guard Off",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Blocks non-whitelisted apps only while your study timer is running.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkMuted,
                    )
                }
                Switch(
                    checked = focusGuardEnabled,
                    onCheckedChange = onToggleGuard,
                )
            }
        }

        MonoLabel(text = "Required Android Permissions")

        PermissionStatusCard(
            title = "Usage Access",
            description = "Detects foreground app launches reliably.",
            granted = usagePerm,
            onConfigure = { FocusGuardManager.openUsageAccessSettings(context) },
        )
        if (!usagePerm && FocusGuardManager.isRestrictedSettingsNeeded()) {
            EditorialCard(
                containerColor = palette.highlight,
                contentPadding = PaddingValues(14.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Usage Access grayed out or denied?",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.ink,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Android 13–15 restricts Usage Access for APKs installed outside Google Play:\n1. Tap Open App Info\n2. Tap the 3-dot menu (⋮) top-right → Allow restricted settings\n3. Return here and tap Grant Usage Access",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.ink,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EditorialOutlinedButton(
                            onClick = { FocusGuardManager.openAppInfoSettings(context) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text("1. Open App Info", style = MaterialTheme.typography.labelMedium)
                        }
                        ClayButton(
                            onClick = { FocusGuardManager.openUsageAccessSettings(context) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text("2. Usage Access", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        PermissionStatusCard(
            title = "Display Over Other Apps",
            description = "Shows Fenrir Focus Shield immediately when a distracting app opens during a session.",
            granted = overlayPerm,
            onConfigure = { FocusGuardManager.openOverlaySettings(context) },
        )

        HairlineDivider()

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                MonoLabel(text = "Whitelist")
                Text("Allowed Apps (${allowedPackages.size})", style = MaterialTheme.typography.titleLarge, color = palette.ink)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    onClick = { onlyAllowed = false },
                    shape = CircleShape,
                    color = if (!onlyAllowed) palette.highlight else palette.surfaceSoft,
                    border = BorderStroke(1.dp, palette.line.copy(alpha = 0.4f)),
                ) {
                    Text("All", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                }
                Surface(
                    onClick = { onlyAllowed = true },
                    shape = CircleShape,
                    color = if (onlyAllowed) palette.highlight else palette.surfaceSoft,
                    border = BorderStroke(1.dp, palette.line.copy(alpha = 0.4f)),
                ) {
                    Text("Allowed", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                }
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Search installed apps") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        filteredApps.forEach { app ->
            val allowed = app.packageName in allowedPackages
            EditorialCard(
                onClick = { onToggleAllowedApp(app.packageName) },
                containerColor = if (allowed) palette.surfaceSoft else palette.surface,
                contentPadding = PaddingValues(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.label, style = MaterialTheme.typography.titleSmall, color = palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = palette.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Switch(checked = allowed, onCheckedChange = { onToggleAllowedApp(app.packageName) })
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusCard(
    title: String,
    description: String,
    granted: Boolean,
    onConfigure: () -> Unit,
) {
    val palette = FenrirTheme.palette
    EditorialCard(contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = palette.ink, fontWeight = FontWeight.Bold)
                    EditorialPill(
                        text = if (granted) "GRANTED" else "NEEDED",
                        containerColor = if (granted) palette.success.copy(alpha = 0.2f) else palette.accentSoft,
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(description, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            }
            if (granted) {
                Icon(Icons.Outlined.CheckCircle, null, tint = palette.success)
            } else {
                EditorialOutlinedButton(onClick = onConfigure, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                    Text("Grant", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
fun SubjectsScreen(
    subjects: List<Subject>,
    sessions: List<StudySession>,
    onAddSubject: (String, String, String) -> Unit,
    onUpdateSubject: (String, String, String, String) -> Unit,
    onToggleArchive: (Subject) -> Unit,
    onDeleteSubject: (String) -> Unit,
) {
    val palette = FenrirTheme.palette
    var showArchived by remember { mutableStateOf(false) }
    var addOpen by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<Subject?>(null) }
    var deleteTarget by remember { mutableStateOf<Subject?>(null) }

    val activeSubs = subjects.filter { !it.archived }
    val archivedSubs = subjects.filter { it.archived }
    val visible = if (showArchived) archivedSubs else activeSubs
    val totalsBySubject = remember(sessions) {
        sessions.groupBy { it.subjectId }.mapValues { (_, list) ->
            Pair(list.sumOf { it.duration }, list.size)
        }
    }

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    onClick = { showArchived = false },
                    shape = CircleShape,
                    color = if (!showArchived) palette.highlight else palette.surfaceSoft,
                    border = BorderStroke(1.dp, palette.line.copy(alpha = 0.4f)),
                ) {
                    Text("Active (${activeSubs.size})", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                }
                Surface(
                    onClick = { showArchived = true },
                    shape = CircleShape,
                    color = if (showArchived) palette.highlight else palette.surfaceSoft,
                    border = BorderStroke(1.dp, palette.line.copy(alpha = 0.4f)),
                ) {
                    Text("Archived (${archivedSubs.size})", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                }
            }
            ClayButton(onClick = { addOpen = true }, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)) {
                Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp))
                Text(" New", fontWeight = FontWeight.SemiBold)
            }
        }

        if (visible.isEmpty()) {
            EditorialCard(containerColor = palette.surfaceSoft) {
                Text(
                    text = if (showArchived) "No archived subjects." else "Add your first subject to begin tracking.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                )
            }
        } else {
            visible.forEach { sub ->
                val stats = totalsBySubject[sub.id] ?: Pair(0, 0)
                EditorialCard(contentPadding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(sub.color))
                                .border(1.dp, palette.line, CircleShape)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sub.name, style = MaterialTheme.typography.titleMedium, color = palette.ink, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${formatDurationShort(stats.first)} · ${stats.second} sessions · ${sub.priority.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkMuted,
                            )
                        }
                        Surface(
                            onClick = { editTarget = sub },
                            shape = CircleShape,
                            color = palette.surfaceSoft,
                        ) {
                            Icon(Icons.Outlined.Edit, "Edit", tint = palette.inkMuted, modifier = Modifier.padding(8.dp).size(16.dp))
                        }
                        Surface(
                            onClick = { onToggleArchive(sub) },
                            shape = CircleShape,
                            color = palette.surfaceSoft,
                        ) {
                            Icon(
                                imageVector = if (sub.archived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                contentDescription = "Archive toggle",
                                tint = palette.ink,
                                modifier = Modifier.padding(8.dp).size(16.dp),
                            )
                        }
                        Surface(
                            onClick = { deleteTarget = sub },
                            shape = CircleShape,
                            color = palette.surfaceSoft,
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, "Delete", tint = palette.danger, modifier = Modifier.padding(8.dp).size(16.dp))
                        }
                    }
                }
            }
        }
    }

    if (addOpen) {
        SubjectEditorDialog(
            title = "Add Subject",
            initialName = "",
            initialColor = "#F36B32",
            initialPriority = "medium",
            showPriority = true,
            onDismiss = { addOpen = false },
            onSave = { n, c, p ->
                addOpen = false
                onAddSubject(n, c, p)
            },
        )
    }

    editTarget?.let { target ->
        SubjectEditorDialog(
            title = "Edit Subject",
            initialName = target.name,
            initialColor = target.color,
            initialPriority = target.priority,
            showPriority = true,
            onDismiss = { editTarget = null },
            onSave = { n, c, p ->
                editTarget = null
                onUpdateSubject(target.id, n, c, p)
            },
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete Subject?", fontWeight = FontWeight.Bold) },
            text = { Text("Deleting \"${target.name}\" also removes its study sessions across web and Android.") },
            confirmButton = {
                TextButton(onClick = {
                    val id = target.id
                    deleteTarget = null
                    onDeleteSubject(id)
                }) { Text("Delete", color = palette.danger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
fun GoalsScreen(
    userProfile: UserProfile?,
    sessions: List<StudySession> = emptyList(),
    onSaveDailyTarget: (Double) -> Unit,
    onAddDday: (String, String) -> Unit = { _, _ -> },
    onPinDday: (String) -> Unit = {},
    onDeleteDday: (String) -> Unit = {},
) {
    val palette = FenrirTheme.palette
    val savedTarget = (userProfile?.settings?.studyTargetHours ?: 2.0).coerceIn(1.0, 12.0)
    var sliderHours by remember(savedTarget) { mutableDoubleStateOf(savedTarget) }
    var ddayDialogOpen by remember { mutableStateOf(false) }

    val stats = remember(sessions, savedTarget, userProfile?.dayMeta) {
        StudyTimeEngine.computeStudyStatistics(
            sessions = sessions,
            subjects = emptyList(),
            dailyTargetHours = savedTarget,
            dayMeta = userProfile?.dayMeta ?: emptyMap(),
        )
    }
    val todaySec = if (sessions.isNotEmpty()) stats.timeToday else (userProfile?.todaySeconds ?: 0)
    val streakDays = if (sessions.isNotEmpty()) stats.currentStreak else (userProfile?.streak ?: 0)
    val bestStreakDays = stats.bestStreak
    val targetSec = (savedTarget * 3600.0).toInt().coerceAtLeast(1)
    val pct = (todaySec.toFloat() / targetSec.toFloat()).coerceIn(0f, 1f)
    val remaining = max(0, targetSec - todaySec)
    val ddays = userProfile?.ddays ?: emptyList()
    val mainDdayId = userProfile?.mainDdayId

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        EditorialCard(containerColor = palette.surface) {
            MonoLabel(text = "Today's Goal Progress")
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatDurationShort(todaySec),
                    style = TabularMonoStyle.copy(fontSize = 36.sp, fontWeight = FontWeight.Bold),
                    color = palette.ink,
                )
                EditorialPill(
                    text = "${(pct * 100).roundToInt()}% of ${savedTarget}h",
                    containerColor = if (pct >= 1f) palette.highlight else palette.surfaceSoft,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            EditorialProgressBar(
                progress = pct,
                height = 12.dp,
                fillColor = if (pct >= 1f) palette.success else palette.accent,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (remaining == 0) "Daily target reached." else "${formatDurationShort(remaining)} remaining today",
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkMuted,
            )
        }

        EditorialCard(containerColor = palette.surfaceSoft) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    MonoLabel(text = "Consistency Streak")
                    Text("$streakDays days active", style = MaterialTheme.typography.headlineSmall, color = palette.ink, fontWeight = FontWeight.Bold)
                }
                EditorialPill(
                    text = "Best ${max(streakDays, bestStreakDays)}d",
                    containerColor = palette.surface,
                )
            }
        }

        EditorialCard(containerColor = palette.surface) {
            MonoLabel(text = "Daily Study Target")
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${((sliderHours * 2).roundToInt() / 2.0)} hours / day",
                style = TabularMonoStyle.copy(fontSize = 28.sp, fontWeight = FontWeight.Bold),
                color = palette.ink,
            )
            Slider(
                value = sliderHours.toFloat(),
                onValueChange = { sliderHours = (it * 2).roundToInt() / 2.0 },
                valueRange = 1f..12f,
                steps = 21,
                colors = SliderDefaults.colors(
                    thumbColor = palette.accent,
                    activeTrackColor = palette.accent,
                    inactiveTrackColor = palette.surfaceMuted,
                ),
            )
            Text(
                text = "Synced directly to your Firebase profile and Android home-screen widget.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkMuted,
            )
            Spacer(modifier = Modifier.height(12.dp))
            ClayButton(
                onClick = { onSaveDailyTarget((sliderHours * 2).roundToInt() / 2.0) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Save Daily Target", fontWeight = FontWeight.SemiBold)
            }
        }

        EditorialCard(containerColor = palette.surface) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    MonoLabel(text = "Exam Countdowns")
                    Text("Exam D-Days", style = MaterialTheme.typography.titleLarge, color = palette.ink)
                }
                EditorialOutlinedButton(
                    onClick = { ddayDialogOpen = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp))
                    Text(" Add D-Day", style = MaterialTheme.typography.labelMedium)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (ddays.isEmpty()) {
                Text(
                    text = "Pin exam or milestone dates to show live countdown badges across Timer and Study Rooms.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ddays.forEach { dday ->
                        val isPinned = mainDdayId == dday.id || (mainDdayId.isNullOrBlank() && ddays.firstOrNull()?.id == dday.id)
                        val badge = StudyTimeEngine.formatDdayBadge(dday.targetDate).second
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isPinned) palette.highlight else palette.surfaceSoft,
                            border = BorderStroke(1.dp, if (isPinned) palette.line else palette.lineSubtle),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                EditorialPill(text = badge, containerColor = palette.surface)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(dday.title, style = MaterialTheme.typography.titleMedium, color = palette.ink, fontWeight = FontWeight.Bold)
                                    Text(dday.targetDate, style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                                }
                                Surface(
                                    onClick = { onPinDday(dday.id) },
                                    shape = CircleShape,
                                    color = palette.surface,
                                ) {
                                    Icon(
                                        Icons.Outlined.PushPin,
                                        "Pin main",
                                        tint = if (isPinned) palette.accent else palette.inkMuted,
                                        modifier = Modifier.padding(7.dp).size(16.dp),
                                    )
                                }
                                Surface(
                                    onClick = { onDeleteDday(dday.id) },
                                    shape = CircleShape,
                                    color = palette.surface,
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, "Delete", tint = palette.danger, modifier = Modifier.padding(7.dp).size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (ddayDialogOpen) {
        var title by remember { mutableStateOf("") }
        var targetDate by remember { mutableStateOf(java.time.LocalDate.now().plusDays(14).toString()) }
        AlertDialog(
            onDismissRequest = { ddayDialogOpen = false },
            title = { Text("Add Exam / D-Day", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Milestone Title") }, singleLine = true)
                    OutlinedTextField(value = targetDate, onValueChange = { targetDate = it }, label = { Text("Target Date (YYYY-MM-DD)") }, singleLine = true)
                }
            },
            confirmButton = {
                ClayButton(
                    onClick = {
                        if (title.isNotBlank() && targetDate.isNotBlank()) {
                            onAddDday(title.trim(), targetDate.trim())
                            ddayDialogOpen = false
                        }
                    },
                    enabled = title.isNotBlank() && targetDate.isNotBlank(),
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { ddayDialogOpen = false }) { Text("Cancel") } },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryScreen(
    sessions: List<StudySession>,
    subjects: List<Subject>,
    dayMeta: Map<String, DayMetaRecord> = emptyMap(),
    targetHours: Double = 2.0,
    ddays: List<DdayItem> = emptyList(),
    onToggleDayOff: (String, Boolean, String) -> Unit = { _, _, _ -> },
    onSaveDiary: (String, Int, String) -> Unit = { _, _, _ -> },
    onAddBreakLog: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    onAddManualSession: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    onExportCsv: () -> Unit = {},
) {
    val palette = FenrirTheme.palette
    val zone = remember { ZoneId.systemDefault() }
    val today = remember { LocalDate.now(zone) }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val monthTitleFmt = remember { DateTimeFormatter.ofPattern("MMMM yyyy") }
    val subjectById = remember(subjects) { subjects.associateBy { it.id } }

    val stats = remember(sessions, subjects, dayMeta, targetHours) {
        StudyTimeEngine.computeStudyStatistics(
            sessions = sessions,
            subjects = subjects,
            dailyTargetHours = targetHours,
            zone = zone,
            dayMeta = dayMeta,
        )
    }
    val groupedByDate = remember(stats) {
        stats.calendarByDate.toSortedMap(compareByDescending { it })
    }

    var calendarMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedDate by remember { mutableStateOf(today) }
    val expandedDates = remember { mutableStateMapOf(today.toString() to true) }
    val last30Days = stats.heatmap30Days

    var manualDialogOpen by remember { mutableStateOf(false) }
    var breakDialogOpen by remember { mutableStateOf(false) }
    val selectedDateKey = selectedDate.toString()
    val selMeta = dayMeta[selectedDateKey] ?: DayMetaRecord()
    var diaryRating by remember(selectedDateKey, selMeta.closingRating) { mutableIntStateOf(selMeta.closingRating) }
    var diaryNote by remember(selectedDateKey, selMeta.closingComment) { mutableStateOf(selMeta.closingComment) }
    val ddayDateSet = remember(ddays) { ddays.map { it.targetDate }.toSet() }

    val monthGridDays = remember(calendarMonth) {
        val firstOfMonth = calendarMonth.atDay(1)
        val lastOfMonth = calendarMonth.atEndOfMonth()
        val start = firstOfMonth.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val end = lastOfMonth.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
        generateSequence(start) { it.plusDays(1) }.takeWhile { !it.isAfter(end) }.toList()
    }

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        EditorialCard(containerColor = palette.surface) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(calendarMonth.atDay(1).format(monthTitleFmt), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.ink)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        onClick = { calendarMonth = calendarMonth.minusMonths(1) },
                        shape = CircleShape,
                        color = palette.surfaceSoft,
                        border = BorderStroke(1.dp, palette.line.copy(alpha = 0.35f)),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, "Prev month", tint = palette.ink, modifier = Modifier.padding(6.dp).size(18.dp))
                    }
                    Surface(
                        onClick = { calendarMonth = calendarMonth.plusMonths(1) },
                        shape = CircleShape,
                        color = palette.surfaceSoft,
                        border = BorderStroke(1.dp, palette.line.copy(alpha = 0.35f)),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, "Next month", tint = palette.ink, modifier = Modifier.padding(6.dp).size(18.dp))
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                    Text(d, style = MaterialTheme.typography.labelSmall, color = palette.inkMuted, modifier = Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                monthGridDays.chunked(7).forEach { week ->
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        week.forEach { d ->
                            val dk = d.toString()
                            val inMonth = YearMonth.from(d) == calendarMonth
                            val sec = groupedByDate[d]?.totalSeconds ?: 0
                            val isOff = dayMeta[dk]?.isDayOff == true
                            val hasDday = dk in ddayDateSet
                            val isSelected = d == selectedDate
                            val bg = when {
                                isOff && sec <= 0 -> palette.highlight
                                sec <= 0 -> palette.surfaceSoft
                                sec < 3600 -> palette.accentSoft
                                sec < 10800 -> palette.accent.copy(alpha = 0.65f)
                                else -> palette.accent
                            }
                            Surface(
                                onClick = {
                                    selectedDate = d
                                    expandedDates[dk] = true
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = if (inMonth) bg else bg.copy(alpha = 0.35f),
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else if (hasDday) 1.5.dp else 1.dp,
                                    color = if (isSelected) palette.ink else if (hasDday) palette.accent else palette.line.copy(alpha = 0.25f),
                                ),
                                modifier = Modifier.weight(1f).height(42.dp),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(2.dp),
                                ) {
                                    Text(
                                        text = d.dayOfMonth.toString(),
                                        style = TabularMonoStyle.copy(fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium),
                                        color = palette.ink,
                                    )
                                    if (sec > 0) {
                                        Text(
                                            text = "${sec / 60}m",
                                            style = TabularMonoStyle.copy(fontSize = 9.sp),
                                            color = palette.inkMuted,
                                        )
                                    } else if (isOff) {
                                        Text(
                                            text = "OFF",
                                            style = TabularMonoStyle.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                            color = palette.ink,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            val selRec = groupedByDate[selectedDate]
            Spacer(Modifier.height(10.dp))
            HairlineDivider()
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Selected · $selectedDate", style = MaterialTheme.typography.labelMedium, color = palette.inkMuted)
                Text(
                    text = formatDurationShort(selRec?.totalSeconds ?: 0),
                    style = TabularMonoStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    color = palette.ink,
                )
            }
        }

        EditorialCard(containerColor = palette.surface) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        MonoLabel(text = "24-Hour Timeline & Planner")
                        Text(selectedDateKey, style = MaterialTheme.typography.titleMedium, color = palette.ink, fontWeight = FontWeight.Bold)
                    }
                    Surface(
                        onClick = onExportCsv,
                        shape = CircleShape,
                        color = palette.surfaceSoft,
                        border = BorderStroke(1.dp, palette.line.copy(alpha = 0.4f)),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Outlined.Download, null, tint = palette.ink, modifier = Modifier.size(14.dp))
                            Text("CSV", style = MaterialTheme.typography.labelSmall, color = palette.ink)
                        }
                    }
                }

                val dayStartMs = selectedDate.atStartOfDay(zone).toInstant().toEpochMilli()
                val selSlices = stats.calendarByDate[selectedDate]?.slices ?: emptyList()
                val selBreaks = selMeta.breaks
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.surfaceSoft)
                        .border(1.dp, palette.line.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                ) {
                    selBreaks.forEach { brk ->
                        val bStart = StudyTimeEngine.parseIsoMillis(brk.startTime)
                        val bEnd = StudyTimeEngine.parseIsoMillis(brk.endTime)
                        val leftFrac = ((bStart - dayStartMs).toFloat() / 86_400_000f).coerceIn(0f, 1f)
                        val widthFrac = ((bEnd - bStart).toFloat() / 86_400_000f).coerceIn(0.01f, 1f - leftFrac)
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(leftFrac + widthFrac)
                                .padding(start = 0.dp),
                            contentAlignment = Alignment.CenterEnd,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth((widthFrac / (leftFrac + widthFrac).coerceAtLeast(0.01f)).coerceIn(0f, 1f))
                                    .background(palette.highlight)
                            )
                        }
                    }
                    selSlices.forEach { sl ->
                        val leftFrac = ((sl.sliceStartMs - dayStartMs).toFloat() / 86_400_000f).coerceIn(0f, 1f)
                        val widthFrac = ((sl.sliceEndMs - sl.sliceStartMs).toFloat() / 86_400_000f).coerceIn(0.015f, 1f - leftFrac)
                        val sub = subjectById[sl.session.subjectId]
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(leftFrac + widthFrac),
                            contentAlignment = Alignment.CenterEnd,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth((widthFrac / (leftFrac + widthFrac).coerceAtLeast(0.01f)).coerceIn(0f, 1f))
                                    .background(parseHexColor(sub?.color))
                            )
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf("00:00", "06:00", "12:00", "18:00", "24:00").forEach { lbl ->
                        Text(lbl, style = TabularMonoStyle.copy(fontSize = 9.sp), color = palette.inkMuted)
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ClayButton(
                        onClick = { manualDialogOpen = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Icon(Icons.Outlined.Add, null, modifier = Modifier.size(15.dp))
                        Text(" Study Block", style = MaterialTheme.typography.labelMedium)
                    }
                    EditorialOutlinedButton(
                        onClick = { breakDialogOpen = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Icon(Icons.Outlined.Coffee, null, modifier = Modifier.size(15.dp))
                        Text(" Break Tag", style = MaterialTheme.typography.labelMedium)
                    }
                    Surface(
                        onClick = { onToggleDayOff(selectedDateKey, !selMeta.isDayOff, if (selMeta.isDayOff) "" else "Rest Day") },
                        shape = CircleShape,
                        color = if (selMeta.isDayOff) palette.highlight else palette.surfaceSoft,
                        border = BorderStroke(1.dp, if (selMeta.isDayOff) palette.line else palette.lineSubtle),
                    ) {
                        Text(
                            text = if (selMeta.isDayOff) "Day Off Active" else "Set Day Off",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.ink,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }

                if (selBreaks.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        selBreaks.forEach { b ->
                            EditorialPill(
                                text = "${b.tag}: ${formatDurationShort(b.durationSeconds)}",
                                containerColor = palette.highlight.copy(alpha = 0.65f),
                            )
                        }
                    }
                }

                HairlineDivider()
                MonoLabel(text = "Daily Closing Diary")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    for (star in 1..5) {
                        Surface(
                            onClick = { diaryRating = star },
                            shape = CircleShape,
                            color = if (star <= diaryRating) palette.highlight else palette.surfaceSoft,
                        ) {
                            Icon(
                                imageVector = if (star <= diaryRating) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                                contentDescription = "$star star",
                                tint = if (star <= diaryRating) palette.accent else palette.inkMuted,
                                modifier = Modifier.padding(6.dp).size(18.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (diaryRating > 0) "$diaryRating / 5 Focus Rating" else "Rate today's focus",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkMuted,
                    )
                }
                OutlinedTextField(
                    value = diaryNote,
                    onValueChange = { diaryNote = it },
                    label = { Text("Closing reflection") },
                    modifier = Modifier.fillMaxWidth(),
                )
                EditorialOutlinedButton(
                    onClick = { onSaveDiary(selectedDateKey, diaryRating.coerceAtLeast(1), diaryNote) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Save Daily Reflection", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        EditorialCard(containerColor = palette.surfaceSoft) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MonoLabel(text = "30-Day Activity")
                EditorialPill(text = "Total ${formatDurationShort(stats.timeAllTime)}")
            }
            Spacer(modifier = Modifier.height(12.dp))
            val rows = last30Days.chunked(6)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                rows.forEach { weekSlice ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        weekSlice.forEach { (day, sec) ->
                            val bg = when {
                                sec <= 0 -> palette.surface
                                sec < 1800 -> palette.accentSoft
                                sec < 7200 -> palette.accent.copy(alpha = 0.72f)
                                else -> palette.ink
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(24.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(bg)
                                    .border(1.dp, palette.line.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                                    .clickable {
                                        selectedDate = day
                                        expandedDates[day.toString()] = true
                                    }
                            )
                        }
                    }
                }
            }
        }

        if (groupedByDate.isEmpty()) {
            EditorialCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.BarChart, null, tint = palette.inkMuted)
                    Text("No study sessions recorded yet.", style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                }
            }
        } else {
            groupedByDate.forEach { (date, dayRec) ->
                val dateKey = date.toString()
                val expanded = expandedDates[dateKey] == true
                val heading = when (date) {
                    today -> "Today · $dateKey"
                    today.minusDays(1) -> "Yesterday · $dateKey"
                    else -> dateKey
                }

                EditorialCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedDates[dateKey] = !expanded },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(heading, style = MaterialTheme.typography.titleMedium, color = palette.ink, fontWeight = FontWeight.Bold)
                            Text("${dayRec.sessionCount} sessions · ${formatDurationShort(dayRec.totalSeconds)}", style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                        }
                        Icon(
                            imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = null,
                            tint = palette.inkMuted,
                        )
                    }

                    if (expanded) {
                        Spacer(modifier = Modifier.height(10.dp))
                        HairlineDivider()
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            dayRec.slices.forEach { slice ->
                                val s = slice.session
                                val sub = subjectById[s.subjectId]
                                val startLabel = Instant.ofEpochMilli(slice.sliceStartMs).atZone(zone).format(timeFormatter)
                                val endLabel = if (slice.continuesIntoNextDay) {
                                    "24:00"
                                } else {
                                    Instant.ofEpochMilli(slice.sliceEndMs).atZone(zone).format(timeFormatter)
                                }
                                val midnightNote = when {
                                    slice.continuesFromPrevDay -> " · Continued"
                                    slice.continuesIntoNextDay -> " · Crosses midnight"
                                    else -> ""
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(parseHexColor(sub?.color))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sub?.name ?: "Study", style = MaterialTheme.typography.bodyMedium, color = palette.ink, fontWeight = FontWeight.Medium)
                                        Text(
                                            text = "$startLabel–$endLabel · ${s.mode.replaceFirstChar { it.uppercase() }}$midnightNote",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.inkMuted,
                                        )
                                    }
                                    Text(
                                        text = formatDurationShort(slice.sliceSeconds),
                                        style = TabularMonoStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                                        color = palette.ink,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (manualDialogOpen) {
        val activeSubs = subjects.filter { !it.archived }
        var subId by remember { mutableStateOf(activeSubs.firstOrNull()?.id ?: "") }
        var startInput by remember { mutableStateOf("09:00") }
        var endInput by remember { mutableStateOf("10:30") }
        AlertDialog(
            onDismissRequest = { manualDialogOpen = false },
            title = { Text("Log Manual Study ($selectedDateKey)", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (activeSubs.isNotEmpty()) {
                        MonoLabel(text = "Subject")
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            activeSubs.forEach { sub ->
                                val chosen = sub.id == subId
                                Surface(
                                    onClick = { subId = sub.id },
                                    shape = CircleShape,
                                    color = if (chosen) palette.highlight else palette.surfaceSoft,
                                    border = BorderStroke(1.dp, if (chosen) palette.line else palette.lineSubtle),
                                ) {
                                    Text(sub.name, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = startInput, onValueChange = { startInput = it }, label = { Text("Start HH:mm") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = endInput, onValueChange = { endInput = it }, label = { Text("End HH:mm") }, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                ClayButton(
                    onClick = {
                        if (subId.isNotBlank()) {
                            onAddManualSession(subId, selectedDateKey, startInput, endInput)
                            manualDialogOpen = false
                        }
                    },
                    enabled = subId.isNotBlank(),
                ) { Text("Log Study") }
            },
            dismissButton = { TextButton(onClick = { manualDialogOpen = false }) { Text("Cancel") } },
        )
    }

    if (breakDialogOpen) {
        var tag by remember { mutableStateOf("Meal") }
        var startInput by remember { mutableStateOf("13:00") }
        var endInput by remember { mutableStateOf("13:30") }
        AlertDialog(
            onDismissRequest = { breakDialogOpen = false },
            title = { Text("Log Tagged Break ($selectedDateKey)", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MonoLabel(text = "Break Tag")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Meal", "Rest", "Walk", "Nap", "Recharge", "Other").forEach { t ->
                            val chosen = t == tag
                            Surface(
                                onClick = { tag = t },
                                shape = CircleShape,
                                color = if (chosen) palette.highlight else palette.surfaceSoft,
                                border = BorderStroke(1.dp, if (chosen) palette.line else palette.lineSubtle),
                            ) {
                                Text(t, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = startInput, onValueChange = { startInput = it }, label = { Text("Start HH:mm") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = endInput, onValueChange = { endInput = it }, label = { Text("End HH:mm") }, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                ClayButton(
                    onClick = {
                        onAddBreakLog(selectedDateKey, startInput, endInput, tag)
                        breakDialogOpen = false
                    },
                ) { Text("Log Break") }
            },
            dismissButton = { TextButton(onClick = { breakDialogOpen = false }) { Text("Cancel") } },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    userProfile: UserProfile?,
    prefs: LocalAppPrefs,
    onSaveSettings: (UserSettings) -> Unit,
    onToggleDarkTheme: () -> Unit,
    onSelectTimerStyle: (TimerFaceStyle) -> Unit,
    onExport: (Boolean) -> Unit,
    onSignOut: () -> Unit,
) {
    val palette = FenrirTheme.palette
    val activity = LocalContext.current as? Activity
    val initial = userProfile?.settings ?: UserSettings()

    var pomWork by remember(initial.pomodoroDuration) { mutableStateOf(initial.pomodoroDuration.toString()) }
    var shortBreak by remember(initial.shortBreakDuration) { mutableStateOf(initial.shortBreakDuration.toString()) }
    var longBreak by remember(initial.longBreakDuration) { mutableStateOf(initial.longBreakDuration.toString()) }
    var cycles by remember(initial.cyclesBeforeLongBreak) { mutableStateOf(initial.cyclesBeforeLongBreak.toString()) }
    var autoStart by remember(initial.autoStartNextPhase) { mutableStateOf(initial.autoStartNextPhase) }
    var focusSound by remember(initial.focusSound) { mutableStateOf(initial.focusSound) }
    var sessionAlert by remember(initial.sessionEndAlert) { mutableStateOf(initial.sessionEndAlert) }
    var breakReminder by remember(initial.breakReminder) { mutableStateOf(initial.breakReminder) }
    var startPage by remember(initial.startPage) { mutableStateOf(initial.startPage) }

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        EditorialCard {
            MonoLabel(text = "Pomodoro Configuration")
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pomWork,
                    onValueChange = { pomWork = it.filter(Char::isDigit).take(3) },
                    label = { Text("Work (min)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = shortBreak,
                    onValueChange = { shortBreak = it.filter(Char::isDigit).take(2) },
                    label = { Text("Short Break") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = longBreak,
                    onValueChange = { longBreak = it.filter(Char::isDigit).take(2) },
                    label = { Text("Long Break") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = cycles,
                    onValueChange = { cycles = it.filter(Char::isDigit).take(2) },
                    label = { Text("Cycles") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            SettingSwitchRow("Session End Alert", sessionAlert) { sessionAlert = it }
            SettingSwitchRow("Focus Completion Chime", focusSound) { focusSound = it }
            SettingSwitchRow("Break Reminders", breakReminder) { breakReminder = it }
            SettingSwitchRow("Auto-Start Next Phase", autoStart) { autoStart = it }
        }

        EditorialCard {
            MonoLabel(text = "Appearance & Workspace")
            Spacer(modifier = Modifier.height(8.dp))
            SettingSwitchRow("Dark Charcoal Theme", prefs.darkTheme) { onToggleDarkTheme() }

            Spacer(modifier = Modifier.height(8.dp))
            MonoLabel(text = "Default Fullscreen Face")
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TimerFaceStyle.entries.forEach { face ->
                    val active = TimerFaceStyle.fromId(prefs.timerStyle) == face
                    Surface(
                        onClick = { onSelectTimerStyle(face) },
                        shape = CircleShape,
                        color = if (active) palette.highlight else palette.surfaceSoft,
                        border = BorderStroke(1.dp, if (active) palette.line else palette.lineSubtle),
                    ) {
                        Text(face.label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            MonoLabel(text = "Default Start Page")
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StartPagePreference.entries.forEach { pref ->
                    val active = startPage == pref.id
                    Surface(
                        onClick = { startPage = pref.id },
                        shape = CircleShape,
                        color = if (active) palette.highlight else palette.surfaceSoft,
                        border = BorderStroke(1.dp, if (active) palette.line else palette.lineSubtle),
                    ) {
                        Text(pref.label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp))
                    }
                }
            }
        }

        ClayButton(
            onClick = {
                onSaveSettings(
                    initial.copy(
                        pomodoroDuration = (pomWork.toIntOrNull() ?: 25).coerceIn(1, 240),
                        shortBreakDuration = (shortBreak.toIntOrNull() ?: 5).coerceIn(1, 60),
                        longBreakDuration = (longBreak.toIntOrNull() ?: 15).coerceIn(1, 90),
                        cyclesBeforeLongBreak = (cycles.toIntOrNull() ?: 4).coerceIn(1, 12),
                        autoStartNextPhase = autoStart,
                        focusSound = focusSound,
                        sessionEndAlert = sessionAlert,
                        breakReminder = breakReminder,
                        pewCatEnabled = initial.pewCatEnabled,
                        timerFace = prefs.timerStyle,
                        startPage = startPage,
                    )
                )
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Save Settings to Cloud", fontWeight = FontWeight.SemiBold)
        }

        EditorialCard(containerColor = palette.surfaceSoft) {
            MonoLabel(text = "Session Data Export")
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EditorialOutlinedButton(
                    onClick = { if (activity != null) onExport(false) },
                    modifier = Modifier.weight(1f),
                ) { Text("Export CSV") }
                EditorialOutlinedButton(
                    onClick = { if (activity != null) onExport(true) },
                    modifier = Modifier.weight(1f),
                ) { Text("Export JSON") }
            }
        }

        EditorialOutlinedButton(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth(),
            borderColor = palette.danger,
            contentColor = palette.danger,
        ) {
            Text("Sign Out", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = FenrirTheme.palette.ink)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
