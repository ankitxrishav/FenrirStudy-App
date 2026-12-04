package fenrir.build.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fenrir.build.data.model.Habit
import fenrir.build.data.model.HabitCategory
import fenrir.build.data.model.HabitLog
import fenrir.build.data.model.StudyTodo
import fenrir.build.data.model.Subject
import fenrir.build.ui.theme.ClayButton
import fenrir.build.ui.theme.EditorialCard
import fenrir.build.ui.theme.EditorialOutlinedButton
import fenrir.build.ui.theme.EditorialPill
import fenrir.build.ui.theme.EditorialProgressBar
import fenrir.build.ui.theme.FenrirTheme
import fenrir.build.ui.theme.MonoLabel
import fenrir.build.ui.theme.SectionHeader
import fenrir.build.ui.theme.TabularMonoStyle
import fenrir.build.ui.theme.parseHexColor
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private fun categoryIcon(cat: HabitCategory): ImageVector = when (cat) {
    HabitCategory.EXERCISE -> Icons.Outlined.FitnessCenter
    HabitCategory.HEALTH -> Icons.Outlined.FavoriteBorder
    HabitCategory.LEARNING -> Icons.Outlined.MenuBook
    HabitCategory.WORK -> Icons.Outlined.WorkOutline
    HabitCategory.MINDFULNESS -> Icons.Outlined.Spa
    HabitCategory.CUSTOM -> Icons.Outlined.RadioButtonChecked
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoutineScreen(
    habits: List<Habit>,
    logs: List<HabitLog>,
    guideDismissed: Boolean = false,
    onDismissGuide: () -> Unit = {},
    onToggleHabit: (String, String) -> Unit,
    onAddHabit: (String, String, String, List<Int>, String?, String?) -> Unit,
    onEditHabit: (String, String, String, String, List<Int>, String?, String?) -> Unit,
    onDeleteHabit: (String) -> Unit,
    onMoveHabit: (Habit, Boolean) -> Unit,
    subjects: List<Subject> = emptyList(),
    studyTodos: List<StudyTodo> = emptyList(),
    onAddTodo: (String, String, String) -> Unit = { _, _, _ -> },
    onToggleTodo: (String) -> Unit = {},
    onDeleteTodo: (String) -> Unit = {},
    onMoveUnfinishedToTomorrow: (String) -> Unit = {},
) {
    val palette = FenrirTheme.palette
    val today = remember { LocalDate.now() }
    var selectedDate by remember { mutableStateOf(today) }
    var routineTab by remember { mutableIntStateOf(0) }
    var dialogOpen by remember { mutableStateOf(false) }
    var todoDialogOpen by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<Habit?>(null) }

    val dateKey = selectedDate.toString()
    val dow = selectedDate.dayOfWeek.value % 7
    val scheduled = remember(habits, selectedDate) {
        habits.filter { it.frequencyType == "daily" || dow in it.weekDays }
            .sortedBy { it.order }
    }
    val completedSet = remember(logs, dateKey) {
        logs.filter { it.date == dateKey && it.status == "completed" }.map { it.habitId }.toSet()
    }
    val doneCount = scheduled.count { it.id in completedSet }
    val isToday = selectedDate == today

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionHeader(
            eyebrow = "Daily Routine & Planner",
            title = if (routineTab == 0) "Habits" else "Subject To-Dos",
            trailing = {
                ClayButton(
                    onClick = {
                        if (routineTab == 0) {
                            editTarget = null
                            dialogOpen = true
                        } else {
                            todoDialogOpen = true
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (routineTab == 0) "Add Habit" else "Add Task", fontWeight = FontWeight.SemiBold)
                }
            },
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val dayTodoCount = remember(studyTodos, dateKey) { studyTodos.count { it.dateKey == dateKey } }
            listOf("Habits (${scheduled.size})", "To-Dos ($dayTodoCount)").forEachIndexed { idx, lbl ->
                val active = routineTab == idx
                Surface(
                    onClick = { routineTab = idx },
                    shape = CircleShape,
                    color = if (active) palette.ink else palette.surface,
                    border = BorderStroke(1.dp, palette.line),
                ) {
                    Text(
                        text = lbl,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (active) palette.surface else palette.ink,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
        }

        val dateFmt = remember { DateTimeFormatter.ofPattern("EEE") }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (offset in -7..7) {
                val d = today.plusDays(offset.toLong())
                val selected = d == selectedDate
                Surface(
                    onClick = { selectedDate = d },
                    shape = RoundedCornerShape(16.dp),
                    color = when {
                        selected -> palette.ink
                        d == today -> palette.highlight
                        else -> palette.surface
                    },
                    border = BorderStroke(1.dp, palette.line),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = d.format(dateFmt).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) palette.surface else palette.inkMuted,
                        )
                        Text(
                            text = d.dayOfMonth.toString(),
                            style = TabularMonoStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                            color = if (selected) palette.surface else palette.ink,
                        )
                    }
                }
            }
        }

        if (routineTab == 1) {
            val dayTodos = remember(studyTodos, dateKey) { studyTodos.filter { it.dateKey == dateKey } }
            val todosDone = dayTodos.count { it.completed }
            val todoPct = if (dayTodos.isNotEmpty()) ((todosDone.toFloat() / dayTodos.size) * 100f).roundToInt() else 0
            val subjectMap = remember(subjects) { subjects.associateBy { it.id } }

            EditorialCard(containerColor = palette.surface, contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            MonoLabel(text = "Achievement Rate")
                            Text("$todosDone/${dayTodos.size} tasks ($todoPct%)", style = MaterialTheme.typography.titleLarge, color = palette.ink)
                        }
                        if (dayTodos.any { !it.completed }) {
                            EditorialOutlinedButton(
                                onClick = { onMoveUnfinishedToTomorrow(dateKey) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Text("Carry Over", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    if (dayTodos.isNotEmpty()) {
                        EditorialProgressBar(
                            progress = todosDone.toFloat() / dayTodos.size.toFloat(),
                            fillColor = if (todosDone == dayTodos.size) palette.success else palette.accent,
                        )
                    }
                }
            }

            val activeSubs = remember(subjects) { subjects.filter { !it.archived } }
            var quickTaskText by remember { mutableStateOf("") }
            var quickSubId by remember(activeSubs) {
                mutableStateOf(activeSubs.firstOrNull()?.id ?: "general")
            }
            EditorialCard(containerColor = palette.surface, contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            onClick = { quickSubId = "general" },
                            shape = CircleShape,
                            color = if (quickSubId == "general") palette.highlight else palette.surfaceSoft,
                            border = BorderStroke(1.dp, if (quickSubId == "general") palette.line else palette.lineSubtle),
                        ) {
                            Text("General", style = MaterialTheme.typography.labelSmall, color = palette.ink, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                        }
                        activeSubs.forEach { sub ->
                            val chosen = quickSubId == sub.id
                            Surface(
                                onClick = { quickSubId = sub.id },
                                shape = CircleShape,
                                color = if (chosen) palette.highlight else palette.surfaceSoft,
                                border = BorderStroke(1.dp, if (chosen) palette.line else palette.lineSubtle),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                ) {
                                    Box(Modifier.size(7.dp).clip(CircleShape).background(parseHexColor(sub.color)))
                                    Text(sub.name, style = MaterialTheme.typography.labelSmall, color = palette.ink)
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = quickTaskText,
                            onValueChange = { quickTaskText = it },
                            placeholder = { Text("Add a study task...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        ClayButton(
                            onClick = {
                                if (quickTaskText.isNotBlank()) {
                                    onAddTodo(quickSubId, quickTaskText.trim(), dateKey)
                                    quickTaskText = ""
                                }
                            },
                            enabled = quickTaskText.isNotBlank(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp))
                            Text(" Add", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (dayTodos.isEmpty()) {
                EditorialCard(containerColor = palette.surfaceSoft) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("No subject to-dos for $dateKey", style = MaterialTheme.typography.titleMedium, color = palette.ink)
                        ClayButton(onClick = { todoDialogOpen = true }) {
                            Text("Add First Task", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                dayTodos.forEach { todo ->
                    val sub = subjectMap[todo.subjectId]
                    EditorialCard(
                        containerColor = if (todo.completed) palette.surfaceSoft else palette.surface,
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                onClick = { onToggleTodo(todo.id) },
                                shape = CircleShape,
                                color = if (todo.completed) palette.success else palette.surfaceSoft,
                                border = BorderStroke(1.dp, palette.line),
                                modifier = Modifier.size(30.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (todo.completed) {
                                        Icon(Icons.Outlined.Check, null, tint = palette.surface, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = todo.text,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (todo.completed) palette.inkMuted else palette.ink,
                                    textDecoration = if (todo.completed) TextDecoration.LineThrough else TextDecoration.None,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (sub != null) {
                                        Box(Modifier.size(8.dp).clip(CircleShape).background(parseHexColor(sub.color)))
                                    }
                                    Text(sub?.name ?: "General", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
                                }
                            }
                            Surface(
                                onClick = { onDeleteTodo(todo.id) },
                                shape = CircleShape,
                                color = palette.surfaceSoft,
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, "Delete", tint = palette.danger, modifier = Modifier.padding(7.dp).size(16.dp))
                            }
                        }
                    }
                }
            }
        } else if (scheduled.isNotEmpty()) {
            EditorialCard(containerColor = palette.surface, contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "$doneCount/${scheduled.size} completed",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.ink,
                        )
                        if (doneCount == scheduled.size) {
                            EditorialPill(text = "All Done", containerColor = palette.highlight)
                        }
                    }
                    EditorialProgressBar(
                        progress = doneCount.toFloat() / scheduled.size.toFloat(),
                        fillColor = if (doneCount == scheduled.size) palette.success else palette.accent,
                    )
                }
            }
        }

        if (routineTab == 0 && scheduled.isNotEmpty() && !guideDismissed) {
            EditorialCard(containerColor = palette.surface, contentPadding = PaddingValues(16.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.highlight,
                        border = BorderStroke(1.dp, palette.line),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Repeat,
                            contentDescription = null,
                            tint = palette.ink,
                            modifier = Modifier.padding(9.dp).size(18.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("How to Build Your Routine", style = MaterialTheme.typography.titleMedium, color = palette.ink)
                        Text(
                            text = "Tap + Add Habit to create daily or weekday habits, optionally set focus time windows, and reorder anytime.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkMuted,
                        )
                    }
                    Surface(
                        onClick = onDismissGuide,
                        shape = CircleShape,
                        color = palette.surfaceSoft,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Dismiss guide",
                            tint = palette.inkMuted,
                            modifier = Modifier.padding(6.dp).size(15.dp),
                        )
                    }
                }
            }
        }

        if (routineTab == 0 && scheduled.isEmpty()) {
            EditorialCard(containerColor = palette.surfaceSoft) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("No habits scheduled for $dateKey", style = MaterialTheme.typography.titleMedium, color = palette.ink)
                    Text(
                        text = "Start clean with no presets. Tap + Add Habit to create daily or weekday habits with optional time windows.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkMuted,
                    )
                    Spacer(Modifier.height(2.dp))
                    ClayButton(
                        onClick = {
                            editTarget = null
                            dialogOpen = true
                        }
                    ) { Text("Add First Habit", fontWeight = FontWeight.SemiBold) }
                }
            }
        } else if (routineTab == 0) {
            scheduled.forEachIndexed { idx, habit ->
                val done = habit.id in completedSet
                val outsideWindow = remember(habit, isToday) {
                    if (!isToday || habit.startTime.isNullOrBlank() || habit.endTime.isNullOrBlank()) false
                    else runCatching {
                        val nowT = LocalTime.now()
                        val st = LocalTime.parse(habit.startTime)
                        val et = LocalTime.parse(habit.endTime)
                        nowT.isBefore(st) || nowT.isAfter(et)
                    }.getOrDefault(false)
                }
                val disabled = !isToday || outsideWindow
                val cat = HabitCategory.fromId(habit.category)

                EditorialCard(
                    containerColor = if (done) palette.surfaceSoft else palette.surface,
                    borderColor = if (done) palette.line.copy(alpha = 0.35f) else palette.line,
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.surfaceSoft,
                            border = BorderStroke(1.dp, palette.line.copy(alpha = 0.2f)),
                        ) {
                            Icon(
                                imageVector = categoryIcon(cat),
                                contentDescription = null,
                                tint = palette.ink,
                                modifier = Modifier.padding(9.dp).size(18.dp),
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = habit.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (done) palette.inkMuted else palette.ink,
                                textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = buildString {
                                    append(cat.label.uppercase())
                                    if (!habit.startTime.isNullOrBlank() && !habit.endTime.isNullOrBlank()) {
                                        append(" · ${habit.startTime}-${habit.endTime}")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkMuted,
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Surface(
                                onClick = {
                                    editTarget = habit
                                    dialogOpen = true
                                },
                                shape = CircleShape,
                                color = palette.surfaceSoft,
                            ) {
                                Icon(Icons.Outlined.Edit, "Edit", tint = palette.inkMuted, modifier = Modifier.padding(7.dp).size(15.dp))
                            }
                            Surface(
                                onClick = { onDeleteHabit(habit.id) },
                                shape = CircleShape,
                                color = palette.surfaceSoft,
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, "Delete", tint = palette.danger, modifier = Modifier.padding(7.dp).size(15.dp))
                            }
                            Surface(
                                onClick = { if (!disabled) onToggleHabit(habit.id, dateKey) },
                                shape = CircleShape,
                                color = if (done) palette.accent else palette.surface,
                                border = BorderStroke(1.dp, if (disabled) palette.lineSubtle else palette.line),
                                modifier = Modifier.size(38.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (done) {
                                        Icon(Icons.Outlined.Check, "Completed", tint = palette.ink, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TextButton(onClick = { onMoveHabit(habit, true) }, enabled = idx > 0) {
                            Icon(Icons.Outlined.ArrowUpward, null, modifier = Modifier.size(14.dp))
                            Text(" Up", style = MaterialTheme.typography.labelSmall)
                        }
                        TextButton(onClick = { onMoveHabit(habit, false) }, enabled = idx < scheduled.lastIndex) {
                            Icon(Icons.Outlined.ArrowDownward, null, modifier = Modifier.size(14.dp))
                            Text(" Down", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(64.dp))
    }

    if (dialogOpen) {
        HabitEditorModal(
            existing = editTarget,
            onDismiss = { dialogOpen = false },
            onSave = { n, cat, freq, days, st, et ->
                val cur = editTarget
                if (cur != null) {
                    onEditHabit(cur.id, n, cat, freq, days, st, et)
                } else {
                    onAddHabit(n, cat, freq, days, st, et)
                }
                dialogOpen = false
            },
        )
    }

    if (todoDialogOpen) {
        val activeSubs = remember(subjects) { subjects.filter { !it.archived } }
        var taskText by remember(todoDialogOpen) { mutableStateOf("") }
        var subId by remember(todoDialogOpen, activeSubs) {
            mutableStateOf(activeSubs.firstOrNull()?.id ?: "general")
        }
        AlertDialog(
            onDismissRequest = { todoDialogOpen = false },
            title = { Text("Add Subject Task ($dateKey)", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = taskText,
                        onValueChange = { taskText = it },
                        label = { Text("Task description") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    MonoLabel(text = "Subject")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = { subId = "general" },
                            shape = CircleShape,
                            color = if (subId == "general") palette.highlight else palette.surfaceSoft,
                            border = BorderStroke(1.dp, if (subId == "general") palette.line else palette.lineSubtle),
                        ) {
                            Text("General", style = MaterialTheme.typography.labelSmall, color = palette.ink, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                        activeSubs.forEach { sub ->
                            val chosen = sub.id == subId
                            Surface(
                                onClick = { subId = sub.id },
                                shape = CircleShape,
                                color = if (chosen) palette.highlight else palette.surfaceSoft,
                                border = BorderStroke(1.dp, if (chosen) palette.line else palette.lineSubtle),
                            ) {
                                Text(sub.name, style = MaterialTheme.typography.labelSmall, color = palette.ink, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                ClayButton(
                    onClick = {
                        if (taskText.isNotBlank()) {
                            onAddTodo(subId, taskText.trim(), dateKey)
                            todoDialogOpen = false
                        }
                    },
                    enabled = taskText.isNotBlank(),
                ) { Text("Add Task", fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { todoDialogOpen = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun HabitEditorModal(
    existing: Habit?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, List<Int>, String?, String?) -> Unit,
) {
    val palette = FenrirTheme.palette
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: "custom") }
    var freq by remember { mutableStateOf(existing?.frequencyType ?: "daily") }
    var weekDays by remember { mutableStateOf(existing?.weekDays ?: emptyList()) }
    var useWindow by remember { mutableStateOf(!existing?.startTime.isNullOrBlank()) }
    var startTime by remember { mutableStateOf(existing?.startTime ?: "09:00") }
    var endTime by remember { mutableStateOf(existing?.endTime ?: "10:00") }

    val dayLabels = listOf("S", "M", "T", "W", "T", "F", "S")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing != null) "Edit Habit" else "New Habit", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Habit Name") },
                    singleLine = true,
                )

                MonoLabel(text = "Category")
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HabitCategory.entries.forEach { cat ->
                        val active = category == cat.id
                        Surface(
                            onClick = { category = cat.id },
                            shape = CircleShape,
                            color = if (active) palette.highlight else palette.surfaceSoft,
                            border = BorderStroke(1.dp, if (active) palette.line else palette.lineSubtle),
                        ) {
                            Text(cat.label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                }

                MonoLabel(text = "Frequency")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("daily", "weekly").forEach { f ->
                        val active = freq == f
                        Surface(
                            onClick = { freq = f },
                            shape = CircleShape,
                            color = if (active) palette.ink else palette.surfaceSoft,
                            border = BorderStroke(1.dp, palette.line),
                        ) {
                            Text(
                                text = f.replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (active) palette.surface else palette.ink,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            )
                        }
                    }
                }

                if (freq == "weekly") {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        dayLabels.forEachIndexed { idx, lbl ->
                            val selected = idx in weekDays
                            Surface(
                                onClick = {
                                    weekDays = if (selected) weekDays - idx else weekDays + idx
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) palette.highlight else palette.surfaceSoft,
                                border = BorderStroke(1.dp, if (selected) palette.line else palette.lineSubtle),
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                    Text(lbl, style = MaterialTheme.typography.labelMedium, color = palette.ink)
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = { useWindow = false },
                        shape = CircleShape,
                        color = if (!useWindow) palette.ink else palette.surfaceSoft,
                        border = BorderStroke(1.dp, palette.line),
                    ) {
                        Text("All Day", style = MaterialTheme.typography.labelSmall, color = if (!useWindow) palette.surface else palette.ink, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                    Surface(
                        onClick = { useWindow = true },
                        shape = CircleShape,
                        color = if (useWindow) palette.ink else palette.surfaceSoft,
                        border = BorderStroke(1.dp, palette.line),
                    ) {
                        Text("Time Window", style = MaterialTheme.typography.labelSmall, color = if (useWindow) palette.surface else palette.ink, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                }

                if (useWindow) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("Start HH:mm") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = endTime, onValueChange = { endTime = it }, label = { Text("End HH:mm") }, modifier = Modifier.weight(1f))
                    }
                }
            }
        },
        confirmButton = {
            ClayButton(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            name,
                            category,
                            freq,
                            weekDays,
                            if (useWindow) startTime else null,
                            if (useWindow) endTime else null,
                        )
                    }
                },
                enabled = name.isNotBlank(),
            ) { Text(if (existing != null) "Save" else "Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
