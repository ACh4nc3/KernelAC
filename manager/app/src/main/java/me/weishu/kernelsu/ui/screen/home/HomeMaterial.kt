package me.weishu.kernelsu.ui.screen.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.weishu.kernelsu.KernelVersion
import me.weishu.kernelsu.Natives
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.component.WarningLevel
import me.weishu.kernelsu.ui.component.dialog.rememberConfirmDialog
import me.weishu.kernelsu.ui.component.material.ExpressiveScaffold
import me.weishu.kernelsu.ui.component.material.SegmentedColumn
import me.weishu.kernelsu.ui.component.material.SegmentedListItem
import me.weishu.kernelsu.ui.component.material.TonalCard
import me.weishu.kernelsu.ui.component.material.expressiveTopAppBarColors
import me.weishu.kernelsu.ui.component.rebootlistpopup.RebootListPopup
import me.weishu.kernelsu.ui.component.statustag.StatusTag
import me.weishu.kernelsu.ui.theme.isInDarkTheme
import me.weishu.kernelsu.ui.util.KacEnvReport
import me.weishu.kernelsu.ui.util.module.LatestVersionInfo

private val MatEmeraldLight = Color(0xFF28A745)
private val MatEmeraldDark = Color(0xFF34C759)
private val MatAmberLight = Color(0xFFD98218)
private val MatAmberDark = Color(0xFFFF9F0A)
private val MatCrimsonLight = Color(0xFFD93829)
private val MatCrimsonDark = Color(0xFFFF453A)

@Composable
fun HomePagerMaterial(
    state: HomeUiState,
    actions: HomeActions,
    bottomInnerPadding: Dp,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    ExpressiveScaffold(
        topBar = { TopBar(scrollBehavior = scrollBehavior) },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .padding(innerPadding)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
        ) {
            val isWide = maxWidth >= 680.dp
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = if (isWide) 20.dp else 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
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

                HeroShieldCardMaterial(state = state, actions = actions)

                GalleryMetricsStripMaterial(state = state, actions = actions)

                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        EnvironmentShieldMatrixMaterial(
                            envReport = state.envReport,
                            shieldActionState = state.shieldActionState,
                            onRunShieldClick = actions.onRunShieldClick,
                            modifier = Modifier.weight(1f),
                        )
                        InfoCard(
                            systemInfo = state.systemInfo,
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    EnvironmentShieldMatrixMaterial(
                        envReport = state.envReport,
                        shieldActionState = state.shieldActionState,
                        onRunShieldClick = actions.onRunShieldClick,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    InfoCard(
                        systemInfo = state.systemInfo,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Text(
                    text = stringResource(R.string.kac_colophon, state.systemInfo.managerVersion),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = actions.onOpenAbout)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )

                Spacer(
                    Modifier.height(
                        bottomInnerPadding + if (!Natives.isFullFeatured())
                            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() else 0.dp
                    )
                )
            }
        }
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
private fun HeroShieldCardMaterial(
    state: HomeUiState,
    actions: HomeActions,
) {
    val isDark = isInDarkTheme()
    val emerald = if (isDark) MatEmeraldDark else MatEmeraldLight
    val amber = if (isDark) MatAmberDark else MatAmberLight
    val crimson = if (isDark) MatCrimsonDark else MatCrimsonLight

    val isWorking = state.ksuVersion != null
    val isGkiUninstalled = !isWorking && state.kernelVersion.isGKI()
    val accentColor = when {
        isWorking -> emerald
        isGkiUninstalled -> amber
        else -> crimson
    }

    val workingMode = when (state.lkmMode) {
        null -> null
        true -> "LKM"
        else -> "GKI"
    }

    val statusTitle = when {
        isWorking -> buildString {
            append(stringResource(R.string.home_working))
            if (state.isSafeMode) append(" · ${stringResource(R.string.safe_mode)}")
            if (state.isLateLoadMode) append(" · ${stringResource(R.string.jailbreak_mode)}")
        }
        isGkiUninstalled -> stringResource(R.string.home_not_installed)
        else -> stringResource(R.string.home_unsupported)
    }

    val statusSubtitle = when {
        isWorking -> {
            val ver = "${state.ksuVersion}-${state.kernelUAPIVersion}"
            if (workingMode != null) "$workingMode · $ver" else ver
        }
        isGkiUninstalled -> stringResource(R.string.home_click_to_install)
        else -> stringResource(R.string.home_unsupported_reason)
    }

    val cardBg = MaterialTheme.colorScheme.surfaceContainerLow

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = cardBg,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(22.dp),
        onClick = {
            if (!state.isLateLoadMode) {
                actions.onInstallClick()
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(modifier = Modifier.size(52.dp)) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF111114)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_foreground),
                            contentDescription = stringResource(R.string.app_name),
                            modifier = Modifier.size(66.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(cardBg)
                            .padding(2.5.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = statusTitle,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.3).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (state.showCustomLkmBadge) {
                            StatusTag(
                                label = stringResource(R.string.home_lkm_custom),
                                contentColor = emerald,
                                backgroundColor = emerald.copy(alpha = 0.14f),
                            )
                        }
                    }
                    Text(
                        text = statusSubtitle,
                        fontSize = 13.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (!state.isLateLoadMode) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.kac_tagline),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                )

                if (isGkiUninstalled && state.isSELinuxPermissive) {
                    Button(
                        onClick = actions.onJailbreakClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) {
                        Text(stringResource(R.string.home_jailbreak))
                    }
                } else {
                    MorphingShieldPillMaterial(
                        shieldActionState = state.shieldActionState,
                        allClear = state.envReport.allClear,
                        hasRoot = state.isRootAvailable,
                        onClick = actions.onRunShieldClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun MorphingShieldPillMaterial(
    shieldActionState: ShieldActionState,
    allClear: Boolean,
    hasRoot: Boolean,
    onClick: () -> Unit,
) {
    val isDark = isInDarkTheme()
    val emerald = if (isDark) MatEmeraldDark else MatEmeraldLight
    val pillBg by animateColorAsState(
        targetValue = when {
            shieldActionState == ShieldActionState.ALL_CLEAR ||
                shieldActionState == ShieldActionState.HARDENED ||
                (shieldActionState == ShieldActionState.IDLE && allClear) ->
                emerald.copy(alpha = if (isDark) 0.22f else 0.13f)
            else -> MaterialTheme.colorScheme.surfaceContainerHighest
        },
        label = "matShieldPillBg",
    )
    val pillFg by animateColorAsState(
        targetValue = when {
            shieldActionState == ShieldActionState.ALL_CLEAR ||
                shieldActionState == ShieldActionState.HARDENED ||
                (shieldActionState == ShieldActionState.IDLE && allClear) -> emerald
            else -> MaterialTheme.colorScheme.onSurface
        },
        label = "matShieldPillFg",
    )

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(pillBg)
            .clickable(enabled = shieldActionState != ShieldActionState.RUNNING, onClick = onClick)
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
            .padding(horizontal = 13.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = shieldActionState,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "matShieldPillContent",
        ) { currentState ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                when (currentState) {
                    ShieldActionState.RUNNING -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(13.dp),
                            strokeWidth = 1.8.dp,
                            color = pillFg,
                        )
                        Text(
                            text = stringResource(R.string.kac_shield_action_running),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = pillFg,
                        )
                    }

                    ShieldActionState.ALL_CLEAR -> {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = pillFg,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(R.string.kac_shield_action_clear),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = pillFg,
                        )
                    }

                    ShieldActionState.HARDENED -> {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = pillFg,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(R.string.kac_shield_action_fixed),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = pillFg,
                        )
                    }

                    ShieldActionState.IDLE -> {
                        Icon(
                            imageVector = if (allClear) Icons.Rounded.VerifiedUser else Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = pillFg,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (allClear) {
                                stringResource(R.string.kac_shield_action_clear)
                            } else if (hasRoot) {
                                stringResource(R.string.kac_shield_action_idle)
                            } else {
                                stringResource(R.string.home_not_installed)
                            },
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = pillFg,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GalleryMetricsStripMaterial(
    state: HomeUiState,
    actions: HomeActions,
) {
    val isDark = isInDarkTheme()
    val emerald = if (isDark) MatEmeraldDark else MatEmeraldLight
    val amber = if (isDark) MatAmberDark else MatAmberLight

    val shieldValue = if (state.envReport.hasRoot) {
        "${state.envReport.passedChecks}/${state.envReport.totalChecks}"
    } else "—"
    val shieldColor = when {
        !state.envReport.hasRoot -> MaterialTheme.colorScheme.onSurfaceVariant
        state.envReport.allClear -> emerald
        else -> amber
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MetricTileMaterial(
            value = shieldValue,
            label = stringResource(R.string.kac_metric_shield),
            valueColor = shieldColor,
            onClick = actions.onRunShieldClick,
            modifier = Modifier.weight(1f),
        )
        MetricTileMaterial(
            value = if (state.isManager) state.superuserCount.toString() else "—",
            label = stringResource(R.string.kac_metric_granted),
            valueColor = MaterialTheme.colorScheme.onSurface,
            onClick = actions.onNavigateSuperuser,
            modifier = Modifier.weight(1f),
        )
        MetricTileMaterial(
            value = if (state.isRootAvailable) state.activeModuleCount.toString() else "—",
            label = stringResource(R.string.kac_metric_modules),
            valueColor = MaterialTheme.colorScheme.onSurface,
            onClick = actions.onNavigateModules,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun MetricTileMaterial(
    value: String,
    label: String,
    valueColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(18.dp),
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = value,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
                color = valueColor,
                maxLines = 1,
            )
            Text(
                text = label,
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EnvironmentShieldMatrixMaterial(
    envReport: KacEnvReport,
    shieldActionState: ShieldActionState,
    onRunShieldClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isInDarkTheme()
    val emerald = if (isDark) MatEmeraldDark else MatEmeraldLight
    val amber = if (isDark) MatAmberDark else MatAmberLight

    val subtitle = when {
        !envReport.hasRoot -> stringResource(R.string.kac_shield_matrix_no_root)
        envReport.allClear -> stringResource(
            R.string.kac_shield_matrix_subtitle_ok,
            envReport.passedChecks,
            envReport.totalChecks,
        )
        else -> stringResource(
            R.string.kac_shield_matrix_subtitle_warn,
            envReport.passedChecks,
            envReport.totalChecks,
        )
    }

    val items = listOf(
        Triple(
            stringResource(R.string.kac_check_selinux_hide),
            if (envReport.selinuxHideActive) stringResource(R.string.kac_check_selinux_hide_ok)
            else stringResource(R.string.kac_check_selinux_hide_warn),
            envReport.selinuxHideActive,
        ),
        Triple(
            stringResource(R.string.kac_check_tmp_perm),
            if (envReport.tmpDirPermOk) stringResource(R.string.kac_check_tmp_perm_ok)
            else stringResource(R.string.kac_check_tmp_perm_warn, envReport.tmpDirPerm.ifEmpty { "—" }),
            envReport.tmpDirPermOk,
        ),
        Triple(
            stringResource(R.string.kac_check_mount_drift),
            if (envReport.mountDriftClean) stringResource(R.string.kac_check_mount_drift_ok)
            else stringResource(R.string.kac_check_mount_drift_warn),
            envReport.mountDriftClean,
        ),
        Triple(
            stringResource(R.string.kac_check_port_guard),
            when {
                !envReport.sceneInstalled && envReport.hasRoot -> stringResource(R.string.kac_check_port_guard_na)
                envReport.portGuardActive -> stringResource(R.string.kac_check_port_guard_ok)
                else -> stringResource(R.string.kac_check_port_guard_warn)
            },
            envReport.portGuardActive,
        ),
        Triple(
            stringResource(R.string.kac_check_accessibility),
            if (envReport.accessibilityClean) stringResource(R.string.kac_check_accessibility_ok)
            else stringResource(R.string.kac_check_accessibility_warn),
            envReport.accessibilityClean,
        ),
        Triple(
            stringResource(R.string.kac_check_boot_guard),
            if (envReport.bootGuardInstalled) stringResource(R.string.kac_check_boot_guard_ok)
            else stringResource(R.string.kac_check_boot_guard_warn),
            envReport.bootGuardInstalled,
        ),
    )

    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(22.dp),
        onClick = {
            if (envReport.hasRoot && !envReport.allClear && shieldActionState != ShieldActionState.RUNNING) {
                onRunShieldClick()
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
            Text(
                text = stringResource(R.string.kac_shield_matrix_title),
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))
            items.forEachIndexed { index, (title, detail, ok) ->
                val dotColor = when {
                    !envReport.hasRoot -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    ok -> emerald
                    else -> amber
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (envReport.hasRoot) detail else "—",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (index < items.lastIndex) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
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
    onClick: (() -> Unit)? = null
) {
    val containerColor = when (level) {
        WarningLevel.Error -> MaterialTheme.colorScheme.errorContainer
        WarningLevel.Notice -> MaterialTheme.colorScheme.tertiaryContainer
    }
    val content = @Composable {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.contentColorFor(containerColor)
            )
        }
    }
    if (onClick != null) {
        TonalCard(containerColor = containerColor, onClick = onClick, content = content)
    } else {
        TonalCard(containerColor = containerColor, content = content)
    }
}

@Composable
private fun InfoCard(
    systemInfo: SystemInfo,
    modifier: Modifier = Modifier,
) {
    @Composable
    fun InfoCardItem(
        icon: ImageVector,
        label: String,
        content: String,
        modifier: Modifier = Modifier,
    ) {
        SegmentedListItem(
            modifier = modifier,
            headlineContent = { Text(text = label, style = MaterialTheme.typography.bodyLarge) },
            leadingContent = { Icon(imageVector = icon, contentDescription = label) },
            supportingContent = {
                Text(
                    text = content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        )
    }

    val selinuxDisplay = when (systemInfo.selinuxStatus) {
        "Enforcing" -> stringResource(R.string.selinux_status_enforcing)
        "Permissive" -> stringResource(R.string.selinux_status_permissive)
        "Disabled" -> stringResource(R.string.selinux_status_disabled)
        else -> stringResource(R.string.selinux_status_unknown)
    }
    val seccompDisplay = when (systemInfo.seccompStatus) {
        -1 -> stringResource(R.string.seccomp_status_not_supported)
        0 -> stringResource(R.string.seccomp_status_disabled)
        1 -> stringResource(R.string.seccomp_status_strict)
        2 -> stringResource(R.string.seccomp_status_filter)
        else -> stringResource(R.string.seccomp_status_unknown)
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(13.dp),
    ) {
        SegmentedColumn(modifier = Modifier.fillMaxWidth()) {
            item {
                InfoCardItem(
                    icon = Icons.Filled.Tag,
                    label = stringResource(R.string.home_manager_version),
                    content = systemInfo.managerVersion,
                )
            }
            item {
                InfoCardItem(
                    icon = Icons.Filled.DeveloperBoard,
                    label = stringResource(R.string.home_kernel),
                    content = systemInfo.kernelVersion,
                )
            }
            item {
                InfoCardItem(
                    icon = Icons.Filled.Smartphone,
                    label = stringResource(R.string.home_device_model),
                    content = systemInfo.deviceModel,
                )
            }
            item {
                InfoCardItem(
                    icon = Icons.Filled.Fingerprint,
                    label = stringResource(R.string.home_fingerprint),
                    content = systemInfo.fingerprint,
                )
            }
        }
        SegmentedColumn(modifier = Modifier.fillMaxWidth()) {
            item {
                InfoCardItem(
                    icon = Icons.Filled.Security,
                    label = stringResource(R.string.home_selinux_status),
                    content = selinuxDisplay,
                )
            }
            item {
                InfoCardItem(
                    icon = Icons.Filled.FilterList,
                    label = stringResource(R.string.home_seccomp_status),
                    content = seccompDisplay,
                )
            }
        }
    }
}

private val previewSystemInfo = SystemInfo(
    kernelVersion = "6.1.141-android14-11-o-g9f7acd01cdbc",
    managerVersion = "3.2.0 (32779-1)",
    deviceModel = "OnePlus Pad Pro",
    fingerprint = "OnePlus/OPD2404/OP5D0DL1:16/BQ2A/release-keys",
    selinuxStatus = "Enforcing",
    seccompStatus = 2
)

private val previewUriHandler = object : UriHandler {
    override fun openUri(uri: String) {}
}

@Preview(name = "Home Material Activated", showBackground = true)
@Composable
private fun HomeScreenActivatedPreview() {
    CompositionLocalProvider(LocalUriHandler provides previewUriHandler) {
        val state = HomeUiState(
            kernelVersion = KernelVersion(6, 1, 141),
            ksuVersion = 32779,
            lkmMode = true,
            isLkmBundled = true,
            isManager = true,
            isManagerPrBuild = false,
            isKernelPrBuild = false,
            requiresNewKernel = false,
            requiresNewManager = false,
            isRootAvailable = true,
            isSafeMode = false,
            isLateLoadMode = false,
            checkUpdateEnabled = false,
            latestVersionInfo = LatestVersionInfo(),
            currentManagerVersionCode = 32779,
            systemInfo = previewSystemInfo,
            kernelUAPIVersion = 1,
            managerUAPIVersion = 1,
            envReport = KacEnvReport(
                hasRoot = true,
                selinuxHideActive = true,
                tmpDirPerm = "771",
                tmpDirPermOk = true,
                mountDriftClean = true,
                sceneInstalled = true,
                portGuardActive = true,
                accessibilityClean = true,
                bootGuardInstalled = true,
            ),
            superuserCount = 6,
            activeModuleCount = 4,
        )
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            HeroShieldCardMaterial(state = state, actions = HomeActions({}, {}))
            GalleryMetricsStripMaterial(state = state, actions = HomeActions({}, {}))
            EnvironmentShieldMatrixMaterial(
                envReport = state.envReport,
                shieldActionState = state.shieldActionState,
                onRunShieldClick = {},
            )
        }
    }
}
