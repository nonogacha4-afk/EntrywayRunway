package com.entryway.runway.ui.screens

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.entryway.runway.data.BackdropVisual
import com.entryway.runway.data.DefaultRunwayBackdrops
import com.entryway.runway.data.MagazineEdition
import com.entryway.runway.data.OutfitRecord
import com.entryway.runway.data.RunwayLookItem
import com.entryway.runway.data.RunwayMode
import com.entryway.runway.data.RunwayPeriod
import com.entryway.runway.data.RunwayTransitionStyle
import com.entryway.runway.ui.MainUiState
import com.entryway.runway.ui.components.EditorialBackdropRenderer
import com.entryway.runway.ui.components.EditorialRunwayStage
import com.entryway.runway.ui.components.OutfitRecordVisual
import com.entryway.runway.ui.components.PaperDollStand
import com.entryway.runway.ui.components.rememberDrawableId
import com.entryway.runway.ui.theme.AppColors
import kotlin.math.roundToInt

private enum class RunwaySheet {
    NONE,
    EDITION_BACKDROP,
    DIRECTION
}

private enum class GrowthCompareMode(val label: String) {
    RULER("키 눈금자"),
    CURTAIN("비포 & 애프터")
}

@Composable
fun RunwayScreen(
    state: MainUiState,
    onSetRunwayMode: (RunwayMode) -> Unit,
    onSelectEdition: (MagazineEdition) -> Unit,
    onSelectBackdrop: (String) -> Unit,
    onToggleAutoRotateBackdrop: () -> Unit,
    onPickCustomBackdrop: (Uri) -> Unit,
    onSetTransitionStyle: (RunwayTransitionStyle) -> Unit,
    onSetBackdropBlur: (Float) -> Unit,
    onSetPeriod: (RunwayPeriod) -> Unit,
    onTogglePlay: () -> Unit,
    onStepSlide: (Int) -> Unit,
    onJumpToSlide: (Int) -> Unit,
    onSavePoster: () -> Unit
) {
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickCustomBackdrop(uri)
    }

    var activeSheet by remember { mutableStateOf(RunwaySheet.NONE) }
    var hudVisible by remember { mutableStateOf(true) }
    var growthCompareMode by remember { mutableStateOf(GrowthCompareMode.RULER) }

    val showItems = state.runwayShowItems()
    val growthLineup = state.growthLineup()
    val safeIndex = if (showItems.isEmpty()) 0 else ((state.runwaySlideIdx % showItems.size) + showItems.size) % showItems.size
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
            // Compact Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.BgPaper)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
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
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Color.White else AppColors.InkSecondary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = AppColors.BorderHairline)

            // Immersive Full-Screen Editorial Stage (~82%+ of screen)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.dp, AppColors.BorderHairline, RoundedCornerShape(18.dp))
            ) {
                when (state.runwayMode) {
                    RunwayMode.SHOW -> {
                        EditorialRunwayStage(
                            items = showItems,
                            activeIndex = safeIndex,
                            edition = activeEdition,
                            transitionStyle = state.runwayTransition,
                            backdropBlurDp = state.runwayBackdropBlurDp,
                            selectedBackdropId = state.runwayBackdropId,
                            autoRotateBackdrop = state.runwayAutoRotateBackdrop,
                            customBackdropUri = state.customBackdropUri,
                            isPlaying = state.runwayPlaying,
                            shutterSoundEnabled = state.runwayShutterSoundEnabled,
                            onSwipeStep = onStepSlide,
                            onTapStage = { hudVisible = !hudVisible },
                            modifier = Modifier.fillMaxSize()
                        )

                        if (showItems.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, AppColors.BorderHairline),
                                modifier = Modifier.align(Alignment.Center)
                            ) {
                                Text(
                                    text = "저장된 코디가 아직 없어요 · 촬영하거나 채워보세요",
                                    fontSize = 11.5.sp,
                                    color = AppColors.InkSecondary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }

                        // Top Story Progress Bars (hidden when stage is tapped clean)
                        androidx.compose.animation.AnimatedVisibility(
                            visible = hudVisible && showItems.size > 1,
                            enter = fadeIn(tween(180)),
                            exit = fadeOut(tween(180)),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                showItems.forEachIndexed { idx, _ ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(2.5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    idx == safeIndex -> Color.White
                                                    idx < safeIndex -> Color.White.copy(alpha = 0.65f)
                                                    else -> Color.White.copy(alpha = 0.28f)
                                                }
                                            )
                                    )
                                }
                            }
                        }
                    }

                    RunwayMode.GROWTH -> {
                        val bgMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && state.runwayBackdropBlurDp > 0.2f) {
                            Modifier.fillMaxSize().blur(state.runwayBackdropBlurDp.dp)
                        } else Modifier.fillMaxSize()

                        EditorialBackdropRenderer(
                            backdropId = growthBackdropId,
                            customBackdropUri = state.customBackdropUri,
                            modifier = bgMod
                        )

                        if (growthLineup.isEmpty()) {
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
                            if (growthCompareMode == GrowthCompareMode.RULER || growthLineup.size < 2) {
                                GrowthHeightRulerStage(
                                    lineup = growthLineup,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(start = 10.dp, end = 10.dp, top = 46.dp, bottom = 58.dp)
                                )
                            } else {
                                BeforeAfterCurtainStage(
                                    firstItem = growthLineup.first(),
                                    latestItem = growthLineup.last(),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(top = 44.dp, bottom = 56.dp)
                                )
                            }

                            if (growthLineup.size >= 2) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.White.copy(alpha = 0.92f),
                                    border = BorderStroke(1.dp, AppColors.BorderHairline),
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(top = 10.dp)
                                ) {
                                    Row(modifier = Modifier.padding(2.dp)) {
                                        GrowthCompareMode.entries.forEach { m ->
                                            val active = growthCompareMode == m
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (active) AppColors.InkPrimary else Color.Transparent,
                                                modifier = Modifier.clickable { growthCompareMode = m }
                                            ) {
                                                Text(
                                                    text = m.label,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (active) Color.White else AppColors.InkSecondary,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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
                            onSelectItem = onJumpToSlide,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // Minimal Floating Bottom Dock inside Stage
                val showDock = hudVisible || state.runwayMode != RunwayMode.SHOW
                val canSave = showItems.isNotEmpty() || (state.runwayMode == RunwayMode.GROWTH && growthLineup.isNotEmpty())
                androidx.compose.animation.AnimatedVisibility(
                    visible = showDock,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(180)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (state.runwayMode == RunwayMode.SHOW && showItems.size > 1) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.White.copy(alpha = 0.94f),
                                    border = BorderStroke(1.dp, AppColors.BorderHairline),
                                    modifier = Modifier.clickable { onTogglePlay() }
                                ) {
                                    Text(
                                        text = if (state.runwayPlaying) "일시정지" else "재생",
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
                                Text(
                                    text = "화보 저장",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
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

        // Slide-up Scrim & Sheet Overlay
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
                transition = state.runwayTransition,
                blurDp = state.runwayBackdropBlurDp,
                onSelectPeriod = onSetPeriod,
                onSelectTransition = onSetTransitionStyle,
                onSetBlur = onSetBackdropBlur,
                onClose = { activeSheet = RunwaySheet.NONE }
            )
        }
    }
}

@Composable
private fun GrowthHeightRulerStage(
    lineup: List<Pair<String, OutfitRecord>>,
    modifier: Modifier = Modifier
) {
    val drawProgress = remember(lineup.size) { Animatable(0f) }
    LaunchedEffect(lineup.size) {
        drawProgress.snapTo(0f)
        drawProgress.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }

    Box(modifier = modifier) {
        // Animated pencil-style height measurement ruler drawn smoothly from floor up
        Canvas(modifier = Modifier.fillMaxSize()) {
            val p = drawProgress.value
            val axisX = size.width - 28.dp.toPx()
            val bottomY = size.height - 26.dp.toPx()
            val topY = 18.dp.toPx()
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
                val tickW = if (major) 14.dp.toPx() else 7.dp.toPx()
                drawLine(
                    color = Color(0xFFFAF6F0).copy(alpha = if (major) 0.78f else 0.45f),
                    start = Offset(axisX - tickW, y),
                    end = Offset(axisX, y),
                    strokeWidth = if (major) 1.3.dp.toPx() else 0.9.dp.toPx()
                )
                if (major && i > 0) {
                    drawLine(
                        color = Color(0xFFFAF6F0).copy(alpha = 0.14f),
                        start = Offset(16.dp.toPx(), y),
                        end = Offset(axisX - tickW - 6.dp.toPx(), y),
                        strokeWidth = 0.7.dp.toPx()
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.Bottom
        ) {
            lineup.forEachIndexed { idx, (label, rec) ->
                val isLast = idx == lineup.lastIndex
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    PaperDollStand(
                        record = rec,
                        landingKey = "${label}_${rec.cutoutPath ?: rec.originalPath}",
                        phaseOffset = idx * 1.2f,
                        modifier = Modifier.fillMaxHeight(0.76f)
                    )
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isLast) AppColors.Terracotta else Color.White.copy(alpha = 0.92f),
                        border = if (isLast) null else BorderStroke(1.dp, AppColors.BorderHairline)
                    ) {
                        Text(
                            text = label,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isLast) Color.White else AppColors.InkSecondary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BeforeAfterCurtainStage(
    firstItem: Pair<String, OutfitRecord>,
    latestItem: Pair<String, OutfitRecord>,
    modifier: Modifier = Modifier
) {
    var splitFrac by remember { mutableFloatStateOf(0.5f) }
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier.pointerInput(Unit) {
            detectHorizontalDragGestures { _, dragAmount ->
                val w = size.width.toFloat().coerceAtLeast(1f)
                splitFrac = (splitFrac + dragAmount / w).coerceIn(0.08f, 0.92f)
            }
        }
    ) {
        val totalW = maxWidth
        val splitXPx = with(density) { (totalW * splitFrac).toPx() }

        // Latest cutout (Right layer)
        Box(
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            OutfitRecordVisual(
                record = latestItem.second,
                contentDescription = "최근 코디",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxHeight(0.84f)
            )
        }

        // First cutout clipped to left of curtain (Left layer)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    clipRect(left = 0f, top = 0f, right = size.width * splitFrac, bottom = size.height) {
                        this@drawWithContent.drawContent()
                    }
                }
                .padding(horizontal = 20.dp, vertical = 12.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            OutfitRecordVisual(
                record = firstItem.second,
                contentDescription = "이전 코디",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxHeight(0.84f)
            )
        }

        // Vertical Divider Line + Handle
        Box(
            modifier = Modifier
                .offset { IntOffset(splitXPx.roundToInt(), 0) }
                .width(2.dp)
                .fillMaxHeight()
                .background(Color.White.copy(alpha = 0.92f))
        )
        Surface(
            shape = CircleShape,
            color = Color.White,
            shadowElevation = 4.dp,
            border = BorderStroke(1.5.dp, AppColors.Terracotta),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset { IntOffset((splitXPx - with(density) { 16.dp.toPx() }).roundToInt(), 0) }
                .size(32.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("↔", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AppColors.Terracotta)
            }
        }

        // Left / Right Labels
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color.White.copy(alpha = 0.9f),
            modifier = Modifier.align(Alignment.TopStart).padding(start = 14.dp, top = 8.dp)
        ) {
            Text(
                text = "BEFORE · ${firstItem.first}",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.InkPrimary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = AppColors.Terracotta.copy(alpha = 0.94f),
            modifier = Modifier.align(Alignment.TopEnd).padding(end = 14.dp, top = 8.dp)
        ) {
            Text(
                text = "NOW · ${latestItem.first}",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun LookbookContactSheetStage(
    items: List<RunwayLookItem>,
    edition: MagazineEdition,
    periodLabel: String,
    customBackdropUri: String?,
    onSelectItem: (Int) -> Unit,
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
                    text = "$periodLabel · ${items.size} LOOKS (누르면 바로 화보 감상)",
                    fontSize = 10.5.sp,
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
            LazyVerticalGrid(
                columns = GridCells.Fixed(cols),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 54.dp)
            ) {
                itemsIndexed(items) { idx, item ->
                    val bdId = edition.backdropIds[idx % edition.backdropIds.size]
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2DAD0)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.75f)
                            .clickable { onSelectItem(idx) }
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
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "%02dA".format(idx + 1),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.InkPrimary
                                )
                                Text(
                                    text = "${item.yearMonth.monthValue}.${"%02d".format(item.record.day)}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.5.sp,
                                    color = AppColors.InkSecondary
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

            // 4 Magazine Editions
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
    transition: RunwayTransitionStyle,
    blurDp: Float,
    onSelectPeriod: (RunwayPeriod) -> Unit,
    onSelectTransition: (RunwayTransitionStyle) -> Unit,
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
                Text("광학 & 모션 연출", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AppColors.InkPrimary)
                Text(
                    text = "완료",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.Terracotta,
                    modifier = Modifier.clickable { onClose() }
                )
            }

            // Period selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("수록 기간", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AppColors.InkSecondary)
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

            // Transition style selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("장면 전환 모션", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AppColors.InkSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RunwayTransitionStyle.entries.forEach { t ->
                        val active = t == transition
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) AppColors.InkPrimary else AppColors.CardBg,
                            border = BorderStroke(1.dp, if (active) AppColors.InkPrimary else AppColors.BorderHairline),
                            modifier = Modifier.weight(1f).clickable { onSelectTransition(t) }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)) {
                                Text(
                                    text = t.label,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Color.White else AppColors.InkPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Background Depth-of-Field Blur slider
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
