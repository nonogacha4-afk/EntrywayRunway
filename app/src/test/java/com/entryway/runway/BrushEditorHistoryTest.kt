package com.entryway.runway

import com.entryway.runway.domain.BrushEditorHistory
import com.entryway.runway.media.ManualEraseStroke
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BrushEditorHistoryTest {

    private fun stroke(id: Float) = ManualEraseStroke(
        points = listOf(id to 0.5f),
        radiusFraction = 0.045f
    )

    @Test
    fun push_appendsStrokeAndClearsRedoStack() {
        val s1 = stroke(0.1f)
        val s2 = stroke(0.2f)
        val s3 = stroke(0.3f)

        val h1 = BrushEditorHistory().push(s1).push(s2).undo()
        assertTrue(h1.canRedo)
        assertEquals(listOf(s1), h1.strokes)

        val h2 = h1.push(s3)
        assertFalse(h2.canRedo)
        assertEquals(listOf(s1, s3), h2.strokes)
    }

    @Test
    fun undoAndRedo_preserveLifoOrderAndHandleEmptySafely() {
        val s1 = stroke(0.1f)
        val s2 = stroke(0.2f)

        val empty = BrushEditorHistory()
        assertFalse(empty.canUndo)
        assertFalse(empty.canRedo)
        assertEquals(empty, empty.undo())
        assertEquals(empty, empty.redo())

        val two = empty.push(s1).push(s2)
        val afterUndo1 = two.undo()
        assertEquals(listOf(s1), afterUndo1.strokes)
        assertTrue(afterUndo1.canUndo)
        assertTrue(afterUndo1.canRedo)

        val afterRedo1 = afterUndo1.redo()
        assertEquals(listOf(s1, s2), afterRedo1.strokes)
        assertFalse(afterRedo1.canRedo)
    }

    @Test
    fun clear_resetsBothUndoAndRedoStacks() {
        val h = BrushEditorHistory().push(stroke(0.1f)).push(stroke(0.2f)).undo().clear()
        assertTrue(h.strokes.isEmpty())
        assertFalse(h.canUndo)
        assertFalse(h.canRedo)
    }

    @Test
    fun clampBrushFraction_and_brushRadiusPx_enforceBoundsAndScale() {
        assertEquals(0.015f, BrushEditorHistory.clampBrushFraction(0.001f), 0.0001f)
        assertEquals(0.14f, BrushEditorHistory.clampBrushFraction(0.9f), 0.0001f)
        assertEquals(0.05f, BrushEditorHistory.clampBrushFraction(0.05f), 0.0001f)

        assertEquals(50f, BrushEditorHistory.brushRadiusPx(0.05f, 1000f, 1500f), 0.01f)
        assertEquals(4f, BrushEditorHistory.brushRadiusPx(0.015f, 100f, 100f), 0.01f)
    }
}
