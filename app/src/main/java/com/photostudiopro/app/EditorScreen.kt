package com.photostudiopro.app

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate as rotateDraw
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.exifinterface.media.ExifInterface
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.graphics.Canvas as AndroidCanvas
import androidx.compose.ui.graphics.ColorMatrix as ComposeColorMatrix

/** عملیات ویرایش. تاریخچه فقط لیستی از این عملیات است (سبک و بدون مصرف زیاد حافظه). */
sealed class EditOp {
    data object RotateLeft : EditOp()
    data object RotateRight : EditOp()
    data object FlipH : EditOp()
    data object FlipV : EditOp()

    /** برش؛ مقادیر نسبت (۰ تا ۱) به عکسِ همان لحظه هستند */
    data class Crop(val l: Float, val t: Float, val r: Float, val b: Float) : EditOp()

    /** تنظیمات رنگ؛ هر مقدار بین -100 تا 100 */
    data class Adjust(
        val brightness: Int,
        val contrast: Int,
        val saturation: Int,
        val warmth: Int
    ) : EditOp() {
        val isZero: Boolean
            get() = brightness == 0 && contrast == 0 && saturation == 0 && warmth == 0
    }

    /** فیلتر آماده؛ id شمارهٔ فیلتر (۰ = بدون فیلتر) و strength بین ۰ تا ۱۰۰ */
    data class Filter(val id: Int, val strength: Int) : EditOp()

    /** همهٔ متن‌های روی عکس (آخرین مورد همیشه وضعیت فعلی است) */
    data class Texts(val items: List<TextItem>) : EditOp()
}

object ImageIO {
    private const val MAX_SIDE = 2560

    /** عکس را با کوچک‌کردن امن (برای گوشی‌های ضعیف) و اصلاح چرخش EXIF می‌خواند. */
    fun load(context: Context, uri: Uri): Bitmap? {
        return try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) sample *= 2
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return null

            val orientation = try {
                resolver.openInputStream(uri)?.use {
                    ExifInterface(it).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL
            } catch (e: Exception) {
                ExifInterface.ORIENTATION_NORMAL
            }

            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    matrix.postRotate(90f)
                    matrix.postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    matrix.postRotate(-90f)
                    matrix.postScale(-1f, 1f)
                }
            }
            var bmp = decoded
            if (!matrix.isIdentity) {
                bmp = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
                if (bmp !== decoded) decoded.recycle()
            }
            val side = maxOf(bmp.width, bmp.height)
            if (side > MAX_SIDE) {
                val k = MAX_SIDE.toFloat() / side
                val scaled = Bitmap.createScaledBitmap(
                    bmp,
                    (bmp.width * k).toInt().coerceAtLeast(1),
                    (bmp.height * k).toInt().coerceAtLeast(1),
                    true
                )
                if (scaled !== bmp) bmp.recycle()
                bmp = scaled
            }
            bmp
        } catch (e: Exception) {
            null
        } catch (e: OutOfMemoryError) {
            null
        }
    }

    /** چرخش، آینه و برش را به ترتیب روی عکس اصلی اعمال می‌کند (تنظیمات رنگ جدا اعمال می‌شود). */
    fun applyOps(src: Bitmap, ops: List<EditOp>): Bitmap {
        var bmp = src
        val m = Matrix()
        var pending = false

        fun flush() {
            if (pending) {
                bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
                m.reset()
                pending = false
            }
        }

        for (op in ops) {
            when (op) {
                is EditOp.RotateLeft -> { m.postRotate(-90f); pending = true }
                is EditOp.RotateRight -> { m.postRotate(90f); pending = true }
                is EditOp.FlipH -> { m.postScale(-1f, 1f); pending = true }
                is EditOp.FlipV -> { m.postScale(1f, -1f); pending = true }
                is EditOp.Crop -> {
                    flush()
                    val x = (op.l * bmp.width).toInt().coerceIn(0, bmp.width - 1)
                    val y = (op.t * bmp.height).toInt().coerceIn(0, bmp.height - 1)
                    val w = ((op.r - op.l) * bmp.width).toInt().coerceIn(1, bmp.width - x)
                    val h = ((op.b - op.t) * bmp.height).toInt().coerceIn(1, bmp.height - y)
                    bmp = Bitmap.createBitmap(bmp, x, y, w, h)
                }
                is EditOp.Adjust -> Unit
                is EditOp.Filter -> Unit
                is EditOp.Texts -> Unit
            }
        }
        flush()
        return bmp
    }

    /** ماتریس رنگ: روشنایی، کنتراست، اشباع و دمای رنگ */
    fun colorMatrixFor(a: EditOp.Adjust): ColorMatrix {
        val cm = ColorMatrix()
        cm.setSaturation((1f + a.saturation / 100f).coerceIn(0f, 2f))
        val s = 1f + a.contrast / 100f * 0.6f
        val t = 128f * (1f - s) + a.brightness / 100f * 80f
        cm.postConcat(
            ColorMatrix(
                floatArrayOf(
                    s, 0f, 0f, 0f, t,
                    0f, s, 0f, 0f, t,
                    0f, 0f, s, 0f, t,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        val w = a.warmth / 100f * 35f
        cm.postConcat(
            ColorMatrix(
                floatArrayOf(
                    1f, 0f, 0f, 0f, w,
                    0f, 1f, 0f, 0f, 0f,
                    0f, 0f, 1f, 0f, -w,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        return cm
    }

    /** ماتریس نهایی رنگ = فیلتر + تنظیمات رنگ (اگر هیچ‌کدام نبود null) */
    fun finalMatrix(f: EditOp.Filter?, a: EditOp.Adjust?): ColorMatrix? {
        val hasFilter = f != null && f.id != 0 && f.strength > 0
        val hasAdjust = a != null && !a.isZero
        if (!hasFilter && !hasAdjust) return null
        val cm = ColorMatrix()
        if (f != null && hasFilter) cm.postConcat(Filters.blended(f.id, f.strength))
        if (a != null && hasAdjust) cm.postConcat(colorMatrixFor(a))
        return cm
    }

    /** ماتریس رنگ را روی خودِ عکس اعمال می‌کند (برای ذخیره). */
    fun applyColor(src: Bitmap, cm: ColorMatrix?): Bitmap {
        if (cm == null) return src
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        paint.colorFilter = ColorMatrixColorFilter(cm)
        AndroidCanvas(out).drawBitmap(src, 0f, 0f, paint)
        return out
    }

    /** ذخیره در گالری (پوشهٔ Pictures/PhotoStudioPro) با فرمت JPEG. */
    fun saveToGallery(context: Context, bmp: Bitmap): Boolean {
        return try {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "PhotoStudioPro_${System.currentTimeMillis()}.jpg")
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= 29) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/PhotoStudioPro")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return false
            val ok = resolver.openOutputStream(uri)?.use {
                bmp.compress(Bitmap.CompressFormat.JPEG, 95, it)
            } ?: false
            if (!ok) return false
            if (Build.VERSION.SDK_INT >= 29) {
                val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
                resolver.update(uri, done, null, null)
            }
            true
        } catch (e: Exception) {
            false
        }
    }
}

/** فیلترهای آماده (هر فیلتر یک ماتریس رنگ است؛ شدت با ترکیب با حالت اصلی تنظیم می‌شود) */
object Filters {
    const val COUNT = 9

    private fun sat(s: Float) = ColorMatrix().apply { setSaturation(s) }

    private fun con(c: Float, b: Float = 0f): ColorMatrix {
        val t = 128f * (1f - c) + b
        return ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, t,
                0f, c, 0f, 0f, t,
                0f, 0f, c, 0f, t,
                0f, 0f, 0f, 1f, 0f
            )
        )
    }

    private fun tint(r: Float, g: Float, b: Float) = ColorMatrix(
        floatArrayOf(
            1f, 0f, 0f, 0f, r,
            0f, 1f, 0f, 0f, g,
            0f, 0f, 1f, 0f, b,
            0f, 0f, 0f, 1f, 0f
        )
    )

    private fun chain(vararg ms: ColorMatrix): ColorMatrix {
        val out = ColorMatrix()
        ms.forEach { out.postConcat(it) }
        return out
    }

    private val sepia = ColorMatrix(
        floatArrayOf(
            0.393f, 0.769f, 0.189f, 0f, 0f,
            0.349f, 0.686f, 0.168f, 0f, 0f,
            0.272f, 0.534f, 0.131f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    )

    fun matrix(id: Int): ColorMatrix = when (id) {
        1 -> chain(sat(1.45f), con(1.12f))
        2 -> chain(sat(1.1f), tint(18f, 6f, -22f), con(1.05f))
        3 -> chain(sat(1.05f), tint(-18f, 0f, 22f), con(1.05f))
        4 -> chain(sat(0f), con(1.2f, 4f))
        5 -> chain(sepia, con(0.88f, 12f), tint(6f, 0f, -6f))
        6 -> chain(sat(0.88f), con(1.2f), tint(8f, 0f, 14f))
        7 -> chain(sat(1.35f), con(1.3f, -6f))
        8 -> chain(sat(0.8f), con(0.82f, 22f))
        else -> ColorMatrix()
    }

    /** ترکیب خطی بین «بدون فیلتر» و فیلتر کامل، با شدت ۰ تا ۱۰۰ */
    fun blended(id: Int, strength: Int): ColorMatrix {
        val a = ColorMatrix().array
        val b = matrix(id).array
        val k = strength.coerceIn(0, 100) / 100f
        return ColorMatrix(FloatArray(20) { a[it] + (b[it] - a[it]) * k })
    }
}

private enum class ToolMode { None, Crop, Adjust, Filter, Text }

private data class TextDialogState(val id: Int?, val initial: String)

private data class CropRect(val l: Float, val t: Float, val r: Float, val b: Float)

private val FullCrop = CropRect(0f, 0f, 1f, 1f)
private val ZeroAdjust = EditOp.Adjust(0, 0, 0, 0)
private val FilterNone = EditOp.Filter(0, 100)

/** مستطیلی که عکس (با حالت Fit) داخل کادر اشغال می‌کند */
private fun fitRect(boxW: Float, boxH: Float, iw: Int, ih: Int): Rect {
    val sc = min(boxW / iw, boxH / ih)
    val dw = iw * sc
    val dh = ih * sc
    val l = (boxW - dw) / 2f
    val t = (boxH - dh) / 2f
    return Rect(l, t, l + dw, t + dh)
}

@Composable
fun EditorScreen(s: Strings, original: Bitmap, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val typefaces = remember { Typefaces.load(context) }

    var ops by remember { mutableStateOf(emptyList<EditOp>()) }
    var undone by remember { mutableStateOf(emptyList<EditOp>()) }
    var saving by remember { mutableStateOf(false) }
    var mode by remember { mutableStateOf(ToolMode.None) }
    var crop by remember { mutableStateOf(FullCrop) }
    var ratio by remember { mutableStateOf<Float?>(null) }
    var tempAdjust by remember { mutableStateOf(ZeroAdjust) }
    var tempFilter by remember { mutableStateOf(FilterNone) }
    var showOriginal by remember { mutableStateOf(false) }
    var texts by remember { mutableStateOf(emptyList<TextItem>()) }
    var selectedId by remember { mutableStateOf<Int?>(null) }
    var textDialog by remember { mutableStateOf<TextDialogState?>(null) }
    var nextTextId by remember { mutableStateOf(1) }

    val current = remember(original, ops) { ImageIO.applyOps(original, ops) }
    val shown = remember(current) { current.asImageBitmap() }
    val committedAdjust = remember(ops) { ops.lastOrNull { it is EditOp.Adjust } as? EditOp.Adjust }
    val committedFilter = remember(ops) { ops.lastOrNull { it is EditOp.Filter } as? EditOp.Filter }
    val committedTexts = remember(ops) {
        (ops.lastOrNull { it is EditOp.Texts } as? EditOp.Texts)?.items ?: emptyList()
    }
    val shownTexts = if (mode == ToolMode.Text) texts else committedTexts
    val previewAdjust = if (mode == ToolMode.Adjust) tempAdjust else committedAdjust
    val previewFilter = if (mode == ToolMode.Filter) tempFilter else committedFilter
    val effectMatrix = remember(previewFilter, previewAdjust) {
        ImageIO.finalMatrix(previewFilter, previewAdjust)
    }
    val hasEffect = effectMatrix != null
    val colorFilter = remember(effectMatrix, showOriginal) {
        if (showOriginal) null
        else effectMatrix?.let { ColorFilter.colorMatrix(ComposeColorMatrix(it.array)) }
    }
    val idle = mode == ToolMode.None

    BackHandler {
        if (mode != ToolMode.None) mode = ToolMode.None else onBack()
    }

    fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()

    fun addOp(op: EditOp) {
        ops = ops + op
        undone = emptyList()
    }

    fun doSave() {
        if (saving) return
        saving = true
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                val colored = ImageIO.applyColor(current, ImageIO.finalMatrix(committedFilter, committedAdjust))
                ImageIO.saveToGallery(context, TextRenderer.renderOnto(colored, committedTexts, typefaces))
            }
            saving = false
            toast(if (ok) s.saved else s.saveFailed)
        }
    }

    val permission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) doSave() else toast(s.permissionNeeded)
    }

    fun onSaveClick() {
        val needsPermission = Build.VERSION.SDK_INT < 29 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED
        if (needsPermission) permission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE) else doSave()
    }

    // ---------- منطق برش ----------
    fun resizeCrop(ax: Float, ay: Float, mx: Float, my: Float) {
        val iw = current.width.toFloat()
        val ih = current.height.toFloat()
        val minS = 0.08f
        var w = abs(mx - ax)
        var h = abs(my - ay)
        val rt = ratio
        val maxW = if (mx < ax) ax else 1f - ax
        val maxH = if (my < ay) ay else 1f - ay
        if (rt != null) {
            h = w * iw / (ih * rt)
            if (h > maxH) { h = maxH; w = h * ih * rt / iw }
            if (w > maxW) { w = maxW; h = w * iw / (ih * rt) }
            if (w < minS) { w = minS; h = w * iw / (ih * rt) }
        } else {
            w = w.coerceIn(minS, maxOf(minS, maxW))
            h = h.coerceIn(minS, maxOf(minS, maxH))
        }
        val nx = if (mx < ax) ax - w else ax + w
        val ny = if (my < ay) ay - h else ay + h
        crop = CropRect(
            minOf(ax, nx).coerceIn(0f, 1f),
            minOf(ay, ny).coerceIn(0f, 1f),
            maxOf(ax, nx).coerceIn(0f, 1f),
            maxOf(ay, ny).coerceIn(0f, 1f)
        )
    }

    // m: 1=بالا-چپ، 2=بالا-راست، 3=پایین-چپ، 4=پایین-راست، 5=جابه‌جایی
    fun dragCrop(m: Int, dx: Float, dy: Float) {
        val c = crop
        if (m == 5) {
            val w = c.r - c.l
            val h = c.b - c.t
            val nl = (c.l + dx).coerceIn(0f, 1f - w)
            val nt = (c.t + dy).coerceIn(0f, 1f - h)
            crop = CropRect(nl, nt, nl + w, nt + h)
            return
        }
        val movingX = if (m == 1 || m == 3) c.l else c.r
        val movingY = if (m == 1 || m == 2) c.t else c.b
        val ax = if (m == 1 || m == 3) c.r else c.l
        val ay = if (m == 1 || m == 2) c.b else c.t
        resizeCrop(ax, ay, (movingX + dx).coerceIn(0f, 1f), (movingY + dy).coerceIn(0f, 1f))
    }

    fun setRatio(rt: Float?) {
        ratio = rt
        if (rt != null) {
            val ia = current.width.toFloat() / current.height
            val w = if (rt >= ia) 1f else rt / ia
            val h = if (rt >= ia) ia / rt else 1f
            crop = CropRect((1f - w) / 2f, (1f - h) / 2f, (1f + w) / 2f, (1f + h) / 2f)
        }
    }

    textDialog?.let { d ->
        TextInputDialog(
            s = s,
            initial = d.initial,
            onDismiss = { textDialog = null },
            onConfirm = { str ->
                if (d.id == null) {
                    val item = TextItem(nextTextId, str, 0.5f, 0.5f, 0.08f, 0f, 0xFFFFFFFF.toInt(), true, true)
                    nextTextId += 1
                    texts = texts + item
                    selectedId = item.id
                } else {
                    texts = texts.map { if (it.id == d.id) it.copy(text = str) else it }
                }
                textDialog = null
            }
        )
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Neon.Bg0, Neon.Bg1, Neon.Bg0)))
    ) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RoundButton(Icons.AutoMirrored.Filled.ArrowBack, s.back, true) { onBack() }
                Spacer(Modifier.weight(1f))
                RoundButton(Icons.AutoMirrored.Filled.Undo, s.undo, idle && ops.isNotEmpty()) {
                    undone = undone + ops.last()
                    ops = ops.dropLast(1)
                }
                RoundButton(Icons.AutoMirrored.Filled.Redo, s.redo, idle && undone.isNotEmpty()) {
                    ops = ops + undone.last()
                    undone = undone.dropLast(1)
                }
                SaveButton(s.save, saving, idle) { onSaveClick() }
            }

            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .glass(20.dp)
                    .padding(6.dp)
            ) {
                Image(
                    bitmap = shown,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    colorFilter = colorFilter,
                    modifier = Modifier.fillMaxSize()
                )
                Canvas(
                    Modifier
                        .fillMaxSize()
                        .then(
                            if (mode == ToolMode.Text) {
                                Modifier
                                    .pointerInput(current) {
                                        detectTapGestures(onTap = { pos ->
                                            val r = fitRect(size.width.toFloat(), size.height.toFloat(), current.width, current.height)
                                            val ix = (pos.x - r.left) / r.width * current.width
                                            val iy = (pos.y - r.top) / r.height * current.height
                                            val pad = current.width * 0.03f
                                            val hit = texts.lastOrNull { t ->
                                                val (w, h) = TextRenderer.measure(t, current.width, typefaces)
                                                val dx = ix - t.cx * current.width
                                                val dy = iy - t.cy * current.height
                                                val a = Math.toRadians(-t.rotation.toDouble())
                                                val lx = dx * cos(a) - dy * sin(a)
                                                val ly = dx * sin(a) + dy * cos(a)
                                                abs(lx) <= w / 2 + pad && abs(ly) <= h / 2 + pad
                                            }
                                            selectedId = hit?.id
                                        })
                                    }
                                    .pointerInput(current) {
                                        detectTransformGestures { _, pan, zoom, rot ->
                                            val id = selectedId
                                            if (id != null) {
                                                val r = fitRect(size.width.toFloat(), size.height.toFloat(), current.width, current.height)
                                                texts = texts.map {
                                                    if (it.id == id) {
                                                        it.copy(
                                                            cx = (it.cx + pan.x / r.width).coerceIn(0f, 1f),
                                                            cy = (it.cy + pan.y / r.height).coerceIn(0f, 1f),
                                                            size = (it.size * zoom).coerceIn(0.02f, 0.4f),
                                                            rotation = it.rotation + rot
                                                        )
                                                    } else it
                                                }
                                            }
                                        }
                                    }
                            } else Modifier
                        )
                ) {
                    val r = fitRect(size.width, size.height, current.width, current.height)
                    drawIntoCanvas { c ->
                        val nc = c.nativeCanvas
                        nc.save()
                        nc.translate(r.left, r.top)
                        nc.scale(r.width / current.width, r.height / current.height)
                        TextRenderer.draw(nc, shownTexts, current.width, current.height, typefaces)
                        nc.restore()
                    }
                    val sel = if (mode == ToolMode.Text) texts.firstOrNull { it.id == selectedId } else null
                    if (sel != null) {
                        val (w, h) = TextRenderer.measure(sel, current.width, typefaces)
                        val k = r.width / current.width
                        val cxv = r.left + sel.cx * r.width
                        val cyv = r.top + sel.cy * r.height
                        val padPx = 6.dp.toPx()
                        rotateDraw(sel.rotation, pivot = Offset(cxv, cyv)) {
                            drawRect(
                                Color.White,
                                Offset(cxv - w * k / 2 - padPx, cyv - h * k / 2 - padPx),
                                Size(w * k + padPx * 2, h * k + padPx * 2),
                                style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)))
                            )
                        }
                    }
                }
                if (hasEffect && mode != ToolMode.Crop) {
                    Row(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .clip(CircleShape)
                            .background(Color(0x99000000))
                            .pointerInput(Unit) {
                                detectTapGestures(onPress = {
                                    showOriginal = true
                                    tryAwaitRelease()
                                    showOriginal = false
                                })
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Compare, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.compare, color = Color.White, fontSize = 12.sp)
                    }
                }
                if (mode == ToolMode.Crop) {
                    Canvas(
                        Modifier
                            .fillMaxSize()
                            .pointerInput(current) {
                                var dragMode = 0
                                detectDragGestures(
                                    onDragStart = { pos ->
                                        val r = fitRect(size.width.toFloat(), size.height.toFloat(), current.width, current.height)
                                        val th = 44.dp.toPx()
                                        val c = crop
                                        val xl = r.left + c.l * r.width
                                        val xr = r.left + c.r * r.width
                                        val yt = r.top + c.t * r.height
                                        val yb = r.top + c.b * r.height
                                        fun near(x: Float, y: Float): Boolean {
                                            val dx = pos.x - x
                                            val dy = pos.y - y
                                            return dx * dx + dy * dy <= th * th
                                        }
                                        dragMode = when {
                                            near(xl, yt) -> 1
                                            near(xr, yt) -> 2
                                            near(xl, yb) -> 3
                                            near(xr, yb) -> 4
                                            pos.x in xl..xr && pos.y in yt..yb -> 5
                                            else -> 0
                                        }
                                    },
                                    onDrag = { change, amount ->
                                        if (dragMode != 0) {
                                            change.consume()
                                            val r = fitRect(size.width.toFloat(), size.height.toFloat(), current.width, current.height)
                                            dragCrop(dragMode, amount.x / r.width, amount.y / r.height)
                                        }
                                    }
                                )
                            }
                    ) {
                        val r = fitRect(size.width, size.height, current.width, current.height)
                        val c = crop
                        val x0 = r.left + c.l * r.width
                        val x1 = r.left + c.r * r.width
                        val y0 = r.top + c.t * r.height
                        val y1 = r.top + c.b * r.height
                        val dim = Color.Black.copy(alpha = 0.55f)
                        drawRect(dim, Offset(r.left, r.top), Size(r.width, y0 - r.top))
                        drawRect(dim, Offset(r.left, y1), Size(r.width, r.bottom - y1))
                        drawRect(dim, Offset(r.left, y0), Size(x0 - r.left, y1 - y0))
                        drawRect(dim, Offset(x1, y0), Size(r.right - x1, y1 - y0))
                        drawRect(Color.White, Offset(x0, y0), Size(x1 - x0, y1 - y0), style = Stroke(2.dp.toPx()))
                        for (i in 1..2) {
                            val gx = x0 + (x1 - x0) * i / 3f
                            val gy = y0 + (y1 - y0) * i / 3f
                            drawLine(Color.White.copy(alpha = 0.35f), Offset(gx, y0), Offset(gx, y1), strokeWidth = 1.dp.toPx())
                            drawLine(Color.White.copy(alpha = 0.35f), Offset(x0, gy), Offset(x1, gy), strokeWidth = 1.dp.toPx())
                        }
                        listOf(Offset(x0, y0), Offset(x1, y0), Offset(x0, y1), Offset(x1, y1)).forEach {
                            drawCircle(Color.White, radius = 8.dp.toPx(), center = it)
                            drawCircle(Neon.Violet, radius = 5.dp.toPx(), center = it)
                        }
                    }
                }
            }

            when (mode) {
                ToolMode.None -> {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .glass(24.dp)
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 8.dp)
                    ) {
                        ToolButton(Icons.Filled.Crop, s.crop, Modifier.width(72.dp)) {
                            crop = FullCrop
                            ratio = null
                            mode = ToolMode.Crop
                        }
                        ToolButton(Icons.Filled.Tune, s.adjust, Modifier.width(72.dp)) {
                            tempAdjust = committedAdjust ?: ZeroAdjust
                            mode = ToolMode.Adjust
                        }
                        ToolButton(Icons.Filled.AutoFixHigh, s.filterTool, Modifier.width(72.dp)) {
                            tempFilter = committedFilter ?: FilterNone
                            mode = ToolMode.Filter
                        }
                        ToolButton(Icons.Filled.TextFields, s.textTool, Modifier.width(72.dp)) {
                            texts = committedTexts
                            selectedId = null
                            nextTextId = (committedTexts.maxOfOrNull { it.id } ?: 0) + 1
                            mode = ToolMode.Text
                        }
                        ToolButton(Icons.Filled.RotateLeft, s.rotateLeft, Modifier.width(72.dp)) { addOp(EditOp.RotateLeft) }
                        ToolButton(Icons.Filled.RotateRight, s.rotateRight, Modifier.width(72.dp)) { addOp(EditOp.RotateRight) }
                        ToolButton(Icons.Filled.Flip, s.flipH, Modifier.width(72.dp)) { addOp(EditOp.FlipH) }
                        ToolButton(Icons.Filled.Flip, s.flipV, Modifier.width(72.dp), 90f) { addOp(EditOp.FlipV) }
                    }
                }

                ToolMode.Crop -> {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .glass(24.dp)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val presets = listOf<Pair<String, Float?>>(
                                s.free to null,
                                "1:1" to 1f,
                                "4:3" to 4f / 3f,
                                "3:4" to 3f / 4f,
                                "16:9" to 16f / 9f,
                                "9:16" to 9f / 16f
                            )
                            presets.forEach { (label, value) ->
                                Chip(label, ratio == value) { setRatio(value) }
                            }
                        }
                        ActionBar(s.cancel, s.apply, { mode = ToolMode.None }) {
                            val c = crop
                            val changed = c.l > 0.001f || c.t > 0.001f || c.r < 0.999f || c.b < 0.999f
                            if (changed) addOp(EditOp.Crop(c.l, c.t, c.r, c.b))
                            mode = ToolMode.None
                        }
                    }
                }

                ToolMode.Text -> {
                    TextPanel(
                        s = s,
                        selected = texts.firstOrNull { it.id == selectedId },
                        onAdd = { textDialog = TextDialogState(null, "") },
                        onEditText = {
                            texts.firstOrNull { it.id == selectedId }?.let { textDialog = TextDialogState(it.id, it.text) }
                        },
                        onDelete = {
                            texts = texts.filter { it.id != selectedId }
                            selectedId = null
                        },
                        onChange = { upd -> texts = texts.map { if (it.id == upd.id) upd else it } },
                        onCancel = { mode = ToolMode.None },
                        onApply = {
                            if (texts != committedTexts) addOp(EditOp.Texts(texts))
                            mode = ToolMode.None
                        }
                    )
                }

                ToolMode.Filter -> {
                    FilterPanel(s, current, tempFilter, { tempFilter = it }, { mode = ToolMode.None }) {
                        if (tempFilter != (committedFilter ?: FilterNone)) addOp(tempFilter)
                        mode = ToolMode.None
                    }
                }

                ToolMode.Adjust -> {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .glass(24.dp)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        AdjustRow(s.brightness, tempAdjust.brightness) { tempAdjust = tempAdjust.copy(brightness = it) }
                        AdjustRow(s.contrast, tempAdjust.contrast) { tempAdjust = tempAdjust.copy(contrast = it) }
                        AdjustRow(s.saturation, tempAdjust.saturation) { tempAdjust = tempAdjust.copy(saturation = it) }
                        AdjustRow(s.warmth, tempAdjust.warmth) { tempAdjust = tempAdjust.copy(warmth = it) }
                        Spacer(Modifier.padding(top = 4.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PillButton(s.cancel, false, Modifier.weight(1f)) { mode = ToolMode.None }
                            PillButton(s.reset, false, Modifier.weight(1f)) { tempAdjust = ZeroAdjust }
                            PillButton(s.apply, true, Modifier.weight(1f)) {
                                if (tempAdjust != (committedAdjust ?: ZeroAdjust)) addOp(tempAdjust)
                                mode = ToolMode.None
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoundButton(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(42.dp).glass(21.dp).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (enabled) Neon.Text else Neon.Muted.copy(alpha = 0.4f),
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun SaveButton(label: String, saving: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(Brush.horizontalGradient(listOf(Neon.Indigo, Neon.Violet, Neon.Blue)))
            .clickable(enabled = enabled && !saving, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (saving) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = Color.White
            )
        } else {
            Icon(Icons.Filled.Save, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(6.dp))
        Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

@Composable
private fun ToolButton(
    icon: ImageVector,
    label: String,
    modifier: Modifier,
    rotation: Float = 0f,
    onClick: () -> Unit
) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = Neon.Blue,
            modifier = Modifier.size(24.dp).rotate(rotation)
        )
        Text(label, color = Neon.Text, fontSize = 10.sp, maxLines = 2, textAlign = TextAlign.Center)
    }
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(CircleShape)
            .background(if (selected) Neon.Violet.copy(alpha = 0.55f) else Color(0x22FFFFFF))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Neon.Text, fontSize = 13.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
private fun PillButton(label: String, primary: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(CircleShape)
            .background(
                if (primary) Brush.horizontalGradient(listOf(Neon.Indigo, Neon.Violet, Neon.Blue))
                else Brush.horizontalGradient(listOf(Color(0x22FFFFFF), Color(0x22FFFFFF)))
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

@Composable
private fun ActionBar(cancel: String, apply: String, onCancel: () -> Unit, onApply: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PillButton(cancel, false, Modifier.weight(1f), onCancel)
        PillButton(apply, true, Modifier.weight(1f), onApply)
    }
}

@Composable
private fun AdjustRow(label: String, value: Int, min: Float = -100f, max: Float = 100f, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Neon.Text, fontSize = 12.sp, modifier = Modifier.width(78.dp))
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.toInt()) },
            valueRange = min..max,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
                thumbColor = Neon.Blue,
                activeTrackColor = Neon.Violet,
                inactiveTrackColor = Color(0x33FFFFFF)
            )
        )
        Text(
            "$value",
            color = Neon.Muted,
            fontSize = 12.sp,
            modifier = Modifier.width(36.dp),
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun FilterPanel(
    s: Strings,
    current: Bitmap,
    temp: EditOp.Filter,
    onTemp: (EditOp.Filter) -> Unit,
    onCancel: () -> Unit,
    onApply: () -> Unit
) {
    val thumb = remember(current) {
        val k = 160f / maxOf(current.width, current.height)
        Bitmap.createScaledBitmap(
            current,
            maxOf(1, (current.width * k).toInt()),
            maxOf(1, (current.height * k).toInt()),
            true
        ).asImageBitmap()
    }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .glass(24.dp)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            for (i in 0 until Filters.COUNT) {
                val cf = remember(i) {
                    ColorFilter.colorMatrix(ComposeColorMatrix(Filters.blended(i, 100).array))
                }
                FilterThumb(thumb, s.filterNames.getOrElse(i) { "" }, temp.id == i, cf) {
                    onTemp(temp.copy(id = i))
                }
            }
        }
        if (temp.id != 0) {
            AdjustRow(s.strength, temp.strength, 0f) { onTemp(temp.copy(strength = it)) }
        }
        ActionBar(s.cancel, s.apply, onCancel, onApply)
    }
}

@Composable
private fun FilterThumb(
    image: ImageBitmap,
    name: String,
    selected: Boolean,
    filter: ColorFilter,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier.clip(shape).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(68.dp)
                .clip(shape)
                .border(2.dp, if (selected) Neon.Blue else Color.Transparent, shape)
        ) {
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = filter,
                modifier = Modifier.fillMaxSize()
            )
        }
        Text(
            name,
            color = if (selected) Neon.Text else Neon.Muted,
            fontSize = 11.sp,
            maxLines = 1,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun TextPanel(
    s: Strings,
    selected: TextItem?,
    onAdd: () -> Unit,
    onEditText: () -> Unit,
    onDelete: () -> Unit,
    onChange: (TextItem) -> Unit,
    onCancel: () -> Unit,
    onApply: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .glass(24.dp)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton(s.addText, true, Modifier.weight(1f), onAdd)
            if (selected != null) {
                PillButton(s.editText, false, Modifier.weight(1f), onEditText)
                PillButton(s.delete, false, Modifier.weight(1f), onDelete)
            }
        }
        if (selected != null) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextPalette.forEach { c ->
                    val isSel = selected.color == c.toArgb()
                    Box(
                        Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(if (isSel) 3.dp else 1.dp, if (isSel) Neon.Blue else Color(0x66FFFFFF), CircleShape)
                            .clickable { onChange(selected.copy(color = c.toArgb())) }
                    )
                }
                Chip(s.bold, selected.bold) { onChange(selected.copy(bold = !selected.bold)) }
                Chip(s.shadow, selected.shadow) { onChange(selected.copy(shadow = !selected.shadow)) }
            }
            AdjustRow(s.size, (selected.size * 100f).roundToInt(), 2f, 30f) {
                onChange(selected.copy(size = it / 100f))
            }
        }
        ActionBar(s.cancel, s.apply, onCancel, onApply)
    }
}

@Composable
private fun TextInputDialog(
    s: Strings,
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Neon.Bg1,
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                placeholder = { Text(s.textHint, color = Neon.Muted) },
                textStyle = TextStyle(color = Neon.Text, fontSize = 16.sp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Neon.Text,
                    unfocusedTextColor = Neon.Text,
                    cursorColor = Neon.Blue,
                    focusedBorderColor = Neon.Violet,
                    unfocusedBorderColor = Neon.Muted
                ),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Text(
                s.ok,
                color = Neon.Blue,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { if (value.isNotBlank()) onConfirm(value.trim()) }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            )
        },
        dismissButton = {
            Text(
                s.cancel,
                color = Neon.Muted,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    )
}
