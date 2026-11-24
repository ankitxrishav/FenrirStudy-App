package fenrir.build.ui.screens

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fenrir.build.ui.theme.ClayButton
import fenrir.build.ui.theme.EditorialCard
import fenrir.build.ui.theme.EditorialOutlinedButton
import fenrir.build.ui.theme.EditorialPill
import fenrir.build.ui.theme.FenrirTheme
import fenrir.build.ui.theme.HairlineDivider
import fenrir.build.ui.theme.MonoLabel
import fenrir.build.ui.theme.TabularMonoStyle

private data class ShowcaseSlide(
    val tag: String,
    val title: String,
    val description: String,
    val previewTitle: String,
    val previewMeta: String,
    val previewClock: String,
    val icon: ImageVector,
)

private val SLIDES = listOf(
    ShowcaseSlide(
        tag = "01 · SHARED WORKSPACES",
        title = "Study alongside people, quietly.",
        description = "Join a room once and return right where you left off. Live timers sync seamlessly between your phone and desktop.",
        previewTitle = "Computer Science · Room",
        previewMeta = "4 online · FEN123",
        previewClock = "24:18",
        icon = Icons.Outlined.Groups,
    ),
    ShowcaseSlide(
        tag = "02 · IMMERSIVE POMODORO",
        title = "Full-screen flip timer, zero clutter.",
        description = "Keep screen awake with Focus Guard blocking distractions while you complete scheduled blocks.",
        previewTitle = "Operating Systems",
        previewMeta = "Pomodoro · Cycle 2 of 4",
        previewClock = "42:00",
        icon = Icons.Outlined.Fullscreen,
    ),
    ShowcaseSlide(
        tag = "03 · CONSISTENT HABITS",
        title = "Measure focus across devices.",
        description = "Subjects, sessions, daily goals, and routines share the exact same Firebase backend in real time.",
        previewTitle = "Weekly Focus",
        previewMeta = "18h 40m logged",
        previewClock = "03:15",
        icon = Icons.Outlined.BarChart,
    ),
)

@Composable
fun LoginScreen(
    errorMessage: String?,
    onDismissError: () -> Unit,
    onGoogleSignIn: (Activity) -> Unit,
    onEmailSignIn: (String, String) -> Unit,
    onEmailSignUp: (String, String, String) -> Unit,
) {
    val palette = FenrirTheme.palette
    val activity = LocalContext.current as? Activity

    var slideIdx by remember { mutableIntStateOf(0) }
    var showEmailForm by remember { mutableStateOf(false) }
    var createMode by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    val activeSlide = SLIDES[slideIdx]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.page)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.accent,
                    border = BorderStroke(1.dp, palette.line),
                    modifier = Modifier.size(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "F",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.ink,
                        )
                    }
                }
                Text(
                    text = "fenrirstudy",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.ink,
                    fontWeight = FontWeight.Bold,
                )
            }
            EditorialPill(text = "Android · Sync")
        }

        EditorialCard(
            containerColor = palette.surface,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MonoLabel(text = activeSlide.tag)
                    Surface(
                        shape = CircleShape,
                        color = palette.highlight,
                        border = BorderStroke(1.dp, palette.line),
                    ) {
                        Icon(
                            imageVector = activeSlide.icon,
                            contentDescription = null,
                            tint = palette.ink,
                            modifier = Modifier.padding(6.dp).size(16.dp),
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.surfaceSoft,
                    border = BorderStroke(1.dp, palette.line.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeSlide.previewTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.ink,
                            )
                            Text(
                                text = activeSlide.previewMeta,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.inkMuted,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.surface,
                            border = BorderStroke(1.dp, palette.line),
                        ) {
                            Text(
                                text = activeSlide.previewClock,
                                style = TabularMonoStyle.copy(
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = palette.ink,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                Text(
                    text = activeSlide.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.ink,
                )

                Text(
                    text = activeSlide.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SLIDES.indices.forEach { idx ->
                        val active = idx == slideIdx
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .size(width = if (active) 24.dp else 8.dp, height = 8.dp)
                                .background(
                                    if (active) palette.ink else palette.lineSubtle,
                                    CircleShape,
                                )
                                .clickable { slideIdx = idx }
                        )
                    }
                }
            }
        }

        EditorialCard(
            containerColor = palette.surface,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (createMode) "Create an account" else "Sign in to your desk",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.ink,
                )
                Text(
                    text = "Synced directly with your FenrirStudy web rooms, subjects, sessions, and habits.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted,
                )

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        onClick = onDismissError,
                        shape = RoundedCornerShape(12.dp),
                        color = palette.accentSoft,
                        border = BorderStroke(1.dp, palette.danger),
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.ink,
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                        )
                    }
                }

                ClayButton(
                    onClick = { activity?.let(onGoogleSignIn) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Continue with Google",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, modifier = Modifier.size(18.dp))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                ) {
                    HairlineDivider(modifier = Modifier.weight(1f))
                    Text(
                        text = " OR ",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.inkMuted,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                    HairlineDivider(modifier = Modifier.weight(1f))
                }

                if (!showEmailForm) {
                    EditorialOutlinedButton(
                        onClick = { showEmailForm = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Sign in with Email")
                    }
                } else {
                    if (createMode) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Display Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Address") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    EditorialOutlinedButton(
                        onClick = {
                            if (createMode) onEmailSignUp(name, email, password)
                            else onEmailSignIn(email, password)
                        },
                        enabled = email.isNotBlank() && password.length >= 6,
                        containerColor = palette.highlight,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (createMode) "Create Account" else "Continue with Email",
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = if (createMode) "Already have an account? Sign in" else "New here? Create an account",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkMuted,
                            modifier = Modifier.clickable { createMode = !createMode }.padding(8.dp),
                        )
                    }
                }
            }
        }
    }
}
