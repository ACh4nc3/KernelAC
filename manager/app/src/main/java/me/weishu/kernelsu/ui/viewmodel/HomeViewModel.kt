package me.weishu.kernelsu.ui.viewmodel

import android.os.Build
import android.os.SystemClock
import android.system.Os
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
import me.weishu.kernelsu.Natives
import me.weishu.kernelsu.data.repository.SettingsRepository
import me.weishu.kernelsu.data.repository.SettingsRepositoryImpl
import me.weishu.kernelsu.getKernelVersion
import me.weishu.kernelsu.ksuApp
import me.weishu.kernelsu.ui.screen.home.HomeUiState
import me.weishu.kernelsu.ui.screen.home.ShieldActionState
import me.weishu.kernelsu.ui.screen.home.SystemInfo
import me.weishu.kernelsu.ui.screen.home.getManagerVersion
import me.weishu.kernelsu.ui.util.KacEnvGuard
import me.weishu.kernelsu.ui.util.KacEnvReport
import me.weishu.kernelsu.ui.util.KacMigrationInfo
import me.weishu.kernelsu.ui.util.KacMigrationPhase
import me.weishu.kernelsu.ui.util.KacMigrator
import me.weishu.kernelsu.ui.util.checkNewVersion
import me.weishu.kernelsu.ui.util.getModuleCount
import me.weishu.kernelsu.ui.util.getSELinuxStatusRaw
import me.weishu.kernelsu.ui.util.getSuperuserCount
import me.weishu.kernelsu.ui.util.module.LatestVersionInfo
import me.weishu.kernelsu.ui.util.resolveDeviceName
import me.weishu.kernelsu.ui.util.rootAvailable

class HomeViewModel(
    private val settingsRepo: SettingsRepository = SettingsRepositoryImpl()
) : ViewModel() {

    private companion object {
        const val UPDATE_CHECK_INTERVAL_MILLIS = 60 * 60 * 1_000L
        const val UPDATE_RETRY_INTERVAL_MILLIS = 5 * 60 * 1_000L
        const val REFRESH_THROTTLE_MILLIS = 15_000L
    }

    private val _uiState = MutableStateFlow(buildState(includeShellMetrics = false))
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            KacEnvGuard.envGuardEnabledFlow.collect { enabled ->
                _uiState.update { it.copy(isKacEnvGuardEnabled = enabled) }
            }
        }
    }

    private var updateCheckInProgress = false
    private var nextUpdateCheckAt = 0L
    private var lastRefreshAt = 0L
    private var refreshInProgress = false

    fun refresh(force: Boolean = false) {
        _uiState.update {
            it.copy(
                homeBannerPath = settingsRepo.homeBannerPath,
                homeBannerUpdatedAt = settingsRepo.homeBannerUpdatedAt,
            )
        }
        val now = SystemClock.elapsedRealtime()
        if (!force && (refreshInProgress || (lastRefreshAt > 0L && now - lastRefreshAt < REFRESH_THROTTLE_MILLIS))) {
            return
        }
        refreshInProgress = true
        viewModelScope.launch {
            try {
                val baseState = withContext(Dispatchers.IO) { buildState(includeShellMetrics = true) }
                lastRefreshAt = SystemClock.elapsedRealtime()
                _uiState.update {
                    baseState.copy(
                        latestVersionInfo = it.latestVersionInfo,
                        shieldActionState = it.shieldActionState,
                        migrationState = it.migrationState,
                    )
                }
                if (!baseState.checkUpdateEnabled || updateCheckInProgress ||
                    SystemClock.elapsedRealtime() < nextUpdateCheckAt
                ) return@launch

                updateCheckInProgress = true
                try {
                    val latestVersionInfo = checkNewVersion()
                    val interval = if (latestVersionInfo.versionCode > 0) {
                        _uiState.update { it.copy(latestVersionInfo = latestVersionInfo) }
                        UPDATE_CHECK_INTERVAL_MILLIS
                    } else {
                        UPDATE_RETRY_INTERVAL_MILLIS
                    }
                    nextUpdateCheckAt = SystemClock.elapsedRealtime() + interval
                } finally {
                    updateCheckInProgress = false
                }
            } finally {
                refreshInProgress = false
            }
        }
    }

    fun runOneTapShield() {
        if (_uiState.value.shieldActionState == ShieldActionState.RUNNING) return
        viewModelScope.launch {
            _uiState.update { it.copy(shieldActionState = ShieldActionState.RUNNING) }
            val report = withContext(Dispatchers.IO) {
                val hasRoot = rootAvailable()
                KacEnvGuard.hardenNow(hasRoot)
            }
            val resultState = if (report.allClear) {
                ShieldActionState.ALL_CLEAR
            } else {
                ShieldActionState.HARDENED
            }
            _uiState.update {
                it.copy(
                    envReport = report,
                    shieldActionState = resultState,
                )
            }
            delay(1_600L)
            _uiState.update { it.copy(shieldActionState = ShieldActionState.IDLE) }
        }
    }

    fun dismissSuitePrompt() {
        settingsRepo.dismissSuitePrompt = true
        _uiState.update { it.copy(suitePromptDismissed = true) }
    }

    fun openMigrationConfirm() {
        _uiState.update {
            it.copy(
                migrationState = it.migrationState.copy(
                    phase = KacMigrationPhase.CONFIRM,
                    logs = emptyList(),
                    errorMessage = null,
                )
            )
        }
    }

    fun dismissMigration() {
        if (_uiState.value.migrationState.phase == KacMigrationPhase.RUNNING) return
        _uiState.update {
            it.copy(
                migrationState = it.migrationState.copy(
                    phase = KacMigrationPhase.IDLE,
                    errorMessage = null,
                )
            )
        }
    }

    fun startMigration() {
        if (_uiState.value.migrationState.phase == KacMigrationPhase.RUNNING) return
        val info = _uiState.value.migrationInfo
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    migrationState = it.migrationState.copy(
                        phase = KacMigrationPhase.RUNNING,
                        logs = listOf("开始从 ${info.detectedSource} 无缝迁移至 KernelAC…"),
                        errorMessage = null,
                    )
                )
            }
            val result = withContext(Dispatchers.IO) {
                KacMigrator.migrate(info) { line ->
                    _uiState.update { state ->
                        state.copy(
                            migrationState = state.migrationState.copy(
                                logs = state.migrationState.logs + line
                            )
                        )
                    }
                }
            }
            result.fold(
                onSuccess = {
                    _uiState.update { state ->
                        state.copy(
                            migrationState = state.migrationState.copy(
                                phase = KacMigrationPhase.SUCCESS,
                            )
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { state ->
                        state.copy(
                            migrationState = state.migrationState.copy(
                                phase = KacMigrationPhase.ERROR,
                                errorMessage = err.message ?: "迁移失败",
                            )
                        )
                    }
                }
            )
        }
    }

    private fun buildState(includeShellMetrics: Boolean): HomeUiState {
        val kernelVersion = getKernelVersion()
        val isManager = Natives.isManager
        val ksuVersion = if (isManager) Natives.version else null
        val kernelUAPIVersion = if (isManager) Natives.kernelUAPIVersion else null
        val managerUAPIVersion = Natives.managerUAPIVersion
        val lkmMode = ksuVersion?.let { if (kernelVersion.isGKI()) Natives.isLkmMode else null }
        val isRootAvailable = if (includeShellMetrics) rootAvailable() else false
        val managerVersion = getManagerVersion(ksuApp)

        val isEnvGuardEnabled = if (includeShellMetrics && isRootAvailable) {
            runCatching { KacEnvGuard.isEnabled() }.getOrDefault(true)
        } else {
            KacEnvGuard.envGuardEnabledFlow.value
        }
        val envReport = if (includeShellMetrics && isEnvGuardEnabled) {
            KacEnvGuard.audit(isRootAvailable)
        } else {
            KacEnvReport()
        }
        val migrationInfo = if (includeShellMetrics) {
            KacMigrator.detect(
                isManager = isManager,
                isRootAvailable = isRootAvailable,
                isGki = kernelVersion.isGKI(),
            )
        } else {
            KacMigrationInfo()
        }
        val suCount = if (includeShellMetrics && isManager) {
            runCatching { getSuperuserCount() }.getOrDefault(0)
        } else {
            0
        }
        val modCount = if (includeShellMetrics && isRootAvailable) {
            runCatching { getModuleCount() }.getOrDefault(0)
        } else {
            0
        }

        return HomeUiState(
            kernelVersion = kernelVersion,
            ksuVersion = ksuVersion,
            lkmMode = lkmMode,
            isLkmBundled = lkmMode == true && Natives.isLkmBundled,
            isManager = isManager,
            isManagerPrBuild = BuildConfig.IS_PR_BUILD,
            isKernelPrBuild = Natives.isPrBuild,
            requiresNewKernel = isManager && Natives.managerUAPIVersion > Natives.kernelUAPIVersion,
            requiresNewManager = isManager && Natives.managerUAPIVersion < Natives.kernelUAPIVersion,
            kernelUAPIVersion = kernelUAPIVersion,
            managerUAPIVersion = managerUAPIVersion,
            isRootAvailable = isRootAvailable,
            hasCheckedRoot = includeShellMetrics,
            isSafeMode = Natives.isSafeMode,
            isLateLoadMode = Natives.isLateLoadMode,
            checkUpdateEnabled = settingsRepo.checkUpdate,
            latestVersionInfo = LatestVersionInfo(),
            currentManagerVersionCode = managerVersion.versionCode,
            systemInfo = SystemInfo(
                kernelVersion = Os.uname().release,
                managerVersion = "${managerVersion.versionName} (${managerVersion.versionCode}-${managerUAPIVersion})",
                deviceModel = resolveDeviceName(),
                androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) · ${Build.SUPPORTED_ABIS.firstOrNull().orEmpty()}",
                fingerprint = Build.FINGERPRINT,
                selinuxStatus = getSELinuxStatusRaw(),
                seccompStatus = runCatching {
                    Os.prctl(21 /* PR_GET_SECCOMP */, 0, 0, 0, 0)
                }.getOrDefault(-1),
            ),
            envReport = envReport,
            isKacEnvGuardEnabled = isEnvGuardEnabled,
            migrationInfo = migrationInfo,
            superuserCount = suCount,
            activeModuleCount = modCount,
            suitePromptDismissed = settingsRepo.dismissSuitePrompt,
            homeBannerPath = settingsRepo.homeBannerPath,
            homeBannerUpdatedAt = settingsRepo.homeBannerUpdatedAt,
        )
    }
}
