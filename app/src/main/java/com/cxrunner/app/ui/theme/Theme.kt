package com.cxrunner.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

/** 主题模式：黑色 / 白色 / 跟随系统（默认白色） */
enum class ThemeMode(val label: String) {
    BLACK("黑色"),
    WHITE("白色"),
    SYSTEM("跟随系统");

    companion object {
        fun fromName(name: String?): ThemeMode =
            entries.firstOrNull { it.name == name } ?: WHITE
    }
}

private val MiuixDarkScheme = darkColorScheme(
    primary = Color(0xFF4D9FFF),
    onPrimary = Color(0xFF001B3D),
    primaryContainer = Color(0xFF0B2F5C),
    onPrimaryContainer = Color(0xFFD6E7FF),
    secondary = Color(0xFF9A9A9A),
    onSecondary = Color(0xFF1C1C1E),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF2F2F2),
    surface = Color(0xFF1C1C1E),
    onSurface = Color(0xFFF2F2F2),
    surfaceVariant = Color(0xFF2C2C2E),
    onSurfaceVariant = Color(0xFF9A9A9A),
    outline = Color(0xFF3A3A3C),
    error = Color(0xFFFF5A52),
    onError = Color.White,
)

private val MiuixLightScheme = lightColorScheme(
    primary = Color(0xFF3482FF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3EEFF),
    onPrimaryContainer = Color(0xFF0D47A1),
    secondary = Color(0xFF6B6B6B),
    onSecondary = Color.White,
    background = Color(0xFFF7F7F7),
    onBackground = Color(0xFF191919),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF191919),
    surfaceVariant = Color(0xFFF0F0F0),
    onSurfaceVariant = Color(0xFF7A7A7A),
    outline = Color(0xFFE0E0E0),
    error = Color(0xFFE9483F),
    onError = Color.White,
)

private val MaterialDarkScheme = darkColorScheme(
    primary = Accent,
    onPrimary = Color(0xFF001018),
    primaryContainer = Color(0xFF12303F),
    onPrimaryContainer = Color(0xFFB6E5FF),
    secondary = Color(0xFF8B949E),
    onSecondary = Color(0xFF0D1117),
    background = TermBackground,
    onBackground = TermText,
    surface = TermSurface,
    onSurface = TermText,
    surfaceVariant = TermSurfaceAlt,
    onSurfaceVariant = TermDim,
    outline = TermBorder,
    error = Danger,
    onError = Color(0xFF2A0B0B),
)

private val MaterialLightScheme = lightColorScheme(
    primary = LightAccent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDEBFF),
    onPrimaryContainer = Color(0xFF023C77),
    secondary = Color(0xFF57606A),
    onSecondary = Color.White,
    background = LightBackground,
    onBackground = LightText,
    surface = LightSurface,
    onSurface = LightText,
    surfaceVariant = LightSurfaceAlt,
    onSurfaceVariant = LightDim,
    outline = LightBorder,
    error = LightDanger,
    onError = Color.White,
)

@Composable
fun AppTheme(
    mode: ThemeMode = ThemeMode.WHITE,
    uiStyle: UiStyle = UiStyle.MIUIX,
    content: @Composable () -> Unit
) {
    val dark = when (mode) {
        ThemeMode.BLACK -> true
        ThemeMode.WHITE -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    // 边到边显示后，状态栏 / 导航栏图标需要跟随 App 主题切换明暗，
    // 否则浅色背景上会出现「白字白底」看不见的情况。
    // 系统栏底色统一交给 enableEdgeToEdge() 管理（低版本会自动加半透明遮罩）。
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            // 浅色主题 -> 深色图标；深色主题 -> 浅色图标
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    val scheme = when (uiStyle) {
        UiStyle.MIUIX -> if (dark) MiuixDarkScheme else MiuixLightScheme
        UiStyle.MATERIAL -> if (dark) MaterialDarkScheme else MaterialLightScheme
    }
    val contentWithScheme: @Composable () -> Unit = {
        CompositionLocalProvider(LocalUiStyle provides uiStyle) {
            MaterialTheme(
                colorScheme = scheme,
                typography = Typography,
                content = content
            )
        }
    }
    if (uiStyle == UiStyle.MIUIX) {
        val miuixController = remember(mode) {
            ThemeController(
                when (mode) {
                    ThemeMode.BLACK -> ColorSchemeMode.Dark
                    ThemeMode.WHITE -> ColorSchemeMode.Light
                    ThemeMode.SYSTEM -> ColorSchemeMode.System
                }
            )
        }
        MiuixTheme(controller = miuixController) {
            contentWithScheme()
        }
    } else {
        contentWithScheme()
    }
}
