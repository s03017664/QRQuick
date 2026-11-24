package com.qrquick.app

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var sharedImageUrisState = mutableStateOf<List<Uri>>(emptyList())
    private var sharedTextUrlState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)
        setContent {
            QRQuickApp(
                sharedImageUris = sharedImageUrisState.value,
                onSharedImagesConsumed = { sharedImageUrisState.value = emptyList() },
                sharedTextUrl = sharedTextUrlState.value,
                onSharedTextConsumed = { sharedTextUrlState.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                if (intent.type?.startsWith("image/") == true) {
                    val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(Intent.EXTRA_STREAM)
                    }
                    if (uri != null) sharedImageUrisState.value = listOf(uri)
                } else if (intent.type == "text/plain") {
                    val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                    if (!text.isNullOrBlank()) sharedTextUrlState.value = QrUtils.extractFirstUrl(text)
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                if (intent.type?.startsWith("image/") == true) {
                    val uris = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
                    }
                    if (!uris.isNullOrEmpty()) sharedImageUrisState.value = uris
                }
            }
        }
    }
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF2563EB),
    onPrimary = Color.White,
    secondary = Color(0xFF06B6D4),
    background = Color(0xFFF1F5F9),
    surface = Color.White,
    surfaceVariant = Color(0xFFE2E8F0)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF0F172A),
    secondary = Color(0xFF22D3EE),
    background = Color(0xFF0B1120),
    surface = Color(0xFF111827),
    surfaceVariant = Color(0xFF1E293B)
)

data class BatchScanResult(
    val index: Int,
    val decoded: String?,
    val isUrl: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QRQuickApp(
    sharedImageUris: List<Uri>,
    onSharedImagesConsumed: () -> Unit,
    sharedTextUrl: String?,
    onSharedTextConsumed: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var themeMode by remember { mutableStateOf(HistoryStore.getThemeMode(context)) }
    val isDark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var urlInput by remember { mutableStateOf("https://www.google.com") }
    var noteInput by remember { mutableStateOf("") }
    var ecLevel by remember { mutableStateOf(ErrorCorrectionLevel.M) }
    var showWatermark by remember { mutableStateOf(true) }
    var autoOpenChrome by remember { mutableStateOf(HistoryStore.getAutoOpenChrome(context)) }

    var isScanning by remember { mutableStateOf(false) }
    var showCameraScanner by remember { mutableStateOf(false) }
    var scanStatusMessage by remember { mutableStateOf<String?>(null) }
    var batchScanResults by remember { mutableStateOf<List<BatchScanResult>>(emptyList()) }

    var historyItems by remember { mutableStateOf(HistoryStore.loadHistory(context)) }
    var historySearch by remember { mutableStateOf("") }
    var historyFilter by remember { mutableStateOf("all") }
    var editingItem by remember { mutableStateOf<HistoryItem?>(null) }

    // GitHub Gist Sync Dialog state
    var showGistDialog by remember { mutableStateOf(false) }
    var gistToken by remember { mutableStateOf(HistoryStore.getGistToken(context)) }
    var gistId by remember { mutableStateOf(HistoryStore.getGistId(context)) }
    var isSyncingGist by remember { mutableStateOf(false) }
    var gistStatusMsg by remember { mutableStateOf<String?>(null) }

    val qrBitmap: Bitmap? = remember(urlInput, noteInput, ecLevel, showWatermark) {
        val normalized = QrUtils.normalizeUrl(urlInput)
        if (normalized.isBlank()) null else QrUtils.generateQrBitmap(
            content = normalized,
            sizePx = 840,
            ecLevel = ecLevel,
            caption = if (showWatermark) noteInput else null
        )
    }

    fun handleLiveCameraResult(raw: String) {
        showCameraScanner = false
        val norm = QrUtils.normalizeUrl(raw)
        val isUrl = QrUtils.isWebUrl(norm)
        historyItems = HistoryStore.addItem(context, "scan", if (isUrl) norm else raw, "相機掃描")
        batchScanResults = listOf(BatchScanResult(1, if (isUrl) norm else raw, isUrl))
        if (isUrl && autoOpenChrome) {
            val (_, msg) = QrUtils.openInChrome(context, norm)
            scanStatusMessage = msg
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        } else {
            scanStatusMessage = if (isUrl) "相機掃描成功，點擊按鈕以 Chrome 開啟" else "相機已掃描文字內容"
        }
    }

    fun scanPhotoUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        scope.launch {
            isScanning = true
            scanStatusMessage = "正在掃描 ${uris.size} 張相片..."
            val results = mutableListOf<BatchScanResult>()
            var updatedHistory = historyItems

            uris.forEachIndexed { idx, uri ->
                val decoded = QrUtils.decodeQrFromUri(context, uri)
                if (!decoded.isNullOrBlank()) {
                    val norm = QrUtils.normalizeUrl(decoded)
                    val isUrl = QrUtils.isWebUrl(norm)
                    updatedHistory = HistoryStore.addItem(context, "scan", if (isUrl) norm else decoded)
                    results.add(BatchScanResult(idx + 1, if (isUrl) norm else decoded, isUrl))
                } else {
                    results.add(BatchScanResult(idx + 1, null, false))
                }
            }

            historyItems = updatedHistory
            batchScanResults = results
            isScanning = false

            val okList = results.filter { !it.decoded.isNullOrBlank() }
            if (uris.size == 1 && okList.size == 1) {
                val first = okList.first()
                if (first.isUrl && autoOpenChrome) {
                    val (_, msg) = QrUtils.openInChrome(context, first.decoded!!)
                    scanStatusMessage = msg
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                } else {
                    scanStatusMessage = if (first.isUrl) "已辨識網址，點擊按鈕以 Chrome 開啟" else "已掃描文字內容"
                }
            } else if (okList.isNotEmpty()) {
                scanStatusMessage = "批次掃描完成：${okList.size} / ${uris.size} 張辨識成功並已存入歷史紀錄"
                Toast.makeText(context, "成功辨識 ${okList.size} 個 QR Code", Toast.LENGTH_SHORT).show()
            } else {
                scanStatusMessage = "相片中找不到清晰的 QR Code，請換張相片重試"
                Toast.makeText(context, "未偵測到 QR Code", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) showCameraScanner = true
        else Toast.makeText(context, "需要相機權限才能使用即時掃描", Toast.LENGTH_SHORT).show()
    }

    fun launchLiveCamera() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (granted) showCameraScanner = true
        else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    LaunchedEffect(sharedImageUris) {
        if (sharedImageUris.isNotEmpty()) {
            selectedTab = 1
            scanPhotoUris(sharedImageUris)
            onSharedImagesConsumed()
        }
    }

    LaunchedEffect(sharedTextUrl) {
        if (!sharedTextUrl.isNullOrBlank()) {
            urlInput = sharedTextUrl
            selectedTab = 0
            historyItems = HistoryStore.addItem(context, "gen", QrUtils.normalizeUrl(sharedTextUrl))
            Toast.makeText(context, "已從分享內容生成 QR Code", Toast.LENGTH_SHORT).show()
            onSharedTextConsumed()
        }
    }

    val singlePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) scanPhotoUris(listOf(uri)) }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 15)
    ) { uris -> if (uris.isNotEmpty()) scanPhotoUris(uris) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(HistoryStore.exportToJson(historyItems).toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(context, "已匯出 JSON 備份檔", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "匯出失敗：${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(HistoryStore.exportToCsv(historyItems).toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(context, "已匯出 Excel 相容 CSV 檔", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "匯出失敗：${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                val (merged, count) = HistoryStore.importFromJson(context, text)
                historyItems = merged
                Toast.makeText(context, "成功匯入 $count 筆紀錄", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(context, "匯入失敗：JSON 格式不正確", Toast.LENGTH_SHORT).show()
            }
        }
    }

    MaterialTheme(colorScheme = if (isDark) DarkColors else LightColors) {
        if (showCameraScanner) {
            CameraScannerDialog(
                onQrDetected = { handleLiveCameraResult(it) },
                onDismiss = { showCameraScanner = false }
            )
        }

        if (editingItem != null) {
            var draftTitle by remember(editingItem) { mutableStateOf(editingItem!!.title) }
            AlertDialog(
                onDismissRequest = { editingItem = null },
                title = { Text("編輯網址備註") },
                text = {
                    OutlinedTextField(
                        value = draftTitle,
                        onValueChange = { draftTitle = it },
                        label = { Text("備註／標題（留空可清除）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        historyItems = HistoryStore.updateTitle(context, editingItem!!.id, draftTitle)
                        editingItem = null
                        Toast.makeText(context, "已更新備註", Toast.LENGTH_SHORT).show()
                    }) { Text("儲存") }
                },
                dismissButton = {
                    TextButton(onClick = { editingItem = null }) { Text("取消") }
                }
            )
        }

        if (showGistDialog) {
            AlertDialog(
                onDismissRequest = { if (!isSyncingGist) showGistDialog = false },
                title = { Text("GitHub Gist 雲端雙向同步") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "輸入具備 gist 權限的 GitHub Token；首次同步留空 Gist ID 將自動尋找或建立私密 Gist（qrquick_history.json），與電腦版 PWA 雙向同步。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = gistToken,
                            onValueChange = { gistToken = it },
                            label = { Text("GitHub Token (gist 權限)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = gistId,
                            onValueChange = { gistId = it },
                            label = { Text("Gist ID（選填，留空自動建立／尋找）") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (isSyncingGist) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("正在與 GitHub Gist 雙向同步...", style = MaterialTheme.typography.bodySmall)
                            }
                        } else if (!gistStatusMsg.isNullOrBlank()) {
                            Text(gistStatusMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        enabled = !isSyncingGist,
                        onClick = {
                            scope.launch {
                                isSyncingGist = true
                                gistStatusMsg = null
                                val res = GistSyncManager.syncBidirectional(context, gistToken, gistId)
                                isSyncingGist = false
                                gistStatusMsg = res.message
                                if (res.gistId.isNotBlank()) gistId = res.gistId
                                if (res.mergedItems != null) historyItems = res.mergedItems
                                Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
                            }
                        }
                    ) { Text("立即雙向同步") }
                },
                dismissButton = {
                    TextButton(enabled = !isSyncingGist, onClick = { showGistDialog = false }) { Text("關閉") }
                }
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpandedScreen = maxWidth >= 600.dp

            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("QRQuick", fontWeight = FontWeight.ExtraBold)
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = "v${BuildConfig.VERSION_NAME}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(onClick = { showGistDialog = true }) {
                                Icon(Icons.Default.CloudSync, contentDescription = "GitHub Gist 雲端同步")
                            }
                            IconButton(onClick = {
                                val next = if (isDark) "light" else "dark"
                                themeMode = next
                                HistoryStore.setThemeMode(context, next)
                            }) {
                                Icon(
                                    imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                                    contentDescription = "切換深淺色模式"
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                },
                bottomBar = {
                    if (!isExpandedScreen) {
                        NavigationBar {
                            NavigationBarItem(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                icon = { Icon(Icons.Default.QrCode2, contentDescription = null) },
                                label = { Text("生成 QR") }
                            )
                            NavigationBarItem(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                icon = { Icon(Icons.Default.ImageSearch, contentDescription = null) },
                                label = { Text("掃描 QR") }
                            )
                            NavigationBarItem(
                                selected = selectedTab == 2,
                                onClick = { selectedTab = 2 },
                                icon = { Icon(Icons.Default.History, contentDescription = null) },
                                label = { Text("紀錄 (${historyItems.size})") }
                            )
                        }
                    }
                }
            ) { innerPadding ->
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(scrollState)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val renderGen: @Composable () -> Unit = {
                        GeneratorCard(
                            urlInput = urlInput,
                            onUrlChange = { urlInput = it },
                            noteInput = noteInput,
                            onNoteChange = { noteInput = it },
                            ecLevel = ecLevel,
                            onEcLevelChange = { ecLevel = it },
                            showWatermark = showWatermark,
                            onShowWatermarkChange = { showWatermark = it },
                            qrBitmap = qrBitmap,
                            onSaveHistory = {
                                val norm = QrUtils.normalizeUrl(urlInput)
                                if (norm.isNotBlank()) historyItems = HistoryStore.addItem(context, "gen", norm, noteInput)
                            }
                        )
                    }
                    val renderScan: @Composable () -> Unit = {
                        PhotoScannerCard(
                            autoOpenChrome = autoOpenChrome,
                            onAutoOpenChange = {
                                autoOpenChrome = it
                                HistoryStore.setAutoOpenChrome(context, it)
                            },
                            isScanning = isScanning,
                            scanStatusMessage = scanStatusMessage,
                            batchResults = batchScanResults,
                            onOpenLiveCamera = { launchLiveCamera() },
                            onPickSinglePhoto = {
                                singlePhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onPickMultiPhotos = {
                                multiPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        )
                    }
                    val renderHistory: @Composable () -> Unit = {
                        HistoryCard(
                            items = historyItems,
                            searchQuery = historySearch,
                            onSearchChange = { historySearch = it },
                            filter = historyFilter,
                            onFilterChange = { historyFilter = it },
                            onLoadToGenerator = { item ->
                                urlInput = item.content
                                noteInput = item.title
                                selectedTab = 0
                            },
                            onTogglePin = { id -> historyItems = HistoryStore.togglePin(context, id) },
                            onEditTitle = { item -> editingItem = item },
                            onDeleteItem = { id -> historyItems = HistoryStore.deleteItem(context, id) },
                            onOpenGistSync = { showGistDialog = true },
                            onExportCsv = { exportCsvLauncher.launch("QRQuick_history.csv") },
                            onExportJson = { exportJsonLauncher.launch("QRQuick_backup.json") },
                            onImportJson = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                            onClearUnpinned = {
                                historyItems = HistoryStore.clearUnpinned(context)
                                Toast.makeText(context, "已清空非置頂紀錄", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }

                    if (isExpandedScreen) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(modifier = Modifier.weight(1f)) { renderGen() }
                            Box(modifier = Modifier.weight(1f)) { renderScan() }
                        }
                        renderHistory()
                    } else {
                        when (selectedTab) {
                            0 -> renderGen()
                            1 -> renderScan()
                            else -> renderHistory()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GeneratorCard(
    urlInput: String,
    onUrlChange: (String) -> Unit,
    noteInput: String,
    onNoteChange: (String) -> Unit,
    ecLevel: ErrorCorrectionLevel,
    onEcLevelChange: (ErrorCorrectionLevel) -> Unit,
    showWatermark: Boolean,
    onShowWatermarkChange: (Boolean) -> Unit,
    qrBitmap: Bitmap?,
    onSaveHistory: () -> Unit
) {
    val context = LocalContext.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("1. URL 直接生成 QR Code", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            OutlinedTextField(
                value = urlInput,
                onValueChange = onUrlChange,
                label = { Text("輸入或貼上網址 (URL)") },
                placeholder = { Text("https://www.google.com") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    IconButton(onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                        if (!clip.isNullOrBlank()) {
                            onUrlChange(clip.trim())
                            Toast.makeText(context, "已貼上網址", Toast.LENGTH_SHORT).show()
                        }
                    }) {
                        Icon(Icons.Default.ContentPaste, contentDescription = "貼上")
                    }
                }
            )

            OutlinedTextField(
                value = noteInput,
                onValueChange = onNoteChange,
                label = { Text("備註／標題（選填，可印在 QR 底部）") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(ErrorCorrectionLevel.L to "L", ErrorCorrectionLevel.M to "M", ErrorCorrectionLevel.Q to "Q", ErrorCorrectionLevel.H to "H")
                    .forEach { (lvl, label) ->
                        FilterChip(selected = ecLevel == lvl, onClick = { onEcLevelChange(lvl) }, label = { Text(label) })
                    }
                Spacer(Modifier.weight(1f))
                Checkbox(checked = showWatermark, onCheckedChange = onShowWatermarkChange)
                Text("底部標籤", style = MaterialTheme.typography.bodySmall)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .padding(18.dp),
                contentAlignment = Alignment.Center
            ) {
                if (qrBitmap != null) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = "生成的 QR Code",
                        modifier = Modifier
                            .size(240.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .padding(6.dp)
                    )
                } else {
                    Text("請輸入網址以即時生成 QR Code", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (qrBitmap != null) {
                            onSaveHistory()
                            val ok = QrUtils.saveBitmapToGallery(context, qrBitmap, "QRQuick_${System.currentTimeMillis()}.png")
                            Toast.makeText(context, if (ok) "已存至相簿 Pictures/QRQuick" else "儲存失敗", Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = qrBitmap != null,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("存相簿")
                }

                FilledTonalButton(
                    onClick = {
                        if (qrBitmap != null) {
                            onSaveHistory()
                            QrUtils.shareBitmap(context, qrBitmap)
                        }
                    },
                    enabled = qrBitmap != null,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("分享圖")
                }
            }
        }
    }
}

@Composable
private fun PhotoScannerCard(
    autoOpenChrome: Boolean,
    onAutoOpenChange: (Boolean) -> Unit,
    isScanning: Boolean,
    scanStatusMessage: String?,
    batchResults: List<BatchScanResult>,
    onOpenLiveCamera: () -> Unit,
    onPickSinglePhoto: () -> Unit,
    onPickMultiPhotos: () -> Unit
) {
    val context = LocalContext.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("2. 掃描相片／即時相機開 Chrome", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("掃描後自動以 Chrome 開啟網頁", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                        Text("支援即時相機、相簿選圖或系統分享圖片", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = autoOpenChrome, onCheckedChange = onAutoOpenChange)
                }
            }

            Button(
                onClick = onOpenLiveCamera,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("即時相機掃描 QR Code", fontWeight = FontWeight.Bold)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = onPickSinglePhoto,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.ImageSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("單張相片", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onPickMultiPhotos,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("多張批次", fontWeight = FontWeight.SemiBold)
                }
            }

            if (isScanning) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("正在辨識相片中的 QR Code...")
                }
            }

            if (!scanStatusMessage.isNullOrBlank()) {
                Text(
                    text = scanStatusMessage,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            batchResults.forEach { res ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (res.decoded != null) "結果 #${res.index} 辨識成功" else "結果 #${res.index} 未偵測到 QR Code",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (res.decoded != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                        if (res.decoded != null) {
                            Text(res.decoded, style = MaterialTheme.typography.bodyMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (res.isUrl) {
                                    Button(onClick = { QrUtils.openInChrome(context, res.decoded) }) {
                                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Chrome 開啟")
                                    }
                                }
                                OutlinedButton(onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("QRQuick", res.decoded))
                                    Toast.makeText(context, "已複製", Toast.LENGTH_SHORT).show()
                                }) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("複製")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryCard(
    items: List<HistoryItem>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    filter: String,
    onFilterChange: (String) -> Unit,
    onLoadToGenerator: (HistoryItem) -> Unit,
    onTogglePin: (Long) -> Unit,
    onEditTitle: (HistoryItem) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onOpenGistSync: () -> Unit,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onClearUnpinned: () -> Unit
) {
    val context = LocalContext.current
    val filtered = remember(items, searchQuery, filter) {
        val q = searchQuery.trim().lowercase()
        items.filter { item ->
            val matchFilter = when (filter) {
                "pinned" -> item.pinned
                "gen" -> item.type == "gen"
                "scan" -> item.type == "scan"
                else -> true
            }
            val matchQuery = q.isEmpty() || item.content.lowercase().contains(q) || item.title.lowercase().contains(q)
            matchFilter && matchQuery
        }
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("URL 歷史紀錄 (${filtered.size}/${items.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row {
                    IconButton(onClick = onOpenGistSync) { Icon(Icons.Default.CloudSync, contentDescription = "Gist 同步") }
                    IconButton(onClick = onExportCsv) { Icon(Icons.Default.TableView, contentDescription = "匯出 Excel CSV") }
                    IconButton(onClick = onExportJson) { Icon(Icons.Default.Download, contentDescription = "匯出 JSON") }
                    IconButton(onClick = onImportJson) { Icon(Icons.Default.UploadFile, contentDescription = "匯入 JSON") }
                    IconButton(onClick = onClearUnpinned) { Icon(Icons.Default.DeleteOutline, contentDescription = "清空非置頂紀錄") }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("搜尋網址或自訂備註...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("all" to "全部", "pinned" to "置頂", "gen" to "生成", "scan" to "掃描").forEach { (key, label) ->
                    FilterChip(selected = filter == key, onClick = { onFilterChange(key) }, label = { Text(label) })
                }
            }

            if (filtered.isEmpty()) {
                Text("找不到符合條件的歷史紀錄。", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            } else {
                filtered.take(40).forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (item.pinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = (if (item.pinned) "★ " else "") + if (item.type == "scan") "掃描紀錄" else "生成 QR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Row {
                                    IconButton(onClick = { onTogglePin(item.id) }, modifier = Modifier.size(32.dp)) {
                                        Icon(
                                            imageVector = if (item.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                            contentDescription = "置頂",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(onClick = { onEditTitle(item) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Default.Edit, contentDescription = "編輯備註", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onDeleteItem(item.id) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "刪除", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            if (item.title.isNotBlank()) {
                                Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = item.content,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (QrUtils.isWebUrl(QrUtils.normalizeUrl(item.content))) {
                                    TextButton(onClick = { QrUtils.openInChrome(context, item.content) }) {
                                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Chrome 開啟")
                                    }
                                }
                                TextButton(onClick = { onLoadToGenerator(item) }) {
                                    Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("轉 QR")
                                }
                                TextButton(onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("QRQuick", item.content))
                                    Toast.makeText(context, "已複製", Toast.LENGTH_SHORT).show()
                                }) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("複製")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
