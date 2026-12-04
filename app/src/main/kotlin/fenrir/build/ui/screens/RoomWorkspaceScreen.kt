package fenrir.build.ui.screens

import android.content.Context
import android.content.Intent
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
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fenrir.build.data.model.AccountabilityPair
import fenrir.build.data.model.ROOM_CHAT_THEMES
import fenrir.build.data.model.ReplyQuote
import fenrir.build.data.model.RoomChallenge
import fenrir.build.data.model.RoomChallengeProgress
import fenrir.build.data.model.RoomGoal
import fenrir.build.data.model.RoomMember
import fenrir.build.data.model.RoomMessage
import fenrir.build.data.model.SessionReaction
import fenrir.build.data.model.StudyRoom
import fenrir.build.data.model.StudySession
import fenrir.build.data.model.StudyTimeEngine
import fenrir.build.data.model.Subject
import fenrir.build.data.model.TimerFaceStyle
import fenrir.build.data.model.TimerState
import fenrir.build.data.model.calculateUserLevel
import fenrir.build.data.model.formatClockHms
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
import fenrir.build.ui.timer.TimerPresentation
import kotlinx.coroutines.delay
import java.time.Instant
import kotlin.math.ceil
import kotlin.math.floor

private fun shareRoomInvite(context: Context, room: StudyRoom) {
    val invite = buildString {
        append("Join my FenrirStudy room \"${room.name}\"!\n")
        append("Room Code: ${room.code}\n")
        if (room.password.isNotBlank()) {
            append("Password required — ask me for the room password.\n")
        }
        append("Join on Web: https://fenrirstudy.vercel.app/rooms/${room.id}\n")
        append("Join on Android: Open FenrirStudy -> Room -> Join by Code (${room.code})")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Join ${room.name} on FenrirStudy")
        putExtra(Intent.EXTRA_TEXT, invite)
    }
    context.startActivity(Intent.createChooser(intent, "Share Study Room"))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomWorkspaceScreen(
    currentUid: String,
    activeRoom: StudyRoom?,
    members: List<RoomMember>,
    messages: List<RoomMessage>,
    challenges: List<RoomChallenge>,
    challengeProgress: List<RoomChallengeProgress>,
    goals: List<RoomGoal>,
    pairs: List<AccountabilityPair>,
    recentSessions: List<StudySession>,
    sessionReactions: List<SessionReaction>,
    subjects: List<Subject>,
    selectedSubjectId: String?,
    personalDisplaySeconds: Int,
    timerState: TimerState?,
    selectedMode: String,
    selectedDurationMin: Int,
    sharedFocusSeconds: Int,
    sharedWorkDur: Int,
    sharedBreakDur: Int,
    timerStyle: TimerFaceStyle,
    chatThemeId: String = activeRoom?.chatTheme ?: "default",
    onCreateRoom: (String, String, String) -> Unit,
    onJoinRoom: (String, String) -> Unit,
    onLeaveRoom: () -> Unit,
    onUpdateRoomSettings: (String, String, String) -> Unit,
    onUpdateRoomTheme: (String) -> Unit,
    onKickMember: (String) -> Unit,
    onDeleteRoom: () -> Unit,
    onSetSharedWorkDur: (Int) -> Unit,
    onSetSharedBreakDur: (Int) -> Unit,
    onStartShared: () -> Unit,
    onPauseShared: () -> Unit,
    onResumeShared: () -> Unit,
    onEndShared: () -> Unit,
    onOpenSharedFullscreen: () -> Unit,
    onOpenPersonalFullscreen: () -> Unit,
    onSelectMode: (String) -> Unit,
    onSelectSubject: (String) -> Unit,
    onAddSubject: (String, String, String) -> Unit,
    onStartPersonal: () -> Unit,
    onPausePersonal: () -> Unit,
    onStopPersonal: () -> Unit,
    onSendChat: (String, ReplyQuote?, List<String>, Boolean) -> Unit,
    onToggleMsgReaction: (RoomMessage, String) -> Unit,
    onCreateChallenge: (String, String, Double, Int) -> Unit,
    onJoinChallenge: (String) -> Unit,
    onAddGoal: (String, String) -> Unit,
    onToggleGoal: (RoomGoal) -> Unit,
    onPairUp: (String) -> Unit,
    onUnpair: (String) -> Unit,
    onToggleSessionReaction: (String, String, String?) -> Unit,
    nudgeCooldowns: Map<String, Long> = emptyMap(),
    onWakeNudge: (RoomMember) -> Unit = {},
) {
    val palette = FenrirTheme.palette
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    if (activeRoom == null) {
        RoomLandingEmptyView(
            onCreateRoom = onCreateRoom,
            onJoinRoom = onJoinRoom,
        )
        return
    }

    val isOwner = activeRoom.ownerId == currentUid
    var activeSubTab by remember { mutableIntStateOf(0) }
    var leaveDialogOpen by remember { mutableStateOf(false) }
    var settingsDialogOpen by remember { mutableStateOf(false) }
    var selectedPeer by remember { mutableStateOf<RoomMember?>(null) }
    var codeCopied by remember { mutableStateOf(false) }

    LaunchedEffect(codeCopied) {
        if (codeCopied) {
            delay(1800L)
            codeCopied = false
        }
    }

    val subTabs = listOf("Workspace", "Goals", "Rank", "Stats", "Activity")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        EditorialCard(
            containerColor = palette.surface,
            contentPadding = PaddingValues(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = palette.highlight,
                                border = BorderStroke(1.dp, palette.line),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Icon(Icons.Outlined.LocalFireDepartment, null, tint = palette.ink, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = "${activeRoom.collectiveStreak}d",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.ink,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            Text(
                                text = "${members.size} member${if (members.size == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.inkMuted,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = activeRoom.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (activeRoom.description.isNotBlank()) {
                            Text(
                                text = activeRoom.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = { shareRoomInvite(context, activeRoom) },
                            shape = CircleShape,
                            color = palette.accentSoft,
                            border = BorderStroke(1.dp, palette.line),
                        ) {
                            Icon(
                                Icons.Outlined.Share,
                                contentDescription = "Share room",
                                tint = palette.ink,
                                modifier = Modifier.padding(9.dp).size(18.dp),
                            )
                        }
                        if (isOwner) {
                            Surface(
                                onClick = { settingsDialogOpen = true },
                                shape = CircleShape,
                                color = palette.surfaceSoft,
                                border = BorderStroke(1.dp, palette.line.copy(alpha = 0.4f)),
                            ) {
                                Icon(
                                    Icons.Outlined.Settings,
                                    contentDescription = "Room settings",
                                    tint = palette.ink,
                                    modifier = Modifier.padding(9.dp).size(18.dp),
                                )
                            }
                        }
                        Surface(
                            onClick = { leaveDialogOpen = true },
                            shape = CircleShape,
                            color = palette.surfaceSoft,
                            border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.6f)),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.ExitToApp,
                                contentDescription = "Leave room",
                                tint = palette.danger,
                                modifier = Modifier.padding(9.dp).size(18.dp),
                            )
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        onClick = {
                            clipboard.setText(AnnotatedString(activeRoom.code))
                            codeCopied = true
                        },
                        shape = CircleShape,
                        color = if (codeCopied) palette.highlight else palette.surfaceSoft,
                        border = BorderStroke(1.dp, palette.line.copy(alpha = 0.35f)),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = if (codeCopied) "COPIED ${activeRoom.code}" else "CODE ${activeRoom.code}",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.ink,
                            )
                            Icon(
                                imageVector = if (codeCopied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                                contentDescription = null,
                                tint = if (codeCopied) palette.success else palette.inkMuted,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                    Surface(
                        onClick = { shareRoomInvite(context, activeRoom) },
                        shape = CircleShape,
                        color = palette.surfaceSoft,
                        border = BorderStroke(1.dp, palette.line),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Icon(Icons.Outlined.Share, null, tint = palette.ink, modifier = Modifier.size(13.dp))
                            Text(
                                text = "Invite",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.ink,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    val studyingNow = members.count { it.timerStatus == "running" }
                    EditorialPill(
                        text = "$studyingNow studying live",
                        containerColor = if (studyingNow > 0) palette.accentSoft else palette.surfaceSoft,
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            subTabs.forEachIndexed { idx, label ->
                val selected = activeSubTab == idx
                Surface(
                    onClick = { activeSubTab = idx },
                    shape = CircleShape,
                    color = if (selected) palette.ink else palette.surface,
                    border = BorderStroke(1.dp, palette.line),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) palette.surface else palette.ink,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }

        when (activeSubTab) {
            0 -> RoomFocusOverviewTab(
                activeRoom = activeRoom,
                currentUid = currentUid,
                isOwner = isOwner,
                members = members,
                messages = messages,
                subjects = subjects,
                selectedSubjectId = selectedSubjectId,
                personalDisplaySeconds = personalDisplaySeconds,
                timerState = timerState,
                selectedMode = selectedMode,
                selectedDurationMin = selectedDurationMin,
                sharedFocusSeconds = sharedFocusSeconds,
                sharedWorkDur = sharedWorkDur,
                sharedBreakDur = sharedBreakDur,
                timerStyle = timerStyle,
                chatThemeId = chatThemeId,
                onSelectChatTheme = onUpdateRoomTheme,
                onSetSharedWorkDur = onSetSharedWorkDur,
                onSetSharedBreakDur = onSetSharedBreakDur,
                onStartShared = onStartShared,
                onPauseShared = onPauseShared,
                onResumeShared = onResumeShared,
                onEndShared = onEndShared,
                onOpenSharedFullscreen = onOpenSharedFullscreen,
                onOpenPersonalFullscreen = onOpenPersonalFullscreen,
                onSelectMode = onSelectMode,
                onSelectSubject = onSelectSubject,
                onAddSubject = onAddSubject,
                onStartPersonal = onStartPersonal,
                onPausePersonal = onPausePersonal,
                onStopPersonal = onStopPersonal,
                onSendChat = onSendChat,
                onToggleMsgReaction = onToggleMsgReaction,
                onSelectPeer = { selectedPeer = it },
                nudgeCooldowns = nudgeCooldowns,
                onWakeNudge = onWakeNudge,
            )
            1 -> RoomGoalsAndChallengesTab(
                currentUid = currentUid,
                isOwner = isOwner,
                members = members,
                goals = goals,
                challenges = challenges,
                progressList = challengeProgress,
                onAddGoal = onAddGoal,
                onToggleGoal = onToggleGoal,
                onCreateChallenge = onCreateChallenge,
                onJoinChallenge = onJoinChallenge,
            )
            2 -> RoomLeaderboardTab(members = members, currentUid = currentUid)
            3 -> RoomAnalyticsTab(members = members, recentSessions = recentSessions, subjects = subjects)
            4 -> RoomActivityTab(
                currentUid = currentUid,
                members = members,
                recentSessions = recentSessions,
                pairs = pairs,
                reactions = sessionReactions,
                onToggleSessionReaction = onToggleSessionReaction,
                onPairUp = onPairUp,
                onUnpair = onUnpair,
            )
        }
    }

    if (leaveDialogOpen) {
        AlertDialog(
            onDismissRequest = { leaveDialogOpen = false },
            title = { Text("Leave ${activeRoom.name}?") },
            text = { Text("Your sessions stay saved, and you can join another room afterward.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        leaveDialogOpen = false
                        onLeaveRoom()
                    }
                ) { Text("Leave Room", color = palette.danger, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { leaveDialogOpen = false }) { Text("Cancel") }
            },
        )
    }

    if (settingsDialogOpen) {
        RoomSettingsModal(
            room = activeRoom,
            chatThemeId = chatThemeId,
            members = members,
            onDismiss = { settingsDialogOpen = false },
            onSaveSettings = { n, d, p ->
                onUpdateRoomSettings(n, d, p)
                settingsDialogOpen = false
            },
            onSelectTheme = onUpdateRoomTheme,
            onKickMember = onKickMember,
            onDeleteRoom = {
                settingsDialogOpen = false
                onDeleteRoom()
            },
        )
    }

    selectedPeer?.let { peer ->
        PeerProfileModal(member = peer, onDismiss = { selectedPeer = null })
    }
}

@Composable
private fun RoomLandingEmptyView(
    onCreateRoom: (String, String, String) -> Unit,
    onJoinRoom: (String, String) -> Unit,
) {
    val palette = FenrirTheme.palette
    var createOpen by remember { mutableStateOf(false) }
    var joinOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        EditorialCard(
            containerColor = palette.surface,
            contentPadding = PaddingValues(22.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(palette.highlight, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Groups, null, tint = palette.ink, modifier = Modifier.size(26.dp))
                }
                Text(
                    text = "Shared Study Rooms",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.ink,
                )
                Text(
                    text = "Join a shared room with a 6-character code or start a quiet workspace for your cohort. Everything syncs with FenrirStudy Web.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ClayButton(
                        onClick = { joinOpen = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Join by Code", fontWeight = FontWeight.SemiBold)
                    }
                    EditorialOutlinedButton(
                        onClick = { createOpen = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Create Room")
                    }
                }
            }
        }
    }

    if (createOpen) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var pass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { createOpen = false },
            title = { Text("Create Study Room") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Room Name") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description (optional)") })
                    OutlinedTextField(
                        value = pass,
                        onValueChange = { pass = it },
                        label = { Text("Password (optional)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                ClayButton(
                    onClick = {
                        if (name.isNotBlank()) {
                            onCreateRoom(name, desc, pass)
                            createOpen = false
                        }
                    },
                    enabled = name.isNotBlank(),
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { createOpen = false }) { Text("Cancel") } },
        )
    }

    if (joinOpen) {
        var code by remember { mutableStateOf("") }
        var pass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { joinOpen = false },
            title = { Text("Join Study Room") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it.uppercase().take(6) },
                        label = { Text("6-Char Room Code") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = pass,
                        onValueChange = { pass = it },
                        label = { Text("Room Password (if required)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                ClayButton(
                    onClick = {
                        if (code.length == 6) {
                            onJoinRoom(code, pass)
                            joinOpen = false
                        }
                    },
                    enabled = code.length == 6,
                ) { Text("Join Room") }
            },
            dismissButton = { TextButton(onClick = { joinOpen = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun RoomFocusOverviewTab(
    activeRoom: StudyRoom,
    currentUid: String,
    isOwner: Boolean,
    members: List<RoomMember>,
    messages: List<RoomMessage>,
    subjects: List<Subject>,
    selectedSubjectId: String?,
    personalDisplaySeconds: Int,
    timerState: TimerState?,
    selectedMode: String,
    selectedDurationMin: Int,
    sharedFocusSeconds: Int,
    sharedWorkDur: Int,
    sharedBreakDur: Int,
    timerStyle: TimerFaceStyle,
    chatThemeId: String,
    onSelectChatTheme: (String) -> Unit,
    onSetSharedWorkDur: (Int) -> Unit,
    onSetSharedBreakDur: (Int) -> Unit,
    onStartShared: () -> Unit,
    onPauseShared: () -> Unit,
    onResumeShared: () -> Unit,
    onEndShared: () -> Unit,
    onOpenSharedFullscreen: () -> Unit,
    onOpenPersonalFullscreen: () -> Unit,
    onSelectMode: (String) -> Unit,
    onSelectSubject: (String) -> Unit,
    onAddSubject: (String, String, String) -> Unit,
    onStartPersonal: () -> Unit,
    onPausePersonal: () -> Unit,
    onStopPersonal: () -> Unit,
    onSendChat: (String, ReplyQuote?, List<String>, Boolean) -> Unit,
    onToggleMsgReaction: (RoomMessage, String) -> Unit,
    onSelectPeer: (RoomMember) -> Unit,
    nudgeCooldowns: Map<String, Long> = emptyMap(),
    onWakeNudge: (RoomMember) -> Unit = {},
) {
    val palette = FenrirTheme.palette
    val sf = activeRoom.sharedFocus
    val sfRunning = sf?.status == "running"
    val sfPaused = sf?.status == "paused"
    val sfIdle = sf == null || sf.status == "stopped"
    val sfTotal = if (sf != null) (if (sf.mode == "work") sf.workDuration else sf.breakDuration) * 60 else sharedWorkDur * 60

    val pStatus = timerState?.status ?: "stopped"
    val pRun = pStatus == "running"
    val pPaused = pStatus == "paused"
    val pIdle = pStatus == "stopped"
    val activeSubs = subjects.filter { !it.archived }
    val activeSub = activeSubs.firstOrNull { it.id == selectedSubjectId }

    var addSubjectOpen by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        EditorialCard(
            containerColor = palette.surface,
            contentPadding = PaddingValues(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        MonoLabel(text = "Broadcasts to Peers")
                        Text("My Room Timer", style = MaterialTheme.typography.titleLarge, color = palette.ink)
                    }
                    EditorialOutlinedButton(
                        onClick = onOpenPersonalFullscreen,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Outlined.Fullscreen, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Full-screen", style = MaterialTheme.typography.bodySmall)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("pomodoro", "stopwatch").forEach { m ->
                        val active = selectedMode == m
                        Surface(
                            onClick = { if (pIdle) onSelectMode(m) },
                            shape = CircleShape,
                            color = if (active) palette.highlight else palette.surfaceSoft,
                            border = BorderStroke(1.dp, if (active) palette.line else palette.lineSubtle),
                        ) {
                            Text(
                                text = m.replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            )
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    activeSubs.forEach { sub ->
                        val chosen = sub.id == selectedSubjectId
                        Surface(
                            onClick = { if (pIdle) onSelectSubject(sub.id) },
                            shape = CircleShape,
                            color = if (chosen) palette.accentSoft else palette.surfaceSoft,
                            border = BorderStroke(1.dp, if (chosen) palette.line else palette.lineSubtle),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(parseHexColor(sub.color))
                                )
                                Text(sub.name, style = MaterialTheme.typography.bodySmall, color = palette.ink)
                            }
                        }
                    }
                    Surface(
                        onClick = { if (pIdle) addSubjectOpen = true },
                        shape = CircleShape,
                        color = palette.surfaceSoft,
                        border = BorderStroke(1.dp, palette.line.copy(alpha = 0.4f)),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Outlined.Add, null, modifier = Modifier.size(14.dp), tint = palette.ink)
                            Text(" Subject", style = MaterialTheme.typography.bodySmall, color = palette.ink)
                        }
                    }
                }

                TimerPresentation(
                    seconds = personalDisplaySeconds,
                    totalSeconds = if (selectedMode == "pomodoro") selectedDurationMin * 60 else 0,
                    style = timerStyle,
                    modeLabel = if (selectedMode == "pomodoro") "Focus" else "Stopwatch",
                    contextLabel = activeSub?.name,
                    isRunning = pRun,
                    isPaused = pPaused,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (pIdle) {
                        ClayButton(
                            onClick = onStartPersonal,
                            enabled = selectedSubjectId != null,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.PlayArrow, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Start Personal Timer", fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        ClayButton(
                            onClick = { if (pRun) onPausePersonal() else onStartPersonal() },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(if (pRun) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (pRun) "Pause" else "Resume", fontWeight = FontWeight.SemiBold)
                        }
                        EditorialOutlinedButton(onClick = onStopPersonal) {
                            Icon(Icons.Outlined.Stop, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save")
                        }
                    }
                }
            }
        }

        MonoLabel(text = "Room Peers (${members.size})")
        var peerTickMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
        val hasRunningPeer = members.any { it.timerStatus == "running" }
        LaunchedEffect(hasRunningPeer) {
            peerTickMs = System.currentTimeMillis()
            while (hasRunningPeer) {
                delay(250L)
                peerTickMs = System.currentTimeMillis()
            }
        }
        members.forEach { member ->
            MemberLiveRowCard(
                member = member,
                nowMs = peerTickMs,
                isCurrentUser = member.userId == currentUid,
                nudgeCooldownUntil = nudgeCooldowns[member.userId] ?: 0L,
                onWakeNudge = { onWakeNudge(member) },
                onClick = { onSelectPeer(member) },
            )
        }

        RoomChatTab(
            room = activeRoom,
            currentUid = currentUid,
            members = members,
            messages = messages,
            chatThemeId = chatThemeId,
            onSelectChatTheme = onSelectChatTheme,
            onSend = onSendChat,
            onReact = onToggleMsgReaction,
        )

        EditorialCard(
            containerColor = palette.surface,
            contentPadding = PaddingValues(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        MonoLabel(text = "Synchronized Clock")
                        Text("Shared Room Focus", style = MaterialTheme.typography.titleLarge, color = palette.ink)
                    }
                    EditorialOutlinedButton(
                        onClick = onOpenSharedFullscreen,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Outlined.Fullscreen, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Full-screen", style = MaterialTheme.typography.bodySmall)
                    }
                }

                TimerPresentation(
                    seconds = if (sfIdle) sharedWorkDur * 60 else sharedFocusSeconds,
                    totalSeconds = sfTotal,
                    style = timerStyle,
                    modeLabel = if (sfIdle) "Shared Pomodoro" else "${if (sf?.mode == "break") "Break" else "Focus"} · Cycle ${(sf?.cycleCount ?: 0) + 1}",
                    contextLabel = activeRoom.name,
                    isRunning = sfRunning,
                    isPaused = sfPaused,
                    isBreak = sf?.mode == "break",
                )

                if (isOwner) {
                    if (sfIdle) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = sharedWorkDur.toString(),
                                onValueChange = { it.toIntOrNull()?.let(onSetSharedWorkDur) },
                                label = { Text("Focus min") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = sharedBreakDur.toString(),
                                onValueChange = { it.toIntOrNull()?.let(onSetSharedBreakDur) },
                                label = { Text("Break min") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        ClayButton(onClick = onStartShared, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Outlined.PlayArrow, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Start together", fontWeight = FontWeight.SemiBold)
                        }
                    } else if (sfRunning) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            EditorialOutlinedButton(onClick = onPauseShared, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Outlined.Pause, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Pause")
                            }
                            EditorialOutlinedButton(onClick = onEndShared) {
                                Icon(Icons.Outlined.Stop, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("End")
                            }
                        }
                    } else if (sfPaused) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ClayButton(onClick = onResumeShared, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Outlined.PlayArrow, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Resume", fontWeight = FontWeight.SemiBold)
                            }
                            EditorialOutlinedButton(onClick = onEndShared) {
                                Icon(Icons.Outlined.Refresh, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Reset")
                            }
                        }
                    }
                } else {
                    Text(
                        text = if (sfIdle) "Waiting for room owner to start a shared session."
                        else "Synced with owner clock — open Full-screen above for distraction-free focus.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkMuted,
                    )
                }
            }
        }
    }

    if (addSubjectOpen) {
        SubjectEditorDialog(
            title = "Add Subject",
            initialName = "",
            initialColor = "#F36B32",
            initialPriority = "medium",
            showPriority = false,
            onDismiss = { addSubjectOpen = false },
            onSave = { n, c, p ->
                onAddSubject(n, c, p)
                addSubjectOpen = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemberLiveRowCard(
    member: RoomMember,
    nowMs: Long,
    isCurrentUser: Boolean,
    nudgeCooldownUntil: Long,
    onWakeNudge: () -> Unit,
    onClick: () -> Unit,
) {
    val palette = FenrirTheme.palette
    val running = member.timerStatus == "running"
    val paused = member.timerStatus == "paused"
    val effStatus = StudyTimeEngine.getEffectiveMemberStatus(member, nowMs)
    val todaySec = StudyTimeEngine.getEffectiveMemberTodaySeconds(member, nowMs)

    val startMs = when {
        !member.startedAt.isNullOrBlank() -> StudyTimeEngine.parseIsoMillis(member.startedAt)
        else -> member.clientStartedAtMs
    }.let { if (it > 0L) it else member.clientStartedAtMs }

    val elapsed = if (running && startMs > 0L) {
        val delta = ((nowMs - startMs) / 1000.0).coerceAtLeast(0.0)
        member.accumulatedTime + delta
    } else {
        member.accumulatedTime
    }
    val liveSec = if (member.timerMode == "pomodoro" && member.initialDuration > 0) {
        val rem = (member.initialDuration - elapsed).coerceAtLeast(0.0)
        if (rem <= 0.0) 0 else ceil(rem).toInt()
    } else {
        floor(elapsed).toInt().coerceAtLeast(0)
    }
    val isDeepFocus = running && elapsed >= 2400.0
    val nudgeLocked = nudgeCooldownUntil > nowMs
    val ddayBadge = member.mainDdayDate?.takeIf { it.isNotBlank() && !member.mainDdayTitle.isNullOrBlank() }?.let {
        "${StudyTimeEngine.formatDdayBadge(it).second} · ${member.mainDdayTitle}"
    }

    EditorialCard(
        onClick = onClick,
        containerColor = if (running) palette.surface else palette.surfaceSoft,
        contentPadding = PaddingValues(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = when (effStatus) {
                        "studying" -> palette.accent
                        "break" -> palette.highlight
                        else -> palette.surfaceMuted
                    },
                    border = BorderStroke(1.dp, palette.line),
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = member.displayName.take(2).uppercase().ifBlank { "?" },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.ink,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = member.displayName.ifBlank { "Member" },
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when (effStatus) {
                            "studying" -> "${member.subjectName ?: "Studying"} · Live · Today ${formatDurationShort(todaySec)}"
                            "break" -> "${member.subjectName ?: "Paused"} · Paused · Today ${formatDurationShort(todaySec)}"
                            "offline" -> "Offline · Today ${formatDurationShort(todaySec)}"
                            else -> "Idle · Today ${formatDurationShort(todaySec)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkMuted,
                    )
                }
                if (running || paused) {
                    Surface(
                        shape = CircleShape,
                        color = if (running) palette.highlight else palette.surfaceMuted,
                        border = BorderStroke(1.dp, palette.line),
                    ) {
                        Text(
                            text = formatClockHms(liveSec),
                            style = TabularMonoStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                            color = palette.ink,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                } else if (!isCurrentUser) {
                    Surface(
                        onClick = { if (!nudgeLocked) onWakeNudge() },
                        shape = CircleShape,
                        color = if (nudgeLocked) palette.surfaceMuted else palette.surface,
                        border = BorderStroke(1.dp, palette.line.copy(alpha = if (nudgeLocked) 0.25f else 0.7f)),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Outlined.NotificationsActive, null, tint = if (nudgeLocked) palette.inkMuted else palette.accent, modifier = Modifier.size(13.dp))
                            Text(
                                text = if (nudgeLocked) "Nudged" else "Nudge",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (nudgeLocked) palette.inkMuted else palette.ink,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            if (isDeepFocus || member.isDayOffToday || ddayBadge != null) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (isDeepFocus) {
                        EditorialPill(text = "Deep ${(elapsed / 60).toInt()}m+", containerColor = palette.accentSoft)
                    }
                    if (member.isDayOffToday) {
                        EditorialPill(text = "Day Off", containerColor = palette.surfaceMuted)
                    }
                    if (ddayBadge != null) {
                        EditorialPill(text = ddayBadge, containerColor = palette.highlight)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoomSettingsModal(
    room: StudyRoom,
    chatThemeId: String,
    members: List<RoomMember>,
    onDismiss: () -> Unit,
    onSaveSettings: (String, String, String) -> Unit,
    onSelectTheme: (String) -> Unit,
    onKickMember: (String) -> Unit,
    onDeleteRoom: () -> Unit,
) {
    val palette = FenrirTheme.palette
    var name by remember { mutableStateOf(room.name) }
    var desc by remember { mutableStateOf(room.description) }
    var pass by remember { mutableStateOf(room.password) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Room Settings", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Room Name") }, singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                OutlinedTextField(
                    value = pass,
                    onValueChange = { pass = it },
                    label = { Text("Password (blank = none)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                )

                MonoLabel(text = "Chat Palette")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ROOM_CHAT_THEMES.forEach { t ->
                        val active = chatThemeId == t.id
                        Surface(
                            onClick = { onSelectTheme(t.id) },
                            shape = CircleShape,
                            color = if (active) palette.highlight else palette.surfaceSoft,
                            border = BorderStroke(1.dp, if (active) palette.line else palette.lineSubtle),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Box(Modifier.size(10.dp).clip(CircleShape).background(t.resolvedOwnBg(palette.isDark)))
                                Text(t.label, style = MaterialTheme.typography.bodySmall, color = palette.ink)
                            }
                        }
                    }
                }

                MonoLabel(text = "Members (${members.size})")
                members.forEach { m ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(m.displayName, style = MaterialTheme.typography.bodySmall, color = palette.ink)
                        if (m.role != "owner") {
                            TextButton(onClick = { onKickMember(m.userId) }) {
                                Text("Remove", color = palette.danger)
                            }
                        } else {
                            EditorialPill(text = "Owner")
                        }
                    }
                }

                HairlineDivider()
                TextButton(onClick = onDeleteRoom) {
                    Text("Delete Room Permanently", color = palette.danger, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {
            ClayButton(onClick = { onSaveSettings(name, desc, pass) }) { Text("Save Changes") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
private fun PeerProfileModal(member: RoomMember, onDismiss: () -> Unit) {
    val palette = FenrirTheme.palette
    val nowMs = System.currentTimeMillis()
    val keys = remember(nowMs) { StudyTimeEngine.getPeriodKeys(nowMs) }
    val todaySec = StudyTimeEngine.getEffectiveMemberPeriodStats(member, "today", nowMs).first
    val weekSec = StudyTimeEngine.getEffectiveMemberPeriodStats(member, "weekly", nowMs).first
    val level = calculateUserLevel(member.allTimeSeconds, member.allTimeSessions)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(member.displayName.ifBlank { "Member" }, fontWeight = FontWeight.Bold)
                EditorialPill(text = "Lv $level", containerColor = palette.highlight)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatMiniBox("Today", formatDurationShort(todaySec), Modifier.weight(1f))
                    StatMiniBox("Week", formatDurationShort(weekSec), Modifier.weight(1f))
                    StatMiniBox("All-Time", formatDurationShort(member.allTimeSeconds), Modifier.weight(1f))
                }
                val freshBreakdown = member.todayStatsDate.isBlank() || member.todayStatsDate == keys.todayDateKey
                if (freshBreakdown && member.todaySubjectBreakdown.isNotEmpty()) {
                    MonoLabel(text = "Today's Subjects")
                    member.todaySubjectBreakdown.forEach { b ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(parseHexColor(b.color)))
                                Text(b.name, style = MaterialTheme.typography.bodySmall, color = palette.ink)
                            }
                            Text(formatDurationShort(b.seconds), style = TabularMonoStyle.copy(fontSize = 12.sp), color = palette.ink)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
private fun StatMiniBox(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = FenrirTheme.palette
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = palette.surfaceSoft,
        border = BorderStroke(1.dp, palette.line.copy(alpha = 0.25f)),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            MonoLabel(text = label)
            Spacer(Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.ink)
        }
    }
}
