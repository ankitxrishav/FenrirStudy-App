package fenrir.build.service

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import fenrir.build.MainActivity
import fenrir.build.R

object RoomNotificationHelper {
    fun showChatNotification(
        context: Context,
        roomId: String,
        title: String,
        body: String,
        isForcePing: Boolean,
        messageKey: String? = null,
    ) {
        if (Build.VERSION.SDK_INT >= 33) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            if (roomId.isNotBlank()) {
                putExtra(MainActivity.EXTRA_OPEN_TAB, "room")
                putExtra(MainActivity.EXTRA_ROOM_ID, roomId)
            }
        }
        val reqCode = (messageKey ?: "$roomId|$title|$body").hashCode()
        val pi = PendingIntent.getActivity(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val channelId = if (isForcePing) {
            FenrirMessagingService.CHANNEL_PING_ID
        } else {
            FenrirMessagingService.CHANNEL_ROOM_ID
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_fenrir)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pi)
            .setAutoCancel(true)

        if (isForcePing) {
            builder
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setVibrate(longArrayOf(0L, 280L, 140L, 280L))
            vibrateUrgently(context)
            runCatching {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                RingtoneManager.getRingtone(context, uri)?.play()
            }
        } else {
            builder.setPriority(NotificationCompat.PRIORITY_HIGH)
        }

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notifId = if (!messageKey.isNullOrBlank()) {
            messageKey.hashCode()
        } else {
            (System.currentTimeMillis() and 0x7FFFFFFF).toInt()
        }
        nm.notify(notifId, builder.build())
    }

    private fun vibrateUrgently(context: Context) {
        runCatching {
            val pattern = longArrayOf(0L, 220L, 100L, 220L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                v.vibrate(VibrationEffect.createWaveform(pattern, -1))
            }
        }
    }
}
