package com.cusapps.onliecodes.model

import android.content.SharedPreferences

class EditorSettingsStore(
    private val preferences: SharedPreferences
) {
    fun load(): EditorSettings = EditorSettings(
        fontSizeSp = preferences.getFloat(KEY_FONT_SIZE_SP, EditorSettings.DEFAULT_FONT_SIZE_SP),
        lineSpacingMultiplier = preferences.getFloat(
            KEY_LINE_SPACING_MULTIPLIER,
            EditorSettings.DEFAULT_LINE_SPACING_MULTIPLIER
        ),
        softWrap = preferences.getBoolean(KEY_SOFT_WRAP, true),
        indentWidth = preferences.getInt(KEY_INDENT_WIDTH, EditorSettings.DEFAULT_INDENT_WIDTH),
        useTabs = preferences.getBoolean(KEY_USE_TABS, false)
    ).normalized()

    fun save(settings: EditorSettings) {
        val normalized = settings.normalized()
        preferences.edit()
            .putFloat(KEY_FONT_SIZE_SP, normalized.fontSizeSp)
            .putFloat(KEY_LINE_SPACING_MULTIPLIER, normalized.lineSpacingMultiplier)
            .putBoolean(KEY_SOFT_WRAP, normalized.softWrap)
            .putInt(KEY_INDENT_WIDTH, normalized.indentWidth)
            .putBoolean(KEY_USE_TABS, normalized.useTabs)
            .apply()
    }

    private companion object {
        const val KEY_FONT_SIZE_SP = "editor_font_size_sp"
        const val KEY_LINE_SPACING_MULTIPLIER = "editor_line_spacing_multiplier"
        const val KEY_SOFT_WRAP = "editor_soft_wrap"
        const val KEY_INDENT_WIDTH = "editor_indent_width"
        const val KEY_USE_TABS = "editor_use_tabs"
    }
}
