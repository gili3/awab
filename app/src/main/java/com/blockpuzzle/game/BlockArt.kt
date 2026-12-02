package com.blockpuzzle.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

/**
 * Glossy 3D blocks are painted ONCE per colour into small bitmaps and then simply stamped
 * (drawImage) every frame. This keeps rendering cheap: no gradients / paths are rebuilt per frame.
 */
object BlockSprites {
    private var px = 96
    private val cache = arrayOfNulls<ImageBitmap>(PALETTE.size)

    /** Used for blocks that cannot be placed anywhere (desaturated look). */
    val grayFilter: ColorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.1f) })

    fun setSize(size: Int) {
        val s = size.coerceIn(48, 288)
        if (s != px) {
            px = s
            cache.fill(null)
        }
    }

    fun get(color: Int): ImageBitmap {
        val i = (color - 1).coerceIn(0, PALETTE.size - 1)
        return cache[i] ?: render(PALETTE[i], px).also { cache[i] = it }
    }

    private fun render(base: Color, size: Int): ImageBitmap {
        val bmp = ImageBitmap(size, size)
        val canvas = Canvas(bmp)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, canvas, Size(size.toFloat(), size.toFloat())) {
            paintBlock(base, size.toFloat())
        }
        return bmp
    }
}

private fun tint(c: Color, f: Float): Color = lerp(c, Color.White, f)
private fun shade(c: Color, f: Float): Color = lerp(c, Color.Black, f)

/** One glossy block: dark rim, four bevel facets, gradient face, soft gloss and a specular dot. */
private fun DrawScope.paintBlock(base: Color, s: Float) {
    val m = s * 0.03f                 // built-in spacing between neighbouring blocks
    val w = s - 2f * m
    val r = w * 0.2f
    val rim = shade(base, 0.55f)

    drawRoundRect(rim, Offset(m, m), Size(w, w), CornerRadius(r))

    val t = w * 0.035f
    val x0 = m + t
    val y0 = m + t
    val bw = w - 2f * t
    val b = bw * 0.17f                // bevel thickness
    val body = Path().apply {
        addRoundRect(RoundRect(x0, y0, x0 + bw, y0 + bw, CornerRadius(r - t)))
    }
    clipPath(body) {
        val top = Path().apply {
            moveTo(x0, y0); lineTo(x0 + bw, y0); lineTo(x0 + bw - b, y0 + b); lineTo(x0 + b, y0 + b); close()
        }
        val left = Path().apply {
            moveTo(x0, y0); lineTo(x0 + b, y0 + b); lineTo(x0 + b, y0 + bw - b); lineTo(x0, y0 + bw); close()
        }
        val bottom = Path().apply {
            moveTo(x0, y0 + bw); lineTo(x0 + b, y0 + bw - b); lineTo(x0 + bw - b, y0 + bw - b); lineTo(x0 + bw, y0 + bw); close()
        }
        val right = Path().apply {
            moveTo(x0 + bw, y0); lineTo(x0 + bw, y0 + bw); lineTo(x0 + bw - b, y0 + bw - b); lineTo(x0 + bw - b, y0 + b); close()
        }
        drawPath(top, tint(base, 0.62f))
        drawPath(left, tint(base, 0.30f))
        drawPath(bottom, shade(base, 0.30f))
        drawPath(right, shade(base, 0.42f))
    }

    val fx = x0 + b
    val fy = y0 + b
    val fs = bw - 2f * b
    drawRoundRect(
        Brush.verticalGradient(
            listOf(tint(base, 0.22f), base, shade(base, 0.12f)),
            startY = fy, endY = fy + fs
        ),
        Offset(fx, fy), Size(fs, fs), CornerRadius(fs * 0.14f)
    )
    drawRoundRect(
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0f)),
            startY = fy, endY = fy + fs * 0.55f
        ),
        Offset(fx + fs * 0.08f, fy + fs * 0.06f), Size(fs * 0.84f, fs * 0.46f), CornerRadius(fs * 0.12f)
    )
    drawCircle(Color.White.copy(alpha = 0.85f), fs * 0.07f, Offset(fx + fs * 0.2f, fy + fs * 0.2f))
}

/** Stamps a cached block sprite at (x, y) with side [s]. */
fun DrawScope.drawBlock(x: Float, y: Float, s: Float, color: Int, alpha: Float = 1f, gray: Boolean = false) {
    val img = BlockSprites.get(color)
    val k = s / img.width
    translate(x, y) {
        scale(k, k, Offset.Zero) {
            drawImage(
                img, Offset.Zero, alpha = alpha,
                colorFilter = if (gray) BlockSprites.grayFilter else null
            )
        }
    }
}

fun DrawScope.drawPieceAt(
    p: Piece, topLeft: Offset, cell: Float,
    alpha: Float = 1f, gray: Boolean = false, shadow: Boolean = false
) {
    if (shadow) {
        for (c in p.shape.cells) {
            drawRoundRect(
                Color(0x55000A30),
                Offset(topLeft.x + c.x * cell + cell * 0.04f, topLeft.y + c.y * cell + cell * 0.22f),
                Size(cell * 0.92f, cell * 0.92f), CornerRadius(cell * 0.2f)
            )
        }
    }
    for (c in p.shape.cells) {
        drawBlock(topLeft.x + c.x * cell, topLeft.y + c.y * cell, cell, p.color, alpha, gray)
    }
}

fun DrawScope.drawPieceCentered(
    p: Piece, center: Offset, cell: Float,
    alpha: Float = 1f, gray: Boolean = false, shadow: Boolean = false
) {
    val tl = Offset(center.x - p.shape.w * cell / 2f, center.y - p.shape.h * cell / 2f)
    drawPieceAt(p, tl, cell, alpha, gray, shadow)
}
