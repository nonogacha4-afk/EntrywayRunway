package com.entryway.runway.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import com.entryway.runway.data.BackdropVisual
import com.entryway.runway.data.DefaultRunwayBackdrops
import com.entryway.runway.data.MagazineEdition
import com.entryway.runway.data.RunwayLookItem
import com.entryway.runway.data.RunwayMode
import com.entryway.runway.data.SaveType
import com.entryway.runway.ui.components.resolveDrawableId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import com.entryway.runway.ui.MainUiState

/**
 * Offscreen 1080x1440 magazine poster & archival contact-sheet renderer for Runway exports.
 */
object RunwayPosterRenderer {
    private fun drawCenterCroppedBitmap(canvas: Canvas, src: Bitmap, dest: RectF, paint: Paint? = null) {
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

    private fun softBlurBitmap(src: Bitmap, blurDp: Float): Bitmap {
        if (blurDp <= 0.35f) return src
        val factor = (1f + blurDp * 2.2f).coerceIn(1.2f, 16f)
        val sw = (src.width / factor).toInt().coerceAtLeast(32)
        val sh = (src.height / factor).toInt().coerceAtLeast(32)
        val small = Bitmap.createScaledBitmap(src, sw, sh, true)
        return Bitmap.createScaledBitmap(small, src.width, src.height, true)
    }

    private suspend fun drawBackdropOnCanvas(
        canvas: Canvas,
        ctx: Context,
        scanner: GalleryScanner,
        st: MainUiState,
        backdropId: String,
        dest: RectF,
        blurDp: Float
    ) {
        val bd = DefaultRunwayBackdrops.find { it.id == backdropId } ?: DefaultRunwayBackdrops.first()
        var drawn = false
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        when (val vis = bd.visual) {
            is BackdropVisual.DrawableBg -> {
                val resId = resolveDrawableId(ctx, vis.drawableName)
                if (resId != 0) {
                    val raw = BitmapFactory.decodeResource(ctx.resources, resId)
                    if (raw != null) {
                        val processed = softBlurBitmap(raw, blurDp)
                        drawCenterCroppedBitmap(canvas, processed, dest, paint)
                        drawn = true
                    }
                }
            }
            is BackdropVisual.CustomPhoto -> {
                val uriStr = st.customBackdropUri
                val raw = if (!uriStr.isNullOrBlank()) scanner.loadBitmapFromUri(Uri.parse(uriStr), 1440) else null
                if (raw != null) {
                    val processed = softBlurBitmap(raw, blurDp)
                    drawCenterCroppedBitmap(canvas, processed, dest, paint)
                    drawn = true
                }
            }
            is BackdropVisual.StudioBg -> {
                val gradPaint = Paint().apply {
                    shader = LinearGradient(dest.left, dest.top, dest.left, dest.top + dest.height() * 0.76f, vis.topHex.toInt(), vis.wallHex.toInt(), Shader.TileMode.CLAMP)
                }
                canvas.drawRect(dest.left, dest.top, dest.right, dest.top + dest.height() * 0.76f, gradPaint)
                val floorPaint = Paint().apply { color = vis.floorHex.toInt() }
                canvas.drawRect(dest.left, dest.top + dest.height() * 0.76f, dest.right, dest.bottom, floorPaint)
                drawn = true
            }
        }
        if (!drawn) {
            val fallbackGrad = Paint().apply {
                shader = LinearGradient(dest.left, dest.top, dest.left, dest.bottom, 0xFFF4EFE8.toInt(), 0xFFD9CFC2.toInt(), Shader.TileMode.CLAMP)
            }
            canvas.drawRect(dest, fallbackGrad)
        }
    }

    suspend fun render(
        ctx: Context,
        scanner: GalleryScanner,
        st: MainUiState,
        overrideItem: RunwayLookItem? = null
    ): Bitmap = withContext(Dispatchers.Default) {
        val w = 1080
        val h = 1440
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val items = st.runwayShowItems()
        val ed = st.runwayEdition

        if (overrideItem == null && st.runwayMode == RunwayMode.LOOKBOOK && items.isNotEmpty()) {
            // Archival 35mm Contact Sheet / Lookbook Grid Poster
            canvas.drawColor(0xFFF6F2EA.toInt())
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF2B241E.toInt()
                textSize = 54f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                letterSpacing = 0.08f
            }
            canvas.drawText("${ed.masthead} LOOKBOOK", 64f, 108f, titlePaint)
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF7B7065.toInt()
                textSize = 24f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                letterSpacing = 0.14f
            }
            val periodText = "${st.currentSeason.monthLabel} · ${st.runwayPeriod.label} · ${items.size} LOOKS"
            canvas.drawText(periodText, 64f, 148f, subPaint)

            val rulePaint = Paint().apply { color = 0xFFDFD7CA.toInt(); strokeWidth = 2f }
            canvas.drawLine(64f, 174f, w - 64f, 174f, rulePaint)

            val shown = items.take(9)
            val cols = if (shown.size > 4) 3 else 2
            val padX = 64f
            val gap = 22f
            val cardW = (w - padX * 2f - gap * (cols - 1)) / cols
            val cardH = if (cols == 3) 340f else 480f
            val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFE2DBD0.toInt()
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF3B322A.toInt()
                textSize = 22f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }
            val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

            shown.forEachIndexed { idx, item ->
                val col = idx % cols
                val row = idx / cols
                val left = padX + col * (cardW + gap)
                val top = 204f + row * (cardH + gap)
                val rect = RectF(left, top, left + cardW, top + cardH)
                canvas.drawRoundRect(rect, 16f, 16f, cardBgPaint)
                canvas.drawRoundRect(rect, 16f, 16f, borderPaint)

                val photoRect = RectF(left + 12f, top + 12f, left + cardW - 12f, top + cardH - 52f)
                val bdId = if (st.runwayBackdropId == "custom") "custom" else ed.backdropIds[idx % ed.backdropIds.size]
                drawBackdropOnCanvas(canvas, ctx, scanner, st, bdId, photoRect, blurDp = 1.2f)

                val path = if (item.record.saveType == SaveType.CUTOUT) {
                    item.record.cutoutPath ?: item.record.originalPath
                } else {
                    item.record.originalPath ?: item.record.cutoutPath
                }
                val heroBmp = path?.takeIf { File(it).exists() }?.let { BitmapFactory.decodeFile(it) }
                if (heroBmp != null) {
                    val maxH = photoRect.height() * 0.88f
                    val scale = maxH / heroBmp.height.coerceAtLeast(1)
                    val targetW = (heroBmp.width * scale).coerceAtMost(photoRect.width() * 0.92f)
                    val targetH = heroBmp.height * (targetW / heroBmp.width.coerceAtLeast(1))
                    val hl = photoRect.centerX() - targetW / 2f
                    val ht = photoRect.bottom - targetH - 6f
                    canvas.drawBitmap(heroBmp, null, RectF(hl, ht, hl + targetW, ht + targetH), imgPaint)
                }

                val code = "%02dA · %d.%02d".format(idx + 1, item.yearMonth.monthValue, item.record.day)
                val metaText = listOfNotNull(
                    item.record.locationLabel,
                    item.record.weatherLabel?.let { wl ->
                        if (item.record.tempC != null) "$wl ${item.record.tempC}°" else wl
                    }
                ).joinToString(" · ")
                canvas.drawText(code, left + 16f, top + cardH - 22f, labelPaint)
                if (metaText.isNotEmpty()) {
                    val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = 0xFF7B7065.toInt()
                        textSize = 17f
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                    }
                    canvas.drawText(metaText, left + 16f, top + cardH - 5f, metaPaint)
                }
            }
            return@withContext bmp
        }

        // Magazine Cover Poster (Inspect modal or Growth cover)
        val safeIdx = if (items.isNotEmpty()) ((st.runwaySlideIdx % items.size) + items.size) % items.size else 0
        val activeItem = overrideItem ?: items.lastOrNull()
        val activeBackdropId = if (st.runwayBackdropId == "custom") {
            "custom"
        } else if (st.runwayAutoRotateBackdrop && ed.backdropIds.isNotEmpty()) {
            ed.backdropIds[safeIdx % ed.backdropIds.size]
        } else {
            st.runwayBackdropId
        }

        // Frame geometry per edition
        val stageRect = when (ed) {
            MagazineEdition.KINFOLK -> RectF(46f, 46f, w - 46f, h - 132f).also {
                canvas.drawColor(0xFFF6F1E9.toInt())
            }
            MagazineEdition.FILM -> RectF(36f, 64f, w - 36f, h - 84f).also {
                canvas.drawColor(0xFF1E1B18.toInt())
                val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF3A342E.toInt() }
                for (i in 0..10) {
                    val x = 52f + i * 96f
                    canvas.drawRoundRect(RectF(x, 20f, x + 46f, 44f), 6f, 6f, holePaint)
                    canvas.drawRoundRect(RectF(x, h - 54f, x + 46f, h - 30f), 6f, 6f, holePaint)
                }
            }
            else -> RectF(0f, 0f, w.toFloat(), h.toFloat())
        }

        canvas.save()
        canvas.clipRect(stageRect)
        drawBackdropOnCanvas(canvas, ctx, scanner, st, activeBackdropId, stageRect, st.runwayBackdropBlurDp)

        // Subtle editorial vignette on stage
        val vigPaint = Paint().apply {
            shader = RadialGradient(
                stageRect.centerX(), stageRect.centerY(), stageRect.height() * 0.7f,
                intArrayOf(AndroidColor.TRANSPARENT, 0x2E1C150F),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(stageRect, vigPaint)

        // Edition Masthead BEHIND cutout
        when (ed) {
            MagazineEdition.VOGUE -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xCCFFFBF4.toInt()
                    textSize = 168f
                    typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                    letterSpacing = 0.08f
                }
                canvas.drawText("RUNWAY", stageRect.centerX(), stageRect.top + 225f, p)
            }
            MagazineEdition.POPEYE -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xE6FFFDF8.toInt()
                    textSize = 148f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText("CITY KIDS", stageRect.centerX(), stageRect.top + 195f, p)
                val sub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xCCFFF8EC.toInt()
                    textSize = 28f
                    typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText("Magazine for Little City Kids", stageRect.centerX(), stageRect.top + 236f, sub)
            }
            MagazineEdition.KINFOLK -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0x802C241D.toInt()
                    textSize = 72f
                    typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
                    textAlign = Paint.Align.CENTER
                    letterSpacing = 0.28f
                }
                canvas.drawText("ENTRYWAY", stageRect.centerX(), stageRect.top + 138f, p)
            }
            MagazineEdition.FILM -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0x66FFF4E2.toInt()
                    textSize = 68f
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                    letterSpacing = 0.12f
                }
                canvas.drawText("ARCHIVE 35", stageRect.centerX(), stageRect.top + 126f, p)
            }
        }

        // Ground shadow + Hero Cutout
        val actorRec = activeItem?.record ?: st.currentRecords.values.maxByOrNull { it.day }
        val actorPath = actorRec?.let {
            if (it.saveType == SaveType.CUTOUT) it.cutoutPath ?: it.originalPath else it.originalPath ?: it.cutoutPath
        }
        val actorBmp = actorPath?.takeIf { File(it).exists() }?.let { BitmapFactory.decodeFile(it) }
        if (actorBmp != null) {
            val baseY = stageRect.bottom - stageRect.height() * 0.11f
            val shPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x421E150E }
            canvas.drawOval(RectF(stageRect.centerX() - 165f, baseY - 18f, stageRect.centerX() + 165f, baseY + 24f), shPaint)

            val targetH = stageRect.height() * 0.76f
            val scale = targetH / actorBmp.height.coerceAtLeast(1)
            val targetW = actorBmp.width * scale
            val left = stageRect.centerX() - targetW / 2f
            val top = baseY - targetH
            val heroPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(actorBmp, null, RectF(left, top, left + targetW, top + targetH), heroPaint)
        }

        // Edition Foreground Accents inside stage
        val ym = activeItem?.yearMonth ?: st.activeYearMonth
        val dayNum = actorRec?.day ?: st.selectedDay
        val metaSuffix = listOfNotNull(
            actorRec?.locationLabel,
            actorRec?.weatherLabel?.let { wl ->
                if (actorRec.tempC != null) "$wl ${actorRec.tempC}°" else wl
            }
        ).joinToString(" ").takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""
        val dateCaption = "${ym.year}.${"%02d".format(ym.monthValue)}.${"%02d".format(dayNum)}$metaSuffix"
        when (ed) {
            MagazineEdition.VOGUE -> {
                val capPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xF2FFFFFF.toInt()
                    textSize = 30f
                    typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                    letterSpacing = 0.12f
                }
                canvas.drawText("LOOK ${safeIdx + 1} · $dateCaption", stageRect.left + 44f, stageRect.bottom - 48f, capPaint)
                // Minimal barcode
                val barPaint = Paint().apply { color = 0xEEFFFFFF.toInt() }
                val bars = intArrayOf(4, 2, 6, 3, 2, 5, 4, 2, 7, 3, 2, 4, 5, 2)
                var bx = stageRect.right - 140f
                bars.forEachIndexed { i, bw ->
                    if (i % 2 == 0) canvas.drawRect(bx, stageRect.bottom - 86f, bx + bw * 2.5f, stageRect.bottom - 42f, barPaint)
                    bx += bw * 2.6f + 3f
                }
            }
            MagazineEdition.POPEYE -> {
                val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFC75B39.toInt() }
                canvas.drawRoundRect(RectF(stageRect.left + 42f, stageRect.bottom - 94f, stageRect.left + 290f, stageRect.bottom - 44f), 25f, 25f, badgeBg)
                val capPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFFFFFFF.toInt()
                    textSize = 24f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                canvas.drawText("ISSUE ${"%02d".format(ym.monthValue)} · $dateCaption", stageRect.left + 64f, stageRect.bottom - 61f, capPaint)
            }
            MagazineEdition.FILM -> {
                val amberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFFF8F2B.toInt()
                    textSize = 34f
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    letterSpacing = 0.08f
                }
                val stamp = "'%02d %02d %02d  LOOK %02d".format(ym.year % 100, ym.monthValue, dayNum, safeIdx + 1)
                canvas.drawText(stamp, stageRect.right - 410f, stageRect.bottom - 44f, amberPaint)
            }
            MagazineEdition.KINFOLK -> Unit
        }
        canvas.restore()

        if (ed == MagazineEdition.KINFOLK) {
            val matPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF3E352D.toInt()
                textSize = 28f
                typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.16f
            }
            canvas.drawText("ENTRYWAY ARCHIVE · $dateCaption", w / 2f, h - 58f, matPaint)
        }
        bmp
    }
}
