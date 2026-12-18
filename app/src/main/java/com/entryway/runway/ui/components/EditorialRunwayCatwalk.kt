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
import android.net.Uri
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import com.entryway.runway.data.BackdropVisual
import com.entryway.runway.data.DefaultRunwayBackdrops
import com.entryway.runway.data.MagazineEdition
import com.entryway.runway.data.OutfitRecord
import com.entryway.runway.data.RunwayLookItem
import com.entryway.runway.data.RunwayTransitionStyle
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

@Composable
fun EditorialBackdropRenderer(
    backdropId: String,
    customBackdropUri: String?,
    modifier: Modifier = Modifier
) {
    val bd = DefaultRunwayBackdrops.find { it.id == backdropId } ?: DefaultRunwayBackdrops.first()
    when (val vis = bd.visual) {
        is BackdropVisual.DrawableBg -> {
            val bgId = rememberDrawableId(vis.drawableName)
            if (bgId != 0) {
                Image(
                    painter = painterResource(id = bgId),
                    contentDescription = bd.label,
                    contentScale = ContentScale.Crop,
                    modifier = modifier
                )
            } else {
                Box(
                    modifier = modifier.background(
                        Brush.verticalGradient(listOf(Color(0xFFF6F4EF), Color(0xFFE7DFD3)))
                    )
                )
            }
        }
        is BackdropVisual.CustomPhoto -> {
            if (!customBackdropUri.isNullOrBlank()) {
                AsyncImage(
                    model = Uri.parse(customBackdropUri),
                    contentDescription = "내 사진 배경",
                    contentScale = ContentScale.Crop,
                    modifier = modifier
                )
            } else {
                Box(
                    modifier = modifier.background(
                        Brush.verticalGradient(listOf(Color(0xFFF6F4EF), Color(0xFFEAE2D6)))
                    )
                )
            }
        }
        is BackdropVisual.StudioBg -> {
            Column(modifier = modifier) {
                Box(
                    modifier = Modifier
                        .weight(0.76f)
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color(vis.topHex), Color(vis.wallHex))))
                )
                Box(
                    modifier = Modifier
                        .weight(0.24f)
                        .fillMaxWidth()
                        .background(Color(vis.floorHex))
                )
            }
        }
    }
}

/**
 * Runway 2.0 Motion Graphics Engine:
 * - Zero-flicker Pre-decoded ImageBitmap Cache + Dual Ping-Pong Slots
 * - 3 Selectable Editorial Transitions (Optical Dissolve, Paper Wipe, Silhouette Color Reveal)
 * - Auto-rotating 5 bespoke backdrops per Magazine Edition + custom Depth-of-Field blur
 * - 4 Authentic Magazine Editions (VOGUE, POPEYE, KINFOLK, FILM) + Opening Cover Title Card
 */
@Composable
fun EditorialRunwayStage(
    items: List<RunwayLookItem>,
    activeIndex: Int,
    edition: MagazineEdition,
    transitionStyle: RunwayTransitionStyle,
    backdropBlurDp: Float,
    selectedBackdropId: String,
    autoRotateBackdrop: Boolean,
    customBackdropUri: String?,
    isPlaying: Boolean,
    shutterSoundEnabled: Boolean,
    onSwipeStep: (Int) -> Unit = {},
    onTapStage: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val activeItem = items.getOrNull(((activeIndex % items.size.coerceAtLeast(1)) + items.size.coerceAtLeast(1)) % items.size.coerceAtLeast(1))
    val safeIndex = if (items.isEmpty()) 0 else ((activeIndex % items.size) + items.size) % items.size

    val resolvedBackdropId = when {
        selectedBackdropId == "custom" -> "custom"
        autoRotateBackdrop && edition.backdropIds.isNotEmpty() ->
            edition.backdropIds[safeIndex % edition.backdropIds.size]
        else -> selectedBackdropId
    }

    if (items.isEmpty() || activeItem == null) {
        Box(
            modifier = modifier
                .background(Color(0xFFF4EFE8))
                .pointerInput(Unit) { detectTapGestures(onTap = { onTapStage() }) }
        ) {
            EditorialBackdropRenderer(
                backdropId = resolvedBackdropId,
                customBackdropUri = customBackdropUri,
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }

    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val predecodedBitmaps by produceState<Map<String, ImageBitmap>>(initialValue = emptyMap(), items) {
        value = withContext(Dispatchers.IO) {
            val map = HashMap<String, ImageBitmap>(items.size)
            for (item in items) {
                val path = resolveRecordFilePath(item.record) ?: continue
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

    // Brief editorial opening cover title card on edition change
    var showTitleCard by remember { mutableStateOf(true) }
    LaunchedEffect(edition, items.size) {
        showTitleCard = true
        delay(950)
        showTitleCard = false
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

    // Dual Ping-Pong Slots + Wipe/Silhouette transition Animatables
    var activeSlot by remember(items) { mutableIntStateOf(0) }
    val slotItems = remember(items) { mutableStateListOf<RunwayLookItem?>(activeItem, null) }
    val slotIndices = remember(items) { mutableStateListOf(safeIndex, safeIndex) }
    val slotAlphas = remember(items) { listOf(Animatable(1f), Animatable(0f)) }
    val slotProgresses = remember(items) { listOf(Animatable(0f), Animatable(0f)) }
    val slotRevealFrac = remember(items) { listOf(Animatable(1f), Animatable(1f)) }
    val slotColorMix = remember(items) { listOf(Animatable(1f), Animatable(1f)) }
    var lastDirection by remember { mutableIntStateOf(1) }

    val pokeHopDp = remember { Animatable(0f) }
    val pokeTiltDeg = remember { Animatable(0f) }
    val currentOnSwipeStep by rememberUpdatedState(onSwipeStep)
    val currentOnTapStage by rememberUpdatedState(onTapStage)

    LaunchedEffect(items, safeIndex, isPlaying, transitionStyle) {
        val currentIdxInActive = slotIndices[activeSlot]
        val isSlideSwitch = currentIdxInActive != safeIndex || slotItems[activeSlot] == null

        if (isSlideSwitch && slotItems[activeSlot] != null) {
            val oldSlot = activeSlot
            val newSlot = 1 - activeSlot

            slotItems[newSlot] = activeItem
            slotIndices[newSlot] = safeIndex
            slotProgresses[newSlot].snapTo(0f)
            activeSlot = newSlot

            if (shutterSoundEnabled) {
                launch { playSoftShutterClick() }
            }

            val oldStartP = slotProgresses[oldSlot].value
            when (transitionStyle) {
                RunwayTransitionStyle.DISSOLVE -> {
                    slotAlphas[newSlot].snapTo(0f)
                    slotRevealFrac[newSlot].snapTo(1f)
                    slotColorMix[newSlot].snapTo(1f)
                    launch {
                        slotAlphas[oldSlot].animateTo(0f, tween(760, easing = FastOutSlowInEasing))
                        if (activeSlot != oldSlot) slotItems[oldSlot] = null
                    }
                    launch {
                        slotAlphas[newSlot].animateTo(1f, tween(760, easing = FastOutSlowInEasing))
                    }
                }
                RunwayTransitionStyle.WIPE -> {
                    slotAlphas[newSlot].snapTo(1f)
                    slotRevealFrac[newSlot].snapTo(0f)
                    slotColorMix[newSlot].snapTo(1f)
                    launch {
                        slotRevealFrac[newSlot].animateTo(1f, tween(620, easing = FastOutSlowInEasing))
                        delay(80)
                        if (activeSlot != oldSlot) {
                            slotAlphas[oldSlot].snapTo(0f)
                            slotItems[oldSlot] = null
                        }
                    }
                }
                RunwayTransitionStyle.SILHOUETTE -> {
                    slotAlphas[newSlot].snapTo(0f)
                    slotRevealFrac[newSlot].snapTo(1f)
                    slotColorMix[newSlot].snapTo(0f)
                    launch {
                        slotAlphas[oldSlot].animateTo(0f, tween(420, easing = FastOutSlowInEasing))
                        if (activeSlot != oldSlot) slotItems[oldSlot] = null
                    }
                    launch {
                        slotAlphas[newSlot].animateTo(1f, tween(280, easing = FastOutSlowInEasing))
                        delay(180)
                        slotColorMix[newSlot].animateTo(1f, tween(480, easing = FastOutSlowInEasing))
                    }
                }
            }

            launch {
                slotProgresses[oldSlot].animateTo(
                    targetValue = (oldStartP + 0.20f).coerceAtMost(1.25f),
                    animationSpec = tween(760, easing = LinearEasing)
                )
            }

            if (!isPlaying) {
                slotProgresses[newSlot].animateTo(0.55f, tween(420, easing = FastOutSlowInEasing))
            } else if (items.size == 1) {
                slotProgresses[newSlot].animateTo(0.60f, tween(2200, easing = FastOutSlowInEasing))
            } else {
                slotProgresses[newSlot].animateTo(1f, tween(durationMillis = 4200, easing = LinearEasing))
            }
        } else {
            val slot = activeSlot
            slotItems[slot] = activeItem
            slotIndices[slot] = safeIndex
            slotRevealFrac[slot].snapTo(1f)
            slotColorMix[slot].snapTo(1f)
            if (slotAlphas[slot].value < 1f) {
                launch { slotAlphas[slot].animateTo(1f, tween(320, easing = FastOutSlowInEasing)) }
            }
            if (!isPlaying) {
                slotProgresses[slot].animateTo(0.55f, tween(380, easing = FastOutSlowInEasing))
            } else if (items.size == 1) {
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
    val bgKenBurns by infinite.animateFloat(
        initialValue = 1.00f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(8400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bg_ken_burns"
    )
    val bgBlurDp by animateDpAsState(
        targetValue = backdropBlurDp.dp,
        animationSpec = tween(450),
        label = "bg_dof_blur"
    )

    val activeP = slotProgresses[activeSlot].value.coerceIn(0f, 1f)
    val captionAlpha = when {
        activeP < 0.10f -> 0f
        activeP < 0.22f -> ((activeP - 0.10f) / 0.12f).coerceIn(0f, 1f)
        activeP < 0.86f -> 1f
        else -> (1f - ((activeP - 0.86f) / 0.14f).coerceIn(0f, 1f))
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

    val stageGestureMod = modifier
        .pointerInput(Unit) {
            detectTapGestures(onTap = { currentOnTapStage() })
        }
        .pointerInput(items.size) {
            var totalDragX = 0f
            detectHorizontalDragGestures(
                onDragStart = { totalDragX = 0f },
                onHorizontalDrag = { _, dragAmount -> totalDragX += dragAmount },
                onDragEnd = {
                    val thresholdPx = with(density) { 42.dp.toPx() }
                    if (items.size > 1 && abs(totalDragX) >= thresholdPx) {
                        val dir = if (totalDragX < 0f) 1 else -1
                        lastDirection = dir
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        currentOnSwipeStep(dir)
                    }
                    totalDragX = 0f
                },
                onDragCancel = { totalDragX = 0f }
            )
        }

    // Edition Frame Wrapper styling
    val outerBgColor = when (edition) {
        MagazineEdition.KINFOLK -> Color(0xFFF6F1E9)
        MagazineEdition.FILM -> Color(0xFF1E1B18)
        else -> Color(0xFF1B1714)
    }

    Box(modifier = stageGestureMod.background(outerBgColor)) {
        // Inner editorial matte or 35mm film strip border
        val innerPad = when (edition) {
            MagazineEdition.KINFOLK -> Modifier.fillMaxSize().padding(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 36.dp)
            MagazineEdition.FILM -> Modifier.fillMaxSize().padding(start = 8.dp, top = 20.dp, end = 8.dp, bottom = 22.dp)
            else -> Modifier.fillMaxSize()
        }

        // Film strip sprocket holes on top & bottom for FILM edition
        if (edition == MagazineEdition.FILM) {
            Canvas(modifier = Modifier.fillMaxSize().zIndex(6f)) {
                val holeW = 14.dp.toPx()
                val holeH = 7.dp.toPx()
                val step = 28.dp.toPx()
                var x = 14.dp.toPx()
                while (x + holeW < size.width - 10.dp.toPx()) {
                    drawRoundRect(
                        color = Color(0xFF3A342E),
                        topLeft = Offset(x, 6.dp.toPx()),
                        size = Size(holeW, holeH),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                    drawRoundRect(
                        color = Color(0xFF3A342E),
                        topLeft = Offset(x, size.height - 14.dp.toPx()),
                        size = Size(holeW, holeH),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                    x += step
                }
            }
        }

        Box(modifier = innerPad.clip(RoundedCornerShape(if (edition == MagazineEdition.KINFOLK) 4.dp else 0.dp))) {
            // Plane 1: Smooth Crossfading 5-variation Bespoke Background + Ken Burns + DoF Blur
            val bgBaseMod = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = bgKenBurns
                    scaleY = bgKenBurns
                    translationX = with(density) { (-11f * tiltX).dp.toPx() }
                    translationY = with(density) { (-7f * tiltY).dp.toPx() }
                }
            val bgMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && bgBlurDp.value > 0.2f) {
                bgBaseMod.blur(bgBlurDp)
            } else {
                bgBaseMod
            }

            Crossfade(
                targetState = resolvedBackdropId,
                animationSpec = tween(760, easing = FastOutSlowInEasing),
                label = "edition_backdrop_crossfade",
                modifier = bgMod
            ) { bdId ->
                EditorialBackdropRenderer(
                    backdropId = bdId,
                    customBackdropUri = customBackdropUri,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Soft tonal film wash + steady radial vignette
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFF6E7D4).copy(alpha = if (edition == MagazineEdition.FILM) 0.08f else 0.04f))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.Transparent, Color(0xFF1F1711).copy(alpha = 0.20f))
                        )
                    )
            )

            // Plane 2: Edition-specific Magazine Masthead BEHIND cutouts
            val monthTitle = MONTH_NAMES_EN.getOrElse((activeItem.yearMonth.monthValue - 1).coerceIn(0, 11)) { "LOOKBOOK" }
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(top = 26.dp, start = 16.dp, end = 16.dp)
                    .graphicsLayer {
                        translationX = with(density) { (-4f * tiltX).dp.toPx() }
                        translationY = with(density) { (-3f * tiltY).dp.toPx() }
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                when (edition) {
                    MagazineEdition.VOGUE -> {
                        Text(
                            text = edition.masthead,
                            fontFamily = FontFamily.Serif,
                            fontSize = 54.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 4.sp,
                            textAlign = TextAlign.Center,
                            color = Color(0xFFFFFBF4).copy(alpha = 0.78f)
                        )
                        Text(
                            text = "${activeItem.yearMonth.year} $monthTitle · ENTRYWAY",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 2.4.sp,
                            color = Color(0xFFFFFBF4).copy(alpha = 0.58f)
                        )
                    }
                    MagazineEdition.POPEYE -> {
                        Text(
                            text = edition.masthead,
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 46.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            textAlign = TextAlign.Center,
                            color = Color(0xFFFFFDF8).copy(alpha = 0.86f)
                        )
                        Text(
                            text = edition.subtitle,
                            fontFamily = FontFamily.Serif,
                            fontStyle = FontStyle.Italic,
                            fontSize = 11.5.sp,
                            color = Color(0xFFFFFBF4).copy(alpha = 0.74f)
                        )
                    }
                    MagazineEdition.KINFOLK -> {
                        Text(
                            text = edition.masthead,
                            fontFamily = FontFamily.Serif,
                            fontSize = 27.sp,
                            fontWeight = FontWeight.Light,
                            letterSpacing = 5.sp,
                            textAlign = TextAlign.Center,
                            color = Color(0xFF2B231B).copy(alpha = 0.62f)
                        )
                        Text(
                            text = "$monthTitle ${activeItem.yearMonth.year}",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 2.6.sp,
                            color = Color(0xFF2B231B).copy(alpha = 0.45f)
                        )
                    }
                    MagazineEdition.FILM -> {
                        Text(
                            text = edition.masthead,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 4.sp,
                            textAlign = TextAlign.Center,
                            color = Color(0xFFFFF4E2).copy(alpha = 0.56f)
                        )
                        Text(
                            text = "35MM · PORTRA LOOKBOOK",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.5.sp,
                            letterSpacing = 2.sp,
                            color = Color(0xFFFFF4E2).copy(alpha = 0.44f)
                        )
                    }
                }
            }

            // Plane 3: Fixed Ping-Pong Dual Cutout Slots
            for (slot in 0..1) {
                val item = slotItems[slot]
                val slotAlpha = slotAlphas[slot].value
                if (item != null && slotAlpha > 0.005f) {
                    val p = slotProgresses[slot].value
                    val idx = slotIndices[slot]
                    val isCurrentActive = slot == activeSlot
                    val revealFrac = slotRevealFrac[slot].value.coerceIn(0f, 1f)
                    val colorMix = slotColorMix[slot].value.coerceIn(0f, 1f)

                    val heroScale = 0.88f + 0.16f * p
                    val panMode = idx % 3
                    val panX = if (panMode == 2) -10f + 18f * p else 0f
                    val panY = if (panMode == 1) 12f - 22f * p else 0f

                    val swayDir = if (idx % 2 == 0) 1f else -1f
                    val editorialTurnY = swayDir * 4.5f * sin(p.coerceIn(0f, 1f) * PI).toFloat()
                    val idleBreathScaleY = 1f + 0.007f * sin(breathClock)

                    val rackProgress = FastOutSlowInEasing.transform((p / 0.14f).coerceIn(0f, 1f))
                    val heroBlurDp = if (isCurrentActive) (1.6f * (1f - rackProgress)).dp else 0.dp

                    val hopDp = if (isCurrentActive) pokeHopDp.value else 0f
                    val pokeDeg = if (isCurrentActive) pokeTiltDeg.value else 0f
                    val totalXPx = with(density) { (7f * tiltX + panX).dp.toPx() }
                    val totalYPx = with(density) { (4f * tiltY + panY + hopDp).dp.toPx() }
                    val shadowScale = (heroScale / 1.04f).coerceIn(0.75f, 1.15f) *
                        (1f - (abs(hopDp) / 26f).coerceIn(0f, 0.3f))

                    val wipeMod = if (revealFrac < 0.999f) {
                        Modifier.drawWithContent {
                            val leftEdge = if (lastDirection >= 0) size.width * (1f - revealFrac) else 0f
                            val rightEdge = if (lastDirection >= 0) size.width else size.width * revealFrac
                            clipRect(left = leftEdge, top = 0f, right = rightEdge, bottom = size.height) {
                                this@drawWithContent.drawContent()
                            }
                        }
                    } else Modifier

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(if (isCurrentActive) 1f else 0f)
                            .then(wipeMod)
                            .padding(start = 10.dp, end = 10.dp, top = 16.dp, bottom = 54.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Canvas(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .width((102f * shadowScale).dp)
                                .height(15.dp)
                                .graphicsLayer {
                                    translationX = totalXPx
                                    translationY = with(density) { (4f * tiltY + panY).dp.toPx() }
                                    alpha = slotAlpha
                                }
                        ) {
                            drawOval(color = Color(0xFF2F231A).copy(alpha = 0.18f))
                            drawOval(
                                color = Color(0xFF231912).copy(alpha = 0.30f),
                                topLeft = Offset(size.width * 0.18f, size.height * 0.26f),
                                size = Size(size.width * 0.64f, size.height * 0.48f)
                            )
                        }

                        val heroBaseMod = Modifier
                            .fillMaxHeight(0.84f)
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

                        val predecoded = resolveRecordFilePath(item.record)?.let { predecodedBitmaps[it] }
                        Box(modifier = heroMod) {
                            if (colorMix < 0.99f && predecoded != null) {
                                Image(
                                    bitmap = predecoded,
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    alignment = Alignment.BottomCenter,
                                    colorFilter = ColorFilter.tint(Color(0xFFD6CCBE), BlendMode.SrcAtop),
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .padding(bottom = 3.dp)
                                        .graphicsLayer { alpha = 1f - colorMix }
                                )
                            }
                            if (predecoded != null) {
                                Image(
                                    bitmap = predecoded,
                                    contentDescription = "매거진 런웨이 코디",
                                    contentScale = ContentScale.Fit,
                                    alignment = Alignment.BottomCenter,
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .padding(bottom = 3.dp)
                                        .graphicsLayer { alpha = colorMix }
                                )
                            } else {
                                OutfitRecordVisual(
                                    record = item.record,
                                    contentDescription = "매거진 런웨이 코디",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .padding(bottom = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Film grain overlay
            Canvas(modifier = Modifier.fillMaxSize().zIndex(2f)) {
                FilmGrainDots.forEach { dot ->
                    drawCircle(
                        color = if (dot.dark) Color.Black.copy(alpha = 0.028f) else Color.White.copy(alpha = 0.032f),
                        radius = dot.radiusPx,
                        center = Offset(dot.xFrac * size.width, dot.yFrac * size.height)
                    )
                }
            }

            // Edition-specific foreground accents
            val metaSuffix = listOfNotNull(
                activeItem.record.locationLabel,
                activeItem.record.weatherLabel?.let { wl ->
                    if (activeItem.record.tempC != null) "$wl ${activeItem.record.tempC}°" else wl
                }
            ).joinToString(" ").takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""
            if (captionAlpha > 0.02f && edition != MagazineEdition.KINFOLK) {
                val dateCaption = "${activeItem.yearMonth.year}.${"%02d".format(activeItem.yearMonth.monthValue)}.${"%02d".format(activeItem.record.day)}$metaSuffix"
                when (edition) {
                    MagazineEdition.VOGUE -> {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .zIndex(4f)
                                .padding(start = 18.dp, end = 18.dp, bottom = 58.dp)
                                .graphicsLayer {
                                    alpha = captionAlpha
                                    translationY = with(density) { captionSlideDp.dp.toPx() }
                                },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Box(
                                    modifier = Modifier
                                        .width((76f * captionAlpha).dp)
                                        .height(1.dp)
                                        .background(Color.White.copy(alpha = 0.85f))
                                )
                                Text(
                                    text = "LOOK ${safeIndex + 1} · $dateCaption",
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    color = Color.White.copy(alpha = 0.94f)
                                )
                            }
                            // Editorial barcode strip
                            Canvas(modifier = Modifier.width(46.dp).height(18.dp)) {
                                val bars = intArrayOf(3, 1, 4, 2, 1, 3, 2, 1, 4, 2)
                                var bx = 0f
                                bars.forEachIndexed { idx, w ->
                                    val bw = w.dp.toPx() * 0.7f
                                    if (idx % 2 == 0) {
                                        drawRect(
                                            color = Color.White.copy(alpha = 0.86f),
                                            topLeft = Offset(bx, 0f),
                                            size = Size(bw, size.height)
                                        )
                                    }
                                    bx += bw + 1.5.dp.toPx()
                                }
                            }
                        }
                    }
                    MagazineEdition.POPEYE -> {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFFC75B39).copy(alpha = 0.92f),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .zIndex(4f)
                                .padding(start = 16.dp, bottom = 58.dp)
                                .graphicsLayer {
                                    alpha = captionAlpha
                                    translationY = with(density) { captionSlideDp.dp.toPx() }
                                }
                        ) {
                            Text(
                                text = "ISSUE ${"%02d".format(activeItem.yearMonth.monthValue)} · $dateCaption · ${activeItem.record.timeLabel}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    MagazineEdition.FILM -> {
                        Text(
                            text = "'%02d %02d %02d  LOOK %02d".format(
                                activeItem.yearMonth.year % 100,
                                activeItem.yearMonth.monthValue,
                                activeItem.record.day,
                                safeIndex + 1
                            ),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = Color(0xFFFF932E).copy(alpha = 0.94f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .zIndex(4f)
                                .padding(end = 16.dp, bottom = 58.dp)
                                .graphicsLayer { alpha = captionAlpha }
                        )
                    }
                    MagazineEdition.KINFOLK -> Unit
                }
            }
        }

        // KINFOLK Archival Paper Mat Footer
        if (edition == MagazineEdition.KINFOLK) {
            val matMeta = listOfNotNull(
                activeItem.record.locationLabel,
                activeItem.record.weatherLabel?.let { wl ->
                    if (activeItem.record.tempC != null) "$wl ${activeItem.record.tempC}°" else wl
                }
            ).joinToString(" ").takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""
            val dateCaption = "${activeItem.yearMonth.year}.${"%02d".format(activeItem.yearMonth.monthValue)}.${"%02d".format(activeItem.record.day)}$matMeta"
            Text(
                text = "ENTRYWAY ARCHIVE · $dateCaption",
                fontFamily = FontFamily.Serif,
                fontSize = 10.sp,
                letterSpacing = 2.sp,
                color = Color(0xFF3E352D).copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
            )
        }

        // Brief Editorial Cover Title Card on entry / edition switch
        AnimatedVisibility(
            visible = showTitleCard,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(520)),
            modifier = Modifier.fillMaxSize().zIndex(8f)
        ) {
            val ym = activeItem.yearMonth
            val monthEn = MONTH_NAMES_EN.getOrElse((ym.monthValue - 1).coerceIn(0, 11)) { "LOOKBOOK" }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF1A1512).copy(alpha = 0.42f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Text(
                        text = "${ym.year} $monthEn · ${items.size} LOOKS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.4.sp,
                        color = Color(0xFFFFFBF4).copy(alpha = 0.85f)
                    )
                    Text(
                        text = edition.masthead,
                        fontFamily = if (edition == MagazineEdition.POPEYE) FontFamily.SansSerif else FontFamily.Serif,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp,
                        color = Color(0xFFFFFBF4)
                    )
                    Text(
                        text = edition.subtitle,
                        fontSize = 10.5.sp,
                        letterSpacing = 1.4.sp,
                        color = Color(0xFFFFFBF4).copy(alpha = 0.78f)
                    )
                }
            }
        }
    }
}
