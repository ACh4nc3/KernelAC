package me.weishu.kernelsu.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.weishu.kernelsu.R
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

@Immutable
data class KacThemePreset(
    val id: String,
    @StringRes val nameRes: Int,
    val colorMode: ColorMode,
    val miuixMonet: Boolean,
    val miuixPureBlack: Boolean,
    val keyColor: Int,
    val paletteStyle: PaletteStyle,
    val previewPrimary: Color,
    val previewSurface: Color,
    val previewAccent: Color,
)

val KacThemePresets: List<KacThemePreset> = listOf(
    KacThemePreset(
        id = "dynamic_monet",
        nameRes = R.string.kac_preset_dynamic_monet,
        colorMode = ColorMode.MONET_SYSTEM,
        miuixMonet = true,
        miuixPureBlack = true,
        keyColor = 0,
        paletteStyle = PaletteStyle.TonalSpot,
        previewPrimary = Color(0xFF3A7AFE),
        previewSurface = Color(0xFFEAF1FF),
        previewAccent = Color(0xFF7B61FF),
    ),
    KacThemePreset(
        id = "obsidian_cyan",
        nameRes = R.string.kac_preset_obsidian_cyan,
        colorMode = ColorMode.MONET_DARK,
        miuixMonet = true,
        miuixPureBlack = true,
        keyColor = Color(0xFF00BCD4).toArgb(),
        paletteStyle = PaletteStyle.Vibrant,
        previewPrimary = Color(0xFF00BCD4),
        previewSurface = Color(0xFF060A0D),
        previewAccent = Color(0xFF4DD0E1),
    ),
    KacThemePreset(
        id = "amoled_pitch",
        nameRes = R.string.kac_preset_amoled_pitch,
        colorMode = ColorMode.DARK_AMOLED,
        miuixMonet = true,
        miuixPureBlack = true,
        keyColor = Color(0xFF2196F3).toArgb(),
        paletteStyle = PaletteStyle.Neutral,
        previewPrimary = Color(0xFF2196F3),
        previewSurface = Color(0xFF000000),
        previewAccent = Color(0xFF64B5F6),
    ),
    KacThemePreset(
        id = "sakura_blossom",
        nameRes = R.string.kac_preset_sakura_blossom,
        colorMode = ColorMode.MONET_LIGHT,
        miuixMonet = true,
        miuixPureBlack = false,
        keyColor = Color(0xFFFF9CA8).toArgb(),
        paletteStyle = PaletteStyle.Expressive,
        previewPrimary = Color(0xFFE91E63),
        previewSurface = Color(0xFFFFF4F6),
        previewAccent = Color(0xFFFF9CA8),
    ),
    KacThemePreset(
        id = "emerald_forest",
        nameRes = R.string.kac_preset_emerald_forest,
        colorMode = ColorMode.MONET_SYSTEM,
        miuixMonet = true,
        miuixPureBlack = true,
        keyColor = Color(0xFF009688).toArgb(),
        paletteStyle = PaletteStyle.Fidelity,
        previewPrimary = Color(0xFF009688),
        previewSurface = Color(0xFF0B1715),
        previewAccent = Color(0xFF4DB6AC),
    ),
    KacThemePreset(
        id = "cyber_violet",
        nameRes = R.string.kac_preset_cyber_violet,
        colorMode = ColorMode.MONET_DARK,
        miuixMonet = true,
        miuixPureBlack = true,
        keyColor = Color(0xFF9C27B0).toArgb(),
        paletteStyle = PaletteStyle.Expressive,
        previewPrimary = Color(0xFF9C27B0),
        previewSurface = Color(0xFF100816),
        previewAccent = Color(0xFFCE93D8),
    ),
    KacThemePreset(
        id = "warm_amber",
        nameRes = R.string.kac_preset_warm_amber,
        colorMode = ColorMode.MONET_LIGHT,
        miuixMonet = true,
        miuixPureBlack = false,
        keyColor = Color(0xFFFF9800).toArgb(),
        paletteStyle = PaletteStyle.Vibrant,
        previewPrimary = Color(0xFFFF9800),
        previewSurface = Color(0xFFFFF8EE),
        previewAccent = Color(0xFFFFC107),
    ),
    KacThemePreset(
        id = "classic_miuix",
        nameRes = R.string.kac_preset_classic_miuix,
        colorMode = ColorMode.SYSTEM,
        miuixMonet = false,
        miuixPureBlack = false,
        keyColor = 0,
        paletteStyle = PaletteStyle.TonalSpot,
        previewPrimary = Color(0xFF3482FF),
        previewSurface = Color(0xFFF5F6FA),
        previewAccent = Color(0xFF1A1C1E),
    ),
)

@Immutable
data class KacThemeConfigBackup(
    val uiMode: String,
    val themeMode: Int,
    val miuixMonet: Boolean,
    val miuixPureBlack: Boolean,
    val keyColor: Int,
    val colorStyle: String,
    val colorSpec: String,
    val enableBlur: Boolean,
    val enableFloatingBottomBar: Boolean,
    val cardBackgroundAlphaPercent: Int,
    val customBackgroundBlurPercent: Int,
    val customBackgroundScrimPercent: Int,
) {
    fun toJsonString(): String = JSONObject().apply {
        put("format", "kac_theme_v1")
        put("uiMode", uiMode)
        put("themeMode", themeMode)
        put("miuixMonet", miuixMonet)
        put("miuixPureBlack", miuixPureBlack)
        put("keyColor", keyColor)
        put("colorStyle", colorStyle)
        put("colorSpec", colorSpec)
        put("enableBlur", enableBlur)
        put("enableFloatingBottomBar", enableFloatingBottomBar)
        put("cardBackgroundAlphaPercent", cardBackgroundAlphaPercent)
        put("customBackgroundBlurPercent", customBackgroundBlurPercent)
        put("customBackgroundScrimPercent", customBackgroundScrimPercent)
    }.toString(2)

    companion object {
        fun fromJsonString(raw: String): KacThemeConfigBackup? = runCatching {
            val obj = JSONObject(raw)
            // Compatible with both KernelAC JSON and FolkPatch / FinaSU .fpt JSON exports
            val fptKeyHex = obj.optString("primaryColor", obj.optString("seedColor", "")).trim().removePrefix("#")
            val parsedFptColor = fptKeyHex.toLongOrNull(16)?.let { (0xFF000000L or it).toInt() }
            val resolvedKeyColor = if (obj.has("keyColor")) obj.optInt("keyColor", 0) else (parsedFptColor ?: 0)
            val resolvedAlpha = if (obj.has("cardBackgroundAlphaPercent")) {
                obj.optInt("cardBackgroundAlphaPercent", 78)
            } else if (obj.has("cardAlpha")) {
                (obj.optDouble("cardAlpha", 0.78) * 100.0).toInt()
            } else {
                78
            }
            KacThemeConfigBackup(
                uiMode = obj.optString("uiMode", "miuix"),
                themeMode = obj.optInt("themeMode", if (obj.optBoolean("darkTheme", false)) 5 else 0),
                miuixMonet = obj.optBoolean("miuixMonet", resolvedKeyColor != 0),
                miuixPureBlack = obj.optBoolean("miuixPureBlack", obj.optBoolean("amoled", true)),
                keyColor = resolvedKeyColor,
                colorStyle = obj.optString("colorStyle", PaletteStyle.TonalSpot.name),
                colorSpec = obj.optString("colorSpec", "SPEC_2025"),
                enableBlur = obj.optBoolean("enableBlur", true),
                enableFloatingBottomBar = obj.optBoolean("enableFloatingBottomBar", true),
                cardBackgroundAlphaPercent = resolvedAlpha.coerceIn(20, 100),
                customBackgroundBlurPercent = obj.optInt("customBackgroundBlurPercent", 20).coerceIn(0, 100),
                customBackgroundScrimPercent = obj.optInt("customBackgroundScrimPercent", 30).coerceIn(-60, 80),
            )
        }.getOrNull()
    }
}

/**
 * Lightweight, zero-dependency wallpaper storage & downsampled in-memory cache.
 * Decodes images once on Dispatchers.IO at display-friendly resolution so scrolling stays at 120fps
 * with zero per-frame allocation or background battery overhead.
 */
object KacWallpaperStore {
    private const val WALLPAPER_FILENAME = "kac_custom_wallpaper.jpg"
    private const val MAX_DECODE_DIM = 1600
    private const val MAX_CACHE_ENTRIES = 3

    private val bitmapCache = ConcurrentHashMap<String, ImageBitmap>()

    fun saveFromUri(context: Context, uri: Uri): String? = runCatching {
        val target = File(context.filesDir, WALLPAPER_FILENAME)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sample = 1
        while (maxDim / (sample * 2) >= MAX_DECODE_DIM) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        } ?: return null

        FileOutputStream(target).use { out ->
            decoded.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        decoded.recycle()
        invalidateCache()
        target.absolutePath
    }.getOrNull()

    fun invalidateCache() {
        bitmapCache.clear()
    }

    fun clear(context: Context) {
        runCatching {
            File(context.filesDir, WALLPAPER_FILENAME).delete()
        }
        invalidateCache()
    }

    suspend fun loadBitmap(path: String, updatedAt: Long): ImageBitmap? {
        if (path.isBlank()) return null
        val key = "$path#$updatedAt"
        bitmapCache[key]?.let { return it }
        return withContext(Dispatchers.IO) {
            val file = File(path)
            if (!file.isFile) return@withContext null
            runCatching {
                val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return@runCatching null
                val imageBitmap = bmp.asImageBitmap()
                if (bitmapCache.size >= MAX_CACHE_ENTRIES) {
                    bitmapCache.keys.firstOrNull()?.let { bitmapCache.remove(it) }
                }
                bitmapCache[key] = imageBitmap
                imageBitmap
            }.getOrNull()
        }
    }
}

@Composable
fun rememberKacWallpaperBitmap(path: String, updatedAt: Long): ImageBitmap? {
    var bitmap by remember(path, updatedAt) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(path, updatedAt) {
        bitmap = KacWallpaperStore.loadBitmap(path, updatedAt)
    }
    return bitmap
}

/**
 * Draws the user's custom wallpaper with GPU blur (Android 12+) and contrast-preserving scrim.
 */
@Composable
fun KacWallpaperLayer(
    path: String,
    updatedAt: Long,
    blurPercent: Int,
    scrimPercent: Int,
    modifier: Modifier = Modifier,
) {
    if (path.isBlank()) return
    val bitmap = rememberKacWallpaperBitmap(path, updatedAt) ?: return
    val blurDp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurPercent > 0) {
        (blurPercent / 100f * 28f).dp
    } else {
        0.dp
    }
    val scrimColor = remember(scrimPercent) {
        when {
            scrimPercent > 0 -> Color.Black.copy(alpha = (scrimPercent / 100f).coerceIn(0f, 0.85f))
            scrimPercent < 0 -> Color.White.copy(alpha = (-scrimPercent / 100f).coerceIn(0f, 0.70f))
            else -> Color.Transparent
        }
    }
    Box(modifier = modifier.fillMaxSize()) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .then(if (blurDp > 0.dp) Modifier.blur(blurDp) else Modifier),
        )
        if (scrimColor != Color.Transparent) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scrimColor),
            )
        }
    }
}
