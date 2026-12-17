package com.entryway.runway.ui.screens

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.entryway.runway.data.CalendarThemeSpec
import com.entryway.runway.data.MotionCadence
import com.entryway.runway.data.OutfitRecord
import com.entryway.runway.data.StageViewMode
import com.entryway.runway.data.WeatherType
import com.entryway.runway.ui.components.PaperDollStand
import com.entryway.runway.ui.components.rememberDrawableId
import com.entryway.runway.ui.theme.AppColors
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import com.entryway.runway.domain.DioramaMath

internal data class ArtwallStageParams(
    val seasonBgName: String,
    val theme: CalendarThemeSpec,
    val uiColors: CalendarUiColors,
    val weather: WeatherType,
    val weatherKey: String,
    val stageMode: StageViewMode,
    val selectedDay: Int,
    val leadingEmpty: Int,
    val records: Map<Int, OutfitRecord>,
    val growthLineup: List<Pair<String, OutfitRecord>>,
    val isStageCutoutStylized: Boolean,
    val isStylizingStageCutout: Boolean,
    val styledStageBitmap: Bitmap?,
    val isParadePlaying: Boolean,
    val isExpanded: Boolean = false,
    val expandProgress: Float = 0f
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SeasonalArtwallStage(
    params: ArtwallStageParams,
    tiltState: State<Offset>,
    isCapturingStage: Boolean = false,
    onStopParade: () -> Unit,
    onCycleWeather: () -> Unit,
    onSelectStageMode: (StageViewMode) -> Unit,
    onStageLongPress: (Int) -> Unit,
    onToggleStageCutoutStyle: (Int) -> Unit,
    captureLayer: GraphicsLayer? = null,
    onToggleExpand: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val seasonBgName = params.seasonBgName
    val theme = params.theme
    val uiColors = params.uiColors
    val weather = params.weather
    val weatherKey = params.weatherKey
    val stageMode = params.stageMode
    val selectedDay = params.selectedDay
    val leadingEmpty = params.leadingEmpty
    val records = params.records
    val growthLineup = params.growthLineup
    val isStageCutoutStylized = params.isStageCutoutStylized
    val isStylizingStageCutout = params.isStylizingStageCutout
    val styledStageBitmap = params.styledStageBitmap
    val isParadePlaying = params.isParadePlaying
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val activeBgName = theme.drawableName ?: seasonBgName
    val bgRes = rememberDrawableId(activeBgName)
    val sortedKeys = remember(records) { records.keys.sorted() }

    var paradeDay by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(isParadePlaying, sortedKeys) {
        if (isParadePlaying && sortedKeys.isNotEmpty()) {
            var idx = sortedKeys.indexOf(selectedDay).takeIf { it >= 0 } ?: 0
            while (true) {
                paradeDay = sortedKeys[idx % sortedKeys.size]
                delay(1650L)
                idx = (idx + 1) % sortedKeys.size
            }
        } else {
            paradeDay = null
        }
    }

    val activeDay = if (isParadePlaying && paradeDay != null) paradeDay!! else selectedDay
    val heroRecord = records[activeDay]

    // Composition-metadata-driven choreography for single hero or monthly parade record
    var replayNonce by remember { mutableIntStateOf(0) }
    val meta = theme.composition
    val motionAnim = remember(theme.id) { Animatable(0f) }
    val shouldChoreograph = (isParadePlaying || stageMode == StageViewMode.SINGLE) && heroRecord != null

    LaunchedEffect(
        shouldChoreograph,
        activeDay,
        heroRecord?.cutoutPath,
        heroRecord?.originalPath,
        theme.id,
        replayNonce
    ) {
        if (shouldChoreograph) {
            motionAnim.snapTo(0f)
            motionAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = meta.durationMs, easing = FastOutSlowInEasing)
            )
        } else {
            motionAnim.snapTo(1f)
        }
    }

    val rawT = motionAnim.value.coerceIn(0f, 1f)
    val isStopMotion = meta.cadence == MotionCadence.STOP_MOTION_8FPS
    val stepIdx = (rawT * 10f).toInt()
    val t = if (!isStopMotion || rawT >= 0.985f) rawT else stepIdx / 10f
    val stopMotionTilt = if (!isStopMotion || rawT >= 0.985f) 0f else if (stepIdx % 2 == 0) 2.0f else -2.0f

    val curXFrac = DioramaMath.lerpFloat(meta.startXFrac, meta.endXFrac, t)
    val curYFrac = DioramaMath.lerpFloat(meta.startYFrac, meta.endYFrac, t)
    val curScale = DioramaMath.lerpFloat(meta.startScale, meta.endScale, t)

    val parallaxBaseShiftXPx = with(density) { (-(curXFrac - 0.5f) * 2.1f * meta.parallaxShiftDp).dp.toPx() }
    val parallaxBaseShiftYPx = with(density) { ((0.90f - curYFrac) * 1.4f * meta.parallaxShiftDp).dp.toPx() }
    val bgZoom = 1.07f + (meta.parallaxZoom - 1f) * t
    val rackBlurDp = DioramaMath.lerpFloat(meta.rackFocusStartBlurDp, meta.rackFocusEndBlurDp, t)

    val mp = theme.multiplane
    val mpL0Id = if (mp != null) rememberDrawableId(mp.farSkyDrawable) else 0
    val mpL1Id = if (mp != null) rememberDrawableId(mp.distantHillsDrawable) else 0
    val mpL15Id = if (mp?.midDistantDrawable != null) rememberDrawableId(mp.midDistantDrawable) else 0
    val mpL2Id = if (mp != null) rememberDrawableId(mp.midPathDrawable) else 0
    val mpL4Id = if (mp != null) rememberDrawableId(mp.nearForegroundDrawable) else 0
    val mpSkySunId = if (mp != null) rememberDrawableId("doodle_sky_sun") else 0
    val mpSkyCloudId = if (mp != null) rememberDrawableId("doodle_sky_cloud") else 0
    val mpSkyRainId = if (mp != null) rememberDrawableId("doodle_sky_rain") else 0
    val mpSkySnowId = if (mp != null) rememberDrawableId("doodle_sky_snow") else 0

    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(0.dp))
            .background(uiColors.bgTop)
            .combinedClickable(
                onClick = {
                    if (isParadePlaying) {
                        onStopParade()
                    } else {
                        onToggleExpand()
                    }
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onStageLongPress(activeDay)
                }
            )
    ) {
        val targetWinAspect = DioramaMath.lerpFloat(1.0f, 3f / 5f, params.expandProgress)
        val availW = maxWidth
        val availH = maxHeight
        val isWideViewport = availW > availH * 1.35f
        val winW = if (isWideViewport) (availH * targetWinAspect).coerceAtMost(availW) else availW
        val winH = availH
        val isFramedWindow = winW < availW - 2.dp
        val windowMod = Modifier
            .align(Alignment.Center)
            .size(width = winW, height = winH)
            .clip(RoundedCornerShape(0.dp))

        val panoAspect = mp?.panoramaAspect ?: 1.0f
        var panOffsetX by remember(params.isExpanded, theme.id) { mutableStateOf(0f) }
        val animPanXState = animateFloatAsState(
            targetValue = panOffsetX,
            animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
            label = "panorama_pan_x"
        )

        BoxWithConstraints(
            modifier = windowMod
                .pointerInput(params.isExpanded, panoAspect) {
                    if (params.isExpanded) {
                        detectHorizontalDragGestures { _, dragAmount ->
                            panOffsetX = (panOffsetX - dragAmount / (170f * panoAspect)).coerceIn(-1f, 1f)
                        }
                    }
                }
        ) {
            val stageMaxWidth = maxWidth
            val winW = with(density) { maxWidth.toPx() }
            val winH = with(density) { maxHeight.toPx() }
            val panoSizeDp = DioramaMath.computePanoramaSize(
                availW = maxWidth.value,
                availH = maxHeight.value,
                aspect = panoAspect
            )
            val panoW = panoSizeDp.width.dp
            val panoH = panoSizeDp.height.dp
            val panoWPx = with(density) { panoW.toPx() }
            val panoHPx = with(density) { panoH.toPx() }
            val centerShiftY = 0f
            val baseScale = DioramaMath.lerpFloat(1.00f, 1.04f, params.expandProgress)
            val maxLayerShiftPx = DioramaMath.computeMaxLayerShiftPx(panoWPx, baseScale, winW)
            val computePanBasePx: () -> Float = {
                val viewX = (tiltState.value.x + animPanXState.value).coerceIn(-1f, 1f)
                DioramaMath.computePanBasePx(viewX = viewX, maxLayerShiftPx = maxLayerShiftPx, maxParallaxFactor = 1.14f)
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (captureLayer != null && isCapturingStage) {
                            Modifier.drawWithContent {
                                captureLayer.record {
                                    this@drawWithContent.drawContent()
                                }
                                drawLayer(captureLayer)
                            }
                        } else {
                            Modifier
                        }
                    )
            ) {

            // Draw-phase deferred micro-motion (zero recomposition per frame)
            val microInf = rememberInfiniteTransition(label = "diorama_micro_motion")
            val isBreezy = weatherKey == "cloud" || weatherKey == "rain"
            val swayPeriod = if (isBreezy) 2600 else 4200
            val fgSwayDxState = microInf.animateFloat(
                initialValue = -2.2f,
                targetValue = 2.2f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = swayPeriod, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "fg_sway_dx"
            )
            val skyDriftState = microInf.animateFloat(
                initialValue = -2.5f,
                targetValue = 2.5f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 6400, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "sky_drift"
            )
            val sunPulseScaleState = microInf.animateFloat(
                initialValue = 0.97f,
                targetValue = 1.04f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "sun_pulse_scale"
            )
            val sunGentleRotState = microInf.animateFloat(
                initialValue = -4f,
                targetValue = 4f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 4800, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "sun_gentle_rot"
            )
            val cloudDriftState = microInf.animateFloat(
                initialValue = -8f,
                targetValue = 8f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 5200, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "cloud_drift_dp"
            )
            val weatherBobState = microInf.animateFloat(
                initialValue = -3.5f,
                targetValue = 3.5f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 3400, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "weather_bob_dp"
            )
            val skyAtmosTint by animateColorAsState(
                targetValue = when (weatherKey) {
                    "cloud" -> Color(0x2890A4AE)
                    "rain" -> Color(0x3D607D8B)
                    "snow" -> Color(0x26B3E5FC)
                    else -> Color.Transparent
                },
                animationSpec = tween(durationMillis = 550),
                label = "sky_atmos_tint"
            )

            val stageCollapseBlurDp by animateFloatAsState(
                targetValue = if (params.isExpanded) 0f else 8.5f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
                label = "stage_collapse_blur_dp"
            )
            val bgCollapseBlurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && stageCollapseBlurDp > 0.1f) {
                Modifier.blur(stageCollapseBlurDp.dp)
            } else {
                Modifier
            }
            val topFadeStop = DioramaMath.lerpFloat(0.09f, 0.02f, params.expandProgress)
            val bottomFadeStart = DioramaMath.lerpFloat(0.87f, 0.97f, params.expandProgress)
            val bgEdgeFeatherMod = if (params.expandProgress < 0.98f) {
                Modifier
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                topFadeStop to Color.Black,
                                bottomFadeStart to Color.Black,
                                1.0f to Color.Transparent
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
            } else {
                Modifier
            }

            if (mp != null) {
                // Unified Multiplane Diorama: outer edge-feather masks blurred backdrop without touching cutout heroes
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(bgEdgeFeatherMod)
                ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(bgCollapseBlurMod)
                ) {
                    if (mpL0Id != 0) {
                        Image(
                            painter = painterResource(id = mpL0Id),
                            contentDescription = "${theme.name} 원경 하늘",
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .requiredSize(width = panoW, height = panoH)
                                .graphicsLayer {
                                    scaleX = baseScale
                                    scaleY = baseScale
                                    translationX = computePanBasePx() * 0.68f + (skyDriftState.value * params.expandProgress).dp.toPx()
                                    translationY = centerShiftY
                                }
                        )
                        if (skyAtmosTint.alpha > 0.005f) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(skyAtmosTint)
                            )
                        }
                    }
                    // L0.5: Dedicated Weather Sky Object (Sun / Cloudy / Rain / Snow) between Sky and Hills
                    val activeSkyObjId = when (weatherKey) {
                        "cloud" -> mpSkyCloudId
                        "rain" -> mpSkyRainId
                        "snow" -> mpSkySnowId
                        else -> mpSkySunId
                    }
                    if (activeSkyObjId != 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .requiredSize(width = panoW, height = panoH)
                                .graphicsLayer {
                                    scaleX = baseScale
                                    scaleY = baseScale
                                    translationX = computePanBasePx() * 0.74f
                                    translationY = centerShiftY
                                }
                        ) {
                            AnimatedContent(
                                targetState = weatherKey,
                                transitionSpec = {
                                    fadeIn(animationSpec = tween(380)) togetherWith fadeOut(animationSpec = tween(320))
                                },
                                modifier = Modifier
                                    .align(BiasAlignment(-0.34f / panoAspect, -0.46f))
                                    .size(panoH * 0.25f),
                                label = "weather_sky_object"
                            ) { targetWeather ->
                                val skyResId = when (targetWeather) {
                                    "cloud" -> mpSkyCloudId
                                    "rain" -> mpSkyRainId
                                    "snow" -> mpSkySnowId
                                    else -> mpSkySunId
                                }
                                if (skyResId != 0) {
                                    Image(
                                        painter = painterResource(id = skyResId),
                                        contentDescription = "날씨 하늘 오브젝트",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                when (targetWeather) {
                                                    "sun" -> {
                                                        val s = sunPulseScaleState.value
                                                        scaleX = s
                                                        scaleY = s
                                                        rotationZ = sunGentleRotState.value
                                                    }
                                                    "cloud" -> {
                                                        translationX = cloudDriftState.value.dp.toPx()
                                                    }
                                                    "rain" -> {
                                                        translationY = (weatherBobState.value * 0.8f).dp.toPx()
                                                    }
                                                    "snow" -> {
                                                        translationY = weatherBobState.value.dp.toPx()
                                                    }
                                                }
                                            }
                                    )
                                }
                            }
                        }
                    }
                    if (mpL1Id != 0) {
                        Image(
                            painter = painterResource(id = mpL1Id),
                            contentDescription = "${theme.name} 원경",
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .requiredSize(width = panoW, height = panoH)
                                .graphicsLayer {
                                    scaleX = baseScale
                                    scaleY = baseScale
                                    translationX = computePanBasePx() * 0.80f
                                    translationY = centerShiftY
                                }
                        )
                    }
                    if (mpL15Id != 0) {
                        Image(
                            painter = painterResource(id = mpL15Id),
                            contentDescription = "${theme.name} 중원경",
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .requiredSize(width = panoW, height = panoH)
                                .graphicsLayer {
                                    scaleX = baseScale
                                    scaleY = baseScale
                                    translationX = computePanBasePx() * 0.90f
                                    translationY = centerShiftY + (weatherBobState.value * 0.35f * params.expandProgress).dp.toPx()
                                }
                        )
                    }
                    if (mpL2Id != 0) {
                        Image(
                            painter = painterResource(id = mpL2Id),
                            contentDescription = "${theme.name} 중경 오솔길",
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .requiredSize(width = panoW, height = panoH)
                                .graphicsLayer {
                                    scaleX = baseScale
                                    scaleY = baseScale
                                    translationX = computePanBasePx() * 1.00f
                                    translationY = centerShiftY
                                }
                        )
                    }
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && stageCollapseBlurDp > 0.1f) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(uiColors.bgTop.copy(alpha = (stageCollapseBlurDp / 8.5f) * 0.22f))
                        )
                    }
                }
                }
            } else if (bgRes != 0) {
                val effectiveBgBlurDp = maxOf(if (shouldChoreograph) rackBlurDp else 0f, stageCollapseBlurDp)
                val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && effectiveBgBlurDp > 0.1f) {
                    Modifier.blur(effectiveBgBlurDp.dp)
                } else {
                    Modifier
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(bgEdgeFeatherMod)
                ) {
                    Image(
                        painter = painterResource(id = bgRes),
                        contentDescription = "${theme.name} 현관 무대",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(blurModifier)
                            .graphicsLayer {
                                scaleX = bgZoom
                                scaleY = bgZoom
                                val tVal = tiltState.value
                                translationX = parallaxBaseShiftXPx - tVal.x * 10.dp.toPx()
                                translationY = parallaxBaseShiftYPx - tVal.y * 6.dp.toPx()
                            }
                    )
                }
            }

        // Layer 2 (Mid): Character Floor Stage (locked to collapsed world height so expanding doesn't zoom cutout)
        val refStageH = (stageMaxWidth * 12.0f / 16f).coerceAtMost(308.dp)
        val refStageHPx = with(density) { refStageH.toPx() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = 10.dp,
                    end = 10.dp,
                    top = 16.dp,
                    bottom = lerp(6.dp, 32.dp, params.expandProgress)
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            when {
                isParadePlaying || stageMode == StageViewMode.SINGLE -> {
                    if (heroRecord != null) {
                        BoxWithConstraints(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            val stageWPx = with(density) { maxWidth.toPx() }
                            PaperDollStand(
                                record = heroRecord,
                                contentDescription = "${activeDay}일 코디",
                                landingKey = "${activeDay}_${heroRecord.cutoutPath ?: heroRecord.originalPath}_${theme.id}",
                                catwalkActive = isParadePlaying,
                                interactivePoke = !isParadePlaying,
                                useEntranceDrop = false,
                                shadowColor = Color(meta.shadowColorArgb),
                                shadowOffsetXDp = meta.lightDirX * 8f * curScale,
                                shadowScale = curScale,
                                extraTiltDeg = stopMotionTilt,
                                overrideBitmap = if (!isParadePlaying && isStageCutoutStylized) styledStageBitmap else null,
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onStageLongPress(activeDay)
                                },
                                modifier = Modifier
                                    .height(refStageH * 0.86f)
                                    .graphicsLayer {
                                        transformOrigin = TransformOrigin(0.5f, 1.0f)
                                        val tVal = tiltState.value
                                        val dollTiltXPx = computePanBasePx() + tVal.x * (winW * 0.015f)
                                        val dollTiltYPx = tVal.y * (winH * 0.010f)
                                        translationX = (curXFrac - 0.50f) * stageWPx + dollTiltXPx
                                        translationY = (curYFrac - 0.96f) * refStageHPx + dollTiltYPx
                                        scaleX = curScale
                                        scaleY = curScale
                                    }
                            )
                        }
                    }
                }
                stageMode == StageViewMode.GROUP -> {
                    val slotIdx = selectedDay + leadingEmpty - 1
                    val weekIdx = slotIdx / 7
                    val weekStart = weekIdx * 7 - leadingEmpty + 1
                    val weekEnd = weekStart + 6
                    val weekDays = sortedKeys.filter { it in weekStart..weekEnd }.take(5)
                    val shown = if (weekDays.size >= 3) weekDays else sortedKeys.takeLast(5)
                    if (shown.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, AppColors.BorderHairline),
                            modifier = Modifier.align(Alignment.Center)
                        ) {
                            Text(
                                text = "아직 모아볼 등원룩 기록이 없어요",
                                fontSize = 11.5.sp,
                                color = AppColors.InkSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            shown.forEachIndexed { idx, d ->
                                records[d]?.let { rec ->
                                    PaperDollStand(
                                        record = rec,
                                        contentDescription = "${d}일 코디",
                                        landingKey = "${d}_${rec.cutoutPath ?: rec.originalPath}",
                                        phaseOffset = idx * 1.15f,
                                        modifier = Modifier.weight(1f, fill = false).height(refStageH * 0.76f)
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (growthLineup.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, AppColors.BorderHairline),
                            modifier = Modifier.align(Alignment.Center)
                        ) {
                            Text(
                                text = "기록이 쌓이면 나란히 비교해 드려요",
                                fontSize = 11.5.sp,
                                color = AppColors.InkSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            growthLineup.forEachIndexed { idx, (label, rec) ->
                                val isLast = idx == growthLineup.lastIndex
                                Column(
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    PaperDollStand(
                                        record = rec,
                                        landingKey = "${label}_${rec.cutoutPath ?: rec.originalPath}",
                                        phaseOffset = idx * 1.15f,
                                        modifier = Modifier.height(refStageH * 0.76f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (isLast) AppColors.Terracotta else Color.White.copy(alpha = 0.92f),
                                        border = if (isLast) null else BorderStroke(1.dp, AppColors.BorderHairline)
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isLast) Color.White else AppColors.InkSecondary,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Layer 4 (Multiplane Near Foreground Arch IN FRONT OF Hero): single clean pass (no shadow ghost / rotation overlap)
        // Lower bottom grass/foliage smoothly in multi-character mode (GROUP / GROWTH) while keeping top branches anchored
        val isMultiCharacterMode = !isParadePlaying &&
            (stageMode == StageViewMode.GROUP || stageMode == StageViewMode.GROWTH)
        val l4GrassDropFraction by animateFloatAsState(
            targetValue = if (isMultiCharacterMode) 1f else 0f,
            animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
            label = "l4_grass_drop_fraction"
        )
        val l4GrassDropPx = DioramaMath.computeL4DropPx(panoHPx, l4GrassDropFraction)
        if (mp != null && mpL4Id != 0) {
            val fgCollapseBlurDp = stageCollapseBlurDp * 0.75f
            val fgBlurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && fgCollapseBlurDp > 0.1f) {
                Modifier.blur(fgCollapseBlurDp.dp)
            } else {
                Modifier
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(bgEdgeFeatherMod)
                    .then(fgBlurMod)
            ) {
                Image(
                    painter = painterResource(id = mpL4Id),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .requiredSize(width = panoW, height = panoH)
                        .graphicsLayer {
                            scaleX = baseScale
                            scaleY = baseScale
                            translationX = computePanBasePx() * 1.14f + (fgSwayDxState.value * params.expandProgress).dp.toPx()
                            translationY = centerShiftY
                        }
                        .drawWithContent {
                            if (l4GrassDropPx <= 0.5f) {
                                drawContent()
                            } else {
                                val splitY = size.height * 0.45f
                                clipRect(bottom = splitY) {
                                    this@drawWithContent.drawContent()
                                }
                                clipRect(top = splitY) {
                                    translate(top = l4GrassDropPx) {
                                        this@drawWithContent.drawContent()
                                    }
                                }
                            }
                        }
                )
            }
        }

        // Tablet-only side fades when viewport is ultra-wide (> 1.35 aspect ratio)
        val collapseFadeAlpha = (1f - params.expandProgress).coerceIn(0f, 1f)
        if (collapseFadeAlpha > 0.01f && isFramedWindow) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.14f)
                    .align(Alignment.CenterStart)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                uiColors.bgTop.copy(alpha = 0.96f * collapseFadeAlpha),
                                Color.Transparent
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.14f)
                    .align(Alignment.CenterEnd)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                uiColors.bgTop.copy(alpha = 0.96f * collapseFadeAlpha)
                            )
                        )
                    )
            )
        }
        if (params.expandProgress > 0.05f) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .align(Alignment.BottomCenter)
            ) {
                val horizon = Path().apply {
                    moveTo(18.dp.toPx(), size.height * 0.68f)
                    quadraticTo(size.width * 0.5f, size.height * 0.14f, size.width - 18.dp.toPx(), size.height * 0.72f)
                }
                drawPath(
                    path = horizon,
                    color = uiColors.inkSecondary.copy(alpha = 0.22f * params.expandProgress),
                    style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // Layer 5 (Atmosphere): Illustrated Weather FX Overlay for legacy single-sheet themes + Particles
        if (mp == null) {
            IllustratedWeatherOverlay(
                weatherKey = weatherKey,
                tiltX = 0f,
                tiltY = 0f,
                modifier = Modifier.fillMaxSize()
            )
        }
        WeatherParticleCanvas(
            weatherKey = weatherKey,
            weather = weather,
            sunbeamColor = uiColors.sunbeamTint,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val tVal = tiltState.value
                    translationX = tVal.x * 16.dp.toPx()
                    translationY = tVal.y * 9.dp.toPx()
                }
        )
            } // end captured diorama layers

        // Parade Day Tag pill while playing monthly parade
        if (isParadePlaying && paradeDay != null) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = uiColors.bgTop.copy(alpha = 0.88f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
            ) {
                Text(
                    text = "${paradeDay}일 런웨이",
                    fontFamily = StorybookHandFont,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = uiColors.accentPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                )
            }
        }
        } // end windowMod BoxWithConstraints

        // Layer 6: Cute unified doodle weather icon at TopStart + airy mode icons anchored to full-width edges
        val stageWeatherRes = rememberDrawableId(
            when (weatherKey) {
                "sun" -> "ic_weather_sun"
                "cloud" -> "ic_weather_cloud"
                "rain" -> "ic_weather_rain"
                "snow" -> "ic_weather_snow"
                else -> "ic_weather_sun"
            }
        )
        if (stageWeatherRes != 0) {
            Image(
                painter = painterResource(id = stageWeatherRes),
                contentDescription = "선택 날짜 날씨",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .clickable { onCycleWeather() }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .size(28.dp)
            )
        } else {
            StageWeatherThemeIcon(
                weatherKey = weatherKey,
                themeId = theme.id,
                accentColor = uiColors.accentPrimary,
                inkColor = uiColors.inkPrimary,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .size(26.dp)
                    .semantics { contentDescription = "선택 날짜 날씨" }
                    .clickable { onCycleWeather() }
            )
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = uiColors.bgTop.copy(alpha = 0.78f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StageViewMode.entries.forEach { mode ->
                    val active = !isParadePlaying && mode == stageMode
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) uiColors.accentPrimary else Color.Transparent,
                        modifier = Modifier
                            .size(width = 28.dp, height = 24.dp)
                            .semantics { contentDescription = mode.label }
                            .clickable { onSelectStageMode(mode) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            StageModeThemeIcon(
                                mode = mode,
                                themeId = theme.id,
                                tint = if (active) Color.White else uiColors.inkSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }

        if (isStylizingStageCutout) {
            CircularProgressIndicator(
                color = uiColors.accentPrimary,
                strokeWidth = 2.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .size(18.dp)
            )
        }
    }
}

@Composable
private fun StageModeThemeIcon(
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
private fun StageWeatherThemeIcon(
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
private fun IllustratedWeatherOverlay(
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
private fun WeatherParticleCanvas(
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
