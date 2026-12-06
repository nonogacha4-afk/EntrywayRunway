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
import androidx.compose.foundation.layout.size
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
import com.entryway.runway.data.OutfitRecord
import com.entryway.runway.data.RunwayMode
import com.entryway.runway.data.SaveType
import com.entryway.runway.ui.MainUiState
import com.entryway.runway.ui.components.OutfitRecordVisual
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
    val activeSlide = if (sortedRecords.isNotEmpty()) sortedRecords[state.runwaySlideIdx % sortedRecords.size]
    else OutfitRecord(6, "08:15", SaveType.CUTOUT, "sample_outfit_1")

    val selectedBackdrop = DefaultRunwayBackdrops.find { it.id == state.runwayBackdropId }
        ?: DefaultRunwayBackdrops.first()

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
                    // Backdrop layer
                    when (val vis = selectedBackdrop.visual) {
                        is BackdropVisual.DrawableBg -> {
                            val bgId = rememberDrawableId(vis.drawableName)
                            if (bgId != 0) {
                                Image(
                                    painter = painterResource(id = bgId),
                                    contentDescription = selectedBackdrop.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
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
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                StudioWallBackground(0xFFF6F4EFL, 0xFFEFEAE2L, 0xFFD2C2AEL)
                            }
                        }
                        is BackdropVisual.StudioBg -> {
                            StudioWallBackground(vis.topHex, vis.wallHex, vis.floorHex)
                        }
                    }

                    // Actors on floor baseline
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 10.dp, end = 10.dp, top = 14.dp, bottom = 46.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        if (state.runwayMode == RunwayMode.WEEK) {
                            OutfitRecordVisual(
                                record = activeSlide,
                                contentDescription = "주간 런웨이 코디",
                                modifier = Modifier.fillMaxHeight(0.86f)
                            )
                        } else {
                            val heights = listOf(0.38f, 0.45f, 0.52f, 0.59f, 0.67f)
                            val years = listOf("22", "23", "24", "25", "26")
                            val lineup = listOf(
                                OutfitRecord(1, "08:00", SaveType.CUTOUT, "sample_outfit_3"),
                                OutfitRecord(2, "08:00", SaveType.CUTOUT, "sample_outfit_2"),
                                OutfitRecord(3, "08:00", SaveType.CUTOUT, "sample_outfit_4"),
                                OutfitRecord(4, "08:00", SaveType.CUTOUT, "sample_outfit_2"),
                                sortedRecords.lastOrNull() ?: activeSlide
                            )
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                lineup.forEachIndexed { idx, rec ->
                                    Column(
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Bottom
                                    ) {
                                        OutfitRecordVisual(
                                            record = rec,
                                            modifier = Modifier.fillMaxHeight(heights[idx])
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (idx == 4) AppColors.Terracotta else Color.White.copy(alpha = 0.92f),
                                            border = if (idx == 4) null else BorderStroke(1.dp, AppColors.BorderHairline)
                                        ) {
                                            Text(
                                                text = years[idx],
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (idx == 4) Color.White else AppColors.InkSecondary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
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
                                    text = if (state.runwayMode == RunwayMode.WEEK) {
                                        "${season.monthNum}월 ${activeSlide.day}일 · ${activeSlide.timeLabel}"
                                    } else {
                                        "5년 성장 런웨이 · 22→26"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.InkPrimary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }

                            if (state.runwayMode == RunwayMode.WEEK && sortedRecords.isNotEmpty()) {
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

                        if (state.runwayMode == RunwayMode.WEEK) {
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
                Button(
                    onClick = onSavePoster,
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Terracotta),
                    shape = RoundedCornerShape(13.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text("현재 무대 이미지 저장", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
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
private fun StudioWallBackground(topHex: Long, wallHex: Long, floorHex: Long) {
    Column(modifier = Modifier.fillMaxSize()) {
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
