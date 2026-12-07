package com.minis.tomatoshell.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.ContextWrapper
import android.os.SystemClock
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.WebStorage
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.minis.tomatoshell.data.AppPrefs
import com.minis.tomatoshell.data.ShelfStore
import com.minis.tomatoshell.ui.screens.AccountScreen
import com.minis.tomatoshell.ui.screens.SearchScreen
import com.minis.tomatoshell.ui.screens.SettingsScreen
import com.minis.tomatoshell.ui.screens.ShelfScreen
import com.minis.tomatoshell.ui.screens.StoreScreen
import com.minis.tomatoshell.web.Fanqie
import com.minis.tomatoshell.web.WebSession
import kotlin.math.max

private data class NavItem(val label: String, val icon: ImageVector)

private val navItems = listOf(
    NavItem("书架", Icons.Rounded.AutoStories),
    NavItem("书城", Icons.Rounded.Explore),
    NavItem("搜索", Icons.Rounded.Search),
    NavItem("设置", Icons.Rounded.Settings),
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TomatoShellApp(
    prefs: AppPrefs,
    shelf: ShelfStore,
    initialUrl: String?,
) {
    val context = LocalContext.current
    val storeSession = remember { WebSession(context) }
    val searchSession = remember { WebSession(context) }
    val accountSession = remember { WebSession(context) }

    var tab by rememberSaveable { mutableStateOf(1) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var toolbarVisible by remember { mutableStateOf(true) }
    var showUrlDialog by remember { mutableStateOf(false) }
    var showAccount by remember { mutableStateOf(false) }
    var urlDraft by remember { mutableStateOf("") }
    var urlError by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    val activeSession = when (tab) {
        1 -> storeSession
        2 -> searchSession
        else -> null
    }
    val readerMode = activeSession?.readerMode == true
    val webCanGoBack = remember(tab, activeSession?.currentUrl) {
        activeSession?.canGoBack() == true
    }
    val activeBookId = activeSession?.currentBookId
    val inShelf = activeBookId != null && shelf.find(activeBookId) != null

    // 首次进入 / 外部链接：加载对应页面
    LaunchedEffect(initialUrl) {
        val link = initialUrl
        if (!link.isNullOrBlank()) {
            tab = 1
            storeSession.load(link)
        } else if (storeSession.currentUrl.isBlank()) {
            storeSession.load(Fanqie.HOME)
        }
    }

    // 网页回调 → 书架
    SideEffect {
        storeSession.onBookPage = { id, title, url -> shelf.touchBook(id, title, url) }
        storeSession.onChapter = { id, url, chapter ->
            if (id != null) shelf.markReading(id, url, chapter)
        }
        searchSession.onBookPage = { id, title, url -> shelf.touchBook(id, title, url) }
        searchSession.onChapter = { id, url, chapter ->
            if (id != null) shelf.markReading(id, url, chapter)
        }
    }

    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val dark = when (prefs.themeMode) {
        AppPrefs.THEME_LIGHT -> false
        AppPrefs.THEME_DARK -> true
        else -> systemDark
    }
    val webDark = when (prefs.webDarkOverride) {
        0 -> false
        1 -> true
        else -> dark
    }

    LaunchedEffect(webDark, prefs.eInk, prefs.purify, storeSession, searchSession, accountSession) {
        storeSession.setModes(webDark, prefs.eInk, prefs.purify)
        searchSession.setModes(webDark, prefs.eInk, prefs.purify)
        accountSession.setModes(webDark, prefs.eInk, prefs.purify)
    }

    LaunchedEffect(readerMode) {
        toolbarVisible = true
    }

    // 沉浸阅读：系统栏、常亮、阅读计时
    val activity = context.findActivity()
    LaunchedEffect(readerMode, prefs.keepScreenOn) {
        val window = activity?.window ?: return@LaunchedEffect
        if (readerMode && prefs.keepScreenOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (readerMode) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    DisposableEffect(readerMode, activeSession) {
        val started = SystemClock.elapsedRealtime()
        onDispose {
            if (readerMode && activeSession != null) {
                val elapsed = SystemClock.elapsedRealtime() - started
                if (elapsed >= 20_000L) {
                    val minutes = max(1, (elapsed / 60_000L).toInt())
                    activeSession.currentBookId?.let { shelf.addMinutes(it, minutes) }
                }
            }
        }
    }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            message = null
        }
    }

    fun bookmarkCurrent() {
        val session = activeSession ?: return
        val id = session.currentBookId
        if (id == null) {
            message = "先从书城打开这本书的详情页，再收藏"
            return
        }
        if (shelf.find(id) != null) {
            message = "已经在书架里了"
            return
        }
        shelf.touchBook(id, session.bookTitle ?: session.title, Fanqie.bookPageUrl(id))
        message = "已加入书架"
    }

    fun shareCurrent() {
        val session = activeSession ?: return
        val url = session.currentUrl.ifBlank { Fanqie.HOME }
        val title = session.bookTitle ?: session.title
        val text = if (title.isBlank()) url else "$title $url"
        runCatching {
            context.startActivity(
                Intent.createChooser(
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                    },
                    "分享到",
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    BackHandler(
        enabled = showAccount || readerMode || tab != 1 || webCanGoBack,
    ) {
        when {
            showAccount -> showAccount = false
            readerMode && activeSession?.goBack() == true -> Unit
            tab != 1 -> tab = 1
            tab == 1 && storeSession.goBack() -> Unit
            else -> activity?.finish()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (!readerMode && !showAccount) {
                NavigationBar(
                    // 和页面同一个底色，避免内容与底栏之间露出一条近白色的缝
                    containerColor = MaterialTheme.colorScheme.background,
                    tonalElevation = 0.dp,
                ) {
                    navItems.forEachIndexed { index, item ->
                        NavigationBarItem(
                            selected = tab == index,
                            onClick = { tab = index },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            Crossfade(
                targetState = tab,
                animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                label = "tab",
            ) { current ->
                when (current) {
                    0 -> ShelfScreen(
                        books = shelf.books,
                        onOpenBook = { book ->
                            tab = 1
                            storeSession.load(book.lastUrl.ifBlank { book.pageUrl })
                        },
                        onRemoveBook = { shelf.remove(it.id) },
                        onGoStore = { tab = 1 },
                        onSearch = { tab = 2 },
                        onOpenUrl = { showUrlDialog = true },
                        modifier = Modifier.fillMaxSize(),
                    )

                    1 -> StoreScreen(
                        session = storeSession,
                        prefs = prefs,
                        onTapWeb = null,
                        onOpenUrl = { showUrlDialog = true },
                        immersive = readerMode,
                        modifier = Modifier.fillMaxSize(),
                    )

                    2 -> SearchScreen(
                        session = searchSession,
                        prefs = prefs,
                        initialQuery = searchQuery,
                        onTapWeb = null,
                        onQueryCommitted = { searchQuery = it },
                        immersive = readerMode,
                        modifier = Modifier.fillMaxSize(),
                    )

                    else -> SettingsScreen(
                        prefs = prefs,
                        onOpenAccount = { showAccount = true },
                        onClearWebData = {
                            CookieManager.getInstance().removeAllCookies(null)
                            CookieManager.getInstance().flush()
                            WebStorage.getInstance().deleteAllData()
                            listOf(storeSession, searchSession).forEach { session ->
                                session.web.clearCache(true)
                                session.web.clearHistory()
                                session.web.clearFormData()
                            }
                            storeSession.load(Fanqie.HOME)
                            searchSession.load("about:blank")
                            message = "网页数据已清除"
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            if (showAccount) {
                AccountScreen(
                    session = accountSession,
                    shelf = shelf,
                    onClose = { showAccount = false },
                    onMessage = { message = it },
                    modifier = Modifier.fillMaxSize(),
                )
            }

            if (readerMode && activeSession != null) {
                ReaderOverlay(
                    session = activeSession,
                    prefs = prefs,
                    visible = toolbarVisible,
                    inShelf = inShelf,
                    onToggle = { toolbarVisible = !toolbarVisible },
                    onExit = {
                        if (!activeSession.goBack()) {
                            tab = 1
                            storeSession.load(Fanqie.HOME)
                        }
                    },
                    onBookmark = { bookmarkCurrent() },
                    onShare = { shareCurrent() },
                )
            }
        }
    }

    if (showUrlDialog) {
        AlertDialog(
            onDismissRequest = {
                showUrlDialog = false
                urlError = null
            },
            title = { Text("打开番茄链接") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "支持书页、章节页，或直接输入书籍 ID。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = urlDraft,
                        onValueChange = {
                            urlDraft = it
                            urlError = null
                        },
                        singleLine = true,
                        isError = urlError != null,
                        label = { Text("链接或书籍 ID") },
                        supportingText = {
                            Text(urlError ?: "例：https://fanqienovel.com/page/123456")
                        },
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val normalized = normalizeLink(urlDraft)
                        if (normalized == null) {
                            urlError = "只识别 fanqienovel.com 的链接或纯数字书籍 ID"
                        } else {
                            showUrlDialog = false
                            urlDraft = ""
                            tab = 1
                            storeSession.load(normalized)
                        }
                    },
                ) { Text("打开") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showUrlDialog = false
                        urlError = null
                    },
                ) { Text("取消") }
            },
        )
    }
}

private fun normalizeLink(raw: String): String? {
    val text = raw.trim()
    if (text.isEmpty()) return null
    if (text.all { it.isDigit() }) return Fanqie.bookPageUrl(text)
    val withScheme = if (text.startsWith("http://") || text.startsWith("https://")) {
        text
    } else {
        "https://$text"
    }
    val uri = android.net.Uri.parse(withScheme)
    val host = uri.host ?: return null
    if (host != Fanqie.HOST && !host.endsWith(".${Fanqie.HOST}")) return null
    return withScheme
}

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
