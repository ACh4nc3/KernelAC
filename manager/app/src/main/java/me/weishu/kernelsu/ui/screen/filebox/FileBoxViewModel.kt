package me.weishu.kernelsu.ui.screen.filebox

import android.content.Context
import android.content.pm.ApplicationInfo
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.weishu.kernelsu.ui.util.ApkInspectInfo
import me.weishu.kernelsu.ui.util.FileHashInfo
import me.weishu.kernelsu.ui.util.FilePropertiesInfo
import me.weishu.kernelsu.ui.util.FileSortField
import me.weishu.kernelsu.ui.util.ImagePreviewInfo
import me.weishu.kernelsu.ui.util.KacRootFileEngine
import me.weishu.kernelsu.ui.util.KacSuiteManager
import me.weishu.kernelsu.ui.util.KsuModuleZipInfo
import me.weishu.kernelsu.ui.util.RootFileEntry
import me.weishu.kernelsu.ui.util.StorageVolumeStat
import java.io.File
import java.util.concurrent.ConcurrentHashMap

enum class PaneSide { LEFT, RIGHT }

@Immutable
data class PaneState(
    val path: String = "/sdcard",
    val zipContainerPath: String? = null,
    val zipInnerDir: String = "",
    val entries: List<RootFileEntry> = emptyList(),
    val isLoading: Boolean = false,
    val sortField: FileSortField = FileSortField.NAME,
    val sortAscending: Boolean = true,
    val selectedPaths: Set<String> = emptySet(),
    val searchQuery: String = "",
    val searchContent: Boolean = false,
    val isSearchResult: Boolean = false,
) {
    val inZip: Boolean get() = !zipContainerPath.isNullOrEmpty()
    val displayPath: String
        get() = if (inZip) {
            val base = zipContainerPath!!.substringAfterLast('/')
            if (zipInnerDir.isEmpty()) "$base/" else "$base/$zipInnerDir"
        } else {
            path
        }
}

@Immutable
data class InstalledAppLite(
    val label: String,
    val packageName: String,
    val isSystem: Boolean,
)

@Immutable
data class FileBoxUiState(
    val activePane: PaneSide = PaneSide.LEFT,
    val left: PaneState = PaneState(path = "/sdcard"),
    val right: PaneState = PaneState(path = "/data/adb/modules"),
    val splitRatio: Float = 0.5f,
    val multiSelectMode: Boolean = false,
    val isBusy: Boolean = false,
    val toastMessage: String? = null,
    val inspectedApk: ApkInspectInfo? = null,
    val inspectedModuleZip: KsuModuleZipInfo? = null,
    val inspectedHashes: Pair<String, FileHashInfo>? = null,
    val inspectedProperties: FilePropertiesInfo? = null,
    val inspectedImage: ImagePreviewInfo? = null,
    val hexPreview: Pair<String, String>? = null,
    val installedApps: List<InstalledAppLite> = emptyList(),
    val storageVolumes: List<StorageVolumeStat> = emptyList(),
) {
    val activeState: PaneState get() = if (activePane == PaneSide.LEFT) left else right
    val oppositePane: PaneSide get() = if (activePane == PaneSide.LEFT) PaneSide.RIGHT else PaneSide.LEFT
    val oppositeState: PaneState get() = if (activePane == PaneSide.LEFT) right else left
}

class FileBoxViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(FileBoxUiState())
    val uiState: StateFlow<FileBoxUiState> = _uiState.asStateFlow()

    // Instant in-memory directory cache so entering/backing up renders in 0ms
    private val dirCache = ConcurrentHashMap<String, List<RootFileEntry>>()
    private var leftLoadJob: Job? = null
    private var rightLoadJob: Job? = null
    private var dirStatsJob: Job? = null

    fun initIfNeeded(context: Context) {
        if (_uiState.value.left.entries.isEmpty() && !_uiState.value.left.isLoading) {
            refreshPane(context, PaneSide.LEFT)
            refreshPane(context, PaneSide.RIGHT)
            refreshStorageVolumes()
        }
    }

    fun refreshStorageVolumes() {
        viewModelScope.launch {
            val vols = withContext(Dispatchers.IO) { KacRootFileEngine.queryStorageVolumes() }
            _uiState.update { it.copy(storageVolumes = vols) }
        }
    }

    fun setActivePane(side: PaneSide) {
        _uiState.update { it.copy(activePane = side) }
    }

    fun setSplitRatio(ratio: Float) {
        _uiState.update { it.copy(splitRatio = ratio.coerceIn(0.28f, 0.72f)) }
    }

    fun resetSplitRatio() {
        _uiState.update { it.copy(splitRatio = 0.5f) }
    }

    fun toggleMultiSelectMode() {
        _uiState.update { state ->
            val next = !state.multiSelectMode
            state.copy(
                multiSelectMode = next,
                left = if (!next) state.left.copy(selectedPaths = emptySet()) else state.left,
                right = if (!next) state.right.copy(selectedPaths = emptySet()) else state.right,
            )
        }
    }

    fun toggleSelection(side: PaneSide, fullPath: String) {
        _uiState.update { state ->
            val pane = if (side == PaneSide.LEFT) state.left else state.right
            val nextSel = if (fullPath in pane.selectedPaths) pane.selectedPaths - fullPath else pane.selectedPaths + fullPath
            val updated = pane.copy(selectedPaths = nextSel)
            val anySelected = nextSel.isNotEmpty() || (if (side == PaneSide.LEFT) state.right.selectedPaths else state.left.selectedPaths).isNotEmpty()
            state.copy(
                activePane = side,
                multiSelectMode = state.multiSelectMode || anySelected,
                left = if (side == PaneSide.LEFT) updated else state.left,
                right = if (side == PaneSide.RIGHT) updated else state.right,
            )
        }
    }

    fun selectAllInActivePane(visiblePaths: List<String>) {
        if (visiblePaths.isEmpty()) return
        _uiState.update { state ->
            val side = state.activePane
            val pane = state.activeState
            val allSelected = visiblePaths.all { it in pane.selectedPaths }
            val nextSel = if (allSelected) emptySet() else visiblePaths.toSet()
            val updated = pane.copy(selectedPaths = nextSel)
            state.copy(
                multiSelectMode = nextSel.isNotEmpty() || state.oppositeState.selectedPaths.isNotEmpty(),
                left = if (side == PaneSide.LEFT) updated else state.left,
                right = if (side == PaneSide.RIGHT) updated else state.right,
            )
        }
    }

    fun invertSelectionInActivePane(visiblePaths: List<String>) {
        if (visiblePaths.isEmpty()) return
        _uiState.update { state ->
            val side = state.activePane
            val pane = state.activeState
            val nextSel = visiblePaths.filterNot { it in pane.selectedPaths }.toSet()
            val updated = pane.copy(selectedPaths = nextSel)
            state.copy(
                multiSelectMode = nextSel.isNotEmpty() || state.oppositeState.selectedPaths.isNotEmpty(),
                left = if (side == PaneSide.LEFT) updated else state.left,
                right = if (side == PaneSide.RIGHT) updated else state.right,
            )
        }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun clearInspectDialogs() {
        dirStatsJob?.cancel()
        dirStatsJob = null
        _uiState.update {
            it.copy(
                inspectedApk = null,
                inspectedModuleZip = null,
                inspectedHashes = null,
                inspectedProperties = null,
                inspectedImage = null,
                hexPreview = null,
            )
        }
    }

    fun navigateTo(context: Context, side: PaneSide, path: String) {
        val norm = KacRootFileEngine.normalizePath(path)
        val pane = if (side == PaneSide.LEFT) _uiState.value.left else _uiState.value.right
        val cached = dirCache[norm]?.let { KacRootFileEngine.sortEntries(it, pane.sortField, pane.sortAscending) }
        updatePane(side) {
            it.copy(
                path = norm,
                zipContainerPath = null,
                zipInnerDir = "",
                selectedPaths = emptySet(),
                isSearchResult = false,
                searchQuery = "",
                entries = cached ?: it.entries,
                isLoading = cached == null,
            )
        }
        _uiState.update { it.copy(activePane = side) }
        refreshPane(context, side, silent = cached != null)
    }

    fun enterZip(context: Context, side: PaneSide, zipPath: String, innerDir: String = "") {
        updatePane(side) {
            it.copy(
                zipContainerPath = zipPath,
                zipInnerDir = innerDir.trim('/'),
                selectedPaths = emptySet(),
                isSearchResult = false,
                isLoading = true,
            )
        }
        _uiState.update { it.copy(activePane = side) }
        refreshPane(context, side, silent = false)
    }

    fun navigateUp(context: Context, side: PaneSide): Boolean {
        val pane = if (side == PaneSide.LEFT) _uiState.value.left else _uiState.value.right
        if (pane.isSearchResult) {
            updatePane(side) { it.copy(isSearchResult = false, searchQuery = "") }
            refreshPane(context, side)
            return true
        }
        if (pane.inZip) {
            val inner = pane.zipInnerDir.trim('/')
            if (inner.isEmpty()) {
                val cached = dirCache[pane.path]?.let { KacRootFileEngine.sortEntries(it, pane.sortField, pane.sortAscending) }
                updatePane(side) {
                    it.copy(
                        zipContainerPath = null,
                        zipInnerDir = "",
                        selectedPaths = emptySet(),
                        entries = cached ?: it.entries,
                    )
                }
                refreshPane(context, side, silent = cached != null)
            } else {
                val parentInner = inner.substringBeforeLast('/', "")
                updatePane(side) { it.copy(zipInnerDir = parentInner, selectedPaths = emptySet()) }
                refreshPane(context, side)
            }
            return true
        }
        val parent = KacRootFileEngine.parentPath(pane.path)
        if (parent == pane.path) return false
        navigateTo(context, side, parent)
        return true
    }

    fun syncOppositeToActive(context: Context) {
        val state = _uiState.value
        val src = state.activeState
        if (src.inZip) {
            enterZip(context, state.oppositePane, src.zipContainerPath!!, src.zipInnerDir)
        } else {
            navigateTo(context, state.oppositePane, src.path)
        }
        _uiState.update { it.copy(activePane = state.activePane, toastMessage = "已同步") }
    }

    fun setSort(field: FileSortField, ascending: Boolean) {
        val side = _uiState.value.activePane
        updatePane(side) {
            it.copy(
                sortField = field,
                sortAscending = ascending,
                entries = KacRootFileEngine.sortEntries(it.entries, field, ascending),
            )
        }
    }

    fun searchInActivePane(query: String, searchContent: Boolean) {
        val side = _uiState.value.activePane
        val pane = _uiState.value.activeState
        if (pane.inZip) return
        val q = query.trim()
        if (q.isEmpty()) return
        updatePane(side) { it.copy(isLoading = true, searchQuery = q, searchContent = searchContent, isSearchResult = true) }
        val job = viewModelScope.launch {
            val hits = withContext(Dispatchers.IO) {
                KacRootFileEngine.searchInDir(pane.path, q, searchContent)
            }
            updatePane(side) { it.copy(isLoading = false, entries = hits) }
        }
        setPaneJob(side, job)
    }

    fun refreshBoth(context: Context) {
        dirCache.remove(_uiState.value.left.path)
        dirCache.remove(_uiState.value.right.path)
        refreshPane(context, PaneSide.LEFT)
        refreshPane(context, PaneSide.RIGHT)
    }

    fun refreshPane(context: Context, side: PaneSide, silent: Boolean = false) {
        val pane = if (side == PaneSide.LEFT) _uiState.value.left else _uiState.value.right
        val reqPath = pane.path
        val reqZip = pane.zipContainerPath
        val reqInner = pane.zipInnerDir
        if (!silent) {
            updatePane(side) { it.copy(isLoading = true) }
        }
        val job = viewModelScope.launch {
            val list = withContext(Dispatchers.IO) {
                if (!reqZip.isNullOrEmpty()) {
                    KacRootFileEngine.listZipEntries(context, reqZip, reqInner)
                } else {
                    val fresh = KacRootFileEngine.listDir(reqPath, pane.sortField, pane.sortAscending)
                    if (dirCache.size > 40) dirCache.clear()
                    dirCache[reqPath] = fresh
                    fresh
                }
            }
            // Ignore stale result if pane navigated away meanwhile
            val nowPane = if (side == PaneSide.LEFT) _uiState.value.left else _uiState.value.right
            if (nowPane.path == reqPath && nowPane.zipContainerPath == reqZip && nowPane.zipInnerDir == reqInner) {
                updatePane(side) { it.copy(isLoading = false, entries = list) }
            }
        }
        setPaneJob(side, job)
    }

    private fun setPaneJob(side: PaneSide, job: Job) {
        if (side == PaneSide.LEFT) {
            leftLoadJob?.cancel()
            leftLoadJob = job
        } else {
            rightLoadJob?.cancel()
            rightLoadJob = job
        }
    }

    /**
     * Smart MT-style ZIP tap:
     * - If archive contains module.prop -> show KSU Module Card ([浏览包内] | [刷入模块])
     * - Otherwise -> enter ZIP directly as virtual folder in 1 tap!
     */
    fun onZipTap(context: Context, side: PaneSide, entry: RootFileEntry) {
        viewModelScope.launch {
            val modInfo = withContext(Dispatchers.IO) {
                KacRootFileEngine.readKsuModuleZipInfo(context, entry.fullPath)
            }
            if (modInfo != null) {
                _uiState.update { it.copy(inspectedModuleZip = modInfo) }
            } else {
                enterZip(context, side, entry.fullPath)
            }
        }
    }

    fun copyOrMove(context: Context, srcSide: PaneSide, paths: List<String>, move: Boolean) {
        if (paths.isEmpty()) return
        val dstPane = if (srcSide == PaneSide.LEFT) _uiState.value.right else _uiState.value.left
        if (dstPane.inZip) {
            _uiState.update { it.copy(toastMessage = "目标为压缩包") }
            return
        }
        val dstDir = dstPane.path
        val okMsg = if (paths.size > 1) {
            if (move) "已移动 ${paths.size} 项" else "已复制 ${paths.size} 项"
        } else {
            if (move) "已移动" else "已复制"
        }
        runAction(context, okMsg, if (move) "移动失败" else "复制失败") {
            if (move) KacRootFileEngine.movePaths(paths, dstDir)
            else KacRootFileEngine.copyPaths(paths, dstDir)
        }
    }

    fun extractFromZip(context: Context, zipPath: String, singleEntry: String?, destDir: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = withContext(Dispatchers.IO) {
                KacRootFileEngine.extractZipToDir(context, zipPath, destDir, singleEntry)
            }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    toastMessage = res.fold(
                        onSuccess = { n -> "已解压 $n 项" },
                        onFailure = { e -> e.message ?: "解压失败" }
                    )
                )
            }
            refreshBoth(context)
        }
    }

    fun packSelectionToZip(context: Context, zipName: String, explicitPaths: List<String>? = null) {
        val state = _uiState.value
        val src = state.activeState
        val dst = state.oppositeState
        val selected = explicitPaths ?: src.selectedPaths.toList()
        if (selected.isEmpty() || src.inZip || dst.inZip) return
        val cleanName = zipName.trim().let { if (it.endsWith(".zip", true)) it else "$it.zip" }
        val dstPath = if (dst.path == "/") "/$cleanName" else "${dst.path}/$cleanName"
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = withContext(Dispatchers.IO) {
                KacRootFileEngine.packToZip(context, selected, dstPath)
            }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    multiSelectMode = false,
                    left = it.left.copy(selectedPaths = emptySet()),
                    right = it.right.copy(selectedPaths = emptySet()),
                    toastMessage = res.fold(
                        onSuccess = { n -> "已打包 $n 项" },
                        onFailure = { e -> e.message ?: "打包失败" }
                    )
                )
            }
            refreshBoth(context)
        }
    }

    fun deletePaths(context: Context, paths: List<String>) {
        runAction(context, "已删除", "删除失败") {
            KacRootFileEngine.deletePaths(paths)
        }
    }

    fun renamePath(context: Context, fullPath: String, newName: String) {
        runAction(context, "已重命名", "重命名失败") {
            KacRootFileEngine.renamePath(fullPath, newName)
        }
    }

    fun createItem(context: Context, name: String, isDir: Boolean) {
        val pane = _uiState.value.activeState
        if (pane.inZip) return
        runAction(context, "已创建", "创建失败") {
            if (isDir) KacRootFileEngine.createDir(pane.path, name)
            else KacRootFileEngine.createFile(pane.path, name)
        }
    }

    fun createSymlink(context: Context, target: String, linkName: String) {
        val pane = _uiState.value.activeState
        if (pane.inZip) return
        runAction(context, "已创建软链接", "创建失败") {
            KacRootFileEngine.createSymlink(target, pane.path, linkName)
        }
    }

    fun chmodAndChown(context: Context, paths: List<String>, octal: String, ownerGroup: String) {
        runAction(context, "权限已更新", "修改失败") {
            var allOk = true
            for (p in paths) {
                if (octal.isNotBlank() && !KacRootFileEngine.chmodPath(p, octal)) allOk = false
                if (ownerGroup.isNotBlank() && !KacRootFileEngine.chownPath(p, ownerGroup)) allOk = false
            }
            allOk
        }
    }

    fun inspectApk(context: Context, path: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = withContext(Dispatchers.IO) { KacRootFileEngine.inspectApk(context, path) }
            _uiState.update { state ->
                res.fold(
                    onSuccess = { info -> state.copy(isBusy = false, inspectedApk = info) },
                    onFailure = { e -> state.copy(isBusy = false, toastMessage = e.message ?: "解析失败") }
                )
            }
        }
    }

    fun openHexPreview(context: Context, path: String, name: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = withContext(Dispatchers.IO) { KacRootFileEngine.readHexPreview(context, path) }
            _uiState.update { state ->
                res.fold(
                    onSuccess = { hex -> state.copy(isBusy = false, hexPreview = name to hex) },
                    onFailure = { e -> state.copy(isBusy = false, toastMessage = e.message ?: "读取失败") }
                )
            }
        }
    }

    fun installApkSilent(context: Context, path: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, toastMessage = "正在安装…") }
            val res = withContext(Dispatchers.IO) { KacRootFileEngine.installApkSilent(context, path) }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    toastMessage = res.fold(
                        onSuccess = { "安装成功" },
                        onFailure = { e -> e.message ?: "安装失败" }
                    )
                )
            }
        }
    }

    fun inspectProperties(path: String) {
        dirStatsJob?.cancel()
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) { KacRootFileEngine.inspectPropertiesFast(path) }
            res.fold(
                onSuccess = { props ->
                    _uiState.update { it.copy(inspectedProperties = props) }
                    if (props.isDirectory) {
                        dirStatsJob = viewModelScope.launch {
                            val statsRes = withContext(Dispatchers.IO) {
                                KacRootFileEngine.computeDirectoryStats(props.fullPath)
                            }
                            statsRes.onSuccess { stats ->
                                _uiState.update { cur ->
                                    val active = cur.inspectedProperties
                                    if (active != null && active.fullPath == props.fullPath) {
                                        cur.copy(
                                            inspectedProperties = active.copy(
                                                sizeBytes = if (stats.totalBytes > 0L) stats.totalBytes else active.sizeBytes,
                                                isComputingSize = false,
                                                itemSummary = "${stats.folderCount} 文件夹 · ${stats.fileCount} 文件",
                                            )
                                        )
                                    } else {
                                        cur
                                    }
                                }
                            }.onFailure {
                                _uiState.update { cur ->
                                    val active = cur.inspectedProperties
                                    if (active != null && active.fullPath == props.fullPath) {
                                        cur.copy(inspectedProperties = active.copy(isComputingSize = false, itemSummary = "-"))
                                    } else {
                                        cur
                                    }
                                }
                            }
                        }
                    }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(toastMessage = e.message ?: "读取属性失败") }
                }
            )
        }
    }

    fun openImagePreview(context: Context, path: String, displayName: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = withContext(Dispatchers.IO) { KacRootFileEngine.loadImagePreview(context, path, displayName) }
            _uiState.update { state ->
                res.fold(
                    onSuccess = { img -> state.copy(isBusy = false, inspectedImage = img) },
                    onFailure = { e -> state.copy(isBusy = false, toastMessage = e.message ?: "预览失败") }
                )
            }
        }
    }

    fun previewZipEntry(
        context: Context,
        entry: RootFileEntry,
        onOpenEditor: (String) -> Unit,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val staged = withContext(Dispatchers.IO) {
                KacRootFileEngine.extractZipEntryForPreview(context, entry.zipContainerPath, entry.zipEntryPath)
            }
            if (staged == null) {
                _uiState.update { it.copy(isBusy = false, toastMessage = "文件过大或无法预览") }
                return@launch
            }
            if (entry.isImage) {
                val res = withContext(Dispatchers.IO) {
                    KacRootFileEngine.loadImagePreview(context, staged.absolutePath, entry.name)
                }
                _uiState.update { state ->
                    res.fold(
                        onSuccess = { img -> state.copy(isBusy = false, inspectedImage = img) },
                        onFailure = { state.copy(isBusy = false, toastMessage = "预览图片失败") }
                    )
                }
            } else {
                val isText = entry.isEditableText || withContext(Dispatchers.IO) {
                    KacRootFileEngine.peekIsLikelyText(context, staged.absolutePath)
                }
                _uiState.update { it.copy(isBusy = false) }
                if (isText) {
                    onOpenEditor(staged.absolutePath)
                } else {
                    openHexPreview(context, staged.absolutePath, entry.name)
                }
            }
        }
    }

    fun shareSingleFile(context: Context, path: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = withContext(Dispatchers.IO) { KacRootFileEngine.shareFile(context, path) }
            _uiState.update { state ->
                res.fold(
                    onSuccess = { state.copy(isBusy = false) },
                    onFailure = { e -> state.copy(isBusy = false, toastMessage = e.message ?: "分享失败") }
                )
            }
        }
    }

    fun computeHash(path: String, name: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = withContext(Dispatchers.IO) { KacRootFileEngine.computeHashes(path) }
            _uiState.update { state ->
                res.fold(
                    onSuccess = { h -> state.copy(isBusy = false, inspectedHashes = name to h) },
                    onFailure = { state.copy(isBusy = false, toastMessage = "校验失败") }
                )
            }
        }
    }

    fun importKeyboxFromFile(context: Context, path: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = withContext(Dispatchers.IO) {
                val local = KacRootFileEngine.ensureReadableLocalCopy(context, path)
                    ?: return@withContext Result.failure<Long>(IllegalStateException("无法读取文件"))
                val isTemp = local.parentFile?.name == "kac_fm_tmp"
                try {
                    KacSuiteManager.importKeybox(context, Uri.fromFile(local))
                } finally {
                    if (isTemp) local.delete()
                }
            }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    toastMessage = res.fold(
                        onSuccess = { "Keybox 已导入" },
                        onFailure = { e -> e.message ?: "导入失败" }
                    )
                )
            }
        }
    }

    fun loadInstalledAppsForExtract(context: Context) {
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) {
                val pm = context.packageManager
                pm.getInstalledApplications(0)
                    .map { ai ->
                        InstalledAppLite(
                            label = pm.getApplicationLabel(ai).toString(),
                            packageName = ai.packageName,
                            isSystem = (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                        )
                    }
                    .sortedWith(compareBy<InstalledAppLite> { it.isSystem }.thenBy { it.label.lowercase() })
            }
            _uiState.update { it.copy(installedApps = list) }
        }
    }

    fun extractAppApk(context: Context, packageName: String) {
        val dst = _uiState.value.activeState
        if (dst.inZip) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = withContext(Dispatchers.IO) {
                KacRootFileEngine.extractInstalledAppApk(context, packageName, dst.path)
            }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    toastMessage = res.fold(
                        onSuccess = { "已提取 APK" },
                        onFailure = { e -> e.message ?: "提取失败" }
                    )
                )
            }
            dirCache.remove(dst.path)
            refreshPane(context, _uiState.value.activePane)
        }
    }

    fun prepareReadableFileUri(context: Context, rootPath: String, onReady: (Uri) -> Unit) {
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                val direct = File(rootPath)
                if (direct.exists() && direct.canRead()) {
                    direct
                } else {
                    KacRootFileEngine.ensureReadableLocalCopy(context, rootPath)
                }
            }
            if (file != null) {
                onReady(Uri.fromFile(file))
            } else {
                _uiState.update { it.copy(toastMessage = "无法读取文件") }
            }
        }
    }

    private fun runAction(
        context: Context,
        okMsg: String,
        failMsg: String,
        block: () -> Boolean,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val ok = withContext(Dispatchers.IO) { runCatching { block() }.getOrDefault(false) }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    multiSelectMode = false,
                    left = it.left.copy(selectedPaths = emptySet()),
                    right = it.right.copy(selectedPaths = emptySet()),
                    toastMessage = if (ok) okMsg else failMsg,
                )
            }
            refreshBoth(context)
        }
    }

    private fun updatePane(side: PaneSide, transform: (PaneState) -> PaneState) {
        _uiState.update { state ->
            if (side == PaneSide.LEFT) state.copy(left = transform(state.left))
            else state.copy(right = transform(state.right))
        }
    }
}
