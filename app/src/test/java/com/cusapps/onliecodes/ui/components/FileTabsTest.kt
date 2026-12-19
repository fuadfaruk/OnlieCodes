package com.cusapps.onliecodes.ui.components

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.cusapps.onliecodes.model.EditorSession
import com.cusapps.onliecodes.model.OpenFile
import com.cusapps.onliecodes.ui.theme.OnlieCodesTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FileTabsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    @Config(qualifiers = "w800dp-h800dp-mdpi")
    fun tabsShowExplicitSavedAndDraftBadges() {
        val saved = OpenFile(Uri.parse("content://files/saved.kt"), "Saved.kt", "same")
        val draft = OpenFile(Uri.parse("content://files/draft.kt"), "Draft.kt", "edited", "original")
        val editor = EditorSession(writeFile = {}, switchProject = {})
        editor.restoreFiles(listOf(saved, draft), saved.uri)
        compose.setContent {
            OnlieCodesTheme {
                FileTabs(editor.openFiles, editor.activeFile, onTabSelect = {}, onTabClose = {})
            }
        }

        compose.onNodeWithText("Saved").assertIsDisplayed()
        compose.onNodeWithText("Draft").assertIsDisplayed()
    }

    @Test
    fun openingNewAndExistingFilesRevealsTheirTabs() {
        val files = (1..10).map { index ->
            OpenFile(Uri.parse("content://files/file$index.kt"), "file$index.kt", "")
        }
        val first = files.first()
        val last = files.last()
        val editor = EditorSession(writeFile = {}, switchProject = {})
        editor.restoreFiles(files.dropLast(1), first.uri)
        compose.setContent {
            OnlieCodesTheme {
                FileTabs(editor.openFiles, editor.activeFile, onTabSelect = {}, onTabClose = {})
            }
        }

        val firstTab = compose.onNodeWithText(first.name)
        firstTab.assertIsDisplayed()

        compose.runOnIdle { editor.openFile(last) }
        compose.onNodeWithText(last.name).assertIsDisplayed()
        firstTab.assertIsNotDisplayed()

        compose.runOnIdle { editor.openFile(first) }
        firstTab.assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w800dp-h800dp-mdpi")
    fun duplicateNamesShowTheirFolderPathsUntilTheCollisionIsGone() {
        val first = OpenFile(Uri.parse("content://files/1"), "Shared.kt", "", parentPath = "main/src")
        val second = OpenFile(Uri.parse("content://files/2"), "Shared.kt", "edited", "", parentPath = "test/src")
        val editor = EditorSession(writeFile = {}, switchProject = {})
        editor.openFile(first)
        compose.setContent {
            OnlieCodesTheme {
                FileTabs(editor.openFiles, editor.activeFile, onTabSelect = { editor.selectFile(it.uri) }, onTabClose = {})
            }
        }

        compose.onNodeWithText("Shared.kt").assertIsDisplayed()
        compose.runOnIdle { editor.openFile(second) }

        compose.onNodeWithText("main/src/Shared.kt").assertIsDisplayed().performClick()
        compose.onNodeWithText("test/src/Shared.kt").assertIsDisplayed()
        compose.onNodeWithContentDescription("Close main/src/Shared.kt").assertIsDisplayed()
        compose.onNodeWithContentDescription("Close test/src/Shared.kt").assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(first.uri, editor.activeFile?.uri)
            editor.requestCloseTab(first.uri)
        }

        compose.onNodeWithText("Shared.kt").assertIsDisplayed()
        compose.onNodeWithText("test/src/Shared.kt").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w800dp-h800dp-mdpi")
    fun tabsExposeSelectedStateAndDescriptiveCloseActions() {
        val first = OpenFile(Uri.parse("content://files/1"), "First.kt", "")
        val second = OpenFile(Uri.parse("content://files/2"), "Second.kt", "")
        val editor = EditorSession(writeFile = {}, switchProject = {})
        editor.restoreFiles(listOf(first, second), first.uri)
        compose.setContent {
            OnlieCodesTheme {
                FileTabs(
                    editor.openFiles,
                    editor.activeFile,
                    onTabSelect = { editor.selectFile(it.uri) },
                    onTabClose = {}
                )
            }
        }

        compose.onNodeWithText("First.kt").assertIsSelected()
        compose.onNodeWithText("Second.kt").assertIsNotSelected()
        compose.onNodeWithContentDescription("Close First.kt").assertIsDisplayed()
        compose.onNodeWithContentDescription("Close Second.kt").assertIsDisplayed()

        compose.onNodeWithText("Second.kt").performClick()

        compose.onNodeWithText("Second.kt").assertIsSelected()
        compose.onNodeWithText("First.kt").assertIsNotSelected()
    }

    @Test
    @Config(qualifiers = "w800dp-h800dp-mdpi")
    fun tabsFromOlderSessionsUseDocumentIdsUntilTheirFoldersAreKnown() {
        val root = OpenFile(Uri.parse("content://files/1"), "Shared.kt", "", parentPath = "")
        val restored = OpenFile(Uri.parse("content://files/2"), "Shared.kt", "edited", "original")
        val editor = EditorSession(writeFile = {}, switchProject = {})
        editor.restoreFiles(listOf(root, restored), root.uri)
        compose.setContent {
            OnlieCodesTheme {
                FileTabs(editor.openFiles, editor.activeFile, onTabSelect = {}, onTabClose = {})
            }
        }

        compose.onNodeWithText("./Shared.kt").assertIsDisplayed()
        compose.onNodeWithText("Shared.kt (2)").assertIsDisplayed()

        compose.runOnIdle { editor.openFile(restored.copy(content = "original", parentPath = "src")) }

        compose.onNodeWithText("src/Shared.kt").assertIsDisplayed()
        compose.onNodeWithText("Shared.kt (2)").assertDoesNotExist()
    }
}
