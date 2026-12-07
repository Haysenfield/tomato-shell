package com.minis.tomatoshell.web

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class StoreBook(
    val bookId: String,
    val title: String,
    val author: String,
    val abstract: String,
    val cover: String,
    val category: String,
)

data class StoreUpdate(
    val bookId: String,
    val bookName: String,
    val chapter: String,
    val author: String,
    val category: String,
    val updatedAt: Long,
)

data class HomeFeed(
    val week: List<StoreBook>,
    val editor: List<StoreBook>,
    val updates: List<StoreUpdate>,
) {
    val isEmpty: Boolean get() = week.isEmpty() && editor.isEmpty() && updates.isEmpty()
}

/**
 * 书城首页的数据源。
 * 番茄首页把整页数据塞在 window.__INITIAL_STATE__ 里，直接抓 HTML、抠出这个对象再取字段，
 * 不用碰任何私有接口。
 */
object HomeSource {

    suspend fun load(userAgent: String = Fanqie.UA): HomeFeed? = withContext(Dispatchers.IO) {
        val html = runCatching {
            val conn = (URL(Fanqie.HOME).openConnection() as HttpURLConnection).apply {
                connectTimeout = 12_000
                readTimeout = 15_000
                setRequestProperty("User-Agent", userAgent)
                setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9")
            }
            try {
                conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }
        }.getOrNull() ?: return@withContext null

        parse(html)
    }

    fun parse(html: String): HomeFeed? {
        val json = extractObject(html, "window.__INITIAL_STATE__=") ?: return null
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return null
        val home = root.optJSONObject("home") ?: return null

        return HomeFeed(
            week = books(home.optJSONArray("weekList")),
            editor = books(home.optJSONArray("editorList")),
            updates = updates(home.optJSONArray("updateList")),
        )
    }

    private fun books(array: JSONArray?): List<StoreBook> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val o = array.optJSONObject(i) ?: continue
                val id = o.optString("bookId")
                if (id.isBlank()) continue
                add(
                    StoreBook(
                        bookId = id,
                        title = o.optString("bookName").ifBlank { "未命名" },
                        author = o.optString("author"),
                        abstract = o.optString("abstract"),
                        cover = o.optString("thumbUri"),
                        category = o.optString("category"),
                    )
                )
            }
        }
    }

    private fun updates(array: JSONArray?): List<StoreUpdate> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val o = array.optJSONObject(i) ?: continue
                val id = o.optString("bookId")
                if (id.isBlank()) continue
                add(
                    StoreUpdate(
                        bookId = id,
                        bookName = o.optString("bookName").ifBlank { "未命名" },
                        chapter = o.optString("title"),
                        author = o.optString("author"),
                        category = o.optString("category"),
                        updatedAt = o.optString("updateTime").toLongOrNull() ?: 0L,
                    )
                )
            }
        }
    }

    /** 从 HTML 里按括号配对抠出 `key` 后面的 JSON 对象。 */
    private fun extractObject(html: String, key: String): String? {
        val keyIndex = html.indexOf(key)
        if (keyIndex < 0) return null
        val start = html.indexOf('{', keyIndex + key.length)
        if (start < 0) return null

        var depth = 0
        var inString = false
        var escaped = false
        for (i in start until html.length) {
            val ch = html[i]
            if (inString) {
                when {
                    escaped -> escaped = false
                    ch == '\\' -> escaped = true
                    ch == '"' -> inString = false
                }
            } else {
                when (ch) {
                    '"' -> inString = true
                    '{' -> depth++
                    '}' -> {
                        depth--
                        if (depth == 0) return html.substring(start, i + 1)
                    }
                }
            }
        }
        return null
    }
}
