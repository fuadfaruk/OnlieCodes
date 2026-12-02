package com.cusapps.onliecodes.ui.components

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.cusapps.onliecodes.model.EditorSession
import com.cusapps.onliecodes.model.OpenFile
import com.cusapps.onliecodes.ui.theme.OnlieCodesTheme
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
}
