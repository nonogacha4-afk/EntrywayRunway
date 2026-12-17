package com.entryway.runway.ui.components

import android.graphics.Bitmap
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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.entryway.runway.data.OutfitRecord
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin

/**
 * Zero-distortion paper-doll / acrylic-stand physics container.
 * Uses pure whole-silhouette transforms (pivot at bottom feet) so real photos never stretch/distort limbs.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PaperDollStand(
    record: OutfitRecord,
    contentDescription: String? = null,
    landingKey: Any? = record.cutoutPath ?: record.originalPath ?: record.day,
    catwalkActive: Boolean = false,
    interactivePoke: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    phaseOffset: Float = 0f,
    useEntranceDrop: Boolean = true,
    shadowColor: Color = Color(0xFF3A2D22),
    shadowOffsetXDp: Float = 0f,
    shadowScale: Float = 1f,
    shadowTiltXProvider: (() -> Float)? = null,
    extraTiltDeg: Float = 0f,
    overrideBitmap: Bitmap? = null,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }

    // Landing squash & drop spring
    val landDropDp = remember { Animatable(0f) }
    val landScaleX = remember { Animatable(1f) }
    val landScaleY = remember { Animatable(1f) }

    // Interactive poke roly-poly tilt & hop
    val pokeHopDp = remember { Animatable(0f) }
    val pokeTiltDeg = remember { Animatable(0f) }

    LaunchedEffect(landingKey, useEntranceDrop) {
        if (!useEntranceDrop) {
            landDropDp.snapTo(0f)
            landScaleX.snapTo(1f)
            landScaleY.snapTo(1f)
            return@LaunchedEffect
        }
        landDropDp.snapTo(-16f)
        landScaleX.snapTo(1.06f)
        landScaleY.snapTo(0.92f)
        coroutineScope {
            launch {
                landDropDp.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMedium)
                )
            }
            launch {
                landScaleX.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMediumLow)
                )
            }
            launch {
                landScaleY.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMediumLow)
                )
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "paper_stand_idle")
    val idlePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "stand_idle_phase"
    )
    val catwalkPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 920, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "stand_catwalk_phase"
    )

    val breathingScaleY = 1f + 0.011f * sin(idlePhase + phaseOffset)
    val idleTiltDeg = 1.25f * sin(idlePhase * 0.5f + phaseOffset)
    val walkHopDp = if (catwalkActive) -abs(sin(catwalkPhase + phaseOffset)) * 6.5f else 0f
    val walkTiltDeg = if (catwalkActive) 2.6f * sin(catwalkPhase + phaseOffset) else 0f

    val totalOffsetYPx = with(density) { (landDropDp.value + pokeHopDp.value + walkHopDp).dp.toPx() }
    val heightLiftDp = abs(landDropDp.value) + abs(pokeHopDp.value) + abs(walkHopDp)
    val shadowFactor = (1f - (heightLiftDp / 24f).coerceIn(0f, 0.45f))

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
                pokeTiltDeg.animateTo(-4.2f, tween(100))
                pokeTiltDeg.animateTo(2.4f, tween(95))
                pokeTiltDeg.animateTo(-1.0f, tween(90))
                pokeTiltDeg.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow))
            }
        }
    }

    val boxModifier = if (interactivePoke || onLongClick != null) {
        modifier.combinedClickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = { if (interactivePoke) triggerPoke() },
            onLongClick = onLongClick
        )
    } else {
        modifier
    }

    Box(
        modifier = boxModifier,
        contentAlignment = Alignment.BottomCenter
    ) {
        // Dual-layer contact shadow (Madison et al. 2001 / Kersten et al. 1997):
        // Outer diffuse cast shadow + tight core AO shadow, both shifting subtly with draw-phase tilt
        val clampedShadowScale = shadowScale.coerceIn(0.55f, 1.15f)
        val clampedShadowHeightScale = shadowScale.coerceIn(0.65f, 1.1f)
        Canvas(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .graphicsLayer {
                    val tx = shadowTiltXProvider?.invoke() ?: 0f
                    translationX = (shadowOffsetXDp - tx * 3.5f).dp.toPx()
                }
                .width((80f * shadowFactor * clampedShadowScale).dp)
                .height((13f * clampedShadowHeightScale).dp)
        ) {
            val radius = size.width * 0.5f
            scale(
                scaleX = 1f,
                scaleY = size.height / size.width.coerceAtLeast(1f),
                pivot = center
            ) {
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to shadowColor.copy(alpha = 0.26f * shadowFactor),
                        0.55f to shadowColor.copy(alpha = 0.08f * shadowFactor),
                        1.0f to Color.Transparent,
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
            }
        }
        Canvas(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 2.dp)
                .graphicsLayer {
                    val tx = shadowTiltXProvider?.invoke() ?: 0f
                    translationX = (shadowOffsetXDp * 0.45f - tx * 1.4f).dp.toPx()
                }
                .width((44f * shadowFactor * clampedShadowScale).dp)
                .height((6.5f * clampedShadowHeightScale).dp)
        ) {
            val radius = size.width * 0.5f
            scale(
                scaleX = 1f,
                scaleY = size.height / size.width.coerceAtLeast(1f),
                pivot = center
            ) {
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to shadowColor.copy(alpha = 0.44f * shadowFactor),
                        0.65f to shadowColor.copy(alpha = 0.18f * shadowFactor),
                        1.0f to Color.Transparent,
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
            }
        }

        val dollModifier = Modifier
            .fillMaxHeight()
            .padding(bottom = 3.dp)
            .graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 1.0f)
                translationY = totalOffsetYPx
                scaleX = landScaleX.value
                scaleY = landScaleY.value * breathingScaleY
                rotationZ = idleTiltDeg + walkTiltDeg + pokeTiltDeg.value + extraTiltDeg
            }

        if (overrideBitmap != null && !overrideBitmap.isRecycled) {
            Image(
                bitmap = overrideBitmap.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = dollModifier
            )
        } else {
            OutfitRecordVisual(
                record = record,
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = dollModifier
            )
        }
    }
}
