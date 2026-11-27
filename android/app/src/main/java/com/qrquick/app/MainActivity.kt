package com.qrquick.app

import android.Manifest
import android.app.Activity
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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Fullscreen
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
import androidx.compose.material.icons.filled.Wifi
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
                if (intent.type?.startsWith("image/") == true || intent.type == "application/pdf") {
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
    background = Color(0xFFEEF2FF),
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

private data class QrColorPreset(val name: String, val fgInt: Int, val bgInt: Int)

private val QR_COLOR_PRESETS = listOf(
    QrColorPreset("深藍黑", android.graphics.Color.parseColor("#0F172A"), android.graphics.Color.WHITE),
    QrColorPreset("靛藍", android.graphics.Color.parseColor("#1E3A8A"), android.graphics.Color.WHITE),
    QrColorPreset("森綠", android.graphics.Color.parseColor("#065F46"), android.graphics.Color.WHITE),
    QrColorPreset("暖棕", android.graphics.Color.parseColor("#7C2D12"), android.graphics.Color.parseColor("#FFFBEB")),
    QrColorPreset("紫羅蘭", android.graphics.Color.parseColor("#581C87"), android.graphics.Color.WHITE)
)

data class BatchScanResult(
    val index: Int,
    val decoded: String?,
    val inspection: QrInspection?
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
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var themeMode by remember { mutableStateOf(HistoryStore.getThemeMode(context)) }
    val isDark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var genMode by remember { mutableStateOf("url") }
    var urlInput by remember { mutableStateOf("https://www.google.com") }
    var wifiSsid by remember { mutableStateOf("") }
    var wifiPass by remember { mutableStateOf("") }
    var wifiEnc by remember { mutableStateOf("WPA") }
    var wifiHidden by remember { mutableStateOf(false) }
    var plainTextInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    var ecLevel by remember { mutableStateOf(ErrorCorrectionLevel.M) }
    var selectedPresetIdx by remember { mutableIntStateOf(0) }
    var showWatermark by remember { mutableStateOf(true) }
    var showFullscreenQr by remember { mutableStateOf(false) }
    var previewBeforeOpen by remember { mutableStateOf(HistoryStore.getPreviewBeforeOpen(context)) }

    var isScanning by remember { mutableStateOf(false) }
    var showCameraScanner by remember { mutableStateOf(false) }
    var pendingPreviewInspection by remember { mutableStateOf<QrInspection?>(null) }
    var scanStatusMessage by remember { mutableStateOf<String?>(null) }
    var batchScanResults by remember { mutableStateOf<List<BatchScanResult>>(emptyList()) }

    var historyItems by remember { mutableStateOf(HistoryStore.loadHistory(context)) }
    var historySearch by remember { mutableStateOf("") }
    var historyFilter by remember { mutableStateOf("all") }
    var editingItem by remember { mutableStateOf<HistoryItem?>(null) }

    var showGistDialog by remember { mutableStateOf(false) }
    var gistToken by remember { mutableStateOf(HistoryStore.getGistToken(context)) }
    var gistId by remember { mutableStateOf(HistoryStore.getGistId(context)) }
    var isSyncingGist by remember { mutableStateOf(false) }
    var gistStatusMsg by remember { mutableStateOf<String?>(null) }

    val activePayload: String = remember(genMode, urlInput, wifiSsid, wifiPass, wifiEnc, wifiHidden, plainTextInput) {
        when (genMode) {
            "wifi" -> QrUtils.buildWifiQrString(wifiSsid, wifiPass, wifiEnc, wifiHidden)
            "text" -> plainTextInput.trim()
            else -> QrUtils.normalizeUrl(urlInput)
        }
    }

    val preset = QR_COLOR_PRESETS[selectedPresetIdx]
    val qrBitmap: Bitmap? = remember(activePayload, noteInput, ecLevel, showWatermark, selectedPresetIdx) {
        if (activePayload.isBlank()) null else QrUtils.generateQrBitmap(
            content = activePayload,
            sizePx = 840,
            ecLevel = ecLevel,
            caption = if (showWatermark) noteInput else null,
            fgColor = preset.fgInt,
            bgColor = preset.bgInt
        )
    }

    fun handleLiveCameraResult(raw: String) {
        showCameraScanner = false
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        val info = QrUtils.inspectQrContent(raw)
        val autoTitle = info.wifiInfo?.let { "Wi-Fi: ${it.ssid}" } ?: info.categoryLabel
        historyItems = HistoryStore.addItem(context, "scan", info.normalizedContent, autoTitle)
        batchScanResults = listOf(BatchScanResult(1, info.normalizedContent, info))
        scanStatusMessage = "${info.categoryEmoji} 已辨識：${info.categoryLabel}"

        if (previewBeforeOpen) {
            pendingPreviewInspection = info
        } else if (info.isUrl) {
            val (_, msg) = QrUtils.openInChrome(context, info.normalizedContent)
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        } else {
            pendingPreviewInspection = info
        }
    }

    fun scanFileUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        scope.launch {
            isScanning = true
            scanStatusMessage = "正在掃描 ${uris.size} 個檔案..."
            val results = mutableListOf<BatchScanResult>()
            var updatedHistory = historyItems

            uris.forEachIndexed { idx, uri ->
                val decoded = QrUtils.decodeQrFromUri(context, uri)
                if (!decoded.isNullOrBlank()) {
                    val info = QrUtils.inspectQrContent(decoded)
                    val autoTitle = info.wifiInfo?.let { "Wi-Fi: ${it.ssid}" } ?: info.categoryLabel
                    updatedHistory = HistoryStore.addItem(context, "scan", info.normalizedContent, autoTitle)
                    results.add(BatchScanResult(idx + 1, info.normalizedContent, info))
                } else {
                    results.add(BatchScanResult(idx + 1, null, null))
                }
            }

            historyItems = updatedHistory
            batchScanResults = results
            isScanning = false

            val okList = results.filter { it.inspection != null }
            if (okList.isNotEmpty()) haptics.performHapticFeedback(HapticFeedbackType.LongPress)

            if (uris.size == 1 && okList.size == 1) {
                val info = okList.first().inspection!!
                scanStatusMessage = "${info.categoryEmoji} 已辨識：${info.categoryLabel}"
                if (previewBeforeOpen) {
                    pendingPreviewInspection = info
                } else if (info.isUrl) {
                    val (_, msg) = QrUtils.openInChrome(context, info.normalizedContent)
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                } else {
                    pendingPreviewInspection = info
                }
            } else if (okList.isNotEmpty()) {
                scanStatusMessage = "批次掃描完成：${okList.size} / ${uris.size} 個檔案辨識成功"
                Toast.makeText(context, "成功辨識 ${okList.size} 個 QR Code", Toast.LENGTH_SHORT).show()
            } else {
                scanStatusMessage = "檔案中找不到清晰的 QR Code，請換個檔案重試"
                Toast.makeText(context, "未偵測到 QR Code", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun pasteImageFromClipboard() {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = cm.primaryClip
        if (clip == null || clip.itemCount == 0) {
            Toast.makeText(context, "剪貼簿目前是空的，請先複製圖片或截圖", Toast.LENGTH_SHORT).show()
            return
        }
        val item = clip.getItemAt(0)
        if (item.uri != null) {
            scanFileUris(listOf(item.uri))
            return
        }
        val text = item.coerceToText(context)?.toString()?.trim().orEmpty()
        if (text.startsWith("<svg", ignoreCase = true) && text.contains("</svg>", ignoreCase = true)) {
            scope.launch {
                isScanning = true
                scanStatusMessage = "正在解析剪貼簿中的 SVG QR Code..."
                val decoded = QrUtils.decodeQrFromSvgText(text)
                isScanning = false
                if (!decoded.isNullOrBlank()) {
                    handleLiveCameraResult(decoded)
                } else {
                    scanStatusMessage = "剪貼簿 SVG 中找不到清晰的 QR Code"
                    Toast.makeText(context, "未偵測到 QR Code", Toast.LENGTH_SHORT).show()
                }
            }
            return
        }
        Toast.makeText(context, "剪貼簿裡沒有圖片（可先截圖複製，或在瀏覽器長按圖片選「複製圖片」）", Toast.LENGTH_LONG).show()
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
            scanFileUris(sharedImageUris)
            onSharedImagesConsumed()
        }
    }

    LaunchedEffect(sharedTextUrl) {
        if (!sharedTextUrl.isNullOrBlank()) {
            genMode = "url"
            urlInput = sharedTextUrl
            selectedTab = 0
            historyItems = HistoryStore.addItem(context, "gen", QrUtils.normalizeUrl(sharedTextUrl))
            Toast.makeText(context, "已從分享內容生成 QR Code", Toast.LENGTH_SHORT).show()
            onSharedTextConsumed()
        }
    }

    val singlePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) scanFileUris(listOf(uri)) }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 15)
    ) { uris -> if (uris.isNotEmpty()) scanFileUris(uris) }

    // 支援匯入 .svg、.pdf、.webp、.jfif、.bmp、.gif、.png、.jpg 等任何檔案格式
    val anyFileQrPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris -> if (uris.isNotEmpty()) scanFileUris(uris) }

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
        if (pendingPreviewInspection != null) {
            SmartScanPreviewDialog(
                inspection = pendingPreviewInspection!!,
                onDismiss = { pendingPreviewInspection = null },
                onOpenUrl = { urlToOpen ->
                    pendingPreviewInspection = null
                    val (_, msg) = QrUtils.openInChrome(context, urlToOpen)
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                },
                onCopy = { textToCopy, label ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("QRQuick", textToCopy))
                    Toast.makeText(context, "已複製$label", Toast.LENGTH_SHORT).show()
                }
            )
        }

        if (showFullscreenQr && qrBitmap != null) {
            FullscreenQrDialog(
                bitmap = qrBitmap,
                caption = noteInput.trim().ifEmpty { activePayload },
                onDismiss = { showFullscreenQr = false }
            )
        }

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
                title = { Text("編輯備註") },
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
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(Brush.linearGradient(listOf(Color(0xFF1E1B4B), Color(0xFF2563EB), Color(0xFF06B6D4)))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("QR", color = Color.White, fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelMedium)
                                }
                                Spacer(Modifier.width(10.dp))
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
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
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
                                label = { Text("掃描匯入") }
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
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Quick stats banner
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatBadge("總紀錄 ${historyItems.size}")
                        StatBadge("置頂 ${historyItems.count { it.pinned }}")
                        StatBadge(if (previewBeforeOpen) "先預覽確認" else "掃描直開")
                    }

                    val renderGen: @Composable () -> Unit = {
                        GeneratorCard(
                            genMode = genMode,
                            onModeChange = { genMode = it },
                            urlInput = urlInput,
                            onUrlChange = { urlInput = it },
                            wifiSsid = wifiSsid,
                            onWifiSsidChange = { wifiSsid = it },
                            wifiPass = wifiPass,
                            onWifiPassChange = { wifiPass = it },
                            wifiEnc = wifiEnc,
                            onWifiEncChange = { wifiEnc = it },
                            wifiHidden = wifiHidden,
                            onWifiHiddenChange = { wifiHidden = it },
                            plainTextInput = plainTextInput,
                            onPlainTextChange = { plainTextInput = it },
                            noteInput = noteInput,
                            onNoteChange = { noteInput = it },
                            ecLevel = ecLevel,
                            onEcLevelChange = { ecLevel = it },
                            selectedPresetIdx = selectedPresetIdx,
                            onPresetChange = { selectedPresetIdx = it },
                            showWatermark = showWatermark,
                            onShowWatermarkChange = { showWatermark = it },
                            qrBitmap = qrBitmap,
                            onOpenFullscreen = { if (qrBitmap != null) showFullscreenQr = true },
                            onSaveHistory = {
                                if (activePayload.isNotBlank()) {
                                    val autoTitle = noteInput.trim().ifEmpty {
                                        if (genMode == "wifi") "Wi-Fi: ${wifiSsid.trim()}" else ""
                                    }
                                    historyItems = HistoryStore.addItem(context, "gen", activePayload, autoTitle)
                                }
                            }
                        )
                    }
                    val renderScan: @Composable () -> Unit = {
                        PhotoScannerCard(
                            previewBeforeOpen = previewBeforeOpen,
                            onPreviewBeforeOpenChange = {
                                previewBeforeOpen = it
                                HistoryStore.setPreviewBeforeOpen(context, it)
                            },
                            isScanning = isScanning,
                            scanStatusMessage = scanStatusMessage,
                            batchResults = batchScanResults,
                            onPasteClipboard = { pasteImageFromClipboard() },
                            onOpenLiveCamera = { launchLiveCamera() },
                            onPickSinglePhoto = {
                                singlePhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onPickMultiPhotos = {
                                multiPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onPickAnyFile = {
                                anyFileQrPicker.launch(arrayOf("image/*", "image/svg+xml", "application/pdf"))
                            },
                            onInspectResult = { pendingPreviewInspection = it }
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
                                val wifi = QrUtils.parseWifiQr(item.content)
                                when {
                                    wifi != null -> { genMode = "wifi"; wifiSsid = wifi.ssid; wifiPass = wifi.password; wifiEnc = wifi.encryption }
                                    QrUtils.isWebUrl(item.content) -> { genMode = "url"; urlInput = item.content }
                                    else -> { genMode = "text"; plainTextInput = item.content }
                                }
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
private fun StatBadge(text: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun SmartScanPreviewDialog(
    inspection: QrInspection,
    onDismiss: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onCopy: (String, String) -> Unit
) {
    val accent = Color(inspection.accentHex)
    val (cleanedUrl, _) = remember(inspection.normalizedContent) { QrUtils.cleanTrackingUrl(inspection.normalizedContent) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(shape = RoundedCornerShape(999.dp), color = accent) {
                    Text(
                        text = "${inspection.categoryEmoji} ${inspection.categoryLabel}",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                Text(
                    text = inspection.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = inspection.wifiInfo?.let {
                            "Wi-Fi 名稱：${it.ssid}\n密碼：${it.password.ifEmpty { "(無密碼)" }}"
                        } ?: inspection.normalizedContent,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
                if (inspection.isUrl && inspection.hasTrackingParams) {
                    OutlinedButton(
                        onClick = { onOpenUrl(cleanedUrl) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("清理追蹤參數後以 Chrome 開啟")
                    }
                }
            }
        },
        confirmButton = {
            if (inspection.isUrl) {
                Button(onClick = { onOpenUrl(inspection.normalizedContent) }) {
                    Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("確認用 Chrome 開啟")
                }
            } else if (inspection.wifiInfo != null && inspection.wifiInfo.password.isNotEmpty()) {
                Button(onClick = { onCopy(inspection.wifiInfo.password, " Wi-Fi 密碼"); onDismiss() }) {
                    Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("複製 Wi-Fi 密碼")
                }
            } else {
                Button(onClick = { onCopy(inspection.normalizedContent, "內容"); onDismiss() }) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("複製內容")
                }
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { onCopy(inspection.normalizedContent, "內容") }) { Text("複製") }
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        }
    )
}

@Composable
private fun FullscreenQrDialog(
    bitmap: Bitmap,
    caption: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        val prevBrightness = window?.attributes?.screenBrightness ?: -1f
        window?.let { val lp = it.attributes; lp.screenBrightness = 1.0f; it.attributes = lp }
        onDispose { window?.let { val lp = it.attributes; lp.screenBrightness = prevBrightness; it.attributes = lp } }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color.White).clickable { onDismiss() }.padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Image(bitmap = bitmap.asImageBitmap(), contentDescription = "全螢幕高亮 QR Code", modifier = Modifier.size(310.dp))
                Text(text = caption, color = Color(0xFF0F172A), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Button(onClick = onDismiss) { Text("關閉全螢幕展示") }
            }
        }
    }
}

@Composable
private fun GeneratorCard(
    genMode: String,
    onModeChange: (String) -> Unit,
    urlInput: String,
    onUrlChange: (String) -> Unit,
    wifiSsid: String,
    onWifiSsidChange: (String) -> Unit,
    wifiPass: String,
    onWifiPassChange: (String) -> Unit,
    wifiEnc: String,
    onWifiEncChange: (String) -> Unit,
    wifiHidden: Boolean,
    onWifiHiddenChange: (Boolean) -> Unit,
    plainTextInput: String,
    onPlainTextChange: (String) -> Unit,
    noteInput: String,
    onNoteChange: (String) -> Unit,
    ecLevel: ErrorCorrectionLevel,
    onEcLevelChange: (ErrorCorrectionLevel) -> Unit,
    selectedPresetIdx: Int,
    onPresetChange: (Int) -> Unit,
    showWatermark: Boolean,
    onShowWatermarkChange: (Boolean) -> Unit,
    qrBitmap: Bitmap?,
    onOpenFullscreen: () -> Unit,
    onSaveHistory: () -> Unit
) {
    val context = LocalContext.current
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("1. 生成 QR Code", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("url" to "網址", "wifi" to "Wi-Fi", "text" to "純文字").forEach { (key, label) ->
                    FilterChip(selected = genMode == key, onClick = { onModeChange(key) }, label = { Text(label) })
                }
            }

            when (genMode) {
                "wifi" -> {
                    OutlinedTextField(value = wifiSsid, onValueChange = onWifiSsidChange, label = { Text("Wi-Fi 名稱 (SSID)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = wifiPass, onValueChange = onWifiPassChange, label = { Text("Wi-Fi 密碼") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf("WPA" to "WPA", "WEP" to "WEP", "nopass" to "無密碼").forEach { (k, lbl) ->
                            FilterChip(selected = wifiEnc == k, onClick = { onWifiEncChange(k) }, label = { Text(lbl) })
                        }
                        Spacer(Modifier.weight(1f))
                        Checkbox(checked = wifiHidden, onCheckedChange = onWifiHiddenChange)
                        Text("隱藏", style = MaterialTheme.typography.bodySmall)
                    }
                }
                "text" -> {
                    OutlinedTextField(value = plainTextInput, onValueChange = onPlainTextChange, label = { Text("輸入純文字、地址或備忘") }, minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth())
                }
                else -> {
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = onUrlChange,
                        label = { Text("輸入或貼上網址 (URL)") },
                        placeholder = { Text("https://www.google.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            Row {
                                IconButton(onClick = {
                                    val (cleaned, removed) = QrUtils.cleanTrackingUrl(urlInput)
                                    onUrlChange(cleaned)
                                    Toast.makeText(context, if (removed > 0) "已清除 $removed 個追蹤參數" else "網址已很乾淨", Toast.LENGTH_SHORT).show()
                                }) { Icon(Icons.Default.AutoFixHigh, contentDescription = "清理追蹤參數") }
                                IconButton(onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                                    if (!clip.isNullOrBlank()) { onUrlChange(clip.trim()); Toast.makeText(context, "已貼上網址", Toast.LENGTH_SHORT).show() }
                                }) { Icon(Icons.Default.ContentPaste, contentDescription = "貼上") }
                            }
                        }
                    )
                }
            }

            OutlinedTextField(value = noteInput, onValueChange = onNoteChange, label = { Text("備註／標題（選填，可印在 QR 底部）") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            // 5 QR Color Theme Swatches
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("配色：", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                QR_COLOR_PRESETS.forEachIndexed { idx, preset ->
                    val isSelected = idx == selectedPresetIdx
                    Box(
                        modifier = Modifier
                            .size(if (isSelected) 28.dp else 24.dp)
                            .clip(CircleShape)
                            .background(Color(preset.fgInt))
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.LightGray,
                                shape = CircleShape
                            )
                            .clickable { onPresetChange(idx) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(ErrorCorrectionLevel.L to "L", ErrorCorrectionLevel.M to "M", ErrorCorrectionLevel.Q to "Q", ErrorCorrectionLevel.H to "H")
                    .forEach { (lvl, label) -> FilterChip(selected = ecLevel == lvl, onClick = { onEcLevelChange(lvl) }, label = { Text(label) }) }
                Spacer(Modifier.weight(1f))
                Checkbox(checked = showWatermark, onCheckedChange = onShowWatermarkChange)
                Text("底部標籤", style = MaterialTheme.typography.bodySmall)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .clickable(enabled = qrBitmap != null) { onOpenFullscreen() }
                    .padding(18.dp),
                contentAlignment = Alignment.Center
            ) {
                if (qrBitmap != null) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "生成的 QR Code",
                            modifier = Modifier.size(230.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).padding(6.dp)
                        )
                        Text("點擊 QR Code 可全螢幕最高亮度展示", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    Text("請輸入內容以即時生成 QR Code", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(onClick = onOpenFullscreen, enabled = qrBitmap != null, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Fullscreen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("高亮展示")
                }
                FilledTonalButton(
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
                OutlinedButton(
                    onClick = { if (qrBitmap != null) { onSaveHistory(); QrUtils.shareBitmap(context, qrBitmap) } },
                    enabled = qrBitmap != null
                ) { Icon(Icons.Default.Share, contentDescription = "分享圖", modifier = Modifier.size(18.dp)) }
            }
        }
    }
}

@Composable
private fun PhotoScannerCard(
    previewBeforeOpen: Boolean,
    onPreviewBeforeOpenChange: (Boolean) -> Unit,
    isScanning: Boolean,
    scanStatusMessage: String?,
    batchResults: List<BatchScanResult>,
    onPasteClipboard: () -> Unit,
    onOpenLiveCamera: () -> Unit,
    onPickSinglePhoto: () -> Unit,
    onPickMultiPhotos: () -> Unit,
    onPickAnyFile: () -> Unit,
    onInspectResult: (QrInspection) -> Unit
) {
    val context = LocalContext.current
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("2. 匯入圖片／SVG／PDF 與相機掃描", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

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
                        Text("掃描後先彈出「智慧預覽卡片」確認", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                        Text("自動辨識 Google Form／YouTube／Wi-Fi，看完再開啟", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = previewBeforeOpen, onCheckedChange = onPreviewBeforeOpenChange)
                }
            }

            Button(
                onClick = onPasteClipboard,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("直接貼上剪貼簿圖片掃描（免存檔）", fontWeight = FontWeight.Bold)
            }

            FilledTonalButton(
                onClick = onOpenLiveCamera,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("即時相機掃描 QR Code", fontWeight = FontWeight.Bold)
            }

            FilledTonalButton(
                onClick = onPickAnyFile,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("匯入 .SVG / .PDF / WebP / 任何圖檔", fontWeight = FontWeight.Bold)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onPickSinglePhoto,
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.ImageSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("相簿單張", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onPickMultiPhotos,
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("相簿多張", fontWeight = FontWeight.SemiBold)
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
                    Text("正在解析檔案中的 QR Code...")
                }
            }

            if (!scanStatusMessage.isNullOrBlank()) {
                Text(text = scanStatusMessage, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }

            batchResults.forEach { res ->
                val info = res.inspection
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (info != null) "${info.categoryEmoji} #${res.index} ${info.categoryLabel}" else "結果 #${res.index} 未偵測到 QR Code",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (info != null) Color(info.accentHex) else MaterialTheme.colorScheme.error
                        )
                        if (info != null) {
                            Text(
                                text = info.wifiInfo?.let { "Wi-Fi：${it.ssid} ｜ 密碼：${it.password.ifEmpty { "(無密碼)" }}" } ?: info.normalizedContent,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onInspectResult(info) }) {
                                    Text("詳情預覽")
                                }
                                if (info.isUrl) {
                                    Button(onClick = { QrUtils.openInChrome(context, info.normalizedContent) }) {
                                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Chrome 開啟")
                                    }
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
        shape = RoundedCornerShape(22.dp),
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
                placeholder = { Text("搜尋網址、網域或自訂備註...") },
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
                    val info = QrUtils.inspectQrContent(item.content)
                    val domain = QrUtils.extractDomain(item.content)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (item.pinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = (if (item.pinned) "★ " else "") + if (item.type == "scan") "掃描紀錄" else "生成 QR",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(info.accentHex).copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = "${info.categoryEmoji} ${domain.ifEmpty { info.categoryLabel }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(info.accentHex),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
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
                                text = info.wifiInfo?.let { "Wi-Fi：${it.ssid} ｜ 密碼：${it.password.ifEmpty { "(無密碼)" }}" } ?: item.content,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (info.isUrl) {
                                    TextButton(onClick = { QrUtils.openInChrome(context, info.normalizedContent) }) {
                                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Chrome 開啟")
                                    }
                                } else if (info.wifiInfo != null && info.wifiInfo.password.isNotEmpty()) {
                                    TextButton(onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("WiFiPassword", info.wifiInfo.password))
                                        Toast.makeText(context, "已複製 Wi-Fi 密碼", Toast.LENGTH_SHORT).show()
                                    }) {
                                        Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("複製密碼")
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
