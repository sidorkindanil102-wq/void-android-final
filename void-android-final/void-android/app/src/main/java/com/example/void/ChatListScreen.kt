package com.example.voidapp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatListScreen(chats: MutableList<Chat>, onOpenChat: (Chat) -> Unit) {
    val context = LocalContext.current
    val store = remember { SecureStore(context) }
    val hideLastSeen = remember { store.getBool("hideLastSeen", false) }
    var searchText by remember { mutableStateOf("") }
    var isEditing by remember { mutableStateOf(false) }

    val filtered = remember(searchText, chats.size) {
        if (searchText.isBlank()) chats.toList()
        else chats.filter { it.name.contains(searchText, ignoreCase = true) }
    }

    Scaffold(
        containerColor = VoidTheme.Background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = VoidTheme.Bar, titleContentColor = Color.White),
                navigationIcon = {
                    TextButton(onClick = { isEditing = !isEditing }) {
                        Text(if (isEditing) "Готово" else "Изм.", color = VoidTheme.Accent, fontSize = 16.sp)
                    }
                },
                title = { Text("Чаты", fontWeight = FontWeight.SemiBold, fontSize = 18.sp) }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                placeholder = { Text("Поиск", color = VoidTheme.SecondaryText) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = VoidTheme.SecondaryText) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = VoidTheme.Field,
                    unfocusedContainerColor = VoidTheme.Field,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)
            )

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(filtered, key = { it.id }) { chat ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { onOpenChat(chat) }.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        if (isEditing) {
                            IconButton(onClick = { chats.removeAll { it.id == chat.id } }) {
                                Icon(Icons.Default.RemoveCircle, "Удалить", tint = Color.Red)
                            }
                        }
                        Box(contentAlignment = Alignment.BottomEnd) {
                            AvatarView(name = chat.name, data = chat.avatarData, size = 54.dp)
                            if (chat.isOnline && !hideLastSeen) {
                                Box(Modifier.size(14.dp).clip(CircleShape).background(VoidTheme.Accent).border(2.5.dp, VoidTheme.Row, CircleShape))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(chat.name, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Text(chat.time, color = if (chat.unread > 0) VoidTheme.Accent else VoidTheme.SecondaryText, fontSize = 13.sp)
                            }
                            Spacer(Modifier.height(3.dp))
                            Row(verticalAlignment = Alignment.Top) {
                                Text(chat.lastMessage, color = VoidTheme.SecondaryText, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                if (chat.unread > 0) {
                                    Spacer(Modifier.width(8.dp))
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.defaultMinSize(22.dp, 22.dp).clip(CircleShape).background(VoidTheme.Accent).padding(horizontal = 6.dp)) {
                                        Text("${chat.unread}", color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = VoidTheme.Separator, thickness = 0.5.dp, modifier = Modifier.padding(start = 80.dp))
                }
            }
        }
    }
}
