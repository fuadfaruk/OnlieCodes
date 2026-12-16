package com.cusapps.onliecodes.model

data class EditorSettings(
    val fontSizeSp: Float = DEFAULT_FONT_SIZE_SP,
    val lineSpacingMultiplier: Float = DEFAULT_LINE_SPACING_MULTIPLIER,
    val softWrap: Boolean = true,
    val indentWidth: Int = DEFAULT_INDENT_WIDTH,
    val useTabs: Boolean = false
) {
    val indentUnit: String
        get() = if (useTabs) "\t" else " ".repeat(indentWidth)

    val lineHeightSp: Float
        get() = fontSizeSp * lineSpacingMultiplier

    fun normalized(): EditorSettings = copy(
        fontSizeSp = fontSizeSp.takeIf { it.isFinite() }
            ?.coerceIn(MIN_FONT_SIZE_SP, MAX_FONT_SIZE_SP)
            ?: DEFAULT_FONT_SIZE_SP,
        lineSpacingMultiplier = lineSpacingMultiplier.takeIf { it.isFinite() }
            ?.coerceIn(MIN_LINE_SPACING_MULTIPLIER, MAX_LINE_SPACING_MULTIPLIER)
            ?: DEFAULT_LINE_SPACING_MULTIPLIER,
        indentWidth = indentWidth.takeIf { it in ALLOWED_INDENT_WIDTHS } ?: DEFAULT_INDENT_WIDTH
    )

    companion object {
        const val MIN_FONT_SIZE_SP = 10f
        const val MAX_FONT_SIZE_SP = 24f
        const val DEFAULT_FONT_SIZE_SP = 14f
        const val MIN_LINE_SPACING_MULTIPLIER = 1f
        const val MAX_LINE_SPACING_MULTIPLIER = 2f
        const val DEFAULT_LINE_SPACING_MULTIPLIER = 1.3f
        const val DEFAULT_INDENT_WIDTH = 4
        val ALLOWED_INDENT_WIDTHS = listOf(2, 4, 8)
    }
}
