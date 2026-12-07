package com.minis.tomatoshell.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minis.tomatoshell.data.AppPrefs
import com.minis.tomatoshell.ui.components.SwitchRow
import com.minis.tomatoshell.web.Chapter
import com.minis.tomatoshell.web.ChapterSource
import com.minis.tomatoshell.web.Fanqie
import com.minis.tomatoshell.web.WebSession
import kotlinx.coroutines.launch

/**
 * 沉浸阅读层：章节由网页渲染，这一层只放「壳」——
 * 顶部一枚小胶囊显示书名/章节，底部一条贴底的操作栏（不是悬浮胶囊）。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ReaderOverlay(
    session: WebSession,
    prefs: AppPrefs,
    visible: Boolean,
    inShelf: Boolean,
    onToggle: () -> Unit,
    onExit: () -> Unit,
    onBookmark: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSettings by remember { mutableStateOf(false) }
    var showChapters by remember { mutableStateOf(false) }
    var chapters by remember { mutableStateOf<List<Chapter>>(emptyList()) }
    var loadingChapters by remember { mutableStateOf(false) }
    var chapterError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme

    fun openChapters() {
        showChapters = true
        if (chapters.isNotEmpty() || loadingChapters) return
        val bookId = session.currentBookId
        if (bookId == null) {
            chapterError = "还不知道这本书的 ID，先打开一次书籍详情页"
            return
        }
        loadingChapters = true
        chapterError = null
        scope.launch {
            val list = ChapterSource.load(bookId)
            chapters = list
            loadingChapters = false
            if (list.isEmpty()) chapterError = "没拿到目录，稍后再试"
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // 顶部：书名胶囊
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 8.dp, start = 12.dp, end = 12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = scheme.surfaceContainerHigh.copy(alpha = 0.94f),
                shadowElevation = 6.dp,
            ) {
                Row(
                    modifier = Modifier.padding(start = 6.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onExit) {
                        Icon(Icons.Rounded.Close, contentDescription = "退出阅读")
                    }
                    Column(modifier = Modifier.widthIn(max = 230.dp)) {
                        Text(
                            text = session.bookTitle ?: session.title.ifBlank { "阅读中" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = session.title.ifBlank { "番茄小说 · 网页阅读" },
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // 底部：贴底操作栏（占满宽度，不悬浮）
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Surface(
                color = scheme.surfaceContainerHigh,
                tonalElevation = 3.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DockAction(Icons.Rounded.MenuBook, "目录") { openChapters() }
                    DockAction(
                        icon = if (inShelf) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        label = "书架",
                        active = inShelf,
                    ) { onBookmark() }
                    DockAction(
                        icon = Icons.Rounded.DarkMode,
                        label = "夜间",
                        active = session.darkWeb,
                    ) { prefs.updateWebDarkOverride(if (session.darkWeb) 0 else 1) }
                    DockAction(
                        icon = Icons.Rounded.InvertColors,
                        label = "墨水屏",
                        active = prefs.eInk,
                    ) { prefs.updateEInk(!prefs.eInk) }
                    DockAction(Icons.Rounded.Tune, "设置") { showSettings = true }
                    DockAction(Icons.Rounded.KeyboardArrowDown, "收起") { onToggle() }
                }
            }
        }

        // 操作栏收起时，底部留一枚小把手，点它再唤出
        AnimatedVisibility(
            visible = !visible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 14.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(64.dp)
                    .height(30.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onToggle),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(scheme.onSurfaceVariant.copy(alpha = 0.45f)),
                )
            }
        }
    }

    if (showChapters) {
        ModalBottomSheet(
            onDismissRequest = { showChapters = false },
            sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden),
            containerColor = scheme.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 20.dp),
            ) {
                Text(
                    text = if (chapters.isEmpty()) "目录" else "目录 · ${chapters.size} 章",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                )
                when {
                    loadingChapters -> {
                        LinearWavyProgressIndicator(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                        )
                    }

                    chapterError != null -> {
                        Text(
                            text = chapterError.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                        )
                        TextButton(onClick = {
                            chapters = emptyList()
                            openChapters()
                        }) { Text("重试") }
                    }

                    else -> {
                        LazyColumn(modifier = Modifier.heightIn(max = 520.dp)) {
                            itemsIndexed(chapters, key = { _, c -> c.itemId }) { index, chapter ->
                                val prev = chapters.getOrNull(index - 1)
                                if (prev == null || prev.volume != chapter.volume) {
                                    if (chapter.volume.isNotBlank()) {
                                        Text(
                                            text = chapter.volume,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = scheme.primary,
                                            modifier = Modifier.padding(
                                                start = 6.dp,
                                                top = 14.dp,
                                                bottom = 4.dp,
                                            ),
                                        )
                                    }
                                }
                                Text(
                                    text = chapter.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            session.load(Fanqie.readerUrl(chapter.itemId))
                                            showChapters = false
                                        }
                                        .padding(horizontal = 6.dp, vertical = 12.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSettings) {
        ModalBottomSheet(
            onDismissRequest = { showSettings = false },
            sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden),
            containerColor = scheme.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 28.dp),
            ) {
                Text(
                    text = "阅读设置",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(start = 6.dp, bottom = 10.dp),
                )
                SwitchRow(
                    icon = Icons.Rounded.DarkMode,
                    title = "网页夜间",
                    subtitle = "让章节页使用深色渲染",
                    checked = session.darkWeb,
                    onCheckedChange = { prefs.updateWebDarkOverride(if (it) 1 else 0) },
                )
                SwitchRow(
                    icon = Icons.Rounded.InvertColors,
                    title = "墨水屏",
                    subtitle = "全局去色，减少彩色刷新",
                    checked = prefs.eInk,
                    onCheckedChange = prefs::updateEInk,
                )
                SwitchRow(
                    icon = Icons.Rounded.StayCurrentPortrait,
                    title = "常亮",
                    subtitle = "阅读时不自动熄屏",
                    checked = prefs.keepScreenOn,
                    onCheckedChange = prefs::updateKeepScreenOn,
                )
                SwitchRow(
                    icon = Icons.Rounded.Tune,
                    title = "净化阅读",
                    subtitle = "隐藏底部「打开 APP」横幅",
                    checked = prefs.purify,
                    onCheckedChange = prefs::updatePurify,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            showSettings = false
                            onShare()
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("分享")
                    }
                    Button(
                        onClick = {
                            showSettings = false
                            onBookmark()
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text(if (inShelf) "已在书架" else "加入书架") }
                }
            }
        }
    }
}

@Composable
private fun RowScope.DockAction(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val tint by animateColorAsState(
        targetValue = if (active) scheme.primary else scheme.onSurfaceVariant,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "dockTint",
    )
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1,
        )
    }
}
