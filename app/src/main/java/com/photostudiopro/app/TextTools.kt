package com.photostudiopro.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.ui.graphics.Color
import androidx.core.content.res.ResourcesCompat
import kotlin.math.ceil

/** یک متن روی عکس. همهٔ مکان‌ها و اندازه‌ها «نسبت به عکس» هستند تا با هر اندازهٔ عکس درست کار کنند. */
data class TextItem(
    val id: Int,
    val text: String,
    val cx: Float,        // مرکز متن، نسبت به عرض عکس (۰ تا ۱)
    val cy: Float,        // مرکز متن، نسبت به ارتفاع عکس (۰ تا ۱)
    val size: Float,      // اندازهٔ فونت نسبت به عرض عکس
    val rotation: Float,  // درجه
    val color: Int,
    val bold: Boolean,
    val shadow: Boolean
)

/** فونت وزیرمتن برای کشیدن متن روی عکس */
class Typefaces(val regular: Typeface, val bold: Typeface) {
    companion object {
        fun load(context: Context): Typefaces {
            val r = ResourcesCompat.getFont(context, R.font.vazirmatn_regular) ?: Typeface.DEFAULT
            val b = ResourcesCompat.getFont(context, R.font.vazirmatn_bold) ?: Typeface.DEFAULT_BOLD
            return Typefaces(r, b)
        }
    }
}

val TextPalette = listOf(
    Color(0xFFFFFFFF),
    Color(0xFF000000),
    Color(0xFFFFD60A),
    Color(0xFFFF453A),
    Color(0xFFEC4899),
    Color(0xFF8B5CF6),
    Color(0xFF38BDF8),
    Color(0xFF30D158)
)

/**
 * هم پیش‌نمایش و هم ذخیرهٔ نهایی از همین کد استفاده می‌کنند،
 * پس چیزی که روی صفحه می‌بینی دقیقاً همان چیزی است که ذخیره می‌شود.
 * (اتصال حروف و جهت راست‌به‌چپ فارسی را خودِ اندروید درست انجام می‌دهد.)
 */
object TextRenderer {

    private fun layoutFor(item: TextItem, imgW: Int, tf: Typefaces): StaticLayout {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = item.color
            typeface = if (item.bold) tf.bold else tf.regular
            textSize = (item.size * imgW).coerceAtLeast(4f)
            if (item.shadow) {
                setShadowLayer(textSize * 0.08f, textSize * 0.04f, textSize * 0.04f, 0xCC000000.toInt())
            }
        }
        val maxW = (imgW * 0.9f).toInt().coerceAtLeast(1)
        val desired = ceil(Layout.getDesiredWidth(item.text, paint)).toInt().coerceIn(1, maxW)
        return StaticLayout.Builder.obtain(item.text, 0, item.text.length, paint, desired)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(false)
            .build()
    }

    /** عرض و ارتفاع متن بر حسب پیکسلِ عکس (برای انتخاب با لمس) */
    fun measure(item: TextItem, imgW: Int, tf: Typefaces): Pair<Float, Float> {
        val l = layoutFor(item, imgW, tf)
        return l.width.toFloat() to l.height.toFloat()
    }

    fun draw(canvas: Canvas, items: List<TextItem>, imgW: Int, imgH: Int, tf: Typefaces) {
        for (item in items) {
            if (item.text.isBlank()) continue
            val l = layoutFor(item, imgW, tf)
            canvas.save()
            canvas.translate(item.cx * imgW, item.cy * imgH)
            canvas.rotate(item.rotation)
            canvas.translate(-l.width / 2f, -l.height / 2f)
            l.draw(canvas)
            canvas.restore()
        }
    }

    /** متن‌ها را روی یک کپی از عکس می‌کشد (عکس اصلی دست‌نخورده می‌ماند). */
    fun renderOnto(src: Bitmap, items: List<TextItem>, tf: Typefaces): Bitmap {
        if (items.isEmpty()) return src
        val out = src.copy(Bitmap.Config.ARGB_8888, true)
        draw(Canvas(out), items, out.width, out.height, tf)
        return out
    }
}
