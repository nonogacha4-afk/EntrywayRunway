package com.entryway.runway.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.entryway.runway.R
import com.entryway.runway.data.CalendarThemeSpec
import com.entryway.runway.data.OutfitRecord
import com.entryway.runway.data.SaveType
import com.entryway.runway.data.SeasonPreset
import com.entryway.runway.ui.components.resolveDrawableId
import java.io.File
import kotlin.math.min

/**
 * Renders a high-resolution (1080x1620) frameless keepsake monthly poster
 * combining the Nano Banana 3 paper texture, active seamless stage artwork,
 * hero cutout, handwritten month & dates, and weekly runway lines.
 */
object MonthlyPosterExporter {

    fun renderMonthlyPosterBitmap(
        context: Context,
        season: SeasonPreset,
        theme: CalendarThemeSpec,
        records: Map<Int, OutfitRecord>,
        selectedDay: Int,
        @Suppress("UNUSED_PARAMETER") stickerBorderEnabled: Boolean
    ): Bitmap {
        val w = 1080
        val h = 1620
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgTopColor = theme.palette.bgTop.toInt()
        val inkPrimary = theme.palette.inkPrimary.toInt()
        val inkSecondary = theme.palette.inkSecondary.toInt()
        val accentPrimary = theme.palette.accentPrimary.toInt()
        val accentSoft = theme.palette.accentSoft.toInt()
        val sundayColor = theme.palette.sundayColor.toInt()
        val saturdayColor = theme.palette.saturdayColor.toInt()

        canvas.drawColor(bgTopColor)

        val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val isCloudCurtain = theme.id == "cloud_curtain"
        val bgResName = if (isCloudCurtain) "bg_cloud_curtain_sky" else "nb3_paper_canvas"
        val bgPaperResId = resolveDrawableId(context, bgResName)
        if (bgPaperResId != 0) {
            decodeScaledDrawable(context, bgPaperResId, 1080)?.let { paperBmp ->
                val pPaint = if (isCloudCurtain) imgPaint else Paint(imgPaint).apply { alpha = 140 }
                drawCenterCrop(canvas, paperBmp, RectF(0f, 0f, w.toFloat(), h.toFloat()), pPaint)
                paperBmp.recycle()
            }
        }

        val handBold = ResourcesCompat.getFont(context, R.font.gaegu_bold) ?: Typeface.DEFAULT_BOLD
        val handRegular = ResourcesCompat.getFont(context, R.font.gaegu_regular) ?: Typeface.DEFAULT

        // Header strip
        val padX = 56f
        val yearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondary
            textSize = 30f
            typeface = handRegular
        }
        canvas.drawText("${season.yearMonth.year}", padX, 74f, yearPaint)

        val monthText = "${season.monthNum}월"
        val monthPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimary
            textSize = 72f
            typeface = handBold
        }
        canvas.drawText(monthText, padX, 138f, monthPaint)
        val monthWidth = monthPaint.measureText(monthText)

        // Organic wavy hand-drawn accent underline below month title
        val underlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentSoft
            style = Paint.Style.STROKE
            strokeWidth = 9f
            strokeCap = Paint.Cap.ROUND
        }
        val underlineY = 152f
        val underlinePath = Path().apply {
            moveTo(padX - 4f, underlineY)
            cubicTo(
                padX + monthWidth * 0.35f, underlineY + 9f,
                padX + monthWidth * 0.72f, underlineY - 7f,
                padX + monthWidth + 12f, underlineY + 2f
            )
        }
        canvas.drawPath(underlinePath, underlinePaint)

        // Top-right monthly summary & weather tally
        val sunCnt = records.values.count { it.weatherKey == "sun" }
        val cloudCnt = records.values.count { it.weatherKey == "cloud" }
        val rainCnt = records.values.count { it.weatherKey == "rain" }
        val snowCnt = records.values.count { it.weatherKey == "snow" }
        val weatherSummary = buildList {
            if (sunCnt > 0) add("맑음 $sunCnt")
            if (cloudCnt > 0) add("흐림 $cloudCnt")
            if (rainCnt > 0) add("비 $rainCnt")
            if (snowCnt > 0) add("눈 $snowCnt")
        }.joinToString(" · ")

        val summaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimary
            textSize = 32f
            typeface = handBold
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("현관 런웨이 · ${records.size}일의 기록", w - padX, 108f, summaryPaint)
        if (weatherSummary.isNotEmpty()) {
            val subSummaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkSecondary
                textSize = 24f
                typeface = handRegular
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText(weatherSummary, w - padX, 142f, subSummaryPaint)
        }

        // Top frameless stage artwork (only when not already embedded in full sky canvas)
        val stageTop = 172f
        val stageBottom = 640f
        if (!isCloudCurtain) {
            val stageRect = RectF(0f, stageTop, w.toFloat(), stageBottom)
            val stageBgName = theme.drawableName ?: season.bgDrawableName
            val stageResId = resolveDrawableId(context, stageBgName)
            if (stageResId != 0) {
                decodeScaledDrawable(context, stageResId, 1280)?.let { bgBmp ->
                    drawCenterCrop(canvas, bgBmp, stageRect, imgPaint)
                    bgBmp.recycle()
                }
            }

            // Top edge seamless fade into canvas background
            val topFadePaint = Paint().apply {
                shader = LinearGradient(
                    0f, stageTop, 0f, stageTop + 60f,
                    bgTopColor, Color.TRANSPARENT, Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, stageTop, w.toFloat(), stageTop + 60f, topFadePaint)

            // Bottom edge seamless fade into open sketchbook canvas
            val bottomFadePaint = Paint().apply {
                shader = LinearGradient(
                    0f, stageBottom - 135f, 0f, stageBottom,
                    Color.TRANSPARENT, bgTopColor, Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, stageBottom - 135f, w.toFloat(), stageBottom, bottomFadePaint)

            // Subtle organic horizon curve beneath hero
            val horizonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(inkSecondary, 56)
                style = Paint.Style.STROKE
                strokeWidth = 3f
                strokeCap = Paint.Cap.ROUND
            }
            val horizonPath = Path().apply {
                moveTo(64f, stageBottom - 26f)
                quadTo(w * 0.5f, stageBottom - 44f, w - 64f, stageBottom - 24f)
            }
            canvas.drawPath(horizonPath, horizonPaint)
        }

        // Hero cutout on top stage horizon
        val heroRecord = records[selectedDay] ?: records.toSortedMap().values.lastOrNull()
        if (heroRecord != null) {
            loadRecordBitmap(heroRecord, maxDim = 680)?.let { heroBmp ->
                val maxHeroH = 390f
                val maxHeroW = 340f
                val scale = min(maxHeroW / heroBmp.width.coerceAtLeast(1), maxHeroH / heroBmp.height.coerceAtLeast(1))
                val dw = heroBmp.width * scale
                val dh = heroBmp.height * scale
                val footY = stageBottom - 30f
                val left = (w - dw) * 0.5f
                val top = footY - dh

                val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(46, 65, 50, 38)
                }
                canvas.drawOval(
                    RectF(w * 0.5f - dw * 0.34f, footY - 12f, w * 0.5f + dw * 0.34f, footY + 10f),
                    shadowPaint
                )
                canvas.drawBitmap(heroBmp, null, RectF(left, top, left + dw, footY), imgPaint)
                heroBmp.recycle()
            }
        }

        // Weekday row
        val gridLeft = 44f
        val gridRight = w - 44f
        val gridW = gridRight - gridLeft
        val colW = gridW / 7f
        val weekdayY = 698f
        val weekdays = listOf("일", "월", "화", "수", "목", "금", "토")
        val weekdayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 31f
            typeface = handBold
            textAlign = Paint.Align.CENTER
        }
        weekdays.forEachIndexed { col, label ->
            weekdayPaint.color = when (col) {
                0 -> sundayColor
                6 -> saturdayColor
                else -> inkSecondary
            }
            canvas.drawText(label, gridLeft + colW * (col + 0.5f), weekdayY, weekdayPaint)
        }

        if (!isCloudCurtain) {
            // Wavy watercolor divider below weekdays
            val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(accentPrimary, 120)
                style = Paint.Style.STROKE
                strokeWidth = 3.5f
                strokeCap = Paint.Cap.ROUND
            }
            val divY = 718f
            val divPath = Path().apply {
                moveTo(gridLeft, divY)
                val segs = 10
                val segW = gridW / segs
                for (i in 0 until segs) {
                    val x1 = gridLeft + segW * (i + 0.5f)
                    val x2 = gridLeft + segW * (i + 1f)
                    val cy = if (i % 2 == 0) divY + 5f else divY - 5f
                    quadTo(x1, cy, x2, divY)
                }
            }
            canvas.drawPath(divPath, divPaint)
        }

        // Cloud Curtain sprites + zero-grid organic layout
        val rowCount = ((season.leadingEmpty + season.daysInMonth + 6) / 7).coerceAtLeast(5)
        val gridTop = 732f
        val gridBottom = 1546f
        val rowH = (gridBottom - gridTop) / rowCount

        val dayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 26f
            typeface = handBold
        }
        val weatherIcons = mapOf(
            "sun" to decodeScaledDrawable(context, R.drawable.ic_weather_sun, 48),
            "cloud" to decodeScaledDrawable(context, R.drawable.ic_weather_cloud, 48),
            "rain" to decodeScaledDrawable(context, R.drawable.ic_weather_rain, 48),
            "snow" to decodeScaledDrawable(context, R.drawable.ic_weather_snow, 48)
        )
        val curtainClosedBmp = if (isCloudCurtain) decodeScaledDrawable(context, R.drawable.cloud_curtain_closed, 320) else null
        val curtainOpenBmp = if (isCloudCurtain) decodeScaledDrawable(context, R.drawable.cloud_curtain_open, 320) else null

        val runwayLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(inkSecondary, 44)
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
            strokeCap = Paint.Cap.ROUND
        }
        val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(accentSoft, 115)
        }
        val footShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(inkPrimary, 36)
        }

        for (rowIdx in 0 until rowCount) {
            val rowTop = gridTop + rowIdx * rowH
            val rowBottom = rowTop + rowH
            val lineY = rowBottom - 6f
            if (!isCloudCurtain) {
                canvas.drawLine(gridLeft + 10f, lineY, gridRight - 10f, lineY, runwayLinePaint)
            }

            for (colIdx in 0 until 7) {
                val slot = rowIdx * 7 + colIdx
                val day = slot - season.leadingEmpty + 1
                if (day < 1 || day > season.daysInMonth) continue

                val cellLeft = gridLeft + colIdx * colW
                val cellRight = cellLeft + colW
                val cellCx = cellLeft + colW * 0.5f
                val cellCy = rowTop + rowH * 0.55f
                val rec = records[day]

                if (day == selectedDay) {
                    if (isCloudCurtain) {
                        canvas.drawCircle(cellCx, cellCy, min(colW, rowH) * 0.44f, highlightPaint)
                    } else {
                        canvas.drawRoundRect(
                            RectF(cellLeft + 5f, rowTop + 4f, cellRight - 5f, rowBottom - 8f),
                            24f, 24f, highlightPaint
                        )
                    }
                }

                if (isCloudCurtain) {
                    val cBmp = if (rec != null) curtainOpenBmp else curtainClosedBmp
                    if (cBmp != null) {
                        val cwMax = colW - 6f
                        val chMax = rowH - 18f
                        val cs = min(cwMax / cBmp.width.coerceAtLeast(1), chMax / cBmp.height.coerceAtLeast(1))
                        val cdw = cBmp.width * cs
                        val cdh = cBmp.height * cs
                        val cleft = cellCx - cdw * 0.5f
                        val cbottom = rowBottom - 4f
                        val ctop = cbottom - cdh
                        canvas.drawBitmap(cBmp, null, RectF(cleft, ctop, cleft + cdw, cbottom), imgPaint)
                    }
                }

                dayPaint.color = when {
                    colIdx == 0 -> sundayColor
                    colIdx == 6 -> saturdayColor
                    else -> inkPrimary
                }
                canvas.drawText(day.toString(), cellLeft + 12f, rowTop + 29f, dayPaint)

                val wBmp = rec?.weatherKey?.let { weatherIcons[it] }
                if (wBmp != null) {
                    canvas.drawBitmap(
                        wBmp,
                        null,
                        RectF(cellRight - 36f, rowTop + 6f, cellRight - 8f, rowTop + 34f),
                        imgPaint
                    )
                }

                if (rec != null) {
                    loadRecordBitmap(rec, maxDim = 280)?.let { dayBmp ->
                        val availW = if (isCloudCurtain) colW * 0.68f else colW - 14f
                        val availH = if (isCloudCurtain) rowH * 0.72f else rowH - 36f
                        val s = min(availW / dayBmp.width.coerceAtLeast(1), availH / dayBmp.height.coerceAtLeast(1))
                        val dw = dayBmp.width * s
                        val dh = dayBmp.height * s
                        val dstLeft = cellCx - dw * 0.5f
                        val dstBottom = if (isCloudCurtain) rowBottom - 20f else lineY - 2f
                        val dstTop = dstBottom - dh

                        if (!isCloudCurtain) {
                            canvas.drawOval(
                                RectF(cellCx - dw * 0.30f, dstBottom - 6f, cellCx + dw * 0.30f, dstBottom + 5f),
                                footShadowPaint
                            )
                        }
                        canvas.drawBitmap(dayBmp, null, RectF(dstLeft, dstTop, dstLeft + dw, dstBottom), imgPaint)
                        dayBmp.recycle()
                    }
                }
            }
        }
        curtainClosedBmp?.recycle()
        curtainOpenBmp?.recycle()
        weatherIcons.values.forEach { it?.recycle() }

        // Subtle footer signature
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(inkSecondary, 180)
            textSize = 25f
            typeface = handRegular
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("현관 런웨이 · 우리 아이 매일의 기록", w * 0.5f, h - 28f, footerPaint)

        return bmp
    }

    private fun withAlpha(argb: Int, alpha: Int): Int {
        return Color.argb(alpha.coerceIn(0, 255), Color.red(argb), Color.green(argb), Color.blue(argb))
    }

    private fun decodeScaledDrawable(context: Context, resId: Int, targetMaxDim: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, opts)
        var sample = 1
        val maxOrig = maxOf(opts.outWidth, opts.outHeight)
        while (maxOrig / (sample * 2) >= targetMaxDim) {
            sample *= 2
        }
        return BitmapFactory.decodeResource(
            context.resources,
            resId,
            BitmapFactory.Options().apply { inSampleSize = sample }
        )
    }

    private fun loadRecordBitmap(record: OutfitRecord, maxDim: Int): Bitmap? {
        val path = when (record.saveType) {
            SaveType.CUTOUT -> record.cutoutPath ?: record.originalPath
            SaveType.ORIGINAL -> record.originalPath ?: record.cutoutPath
        } ?: return null
        val file = File(path)
        if (!file.exists()) return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        val maxOrig = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxOrig / (sample * 2) >= maxDim) {
            sample *= 2
        }
        return BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample }
        )
    }

    private fun drawCenterCrop(canvas: Canvas, src: Bitmap, dest: RectF, paint: Paint) {
        val srcRatio = src.width.toFloat() / src.height.coerceAtLeast(1)
        val dstRatio = dest.width() / dest.height().coerceAtLeast(1f)
        val srcRect = if (srcRatio > dstRatio) {
            val cropW = (src.height * dstRatio).toInt().coerceIn(1, src.width)
            val left = (src.width - cropW) / 2
            Rect(left, 0, left + cropW, src.height)
        } else {
            val cropH = (src.width / dstRatio).toInt().coerceIn(1, src.height)
            val top = (src.height - cropH) / 2
            Rect(0, top, src.width, top + cropH)
        }
        canvas.drawBitmap(src, srcRect, dest, paint)
    }
}
