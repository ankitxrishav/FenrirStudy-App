package fenrir.build

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import com.google.firebase.FirebaseApp
import fenrir.build.data.firebase.AuthRepository
import fenrir.build.data.firebase.FenrirRepository
import fenrir.build.data.local.FenrirLocalStore
import fenrir.build.data.prefs.AppPrefsRepository
import fenrir.build.service.FenrirMessagingService
import fenrir.build.service.StudyingForegroundService

class FenrirApplication : Application() {
    lateinit var prefsRepo: AppPrefsRepository
        private set
    lateinit var localStore: FenrirLocalStore
        private set
    lateinit var authRepo: AuthRepository
        private set
    lateinit var fenrirRepo: FenrirRepository
        private set

    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
        prefsRepo = AppPrefsRepository(this)
        localStore = FenrirLocalStore(this)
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

        val pingSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val pingAudioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val pingChannel = NotificationChannel(
            FenrirMessagingService.CHANNEL_PING_ID,
            "Room Mentions & Force Pings",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Urgent alerts when someone specially pings or mentions you in chat"
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 280L, 140L, 280L)
            setSound(pingSound, pingAudioAttrs)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }

        nm.createNotificationChannels(listOf(timerChannel, alertChannel, roomChannel, pingChannel))
    }
}
