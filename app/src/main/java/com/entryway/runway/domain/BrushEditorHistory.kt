package com.entryway.runway.domain

import com.entryway.runway.media.ManualEraseStroke
import kotlin.math.min

/**
 * Immutable undo/redo history stack and brush geometry math for CutoutBrushEditorModal (ImageToolbox style).
 */
data class BrushEditorHistory(
    val strokes: List<ManualEraseStroke> = emptyList(),
    private val redoStack: List<ManualEraseStroke> = emptyList()
) {
    val canUndo: Boolean get() = strokes.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun push(stroke: ManualEraseStroke): BrushEditorHistory =
        copy(strokes = strokes + stroke, redoStack = emptyList())

    fun undo(): BrushEditorHistory =
        if (strokes.isEmpty()) this
        else copy(strokes = strokes.dropLast(1), redoStack = redoStack + strokes.last())

    fun redo(): BrushEditorHistory =
        if (redoStack.isEmpty()) this
        else copy(strokes = strokes + redoStack.last(), redoStack = redoStack.dropLast(1))

    fun clear(): BrushEditorHistory = BrushEditorHistory()

    companion object {
        const val MIN_BRUSH_FRACTION = 0.015f
        const val MAX_BRUSH_FRACTION = 0.14f

        fun clampBrushFraction(fraction: Float): Float =
            fraction.coerceIn(MIN_BRUSH_FRACTION, MAX_BRUSH_FRACTION)

        fun brushRadiusPx(radiusFraction: Float, drawW: Float, drawH: Float): Float =
            (clampBrushFraction(radiusFraction) * min(drawW, drawH)).coerceAtLeast(4f)
    }
}
