package com.blockpuzzle.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** One unified vector icon set: 24x24 grid, round caps/joins, same stroke weight. No emojis. */
enum class AppIcon { Crown, Gear, Home, Sound, Mute, Restart, Play }

@Composable
fun IconView(icon: AppIcon, size: Dp, modifier: Modifier = Modifier, tint: Color = Color.White) {
    Canvas(modifier.size(size)) { drawAppIcon(icon, tint) }
}

private fun DrawScope.drawAppIcon(icon: AppIcon, tint: Color) {
    val u = size.minDimension / 24f
    val st = Stroke(width = 2.2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun p(x: Float, y: Float) = Offset(x * u, y * u)

    when (icon) {
        AppIcon.Crown -> {
            val path = Path().apply {
                moveTo(3f * u, 8.5f * u)
                lineTo(8f * u, 13f * u)
                lineTo(12f * u, 5.5f * u)
                lineTo(16f * u, 13f * u)
                lineTo(21f * u, 8.5f * u)
                lineTo(19f * u, 19.5f * u)
                lineTo(5f * u, 19.5f * u)
                close()
            }
            drawPath(
                path,
                Brush.verticalGradient(listOf(Color(0xFFFFEE88), Color(0xFFFFA800)), startY = 4f * u, endY = 20f * u)
            )
            drawPath(path, Color(0xFFB86A00), style = Stroke(width = 1.4f * u, join = StrokeJoin.Round))
            val jewel = Color(0xFFFFF3B0)
            drawCircle(jewel, 1.9f * u, p(3f, 7.5f))
            drawCircle(jewel, 1.9f * u, p(12f, 4.5f))
            drawCircle(jewel, 1.9f * u, p(21f, 7.5f))
        }
        AppIcon.Gear -> {
            drawCircle(tint, 7f * u, p(12f, 12f), style = st)
            drawCircle(tint, 2.9f * u, p(12f, 12f), style = st)
            for (i in 0 until 8) {
                val a = i * (PI.toFloat() / 4f)
                val c = cos(a)
                val s = sin(a)
                drawLine(
                    tint, p(12f + c * 7.2f, 12f + s * 7.2f), p(12f + c * 10f, 12f + s * 10f),
                    strokeWidth = 3.2f * u, cap = StrokeCap.Round
                )
            }
        }
        AppIcon.Home -> {
            val roof = Path().apply {
                moveTo(3f * u, 11.5f * u); lineTo(12f * u, 3.5f * u); lineTo(21f * u, 11.5f * u)
            }
            val body = Path().apply {
                moveTo(5.5f * u, 10f * u); lineTo(5.5f * u, 20f * u); lineTo(18.5f * u, 20f * u); lineTo(18.5f * u, 10f * u)
            }
            val door = Path().apply {
                moveTo(10f * u, 20f * u); lineTo(10f * u, 14f * u); lineTo(14f * u, 14f * u); lineTo(14f * u, 20f * u)
            }
            drawPath(roof, tint, style = st)
            drawPath(body, tint, style = st)
            drawPath(door, tint, style = st)
        }
        AppIcon.Sound, AppIcon.Mute -> {
            val sp = Path().apply {
                moveTo(3.5f * u, 9.5f * u); lineTo(7.5f * u, 9.5f * u); lineTo(12.5f * u, 5f * u)
                lineTo(12.5f * u, 19f * u); lineTo(7.5f * u, 14.5f * u); lineTo(3.5f * u, 14.5f * u); close()
            }
            drawPath(sp, tint, style = st)
            if (icon == AppIcon.Sound) {
                drawArc(tint, -42f, 84f, false, p(8f, 7.5f), Size(9f * u, 9f * u), style = st)
                drawArc(tint, -42f, 84f, false, p(4.5f, 4f), Size(16f * u, 16f * u), style = st)
            } else {
                drawLine(tint, p(16.5f, 9.5f), p(21.5f, 14.5f), strokeWidth = 2.2f * u, cap = StrokeCap.Round)
                drawLine(tint, p(21.5f, 9.5f), p(16.5f, 14.5f), strokeWidth = 2.2f * u, cap = StrokeCap.Round)
            }
        }
        AppIcon.Restart -> {
            drawArc(tint, -60f, 300f, false, p(4f, 4f), Size(16f * u, 16f * u), style = st)
            // arrow head at the end of the arc (angle 240deg, clockwise travel)
            val ang = 240f * (PI.toFloat() / 180f)
            val ex = 12f + 8f * cos(ang)
            val ey = 12f + 8f * sin(ang)
            var tx = -sin(ang)
            var ty = cos(ang)
            val len = sqrt(tx * tx + ty * ty)
            tx /= len
            ty /= len
            val nx = -ty
            val ny = tx
            val tipX = ex + tx * 2.2f
            val tipY = ey + ty * 2.2f
            val head = Path().apply {
                moveTo(p(tipX, tipY).x, p(tipX, tipY).y)
                lineTo(p(tipX - tx * 5f + nx * 3.2f, tipY - ty * 5f + ny * 3.2f).x, p(tipX - tx * 5f + nx * 3.2f, tipY - ty * 5f + ny * 3.2f).y)
                lineTo(p(tipX - tx * 5f - nx * 3.2f, tipY - ty * 5f - ny * 3.2f).x, p(tipX - tx * 5f - nx * 3.2f, tipY - ty * 5f - ny * 3.2f).y)
                close()
            }
            drawPath(head, tint)
        }
        AppIcon.Play -> {
            val tri = Path().apply {
                moveTo(7f * u, 4.5f * u); lineTo(19.5f * u, 12f * u); lineTo(7f * u, 19.5f * u); close()
            }
            drawPath(tri, tint)
            drawPath(tri, tint, style = Stroke(width = 2f * u, join = StrokeJoin.Round))
        }
    }
}
