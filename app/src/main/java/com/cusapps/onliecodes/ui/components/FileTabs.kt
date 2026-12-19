package com.cusapps.onliecodes.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cusapps.onliecodes.model.OpenFile
import com.cusapps.onliecodes.ui.theme.LocalEditorPalette
import kotlinx.coroutines.CompletableDeferred

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileTabs(
    openFiles: List<OpenFile>,
    activeFile: OpenFile?,
    onTabSelect: (OpenFile) -> Unit,
    onTabClose: (OpenFile) -> Unit,
    modifier: Modifier = Modifier,
    canCloseTabs: Boolean = true
) {
    val palette = LocalEditorPalette.current
    val activeUri = activeFile?.uri
    val tabsByName = openFiles.groupBy { it.name }
    val activeTabRequester = remember(activeUri) { BringIntoViewRequester() }
    val activeTabPlaced = remember(activeUri) { CompletableDeferred<Unit>() }
    val revealActiveTab = remember(activeUri) {
        Modifier
            .bringIntoViewRequester(activeTabRequester)
            .onGloballyPositioned { activeTabPlaced.complete(Unit) }
    }
    LaunchedEffect(activeUri) {
        if (activeUri != null) {
            // Newly opened tabs have no bounds until their first layout.
            activeTabPlaced.await()
            activeTabRequester.bringIntoView()
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(palette.background)
            .selectableGroup()
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically
    ) {
        openFiles.forEach { openFile ->
            val isActive = openFile.uri == activeUri
            val sameName = tabsByName.getValue(openFile.name)
            val label = if (sameName.size == 1) {
                openFile.name
            } else {
                val path = openFile.parentPath?.let { "${it.ifEmpty { "." }}/${openFile.name}" }
                if (path == null || sameName.count { it.parentPath == openFile.parentPath } > 1) {
                    // Older sessions may not have saved the folder path.
                    val id = openFile.uri.lastPathSegment?.takeIf { segment ->
                        sameName.count { it.uri.lastPathSegment == segment } == 1
                    } ?: openFile.uri.toString()
                    "${path ?: openFile.name} ($id)"
                } else {
                    path
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .then(if (isActive) revealActiveTab else Modifier)
                    .background(if (isActive) palette.surface else Color.Transparent)
                    .selectable(
                        selected = isActive,
                        role = Role.Tab,
                        onClick = { onTabSelect(openFile) }
                    )
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    color = if (isActive) MaterialTheme.colorScheme.primary else palette.muted,
                    fontSize = 14.sp,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                )
                Spacer(modifier = Modifier.width(8.dp))
                DocumentStatusBadge(
                    status = if (openFile.isModified) DocumentUiStatus.DRAFT else DocumentUiStatus.SAVED
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close $label",
                    tint = if (isActive) MaterialTheme.colorScheme.primary else palette.muted,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable(enabled = canCloseTabs, role = Role.Button) { onTabClose(openFile) }
                )
            }
            // Vertical divider between tabs
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.dp)
                    .background(palette.selection)
            )
        }
    }
}
