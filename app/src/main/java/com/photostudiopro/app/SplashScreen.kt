package com.photostudiopro.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private class Spark(
    val x: Float,
    val y: Float,
    val radius: Float,
    val phase: Float,
    val warm: Boolean
)

private val TAU = (2.0 * PI).toFloat()

private fun smooth(x: Float): Float = x * x * (3f - 2f * x)
private fun seg(p: Float, a: Float, b: Float): Float = ((p - a) / (b - a)).coerceIn(0f, 1f)

/**
 * اسپلش ۱۰ ثانیه‌ای مثل گیف:
 * جرقه ← ستارهٔ کریستالی با مه بنفش ← انفجار نور ← آیکون با حلقه‌های مداری
 * ← نوشتهٔ Photo Studio Pro و شعار Edit • Create • Inspire.
 * همه‌چیز با Canvas کشیده می‌شود (بدون فایل گیف) و سبک است.
 */
@Composable
fun StarSplash(
    durationMillis: Int = 10_000,
    onFinished: () -> Unit
) {
    val progress = remember { Animatable(0f) }

    val sparks = remember {
        val rnd = Random(7)
        List(40) {
            Spark(
                x = rnd.nextFloat(),
                y = rnd.nextFloat(),
                radius = 0.6f + rnd.nextFloat() * 1.4f,
                phase = rnd.nextFloat(),
                warm = rnd.nextInt(6) == 0
            )
        }
    }
    val rays = remember {
        val rnd = Random(11)
        List(30) { rnd.nextFloat() }
    }

    val twinkle = rememberInfiniteTransition(label = "twinkle").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3000, easing = LinearEasing)),
        label = "twinkleValue"
    )

    val tm = rememberTextMeasurer()
    val titleLayout = remember(tm) {
        tm.measure(
            buildAnnotatedString {
                withStyle(SpanStyle(color = Color.White)) { append("Photo Studio ") }
                withStyle(SpanStyle(color = Color(0xFFC77DFF))) { append("Pro") }
            },
            TextStyle(fontFamily = VazirFont, fontSize = 32.sp, fontWeight = FontWeight.Bold)
        )
    }
    val tagLayout = remember(tm) {
        tm.measure(
            AnnotatedString("Edit  \u2022  Create  \u2022  Inspire"),
            TextStyle(fontFamily = VazirFont, fontSize = 14.sp, color = Color(0xFFD8D4FF), letterSpacing = 1.5.sp)
        )
    }

    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(durationMillis, easing = LinearEasing))
        onFinished()
    }

    Canvas(Modifier.fillMaxSize().background(Neon.Bg0)) {
        val p = progress.value
        val t = twinkle.value
        val w = size.width
        val h = size.height
        val m = min(w, h)
        val c = Offset(w * 0.5f, h * 0.44f)
        val breathe = 0.5f + 0.5f * sin(t * TAU)

        // زمان‌بندی (۰ تا ۱ = ۱۰ ثانیه)
        val appear = smooth(seg(p, 0f, 0.05f))
        val starGrow = smooth(seg(p, 0.05f, 0.46f))
        val starShow = smooth(seg(p, 0.07f, 0.16f)) * (1f - smooth(seg(p, 0.46f, 0.52f)))
        val flareA = appear * (1f - smooth(seg(p, 0.10f, 0.30f)))
        val nebula = smooth(seg(p, 0.10f, 0.30f)) * (1f - 0.6f * smooth(seg(p, 0.50f, 0.70f)))
        val burst = if (p < 0.5f) smooth(seg(p, 0.43f, 0.5f)) else 1f - smooth(seg(p, 0.5f, 0.64f))
        val ambient = smooth(seg(p, 0.5f, 0.75f))
        val iconA = smooth(seg(p, 0.52f, 0.64f))
        val logoA = smooth(seg(p, 0.60f, 0.72f))
        val ringA = smooth(seg(p, 0.54f, 0.64f)) * (1f - 0.75f * smooth(seg(p, 0.84f, 0.97f)))
        val titleA = smooth(seg(p, 0.70f, 0.80f))
        val tagA = smooth(seg(p, 0.76f, 0.86f))
        val lineA = smooth(seg(p, 0.80f, 0.90f))

        // نور آبی-بنفش پس‌زمینه
        if (ambient > 0f) {
            val r = m * 1.1f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Neon.Indigo.copy(alpha = 0.35f * ambient), Color.Transparent),
                    center = c,
                    radius = r
                ),
                radius = r,
                center = c
            )
        }

        // ستاره‌های ریز
        sparks.forEach { sk ->
            val tw = 0.35f + 0.65f * (0.5f + 0.5f * sin((t + sk.phase) * TAU))
            val base = if (sk.warm) Color(0xFFFFD6A5) else Color(0xFFBFD4FF)
            val a = (0.8f * tw * appear * (0.5f + 0.5f * (ambient + nebula))).coerceIn(0f, 1f)
            drawCircle(
                color = base.copy(alpha = a),
                radius = sk.radius.dp.toPx(),
                center = Offset(sk.x * w, sk.y * h)
            )
        }

        if (nebula > 0f) drawNebula(c, m, nebula, p * 1.2f)
        if (ringA > 0f) drawRings(c, m * 0.34f, ringA, -20f + p * 60f)
        if (iconA > 0f) drawIcon(c, m * 0.34f * (0.85f + 0.15f * iconA), iconA, logoA)
        if (flareA > 0f) drawFlare(c, m * (0.5f + 0.5f * seg(p, 0f, 0.1f)), flareA, breathe)
        if (starShow > 0f) drawCrystalStar(c, m * (0.05f + 0.27f * starGrow), starShow, breathe)
        if (burst > 0f) drawBurst(c, m, burst, rays)

        // نوشته‌ها
        val iconBottom = c.y + m * 0.17f
        val titleY = iconBottom + m * 0.13f
        if (titleA > 0f) {
            drawText(
                titleLayout,
                topLeft = Offset(c.x - titleLayout.size.width / 2f, titleY),
                alpha = titleA
            )
        }
        val tagY = titleY + titleLayout.size.height + m * 0.02f
        if (tagA > 0f) {
            drawText(
                tagLayout,
                topLeft = Offset(c.x - tagLayout.size.width / 2f, tagY),
                alpha = tagA
            )
        }
        if (lineA > 0f) {
            val ly = tagY + tagLayout.size.height + m * 0.06f
            val half = m * 0.3f
            fun glowBrush(a: Float) = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    Neon.Violet.copy(alpha = a),
                    Neon.Blue.copy(alpha = a),
                    Color.Transparent
                ),
                startX = c.x - half,
                endX = c.x + half
            )
            drawLine(glowBrush(0.35f * lineA), Offset(c.x - half, ly), Offset(c.x + half, ly), strokeWidth = 10.dp.toPx(), cap = StrokeCap.Round)
            drawLine(glowBrush(lineA), Offset(c.x - half, ly), Offset(c.x + half, ly), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}

/** جرقهٔ اول: نقطهٔ نورانی با پرتوهای ضربدری */
private fun DrawScope.drawFlare(c: Offset, m: Float, a: Float, breathe: Float) {
    val haloR = m * 0.3f * (0.96f + 0.04f * breathe)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Neon.Indigo.copy(alpha = 0.55f * a), Neon.Violet.copy(alpha = 0.15f * a), Color.Transparent),
            center = c,
            radius = haloR
        ),
        radius = haloR,
        center = c
    )
    val len = m * 0.22f * (0.94f + 0.06f * breathe)
    val col = Color(0xFFB8A8FF).copy(alpha = 0.9f * a)
    drawLine(
        Brush.horizontalGradient(listOf(Color.Transparent, col, Color.Transparent), startX = c.x - len, endX = c.x + len),
        Offset(c.x - len, c.y), Offset(c.x + len, c.y), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round
    )
    drawLine(
        Brush.verticalGradient(listOf(Color.Transparent, col, Color.Transparent), startY = c.y - len, endY = c.y + len),
        Offset(c.x, c.y - len), Offset(c.x, c.y + len), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round
    )
    val coreR = m * 0.012f
    drawCircle(Color.White.copy(alpha = a), radius = coreR, center = c)
}

/** مه و موج‌های آبی-بنفش پشت ستاره */
private fun DrawScope.drawNebula(c: Offset, m: Float, a: Float, rot: Float) {
    for (k in 0 until 5) {
        val base = rot + k * TAU / 5f
        val r1 = m * (0.45f + 0.08f * k)
        val path = Path().apply {
            moveTo(c.x + cos(base) * r1 * 0.35f, c.y + sin(base) * r1 * 0.35f)
            cubicTo(
                c.x + cos(base + 0.9f) * r1, c.y + sin(base + 0.9f) * r1,
                c.x + cos(base + 1.9f) * r1 * 1.1f, c.y + sin(base + 1.9f) * r1 * 1.1f,
                c.x + cos(base + 2.8f) * r1 * 0.6f, c.y + sin(base + 2.8f) * r1 * 0.6f
            )
        }
        val col = if (k % 2 == 0) Neon.Violet else Neon.Blue
        drawPath(path, col.copy(alpha = 0.10f * a), style = Stroke(22.dp.toPx(), cap = StrokeCap.Round))
        drawPath(path, col.copy(alpha = 0.35f * a), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
    }
}

/** ستارهٔ پنج‌پر کریستالی با لبهٔ درخشان */
private fun DrawScope.drawCrystalStar(c: Offset, radius: Float, a: Float, breathe: Float) {
    val glowR = radius * 1.7f
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Neon.Violet.copy(alpha = 0.40f * a), Color.Transparent),
            center = c,
            radius = glowR
        ),
        radius = glowR,
        center = c
    )
    val path = Path()
    val pts = ArrayList<Offset>(10)
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) radius else radius * 0.42f
        val ang = (-PI / 2 + i * PI / 5).toFloat()
        val pt = Offset(c.x + r * cos(ang), c.y + r * sin(ang))
        pts.add(pt)
        if (i == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
    }
    path.close()

    drawPath(
        path,
        brush = Brush.radialGradient(
            listOf(Color(0xFF9B5CFF).copy(alpha = 0.55f * a), Color(0xFF3B1FA0).copy(alpha = 0.35f * a)),
            center = c,
            radius = radius
        )
    )
    // خط‌های کریستالی داخل ستاره
    pts.forEach { pt ->
        drawLine(Color.White.copy(alpha = 0.22f * a), c, pt, strokeWidth = 1.dp.toPx())
    }
    // لبهٔ درخشان
    val lit = 0.85f + 0.15f * breathe
    drawPath(path, Color(0xFFA78BFA).copy(alpha = 0.10f * a * lit), style = Stroke(16.dp.toPx(), join = StrokeJoin.Round))
    drawPath(path, Color(0xFFC4B5FD).copy(alpha = 0.30f * a * lit), style = Stroke(7.dp.toPx(), join = StrokeJoin.Round))
    drawPath(path, Color(0xFFF3E8FF).copy(alpha = 0.95f * a), style = Stroke(2.5f.dp.toPx(), join = StrokeJoin.Round))
}

/** انفجار نور سفید با پرتوهای پراکنده */
private fun DrawScope.drawBurst(c: Offset, m: Float, a: Float, rays: List<Float>) {
    val glowR = m * (0.25f + 0.95f * a)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color.White.copy(alpha = a), Color(0xFFB69CFF).copy(alpha = 0.6f * a), Color.Transparent),
            center = c,
            radius = glowR
        ),
        radius = glowR,
        center = c
    )
    rays.forEachIndexed { i, r ->
        val ang = i * TAU / rays.size + r * 0.15f
        val len = m * (0.35f + 0.75f * r) * (0.4f + 0.6f * a)
        val end = Offset(c.x + cos(ang) * len, c.y + sin(ang) * len)
        drawLine(
            Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.9f * a), Color.Transparent),
                start = c,
                end = end
            ),
            c,
            end,
            strokeWidth = (1f + 2.5f * r).dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

/** حلقه‌های مداری دور آیکون */
private fun DrawScope.drawRings(c: Offset, s: Float, a: Float, rotDeg: Float) {
    val sweep = Brush.sweepGradient(
        listOf(
            Neon.Violet.copy(alpha = a),
            Neon.Blue.copy(alpha = 0.25f * a),
            Neon.Pink.copy(alpha = a),
            Neon.Violet.copy(alpha = a)
        ),
        center = c
    )
    rotate(degrees = rotDeg, pivot = c) {
        drawOval(
            brush = sweep,
            topLeft = Offset(c.x - s * 1.25f, c.y - s * 0.45f),
            size = Size(s * 2.5f, s * 0.9f),
            style = Stroke(2.5f.dp.toPx())
        )
    }
    rotate(degrees = rotDeg + 55f, pivot = c) {
        drawOval(
            brush = sweep,
            topLeft = Offset(c.x - s * 1.05f, c.y - s * 0.38f),
            size = Size(s * 2.1f, s * 0.76f),
            style = Stroke(1.5f.dp.toPx())
        )
    }
}

/** آیکون گرد (مربع با گوشهٔ گرد) و لوگوی دیافراگم */
private fun DrawScope.drawIcon(c: Offset, s: Float, a: Float, logoA: Float) {
    val tl = Offset(c.x - s / 2f, c.y - s / 2f)
    val br = Offset(tl.x + s, tl.y + s)
    val corner = CornerRadius(s * 0.26f)
    val glowR = s * 1.1f
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Neon.Violet.copy(alpha = 0.45f * a), Neon.Blue.copy(alpha = 0.12f * a), Color.Transparent),
            center = c,
            radius = glowR
        ),
        radius = glowR,
        center = c
    )
    drawRoundRect(
        brush = Brush.linearGradient(listOf(Color(0xFF2A1A7A), Color(0xFF0B0838)), start = tl, end = br),
        topLeft = tl,
        size = Size(s, s),
        cornerRadius = corner,
        alpha = a
    )
    drawRoundRect(
        brush = Brush.linearGradient(listOf(Color(0xFFE879F9), Color(0xFF38BDF8)), start = tl, end = br),
        topLeft = tl,
        size = Size(s, s),
        cornerRadius = corner,
        alpha = a,
        style = Stroke(3.dp.toPx())
    )
    if (logoA > 0f) drawAperture(c, s * 0.30f, logoA)
}

private fun DrawScope.drawAperture(c: Offset, r: Float, a: Float) {
    val pink = Color(0xFFE879F9)
    val blue = Color(0xFF38BDF8)
    for (k in 0 until 6) {
        val a1 = (-PI / 2 + k * PI / 3).toFloat()
        val a2 = a1 + (PI / 3).toFloat()
        val a3 = a1 + (2 * PI / 3).toFloat()
        val blade = Path().apply {
            moveTo(c.x + r * cos(a1), c.y + r * sin(a1))
            lineTo(c.x + r * cos(a2), c.y + r * sin(a2))
            lineTo(c.x + r * 0.38f * cos(a3), c.y + r * 0.38f * sin(a3))
            close()
        }
        drawPath(blade, lerp(pink, blue, k / 5f).copy(alpha = a))
        drawPath(blade, Color(0xFF0B0838).copy(alpha = a), style = Stroke(1.5f.dp.toPx()))
    }
    drawCircle(blue.copy(alpha = 0.7f * a), radius = r, center = c, style = Stroke(2.dp.toPx()))
}
