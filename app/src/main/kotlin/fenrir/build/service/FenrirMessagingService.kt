package fenrir.build.service

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import fenrir.build.FenrirApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray

class FenrirMessagingService : FirebaseMessagingService() {
    companion object {
        const val CHANNEL_ROOM_ID = "fenrir_room_messages"
        const val CHANNEL_PING_ID = "fenrir_room_pings"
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
        val app = applicationContext as? FenrirApplication
        val currentUid = app?.authRepo?.currentUser?.uid
        val title = message.notification?.title ?: message.data["title"] ?: "FenrirStudy"
        val body = message.notification?.body ?: message.data["body"] ?: "New study room message"
        val roomId = message.data["roomId"] ?: ""
        val messageId = message.data["messageId"]
        val forcePing = message.data["forcePing"] == "true"
        val mentionedIds = runCatching {
            val raw = message.data["mentionedUserIds"] ?: "[]"
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.optString(it) }
        }.getOrDefault(emptyList())

        val isPingForMe = forcePing || (currentUid != null && currentUid in mentionedIds)
        RoomNotificationHelper.showChatNotification(
            context = applicationContext,
            roomId = roomId,
            title = if (isPingForMe && !title.startsWith("Ping")) "Ping · $title" else title,
            body = body,
            isForcePing = isPingForMe,
            messageKey = messageId ?: "$roomId|$title|$body",
        )
    }
}
