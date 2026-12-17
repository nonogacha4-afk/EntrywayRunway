package com.entryway.runway.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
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
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.entryway.runway.R
import com.entryway.runway.data.CalendarThemeCatalog
import com.entryway.runway.data.CalendarThemePalette
import com.entryway.runway.data.CalendarThemeSpec
import com.entryway.runway.data.MotionCadence
import com.entryway.runway.data.OutfitRecord
import com.entryway.runway.data.SaveType
import com.entryway.runway.data.StageViewMode
import com.entryway.runway.data.WeatherType
import com.entryway.runway.media.CutoutMode
import com.entryway.runway.media.LocationWeatherInfo
import com.entryway.runway.ui.CalendarBgMode
import com.entryway.runway.ui.MainUiState
import com.entryway.runway.ui.UpdateUiState
import com.entryway.runway.ui.components.CutoutScanningOverlay
import com.entryway.runway.ui.components.OutfitRecordVisual
import com.entryway.runway.ui.components.PaperDollStand
import com.entryway.runway.ui.components.randomCutoutCaptions
import com.entryway.runway.ui.components.rememberDrawableId
import com.entryway.runway.ui.components.rememberTiltParallax
import com.entryway.runway.ui.theme.AppColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private data class CalendarUiColors(
    val bgTop: Color,
    val bgBottom: Color,
    val cardBase: Color,
    val cardRecorded: Color,
    val cardSelected: Color,
    val accentPrimary: Color,
    val accentSoft: Color,
    val borderSubtle: Color,
    val stageFrame: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val sundayColor: Color,
    val saturdayColor: Color,
    val sunbeamTint: Color,
    val titleFont: FontFamily
)

private val StorybookHandFont = FontFamily(
    Font(R.font.gaegu_regular, FontWeight.Normal),
    Font(R.font.gaegu_bold, FontWeight.Bold)
)

private fun CalendarThemePalette.toUiColors(): CalendarUiColors = CalendarUiColors(
    bgTop = Color(bgTop),
    bgBottom = Color(bgBottom),
    cardBase = Color(cardBase),
    cardRecorded = Color(cardRecorded),
    cardSelected = Color(cardSelected),
    accentPrimary = Color(accentPrimary),
    accentSoft = Color(accentSoft),
    borderSubtle = Color(borderSubtle),
    stageFrame = Color(stageFrame),
    inkPrimary = Color(inkPrimary),
    inkSecondary = Color(inkSecondary),
    sundayColor = Color(sundayColor),
    saturdayColor = Color(saturdayColor),
    sunbeamTint = Color(sunbeamTint),
    titleFont = if (useSerifTypography) FontFamily.Serif else FontFamily.SansSerif
)

private fun lerpFloat(start: Float, end: Float, fraction: Float): Float =
    start + (end - start) * fraction

@Composable
fun CalendarScreen(
    state: MainUiState,
    onStepSeason: (Int) -> Unit,
    onSelectYearMonth: (YearMonth) -> Unit,
    onCycleWeather: () -> Unit,
    onSetStageMode: (StageViewMode) -> Unit,
    onSelectDay: (Int) -> Unit,
    onRequestDeleteDay: (Int) -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissDelete: () -> Unit,
    onMoveOrSwapDay: (Int, Int) -> Unit,
    onDeleteViaDropZone: (Int) -> Unit,
    onUndo: () -> Unit,
    onCheckUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
    onToggleStickerBorder: () -> Unit,
    onToggleRunwayShutterSound: () -> Unit,
    onSetCutoutMode: (CutoutMode) -> Unit,
    onPreDownloadCutoutModel: () -> Unit,
    onImportPhotoForDate: (LocalDate, Uri) -> Unit,
    onOpenCameraForDate: (LocalDate) -> Unit,
    onConfirmBgCutoutOriginal: () -> Unit,
    onDismissBgCutoutFailure: () -> Unit,
    onRefineDayCutout: (Int) -> Unit,
    onOpenBrushEditor: (YearMonth, Int) -> Unit,
    onMinimizeBgCutout: () -> Unit,
    onRefreshCalendarWeather: () -> Unit = {},
    onToggleStageCutoutStyle: (Int) -> Unit = {},
    onShareMonthlyPoster: ((Uri) -> Unit) -> Unit = {},
    onExportStageSnapshot: (Bitmap, (Uri) -> Unit) -> Unit = { _, _ -> },
    onSetCalendarBgMode: (CalendarBgMode) -> Unit = {},
    onSelectCalendarTheme: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onRefreshCalendarWeather()
    }
    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }
    val haptic = LocalHapticFeedback.current
    val season = state.currentSeason
    val theme = state.currentCalendarTheme
    val uiColors = remember(theme.id) { theme.palette.toUiColors() }
    val tiltState = rememberTiltParallax()
    val records = state.currentRecords
    var showMonthPicker by remember { mutableStateOf(false) }
    var showUpdateSheet by remember { mutableStateOf(false) }
    var actionMenuDay by remember { mutableStateOf<Int?>(null) }
    var pendingPickDate by remember { mutableStateOf<LocalDate?>(null) }
    var isParadePlaying by remember(season.yearMonth) { mutableStateOf(false) }
    var isStageExpanded by remember { mutableStateOf(false) }
    var isCapturingStage by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val stageCaptureLayer = rememberGraphicsLayer()
    val expandProgress by animateFloatAsState(
        targetValue = if (isStageExpanded) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
        label = "stage_expand"
    )
    val exportCurrentExpandedStage: () -> Unit = {
        coroutineScope.launch {
            isCapturingStage = true
            val rawBmp = try {
                withFrameNanos { }
                withFrameNanos { }
                stageCaptureLayer.toImageBitmap().asAndroidBitmap()
            } finally {
                isCapturingStage = false
            }
            val safeBmp = if (rawBmp.config == Bitmap.Config.HARDWARE || rawBmp.config != Bitmap.Config.ARGB_8888) {
                rawBmp.copy(Bitmap.Config.ARGB_8888, false)
            } else {
                rawBmp
            }
            onExportStageSnapshot(safeBmp) { uri ->
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(
                    Intent.createChooser(shareIntent, "${season.monthNum}월 현관 런웨이 장면 공유")
                )
            }
        }
    }

    val datePhotoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val targetDate = pendingPickDate
        pendingPickDate = null
        if (uri != null && targetDate != null) {
            onImportPhotoForDate(targetDate, uri)
        }
    }

    BackHandler(enabled = isStageExpanded || showMonthPicker || showUpdateSheet || actionMenuDay != null || state.pendingDeleteDay != null || state.bgCutoutFailedDate != null) {
        when {
            isStageExpanded -> isStageExpanded = false
            showUpdateSheet -> showUpdateSheet = false
            showMonthPicker -> showMonthPicker = false
            actionMenuDay != null -> actionMenuDay = null
            state.bgCutoutFailedDate != null -> onDismissBgCutoutFailure()
            state.pendingDeleteDay != null -> onDismissDelete()
        }
    }

    val cellBounds = remember { mutableStateMapOf<Int, Rect>() }
    var deleteZoneBounds by remember { mutableStateOf<Rect?>(null) }

    var draggingDay by remember { mutableStateOf<Int?>(null) }
    var dragFingerWindowPos by remember { mutableStateOf(Offset.Zero) }
    var dragMaxDistance by remember { mutableStateOf(0f) }
    var hoverTargetDay by remember { mutableStateOf<Int?>(null) }
    var hoverDeleteZone by remember { mutableStateOf(false) }

    var containerOriginWindow by remember { mutableStateOf(Offset.Zero) }

    val paperCanvasId = rememberDrawableId("nb3_paper_canvas")
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(uiColors.bgTop, uiColors.bgBottom)
                )
            )
            .onGloballyPositioned { coords ->
                val b = coords.boundsInWindow()
                containerOriginWindow = Offset(b.left, b.top)
            }
    ) {
        if (paperCanvasId != 0) {
            Image(
                painter = painterResource(id = paperCanvasId),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.42f)
            )
        }
        // Subtle sunlit watercolor wash synchronized with active theme
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(uiColors.sunbeamTint.copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(size.width * 0.14f, size.height * 0.08f),
                    radius = size.width * 0.72f
                ),
                center = Offset(size.width * 0.14f, size.height * 0.08f),
                radius = size.width * 0.72f
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 4.dp, bottom = 2.dp)
        ) {
            val selectedRec = records[state.selectedDay]
            val activeWeatherInfo = selectedRec?.takeIf { it.weatherKey != null }?.let {
                LocationWeatherInfo(it.locationLabel, it.weatherKey, it.weatherLabel, it.tempC)
            } ?: state.selectedDayWeather
            val resolvedWeatherKey = state.stageWeatherOverrideKey ?: activeWeatherInfo?.weatherKey ?: when (state.weatherType) {
                WeatherType.RAIN -> "rain"
                WeatherType.SNOW -> "snow"
                WeatherType.CLEAR, WeatherType.BLOSSOM -> "sun"
            }

            // Clean Hand-Lettered Top Header Bar (above frameless stage)
            val canStepPrev = season.yearMonth.isAfter(YearMonth.of(2026, 1))
            val canStepNext = season.yearMonth.isBefore(YearMonth.of(2030, 12))
            val hasParadeLooks = records.size >= 2
            val hasNewUpdate = state.updateState is UpdateUiState.Available ||
                state.updateState is UpdateUiState.ReadyToInstall
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "이전 달",
                            tint = uiColors.inkSecondary,
                            modifier = Modifier
                                .size(24.dp)
                                .alpha(if (canStepPrev) 0.9f else 0.25f)
                                .clickable(enabled = canStepPrev) {
                                    isParadePlaying = false
                                    onStepSeason(-1)
                                }
                                .padding(2.dp)
                        )
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clickable { showMonthPicker = true }
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "${season.monthNum}월",
                                fontFamily = StorybookHandFont,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = uiColors.inkPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = "${season.yearMonth.year}",
                                fontFamily = StorybookHandFont,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Normal,
                                color = uiColors.inkSecondary,
                                modifier = Modifier.padding(bottom = 4.dp),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "다음 달",
                            tint = uiColors.inkSecondary,
                            modifier = Modifier
                                .size(24.dp)
                                .alpha(if (canStepNext) 0.9f else 0.25f)
                                .clickable(enabled = canStepNext) {
                                    isParadePlaying = false
                                    onStepSeason(1)
                                }
                                .padding(2.dp)
                        )
                    }
                    Canvas(
                        modifier = Modifier
                            .padding(start = 26.dp)
                            .width(74.dp)
                            .height(6.dp)
                    ) {
                        val p = Path().apply {
                            moveTo(0f, size.height * 0.55f)
                            cubicTo(
                                size.width * 0.32f, size.height * 1.05f,
                                size.width * 0.68f, size.height * 0.05f,
                                size.width, size.height * 0.55f
                            )
                        }
                        drawPath(
                            path = p,
                            color = uiColors.accentSoft,
                            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                // Right: Borderless Parade, Poster Share, Settings buttons
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .alpha(if (hasParadeLooks) 1f else 0.35f)
                            .semantics { contentDescription = if (isParadePlaying) "월간 퍼레이드 멈춤" else "월간 퍼레이드 재생" }
                            .clickable(enabled = hasParadeLooks) {
                                isParadePlaying = !isParadePlaying
                            }
                    ) {
                        Canvas(modifier = Modifier.size(18.dp)) {
                            val w = size.width
                            val h = size.height
                            if (isParadePlaying) {
                                drawLine(
                                    color = uiColors.accentPrimary,
                                    start = Offset(w * 0.32f, h * 0.22f),
                                    end = Offset(w * 0.32f, h * 0.78f),
                                    strokeWidth = 2.6.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = uiColors.accentPrimary,
                                    start = Offset(w * 0.68f, h * 0.22f),
                                    end = Offset(w * 0.68f, h * 0.78f),
                                    strokeWidth = 2.6.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            } else {
                                val playPath = Path().apply {
                                    moveTo(w * 0.26f, h * 0.16f)
                                    lineTo(w * 0.84f, h * 0.50f)
                                    lineTo(w * 0.26f, h * 0.84f)
                                    close()
                                }
                                drawPath(
                                    path = playPath,
                                    color = uiColors.inkPrimary,
                                    style = Stroke(width = 1.9.dp.toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round)
                                )
                            }
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .semantics { contentDescription = "이달의 엽서 공유" }
                            .clickable {
                                if (isStageExpanded) {
                                    exportCurrentExpandedStage()
                                } else {
                                    onShareMonthlyPoster { uri ->
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "image/png"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(
                                            Intent.createChooser(shareIntent, "${season.monthNum}월 현관 런웨이 엽서 공유")
                                        )
                                    }
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.size(19.dp)) {
                            val w = size.width
                            val h = size.height
                            val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            val trayPath = Path().apply {
                                moveTo(w * 0.18f, h * 0.50f)
                                lineTo(w * 0.18f, h * 0.86f)
                                lineTo(w * 0.82f, h * 0.86f)
                                lineTo(w * 0.82f, h * 0.50f)
                            }
                            drawPath(trayPath, color = uiColors.inkPrimary, style = stroke)
                            drawLine(
                                color = uiColors.inkPrimary,
                                start = Offset(w * 0.50f, h * 0.64f),
                                end = Offset(w * 0.50f, h * 0.14f),
                                strokeWidth = 1.8.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            val arrowHead = Path().apply {
                                moveTo(w * 0.30f, h * 0.33f)
                                lineTo(w * 0.50f, h * 0.14f)
                                lineTo(w * 0.70f, h * 0.33f)
                            }
                            drawPath(arrowHead, color = uiColors.inkPrimary, style = stroke)
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clickable { showUpdateSheet = true }
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_settings_gear),
                            contentDescription = "앱 정보 및 업데이트",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(21.dp)
                        )
                        if (hasNewUpdate) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(uiColors.accentPrimary)
                            )
                        }
                    }
                }
            }

            // Expandable 2.5D Diorama Stage + Open-Canvas Calendar Grid
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val collapsedStageH = minOf(maxWidth, maxHeight * 0.48f).coerceAtLeast(240.dp)
                val expandedStageH = (maxHeight - 116.dp).coerceAtLeast(collapsedStageH)
                val currentStageH = lerp(collapsedStageH, expandedStageH, expandProgress)
                val calAlpha = (1f - expandProgress * 1.45f).coerceIn(0f, 1f)
                var stageDragAccumY by remember { mutableStateOf(0f) }

                Column(modifier = Modifier.fillMaxSize()) {
                    SeasonalArtwallStage(
                        params = ArtwallStageParams(
                            seasonBgName = season.bgDrawableName,
                            theme = theme,
                            uiColors = uiColors,
                            weather = state.weatherType,
                            weatherKey = resolvedWeatherKey,
                            stageMode = state.stageMode,
                            selectedDay = state.selectedDay,
                            leadingEmpty = season.leadingEmpty,
                            records = records,
                            growthLineup = state.growthLineup(),
                            isStageCutoutStylized = state.isStageCutoutStylized,
                            isStylizingStageCutout = state.isStylizingStageCutout,
                            styledStageBitmap = state.styledStageBitmap,
                            isParadePlaying = isParadePlaying,
                            isExpanded = isStageExpanded,
                            expandProgress = expandProgress
                        ),
                        tiltState = tiltState,
                        isCapturingStage = isCapturingStage,
                        onStopParade = { isParadePlaying = false },
                        onCycleWeather = onCycleWeather,
                        onSelectStageMode = { mode ->
                            isParadePlaying = false
                            onSetStageMode(mode)
                        },
                        onStageLongPress = { day -> actionMenuDay = day },
                        onToggleStageCutoutStyle = onToggleStageCutoutStyle,
                        captureLayer = stageCaptureLayer,
                        onToggleExpand = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            isStageExpanded = !isStageExpanded
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(currentStageH)
                            .pointerInput(isStageExpanded) {
                                detectVerticalDragGestures(
                                    onDragStart = { stageDragAccumY = 0f },
                                    onVerticalDrag = { _, dy -> stageDragAccumY += dy },
                                    onDragEnd = {
                                        if (!isStageExpanded && stageDragAccumY > 44f) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            isStageExpanded = true
                                        } else if (isStageExpanded && stageDragAccumY < -44f) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            isStageExpanded = false
                                        }
                                        stageDragAccumY = 0f
                                    },
                                    onDragCancel = { stageDragAccumY = 0f }
                                )
                            }
                    )

                    if (expandProgress >= 0.85f) {
                        val sortedDays = remember(records) { records.keys.sorted() }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(116.dp)
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .pointerInput(Unit) {
                                    var acc = 0f
                                    detectVerticalDragGestures(
                                        onDragStart = { acc = 0f },
                                        onVerticalDrag = { _, dy -> acc += dy },
                                        onDragEnd = {
                                            if (acc < -32f) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                isStageExpanded = false
                                            }
                                        }
                                    )
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
                        ) {
                            if (sortedDays.isNotEmpty()) {
                                val curIdx = sortedDays.indexOf(state.selectedDay)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(58.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = uiColors.accentSoft.copy(alpha = 0.28f),
                                        border = BorderStroke(1.dp, uiColors.accentPrimary.copy(alpha = 0.3f)),
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                val prevIdx = if (curIdx <= 0) sortedDays.lastIndex else curIdx - 1
                                                onSelectDay(sortedDays[prevIdx])
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                                contentDescription = "이전 누끼 캐릭터",
                                                tint = uiColors.inkPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        sortedDays.forEach { d ->
                                            val rec = records[d] ?: return@forEach
                                            val isSelected = d == state.selectedDay
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isSelected) uiColors.cardSelected else uiColors.cardBase.copy(alpha = 0.9f),
                                                border = BorderStroke(
                                                    width = if (isSelected) 2.dp else 1.dp,
                                                    color = if (isSelected) uiColors.accentPrimary else uiColors.borderSubtle
                                                ),
                                                modifier = Modifier
                                                    .size(width = 48.dp, height = 54.dp)
                                                    .clickable {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onSelectDay(d)
                                                    }
                                            ) {
                                                Box(modifier = Modifier.fillMaxSize()) {
                                                    OutfitRecordVisual(
                                                        record = rec,
                                                        contentDescription = "${d}일 등원룩",
                                                        contentScale = ContentScale.Fit,
                                                        alignment = Alignment.BottomCenter,
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .padding(top = 2.dp, bottom = 11.dp, start = 3.dp, end = 3.dp)
                                                    )
                                                    Text(
                                                        text = "${d}일",
                                                        fontFamily = StorybookHandFont,
                                                        fontSize = 9.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (isSelected) uiColors.accentPrimary else uiColors.inkSecondary,
                                                        textAlign = TextAlign.Center,
                                                        modifier = Modifier
                                                            .align(Alignment.BottomCenter)
                                                            .fillMaxWidth()
                                                            .background(uiColors.bgTop.copy(alpha = 0.85f))
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Surface(
                                        shape = CircleShape,
                                        color = uiColors.accentSoft.copy(alpha = 0.28f),
                                        border = BorderStroke(1.dp, uiColors.accentPrimary.copy(alpha = 0.3f)),
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                val nextIdx = if (curIdx < 0 || curIdx >= sortedDays.lastIndex) 0 else curIdx + 1
                                                onSelectDay(sortedDays[nextIdx])
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                contentDescription = "다음 누끼 캐릭터",
                                                tint = uiColors.inkPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = uiColors.cardBase.copy(alpha = 0.88f),
                                    border = BorderStroke(1.dp, uiColors.borderSubtle),
                                    modifier = Modifier.clickable { actionMenuDay = state.selectedDay }
                                ) {
                                    Text(
                                        text = "저장된 누끼 캐릭터가 없어요 · + 사진 추가",
                                        fontFamily = StorybookHandFont,
                                        fontSize = 12.sp,
                                        color = uiColors.inkSecondary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = uiColors.accentSoft.copy(alpha = 0.25f),
                                    border = BorderStroke(1.dp, uiColors.accentPrimary.copy(alpha = 0.35f)),
                                    modifier = Modifier.clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        isStageExpanded = false
                                    }
                                ) {
                                    Text(
                                        text = "▲ ${season.monthNum}월 달력 펼치기",
                                        fontFamily = StorybookHandFont,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = uiColors.inkPrimary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = uiColors.accentPrimary,
                                    modifier = Modifier.clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        exportCurrentExpandedStage()
                                    }
                                ) {
                                    Text(
                                        text = "현재 화면 내보내기",
                                        fontFamily = StorybookHandFont,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        // Frameless Open-Canvas Calendar Grid (Zero Outer Card & Zero Cell Borders)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .alpha(calAlpha)
                                .padding(start = 12.dp, end = 12.dp, top = 0.dp, bottom = 2.dp)
                        ) {
                            val weekdays = listOf("일", "월", "화", "수", "목", "금", "토")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pointerInput(Unit) {
                                        var acc = 0f
                                        detectVerticalDragGestures(
                                            onDragStart = { acc = 0f },
                                            onVerticalDrag = { _, dy -> acc += dy },
                                            onDragEnd = {
                                                if (acc > 36f) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    isStageExpanded = true
                                                }
                                            }
                                        )
                                    }
                                    .padding(bottom = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                    weekdays.forEachIndexed { index, label ->
                        Text(
                            text = label,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            fontFamily = StorybookHandFont,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = when (index) {
                                0 -> uiColors.sundayColor
                                6 -> uiColors.saturdayColor
                                else -> uiColors.inkSecondary
                            }
                        )
                    }
                }

                // Hand-drawn wavy watercolor divider line below weekdays
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .padding(horizontal = 2.dp)
                ) {
                    val segs = 10
                    val segW = size.width / segs
                    val wavePath = Path().apply {
                        moveTo(0f, size.height * 0.5f)
                        for (i in 0 until segs) {
                            val x1 = segW * (i + 0.5f)
                            val x2 = segW * (i + 1f)
                            val cy = if (i % 2 == 0) size.height * 0.9f else size.height * 0.1f
                            quadraticTo(x1, cy, x2, size.height * 0.5f)
                        }
                    }
                    drawPath(
                        path = wavePath,
                        color = uiColors.accentSoft.copy(alpha = 0.85f),
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                Spacer(Modifier.height(2.dp))

                val rowCount = ((season.leadingEmpty + season.daysInMonth + 6) / 7).coerceAtLeast(5)
                val totalSlots = rowCount * 7
                val miniPropNames = listOf(
                    "prop_boots",
                    "prop_plant",
                    "prop_umbrella",
                    "prop_cat",
                    "prop_backpack",
                    "prop_flowers"
                )
                val emptyPropMap = remember(season.yearMonth, season.leadingEmpty, season.daysInMonth) {
                    val emptySlots = (0 until totalSlots).filter { s ->
                        val d = s - season.leadingEmpty + 1
                        d < 1 || d > season.daysInMonth
                    }
                    val chosenSlot = emptySlots.lastOrNull()
                    if (chosenSlot != null) {
                        val pick = (season.monthNum + chosenSlot) % miniPropNames.size
                        mapOf(chosenSlot to miniPropNames[pick])
                    } else emptyMap()
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    for (rowIdx in 0 until rowCount) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            // Whisper-thin weekly runway ground line
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val lineY = size.height - 2.dp.toPx()
                                drawLine(
                                    color = uiColors.inkSecondary.copy(alpha = 0.16f),
                                    start = Offset(4.dp.toPx(), lineY),
                                    end = Offset(size.width - 4.dp.toPx(), lineY),
                                    strokeWidth = 1.2.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                for (colIdx in 0 until 7) {
                                    val slot = rowIdx * 7 + colIdx
                                    val day = slot - season.leadingEmpty + 1
                                    if (day < 1 || day > season.daysInMonth) {
                                        val propName = emptyPropMap[slot]
                                        val propId = if (propName != null) rememberDrawableId(propName) else 0
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight(),
                                            contentAlignment = Alignment.BottomCenter
                                        ) {
                                            if (propId != 0) {
                                                Image(
                                                    painter = painterResource(id = propId),
                                                    contentDescription = "현관 미니 소품",
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier
                                                        .fillMaxSize(0.76f)
                                                        .padding(bottom = 2.dp)
                                                        .graphicsLayer {
                                                            rotationZ = -2.5f
                                                            val tVal = tiltState.value
                                                            translationX = tVal.x * 2.2.dp.toPx()
                                                            translationY = tVal.y * 1.4.dp.toPx()
                                                        }
                                                )
                                            }
                                        }
                                    } else {
                                        val record = records[day]
                                        val isSelected = day == state.selectedDay
                                        val isJustLanded = day == state.justLandedDay
                                        val isDraggingSource = day == draggingDay
                                        val isDropTarget = day == hoverTargetDay && draggingDay != null && draggingDay != day
                                        val isProcessingBgCutout = state.bgCutoutMonthKey == state.currentMonthKey && state.bgCutoutDay == day

                                        CalendarDayCell(
                                            params = DayCellParams(
                                                day = day,
                                                isSunday = colIdx == 0,
                                                isSaturday = colIdx == 6,
                                                record = record,
                                                selectedWeatherInfo = if (isSelected && record == null) activeWeatherInfo else null,
                                                themeId = theme.id,
                                                uiColors = uiColors,
                                                tiltState = tiltState,
                                                isSelected = isSelected,
                                                isJustLanded = isJustLanded,
                                                isDraggingSource = isDraggingSource,
                                                isDropTarget = isDropTarget,
                                                willSwap = isDropTarget && record != null,
                                                isProcessingBgCutout = isProcessingBgCutout
                                            ),
                                            onBoundsUpdated = { rect -> cellBounds[day] = rect },
                                            onTap = {
                                                isParadePlaying = false
                                                onSelectDay(day)
                                            },
                                            onEmptyLongPress = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                actionMenuDay = day
                                            },
                                            onDragStart = { startWindowPos ->
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                draggingDay = day
                                                dragFingerWindowPos = startWindowPos
                                                dragMaxDistance = 0f
                                                hoverTargetDay = null
                                                hoverDeleteZone = false
                                            },
                                            onDragDelta = { delta ->
                                                dragFingerWindowPos += delta
                                                dragMaxDistance += delta.getDistance()
                                                val delRect = deleteZoneBounds
                                                val overDel = delRect?.contains(dragFingerWindowPos) == true
                                                hoverDeleteZone = overDel
                                                if (overDel) {
                                                    hoverTargetDay = null
                                                } else {
                                                    hoverTargetDay = cellBounds.entries.firstOrNull { (d, r) ->
                                                        d != day && r.contains(dragFingerWindowPos)
                                                    }?.key
                                                }
                                            },
                                            onDragEnd = {
                                                val src = draggingDay
                                                val target = hoverTargetDay
                                                val overDel = hoverDeleteZone
                                                val movedFar = dragMaxDistance >= 18f
                                                draggingDay = null
                                                hoverTargetDay = null
                                                hoverDeleteZone = false

                                                if (src != null) {
                                                    when {
                                                        overDel -> onDeleteViaDropZone(src)
                                                        target != null && target != src -> onMoveOrSwapDay(src, target)
                                                        !movedFar -> actionMenuDay = src
                                                    }
                                                }
                                            },
                                            onDragCancel = {
                                                draggingDay = null
                                                hoverTargetDay = null
                                                hoverDeleteZone = false
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
                    }
                }
            }
        }

        // Bottom Delete Drop Zone while dragging
        if (draggingDay != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .fillMaxWidth()
                    .height(46.dp)
                    .onGloballyPositioned { deleteZoneBounds = it.boundsInWindow() },
                shape = RoundedCornerShape(12.dp),
                color = if (hoverDeleteZone) AppColors.DangerRed else AppColors.DangerSoft.copy(alpha = 0.96f),
                border = BorderStroke(1.5.dp, AppColors.DangerRed)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        tint = if (hoverDeleteZone) Color.White else AppColors.DangerRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "여기로 끌어 놓아 삭제",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (hoverDeleteZone) Color.White else AppColors.DangerRed
                    )
                }
            }
        }

        // Floating dragged cutout ghost
        val activeDragRec = draggingDay?.let { records[it] }
        if (activeDragRec != null) {
            val relX = (dragFingerWindowPos.x - containerOriginWindow.x).roundToInt() - 75
            val relY = (dragFingerWindowPos.y - containerOriginWindow.y).roundToInt() - 120
            OutfitRecordVisual(
                record = activeDragRec,
                contentDescription = "이동 중인 코디",
                modifier = Modifier
                    .offset { IntOffset(relX, relY) }
                    .size(width = 62.dp, height = 78.dp)
            )
        }

        // Full-Size Paper-Doll Cutout Overlay OR Minimized Bottom Pill on Calendar
        if (state.bgCutoutDay != null) {
            val previewBmp = state.bgCutoutPreviewBitmap
            if (previewBmp != null && !state.bgCutoutMinimized) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.54f)),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = AppColors.BgPaper,
                        border = BorderStroke(1.dp, AppColors.BorderHairline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = state.bgCutoutTitle.ifBlank { "${state.bgCutoutDay}일 누끼 오리는 중" },
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.InkPrimary
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(380.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(AppColors.MutedSurface)
                                    .border(1.dp, AppColors.BorderHairline, RoundedCornerShape(14.dp))
                            ) {
                                Image(
                                    bitmap = previewBmp.asImageBitmap(),
                                    contentDescription = "누끼 미리보기",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                                CutoutScanningOverlay(
                                    modelProgress = state.cutoutModelProgress,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            TextButton(onClick = onMinimizeBgCutout) {
                                Text(
                                    text = "달력 보며 기다리기",
                                    color = AppColors.InkSecondary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            } else {
                val wittyCaptions = remember(state.bgCutoutDay) { randomCutoutCaptions() }
                var captionIdx by remember(state.bgCutoutDay) { mutableIntStateOf(0) }
                LaunchedEffect(state.bgCutoutDay, state.cutoutModelProgress == null) {
                    if (state.cutoutModelProgress == null) {
                        while (true) {
                            delay(1500L)
                            captionIdx = (captionIdx + 1) % wittyCaptions.size
                        }
                    }
                }
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .fillMaxWidth()
                        .clickable(enabled = state.cutoutModelProgress == null) {
                            captionIdx = (captionIdx + 1) % wittyCaptions.size
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = AppColors.CardBg,
                    border = BorderStroke(1.5.dp, AppColors.Terracotta),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_cutout_scissors),
                            contentDescription = "누끼 가위",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            val prog = state.cutoutModelProgress
                            Text(
                                text = if (prog != null) {
                                    "고품질 누끼 AI 최초 1회 다운로드 중… ${(prog * 100).toInt()}%"
                                } else {
                                    "${state.bgCutoutDay}일 · ${wittyCaptions[captionIdx]}"
                                },
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "탭하면 다른 멘트가 나와요 · 완료되면 달력에 톡! 올라옵니다",
                                fontSize = 10.5.sp,
                                color = AppColors.InkSecondary
                            )
                        }
                        CircularProgressIndicator(
                            color = AppColors.Terracotta,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Undo Toast
        state.calendarToast?.let { toastText ->
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = AppColors.ToastBg,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = toastText,
                        color = AppColors.BgPaper,
                        fontSize = 12.5.sp,
                        modifier = Modifier.weight(1f)
                    )
                    if (state.canUndo) {
                        Text(
                            text = "실행 취소",
                            color = Color(0xFFF29D74),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .padding(start = 12.dp)
                                .clickable { onUndo() }
                        )
                    }
                }
            }
        }

        // In-place Long-press Delete Confirm Dialog
        state.pendingDeleteDay?.let { delDay ->
            AlertDialog(
                onDismissRequest = onDismissDelete,
                containerColor = AppColors.BgPaper,
                title = {
                    Text(
                        text = "${season.monthNum}월 ${delDay}일 기록을 삭제할까요?",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.InkPrimary
                    )
                },
                text = {
                    Text(
                        text = "달력에서 누끼 기록만 내려놓고, 원본 사진은 앱 안에 안전하게 보관됩니다.",
                        fontSize = 13.sp,
                        color = AppColors.InkSecondary
                    )
                },
                confirmButton = {
                    Button(
                        onClick = onConfirmDelete,
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.DangerRed)
                    ) {
                        Text("삭제", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = onDismissDelete,
                        border = BorderStroke(1.dp, AppColors.BorderHairline)
                    ) {
                        Text("취소", color = AppColors.InkPrimary)
                    }
                }
            )
        }

        // Day Long-Press Registration / Replacement Action Sheet
        actionMenuDay?.let { menuDay ->
            val targetDate = season.yearMonth.atDay(menuDay)
            val existingRecord = records[menuDay]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.44f))
                    .clickable { actionMenuDay = null },
                contentAlignment = Alignment.BottomCenter
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = AppColors.BgPaper,
                    border = BorderStroke(1.dp, AppColors.BorderHairline),
                    modifier = Modifier
                        .padding(12.dp)
                        .fillMaxWidth()
                        .clickable(enabled = false) {}
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${season.yearMonth.year}년 ${season.monthNum}월 ${menuDay}일",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.InkPrimary
                            )
                            Text(
                                text = if (existingRecord == null) {
                                    "이 날짜에 누끼 스티커로 등록할 방법을 골라주세요."
                                } else {
                                    "이 날짜의 기록(${existingRecord.timeLabel})을 바꾸거나 삭제할 수 있어요."
                                },
                                fontSize = 11.5.sp,
                                color = AppColors.InkSecondary
                            )
                        }

                        Button(
                            onClick = {
                                actionMenuDay = null
                                pendingPickDate = targetDate
                                datePhotoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Terracotta),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) {
                            Text(
                                text = if (existingRecord == null) "갤러리에서 사진 고르기 (누끼 등록)" else "갤러리 사진으로 교체 (누끼)",
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                actionMenuDay = null
                                onOpenCameraForDate(targetDate)
                            },
                            border = BorderStroke(1.dp, AppColors.BorderHairline),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(44.dp)
                        ) {
                            Text(
                                text = if (existingRecord == null) "지금 촬영해서 이 날짜에 넣기" else "다시 촬영해서 교체",
                                color = AppColors.InkPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (existingRecord != null) {
                            OutlinedButton(
                                onClick = {
                                    actionMenuDay = null
                                    onOpenBrushEditor(season.yearMonth, menuDay)
                                },
                                border = BorderStroke(1.dp, AppColors.Terracotta),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(44.dp)
                            ) {
                                Text(
                                    text = "꾹 눌러 AI 추가 누끼 (SAM 2.1)",
                                    color = AppColors.Terracotta,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    actionMenuDay = null
                                    onRequestDeleteDay(menuDay)
                                },
                                border = BorderStroke(1.dp, AppColors.DangerRed.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(44.dp)
                            ) {
                                Text(
                                    text = "이 날짜 기록 삭제",
                                    color = AppColors.DangerRed,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        TextButton(
                            onClick = { actionMenuDay = null },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("닫기", color = AppColors.InkSecondary, fontSize = 12.5.sp)
                        }
                    }
                }
            }
        }

        // Background Cutout Failure Explicit Fallback Dialog
        state.bgCutoutFailedDate?.let { failDate ->
            AlertDialog(
                onDismissRequest = onDismissBgCutoutFailure,
                containerColor = AppColors.BgPaper,
                title = {
                    Text(
                        text = "${failDate.monthValue}월 ${failDate.dayOfMonth}일 누끼를 따지 못했어요",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.InkPrimary
                    )
                },
                text = {
                    Text(
                        text = "${state.bgCutoutErrorMessage ?: "기기 내 누끼 분리에 실패했어요."}\n원본 사진 그대로 저장할까요?",
                        fontSize = 12.5.sp,
                        color = AppColors.InkSecondary
                    )
                },
                confirmButton = {
                    Button(
                        onClick = onConfirmBgCutoutOriginal,
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.Terracotta)
                    ) {
                        Text("원본으로 저장", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = onDismissBgCutoutFailure,
                        border = BorderStroke(1.dp, AppColors.BorderHairline)
                    ) {
                        Text("취소", color = AppColors.InkPrimary)
                    }
                }
            )
        }

        // Year-Month Quick Picker Sheet (2026년 1월 ~ 2030년 12월)
        if (showMonthPicker) {
            var pickedYear by remember(season.yearMonth) { mutableStateOf(season.yearMonth.year.coerceIn(2026, 2030)) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.44f))
                    .clickable { showMonthPicker = false },
                contentAlignment = Alignment.BottomCenter
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = AppColors.BgPaper,
                    border = BorderStroke(1.dp, AppColors.BorderHairline),
                    modifier = Modifier
                        .padding(12.dp)
                        .fillMaxWidth()
                        .clickable(enabled = false) {}
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("연도 · 월 바로가기", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AppColors.InkPrimary)
                            Text("2026–2030", fontSize = 11.sp, color = AppColors.InkSecondary)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            (2026..2030).forEach { yr ->
                                val active = yr == pickedYear
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) AppColors.Terracotta else AppColors.CardBg,
                                    border = if (active) null else BorderStroke(1.dp, AppColors.BorderHairline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { pickedYear = yr }
                                ) {
                                    Text(
                                        text = yr.toString(),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) Color.White else AppColors.InkPrimary,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            (1..12).chunked(4).forEach { rowMonths ->
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    rowMonths.forEach { m ->
                                        val isCurrent = pickedYear == season.yearMonth.year && m == season.yearMonth.monthValue
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isCurrent) AppColors.AccentSoft else AppColors.CardBg,
                                            border = BorderStroke(
                                                if (isCurrent) 1.5.dp else 1.dp,
                                                if (isCurrent) AppColors.Terracotta else AppColors.BorderHairline
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable {
                                                    onSelectYearMonth(YearMonth.of(pickedYear, m))
                                                    showMonthPicker = false
                                                }
                                        ) {
                                            Text(
                                                text = "${m}월",
                                                fontSize = 12.5.sp,
                                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                                color = if (isCurrent) AppColors.Terracotta else AppColors.InkPrimary,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(vertical = 10.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // In-App Update & Version Sheet
        if (showUpdateSheet) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.44f))
                    .clickable { showUpdateSheet = false },
                contentAlignment = Alignment.BottomCenter
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = AppColors.BgPaper,
                    border = BorderStroke(1.dp, AppColors.BorderHairline),
                    modifier = Modifier
                        .padding(12.dp)
                        .fillMaxWidth()
                        .heightIn(max = 560.dp)
                        .clickable(enabled = false) {}
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("앱 정보 · 업데이트", fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = AppColors.InkPrimary)
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = AppColors.CardBg,
                                border = BorderStroke(1.dp, AppColors.BorderHairline)
                            ) {
                                Text(
                                    text = "현재 v${state.currentAppVersion}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.InkSecondary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AppColors.CardBg,
                            border = BorderStroke(1.dp, AppColors.BorderHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "배경 테마 설정",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AppColors.InkPrimary
                                    )
                                    Text(
                                        text = state.currentCalendarTheme.name,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AppColors.Terracotta
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CalendarBgMode.entries.forEach { bgMode ->
                                        val selected = state.calendarBgMode == bgMode
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) AppColors.Terracotta else AppColors.BgPaper,
                                            border = if (selected) null else BorderStroke(1.dp, AppColors.BorderHairline),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { onSetCalendarBgMode(bgMode) }
                                        ) {
                                            Text(
                                                text = bgMode.label,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) Color.White else AppColors.InkPrimary,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(vertical = 8.dp)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = if (state.calendarBgMode == CalendarBgMode.RANDOM) {
                                        "날짜·월을 바꿀 때마다 배경이 랜덤 변경돼요. 아래 테마를 누르면 지정 모드로 고정됩니다."
                                    } else {
                                        "선택한 배경을 날짜·월과 상관없이 계속 유지해요."
                                    },
                                    fontSize = 10.5.sp,
                                    color = AppColors.InkSecondary
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CalendarThemeCatalog.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            pair.forEach { spec ->
                                                val active = state.calendarThemeId == spec.id
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = if (active) AppColors.Terracotta.copy(alpha = 0.14f) else AppColors.BgPaper,
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (active) AppColors.Terracotta else AppColors.BorderHairline
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clickable { onSelectCalendarTheme(spec.id) }
                                                ) {
                                                    Text(
                                                        text = spec.name,
                                                        fontSize = 11.sp,
                                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (active) AppColors.Terracotta else AppColors.InkPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }
                                            if (pair.size == 1) {
                                                Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AppColors.CardBg,
                            border = BorderStroke(1.dp, AppColors.BorderHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "누끼 방식 · 스티커 설정",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.InkPrimary
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CutoutMode.entries.forEach { mode ->
                                        val selected = state.cutoutMode == mode
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) AppColors.Terracotta else AppColors.BgPaper,
                                            border = if (selected) null else BorderStroke(1.dp, AppColors.BorderHairline),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { onSetCutoutMode(mode) }
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    text = mode.label,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (selected) Color.White else AppColors.InkPrimary,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                                Text(
                                                    text = when (mode) {
                                                        CutoutMode.QUALITY -> "RMBG-1.4"
                                                        CutoutMode.ULTRA -> "BiRefNet"
                                                        CutoutMode.SPEED -> "구글 0.3초"
                                                    },
                                                    fontSize = 9.5.sp,
                                                    color = if (selected) Color.White.copy(alpha = 0.9f) else AppColors.InkSecondary,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = when (state.cutoutMode) {
                                        CutoutMode.QUALITY -> "옷깃·머리카락·신발 경계까지 균형 있게 오려요 (약 1.5~3초)"
                                        CutoutMode.ULTRA -> "머리카락·복잡한 배경까지 초정밀 오리기 (약 109MB · RAM 8GB+ 권장)"
                                        CutoutMode.SPEED -> "기다리거나 멈춤 없이 빠르게 바로 붙여요 (구글 Subject 엔진)"
                                    },
                                    fontSize = 10.5.sp,
                                    color = AppColors.InkSecondary
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "종이 스티커 흰 테두리",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AppColors.InkPrimary
                                        )
                                        Text(
                                            text = "누끼 외곽에 둥근 크림화이트 컷라인 추가",
                                            fontSize = 10.5.sp,
                                            color = AppColors.InkSecondary
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (state.stickerBorderEnabled) AppColors.Terracotta else AppColors.MutedSurface,
                                        modifier = Modifier.clickable { onToggleStickerBorder() }
                                    ) {
                                        Text(
                                            text = if (state.stickerBorderEnabled) "ON" else "OFF",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (state.stickerBorderEnabled) Color.White else AppColors.InkSecondary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "런웨이 셔터음",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AppColors.InkPrimary
                                        )
                                        Text(
                                            text = "런웨이 코디 전환 시 잔잔한 카메라 셔터음 재생",
                                            fontSize = 10.5.sp,
                                            color = AppColors.InkSecondary
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (state.runwayShutterSoundEnabled) AppColors.Terracotta else AppColors.MutedSurface,
                                        modifier = Modifier.clickable { onToggleRunwayShutterSound() }
                                    ) {
                                        Text(
                                            text = if (state.runwayShutterSoundEnabled) "ON" else "OFF",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (state.runwayShutterSoundEnabled) Color.White else AppColors.InkSecondary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                        )
                                    }
                                }

                                if (state.cutoutMode == CutoutMode.QUALITY || state.cutoutMode == CutoutMode.ULTRA) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (state.cutoutMode == CutoutMode.ULTRA) {
                                                    "초정밀 BiRefNet 엔진 (약 109MB)"
                                                } else {
                                                    "품질누끼 AI 엔진 (약 42MB)"
                                                },
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = AppColors.InkPrimary
                                            )
                                            Text(
                                                text = when {
                                                    state.cutoutModelProgress != null ->
                                                        "내려받는 중… ${(state.cutoutModelProgress * 100).roundToInt()}%"
                                                    state.isCutoutModelReady -> "기기 저장 완료 · 바로 사용 가능"
                                                    else -> "최초 1회 다운로드 후 오프라인 실행"
                                                },
                                                fontSize = 10.5.sp,
                                                color = if (state.isCutoutModelReady) AppColors.Terracotta else AppColors.InkSecondary
                                            )
                                        }
                                        if (!state.isCutoutModelReady && state.cutoutModelProgress == null) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = AppColors.AccentSoft,
                                                border = BorderStroke(1.dp, AppColors.BorderHairline),
                                                modifier = Modifier.clickable { onPreDownloadCutoutModel() }
                                            ) {
                                                Text(
                                                    text = "미리 받기",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = AppColors.Terracotta,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                        } else if (state.isCutoutModelReady) {
                                            Text(
                                                text = "준비됨 ✓",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = AppColors.Terracotta
                                            )
                                        }
                                    }
                                }

                                state.cutoutModelProgress?.let { prog ->
                                    LinearProgressIndicator(
                                        progress = { prog },
                                        color = AppColors.Terracotta,
                                        trackColor = AppColors.MutedSurface,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                state.cutoutModelError?.let { err ->
                                    Text(
                                        text = err,
                                        fontSize = 11.sp,
                                        color = AppColors.DangerRed
                                    )
                                }
                            }
                        }

                        when (val u = state.updateState) {
                            UpdateUiState.Idle -> {
                                Text(
                                    text = "새 버전이 올라오면 앱 안에서 바로 내려받아 설치할 수 있어요.",
                                    fontSize = 12.sp,
                                    color = AppColors.InkSecondary
                                )
                            }
                            UpdateUiState.Checking -> {
                                LinearProgressIndicator(
                                    color = AppColors.Terracotta,
                                    trackColor = AppColors.MutedSurface,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text("최신 버전을 확인하고 있어요…", fontSize = 12.sp, color = AppColors.InkSecondary)
                            }
                            UpdateUiState.UpToDate -> {
                                Text("지금 최신 버전(v${state.currentAppVersion})을 사용 중이에요.", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = AppColors.InkPrimary)
                            }
                            is UpdateUiState.Available -> {
                                val sizeMb = if (u.release.sizeBytes > 0) "%.1f MB".format(u.release.sizeBytes / (1024f * 1024f)) else ""
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = AppColors.CardBg,
                                    border = BorderStroke(1.dp, AppColors.BorderHairline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "새 버전 v${u.release.latestVersion} 출시 ${if (sizeMb.isNotEmpty()) "($sizeMb)" else ""}",
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AppColors.Terracotta
                                        )
                                        Text(
                                            text = u.release.releaseNotes,
                                            fontSize = 11.5.sp,
                                            color = AppColors.InkSecondary,
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            is UpdateUiState.Downloading -> {
                                val pct = (u.progress * 100).roundToInt()
                                LinearProgressIndicator(
                                    progress = { u.progress },
                                    color = AppColors.Terracotta,
                                    trackColor = AppColors.MutedSurface,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text("업데이트 파일 내려받는 중… ${pct}%", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AppColors.InkPrimary)
                            }
                            is UpdateUiState.ReadyToInstall -> {
                                Text("다운로드 완료! 설치 화면이 열리지 않으면 아래 설치 버튼을 눌러주세요.", fontSize = 12.sp, color = AppColors.InkPrimary)
                            }
                            is UpdateUiState.Error -> {
                                Text(u.message, fontSize = 12.sp, color = AppColors.DangerRed)
                            }
                        }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showUpdateSheet = false },
                                border = BorderStroke(1.dp, AppColors.BorderHairline),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("닫기", color = AppColors.InkPrimary)
                            }
                            val isDownloading = state.updateState is UpdateUiState.Downloading
                            val canInstall = state.updateState is UpdateUiState.Available || state.updateState is UpdateUiState.ReadyToInstall
                            Button(
                                onClick = {
                                    if (canInstall) onInstallUpdate() else onCheckUpdate()
                                },
                                enabled = !isDownloading && state.updateState !is UpdateUiState.Checking,
                                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Terracotta),
                                modifier = Modifier.weight(1.4f)
                            ) {
                                Text(
                                    text = when (state.updateState) {
                                        is UpdateUiState.Available -> "지금 업데이트 설치"
                                        is UpdateUiState.ReadyToInstall -> "설치 화면 다시 열기"
                                        is UpdateUiState.Downloading -> "받는 중…"
                                        UpdateUiState.Checking -> "확인 중…"
                                        else -> "업데이트 확인"
                                    },
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class DayCellParams(
    val day: Int,
    val isSunday: Boolean,
    val isSaturday: Boolean,
    val record: OutfitRecord?,
    val selectedWeatherInfo: LocationWeatherInfo?,
    val themeId: String,
    val uiColors: CalendarUiColors,
    val tiltState: State<Offset>,
    val isSelected: Boolean,
    val isJustLanded: Boolean,
    val isDraggingSource: Boolean,
    val isDropTarget: Boolean,
    val willSwap: Boolean,
    val isProcessingBgCutout: Boolean
)

@Composable
private fun CalendarDayCell(
    params: DayCellParams,
    onBoundsUpdated: (Rect) -> Unit,
    onTap: () -> Unit,
    onEmptyLongPress: () -> Unit,
    onDragStart: (Offset) -> Unit,
    onDragDelta: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val day = params.day
    val isSunday = params.isSunday
    val isSaturday = params.isSaturday
    val record = params.record
    val selectedWeatherInfo = params.selectedWeatherInfo
    val themeId = params.themeId
    val uiColors = params.uiColors
    val tiltState = params.tiltState
    val isSelected = params.isSelected
    val isJustLanded = params.isJustLanded
    val isDraggingSource = params.isDraggingSource
    val isDropTarget = params.isDropTarget
    val willSwap = params.willSwap
    val isProcessingBgCutout = params.isProcessingBgCutout
    var cellWindowTopLeft by remember { mutableStateOf(Offset.Zero) }
    val scale by animateFloatAsState(
        targetValue = if (isJustLanded) 1.09f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "cellLand"
    )
    val selectLift by animateFloatAsState(
        targetValue = if (isSelected) 1.035f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "cellLift"
    )
    val highlightWash = when {
        isDropTarget || isProcessingBgCutout -> uiColors.accentSoft.copy(alpha = 0.45f)
        isSelected -> uiColors.accentSoft.copy(alpha = 0.36f)
        else -> Color.Transparent
    }
    val cellShape = if (themeId == "pixel") RoundedCornerShape(6.dp) else RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = selectLift
                scaleY = selectLift
                if (isSelected) {
                    val tVal = tiltState.value
                    translationX = tVal.x * 2.2.dp.toPx()
                    translationY = tVal.y * 1.4.dp.toPx()
                }
            }
            .onGloballyPositioned { coords ->
                val b = coords.boundsInWindow()
                cellWindowTopLeft = Offset(b.left, b.top)
                onBoundsUpdated(b)
            }
            .then(
                if (record != null) {
                    Modifier
                        .clickable { onTap() }
                        .pointerInput(day, record) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { localOffset ->
                                    onDragStart(cellWindowTopLeft + localOffset)
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    onDragDelta(dragAmount)
                                },
                                onDragEnd = { onDragEnd() },
                                onDragCancel = { onDragCancel() }
                            )
                        }
                } else {
                    @OptIn(ExperimentalFoundationApi::class)
                    Modifier.combinedClickable(
                        onClick = onTap,
                        onLongClick = onEmptyLongPress
                    )
                }
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(cellShape)
                .background(highlightWash)
                .alpha(if (isDraggingSource) 0.35f else 1f)
                .padding(horizontal = 2.dp, vertical = 2.dp)
        ) {
            // Hand-lettered day numeral with zero square border/box
            Text(
                text = day.toString(),
                fontFamily = StorybookHandFont,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = when {
                    isSelected -> uiColors.accentPrimary
                    isSunday -> uiColors.sundayColor
                    isSaturday -> uiColors.saturdayColor
                    else -> uiColors.inkPrimary
                },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 3.dp, top = 0.dp)
            )

            if (record != null && !isProcessingBgCutout && !isDropTarget && record.weatherKey != null) {
                val cellWeatherIcon = rememberDrawableId(
                    when (record.weatherKey) {
                        "sun" -> "ic_weather_sun"
                        "cloud" -> "ic_weather_cloud"
                        "rain" -> "ic_weather_rain"
                        "snow" -> "ic_weather_snow"
                        else -> null
                    }
                )
                if (cellWeatherIcon != 0) {
                    Image(
                        painter = painterResource(cellWeatherIcon),
                        contentDescription = record.weatherLabel,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 2.dp, end = 2.dp)
                            .size(11.dp)
                    )
                }
            }

            if (isProcessingBgCutout) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_cutout_scissors),
                        contentDescription = "누끼 중",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(20.dp)
                    )
                    CircularProgressIndicator(
                        color = AppColors.Terracotta,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            if (isDropTarget) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = AppColors.Terracotta,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = if (willSwap) "바꾸기" else "이동",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }

            if (record != null) {
                // Soft painted ground shadow right under feet on the weekly runway line
                Canvas(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 1.dp)
                        .fillMaxWidth(0.60f)
                        .height(5.dp)
                ) {
                    drawOval(color = uiColors.inkPrimary.copy(alpha = 0.14f))
                }
                OutfitRecordVisual(
                    record = record,
                    contentDescription = "${day}일 코디",
                    contentScale = if (record.saveType == SaveType.CUTOUT) ContentScale.Fit else ContentScale.Crop,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 2.dp)
                        .fillMaxWidth(0.95f)
                        .fillMaxHeight((0.86f * scale).coerceIn(0.1f, 1.0f))
                )
            } else if (isSelected && selectedWeatherInfo?.tempC != null) {
                val selWeatherIcon = rememberDrawableId(
                    when (selectedWeatherInfo.weatherKey) {
                        "sun" -> "ic_weather_sun"
                        "cloud" -> "ic_weather_cloud"
                        "rain" -> "ic_weather_rain"
                        "snow" -> "ic_weather_snow"
                        else -> "ic_weather_sun"
                    }
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(top = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    if (selWeatherIcon != 0) {
                        Image(
                            painter = painterResource(selWeatherIcon),
                            contentDescription = selectedWeatherInfo.weatherLabel,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = "${selectedWeatherInfo.tempC}°",
                        fontFamily = StorybookHandFont,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = uiColors.inkSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

private data class ArtwallStageParams(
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
private fun SeasonalArtwallStage(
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

    val curXFrac = lerpFloat(meta.startXFrac, meta.endXFrac, t)
    val curYFrac = lerpFloat(meta.startYFrac, meta.endYFrac, t)
    val curScale = lerpFloat(meta.startScale, meta.endScale, t)

    val parallaxBaseShiftXPx = with(density) { (-(curXFrac - 0.5f) * 2.1f * meta.parallaxShiftDp).dp.toPx() }
    val parallaxBaseShiftYPx = with(density) { ((0.90f - curYFrac) * 1.4f * meta.parallaxShiftDp).dp.toPx() }
    val bgZoom = 1.07f + (meta.parallaxZoom - 1f) * t
    val rackBlurDp = lerpFloat(meta.rackFocusStartBlurDp, meta.rackFocusEndBlurDp, t)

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
        val targetWinAspect = lerpFloat(1.0f, 3f / 5f, params.expandProgress)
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
            val panoH = maxOf(maxHeight, maxWidth / panoAspect)
            val panoW = panoH * panoAspect
            val panoWPx = with(density) { panoW.toPx() }
            val panoHPx = with(density) { panoH.toPx() }
            val centerShiftY = 0f
            val baseScale = lerpFloat(1.00f, 1.04f, params.expandProgress)
            val maxLayerShiftPx = ((panoWPx * baseScale - winW) / 2f).coerceAtLeast(0f) * 0.88f
            val computePanBasePx: () -> Float = {
                val viewX = (tiltState.value.x + animPanXState.value).coerceIn(-1f, 1f)
                -viewX * (maxLayerShiftPx / 1.14f)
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
            val topFadeStop = lerpFloat(0.09f, 0.02f, params.expandProgress)
            val bottomFadeStart = lerpFloat(0.87f, 0.97f, params.expandProgress)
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
        val l4GrassDropPx = panoHPx * 0.18f * l4GrassDropFraction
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
