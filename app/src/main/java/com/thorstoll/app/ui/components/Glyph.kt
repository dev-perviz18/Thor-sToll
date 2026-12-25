package com.thorstoll.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.thorstoll.app.model.Dest

@Composable
fun Glyph(dest: Dest, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.minDimension
        val stroke = Stroke(width = w * 0.075f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
        val l = w * 0.18f
        val t = w * 0.18f
        val r = w * 0.82f
        val b = w * 0.82f
        when (dest) {
            Dest.Qr -> {
                val s = w * 0.22f
                fun cell(x: Float, y: Float) {
                    drawRoundRect(
                        tint,
                        topLeft = Offset(x, y),
                        size = Size(s, s),
                        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                    )
                }
                cell(l, t)
                cell(r - s, t)
                cell(l, b - s)
                drawCircle(tint, radius = w * 0.07f, center = Offset(r - s * 0.35f, b - s * 0.35f))
            }
            Dest.Video -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(l, t),
                    size = Size(r - l, b - t),
                    cornerRadius = CornerRadius(w * 0.1f, w * 0.1f),
                    style = stroke,
                )
                val path = Path().apply {
                    moveTo(w * 0.42f, w * 0.38f)
                    lineTo(w * 0.42f, w * 0.62f)
                    lineTo(w * 0.66f, w * 0.50f)
                    close()
                }
                drawPath(path, tint)
            }
            Dest.Image -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(l, t),
                    size = Size(r - l, b - t),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                    style = stroke,
                )
                drawCircle(tint, w * 0.065f, Offset(w * 0.38f, w * 0.38f))
                val hill = Path().apply {
                    moveTo(l + w * 0.02f, b - w * 0.02f)
                    lineTo(w * 0.42f, w * 0.52f)
                    lineTo(w * 0.56f, w * 0.64f)
                    lineTo(r - w * 0.02f, w * 0.46f)
                    lineTo(r - w * 0.02f, b - w * 0.02f)
                    close()
                }
                drawPath(hill, tint)
            }
            Dest.Net -> {
                drawCircle(tint, w * 0.055f, Offset(w / 2f, b))
                drawArc(
                    color = tint,
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(w * 0.30f, w * 0.40f),
                    size = Size(w * 0.40f, w * 0.40f),
                    style = stroke,
                )
                drawArc(
                    color = tint,
                    startAngle = 206f,
                    sweepAngle = 128f,
                    useCenter = false,
                    topLeft = Offset(w * 0.16f, w * 0.22f),
                    size = Size(w * 0.68f, w * 0.68f),
                    style = stroke,
                )
            }
            Dest.Device -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.30f, t),
                    size = Size(w * 0.40f, b - t),
                    cornerRadius = CornerRadius(w * 0.09f, w * 0.09f),
                    style = stroke,
                )
                drawCircle(tint, w * 0.035f, Offset(w / 2f, b - w * 0.08f))
            }
            Dest.Settings -> {
                val ys = floatArrayOf(w * 0.32f, w * 0.50f, w * 0.68f)
                val xs = floatArrayOf(w * 0.62f, w * 0.40f, w * 0.58f)
                ys.forEach { y ->
                    drawLine(tint, Offset(l, y), Offset(r, y), stroke.width, cap = StrokeCap.Round)
                }
                xs.forEachIndexed { i, x ->
                    drawCircle(tint, w * 0.07f, Offset(x, ys[i]))
                }
            }
            Dest.Home -> {
                val drop = Path().apply {
                    moveTo(w / 2f, t)
                    cubicTo(w * 0.78f, w * 0.38f, r, w * 0.55f, w / 2f, b)
                    cubicTo(l, w * 0.55f, w * 0.22f, w * 0.38f, w / 2f, t)
                    close()
                }
                drawPath(drop, tint, style = stroke)
                drawCircle(tint, w * 0.06f, Offset(w * 0.42f, w * 0.46f))
            }
        }
    }
}

@Composable
fun MenuIcon(open: Boolean, tint: Color, modifier: Modifier = Modifier) {
    val p by animateFloatAsState(if (open) 1f else 0f, tween(220), label = "menu")
    Canvas(modifier) {
        val w = size.minDimension
        val mid = w / 2f
        val width = w * 0.08f
        val lines = 1f - p
        if (lines > 0.02f) {
            listOf(-0.22f, 0f, 0.22f).forEach { dy ->
                drawLine(
                    tint.copy(alpha = lines),
                    Offset(w * 0.22f, mid + w * dy),
                    Offset(w * 0.78f, mid + w * dy),
                    width,
                    cap = StrokeCap.Round,
                )
            }
        }
        if (p > 0.02f) {
            drawLine(tint.copy(alpha = p), Offset(w * 0.28f, w * 0.28f), Offset(w * 0.72f, w * 0.72f), width, cap = StrokeCap.Round)
            drawLine(tint.copy(alpha = p), Offset(w * 0.72f, w * 0.28f), Offset(w * 0.28f, w * 0.72f), width, cap = StrokeCap.Round)
        }
    }
}
