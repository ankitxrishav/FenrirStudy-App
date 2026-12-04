package fenrir.build.blocker

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.core.net.toUri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
)

object FocusGuardManager {
    private val _timerRunning = MutableStateFlow(false)
    val timerRunning: StateFlow<Boolean> = _timerRunning.asStateFlow()

    private val _guardEnabled = MutableStateFlow(false)
    val guardEnabled: StateFlow<Boolean> = _guardEnabled.asStateFlow()

    private val _allowedPackages = MutableStateFlow<Set<String>>(emptySet())
    val allowedPackages: StateFlow<Set<String>> = _allowedPackages.asStateFlow()

    private val _activeSubjectName = MutableStateFlow("Focus")
    val activeSubjectName: StateFlow<String> = _activeSubjectName.asStateFlow()

    private val _displaySeconds = MutableStateFlow(0)
    val displaySeconds: StateFlow<Int> = _displaySeconds.asStateFlow()

    private var lastBlockedLaunchAt: Long = 0L
    private var lastDetectedForegroundPkg: String? = null

    fun updateRuntimeState(
        running: Boolean,
        guardEnabled: Boolean,
        allowed: Set<String>,
        subjectName: String,
        displaySec: Int,
    ) {
        _timerRunning.value = running
        _guardEnabled.value = guardEnabled
        _allowedPackages.value = allowed
        _activeSubjectName.value = subjectName.ifBlank { "Focus" }
        _displaySeconds.value = displaySec
    }

    fun updateDisplaySeconds(sec: Int) {
        _displaySeconds.value = sec
    }

    private fun defaultLauncherPackage(context: Context): String? {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName
    }

    fun isExemptPackage(context: Context, packageName: String): Boolean {
        if (packageName == context.packageName) return true
        if (packageName == defaultLauncherPackage(context)) return true
        val fixedExempt = setOf(
            "com.android.systemui",
            "com.android.settings",
            "com.android.dialer",
            "com.google.android.dialer",
            "com.samsung.android.dialer",
            "com.android.incallui",
            "com.android.phone",
            "com.google.android.packageinstaller",
            "com.android.packageinstaller",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            "android",
        )
        if (packageName in fixedExempt) return true
        if (packageName.contains("inputmethod") || packageName.contains("keyboard")) return true
        return false
    }

    fun shouldBlockPackage(context: Context, packageName: String?): Boolean {
        if (packageName.isNullOrBlank()) return false
        if (!_timerRunning.value || !_guardEnabled.value) return false
        if (isExemptPackage(context, packageName)) return false
        if (packageName in _allowedPackages.value) return false
        val now = System.currentTimeMillis()
        if (now - lastBlockedLaunchAt < 900L) return false
        lastBlockedLaunchAt = now
        return true
    }

    fun launchGuardScreen(context: Context, blockedPackage: String) {
        val label = runCatching {
            val ai = context.packageManager.getApplicationInfo(blockedPackage, 0)
            context.packageManager.getApplicationLabel(ai).toString()
        }.getOrDefault(blockedPackage)

        val intent = Intent(context, FocusGuardActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
            putExtra(FocusGuardActivity.EXTRA_BLOCKED_APP_NAME, label)
            putExtra(FocusGuardActivity.EXTRA_BLOCKED_PACKAGE, blockedPackage)
        }
        runCatching { context.startActivity(intent) }
    }

    fun detectForegroundPackageViaUsageStats(context: Context): String? {
        if (!hasUsageStatsPermission(context)) return null
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return null
        val end = System.currentTimeMillis()
        val start = end - 120_000L
        val events = usm.queryEvents(start, end)
        val event = UsageEvents.Event()
        var latestPkg: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                latestPkg = event.packageName
            }
        }
        if (!latestPkg.isNullOrBlank()) {
            lastDetectedForegroundPkg = latestPkg
        }
        return latestPkg ?: lastDetectedForegroundPkg
    }

    fun loadLaunchableApps(context: Context): List<InstalledAppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = pm.queryIntentActivities(intent, 0)
        return resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
                InstalledAppInfo(pkg, label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName,
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun hasOverlayPermission(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun isRestrictedSettingsNeeded(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    fun openUsageAccessSettings(context: Context) {
        val targeted = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = "package:${context.packageName}".toUri()
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val opened = runCatching { context.startActivity(targeted) }.isSuccess
        if (!opened) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    fun openAppInfoSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            "package:${context.packageName}".toUri(),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun openOverlaySettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            "package:${context.packageName}".toUri(),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}
