package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.data.remote.ServiceCategory
import com.example.ui.theme.HeartRed
import com.example.ui.theme.Navy100
import com.example.ui.theme.Navy200
import com.example.ui.theme.Navy300
import com.example.ui.theme.Navy50
import com.example.ui.theme.Navy500
import com.example.ui.theme.Navy600
import com.example.ui.theme.Navy700
import com.example.ui.theme.Navy800
import com.example.ui.theme.Navy900
import com.example.ui.theme.Orange100
import com.example.ui.theme.Orange50
import com.example.ui.theme.Orange500
import com.example.ui.theme.Orange700
import com.example.ui.theme.Rose
import com.example.ui.theme.Sand100
import com.example.ui.theme.Sand200
import com.example.ui.theme.Sand400
import com.example.ui.theme.Star
import com.example.ui.theme.Success100
import com.example.ui.theme.Success500
import com.example.ui.theme.Success700
import com.example.ui.theme.Teal100
import com.example.ui.theme.Teal200
import com.example.ui.theme.Teal50
import com.example.ui.theme.Teal500
import com.example.ui.theme.Teal700
import com.example.ui.theme.Danger100
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * УслугиБГ illustration set — the app's signature. Each category gets a "trade sign":
 * a flat, rounded scene in navy ink with one or two accent colours on its own tint,
 * like the hanging signs on a Bulgarian craftsmen's street. Everything is drawn in code,
 * so it is crisp at any size, ships inside the app and needs no network.
 */

private val InkColor = Navy800
private val Paper = Color.White

data class CategoryArtPalette(val tint: Color, val accent: Color, val accent2: Color)

fun categoryArtPalette(category: ServiceCategory): CategoryArtPalette = when (category) {
    ServiceCategory.CONSTRUCTION -> CategoryArtPalette(Color(0xFFFCEBDD), Orange500, Navy500)
    ServiceCategory.PLUMBING_ELECTRIC -> CategoryArtPalette(Color(0xFFE3EEF9), Teal500, Orange500)
    ServiceCategory.REPAIRS_APPLIANCES -> CategoryArtPalette(Color(0xFFE9EDF2), Orange500, Teal500)
    ServiceCategory.HOME_CLEANING -> CategoryArtPalette(Color(0xFFDDF2EF), Teal500, Orange500)
    ServiceCategory.GARDEN_LANDSCAPING -> CategoryArtPalette(Color(0xFFE3F3E6), Success500, Orange500)
    ServiceCategory.AUTO_MOVING -> CategoryArtPalette(Color(0xFFE6ECF7), Orange500, Teal500)
    ServiceCategory.DELIVERY_TRANSPORT -> CategoryArtPalette(Color(0xFFFFEDE0), Orange500, Navy500)
    ServiceCategory.PROGRAMMING -> CategoryArtPalette(Color(0xFFE4E9F4), Teal500, Orange500)
    ServiceCategory.DESIGN -> CategoryArtPalette(Color(0xFFFDEEE3), Teal500, Orange500)
    ServiceCategory.MARKETING -> CategoryArtPalette(Color(0xFFFFEBDC), Orange500, Teal500)
    ServiceCategory.COPYWRITING -> CategoryArtPalette(Color(0xFFDFF1F0), Teal500, Orange500)
    ServiceCategory.TUTORING -> CategoryArtPalette(Color(0xFFE8EDF8), Star, Teal500)
    ServiceCategory.BEAUTY_WELLNESS -> CategoryArtPalette(Color(0xFFFBE9E6), Rose, Teal500)
    ServiceCategory.EVENTS_CATERING -> CategoryArtPalette(Color(0xFFFDF1D8), Orange500, Teal500)
    ServiceCategory.ACCOUNTING_LEGAL -> CategoryArtPalette(Color(0xFFEDEFF3), Teal500, Orange500)
    ServiceCategory.CHILDCARE_ELDERCARE -> CategoryArtPalette(Color(0xFFE4F4F1), Rose, Teal500)
    ServiceCategory.PETS -> CategoryArtPalette(Color(0xFFE6F4EB), Teal500, Orange500)
    ServiceCategory.OTHER -> CategoryArtPalette(Color(0xFFF2EEE8), Orange500, Teal500)
}

/** Drawing helper: a design box (100×100 by default) centred and scaled into a frame. */
internal class Ink(
    private val ds: DrawScope,
    frameLeft: Float = 0f,
    frameTop: Float = 0f,
    frameWidth: Float = ds.size.width,
    frameHeight: Float = ds.size.height,
    boxWidth: Float = 100f,
    boxHeight: Float = 100f
) {
    private val unit = minOf(frameWidth / boxWidth, frameHeight / boxHeight)
    private val ox = frameLeft + (frameWidth - unit * boxWidth) / 2f
    private val oy = frameTop + (frameHeight - unit * boxHeight) / 2f

    fun o(x: Float, y: Float) = Offset(ox + x * unit, oy + y * unit)
    private fun sz(w: Float, h: Float) = Size(w * unit, h * unit)
    private fun d(v: Float) = v * unit

    fun rect(x: Float, y: Float, w: Float, h: Float, color: Color, r: Float = 0f) =
        ds.drawRoundRect(color = color, topLeft = o(x, y), size = sz(w, h), cornerRadius = CornerRadius(d(r), d(r)))

    fun circle(cx: Float, cy: Float, r: Float, color: Color) =
        ds.drawCircle(color = color, radius = d(r), center = o(cx, cy))

    fun ring(cx: Float, cy: Float, r: Float, width: Float, color: Color) =
        ds.drawCircle(color = color, radius = d(r), center = o(cx, cy), style = Stroke(width = d(width)))

    fun oval(x: Float, y: Float, w: Float, h: Float, color: Color) =
        ds.drawOval(color = color, topLeft = o(x, y), size = sz(w, h))

    fun line(x1: Float, y1: Float, x2: Float, y2: Float, width: Float, color: Color) =
        ds.drawLine(color = color, start = o(x1, y1), end = o(x2, y2), strokeWidth = d(width), cap = StrokeCap.Round)

    fun arc(cx: Float, cy: Float, r: Float, start: Float, sweep: Float, width: Float, color: Color) =
        ds.drawArc(
            color = color,
            startAngle = start,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = o(cx - r, cy - r),
            size = sz(2 * r, 2 * r),
            style = Stroke(width = d(width), cap = StrokeCap.Round)
        )

    inner class PathInk {
        val path = Path()
        fun mv(x: Float, y: Float) = o(x, y).let { path.moveTo(it.x, it.y) }
        fun ln(x: Float, y: Float) = o(x, y).let { path.lineTo(it.x, it.y) }
        fun qu(x1: Float, y1: Float, x2: Float, y2: Float) {
            val a = o(x1, y1)
            val b = o(x2, y2)
            path.quadraticTo(a.x, a.y, b.x, b.y)
        }
        fun cu(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
            val a = o(x1, y1)
            val b = o(x2, y2)
            val c = o(x3, y3)
            path.cubicTo(a.x, a.y, b.x, b.y, c.x, c.y)
        }
        fun close() = path.close()
    }

    fun shape(color: Color, build: PathInk.() -> Unit) {
        val p = PathInk()
        p.build()
        ds.drawPath(p.path, color)
    }

    fun strokeShape(color: Color, width: Float, build: PathInk.() -> Unit) {
        val p = PathInk()
        p.build()
        ds.drawPath(p.path, color, style = Stroke(width = d(width), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    fun poly(color: Color, vararg pts: Float) = shape(color) {
        mv(pts[0], pts[1])
        var i = 2
        while (i + 1 < pts.size) {
            ln(pts[i], pts[i + 1])
            i += 2
        }
        close()
    }

    fun polyline(color: Color, width: Float, vararg pts: Float) = strokeShape(color, width) {
        mv(pts[0], pts[1])
        var i = 2
        while (i + 1 < pts.size) {
            ln(pts[i], pts[i + 1])
            i += 2
        }
    }

    fun star(cx: Float, cy: Float, rOuter: Float, rInner: Float, color: Color) = shape(color) {
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) rOuter else rInner
            val a = (-90.0 + i * 36.0) * PI / 180.0
            val x = cx + (r * cos(a)).toFloat()
            val y = cy + (r * sin(a)).toFloat()
            if (i == 0) mv(x, y) else ln(x, y)
        }
        close()
    }

    fun sparkle(cx: Float, cy: Float, r: Float, color: Color) = shape(color) {
        val k = r * 0.16f
        mv(cx, cy - r)
        qu(cx + k, cy - k, cx + r, cy)
        qu(cx + k, cy + k, cx, cy + r)
        qu(cx - k, cy + k, cx - r, cy)
        qu(cx - k, cy - k, cx, cy - r)
        close()
    }

    fun heart(cx: Float, cy: Float, w: Float, color: Color) = shape(color) {
        val s = w / 40f
        mv(cx, cy + 14 * s)
        cu(cx - 10 * s, cy + 6 * s, cx - 20 * s, cy, cx - 20 * s, cy - 7 * s)
        cu(cx - 20 * s, cy - 15 * s, cx - 8 * s, cy - 18 * s, cx, cy - 9 * s)
        cu(cx + 8 * s, cy - 18 * s, cx + 20 * s, cy - 15 * s, cx + 20 * s, cy - 7 * s)
        cu(cx + 20 * s, cy, cx + 10 * s, cy + 6 * s, cx, cy + 14 * s)
        close()
    }

    fun ground(cx: Float, y: Float, w: Float, color: Color = InkColor.copy(alpha = 0.09f)) =
        oval(cx - w / 2f, y - 2.6f, w, 5.2f, color)

    fun rotated(degrees: Float, px: Float, py: Float, block: Ink.() -> Unit) {
        ds.rotate(degrees, o(px, py)) { this@Ink.block() }
    }
}

/* ───────────────────────── Category emblems ───────────────────────── */

private fun Ink.drawCategory(category: ServiceCategory, p: CategoryArtPalette) {
    when (category) {
        ServiceCategory.CONSTRUCTION -> {
            ground(50f, 82f, 62f)
            rect(62f, 26f, 7f, 14f, InkColor, 1.5f)
            rect(28f, 46f, 44f, 35f, Paper, 3f)
            rect(28f, 46f, 44f, 5f, p.accent)
            poly(InkColor, 20f, 50f, 50f, 22f, 80f, 50f)
            rect(33f, 57f, 12f, 10f, p.accent2, 2f)
            line(39f, 57f, 39f, 67f, 1.4f, Paper)
            line(33f, 62f, 45f, 62f, 1.4f, Paper)
            rect(52f, 60f, 13f, 21f, InkColor, 2f)
            circle(62f, 71f, 1.3f, Star)
            rect(30f, 72f, 9f, 4f, p.accent.copy(alpha = 0.55f), 1f)
            rect(40f, 76f, 9f, 4f, p.accent.copy(alpha = 0.35f), 1f)
        }

        ServiceCategory.PLUMBING_ELECTRIC -> {
            ground(52f, 88f, 44f)
            polyline(InkColor, 10f, 18f, 36f, 50f, 36f, 50f, 58f)
            rect(26f, 29f, 7f, 14f, Navy500, 2f)
            rect(42f, 57f, 16f, 7f, InkColor, 2.5f)
            line(22f, 34f, 44f, 34f, 1.8f, Paper.copy(alpha = 0.35f))
            shape(p.accent) {
                mv(50f, 68f)
                cu(50f, 68f, 43f, 76f, 43f, 80f)
                cu(43f, 84f, 46.5f, 87f, 50f, 87f)
                cu(53.5f, 87f, 57f, 84f, 57f, 80f)
                cu(57f, 76f, 50f, 68f, 50f, 68f)
                close()
            }
            circle(47.5f, 80f, 1.6f, Paper.copy(alpha = 0.8f))
            poly(p.accent2, 74f, 14f, 62f, 40f, 71f, 40f, 65f, 60f, 83f, 32f, 73f, 32f, 80f, 14f)
        }

        ServiceCategory.REPAIRS_APPLIANCES -> {
            ground(46f, 86f, 48f)
            rect(24f, 22f, 42f, 62f, Paper, 6f)
            rect(24f, 22f, 42f, 13f, InkColor, 6f)
            rect(24f, 29f, 42f, 6f, InkColor)
            circle(31f, 28.5f, 2.3f, p.accent)
            circle(38f, 28.5f, 2.3f, Paper.copy(alpha = 0.7f))
            rect(48f, 27f, 13f, 3.2f, Paper.copy(alpha = 0.35f), 1.6f)
            circle(45f, 59f, 13f, InkColor)
            circle(45f, 59f, 9.5f, p.accent2.copy(alpha = 0.45f))
            arc(45f, 59f, 6f, 200f, 70f, 2f, Paper.copy(alpha = 0.85f))
            rotated(-38f, 76f, 70f) {
                rect(62f, 67f, 26f, 6f, p.accent, 3f)
                circle(88f, 70f, 6.5f, p.accent)
                rect(89f, 67.6f, 8f, 4.8f, categoryArtPalette(ServiceCategory.REPAIRS_APPLIANCES).tint)
            }
        }

        ServiceCategory.HOME_CLEANING -> {
            ground(48f, 85f, 46f)
            arc(48f, 46f, 15f, 180f, 180f, 3f, InkColor)
            circle(38f, 42f, 6.5f, Paper)
            circle(48f, 38f, 8.5f, Paper)
            circle(58f, 42f, 7f, Paper)
            ring(48f, 38f, 8.5f, 0.8f, InkColor.copy(alpha = 0.12f))
            poly(p.accent, 30f, 50f, 66f, 50f, 61f, 82f, 35f, 82f)
            rect(27f, 45f, 42f, 8f, InkColor, 4f)
            line(36f, 60f, 38f, 76f, 2f, Paper.copy(alpha = 0.35f))
            sparkle(77f, 26f, 9f, p.accent2)
            sparkle(72f, 54f, 5f, p.accent2.copy(alpha = 0.7f))
        }

        ServiceCategory.GARDEN_LANDSCAPING -> {
            ground(50f, 85f, 44f)
            circle(79f, 21f, 7f, Star)
            line(50f, 60f, 50f, 30f, 3f, Success700)
            shape(p.accent) {
                mv(50f, 48f)
                cu(40f, 48f, 29f, 42f, 27f, 31f)
                cu(38f, 31f, 48f, 36f, 50f, 48f)
                close()
            }
            shape(p.accent) {
                mv(50f, 41f)
                cu(60f, 41f, 71f, 35f, 73f, 24f)
                cu(62f, 24f, 52f, 29f, 50f, 41f)
                close()
            }
            shape(Success700) {
                mv(50f, 32f)
                cu(45f, 26f, 46f, 18f, 50f, 12f)
                cu(54f, 18f, 55f, 26f, 50f, 32f)
                close()
            }
            poly(p.accent2, 36f, 62f, 64f, 62f, 60f, 83f, 40f, 83f)
            rect(33f, 58f, 34f, 7f, Orange700, 2.5f)
        }

        ServiceCategory.AUTO_MOVING -> {
            ground(52f, 82f, 70f)
            line(5f, 47f, 12f, 47f, 2.4f, p.accent2.copy(alpha = 0.8f))
            line(3f, 55f, 10f, 55f, 2.4f, p.accent2.copy(alpha = 0.6f))
            rect(16f, 38f, 50f, 32f, InkColor, 4f)
            shape(InkColor) {
                mv(64f, 46f)
                ln(76f, 46f)
                qu(82f, 46f, 84f, 52f)
                ln(87f, 61f)
                ln(87f, 70f)
                ln(64f, 70f)
                close()
            }
            shape(Navy100) {
                mv(68f, 50f)
                ln(76f, 50f)
                qu(79f, 50f, 80f, 53f)
                ln(82f, 59f)
                ln(68f, 59f)
                close()
            }
            rect(16f, 55f, 50f, 4.5f, p.accent)
            rect(22f, 43f, 22f, 7f, Paper.copy(alpha = 0.16f), 2f)
            circle(32f, 71f, 10.5f, categoryArtPalette(ServiceCategory.AUTO_MOVING).tint)
            circle(74f, 71f, 10.5f, categoryArtPalette(ServiceCategory.AUTO_MOVING).tint)
            circle(32f, 71f, 8f, InkColor)
            circle(74f, 71f, 8f, InkColor)
            circle(32f, 71f, 3.4f, Paper)
            circle(74f, 71f, 3.4f, Paper)
        }

        ServiceCategory.DELIVERY_TRANSPORT -> {
            ground(50f, 84f, 68f)
            rect(22f, 36f, 44f, 38f, p.accent, 5f)
            rect(22f, 36f, 44f, 10f, Orange700, 4f)
            rect(40f, 36f, 8f, 16f, Paper.copy(alpha = 0.85f), 1.5f)
            rect(56f, 48f, 26f, 26f, InkColor, 5f)
            circle(32f, 76f, 6f, InkColor)
            circle(70f, 76f, 6f, InkColor)
            circle(32f, 76f, 2.4f, Paper)
            circle(70f, 76f, 2.4f, Paper)
            line(10f, 44f, 18f, 44f, 2.4f, p.accent2)
            line(8f, 54f, 17f, 54f, 2.4f, p.accent2.copy(alpha = 0.7f))
        }

        ServiceCategory.PROGRAMMING -> {
            ground(50f, 80f, 70f)
            rect(23f, 24f, 54f, 38f, InkColor, 4f)
            rect(27f, 28f, 46f, 30f, Navy600, 2f)
            polyline(Paper, 2.8f, 40f, 36f, 34f, 43f, 40f, 50f)
            line(46f, 51f, 53f, 35f, 2.8f, p.accent)
            polyline(Paper, 2.8f, 60f, 36f, 66f, 43f, 60f, 50f)
            poly(Paper, 17f, 63f, 83f, 63f, 89f, 72f, 11f, 72f)
            rect(43f, 63f, 14f, 2.6f, Sand400, 1.3f)
            circle(80f, 20f, 4f, p.accent2)
        }

        ServiceCategory.DESIGN -> {
            ground(52f, 84f, 60f)
            rect(46f, 22f, 30f, 30f, p.accent2.copy(alpha = 0.92f), 6f)
            circle(40f, 50f, 17f, p.accent)
            poly(InkColor, 50f, 82f, 66f, 56f, 82f, 82f)
            line(24f, 50f, 56f, 50f, 1.2f, Paper.copy(alpha = 0.9f))
            rect(21.5f, 47.5f, 5f, 5f, Paper, 1f)
            rect(53.5f, 47.5f, 5f, 5f, Paper, 1f)
            circle(40f, 50f, 2.2f, Paper)
        }

        ServiceCategory.MARKETING -> {
            ground(44f, 86f, 50f)
            rect(31f, 58f, 8f, 20f, InkColor, 3.5f)
            poly(InkColor, 25f, 42f, 56f, 26f, 56f, 74f, 25f, 60f)
            rect(17f, 41f, 11f, 20f, Navy500, 4f)
            oval(51f, 25f, 11f, 50f, p.accent)
            oval(54f, 31f, 5f, 38f, Orange700)
            arc(58f, 50f, 15f, -38f, 76f, 3f, p.accent)
            arc(58f, 50f, 24f, -36f, 72f, 3f, p.accent.copy(alpha = 0.55f))
            sparkle(84f, 22f, 5f, p.accent2)
        }

        ServiceCategory.COPYWRITING -> {
            rect(14f, 20f, 46f, 32f, InkColor, 9f)
            poly(InkColor, 24f, 50f, 22f, 62f, 35f, 50f)
            polyline(Paper, 3.2f, 28.5f, 45f, 37f, 27f, 45.5f, 45f)
            line(32f, 39f, 42f, 39f, 3.2f, Paper)
            rect(40f, 46f, 46f, 32f, p.accent, 9f)
            poly(p.accent, 74f, 76f, 78f, 88f, 64f, 76f)
            line(55f, 53f, 55f, 70f, 3.2f, Paper)
            line(55f, 53f, 67f, 53f, 3.2f, Paper)
            strokeShape(Paper, 3.2f) {
                mv(55f, 60.5f)
                ln(62f, 60.5f)
                qu(68f, 60.5f, 68f, 65.2f)
                qu(68f, 70f, 62f, 70f)
                ln(55f, 70f)
            }
        }

        ServiceCategory.TUTORING -> {
            ground(50f, 84f, 66f)
            star(50f, 19f, 8f, 3.6f, p.accent)
            shape(InkColor) {
                mv(50f, 44f)
                qu(36f, 36f, 14f, 38f)
                ln(14f, 77f)
                qu(36f, 75f, 50f, 83f)
                qu(64f, 75f, 86f, 77f)
                ln(86f, 38f)
                qu(64f, 36f, 50f, 44f)
                close()
            }
            shape(Paper) {
                mv(50f, 40f)
                qu(38f, 32f, 18f, 34f)
                ln(18f, 72f)
                qu(38f, 70f, 50f, 78f)
                close()
            }
            shape(Paper) {
                mv(50f, 40f)
                qu(62f, 32f, 82f, 34f)
                ln(82f, 72f)
                qu(62f, 70f, 50f, 78f)
                close()
            }
            line(50f, 41f, 50f, 77f, 2f, Navy200)
            line(24f, 45f, 42f, 47f, 2f, Navy200)
            line(24f, 53f, 42f, 55f, 2f, Navy200)
            line(24f, 61f, 36f, 62f, 2f, Navy200)
            line(58f, 47f, 76f, 45f, 2f, p.accent2.copy(alpha = 0.6f))
            line(58f, 55f, 76f, 53f, 2f, Navy200)
            line(58f, 62f, 70f, 61f, 2f, Navy200)
        }

        ServiceCategory.BEAUTY_WELLNESS -> {
            ground(47f, 88f, 34f)
            rect(43f, 56f, 8f, 28f, InkColor, 4f)
            circle(47f, 38f, 22f, p.accent)
            circle(47f, 38f, 16.5f, Paper)
            arc(47f, 38f, 11f, 200f, 60f, 2.6f, Teal200)
            sparkle(77f, 22f, 8f, p.accent2)
            sparkle(74f, 52f, 4.5f, Orange500)
        }

        ServiceCategory.EVENTS_CATERING -> {
            ground(50f, 84f, 62f)
            circle(19f, 30f, 2.2f, p.accent)
            rect(77f, 25f, 4.5f, 4.5f, p.accent2, 1f)
            circle(84f, 46f, 2.3f, Star)
            rect(14f, 50f, 4f, 4f, p.accent2, 1f)
            rect(21f, 76f, 58f, 5f, InkColor, 2.5f)
            rect(28f, 56f, 44f, 21f, Paper, 4f)
            rect(28f, 64f, 44f, 4f, p.accent)
            rect(36f, 42f, 28f, 15f, Paper, 4f)
            rect(36f, 42f, 28f, 5f, p.accent2, 2.5f)
            rect(48f, 30f, 4f, 12f, InkColor, 1.5f)
            shape(Star) {
                mv(50f, 19f)
                cu(54f, 23f, 55f, 27f, 50f, 30f)
                cu(45f, 27f, 46f, 23f, 50f, 19f)
                close()
            }
        }

        ServiceCategory.ACCOUNTING_LEGAL -> {
            ground(52f, 85f, 60f)
            rect(18f, 16f, 40f, 54f, Paper, 4f)
            line(25f, 28f, 48f, 28f, 2.4f, Navy200)
            line(25f, 35f, 51f, 35f, 2.4f, Sand200)
            line(25f, 42f, 44f, 42f, 2.4f, Sand200)
            strokeShape(p.accent2, 2.2f) {
                mv(25f, 57f)
                qu(29f, 50f, 33f, 57f)
                qu(37f, 63f, 41f, 55f)
            }
            rect(46f, 38f, 34f, 46f, InkColor, 6f)
            rect(50f, 42f, 26f, 10f, p.accent, 2f)
            for (row in 0..2) {
                for (col in 0..2) {
                    val isAccent = row == 2 && col == 2
                    rect(
                        50.5f + col * 8.6f, 56f + row * 8.6f, 6.2f, 5.8f,
                        if (isAccent) p.accent2 else Paper.copy(alpha = 0.85f), 1.4f
                    )
                }
            }
        }

        ServiceCategory.CHILDCARE_ELDERCARE -> {
            ground(50f, 86f, 54f)
            heart(50f, 42f, 40f, p.accent)
            shape(InkColor) {
                mv(18f, 62f)
                qu(30f, 57f, 40f, 66f)
                ln(60f, 66f)
                qu(70f, 57f, 82f, 62f)
                qu(78f, 82f, 50f, 82f)
                qu(22f, 82f, 18f, 62f)
                close()
            }
            circle(76f, 24f, 8.5f, p.accent2)
            line(76f, 20f, 76f, 28f, 2.6f, Paper)
            line(72f, 24f, 80f, 24f, 2.6f, Paper)
        }

        ServiceCategory.PETS -> {
            ground(50f, 86f, 56f)
            oval(34f, 52f, 32f, 24f, InkColor)
            circle(29f, 42f, 6f, InkColor)
            circle(42f, 33f, 6.2f, InkColor)
            circle(58f, 33f, 6.2f, InkColor)
            circle(71f, 42f, 6f, InkColor)
            heart(50f, 63f, 16f, p.accent2)
            sparkle(79f, 23f, 5.5f, p.accent)
        }

        ServiceCategory.OTHER -> {
            ground(50f, 85f, 66f)
            rect(37f, 28f, 26f, 16f, InkColor, 6f)
            rect(42f, 33f, 16f, 12f, categoryArtPalette(ServiceCategory.OTHER).tint, 3f)
            rect(18f, 42f, 64f, 40f, p.accent, 7f)
            rect(18f, 54f, 64f, 3.4f, Orange700)
            rect(44f, 50f, 12f, 10f, InkColor, 2.5f)
            circle(50f, 55f, 1.6f, Star)
            sparkle(84f, 24f, 6.5f, p.accent2)
        }
    }
}

private fun categoryImageRes(category: ServiceCategory): Int = when (category) {
    ServiceCategory.CONSTRUCTION -> R.drawable.img_trade_construction_renovation_1797509295014
    ServiceCategory.PLUMBING_ELECTRIC -> R.drawable.img_trade_plumbing_electric_1797509290850
    ServiceCategory.REPAIRS_APPLIANCES -> R.drawable.img_trade_appliance_repair_1797509290800
    ServiceCategory.HOME_CLEANING -> R.drawable.cat_home_cleaning_1797489268737
    ServiceCategory.GARDEN_LANDSCAPING -> R.drawable.cat_garden_landscaping_1797489270272
    ServiceCategory.AUTO_MOVING -> R.drawable.img_trade_auto_mechanic_1797509290852
    ServiceCategory.DELIVERY_TRANSPORT -> R.drawable.img_trade_moving_transport_1797509295696
    ServiceCategory.PROGRAMMING -> R.drawable.img_trade_it_web_dev_1797511981561
    ServiceCategory.DESIGN -> R.drawable.img_cat_design_1797487987724
    ServiceCategory.MARKETING -> R.drawable.cat_marketing_1797489272711
    ServiceCategory.COPYWRITING -> R.drawable.img_cat_copywriting_1797489285208
    ServiceCategory.TUTORING -> R.drawable.img_cat_tutoring_1797489286042
    ServiceCategory.BEAUTY_WELLNESS -> R.drawable.img_trade_beauty_hair_nails_1797511981614
    ServiceCategory.EVENTS_CATERING -> R.drawable.img_trade_events_wedding_decor_1797511982404
    ServiceCategory.ACCOUNTING_LEGAL -> R.drawable.img_cat_accounting_legal_1797489297540
    ServiceCategory.CHILDCARE_ELDERCARE -> R.drawable.img_cat_childcare_eldercare_1797489298858
    ServiceCategory.PETS -> R.drawable.img_trade_pet_grooming_care_1797511982833
    ServiceCategory.OTHER -> R.drawable.img_cat_other_1797489298637
}

private fun matchSubcategoryOrHintPhoto(
    category: ServiceCategory,
    hint: String
): Int? {
    if (hint.isBlank()) return null

    // Category-specific subcategory precision first so shared words like "ремонт", "мебели" or "дизайн" pick the closest trade photo.
    when (category) {
        ServiceCategory.PROGRAMMING -> when {
            hint.containsAny("уеб", "сайт", "магазин", "мобилн", "приложен", "android", "apple", "интерфейс", "чатбот", "автоматиз", "резервац", "браузър") ->
                return R.drawable.img_trade_it_web_dev_1797511981561
            hint.containsAny("бази данни", "сървър", "хостинг", "кибер", "код", "облач", "мреж", "компют", "софтуер", "одит", "тестван", "склад") ->
                return R.drawable.cat_programming_1797489269684
            hint.containsAny("курс", "ментор", "обучен", "дипломир") ->
                return R.drawable.img_cat_tutoring_1797489286042
        }
        ServiceCategory.DESIGN -> when {
            hint.containsAny("интериор", "екстериор", "помещен", "преустройств", "осветлен", "стенопис") ->
                return R.drawable.img_trade_painting_interior_1797506914867
            hint.containsAny("кухн", "мебел", "чертеж", "архитект", "щанд") ->
                return R.drawable.img_trade_woodwork_furniture_1797506914111
            hint.containsAny("видео", "анимац", "снимк", "фото", "ретуш", "сценограф", "събити", "сватб") ->
                return R.drawable.img_trade_events_wedding_decor_1797511982404
            hint.containsAny("лого", "бранд", "визитк", "брошур", "меню", "етикет", "банер", "илюстрац", "кориц", "интерфейс", "портрет") ->
                return R.drawable.img_cat_design_1797487987724
        }
        ServiceCategory.MARKETING -> when {
            hint.containsAny("сайт", "уеб", "търсачк", "технически одит", "проследяв", "приложен", "магазин") ->
                return R.drawable.img_trade_it_web_dev_1797511981561
            hint.containsAny("текст", "слоган", "преса", "публикац", "оферт", "именуван") ->
                return R.drawable.img_cat_copywriting_1797489285208
            hint.containsAny("събити", "концерт", "ресторант", "хотел", "изложен", "видео") ->
                return R.drawable.img_trade_events_wedding_decor_1797511982404
            hint.containsAny("строител", "майстор") ->
                return R.drawable.img_trade_construction_renovation_1797509295014
            hint.containsAny("автосервиз") ->
                return R.drawable.img_trade_auto_mechanic_1797509290852
            hint.containsAny("социалн", "реклам", "кампан", "стратег", "маркетинг", "фуния", "репутац") ->
                return R.drawable.cat_marketing_1797489272711
        }
        ServiceCategory.COPYWRITING -> when {
            hint.containsAny("договор", "фирмен", "кореспонденц", "общи условия", "правилниц", "бизнес") ->
                return R.drawable.img_trade_office_firm_1797506914848
            hint.containsAny("уебсайт", "приложен", "домейн", "техническ", "софтуер") ->
                return R.drawable.img_trade_it_web_dev_1797511981561
            hint.containsAny("книг", "литератур", "научн", "учебн", "курс") ->
                return R.drawable.img_cat_tutoring_1797489286042
            hint.containsAny("превод", "стат", "текст", "описан", "редакц", "сценари", "субтитр", "озвуч", "подкаст") ->
                return R.drawable.img_cat_copywriting_1797489285208
        }
        ServiceCategory.TUTORING -> when {
            hint.containsAny("програмир", "уеб", "бази данни", "информатик", "компют", "таблиц") ->
                return R.drawable.img_trade_it_web_dev_1797511981561
            hint.containsAny("рисуван", "живопис", "графичен", "дизайн", "чертан", "архитект") ->
                return R.drawable.img_cat_design_1797487987724
            hint.containsAny("счетовод", "икономик", "финансов", "кариер") ->
                return R.drawable.img_cat_accounting_legal_1797489297540
            hint.containsAny("пиано", "китар", "цигулк", "инструмент", "пеен", "танц", "актьор", "фотограф", "видео") ->
                return R.drawable.img_trade_events_wedding_decor_1797511982404
            hint.containsAny("маркетинг") ->
                return R.drawable.cat_marketing_1797489272711
        }
        ServiceCategory.BEAUTY_WELLNESS -> when {
            hint.containsAny("подстриг", "коса", "кичур", "балеаж", "прическ", "кератин", "маникюр", "педикюр", "ноктопласт", "грим", "вежди", "мигли", "стилист", "татуиров", "пиърсинг", "булка") ->
                return R.drawable.img_trade_beauty_hair_nails_1797511981614
            hint.containsAny("масаж", "кинезитерап", "рехабилит", "йога", "пилатес", "фитнес", "треньор", "диетолог", "психолог", "спа", "козметич", "лице", "епилац", "кола маска", "дихател", "ароматерап", "боуен") ->
                return R.drawable.img_trade_wellness_massage_1797511981602
        }
        ServiceCategory.EVENTS_CATERING -> when {
            hint.containsAny("сватб", "кръщене", "букет", "флорал", "торта", "торти", "десерт", "кетъринг", "коктейл", "украс", "балон", "декорац", "фото", "видео", "дрон", "барман", "сервитьор", "шатри") ->
                return R.drawable.img_trade_events_wedding_decor_1797511982404
            hint.containsAny("корпоратив", "тимбилдинг", "конференц", "откриван") ->
                return R.drawable.img_trade_office_firm_1797506914848
            hint.containsAny("музик", "дисководещ", "аниматор", "фокусник", "парти", "караоке", "шоу", "фойерверк") ->
                return R.drawable.img_cat_events_catering_1797489285854
        }
        ServiceCategory.ACCOUNTING_LEGAL -> when {
            hint.containsAny("геодез", "парцел", "имот", "сград", "архитект", "строител", "енергиен") ->
                return R.drawable.img_trade_construction_renovation_1797509295014
            hint.containsAny("адвокат", "прав", "договор", "нотариал", "регистрац", "ликвидац", "търговск", "марки", "обществен", "европейск", "медиац", "домоуправител", "фирм") ->
                return R.drawable.img_trade_office_firm_1797506914848
            hint.containsAny("счетовод", "данъч", "декларац", "заплат", "одит", "финансов", "кредит", "застрахов") ->
                return R.drawable.img_cat_accounting_legal_1797489297540
        }
        ServiceCategory.CHILDCARE_ELDERCARE -> when {
            hint.containsAny("куче", "котка", "котки", "любимц", "груминг", "ветеринар", "дресиров", "аквариум", "птиц", "терариум", "животн") ->
                return R.drawable.img_trade_pet_grooming_care_1797511982833
            hint.containsAny("възрастн", "медицинск", "сестра", "инжекц", "превръз", "рехабилит", "инсулт", "трудноподвиж", "деменц", "лекарств", "асистент", "подвижност") ->
                return R.drawable.img_trade_wellness_massage_1797511981602
            hint.containsAny("домакинств", "цветят", "жилище") ->
                return R.drawable.cat_home_cleaning_1797489268737
            hint.containsAny("бебе", "деца", "дете", "детеглед", "градина", "училище", "кърмен", "занималн", "близнац") ->
                return R.drawable.img_cat_childcare_eldercare_1797489298858
        }
        ServiceCategory.GARDEN_LANDSCAPING -> when {
            hint.containsAny("беседк", "декинг", "мебел", "люлк") ->
                return R.drawable.img_trade_woodwork_furniture_1797506914111
            hint.containsAny("пътек", "камък", "бордюр", "зидов", "чешм", "оград", "плоч") ->
                return R.drawable.img_trade_roofing_masonry_1797506914932
            hint.containsAny("празничн", "украс") ->
                return R.drawable.img_trade_events_wedding_decor_1797511982404
            hint.containsAny("косен", "озелен", "храст", "дърв", "жив плет", "почв", "полив", "цвет", "трев", "градин", "сняг") ->
                return R.drawable.cat_garden_landscaping_1797489270272
        }
        ServiceCategory.HOME_CLEANING -> when {
            hint.containsAny("автосалон", "автомобил") ->
                return R.drawable.img_trade_auto_mechanic_1797509290852
            hint.containsAny("извозван", "разчистван", "изнасян", "вещи") ->
                return R.drawable.img_trade_moving_transport_1797509295696
            hint.containsAny("солар", "камин", "димоотвод", "климатич") ->
                return R.drawable.img_trade_hvac_solar_1797506916529
            hint.containsAny("двор", "плочниц", "растен") ->
                return R.drawable.cat_garden_landscaping_1797489270272
            hint.containsAny("почиств", "пране", "диван", "матрац", "килим", "прозорц", "витрин", "фасад", "дезинфекц", "гладен", "озонир", "хлебарк", "дератизац") ->
                return R.drawable.cat_home_cleaning_1797489268737
        }
        ServiceCategory.OTHER -> when {
            hint.containsAny("шиваш", "дрехи", "перде", "завес", "бродер", "обущар", "чанти", "бижутер", "часовник", "книговез", "подаръц", "свещи", "сапун", "рамкир", "порцелан") ->
                return R.drawable.img_cat_other_1797489298637
            hint.containsAny("мебел", "дърво", "резбар", "реставрац") ->
                return R.drawable.img_trade_woodwork_furniture_1797506914111
            hint.containsAny("ковашк", "метал", "стругар", "лазер", "прототип", "сондаж", "кладен", "количк", "точене") ->
                return R.drawable.img_trade_appliance_repair_1797509290800
            hint.containsAny("басейн", "сауни", "парни") ->
                return R.drawable.img_trade_construction_renovation_1797509295014
            hint.containsAny("детектив", "административ", "архив", "асистент", "квартира") ->
                return R.drawable.img_trade_office_firm_1797506914848
            hint.containsAny("дигитализ", "сканиран") ->
                return R.drawable.img_trade_it_web_dev_1797511981561
        }
        else -> Unit
    }

    // Shared universal craft, repair, transport and construction stems.
    return when {
        hint.containsAny("боядис", "шпаклов", "гипсокартон", "тапет", "мазилк", "окачени тавани", "обшивк", "корниз", "перваз") ->
            R.drawable.img_trade_painting_interior_1797506914867
        hint.containsAny("мебел", "дървод", "паркет", "дограма", "сглобя", "шкаф", "врати", "настилк", "мокет", "щори", "комарниц", "ключар", "брав") ->
            R.drawable.img_trade_woodwork_furniture_1797506914111
        hint.containsAny("климат", "отопл", "термо", "солар", "фотоволт", "вентилац", "котел", "пелет", "радиатор", "парно") ->
            R.drawable.img_trade_hvac_solar_1797506916529
        hint.containsAny("покрив", "фасад", "изолац", "зидар", "бетон", "оград", "керемид", "улуц", "кофраж", "павет", "подпорн", "навес") ->
            R.drawable.img_trade_roofing_masonry_1797506914932
        hint.containsAny("вик", "водопровод", "канал", "тръб", "бойлер", "електро", "табло", "кабел", "осветлен", "контакт", "смесител", "тоалет", "душ", "вана", "домофон", "видеонаблюд", "зазем") ->
            R.drawable.img_trade_plumbing_electric_1797509290850
        hint.containsAny("пералн", "хладилн", "фурн", "съдомиялн", "сушилн", "уред", "домакинск", "телевизор", "кафемашин", "прахосмукач", "абсорбатор", "майстор на час", "велосипед") ->
            R.drawable.img_trade_appliance_repair_1797509290800
        hint.containsAny("лаптоп", "компют", "телефон", "таблет", "софтуер", "уебсайт", "програмир") ->
            R.drawable.img_trade_it_web_dev_1797511981561
        hint.containsAny("преместв", "транспорт", "хамал", "товар", "куриер", "доставк", "превоз", "бус", "камион", "извозван", "логистик") ->
            R.drawable.img_trade_moving_transport_1797509295696
        hint.containsAny("авто", "сервиз", "гуми", "гтп", "двигател", "диагностик", "тенекедж", "масло", "спирач", "окачв", "реглаж", "пътна помощ") ->
            R.drawable.img_trade_auto_mechanic_1797509290852
        hint.containsAny("плочк", "фаянс", "теракот", "гранитогрес", "замазк", "довърш", "ремонт", "баня", "къртен", "камък") ->
            R.drawable.img_trade_construction_renovation_1797509295014
        hint.containsAny("архитект", "проект", "консулт", "надзор", "управлен", "офис") ->
            R.drawable.img_trade_office_firm_1797506914848
        hint.containsAny("куче", "котка", "любимц", "груминг") ->
            R.drawable.img_trade_pet_grooming_care_1797511982833
        hint.containsAny("масаж", "йога", "пилатес", "рехабилит", "физио") ->
            R.drawable.img_trade_wellness_massage_1797511981602
        hint.containsAny("маникюр", "педикюр", "подстриг", "прическ", "грим", "фризьор") ->
            R.drawable.img_trade_beauty_hair_nails_1797511981614
        hint.containsAny("сватб", "кетъринг", "торта", "торти", "украс", "фотограф") ->
            R.drawable.img_trade_events_wedding_decor_1797511982404
        else -> null
    }
}

private fun String.containsAny(vararg needles: String): Boolean = needles.any { this.contains(it) }

internal fun coverImageRes(
    category: ServiceCategory,
    seedKey: String = "",
    textHint: String = "",
    isBusiness: Boolean = false
): Int {
    if (seedKey.isBlank() && textHint.isBlank() && !isBusiness) {
        return categoryImageRes(category)
    }
    val hint = textHint.lowercase()
    matchSubcategoryOrHintPhoto(category, hint)?.let { return it }

    val pool = when (category) {
        ServiceCategory.CONSTRUCTION -> if (isBusiness) {
            listOf(
                R.drawable.img_trade_construction_renovation_1797509295014,
                R.drawable.img_trade_roofing_masonry_1797506914932,
                R.drawable.img_trade_painting_interior_1797506914867,
                R.drawable.img_trade_woodwork_furniture_1797506914111,
                R.drawable.img_trade_office_firm_1797506914848
            )
        } else {
            listOf(
                R.drawable.img_trade_construction_renovation_1797509295014,
                R.drawable.img_trade_painting_interior_1797506914867,
                R.drawable.img_trade_roofing_masonry_1797506914932,
                R.drawable.img_trade_woodwork_furniture_1797506914111
            )
        }
        ServiceCategory.PLUMBING_ELECTRIC -> listOf(
            R.drawable.img_trade_plumbing_electric_1797509290850,
            R.drawable.img_trade_hvac_solar_1797506916529,
            R.drawable.img_trade_construction_renovation_1797509295014,
            R.drawable.img_trade_appliance_repair_1797509290800
        )
        ServiceCategory.REPAIRS_APPLIANCES -> listOf(
            R.drawable.img_trade_appliance_repair_1797509290800,
            R.drawable.img_trade_hvac_solar_1797506916529,
            R.drawable.img_trade_plumbing_electric_1797509290850,
            R.drawable.img_trade_woodwork_furniture_1797506914111,
            R.drawable.img_trade_it_web_dev_1797511981561
        )
        ServiceCategory.AUTO_MOVING -> if (isBusiness) {
            listOf(
                R.drawable.img_trade_auto_mechanic_1797509290852,
                R.drawable.img_trade_moving_transport_1797509295696,
                R.drawable.img_trade_office_firm_1797506914848
            )
        } else {
            listOf(
                R.drawable.img_trade_auto_mechanic_1797509290852,
                R.drawable.img_trade_moving_transport_1797509295696
            )
        }
        ServiceCategory.DELIVERY_TRANSPORT -> if (isBusiness) {
            listOf(
                R.drawable.img_trade_moving_transport_1797509295696,
                R.drawable.img_trade_office_firm_1797506914848
            )
        } else {
            listOf(R.drawable.img_trade_moving_transport_1797509295696)
        }
        ServiceCategory.HOME_CLEANING -> listOf(
            R.drawable.cat_home_cleaning_1797489268737,
            R.drawable.img_trade_painting_interior_1797506914867
        )
        ServiceCategory.GARDEN_LANDSCAPING -> listOf(
            R.drawable.cat_garden_landscaping_1797489270272,
            R.drawable.img_trade_roofing_masonry_1797506914932
        )
        ServiceCategory.PROGRAMMING -> if (isBusiness) {
            listOf(
                R.drawable.img_trade_it_web_dev_1797511981561,
                R.drawable.cat_programming_1797489269684,
                R.drawable.img_trade_office_firm_1797506914848
            )
        } else {
            listOf(
                R.drawable.img_trade_it_web_dev_1797511981561,
                R.drawable.cat_programming_1797489269684
            )
        }
        ServiceCategory.DESIGN -> listOf(
            R.drawable.img_cat_design_1797487987724,
            R.drawable.img_trade_painting_interior_1797506914867,
            R.drawable.img_trade_woodwork_furniture_1797506914111,
            R.drawable.img_trade_it_web_dev_1797511981561
        )
        ServiceCategory.MARKETING -> if (isBusiness) {
            listOf(
                R.drawable.cat_marketing_1797489272711,
                R.drawable.img_trade_it_web_dev_1797511981561,
                R.drawable.img_trade_office_firm_1797506914848
            )
        } else {
            listOf(
                R.drawable.cat_marketing_1797489272711,
                R.drawable.img_cat_copywriting_1797489285208
            )
        }
        ServiceCategory.COPYWRITING -> listOf(
            R.drawable.img_cat_copywriting_1797489285208,
            R.drawable.img_trade_office_firm_1797506914848,
            R.drawable.img_cat_tutoring_1797489286042
        )
        ServiceCategory.TUTORING -> listOf(
            R.drawable.img_cat_tutoring_1797489286042,
            R.drawable.img_trade_it_web_dev_1797511981561,
            R.drawable.img_cat_copywriting_1797489285208
        )
        ServiceCategory.BEAUTY_WELLNESS -> listOf(
            R.drawable.img_trade_beauty_hair_nails_1797511981614,
            R.drawable.img_trade_wellness_massage_1797511981602,
            R.drawable.img_cat_beauty_wellness_1797489286120
        )
        ServiceCategory.EVENTS_CATERING -> listOf(
            R.drawable.img_trade_events_wedding_decor_1797511982404,
            R.drawable.img_cat_events_catering_1797489285854
        )
        ServiceCategory.ACCOUNTING_LEGAL -> listOf(
            R.drawable.img_cat_accounting_legal_1797489297540,
            R.drawable.img_trade_office_firm_1797506914848
        )
        ServiceCategory.CHILDCARE_ELDERCARE -> listOf(
            R.drawable.img_cat_childcare_eldercare_1797489298858,
            R.drawable.img_trade_wellness_massage_1797511981602
        )
        ServiceCategory.PETS -> listOf(
            R.drawable.img_trade_pet_grooming_care_1797511982833,
            R.drawable.cat_garden_landscaping_1797489270272
        )
        ServiceCategory.OTHER -> if (isBusiness) {
            listOf(
                R.drawable.img_trade_office_firm_1797506914848,
                R.drawable.img_cat_other_1797489298637,
                R.drawable.img_trade_woodwork_furniture_1797506914111,
                R.drawable.img_trade_construction_renovation_1797509295014
            )
        } else {
            listOf(
                R.drawable.img_cat_other_1797489298637,
                R.drawable.img_trade_woodwork_furniture_1797506914111,
                R.drawable.img_trade_construction_renovation_1797509295014,
                R.drawable.img_trade_office_firm_1797506914848
            )
        }
    }
    if (pool.size == 1 || seedKey.isBlank()) return pool.first()
    val index = ((seedKey.hashCode() ushr 1) and Int.MAX_VALUE) % pool.size
    return pool[index]
}

/** A category's emblem: bundled realistic visual for every category. */
@Composable
fun CategoryEmblem(
    category: ServiceCategory,
    modifier: Modifier = Modifier,
    framed: Boolean = true,
    seedKey: String = "",
    textHint: String = "",
    isBusiness: Boolean = false
) {
    val imageRes = coverImageRes(category, seedKey = seedKey, textHint = textHint, isBusiness = isBusiness)
    val shapedModifier = if (framed) modifier.clip(RoundedCornerShape(percent = 22)) else modifier
    val palette = categoryArtPalette(category)
    Image(
        painter = painterResource(id = imageRes),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = shapedModifier.background(palette.tint)
    )
}

/** Wide cover for listings and cards without user photos: bundled photography with a layered contrast scrim. */
@Composable
fun CategoryCover(
    category: ServiceCategory,
    modifier: Modifier = Modifier,
    seedKey: String = "",
    textHint: String = "",
    isBusiness: Boolean = false
) {
    val imageRes = coverImageRes(category, seedKey = seedKey, textHint = textHint, isBusiness = isBusiness)
    val palette = categoryArtPalette(category)
    Box(
        modifier = modifier
            .clipToBounds()
            .background(palette.tint)
    ) {
        Image(
            painter = painterResource(id = imageRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.24f),
                        0.45f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.34f)
                    )
                )
        )
    }
}

/* ───────────────────────── Scenes ───────────────────────── */

enum class SceneArt { Search, Chat, Orders, Bell, Favorites, Reviews, Listings, Error, Published, People, Toolbox }

/** Spot illustrations for empty states, onboarding and confirmations. Decorative only. */
@Composable
fun SceneIllustration(
    art: SceneArt,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val ink = Ink(this)
        with(ink) {
            when (art) {
                SceneArt.Search -> {
                    circle(50f, 50f, 44f, Navy50)
                    rect(20f, 26f, 42f, 50f, Paper, 6f)
                    rect(25f, 31f, 32f, 14f, Teal100, 3f)
                    line(26f, 53f, 52f, 53f, 3f, Navy100)
                    line(26f, 61f, 46f, 61f, 3f, Sand200)
                    line(26f, 68f, 40f, 68f, 3f, Sand200)
                    circle(62f, 58f, 14f, Teal100.copy(alpha = 0.85f))
                    ring(62f, 58f, 14f, 5f, Navy700)
                    line(72f, 68f, 82f, 78f, 7f, Navy700)
                    line(78f, 74f, 82f, 78f, 7f, Orange500)
                    sparkle(80f, 26f, 5f, Orange500)
                }

                SceneArt.Chat -> {
                    circle(50f, 50f, 44f, Teal50)
                    rect(14f, 22f, 48f, 28f, Navy700, 11f)
                    poly(Navy700, 24f, 48f, 21f, 59f, 35f, 48f)
                    circle(28f, 36f, 3f, Paper)
                    circle(38f, 36f, 3f, Paper)
                    circle(48f, 36f, 3f, Paper)
                    rect(38f, 52f, 48f, 26f, Paper, 11f)
                    poly(Paper, 74f, 76f, 79f, 86f, 64f, 76f)
                    line(47f, 61f, 76f, 61f, 3f, Teal200)
                    line(47f, 69f, 66f, 69f, 3f, Teal200)
                }

                SceneArt.Orders -> {
                    circle(50f, 50f, 44f, Navy50)
                    rect(27f, 18f, 46f, 66f, Navy700, 7f)
                    rect(31f, 25f, 38f, 54f, Paper, 3f)
                    rect(40f, 14f, 20f, 10f, Teal500, 3f)
                    for (i in 0..2) {
                        val y = 37f + i * 13f
                        circle(39f, y, 4f, Success100)
                        polyline(Success700, 1.9f, 37f, y, 38.6f, y + 1.7f, 41.4f, y - 1.8f)
                        line(47f, y, 62f, y, 3f, if (i == 0) Navy100 else Sand200)
                    }
                    sparkle(81f, 24f, 6f, Orange500)
                }

                SceneArt.Bell -> {
                    circle(50f, 50f, 44f, Orange50)
                    circle(50f, 21f, 4f, Navy700)
                    shape(Navy700) {
                        mv(50f, 23f)
                        cu(38f, 23f, 31f, 33f, 31f, 46f)
                        ln(31f, 60f)
                        ln(24f, 69f)
                        ln(76f, 69f)
                        ln(69f, 60f)
                        ln(69f, 46f)
                        cu(69f, 33f, 62f, 23f, 50f, 23f)
                        close()
                    }
                    circle(50f, 74f, 6f, Orange500)
                    arc(50f, 46f, 12f, 200f, 55f, 2.6f, Navy300)
                    circle(70f, 28f, 7.5f, Orange500)
                    ring(70f, 28f, 7.5f, 2f, Orange50)
                }

                SceneArt.Favorites -> {
                    circle(50f, 50f, 44f, Color(0xFFFBEAE8))
                    rect(24f, 20f, 52f, 60f, Paper, 8f)
                    rect(29f, 25f, 42f, 26f, Sand100, 5f)
                    line(30f, 59f, 56f, 59f, 3f, Sand200)
                    line(30f, 67f, 48f, 67f, 3f, Sand200)
                    circle(66f, 66f, 13f, Paper)
                    heart(66f, 67f, 22f, HeartRed)
                }

                SceneArt.Reviews -> {
                    circle(50f, 50f, 44f, Color(0xFFFDF3DC))
                    rect(16f, 28f, 68f, 38f, Paper, 12f)
                    poly(Paper, 30f, 64f, 26f, 76f, 42f, 64f)
                    star(34f, 47f, 7f, 3f, Star)
                    star(50f, 47f, 7f, 3f, Star)
                    star(66f, 47f, 7f, 3f, Star.copy(alpha = 0.45f))
                }

                SceneArt.Listings -> {
                    circle(50f, 50f, 44f, Navy50)
                    rect(36f, 20f, 28f, 9f, Navy700, 3f)
                    rect(24f, 40f, 52f, 40f, Paper, 4f)
                    for (i in 0..5) {
                        val x = 22f + i * 9.33f
                        val c = if (i % 2 == 0) Orange500 else Paper
                        rect(x, 31f, 9.33f, 10f, c)
                        circle(x + 4.66f, 41f, 4.66f, c)
                    }
                    rect(22f, 29f, 56f, 3f, Navy700, 1.5f)
                    rect(30f, 54f, 18f, 14f, Teal100, 2f)
                    rect(55f, 54f, 14f, 26f, Navy700, 2f)
                    ground(50f, 82f, 64f)
                }

                SceneArt.Error -> {
                    circle(50f, 50f, 44f, Danger100)
                    circle(38f, 52f, 13f, Paper)
                    circle(52f, 44f, 16f, Paper)
                    circle(65f, 53f, 12f, Paper)
                    rect(28f, 52f, 48f, 14f, Paper, 7f)
                    line(51f, 41f, 51f, 53f, 4.5f, Navy700)
                    circle(51f, 60f, 2.8f, Navy700)
                }

                SceneArt.Published -> {
                    circle(50f, 50f, 44f, Success100)
                    circle(50f, 50f, 24f, Success500)
                    polyline(Paper, 5f, 39f, 50f, 47f, 58f, 62f, 42f)
                    rect(18f, 22f, 5f, 5f, Orange500, 1.2f)
                    circle(80f, 30f, 3f, Teal500)
                    rect(78f, 72f, 5f, 5f, Navy500, 1.2f)
                    circle(22f, 72f, 2.6f, Star)
                    sparkle(70f, 16f, 5f, Star)
                }

                SceneArt.People -> {
                    circle(50f, 50f, 44f, Navy50)
                    ground(50f, 84f, 60f)
                    rect(18f, 50f, 30f, 34f, Navy700, 14f)
                    circle(33f, 38f, 10f, Navy700)
                    rect(52f, 54f, 30f, 30f, Teal700, 14f)
                    circle(67f, 42f, 10f, Teal700)
                    rect(38f, 12f, 24f, 16f, Paper, 6f)
                    poly(Paper, 46f, 27f, 48f, 33f, 52f, 27f)
                    heart(50f, 20.5f, 12f, Orange500)
                }

                SceneArt.Toolbox -> {
                    circle(50f, 50f, 44f, Orange50)
                    ground(50f, 82f, 64f)
                    rect(37f, 26f, 26f, 16f, Navy800, 6f)
                    rect(42f, 31f, 16f, 12f, Orange50, 3f)
                    rect(18f, 40f, 64f, 40f, Orange500, 7f)
                    rect(18f, 52f, 64f, 3.4f, Orange700)
                    rect(44f, 48f, 12f, 10f, Navy800, 2.5f)
                    circle(50f, 53f, 1.6f, Star)
                    sparkle(84f, 22f, 6f, Teal500)
                }
            }
        }
    }
}

/**
 * Evening craft street: two lit workshops with striped awnings and a hanging trade sign.
 * Drawn for navy backgrounds (promo banner, sign-in hero).
 */
@Composable
fun CraftStreetArt(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val ink = Ink(this, boxWidth = 120f, boxHeight = 100f)
        with(ink) {
            circle(98f, 17f, 6f, Orange100.copy(alpha = 0.9f))
            sparkle(80f, 12f, 2.4f, Star.copy(alpha = 0.8f))
            sparkle(113f, 32f, 1.8f, Star.copy(alpha = 0.7f))
            sparkle(66f, 24f, 1.6f, Star.copy(alpha = 0.6f))

            // Workshop 1
            rect(44f, 20f, 6f, 10f, Navy500)
            rect(6f, 36f, 50f, 52f, Navy600, 2f)
            poly(Navy500, 1f, 38.5f, 31f, 15f, 61f, 38.5f)
            rect(13f, 43f, 12f, 10f, Star.copy(alpha = 0.88f), 1.5f)
            line(19f, 43f, 19f, 53f, 1f, Navy600)
            line(13f, 48f, 25f, 48f, 1f, Navy600)
            rect(33f, 43f, 12f, 10f, Navy200.copy(alpha = 0.35f), 1.5f)
            for (i in 0..4) {
                val x = 8f + i * 9.2f
                val c = if (i % 2 == 0) Orange500 else Paper
                rect(x, 57f, 9.2f, 8f, c)
                circle(x + 4.6f, 65f, 4.6f, c)
            }
            rect(7f, 55.5f, 48f, 2.4f, Navy800, 1.2f)
            rect(11f, 71f, 22f, 17f, Navy100.copy(alpha = 0.92f), 1.5f)
            line(22f, 71f, 22f, 88f, 1f, Navy300)
            rect(38f, 70f, 12f, 18f, Navy900, 1.5f)
            circle(47.5f, 79f, 0.9f, Star)
            // Hanging trade sign
            line(56f, 45f, 66f, 45f, 1.6f, Navy200)
            line(60f, 45f, 60f, 49.5f, 0.8f, Navy200)
            line(64f, 45f, 64f, 49.5f, 0.8f, Navy200)
            circle(62f, 55f, 6.4f, Orange500)
            rotated(-45f, 62f, 55f) {
                rect(58.5f, 54f, 7f, 2f, Paper, 1f)
                circle(65.6f, 55f, 1.8f, Paper)
            }

            // Workshop 2
            rect(68f, 46f, 46f, 42f, Navy500, 2f)
            rect(66f, 42f, 50f, 5f, Navy600, 1.5f)
            rect(73f, 52f, 10f, 9f, Star.copy(alpha = 0.88f), 1.5f)
            rect(99f, 52f, 10f, 9f, Navy200.copy(alpha = 0.35f), 1.5f)
            for (i in 0..4) {
                val x = 69f + i * 8.8f
                val c = if (i % 2 == 0) Teal500 else Paper
                rect(x, 64f, 8.8f, 7f, c)
                circle(x + 4.4f, 71f, 4.4f, c)
            }
            rect(68f, 62.6f, 46f, 2.2f, Navy800, 1.1f)
            rect(71f, 76f, 24f, 12f, Navy100.copy(alpha = 0.92f), 1.5f)
            rect(99f, 75f, 11f, 13f, Navy900, 1.5f)

            rect(0f, 88f, 120f, 1.6f, Paper.copy(alpha = 0.18f))
            for (i in 0..9) {
                rect(2f + i * 12f, 92f, 8f, 2.4f, Paper.copy(alpha = 0.08f), 1.2f)
            }
        }
    }
}
