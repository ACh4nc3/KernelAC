package me.weishu.kernelsu.ui.screen.home

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.weishu.kernelsu.Natives
import me.weishu.kernelsu.R
import me.weishu.kernelsu.magica.MagicaService
import me.weishu.kernelsu.ui.LocalMainPagerState
import me.weishu.kernelsu.ui.LocalUiMode
import me.weishu.kernelsu.ui.UiMode
import me.weishu.kernelsu.ui.component.dialog.rememberLoadingDialog
import me.weishu.kernelsu.ui.navigation3.Navigator
import me.weishu.kernelsu.ui.navigation3.Route
import me.weishu.kernelsu.ui.util.DownloadCompletionAction
import me.weishu.kernelsu.ui.util.DownloadManager
import me.weishu.kernelsu.ui.util.KacRootFileEngine
import me.weishu.kernelsu.ui.util.reboot
import me.weishu.kernelsu.ui.viewmodel.HomeViewModel
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun HomePager(
    navigator: Navigator,
    bottomInnerPadding: Dp,
    isCurrentPage: Boolean = true,
) {
    val viewModel = viewModel<HomeViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val loadingDialog = rememberLoadingDialog()
    val scope = rememberCoroutineScope()
    val mainPagerState = LocalMainPagerState.current
    if (isCurrentPage) {
        LifecycleResumeEffect(viewModel) {
            viewModel.refresh()
            onPauseOrDispose { }
        }
    }

    val actions = HomeActions(
        onInstallClick = { navigator.push(Route.Install) },
        onOpenUrl = { url ->
            if (url.endsWith(".apk", ignoreCase = true)) {
                val fileName = url.substringAfterLast('/').ifBlank { "KernelAC_update.apk" }
                Toast.makeText(context, "开始下载 $fileName…", Toast.LENGTH_SHORT).show()
                DownloadManager.enqueue(
                    context = context,
                    url = url,
                    fileName = fileName,
                    mimeType = "application/vnd.android.package-archive",
                    completionAction = DownloadCompletionAction.OPEN_FILE,
                    onCompleted = { uri ->
                        scope.launch {
                            val res = withContext(Dispatchers.IO) {
                                KacRootFileEngine.installDownloadedUpdateApk(context, uri)
                            }
                            res.fold(
                                onSuccess = { mode ->
                                    when (mode) {
                                        "root_self" -> Toast.makeText(context, "下载完成，正在通过 Root 自动覆盖更新…", Toast.LENGTH_SHORT).show()
                                        "root_done" -> Toast.makeText(context, "安装成功", Toast.LENGTH_SHORT).show()
                                        "need_permission" -> Toast.makeText(context, "请开启「安装未知应用」权限后再次点击更新", Toast.LENGTH_LONG).show()
                                    }
                                },
                                onFailure = {
                                    uriHandler.openUri(url)
                                }
                            )
                        }
                    },
                )
            } else {
                uriHandler.openUri(url)
            }
        },
        onJailbreakClick = {
            loadingDialog.showLoading()
            context.startService(Intent(context, MagicaService::class.java))
            // Manager will be force-stopped and restarted by late-load on success.
            // If that doesn't happen within timeout, jailbreak likely failed.
            scope.launch(Dispatchers.IO) {
                delay(30_000.milliseconds)
                withContext(Dispatchers.Main) {
                    loadingDialog.hide()
                    Toast.makeText(context, R.string.jailbreak_timeout, Toast.LENGTH_LONG).show()
                }
            }
        },
        onRunShieldClick = {
            if (uiState.isRootAvailable) {
                viewModel.runOneTapShield()
            } else if (!uiState.isLateLoadMode) {
                navigator.push(Route.Install)
            }
        },
        onNavigateSuperuser = {
            if (Natives.isFullFeatured()) {
                mainPagerState.animateToPage(1)
            }
        },
        onNavigateModules = {
            if (Natives.isFullFeatured()) {
                mainPagerState.animateToPage(2)
            }
        },
        onOpenShieldScope = {
            navigator.push(Route.ShieldScope)
        },
        onOpenMigrationConfirm = viewModel::openMigrationConfirm,
        onStartMigration = viewModel::startMigration,
        onDismissMigration = viewModel::dismissMigration,
        onRebootAfterMigration = { reboot() },
        onOpenTelegram = {
            val tgIntent = Intent(Intent.ACTION_VIEW, Uri.parse("tg://resolve?domain=MidzysNest")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(tgIntent) }
                .onFailure { uriHandler.openUri("https://t.me/MidzysNest") }
        },
        onOpenAbout = {
            navigator.push(Route.About)
        },
        onDismissSuitePrompt = viewModel::dismissSuitePrompt,
    )

    when (LocalUiMode.current) {
        UiMode.Miuix -> HomePagerMiuix(
            state = uiState,
            actions = actions,
            bottomInnerPadding = bottomInnerPadding,
        )

        UiMode.Material -> HomePagerMaterial(
            state = uiState,
            actions = actions,
            bottomInnerPadding = bottomInnerPadding,
        )
    }
}
