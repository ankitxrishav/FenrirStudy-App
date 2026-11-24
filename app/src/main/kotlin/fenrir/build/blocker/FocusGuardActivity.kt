package fenrir.build.blocker

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fenrir.build.FenrirApplication
import fenrir.build.MainActivity
import fenrir.build.data.model.formatClockHms
import fenrir.build.service.StudyingForegroundService
import fenrir.build.ui.theme.ClayButton
import fenrir.build.ui.theme.EditorialOutlinedButton
import fenrir.build.ui.theme.EditorialPill
import fenrir.build.ui.theme.FenrirStudyTheme
import fenrir.build.ui.theme.FenrirTheme
import fenrir.build.ui.theme.MonoLabel
import fenrir.build.ui.theme.TabularMonoStyle

class FocusGuardActivity : ComponentActivity() {
    companion object {
        const val EXTRA_BLOCKED_APP_NAME = "extra_blocked_app_name"
        const val EXTRA_BLOCKED_PACKAGE = "extra_blocked_package"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    returnToStudy()
                }
            }
        )

        val blockedName = intent.getStringExtra(EXTRA_BLOCKED_APP_NAME) ?: "This app"
        val app = application as FenrirApplication

        setContent {
            val prefs by app.prefsRepo.prefsFlow.collectAsState(initial = fenrir.build.data.prefs.LocalAppPrefs())
            val running by FocusGuardManager.timerRunning.collectAsState()
            val subject by FocusGuardManager.activeSubjectName.collectAsState()
            val seconds by FocusGuardManager.displaySeconds.collectAsState()

            if (!running) {
                finish()
            }

            FenrirStudyTheme(darkTheme = prefs.darkTheme) {
                val palette = FenrirTheme.palette
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.page)
                        .safeDrawingPadding()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.line),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .background(palette.highlight, RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Shield,
                                    contentDescription = null,
                                    tint = palette.ink,
                                    modifier = Modifier.size(28.dp),
                                )
                            }

                            EditorialPill(text = "Focus Guard Active")

                            Text(
                                text = "$blockedName is restricted",
                                style = MaterialTheme.typography.headlineMedium,
                                color = palette.ink,
                                textAlign = TextAlign.Center,
                            )

                            Text(
                                text = "During study recording, only apps in your Allowed Apps list can be opened.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.inkMuted,
                                textAlign = TextAlign.Center,
                            )

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = palette.surfaceSoft,
                                border = BorderStroke(1.dp, palette.line.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 14.dp, horizontal = 16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    MonoLabel(text = subject)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = formatClockHms(seconds),
                                        style = TabularMonoStyle.copy(
                                            fontSize = 36.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = palette.ink,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            ClayButton(
                                onClick = { returnToStudy() },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Return to FenrirStudy", fontWeight = FontWeight.SemiBold)
                            }

                            EditorialOutlinedButton(
                                onClick = {
                                    StudyingForegroundService.sendStopAction(this@FocusGuardActivity)
                                    finish()
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Stop Timer & Unlock")
                            }
                        }
                    }
                }
            }
        }
    }

    private fun returnToStudy() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(MainActivity.EXTRA_OPEN_TAB, "timer")
        }
        startActivity(intent)
        finish()
    }
}
