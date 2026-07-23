package com.Dalavoice.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.Dalavoice.app.ui.theme.DalaVoiceTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Загружаем язык интерфейса
        val prefs = getSharedPreferences("bubblevoice_prefs", MODE_PRIVATE)
        AppStrings.isEnglish = prefs.getBoolean("is_english", true)

        TtsHelper.init(this) {}

        setContent {
            DalaVoiceTheme {
                var selectedTab by remember { mutableIntStateOf(0) }

                val tabs = listOf(
                    Pair(if (AppStrings.isEnglish) "Home" else "Главная", Icons.Filled.Home),
                    Pair(if (AppStrings.isEnglish) "Shorts" else "Шортсы", Icons.Filled.Slideshow),
                    Pair(if (AppStrings.isEnglish) "Capture" else "Захват", Icons.Filled.CameraAlt),
                    Pair(if (AppStrings.isEnglish) "Library" else "Библиотека", Icons.Filled.LibraryBooks),
                    Pair(if (AppStrings.isEnglish) "Account" else "Аккаунт", Icons.Filled.Person),
                )

                Scaffold(
                    bottomBar = {
                        NavigationBar {
                            tabs.forEachIndexed { index, (label, icon) ->
                                NavigationBarItem(
                                    selected = selectedTab == index,
                                    onClick = { selectedTab = index },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.Center,
                    ) {
                        when (selectedTab) {
                            0 -> HomeScreen()
                            1 -> ShortsScreen()
                            2 -> CaptureScreen()
                            3 -> LibraryScreen()
                            4 -> AccountScreen()
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        TtsHelper.shutdown()
        stopService(Intent(this, OverlayService::class.java))
        stopService(Intent(this, ScreenCaptureService::class.java))
    }

    override fun onResume() {
        super.onResume()
        // Проверяем разрешение overlay при возврате из настроек
        // Compose сам перерисует экран
    }
}