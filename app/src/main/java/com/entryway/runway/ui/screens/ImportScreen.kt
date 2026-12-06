package com.entryway.runway.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.entryway.runway.data.ImportCandidate
import com.entryway.runway.data.SaveType
import com.entryway.runway.ui.BatchPhase
import com.entryway.runway.ui.MainUiState
import com.entryway.runway.ui.components.CandidateVisual
import com.entryway.runway.ui.components.CutoutScanningOverlay
import com.entryway.runway.ui.components.OutfitRecordVisual
import com.entryway.runway.ui.theme.AppColors
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun ImportScreen(
    state: MainUiState,
    onAddPickedUris: (List<Uri>) -> Unit,
    onClearCandidates: () -> Unit,
    onToggleReadyItem: (String) -> Unit,
    onChooseSameDay: (LocalDate, String) -> Unit,
    onSetConflictReplace: (LocalDate, Boolean) -> Unit,
    onToggleUndatedAssign: (String) -> Unit,
    onStartBatch: () -> Unit,
    onResolveBatchFailure: (Boolean) -> Unit,
    onOpenBatchFailureSmartCutout: () -> Unit,
    onOpenBatchItemBrushEditor: (LocalDate) -> Unit,
    onCloseBatchResult: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val carouselState = rememberLazyListState()

    val multiPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) onAddPickedUris(uris)
    }

    val classified = state.classifiedImport
    val confirmedCount = state.confirmedImportItems().size

    val today = remember { LocalDate.now() }
    val todayAssignLabel = remember(today) {
        val dow = today.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.KOREAN)
        "${today.monthValue}월 ${today.dayOfMonth}일 ($dow)"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.BgPaper)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header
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
                    Text(
                        text = "지난 사진 채우기",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.InkPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (state.rawCandidates.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = AppColors.BgPaper,
                                border = BorderStroke(1.dp, AppColors.BorderHairline),
                                modifier = Modifier.clickable { onClearCandidates() }
                            ) {
                                Text(
                                    text = "비우기",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppColors.InkSecondary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = AppColors.CardBg,
                            border = BorderStroke(1.dp, AppColors.BorderHairline),
                            modifier = Modifier.clickable {
                                multiPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        ) {
                            Text(
                                text = "+ 사진 고르기",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.Terracotta,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "사진을 고르면 촬영 날짜·시간을 자동으로 읽어 해당 날짜에 누끼로 채워요",
                    fontSize = 11.5.sp,
                    color = AppColors.InkSecondary
                )
            }
            HorizontalDivider(color = AppColors.BorderHairline)

            // Scrollable Body
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (state.rawCandidates.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AppColors.CardBg,
                            border = BorderStroke(1.dp, AppColors.BorderHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "갤러리 사진만 고르면 날짜·시간을 바로 표기해드려요",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.InkPrimary
                                )
                                Text(
                                    text = "번거로운 기간·시간대 필터 없이 원하는 사진들을 선택해 주세요. 사진 속 EXIF 촬영일시 정보를 읽어 어느 날짜 사진인지 바로 보여드립니다.",
                                    fontSize = 12.sp,
                                    color = AppColors.InkSecondary
                                )
                                Button(
                                    onClick = {
                                        multiPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Terracotta),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(44.dp)
                                ) {
                                    Text("갤러리에서 사진 고르기", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Section 1: Ready items horizontal carousel
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "바로 넣을 사진 (${classified.readyItems.size})",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.InkPrimary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("좌우 스와이프", fontSize = 11.sp, color = AppColors.InkSecondary)
                                Surface(
                                    shape = CircleShape,
                                    color = AppColors.CardBg,
                                    border = BorderStroke(1.dp, AppColors.BorderHairline),
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clickable {
                                            val target = (carouselState.firstVisibleItemIndex - 1).coerceAtLeast(0)
                                            scope.launch { carouselState.animateScrollToItem(target) }
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "이전", modifier = Modifier.size(14.dp))
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = AppColors.CardBg,
                                    border = BorderStroke(1.dp, AppColors.BorderHairline),
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clickable {
                                            val maxIdx = (classified.readyItems.size - 1).coerceAtLeast(0)
                                            val target = (carouselState.firstVisibleItemIndex + 1).coerceAtMost(maxIdx)
                                            scope.launch { carouselState.animateScrollToItem(target) }
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "다음", modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }

                        if (classified.readyItems.isEmpty() && state.rawCandidates.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = AppColors.CardBg,
                                border = BorderStroke(1.dp, AppColors.BorderHairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "고르신 사진들은 아래 '확인할 사진' 섹션에서 날짜 선택·교체 여부를 확인하고 있어요.",
                                    fontSize = 12.sp,
                                    color = AppColors.InkSecondary,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        } else if (classified.readyItems.isNotEmpty()) {
                            LazyRow(
                                state = carouselState,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(classified.readyItems, key = { it.id }) { cand ->
                                    val selected = !state.unselectedCandidateIds.contains(cand.id)
                                    ReadyPhotoCard(
                                        candidate = cand,
                                        selected = selected,
                                        onToggle = { onToggleReadyItem(cand.id) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Section 2: Review cards
                val reviewCount = classified.sameDayGroups.size + classified.existingConflicts.size + classified.undatedItems.size
                if (reviewCount > 0) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "확인할 사진 ($reviewCount)",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.InkPrimary
                            )
                            Text("확인 후 함께 저장", fontSize = 11.sp, color = AppColors.InkSecondary)
                        }
                    }

                    items(classified.sameDayGroups, key = { "same_${it.date}" }) { grp ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AppColors.CardBg,
                            border = BorderStroke(1.dp, AppColors.BorderHairline)
                        ) {
                            Column(
                                modifier = Modifier.padding(11.dp),
                                verticalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Text(
                                    text = "${grp.dateLabel} · 같은 날 ${grp.options.size}장 중 1장 고르기",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.InkPrimary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    grp.options.take(2).forEach { opt ->
                                        val chosen = opt.id == grp.chosenId
                                        ChoiceTileCard(
                                            candidate = opt,
                                            label = "${opt.timeLabel} 촬영",
                                            pillText = if (chosen) "선택됨" else "이 사진 선택",
                                            chosen = chosen,
                                            onClick = { onChooseSameDay(grp.date, opt.id) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    items(classified.existingConflicts, key = { "conflict_${it.date}" }) { conflict ->
                        val existingRec = state.recordsByMonth[YearMonth.from(conflict.date).toString()]?.get(conflict.dayOfMonth)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AppColors.CardBg,
                            border = BorderStroke(1.dp, AppColors.BorderHairline)
                        ) {
                            Column(
                                modifier = Modifier.padding(11.dp),
                                verticalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Text(
                                    text = "${conflict.dateLabel} · 이미 기록된 날짜예요",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.InkPrimary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(11.dp),
                                        color = if (!conflict.replaceWithNew) AppColors.CardBg else AppColors.BgPaper,
                                        border = BorderStroke(
                                            if (!conflict.replaceWithNew) 1.5.dp else 1.dp,
                                            if (!conflict.replaceWithNew) AppColors.Terracotta else AppColors.BorderHairline
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { onSetConflictReplace(conflict.date, false) }
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(4f / 5f)
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .background(AppColors.MutedSurface),
                                                contentAlignment = Alignment.BottomCenter
                                            ) {
                                                if (existingRec != null) {
                                                    OutfitRecordVisual(record = existingRec, modifier = Modifier.fillMaxHeight(0.86f))
                                                }
                                            }
                                            Text("기존 저장 사진", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (!conflict.replaceWithNew) AppColors.Terracotta else AppColors.CardBg,
                                                border = if (!conflict.replaceWithNew) null else BorderStroke(1.dp, AppColors.BorderHairline),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = if (!conflict.replaceWithNew) "기존 사진 유지" else "유지하기",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (!conflict.replaceWithNew) Color.White else AppColors.InkSecondary,
                                                    modifier = Modifier.padding(vertical = 5.dp),
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }

                                    ChoiceTileCard(
                                        candidate = conflict.candidate,
                                        label = "${conflict.candidate.dateLabel} ${conflict.candidate.timeLabel}",
                                        pillText = if (conflict.replaceWithNew) "바꾸기 선택됨" else "새 사진으로 바꾸기",
                                        chosen = conflict.replaceWithNew,
                                        onClick = { onSetConflictReplace(conflict.date, true) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    items(classified.undatedItems, key = { "undated_${it.candidate.id}" }) { u ->
                        val assigned = u.assignedDate != null
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AppColors.CardBg,
                            border = BorderStroke(1.dp, AppColors.BorderHairline)
                        ) {
                            Column(
                                modifier = Modifier.padding(11.dp),
                                verticalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Text(
                                    text = "촬영일시 없음 · 날짜 직접 고르기",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.InkPrimary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .width(76.dp)
                                            .aspectRatio(4f / 5f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(1.dp, AppColors.BorderHairline, RoundedCornerShape(10.dp))
                                            .background(AppColors.MutedSurface)
                                    ) {
                                        CandidateVisual(candidate = u.candidate, modifier = Modifier.fillMaxSize())
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (assigned) "${todayAssignLabel}로 지정됨" else "지정된 날짜 없음",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AppColors.InkPrimary
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "파일 저장일로 자동 배치하지 않아요",
                                            fontSize = 11.sp,
                                            color = AppColors.InkSecondary
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(9.dp),
                                            color = if (assigned) AppColors.Terracotta else AppColors.CardBg,
                                            border = if (assigned) null else BorderStroke(1.dp, AppColors.BorderHairline),
                                            modifier = Modifier.clickable { onToggleUndatedAssign(u.candidate.id) }
                                        ) {
                                            Text(
                                                text = if (assigned) "${todayAssignLabel} 지정됨 · 해제" else "${todayAssignLabel}로 지정",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (assigned) Color.White else AppColors.InkPrimary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Fixed Bottom CTA Bar
            HorizontalDivider(color = AppColors.BorderHairline)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AppColors.BgPaper)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Button(
                    onClick = onStartBatch,
                    enabled = confirmedCount > 0,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.Terracotta,
                        disabledContainerColor = Color(0xFFD9D3CA)
                    ),
                    shape = RoundedCornerShape(13.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text(
                        text = "한 번에 넣기 (${confirmedCount}장)",
                        color = if (confirmedCount > 0) Color.White else Color(0xFF8C857C),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Batch Processing / Failure / Result Overlay
        state.batchPhase?.let { phase ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.48f)),
                contentAlignment = Alignment.BottomCenter
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = AppColors.BgPaper,
                    border = BorderStroke(1.dp, AppColors.BorderHairline),
                    modifier = Modifier
                        .padding(10.dp)
                        .fillMaxWidth()
                ) {
                    when (phase) {
                        is BatchPhase.Processing -> {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "누끼 정리 중 ${phase.index + 1} / ${phase.total}",
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.InkPrimary
                                )
                                Text(
                                    text = if (state.cutoutModelProgress != null) {
                                        "고품질 누끼 엔진(약 42MB) 최초 1회 다운로드 중… ${(state.cutoutModelProgress * 100).toInt()}%"
                                    } else {
                                        "${phase.current.dateLabel} ${phase.current.timeLabel} · 고화질 누끼를 깔끔하게 따고 있어요"
                                    },
                                    fontSize = 12.sp,
                                    color = AppColors.InkSecondary
                                )
                                LinearProgressIndicator(
                                    progress = {
                                        state.cutoutModelProgress
                                            ?: ((phase.index + 1f) / phase.total.coerceAtLeast(1))
                                    },
                                    color = AppColors.Terracotta,
                                    trackColor = AppColors.MutedSurface,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(360.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(AppColors.MutedSurface)
                                        .border(1.dp, AppColors.BorderHairline, RoundedCornerShape(14.dp))
                                ) {
                                    CandidateVisual(
                                        candidate = phase.current,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    CutoutScanningOverlay(
                                        modelProgress = state.cutoutModelProgress,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                if (phase.completedChips.isNotEmpty()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        phase.completedChips.forEach { chip ->
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = AppColors.CardBg,
                                                border = BorderStroke(1.dp, AppColors.Terracotta)
                                            ) {
                                                Text(
                                                    text = "$chip ✓",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = AppColors.Terracotta,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        is BatchPhase.FailureChoice -> {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "${phase.item.dateLabel} · 누끼를 따지 못했어요",
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.InkPrimary
                                )
                                Text(
                                    text = "인물 윤곽이 불분명해 자동으로 대체하지 않았어요. 저장 방식을 직접 골라주세요.",
                                    fontSize = 12.sp,
                                    color = AppColors.InkSecondary
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(360.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(AppColors.MutedSurface)
                                        .border(1.dp, AppColors.BorderHairline, RoundedCornerShape(14.dp))
                                ) {
                                    CandidateVisual(
                                        candidate = phase.item,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Button(
                                    onClick = onOpenBatchFailureSmartCutout,
                                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Terracotta),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(46.dp)
                                ) {
                                    Text(
                                        text = "직접 꾹 눌러 따기 (SAM 2.1)",
                                        color = Color.White,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onResolveBatchFailure(false) },
                                        border = BorderStroke(1.dp, AppColors.BorderHairline),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("이번엔 건너뛰기", color = AppColors.InkPrimary, fontSize = 12.5.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { onResolveBatchFailure(true) },
                                        border = BorderStroke(1.dp, AppColors.Terracotta.copy(alpha = 0.6f)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("원본으로 저장", color = AppColors.Terracotta, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        is BatchPhase.Result -> {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(480.dp),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                item {
                                    Text("정리가 끝났어요", fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = AppColors.InkPrimary)
                                    Text("저장된 누끼 카드를 탭하면 필요 없는 부분을 손가락으로 더 지울 수 있어요.", fontSize = 12.sp, color = AppColors.InkSecondary)
                                }
                                item {
                                    Text("저장됨 ${phase.saved.size}장", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = AppColors.InkPrimary)
                                }
                                items(phase.saved.chunked(2)) { pair ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        pair.forEach { saved ->
                                            val canManualEdit = saved.record.saveType == SaveType.CUTOUT
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = AppColors.CardBg,
                                                border = BorderStroke(1.dp, if (canManualEdit) AppColors.Terracotta.copy(alpha = 0.45f) else AppColors.BorderHairline),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable(enabled = canManualEdit) {
                                                        onOpenBatchItemBrushEditor(saved.targetDate)
                                                    }
                                            ) {
                                                Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .aspectRatio(4f / 5f)
                                                            .clip(RoundedCornerShape(9.dp))
                                                            .background(AppColors.BgPaper)
                                                            .border(1.dp, AppColors.BorderHairline, RoundedCornerShape(9.dp)),
                                                        contentAlignment = Alignment.BottomCenter
                                                    ) {
                                                        OutfitRecordVisual(
                                                            record = saved.record,
                                                            contentScale = if (saved.record.saveType == SaveType.ORIGINAL) ContentScale.Crop else ContentScale.Fit,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                    }
                                                    Text(
                                                        text = "${saved.candidate.dateLabel} ${saved.candidate.timeLabel}",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = if (canManualEdit) "누끼 저장 · 탭해서 더 지우기" else "원본 저장",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (canManualEdit) AppColors.Terracotta else AppColors.InkSecondary
                                                    )
                                                }
                                            }
                                        }
                                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                                item {
                                    Text("건너뜀 · 미해결 ${phase.unresolvedLines.size}장", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = AppColors.CardBg,
                                        border = BorderStroke(1.dp, AppColors.BorderHairline),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            if (phase.unresolvedLines.isEmpty()) {
                                                Text("• 모든 확인 항목이 반영되었어요.", fontSize = 11.sp, color = AppColors.InkSecondary)
                                            } else {
                                                phase.unresolvedLines.forEach { line ->
                                                    Text("• $line", fontSize = 11.sp, color = AppColors.InkSecondary)
                                                }
                                            }
                                        }
                                    }
                                }
                                item {
                                    Button(
                                        onClick = onCloseBatchResult,
                                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.Terracotta),
                                        modifier = Modifier.fillMaxWidth().height(44.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("달력에서 보기", color = Color.White, fontWeight = FontWeight.Bold)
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

@Composable
private fun ReadyPhotoCard(
    candidate: ImportCandidate,
    selected: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AppColors.CardBg,
        border = BorderStroke(
            if (selected) 1.5.dp else 1.dp,
            if (selected) AppColors.Terracotta else AppColors.BorderHairline
        ),
        modifier = Modifier
            .width(146.dp)
            .clickable { onToggle() }
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 5f)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, AppColors.BorderHairline, RoundedCornerShape(10.dp))
                    .background(AppColors.MutedSurface)
            ) {
                CandidateVisual(candidate = candidate, modifier = Modifier.fillMaxSize())
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, AppColors.BorderHairline),
                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                ) {
                    Text(
                        text = "원본 미리보기",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.InkPrimary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(if (selected) AppColors.Terracotta else Color.White.copy(alpha = 0.92f))
                        .border(1.5.dp, if (selected) AppColors.Terracotta else Color(0xFFD4CEC5), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(13.dp))
                    }
                }
            }
            Spacer(Modifier.height(7.dp))
            Text(candidate.dateLabel, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = AppColors.InkPrimary)
            Text("${candidate.timeLabel} · ${candidate.metaLabel}", fontSize = 10.5.sp, color = AppColors.Terracotta)
        }
    }
}

@Composable
private fun ChoiceTileCard(
    candidate: ImportCandidate,
    label: String,
    pillText: String,
    chosen: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = if (chosen) AppColors.CardBg else AppColors.BgPaper,
        border = BorderStroke(if (chosen) 1.5.dp else 1.dp, if (chosen) AppColors.Terracotta else AppColors.BorderHairline),
        modifier = modifier.clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 5f)
                    .clip(RoundedCornerShape(9.dp))
                    .border(1.dp, AppColors.BorderHairline, RoundedCornerShape(9.dp))
                    .background(AppColors.MutedSurface)
            ) {
                CandidateVisual(candidate = candidate, modifier = Modifier.fillMaxSize())
            }
            Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = AppColors.InkPrimary)
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (chosen) AppColors.Terracotta else AppColors.CardBg,
                border = if (chosen) null else BorderStroke(1.dp, AppColors.BorderHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = pillText,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (chosen) Color.White else AppColors.InkSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 5.dp)
                )
            }
        }
    }
}
