package com.minis.tomatoshell.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.minis.tomatoshell.data.AppPrefs
import com.minis.tomatoshell.ui.components.FanqieWebHost
import com.minis.tomatoshell.ui.components.TomatoMark
import com.minis.tomatoshell.web.Fanqie
import com.minis.tomatoshell.web.WebSession

private val hotWords = listOf("剑来", "十日终焉", "诡秘之主", "道诡异仙", "夜无疆", "诸神愚戏")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    session: WebSession,
    prefs: AppPrefs,
    initialQuery: String,
    onTapWeb: (() -> Unit)?,
    onQueryCommitted: (String) -> Unit,
    modifier: Modifier = Modifier,
    immersive: Boolean = false,
) {
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var searched by rememberSaveable { mutableStateOf(initialQuery.isNotBlank()) }
    var focused by rememberSaveable { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val background = MaterialTheme.colorScheme.background

    fun submit(text: String) {
        val q = text.trim()
        if (q.isEmpty()) return
        query = q
        searched = true
        session.load(Fanqie.searchUrl(q))
        onQueryCommitted(q)
        keyboard?.hide()
        focusManager.clearFocus()
    }

    LaunchedEffect(Unit) {
        if (initialQuery.isNotBlank() && session.currentUrl.isBlank()) {
            session.load(Fanqie.searchUrl(initialQuery))
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = background,
        topBar = {
            if (!immersive) {
                TopAppBar(
                    title = { Text("搜索") },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = background),
                )
            }
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (!immersive) {
                val fieldColor = if (focused) {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = fieldColor,
                    tonalElevation = if (focused) 3.dp else 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 18.dp, end = 6.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Box(modifier = Modifier.weight(1f).padding(vertical = 15.dp)) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "搜书名、作者，或一句台词",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = LocalTextStyle.current.merge(
                                    MaterialTheme.typography.bodyLarge.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                    ),
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { submit(query) }),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { focused = it.isFocused },
                            )
                        }
                        AnimatedVisibility(
                            visible = query.isNotEmpty(),
                            enter = fadeIn() + scaleIn(),
                            exit = fadeOut() + scaleOut(),
                        ) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "清空")
                            }
                        }
                    }
                }
            }

            if (!searched && !immersive) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                        text = "大家都在搜",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        hotWords.take(3).forEach { word ->
                            AssistChip(onClick = { submit(word) }, label = { Text(word) })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        hotWords.drop(3).take(3).forEach { word ->
                            AssistChip(onClick = { submit(word) }, label = { Text(word) })
                        }
                    }
                    Spacer(Modifier.height(36.dp))
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        TomatoMark(modifier = Modifier.size(120.dp))
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "搜到就能直接看",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                WebPane(session = session, onTap = onTapWeb)
            }
        }
    }
}

/** 搜索页的网页容器。 */
@Composable
private fun WebPane(
    session: WebSession,
    modifier: Modifier = Modifier,
    onTap: (() -> Unit)? = null,
) {
    Column(modifier = modifier.fillMaxSize()) {
        FanqieWebHost(
            session = session,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            onTap = onTap,
        )
    }
}
