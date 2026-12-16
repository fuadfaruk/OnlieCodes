package com.cusapps.onliecodes.ui.components

import androidx.compose.ui.text.TextRange

internal const val DEFAULT_INDENT_WIDTH = 4
internal const val DEFAULT_INDENT_UNIT = "    "

internal data class TextEdit(val text: String, val selection: TextRange)

internal fun lineStartAt(text: String, offset: Int): Int {
    val safeOffset = offset.coerceIn(0, text.length)
    if (safeOffset == 0) return 0
    val newline = text.lastIndexOf('\n', safeOffset - 1)
    return if (newline < 0) 0 else newline + 1
}

internal fun lineEndAt(text: String, offset: Int): Int {
    val safeOffset = offset.coerceIn(0, text.length)
    val newline = text.indexOf('\n', safeOffset)
    return if (newline < 0) text.length else newline
}

internal fun lineCount(text: String): Int = text.count { it == '\n' } + 1

internal fun lineNumberAt(text: String, offset: Int): Int {
    val safeOffset = offset.coerceIn(0, text.length)
    var line = 1
    for (index in 0 until safeOffset) {
        if (text[index] == '\n') line++
    }
    return line
}

internal fun lineStartOfLine(text: String, line: Int): Int {
    val target = line.coerceIn(1, lineCount(text))
    var start = 0
    repeat(target - 1) {
        start = text.indexOf('\n', start) + 1
    }
    return start
}

internal fun indentSelection(
    text: String,
    selection: TextRange,
    indentUnit: String = DEFAULT_INDENT_UNIT
): TextEdit {
    if (indentUnit.isEmpty()) return TextEdit(text, selection)
    if (selection.collapsed) {
        val offset = selection.start.coerceIn(0, text.length)
        val newText = text.substring(0, offset) + indentUnit + text.substring(offset)
        return TextEdit(newText, TextRange(offset + indentUnit.length))
    }
    val starts = affectedLineStarts(text, selection)
    val builder = StringBuilder(text.length + starts.size * indentUnit.length)
    var copied = 0
    for (start in starts) {
        builder.append(text, copied, start)
        builder.append(indentUnit)
        copied = start
    }
    builder.append(text, copied, text.length)

    fun shifted(offset: Int): Int =
        (offset + starts.count { it <= offset } * indentUnit.length).coerceIn(0, builder.length)

    return TextEdit(builder.toString(), mappedSelection(selection, ::shifted))
}

internal fun outdentSelection(
    text: String,
    selection: TextRange,
    indentWidth: Int = DEFAULT_INDENT_WIDTH
): TextEdit {
    val starts = affectedLineStarts(text, selection)
    val removals = starts.associateWith { start ->
        var removed = 0
        if (start < text.length && text[start] == '\t' && indentWidth > 0) {
            removed = 1
        } else {
            while (
                removed < indentWidth &&
                start + removed < text.length &&
                text[start + removed] == ' '
            ) {
                removed++
            }
        }
        removed
    }.filterValues { it > 0 }
    if (removals.isEmpty()) return TextEdit(text, selection)

    val builder = StringBuilder(text.length)
    var index = 0
    while (index < text.length) {
        val removal = removals[index]
        if (removal != null) {
            index += removal
            continue
        }
        builder.append(text[index])
        index++
    }

    fun shifted(offset: Int): Int {
        var removed = 0
        for ((start, amount) in removals) {
            if (offset <= start) break
            removed += minOf(amount, offset - start)
        }
        return (offset - removed).coerceIn(0, builder.length)
    }

    return TextEdit(builder.toString(), mappedSelection(selection, ::shifted))
}

internal fun moveCursorVertically(text: String, selection: TextRange, delta: Int): TextEdit {
    val anchor = if (delta < 0) selection.min else selection.max
    val targetLine = lineNumberAt(text, anchor) + delta
    if (targetLine !in 1..lineCount(text)) return TextEdit(text, selection)
    val column = anchor - lineStartAt(text, anchor)
    val targetStart = lineStartOfLine(text, targetLine)
    val targetEnd = lineEndAt(text, targetStart)
    return TextEdit(text, TextRange((targetStart + column).coerceAtMost(targetEnd)))
}

internal fun moveCursorHorizontally(text: String, selection: TextRange, delta: Int): TextEdit {
    if (!selection.collapsed) {
        val offset = if (delta < 0) selection.min else selection.max
        return TextEdit(text, TextRange(offset))
    }
    return TextEdit(text, TextRange((selection.start + delta).coerceIn(0, text.length)))
}

internal fun moveCursorToLineBoundary(text: String, selection: TextRange, toEnd: Boolean): TextEdit {
    val anchor = if (toEnd) selection.max else selection.min
    val offset = if (toEnd) lineEndAt(text, anchor) else lineStartAt(text, anchor)
    return TextEdit(text, TextRange(offset))
}

internal fun findMatches(text: String, query: String, matchCase: Boolean): List<IntRange> {
    if (query.isEmpty()) return emptyList()
    val options = if (matchCase) emptySet() else setOf(RegexOption.IGNORE_CASE)
    return Regex(Regex.escape(query), options).findAll(text).map { it.range }.toList()
}

private fun affectedLineStarts(text: String, selection: TextRange): List<Int> {
    val selectionStart = selection.min.coerceIn(0, text.length)
    val selectionEnd = selection.max.coerceIn(0, text.length)
    val firstStart = lineStartAt(text, selectionStart)
    val lastStart = if (selectionStart == selectionEnd) {
        firstStart
    } else {
        lineStartAt(text, (selectionEnd - 1).coerceAtLeast(selectionStart))
    }

    val starts = mutableListOf<Int>()
    var start = firstStart
    while (true) {
        starts += start
        if (start >= lastStart) break
        val newline = text.indexOf('\n', start)
        if (newline < 0) break
        start = newline + 1
    }
    return starts
}

private fun mappedSelection(selection: TextRange, shift: (Int) -> Int): TextRange {
    val start = shift(selection.start)
    val end = shift(selection.end)
    return TextRange(minOf(start, end), maxOf(start, end))
}
