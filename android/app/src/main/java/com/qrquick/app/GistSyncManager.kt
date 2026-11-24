package com.qrquick.app

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class GistSyncResult(
    val success: Boolean,
    val message: String,
    val gistId: String = "",
    val mergedItems: List<HistoryItem>? = null
)

object GistSyncManager {
    private const val GIST_FILENAME = "qrquick_history.json"
    private const val GIST_DESC = "QRQuick Cross-Platform URL History Sync"

    /**
     * 雙向智慧同步：
     * 1. 若無 Gist ID，先搜尋使用者帳號下現有的 qrquick_history.json Gist；找不到則自動建立私密 Gist。
     * 2. 下載雲端 Gist 紀錄並與本機紀錄合併去重（保留最新與置頂狀態）。
     * 3. 將合併後的完整紀錄回寫雲端 Gist 並儲存至本機。
     */
    suspend fun syncBidirectional(
        context: Context,
        tokenRaw: String,
        gistIdRaw: String
    ): GistSyncResult = withContext(Dispatchers.IO) {
        val token = tokenRaw.trim()
        if (token.isEmpty()) {
            return@withContext GistSyncResult(false, "請先輸入 GitHub Personal Access Token（需勾選 gist 權限）")
        }

        try {
            var gistId = gistIdRaw.trim()
            if (gistId.isEmpty()) {
                gistId = findExistingGistId(token) ?: ""
            }

            val localItems = HistoryStore.loadHistory(context)

            if (gistId.isEmpty()) {
                // 建立全新私密 Gist
                val jsonBody = HistoryStore.exportToJson(localItems)
                val newId = createPrivateGist(token, jsonBody)
                    ?: return@withContext GistSyncResult(false, "建立私密 Gist 失敗，請確認 Token 具備 gist 權限")
                HistoryStore.setGistConfig(context, token, newId)
                return@withContext GistSyncResult(
                    success = true,
                    message = "已建立私密 Gist 並上傳 ${localItems.size} 筆紀錄",
                    gistId = newId,
                    mergedItems = localItems
                )
            }

            // 讀取雲端 Gist 內容
            val remoteJson = fetchGistContent(token, gistId)
                ?: return@withContext GistSyncResult(false, "無法讀取 Gist（ID：$gistId），請檢查 Token 或 Gist ID")

            // 合併雲端與本機紀錄
            val (merged, _) = HistoryStore.importFromJson(context, remoteJson)

            // 回寫合併結果至雲端 Gist
            val updatedOk = updateGistContent(token, gistId, HistoryStore.exportToJson(merged))
            if (!updatedOk) {
                return@withContext GistSyncResult(false, "已合併雲端紀錄至本機，但回寫雲端失敗", gistId, merged)
            }

            HistoryStore.setGistConfig(context, token, gistId)
            GistSyncResult(
                success = true,
                message = "雲端同步完成！共 ${merged.size} 筆紀錄",
                gistId = gistId,
                mergedItems = merged
            )
        } catch (e: Exception) {
            GistSyncResult(false, "同步錯誤：${e.localizedMessage ?: "請檢查網路連線"}")
        }
    }

    private fun openGitHubConnection(urlStr: String, method: String, token: String): HttpURLConnection {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 12000
            readTimeout = 15000
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "QRQuick-Android/1.2.0")
            if (method == "POST" || method == "PATCH") {
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                doOutput = true
            }
        }
        return conn
    }

    private fun findExistingGistId(token: String): String? {
        val conn = openGitHubConnection("https://api.github.com/gists?per_page=30", "GET", token)
        return try {
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val arr = JSONArray(body)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val files = obj.optJSONObject("files") ?: continue
                if (files.has(GIST_FILENAME)) {
                    return obj.optString("id", "").takeIf { it.isNotBlank() }
                }
            }
            null
        } finally {
            conn.disconnect()
        }
    }

    private fun fetchGistContent(token: String, gistId: String): String? {
        val conn = openGitHubConnection("https://api.github.com/gists/$gistId", "GET", token)
        return try {
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val files = JSONObject(body).optJSONObject("files") ?: return null
            val target = files.optJSONObject(GIST_FILENAME)
                ?: files.keys().asSequence().firstOrNull()?.let { files.optJSONObject(it) }
                ?: return null
            target.optString("content", "[]")
        } finally {
            conn.disconnect()
        }
    }

    private fun createPrivateGist(token: String, content: String): String? {
        val payload = JSONObject().apply {
            put("description", GIST_DESC)
            put("public", false)
            put("files", JSONObject().apply {
                put(GIST_FILENAME, JSONObject().put("content", content))
            })
        }
        val conn = openGitHubConnection("https://api.github.com/gists", "POST", token)
        return try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload.toString()) }
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            JSONObject(body).optString("id", "").takeIf { it.isNotBlank() }
        } finally {
            conn.disconnect()
        }
    }

    private fun updateGistContent(token: String, gistId: String, content: String): Boolean {
        val payload = JSONObject().apply {
            put("files", JSONObject().apply {
                put(GIST_FILENAME, JSONObject().put("content", content))
            })
        }
        val conn = openGitHubConnection("https://api.github.com/gists/$gistId", "PATCH", token)
        return try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload.toString()) }
            conn.responseCode in 200..299
        } finally {
            conn.disconnect()
        }
    }
}
