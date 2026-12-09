package com.example.voidapp

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.navigation.compose.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = VoidTheme.Accent, background = VoidTheme.Background)) {
                VoidAppRoot()
            }
        }
    }
}

@Composable
fun VoidAppRoot() {
    val navController = rememberNavController()
    val lifecycleOwner = LocalLifecycleOwner.current
    var isBlurred by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            isBlurred = when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> true
                Lifecycle.Event.ON_RESUME -> false
                else -> isBlurred
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val chats = remember {
        mutableStateListOf(
            Chat(name = "Аноним", lastMessage = "Ключи проверены ✅", time = "10:42", isOnline = true, bio = "Люблю секреты", birthday = "12.05.1998", unread = 2),
            Chat(name = "Тестовая группа", lastMessage = "Сервер запущен", time = "Вчера", isOnline = false),
            Chat(name = "Друг", lastMessage = "Скинь свой ID", time = "Пн", isOnline = true, unread = 1)
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute == "chats" || currentRoute == "settings"

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = VoidTheme.Background,
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(containerColor = VoidTheme.Bar) {
                        NavigationBarItem(
                            selected = currentRoute == "chats",
                            onClick = { navController.navigate("chats") { popUpTo("chats") { inclusive = true } } },
                            icon = { Icon(Icons.Default.ChatBubble, "Чаты") },
                            label = { Text("Чаты") },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = VoidTheme.Accent, selectedTextColor = VoidTheme.Accent, indicatorColor = VoidTheme.Field, unselectedIconColor = VoidTheme.SecondaryText, unselectedTextColor = VoidTheme.SecondaryText)
                        )
                        NavigationBarItem(
                            selected = currentRoute == "settings",
                            onClick = { navController.navigate("settings") { popUpTo("chats") } },
                            icon = { Icon(Icons.Default.Settings, "Настройки") },
                            label = { Text("Настройки") },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = VoidTheme.Accent, selectedTextColor = VoidTheme.Accent, indicatorColor = VoidTheme.Field, unselectedIconColor = VoidTheme.SecondaryText, unselectedTextColor = VoidTheme.SecondaryText)
                        )
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = "chats",
                modifier = Modifier.padding(bottom = if (showBottomBar) innerPadding.calculateBottomPadding() else 0.dp)
            ) {
                composable("chats") { ChatListScreen(chats = chats, onOpenChat = { navController.navigate("chat/${it.id}") }) }
                composable("chat/{chatId}") { entry ->
                    val chat = chats.find { it.id == entry.arguments?.getString("chatId") } ?: chats.first()
                    ChatScreen(chat = chat, onBack = { navController.popBackStack() })
                }
                composable("settings") { SettingsScreen(onOpenProfile = { navController.navigate("profile") }, onOpenAppearance = { navController.navigate("appearance") }) }
                composable("profile") { ProfileScreen(onBack = { navController.popBackStack() }) }
                composable("appearance") { AppearanceScreen(onBack = { navController.popBackStack() }) }
            }
        }
        if (isBlurred) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().background(Color.Black)) {
                Icon(Icons.Default.Lock, null, tint = Color.Gray, modifier = Modifier.size(80.dp))
            }
        }
    }
}
