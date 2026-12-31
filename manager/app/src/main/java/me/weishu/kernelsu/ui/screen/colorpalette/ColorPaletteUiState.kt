package me.weishu.kernelsu.ui.screen.colorpalette

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import com.materialkolor.dynamiccolor.ColorSpec
import me.weishu.kernelsu.ui.screen.settings.SettingsUiState
import me.weishu.kernelsu.ui.theme.AnimeArtChannel
import me.weishu.kernelsu.ui.theme.ColorMode
import me.weishu.kernelsu.ui.theme.KacThemePreset
import me.weishu.kernelsu.ui.theme.KacUiSkin
import me.weishu.kernelsu.ui.theme.PaletteStyle
import me.weishu.kernelsu.ui.util.KacLauncherIcon

@Immutable
data class ColorPaletteUiState(
    val uiState: SettingsUiState,
    val currentColorMode: ColorMode,
    val currentPaletteStyle: PaletteStyle,
    val currentColorSpec: ColorSpec.SpecVersion,
)

@Immutable
data class ColorPaletteScreenActions(
    val onBack: () -> Unit,
    val onSetUiMode: (String) -> Unit,
    val onSelectUiSkin: (Context, KacUiSkin) -> Unit,
    val onApplyPreset: (KacThemePreset) -> Unit,
    val onSelectAnimeChannel: (AnimeArtChannel) -> Unit,
    val onFetchAnimeWallpaper: (Context) -> Unit,
    val onFetchAnimeHomeBanner: (Context) -> Unit,
    val onPickLocalHomeBanner: (Context, Uri) -> Unit,
    val onClearHomeBanner: (Context) -> Unit,
    val onPickCustomFont: (Context, Uri) -> Unit,
    val onClearCustomFont: (Context) -> Unit,
    val onSetLauncherIcon: (Context, KacLauncherIcon) -> Unit,
    val onSetThemeMode: (Int) -> Unit,
    val onSetMiuixMonet: (Boolean) -> Unit,
    val onSetMiuixPureBlack: (Boolean) -> Unit,
    val onSetKeyColor: (Int) -> Unit,
    val onSetColorMode: (ColorMode) -> Unit,
    val onSetColorStyle: (String) -> Unit,
    val onSetColorSpec: (String) -> Unit,
    val onPickCustomBackground: (Context, Uri) -> Unit,
    val onClearCustomBackground: (Context) -> Unit,
    val onSetCardBackgroundAlphaPercent: (Int) -> Unit,
    val onSetCustomBackgroundBlurPercent: (Int) -> Unit,
    val onSetCustomBackgroundScrimPercent: (Int) -> Unit,
    val onResetThemeToDefault: (Context) -> Unit,
    val onExportThemeConfig: (Context, Uri) -> Unit,
    val onImportThemeConfig: (Context, Uri) -> Unit,
    val onSetEnableBlur: (Boolean) -> Unit,
    val onSetEnableFloatingBottomBar: (Boolean) -> Unit,
    val onSetEnableNavigationBadge: (Boolean) -> Unit,
    val onSetEnablePredictiveBack: (Boolean) -> Unit,
    val onSetEnableSwipeDismiss: (Boolean) -> Unit,
    val onSetPagerInterceptionMode: (Int) -> Unit,
    val onSetPageScale: (Float) -> Unit,
    val onSetModuleDescriptionMaxLines: (Int) -> Unit,
)
