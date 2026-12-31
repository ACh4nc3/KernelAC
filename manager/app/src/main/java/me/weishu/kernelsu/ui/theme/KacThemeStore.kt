package me.weishu.kernelsu.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.compose.runtime.Immutable
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import java.util.zip.ZipFile

enum class AnimeArtChannel(
    val id: String,
    val label: String,
    val urls: List<String>,
) {
    ANIME_GENERAL(
        id = "ycy",
        label = "精选",
        urls = listOf("https://t.alcy.cc/ycy", "https://www.loliapi.com/acg/pe/"),
    ),
    ANIME_MOE(
        id = "moez",
        label = "萌系",
        urls = listOf("https://t.alcy.cc/moez", "https://t.alcy.cc/mp"),
    ),
    ANIME_WIDE(
        id = "pc",
        label = "横屏插画",
        urls = listOf("https://t.alcy.cc/pc", "https://www.loliapi.com/acg/pc/"),
    ),
}

@Immutable
data class AnimeArtworkResult(
    val filePath: String,
    val dominantAccentColor: Int,
    val isLightBackdrop: Boolean,
)

@Immutable
data class FptImportResult(
    val config: KacThemeConfigBackup?,
    val wallpaperPath: String?,
    val extractedAccentColor: Int?,
)

/**
 * Authentic Anime Artwork & .fpt Theme Package engine.
 * - Fetches real high-res SFW anime illustrations (verified direct in China without VPN).
 * - Automatically extracts a harmonious Monet accent color directly from the illustration pixels.
 * - Parses real FolkPatch / FinaSU .fpt ZIP theme packages (embedded wallpaper + JSON config).
 */
object KacThemeStore {
    private const val WALLPAPER_FILE = "kac_custom_wallpaper.jpg"
    private const val HOME_BANNER_FILE = "kac_home_banner.jpg"
    private const val MAX_DIM = 1920

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    fun fetchAnimeArtwork(
        context: Context,
        channel: AnimeArtChannel,
        asHomeBanner: Boolean = false,
    ): Result<AnimeArtworkResult> = runCatching {
        var bytes: ByteArray? = null
        var lastErr: Throwable? = null
        for (url in channel.urls) {
            try {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "KernelAC/2.0")
                    .header("Accept", "image/webp,image/jpeg,image/png,image/*")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    val ct = resp.header("Content-Type").orEmpty().lowercase()
                    val data = resp.body.bytes()
                    if (data.size < 4096 || (ct.isNotEmpty() && !ct.startsWith("image/"))) {
                        error("非图片响应")
                    }
                    bytes = data
                }
                if (bytes != null) break
            } catch (t: Throwable) {
                lastErr = t
            }
        }
        val raw = bytes ?: throw (lastErr ?: IllegalStateException("获取插画失败"))
        val decoded = decodeBounded(raw) ?: error("图片解码失败")
        val accent = extractDominantAccentColor(decoded)
        val isLight = isBitmapOverallLight(decoded)

        val target = File(context.filesDir, if (asHomeBanner) HOME_BANNER_FILE else WALLPAPER_FILE)
        FileOutputStream(target).use { out ->
            decoded.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        decoded.recycle()
        if (!asHomeBanner) KacWallpaperStore.invalidateCache()

        AnimeArtworkResult(
            filePath = target.absolutePath,
            dominantAccentColor = accent,
            isLightBackdrop = isLight,
        )
    }

    fun saveHomeBannerFromUri(context: Context, uri: Uri): String? = runCatching {
        val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        val decoded = decodeBounded(raw) ?: return null
        val target = File(context.filesDir, HOME_BANNER_FILE)
        FileOutputStream(target).use { out ->
            decoded.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        decoded.recycle()
        target.absolutePath
    }.getOrNull()

    fun clearHomeBanner(context: Context) {
        runCatching { File(context.filesDir, HOME_BANNER_FILE).delete() }
    }

    /**
     * Imports either a real .fpt ZIP theme archive (FolkPatch / FinaSU format with embedded anime
     * wallpaper + config JSON) OR a plain KernelAC / .fpt JSON theme file.
     */
    fun importThemePackage(context: Context, uri: Uri): Result<FptImportResult> = runCatching {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("无法读取主题包")
        if (rawBytes.size < 4) error("文件为空")

        val isZip = rawBytes[0] == 0x50.toByte() && rawBytes[1] == 0x4B.toByte()
        if (!isZip) {
            val cfg = KacThemeConfigBackup.fromJsonString(rawBytes.toString(Charsets.UTF_8))
                ?: error("无效的主题格式")
            return@runCatching FptImportResult(config = cfg, wallpaperPath = null, extractedAccentColor = null)
        }

        val tmpZip = File(context.cacheDir, "kac_fpt_${System.nanoTime()}.zip")
        try {
            tmpZip.writeBytes(rawBytes)
            ZipFile(tmpZip).use { zf ->
                var parsedConfig: KacThemeConfigBackup? = null
                var bestImageBytes: ByteArray? = null
                var bestImageScore = -1L

                val entries = zf.entries()
                while (entries.hasMoreElements()) {
                    val e = entries.nextElement()
                    if (e.isDirectory) continue
                    val nameLower = e.name.lowercase()
                    if (nameLower.endsWith(".json") && parsedConfig == null && e.size < 256 * 1024L) {
                        val txt = runCatching { zf.getInputStream(e).bufferedReader().use { it.readText() } }.getOrNull()
                        if (!txt.isNullOrBlank()) {
                            parsedConfig = KacThemeConfigBackup.fromJsonString(txt)
                        }
                    } else if (
                        nameLower.endsWith(".png") ||
                        nameLower.endsWith(".jpg") ||
                        nameLower.endsWith(".jpeg") ||
                        nameLower.endsWith(".webp")
                    ) {
                        // Prefer background/wallpaper over small preview thumbnails
                        val priorityBoost = when {
                            nameLower.contains("background") || nameLower.contains("wallpaper") || nameLower.contains("bg") -> 10_000_000L
                            nameLower.contains("preview") || nameLower.contains("thumb") -> 0L
                            else -> 2_000_000L
                        }
                        val score = priorityBoost + e.size.coerceAtLeast(0L)
                        if (score > bestImageScore && e.size < 20L * 1024L * 1024L) {
                            val imgBytes = runCatching { zf.getInputStream(e).use { it.readBytes() } }.getOrNull()
                            if (imgBytes != null && imgBytes.size > 4096) {
                                bestImageBytes = imgBytes
                                bestImageScore = score
                            }
                        }
                    }
                }

                var wallPath: String? = null
                var accent: Int? = null
                if (bestImageBytes != null) {
                    val bmp = decodeBounded(bestImageBytes)
                    if (bmp != null) {
                        accent = extractDominantAccentColor(bmp)
                        val target = File(context.filesDir, WALLPAPER_FILE)
                        FileOutputStream(target).use { out ->
                            bmp.compress(Bitmap.CompressFormat.JPEG, 92, out)
                        }
                        bmp.recycle()
                        KacWallpaperStore.invalidateCache()
                        wallPath = target.absolutePath
                    }
                }

                if (parsedConfig == null && wallPath == null) {
                    error("未在主题包中找到壁纸或配置")
                }
                FptImportResult(
                    config = parsedConfig,
                    wallpaperPath = wallPath,
                    extractedAccentColor = accent,
                )
            }
        } finally {
            tmpZip.delete()
        }
    }

    private fun decodeBounded(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val maxSide = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sample = 1
        while (maxSide / (sample * 2) >= MAX_DIM) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    /**
     * Extracts a vibrant, pleasant Monet seed color directly from an anime illustration.
     */
    private fun extractDominantAccentColor(bitmap: Bitmap): Int {
        val scaled = Bitmap.createScaledBitmap(bitmap, 48, 48, true)
        val hsv = FloatArray(3)
        val hueBuckets = FloatArray(36)
        val bucketR = FloatArray(36)
        val bucketG = FloatArray(36)
        val bucketB = FloatArray(36)
        val bucketW = FloatArray(36)

        for (y in 0 until scaled.height) {
            for (x in 0 until scaled.width) {
                val px = scaled.getPixel(x, y)
                AndroidColor.colorToHSV(px, hsv)
                val sat = hsv[1]
                val valB = hsv[2]
                if (sat < 0.22f || valB < 0.22f || valB > 0.96f) continue
                val bucket = ((hsv[0] / 10f).toInt()).coerceIn(0, 35)
                val weight = sat * sat * (1f - kotlin.math.abs(valB - 0.62f))
                hueBuckets[bucket] += weight
                bucketR[bucket] += AndroidColor.red(px) * weight
                bucketG[bucket] += AndroidColor.green(px) * weight
                bucketB[bucket] += AndroidColor.blue(px) * weight
                bucketW[bucket] += weight
            }
        }
        scaled.recycle()

        var best = 0
        for (i in 1 until 36) {
            if (hueBuckets[i] > hueBuckets[best]) best = i
        }
        return if (bucketW[best] > 0f) {
            val r = (bucketR[best] / bucketW[best]).toInt().coerceIn(0, 255)
            val g = (bucketG[best] / bucketW[best]).toInt().coerceIn(0, 255)
            val b = (bucketB[best] / bucketW[best]).toInt().coerceIn(0, 255)
            AndroidColor.rgb(r, g, b)
        } else {
            0xFF3A7AFE.toInt()
        }
    }

    private fun isBitmapOverallLight(bitmap: Bitmap): Boolean {
        val scaled = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
        var lumSum = 0.0
        val total = scaled.width * scaled.height
        for (y in 0 until scaled.height) {
            for (x in 0 until scaled.width) {
                val px = scaled.getPixel(x, y)
                lumSum += 0.299 * AndroidColor.red(px) + 0.587 * AndroidColor.green(px) + 0.114 * AndroidColor.blue(px)
            }
        }
        scaled.recycle()
        return (lumSum / total) > 155.0
    }
}
