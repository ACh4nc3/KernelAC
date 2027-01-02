package me.weishu.kernelsu.ui.screen.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import me.weishu.kernelsu.Natives
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.component.WarningLevel
import me.weishu.kernelsu.ui.component.dialog.rememberConfirmDialog
import me.weishu.kernelsu.ui.component.material.ExpressiveScaffold
import me.weishu.kernelsu.ui.component.material.TonalCard
import me.weishu.kernelsu.ui.component.material.expressiveTopAppBarColors
import me.weishu.kernelsu.ui.component.rebootlistpopup.RebootListPopup
import me.weishu.kernelsu.ui.theme.KacUiSkin
import me.weishu.kernelsu.ui.theme.LocalBackgroundImagePath
import me.weishu.kernelsu.ui.theme.LocalKacUiSkin
import me.weishu.kernelsu.ui.theme.isInDarkTheme
import me.weishu.kernelsu.ui.theme.kacSkinCard
import me.weishu.kernelsu.ui.theme.kacSkinShape
import me.weishu.kernelsu.ui.theme.rememberKacWallpaperBitmap
import me.weishu.kernelsu.ui.util.KacEnvReport
import me.weishu.kernelsu.ui.util.KacMigrationInfo
import me.weishu.kernelsu.ui.util.KacMigrationPhase
import me.weishu.kernelsu.ui.util.KacMigrationUiState

private val MatEmeraldLight = Color(0xFF28A745)
private val MatEmeraldDark = Color(0xFF34C759)
private val MatAmberLight = Color(0xFFD98218)
private val MatAmberDark = Color(0xFFFF9F0A)
private val MatCrimsonDark = Color(0xFFFF453A)

@Composable
fun HomePagerMaterial(
    state: HomeUiState,
    actions: HomeActions,
    bottomInnerPadding: Dp,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    var showShieldDetail by remember { mutableStateOf(false) }

    ExpressiveScaffold(
        topBar = { TopBar(scrollBehavior = scrollBehavior) },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
        ) {
            val isLandscapeTablet = maxWidth >= 840.dp
            val isPortraitTablet = maxWidth in 600.dp..839.dp
            val containerMaxWidth = when {
                isLandscapeTablet -> 920.dp
                isPortraitTablet -> 580.dp
                else -> Dp.Unspecified
            }
            val outerPad = when {
                isLandscapeTablet -> 24.dp
                isPortraitTablet -> 20.dp
                else -> 16.dp
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (containerMaxWidth != Dp.Unspecified) Modifier.widthIn(max = containerMaxWidth) else Modifier)
                        .padding(horizontal = outerPad, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (state.homeBannerPath.isNotEmpty()) {
                        HomeAnimeBannerCardMaterial(
                            path = state.homeBannerPath,
                            updatedAt = state.homeBannerUpdatedAt,
                            height = if (isLandscapeTablet) 210.dp else 176.dp,
                        )
                    }

                    if (state.migrationInfo.eligible) {
                        MigrationPromptCardMaterial(
                            info = state.migrationInfo,
                            onClick = actions.onOpenMigrationConfirm,
                        )
                    }
                    if (state.checkUpdateEnabled) {
                        UpdateCard(state = state, actions = actions)
                    }
                    if (state.showManagerPrBuildWarning) {
                        WarningCard(stringResource(id = R.string.home_pr_build_warning), level = WarningLevel.Notice)
                    } else if (state.showKernelPrBuildWarning) {
                        WarningCard(stringResource(id = R.string.home_pr_kernel_warning), level = WarningLevel.Notice)
                    }
                    if (state.showGkiWarning) {
                        WarningCard(stringResource(id = R.string.home_gki_warning), level = WarningLevel.Notice)
                    }
                    if (state.requiresNewKernel) {
                        WarningCard(
                            stringResource(
                                id = if (state.canInstallKernelUpdate) R.string.require_kernel_version else R.string.require_kernel_version_gki
                            ),
                            onClick = if (state.canInstallKernelUpdate) actions.onInstallClick else null
                        )
                    }
                    if (state.requiresNewManager) {
                        WarningCard(stringResource(id = R.string.require_manager_version))
                    }
                    if (state.showLkmUpdate) {
                        WarningCard(
                            message = stringResource(R.string.home_lkm_update_available),
                            level = WarningLevel.Notice,
                            onClick = actions.onInstallClick,
                        )
                    }
                    if (state.showRootWarning) {
                        WarningCard(stringResource(id = R.string.grant_root_failed))
                    }

                    if (isLandscapeTablet) {
                        if (state.isKacEnvGuardEnabled) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                HeroAnchorMaterial(
                                    state = state,
                                    actions = actions,
                                    modifier = Modifier
                                        .weight(5f)
                                        .fillMaxHeight(),
                                )
                                ShieldSummaryMaterial(
                                    envReport = state.envReport,
                                    columns = 3,
                                    onOpenDetail = { showShieldDetail = true },
                                    onOpenShieldScope = actions.onOpenShieldScope,
                                    modifier = Modifier
                                        .weight(7f)
                                        .fillMaxHeight(),
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                RuntimeOverviewMaterial(
                                    state = state,
                                    actions = actions,
                                    modifier = Modifier
                                        .weight(5f)
                                        .fillMaxHeight(),
                                )
                                DeviceKernelMaterial(
                                    systemInfo = state.systemInfo,
                                    twoColumns = true,
                                    modifier = Modifier
                                        .weight(7f)
                                        .fillMaxHeight(),
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                HeroAnchorMaterial(
                                    state = state,
                                    actions = actions,
                                    modifier = Modifier
                                        .weight(5f)
                                        .fillMaxHeight(),
                                )
                                RuntimeOverviewMaterial(
                                    state = state,
                                    actions = actions,
                                    modifier = Modifier
                                        .weight(7f)
                                        .fillMaxHeight(),
                                )
                            }
                            DeviceKernelMaterial(
                                systemInfo = state.systemInfo,
                                twoColumns = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            SupportCardMaterial(
                                onOpenGitHub = { actions.onOpenUrl("https://github.com/ACh4nc3/KernelAC") },
                                modifier = Modifier
                                    .weight(5f)
                                    .fillMaxHeight(),
                            )
                            TelegramChannelCardMaterial(
                                onOpenTelegram = actions.onOpenTelegram,
                                onOpenAbout = actions.onOpenAbout,
                                modifier = Modifier
                                    .weight(7f)
                                    .fillMaxHeight(),
                            )
                        }
                    } else {
                        HeroAnchorMaterial(
                            state = state,
                            actions = actions,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (state.isKacEnvGuardEnabled) {
                            ShieldSummaryMaterial(
                                envReport = state.envReport,
                                columns = if (isPortraitTablet) 3 else 2,
                                onOpenDetail = { showShieldDetail = true },
                                onOpenShieldScope = actions.onOpenShieldScope,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        RuntimeOverviewMaterial(
                            state = state,
                            actions = actions,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        DeviceKernelMaterial(
                            systemInfo = state.systemInfo,
                            twoColumns = isPortraitTablet,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        SupportCardMaterial(
                            onOpenGitHub = { actions.onOpenUrl("https://github.com/ACh4nc3/KernelAC") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        TelegramChannelCardMaterial(
                            onOpenTelegram = actions.onOpenTelegram,
                            onOpenAbout = actions.onOpenAbout,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Spacer(
                        Modifier.height(
                            bottomInnerPadding + 24.dp + if (!Natives.isFullFeatured())
                                WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() else 0.dp
                        )
                    )
                }
            }
        }
    }

    if (showShieldDetail) {
        ShieldDetailDialogMaterial(
            envReport = state.envReport,
            shieldActionState = state.shieldActionState,
            onRunShieldClick = actions.onRunShieldClick,
            onOpenShieldScope = {
                showShieldDetail = false
                actions.onOpenShieldScope()
            },
            onDismiss = { showShieldDetail = false },
        )
    }

    if (state.migrationState.phase != KacMigrationPhase.IDLE) {
        MigrationDialogMaterial(
            info = state.migrationInfo,
            migrationState = state.migrationState,
            onStart = actions.onStartMigration,
            onDismiss = actions.onDismissMigration,
            onReboot = actions.onRebootAfterMigration,
        )
    }
}

@Composable
private fun UpdateCard(
    state: HomeUiState,
    actions: HomeActions,
) {
    val newVersion = state.latestVersionInfo
    val title = stringResource(id = R.string.module_changelog)
    val updateText = stringResource(id = R.string.module_update)

    AnimatedVisibility(
        visible = state.hasUpdate,
        enter = fadeIn() + expandVertically(),
        exit = shrinkVertically() + fadeOut()
    ) {
        val updateDialog = rememberConfirmDialog(onConfirm = { actions.onOpenUrl(newVersion.downloadUrl) })
        WarningCard(
            message = stringResource(id = R.string.new_version_available, newVersion.versionCode),
            level = WarningLevel.Notice
        ) {
            if (newVersion.changelog.isEmpty()) {
                actions.onOpenUrl(newVersion.downloadUrl)
            } else {
                updateDialog.showConfirm(
                    title = title,
                    content = newVersion.changelog,
                    markdown = true,
                    confirm = updateText
                )
            }
        }
    }
}

@Composable
private fun TopBar(
    scrollBehavior: TopAppBarScrollBehavior? = null
) {
    LargeFlexibleTopAppBar(
        title = { Text(stringResource(R.string.app_name)) },
        actions = { RebootListPopup() },
        colors = expressiveTopAppBarColors(),
        windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        scrollBehavior = scrollBehavior
    )
}

@Composable
private fun HeroAnchorMaterial(
    state: HomeUiState,
    actions: HomeActions,
    modifier: Modifier = Modifier,
) {
    val isDark = isInDarkTheme()
    val uiSkin = LocalKacUiSkin.current
    val isWorking = state.ksuVersion != null
    val isGkiUninstalled = !isWorking && state.kernelVersion.isGKI()
    val accent = when {
        uiSkin.isAcg && isWorking -> uiSkin.accentColor
        isWorking -> MatEmeraldDark
        isGkiUninstalled -> MatAmberDark
        else -> MatCrimsonDark
    }
    val heroBg = when (uiSkin) {
        KacUiSkin.NATIVE -> if (isDark) Color(0xFF16181C) else Color(0xFF141418)
        KacUiSkin.SAKURA_GLASS -> Color(0xFF281222).copy(alpha = 0.78f)
        KacUiSkin.STARRAIL_HUD -> Color(0xFF0E1A36).copy(alpha = 0.80f)
        KacUiSkin.NEON_MIKU -> Color(0xFF0A1D24).copy(alpha = 0.80f)
    }

    val modePill = when {
        isWorking -> {
            val mode = when (state.lkmMode) {
                true -> "LKM"
                false -> "GKI"
                null -> "KAC"
            }
            "$mode · ${state.ksuVersion}"
        }
        isGkiUninstalled -> "GKI ${state.kernelVersion.major}.${state.kernelVersion.patchLevel}"
        else -> stringResource(R.string.home_unsupported)
    }

    val title = when {
        isWorking -> buildString {
            append(stringResource(R.string.home_working))
            if (state.isSafeMode) append(" · ${stringResource(R.string.safe_mode)}")
            if (state.isLateLoadMode) append(" · ${stringResource(R.string.jailbreak_mode)}")
        }
        isGkiUninstalled -> stringResource(R.string.home_not_installed)
        else -> stringResource(R.string.home_unsupported)
    }

    val subtitle = when {
        isWorking -> stringResource(R.string.kac_hero_sub_active)
        isGkiUninstalled -> stringResource(R.string.kac_hero_sub_install)
        else -> stringResource(R.string.home_unsupported_reason)
    }

    val primaryButtonClick: () -> Unit = when {
        isWorking -> actions.onRunShieldClick
        isGkiUninstalled && state.isSELinuxPermissive -> actions.onJailbreakClick
        else -> actions.onInstallClick
    }

    Surface(
        modifier = modifier.kacSkinCard(22.dp),
        color = heroBg,
        contentColor = Color(0xFFF5F5F7),
        shape = kacSkinShape(22.dp),
        onClick = { if (!state.isLateLoadMode) actions.onInstallClick() },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (uiSkin.isAcg) {
                        Brush.linearGradient(
                            colors = listOf(
                                uiSkin.accentColor.copy(alpha = 0.24f),
                                Color.Transparent,
                                uiSkin.secondaryAccent.copy(alpha = 0.16f),
                            )
                        )
                    } else {
                        Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.16f), Color.Transparent),
                            radius = 420f,
                        )
                    }
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_foreground),
                            contentDescription = stringResource(R.string.app_name),
                            modifier = Modifier.size(56.dp),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.5.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
                        Text(
                            text = modePill,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFF5F5F7),
                            maxLines = 1,
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = title,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.3).sp,
                        color = Color(0xFFF5F5F7),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        fontSize = 12.5.sp,
                        color = Color(0xFFF5F5F7).copy(alpha = 0.62f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(kacSkinShape(999.dp))
                            .background(if (isWorking) accent else Color(0xFFF5F5F7))
                            .clickable(
                                enabled = state.shieldActionState != ShieldActionState.RUNNING,
                                onClick = primaryButtonClick,
                            )
                            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
                            .padding(horizontal = 15.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        AnimatedContent(
                            targetState = state.shieldActionState,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "matHeroBtnMorph",
                        ) { actionState ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (actionState == ShieldActionState.RUNNING) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(12.dp),
                                        strokeWidth = 1.8.dp,
                                        color = Color(0xFF111114),
                                    )
                                }
                                val btnLabel = when {
                                    actionState == ShieldActionState.RUNNING -> stringResource(R.string.kac_shield_action_running)
                                    actionState == ShieldActionState.ALL_CLEAR -> stringResource(R.string.kac_shield_action_clear)
                                    actionState == ShieldActionState.HARDENED -> stringResource(R.string.kac_shield_action_fixed)
                                    isWorking -> stringResource(R.string.kac_shield_action_idle)
                                    isGkiUninstalled && state.isSELinuxPermissive -> stringResource(R.string.home_jailbreak)
                                    else -> stringResource(R.string.kac_hero_install_btn)
                                }
                                Text(
                                    text = btnLabel,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF111114),
                                )
                            }
                        }
                    }

                    if (!state.isLateLoadMode) {
                        Text(
                            text = stringResource(R.string.kac_hero_manage),
                            fontSize = 12.sp,
                            color = Color(0xFFF5F5F7).copy(alpha = 0.65f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = actions.onInstallClick)
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShieldSummaryMaterial(
    envReport: KacEnvReport,
    columns: Int,
    onOpenDetail: () -> Unit,
    onOpenShieldScope: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isInDarkTheme()
    val uiSkin = LocalKacUiSkin.current
    val hasCustomBg = LocalBackgroundImagePath.current.isNotEmpty() || uiSkin.isAcg
    val emerald = when {
        uiSkin.isAcg -> uiSkin.accentColor
        else -> MaterialTheme.colorScheme.primary
    }
    val amber = if (isDark) MatAmberDark else MatAmberLight
    val chipBg = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (hasCustomBg) 0.76f else 0.92f)
    val chipShape = kacSkinShape(13.dp)
    val chipBorder = if (uiSkin.isAcg) uiSkin.accentColor.copy(alpha = 0.28f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)

    val badgeText = when {
        !envReport.hasRoot -> stringResource(R.string.kac_shield_standby)
        envReport.allClear -> stringResource(R.string.kac_shield_all_green, envReport.passedChecks, envReport.totalChecks)
        else -> "${envReport.passedChecks}/${envReport.totalChecks}"
    }
    val badgeBg = when {
        !envReport.hasRoot -> chipBg
        envReport.allClear -> emerald.copy(alpha = if (isDark) 0.20f else 0.14f)
        else -> amber.copy(alpha = if (isDark) 0.20f else 0.14f)
    }
    val badgeFg = when {
        !envReport.hasRoot -> MaterialTheme.colorScheme.onSurfaceVariant
        envReport.allClear -> emerald
        else -> amber
    }

    val chips = listOf(
        stringResource(R.string.kac_chip_selinux) to envReport.selinuxHideActive,
        stringResource(R.string.kac_chip_vb) to envReport.verifiedBootPropsOk,
        stringResource(R.string.kac_chip_tmp) to envReport.tmpDirPermOk,
        stringResource(R.string.kac_chip_mount) to envReport.mountDriftClean,
        stringResource(R.string.kac_chip_scene) to envReport.portGuardActive,
        stringResource(R.string.kac_chip_boot) to envReport.bootGuardInstalled,
    )

    Surface(
        modifier = modifier.kacSkinCard(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = kacSkinShape(22.dp),
        onClick = onOpenDetail,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.kac_shield_title),
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Box(
                            modifier = Modifier
                                .clip(kacSkinShape(999.dp))
                                .background(badgeBg)
                                .padding(horizontal = 9.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = badgeText,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = badgeFg,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(kacSkinShape(999.dp))
                            .background(emerald.copy(alpha = if (isDark) 0.18f else 0.13f))
                            .clickable(onClick = onOpenShieldScope)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = if (envReport.protectedAppCount > 0) {
                                stringResource(R.string.kac_shield_scope_pill_count, envReport.protectedAppCount)
                            } else {
                                stringResource(R.string.kac_shield_scope_pill)
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = emerald,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
                Text(
                    text = if (envReport.hasRoot) {
                        stringResource(R.string.kac_shield_engine_summary)
                    } else {
                        stringResource(R.string.kac_shield_engine_summary_inactive)
                    },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                chips.chunked(columns).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        rowItems.forEach { (label, ok) ->
                            val dotColor = when {
                                !envReport.hasRoot -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                ok -> emerald
                                else -> amber
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(chipShape)
                                    .background(chipBg)
                                    .border(0.75.dp, chipBorder, chipShape)
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.5.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RuntimeOverviewMaterial(
    state: HomeUiState,
    actions: HomeActions,
    modifier: Modifier = Modifier,
) {
    val uiSkin = LocalKacUiSkin.current
    val hasCustomBg = LocalBackgroundImagePath.current.isNotEmpty() || uiSkin.isAcg
    val tileBg = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (hasCustomBg) 0.76f else 0.92f)
    val tileShape = kacSkinShape(14.dp)
    val tileBorder = if (uiSkin.isAcg) uiSkin.accentColor.copy(alpha = 0.30f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    val numberColor = if (uiSkin.isAcg) uiSkin.accentColor else MaterialTheme.colorScheme.onSurface
    val selinuxDisplay = when (state.systemInfo.selinuxStatus) {
        "Enforcing" -> stringResource(R.string.selinux_status_enforcing)
        "Permissive" -> stringResource(R.string.selinux_status_permissive)
        "Disabled" -> stringResource(R.string.selinux_status_disabled)
        else -> stringResource(R.string.selinux_status_unknown)
    }
    val seccompDisplay = when (state.systemInfo.seccompStatus) {
        -1 -> stringResource(R.string.seccomp_status_not_supported)
        0 -> stringResource(R.string.seccomp_status_disabled)
        1 -> stringResource(R.string.seccomp_status_strict)
        2 -> stringResource(R.string.seccomp_status_filter)
        else -> stringResource(R.string.seccomp_status_unknown)
    }

    Surface(
        modifier = modifier.kacSkinCard(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = kacSkinShape(22.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.kac_overview_title),
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
            )

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(tileShape)
                        .background(tileBg)
                        .border(0.75.dp, tileBorder, tileShape)
                        .clickable(onClick = actions.onNavigateSuperuser)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (state.isManager) state.superuserCount.toString() else "—",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                        color = numberColor,
                    )
                    Text(
                        text = stringResource(R.string.kac_metric_granted),
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(tileShape)
                        .background(tileBg)
                        .border(0.75.dp, tileBorder, tileShape)
                        .clickable(onClick = actions.onNavigateModules)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (state.isRootAvailable) state.activeModuleCount.toString() else "—",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                        color = numberColor,
                    )
                    Text(
                        text = stringResource(R.string.kac_metric_modules),
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("SELinux", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(selinuxDisplay, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Seccomp", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(seccompDisplay, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
                }
            }
        }
    }
}

@Composable
private fun DeviceKernelMaterial(
    systemInfo: SystemInfo,
    twoColumns: Boolean,
    modifier: Modifier = Modifier,
) {
    val isDark = isInDarkTheme()
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1_400L)
            copied = false
        }
    }

    Surface(
        modifier = modifier.kacSkinCard(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = kacSkinShape(22.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.kac_section_device),
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
            )

            Spacer(Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (twoColumns) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        MatSpecCell(stringResource(R.string.home_device_model), systemInfo.deviceModel, Modifier.weight(1f))
                        MatSpecCell(stringResource(R.string.home_manager_version), systemInfo.managerVersion, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        MatSpecCell(stringResource(R.string.home_kernel), systemInfo.kernelVersion, Modifier.weight(1f))
                        MatSpecCell(stringResource(R.string.kac_android_version_label), systemInfo.androidVersion, Modifier.weight(1f))
                    }
                } else {
                    MatSpecCell(stringResource(R.string.home_device_model), systemInfo.deviceModel)
                    MatSpecCell(stringResource(R.string.home_manager_version), systemInfo.managerVersion)
                    MatSpecCell(stringResource(R.string.home_kernel), systemInfo.kernelVersion)
                    if (systemInfo.androidVersion.isNotEmpty()) {
                        MatSpecCell(stringResource(R.string.kac_android_version_label), systemInfo.androidVersion)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        clipboard.setText(AnnotatedString(systemInfo.fingerprint))
                        copied = true
                    }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(stringResource(R.string.home_fingerprint), fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = systemInfo.fingerprint,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Text(
                    text = stringResource(if (copied) R.string.kac_copied else R.string.kac_copy),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (copied) (if (isDark) MatEmeraldDark else MatEmeraldLight) else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun MatSpecCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@Composable
private fun ShieldDetailDialogMaterial(
    envReport: KacEnvReport,
    shieldActionState: ShieldActionState,
    onRunShieldClick: () -> Unit,
    onOpenShieldScope: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isDark = isInDarkTheme()
    val emerald = if (isDark) MatEmeraldDark else MatEmeraldLight
    val amber = if (isDark) MatAmberDark else MatAmberLight
    val subtitle = when {
        !envReport.hasRoot -> stringResource(R.string.kac_shield_matrix_no_root)
        envReport.allClear -> stringResource(R.string.kac_shield_matrix_subtitle_ok, envReport.passedChecks, envReport.totalChecks)
        else -> stringResource(R.string.kac_shield_matrix_subtitle_warn, envReport.passedChecks, envReport.totalChecks)
    }
    val items = listOf(
        Triple(stringResource(R.string.kac_check_selinux_hide), if (envReport.selinuxHideActive) stringResource(R.string.kac_check_selinux_hide_ok) else stringResource(R.string.kac_check_selinux_hide_warn), envReport.selinuxHideActive),
        Triple(stringResource(R.string.kac_check_tmp_perm), if (envReport.tmpDirPermOk) stringResource(R.string.kac_check_tmp_perm_ok) else stringResource(R.string.kac_check_tmp_perm_warn, envReport.tmpDirPerm.ifEmpty { "—" }), envReport.tmpDirPermOk),
        Triple(stringResource(R.string.kac_check_mount_drift), if (envReport.mountDriftClean) stringResource(R.string.kac_check_mount_drift_ok) else stringResource(R.string.kac_check_mount_drift_warn), envReport.mountDriftClean),
        Triple(stringResource(R.string.kac_check_port_guard), if (!envReport.sceneInstalled && envReport.hasRoot) stringResource(R.string.kac_check_port_guard_na) else if (envReport.portGuardActive) stringResource(R.string.kac_check_port_guard_ok) else stringResource(R.string.kac_check_port_guard_warn), envReport.portGuardActive),
        Triple(stringResource(R.string.kac_check_vb_props), if (envReport.verifiedBootPropsOk) stringResource(R.string.kac_check_vb_props_ok) else stringResource(R.string.kac_check_vb_props_warn), envReport.verifiedBootPropsOk),
        Triple(stringResource(R.string.kac_check_boot_guard), if (envReport.bootGuardInstalled) stringResource(R.string.kac_check_boot_guard_ok) else stringResource(R.string.kac_check_boot_guard_warn), envReport.bootGuardInstalled),
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(stringResource(R.string.kac_shield_sheet_title), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
                    }
                    if (envReport.hasRoot) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(emerald.copy(alpha = if (isDark) 0.18f else 0.12f))
                                .clickable(enabled = shieldActionState != ShieldActionState.RUNNING, onClick = onRunShieldClick)
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = if (shieldActionState == ShieldActionState.RUNNING) stringResource(R.string.kac_shield_action_running) else stringResource(R.string.kac_shield_recheck),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = emerald,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                items.forEachIndexed { idx, (title, detail, ok) ->
                    val dotColor = if (!envReport.hasRoot) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f) else if (ok) emerald else amber
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, fontSize = 14.sp)
                            Text(if (envReport.hasRoot) detail else "—", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (idx < items.lastIndex) {
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(emerald.copy(alpha = if (isDark) 0.18f else 0.12f))
                            .clickable(onClick = onOpenShieldScope)
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.kac_shield_scope_title),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = emerald,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            .clickable(onClick = onDismiss)
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(stringResource(R.string.kac_close), fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun MigrationPromptCardMaterial(
    info: KacMigrationInfo,
    onClick: () -> Unit,
) {
    val isDark = isInDarkTheme()
    val bg = if (isDark) Color(0xFF16181C) else Color(0xFF141418)
    val emerald = MatEmeraldDark

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = bg,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(emerald.copy(alpha = 0.16f), Color.Transparent)
                    )
                )
                .padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(emerald),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.kac_migrate_card_title, info.detectedSource),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                    Text(
                        text = stringResource(R.string.kac_migrate_card_sub),
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.68f),
                        lineHeight = 16.sp,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(emerald)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.kac_migrate_btn),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF0A140D),
                    )
                }
            }
        }
    }
}

@Composable
private fun MigrationDialogMaterial(
    info: KacMigrationInfo,
    migrationState: KacMigrationUiState,
    onStart: () -> Unit,
    onDismiss: () -> Unit,
    onReboot: () -> Unit,
) {
    val isDark = isInDarkTheme()
    val emerald = if (isDark) MatEmeraldDark else MatEmeraldLight
    val amber = if (isDark) MatAmberDark else MatAmberLight
    val logScroll = rememberScrollState()

    LaunchedEffect(migrationState.logs.size) {
        logScroll.animateScrollTo(logScroll.maxValue)
    }

    Dialog(
        onDismissRequest = {
            if (migrationState.phase != KacMigrationPhase.RUNNING) onDismiss()
        }
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(
                                when (migrationState.phase) {
                                    KacMigrationPhase.ERROR -> MatCrimsonDark
                                    KacMigrationPhase.CONFIRM -> if (info.isSupportedKmi) emerald else amber
                                    else -> emerald
                                }
                            )
                    )
                    Text(
                        text = stringResource(R.string.kac_migrate_dialog_title),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Spacer(Modifier.height(14.dp))

                if (migrationState.phase == KacMigrationPhase.CONFIRM) {
                    if (info.isSupportedKmi) {
                        Text(
                            text = stringResource(
                                R.string.kac_migrate_confirm_desc,
                                info.detectedSource,
                                info.targetPartition,
                                info.currentKmi.ifEmpty { "GKI" },
                            ),
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                        )
                    } else {
                        Text(
                            text = stringResource(
                                R.string.kac_migrate_unsupported_kmi,
                                info.currentKmi.ifEmpty { "Unknown" },
                            ),
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp,
                            color = amber,
                        )
                    }
                } else {
                    if (migrationState.phase == KacMigrationPhase.RUNNING) {
                        Row(
                            modifier = Modifier.padding(bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = emerald,
                            )
                            Text(
                                text = stringResource(R.string.kac_migrate_running),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = emerald,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                            .padding(12.dp)
                            .verticalScroll(logScroll),
                    ) {
                        Text(
                            text = migrationState.logs.joinToString("\n"),
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                    if (migrationState.phase == KacMigrationPhase.ERROR && !migrationState.errorMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = migrationState.errorMessage,
                            fontSize = 12.5.sp,
                            color = MatCrimsonDark,
                            lineHeight = 18.sp,
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                when (migrationState.phase) {
                    KacMigrationPhase.CONFIRM -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                    .clickable(onClick = onDismiss)
                                    .padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(stringResource(R.string.kac_migrate_cancel), fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                            }
                            if (info.isSupportedKmi) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(emerald)
                                        .clickable(onClick = onStart)
                                        .padding(vertical = 11.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = stringResource(R.string.kac_migrate_start),
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF0A140D),
                                    )
                                }
                            }
                        }
                    }

                    KacMigrationPhase.SUCCESS -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(0.7f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                    .clickable(onClick = onDismiss)
                                    .padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(stringResource(R.string.kac_close), fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1.3f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(emerald)
                                    .clickable(onClick = onReboot)
                                    .padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.kac_migrate_done_reboot),
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF0A140D),
                                )
                            }
                        }
                    }

                    KacMigrationPhase.ERROR -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .clickable(onClick = onDismiss)
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(stringResource(R.string.kac_close), fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                        }
                    }

                    else -> Unit
                }
            }
        }
    }
}

@Composable
private fun SupportCardMaterial(
    onOpenGitHub: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isInDarkTheme()
    val uiSkin = LocalKacUiSkin.current
    val amber = if (uiSkin.isAcg) uiSkin.secondaryAccent else if (isDark) MatAmberDark else MatAmberLight

    Surface(
        modifier = modifier.kacSkinCard(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = kacSkinShape(22.dp),
        onClick = onOpenGitHub,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(amber.copy(alpha = if (isDark) 0.16f else 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = null,
                    tint = amber,
                    modifier = Modifier.size(19.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.kac_support_card_title),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.kac_support_card_desc),
                    fontSize = 12.sp,
                    lineHeight = 16.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = stringResource(R.string.kac_support_card_btn),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun TelegramChannelCardMaterial(
    onOpenTelegram: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isInDarkTheme()
    val uiSkin = LocalKacUiSkin.current
    val emerald = if (uiSkin.isAcg) uiSkin.accentColor else MaterialTheme.colorScheme.primary

    Surface(
        modifier = modifier.kacSkinCard(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = kacSkinShape(22.dp),
        onClick = onOpenTelegram,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(emerald.copy(alpha = if (isDark) 0.16f else 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = null,
                    tint = emerald,
                    modifier = Modifier.size(19.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.kac_telegram_card_title),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.kac_telegram_card_desc),
                    fontSize = 12.sp,
                    lineHeight = 16.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(emerald.copy(alpha = if (isDark) 0.18f else 0.12f))
                        .clickable(onClick = onOpenTelegram)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.kac_telegram_card_btn),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = emerald,
                        maxLines = 1,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        .clickable(onClick = onOpenAbout)
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.kac_about_btn),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun WarningCard(
    message: String,
    level: WarningLevel = WarningLevel.Error,
    onClick: (() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
) {
    val containerColor = when (level) {
        WarningLevel.Error -> MaterialTheme.colorScheme.errorContainer
        WarningLevel.Notice -> MaterialTheme.colorScheme.tertiaryContainer
    }
    val content = @Composable {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.contentColorFor(containerColor),
                modifier = if (action != null) Modifier.weight(1f).padding(end = 8.dp) else Modifier,
            )
            action?.invoke()
        }
    }
    if (onClick != null) {
        TonalCard(containerColor = containerColor, onClick = onClick, content = content)
    } else {
        TonalCard(containerColor = containerColor, content = content)
    }
}

@Composable
private fun HomeAnimeBannerCardMaterial(
    path: String,
    updatedAt: Long,
    height: Dp,
) {
    val bitmap = rememberKacWallpaperBitmap(path, updatedAt) ?: return
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .kacSkinCard(22.dp),
        shape = kacSkinShape(22.dp),
        color = Color.Transparent,
    ) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
