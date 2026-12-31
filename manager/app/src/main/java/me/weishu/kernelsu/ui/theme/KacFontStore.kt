package me.weishu.kernelsu.ui.theme

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontFamily
import top.yukonga.miuix.kmp.theme.TextStyles
import java.io.File
import java.io.FileOutputStream

/**
 * Zero-dependency custom TTF/OTF font store.
 * Loaded once into an in-memory cache and propagated seamlessly to both Miuix and Material 3.
 */
object KacFontStore {
    private const val FONT_FILENAME = "kac_custom_font.ttf"

    @Volatile
    private var cachedKey: String = ""

    @Volatile
    private var cachedFamily: FontFamily? = null

    fun saveFromUri(context: Context, uri: Uri): String? = runCatching {
        val target = File(context.filesDir, FONT_FILENAME)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(target).use { out -> input.copyTo(out) }
        } ?: return null
        // Validate the typeface before accepting it
        val tf = Typeface.createFromFile(target) ?: run {
            target.delete()
            return null
        }
        cachedKey = "${target.absolutePath}:${target.lastModified()}"
        cachedFamily = FontFamily(tf)
        target.absolutePath
    }.getOrNull()

    fun clear(context: Context) {
        runCatching { File(context.filesDir, FONT_FILENAME).delete() }
        cachedKey = ""
        cachedFamily = null
    }

    fun loadFontFamily(path: String, updatedAt: Long): FontFamily? {
        if (path.isBlank()) return null
        val key = "$path:$updatedAt"
        if (cachedKey == key && cachedFamily != null) return cachedFamily
        val file = File(path)
        if (!file.exists() || !file.isFile) return null
        return runCatching {
            val tf = Typeface.createFromFile(file)
            FontFamily(tf).also {
                cachedKey = key
                cachedFamily = it
            }
        }.getOrNull()
    }
}

fun Typography.withFontFamily(fontFamily: FontFamily?): Typography {
    if (fontFamily == null) return this
    return copy(
        displayLarge = displayLarge.copy(fontFamily = fontFamily),
        displayMedium = displayMedium.copy(fontFamily = fontFamily),
        displaySmall = displaySmall.copy(fontFamily = fontFamily),
        headlineLarge = headlineLarge.copy(fontFamily = fontFamily),
        headlineMedium = headlineMedium.copy(fontFamily = fontFamily),
        headlineSmall = headlineSmall.copy(fontFamily = fontFamily),
        titleLarge = titleLarge.copy(fontFamily = fontFamily),
        titleMedium = titleMedium.copy(fontFamily = fontFamily),
        titleSmall = titleSmall.copy(fontFamily = fontFamily),
        bodyLarge = bodyLarge.copy(fontFamily = fontFamily),
        bodyMedium = bodyMedium.copy(fontFamily = fontFamily),
        bodySmall = bodySmall.copy(fontFamily = fontFamily),
        labelLarge = labelLarge.copy(fontFamily = fontFamily),
        labelMedium = labelMedium.copy(fontFamily = fontFamily),
        labelSmall = labelSmall.copy(fontFamily = fontFamily),
    )
}

fun TextStyles.withFontFamily(fontFamily: FontFamily?): TextStyles {
    if (fontFamily == null) return this
    return copy(
        main = main.copy(fontFamily = fontFamily),
        paragraph = paragraph.copy(fontFamily = fontFamily),
        body1 = body1.copy(fontFamily = fontFamily),
        body2 = body2.copy(fontFamily = fontFamily),
        button = button.copy(fontFamily = fontFamily),
        footnote1 = footnote1.copy(fontFamily = fontFamily),
        footnote2 = footnote2.copy(fontFamily = fontFamily),
        headline1 = headline1.copy(fontFamily = fontFamily),
        headline2 = headline2.copy(fontFamily = fontFamily),
        subtitle = subtitle.copy(fontFamily = fontFamily),
        title1 = title1.copy(fontFamily = fontFamily),
        title2 = title2.copy(fontFamily = fontFamily),
        title3 = title3.copy(fontFamily = fontFamily),
        title4 = title4.copy(fontFamily = fontFamily),
    )
}
