package com.entryway.runway.ui.components

import android.graphics.Bitmap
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.entryway.runway.media.ManualEraseStroke
import com.entryway.runway.ui.theme.AppColors
import kotlin.math.hypot
import kotlin.math.min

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
    bitmap: Bitmap,
    dateLabel: String,
    isApplying: Boolean,
    onDismiss: () -> Unit,
    onApply: (List<ManualEraseStroke>) -> Unit
) {
    val strokes = remember(bitmap) { mutableStateListOf<ManualEraseStroke>() }
    val activePoints = remember(bitmap) { mutableStateListOf<Pair<Float, Float>>() }
    var brushSizeIndex by remember { mutableIntStateOf(1) }
    val brushFraction = BrushPresets[brushSizeIndex].radiusFraction
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }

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
                            text = "필요 없는 부분 지우기",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.InkPrimary
                        )
                        Text(
                            text = "$dateLabel · 지울 곳을 손가락으로 문질러 표시하세요",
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

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, AppColors.BorderHairline, RoundedCornerShape(14.dp))
                        .pointerInput(bitmap, brushSizeIndex, isApplying) {
                            if (isApplying) return@pointerInput
                            awaitEachGesture {
                                val boxW = size.width.toFloat().coerceAtLeast(1f)
                                val boxH = size.height.toFloat().coerceAtLeast(1f)
                                val bmpW = bitmap.width.toFloat().coerceAtLeast(1f)
                                val bmpH = bitmap.height.toFloat().coerceAtLeast(1f)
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
                                activePoints.clear()
                                val firstPt = toNorm(down.position)
                                activePoints.add(firstPt)

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val pressed = event.changes.firstOrNull { it.pressed } ?: break
                                    pressed.consume()
                                    val nextPt = toNorm(pressed.position)
                                    val lastPt = activePoints.lastOrNull()
                                    if (lastPt == null || hypot(nextPt.first - lastPt.first, nextPt.second - lastPt.second) > 0.002f) {
                                        activePoints.add(nextPt)
                                    }
                                }

                                if (activePoints.isNotEmpty()) {
                                    strokes.add(
                                        ManualEraseStroke(
                                            points = activePoints.toList(),
                                            radiusFraction = brushFraction
                                        )
                                    )
                                    activePoints.clear()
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
                        bitmap = imageBitmap,
                        contentDescription = "추가 누끼 편집 대상",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val boxW = size.width.coerceAtLeast(1f)
                        val boxH = size.height.coerceAtLeast(1f)
                        val bmpW = bitmap.width.toFloat().coerceAtLeast(1f)
                        val bmpH = bitmap.height.toFloat().coerceAtLeast(1f)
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

                        strokes.forEach { stroke ->
                            drawNormalizedStroke(stroke.points, stroke.radiusFraction)
                        }
                        if (activePoints.isNotEmpty()) {
                            drawNormalizedStroke(activePoints, brushFraction)
                        }
                    }
                }

                // Brush Size Selector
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
                        text = "${strokes.size}곳 표시",
                        fontSize = 11.sp,
                        color = AppColors.InkSecondary
                    )
                }

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                        enabled = strokes.isNotEmpty() && !isApplying,
                        border = BorderStroke(1.dp, AppColors.BorderHairline),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(44.dp)
                    ) {
                        Text("되돌리기", fontSize = 12.sp, color = AppColors.InkPrimary)
                    }
                    OutlinedButton(
                        onClick = { strokes.clear() },
                        enabled = strokes.isNotEmpty() && !isApplying,
                        border = BorderStroke(1.dp, AppColors.BorderHairline),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(44.dp)
                    ) {
                        Text("초기화", fontSize = 12.sp, color = AppColors.InkPrimary)
                    }
                    Button(
                        onClick = { onApply(strokes.toList()) },
                        enabled = strokes.isNotEmpty() && !isApplying,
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
