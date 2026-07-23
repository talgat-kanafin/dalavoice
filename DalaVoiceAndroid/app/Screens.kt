@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.Dalavoice.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.graphicsLayer

// ─── ГЛАВНАЯ ───────────────────────────────────────────
@Composable
fun HomeScreen() {
    Box(modifier = Modifier.fillMaxSize()) {

        // Фоновый логотип по диагонали
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(id = R.drawable.logo_dalavoice),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
                .graphicsLayer {
                    rotationZ = -25f
                    alpha = 0.06f
                    scaleX = 1.8f
                    scaleY = 1.8f
                },
            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
        )

        Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Логотип вместо домика и надписи
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(id = R.drawable.logo_dalavoice),
                contentDescription = "DalaVoice",
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(120.dp),
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = AppStrings.homeSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            )
            Spacer(Modifier.height(32.dp))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(AppStrings.howToUse, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(AppStrings.step1, style = MaterialTheme.typography.bodyMedium)
                    Text(AppStrings.step2, style = MaterialTheme.typography.bodyMedium)
                    Text(AppStrings.step3, style = MaterialTheme.typography.bodyMedium)
                    Text(AppStrings.step4, style = MaterialTheme.typography.bodyMedium)
                    Text(AppStrings.step5, style = MaterialTheme.typography.bodyMedium)
                    Text(AppStrings.step6, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

// ─── ШОРТСЫ ────────────────────────────────────────────
@Composable
fun ShortsScreen() {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.Slideshow,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(16.dp))
        Text(AppStrings.shortsTitle, style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            text = AppStrings.shortsSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
        )
    }
}

// ─── ЗАХВАТ ─────────────────────────────────────────────
@Composable
fun CaptureScreen() {
    val context = LocalContext.current
    var permissionGranted by remember { mutableStateOf(false) }
    var overlayStarted by remember { mutableStateOf(false) }
    var overlayPermissionGranted by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var showOnboarding by remember {
        mutableStateOf(
            !context.getSharedPreferences("bubblevoice_prefs", Context.MODE_PRIVATE)
                .getBoolean("onboarding_done", false)
        )
    }

    // Обновляем состояние overlay разрешения при каждом рендере
    overlayPermissionGranted = Settings.canDrawOverlays(context)

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        android.util.Log.d("DalaVoice", "launcher result: resultCode=${result.resultCode} data=${result.data}")
        val data = result.data
        if (data != null) {
            val actualResultCode = result.resultCode
            permissionGranted = true
            val serviceIntent = Intent(context, ScreenCaptureService::class.java).apply {
                action = ScreenCaptureService.ACTION_START
                putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, actualResultCode)
                putExtra(ScreenCaptureService.EXTRA_DATA, data)
            }
            context.startForegroundService(serviceIntent)
        }
    }

    // Launcher для настроек overlay — обновляем состояние после возврата
    val overlaySettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        // После возврата из настроек проверяем разрешение
        overlayPermissionGranted = Settings.canDrawOverlays(context)
        if (overlayPermissionGranted) {
            // Разрешение дано — сразу запускаем сервис
            val overlayIntent = Intent(context, OverlayService::class.java).apply {
                action = OverlayService.ACTION_START
            }
            context.startForegroundService(overlayIntent)
            overlayStarted = true
        }
    }

    if (showOnboarding) {
        OnboardingScreen(
            onDone = {
                context.getSharedPreferences("bubblevoice_prefs", Context.MODE_PRIVATE)
                    .edit().putBoolean("onboarding_done", true).apply()
                showOnboarding = false
            }
        )
        return
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        Text(AppStrings.captureTitle, style = MaterialTheme.typography.headlineMedium)
        Text(
            text = AppStrings.captureSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
        )
        Spacer(Modifier.height(8.dp))

        // ШАГ 1 — Overlay разрешение (теперь первый!)
        StepCard(step = "1", title = if (AppStrings.isEnglish) "Allow floating buttons" else "Разреши плавающие кнопки", done = overlayPermissionGranted) {
            if (!overlayPermissionGranted) {
                Text(
                    text = if (AppStrings.isEnglish)
                        "Allow DalaVoice to show buttons over other apps"
                    else
                        "Разреши DalaVoice показывать кнопки поверх других приложений",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                )
                Spacer(Modifier.height(8.dp))
            }
            Button(
                onClick = {
                    if (!overlayPermissionGranted) {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        )
                        overlaySettingsLauncher.launch(intent)
                    } else {
                        val overlayIntent = Intent(context, OverlayService::class.java).apply {
                            action = OverlayService.ACTION_START
                        }
                        context.startForegroundService(overlayIntent)
                        overlayStarted = true
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                        overlayStarted -> MaterialTheme.colorScheme.primary
                        !overlayPermissionGranted -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.primary
                    }
                )
            ) {
                Text(when {
                    overlayStarted -> if (AppStrings.isEnglish) "✓ Buttons active" else "✓ Кнопки активны"
                    !overlayPermissionGranted -> if (AppStrings.isEnglish) "Go to settings" else "Перейти в настройки"
                    else -> if (AppStrings.isEnglish) "Show control buttons" else "Показать кнопки управления"
                })
            }
        }

        // ШАГ 2 — Screen capture (теперь второй!)
        StepCard(step = "2", title = AppStrings.step1Title, done = permissionGranted) {
            if (!permissionGranted) {
                Text(
                    text = if (AppStrings.isEnglish)
                        "On Android 14+: choose 'A single app' → select your browser. Buttons will stay visible."
                    else
                        "На Android 14+: выбери 'Одно приложение' → выбери браузер. Кнопки останутся видны.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                )
                Spacer(Modifier.height(8.dp))
            }
            Button(
                onClick = {
                    val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE)
                            as MediaProjectionManager
                    launcher.launch(manager.createScreenCaptureIntent())
                },
                enabled = overlayStarted,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (permissionGranted) "✓ ${if (AppStrings.isEnglish) "Capture active" else "Захват активен"}" else AppStrings.step1Btn)
            }
        }

        // ШАГ 3 — Использование
        StepCard(step = "3", title = AppStrings.step3Title, done = false) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("📷", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.width(8.dp))
                    Text(AppStrings.selectArea, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("▶", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.width(8.dp))
                    Text(AppStrings.startVoice, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("■", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.width(8.dp))
                    Text(AppStrings.stopVoice, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        Spacer(Modifier.weight(1f))

        if (permissionGranted || overlayStarted) {
            Button(
                onClick = {
                    OverlayService.isRunning = false
                    TtsHelper.stop()
                    context.startService(Intent(context, ScreenCaptureService::class.java).apply {
                        action = ScreenCaptureService.ACTION_STOP
                    })
                    context.startService(Intent(context, OverlayService::class.java).apply {
                        action = OverlayService.ACTION_STOP
                    })
                    permissionGranted = false
                    overlayStarted = false
                    ScreenCaptureService.captureRegion = null
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(AppStrings.stopAll)
            }
        }

        Button(
            onClick = { showOnboarding = true },
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Filled.Info, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(AppStrings.showGuide)
        }
    }
}

// ─── ОНБОРДИНГ ──────────────────────────────────────────
@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    var page by remember { mutableStateOf(0) }
    val pages = AppStrings.onboardingPages
    val (title, description, emoji) = pages[page]

    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(emoji, style = MaterialTheme.typography.displayLarge)
        Spacer(Modifier.height(24.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
        )
        Spacer(Modifier.height(48.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            pages.forEachIndexed { index, _ ->
                Box(modifier = Modifier.size(if (index == page) 12.dp else 8.dp)) {
                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = if (index == page)
                                androidx.compose.ui.graphics.Color(0xFF6C5CE7)
                            else
                                androidx.compose.ui.graphics.Color(0xFFCCCCCC)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(32.dp))

        Button(
            onClick = { if (page < pages.size - 1) page++ else onDone() },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (page < pages.size - 1) AppStrings.onboardingNext else AppStrings.onboardingStart)
        }

        if (page > 0) {
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { page-- },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(AppStrings.onboardingBack) }
        }

        if (page < pages.size - 1) {
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onDone,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(AppStrings.onboardingSkip) }
        }
    }
}

@Composable
fun StepCard(
    step: String,
    title: String,
    done: Boolean,
    content: @Composable () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (done) Icons.Filled.CheckCircle else Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = if (done) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(text = title, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

// ─── БИБЛИОТЕКА ─────────────────────────────────────────
@Composable
fun LibraryScreen() {
    val context = LocalContext.current
    var titles by remember { mutableStateOf(LibraryStorage.getTitles(context)) }
    var showDialog by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newUrl by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var searchResult by remember { mutableStateOf<MangaResult?>(null) }
    var isSearching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            androidx.compose.material3.TopAppBar(
                title = { Text(AppStrings.libraryTitle) },
                actions = {
                    androidx.compose.material3.IconButton(onClick = { showSearchDialog = true }) {
                        Icon(Icons.Filled.Search, contentDescription = "AI Search")
                    }
                    androidx.compose.material3.IconButton(onClick = { showDialog = true }) {
                        Icon(Icons.Filled.Add, contentDescription = "Add")
                    }
                }
            )
        }
    ) { paddingValues ->
        if (titles.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.CollectionsBookmark,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(AppStrings.libraryEmpty, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = AppStrings.libraryEmptyHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { showSearchDialog = true }) {
                        Icon(Icons.Filled.Search, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(AppStrings.findMangaBtn)
                    }
                }
            }
        } else {
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize().padding(paddingValues).padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(titles.size) { index ->
                    val title = titles[index]
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            if (title.sourceUrl.isNotEmpty()) {
                                var url = title.sourceUrl.trim()
                                if (!url.startsWith("http")) url = "https://$url"
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(120.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CollectionsBookmark,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(text = title.name, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                            if (title.sourceUrl.isNotEmpty()) {
                                Text(
                                    text = title.sourceUrl,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // AI поиск диалог
    if (showSearchDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showSearchDialog = false; searchQuery = ""; searchResult = null; searchError = "" },
            title = { Text(AppStrings.findMangaTitle) },
            text = {
                Column {
                    androidx.compose.material3.OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text(AppStrings.MangaNameAny) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("e.g. Solo Leveling, 나 혼자만 레벨업") },
                    )
                    Spacer(Modifier.height(8.dp))

                    if (isSearching) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(AppStrings.searching)
                        }
                    }

                    if (searchError.isNotEmpty()) {
                        Text(
                            text = searchError,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }

                    searchResult?.let { result ->
                        Spacer(Modifier.height(12.dp))
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(result.title, style = MaterialTheme.typography.titleMedium)
                                if (result.originalTitle.isNotEmpty()) {
                                    Text(
                                        text = result.originalTitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                    )
                                }
                                Text(
                                    text = "${result.type} • ${result.status}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(result.description, style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.height(8.dp))
                                Text(AppStrings.sources, style = MaterialTheme.typography.labelMedium)
                                result.sources.forEach { source ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(source.name, style = MaterialTheme.typography.bodySmall)
                                            Text(
                                                text = "${if (source.isOriginal) AppStrings.original else AppStrings.international} • ${source.language.uppercase()} • ${if (source.isFree) AppStrings.free else AppStrings.paid}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (source.isOriginal)
                                                    MaterialTheme.colorScheme.primary
                                                else
                                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                            )
                                        }
                                        androidx.compose.material3.TextButton(
                                            onClick = {
                                                LibraryStorage.addTitle(context, TitleEntity(name = result.title, sourceUrl = source.url))
                                                titles = LibraryStorage.getTitles(context)
                                                showSearchDialog = false
                                                searchQuery = ""
                                                searchResult = null
                                                Toast.makeText(context, AppStrings.addedToLibrary, Toast.LENGTH_SHORT).show()
                                            }
                                        ) { Text(AppStrings.add) }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (searchQuery.isNotBlank() && !isSearching) {
                            isSearching = true
                            searchError = ""
                            searchResult = null
                            MangaSearchHelper.findManga(
                                query = searchQuery,
                                onSuccess = { result ->
                                    isSearching = false
                                    searchResult = result
                                },
                                onError = { error ->
                                    isSearching = false
                                    searchError = error
                                }
                            )
                        }
                    },
                    enabled = searchQuery.isNotBlank() && !isSearching,
                ) { Text(AppStrings.search) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    onClick = { showSearchDialog = false; searchQuery = ""; searchResult = null; searchError = "" }
                ) { Text(AppStrings.cancel) }
            }
        )
    }

    // Ручное добавление
    if (showDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showDialog = false; newName = ""; newUrl = "" },
            title = { Text(AppStrings.addTitle) },
            text = {
                Column {
                    androidx.compose.material3.OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text(AppStrings.MangaName) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Spacer(Modifier.height(8.dp))
                    androidx.compose.material3.OutlinedTextField(
                        value = newUrl,
                        onValueChange = { newUrl = it },
                        label = { Text(AppStrings.urlOptional) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (newName.isNotBlank()) {
                        LibraryStorage.addTitle(context, TitleEntity(name = newName.trim(), sourceUrl = newUrl.trim()))
                        titles = LibraryStorage.getTitles(context)
                        showDialog = false; newName = ""; newUrl = ""
                    }
                }) { Text(AppStrings.add) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    onClick = { showDialog = false; newName = ""; newUrl = "" }
                ) { Text(AppStrings.cancel) }
            }
        )
    }
}

// ─── АККАУНТ ────────────────────────────────────────────
@Composable
fun AccountScreen() {
    val context = LocalContext.current
    var isEnglish by remember { mutableStateOf(AppStrings.isEnglish) }
    var selectedVoiceIdx by remember { mutableStateOf(ElevenLabsHelper.selectedVoiceIndex) }
    var selectedSourceLang by remember { mutableStateOf(OcrHelper.selectedSourceLang) }
    var selectedTarget by remember {
        mutableStateOf(
            context.getSharedPreferences("bubblevoice_prefs", Context.MODE_PRIVATE)
                .getString("target_lang", "RU") ?: "RU"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        Text(AppStrings.accountTitle, style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(24.dp))

        // ── Язык интерфейса ──
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(AppStrings.interfaceLanguage, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            AppStrings.isEnglish = true
                            isEnglish = true
                            context.getSharedPreferences("bubblevoice_prefs", Context.MODE_PRIVATE)
                                .edit().putBoolean("is_english", true).apply()
                            context.startService(Intent(context, OverlayService::class.java).apply {
                                action = OverlayService.ACTION_STOP
                            })
                            context.startService(Intent(context, ScreenCaptureService::class.java).apply {
                                action = ScreenCaptureService.ACTION_STOP
                            })
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isEnglish) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (isEnglish) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface,
                        )
                    ) { Text("🇺🇸 English") }

                    Button(
                        onClick = {
                            AppStrings.isEnglish = false
                            isEnglish = false
                            context.getSharedPreferences("bubblevoice_prefs", Context.MODE_PRIVATE)
                                .edit().putBoolean("is_english", false).apply()
                            context.startService(Intent(context, OverlayService::class.java).apply {
                                action = OverlayService.ACTION_STOP
                            })
                            context.startService(Intent(context, ScreenCaptureService::class.java).apply {
                                action = ScreenCaptureService.ACTION_STOP
                            })
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (!isEnglish) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (!isEnglish) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface,
                        )
                    ) { Text("🇷🇺 Русский") }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ── Тариф ──
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(AppStrings.tariff, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(AppStrings.pilotPeriod, style = MaterialTheme.typography.bodyLarge)
                    androidx.compose.material3.Badge { Text(AppStrings.freeLabel) }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = AppStrings.charsPerMonth,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // ── Язык оригинала ──
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(AppStrings.sourceLanguage, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                AppStrings.sourceLanguages.forEach { (code, name) ->
                    val isSelected = selectedSourceLang == code
                    Button(
                        onClick = {
                            OcrHelper.selectedSourceLang = code
                            selectedSourceLang = code
                            context.getSharedPreferences("bubblevoice_prefs", Context.MODE_PRIVATE)
                                .edit().putString("source_lang", code).apply()
                            Toast.makeText(context, if (AppStrings.isEnglish) "Language: $name" else "Язык: $name", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface,
                        )
                    ) { Text("$name ${if (isSelected) "✓" else ""}") }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ── Язык перевода ──
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(AppStrings.targetLanguage, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                AppStrings.targetLanguages.forEach { (code, name) ->
                    val isSelected = selectedTarget == code
                    Button(
                        onClick = {
                            selectedTarget = code
                            TranslationHelper.targetLanguage = code
                            context.getSharedPreferences("bubblevoice_prefs", Context.MODE_PRIVATE)
                                .edit().putString("target_lang", code).apply()
                            Toast.makeText(context, if (AppStrings.isEnglish) "Translate to: $name" else "Перевод на: $name", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface,
                        )
                    ) { Text("$name ${if (isSelected) "✓" else ""}") }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ── Голос ──
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(AppStrings.voiceTitle, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                ElevenLabsHelper.voices.forEachIndexed { index, (_, name, emoji) ->
                    val isSelected = selectedVoiceIdx == index
                    val isLocked = name.contains("🔒")
                    Button(
                        onClick = {
                            if (isLocked) {
                                Toast.makeText(
                                    context,
                                    if (AppStrings.isEnglish) "Available with subscription" else "Доступно по подписке",
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@Button
                            }
                            ElevenLabsHelper.selectedVoiceIndex = index
                            selectedVoiceIdx = index
                            context.getSharedPreferences("bubblevoice_prefs", Context.MODE_PRIVATE)
                                .edit().putInt("voice_index", index).apply()
                            Toast.makeText(context, "$emoji $name", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primary
                            else if (isLocked) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = if (isLocked) 0.4f else 1f),
                        )
                    ) { Text("$emoji $name ${if (isSelected) "✓" else ""}") }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}