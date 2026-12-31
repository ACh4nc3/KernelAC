package me.weishu.kernelsu.ui.screen.flash

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.weishu.kernelsu.Natives
import me.weishu.kernelsu.R
import me.weishu.kernelsu.data.repository.isSoftRebootPreferred
import me.weishu.kernelsu.ui.LocalUiMode
import me.weishu.kernelsu.ui.UiMode
import me.weishu.kernelsu.ui.navigation3.LocalNavigator
import me.weishu.kernelsu.ui.util.KacModuleRiskScanner
import me.weishu.kernelsu.ui.util.LocalPageBackdrop
import me.weishu.kernelsu.ui.util.ModuleRiskReport
import me.weishu.kernelsu.ui.util.ModuleRiskSeverity
import me.weishu.kernelsu.ui.util.reboot
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun FlashScreen(
    flashIt: FlashIt,
    onBackEnabledChange: (Boolean) -> Unit,
    onModuleFlashFinished: () -> Unit,
) {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var text by rememberSaveable { mutableStateOf("") }
    val logContent = remember { StringBuilder() }
    var showRebootAction by rememberSaveable { mutableStateOf(false) }
    var flashingStatus by rememberSaveable { mutableStateOf(FlashingStatus.FLASHING) }
    var actionInProgress by rememberSaveable { mutableStateOf(false) }
    val needJailbreakWarning = flashIt is FlashIt.FlashBoot && Natives.isLateLoadMode
    val needRiskScan = flashIt is FlashIt.FlashModules
    // Soft reboot keeps the jailbreak and still applies modules
    val softReboot = flashIt is FlashIt.FlashModules && isSoftRebootPreferred()
    var flashingEnabled by rememberSaveable { mutableStateOf(!needJailbreakWarning && !needRiskScan) }
    var warningDismissed by remember { mutableStateOf(false) }
    var riskReports by remember { mutableStateOf<List<ModuleRiskReport>>(emptyList()) }
    var showRiskDialog by remember { mutableStateOf(false) }
    val uiMode = LocalUiMode.current
    val snackbarHost = remember { SnackbarHostState() }
    val backEnabled = flashingStatus != FlashingStatus.FLASHING || showRiskDialog

    LaunchedEffect(flashIt) {
        if (flashIt is FlashIt.FlashModules && !flashingEnabled) {
            val found = withContext(Dispatchers.IO) {
                KacModuleRiskScanner.scanUris(context, flashIt.uris)
            }
            if (found.isEmpty()) {
                flashingEnabled = true
            } else {
                riskReports = found
                showRiskDialog = true
            }
        }
    }

    fun isWarningPending() = needJailbreakWarning && !flashingEnabled && !warningDismissed

    SideEffect { onBackEnabledChange(backEnabled) }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = !backEnabled,
        onBackCompleted = {},
    )

    fun showMessage(message: String) {
        scope.launch {
            if (uiMode == UiMode.Material) {
                snackbarHost.showSnackbar(message)
            } else {
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    FlashEffect(
        flashIt = flashIt,
        text = text,
        logContent = logContent,
        onTextUpdate = { text = it },
        onShowRebootChange = { showRebootAction = it },
        onFlashingStatusChange = { status ->
            flashingStatus = status
            if (flashIt is FlashIt.FlashModules) onModuleFlashFinished()
        },
        enabled = flashingEnabled,
    )

    val state = FlashUiState(
        text = text,
        showRebootAction = showRebootAction,
        flashingStatus = flashingStatus,
        showJailbreakWarning = isWarningPending(),
        rebootLabelRes = if (softReboot) R.string.reboot_soft else R.string.reboot,
        actionInProgress = actionInProgress,
    )
    val actions = FlashScreenActions(
        onBack = dropUnlessResumed { if (backEnabled) navigator.pop() },
        onSaveLog = saveLog(logContent, scope) { showMessage(it) },
        onReboot = {
            actionInProgress = true
            scope.launch {
                withContext(Dispatchers.IO) {
                    reboot(if (softReboot) "soft_reboot" else "")
                }
            }
        },
        onClose = dropUnlessResumed { navigator.pop() },
        onConfirmJailbreakWarning = { if (isWarningPending()) flashingEnabled = true },
        onDismissJailbreakWarning = dropUnlessResumed {
            if (isWarningPending()) {
                warningDismissed = true
                navigator.pop()
            }
        },
    )

    when (uiMode) {
        UiMode.Miuix -> FlashScreenMiuix(state, actions)
        UiMode.Material -> FlashScreenMaterial(state, actions, snackbarHost)
    }

    if (showRiskDialog && riskReports.isNotEmpty()) {
        val hasCritical = riskReports.any { it.hasCritical }
        val accent = if (hasCritical) Color(0xFFFF453A) else Color(0xFFFF9F0A)
        val titleText = if (hasCritical) "高危模块预警" else "隐匿冲突预警"

        if (uiMode == UiMode.Miuix) {
            val onSurface = MiuixTheme.colorScheme.onSurface
            val subColor = MiuixTheme.colorScheme.onSurfaceVariantSummary
            GlassDialog(
                backdrop = LocalPageBackdrop.current,
                show = true,
                title = titleText,
                onDismissRequest = {
                    showRiskDialog = false
                    navigator.pop()
                },
                content = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            riskReports.forEach { report ->
                                Text(
                                    text = "${report.moduleName} ${report.moduleVersion}".trim(),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = onSurface,
                                )
                                report.findings.forEach { f ->
                                    val col = if (f.severity == ModuleRiskSeverity.CRITICAL) Color(0xFFFF453A) else Color(0xFFFF9F0A)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(col.copy(alpha = 0.12f))
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Text("${f.title} (${f.sourceFile})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = col)
                                        Text(f.detail, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = subColor)
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            GlassDialogButton(
                                onClick = {
                                    showRiskDialog = false
                                    navigator.pop()
                                },
                                modifier = Modifier.weight(1f),
                            ) { Text("取消", style = MiuixTheme.textStyles.button) }
                            GlassDialogButton(
                                onClick = {
                                    showRiskDialog = false
                                    flashingEnabled = true
                                },
                                modifier = Modifier.weight(1f),
                            ) { Text("继续刷入", style = MiuixTheme.textStyles.button, color = accent) }
                        }
                    }
                },
            )
        } else {
            val onSurface = MaterialTheme.colorScheme.onSurface
            val subColor = MaterialTheme.colorScheme.onSurfaceVariant
            androidx.compose.material3.AlertDialog(
                onDismissRequest = {
                    showRiskDialog = false
                    navigator.pop()
                },
                title = { Text(titleText, color = onSurface) },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        riskReports.forEach { report ->
                            Text(
                                text = "${report.moduleName} ${report.moduleVersion}".trim(),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = onSurface,
                            )
                            report.findings.forEach { f ->
                                val col = if (f.severity == ModuleRiskSeverity.CRITICAL) Color(0xFFFF453A) else Color(0xFFFF9F0A)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(col.copy(alpha = 0.12f))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text("${f.title} (${f.sourceFile})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = col)
                                    Text(f.detail, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = subColor)
                                }
                            }
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        showRiskDialog = false
                        navigator.pop()
                    }) { Text("取消") }
                },
                confirmButton = {
                    TextButton(onClick = {
                        showRiskDialog = false
                        flashingEnabled = true
                    }) { Text("继续刷入", color = accent) }
                },
            )
        }
    }
}
