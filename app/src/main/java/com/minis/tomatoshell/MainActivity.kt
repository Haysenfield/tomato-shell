package com.minis.tomatoshell

import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.minis.tomatoshell.data.AppPrefs
import com.minis.tomatoshell.data.ShelfStore
import com.minis.tomatoshell.ui.TomatoShellApp
import com.minis.tomatoshell.ui.theme.TomatoTheme

class MainActivity : ComponentActivity() {

    private var deepLink by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        deepLink = intent?.dataString?.takeIf { it.startsWith("http") }

        setContent {
            val prefs = remember { AppPrefs(applicationContext) }
            val shelf = remember { ShelfStore(applicationContext) }
            TomatoTheme(prefs) {
                TomatoShellApp(prefs = prefs, shelf = shelf, initialUrl = deepLink)
            }
        }
    }

    /**
     * 从浏览器/其他应用再次打开番茄链接时，不重建 Activity，直接交给对应的 WebView。
     * 通过重新赋值 deepLink 触发 Compose 侧处理。
     */
    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val url = intent.dataString?.takeIf { it.startsWith("http") }
        if (url != null) deepLink = url
    }
}

class TomatoApp : android.app.Application() {
    override fun onCreate() {
        super.onCreate()
        CookieManager.getInstance().setAcceptCookie(true)
        WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)
    }
}
