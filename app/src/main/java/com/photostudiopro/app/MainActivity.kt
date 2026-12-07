package com.photostudiopro.app

import android.graphics.Bitmap
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * true  = هر بار که برنامه باز می‌شود زبان را بپرسد
 * false = فقط بار اول بپرسد و بعد یادش بماند
 */
private const val ALWAYS_ASK_LANGUAGE = false

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val prefs = getSharedPreferences("photo_studio_pro", MODE_PRIVATE)
        val savedLang = prefs.getString("lang", null)

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                ProvideTextStyle(TextStyle(fontFamily = VazirFont)) {
                    Box(Modifier.fillMaxSize().background(Neon.Bg0)) {
                        PhotoStudioRoot(
                            savedLang = savedLang,
                            onSaveLang = { prefs.edit().putString("lang", it).apply() }
                        )
                    }
                }
            }
        }
    }
}

/** مراحل: ۰ = اسپلش، ۱ = انتخاب زبان، ۲ = صفحهٔ اصلی (یا ویرایشگر وقتی عکسی باز است) */
@Composable
fun PhotoStudioRoot(savedLang: String?, onSaveLang: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var stage by rememberSaveable { mutableStateOf(0) }
    var lang by rememberSaveable { mutableStateOf(savedLang ?: "fa") }
    var editorBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var loading by remember { mutableStateOf(false) }

    val strings = if (lang == "fa") FaStrings else EnStrings
    val direction = if (lang == "fa") LayoutDirection.Rtl else LayoutDirection.Ltr

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            loading = true
            scope.launch {
                val bmp = withContext(Dispatchers.IO) { ImageIO.load(context, uri) }
                loading = false
                if (bmp != null) {
                    editorBitmap = bmp
                } else {
                    Toast.makeText(context, strings.openFailed, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        Box(Modifier.fillMaxSize()) {
            Crossfade(targetState = stage, animationSpec = tween(700), label = "stage") { current ->
                when (current) {
                    0 -> StarSplash(
                        onFinished = {
                            stage = if (savedLang != null && !ALWAYS_ASK_LANGUAGE) 2 else 1
                        }
                    )
                    1 -> LanguageScreen(
                        onPick = { code ->
                            lang = code
                            onSaveLang(code)
                            stage = 2
                        }
                    )
                    else -> {
                        val bmp = editorBitmap
                        if (bmp == null) {
                            HomeScreen(
                                s = strings,
                                onStartEdit = {
                                    picker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onSoon = {
                                    Toast.makeText(context, strings.comingSoon, Toast.LENGTH_SHORT).show()
                                }
                            )
                        } else {
                            EditorScreen(strings, bmp, onBack = { editorBitmap = null })
                        }
                    }
                }
            }
            if (loading) {
                Box(
                    Modifier.fillMaxSize().background(Neon.Bg0.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Neon.Blue)
                }
            }
        }
    }
}

@Composable
fun LanguageScreen(onPick: (String) -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Neon.Bg0, Neon.Bg1, Neon.Bg0)))
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = Neon.Text)) { append("PHOTO STUDIO ") }
                        withStyle(SpanStyle(color = Neon.Blue)) { append("PRO") }
                    },
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
                Spacer(Modifier.height(36.dp))
                Text(
                    "زبان برنامه را انتخاب کنید",
                    color = Neon.Text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text("Choose your language", color = Neon.Muted, fontSize = 14.sp)
                Spacer(Modifier.height(28.dp))
                LanguageCard("فارسی", "نمایش راست‌به‌چپ") { onPick("fa") }
                Spacer(Modifier.height(14.dp))
                LanguageCard("English", "Left-to-right layout") { onPick("en") }
            }
        }
    }
}

@Composable
private fun LanguageCard(title: String, sub: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .glass(24.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, color = Neon.Text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(sub, color = Neon.Muted, fontSize = 13.sp)
    }
}
