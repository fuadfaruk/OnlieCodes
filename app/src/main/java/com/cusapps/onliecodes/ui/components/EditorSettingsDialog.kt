package com.cusapps.onliecodes.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.cusapps.onliecodes.model.EditorSettings
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorSettingsDialog(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    settings: EditorSettings,
    onSettingsChange: (EditorSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val normalized = settings.normalized()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Settings") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Appearance", style = MaterialTheme.typography.titleSmall)
                SettingsSwitchRow(
                    label = "Dark Theme",
                    checked = isDarkTheme,
                    onCheckedChange = { onToggleTheme() }
                )

                Text("Editor", style = MaterialTheme.typography.titleSmall)
                SettingsSlider(
                    label = "Font Size",
                    valueLabel = "${normalized.fontSizeSp.roundToInt()} sp",
                    value = normalized.fontSizeSp,
                    valueRange = EditorSettings.MIN_FONT_SIZE_SP..EditorSettings.MAX_FONT_SIZE_SP,
                    steps = (EditorSettings.MAX_FONT_SIZE_SP - EditorSettings.MIN_FONT_SIZE_SP).toInt() - 1,
                    onValueChange = { value ->
                        onSettingsChange(normalized.copy(fontSizeSp = value.roundToInt().toFloat()))
                    }
                )
                SettingsSlider(
                    label = "Line Spacing",
                    valueLabel = String.format(Locale.US, "%.1fx", normalized.lineSpacingMultiplier),
                    value = normalized.lineSpacingMultiplier,
                    valueRange = EditorSettings.MIN_LINE_SPACING_MULTIPLIER..EditorSettings.MAX_LINE_SPACING_MULTIPLIER,
                    steps = 9,
                    onValueChange = { value ->
                        onSettingsChange(
                            normalized.copy(lineSpacingMultiplier = (value * 10).roundToInt() / 10f)
                        )
                    }
                )
                SettingsSwitchRow(
                    label = "Soft Wrap",
                    checked = normalized.softWrap,
                    onCheckedChange = { onSettingsChange(normalized.copy(softWrap = it)) }
                )

                Text("Indentation", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "Indent Width",
                    style = MaterialTheme.typography.bodyMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EditorSettings.ALLOWED_INDENT_WIDTHS.forEach { width ->
                        FilterChip(
                            selected = normalized.indentWidth == width,
                            onClick = { onSettingsChange(normalized.copy(indentWidth = width)) },
                            label = { Text("$width spaces") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                SettingsSwitchRow(
                    label = "Use Tabs",
                    checked = normalized.useTabs,
                    onCheckedChange = { onSettingsChange(normalized.copy(useTabs = it)) }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.semantics { contentDescription = label }
        )
    }
}

@Composable
private fun SettingsSlider(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            modifier = Modifier.semantics { contentDescription = label }
        )
    }
}
