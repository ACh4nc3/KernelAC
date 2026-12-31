package me.weishu.kernelsu.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowInsetsControllerCompat
import com.materialkolor.dynamiccolor.ColorSpec
import me.weishu.kernelsu.ui.webui.MonetColorsProvider
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle

@Composable
fun MiuixKernelSUTheme(
    appSettings: AppSettings,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDarkTheme = isSystemInDarkTheme()
    val darkTheme = appSettings.colorMode.isDark || (appSettings.colorMode.isSystem && systemDarkTheme)
    val controller = rememberMiuixThemeController(appSettings, darkTheme)

    MiuixTheme(
        controller = controller,
        content = {
            LaunchedEffect(darkTheme) {
                val window = (context as? Activity)?.window ?: return@LaunchedEffect
                WindowInsetsControllerCompat(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
            val colors = MiuixTheme.colorScheme
            val pureBlack = appSettings.miuixPureBlack && darkTheme
            val hasCustomBg = LocalBackgroundImagePath.current.isNotEmpty()
            val uiSkin = LocalKacUiSkin.current
            val cardAlpha = LocalCardBackgroundAlpha.current
            val resolvedColors = remember(colors, pureBlack, hasCustomBg, uiSkin, cardAlpha, darkTheme) {
                val base = if (pureBlack && !uiSkin.isAcg) colors.withPureBlackBackground() else colors
                // High-contrast typography tokens guaranteed legible over ANY random illustration
                val crispOnSurface = if (darkTheme) Color(0xFFF3F6FC) else Color(0xFF14171F)
                val crispSummary = if (darkTheme) Color(0xFFB4C0D6) else Color(0xFF424A59)
                when {
                    uiSkin == KacUiSkin.SAKURA_GLASS -> {
                        val cardFill = if (darkTheme) Color(0xFF21131E) else Color(0xFFFFF8FB)
                        val secFill = if (darkTheme) Color(0xFF331B2D) else Color(0xFFFFE9F2)
                        val effAlpha = cardAlpha.coerceIn(0.68f, 0.92f)
                        base.copy(
                            background = Color.Transparent,
                            surface = Color.Transparent,
                            onBackground = crispOnSurface,
                            onSurface = crispOnSurface,
                            onSurfaceVariantSummary = crispSummary,
                            surfaceContainer = cardFill.copy(alpha = effAlpha),
                            secondaryContainer = secFill.copy(alpha = (effAlpha + 0.06f).coerceAtMost(0.95f)),
                            surfaceContainerHigh = cardFill.copy(alpha = (effAlpha + 0.12f).coerceIn(0.88f, 0.98f)),
                        )
                    }
                    uiSkin == KacUiSkin.STARRAIL_HUD -> {
                        val cardFill = Color(0xFF0E172B)
                        val secFill = Color(0xFF172442)
                        val effAlpha = cardAlpha.coerceIn(0.72f, 0.92f)
                        base.copy(
                            background = Color.Transparent,
                            surface = Color.Transparent,
                            onBackground = Color(0xFFF3F6FC),
                            onSurface = Color(0xFFF3F6FC),
                            onSurfaceVariantSummary = Color(0xFFB4C0D6),
                            surfaceContainer = cardFill.copy(alpha = effAlpha),
                            secondaryContainer = secFill.copy(alpha = (effAlpha + 0.06f).coerceAtMost(0.95f)),
                            surfaceContainerHigh = cardFill.copy(alpha = (effAlpha + 0.12f).coerceIn(0.90f, 0.98f)),
                        )
                    }
                    uiSkin == KacUiSkin.NEON_MIKU -> {
                        val cardFill = if (darkTheme) Color(0xFF0B171D) else Color(0xFFF2FCFB)
                        val secFill = if (darkTheme) Color(0xFF132932) else Color(0xFFDEF7F4)
                        val effAlpha = cardAlpha.coerceIn(0.70f, 0.92f)
                        base.copy(
                            background = Color.Transparent,
                            surface = Color.Transparent,
                            onBackground = crispOnSurface,
                            onSurface = crispOnSurface,
                            onSurfaceVariantSummary = crispSummary,
                            surfaceContainer = cardFill.copy(alpha = effAlpha),
                            secondaryContainer = secFill.copy(alpha = (effAlpha + 0.06f).coerceAtMost(0.95f)),
                            surfaceContainerHigh = cardFill.copy(alpha = (effAlpha + 0.12f).coerceIn(0.88f, 0.98f)),
                        )
                    }
                    hasCustomBg -> base.copy(
                        background = Color.Transparent,
                        surface = Color.Transparent,
                        onBackground = crispOnSurface,
                        onSurface = crispOnSurface,
                        onSurfaceVariantSummary = crispSummary,
                        surfaceContainer = base.surfaceContainer.copy(alpha = cardAlpha.coerceIn(0.68f, 0.96f)),
                        secondaryContainer = base.secondaryContainer.copy(alpha = (cardAlpha + 0.10f).coerceAtMost(0.96f)),
                        surfaceContainerHigh = base.surfaceContainerHigh.copy(alpha = (cardAlpha + 0.16f).coerceIn(0.90f, 1f)),
                    )
                    else -> base
                }
            }
            val customFont = LocalCustomFontFamily.current
            val baseTextStyles = MiuixTheme.textStyles
            val resolvedTextStyles = remember(baseTextStyles, customFont) {
                baseTextStyles.withFontFamily(customFont)
            }
            MiuixTheme(colors = resolvedColors, textStyles = resolvedTextStyles) {
                MonetColorsProvider.UpdateCss()
                content()
            }
        }
    )
}

@Composable
internal fun rememberMiuixThemeController(appSettings: AppSettings, darkTheme: Boolean): ThemeController {
    val context = LocalContext.current
    val seed = when {
        appSettings.keyColor != 0 -> Color(appSettings.keyColor)
        appSettings.colorMode.isMonet ->
            (if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)).primary
        else -> null
    }
    return remember(appSettings, darkTheme, seed) {
        ThemeController(
            colorSchemeMode = when (appSettings.colorMode) {
                ColorMode.SYSTEM -> ColorSchemeMode.System
                ColorMode.LIGHT -> ColorSchemeMode.Light
                ColorMode.DARK -> ColorSchemeMode.Dark
                ColorMode.MONET_SYSTEM -> ColorSchemeMode.MonetSystem
                ColorMode.MONET_LIGHT -> ColorSchemeMode.MonetLight
                ColorMode.MONET_DARK, ColorMode.DARK_AMOLED -> ColorSchemeMode.MonetDark
            },
            keyColor = seed,
            isDark = darkTheme,
            paletteStyle = ThemePaletteStyle.valueOf(appSettings.paletteStyle.name),
            colorSpec = if (appSettings.colorSpec.effectiveFor(appSettings.paletteStyle) == ColorSpec.SpecVersion.SPEC_2025) {
                ThemeColorSpec.Spec2025
            } else {
                ThemeColorSpec.Spec2021
            },
        )
    }
}

internal fun Colors.withPureBlackBackground(): Colors = copy(background = Color.Black, surface = Color.Black)
