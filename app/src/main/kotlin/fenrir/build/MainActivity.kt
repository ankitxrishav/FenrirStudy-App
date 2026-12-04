package fenrir.build

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import fenrir.build.data.model.FullscreenTone
import fenrir.build.data.model.TimerFaceStyle
import fenrir.build.data.model.formatClockHms
import fenrir.build.ui.FullscreenContext
import fenrir.build.ui.MainViewModel
import fenrir.build.ui.SecondaryRoute
import fenrir.build.ui.TopTab
import fenrir.build.ui.screens.DashboardScreen
import fenrir.build.ui.screens.FocusGuardScreen
import fenrir.build.ui.screens.GoalsScreen
import fenrir.build.ui.screens.HistoryScreen
import fenrir.build.ui.screens.LoginScreen
import fenrir.build.ui.screens.MoreHubScreen
import fenrir.build.ui.screens.RoomWorkspaceScreen
import fenrir.build.ui.screens.RoutineScreen
import fenrir.build.ui.screens.SettingsScreen
import fenrir.build.ui.screens.SubjectsScreen
import fenrir.build.ui.screens.TimerScreen
import fenrir.build.ui.theme.FenrirStudyTheme
import fenrir.build.ui.theme.FenrirTheme
import fenrir.build.ui.theme.HairlineDivider
import fenrir.build.ui.theme.MonoLabel
import fenrir.build.ui.theme.TabularMonoStyle
import fenrir.build.ui.timer.FullscreenTimerOverlay

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
        const val EXTRA_ROOM_ID = "extra_room_id"
    }

    private val viewModel: MainViewModel by viewModels()
    private val deepLinkTabState = mutableStateOf<TopTab?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        parseDeepLink(intent)

        setContent {
            val prefs by viewModel.prefs.collectAsState()
            val deepLinkTab by deepLinkTabState

            FenrirStudyTheme(darkTheme = prefs.darkTheme) {
                FenrirAppRoot(
                    viewModel = viewModel,
                    deepLinkTab = deepLinkTab,
                    onConsumeDeepLink = { deepLinkTabState.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseDeepLink(intent)
    }

    private fun parseDeepLink(intent: Intent?) {
        val raw = intent?.getStringExtra(EXTRA_OPEN_TAB) ?: return
        val tab = when (raw.lowercase()) {
            "room" -> TopTab.ROOM
            "timer" -> TopTab.TIMER
            "overview" -> TopTab.OVERVIEW
            "routine" -> TopTab.ROUTINE
            "more" -> TopTab.MORE
            else -> null
        }
        if (tab != null) deepLinkTabState.value = tab
    }
}

@Composable
private fun FenrirAppRoot(
    viewModel: MainViewModel,
    deepLinkTab: TopTab?,
    onConsumeDeepLink: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? MainActivity
    val palette = FenrirTheme.palette

    val authInitialized by viewModel.authInitialized.collectAsState()
    val authUser by viewModel.authUser.collectAsState()
    val statusBanner by viewModel.statusBanner.collectAsState()
    val prefs by viewModel.prefs.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()
    val subjects by viewModel.subjects.collectAsState()
    val sessions by viewModel.sessions.collectAsState()
    val timerState by viewModel.timerState.collectAsState()
    val habits by viewModel.habits.collectAsState()
    val habitLogs by viewModel.habitLogs.collectAsState()
    val studyTodos by viewModel.studyTodos.collectAsState()
    val effectiveChatTheme by viewModel.effectiveChatTheme.collectAsState()
    val activeRoom by viewModel.activeRoom.collectAsState()
    val roomMembers by viewModel.roomMembers.collectAsState()
    val roomMessages by viewModel.roomMessages.collectAsState()
    val roomChallenges by viewModel.roomChallenges.collectAsState()
    val roomChallengeProgress by viewModel.roomChallengeProgress.collectAsState()
    val roomGoals by viewModel.roomGoals.collectAsState()
    val roomPairs by viewModel.roomPairs.collectAsState()
    val roomRecentSessions by viewModel.roomRecentSessions.collectAsState()
    val roomReactions by viewModel.roomReactions.collectAsState()
    val selectedMode by viewModel.selectedMode.collectAsState()
    val selectedDurationMin by viewModel.selectedDurationMin.collectAsState()
    val selectedSubjectId by viewModel.selectedSubjectId.collectAsState()
    val displaySeconds by viewModel.displaySeconds.collectAsState()
    val sharedFocusSeconds by viewModel.sharedFocusSeconds.collectAsState()
    val sharedWorkDur by viewModel.sharedWorkDurInput.collectAsState()
    val sharedBreakDur by viewModel.sharedBreakDurInput.collectAsState()
    val fullscreenContext by viewModel.fullscreenContext.collectAsState()
    val initialTabResolved by viewModel.initialTabResolved.collectAsState()
    val ambientPreset by viewModel.ambientPreset.collectAsState()
    val ambientVolume by viewModel.ambientVolume.collectAsState()
    val wakeNudgeCooldowns by viewModel.wakeNudgeCooldowns.collectAsState()

    var currentTab by remember { mutableStateOf(TopTab.ROOM) }
    var appliedInitialTab by remember { mutableStateOf(false) }
    var secondaryRoute by remember { mutableStateOf<SecondaryRoute?>(null) }
    var askedNotifications by remember { mutableStateOf(false) }
    var isAppForeground by remember { mutableStateOf(true) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) isAppForeground = true
            else if (event == Lifecycle.Event.ON_PAUSE) isAppForeground = false
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(isAppForeground, currentTab, secondaryRoute, fullscreenContext) {
        val viewingRoom = isAppForeground &&
            currentTab == TopTab.ROOM &&
            secondaryRoute == null &&
            fullscreenContext == null
        viewModel.setViewingRoomChat(viewingRoom)
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { },
    )

    LaunchedEffect(authUser) {
        if (authUser != null && !askedNotifications && Build.VERSION.SDK_INT >= 33) {
            askedNotifications = true
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (authUser == null) {
            appliedInitialTab = false
            secondaryRoute = null
        }
    }

    LaunchedEffect(initialTabResolved) {
        val resolved = initialTabResolved
        if (resolved != null && !appliedInitialTab) {
            currentTab = resolved
            appliedInitialTab = true
        }
    }

    LaunchedEffect(deepLinkTab) {
        if (deepLinkTab != null) {
            currentTab = deepLinkTab
            secondaryRoute = null
            onConsumeDeepLink()
        }
    }

    BackHandler(enabled = secondaryRoute != null && fullscreenContext == null) {
        secondaryRoute = null
    }

    if (!authInitialized) {
        Box(
            modifier = Modifier.fillMaxSize().background(palette.page),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("fenrirstudy", style = MaterialTheme.typography.headlineLarge, color = palette.ink, fontWeight = FontWeight.Bold)
                MonoLabel(text = "Syncing study workspace")
            }
        }
        return
    }

    if (authUser == null) {
        LoginScreen(
            errorMessage = statusBanner,
            onDismissError = { viewModel.clearBanner() },
            onGoogleSignIn = { act -> viewModel.signInWithGoogle(act) },
            onEmailSignIn = { email, pass -> viewModel.signInWithEmail(email, pass) },
            onEmailSignUp = { name, email, pass -> viewModel.signUpWithEmail(name, email, pass) },
        )
        return
    }

    val timerStatus = timerState?.status ?: "stopped"
    val isStudying = timerStatus == "running"
    val timerStyle = TimerFaceStyle.fromId(prefs.timerStyle)
    val fullscreenTone = FullscreenTone.fromId(prefs.fullscreenTone)

    Box(modifier = Modifier.fillMaxSize().background(palette.page)) {
        Scaffold(
            containerColor = palette.page,
            topBar = {
                Column(modifier = Modifier.fillMaxWidth().background(palette.surface).safeDrawingPadding()) {
                    val sec = secondaryRoute
                    if (sec != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = { secondaryRoute = null }) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", tint = palette.ink)
                            }
                            Text(sec.title, style = MaterialTheme.typography.titleLarge, color = palette.ink, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        WorkspaceTopBar(
                            isTimerActive = timerStatus == "running" || timerStatus == "paused",
                            isRunning = isStudying,
                            displaySeconds = displaySeconds,
                            darkTheme = prefs.darkTheme,
                            onTimerPillClick = {
                                secondaryRoute = null
                                currentTab = TopTab.TIMER
                            },
                            onToggleTheme = { viewModel.toggleTheme() },
                        )
                    }
                    HairlineDivider(subtle = false)
                    statusBanner?.let { msg ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = palette.highlight,
                            border = BorderStroke(1.dp, palette.line),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(msg, style = MaterialTheme.typography.bodySmall, color = palette.ink, modifier = Modifier.weight(1f))
                                IconButton(onClick = { viewModel.clearBanner() }, modifier = Modifier.size(22.dp)) {
                                    Icon(Icons.Outlined.Close, "Dismiss", tint = palette.ink, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (secondaryRoute == null) {
                    Column(modifier = Modifier.background(palette.surface)) {
                        HairlineDivider(subtle = false)
                        NavigationBar(
                            containerColor = palette.surface,
                            tonalElevation = 0.dp,
                        ) {
                            val navTabs = listOf(
                                Triple(TopTab.ROOM, Icons.Outlined.Groups, "Room"),
                                Triple(TopTab.TIMER, Icons.Outlined.Timer, "Timer"),
                                Triple(TopTab.OVERVIEW, Icons.Outlined.BarChart, "Overview"),
                                Triple(TopTab.ROUTINE, Icons.Outlined.Checklist, "Routine"),
                                Triple(TopTab.MORE, Icons.Outlined.MoreHoriz, "More"),
                            )
                            navTabs.forEach { (tab, icon, label) ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = palette.ink,
                                        selectedTextColor = palette.ink,
                                        indicatorColor = palette.accentSoft,
                                        unselectedIconColor = palette.inkMuted,
                                        unselectedTextColor = palette.inkMuted,
                                    ),
                                )
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                val activeSecondary = secondaryRoute
                if (activeSecondary != null) {
                    when (activeSecondary) {
                        SecondaryRoute.FOCUS_GUARD -> FocusGuardScreen(
                            focusGuardEnabled = prefs.focusGuardEnabled,
                            allowedPackages = prefs.allowedPackages,
                            onToggleGuard = { viewModel.toggleFocusGuard(it) },
                            onToggleAllowedApp = { viewModel.toggleAllowedApp(it) },
                        )
                        SecondaryRoute.SUBJECTS -> SubjectsScreen(
                            subjects = subjects,
                            sessions = sessions,
                            onAddSubject = { n, c, p -> viewModel.addSubject(n, c, p) },
                            onUpdateSubject = { id, n, c, p -> viewModel.updateSubject(id, n, c, p) },
                            onToggleArchive = { viewModel.toggleArchiveSubject(it) },
                            onDeleteSubject = { viewModel.deleteSubject(it) },
                        )
                        SecondaryRoute.GOALS -> GoalsScreen(
                            userProfile = userProfile,
                            sessions = sessions,
                            onSaveDailyTarget = { viewModel.saveDailyTargetHours(it) },
                            onAddDday = { t, d -> viewModel.addDday(t, d) },
                            onPinDday = { viewModel.pinMainDday(it) },
                            onDeleteDday = { viewModel.deleteDday(it) },
                        )
                        SecondaryRoute.HISTORY -> HistoryScreen(
                            sessions = sessions,
                            subjects = subjects,
                            dayMeta = userProfile?.dayMeta ?: emptyMap(),
                            targetHours = userProfile?.settings?.studyTargetHours ?: 2.0,
                            ddays = userProfile?.ddays ?: emptyList(),
                            onToggleDayOff = { dk, off, reason -> viewModel.toggleDayOff(dk, off, reason) },
                            onSaveDiary = { dk, r, c -> viewModel.saveClosingDiary(dk, r, c) },
                            onAddBreakLog = { dk, st, et, tag -> viewModel.addBreakLog(dk, st, et, tag) },
                            onAddManualSession = { sid, dk, st, et -> viewModel.addManualStudySession(sid, dk, st, et) },
                            onExportCsv = { if (activity != null) viewModel.shareYptStudyReportCsv(activity) },
                        )
                        SecondaryRoute.SETTINGS -> SettingsScreen(
                            userProfile = userProfile,
                            prefs = prefs,
                            onSaveSettings = { viewModel.saveAllSettings(it) },
                            onToggleDarkTheme = { viewModel.toggleTheme() },
                            onSelectTimerStyle = { viewModel.setTimerStyle(it) },
                            onExport = { asJson ->
                                if (activity != null) viewModel.shareSessionsExport(activity, asJson)
                            },
                            onSignOut = { viewModel.signOut() },
                        )
                    }
                } else {
                    when (currentTab) {
                        TopTab.ROOM -> RoomWorkspaceScreen(
                            currentUid = authUser!!.uid,
                            activeRoom = activeRoom,
                            members = roomMembers,
                            messages = roomMessages,
                            challenges = roomChallenges,
                            challengeProgress = roomChallengeProgress,
                            goals = roomGoals,
                            pairs = roomPairs,
                            recentSessions = roomRecentSessions,
                            sessionReactions = roomReactions,
                            subjects = subjects,
                            selectedSubjectId = selectedSubjectId,
                            personalDisplaySeconds = displaySeconds,
                            timerState = timerState,
                            selectedMode = selectedMode,
                            selectedDurationMin = selectedDurationMin,
                            sharedFocusSeconds = sharedFocusSeconds,
                            sharedWorkDur = sharedWorkDur,
                            sharedBreakDur = sharedBreakDur,
                            timerStyle = timerStyle,
                            chatThemeId = effectiveChatTheme,
                            onCreateRoom = { n, d, p -> viewModel.createRoom(n, d, p) },
                            onJoinRoom = { c, p -> viewModel.joinRoom(c, p) },
                            onLeaveRoom = { viewModel.leaveActiveRoom() },
                            onUpdateRoomSettings = { n, d, p -> viewModel.updateRoomSettings(n, d, p) },
                            onUpdateRoomTheme = { viewModel.updateRoomTheme(it) },
                            onKickMember = { viewModel.kickMember(it) },
                            onDeleteRoom = { viewModel.deleteActiveRoom() },
                            onSetSharedWorkDur = { viewModel.setSharedWorkDur(it) },
                            onSetSharedBreakDur = { viewModel.setSharedBreakDur(it) },
                            onStartShared = { viewModel.startSharedFocus() },
                            onPauseShared = { viewModel.pauseSharedFocus() },
                            onResumeShared = { viewModel.resumeSharedFocus() },
                            onEndShared = { viewModel.endSharedFocus() },
                            onOpenSharedFullscreen = { viewModel.openFullscreen(FullscreenContext.ROOM_SHARED) },
                            onOpenPersonalFullscreen = { viewModel.openFullscreen(FullscreenContext.ROOM_PERSONAL) },
                            onSelectMode = { viewModel.selectMode(it) },
                            onSelectSubject = { viewModel.selectSubject(it) },
                            onAddSubject = { n, c, p -> viewModel.addSubject(n, c, p) },
                            onStartPersonal = { viewModel.startOrResumeTimer() },
                            onPausePersonal = { viewModel.pauseTimer() },
                            onStopPersonal = { viewModel.stopAndSaveTimer("stopped") },
                            onSendChat = { t, r, mentions, forcePing ->
                                viewModel.sendChatMessage(t, r, mentions, forcePing)
                            },
                            onToggleMsgReaction = { m, e -> viewModel.toggleMessageReaction(m, e) },
                            onCreateChallenge = { t, d, h, days -> viewModel.createChallenge(t, d, h, days) },
                            onJoinChallenge = { viewModel.joinChallenge(it) },
                            onAddGoal = { t, d -> viewModel.addRoomGoal(t, d) },
                            onToggleGoal = { viewModel.toggleRoomGoal(it) },
                            onPairUp = { viewModel.pairUp(it) },
                            onUnpair = { viewModel.unpair(it) },
                            onToggleSessionReaction = { sid, e, own -> viewModel.toggleSessionReaction(sid, e, own) },
                            nudgeCooldowns = wakeNudgeCooldowns,
                            onWakeNudge = { viewModel.sendWakeNudge(it) },
                        )
                        TopTab.TIMER -> TimerScreen(
                            displaySeconds = displaySeconds,
                            timerState = timerState,
                            selectedMode = selectedMode,
                            selectedDurationMin = selectedDurationMin,
                            selectedSubjectId = selectedSubjectId,
                            subjects = subjects,
                            timerStyle = timerStyle,
                            activeRoom = activeRoom,
                            focusGuardEnabled = prefs.focusGuardEnabled,
                            allowedAppCount = prefs.allowedPackages.size,
                            onSelectMode = { viewModel.selectMode(it) },
                            onSelectDuration = { viewModel.selectDuration(it) },
                            onSelectSubject = { viewModel.selectSubject(it) },
                            onSelectStyle = { viewModel.setTimerStyle(it) },
                            onAddSubject = { n, c, p -> viewModel.addSubject(n, c, p) },
                            onStartOrResume = { viewModel.startOrResumeTimer() },
                            onPause = { viewModel.pauseTimer() },
                            onStopAndSave = { viewModel.stopAndSaveTimer("stopped") },
                            onReset = { viewModel.resetTimer() },
                            onOpenFullscreen = { viewModel.openFullscreen(FullscreenContext.PERSONAL) },
                            onOpenRoom = { currentTab = TopTab.ROOM },
                            onOpenFocusGuard = { secondaryRoute = SecondaryRoute.FOCUS_GUARD },
                            userProfile = userProfile,
                            ambientPreset = ambientPreset,
                            ambientVolume = ambientVolume,
                            onSelectAmbient = { viewModel.selectAmbientPreset(it) },
                            onSetAmbientVolume = { viewModel.setAmbientVolume(it) },
                            onToggleTodo = { viewModel.toggleStudyTodo(it) },
                            studyTodos = studyTodos,
                            onOpenRoutineTodos = { currentTab = TopTab.ROUTINE },
                            onOpenGoalsDday = { secondaryRoute = SecondaryRoute.GOALS },
                        )
                        TopTab.OVERVIEW -> DashboardScreen(
                            userProfile = userProfile,
                            sessions = sessions,
                            subjects = subjects,
                            habits = habits,
                            habitLogs = habitLogs,
                            activeRoom = activeRoom,
                            studyTodos = studyTodos,
                            onOpenRoom = { currentTab = TopTab.ROOM },
                            onOpenTimer = { currentTab = TopTab.TIMER },
                            onOpenSubjects = { secondaryRoute = SecondaryRoute.SUBJECTS },
                            onOpenHistory = { secondaryRoute = SecondaryRoute.HISTORY },
                            onExportCsvReport = { if (activity != null) viewModel.shareYptStudyReportCsv(activity) },
                        )
                        TopTab.ROUTINE -> RoutineScreen(
                            habits = habits,
                            logs = habitLogs,
                            guideDismissed = prefs.routineGuideDismissed,
                            onDismissGuide = { viewModel.dismissRoutineGuide() },
                            onToggleHabit = { id, dk -> viewModel.toggleHabit(id, dk) },
                            onAddHabit = { n, cat, f, days, st, et -> viewModel.addHabit(n, cat, f, days, st, et) },
                            onEditHabit = { id, n, cat, f, days, st, et -> viewModel.editHabit(id, n, cat, f, days, st, et) },
                            onDeleteHabit = { viewModel.deleteHabit(it) },
                            onMoveHabit = { h, up -> viewModel.moveHabit(h, up) },
                            subjects = subjects,
                            studyTodos = studyTodos,
                            onAddTodo = { sid, text, dk -> viewModel.addStudyTodo(sid, text, dk) },
                            onToggleTodo = { viewModel.toggleStudyTodo(it) },
                            onDeleteTodo = { viewModel.deleteStudyTodo(it) },
                            onMoveUnfinishedToTomorrow = { viewModel.moveUnfinishedTodosToTomorrow(it) },
                        )
                        TopTab.MORE -> MoreHubScreen(
                            userProfile = userProfile,
                            level = viewModel.currentLevel(),
                            prefs = prefs,
                            subjectsCount = subjects.count { !it.archived },
                            sessionsCount = sessions.size,
                            onNavigate = { secondaryRoute = it },
                            onSignOut = { viewModel.signOut() },
                        )
                    }
                }
            }
        }

        fullscreenContext?.let { ctx ->
            if (ctx == FullscreenContext.ROOM_SHARED) {
                val room = activeRoom
                val sf = room?.sharedFocus
                val status = sf?.status ?: "stopped"
                val sfRunning = status == "running"
                val sfPaused = status == "paused"
                val sfIdle = status == "stopped"
                val isBreak = sf?.mode == "break"
                val isOwner = room?.ownerId == authUser?.uid
                val totalSec = (if (isBreak) sf?.breakDuration ?: sharedBreakDur else sf?.workDuration ?: sharedWorkDur) * 60
                val cycle = sf?.cycleCount ?: 0
                FullscreenTimerOverlay(
                    contextLabel = room?.name?.ifBlank { "Shared Room Timer" } ?: "Shared Room Timer",
                    badgeLabel = if (isBreak) "Break · Cycle $cycle" else "Work · Cycle $cycle",
                    seconds = sharedFocusSeconds,
                    totalSeconds = totalSec,
                    modeLabel = "Shared Pomodoro",
                    style = timerStyle,
                    tone = fullscreenTone,
                    isRunning = sfRunning,
                    isPaused = sfPaused,
                    isIdle = sfIdle,
                    isBreak = isBreak,
                    canControl = isOwner,
                    readOnlyHint = if (isOwner) null else "Synced with room host",
                    onSelectStyle = { viewModel.setTimerStyle(it) },
                    onSelectTone = { viewModel.setFullscreenTone(it) },
                    onStartOrResume = {
                        if (sfPaused) viewModel.resumeSharedFocus() else viewModel.startSharedFocus()
                    },
                    onPause = { viewModel.pauseSharedFocus() },
                    onStopAndSave = if (sfRunning || sfPaused) ({ viewModel.endSharedFocus() }) else null,
                    onReset = { viewModel.endSharedFocus() },
                    onExit = { viewModel.closeFullscreen() },
                    ambientPreset = ambientPreset,
                    ambientVolume = ambientVolume,
                    onSelectAmbient = { viewModel.selectAmbientPreset(it) },
                    onSetAmbientVolume = { viewModel.setAmbientVolume(it) },
                )
            } else {
                val activeSubName = subjects.firstOrNull { it.id == (selectedSubjectId ?: timerState?.subjectId) }?.name
                    ?: "Focus"
                val modeLabel = if (selectedMode == "pomodoro") "Pomodoro" else "Stopwatch"
                val totalSec = if (selectedMode == "pomodoro") {
                    timerState?.initialDuration?.takeIf { it > 0 && !timerState?.status.equals("stopped") }
                        ?: (selectedDurationMin * 60)
                } else 0
                FullscreenTimerOverlay(
                    contextLabel = activeSubName,
                    badgeLabel = if (ctx == FullscreenContext.ROOM_PERSONAL) {
                        "${activeRoom?.name ?: "Room"} · Personal"
                    } else modeLabel,
                    seconds = displaySeconds,
                    totalSeconds = totalSec,
                    modeLabel = modeLabel,
                    style = timerStyle,
                    tone = fullscreenTone,
                    isRunning = timerStatus == "running",
                    isPaused = timerStatus == "paused",
                    isIdle = timerStatus == "stopped",
                    isBreak = false,
                    canControl = true,
                    readOnlyHint = null,
                    onSelectStyle = { viewModel.setTimerStyle(it) },
                    onSelectTone = { viewModel.setFullscreenTone(it) },
                    onStartOrResume = { viewModel.startOrResumeTimer() },
                    onPause = { viewModel.pauseTimer() },
                    onStopAndSave = if (timerStatus == "running" || timerStatus == "paused") ({ viewModel.stopAndSaveTimer("stopped") }) else null,
                    onReset = { viewModel.resetTimer() },
                    onExit = { viewModel.closeFullscreen() },
                    ambientPreset = ambientPreset,
                    ambientVolume = ambientVolume,
                    onSelectAmbient = { viewModel.selectAmbientPreset(it) },
                    onSetAmbientVolume = { viewModel.setAmbientVolume(it) },
                )
            }
        }
    }
}

@Composable
private fun WorkspaceTopBar(
    isTimerActive: Boolean,
    isRunning: Boolean,
    displaySeconds: Int,
    darkTheme: Boolean,
    onTimerPillClick: () -> Unit,
    onToggleTheme: () -> Unit,
) {
    val palette = FenrirTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(palette.accent)
                    .border(1.dp, palette.line, CircleShape)
            )
            Text(
                text = "fenrirstudy",
                style = MaterialTheme.typography.titleLarge,
                color = palette.ink,
                fontWeight = FontWeight.Bold,
            )
        }

        if (isTimerActive) {
            Surface(
                onClick = onTimerPillClick,
                shape = CircleShape,
                color = if (isRunning) palette.highlight else palette.surfaceSoft,
                border = BorderStroke(1.dp, palette.line),
                modifier = Modifier.padding(end = 6.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isRunning) palette.accent else palette.inkMuted)
                    )
                    Text(
                        text = formatClockHms(displaySeconds),
                        style = TabularMonoStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                        color = palette.ink,
                    )
                }
            }
        }

        IconButton(onClick = onToggleTheme, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = if (darkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                contentDescription = "Toggle Theme",
                tint = palette.ink,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}
