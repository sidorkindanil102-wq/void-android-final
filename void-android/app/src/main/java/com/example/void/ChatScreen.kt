package com.example.voidapp

import android.Manifest
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatScreen(chat: Chat, onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember { SecureStore(context) }
    val scope = rememberCoroutineScope()

    val wallpaper = remember { Wallpaper.fromKey(store.getString("chatWallpaper", "waves")) }
    val wallpaperDim = remember { store.getString("wallpaperDim", "0.25").toFloatOrNull() ?: 0.25f }

    var inputText by remember { mutableStateOf("") }
    var isEphemeral by remember { mutableStateOf(false) }
    var isDelayed by remember { mutableStateOf(false) }
    var showSendOptions by remember { mutableStateOf(false) }
    var showContactProfile by remember { mutableStateOf(false) }
    var showVideoCamera by remember { mutableStateOf(false) }

    val messages = remember {
        mutableStateListOf(
            Message(text = "Привет! Это void.", isMe = false, timestamp = Date(System.currentTimeMillis() - 300_000), isRead = true),
            Message(text = "Стильный интерфейс!", isMe = true, timestamp = Date(System.currentTimeMillis() - 200_000), isRead = true)
        )
    }
    val listState = rememberLazyListState()

    fun appendMessage(msg: Message) {
        messages.add(msg)
        scope.launch { if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1) }
        if (isEphemeral) scope.launch { delay(5000); messages.removeAll { it.id == msg.id } }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        uri?.let { context.contentResolver.openInputStream(it)?.use { s -> s.readBytes() }?.let { b -> appendMessage(Message(text = "", isMe = true, type = MessageType.Image(b))) } }
    }

    var isRecording by remember { mutableStateOf(false) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var currentAudioPath by remember { mutableStateOf<String?>(null) }

    val audioPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val file = File(context.cacheDir, "${UUID.randomUUID()}.m4a")
            currentAudioPath = file.absolutePath
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
            rec.apply { setAudioSource(MediaRecorder.AudioSource.MIC); setOutputFormat(MediaRecorder.OutputFormat.MPEG_4); setAudioEncoder(MediaRecorder.AudioEncoder.AAC); setOutputFile(file.absolutePath); prepare(); start() }
            recorder = rec; isRecording = true
        }
    }

    fun toggleRecording() {
        if (isRecording) {
            try { recorder?.stop(); recorder?.release() } catch (_: Exception) {}
            recorder = null; isRecording = false
            appendMessage(Message(text = "Голосовое", isMe = true, type = MessageType.Voice(currentAudioPath)))
        } else audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
    Box(modifier = Modifier.fillMaxSize()) {
        WallpaperView(wallpaper = wallpaper, dim = wallpaperDim, modifier = Modifier.fillMaxSize())
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = VoidTheme.Bar),
                    navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад", tint = VoidTheme.Accent) } },
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().clickable { showContactProfile = true }) {
                            Text(chat.name, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text(if (chat.isOnline) "в сети" else "был(а) недавно", color = if (chat.isOnline) VoidTheme.Accent else VoidTheme.SecondaryText, fontSize = 12.sp)
                        }
                    },
                    actions = { IconButton(onClick = { showContactProfile = true }) { AvatarView(name = chat.name, data = chat.avatarData, size = 34.dp) } }
                )
            },
            bottomBar = {
                Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.fillMaxWidth().background(VoidTheme.Bar).navigationBarsPadding().imePadding().padding(8.dp, 6.dp)) {
                    IconButton(onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.AttachFile, "Фото", tint = VoidTheme.SecondaryText)
                    }
                    Spacer(Modifier.width(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(VoidTheme.Field).border(1.dp, VoidTheme.Separator, RoundedCornerShape(18.dp)).padding(12.dp, 4.dp)) {
                        BasicTextField(
                            value = inputText, onValueChange = { inputText = it },
                            textStyle = LocalTextStyle.current.copy(color = Color.White, fontSize = 16.sp), maxLines = 5,
                            decorationBox = { inner -> Box(Modifier.padding(vertical = 6.dp)) { if (inputText.isEmpty()) Text("Сообщение", color = VoidTheme.SecondaryText, fontSize = 16.sp); inner() } },
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { showVideoCamera = true }, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.Videocam, "Кружочек", tint = VoidTheme.SecondaryText) }
                    }
                    Spacer(Modifier.width(8.dp))
                    if (inputText.isBlank()) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(36.dp).clip(CircleShape).background(if (isRecording) Color.Red else Color.Transparent).clickable { toggleRecording() }) {
                            Icon(if (isRecording) Icons.Default.Stop else Icons.Default.Mic, "Голосовое", tint = if (isRecording) Color.White else VoidTheme.SecondaryText)
                        }
                    } else {
                        Box {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(36.dp).clip(CircleShape).background(VoidTheme.Accent).combinedClickable(
                                    onClick = {
                                        val txt = inputText; inputText = ""
                                        val msg = Message(text = txt, isMe = true)
                                        if (isDelayed) scope.launch { delay(3000); appendMessage(msg) } else appendMessage(msg)
                                    },
                                    onLongClick = { showSendOptions = true }
                                )
                            ) { Icon(Icons.AutoMirrored.Filled.Send, "Отправить", tint = Color.Black, modifier = Modifier.size(18.dp)) }
                            DropdownMenu(expanded = showSendOptions, onDismissRequest = { showSendOptions = false }, containerColor = VoidTheme.Card) {
                                DropdownMenuItem(text = { Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(isEphemeral, null); Spacer(Modifier.width(8.dp)); Text("Исчезающее (5 сек)", color = Color.White) } }, onClick = { isEphemeral = !isEphemeral; showSendOptions = false })
                                DropdownMenuItem(text = { Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(isDelayed, null); Spacer(Modifier.width(8.dp)); Text("Отложенная (3 сек)", color = Color.White) } }, onClick = { isDelayed = !isDelayed; showSendOptions = false })
                            }
                        }
                    }
                }
            }
        ) { padding ->
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxSize().padding(padding)
            ) {
                item {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            "Сегодня",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)).padding(10.dp, 4.dp)
                        )
                    }
                }
                items(messages, key = { it.id }) { msg ->
                    MessageBubble(message = msg, onDelete = { messages.removeAll { it.id == msg.id } })
                }
            }
        }
    }
    if (showContactProfile) ContactProfileDialog(chat = chat, onDismiss = { showContactProfile = false })
    if (showVideoCamera) {
        VideoCircleRecorderDialog(
            onVideoRecorded = { uri ->
                showVideoCamera = false
                appendMessage(Message(text = "", isMe = true, type = MessageType.Video(uri.toString())))
            },
            onDismiss = { showVideoCamera = false }
        )
    }
}
