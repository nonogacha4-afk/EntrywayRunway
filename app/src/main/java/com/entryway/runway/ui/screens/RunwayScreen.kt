package com.entryway.runway.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.entryway.runway.data.BackdropVisual
import com.entryway.runway.data.DefaultRunwayBackdrops
import com.entryway.runway.data.RunwayMode
import com.entryway.runway.ui.MainUiState
import com.entryway.runway.ui.components.EditorialRunwayStage
import com.entryway.runway.ui.components.PaperDollStand
import com.entryway.runway.ui.components.rememberDrawableId
import com.entryway.runway.ui.theme.AppColors

@Composable
fun RunwayScreen(
    state: MainUiState,
    onSetRunwayMode: (RunwayMode) -> Unit,
    onSelectBackdrop: (String) -> Unit,
    onPickCustomBackdrop: (Uri) -> Unit,
    onTogglePlay: () -> Unit,
    onSavePoster: () -> Unit
) {
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickCustomBackdrop(uri)
    }

    val season = state.currentSeason
    val sortedRecords = state.currentRecords.values.sortedBy { it.day }
    val growthLineup = state.growthLineup()
    val activeSlide = sortedRecords.getOrNull(state.runwaySlideIdx % sortedRecords.size.coerceAtLeast(1))

    val selectedBackdrop = DefaultRunwayBackdrops.find { it.id == state.runwayBackdropId }
        ?: DefaultRunwayBackdrops.first()
    var shutterSoundOn by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.BgPaper)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.BgPaper)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                                    modifier = Modifier.clickable { onSetRunwayMode(mode) }
                                ) {
                                    Text(
                                        text = mode.label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) Color.White else AppColors.InkSecondary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Text("배경을 바꿔 입고 등원룩과 성장을 감상해요", fontSize = 11.5.sp, color = AppColors.InkSecondary)
            }
            HorizontalDivider(color = AppColors.BorderHairline)

            // Main Stage & Backdrop Picker
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Stage Card
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, AppColors.BorderHairline, RoundedCornerShape(16.dp))
                ) {
                    @Composable
                    fun RenderBackdrop(bgModifier: Modifier) {
                        when (val vis = selectedBackdrop.visual) {
                            is BackdropVisual.DrawableBg -> {
                                val bgId = rememberDrawableId(vis.drawableName)
                                if (bgId != 0) {
                                    Image(
                                        painter = painterResource(id = bgId),
                                        contentDescription = selectedBackdrop.label,
                                        contentScale = ContentScale.Crop,
                                        modifier = bgModifier
                                    )
                                }
                            }
                            is BackdropVisual.CustomPhoto -> {
                                val customUri = state.customBackdropUri
                                if (!customUri.isNullOrBlank()) {
                                    AsyncImage(
                                        model = Uri.parse(customUri),
                                        contentDescription = "내 사진 배경",
                                        contentScale = ContentScale.Crop,
                                        modifier = bgModifier
                                    )
                                } else {
                                    StudioWallBackground(0xFFF6F4EFL, 0xFFEFEAE2L, 0xFFD2C2AEL, modifier = bgModifier)
                                }
                            }
                            is BackdropVisual.StudioBg -> {
                                StudioWallBackground(vis.topHex, vis.wallHex, vis.floorHex, modifier = bgModifier)
                            }
                        }
                    }

                    if (state.runwayMode == RunwayMode.WEEK && sortedRecords.isNotEmpty()) {
                        EditorialRunwayStage(
                            records = sortedRecords,
                            activeIndex = state.runwaySlideIdx % sortedRecords.size,
                            year = season.yearMonth.year,
                            monthNum = season.monthNum,
                            isPlaying = state.runwayPlaying,
                            shutterSoundEnabled = shutterSoundOn,
                            backgroundContent = { bgMod -> RenderBackdrop(bgMod) },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        RenderBackdrop(Modifier.fillMaxSize())

                        // Actors on floor baseline (real saved records only)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 10.dp, end = 10.dp, top = 14.dp, bottom = 46.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            if (state.runwayMode == RunwayMode.WEEK) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.White.copy(alpha = 0.9f),
                                    border = BorderStroke(1.dp, AppColors.BorderHairline),
                                    modifier = Modifier.align(Alignment.Center)
                                ) {
                                    Text(
                                        text = "저장된 코디가 아직 없어요 · 촬영하거나 채워보세요",
                                        fontSize = 11.5.sp,
                                        color = AppColors.InkSecondary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            } else {
                                if (growthLineup.isEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color.White.copy(alpha = 0.9f),
                                        border = BorderStroke(1.dp, AppColors.BorderHairline),
                                        modifier = Modifier.align(Alignment.Center)
                                    ) {
                                        Text(
                                            text = "등원룩이 저장되면 성장 런웨이에 등장해요",
                                            fontSize = 11.5.sp,
                                            color = AppColors.InkSecondary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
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
                                                    phaseOffset = idx * 1.2f,
                                                    modifier = Modifier.fillMaxHeight(0.65f)
                                                )
                                                Spacer(Modifier.height(2.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = if (isLast) AppColors.Terracotta else Color.White.copy(alpha = 0.92f),
                                                    border = if (isLast) null else BorderStroke(1.dp, AppColors.BorderHairline)
                                                ) {
                                                    Text(
                                                        text = label,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isLast) Color.White else AppColors.InkSecondary,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom HUD
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, AppColors.BorderHairline)
                            ) {
                                Text(
                                    text = when {
                                        state.runwayMode == RunwayMode.WEEK && activeSlide != null ->
                                            "${season.monthNum}월 ${activeSlide.day}일 · ${activeSlide.timeLabel}"
                                        state.runwayMode == RunwayMode.WEEK -> "기록 대기 중"
                                        growthLineup.isNotEmpty() -> "성장 런웨이 · ${growthLineup.size}벌"
                                        else -> "성장 런웨이 대기 중"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.InkPrimary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }

                            if (state.runwayMode == RunwayMode.WEEK && sortedRecords.size > 1) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.White.copy(alpha = 0.88f),
                                    border = BorderStroke(1.dp, AppColors.BorderHairline)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        sortedRecords.forEachIndexed { idx, _ ->
                                            val isCur = idx == state.runwaySlideIdx % sortedRecords.size
                                            Box(
                                                modifier = Modifier
                                                    .height(5.dp)
                                                    .width(if (isCur) 12.dp else 5.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isCur) AppColors.Terracotta else Color(0xFFCFC8BE))
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (state.runwayMode == RunwayMode.WEEK && sortedRecords.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (shutterSoundOn) AppColors.AccentSoft else Color.White.copy(alpha = 0.9f),
                                    border = BorderStroke(1.dp, if (shutterSoundOn) AppColors.Terracotta else AppColors.BorderHairline),
                                    modifier = Modifier.clickable { shutterSoundOn = !shutterSoundOn }
                                ) {
                                    Text(
                                        text = if (shutterSoundOn) "셔터음 켜짐" else "셔터음 꺼짐",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (shutterSoundOn) AppColors.Terracotta else AppColors.InkSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                if (sortedRecords.size > 1) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color.White.copy(alpha = 0.94f),
                                        border = BorderStroke(1.dp, AppColors.BorderHairline),
                                        modifier = Modifier.clickable { onTogglePlay() }
                                    ) {
                                        Text(
                                            text = if (state.runwayPlaying) "일시정지" else "쇼 재생",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AppColors.InkPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Backdrop Picker
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("뒷 배경 고르기", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AppColors.InkPrimary)
                        Text(
                            text = if (selectedBackdrop.id == "custom" && !state.customBackdropUri.isNullOrBlank()) "내 사진 배경" else selectedBackdrop.label,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AppColors.Terracotta
                        )
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DefaultRunwayBackdrops, key = { it.id }) { bd ->
                            val active = bd.id == state.runwayBackdropId
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) AppColors.AccentSoft else AppColors.CardBg,
                                border = BorderStroke(if (active) 1.6.dp else 1.dp, if (active) AppColors.Terracotta else AppColors.BorderHairline),
                                modifier = Modifier
                                    .width(70.dp)
                                    .clickable {
                                        if (bd.id == "custom") {
                                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        } else {
                                            onSelectBackdrop(bd.id)
                                        }
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(1.dp, AppColors.BorderHairline, RoundedCornerShape(8.dp)),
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
                                            is BackdropVisual.StudioBg -> {
                                                StudioWallBackground(vis.topHex, vis.wallHex, vis.floorHex)
                                            }
                                            is BackdropVisual.CustomPhoto -> {
                                                if (!state.customBackdropUri.isNullOrBlank()) {
                                                    AsyncImage(
                                                        model = Uri.parse(state.customBackdropUri),
                                                        contentDescription = bd.label,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .background(AppColors.MutedSurface),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text("+", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AppColors.InkSecondary)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = bd.label,
                                        fontSize = 10.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (active) AppColors.Terracotta else AppColors.InkPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Save CTA
            HorizontalDivider(color = AppColors.BorderHairline)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.BgPaper)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                val canSave = sortedRecords.isNotEmpty()
                Button(
                    onClick = onSavePoster,
                    enabled = canSave,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.Terracotta,
                        disabledContainerColor = Color(0xFFD9D3CA)
                    ),
                    shape = RoundedCornerShape(13.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text(
                        text = "현재 무대 이미지 저장",
                        color = if (canSave) Color.White else Color(0xFF8C857C),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        state.runwayToast?.let { msg ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AppColors.ToastBg,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 14.dp, vertical = 72.dp)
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
    }
}

@Composable
private fun StudioWallBackground(
    topHex: Long,
    wallHex: Long,
    floorHex: Long,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .weight(0.76f)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color(topHex), Color(wallHex))))
        )
        Box(
            modifier = Modifier
                .weight(0.24f)
                .fillMaxWidth()
                .background(Color(floorHex))
        )
    }
}
