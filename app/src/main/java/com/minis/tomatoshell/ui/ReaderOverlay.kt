package com.minis.tomatoshell.ui

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import com.minis.tomatoshell.data.AppPrefs
import com.minis.tomatoshell.ui.components.SwitchRow
import com.minis.tomatoshell.web.Fanqie
import com.minis.tomatoshell.web.WebSession

/**
 * 沉浸阅读层：章节页由网页渲染，这一层只放「壳」——
 * 顶部一枚小胶囊显示书名/章节，底部一条 MD3E 浮动工具栏。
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
    modifier: Modifier = Modifier,
) {
    var showSheet by remember { mutableStateOf(false) }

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
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // 底部：浮动工具栏
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            HorizontalFloatingToolbar(
                expanded = true,
                modifier = Modifier.padding(horizontal = 16.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp),
            ) {
                IconButton(
                    onClick = { if (!session.goBack()) onExit() },
                ) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "上一页")
                }
                IconButton(onClick = { prefs.updateWebDarkOverride(if (session.darkWeb) 0 else 1) }) {
                    Icon(
                        Icons.Rounded.DarkMode,
                        contentDescription = "网页夜间",
                        tint = if (session.darkWeb) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                IconButton(onClick = { prefs.updateEInk(!prefs.eInk) }) {
                    Icon(
                        Icons.Rounded.InvertColors,
                        contentDescription = "墨水屏",
                        tint = if (prefs.eInk) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                IconButton(onClick = onBookmark) {
                    Icon(
                        imageVector = if (inShelf) {
                            Icons.Rounded.Bookmark
                        } else {
                            Icons.Rounded.BookmarkBorder
                        },
                        contentDescription = if (inShelf) "已在书架" else "加入书架",
                        tint = if (inShelf) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                IconButton(onClick = { showSheet = true }) {
                    Icon(Icons.Rounded.Tune, contentDescription = "阅读设置")
                }
                IconButton(onClick = onToggle) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "收起工具栏")
                }
            }
        }

        // 工具栏收起时，底部留一枚小把手，点它再唤出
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
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)),
                )
            }
        }
    }

    if (showSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            dragHandle = { androidx.compose.material3.BottomSheetDefaults.DragHandle() },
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
                if (session.currentBookId != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        androidx.compose.material3.OutlinedButton(
                            onClick = {
                                showSheet = false
                                session.load(Fanqie.bookPageUrl(session.currentBookId!!))
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("回到书籍详情") }
                        androidx.compose.material3.Button(
                            onClick = {
                                showSheet = false
                                onBookmark()
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text(if (inShelf) "已在书架" else "加入书架") }
                    }
                }
            }
        }
    }
}
