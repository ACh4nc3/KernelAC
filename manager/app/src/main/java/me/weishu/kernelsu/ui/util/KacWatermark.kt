package me.weishu.kernelsu.ui.util

import android.graphics.Typeface
import androidx.compose.ui.text.font.FontFamily
import me.weishu.kernelsu.BuildConfig
import java.io.File

/**
 * Unified KernelAC ASCII watermark & guaranteed true-monospace font loader.
 *
 * Why a direct Typeface file loader?
 * OEM ROMs (ColorOS / HyperOS / custom themes) frequently override Compose's generic
 * FontFamily.Monospace with a proportional system font, which collapses ASCII art spaces
 * and makes banners look garbled. Loading the system's real DroidSansMono / RobotoMono
 * directly guarantees pixel-exact fixed-width columns everywhere.
 */
object KacWatermark {

    val monoFontFamily: FontFamily by lazy {
        val candidates = listOf(
            "/system/fonts/DroidSansMono.ttf",
            "/system/fonts/RobotoMono-Regular.ttf",
            "/system/fonts/NotoSansMono-Regular.ttf",
            "/system/fonts/CutiveMono.ttf",
        )
        for (path in candidates) {
            val file = File(path)
            if (file.exists() && file.canRead()) {
                val tf = runCatching { Typeface.createFromFile(file) }.getOrNull()
                if (tf != null) return@lazy FontFamily(tf)
            }
        }
        FontFamily.Monospace
    }

    val asciiArtLines: List<String> = listOf(
        " _  __                    _    _    ____ ",
        "| |/ /___ _ __ _ __   ___| |  / \\  / ___|",
        "| ' // _ \\ '__| '_ \\ / _ \\ | / _ \\| |    ",
        "| . \\  __/ |  | | | |  __/ |/ ___ \\ |___ ",
        "|_|\\_\\___|_|  |_| |_|\\___|_/_/   \\_\\____|",
    )

    private val cleanVersion: String
        get() = "v" + BuildConfig.VERSION_NAME.removePrefix("v")

    fun flashHeaderLines(): List<String> = buildList {
        addAll(asciiArtLines)
        add("  KernelAC $cleanVersion · Module & Boot Flasher")
        add("─────────────────────────────────────────")
    }

    fun terminalHeaderLines(rootMode: Boolean): List<String> = buildList {
        addAll(asciiArtLines)
        val modeTag = if (rootMode) "Root PTY" else "Shell PTY"
        add("  KernelAC $cleanVersion · $modeTag Terminal")
        add("─────────────────────────────────────────")
    }

    /**
     * Detects the legacy KernelSU ASCII art banner lines emitted by older /data/adb/ksud
     * binaries so FlashScreen can cleanly replace them with the aligned KernelAC watermark.
     */
    fun isLegacyBannerLine(line: String): Boolean {
        val t = line.trimEnd()
        return t.contains("_  __                    _ ____  _   _") ||
            t.contains("| |/ /___ _ __ _ __   ___| / ___|| | | |") ||
            t.contains("| ' // _ \\ '__| '_ \\ / _ \\ \\___ \\| | | |") ||
            t.contains("| . \\  __/ |  | | | |  __/ |___) | |_| |") ||
            t.contains("|_|\\_\\___|_|  |_| |_|\\___|_|____/ \\___/") ||
            t.contains("_  __                    _    _    ____") ||
            t.contains("| |/ /___ _ __ _ __   ___| |  / \\  / ___|") ||
            t.contains("| ' // _ \\ '__| '_ \\ / _ \\ | / _ \\| |    ") ||
            t.contains("| . \\  __/ |  | | | |  __/ |/ ___ \\ |___ ") ||
            t.contains("|_|\\_\\___|_|  |_| |_|\\___|_/_/   \\_\\____|")
    }

    fun isWatermarkLine(line: String): Boolean {
        return line in asciiArtLines ||
            line.startsWith("  KernelAC v") ||
            line == "─────────────────────────────────────────"
    }
}
