package me.weishu.kernelsu.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowInsetsControllerCompat
import me.weishu.kernelsu.ui.webui.MonetColorsProvider

@Composable
fun MaterialKernelSUTheme(
    appSettings: AppSettings,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDarkTheme = isSystemInDarkTheme()
    val darkTheme = appSettings.colorMode.isDark || (appSettings.colorMode.isSystem && systemDarkTheme)
    val amoledMode = appSettings.colorMode.isAmoled
    val uiSkin = LocalKacUiSkin.current
    val dynamicColor = appSettings.keyColor == 0 && !uiSkin.isAcg
    val effectiveSeed = when {
        appSettings.keyColor != 0 -> Color(appSettings.keyColor)
        uiSkin.isAcg -> uiSkin.accentColor
        else -> Color.Unspecified
    }

    val colorScheme = rememberKernelSUColorScheme(
        seedColor = effectiveSeed,
        isDark = darkTheme,
        isAmoled = amoledMode && !uiSkin.isAcg,
        paletteStyle = appSettings.paletteStyle,
        colorSpec = appSettings.colorSpec,
    )

    LaunchedEffect(darkTheme) {
        val window = (context as? Activity)?.window ?: return@LaunchedEffect
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = !darkTheme
            isAppearanceLightNavigationBars = !darkTheme
        }
    }

    val animatedColorScheme = colorScheme.animateAsState()
    val hasCustomBg = LocalBackgroundImagePath.current.isNotEmpty()
    val cardAlpha = LocalCardBackgroundAlpha.current
    val resolvedScheme = remember(animatedColorScheme, hasCustomBg, uiSkin, cardAlpha, darkTheme) {
        val crispOnSurface = if (darkTheme) Color(0xFFF3F6FC) else Color(0xFF14171F)
        val crispVariant = if (darkTheme) Color(0xFFB4C0D6) else Color(0xFF424A59)
        when {
            uiSkin == KacUiSkin.SAKURA_GLASS -> {
                val cardFill = if (darkTheme) Color(0xFF21131E) else Color(0xFFFFF8FB)
                val secFill = if (darkTheme) Color(0xFF331B2D) else Color(0xFFFFE9F2)
                val effAlpha = cardAlpha.coerceIn(0.68f, 0.92f)
                animatedColorScheme.copy(
                    background = Color.Transparent,
                    surface = Color.Transparent,
                    onBackground = crispOnSurface,
                    onSurface = crispOnSurface,
                    onSurfaceVariant = crispVariant,
                    surfaceBright = cardFill.copy(alpha = effAlpha),
                    surfaceContainerLowest = cardFill.copy(alpha = effAlpha),
                    surfaceContainerLow = cardFill.copy(alpha = effAlpha),
                    surfaceContainer = cardFill.copy(alpha = effAlpha),
                    surfaceContainerHigh = cardFill.copy(alpha = (effAlpha + 0.10f).coerceIn(0.86f, 0.98f)),
                    surfaceContainerHighest = secFill.copy(alpha = (effAlpha + 0.06f).coerceAtMost(0.95f)),
                    secondaryContainer = secFill.copy(alpha = (effAlpha + 0.06f).coerceAtMost(0.95f)),
                )
            }
            uiSkin == KacUiSkin.STARRAIL_HUD -> {
                val cardFill = Color(0xFF0E172B)
                val secFill = Color(0xFF172442)
                val effAlpha = cardAlpha.coerceIn(0.72f, 0.92f)
                animatedColorScheme.copy(
                    background = Color.Transparent,
                    surface = Color.Transparent,
                    onBackground = Color(0xFFF3F6FC),
                    onSurface = Color(0xFFF3F6FC),
                    onSurfaceVariant = Color(0xFFB4C0D6),
                    surfaceBright = cardFill.copy(alpha = effAlpha),
                    surfaceContainerLowest = cardFill.copy(alpha = effAlpha),
                    surfaceContainerLow = cardFill.copy(alpha = effAlpha),
                    surfaceContainer = cardFill.copy(alpha = effAlpha),
                    surfaceContainerHigh = cardFill.copy(alpha = (effAlpha + 0.10f).coerceIn(0.88f, 0.98f)),
                    surfaceContainerHighest = secFill.copy(alpha = (effAlpha + 0.06f).coerceAtMost(0.95f)),
                    secondaryContainer = secFill.copy(alpha = (effAlpha + 0.06f).coerceAtMost(0.95f)),
                )
            }
            uiSkin == KacUiSkin.NEON_MIKU -> {
                val cardFill = if (darkTheme) Color(0xFF0B171D) else Color(0xFFF2FCFB)
                val secFill = if (darkTheme) Color(0xFF132932) else Color(0xFFDEF7F4)
                val effAlpha = cardAlpha.coerceIn(0.70f, 0.92f)
                animatedColorScheme.copy(
                    background = Color.Transparent,
                    surface = Color.Transparent,
                    onBackground = crispOnSurface,
                    onSurface = crispOnSurface,
                    onSurfaceVariant = crispVariant,
                    surfaceBright = cardFill.copy(alpha = effAlpha),
                    surfaceContainerLowest = cardFill.copy(alpha = effAlpha),
                    surfaceContainerLow = cardFill.copy(alpha = effAlpha),
                    surfaceContainer = cardFill.copy(alpha = effAlpha),
                    surfaceContainerHigh = cardFill.copy(alpha = (effAlpha + 0.10f).coerceIn(0.88f, 0.98f)),
                    surfaceContainerHighest = secFill.copy(alpha = (effAlpha + 0.06f).coerceAtMost(0.95f)),
                    secondaryContainer = secFill.copy(alpha = (effAlpha + 0.06f).coerceAtMost(0.95f)),
                )
            }
            hasCustomBg -> {
                val effAlpha = cardAlpha.coerceIn(0.68f, 0.96f)
                animatedColorScheme.copy(
                    background = Color.Transparent,
                    surface = Color.Transparent,
                    onBackground = crispOnSurface,
                    onSurface = crispOnSurface,
                    onSurfaceVariant = crispVariant,
                    surfaceBright = animatedColorScheme.surfaceBright.copy(alpha = effAlpha),
                    surfaceContainerLowest = animatedColorScheme.surfaceContainerLowest.copy(alpha = effAlpha),
                    surfaceContainerLow = animatedColorScheme.surfaceContainerLow.copy(alpha = effAlpha),
                    surfaceContainer = animatedColorScheme.surfaceContainer.copy(alpha = effAlpha),
                    surfaceContainerHigh = animatedColorScheme.surfaceContainerHigh.copy(alpha = (effAlpha + 0.12f).coerceIn(0.88f, 0.98f)),
                    surfaceContainerHighest = animatedColorScheme.surfaceContainerHighest.copy(alpha = (effAlpha + 0.08f).coerceAtMost(0.96f)),
                )
            }
            else -> animatedColorScheme
        }
    }

    val customFont = LocalCustomFontFamily.current
    val resolvedTypography = remember(customFont) { Typography.withFontFamily(customFont) }

    MaterialExpressiveTheme(
        colorScheme = resolvedScheme,
        motionScheme = MotionScheme.expressive(),
        typography = resolvedTypography,
        content = {
            MonetColorsProvider.UpdateCss(colorScheme)
            content()
        }
    )
}
