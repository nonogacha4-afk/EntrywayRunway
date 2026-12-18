package com.entryway.runway.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.entryway.runway.domain.BrushEditorHistory
import com.entryway.runway.media.ManualEraseStroke
import com.entryway.runway.media.SmartStrokeMode
import com.entryway.runway.media.SmartTouchStroke
import com.entryway.runway.ui.theme.AppColors
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

private enum class ClipperToolMode {
    ADD,
    SUBTRACT,
    ERASE
}

private data class BrushPreset(
    val label: String,
    val radiusFraction: Float
)

private val BrushPresets = listOf(
    BrushPreset("작", 0.024f),
    BrushPreset("중", 0.046f),
    BrushPreset("대", 0.082f)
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
    onPrepareAiSession: () -> Unit,
    onRunAiTouchStrokes: (List<SmartTouchStroke>) -> Unit,
    onApplySmartAi: (List<ManualEraseStroke>) -> Unit,
    onApplyManualErase: (List<ManualEraseStroke>) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    var toolMode by remember(originalBitmap) { mutableStateOf(ClipperToolMode.ADD) }
    var stickerPreviewMode by remember(originalBitmap) { mutableStateOf(false) }

    val smartStrokes = remember(originalBitmap) { mutableStateListOf<SmartTouchStroke>() }
    val activeSmartPoints = remember(originalBitmap) { mutableStateListOf<Pair<Float, Float>>() }
    var eraseHistory by remember(originalBitmap) { mutableStateOf(BrushEditorHistory()) }
    val eraseStrokes = eraseHistory.strokes
    val activeErasePoints = remember(originalBitmap) { mutableStateListOf<Pair<Float, Float>>() }
    var brushFraction by remember(originalBitmap) { mutableFloatStateOf(BrushPresets[1].radiusFraction) }
    var activeEraseCursorPos by remember { mutableStateOf<Offset?>(null) }

    val currentToolMode by rememberUpdatedState(toolMode)
    val currentBrushFraction by rememberUpdatedState(brushFraction)
    val currentIsApplying by rememberUpdatedState(isApplying)
    val currentOnRunAiTouch by rememberUpdatedState(onRunAiTouchStrokes)

    var hadLiftOnce by remember(originalBitmap) { mutableStateOf(false) }
    LaunchedEffect(aiPreviewMatte) {
        if (aiPreviewMatte != null && !hadLiftOnce) {
            hadLiftOnce = true
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        } else if (aiPreviewMatte == null) {
            hadLiftOnce = false
            stickerPreviewMode = false
        }
    }

    LaunchedEffect(originalBitmap) {
        onPrepareAiSession()
    }

    val activeSourceBitmap = if (aiPreviewMatte != null || toolMode != ClipperToolMode.ERASE) {
        originalBitmap
    } else {
        cutoutBitmap
    }
    val originalImageBitmap = remember(originalBitmap) { originalBitmap.asImageBitmap() }
    val cutoutImageBitmap = remember(cutoutBitmap) { cutoutBitmap.asImageBitmap() }

    val liftScale by animateFloatAsState(
        targetValue = if (aiPreviewMatte != null && !stickerPreviewMode) 1.045f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
        label = "clipper_lift_scale"
    )
    val shimmerTransition = rememberInfiniteTransition(label = "clipper_shimmer")
    val glowAlpha by shimmerTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(animation = tween(900), repeatMode = RepeatMode.Reverse),
        label = "clipper_glow_alpha"
    )

    // Render lifted foreground cutout with luminous paper rim directly from current matte + erase strokes
    val liftedSubjectBitmap = remember(originalBitmap, aiPreviewMatte, aiPreviewWidth, aiPreviewHeight, eraseStrokes.size, stickerPreviewMode) {
        if (aiPreviewMatte == null || aiPreviewWidth <= 0 || aiPreviewHeight <= 0) {
            null
        } else {
            buildLiftedPreviewBitmap(
                source = originalBitmap,
                matte = aiPreviewMatte,
                matteW = aiPreviewWidth,
                matteH = aiPreviewHeight,
                eraseStrokes = eraseStrokes,
                stickerRim = stickerPreviewMode
            )?.asImageBitmap()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.74f))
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
                .padding(10.dp)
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
                            text = "꾹 눌러 피사체 따기 (SAM 2.1)",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.InkPrimary
                        )
                        val subtitle = when {
                            aiPreviewMatte != null -> "$dateLabel · 떠오른 부분을 '+ 추가 / - 빼기 / 지우개'로 다듬어 보세요"
                            toolMode == ClipperToolMode.ERASE -> "$dateLabel · 지울 부분을 손가락으로 문질러 주세요"
                            else -> "$dateLabel · 아이 위를 콕 찍거나 꾹 누르면 쏙 떠올라요"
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

                if (aiModelProgress != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "SAM 2.1 AI 모델 준비 중 (${(aiModelProgress * 100).roundToInt()}% · 약 78MB, 최초 1회)...",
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

                // Unified Interactive Clipper Stage
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, AppColors.BorderHairline, RoundedCornerShape(16.dp))
                        .background(if (stickerPreviewMode || (aiPreviewMatte == null && toolMode == ClipperToolMode.ERASE)) AppColors.MutedSurface else Color(0xFF1E1B18))
                        .pointerInput(activeSourceBitmap) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                if (currentIsApplying) return@awaitEachGesture
                                down.consume()

                                val boxW = size.width.toFloat().coerceAtLeast(1f)
                                val boxH = size.height.toFloat().coerceAtLeast(1f)
                                val bmpW = activeSourceBitmap.width.toFloat().coerceAtLeast(1f)
                                val bmpH = activeSourceBitmap.height.toFloat().coerceAtLeast(1f)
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

                                val modeAtDown = currentToolMode
                                if (modeAtDown == ClipperToolMode.ERASE) {
                                    activeErasePoints.clear()
                                    activeErasePoints.add(toNorm(down.position))
                                    activeEraseCursorPos = down.position
                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val pressed = event.changes.firstOrNull { it.pressed } ?: break
                                            pressed.consume()
                                            activeEraseCursorPos = pressed.position
                                            val nextPt = toNorm(pressed.position)
                                            val lastPt = activeErasePoints.lastOrNull()
                                            if (lastPt == null || hypot(nextPt.first - lastPt.first, nextPt.second - lastPt.second) > 0.002f) {
                                                activeErasePoints.add(nextPt)
                                            }
                                        }
                                    } finally {
                                        activeEraseCursorPos = null
                                    }
                                    if (activeErasePoints.isNotEmpty()) {
                                        eraseHistory = eraseHistory.push(
                                            ManualEraseStroke(
                                                points = activeErasePoints.toList(),
                                                radiusFraction = BrushEditorHistory.clampBrushFraction(currentBrushFraction)
                                            )
                                        )
                                        activeErasePoints.clear()
                                    }
                                } else {
                                    activeSmartPoints.clear()
                                    activeSmartPoints.add(toNorm(down.position))
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val pressed = event.changes.firstOrNull { it.pressed } ?: break
                                        pressed.consume()
                                        val nextPt = toNorm(pressed.position)
                                        val lastPt = activeSmartPoints.lastOrNull()
                                        if (lastPt == null || hypot(nextPt.first - lastPt.first, nextPt.second - lastPt.second) > 0.006f) {
                                            activeSmartPoints.add(nextPt)
                                        }
                                    }
                                    if (activeSmartPoints.isNotEmpty()) {
                                        val strokeMode = if (modeAtDown == ClipperToolMode.ADD) {
                                            SmartStrokeMode.POSITIVE
                                        } else {
                                            SmartStrokeMode.NEGATIVE
                                        }
                                        smartStrokes.add(
                                            SmartTouchStroke(
                                                mode = strokeMode,
                                                points = activeSmartPoints.toList()
                                            )
                                        )
                                        activeSmartPoints.clear()
                                        currentOnRunAiTouch(smartStrokes.toList())
                                    }
                                }
                            }
                        }
                ) {
                    if (stickerPreviewMode || (aiPreviewMatte == null && toolMode == ClipperToolMode.ERASE)) {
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
                    }

                    if (!stickerPreviewMode) {
                        val baseImg = if (aiPreviewMatte == null && toolMode == ClipperToolMode.ERASE) {
                            cutoutImageBitmap
                        } else {
                            originalImageBitmap
                        }
                        Image(
                            bitmap = baseImg,
                            contentDescription = "원본 사진",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Dim background & lift subject smoothly when SAM 2.1 finds the silhouette
                    if (liftedSubjectBitmap != null) {
                        if (!stickerPreviewMode) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.58f))
                            )
                        }
                        Image(
                            bitmap = liftedSubjectBitmap,
                            contentDescription = "떠오른 피사체 미리보기",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = liftScale
                                    scaleY = liftScale
                                    alpha = if (!stickerPreviewMode) 0.94f + 0.06f * glowAlpha else 1f
                                }
                        )
                    }

                    // Draw user points / erase strokes overlay
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val boxW = size.width.coerceAtLeast(1f)
                        val boxH = size.height.coerceAtLeast(1f)
                        val bmpW = activeSourceBitmap.width.toFloat().coerceAtLeast(1f)
                        val bmpH = activeSourceBitmap.height.toFloat().coerceAtLeast(1f)
                        val scale = min(boxW / bmpW, boxH / bmpH)
                        val drawW = bmpW * scale
                        val drawH = bmpH * scale
                        val offsetX = (boxW - drawW) / 2f
                        val offsetY = (boxH - drawH) / 2f
                        val minDrawDim = min(drawW, drawH)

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
                                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }

                        fun drawErase(pts: List<Pair<Float, Float>>, radiusFrac: Float) {
                            if (pts.isEmpty()) return
                            val radiusPx = BrushEditorHistory.brushRadiusPx(radiusFrac, drawW, drawH)
                            val c = Color(0xFFD94A3D).copy(alpha = 0.48f)
                            if (pts.size == 1) {
                                drawCircle(
                                    color = c,
                                    radius = radiusPx,
                                    center = Offset(offsetX + pts[0].first * drawW, offsetY + pts[0].second * drawH)
                                )
                            } else {
                                val path = Path().apply {
                                    moveTo(offsetX + pts[0].first * drawW, offsetY + pts[0].second * drawH)
                                    for (i in 1 until pts.size) {
                                        lineTo(offsetX + pts[i].first * drawW, offsetY + pts[i].second * drawH)
                                    }
                                }
                                drawPath(
                                    path = path,
                                    color = c,
                                    style = Stroke(width = radiusPx * 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }

                        if (!stickerPreviewMode) {
                            smartStrokes.forEach { drawSmart(it.points, it.mode) }
                            if (activeSmartPoints.isNotEmpty()) {
                                val m = if (toolMode == ClipperToolMode.SUBTRACT) SmartStrokeMode.NEGATIVE else SmartStrokeMode.POSITIVE
                                drawSmart(activeSmartPoints, m)
                            }
                        }
                        if (aiPreviewMatte == null || stickerPreviewMode || activeErasePoints.isNotEmpty()) {
                            if (aiPreviewMatte == null) {
                                eraseStrokes.forEach { drawErase(it.points, it.radiusFraction) }
                            }
                            if (activeErasePoints.isNotEmpty()) {
                                drawErase(activeErasePoints, brushFraction)
                            }
                        }
                        if (toolMode == ClipperToolMode.ERASE) {
                            activeEraseCursorPos?.let { cursor ->
                                val liveRadius = BrushEditorHistory.brushRadiusPx(brushFraction, drawW, drawH)
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.92f),
                                    radius = liveRadius,
                                    center = cursor,
                                    style = Stroke(width = 3.dp.toPx())
                                )
                                drawCircle(
                                    color = Color(0xFFD94A3D).copy(alpha = 0.92f),
                                    radius = liveRadius,
                                    center = cursor,
                                    style = Stroke(width = 1.5.dp.toPx())
                                )
                            }
                        }
                    }

                    if (aiPreviewMatte == null && smartStrokes.isEmpty() && eraseStrokes.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.68f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "아이를 콕 찍거나 꾹 누르면 쏙 떠올라요",
                                fontSize = 11.5.sp,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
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
                                    text = if (isRunningAiTouch) "SAM 2.1 경계 계산 중..." else "AI가 사진 분석 중...",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppColors.InkPrimary
                                )
                            }
                        }
                    }
                }

                // Mode Switcher Row: + 추가 / - 빼기 / 지우개 / 스티커 보기
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val addActive = toolMode == ClipperToolMode.ADD
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (addActive) Color(0xFF2E8B57) else AppColors.CardBg,
                        border = if (addActive) null else BorderStroke(1.dp, AppColors.BorderHairline),
                        modifier = Modifier.clickable(enabled = !isApplying) {
                            toolMode = ClipperToolMode.ADD
                            stickerPreviewMode = false
                        }
                    ) {
                        Text(
                            text = "+ 추가",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (addActive) Color.White else AppColors.InkPrimary,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }

                    val subActive = toolMode == ClipperToolMode.SUBTRACT
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (subActive) Color(0xFFD94A3D) else AppColors.CardBg,
                        border = if (subActive) null else BorderStroke(1.dp, AppColors.BorderHairline),
                        modifier = Modifier.clickable(enabled = !isApplying) {
                            toolMode = ClipperToolMode.SUBTRACT
                            stickerPreviewMode = false
                        }
                    ) {
                        Text(
                            text = "- 빼기",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (subActive) Color.White else AppColors.InkPrimary,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }

                    val eraseActive = toolMode == ClipperToolMode.ERASE
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (eraseActive) AppColors.Terracotta else AppColors.CardBg,
                        border = if (eraseActive) null else BorderStroke(1.dp, AppColors.BorderHairline),
                        modifier = Modifier.clickable(enabled = !isApplying) {
                            toolMode = ClipperToolMode.ERASE
                        }
                    ) {
                        Text(
                            text = "지우개",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (eraseActive) Color.White else AppColors.InkPrimary,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    if (eraseActive) {
                        BrushPresets.forEach { preset ->
                            val selected = abs(brushFraction - preset.radiusFraction) < 0.008f
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) AppColors.Terracotta else AppColors.CardBg,
                                border = if (selected) null else BorderStroke(1.dp, AppColors.BorderHairline),
                                modifier = Modifier.clickable(enabled = !isApplying) {
                                    brushFraction = preset.radiusFraction
                                }
                            ) {
                                Text(
                                    text = preset.label,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else AppColors.InkPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    } else if (aiPreviewMatte != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (stickerPreviewMode) AppColors.InkPrimary else AppColors.CardBg,
                            border = BorderStroke(1.dp, AppColors.BorderHairline),
                            modifier = Modifier.clickable(enabled = !isApplying) {
                                stickerPreviewMode = !stickerPreviewMode
                            }
                        ) {
                            Text(
                                text = if (stickerPreviewMode) "원본 보기" else "스티커 보기",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (stickerPreviewMode) Color.White else AppColors.InkPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                if (toolMode == ClipperToolMode.ERASE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "크기",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AppColors.InkSecondary
                        )
                        Slider(
                            value = brushFraction,
                            onValueChange = {
                                brushFraction = BrushEditorHistory.clampBrushFraction(it)
                            },
                            valueRange = BrushEditorHistory.MIN_BRUSH_FRACTION..BrushEditorHistory.MAX_BRUSH_FRACTION,
                            enabled = !isApplying,
                            colors = SliderDefaults.colors(
                                thumbColor = AppColors.Terracotta,
                                activeTrackColor = AppColors.Terracotta
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(26.dp)
                        )
                    }
                }

                // Bottom Action Row
                val hasWork = aiPreviewMatte != null || eraseStrokes.isNotEmpty()
                val canUndoAny = (toolMode == ClipperToolMode.ERASE && eraseHistory.canUndo) ||
                    smartStrokes.isNotEmpty() || eraseHistory.canUndo

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            if (toolMode == ClipperToolMode.ERASE && eraseHistory.canUndo) {
                                eraseHistory = eraseHistory.undo()
                            } else if (smartStrokes.isNotEmpty()) {
                                smartStrokes.removeAt(smartStrokes.lastIndex)
                                onRunAiTouchStrokes(smartStrokes.toList())
                            } else if (eraseHistory.canUndo) {
                                eraseHistory = eraseHistory.undo()
                            }
                        },
                        enabled = canUndoAny && !isApplying,
                        border = BorderStroke(1.dp, AppColors.BorderHairline),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(44.dp)
                    ) {
                        Text("되돌리기", fontSize = 11.5.sp, color = AppColors.InkPrimary)
                    }
                    OutlinedButton(
                        onClick = { eraseHistory = eraseHistory.redo() },
                        enabled = eraseHistory.canRedo && !isApplying,
                        border = BorderStroke(1.dp, AppColors.BorderHairline),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(44.dp)
                    ) {
                        Text("다시", fontSize = 11.5.sp, color = AppColors.InkPrimary)
                    }
                    OutlinedButton(
                        onClick = {
                            smartStrokes.clear()
                            eraseHistory = eraseHistory.clear()
                            stickerPreviewMode = false
                            onRunAiTouchStrokes(emptyList())
                        },
                        enabled = (canUndoAny || eraseHistory.canRedo) && !isApplying,
                        border = BorderStroke(1.dp, AppColors.BorderHairline),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(44.dp)
                    ) {
                        Text("초기화", fontSize = 11.5.sp, color = AppColors.InkPrimary)
                    }
                    Button(
                        onClick = {
                            if (aiPreviewMatte != null) {
                                onApplySmartAi(eraseStrokes.toList())
                            } else {
                                onApplyManualErase(eraseStrokes.toList())
                            }
                        },
                        enabled = hasWork && !isApplying && !isRunningAiTouch,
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
                                text = "스티커로 저장",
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

private fun buildLiftedPreviewBitmap(
    source: Bitmap,
    matte: FloatArray,
    matteW: Int,
    matteH: Int,
    eraseStrokes: List<ManualEraseStroke>,
    stickerRim: Boolean
): Bitmap? {
    if (matte.size < matteW * matteH) return null

    // Preview scales to max 512px for ultra-fast interactive rendering
    val maxPreview = 512
    val sw = source.width
    val sh = source.height
    val ratio = min(1f, maxPreview.toFloat() / kotlin.math.max(sw, sh).coerceAtLeast(1))
    val pw = (sw * ratio).roundToInt().coerceAtLeast(1)
    val ph = (sh * ratio).roundToInt().coerceAtLeast(1)

    val scaledSrc = if (pw == sw && ph == sh) source else Bitmap.createScaledBitmap(source, pw, ph, true)
    val total = pw * ph
    val srcPixels = IntArray(total)
    scaledSrc.getPixels(srcPixels, 0, pw, 0, 0, pw, ph)
    if (scaledSrc !== source && !scaledSrc.isRecycled) scaledSrc.recycle()

    val eraseAlpha = if (eraseStrokes.isEmpty()) null else {
        val eBmp = Bitmap.createBitmap(pw, ph, Bitmap.Config.ARGB_8888)
        val eCanvas = android.graphics.Canvas(eBmp)
        val ePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.WHITE
            strokeCap = android.graphics.Paint.Cap.ROUND
            strokeJoin = android.graphics.Paint.Join.ROUND
        }
        val minDim = min(pw, ph).toFloat()
        for (stroke in eraseStrokes) {
            if (stroke.points.isEmpty()) continue
            val r = (stroke.radiusFraction * minDim).coerceAtLeast(2f)
            if (stroke.points.size == 1) {
                ePaint.style = android.graphics.Paint.Style.FILL
                eCanvas.drawCircle(stroke.points[0].first * pw, stroke.points[0].second * ph, r, ePaint)
            } else {
                ePaint.style = android.graphics.Paint.Style.STROKE
                ePaint.strokeWidth = r * 2f
                val p = android.graphics.Path().apply {
                    moveTo(stroke.points[0].first * pw, stroke.points[0].second * ph)
                    for (i in 1 until stroke.points.size) {
                        lineTo(stroke.points[i].first * pw, stroke.points[i].second * ph)
                    }
                }
                eCanvas.drawPath(p, ePaint)
            }
        }
        val arr = IntArray(total)
        eBmp.getPixels(arr, 0, pw, 0, 0, pw, ph)
        eBmp.recycle()
        arr
    }

    val fgMask = FloatArray(total)
    val sxScale = (matteW - 1).toFloat() / kotlin.math.max(1, pw - 1)
    val syScale = (matteH - 1).toFloat() / kotlin.math.max(1, ph - 1)
    for (y in 0 until ph) {
        val sy = y * syScale
        val y0 = sy.toInt().coerceIn(0, matteH - 1)
        val y1 = min(y0 + 1, matteH - 1)
        val wy = sy - y0
        val r0 = y0 * matteW
        val r1 = y1 * matteW
        for (x in 0 until pw) {
            val sx = x * sxScale
            val x0 = sx.toInt().coerceIn(0, matteW - 1)
            val x1 = min(x0 + 1, matteW - 1)
            val wx = sx - x0
            val p00 = matte[r0 + x0]
            val p10 = matte[r0 + x1]
            val p01 = matte[r1 + x0]
            val p11 = matte[r1 + x1]
            val prob = (p00 + (p10 - p00) * wx) + ((p01 + (p11 - p01) * wx) - (p00 + (p10 - p00) * wx)) * wy
            val idx = y * pw + x
            val er = eraseAlpha?.let { ((it[idx] ushr 24) and 0xFF) / 255f } ?: 0f
            fgMask[idx] = (prob * (1f - er)).coerceIn(0f, 1f)
        }
    }

    val outPixels = IntArray(total)
    val rimRadius = if (stickerRim) 6 else 3
    for (y in 0 until ph) {
        for (x in 0 until pw) {
            val idx = y * pw + x
            val m = fgMask[idx]
            if (m >= 0.48f) {
                val a = if (m >= 0.65f) 255 else (((m - 0.48f) / 0.17f) * 255f).roundToInt().coerceIn(0, 255)
                outPixels[idx] = (srcPixels[idx] and 0x00FFFFFF) or (a shl 24)
            } else {
                var nearFg = false
                val yMin = (y - rimRadius).coerceAtLeast(0)
                val yMax = (y + rimRadius).coerceAtMost(ph - 1)
                val xMin = (x - rimRadius).coerceAtLeast(0)
                val xMax = (x + rimRadius).coerceAtMost(pw - 1)
                loop@ for (ny in yMin..yMax) {
                    val row = ny * pw
                    for (nx in xMin..xMax) {
                        if (fgMask[row + nx] >= 0.55f) {
                            nearFg = true
                            break@loop
                        }
                    }
                }
                if (nearFg) {
                    outPixels[idx] = if (stickerRim) AndroidColor.argb(245, 255, 253, 249) else AndroidColor.argb(220, 255, 245, 232)
                }
            }
        }
    }
    return Bitmap.createBitmap(outPixels, pw, ph, Bitmap.Config.ARGB_8888)
}
