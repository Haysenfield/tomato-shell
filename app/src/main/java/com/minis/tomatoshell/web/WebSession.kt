package com.minis.tomatoshell.web

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature

/** 番茄小说网页版的入口与地址规则。 */
object Fanqie {
    const val HOST = "fanqienovel.com"
    const val HOME = "https://fanqienovel.com/"

    /**
     * 干净的移动端 Chrome UA。
     * 官方 UA 里的 "; wv" 会让站点把页面降级成 WebView 版，这里刻意去掉。
     */
    const val UA =
        "Mozilla/5.0 (Linux; Android 15; Pixel 8) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/140.0.0.0 Mobile Safari/537.36"

    private val pageRegex = Regex("/page/(\\d+)")
    private val readerRegex = Regex("/reader/(\\d+)")

    fun searchUrl(query: String): String =
        "https://fanqienovel.com/search/" + Uri.encode(query.trim())

    fun isReader(url: String): Boolean =
        readerRegex.containsMatchIn(Uri.parse(url).path.orEmpty())

    fun bookId(url: String): String? =
        pageRegex.find(Uri.parse(url).path.orEmpty())?.groupValues?.getOrNull(1)

    fun chapterId(url: String): String? =
        readerRegex.find(Uri.parse(url).path.orEmpty())?.groupValues?.getOrNull(1)

    /** 站点自身的域名与静态资源域名，留在 WebView 内打开。 */
    fun isInternal(url: String): Boolean {
        val host = Uri.parse(url).host ?: return false
        return host == HOST ||
            host.endsWith(".$HOST") ||
            host.endsWith("fqnovelstatic.com") ||
            host.endsWith("byteimg.com") ||
            host.endsWith("bytedance.com") ||
            host.endsWith("snssdk.com")
    }

    fun bookPageUrl(bookId: String) = "https://fanqienovel.com/page/$bookId"

    fun readerUrl(itemId: String) = "https://fanqienovel.com/reader/$itemId"
}

/**
 * 一个 WebView 会话 = 一个标签页的全部网页状态。
 * 之所以自己缓存 WebView：切到设置页再回来不该重新加载、丢滚动位置。
 */
@SuppressLint("SetJavaScriptEnabled")
class WebSession(context: Context) {

    val web: WebView = WebView(context)

    init {
        web.overScrollMode = View.OVER_SCROLL_NEVER
        web.isVerticalScrollBarEnabled = false
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            useWideViewPort = true
            loadWithOverviewMode = true
            builtInZoomControls = false
            displayZoomControls = false
            setSupportZoom(false)
            textZoom = 100
            mediaPlaybackRequiresUserGesture = true
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            cacheMode = WebSettings.LOAD_DEFAULT
            allowFileAccess = false
            allowContentAccess = false
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            userAgentString = Fanqie.UA
        }
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(web, true)
        }
        web.webViewClient = TomatoClient()
        web.webChromeClient = TomatoChromeClient()
        web.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        WebView.setWebContentsDebuggingEnabled(com.minis.tomatoshell.BuildConfig.DEBUG)
    }

    var title by mutableStateOf("")
        private set

    var progress by mutableIntStateOf(0)
        private set

    var currentUrl by mutableStateOf("")
        private set

    var readerMode by mutableStateOf(false)
        private set

    /** 发现/搜索页打开书页时回调（bookId, 标题, 页面地址）。 */
    var onBookPage: ((String, String, String) -> Unit)? = null

    /** 进入或离开章节页。 */
    var onReaderChanged: ((Boolean, String) -> Unit)? = null

    /** 章节标题变化（用于书架进度）。 */
    var onChapter: ((bookId: String?, url: String, title: String) -> Unit)? = null

    var darkWeb by mutableStateOf(false)
        private set
    var eInkWeb by mutableStateOf(false)
        private set
    var purify by mutableStateOf(true)
        private set

    var currentBookId by mutableStateOf<String?>(null)
        private set

    /** 当前书籍标题（书页标题，或章节页里指向书页的链接文字）。 */
    var bookTitle by mutableStateOf<String?>(null)
        private set

    fun load(url: String) {
        web.loadUrl(url)
    }

    fun reload() = web.reload()

    fun goBack(): Boolean {
        if (web.canGoBack()) {
            web.goBack()
            return true
        }
        return false
    }

    fun canGoBack(): Boolean = web.canGoBack()

    fun currentTitle(): String = title

    fun currentBook(): String? = currentBookId

    /** 主题 / 夜间 / 净化 设置注入，随时可改。 */
    fun setModes(dark: Boolean, eInk: Boolean, purifyBanners: Boolean) {
        val changed = darkWeb != dark || eInkWeb != eInk || purify != purifyBanners
        darkWeb = dark
        eInkWeb = eInk
        purify = purifyBanners
        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
            runCatching {
                WebSettingsCompat.setAlgorithmicDarkeningAllowed(web.settings, dark)
            }
        }
        if (changed) applyPageStyle()
    }

    private fun handleUrl(url: String, view: WebView) {
        currentUrl = url
        val reader = Fanqie.isReader(url)
        if (reader != readerMode) {
            readerMode = reader
            onReaderChanged?.invoke(reader, url)
        }
        Fanqie.bookId(url)?.let { id ->
            currentBookId = id
            val pageTitle = view.title.orEmpty().clean()
            if (pageTitle.isNotBlank()) bookTitle = pageTitle
            onBookPage?.invoke(id, pageTitle, url)
        }
        if (reader) {
            if (currentBookId == null) discoverBookFromDom()
            onChapter?.invoke(currentBookId, url, view.title.orEmpty().clean())
            queryDocumentTitle { fresh ->
                if (fresh.isNotBlank()) {
                    title = fresh
                    onChapter?.invoke(currentBookId, url, fresh)
                }
            }
        }
        if (reader || Fanqie.bookId(url) != null) syncBookMeta()
    }

    /**
     * 番茄把书页数据放在 window.__INITIAL_STATE__.page 里，
     * 这里拿到的是干净的 bookName（不会带「完整版在线免费阅读」这类后缀）。
     */
    private fun syncBookMeta() {
        val js = """
            (function(){
              try{
                var s=window.__INITIAL_STATE__;
                if(!s)return '';
                var p=s.page||{};
                var c=(s.reader&&s.reader.chapterData)||{};
                return (p.bookId||c.bookId||'')+'|'+(p.bookName||c.bookName||'');
              }catch(e){return '';}
            })();
        """.trimIndent()
        web.evaluateJavascript(js) { raw ->
            val value = raw.unquote()
            val id = value.substringBefore('|').trim()
            val name = value.substringAfter('|', "").trim()
            if (id.isBlank()) return@evaluateJavascript
            if (currentBookId == null) currentBookId = id
            if (name.isNotBlank()) bookTitle = name
            val url = currentUrl
            if (Fanqie.bookId(url) != null) {
                onBookPage?.invoke(id, name, url)
            }
        }
    }

    /**
     * 直接打开章节链接时 URL 里只有章节 id。
     * 章节页一般有指向书页的链接，用它的 href 和文字补全书籍信息，
     * 这样「加入书架」能存下正确的书名。
     */
    private fun discoverBookFromDom() {
        val js = """
            (function(){
              var a=document.querySelector('a[href*="/page/"]');
              if(!a)return '';
              return (a.getAttribute('href')||'')+'|'+((a.textContent||'').trim());
            })();
        """.trimIndent()
        web.evaluateJavascript(js) { raw ->
            val value = raw.unquote()
            val href = value.substringBefore('|')
            val label = value.substringAfter('|', "").trim()
            Fanqie.bookId(href)?.let { id ->
                if (currentBookId == null) {
                    currentBookId = id
                    if (label.isNotBlank()) bookTitle = label
                }
            }
        }
    }

    private fun queryDocumentTitle(onResult: (String) -> Unit) {
        web.evaluateJavascript("document.title") { raw ->
            onResult(raw.unquote())
        }
    }

    private fun applyPageStyle() {
        val css = buildString {
            if (eInkWeb) append("html{filter:grayscale(1)!important;}")
            if (darkWeb) {
                // 站点自身已经是深色时这条规则匹配不到，正常页面则压暗背景减少白闪
                append("html{color-scheme:dark;}")
            }
        }
        val purifyJs = if (purify) PURIFY_JS else ""
        val script = """
            (function(){
              var id='tomato-shell-style';
              var el=document.getElementById(id);
              if(!el){el=document.createElement('style');el.id=id;(document.head||document.documentElement).appendChild(el);}
              el.textContent=${css.jsString()};
              $purifyJs
            })();
        """.trimIndent()
        web.evaluateJavascript(script, null)
    }

    private inner class TomatoClient : WebViewClient() {

        override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
            handleUrl(url, view)
        }

        override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
            progress = 0
            currentUrl = url
        }

        override fun onPageFinished(view: WebView, url: String) {
            progress = 100
            val pageTitle = view.title.orEmpty().clean()
            if (pageTitle.isNotBlank()) title = pageTitle
            handleUrl(url, view)
            applyPageStyle()
        }

        override fun shouldOverrideUrlLoading(
            view: WebView,
            request: WebResourceRequest,
        ): Boolean {
            if (!request.isForMainFrame) return false
            val url = request.url.toString()
            val scheme = request.url.scheme.orEmpty()
            if (scheme != "http" && scheme != "https") {
                // snssdk1128:// 之类的唤起链接交给系统处理，WebView 自己不处理
                runCatching {
                    view.context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }
                return true
            }
            if (Fanqie.isInternal(url)) return false
            runCatching {
                view.context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }.onFailure { if (it !is ActivityNotFoundException) throw it }
            return true
        }
    }

    private inner class TomatoChromeClient : WebChromeClient() {
        override fun onProgressChanged(view: WebView, newProgress: Int) {
            progress = newProgress
        }

        override fun onReceivedTitle(view: WebView, title: String?) {
            val clean = title.orEmpty().clean()
            if (clean.isNotBlank()) this@WebSession.title = clean
        }
    }

    private companion object {
        /**
         * 只处理「固定定位 + 文案像推广横幅」的元素，不误杀站点自己的目录/夜间菜单。
         */
        const val PURIFY_JS = """
            (function(){
              if(window.__tomatoPurify)return;window.__tomatoPurify=true;
              var banner=/打开.*APP|下载.*APP|去\s*APP|安装.*APP|立即下载|扫码下载/;
              function kill(el){
                var cs=getComputedStyle(el);
                if(cs.position!=='fixed'&&cs.position!=='sticky')return;
                var r=el.getBoundingClientRect();
                if(r.height<=0||r.height>200)return;
                if(r.bottom<window.innerHeight-8)return;
                if(banner.test((el.innerText||'').slice(0,60))){el.style.display='none';}
              }
              function sweep(){
                if(!document.body)return;
                document.querySelectorAll('body *').forEach(kill);
              }
              setTimeout(sweep,900);setTimeout(sweep,2200);
              try{new MutationObserver(sweep).observe(document.body,{childList:true,subtree:true});}catch(e){}
            })();
        """
    }
}

/** 去掉 evaluateJavascript 回传的 JSON 引号，并把 \uXXXX 还原成中文。 */
private fun String.unquote(): String {
    val trimmed = trim()
    if (trimmed.length >= 2 && trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
        return runCatching {
            (org.json.JSONTokener(trimmed).nextValue() as? String) ?: trimmed
        }.getOrDefault(trimmed)
    }
    return trimmed
}

private fun String.clean(): String =
    trim()
        .substringBefore("_")
        .substringBefore("-")
        .removeSuffix("完整版在线免费阅读")
        .removeSuffix("全文阅读")
        .trim()

/** 把任意字符串安全地嵌进 JS 单行表达式里。 */
private fun String.jsString(): String {
    val escaped = replace("\\", "\\\\").replace("'", "\\'").replace("\n", "")
    return "'$escaped'"
}
