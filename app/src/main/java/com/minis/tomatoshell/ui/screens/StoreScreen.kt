package com.minis.tomatoshell.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.minis.tomatoshell.data.AppPrefs
import com.minis.tomatoshell.ui.components.FanqieWebHost
import com.minis.tomatoshell.web.Fanqie
import com.minis.tomatoshell.web.WebSession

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
    val background = MaterialTheme.colorScheme.background

    LaunchedEffect(background) {
        session.web.setBackgroundColor(background.toArgb())
    }

    Scaffold(
        modifier = modifier,
        containerColor = background,
        topBar = {
            if (!immersive) {
                MediumFlexibleTopAppBar(
                    title = { Text("书城") },
                    subtitle = { Text("番茄小说 · 网页直连") },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = background,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                    actions = {
                        IconButton(onClick = { session.load(Fanqie.HOME) }) {
                            Icon(Icons.Rounded.Home, contentDescription = "回到首页")
                        }
                        IconButton(onClick = { onOpenUrl() }) {
                            Icon(Icons.Rounded.Link, contentDescription = "打开链接")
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
            WebProgress(session)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                FanqieWebHost(
                    session = session,
                    modifier = Modifier.fillMaxSize(),
                    onTap = onTapWeb,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WebProgress(session: WebSession) {
    val progress = session.progress
    if (progress in 1..99) {
        LinearWavyProgressIndicator(
            progress = { progress / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 2.dp),
            amplitude = { p -> (1f - p).coerceIn(0.1f, 1f) },
        )
    } else {
        Box(modifier = Modifier.fillMaxWidth().padding(top = 2.dp))
    }
}

/** 统一的网页容器（书城与搜索共用）。 */
@Composable
fun WebPane(session: WebSession, modifier: Modifier = Modifier, onTap: (() -> Unit)? = null) {
    Column(modifier = modifier.fillMaxSize()) {
        WebProgress(session)
        FanqieWebHost(
            session = session,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            onTap = onTap,
        )
    }
}
