package me.weishu.kernelsu.ui.screen.filebox

import android.os.SystemClock
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.weishu.kernelsu.ui.component.miuix.GlassMenuButton
import me.weishu.kernelsu.ui.navigation3.LocalNavigator
import me.weishu.kernelsu.ui.theme.LocalBackgroundImagePath
import me.weishu.kernelsu.ui.theme.LocalEnableBlur
import me.weishu.kernelsu.ui.theme.LocalKacUiSkin
import me.weishu.kernelsu.ui.theme.kacSkinCard
import me.weishu.kernelsu.ui.theme.kacSkinCornerRadius
import me.weishu.kernelsu.ui.util.KacRootFileEngine
import me.weishu.kernelsu.ui.util.LocalPageBackdrop
import me.weishu.kernelsu.ui.util.rememberBlurBackdrop
import me.weishu.kernelsu.ui.util.rememberEffectiveBackdrop
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private const val MAX_LINES_PER_CHUNK = 12
private const val MAX_CHARS_PER_CHUNK = 640
private const val PAGE_READ_BYTES = 128 * 1024

private data class EditorChunk(
    val text: String,
    val startLine: Int,
    val lineCount: Int,
)

/**
 * Splits arbitrarily large text into compact ~12-line / ~640-char chunks off the UI thread.
 * Non-active chunks render as zero-overhead Text (120fps!), and tapping any chunk seamlessly
 * promotes THAT single chunk into a focused inline BasicTextField — zero mid-transition freeze!
 */
private fun splitIntoEditorChunks(raw: String, firstLineNumber: Int = 1): List<EditorChunk> {
    if (raw.isEmpty()) return listOf(EditorChunk("", firstLineNumber, 1))
    val out = ArrayList<EditorChunk>()
    val sb = StringBuilder()
    var chunkLineCount = 0
    var curStartLine = firstLineNumber
    var pos = 0
    val len = raw.length
    while (pos < len) {
        val nl = raw.indexOf('\n', pos)
        val lineEnd = if (nl >= 0) nl else len
        val lineLen = lineEnd - pos
        if (lineLen > MAX_CHARS_PER_CHUNK) {
            if (sb.isNotEmpty()) {
                out.add(EditorChunk(sb.toString(), curStartLine, chunkLineCount))
                curStartLine += chunkLineCount
                sb.setLength(0)
                chunkLineCount = 0
            }
            var sub = pos
            var firstSeg = true
            while (sub < lineEnd) {
                val nextSub = (sub + MAX_CHARS_PER_CHUNK).coerceAtMost(lineEnd)
                out.add(EditorChunk(raw.substring(sub, nextSub), curStartLine, if (firstSeg) 1 else 0))
                if (firstSeg) {
                    curStartLine += 1
                    firstSeg = false
                }
                sub = nextSub
            }
        } else {
            if (sb.isNotEmpty() && (chunkLineCount >= MAX_LINES_PER_CHUNK || sb.length + lineLen + 1 > MAX_CHARS_PER_CHUNK)) {
                out.add(EditorChunk(sb.toString(), curStartLine, chunkLineCount))
                curStartLine += chunkLineCount
                sb.setLength(0)
                chunkLineCount = 0
            }
            if (sb.isNotEmpty()) sb.append('\n')
            sb.append(raw, pos, lineEnd)
            chunkLineCount++
        }
        pos = if (nl >= 0) nl + 1 else len
    }
    if (sb.isNotEmpty() || out.isEmpty()) {
        out.add(EditorChunk(sb.toString(), curStartLine, chunkLineCount.coerceAtLeast(1)))
    }
    return out
}

@Composable
fun FileEditorScreen(path: String) {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hasCustomBg = LocalBackgroundImagePath.current.isNotEmpty() || LocalKacUiSkin.current.isAcg
    val pageBackdrop = LocalPageBackdrop.current
    val topBackdrop = rememberBlurBackdrop(LocalEnableBlur.current)
    val effectiveTopBackdrop = rememberEffectiveBackdrop(topBackdrop)
    val layoutDirection = LocalLayoutDirection.current
    val fileName = remember(path) { path.substringAfterLast('/') }

    val chunks = remember { mutableStateListOf<EditorChunk>() }
    var editingChunkIdx by remember { mutableIntStateOf(-1) }
    var isDirty by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var hasMoreBytes by remember { mutableStateOf(false) }
    var nextOffsetBytes by remember { mutableLongStateOf(0L) }
    var totalFileBytes by remember { mutableLongStateOf(0L) }
    var isSaving by remember { mutableStateOf(false) }
    var showFindDialog by remember { mutableStateOf(false) }
    var showUnsavedExitDialog by remember { mutableStateOf(false) }
    var highlightQuery by remember { mutableStateOf("") }

    LaunchedEffect(path) {
        isLoading = true
        editingChunkIdx = -1
        val enteredAt = SystemClock.uptimeMillis()
        val res = withContext(Dispatchers.IO) {
            KacRootFileEngine.readTextPageFast(context, path, offsetBytes = 0L, maxBytes = PAGE_READ_BYTES)
                .map { page -> page to splitIntoEditorChunks(page.text, firstLineNumber = 1) }
        }
        // Let the route slide-in transition finish cleanly before mounting text rows -> ZERO mid-transition freeze!
        val elapsed = SystemClock.uptimeMillis() - enteredAt
        if (elapsed < 260L) delay(260L - elapsed)

        res.fold(
            onSuccess = { (page, list) ->
                chunks.clear()
                chunks.addAll(list)
                nextOffsetBytes = page.nextOffset
                totalFileBytes = page.totalBytes
                hasMoreBytes = page.hasMore
                isDirty = false
            },
            onFailure = {
                Toast.makeText(context, it.message ?: "读取失败", Toast.LENGTH_SHORT).show()
            }
        )
        isLoading = false
    }

    fun loadMorePage() {
        if (isLoadingMore || !hasMoreBytes) return
        isLoadingMore = true
        val startOffset = nextOffsetBytes
        val nextLine = (chunks.lastOrNull()?.let { it.startLine + it.lineCount.coerceAtLeast(1) }) ?: 1
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                KacRootFileEngine.readTextPageFast(context, path, offsetBytes = startOffset, maxBytes = PAGE_READ_BYTES)
                    .map { page -> page to splitIntoEditorChunks(page.text, firstLineNumber = nextLine) }
            }
            res.fold(
                onSuccess = { (page, moreChunks) ->
                    chunks.addAll(moreChunks)
                    nextOffsetBytes = page.nextOffset
                    totalFileBytes = page.totalBytes
                    hasMoreBytes = page.hasMore
                },
                onFailure = {
                    Toast.makeText(context, it.message ?: "继续加载失败", Toast.LENGTH_SHORT).show()
                }
            )
            isLoadingMore = false
        }
    }

    fun save(exitAfterSave: Boolean = false) {
        if (isSaving) return
        isSaving = true
        val fullText = chunks.joinToString("\n") { it.text }
        val keepTailOffset = if (hasMoreBytes) nextOffsetBytes else null
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                KacRootFileEngine.writeTextFilePreservePerms(
                    context = context,
                    path = path,
                    content = fullText,
                    keepTailFromOffset = keepTailOffset,
                )
            }
            isSaving = false
            res.fold(
                onSuccess = {
                    isDirty = false
                    Toast.makeText(context, "已保存", Toast.LENGTH_SHORT).show()
                    if (exitAfterSave) navigator.pop()
                },
                onFailure = {
                    Toast.makeText(context, it.message ?: "保存失败", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = isDirty && !showUnsavedExitDialog,
        onBackCompleted = { showUnsavedExitDialog = true },
    )

    Scaffold(
        containerColor = if (hasCustomBg) Color.Transparent else colorScheme.surface,
        topBar = {
            GlassTopAppBar(
                backdrop = effectiveTopBackdrop,
                progressiveBlur = true,
                expandable = false,
                title = if (isDirty) "$fileName *" else fileName,
                navigationIcon = {
                    GlassIconButton(onClick = {
                        if (isDirty) showUnsavedExitDialog = true else navigator.pop()
                    }) {
                        Icon(
                            modifier = Modifier.size(28.dp).graphicsLayer {
                                if (layoutDirection == LayoutDirection.Rtl) scaleX = -1f
                            },
                            imageVector = MiuixIcons.Symbol.ChevronBackward.toImageVector(),
                            contentDescription = null,
                            tint = colorScheme.onSurface,
                        )
                    }
                },
                actions = {
                    if (isDirty) {
                        Box(
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(colorScheme.primary)
                                .clickable(enabled = !isSaving) { save() }
                                .padding(horizontal = 13.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(size = 14.dp)
                            } else {
                                Text(
                                    text = "保存",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    GlassMenuButton(
                        icon = MiuixIcons.Symbol.More.toImageVector(),
                        contentDescription = "更多",
                    ) { dismiss ->
                        GlassPopupItem(
                            text = "保存",
                            onClick = {
                                dismiss()
                                save()
                            },
                        )
                        GlassPopupItem(
                            text = "查找与替换",
                            onClick = {
                                dismiss()
                                showFindDialog = true
                            },
                        )
                    }
                },
            )
        },
        popupHost = {},
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal),
    ) { innerPadding ->
        Box(
            modifier = (if (topBackdrop != null) Modifier.layerBackdrop(topBackdrop) else Modifier)
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), size = 28.dp)
            } else {
                val primary = colorScheme.primary
                val sub = colorScheme.onSurfaceVariantSummary
                val useSyntax = chunks.size <= 60
                val syntax = remember(primary, sub, highlightQuery, useSyntax) {
                    if (useSyntax || highlightQuery.isNotEmpty()) {
                        CodeSyntaxTransformation(
                            commentColor = sub.copy(alpha = 0.7f),
                            keyColor = primary,
                            highlightQuery = highlightQuery,
                        )
                    } else {
                        VisualTransformation.None
                    }
                }

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .kacSkinCard(20.dp),
                        cornerRadius = kacSkinCornerRadius(20.dp),
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .scrollEndHaptic()
                                .overScrollVertical()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            overscrollEffect = null,
                        ) {
                            itemsIndexed(chunks) { idx, chunk ->
                                val gutter = remember(chunk.startLine, chunk.lineCount) {
                                    if (chunk.lineCount <= 0) "·"
                                    else (chunk.startLine until chunk.startLine + chunk.lineCount).joinToString("\n")
                                }
                                val isEditingThis = editingChunkIdx == idx
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (isEditingThis) {
                                                Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(primary.copy(alpha = 0.08f))
                                            } else {
                                                Modifier.clickable { editingChunkIdx = idx }
                                            }
                                        )
                                        .padding(vertical = 1.dp),
                                ) {
                                    Text(
                                        text = gutter,
                                        color = sub.copy(alpha = 0.48f),
                                        fontSize = 11.5.sp,
                                        lineHeight = 19.sp,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.padding(end = 10.dp),
                                    )
                                    if (isEditingThis) {
                                        val focusRequester = remember { FocusRequester() }
                                        LaunchedEffect(idx) {
                                            runCatching { focusRequester.requestFocus() }
                                        }
                                        BasicTextField(
                                            value = chunk.text,
                                            onValueChange = { updated ->
                                                if (idx < chunks.size) {
                                                    val newLines = updated.count { it == '\n' } + 1
                                                    chunks[idx] = chunk.copy(text = updated, lineCount = newLines)
                                                    isDirty = true
                                                }
                                            },
                                            textStyle = TextStyle(
                                                color = colorScheme.onSurface,
                                                fontSize = 12.5.sp,
                                                lineHeight = 19.sp,
                                                fontFamily = FontFamily.Monospace,
                                            ),
                                            cursorBrush = SolidColor(primary),
                                            visualTransformation = syntax,
                                            modifier = Modifier
                                                .weight(1f)
                                                .focusRequester(focusRequester),
                                        )
                                    } else {
                                        // Ultra-fast lightweight Text rendering (120fps, zero IME overhead)
                                        val displayText = remember(chunk.text, primary, sub, highlightQuery, useSyntax) {
                                            if (useSyntax || highlightQuery.isNotEmpty()) {
                                                buildHighlightedText(chunk.text, sub.copy(alpha = 0.7f), primary, highlightQuery)
                                            } else null
                                        }
                                        if (displayText != null) {
                                            Text(
                                                text = displayText,
                                                color = colorScheme.onSurface,
                                                fontSize = 12.5.sp,
                                                lineHeight = 19.sp,
                                                fontFamily = FontFamily.Monospace,
                                                modifier = Modifier.weight(1f),
                                            )
                                        } else {
                                            Text(
                                                text = chunk.text,
                                                color = colorScheme.onSurface,
                                                fontSize = 12.5.sp,
                                                lineHeight = 19.sp,
                                                fontFamily = FontFamily.Monospace,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                }
                            }

                            if (hasMoreBytes) {
                                item(key = "__load_more") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp)
                                            .clip(RoundedCornerShape(kacSkinCornerRadius(12.dp)))
                                            .background(colorScheme.secondaryContainer.copy(alpha = 0.8f))
                                            .clickable(enabled = !isLoadingMore) { loadMorePage() }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (isLoadingMore) {
                                            CircularProgressIndicator(size = 18.dp)
                                        } else {
                                            Text(
                                                text = "已加载 ${KacRootFileEngine.formatSize(nextOffsetBytes)} / ${KacRootFileEngine.formatSize(totalFileBytes)} · 点击继续加载",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = primary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // MT-style quick symbol bar above keyboard
                    Card(
                        modifier = Modifier.fillMaxWidth().kacSkinCard(16.dp),
                        cornerRadius = kacSkinCornerRadius(16.dp),
                    ) {
                        val symbols = remember {
                            listOf("→" to "    ", "/" to "/", "-" to "-", "_" to "_", "=" to "=", "\"" to "\"", "'" to "'", ":" to ":", ";" to ";", "\\" to "\\", "(" to "()", "[" to "[]", "{" to "{}")
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            symbols.forEach { (label, insert) ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            val target = (if (editingChunkIdx >= 0) editingChunkIdx else 0)
                                                .coerceIn(0, (chunks.size - 1).coerceAtLeast(0))
                                            if (target < chunks.size) {
                                                editingChunkIdx = target
                                                val c = chunks[target]
                                                chunks[target] = c.copy(text = c.text + insert)
                                                isDirty = true
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 13.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val findField = rememberTextFieldState(initialText = highlightQuery)
    val replaceField = rememberTextFieldState()
    GlassDialog(
        backdrop = pageBackdrop,
        show = showFindDialog,
        title = "查找与替换",
        onDismissRequest = { showFindDialog = false },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassTextField(state = findField, label = "查找")
                GlassTextField(state = replaceField, label = "替换为")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GlassDialogButton(
                        onClick = {
                            highlightQuery = findField.text.toString()
                            showFindDialog = false
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("定位", style = MiuixTheme.textStyles.button) }
                    GlassDialogButton(
                        onClick = {
                            val f = findField.text.toString()
                            if (f.isNotEmpty()) {
                                val rep = replaceField.text.toString()
                                highlightQuery = f
                                for (i in chunks.indices) {
                                    if (chunks[i].text.contains(f)) {
                                        val updated = chunks[i].text.replace(f, rep)
                                        chunks[i] = chunks[i].copy(text = updated, lineCount = updated.count { it == '\n' } + 1)
                                        isDirty = true
                                    }
                                }
                                Toast.makeText(context, "已替换", Toast.LENGTH_SHORT).show()
                            }
                            showFindDialog = false
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("全部替换", style = MiuixTheme.textStyles.button, color = colorScheme.primary) }
                }
            }
        },
    )

    GlassDialog(
        backdrop = pageBackdrop,
        show = showUnsavedExitDialog,
        title = "未保存更改",
        onDismissRequest = { showUnsavedExitDialog = false },
        content = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GlassDialogButton(
                    onClick = {
                        showUnsavedExitDialog = false
                        isDirty = false
                        navigator.pop()
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("放弃", style = MiuixTheme.textStyles.button, color = Color(0xFFE5484D)) }
                GlassDialogButton(
                    onClick = { showUnsavedExitDialog = false },
                    modifier = Modifier.weight(1f),
                ) { Text("取消", style = MiuixTheme.textStyles.button) }
                GlassDialogButton(
                    onClick = {
                        showUnsavedExitDialog = false
                        save(exitAfterSave = true)
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("保存", style = MiuixTheme.textStyles.button, color = colorScheme.primary) }
            }
        },
    )
}

private fun buildHighlightedText(
    raw: String,
    commentColor: Color,
    keyColor: Color,
    highlightQuery: String,
) = buildAnnotatedString {
    append(raw)
    var idx = 0
    raw.split('\n').forEach { line ->
        val trimmed = line.trimStart()
        when {
            trimmed.startsWith("#") || trimmed.startsWith("//") -> {
                addStyle(SpanStyle(color = commentColor), idx, idx + line.length)
            }
            line.contains('=') && !trimmed.startsWith("\"") -> {
                val eq = line.indexOf('=')
                if (eq in 1..48) {
                    addStyle(SpanStyle(color = keyColor, fontWeight = FontWeight.Medium), idx, idx + eq)
                }
            }
            trimmed.startsWith("\"") && line.contains("\":") -> {
                val colon = line.indexOf("\":")
                if (colon > 0) {
                    addStyle(SpanStyle(color = keyColor, fontWeight = FontWeight.Medium), idx, idx + colon + 1)
                }
            }
        }
        idx += line.length + 1
    }
    if (highlightQuery.isNotEmpty()) {
        var pos = raw.indexOf(highlightQuery, ignoreCase = true)
        while (pos >= 0) {
            addStyle(
                SpanStyle(background = keyColor.copy(alpha = 0.25f), fontWeight = FontWeight.Bold),
                pos,
                pos + highlightQuery.length,
            )
            pos = raw.indexOf(highlightQuery, pos + highlightQuery.length, ignoreCase = true)
        }
    }
}

private class CodeSyntaxTransformation(
    private val commentColor: Color,
    private val keyColor: Color,
    private val highlightQuery: String,
) : VisualTransformation {
    override fun filter(text: androidx.compose.ui.text.AnnotatedString): TransformedText {
        return TransformedText(
            buildHighlightedText(text.text, commentColor, keyColor, highlightQuery),
            OffsetMapping.Identity,
        )
    }
}
