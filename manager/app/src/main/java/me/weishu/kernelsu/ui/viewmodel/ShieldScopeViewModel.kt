package me.weishu.kernelsu.ui.viewmodel

import android.content.Context
import android.content.pm.ApplicationInfo
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.weishu.kernelsu.BuildConfig
import me.weishu.kernelsu.data.model.AppInfo
import me.weishu.kernelsu.ui.util.KacShieldScope
import me.weishu.kernelsu.ui.util.KacSuiteComponentId
import me.weishu.kernelsu.ui.util.KacSuiteManager
import me.weishu.kernelsu.ui.util.KacSuiteReport
import me.weishu.kernelsu.ui.util.ShieldEngineStatus
import me.weishu.kernelsu.ui.util.rootAvailable
import java.text.Collator
import java.util.Locale

enum class ShieldFilterMode {
    ALL,
    SHIELDED_ONLY,
}

@Immutable
data class ShieldAppItem(
    val app: AppInfo,
    val isSystem: Boolean,
    val isShielded: Boolean,
)

@Immutable
data class ShieldScopeUiState(
    val isLoading: Boolean = true,
    val engineStatus: ShieldEngineStatus = ShieldEngineStatus(),
    val suiteReport: KacSuiteReport = KacSuiteReport(),
    val isSuiteBusy: Boolean = false,
    val isCheckingKeyboxCrl: Boolean = false,
    val suiteStatusMessage: String? = null,
    val suiteNeedsReboot: Boolean = false,
    val allApps: List<ShieldAppItem> = emptyList(),
    val visibleApps: List<ShieldAppItem> = emptyList(),
    val shieldedPackages: Set<String> = emptySet(),
    val searchQuery: String = "",
    val filterMode: ShieldFilterMode = ShieldFilterMode.ALL,
    val showSystemApps: Boolean = false,
    val isCleaningTools: Boolean = false,
    val lastCleanedCount: Int? = null,
) {
    val totalUserApps: Int
        get() = allApps.count { !it.isSystem }

    val shieldedCount: Int
        get() = allApps.count { it.isShielded }
}

class ShieldScopeViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ShieldScopeUiState())
    val uiState: StateFlow<ShieldScopeUiState> = _uiState.asStateFlow()

    private val collator: Collator = Collator.getInstance(Locale.getDefault())

    fun refresh(useCache: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = it.allApps.isEmpty()) }
            val result = withContext(Dispatchers.IO) {
                val hasRoot = rootAvailable()
                val status = KacShieldScope.getEngineStatus(hasRoot)
                val suite = KacSuiteManager.inspect(hasRoot, forceRefreshTee = !useCache)
                val shielded = if (hasRoot) KacShieldScope.loadShieldedPackages() else emptySet()
                val appsResult = SuperUserViewModel.loadApps(useCache = useCache)
                val rawApps = appsResult.getOrNull()?.suApps.orEmpty()
                val seenPackages = HashSet<String>()
                val items = rawApps
                    .asSequence()
                    .filter { !it.special }
                    .filter { it.packageName != BuildConfig.APPLICATION_ID }
                    .filter { seenPackages.add(it.packageName) }
                    .map { app ->
                        val flags = app.packageInfo.applicationInfo?.flags ?: 0
                        val isSys = (flags and ApplicationInfo.FLAG_SYSTEM) != 0
                        ShieldAppItem(
                            app = app,
                            isSystem = isSys,
                            isShielded = shielded.contains(app.packageName),
                        )
                    }
                    .toList()
                arrayOf(status, suite, shielded, items)
            }
            val status = result[0] as ShieldEngineStatus
            val suite = result[1] as KacSuiteReport
            @Suppress("UNCHECKED_CAST")
            val shielded = result[2] as Set<String>
            @Suppress("UNCHECKED_CAST")
            val items = result[3] as List<ShieldAppItem>
            _uiState.update { state ->
                val updated = state.copy(
                    isLoading = false,
                    engineStatus = status,
                    suiteReport = suite,
                    allApps = items,
                    shieldedPackages = shielded,
                )
                updated.copy(visibleApps = computeVisible(updated))
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { state ->
            val updated = state.copy(searchQuery = query)
            updated.copy(visibleApps = computeVisible(updated))
        }
    }

    fun setFilterMode(mode: ShieldFilterMode) {
        _uiState.update { state ->
            val updated = state.copy(filterMode = mode)
            updated.copy(visibleApps = computeVisible(updated))
        }
    }

    fun toggleShowSystemApps() {
        _uiState.update { state ->
            val updated = state.copy(showSystemApps = !state.showSystemApps)
            updated.copy(visibleApps = computeVisible(updated))
        }
    }

    fun toggleAppShield(item: ShieldAppItem) {
        val targetEnabled = !item.isShielded
        val pkg = item.app.packageName
        val uid = item.app.uid

        _uiState.update { state ->
            val newShielded = if (targetEnabled) {
                state.shieldedPackages + pkg
            } else {
                state.shieldedPackages - pkg
            }
            val newAll = state.allApps.map {
                if (it.app.packageName == pkg) it.copy(isShielded = targetEnabled) else it
            }
            val updated = state.copy(allApps = newAll, shieldedPackages = newShielded)
            updated.copy(visibleApps = computeVisible(updated))
        }

        viewModelScope.launch(Dispatchers.IO) {
            val ok = KacShieldScope.setAppShielded(pkg, uid, targetEnabled)
            if (!ok) {
                val actual = KacShieldScope.loadShieldedPackages()
                _uiState.update { state ->
                    val revertedAll = state.allApps.map {
                        it.copy(isShielded = actual.contains(it.app.packageName))
                    }
                    val updated = state.copy(allApps = revertedAll, shieldedPackages = actual)
                    updated.copy(visibleApps = computeVisible(updated))
                }
            }
        }
    }

    fun setNativeStealthEnabled(enabled: Boolean) {
        _uiState.update {
            it.copy(engineStatus = it.engineStatus.copy(nativeStealthEnabled = enabled))
        }
        viewModelScope.launch(Dispatchers.IO) {
            KacShieldScope.setNativeStealthEnabled(enabled)
            val refreshed = KacShieldScope.getEngineStatus(rootAvailable())
            _uiState.update { it.copy(engineStatus = refreshed) }
        }
    }

    fun initializeCloudSuite() {
        if (_uiState.value.isSuiteBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSuiteBusy = true, suiteStatusMessage = "正在检查云端护盾核心套件…") }
            val result = withContext(Dispatchers.IO) {
                KacSuiteManager.initializeSuite(includeOptional = false) { msg ->
                    _uiState.update { it.copy(suiteStatusMessage = msg) }
                }
            }
            val refreshedSuite = withContext(Dispatchers.IO) { KacSuiteManager.inspect(rootAvailable()) }
            val refreshedEngine = withContext(Dispatchers.IO) { KacShieldScope.getEngineStatus(rootAvailable()) }
            val (msg, reboot) = result.fold(
                onSuccess = { (count, needsReboot) ->
                    if (count > 0) {
                        "已部署 $count 项组件并自动校准配置，请重启生效" to needsReboot
                    } else {
                        "全部护盾套件已完成一键校准" to false
                    }
                },
                onFailure = { e ->
                    "初始化失败：${e.message ?: "请检查网络"}" to false
                }
            )
            _uiState.update {
                it.copy(
                    isSuiteBusy = false,
                    suiteReport = refreshedSuite,
                    engineStatus = refreshedEngine,
                    suiteStatusMessage = msg,
                    suiteNeedsReboot = it.suiteNeedsReboot || reboot,
                )
            }
        }
    }

    fun installSingleComponent(component: KacSuiteComponentId) {
        if (_uiState.value.isSuiteBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSuiteBusy = true, suiteStatusMessage = "准备部署 ${component.displayName}…") }
            val result = withContext(Dispatchers.IO) {
                KacSuiteManager.installOrEnableComponent(component) { msg ->
                    _uiState.update { it.copy(suiteStatusMessage = msg) }
                }
            }
            val refreshedSuite = withContext(Dispatchers.IO) { KacSuiteManager.inspect(rootAvailable()) }
            val refreshedEngine = withContext(Dispatchers.IO) { KacShieldScope.getEngineStatus(rootAvailable()) }
            val (msg, reboot) = result.fold(
                onSuccess = { "${component.displayName} 已部署并自动调优，重启后生效" to true },
                onFailure = { e -> "${component.displayName} 部署失败：${e.message ?: "请检查网络"}" to false }
            )
            _uiState.update {
                it.copy(
                    isSuiteBusy = false,
                    suiteReport = refreshedSuite,
                    engineStatus = refreshedEngine,
                    suiteStatusMessage = msg,
                    suiteNeedsReboot = it.suiteNeedsReboot || reboot,
                )
            }
        }
    }

    fun autoTuneSuite() {
        if (_uiState.value.isSuiteBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSuiteBusy = true, suiteStatusMessage = "正在校准 Zygisk / AlwaysStrong / HMA 配置…") }
            val ok = withContext(Dispatchers.IO) { KacSuiteManager.autoTuneSuite() }
            val refreshedSuite = withContext(Dispatchers.IO) { KacSuiteManager.inspect(rootAvailable()) }
            val refreshedEngine = withContext(Dispatchers.IO) { KacShieldScope.getEngineStatus(rootAvailable()) }
            _uiState.update {
                it.copy(
                    isSuiteBusy = false,
                    suiteReport = refreshedSuite,
                    engineStatus = refreshedEngine,
                    suiteStatusMessage = if (ok) "全部护盾配置已完成零异常校准" else "校准遇到部分异常",
                )
            }
            delay(3_000L)
            _uiState.update { it.copy(suiteStatusMessage = null) }
        }
    }

    fun importKeybox(context: Context, uri: Uri) {
        if (_uiState.value.isSuiteBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSuiteBusy = true, suiteStatusMessage = "正在校验并导入 Keybox…") }
            val result = withContext(Dispatchers.IO) { KacSuiteManager.importKeybox(context, uri) }
            val refreshedSuite = withContext(Dispatchers.IO) { KacSuiteManager.inspect(rootAvailable()) }
            val msg = result.fold(
                onSuccess = { bytes -> "Keybox 导入成功 (${bytes / 1024} KB)，已自动备份旧密钥" },
                onFailure = { e -> "导入失败：${e.message ?: "格式无效"}" }
            )
            _uiState.update {
                it.copy(
                    isSuiteBusy = false,
                    suiteReport = refreshedSuite,
                    suiteStatusMessage = msg,
                )
            }
        }
    }

    fun checkKeyboxCrl() {
        val current = _uiState.value.suiteReport
        if (_uiState.value.isCheckingKeyboxCrl || !current.keyboxExists || current.nativeTeeIntact) return
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingKeyboxCrl = true, suiteStatusMessage = "正在查询 Google 官方吊销列表 (CRL)…") }
            val updatedHealth = withContext(Dispatchers.IO) {
                val base = if (current.keyboxHealth.parsed) current.keyboxHealth else KacSuiteManager.inspectLocalKeybox()
                KacSuiteManager.checkKeyboxCrlOnline(base)
            }
            val msg = when (updatedHealth.crlStatus) {
                me.weishu.kernelsu.ui.util.KeyboxCrlStatus.CLEAN -> "Google CRL 校验通过：证书链未被吊销"
                me.weishu.kernelsu.ui.util.KeyboxCrlStatus.REVOKED -> "警告：该 Keybox 证书已被 Google 官方吊销，请更换"
                else -> "无法连接 Google CRL 接口，请检查网络后重试"
            }
            _uiState.update {
                it.copy(
                    isCheckingKeyboxCrl = false,
                    suiteReport = it.suiteReport.copy(keyboxHealth = updatedHealth),
                    suiteStatusMessage = msg,
                )
            }
        }
    }

    fun cleanToolFootprint() {
        if (_uiState.value.isCleaningTools) return
        viewModelScope.launch {
            _uiState.update { it.copy(isCleaningTools = true, lastCleanedCount = null) }
            val count = withContext(Dispatchers.IO) {
                KacShieldScope.cleanHiddenToolFootprint()
            }
            _uiState.update { it.copy(isCleaningTools = false, lastCleanedCount = count) }
            delay(2_200L)
            _uiState.update { it.copy(lastCleanedCount = null) }
        }
    }

    private fun computeVisible(state: ShieldScopeUiState): List<ShieldAppItem> {
        val query = state.searchQuery.trim().lowercase(Locale.getDefault())
        return state.allApps
            .asSequence()
            .filter { item ->
                when (state.filterMode) {
                    ShieldFilterMode.ALL -> state.showSystemApps || !item.isSystem || item.isShielded
                    ShieldFilterMode.SHIELDED_ONLY -> item.isShielded
                }
            }
            .filter { item ->
                if (query.isEmpty()) {
                    true
                } else {
                    item.app.label.lowercase(Locale.getDefault()).contains(query) ||
                        item.app.packageName.lowercase(Locale.getDefault()).contains(query)
                }
            }
            .sortedWith(
                compareByDescending<ShieldAppItem> { it.isShielded }
                    .thenBy(collator) { it.app.label }
            )
            .toList()
    }
}
