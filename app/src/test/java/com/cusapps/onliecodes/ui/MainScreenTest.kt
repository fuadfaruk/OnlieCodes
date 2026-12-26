package com.cusapps.onliecodes.ui

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import com.cusapps.onliecodes.model.DocumentEditingState
import com.cusapps.onliecodes.model.EditorSettings
import com.cusapps.onliecodes.model.OpenFile
import com.cusapps.onliecodes.model.ProjectFile
import com.cusapps.onliecodes.ui.components.EditorTextFieldTag
import com.cusapps.onliecodes.ui.theme.OnlieCodesTheme
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MainScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val first = OpenFile(Uri.parse("content://files/first.kt"), "first.kt", "edited", "original")
    private val second = OpenFile(Uri.parse("content://files/second.kt"), "second.kt", "edited", "original")
    private var displayedError by mutableStateOf<String?>(null)

    private fun showConfirmation(
        files: List<OpenFile>,
        isSaving: Boolean = false,
        errorMessage: String? = null,
        errorTitle: String = "Action Failed",
        onSave: () -> Unit = {},
        onDiscard: () -> Unit = {},
        onCancel: () -> Unit = {},
        onErrorDismissed: () -> Unit = {},
        isRestoringSession: Boolean = false,
        projectName: String? = "Project",
        pendingFiles: List<OpenFile>? = files,
        projectFiles: List<ProjectFile> = emptyList(),
        onDelete: (ProjectFile) -> Unit = {},
        onFileClick: (ProjectFile) -> Unit = {},
        onToggleExpand: (ProjectFile) -> Unit = {}
    ) {
        displayedError = errorMessage
        var selectedFile by mutableStateOf(files.firstOrNull())
        compose.setContent {
            OnlieCodesTheme {
                MainScreen(
                    projectName = projectName,
                    projectFiles = projectFiles,
                    openFiles = files,
                    activeFile = selectedFile,
                    projectMissing = false,
                    filesPendingSave = pendingFiles,
                    isSaving = isSaving,
                    errorMessage = displayedError,
                    errorTitle = errorTitle,
                    onOpenFolderClick = {},
                    onSelectProjectClick = {},
                    onInitializeProjectClick = {},
                    onProjectMissingDismissed = {},
                    onFileClick = onFileClick,
                    onToggleExpand = onToggleExpand,
                    onTabSelect = { selectedFile = it },
                    onTabClose = {},
                    onContentChange = {},
                    onSaveClick = {},
                    onSaveChanges = onSave,
                    onDiscardChanges = onDiscard,
                    onCancelChanges = onCancel,
                    onErrorDismissed = onErrorDismissed,
                    onCreateFile = { _, _ -> },
                    onCreateFolder = { _, _ -> },
                    onDeleteFile = onDelete,
                    onRenameFile = { _, _ -> },
                    isDarkTheme = true,
                    onToggleTheme = {},
                    isRestoringSession = isRestoringSession
                )
            }
        }
    }

    @Test
    @Config(qualifiers = "w320dp-h800dp-mdpi")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun longProjectTitleStaysOnOneLineWithSaveVisibleAndCanBeRevealed() {
        val projectName = "A long project name that cannot fit beside the toolbar actions"
        showConfirmation(listOf(first), projectName = projectName, pendingFiles = null)

        assertSingleLineEllipsis(compose.onNodeWithText(projectName))
        compose.onNodeWithContentDescription("Save to Original File").assertIsDisplayed().assertIsEnabled()
        compose.onNodeWithContentDescription("Options").assertIsDisplayed().performClick()
        compose.onNodeWithText("Show Project Name").performClick()

        val fullName = compose.onNode(hasText(projectName) and hasAnyAncestor(isDialog()))
        fullName.assertIsDisplayed()
        compose.onNodeWithText("Close").performClick()
        fullName.assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w320dp-h800dp-mdpi")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun longTreeFilenameStaysOnOneLineAndItsMenuRevealsTheFullPath() {
        val file = ProjectFile(
            "LongFileNameForTestingTheProjectDrawerWithNoSpaces.kt",
            Uri.parse("content://files/long-file"),
            isDirectory = false,
            parentPath = "source"
        )
        val folder = ProjectFile(
            "source", Uri.parse("content://files/source"), true,
            children = listOf(file), isExpanded = true
        )
        showConfirmation(emptyList(), pendingFiles = null, projectFiles = listOf(folder))
        compose.onNodeWithContentDescription("Toggle Sidebar").performClick()

        assertSingleLineEllipsis(compose.onNodeWithText(file.name, useUnmergedTree = true))
        compose.onNode(hasContentDescription("File Actions") and hasAnyAncestor(hasText(file.name)))
            .assertIsDisplayed().performClick()
        compose.onNodeWithText("Show Full Path").performClick()

        compose.onNodeWithText(file.relativePath).assertIsDisplayed()
        compose.onNodeWithText("Close").performClick()
        compose.onNodeWithText(file.relativePath).assertDoesNotExist()
        compose.onNodeWithText(file.name).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w360dp-h300dp-mdpi")
    fun switchingTabsRestoresEachDocumentsCursorSelectionAndScroll() {
        val longFirst = (1..120).joinToString("\n") { "first line $it" }
        val longSecond = (1..120).joinToString("\n") { "second line $it" }
        val files = listOf(
            OpenFile(Uri.parse("content://files/first.kt"), "first.kt", longFirst),
            OpenFile(Uri.parse("content://files/second.kt"), "second.kt", longSecond)
        )
        val states = files.associate { it.uri to DocumentEditingState() }
        var active by mutableStateOf(files.first())
        compose.setContent {
            OnlieCodesTheme {
                MainScreen(
                    projectName = "Project",
                    projectFiles = emptyList(),
                    openFiles = files,
                    activeFile = active,
                    projectMissing = false,
                    filesPendingSave = null,
                    isSaving = false,
                    errorMessage = null,
                    errorTitle = "Action Failed",
                    onOpenFolderClick = {},
                    onSelectProjectClick = {},
                    onInitializeProjectClick = {},
                    onProjectMissingDismissed = {},
                    onFileClick = {},
                    onToggleExpand = {},
                    onTabSelect = { active = it },
                    onTabClose = {},
                    onContentChange = {},
                    onSaveClick = {},
                    onSaveChanges = {},
                    onDiscardChanges = {},
                    onCancelChanges = {},
                    onErrorDismissed = {},
                    onCreateFile = { _, _ -> },
                    onCreateFolder = { _, _ -> },
                    onDeleteFile = {},
                    onRenameFile = { _, _ -> },
                    isDarkTheme = true,
                    onToggleTheme = {},
                    activeDocumentState = states.getValue(active.uri)
                )
            }
        }

        fun editorVerticalScroll(): Float =
            compose.onNodeWithTag(EditorTextFieldTag)
                .fetchSemanticsNode()
                .config[androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange]
                .value()

        fun scrollToBottom() {
            compose.onNodeWithTag(EditorTextFieldTag).performSemanticsAction(SemanticsActions.ScrollBy) {
                it(0f, 10000f)
            }
            compose.waitForIdle()
        }

        scrollToBottom()
        val firstScroll = editorVerticalScroll()
        assertTrue(firstScroll > 0f)
        states.getValue(files[0].uri).selection = TextRange(200, 230)
        val firstSelection = states.getValue(files[0].uri).selection

        compose.onNodeWithText("second.kt").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals(files[1].uri, active.uri)
        assertEquals(0f, editorVerticalScroll(), 0.5f)
        assertEquals(TextRange(0), states.getValue(files[1].uri).selection)

        scrollToBottom()
        val secondScroll = editorVerticalScroll()
        assertTrue(secondScroll > 0f)

        compose.onNodeWithText("first.kt").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals(files[0].uri, active.uri)
        assertEquals(firstScroll, editorVerticalScroll(), 0.5f)
        assertEquals(firstSelection, states.getValue(files[0].uri).selection)

        compose.onNodeWithText("second.kt").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals(files[1].uri, active.uri)
        assertEquals(secondScroll, editorVerticalScroll(), 0.5f)
    }

    private fun assertSingleLineEllipsis(node: SemanticsNodeInteraction) {
        node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { getLayout ->
            val layouts = mutableListOf<TextLayoutResult>()
            assertTrue(getLayout(layouts))
            val layout = layouts.single()
            assertEquals(1, layout.lineCount)
            assertTrue(layout.isLineEllipsized(0))
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-mdpi")
    fun compactDrawerDefaultsClosedAndOverlaysFullWidthEditor() {
        showConfirmation(listOf(first), pendingFiles = null)

        compose.onNodeWithText("PROJECT FILES").assertIsNotDisplayed()
        val editorWidth = compose.onNode(hasSetTextAction()).fetchSemanticsNode().boundsInRoot.width
        val screenWidth = compose.onRoot().fetchSemanticsNode().boundsInRoot.width
        assertTrue(editorWidth >= screenWidth - with(compose.density) { 24.dp.toPx() })

        compose.onNodeWithContentDescription("Toggle Sidebar").performClick()

        compose.onNodeWithText("PROJECT FILES").assertIsDisplayed()
        assertEquals(editorWidth, compose.onNode(hasSetTextAction()).fetchSemanticsNode().boundsInRoot.width, 1f)

        compose.onRoot().performTouchInput { click(Offset(width - 4f, height / 2f)) }

        compose.onNodeWithText("PROJECT FILES").assertIsNotDisplayed()
        compose.onNode(hasSetTextAction()).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-mdpi")
    fun compactFileSelectionClosesDrawerIncludingAlreadyActiveFile() {
        val targets = listOf(second, first).map { ProjectFile(it.name, it.uri, false) }
        val selections = mutableListOf<ProjectFile>()
        showConfirmation(
            listOf(first),
            pendingFiles = null,
            projectFiles = targets,
            onFileClick = selections::add
        )

        targets.forEach { target ->
            compose.onNodeWithContentDescription("Toggle Sidebar").performClick()
            compose.onNode(hasText(target.name) and !hasText("Saved") and !hasText("Draft"))
                .assertIsDisplayed()
                .performClick()

            compose.onNodeWithText("PROJECT FILES").assertIsNotDisplayed()
            compose.onNode(hasSetTextAction()).assertIsDisplayed()
        }

        assertEquals(targets, selections)
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-mdpi")
    fun compactFolderSelectionKeepsDrawerOpenForBrowsing() {
        val folder = ProjectFile("src", Uri.parse("content://files/src"), true)
        val expansions = mutableListOf<ProjectFile>()
        showConfirmation(
            listOf(first),
            pendingFiles = null,
            projectFiles = listOf(folder),
            onToggleExpand = expansions::add
        )

        compose.onNodeWithContentDescription("Toggle Sidebar").performClick()
        compose.onNodeWithText("src").performClick()

        assertEquals(listOf(folder), expansions)
        compose.onNodeWithText("PROJECT FILES").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w320dp-h800dp-mdpi")
    fun compactDrawerDismissesOnBackAndSwipe() {
        showConfirmation(listOf(first), pendingFiles = null)
        compose.onNodeWithContentDescription("Toggle Sidebar").performClick()
        compose.onNodeWithText("PROJECT FILES").assertIsDisplayed()

        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }

        compose.onNodeWithText("PROJECT FILES").assertIsNotDisplayed()
        compose.onNodeWithContentDescription("Toggle Sidebar").performClick()
        compose.onRoot().performTouchInput {
            swipe(start = Offset(width * 0.6f, height / 2f), end = Offset(0f, height / 2f))
        }

        compose.onNodeWithText("PROJECT FILES").assertIsNotDisplayed()
    }

    @Test
    @Config(qualifiers = "w600dp-h800dp-mdpi")
    fun wideSidebarRemainsInlineAndOpenAfterFileSelection() {
        val target = ProjectFile(first.name, first.uri, false)
        val selections = mutableListOf<ProjectFile>()
        showConfirmation(
            listOf(first),
            pendingFiles = null,
            projectFiles = listOf(target),
            onFileClick = selections::add
        )

        compose.onNodeWithText("PROJECT FILES").assertIsDisplayed()
        val withSidebar = compose.onNode(hasSetTextAction()).fetchSemanticsNode().boundsInRoot.width
        compose.onNode(hasText(target.name) and !hasText("Saved") and !hasText("Draft"))
            .assertIsDisplayed()
            .performClick()

        assertEquals(listOf(target), selections)
        compose.onNodeWithText("PROJECT FILES").assertIsDisplayed()
        compose.onNodeWithContentDescription("Toggle Sidebar").performClick()

        compose.onNodeWithText("PROJECT FILES").assertDoesNotExist()
        assertEquals(
            withSidebar + with(compose.density) { 280.dp.toPx() },
            compose.onNode(hasSetTextAction()).fetchSemanticsNode().boundsInRoot.width,
            1f
        )

        compose.onNodeWithContentDescription("Toggle Sidebar").performClick()
        compose.onNodeWithText("PROJECT FILES").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w800dp-h800dp-mdpi")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun onlyTheActiveFilesTreeRowIsSelectedWhenNamesMatch() {
        val folders = listOf("main", "test")
        val files = folders.map { OpenFile(Uri.parse("content://files/$it-document"), "Shared.kt", "", parentPath = it) }
        val tree = folders.zip(files) { folder, file ->
            ProjectFile(
                folder, Uri.parse("content://files/$folder"), true,
                children = listOf(ProjectFile(file.name, file.uri, false, parentPath = folder)),
                isExpanded = true
            )
        }
        showConfirmation(files, pendingFiles = null, projectFiles = tree)

        val rows = compose.onAllNodesWithText("Shared.kt")
        rows.assertCountEquals(2)
        rows[0].assertIsSelected()
        rows[1].assertIsNotSelected()

        compose.onNodeWithText("test/Shared.kt").assertIsDisplayed().performClick()

        rows[0].assertIsNotSelected()
        rows[1].assertIsSelected()
    }

    @Test
    fun sidebarCannotOpenWithoutProject() {
        showConfirmation(emptyList(), projectName = null, pendingFiles = null)

        compose.onNodeWithContentDescription("Toggle Sidebar").assertIsNotEnabled()
        compose.onNodeWithText("PROJECT FILES").assertDoesNotExist()
        compose.onNodeWithText("Open Folder").assertIsEnabled()
    }

    @Test
    fun singleModifiedFileOffersSaveDiscardAndCancel() {
        var saves = 0
        var discards = 0
        var cancels = 0
        showConfirmation(
            listOf(first),
            onSave = { saves++ },
            onDiscard = { discards++ },
            onCancel = { cancels++ }
        )

        compose.onNodeWithText("Save changes to 'first.kt' before continuing?").assertExists()
        compose.onNodeWithText("Save All").assertDoesNotExist()
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("Discard").performClick()
        compose.onNodeWithText("Cancel").performClick()

        assertEquals(1, saves)
        assertEquals(1, discards)
        assertEquals(1, cancels)
    }

    @Test
    fun multipleModifiedFilesOfferSaveAllAndListAffectedFiles() {
        var saves = 0
        showConfirmation(listOf(first, second), onSave = { saves++ })

        compose.onNode(hasText("first.kt") and hasAnyAncestor(isDialog())).assertExists()
        compose.onNode(hasText("second.kt") and hasAnyAncestor(isDialog())).assertExists()
        compose.onNodeWithText("Save").assertDoesNotExist()
        compose.onNodeWithText("Save All").performClick()

        assertEquals(1, saves)
    }

    @Test
    fun savingShowsProgressAndDisablesAllConfirmationActions() {
        showConfirmation(listOf(first, second), isSaving = true)

        compose.onNodeWithText("Saving changes...").assertExists()
        compose.onNodeWithText("Save All").assertIsNotEnabled()
        compose.onNodeWithText("Discard").assertIsNotEnabled()
        compose.onNodeWithText("Cancel").assertIsNotEnabled()
    }

    @Test
    fun failedSaveDisplaysErrorAndKeepsAllChoicesAvailable() {
        val error = "Could not save 'first.kt': Permission denied"
        showConfirmation(listOf(first), errorMessage = error, errorTitle = "Save Failed")

        compose.onNodeWithText("Save Failed").assertIsDisplayed()
        compose.onNodeWithText(error).assertIsDisplayed()
        compose.onNodeWithText("Save").assertIsEnabled()
        compose.onNodeWithText("Discard").assertIsEnabled()
        compose.onNodeWithText("Cancel").assertIsEnabled()
    }

    @Test
    fun manualSaveFailureShowsDismissibleSaveFailedDialog() {
        var dismissals = 0
        val error = "Could not save 'first.kt': Storage full. Your changes are still unsaved."
        showConfirmation(
            listOf(first),
            errorMessage = error,
            errorTitle = "Save Failed",
            onErrorDismissed = { displayedError = null; dismissals++ },
            pendingFiles = null
        )

        compose.onNodeWithText("Save Failed").assertIsDisplayed()
        compose.onNodeWithText("Action Failed").assertDoesNotExist()
        compose.onNodeWithText(error).assertIsDisplayed()
        compose.onNodeWithText("first.kt").assertExists()
        compose.onNodeWithText("OK").performClick()

        assertEquals(1, dismissals)
        compose.onNodeWithText("Save Failed").assertDoesNotExist()
        compose.onNodeWithText("first.kt").assertIsDisplayed()
        compose.onNodeWithContentDescription("Save to Original File").assertIsEnabled()
    }

    @Test
    fun saveAllFailureIsVisibleBeforeLongPendingFileList() {
        val files = (1..20).map { index ->
            first.copy(uri = Uri.parse("content://files/file$index.kt"), name = "file$index.kt")
        }
        val error = "Could not save 'file1.kt': Permission denied"
        showConfirmation(files, errorTitle = "Save Failed")
        compose.onNode(hasText("file20.kt") and hasAnyAncestor(isDialog())).performScrollTo().assertIsDisplayed()

        compose.runOnIdle { displayedError = error }

        compose.onNodeWithText("Save Failed").assertIsDisplayed()
        compose.onNodeWithText(error).assertIsDisplayed()
        compose.onNodeWithText("Save All").assertIsEnabled()
        compose.onNodeWithText("Cancel").assertIsEnabled()
    }

    @Test
    fun resolvedChangesOfferContinueRatherThanSavingZeroFiles() {
        showConfirmation(emptyList())

        compose.onNodeWithText("There are no unsaved changes left. Continue?").assertExists()
        compose.onNodeWithText("Continue").assertIsEnabled()
        compose.onNodeWithText("Cancel").assertIsEnabled()
        compose.onNodeWithText("Save").assertDoesNotExist()
        compose.onNodeWithText("Discard").assertDoesNotExist()
    }

    private fun showDeleteConfirmation(
        target: ProjectFile,
        files: List<OpenFile>,
        onDelete: (ProjectFile) -> Unit = {}
    ) {
        showConfirmation(files, pendingFiles = null, projectFiles = listOf(target), onDelete = onDelete)
        compose.onNodeWithContentDescription("Toggle Sidebar").performClick()
        compose.onNodeWithContentDescription("File Actions").performClick()
        compose.onNodeWithText("Delete").performClick()
    }

    @Test
    fun deletingModifiedInactiveFileWarnsBeforeExplicitlyDiscardingEditsAndDraft() {
        val target = ProjectFile(first.name, first.uri, false)
        val deletions = mutableListOf<ProjectFile>()
        showDeleteConfirmation(target, listOf(second.copy(content = "original"), first), deletions::add)

        compose.onNodeWithText("Are you sure you want to delete 'first.kt'?").assertIsDisplayed()
        compose.onNodeWithText(
            "This file has unsaved changes. Deleting it will permanently discard those changes and remove its recovery draft. This cannot be undone."
        ).assertIsDisplayed()
        compose.onNodeWithText("Delete").assertDoesNotExist()
        assertEquals(emptyList<ProjectFile>(), deletions)

        compose.onNodeWithText("Delete and Discard").performClick()

        assertEquals(listOf(target), deletions)
        compose.onNodeWithText("Delete Confirmation").assertDoesNotExist()
    }

    @Test
    fun cancelingDeletionLeavesModifiedTabOpenWithoutInvokingDelete() {
        val target = ProjectFile(first.name, first.uri, false)
        var deletions = 0
        showDeleteConfirmation(target, listOf(first), onDelete = { deletions++ })

        compose.onNodeWithText("Delete and Discard").assertIsEnabled()
        compose.onNodeWithText("Cancel").performClick()

        assertEquals(0, deletions)
        compose.onNodeWithText("Delete Confirmation").assertDoesNotExist()
        compose.onNode(hasText("first.kt") and hasText("Draft")).assertIsDisplayed()
    }

    @Test
    fun deletingCleanFileDoesNotWarnAboutAnotherTabsUnsavedEdits() {
        val target = ProjectFile(first.name, first.uri, false)
        val deletions = mutableListOf<ProjectFile>()
        showDeleteConfirmation(target, listOf(second, first.copy(content = "original")), deletions::add)

        compose.onNodeWithText("Delete and Discard").assertDoesNotExist()
        compose.onNodeWithText(
            "This will permanently delete the file and any local recovery draft. This cannot be undone."
        ).assertIsDisplayed()
        compose.onNodeWithText("Delete").performClick()

        assertEquals(listOf(target), deletions)
    }

    @Test
    fun deletingUnopenedFileWarnsAboutDraftLossWithoutMatchingDirtyTabByName() {
        val target = ProjectFile(first.name, second.uri, false)
        showDeleteConfirmation(target, listOf(first))

        compose.onNodeWithText("Delete and Discard").assertDoesNotExist()
        compose.onNodeWithText(
            "This will permanently delete the file and any local recovery draft. This cannot be undone."
        ).assertIsDisplayed()
        compose.onNodeWithText("Delete").assertIsEnabled()
    }

    @Test
    fun deletingFolderWarnsThatAllContentsWillBePermanentlyDeleted() {
        val target = ProjectFile("folder", Uri.parse("content://files/folder"), true)
        showDeleteConfirmation(target, listOf(first))

        compose.onNodeWithText(
            "This will permanently delete the folder and all its contents. This cannot be undone."
        ).assertIsDisplayed()
        compose.onNodeWithText("Delete and Discard").assertDoesNotExist()
        compose.onNodeWithText("Delete").assertIsEnabled()
    }

    @Test
    fun settingsDialogExposesAppearanceAndEditingControlsAndPersistsChanges() {
        var settings by mutableStateOf(EditorSettings())
        var toggles = 0
        compose.setContent {
            OnlieCodesTheme {
                MainScreen(
                    projectName = "Project",
                    projectFiles = emptyList(),
                    openFiles = listOf(first),
                    activeFile = first,
                    projectMissing = false,
                    filesPendingSave = null,
                    isSaving = false,
                    errorMessage = null,
                    errorTitle = "Action Failed",
                    onOpenFolderClick = {},
                    onSelectProjectClick = {},
                    onInitializeProjectClick = {},
                    onProjectMissingDismissed = {},
                    onFileClick = {},
                    onToggleExpand = {},
                    onTabSelect = {},
                    onTabClose = {},
                    onContentChange = {},
                    onSaveClick = {},
                    onSaveChanges = {},
                    onDiscardChanges = {},
                    onCancelChanges = {},
                    onErrorDismissed = {},
                    onCreateFile = { _, _ -> },
                    onCreateFolder = { _, _ -> },
                    onDeleteFile = {},
                    onRenameFile = { _, _ -> },
                    isDarkTheme = true,
                    onToggleTheme = { toggles++ },
                    editorSettings = settings,
                    onEditorSettingsChange = { settings = it }
                )
            }
        }

        compose.onNodeWithContentDescription("Options").performClick()
        compose.onNodeWithText("Settings").performClick()

        compose.onNodeWithText("Dark Theme").assertIsDisplayed()
        compose.onNodeWithText("Font Size").assertIsDisplayed()
        compose.onNodeWithText("Line Spacing").assertIsDisplayed()
        compose.onNodeWithText("Soft Wrap").assertExists()
        compose.onNodeWithText("2 spaces").assertExists()
        compose.onNodeWithText("4 spaces").assertExists()
        compose.onNodeWithText("8 spaces").assertExists()
        compose.onNodeWithText("Use Tabs").assertExists()

        compose.onNodeWithContentDescription("Soft Wrap").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Soft Wrap").performClick()
        assertEquals(false, settings.softWrap)
        compose.onNodeWithText("2 spaces").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("2 spaces").performClick()
        assertEquals(2, settings.indentWidth)
        compose.onNodeWithContentDescription("Use Tabs").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Use Tabs").performClick()
        assertEquals(true, settings.useTabs)
        compose.onNodeWithContentDescription("Dark Theme").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Dark Theme").performClick()
        assertEquals(1, toggles)

        compose.onNodeWithText("Done").performClick()
        compose.onNodeWithText("Settings").assertDoesNotExist()
    }

    @Test
    fun documentStatusBarExplicitlyDistinguishesSavedDraftAndSavingStates() {
        val clean = first.copy(content = "original")
        var active by mutableStateOf(clean)
        var saving by mutableStateOf(false)
        compose.setContent {
            OnlieCodesTheme {
                MainScreen(
                    projectName = "Project",
                    projectFiles = emptyList(),
                    openFiles = listOf(active),
                    activeFile = active,
                    projectMissing = false,
                    filesPendingSave = null,
                    isSaving = saving,
                    errorMessage = null,
                    errorTitle = "Action Failed",
                    onOpenFolderClick = {},
                    onSelectProjectClick = {},
                    onInitializeProjectClick = {},
                    onProjectMissingDismissed = {},
                    onFileClick = {},
                    onToggleExpand = {},
                    onTabSelect = {},
                    onTabClose = {},
                    onContentChange = {},
                    onSaveClick = {},
                    onSaveChanges = {},
                    onDiscardChanges = {},
                    onCancelChanges = {},
                    onErrorDismissed = {},
                    onCreateFile = { _, _ -> },
                    onCreateFolder = { _, _ -> },
                    onDeleteFile = {},
                    onRenameFile = { _, _ -> },
                    isDarkTheme = true,
                    onToggleTheme = {}
                )
            }
        }

        compose.onNodeWithText("Saved to original file").assertIsDisplayed()
        compose.onNodeWithText("The editor matches the original file.").assertIsDisplayed()

        compose.runOnIdle { active = first }
        compose.onNodeWithText("Draft only - original file not updated").assertIsDisplayed()
        compose.onNodeWithText(
            "Changes are kept as a local draft on this device. Save to update the original file."
        ).assertIsDisplayed()
        compose.onNodeWithText("Saved to original file").assertDoesNotExist()

        compose.runOnIdle { saving = true }
        compose.onNodeWithText("Saving draft to original file...").assertIsDisplayed()
    }

    @Test
    fun recoveryShowsProgressAndPreventsEditingOrSwitchingProjects() {
        showConfirmation(
            listOf(first),
            errorMessage = "Recovery warning",
            isRestoringSession = true,
            projectName = null,
            pendingFiles = null
        )

        compose.onNodeWithText("Restoring session...").assertExists()
        compose.onNodeWithContentDescription("Toggle Sidebar").assertIsNotEnabled()
        compose.onNodeWithText("Open Folder").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Save to Original File").assertIsNotEnabled()
        compose.onNodeWithText("edited").assertDoesNotExist()
        compose.onNodeWithText("Recovery warning").assertDoesNotExist()
        compose.onNodeWithContentDescription("Options").performClick()
        compose.onNodeWithText("Open New Project").assertIsNotEnabled()
    }
}
