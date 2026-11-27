package fenrir.build.ui.timer

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fenrir.build.data.model.FullscreenTone
import fenrir.build.data.model.TimerFaceStyle
import fenrir.build.ui.theme.FenrirTheme
import fenrir.build.ui.theme.TabularMonoStyle
import kotlin.math.max

@Composable
fun TimerPresentation(
    seconds: Int,
    totalSeconds: Int,
    style: TimerFaceStyle,
    modeLabel: String,
    contextLabel: String?,
    isRunning: Boolean,
    isPaused: Boolean,
    isBreak: Boolean = false,
    isFullscreen: Boolean = false,
    tone: FullscreenTone = FullscreenTone.CREAM,
) {
    val palette = FenrirTheme.palette
    val charcoalMode = isFullscreen && tone == FullscreenTone.CHARCOAL

    val textColor = if (charcoalMode) Color(0xFFF2ECE1) else palette.ink
    val mutedColor = if (charcoalMode) Color(0xFFA49B8F) else palette.inkMuted
    val cardBg = if (charcoalMode) Color(0xFF221F1B) else palette.surfaceSoft
    val cardBorder = if (charcoalMode) Color(0xFF3E372F) else palette.line
    val seamColor = if (charcoalMode) Color(0xFF12100E) else palette.page
    val accentStroke = if (isBreak) palette.success else palette.accent

    val safeSec = max(0, seconds)
    val hrs = safeSec / 3600
    val mins = (safeSec % 3600) / 60
    val secs = safeSec % 60
    val showHours = hrs > 0
    val hh = "%02d".format(hrs)
    val mm = "%02d".format(mins)
    val ss = "%02d".format(secs)

    val progress = if (totalSeconds > 0) {
        (safeSec.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    } else {
        max(0.02f, (safeSec % 60) / 60f)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = when {
                    charcoalMode -> Color(0xFF221F1B)
                    isRunning -> palette.accentSoft
                    isPaused -> palette.highlight
                    else -> palette.surfaceSoft
                },
                border = BorderStroke(
                    1.dp,
                    if (charcoalMode) Color(0xFF3E372F)
                    else if (isRunning || isPaused) palette.line
                    else palette.line.copy(alpha = 0.35f),
                ),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isRunning && isBreak -> palette.success
                                    isRunning -> palette.accent
                                    isPaused -> textColor
                                    else -> mutedColor.copy(alpha = 0.6f)
                                }
                            )
                    )
                    Text(
                        text = (if (isPaused) "$modeLabel · Paused" else modeLabel).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = textColor,
                    )
                }
            }

            if (!contextLabel.isNullOrBlank()) {
                Text(
                    text = contextLabel,
                    style = TabularMonoStyle.copy(fontSize = 12.sp),
                    color = mutedColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.height(if (isFullscreen) 28.dp else 18.dp))

        when (style) {
            TimerFaceStyle.FLIP -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isFullscreen) 10.dp else 8.dp),
                ) {
                    if (showHours) {
                        FlipTile(
                            value = hh,
                            label = "HRS",
                            compact = true,
                            isFullscreen = isFullscreen,
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            textColor = textColor,
                            mutedColor = mutedColor,
                            seamColor = seamColor,
                            showDot = false,
                        )
                        ColonText(isFullscreen, mutedColor)
                    }
                    FlipTile(
                        value = mm,
                        label = "MIN",
                        compact = showHours,
                        isFullscreen = isFullscreen,
                        cardBg = cardBg,
                        cardBorder = cardBorder,
                        textColor = textColor,
                        mutedColor = mutedColor,
                        seamColor = seamColor,
                        showDot = false,
                    )
                    ColonText(isFullscreen, mutedColor)
                    FlipTile(
                        value = ss,
                        label = "SEC",
                        compact = showHours,
                        isFullscreen = isFullscreen,
                        cardBg = cardBg,
                        cardBorder = cardBorder,
                        textColor = textColor,
                        mutedColor = mutedColor,
                        seamColor = seamColor,
                        showDot = isRunning,
                        dotColor = accentStroke,
                    )
                }
            }

            TimerFaceStyle.DIGITAL -> {
                Text(
                    text = if (showHours) "$hh:$mm:$ss" else "$mm:$ss",
                    style = TabularMonoStyle.copy(
                        fontSize = when {
                            isFullscreen && showHours -> 58.sp
                            isFullscreen -> 76.sp
                            showHours -> 42.sp
                            else -> 56.sp
                        },
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = textColor,
                )
                if (totalSeconds > 0) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .width(if (isFullscreen) 240.dp else 190.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(cardBg)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(accentStroke)
                        )
                    }
                }
            }

            TimerFaceStyle.MINIMAL -> {
                Text(
                    text = if (showHours) "$hh:$mm:$ss" else "$mm:$ss",
                    style = TabularMonoStyle.copy(
                        fontFamily = FontFamily.SansSerif,
                        fontSize = when {
                            isFullscreen && showHours -> 62.sp
                            isFullscreen -> 82.sp
                            showHours -> 46.sp
                            else -> 60.sp
                        },
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-2).sp,
                    ),
                    color = textColor,
                )
            }

            TimerFaceStyle.PROGRESS -> {
                val ringSize = if (isFullscreen) 264.dp else 206.dp
                val trackColor = if (charcoalMode) Color(0xFF3E372F) else palette.surfaceMuted
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(ringSize),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                        val stroke = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = stroke,
                        )
                        drawArc(
                            color = accentStroke,
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            style = stroke,
                        )
                    }
                    Text(
                        text = if (showHours) "$hh:$mm:$ss" else "$mm:$ss",
                        style = TabularMonoStyle.copy(
                            fontSize = if (isFullscreen) {
                                if (showHours) 34.sp else 44.sp
                            } else {
                                if (showHours) 26.sp else 34.sp
                            },
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = textColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun ColonText(isFullscreen: Boolean, color: Color) {
    Text(
        text = ":",
        style = TabularMonoStyle.copy(
            fontSize = if (isFullscreen) 32.sp else 24.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        color = color,
        modifier = Modifier.padding(bottom = 18.dp),
    )
}

private val TopHalfShape = GenericShape { sz, _ ->
    moveTo(0f, 0f)
    lineTo(sz.width, 0f)
    lineTo(sz.width, sz.height / 2f)
    lineTo(0f, sz.height / 2f)
    close()
}

private val BottomHalfShape = GenericShape { sz, _ ->
    moveTo(0f, sz.height / 2f)
    lineTo(sz.width, sz.height / 2f)
    lineTo(sz.width, sz.height)
    lineTo(0f, sz.height)
    close()
}

@Composable
private fun FlipTile(
    value: String,
    label: String,
    compact: Boolean,
    isFullscreen: Boolean,
    cardBg: Color,
    cardBorder: Color,
    textColor: Color,
    mutedColor: Color,
    seamColor: Color,
    showDot: Boolean,
    dotColor: Color = Color(0xFFF36B32),
) {
    val w = when {
        isFullscreen && compact -> 86.dp
        isFullscreen -> 118.dp
        compact -> 72.dp
        else -> 94.dp
    }
    val h = when {
        isFullscreen && compact -> 98.dp
        isFullscreen -> 132.dp
        compact -> 82.dp
        else -> 104.dp
    }
    val fontSize = when {
        isFullscreen && compact -> 44.sp
        isFullscreen -> 62.sp
        compact -> 36.sp
        else -> 48.sp
    }

    var prevVal by remember { mutableStateOf(value) }
    var currVal by remember { mutableStateOf(value) }
    val anim = remember { Animatable(1f) }
    val density = LocalDensity.current.density

    LaunchedEffect(value) {
        if (value != currVal) {
            prevVal = currVal
            currVal = value
            anim.snapTo(0f)
            anim.animateTo(1f, tween(durationMillis = 300))
        }
    }

    val p = anim.value
    val shape = RoundedCornerShape(if (isFullscreen) 18.dp else 14.dp)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            shape = shape,
            color = cardBg,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier.size(width = w, height = h),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier.fillMaxSize().clip(TopHalfShape).background(cardBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = currVal,
                        style = TabularMonoStyle.copy(fontSize = fontSize, fontWeight = FontWeight.SemiBold),
                        color = textColor,
                    )
                }

                Box(
                    modifier = Modifier.fillMaxSize().clip(BottomHalfShape).background(cardBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (p < 0.5f) prevVal else currVal,
                        style = TabularMonoStyle.copy(fontSize = fontSize, fontWeight = FontWeight.SemiBold),
                        color = textColor,
                    )
                }

                if (p < 0.5f) {
                    val deg = -(p / 0.5f) * 90f
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                rotationX = deg
                                cameraDistance = 14f * density
                                transformOrigin = TransformOrigin(0.5f, 0.5f)
                            }
                            .clip(TopHalfShape)
                            .background(cardBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = prevVal,
                            style = TabularMonoStyle.copy(fontSize = fontSize, fontWeight = FontWeight.SemiBold),
                            color = textColor,
                        )
                    }
                } else if (p < 1f) {
                    val deg = ((1f - p) / 0.5f) * 90f
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                rotationX = deg
                                cameraDistance = 14f * density
                                transformOrigin = TransformOrigin(0.5f, 0.5f)
                            }
                            .clip(BottomHalfShape)
                            .background(cardBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = currVal,
                            style = TabularMonoStyle.copy(fontSize = fontSize, fontWeight = FontWeight.SemiBold),
                            color = textColor,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(h / 2)
                        .align(Alignment.TopCenter)
                        .background(Color.Black.copy(alpha = 0.03f))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .align(Alignment.Center)
                        .background(seamColor)
                )
                if (showDot) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = mutedColor,
        )
    }
}
