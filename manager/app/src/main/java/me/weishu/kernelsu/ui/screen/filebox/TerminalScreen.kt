package me.weishu.kernelsu.ui.screen.filebox

import android.os.ParcelFileDescriptor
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.weishu.kernelsu.Natives
import me.weishu.kernelsu.ui.component.miuix.GlassMenuButton
import me.weishu.kernelsu.ui.navigation3.LocalNavigator
import me.weishu.kernelsu.ui.theme.LocalBackgroundImagePath
import me.weishu.kernelsu.ui.theme.LocalEnableBlur
import me.weishu.kernelsu.ui.theme.LocalKacUiSkin
import me.weishu.kernelsu.ui.theme.kacSkinCard
import me.weishu.kernelsu.ui.theme.kacSkinCornerRadius
import me.weishu.kernelsu.ui.util.KacWatermark
import me.weishu.kernelsu.ui.util.KsuCli
import me.weishu.kernelsu.ui.util.rememberBlurBackdrop
import me.weishu.kernelsu.ui.util.rememberEffectiveBackdrop
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStream

private val ANSI_ESCAPE_REGEX = Regex(
    """\u001B(?:\[[0-9;?]*[ -/]*[@-~]|\][^\u0007\u001B]*(?:\u0007|\u001B\\)|[@-Z\\-_])"""
)

private class TermSession(
    val id: Int,
    initialDir: String,
    initialRootMode: Boolean,
) {
    var cwd by mutableStateOf(initialDir)
    val lines = mutableStateListOf<String>().apply {
        addAll(KacWatermark.terminalHeaderLines(initialRootMode))
    }
    var liveLine by mutableStateOf("")
    val history = mutableStateListOf<String>()
    var historyCursor by mutableIntStateOf(-1)
    var input by mutableStateOf("")
    var running by mutableStateOf(false)
    @Volatile var runningAsRoot: Boolean = initialRootMode

    @Volatile var ptyPfd: ParcelFileDescriptor? = null
    @Volatile var ptyOut: OutputStream? = null
    @Volatile var childPid: Int = -1
    var readerJob: Job? = null

    fun appendChunk(rawText: String) {
        val cleaned = ANSI_ESCAPE_REGEX.replace(rawText, "")
        var cur = liveLine
        var i = 0
        while (i < cleaned.length) {
            val ch = cleaned[i]
            when (ch) {
                '\r' -> {
                    if (i + 1 < cleaned.length && cleaned[i + 1] == '\n') {
                        lines.add(cur)
                        cur = ""
                        i++
                    } else {
                        // Carriage return overwrite (e.g. progress bars)
                        cur = ""
                    }
                }
                '\n' -> {
                    lines.add(cur)
                    cur = ""
                }
                '\b' -> {
                    if (cur.isNotEmpty()) cur = cur.dropLast(1)
                }
                else -> {
                    if (ch.code >= 0x20 || ch == '\t') cur += ch
                }
            }
            i++
        }
        liveLine = cur
        if (lines.size > 800) {
            repeat(lines.size - 800) { lines.removeAt(0) }
        }
    }

    fun flushLiveLine() {
        if (liveLine.isNotEmpty()) {
            lines.add(liveLine)
            liveLine = ""
        }
    }

    fun stopProcess(forceKill: Boolean = true) {
        val pid = childPid
        if (forceKill && pid > 1) {
            runCatching { Natives.killPtyProcess(pid, 9) }
            if (runningAsRoot) {
                runCatching { KsuCli.SHELL.newJob().add("kill -9 -$pid $pid 2>/dev/null || true").submit() }
            }
        }
        runCatching { ptyOut?.close() }
        runCatching { ptyPfd?.close() }
        ptyOut = null
        ptyPfd = null
        childPid = -1
        readerJob?.cancel()
        readerJob = null
        running = false
    }
}

@Composable
fun TerminalScreen(
    initialDir: String = "/sdcard",
    initialCommand: String = "",
    useRoot: Boolean = true,
) {
    val navigator = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val hasCustomBg = LocalBackgroundImagePath.current.isNotEmpty() || LocalKacUiSkin.current.isAcg
    val topBackdrop = rememberBlurBackdrop(LocalEnableBlur.current)
    val effectiveTopBackdrop = rememberEffectiveBackdrop(topBackdrop)
    val layoutDirection = LocalLayoutDirection.current
    var rootMode by remember { mutableStateOf(useRoot) }

    val sessions = remember { mutableStateListOf(TermSession(1, initialDir, useRoot)) }
    var activeIdx by remember { mutableIntStateOf(0) }
    var nextSessionId by remember { mutableIntStateOf(2) }
    val active = sessions.getOrElse(activeIdx) { sessions.first() }
    val scrollState = rememberScrollState()

    DisposableEffect(Unit) {
        onDispose {
            sessions.forEach { it.stopProcess(forceKill = true) }
        }
    }

    fun sendInterrupt(session: TermSession) {
        if (!session.running) return
        scope.launch(Dispatchers.IO) {
            runCatching {
                session.ptyOut?.write(byteArrayOf(3)) // Ctrl+C (ETX)
                session.ptyOut?.flush()
            }
            val pid = session.childPid
            if (pid > 1) {
                runCatching { Natives.killPtyProcess(pid, 2) } // SIGINT
                if (session.runningAsRoot) {
                    runCatching { KsuCli.SHELL.newJob().add("kill -2 -$pid $pid 2>/dev/null || true").submit() }
                }
            }
        }
        session.appendChunk("\n^C\n")
    }

    fun sendStdinToRunning(session: TermSession, rawInput: String) {
        session.input = ""
        scope.launch(Dispatchers.IO) {
            runCatching {
                val out = session.ptyOut ?: return@launch
                out.write((rawInput + "\n").toByteArray(Charsets.UTF_8))
                out.flush()
            }
        }
    }

    /**
     * Spawns a REAL POSIX PTY process (isatty(1)==1) so NDK/ELF binaries flush stdout immediately
     * character-by-character, stream live output in real time, and accept interactive stdin input!
     */
    fun execute(session: TermSession, rawCmd: String) {
        val cmd = rawCmd.trim()
        if (session.running) {
            sendStdinToRunning(session, rawCmd)
            return
        }
        if (cmd.isEmpty()) return
        if (cmd == "clear") {
            session.lines.clear()
            session.liveLine = ""
            session.input = ""
            return
        }
        val promptChar = if (rootMode) "#" else "$"
        session.history.add(cmd)
        session.historyCursor = session.history.size
        session.input = ""
        session.flushLiveLine()
        session.lines.add("${session.cwd} $promptChar $cmd")
        session.running = true
        session.runningAsRoot = rootMode

        val runWithRoot = rootMode
        val quotedCwd = "'" + session.cwd.replace("'", "'\\''") + "'"
        val marker = "__KAC_PWD_MARKER__"
        val wrappedCmd = "cd $quotedCwd 2>/dev/null || cd /; $cmd; __KAC_RC=\$?; printf '\\n%s%s\\n' '$marker' \"\$(pwd)\"; exit \$__KAC_RC"

        session.readerJob = scope.launch {
            val ptyPair = withContext(Dispatchers.IO) {
                runCatching { Natives.createPtyProcess(wrappedCmd, session.cwd, runWithRoot) }.getOrNull()
            }
            if (ptyPair == null || ptyPair.size < 2 || ptyPair[0] < 0) {
                // Fallback to ProcessBuilder if PTY creation fails on an unusual SELinux policy
                withContext(Dispatchers.IO) {
                    try {
                        val pb = if (runWithRoot) {
                            ProcessBuilder("su", "-c", wrappedCmd)
                        } else {
                            ProcessBuilder("/system/bin/sh", "-c", wrappedCmd)
                        }
                        pb.redirectErrorStream(true)
                        val proc = pb.start()
                        session.ptyOut = proc.outputStream
                        val buf = ByteArray(2048)
                        val inp = proc.inputStream
                        while (true) {
                            val n = inp.read(buf)
                            if (n <= 0) break
                            val str = String(buf, 0, n, Charsets.UTF_8)
                            withContext(Dispatchers.Main) {
                                handleMarkerChunk(session, str, marker)
                            }
                        }
                        proc.waitFor()
                    } catch (e: Throwable) {
                        withContext(Dispatchers.Main) {
                            session.lines.add("! ${e.message ?: "执行失败"}")
                        }
                    } finally {
                        session.ptyOut = null
                    }
                }
                session.flushLiveLine()
                session.running = false
                return@launch
            }

            val masterFd = ptyPair[0]
            val pid = ptyPair[1]
            val pfd = ParcelFileDescriptor.adoptFd(masterFd)
            session.ptyPfd = pfd
            session.childPid = pid
            session.ptyOut = FileOutputStream(pfd.fileDescriptor)

            withContext(Dispatchers.IO) {
                try {
                    val inp = FileInputStream(pfd.fileDescriptor)
                    val buf = ByteArray(4096)
                    while (true) {
                        val n = try {
                            inp.read(buf)
                        } catch (_: Throwable) {
                            -1
                        }
                        if (n <= 0) break
                        val str = String(buf, 0, n, Charsets.UTF_8)
                        withContext(Dispatchers.Main) {
                            handleMarkerChunk(session, str, marker)
                        }
                    }
                } finally {
                    runCatching { Natives.waitPtyProcess(pid) }
                    runCatching { session.ptyOut?.close() }
                    runCatching { pfd.close() }
                    session.ptyOut = null
                    session.ptyPfd = null
                    session.childPid = -1
                }
            }
            session.flushLiveLine()
            session.running = false
        }
    }

    LaunchedEffect(initialCommand) {
        if (initialCommand.isNotBlank()) execute(sessions.first(), initialCommand)
    }
    LaunchedEffect(active.lines.size, active.liveLine) {
        scrollState.scrollTo(scrollState.maxValue)
    }

    val quickKeys = listOf("Ctrl+C", "↑", "↓", "|", "-", "/", "/data/adb", "ls -la", "clear")

    Scaffold(
        containerColor = if (hasCustomBg) Color.Transparent else colorScheme.surface,
        topBar = {
            GlassTopAppBar(
                backdrop = effectiveTopBackdrop,
                progressiveBlur = true,
                expandable = false,
                title = if (rootMode) "终端 · Root" else "终端 · 普通",
                navigationIcon = {
                    GlassIconButton(onClick = { navigator.pop() }) {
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
                    GlassMenuButton(
                        icon = MiuixIcons.Symbol.More.toImageVector(),
                        contentDescription = "更多",
                    ) { dismiss ->
                        if (active.running) {
                            GlassPopupItem(
                                text = "强制终止进程",
                                onClick = {
                                    dismiss()
                                    active.stopProcess()
                                    active.lines.add("! [已强制终止]")
                                },
                            )
                        }
                        GlassPopupItem(
                            text = if (rootMode) "切换为普通权限" else "切换为 Root 权限",
                            onClick = {
                                dismiss()
                                rootMode = !rootMode
                            },
                        )
                        GlassPopupItem(
                            text = "新建会话",
                            onClick = {
                                dismiss()
                                sessions.add(TermSession(nextSessionId++, active.cwd, rootMode))
                                activeIdx = sessions.lastIndex
                            },
                        )
                        GlassPopupItem(
                            text = "清屏",
                            onClick = {
                                dismiss()
                                active.lines.clear()
                                active.lines.addAll(KacWatermark.terminalHeaderLines(rootMode))
                                active.liveLine = ""
                            },
                        )
                        if (sessions.size > 1) {
                            GlassPopupItem(
                                text = "关闭当前会话",
                                onClick = {
                                    dismiss()
                                    active.stopProcess()
                                    sessions.removeAt(activeIdx)
                                    activeIdx = activeIdx.coerceAtMost(sessions.lastIndex)
                                },
                            )
                        }
                    }
                },
            )
        },
        popupHost = {},
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal),
    ) { innerPadding ->
        Column(
            modifier = (if (topBackdrop != null) Modifier.layerBackdrop(topBackdrop) else Modifier)
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (sessions.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    sessions.forEachIndexed { idx, s ->
                        val sel = idx == activeIdx
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (sel) colorScheme.primary.copy(alpha = 0.20f) else colorScheme.surfaceContainer)
                                .clickable { activeIdx = idx }
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = "#${s.id}",
                                fontSize = 11.5.sp,
                                fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (sel) colorScheme.primary else colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .kacSkinCard(20.dp),
                cornerRadius = kacSkinCornerRadius(20.dp),
            ) {
                SelectionContainer {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                    ) {
                        val monoFont = KacWatermark.monoFontFamily
                        active.lines.forEach { line ->
                            val isArt = line in KacWatermark.asciiArtLines
                            val isMeta = line.startsWith("  KernelAC v") || line == "─────────────────────────────────────────"
                            val isPrompt = !isArt && !isMeta && (line.contains(" # ") || line.contains(" $ "))
                            val isErr = line.startsWith("! ")
                            val lineColor = when {
                                isArt -> colorScheme.primary
                                isMeta -> colorScheme.onSurfaceVariantSummary
                                isErr -> Color(0xFFFF453A)
                                isPrompt -> colorScheme.primary
                                else -> colorScheme.onSurface
                            }
                            if (isArt || isMeta) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(bottom = if (line == "─────────────────────────────────────────") 6.dp else 0.dp)
                                ) {
                                    BasicText(
                                        text = line,
                                        softWrap = false,
                                        style = TextStyle(
                                            color = lineColor,
                                            fontFamily = monoFont,
                                            fontWeight = if (isArt) FontWeight.SemiBold else FontWeight.Normal,
                                            fontSize = if (isArt) 11.5.sp else 11.sp,
                                            lineHeight = if (isArt) 13.5.sp else 15.sp,
                                        ),
                                    )
                                }
                            } else {
                                BasicText(
                                    text = line,
                                    modifier = Modifier.padding(vertical = 1.dp),
                                    style = TextStyle(
                                        color = lineColor,
                                        fontFamily = monoFont,
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp,
                                    ),
                                )
                            }
                        }
                        if (active.liveLine.isNotEmpty()) {
                            BasicText(
                                text = active.liveLine,
                                style = TextStyle(
                                    color = colorScheme.onSurface,
                                    fontFamily = monoFont,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                ),
                            )
                        } else if (!active.running) {
                            BasicText(
                                text = "${active.cwd} ${if (rootMode) "#" else "$"} _",
                                style = TextStyle(
                                    color = colorScheme.onSurfaceVariantSummary,
                                    fontFamily = monoFont,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp,
                                ),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                quickKeys.forEach { key ->
                    val isCtrlC = key == "Ctrl+C"
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(kacSkinCornerRadius(10.dp)))
                            .background(
                                if (isCtrlC && active.running) Color(0xFFFF453A).copy(alpha = 0.22f)
                                else colorScheme.surfaceContainer
                            )
                            .clickable {
                                when (key) {
                                    "Ctrl+C" -> sendInterrupt(active)
                                    "↑" -> if (active.history.isNotEmpty()) {
                                        active.historyCursor = (active.historyCursor - 1).coerceAtLeast(0)
                                        active.input = active.history[active.historyCursor]
                                    }
                                    "↓" -> if (active.history.isNotEmpty()) {
                                        active.historyCursor = (active.historyCursor + 1).coerceAtMost(active.history.size)
                                        active.input = active.history.getOrElse(active.historyCursor) { "" }
                                    }
                                    "ls -la", "clear" -> execute(active, key)
                                    else -> active.input += key
                                }
                            }
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = key,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.5.sp,
                            color = if (isCtrlC && active.running) Color(0xFFFF453A) else colorScheme.onSurface,
                        )
                    }
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .kacSkinCard(18.dp),
                cornerRadius = kacSkinCornerRadius(18.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (active.running) ">" else if (rootMode) "#" else "$",
                        color = colorScheme.primary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    )
                    BasicTextField(
                        value = active.input,
                        onValueChange = { active.input = it },
                        singleLine = true,
                        textStyle = TextStyle(color = colorScheme.onSurface, fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                        cursorBrush = SolidColor(colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { execute(active, active.input) }),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (active.input.isEmpty()) {
                                Text(
                                    text = if (active.running) "向运行中的程序发送输入…" else "输入命令",
                                    color = colorScheme.onSurfaceVariantSummary,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                )
                            }
                            inner()
                        },
                    )
                    Text(
                        text = if (active.running) "发送" else "执行",
                        color = if (active.running || active.input.isNotBlank()) colorScheme.primary else colorScheme.onSurfaceVariantSummary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable(enabled = active.running || active.input.isNotBlank()) {
                            execute(active, active.input)
                        },
                    )
                }
            }
        }
    }
}

private fun handleMarkerChunk(session: TermSession, chunk: String, marker: String) {
    val idx = chunk.indexOf(marker)
    if (idx < 0) {
        session.appendChunk(chunk)
        return
    }
    val before = chunk.substring(0, idx)
    if (before.isNotEmpty()) session.appendChunk(before)
    val rest = chunk.substring(idx + marker.length)
    val nl = rest.indexOf('\n')
    val dirLine = (if (nl >= 0) rest.substring(0, nl) else rest).trim()
    if (dirLine.startsWith("/")) {
        session.cwd = dirLine
    }
    if (nl >= 0 && nl + 1 < rest.length) {
        session.appendChunk(rest.substring(nl + 1))
    }
}
