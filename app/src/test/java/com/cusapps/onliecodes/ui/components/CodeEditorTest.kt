package com.cusapps.onliecodes.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.sp
import com.cusapps.onliecodes.model.EditorSettings
import com.cusapps.onliecodes.ui.theme.OnlieCodesTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w800dp-h800dp-mdpi")
class CodeEditorTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var content by mutableStateOf("")
    private var settings by mutableStateOf(EditorSettings())

    private fun showEditor(initial: String, editorSettings: EditorSettings = EditorSettings()) {
        content = initial
        settings = editorSettings
        compose.setContent {
            OnlieCodesTheme {
                CodeEditor(
                    content = content,
                    onContentChange = { content = it },
                    settings = settings
                )
            }
        }
    }

    @Test
    fun toolbarIndentsAndOutdentsCurrentLine() {
        showEditor("abc")

        compose.onNodeWithContentDescription("Indent Selection").performClick()
        assertEquals("    abc", currentText())

        compose.onNodeWithContentDescription("Outdent Selection").performClick()
        assertEquals("abc", currentText())
    }

    @Test
    fun findBarReportsMatchesAndReplaceAllUpdatesDocument() {
        showEditor("foo foo")

        compose.onNodeWithContentDescription("Find and Replace").performClick()
        compose.onNodeWithTag(FindQueryTag).performTextInput("foo")
        compose.onNodeWithText("2 matches").assertExists()

        compose.onNodeWithTag(ReplaceQueryTag).performTextInput("bar")
        compose.onNodeWithText("All").performClick()

        assertEquals("bar bar", currentText())
    }

    @Test
    fun replaceAdvancesFromTheSelectedMatch() {
        showEditor("foo foo")

        compose.onNodeWithContentDescription("Find and Replace").performClick()
        compose.onNodeWithTag(FindQueryTag).performTextInput("foo")
        compose.onNodeWithTag(ReplaceQueryTag).performTextInput("bar")
        compose.onNodeWithContentDescription("Next Match").performClick()
        compose.onNodeWithText("1 of 2").assertExists()
        compose.onNodeWithText("Replace").performClick()

        assertEquals("bar foo", currentText())
    }

    @Test
    fun goToLineMovesTheCaretForSubsequentToolbarEdits() {
        showEditor("a\nb\nc")

        compose.onNodeWithContentDescription("Go to Line").performClick()
        compose.onNodeWithTag(GoToLineFieldTag).performTextInput("2")
        compose.onNodeWithText("Go").performClick()
        compose.onNodeWithContentDescription("Indent Selection").performClick()

        assertEquals("a\n    b\nc", currentText())
    }

    @Test
    fun toolbarIndentAndOutdentFollowEditorSettings() {
        showEditor("abc", EditorSettings(indentWidth = 2))

        compose.onNodeWithContentDescription("Indent Selection").performClick()
        assertEquals("  abc", currentText())

        compose.onNodeWithContentDescription("Outdent Selection").performClick()
        assertEquals("abc", currentText())
    }

    @Test
    fun toolbarIndentUsesTabsWhenConfigured() {
        showEditor("abc", EditorSettings(indentWidth = 8, useTabs = true))

        compose.onNodeWithContentDescription("Indent Selection").performClick()
        assertEquals("\tabc", currentText())
    }

    @Test
    fun editorAppliesFontSizeAndLineSpacing() {
        showEditor("line one\nline two", EditorSettings(fontSizeSp = 20f, lineSpacingMultiplier = 2f))

        compose.onNodeWithTag(EditorTextFieldTag).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { getLayout ->
            val layouts = mutableListOf<TextLayoutResult>()
            assertTrue(getLayout(layouts))
            val layout = layouts.single()
            assertEquals(20.sp, layout.layoutInput.style.fontSize)
            val lineHeightPx = with(compose.density) { 40.sp.toPx() }
            assertEquals(lineHeightPx, layout.getLineTop(1) - layout.getLineTop(0), 1f)
        }
    }

    private fun currentText(): String {
        compose.waitForIdle()
        return content
    }
}
