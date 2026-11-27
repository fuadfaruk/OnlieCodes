package com.cusapps.onliecodes.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import com.cusapps.onliecodes.ui.theme.DarkEditorPalette
import org.junit.Assert.assertEquals
import org.junit.Test

class CodeSyntaxTransformationTest {
    private val palette = DarkEditorPalette
    private val transformation = CodeSyntaxTransformation(palette)

    @Test
    fun separatesAlignedLineNumbersAndHighlightsWholeSourceTokens() {
        val source = "package demo\n" + "\n".repeat(7) + "class Demo\nval answer = 42"
        val rendered = transformation.filter(AnnotatedString(source)).text
        val lines = rendered.text.split('\n')

        assertEquals(" 1    package demo", lines[0])
        assertEquals(" 9    class Demo", lines[8])
        assertEquals("10    val answer = 42", lines[9])
        assertEquals(listOf("package", "class", "val"), rendered.spansColored(palette.keyword))
        assertEquals(listOf("42"), rendered.spansColored(palette.number))
    }

    @Test
    fun multilineHighlightsSkipEachGutter() {
        val source = "/* start\n\nend */\nval text = \"first\nsecond\""
        val rendered = transformation.filter(AnnotatedString(source)).text

        assertEquals(listOf("/* start", "end */"), rendered.spansColored(palette.comment))
        assertEquals(listOf("\"first", "second\""), rendered.spansColored(palette.string))
        assertEquals(
            listOf("1    ", "2    ", "3    ", "4    ", "5    "),
            rendered.spansColored(palette.gutterNumbers, background = palette.surface)
        )
    }

    @Test
    fun mapsSourceAndGutterOffsetsIncludingEmptyLines() {
        val source = "val\n\nreturn\n"
        val offsets = transformation.filter(AnnotatedString(source)).offsetMapping
        val gutterWidth = 5

        listOf(0, 4, 5, source.length).forEachIndexed { line, start ->
            val gutterStart = start + line * gutterWidth
            val codeStart = gutterStart + gutterWidth
            val end = source.indexOf('\n', start).let { if (it == -1) source.length else it }
            for (gutterOffset in gutterStart until codeStart) {
                assertEquals(start, offsets.transformedToOriginal(gutterOffset))
            }
            for (sourceOffset in start..end) {
                val renderedOffset = codeStart + (sourceOffset - start)
                assertEquals(renderedOffset, offsets.originalToTransformed(sourceOffset))
                assertEquals(sourceOffset, offsets.transformedToOriginal(renderedOffset))
            }
        }
    }

    private fun AnnotatedString.spansColored(color: Color, background: Color = Color.Unspecified): List<String> =
        spanStyles.filter { it.item.color == color && it.item.background == background }
            .map { text.substring(it.start, it.end) }
}
