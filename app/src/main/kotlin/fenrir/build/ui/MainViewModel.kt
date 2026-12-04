package fenrir.build.ui

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.messaging.FirebaseMessaging
import fenrir.build.FenrirApplication
import fenrir.build.blocker.FocusGuardManager
import fenrir.build.data.firebase.FenrirRepository
import fenrir.build.data.model.AccountabilityPair
import fenrir.build.data.model.BreakLog
import fenrir.build.data.model.DayMetaRecord
import fenrir.build.data.model.DdayItem
import fenrir.build.data.model.FullscreenTone
import fenrir.build.data.model.Habit
import fenrir.build.data.model.HabitLog
import fenrir.build.data.model.ReplyQuote
import fenrir.build.data.model.RoomChallenge
import fenrir.build.data.model.RoomChallengeProgress
import fenrir.build.data.model.RoomGoal
import fenrir.build.data.model.RoomMember
import fenrir.build.data.model.RoomMessage
import fenrir.build.data.model.SessionReaction
import fenrir.build.data.model.StudyRoom
import fenrir.build.data.model.StudySegment
import fenrir.build.data.model.StudySession
import fenrir.build.data.model.StudyTimeEngine
import fenrir.build.data.model.StudyTodo
import fenrir.build.data.model.Subject
import fenrir.build.data.model.TimerFaceStyle
import fenrir.build.data.model.TimerState
import fenrir.build.data.model.UserProfile
import fenrir.build.data.model.UserSettings
import fenrir.build.data.model.calculateUserLevel
import fenrir.build.data.prefs.LocalAppPrefs
import fenrir.build.service.AmbientSoundPlayer
import fenrir.build.service.AmbientSoundPreset
import fenrir.build.service.RoomNotificationHelper
import fenrir.build.service.StudyingForegroundService
import fenrir.build.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

enum class TopTab(val route: String, val label: String) {
    ROOM("room", "Room"),
    TIMER("timer", "Timer"),
    OVERVIEW("overview", "Overview"),
    ROUTINE("routine", "Routine"),
    MORE("more", "More"),
}

enum class SecondaryRoute(val route: String, val title: String) {
    FOCUS_GUARD("focus_guard", "Focus Guard & Apps"),
    SUBJECTS("subjects", "Subjects"),
    GOALS("goals", "Daily Goals"),
    HISTORY("history", "History"),
    SETTINGS("settings", "Settings"),
}

enum class FullscreenContext {
    PERSONAL,
    ROOM_PERSONAL,
    ROOM_SHARED,
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as FenrirApplication
    private val authRepo = app.authRepo
    private val repo = app.fenrirRepo
    private val localStore = app.localStore
    val prefsRepo = app.prefsRepo

    val authUser: StateFlow<FirebaseUser?> = authRepo.observeAuthState()
        .stateIn(viewModelScope, SharingStarted.Eagerly, authRepo.currentUser)

    val prefs: StateFlow<LocalAppPrefs> = prefsRepo.prefsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, LocalAppPrefs())

    private val _authInitialized = MutableStateFlow(false)
    val authInitialized: StateFlow<Boolean> = _authInitialized.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    val userProfile: StateFlow<UserProfile?> = authUser
        .flatMapLatest { u -> if (u == null) flowOf(null) else repo.observeUser(u.uid) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val subjects: StateFlow<List<Subject>> = authUser
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else repo.observeSubjects(u.uid) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val remoteSessions: StateFlow<List<StudySession>> = authUser
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else repo.observeSessions(u.uid) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val localSessions: StateFlow<List<StudySession>> = authUser
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else localStore.observeSessions(u.uid) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val sessions: StateFlow<List<StudySession>> = combine(localSessions, remoteSessions) { local, remote ->
        val merged = LinkedHashMap<String, StudySession>()
        remote.forEach { s ->
            val key = s.clientSessionId?.takeIf { it.isNotBlank() } ?: s.id
            merged[key] = s
        }
        local.forEach { s ->
            val key = s.clientSessionId?.takeIf { it.isNotBlank() } ?: s.id
            merged.putIfAbsent(key, s)
        }
        merged.values.sortedByDescending { it.startTime }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _localTimerState = MutableStateFlow<TimerState?>(null)
    val timerState: StateFlow<TimerState?> = _localTimerState.asStateFlow()

    val habits: StateFlow<List<Habit>> = authUser
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else repo.observeHabits(u.uid) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val habitLogs: StateFlow<List<HabitLog>> = authUser
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else repo.observeHabitLogs(u.uid) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val myRoomIds: StateFlow<List<String>> = authUser
        .flatMapLatest { u -> if (u == null) flowOf(emptyList()) else repo.observeMyRoomIds(u.uid) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val activeRoomId: StateFlow<String?> = combine(myRoomIds, prefs) { ids, p ->
        ids.firstOrNull() ?: p.activeRoomId?.takeIf { ids.isEmpty() }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val activeRoom: StateFlow<StudyRoom?> = myRoomIds
        .flatMapLatest { ids ->
            val id = ids.firstOrNull()
            if (id.isNullOrBlank()) flowOf(null) else repo.observeRoom(id)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val roomMembers: StateFlow<List<RoomMember>> = activeRoom
        .flatMapLatest { room -> if (room == null) flowOf(emptyList()) else repo.observeRoomMembers(room.id) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val roomMessages: StateFlow<List<RoomMessage>> = activeRoom
        .flatMapLatest { room -> if (room == null) flowOf(emptyList()) else repo.observeRoomMessages(room.id) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val roomChallenges: StateFlow<List<RoomChallenge>> = activeRoom
        .flatMapLatest { room -> if (room == null) flowOf(emptyList()) else repo.observeRoomChallenges(room.id) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val roomChallengeProgress: StateFlow<List<RoomChallengeProgress>> = activeRoom
        .flatMapLatest { room -> if (room == null) flowOf(emptyList()) else repo.observeChallengeProgress(room.id) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val roomGoals: StateFlow<List<RoomGoal>> = activeRoom
        .flatMapLatest { room -> if (room == null) flowOf(emptyList()) else repo.observeRoomGoals(room.id) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val roomPairs: StateFlow<List<AccountabilityPair>> = activeRoom
        .flatMapLatest { room -> if (room == null) flowOf(emptyList()) else repo.observePairs(room.id) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val roomReactions: StateFlow<List<SessionReaction>> = activeRoom
        .flatMapLatest { room -> if (room == null) flowOf(emptyList()) else repo.observeRoomSessionReactions(room.id) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _roomRecentSessions = MutableStateFlow<List<StudySession>>(emptyList())
    val roomRecentSessions: StateFlow<List<StudySession>> = _roomRecentSessions.asStateFlow()

    // Local idle configuration
    private val _selectedMode = MutableStateFlow("pomodoro")
    val selectedMode: StateFlow<String> = _selectedMode.asStateFlow()

    private val _selectedDurationMin = MutableStateFlow(25)
    val selectedDurationMin: StateFlow<Int> = _selectedDurationMin.asStateFlow()

    private val _selectedSubjectId = MutableStateFlow<String?>(null)
    val selectedSubjectId: StateFlow<String?> = _selectedSubjectId.asStateFlow()

    private val _displaySeconds = MutableStateFlow(1500)
    val displaySeconds: StateFlow<Int> = _displaySeconds.asStateFlow()

    private val _sharedFocusSeconds = MutableStateFlow(1500)
    val sharedFocusSeconds: StateFlow<Int> = _sharedFocusSeconds.asStateFlow()

    private val _sharedWorkDurInput = MutableStateFlow(25)
    val sharedWorkDurInput: StateFlow<Int> = _sharedWorkDurInput.asStateFlow()

    private val _sharedBreakDurInput = MutableStateFlow(5)
    val sharedBreakDurInput: StateFlow<Int> = _sharedBreakDurInput.asStateFlow()

    private val _fullscreenContext = MutableStateFlow<FullscreenContext?>(null)
    val fullscreenContext: StateFlow<FullscreenContext?> = _fullscreenContext.asStateFlow()

    private val _initialTabResolved = MutableStateFlow<TopTab?>(null)
    val initialTabResolved: StateFlow<TopTab?> = _initialTabResolved.asStateFlow()

    private val ambientPlayer = AmbientSoundPlayer()
    private val _ambientPreset = MutableStateFlow(AmbientSoundPreset.OFF)
    val ambientPreset: StateFlow<AmbientSoundPreset> = _ambientPreset.asStateFlow()

    private val _ambientVolume = MutableStateFlow(0.35f)
    val ambientVolume: StateFlow<Float> = _ambientVolume.asStateFlow()

    private val _wakeNudgeCooldowns = MutableStateFlow<Map<String, Long>>(emptyMap())
    val wakeNudgeCooldowns: StateFlow<Map<String, Long>> = _wakeNudgeCooldowns.asStateFlow()

    private val _isViewingRoomChat = MutableStateFlow(false)
    private val _optimisticTodos = MutableStateFlow<List<StudyTodo>?>(null)

    val studyTodos: StateFlow<List<StudyTodo>> = combine(_optimisticTodos, userProfile, prefs) { opt, prof, p ->
        opt ?: prof?.studyTodos ?: decodeTodosJson(p.localTodosJson)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val effectiveChatTheme: StateFlow<String> = combine(activeRoom, prefs) { room, p ->
        p.chatThemeOverride ?: room?.chatTheme ?: "default"
    }.stateIn(viewModelScope, SharingStarted.Eagerly, "default")

    private var lastSyncedUid: String? = null
    private var lastLocalTimerMutationMs: Long = 0L
    private var timerSyncJob: Job? = null
    private var periodicStatsCache = FenrirRepository.PeriodicStats()
    private var isStoppingTimer = false
    private var presenceJob: Job? = null

    init {
        observeAuthLifecycle()
        observeSettingsSync()
        observeTimerLoops()
        observeServiceCommands()
        observeWidgetsAndNotifications()
    }

    fun setViewingRoomChat(viewing: Boolean) {
        _isViewingRoomChat.value = viewing
    }

    fun dismissRoutineGuide() {
        viewModelScope.launch { prefsRepo.setRoutineGuideDismissed(true) }
    }

    private fun calibrateTimerForLocalClock(remote: TimerState): TimerState {
        if (remote.status != "running" || remote.monotonicStartMs > 0L) return remote
        val wallStart = if (remote.startedAtMillis > 0L) remote.startedAtMillis else remote.clientStartedAtMs
        if (wallStart <= 0L) return remote
        val elapsedSinceStartMs = max(0L, System.currentTimeMillis() - wallStart)
        val monoAnchor = (SystemClock.elapsedRealtime() - elapsedSinceStartMs).coerceAtLeast(1L)
        return remote.copy(monotonicStartMs = monoAnchor)
    }

    private fun observeAuthLifecycle() {
        viewModelScope.launch {
            authUser.collect { user ->
                if (user != null) {
                    if (lastSyncedUid != user.uid) {
                        lastSyncedUid = user.uid
                        val cachedLocal = withContext(Dispatchers.IO) { localStore.loadTimerState(user.uid) }
                        if (cachedLocal != null) {
                            _localTimerState.value = calibrateTimerForLocalClock(cachedLocal)
                        }
                        viewModelScope.launch(Dispatchers.IO) {
                            flushUnsyncedLocalData(user.uid)
                        }
                        runCatching { repo.syncUserOnSignIn(user) }
                        if (user.uid !in prefsRepo.prefsFlow.first().cleanedLegacyHabitUids) {
                            viewModelScope.launch {
                                if (runCatching { repo.removeLegacySeededHabits(user.uid) }.isSuccess) {
                                    prefsRepo.markLegacyHabitsCleaned(user.uid)
                                }
                            }
                        }
                        periodicStatsCache = runCatching {
                            repo.computeAndSyncPeriodicStats(
                                user.uid,
                                _selectedSubjectId.value,
                                userProfile.value?.settings?.studyTargetHours ?: 2.0,
                                userProfile.value?.dayMeta ?: emptyMap(),
                            )
                        }.getOrDefault(FenrirRepository.PeriodicStats())
                        runCatching {
                            FirebaseMessaging.getInstance().token.addOnSuccessListener { tok ->
                                viewModelScope.launch { repo.saveFcmToken(user.uid, tok) }
                            }
                        }
                    }
                    _authInitialized.value = true
                } else {
                    lastSyncedUid = null
                    _localTimerState.value = null
                    _initialTabResolved.value = null
                    _authInitialized.value = true
                    StudyingForegroundService.stopService(app)
                }
            }
        }

        // Adopt remote timer changes (e.g., started/paused from Web) without overriding fresh local taps
        viewModelScope.launch {
            authUser
                .flatMapLatest { u -> if (u == null) flowOf(null) else repo.observeTimerState(u.uid) }
                .collect { remote ->
                    val currentLocal = _localTimerState.value
                    val sinceLocalTap = SystemClock.elapsedRealtime() - lastLocalTimerMutationMs
                    if (sinceLocalTap < 4000L && currentLocal != null) return@collect
                    if (remote == null) return@collect

                    val localUpdated = currentLocal?.localUpdatedMs ?: 0L
                    val remoteNewer = remote.localUpdatedMs == 0L || remote.localUpdatedMs > localUpdated
                    val changed = currentLocal == null ||
                        currentLocal.status != remote.status ||
                        currentLocal.mode != remote.mode ||
                        currentLocal.subjectId != remote.subjectId ||
                        currentLocal.activeSessionId != remote.activeSessionId ||
                        currentLocal.pauseCount != remote.pauseCount

                    if (changed && remoteNewer) {
                        val calibrated = calibrateTimerForLocalClock(remote)
                        _localTimerState.value = calibrated
                        withContext(Dispatchers.IO) { localStore.saveTimerState(calibrated) }
                    }
                }
        }

        // Room-first initial destination resolution
        viewModelScope.launch {
            combine(authUser, myRoomIds, userProfile, prefs) { user, roomIds, profile, localPrefs ->
                Triple(user, roomIds, profile?.settings?.startPage ?: localPrefs.startPage)
            }.collect { (user, roomIds, startPage) ->
                if (user != null && _initialTabResolved.value == null) {
                    val hasRoom = roomIds.isNotEmpty()
                    if (hasRoom) {
                        prefsRepo.setActiveRoomId(roomIds.first())
                        _initialTabResolved.value = TopTab.ROOM
                    } else {
                        prefsRepo.setActiveRoomId(null)
                        _initialTabResolved.value = when (startPage) {
                            "timer" -> TopTab.TIMER
                            "overview" -> TopTab.OVERVIEW
                            else -> TopTab.ROOM
                        }
                    }
                }
            }
        }
    }

    private fun observeSettingsSync() {
        viewModelScope.launch {
            userProfile.collect { profile ->
                val settings = profile?.settings ?: return@collect
                if (timerState.value == null || timerState.value?.status == "stopped") {
                    _selectedDurationMin.value = settings.pomodoroDuration.coerceIn(1, 240)
                }
                prefsRepo.setTimerStyle(settings.timerFace)
                prefsRepo.setStartPage(settings.startPage)
            }
        }

        // Auto-select first active subject when idle
        viewModelScope.launch {
            combine(subjects, timerState, _selectedSubjectId) { subs, ts, currentId ->
                Triple(subs.filter { !it.archived }, ts, currentId)
            }.collect { (activeSubs, ts, currentId) ->
                if (ts != null && ts.subjectId.isNotBlank()) {
                    _selectedSubjectId.value = ts.subjectId
                } else if (currentId.isNullOrBlank() && activeSubs.isNotEmpty()) {
                    _selectedSubjectId.value = activeSubs.first().id
                }
            }
        }

        // Keep Study Room recent sessions updated when members change
        viewModelScope.launch {
            roomMembers.collect { members ->
                if (members.isNotEmpty()) {
                    val uids = members.map { it.userId }.filter { it.isNotBlank() }
                    _roomRecentSessions.value = runCatching {
                        repo.fetchRecentMemberSessions(uids)
                    }.getOrDefault(emptyList())
                } else {
                    _roomRecentSessions.value = emptyList()
                }
            }
        }
    }

    private fun observeTimerLoops() {
        // Sync timerState changes to local UI + ForegroundService + Presence
        viewModelScope.launch {
            combine(timerState, subjects, prefs, authUser) { ts, subs, p, user ->
                Tuple4(ts, subs, p, user)
            }.collect { (ts, subs, p, user) ->
                if (ts != null) {
                    _selectedMode.value = ts.mode
                    if (ts.subjectId.isNotBlank()) _selectedSubjectId.value = ts.subjectId
                    if (ts.mode == "pomodoro" && ts.initialDuration > 0 && ts.status != "stopped") {
                        _selectedDurationMin.value = max(1, ts.initialDuration / 60)
                    }
                }

                val subName = subs.firstOrNull { it.id == (_selectedSubjectId.value ?: ts?.subjectId) }?.name ?: "Focus"
                val status = ts?.status ?: "stopped"
                val running = status == "running"

                FocusGuardManager.updateRuntimeState(
                    running = running,
                    guardEnabled = p.focusGuardEnabled,
                    allowed = p.allowedPackages,
                    subjectName = subName,
                    displaySec = _displaySeconds.value,
                )

                if (user != null && (status == "running" || status == "paused")) {
                    StudyingForegroundService.sync(
                        context = app,
                        status = status,
                        mode = ts?.mode ?: _selectedMode.value,
                        subjectName = subName,
                        startedAtMillis = ts?.startedAtMillis ?: 0L,
                        monotonicStartMs = ts?.monotonicStartMs ?: 0L,
                        accumulatedTime = ts?.accumulatedTime ?: 0.0,
                        initialDuration = ts?.initialDuration ?: (_selectedDurationMin.value * 60),
                    )
                } else {
                    StudyingForegroundService.stopService(app)
                }
            }
        }

        // 200ms Local Monotonic Personal Timer + Shared Focus Clock loop
        viewModelScope.launch {
            while (isActive) {
                val nowMs = System.currentTimeMillis()
                val monoNow = SystemClock.elapsedRealtime()
                val ts = timerState.value
                val mode = ts?.mode ?: _selectedMode.value
                val durMin = _selectedDurationMin.value
                val computedPersonal = when (ts?.status) {
                    "running" -> {
                        val elapsedSinceStart = when {
                            ts.monotonicStartMs > 0L -> max(0.0, (monoNow - ts.monotonicStartMs) / 1000.0)
                            ts.startedAtMillis > 0L -> max(0.0, (nowMs - ts.startedAtMillis) / 1000.0)
                            ts.clientStartedAtMs > 0L -> max(0.0, (nowMs - ts.clientStartedAtMs) / 1000.0)
                            else -> 0.0
                        }
                        val totalElapsed = ts.accumulatedTime + elapsedSinceStart

                        val todayDelta = StudyTimeEngine.computeRunningTimerTodaySeconds(ts, nowMs)
                        val remainingSubject = max(0, 21600 - periodicStatsCache.currentSubjectTodaySeconds)
                        val remainingDaily = max(0, 79200 - periodicStatsCache.todaySeconds)
                        val todayLimit = min(remainingSubject, remainingDaily)

                        if (todayDelta >= todayLimit && todayLimit > 0 && !isStoppingTimer) {
                            stopAndSaveTimer("completed")
                        }
                        if (mode == "pomodoro") {
                            val rawRem = max(0.0, ts.initialDuration - totalElapsed)
                            if (rawRem <= 0.0 && !isStoppingTimer) {
                                stopAndSaveTimer("completed")
                            }
                            if (rawRem <= 0.0) 0 else ceil(rawRem).toInt()
                        } else {
                            floor(totalElapsed).toInt().coerceAtLeast(0)
                        }
                    }
                    "paused" -> {
                        if (mode == "pomodoro") {
                            val rem = max(0.0, ts.initialDuration - ts.accumulatedTime)
                            if (rem <= 0.0) 0 else ceil(rem).toInt()
                        } else {
                            floor(ts.accumulatedTime).toInt().coerceAtLeast(0)
                        }
                    }
                    else -> {
                        if (mode == "pomodoro") durMin * 60 else 0
                    }
                }
                _displaySeconds.value = computedPersonal
                FocusGuardManager.updateDisplaySeconds(computedPersonal)

                // Shared room clock calculation
                val room = activeRoom.value
                val sf = room?.sharedFocus
                if (sf == null || sf.status == "stopped") {
                    _sharedFocusSeconds.value = _sharedWorkDurInput.value * 60
                } else {
                    val totalDur = (if (sf.mode == "work") sf.workDuration else sf.breakDuration) * 60
                    when (sf.status) {
                        "paused" -> {
                            val rem = max(0.0, totalDur - sf.pausedElapsed)
                            _sharedFocusSeconds.value = if (rem <= 0.0) 0 else ceil(rem).toInt()
                        }
                        "running" -> {
                            val startMs = runCatching { Instant.parse(sf.startedAt).toEpochMilli() }.getOrDefault(0L)
                            val sinceStart = if (startMs > 0L) max(0.0, (nowMs - startMs) / 1000.0) else 0.0
                            val rem = max(0.0, totalDur - (sf.pausedElapsed + sinceStart))
                            _sharedFocusSeconds.value = if (rem <= 0.0) 0 else ceil(rem).toInt()
                            if (rem <= 0.0 && authUser.value?.uid == room.ownerId) {
                                val nextMode = if (sf.mode == "work") "break" else "work"
                                val nextCycle = if (sf.mode == "work") sf.cycleCount + 1 else sf.cycleCount
                                launch {
                                    runCatching { repo.advanceSharedFocusPhase(room.id, nextMode, nextCycle) }
                                }
                            }
                        }
                    }
                }
                delay(200L)
            }
        }

        // Event-driven room peer presence sync (instant on state changes + 25s heartbeat)
        viewModelScope.launch {
            var lastPresenceSig = ""
            combine(authUser, activeRoom, timerState, userProfile, subjects) { u, room, ts, prof, subs ->
                Tuple5(u, room, ts, prof, subs)
            }.collect { (u, room, ts, prof, subs) ->
                if (u != null && room != null) {
                    val subId = ts?.subjectId?.takeIf { it.isNotBlank() } ?: _selectedSubjectId.value
                    val mode = ts?.mode ?: _selectedMode.value
                    val dday = StudyTimeEngine.pickMainDday(prof?.ddays ?: emptyList(), prof?.mainDdayId)
                    val todayKey = LocalDate.now().toString()
                    val isOff = prof?.dayMeta?.get(todayKey)?.isDayOff == true
                    val sig = "${room.id}|${ts?.status}|$mode|$subId|${ts?.startedAtMillis}|${ts?.clientStartedAtMs}|${ts?.accumulatedTime}|${prof?.todaySeconds}|${prof?.todaySessions}|${dday?.id}|$isOff|${subs.size}"
                    if (sig != lastPresenceSig) {
                        lastPresenceSig = sig
                        runCatching {
                            repo.syncRoomPresence(
                                roomId = room.id,
                                uid = u.uid,
                                timerState = ts,
                                subjects = subs,
                                userProfile = prof,
                                selectedSubjectId = subId,
                                mode = mode,
                            )
                        }
                    }
                } else {
                    lastPresenceSig = ""
                }
            }
        }

        presenceJob = viewModelScope.launch {
            while (isActive) {
                delay(25_000L)
                val u = authUser.value
                val room = activeRoom.value
                if (u != null && room != null) {
                    runCatching {
                        repo.syncRoomPresence(
                            roomId = room.id,
                            uid = u.uid,
                            timerState = timerState.value,
                            subjects = subjects.value,
                            userProfile = userProfile.value,
                            selectedSubjectId = timerState.value?.subjectId?.takeIf { it.isNotBlank() } ?: _selectedSubjectId.value,
                            mode = timerState.value?.mode ?: _selectedMode.value,
                        )
                    }
                }
            }
        }

        // Automatic local midnight rollover watcher
        viewModelScope.launch {
            while (isActive) {
                val zone = ZoneId.systemDefault()
                val nowMs = System.currentTimeMillis()
                val nextMidnightMs = LocalDate.now(zone).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                delay(max(1000L, nextMidnightMs - nowMs + 1200L))
                val u = authUser.value ?: continue
                periodicStatsCache = runCatching {
                    repo.computeAndSyncPeriodicStats(
                        u.uid,
                        _selectedSubjectId.value,
                        userProfile.value?.settings?.studyTargetHours ?: 2.0,
                    )
                }.getOrDefault(periodicStatsCache)
                val room = activeRoom.value
                if (room != null) {
                    runCatching {
                        repo.syncRoomPresence(
                            roomId = room.id,
                            uid = u.uid,
                            timerState = timerState.value,
                            subjects = subjects.value,
                            userProfile = userProfile.value,
                            selectedSubjectId = _selectedSubjectId.value,
                            mode = _selectedMode.value,
                        )
                    }
                }
            }
        }
    }

    private fun observeServiceCommands() {
        viewModelScope.launch {
            StudyingForegroundService.serviceCommands.collect { action ->
                when (action) {
                    StudyingForegroundService.ACTION_PAUSE_TOGGLE -> {
                        if (timerState.value?.status == "running") pauseTimer()
                        else startOrResumeTimer()
                    }
                    StudyingForegroundService.ACTION_STOP_SAVE -> {
                        stopAndSaveTimer("stopped")
                    }
                }
            }
        }
    }

    private fun observeWidgetsAndNotifications() {
        viewModelScope.launch {
            combine(authUser, roomMessages, activeRoom) { user, msgs, room ->
                Triple(user, msgs, room)
            }.let { flow ->
                var initializedRoomId: String? = null
                val seenIds = mutableSetOf<String>()
                flow.collect { (user, msgs, room) ->
                    if (user == null || room == null) {
                        initializedRoomId = null
                        seenIds.clear()
                        return@collect
                    }
                    if (initializedRoomId != room.id) {
                        initializedRoomId = room.id
                        seenIds.clear()
                        msgs.forEach { seenIds.add(it.id) }
                        return@collect
                    }
                    val myName = (userProfile.value?.displayName ?: user.displayName ?: "").trim().lowercase()
                    val myFirst = myName.substringBefore(" ").takeIf { it.length >= 2 }
                    msgs.forEach { msg ->
                        if (!seenIds.add(msg.id)) return@forEach
                        if (msg.userId == user.uid || msg.type == "system") return@forEach
                        val lower = msg.text.lowercase()
                        val mentionedByText = lower.contains("@all") ||
                            lower.contains("@everyone") ||
                            (myName.isNotBlank() && lower.contains("@$myName")) ||
                            (myFirst != null && lower.contains("@$myFirst"))
                        val isPingForMe = msg.forcePing || user.uid in msg.mentions || mentionedByText
                        val body = msg.text.ifBlank { if (!msg.imageUrl.isNullOrBlank()) "Sent a photo" else "New message" }
                        if (isPingForMe || !_isViewingRoomChat.value) {
                            val title = if (isPingForMe) {
                                "${msg.displayName.ifBlank { "Member" }} pinged you in #${room.name}"
                            } else {
                                "${msg.displayName.ifBlank { "Member" }} in #${room.name}"
                            }
                            RoomNotificationHelper.showChatNotification(
                                context = app,
                                roomId = room.id,
                                title = title,
                                body = body,
                                isForcePing = isPingForMe,
                                messageKey = msg.id,
                            )
                        }
                    }
                }
            }
        }

        viewModelScope.launch {
            combine(userProfile, sessions, habits, habitLogs, activeRoom) { prof, sess, habs, logs, room ->
                Tuple5(prof, sess, habs, logs, room)
            }.combine(roomMembers) { t5, members -> t5 to members }.collect { (t5, members) ->
                val (prof, sess, habs, logs, room) = t5
                val targetHours = prof?.settings?.studyTargetHours ?: 2.0
                val stats = StudyTimeEngine.computeStudyStatistics(
                    sessions = sess,
                    subjects = subjects.value,
                    dailyTargetHours = targetHours,
                    dayMeta = prof?.dayMeta ?: emptyMap(),
                )
                prefsRepo.updateTodayTimeWidgetSnapshot(
                    todaySeconds = max(stats.timeToday, prof?.todaySeconds ?: 0),
                    streakDays = max(stats.currentStreak, prof?.streak ?: 0),
                    targetHours = targetHours,
                )
                val today = LocalDate.now()
                val todayKey = today.toString()
                val dow = today.dayOfWeek.value % 7
                val scheduledToday = habs.filter { h ->
                    h.frequencyType == "daily" || dow in h.weekDays
                }
                val completedIds = logs.filter { it.date == todayKey && it.status == "completed" }
                    .map { it.habitId }.toSet()
                prefsRepo.updateRoutineWidgetSnapshot(
                    done = scheduledToday.count { it.id in completedIds },
                    total = scheduledToday.size,
                    lines = scheduledToday.map { h ->
                        val mark = if (h.id in completedIds) "[x]" else "[ ]"
                        "$mark ${h.name}"
                    },
                )
                if (room != null) {
                    val runningCount = members.count { it.timerStatus == "running" }
                    prefsRepo.updateRoomWidgetSnapshot(
                        roomName = room.name,
                        onlineCount = runningCount,
                        memberLines = members.map { m ->
                            val dot = when (m.timerStatus) {
                                "running" -> "Studying · ${m.subjectName ?: "Focus"}"
                                "paused" -> "Paused"
                                else -> "Idle"
                            }
                            "${m.displayName.ifBlank { "Member" }} — $dot"
                        },
                    )
                } else {
                    prefsRepo.updateRoomWidgetSnapshot("", 0, emptyList())
                }
                WidgetUpdater.updateAll(app)
            }
        }
    }

    // ---- Auth Actions ----

    fun clearBanner() { _statusBanner.value = null }

    fun signInWithGoogle(activity: Activity) {
        viewModelScope.launch {
            val res = authRepo.signInWithCredentialManager(activity)
            if (res.isFailure) {
                val webFallback = authRepo.signInWithGoogleWebOAuth(activity)
                if (webFallback.isFailure) {
                    _statusBanner.value = webFallback.exceptionOrNull()?.localizedMessage
                        ?: res.exceptionOrNull()?.localizedMessage
                        ?: "Google Sign-In failed"
                }
            }
        }
    }

    fun signInWithEmail(email: String, pass: String) {
        viewModelScope.launch {
            val res = authRepo.signInWithEmail(email, pass)
            if (res.isFailure) {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Sign in failed"
            }
        }
    }

    fun signUpWithEmail(name: String, email: String, pass: String) {
        viewModelScope.launch {
            val res = authRepo.signUpWithEmail(name, email, pass)
            if (res.isFailure) {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Account creation failed"
            }
        }
    }

    fun signOut() {
        StudyingForegroundService.stopService(app)
        authRepo.signOut(app)
    }

    // ---- Timer Actions ----

    private suspend fun flushUnsyncedLocalData(uid: String) {
        val pending = localStore.getUnsyncedSessions(uid)
        var syncedAny = false
        for (item in pending) {
            val ok = runCatching {
                repo.uploadStudySession(item.docId, item.session)
                localStore.markSessionSynced(item.docId)
            }.isSuccess
            if (ok) syncedAny = true
        }
        if (syncedAny) {
            periodicStatsCache = runCatching {
                repo.computeAndSyncPeriodicStats(
                    uid,
                    _selectedSubjectId.value,
                    userProfile.value?.settings?.studyTargetHours ?: 2.0,
                    userProfile.value?.dayMeta ?: emptyMap(),
                )
            }.getOrDefault(periodicStatsCache)
        }
    }

    private fun scheduleTimerStateSync(uid: String, state: TimerState) {
        timerSyncJob?.cancel()
        timerSyncJob = viewModelScope.launch(Dispatchers.IO) {
            localStore.saveTimerState(state)
            runCatching { repo.pushTimerStateSnapshot(uid, state) }
            runCatching { flushUnsyncedLocalData(uid) }
        }
    }

    fun selectMode(mode: String) {
        if (timerState.value?.status == "running" || timerState.value?.status == "paused") return
        _selectedMode.value = mode
        val uid = authUser.value?.uid ?: return
        val nowMs = System.currentTimeMillis()
        lastLocalTimerMutationMs = SystemClock.elapsedRealtime()
        val cur = _localTimerState.value ?: TimerState(userId = uid)
        val next = cur.copy(
            userId = uid,
            mode = mode,
            initialDuration = if (mode == "pomodoro") _selectedDurationMin.value * 60 else 0,
            localUpdatedMs = nowMs,
        )
        _localTimerState.value = next
        scheduleTimerStateSync(uid, next)
    }

    fun selectDuration(minutes: Int) {
        if (timerState.value?.status == "running" || timerState.value?.status == "paused") return
        val clamped = minutes.coerceIn(1, 240)
        _selectedDurationMin.value = clamped
        val uid = authUser.value?.uid ?: return
        val nowMs = System.currentTimeMillis()
        lastLocalTimerMutationMs = SystemClock.elapsedRealtime()
        val cur = _localTimerState.value ?: TimerState(userId = uid)
        val next = cur.copy(
            userId = uid,
            initialDuration = clamped * 60,
            localUpdatedMs = nowMs,
        )
        _localTimerState.value = next
        scheduleTimerStateSync(uid, next)
    }

    fun selectSubject(subjectId: String) {
        if (timerState.value?.status == "running" || timerState.value?.status == "paused") return
        _selectedSubjectId.value = subjectId
        val uid = authUser.value?.uid ?: return
        val nowMs = System.currentTimeMillis()
        lastLocalTimerMutationMs = SystemClock.elapsedRealtime()
        val cur = _localTimerState.value ?: TimerState(userId = uid)
        val next = cur.copy(
            userId = uid,
            subjectId = subjectId,
            localUpdatedMs = nowMs,
        )
        _localTimerState.value = next
        scheduleTimerStateSync(uid, next)
    }

    fun startOrResumeTimer() {
        val uid = authUser.value?.uid ?: return
        val subId = _selectedSubjectId.value
        if (subId.isNullOrBlank()) {
            _statusBanner.value = "Create or select a subject before starting the timer."
            return
        }
        val cur = _localTimerState.value
        if (cur?.status == "running") return

        val nowMs = System.currentTimeMillis()
        val monoNow = SystemClock.elapsedRealtime()
        lastLocalTimerMutationMs = monoNow

        val isResuming = cur?.status == "paused"
        val mode = if (isResuming) cur.mode else _selectedMode.value
        val initialDuration = if (isResuming && cur.initialDuration > 0) {
            cur.initialDuration
        } else {
            if (mode == "pomodoro") _selectedDurationMin.value * 60 else 0
        }
        val next = TimerState(
            userId = uid,
            status = "running",
            mode = mode,
            subjectId = if (isResuming && cur.subjectId.isNotBlank()) cur.subjectId else subId,
            startedAtMillis = nowMs,
            sessionStartTimeMillis = if (isResuming && cur.sessionStartTimeMillis > 0L) cur.sessionStartTimeMillis else nowMs,
            initialDuration = initialDuration,
            accumulatedTime = if (isResuming) cur.accumulatedTime else 0.0,
            activeSessionId = if (isResuming && !cur.activeSessionId.isNullOrBlank()) {
                cur.activeSessionId
            } else {
                UUID.randomUUID().toString().replace("-", "").take(16)
            },
            pauseCount = if (isResuming) cur.pauseCount else 0,
            currentSegmentStartMillis = nowMs,
            clientStartedAtMs = nowMs,
            completedSegments = if (isResuming) cur.completedSegments else emptyList(),
            monotonicStartMs = monoNow,
            localUpdatedMs = nowMs,
        )
        _localTimerState.value = next
        scheduleTimerStateSync(uid, next)
    }

    fun pauseTimer() {
        val uid = authUser.value?.uid ?: return
        val cur = _localTimerState.value ?: return
        if (cur.status != "running") return

        val nowMs = System.currentTimeMillis()
        val monoNow = SystemClock.elapsedRealtime()
        lastLocalTimerMutationMs = monoNow

        val elapsedSinceStart = when {
            cur.monotonicStartMs > 0L -> max(0.0, (monoNow - cur.monotonicStartMs) / 1000.0)
            cur.startedAtMillis > 0L -> max(0.0, (nowMs - cur.startedAtMillis) / 1000.0)
            cur.clientStartedAtMs > 0L -> max(0.0, (nowMs - cur.clientStartedAtMs) / 1000.0)
            else -> 0.0
        }
        val segStartMs = when {
            cur.currentSegmentStartMillis > 0L -> cur.currentSegmentStartMillis
            cur.startedAtMillis > 0L -> cur.startedAtMillis
            cur.clientStartedAtMs > 0L -> cur.clientStartedAtMs
            else -> nowMs
        }
        val nextSegments = cur.completedSegments.toMutableList()
        if (nowMs > segStartMs) {
            nextSegments += StudySegment(
                startTime = Instant.ofEpochMilli(segStartMs).toString(),
                endTime = Instant.ofEpochMilli(nowMs).toString(),
            )
        }
        val next = cur.copy(
            userId = uid,
            status = "paused",
            accumulatedTime = cur.accumulatedTime + elapsedSinceStart,
            startedAtMillis = 0L,
            currentSegmentStartMillis = 0L,
            clientStartedAtMs = 0L,
            monotonicStartMs = 0L,
            pauseCount = cur.pauseCount + 1,
            completedSegments = nextSegments,
            localUpdatedMs = nowMs,
        )
        _localTimerState.value = next
        scheduleTimerStateSync(uid, next)
    }

    fun resetTimer() {
        val uid = authUser.value?.uid ?: return
        val nowMs = System.currentTimeMillis()
        lastLocalTimerMutationMs = SystemClock.elapsedRealtime()
        val mode = _selectedMode.value
        val next = TimerState(
            userId = uid,
            status = "stopped",
            mode = mode,
            subjectId = _selectedSubjectId.value ?: "",
            initialDuration = if (mode == "pomodoro") _selectedDurationMin.value * 60 else 0,
            localUpdatedMs = nowMs,
        )
        _localTimerState.value = next
        scheduleTimerStateSync(uid, next)
    }

    fun stopAndSaveTimer(finalStatus: String = "stopped") {
        val uid = authUser.value?.uid ?: return
        val cur = _localTimerState.value ?: return
        if (cur.status == "stopped" || isStoppingTimer) return
        isStoppingTimer = true

        val nowMs = System.currentTimeMillis()
        val monoNow = SystemClock.elapsedRealtime()
        lastLocalTimerMutationMs = monoNow

        var totalElapsed = cur.accumulatedTime
        val segs = cur.completedSegments.toMutableList()
        if (cur.status == "running") {
            val elapsedSinceStart = when {
                cur.monotonicStartMs > 0L -> max(0.0, (monoNow - cur.monotonicStartMs) / 1000.0)
                cur.startedAtMillis > 0L -> max(0.0, (nowMs - cur.startedAtMillis) / 1000.0)
                cur.clientStartedAtMs > 0L -> max(0.0, (nowMs - cur.clientStartedAtMs) / 1000.0)
                else -> 0.0
            }
            totalElapsed += elapsedSinceStart
            val segStartMs = when {
                cur.currentSegmentStartMillis > 0L -> cur.currentSegmentStartMillis
                cur.startedAtMillis > 0L -> cur.startedAtMillis
                cur.clientStartedAtMs > 0L -> cur.clientStartedAtMs
                else -> nowMs
            }
            if (nowMs > segStartMs) {
                segs += StudySegment(
                    startTime = Instant.ofEpochMilli(segStartMs).toString(),
                    endTime = Instant.ofEpochMilli(nowMs).toString(),
                )
            }
        }

        val sessionId = cur.activeSessionId?.takeIf { it.isNotBlank() }
            ?: UUID.randomUUID().toString().replace("-", "").take(16)
        val sessionStartMs = cur.sessionStartTimeMillis.takeIf { it > 0L }
            ?: StudyTimeEngine.parseIsoMillis(segs.firstOrNull()?.startTime).takeIf { it > 0L }
            ?: nowMs

        val mode = cur.mode
        val stoppedState = TimerState(
            userId = uid,
            status = "stopped",
            mode = mode,
            subjectId = cur.subjectId.ifBlank { _selectedSubjectId.value ?: "" },
            initialDuration = if (mode == "pomodoro") _selectedDurationMin.value * 60 else 0,
            localUpdatedMs = nowMs,
        )
        _localTimerState.value = stoppedState

        var finalDuration = totalElapsed.roundToInt()
        val localSummary = StudyTimeEngine.computePeriodicStats(sessions.value, cur.subjectId, nowMs)
        val todayPart = StudyTimeEngine.computeRunningTimerTodaySeconds(
            TimerState(
                status = "paused",
                subjectId = cur.subjectId,
                sessionStartTimeMillis = sessionStartMs,
                accumulatedTime = finalDuration.toDouble(),
                completedSegments = segs,
            ),
            nowMs,
        )
        val todaySliceRatio = if (segs.isNotEmpty() && finalDuration > 0) {
            (todayPart.toDouble() / finalDuration.toDouble()).coerceIn(0.0, 1.0)
        } else 1.0
        if (todaySliceRatio > 0.0) {
            val remainingSub = max(0, 21600 - localSummary.currentSubjectTodaySeconds)
            val remainingDay = max(0, 79200 - localSummary.todaySeconds)
            val maxTodaySec = min(remainingSub, remainingDay)
            val cappedTotal = (maxTodaySec / todaySliceRatio).roundToInt()
            if (finalDuration > cappedTotal) finalDuration = cappedTotal
        }

        var pendingDoc: Pair<String, StudySession>? = null
        if (finalDuration > 5 && sessionStartMs > 0L) {
            val startMs = StudyTimeEngine.parseIsoMillis(segs.firstOrNull()?.startTime)
                .takeIf { it > 0L } ?: sessionStartMs
            val endMs = StudyTimeEngine.parseIsoMillis(segs.lastOrNull()?.endTime)
                .takeIf { it > 0L } ?: (startMs + finalDuration * 1000L)
            val docId = "${uid}_${sessionId}"
            val session = StudySession(
                id = docId,
                userId = uid,
                subjectId = cur.subjectId,
                mode = cur.mode,
                startTime = Instant.ofEpochMilli(startMs).toString(),
                endTime = Instant.ofEpochMilli(endMs).toString(),
                duration = finalDuration,
                pauseCount = cur.pauseCount,
                status = finalStatus,
                focusScore = 100,
                segments = segs,
                clientSessionId = sessionId,
                source = "timer",
            )
            pendingDoc = docId to session
            val subName = subjects.value.firstOrNull { it.id == cur.subjectId }?.name ?: "Study"
            _statusBanner.value = "Session saved: ${finalDuration / 60}m recorded"
            if (finalStatus == "completed" && (userProfile.value?.settings?.sessionEndAlert != false)) {
                StudyingForegroundService.notifyCompletion(app, subName)
            }
        }

        val targetHours = userProfile.value?.settings?.studyTargetHours ?: 2.0
        val dayMeta = userProfile.value?.dayMeta ?: emptyMap()
        val roomId = activeRoom.value?.id

        viewModelScope.launch(Dispatchers.IO) {
            try {
                localStore.saveTimerState(stoppedState)
                pendingDoc?.let { (docId, session) ->
                    localStore.saveSessionLocally(docId, session, synced = false)
                }
                runCatching { repo.pushTimerStateSnapshot(uid, stoppedState) }
                pendingDoc?.let { (docId, session) ->
                    runCatching {
                        repo.uploadStudySession(docId, session)
                        localStore.markSessionSynced(docId)
                    }
                    periodicStatsCache = runCatching {
                        repo.computeAndSyncPeriodicStats(uid, session.subjectId, targetHours, dayMeta)
                    }.getOrDefault(periodicStatsCache)
                    if (!roomId.isNullOrBlank()) {
                        repo.checkAndUpdateCollectiveStreak(roomId)
                        repo.broadcastTimerFinished(roomId, uid)
                        delay(4000L)
                        repo.clearTimerFinished(roomId, uid)
                    }
                }
                flushUnsyncedLocalData(uid)
            } finally {
                isStoppingTimer = false
            }
        }
    }

    // ---- Subjects ----

    fun addSubject(name: String, color: String, priority: String = "medium") {
        val uid = authUser.value?.uid ?: return
        viewModelScope.launch {
            runCatching {
                val id = repo.addSubject(uid, name, color, priority)
                if (_selectedSubjectId.value.isNullOrBlank()) _selectedSubjectId.value = id
            }.onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun updateSubject(subjectId: String, name: String, color: String, priority: String) {
        viewModelScope.launch {
            runCatching { repo.updateSubject(subjectId, name, color, priority) }
        }
    }

    fun toggleArchiveSubject(subject: Subject) {
        viewModelScope.launch { runCatching { repo.toggleArchiveSubject(subject) } }
    }

    fun deleteSubject(subjectId: String) {
        viewModelScope.launch { runCatching { repo.deleteSubjectAndSessions(subjectId) } }
    }

    // ---- Habits & Goals ----

    fun toggleHabit(habitId: String, dateKey: String) {
        val uid = authUser.value?.uid ?: return
        val existing = habitLogs.value.firstOrNull { it.habitId == habitId && it.date == dateKey }
        viewModelScope.launch {
            runCatching { repo.toggleHabit(uid, habitId, dateKey, existing) }
        }
    }

    fun addHabit(
        name: String,
        category: String,
        frequencyType: String,
        weekDays: List<Int>,
        startTime: String?,
        endTime: String?,
    ) {
        val uid = authUser.value?.uid ?: return
        val nextOrder = (habits.value.maxOfOrNull { it.order } ?: 0) + 1
        viewModelScope.launch {
            runCatching { repo.addHabit(uid, name, category, frequencyType, weekDays, startTime, endTime, nextOrder) }
        }
    }

    fun editHabit(
        habitId: String,
        name: String,
        category: String,
        frequencyType: String,
        weekDays: List<Int>,
        startTime: String?,
        endTime: String?,
    ) {
        viewModelScope.launch {
            runCatching { repo.editHabit(habitId, name, category, frequencyType, weekDays, startTime, endTime) }
        }
    }

    fun deleteHabit(habitId: String) {
        viewModelScope.launch { runCatching { repo.deleteHabit(habitId, habitLogs.value) } }
    }

    fun moveHabit(habit: Habit, up: Boolean) {
        val list = habits.value
        val idx = list.indexOfFirst { it.id == habit.id }
        val swapIdx = if (up) idx - 1 else idx + 1
        if (idx < 0 || swapIdx !in list.indices) return
        viewModelScope.launch { runCatching { repo.swapHabitOrder(list[idx], list[swapIdx]) } }
    }

    fun saveDailyTargetHours(hours: Double) {
        val uid = authUser.value?.uid ?: return
        viewModelScope.launch {
            runCatching {
                repo.updateStudyTarget(uid, hours)
                periodicStatsCache = repo.computeAndSyncPeriodicStats(
                    uid,
                    _selectedSubjectId.value,
                    hours,
                    userProfile.value?.dayMeta ?: emptyMap(),
                )
            }.onSuccess { _statusBanner.value = "Daily study goal updated to ${hours}h" }
        }
    }

    // ---- Ambient Audio, YPT Extras & Wake Nudge ----

    fun selectAmbientPreset(preset: AmbientSoundPreset) {
        _ambientPreset.value = preset
        ambientPlayer.play(preset, _ambientVolume.value)
    }

    fun setAmbientVolume(volume: Float) {
        val clamped = volume.coerceIn(0.05f, 1.0f)
        _ambientVolume.value = clamped
        ambientPlayer.setVolume(clamped)
    }

    fun addDday(title: String, targetDate: String) {
        val uid = authUser.value?.uid ?: return
        val prof = userProfile.value ?: return
        if (title.isBlank() || targetDate.isBlank()) return
        val item = DdayItem(
            id = "dday_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}",
            title = title.trim(),
            targetDate = targetDate.trim(),
        )
        val next = prof.ddays + item
        val nextMain = prof.mainDdayId ?: item.id
        viewModelScope.launch {
            runCatching { repo.updateDdays(uid, next, nextMain) }
                .onSuccess { _statusBanner.value = "D-Day saved: ${item.title}" }
        }
    }

    fun pinMainDday(ddayId: String) {
        val uid = authUser.value?.uid ?: return
        val prof = userProfile.value ?: return
        viewModelScope.launch {
            runCatching { repo.updateDdays(uid, prof.ddays, ddayId) }
        }
    }

    fun deleteDday(ddayId: String) {
        val uid = authUser.value?.uid ?: return
        val prof = userProfile.value ?: return
        val next = prof.ddays.filterNot { it.id == ddayId }
        val nextMain = if (prof.mainDdayId == ddayId) next.firstOrNull()?.id else prof.mainDdayId
        viewModelScope.launch {
            runCatching { repo.updateDdays(uid, next, nextMain) }
        }
    }

    private fun encodeTodosJson(todos: List<StudyTodo>): String {
        val arr = JSONArray()
        todos.forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("subjectId", t.subjectId)
                    put("text", t.text)
                    put("dateKey", t.dateKey)
                    put("completed", t.completed)
                    if (t.estimatedMinutes != null) put("estimatedMinutes", t.estimatedMinutes)
                    put("createdAt", t.createdAt)
                    if (t.completedAt != null) put("completedAt", t.completedAt)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeTodosJson(raw: String): List<StudyTodo> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                val id = obj.optString("id")
                if (id.isBlank()) return@mapNotNull null
                StudyTodo(
                    id = id,
                    subjectId = obj.optString("subjectId", "general"),
                    text = obj.optString("text"),
                    dateKey = obj.optString("dateKey"),
                    completed = obj.optBoolean("completed", false),
                    estimatedMinutes = if (obj.has("estimatedMinutes")) obj.optInt("estimatedMinutes") else null,
                    createdAt = obj.optString("createdAt"),
                    completedAt = if (obj.has("completedAt")) obj.optString("completedAt") else null,
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun persistTodos(uid: String, next: List<StudyTodo>, successMsg: String? = null) {
        _optimisticTodos.value = next
        viewModelScope.launch {
            prefsRepo.setLocalTodosJson(encodeTodosJson(next))
            runCatching { repo.updateStudyTodos(uid, next) }
                .onSuccess {
                    _optimisticTodos.value = null
                    if (successMsg != null) _statusBanner.value = successMsg
                }
                .onFailure {
                    if (successMsg != null) _statusBanner.value = successMsg
                }
        }
    }

    fun addStudyTodo(subjectId: String, text: String, dateKey: String, estMinutes: Int? = null) {
        val uid = authUser.value?.uid ?: return
        if (text.isBlank()) return
        val item = StudyTodo(
            id = "todo_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}",
            subjectId = subjectId.ifBlank { "general" },
            text = text.trim(),
            dateKey = dateKey,
            completed = false,
            estimatedMinutes = estMinutes?.takeIf { it > 0 },
            createdAt = Instant.now().toString(),
        )
        persistTodos(uid, studyTodos.value + item)
    }

    fun toggleStudyTodo(todoId: String) {
        val uid = authUser.value?.uid ?: return
        val next = studyTodos.value.map { t ->
            if (t.id == todoId) {
                val nowDone = !t.completed
                t.copy(completed = nowDone, completedAt = if (nowDone) Instant.now().toString() else null)
            } else t
        }
        persistTodos(uid, next)
    }

    fun deleteStudyTodo(todoId: String) {
        val uid = authUser.value?.uid ?: return
        persistTodos(uid, studyTodos.value.filterNot { it.id == todoId })
    }

    fun moveUnfinishedTodosToTomorrow(fromDateKey: String) {
        val uid = authUser.value?.uid ?: return
        val fromDate = runCatching { LocalDate.parse(fromDateKey) }.getOrNull() ?: return
        val tomorrowKey = fromDate.plusDays(1).toString()
        var moved = 0
        val next = studyTodos.value.map { t ->
            if (t.dateKey == fromDateKey && !t.completed) {
                moved++
                t.copy(dateKey = tomorrowKey)
            } else t
        }
        if (moved == 0) {
            _statusBanner.value = "All tasks completed or nothing to carry over."
            return
        }
        persistTodos(uid, next, "Moved $moved task${if (moved == 1) "" else "s"} to tomorrow")
    }

    fun toggleDayOff(dateKey: String, isDayOff: Boolean, reason: String = "") {
        val uid = authUser.value?.uid ?: return
        val prof = userProfile.value ?: return
        val prev = prof.dayMeta[dateKey] ?: DayMetaRecord()
        val updated = prof.dayMeta.toMutableMap().apply {
            this[dateKey] = prev.copy(isDayOff = isDayOff, dayOffReason = if (isDayOff) reason.trim() else "")
        }
        viewModelScope.launch {
            runCatching {
                repo.updateDayMeta(uid, updated)
                periodicStatsCache = repo.computeAndSyncPeriodicStats(
                    uid,
                    _selectedSubjectId.value,
                    prof.settings.studyTargetHours,
                    updated,
                )
            }.onSuccess {
                _statusBanner.value = if (isDayOff) "Marked $dateKey as Day Off" else "Removed Day Off for $dateKey"
            }
        }
    }

    fun saveClosingDiary(dateKey: String, rating: Int, comment: String) {
        val uid = authUser.value?.uid ?: return
        val prof = userProfile.value ?: return
        val prev = prof.dayMeta[dateKey] ?: DayMetaRecord()
        val updated = prof.dayMeta.toMutableMap().apply {
            this[dateKey] = prev.copy(closingRating = rating.coerceIn(1, 5), closingComment = comment.trim())
        }
        viewModelScope.launch {
            runCatching { repo.updateDayMeta(uid, updated) }
                .onSuccess { _statusBanner.value = "Saved daily reflection for $dateKey" }
        }
    }

    fun addBreakLog(dateKey: String, startHhMm: String, endHhMm: String, tag: String) {
        val uid = authUser.value?.uid ?: return
        val prof = userProfile.value ?: return
        val date = runCatching { LocalDate.parse(dateKey) }.getOrNull() ?: return
        val sTime = runCatching { LocalTime.parse(startHhMm.padStart(5, '0')) }.getOrNull() ?: return
        val eTime = runCatching { LocalTime.parse(endHhMm.padStart(5, '0')) }.getOrNull() ?: return
        val zone = ZoneId.systemDefault()
        val sInst = LocalDateTime.of(date, sTime).atZone(zone).toInstant()
        val eInst = LocalDateTime.of(date, eTime).atZone(zone).toInstant()
        val diffSec = ((eInst.toEpochMilli() - sInst.toEpochMilli()) / 1000L).toInt()
        if (diffSec < 60 || diffSec > 3 * 3600) {
            _statusBanner.value = "Break log must be between 1 minute and 3 hours."
            return
        }
        val entry = BreakLog(
            id = "brk_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}",
            dateKey = dateKey,
            startTime = sInst.toString(),
            endTime = eInst.toString(),
            durationSeconds = diffSec,
            tag = tag.ifBlank { "Rest" },
        )
        val prev = prof.dayMeta[dateKey] ?: DayMetaRecord()
        val updated = prof.dayMeta.toMutableMap().apply {
            this[dateKey] = prev.copy(breaks = prev.breaks + entry)
        }
        viewModelScope.launch {
            runCatching { repo.updateDayMeta(uid, updated) }
                .onSuccess { _statusBanner.value = "Logged ${diffSec / 60}m ${entry.tag} break" }
        }
    }

    fun addManualStudySession(subjectId: String, dateKey: String, startHhMm: String, endHhMm: String) {
        val uid = authUser.value?.uid ?: return
        viewModelScope.launch {
            runCatching {
                val ok = repo.addManualStudySession(uid, subjectId, dateKey, startHhMm, endHhMm)
                if (!ok) {
                    _statusBanner.value = "Enter a valid start and end time on the same day (1m–9h)."
                } else {
                    periodicStatsCache = repo.computeAndSyncPeriodicStats(
                        uid,
                        _selectedSubjectId.value,
                        userProfile.value?.settings?.studyTargetHours ?: 2.0,
                        userProfile.value?.dayMeta ?: emptyMap(),
                    )
                    _statusBanner.value = "Manual study block added to $dateKey"
                }
            }.onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun sendWakeNudge(target: RoomMember) {
        val rid = activeRoom.value?.id ?: return
        val u = authUser.value ?: return
        val now = System.currentTimeMillis()
        if ((_wakeNudgeCooldowns.value[target.userId] ?: 0L) > now) return
        val nextUntil = now + 2 * 60 * 60 * 1000L
        _wakeNudgeCooldowns.value = _wakeNudgeCooldowns.value + (target.userId to nextUntil)
        val name = target.displayName.ifBlank { "study partner" }
        viewModelScope.launch {
            runCatching {
                repo.sendChatMessage(
                    roomId = rid,
                    user = u,
                    text = "Wake-up nudge for @$name — jump back into focus!",
                    mentions = listOf(target.userId),
                    forcePing = true,
                )
            }.onSuccess {
                _statusBanner.value = "Sent wake-up nudge to $name"
            }
        }
    }

    fun shareYptStudyReportCsv(activity: Activity) {
        val list = sessions.value
        if (list.isEmpty()) {
            _statusBanner.value = "No sessions recorded yet to export."
            return
        }
        val csv = StudyTimeEngine.buildStudyReportCsv(
            sessions = list,
            subjects = subjects.value,
            dayMeta = userProfile.value?.dayMeta ?: emptyMap(),
        )
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "FenrirStudy Study Report CSV")
            putExtra(Intent.EXTRA_TEXT, csv)
        }
        ContextCompat.startActivity(activity, Intent.createChooser(share, "Export Study Report CSV"), null)
    }

    override fun onCleared() {
        super.onCleared()
        ambientPlayer.dispose()
    }

    // ---- Rooms ----

    fun createRoom(name: String, description: String, password: String) {
        val u = authUser.value ?: return
        viewModelScope.launch {
            runCatching { repo.createRoom(u, name, description, password) }
                .onSuccess { id -> prefsRepo.setActiveRoomId(id) }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun joinRoom(code: String, password: String) {
        val u = authUser.value ?: return
        viewModelScope.launch {
            runCatching { repo.joinRoomByCode(u, code, password) }
                .onSuccess { id -> prefsRepo.setActiveRoomId(id) }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun leaveActiveRoom() {
        val u = authUser.value ?: return
        val rid = activeRoom.value?.id ?: return
        viewModelScope.launch {
            runCatching { repo.leaveRoom(u, rid) }
                .onSuccess {
                    prefsRepo.setActiveRoomId(null)
                    prefsRepo.setChatThemeOverride(null)
                }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun kickMember(targetUid: String) {
        val u = authUser.value ?: return
        val rid = activeRoom.value?.id ?: return
        viewModelScope.launch { runCatching { repo.leaveRoom(u, rid, targetUid) } }
    }

    fun updateRoomSettings(name: String, desc: String, password: String) {
        val rid = activeRoom.value?.id ?: return
        viewModelScope.launch {
            runCatching { repo.updateRoomDetails(rid, name, desc, password) }
                .onSuccess { _statusBanner.value = "Room settings updated" }
        }
    }

    fun updateRoomTheme(themeId: String) {
        val room = activeRoom.value ?: return
        val uid = authUser.value?.uid
        viewModelScope.launch {
            prefsRepo.setChatThemeOverride(themeId)
            if (uid != null && room.ownerId == uid) {
                runCatching { repo.updateRoomChatTheme(room.id, themeId) }
            }
        }
    }

    fun deleteActiveRoom() {
        val rid = activeRoom.value?.id ?: return
        viewModelScope.launch {
            runCatching { repo.deleteRoom(rid) }
                .onSuccess {
                    prefsRepo.setActiveRoomId(null)
                    prefsRepo.setChatThemeOverride(null)
                }
        }
    }

    fun setSharedWorkDur(min: Int) { _sharedWorkDurInput.value = min.coerceIn(1, 90) }
    fun setSharedBreakDur(min: Int) { _sharedBreakDurInput.value = min.coerceIn(1, 30) }

    fun startSharedFocus() {
        val rid = activeRoom.value?.id ?: return
        val uid = authUser.value?.uid ?: return
        viewModelScope.launch {
            runCatching { repo.startSharedFocus(rid, uid, _sharedWorkDurInput.value, _sharedBreakDurInput.value) }
        }
    }

    fun pauseSharedFocus() {
        val room = activeRoom.value ?: return
        val sf = room.sharedFocus ?: return
        val total = (if (sf.mode == "work") sf.workDuration else sf.breakDuration) * 60
        val startMs = runCatching { Instant.parse(sf.startedAt).toEpochMilli() }.getOrDefault(0L)
        val sinceStart = if (startMs > 0L) max(0.0, (System.currentTimeMillis() - startMs) / 1000.0) else 0.0
        val totalElapsed = (sf.pausedElapsed + sinceStart).coerceIn(0.0, total.toDouble())
        viewModelScope.launch { runCatching { repo.pauseSharedFocus(room.id, totalElapsed) } }
    }

    fun resumeSharedFocus() {
        val rid = activeRoom.value?.id ?: return
        viewModelScope.launch { runCatching { repo.resumeSharedFocus(rid) } }
    }

    fun endSharedFocus() {
        val room = activeRoom.value ?: return
        val uid = authUser.value?.uid ?: return
        val sf = room.sharedFocus
        viewModelScope.launch {
            runCatching {
                repo.endSharedFocus(
                    room.id,
                    uid,
                    _sharedWorkDurInput.value,
                    _sharedBreakDurInput.value,
                    sf?.cycleCount ?: 0,
                )
            }
        }
    }

    fun sendChatMessage(
        text: String,
        replyTo: ReplyQuote? = null,
        mentions: List<String> = emptyList(),
        forcePing: Boolean = false,
    ) {
        val rid = activeRoom.value?.id ?: return
        val u = authUser.value ?: return
        if (text.isBlank()) return
        viewModelScope.launch {
            runCatching {
                repo.sendChatMessage(
                    roomId = rid,
                    user = u,
                    text = text,
                    replyTo = replyTo,
                    mentions = mentions,
                    forcePing = forcePing,
                )
            }
        }
    }

    fun toggleMessageReaction(msg: RoomMessage, emoji: String) {
        val rid = activeRoom.value?.id ?: return
        val uid = authUser.value?.uid ?: return
        viewModelScope.launch { runCatching { repo.toggleMessageReaction(rid, msg, uid, emoji) } }
    }

    fun createChallenge(title: String, desc: String, targetHours: Double, days: Int) {
        val rid = activeRoom.value?.id ?: return
        val uid = authUser.value?.uid ?: return
        viewModelScope.launch {
            runCatching { repo.createChallenge(rid, uid, title, desc, targetHours, days) }
        }
    }

    fun joinChallenge(challengeId: String) {
        val rid = activeRoom.value?.id ?: return
        val uid = authUser.value?.uid ?: return
        viewModelScope.launch { runCatching { repo.joinChallenge(rid, challengeId, uid) } }
    }

    fun addRoomGoal(text: String, targetDate: String) {
        val rid = activeRoom.value?.id ?: return
        val u = authUser.value ?: return
        viewModelScope.launch { runCatching { repo.addRoomGoal(rid, u, text, targetDate) } }
    }

    fun toggleRoomGoal(goal: RoomGoal) {
        val rid = activeRoom.value?.id ?: return
        viewModelScope.launch { runCatching { repo.toggleRoomGoal(rid, goal) } }
    }

    fun pairUp(targetUid: String) {
        val rid = activeRoom.value?.id ?: return
        val uid = authUser.value?.uid ?: return
        viewModelScope.launch { runCatching { repo.pairUp(rid, uid, targetUid) } }
    }

    fun unpair(pairId: String) {
        val rid = activeRoom.value?.id ?: return
        viewModelScope.launch { runCatching { repo.unpair(rid, pairId) } }
    }

    fun toggleSessionReaction(sessionId: String, emoji: String, existingOwnId: String?) {
        val rid = activeRoom.value?.id ?: return
        val u = authUser.value ?: return
        val display = userProfile.value?.displayName ?: u.displayName ?: "Member"
        viewModelScope.launch {
            runCatching { repo.toggleSessionReaction(sessionId, rid, u.uid, display, emoji, existingOwnId) }
        }
    }

    // ---- Preferences, Fullscreen & Export ----

    fun openFullscreen(context: FullscreenContext) {
        _fullscreenContext.value = context
    }

    fun closeFullscreen() {
        _fullscreenContext.value = null
    }

    fun toggleTheme() {
        viewModelScope.launch { prefsRepo.setDarkTheme(!prefs.value.darkTheme) }
    }

    fun setTimerStyle(style: TimerFaceStyle) {
        viewModelScope.launch {
            prefsRepo.setTimerStyle(style.id)
            authUser.value?.uid?.let { uid -> runCatching { repo.updateSettingField(uid, "timerFace", style.id) } }
        }
    }

    fun setFullscreenTone(tone: FullscreenTone) {
        viewModelScope.launch { prefsRepo.setFullscreenTone(tone.id) }
    }

    fun saveAllSettings(updated: UserSettings) {
        val uid = authUser.value?.uid ?: return
        viewModelScope.launch {
            prefsRepo.setTimerStyle(updated.timerFace)
            prefsRepo.setStartPage(updated.startPage)
            runCatching { repo.updateSettings(uid, updated) }
                .onSuccess { _statusBanner.value = "Settings saved and synced" }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun toggleFocusGuard(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setFocusGuardEnabled(enabled) }
    }

    fun toggleAllowedApp(pkg: String) {
        viewModelScope.launch { prefsRepo.toggleAllowedPackage(pkg) }
    }

    fun shareSessionsExport(activity: Activity, asJson: Boolean) {
        val list = sessions.value
        if (list.isEmpty()) {
            _statusBanner.value = "No sessions recorded yet to export."
            return
        }
        val payload = if (asJson) {
            list.joinToString(",\n", "[\n", "\n]") { s ->
                """  {"id":"${s.id}","subjectId":"${s.subjectId}","mode":"${s.mode}","startTime":"${s.startTime}","endTime":"${s.endTime}","duration":${s.duration},"status":"${s.status}","focusScore":${s.focusScore}}"""
            }
        } else {
            val header = "id,subjectId,mode,startTime,endTime,duration,status,focusScore\n"
            val rows = list.joinToString("\n") { s ->
                "${s.id},${s.subjectId},${s.mode},${s.startTime},${s.endTime},${s.duration},${s.status},${s.focusScore}"
            }
            header + rows
        }
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "FenrirStudy Export (${if (asJson) "JSON" else "CSV"})")
            putExtra(Intent.EXTRA_TEXT, payload)
        }
        ContextCompat.startActivity(activity, Intent.createChooser(share, "Export Sessions"), null)
    }

    fun currentLevel(): Int {
        val list = sessions.value
        return calculateUserLevel(list.sumOf { it.duration }, list.size)
    }

    private data class Tuple4<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
    private data class Tuple5<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
}
