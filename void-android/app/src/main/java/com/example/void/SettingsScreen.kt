package com.example.voidapp

import android.util.Base64
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onOpenProfile: () -> Unit, onOpenAppearance: () -> Unit) {
    val context = LocalContext.current
    val store = remember { SecureStore(context) }

    val nickname = remember { store.getString("userNickname", "Аноним") }
    val avatarB64 = remember { store.getString("userAvatar", "") }
    val avatarBytes = remember(avatarB64) { if (avatarB64.isNotEmpty()) Base64.decode(avatarB64, Base64.NO_WRAP) else null }

    val idShort = remember {
        val hex = KeyStore.publicKeyHex(context, fake = false)
        "${hex.take(6)}…${hex.takeLast(4)}"
    }

    var hideLastSeen by remember { mutableStateOf(store.getBool("hideLastSeen", false)) }
    var hideProfilePhoto by remember { mutableStateOf(store.getBool("hideProfilePhoto", false)) }
    var hideBio by remember { mutableStateOf(store.getBool("hideBio", false)) }
    var hideBirthday by remember { mutableStateOf(store.getBool("hideBirthday", false)) }

    var serverHost by remember { mutableStateOf(store.getString("serverHost", ConnectionManager.DEFAULT_HOST)) }
    val connStatus by ConnectionManager.status.collectAsState()
    val connLog by ConnectionManager.log.collectAsState()

    val statusColor = when (connStatus) {
        is ConnStatus.Connected -> VoidTheme.Accent
        is ConnStatus.Failed -> Color.Red
        is ConnStatus.Idle -> Color.Gray
        else -> Color(0xFFFF9500)
    }

    Scaffold(
        containerColor = VoidTheme.Background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = VoidTheme.Bar),
                title = { Text("Настройки", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 18.sp) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(shape = RoundedCornerShape(12.dp), color = VoidTheme.Card, modifier = Modifier.fillMaxWidth().clickable { onOpenProfile() }) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                    AvatarView(name = nickname, data = avatarBytes, size = 64.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(nickname, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        Text("ID: $idShort", fontSize = 13.sp, fontFamily = FontFamily.Monospace, color = VoidTheme.SecondaryText)
                    }
                    Icon(Icons.Default.ChevronRight, null, tint = VoidTheme.SecondaryText)
                }
            }

            Surface(shape = RoundedCornerShape(12.dp), color = VoidTheme.Card, modifier = Modifier.fillMaxWidth().clickable { onOpenAppearance() }) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(30.dp).clip(RoundedCornerShape(7.dp)).background(Color(0xFFFF9500))) {
                        Icon(Icons.Default.Brush, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Text("Оформление", color = Color.White, modifier = Modifier.weight(1f))
                    Icon(Icons.Default.ChevronRight, null, tint = VoidTheme.SecondaryText)
                }
            }

            Text("ПРИВАТНОСТЬ", color = VoidTheme.SecondaryText, fontSize = 12.sp)
            Surface(shape = RoundedCornerShape(12.dp), color = VoidTheme.Card) {
                Column(modifier = Modifier.padding(horizontal = 14.dp)) {
                    PrivacyToggleRow("Скрыть время в сети", hideLastSeen) { hideLastSeen = it; store.putBool("hideLastSeen", it) }
                    HorizontalDivider(color = VoidTheme.Separator, thickness = 0.5.dp)
                    PrivacyToggleRow("Скрыть фото профиля", hideProfilePhoto) { hideProfilePhoto = it; store.putBool("hideProfilePhoto", it) }
                    HorizontalDivider(color = VoidTheme.Separator, thickness = 0.5.dp)
                    PrivacyToggleRow("Скрыть «О себе»", hideBio) { hideBio = it; store.putBool("hideBio", it) }
                    HorizontalDivider(color = VoidTheme.Separator, thickness = 0.5.dp)
                    PrivacyToggleRow("Скрыть день рождения", hideBirthday) { hideBirthday = it; store.putBool("hideBirthday", it) }
                }
            }

            Text("СЕРВЕР (TOR)", color = VoidTheme.SecondaryText, fontSize = 12.sp)
            Surface(shape = RoundedCornerShape(12.dp), color = VoidTheme.Card) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = serverHost,
                        onValueChange = { serverHost = it; store.putString("serverHost", it) },
                        label = { Text("адрес .onion") },
                        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 13.sp, color = Color.White),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.Top) {
                        Box(Modifier.padding(top = 5.dp).size(10.dp).clip(CircleShape).background(statusColor))
                        Spacer(Modifier.width(8.dp))
                        Text(connStatus.text, color = Color.White, fontSize = 14.sp)
                    }
                    Button(
                        enabled = !connStatus.isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = VoidTheme.Accent),
                        onClick = { ConnectionManager.connect(context, serverHost) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (connStatus.isBusy) "Подключаюсь…" else "Проверить соединение", color = Color.Black, fontWeight = FontWeight.SemiBold)
                    }
                    if (connLog.isNotEmpty()) {
                        Text(connLog.joinToString("\n"), fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = VoidTheme.SecondaryText)
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivacyToggleRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(title, color = Color.White, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange, colors = SwitchDefaults.colors(checkedTrackColor = VoidTheme.Accent))
    }
}
