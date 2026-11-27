package fenrir.build.ui.timer

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloseFullscreen
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import fenrir.build.data.model.FullscreenTone
import fenrir.build.data.model.TimerFaceStyle
import fenrir.build.service.AmbientSoundPreset
import fenrir.build.ui.theme.ClayButton
import fenrir.build.ui.theme.FenrirTheme
import fenrir.build.ui.theme.MonoLabel
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FullscreenTimerOverlay(
    contextLabel: String,
    badgeLabel: String,
    seconds: Int,
    totalSeconds: Int,
    modeLabel: String,
    style: TimerFaceStyle,
    tone: FullscreenTone,
    isRunning: Boolean,
    isPaused: Boolean,
    isIdle: Boolean,
    isBreak: Boolean,
    canControl: Boolean,
    readOnlyHint: String?,
    onSelectStyle: (TimerFaceStyle) -> Unit,
    onSelectTone: (FullscreenTone) -> Unit,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onStopAndSave: (() -> Unit)?,
    onReset: () -> Unit,
    onExit: () -> Unit,
    ambientPreset: AmbientSoundPreset = AmbientSoundPreset.OFF,
    ambientVolume: Float = 0.35f,
    onSelectAmbient: (AmbientSoundPreset) -> Unit = {},
    onSetAmbientVolume: (Float) -> Unit = {},
) {
    val palette = FenrirTheme.palette
    val view = LocalView.current

    var controlsVisible by remember { mutableStateOf(true) }
    var styleOpen by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    var lastInteractionTs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    fun touchControls() {
        controlsVisible = true
        lastInteractionTs = System.currentTimeMillis()
    }

    LaunchedEffect(isRunning, styleOpen, confirmReset, lastInteractionTs) {
        if (!isRunning || styleOpen || confirmReset) {
            controlsVisible = true
            return@LaunchedEffect
        }
        delay(3000L)
        controlsVisible = false
    }

    BackHandler(onBack = onExit)

    DisposableEffect(Unit) {
        val activity = view.context as? Activity
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (window != null) {
                WindowCompat.getInsetsController(window, view)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    val isCharcoal = tone == FullscreenTone.CHARCOAL
    val bgColor = when (tone) {
        FullscreenTone.CHARCOAL -> Color(0xFF12100E)
        FullscreenTone.WARM -> palette.page
        FullscreenTone.CREAM -> palette.surface
    }
    val fgColor = if (isCharcoal) Color(0xFFF2ECE1) else palette.ink
    val pillBg = if (isCharcoal) Color(0xFF1F1C18) else palette.surfaceSoft
    val pillBorder = if (isCharcoal) Color(0xFF3E372F) else palette.line

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .safeDrawingPadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                if (styleOpen) styleOpen = false
                touchControls()
            }
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AnimatedVisibility(
                    visible = controlsVisible,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = pillBg,
                            border = BorderStroke(1.dp, pillBorder.copy(alpha = 0.5f)),
                        ) {
                            Text(
                                text = badgeLabel.uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isCharcoal) Color(0xFFA49B8F) else palette.inkMuted,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                onClick = {
                                    styleOpen = !styleOpen
                                    touchControls()
                                },
                                shape = CircleShape,
                                color = pillBg,
                                border = BorderStroke(1.dp, pillBorder),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Tune,
                                        contentDescription = "Style",
                                        tint = fgColor,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = style.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = fgColor,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }

                            Surface(
                                onClick = onExit,
                                shape = CircleShape,
                                color = pillBg,
                                border = BorderStroke(1.dp, pillBorder),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CloseFullscreen,
                                    contentDescription = "Exit full screen",
                                    tint = fgColor,
                                    modifier = Modifier.padding(10.dp).size(20.dp),
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    TimerPresentation(
                        seconds = seconds,
                        totalSeconds = totalSeconds,
                        style = style,
                        modeLabel = modeLabel,
                        contextLabel = contextLabel,
                        isRunning = isRunning,
                        isPaused = isPaused,
                        isBreak = isBreak,
                        isFullscreen = true,
                        tone = tone,
                    )
                }

                AnimatedVisibility(
                    visible = controlsVisible,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (confirmReset) {
                            Surface(
                                shape = CircleShape,
                                color = pillBg,
                                border = BorderStroke(1.dp, pillBorder),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        text = "Reset active timer?",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = fgColor,
                                    )
                                    Surface(
                                        onClick = {
                                            confirmReset = false
                                            onReset()
                                        },
                                        shape = CircleShape,
                                        color = palette.danger,
                                    ) {
                                        Text(
                                            text = "Confirm",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFFFF9EF),
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        )
                                    }
                                    Surface(
                                        onClick = { confirmReset = false },
                                        shape = CircleShape,
                                        color = Color.Transparent,
                                        border = BorderStroke(1.dp, pillBorder),
                                    ) {
                                        Text(
                                            text = "Cancel",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = fgColor,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                        } else if (canControl) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ClayButton(
                                    onClick = {
                                        touchControls()
                                        if (isRunning) onPause() else onStartOrResume()
                                    },
                                ) {
                                    Icon(
                                        imageVector = if (isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(
                                        text = when {
                                            isRunning -> "Pause"
                                            isPaused -> "Resume"
                                            else -> "Start"
                                        },
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }

                                if (onStopAndSave != null && !isIdle) {
                                    Surface(
                                        onClick = {
                                            touchControls()
                                            onStopAndSave()
                                        },
                                        shape = CircleShape,
                                        color = pillBg,
                                        border = BorderStroke(1.dp, pillBorder),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                        ) {
                                            Icon(Icons.Outlined.Stop, null, tint = fgColor, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.size(6.dp))
                                            Text("Finish & Save", style = MaterialTheme.typography.bodySmall, color = fgColor)
                                        }
                                    }
                                }

                                if (!isIdle) {
                                    Surface(
                                        onClick = {
                                            touchControls()
                                            confirmReset = true
                                        },
                                        shape = CircleShape,
                                        color = pillBg,
                                        border = BorderStroke(1.dp, pillBorder),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Refresh,
                                            contentDescription = "Reset",
                                            tint = fgColor,
                                            modifier = Modifier.padding(12.dp).size(18.dp),
                                        )
                                    }
                                }
                            }
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = pillBg,
                                border = BorderStroke(1.dp, pillBorder.copy(alpha = 0.5f)),
                            ) {
                                Text(
                                    text = readOnlyHint ?: "Controlled by room owner",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isCharcoal) Color(0xFFA49B8F) else palette.inkMuted,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (styleOpen && controlsVisible) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isCharcoal) Color(0xFF1A1714) else palette.surface,
                    border = BorderStroke(1.dp, pillBorder),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 56.dp)
                        .fillMaxWidth(0.88f),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MonoLabel(
                            text = "Timer style",
                            color = if (isCharcoal) Color(0xFFA49B8F) else palette.inkMuted,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            TimerFaceStyle.entries.forEach { s ->
                                val selected = style == s
                                Surface(
                                    onClick = { onSelectStyle(s) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) palette.highlight else pillBg,
                                    border = BorderStroke(1.dp, if (selected) palette.line else pillBorder.copy(alpha = 0.4f)),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = s.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) Color(0xFF171513) else fgColor,
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                    )
                                }
                            }
                        }

                        MonoLabel(
                            text = "Backdrop tone",
                            color = if (isCharcoal) Color(0xFFA49B8F) else palette.inkMuted,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            FullscreenTone.entries.forEach { t ->
                                val selected = tone == t
                                Surface(
                                    onClick = { onSelectTone(t) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) palette.accent else pillBg,
                                    border = BorderStroke(1.dp, if (selected) palette.line else pillBorder.copy(alpha = 0.4f)),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = t.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) Color(0xFF171513) else fgColor,
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                    )
                                }
                            }
                        }

                        MonoLabel(
                            text = "Ambient Sound",
                            color = if (isCharcoal) Color(0xFFA49B8F) else palette.inkMuted,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            AmbientSoundPreset.entries.forEach { preset ->
                                val selected = ambientPreset == preset
                                Surface(
                                    onClick = { onSelectAmbient(preset) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) palette.accent else pillBg,
                                    border = BorderStroke(1.dp, if (selected) palette.line else pillBorder.copy(alpha = 0.4f)),
                                ) {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) Color(0xFF171513) else fgColor,
                                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 10.dp),
                                    )
                                }
                            }
                        }
                        if (ambientPreset != AmbientSoundPreset.OFF) {
                            Slider(
                                value = ambientVolume,
                                onValueChange = onSetAmbientVolume,
                                valueRange = 0.05f..1.0f,
                                colors = SliderDefaults.colors(
                                    thumbColor = palette.accent,
                                    activeTrackColor = palette.accent,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}
