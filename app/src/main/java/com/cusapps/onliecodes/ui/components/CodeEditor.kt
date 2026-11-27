package com.cusapps.onliecodes.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.cusapps.onliecodes.ui.theme.*
import java.util.regex.Pattern

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodeEditor(
    content: String,
    onContentChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEditorPalette.current
    val lineCount = content.count { it == '\n' } + 1
    val gutterChars = lineCount.toString().length + GUTTER_SEPARATOR.length
    val syntaxTransformation = remember(palette) { CodeSyntaxTransformation(palette) }
    Row(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        // Divider
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(1.dp)
                .background(palette.selection)
        )

        // Render numbers in the same text layout so they stay aligned with source lines.
        BasicTextField(
            value = content,
            onValueChange = onContentChange,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 8.dp, top = 12.dp, end = 12.dp, bottom = 12.dp),
            textStyle = TextStyle(
                color = palette.text,
                fontSize = 14.sp,
                fontFamily = FontFamily.Monospace,
                lineHeight = 18.sp,
                textIndent = TextIndent(
                    restLine = (gutterChars * MONO_CHAR_ADVANCE_EM).em
                )
            ),
            cursorBrush = SolidColor(palette.cursor),
            visualTransformation = syntaxTransformation
        )
    }
}

private const val GUTTER_SEPARATOR = "    "

// Approximate monospace advance for wrapped-line indentation.
private const val MONO_CHAR_ADVANCE_EM = 0.6f

class CodeSyntaxTransformation(
    private val palette: EditorPalette
) : VisualTransformation {
    private val KEYWORDS = Pattern.compile(
        "\\b(package|import|class|interface|object|fun|val|var|return|if|else|for|while|when|is|as|in|try|catch|throw|this|super|null|true|false|void|public|private|protected|static|final|new|const|default|switch|case|break|continue)\\b"
    )
    private val NUMBERS = Pattern.compile("\\b(\\d+)\\b")
    private val STRINGS = Pattern.compile("\"[^\"]*\"|'[^']*'")
    private val COMMENTS = Pattern.compile("//.*|/\\*(?s:.*?)\\*/")

    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val lines = raw.split('\n')
        val maxDigits = lines.size.toString().length
        val gutterWidth = maxDigits + GUTTER_SEPARATOR.length

        val lineStarts = IntArray(lines.size)
        for (i in 1 until lines.size) {
            lineStarts[i] = lineStarts[i - 1] + lines[i - 1].length + 1
        }
        val offsets = LineNumberOffsetMapping(lineStarts, gutterWidth, raw.length)
        val gutterStyle = SpanStyle(color = palette.gutterNumbers, background = palette.surface)

        val annotated = buildAnnotatedString {
            lines.forEachIndexed { index, line ->
                if (index > 0) append('\n')

                val gutterStart = length
                append((index + 1).toString().padStart(maxDigits))
                append(GUTTER_SEPARATOR)
                addStyle(gutterStyle, gutterStart, length)
                append(line)
            }

            highlight(raw, offsets)
        }

        return TransformedText(annotated, offsets)
    }

    private fun AnnotatedString.Builder.highlight(raw: String, offsets: OffsetMapping) {
        fun highlightMatches(pattern: Pattern, color: Color) {
            val style = SpanStyle(color = color)
            val matcher = pattern.matcher(raw)
            while (matcher.find()) {
                var start = matcher.start()
                val end = matcher.end()
                // Split multiline matches so syntax styles never span a gutter.
                for (offset in start..end) {
                    if (offset < end && raw[offset] != '\n') continue
                    if (start < offset) {
                        val transformedStart = offsets.originalToTransformed(start)
                        addStyle(style, transformedStart, transformedStart + (offset - start))
                    }
                    start = offset + 1
                }
            }
        }

        highlightMatches(NUMBERS, palette.number)
        highlightMatches(KEYWORDS, palette.keyword)
        highlightMatches(STRINGS, palette.string)
        highlightMatches(COMMENTS, palette.comment)
    }
}

private class LineNumberOffsetMapping(
    private val lineStarts: IntArray,
    private val gutterWidth: Int,
    private val rawLength: Int
) : OffsetMapping {

    // Transformed line starts include all preceding gutters; source line starts do not.
    private fun lineIndex(offset: Int, gutterChars: Int): Int {
        var lo = 1
        var hi = lineStarts.lastIndex
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (lineStarts[mid] + mid * gutterChars <= offset) {
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        return hi
    }

    override fun originalToTransformed(offset: Int): Int {
        val original = offset.coerceIn(0, rawLength)
        val line = lineIndex(original, gutterChars = 0)
        return original + (line + 1) * gutterWidth
    }

    override fun transformedToOriginal(offset: Int): Int {
        val line = lineIndex(offset, gutterChars = gutterWidth)
        return (offset - (line + 1) * gutterWidth).coerceIn(lineStarts[line], rawLength)
    }
}
