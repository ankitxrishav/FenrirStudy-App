package fenrir.build.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fenrir.build.data.model.SUBJECT_COLORS
import fenrir.build.data.model.StudyRoom
import fenrir.build.data.model.StudyTimeEngine
import fenrir.build.data.model.StudyTodo
import fenrir.build.data.model.Subject
import fenrir.build.data.model.TimerFaceStyle
import fenrir.build.data.model.TimerState
import fenrir.build.data.model.UserProfile
import fenrir.build.service.AmbientSoundPreset
import fenrir.build.ui.theme.ClayButton
import fenrir.build.ui.theme.EditorialCard
import fenrir.build.ui.theme.EditorialOutlinedButton
import fenrir.build.ui.theme.EditorialPill
import fenrir.build.ui.theme.FenrirTheme
import fenrir.build.ui.theme.HairlineDivider
import fenrir.build.ui.theme.MonoLabel
import fenrir.build.ui.theme.SectionHeader
import fenrir.build.ui.theme.parseHexColor
import fenrir.build.ui.timer.TimerPresentation
import java.time.LocalDate
import kotlin.math.roundToInt

private val PRESETS = listOf(15, 25, 45, 60)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimerScreen(
    displaySeconds: Int,
    timerState: TimerState?,
    selectedMode: String,
    selectedDurationMin: Int,
    selectedSubjectId: String?,
    subjects: List<Subject>,
    timerStyle: TimerFaceStyle,
    activeRoom: StudyRoom?,
    focusGuardEnabled: Boolean,
    allowedAppCount: Int,
    onSelectMode: (String) -> Unit,
    onSelectDuration: (Int) -> Unit,
    onSelectSubject: (String) -> Unit,
    onSelectStyle: (TimerFaceStyle) -> Unit,
    onAddSubject: (String, String, String) -> Unit,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onStopAndSave: () -> Unit,
    onReset: () -> Unit,
    onOpenFullscreen: () -> Unit,
    onOpenRoom: () -> Unit,
    onOpenFocusGuard: () -> Unit,
    userProfile: UserProfile? = null,
    ambientPreset: AmbientSoundPreset = AmbientSoundPreset.OFF,
    ambientVolume: Float = 0.35f,
    onSelectAmbient: (AmbientSoundPreset) -> Unit = {},
    onSetAmbientVolume: (Float) -> Unit = {},
    onToggleTodo: (String) -> Unit = {},
    studyTodos: List<StudyTodo>? = null,
    onOpenRoutineTodos: () -> Unit = {},
    onOpenGoalsDday: () -> Unit = {},
) {
    val palette = FenrirTheme.palette
    val activeSubs = subjects.filter { !it.archived }
    val selectedSubject = activeSubs.firstOrNull { it.id == selectedSubjectId }
    val status = timerState?.status ?: "stopped"
    val isRunning = status == "running"
    val isPaused = status == "paused"
    val isIdle = status == "stopped"

    var subjectDropdownOpen by remember { mutableStateOf(false) }
    var addSubjectDialogOpen by remember { mutableStateOf(false) }
    var confirmResetOpen by remember { mutableStateOf(false) }
    var minutesInput by remember(selectedDurationMin) { mutableStateOf(selectedDurationMin.toString()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionHeader(
            eyebrow = "Personal Session",
            title = "Focus Timer",
            trailing = {
                EditorialOutlinedButton(
                    onClick = onOpenFullscreen,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Outlined.Fullscreen, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Full-screen", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }
            },
        )

        val mainDday = remember(userProfile?.ddays, userProfile?.mainDdayId) {
            StudyTimeEngine.pickMainDday(userProfile?.ddays ?: emptyList(), userProfile?.mainDdayId)
        }
        if (mainDday != null) {
            val badge = StudyTimeEngine.formatDdayBadge(mainDday.targetDate).second
            Surface(
                onClick = onOpenGoalsDday,
                shape = CircleShape,
                color = palette.highlight,
                border = BorderStroke(1.dp, palette.line),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Outlined.CalendarToday, null, tint = palette.accent, modifier = Modifier.size(14.dp))
                    Text(badge, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = palette.ink)
                    Text(mainDday.title, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        EditorialCard(
            containerColor = palette.surface,
            contentPadding = PaddingValues(18.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = palette.surfaceSoft,
                        border = BorderStroke(1.dp, palette.line),
                    ) {
                        Row(modifier = Modifier.padding(3.dp)) {
                            listOf("pomodoro", "stopwatch").forEach { m ->
                                val selected = selectedMode == m
                                Surface(
                                    onClick = { if (isIdle) onSelectMode(m) },
                                    shape = CircleShape,
                                    color = if (selected) palette.ink else palette.surfaceSoft,
                                ) {
                                    Text(
                                        text = m.replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) palette.surface else palette.inkMuted,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TimerFaceStyle.entries.forEach { s ->
                            val active = timerStyle == s
                            Surface(
                                onClick = { onSelectStyle(s) },
                                shape = CircleShape,
                                color = if (active) palette.highlight else palette.surfaceSoft,
                                border = BorderStroke(1.dp, if (active) palette.line else palette.line.copy(alpha = 0.25f)),
                            ) {
                                Text(
                                    text = s.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.ink,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }

                Box(modifier = Modifier.padding(vertical = 8.dp)) {
                    TimerPresentation(
                        seconds = displaySeconds,
                        totalSeconds = if (selectedMode == "pomodoro") selectedDurationMin * 60 else 0,
                        style = timerStyle,
                        modeLabel = if (selectedMode == "pomodoro") "Pomodoro Focus" else "Open Stopwatch",
                        contextLabel = selectedSubject?.name,
                        isRunning = isRunning,
                        isPaused = isPaused,
                        isFullscreen = false,
                    )
                }

                HairlineDivider()

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MonoLabel(text = "Subject")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            Surface(
                                onClick = { if (isIdle) subjectDropdownOpen = true },
                                shape = RoundedCornerShape(14.dp),
                                color = palette.surfaceSoft,
                                border = BorderStroke(1.dp, palette.line.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(parseHexColor(selectedSubject?.color))
                                            .border(1.dp, palette.line.copy(alpha = 0.4f), CircleShape)
                                    )
                                    Text(
                                        text = selectedSubject?.name ?: "Select or add a subject",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (selectedSubject != null) palette.ink else palette.inkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = subjectDropdownOpen,
                                onDismissRequest = { subjectDropdownOpen = false },
                            ) {
                                if (activeSubs.isEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("No subjects yet — add one") },
                                        onClick = {
                                            subjectDropdownOpen = false
                                            addSubjectDialogOpen = true
                                        },
                                    )
                                } else {
                                    activeSubs.forEach { sub ->
                                        DropdownMenuItem(
                                            text = {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(10.dp)
                                                            .clip(CircleShape)
                                                            .background(parseHexColor(sub.color))
                                                    )
                                                    Text(sub.name)
                                                }
                                            },
                                            onClick = {
                                                subjectDropdownOpen = false
                                                onSelectSubject(sub.id)
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            onClick = { if (isIdle) addSubjectDialogOpen = true },
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surfaceSoft,
                            border = BorderStroke(1.dp, palette.line.copy(alpha = 0.4f)),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "Add Subject",
                                tint = palette.ink,
                                modifier = Modifier.padding(11.dp).size(20.dp),
                            )
                        }
                    }

                    if (selectedMode == "pomodoro") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                PRESETS.forEach { min ->
                                    val chosen = selectedDurationMin == min
                                    Surface(
                                        onClick = {
                                            if (isIdle) {
                                                onSelectDuration(min)
                                                minutesInput = min.toString()
                                            }
                                        },
                                        shape = CircleShape,
                                        color = if (chosen) palette.highlight else palette.surfaceSoft,
                                        border = BorderStroke(
                                            1.dp,
                                            if (chosen) palette.line else palette.line.copy(alpha = 0.25f),
                                        ),
                                    ) {
                                        Text(
                                            text = "${min}m",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.ink,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = minutesInput,
                                onValueChange = { raw ->
                                    if (isIdle && raw.length <= 3) {
                                        minutesInput = raw.filter { it.isDigit() }
                                        minutesInput.toIntOrNull()?.let { v ->
                                            if (v in 1..240) onSelectDuration(v)
                                        }
                                    }
                                },
                                enabled = isIdle,
                                singleLine = true,
                                label = { Text("Min") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.width(84.dp),
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.VolumeUp, null, tint = palette.accent, modifier = Modifier.size(15.dp))
                            MonoLabel(text = "Ambient Sound")
                        }
                        if (ambientPreset != AmbientSoundPreset.OFF) {
                            MonoLabel(text = "${(ambientVolume * 100).roundToInt()}%")
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AmbientSoundPreset.entries.forEach { preset ->
                            val selected = ambientPreset == preset
                            Surface(
                                onClick = { onSelectAmbient(preset) },
                                shape = CircleShape,
                                color = if (selected) palette.ink else palette.surfaceSoft,
                                border = BorderStroke(1.dp, if (selected) palette.line else palette.lineSubtle),
                            ) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) palette.surface else palette.ink,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                    if (ambientPreset != AmbientSoundPreset.OFF) {
                        Slider(
                            value = ambientVolume,
                            onValueChange = onSetAmbientVolume,
                            valueRange = 0.05f..1.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = palette.accent,
                                activeTrackColor = palette.accent,
                                inactiveTrackColor = palette.surfaceMuted,
                            ),
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (isIdle) {
                        ClayButton(
                            onClick = onStartOrResume,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.PlayArrow, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Start Focus", fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        ClayButton(
                            onClick = { if (isRunning) onPause() else onStartOrResume() },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                if (isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isRunning) "Pause" else "Resume", fontWeight = FontWeight.SemiBold)
                        }

                        EditorialOutlinedButton(onClick = onStopAndSave) {
                            Icon(Icons.Outlined.Stop, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save")
                        }

                        EditorialOutlinedButton(
                            onClick = { confirmResetOpen = true },
                            borderColor = palette.line.copy(alpha = 0.4f),
                        ) {
                            Icon(Icons.Outlined.Refresh, "Reset", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        EditorialCard(
            onClick = onOpenFocusGuard,
            containerColor = if (focusGuardEnabled) palette.highlight else palette.surface,
            contentPadding = PaddingValues(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surfaceSoft,
                    border = BorderStroke(1.dp, palette.line.copy(alpha = 0.35f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = palette.ink,
                        modifier = Modifier.padding(9.dp).size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (focusGuardEnabled) "Focus Guard Armed" else "Focus Guard Off",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink,
                    )
                    Text(
                        text = "$allowedAppCount allowed app${if (allowedAppCount == 1) "" else "s"} configured during focus",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkMuted,
                    )
                }
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, tint = palette.ink)
            }
        }

        EditorialCard(
            onClick = onOpenRoom,
            containerColor = palette.surface,
            contentPadding = PaddingValues(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surfaceSoft,
                    border = BorderStroke(1.dp, palette.line.copy(alpha = 0.35f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Groups,
                        contentDescription = null,
                        tint = palette.ink,
                        modifier = Modifier.padding(9.dp).size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    MonoLabel(text = if (activeRoom != null) "Active Room Preserved" else "Study Together")
                    Text(
                        text = activeRoom?.name ?: "Join or create a study room",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, tint = palette.ink)
            }
        }

        val todayKey = remember { LocalDate.now().toString() }
        val resolvedTodos = studyTodos ?: userProfile?.studyTodos ?: emptyList()
        val todayTodos = remember(resolvedTodos, todayKey) {
            resolvedTodos.filter { it.dateKey == todayKey }
        }
        val subjectMap = remember(subjects) { subjects.associateBy { it.id } }
        EditorialCard(
            containerColor = palette.surface,
            contentPadding = PaddingValues(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonoLabel(text = "Today's Subject To-Dos")
                        if (todayTodos.isNotEmpty()) {
                            EditorialPill(
                                text = "${todayTodos.count { it.completed }}/${todayTodos.size}",
                                containerColor = palette.highlight,
                            )
                        }
                    }
                    TextButton(onClick = onOpenRoutineTodos) {
                        Text("Manage", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (todayTodos.isEmpty()) {
                    Text(
                        text = "No tasks queued today. Add checklists in Routine → To-Dos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkMuted,
                    )
                } else {
                    todayTodos.take(6).forEach { todo ->
                        val sub = subjectMap[todo.subjectId]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleTodo(todo.id) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (todo.completed) palette.success else palette.surfaceSoft,
                                border = BorderStroke(1.dp, palette.line),
                                modifier = Modifier.size(22.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (todo.completed) {
                                        Icon(Icons.Outlined.Check, null, tint = palette.surface, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                            if (sub != null) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(parseHexColor(sub.color)))
                            }
                            Text(
                                text = todo.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (todo.completed) palette.inkMuted else palette.ink,
                                textDecoration = if (todo.completed) TextDecoration.LineThrough else TextDecoration.None,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (sub != null) {
                                Text(sub.name, style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                            }
                        }
                    }
                }
            }
        }
    }

    if (addSubjectDialogOpen) {
        SubjectEditorDialog(
            title = "Add Subject",
            initialName = "",
            initialColor = SUBJECT_COLORS.first(),
            initialPriority = "medium",
            showPriority = false,
            onDismiss = { addSubjectDialogOpen = false },
            onSave = { n, c, p ->
                onAddSubject(n, c, p)
                addSubjectDialogOpen = false
            },
        )
    }

    if (confirmResetOpen) {
        AlertDialog(
            onDismissRequest = { confirmResetOpen = false },
            title = { Text("Reset active timer?") },
            text = { Text("This discards elapsed progress without saving a session.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmResetOpen = false
                        onReset()
                    }
                ) { Text("Reset", color = palette.danger, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmResetOpen = false }) { Text("Cancel") }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubjectEditorDialog(
    title: String,
    initialName: String,
    initialColor: String,
    initialPriority: String,
    showPriority: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit,
) {
    val palette = FenrirTheme.palette
    var name by remember { mutableStateOf(initialName) }
    var color by remember { mutableStateOf(initialColor) }
    var priority by remember { mutableStateOf(initialPriority) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Subject Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (showPriority) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MonoLabel(text = "Priority")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("low", "medium", "high").forEach { p ->
                                val active = priority == p
                                Surface(
                                    onClick = { priority = p },
                                    shape = CircleShape,
                                    color = if (active) palette.highlight else palette.surfaceSoft,
                                    border = BorderStroke(1.dp, if (active) palette.line else palette.lineSubtle),
                                ) {
                                    Text(
                                        text = p.replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MonoLabel(text = "Color marker")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SUBJECT_COLORS.forEach { hex ->
                            val chosen = color.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(hex))
                                    .border(
                                        width = if (chosen) 2.5.dp else 1.dp,
                                        color = if (chosen) palette.ink else palette.line.copy(alpha = 0.25f),
                                        shape = CircleShape,
                                    )
                                    .clickable { color = hex }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            ClayButton(
                onClick = { if (name.isNotBlank()) onSave(name.trim(), color, priority) },
                enabled = name.isNotBlank(),
            ) {
                Text("Save", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
