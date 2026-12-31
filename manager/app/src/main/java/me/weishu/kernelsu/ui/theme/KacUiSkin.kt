package me.weishu.kernelsu.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

enum class KacUiSkin(
    val id: String,
    val label: String,
    val subtitle: String,
    val accentColor: Color,
    val secondaryAccent: Color,
    val defaultCardAlphaPercent: Int,
    val prefersDark: Boolean?,
    val defaultChannel: AnimeArtChannel,
) {
    NATIVE(
        id = "native",
        label = "原生极简",
        subtitle = "纯净 Miuix 质感",
        accentColor = Color(0xFF3482FF),
        secondaryAccent = Color(0xFF60A5FA),
        defaultCardAlphaPercent = 86,
        prefersDark = null,
        defaultChannel = AnimeArtChannel.ANIME_GENERAL,
    ),
    SAKURA_GLASS(
        id = "sakura_glass",
        label = "樱语幻境",
        subtitle = "轻透圆角 · 飘樱柔光",
        accentColor = Color(0xFFE84D8A),
        secondaryAccent = Color(0xFFFFA8C8),
        defaultCardAlphaPercent = 82,
        prefersDark = false,
        defaultChannel = AnimeArtChannel.ANIME_MOE,
    ),
    STARRAIL_HUD(
        id = "starrail_hud",
        label = "星穹终端",
        subtitle = "科幻直角 · 鎏金星轨",
        accentColor = Color(0xFF56CCF2),
        secondaryAccent = Color(0xFFF5C451),
        defaultCardAlphaPercent = 84,
        prefersDark = true,
        defaultChannel = AnimeArtChannel.ANIME_WIDE,
    ),
    NEON_MIKU(
        id = "neon_miku",
        label = "初音电音",
        subtitle = "赛博切角 · 频谱律动",
        accentColor = Color(0xFF39C5BB),
        secondaryAccent = Color(0xFFE84DFF),
        defaultCardAlphaPercent = 82,
        prefersDark = true,
        defaultChannel = AnimeArtChannel.ANIME_GENERAL,
    );

    val isAcg: Boolean get() = this != NATIVE

    fun cardCornerRadius(defaultRadius: Dp = 20.dp): Dp = when (this) {
        STARRAIL_HUD -> 2.dp
        NEON_MIKU -> 2.dp
        else -> defaultRadius
    }

    fun cardShape(defaultRadius: Dp = 20.dp): Shape = when (this) {
        STARRAIL_HUD -> RoundedCornerShape(2.dp)
        NEON_MIKU -> CutCornerShape(
            topStart = (defaultRadius * 0.65f).coerceIn(8.dp, 14.dp),
            topEnd = 3.dp,
            bottomEnd = (defaultRadius * 0.65f).coerceIn(8.dp, 14.dp),
            bottomStart = 3.dp,
        )
        else -> RoundedCornerShape(defaultRadius)
    }

    companion object {
        fun fromId(id: String): KacUiSkin = entries.firstOrNull { it.id == id } ?: NATIVE
    }
}

val LocalKacUiSkin = staticCompositionLocalOf { KacUiSkin.NATIVE }

@Composable
fun kacSkinCornerRadius(defaultRadius: Dp = 20.dp): Dp =
    LocalKacUiSkin.current.cardCornerRadius(defaultRadius)

@Composable
fun kacSkinShape(defaultRadius: Dp = 20.dp): Shape =
    LocalKacUiSkin.current.cardShape(defaultRadius)

/**
 * Applies three genuinely distinct visual skin architectures across EVERY screen (both Miuix & Material 3):
 * - SAKURA_GLASS: soft rounded frosted rose-crystal gradient rim
 * - STARRAIL_HUD: razor-sharp 2dp tactical border + seamless continuous Path 90° mitered corner L-brackets
 * - NEON_MIKU: 45° asymmetric cyber chamfered cut-corners + glowing left synth EQ rail + top-right cyber slash accents
 *
 * Includes a defensive minimum-size guard so collapsed AnimatedVisibility cards NEVER draw stray brackets!
 */
@Composable
fun Modifier.kacSkinCard(cornerRadius: Dp = 20.dp): Modifier {
    val skin = LocalKacUiSkin.current
    if (skin == KacUiSkin.NATIVE) return this
    val isDark = isInDarkTheme()
    val resolvedRadius = skin.cardCornerRadius(cornerRadius)
    val shape = skin.cardShape(cornerRadius)
    return when (skin) {
        KacUiSkin.NATIVE -> this

        KacUiSkin.SAKURA_GLASS -> this
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (isDark) 0.28f else 0.86f),
                        Color(0xFFFF9EC4).copy(alpha = if (isDark) 0.45f else 0.58f),
                        Color.White.copy(alpha = if (isDark) 0.16f else 0.50f),
                    )
                ),
                shape = RoundedCornerShape(resolvedRadius),
            )

        KacUiSkin.STARRAIL_HUD -> this
            .border(
                width = 0.8.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color(0xFF56CCF2).copy(alpha = 0.34f),
                        Color(0xFFF5C451).copy(alpha = 0.22f),
                        Color(0xFF56CCF2).copy(alpha = 0.28f),
                    )
                ),
                shape = RoundedCornerShape(resolvedRadius),
            )
            .drawWithContent {
                drawContent()
                val minDim = 18.dp.toPx()
                if (size.width < minDim || size.height < minDim) return@drawWithContent
                val strokePx = 2.dp.toPx()
                val half = strokePx / 2f
                val tick = minOf(13.dp.toPx(), size.width * 0.22f, size.height * 0.35f)
                val style = Stroke(
                    width = strokePx,
                    join = StrokeJoin.Miter,
                    cap = StrokeCap.Square,
                )
                val gold = Color(0xFFF5C451).copy(alpha = 0.92f)
                val cyan = Color(0xFF56CCF2).copy(alpha = 0.86f)
                val w = size.width
                val h = size.height

                drawPath(
                    Path().apply {
                        moveTo(half, half + tick)
                        lineTo(half, half)
                        lineTo(half + tick, half)
                    },
                    color = gold,
                    style = style,
                )
                drawPath(
                    Path().apply {
                        moveTo(w - half - tick, half)
                        lineTo(w - half, half)
                        lineTo(w - half, half + tick)
                    },
                    color = cyan,
                    style = style,
                )
                drawPath(
                    Path().apply {
                        moveTo(half, h - half - tick)
                        lineTo(half, h - half)
                        lineTo(half + tick, h - half)
                    },
                    color = cyan,
                    style = style,
                )
                drawPath(
                    Path().apply {
                        moveTo(w - half - tick, h - half)
                        lineTo(w - half, h - half)
                        lineTo(w - half, h - half - tick)
                    },
                    color = gold,
                    style = style,
                )
            }

        KacUiSkin.NEON_MIKU -> this
            .clip(shape)
            .drawWithContent {
                drawContent()
                val minDim = 18.dp.toPx()
                if (size.width < minDim || size.height < minDim) return@drawWithContent
                val w = size.width
                val h = size.height
                val cut = minOf((cornerRadius * 0.65f).coerceIn(8.dp, 14.dp).toPx(), h * 0.38f, w * 0.18f)
                val sm = 3.dp.toPx()
                val inset = 0.75.dp.toPx()
                val neonCyan = Color(0xFF39C5BB)
                val neonMagenta = Color(0xFFE84DFF)

                // 1. Chamfered 45° cyber polygon border
                val frame = Path().apply {
                    moveTo(cut, inset)
                    lineTo(w - sm, inset)
                    lineTo(w - inset, sm)
                    lineTo(w - inset, h - cut)
                    lineTo(w - cut, h - inset)
                    lineTo(sm, h - inset)
                    lineTo(inset, h - sm)
                    lineTo(inset, cut)
                    close()
                }
                drawPath(
                    path = frame,
                    brush = Brush.linearGradient(
                        listOf(
                            neonCyan.copy(alpha = if (isDark) 0.85f else 0.72f),
                            neonMagenta.copy(alpha = if (isDark) 0.58f else 0.48f),
                            neonCyan.copy(alpha = if (isDark) 0.65f else 0.52f),
                        )
                    ),
                    style = Stroke(width = 1.3.dp.toPx(), join = StrokeJoin.Miter),
                )

                // 2. Glowing left synth energy rail (distinct vertical cyber bar!)
                val railTop = cut + 4.dp.toPx()
                val railBottom = h - sm - 4.dp.toPx()
                if (railBottom > railTop + 8.dp.toPx()) {
                    val railW = 3.dp.toPx()
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(
                                neonCyan.copy(alpha = 0.95f),
                                neonMagenta.copy(alpha = 0.85f),
                            ),
                            startY = railTop,
                            endY = railBottom,
                        ),
                        topLeft = Offset(1.5.dp.toPx(), railTop),
                        size = Size(railW, railBottom - railTop),
                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
                    )
                }

                // 3. Top-right triple diagonal synthwave slash ticks (`///`)
                if (w > 96.dp.toPx()) {
                    val slashW = 5.dp.toPx()
                    val slashH = 6.dp.toPx()
                    val gap = 4.5.dp.toPx()
                    for (i in 0 until 3) {
                        val rx = w - 12.dp.toPx() - i * (slashW + gap)
                        val col = if (i == 0) neonMagenta.copy(alpha = 0.78f) else neonCyan.copy(alpha = 0.68f - i * 0.14f)
                        drawLine(
                            color = col,
                            start = Offset(rx, inset + 2.dp.toPx()),
                            end = Offset(rx - slashW, inset + 2.dp.toPx() + slashH),
                            strokeWidth = 1.6.dp.toPx(),
                            cap = StrokeCap.Butt,
                        )
                    }
                }
            }
    }
}

/**
 * Full-screen atmospheric ACG backdrop, top-bar readability veil, and lightweight Canvas ambient layer.
 */
@Composable
fun KacSkinAtmosphereLayer(
    skin: KacUiSkin,
    hasWallpaper: Boolean,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    if (skin == KacUiSkin.NATIVE && !hasWallpaper) return

    val infinite = rememberInfiniteTransition(label = "kacSkinAmbience")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "skinPhase",
    )

    val bgBrush = when (skin) {
        KacUiSkin.NATIVE -> null
        KacUiSkin.SAKURA_GLASS -> if (isDark) {
            Brush.verticalGradient(
                listOf(
                    Color(0xFF261220).copy(alpha = if (hasWallpaper) 0.38f else 1f),
                    Color(0xFF170D17).copy(alpha = if (hasWallpaper) 0.46f else 1f),
                    Color(0xFF231124).copy(alpha = if (hasWallpaper) 0.40f else 1f),
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color(0xFFFFEEF4).copy(alpha = if (hasWallpaper) 0.28f else 1f),
                    Color(0xFFFFF6F9).copy(alpha = if (hasWallpaper) 0.22f else 1f),
                    Color(0xFFF9E6F3).copy(alpha = if (hasWallpaper) 0.30f else 1f),
                )
            )
        }

        KacUiSkin.STARRAIL_HUD -> Brush.verticalGradient(
            listOf(
                Color(0xFF0A1024).copy(alpha = if (hasWallpaper) 0.50f else 1f),
                Color(0xFF0E1730).copy(alpha = if (hasWallpaper) 0.52f else 1f),
                Color(0xFF070B18).copy(alpha = if (hasWallpaper) 0.58f else 1f),
            )
        )

        KacUiSkin.NEON_MIKU -> if (isDark) {
            Brush.verticalGradient(
                listOf(
                    Color(0xFF051319).copy(alpha = if (hasWallpaper) 0.50f else 1f),
                    Color(0xFF0B1022).copy(alpha = if (hasWallpaper) 0.54f else 1f),
                    Color(0xFF180A29).copy(alpha = if (hasWallpaper) 0.56f else 1f),
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color(0xFFE0FAF8).copy(alpha = if (hasWallpaper) 0.30f else 1f),
                    Color(0xFFEDF8FC).copy(alpha = if (hasWallpaper) 0.26f else 1f),
                    Color(0xFFF5E6FF).copy(alpha = if (hasWallpaper) 0.34f else 1f),
                )
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(if (bgBrush != null) Modifier.background(bgBrush) else Modifier)
    ) {
        if (skin != KacUiSkin.NATIVE) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                when (skin) {
                    KacUiSkin.NATIVE -> Unit

                    KacUiSkin.SAKURA_GLASS -> {
                        val petalColor = if (isDark) Color(0xFFFF9EC4) else Color(0xFFFF7AA8)
                        for (i in 0 until 12) {
                            val seed = i * 0.6180339f
                            val yFrac = ((seed + phase * (0.7f + (i % 3) * 0.25f)) % 1.15f) - 0.08f
                            val xBase = ((i * 0.23f + 0.07f) % 1f) * w
                            val sway = sin((phase * 2f * PI + i * 1.1)).toFloat() * 36f
                            val cx = (xBase + sway + w) % w
                            val cy = yFrac * h
                            val r = 7.dp.toPx() + (i % 4) * 2.5.dp.toPx()
                            val angle = (phase * 360f * (if (i % 2 == 0) 1f else -1f) + i * 37f) % 360f
                            rotate(degrees = angle, pivot = Offset(cx, cy)) {
                                val path = Path().apply {
                                    moveTo(cx, cy - r)
                                    cubicTo(cx + r * 0.9f, cy - r * 0.5f, cx + r * 0.8f, cy + r * 0.6f, cx, cy + r)
                                    cubicTo(cx - r * 0.8f, cy + r * 0.6f, cx - r * 0.9f, cy - r * 0.5f, cx, cy - r)
                                    close()
                                }
                                drawPath(path, color = petalColor.copy(alpha = 0.22f + (i % 3) * 0.07f))
                            }
                        }
                    }

                    KacUiSkin.STARRAIL_HUD -> {
                        val ringCenter = Offset(w * 0.85f, h * 0.16f)
                        drawCircle(
                            color = Color(0xFFF5C451).copy(alpha = 0.12f),
                            radius = w * 0.42f,
                            center = ringCenter,
                            style = Stroke(width = 1.dp.toPx()),
                        )
                        drawCircle(
                            color = Color(0xFF56CCF2).copy(alpha = 0.10f),
                            radius = w * 0.58f,
                            center = ringCenter,
                            style = Stroke(width = 0.8.dp.toPx()),
                        )
                        for (i in 0 until 18) {
                            val sx = ((i * 0.371f + 0.08f) % 1f) * w
                            val sy = ((i * 0.537f + 0.05f) % 1f) * h
                            val twinkle = (0.35f + 0.65f * ((sin((phase * 2 * PI * 2 + i * 0.9)) + 1.0) / 2.0)).toFloat()
                            val starR = (3.5.dp.toPx() + (i % 3) * 2.dp.toPx()) * (0.75f + 0.25f * twinkle)
                            val starCol = if (i % 3 == 0) Color(0xFFF5C451) else Color(0xFF7DD3FC)
                            val path = Path().apply {
                                moveTo(sx, sy - starR)
                                lineTo(sx + starR * 0.26f, sy - starR * 0.26f)
                                lineTo(sx + starR, sy)
                                lineTo(sx + starR * 0.26f, sy + starR * 0.26f)
                                lineTo(sx, sy + starR)
                                lineTo(sx - starR * 0.26f, sy + starR * 0.26f)
                                lineTo(sx - starR, sy)
                                lineTo(sx - starR * 0.26f, sy - starR * 0.26f)
                                close()
                            }
                            drawPath(path, color = starCol.copy(alpha = 0.28f * twinkle))
                        }
                    }

                    KacUiSkin.NEON_MIKU -> {
                        val cyan = Color(0xFF39C5BB)
                        val magenta = Color(0xFFE84DFF)
                        // 1. Synthwave perspective floor grid (lower 28% of viewport)
                        val horizonY = h * 0.72f
                        val gridAlpha = if (isDark) 0.14f else 0.12f
                        drawLine(
                            brush = Brush.horizontalGradient(listOf(Color.Transparent, cyan.copy(alpha = gridAlpha * 1.6f), magenta.copy(alpha = gridAlpha * 1.6f), Color.Transparent)),
                            start = Offset(0f, horizonY),
                            end = Offset(w, horizonY),
                            strokeWidth = 1.2.dp.toPx(),
                        )
                        // Converging perspective rays
                        val rayCount = 9
                        for (i in 0..rayCount) {
                            val t = i.toFloat() / rayCount
                            val topX = w * (0.25f + t * 0.50f)
                            val botX = w * (-0.30f + t * 1.60f)
                            drawLine(
                                color = cyan.copy(alpha = gridAlpha * 0.75f),
                                start = Offset(topX, horizonY),
                                end = Offset(botX, h),
                                strokeWidth = 0.9.dp.toPx(),
                            )
                        }
                        // Scrolling depth lines
                        for (j in 1..6) {
                            val prog = ((j / 6f + phase * 1.5f) % 1f)
                            val yLine = horizonY + (h - horizonY) * (prog * prog)
                            drawLine(
                                color = magenta.copy(alpha = gridAlpha * prog),
                                start = Offset(0f, yLine),
                                end = Offset(w, yLine),
                                strokeWidth = 0.9.dp.toPx(),
                            )
                        }

                        // 2. Animated 24-bar Cyber Audio Spectrum Equalizer along bottom
                        val barCount = 24
                        val totalPad = 24.dp.toPx()
                        val slotW = (w - totalPad * 2f) / barCount
                        val barW = (slotW * 0.55f).coerceAtLeast(3.dp.toPx())
                        val maxBarH = 68.dp.toPx()
                        for (i in 0 until barCount) {
                            val wave1 = sin((phase * 2 * PI * 4 + i * 0.55)).toFloat()
                            val wave2 = sin((phase * 2 * PI * 7 - i * 0.85)).toFloat()
                            val energy = (0.20f + 0.80f * abs(wave1 * 0.6f + wave2 * 0.4f)).coerceIn(0.12f, 1f)
                            val bh = maxBarH * energy
                            val bx = totalPad + i * slotW + (slotW - barW) / 2f
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    listOf(
                                        magenta.copy(alpha = if (isDark) 0.24f else 0.16f),
                                        cyan.copy(alpha = if (isDark) 0.28f else 0.18f),
                                    ),
                                    startY = h - bh,
                                    endY = h,
                                ),
                                topLeft = Offset(bx, h - bh),
                                size = Size(barW, bh),
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                            )
                        }

                        // 3. Soft diagonal synth laser beam across upper corner
                        drawLine(
                            brush = Brush.linearGradient(
                                listOf(cyan.copy(alpha = 0.14f), Color.Transparent),
                                start = Offset(w * 0.15f, 0f),
                                end = Offset(w * 0.65f, h * 0.35f),
                            ),
                            start = Offset(w * 0.15f, 0f),
                            end = Offset(w * 0.65f, h * 0.35f),
                            strokeWidth = 22.dp.toPx(),
                        )
                    }
                }
            }
        }

        // Gentle top readability gradient veil so TopAppBar titles & icons NEVER blend into bright/busy art
        if (hasWallpaper) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            if (isDark) {
                                listOf(Color(0xFF0A0E17).copy(alpha = 0.52f), Color.Transparent)
                            } else {
                                listOf(Color.White.copy(alpha = 0.56f), Color.Transparent)
                            }
                        )
                    )
            )
        }
    }
}
