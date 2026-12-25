package com.cusapps.onliecodes.ui.components

import kotlin.math.roundToInt

internal data class CursorScrollGeometry(
    val viewportHeight: Float,
    val contentHeight: Float,
    val paddingTop: Float,
    val paddingBottom: Float,
    val cursorTop: Float,
    val cursorBottom: Float,
    val lineHeight: Float,
    val contextLines: Int = CursorAutoScroll.DEFAULT_CONTEXT_LINES
) {
    val cursorContentTop: Float
        get() = paddingTop + cursorTop

    val cursorContentBottom: Float
        get() = paddingTop + cursorBottom
}

internal object CursorAutoScroll {
    const val DEFAULT_CONTEXT_LINES = 2

    private const val MAX_CONTEXT_FRACTION = 0.25f

    fun targetScroll(geometry: CursorScrollGeometry, currentScroll: Float): Int? {
        val viewport = geometry.viewportHeight
        if (viewport <= 0f) return null

        val totalHeight = geometry.contentHeight + geometry.paddingTop + geometry.paddingBottom
        val maxScroll = (totalHeight - viewport).coerceAtLeast(0f)
        val current = currentScroll.coerceIn(0f, maxScroll)
        val currentInt = current.roundToInt()

        val context = contextHeight(geometry, viewport)
        val visibleTop = current + context
        val visibleBottom = current + viewport - context
        val target = when {
            geometry.cursorContentTop < visibleTop -> geometry.cursorContentTop - context
            geometry.cursorContentBottom > visibleBottom ->
                geometry.cursorContentBottom + context - viewport
            else -> return null
        }
        val clamped = target.coerceIn(0f, maxScroll).roundToInt()
        return clamped.takeIf { it != currentInt }
    }

    private fun contextHeight(geometry: CursorScrollGeometry, viewport: Float): Float =
        (geometry.lineHeight * geometry.contextLines)
            .coerceAtMost(viewport * MAX_CONTEXT_FRACTION)
            .coerceAtLeast(0f)
}
