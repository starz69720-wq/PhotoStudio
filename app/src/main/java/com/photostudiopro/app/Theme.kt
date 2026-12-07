package com.photostudiopro.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** فونت وزیرمتن؛ فایل‌ها در app/src/main/res/font قرار می‌گیرند */
val VazirFont = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_bold, FontWeight.Bold)
)

/** رنگ‌های نئونی آبی-بنفش برنامه */
object Neon {
    val Bg0 = Color(0xFF05051A)
    val Bg1 = Color(0xFF0D0B3A)
    val Indigo = Color(0xFF4F46E5)
    val Violet = Color(0xFF8B5CF6)
    val Lilac = Color(0xFF818CF8)
    val Blue = Color(0xFF38BDF8)
    val Pink = Color(0xFFEC4899)
    val Gold = Color(0xFFFFC857)
    val Text = Color(0xFFF5F3FF)
    val Muted = Color(0xFFA9A6D6)
}

internal val NeonBorder = Brush.linearGradient(
    listOf(Neon.Violet.copy(alpha = 0.8f), Neon.Blue.copy(alpha = 0.6f))
)

/** ظاهر شیشه‌ای تیره با لبهٔ نئونی */
internal fun Modifier.glass(radius: Dp = 22.dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return this
        .clip(shape)
        .background(
            Brush.linearGradient(listOf(Color(0x26A78BFA), Color(0x0F38BDF8))),
            shape
        )
        .border(1.dp, NeonBorder, shape)
}

/** همهٔ متن‌های برنامه، به دو زبان. برای متن جدید، اینجا یک خط اضافه کن. */
data class Strings(
    val heroTitle: String,
    val heroSub: String,
    val start: String,
    val filters: String,
    val filtersSub: String,
    val advanced: String,
    val advancedSub: String,
    val beauty: String,
    val beautySub: String,
    val templates: String,
    val templatesSub: String,
    val recent: String,
    val seeAll: String,
    val navHome: String,
    val navProjects: String,
    val navTools: String,
    val navSettings: String,
    val comingSoon: String,
    val back: String,
    val undo: String,
    val redo: String,
    val save: String,
    val saved: String,
    val saveFailed: String,
    val permissionNeeded: String,
    val openFailed: String,
    val rotateLeft: String,
    val rotateRight: String,
    val flipH: String,
    val flipV: String,
    val crop: String,
    val adjust: String,
    val apply: String,
    val cancel: String,
    val reset: String,
    val brightness: String,
    val contrast: String,
    val saturation: String,
    val warmth: String,
    val free: String,
    val filterTool: String,
    val strength: String,
    val compare: String,
    val filterNames: List<String>,
    val textTool: String,
    val addText: String,
    val editText: String,
    val delete: String,
    val textHint: String,
    val ok: String,
    val size: String,
    val bold: String,
    val shadow: String
)

val FaStrings = Strings(
    heroTitle = "خلق تصاویر شگفت‌انگیز",
    heroSub = "با ابزارهای حرفه‌ای ویرایش عکس",
    start = "شروع ویرایش",
    filters = "فیلترها و افکت‌ها",
    filtersSub = "تنوع بی‌نظیر افکت‌ها",
    advanced = "تنظیمات پیشرفته",
    advancedSub = "کنترل دقیق تصویر",
    beauty = "زیبایی چهره",
    beautySub = "روتوش و آرایش حرفه‌ای",
    templates = "قالب و کلاژ",
    templatesSub = "ساخت تصاویر خلاقانه",
    recent = "آخرین پروژه‌ها",
    seeAll = "مشاهده همه",
    navHome = "خانه",
    navProjects = "پروژه‌ها",
    navTools = "ابزارها",
    navSettings = "تنظیمات",
    comingSoon = "این بخش به‌زودی اضافه می‌شود",
    back = "بازگشت",
    undo = "بازگردانی",
    redo = "تکرار",
    save = "ذخیره",
    saved = "در گالری ذخیره شد",
    saveFailed = "ذخیره نشد",
    permissionNeeded = "برای ذخیره، اجازهٔ دسترسی لازم است",
    openFailed = "باز کردن عکس ممکن نشد",
    rotateLeft = "چرخش چپ",
    rotateRight = "چرخش راست",
    flipH = "آینه افقی",
    flipV = "آینه عمودی",
    crop = "برش",
    adjust = "تنظیمات",
    apply = "اعمال",
    cancel = "لغو",
    reset = "بازنشانی",
    brightness = "روشنایی",
    contrast = "کنتراست",
    saturation = "اشباع رنگ",
    warmth = "دمای رنگ",
    free = "آزاد",
    filterTool = "فیلتر",
    strength = "شدت",
    compare = "نگه دارید: قبل",
    filterNames = listOf("اصلی", "زنده", "گرم", "سرد", "سیاه‌وسفید", "قدیمی", "سینمایی", "HDR", "محو"),
    textTool = "متن",
    addText = "افزودن متن",
    editText = "ویرایش متن",
    delete = "حذف",
    textHint = "متن خود را بنویسید",
    ok = "تأیید",
    size = "اندازه",
    bold = "ضخیم",
    shadow = "سایه"
)

val EnStrings = Strings(
    heroTitle = "Create stunning images",
    heroSub = "With professional photo editing tools",
    start = "Start Editing",
    filters = "Filters & Effects",
    filtersSub = "Endless effect variety",
    advanced = "Advanced Settings",
    advancedSub = "Precise image control",
    beauty = "Face Beauty",
    beautySub = "Pro retouch & makeup",
    templates = "Templates & Collage",
    templatesSub = "Build creative images",
    recent = "Recent Projects",
    seeAll = "See all",
    navHome = "Home",
    navProjects = "Projects",
    navTools = "Tools",
    navSettings = "Settings",
    comingSoon = "This part is coming soon",
    back = "Back",
    undo = "Undo",
    redo = "Redo",
    save = "Save",
    saved = "Saved to gallery",
    saveFailed = "Could not save",
    permissionNeeded = "Storage permission is needed to save",
    openFailed = "Could not open the photo",
    rotateLeft = "Rotate left",
    rotateRight = "Rotate right",
    flipH = "Flip horizontal",
    flipV = "Flip vertical",
    crop = "Crop",
    adjust = "Adjust",
    apply = "Apply",
    cancel = "Cancel",
    reset = "Reset",
    brightness = "Brightness",
    contrast = "Contrast",
    saturation = "Saturation",
    warmth = "Warmth",
    free = "Free",
    filterTool = "Filter",
    strength = "Strength",
    compare = "Hold: before",
    filterNames = listOf("Original", "Vivid", "Warm", "Cool", "B&W", "Vintage", "Cinematic", "HDR", "Fade"),
    textTool = "Text",
    addText = "Add text",
    editText = "Edit text",
    delete = "Delete",
    textHint = "Type your text",
    ok = "OK",
    size = "Size",
    bold = "Bold",
    shadow = "Shadow"
)
