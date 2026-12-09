package com.example.voidapp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember { SecureStore(context) }

    var selected by remember { mutableStateOf(Wallpaper.fromKey(store.getString("chatWallpaper", "waves"))) }
    var dim by remember { mutableFloatStateOf(store.getString("wallpaperDim", "0.25").toFloatOrNull() ?: 0.25f) }

    Scaffold(
        containerColor = VoidTheme.Background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = VoidTheme.Bar),
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад", tint = VoidTheme.Accent) } },
                title = { Text("Оформление", color = Color.White, fontWeight = FontWeight.SemiBold) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(16.dp))) {
                WallpaperView(wallpaper = selected, dim = dim, modifier = Modifier.fillMaxSize())
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    Box(Modifier.clip(RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp)).background(VoidTheme.Incoming).padding(12.dp, 8.dp)) {
                        Text("Привет! Это void.", color = Color.White, fontSize = 15.sp)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Box(Modifier.clip(RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp)).background(VoidTheme.Outgoing).padding(12.dp, 8.dp)) {
                            Text("Так выглядят твои обои", color = Color.White, fontSize = 15.sp)
                        }
                    }
                }
            }

            Text("ОБОИ ЧАТА", color = VoidTheme.SecondaryText, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Wallpaper.entries.forEach { w ->
                    val isSelected = selected == w
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f).clickable { selected = w; store.putString("chatWallpaper", w.key) }) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.aspectRatio(3f / 4f).clip(RoundedCornerShape(12.dp))
                                .border(if (isSelected) 2.dp else 1.dp, if (isSelected) VoidTheme.Accent else VoidTheme.Separator, RoundedCornerShape(12.dp))
                        ) {
                            WallpaperView(wallpaper = w, dim = 0f, modifier = Modifier.fillMaxSize())
                            if (isSelected) Icon(Icons.Default.CheckCircle, null, tint = VoidTheme.Accent)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(w.title, fontSize = 12.sp, color = if (isSelected) Color.White else VoidTheme.SecondaryText)
                    }
                }
            }

            Surface(shape = RoundedCornerShape(12.dp), color = VoidTheme.Card.copy(alpha = if (selected == Wallpaper.NONE) 0.4f else 1f)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row {
                        Text("Затемнение", color = Color.White, modifier = Modifier.weight(1f))
                        Text("${(dim * 100).toInt()}%", color = VoidTheme.SecondaryText)
                    }
                    Slider(
                        value = dim,
                        enabled = selected != Wallpaper.NONE,
                        onValueChange = { dim = it; store.putString("wallpaperDim", it.toString()) },
                        valueRange = 0f..0.7f,
                        colors = SliderDefaults.colors(thumbColor = VoidTheme.Accent, activeTrackColor = VoidTheme.Accent)
                    )
                }
            }
        }
    }
}
