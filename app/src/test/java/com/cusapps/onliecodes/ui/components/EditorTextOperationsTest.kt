package com.cusapps.onliecodes.ui.components

import androidx.compose.ui.text.TextRange
import org.junit.Assert.assertEquals
import org.junit.Test

class EditorTextOperationsTest {

    @Test
    fun lineHelpersMapOffsetsAcrossNewlines() {
        val text = "abc\ndef"

        assertEquals(0, lineStartAt(text, 2))
        assertEquals(4, lineStartAt(text, 4))
        assertEquals(4, lineStartAt(text, 6))
        assertEquals(3, lineEndAt(text, 1))
        assertEquals(7, lineEndAt(text, 5))
        assertEquals(2, lineCount(text))
        assertEquals(1, lineNumberAt(text, 3))
        assertEquals(2, lineNumberAt(text, 5))
        assertEquals(4, lineStartOfLine(text, 2))
        assertEquals(4, lineStartOfLine(text, 99))
    }

    @Test
    fun indentWithoutSelectionInsertsAtCaret() {
        val edit = indentSelection("abc", TextRange(1))

        assertEquals("a    bc", edit.text)
        assertEquals(TextRange(5), edit.selection)
    }

    @Test
    fun indentUsesConfiguredWidthOrTab() {
        val spaces = indentSelection("a\nb", TextRange(0, 3), indentUnit = "  ")
        assertEquals("  a\n  b", spaces.text)
        assertEquals(TextRange(2, 7), spaces.selection)

        val tab = indentSelection("abc", TextRange(1), indentUnit = "\t")
        assertEquals("a\tbc", tab.text)
        assertEquals(TextRange(2), tab.selection)
    }

    @Test
    fun outdentUsesConfiguredWidthAndRemovesTabs() {
        val spaces = outdentSelection("    a\n  b\n      c", TextRange(0, 17), indentWidth = 2)
        assertEquals("  a\nb\n    c", spaces.text)

        val tab = outdentSelection("\ta\n\t\tb", TextRange(0, 5), indentWidth = 4)
        assertEquals("a\n\tb", tab.text)
    }

    @Test
    fun indentSelectionCoversEveryTouchedLine() {
        val edit = indentSelection("a\nb\nc", TextRange(0, 3))

        assertEquals("    a\n    b\nc", edit.text)
        assertEquals(TextRange(4, 11), edit.selection)
    }

    @Test
    fun indentSkipsLineThatSelectionOnlyTouchesAtItsStart() {
        val edit = indentSelection("a\nb", TextRange(0, 2))

        assertEquals("    a\nb", edit.text)
        assertEquals(TextRange(4, 6), edit.selection)
    }

    @Test
    fun outdentRemovesUpToOneIndentUnitFromEachLine() {
        val edit = outdentSelection("    a\n  b\nc", TextRange(0, 12))

        assertEquals("a\nb\nc", edit.text)
        assertEquals(TextRange(0, 5), edit.selection)
    }

    @Test
    fun outdentKeepsCaretInsideRemainingLineWhenItWasInIndent() {
        val edit = outdentSelection("    a", TextRange(2))

        assertEquals("a", edit.text)
        assertEquals(TextRange(0), edit.selection)
    }

    @Test
    fun outdentLeavesUnindentedTextUntouched() {
        val selection = TextRange(1, 3)
        val edit = outdentSelection("abc\ndef", selection)

        assertEquals("abc\ndef", edit.text)
        assertEquals(selection, edit.selection)
    }

    @Test
    fun verticalMovementKeepsColumnAndClampsToShortLines() {
        val text = "abcd\nxy\nabcdef"

        val firstDown = moveCursorVertically(text, TextRange(2), 1)
        assertEquals(TextRange(7), firstDown.selection)

        val secondDown = moveCursorVertically(text, firstDown.selection, 1)
        assertEquals(TextRange(10), secondDown.selection)

        val up = moveCursorVertically(text, secondDown.selection, -1)
        assertEquals(TextRange(7), up.selection)
    }

    @Test
    fun verticalMovementStopsAtDocumentEdges() {
        val text = "one\ntwo"
        val atTop = TextRange(1)
        val atBottom = TextRange(5)

        assertEquals(atTop, moveCursorVertically(text, atTop, -1).selection)
        assertEquals(atBottom, moveCursorVertically(text, atBottom, 1).selection)
    }

    @Test
    fun horizontalMovementCollapsesSelectionInsteadOfJumpingPastIt() {
        val selection = TextRange(1, 3)

        assertEquals(TextRange(1), moveCursorHorizontally("abcdef", selection, -1).selection)
        assertEquals(TextRange(3), moveCursorHorizontally("abcdef", selection, 1).selection)
        assertEquals(TextRange(4), moveCursorHorizontally("abcdef", TextRange(3), 1).selection)
    }

    @Test
    fun lineBoundaryUsesTheActiveSelectionEdge() {
        val selection = TextRange(1, 5)

        assertEquals(TextRange(0), moveCursorToLineBoundary("abc\ndef", selection, toEnd = false).selection)
        assertEquals(TextRange(7), moveCursorToLineBoundary("abc\ndef", selection, toEnd = true).selection)
    }

    @Test
    fun findMatchesHonorsCaseAndEmptyQueries() {
        assertEquals(emptyList<IntRange>(), findMatches("Foo", "", matchCase = false))
        assertEquals(listOf(4..6), findMatches("Foo foo FOO", "foo", matchCase = true))
        assertEquals(
            listOf(0..2, 4..6, 8..10),
            findMatches("Foo foo FOO", "foo", matchCase = false)
        )
    }
}
