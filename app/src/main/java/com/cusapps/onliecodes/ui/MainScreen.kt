package com.cusapps.onliecodes.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cusapps.onliecodes.model.DocumentEditingState
import com.cusapps.onliecodes.model.EditorSettings
import com.cusapps.onliecodes.model.OpenFile
import com.cusapps.onliecodes.model.ProjectFile
import com.cusapps.onliecodes.ui.components.CodeEditor
import com.cusapps.onliecodes.ui.components.DocumentStatusBar
import com.cusapps.onliecodes.ui.components.EditorSettingsDialog
import com.cusapps.onliecodes.ui.components.FileTabs
import com.cusapps.onliecodes.ui.components.FileTree
import com.cusapps.onliecodes.ui.theme.LocalEditorPalette
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    projectName: String?,
    projectFiles: List<ProjectFile>,
    openFiles: List<OpenFile>,
    activeFile: OpenFile?,
    projectMissing: Boolean,
    filesPendingSave: List<OpenFile>?,
    isSaving: Boolean,
    errorMessage: String?,
    errorTitle: String,
    onOpenFolderClick: () -> Unit,
    onSelectProjectClick: () -> Unit,
    onInitializeProjectClick: () -> Unit,
    onProjectMissingDismissed: () -> Unit,
    onFileClick: (ProjectFile) -> Unit,
    onToggleExpand: (ProjectFile) -> Unit,
    onTabSelect: (OpenFile) -> Unit,
    onTabClose: (OpenFile) -> Unit,
    onContentChange: (String) -> Unit,
    onSaveClick: () -> Unit,
    onSaveChanges: () -> Unit,
    onDiscardChanges: () -> Unit,
    onCancelChanges: () -> Unit,
    onErrorDismissed: () -> Unit,
    onCreateFile: (ProjectFile?, String) -> Unit,
    onCreateFolder: (ProjectFile?, String) -> Unit,
    onDeleteFile: (ProjectFile) -> Unit,
    onRenameFile: (ProjectFile, String) -> Unit,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    editorSettings: EditorSettings = EditorSettings(),
    onEditorSettingsChange: (EditorSettings) -> Unit = {},
    activeDocumentState: DocumentEditingState? = null,
    isRestoringSession: Boolean = false
) {
    var showSidebar by remember { mutableStateOf(true) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showOptionsMenu by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var revealedLabel by remember(projectName) { mutableStateOf<Pair<String, String>?>(null) }
    
    // Dialog States
    var showCreateFileDialog by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    
    var dialogTargetFile by remember { mutableStateOf<ProjectFile?>(null) }
    var dialogInputText by remember { mutableStateOf("") }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompact = maxWidth < 600.dp
        val sidebarAvailable = projectName != null && !isRestoringSession
        val palette = LocalEditorPalette.current

        LaunchedEffect(isCompact, sidebarAvailable) {
            if (!isCompact || !sidebarAvailable) drawerState.close()
        }
        BackHandler(enabled = isCompact && drawerState.isOpen) {
            scope.launch { drawerState.close() }
        }

        val sidebar: @Composable () -> Unit = {
            FileTree(
                projectFiles = projectFiles,
                activeFileUri = activeFile?.uri,
                onFileClick = { file ->
                    onFileClick(file)
                    if (isCompact) scope.launch { drawerState.close() }
                },
                onToggleExpand = onToggleExpand,
                onCreateFile = { parent ->
                    dialogTargetFile = parent
                    dialogInputText = ""
                    showCreateFileDialog = true
                },
                onCreateFolder = { parent ->
                    dialogTargetFile = parent
                    dialogInputText = ""
                    showCreateFolderDialog = true
                },
                onDeleteFile = { target ->
                    dialogTargetFile = target
                    showDeleteDialog = true
                },
                onRenameFile = { target ->
                    dialogTargetFile = target
                    dialogInputText = target.name
                    showRenameDialog = true
                },
                onShowPath = { target ->
                    revealedLabel = "Project-Relative Path" to target.relativePath
                }
            )
        }

        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = isCompact && sidebarAvailable,
            drawerContent = {
                if (isCompact && sidebarAvailable) {
                    ModalDrawerSheet(
                        modifier = Modifier
                            .widthIn(max = (maxWidth - 48.dp).coerceAtLeast(0.dp))
                            .width(280.dp),
                        drawerContainerColor = palette.surface
                    ) {
                        sidebar()
                    }
                }
            }
        ) {
            Scaffold(
                contentWindowInsets = ScaffoldDefaults.contentWindowInsets.union(WindowInsets.ime),
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = projectName ?: "Onlie Codes",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        navigationIcon = {
                            IconButton(
                                enabled = sidebarAvailable,
                                onClick = {
                                    if (isCompact) {
                                        scope.launch {
                                            if (drawerState.isOpen) drawerState.close() else drawerState.open()
                                        }
                                    } else {
                                        showSidebar = !showSidebar
                                    }
                                }
                            ) {
                                Icon(Icons.Default.Menu, contentDescription = "Toggle Sidebar")
                            }
                        },
                        actions = {
                            if (projectName == null) {
                                Button(onClick = onOpenFolderClick, enabled = !isSaving && !isRestoringSession) {
                                    Icon(Icons.Default.FolderOpen, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Open Folder")
                                }
                            }
                            if (activeFile != null) {
                                IconButton(onClick = onSaveClick, enabled = activeFile.isModified && !isSaving && !isRestoringSession) {
                                    if (isSaving) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Save,
                                            contentDescription = "Save to Original File",
                                            tint = if (activeFile.isModified) MaterialTheme.colorScheme.primary else Color.Gray
                                        )
                                    }
                                }
                            }
                            Box {
                                IconButton(onClick = { showOptionsMenu = true }) {
                                    Icon(Icons.Default.MoreVert, contentDescription = "Options")
                                }
                                DropdownMenu(
                                    expanded = showOptionsMenu,
                                    onDismissRequest = { showOptionsMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Open New Project") },
                                        enabled = !isSaving && !isRestoringSession,
                                        leadingIcon = { Icon(Icons.Default.CreateNewFolder, contentDescription = null) },
                                        onClick = {
                                            showOptionsMenu = false
                                            onInitializeProjectClick()
                                        }
                                    )
                                    if (projectName != null) {
                                        DropdownMenuItem(
                                            text = { Text("Show Project Name") },
                                            leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                                            onClick = {
                                                showOptionsMenu = false
                                                revealedLabel = "Project Name" to projectName
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Settings") },
                                        leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                        onClick = {
                                            showOptionsMenu = false
                                            showSettingsDialog = true
                                        }
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface,
                            navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                            actionIconContentColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }
            ) { paddingValues ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .background(palette.background)
                ) {
                    if (!isCompact && showSidebar && sidebarAvailable) sidebar()

                    // Editor Work Area
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(1f)
                    ) {
                        if (isRestoringSession) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator()
                                    Text("Restoring session...", color = palette.muted)
                                }
                            }
                        } else if (openFiles.isNotEmpty()) {
                            FileTabs(
                                openFiles = openFiles,
                                activeFile = activeFile,
                                onTabSelect = onTabSelect,
                                onTabClose = onTabClose,
                                canCloseTabs = !isSaving
                            )

                            if (activeFile != null) {
                                DocumentStatusBar(
                                    file = activeFile,
                                    isSaving = isSaving
                                )
                                CodeEditor(
                                    content = activeFile.content,
                                    onContentChange = onContentChange,
                                    modifier = Modifier.fillMaxSize(),
                                    documentKey = activeFile.uri,
                                    settings = editorSettings,
                                    editingState = activeDocumentState
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (projectName == null) "Open a directory to begin coding" else "Select a file to edit",
                                    color = palette.muted
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    revealedLabel?.let { (title, value) ->
        AlertDialog(
            onDismissRequest = { revealedLabel = null },
            title = { Text(title) },
            text = {
                SelectionContainer(
                    modifier = Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState())
                ) {
                    Text(value)
                }
            },
            confirmButton = {
                TextButton(onClick = { revealedLabel = null }) { Text("Close") }
            }
        )
    }

    if (filesPendingSave != null) {
        AlertDialog(
            onDismissRequest = { if (!isSaving) onCancelChanges() },
            title = { Text(if (errorMessage != null) errorTitle else "Unsaved Changes") },
            text = {
                // Bring a new failure into view even if the file list was scrolled.
                val scrollState = key(errorMessage) { rememberScrollState() }
                Column(
                    modifier = Modifier.heightIn(max = 280.dp).verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (errorMessage != null) {
                        Text(errorMessage, color = MaterialTheme.colorScheme.error)
                    }
                    if (filesPendingSave.isEmpty()) {
                        Text("There are no unsaved changes left. Continue?")
                    } else if (filesPendingSave.size == 1) {
                        Text("Save changes to '${filesPendingSave.single().name}' before continuing?")
                    } else {
                        Text("Save changes to these ${filesPendingSave.size} files before continuing?")
                        filesPendingSave.forEach { Text(it.name) }
                    }
                    if (filesPendingSave.isNotEmpty()) Text("Discard will lose unsaved changes.")
                    if (isSaving) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text("Saving changes...")
                    }
                }
            },
            confirmButton = {
                Button(onClick = onSaveChanges, enabled = !isSaving) {
                    Text(when (filesPendingSave.size) {
                        0 -> "Continue"
                        1 -> "Save"
                        else -> "Save All"
                    })
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = onCancelChanges, enabled = !isSaving) { Text("Cancel") }
                    if (filesPendingSave.isNotEmpty()) {
                        TextButton(
                            onClick = onDiscardChanges,
                            enabled = !isSaving,
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) { Text("Discard") }
                    }
                }
            }
        )
    } else if (errorMessage != null && !isRestoringSession) {
        AlertDialog(
            onDismissRequest = onErrorDismissed,
            title = { Text(errorTitle) },
            text = {
                Text(
                    errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState())
                )
            },
            confirmButton = {
                TextButton(onClick = onErrorDismissed) { Text("OK") }
            }
        )
    }

    // Dialog: Create File
    if (showCreateFileDialog) {
        AlertDialog(
            onDismissRequest = { showCreateFileDialog = false },
            title = { Text("Create File") },
            text = {
                OutlinedTextField(
                    value = dialogInputText,
                    onValueChange = { dialogInputText = it },
                    label = { Text("File Name") },
                    supportingText = { Text("Include the extension, e.g. file1.txt") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateFile(dialogTargetFile, dialogInputText)
                        showCreateFileDialog = false
                    },
                    enabled = dialogInputText.isNotBlank()
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFileDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Dialog: Create Folder
    if (showCreateFolderDialog) {
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            title = { Text("Create Folder") },
            text = {
                OutlinedTextField(
                    value = dialogInputText,
                    onValueChange = { dialogInputText = it },
                    label = { Text("Folder Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateFolder(dialogTargetFile, dialogInputText)
                        showCreateFolderDialog = false
                    },
                    enabled = dialogInputText.isNotBlank()
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolderDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Dialog: Rename File/Folder
    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename") },
            text = {
                OutlinedTextField(
                    value = dialogInputText,
                    onValueChange = { dialogInputText = it },
                    label = { Text("New Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = dialogTargetFile
                        if (target != null) {
                            onRenameFile(target, dialogInputText)
                            showRenameDialog = false
                        }
                    },
                    enabled = dialogTargetFile != null && dialogInputText.isNotBlank()
                ) { Text("Rename") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Dialog: Delete Confirmation
    if (showDeleteDialog) {
        val target = dialogTargetFile
        val hasUnsavedChanges = openFiles.any { it.uri == target?.uri && it.isModified }
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Confirmation") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Are you sure you want to delete '${target?.name}'?")
                    Text(
                        when {
                            hasUnsavedChanges -> "This file has unsaved changes. Deleting it will permanently discard those changes and remove its recovery draft. This cannot be undone."
                            target?.isDirectory == true -> "This will permanently delete the folder and all its contents. This cannot be undone."
                            else -> "This will permanently delete the file and any local recovery draft. This cannot be undone."
                        },
                        color = if (hasUnsavedChanges) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        if (target != null) {
                            onDeleteFile(target)
                            showDeleteDialog = false
                        }
                    }
                ) { Text(if (hasUnsavedChanges) "Delete and Discard" else "Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Dialog: Settings
    if (showSettingsDialog) {
        EditorSettingsDialog(
            isDarkTheme = isDarkTheme,
            onToggleTheme = onToggleTheme,
            settings = editorSettings,
            onSettingsChange = onEditorSettingsChange,
            onDismiss = { showSettingsDialog = false }
        )
    }

    // Dialog: Project Folder Missing
    if (projectMissing && !isRestoringSession && filesPendingSave == null && errorMessage == null) {
        AlertDialog(
            onDismissRequest = { onProjectMissingDismissed() },
            title = { Text("Project Folder Not Found") },
            text = {
                Text("The current project folder is unavailable. It may have been moved or deleted, or its access permission was removed. Recovered drafts are kept open. Select the folder again or choose a new project to continue.")
            },
            confirmButton = {
                Button(onClick = onSelectProjectClick) { Text("Select New Project Folder") }
            },
            dismissButton = {
                TextButton(onClick = onInitializeProjectClick) { Text("Initialize New Project") }
            }
        )
    }
}
