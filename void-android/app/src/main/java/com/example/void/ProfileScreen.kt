package com.example.voidapp

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.system.exitProcess

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember { SecureStore(context) }

    var activePersona by remember { mutableIntStateOf(0) }
    var nickname by remember { mutableStateOf(store.getString("userNickname", "Аноним")) }
    var bio by remember { mutableStateOf(store.getString("userBio", "")) }
    var birthday by remember { mutableStateOf(store.getString("userBirthday", "")) }
    var avatarB64 by remember { mutableStateOf(store.getString("userAvatar", "")) }
    val avatarBytes = remember(avatarB64) { if (avatarB64.isNotEmpty()) Base64.decode(avatarB64, Base64.NO_WRAP) else null }

    var idHex by remember { mutableStateOf("") }
    var copied by remember { mutableStateOf(false) }
    var showPanicAlert by remember { mutableStateOf(false) }

    LaunchedEffect(activePersona) {
        copied = false
        idHex = if (activePersona == 0) {
            KeyStore.publicKeyHex(context, fake = false)
        } else {
            KeyStore.regenerateFake(context)
            KeyStore.publicKeyHex(context, fake = true)
        }
    }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let {
            val bytes = context.contentResolver.openInputStream(it)?.use { s -> s.readBytes() }
            if (bytes != null) {
                val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                avatarB64 = b64
                store.putString("userAvatar", b64)
            }
        }
    }

    Scaffold(
        containerColor = VoidTheme.Background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = VoidTheme.Bar),
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад", tint = VoidTheme.Accent) } },
                title = { Text("Профиль", color = Color.White, fontWeight = FontWeight.SemiBold) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(selected = activePersona == 0, onClick = { activePersona = 0 }, shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text("Основной") }
                SegmentedButton(selected = activePersona == 1, onClick = { activePersona = 1 }, shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text("Фейковый") }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().clickable { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            ) {
                AvatarView(name = nickname, data = avatarBytes, size = 96.dp)
                Spacer(Modifier.height(8.dp))
                Text("Выбрать фото", color = VoidTheme.Accent, fontSize = 15.sp)
            }

            Text("О СЕБЕ", color = VoidTheme.SecondaryText, fontSize = 12.sp)
            Surface(shape = RoundedCornerShape(12.dp), color = VoidTheme.Card) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = nickname, onValueChange = { nickname = it; store.putString("userNickname", it) }, label = { Text("Твой ник") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bio, onValueChange = { bio = it; store.putString("userBio", it) }, label = { Text("О себе") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = birthday, onValueChange = { birthday = it; store.putString("userBirthday", it) }, label = { Text("День рождения (ДД.ММ.ГГГГ)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }

            Text(if (activePersona == 0) "ТВОЙ ОСНОВНОЙ ID" else "ТВОЙ ФЕЙКОВЫЙ ID", color = VoidTheme.SecondaryText, fontSize = 12.sp)
            Surface(shape = RoundedCornerShape(12.dp), color = VoidTheme.Card) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(idHex, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = Color.White)
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Void ID", idHex))
                        copied = true
                    }) { Text(if (copied) "Скопировано" else "Копировать", color = VoidTheme.Accent) }
                }
            }

            Surface(shape = RoundedCornerShape(12.dp), color = VoidTheme.Card, modifier = Modifier.fillMaxWidth().clickable { showPanicAlert = true }) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
                    Icon(Icons.Default.DeleteForever, null, tint = Color.Red)
                    Spacer(Modifier.width(10.dp))
                    Text("Стереть все данные (Panic)", color = Color.Red, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (showPanicAlert) {
        AlertDialog(
            onDismissRequest = { showPanicAlert = false },
            containerColor = VoidTheme.Card,
            title = { Text("Внимание!", color = Color.White) },
            text = { Text("Все ключи, настройки и переписки будут безвозвратно удалены.", color = VoidTheme.SecondaryText) },
            confirmButton = {
                TextButton(onClick = { store.wipe(); context.cacheDir.deleteRecursively(); exitProcess(0) }) { Text("Стереть", color = Color.Red) }
            },
            dismissButton = { TextButton(onClick = { showPanicAlert = false }) { Text("Отмена", color = Color.White) } }
        )
    }
}
