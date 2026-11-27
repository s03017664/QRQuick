package com.qrquick.app

import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.caverock.androidsvg.SVG
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume

data class WifiInfo(
    val ssid: String,
    val password: String,
    val encryption: String
)

data class QrInspection(
    val rawContent: String,
    val normalizedContent: String,
    val categoryLabel: String,
    val categoryEmoji: String,
    val subtitle: String,
    val accentHex: Long,
    val isUrl: Boolean,
    val isHttps: Boolean,
    val wifiInfo: WifiInfo? = null,
    val hasTrackingParams: Boolean = false
)

object QrUtils {

    private val TRACKING_PARAMS = setOf(
        "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content", "utm_id",
        "fbclid", "gclid", "dclid", "msclkid", "yclid", "mc_cid", "mc_eid",
        "igsh", "igshid", "si", "spm", "ref", "ref_src", "ref_url", "feature", "_hsenc", "_hsmi"
    )

    fun normalizeUrl(raw: String): String {
        val s = raw.trim()
        if (s.isEmpty()) return ""
        if (s.startsWith("http://", ignoreCase = true) || s.startsWith("https://", ignoreCase = true)) {
            return s
        }
        val domainPattern = Regex("^[a-zA-Z0-9-]+(\\.[a-zA-Z0-9-]+)+(/.*)?$")
        return if (domainPattern.matches(s)) "https://$s" else s
    }

    fun cleanTrackingUrl(raw: String): Pair<String, Int> {
        val norm = normalizeUrl(raw)
        if (!isWebUrl(norm)) return norm to 0
        return try {
            val uri = Uri.parse(norm)
            val paramNames = uri.queryParameterNames
            if (paramNames.isEmpty()) return norm to 0
            val builder = uri.buildUpon().clearQuery()
            var removed = 0
            for (name in paramNames) {
                val low = name.lowercase()
                if (low in TRACKING_PARAMS || low.startsWith("utm_")) {
                    removed++
                } else {
                    uri.getQueryParameters(name).forEach { v -> builder.appendQueryParameter(name, v) }
                }
            }
            builder.build().toString() to removed
        } catch (_: Exception) {
            norm to 0
        }
    }

    fun isWebUrl(str: String): Boolean {
        val s = str.trim()
        return s.startsWith("http://", ignoreCase = true) || s.startsWith("https://", ignoreCase = true)
    }

    fun extractDomain(str: String): String {
        return try {
            if (!isWebUrl(str)) return ""
            Uri.parse(str).host?.removePrefix("www.") ?: ""
        } catch (_: Exception) {
            ""
        }
    }

    fun extractFirstUrl(sharedText: String): String {
        val match = Regex("https?://\\S+", RegexOption.IGNORE_CASE).find(sharedText)
        return match?.value?.trimEnd('.', ',', ')', ']', '>', ';') ?: sharedText.trim()
    }

    /**
     * 智慧分析掃描出的 QR Code 類型與用途，供「掃描預覽彈窗」清楚呈現給使用者再決定開啟。
     */
    fun inspectQrContent(raw: String): QrInspection {
        val trimmed = raw.trim()
        val wifi = parseWifiQr(trimmed)
        if (wifi != null) {
            return QrInspection(
                rawContent = trimmed,
                normalizedContent = trimmed,
                categoryLabel = "Wi-Fi 無線網路",
                categoryEmoji = "📶",
                subtitle = "網路名稱：${wifi.ssid}（${wifi.encryption}）",
                accentHex = 0xFF06B6D4,
                isUrl = false,
                isHttps = false,
                wifiInfo = wifi
            )
        }
        if (trimmed.startsWith("mailto:", ignoreCase = true)) {
            return QrInspection(trimmed, trimmed, "電子郵件", "📧", trimmed.removePrefix("mailto:"), 0xFFEA580C, false, false)
        }
        if (trimmed.startsWith("tel:", ignoreCase = true)) {
            return QrInspection(trimmed, trimmed, "電話號碼", "📞", trimmed.removePrefix("tel:"), 0xFF10B981, false, false)
        }

        val norm = normalizeUrl(trimmed)
        if (isWebUrl(norm)) {
            val host = extractDomain(norm).lowercase()
            val path = try { Uri.parse(norm).path?.lowercase().orEmpty() } catch (_: Exception) { "" }
            val isHttps = norm.startsWith("https://", ignoreCase = true)
            val (_, trackingCount) = cleanTrackingUrl(norm)

            val (label, emoji, color) = when {
                host == "forms.gle" || (host.contains("docs.google.com") && path.contains("/forms")) ->
                    Triple("Google Form 表單", "📋", 0xFF7C3AED)
                host.contains("docs.google.com") && path.contains("/spreadsheets") ->
                    Triple("Google 試算表", "📊", 0xFF16A34A)
                host.contains("docs.google.com") && path.contains("/presentation") ->
                    Triple("Google 簡報", "📽️", 0xFFD97706)
                host.contains("docs.google.com") || host.contains("drive.google.com") ->
                    Triple("Google 文件／雲端硬碟", "📁", 0xFF2563EB)
                host.contains("youtube.com") || host == "youtu.be" ->
                    Triple("YouTube 影片", "▶️", 0xFFDC2626)
                host.contains("maps.google") || host.contains("maps.app.goo.gl") ->
                    Triple("Google 地圖定位", "🗺️", 0xFF059669)
                host.contains("wa.me") || host.contains("whatsapp.com") ->
                    Triple("WhatsApp 連結", "💬", 0xFF16A34A)
                host.contains("instagram.com") ->
                    Triple("Instagram 頁面", "📸", 0xFFDB2777)
                host.contains("facebook.com") || host == "fb.me" ->
                    Triple("Facebook 頁面", "📘", 0xFF1D4ED8)
                host.contains("github.com") || host.endsWith("github.io") ->
                    Triple("GitHub 網頁／專案", "💻", 0xFF334155)
                else ->
                    Triple("網站連結", "🌐", 0xFF2563EB)
            }
            val secText = if (isHttps) "HTTPS 安全連線 · $host" else "⚠️ 非加密 HTTP · $host"
            return QrInspection(
                rawContent = trimmed,
                normalizedContent = norm,
                categoryLabel = label,
                categoryEmoji = emoji,
                subtitle = secText,
                accentHex = color,
                isUrl = true,
                isHttps = isHttps,
                hasTrackingParams = trackingCount > 0
            )
        }

        return QrInspection(
            rawContent = trimmed,
            normalizedContent = trimmed,
            categoryLabel = "純文字內容",
            categoryEmoji = "📝",
            subtitle = "共 ${trimmed.length} 字元，非網頁連結",
            accentHex = 0xFF64748B,
            isUrl = false,
            isHttps = false
        )
    }

    private fun escapeWifiField(s: String): String {
        return s.replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace(":", "\\:")
            .replace("\"", "\\\"")
    }

    fun buildWifiQrString(ssid: String, password: String, encryption: String, hidden: Boolean): String {
        val cleanSsid = ssid.trim()
        if (cleanSsid.isEmpty()) return ""
        val pass = if (encryption == "nopass") "" else password
        return "WIFI:T:$encryption;S:${escapeWifiField(cleanSsid)};P:${escapeWifiField(pass)};H:${if (hidden) "true" else "false"};;"
    }

    fun parseWifiQr(raw: String): WifiInfo? {
        if (!raw.startsWith("WIFI:", ignoreCase = true)) return null
        fun field(key: String): String {
            val regex = Regex("$key:([^;]*)", RegexOption.IGNORE_CASE)
            val m = regex.find(raw) ?: return ""
            return m.groupValues[1].replace(Regex("\\\\([\\\\;,\":])"), "$1")
        }
        val ssid = field("S")
        if (ssid.isBlank()) return null
        return WifiInfo(ssid = ssid, password = field("P"), encryption = field("T").ifBlank { "WPA" })
    }

    private fun extractHostLabel(content: String): String {
        parseWifiQr(content)?.let { return "Wi-Fi: ${it.ssid}" }
        return try {
            if (!isWebUrl(content)) return content.take(30)
            val uri = Uri.parse(content)
            val host = uri.host ?: return content.take(30)
            val path = uri.path?.takeIf { it != "/" }?.take(18) ?: ""
            host + path
        } catch (_: Exception) {
            content.take(30)
        }
    }

    fun generateQrBitmap(
        content: String,
        sizePx: Int = 840,
        ecLevel: ErrorCorrectionLevel = ErrorCorrectionLevel.M,
        caption: String? = null,
        fgColor: Int = Color.parseColor("#0F172A"),
        bgColor: Int = Color.WHITE
    ): Bitmap? {
        if (content.isBlank()) return null
        return try {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to ecLevel,
                EncodeHintType.MARGIN to 2
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val labelText = caption?.let { it.trim().ifEmpty { extractHostLabel(content) } }
            val labelHeight = if (labelText != null) (sizePx * 0.11f).toInt().coerceAtLeast(72) else 0
            val totalHeight = sizePx + labelHeight

            val outBitmap = Bitmap.createBitmap(sizePx, totalHeight, Bitmap.Config.ARGB_8888)
            val pixels = IntArray(sizePx * sizePx)
            for (y in 0 until sizePx) {
                val offset = y * sizePx
                for (x in 0 until sizePx) {
                    pixels[offset + x] = if (matrix.get(x, y)) fgColor else bgColor
                }
            }
            outBitmap.setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)

            if (labelText != null) {
                val canvas = Canvas(outBitmap)
                val bgPaint = Paint().apply { color = bgColor }
                canvas.drawRect(0f, sizePx.toFloat(), sizePx.toFloat(), totalHeight.toFloat(), bgPaint)

                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = fgColor
                    textSize = sizePx * 0.044f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                val clipped = if (labelText.length > 32) labelText.take(31) + "…" else labelText
                val baseline = sizePx + (labelHeight / 2f) - ((textPaint.descent() + textPaint.ascent()) / 2f) - 6f
                canvas.drawText(clipped, sizePx / 2f, baseline, textPaint)
            }
            outBitmap
        } catch (_: Exception) {
            null
        }
    }

    private fun getFileName(context: Context, uri: Uri): String {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) ?: "" else ""
            } ?: ""
        } catch (_: Exception) {
            uri.lastPathSegment ?: ""
        }
    }

    /**
     * 多格式相片／檔案 QR 解碼：支援 PNG/JPG/JFIF/WebP/BMP/GIF/HEIF、.SVG 向量檔與 .PDF 第一頁！
     * 並自動將透明底圖合成於純白背景，大幅提升透明 QR Code 辨識率。
     */
    suspend fun decodeQrFromUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        val mime = context.contentResolver.getType(uri)?.lowercase().orEmpty()
        val name = getFileName(context, uri).lowercase()

        // 1. SVG vector file
        if (mime.contains("svg") || name.endsWith(".svg")) {
            val svgBmp = renderSvgToWhiteBitmap(context, uri)
            if (svgBmp != null) {
                val res = decodeBitmapWithMlKitThenZxing(svgBmp)
                svgBmp.recycle()
                return@withContext res
            }
        }

        // 2. PDF file (first page)
        if (mime == "application/pdf" || name.endsWith(".pdf")) {
            val pdfBmp = renderPdfFirstPageToBitmap(context, uri)
            if (pdfBmp != null) {
                val res = decodeBitmapWithMlKitThenZxing(pdfBmp)
                pdfBmp.recycle()
                return@withContext res
            }
        }

        // 3. Standard raster images (PNG, JPG, JFIF, WebP, BMP, GIF, HEIF) — composite onto white background
        val rasterBmp = loadRasterToWhiteBitmap(context, uri)
        if (rasterBmp != null) {
            val res = decodeBitmapWithMlKitThenZxing(rasterBmp)
            rasterBmp.recycle()
            if (!res.isNullOrBlank()) return@withContext res
        }

        // 4. Direct ML Kit InputImage fallback
        decodeUriDirectlyWithMlKit(context, uri)
    }


    suspend fun decodeQrFromSvgText(svgText: String): String? = withContext(Dispatchers.IO) {
        try {
            val svg = SVG.getFromString(svgText)
            val targetSize = 1200
            if (svg.documentViewBox == null) {
                val w = svg.documentWidth.takeIf { it > 0f } ?: 512f
                val h = svg.documentHeight.takeIf { it > 0f } ?: 512f
                svg.setDocumentViewBox(0f, 0f, w, h)
            }
            svg.setDocumentWidth("1200px")
            svg.setDocumentHeight("1200px")
            val bmp = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(Color.WHITE)
            svg.renderToCanvas(canvas)
            val res = decodeBitmapWithMlKitThenZxing(bmp)
            bmp.recycle()
            res
        } catch (_: Exception) {
            null
        }
    }

    private fun renderSvgToWhiteBitmap(context: Context, uri: Uri): Bitmap? {
        return try {
            val svg = context.contentResolver.openInputStream(uri)?.use { SVG.getFromInputStream(it) } ?: return null
            val targetSize = 1200
            if (svg.documentViewBox == null) {
                val w = svg.documentWidth.takeIf { it > 0f } ?: 512f
                val h = svg.documentHeight.takeIf { it > 0f } ?: 512f
                svg.setDocumentViewBox(0f, 0f, w, h)
            }
            svg.setDocumentWidth("1200px")
            svg.setDocumentHeight("1200px")
            val bmp = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(Color.WHITE)
            svg.renderToCanvas(canvas)
            bmp
        } catch (_: Exception) {
            null
        }
    }

    private fun renderPdfFirstPageToBitmap(context: Context, uri: Uri): Bitmap? {
        return try {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount <= 0) return null
                    renderer.openPage(0).use { page ->
                        val scale = (1400f / maxOf(page.width, page.height)).coerceIn(1f, 3f)
                        val w = (page.width * scale).toInt().coerceAtLeast(300)
                        val h = (page.height * scale).toInt().coerceAtLeast(300)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        Canvas(bmp).drawColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    }
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun loadRasterToWhiteBitmap(context: Context, uri: Uri): Bitmap? {
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            val maxDim = maxOf(opts.outWidth, opts.outHeight)
            if (maxDim <= 0) return null
            var sampleSize = 1
            while (maxDim / sampleSize > 1800) sampleSize *= 2

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val rawBmp = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null

            val whiteBmp = Bitmap.createBitmap(rawBmp.width, rawBmp.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(whiteBmp)
            canvas.drawColor(Color.WHITE)
            canvas.drawBitmap(rawBmp, 0f, 0f, null)
            rawBmp.recycle()
            whiteBmp
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun decodeBitmapWithMlKitThenZxing(bitmap: Bitmap): String? {
        val mlRes = try {
            val image = InputImage.fromBitmap(bitmap, 0)
            val options = BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
            val scanner = BarcodeScanning.getClient(options)
            suspendCancellableCoroutine<String?> { cont ->
                scanner.process(image)
                    .addOnSuccessListener { barcodes ->
                        val v = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                        scanner.close()
                        if (cont.isActive) cont.resume(v)
                    }
                    .addOnFailureListener {
                        scanner.close()
                        if (cont.isActive) cont.resume(null)
                    }
            }
        } catch (_: Exception) {
            null
        }
        if (!mlRes.isNullOrBlank()) return mlRes

        return try {
            val w = bitmap.width
            val h = bitmap.height
            val pixels = IntArray(w * h)
            bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
            val source = RGBLuminanceSource(w, h, pixels)
            val hints = mapOf(
                DecodeHintType.TRY_HARDER to true,
                DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE)
            )
            val reader = MultiFormatReader()
            try {
                reader.decode(BinaryBitmap(HybridBinarizer(source)), hints).text
            } catch (_: Exception) {
                reader.decode(BinaryBitmap(GlobalHistogramBinarizer(source)), hints).text
            }
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun decodeUriDirectlyWithMlKit(context: Context, uri: Uri): String? {
        return try {
            val image = InputImage.fromFilePath(context, uri)
            val options = BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
            val scanner = BarcodeScanning.getClient(options)
            suspendCancellableCoroutine { cont ->
                scanner.process(image)
                    .addOnSuccessListener { barcodes ->
                        val value = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                        scanner.close()
                        if (cont.isActive) cont.resume(value)
                    }
                    .addOnFailureListener {
                        scanner.close()
                        if (cont.isActive) cont.resume(null)
                    }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun openInChrome(context: Context, rawUrl: String): Pair<Boolean, String> {
        val url = normalizeUrl(rawUrl)
        if (!isWebUrl(url)) return false to "掃描內容並非網頁連結"

        val chromePackages = listOf("com.android.chrome", "com.chrome.beta", "com.chrome.dev")
        for (pkg in chromePackages) {
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    setPackage(pkg)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                return true to "已以 Chrome 開啟網頁"
            } catch (_: ActivityNotFoundException) {
            } catch (_: Exception) {
            }
        }

        return try {
            val fallback = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
            true to "找不到 Chrome，已以預設瀏覽器開啟網頁"
        } catch (e: Exception) {
            false to "無法開啟網頁：${e.localizedMessage ?: "未知錯誤"}"
        }
    }

    fun saveBitmapToGallery(context: Context, bitmap: Bitmap, filename: String): Boolean {
        return try {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/QRQuick")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun shareBitmap(context: Context, bitmap: Bitmap) {
        try {
            val dir = File(context.cacheDir, "qr_share").apply { mkdirs() }
            val file = File(dir, "QRQuick_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "分享 QR Code"))
        } catch (_: Exception) {
        }
    }
}
