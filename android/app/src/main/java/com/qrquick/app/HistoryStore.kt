package com.qrquick.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class HistoryItem(
    val id: Long,
    val type: String, // "gen" or "scan"
    val content: String,
    val title: String = "",
    val pinned: Boolean = false,
    val createdAt: String
)

object HistoryStore {
    private const val PREF_NAME = "qrquick_prefs"
    private const val KEY_HISTORY = "history_json"
    private const val KEY_PREVIEW_BEFORE_OPEN = "preview_before_open"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_GIST_TOKEN = "gist_token"
    private const val KEY_GIST_ID = "gist_id"

    private fun isoNow(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }

    private fun sortItems(items: List<HistoryItem>): List<HistoryItem> {
        return items.sortedWith(
            compareByDescending<HistoryItem> { it.pinned }
                .thenByDescending { it.id }
        )
    }

    fun loadHistory(context: Context): List<HistoryItem> {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_HISTORY, "[]") ?: "[]"
        return sortItems(parseItemsJson(raw))
    }

    fun saveHistory(context: Context, items: List<HistoryItem>): List<HistoryItem> {
        val sorted = sortItems(items).take(200)
        val arr = JSONArray()
        sorted.forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("type", item.type)
                put("content", item.content)
                put("title", item.title)
                put("pinned", item.pinned)
                put("createdAt", item.createdAt)
            })
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_HISTORY, arr.toString())
            .apply()
        return sorted
    }

    fun addItem(context: Context, type: String, content: String, title: String = ""): List<HistoryItem> {
        val clean = content.trim()
        if (clean.isEmpty()) return loadHistory(context)
        val existingList = loadHistory(context)
        val existing = existingList.find { it.type == type && it.content == clean }
        val preservedPin = existing?.pinned ?: false
        val preservedTitle = title.trim().ifEmpty { existing?.title.orEmpty() }
        val filtered = existingList.filterNot { it.type == type && it.content == clean }
        val newItem = HistoryItem(
            id = System.currentTimeMillis(),
            type = type,
            content = clean,
            title = preservedTitle,
            pinned = preservedPin,
            createdAt = isoNow()
        )
        return saveHistory(context, listOf(newItem) + filtered)
    }

    fun togglePin(context: Context, id: Long): List<HistoryItem> {
        val updated = loadHistory(context).map { if (it.id == id) it.copy(pinned = !it.pinned) else it }
        return saveHistory(context, updated)
    }

    fun updateTitle(context: Context, id: Long, newTitle: String): List<HistoryItem> {
        val updated = loadHistory(context).map { if (it.id == id) it.copy(title = newTitle.trim()) else it }
        return saveHistory(context, updated)
    }

    fun deleteItem(context: Context, id: Long): List<HistoryItem> {
        val updated = loadHistory(context).filterNot { it.id == id }
        return saveHistory(context, updated)
    }

    fun clearUnpinned(context: Context): List<HistoryItem> {
        return saveHistory(context, loadHistory(context).filter { it.pinned })
    }

    fun exportToJson(items: List<HistoryItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("type", item.type)
                put("content", item.content)
                put("title", item.title)
                put("pinned", item.pinned)
                put("createdAt", item.createdAt)
            })
        }
        return JSONObject().apply {
            put("app", "QRQuick")
            put("version", "1.5.0")
            put("items", arr)
        }.toString(2)
    }

    fun exportToCsv(items: List<HistoryItem>): String {
        fun esc(v: String): String = "\"${v.replace("\"", "\"\"")}\""
        val sb = StringBuilder("\uFEFF")
        sb.appendLine("置頂,類型,備註標題,網址/內容,建立時間")
        items.forEach { item ->
            val pinLabel = if (item.pinned) "是" else "否"
            val typeLabel = if (item.type == "scan") "掃描紀錄" else "生成 QR"
            sb.appendLine(
                listOf(pinLabel, typeLabel, item.title, item.content, item.createdAt).joinToString(",") { esc(it) }
            )
        }
        return sb.toString()
    }

    fun importFromJson(context: Context, jsonText: String): Pair<List<HistoryItem>, Int> {
        val imported = parseItemsJson(jsonText)
        val existing = loadHistory(context)
        if (imported.isEmpty()) return existing to 0

        val map = LinkedHashMap<String, HistoryItem>()
        (existing + imported).forEach { it ->
            val key = "${it.type}|${it.content}"
            val prev = map[key]
            if (prev == null) {
                map[key] = it
            } else {
                map[key] = prev.copy(
                    id = maxOf(prev.id, it.id),
                    pinned = prev.pinned || it.pinned,
                    title = it.title.ifBlank { prev.title },
                    createdAt = if (it.createdAt > prev.createdAt) it.createdAt else prev.createdAt
                )
            }
        }
        return saveHistory(context, map.values.toList()) to imported.size
    }

    private fun parseItemsJson(raw: String): List<HistoryItem> {
        return try {
            val trimmed = raw.trim()
            val arr = if (trimmed.startsWith("{")) {
                JSONObject(trimmed).optJSONArray("items") ?: JSONArray()
            } else {
                JSONArray(trimmed)
            }
            val list = mutableListOf<HistoryItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val content = obj.optString("content", "").trim()
                if (content.isNotEmpty()) {
                    list.add(
                        HistoryItem(
                            id = obj.optLong("id", System.currentTimeMillis() - i),
                            type = obj.optString("type", "gen"),
                            content = content,
                            title = obj.optString("title", "").trim(),
                            pinned = obj.optBoolean("pinned", false),
                            createdAt = obj.optString("createdAt", isoNow())
                        )
                    )
                }
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun getPreviewBeforeOpen(context: Context): Boolean =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getBoolean(KEY_PREVIEW_BEFORE_OPEN, true)

    fun setPreviewBeforeOpen(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().putBoolean(KEY_PREVIEW_BEFORE_OPEN, enabled).apply()
    }

    fun getThemeMode(context: Context): String =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getString(KEY_THEME_MODE, "system") ?: "system"

    fun setThemeMode(context: Context, mode: String) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().putString(KEY_THEME_MODE, mode).apply()
    }

    fun getGistToken(context: Context): String =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getString(KEY_GIST_TOKEN, "") ?: ""

    fun getGistId(context: Context): String =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getString(KEY_GIST_ID, "") ?: ""

    fun setGistConfig(context: Context, token: String, gistId: String) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_GIST_TOKEN, token.trim())
            .putString(KEY_GIST_ID, gistId.trim())
            .apply()
    }
}
