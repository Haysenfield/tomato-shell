package com.minis.tomatoshell.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minis.tomatoshell.data.AppPrefs
import com.minis.tomatoshell.ui.components.FanqieWebHost
import com.minis.tomatoshell.ui.components.RemoteCover
import com.minis.tomatoshell.ui.components.SectionTitle
import com.minis.tomatoshell.web.Fanqie
import com.minis.tomatoshell.web.HomeFeed
import com.minis.tomatoshell.web.HomeSource
import com.minis.tomatoshell.web.StoreBook
import com.minis.tomatoshell.web.StoreUpdate
import com.minis.tomatoshell.web.WebSession
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StoreScreen(
    session: WebSession,
    prefs: AppPrefs,
    onTapWeb: (() -> Unit)?,
    onOpenUrl: () -> Unit,
    modifier: Modifier = Modifier,
    immersive: Boolean = false,
) {
    var webMode by rememberSaveable { mutableStateOf(false) }
    var feed by remember { mutableStateOf<HomeFeed?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val background = MaterialTheme.colorScheme.background

    fun openBook(bookId: String) {
        webMode = true
        session.load(Fanqie.bookPageUrl(bookId))
    }

    fun reloadFeed() {
        loading = true
        error = null
        scope.launch {
            val data = HomeSource.load()
            feed = data
            loading = false
            if (data == null || data.isEmpty) {
                error = "没拿到书城数据，检查网络后重试"
            }
        }
    }

    LaunchedEffect(Unit) {
        if (feed == null) reloadFeed()
    }

    // 从书架或外部链接进来时，直接切到网页模式，别把用户挡在精选页
    LaunchedEffect(session.currentUrl) {
        val url = session.currentUrl
        if (url.contains("/page/") || url.contains("/reader/")) webMode = true
    }

    LaunchedEffect(background) {
        session.web.setBackgroundColor(background.toArgb())
    }

    if (webMode) {
        WebStore(
            session = session,
            prefs = prefs,
            immersive = immersive,
            onTapWeb = onTapWeb,
            onOpenUrl = onOpenUrl,
            onBackToNative = {
                session.load(Fanqie.HOME)
                webMode = false
            },
            modifier = modifier,
        )
    } else {
        NativeStore(
            feed = feed,
            loading = loading,
            error = error,
            onRetry = { reloadFeed() },
            onOpenBook = { openBook(it) },
            onOpenWeb = {
                webMode = true
                if (session.currentUrl.isBlank()) session.load(Fanqie.HOME)
            },
            modifier = modifier,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NativeStore(
    feed: HomeFeed?,
    loading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onOpenBook: (String) -> Unit,
    onOpenWeb: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val background = MaterialTheme.colorScheme.background
    Scaffold(
        modifier = modifier,
        containerColor = background,
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text("书城") },
                subtitle = { Text("编辑推荐 · 最近更新") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                actions = {
                    IconButton(onClick = onRetry) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "刷新")
                    }
                    IconButton(onClick = onOpenWeb) {
                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = "网页版书城")
                    }
                },
            )
        },
    ) { padding ->
        val data = feed
        when {
            loading -> Box(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    LoadingIndicator()
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "正在挑书…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            error != null -> Box(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error.orEmpty(), style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onRetry) { Text("重试") }
                }
            }

            data != null -> LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(bottom = 32.dp),
            ) {
                val hero = data.week.firstOrNull()
                if (hero != null) {
                    item("hero") { HeroCard(book = hero, onOpen = { onOpenBook(hero.bookId) }) }
                }
                if (data.week.isNotEmpty()) {
                    item("week") {
                        SectionTitle("本周推荐")
                        BookRow(data.week, onOpenBook)
                    }
                }
                if (data.editor.isNotEmpty()) {
                    item("editor") {
                        SectionTitle("编辑推荐")
                        BookRow(data.editor, onOpenBook)
                    }
                }
                if (data.updates.isNotEmpty()) {
                    item("update-title") { SectionTitle("最近更新") }
                    items(data.updates, key = { "${it.bookId}-${it.chapter}" }) { update ->
                        UpdateRow(update) { onOpenBook(update.bookId) }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroCard(book: StoreBook, onOpen: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(30.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp)
            .clickable(onClick = onOpen),
    ) {
        Row(modifier = Modifier.padding(16.dp)) {
            RemoteCover(
                url = book.cover,
                modifier = Modifier.width(104.dp).height(138.dp),
                shape = RoundedCornerShape(20.dp),
                initial = book.title.take(1),
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = book.category.ifBlank { "精选" },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = book.author,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = book.abstract,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(10.dp))
                Button(onClick = onOpen, shape = RoundedCornerShape(50)) {
                    Text("开始阅读")
                }
            }
        }
    }
}

@Composable
private fun BookRow(books: List<StoreBook>, onOpen: (String) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(books, key = { it.bookId }) { book ->
            Column(
                modifier = Modifier
                    .width(104.dp)
                    .clickable { onOpen(book.bookId) },
            ) {
                RemoteCover(
                    url = book.cover,
                    modifier = Modifier.width(104.dp).height(138.dp),
                    shape = RoundedCornerShape(18.dp),
                    initial = book.title.take(1),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = book.author,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun UpdateRow(update: StoreUpdate, onOpen: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.size(44.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = update.bookName.take(1),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = update.bookName,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = update.chapter.ifBlank { "已更新" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = update.category,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WebStore(
    session: WebSession,
    prefs: AppPrefs,
    immersive: Boolean,
    onTapWeb: (() -> Unit)?,
    onOpenUrl: () -> Unit,
    onBackToNative: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val background = MaterialTheme.colorScheme.background
    Scaffold(
        modifier = modifier,
        containerColor = background,
        topBar = {
            if (!immersive) {
                TopAppBar(
                    title = { Text(session.bookTitle ?: "书城 · 网页版") },
                    navigationIcon = {
                        IconButton(onClick = onBackToNative) {
                            Icon(Icons.Rounded.ArrowBack, contentDescription = "回到精选")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = background),
                    actions = {
                        IconButton(onClick = { session.load(Fanqie.HOME) }) {
                            Icon(Icons.Rounded.Home, contentDescription = "首页")
                        }
                        IconButton(onClick = onOpenUrl) {
                            Icon(Icons.Rounded.OpenInBrowser, contentDescription = "打开链接")
                        }
                        IconButton(onClick = { session.reload() }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "刷新")
                        }
                    },
                )
            }
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            val progress = session.progress
            if (progress in 1..99) {
                LinearWavyProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
                )
            }
            FanqieWebHost(
                session = session,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                onTap = onTapWeb,
            )
        }
    }
}

