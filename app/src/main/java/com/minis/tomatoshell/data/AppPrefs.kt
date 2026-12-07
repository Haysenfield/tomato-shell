package com.minis.tomatoshell.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * 全部设置项。值存 SharedPreferences，同时是 Compose 可观察状态，
 * 所以改一下开关整个界面（含主题）会立刻跟着重组。
 */
class AppPrefs(context: Context) {

    companion object {
        const val THEME_SYSTEM = 0
        const val THEME_LIGHT = 1
        const val THEME_DARK = 2

        private const val KEY_THEME = "theme_mode"
        private const val KEY_SEED = "seed"
        private const val KEY_DYNAMIC = "dynamic_color"
        private const val KEY_MOTION = "expressive_motion"
        private const val KEY_EINK = "eink"
        private const val KEY_WEB_DARK = "web_dark"
        private const val KEY_PURIFY = "purify"
        private const val KEY_KEEP_ON = "keep_screen_on"
    }

    private val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences("tomato_shell", Context.MODE_PRIVATE)

    var themeMode by mutableIntStateOf(sp.getInt(KEY_THEME, THEME_SYSTEM))
        private set

    var seed by mutableIntStateOf(sp.getInt(KEY_SEED, 0))
        private set

    var dynamicColor by mutableStateOf(sp.getBoolean(KEY_DYNAMIC, true))
        private set

    var expressiveMotion by mutableStateOf(sp.getBoolean(KEY_MOTION, true))
        private set

    var eInk by mutableStateOf(sp.getBoolean(KEY_EINK, false))
        private set

    /** 网页夜间。默认跟随应用深浅色，这里只存用户显式覆盖。 */
    var webDarkOverride by mutableIntStateOf(sp.getInt(KEY_WEB_DARK, -1))
        private set

    /** 阅读页净化：隐藏固定在底部/顶部的推广条。 */
    var purify by mutableStateOf(sp.getBoolean(KEY_PURIFY, true))
        private set

    /** 阅读时保持屏幕常亮。 */
    var keepScreenOn by mutableStateOf(sp.getBoolean(KEY_KEEP_ON, true))
        private set

    fun updateThemeMode(value: Int) {
        themeMode = value
        sp.edit().putInt(KEY_THEME, value).apply()
    }

    fun updateSeed(value: Int) {
        seed = value
        sp.edit().putInt(KEY_SEED, value).apply()
    }

    fun updateDynamicColor(value: Boolean) {
        dynamicColor = value
        sp.edit().putBoolean(KEY_DYNAMIC, value).apply()
    }

    fun updateExpressiveMotion(value: Boolean) {
        expressiveMotion = value
        sp.edit().putBoolean(KEY_MOTION, value).apply()
    }

    fun updateEInk(value: Boolean) {
        eInk = value
        sp.edit().putBoolean(KEY_EINK, value).apply()
    }

    fun updateWebDarkOverride(value: Int) {
        webDarkOverride = value
        sp.edit().putInt(KEY_WEB_DARK, value).apply()
    }

    fun updatePurify(value: Boolean) {
        purify = value
        sp.edit().putBoolean(KEY_PURIFY, value).apply()
    }

    fun updateKeepScreenOn(value: Boolean) {
        keepScreenOn = value
        sp.edit().putBoolean(KEY_KEEP_ON, value).apply()
    }
}
