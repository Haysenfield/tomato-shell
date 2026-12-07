package com.minis.tomatoshell.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minis.tomatoshell.data.AppPrefs

/** 主题色种子。名称会显示在设置页的色板里。 */
enum class Seed(val label: String, val color: Color) {
    Tomato("番茄红", Color(0xFFE5484D)),
    Persimmon("柿子橙", Color(0xFFF06A2C)),
    Matcha("抹茶绿", Color(0xFF2E7D5B)),
    Indigo("靛青", Color(0xFF4F5BD5)),
    Grape("葡萄紫", Color(0xFF8E4EC6)),
    Graphite("石墨灰", Color(0xFF4B4B55)),
}

private val White = Color(0xFFFFFFFF)
private val Ink = Color(0xFF141216)

/**
 * 用种子色手工推一套 MD3 色板。
 * 不做完整 HCT 量化，只保留 MD3 的层级关系（容器 / on 容器 / surface 分层），
 * 保证 40 多个 token 里真正被用到的那些都有合理对比度。
 */
private fun schemeFrom(seed: Color, dark: Boolean): ColorScheme {
    fun toward(color: Color, amount: Float) = lerp(seed, color, amount)

    return if (!dark) {
        val surfaceBase = toward(Color(0xFFFFFBF9), 0.955f)
        lightColorScheme(
            primary = toward(Ink, 0.16f),
            onPrimary = White,
            primaryContainer = toward(White, 0.84f),
            onPrimaryContainer = toward(Ink, 0.72f),
            inversePrimary = toward(White, 0.55f),
            secondary = toward(Color(0xFF6C6670), 0.62f),
            onSecondary = White,
            secondaryContainer = toward(Color(0xFFF3E7EC), 0.62f),
            onSecondaryContainer = toward(Ink, 0.72f),
            tertiary = toward(Color(0xFF2E7D5B), 0.62f),
            onTertiary = White,
            tertiaryContainer = toward(Color(0xFFDDF3E7), 0.7f),
            onTertiaryContainer = Color(0xFF0B3B26),
            background = surfaceBase,
            onBackground = Color(0xFF1B1A1B),
            surface = surfaceBase,
            onSurface = Color(0xFF1B1A1B),
            surfaceVariant = toward(Color(0xFFF0E4E3), 0.55f),
            onSurfaceVariant = Color(0xFF4C4546),
            surfaceTint = toward(Ink, 0.16f),
            inverseSurface = Color(0xFF322F30),
            inverseOnSurface = Color(0xFFF6EFED),
            outline = Color(0xFF84797A),
            outlineVariant = toward(Color(0xFFE0D3D2), 0.5f),
            surfaceBright = toward(White, 0.985f),
            surfaceDim = toward(Color(0xFFE7DAD8), 0.85f),
            surfaceContainerLowest = White,
            surfaceContainerLow = toward(Color(0xFFFDF6F4), 0.97f),
            surfaceContainer = toward(Color(0xFFF8EFED), 0.945f),
            surfaceContainerHigh = toward(Color(0xFFF2E8E6), 0.92f),
            surfaceContainerHighest = toward(Color(0xFFECE1DF), 0.89f),
            error = Color(0xFFBA1A1A),
            onError = White,
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002),
        )
    } else {
        darkColorScheme(
            primary = toward(White, 0.62f),
            onPrimary = toward(Ink, 0.68f),
            primaryContainer = toward(Ink, 0.52f),
            onPrimaryContainer = toward(White, 0.88f),
            inversePrimary = toward(Ink, 0.24f),
            secondary = toward(White, 0.5f),
            onSecondary = toward(Ink, 0.7f),
            secondaryContainer = toward(Color(0xFF3B3134), 0.55f),
            onSecondaryContainer = toward(White, 0.82f),
            tertiary = toward(Color(0xFF8CD8B4), 0.75f),
            onTertiary = Color(0xFF06281A),
            tertiaryContainer = Color(0xFF1E4B37),
            onTertiaryContainer = Color(0xFFAEEBCF),
            background = toward(Color(0xFF141112), 0.94f),
            onBackground = Color(0xFFECE0DE),
            surface = toward(Color(0xFF141112), 0.94f),
            onSurface = Color(0xFFECE0DE),
            surfaceVariant = toward(Color(0xFF3A3132), 0.7f),
            onSurfaceVariant = Color(0xFFD2C3C3),
            surfaceTint = toward(White, 0.62f),
            inverseSurface = Color(0xFFECE0DE),
            inverseOnSurface = Color(0xFF322F30),
            outline = Color(0xFF9A8D8D),
            outlineVariant = toward(Color(0xFF4C4343), 0.65f),
            surfaceBright = toward(Color(0xFF3B3435), 0.6f),
            surfaceDim = toward(Color(0xFF100D0E), 0.9f),
            surfaceContainerLowest = Color(0xFF0C090A),
            surfaceContainerLow = toward(Color(0xFF1A1516), 0.9f),
            surfaceContainer = toward(Color(0xFF1F191A), 0.88f),
            surfaceContainerHigh = toward(Color(0xFF2A2324), 0.82f),
            surfaceContainerHighest = toward(Color(0xFF352D2E), 0.75f),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6),
        )
    }
}

/** 墨水屏：纯黑白，无彩色，保留层级。 */
private fun eInkScheme(dark: Boolean): ColorScheme =
    if (dark) {
        darkColorScheme(
            primary = Color(0xFFEDEDED),
            onPrimary = Color(0xFF111111),
            primaryContainer = Color(0xFF2C2C2C),
            onPrimaryContainer = Color(0xFFF5F5F5),
            secondary = Color(0xFFCFCFCF),
            onSecondary = Color(0xFF1A1A1A),
            secondaryContainer = Color(0xFF333333),
            onSecondaryContainer = Color(0xFFEAEAEA),
            tertiary = Color(0xFFDDDDDD),
            onTertiary = Color(0xFF161616),
            tertiaryContainer = Color(0xFF303030),
            onTertiaryContainer = Color(0xFFECECEC),
            background = Color(0xFF0B0B0B),
            onBackground = Color(0xFFE8E8E8),
            surface = Color(0xFF0B0B0B),
            onSurface = Color(0xFFE8E8E8),
            surfaceVariant = Color(0xFF2A2A2A),
            onSurfaceVariant = Color(0xFFC8C8C8),
            outline = Color(0xFF8A8A8A),
            outlineVariant = Color(0xFF3A3A3A),
            surfaceContainerLowest = Color(0xFF050505),
            surfaceContainerLow = Color(0xFF141414),
            surfaceContainer = Color(0xFF1A1A1A),
            surfaceContainerHigh = Color(0xFF242424),
            surfaceContainerHighest = Color(0xFF2E2E2E),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF141414),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFE2E2E2),
            onPrimaryContainer = Color(0xFF101010),
            secondary = Color(0xFF4A4A4A),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFEDEDED),
            onSecondaryContainer = Color(0xFF131313),
            tertiary = Color(0xFF3A3A3A),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFE9E9E9),
            onTertiaryContainer = Color(0xFF111111),
            background = Color(0xFFFAFAFA),
            onBackground = Color(0xFF141414),
            surface = Color(0xFFFAFAFA),
            onSurface = Color(0xFF141414),
            surfaceVariant = Color(0xFFE7E7E7),
            onSurfaceVariant = Color(0xFF444444),
            outline = Color(0xFF7A7A7A),
            outlineVariant = Color(0xFFD5D5D5),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF4F4F4),
            surfaceContainer = Color(0xFFEFEFEF),
            surfaceContainerHigh = Color(0xFFE9E9E9),
            surfaceContainerHighest = Color(0xFFE2E2E2),
        )
    }

private val AppShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(26.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(34.dp),
)

private val AppTypography = Typography().let { base ->
    base.copy(
        displaySmall = base.displaySmall.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.75).sp,
        ),
        headlineLarge = base.headlineLarge.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.5).sp,
        ),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.Medium),
    )
}

@Composable
fun TomatoTheme(prefs: AppPrefs, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val dark = when (prefs.themeMode) {
        AppPrefs.THEME_LIGHT -> false
        AppPrefs.THEME_DARK -> true
        else -> systemDark
    }

    val seed = Seed.entries.getOrElse(prefs.seed) { Seed.Tomato }

    val scheme = when {
        prefs.eInk -> eInkScheme(dark)
        prefs.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        else -> schemeFrom(seed.color, dark)
    }

    MaterialExpressiveTheme(
        colorScheme = scheme,
        motionScheme = if (prefs.expressiveMotion) MotionScheme.expressive() else MotionScheme.standard(),
        shapes = AppShapes,
        typography = AppTypography,
        content = content,
    )
}

/** 供少量非 Composable 场景取色（如 WebView 背景）。 */
@Composable
fun appBackground(): Color = MaterialTheme.colorScheme.background
