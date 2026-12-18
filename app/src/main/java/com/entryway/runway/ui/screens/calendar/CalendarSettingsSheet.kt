package com.entryway.runway.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.entryway.runway.R
import com.entryway.runway.data.CalendarThemeCatalog
import com.entryway.runway.domain.DownloadProgressTracker
import com.entryway.runway.media.CutoutMode
import com.entryway.runway.ui.CalendarBgMode
import com.entryway.runway.ui.MainUiState
import com.entryway.runway.ui.UpdateUiState
import com.entryway.runway.ui.theme.AppColors
import kotlin.math.roundToInt

@Composable
internal fun CalendarSettingsSheet(
    state: MainUiState,
    onSetCalendarBgMode: (CalendarBgMode) -> Unit,
    onSelectCalendarTheme: (String) -> Unit,
    onSetCutoutMode: (CutoutMode) -> Unit,
    onToggleStickerBorder: () -> Unit,
    onToggleRunwayShutterSound: () -> Unit,
    onPreDownloadCutoutModel: () -> Unit,
    onCheckUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
    onCancelUpdateDownload: () -> Unit,
    onDismiss: () -> Unit
) {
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
                .heightIn(max = 560.dp)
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

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "배경 테마 설정",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.InkPrimary
                            )
                            Text(
                                text = state.currentCalendarTheme.name,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AppColors.Terracotta
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CalendarBgMode.entries.forEach { bgMode ->
                                val selected = state.calendarBgMode == bgMode
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) AppColors.Terracotta else AppColors.BgPaper,
                                    border = if (selected) null else BorderStroke(1.dp, AppColors.BorderHairline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onSetCalendarBgMode(bgMode) }
                                ) {
                                    Text(
                                        text = bgMode.label,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White else AppColors.InkPrimary,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = if (state.calendarBgMode == CalendarBgMode.RANDOM) {
                                "날짜·월을 바꿀 때마다 배경이 랜덤 변경돼요. 아래 테마를 누르면 지정 모드로 고정됩니다."
                            } else {
                                "선택한 배경을 날짜·월과 상관없이 계속 유지해요."
                            },
                            fontSize = 10.5.sp,
                            color = AppColors.InkSecondary
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            CalendarThemeCatalog.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    pair.forEach { spec ->
                                        val active = state.calendarThemeId == spec.id
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (active) AppColors.Terracotta.copy(alpha = 0.14f) else AppColors.BgPaper,
                                            border = BorderStroke(
                                                1.dp,
                                                if (active) AppColors.Terracotta else AppColors.BorderHairline
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { onSelectCalendarTheme(spec.id) }
                                        ) {
                                            Text(
                                                text = spec.name,
                                                fontSize = 11.sp,
                                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                color = if (active) AppColors.Terracotta else AppColors.InkPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                    if (pair.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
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

                val sparkleComposition by rememberLottieComposition(
                    LottieCompositionSpec.RawRes(R.raw.lottie_cutout_sparkle)
                )
                val sparkleProgress by animateLottieCompositionAsState(
                    composition = sparkleComposition,
                    iterations = LottieConstants.IterateForever
                )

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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (sparkleComposition != null) {
                                LottieAnimation(
                                    composition = sparkleComposition,
                                    progress = { sparkleProgress },
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(
                                "지금 최신 버전(v${state.currentAppVersion})을 사용 중이에요.",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AppColors.InkPrimary
                            )
                        }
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
                                    color = AppColors.InkSecondary,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    is UpdateUiState.Downloading -> {
                        LinearProgressIndicator(
                            progress = { u.progress },
                            color = AppColors.Terracotta,
                            trackColor = AppColors.MutedSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = DownloadProgressTracker.formatProgressLabel(u.snapshot),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AppColors.InkPrimary
                        )
                    }
                    is UpdateUiState.ReadyToInstall -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (sparkleComposition != null) {
                                LottieAnimation(
                                    composition = sparkleComposition,
                                    progress = { sparkleProgress },
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Text(
                                "다운로드 완료! 설치 화면이 열리지 않으면 아래 설치 버튼을 눌러주세요.",
                                fontSize = 12.sp,
                                color = AppColors.InkPrimary
                            )
                        }
                    }
                    is UpdateUiState.Error -> {
                        Text(u.message, fontSize = 12.sp, color = AppColors.DangerRed)
                    }
                }
                }

                val isDownloading = state.updateState is UpdateUiState.Downloading
                val canInstallOrRetry = state.updateState is UpdateUiState.Available ||
                    state.updateState is UpdateUiState.ReadyToInstall ||
                    state.updateState is UpdateUiState.Error
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { if (isDownloading) onCancelUpdateDownload() else onDismiss() },
                        border = BorderStroke(1.dp, AppColors.BorderHairline),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (isDownloading) "다운로드 취소" else "닫기",
                            color = AppColors.InkPrimary
                        )
                    }
                    Button(
                        onClick = {
                            if (canInstallOrRetry) onInstallUpdate() else onCheckUpdate()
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
                                is UpdateUiState.Error -> "다시 시도"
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
