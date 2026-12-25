package com.cusapps.onliecodes.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CursorAutoScrollTest {
    private fun geometry(
        cursorTop: Float,
        cursorBottom: Float,
        viewportHeight: Float = 500f,
        contentHeight: Float = 2000f,
        paddingTop: Float = 12f,
        paddingBottom: Float = 28f,
        lineHeight: Float = 20f,
        contextLines: Int = CursorAutoScroll.DEFAULT_CONTEXT_LINES
    ) = CursorScrollGeometry(
        viewportHeight = viewportHeight,
        contentHeight = contentHeight,
        paddingTop = paddingTop,
        paddingBottom = paddingBottom,
        cursorTop = cursorTop,
        cursorBottom = cursorBottom,
        lineHeight = lineHeight,
        contextLines = contextLines
    )

    @Test
    fun cursorInsideViewportWithContextDoesNotScroll() {
        assertNull(CursorAutoScroll.targetScroll(geometry(200f, 220f), currentScroll = 0f))
        assertNull(CursorAutoScroll.targetScroll(geometry(600f, 620f), currentScroll = 500f))
    }

    @Test
    fun cursorBelowViewportScrollsDownWithTrailingContext() {
        // Cursor content bottom is 12 + 950; with 2 lines (40px) of context it needs a 502 scroll.
        assertEquals(502, CursorAutoScroll.targetScroll(geometry(930f, 950f), currentScroll = 0f))
    }

    @Test
    fun cursorAboveViewportScrollsUpWithLeadingContext() {
        // Cursor content top is 12 + 120; keeping 40px of context above yields scroll 92.
        assertEquals(92, CursorAutoScroll.targetScroll(geometry(120f, 140f), currentScroll = 300f))
    }

    @Test
    fun cursorJustBelowContextMarginScrollsWithoutLeavingViewport() {
        // Bottom is 12 + 470 = 482; visible area ends at 500 - 40 = 460.
        assertEquals(22, CursorAutoScroll.targetScroll(geometry(450f, 470f), currentScroll = 0f))
    }

    @Test
    fun cursorNearDocumentEdgesClampsScroll() {
        assertNull(CursorAutoScroll.targetScroll(geometry(0f, 20f), currentScroll = 0f))
        assertEquals(
            1540,
            CursorAutoScroll.targetScroll(geometry(1970f, 1990f), currentScroll = 0f)
        )
    }

    @Test
    fun contentThatFitsViewportNeverScrolls() {
        assertNull(
            CursorAutoScroll.targetScroll(
                geometry(cursorTop = 150f, cursorBottom = 170f, contentHeight = 300f),
                currentScroll = 0f
            )
        )
    }

    @Test
    fun wrappedCursorUsesFullMeasuredHeight() {
        // A wrapped line's caret rect spans two rows; scrolling uses the bottom of the last row.
        assertEquals(182, CursorAutoScroll.targetScroll(geometry(600f, 630f), currentScroll = 0f))
    }

    @Test
    fun contextMarginShrinksForVeryShortViewports() {
        // 25% of a 100px viewport caps context at 25px instead of two 20px lines.
        assertEquals(
            537,
            CursorAutoScroll.targetScroll(
                geometry(cursorTop = 580f, cursorBottom = 600f, viewportHeight = 100f),
                currentScroll = 0f
            )
        )
    }
}
