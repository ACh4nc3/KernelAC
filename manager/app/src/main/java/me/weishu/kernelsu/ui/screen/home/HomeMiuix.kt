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
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRestorer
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
import me.weishu.kernelsu.ui.component.bottombar.LocalRailCenterObstructionStart
import me.weishu.kernelsu.ui.component.bottombar.LocalRailTitleAlpha
import me.weishu.kernelsu.ui.component.bottombar.miuixPageHorizontalInsets
import me.weishu.kernelsu.ui.component.bottombar.miuixPageTopBarInsets
import me.weishu.kernelsu.ui.component.dialog.rememberConfirmDialog
import me.weishu.kernelsu.ui.component.miuix.WarningCard
import me.weishu.kernelsu.ui.component.rebootlistpopup.RebootListPopupMiuix
import me.weishu.kernelsu.ui.component.statustag.StatusTag
import me.weishu.kernelsu.ui.theme.LocalEnableBlur
import me.weishu.kernelsu.ui.theme.isInDarkTheme
import me.weishu.kernelsu.ui.util.KacEnvReport
import me.weishu.kernelsu.ui.util.module.LatestVersionInfo
import me.weishu.kernelsu.ui.util.overScrollTopAppBar
import me.weishu.kernelsu.ui.util.rememberBlurBackdrop
import me.weishu.kernelsu.ui.util.shouldShowSplitPane
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Filter
import top.yukonga.miuix.kmp.icon.symbol.FingerprintFacePassword
import top.yukonga.miuix.kmp.icon.symbol.PhoneBackupRestore
import top.yukonga.miuix.kmp.icon.symbol.Processor
import top.yukonga.miuix.kmp.icon.symbol.Security2
import top.yukonga.miuix.kmp.icon.symbol.Tags
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.isDynamicColor
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private val KacEmeraldLight = Color(0xFF28A745)
private val KacEmeraldDark = Color(0xFF34C759)
private val KacAmberLight = Color(0xFFD98218)
private val KacAmberDark = Color(0xFFFF9F0A)
private val KacCrimsonLight = Color(0xFFD93829)
private val KacCrimsonDark = Color(0xFFFF453A)

@Composable
fun HomePagerMiuix(
    state: HomeUiState,
    actions: HomeActions,
    bottomInnerPadding: Dp,
) {
    val scrollBehavior = MiuixScrollBehavior()
    val enableBlur = LocalEnableBlur.current
    val backdrop = rememberBlurBackdrop(enableBlur)
    Scaffold(
        topBar = {
            TopBar(
                scrollBehavior = scrollBehavior,
                backdrop = backdrop,
            )
        },
        popupHost = { },
        contentWindowInsets = miuixPageHorizontalInsets()
    ) { innerPadding ->
        Box(modifier = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier) {
            BoxWithConstraints(modifier = Modifier.fillMaxHeight()) {
                val isWide = maxWidth >= 680.dp
                LazyColumn(
                    modifier = Modifier
                        .focusRestorer()
                        .fillMaxHeight()
                        .scrollEndHaptic()
                        .overScrollTopAppBar(scrollBehavior)
                        .nestedScroll(scrollBehavior.nestedScrollConnection)
                        .padding(horizontal = if (isWide) 20.dp else 14.dp),
                    contentPadding = innerPadding,
                    overscrollEffect = null,
                ) {
                    item {
                        Column(
                            modifier = Modifier.padding(top = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            WarningCardsSection(state = state, actions = actions)

                            HeroShieldCard(
                                state = state,
                                actions = actions,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            GalleryMetricsStrip(
                                state = state,
                                actions = actions,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            if (isWide) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    EnvironmentShieldMatrixCard(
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
                                EnvironmentShieldMatrixCard(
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

                            ColophonFooter(
                                managerVersion = state.systemInfo.managerVersion,
                                onOpenAbout = actions.onOpenAbout,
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
        }
    }
}

@Composable
private fun WarningCardsSection(
    state: HomeUiState,
    actions: HomeActions,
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
}

@Composable
private fun UpdateCard(
    state: HomeUiState,
    actions: HomeActions,
) {
    val newVersion = state.latestVersionInfo
    val title = stringResource(id = R.string.module_changelog)
    val updateText = stringResource(id = R.string.module_update)
    val updateDialog = rememberConfirmDialog(onConfirm = { actions.onOpenUrl(newVersion.downloadUrl) })

    AnimatedVisibility(
        visible = state.hasUpdate,
        enter = fadeIn() + expandVertically(),
        exit = shrinkVertically() + fadeOut()
    ) {
        WarningCard(
            message = stringResource(id = R.string.new_version_available, newVersion.versionCode),
            level = WarningLevel.Notice,
            onClick = {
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
        )
    }
}

@Composable
private fun TopBar(
    scrollBehavior: ScrollBehavior,
    backdrop: LayerBackdrop?,
) {
    GlassTopAppBar(
        expandable = !shouldShowSplitPane(),
        titleAlpha = LocalRailTitleAlpha.current,
        centerObstructionStart = LocalRailCenterObstructionStart.current(),
        contentModifier = Modifier.miuixPageTopBarInsets(),
        defaultWindowInsetsPadding = false,
        backdrop = backdrop,
        progressiveBlur = true,
        title = stringResource(R.string.app_name),
        actions = {
            RebootListPopupMiuix()
        },
        scrollBehavior = scrollBehavior
    )
}

@Composable
private fun HeroShieldCard(
    state: HomeUiState,
    actions: HomeActions,
    modifier: Modifier = Modifier,
) {
    val isDark = isInDarkTheme()
    val emerald = if (isDark) KacEmeraldDark else KacEmeraldLight
    val amber = if (isDark) KacAmberDark else KacAmberLight
    val crimson = if (isDark) KacCrimsonDark else KacCrimsonLight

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

    val cardColor = when {
        isDynamicColor -> colorScheme.surfaceContainer
        isDark -> Color(0xFF1C1C1E)
        else -> Color(0xFFFFFFFF)
    }

    Card(
        modifier = modifier,
        colors = CardDefaults.defaultColors(
            color = cardColor,
            contentColor = colorScheme.onSurface,
        ),
        onClick = {
            if (!state.isLateLoadMode) {
                actions.onInstallClick()
            }
        },
        showIndication = !state.isLateLoadMode,
        pressFeedbackType = PressFeedbackType.Tilt,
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
                // Bespoke KernelAC squircle shield badge with live status dot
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
                            .background(cardColor)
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
                            color = colorScheme.onSurface,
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
                        fontWeight = FontWeight.Normal,
                        color = colorScheme.onSurfaceVariantSummary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (!state.isLateLoadMode) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariantSummary.copy(alpha = 0.65f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Bottom action strip: tagline + morphing One-Tap Shield pill (or Jailbreak button)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.kac_tagline),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                )

                if (isGkiUninstalled && state.isSELinuxPermissive) {
                    TextButton(
                        text = stringResource(R.string.home_jailbreak),
                        onClick = actions.onJailbreakClick,
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                } else {
                    MorphingShieldPill(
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
private fun MorphingShieldPill(
    shieldActionState: ShieldActionState,
    allClear: Boolean,
    hasRoot: Boolean,
    onClick: () -> Unit,
) {
    val isDark = isInDarkTheme()
    val emerald = if (isDark) KacEmeraldDark else KacEmeraldLight
    val pillBg by animateColorAsState(
        targetValue = when {
            shieldActionState == ShieldActionState.ALL_CLEAR || (shieldActionState == ShieldActionState.IDLE && allClear) ->
                emerald.copy(alpha = if (isDark) 0.22f else 0.13f)
            shieldActionState == ShieldActionState.HARDENED ->
                emerald.copy(alpha = if (isDark) 0.24f else 0.15f)
            isDark -> Color(0xFF2C2C2E)
            else -> Color(0xFFE9E9EF)
        },
        label = "shieldPillBg",
    )
    val pillFg by animateColorAsState(
        targetValue = when {
            shieldActionState == ShieldActionState.ALL_CLEAR ||
                shieldActionState == ShieldActionState.HARDENED ||
                (shieldActionState == ShieldActionState.IDLE && allClear) -> emerald
            else -> colorScheme.onSurface
        },
        label = "shieldPillFg",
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
            label = "shieldPillContent",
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
private fun GalleryMetricsStrip(
    state: HomeUiState,
    actions: HomeActions,
    modifier: Modifier = Modifier,
) {
    val isDark = isInDarkTheme()
    val emerald = if (isDark) KacEmeraldDark else KacEmeraldLight
    val amber = if (isDark) KacAmberDark else KacAmberLight
    val cardColor = when {
        isDynamicColor -> colorScheme.surfaceContainer
        isDark -> Color(0xFF1C1C1E)
        else -> Color(0xFFFFFFFF)
    }

    val shieldValue = if (state.envReport.hasRoot) {
        "${state.envReport.passedChecks}/${state.envReport.totalChecks}"
    } else {
        "—"
    }
    val shieldColor = when {
        !state.envReport.hasRoot -> colorScheme.onSurfaceVariantSummary
        state.envReport.allClear -> emerald
        else -> amber
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MetricTile(
            value = shieldValue,
            label = stringResource(R.string.kac_metric_shield),
            valueColor = shieldColor,
            cardColor = cardColor,
            onClick = actions.onRunShieldClick,
            modifier = Modifier.weight(1f),
        )
        MetricTile(
            value = if (state.isManager) state.superuserCount.toString() else "—",
            label = stringResource(R.string.kac_metric_granted),
            valueColor = colorScheme.onSurface,
            cardColor = cardColor,
            onClick = actions.onNavigateSuperuser,
            modifier = Modifier.weight(1f),
        )
        MetricTile(
            value = if (state.isRootAvailable) state.activeModuleCount.toString() else "—",
            label = stringResource(R.string.kac_metric_modules),
            valueColor = colorScheme.onSurface,
            cardColor = cardColor,
            onClick = actions.onNavigateModules,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun MetricTile(
    value: String,
    label: String,
    valueColor: Color,
    cardColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.defaultColors(
            color = cardColor,
            contentColor = colorScheme.onSurface,
        ),
        onClick = onClick,
        pressFeedbackType = PressFeedbackType.Sink,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 15.dp),
            horizontalAlignment = Alignment.Start,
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
                fontWeight = FontWeight.Normal,
                color = colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EnvironmentShieldMatrixCard(
    envReport: KacEnvReport,
    shieldActionState: ShieldActionState,
    onRunShieldClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isInDarkTheme()
    val emerald = if (isDark) KacEmeraldDark else KacEmeraldLight
    val amber = if (isDark) KacAmberDark else KacAmberLight
    val cardColor = when {
        isDynamicColor -> colorScheme.surfaceContainer
        isDark -> Color(0xFF1C1C1E)
        else -> Color(0xFFFFFFFF)
    }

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

    val canTapMatrix = envReport.hasRoot && !envReport.allClear && shieldActionState != ShieldActionState.RUNNING
    Card(
        modifier = modifier,
        colors = CardDefaults.defaultColors(
            color = cardColor,
            contentColor = colorScheme.onSurface,
        ),
        onClick = { if (canTapMatrix) onRunShieldClick() },
        showIndication = canTapMatrix,
        pressFeedbackType = PressFeedbackType.Sink,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.kac_shield_matrix_title),
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        color = colorScheme.onSurfaceVariantSummary,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                !envReport.hasRoot -> colorScheme.onSurfaceVariantSummary.copy(alpha = 0.35f)
                                envReport.allClear -> emerald
                                else -> amber
                            }
                        )
                )
            }

            Spacer(Modifier.height(14.dp))

            items.forEachIndexed { index, (title, detail, ok) ->
                val dotColor = when {
                    !envReport.hasRoot -> colorScheme.onSurfaceVariantSummary.copy(alpha = 0.35f)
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
                            fontWeight = FontWeight.Normal,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (envReport.hasRoot) detail else "—",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = colorScheme.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (index < items.lastIndex) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = colorScheme.onSurface.copy(alpha = if (isDark) 0.08f else 0.06f),
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoCard(
    systemInfo: SystemInfo,
    modifier: Modifier = Modifier,
) {
    val isDark = isInDarkTheme()
    val cardColor = when {
        isDynamicColor -> colorScheme.surfaceContainer
        isDark -> Color(0xFF1C1C1E)
        else -> Color(0xFFFFFFFF)
    }

    @Composable
    fun InfoText(
        icon: ImageVector,
        title: String,
        content: String,
        bottomPadding: Dp = 18.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = bottomPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                modifier = Modifier
                    .padding(end = 12.dp)
                    .size(21.dp),
                tint = colorScheme.onSurface.copy(alpha = 0.8f),
            )
            Column {
                Text(
                    text = title,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Normal,
                    color = colorScheme.onSurface,
                )
                Text(
                    text = content,
                    fontSize = 12.5.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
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
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.defaultColors(color = cardColor, contentColor = colorScheme.onSurface),
        ) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                Text(
                    text = stringResource(R.string.kac_section_device),
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 14.dp),
                )
                InfoText(
                    icon = MiuixIcons.Symbol.Tags.toImageVector(weight = SymbolWeights.Medium),
                    title = stringResource(R.string.home_manager_version),
                    content = systemInfo.managerVersion,
                )
                InfoText(
                    icon = MiuixIcons.Symbol.Processor.toImageVector(weight = SymbolWeights.Medium),
                    title = stringResource(R.string.home_kernel),
                    content = systemInfo.kernelVersion,
                )
                InfoText(
                    icon = MiuixIcons.Symbol.PhoneBackupRestore.toImageVector(weight = SymbolWeights.Medium),
                    title = stringResource(R.string.home_device_model),
                    content = systemInfo.deviceModel,
                )
                InfoText(
                    icon = MiuixIcons.Symbol.FingerprintFacePassword.toImageVector(weight = SymbolWeights.Regular),
                    title = stringResource(R.string.home_fingerprint),
                    content = systemInfo.fingerprint,
                    bottomPadding = 0.dp,
                )
            }
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.defaultColors(color = cardColor, contentColor = colorScheme.onSurface),
        ) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                Text(
                    text = stringResource(R.string.kac_section_security),
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 14.dp),
                )
                InfoText(
                    icon = MiuixIcons.Symbol.Security2.toImageVector(weight = SymbolWeights.Medium),
                    title = stringResource(R.string.home_selinux_status),
                    content = selinuxDisplay,
                )
                InfoText(
                    icon = MiuixIcons.Symbol.Filter.toImageVector(weight = SymbolWeights.Medium),
                    title = stringResource(R.string.home_seccomp_status),
                    content = seccompDisplay,
                    bottomPadding = 0.dp,
                )
            }
        }
    }
}

@Composable
private fun ColophonFooter(
    managerVersion: String,
    onOpenAbout: () -> Unit,
) {
    Text(
        text = stringResource(R.string.kac_colophon, managerVersion),
        fontSize = 12.sp,
        fontWeight = FontWeight.Normal,
        color = colorScheme.onSurfaceVariantSummary.copy(alpha = 0.7f),
        textAlign = TextAlign.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onOpenAbout)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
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

@Preview(name = "Home Activated", showBackground = true)
@Composable
private fun HomeScreenActivatedPreview() {
    CompositionLocalProvider(LocalUriHandler provides previewUriHandler) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val state = previewHomeScreenState(ksuVersion = 32779, lkmMode = true)
            val actions = HomeActions({}, {})
            HeroShieldCard(state = state, actions = actions)
            GalleryMetricsStrip(state = state, actions = actions)
            EnvironmentShieldMatrixCard(
                envReport = state.envReport,
                shieldActionState = state.shieldActionState,
                onRunShieldClick = {},
            )
            InfoCard(systemInfo = previewSystemInfo)
        }
    }
}

private fun previewHomeScreenState(
    ksuVersion: Int?,
    lkmMode: Boolean?,
    isSafeMode: Boolean = false,
    isLateLoadMode: Boolean = false,
    selinuxStatus: String = "Enforcing",
) = HomeUiState(
    kernelVersion = KernelVersion(6, 1, 141),
    ksuVersion = ksuVersion,
    lkmMode = lkmMode,
    isLkmBundled = lkmMode == true,
    isManager = true,
    isManagerPrBuild = false,
    isKernelPrBuild = false,
    requiresNewKernel = false,
    requiresNewManager = false,
    isRootAvailable = ksuVersion != null,
    isSafeMode = isSafeMode,
    isLateLoadMode = isLateLoadMode,
    checkUpdateEnabled = false,
    latestVersionInfo = LatestVersionInfo(),
    currentManagerVersionCode = 32779,
    systemInfo = previewSystemInfo.copy(selinuxStatus = selinuxStatus),
    kernelUAPIVersion = 1,
    managerUAPIVersion = 1,
    envReport = KacEnvReport(
        hasRoot = ksuVersion != null,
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
