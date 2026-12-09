package com.example.voidapp

import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.net.Uri
import android.view.ViewGroup
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MessageBubble(message: Message, onDelete: () -> Unit) {
    val timeStr = remember(message.timestamp) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(message.timestamp) }
    val bubbleColor = if (message.isMe) VoidTheme.Outgoing else VoidTheme.Incoming
    val shape = RoundedCornerShape(18.dp, 18.dp, if (message.isMe) 4.dp else 18.dp, if (message.isMe) 18.dp else 4.dp)
    var showMenu by remember { mutableStateOf(false) }

    Row(horizontalArrangement = if (message.isMe) Arrangement.End else Arrangement.Start, modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.widthIn(max = 290.dp).combinedClickable(onClick = {}, onLongClick = { showMenu = true })) {
            when (val t = message.type) {
                is MessageType.Text -> {
                    Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.clip(shape).background(bubbleColor).padding(11.dp, 6.dp)) {
                        Text(message.text, color = Color.White, fontSize = 16.sp, modifier = Modifier.weight(1f, fill = false))
                        Spacer(Modifier.width(8.dp))
                        MessageMeta(timeStr, message.isMe, message.isRead)
                    }
                }
                is MessageType.Voice -> {
                    var isPlaying by remember { mutableStateOf(false) }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clip(shape).background(bubbleColor).padding(10.dp, 8.dp)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(34.dp).clip(CircleShape).background(VoidTheme.Accent).clickable {
                                t.filePath?.let { path ->
                                    if (!isPlaying) {
                                        isPlaying = true
                                        MediaPlayer().apply { setDataSource(path); prepare(); setOnCompletionListener { isPlaying = false; release() }; start() }
                                    }
                                }
                            }
                        ) { Icon(Icons.Default.PlayArrow, "Play", tint = Color.Black) }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Icon(Icons.Default.GraphicEq, null, tint = Color.White.copy(alpha = 0.85f))
                            Text(message.text, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                        }
                        Spacer(Modifier.width(10.dp))
                        MessageMeta(timeStr, message.isMe, message.isRead)
                    }
                }
                is MessageType.Image -> {
                    val bmp = remember(t.data) { BitmapFactory.decodeByteArray(t.data, 0, t.data.size)?.asImageBitmap() }
                    Box(contentAlignment = Alignment.BottomEnd, modifier = Modifier.clip(RoundedCornerShape(14.dp))) {
                        if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.heightIn(max = 260.dp))
                        Box(Modifier.padding(6.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)).padding(7.dp, 3.dp)) {
                            MessageMeta(timeStr, message.isMe, message.isRead)
                        }
                    }
                }
                is MessageType.Video -> {
                    val ctx = androidx.compose.ui.platform.LocalContext.current
                    val context = ctx
                    val player = remember(t.uri) { ExoPlayer.Builder(context).build().apply { setMediaItem(MediaItem.fromUri(Uri.parse(t.uri))); prepare() } }
                    DisposableEffect(Unit) { onDispose { player.release() } }
                    Column(horizontalAlignment = if (message.isMe) Alignment.End else Alignment.Start) {
                        AndroidView(
                            factory = { ctx -> PlayerView(ctx).apply { this.player = player; useController = false; layoutParams = ViewGroup.LayoutParams(520, 520) } },
                            modifier = Modifier.size(200.dp).clip(CircleShape).clickable {
                                if (player.isPlaying) player.pause() else { player.seekTo(0); player.play() }
                            }
                        )
                        Spacer(Modifier.height(3.dp))
                        MessageMeta(timeStr, message.isMe, message.isRead)
                    }
                }
            }
            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }, containerColor = VoidTheme.Card) {
                DropdownMenuItem(text = { Text("Удалить", color = Color.Red) }, onClick = { showMenu = false; onDelete() })
            }
        }
    }
}

@Composable
private fun MessageMeta(time: String, isMe: Boolean, isRead: Boolean) {
    val color = if (isMe) Color.White.copy(alpha = 0.7f) else VoidTheme.SecondaryText
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(time, fontSize = 11.sp, color = color)
        if (isMe) {
            Spacer(Modifier.width(3.dp))
            Icon(if (isRead) Icons.Default.DoneAll else Icons.Default.Check, null, tint = color, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
fun ContactProfileDialog(chat: Chat, onDismiss: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val store = remember(ctx) { SecureStore(ctx) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(16.dp), color = VoidTheme.Card, modifier = Modifier.fillMaxWidth()) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(20.dp)) {
                if (!store.getBool("hideProfilePhoto", false)) {
                    AvatarView(name = chat.name, data = chat.avatarData, size = 100.dp)
                    Spacer(Modifier.height(12.dp))
                }
                Text(chat.name, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
                if (!store.getBool("hideLastSeen", false)) {
                    Text(if (chat.isOnline) "в сети" else "был(а) недавно", color = if (chat.isOnline) VoidTheme.Accent else VoidTheme.SecondaryText, fontSize = 14.sp)
                }
                Spacer(Modifier.height(16.dp))
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (!store.getBool("hideBio", false)) {
                        Text(chat.bio, color = Color.White); Text("О себе", color = VoidTheme.SecondaryText, fontSize = 12.sp); Spacer(Modifier.height(10.dp))
                    }
                    if (!store.getBool("hideBirthday", false)) {
                        Text(chat.birthday, color = Color.White); Text("День рождения", color = VoidTheme.SecondaryText, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(16.dp))
                TextButton(onClick = onDismiss) { Text("Закрыть", color = VoidTheme.Accent) }
            }
        }
    }
}
