package com.cusapps.onliecodes.model

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EditorSettingsTest {
    @Test
    fun normalizationClampsInvalidValuesToSupportedRanges() {
        val normalized = EditorSettings(
            fontSizeSp = 100f,
            lineSpacingMultiplier = Float.NaN,
            softWrap = false,
            indentWidth = 3,
            useTabs = true
        ).normalized()

        assertEquals(EditorSettings.MAX_FONT_SIZE_SP, normalized.fontSizeSp)
        assertEquals(EditorSettings.DEFAULT_LINE_SPACING_MULTIPLIER, normalized.lineSpacingMultiplier)
        assertEquals(false, normalized.softWrap)
        assertEquals(EditorSettings.DEFAULT_INDENT_WIDTH, normalized.indentWidth)
        assertEquals(true, normalized.useTabs)

        assertEquals(EditorSettings.MIN_FONT_SIZE_SP, EditorSettings(fontSizeSp = 1f).normalized().fontSizeSp)
        assertEquals(EditorSettings.MAX_LINE_SPACING_MULTIPLIER, EditorSettings(lineSpacingMultiplier = 9f).normalized().lineSpacingMultiplier)
        assertEquals(EditorSettings.MIN_LINE_SPACING_MULTIPLIER, EditorSettings(lineSpacingMultiplier = 0.1f).normalized().lineSpacingMultiplier)
    }

    @Test
    fun indentUnitFollowsWidthAndTabsSetting() {
        assertEquals("  ", EditorSettings(indentWidth = 2).indentUnit)
        assertEquals("        ", EditorSettings(indentWidth = 8).indentUnit)
        assertEquals("\t", EditorSettings(indentWidth = 2, useTabs = true).indentUnit)
    }

    @Test
    fun storeRoundTripsSettingsThroughPreferences() {
        val preferences = RuntimeEnvironment.getApplication()
            .getSharedPreferences("editor-settings-test", Context.MODE_PRIVATE)
        val store = EditorSettingsStore(preferences)
        assertEquals(EditorSettings(), store.load())

        val settings = EditorSettings(
            fontSizeSp = 18f,
            lineSpacingMultiplier = 1.7f,
            softWrap = false,
            indentWidth = 2,
            useTabs = true
        )
        store.save(settings)

        assertEquals(settings, store.load())
    }
}
