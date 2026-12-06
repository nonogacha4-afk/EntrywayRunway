package com.entryway.runway.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.entryway.runway.data.OutfitRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private val MONTH_NAMES_EN = listOf(
    "JANUARY", "FEBRUARY", "MARCH", "APRIL", "MAY", "JUNE",
    "JULY", "AUGUST", "SEPTEMBER", "OCTOBER", "NOVEMBER", "DECEMBER"
)

private data class GrainDot(
    val xFrac: Float,
    val yFrac: Float,
    val radiusPx: Float,
    val dark: Boolean
)

private val FilmGrainDots: List<GrainDot> by lazy {
    val rnd = Random(20261206)
    List(160) {
        GrainDot(
            xFrac = rnd.nextFloat(),
            yFrac = rnd.nextFloat(),
            radiusPx = 0.8f + rnd.nextFloat() * 1.1f,
            dark = rnd.nextBoolean()
        )
    }
}

private suspend fun playSoftShutterClick() = withContext(Dispatchers.Default) {
    runCatching {
        val sampleRate = 22050
        val count = (sampleRate * 0.028f).roundToInt() // 28ms crisp mechanical click
        val pcm = ShortArray(count)
        val rnd = Random(918)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 175f)
            val body = sin(2.0 * PI * 1450.0 * t).toFloat() * 0.5f +
                (rnd.nextFloat() * 2f - 1f) * 0.5f
            val sample = (body * env * 0.18f * Short.MAX_VALUE).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            pcm[i] = sample.toShort()
        }
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val format = AudioFormat.Builder()
            .setSampleRate(sampleRate)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        val track = AudioTrack.Builder()
            .setAudioAttributes(attrs)
            .setAudioFormat(format)
            .setBufferSizeInBytes(pcm.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            delay(55)
        } finally {
            runCatching { track.stop() }
            track.release()
        }
    }
}

/**
 * Editorial Film & Magazine Lookbook Runway (`1주 쇼`):
 * - Gyroscope/tilt 3-plane 3D parallax (background / magazine masthead / foreground cutout)
 * - Optical Rack Focus (hero sharpens while background softens into DoF)
 * - Dolly Zoom (opposite hero/background scaling) + 3 rotating camera moves
 * - Zero-snap 720ms cinema crossfade + subtle film grain, aperture breath, 5% warm tone & print frame
 */
@Composable
fun EditorialRunwayStage(
    records: List<OutfitRecord>,
    activeIndex: Int,
    year: Int,
    monthNum: Int,
    isPlaying: Boolean,
    shutterSoundEnabled: Boolean,
    backgroundContent: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier
) {
    if (records.isEmpty()) {
        Box(modifier = modifier) {
            backgroundContent(Modifier.fillMaxSize())
        }
        return
    }

    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val safeIndex = ((activeIndex % records.size) + records.size) % records.size
    val activeRecord = records[safeIndex]

    // 1. Tilt / Gyroscope 3-plane spatial parallax
    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = if (sensorManager != null && sensor != null) {
            object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val nx = (-event.values[0] / 6.0f).coerceIn(-1f, 1f)
                    val ny = ((event.values[1] - 4.5f) / 6.0f).coerceIn(-1f, 1f)
                    tiltX += (nx - tiltX) * 0.12f
                    tiltY += (ny - tiltY) * 0.12f
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
        } else null

        if (listener != null && sensor != null) {
            sensorManager?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose {
            if (listener != null) {
                sensorManager?.unregisterListener(listener)
            }
        }
    }

    // Slide & Crossfade State
    val slideProgress = remember { Animatable(0f) }
    var lastShownIndex by remember { mutableIntStateOf(safeIndex) }
    var outgoingRecord by remember { mutableStateOf<OutfitRecord?>(null) }
    val outgoingAlpha = remember { Animatable(0f) }
    val outgoingScale = remember { Animatable(1.04f) }

    val pokeHopDp = remember { Animatable(0f) }
    val pokeTiltDeg = remember { Animatable(0f) }

    LaunchedEffect(safeIndex, isPlaying, records.size) {
        if (safeIndex != lastShownIndex) {
            val prevRec = records.getOrNull(lastShownIndex)
            val currentZoom = 0.88f + 0.16f * slideProgress.value
            lastShownIndex = safeIndex
            if (shutterSoundEnabled) {
                launch { playSoftShutterClick() }
            }
            if (prevRec != null) {
                outgoingRecord = prevRec
                outgoingScale.snapTo(currentZoom)
                outgoingAlpha.snapTo(1f)
                launch {
                    outgoingAlpha.animateTo(0f, tween(720, easing = FastOutSlowInEasing))
                    outgoingRecord = null
                }
                launch {
                    outgoingScale.animateTo(currentZoom + 0.05f, tween(720, easing = LinearEasing))
                }
            }
        }

        if (!isPlaying) {
            slideProgress.animateTo(0.55f, tween(380, easing = FastOutSlowInEasing))
        } else if (records.size == 1) {
            slideProgress.snapTo(0f)
            slideProgress.animateTo(0.60f, tween(2200, easing = FastOutSlowInEasing))
        } else {
            slideProgress.snapTo(0f)
            slideProgress.animateTo(1f, tween(durationMillis = 4200, easing = LinearEasing))
        }
    }

    val infinite = rememberInfiniteTransition(label = "editorial_breath")
    val breathClock by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Restart),
        label = "editorial_breath_clock"
    )

    val p = slideProgress.value.coerceIn(0f, 1f)

    // Dolly Zoom: hero glides forward 0.88x -> 1.04x while background pulls 1.06x -> 1.00x
    val heroScale = 0.88f + 0.16f * p
    val bgZoom = 1.06f - 0.06f * p

    // 3 Rotating Cinema Camera Moves (0: zoom-in, 1: vertical lookbook scan, 2: gentle horizontal pan)
    val cameraPanMode = safeIndex % 3
    val panX = when (cameraPanMode) {
        2 -> -10f + 18f * p
        else -> 0f
    }
    val panY = when (cameraPanMode) {
        1 -> 12f - 22f * p
        else -> 0f
    }

    // Rack Focus (first 0.55s: p 0..0.14): hero sharpens 2.0dp -> 0dp, background blurs 0dp -> 3.6dp
    val focusProgress = FastOutSlowInEasing.transform((p / 0.14f).coerceIn(0f, 1f))
    val dofEnvelope = sin(p * PI).toFloat().coerceIn(0.45f, 1f)
    val heroBlurDp = (2.0f * (1f - focusProgress)).dp
    val bgBlurDp = (3.6f * focusProgress * dofEnvelope).dp

    // Crossfade & Aperture Exposure Breath
    val heroAlpha = FastOutSlowInEasing.transform((p / 0.17f).coerceIn(0f, 1f))
    val apertureBreathAlpha = if (p < 0.09f) (1f - p / 0.09f) * 0.08f else 0f

    val swayDir = if (safeIndex % 2 == 0) 1f else -1f
    val editorialTurnY = swayDir * 4.5f * sin(p * PI).toFloat()
    val idleBreathScaleY = 1f + 0.007f * sin(breathClock)

    // Lower-third kinetic date line
    val captionAlpha = when {
        p < 0.16f -> 0f
        p < 0.28f -> ((p - 0.16f) / 0.12f).coerceIn(0f, 1f)
        p < 0.84f -> 1f
        else -> (1f - ((p - 0.84f) / 0.16f).coerceIn(0f, 1f))
    }
    val captionSlideDp = 8f * (1f - captionAlpha)

    fun triggerPoke() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        scope.launch {
            launch {
                pokeHopDp.snapTo(0f)
                pokeHopDp.animateTo(-9f, tween(110, easing = FastOutSlowInEasing))
                pokeHopDp.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))
            }
            launch {
                pokeTiltDeg.snapTo(0f)
                pokeTiltDeg.animateTo(5.0f, tween(80))
                pokeTiltDeg.animateTo(-3.8f, tween(95))
                pokeTiltDeg.animateTo(2.0f, tween(90))
                pokeTiltDeg.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow))
            }
        }
    }

    Box(modifier = modifier) {
        // Plane 1: Background (Parallax + Opposite Dolly Zoom + Rack Focus DoF Blur)
        val bgBaseMod = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = bgZoom
                scaleY = bgZoom
                translationX = with(density) { (-11f * tiltX - panX * 0.35f).dp.toPx() }
                translationY = with(density) { (-7f * tiltY - panY * 0.25f).dp.toPx() }
            }
        val bgMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && bgBlurDp.value > 0.15f) {
            bgBaseMod.blur(bgBlurDp)
        } else {
            bgBaseMod
        }
        backgroundContent(bgMod)

        // Subtle warm film tone unifying background & foreground + soft edge vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF6E7D4).copy(alpha = 0.05f))
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF1F1711).copy(alpha = 0.20f * dofEnvelope)
                        )
                    )
                )
        )

        // Plane 2: Magazine Cover Layered Masthead (positioned BEHIND hero cutout!)
        val monthTitle = MONTH_NAMES_EN.getOrElse((monthNum - 1).coerceIn(0, 11)) { "LOOKBOOK" }
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = 24.dp, start = 16.dp, end = 16.dp)
                .graphicsLayer {
                    translationX = with(density) { (-4f * tiltX + panX * 0.45f).dp.toPx() }
                    translationY = with(density) { (-3f * tiltY + panY * 0.35f).dp.toPx() }
                    alpha = 0.90f
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = monthTitle,
                fontFamily = FontFamily.Serif,
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp,
                textAlign = TextAlign.Center,
                color = Color(0xFFFFFBF4).copy(alpha = 0.28f)
            )
            Text(
                text = "$year · ENTRYWAY LOOKBOOK",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.4.sp,
                color = Color(0xFFFFFBF4).copy(alpha = 0.34f)
            )
        }

        // Plane 3A: Outgoing Crossfade Layer (smoothly finishes zoom as it dissolves)
        outgoingRecord?.let { outRec ->
            val outA = outgoingAlpha.value
            if (outA > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 10.dp, end = 10.dp, top = 14.dp, bottom = 46.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    OutfitRecordVisual(
                        record = outRec,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxHeight(0.86f)
                            .padding(bottom = 3.dp)
                            .graphicsLayer {
                                transformOrigin = TransformOrigin(0.5f, 1.0f)
                                translationX = with(density) { (7f * tiltX).dp.toPx() }
                                translationY = with(density) { (4f * tiltY).dp.toPx() }
                                scaleX = outgoingScale.value
                                scaleY = outgoingScale.value
                                alpha = outA
                            }
                    )
                }
            }
        }

        // Plane 3B: Primary Hero Cutout (IN FRONT of magazine masthead)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 10.dp, end = 10.dp, top = 14.dp, bottom = 46.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            val totalXPx = with(density) { (7f * tiltX + panX).dp.toPx() }
            val totalYPx = with(density) { (4f * tiltY + panY + pokeHopDp.value).dp.toPx() }
            val shadowScale = (heroScale / 1.04f) * (1f - (absOrZero(pokeHopDp.value) / 26f).coerceIn(0f, 0.3f))

            // 2-Layer Grounded Shadow
            Canvas(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .width((96f * shadowScale).dp)
                    .height(14.dp)
                    .graphicsLayer {
                        translationX = totalXPx
                        alpha = heroAlpha
                    }
            ) {
                drawOval(color = Color(0xFF2F231A).copy(alpha = 0.16f))
                drawOval(
                    color = Color(0xFF231912).copy(alpha = 0.28f),
                    topLeft = Offset(size.width * 0.18f, size.height * 0.26f),
                    size = Size(size.width * 0.64f, size.height * 0.48f)
                )
            }

            val heroBaseMod = Modifier
                .fillMaxHeight(0.86f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { triggerPoke() }
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 1.0f)
                    cameraDistance = 16f * density.density
                    translationX = totalXPx
                    translationY = totalYPx
                    scaleX = heroScale
                    scaleY = heroScale * idleBreathScaleY
                    rotationZ = pokeTiltDeg.value
                    rotationY = editorialTurnY
                    alpha = heroAlpha
                }
            val heroMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && heroBlurDp.value > 0.1f) {
                heroBaseMod.blur(heroBlurDp)
            } else {
                heroBaseMod
            }

            Box(modifier = heroMod) {
                OutfitRecordVisual(
                    record = activeRecord,
                    contentDescription = "주간 런웨이 코디",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxHeight().padding(bottom = 3.dp)
                )
            }
        }

        // Top Film Layer: Analog 35mm Film Grain + Aperture Exposure Breath + Print Border Frame
        Canvas(modifier = Modifier.fillMaxSize()) {
            FilmGrainDots.forEach { dot ->
                drawCircle(
                    color = if (dot.dark) Color.Black.copy(alpha = 0.028f) else Color.White.copy(alpha = 0.032f),
                    radius = dot.radiusPx,
                    center = Offset(dot.xFrac * size.width, dot.yFrac * size.height)
                )
            }
            if (apertureBreathAlpha > 0.002f) {
                drawRect(color = Color(0xFFFFFBF2).copy(alpha = apertureBreathAlpha))
            }
        }

        // Minimal Film Print Inner Frame
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(7.dp)
                .border(1.dp, Color(0xFFFAF6F0).copy(alpha = 0.58f), RoundedCornerShape(11.dp))
        )

        // Magazine Lower-Third Kinetic Date Line above bottom HUD
        if (captionAlpha > 0.02f) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp, bottom = 46.dp)
                    .graphicsLayer {
                        alpha = captionAlpha
                        translationY = with(density) { captionSlideDp.dp.toPx() }
                    },
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width((84f * captionAlpha).dp)
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.86f))
                )
                Text(
                    text = "LOOK ${safeIndex + 1} · ${monthNum}월 ${activeRecord.day}일 ${activeRecord.timeLabel}",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp,
                    color = Color.White.copy(alpha = 0.94f)
                )
            }
        }
    }
}

private fun absOrZero(v: Float): Float = kotlin.math.abs(v)
