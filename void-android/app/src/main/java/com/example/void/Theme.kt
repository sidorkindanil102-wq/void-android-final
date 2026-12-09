package com.example.voidapp

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlin.math.abs

object VoidTheme {
    val Accent = Color(0xFF38D84A)
    val Background = Color(0xFF000000)
    val Row = Color(0xFF000000)
    val Card = Color(0xFF1C1C1E)
    val Field = Color(0xFF2A2A2D)
    val Separator = Color(0xFF38383A)
    val SecondaryText = Color(0xFF8E8E93)
    val Incoming = Color(0xFF212124)
    val Outgoing = Color(0xFF1F7A3A)
    val Bar = Color(0xFF1C1C1E)
    val WallpaperBase = Color(0xFF0E0E10)
}

@Composable
fun WallpaperView(wallpaper: Wallpaper, dim: Float = 0.25f, modifier: Modifier = Modifier) {
    Box(modifier = modifier.background(VoidTheme.WallpaperBase)) {
        val resId = when (wallpaper) {
            Wallpaper.NONE -> null
            Wallpaper.CITY -> R.drawable.wallpaper_city
            Wallpaper.WAVES -> R.drawable.wallpaper_waves
            Wallpaper.DARK -> R.drawable.wallpaper_dark
        }
        if (resId != null) {
            Image(painterResource(resId), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim.coerceIn(0f, 0.8f))))
        }
    }
}

@Composable
fun AvatarView(name: String, data: ByteArray? = null, size: Dp = 54.dp, modifier: Modifier = Modifier) {
    val palette = remember {
        listOf(
            listOf(Color(0xFFFF885E), Color(0xFFFF516A)),
            listOf(Color(0xFFFFCD6A), Color(0xFFFFA85C)),
            listOf(Color(0xFF82B1FF), Color(0xFF665FFF)),
            listOf(Color(0xFFA0DE7E), Color(0xFF54CB68)),
            listOf(Color(0xFF53EDD6), Color(0xFF28C9B7)),
            listOf(Color(0xFF72D5FD), Color(0xFF2A9EF1)),
            listOf(Color(0xFFE0A2F3), Color(0xFFD669ED))
        )
    }
    val colors = remember(name) { palette[abs(name.fold(0) { acc, c -> acc + c.code }) % palette.size] }
    val bitmap = remember(data) { data?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }

    Box(contentAlignment = Alignment.Center, modifier = modifier.size(size).clip(CircleShape).background(Brush.verticalGradient(colors))) {
        if (bitmap != null) {
            Image(bitmap, name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Text(name.take(1).uppercase(), fontSize = (size.value * 0.42f).sp, fontWeight = FontWeight.SemiBold, color = Color.White)
        }
    }
}
