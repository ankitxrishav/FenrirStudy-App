package fenrir.build

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.google.firebase.FirebaseApp
import fenrir.build.data.firebase.AuthRepository
import fenrir.build.data.firebase.FenrirRepository
import fenrir.build.data.prefs.AppPrefsRepository
import fenrir.build.service.FenrirMessagingService
import fenrir.build.service.StudyingForegroundService

class FenrirApplication : Application() {
    lateinit var prefsRepo: AppPrefsRepository
        private set
    lateinit var authRepo: AuthRepository
        private set
    lateinit var fenrirRepo: FenrirRepository
        private set

    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
        prefsRepo = AppPrefsRepository(this)
        authRepo = AuthRepository()
        fenrirRepo = FenrirRepository()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val timerChannel = NotificationChannel(
            StudyingForegroundService.CHANNEL_TIMER_ID,
            "Study Timer",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Persistent live focus timer notification"
            setShowBadge(false)
        }

        val alertChannel = NotificationChannel(
            StudyingForegroundService.CHANNEL_ALERT_ID,
            "Session Alerts",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Focus completion and break alerts"
        }

        val roomChannel = NotificationChannel(
            FenrirMessagingService.CHANNEL_ROOM_ID,
            "Study Room Chat",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Messages from members in your active study room"
        }

        nm.createNotificationChannels(listOf(timerChannel, alertChannel, roomChannel))
    }
}
