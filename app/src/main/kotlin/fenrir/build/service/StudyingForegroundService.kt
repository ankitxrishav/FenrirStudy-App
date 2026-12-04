package fenrir.build.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import fenrir.build.FenrirApplication
import fenrir.build.MainActivity
import fenrir.build.R
import fenrir.build.blocker.FocusGuardManager
import fenrir.build.data.model.formatClockHms
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class StudyingForegroundService : Service() {
    companion object {
        const val CHANNEL_TIMER_ID = "fenrir_studying_timer"
        const val CHANNEL_ALERT_ID = "fenrir_timer_alerts"
        private const val NOTIFICATION_ID = 4201

        const val ACTION_START_OR_UPDATE = "fenrir.build.action.TIMER_SYNC"
        const val ACTION_PAUSE_TOGGLE = "fenrir.build.action.TIMER_PAUSE_TOGGLE"
        const val ACTION_STOP_SAVE = "fenrir.build.action.TIMER_STOP_SAVE"
        const val ACTION_SHUTDOWN = "fenrir.build.action.TIMER_SHUTDOWN"

        const val EXTRA_STATUS = "extra_status" // running | paused | stopped
        const val EXTRA_MODE = "extra_mode"
        const val EXTRA_SUBJECT = "extra_subject"
        const val EXTRA_STARTED_AT = "extra_started_at"
        const val EXTRA_MONOTONIC_START = "extra_monotonic_start"
        const val EXTRA_ACCUMULATED = "extra_accumulated"
        const val EXTRA_INITIAL_DUR = "extra_initial_dur"

        private val _serviceCommands = MutableSharedFlow<String>(extraBufferCapacity = 8)
        val serviceCommands = _serviceCommands.asSharedFlow()

        fun sync(
            context: Context,
            status: String,
            mode: String,
            subjectName: String,
            startedAtMillis: Long,
            monotonicStartMs: Long = 0L,
            accumulatedTime: Double,
            initialDuration: Int,
        ) {
            if (status == "stopped") {
                stopService(context)
                return
            }
            val intent = Intent(context, StudyingForegroundService::class.java).apply {
                action = ACTION_START_OR_UPDATE
                putExtra(EXTRA_STATUS, status)
                putExtra(EXTRA_MODE, mode)
                putExtra(EXTRA_SUBJECT, subjectName)
                putExtra(EXTRA_STARTED_AT, startedAtMillis)
                putExtra(EXTRA_MONOTONIC_START, monotonicStartMs)
                putExtra(EXTRA_ACCUMULATED, accumulatedTime)
                putExtra(EXTRA_INITIAL_DUR, initialDuration)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                runCatching { context.startForegroundService(intent) }
            } else {
                runCatching { context.startService(intent) }
            }
        }

        fun sendStopAction(context: Context) {
            _serviceCommands.tryEmit(ACTION_STOP_SAVE)
            stopService(context)
        }

        fun stopService(context: Context) {
            runCatching {
                context.stopService(Intent(context, StudyingForegroundService::class.java))
            }
        }

        fun notifyCompletion(context: Context, subjectName: String) {
            runCatching {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                RingtoneManager.getRingtone(context, uri)?.play()
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            val openIntent = PendingIntent.getActivity(
                context,
                91,
                Intent(context, MainActivity::class.java).apply {
                    putExtra(MainActivity.EXTRA_OPEN_TAB, "timer")
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notif = NotificationCompat.Builder(context, CHANNEL_ALERT_ID)
                .setSmallIcon(R.drawable.ic_stat_fenrir)
                .setContentTitle("Focus session complete")
                .setContentText("Saved block for $subjectName")
                .setContentIntent(openIntent)
                .setAutoCancel(true)
                .build()
            nm.notify(4202, notif)
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickJob: Job? = null

    private var status = "stopped"
    private var mode = "pomodoro"
    private var subject = "Study Timer"
    private var startedAtMillis = 0L
    private var monotonicStartMs = 0L
    private var accumulatedTime = 0.0
    private var initialDuration = 1500

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PAUSE_TOGGLE -> {
                _serviceCommands.tryEmit(ACTION_PAUSE_TOGGLE)
                return START_STICKY
            }
            ACTION_STOP_SAVE -> {
                _serviceCommands.tryEmit(ACTION_STOP_SAVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_SHUTDOWN -> {
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                status = intent?.getStringExtra(EXTRA_STATUS) ?: status
                mode = intent?.getStringExtra(EXTRA_MODE) ?: mode
                subject = intent?.getStringExtra(EXTRA_SUBJECT) ?: subject
                startedAtMillis = intent?.getLongExtra(EXTRA_STARTED_AT, startedAtMillis) ?: startedAtMillis
                monotonicStartMs = intent?.getLongExtra(EXTRA_MONOTONIC_START, monotonicStartMs) ?: monotonicStartMs
                accumulatedTime = intent?.getDoubleExtra(EXTRA_ACCUMULATED, accumulatedTime) ?: accumulatedTime
                initialDuration = intent?.getIntExtra(EXTRA_INITIAL_DUR, initialDuration) ?: initialDuration

                if (status == "stopped") {
                    stopSelf()
                    return START_NOT_STICKY
                }

                startForeground(NOTIFICATION_ID, buildNotification(computeDisplaySeconds()))
                startTickLoop()
                return START_STICKY
            }
        }
    }

    private fun computeDisplaySeconds(): Int {
        val elapsed = if (status == "running") {
            val deltaSec = when {
                monotonicStartMs > 0L -> ((SystemClock.elapsedRealtime() - monotonicStartMs) / 1000.0).coerceAtLeast(0.0)
                startedAtMillis > 0L -> ((System.currentTimeMillis() - startedAtMillis) / 1000.0).coerceAtLeast(0.0)
                else -> 0.0
            }
            accumulatedTime + deltaSec
        } else {
            accumulatedTime
        }
        return if (mode == "pomodoro") {
            (initialDuration - elapsed).toInt().coerceAtLeast(0)
        } else {
            elapsed.toInt().coerceAtLeast(0)
        }
    }

    private fun startTickLoop() {
        tickJob?.cancel()
        tickJob = scope.launch {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            var lastNotifiedSec = -1
            while (isActive && status != "stopped") {
                val sec = computeDisplaySeconds()
                FocusGuardManager.updateDisplaySeconds(sec)
                if (sec != lastNotifiedSec) {
                    lastNotifiedSec = sec
                    nm.notify(NOTIFICATION_ID, buildNotification(sec))
                }

                val guardActive = status == "running" && FocusGuardManager.guardEnabled.value
                if (guardActive && FocusGuardManager.hasUsageStatsPermission(this@StudyingForegroundService)) {
                    val fgPkg = FocusGuardManager.detectForegroundPackageViaUsageStats(this@StudyingForegroundService)
                    if (FocusGuardManager.shouldBlockPackage(this@StudyingForegroundService, fgPkg) && fgPkg != null) {
                        FocusGuardManager.launchGuardScreen(this@StudyingForegroundService, fgPkg)
                    }
                }
                delay(if (guardActive) 500L else 1000L)
            }
        }
    }

    private fun buildNotification(displaySeconds: Int): Notification {
        val openPending = PendingIntent.getActivity(
            this,
            10,
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(MainActivity.EXTRA_OPEN_TAB, "timer")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val pausePending = PendingIntent.getService(
            this,
            11,
            Intent(this, StudyingForegroundService::class.java).setAction(ACTION_PAUSE_TOGGLE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopPending = PendingIntent.getService(
            this,
            12,
            Intent(this, StudyingForegroundService::class.java).setAction(ACTION_STOP_SAVE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stateLabel = if (status == "paused") "Paused" else "Studying"
        val clock = formatClockHms(displaySeconds)
        val pauseActionLabel = if (status == "paused") "Resume" else "Pause"

        return NotificationCompat.Builder(this, CHANNEL_TIMER_ID)
            .setSmallIcon(R.drawable.ic_stat_fenrir)
            .setContentTitle("$stateLabel · $clock")
            .setContentText("$subject (${mode.replaceFirstChar { it.uppercase() }})")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(openPending)
            .addAction(0, pauseActionLabel, pausePending)
            .addAction(0, "Save & Stop", stopPending)
            .build()
    }

    override fun onDestroy() {
        tickJob?.cancel()
        scope.cancel()
        val app = applicationContext as? FenrirApplication
        app?.let {
            FocusGuardManager.updateRuntimeState(false, false, emptySet(), "Focus", 0)
        }
        super.onDestroy()
    }
}
