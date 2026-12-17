package com.entryway.runway.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.entryway.runway.data.OutfitRecord
import com.entryway.runway.data.RunwayLookItem
import com.entryway.runway.data.SaveType
import com.entryway.runway.ui.components.OutfitRecordVisual
import com.entryway.runway.ui.components.PaperDollStand
import com.entryway.runway.ui.components.rememberDrawableId
import com.entryway.runway.ui.theme.AppColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.time.YearMonth

internal enum class GrowthCompareMode(val label: String) {
    CURTAIN("비포 & 애프터"),
    RULER("키 눈금자"),
    TIMELAPSE("성장 필름")
}

@Composable
internal fun GrowthHeightRulerStage(
    looks: List<RunwayLookItem>,
    onJumpToCalendarDate: (YearMonth, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val drawProgress = remember(looks.size) { Animatable(0f) }
    LaunchedEffect(looks.size) {
        drawProgress.snapTo(0f)
        drawProgress.animateTo(1f, tween(950, easing = FastOutSlowInEasing))
    }

    val headTopFracs by produceState<List<Float>>(
        initialValue = List(looks.size) { 0.14f },
        looks
    ) {
        value = withContext(Dispatchers.IO) {
            looks.map { item -> measureCutoutHeadTopFrac(item.record) }
        }
    }

    val latestLook = looks.lastOrNull()
    val wIconId = rememberDrawableId(
        when (latestLook?.record?.weatherKey) {
            "sun" -> "ic_weather_sun"
            "rain" -> "ic_weather_rain"
            "snow" -> "ic_weather_snow"
            "cloud" -> "ic_weather_cloud"
            else -> null
        }
    )

    Box(modifier = modifier) {
        // Quiet top-left weather & location summary
        if (latestLook != null) {
            val summary = listOfNotNull(
                latestLook.record.tempC?.let { "${it}°" },
                latestLook.record.locationLabel
            ).joinToString(" · ")
            if (summary.isNotEmpty() || wIconId != 0) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, AppColors.BorderHairline),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .height(24.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (wIconId != 0) {
                            Image(
                                painter = painterResource(wIconId),
                                contentDescription = null,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                        if (summary.isNotEmpty()) {
                            Text(
                                text = summary,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AppColors.InkPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // Architectural Pencil Height Ruler + Real Measured Head Curve
        Canvas(modifier = Modifier.fillMaxSize()) {
            val p = drawProgress.value
            val axisX = size.width - 20.dp.toPx()
            val bottomY = size.height - 28.dp.toPx()
            val topY = 14.dp.toPx()
            val currentTop = bottomY - (bottomY - topY) * p

            drawLine(
                color = Color(0xFFFAF6F0).copy(alpha = 0.72f),
                start = Offset(axisX, bottomY),
                end = Offset(axisX, currentTop),
                strokeWidth = 1.4.dp.toPx()
            )
            val tickCount = 10
            for (i in 0..tickCount) {
                val frac = i.toFloat() / tickCount
                if (frac > p) break
                val y = bottomY - (bottomY - topY) * frac
                val major = i % 2 == 0
                val tickW = if (major) 12.dp.toPx() else 6.dp.toPx()
                drawLine(
                    color = Color(0xFFFAF6F0).copy(alpha = if (major) 0.78f else 0.45f),
                    start = Offset(axisX - tickW, y),
                    end = Offset(axisX, y),
                    strokeWidth = if (major) 1.3.dp.toPx() else 0.9.dp.toPx()
                )
                if (major && i > 0) {
                    drawLine(
                        color = Color(0xFFFAF6F0).copy(alpha = 0.14f),
                        start = Offset(12.dp.toPx(), y),
                        end = Offset(axisX - tickW - 6.dp.toPx(), y),
                        strokeWidth = 0.7.dp.toPx()
                    )
                }
            }

            if (looks.size >= 2 && p > 0.25f) {
                val standHeight = (size.height - 26.dp.toPx()) * 0.80f
                val standTopBase = size.height - 26.dp.toPx() - standHeight
                val colW = size.width / looks.size
                val points = looks.indices.map { i ->
                    val cx = colW * (i + 0.5f)
                    val headFrac = headTopFracs.getOrElse(i) { 0.14f }
                    val hy = standTopBase + standHeight * headFrac
                    Offset(cx, hy)
                }
                val curveProgress = ((p - 0.25f) / 0.75f).coerceIn(0f, 1f)
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                for (i in 0 until points.lastIndex) {
                    val segThreshold = i.toFloat() / points.lastIndex
                    val segEndThreshold = (i + 1).toFloat() / points.lastIndex
                    if (curveProgress <= segThreshold) break
                    val segT = ((curveProgress - segThreshold) / (segEndThreshold - segThreshold)).coerceIn(0f, 1f)
                    val a = points[i]
                    val b = points[i + 1]
                    val curB = Offset(a.x + (b.x - a.x) * segT, a.y + (b.y - a.y) * segT)
                    drawLine(
                        color = Color(0xFFC75B39).copy(alpha = 0.90f),
                        start = a,
                        end = curB,
                        strokeWidth = 2.dp.toPx(),
                        pathEffect = dashEffect
                    )
                }
                points.forEachIndexed { idx, pt ->
                    if (curveProgress >= idx.toFloat() / points.lastIndex.coerceAtLeast(1)) {
                        drawCircle(color = Color.White, radius = 4.dp.toPx(), center = pt)
                        drawCircle(color = Color(0xFFC75B39), radius = 2.6.dp.toPx(), center = pt)
                    }
                }
            }
        }

        // Strict single-line date pill under each cutout (zero text wrapping!)
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.Bottom
        ) {
            looks.forEachIndexed { idx, item ->
                val isLast = idx == looks.lastIndex
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    PaperDollStand(
                        record = item.record,
                        landingKey = "${item.yearMonth}_${item.record.day}",
                        phaseOffset = idx * 1.2f,
                        modifier = Modifier.fillMaxHeight(0.80f)
                    )
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isLast) AppColors.Terracotta else Color.White.copy(alpha = 0.92f),
                        border = if (isLast) null else BorderStroke(1.dp, AppColors.BorderHairline),
                        modifier = Modifier
                            .height(22.dp)
                            .clickable { onJumpToCalendarDate(item.yearMonth, item.record.day) }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 7.dp)) {
                            Text(
                                text = "${item.yearMonth.monthValue}.${item.record.day}",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isLast) Color.White else AppColors.InkPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun GrowthFilmTimelapseStage(
    looks: List<RunwayLookItem>,
    onJumpToCalendarDate: (YearMonth, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val predecoded by produceState<List<Pair<RunwayLookItem, ImageBitmap?>>>(
        initialValue = emptyList(),
        looks
    ) {
        value = withContext(Dispatchers.IO) {
            looks.map { it to decodeLookBitmap(it.record) }
        }
    }

    var activeIdx by remember(looks.size) { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(true) }

    LaunchedEffect(looks.size, playing) {
        if (playing && looks.size > 1) {
            while (true) {
                delay(1650)
                activeIdx = (activeIdx + 1) % looks.size
            }
        }
    }

    val safeIdx = if (looks.isEmpty()) 0 else activeIdx % looks.size
    val currentLook = looks[safeIdx]
    val scalePulse by animateFloatAsState(
        targetValue = 0.94f + 0.06f * (safeIdx.toFloat() / looks.lastIndex.coerceAtLeast(1)),
        animationSpec = tween(1400, easing = FastOutSlowInEasing),
        label = "timelapse_growth_scale"
    )

    val wIconId = rememberDrawableId(
        when (currentLook.record.weatherKey) {
            "sun" -> "ic_weather_sun"
            "rain" -> "ic_weather_rain"
            "snow" -> "ic_weather_snow"
            "cloud" -> "ic_weather_cloud"
            else -> null
        }
    )

    Box(modifier = modifier) {
        Crossfade(
            targetState = safeIdx,
            animationSpec = tween(720, easing = FastOutSlowInEasing),
            label = "growth_film_crossfade",
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 46.dp)
                .graphicsLayer {
                    scaleX = scalePulse
                    scaleY = scalePulse
                }
        ) { idx ->
            val pair = predecoded.getOrNull(idx)
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                val bmp = pair?.second
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = "성장 필름",
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.BottomCenter,
                        modifier = Modifier.fillMaxHeight(0.92f)
                    )
                } else {
                    OutfitRecordVisual(
                        record = looks[idx].record,
                        contentDescription = "성장 필름",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxHeight(0.92f)
                    )
                }
            }
        }

        // Clean bottom bar inside Timelapse
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val metaText = listOfNotNull(
                "${currentLook.yearMonth.year % 100}.${currentLook.yearMonth.monthValue}.${currentLook.record.day}",
                currentLook.record.tempC?.let { "${it}°" },
                currentLook.record.locationLabel
            ).joinToString(" · ")

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = AppColors.Terracotta.copy(alpha = 0.94f),
                modifier = Modifier
                    .height(28.dp)
                    .widthIn(max = 185.dp)
                    .clickable { onJumpToCalendarDate(currentLook.yearMonth, currentLook.record.day) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (wIconId != 0) {
                        Image(
                            painter = painterResource(wIconId),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(Color.White),
                            modifier = Modifier.size(11.dp)
                        )
                    }
                    Text(
                        text = metaText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.White.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, AppColors.BorderHairline),
                modifier = Modifier
                    .height(28.dp)
                    .clickable { playing = !playing }
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 11.dp)) {
                    Text(
                        text = if (playing) "일시정지" else "필름 재생",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.InkPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

internal fun decodeLookBitmap(rec: OutfitRecord): ImageBitmap? {
    val path = if (rec.saveType == SaveType.CUTOUT) rec.cutoutPath ?: rec.originalPath else rec.originalPath ?: rec.cutoutPath
    if (path.isNullOrBlank() || !File(path).exists()) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    val maxD = maxOf(bounds.outWidth, bounds.outHeight)
    var sample = 1
    while (maxD / sample > 1200) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
}

internal fun measureCutoutHeadTopFrac(rec: OutfitRecord): Float {
    val path = rec.cutoutPath ?: return 0.14f
    if (!File(path).exists()) return 0.14f
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    val sample = (maxOf(bounds.outWidth, bounds.outHeight) / 256).coerceAtLeast(1)
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    val bmp = BitmapFactory.decodeFile(path, opts) ?: return 0.14f
    val w = bmp.width
    val h = bmp.height
    if (w <= 0 || h <= 0) return 0.14f
    val rowPixels = IntArray(w)
    for (y in 0 until h) {
        bmp.getPixels(rowPixels, 0, w, 0, y, w, 1)
        for (x in 0 until w step 2) {
            if ((rowPixels[x] ushr 24) > 36) {
                return (y.toFloat() / h).coerceIn(0.04f, 0.55f)
            }
        }
    }
    return 0.14f
}
