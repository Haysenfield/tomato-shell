# WebView 与 Java 反射相关
-keep class android.webkit.** { *; }
-keepclassmembers class * extends android.webkit.WebViewClient { *; }
-keepclassmembers class * extends android.webkit.WebChromeClient { *; }

# Compose 默认规则已由 AGP 提供，这里只保留 JS 接口（本项目暂未使用 addJavascriptInterface）
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
