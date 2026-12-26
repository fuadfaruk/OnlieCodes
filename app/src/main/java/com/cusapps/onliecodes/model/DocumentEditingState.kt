package com.cusapps.onliecodes.model

import androidx.compose.foundation.ScrollState
import androidx.compose.ui.text.TextRange

class DocumentEditingState {
    var selection: TextRange = TextRange(0)
    val verticalScroll = ScrollState(0)
    val horizontalScroll = ScrollState(0)

    fun clampedSelection(textLength: Int): TextRange {
        val length = textLength.coerceAtLeast(0)
        return TextRange(
            selection.start.coerceIn(0, length),
            selection.end.coerceIn(0, length)
        )
    }
}
