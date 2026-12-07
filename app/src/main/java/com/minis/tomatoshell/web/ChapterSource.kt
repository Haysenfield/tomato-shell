package com.minis.tomatoshell.web

import android.webkit.CookieManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

data class Chapter(
    val itemId: String,
    val title: String,
    val volume: String,
)

/**
 * 章节列表不在阅读页的初始状态里，但书页 SSR 里有完整的 chapterList。
 * 这里直接抓书页 HTML 把数组抠出来——比让网页自己弹目录更快，也不用逆向接口。
 */
object ChapterSource {

    suspend fun load(
        bookId: String,
        userAgent: String = Fanqie.UA,
        cookie: String? = CookieManager.getInstance().getCookie(Fanqie.HOME),
    ): List<Chapter> = withContext(Dispatchers.IO) {
        val html = runCatching {
            val conn = (URL(Fanqie.bookPageUrl(bookId)).openConnection() as HttpURLConnection).apply {
                connectTimeout = 12_000
                readTimeout = 15_000
                setRequestProperty("User-Agent", userAgent)
                setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9")
                if (!cookie.isNullOrBlank()) setRequestProperty("Cookie", cookie)
            }
            try {
                conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }
        }.getOrNull() ?: return@withContext emptyList()

        parse(html)
    }

    fun parse(html: String): List<Chapter> {
        val arrayText = extractArray(html, "\"chapterList\":") ?: return emptyList()
        val array = runCatching { JSONArray(arrayText) }.getOrNull() ?: return emptyList()
        val result = ArrayList<Chapter>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("itemId").ifBlank { obj.optString("chapterId") }
            if (id.isBlank()) continue
            result += Chapter(
                itemId = id,
                title = obj.optString("title").ifBlank { "第 ${i + 1} 章" },
                volume = obj.optString("volumeName"),
            )
        }
        return result
    }

    /** 从 HTML 里按括号配对取出一个 JSON 数组，字符串里的 ] 不会误判。 */
    private fun extractArray(html: String, key: String): String? {
        val keyIndex = html.indexOf(key)
        if (keyIndex < 0) return null
        val start = html.indexOf('[', keyIndex)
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
                    '[' -> depth++
                    ']' -> {
                        depth--
                        if (depth == 0) return html.substring(start, i + 1)
                    }
                }
            }
        }
        return null
    }
}
