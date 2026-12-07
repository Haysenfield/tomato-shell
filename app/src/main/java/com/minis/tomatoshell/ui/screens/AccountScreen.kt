package com.minis.tomatoshell.ui.screens

import android.webkit.CookieManager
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.minis.tomatoshell.data.ShelfStore
import com.minis.tomatoshell.ui.components.FanqieWebHost
import com.minis.tomatoshell.web.Fanqie
import com.minis.tomatoshell.web.WebSession
import org.json.JSONArray

/**
 * 账号页：直接嵌番茄自己的书架页。
 * 登录走站点自己的弹窗；「同步」只是把网页书架里指向 /page/ 的链接读出来，
 * 不做任何账号接口调用，也不存密码。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen(
    session: WebSession,
    shelf: ShelfStore,
    onClose: () -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val background = MaterialTheme.colorScheme.background

    LaunchedEffect(Unit) {
        if (session.currentUrl.isBlank()) {
            session.load("https://fanqienovel.com/bookshelf")
        }
    }

    fun syncShelf() {
        session.web.evaluateJavascript(SYNC_JS) { raw ->
            val text = raw.unquoteJson()
            val parsed = runCatching { JSONArray(text) }.getOrNull()
            if (parsed == null || parsed.length() == 0) {
                onMessage("网页书架里没找到书，确认已经登录")
                return@evaluateJavascript
            }
            var count = 0
            for (i in 0 until parsed.length()) {
                val obj = parsed.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                if (id.isBlank()) continue
                val title = obj.optString("t").cleanBookTitle()
                shelf.touchBook(id, title, Fanqie.bookPageUrl(id))
                count++
            }
            onMessage("已同步 $count 本书到本地书架")
        }
    }

    fun clickLogin() {
        session.web.evaluateJavascript(LOGIN_JS) { raw ->
            if (raw.unquoteJson() != "clicked") {
                onMessage("没找到登录按钮，直接在页面里操作即可")
            }
        }
    }

    fun logout() {
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
        session.load("https://fanqienovel.com/bookshelf")
        onMessage("已退出登录")
    }

    Scaffold(
        modifier = modifier,
        containerColor = background,
        topBar = {
            TopAppBar(
                title = { Text("账号与书架") },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "关闭")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = background),
                actions = {
                    IconButton(onClick = { clickLogin() }) {
                        Icon(Icons.Rounded.Login, contentDescription = "登录")
                    }
                    IconButton(onClick = { syncShelf() }) {
                        Icon(Icons.Rounded.Sync, contentDescription = "同步书架")
                    }
                    IconButton(onClick = { logout() }) {
                        Icon(Icons.Rounded.Logout, contentDescription = "退出登录")
                    }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "登录后点右上角同步",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "会把网页书架里的书导入本地书架；登录态只存在 WebView 里。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            text = "番茄账号",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            FanqieWebHost(session = session, modifier = Modifier.weight(1f).fillMaxWidth())
        }
    }
}

/** evaluateJavascript 返回的是 JSON 字符串字面量，先解出里面的内容。 */
private fun String.unquoteJson(): String {
    val t = trim()
    if (t.length < 2 || !t.startsWith("\"") || !t.endsWith("\"")) return t
    return runCatching {
        (org.json.JSONTokener(t).nextValue() as? String) ?: t
    }.getOrDefault(t)
}

private fun String.cleanBookTitle(): String =
    replace("_番茄小说", "").trim().take(40)

private const val LOGIN_JS = """
    (function(){
      var words=['登录','立即登录','去登录','登录/注册','登录 / 注册'];
      var els=document.querySelectorAll('button,a,div,span');
      for(var i=0;i<els.length;i++){
        var e=els[i];
        var t=(e.innerText||'').trim();
        if(words.indexOf(t)===-1) continue;
        var r=e.getBoundingClientRect();
        if(r.width<4||r.height<4) continue;
        e.click();
        return 'clicked';
      }
      return 'none';
    })();
"""

private const val SYNC_JS = """
    (function(){
      var out=[],seen={};
      var as=document.querySelectorAll('a[href*="/page/"]');
      for(var i=0;i<as.length;i++){
        var a=as[i];
        var m=(a.getAttribute('href')||'').match(/\/page\/([0-9]+)/);
        if(!m) continue;
        var id=m[1];
        if(seen[id]) continue; seen[id]=1;
        var img=a.querySelector('img');
        var t=(a.getAttribute('title')||(img&&(img.getAttribute('alt')||''))||a.innerText||'').trim();
        out.push({id:id,t:t.slice(0,40)});
      }
      return JSON.stringify(out);
    })();
"""
