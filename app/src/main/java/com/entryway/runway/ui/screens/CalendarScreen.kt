package com.entryway.runway.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.entryway.runway.R
import com.entryway.runway.data.CalendarThemePalette
import com.entryway.runway.data.CalendarThemeSpec
import com.entryway.runway.data.MotionCadence
import com.entryway.runway.data.OutfitRecord
import com.entryway.runway.data.SaveType
import com.entryway.runway.data.StageViewMode
import com.entryway.runway.data.WeatherType
import com.entryway.runway.media.CutoutMode
import com.entryway.runway.media.LocationWeatherInfo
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
    onToggleStageCutoutStyle: (Int) -> Unit = {}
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
    val tilt by rememberTiltParallax()
    val records = state.currentRecords
    var showMonthPicker by remember { mutableStateOf(false) }
    var showUpdateSheet by remember { mutableStateOf(false) }
    var actionMenuDay by remember { mutableStateOf<Int?>(null) }
    var pendingPickDate by remember { mutableStateOf<LocalDate?>(null) }

    val datePhotoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val targetDate = pendingPickDate
        pendingPickDate = null
        if (uri != null && targetDate != null) {
            onImportPhotoForDate(targetDate, uri)
        }
    }

    BackHandler(enabled = showMonthPicker || showUpdateSheet || actionMenuDay != null || state.pendingDeleteDay != null || state.bgCutoutFailedDate != null) {
        when {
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
        // Subtle sunlit watercolor wash + botanical accent synchronized with active theme
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(uiColors.sunbeamTint.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(size.width * 0.14f, size.height * 0.08f),
                    radius = size.width * 0.72f
                ),
                center = Offset(size.width * 0.14f, size.height * 0.08f),
                radius = size.width * 0.72f
            )
            val vine = Path().apply {
                moveTo(0f, size.height * 0.92f)
                quadraticTo(size.width * 0.18f, size.height * 0.87f, size.width * 0.30f, size.height * 0.96f)
            }
            drawPath(
                path = vine,
                color = uiColors.accentPrimary.copy(alpha = 0.09f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 4.dp)
        ) {
            // Top Entryway Artwall Stage (Composition-driven motion + synced frame)
            val selectedRec = records[state.selectedDay]
            val activeWeatherInfo = selectedRec?.takeIf { it.weatherKey != null }?.let {
                LocationWeatherInfo(it.locationLabel, it.weatherKey, it.weatherLabel, it.tempC)
            } ?: state.selectedDayWeather
            val resolvedWeatherKey = activeWeatherInfo?.weatherKey ?: when (state.weatherType) {
                WeatherType.RAIN -> "rain"
                WeatherType.SNOW -> "snow"
                WeatherType.CLEAR, WeatherType.BLOSSOM -> "sun"
            }
            SeasonalArtwallStage(
                seasonBgName = season.bgDrawableName,
                theme = theme,
                uiColors = uiColors,
                tilt = tilt,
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
                onCycleWeather = onCycleWeather,
                onSelectStageMode = onSetStageMode,
                onStageLongPress = { day -> actionMenuDay = day },
                onToggleStageCutoutStyle = onToggleStageCutoutStyle
            )

            // Month navigation & Settings button (clean row, zero clutter banner)
            val canStepPrev = season.yearMonth.isAfter(YearMonth.of(2026, 1))
            val canStepNext = season.yearMonth.isBefore(YearMonth.of(2030, 12))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = uiColors.cardBase,
                        border = BorderStroke(1.dp, uiColors.borderSubtle),
                        modifier = Modifier
                            .size(28.dp)
                            .alpha(if (canStepPrev) 1f else 0.35f)
                            .clickable(enabled = canStepPrev) { onStepSeason(-1) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "이전 달",
                                tint = uiColors.inkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Transparent,
                        modifier = Modifier.clickable { showMonthPicker = true }
                    ) {
                        Text(
                            text = "${season.monthLabel} ▾",
                            fontFamily = uiColors.titleFont,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = uiColors.inkPrimary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = uiColors.cardBase,
                        border = BorderStroke(1.dp, uiColors.borderSubtle),
                        modifier = Modifier
                            .size(28.dp)
                            .alpha(if (canStepNext) 1f else 0.35f)
                            .clickable(enabled = canStepNext) { onStepSeason(1) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "다음 달",
                                tint = uiColors.inkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                val hasNewUpdate = state.updateState is UpdateUiState.Available ||
                    state.updateState is UpdateUiState.ReadyToInstall
                Surface(
                    shape = CircleShape,
                    color = uiColors.cardBase,
                    border = BorderStroke(1.dp, uiColors.borderSubtle),
                    modifier = Modifier
                        .size(30.dp)
                        .clickable { showUpdateSheet = true }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_settings_gear),
                            contentDescription = "앱 정보 및 업데이트",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(20.dp)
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

            // Handcrafted Nano Banana 3 Artbook Calendar Board (Weekdays + 5/6-row Grid)
            val calBoardId = rememberDrawableId("cal_board_storybook")
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.5.dp, uiColors.stageFrame.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                    .background(uiColors.cardBase)
            ) {
                if (calBoardId != 0) {
                    Image(
                        painter = painterResource(id = calBoardId),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(uiColors.bgTop.copy(alpha = 0.24f))
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 9.dp, vertical = 9.dp)
                ) {
                    // Clean Planner Weekday Headers
                    val weekdays = listOf("일", "월", "화", "수", "목", "금", "토")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        weekdays.forEachIndexed { index, label ->
                            Text(
                                text = label,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                                color = when (index) {
                                    0 -> uiColors.sundayColor
                                    6 -> uiColors.saturdayColor
                                    else -> uiColors.inkSecondary
                                }
                            )
                        }
                    }

                    // Dynamic 5-or-6 row Calendar Grid on the real illustrated stationery page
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
                        val chosenSlots = buildList {
                            emptySlots.firstOrNull()?.let { add(it) }
                            emptySlots.lastOrNull { it !in this }?.let { add(it) }
                            if (emptySlots.size >= 4) {
                                emptySlots[emptySlots.size / 2].takeIf { it !in this }?.let { add(it) }
                            }
                        }
                        chosenSlots.mapIndexed { idx, slot ->
                            val pick = (season.monthNum + idx * 2 + (slot % 3)) % miniPropNames.size
                            slot to miniPropNames[pick]
                        }.toMap()
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        for (rowIdx in 0 until rowCount) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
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
                                                val propTiltDeg = if (slot % 2 == 0) -3.2f else 3.2f
                                                Image(
                                                    painter = painterResource(id = propId),
                                                    contentDescription = "현관 미니 소품",
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier
                                                        .fillMaxSize(0.84f)
                                                        .padding(bottom = 1.dp)
                                                        .graphicsLayer {
                                                            rotationZ = propTiltDeg
                                                            translationX = tilt.x * 2.5.dp.toPx()
                                                            translationY = tilt.y * 1.5.dp.toPx()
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
                                            day = day,
                                            isSunday = colIdx == 0,
                                            record = record,
                                            themeId = theme.id,
                                            uiColors = uiColors,
                                            tilt = tilt,
                                            isSelected = isSelected,
                                            isJustLanded = isJustLanded,
                                            isDraggingSource = isDraggingSource,
                                            isDropTarget = isDropTarget,
                                            willSwap = isDropTarget && record != null,
                                            isProcessingBgCutout = isProcessingBgCutout,
                                            onBoundsUpdated = { rect -> cellBounds[day] = rect },
                                            onTap = { onSelectDay(day) },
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
                                            color = AppColors.InkSecondary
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

@Composable
private fun CalendarDayCell(
    day: Int,
    isSunday: Boolean,
    record: OutfitRecord?,
    themeId: String,
    uiColors: CalendarUiColors,
    tilt: Offset,
    isSelected: Boolean,
    isJustLanded: Boolean,
    isDraggingSource: Boolean,
    isDropTarget: Boolean,
    willSwap: Boolean,
    isProcessingBgCutout: Boolean,
    onBoundsUpdated: (Rect) -> Unit,
    onTap: () -> Unit,
    onEmptyLongPress: () -> Unit,
    onDragStart: (Offset) -> Unit,
    onDragDelta: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var cellWindowTopLeft by remember { mutableStateOf(Offset.Zero) }
    val scale by animateFloatAsState(
        targetValue = if (isJustLanded) 1.1f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "cellLand"
    )
    val selectLift by animateFloatAsState(
        targetValue = if (isSelected) 1.045f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "cellLift"
    )
    val stickerTiltDeg = if (record != null && !isSelected && !isDraggingSource && themeId != "pixel") {
        ((day * 7) % 5 - 2) * 0.9f
    } else 0f

    val borderColor = when {
        isDropTarget || isSelected || isDraggingSource || isProcessingBgCutout -> uiColors.accentPrimary
        record != null -> uiColors.accentSoft.copy(alpha = 0.85f)
        else -> uiColors.borderSubtle.copy(alpha = 0.44f)
    }
    val bgColor = when {
        isDropTarget || isSelected || isProcessingBgCutout -> uiColors.cardSelected.copy(alpha = 0.96f)
        record != null -> uiColors.cardBase.copy(alpha = 0.94f)
        else -> uiColors.cardBase.copy(alpha = 0.56f)
    }
    val cellShape = if (themeId == "pixel") RoundedCornerShape(5.dp) else RoundedCornerShape(10.dp)
    val washiDrawableName = if (day % 2 == 0) "washi_tape_sage" else "washi_tape_plaid"
    val washiId = if (record != null) rememberDrawableId(washiDrawableName) else 0

    Box(
        modifier = modifier
            .graphicsLayer {
                rotationZ = stickerTiltDeg
                scaleX = selectLift
                scaleY = selectLift
                if (isSelected) {
                    translationX = tilt.x * 2.4.dp.toPx()
                    translationY = tilt.y * 1.5.dp.toPx()
                    shadowElevation = 5.dp.toPx()
                } else if (record != null) {
                    shadowElevation = 1.8.dp.toPx()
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
                .background(bgColor)
                .border(
                    width = if (isSelected || isDropTarget || isProcessingBgCutout) 1.7.dp else 0.85.dp,
                    color = borderColor,
                    shape = cellShape
                )
                .alpha(if (isDraggingSource) 0.35f else 1f)
                .padding(horizontal = 3.dp, vertical = 3.dp)
        ) {
            if (isSelected) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val sheenX = size.width * (0.5f + tilt.x * 0.35f)
                    drawLine(
                        color = Color.White.copy(alpha = 0.34f),
                        start = Offset(sheenX - 10f, 0f),
                        end = Offset(sheenX + 14f, size.height),
                        strokeWidth = 10.dp.toPx()
                    )
                }
            }

            // Crisp, planner-grade day numeral badge
            when {
                isSelected || isProcessingBgCutout -> {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = uiColors.accentPrimary,
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            text = day.toString(),
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 4.5.dp, vertical = 1.dp)
                        )
                    }
                }
                record != null -> {
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = uiColors.cardBase.copy(alpha = 0.90f),
                        border = BorderStroke(0.6.dp, uiColors.borderSubtle.copy(alpha = 0.48f)),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            text = day.toString(),
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSunday) uiColors.sundayColor else uiColors.inkPrimary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp)
                        )
                    }
                }
                else -> {
                    Text(
                        text = day.toString(),
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSunday) uiColors.sundayColor else uiColors.inkPrimary.copy(alpha = 0.78f),
                        modifier = Modifier.align(Alignment.TopStart).padding(start = 2.dp, top = 1.dp)
                    )
                }
            }
        if (record != null && !isProcessingBgCutout && !isDropTarget) {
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
                        .size(10.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 3.dp, end = 3.dp)
                        .size(4.5.dp)
                        .clip(CircleShape)
                        .background(uiColors.accentPrimary.copy(alpha = 0.78f))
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
            OutfitRecordVisual(
                record = record,
                contentDescription = "${day}일 코디",
                contentScale = if (record.saveType == SaveType.CUTOUT) ContentScale.Fit else ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(0.92f)
                    .fillMaxHeight(0.8f * scale)
            )
        }
        }
        if (washiId != 0) {
            val tapeAngle = if (day % 2 == 0) -3f else 3f
            Image(
                painter = painterResource(id = washiId),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-2).dp)
                    .width(24.dp)
                    .height(7.dp)
                    .graphicsLayer { rotationZ = tapeAngle }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SeasonalArtwallStage(
    seasonBgName: String,
    theme: CalendarThemeSpec,
    uiColors: CalendarUiColors,
    tilt: Offset,
    weather: WeatherType,
    weatherKey: String,
    stageMode: StageViewMode,
    selectedDay: Int,
    leadingEmpty: Int,
    records: Map<Int, OutfitRecord>,
    growthLineup: List<Pair<String, OutfitRecord>>,
    isStageCutoutStylized: Boolean,
    isStylizingStageCutout: Boolean,
    styledStageBitmap: Bitmap?,
    onCycleWeather: () -> Unit,
    onSelectStageMode: (StageViewMode) -> Unit,
    onStageLongPress: (Int) -> Unit,
    onToggleStageCutoutStyle: (Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val activeBgName = theme.drawableName ?: seasonBgName
    val bgRes = rememberDrawableId(activeBgName)
    val sortedKeys = remember(records) { records.keys.sorted() }
    val heroRecord = records[selectedDay]

    // Composition-metadata-driven choreography for single hero record
    var replayNonce by remember { mutableIntStateOf(0) }
    val meta = theme.composition
    val motionAnim = remember(theme.id) { Animatable(0f) }
    val shouldChoreograph = stageMode == StageViewMode.SINGLE && heroRecord != null

    LaunchedEffect(
        shouldChoreograph,
        selectedDay,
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

    val parallaxShiftXPx = with(density) { (-(curXFrac - 0.5f) * 2.1f * meta.parallaxShiftDp - tilt.x * 10f).dp.toPx() }
    val parallaxShiftYPx = with(density) { ((0.90f - curYFrac) * 1.4f * meta.parallaxShiftDp - tilt.y * 6f).dp.toPx() }
    val bgZoom = 1.09f + (meta.parallaxZoom - 1f) * t
    val rackBlurDp = lerpFloat(meta.rackFocusStartBlurDp, meta.rackFocusEndBlurDp, t)
    val fgFrameName = when (theme.id) {
        "ghibli", "gouache", "hanok", "clay", "doodle" -> "fg_storybook_frame"
        else -> "fg_editorial_frame"
    }
    val fgRes = rememberDrawableId(fgFrameName)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9.4f)
            .clip(RoundedCornerShape(18.dp))
            .border(2.dp, uiColors.stageFrame, RoundedCornerShape(18.dp))
            .background(uiColors.bgBottom)
            .combinedClickable(
                onClick = {
                    if (shouldChoreograph) {
                        onToggleStageCutoutStyle(bgRes)
                        replayNonce++
                    } else {
                        onCycleWeather()
                    }
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onStageLongPress(selectedDay)
                }
            )
    ) {
        if (bgRes != 0) {
            val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && rackBlurDp > 0.05f && shouldChoreograph) {
                Modifier.blur(rackBlurDp.dp)
            } else {
                Modifier
            }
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
                        translationX = parallaxShiftXPx
                        translationY = parallaxShiftYPx
                    }
            )
        }

        // Layer 1.5: Warm morning sunbeam tint synced with active theme
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(uiColors.sunbeamTint.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(120f, 60f),
                        radius = 750f
                    )
                )
        )

        // Layer 2 (Mid): Character Floor Stage behind foreground doorway/foliage
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 10.dp, end = 10.dp, top = 20.dp, bottom = 4.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            when (stageMode) {
                StageViewMode.SINGLE -> {
                    if (heroRecord != null) {
                        BoxWithConstraints(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            val stageWPx = with(density) { maxWidth.toPx() }
                            val stageHPx = with(density) { maxHeight.toPx() }
                            val dollTiltXPx = with(density) { (tilt.x * 4.0f).dp.toPx() }
                            val dollTiltYPx = with(density) { (tilt.y * 2.0f).dp.toPx() }
                            PaperDollStand(
                                record = heroRecord,
                                contentDescription = "오늘의 코디",
                                landingKey = "${selectedDay}_${heroRecord.cutoutPath ?: heroRecord.originalPath}_${theme.id}",
                                interactivePoke = true,
                                useEntranceDrop = false,
                                shadowColor = Color(meta.shadowColorArgb),
                                shadowOffsetXDp = meta.lightDirX * 8f * curScale - tilt.x * 5f,
                                shadowScale = curScale,
                                extraTiltDeg = stopMotionTilt,
                                overrideBitmap = if (isStageCutoutStylized) styledStageBitmap else null,
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onStageLongPress(selectedDay)
                                },
                                modifier = Modifier
                                    .fillMaxHeight(0.86f)
                                    .graphicsLayer {
                                        transformOrigin = TransformOrigin(0.5f, 1.0f)
                                        translationX = (curXFrac - 0.50f) * stageWPx + dollTiltXPx
                                        translationY = (curYFrac - 0.96f) * stageHPx + dollTiltYPx
                                        scaleX = curScale
                                        scaleY = curScale
                                    }
                            )
                        }
                    }
                }
                StageViewMode.GROUP -> {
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
                                        modifier = Modifier.weight(1f, fill = false).fillMaxHeight(0.76f)
                                    )
                                }
                            }
                        }
                    }
                }
                StageViewMode.GROWTH -> {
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
                                        modifier = Modifier.fillMaxHeight(0.76f)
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

        // Layer 3 (Near Foreground): Nano Banana 3 transparent doorframe/ivy/curtain vignette IN FRONT OF cutout!
        if (fgRes != 0) {
            Image(
                painter = painterResource(id = fgRes),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.09f
                        scaleY = 1.09f
                        translationX = tilt.x * 16.dp.toPx()
                        translationY = tilt.y * 9.dp.toPx()
                    }
            )
        }

        // Layer 4 (Atmosphere): Weather particles drifting across entire pop-up diorama
        WeatherParticleCanvas(
            weatherKey = weatherKey,
            weather = weather,
            sunbeamColor = uiColors.sunbeamTint,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = tilt.x * 19.dp.toPx()
                    translationY = tilt.y * 10.dp.toPx()
                }
        )

        // Layer 5: Minimal top-corner weather & mode icons
        StageWeatherThemeIcon(
            weatherKey = weatherKey,
            themeId = theme.id,
            accentColor = uiColors.accentPrimary,
            inkColor = uiColors.inkPrimary,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .size(28.dp)
                .semantics { contentDescription = "선택 날짜 날씨" }
                .clickable { onCycleWeather() }
        )

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = uiColors.cardBase.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, uiColors.borderSubtle),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
        ) {
            Row(
                modifier = Modifier.padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StageViewMode.entries.forEach { mode ->
                    val active = mode == stageMode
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
