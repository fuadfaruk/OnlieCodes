package com.cusapps.onliecodes.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cusapps.onliecodes.model.OpenFile
import com.cusapps.onliecodes.ui.theme.LocalEditorPalette

enum class DocumentUiStatus(val badge: String, val title: String, val detail: String) {
    SAVED(
        badge = "Saved",
        title = "Saved to original file",
        detail = "The editor matches the original file."
    ),
    DRAFT(
        badge = "Draft",
        title = "Draft only - original file not updated",
        detail = "Changes are kept as a local draft on this device. Save to update the original file."
    ),
    SAVING(
        badge = "Saving",
        title = "Saving draft to original file...",
        detail = "Writing your changes to the original file."
    );

    val isDraft: Boolean
        get() = this != SAVED
}

fun documentUiStatus(file: OpenFile, isSaving: Boolean): DocumentUiStatus = when {
    !file.isModified -> DocumentUiStatus.SAVED
    isSaving -> DocumentUiStatus.SAVING
    else -> DocumentUiStatus.DRAFT
}

@Composable
fun DocumentStatusBadge(
    status: DocumentUiStatus,
    modifier: Modifier = Modifier
) {
    val palette = LocalEditorPalette.current
    val accent = statusAccent(status, palette.warning, palette.muted)
    Box(
        modifier = modifier
            .background(accent.copy(alpha = 0.16f), RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = status.badge,
            color = accent,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
fun DocumentStatusBar(
    file: OpenFile,
    isSaving: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalEditorPalette.current
    val status = documentUiStatus(file, isSaving)
    val accent = statusAccent(status, palette.warning, palette.muted)
    val containerColor = if (status.isDraft) accent.copy(alpha = 0.10f) else palette.surface

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(containerColor)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (status == DocumentUiStatus.SAVING) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = accent
            )
        } else {
            Icon(
                imageVector = if (status.isDraft) Icons.Default.Edit else Icons.Default.CheckCircle,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = status.title,
                color = if (status.isDraft) accent else palette.text,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = status.detail,
                color = palette.muted,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun statusAccent(
    status: DocumentUiStatus,
    warning: Color,
    muted: Color
): Color = when (status) {
    DocumentUiStatus.SAVED -> muted
    DocumentUiStatus.DRAFT -> warning
    DocumentUiStatus.SAVING -> MaterialTheme.colorScheme.primary
}
