package me.weishu.kernelsu.ui.screen.filebox

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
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
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Undo
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private data class FileBookmark(val label: String, val path: String)

private val QUICK_BOOKMARKS = listOf(
    FileBookmark("Download", "/sdcard/Download"),
    FileBookmark("Telegram", "/sdcard/Download/Telegram"),
    FileBookmark("ADB 目录", "/data/adb"),
    FileBookmark("KSU 模块", "/data/adb/modules"),
    FileBookmark("Keybox 目录", "/data/adb/tricky_store"),
    FileBookmark("临时目录", "/data/local/tmp"),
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
    val iconUndo = remember { MiuixIcons.Symbol.Undo.toImageVector() }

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
            viewModel.previewZipEntry(context, entry) { stagedPath ->
                navigator.push(Route.FileEditor(stagedPath))
            }
            return
        }
        when {
            entry.isImage -> viewModel.openImagePreview(context, entry.fullPath, entry.name)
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
            else -> {
                scope.launch {
                    val (isElf, isLikelyText) = withContext(Dispatchers.IO) {
                        val elf = KacRootFileEngine.isElfBinary(entry.fullPath)
                        val txt = if (elf) false else KacRootFileEngine.peekIsLikelyText(context, entry.fullPath)
                        elf to txt
                    }
                    when {
                        isElf -> scriptTarget = entry
                        isLikelyText -> navigator.push(Route.FileEditor(entry.fullPath))
                        else -> openAsTarget = side to entry
                    }
                }
            }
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
                            text = "刷新双栏",
                            onClick = {
                                dismiss()
                                viewModel.refreshBoth(context)
                            },
                        )
                        GlassPopupItem(
                            text = "搜索文件",
                            onClick = {
                                dismiss()
                                showSearchDialog = true
                            },
                        )
                        GlassPopupItem(
                            text = "排序方式",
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
                            text = "提取应用 APK",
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
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .then(if (topBackdrop != null) Modifier.layerBackdrop(topBackdrop) else Modifier)
                .padding(innerPadding)
                .navigationBarsPadding(),
        ) {
            val isWideScreen = maxWidth >= 600.dp
            val outerHPad = if (isWideScreen) 14.dp else 8.dp
            val leftVisibleEntries = remember(state.left.entries, showHidden) {
                if (showHidden) state.left.entries else state.left.entries.filter { !it.name.startsWith(".") }
            }
            val rightVisibleEntries = remember(state.right.entries, showHidden) {
                if (showHidden) state.right.entries else state.right.entries.filter { !it.name.startsWith(".") }
            }
            val activeVisiblePaths = remember(state.activePane, leftVisibleEntries, rightVisibleEntries) {
                val list = if (state.activePane == PaneSide.LEFT) leftVisibleEntries else rightVisibleEntries
                list.map { it.fullPath }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = outerHPad, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Symmetrical Dual-Pane Container
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    val density = LocalDensity.current
                    val totalW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                    var draggingSplitter by remember { mutableStateOf(false) }

                    Row(modifier = Modifier.fillMaxSize()) {
                        DualPaneCard(
                            side = PaneSide.LEFT,
                            pane = state.left.copy(entries = leftVisibleEntries),
                            isActive = state.activePane == PaneSide.LEFT,
                            multiSelectMode = state.multiSelectMode,
                            iconUndo = iconUndo,
                            onActivate = { viewModel.setActivePane(PaneSide.LEFT) },
                            onTapPath = {
                                viewModel.refreshStorageVolumes()
                                bookmarkSide = PaneSide.LEFT
                            },
                            onNavigateToPath = { targetPath -> viewModel.navigateTo(context, PaneSide.LEFT, targetPath) },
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

                        // Sleek subtle splitter (recovers horizontal space on phones; highlights only when dragged)
                        Box(
                            modifier = Modifier
                                .width(if (isWideScreen) 10.dp else 6.dp)
                                .fillMaxHeight()
                                .pointerInput(totalW) {
                                    detectHorizontalDragGestures(
                                        onDragStart = { draggingSplitter = true },
                                        onDragEnd = { draggingSplitter = false },
                                        onDragCancel = { draggingSplitter = false },
                                    ) { change, dragAmount ->
                                        change.consume()
                                        viewModel.setSplitRatio(state.splitRatio + dragAmount / totalW)
                                    }
                                }
                                .clickable { viewModel.resetSplitRatio() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(if (draggingSplitter) 56.dp else 28.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (draggingSplitter) colorScheme.primary.copy(alpha = 0.65f)
                                        else colorScheme.onSurfaceVariantSummary.copy(alpha = 0.16f)
                                    )
                            )
                        }

                        DualPaneCard(
                            side = PaneSide.RIGHT,
                            pane = state.right.copy(entries = rightVisibleEntries),
                            isActive = state.activePane == PaneSide.RIGHT,
                            multiSelectMode = state.multiSelectMode,
                            iconUndo = iconUndo,
                            onActivate = { viewModel.setActivePane(PaneSide.RIGHT) },
                            onTapPath = {
                                viewModel.refreshStorageVolumes()
                                bookmarkSide = PaneSide.RIGHT
                            },
                            onNavigateToPath = { targetPath -> viewModel.navigateTo(context, PaneSide.RIGHT, targetPath) },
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

                // Strictly Symmetrical 5-Slot Labeled Bottom Dock
                Card(
                    modifier = Modifier.fillMaxWidth().kacSkinCard(22.dp),
                    cornerRadius = kacSkinCornerRadius(22.dp),
                ) {
                    AnimatedContent(
                        targetState = state.multiSelectMode || hasSelection,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "bottomDockMode",
                    ) { selectionActive ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (!selectionActive) {
                                DockActionSlot("书签", KacFileBoxIcons.Bookmark, colorScheme.onSurface) {
                                    viewModel.refreshStorageVolumes()
                                    bookmarkSide = state.activePane
                                }
                                DockActionSlot("新建", KacFileBoxIcons.NewAdd, colorScheme.onSurface) {
                                    showNewDialog = true
                                }
                                DockActionSlot("终端", KacFileBoxIcons.TerminalRun, colorScheme.onSurface) {
                                    navigator.push(Route.Terminal(state.activeState.path))
                                }
                                DockActionSlot("同步", KacFileBoxIcons.SyncDual, colorScheme.onSurface) {
                                    viewModel.syncOppositeToActive(context)
                                }
                                DockActionSlot("多选", KacFileBoxIcons.SelectAll, colorScheme.onSurface) {
                                    viewModel.toggleMultiSelectMode()
                                }
                            } else {
                                val moveIcon = if (state.activePane == PaneSide.LEFT) KacFileBoxIcons.MoveRight else KacFileBoxIcons.MoveLeft
                                DockActionSlot(
                                    label = "复制",
                                    icon = KacFileBoxIcons.Copy,
                                    tint = if (hasSelection) colorScheme.primary else colorScheme.onSurfaceVariantSummary,
                                ) {
                                    if (hasSelection) viewModel.copyOrMove(context, state.activePane, activeSelectedPaths, move = false)
                                }
                                DockActionSlot(
                                    label = "移动",
                                    icon = moveIcon,
                                    tint = if (hasSelection) colorScheme.primary else colorScheme.onSurfaceVariantSummary,
                                ) {
                                    if (hasSelection) viewModel.copyOrMove(context, state.activePane, activeSelectedPaths, move = true)
                                }
                                DockActionSlot("全选", KacFileBoxIcons.SelectAll, colorScheme.onSurface) {
                                    viewModel.selectAllInActivePane(activeVisiblePaths)
                                }
                                DockActionSlot("反选", KacFileBoxIcons.InvertSelect, colorScheme.onSurface) {
                                    viewModel.invertSelectionInActivePane(activeVisiblePaths)
                                }
                                DockActionSlot(
                                    label = if (hasSelection) "删除" else "退出",
                                    icon = if (hasSelection) KacFileBoxIcons.Delete else iconUndo,
                                    tint = if (hasSelection) Color(0xFFE5484D) else colorScheme.onSurface,
                                ) {
                                    if (hasSelection) showDeleteConfirm = activeSelectedPaths
                                    else viewModel.toggleMultiSelectMode()
                                }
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
                                    .background(Color(0xFF28A745).copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(KacFileBoxIcons.ApkPackage, null, tint = Color(0xFF28A745), modifier = Modifier.size(24.dp))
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

    // 5. Symmetrical 3x3 Borderless "打开方式" Sheet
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
                    Triple("浏览包内", KacFileBoxIcons.BrowseZip, false) to {
                        openAsTarget = null
                        viewModel.enterZip(context, side, entry.fullPath)
                    },
                    Triple("十六进制", KacFileBoxIcons.HexView, false) to {
                        openAsTarget = null
                        viewModel.openHexPreview(context, entry.fullPath, entry.name)
                    },
                    Triple("脚本执行", KacFileBoxIcons.TerminalRun, true) to {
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
                    Triple("图片预览", KacFileBoxIcons.ImageFile, false) to {
                        openAsTarget = null
                        viewModel.openImagePreview(context, entry.fullPath, entry.name)
                    },
                    Triple("文件属性", KacFileBoxIcons.InfoProps, false) to {
                        openAsTarget = null
                        viewModel.inspectProperties(entry.fullPath)
                    },
                    Triple("刷入模块", KacFileBoxIcons.FlashBolt, true) to {
                        openAsTarget = null
                        viewModel.prepareReadableFileUri(context, entry.fullPath) { uri ->
                            navigator.push(Route.Flash(FlashIt.FlashModules(listOf(uri))))
                        }
                    },
                )
                val wellRadius = kacSkinCornerRadius(12.dp)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    openChoices.chunked(3).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            row.forEach { (meta, onClick) ->
                                val (label, icon, isAccent) = meta
                                val iconTint = if (isAccent) colorScheme.primary else colorScheme.onSurface.copy(alpha = 0.86f)
                                val wellFill = if (isAccent) {
                                    colorScheme.primary.copy(alpha = 0.11f)
                                } else {
                                    colorScheme.onSurface.copy(alpha = 0.055f)
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(onClick = onClick)
                                        .padding(vertical = 8.dp, horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(wellRadius))
                                            .background(wellFill),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(icon, null, tint = iconTint, modifier = Modifier.size(20.dp))
                                    }
                                    Text(
                                        text = label,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = colorScheme.onSurface.copy(alpha = 0.90f),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                    GlassDialogButton(
                        onClick = { openAsTarget = null },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("取消", style = MiuixTheme.textStyles.button) }
                }
            }
        },
    )

    // 6. Symmetrical 4-Column Borderless Context Sheet (4x2 Folder / 4x3 File / 4x2 Batch / 4x1 ZipEntry)
    val menuPair = contextMenuTarget
    val menuPaneState = menuPair?.let { if (it.first == PaneSide.LEFT) state.left else state.right }
    val menuIsBatch = menuPair != null && menuPaneState != null &&
        menuPaneState.selectedPaths.size > 1 &&
        (menuPair.second.fullPath in menuPaneState.selectedPaths || state.multiSelectMode)
    GlassDialog(
        backdrop = pageBackdrop,
        show = menuPair != null,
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
                val visibleInMenuPane = remember(menuPaneState.entries, showHidden) {
                    val list = if (showHidden) menuPaneState.entries else menuPaneState.entries.filter { !it.name.startsWith(".") }
                    list.map { it.fullPath }
                }

                data class MenuTile(
                    val label: String,
                    val icon: ImageVector,
                    val role: Int, // 0 = neutral, 1 = primary accent, 2 = destructive
                    val onClick: () -> Unit,
                )

                val tiles = buildList {
                    if (entry.isZipEntry) {
                        // 4x1 = 4 balanced slots
                        add(MenuTile("预览", KacFileBoxIcons.OpenAs, 1) {
                            contextMenuTarget = null
                            if (entry.isDirectory) {
                                viewModel.enterZip(context, side, entry.zipContainerPath, entry.zipEntryPath)
                            } else {
                                viewModel.previewZipEntry(context, entry) { stagedPath ->
                                    navigator.push(Route.FileEditor(stagedPath))
                                }
                            }
                        })
                        add(MenuTile("解压对侧", KacFileBoxIcons.Extract, 1) {
                            contextMenuTarget = null
                            viewModel.extractFromZip(context, entry.zipContainerPath, entry.zipEntryPath, oppPath)
                        })
                        add(MenuTile("解压当前", KacFileBoxIcons.Archive, 0) {
                            contextMenuTarget = null
                            viewModel.extractFromZip(context, entry.zipContainerPath, entry.zipEntryPath, menuPaneState.path)
                        })
                        add(MenuTile("复制路径", KacFileBoxIcons.CopyPath, 0) {
                            contextMenuTarget = null
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("path", entry.zipEntryPath))
                            Toast.makeText(context, "已复制包内路径", Toast.LENGTH_SHORT).show()
                        })
                    } else if (menuIsBatch) {
                        // 4x2 = 8 balanced slots
                        add(MenuTile(copyLabel, KacFileBoxIcons.Copy, 1) {
                            contextMenuTarget = null
                            viewModel.copyOrMove(context, side, targetPaths, move = false)
                        })
                        add(MenuTile(moveLabel, moveIcon, 1) {
                            contextMenuTarget = null
                            viewModel.copyOrMove(context, side, targetPaths, move = true)
                        })
                        add(MenuTile("全选", KacFileBoxIcons.SelectAll, 0) {
                            contextMenuTarget = null
                            viewModel.setActivePane(side)
                            viewModel.selectAllInActivePane(visibleInMenuPane)
                        })
                        add(MenuTile("反选", KacFileBoxIcons.InvertSelect, 0) {
                            contextMenuTarget = null
                            viewModel.setActivePane(side)
                            viewModel.invertSelectionInActivePane(visibleInMenuPane)
                        })
                        add(MenuTile("打包压缩", KacFileBoxIcons.Archive, 0) {
                            contextMenuTarget = null
                            packTargetPaths = targetPaths
                        })
                        add(MenuTile("权限修改", KacFileBoxIcons.ShieldPerm, 0) {
                            contextMenuTarget = null
                            chmodTargets = targetEntries
                        })
                        add(MenuTile("复制路径", KacFileBoxIcons.CopyPath, 0) {
                            contextMenuTarget = null
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("path", targetPaths.joinToString("\n")))
                            Toast.makeText(context, "已复制 ${targetPaths.size} 条路径", Toast.LENGTH_SHORT).show()
                        })
                        add(MenuTile("删除", KacFileBoxIcons.Delete, 2) {
                            contextMenuTarget = null
                            showDeleteConfirm = targetPaths
                        })
                    } else if (entry.isDirectory) {
                        // 4x2 = 8 balanced slots for directories
                        add(MenuTile(copyLabel, KacFileBoxIcons.Copy, 1) {
                            contextMenuTarget = null
                            viewModel.copyOrMove(context, side, targetPaths, move = false)
                        })
                        add(MenuTile(moveLabel, moveIcon, 1) {
                            contextMenuTarget = null
                            viewModel.copyOrMove(context, side, targetPaths, move = true)
                        })
                        add(MenuTile("重命名", KacFileBoxIcons.Rename, 0) {
                            contextMenuTarget = null
                            renameTarget = entry
                        })
                        add(MenuTile("权限修改", KacFileBoxIcons.ShieldPerm, 0) {
                            contextMenuTarget = null
                            chmodTargets = targetEntries
                        })
                        add(MenuTile("打包压缩", KacFileBoxIcons.Archive, 0) {
                            contextMenuTarget = null
                            packTargetPaths = targetPaths
                        })
                        add(MenuTile("详细属性", KacFileBoxIcons.InfoProps, 0) {
                            contextMenuTarget = null
                            viewModel.inspectProperties(entry.fullPath)
                        })
                        add(MenuTile("复制路径", KacFileBoxIcons.CopyPath, 0) {
                            contextMenuTarget = null
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("path", entry.fullPath))
                            Toast.makeText(context, "已复制路径", Toast.LENGTH_SHORT).show()
                        })
                        add(MenuTile("删除", KacFileBoxIcons.Delete, 2) {
                            contextMenuTarget = null
                            showDeleteConfirm = targetPaths
                        })
                    } else {
                        // 4x3 = 12 balanced slots for files
                        add(MenuTile(copyLabel, KacFileBoxIcons.Copy, 1) {
                            contextMenuTarget = null
                            viewModel.copyOrMove(context, side, targetPaths, move = false)
                        })
                        add(MenuTile(moveLabel, moveIcon, 1) {
                            contextMenuTarget = null
                            viewModel.copyOrMove(context, side, targetPaths, move = true)
                        })
                        add(MenuTile("打开方式", KacFileBoxIcons.OpenAs, 0) {
                            contextMenuTarget = null
                            openAsTarget = side to entry
                        })
                        add(MenuTile("分享", KacFileBoxIcons.Share, 0) {
                            contextMenuTarget = null
                            viewModel.shareSingleFile(context, entry.fullPath)
                        })
                        add(MenuTile("重命名", KacFileBoxIcons.Rename, 0) {
                            contextMenuTarget = null
                            renameTarget = entry
                        })
                        add(MenuTile("权限修改", KacFileBoxIcons.ShieldPerm, 0) {
                            contextMenuTarget = null
                            chmodTargets = targetEntries
                        })
                        add(MenuTile("详细属性", KacFileBoxIcons.InfoProps, 0) {
                            contextMenuTarget = null
                            viewModel.inspectProperties(entry.fullPath)
                        })
                        add(MenuTile("校验哈希", KacFileBoxIcons.VerifyHash, 0) {
                            contextMenuTarget = null
                            viewModel.computeHash(entry.fullPath, entry.name)
                        })
                        add(MenuTile("打包压缩", KacFileBoxIcons.Archive, 0) {
                            contextMenuTarget = null
                            packTargetPaths = targetPaths
                        })
                        if (entry.isArchive) {
                            add(MenuTile("解压对侧", KacFileBoxIcons.Extract, 1) {
                                contextMenuTarget = null
                                viewModel.extractFromZip(context, entry.fullPath, null, oppPath)
                            })
                        } else {
                            add(MenuTile("编辑文本", KacFileBoxIcons.TextDoc, 0) {
                                contextMenuTarget = null
                                navigator.push(Route.FileEditor(entry.fullPath))
                            })
                        }
                        add(MenuTile("复制路径", KacFileBoxIcons.CopyPath, 0) {
                            contextMenuTarget = null
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("path", entry.fullPath))
                            Toast.makeText(context, "已复制路径", Toast.LENGTH_SHORT).show()
                        })
                        add(MenuTile("删除", KacFileBoxIcons.Delete, 2) {
                            contextMenuTarget = null
                            showDeleteConfirm = targetPaths
                        })
                    }
                }

                val wellRadius = kacSkinCornerRadius(12.dp)
                val dangerColor = Color(0xFFE5484D)
                val headerSubtitle = remember(entry, menuIsBatch, menuPaneState.selectedPaths.size) {
                    if (menuIsBatch) {
                        "当前栏共选中 ${menuPaneState.selectedPaths.size} 项"
                    } else {
                        val t = KacRootFileEngine.formatShortTime(entry.mtimeSec)
                        if (entry.isDirectory) {
                            listOf("文件夹", entry.modeOctal, t).filter { it.isNotBlank() }.joinToString(" · ")
                        } else {
                            listOf(KacRootFileEngine.formatSize(entry.sizeBytes), entry.modeOctal, t).filter { it.isNotBlank() }.joinToString(" · ")
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Rich File Identity Header (replaces bare floating title)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp),
                    ) {
                        EntryVisualBadge(
                            entry = entry,
                            boxSize = 38.dp,
                            iconSize = 19.dp,
                            cornerRadius = 10.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (menuIsBatch) "已选 ${menuPaneState.selectedPaths.size} 项" else entry.name,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = headerSubtitle,
                                fontSize = 11.5.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    HorizontalDivider(color = colorScheme.dividerLine)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        tiles.chunked(4).forEach { rowTiles ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                rowTiles.forEach { tile ->
                                    val iconTint = when (tile.role) {
                                        1 -> colorScheme.primary
                                        2 -> dangerColor
                                        else -> colorScheme.onSurface.copy(alpha = 0.86f)
                                    }
                                    val wellFill = when (tile.role) {
                                        1 -> colorScheme.primary.copy(alpha = 0.11f)
                                        2 -> dangerColor.copy(alpha = 0.10f)
                                        else -> colorScheme.onSurface.copy(alpha = 0.055f)
                                    }
                                    val tileInteraction = remember { MutableInteractionSource() }
                                    val tilePressed by tileInteraction.collectIsPressedAsState()
                                    val tileScale by animateFloatAsState(
                                        targetValue = if (tilePressed) 0.94f else 1f,
                                        animationSpec = spring(stiffness = 700f, dampingRatio = Spring.DampingRatioNoBouncy),
                                        label = "tilePressScale",
                                    )
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .graphicsLayer {
                                                scaleX = tileScale
                                                scaleY = tileScale
                                            }
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable(
                                                interactionSource = tileInteraction,
                                                indication = null,
                                                onClick = tile.onClick,
                                            )
                                            .padding(vertical = 8.dp, horizontal = 2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(wellRadius))
                                                .background(wellFill),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = tile.icon,
                                                contentDescription = null,
                                                tint = iconTint,
                                                modifier = Modifier.size(19.dp),
                                            )
                                        }
                                        Text(
                                            text = tile.label,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = if (tile.role == 2) dangerColor else colorScheme.onSurface.copy(alpha = 0.90f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                repeat(4 - rowTiles.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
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

    // 8. Storage Volumes & Bookmarks Jump Sheet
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
        title = "存储与书签",
        onDismissRequest = { bookmarkSide = null },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (state.storageVolumes.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        state.storageVolumes.forEach { vol ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(colorScheme.onSurface.copy(alpha = 0.05f))
                                    .clickable {
                                        val s = bmSide ?: return@clickable
                                        bookmarkSide = null
                                        viewModel.navigateTo(context, s, vol.path)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = vol.label,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "${KacRootFileEngine.formatSize(vol.usedBytes)} / ${KacRootFileEngine.formatSize(vol.totalBytes)}",
                                        fontSize = 11.sp,
                                        color = colorScheme.onSurfaceVariantSummary,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.5.dp)
                                        .clip(CircleShape)
                                        .background(colorScheme.onSurface.copy(alpha = 0.10f)),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(vol.usedFraction)
                                            .fillMaxHeight()
                                            .clip(CircleShape)
                                            .background(colorScheme.primary),
                                    )
                                }
                            }
                        }
                    }
                }

                QUICK_BOOKMARKS.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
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

                GlassTextField(state = customPathState, label = "输入路径")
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
                    ) { Text("前往", style = MiuixTheme.textStyles.button, color = colorScheme.primary) }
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

    // 18. Built-in Pinch-to-Zoom Image Previewer
    val imgInfo = state.inspectedImage
    GlassDialog(
        backdrop = pageBackdrop,
        show = imgInfo != null,
        title = imgInfo?.name ?: "",
        onDismissRequest = { viewModel.clearInspectDialogs() },
        content = {
            if (imgInfo != null) {
                var zoom by remember(imgInfo.fullPath) { mutableFloatStateOf(1f) }
                var pan by remember(imgInfo.fullPath) { mutableStateOf(Offset.Zero) }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(270.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colorScheme.onSurface.copy(alpha = 0.05f))
                            .clipToBounds()
                            .pointerInput(imgInfo.fullPath) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (zoom > 1.05f) {
                                            zoom = 1f
                                            pan = Offset.Zero
                                        } else {
                                            zoom = 2.4f
                                        }
                                    }
                                )
                            }
                            .pointerInput(imgInfo.fullPath) {
                                detectTransformGestures { _, panChange, zoomChange, _ ->
                                    val nextZ = (zoom * zoomChange).coerceIn(1f, 5f)
                                    zoom = nextZ
                                    pan = if (nextZ <= 1.01f) Offset.Zero else pan + panChange
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            bitmap = imgInfo.bitmap,
                            contentDescription = imgInfo.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = zoom
                                    scaleY = zoom
                                    translationX = pan.x
                                    translationY = pan.y
                                },
                        )
                    }
                    Text(
                        text = "${imgInfo.width} × ${imgInfo.height} · ${KacRootFileEngine.formatSize(imgInfo.sizeBytes)}",
                        fontSize = 12.sp,
                        color = colorScheme.onSurfaceVariantSummary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GlassDialogButton(
                            onClick = {
                                val p = imgInfo.fullPath
                                viewModel.clearInspectDialogs()
                                viewModel.inspectProperties(p)
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("属性", style = MiuixTheme.textStyles.button) }
                        GlassDialogButton(
                            onClick = {
                                val p = imgInfo.fullPath
                                viewModel.clearInspectDialogs()
                                viewModel.shareSingleFile(context, p)
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("分享", style = MiuixTheme.textStyles.button) }
                        GlassDialogButton(
                            onClick = { viewModel.clearInspectDialogs() },
                            modifier = Modifier.weight(1f),
                        ) { Text("关闭", style = MiuixTheme.textStyles.button, color = colorScheme.primary) }
                    }
                }
            }
        },
    )

    // 19. Root Properties & SELinux Context Inspector
    val propInfo = state.inspectedProperties
    GlassDialog(
        backdrop = pageBackdrop,
        show = propInfo != null,
        title = propInfo?.name ?: "",
        onDismissRequest = { viewModel.clearInspectDialogs() },
        content = {
            if (propInfo != null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ApkMetaRow("路径", propInfo.fullPath)
                        ApkMetaRow(
                            "大小",
                            if (propInfo.isComputingSize) "计算中…"
                            else "${KacRootFileEngine.formatSize(propInfo.sizeBytes)} (${propInfo.sizeBytes} B)"
                        )
                        if (propInfo.itemSummary.isNotBlank()) {
                            ApkMetaRow("包含", propInfo.itemSummary)
                        }
                        if (propInfo.symlinkTarget.isNotBlank()) {
                            ApkMetaRow("指向", propInfo.symlinkTarget)
                        }
                        ApkMetaRow("权限", "${propInfo.modeSymbolic} (${propInfo.modeOctal})")
                        ApkMetaRow("属主", propInfo.ownerGroup)
                        ApkMetaRow("SELinux", propInfo.selinuxContext)
                        ApkMetaRow("修改时间", propInfo.modifiedTime)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GlassDialogButton(
                            onClick = {
                                val summary = buildString {
                                    appendLine("路径: ${propInfo.fullPath}")
                                    appendLine("大小: ${KacRootFileEngine.formatSize(propInfo.sizeBytes)} (${propInfo.sizeBytes} B)")
                                    appendLine("权限: ${propInfo.modeSymbolic} (${propInfo.modeOctal})")
                                    appendLine("属主: ${propInfo.ownerGroup}")
                                    append("SELinux: ${propInfo.selinuxContext}")
                                }
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("props", summary))
                                Toast.makeText(context, "已复制属性", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("复制", style = MiuixTheme.textStyles.button) }
                        GlassDialogButton(
                            onClick = {
                                val synthetic = RootFileEntry(
                                    name = propInfo.name,
                                    fullPath = propInfo.fullPath,
                                    isDirectory = propInfo.isDirectory,
                                    modeOctal = propInfo.modeOctal.takeIf { it.all(Char::isDigit) } ?: "0644",
                                    owner = propInfo.ownerGroup.substringBefore(':'),
                                    group = propInfo.ownerGroup.substringAfter(':', "").substringBefore(' '),
                                )
                                viewModel.clearInspectDialogs()
                                chmodTargets = listOf(synthetic)
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("权限", style = MiuixTheme.textStyles.button) }
                        GlassDialogButton(
                            onClick = { viewModel.clearInspectDialogs() },
                            modifier = Modifier.weight(1f),
                        ) { Text("关闭", style = MiuixTheme.textStyles.button, color = colorScheme.primary) }
                    }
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
private fun androidx.compose.foundation.layout.RowScope.DockActionSlot(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(stiffness = 700f, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "dockPressScale",
    )
    Column(
        modifier = Modifier
            .weight(1f)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(19.5.dp),
        )
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = tint.copy(alpha = 0.88f),
            maxLines = 1,
        )
    }
}

@Composable
private fun EntryVisualBadge(
    entry: RootFileEntry,
    boxSize: androidx.compose.ui.unit.Dp = 30.dp,
    iconSize: androidx.compose.ui.unit.Dp = 16.5.dp,
    cornerRadius: androidx.compose.ui.unit.Dp = 8.dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var thumb by remember(entry.fullPath) { mutableStateOf<ImageBitmap?>(null) }
    if (!entry.isDirectory && !entry.isZipEntry && (entry.ext == "apk" || entry.isImage)) {
        LaunchedEffect(entry.fullPath) {
            thumb = withContext(Dispatchers.IO) {
                if (entry.ext == "apk") KacRootFileEngine.loadApkIcon(context, entry.fullPath)
                else KacRootFileEngine.loadImageThumbnail(context, entry.fullPath)
            }
        }
    }

    val (glyph, glyphTint, fillTint) = when {
        entry.isDirectory -> Triple(
            KacFileBoxIcons.Folder,
            colorScheme.primary,
            colorScheme.primary.copy(alpha = 0.13f),
        )
        entry.ext == "apk" -> Triple(
            KacFileBoxIcons.ApkPackage,
            Color(0xFF28A745),
            Color(0xFF28A745).copy(alpha = 0.13f),
        )
        entry.isImage -> Triple(
            KacFileBoxIcons.ImageFile,
            Color(0xFF0D9488),
            Color(0xFF0D9488).copy(alpha = 0.13f),
        )
        entry.ext == "sh" -> Triple(
            KacFileBoxIcons.TerminalRun,
            Color(0xFF2563EB),
            Color(0xFF2563EB).copy(alpha = 0.13f),
        )
        entry.isArchive -> Triple(
            KacFileBoxIcons.Archive,
            Color(0xFFD97706),
            Color(0xFFD97706).copy(alpha = 0.13f),
        )
        entry.isSqliteDb -> Triple(
            KacFileBoxIcons.Database,
            Color(0xFF7C3AED),
            Color(0xFF7C3AED).copy(alpha = 0.13f),
        )
        entry.isCodeOrConfig -> Triple(
            KacFileBoxIcons.CodeDoc,
            colorScheme.primary,
            colorScheme.primary.copy(alpha = 0.105f),
        )
        entry.isEditableText -> Triple(
            KacFileBoxIcons.TextDoc,
            colorScheme.onSurface.copy(alpha = 0.80f),
            colorScheme.onSurface.copy(alpha = 0.065f),
        )
        else -> Triple(
            KacFileBoxIcons.HexView,
            colorScheme.onSurfaceVariantSummary,
            colorScheme.onSurface.copy(alpha = 0.055f),
        )
    }

    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier.size(boxSize),
        contentAlignment = Alignment.Center,
    ) {
        if (thumb != null) {
            Image(
                bitmap = thumb!!,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(fillTint),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = glyph,
                    contentDescription = null,
                    tint = glyphTint,
                    modifier = Modifier.size(iconSize),
                )
            }
        }
        if (entry.isSymlink) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "↗",
                    fontSize = 7.5.sp,
                    lineHeight = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.primary,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DualPaneCard(
    side: PaneSide,
    pane: PaneState,
    isActive: Boolean,
    multiSelectMode: Boolean,
    iconUndo: ImageVector,
    onActivate: () -> Unit,
    onTapPath: () -> Unit,
    onNavigateToPath: (String) -> Unit,
    onNavigateUp: () -> Unit,
    onEntryClick: (RootFileEntry) -> Unit,
    onEntryLongClick: (RootFileEntry) -> Unit,
    onQuickToggleSelect: (RootFileEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isUserStorage = pane.path.startsWith("/sdcard") || pane.path.startsWith("/storage")
    val crumbScroll = rememberScrollState()
    LaunchedEffect(pane.displayPath) {
        crumbScroll.scrollTo(crumbScroll.maxValue)
    }

    // Build clickable breadcrumb segments: [("/", "/"), ("data", "/data"), ("adb", "/data/adb"), ...]
    val breadcrumbs: List<Pair<String, String?>> = remember(pane.path, pane.inZip, pane.displayPath, pane.isSearchResult, pane.searchQuery) {
        when {
            pane.isSearchResult -> listOf("搜索: ${pane.searchQuery}" to (null as String?))
            pane.inZip -> listOf(pane.displayPath to (null as String?))
            else -> {
                val parts = pane.path.split('/').filter { it.isNotEmpty() }
                buildList<Pair<String, String?>> {
                    add("/" to "/")
                    var cur = ""
                    for (p in parts) {
                        cur = "$cur/$p"
                        add(p to cur)
                    }
                }
            }
        }
    }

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
            // Interactive Active-Tinted Breadcrumb Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (isActive) colorScheme.primary.copy(alpha = 0.085f)
                        else Color.Transparent
                    )
                    .padding(horizontal = 10.dp, vertical = 8.5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (isActive) colorScheme.primary.copy(alpha = 0.16f)
                            else colorScheme.onSurface.copy(alpha = 0.06f)
                        )
                        .clickable(onClick = onTapPath),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = KacFileBoxIcons.Folder,
                        contentDescription = "存储与书签",
                        tint = if (isActive) colorScheme.primary else colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.size(12.dp),
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(crumbScroll),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    breadcrumbs.forEachIndexed { idx, (segLabel, segPath) ->
                        val isLast = idx == breadcrumbs.lastIndex
                        if (idx > 0 && !(idx == 1 && breadcrumbs[0].first == "/")) {
                            Text(
                                text = "›",
                                fontSize = 11.sp,
                                color = colorScheme.onSurfaceVariantSummary.copy(alpha = 0.45f),
                                modifier = Modifier.padding(horizontal = 2.dp),
                            )
                        }
                        Text(
                            text = if (idx == 0 && breadcrumbs.size > 1) "/" else segLabel,
                            fontSize = 12.sp,
                            fontWeight = if (isLast && isActive) FontWeight.SemiBold else FontWeight.Normal,
                            color = when {
                                isLast && isActive -> colorScheme.onSurface
                                isActive -> colorScheme.onSurfaceVariantSummary
                                else -> colorScheme.onSurfaceVariantSummary.copy(alpha = 0.72f)
                            },
                            maxLines = 1,
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .clickable {
                                    if (isLast || segPath == null) onTapPath()
                                    else onNavigateToPath(segPath)
                                }
                                .padding(horizontal = 2.dp, vertical = 1.dp),
                        )
                    }
                }

                val selCount = pane.selectedPaths.size
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (selCount > 0) colorScheme.primary.copy(alpha = 0.16f)
                            else colorScheme.onSurface.copy(alpha = 0.055f)
                        )
                        .padding(horizontal = 6.dp, vertical = 1.5.dp),
                ) {
                    Text(
                        text = if (selCount > 0) "$selCount/${pane.entries.size}" else "${pane.entries.size}",
                        fontSize = 10.sp,
                        fontWeight = if (selCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selCount > 0) colorScheme.primary else colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                    )
                }
            }

            HorizontalDivider(color = colorScheme.dividerLine.copy(alpha = 0.65f))

            // File List — spring-overscrollable even when folder has few or zero items
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .scrollEndHaptic()
                        .overScrollVertical()
                        .padding(horizontal = 5.dp, vertical = 4.dp),
                    overscrollEffect = null,
                    verticalArrangement = Arrangement.spacedBy(1.5.dp),
                ) {
                    if (pane.path != "/" || pane.inZip || pane.isSearchResult) {
                        item(key = "parent_${side.name}") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(11.dp))
                                    .clickable(onClick = onNavigateUp)
                                    .padding(horizontal = 7.dp, vertical = 6.5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colorScheme.onSurface.copy(alpha = 0.055f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = iconUndo,
                                        contentDescription = null,
                                        tint = colorScheme.onSurfaceVariantSummary,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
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
                        var swiped by remember(entry.fullPath) { mutableStateOf(false) }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (selected) colorScheme.primary.copy(alpha = 0.13f) else Color.Transparent)
                                .combinedClickable(
                                    onClick = { onEntryClick(entry) },
                                    onLongClick = { onEntryLongClick(entry) },
                                )
                                .padding(horizontal = 7.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            EntryVisualBadge(
                                entry = entry,
                                modifier = Modifier.pointerInput(entry.fullPath) {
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
                            )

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
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) colorScheme.primary
                                            else colorScheme.onSurface.copy(alpha = 0.08f)
                                        )
                                        .clickable { onQuickToggleSelect(entry) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Text(
                                            text = "✓",
                                            fontSize = 10.sp,
                                            lineHeight = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (pane.isLoading && pane.entries.isEmpty()) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        size = 24.dp,
                    )
                } else if (!pane.isLoading && pane.entries.isEmpty()) {
                    Text(
                        text = if (pane.isSearchResult) "无匹配项" else "空目录",
                        fontSize = 12.sp,
                        color = colorScheme.onSurfaceVariantSummary.copy(alpha = 0.55f),
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
        }
    }
}
