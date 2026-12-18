package com.entryway.runway.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.entryway.runway.R
import com.entryway.runway.data.StageViewMode
import com.entryway.runway.data.WeatherType
import com.entryway.runway.media.CutoutMode
import com.entryway.runway.media.LocationWeatherInfo
import com.entryway.runway.ui.CalendarActions
import com.entryway.runway.ui.MainUiState
import com.entryway.runway.ui.UpdateUiState
import com.entryway.runway.ui.components.CutoutScanningOverlay
import com.entryway.runway.ui.components.OutfitRecordVisual
import com.entryway.runway.ui.components.randomCutoutCaptions
import com.entryway.runway.ui.components.rememberDrawableId
import com.entryway.runway.ui.components.rememberTiltParallax
import com.entryway.runway.ui.theme.AppColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

@Composable
fun CalendarScreen(
    state: MainUiState,
    actions: CalendarActions
) {
    val onStepSeason = actions.onStepSeason
    val onSelectYearMonth = actions.onSelectYearMonth
    val onCycleWeather = actions.onCycleWeather
    val onSetStageMode = actions.onSetStageMode
    val onSelectDay = actions.onSelectDay
    val onRequestDeleteDay = actions.onRequestDeleteDay
    val onConfirmDelete = actions.onConfirmDelete
    val onDismissDelete = actions.onDismissDelete
    val onMoveOrSwapDay = actions.onMoveOrSwapDay
    val onDeleteViaDropZone = actions.onDeleteViaDropZone
    val onUndo = actions.onUndo
    val onCheckUpdate = actions.onCheckUpdate
    val onInstallUpdate = actions.onInstallUpdate
    val onCancelUpdateDownload = actions.onCancelUpdateDownload
    val onToggleStickerBorder = actions.onToggleStickerBorder
    val onToggleRunwayShutterSound = actions.onToggleRunwayShutterSound
    val onSetCutoutMode = actions.onSetCutoutMode
    val onPreDownloadCutoutModel = actions.onPreDownloadCutoutModel
    val onImportPhotoForDate = actions.onImportPhotoForDate
    val onOpenCameraForDate = actions.onOpenCameraForDate
    val onConfirmBgCutoutOriginal = actions.onConfirmBgCutoutOriginal
    val onDismissBgCutoutFailure = actions.onDismissBgCutoutFailure
    val onRefineDayCutout = actions.onRefineDayCutout
    val onOpenBrushEditor = actions.onOpenBrushEditor
    val onMinimizeBgCutout = actions.onMinimizeBgCutout
    val onRefreshCalendarWeather = actions.onRefreshCalendarWeather
    val onToggleStageCutoutStyle = actions.onToggleStageCutoutStyle
    val onShareMonthlyPoster = actions.onShareMonthlyPoster
    val onExportStageSnapshot = actions.onExportStageSnapshot
    val onSetCalendarBgMode = actions.onSetCalendarBgMode
    val onSelectCalendarTheme = actions.onSelectCalendarTheme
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

        state.pendingDeleteDay?.let { delDay ->
            CalendarDeleteConfirmDialog(
                monthNum = season.monthNum,
                delDay = delDay,
                onConfirmDelete = onConfirmDelete,
                onDismissDelete = onDismissDelete
            )
        }

        actionMenuDay?.let { menuDay ->
            CalendarDayActionOverlay(
                yearMonth = season.yearMonth,
                menuDay = menuDay,
                existingRecord = records[menuDay],
                onPickGalleryPhoto = { targetDate ->
                    pendingPickDate = targetDate
                    datePhotoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onOpenCameraForDate = onOpenCameraForDate,
                onOpenBrushEditor = onOpenBrushEditor,
                onRequestDeleteDay = onRequestDeleteDay,
                onDismiss = { actionMenuDay = null }
            )
        }

        state.bgCutoutFailedDate?.let { failDate ->
            CalendarBgCutoutFailedDialog(
                failDate = failDate,
                errorMessage = state.bgCutoutErrorMessage,
                onConfirmBgCutoutOriginal = onConfirmBgCutoutOriginal,
                onDismissBgCutoutFailure = onDismissBgCutoutFailure
            )
        }

        if (showMonthPicker) {
            CalendarMonthPickerOverlay(
                currentYearMonth = season.yearMonth,
                onSelectYearMonth = onSelectYearMonth,
                onDismiss = { showMonthPicker = false }
            )
        }

        if (showUpdateSheet) {
            CalendarSettingsSheet(
                state = state,
                onSetCalendarBgMode = onSetCalendarBgMode,
                onSelectCalendarTheme = onSelectCalendarTheme,
                onSetCutoutMode = onSetCutoutMode,
                onToggleStickerBorder = onToggleStickerBorder,
                onToggleRunwayShutterSound = onToggleRunwayShutterSound,
                onPreDownloadCutoutModel = onPreDownloadCutoutModel,
                onCheckUpdate = onCheckUpdate,
                onInstallUpdate = onInstallUpdate,
                onCancelUpdateDownload = onCancelUpdateDownload,
                onDismiss = { showUpdateSheet = false }
            )
        }
    }
}
