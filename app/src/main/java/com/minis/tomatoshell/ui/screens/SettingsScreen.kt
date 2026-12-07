package com.minis.tomatoshell.ui.screens

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.material.icons.rounded.Web
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.minis.tomatoshell.BuildConfig
import com.minis.tomatoshell.data.AppPrefs
import com.minis.tomatoshell.ui.components.SectionCard
import com.minis.tomatoshell.ui.components.SectionTitle
import com.minis.tomatoshell.ui.components.SegmentedPills
import com.minis.tomatoshell.ui.components.SwitchRow
import com.minis.tomatoshell.ui.components.TomatoMark
import com.minis.tomatoshell.ui.theme.Seed

private enum class WebNight(val value: Int, val label: String) {
    Follow(-1, "跟随应用"),
    AlwaysLight(0, "始终浅色"),
    AlwaysDark(1, "始终深色"),
}

private enum class ThemeModeOpt(val value: Int, val label: String) {
    System(AppPrefs.THEME_SYSTEM, "跟随系统"),
    Light(AppPrefs.THEME_LIGHT, "浅色"),
    Dark(AppPrefs.THEME_DARK, "深色"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    prefs: AppPrefs,
    onClearWebData: () -> Unit,
    onOpenAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmClear by remember { mutableStateOf(false) }
    val background = MaterialTheme.colorScheme.background

    Scaffold(
        modifier = modifier,
        containerColor = background,
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text("设置") },
                subtitle = { Text("按你的习惯读") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp),
        ) {
            item(key = "appearance") {
                SectionTitle("外观")
                SectionCard {
                    Column(modifier = Modifier.padding(10.dp)) {
                        SegmentedPills(
                            options = ThemeModeOpt.entries.toList(),
                            selected = ThemeModeOpt.entries.firstOrNull { it.value == prefs.themeMode }
                                ?: ThemeModeOpt.System,
                            label = { it.label },
                            onSelect = { prefs.updateThemeMode(it.value) },
                            icon = { option ->
                                when (option) {
                                    ThemeModeOpt.System -> Icons.Rounded.BrightnessAuto
                                    ThemeModeOpt.Light -> Icons.Rounded.LightMode
                                    ThemeModeOpt.Dark -> Icons.Rounded.DarkMode
                                }
                            },
                        )
                        Spacer(Modifier.height(6.dp))
                        SwitchRow(
                            icon = Icons.Rounded.Palette,
                            title = "动态取色",
                            subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                "跟随系统壁纸生成整套配色"
                            } else {
                                "需要 Android 12 及以上"
                            },
                            checked = prefs.dynamicColor,
                            onCheckedChange = prefs::updateDynamicColor,
                            enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                        )
                    }
                }
            }

            if (!prefs.dynamicColor) {
                item(key = "seeds") {
                    SectionTitle("主题色")
                    SectionCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Seed.entries.forEachIndexed { index, seed ->
                                val selected = prefs.seed == index
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(seed.color)
                                        .then(
                                            if (selected) {
                                                Modifier.border(
                                                    3.dp,
                                                    MaterialTheme.colorScheme.onSurface,
                                                    CircleShape,
                                                )
                                            } else {
                                                Modifier.border(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.outlineVariant,
                                                    CircleShape,
                                                )
                                            },
                                        )
                                        .clickable { prefs.updateSeed(index) },
                                )
                            }
                        }
                    }
                }
            }

            item(key = "motion") {
                SectionTitle("动效")
                SectionCard {
                    SwitchRow(
                        icon = Icons.Rounded.Speed,
                        title = "强调动效",
                        subtitle = "更活泼的弹簧、形状与颜色过渡",
                        checked = prefs.expressiveMotion,
                        onCheckedChange = prefs::updateExpressiveMotion,
                    )
                }
            }

            item(key = "reading") {
                SectionTitle("阅读")
                SectionCard {
                    Column {
                        SwitchRow(
                            icon = Icons.Rounded.InvertColors,
                            title = "墨水屏模式",
                            subtitle = "全局黑白配色，关闭彩色与渐变",
                            checked = prefs.eInk,
                            onCheckedChange = prefs::updateEInk,
                        )
                        SwitchRow(
                            icon = Icons.Rounded.DarkMode,
                            title = "阅读页净化",
                            subtitle = "隐藏网页里的「打开 APP」推广条",
                            checked = prefs.purify,
                            onCheckedChange = prefs::updatePurify,
                        )
                        SwitchRow(
                            icon = Icons.Rounded.StayCurrentPortrait,
                            title = "阅读时常亮",
                            subtitle = "进入章节页后屏幕不自动熄灭",
                            checked = prefs.keepScreenOn,
                            onCheckedChange = prefs::updateKeepScreenOn,
                        )
                    }
                }
            }

            item(key = "web") {
                SectionTitle("网页")
                SectionCard {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "网页夜间",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
                        )
                        SegmentedPills(
                            options = WebNight.entries.toList(),
                            selected = WebNight.entries.firstOrNull { it.value == prefs.webDarkOverride }
                                ?: WebNight.Follow,
                            label = { it.label },
                            onSelect = { prefs.updateWebDarkOverride(it.value) },
                            icon = { option ->
                                when (option) {
                                    WebNight.Follow -> Icons.Rounded.BrightnessAuto
                                    WebNight.AlwaysLight -> Icons.Rounded.LightMode
                                    WebNight.AlwaysDark -> Icons.Rounded.DarkMode
                                }
                            },
                        )
                        Spacer(Modifier.height(4.dp))
                        SwitchRow(
                            icon = Icons.Rounded.Web,
                            title = "清除网页数据",
                            subtitle = "退出登录、清空缓存，书架记录保留",
                            checked = false,
                            onCheckedChange = { confirmClear = true },
                        )
                    }
                }
            }

            item(key = "account") {
                SectionTitle("账号")
                SectionCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(onClick = onOpenAccount)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(42.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(21.dp),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                        Spacer(Modifier.size(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("登录 / 书架同步", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "用番茄账号登录，把网页书架导入本地",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                        )
                    }
                }
            }

            item(key = "about") {
                SectionTitle("关于")
                SectionCard {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TomatoMark(modifier = Modifier.size(58.dp))
                            Spacer(Modifier.size(16.dp))
                            Column {
                                Text(
                                    text = "番茄壳",
                                    style = MaterialTheme.typography.titleLarge,
                                )
                                Text(
                                    text = "v${BuildConfig.VERSION_NAME} · Material 3 Expressive",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "一个外壳，不是爬虫：所有内容都由 fanqienovel.com 自己渲染，" +
                                "应用只负责导航、书架和阅读体验。请支持正版。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item(key = "footer") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.Info,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.outline,
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = "不收集任何数据，不内置任何接口",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("清除网页数据？") },
            text = { Text("会清掉 Cookie、缓存和站点存储，需要重新登录番茄账号。书架里的书不会丢。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClear = false
                        onClearWebData()
                    },
                ) { Text("清除") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("取消") }
            },
        )
    }
}
