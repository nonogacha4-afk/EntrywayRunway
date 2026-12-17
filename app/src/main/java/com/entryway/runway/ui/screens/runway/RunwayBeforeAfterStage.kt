package com.entryway.runway.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed as rowItemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.entryway.runway.data.OutfitRecord
import com.entryway.runway.data.RunwayLookItem
import com.entryway.runway.ui.components.OutfitRecordVisual
import com.entryway.runway.ui.components.rememberDrawableId
import com.entryway.runway.ui.theme.AppColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToInt

internal enum class CurtainPickTarget {
    NONE,
    BEFORE,
    NOW
}

@Composable
internal fun CompactCurtainCard(
    tag: String,
    dateText: String,
    record: OutfitRecord,
    selected: Boolean,
    accent: Boolean,
    onClick: () -> Unit
) {
    val weatherIconRes = rememberDrawableId(
        when (record.weatherKey) {
            "sun" -> "ic_weather_sun"
            "rain" -> "ic_weather_rain"
            "snow" -> "ic_weather_snow"
            "cloud" -> "ic_weather_cloud"
            else -> null
        }
    )
    val metaLine = listOfNotNull(
        record.tempC?.let { "${it}°" },
        record.locationLabel
    ).joinToString(" · ")

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = when {
            accent -> AppColors.Terracotta.copy(alpha = 0.92f)
            selected -> Color.White
            else -> Color.White.copy(alpha = 0.90f)
        },
        border = when {
            accent -> null
            selected -> BorderStroke(1.5.dp, AppColors.Terracotta)
            else -> BorderStroke(1.dp, AppColors.BorderHairline)
        },
        modifier = Modifier
            .widthIn(min = 96.dp, max = 148.dp)
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = "$tag · $dateText",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (accent) Color.White else AppColors.InkPrimary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            if (metaLine.isNotEmpty() || weatherIconRes != 0) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (weatherIconRes != 0) {
                        Image(
                            painter = painterResource(weatherIconRes),
                            contentDescription = record.weatherLabel,
                            colorFilter = if (accent) ColorFilter.tint(Color.White) else null,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                    if (metaLine.isNotEmpty()) {
                        Text(
                            text = metaLine,
                            fontSize = 9.sp,
                            color = if (accent) Color.White.copy(alpha = 0.92f) else AppColors.InkSecondary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun BeforeAfterCurtainStage(
    looks: List<RunwayLookItem>,
    monochromeBefore: Boolean,
    onJumpToCalendarDate: (YearMonth, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var beforeIdx by remember(looks.size) { mutableIntStateOf(0) }
    var afterIdx by remember(looks.size) { mutableIntStateOf(looks.lastIndex.coerceAtLeast(1)) }
    val safeBefore = beforeIdx.coerceIn(0, looks.lastIndex)
    val safeAfter = afterIdx.coerceIn(0, looks.lastIndex)
    val firstLook = looks[safeBefore]
    val latestLook = looks[safeAfter]

    var pickingTarget by remember { mutableStateOf(CurtainPickTarget.NONE) }
    var autoScan by remember { mutableStateOf(false) }
    var splitFrac by remember { mutableFloatStateOf(0.5f) }
    var lastHalfSide by remember { mutableIntStateOf(0) }
    val splitAnim = remember { Animatable(0.5f) }

    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val curtainIconId = rememberDrawableId("ic_runway_curtain")

    val bwMatrix = remember { ColorMatrix().apply { setToSaturation(0f) } }
    val bwFilter = remember { ColorFilter.colorMatrix(bwMatrix) }

    val beforeBmp by produceState<ImageBitmap?>(initialValue = null, firstLook) {
        value = withContext(Dispatchers.IO) { decodeLookBitmap(firstLook.record) }
    }
    val afterBmp by produceState<ImageBitmap?>(initialValue = null, latestLook) {
        value = withContext(Dispatchers.IO) { decodeLookBitmap(latestLook.record) }
    }

    LaunchedEffect(autoScan) {
        if (autoScan) {
            splitAnim.snapTo(splitFrac)
            while (autoScan) {
                splitAnim.animateTo(0.14f, tween(2100, easing = FastOutSlowInEasing))
                splitFrac = splitAnim.value
                delay(220)
                splitAnim.animateTo(0.86f, tween(2100, easing = FastOutSlowInEasing))
                splitFrac = splitAnim.value
                delay(220)
            }
        }
    }
    if (autoScan) {
        splitFrac = splitAnim.value
    }

    val d1 = runCatching { firstLook.yearMonth.atDay(firstLook.record.day) }.getOrNull()
    val d2 = runCatching { latestLook.yearMonth.atDay(latestLook.record.day) }.getOrNull()
    val elapsedDays = if (d1 != null && d2 != null) abs(ChronoUnit.DAYS.between(d1, d2)) else 0L

    BoxWithConstraints(
        modifier = modifier.pointerInput(Unit) {
            detectHorizontalDragGestures(
                onDragStart = { autoScan = false },
                onHorizontalDrag = { _, dragAmount ->
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val next = (splitFrac + dragAmount / w).coerceIn(0.08f, 0.92f)
                    val side = if (next >= 0.5f) 1 else -1
                    if (lastHalfSide != 0 && side != lastHalfSide) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    lastHalfSide = side
                    splitFrac = next
                }
            )
        }
    ) {
        val totalW = maxWidth
        val splitXPx = with(density) { (totalW * splitFrac).toPx() }

        // Right / NOW Vivid Color Layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 18.dp, end = 18.dp, top = 42.dp, bottom = 54.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            if (afterBmp != null) {
                Image(
                    bitmap = afterBmp!!,
                    contentDescription = "현재 코디",
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.BottomCenter,
                    modifier = Modifier.fillMaxHeight(0.92f)
                )
            } else {
                OutfitRecordVisual(
                    record = latestLook.record,
                    contentDescription = "현재 코디",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxHeight(0.92f)
                )
            }
        }

        // Left / BEFORE Monochrome Film -> Vivid Color Reveal Layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    clipRect(left = 0f, top = 0f, right = size.width * splitFrac, bottom = size.height) {
                        this@drawWithContent.drawContent()
                    }
                }
                .padding(start = 18.dp, end = 18.dp, top = 42.dp, bottom = 54.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            if (beforeBmp != null) {
                Image(
                    bitmap = beforeBmp!!,
                    contentDescription = "이전 코디",
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.BottomCenter,
                    colorFilter = if (monochromeBefore) bwFilter else null,
                    modifier = Modifier.fillMaxHeight(0.92f)
                )
            } else {
                OutfitRecordVisual(
                    record = firstLook.record,
                    contentDescription = "이전 코디",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxHeight(0.92f)
                )
            }
        }

        // Vertical Curtain Divider Line + Handle
        Box(
            modifier = Modifier
                .offset { IntOffset(splitXPx.roundToInt(), 0) }
                .width(1.5.dp)
                .fillMaxHeight()
                .background(Color.White.copy(alpha = 0.90f))
        )
        Surface(
            shape = CircleShape,
            color = Color.White,
            shadowElevation = 4.dp,
            border = BorderStroke(1.5.dp, AppColors.Terracotta),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset { IntOffset((splitXPx - with(density) { 16.dp.toPx() }).roundToInt(), 0) }
                .size(32.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (curtainIconId != 0) {
                    Image(
                        painter = painterResource(curtainIconId),
                        contentDescription = "좌우 비교",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Single Compact Top Capsule: +N DAYS | 자동
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color(0xFF1F1915).copy(alpha = 0.72f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp)
                .height(28.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (elapsedDays > 0) "+${elapsedDays} DAYS" else "SAME DAY",
                    fontFamily = FontFamily.Serif,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = Color(0xFFFFFBF4),
                    maxLines = 1,
                    softWrap = false
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(10.dp)
                        .background(Color.White.copy(alpha = 0.35f))
                )
                Text(
                    text = if (autoScan) "자동 중" else "자동 스캔",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (autoScan) Color(0xFFFFB299) else Color.White.copy(alpha = 0.90f),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.clickable { autoScan = !autoScan }
                )
            }
        }

        // Clean Bottom Corner Cards (Tap to pick date or jump to Calendar)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            CompactCurtainCard(
                tag = "BEFORE",
                dateText = "${firstLook.yearMonth.monthValue}.${"%02d".format(firstLook.record.day)}",
                record = firstLook.record,
                selected = pickingTarget == CurtainPickTarget.BEFORE,
                accent = false,
                onClick = {
                    pickingTarget = if (pickingTarget == CurtainPickTarget.BEFORE) CurtainPickTarget.NONE else CurtainPickTarget.BEFORE
                }
            )
            CompactCurtainCard(
                tag = "NOW",
                dateText = "${latestLook.yearMonth.monthValue}.${"%02d".format(latestLook.record.day)}",
                record = latestLook.record,
                selected = pickingTarget == CurtainPickTarget.NOW,
                accent = true,
                onClick = {
                    pickingTarget = if (pickingTarget == CurtainPickTarget.NOW) CurtainPickTarget.NONE else CurtainPickTarget.NOW
                }
            )
        }

        // Inline Date Picker Strip with Direct Calendar Jump
        androidx.compose.animation.AnimatedVisibility(
            visible = pickingTarget != CurtainPickTarget.NONE,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            val pickedItem = if (pickingTarget == CurtainPickTarget.BEFORE) firstLook else latestLook
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White.copy(alpha = 0.97f),
                border = BorderStroke(1.dp, AppColors.BorderHairline),
                shadowElevation = 6.dp
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (pickingTarget == CurtainPickTarget.BEFORE) "과거 날짜 변경" else "현재 날짜 변경",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.InkPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${pickedItem.yearMonth.monthValue}.${pickedItem.record.day} 달력 보기",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.Terracotta,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.clickable {
                                    pickingTarget = CurtainPickTarget.NONE
                                    onJumpToCalendarDate(pickedItem.yearMonth, pickedItem.record.day)
                                }
                            )
                            Text(
                                text = "닫기",
                                fontSize = 11.sp,
                                color = AppColors.InkSecondary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.clickable { pickingTarget = CurtainPickTarget.NONE }
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowItemsIndexed(looks) { idx, item ->
                            val selected = if (pickingTarget == CurtainPickTarget.BEFORE) idx == safeBefore else idx == safeAfter
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) AppColors.Terracotta else AppColors.MutedSurface,
                                modifier = Modifier
                                    .height(28.dp)
                                    .clickable {
                                        if (pickingTarget == CurtainPickTarget.BEFORE) beforeIdx = idx else afterIdx = idx
                                        pickingTarget = CurtainPickTarget.NONE
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                    Text(
                                        text = "${item.yearMonth.year % 100}.${item.yearMonth.monthValue}.${item.record.day}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White else AppColors.InkPrimary,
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
    }
}
