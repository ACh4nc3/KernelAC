package me.weishu.kernelsu.ui.screen.colorpalette

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.UiMode
import androidx.compose.foundation.Image
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import me.weishu.kernelsu.ui.theme.AnimeArtChannel
import me.weishu.kernelsu.ui.theme.ColorMode
import me.weishu.kernelsu.ui.theme.KacThemePreset
import me.weishu.kernelsu.ui.theme.KacThemePresets
import me.weishu.kernelsu.ui.theme.KacWallpaperLayer
import me.weishu.kernelsu.ui.theme.LocalKacUiSkin
import me.weishu.kernelsu.ui.theme.PaletteStyle
import me.weishu.kernelsu.ui.theme.kacSkinCard
import me.weishu.kernelsu.ui.theme.kacSkinCornerRadius
import me.weishu.kernelsu.ui.theme.kacSkinShape
import me.weishu.kernelsu.ui.theme.keyColorOptions
import me.weishu.kernelsu.ui.theme.rememberKacWallpaperBitmap
import me.weishu.kernelsu.ui.util.KacLauncherIcon

enum class KacThemeCategory(
    @StringRes val labelRes: Int,
    @StringRes val summaryRes: Int,
    val icon: ImageVector,
) {
    COLORS(
        labelRes = R.string.kac_theme_cat_colors,
        summaryRes = R.string.kac_theme_cat_colors_summary,
        icon = Icons.Rounded.Colorize,
    ),
    WALLPAPER(
        labelRes = R.string.kac_theme_cat_wallpaper,
        summaryRes = R.string.kac_theme_cat_wallpaper_summary,
        icon = Icons.Rounded.Wallpaper,
    ),
    INTERFACE(
        labelRes = R.string.kac_theme_cat_interface,
        summaryRes = R.string.kac_theme_cat_interface_summary,
        icon = Icons.Rounded.Tune,
    ),
    PACKAGE(
        labelRes = R.string.kac_theme_cat_package,
        summaryRes = R.string.kac_theme_cat_package_summary,
        icon = Icons.Rounded.Palette,
    ),
}

@Immutable
data class KacLivePreviewSpec(
    val uiMode: UiMode,
    val isDark: Boolean,
    val isPureBlack: Boolean,
    val primaryColor: Color,
    val secondaryContainerColor: Color,
    val surfaceColor: Color,
    val cardColor: Color,
    val onSurfaceColor: Color,
    val onPrimaryColor: Color,
    val outlineColor: Color,
    val backgroundPath: String,
    val backgroundUpdatedAt: Long,
    val homeBannerPath: String = "",
    val homeBannerUpdatedAt: Long = 0L,
    val cardAlpha: Float,
    val blurPercent: Int,
    val scrimPercent: Int,
    val floatingBottomBar: Boolean,
    val modeLabel: String,
    val styleLabel: String,
)

/**
 * SukiSU-Nova inspired pinned compact live preview card.
 * Shows a real-time device mockup (wallpaper, blur, scrim, card opacity, accent, UI style)
 * alongside palette swatches and a one-tap reset pill.
 */
@Composable
fun KacCompactThemePreviewCard(
    spec: KacLivePreviewSpec,
    containerColor: Color,
    contentColor: Color,
    secondaryTextColor: Color,
    accentColor: Color,
    onResetClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val previewShape = kacSkinShape(22.dp)
    val isAcgSkin = LocalKacUiSkin.current.isAcg
    val bannerBitmap = if (spec.homeBannerPath.isNotEmpty()) {
        rememberKacWallpaperBitmap(spec.homeBannerPath, spec.homeBannerUpdatedAt)
    } else null
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .kacSkinCard(22.dp),
        shape = previewShape,
        color = containerColor,
        border = if (isAcgSkin) null else BorderStroke(1.dp, spec.outlineColor.copy(alpha = 0.22f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            KacMiniDevicePreview(
                spec = spec,
                bannerBitmap = bannerBitmap,
                modifier = Modifier
                    .width(78.dp)
                    .aspectRatio(0.56f),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.kac_theme_preview_title),
                        color = contentColor,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accentColor.copy(alpha = 0.14f),
                        modifier = Modifier.clickable(onClick = onResetClick),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Restore,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = stringResource(R.string.kac_theme_reset_short),
                                color = accentColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }

                Text(
                    text = "${if (spec.uiMode == UiMode.Miuix) "Miuix" else "Material 3"} · ${spec.modeLabel} · ${spec.styleLabel}",
                    color = secondaryTextColor,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.padding(top = 2.dp),
                ) {
                    listOf(
                        spec.primaryColor,
                        spec.secondaryContainerColor,
                        spec.cardColor.copy(alpha = 1f),
                        if (spec.isPureBlack && spec.isDark) Color.Black else spec.surfaceColor.copy(alpha = 1f),
                    ).forEach { dot ->
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(dot)
                                .border(1.dp, spec.outlineColor.copy(alpha = 0.35f), CircleShape),
                        )
                    }
                    if (spec.backgroundPath.isNotEmpty()) {
                        Spacer(Modifier.width(2.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = accentColor.copy(alpha = 0.12f),
                        ) {
                            Text(
                                text = stringResource(R.string.kac_theme_wallpaper_active_badge),
                                color = accentColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                if (bannerBitmap != null) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 240.dp)
                            .fillMaxWidth()
                            .padding(top = 2.dp)
                            .height(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(0.75.dp, spec.outlineColor.copy(alpha = 0.28f), RoundedCornerShape(12.dp)),
                    ) {
                        Image(
                            bitmap = bannerBitmap,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.Black.copy(alpha = 0.56f))
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.kac_theme_banner_active_badge),
                                color = Color.White,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KacMiniDevicePreview(
    spec: KacLivePreviewSpec,
    bannerBitmap: androidx.compose.ui.graphics.ImageBitmap?,
    modifier: Modifier = Modifier,
) {
    val screenBase = when {
        spec.isPureBlack && spec.isDark -> Color.Black
        spec.isDark -> Color(0xFF101216)
        else -> Color(0xFFF3F5F9)
    }
    val hasBg = spec.backgroundPath.isNotEmpty()
    val hasBanner = bannerBitmap != null
    val effectiveCardAlpha = if (hasBg) spec.cardAlpha else 1f
    val heroCardColor = spec.primaryColor.copy(alpha = if (hasBg) (effectiveCardAlpha + 0.14f).coerceAtMost(0.96f) else 0.92f)
    val infoCardColor = spec.cardColor.copy(alpha = effectiveCardAlpha)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF16181D))
            .padding(3.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(13.dp))
                .background(screenBase),
        ) {
            if (hasBg) {
                KacWallpaperLayer(
                    path = spec.backgroundPath,
                    updatedAt = spec.backgroundUpdatedAt,
                    blurPercent = spec.blurPercent,
                    scrimPercent = spec.scrimPercent,
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(if (hasBanner) 4.dp else 5.dp),
            ) {
                // Mock top bar title
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, bottom = if (hasBanner) 1.dp else 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        modifier = Modifier
                            .width(26.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(spec.onSurfaceColor.copy(alpha = 0.78f)),
                    )
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(spec.primaryColor),
                    )
                }

                // Live Home Header Banner inside the miniature phone frame
                if (bannerBitmap != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .clip(RoundedCornerShape(7.dp)),
                    ) {
                        Image(
                            bitmap = bannerBitmap,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                // Hero working card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (hasBanner) 22.dp else 30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(heroCardColor)
                        .padding(if (hasBanner) 4.dp else 6.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(if (hasBanner) 2.dp else 3.dp)) {
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(spec.onPrimaryColor.copy(alpha = 0.9f)),
                        )
                        Box(
                            modifier = Modifier
                                .width(18.dp)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(spec.onPrimaryColor.copy(alpha = 0.55f)),
                        )
                    }
                }

                // 2-column Bento cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    repeat(2) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(if (hasBanner) 16.dp else 22.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(infoCardColor),
                        )
                    }
                }

                // Lower system info card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(7.dp))
                        .background(infoCardColor)
                        .padding(5.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(spec.onSurfaceColor.copy(alpha = 0.4f)),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.5f)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(spec.onSurfaceColor.copy(alpha = 0.25f)),
                        )
                    }
                }

                // Floating or docked bottom bar mockup
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (spec.floatingBottomBar) 4.dp else 0.dp)
                        .height(10.dp)
                        .clip(RoundedCornerShape(if (spec.floatingBottomBar) 99.dp else 4.dp))
                        .background(infoCardColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(4) { idx ->
                            Box(
                                modifier = Modifier
                                    .size(if (idx == 0) 4.dp else 3.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (idx == 0) spec.primaryColor
                                        else spec.onSurfaceColor.copy(alpha = 0.35f)
                                    ),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * SukiSU-Nova inspired category switcher grid.
 * Uses 4 horizontal tiles on wide screens (tablets) or 2x2 grid on phones.
 */
@Composable
fun KacCategorySelectorGrid(
    selected: KacThemeCategory,
    onSelect: (KacThemeCategory) -> Unit,
    wide: Boolean,
    containerColor: Color,
    selectedContainerColor: Color,
    contentColor: Color,
    selectedContentColor: Color,
    outlineColor: Color,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val categories = KacThemeCategory.entries
    val rows = if (wide) listOf(categories) else categories.chunked(2)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowItems.forEach { cat ->
                    val isSelected = cat == selected
                    val bg by animateColorAsState(
                        targetValue = if (isSelected) selectedContainerColor else containerColor,
                        label = "cat_bg_${cat.name}",
                    )
                    val fg by animateColorAsState(
                        targetValue = if (isSelected) selectedContentColor else contentColor,
                        label = "cat_fg_${cat.name}",
                    )
                    val catShape = kacSkinShape(16.dp)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(catShape)
                            .clickable {
                                if (!isSelected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                    onSelect(cat)
                                }
                            },
                        shape = catShape,
                        color = bg,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) selectedContentColor.copy(alpha = 0.65f) else outlineColor.copy(alpha = 0.20f),
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = cat.icon,
                                contentDescription = null,
                                tint = fg,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(cat.labelRes),
                                color = fg,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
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

/**
 * Direct Miuix <-> Material 3 Expressive switcher inside the Theme screen.
 */
@Composable
fun KacUiStyleSwitcherRow(
    currentUiMode: UiMode,
    onSelectUiMode: (String) -> Unit,
    containerColor: Color,
    selectedContainerColor: Color,
    contentColor: Color,
    selectedContentColor: Color,
    secondaryTextColor: Color,
    outlineColor: Color,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        listOf(
            Triple(UiMode.Miuix, "Miuix", R.string.kac_ui_style_miuix_desc),
            Triple(UiMode.Material, "Material 3", R.string.kac_ui_style_material_desc),
        ).forEach { (mode, title, descRes) ->
            val selected = currentUiMode == mode
            val modeShape = kacSkinShape(16.dp)
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(modeShape)
                    .clickable {
                        if (!selected) {
                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                            onSelectUiMode(mode.value)
                        }
                    },
                shape = modeShape,
                color = if (selected) selectedContainerColor else containerColor,
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) selectedContentColor.copy(alpha = 0.65f) else outlineColor.copy(alpha = 0.22f),
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            color = if (selected) selectedContentColor else contentColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(descRes),
                            color = if (selected) selectedContentColor.copy(alpha = 0.78f) else secondaryTextColor,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(selectedContentColor),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = if (selectedContainerColor.alpha < 0.85f) Color.White else selectedContainerColor,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Curated one-tap theme presets row (similar to SukiSU-Nova theme cards, 100% offline & zero overhead).
 */
@Composable
fun KacThemePresetCarousel(
    currentColorMode: ColorMode,
    currentKeyColor: Int,
    currentMiuixMonet: Boolean,
    currentPaletteStyle: PaletteStyle,
    cardColor: Color,
    contentColor: Color,
    accentColor: Color,
    outlineColor: Color,
    onApplyPreset: (KacThemePreset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(KacThemePresets, key = { it.id }) { preset ->
            val isActive = preset.keyColor == currentKeyColor &&
                preset.paletteStyle == currentPaletteStyle &&
                preset.miuixMonet == currentMiuixMonet &&
                ((preset.colorMode.isDark && currentColorMode.isDark) ||
                    (preset.colorMode.isSystem && currentColorMode.isSystem) ||
                    (!preset.colorMode.isDark && !preset.colorMode.isSystem && !currentColorMode.isDark && !currentColorMode.isSystem))

            val presetShape = kacSkinShape(16.dp)
            Surface(
                modifier = Modifier
                    .width(108.dp)
                    .clip(presetShape)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        onApplyPreset(preset)
                    },
                shape = presetShape,
                color = cardColor,
                border = BorderStroke(
                    width = if (isActive) 2.dp else 1.dp,
                    color = if (isActive) accentColor else outlineColor.copy(alpha = 0.22f),
                ),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(preset.previewSurface)
                            .border(0.5.dp, outlineColor.copy(alpha = 0.22f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(preset.previewPrimary),
                            )
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(preset.previewAccent),
                            )
                        }
                        if (isActive) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(preset.previewPrimary),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                        }
                    }

                    Text(
                        text = stringResource(preset.nameRes),
                        color = if (isActive) accentColor else contentColor,
                        fontSize = 12.sp,
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Visual color swatch picker row (works cleanly in both Miuix and Material).
 */
@Composable
fun KacVisualColorSwatchRow(
    selectedKeyColor: Int,
    dynamicSeedColor: Color,
    surfaceColor: Color,
    onSelectKeyColor: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val items = rememberSwatchEntries(dynamicSeedColor)

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(items, key = { it.first }) { (keyColor, color) ->
            val selected = selectedKeyColor == keyColor
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(surfaceColor)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                        onSelectKeyColor(keyColor)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = if (selected) size.minDimension * 0.34f else size.minDimension * 0.38f
                    if (keyColor == 0) {
                        // Split dynamic Monet circle
                        val arcSize = radius * 2f
                        val topLeft = Offset((size.width - arcSize) / 2f, (size.height - arcSize) / 2f)
                        drawArc(
                            color = color,
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = true,
                            topLeft = topLeft,
                            size = Size(arcSize, arcSize),
                        )
                        drawArc(
                            color = color.copy(alpha = 0.55f),
                            startAngle = 0f,
                            sweepAngle = 180f,
                            useCenter = true,
                            topLeft = topLeft,
                            size = Size(arcSize, arcSize),
                        )
                    } else {
                        drawCircle(color = color, radius = radius)
                    }
                    if (selected) {
                        drawCircle(
                            color = color,
                            radius = size.minDimension * 0.45f,
                            style = Stroke(width = 2.2.dp.toPx()),
                        )
                    }
                }
                if (selected) {
                    Icon(
                        imageVector = if (keyColor == 0) Icons.Rounded.AutoAwesome else Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

private fun rememberSwatchEntries(dynamicSeedColor: Color): List<Pair<Int, Color>> =
    buildList(keyColorOptions.size + 1) {
        add(0 to dynamicSeedColor)
        keyColorOptions.forEach { add(it to Color(it)) }
    }

/**
 * 2x2 Visual Skin Gallery (原生极简 / 樱语幻境 / 星穹终端 / 初音电音).
 * Each tile renders a genuine miniature preview of its full-app visual language
 * (frosted glass borders, sakura petals, Starrail gold-cyan HUD corner brackets, or Miku neon rim),
 * followed by a symmetrical 2-column action row for anime artwork & .fpt theme packs.
 */
@Composable
fun KacVisualSkinGallery(
    selectedSkin: me.weishu.kernelsu.ui.theme.KacUiSkin,
    isFetching: Boolean,
    hasHomeBanner: Boolean,
    cardColor: Color,
    contentColor: Color,
    accentColor: Color,
    outlineColor: Color,
    onSelectSkin: (me.weishu.kernelsu.ui.theme.KacUiSkin) -> Unit,
    onFetchAnimeWallpaper: () -> Unit,
    onFetchHomeBanner: () -> Unit,
    onPickLocalBanner: () -> Unit,
    onClearHomeBanner: () -> Unit,
    onImportFptPack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        me.weishu.kernelsu.ui.theme.KacUiSkin.entries.chunked(2).forEach { rowSkins ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowSkins.forEach { skin ->
                    val selected = skin == selectedSkin
                    val previewBg = when (skin) {
                        me.weishu.kernelsu.ui.theme.KacUiSkin.NATIVE ->
                            Brush.linearGradient(listOf(Color(0xFFF4F6FA), Color(0xFFE7ECF5)))
                        me.weishu.kernelsu.ui.theme.KacUiSkin.SAKURA_GLASS ->
                            Brush.linearGradient(listOf(Color(0xFFFFD8E8), Color(0xFFFFF2F7), Color(0xFFF5D0FE)))
                        me.weishu.kernelsu.ui.theme.KacUiSkin.STARRAIL_HUD ->
                            Brush.linearGradient(listOf(Color(0xFF0A1024), Color(0xFF162447), Color(0xFF0D1B36)))
                        me.weishu.kernelsu.ui.theme.KacUiSkin.NEON_MIKU ->
                            Brush.linearGradient(listOf(Color(0xFF071C21), Color(0xFF102A33), Color(0xFF1F1235)))
                    }
                    val miniCardFill = when (skin) {
                        me.weishu.kernelsu.ui.theme.KacUiSkin.NATIVE -> Color.White.copy(alpha = 0.94f)
                        me.weishu.kernelsu.ui.theme.KacUiSkin.SAKURA_GLASS -> Color.White.copy(alpha = 0.72f)
                        me.weishu.kernelsu.ui.theme.KacUiSkin.STARRAIL_HUD -> Color(0xFF14213D).copy(alpha = 0.84f)
                        me.weishu.kernelsu.ui.theme.KacUiSkin.NEON_MIKU -> Color(0xFF0D2129).copy(alpha = 0.82f)
                    }
                    val miniText = if (skin == me.weishu.kernelsu.ui.theme.KacUiSkin.STARRAIL_HUD || skin == me.weishu.kernelsu.ui.theme.KacUiSkin.NEON_MIKU) {
                        Color.White
                    } else {
                        Color(0xFF1C1E22)
                    }

                    val skinCardShape = kacSkinShape(18.dp)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(skinCardShape)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                onSelectSkin(skin)
                            },
                        shape = skinCardShape,
                        color = cardColor,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) skin.accentColor else outlineColor.copy(alpha = 0.2f),
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            // Live Miniature UI Skin Preview Canvas showing each skin's UNIQUE geometry
                            val miniInnerShape = skin.cardShape(8.dp)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(74.dp)
                                    .clip(skin.cardShape(12.dp))
                                    .background(previewBg)
                                    .padding(8.dp),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    // Mini Hero card showing each skin's actual border / HUD / cut-corner EQ rail
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                            .clip(miniInnerShape)
                                            .background(miniCardFill)
                                            .border(
                                                width = if (skin.isAcg) 1.dp else 0.dp,
                                                brush = Brush.linearGradient(listOf(skin.accentColor.copy(alpha = 0.8f), skin.secondaryAccent.copy(alpha = 0.8f))),
                                                shape = miniInnerShape,
                                            )
                                            .padding(horizontal = 7.dp, vertical = 5.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            ) {
                                                if (skin == me.weishu.kernelsu.ui.theme.KacUiSkin.NEON_MIKU) {
                                                    Box(
                                                        Modifier
                                                            .width(2.5.dp)
                                                            .fillMaxHeight()
                                                            .background(Brush.verticalGradient(listOf(skin.accentColor, skin.secondaryAccent)))
                                                    )
                                                }
                                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    Box(
                                                        Modifier
                                                            .width(32.dp)
                                                            .height(4.dp)
                                                            .clip(CircleShape)
                                                            .background(miniText.copy(alpha = 0.75f))
                                                    )
                                                    Box(
                                                        Modifier
                                                            .width(20.dp)
                                                            .height(3.dp)
                                                            .clip(CircleShape)
                                                            .background(skin.accentColor)
                                                    )
                                                }
                                            }
                                            if (skin == me.weishu.kernelsu.ui.theme.KacUiSkin.NEON_MIKU) {
                                                // Mini EQ spectrum bars preview
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                    verticalAlignment = Alignment.Bottom,
                                                ) {
                                                    listOf(8.dp, 14.dp, 10.dp, 16.dp).forEachIndexed { idx, h ->
                                                        Box(
                                                            Modifier
                                                                .width(2.5.dp)
                                                                .height(h)
                                                                .background(if (idx % 2 == 0) skin.accentColor else skin.secondaryAccent)
                                                        )
                                                    }
                                                }
                                            } else {
                                                Box(
                                                    Modifier
                                                        .size(14.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            Brush.linearGradient(listOf(skin.accentColor, skin.secondaryAccent))
                                                        )
                                                )
                                            }
                                        }
                                    }
                                    // Mini symmetrical dual cards
                                    Row(
                                        modifier = Modifier.fillMaxWidth().height(16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        repeat(2) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .clip(skin.cardShape(6.dp))
                                                    .background(miniCardFill)
                                                    .border(
                                                        width = if (skin.isAcg) 0.7.dp else 0.dp,
                                                        color = skin.accentColor.copy(alpha = 0.45f),
                                                        shape = skin.cardShape(6.dp),
                                                    )
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = skin.label,
                                        color = if (selected) skin.accentColor else contentColor,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = skin.subtitle,
                                        color = contentColor.copy(alpha = 0.62f),
                                        fontSize = 10.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(skin.accentColor),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(12.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Symmetrical 2-column artwork & .fpt action bar
        val btnShape = kacSkinShape(14.dp)
        val primaryBtnBg = accentColor.copy(alpha = 0.22f).compositeOver(cardColor)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(btnShape)
                    .background(primaryBtnBg)
                    .border(1.dp, accentColor.copy(alpha = 0.55f), btnShape)
                    .clickable(enabled = !isFetching, onClick = onFetchAnimeWallpaper)
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (isFetching) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = accentColor, strokeWidth = 2.dp)
                } else {
                    Text("随机插画", color = accentColor, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(btnShape)
                    .background(cardColor)
                    .border(1.dp, outlineColor.copy(alpha = 0.22f), btnShape)
                    .clickable(enabled = !isFetching, onClick = onImportFptPack)
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("导入 .fpt 主题包", color = contentColor, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
            }
        }

        // Symmetrical 2-column top header sticker card controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(btnShape)
                    .background(cardColor)
                    .border(1.dp, outlineColor.copy(alpha = 0.22f), btnShape)
                    .clickable(enabled = !isFetching, onClick = onFetchHomeBanner)
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("随机头部贴纸", color = contentColor, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(btnShape)
                    .background(cardColor)
                    .border(1.dp, outlineColor.copy(alpha = 0.22f), btnShape)
                    .clickable(
                        enabled = !isFetching,
                        onClick = if (hasHomeBanner) onClearHomeBanner else onPickLocalBanner,
                    )
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (hasHomeBanner) "清除头部贴纸" else "自选头部贴纸",
                    color = contentColor,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

/**
 * Launcher App Icon & Disguise selector (KernelAC Default / Stealth Shield / System Tools / Calculator).
 */
@Composable
fun KacLauncherIconSelectorRow(
    selectedIconId: String,
    cardColor: Color,
    contentColor: Color,
    accentColor: Color,
    outlineColor: Color,
    onSelectIcon: (KacLauncherIcon) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        KacLauncherIcon.entries.forEach { icon ->
            val selected = icon.id == selectedIconId
            val tileShape = kacSkinShape(16.dp)
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(tileShape)
                    .clickable { onSelectIcon(icon) },
                shape = tileShape,
                color = if (selected) accentColor.copy(alpha = 0.22f).compositeOver(cardColor) else cardColor,
                border = BorderStroke(
                    if (selected) 1.5.dp else 1.dp,
                    if (selected) accentColor else outlineColor.copy(alpha = 0.22f),
                ),
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (icon == KacLauncherIcon.DEFAULT) Color(0xFF16181C) else Color.Transparent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(icon.previewIconRes),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(if (icon == KacLauncherIcon.DEFAULT) 56.dp else 44.dp),
                        )
                    }
                    Text(
                        text = stringResource(icon.labelRes),
                        color = if (selected) accentColor else contentColor,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
