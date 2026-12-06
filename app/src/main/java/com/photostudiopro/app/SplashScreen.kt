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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import kotlin.math.PI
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

private fun smooth(x: Float): Float = x * x * (3f - 2f * x)

/**
 * اسپلش ستاره: همان حال‌وهوای گیف (آسمان شب، ستارهٔ درخشان آبی-بنفش با پرتوهای ضربدری).
 * همه‌چیز با Canvas کشیده می‌شود (بدون فایل گیف، بدون blur)، پس سبک و روان است.
 * طول انیمیشن = ۱۰ ثانیه.
 */
@Composable
fun StarSplash(
    durationMillis: Int = 10_000,
    onFinished: () -> Unit
) {
    val progress = remember { Animatable(0f) }

    val sparks = remember {
        val rnd = Random(7)
        List(48) {
            Spark(
                x = rnd.nextFloat(),
                y = rnd.nextFloat(),
                radius = 0.6f + rnd.nextFloat() * 1.4f,
                phase = rnd.nextFloat(),
                warm = rnd.nextInt(5) == 0
            )
        }
    }

    // چشمک ستاره‌ها: هر ۳ ثانیه یک دور
    val twinkle = rememberInfiniteTransition(label = "twinkle").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3000, easing = LinearEasing)),
        label = "twinkleValue"
    )

    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(durationMillis, easing = LinearEasing))
        onFinished()
    }

    Canvas(Modifier.fillMaxSize().background(Neon.Bg0)) {
        // مقدارها فقط اینجا (هنگام کشیدن) خوانده می‌شوند تا صفحه دوباره ساخته نشود.
        val p = progress.value
        val t = twinkle.value
        val twoPi = (2.0 * PI).toFloat()

        val w = size.width
        val h = size.height
        val m = min(w, h)
        val c = Offset(w * 0.5f, h * 0.48f)

        val appear = smooth((p / 0.12f).coerceIn(0f, 1f)) // ظاهرشدن در ۱٫۲ ثانیهٔ اول
        val grow = smooth(p)                               // رشد آرام در تمام ۱۰ ثانیه
        val breathe = 0.5f + 0.5f * sin(t * twoPi)         // نفس‌کشیدن نور

        // ستاره‌های ریز
        sparks.forEach { sp ->
            val tw = 0.35f + 0.65f * (0.5f + 0.5f * sin((t + sp.phase) * twoPi))
            val base = if (sp.warm) Color(0xFFFFD6A5) else Color(0xFFBFD4FF)
            drawCircle(
                color = base.copy(alpha = (0.8f * tw * appear).coerceIn(0f, 1f)),
                radius = sp.radius.dp.toPx(),
                center = Offset(sp.x * w, sp.y * h)
            )
        }

        // هالهٔ آبی-بنفش
        val haloR = m * (0.22f + 0.28f * grow) * (0.96f + 0.04f * breathe)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Neon.Indigo.copy(alpha = 0.55f * appear),
                    Neon.Violet.copy(alpha = 0.18f * appear),
                    Color.Transparent
                ),
                center = c,
                radius = haloR
            ),
            radius = haloR,
            center = c
        )

        // پرتوهای ضربدری
        val rayLen = m * (0.18f + 0.42f * grow) * (0.94f + 0.06f * breathe)
        val rayColor = Color(0xFFB8A8FF).copy(alpha = 0.9f * appear)
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, rayColor, Color.Transparent),
                startX = c.x - rayLen,
                endX = c.x + rayLen
            ),
            start = Offset(c.x - rayLen, c.y),
            end = Offset(c.x + rayLen, c.y),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
        val vLen = rayLen * 0.8f
        drawLine(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, rayColor, Color.Transparent),
                startY = c.y - vLen,
                endY = c.y + vLen
            ),
            start = Offset(c.x, c.y - vLen),
            end = Offset(c.x, c.y + vLen),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )

        // هستهٔ سفید ستاره
        val coreR = m * (0.012f + 0.02f * grow) * (1f + 0.15f * breathe)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = appear),
                    Color(0xFF9CC4FF).copy(alpha = 0.6f * appear),
                    Color.Transparent
                ),
                center = c,
                radius = coreR * 4f
            ),
            radius = coreR * 4f,
            center = c
        )
        drawCircle(color = Color.White.copy(alpha = appear), radius = coreR, center = c)

        // محو شدن نرم در ۰٫۶ ثانیهٔ آخر
        val out = ((p - 0.94f) / 0.06f).coerceIn(0f, 1f)
        if (out > 0f) drawRect(Neon.Bg0.copy(alpha = out))
    }
}
