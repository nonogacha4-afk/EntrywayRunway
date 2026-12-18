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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.entryway.runway.R
import com.entryway.runway.ui.theme.AppColors
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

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
    "쓱— 싹— 종이인형 가위가 테두리를 도는 중",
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

private data class PaperScrap(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var rot: Float,
    var vRot: Float,
    var sizePx: Float,
    var life: Float,
    val maxLife: Float,
    val color: Color
)

private val ScrapColors = listOf(
    Color(0xFFFFFDF9),
    Color(0xFFC86D44),
    Color(0xFFF4D5C2),
    Color(0xFFE8C47C)
)

@Composable
fun CutoutScanningOverlay(
    modelProgress: Float?,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "paperCut")
    val perimeterT by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "perimeterT"
    )
    val snipWiggle by transition.animateFloat(
        initialValue = -12f,
        targetValue = 12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 280, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "snipWiggle"
    )
    val dashPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 40f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = LinearEasing),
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
        val insetPx = with(density) { 14.dp.toPx() }
        val scissorSizeDp = 38.dp
        val scissorSizePx = with(density) { scissorSizeDp.toPx() }

        val left = insetPx
        val top = insetPx
        val right = (wPx - insetPx).coerceAtLeast(left + 1f)
        val bottom = (hPx - insetPx).coerceAtLeast(top + 1f)

        val (sx, sy, headingDeg) = when {
            perimeterT < 0.25f -> {
                val u = perimeterT / 0.25f
                Triple(left + (right - left) * u, top, 0f)
            }
            perimeterT < 0.50f -> {
                val u = (perimeterT - 0.25f) / 0.25f
                Triple(right, top + (bottom - top) * u, 90f)
            }
            perimeterT < 0.75f -> {
                val u = (perimeterT - 0.50f) / 0.25f
                Triple(right - (right - left) * u, bottom, 180f)
            }
            else -> {
                val u = (perimeterT - 0.75f) / 0.25f
                Triple(left, bottom - (bottom - top) * u, 270f)
            }
        }

        // Paper-doll confetti scraps fluttering off the cutting scissor tip
        val scraps = remember {
            MutableList(24) { idx ->
                PaperScrap(
                    x = -999f,
                    y = -999f,
                    vx = 0f,
                    vy = 0f,
                    rot = Random.nextFloat() * 360f,
                    vRot = (Random.nextFloat() - 0.5f) * 320f,
                    sizePx = 10f + Random.nextFloat() * 9f,
                    life = (idx / 24f) * 0.9f,
                    maxLife = 0.75f + Random.nextFloat() * 0.45f,
                    color = ScrapColors[idx % ScrapColors.size]
                )
            }
        }
        var frameTick by remember { mutableLongStateOf(0L) }
        LaunchedEffect(wPx, hPx) {
            while (true) {
                delay(33L)
                val dt = 0.033f
                scraps.forEach { s ->
                    s.life += dt
                    if (s.life >= s.maxLife || s.x < -100f) {
                        val angle = Random.nextFloat() * 2f * PI.toFloat()
                        val speed = 45f + Random.nextFloat() * 90f
                        s.x = sx
                        s.y = sy
                        s.vx = cos(angle) * speed
                        s.vy = sin(angle) * speed - 35f
                        s.life = 0f
                    } else {
                        s.vy += 260f * dt
                        s.vx *= 0.985f
                        s.x += s.vx * dt
                        s.y += s.vy * dt
                        s.rot += s.vRot * dt
                    }
                }
                frameTick++
            }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val unusedTick = frameTick
            drawRect(color = Color.Black.copy(alpha = 0.22f))

            val frameW = (right - left).coerceAtLeast(1f)
            val frameH = (bottom - top).coerceAtLeast(1f)

            drawRoundRect(
                color = Color(0xFFFFFDF9).copy(alpha = 0.95f),
                topLeft = Offset(left, top),
                size = Size(frameW, frameH),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                style = Stroke(
                    width = 2.4.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 10f), dashPhase)
                )
            )

            // Active warm scissor cut glow spot
            drawCircle(
                color = AppColors.Terracotta.copy(alpha = 0.42f),
                radius = 20.dp.toPx(),
                center = Offset(sx, sy)
            )

            // Rotating paper scraps falling off the blade
            scraps.forEach { p ->
                val alpha = (1f - (p.life / p.maxLife)).coerceIn(0f, 1f)
                if (alpha > 0.04f && p.x > -50f) {
                    rotate(degrees = p.rot, pivot = Offset(p.x, p.y)) {
                        drawRoundRect(
                            color = p.color.copy(alpha = alpha),
                            topLeft = Offset(p.x - p.sizePx * 0.5f, p.y - p.sizePx * 0.35f),
                            size = Size(p.sizePx, p.sizePx * 0.65f),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                }
            }
            if (unusedTick < 0) Unit
        }

        // Subtle Lottie vector sparkle accent around the craft scanning perimeter
        val sparkleComposition by rememberLottieComposition(
            LottieCompositionSpec.RawRes(R.raw.lottie_cutout_sparkle)
        )
        val sparkleProgress by animateLottieCompositionAsState(
            composition = sparkleComposition,
            iterations = LottieConstants.IterateForever
        )
        if (sparkleComposition != null) {
            LottieAnimation(
                composition = sparkleComposition,
                progress = { sparkleProgress },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 12.dp, end = 12.dp)
                    .size(46.dp)
            )
        }

        // Gliding 360° Perimeter Google Flow Craft Scissors
        Image(
            painter = painterResource(id = R.drawable.ic_cutout_scissors),
            contentDescription = "종이인형 오리는 가위",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(scissorSizeDp)
                .graphicsLayer {
                    translationX = (sx - scissorSizePx * 0.5f).coerceIn(0f, (wPx - scissorSizePx).coerceAtLeast(0f))
                    translationY = (sy - scissorSizePx * 0.5f).coerceIn(0f, (hPx - scissorSizePx).coerceAtLeast(0f))
                    rotationZ = headingDeg + snipWiggle
                }
        )

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color(0xFFFFFDF9).copy(alpha = 0.96f),
            border = BorderStroke(1.dp, AppColors.BorderHairline),
            shadowElevation = 4.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 12.dp, vertical = 10.dp)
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
