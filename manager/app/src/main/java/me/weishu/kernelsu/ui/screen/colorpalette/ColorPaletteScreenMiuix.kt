package me.weishu.kernelsu.ui.screen.colorpalette

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.materialkolor.dynamiccolor.ColorSpec
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.UiMode
import me.weishu.kernelsu.ui.component.miuix.ScaleDialog
import me.weishu.kernelsu.ui.theme.ColorMode
import me.weishu.kernelsu.ui.theme.LocalBackgroundImagePath
import me.weishu.kernelsu.ui.theme.LocalEnableBlur
import me.weishu.kernelsu.ui.theme.LocalKacUiSkin
import me.weishu.kernelsu.ui.theme.PaletteStyle
import me.weishu.kernelsu.ui.theme.kacSkinCard
import me.weishu.kernelsu.ui.theme.kacSkinCornerRadius
import me.weishu.kernelsu.ui.theme.resolveDefaultSeedColor
import me.weishu.kernelsu.ui.util.LocalPageBackdrop
import me.weishu.kernelsu.ui.util.overScrollTopAppBar
import me.weishu.kernelsu.ui.util.rememberBlurBackdrop
import me.weishu.kernelsu.ui.util.rememberEffectiveBackdrop
import me.weishu.kernelsu.ui.util.shouldShowSplitPane
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SliderDefaults
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.textStyles
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import kotlin.math.roundToInt

@Composable
fun ColorPaletteScreenMiuix(
    state: ColorPaletteUiState,
    actions: ColorPaletteScreenActions,
) {
    val scrollBehavior = MiuixScrollBehavior()
    val enableBlurState = LocalEnableBlur.current
    val uiState = state.uiState
    val context = LocalContext.current
    val wide = shouldShowSplitPane()
    val hasCustomBg = LocalBackgroundImagePath.current.isNotEmpty() || LocalKacUiSkin.current.isAcg
    val backdrop = rememberBlurBackdrop(enableBlurState)
    val effectiveTopBackdrop = rememberEffectiveBackdrop(backdrop)
    val isDark = state.currentColorMode.isDark || (state.currentColorMode.isSystem && isSystemInDarkTheme())
    val dynamicSeed = remember(context, isDark) { resolveDefaultSeedColor(context, isDark) }

    // Live drafts so the pinned preview updates smoothly while dragging sliders
    var cardAlphaDraft by remember { mutableFloatStateOf(uiState.cardBackgroundAlphaPercent.toFloat()) }
    var blurDraft by remember { mutableFloatStateOf(uiState.customBackgroundBlurPercent.toFloat()) }
    var scrimDraft by remember { mutableFloatStateOf(uiState.customBackgroundScrimPercent.toFloat()) }
    LaunchedEffect(uiState.cardBackgroundAlphaPercent) {
        cardAlphaDraft = uiState.cardBackgroundAlphaPercent.toFloat()
    }
    LaunchedEffect(uiState.customBackgroundBlurPercent) {
        blurDraft = uiState.customBackgroundBlurPercent.toFloat()
    }
    LaunchedEffect(uiState.customBackgroundScrimPercent) {
        scrimDraft = uiState.customBackgroundScrimPercent.toFloat()
    }

    var selectedCategoryName by rememberSaveable { mutableStateOf(KacThemeCategory.COLORS.name) }
    val selectedCategory = KacThemeCategory.entries.firstOrNull { it.name == selectedCategoryName }
        ?: KacThemeCategory.COLORS
    val listState = rememberLazyListState()
    val pinnedHeader = LocalConfiguration.current.screenHeightDp >= 580

    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let { actions.onPickCustomBackground(context, it) }
    }
    val exportThemeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        uri?.let { actions.onExportThemeConfig(context, it) }
    }
    val importThemeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { actions.onImportThemeConfig(context, it) }
    }
    val pickFontLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { actions.onPickCustomFont(context, it) }
    }
    val pickBannerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let { actions.onPickLocalHomeBanner(context, it) }
    }

    val modeLabel = stringResource(
        when {
            state.currentColorMode.isSystem -> R.string.settings_theme_mode_system
            state.currentColorMode.isAmoled -> R.string.kac_theme_mode_amoled
            state.currentColorMode.isDark -> R.string.settings_theme_mode_dark
            else -> R.string.settings_theme_mode_light
        }
    )

    val previewSpec = KacLivePreviewSpec(
        uiMode = UiMode.Miuix,
        isDark = isDark,
        isPureBlack = uiState.miuixPureBlack,
        primaryColor = colorScheme.primary,
        secondaryContainerColor = colorScheme.secondaryContainer,
        surfaceColor = colorScheme.surface,
        cardColor = colorScheme.surfaceContainer,
        onSurfaceColor = colorScheme.onSurface,
        onPrimaryColor = colorScheme.onPrimary,
        outlineColor = colorScheme.outline,
        backgroundPath = uiState.customBackgroundPath,
        backgroundUpdatedAt = uiState.customBackgroundUpdatedAt,
        homeBannerPath = uiState.homeBannerPath,
        homeBannerUpdatedAt = uiState.homeBannerUpdatedAt,
        cardAlpha = cardAlphaDraft / 100f,
        blurPercent = blurDraft.roundToInt(),
        scrimPercent = scrimDraft.roundToInt(),
        floatingBottomBar = uiState.enableFloatingBottomBar,
        modeLabel = modeLabel,
        styleLabel = if (uiState.miuixMonet) state.currentPaletteStyle.name else "Miuix",
    )

    Scaffold(
        containerColor = if (hasCustomBg) Color.Transparent else colorScheme.surface,
        topBar = {
            GlassTopAppBar(
                backdrop = effectiveTopBackdrop,
                progressiveBlur = true,
                expandable = !wide,
                title = stringResource(R.string.settings_theme),
                navigationIcon = {
                    GlassIconButton(onClick = actions.onBack) {
                        val layoutDirection = LocalLayoutDirection.current
                        Icon(
                            modifier = Modifier.size(28.dp).graphicsLayer {
                                if (layoutDirection == LayoutDirection.Rtl) scaleX = -1f
                            },
                            imageVector = MiuixIcons.Symbol.ChevronBackward.toImageVector(),
                            contentDescription = null,
                            tint = colorScheme.onBackground
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        popupHost = { },
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal)
    ) { innerPadding ->
        val showScaleDialog = rememberSaveable { mutableStateOf(false) }

        Box(modifier = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding()),
            ) {
                if (pinnedHeader) {
                    KacCompactThemePreviewCard(
                        spec = previewSpec,
                        containerColor = colorScheme.surfaceContainer,
                        contentColor = colorScheme.onSurface,
                        secondaryTextColor = colorScheme.onSurfaceVariantSummary,
                        accentColor = colorScheme.primary,
                        onResetClick = { actions.onResetThemeToDefault(context) },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                    val selectedTileBg = colorScheme.primary.copy(alpha = 0.22f).compositeOver(colorScheme.surfaceContainer)
                    KacCategorySelectorGrid(
                        selected = selectedCategory,
                        onSelect = { selectedCategoryName = it.name },
                        wide = wide,
                        containerColor = colorScheme.surfaceContainer,
                        selectedContainerColor = selectedTileBg,
                        contentColor = colorScheme.onSurface,
                        selectedContentColor = colorScheme.primary,
                        outlineColor = colorScheme.outline,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .scrollEndHaptic()
                        .overScrollTopAppBar(scrollBehavior)
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    contentPadding = PaddingValues(top = 6.dp),
                    overscrollEffect = null,
                ) {
                    if (!pinnedHeader) {
                        item(key = "header_inline") {
                            KacCompactThemePreviewCard(
                                spec = previewSpec,
                                containerColor = colorScheme.surfaceContainer,
                                contentColor = colorScheme.onSurface,
                                secondaryTextColor = colorScheme.onSurfaceVariantSummary,
                                accentColor = colorScheme.primary,
                                onResetClick = { actions.onResetThemeToDefault(context) },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                            val selectedTileBg = colorScheme.primary.copy(alpha = 0.22f).compositeOver(colorScheme.surfaceContainer)
                            KacCategorySelectorGrid(
                                selected = selectedCategory,
                                onSelect = { selectedCategoryName = it.name },
                                wide = wide,
                                containerColor = colorScheme.surfaceContainer,
                                selectedContainerColor = selectedTileBg,
                                contentColor = colorScheme.onSurface,
                                selectedContentColor = colorScheme.primary,
                                outlineColor = colorScheme.outline,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            )
                        }
                    }

                    when (selectedCategory) {
                        KacThemeCategory.COLORS -> {
                            item(key = "ui_style") {
                                ThemeSectionTitle(stringResource(R.string.kac_theme_section_ui_style))
                                KacUiStyleSwitcherRow(
                                    currentUiMode = UiMode.Miuix,
                                    onSelectUiMode = actions.onSetUiMode,
                                    containerColor = colorScheme.surfaceContainer,
                                    selectedContainerColor = colorScheme.primary.copy(alpha = 0.22f).compositeOver(colorScheme.surfaceContainer),
                                    contentColor = colorScheme.onSurface,
                                    selectedContentColor = colorScheme.primary,
                                    secondaryTextColor = colorScheme.onSurfaceVariantSummary,
                                    outlineColor = colorScheme.outline,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                )
                            }

                            item(key = "anime_studio") {
                                ThemeSectionTitle(stringResource(R.string.kac_theme_store_title))
                                KacVisualSkinGallery(
                                    selectedSkin = uiState.uiSkin,
                                    isFetching = uiState.isFetchingAnimeArt,
                                    hasHomeBanner = uiState.homeBannerPath.isNotEmpty(),
                                    cardColor = colorScheme.surfaceContainer,
                                    contentColor = colorScheme.onSurface,
                                    accentColor = colorScheme.primary,
                                    outlineColor = colorScheme.outline,
                                    onSelectSkin = { skin -> actions.onSelectUiSkin(context, skin) },
                                    onFetchAnimeWallpaper = { actions.onFetchAnimeWallpaper(context) },
                                    onFetchHomeBanner = { actions.onFetchAnimeHomeBanner(context) },
                                    onPickLocalBanner = {
                                        pickBannerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onClearHomeBanner = { actions.onClearHomeBanner(context) },
                                    onImportFptPack = { importThemeLauncher.launch(arrayOf("*/*")) },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                )
                            }

                            item(key = "presets") {
                                ThemeSectionTitle(stringResource(R.string.kac_theme_section_presets))
                                KacThemePresetCarousel(
                                    currentColorMode = state.currentColorMode,
                                    currentKeyColor = uiState.keyColor,
                                    currentMiuixMonet = uiState.miuixMonet,
                                    currentPaletteStyle = state.currentPaletteStyle,
                                    cardColor = colorScheme.surfaceContainer,
                                    contentColor = colorScheme.onSurface,
                                    accentColor = colorScheme.primary,
                                    outlineColor = colorScheme.outline,
                                    onApplyPreset = actions.onApplyPreset,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                )
                            }

                            item(key = "color_controls") {
                                ThemeSectionTitle(stringResource(R.string.kac_theme_section_swatches))
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
                                        .kacSkinCard(16.dp),
                                    cornerRadius = kacSkinCornerRadius(16.dp),
                                ) {
                                    // 3-mode segmented selector (Follow System / Light / Dark)
                                    val baseMode = if (uiState.themeMode >= 3) uiState.themeMode - 3 else uiState.themeMode
                                    val normalizedMode = if (baseMode in 0..2) baseMode else 2
                                    val modeLabels = listOf(
                                        stringResource(R.string.settings_theme_mode_system),
                                        stringResource(R.string.settings_theme_mode_light),
                                        stringResource(R.string.settings_theme_mode_dark),
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        modeLabels.forEachIndexed { idx, label ->
                                            val active = normalizedMode == idx
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable { actions.onSetThemeMode(idx) },
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (active) colorScheme.primary else colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (active) colorScheme.primary else colorScheme.outline.copy(alpha = 0.16f),
                                                ),
                                            ) {
                                                Text(
                                                    text = label,
                                                    color = if (active) colorScheme.onPrimary else colorScheme.onSurface,
                                                    fontSize = 13.sp,
                                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.padding(vertical = 9.dp),
                                                )
                                            }
                                        }
                                    }

                                    SwitchPreference(
                                        title = stringResource(id = R.string.settings_monet),
                                        checked = uiState.miuixMonet,
                                        onCheckedChange = actions.onSetMiuixMonet,
                                    )
                                    SwitchPreference(
                                        title = stringResource(R.string.settings_theme_pure_black),
                                        summary = stringResource(R.string.settings_theme_pure_black_summary),
                                        checked = uiState.miuixPureBlack,
                                        onCheckedChange = actions.onSetMiuixPureBlack,
                                    )

                                    AnimatedVisibility(visible = uiState.miuixMonet) {
                                        Column {
                                            KacVisualColorSwatchRow(
                                                selectedKeyColor = uiState.keyColor,
                                                dynamicSeedColor = dynamicSeed,
                                                surfaceColor = colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
                                                onSelectKeyColor = actions.onSetKeyColor,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            )
                                            val styles = PaletteStyle.entries
                                            GlassDropdownPreference(
                                                backdrop = LocalPageBackdrop.current,
                                                title = stringResource(R.string.settings_color_style),
                                                items = styles.map { it.name },
                                                selectedIndex = state.currentPaletteStyle.ordinal,
                                                onSelectedIndexChange = { index ->
                                                    actions.onSetColorStyle(styles[index].name)
                                                },
                                            )
                                            val isCmf = state.currentPaletteStyle == PaletteStyle.Cmf
                                            val specs = if (isCmf) listOf(ColorSpec.SpecVersion.SPEC_2026)
                                            else ColorSpec.SpecVersion.entries.filter { it != ColorSpec.SpecVersion.SPEC_2026 }
                                            GlassDropdownPreference(
                                                backdrop = LocalPageBackdrop.current,
                                                title = stringResource(R.string.settings_color_spec),
                                                items = specs.map { it.name },
                                                selectedIndex = specs.indexOf(state.currentColorSpec).coerceAtLeast(0),
                                                enabled = !isCmf,
                                                onSelectedIndexChange = { index ->
                                                    actions.onSetColorSpec(specs[index].name)
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        KacThemeCategory.WALLPAPER -> {
                            item(key = "wallpaper_section") {
                                ThemeSettingsGroup(R.string.kac_theme_cat_wallpaper) {
                                    ArrowPreference(
                                        title = stringResource(R.string.kac_wallpaper_pick),
                                        summary = stringResource(
                                            if (uiState.customBackgroundPath.isNotEmpty()) {
                                                R.string.kac_wallpaper_active_summary
                                            } else {
                                                R.string.kac_wallpaper_pick_summary
                                            }
                                        ),
                                        onClick = {
                                            pickImageLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                    )
                                    AnimatedVisibility(visible = uiState.customBackgroundPath.isNotEmpty()) {
                                        Column {
                                            ArrowPreference(
                                                title = stringResource(R.string.kac_wallpaper_clear),
                                                summary = stringResource(R.string.kac_wallpaper_clear_summary),
                                                onClick = { actions.onClearCustomBackground(context) },
                                            )
                                            BasicComponent(
                                                title = stringResource(R.string.kac_wallpaper_card_alpha),
                                                summary = stringResource(R.string.kac_wallpaper_card_alpha_summary),
                                                endActions = {
                                                    Text(
                                                        text = "${cardAlphaDraft.roundToInt()}%",
                                                        color = colorScheme.onSurfaceVariantActions,
                                                        fontSize = textStyles.body2.fontSize,
                                                    )
                                                },
                                                bottomAction = {
                                                    Slider(
                                                        value = cardAlphaDraft,
                                                        onValueChange = { cardAlphaDraft = it },
                                                        onValueChangeFinished = {
                                                            actions.onSetCardBackgroundAlphaPercent(cardAlphaDraft.roundToInt())
                                                        },
                                                        valueRange = 20f..100f,
                                                        hapticEffect = SliderDefaults.SliderHapticEffect.Step,
                                                    )
                                                },
                                            )
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                                BasicComponent(
                                                    title = stringResource(R.string.kac_wallpaper_blur),
                                                    summary = stringResource(R.string.kac_wallpaper_blur_summary),
                                                    endActions = {
                                                        Text(
                                                            text = "${blurDraft.roundToInt()}%",
                                                            color = colorScheme.onSurfaceVariantActions,
                                                            fontSize = textStyles.body2.fontSize,
                                                        )
                                                    },
                                                    bottomAction = {
                                                        Slider(
                                                            value = blurDraft,
                                                            onValueChange = { blurDraft = it },
                                                            onValueChangeFinished = {
                                                                actions.onSetCustomBackgroundBlurPercent(blurDraft.roundToInt())
                                                            },
                                                            valueRange = 0f..100f,
                                                            hapticEffect = SliderDefaults.SliderHapticEffect.Step,
                                                        )
                                                    },
                                                )
                                            }
                                            BasicComponent(
                                                title = stringResource(R.string.kac_wallpaper_scrim),
                                                summary = stringResource(R.string.kac_wallpaper_scrim_summary),
                                                endActions = {
                                                    val v = scrimDraft.roundToInt()
                                                    Text(
                                                        text = if (v > 0) "+$v%" else "$v%",
                                                        color = colorScheme.onSurfaceVariantActions,
                                                        fontSize = textStyles.body2.fontSize,
                                                    )
                                                },
                                                bottomAction = {
                                                    Slider(
                                                        value = scrimDraft,
                                                        onValueChange = { scrimDraft = it },
                                                        onValueChangeFinished = {
                                                            actions.onSetCustomBackgroundScrimPercent(scrimDraft.roundToInt())
                                                        },
                                                        valueRange = -60f..80f,
                                                        hapticEffect = SliderDefaults.SliderHapticEffect.Step,
                                                    )
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                            item(key = "home_sticker_section") {
                                ThemeSettingsGroup(R.string.kac_home_sticker_group) {
                                    ArrowPreference(
                                        title = stringResource(R.string.kac_home_sticker_pick),
                                        summary = stringResource(
                                            if (uiState.homeBannerPath.isNotEmpty()) {
                                                R.string.kac_home_sticker_active_summary
                                            } else {
                                                R.string.kac_home_sticker_pick_summary
                                            }
                                        ),
                                        onClick = {
                                            pickBannerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                    )
                                    ArrowPreference(
                                        title = stringResource(R.string.kac_home_sticker_random),
                                        onClick = { actions.onFetchAnimeHomeBanner(context) },
                                    )
                                    if (uiState.homeBannerPath.isNotEmpty()) {
                                        ArrowPreference(
                                            title = stringResource(R.string.kac_home_sticker_clear),
                                            onClick = { actions.onClearHomeBanner(context) },
                                        )
                                    }
                                }
                            }
                        }

                        KacThemeCategory.INTERFACE -> {
                            item(key = "launcher_icon_section") {
                                ThemeSectionTitle(stringResource(R.string.kac_theme_launcher_icon))
                                KacLauncherIconSelectorRow(
                                    selectedIconId = uiState.launcherIconId,
                                    cardColor = colorScheme.surfaceContainer,
                                    contentColor = colorScheme.onSurface,
                                    accentColor = colorScheme.primary,
                                    outlineColor = colorScheme.outline,
                                    onSelectIcon = { actions.onSetLauncherIcon(context, it) },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                )
                            }
                            item(key = "custom_font_section") {
                                ThemeSettingsGroup(R.string.kac_theme_custom_font) {
                                    ArrowPreference(
                                        title = stringResource(R.string.kac_theme_pick_font),
                                        summary = if (uiState.customFontPath.isNotEmpty()) {
                                            stringResource(R.string.kac_theme_font_active)
                                        } else {
                                            stringResource(R.string.kac_theme_font_default)
                                        },
                                        onClick = { pickFontLauncher.launch(arrayOf("font/*", "application/octet-stream", "*/*")) },
                                    )
                                    if (uiState.customFontPath.isNotEmpty()) {
                                        ArrowPreference(
                                            title = stringResource(R.string.kac_theme_clear_font),
                                            onClick = { actions.onClearCustomFont(context) },
                                        )
                                    }
                                }
                            }
                            item(key = "interface_section") {
                                ThemeSettingsGroup(R.string.settings_theme_group_interface) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        SwitchPreference(
                                            title = stringResource(id = R.string.settings_enable_blur),
                                            summary = stringResource(id = R.string.settings_enable_blur_summary),
                                            checked = uiState.enableBlur,
                                            onCheckedChange = actions.onSetEnableBlur,
                                        )
                                    }
                                    var sliderValue by remember(uiState.pageScale) { mutableFloatStateOf(uiState.pageScale) }
                                    ArrowPreference(
                                        title = stringResource(id = R.string.settings_page_scale),
                                        summary = stringResource(id = R.string.settings_page_scale_summary),
                                        endActions = {
                                            Text(
                                                text = "${(sliderValue * 100).toInt()}%",
                                                color = colorScheme.onSurfaceVariantActions,
                                                fontSize = textStyles.body2.fontSize,
                                            )
                                        },
                                        onClick = { showScaleDialog.value = true },
                                        holdDownState = showScaleDialog.value,
                                        bottomAction = {
                                            Slider(
                                                value = sliderValue,
                                                onValueChange = { sliderValue = it },
                                                onValueChangeFinished = { actions.onSetPageScale(sliderValue) },
                                                valueRange = 0.8f..1.1f,
                                                showKeyPoints = true,
                                                keyPoints = listOf(0.8f, 0.9f, 1f, 1.1f),
                                                magnetThreshold = 0.01f,
                                                hapticEffect = SliderDefaults.SliderHapticEffect.Step,
                                            )
                                        },
                                    )
                                }
                            }
                            item(key = "navigation_section") {
                                ThemeSettingsGroup(R.string.settings_theme_group_navigation) {
                                    val bottomBarStyles = listOf(stringResource(R.string.profile_default), "iOS")
                                    val bottomBarStyle = if (uiState.enableFloatingBottomBar) 1 else 0
                                    GlassDropdownPreference(
                                        backdrop = LocalPageBackdrop.current,
                                        title = stringResource(R.string.settings_floating_bottom_bar),
                                        items = bottomBarStyles,
                                        selectedIndex = bottomBarStyle,
                                        onSelectedIndexChange = { actions.onSetEnableFloatingBottomBar(it == 1) },
                                    )
                                    SwitchPreference(
                                        title = stringResource(id = R.string.settings_navigation_badge),
                                        summary = stringResource(id = R.string.settings_navigation_badge_summary),
                                        checked = uiState.enableNavigationBadge,
                                        onCheckedChange = actions.onSetEnableNavigationBadge,
                                    )
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                                        SwitchPreference(
                                            title = stringResource(id = R.string.settings_enable_predictive_back),
                                            summary = stringResource(id = R.string.settings_enable_predictive_back_summary),
                                            checked = uiState.enablePredictiveBack,
                                            onCheckedChange = actions.onSetEnablePredictiveBack,
                                        )
                                    }
                                    SwitchPreference(
                                        title = stringResource(id = R.string.settings_enable_swipe_dismiss),
                                        summary = stringResource(id = R.string.settings_enable_swipe_dismiss_summary),
                                        checked = uiState.enableSwipeDismiss,
                                        onCheckedChange = actions.onSetEnableSwipeDismiss,
                                    )
                                    GlassDropdownPreference(
                                        backdrop = LocalPageBackdrop.current,
                                        title = stringResource(id = R.string.settings_pager_gesture_mode),
                                        items = listOf(
                                            stringResource(id = R.string.settings_pager_gesture_native),
                                            stringResource(id = R.string.settings_pager_gesture_cross_axis),
                                        ),
                                        selectedIndex = uiState.pagerInterceptionMode,
                                        onSelectedIndexChange = actions.onSetPagerInterceptionMode,
                                    )
                                }
                            }
                        }

                        KacThemeCategory.PACKAGE -> {
                            item(key = "module_section") {
                                ThemeSettingsGroup(R.string.module) {
                                    var linesValue by remember(uiState.moduleDescriptionMaxLines) {
                                        mutableIntStateOf(uiState.moduleDescriptionMaxLines)
                                    }
                                    BasicComponent(
                                        title = stringResource(id = R.string.settings_module_description_max_lines),
                                        summary = stringResource(id = R.string.settings_module_description_max_lines_summary),
                                        endActions = {
                                            Text(
                                                text = "$linesValue " + stringResource(R.string.unit_lines),
                                                color = colorScheme.onSurfaceVariantActions,
                                                fontSize = textStyles.body2.fontSize,
                                            )
                                        },
                                        bottomAction = {
                                            Slider(
                                                value = linesValue.toFloat(),
                                                onValueChange = { linesValue = it.roundToInt() },
                                                onValueChangeFinished = { actions.onSetModuleDescriptionMaxLines(linesValue) },
                                                valueRange = 1f..5f,
                                                showKeyPoints = true,
                                                keyPoints = listOf(1f, 2f, 3f, 4f, 5f),
                                                magnetThreshold = 0.25f,
                                                hapticEffect = SliderDefaults.SliderHapticEffect.Step,
                                            )
                                        },
                                    )
                                }
                            }
                            item(key = "backup_section") {
                                ThemeSettingsGroup(R.string.kac_theme_cat_package) {
                                    ArrowPreference(
                                        title = stringResource(R.string.kac_theme_export),
                                        summary = stringResource(R.string.kac_theme_export_summary),
                                        onClick = { exportThemeLauncher.launch("kernelac_theme.json") },
                                    )
                                    ArrowPreference(
                                        title = stringResource(R.string.kac_theme_import),
                                        summary = stringResource(R.string.kac_theme_import_summary),
                                        onClick = { importThemeLauncher.launch(arrayOf("application/json", "*/*")) },
                                    )
                                    ArrowPreference(
                                        title = stringResource(R.string.kac_theme_reset_all),
                                        summary = stringResource(R.string.kac_theme_reset_all_summary),
                                        onClick = { actions.onResetThemeToDefault(context) },
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Spacer(
                            Modifier.height(
                                WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                                    WindowInsets.captionBar.asPaddingValues().calculateBottomPadding() +
                                    16.dp
                            )
                        )
                    }
                }
            }
        }
        ScaleDialog(
            show = showScaleDialog.value,
            onDismissRequest = { showScaleDialog.value = false },
            volumeState = { uiState.pageScale },
            onVolumeChange = actions.onSetPageScale,
        )
    }
}

@Composable
private fun ThemeSectionTitle(text: String) {
    val hasCustomBg = LocalBackgroundImagePath.current.isNotEmpty() || LocalKacUiSkin.current.isAcg
    if (!hasCustomBg) {
        SmallTitle(text = text)
        return
    }
    val pillRadius = kacSkinCornerRadius(999.dp)
    Row(
        modifier = Modifier
            .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 6.dp)
            .clip(RoundedCornerShape(pillRadius))
            .background(colorScheme.surfaceContainer.copy(alpha = 0.84f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(colorScheme.primary)
        )
        Text(
            text = text,
            color = colorScheme.onSurface,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun ThemeSettingsGroup(@StringRes title: Int, content: @Composable ColumnScope.() -> Unit) {
    Column {
        ThemeSectionTitle(text = stringResource(title))
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, bottom = 6.dp)
                .kacSkinCard(16.dp),
            cornerRadius = kacSkinCornerRadius(16.dp),
            content = content,
        )
    }
}
