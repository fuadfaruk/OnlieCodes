package com.cusapps.onliecodes.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.FormatIndentDecrease
import androidx.compose.material.icons.filled.FormatIndentIncrease
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LastPage
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.cusapps.onliecodes.model.DocumentEditingState
import com.cusapps.onliecodes.model.EditorSettings
import com.cusapps.onliecodes.ui.theme.*
import java.util.regex.Pattern

@OptIn(ExperimentalMaterial3Api::class, ExperimentalTextApi::class)
@Composable
fun CodeEditor(
    content: String,
    onContentChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    documentKey: Any? = null,
    settings: EditorSettings = EditorSettings(),
    editingState: DocumentEditingState? = null
) {
    val palette = LocalEditorPalette.current
    val normalizedSettings = settings.normalized()
    var value by remember(documentKey) {
        mutableStateOf(
            TextFieldValue(
                content,
                selection = editingState?.clampedSelection(content.length) ?: TextRange(0)
            )
        )
    }
    val lineCount = value.text.count { it == '\n' } + 1
    val gutterChars = lineCount.toString().length + GUTTER_SEPARATOR.length
    val syntaxTransformation = remember(palette) { CodeSyntaxTransformation(palette) }
    val fallbackVerticalScroll = rememberScrollState()
    val fallbackHorizontalScroll = rememberScrollState()
    val verticalScrollState = editingState?.verticalScroll ?: fallbackVerticalScroll
    val horizontalScrollState = editingState?.horizontalScroll ?: fallbackHorizontalScroll
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val longestLineChars = remember(value.text) {
        value.text.split('\n').maxOfOrNull { it.length } ?: 0
    }
    val charWidthPx = remember(normalizedSettings.fontSizeSp, textMeasurer) {
        textMeasurer.measure(
            text = "M".repeat(10),
            style = TextStyle(fontSize = normalizedSettings.fontSizeSp.sp, fontFamily = FontFamily.Monospace)
        ).size.width / 10f
    }
    val noWrapWidth = with(density) {
        ((longestLineChars + gutterChars) * charWidthPx).toDp() + 20.dp
    }

    var findVisible by remember(documentKey) { mutableStateOf(false) }
    var query by remember(documentKey) { mutableStateOf("") }
    var replacement by remember(documentKey) { mutableStateOf("") }
    var matchCase by remember(documentKey) { mutableStateOf(false) }
    var showGoToLine by remember(documentKey) { mutableStateOf(false) }
    var scrollFollowRequest by remember(documentKey) { mutableIntStateOf(0) }

    fun requestScrollFollow() {
        scrollFollowRequest++
    }

    val editorFocus = remember { FocusRequester() }
    val findFocus = remember { FocusRequester() }

    LaunchedEffect(value.selection, documentKey, editingState) {
        editingState?.selection = value.selection
    }

    LaunchedEffect(content, documentKey) {
        if (content != value.text) {
            value = TextFieldValue(
                text = content,
                selection = TextRange(
                    value.selection.start.coerceIn(0, content.length),
                    value.selection.end.coerceIn(0, content.length)
                )
            )
        }
    }
    LaunchedEffect(documentKey, editingState) {
        val state = editingState ?: return@LaunchedEffect
        val clamped = state.clampedSelection(value.text.length)
        if (value.selection != clamped) {
            value = value.copy(selection = clamped)
        }
    }

    val matches = remember(value.text, query, matchCase) {
        findMatches(value.text, query, matchCase)
    }
    val currentMatchIndex = matches.indexOfFirst {
        it.first == value.selection.min && it.last + 1 == value.selection.max
    }

    fun currentMatches(): List<IntRange> = findMatches(value.text, query, matchCase)

    fun applyEdit(edit: TextEdit) {
        if (edit.text != value.text) onContentChange(edit.text)
        value = TextFieldValue(edit.text, edit.selection)
        editingState?.selection = edit.selection
        requestScrollFollow()
        runCatching { editorFocus.requestFocus() }
    }

    fun selectMatch(match: IntRange) {
        val selection = TextRange(match.first, match.last + 1)
        value = value.copy(selection = selection)
        editingState?.selection = selection
        requestScrollFollow()
        runCatching { editorFocus.requestFocus() }
    }

    fun findNext() {
        val available = currentMatches()
        if (available.isEmpty()) return
        val from = value.selection.end
        val index = available.indexOfFirst { it.first >= from }.takeIf { it >= 0 } ?: 0
        selectMatch(available[index])
    }

    fun findPrevious() {
        val available = currentMatches()
        if (available.isEmpty()) return
        val before = value.selection.start
        val index = available.indexOfLast { it.last < before }.takeIf { it >= 0 } ?: available.lastIndex
        selectMatch(available[index])
    }

    fun replaceCurrent() {
        val available = currentMatches()
        if (available.isEmpty()) return
        val start = value.selection.min
        val end = value.selection.max
        val target = available.firstOrNull { it.first == start && it.last + 1 == end }
        if (target == null) {
            findNext()
            return
        }
        val newText = value.text.replaceRange(target.first, target.last + 1, replacement)
        val caret = target.first + replacement.length
        val next = findMatches(newText, query, matchCase)
            .firstOrNull { it.first >= caret }
            ?: findMatches(newText, query, matchCase).firstOrNull()
        val selection = next?.let { TextRange(it.first, it.last + 1) }
            ?: TextRange(caret.coerceIn(0, newText.length))
        applyEdit(TextEdit(newText, selection))
    }

    fun replaceAll() {
        val available = currentMatches()
        if (available.isEmpty()) return
        val text = value.text
        val builder = StringBuilder(text.length)
        var copied = 0
        for (match in available) {
            builder.append(text, copied, match.first)
            builder.append(replacement)
            copied = match.last + 1
        }
        builder.append(text, copied, text.length)
        val newText = builder.toString()
        applyEdit(TextEdit(newText, TextRange(newText.length)))
    }

    LaunchedEffect(findVisible) {
        if (findVisible) runCatching { findFocus.requestFocus() }
    }

    BackHandler(enabled = findVisible) {
        findVisible = false
        runCatching { editorFocus.requestFocus() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        EditorActionBar(
            palette = palette,
            findActive = findVisible,
            onIndent = {
                applyEdit(indentSelection(value.text, value.selection, normalizedSettings.indentUnit))
            },
            onOutdent = {
                applyEdit(outdentSelection(value.text, value.selection, normalizedSettings.indentWidth))
            },
            onMoveLeft = { applyEdit(moveCursorHorizontally(value.text, value.selection, -1)) },
            onMoveUp = { applyEdit(moveCursorVertically(value.text, value.selection, -1)) },
            onMoveDown = { applyEdit(moveCursorVertically(value.text, value.selection, 1)) },
            onMoveRight = { applyEdit(moveCursorHorizontally(value.text, value.selection, 1)) },
            onLineStart = { applyEdit(moveCursorToLineBoundary(value.text, value.selection, toEnd = false)) },
            onLineEnd = { applyEdit(moveCursorToLineBoundary(value.text, value.selection, toEnd = true)) },
            onFind = { findVisible = !findVisible },
            onGoToLine = { showGoToLine = true }
        )

        if (findVisible) {
            FindReplaceBar(
                palette = palette,
                query = query,
                onQueryChange = { query = it },
                replacement = replacement,
                onReplacementChange = { replacement = it },
                matchCase = matchCase,
                onToggleMatchCase = { matchCase = !matchCase },
                matchLabel = when {
                    query.isEmpty() -> ""
                    matches.isEmpty() -> "No results"
                    currentMatchIndex >= 0 -> "${currentMatchIndex + 1} of ${matches.size}"
                    matches.size == 1 -> "1 match"
                    else -> "${matches.size} matches"
                },
                canReplace = currentMatchIndex >= 0,
                canReplaceAll = matches.isNotEmpty(),
                findFocus = findFocus,
                onNext = { findNext() },
                onPrevious = { findPrevious() },
                onReplace = { replaceCurrent() },
                onReplaceAll = { replaceAll() },
                onClose = {
                    findVisible = false
                    runCatching { editorFocus.requestFocus() }
                }
            )
        }

        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            val viewportWidth = (maxWidth - 1.dp).coerceAtLeast(0.dp)
            val verticalPadding = 12.dp
            val handleSpace = 28.dp
            var focused by remember { mutableStateOf(false) }
            var textLayout by remember(value.text) { mutableStateOf<TextLayoutResult?>(null) }
            var lastHandledFollow by remember(documentKey) { mutableIntStateOf(0) }
            var lastViewportHeight by remember(documentKey) { mutableIntStateOf(-1) }

            // The layout includes a gutter per source line and may wrap onto multiple visual rows.
            val end = value.selection.end
            val layout = textLayout
            val caret = remember(layout, end) {
                layout?.getCursorRect(end + lineNumberAt(value.text, end) * gutterChars)
            }
            val viewportHeight = constraints.maxHeight
            val expectedTransformedLength = value.text.length + lineCount * gutterChars
            LaunchedEffect(scrollFollowRequest, layout, caret, viewportHeight, focused, findVisible) {
                val heightChanged = lastViewportHeight >= 0 && viewportHeight != lastViewportHeight
                val shrank = heightChanged && viewportHeight < lastViewportHeight
                lastViewportHeight = viewportHeight
                if (layout == null || caret == null) return@LaunchedEffect
                val requested = scrollFollowRequest != lastHandledFollow
                // A follow request raised while typing must wait for the layout of the new text.
                if (requested && layout.layoutInput.text.length != expectedTransformedLength) {
                    return@LaunchedEffect
                }
                // Only follow explicit cursor/edit actions, or keep the cursor visible when the
                // keyboard shrinks the viewport. Layout changes from settings or manual scrolling
                // must not pull the viewport back to the cursor.
                if (!requested && !(shrank && focused && !findVisible)) return@LaunchedEffect
                val geometry = CursorScrollGeometry(
                    viewportHeight = viewportHeight.toFloat(),
                    contentHeight = layout.size.height.toFloat(),
                    paddingTop = with(density) { verticalPadding.toPx() },
                    paddingBottom = with(density) { handleSpace.toPx() },
                    cursorTop = caret.top,
                    cursorBottom = caret.bottom,
                    lineHeight = layout.getLineBottom(0) - layout.getLineTop(0)
                )
                val target = CursorAutoScroll.targetScroll(
                    geometry,
                    verticalScrollState.value.toFloat()
                )
                if (target != null) {
                    verticalScrollState.scrollTo(target)
                }
                lastHandledFollow = scrollFollowRequest
            }

            Row(modifier = Modifier.fillMaxSize()) {
                // Divider
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(1.dp)
                        .background(palette.selection)
                )

                // Render numbers in the same text layout so they stay aligned with source lines.
                BasicTextField(
                    value = value,
                    onValueChange = { changed ->
                        val textChanged = changed.text != value.text
                        val selectionChanged = changed.selection != value.selection
                        value = changed
                        editingState?.selection = changed.selection
                        if (textChanged) onContentChange(changed.text)
                        if (textChanged || selectionChanged) requestScrollFollow()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .then(
                            if (normalizedSettings.softWrap) {
                                Modifier
                            } else {
                                Modifier.horizontalScroll(horizontalScrollState)
                            }
                        )
                        .then(
                            if (normalizedSettings.softWrap) {
                                Modifier.fillMaxWidth()
                            } else {
                                Modifier.width(maxOf(noWrapWidth, viewportWidth))
                            }
                        )
                        .testTag(EditorTextFieldTag)
                        .focusRequester(editorFocus)
                        .verticalScroll(verticalScrollState)
                        .padding(start = 8.dp, top = verticalPadding, end = 12.dp, bottom = handleSpace)
                        .onFocusChanged { focused = it.isFocused },
                    onTextLayout = { textLayout = it },
                    textStyle = TextStyle(
                        color = palette.text,
                        fontSize = normalizedSettings.fontSizeSp.sp,
                        fontFamily = FontFamily.Monospace,
                        lineHeight = normalizedSettings.lineHeightSp.sp,
                        textIndent = TextIndent(
                            restLine = (gutterChars * MONO_CHAR_ADVANCE_EM).em
                        )
                    ),
                    cursorBrush = SolidColor(palette.cursor),
                    visualTransformation = syntaxTransformation
                )
            }
        }
    }

    if (showGoToLine) {
        GoToLineDialog(
            lineCount = lineCount,
            onDismiss = { showGoToLine = false },
            onGo = { line ->
                showGoToLine = false
                val offset = lineStartOfLine(value.text, line)
                applyEdit(TextEdit(value.text, TextRange(offset)))
            }
        )
    }
}

@Composable
private fun EditorActionBar(
    palette: EditorPalette,
    findActive: Boolean,
    onIndent: () -> Unit,
    onOutdent: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onMoveRight: () -> Unit,
    onLineStart: () -> Unit,
    onLineEnd: () -> Unit,
    onFind: () -> Unit,
    onGoToLine: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(palette.surface)
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ToolbarIcon(
            contentDescription = "Indent Selection",
            onClick = onIndent,
            tint = palette.text
        ) {
            Icon(Icons.Default.FormatIndentIncrease, contentDescription = null)
        }
        ToolbarIcon(
            contentDescription = "Outdent Selection",
            onClick = onOutdent,
            tint = palette.text
        ) {
            Icon(Icons.Default.FormatIndentDecrease, contentDescription = null)
        }
        ToolbarDivider(palette)
        ToolbarIcon(
            contentDescription = "Move Cursor Left",
            onClick = onMoveLeft,
            tint = palette.text
        ) {
            Icon(Icons.Default.KeyboardArrowLeft, contentDescription = null)
        }
        ToolbarIcon(
            contentDescription = "Move Cursor Up",
            onClick = onMoveUp,
            tint = palette.text
        ) {
            Icon(Icons.Default.KeyboardArrowUp, contentDescription = null)
        }
        ToolbarIcon(
            contentDescription = "Move Cursor Down",
            onClick = onMoveDown,
            tint = palette.text
        ) {
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null)
        }
        ToolbarIcon(
            contentDescription = "Move Cursor Right",
            onClick = onMoveRight,
            tint = palette.text
        ) {
            Icon(Icons.Default.KeyboardArrowRight, contentDescription = null)
        }
        ToolbarDivider(palette)
        ToolbarIcon(
            contentDescription = "Go to Line Start",
            onClick = onLineStart,
            tint = palette.text
        ) {
            Icon(Icons.Default.Home, contentDescription = null)
        }
        ToolbarIcon(
            contentDescription = "Go to Line End",
            onClick = onLineEnd,
            tint = palette.text
        ) {
            Icon(Icons.Default.LastPage, contentDescription = null)
        }
        ToolbarDivider(palette)
        ToolbarIcon(
            contentDescription = "Find and Replace",
            onClick = onFind,
            tint = if (findActive) MaterialTheme.colorScheme.primary else palette.text
        ) {
            Icon(Icons.Default.Search, contentDescription = null)
        }
        ToolbarIcon(
            contentDescription = "Go to Line",
            onClick = onGoToLine,
            tint = palette.text
        ) {
            Text(
                text = "#",
                fontSize = 18.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
private fun ToolbarIcon(
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color,
    icon: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides tint
        ) {
            icon()
        }
    }
}

@Composable
private fun ToolbarDivider(palette: EditorPalette) {
    Box(
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .width(1.dp)
            .height(24.dp)
            .background(palette.selection)
    )
}

@Composable
private fun FindReplaceBar(
    palette: EditorPalette,
    query: String,
    onQueryChange: (String) -> Unit,
    replacement: String,
    onReplacementChange: (String) -> Unit,
    matchCase: Boolean,
    onToggleMatchCase: () -> Unit,
    matchLabel: String,
    canReplace: Boolean,
    canReplaceAll: Boolean,
    findFocus: FocusRequester,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onReplace: () -> Unit,
    onReplaceAll: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = palette.muted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            CompactEditorField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = "Find",
                palette = palette,
                focusRequester = findFocus,
                modifier = Modifier.weight(1f),
                testTag = FindQueryTag,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onNext() })
            )
            if (matchLabel.isNotEmpty()) {
                Text(
                    text = matchLabel,
                    color = palette.muted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
            PanelIcon(
                contentDescription = "Previous Match",
                icon = { Icon(Icons.Default.KeyboardArrowUp, contentDescription = null) },
                onClick = onPrevious,
                tint = palette.text
            )
            PanelIcon(
                contentDescription = "Next Match",
                icon = { Icon(Icons.Default.KeyboardArrowDown, contentDescription = null) },
                onClick = onNext,
                tint = palette.text
            )
            PanelToggle(
                label = "Aa",
                active = matchCase,
                contentDescription = "Match Case",
                palette = palette,
                onClick = onToggleMatchCase
            )
            PanelIcon(
                contentDescription = "Close Find",
                icon = { Icon(Icons.Default.Close, contentDescription = null) },
                onClick = onClose,
                tint = palette.text
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.FindReplace,
                contentDescription = null,
                tint = palette.muted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            CompactEditorField(
                value = replacement,
                onValueChange = onReplacementChange,
                placeholder = "Replace with",
                palette = palette,
                modifier = Modifier.weight(1f),
                testTag = ReplaceQueryTag
            )
            TextButton(onClick = onReplace, enabled = canReplace) {
                Text("Replace", fontSize = 13.sp)
            }
            TextButton(onClick = onReplaceAll, enabled = canReplaceAll) {
                Text("All", fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun CompactEditorField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    palette: EditorPalette,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    testTag: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val focusModifier = if (focusRequester != null) {
        Modifier.focusRequester(focusRequester)
    } else {
        Modifier
    }
    val tagModifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .height(34.dp)
            .then(tagModifier)
            .then(focusModifier),
        textStyle = TextStyle(color = palette.text, fontSize = 13.sp),
        cursorBrush = SolidColor(palette.cursor),
        singleLine = true,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.background)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(placeholder, color = palette.muted, fontSize = 13.sp)
                }
                innerTextField()
            }
        }
    )
}

@Composable
private fun PanelIcon(
    contentDescription: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    tint: Color
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides tint
        ) {
            icon()
        }
    }
}

@Composable
private fun PanelToggle(
    label: String,
    active: Boolean,
    contentDescription: String,
    palette: EditorPalette,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) MaterialTheme.colorScheme.primary else palette.muted,
            fontSize = 13.sp,
            fontWeight = if (active) androidx.compose.ui.text.font.FontWeight.Bold else null,
            modifier = Modifier.semantics { this.contentDescription = contentDescription }
        )
    }
}

@Composable
private fun GoToLineDialog(
    lineCount: Int,
    onDismiss: () -> Unit,
    onGo: (Int) -> Unit
) {
    var input by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val line = input.trim().toIntOrNull()
    val valid = line != null && line in 1..lineCount

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Go to Line") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.filter(Char::isDigit) },
                    label = { Text("Line Number") },
                    supportingText = { Text("Enter a line between 1 and $lineCount") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    keyboardActions = KeyboardActions(onGo = { if (valid) onGo(line!!) }),
                    modifier = Modifier
                        .testTag(GoToLineFieldTag)
                        .focusRequester(focusRequester)
                )
            }
        },
        confirmButton = {
            Button(onClick = { if (valid) onGo(line!!) }, enabled = valid) {
                Text("Go")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

internal const val EditorTextFieldTag = "EditorTextField"
internal const val FindQueryTag = "FindQuery"
internal const val ReplaceQueryTag = "ReplaceQuery"
internal const val GoToLineFieldTag = "GoToLineField"

private const val GUTTER_SEPARATOR = "    "

// Approximate monospace advance for wrapped-line indentation.
private const val MONO_CHAR_ADVANCE_EM = 0.6f

class CodeSyntaxTransformation(
    private val palette: EditorPalette
) : VisualTransformation {
    private val KEYWORDS = Pattern.compile(
        "\\b(package|import|class|interface|object|fun|val|var|return|if|else|for|while|when|is|as|in|try|catch|throw|this|super|null|true|false|void|public|private|protected|static|final|new|const|default|switch|case|break|continue)\\b"
    )
    private val NUMBERS = Pattern.compile("\\b(\\d+)\\b")
    private val STRINGS = Pattern.compile("\"[^\"]*\"|'[^']*'")
    private val COMMENTS = Pattern.compile("//.*|/\\*(?s:.*?)\\*/")

    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val lines = raw.split('\n')
        val maxDigits = lines.size.toString().length
        val gutterWidth = maxDigits + GUTTER_SEPARATOR.length

        val lineStarts = IntArray(lines.size)
        for (i in 1 until lines.size) {
            lineStarts[i] = lineStarts[i - 1] + lines[i - 1].length + 1
        }
        val offsets = LineNumberOffsetMapping(lineStarts, gutterWidth, raw.length)
        val gutterStyle = SpanStyle(color = palette.gutterNumbers, background = palette.surface)

        val annotated = buildAnnotatedString {
            lines.forEachIndexed { index, line ->
                if (index > 0) append('\n')

                val gutterStart = length
                append((index + 1).toString().padStart(maxDigits))
                append(GUTTER_SEPARATOR)
                addStyle(gutterStyle, gutterStart, length)
                append(line)
            }

            highlight(raw, offsets)
        }

        return TransformedText(annotated, offsets)
    }

    private fun AnnotatedString.Builder.highlight(raw: String, offsets: OffsetMapping) {
        fun highlightMatches(pattern: Pattern, color: Color) {
            val style = SpanStyle(color = color)
            val matcher = pattern.matcher(raw)
            while (matcher.find()) {
                var start = matcher.start()
                val end = matcher.end()
                // Split multiline matches so syntax styles never span a gutter.
                for (offset in start..end) {
                    if (offset < end && raw[offset] != '\n') continue
                    if (start < offset) {
                        val transformedStart = offsets.originalToTransformed(start)
                        addStyle(style, transformedStart, transformedStart + (offset - start))
                    }
                    start = offset + 1
                }
            }
        }

        highlightMatches(NUMBERS, palette.number)
        highlightMatches(KEYWORDS, palette.keyword)
        highlightMatches(STRINGS, palette.string)
        highlightMatches(COMMENTS, palette.comment)
    }
}

private class LineNumberOffsetMapping(
    private val lineStarts: IntArray,
    private val gutterWidth: Int,
    private val rawLength: Int
) : OffsetMapping {

    // Transformed line starts include all preceding gutters; source line starts do not.
    private fun lineIndex(offset: Int, gutterChars: Int): Int {
        var lo = 1
        var hi = lineStarts.lastIndex
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (lineStarts[mid] + mid * gutterChars <= offset) {
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        return hi
    }

    override fun originalToTransformed(offset: Int): Int {
        val original = offset.coerceIn(0, rawLength)
        val line = lineIndex(original, gutterChars = 0)
        return original + (line + 1) * gutterWidth
    }

    override fun transformedToOriginal(offset: Int): Int {
        val line = lineIndex(offset, gutterChars = gutterWidth)
        return (offset - (line + 1) * gutterWidth).coerceIn(lineStarts[line], rawLength)
    }
}
