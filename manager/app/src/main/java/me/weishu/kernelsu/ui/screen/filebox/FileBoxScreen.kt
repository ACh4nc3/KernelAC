package me.weishu.kernelsu.ui.screen.filebox

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.weishu.kernelsu.ui.component.miuix.GlassMenuButton
import me.weishu.kernelsu.ui.navigation3.LocalNavigator
import me.weishu.kernelsu.ui.navigation3.Route
import me.weishu.kernelsu.ui.screen.flash.FlashIt
import me.weishu.kernelsu.ui.theme.LocalBackgroundImagePath
import me.weishu.kernelsu.ui.theme.LocalEnableBlur
import me.weishu.kernelsu.ui.theme.LocalKacUiSkin
import me.weishu.kernelsu.ui.theme.kacSkinCard
import me.weishu.kernelsu.ui.theme.kacSkinCornerRadius
import me.weishu.kernelsu.ui.util.FileSortField
import me.weishu.kernelsu.ui.util.KacRootFileEngine
import me.weishu.kernelsu.ui.util.LocalPageBackdrop
import me.weishu.kernelsu.ui.util.RootFileEntry
import me.weishu.kernelsu.ui.util.rememberBlurBackdrop
import me.weishu.kernelsu.ui.util.rememberEffectiveBackdrop
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.AddFolder
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Document
import top.yukonga.miuix.kmp.icon.symbol.File
import top.yukonga.miuix.kmp.icon.symbol.FolderFill
import top.yukonga.miuix.kmp.icon.symbol.Lock
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.MoveFile
import top.yukonga.miuix.kmp.icon.symbol.MultiSelect
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.icon.symbol.Undo
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private data class FileBookmark(val label: String, val path: String)

private val QUICK_BOOKMARKS = listOf(
    FileBookmark("内部存储", "/sdcard"),
    FileBookmark("Download", "/sdcard/Download"),
    FileBookmark("Telegram", "/sdcard/Download/Telegram"),
    FileBookmark("modules", "/data/adb/modules"),
    FileBookmark("tricky_store", "/data/adb/tricky_store"),
    FileBookmark("根目录 /", "/"),
)

@Composable
fun FileBoxScreen(
    viewModel: FileBoxViewModel = viewModel(),
) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val hasCustomBg = LocalBackgroundImagePath.current.isNotEmpty() || LocalKacUiSkin.current.isAcg
    val pageBackdrop = LocalPageBackdrop.current
    val topBackdrop = rememberBlurBackdrop(LocalEnableBlur.current)
    val effectiveTopBackdrop = rememberEffectiveBackdrop(topBackdrop)
    val layoutDirection = LocalLayoutDirection.current

    var showHidden by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) { viewModel.initIfNeeded(context) }

    LaunchedEffect(state.toastMessage) {
        state.toastMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearToast()
        }
    }

    // Native Miuix Symbol icons
    val iconBack = remember { MiuixIcons.Symbol.ChevronBackward.toImageVector() }
    val iconMore = remember { MiuixIcons.Symbol.More.toImageVector() }
    val iconFolder = remember { MiuixIcons.Symbol.FolderFill.toImageVector() }
    val iconFile = remember { MiuixIcons.Symbol.File.toImageVector() }
    val iconDoc = remember { MiuixIcons.Symbol.Document.toImageVector() }
    val iconUndo = remember { MiuixIcons.Symbol.Undo.toImageVector() }
    val iconAddFolder = remember { MiuixIcons.Symbol.AddFolder.toImageVector() }
    val iconRefresh = remember { MiuixIcons.Symbol.Refresh.toImageVector() }
    val iconCopy = remember { MiuixIcons.Symbol.Copy.toImageVector() }
    val iconMove = remember { MiuixIcons.Symbol.MoveFile.toImageVector() }
    val iconSelect = remember { MiuixIcons.Symbol.MultiSelect.toImageVector() }
    val iconLock = remember { MiuixIcons.Symbol.Lock.toImageVector() }
    val iconDelete = remember { MiuixIcons.Symbol.Delete.toImageVector() }

    // Dialog states
    var contextMenuTarget by remember { mutableStateOf<Pair<PaneSide, RootFileEntry>?>(null) }
    var openAsTarget by remember { mutableStateOf<Pair<PaneSide, RootFileEntry>?>(null) }
    var scriptTarget by remember { mutableStateOf<RootFileEntry?>(null) }
    var keyboxTarget by remember { mutableStateOf<RootFileEntry?>(null) }
    var bookmarkSide by remember { mutableStateOf<PaneSide?>(null) }
    var showSortDialog by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showNewDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<RootFileEntry?>(null) }
    var chmodTargets by remember { mutableStateOf<List<RootFileEntry>?>(null) }
    var packTargetPaths by remember { mutableStateOf<List<String>?>(null) }
    var showDeleteConfirm by remember { mutableStateOf<List<String>?>(null) }
    var showExtractAppDialog by remember { mutableStateOf(false) }

    // System Back goes UP one directory level (or closes multi-select / ZIP) like MT Manager.
    // Top-left `<` button explicitly exits back to Home.
    val canHandleBackInternally = state.multiSelectMode ||
        state.activeState.isSearchResult ||
        state.activeState.inZip ||
        state.activeState.path != "/"

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = canHandleBackInternally,
        onBackCompleted = {
            when {
                state.multiSelectMode -> viewModel.toggleMultiSelectMode()
                else -> viewModel.navigateUp(context, state.activePane)
            }
        },
    )

    // MT-grade smart single-tap behavior per file type
    fun onEntryClick(side: PaneSide, entry: RootFileEntry) {
        viewModel.setActivePane(side)
        if (state.multiSelectMode) {
            viewModel.toggleSelection(side, entry.fullPath)
            return
        }
        if (entry.isDirectory) {
            if (entry.isZipEntry) {
                viewModel.enterZip(context, side, entry.zipContainerPath, entry.zipEntryPath)
            } else {
                viewModel.navigateTo(context, side, entry.fullPath)
            }
            return
        }
        if (entry.isZipEntry) {
            contextMenuTarget = side to entry
            return
        }
        when {
            entry.ext == "apk" -> viewModel.inspectApk(context, entry.fullPath)
            entry.ext == "apks" || entry.ext == "xapk" -> contextMenuTarget = side to entry
            entry.ext == "zip" || entry.ext == "jar" -> viewModel.onZipTap(context, side, entry)
            entry.ext == "sh" -> scriptTarget = entry
            entry.ext == "xml" -> {
                scope.launch {
                    val isKb = withContext(Dispatchers.IO) { KacRootFileEngine.isKeyboxXml(entry.fullPath) }
                    if (isKb) keyboxTarget = entry else navigator.push(Route.FileEditor(entry.fullPath))
                }
            }
            entry.isSqliteDb -> navigator.push(Route.SqliteViewer(entry.fullPath))
            entry.isEditableText -> navigator.push(Route.FileEditor(entry.fullPath))
            else -> openAsTarget = side to entry
        }
    }

    val activeSelectedPaths = state.activeState.selectedPaths.toList()
    val activeSelectedEntries = remember(state.activeState) {
        val sel = state.activeState.selectedPaths
        state.activeState.entries.filter { it.fullPath in sel }
    }
    val hasSelection = activeSelectedPaths.isNotEmpty()

    Scaffold(
        containerColor = if (hasCustomBg) Color.Transparent else colorScheme.surface,
        topBar = {
            // Strict 1:1 visual symmetry: 1 GlassIconButton left (exit) · centered title · 1 GlassMenuButton right
            GlassTopAppBar(
                backdrop = effectiveTopBackdrop,
                progressiveBlur = true,
                expandable = false,
                title = "文件",
                navigationIcon = {
                    GlassIconButton(onClick = { navigator.pop() }) {
                        Icon(
                            modifier = Modifier.size(28.dp).graphicsLayer {
                                if (layoutDirection == LayoutDirection.Rtl) scaleX = -1f
                            },
                            imageVector = iconBack,
                            contentDescription = "退出",
                            tint = colorScheme.onSurface,
                        )
                    }
                },
                actions = {
                    GlassMenuButton(
                        icon = iconMore,
                        contentDescription = "更多",
                    ) { dismiss ->
                        GlassPopupItem(
                            text = "搜索",
                            onClick = {
                                dismiss()
                                showSearchDialog = true
                            },
                        )
                        GlassPopupItem(
                            text = "排序",
                            onClick = {
                                dismiss()
                                showSortDialog = true
                            },
                        )
                        GlassPopupItem(
                            text = if (showHidden) "隐藏点文件" else "显示点文件",
                            onClick = {
                                dismiss()
                                showHidden = !showHidden
                            },
                        )
                        GlassPopupItem(
                            text = "提取已安装 APK",
                            onClick = {
                                dismiss()
                                viewModel.loadInstalledAppsForExtract(context)
                                showExtractAppDialog = true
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
            modifier = Modifier
                .fillMaxSize()
                .then(if (topBackdrop != null) Modifier.layerBackdrop(topBackdrop) else Modifier)
                .padding(innerPadding)
                .navigationBarsPadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Symmetrical Dual-Pane Container
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    val density = LocalDensity.current
                    val totalW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                    val leftEntries = remember(state.left.entries, showHidden) {
                        if (showHidden) state.left.entries else state.left.entries.filter { !it.name.startsWith(".") }
                    }
                    val rightEntries = remember(state.right.entries, showHidden) {
                        if (showHidden) state.right.entries else state.right.entries.filter { !it.name.startsWith(".") }
                    }

                    Row(modifier = Modifier.fillMaxSize()) {
                        DualPaneCard(
                            side = PaneSide.LEFT,
                            pane = state.left.copy(entries = leftEntries),
                            isActive = state.activePane == PaneSide.LEFT,
                            multiSelectMode = state.multiSelectMode,
                            iconFolder = iconFolder,
                            iconFile = iconFile,
                            iconDoc = iconDoc,
                            iconUndo = iconUndo,
                            onActivate = { viewModel.setActivePane(PaneSide.LEFT) },
                            onTapPath = { bookmarkSide = PaneSide.LEFT },
                            onNavigateUp = { viewModel.navigateUp(context, PaneSide.LEFT) },
                            onEntryClick = { onEntryClick(PaneSide.LEFT, it) },
                            onEntryLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                contextMenuTarget = PaneSide.LEFT to it
                            },
                            onQuickToggleSelect = { entry ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.toggleSelection(PaneSide.LEFT, entry.fullPath)
                            },
                            modifier = Modifier
                                .weight(state.splitRatio)
                                .fillMaxHeight(),
                        )

                        // Minimal centered draggable handle
                        Box(
                            modifier = Modifier
                                .width(10.dp)
                                .fillMaxHeight()
                                .pointerInput(totalW) {
                                    detectHorizontalDragGestures { change, dragAmount ->
                                        change.consume()
                                        viewModel.setSplitRatio(state.splitRatio + dragAmount / totalW)
                                    }
                                }
                                .clickable { viewModel.resetSplitRatio() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .height(40.dp)
                                    .clip(CircleShape)
                                    .background(colorScheme.onSurfaceVariantSummary.copy(alpha = 0.25f))
                            )
                        }

                        DualPaneCard(
                            side = PaneSide.RIGHT,
                            pane = state.right.copy(entries = rightEntries),
                            isActive = state.activePane == PaneSide.RIGHT,
                            multiSelectMode = state.multiSelectMode,
                            iconFolder = iconFolder,
                            iconFile = iconFile,
                            iconDoc = iconDoc,
                            iconUndo = iconUndo,
                            onActivate = { viewModel.setActivePane(PaneSide.RIGHT) },
                            onTapPath = { bookmarkSide = PaneSide.RIGHT },
                            onNavigateUp = { viewModel.navigateUp(context, PaneSide.RIGHT) },
                            onEntryClick = { onEntryClick(PaneSide.RIGHT, it) },
                            onEntryLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                contextMenuTarget = PaneSide.RIGHT to it
                            },
                            onQuickToggleSelect = { entry ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.toggleSelection(PaneSide.RIGHT, entry.fullPath)
                            },
                            modifier = Modifier
                                .weight(1f - state.splitRatio)
                                .fillMaxHeight(),
                        )
                    }
                }

                // Strictly Symmetrical 5-Icon Miuix Card Bottom Dock
                Card(
                    modifier = Modifier.fillMaxWidth().kacSkinCard(22.dp),
                    cornerRadius = kacSkinCornerRadius(22.dp),
                ) {
                    AnimatedContent(
                        targetState = hasSelection,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "bottomDockMode",
                    ) { selectionActive ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (!selectionActive) {
                                DockIconSlot(iconAddFolder, colorScheme.onSurface) { showNewDialog = true }
                                DockIconSlot(iconRefresh, colorScheme.onSurface) { viewModel.refreshBoth(context) }
                                DockIconSlot(Icons.Rounded.Terminal, colorScheme.onSurface) {
                                    navigator.push(Route.Terminal(state.activeState.path))
                                }
                                DockIconSlot(iconCopy, colorScheme.onSurface) { viewModel.syncOppositeToActive(context) }
                                DockIconSlot(
                                    iconSelect,
                                    if (state.multiSelectMode) colorScheme.primary else colorScheme.onSurface,
                                ) { viewModel.toggleMultiSelectMode() }
                            } else {
                                DockIconSlot(iconCopy, colorScheme.primary) {
                                    viewModel.copyOrMove(context, state.activePane, activeSelectedPaths, move = false)
                                }
                                DockIconSlot(iconMove, colorScheme.primary) {
                                    viewModel.copyOrMove(context, state.activePane, activeSelectedPaths, move = true)
                                }
                                DockIconSlot(iconAddFolder, colorScheme.onSurface) { packTargetPaths = activeSelectedPaths }
                                DockIconSlot(iconLock, colorScheme.onSurface) { chmodTargets = activeSelectedEntries }
                                DockIconSlot(iconDelete, Color(0xFFFF453A)) { showDeleteConfirm = activeSelectedPaths }
                            }
                        }
                    }
                }
            }

            if (state.isBusy) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colorScheme.surfaceContainerHigh.copy(alpha = 0.92f))
                        .padding(20.dp),
                ) {
                    CircularProgressIndicator(size = 28.dp)
                }
            }
        }
    }

    // ===================== MT-GRADE PER-TYPE DIALOGS (100% NATIVE GLASSDIALOG) =====================

    // 1. MT-Style APK Info Card (Tap .apk)
    val apkInfo = state.inspectedApk
    GlassDialog(
        backdrop = pageBackdrop,
        show = apkInfo != null,
        onDismissRequest = { viewModel.clearInspectDialogs() },
        content = {
            if (apkInfo != null) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Header: Real APK icon + App Name + Version
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (apkInfo.icon != null) {
                            Image(
                                bitmap = apkInfo.icon,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF34C759).copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Android, null, tint = Color(0xFF34C759), modifier = Modifier.size(28.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = apkInfo.label,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = apkInfo.versionName,
                                fontSize = 12.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                                maxLines = 1,
                            )
                        }
                    }

                    HorizontalDivider(color = colorScheme.dividerLine)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ApkMetaRow("包名", apkInfo.packageName)
                        ApkMetaRow("版本号", apkInfo.versionCode.toString())
                        ApkMetaRow("大小", KacRootFileEngine.formatSize(apkInfo.sizeBytes))
                        ApkMetaRow("签名状态", apkInfo.signatureSchemes)
                        ApkMetaRow("目标系统", KacRootFileEngine.androidVersionLabel(apkInfo.targetSdk))
                        ApkMetaRow("最低系统", KacRootFileEngine.androidVersionLabel(apkInfo.minSdk))
                        ApkMetaRow("权限数", "${apkInfo.permissionsCount} 项")
                        if (apkInfo.installedVersion != null) {
                            ApkMetaRow("已安装", apkInfo.installedVersion)
                            apkInfo.installedDataDir?.let { ApkMetaRow("数据目录", it) }
                            apkInfo.installedUid?.let { ApkMetaRow("UID", it.toString()) }
                        }
                    }

                    // Symmetrical 3-action footer like MT: [校验] [浏览] [安装]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GlassDialogButton(
                            onClick = {
                                val path = apkInfo.filePath
                                val name = apkInfo.label
                                viewModel.clearInspectDialogs()
                                viewModel.computeHash(path, name)
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("校验", style = MiuixTheme.textStyles.button) }
                        GlassDialogButton(
                            onClick = {
                                val path = apkInfo.filePath
                                viewModel.clearInspectDialogs()
                                viewModel.enterZip(context, state.activePane, path)
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("查看", style = MiuixTheme.textStyles.button) }
                        GlassDialogButton(
                            onClick = {
                                val path = apkInfo.filePath
                                viewModel.clearInspectDialogs()
                                viewModel.installApkSilent(context, path)
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("安装", style = MiuixTheme.textStyles.button, color = colorScheme.primary) }
                    }
                }
            }
        },
    )

    // 2. KSU Module ZIP Card (Tap module .zip)
    val modZip = state.inspectedModuleZip
    GlassDialog(
        backdrop = pageBackdrop,
        show = modZip != null,
        title = modZip?.name ?: "",
        onDismissRequest = { viewModel.clearInspectDialogs() },
        content = {
            if (modZip != null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ApkMetaRow("模块 ID", modZip.id.ifBlank { "-" })
                    ApkMetaRow("版本", modZip.version)
                    ApkMetaRow("作者", modZip.author)
                    ApkMetaRow("大小", KacRootFileEngine.formatSize(modZip.sizeBytes))
                    if (modZip.description.isNotBlank()) {
                        Text(
                            text = modZip.description,
                            fontSize = 12.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        GlassDialogButton(
                            onClick = {
                                val path = modZip.filePath
                                viewModel.clearInspectDialogs()
                                viewModel.enterZip(context, state.activePane, path)
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("浏览包内", style = MiuixTheme.textStyles.button) }
                        GlassDialogButton(
                            onClick = {
                                val path = modZip.filePath
                                viewModel.clearInspectDialogs()
                                viewModel.prepareReadableFileUri(context, path) { uri ->
                                    navigator.push(Route.Flash(FlashIt.FlashModules(listOf(uri))))
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("刷入模块", style = MiuixTheme.textStyles.button, color = colorScheme.primary) }
                    }
                }
            }
        },
    )

    // 3. MT-Style Shell / ELF Execution Dialog using native GlassDropdownPreference (exact same component as Settings)
    // Remembers last selected permission (Normal vs Root) across all files & sessions.
    val execPrefs = remember(context) { context.getSharedPreferences("kac_filebox_prefs", Context.MODE_PRIVATE) }
    val shEntry = scriptTarget
    var runAsRoot by remember { mutableStateOf(execPrefs.getBoolean("exec_as_root", false)) }
    var shIsElf by remember { mutableStateOf(false) }
    LaunchedEffect(shEntry) {
        if (shEntry != null) {
            runAsRoot = execPrefs.getBoolean("exec_as_root", false)
            shIsElf = withContext(Dispatchers.IO) { KacRootFileEngine.isElfBinary(shEntry.fullPath) }
        }
    }
    GlassDialog(
        backdrop = pageBackdrop,
        show = shEntry != null,
        title = shEntry?.name ?: "",
        onDismissRequest = { scriptTarget = null },
        content = {
            if (shEntry != null) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Card(
                        modifier = Modifier.fillMaxWidth().kacSkinCard(14.dp),
                        cornerRadius = kacSkinCornerRadius(14.dp),
                    ) {
                        GlassDropdownPreference(
                            backdrop = pageBackdrop,
                            title = "执行权限",
                            summary = if (shIsElf) "ELF 可执行文件" else null,
                            items = listOf("普通权限", "Root 权限"),
                            selectedIndex = if (runAsRoot) 1 else 0,
                            onSelectedIndexChange = {
                                val nextRoot = (it == 1)
                                runAsRoot = nextRoot
                                execPrefs.edit().putBoolean("exec_as_root", nextRoot).apply()
                            },
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        GlassDialogButton(
                            onClick = {
                                val target = shEntry
                                scriptTarget = null
                                navigator.push(Route.FileEditor(target.fullPath))
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("编辑", style = MiuixTheme.textStyles.button) }
                        GlassDialogButton(
                            onClick = {
                                val target = shEntry
                                val useRootNow = runAsRoot
                                scriptTarget = null
                                scope.launch {
                                    val cmd = withContext(Dispatchers.IO) {
                                        KacRootFileEngine.buildExecuteCommand(context, target.fullPath, useRootNow)
                                    }
                                    navigator.push(
                                        Route.Terminal(
                                            initialDir = KacRootFileEngine.parentPath(target.fullPath),
                                            initialCommand = cmd,
                                            useRoot = useRootNow,
                                        )
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("执行", style = MiuixTheme.textStyles.button, color = colorScheme.primary) }
                    }
                }
            }
        },
    )

    // 4. Keybox XML Dialog (Tap keybox.xml)
    val kbEntry = keyboxTarget
    GlassDialog(
        backdrop = pageBackdrop,
        show = kbEntry != null,
        title = kbEntry?.name ?: "",
        onDismissRequest = { keyboxTarget = null },
        content = {
            if (kbEntry != null) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "检测到 Android Keybox 证书结构",
                        fontSize = 12.sp,
                        color = colorScheme.onSurfaceVariantSummary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        GlassDialogButton(
                            onClick = {
                                keyboxTarget = null
                                navigator.push(Route.FileEditor(kbEntry.fullPath))
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("编辑", style = MiuixTheme.textStyles.button) }
                        GlassDialogButton(
                            onClick = {
                                keyboxTarget = null
                                viewModel.importKeyboxFromFile(context, kbEntry.fullPath)
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("导入密钥", style = MiuixTheme.textStyles.button, color = colorScheme.primary) }
                    }
                }
            }
        },
    )

    // 5. MT-Style 3x3 "打开方式" Grid (Tap unknown/binary file like `.0`)
    val openPair = openAsTarget
    GlassDialog(
        backdrop = pageBackdrop,
        show = openPair != null,
        title = "打开方式",
        onDismissRequest = { openAsTarget = null },
        content = {
            if (openPair != null) {
                val (side, entry) = openPair
                val openChoices = listOf(
                    Triple("编辑文本", KacFileBoxIcons.TextDoc, true) to {
                        openAsTarget = null
                        navigator.push(Route.FileEditor(entry.fullPath))
                    },
                    Triple("浏览压缩包", KacFileBoxIcons.BrowseZip, false) to {
                        openAsTarget = null
                        viewModel.enterZip(context, side, entry.fullPath)
                    },
                    Triple("十六进制", KacFileBoxIcons.HexView, false) to {
                        openAsTarget = null
                        viewModel.openHexPreview(context, entry.fullPath, entry.name)
                    },
                    Triple("Linux 脚本", KacFileBoxIcons.TerminalRun, true) to {
                        openAsTarget = null
                        scriptTarget = entry
                    },
                    Triple("APK 信息", KacFileBoxIcons.ApkPackage, false) to {
                        openAsTarget = null
                        viewModel.inspectApk(context, entry.fullPath)
                    },
                    Triple("数据库", KacFileBoxIcons.Database, false) to {
                        openAsTarget = null
                        navigator.push(Route.SqliteViewer(entry.fullPath))
                    },
                    Triple("文件校验", KacFileBoxIcons.VerifyHash, false) to {
                        openAsTarget = null
                        viewModel.computeHash(entry.fullPath, entry.name)
                    },
                    Triple("权限属性", KacFileBoxIcons.ShieldPerm, false) to {
                        openAsTarget = null
                        chmodTargets = listOf(entry)
                    },
                    Triple("刷入模块", KacFileBoxIcons.FlashBolt, true) to {
                        openAsTarget = null
                        viewModel.prepareReadableFileUri(context, entry.fullPath) { uri ->
                            navigator.push(Route.Flash(FlashIt.FlashModules(listOf(uri))))
                        }
                    },
                )
                val tileRadius = kacSkinCornerRadius(14.dp)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    openChoices.chunked(3).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            row.forEach { (meta, onClick) ->
                                val (label, icon, isAccent) = meta
                                val iconTint = if (isAccent) colorScheme.primary else colorScheme.onSurface.copy(alpha = 0.86f)
                                val tileFill = if (isAccent) {
                                    colorScheme.primary.copy(alpha = 0.08f)
                                } else {
                                    colorScheme.onSurface.copy(alpha = 0.045f)
                                }
                                val tileBorder = if (isAccent) {
                                    colorScheme.primary.copy(alpha = 0.18f)
                                } else {
                                    colorScheme.onSurface.copy(alpha = 0.08f)
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(tileRadius))
                                        .background(tileFill)
                                        .border(0.75.dp, tileBorder, RoundedCornerShape(tileRadius))
                                        .clickable(onClick = onClick)
                                        .padding(vertical = 12.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(icon, null, tint = iconTint, modifier = Modifier.size(21.dp))
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colorScheme.onSurface.copy(alpha = 0.90f),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    GlassDialogButton(
                        onClick = { openAsTarget = null },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("取消", style = MiuixTheme.textStyles.button) }
                }
            }
        },
    )

    // 6. Cohesive Theme-Native Line-Art Action Grid Long-Press Menu (Batch Multi-Select Aware!)
    val menuPair = contextMenuTarget
    val menuPaneState = menuPair?.let { if (it.first == PaneSide.LEFT) state.left else state.right }
    val menuIsBatch = menuPair != null && menuPaneState != null &&
        menuPaneState.selectedPaths.size > 1 &&
        (menuPair.second.fullPath in menuPaneState.selectedPaths || state.multiSelectMode)
    val menuDialogTitle = when {
        menuPair == null -> ""
        menuIsBatch -> "已选 ${menuPaneState!!.selectedPaths.size} 项"
        else -> menuPair.second.name
    }
    GlassDialog(
        backdrop = pageBackdrop,
        show = menuPair != null,
        title = menuDialogTitle,
        onDismissRequest = { contextMenuTarget = null },
        content = {
            if (menuPair != null && menuPaneState != null) {
                val (side, entry) = menuPair
                val oppPath = if (side == PaneSide.LEFT) state.right.path else state.left.path
                val copyLabel = if (side == PaneSide.LEFT) "复制 →" else "← 复制"
                val moveLabel = if (side == PaneSide.LEFT) "移动 →" else "← 移动"
                val moveIcon = if (side == PaneSide.LEFT) KacFileBoxIcons.MoveRight else KacFileBoxIcons.MoveLeft
                val targetPaths = if (menuIsBatch) menuPaneState.selectedPaths.toList() else listOf(entry.fullPath)
                val targetEntries = if (menuIsBatch) {
                    menuPaneState.entries.filter { it.fullPath in menuPaneState.selectedPaths }.ifEmpty { listOf(entry) }
                } else {
                    listOf(entry)
                }

                data class MenuTile(
                    val label: String,
                    val icon: ImageVector,
                    val role: Int, // 0 = neutral, 1 = primary accent, 2 = destructive
                    val onClick: () -> Unit,
                )

                val tiles = buildList {
                    if (entry.isZipEntry) {
                        add(MenuTile("解压到对侧", KacFileBoxIcons.Extract, 1) {
                            contextMenuTarget = null
                            viewModel.extractFromZip(context, entry.zipContainerPath, entry.zipEntryPath, oppPath)
                        })
                    } else {
                        add(MenuTile(copyLabel, KacFileBoxIcons.Copy, 1) {
                            contextMenuTarget = null
                            viewModel.copyOrMove(context, side, targetPaths, move = false)
                        })
                        add(MenuTile(moveLabel, moveIcon, 1) {
                            contextMenuTarget = null
                            viewModel.copyOrMove(context, side, targetPaths, move = true)
                        })
                        add(MenuTile("删除", KacFileBoxIcons.Delete, 2) {
                            contextMenuTarget = null
                            showDeleteConfirm = targetPaths
                        })
                        if (!menuIsBatch) {
                            add(MenuTile("重命名", KacFileBoxIcons.Rename, 0) {
                                contextMenuTarget = null
                                renameTarget = entry
                            })
                        }
                        add(MenuTile("打包压缩", KacFileBoxIcons.Archive, 0) {
                            contextMenuTarget = null
                            packTargetPaths = targetPaths
                        })
                        add(MenuTile("权限属性", KacFileBoxIcons.ShieldPerm, 0) {
                            contextMenuTarget = null
                            chmodTargets = targetEntries
                        })
                        add(MenuTile("复制路径", KacFileBoxIcons.CopyPath, 0) {
                            contextMenuTarget = null
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("path", targetPaths.joinToString("\n")))
                            Toast.makeText(context, if (targetPaths.size > 1) "已复制 ${targetPaths.size} 条路径" else "已复制路径", Toast.LENGTH_SHORT).show()
                        })
                        if (!menuIsBatch && !entry.isDirectory) {
                            add(MenuTile("校验哈希", KacFileBoxIcons.VerifyHash, 0) {
                                contextMenuTarget = null
                                viewModel.computeHash(entry.fullPath, entry.name)
                            })
                            add(MenuTile("打开方式", KacFileBoxIcons.OpenAs, 0) {
                                contextMenuTarget = null
                                openAsTarget = side to entry
                            })
                        }
                        if (!menuIsBatch && entry.isArchive) {
                            add(MenuTile("解压到对侧", KacFileBoxIcons.Extract, 1) {
                                contextMenuTarget = null
                                viewModel.extractFromZip(context, entry.fullPath, null, oppPath)
                            })
                            add(MenuTile("浏览包内", KacFileBoxIcons.BrowseZip, 0) {
                                contextMenuTarget = null
                                viewModel.enterZip(context, side, entry.fullPath)
                            })
                        }
                    }
                }

                val tileRadius = kacSkinCornerRadius(14.dp)
                val dangerColor = Color(0xFFE5484D)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    tiles.chunked(3).forEach { rowTiles ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowTiles.forEach { tile ->
                                val iconTint = when (tile.role) {
                                    1 -> colorScheme.primary
                                    2 -> dangerColor
                                    else -> colorScheme.onSurface.copy(alpha = 0.86f)
                                }
                                val tileFill = when (tile.role) {
                                    1 -> colorScheme.primary.copy(alpha = 0.085f)
                                    2 -> dangerColor.copy(alpha = 0.08f)
                                    else -> colorScheme.onSurface.copy(alpha = 0.048f)
                                }
                                val tileBorder = when (tile.role) {
                                    1 -> colorScheme.primary.copy(alpha = 0.20f)
                                    2 -> dangerColor.copy(alpha = 0.20f)
                                    else -> colorScheme.onSurface.copy(alpha = 0.085f)
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(tileRadius))
                                        .background(tileFill)
                                        .border(0.75.dp, tileBorder, RoundedCornerShape(tileRadius))
                                        .clickable(onClick = tile.onClick)
                                        .padding(vertical = 13.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(7.dp),
                                ) {
                                    Icon(
                                        imageVector = tile.icon,
                                        contentDescription = null,
                                        tint = iconTint,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Text(
                                        text = tile.label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (tile.role == 2) dangerColor else colorScheme.onSurface.copy(alpha = 0.90f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            repeat(3 - rowTiles.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    GlassDialogButton(
                        onClick = { contextMenuTarget = null },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("取消", style = MiuixTheme.textStyles.button) }
                }
            }
        },
    )

    // 7. Hex Viewer Dialog
    val hexInfo = state.hexPreview
    GlassDialog(
        backdrop = pageBackdrop,
        show = hexInfo != null,
        title = "十六进制 · ${hexInfo?.first.orEmpty()}",
        onDismissRequest = { viewModel.clearInspectDialogs() },
        content = {
            if (hexInfo != null) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colorScheme.surface)
                            .horizontalScroll(rememberScrollState())
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp),
                    ) {
                        Text(
                            text = hexInfo.second,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            fontFamily = FontFamily.Monospace,
                            color = colorScheme.onSurface,
                        )
                    }
                    GlassDialogButton(
                        onClick = { viewModel.clearInspectDialogs() },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("关闭", style = MiuixTheme.textStyles.button) }
                }
            }
        },
    )

    // 8. Path Bookmarks Dialog
    val bmSide = bookmarkSide
    val customPathState = rememberTextFieldState(
        initialText = if (bmSide == PaneSide.LEFT) state.left.path else state.right.path
    )
    LaunchedEffect(bmSide) {
        if (bmSide != null) {
            val cur = if (bmSide == PaneSide.LEFT) state.left.path else state.right.path
            customPathState.edit { replace(0, length, cur) }
        }
    }
    GlassDialog(
        backdrop = pageBackdrop,
        show = bmSide != null,
        title = "跳转目录",
        onDismissRequest = { bookmarkSide = null },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassTextField(state = customPathState, label = "路径")
                QUICK_BOOKMARKS.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        pair.forEach { bm ->
                            GlassDialogButton(
                                onClick = {
                                    val s = bmSide ?: return@GlassDialogButton
                                    bookmarkSide = null
                                    viewModel.navigateTo(context, s, bm.path)
                                },
                                modifier = Modifier.weight(1f),
                            ) { Text(bm.label, style = MiuixTheme.textStyles.button) }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GlassDialogButton(onClick = { bookmarkSide = null }, modifier = Modifier.weight(1f)) {
                        Text("取消", style = MiuixTheme.textStyles.button)
                    }
                    GlassDialogButton(
                        onClick = {
                            val s = bmSide ?: return@GlassDialogButton
                            bookmarkSide = null
                            viewModel.navigateTo(context, s, customPathState.text.toString())
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("跳转", style = MiuixTheme.textStyles.button, color = colorScheme.primary) }
                }
            }
        },
    )

    // 9. Sort Dialog
    GlassDialog(
        backdrop = pageBackdrop,
        show = showSortDialog,
        title = "排序",
        onDismissRequest = { showSortDialog = false },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "名称升序" to (FileSortField.NAME to true),
                    "名称降序" to (FileSortField.NAME to false),
                    "时间最新" to (FileSortField.TIME to false),
                    "时间最早" to (FileSortField.TIME to true),
                    "体积最大" to (FileSortField.SIZE to false),
                    "体积最小" to (FileSortField.SIZE to true),
                ).chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        pair.forEach { (label, spec) ->
                            val selected = state.activeState.sortField == spec.first && state.activeState.sortAscending == spec.second
                            GlassDialogButton(
                                onClick = {
                                    viewModel.setSort(spec.first, spec.second)
                                    showSortDialog = false
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = label,
                                    style = MiuixTheme.textStyles.button,
                                    color = if (selected) colorScheme.primary else colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        },
    )

    // 10. Search Dialog
    val searchQueryState = rememberTextFieldState()
    var searchByContent by remember { mutableStateOf(false) }
    GlassDialog(
        backdrop = pageBackdrop,
        show = showSearchDialog,
        title = "搜索",
        onDismissRequest = { showSearchDialog = false },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassTextField(state = searchQueryState, label = "关键词")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GlassDialogButton(onClick = { searchByContent = false }, modifier = Modifier.weight(1f)) {
                        Text(
                            "按文件名",
                            style = MiuixTheme.textStyles.button,
                            color = if (!searchByContent) colorScheme.primary else colorScheme.onSurface,
                        )
                    }
                    GlassDialogButton(onClick = { searchByContent = true }, modifier = Modifier.weight(1f)) {
                        Text(
                            "按内容",
                            style = MiuixTheme.textStyles.button,
                            color = if (searchByContent) colorScheme.primary else colorScheme.onSurface,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GlassDialogButton(onClick = { showSearchDialog = false }, modifier = Modifier.weight(1f)) {
                        Text("取消", style = MiuixTheme.textStyles.button)
                    }
                    GlassDialogButton(
                        onClick = {
                            val q = searchQueryState.text.toString()
                            if (q.isNotBlank()) viewModel.searchInActivePane(q, searchByContent)
                            showSearchDialog = false
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("搜索", style = MiuixTheme.textStyles.button, color = colorScheme.primary) }
                }
            }
        },
    )

    // 11. New File / Folder / Symlink Dialog
    var createMode by remember { mutableIntStateOf(0) }
    val newNameState = rememberTextFieldState()
    val linkTargetState = rememberTextFieldState()
    GlassDialog(
        backdrop = pageBackdrop,
        show = showNewDialog,
        title = "新建",
        onDismissRequest = { showNewDialog = false },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("文件夹", "文件", "软链接").forEachIndexed { idx, label ->
                        GlassDialogButton(onClick = { createMode = idx }, modifier = Modifier.weight(1f)) {
                            Text(
                                label,
                                style = MiuixTheme.textStyles.button,
                                color = if (createMode == idx) colorScheme.primary else colorScheme.onSurface,
                            )
                        }
                    }
                }
                GlassTextField(state = newNameState, label = "名称")
                if (createMode == 2) {
                    GlassTextField(state = linkTargetState, label = "目标路径")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GlassDialogButton(onClick = { showNewDialog = false }, modifier = Modifier.weight(1f)) {
                        Text("取消", style = MiuixTheme.textStyles.button)
                    }
                    GlassDialogButton(
                        onClick = {
                            val n = newNameState.text.toString().trim()
                            if (n.isNotEmpty()) {
                                when (createMode) {
                                    0 -> viewModel.createItem(context, n, isDir = true)
                                    1 -> viewModel.createItem(context, n, isDir = false)
                                    else -> viewModel.createSymlink(context, linkTargetState.text.toString(), n)
                                }
                                newNameState.edit { replace(0, length, "") }
                                linkTargetState.edit { replace(0, length, "") }
                            }
                            showNewDialog = false
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("创建", style = MiuixTheme.textStyles.button, color = colorScheme.primary) }
                }
            }
        },
    )

    // 12. Rename Dialog
    val ren = renameTarget
    val renameField = rememberTextFieldState()
    LaunchedEffect(ren) {
        if (ren != null) renameField.edit { replace(0, length, ren.name) }
    }
    GlassDialog(
        backdrop = pageBackdrop,
        show = ren != null,
        title = "重命名",
        onDismissRequest = { renameTarget = null },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassTextField(state = renameField, label = "新名称")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GlassDialogButton(onClick = { renameTarget = null }, modifier = Modifier.weight(1f)) {
                        Text("取消", style = MiuixTheme.textStyles.button)
                    }
                    GlassDialogButton(
                        onClick = {
                            val t = ren ?: return@GlassDialogButton
                            val n = renameField.text.toString().trim()
                            if (n.isNotEmpty()) viewModel.renamePath(context, t.fullPath, n)
                            renameTarget = null
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("确定", style = MiuixTheme.textStyles.button, color = colorScheme.primary) }
                }
            }
        },
    )

    // 13. Chmod / Chown Dialog
    val chList = chmodTargets
    var modeBits by remember(chList) {
        mutableIntStateOf(chList?.firstOrNull()?.modeOctal?.toIntOrNull(8) ?: 0b110100100)
    }
    val ownerField = rememberTextFieldState()
    LaunchedEffect(chList) {
        val first = chList?.firstOrNull()
        val initial = if (first != null && first.owner.isNotBlank()) "${first.owner}:${first.group}" else ""
        ownerField.edit { replace(0, length, initial) }
    }
    val octalStr = "%04o".format(modeBits and 0xFFF)
    GlassDialog(
        backdrop = pageBackdrop,
        show = chList != null,
        title = "权限 $octalStr",
        onDismissRequest = { chmodTargets = null },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Spacer(Modifier.width(52.dp))
                    Text("R", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary, modifier = Modifier.weight(1f))
                    Text("W", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary, modifier = Modifier.weight(1f))
                    Text("X", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary, modifier = Modifier.weight(1f))
                }
                listOf("所有者" to 6, "用户组" to 3, "其他" to 0).forEach { (label, shift) ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(label, fontSize = 13.sp, color = colorScheme.onSurface, modifier = Modifier.width(52.dp))
                        listOf(4, 2, 1).forEach { bit ->
                            val mask = bit shl shift
                            val isChecked = (modeBits and mask) != 0
                            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                Checkbox(
                                    state = ToggleableState(isChecked),
                                    onClick = {
                                        modeBits = if (!isChecked) modeBits or mask else modeBits and mask.inv()
                                    },
                                )
                            }
                        }
                    }
                }
                GlassTextField(state = ownerField, label = "owner:group")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GlassDialogButton(onClick = { chmodTargets = null }, modifier = Modifier.weight(1f)) {
                        Text("取消", style = MiuixTheme.textStyles.button)
                    }
                    GlassDialogButton(
                        onClick = {
                            val list = chList ?: return@GlassDialogButton
                            viewModel.chmodAndChown(context, list.map { it.fullPath }, octalStr, ownerField.text.toString())
                            chmodTargets = null
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("应用", style = MiuixTheme.textStyles.button, color = colorScheme.primary) }
                }
            }
        },
    )

    // 14. Pack Selection to ZIP Dialog
    val packTargets = packTargetPaths
    val packField = rememberTextFieldState(initialText = "archive.zip")
    GlassDialog(
        backdrop = pageBackdrop,
        show = packTargets != null,
        title = "打包到对侧",
        onDismissRequest = { packTargetPaths = null },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassTextField(state = packField, label = "压缩包名")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GlassDialogButton(onClick = { packTargetPaths = null }, modifier = Modifier.weight(1f)) {
                        Text("取消", style = MiuixTheme.textStyles.button)
                    }
                    GlassDialogButton(
                        onClick = {
                            val list = packTargets ?: return@GlassDialogButton
                            viewModel.packSelectionToZip(context, packField.text.toString(), explicitPaths = list)
                            packTargetPaths = null
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("打包", style = MiuixTheme.textStyles.button, color = colorScheme.primary) }
                }
            }
        },
    )

    // 15. Delete Confirmation Dialog
    val delPaths = showDeleteConfirm
    GlassDialog(
        backdrop = pageBackdrop,
        show = delPaths != null,
        title = "删除 ${delPaths?.size ?: 0} 项",
        onDismissRequest = { showDeleteConfirm = null },
        content = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GlassDialogButton(onClick = { showDeleteConfirm = null }, modifier = Modifier.weight(1f)) {
                    Text("取消", style = MiuixTheme.textStyles.button)
                }
                GlassDialogButton(
                    onClick = {
                        val list = delPaths ?: return@GlassDialogButton
                        viewModel.deletePaths(context, list)
                        showDeleteConfirm = null
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("删除", style = MiuixTheme.textStyles.button, color = Color(0xFFFF453A)) }
            }
        },
    )

    // 16. Hash Dialog
    val hashPair = state.inspectedHashes
    GlassDialog(
        backdrop = pageBackdrop,
        show = hashPair != null,
        title = hashPair?.first ?: "",
        onDismissRequest = { viewModel.clearInspectDialogs() },
        content = {
            if (hashPair != null) {
                val h = hashPair.second
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("大小: ${KacRootFileEngine.formatSize(h.sizeBytes)}", fontSize = 12.sp, color = colorScheme.onSurfaceVariantSummary)
                    Text("MD5: ${h.md5}", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colorScheme.onSurface)
                    Text("SHA-256: ${h.sha256}", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colorScheme.onSurface)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        GlassDialogButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("sha256", h.sha256))
                                Toast.makeText(context, "已复制 SHA-256", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("复制", style = MiuixTheme.textStyles.button) }
                        GlassDialogButton(
                            onClick = { viewModel.clearInspectDialogs() },
                            modifier = Modifier.weight(1f),
                        ) { Text("关闭", style = MiuixTheme.textStyles.button, color = colorScheme.primary) }
                    }
                }
            }
        },
    )

    // 17. Extract Installed App APK Dialog
    val appFilterField = rememberTextFieldState()
    GlassDialog(
        backdrop = pageBackdrop,
        show = showExtractAppDialog,
        title = "提取 APK",
        onDismissRequest = { showExtractAppDialog = false },
        content = {
            val q = appFilterField.text.toString().trim()
            val filtered = remember(state.installedApps, q) {
                if (q.isEmpty()) state.installedApps.take(50)
                else state.installedApps.filter {
                    it.label.contains(q, true) || it.packageName.contains(q, true)
                }.take(50)
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassTextField(state = appFilterField, label = "应用名或包名")
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp)) {
                    items(filtered, key = { it.packageName }) { app ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    viewModel.extractAppApk(context, app.packageName)
                                    showExtractAppDialog = false
                                }
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                        ) {
                            Text(app.label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(app.packageName, fontSize = 11.sp, color = colorScheme.onSurfaceVariantSummary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                GlassDialogButton(onClick = { showExtractAppDialog = false }, modifier = Modifier.fillMaxWidth()) {
                    Text("关闭", style = MiuixTheme.textStyles.button)
                }
            }
        },
    )
}

@Composable
private fun ApkMetaRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.width(64.dp),
        )
        Text(
            text = value,
            fontSize = 12.sp,
            color = colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.DockIconSlot(
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(21.dp),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DualPaneCard(
    side: PaneSide,
    pane: PaneState,
    isActive: Boolean,
    multiSelectMode: Boolean,
    iconFolder: ImageVector,
    iconFile: ImageVector,
    iconDoc: ImageVector,
    iconUndo: ImageVector,
    onActivate: () -> Unit,
    onTapPath: () -> Unit,
    onNavigateUp: () -> Unit,
    onEntryClick: (RootFileEntry) -> Unit,
    onEntryLongClick: (RootFileEntry) -> Unit,
    onQuickToggleSelect: (RootFileEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isUserStorage = pane.path.startsWith("/sdcard") || pane.path.startsWith("/storage")

    Card(
        modifier = modifier
            .pointerInput(side) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    onActivate()
                }
            }
            .kacSkinCard(20.dp),
        cornerRadius = kacSkinCornerRadius(20.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Minimal Path Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onTapPath)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(
                            if (isActive) colorScheme.primary
                            else colorScheme.onSurfaceVariantSummary.copy(alpha = 0.28f)
                        )
                )
                Text(
                    text = pane.displayPath,
                    fontSize = 12.sp,
                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isActive) colorScheme.onSurface else colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (pane.selectedPaths.isNotEmpty()) {
                    Text(
                        text = "${pane.selectedPaths.size}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.primary,
                    )
                }
            }

            HorizontalDivider(color = colorScheme.dividerLine)

            // File List — always spring-overscrollable even when folder has few or zero items
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .scrollEndHaptic()
                        .overScrollVertical()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    overscrollEffect = null,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (pane.path != "/" || pane.inZip || pane.isSearchResult) {
                        item(key = "parent_${side.name}") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = onNavigateUp)
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = iconUndo,
                                    contentDescription = null,
                                    tint = colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "..",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }
                    }

                    items(pane.entries, key = { it.fullPath }) { entry ->
                        val selected = entry.fullPath in pane.selectedPaths
                        var apkThumb by remember(entry.fullPath) { mutableStateOf<ImageBitmap?>(null) }
                        if (!entry.isDirectory && !entry.isZipEntry && entry.ext == "apk") {
                            LaunchedEffect(entry.fullPath) {
                                apkThumb = withContext(Dispatchers.IO) {
                                    KacRootFileEngine.loadApkIcon(context, entry.fullPath)
                                }
                            }
                        }

                        val (iconVec, iconTint) = when {
                            entry.isDirectory -> iconFolder to colorScheme.primary
                            entry.ext == "apk" -> Icons.Rounded.Android to Color(0xFF34C759)
                            entry.ext == "sh" -> Icons.Rounded.Terminal to Color(0xFF3B82F6)
                            entry.isArchive -> Icons.Rounded.FolderZip to Color(0xFFD97706)
                            entry.isImage -> Icons.Rounded.Image to Color(0xFF10B981)
                            entry.isSqliteDb -> Icons.Rounded.Storage to Color(0xFF8B5CF6)
                            entry.isEditableText -> iconDoc to colorScheme.primary.copy(alpha = 0.85f)
                            else -> iconFile to colorScheme.onSurfaceVariantSummary
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent)
                                .combinedClickable(
                                    onClick = { onEntryClick(entry) },
                                    onLongClick = { onEntryLongClick(entry) },
                                )
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            var swiped by remember(entry.fullPath) { mutableStateOf(false) }
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .pointerInput(entry.fullPath) {
                                        detectHorizontalDragGestures(
                                            onDragStart = { swiped = false },
                                            onHorizontalDrag = { _, dragAmount ->
                                                if (!swiped && kotlin.math.abs(dragAmount) > 10f) {
                                                    swiped = true
                                                    onQuickToggleSelect(entry)
                                                }
                                            },
                                        )
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (apkThumb != null) {
                                    Image(
                                        bitmap = apkThumb!!,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(RoundedCornerShape(6.dp)),
                                    )
                                } else {
                                    Icon(
                                        imageVector = iconVec,
                                        contentDescription = null,
                                        tint = iconTint,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.name,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (entry.isDirectory) FontWeight.Medium else FontWeight.Normal,
                                    color = colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val timeStr = remember(entry.mtimeSec) { KacRootFileEngine.formatShortTime(entry.mtimeSec) }
                                val meta = when {
                                    entry.isDirectory && entry.isSymlink -> "→ ${entry.symlinkTarget}"
                                    entry.isDirectory && isUserStorage -> timeStr.ifEmpty { entry.modeOctal }
                                    entry.isDirectory -> "${entry.modeOctal}${if (timeStr.isNotEmpty()) " · $timeStr" else ""}"
                                    isUserStorage -> listOf(timeStr, KacRootFileEngine.formatSize(entry.sizeBytes)).filter { it.isNotEmpty() }.joinToString("  ")
                                    else -> "${KacRootFileEngine.formatSize(entry.sizeBytes)} · ${entry.modeOctal}"
                                }
                                Text(
                                    text = meta,
                                    fontSize = 10.sp,
                                    color = colorScheme.onSurfaceVariantSummary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            if (multiSelectMode || selected) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) colorScheme.primary else colorScheme.onSurfaceVariantSummary.copy(alpha = 0.25f))
                                )
                            }
                        }
                    }
                }

                if (pane.isLoading && pane.entries.isEmpty()) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        size = 24.dp,
                    )
                }
            }
        }
    }
}
