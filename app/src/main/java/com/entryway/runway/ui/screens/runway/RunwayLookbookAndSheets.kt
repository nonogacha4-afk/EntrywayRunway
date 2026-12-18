package com.entryway.runway.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.entryway.runway.data.BackdropVisual
import com.entryway.runway.data.MagazineEdition
import com.entryway.runway.data.RunwayLookItem
import com.entryway.runway.data.RunwayPeriod
import com.entryway.runway.ui.components.EditorialBackdropRenderer
import com.entryway.runway.ui.components.OutfitRecordVisual
import com.entryway.runway.ui.components.rememberDrawableId
import com.entryway.runway.ui.theme.AppColors
import java.time.YearMonth

internal enum class RunwaySheet {
    NONE,
    EDITION_BACKDROP,
    DIRECTION
}

@Composable
internal fun LookbookContactSheetStage(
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
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${edition.masthead} CONTACT SHEET",
                fontFamily = FontFamily.Serif,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = Color(0xFF2B241E),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$periodLabel · ${items.size} LOOKS",
                fontSize = 10.sp,
                color = AppColors.InkSecondary,
                maxLines = 1,
                softWrap = false
            )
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
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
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
                            .aspectRatio(0.73f)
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
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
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
                                            color = AppColors.InkSecondary,
                                            maxLines = 1,
                                            softWrap = false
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
                                        softWrap = false,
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

@Composable
internal fun EditionAndBackdropSheet(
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
internal fun DirectionSettingsSheet(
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
                                    color = if (active) Color.White else AppColors.InkPrimary,
                                    maxLines = 1,
                                    softWrap = false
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
