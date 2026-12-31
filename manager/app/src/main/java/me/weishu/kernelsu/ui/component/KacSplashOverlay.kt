package me.weishu.kernelsu.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.weishu.kernelsu.BuildConfig
import me.weishu.kernelsu.ui.theme.KacUiSkin
import me.weishu.kernelsu.ui.util.KacWatermark
import top.yukonga.miuix.kmp.basic.Text
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

private val KacEmerald = Color(0xFF34C759)
private val KacEmeraldTip = Color(0xFFA7F3D0)

private fun clamp01(v: Float): Float = v.coerceIn(0f, 1f)
private fun easeOutExpo(t: Float): Float = if (t >= 1f) 1f else 1f - 2f.pow(-10f * t)
private fun easeOutCubic(t: Float): Float = 1f - (1f - t).pow(3)
private fun easeInOutQuart(t: Float): Float =
    if (t < 0.5f) 8f * t * t * t * t else 1f - (-2f * t + 2f).pow(4) / 2f

private fun easeOutBack(t: Float): Float {
    val c1 = 1.75f
    val c3 = c1 + 1f
    return 1f + c3 * (t - 1f).pow(3) + c1 * (t - 1f).pow(2)
}

/**
 * Frameless 120fps cold-start launch choreography for KernelAC's original Split Core emblem:
 *  1. 0.00-0.19s: Pure frameless Split Core halves appear tightly fused (zero overlap, zero square box).
 *  2. 0.16-0.52s: Emerald comet blade slices from bottom-left up-right dead-center through the seam,
 *                 physically splitting the two halves apart along the exact diagonal normal.
 *  3. 0.44-0.80s: Blade tip arrives at (72, 36) and condenses cleanly into the signature #34C759
 *                 emerald orb while a diagonal glass specular sheen sweeps across the bare halves.
 *  4. 0.76-1.06s: Smooth scale-dissolve handoff directly into the live Home screen.
 */
@Composable
fun KacSplashOverlay(
    darkMode: Boolean,
    uiSkin: KacUiSkin,
    onFinished: () -> Unit,
) {
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1060, easing = LinearEasing),
        )
        onFinished()
    }

    val isLightBg = when {
        uiSkin == KacUiSkin.STARRAIL_HUD -> false
        uiSkin == KacUiSkin.NEON_MIKU && darkMode -> false
        uiSkin == KacUiSkin.SAKURA_GLASS && !darkMode -> true
        else -> !darkMode
    }
    val backdropColor = when {
        uiSkin == KacUiSkin.STARRAIL_HUD -> Color(0xFF0A1120)
        uiSkin == KacUiSkin.NEON_MIKU && darkMode -> Color(0xFF071318)
        uiSkin == KacUiSkin.SAKURA_GLASS && !darkMode -> Color(0xFFFDF5F9)
        darkMode -> Color(0xFF0B0C10)
        else -> Color(0xFFF6F7FA)
    }
    val markGradTop = when {
        isLightBg -> Color(0xFF272B36)
        else -> Color.White
    }
    val markGradBottom = when {
        uiSkin == KacUiSkin.SAKURA_GLASS && isLightBg -> Color(0xFF251520)
        isLightBg -> Color(0xFF14161D)
        uiSkin == KacUiSkin.STARRAIL_HUD -> Color(0xFFDCE8FF)
        uiSkin == KacUiSkin.NEON_MIKU -> Color(0xFFD2FAF5)
        else -> Color(0xFFD6DCE8)
    }
    val sheenColor = when {
        isLightBg -> Color.White.copy(alpha = 0.78f)
        uiSkin == KacUiSkin.STARRAIL_HUD -> Color(0xFFBAE6FD).copy(alpha = 0.72f)
        uiSkin == KacUiSkin.NEON_MIKU -> Color(0xFF99F6E4).copy(alpha = 0.72f)
        else -> Color.White.copy(alpha = 0.68f)
    }
    val titleColor = if (isLightBg) Color(0xFF14171F) else Color(0xFFF5F5F7)
    val subColor = if (isLightBg) Color(0xFF5A6373) else Color(0xFF8B95A7)

    val p = progress.value
    val exitT = clamp01((p - 0.76f) / 0.24f)
    val overlayAlpha = (1f - easeInOutQuart(exitT)).coerceIn(0f, 1f)
    val txtT = clamp01((p - 0.38f) / 0.32f)
    val txtE = easeOutExpo(txtT)
    val verAlpha = clamp01((txtT - 0.25f) / 0.75f) * 0.78f
    val cleanVer = remember { "v" + BuildConfig.VERSION_NAME.removePrefix("v") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overlayAlpha }
            .background(backdropColor),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.44f

            val appearT = clamp01(p / 0.19f)
            val appearScale = 0.86f + 0.14f * easeOutCubic(appearT)
            val exitScale = 1f + exitT * 0.065f
            val u = (146.dp.toPx() / 108f) * appearScale * exitScale

            // Exact centerline Bezier: bottom-left (28.8, 84) -> center (54, 54) -> green dot (72, 36)
            val startX = cx - 25.2f * u
            val startY = cy + 30.0f * u
            val midX = cx
            val midY = cy
            val endX = cx + 18.0f * u
            val endY = cy - 18.0f * u

            fun qPt(t: Float): Offset {
                val mt = 1f - t
                return Offset(
                    x = mt * mt * startX + 2f * mt * t * midX + t * t * endX,
                    y = mt * mt * startY + 2f * mt * t * midY + t * t * endY,
                )
            }

            val travelT = clamp01((p - 0.16f) / 0.34f)
            val headP = easeOutExpo(travelT)
            val tailT = clamp01((p - 0.22f) / 0.34f)
            val tailP = easeInOutQuart(tailT)

            val head = qPt(headP)
            val tail = qPt(tailP)

            // Exact perpendicular half-gap along shear normal (0.7657, 0.6432): (+5.18u, +4.35u)
            val splitT = clamp01((p - 0.20f) / 0.34f)
            val splitE = easeOutExpo(splitT)
            val fuseX = (1f - splitE) * 5.18f * u
            val fuseY = (1f - splitE) * 4.35f * u

            val settleT = clamp01((p - 0.44f) / 0.22f)
            val dotRadius = when {
                travelT <= 0f -> 0f
                settleT <= 0f -> (2.2f + 3.8f * headP) * u
                else -> 6f * u * (0.92f + 0.08f * easeOutBack(settleT) + sin(settleT * PI).toFloat() * 0.18f)
            }.coerceAtLeast(0f)

            val sheenT = clamp01((p - 0.48f) / 0.32f)

            // Soft open-space emerald ambient aura blooming at the green dot
            if (travelT > 0.3f) {
                val glowA = clamp01((travelT - 0.3f) / 0.7f) * if (isLightBg) 0.22f else 0.32f
                val auraR = 64f * u
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            KacEmerald.copy(alpha = glowA),
                            KacEmerald.copy(alpha = glowA * 0.28f),
                            Color.Transparent,
                        ),
                        center = head,
                        radius = auraR,
                    ),
                    radius = auraR,
                    center = head,
                )
            }

            val halfAlpha = clamp01(appearT * 1.6f)
            val markBrush = Brush.linearGradient(
                colors = listOf(markGradTop.copy(alpha = halfAlpha), markGradBottom.copy(alpha = halfAlpha)),
                start = Offset(cx - 28f * u, cy - 28f * u),
                end = Offset(cx + 28f * u, cy + 28f * u),
            )

            fun buildUpperPath(ox: Float, oy: Float): Path {
                val lx = cx - 54f * u + ox
                val ty = cy - 54f * u + oy
                return Path().apply {
                    moveTo(lx + 28f * u, ty + 36f * u)
                    cubicTo(
                        lx + 28f * u, ty + 31.6f * u,
                        lx + 31.6f * u, ty + 28f * u,
                        lx + 36f * u, ty + 28f * u,
                    )
                    lineTo(lx + 67f * u, ty + 28f * u)
                    lineTo(lx + 46f * u, ty + 53f * u)
                    lineTo(lx + 28f * u, ty + 53f * u)
                    close()
                }
            }

            fun buildLowerPath(ox: Float, oy: Float): Path {
                val lx = cx - 54f * u + ox
                val ty = cy - 54f * u + oy
                return Path().apply {
                    moveTo(lx + 80f * u, ty + 72f * u)
                    cubicTo(
                        lx + 80f * u, ty + 76.4f * u,
                        lx + 76.4f * u, ty + 80f * u,
                        lx + 72f * u, ty + 80f * u,
                    )
                    lineTo(lx + 41f * u, ty + 80f * u)
                    lineTo(lx + 62f * u, ty + 55f * u)
                    lineTo(lx + 80f * u, ty + 55f * u)
                    close()
                }
            }

            fun drawHalfWithSheen(path: Path) {
                drawPath(path = path, brush = markBrush)
                if (sheenT > 0.01f && sheenT < 0.99f) {
                    clipPath(path) {
                        val sw = easeInOutQuart(sheenT)
                        val sx = (cx - 56f * u) + sw * (112f * u)
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(Color.Transparent, sheenColor, Color.Transparent),
                                start = Offset(sx - 18f * u, cy - 30f * u),
                                end = Offset(sx + 18f * u, cy + 30f * u),
                            ),
                            topLeft = Offset(cx - 52f * u, cy - 52f * u),
                            size = androidx.compose.ui.geometry.Size(104f * u, 104f * u),
                        )
                    }
                }
            }

            drawHalfWithSheen(buildUpperPath(fuseX, fuseY))
            drawHalfWithSheen(buildLowerPath(-fuseX, -fuseY))

            // Slicing emerald comet trail collapsing smoothly into (72, 36)
            if (travelT > 0.005f) {
                val trailLen = hypot(head.x - tail.x, head.y - tail.y)
                if (trailLen > 1.2f) {
                    val trailPath = Path().apply {
                        moveTo(tail.x, tail.y)
                        val steps = 10
                        for (s in 1..steps) {
                            val st = tailP + (headP - tailP) * (s / steps.toFloat())
                            val pt = qPt(st)
                            lineTo(pt.x, pt.y)
                        }
                    }
                    val trailWidth = (2.6f + 2.4f * (1f - tailP)) * u
                    // Soft glow halo behind the comet blade
                    drawPath(
                        path = trailPath,
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, KacEmerald.copy(alpha = 0.35f), KacEmeraldTip.copy(alpha = 0.45f)),
                            start = tail,
                            end = head,
                        ),
                        style = Stroke(width = trailWidth * 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                    // Core razor emerald blade
                    drawPath(
                        path = trailPath,
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, KacEmerald.copy(alpha = 0.90f), KacEmeraldTip),
                            start = tail,
                            end = head,
                        ),
                        style = Stroke(width = trailWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }

                // Leading emerald tip -> condenses directly into the exact #34C759 green orb at (72, 36)
                if (dotRadius > 0.2f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(KacEmerald.copy(alpha = 0.45f), Color.Transparent),
                            center = head,
                            radius = dotRadius * 2.3f,
                        ),
                        radius = dotRadius * 2.3f,
                        center = head,
                    )
                    drawCircle(
                        color = KacEmerald,
                        radius = dotRadius,
                        center = head,
                    )
                    // Subtle glass catchlight inside the emerald orb
                    drawCircle(
                        color = Color.White.copy(alpha = 0.48f),
                        radius = dotRadius * 0.28f,
                        center = Offset(head.x - dotRadius * 0.28f, head.y - dotRadius * 0.28f),
                    )
                }
            }
        }

        // Clean floating wordmark positioned right below the frameless Split Core mark
        if (txtT > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val baseOffsetY = size.height * 0.44f + 68.dp.toPx() + (1f - txtE) * 10.dp.toPx()
                        translationY = baseOffsetY - size.height / 2f
                        alpha = txtE
                        scaleX = 1f + exitT * 0.04f
                        scaleY = 1f + exitT * 0.04f
                    },
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.foundation.layout.Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "KernelAC",
                        style = TextStyle(
                            color = titleColor,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (0.6f + (1f - txtE) * 4.5f).sp,
                        ),
                    )
                    Text(
                        text = cleanVer,
                        style = TextStyle(
                            color = subColor.copy(alpha = verAlpha),
                            fontSize = 11.5.sp,
                            fontFamily = KacWatermark.monoFontFamily,
                            letterSpacing = 1.2.sp,
                        ),
                    )
                }
            }
        }
    }
}
