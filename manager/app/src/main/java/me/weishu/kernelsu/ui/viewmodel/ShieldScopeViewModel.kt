package me.weishu.kernelsu.ui.viewmodel

import android.content.pm.ApplicationInfo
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
                Triple(status, shielded, items)
            }
            val (status, shielded, items) = result
            _uiState.update { state ->
                val updated = state.copy(
                    isLoading = false,
                    engineStatus = status,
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

        // Optimistic UI update so switches feel instant and 120fps responsive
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
                // Roll back on failure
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
