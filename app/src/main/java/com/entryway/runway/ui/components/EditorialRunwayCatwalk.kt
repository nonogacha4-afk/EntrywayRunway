package com.entryway.runway.ui.components

import android.content.Context
import android.graphics.BitmapFactory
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
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.entryway.runway.data.OutfitRecord
import com.entryway.runway.data.SaveType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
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

private fun resolveRecordFilePath(record: OutfitRecord): String? =
    if (record.saveType == SaveType.CUTOUT) {
        record.cutoutPath ?: record.originalPath
    } else {
        record.originalPath ?: record.cutoutPath
    }

private suspend fun playSoftShutterClick() = withContext(Dispatchers.Default) {
    runCatching {
        val sampleRate = 22050
        val count = (sampleRate * 0.028f).roundToInt()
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
 * Flicker-Free Editorial Film & Magazine Lookbook Runway (`1주 쇼`):
 * - Pre-decoded ImageBitmap cache + Dual Ping-Pong Slots for zero blank/flash frames
 * - Continuous Ken Burns background zoom & steady DoF blur
 * - Gyroscope 3-plane 3D parallax + optical Rack Focus + subtle Dolly zoom & 3 rotating camera pans
 */
@Composable
fun EditorialRunwayStage(
    records: List<OutfitRecord>,
    activeIndex: Int,
    year: Int,
    monthNum: Int,
    isPlaying: Boolean,
    shutterSoundEnabled: Boolean,
    onSwipeStep: (Int) -> Unit = {},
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

    // Pre-decode all slide bitmaps once on IO so transitions never wait on async Coil decode
    val predecodedBitmaps by produceState<Map<String, ImageBitmap>>(initialValue = emptyMap(), records) {
        value = withContext(Dispatchers.IO) {
            val map = HashMap<String, ImageBitmap>(records.size)
            for (rec in records) {
                val path = resolveRecordFilePath(rec) ?: continue
                if (map.containsKey(path)) continue
                val file = File(path)
                if (!file.exists()) continue
                val optsBounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, optsBounds)
                val maxDim = max(optsBounds.outWidth, optsBounds.outHeight)
                var sample = 1
                while (maxDim / sample > 1400) sample *= 2
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                val bmp = BitmapFactory.decodeFile(path, opts) ?: continue
                map[path] = bmp.asImageBitmap()
            }
            map
        }
    }

    // Gyroscope / Tilt 3-plane spatial parallax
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

    // True Dual Ping-Pong Slots (Slot 0 & Slot 1 in fixed Compose tree positions -> zero node recreation flicker)
    var activeSlot by remember(records) { mutableIntStateOf(0) }
    val slotRecords = remember(records) {
        mutableStateListOf<OutfitRecord?>(activeRecord, null)
    }
    val slotIndices = remember(records) {
        mutableStateListOf(safeIndex, safeIndex)
    }
    val slotAlphas = remember(records) {
        listOf(Animatable(1f), Animatable(0f))
    }
    val slotProgresses = remember(records) {
        listOf(Animatable(0f), Animatable(0f))
    }

    val pokeHopDp = remember { Animatable(0f) }
    val pokeTiltDeg = remember { Animatable(0f) }
    val currentOnSwipeStep by rememberUpdatedState(onSwipeStep)

    LaunchedEffect(records, safeIndex, isPlaying) {
        val currentIdxInActive = slotIndices[activeSlot]
        val isSlideSwitch = currentIdxInActive != safeIndex || slotRecords[activeSlot] == null

        if (isSlideSwitch && slotRecords[activeSlot] != null) {
            val oldSlot = activeSlot
            val newSlot = 1 - activeSlot

            slotRecords[newSlot] = activeRecord
            slotIndices[newSlot] = safeIndex
            slotAlphas[newSlot].snapTo(0f)
            slotProgresses[newSlot].snapTo(0f)
            activeSlot = newSlot

            if (shutterSoundEnabled) {
                launch { playSoftShutterClick() }
            }

            // Old slot gracefully fades out while continuing forward zoom (zero reverse/snap)
            val oldStartP = slotProgresses[oldSlot].value
            launch {
                slotAlphas[oldSlot].animateTo(0f, tween(760, easing = FastOutSlowInEasing))
                if (activeSlot != oldSlot) {
                    slotRecords[oldSlot] = null
                }
            }
            launch {
                slotProgresses[oldSlot].animateTo(
                    targetValue = (oldStartP + 0.20f).coerceAtMost(1.25f),
                    animationSpec = tween(760, easing = LinearEasing)
                )
            }

            // New slot smoothly fades in and zooms
            launch {
                slotAlphas[newSlot].animateTo(1f, tween(760, easing = FastOutSlowInEasing))
            }
            if (!isPlaying) {
                slotProgresses[newSlot].animateTo(0.55f, tween(420, easing = FastOutSlowInEasing))
            } else if (records.size == 1) {
                slotProgresses[newSlot].animateTo(0.60f, tween(2200, easing = FastOutSlowInEasing))
            } else {
                slotProgresses[newSlot].animateTo(1f, tween(durationMillis = 4200, easing = LinearEasing))
            }
        } else {
            // Initial frame or play/pause toggle on active slot
            val slot = activeSlot
            slotRecords[slot] = activeRecord
            slotIndices[slot] = safeIndex
            if (slotAlphas[slot].value < 1f) {
                launch { slotAlphas[slot].animateTo(1f, tween(320, easing = FastOutSlowInEasing)) }
            }
            if (!isPlaying) {
                slotProgresses[slot].animateTo(0.55f, tween(380, easing = FastOutSlowInEasing))
            } else if (records.size == 1) {
                if (slotProgresses[slot].value < 0.05f) {
                    slotProgresses[slot].animateTo(0.60f, tween(2200, easing = FastOutSlowInEasing))
                }
            } else {
                val curP = slotProgresses[slot].value.coerceIn(0f, 0.99f)
                val remainingMs = ((1f - curP) * 4200f).roundToInt().coerceAtLeast(350)
                slotProgresses[slot].animateTo(1f, tween(durationMillis = remainingMs, easing = LinearEasing))
            }
        }
    }

    val infinite = rememberInfiniteTransition(label = "editorial_smooth")
    val breathClock by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Restart),
        label = "editorial_breath_clock"
    )
    // Continuous smooth Ken Burns background motion (never resets on slide change)
    val bgKenBurns by infinite.animateFloat(
        initialValue = 1.00f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(8400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bg_ken_burns"
    )

    val bgBlurDp by animateDpAsState(
        targetValue = 3.2.dp,
        animationSpec = tween(500),
        label = "bg_dof_blur"
    )

    val activeP = slotProgresses[activeSlot].value.coerceIn(0f, 1f)
    val captionAlpha = when {
        activeP < 0.14f -> 0f
        activeP < 0.26f -> ((activeP - 0.14f) / 0.12f).coerceIn(0f, 1f)
        activeP < 0.84f -> 1f
        else -> (1f - ((activeP - 0.84f) / 0.16f).coerceIn(0f, 1f))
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

    val swipeModifier = modifier.pointerInput(records.size) {
        var totalDragX = 0f
        detectHorizontalDragGestures(
            onDragStart = { totalDragX = 0f },
            onHorizontalDrag = { _, dragAmount -> totalDragX += dragAmount },
            onDragEnd = {
                val thresholdPx = with(density) { 42.dp.toPx() }
                if (records.size > 1 && abs(totalDragX) >= thresholdPx) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    currentOnSwipeStep(if (totalDragX < 0f) 1 else -1)
                }
                totalDragX = 0f
            },
            onDragCancel = { totalDragX = 0f }
        )
    }

    Box(modifier = swipeModifier) {
        // Plane 1: Background (continuous Ken Burns zoom + steady DoF blur + tilt parallax)
        val bgBaseMod = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = bgKenBurns
                scaleY = bgKenBurns
                translationX = with(density) { (-11f * tiltX).dp.toPx() }
                translationY = with(density) { (-7f * tiltY).dp.toPx() }
            }
        val bgMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            bgBaseMod.blur(bgBlurDp)
        } else {
            bgBaseMod
        }
        backgroundContent(bgMod)

        // Subtle warm film tone + soft steady radial vignette (no brightness jumps)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF6E7D4).copy(alpha = 0.05f))
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF1F1711).copy(alpha = 0.18f)
                        )
                    )
                )
        )

        // Plane 2: Magazine Cover Layered Masthead (BEHIND cutouts)
        val monthTitle = MONTH_NAMES_EN.getOrElse((monthNum - 1).coerceIn(0, 11)) { "LOOKBOOK" }
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = 24.dp, start = 16.dp, end = 16.dp)
                .graphicsLayer {
                    translationX = with(density) { (-4f * tiltX).dp.toPx() }
                    translationY = with(density) { (-3f * tiltY).dp.toPx() }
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

        // Plane 3: Fixed Ping-Pong Dual Cutout Slots (Slot 0 & Slot 1)
        for (slot in 0..1) {
            val rec = slotRecords[slot]
            val slotAlpha = slotAlphas[slot].value
            if (rec != null && slotAlpha > 0.005f) {
                val p = slotProgresses[slot].value
                val idx = slotIndices[slot]
                val isCurrentActive = slot == activeSlot

                // Smooth optical dolly zoom-in + 3 rotating subtle camera pans
                val heroScale = 0.88f + 0.16f * p
                val panMode = idx % 3
                val panX = if (panMode == 2) -10f + 18f * p else 0f
                val panY = if (panMode == 1) 12f - 22f * p else 0f

                val swayDir = if (idx % 2 == 0) 1f else -1f
                val editorialTurnY = swayDir * 4.5f * sin(p.coerceIn(0f, 1f) * PI).toFloat()
                val idleBreathScaleY = 1f + 0.007f * sin(breathClock)

                // Optical Rack Focus on incoming slot (1.6dp -> 0dp over first 0.55s)
                val rackProgress = FastOutSlowInEasing.transform((p / 0.14f).coerceIn(0f, 1f))
                val heroBlurDp = if (isCurrentActive) (1.6f * (1f - rackProgress)).dp else 0.dp

                val hopDp = if (isCurrentActive) pokeHopDp.value else 0f
                val pokeDeg = if (isCurrentActive) pokeTiltDeg.value else 0f
                val totalXPx = with(density) { (7f * tiltX + panX).dp.toPx() }
                val totalYPx = with(density) { (4f * tiltY + panY + hopDp).dp.toPx() }
                val shadowScale = (heroScale / 1.04f).coerceIn(0.75f, 1.15f) *
                    (1f - (abs(hopDp) / 26f).coerceIn(0f, 0.3f))

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(if (isCurrentActive) 1f else 0f)
                        .padding(start = 10.dp, end = 10.dp, top = 14.dp, bottom = 46.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    // 2-Layer Grounded Floor Shadow
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .width((96f * shadowScale).dp)
                            .height(14.dp)
                            .graphicsLayer {
                                translationX = totalXPx
                                translationY = with(density) { (4f * tiltY + panY).dp.toPx() }
                                alpha = slotAlpha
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
                        .let { m ->
                            if (isCurrentActive) {
                                m.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { triggerPoke() }
                            } else m
                        }
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0.5f, 1.0f)
                            cameraDistance = 16f * density.density
                            translationX = totalXPx
                            translationY = totalYPx
                            scaleX = heroScale
                            scaleY = heroScale * idleBreathScaleY
                            rotationZ = pokeDeg
                            rotationY = editorialTurnY
                            alpha = slotAlpha
                        }
                    val heroMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && heroBlurDp.value > 0.1f) {
                        heroBaseMod.blur(heroBlurDp)
                    } else {
                        heroBaseMod
                    }

                    val predecoded = resolveRecordFilePath(rec)?.let { predecodedBitmaps[it] }
                    Box(modifier = heroMod) {
                        if (predecoded != null) {
                            Image(
                                bitmap = predecoded,
                                contentDescription = "주간 런웨이 코디",
                                contentScale = ContentScale.Fit,
                                alignment = Alignment.BottomCenter,
                                modifier = Modifier.fillMaxHeight().padding(bottom = 3.dp)
                            )
                        } else {
                            OutfitRecordVisual(
                                record = rec,
                                contentDescription = "주간 런웨이 코디",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxHeight().padding(bottom = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        // Top Film Grain Overlay (no flash!)
        Canvas(modifier = Modifier.fillMaxSize().zIndex(2f)) {
            FilmGrainDots.forEach { dot ->
                drawCircle(
                    color = if (dot.dark) Color.Black.copy(alpha = 0.028f) else Color.White.copy(alpha = 0.032f),
                    radius = dot.radiusPx,
                    center = Offset(dot.xFrac * size.width, dot.yFrac * size.height)
                )
            }
        }

        // Minimal Film Print Inner Frame
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(3f)
                .padding(7.dp)
                .border(1.dp, Color(0xFFFAF6F0).copy(alpha = 0.58f), RoundedCornerShape(11.dp))
        )

        // Magazine Lower-Third Kinetic Date Line
        if (captionAlpha > 0.02f) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .zIndex(4f)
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
