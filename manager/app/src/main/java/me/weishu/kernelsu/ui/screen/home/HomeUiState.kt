package me.weishu.kernelsu.ui.screen.home

import androidx.compose.runtime.Immutable
import me.weishu.kernelsu.KernelVersion
import me.weishu.kernelsu.ui.util.KacEnvReport
import me.weishu.kernelsu.ui.util.KacMigrationInfo
import me.weishu.kernelsu.ui.util.KacMigrationUiState
import me.weishu.kernelsu.ui.util.module.LatestVersionInfo

enum class ShieldActionState {
    IDLE,
    RUNNING,
    ALL_CLEAR,
    HARDENED,
}

@Immutable
data class HomeUiState(
    val kernelVersion: KernelVersion,
    val ksuVersion: Int?,
    val managerUAPIVersion: Int,
    val kernelUAPIVersion: Int?,
    val lkmMode: Boolean?,
    val isLkmBundled: Boolean,
    val isManager: Boolean,
    val isManagerPrBuild: Boolean,
    val isKernelPrBuild: Boolean,
    val requiresNewKernel: Boolean,
    val requiresNewManager: Boolean,
    val isRootAvailable: Boolean,
    val hasCheckedRoot: Boolean = false,
    val isSafeMode: Boolean,
    val isLateLoadMode: Boolean,
    val checkUpdateEnabled: Boolean,
    val latestVersionInfo: LatestVersionInfo,
    val currentManagerVersionCode: Long,
    val systemInfo: SystemInfo,
    val envReport: KacEnvReport = KacEnvReport(),
    val isKacEnvGuardEnabled: Boolean = true,
    val shieldActionState: ShieldActionState = ShieldActionState.IDLE,
    val migrationInfo: KacMigrationInfo = KacMigrationInfo(),
    val migrationState: KacMigrationUiState = KacMigrationUiState(),
    val superuserCount: Int = 0,
    val activeModuleCount: Int = 0,
    val suitePromptDismissed: Boolean = false,
    val homeBannerPath: String = "",
    val homeBannerUpdatedAt: Long = 0L,
) {
    val isSELinuxPermissive: Boolean
        get() = systemInfo.selinuxStatus == "Permissive"

    val showGkiWarning: Boolean
        get() = ksuVersion != null && lkmMode == false

    // Exact KSU_VERSION compiled into the bundled LKM (.ko) inside libksud.so.
    // Comparing against currentManagerVersionCode causes an infinite false update loop
    // whenever manager-only commits bump versionCode without recompiling the kernel LKM.
    private companion object {
        const val BUNDLED_LKM_VERSION_CODE = 32798L
    }

    val showLkmUpdate: Boolean
        get() = isManager &&
                lkmMode == true &&
                isLkmBundled &&
                !isLateLoadMode &&
                (ksuVersion?.toLong() ?: Long.MAX_VALUE) < BUNDLED_LKM_VERSION_CODE &&
                !requiresNewKernel &&
                !requiresNewManager

    // Jailbreak mode runs on locked bootloaders, so flashing a boot image would brick the device.
    val canInstallKernelUpdate: Boolean
        get() = lkmMode == true && !isLateLoadMode

    val showCustomLkmBadge: Boolean
        get() = lkmMode == true && !isLkmBundled

    val showRootWarning: Boolean
        get() = hasCheckedRoot && ksuVersion != null && !isRootAvailable

    val showManagerPrBuildWarning: Boolean
        get() = isManager && isManagerPrBuild

    val showKernelPrBuildWarning: Boolean
        get() = isManager && !isManagerPrBuild && isKernelPrBuild

    val hasUpdate: Boolean
        get() = latestVersionInfo.versionCode > currentManagerVersionCode
}

@Immutable
data class HomeActions(
    val onInstallClick: () -> Unit,
    val onOpenUrl: (String) -> Unit,
    val onJailbreakClick: () -> Unit = {},
    val onRunShieldClick: () -> Unit = {},
    val onNavigateSuperuser: () -> Unit = {},
    val onNavigateModules: () -> Unit = {},
    val onOpenShieldScope: () -> Unit = {},
    val onOpenMigrationConfirm: () -> Unit = {},
    val onStartMigration: () -> Unit = {},
    val onDismissMigration: () -> Unit = {},
    val onRebootAfterMigration: () -> Unit = {},
    val onOpenTelegram: () -> Unit = {},
    val onOpenAbout: () -> Unit = {},
    val onDismissSuitePrompt: () -> Unit = {},
)
