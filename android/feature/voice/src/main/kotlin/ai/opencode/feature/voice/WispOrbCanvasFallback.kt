package ai.opencode.feature.voice

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Wisp's raster as Canvas drawing, for API 31-32: the shadow, plate, glow, lit LEDs, rim and
 * mute ring the AGSL raster composites per pixel, drawn shape by shape from the same cells
 * and uniforms ([WispOrbCells.evaluate] already ran them on the CPU).
 */
internal fun DrawScope.drawWispOrbCanvas(data: FloatArray, cells: FloatArray) {
    fun f(slot: Int, component: Int): Float = data.getOrElse(slot * 4 + component) { 0f }
    val cols = f(WispOrbUniforms.grid, 0).toInt()
    if (cols <= 0 || cells.isEmpty()) return
    val pitch = f(WispOrbUniforms.grid, 1)
    val radiusPt = f(WispOrbUniforms.grid, 2)
    if (pitch <= 0f || radiusPt <= 0f) return
    val centreX = f(WispOrbUniforms.view, 0)
    val centreY = f(WispOrbUniforms.view, 1)
    val ppp = f(WispOrbUniforms.view, 2)
    if (ppp <= 0f) return
    val centre = Offset(centreX, centreY)
    val radiusPx = radiusPt * ppp
    val muted = f(WispOrbUniforms.mixB, 1)
    val clipRect = floatArrayOf(f(WispOrbUniforms.clipRect, 0), f(WispOrbUniforms.clipRect, 1), f(WispOrbUniforms.clipRect, 2), f(WispOrbUniforms.clipRect, 3))
    val clipCorner = f(WispOrbUniforms.clipShape, 0)
    val clipFeather = f(WispOrbUniforms.clipShape, 1)
    val clipBottom = f(WispOrbUniforms.clipShape, 2)
    val clipFade = f(WispOrbUniforms.clipShape, 3)

    fun drawContent() {
        // The lens's cast shadow, offset by the glow slot's drop.
        val shadowDrop = f(WispOrbUniforms.glow, 3)
        val shadowCentre = Offset(centreX, centreY + shadowDrop * ppp)
        val shadowRadius = (radiusPt + WispOrbCells.BLEED - 0.2f) * ppp
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0f, 0f, 0f, 0.42f), Color(0f, 0f, 0f, 0.42f), Color.Transparent),
                center = shadowCentre,
                radius = shadowRadius,
                colorStops = listOf(0f to Color(0f, 0f, 0f, 0.42f), 0.82f to Color(0f, 0f, 0f, 0.42f), 1f to Color.Transparent),
            ),
            radius = shadowRadius,
            center = shadowCentre,
        )

        // The plate.
        val plate = wispPlateColor(f(WispOrbUniforms.mixB, 0), muted)
        drawCircle(Color(plate[0], plate[1], plate[2], 0.94f), radiusPx, centre)

        // The ambient glow pooling inside the lens.
        val glowStrength = f(WispOrbUniforms.glow, 0)
        val glowReach = f(WispOrbUniforms.glow, 1)
        if (glowStrength > 0.004f && glowReach > 0f) {
            val base = floatArrayOf(f(WispOrbUniforms.tintBase, 0), f(WispOrbUniforms.tintBase, 1), f(WispOrbUniforms.tintBase, 2))
            val core = floatArrayOf(f(WispOrbUniforms.tintCore, 0), f(WispOrbUniforms.tintCore, 1), f(WispOrbUniforms.tintCore, 2))
            val mid = FloatArray(3) { base[it] + (core[it] - base[it]) * 0.5f }
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(mid[0], mid[1], mid[2], glowStrength), Color(base[0], base[1], base[2], 0f)),
                    center = centre,
                    radius = glowReach * ppp,
                ),
                radius = glowReach * ppp,
                center = centre,
            )
        }

        // Every lit LED: its halo, then its dot, clipped to the lens.
        val lensPath = Path().apply { addOval(Rect(centreX - radiusPx, centreY - radiusPx, centreX + radiusPx, centreY + radiusPx)) }
        clipPath(lensPath) {
            val off = (cols - 1) * 0.5f
            for (gy in 0 until cols) {
                for (gx in 0 until cols) {
                    val index = gy * cols + gx
                    val c = index * WispOrbCells.floatsPerCell
                    if (c + 6 >= cells.size) continue
                    val dotA = cells[c + 2]
                    if (dotA <= 0f) continue
                    val dotR = cells[c]
                    val haloA = cells[c + 3]
                    val center = Offset(centreX + (gx - off) * pitch * ppp, centreY + (gy - off) * pitch * ppp)
                    val fade = wispFadeAt(center.x, center.y, clipRect, clipCorner, clipFeather, clipBottom, clipFade)
                    if (fade <= 0f) continue
                    val r = cells[c + 4].coerceIn(0f, 1f)
                    val g = cells[c + 5].coerceIn(0f, 1f)
                    val b = cells[c + 6].coerceIn(0f, 1f)
                    if (haloA > 0f) {
                        drawCircle(Color(r, g, b, haloA * fade), 2f * dotR * ppp, center)
                    }
                    drawCircle(Color(r, g, b, dotA * fade), dotR * ppp, center)
                }
            }
        }

        // The rim light band inside the limb.
        val live = 1f - muted
        if (live > 1e-3f && radiusPx > 0f) {
            val base = floatArrayOf(f(WispOrbUniforms.tintBase, 0), f(WispOrbUniforms.tintBase, 1), f(WispOrbUniforms.tintBase, 2))
            val rimColor = Color(
                (base[0] + (1f - base[0]) * 0.35f).coerceIn(0f, 1f),
                (base[1] + (1f - base[1]) * 0.35f).coerceIn(0f, 1f),
                (base[2] + (1f - base[2]) * 0.35f).coerceIn(0f, 1f),
                0.28f * live,
            )
            drawCircle(rimColor, radiusPx - 1.3f * ppp, centre, style = Stroke(width = 2.6f * ppp))
        }

        // The mute ring.
        if (muted > 1e-3f) {
            drawCircle(
                Color(248 / 255f, 113 / 255f, 113 / 255f, 0.55f * muted),
                radiusPx,
                centre,
                style = Stroke(width = 1.5f * ppp),
            )
        }
    }

    if (clipCorner >= 0f) {
        val bounds = Rect(clipRect[0], clipRect[1], clipRect[2], clipRect[3])
        val clip = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(bounds, CornerRadius(clipCorner, clipCorner))) }
        withTransform({ clipPath(clip) }) { drawContent() }
    } else {
        drawContent()
    }
}

/** The lens plate's colour (rgb) for a confirm/muted mix, as the raster mixes it. */
internal fun wispPlateColor(confirm: Float, muted: Float): FloatArray {
    val warm = floatArrayOf(44 / 255f, 16 / 255f, 18 / 255f)
    val plain = floatArrayOf(15 / 255f, 16 / 255f, 20 / 255f)
    val mutedPlate = floatArrayOf(26 / 255f, 14 / 255f, 16 / 255f)
    val confirmMix = confirm.coerceIn(0f, 1f) * 0.65f
    val mutedMix = muted.coerceIn(0f, 1f)
    return FloatArray(3) {
        val mixed = plain[it] + (warm[it] - plain[it]) * confirmMix
        mixed + (mutedPlate[it] - mixed) * mutedMix
    }
}

/** Signed distance to a rounded rect (negative inside), as the raster's `wispBox`. */
internal fun wispBoxSdf(x: Float, y: Float, box: FloatArray, corner: Float): Float {
    val halfX = (box[2] - box[0]) * 0.5f
    val halfY = (box[3] - box[1]) * 0.5f
    val centreX = (box[0] + box[2]) * 0.5f
    val centreY = (box[1] + box[3]) * 0.5f
    val r = min(corner, min(halfX, halfY))
    val qx = abs(x - centreX) - halfX + r
    val qy = abs(y - centreY) - halfY + r
    val outside = sqrt(max(qx, 0f) * max(qx, 0f) + max(qy, 0f) * max(qy, 0f))
    val inside = min(max(qx, qy), 0f)
    return outside + inside - r
}

/** How much of the orb shows at a point: the bloom's feather and bottom fade, multiplied. */
internal fun wispFadeAt(
    x: Float,
    y: Float,
    clipRect: FloatArray,
    corner: Float,
    feather: Float,
    bottom: Float,
    fadePx: Float,
): Float {
    var alpha = 1f
    if (corner >= 0f) {
        val inside = -wispBoxSdf(x, y, clipRect, corner)
        val t = (inside / max(feather, 1e-3f)).coerceIn(0f, 1f)
        alpha *= t * t * (3f - 2f * t)
    }
    alpha *= ((bottom - y) / max(fadePx, 1e-3f)).coerceIn(0f, 1f)
    return alpha
}
