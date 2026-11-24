package fenrir.build.service

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import fenrir.build.FenrirApplication
import fenrir.build.MainActivity
import fenrir.build.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class FenrirMessagingService : FirebaseMessagingService() {
    companion object {
        const val CHANNEL_ROOM_ID = "fenrir_room_messages"
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val app = applicationContext as? FenrirApplication ?: return
        val uid = app.authRepo.currentUser?.uid ?: return
        CoroutineScope(Dispatchers.IO).launch {
            app.fenrirRepo.saveFcmToken(uid, token)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title ?: message.data["title"] ?: "FenrirStudy"
        val body = message.notification?.body ?: message.data["body"] ?: "New study room message"
        val roomId = message.data["roomId"] ?: ""

        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            if (roomId.isNotBlank()) {
                putExtra(MainActivity.EXTRA_OPEN_TAB, "room")
                putExtra(MainActivity.EXTRA_ROOM_ID, roomId)
            }
        }
        val pi = PendingIntent.getActivity(
            this,
            roomId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        val notif = NotificationCompat.Builder(this, CHANNEL_ROOM_ID)
            .setSmallIcon(R.drawable.ic_stat_fenrir)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        nm.notify(System.currentTimeMillis().toInt(), notif)
    }
}
