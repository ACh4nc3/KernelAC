package me.weishu.kernelsu.ui.screen.colorpalette

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuOpen
import androidx.compose.material.icons.filled.Brightness1
import androidx.compose.material.icons.filled.Brightness3
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.Brightness7
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DesignServices
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSliderState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.materialkolor.dynamiccolor.ColorSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.UiMode
import me.weishu.kernelsu.ui.component.material.ExpressiveScaffold
import me.weishu.kernelsu.ui.component.material.ExpressiveToggleButton
import me.weishu.kernelsu.ui.component.material.SegmentedColumn
import me.weishu.kernelsu.ui.component.material.SegmentedDropdownItem
import me.weishu.kernelsu.ui.component.material.SegmentedListItem
import me.weishu.kernelsu.ui.component.material.SegmentedSwitchItem
import me.weishu.kernelsu.ui.component.material.TonalCard
import me.weishu.kernelsu.ui.component.material.TopBarBackButton
import me.weishu.kernelsu.ui.component.material.expressiveTopAppBarColors
import me.weishu.kernelsu.ui.theme.ColorButtonPalette
import me.weishu.kernelsu.ui.theme.ColorMode
import me.weishu.kernelsu.ui.theme.PaletteStyle
import me.weishu.kernelsu.ui.theme.computeColorButtonPalette
import me.weishu.kernelsu.ui.theme.keyColorOptions
import me.weishu.kernelsu.ui.theme.resolveDefaultSeedColor
import me.weishu.kernelsu.ui.theme.toColorButtonPalette
import me.weishu.kernelsu.ui.util.shouldShowSplitPane
import kotlin.math.roundToInt

@Composable
fun ColorPaletteScreenMaterial(
    state: ColorPaletteUiState,
    actions: ColorPaletteScreenActions,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val uiState = state.uiState
    val currentColorMode = state.currentColorMode
    val currentKeyColor = uiState.keyColor
    val colorStyle = state.currentPaletteStyle
    val colorSpec = state.currentColorSpec
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val wide = shouldShowSplitPane()
    val pinnedHeader = LocalConfiguration.current.screenHeightDp >= 580

    var selectedCategoryName by rememberSaveable { mutableStateOf(KacThemeCategory.COLORS.name) }
    val selectedCategory = KacThemeCategory.entries.firstOrNull { it.name == selectedCategoryName }
        ?: KacThemeCategory.COLORS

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

    val isDark = currentColorMode.isDark || (currentColorMode.isSystem && isSystemInDarkTheme())
    val isAmoled = currentColorMode.isAmoled
    val modeLabel = stringResource(
        when {
            currentColorMode.isSystem -> R.string.settings_theme_mode_system
            currentColorMode.isAmoled -> R.string.kac_theme_mode_amoled
            currentColorMode.isDark -> R.string.settings_theme_mode_dark
            else -> R.string.settings_theme_mode_light
        }
    )

    val cs = MaterialTheme.colorScheme
    val previewSpec = KacLivePreviewSpec(
        uiMode = UiMode.Material,
        isDark = isDark,
        isPureBlack = isAmoled,
        primaryColor = cs.primary,
        secondaryContainerColor = cs.secondaryContainer,
        surfaceColor = cs.surfaceContainer,
        cardColor = cs.surfaceBright,
        onSurfaceColor = cs.onSurface,
        onPrimaryColor = cs.onPrimary,
        outlineColor = cs.outlineVariant,
        backgroundPath = uiState.customBackgroundPath,
        backgroundUpdatedAt = uiState.customBackgroundUpdatedAt,
        homeBannerPath = uiState.homeBannerPath,
        homeBannerUpdatedAt = uiState.homeBannerUpdatedAt,
        cardAlpha = cardAlphaDraft / 100f,
        blurPercent = blurDraft.roundToInt(),
        scrimPercent = scrimDraft.roundToInt(),
        floatingBottomBar = uiState.enableFloatingBottomBar,
        modeLabel = modeLabel,
        styleLabel = colorStyle.name,
    )

    ExpressiveScaffold(
        topBar = {
            LargeFlexibleTopAppBar(
                navigationIcon = { TopBarBackButton(onClick = actions.onBack) },
                title = { Text(stringResource(R.string.settings_theme)) },
                colors = expressiveTopAppBarColors(),
                windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                scrollBehavior = scrollBehavior
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    ) { paddingValues ->
        val navBars = WindowInsets.navigationBars.asPaddingValues()
        val captionBar = WindowInsets.captionBar.asPaddingValues()
        val defaultSeed = remember(context, isDark) { resolveDefaultSeedColor(context, isDark) }
        var swatches by remember { mutableStateOf<Map<Int, ColorButtonPalette>>(emptyMap()) }

        LaunchedEffect(defaultSeed, isDark, isAmoled, colorStyle, colorSpec) {
            swatches = withContext(Dispatchers.Default) {
                coroutineScope {
                    val seeds = ArrayList<Pair<Int, Color>>(keyColorOptions.size + 1).apply {
                        add(0 to defaultSeed)
                        keyColorOptions.forEach { add(it to Color(it)) }
                    }
                    seeds.map { (key, seed) ->
                        async {
                            key to computeColorButtonPalette(
                                seedColor = seed,
                                isDark = isDark,
                                isAmoled = isAmoled,
                                paletteStyle = colorStyle,
                                colorSpec = colorSpec,
                            )
                        }
                    }.awaitAll().toMap()
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            if (pinnedHeader) {
                KacCompactThemePreviewCard(
                    spec = previewSpec,
                    containerColor = cs.surfaceBright,
                    contentColor = cs.onSurface,
                    secondaryTextColor = cs.onSurfaceVariant,
                    accentColor = cs.primary,
                    onResetClick = { actions.onResetThemeToDefault(context) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
                KacCategorySelectorGrid(
                    selected = selectedCategory,
                    onSelect = { selectedCategoryName = it.name },
                    wide = wide,
                    containerColor = cs.surfaceBright,
                    selectedContainerColor = cs.primary.copy(alpha = 0.22f).compositeOver(cs.surfaceBright),
                    contentColor = cs.onSurface,
                    selectedContentColor = cs.primary,
                    outlineColor = cs.outlineVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!pinnedHeader) {
                    item(key = "header_inline") {
                        KacCompactThemePreviewCard(
                            spec = previewSpec,
                            containerColor = cs.surfaceBright,
                            contentColor = cs.onSurface,
                            secondaryTextColor = cs.onSurfaceVariant,
                            accentColor = cs.primary,
                            onResetClick = { actions.onResetThemeToDefault(context) },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                        Spacer(Modifier.height(6.dp))
                        KacCategorySelectorGrid(
                            selected = selectedCategory,
                            onSelect = { selectedCategoryName = it.name },
                            wide = wide,
                            containerColor = cs.surfaceBright,
                            selectedContainerColor = cs.primary.copy(alpha = 0.22f).compositeOver(cs.surfaceBright),
                            contentColor = cs.onSurface,
                            selectedContentColor = cs.primary,
                            outlineColor = cs.outlineVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }

                when (selectedCategory) {
                    KacThemeCategory.COLORS -> {
                        item(key = "ui_style") {
                            KacUiStyleSwitcherRow(
                                currentUiMode = UiMode.Material,
                                onSelectUiMode = actions.onSetUiMode,
                                containerColor = cs.surfaceBright,
                                selectedContainerColor = cs.primary.copy(alpha = 0.22f).compositeOver(cs.surfaceBright),
                                contentColor = cs.onSurface,
                                selectedContentColor = cs.primary,
                                secondaryTextColor = cs.onSurfaceVariant,
                                outlineColor = cs.outlineVariant,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }

                        item(key = "anime_studio") {
                            KacVisualSkinGallery(
                                selectedSkin = uiState.uiSkin,
                                isFetching = uiState.isFetchingAnimeArt,
                                hasHomeBanner = uiState.homeBannerPath.isNotEmpty(),
                                cardColor = cs.surfaceBright,
                                contentColor = cs.onSurface,
                                accentColor = cs.primary,
                                outlineColor = cs.outlineVariant,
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
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }

                        item(key = "presets") {
                            KacThemePresetCarousel(
                                currentColorMode = currentColorMode,
                                currentKeyColor = currentKeyColor,
                                currentMiuixMonet = uiState.miuixMonet,
                                currentPaletteStyle = colorStyle,
                                cardColor = cs.surfaceBright,
                                contentColor = cs.onSurface,
                                accentColor = cs.primary,
                                outlineColor = cs.outlineVariant,
                                onApplyPreset = actions.onApplyPreset,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }

                        item(key = "swatches") {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                item(key = 0) {
                                    ColorButtonMaterial(
                                        palette = swatches[0],
                                        isSelected = currentKeyColor == 0,
                                        onClick = { actions.onSetKeyColor(0) }
                                    )
                                }
                                items(keyColorOptions, key = { it }) { color ->
                                    ColorButtonMaterial(
                                        palette = swatches[color],
                                        isSelected = currentKeyColor == color,
                                        onClick = { actions.onSetKeyColor(color) }
                                    )
                                }
                            }
                        }

                        item(key = "color_modes") {
                            val options = listOf(
                                listOf(ColorMode.SYSTEM) to stringResource(R.string.settings_theme_mode_system),
                                listOf(ColorMode.LIGHT) to stringResource(R.string.settings_theme_mode_light),
                                listOf(ColorMode.DARK) to stringResource(R.string.settings_theme_mode_dark),
                                listOf(ColorMode.DARK_AMOLED) to stringResource(R.string.kac_theme_mode_amoled),
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                            ) {
                                options.forEachIndexed { index, (modes, label) ->
                                    ExpressiveToggleButton(
                                        checked = currentColorMode in modes,
                                        onCheckedChange = {
                                            if (it) {
                                                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                                actions.onSetColorMode(modes.first())
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .semantics { role = Role.RadioButton },
                                        shapes = when (index) {
                                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                            options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                        },
                                    ) {
                                        Icon(
                                            imageVector = when (modes.first()) {
                                                ColorMode.SYSTEM -> Icons.Filled.Brightness4
                                                ColorMode.LIGHT -> Icons.Filled.Brightness7
                                                ColorMode.DARK -> Icons.Filled.Brightness3
                                                ColorMode.DARK_AMOLED -> Icons.Filled.Brightness1
                                                else -> Icons.Filled.Brightness4
                                            },
                                            contentDescription = label
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "style_spec") {
                            SegmentedColumn(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                content = listOf(
                                    {
                                        val styles = PaletteStyle.entries
                                        SegmentedDropdownItem(
                                            icon = Icons.Rounded.Style,
                                            title = stringResource(R.string.settings_color_style),
                                            items = styles.map { it.name },
                                            selectedIndex = styles.indexOf(colorStyle),
                                            onItemSelected = { index ->
                                                actions.onSetColorStyle(styles[index].name)
                                            }
                                        )
                                    },
                                    {
                                        val isCmf = colorStyle == PaletteStyle.Cmf
                                        val specs = if (isCmf) listOf(ColorSpec.SpecVersion.SPEC_2026)
                                        else ColorSpec.SpecVersion.entries.filter { it != ColorSpec.SpecVersion.SPEC_2026 }
                                        SegmentedDropdownItem(
                                            icon = Icons.Rounded.DesignServices,
                                            title = stringResource(R.string.settings_color_spec),
                                            items = specs.map { it.name },
                                            selectedIndex = specs.indexOf(colorSpec).coerceAtLeast(0),
                                            enabled = !isCmf,
                                            onItemSelected = { index ->
                                                actions.onSetColorSpec(specs[index].name)
                                            }
                                        )
                                    }
                                )
                            )
                        }
                    }

                    KacThemeCategory.WALLPAPER -> {
                        item(key = "wallpaper_actions") {
                            val itemsList = buildList<@Composable () -> Unit> {
                                add {
                                    SegmentedListItem(
                                        onClick = {
                                            pickImageLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        headlineContent = { Text(stringResource(R.string.kac_wallpaper_pick)) },
                                        supportingContent = {
                                            Text(
                                                stringResource(
                                                    if (uiState.customBackgroundPath.isNotEmpty()) R.string.kac_wallpaper_active_summary
                                                    else R.string.kac_wallpaper_pick_summary
                                                )
                                            )
                                        },
                                        leadingContent = { Icon(Icons.Rounded.Image, contentDescription = null) },
                                    )
                                }
                                if (uiState.customBackgroundPath.isNotEmpty()) {
                                    add {
                                        SegmentedListItem(
                                            onClick = { actions.onClearCustomBackground(context) },
                                            headlineContent = { Text(stringResource(R.string.kac_wallpaper_clear)) },
                                            supportingContent = { Text(stringResource(R.string.kac_wallpaper_clear_summary)) },
                                            leadingContent = { Icon(Icons.Rounded.Delete, contentDescription = null) },
                                        )
                                    }
                                }
                            }
                            SegmentedColumn(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                content = itemsList,
                            )
                        }

                        item(key = "wallpaper_sliders") {
                            AnimatedVisibility(visible = uiState.customBackgroundPath.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    MaterialSliderCard(
                                        icon = Icons.Rounded.Opacity,
                                        title = stringResource(R.string.kac_wallpaper_card_alpha),
                                        summary = stringResource(R.string.kac_wallpaper_card_alpha_summary),
                                        valueText = "${cardAlphaDraft.roundToInt()}%",
                                        value = cardAlphaDraft,
                                        valueRange = 20f..100f,
                                        onValueChange = { cardAlphaDraft = it },
                                        onValueChangeFinished = {
                                            actions.onSetCardBackgroundAlphaPercent(cardAlphaDraft.roundToInt())
                                        },
                                    )
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        MaterialSliderCard(
                                            icon = Icons.Rounded.BlurOn,
                                            title = stringResource(R.string.kac_wallpaper_blur),
                                            summary = stringResource(R.string.kac_wallpaper_blur_summary),
                                            valueText = "${blurDraft.roundToInt()}%",
                                            value = blurDraft,
                                            valueRange = 0f..100f,
                                            onValueChange = { blurDraft = it },
                                            onValueChangeFinished = {
                                                actions.onSetCustomBackgroundBlurPercent(blurDraft.roundToInt())
                                            },
                                        )
                                    }
                                    MaterialSliderCard(
                                        icon = Icons.Rounded.Tune,
                                        title = stringResource(R.string.kac_wallpaper_scrim),
                                        summary = stringResource(R.string.kac_wallpaper_scrim_summary),
                                        valueText = scrimDraft.roundToInt().let { if (it > 0) "+$it%" else "$it%" },
                                        value = scrimDraft,
                                        valueRange = -60f..80f,
                                        onValueChange = { scrimDraft = it },
                                        onValueChangeFinished = {
                                            actions.onSetCustomBackgroundScrimPercent(scrimDraft.roundToInt())
                                        },
                                    )
                                }
                            }
                        }
                        item(key = "home_sticker_section_mat") {
                            SegmentedColumn(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                content = buildList {
                                    add {
                                        SegmentedListItem(
                                            onClick = {
                                                pickBannerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            headlineContent = { Text(stringResource(R.string.kac_home_sticker_pick)) },
                                            supportingContent = {
                                                Text(
                                                    stringResource(
                                                        if (uiState.homeBannerPath.isNotEmpty()) R.string.kac_home_sticker_active_summary
                                                        else R.string.kac_home_sticker_pick_summary
                                                    )
                                                )
                                            },
                                            leadingContent = { Icon(Icons.Rounded.Image, contentDescription = null) },
                                        )
                                    }
                                    add {
                                        SegmentedListItem(
                                            onClick = { actions.onFetchAnimeHomeBanner(context) },
                                            headlineContent = { Text(stringResource(R.string.kac_home_sticker_random)) },
                                            leadingContent = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
                                        )
                                    }
                                    if (uiState.homeBannerPath.isNotEmpty()) {
                                        add {
                                            SegmentedListItem(
                                                onClick = { actions.onClearHomeBanner(context) },
                                                headlineContent = { Text(stringResource(R.string.kac_home_sticker_clear)) },
                                                leadingContent = { Icon(Icons.Rounded.Delete, contentDescription = null) },
                                            )
                                        }
                                    }
                                },
                            )
                        }
                    }

                    KacThemeCategory.INTERFACE -> {
                        item(key = "launcher_icon_section") {
                            KacLauncherIconSelectorRow(
                                selectedIconId = uiState.launcherIconId,
                                cardColor = cs.surfaceBright,
                                contentColor = cs.onSurface,
                                accentColor = cs.primary,
                                outlineColor = cs.outlineVariant,
                                onSelectIcon = { actions.onSetLauncherIcon(context, it) },
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                        item(key = "custom_font_section") {
                            SegmentedColumn(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                content = buildList {
                                    add {
                                        SegmentedListItem(
                                            onClick = { pickFontLauncher.launch(arrayOf("font/*", "application/octet-stream", "*/*")) },
                                            headlineContent = { Text(stringResource(R.string.kac_theme_pick_font)) },
                                            supportingContent = {
                                                Text(
                                                    stringResource(
                                                        if (uiState.customFontPath.isNotEmpty()) R.string.kac_theme_font_active
                                                        else R.string.kac_theme_font_default
                                                    )
                                                )
                                            },
                                            leadingContent = { Icon(Icons.Rounded.Description, contentDescription = null) },
                                        )
                                    }
                                    if (uiState.customFontPath.isNotEmpty()) {
                                        add {
                                            SegmentedListItem(
                                                onClick = { actions.onClearCustomFont(context) },
                                                headlineContent = { Text(stringResource(R.string.kac_theme_clear_font)) },
                                                leadingContent = { Icon(Icons.Rounded.Delete, contentDescription = null) },
                                            )
                                        }
                                    }
                                },
                            )
                        }
                        item(key = "nav_toggles") {
                            SegmentedColumn(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                content = buildList {
                                    add {
                                        SegmentedSwitchItem(
                                            icon = Icons.Rounded.Pin,
                                            title = stringResource(id = R.string.settings_navigation_badge),
                                            summary = stringResource(id = R.string.settings_navigation_badge_summary),
                                            checked = uiState.enableNavigationBadge,
                                            onCheckedChange = actions.onSetEnableNavigationBadge
                                        )
                                    }
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                                        add {
                                            SegmentedSwitchItem(
                                                icon = Icons.AutoMirrored.Rounded.MenuOpen,
                                                title = stringResource(id = R.string.settings_enable_predictive_back),
                                                summary = stringResource(id = R.string.settings_enable_predictive_back_summary),
                                                checked = uiState.enablePredictiveBack,
                                                onCheckedChange = actions.onSetEnablePredictiveBack
                                            )
                                        }
                                    }
                                    add {
                                        SegmentedSwitchItem(
                                            icon = Icons.Rounded.Swipe,
                                            title = stringResource(id = R.string.settings_enable_swipe_dismiss),
                                            summary = stringResource(id = R.string.settings_enable_swipe_dismiss_summary),
                                            checked = uiState.enableSwipeDismiss,
                                            onCheckedChange = actions.onSetEnableSwipeDismiss,
                                        )
                                    }
                                    add {
                                        SegmentedDropdownItem(
                                            icon = Icons.Rounded.ViewCarousel,
                                            title = stringResource(id = R.string.settings_pager_gesture_mode),
                                            items = listOf(
                                                stringResource(id = R.string.settings_pager_gesture_native),
                                                stringResource(id = R.string.settings_pager_gesture_cross_axis),
                                            ),
                                            selectedIndex = uiState.pagerInterceptionMode,
                                            onItemSelected = actions.onSetPagerInterceptionMode,
                                        )
                                    }
                                },
                            )
                        }

                        item(key = "page_scale") {
                            TonalCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                                val sliderState = rememberSliderState(
                                    value = uiState.pageScale,
                                    trackRange = 0.8f..1.1f
                                )
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Rounded.AspectRatio,
                                            contentDescription = stringResource(id = R.string.settings_page_scale),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.settings_page_scale),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = stringResource(id = R.string.settings_page_scale_summary),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "${(sliderState.value * 100).toInt()}%",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Slider(
                                        state = sliderState,
                                        onValueChange = { sliderState.value = it },
                                        onValueChangeFinished = { actions.onSetPageScale(sliderState.value) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    KacThemeCategory.PACKAGE -> {
                        item(key = "module_lines") {
                            TonalCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                                val sliderState = rememberSliderState(
                                    value = uiState.moduleDescriptionMaxLines.toFloat(),
                                    steps = 3,
                                    trackRange = 1f..5f
                                )
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Rounded.Description,
                                            contentDescription = stringResource(id = R.string.settings_module_description_max_lines),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.settings_module_description_max_lines),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = stringResource(id = R.string.settings_module_description_max_lines_summary),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "${sliderState.value.roundToInt()} " + stringResource(R.string.unit_lines),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Slider(
                                        state = sliderState,
                                        onValueChange = { sliderState.value = it },
                                        onValueChangeFinished = {
                                            actions.onSetModuleDescriptionMaxLines(sliderState.value.roundToInt())
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        item(key = "theme_backup") {
                            SegmentedColumn(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                content = listOf(
                                    {
                                        SegmentedListItem(
                                            onClick = { exportThemeLauncher.launch("kernelac_theme.json") },
                                            headlineContent = { Text(stringResource(R.string.kac_theme_export)) },
                                            supportingContent = { Text(stringResource(R.string.kac_theme_export_summary)) },
                                            leadingContent = { Icon(Icons.Rounded.FileUpload, contentDescription = null) },
                                        )
                                    },
                                    {
                                        SegmentedListItem(
                                            onClick = { importThemeLauncher.launch(arrayOf("application/json", "*/*")) },
                                            headlineContent = { Text(stringResource(R.string.kac_theme_import)) },
                                            supportingContent = { Text(stringResource(R.string.kac_theme_import_summary)) },
                                            leadingContent = { Icon(Icons.Rounded.FileDownload, contentDescription = null) },
                                        )
                                    },
                                    {
                                        SegmentedListItem(
                                            onClick = { actions.onResetThemeToDefault(context) },
                                            headlineContent = { Text(stringResource(R.string.kac_theme_reset_all)) },
                                            supportingContent = { Text(stringResource(R.string.kac_theme_reset_all_summary)) },
                                            leadingContent = { Icon(Icons.Rounded.Restore, contentDescription = null) },
                                        )
                                    },
                                ),
                            )
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(16.dp + navBars.calculateBottomPadding() + captionBar.calculateBottomPadding()))
                }
            }
        }
    }
}

@Composable
private fun MaterialSliderCard(
    icon: ImageVector,
    title: String,
    summary: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    TonalCard(modifier = Modifier.padding(horizontal = 16.dp)) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Slider(
                value = value,
                onValueChange = onValueChange,
                onValueChangeFinished = onValueChangeFinished,
                valueRange = valueRange,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ColorButtonMaterial(
    palette: ColorButtonPalette?,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val resolvedPalette = palette ?: if (isSelected) {
        MaterialTheme.colorScheme.toColorButtonPalette()
    } else {
        null
    }
    val containerColor = resolvedPalette?.surfaceContainer ?: MaterialTheme.colorScheme.surfaceContainer
    val contentAlphaState = animateFloatAsState(targetValue = if (resolvedPalette != null) 1f else 0f)
    val selectedProgressState = animateFloatAsState(targetValue = if (isSelected) 1f else 0f)
    val showCheck by remember { derivedStateOf { selectedProgressState.value > 0f } }

    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(containerColor)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val colors = resolvedPalette ?: return@Canvas
            val alpha = contentAlphaState.value
            if (alpha <= 0f) return@Canvas

            val arcSize = 44.dp.toPx()
            val arcOffset = Offset((size.width - arcSize) / 2f, (size.height - arcSize) / 2f)
            val arcDim = Size(arcSize, arcSize)
            drawArc(
                color = colors.primaryContainer,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = arcOffset,
                size = arcDim,
                alpha = alpha,
            )
            drawArc(
                color = colors.tertiaryContainer,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = arcOffset,
                size = arcDim,
                alpha = alpha,
            )

            val progress = selectedProgressState.value.coerceIn(0f, 1f)
            val outerScale = 1f + 0.1f * progress

            val unselectedAlpha = (1f - progress) * alpha
            if (unselectedAlpha > 0f) {
                val unselectedScale = outerScale * (0.8f + 0.2f * (1f - progress))
                drawCircle(
                    color = colors.primary,
                    radius = 9.dp.toPx() * unselectedScale,
                    alpha = unselectedAlpha,
                )
            }

            val selectedAlpha = progress * alpha
            if (selectedAlpha > 0f) {
                val selectedScale = outerScale * (0.8f + 0.2f * progress)
                drawCircle(
                    color = colors.primary,
                    radius = 24.dp.toPx() * selectedScale,
                    style = Stroke(width = 2.dp.toPx() * selectedScale),
                    alpha = selectedAlpha,
                )
                drawCircle(
                    color = colors.primary,
                    radius = 11.dp.toPx() * selectedScale,
                    alpha = selectedAlpha,
                )
            }
        }

        if (resolvedPalette != null && showCheck) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = resolvedPalette.onPrimary,
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer {
                        val progress = selectedProgressState.value.coerceIn(0f, 1f)
                        val s = (1f + 0.1f * progress) * (0.8f + 0.2f * progress)
                        scaleX = s
                        scaleY = s
                        alpha = progress * contentAlphaState.value
                    }
            )
        }
    }
}
