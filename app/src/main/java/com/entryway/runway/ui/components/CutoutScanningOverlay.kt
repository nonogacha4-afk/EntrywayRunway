package com.entryway.runway.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.entryway.runway.ui.theme.AppColors
import kotlinx.coroutines.delay

private val CutoutMirrorCaptions = listOf(
    "오늘 코디 실루엣 찾는 중… ✂",
    "옷 주름·신발 끝선 다듬는 중…",
    "종이 스티커 테두리 오리는 중…",
    "현관 런웨이 착장 거의 완성!"
)

@Composable
fun CutoutScanningOverlay(
    modelProgress: Float?,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "cutoutScan")
    val scanY by transition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scanY"
    )
    val dashPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 40f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dashPhase"
    )

    var captionIdx by remember { mutableIntStateOf(0) }
    LaunchedEffect(modelProgress == null) {
        if (modelProgress == null) {
            while (true) {
                delay(1100L)
                captionIdx = (captionIdx + 1) % CutoutMirrorCaptions.size
            }
        }
    }

    val activeCaption = if (modelProgress != null) {
        "고품질 누끼 AI 최초 1회 받는 중… ${(modelProgress * 100).toInt()}%"
    } else {
        CutoutMirrorCaptions[captionIdx]
    }

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(color = Color.Black.copy(alpha = 0.28f))

            val inset = 12.dp.toPx()
            val frameW = (size.width - inset * 2).coerceAtLeast(1f)
            val frameH = (size.height - inset * 2).coerceAtLeast(1f)

            drawRoundRect(
                color = Color(0xFFFFFDF9).copy(alpha = 0.92f),
                topLeft = Offset(inset, inset),
                size = Size(frameW, frameH),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                style = Stroke(
                    width = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), dashPhase)
                )
            )

            val yPx = size.height * scanY
            val bandHeight = (size.height * 0.14f).coerceAtLeast(24f)
            val bandTop = (yPx - bandHeight * 0.5f).coerceIn(0f, size.height)
            val bandEnd = (yPx + bandHeight * 0.5f).coerceIn(0f, size.height)

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        AppColors.Terracotta.copy(alpha = 0.36f),
                        Color(0xFFFFFDF9).copy(alpha = 0.28f),
                        Color.Transparent
                    ),
                    startY = bandTop,
                    endY = bandEnd
                ),
                topLeft = Offset(0f, bandTop),
                size = Size(size.width, (bandEnd - bandTop).coerceAtLeast(1f))
            )

            drawLine(
                color = AppColors.Terracotta,
                start = Offset(inset * 0.6f, yPx),
                end = Offset(size.width - inset * 0.6f, yPx),
                strokeWidth = 3.5.dp.toPx()
            )
            drawLine(
                color = Color(0xFFFFFDF9),
                start = Offset(inset * 0.6f, yPx),
                end = Offset(size.width - inset * 0.6f, yPx),
                strokeWidth = 1.5.dp.toPx()
            )
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color(0xFFFFFDF9).copy(alpha = 0.95f),
            border = BorderStroke(1.dp, AppColors.BorderHairline),
            shadowElevation = 4.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(
                    color = AppColors.Terracotta,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = activeCaption,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
