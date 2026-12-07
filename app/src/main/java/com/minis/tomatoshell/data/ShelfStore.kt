package com.minis.tomatoshell.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

/**
 * 书架存储。网页版没有公开 API，所以书架来自「你实际打开过的书页 / 章节页」，
 * 只记录 id、标题和最近位置，正文仍然由 WebView 渲染。
 */
class ShelfStore(context: Context) {

    private val sp = context.applicationContext
        .getSharedPreferences("tomato_shelf", Context.MODE_PRIVATE)

    var books by mutableStateOf(load())
        private set

    fun find(id: String): Book? = books.firstOrNull { it.id == id }

    /** 打开书页（/page/{id}）时登记，标题可能稍后才由 document.title 补全。 */
    fun touchBook(id: String, title: String?, pageUrl: String) {
        if (id.isBlank()) return
        val now = System.currentTimeMillis()
        val current = find(id)
        val next = if (current == null) {
            Book(
                id = id,
                title = title?.cleanTitle().orEmpty().ifBlank { "未命名" },
                pageUrl = pageUrl,
                lastUrl = pageUrl,
                chapter = null,
                minutes = 0,
                updatedAt = now,
            )
        } else {
            current.copy(
                title = title?.cleanTitle()?.takeIf { it.isNotBlank() } ?: current.title,
                pageUrl = pageUrl,
                updatedAt = now,
            )
        }
        replace(next)
    }

    fun rename(id: String, title: String) {
        val clean = title.cleanTitle()
        if (clean.isBlank()) return
        val current = find(id) ?: return
        if (current.title == clean) return
        replace(current.copy(title = clean))
    }

    /** 进入章节页：更新最近阅读位置与章节名。 */
    fun markReading(id: String, url: String, chapter: String?) {
        val current = find(id) ?: return
        val next = current.copy(
            lastUrl = url,
            chapter = chapter?.trim()?.takeIf { it.isNotEmpty() } ?: current.chapter,
            updatedAt = System.currentTimeMillis(),
        )
        replace(next)
    }

    fun addMinutes(id: String, minutes: Int) {
        if (minutes <= 0) return
        val current = find(id) ?: return
        replace(current.copy(minutes = current.minutes + minutes))
    }

    fun remove(id: String) {
        books = books.filterNot { it.id == id }
        persist()
    }

    private fun replace(book: Book) {
        val list = books.toMutableList()
        val index = list.indexOfFirst { it.id == book.id }
        if (index >= 0) list[index] = book else list.add(0, book)
        books = list.sortedByDescending { it.updatedAt }
        persist()
    }

    private fun persist() {
        val array = JSONArray()
        books.forEach { book ->
            array.put(
                JSONObject().apply {
                    put("id", book.id)
                    put("title", book.title)
                    put("pageUrl", book.pageUrl)
                    put("lastUrl", book.lastUrl)
                    put("chapter", book.chapter ?: "")
                    put("minutes", book.minutes)
                    put("updatedAt", book.updatedAt)
                }
            )
        }
        sp.edit().putString(KEY, array.toString()).apply()
    }

    private fun load(): List<Book> {
        val raw = sp.getString(KEY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val o = array.optJSONObject(i) ?: continue
                    val id = o.optString("id")
                    if (id.isBlank()) continue
                    add(
                        Book(
                            id = id,
                            title = o.optString("title").ifBlank { "未命名" },
                            pageUrl = o.optString("pageUrl"),
                            lastUrl = o.optString("lastUrl").ifBlank { o.optString("pageUrl") },
                            chapter = o.optString("chapter").takeIf { it.isNotBlank() },
                            minutes = o.optInt("minutes"),
                            updatedAt = o.optLong("updatedAt"),
                        )
                    )
                }
            }.sortedByDescending { it.updatedAt }
        }.getOrDefault(emptyList())
    }

    private companion object {
        const val KEY = "books_json"
    }
}

/** 网页标题形如「剑来_番茄小说」，去掉站点后缀。 */
fun String.cleanTitle(): String =
    replace("_番茄小说", "")
        .replace("- 番茄小说", "")
        .replace("番茄小说网", "")
        .trim()
