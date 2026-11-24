package fenrir.build

import fenrir.build.data.model.FullscreenTone
import fenrir.build.data.model.StartPagePreference
import fenrir.build.data.model.TimerFaceStyle
import fenrir.build.data.model.UserSettings
import fenrir.build.data.model.calculateUserLevel
import fenrir.build.data.model.formatClockHms
import fenrir.build.data.model.formatDurationShort
import org.junit.Assert.assertEquals
import org.junit.Test

class ModelUtilsTest {
    @Test
    fun levelMatchesWebFormula() {
        assertEquals(1, calculateUserLevel(0, 0))
        assertEquals(3, calculateUserLevel(25 * 60, 1))
        assertEquals(12, calculateUserLevel(300 * 60, 20))
    }

    @Test
    fun clockFormattingHandlesHoursAndMinutes() {
        assertEquals("00:00", formatClockHms(0))
        assertEquals("25:00", formatClockHms(1500))
        assertEquals("01:02:05", formatClockHms(3725))
    }

    @Test
    fun durationShortFormatsReadableLabels() {
        assertEquals("0m", formatDurationShort(12))
        assertEquals("45m", formatDurationShort(2700))
        assertEquals("2h 15m", formatDurationShort(8100))
    }

    @Test
    fun settingsDefaultsMatchWebParity() {
        val defaults = UserSettings()
        assertEquals(25, defaults.pomodoroDuration)
        assertEquals(5, defaults.shortBreakDuration)
        assertEquals(15, defaults.longBreakDuration)
        assertEquals(4, defaults.cyclesBeforeLongBreak)
        assertEquals(2.0, defaults.studyTargetHours, 0.001)
        assertEquals(TimerFaceStyle.FLIP, TimerFaceStyle.fromId(defaults.timerFace))
        assertEquals(StartPagePreference.ROOMS, StartPagePreference.fromId(defaults.startPage))
        assertEquals(FullscreenTone.CHARCOAL, FullscreenTone.fromId("charcoal"))
    }
}
