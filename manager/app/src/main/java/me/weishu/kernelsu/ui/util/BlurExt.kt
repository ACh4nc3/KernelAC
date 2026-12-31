package me.weishu.kernelsu.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import me.weishu.kernelsu.ui.component.liquid.rememberCombinedBackdrop
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme

val LocalPageBackdrop = compositionLocalOf<LayerBackdrop?> { null }

/**
 * Full-screen opaque wallpaper + skin atmosphere backdrop provided by MainActivity (and pushed route wrappers).
 * Combining it underneath each screen's content LayerBackdrop guarantees zero alpha=0 holes during
 * GlassTopAppBar progressiveBlur and Liquid Glass lens refraction — eliminating image tearing while
 * preserving full real-time blur.
 */
val LocalWallpaperBackdrop = compositionLocalOf<Backdrop?> { null }

@Composable
fun rememberBlurBackdrop(enableBlur: Boolean): LayerBackdrop? {
    if (!enableBlur || !isRuntimeShaderSupported()) return null
    return rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
}

@Composable
fun rememberEffectiveBackdrop(contentBackdrop: LayerBackdrop?): Backdrop? {
    if (contentBackdrop == null) return null
    val wallpaper = LocalWallpaperBackdrop.current
    return if (wallpaper != null) {
        rememberCombinedBackdrop(wallpaper, contentBackdrop)
    } else {
        contentBackdrop
    }
}
