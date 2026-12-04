package fenrir.build.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "fenrir_prefs")

data class LocalAppPrefs(
    val darkTheme: Boolean = false,
    val pewCatEnabled: Boolean = true,
    val timerStyle: String = "flip",
    val fullscreenTone: String = "cream",
    val startPage: String = "rooms",
    val activeRoomId: String? = null,
    val chatThemeOverride: String? = null,
    val localTodosJson: String = "",
    val focusGuardEnabled: Boolean = false,
    val allowedPackages: Set<String> = emptySet(),
    val routineGuideDismissed: Boolean = false,
    val cleanedLegacyHabitUids: Set<String> = emptySet(),
    val activeStudyRunning: Boolean = false,
    val activeStudySubject: String = "",
    val activeStudyDisplaySec: Int = 0,
    val widgetTodaySeconds: Int = 0,
    val widgetStreakDays: Int = 0,
    val widgetTargetHours: Double = 2.0,
    val widgetHabitsDone: Int = 0,
    val widgetHabitsTotal: Int = 0,
    val widgetHabitsLines: String = "",
    val widgetRoomName: String = "",
    val widgetRoomOnlineCount: Int = 0,
    val widgetRoomMembersLines: String = "",
)

class AppPrefsRepository(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val PEWCAT_ENABLED = booleanPreferencesKey("pewcat_enabled")
        val TIMER_STYLE = stringPreferencesKey("timer_style")
        val FULLSCREEN_TONE = stringPreferencesKey("fullscreen_tone")
        val START_PAGE = stringPreferencesKey("start_page")
        val ACTIVE_ROOM_ID = stringPreferencesKey("active_room_id")
        val CHAT_THEME_OVERRIDE = stringPreferencesKey("chat_theme_override")
        val LOCAL_TODOS_JSON = stringPreferencesKey("local_todos_json")
        val FOCUS_GUARD_ENABLED = booleanPreferencesKey("focus_guard_enabled")
        val ALLOWED_PACKAGES = stringSetPreferencesKey("allowed_packages")
        val ROUTINE_GUIDE_DISMISSED = booleanPreferencesKey("routine_guide_dismissed")
        val CLEANED_LEGACY_HABITS_UIDS = stringSetPreferencesKey("cleaned_legacy_habits_uids")
        val ACTIVE_STUDY_RUNNING = booleanPreferencesKey("active_study_running")
        val ACTIVE_STUDY_SUBJECT = stringPreferencesKey("active_study_subject")
        val ACTIVE_STUDY_SEC = intPreferencesKey("active_study_sec")
        val WIDGET_TODAY_SECONDS = intPreferencesKey("widget_today_seconds")
        val WIDGET_STREAK_DAYS = intPreferencesKey("widget_streak_days")
        val WIDGET_TARGET_HOURS = stringPreferencesKey("widget_target_hours")
        val WIDGET_HABITS_DONE = intPreferencesKey("widget_habits_done")
        val WIDGET_HABITS_TOTAL = intPreferencesKey("widget_habits_total")
        val WIDGET_HABITS_LINES = stringPreferencesKey("widget_habits_lines")
        val WIDGET_ROOM_NAME = stringPreferencesKey("widget_room_name")
        val WIDGET_ROOM_ONLINE = intPreferencesKey("widget_room_online")
        val WIDGET_ROOM_LINES = stringPreferencesKey("widget_room_lines")
    }

    val prefsFlow: Flow<LocalAppPrefs> = context.dataStore.data.map { p ->
        LocalAppPrefs(
            darkTheme = p[Keys.DARK_THEME] ?: false,
            pewCatEnabled = p[Keys.PEWCAT_ENABLED] ?: true,
            timerStyle = p[Keys.TIMER_STYLE] ?: "flip",
            fullscreenTone = p[Keys.FULLSCREEN_TONE] ?: "cream",
            startPage = p[Keys.START_PAGE] ?: "rooms",
            activeRoomId = p[Keys.ACTIVE_ROOM_ID]?.takeIf { it.isNotBlank() },
            chatThemeOverride = p[Keys.CHAT_THEME_OVERRIDE]?.takeIf { it.isNotBlank() },
            localTodosJson = p[Keys.LOCAL_TODOS_JSON] ?: "",
            focusGuardEnabled = p[Keys.FOCUS_GUARD_ENABLED] ?: false,
            allowedPackages = p[Keys.ALLOWED_PACKAGES] ?: emptySet(),
            routineGuideDismissed = p[Keys.ROUTINE_GUIDE_DISMISSED] ?: false,
            cleanedLegacyHabitUids = p[Keys.CLEANED_LEGACY_HABITS_UIDS] ?: emptySet(),
            activeStudyRunning = p[Keys.ACTIVE_STUDY_RUNNING] ?: false,
            activeStudySubject = p[Keys.ACTIVE_STUDY_SUBJECT] ?: "",
            activeStudyDisplaySec = p[Keys.ACTIVE_STUDY_SEC] ?: 0,
            widgetTodaySeconds = p[Keys.WIDGET_TODAY_SECONDS] ?: 0,
            widgetStreakDays = p[Keys.WIDGET_STREAK_DAYS] ?: 0,
            widgetTargetHours = p[Keys.WIDGET_TARGET_HOURS]?.toDoubleOrNull() ?: 2.0,
            widgetHabitsDone = p[Keys.WIDGET_HABITS_DONE] ?: 0,
            widgetHabitsTotal = p[Keys.WIDGET_HABITS_TOTAL] ?: 0,
            widgetHabitsLines = p[Keys.WIDGET_HABITS_LINES] ?: "",
            widgetRoomName = p[Keys.WIDGET_ROOM_NAME] ?: "",
            widgetRoomOnlineCount = p[Keys.WIDGET_ROOM_ONLINE] ?: 0,
            widgetRoomMembersLines = p[Keys.WIDGET_ROOM_LINES] ?: "",
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setPewCatEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PEWCAT_ENABLED] = enabled }
    }

    suspend fun setTimerStyle(styleId: String) {
        context.dataStore.edit { it[Keys.TIMER_STYLE] = styleId }
    }

    suspend fun setFullscreenTone(toneId: String) {
        context.dataStore.edit { it[Keys.FULLSCREEN_TONE] = toneId }
    }

    suspend fun setStartPage(startPage: String) {
        context.dataStore.edit { it[Keys.START_PAGE] = startPage }
    }

    suspend fun setActiveRoomId(roomId: String?) {
        context.dataStore.edit {
            if (roomId.isNullOrBlank()) it.remove(Keys.ACTIVE_ROOM_ID)
            else it[Keys.ACTIVE_ROOM_ID] = roomId
        }
    }

    suspend fun setChatThemeOverride(themeId: String?) {
        context.dataStore.edit {
            if (themeId.isNullOrBlank()) it.remove(Keys.CHAT_THEME_OVERRIDE)
            else it[Keys.CHAT_THEME_OVERRIDE] = themeId
        }
    }

    suspend fun setLocalTodosJson(json: String) {
        context.dataStore.edit { it[Keys.LOCAL_TODOS_JSON] = json }
    }

    suspend fun setFocusGuardEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FOCUS_GUARD_ENABLED] = enabled }
    }

    suspend fun setAllowedPackages(packages: Set<String>) {
        context.dataStore.edit { it[Keys.ALLOWED_PACKAGES] = packages }
    }

    suspend fun toggleAllowedPackage(pkg: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.ALLOWED_PACKAGES] ?: emptySet()
            prefs[Keys.ALLOWED_PACKAGES] = if (pkg in current) current - pkg else current + pkg
        }
    }

    suspend fun setRoutineGuideDismissed(dismissed: Boolean) {
        context.dataStore.edit { it[Keys.ROUTINE_GUIDE_DISMISSED] = dismissed }
    }

    suspend fun markLegacyHabitsCleaned(uid: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.CLEANED_LEGACY_HABITS_UIDS] ?: emptySet()
            prefs[Keys.CLEANED_LEGACY_HABITS_UIDS] = current + uid
        }
    }

    suspend fun updateLiveStudyState(running: Boolean, subjectName: String, displaySeconds: Int) {
        context.dataStore.edit {
            it[Keys.ACTIVE_STUDY_RUNNING] = running
            it[Keys.ACTIVE_STUDY_SUBJECT] = subjectName
            it[Keys.ACTIVE_STUDY_SEC] = displaySeconds
        }
    }

    suspend fun updateTodayTimeWidgetSnapshot(todaySeconds: Int, streakDays: Int, targetHours: Double) {
        context.dataStore.edit {
            it[Keys.WIDGET_TODAY_SECONDS] = todaySeconds
            it[Keys.WIDGET_STREAK_DAYS] = streakDays
            it[Keys.WIDGET_TARGET_HOURS] = targetHours.toString()
        }
    }

    suspend fun updateRoutineWidgetSnapshot(done: Int, total: Int, lines: List<String>) {
        context.dataStore.edit {
            it[Keys.WIDGET_HABITS_DONE] = done
            it[Keys.WIDGET_HABITS_TOTAL] = total
            it[Keys.WIDGET_HABITS_LINES] = lines.take(4).joinToString("\n")
        }
    }

    suspend fun updateRoomWidgetSnapshot(roomName: String, onlineCount: Int, memberLines: List<String>) {
        context.dataStore.edit {
            it[Keys.WIDGET_ROOM_NAME] = roomName
            it[Keys.WIDGET_ROOM_ONLINE] = onlineCount
            it[Keys.WIDGET_ROOM_LINES] = memberLines.take(4).joinToString("\n")
        }
    }
}
