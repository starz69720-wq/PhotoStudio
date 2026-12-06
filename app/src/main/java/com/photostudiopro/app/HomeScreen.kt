package com.photostudiopro.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HomeScreen(s: Strings, onStartEdit: () -> Unit, onSoon: () -> Unit) {
    var tab by remember { mutableStateOf(0) }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Neon.Bg0, Neon.Bg1, Neon.Bg0)))
    ) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                TopBar(onSoon)
                Spacer(Modifier.height(14.dp))
                HeroCard(s, onStartEdit)
                Spacer(Modifier.height(16.dp))
                FeatureGrid(s, onStartEdit, onSoon)
                Spacer(Modifier.height(18.dp))
                RecentRow(s, onSoon)
                Spacer(Modifier.height(16.dp))
            }
            BottomBar(s, tab, onStartEdit) { if (it == 0) tab = 0 else onSoon() }
        }
    }
}

@Composable
private fun TopBar(onSoon: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RoundIcon(Icons.Filled.WorkspacePremium, Neon.Gold, onSoon)
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = Neon.Text)) { append("PHOTO STUDIO ") }
                withStyle(SpanStyle(color = Neon.Blue)) { append("PRO") }
            },
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp
        )
        RoundIcon(Icons.Filled.Settings, Neon.Text, onSoon)
    }
}

@Composable
private fun RoundIcon(icon: ImageVector, tint: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(42.dp).glass(21.dp).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun HeroCard(s: Strings, onStartEdit: () -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .height(200.dp)
            .clip(shape)
            .border(1.dp, NeonBorder, shape)
    ) {
        // تصویر نمایشی (غروب و کوه) که با Canvas کشیده شده
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val rtl = layoutDirection == LayoutDirection.Rtl
            drawRect(
                Brush.linearGradient(
                    listOf(Color(0xFF2B1B7A), Color(0xFFB4308F), Color(0xFFFB923C)),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )
            )
            drawCircle(
                Color(0xFFFFB347).copy(alpha = 0.9f),
                radius = h * 0.12f,
                center = Offset(if (rtl) w * 0.22f else w * 0.78f, h * 0.42f)
            )
            val mountains = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.75f)
                lineTo(w * 0.22f, h * 0.52f)
                lineTo(w * 0.38f, h * 0.68f)
                lineTo(w * 0.6f, h * 0.42f)
                lineTo(w * 0.85f, h * 0.7f)
                lineTo(w, h * 0.6f)
                lineTo(w, h)
                close()
            }
            drawPath(mountains, Color(0xFF120B3A).copy(alpha = 0.9f))
        }
        Column(
            Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.62f)
                .padding(horizontal = 18.dp)
        ) {
            Text(
                s.heroTitle,
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(4.dp))
            Text(s.heroSub, color = Neon.Text.copy(alpha = 0.85f), fontSize = 12.sp)
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(listOf(Neon.Indigo, Neon.Violet, Neon.Blue))
                    )
                    .clickable(onClick = onStartEdit)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.start, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.width(6.dp))
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private data class Feature(
    val title: String,
    val sub: String,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit
)

@Composable
private fun FeatureGrid(s: Strings, onStartEdit: () -> Unit, onSoon: () -> Unit) {
    val items = listOf(
        Feature(s.filters, s.filtersSub, Icons.Filled.AutoFixHigh, Neon.Violet, onStartEdit),
        Feature(s.advanced, s.advancedSub, Icons.Filled.Tune, Neon.Blue, onStartEdit),
        Feature(s.beauty, s.beautySub, Icons.Filled.Face, Neon.Pink, onSoon),
        Feature(s.templates, s.templatesSub, Icons.Filled.GridView, Neon.Lilac, onSoon)
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items.chunked(2).forEach { pair ->
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { f -> FeatureCard(f, Modifier.weight(1f).fillMaxHeight()) }
            }
        }
    }
}

@Composable
private fun FeatureCard(f: Feature, modifier: Modifier) {
    Box(modifier.glass().clickable(onClick = f.onClick).padding(14.dp)) {
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = Neon.Muted,
            modifier = Modifier.align(Alignment.TopEnd).size(20.dp)
        )
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(f.icon, contentDescription = null, tint = f.tint, modifier = Modifier.size(34.dp))
            Spacer(Modifier.height(8.dp))
            Text(
                f.title,
                color = Neon.Text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(f.sub, color = Neon.Muted, fontSize = 11.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun RecentRow(s: Strings, onSoon: () -> Unit) {
    // فعلاً رنگ‌های نمایشی؛ بعداً با عکس‌های واقعی پروژه‌ها عوض می‌شود.
    val thumbs = listOf(
        Color(0xFF3B2A8F) to Color(0xFFEC4899),
        Color(0xFF0E7490) to Color(0xFF38BDF8),
        Color(0xFF6D28D9) to Color(0xFFFB923C),
        Color(0xFF1E3A8A) to Color(0xFF8B5CF6)
    )
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                s.recent,
                modifier = Modifier.weight(1f),
                color = Neon.Text,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                s.seeAll,
                color = Neon.Lilac,
                fontSize = 13.sp,
                modifier = Modifier.clickable(onClick = onSoon)
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            thumbs.forEach { (a, b) ->
                val shape = RoundedCornerShape(16.dp)
                Box(
                    Modifier
                        .weight(1f)
                        .aspectRatio(0.85f)
                        .clip(shape)
                        .background(Brush.verticalGradient(listOf(a, b)))
                        .border(1.dp, NeonBorder, shape)
                        .clickable(onClick = onSoon)
                )
            }
        }
    }
}

@Composable
private fun BottomBar(s: Strings, selected: Int, onAdd: () -> Unit, onSelect: (Int) -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clip(shape)
            .background(Color(0xF00A0A2E))
            .border(1.dp, NeonBorder, shape)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NavItem(Icons.Filled.Home, s.navHome, selected == 0, Modifier.weight(1f)) { onSelect(0) }
        NavItem(Icons.Filled.Folder, s.navProjects, selected == 1, Modifier.weight(1f)) { onSelect(1) }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(56.dp)
                    .shadow(14.dp, CircleShape, ambientColor = Neon.Violet, spotColor = Neon.Violet)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Neon.Indigo, Neon.Violet)))
                    .clickable(onClick = onAdd),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
            }
        }
        NavItem(Icons.Filled.Apps, s.navTools, selected == 3, Modifier.weight(1f)) { onSelect(3) }
        NavItem(Icons.Filled.Settings, s.navSettings, selected == 4, Modifier.weight(1f)) { onSelect(4) }
    }
}

@Composable
private fun NavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (selected) Neon.Blue else Neon.Muted,
            modifier = Modifier.size(24.dp)
        )
        Text(
            label,
            color = if (selected) Neon.Text else Neon.Muted,
            fontSize = 11.sp,
            maxLines = 1,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}
