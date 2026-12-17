package com.entryway.runway.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.entryway.runway.data.DefaultRunwayBackdrops
import com.entryway.runway.data.MagazineEdition
import com.entryway.runway.data.RunwayLookItem
import com.entryway.runway.data.RunwayMode
import com.entryway.runway.data.RunwayPeriod
import com.entryway.runway.ui.MainUiState
import com.entryway.runway.ui.RunwayActions
import com.entryway.runway.ui.components.EditorialBackdropRenderer
import com.entryway.runway.ui.components.EditorialRunwayStage
import com.entryway.runway.ui.components.PaperDollStand
import com.entryway.runway.ui.components.rememberDrawableId
import com.entryway.runway.ui.theme.AppColors
import java.time.YearMonth

@Composable
fun RunwayScreen(
    state: MainUiState,
    actions: RunwayActions
) {
    val onSetRunwayMode = actions.onSetRunwayMode
    val onSelectEdition = actions.onSelectEdition
    val onSelectBackdrop = actions.onSelectBackdrop
    val onToggleAutoRotateBackdrop = actions.onToggleAutoRotateBackdrop
    val onPickCustomBackdrop = actions.onPickCustomBackdrop
    val onSetBackdropBlur = actions.onSetBackdropBlur
    val onSetPeriod = actions.onSetPeriod
    val onToggleBeforeAfterMonochrome = actions.onToggleBeforeAfterMonochrome
    val onJumpToCalendarDate = actions.onJumpToCalendarDate
    val onInspectLookbookItem = actions.onInspectLookbookItem
    val onDismissLookbookInspect = actions.onDismissLookbookInspect
    val onSaveLookCoverPoster = actions.onSaveLookCoverPoster
    val onSavePoster = actions.onSavePoster
    val onRefreshWeatherMetadata = actions.onRefreshWeatherMetadata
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
            // ZONE 1: Compact Header (2 Main Tabs)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.BgPaper)
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "런웨이",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.InkPrimary,
                    maxLines = 1,
                    softWrap = false
                )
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
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = AppColors.BorderHairline)

            // ZONE 1B: Slim Sub-Tab Bar (Only for Growth mode, OUTSIDE the photo canvas)
            if (state.runwayMode == RunwayMode.GROWTH && allLooks.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .background(AppColors.BgPaper)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GrowthCompareMode.entries.forEach { m ->
                        val active = growthCompareMode == m
                        val iconId = rememberDrawableId(
                            when (m) {
                                GrowthCompareMode.CURTAIN -> "ic_runway_curtain"
                                GrowthCompareMode.RULER -> "ic_runway_ruler"
                                GrowthCompareMode.TIMELAPSE -> "ic_weather_sun"
                            }
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable { growthCompareMode = m },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (iconId != 0 && m != GrowthCompareMode.TIMELAPSE) {
                                    Image(
                                        painter = painterResource(iconId),
                                        contentDescription = null,
                                        colorFilter = if (active) ColorFilter.tint(AppColors.Terracotta) else ColorFilter.tint(AppColors.InkSecondary),
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Text(
                                    text = m.label,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) AppColors.InkPrimary else AppColors.InkSecondary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            if (active) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth(0.55f)
                                        .height(2.dp)
                                        .background(AppColors.Terracotta, RoundedCornerShape(999.dp))
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = AppColors.BorderHairline)
            }

            // ZONE 2: Unobstructed Pure Stage
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, AppColors.BorderHairline, RoundedCornerShape(16.dp))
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
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        } else {
                            when (growthCompareMode) {
                                GrowthCompareMode.CURTAIN -> {
                                    if (allLooks.size < 2) {
                                        Box(
                                            modifier = Modifier.fillMaxSize().padding(bottom = 16.dp),
                                            contentAlignment = Alignment.BottomCenter
                                        ) {
                                            val sole = allLooks.first()
                                            PaperDollStand(
                                                record = sole.record,
                                                landingKey = "${sole.yearMonth}_${sole.record.day}",
                                                modifier = Modifier.fillMaxHeight(0.82f)
                                            )
                                        }
                                    } else {
                                        BeforeAfterCurtainStage(
                                            looks = allLooks,
                                            monochromeBefore = state.runwayBeforeAfterMonochrome,
                                            onJumpToCalendarDate = onJumpToCalendarDate,
                                            modifier = Modifier.fillMaxSize()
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
                                            .padding(horizontal = 8.dp, vertical = 10.dp)
                                    )
                                }
                                GrowthCompareMode.TIMELAPSE -> {
                                    GrowthFilmTimelapseStage(
                                        looks = allLooks,
                                        onJumpToCalendarDate = onJumpToCalendarDate,
                                        modifier = Modifier.fillMaxSize()
                                    )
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
            }

            // ZONE 3: Sleek Archival Footer Toolbar (Uniform height, outside photo stage)
            HorizontalDivider(color = AppColors.BorderHairline)
            val canSave = showItems.isNotEmpty() || (state.runwayMode == RunwayMode.GROWTH && allLooks.isNotEmpty())
            val saveIconId = rememberDrawableId("ic_runway_save")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .background(AppColors.BgPaper)
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = AppColors.CardBg,
                        border = BorderStroke(1.dp, AppColors.BorderHairline),
                        modifier = Modifier
                            .height(34.dp)
                            .widthIn(max = 148.dp)
                            .clickable {
                                activeSheet = if (activeSheet == RunwaySheet.EDITION_BACKDROP) RunwaySheet.NONE else RunwaySheet.EDITION_BACKDROP
                            }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Text(
                                text = "${activeEdition.name} · ${if (state.runwayAutoRotateBackdrop) "5종" else selectedBackdrop.label}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AppColors.InkPrimary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = AppColors.CardBg,
                        border = BorderStroke(1.dp, AppColors.BorderHairline),
                        modifier = Modifier
                            .height(34.dp)
                            .clickable {
                                activeSheet = if (activeSheet == RunwaySheet.DIRECTION) RunwaySheet.NONE else RunwaySheet.DIRECTION
                            }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Text(
                                text = "연출",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AppColors.InkPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (canSave) AppColors.Terracotta else Color(0xFFD5CFC6),
                    modifier = Modifier
                        .height(34.dp)
                        .clickable(enabled = canSave) { onSavePoster() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp),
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
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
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
                    .padding(horizontal = 14.dp, vertical = 62.dp)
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

        // Lookbook Full-Screen Magazine Cover Modal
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
                        ) { /* consume tap */ },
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
                                .height(42.dp)
                                .clickable {
                                    onJumpToCalendarDate(inspected.yearMonth, inspected.record.day)
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${inspected.yearMonth.monthValue}월 ${inspected.record.day}일 달력",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.InkPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AppColors.Terracotta,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clickable { onSaveLookCoverPoster(inspected) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "이 화보 저장",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .width(62.dp)
                                .height(42.dp)
                                .clickable { onDismissLookbookInspect() }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "닫기",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
