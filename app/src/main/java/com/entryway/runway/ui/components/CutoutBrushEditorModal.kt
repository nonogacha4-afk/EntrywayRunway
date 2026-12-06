package com.entryway.runway.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.entryway.runway.media.DetectedSubjectItem
import com.entryway.runway.media.ManualEraseStroke
import com.entryway.runway.media.SmartStrokeMode
import com.entryway.runway.media.SmartTouchStroke
import com.entryway.runway.ui.theme.AppColors
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

private enum class CutoutEditorTab(val label: String) {
    AI_TOUCH("AI 터치"),
    MULTI_SUBJECT("피사체 선택"),
    MANUAL_ERASE("직접 지우기")
}

private data class BrushPreset(
    val label: String,
    val radiusFraction: Float
)

private val BrushPresets = listOf(
    BrushPreset("작게", 0.024f),
    BrushPreset("보통", 0.046f),
    BrushPreset("크게", 0.082f)
)

@Composable
fun CutoutBrushEditorModal(
    originalBitmap: Bitmap,
    cutoutBitmap: Bitmap,
    dateLabel: String,
    isApplying: Boolean,
    isPreparingAiSession: Boolean,
    aiModelProgress: Float?,
    aiEditError: String?,
    aiPreviewMatte: FloatArray?,
    aiPreviewWidth: Int,
    aiPreviewHeight: Int,
    isRunningAiTouch: Boolean,
    detectedSubjects: List<DetectedSubjectItem>,
    isDetectingSubjects: Boolean,
    onPrepareAiSession: () -> Unit,
    onRunAiTouchStrokes: (List<SmartTouchStroke>) -> Unit,
    onApplyAiMatte: () -> Unit,
    onDetectSubjects: () -> Unit,
    onApplySelectedSubjects: (Set<Int>) -> Unit,
    onApplyManualErase: (List<ManualEraseStroke>) -> Unit,
    onDismiss: () -> Unit
) {
    var activeTab by remember(cutoutBitmap) { mutableStateOf(CutoutEditorTab.AI_TOUCH) }

    // AI Touch State
    val smartStrokes = remember(originalBitmap) { mutableStateListOf<SmartTouchStroke>() }
    val activeSmartPoints = remember(originalBitmap) { mutableStateListOf<Pair<Float, Float>>() }
    var smartMode by remember { mutableStateOf(SmartStrokeMode.POSITIVE) }
    val currentSmartMode by rememberUpdatedState(smartMode)
    val currentIsApplying by rememberUpdatedState(isApplying)
    val currentOnRunAiTouch by rememberUpdatedState(onRunAiTouchStrokes)

    // Multi-Subject State
    var selectedSubjectIndices by remember(detectedSubjects) {
        mutableStateOf(detectedSubjects.map { it.index }.toSet())
    }

    // Manual Erase State
    val eraseStrokes = remember(cutoutBitmap) { mutableStateListOf<ManualEraseStroke>() }
    val activeErasePoints = remember(cutoutBitmap) { mutableStateListOf<Pair<Float, Float>>() }
    var brushSizeIndex by remember { mutableIntStateOf(1) }
    val brushFraction = BrushPresets[brushSizeIndex].radiusFraction

    LaunchedEffect(originalBitmap, activeTab) {
        when (activeTab) {
            CutoutEditorTab.AI_TOUCH -> onPrepareAiSession()
            CutoutEditorTab.MULTI_SUBJECT -> {
                if (detectedSubjects.isEmpty() && !isDetectingSubjects) {
                    onDetectSubjects()
                }
            }
            CutoutEditorTab.MANUAL_ERASE -> Unit
        }
    }

    val originalImageBitmap = remember(originalBitmap) { originalBitmap.asImageBitmap() }
    val cutoutImageBitmap = remember(cutoutBitmap) { cutoutBitmap.asImageBitmap() }

    val aiOverlayBitmap = remember(aiPreviewMatte, aiPreviewWidth, aiPreviewHeight) {
        if (aiPreviewMatte == null || aiPreviewWidth <= 0 || aiPreviewHeight <= 0) {
            null
        } else {
            val total = aiPreviewWidth * aiPreviewHeight
            if (aiPreviewMatte.size < total) null
            else {
                val pixels = IntArray(total)
                for (i in 0 until total) {
                    val m = aiPreviewMatte[i]
                    pixels[i] = if (m >= 0.48f) {
                        AndroidColor.argb(56, 46, 160, 96)
                    } else {
                        AndroidColor.argb(148, 22, 18, 15)
                    }
                }
                Bitmap.createBitmap(pixels, aiPreviewWidth, aiPreviewHeight, Bitmap.Config.ARGB_8888)
                    .asImageBitmap()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = AppColors.BgPaper,
            border = BorderStroke(1.dp, AppColors.BorderHairline),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "스마트 추가 누끼",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.InkPrimary
                        )
                        val subtitle = when (activeTab) {
                            CutoutEditorTab.AI_TOUCH -> "$dateLabel · 남길 곳(+) / 뺄 곳(-)을 콕 찍거나 그어보세요"
                            CutoutEditorTab.MULTI_SUBJECT -> "$dateLabel · 인물·물체별 자동 분리 후 원하는 피사체만 선택"
                            CutoutEditorTab.MANUAL_ERASE -> "$dateLabel · 남은 작은 얼룩을 손가락으로 직접 지우기"
                        }
                        Text(
                            text = subtitle,
                            fontSize = 11.5.sp,
                            color = AppColors.InkSecondary
                        )
                    }
                    IconButton(
                        onClick = { if (!isApplying) onDismiss() },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "닫기",
                            tint = AppColors.InkSecondary
                        )
                    }
                }

                // 3-Tab Mode Selector
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AppColors.MutedSurface,
                    border = BorderStroke(1.dp, AppColors.BorderHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CutoutEditorTab.entries.forEach { tab ->
                            val selected = tab == activeTab
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = if (selected) AppColors.Terracotta else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(enabled = !isApplying) { activeTab = tab }
                            ) {
                                Text(
                                    text = tab.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (selected) Color.White else AppColors.InkSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                when (activeTab) {
                    CutoutEditorTab.AI_TOUCH -> {
                        if (aiModelProgress != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "스마트 AI 터치 모델 준비 중 (${(aiModelProgress * 100).roundToInt()}% · 최초 1회)...",
                                    fontSize = 11.sp,
                                    color = AppColors.Terracotta,
                                    fontWeight = FontWeight.SemiBold
                                )
                                LinearProgressIndicator(
                                    progress = { aiModelProgress.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = AppColors.Terracotta,
                                    trackColor = AppColors.BorderHairline
                                )
                            }
                        }

                        if (aiEditError != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFFFF0EC),
                                border = BorderStroke(1.dp, Color(0xFFE07A67)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = aiEditError,
                                        fontSize = 11.sp,
                                        color = Color(0xFF9C2B1B),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "다시 시도",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AppColors.Terracotta,
                                        modifier = Modifier.clickable(enabled = !isRunningAiTouch && !isPreparingAiSession) {
                                            if (smartStrokes.isEmpty()) onPrepareAiSession()
                                            else onRunAiTouchStrokes(smartStrokes.toList())
                                        }
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, AppColors.BorderHairline, RoundedCornerShape(14.dp))
                                .background(Color(0xFF1F1C19))
                                .pointerInput(originalBitmap) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        if (currentIsApplying) return@awaitEachGesture
                                        down.consume()

                                        val boxW = size.width.toFloat().coerceAtLeast(1f)
                                        val boxH = size.height.toFloat().coerceAtLeast(1f)
                                        val bmpW = originalBitmap.width.toFloat().coerceAtLeast(1f)
                                        val bmpH = originalBitmap.height.toFloat().coerceAtLeast(1f)
                                        val scale = min(boxW / bmpW, boxH / bmpH)
                                        val drawW = bmpW * scale
                                        val drawH = bmpH * scale
                                        val offsetX = (boxW - drawW) / 2f
                                        val offsetY = (boxH - drawH) / 2f

                                        fun toNorm(pos: Offset): Pair<Float, Float> {
                                            val nx = ((pos.x - offsetX) / drawW).coerceIn(0f, 1f)
                                            val ny = ((pos.y - offsetY) / drawH).coerceIn(0f, 1f)
                                            return nx to ny
                                        }

                                        activeSmartPoints.clear()
                                        activeSmartPoints.add(toNorm(down.position))

                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val pressed = event.changes.firstOrNull { it.pressed } ?: break
                                            pressed.consume()
                                            val nextPt = toNorm(pressed.position)
                                            val lastPt = activeSmartPoints.lastOrNull()
                                            if (lastPt == null || hypot(nextPt.first - lastPt.first, nextPt.second - lastPt.second) > 0.005f) {
                                                activeSmartPoints.add(nextPt)
                                            }
                                        }

                                        if (activeSmartPoints.isNotEmpty()) {
                                            smartStrokes.add(
                                                SmartTouchStroke(
                                                    mode = currentSmartMode,
                                                    points = activeSmartPoints.toList()
                                                )
                                            )
                                            activeSmartPoints.clear()
                                            currentOnRunAiTouch(smartStrokes.toList())
                                        }
                                    }
                                }
                        ) {
                            Image(
                                bitmap = originalImageBitmap,
                                contentDescription = "AI 터치 대상 원본",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )

                            if (aiOverlayBitmap != null) {
                                Image(
                                    bitmap = aiOverlayBitmap,
                                    contentDescription = "AI 선택 영역 미리보기",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val boxW = size.width.coerceAtLeast(1f)
                                val boxH = size.height.coerceAtLeast(1f)
                                val bmpW = originalBitmap.width.toFloat().coerceAtLeast(1f)
                                val bmpH = originalBitmap.height.toFloat().coerceAtLeast(1f)
                                val scale = min(boxW / bmpW, boxH / bmpH)
                                val drawW = bmpW * scale
                                val drawH = bmpH * scale
                                val offsetX = (boxW - drawW) / 2f
                                val offsetY = (boxH - drawH) / 2f

                                fun drawSmart(pts: List<Pair<Float, Float>>, mode: SmartStrokeMode) {
                                    if (pts.isEmpty()) return
                                    val c = if (mode == SmartStrokeMode.POSITIVE) Color(0xFF2E8B57) else Color(0xFFD94A3D)
                                    if (pts.size == 1) {
                                        val p = Offset(offsetX + pts[0].first * drawW, offsetY + pts[0].second * drawH)
                                        drawCircle(color = Color.White, radius = 10.dp.toPx(), center = p)
                                        drawCircle(color = c, radius = 7.dp.toPx(), center = p)
                                    } else {
                                        val path = Path().apply {
                                            moveTo(offsetX + pts[0].first * drawW, offsetY + pts[0].second * drawH)
                                            for (i in 1 until pts.size) {
                                                lineTo(offsetX + pts[i].first * drawW, offsetY + pts[i].second * drawH)
                                            }
                                        }
                                        drawPath(
                                            path = path,
                                            color = c.copy(alpha = 0.85f),
                                            style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                        )
                                    }
                                }

                                smartStrokes.forEach { drawSmart(it.points, it.mode) }
                                if (activeSmartPoints.isNotEmpty()) {
                                    drawSmart(activeSmartPoints, smartMode)
                                }
                            }

                            if (smartStrokes.isEmpty() && activeSmartPoints.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.Black.copy(alpha = 0.65f),
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = "사진 속 아이/옷 위를 콕 찍거나 그으면 'AI 누끼 적용'이 활성화돼요",
                                        fontSize = 11.sp,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            if (isPreparingAiSession || isRunningAiTouch) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.White.copy(alpha = 0.94f),
                                    border = BorderStroke(1.dp, AppColors.BorderHairline),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            color = AppColors.Terracotta,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = if (isRunningAiTouch) "경계 계산 중..." else "AI가 사진 분석 중...",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AppColors.InkPrimary
                                        )
                                    }
                                }
                            }
                        }

                        // Positive / Negative Toggle Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val keepActive = smartMode == SmartStrokeMode.POSITIVE
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (keepActive) Color(0xFF2E8B57) else AppColors.CardBg,
                                border = if (keepActive) null else BorderStroke(1.dp, AppColors.BorderHairline),
                                modifier = Modifier.clickable(enabled = !isApplying) {
                                    smartMode = SmartStrokeMode.POSITIVE
                                }
                            ) {
                                Text(
                                    text = "+ 남기기",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (keepActive) Color.White else AppColors.InkPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (!keepActive) Color(0xFFD94A3D) else AppColors.CardBg,
                                border = if (!keepActive) null else BorderStroke(1.dp, AppColors.BorderHairline),
                                modifier = Modifier.clickable(enabled = !isApplying) {
                                    smartMode = SmartStrokeMode.NEGATIVE
                                }
                            ) {
                                Text(
                                    text = "- 빼기",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (!keepActive) Color.White else AppColors.InkPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = "표시 ${smartStrokes.size}회",
                                fontSize = 11.sp,
                                color = AppColors.InkSecondary
                            )
                        }

                        // AI Touch Action Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (smartStrokes.isNotEmpty()) {
                                        smartStrokes.removeAt(smartStrokes.lastIndex)
                                        onRunAiTouchStrokes(smartStrokes.toList())
                                    }
                                },
                                enabled = smartStrokes.isNotEmpty() && !isApplying,
                                border = BorderStroke(1.dp, AppColors.BorderHairline),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(44.dp)
                            ) {
                                Text("되돌리기", fontSize = 12.sp, color = AppColors.InkPrimary)
                            }
                            OutlinedButton(
                                onClick = {
                                    smartStrokes.clear()
                                    onRunAiTouchStrokes(emptyList())
                                },
                                enabled = smartStrokes.isNotEmpty() && !isApplying,
                                border = BorderStroke(1.dp, AppColors.BorderHairline),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(44.dp)
                            ) {
                                Text("초기화", fontSize = 12.sp, color = AppColors.InkPrimary)
                            }
                            Button(
                                onClick = onApplyAiMatte,
                                enabled = aiPreviewMatte != null && !isApplying && !isRunningAiTouch,
                                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Terracotta),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                if (isApplying) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Text(
                                        text = "AI 누끼 적용",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    CutoutEditorTab.MULTI_SUBJECT -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, AppColors.BorderHairline, RoundedCornerShape(14.dp))
                                .background(AppColors.MutedSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = originalImageBitmap,
                                contentDescription = "피사체 감지 원본",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (isDetectingSubjects) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White.copy(alpha = 0.94f),
                                    border = BorderStroke(1.dp, AppColors.BorderHairline)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            color = AppColors.Terracotta,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "인물·물체 피사체를 분리하고 있어요...",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AppColors.InkPrimary
                                        )
                                    }
                                }
                            }
                        }

                        if (!isDetectingSubjects && detectedSubjects.isEmpty()) {
                            Text(
                                text = "분리된 개별 피사체가 없어요. 'AI 터치' 탭에서 원하는 부분만 콕 찍어보세요.",
                                fontSize = 11.5.sp,
                                color = AppColors.InkSecondary
                            )
                        } else {
                            if (detectedSubjects.size == 1 && !isDetectingSubjects) {
                                Text(
                                    text = "피사체가 1개만 감지되었어요. 세밀한 조정은 'AI 터치' 탭을 이용해 보세요.",
                                    fontSize = 11.sp,
                                    color = AppColors.InkSecondary
                                )
                            }
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(vertical = 2.dp)
                            ) {
                                itemsIndexed(detectedSubjects) { pos, subj ->
                                    val checked = subj.index in selectedSubjectIndices
                                    val thumb = remember(subj.previewBitmap) { subj.previewBitmap.asImageBitmap() }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (checked) AppColors.CardBg else AppColors.BgPaper,
                                        border = BorderStroke(
                                            if (checked) 1.5.dp else 1.dp,
                                            if (checked) AppColors.Terracotta else AppColors.BorderHairline
                                        ),
                                        modifier = Modifier
                                            .width(96.dp)
                                            .clickable(enabled = !isApplying) {
                                                selectedSubjectIndices = if (checked) {
                                                    selectedSubjectIndices - subj.index
                                                } else {
                                                    selectedSubjectIndices + subj.index
                                                }
                                            }
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(AppColors.MutedSurface)
                                            ) {
                                                Image(
                                                    bitmap = thumb,
                                                    contentDescription = "피사체 ${pos + 1}",
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(4.dp)
                                                        .size(18.dp)
                                                        .clip(CircleShape)
                                                        .background(if (checked) AppColors.Terracotta else Color.White.copy(alpha = 0.9f))
                                                        .border(1.dp, if (checked) AppColors.Terracotta else AppColors.BorderHairline, CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (checked) {
                                                        Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(11.dp))
                                                    }
                                                }
                                            }
                                            Text(
                                                text = "피사체 ${pos + 1}",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (checked) AppColors.InkPrimary else AppColors.InkSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { if (!isDetectingSubjects && !isApplying) onDetectSubjects() },
                                enabled = !isDetectingSubjects && !isApplying,
                                border = BorderStroke(1.dp, AppColors.BorderHairline),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(44.dp)
                            ) {
                                Text("다시 찾기", fontSize = 12.sp, color = AppColors.InkPrimary)
                            }
                            Button(
                                onClick = { onApplySelectedSubjects(selectedSubjectIndices) },
                                enabled = selectedSubjectIndices.isNotEmpty() && !isApplying && !isDetectingSubjects,
                                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Terracotta),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                if (isApplying) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Text(
                                        text = "선택한 피사체만 저장 (${selectedSubjectIndices.size})",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    CutoutEditorTab.MANUAL_ERASE -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, AppColors.BorderHairline, RoundedCornerShape(14.dp))
                                .pointerInput(cutoutBitmap, brushSizeIndex, isApplying) {
                                    if (isApplying) return@pointerInput
                                    awaitEachGesture {
                                        val boxW = size.width.toFloat().coerceAtLeast(1f)
                                        val boxH = size.height.toFloat().coerceAtLeast(1f)
                                        val bmpW = cutoutBitmap.width.toFloat().coerceAtLeast(1f)
                                        val bmpH = cutoutBitmap.height.toFloat().coerceAtLeast(1f)
                                        val scale = min(boxW / bmpW, boxH / bmpH)
                                        val drawW = bmpW * scale
                                        val drawH = bmpH * scale
                                        val offsetX = (boxW - drawW) / 2f
                                        val offsetY = (boxH - drawH) / 2f

                                        fun toNorm(pos: Offset): Pair<Float, Float> {
                                            val nx = ((pos.x - offsetX) / drawW).coerceIn(0f, 1f)
                                            val ny = ((pos.y - offsetY) / drawH).coerceIn(0f, 1f)
                                            return nx to ny
                                        }

                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        down.consume()
                                        activeErasePoints.clear()
                                        activeErasePoints.add(toNorm(down.position))

                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val pressed = event.changes.firstOrNull { it.pressed } ?: break
                                            pressed.consume()
                                            val nextPt = toNorm(pressed.position)
                                            val lastPt = activeErasePoints.lastOrNull()
                                            if (lastPt == null || hypot(nextPt.first - lastPt.first, nextPt.second - lastPt.second) > 0.002f) {
                                                activeErasePoints.add(nextPt)
                                            }
                                        }

                                        if (activeErasePoints.isNotEmpty()) {
                                            eraseStrokes.add(
                                                ManualEraseStroke(
                                                    points = activeErasePoints.toList(),
                                                    radiusFraction = brushFraction
                                                )
                                            )
                                            activeErasePoints.clear()
                                        }
                                    }
                                }
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cellPx = 14.dp.toPx()
                                val light = Color(0xFFF3EFEA)
                                val dark = Color(0xFFE7E1D9)
                                val cols = (size.width / cellPx).toInt() + 1
                                val rows = (size.height / cellPx).toInt() + 1
                                for (r in 0 until rows) {
                                    for (c in 0 until cols) {
                                        drawRect(
                                            color = if ((r + c) % 2 == 0) light else dark,
                                            topLeft = Offset(c * cellPx, r * cellPx),
                                            size = Size(cellPx + 0.5f, cellPx + 0.5f)
                                        )
                                    }
                                }
                            }

                            Image(
                                bitmap = cutoutImageBitmap,
                                contentDescription = "직접 지우기 대상",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )

                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val boxW = size.width.coerceAtLeast(1f)
                                val boxH = size.height.coerceAtLeast(1f)
                                val bmpW = cutoutBitmap.width.toFloat().coerceAtLeast(1f)
                                val bmpH = cutoutBitmap.height.toFloat().coerceAtLeast(1f)
                                val scale = min(boxW / bmpW, boxH / bmpH)
                                val drawW = bmpW * scale
                                val drawH = bmpH * scale
                                val offsetX = (boxW - drawW) / 2f
                                val offsetY = (boxH - drawH) / 2f
                                val minDrawDim = min(drawW, drawH)
                                val highlightColor = Color(0xFFD94A3D).copy(alpha = 0.52f)

                                fun drawNormalizedStroke(points: List<Pair<Float, Float>>, radiusFrac: Float) {
                                    if (points.isEmpty()) return
                                    val radiusPx = (radiusFrac * minDrawDim).coerceAtLeast(4f)
                                    if (points.size == 1) {
                                        val p = points[0]
                                        drawCircle(
                                            color = highlightColor,
                                            radius = radiusPx,
                                            center = Offset(offsetX + p.first * drawW, offsetY + p.second * drawH)
                                        )
                                    } else {
                                        val path = Path().apply {
                                            val p0 = points[0]
                                            moveTo(offsetX + p0.first * drawW, offsetY + p0.second * drawH)
                                            for (i in 1 until points.size) {
                                                val pi = points[i]
                                                lineTo(offsetX + pi.first * drawW, offsetY + pi.second * drawH)
                                            }
                                        }
                                        drawPath(
                                            path = path,
                                            color = highlightColor,
                                            style = Stroke(
                                                width = radiusPx * 2f,
                                                cap = StrokeCap.Round,
                                                join = StrokeJoin.Round
                                            )
                                        )
                                    }
                                }

                                eraseStrokes.forEach { stroke ->
                                    drawNormalizedStroke(stroke.points, stroke.radiusFraction)
                                }
                                if (activeErasePoints.isNotEmpty()) {
                                    drawNormalizedStroke(activeErasePoints, brushFraction)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "브러시 크기",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AppColors.InkSecondary
                            )
                            BrushPresets.forEachIndexed { idx, preset ->
                                val selected = idx == brushSizeIndex
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) AppColors.Terracotta else AppColors.CardBg,
                                    border = if (selected) null else BorderStroke(1.dp, AppColors.BorderHairline),
                                    modifier = Modifier.clickable(enabled = !isApplying) { brushSizeIndex = idx }
                                ) {
                                    Text(
                                        text = preset.label,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White else AppColors.InkPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = "${eraseStrokes.size}곳 표시",
                                fontSize = 11.sp,
                                color = AppColors.InkSecondary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { if (eraseStrokes.isNotEmpty()) eraseStrokes.removeAt(eraseStrokes.lastIndex) },
                                enabled = eraseStrokes.isNotEmpty() && !isApplying,
                                border = BorderStroke(1.dp, AppColors.BorderHairline),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(44.dp)
                            ) {
                                Text("되돌리기", fontSize = 12.sp, color = AppColors.InkPrimary)
                            }
                            OutlinedButton(
                                onClick = { eraseStrokes.clear() },
                                enabled = eraseStrokes.isNotEmpty() && !isApplying,
                                border = BorderStroke(1.dp, AppColors.BorderHairline),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(44.dp)
                            ) {
                                Text("초기화", fontSize = 12.sp, color = AppColors.InkPrimary)
                            }
                            Button(
                                onClick = { onApplyManualErase(eraseStrokes.toList()) },
                                enabled = eraseStrokes.isNotEmpty() && !isApplying,
                                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Terracotta),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                if (isApplying) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Text(
                                        text = "지우고 저장",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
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
