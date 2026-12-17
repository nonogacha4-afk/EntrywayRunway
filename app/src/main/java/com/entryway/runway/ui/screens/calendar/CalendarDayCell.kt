package com.entryway.runway.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.entryway.runway.R
import com.entryway.runway.data.OutfitRecord
import com.entryway.runway.data.SaveType
import com.entryway.runway.media.LocationWeatherInfo
import com.entryway.runway.ui.components.OutfitRecordVisual
import com.entryway.runway.ui.components.rememberDrawableId
import com.entryway.runway.ui.theme.AppColors

internal data class DayCellParams(
    val day: Int,
    val isSunday: Boolean,
    val isSaturday: Boolean,
    val record: OutfitRecord?,
    val selectedWeatherInfo: LocationWeatherInfo?,
    val themeId: String,
    val uiColors: CalendarUiColors,
    val tiltState: State<Offset>,
    val isSelected: Boolean,
    val isJustLanded: Boolean,
    val isDraggingSource: Boolean,
    val isDropTarget: Boolean,
    val willSwap: Boolean,
    val isProcessingBgCutout: Boolean
)

@Composable
internal fun CalendarDayCell(
    params: DayCellParams,
    onBoundsUpdated: (Rect) -> Unit,
    onTap: () -> Unit,
    onEmptyLongPress: () -> Unit,
    onDragStart: (Offset) -> Unit,
    onDragDelta: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val day = params.day
    val isSunday = params.isSunday
    val isSaturday = params.isSaturday
    val record = params.record
    val selectedWeatherInfo = params.selectedWeatherInfo
    val themeId = params.themeId
    val uiColors = params.uiColors
    val tiltState = params.tiltState
    val isSelected = params.isSelected
    val isJustLanded = params.isJustLanded
    val isDraggingSource = params.isDraggingSource
    val isDropTarget = params.isDropTarget
    val willSwap = params.willSwap
    val isProcessingBgCutout = params.isProcessingBgCutout
    var cellWindowTopLeft by remember { mutableStateOf(Offset.Zero) }
    val scale by animateFloatAsState(
        targetValue = if (isJustLanded) 1.09f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "cellLand"
    )
    val selectLift by animateFloatAsState(
        targetValue = if (isSelected) 1.035f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "cellLift"
    )
    val highlightWash = when {
        isDropTarget || isProcessingBgCutout -> uiColors.accentSoft.copy(alpha = 0.45f)
        isSelected -> uiColors.accentSoft.copy(alpha = 0.36f)
        else -> Color.Transparent
    }
    val cellShape = if (themeId == "pixel") RoundedCornerShape(6.dp) else RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = selectLift
                scaleY = selectLift
                if (isSelected) {
                    val tVal = tiltState.value
                    translationX = tVal.x * 2.2.dp.toPx()
                    translationY = tVal.y * 1.4.dp.toPx()
                }
            }
            .onGloballyPositioned { coords ->
                val b = coords.boundsInWindow()
                cellWindowTopLeft = Offset(b.left, b.top)
                onBoundsUpdated(b)
            }
            .then(
                if (record != null) {
                    Modifier
                        .clickable { onTap() }
                        .pointerInput(day, record) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { localOffset ->
                                    onDragStart(cellWindowTopLeft + localOffset)
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    onDragDelta(dragAmount)
                                },
                                onDragEnd = { onDragEnd() },
                                onDragCancel = { onDragCancel() }
                            )
                        }
                } else {
                    @OptIn(ExperimentalFoundationApi::class)
                    Modifier.combinedClickable(
                        onClick = onTap,
                        onLongClick = onEmptyLongPress
                    )
                }
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(cellShape)
                .background(highlightWash)
                .alpha(if (isDraggingSource) 0.35f else 1f)
                .padding(horizontal = 2.dp, vertical = 2.dp)
        ) {
            // Hand-lettered day numeral with zero square border/box
            Text(
                text = day.toString(),
                fontFamily = StorybookHandFont,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = when {
                    isSelected -> uiColors.accentPrimary
                    isSunday -> uiColors.sundayColor
                    isSaturday -> uiColors.saturdayColor
                    else -> uiColors.inkPrimary
                },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 3.dp, top = 0.dp)
            )

            if (record != null && !isProcessingBgCutout && !isDropTarget && record.weatherKey != null) {
                val cellWeatherIcon = rememberDrawableId(
                    when (record.weatherKey) {
                        "sun" -> "ic_weather_sun"
                        "cloud" -> "ic_weather_cloud"
                        "rain" -> "ic_weather_rain"
                        "snow" -> "ic_weather_snow"
                        else -> null
                    }
                )
                if (cellWeatherIcon != 0) {
                    Image(
                        painter = painterResource(cellWeatherIcon),
                        contentDescription = record.weatherLabel,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 2.dp, end = 2.dp)
                            .size(11.dp)
                    )
                }
            }

            if (isProcessingBgCutout) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_cutout_scissors),
                        contentDescription = "누끼 중",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(20.dp)
                    )
                    CircularProgressIndicator(
                        color = AppColors.Terracotta,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            if (isDropTarget) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = AppColors.Terracotta,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = if (willSwap) "바꾸기" else "이동",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }

            if (record != null) {
                // Soft painted ground shadow right under feet on the weekly runway line
                Canvas(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 1.dp)
                        .fillMaxWidth(0.60f)
                        .height(5.dp)
                ) {
                    drawOval(color = uiColors.inkPrimary.copy(alpha = 0.14f))
                }
                OutfitRecordVisual(
                    record = record,
                    contentDescription = "${day}일 코디",
                    contentScale = if (record.saveType == SaveType.CUTOUT) ContentScale.Fit else ContentScale.Crop,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 2.dp)
                        .fillMaxWidth(0.95f)
                        .fillMaxHeight((0.86f * scale).coerceIn(0.1f, 1.0f))
                )
            } else if (isSelected && selectedWeatherInfo?.tempC != null) {
                val selWeatherIcon = rememberDrawableId(
                    when (selectedWeatherInfo.weatherKey) {
                        "sun" -> "ic_weather_sun"
                        "cloud" -> "ic_weather_cloud"
                        "rain" -> "ic_weather_rain"
                        "snow" -> "ic_weather_snow"
                        else -> "ic_weather_sun"
                    }
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(top = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    if (selWeatherIcon != 0) {
                        Image(
                            painter = painterResource(selWeatherIcon),
                            contentDescription = selectedWeatherInfo.weatherLabel,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = "${selectedWeatherInfo.tempC}°",
                        fontFamily = StorybookHandFont,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = uiColors.inkSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}
