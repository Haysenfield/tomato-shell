# 番茄壳 · TomatoShell

一个**完整使用 Material 3 Expressive** 的番茄小说 Android 客户端。Compose 负责全部界面，`fanqienovel.com` 负责内容渲染。

> **为什么不是原生解析器**：番茄没有公开阅读 API，正文带字体混淆加密，第三方解析器既脆弱又踩版权红线。
> 这个项目换了个思路——把网页当成渲染引擎，把「壳」做成一个真正按 MD3E 设计的应用：
> 书架、索引、沉浸阅读、阅读计时、主题、墨水屏全部是原生 Compose，内容始终由官方页面自己渲染。

---

## 现状调研（2026-12）

| 项目 | 语言 | UI | 结论 |
|---|---|---|---|
| `bidabrain/Tomato-Novel` | Java | Material Components **1.9** + XML | 唯一完整第三方阅读器，连 MD3 都不是 |
| `limao996/TomatoDownloader-App` | Kotlin | Compose Multiplatform | 下载器，不是阅读器 |
| `Dlmily/Tomato-Novel-Downloader-Lite` | Java | 无 UI | 下载工具 |
| 其余 | Python / JS / LSPosed | — | 爬虫、模块、网页版 |

**没有任何开源项目使用完整 MD3E 的番茄小说客户端**，所以从零写了这个。

---

## 功能

- **书城**：原生 MD3E 精选页——本周推荐 / 编辑推荐 / 最近更新，数据取自首页 SSR，封面直连；右上角可切到网页版书城
- **搜索**：胶囊搜索框 + 热门词，结果页内嵌 WebView，点进去就是书页
- **书架**：浏览过的书自动入库；封面用主题色渐变生成，长按移除；显示最近章节与累计阅读时长
- **账号与同步**：内嵌番茄自己的书架页，登录后一键把网页书架导入本地（不碰账号接口、不存密码）
- **沉浸阅读**：进入 `/reader/` 章节页自动全屏——隐藏系统栏与底栏，贴底操作栏提供目录 / 书架 / 夜间 / 墨水屏 / 设置 / 收起
- **原生目录**：从书页 SSR 的 `chapterList` 解析全本目录，按卷分组，点章直接跳
- **阅读计时**：只在章节页计时，切走或退出时结算到对应书籍
- **主题**：MaterialExpressiveTheme + 6 套种子色 / 动态取色；主题与网页夜间都用「图标 + 文字」的胶囊分段切换
- **墨水屏模式**：全局黑白配色 + 网页灰度滤镜
- **净化阅读**：只干掉固定在底部、文案像「打开 APP / 立即下载」的推广条，不动站点自己的目录菜单
- **深链**：`https://fanqienovel.com/...` 链接可直接由本应用打开；也可在应用内手动粘贴链接或书籍 ID
- **数据自主**：书架只存本地 SharedPreferences，无统计、无内置接口

---

## MD3E 使用清单

| 组件 | 位置 |
|---|---|
| `MaterialExpressiveTheme` + `MotionScheme.expressive()` | `ui/theme/Theme.kt` |
| `LargeFlexibleTopAppBar` / `MediumFlexibleTopAppBar`（含 subtitle） | 书架 / 设置 / 书城 |
| `ShortNavigationBar` + `ShortNavigationBarItem`（MD3E 短导航栏） | `ui/App.kt` |
| `FloatingActionButtonMenu` + `FloatingActionButtonMenuItem` | 书架悬浮菜单 |
| `HorizontalFloatingToolbar` | 沉浸阅读工具栏 |
| `LinearWavyProgressIndicator` | 网页加载进度 |
| `Switch` + `thumbContent` 图标、`SegmentedPills` 胶囊分段 | 设置 / 阅读设置 |
| 表达性形状（34dp 圆角、封面四种切角） | 全局 `Shapes` |
| 表达性排版（负字距大标题、Semibold 层级） | 全局 `Typography` |
| 形状/颜色弹簧动画（`MotionScheme` 规范） | FAB 形变、胶囊选中、面板过渡 |

---

## 构建

要求：JDK 17、Android SDK 37（compileSdk 37 / minSdk 26）。

```bash
./gradlew :app:assembleDebug
# 产物 app/build/outputs/apk/debug/app-debug.apk
```

用 Android Studio 打开根目录直接运行也可以。Gradle 9.3.1 + AGP 9.1.0 + Kotlin 2.3.21 + Compose BOM 2026.12.00（material3 1.5.0），compileSdk 37。

> AGP 9 默认启用内置 Kotlin 与新 DSL，本项目仍在 `gradle.properties` 里用
> `android.builtInKotlin=false` / `android.newDsl=false` 保持原有 `kotlin-android` 插件与 DSL。

### 云端编译（GitHub Actions）

仓库自带 `.github/workflows/build.yml`：push 到 `main` 或手动 `Run workflow` 会编译并上传 artifact；
**push `v*` tag 会额外创建 Release 并附上 APK**（公开可下载，不需要登录）。

```bash
git tag v1.0.1 && git push origin v1.0.1
```

> 当前状态：`v1.0.0` 已通过 CI 编译，产物见 [Releases](https://github.com/Haysenfield/tomato-shell/releases)。
> 尚未在真机上做过交互验证。

---

## 代码结构

```
app/src/main/java/com/minis/tomatoshell/
├── MainActivity.kt          // edge-to-edge、深链、Application
├── data/
│   ├── AppPrefs.kt          // 设置项（Compose 可观察 + SharedPreferences）
│   ├── Book.kt              // 书架模型
│   └── ShelfStore.kt        // 书架 JSON 持久化
├── web/
│   └── WebSession.kt        // WebView 配置、UA、Cookie、URL 规则、注入样式
└── ui/
    ├── App.kt               // 主导航、返回键、沉浸状态、计时结算
    ├── ReaderOverlay.kt     // 阅读浮层 + 阅读设置面板
    ├── components/          // WebView 容器、手绘番茄、通用行/分段控件
    ├── screens/             // 书架 / 书城 / 搜索 / 设置
    └── theme/Theme.kt       // MD3E 主题、色板、排版、形状
```

### 几个实现要点

1. **WebView 不随页面销毁**：`WebSession` 持有 WebView，Compose 只负责挂载/摘除，切换标签不重新加载、不丢滚动位置。
2. **干净 UA**：刻意去掉 `; wv`，站点会按普通移动端 Chrome 渲染，避免 WebView 降级页。
3. **Cookie 三方放行**：`setAcceptThirdPartyCookies(true)`，登录态与站点统计脚本正常工作。
4. **沉浸靠 URL 驱动**：`/reader/{id}` 出现即进入阅读态，`doUpdateVisitedHistory` 能捕获 SPA 的前端路由跳转。
5. **书名来自页面状态**：书页的 `window.__INITIAL_STATE__.page.bookName` 是干净书名（页面标题会带「完整版在线免费阅读」这类后缀）；章节页则用 `document.title` 拆出章节名。

---

## 已知限制

- 网页改版会直接影响可用性（尤其「净化」规则与 `/page/`、`/reader/` 路由）
- 无法离线缓存、无法导出 TXT/EPUB——这是「壳」的代价
- 网页自身的广告与登录限制不受本应用控制
- 深链进入章节页时，若此前没打开过该书详情页，书架无法得知书籍 ID（网页 URL 只含章节 ID）

## 合规

本项目不包含、不解析、不缓存任何番茄小说正文，不绕过任何登录或付费限制，不内置任何私有接口。
它只是一个浏览器外壳。请支持正版，内容版权归原作者与平台所有。
