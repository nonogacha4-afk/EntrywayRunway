package com.entryway.runway.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.entryway.runway.R
import com.entryway.runway.ui.theme.AppColors
import kotlinx.coroutines.delay

private val CutoutMirrorCaptionPool = listOf(
    "오늘 등원룩 찰떡이네~ 실루엣 따는 중!",
    "가위질 장인 소환! 신발 끈까지 깔끔하게~",
    "현관 배경 슬쩍 치우고 주인공만 모시는 중",
    "이 구역 패셔니스타 출근 도장 찍고 있어요",
    "꼬마 모델 포즈가 화보급인데요? 다듬는 중!",
    "종이 스티커 흰 테두리 예쁘게 두르는 중…",
    "바닥 무늬 탈출! 공중부양 스티커 제작 중",
    "신발 코디까지 놓칠 수 없지~ 밑창 스캔 중",
    "오늘 OOTD 점수 만점! 달력 자리 비워두세요",
    "머리카락 한 올까지 꼼꼼하게 오려내는 중",
    "소매 끝 주름까지 스튜디오급으로 살리는 중!",
    "현관이 런웨이가 되는 마법, 90% 진행 중…",
    "선글라스라도 낀 듯 힙한 핏감 포착 완료!",
    "엄마 아빠 미소 버튼 ON! 스티커 구워지는 중",
    "배경 정리 요정 출동! 쓱싹쓱싹 가위질 중",
    "달력에 붙이면 딱 귀여울 사이즈로 재단 중!",
    "컬러감 너무 좋다~ 색감 100% 보존해서 오리는 중",
    "가방 끈·옷깃 디테일까지 정밀 스캔 중이에요",
    "오늘 착장 기록해두면 내년 이맘때 감동 2배!",
    "쓱— 싹— 보이지 않는 디지털 가위가 달리는 중",
    "현관 조명도 오늘 코디를 돕고 있네요, 마무리 중!",
    "종이인형 놀이하듯 톡! 떼어내는 중이에요",
    "다이어리 꾸미기 장인처럼 테두리 컷팅 중…",
    "이 룩, 5년 성장 쇼에 꼭 넣어야겠어요!",
    "신발이랑 양말 매치까지 깔끔히 살려드릴게요",
    "한 땀 한 땀 스티커 공방 풀가동 중입니다~",
    "지금쯤이면 거의 다 오렸을 거예요! 두근두근",
    "오늘 바람 불어도 현관 런웨이는 완벽 보존!",
    "반짝이는 코디 실루엣만 쏙 골라 담는 중",
    "작은 단추 하나까지 정교하게 분리 중이에요",
    "곧 달력 위에서 톡! 튀어오를 준비 완료!",
    "탭하면 다른 멘트도 구경할 수 있어요!"
)

fun randomCutoutCaptions(): List<String> = CutoutMirrorCaptionPool.shuffled()

@Composable
fun CutoutScanningOverlay(
    modelProgress: Float?,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "cutoutScan")
    val scanY by transition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.88f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scanY"
    )
    val scissorX by transition.animateFloat(
        initialValue = 0.06f,
        targetValue = 0.86f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scissorX"
    )
    val scissorTilt by transition.animateFloat(
        initialValue = -10f,
        targetValue = 12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 420, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scissorTilt"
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

    val shuffledCaptions = remember { randomCutoutCaptions() }
    var captionIdx by remember { mutableIntStateOf(0) }
    LaunchedEffect(modelProgress == null) {
        if (modelProgress == null) {
            while (true) {
                delay(1500L)
                captionIdx = (captionIdx + 1) % shuffledCaptions.size
            }
        }
    }

    val activeCaption = if (modelProgress != null) {
        "고품질 누끼 AI 최초 1회 받는 중… ${(modelProgress * 100).toInt()}%"
    } else {
        shuffledCaptions[captionIdx]
    }

    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier) {
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }
        val scissorSizeDp = 34.dp
        val scissorSizePx = with(density) { scissorSizeDp.toPx() }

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

        // Gliding Google Flow Craft Scissors along the scan line
        Image(
            painter = painterResource(id = R.drawable.ic_cutout_scissors),
            contentDescription = "오리는 가위",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(scissorSizeDp)
                .graphicsLayer {
                    translationX = (wPx * scissorX).coerceIn(8f, (wPx - scissorSizePx - 8f).coerceAtLeast(8f))
                    translationY = (hPx * scanY - scissorSizePx * 0.5f).coerceIn(8f, (hPx - scissorSizePx - 8f).coerceAtLeast(8f))
                    rotationZ = scissorTilt
                }
        )

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color(0xFFFFFDF9).copy(alpha = 0.96f),
            border = BorderStroke(1.dp, AppColors.BorderHairline),
            shadowElevation = 4.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .clickable(enabled = modelProgress == null) {
                    captionIdx = (captionIdx + 1) % shuffledCaptions.size
                }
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
