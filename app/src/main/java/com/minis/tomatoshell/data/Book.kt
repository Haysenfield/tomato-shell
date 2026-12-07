package com.minis.tomatoshell.data

/** 书架里的一本书。数据全部来自网页浏览行为，不依赖任何私有接口。 */
data class Book(
    val id: String,
    val title: String,
    val pageUrl: String,
    val lastUrl: String,
    val chapter: String?,
    val minutes: Int,
    val updatedAt: Long,
) {
    val initial: String
        get() = title.trim().firstOrNull()?.toString() ?: "书"

    val readLabel: String
        get() = when {
            minutes <= 0 -> "还没开始读"
            minutes < 60 -> "读了 $minutes 分钟"
            else -> "读了 ${minutes / 60} 小时 ${minutes % 60} 分"
        }
}
