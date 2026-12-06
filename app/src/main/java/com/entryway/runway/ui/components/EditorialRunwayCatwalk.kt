package com.entryway.runway.ui.components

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.entryway.runway.data.OutfitRecord
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private data class DustMoteSpec(
    val xFrac: Float,
    val yStart: Float,
    val radiusDp: Float,
    val speed: Float,
    val drift: Float,
    val phase: Float
)

private val SpotlightDustMotes = listOf(
    DustMoteSpec(0.38f, 0.18f, 1.8f, 0.22f, 0.025f, 0.2f),
    DustMoteSpec(0.47f, 0.34f, 1.3f, 0.16f, 0.018f, 1.1f),
    DustMoteSpec(0.55f, 0.25f, 2.0f, 0.19f, 0.022f, 2.4f),
    DustMoteSpec(0.43f, 0.52f, 1.5f, 0.25f, 0.030f, 3.2f),
    DustMoteSpec(0.59f, 0.44f, 1.2f, 0.15f, 0.015f, 4.1f),
    DustMoteSpec(0.51f, 0.66f, 1.9f, 0.21f, 0.024f, 5.0f),
    DustMoteSpec(0.36f, 0.62f, 1.4f, 0.18f, 0.020f, 0.9f),
    DustMoteSpec(0.62f, 0.28f, 1.6f, 0.20f, 0.026f, 3.8f),
    DustMoteSpec(0.49f, 0.78f, 1.3f, 0.14f, 0.016f, 2.0f)
)

/**
 * Editorial Paper-Theater Runway Stage (`1주 쇼`):
 * 4.2s synchronized choreography per outfit (perspective entrance -> 3D editorial pose + DoF + bokeh + kinetic lower-third -> alternating crossfade exit).
 */
@Composable
fun EditorialRunwayStage(
    records: List<OutfitRecord>,
    activeIndex: Int,
    monthNum: Int,
    isPlaying: Boolean,
    backgroundContent: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier
) {
    if (records.isEmpty()) {
        Box(modifier = modifier) {
            backgroundContent(Modifier.fillMaxSize())
        }
        return
    }

    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val safeIndex = ((activeIndex % records.size) + records.size) % records.size
    val activeRecord = records[safeIndex]
    val nextRecord = if (records.size > 1) records[(safeIndex + 1) % records.size] else null

    val progress = remember { Animatable(0f) }
    val pokeHopDp = remember { Animatable(0f) }
    val pokeTiltDeg = remember { Animatable(0f) }

    LaunchedEffect(safeIndex, isPlaying, records.size) {
        if (!isPlaying) {
            progress.animateTo(0.52f, tween(340, easing = FastOutSlowInEasing))
        } else if (records.size == 1) {
            progress.snapTo(0f)
            progress.animateTo(0.52f, tween(1600, easing = FastOutSlowInEasing))
        } else {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(durationMillis = 4150, easing = LinearEasing))
        }
    }

    val infinite = rememberInfiniteTransition(label = "runway_atmosphere")
    val ambientClock by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "runway_ambient_clock"
    )

    val p = progress.value.coerceIn(0f, 1f)
    val exitDir = if (safeIndex % 2 == 0) -1f else 1f

    // Phase strengths
    val entranceU = (p / 0.32f).coerceIn(0f, 1f).let { FastOutSlowInEasing.transform(it) }
    val poseFocusStrength = when {
        p < 0.24f -> 0f
        p < 0.38f -> FastOutSlowInEasing.transform(((p - 0.24f) / 0.14f).coerceIn(0f, 1f))
        p < 0.72f -> 1f
        p < 0.86f -> 1f - FastOutSlowInEasing.transform(((p - 0.72f) / 0.14f).coerceIn(0f, 1f))
        else -> 0f
    }
    val exitV = ((p - 0.74f) / 0.26f).coerceIn(0f, 1f).let { v -> v * v } // EaseIn exit

    // Perspective 3-factor sync + follow-through walk
    val perspectiveScale = when {
        p < 0.32f -> 0.64f + 0.36f * entranceU
        p < 0.74f -> 1f
        else -> 1f - 0.08f * exitV
    }
    val depthOffsetDp = when {
        p < 0.32f -> -58f * (1f - entranceU)
        p < 0.74f -> 0f
        else -> -10f * exitV
    }
    val walkBounceDp = when {
        p < 0.32f -> {
            val stepPhase = entranceU * 3.5f * PI.toFloat()
            -abs(sin(stepPhase)) * 5.2f * (1f - entranceU * 0.35f)
        }
        p >= 0.74f -> {
            val stepPhase = exitV * 2.5f * PI.toFloat()
            -abs(sin(stepPhase)) * 4.5f
        }
        else -> 0f
    }
    val followThroughTiltZ = when {
        p < 0.32f -> {
            val stepPhase = entranceU * 3.5f * PI.toFloat()
            1.9f * sin(stepPhase - 0.45f) * (1f - entranceU * 0.25f)
        }
        p >= 0.74f -> {
            val stepPhase = exitV * 2.5f * PI.toFloat()
            2.1f * sin(stepPhase - 0.35f) + exitDir * 1.4f * exitV
        }
        else -> 0.9f * sin(ambientClock * 0.5f)
    }

    // Gentle 3D editorial turn (max +/-10 deg, never flips 180 deg)
    val editorialTurnY = when {
        p in 0.34f..0.72f -> {
            val k = (p - 0.34f) / 0.38f
            val angle = when {
                k < 0.35f -> 9.5f * FastOutSlowInEasing.transform(k / 0.35f)
                k < 0.72f -> 9.5f - 15.5f * FastOutSlowInEasing.transform((k - 0.35f) / 0.37f)
                else -> -6.0f * (1f - FastOutSlowInEasing.transform((k - 0.72f) / 0.28f))
            }
            angle * (if (safeIndex % 2 == 0) 1f else -1f)
        }
        else -> 0f
    }

    val idleBreathScaleY = if (p in 0.32f..0.74f) 1f + 0.009f * sin(ambientClock) else 1f
    val heroTransX = exitDir * 125f * exitV
    val heroAlpha = when {
        p < 0.10f -> (p / 0.10f).coerceIn(0f, 1f)
        p > 0.78f -> (1f - ((p - 0.78f) / 0.22f).coerceIn(0f, 1f))
        else -> 1f
    }

    // Background Ken Burns + Depth of Field + Opposite Parallax
    val bgZoom = 1.00f + 0.042f * (p.coerceAtMost(0.74f) / 0.74f)
    val bgParallaxX = -exitDir * 6f * exitV
    val bgBlurDp = (2.3f * poseFocusStrength).dp

    // Subtle double bokeh flashes during Front Pose
    val bokehPulse1 = if (p in 0.38f..0.46f) sin(((p - 0.38f) / 0.08f) * PI).toFloat() else 0f
    val bokehPulse2 = if (p in 0.56f..0.64f) sin(((p - 0.56f) / 0.08f) * PI).toFloat() else 0f
    val bokehAlpha = maxOf(bokehPulse1, bokehPulse2) * 0.78f

    // Subtle sheen band during Front Pose (alpha <= 0.10f)
    val sheenFrac = if (p in 0.40f..0.56f) (p - 0.40f) / 0.16f else -1f

    // Kinetic lower-third typography
    val captionAlpha = when {
        p < 0.32f -> 0f
        p < 0.40f -> ((p - 0.32f) / 0.08f).coerceIn(0f, 1f)
        p < 0.70f -> 1f
        p < 0.78f -> 1f - ((p - 0.70f) / 0.08f).coerceIn(0f, 1f)
        else -> 0f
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
                pokeTiltDeg.animateTo(5.5f, tween(80))
                pokeTiltDeg.animateTo(-4.2f, tween(95))
                pokeTiltDeg.animateTo(2.2f, tween(90))
                pokeTiltDeg.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow))
            }
        }
    }

    Box(modifier = modifier) {
        // 1. Background with Ken Burns, Parallax, and API 31+ Depth of Field blur
        val bgBaseMod = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = bgZoom
                scaleY = bgZoom
                translationX = with(density) { bgParallaxX.dp.toPx() }
            }
        val bgMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && bgBlurDp.value > 0.1f) {
            bgBaseMod.blur(bgBlurDp)
        } else {
            bgBaseMod
        }
        backgroundContent(bgMod)

        // Warm cinematic edge vignette during Pose
        if (poseFocusStrength > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFF1E1712).copy(alpha = 0.24f * poseFocusStrength)
                            )
                        )
                    )
            )
        }

        // 2. Spotlight cone + slow floating air dust motes
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerX = size.width * 0.5f + with(density) { (heroTransX * 0.6f).dp.toPx() }
            val conePath = Path().apply {
                moveTo(centerX - size.width * 0.09f, 0f)
                lineTo(centerX + size.width * 0.09f, 0f)
                lineTo(centerX + size.width * 0.34f, size.height)
                lineTo(centerX - size.width * 0.34f, size.height)
                close()
            }
            drawPath(
                path = conePath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFFF8EC).copy(alpha = 0.17f),
                        Color(0xFFFFF8EC).copy(alpha = 0.05f),
                        Color.Transparent
                    )
                )
            )

            // 9 warm floating dust motes inside spotlight beam
            val beamWidth = size.width * 0.38f
            SpotlightDustMotes.forEach { mote ->
                val yNorm = (mote.yStart - (ambientClock / (2f * PI.toFloat())) * mote.speed + 1f) % 1f
                val xJitter = sin(ambientClock + mote.phase) * mote.drift * size.width
                val mx = (centerX - beamWidth * 0.5f) + mote.xFrac * beamWidth + xJitter
                val my = yNorm * size.height * 0.85f
                val alphaPulse = 0.18f + 0.22f * abs(sin(ambientClock * 0.7f + mote.phase))
                drawCircle(
                    color = Color(0xFFFFF6E4).copy(alpha = alphaPulse),
                    radius = mote.radiusDp.dp.toPx(),
                    center = Offset(mx, my)
                )
            }
        }

        // 3. Crossfading Next Outfit entering in far background during last 0.4s
        if (nextRecord != null && p >= 0.86f && isPlaying) {
            val nextU = ((p - 0.86f) / 0.14f).coerceIn(0f, 1f)
            val nextScale = 0.62f + 0.10f * nextU
            val nextDepthY = -62f + 8f * nextU
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 10.dp, end = 10.dp, top = 14.dp, bottom = 46.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                OutfitRecordVisual(
                    record = nextRecord,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxHeight(0.86f)
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0.5f, 1.0f)
                            scaleX = nextScale
                            scaleY = nextScale
                            translationY = with(density) { nextDepthY.dp.toPx() }
                            alpha = nextU * 0.78f
                        }
                )
            }
        }

        // 4. Primary Hero Outfit with 2-layer ground shadow + perspective + 3D turn + sheen
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 10.dp, end = 10.dp, top = 14.dp, bottom = 46.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            val totalYPx = with(density) { (depthOffsetDp + walkBounceDp + pokeHopDp.value).dp.toPx() }
            val totalXPx = with(density) { heroTransX.dp.toPx() }
            val shadowScale = perspectiveScale * (1f - (abs(walkBounceDp + pokeHopDp.value) / 26f).coerceIn(0f, 0.3f))

            // 2-Layer Grounded Shadow (ambient + crisp contact shadow)
            Canvas(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .width((96f * shadowScale).dp)
                    .height(14.dp)
                    .graphicsLayer {
                        translationX = totalXPx
                        translationY = with(density) { depthOffsetDp.dp.toPx() }
                        alpha = heroAlpha
                    }
            ) {
                // Soft ambient oval
                drawOval(
                    color = Color(0xFF2F231A).copy(alpha = 0.16f * perspectiveScale)
                )
                // Crisp tight contact oval right under shoes
                drawOval(
                    color = Color(0xFF231912).copy(alpha = 0.28f * perspectiveScale),
                    topLeft = Offset(size.width * 0.18f, size.height * 0.26f),
                    size = androidx.compose.ui.geometry.Size(size.width * 0.64f, size.height * 0.48f)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxHeight(0.86f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { triggerPoke() }
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0.5f, 1.0f)
                        cameraDistance = 14f * density.density
                        translationX = totalXPx
                        translationY = totalYPx
                        scaleX = perspectiveScale
                        scaleY = perspectiveScale * idleBreathScaleY
                        rotationZ = followThroughTiltZ + pokeTiltDeg.value
                        rotationY = editorialTurnY
                        alpha = heroAlpha
                    }
            ) {
                OutfitRecordVisual(
                    record = activeRecord,
                    contentDescription = "주간 런웨이 코디",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxHeight().padding(bottom = 3.dp)
                )
            }
        }

        // Subtle sheen wash & corner bokeh flash pulses during Pose
        if (sheenFrac in 0f..1f || bokehAlpha > 0.01f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (sheenFrac in 0f..1f) {
                    val sx = -size.width * 0.2f + sheenFrac * (size.width * 1.4f)
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.09f),
                                Color.Transparent
                            ),
                            start = Offset(sx - 90f, 0f),
                            end = Offset(sx + 90f, size.height)
                        )
                    )
                }
                if (bokehAlpha > 0.01f) {
                    val bokehColor = Color(0xFFFFF6E5)
                    drawCircle(
                        color = bokehColor.copy(alpha = 0.26f * bokehAlpha),
                        radius = 22.dp.toPx(),
                        center = Offset(size.width * 0.14f, size.height * 0.22f)
                    )
                    drawCircle(
                        color = bokehColor.copy(alpha = 0.22f * bokehAlpha),
                        radius = 15.dp.toPx(),
                        center = Offset(size.width * 0.86f, size.height * 0.18f)
                    )
                    drawCircle(
                        color = bokehColor.copy(alpha = 0.18f * bokehAlpha),
                        radius = 11.dp.toPx(),
                        center = Offset(size.width * 0.80f, size.height * 0.28f)
                    )
                }
            }
        }

        // 5. Magazine Lower-Third Kinetic Typography above bottom HUD
        if (captionAlpha > 0.02f) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 14.dp, bottom = 44.dp)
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
                        .background(Color.White.copy(alpha = 0.85f))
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
