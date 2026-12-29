package me.weishu.kernelsu.ui.screen.shieldscope

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import me.weishu.kernelsu.ui.LocalUiMode
import me.weishu.kernelsu.ui.UiMode
import me.weishu.kernelsu.ui.navigation3.LocalNavigator
import me.weishu.kernelsu.ui.util.KacSuiteComponentId
import me.weishu.kernelsu.ui.util.reboot
import me.weishu.kernelsu.ui.viewmodel.ShieldAppItem
import me.weishu.kernelsu.ui.viewmodel.ShieldFilterMode
import me.weishu.kernelsu.ui.viewmodel.ShieldScopeViewModel

data class ShieldScopeActions(
    val onBack: () -> Unit,
    val onRefresh: () -> Unit,
    val onSearchQueryChange: (String) -> Unit,
    val onFilterModeChange: (ShieldFilterMode) -> Unit,
    val onToggleShowSystemApps: () -> Unit,
    val onToggleAppShield: (ShieldAppItem) -> Unit,
    val onToggleNativeStealth: (Boolean) -> Unit,
    val onCleanToolFootprint: () -> Unit,
    val onInitializeSuite: () -> Unit,
    val onInstallComponent: (KacSuiteComponentId) -> Unit,
    val onAutoTuneSuite: () -> Unit,
    val onImportKeybox: () -> Unit,
    val onCheckKeyboxCrl: () -> Unit,
    val onRebootDevice: () -> Unit,
)

@Composable
fun ShieldScopeScreen() {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val viewModel = viewModel<ShieldScopeViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val keyboxPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importKeybox(context, uri)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.refresh(useCache = false)
    }

    val actions = ShieldScopeActions(
        onBack = { navigator.pop() },
        onRefresh = { viewModel.refresh(useCache = false) },
        onSearchQueryChange = viewModel::updateSearchQuery,
        onFilterModeChange = viewModel::setFilterMode,
        onToggleShowSystemApps = viewModel::toggleShowSystemApps,
        onToggleAppShield = viewModel::toggleAppShield,
        onToggleNativeStealth = viewModel::setNativeStealthEnabled,
        onCleanToolFootprint = viewModel::cleanToolFootprint,
        onInitializeSuite = viewModel::initializeCloudSuite,
        onInstallComponent = viewModel::installSingleComponent,
        onAutoTuneSuite = viewModel::autoTuneSuite,
        onImportKeybox = { keyboxPicker.launch(arrayOf("text/xml", "application/xml", "*/*")) },
        onCheckKeyboxCrl = viewModel::checkKeyboxCrl,
        onRebootDevice = { reboot() },
    )

    when (LocalUiMode.current) {
        UiMode.Miuix -> ShieldScopeScreenMiuix(state = uiState, actions = actions)
        UiMode.Material -> ShieldScopeScreenMaterial(state = uiState, actions = actions)
    }
}
