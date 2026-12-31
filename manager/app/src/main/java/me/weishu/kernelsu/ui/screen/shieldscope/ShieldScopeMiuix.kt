package me.weishu.kernelsu.ui.screen.shieldscope

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.component.AppIconImage
import me.weishu.kernelsu.ui.theme.LocalBackgroundImagePath
import me.weishu.kernelsu.ui.theme.LocalEnableBlur
import me.weishu.kernelsu.ui.theme.LocalKacUiSkin
import me.weishu.kernelsu.ui.theme.isInDarkTheme
import me.weishu.kernelsu.ui.theme.kacSkinCard
import me.weishu.kernelsu.ui.theme.kacSkinCornerRadius
import me.weishu.kernelsu.ui.util.KeyboxCertKind
import me.weishu.kernelsu.ui.util.KeyboxCrlStatus
import me.weishu.kernelsu.ui.util.overScrollTopAppBar
import me.weishu.kernelsu.ui.util.rememberBlurBackdrop
import me.weishu.kernelsu.ui.util.rememberEffectiveBackdrop
import me.weishu.kernelsu.ui.viewmodel.ShieldAppItem
import me.weishu.kernelsu.ui.viewmodel.ShieldFilterMode
import me.weishu.kernelsu.ui.viewmodel.ShieldScopeUiState
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private val ShieldEmeraldDark = Color(0xFF34C759)
private val ShieldEmeraldLight = Color(0xFF1F9D4C)
private val ShieldAmberDark = Color(0xFFFFB340)
private val ShieldHeroBg = Color(0xFF141418)
private val ShieldHeroOledBg = Color(0xFF16181C)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShieldScopeScreenMiuix(
    state: ShieldScopeUiState,
    actions: ShieldScopeActions,
) {
    val scrollBehavior = MiuixScrollBehavior()
    val enableBlur = LocalEnableBlur.current
    val backdrop = rememberBlurBackdrop(enableBlur)
    val effectiveBackdrop = rememberEffectiveBackdrop(backdrop)
    val isDark = isInDarkTheme()
    val hasCustomBg = LocalBackgroundImagePath.current.isNotEmpty() || LocalKacUiSkin.current.isAcg
    val emerald = if (isDark) ShieldEmeraldDark else ShieldEmeraldLight
    val cardBg = colorScheme.surfaceContainer
    val fieldBg = colorScheme.secondaryContainer.copy(alpha = if (hasCustomBg) 0.72f else 0.90f)

    Scaffold(
        topBar = {
            GlassTopAppBar(
                backdrop = effectiveBackdrop,
                progressiveBlur = true,
                title = stringResource(R.string.kac_shield_scope_title),
                navigationIcon = {
                    GlassIconButton(onClick = actions.onBack) {
                        Icon(
                            modifier = Modifier.size(26.dp),
                            imageVector = MiuixIcons.Symbol.ChevronBackward.toImageVector(),
                            tint = colorScheme.onSurface,
                            contentDescription = null,
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        popupHost = {},
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
            contentAlignment = Alignment.TopCenter,
        ) {
            val containerMaxWidth = when {
                maxWidth >= 840.dp -> 820.dp
                maxWidth >= 600.dp -> 600.dp
                else -> Dp.Unspecified
            }
            val horizontalPad = if (maxWidth >= 840.dp) 24.dp else 16.dp
            val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (containerMaxWidth != Dp.Unspecified) Modifier.widthIn(max = containerMaxWidth) else Modifier)
                    .scrollEndHaptic()
                    .overScrollTopAppBar(scrollBehavior)
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(
                    start = horizontalPad,
                    end = horizontalPad,
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    bottom = navBottom + 28.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // 1. Obsidian Engine Summary Card
                item(key = "engine_header") {
                    val engine = state.engineStatus
                    val heroBg = (if (isDark) ShieldHeroOledBg else ShieldHeroBg).copy(alpha = if (hasCustomBg) 0.86f else 1f)
                    val accent = if (engine.nativeStealthEnabled && engine.hasRoot) ShieldEmeraldDark else ShieldAmberDark

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .kacSkinCard(22.dp),
                        cornerRadius = kacSkinCornerRadius(22.dp),
                        colors = CardDefaults.defaultColors(color = heroBg, contentColor = Color(0xFFF5F5F7)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(accent.copy(alpha = 0.16f), Color.Transparent),
                                        radius = 460f,
                                    )
                                )
                                .padding(18.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.5.dp)
                                                    .clip(CircleShape)
                                                    .background(accent)
                                            )
                                            Text(
                                                text = stringResource(R.string.kac_shield_scope_engine_title),
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFFF5F5F7),
                                            )
                                        }
                                        Text(
                                            text = stringResource(R.string.kac_shield_scope_engine_sub),
                                            fontSize = 12.sp,
                                            color = Color(0xFFF5F5F7).copy(alpha = 0.65f),
                                            modifier = Modifier.padding(top = 3.dp),
                                        )
                                    }
                                    Switch(
                                        checked = engine.nativeStealthEnabled,
                                        onCheckedChange = actions.onToggleNativeStealth,
                                        enabled = engine.hasRoot,
                                    )
                                }

                                // Active built-in & optional bridge layer badges
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    LayerBadge(stringResource(R.string.kac_layer_selinux), engine.selinuxHideActive)
                                    LayerBadge(stringResource(R.string.kac_layer_props), engine.verifiedBootAligned)
                                    LayerBadge(stringResource(R.string.kac_layer_umount), engine.kernelUmountActive)
                                    LayerBadge(stringResource(R.string.kac_layer_avc), engine.nativeStealthEnabled)
                                    if (engine.hmaDetected) {
                                        LayerBadge(stringResource(R.string.kac_layer_hma_sync), true)
                                    }
                                    if (engine.trickyStoreDetected) {
                                        LayerBadge(stringResource(R.string.kac_layer_tee_sync), true)
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = stringResource(R.string.kac_shield_scope_protected_count, state.shieldedCount),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = ShieldEmeraldDark,
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(Color.White.copy(alpha = 0.12f))
                                            .clickable(
                                                enabled = engine.hasRoot && !state.isCleaningTools,
                                                onClick = actions.onCleanToolFootprint,
                                            )
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                    ) {
                                        AnimatedContent(
                                            targetState = state.isCleaningTools to state.lastCleanedCount,
                                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                                            label = "cleanToolState",
                                        ) { (cleaning, cleanedCount) ->
                                            val label = when {
                                                cleaning -> stringResource(R.string.kac_shield_cleaning_tools)
                                                cleanedCount != null -> stringResource(R.string.kac_shield_cleaned_tools, cleanedCount)
                                                else -> stringResource(R.string.kac_shield_clean_tools)
                                            }
                                            Text(
                                                text = label,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = Color(0xFFF5F5F7),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 1.5. Cloud Shield Suite Auto-Initializer & Keybox Card
                item(key = "cloud_suite") {
                    CloudSuiteCardMiuix(
                        state = state,
                        actions = actions,
                        cardBg = cardBg,
                        fieldBg = fieldBg,
                        emerald = emerald,
                        isDark = isDark,
                    )
                }

                // 2. Search & Filter Strip
                item(key = "search_filter") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val searchRadius = kacSkinCornerRadius(16.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(searchRadius))
                                .background(fieldBg)
                                .kacSkinCard(16.dp)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicTextField(
                                value = state.searchQuery,
                                onValueChange = actions.onSearchQueryChange,
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = colorScheme.onSurface,
                                    fontSize = 14.sp,
                                ),
                                cursorBrush = SolidColor(emerald),
                                modifier = Modifier.weight(1f),
                                decorationBox = { innerTextField ->
                                    if (state.searchQuery.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.kac_shield_search_hint),
                                            fontSize = 14.sp,
                                            color = colorScheme.onSurfaceVariantSummary,
                                        )
                                    }
                                    innerTextField()
                                }
                            )
                            if (state.searchQuery.isNotEmpty()) {
                                Text(
                                    text = stringResource(R.string.kac_shield_clear),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { actions.onSearchQueryChange("") }
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilterPill(
                                label = stringResource(R.string.kac_shield_filter_all, state.totalUserApps),
                                selected = state.filterMode == ShieldFilterMode.ALL,
                                emerald = emerald,
                                unselectedBg = fieldBg,
                                onClick = { actions.onFilterModeChange(ShieldFilterMode.ALL) },
                            )
                            FilterPill(
                                label = stringResource(R.string.kac_shield_filter_protected, state.shieldedCount),
                                selected = state.filterMode == ShieldFilterMode.SHIELDED_ONLY,
                                emerald = emerald,
                                unselectedBg = fieldBg,
                                onClick = { actions.onFilterModeChange(ShieldFilterMode.SHIELDED_ONLY) },
                            )
                            Spacer(Modifier.weight(1f))
                            FilterPill(
                                label = stringResource(R.string.kac_shield_filter_system),
                                selected = state.showSystemApps,
                                emerald = emerald,
                                unselectedBg = fieldBg,
                                onClick = actions.onToggleShowSystemApps,
                            )
                        }
                    }
                }

                // 3. Loading / Empty / App Rows
                if (state.isLoading) {
                    item(key = "loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(size = 28.dp)
                        }
                    }
                } else if (state.visibleApps.isEmpty()) {
                    item(key = "empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.kac_shield_empty),
                                fontSize = 14.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }
                } else {
                    items(
                        items = state.visibleApps,
                        key = { it.app.packageName },
                    ) { item ->
                        ShieldAppRowMiuix(
                            item = item,
                            cardBg = cardBg,
                            emerald = emerald,
                            isDark = isDark,
                            enabled = state.engineStatus.hasRoot,
                            onToggle = { actions.onToggleAppShield(item) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CloudSuiteCardMiuix(
    state: ShieldScopeUiState,
    actions: ShieldScopeActions,
    cardBg: Color,
    fieldBg: Color,
    emerald: Color,
    isDark: Boolean,
) {
    val suite = state.suiteReport
    val amber = ShieldAmberDark
    val statusBg = when {
        !suite.hasRoot -> fieldBg
        suite.allCoreReady -> emerald.copy(alpha = if (isDark) 0.18f else 0.12f)
        else -> amber.copy(alpha = if (isDark) 0.18f else 0.12f)
    }
    val statusFg = when {
        !suite.hasRoot -> colorScheme.onSurfaceVariantSummary
        suite.allCoreReady -> emerald
        else -> amber
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .kacSkinCard(20.dp),
        cornerRadius = kacSkinCornerRadius(20.dp),
        colors = CardDefaults.defaultColors(color = cardBg, contentColor = colorScheme.onSurface),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.kac_suite_title),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(statusBg)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = if (suite.allCoreReady) {
                                stringResource(R.string.kac_suite_core_ready)
                            } else {
                                "${suite.activeCount}/${suite.totalCount}"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = statusFg,
                        )
                    }
                    if (suite.nativeTeeIntact) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(emerald.copy(alpha = if (isDark) 0.18f else 0.12f))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.kac_jailbreak_native_tee_badge),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = emerald,
                            )
                        }
                    }
                }

                if (suite.hasRoot) {
                    val primaryText = when {
                        state.isSuiteBusy -> stringResource(R.string.kac_suite_working)
                        else -> stringResource(R.string.kac_suite_tune_btn)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(emerald.copy(alpha = if (isDark) 0.18f else 0.12f))
                            .clickable(
                                enabled = !state.isSuiteBusy,
                                onClick = actions.onAutoTuneSuite,
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = primaryText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = emerald,
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                suite.components.forEach { comp ->
                    val dot = when {
                        !suite.hasRoot -> colorScheme.onSurfaceVariantSummary.copy(alpha = 0.35f)
                        comp.satisfied -> emerald
                        else -> amber
                    }
                    val label = when {
                        comp.skippedForNativeTee -> "${comp.component.displayName} · ${stringResource(R.string.kac_suite_native_tee_skip)}"
                        comp.active -> comp.component.displayName
                        comp.installed -> "${comp.component.displayName} · 未启用"
                        else -> "${comp.component.displayName} · 安装"
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(fieldBg)
                            .clickable(
                                enabled = suite.hasRoot && !state.isSuiteBusy && !comp.satisfied,
                                onClick = { actions.onInstallComponent(comp.component) },
                            )
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.5.dp)
                                .clip(CircleShape)
                                .background(dot)
                        )
                        Text(
                            text = label,
                            fontSize = 11.5.sp,
                            color = colorScheme.onSurface,
                        )
                    }
                }
            }

            val redAlert = Color(0xFFFF453A)
            if (suite.nativeTeeIntact) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.kac_keybox_native_tee_ok),
                        fontSize = 12.sp,
                        color = emerald,
                        modifier = Modifier.weight(1f),
                    )
                    if (state.suiteNeedsReboot) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(amber.copy(alpha = if (isDark) 0.22f else 0.16f))
                                .clickable(onClick = actions.onRebootDevice)
                                .padding(horizontal = 11.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.kac_suite_reboot_now),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = amber,
                            )
                        }
                    }
                }
            } else {
                val health = suite.keyboxHealth
                val kbText = if (!suite.keyboxExists) {
                    stringResource(R.string.kac_keybox_missing)
                } else if (health.parsed) {
                    val kindText = when (health.certKind) {
                        KeyboxCertKind.OEM_HARDWARE -> stringResource(R.string.kac_kb_kind_oem)
                        KeyboxCertKind.RKP_GREEN -> stringResource(R.string.kac_kb_kind_rkp_green)
                        KeyboxCertKind.RKP_ORANGE -> stringResource(R.string.kac_kb_kind_rkp_orange)
                        KeyboxCertKind.UNKNOWN -> "Keybox"
                    }
                    val expiryText = if (health.isExpired) {
                        stringResource(R.string.kac_kb_expired, health.validUntilText)
                    } else {
                        stringResource(R.string.kac_kb_days_left, health.daysRemaining)
                    }
                    val crlText = when (health.crlStatus) {
                        KeyboxCrlStatus.CLEAN -> " · ${stringResource(R.string.kac_kb_crl_clean)}"
                        KeyboxCrlStatus.REVOKED -> " · ${stringResource(R.string.kac_kb_crl_revoked)}"
                        KeyboxCrlStatus.CHECK_FAILED -> " · ${stringResource(R.string.kac_kb_crl_err)}"
                        KeyboxCrlStatus.UNCHECKED -> ""
                    }
                    "$kindText · $expiryText$crlText"
                } else {
                    stringResource(R.string.kac_keybox_ready, (suite.keyboxSizeBytes / 1024L).coerceAtLeast(1L))
                }
                val kbColor = when {
                    !suite.keyboxExists -> amber
                    health.parsed && (health.isExpired || health.crlStatus == KeyboxCrlStatus.REVOKED) -> redAlert
                    health.parsed && health.certKind == KeyboxCertKind.RKP_ORANGE -> amber
                    health.parsed && health.crlStatus == KeyboxCrlStatus.CLEAN -> emerald
                    else -> colorScheme.onSurfaceVariantSummary
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = kbText,
                        fontSize = 12.sp,
                        color = kbColor,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (state.suiteNeedsReboot) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(amber.copy(alpha = if (isDark) 0.22f else 0.16f))
                                    .clickable(onClick = actions.onRebootDevice)
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.kac_suite_reboot_now),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = amber,
                                )
                            }
                        }
                        if (suite.keyboxExists) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(fieldBg)
                                    .clickable(
                                        enabled = suite.hasRoot && !state.isCheckingKeyboxCrl && !state.isSuiteBusy,
                                        onClick = actions.onCheckKeyboxCrl,
                                    )
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    text = stringResource(
                                        if (state.isCheckingKeyboxCrl) R.string.kac_kb_checking_crl
                                        else R.string.kac_kb_check_crl
                                    ),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colorScheme.onSurface,
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(fieldBg)
                                .clickable(
                                    enabled = suite.hasRoot && !state.isSuiteBusy,
                                    onClick = actions.onImportKeybox,
                                )
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.kac_keybox_import),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            if (!state.suiteStatusMessage.isNullOrEmpty()) {
                val msg = state.suiteStatusMessage
                val isErr = msg.contains("失败") || msg.contains("警告") || msg.contains("吊销") || msg.contains("无法")
                Text(
                    text = msg,
                    fontSize = 11.5.sp,
                    color = if (isErr) redAlert else emerald,
                )
            }
        }
    }
}

@Composable
private fun LayerBadge(label: String, active: Boolean) {
    val dot = if (active) ShieldEmeraldDark else Color.White.copy(alpha = 0.35f)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White.copy(alpha = if (active) 0.11f else 0.06f))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(5.5.dp)
                .clip(CircleShape)
                .background(dot)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = Color(0xFFF5F5F7).copy(alpha = if (active) 0.92f else 0.55f),
        )
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    emerald: Color,
    unselectedBg: Color,
    onClick: () -> Unit,
) {
    val isDark = isInDarkTheme()
    val bg = if (selected) emerald.copy(alpha = if (isDark) 0.26f else 0.18f).compositeOver(colorScheme.surfaceContainer) else unselectedBg
    val fg = if (selected) emerald else colorScheme.onSurfaceVariantSummary
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = fg,
        )
    }
}

@Composable
private fun ShieldAppRowMiuix(
    item: ShieldAppItem,
    cardBg: Color,
    emerald: Color,
    isDark: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .kacSkinCard(18.dp),
        cornerRadius = kacSkinCornerRadius(18.dp),
        colors = CardDefaults.defaultColors(color = cardBg, contentColor = colorScheme.onSurface),
        onClick = { if (enabled) onToggle() },
        showIndication = enabled,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIconImage(
                packageInfo = item.app.packageInfo,
                label = item.app.label,
                modifier = Modifier.size(40.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = item.app.label,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (item.isShielded) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(emerald.copy(alpha = if (isDark) 0.20f else 0.13f))
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.kac_shield_badge_on),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = emerald,
                            )
                        }
                    }
                }
                Text(
                    text = item.app.packageName,
                    fontSize = 11.5.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Switch(
                checked = item.isShielded,
                onCheckedChange = { if (enabled) onToggle() },
                enabled = enabled,
            )
        }
    }
}
