package me.weishu.kernelsu.ui.component.bottombar

import androidx.annotation.StringRes
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import me.weishu.kernelsu.ui.navigation3.LocalNavigator
import me.weishu.kernelsu.ui.navigation3.Route
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.weishu.kernelsu.Natives
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.LocalMainPagerState
import me.weishu.kernelsu.ui.component.FloatingBottomBar
import me.weishu.kernelsu.ui.component.FloatingBottomBarItem
import me.weishu.kernelsu.ui.theme.LocalEnableFloatingBottomBar
import top.yukonga.miuix.kmp.basic.Badge
import top.yukonga.miuix.kmp.basic.BadgedBox
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.NavigationItem
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.AppSettings
import top.yukonga.miuix.kmp.icon.symbol.FolderFill
import top.yukonga.miuix.kmp.icon.symbol.HomeScreen
import top.yukonga.miuix.kmp.icon.symbol.OuterScreenApps
import top.yukonga.miuix.kmp.icon.symbol.PrivacySecurity
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun BottomBarMiuix(
    blurBackdrop: LayerBackdrop?,
    backdrop: Backdrop,
    navigationBadge: NavigationBadgeState,
    modifier: Modifier,
) {
    val fullFeatured = Natives.isFullFeatured()
    if (!fullFeatured) return

    val mainState = LocalMainPagerState.current
    val navigator = LocalNavigator.current
    val enableFloatingBottomBar = LocalEnableFloatingBottomBar.current

    val items = BottomBarDestination.entries.map { destination ->
        NavigationItem(
            label = stringResource(destination.label),
            icon = destination.icon,
        )
    }
    val guardedModifier = modifier.pointerInput(Unit) {
        detectTapGestures { }
    }
    val bottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        .let { inset -> if (inset != 0.dp) 8.dp + inset else 28.dp }
    val folderIcon = remember { MiuixIcons.Symbol.FolderFill.toImageVector() }
    val mappedSelected = if (mainState.selectedPage >= 2) mainState.selectedPage + 1 else mainState.selectedPage
    if (!enableFloatingBottomBar) {
        GlassNavigationBar(
            items = buildList {
                items.forEachIndexed { index, item ->
                    if (index == 2) {
                        add(
                            GlassNavigationItem(
                                icon = folderIcon,
                                label = "文件",
                            )
                        )
                    }
                    add(
                        GlassNavigationItem(
                            icon = item.icon,
                            label = item.label,
                            badge = rememberNavigationBadge(index, navigationBadge),
                        )
                    )
                }
            },
            selectedIndex = mappedSelected,
            onSelect = { tapped ->
                if (tapped == 2) {
                    navigator.push(Route.FileBox)
                } else {
                    mainState.animateToPage(if (tapped > 2) tapped - 1 else tapped)
                }
            },
            backdrop = blurBackdrop.takeIf { isRuntimeShaderSupported() },
            modifier = guardedModifier.padding(horizontal = 16.dp).widthIn(max = 440.dp),
        )
    } else {
        // 5 equal tabs integrated directly into the Liquid Glass bar: 主页 · 超级用户 · 文件 · 模块 · 设置
        val fiveItems = buildList<Triple<String, ImageVector, Int?>> {
            items.forEachIndexed { index, item ->
                if (index == 2) add(Triple("文件", folderIcon, null))
                add(Triple(item.label, item.icon, index))
            }
        }
        FloatingBottomBar(
            modifier = guardedModifier
                .padding(start = 16.dp, end = 16.dp, bottom = bottomPadding),
            selectedIndex = mappedSelected,
            onSelected = { visualIdx ->
                if (visualIdx == 2) {
                    navigator.push(Route.FileBox)
                } else {
                    mainState.animateToPage(if (visualIdx > 2) visualIdx - 1 else visualIdx)
                }
            },
            backdrop = backdrop,
            tabsCount = fiveItems.size,
            isBlurEnabled = isRuntimeShaderSupported(),
            actionTabIndex = 2,
        ) { activateTab ->
            fiveItems.forEachIndexed { visualIdx, (label, iconVec, pageIdx) ->
                val isSelected = pageIdx != null && mainState.selectedPage == pageIdx
                FloatingBottomBarItem(
                    selected = isSelected,
                    onClick = {
                        if (visualIdx == 2) {
                            navigator.push(Route.FileBox)
                        } else {
                            activateTab(visualIdx)
                        }
                    },
                    modifier = Modifier.defaultMinSize(minWidth = 60.dp)
                ) {
                    val badge = if (pageIdx != null) navigationBadgeFor(pageIdx, navigationBadge, floating = true) else null
                    val icon: @Composable () -> Unit = {
                        Icon(
                            imageVector = iconVec,
                            contentDescription = label,
                        )
                    }
                    if (badge != null) {
                        BadgedBox(badge = { badge() }) { icon() }
                    } else {
                        icon()
                    }
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible
                    )
                }
            }
        }
    }
}

enum class BottomBarDestination(
    @get:StringRes val label: Int,
    val icon: ImageVector,
) {
    Home(R.string.home, MiuixIcons.Symbol.HomeScreen.toImageVector()),
    SuperUser(R.string.superuser, MiuixIcons.Symbol.PrivacySecurity.toImageVector()),
    Module(R.string.module, MiuixIcons.Symbol.OuterScreenApps.toImageVector(weight = SymbolWeights.Max)),
    Setting(R.string.settings, MiuixIcons.Symbol.AppSettings.toImageVector())
}

@Composable
internal fun rememberNavigationBadge(index: Int, state: NavigationBadgeState): (@Composable () -> Unit)? {
    if (index != BottomBarDestination.SuperUser.ordinal && index != BottomBarDestination.Module.ordinal) return null
    val currentState by rememberUpdatedState(state)
    return remember(index) { { navigationBadgeFor(index, currentState)?.invoke() } }
}

internal fun navigationBadgeFor(
    index: Int,
    state: NavigationBadgeState,
    floating: Boolean = false,
): (@Composable () -> Unit)? {
    val badge = badgeFor(index, state) ?: return null
    return when (badge.tone) {
        BadgeTone.Alert -> {
            {
                Badge {
                    Text(badge.count.toString())
                }
            }
        }

        BadgeTone.Accent -> {
            {
                Badge(
                    containerColor = if (floating) MiuixTheme.colorScheme.primaryContainer else MiuixTheme.colorScheme.primary,
                    contentColor = if (floating) MiuixTheme.colorScheme.onPrimaryContainer else MiuixTheme.colorScheme.onPrimary,
                ) {
                    Text(badge.count.toString())
                }
            }
        }
    }
}
