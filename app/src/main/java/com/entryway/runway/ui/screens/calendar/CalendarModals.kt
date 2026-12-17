package com.entryway.runway.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.entryway.runway.data.OutfitRecord
import com.entryway.runway.ui.theme.AppColors
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

@Composable
internal fun CalendarDeleteConfirmDialog(
    monthNum: Int,
    delDay: Int,
    onConfirmDelete: () -> Unit,
    onDismissDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissDelete,
        containerColor = AppColors.BgPaper,
        title = {
            Text(
                text = "${monthNum}월 ${delDay}일 기록을 삭제할까요?",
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

@Composable
internal fun CalendarDayActionOverlay(
    yearMonth: YearMonth,
    menuDay: Int,
    existingRecord: OutfitRecord?,
    onPickGalleryPhoto: (LocalDate) -> Unit,
    onOpenCameraForDate: (LocalDate) -> Unit,
    onOpenBrushEditor: (YearMonth, Int) -> Unit,
    onRequestDeleteDay: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val targetDate = yearMonth.atDay(menuDay)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.44f))
            .clickable { onDismiss() },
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
                        text = "${yearMonth.year}년 ${yearMonth.monthValue}월 ${menuDay}일",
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
                        onDismiss()
                        onPickGalleryPhoto(targetDate)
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
                        onDismiss()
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
                            onDismiss()
                            onOpenBrushEditor(yearMonth, menuDay)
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
                            onDismiss()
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
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("닫기", color = AppColors.InkSecondary, fontSize = 12.5.sp)
                }
            }
        }
    }
}

@Composable
internal fun CalendarBgCutoutFailedDialog(
    failDate: LocalDate,
    errorMessage: String?,
    onConfirmBgCutoutOriginal: () -> Unit,
    onDismissBgCutoutFailure: () -> Unit
) {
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
                text = "${errorMessage ?: "기기 내 누끼 분리에 실패했어요."}\n원본 사진 그대로 저장할까요?",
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

@Composable
internal fun CalendarMonthPickerOverlay(
    currentYearMonth: YearMonth,
    onSelectYearMonth: (YearMonth) -> Unit,
    onDismiss: () -> Unit
) {
    var pickedYear by remember(currentYearMonth) { mutableStateOf(currentYearMonth.year.coerceIn(2026, 2030)) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.44f))
            .clickable { onDismiss() },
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
                                val isCurrent = pickedYear == currentYearMonth.year && m == currentYearMonth.monthValue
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
                                            onDismiss()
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
