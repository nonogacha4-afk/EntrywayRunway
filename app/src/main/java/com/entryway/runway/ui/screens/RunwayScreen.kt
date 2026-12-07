package com.entryway.runway.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed as rowItemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.entryway.runway.data.BackdropVisual
import com.entryway.runway.data.DefaultRunwayBackdrops
import com.entryway.runway.data.MagazineEdition
import com.entryway.runway.data.OutfitRecord
import com.entryway.runway.data.RunwayLookItem
import com.entryway.runway.data.RunwayMode
import com.entryway.runway.data.RunwayPeriod
import com.entryway.runway.data.SaveType
import com.entryway.runway.ui.MainUiState
import com.entryway.runway.ui.components.EditorialBackdropRenderer
import com.entryway.runway.ui.components.EditorialRunwayStage
import com.entryway.runway.ui.components.OutfitRecordVisual
import com.entryway.runway.ui.components.PaperDollStand
import com.entryway.runway.ui.components.rememberDrawableId
import com.entryway.runway.ui.theme.AppColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class RunwaySheet {
    NONE,
    EDITION_BACKDROP,
    DIRECTION
}

private enum class GrowthCompareMode(val label: String) {
    CURTAIN("비포 & 애프터"),
    RULER("키 눈금자"),
    TIMELAPSE("성장 필름")
}

private enum class CurtainPickTarget {
    NONE,
    BEFORE,
    NOW
}

@Composable
fun RunwayScreen(
    state: MainUiState,
    onSetRunwayMode: (RunwayMode) -> Unit,
    onSelectEdition: (MagazineEdition) -> Unit,
    onSelectBackdrop: (String) -> Unit,
    onToggleAutoRotateBackdrop: () -> Unit,
    onPickCustomBackdrop: (Uri) -> Unit,
    onSetBackdropBlur: (Float) -> Unit,
    onSetPeriod: (RunwayPeriod) -> Unit,
    onToggleBeforeAfterMonochrome: () -> Unit,
    onJumpToCalendarDate: (YearMonth, Int) -> Unit,
    onInspectLookbookItem: (RunwayLookItem) -> Unit,
    onDismissLookbookInspect: () -> Unit,
    onSaveLookCoverPoster: (RunwayLookItem) -> Unit,
    onSavePoster: () -> Unit,
    onRefreshWeatherMetadata: () -> Unit
) {
    val context = LocalContext.current
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickCustomBackdrop(uri)
    }
    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onRefreshWeatherMetadata()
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

    var activeSheet by remember { mutableStateOf(RunwaySheet.NONE) }
    var growthCompareMode by remember { mutableStateOf(GrowthCompareMode.CURTAIN) }

    val showItems = state.runwayShowItems()
    val allLooks = state.allChronologicalLooks()
    val activeEdition = state.runwayEdition

    val editionBackdrops = remember(activeEdition) {
        DefaultRunwayBackdrops.filter { it.edition == activeEdition || it.id == "custom" }
    }
    val selectedBackdrop = DefaultRunwayBackdrops.find { it.id == state.runwayBackdropId }
        ?: DefaultRunwayBackdrops.first { it.edition == activeEdition }

    val growthBackdropId = when {
        state.runwayBackdropId == "custom" -> "custom"
        state.runwayAutoRotateBackdrop -> activeEdition.backdropIds.first()
        else -> state.runwayBackdropId
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.BgPaper)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header: Strictly 2 Modes (성장 기록 | 룩북 보드)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.BgPaper)
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("런웨이", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = AppColors.InkPrimary)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = AppColors.MutedSurface,
                    border = BorderStroke(1.dp, AppColors.BorderHairline)
                ) {
                    Row(modifier = Modifier.padding(2.dp)) {
                        RunwayMode.entries.forEach { mode ->
                            val active = state.runwayMode == mode
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (active) AppColors.Terracotta else Color.Transparent,
                                modifier = Modifier.clickable {
                                    activeSheet = RunwaySheet.NONE
                                    onSetRunwayMode(mode)
                                }
                            ) {
                                Text(
                                    text = mode.label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Color.White else AppColors.InkSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = AppColors.BorderHairline)

            // Main Stage
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.dp, AppColors.BorderHairline, RoundedCornerShape(18.dp))
            ) {
                when (state.runwayMode) {
                    RunwayMode.GROWTH -> {
                        val bgMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && state.runwayBackdropBlurDp > 0.2f) {
                            Modifier.fillMaxSize().blur(state.runwayBackdropBlurDp.dp)
                        } else Modifier.fillMaxSize()

                        EditorialBackdropRenderer(
                            backdropId = growthBackdropId,
                            customBackdropUri = state.customBackdropUri,
                            modifier = bgMod
                        )

                        if (allLooks.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, AppColors.BorderHairline),
                                modifier = Modifier.align(Alignment.Center)
                            ) {
                                Text(
                                    text = "등원룩이 저장되면 성장 기록 무대에 등장해요",
                                    fontSize = 11.5.sp,
                                    color = AppColors.InkSecondary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        } else {
                            when (growthCompareMode) {
                                GrowthCompareMode.CURTAIN -> {
                                    if (allLooks.size < 2) {
                                        Box(
                                            modifier = Modifier.fillMaxSize().padding(bottom = 58.dp),
                                            contentAlignment = Alignment.BottomCenter
                                        ) {
                                            val sole = allLooks.first()
                                            PaperDollStand(
                                                record = sole.record,
                                                landingKey = "${sole.yearMonth}_${sole.record.day}",
                                                modifier = Modifier.fillMaxHeight(0.75f)
                                            )
                                        }
                                    } else {
                                        BeforeAfterCurtainStage(
                                            looks = allLooks,
                                            monochromeBefore = state.runwayBeforeAfterMonochrome,
                                            onJumpToCalendarDate = onJumpToCalendarDate,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(top = 46.dp, bottom = 54.dp)
                                        )
                                    }
                                }
                                GrowthCompareMode.RULER -> {
                                    val rulerLooks = if (allLooks.size <= 5) allLooks else {
                                        val last = allLooks.lastIndex
                                        (0..4).map { i -> allLooks[(i * last) / 4] }.distinct()
                                    }
                                    GrowthHeightRulerStage(
                                        looks = rulerLooks,
                                        onJumpToCalendarDate = onJumpToCalendarDate,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(start = 10.dp, end = 10.dp, top = 48.dp, bottom = 56.dp)
                                    )
                                }
                                GrowthCompareMode.TIMELAPSE -> {
                                    GrowthFilmTimelapseStage(
                                        looks = allLooks,
                                        onJumpToCalendarDate = onJumpToCalendarDate,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(top = 48.dp, bottom = 56.dp)
                                    )
                                }
                            }

                            // Growth Mode Selector Pill (3 high-craft views with custom editorial icons)
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.94f),
                                border = BorderStroke(1.dp, AppColors.BorderHairline),
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 10.dp)
                            ) {
                                Row(modifier = Modifier.padding(2.dp), verticalAlignment = Alignment.CenterVertically) {
                                    GrowthCompareMode.entries.forEach { m ->
                                        val active = growthCompareMode == m
                                        val iconName = when (m) {
                                            GrowthCompareMode.CURTAIN -> "ic_runway_curtain"
                                            GrowthCompareMode.RULER -> "ic_runway_ruler"
                                            GrowthCompareMode.TIMELAPSE -> "ic_weather_sun"
                                        }
                                        val iconId = rememberDrawableId(iconName)
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (active) AppColors.InkPrimary else Color.Transparent,
                                            modifier = Modifier.clickable { growthCompareMode = m }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (iconId != 0 && m != GrowthCompareMode.TIMELAPSE) {
                                                    Image(
                                                        painter = painterResource(iconId),
                                                        contentDescription = null,
                                                        colorFilter = if (active) ColorFilter.tint(Color.White) else null,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                }
                                                Text(
                                                    text = m.label,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (active) Color.White else AppColors.InkSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    RunwayMode.LOOKBOOK -> {
                        LookbookContactSheetStage(
                            items = showItems,
                            edition = activeEdition,
                            periodLabel = state.runwayPeriod.label,
                            customBackdropUri = state.customBackdropUri,
                            onInspectItem = onInspectLookbookItem,
                            onJumpToCalendarDate = onJumpToCalendarDate,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // Bottom Floating Dock inside Stage
                val canSave = showItems.isNotEmpty() || (state.runwayMode == RunwayMode.GROWTH && allLooks.isNotEmpty())
                val saveIconId = rememberDrawableId("ic_runway_save")
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, AppColors.BorderHairline),
                            modifier = Modifier.clickable {
                                activeSheet = if (activeSheet == RunwaySheet.EDITION_BACKDROP) RunwaySheet.NONE else RunwaySheet.EDITION_BACKDROP
                            }
                        ) {
                            Text(
                                text = "${activeEdition.name} · ${if (state.runwayAutoRotateBackdrop) "5종" else selectedBackdrop.label}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.InkPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, AppColors.BorderHairline),
                            modifier = Modifier.clickable {
                                activeSheet = if (activeSheet == RunwaySheet.DIRECTION) RunwaySheet.NONE else RunwaySheet.DIRECTION
                            }
                        ) {
                            Text(
                                text = "연출",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.InkPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (canSave) AppColors.Terracotta else Color(0xFFD5CFC6),
                        modifier = Modifier.clickable(enabled = canSave) { onSavePoster() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (saveIconId != 0) {
                                Image(
                                    painter = painterResource(saveIconId),
                                    contentDescription = null,
                                    colorFilter = ColorFilter.tint(Color.White),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = "화보 저장",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Toast Feedback
        state.runwayToast?.let { msg ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AppColors.ToastBg,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 14.dp, vertical = 68.dp)
                    .fillMaxWidth()
            ) {
                Text(
                    text = msg,
                    color = AppColors.BgPaper,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        // Slide-up Scrim & Bottom Sheets
        if (activeSheet != RunwaySheet.NONE) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.30f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { activeSheet = RunwaySheet.NONE }
            )
        }

        AnimatedVisibility(
            visible = activeSheet == RunwaySheet.EDITION_BACKDROP,
            enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(260)) + fadeIn(tween(180)),
            exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(220)) + fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            EditionAndBackdropSheet(
                activeEdition = activeEdition,
                editionBackdrops = editionBackdrops,
                selectedBackdropId = state.runwayBackdropId,
                autoRotateBackdrop = state.runwayAutoRotateBackdrop,
                customBackdropUri = state.customBackdropUri,
                onSelectEdition = onSelectEdition,
                onToggleAutoRotate = onToggleAutoRotateBackdrop,
                onSelectBackdrop = { id ->
                    if (id == "custom") {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    } else {
                        onSelectBackdrop(id)
                    }
                },
                onClose = { activeSheet = RunwaySheet.NONE }
            )
        }

        AnimatedVisibility(
            visible = activeSheet == RunwaySheet.DIRECTION,
            enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(260)) + fadeIn(tween(180)),
            exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(220)) + fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            DirectionSettingsSheet(
                period = state.runwayPeriod,
                monochromeBefore = state.runwayBeforeAfterMonochrome,
                blurDp = state.runwayBackdropBlurDp,
                onSelectPeriod = onSetPeriod,
                onToggleMonochromeBefore = onToggleBeforeAfterMonochrome,
                onSetBlur = onSetBackdropBlur,
                onClose = { activeSheet = RunwaySheet.NONE }
            )
        }

        // Lookbook Card Full-Screen Editorial Magazine Cover Inspect Modal
        state.runwayLookbookInspectItem?.let { inspected ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onDismissLookbookInspect() }
                    .padding(horizontal = 16.dp, vertical = 22.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { /* consume click */ },
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                    ) {
                        EditorialRunwayStage(
                            items = listOf(inspected),
                            activeIndex = 0,
                            edition = activeEdition,
                            transitionStyle = state.runwayTransition,
                            backdropBlurDp = state.runwayBackdropBlurDp,
                            selectedBackdropId = state.runwayBackdropId,
                            autoRotateBackdrop = state.runwayAutoRotateBackdrop,
                            customBackdropUri = state.customBackdropUri,
                            isPlaying = false,
                            shutterSoundEnabled = false,
                            onTapStage = {},
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clickable {
                                    onJumpToCalendarDate(inspected.yearMonth, inspected.record.day)
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${inspected.yearMonth.monthValue}월 ${inspected.record.day}일 달력 보기",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.InkPrimary
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AppColors.Terracotta,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clickable { onSaveLookCoverPoster(inspected) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "이 화보 저장",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .width(64.dp)
                                .height(44.dp)
                                .clickable { onDismissLookbookInspect() }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("닫기", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherMetaBadge(
    record: OutfitRecord,
    dateText: String,
    highlight: Boolean = false,
    onClick: () -> Unit
) {
    val weatherIconRes = rememberDrawableId(
        when (record.weatherKey) {
            "sun" -> "ic_weather_sun"
            "rain" -> "ic_weather_rain"
            "snow" -> "ic_weather_snow"
            "cloud" -> "ic_weather_cloud"
            else -> null
        }
    )
    val locIconRes = rememberDrawableId("ic_runway_location")

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (highlight) AppColors.Terracotta.copy(alpha = 0.94f) else Color.White.copy(alpha = 0.92f),
        border = if (highlight) null else BorderStroke(1.dp, AppColors.BorderHairline),
        modifier = Modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = dateText,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (highlight) Color.White else AppColors.InkPrimary
            )
            if (weatherIconRes != 0) {
                Image(
                    painter = painterResource(weatherIconRes),
                    contentDescription = record.weatherLabel,
                    colorFilter = if (highlight) ColorFilter.tint(Color.White) else null,
                    modifier = Modifier.size(11.dp)
                )
            }
            if (record.tempC != null) {
                Text(
                    text = "${record.tempC}°",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (highlight) Color.White.copy(alpha = 0.94f) else AppColors.InkSecondary
                )
            }
            if (!record.locationLabel.isNullOrBlank()) {
                if (locIconRes != 0) {
                    Image(
                        painter = painterResource(locIconRes),
                        contentDescription = null,
                        colorFilter = if (highlight) ColorFilter.tint(Color.White) else null,
                        modifier = Modifier.size(10.dp)
                    )
                }
                Text(
                    text = record.locationLabel,
                    fontSize = 9.5.sp,
                    color = if (highlight) Color.White.copy(alpha = 0.90f) else AppColors.InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun BeforeAfterCurtainStage(
    looks: List<RunwayLookItem>,
    monochromeBefore: Boolean,
    onJumpToCalendarDate: (YearMonth, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var beforeIdx by remember(looks.size) { mutableIntStateOf(0) }
    var afterIdx by remember(looks.size) { mutableIntStateOf(looks.lastIndex.coerceAtLeast(1)) }
    val safeBefore = beforeIdx.coerceIn(0, looks.lastIndex)
    val safeAfter = afterIdx.coerceIn(0, looks.lastIndex)
    val firstLook = looks[safeBefore]
    val latestLook = looks[safeAfter]

    var pickingTarget by remember { mutableStateOf(CurtainPickTarget.NONE) }
    var autoScan by remember { mutableStateOf(false) }
    var splitFrac by remember { mutableFloatStateOf(0.5f) }
    var lastHalfSide by remember { mutableIntStateOf(0) }
    val splitAnim = remember { Animatable(0.5f) }

    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val curtainIconId = rememberDrawableId("ic_runway_curtain")

    val bwMatrix = remember { ColorMatrix().apply { setToSaturation(0f) } }
    val bwFilter = remember { ColorFilter.colorMatrix(bwMatrix) }

    // Pre-decode both cutouts for smooth zero-flicker drag & B&W filter rendering
    val beforeBmp by produceState<ImageBitmap?>(initialValue = null, firstLook) {
        value = withContext(Dispatchers.IO) { decodeLookBitmap(firstLook.record) }
    }
    val afterBmp by produceState<ImageBitmap?>(initialValue = null, latestLook) {
        value = withContext(Dispatchers.IO) { decodeLookBitmap(latestLook.record) }
    }

    LaunchedEffect(autoScan) {
        if (autoScan) {
            splitAnim.snapTo(splitFrac)
            while (autoScan) {
                splitAnim.animateTo(0.14f, tween(2100, easing = FastOutSlowInEasing))
                splitFrac = splitAnim.value
                delay(220)
                splitAnim.animateTo(0.86f, tween(2100, easing = FastOutSlowInEasing))
                splitFrac = splitAnim.value
                delay(220)
            }
        }
    }
    if (autoScan) {
        splitFrac = splitAnim.value
    }

    val d1 = runCatching { firstLook.yearMonth.atDay(firstLook.record.day) }.getOrNull()
    val d2 = runCatching { latestLook.yearMonth.atDay(latestLook.record.day) }.getOrNull()
    val elapsedDays = if (d1 != null && d2 != null) abs(ChronoUnit.DAYS.between(d1, d2)) else 0L

    Column(modifier = modifier) {
        // Editorial Elapsed Days Counter + Auto Scan Control
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xFF1F1915).copy(alpha = 0.72f)
            ) {
                Text(
                    text = if (elapsedDays > 0) "+${elapsedDays} DAYS · 성장 기록" else "같은 날 비교",
                    fontFamily = FontFamily.Serif,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = Color(0xFFFFFBF4),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (autoScan) AppColors.Terracotta else Color.White.copy(alpha = 0.90f),
                border = if (autoScan) null else BorderStroke(1.dp, AppColors.BorderHairline),
                modifier = Modifier.clickable { autoScan = !autoScan }
            ) {
                Text(
                    text = if (autoScan) "자동 스캔 중" else "자동 스캔",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (autoScan) Color.White else AppColors.InkPrimary,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }

        // Curtain Compare Canvas
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { autoScan = false },
                        onHorizontalDrag = { _, dragAmount ->
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val next = (splitFrac + dragAmount / w).coerceIn(0.08f, 0.92f)
                            val side = if (next >= 0.5f) 1 else -1
                            if (lastHalfSide != 0 && side != lastHalfSide) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            lastHalfSide = side
                            splitFrac = next
                        }
                    )
                }
        ) {
            val totalW = maxWidth
            val splitXPx = with(density) { (totalW * splitFrac).toPx() }

            // Right / NOW Vivid Color Layer
            Box(
                modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 8.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                if (afterBmp != null) {
                    Image(
                        bitmap = afterBmp!!,
                        contentDescription = "현재 코디",
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.BottomCenter,
                        modifier = Modifier.fillMaxHeight(0.86f)
                    )
                } else {
                    OutfitRecordVisual(
                        record = latestLook.record,
                        contentDescription = "현재 코디",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxHeight(0.86f)
                    )
                }
            }

            // Left / BEFORE Monochrome Film -> Vivid Color Reveal Layer
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        clipRect(left = 0f, top = 0f, right = size.width * splitFrac, bottom = size.height) {
                            this@drawWithContent.drawContent()
                        }
                    }
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                if (beforeBmp != null) {
                    Image(
                        bitmap = beforeBmp!!,
                        contentDescription = "이전 코디",
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.BottomCenter,
                        colorFilter = if (monochromeBefore) bwFilter else null,
                        modifier = Modifier.fillMaxHeight(0.86f)
                    )
                } else {
                    OutfitRecordVisual(
                        record = firstLook.record,
                        contentDescription = "이전 코디",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxHeight(0.86f)
                    )
                }
            }

            // Vertical Curtain Line + Custom Editorial Icon Handle
            Box(
                modifier = Modifier
                    .offset { IntOffset(splitXPx.roundToInt(), 0) }
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(Color.White.copy(alpha = 0.94f))
            )
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 4.dp,
                border = BorderStroke(1.5.dp, AppColors.Terracotta),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset { IntOffset((splitXPx - with(density) { 17.dp.toPx() }).roundToInt(), 0) }
                    .size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (curtainIconId != 0) {
                        Image(
                            painter = painterResource(curtainIconId),
                            contentDescription = "좌우 비교",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Left & Right Date + Weather Badges (tap to pick compare date, or jump to calendar)
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp), horizontalAlignment = Alignment.Start) {
                    WeatherMetaBadge(
                        record = firstLook.record,
                        dateText = "BEFORE · ${firstLook.yearMonth.monthValue}.${"%02d".format(firstLook.record.day)}",
                        highlight = pickingTarget == CurtainPickTarget.BEFORE,
                        onClick = {
                            pickingTarget = if (pickingTarget == CurtainPickTarget.BEFORE) CurtainPickTarget.NONE else CurtainPickTarget.BEFORE
                        }
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF1F1915).copy(alpha = 0.65f),
                        modifier = Modifier.clickable { onJumpToCalendarDate(firstLook.yearMonth, firstLook.record.day) }
                    ) {
                        Text(
                            text = "달력 보기",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp), horizontalAlignment = Alignment.End) {
                    WeatherMetaBadge(
                        record = latestLook.record,
                        dateText = "NOW · ${latestLook.yearMonth.monthValue}.${"%02d".format(latestLook.record.day)}",
                        highlight = true,
                        onClick = {
                            pickingTarget = if (pickingTarget == CurtainPickTarget.NOW) CurtainPickTarget.NONE else CurtainPickTarget.NOW
                        }
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF1F1915).copy(alpha = 0.65f),
                        modifier = Modifier.clickable { onJumpToCalendarDate(latestLook.yearMonth, latestLook.record.day) }
                    ) {
                        Text(
                            text = "달력 보기",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Inline Date Picker Strip when user taps BEFORE or NOW badge
            androidx.compose.animation.AnimatedVisibility(
                visible = pickingTarget != CurtainPickTarget.NONE,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(150)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, AppColors.BorderHairline),
                    shadowElevation = 4.dp
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = if (pickingTarget == CurtainPickTarget.BEFORE) "비교할 과거 날짜 선택" else "비교할 최근 날짜 선택",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.InkPrimary
                            )
                            Text(
                                text = "닫기",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.Terracotta,
                                modifier = Modifier.clickable { pickingTarget = CurtainPickTarget.NONE }
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            rowItemsIndexed(looks) { idx, item ->
                                val selected = if (pickingTarget == CurtainPickTarget.BEFORE) idx == safeBefore else idx == safeAfter
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) AppColors.Terracotta else AppColors.MutedSurface,
                                    modifier = Modifier.clickable {
                                        if (pickingTarget == CurtainPickTarget.BEFORE) beforeIdx = idx else afterIdx = idx
                                        pickingTarget = CurtainPickTarget.NONE
                                    }
                                ) {
                                    Text(
                                        text = "${item.yearMonth.year % 100}.${item.yearMonth.monthValue}.${item.record.day}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White else AppColors.InkPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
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

@Composable
private fun GrowthHeightRulerStage(
    looks: List<RunwayLookItem>,
    onJumpToCalendarDate: (YearMonth, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val drawProgress = remember(looks.size) { Animatable(0f) }
    LaunchedEffect(looks.size) {
        drawProgress.snapTo(0f)
        drawProgress.animateTo(1f, tween(950, easing = FastOutSlowInEasing))
    }

    // Measure actual cutout top-of-head normalized ratio (0 = top, 1 = feet) from alpha channel
    val headTopFracs by produceState<List<Float>>(
        initialValue = List(looks.size) { 0.14f },
        looks
    ) {
        value = withContext(Dispatchers.IO) {
            looks.map { item -> measureCutoutHeadTopFrac(item.record) }
        }
    }

    Box(modifier = modifier) {
        // Architectural Pencil Height Ruler + Real Measured Growth Curve
        Canvas(modifier = Modifier.fillMaxSize()) {
            val p = drawProgress.value
            val axisX = size.width - 24.dp.toPx()
            val bottomY = size.height - 30.dp.toPx()
            val topY = 14.dp.toPx()
            val currentTop = bottomY - (bottomY - topY) * p

            drawLine(
                color = Color(0xFFFAF6F0).copy(alpha = 0.72f),
                start = Offset(axisX, bottomY),
                end = Offset(axisX, currentTop),
                strokeWidth = 1.4.dp.toPx()
            )
            val tickCount = 10
            for (i in 0..tickCount) {
                val frac = i.toFloat() / tickCount
                if (frac > p) break
                val y = bottomY - (bottomY - topY) * frac
                val major = i % 2 == 0
                val tickW = if (major) 13.dp.toPx() else 6.dp.toPx()
                drawLine(
                    color = Color(0xFFFAF6F0).copy(alpha = if (major) 0.78f else 0.45f),
                    start = Offset(axisX - tickW, y),
                    end = Offset(axisX, y),
                    strokeWidth = if (major) 1.3.dp.toPx() else 0.9.dp.toPx()
                )
                if (major && i > 0) {
                    drawLine(
                        color = Color(0xFFFAF6F0).copy(alpha = 0.14f),
                        start = Offset(14.dp.toPx(), y),
                        end = Offset(axisX - tickW - 6.dp.toPx(), y),
                        strokeWidth = 0.7.dp.toPx()
                    )
                }
            }

            // Connect actual head tops across stands
            if (looks.size >= 2 && p > 0.25f) {
                val standHeight = (size.height - 34.dp.toPx()) * 0.76f
                val standTopBase = size.height - 34.dp.toPx() - standHeight
                val colW = size.width / looks.size
                val points = looks.indices.map { i ->
                    val cx = colW * (i + 0.5f)
                    val headFrac = headTopFracs.getOrElse(i) { 0.14f }
                    val hy = standTopBase + standHeight * headFrac
                    Offset(cx, hy)
                }
                val curveProgress = ((p - 0.25f) / 0.75f).coerceIn(0f, 1f)
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                for (i in 0 until points.lastIndex) {
                    val segThreshold = i.toFloat() / points.lastIndex
                    val segEndThreshold = (i + 1).toFloat() / points.lastIndex
                    if (curveProgress <= segThreshold) break
                    val segT = ((curveProgress - segThreshold) / (segEndThreshold - segThreshold)).coerceIn(0f, 1f)
                    val a = points[i]
                    val b = points[i + 1]
                    val curB = Offset(a.x + (b.x - a.x) * segT, a.y + (b.y - a.y) * segT)
                    drawLine(
                        color = Color(0xFFC75B39).copy(alpha = 0.90f),
                        start = a,
                        end = curB,
                        strokeWidth = 2.dp.toPx(),
                        pathEffect = dashEffect
                    )
                }
                points.forEachIndexed { idx, pt ->
                    if (curveProgress >= idx.toFloat() / points.lastIndex.coerceAtLeast(1)) {
                        drawCircle(color = Color.White, radius = 4.dp.toPx(), center = pt)
                        drawCircle(color = Color(0xFFC75B39), radius = 2.6.dp.toPx(), center = pt)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.Bottom
        ) {
            looks.forEachIndexed { idx, item ->
                val isLast = idx == looks.lastIndex
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    PaperDollStand(
                        record = item.record,
                        landingKey = "${item.yearMonth}_${item.record.day}",
                        phaseOffset = idx * 1.2f,
                        modifier = Modifier.fillMaxHeight(0.76f)
                    )
                    Spacer(Modifier.height(4.dp))
                    WeatherMetaBadge(
                        record = item.record,
                        dateText = "${item.yearMonth.monthValue}.${item.record.day}",
                        highlight = isLast,
                        onClick = { onJumpToCalendarDate(item.yearMonth, item.record.day) }
                    )
                }
            }
        }
    }
}

@Composable
private fun GrowthFilmTimelapseStage(
    looks: List<RunwayLookItem>,
    onJumpToCalendarDate: (YearMonth, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val predecoded by produceState<List<Pair<RunwayLookItem, ImageBitmap?>>>(
        initialValue = emptyList(),
        looks
    ) {
        value = withContext(Dispatchers.IO) {
            looks.map { it to decodeLookBitmap(it.record) }
        }
    }

    var activeIdx by remember(looks.size) { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(true) }

    LaunchedEffect(looks.size, playing) {
        if (playing && looks.size > 1) {
            while (true) {
                delay(1650)
                activeIdx = (activeIdx + 1) % looks.size
            }
        }
    }

    val safeIdx = if (looks.isEmpty()) 0 else activeIdx % looks.size
    val currentLook = looks[safeIdx]
    val scalePulse by animateFloatAsState(
        targetValue = 0.94f + 0.06f * (safeIdx.toFloat() / looks.lastIndex.coerceAtLeast(1)),
        animationSpec = tween(1400, easing = FastOutSlowInEasing),
        label = "timelapse_growth_scale"
    )

    Box(modifier = modifier) {
        Crossfade(
            targetState = safeIdx,
            animationSpec = tween(720, easing = FastOutSlowInEasing),
            label = "growth_film_crossfade",
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 14.dp)
                .graphicsLayer {
                    scaleX = scalePulse
                    scaleY = scalePulse
                }
        ) { idx ->
            val pair = predecoded.getOrNull(idx)
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                val bmp = pair?.second
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = "성장 필름",
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.BottomCenter,
                        modifier = Modifier.fillMaxHeight(0.84f)
                    )
                } else {
                    OutfitRecordVisual(
                        record = looks[idx].record,
                        contentDescription = "성장 필름",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxHeight(0.84f)
                    )
                }
            }
        }

        // Bottom Controls + Clickable Date/Weather Caption
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            WeatherMetaBadge(
                record = currentLook.record,
                dateText = "${currentLook.yearMonth.year}.${currentLook.yearMonth.monthValue}.${currentLook.record.day}",
                highlight = true,
                onClick = { onJumpToCalendarDate(currentLook.yearMonth, currentLook.record.day) }
            )

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.White.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, AppColors.BorderHairline),
                modifier = Modifier.clickable { playing = !playing }
            ) {
                Text(
                    text = if (playing) "일시정지" else "필름 재생",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.InkPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun LookbookContactSheetStage(
    items: List<RunwayLookItem>,
    edition: MagazineEdition,
    periodLabel: String,
    customBackdropUri: String?,
    onInspectItem: (RunwayLookItem) -> Unit,
    onJumpToCalendarDate: (YearMonth, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(Color(0xFFF6F2EA))
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "${edition.masthead} CONTACT SHEET",
                    fontFamily = FontFamily.Serif,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = Color(0xFF2B241E)
                )
                Text(
                    text = "$periodLabel · ${items.size} LOOKS (사진 탭 = 잡지 표지 · 날짜 탭 = 달력 이동)",
                    fontSize = 10.sp,
                    color = AppColors.InkSecondary
                )
            }
        }
        HorizontalDivider(color = Color(0xFFE0D7CA))

        if (items.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("저장된 코디가 쌓이면 필름 밀착 인화처럼 모아볼 수 있어요", fontSize = 12.sp, color = AppColors.InkSecondary)
            }
        } else {
            val cols = if (items.size >= 7) 3 else 2
            val locIconId = rememberDrawableId("ic_runway_location")
            LazyVerticalGrid(
                columns = GridCells.Fixed(cols),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 54.dp)
            ) {
                itemsIndexed(items) { idx, item ->
                    val bdId = edition.backdropIds[idx % edition.backdropIds.size]
                    val wIconId = rememberDrawableId(
                        when (item.record.weatherKey) {
                            "sun" -> "ic_weather_sun"
                            "rain" -> "ic_weather_rain"
                            "snow" -> "ic_weather_snow"
                            "cloud" -> "ic_weather_cloud"
                            else -> null
                        }
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2DAD0)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.72f)
                            .clickable { onInspectItem(item) }
                    ) {
                        Column(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp)),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                EditorialBackdropRenderer(
                                    backdropId = bdId,
                                    customBackdropUri = customBackdropUri,
                                    modifier = Modifier.fillMaxSize()
                                )
                                OutfitRecordVisual(
                                    record = item.record,
                                    contentDescription = "룩 ${idx + 1}",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxHeight(0.88f).padding(bottom = 2.dp)
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = AppColors.MutedSurface,
                                    modifier = Modifier.clickable {
                                        onJumpToCalendarDate(item.yearMonth, item.record.day)
                                    }
                                ) {
                                    Text(
                                        text = "%02dA · %d.%02d".format(idx + 1, item.yearMonth.monthValue, item.record.day),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AppColors.Terracotta,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (wIconId != 0) {
                                        Image(
                                            painter = painterResource(wIconId),
                                            contentDescription = null,
                                            modifier = Modifier.size(10.dp)
                                        )
                                    }
                                    if (item.record.tempC != null) {
                                        Text(
                                            text = "${item.record.tempC}°",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AppColors.InkSecondary
                                        )
                                    }
                                }
                            }
                            if (!item.record.locationLabel.isNullOrBlank()) {
                                Row(
                                    modifier = Modifier.padding(top = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (locIconId != 0) {
                                        Image(
                                            painter = painterResource(locIconId),
                                            contentDescription = null,
                                            modifier = Modifier.size(9.dp)
                                        )
                                    }
                                    Text(
                                        text = item.record.locationLabel,
                                        fontSize = 8.5.sp,
                                        color = AppColors.InkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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

private fun decodeLookBitmap(rec: OutfitRecord): ImageBitmap? {
    val path = if (rec.saveType == SaveType.CUTOUT) rec.cutoutPath ?: rec.originalPath else rec.originalPath ?: rec.cutoutPath
    if (path.isNullOrBlank() || !File(path).exists()) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    val maxD = maxOf(bounds.outWidth, bounds.outHeight)
    var sample = 1
    while (maxD / sample > 1200) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
}

private fun measureCutoutHeadTopFrac(rec: OutfitRecord): Float {
    val path = rec.cutoutPath ?: return 0.14f
    if (!File(path).exists()) return 0.14f
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    val sample = (maxOf(bounds.outWidth, bounds.outHeight) / 256).coerceAtLeast(1)
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    val bmp = BitmapFactory.decodeFile(path, opts) ?: return 0.14f
    val w = bmp.width
    val h = bmp.height
    if (w <= 0 || h <= 0) return 0.14f
    val rowPixels = IntArray(w)
    for (y in 0 until h) {
        bmp.getPixels(rowPixels, 0, w, 0, y, w, 1)
        for (x in 0 until w step 2) {
            if ((rowPixels[x] ushr 24) > 36) {
                return (y.toFloat() / h).coerceIn(0.04f, 0.55f)
            }
        }
    }
    return 0.14f
}

@Composable
private fun EditionAndBackdropSheet(
    activeEdition: MagazineEdition,
    editionBackdrops: List<com.entryway.runway.data.RunwayBackdrop>,
    selectedBackdropId: String,
    autoRotateBackdrop: Boolean,
    customBackdropUri: String?,
    onSelectEdition: (MagazineEdition) -> Unit,
    onToggleAutoRotate: () -> Unit,
    onSelectBackdrop: (String) -> Unit,
    onClose: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = AppColors.BgPaper,
        shadowElevation = 14.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("매거진 에디션 & 전용 배경", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AppColors.InkPrimary)
                Text(
                    text = "완료",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.Terracotta,
                    modifier = Modifier.clickable { onClose() }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MagazineEdition.entries.forEach { ed ->
                    val active = ed == activeEdition
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) AppColors.AccentSoft else AppColors.CardBg,
                        border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) AppColors.Terracotta else AppColors.BorderHairline),
                        modifier = Modifier.weight(1f).clickable { onSelectEdition(ed) }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = ed.name,
                                fontFamily = FontFamily.Serif,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) AppColors.Terracotta else AppColors.InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when (ed) {
                                    MagazineEdition.VOGUE -> "파리·화보"
                                    MagazineEdition.POPEYE -> "도쿄·캐주얼"
                                    MagazineEdition.KINFOLK -> "노르딕·미니멀"
                                    MagazineEdition.FILM -> "35mm·아날로그"
                                },
                                fontSize = 9.sp,
                                color = AppColors.InkSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = AppColors.BorderHairline)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${activeEdition.name} 전용 배경 5종", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AppColors.InkPrimary)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (autoRotateBackdrop) AppColors.Terracotta else AppColors.MutedSurface,
                    border = if (autoRotateBackdrop) null else BorderStroke(1.dp, AppColors.BorderHairline),
                    modifier = Modifier.clickable { onToggleAutoRotate() }
                ) {
                    Text(
                        text = if (autoRotateBackdrop) "5종 자동 순환 ON" else "1장 고정",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (autoRotateBackdrop) Color.White else AppColors.InkSecondary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(editionBackdrops, key = { it.id }) { bd ->
                    val active = !autoRotateBackdrop && bd.id == selectedBackdropId
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) AppColors.AccentSoft else AppColors.CardBg,
                        border = BorderStroke(if (active) 1.6.dp else 1.dp, if (active) AppColors.Terracotta else AppColors.BorderHairline),
                        modifier = Modifier
                            .width(74.dp)
                            .clickable { onSelectBackdrop(bd.id) }
                    ) {
                        Column(
                            modifier = Modifier.padding(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                when (val vis = bd.visual) {
                                    is BackdropVisual.DrawableBg -> {
                                        val id = rememberDrawableId(vis.drawableName)
                                        if (id != 0) {
                                            Image(
                                                painter = painterResource(id),
                                                contentDescription = bd.label,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                    is BackdropVisual.CustomPhoto -> {
                                        if (!customBackdropUri.isNullOrBlank()) {
                                            AsyncImage(
                                                model = Uri.parse(customBackdropUri),
                                                contentDescription = bd.label,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier.fillMaxSize().background(AppColors.MutedSurface),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("+", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = AppColors.InkSecondary)
                                            }
                                        }
                                    }
                                    is BackdropVisual.StudioBg -> Unit
                                }
                            }
                            Text(
                                text = bd.label,
                                fontSize = 9.5.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (active) AppColors.Terracotta else AppColors.InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectionSettingsSheet(
    period: RunwayPeriod,
    monochromeBefore: Boolean,
    blurDp: Float,
    onSelectPeriod: (RunwayPeriod) -> Unit,
    onToggleMonochromeBefore: () -> Unit,
    onSetBlur: (Float) -> Unit,
    onClose: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = AppColors.BgPaper,
        shadowElevation = 14.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("광학 & 성장 연출", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AppColors.InkPrimary)
                Text(
                    text = "완료",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.Terracotta,
                    modifier = Modifier.clickable { onClose() }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("수록 기간 (룩북 보드)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AppColors.InkSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RunwayPeriod.entries.forEach { p ->
                        val active = p == period
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) AppColors.Terracotta else AppColors.CardBg,
                            border = BorderStroke(1.dp, if (active) AppColors.Terracotta else AppColors.BorderHairline),
                            modifier = Modifier.weight(1f).clickable { onSelectPeriod(p) }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                Text(
                                    text = p.label,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Color.White else AppColors.InkPrimary
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("과거 흑백 필름 -> 현재 컬러 리빌", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = AppColors.InkPrimary)
                    Text("비포 & 애프터 왼쪽 과거 모습을 흑백 필름 톤으로 비교", fontSize = 10.sp, color = AppColors.InkSecondary)
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (monochromeBefore) AppColors.Terracotta else AppColors.MutedSurface,
                    border = if (monochromeBefore) null else BorderStroke(1.dp, AppColors.BorderHairline),
                    modifier = Modifier.clickable { onToggleMonochromeBefore() }
                ) {
                    Text(
                        text = if (monochromeBefore) "ON" else "OFF",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (monochromeBefore) Color.White else AppColors.InkSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("배경 흐림 (아웃포커싱)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AppColors.InkSecondary)
                    Text(
                        text = if (blurDp < 0.3f) "선명" else "F%.1f 감성".format((5.6f - blurDp * 0.7f).coerceAtLeast(1.2f)),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.Terracotta
                    )
                }
                Slider(
                    value = blurDp,
                    onValueChange = onSetBlur,
                    valueRange = 0f..6f,
                    colors = SliderDefaults.colors(
                        thumbColor = AppColors.Terracotta,
                        activeTrackColor = AppColors.Terracotta
                    )
                )
            }
        }
    }
}
