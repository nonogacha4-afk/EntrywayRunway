package com.entryway.runway.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.entryway.runway.data.StageViewMode
import com.entryway.runway.data.WeatherType
import com.entryway.runway.ui.components.rememberDrawableId
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
internal fun StageModeThemeIcon(
    mode: StageViewMode,
    themeId: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = when (themeId) {
            "doodle" -> 2.1.dp.toPx()
            "sketch", "hanok" -> 1.25.dp.toPx()
            else -> 1.65.dp.toPx()
        }
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)

        if (themeId == "pixel") {
            val u = w / 12f
            when (mode) {
                StageViewMode.SINGLE -> {
                    // Crisp 8-bit character figure
                    drawRect(tint, topLeft = Offset(u * 4.5f, u * 1.2f), size = Size(u * 3f, u * 3f))
                    drawRect(tint, topLeft = Offset(u * 3.5f, u * 4.8f), size = Size(u * 5f, u * 3.6f))
                    drawRect(tint, topLeft = Offset(u * 4f, u * 8.4f), size = Size(u * 1.6f, u * 2.6f))
                    drawRect(tint, topLeft = Offset(u * 6.4f, u * 8.4f), size = Size(u * 1.6f, u * 2.6f))
                }
                StageViewMode.GROUP -> {
                    // Trio pixel figures
                    drawRect(tint, topLeft = Offset(u * 1.2f, u * 3.5f), size = Size(u * 2.2f, u * 2.2f))
                    drawRect(tint, topLeft = Offset(u * 0.8f, u * 6.2f), size = Size(u * 3.0f, u * 4.6f))
                    drawRect(tint, topLeft = Offset(u * 4.8f, u * 1.6f), size = Size(u * 2.4f, u * 2.4f))
                    drawRect(tint, topLeft = Offset(u * 4.3f, u * 4.5f), size = Size(u * 3.4f, u * 6.3f))
                    drawRect(tint, topLeft = Offset(u * 8.6f, u * 3.5f), size = Size(u * 2.2f, u * 2.2f))
                    drawRect(tint, topLeft = Offset(u * 8.2f, u * 6.2f), size = Size(u * 3.0f, u * 4.6f))
                }
                StageViewMode.GROWTH -> {
                    // Stepped pixel growth bars + stair dot
                    drawRect(tint, topLeft = Offset(u * 1.2f, u * 7.8f), size = Size(u * 2.4f, u * 3.2f))
                    drawRect(tint, topLeft = Offset(u * 4.8f, u * 5.2f), size = Size(u * 2.4f, u * 5.8f))
                    drawRect(tint, topLeft = Offset(u * 8.4f, u * 2.4f), size = Size(u * 2.4f, u * 8.6f))
                    drawRect(tint, topLeft = Offset(u * 1.5f, u * 4.6f), size = Size(u * 1.6f, u * 1.6f))
                    drawRect(tint, topLeft = Offset(u * 5.0f, u * 2.6f), size = Size(u * 1.6f, u * 1.6f))
                    drawRect(tint, topLeft = Offset(u * 8.8f, u * 0.8f), size = Size(u * 1.6f, u * 1.4f))
                }
            }
            return@Canvas
        }

        val tiltJitter = if (themeId == "doodle") 0.04f else 0f
        when (mode) {
            StageViewMode.SINGLE -> {
                // Single hero portrait silhouette
                drawCircle(
                    color = tint,
                    radius = w * 0.16f,
                    center = Offset(w * (0.50f - tiltJitter * 0.5f), h * 0.27f),
                    style = if (themeId == "sketch" || themeId == "doodle") stroke else androidx.compose.ui.graphics.drawscope.Fill
                )
                val body = Path().apply {
                    moveTo(w * 0.25f, h * 0.88f)
                    quadraticTo(w * 0.27f, h * 0.52f, w * 0.50f, h * (0.52f - tiltJitter))
                    quadraticTo(w * 0.73f, h * 0.52f, w * 0.75f, h * 0.88f)
                }
                drawPath(body, color = tint, style = stroke)
                if (themeId == "sketch" || themeId == "hanok") {
                    drawLine(tint.copy(alpha = 0.7f), Offset(w * 0.16f, h * 0.89f), Offset(w * 0.84f, h * 0.89f), strokeWidth = strokeWidth * 0.8f, cap = StrokeCap.Round)
                }
            }
            StageViewMode.GROUP -> {
                // 3-person group lineup
                drawCircle(tint, radius = w * 0.105f, center = Offset(w * 0.22f, h * 0.36f))
                drawCircle(tint, radius = w * 0.125f, center = Offset(w * 0.50f, h * 0.25f))
                drawCircle(tint, radius = w * 0.105f, center = Offset(w * 0.78f, h * 0.36f))

                val leftArc = Path().apply {
                    moveTo(w * 0.08f, h * 0.86f)
                    quadraticTo(w * 0.11f, h * 0.56f, w * 0.25f, h * 0.58f)
                }
                val centerArc = Path().apply {
                    moveTo(w * 0.31f, h * 0.86f)
                    quadraticTo(w * 0.35f, h * 0.48f, w * 0.50f, h * 0.48f)
                    quadraticTo(w * 0.65f, h * 0.48f, w * 0.69f, h * 0.86f)
                }
                val rightArc = Path().apply {
                    moveTo(w * 0.75f, h * 0.58f)
                    quadraticTo(w * 0.89f, h * 0.56f, w * 0.92f, h * 0.86f)
                }
                drawPath(leftArc, color = tint, style = stroke)
                drawPath(centerArc, color = tint, style = stroke)
                drawPath(rightArc, color = tint, style = stroke)
            }
            StageViewMode.GROWTH -> {
                // Ascending 3-step height pillars + rising curve
                drawRoundRect(
                    color = tint.copy(alpha = 0.58f),
                    topLeft = Offset(w * 0.12f, h * 0.62f),
                    size = Size(w * 0.18f, h * 0.26f),
                    cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                    style = stroke
                )
                drawRoundRect(
                    color = tint.copy(alpha = 0.82f),
                    topLeft = Offset(w * 0.41f, h * 0.42f),
                    size = Size(w * 0.18f, h * 0.46f),
                    cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                    style = stroke
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.70f, h * 0.22f),
                    size = Size(w * 0.18f, h * 0.66f),
                    cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                    style = stroke
                )
                val riseCurve = Path().apply {
                    moveTo(w * 0.16f, h * 0.45f)
                    quadraticTo(w * 0.48f, h * 0.26f, w * 0.84f, h * 0.10f)
                }
                drawPath(riseCurve, color = tint, style = stroke)
                drawCircle(tint, radius = w * 0.06f, center = Offset(w * 0.84f, h * 0.10f))
            }
        }
    }
}

@Composable
internal fun StageWeatherThemeIcon(
    weatherKey: String,
    themeId: String,
    accentColor: Color,
    inkColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = when (themeId) {
            "doodle" -> 2.1.dp.toPx()
            "sketch", "hanok" -> 1.3.dp.toPx()
            else -> 1.7.dp.toPx()
        }
        val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val sunFill = when (themeId) {
            "citypop" -> Color(0xFFFF9B6A)
            "riso" -> Color(0xFFD96A42)
            "sketch", "hanok" -> Color(0xFFE8B954)
            else -> Color(0xFFFFC947)
        }
        val lineTint = if (themeId == "sketch" || themeId == "hanok") inkColor else Color(0xFFFFFDF6)
        val rainColor = if (themeId == "riso") accentColor else Color(0xFF69A8D8)

        // Subtle soft backdrop glow so weather icon always reads clearly over any sky
        drawCircle(
            color = Color.Black.copy(alpha = 0.16f),
            radius = w * 0.48f,
            center = Offset(w * 0.5f, h * 0.5f)
        )

        if (themeId == "pixel") {
            val u = w / 12f
            when (weatherKey) {
                "sun" -> {
                    drawRect(sunFill, Offset(u * 4f, u * 4f), Size(u * 4f, u * 4f))
                    drawRect(sunFill, Offset(u * 5f, u * 1.5f), Size(u * 2f, u * 1.6f))
                    drawRect(sunFill, Offset(u * 5f, u * 8.9f), Size(u * 2f, u * 1.6f))
                    drawRect(sunFill, Offset(u * 1.5f, u * 5f), Size(u * 1.6f, u * 2f))
                    drawRect(sunFill, Offset(u * 8.9f, u * 5f), Size(u * 1.6f, u * 2f))
                    drawRect(sunFill, Offset(u * 2.2f, u * 2.2f), Size(u * 1.4f, u * 1.4f))
                    drawRect(sunFill, Offset(u * 8.4f, u * 2.2f), Size(u * 1.4f, u * 1.4f))
                    drawRect(sunFill, Offset(u * 2.2f, u * 8.4f), Size(u * 1.4f, u * 1.4f))
                    drawRect(sunFill, Offset(u * 8.4f, u * 8.4f), Size(u * 1.4f, u * 1.4f))
                }
                "cloud" -> {
                    drawRect(Color(0xFFFDFBF5), Offset(u * 2f, u * 5f), Size(u * 8f, u * 3.5f))
                    drawRect(Color(0xFFFDFBF5), Offset(u * 3.5f, u * 3f), Size(u * 4.5f, u * 2.5f))
                    drawRect(Color(0xFFD5DCE2), Offset(u * 2f, u * 8f), Size(u * 8f, u * 1f))
                }
                "rain" -> {
                    drawRect(Color(0xFFE7EEF4), Offset(u * 2f, u * 3f), Size(u * 8f, u * 3f))
                    drawRect(Color(0xFFE7EEF4), Offset(u * 3.5f, u * 1.6f), Size(u * 4.5f, u * 1.8f))
                    drawRect(rainColor, Offset(u * 3f, u * 7.2f), Size(u * 1.2f, u * 2.4f))
                    drawRect(rainColor, Offset(u * 5.6f, u * 7.8f), Size(u * 1.2f, u * 2.4f))
                    drawRect(rainColor, Offset(u * 8.2f, u * 7.0f), Size(u * 1.2f, u * 2.4f))
                }
                else -> { // snow
                    drawRect(Color.White, Offset(u * 5.2f, u * 1.5f), Size(u * 1.6f, u * 9f))
                    drawRect(Color.White, Offset(u * 1.5f, u * 5.2f), Size(u * 9f, u * 1.6f))
                    drawRect(Color.White, Offset(u * 3f, u * 3f), Size(u * 1.5f, u * 1.5f))
                    drawRect(Color.White, Offset(u * 7.5f, u * 3f), Size(u * 1.5f, u * 1.5f))
                    drawRect(Color.White, Offset(u * 3f, u * 7.5f), Size(u * 1.5f, u * 1.5f))
                    drawRect(Color.White, Offset(u * 7.5f, u * 7.5f), Size(u * 1.5f, u * 1.5f))
                }
            }
            return@Canvas
        }

        val cx = w * 0.5f
        val cy = h * 0.5f
        when (weatherKey) {
            "sun" -> {
                if (themeId == "sketch" || themeId == "doodle") {
                    drawCircle(sunFill.copy(alpha = 0.25f), radius = w * 0.22f, center = Offset(cx, cy))
                    drawCircle(sunFill, radius = w * 0.22f, center = Offset(cx, cy), style = stroke)
                } else {
                    drawCircle(sunFill.copy(alpha = 0.28f), radius = w * 0.32f, center = Offset(cx, cy))
                    drawCircle(sunFill, radius = w * 0.21f, center = Offset(cx, cy))
                }
                for (k in 0 until 8) {
                    val ang = Math.toRadians(k * 45.0)
                    val r1 = w * 0.29f
                    val r2 = if (themeId == "doodle" && k % 2 == 1) w * 0.44f else w * 0.40f
                    drawLine(
                        color = sunFill,
                        start = Offset(cx + cos(ang).toFloat() * r1, cy + sin(ang).toFloat() * r1),
                        end = Offset(cx + cos(ang).toFloat() * r2, cy + sin(ang).toFloat() * r2),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }
            }
            "cloud" -> {
                val fill = if (themeId == "sketch" || themeId == "hanok") Color.Transparent else Color(0xFFFDFBF4).copy(alpha = 0.92f)
                val cloudStroke = if (themeId == "sketch" || themeId == "hanok") inkColor else Color(0xFFFFFFFF)
                drawCircle(fill, radius = w * 0.17f, center = Offset(w * 0.40f, h * 0.44f))
                drawCircle(fill, radius = w * 0.14f, center = Offset(w * 0.63f, h * 0.49f))
                drawRoundRect(
                    color = fill,
                    topLeft = Offset(w * 0.19f, h * 0.47f),
                    size = Size(w * 0.62f, h * 0.26f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
                )
                drawArc(cloudStroke, 180f, 180f, false, topLeft = Offset(w * 0.24f, h * 0.28f), size = Size(w * 0.34f, h * 0.34f), style = stroke)
                drawArc(cloudStroke, 200f, 160f, false, topLeft = Offset(w * 0.50f, h * 0.36f), size = Size(w * 0.26f, h * 0.26f), style = stroke)
                drawLine(cloudStroke, Offset(w * 0.24f, h * 0.72f), Offset(w * 0.76f, h * 0.72f), strokeWidth = strokeW, cap = StrokeCap.Round)
            }
            "rain" -> {
                val cloudStroke = if (themeId == "sketch" || themeId == "hanok") inkColor else lineTint
                drawArc(cloudStroke, 180f, 180f, false, topLeft = Offset(w * 0.24f, h * 0.20f), size = Size(w * 0.34f, h * 0.32f), style = stroke)
                drawArc(cloudStroke, 200f, 160f, false, topLeft = Offset(w * 0.50f, h * 0.27f), size = Size(w * 0.26f, h * 0.25f), style = stroke)
                drawLine(cloudStroke, Offset(w * 0.22f, h * 0.56f), Offset(w * 0.78f, h * 0.56f), strokeWidth = strokeW, cap = StrokeCap.Round)
                listOf(0.32f, 0.52f, 0.70f).forEachIndexed { idx, rx ->
                    val topY = h * (0.64f + (idx % 2) * 0.05f)
                    drawLine(
                        color = rainColor,
                        start = Offset(w * rx, topY),
                        end = Offset(w * rx - w * 0.06f, topY + h * 0.18f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }
            }
            else -> { // snow
                val snowStroke = if (themeId == "sketch" || themeId == "hanok") inkColor else Color.White
                for (k in 0 until 3) {
                    val ang = Math.toRadians(k * 60.0)
                    val dx = cos(ang).toFloat() * w * 0.34f
                    val dy = sin(ang).toFloat() * h * 0.34f
                    drawLine(snowStroke, Offset(cx - dx, cy - dy), Offset(cx + dx, cy + dy), strokeWidth = strokeW, cap = StrokeCap.Round)
                }
                drawCircle(snowStroke, radius = w * 0.07f, center = Offset(cx, cy))
            }
        }
    }
}

private data class ParticleSpec(
    var x: Float,
    var y: Float,
    val r: Float,
    val vy: Float,
    val vx: Float,
    var phase: Float
)

@Composable
internal fun IllustratedWeatherOverlay(
    weatherKey: String,
    tiltX: Float,
    tiltY: Float,
    modifier: Modifier = Modifier
) {
    val fxKind = when (weatherKey) {
        "rain" -> "rain"
        "snow" -> "snow"
        "cloud" -> "cloud"
        else -> "sun"
    }
    val resName = when (fxKind) {
        "rain" -> "weather_fx_rain"
        "snow" -> "weather_fx_snow"
        "cloud" -> "weather_fx_wind"
        else -> "weather_fx_sun"
    }
    val fxResId = rememberDrawableId(resName)
    if (fxResId == 0) return

    val density = LocalDensity.current
    val camDistPx = 12f * density.density
    val inf = rememberInfiniteTransition(label = "weather_fx_$fxKind")

    when (fxKind) {
        "sun" -> {
            val pulseAlpha by inf.animateFloat(
                initialValue = 0.62f,
                targetValue = 0.88f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "sun_alpha"
            )
            val swayDeg by inf.animateFloat(
                initialValue = -2.2f,
                targetValue = 2.2f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 4800, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "sun_rot"
            )
            Image(
                painter = painterResource(id = fxResId),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = modifier.graphicsLayer {
                    cameraDistance = camDistPx
                    rotationY = tiltX * 5.2f
                    rotationX = -tiltY * 3.2f
                    rotationZ = swayDeg + tiltX * 4.0f
                    scaleX = 1.18f
                    scaleY = 1.18f
                    translationX = tiltX * 46.dp.toPx()
                    translationY = tiltY * 18.dp.toPx()
                    alpha = pulseAlpha
                }
            )
        }
        "cloud" -> {
            val windShift by inf.animateFloat(
                initialValue = -26f,
                targetValue = 26f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 4400, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "wind_shift"
            )
            val windBob by inf.animateFloat(
                initialValue = -4f,
                targetValue = 4f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 2900, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "wind_bob"
            )
            Image(
                painter = painterResource(id = fxResId),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = modifier.graphicsLayer {
                    cameraDistance = camDistPx
                    rotationY = tiltX * 5.2f
                    rotationX = -tiltY * 3.2f
                    scaleX = 1.22f
                    scaleY = 1.18f
                    translationX = tiltX * 46.dp.toPx() + windShift.dp.toPx()
                    translationY = tiltY * 18.dp.toPx() + windBob.dp.toPx()
                    alpha = 0.88f
                }
            )
        }
        else -> {
            val isRain = fxKind == "rain"
            val phase by inf.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = if (isRain) 1350 else 3600, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "${fxKind}_loop"
            )
            Box(modifier = modifier) {
                listOf(0f, 0.5f).forEach { offset ->
                    val t = (phase + offset) % 1f
                    val fade = sin(t * Math.PI).toFloat().coerceIn(0f, 1f) * (if (isRain) 0.90f else 0.92f)
                    val fallDxDp = if (isRain) (0.5f - t) * 14f else sin(t * 6.283f) * 9f
                    val fallDyDp = (t - 0.5f) * (if (isRain) 36f else 28f)
                    Image(
                        painter = painterResource(id = fxResId),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                cameraDistance = camDistPx
                                rotationY = tiltX * 5.2f
                                rotationX = -tiltY * 3.2f
                                scaleX = 1.20f
                                scaleY = 1.20f
                                translationX = tiltX * 46.dp.toPx() + fallDxDp.dp.toPx()
                                translationY = tiltY * 18.dp.toPx() + fallDyDp.dp.toPx()
                                alpha = fade
                            }
                    )
                }
            }
        }
    }
}

@Composable
internal fun WeatherParticleCanvas(
    weatherKey: String,
    weather: WeatherType,
    sunbeamColor: Color,
    modifier: Modifier = Modifier
) {
    val activeEffect = when (weatherKey) {
        "rain" -> "rain"
        "snow" -> "snow"
        "cloud" -> "cloud"
        else -> if (weather == WeatherType.BLOSSOM) "blossom" else "sun"
    }

    val particles = remember(activeEffect) {
        val count = if (activeEffect == "cloud") 4 else 28
        List(count) { idx ->
            ParticleSpec(
                x = if (activeEffect == "cloud") (idx * 0.32f) else Random.nextFloat(),
                y = if (activeEffect == "cloud") (0.12f + (idx % 3) * 0.09f) else Random.nextFloat(),
                r = if (activeEffect == "cloud") (22f + idx * 5f) else (2f + Random.nextFloat() * 3.5f),
                vy = 0.04f + Random.nextFloat() * 0.06f,
                vx = 0.015f + Random.nextFloat() * 0.018f,
                phase = Random.nextFloat() * 6.28f
            )
        }
    }
    var frameTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(activeEffect) {
        while (true) {
            delay(33L)
            val dt = 0.033f
            particles.forEach { p ->
                when (activeEffect) {
                    "snow" -> {
                        p.y += p.vy * dt
                        p.phase += dt * 1.6f
                        if (p.y > 1.04f) { p.y = -0.04f; p.x = Random.nextFloat() }
                    }
                    "rain" -> {
                        p.y += (p.vy * 4.5f) * dt
                        p.x += -0.05f * dt
                        if (p.y > 1.06f) { p.y = -0.06f; p.x = Random.nextFloat() }
                    }
                    "cloud" -> {
                        p.x += p.vx * dt
                        p.phase += dt * 0.7f
                        if (p.x > 1.22f) { p.x = -0.22f }
                    }
                    "blossom" -> {
                        p.y += (p.vy * 1.25f) * dt
                        p.x += 0.025f * dt
                        p.phase += dt * 1.5f
                        if (p.y > 1.06f || p.x > 1.06f) { p.y = -0.04f; p.x = Random.nextFloat() * 0.9f }
                    }
                    else -> { // sun dust motes
                        p.y -= (p.vy * 0.25f) * dt
                        p.x += 0.008f * dt
                        p.phase += dt * 1.3f
                        if (p.y < -0.04f) { p.y = 1.02f; p.x = Random.nextFloat() }
                        if (p.x > 1.04f) { p.x = -0.02f }
                    }
                }
            }
            frameTick++
        }
    }

    Canvas(modifier = modifier) {
        val unusedTick = frameTick
        val w = size.width
        val h = size.height
        if (activeEffect == "sun") {
            drawLine(
                color = sunbeamColor.copy(alpha = 0.14f),
                start = Offset(w * 0.08f, 0f),
                end = Offset(w * 0.48f, h * 0.95f),
                strokeWidth = w * 0.18f
            )
        }
        particles.forEach { p ->
            val px = if (activeEffect == "cloud") p.x * w else (p.x * w + sin(p.phase) * 6f).coerceIn(0f, w)
            val py = p.y * h
            when (activeEffect) {
                "snow" -> {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.76f),
                        radius = p.r,
                        center = Offset(px, py)
                    )
                }
                "rain" -> {
                    drawLine(
                        color = Color(0xFFA8C4DE).copy(alpha = 0.65f),
                        start = Offset(px, py),
                        end = Offset(px - 5f, py + 18f),
                        strokeWidth = 2f,
                        cap = StrokeCap.Round
                    )
                    if (p.y > 0.84f) {
                        drawOval(
                            color = Color.White.copy(alpha = 0.24f),
                            topLeft = Offset(px - 7f, py + 15f),
                            size = Size(12f, 4f),
                            style = Stroke(width = 1.2f)
                        )
                    }
                }
                "cloud" -> {
                    val driftY = py + sin(p.phase) * 4f
                    val puffR = p.r
                    drawCircle(Color.White.copy(alpha = 0.22f), radius = puffR, center = Offset(px, driftY))
                    drawCircle(Color.White.copy(alpha = 0.20f), radius = puffR * 0.78f, center = Offset(px - puffR * 0.7f, driftY + puffR * 0.15f))
                    drawCircle(Color.White.copy(alpha = 0.18f), radius = puffR * 0.72f, center = Offset(px + puffR * 0.75f, driftY + puffR * 0.2f))
                }
                "blossom" -> {
                    drawCircle(
                        color = Color(0xFFF4C6C2).copy(alpha = 0.78f),
                        radius = p.r * 1.15f,
                        center = Offset(px, py)
                    )
                }
                else -> { // sunlit dust motes
                    val pulse = 0.30f + 0.22f * sin(p.phase)
                    drawCircle(
                        color = sunbeamColor.copy(alpha = pulse.coerceIn(0.10f, 0.55f)),
                        radius = p.r * 0.85f,
                        center = Offset(px, py)
                    )
                }
            }
        }
        if (unusedTick < 0) Unit
    }
}
