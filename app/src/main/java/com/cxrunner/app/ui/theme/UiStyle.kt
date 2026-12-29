package com.cxrunner.app.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf

/** 界面风格：Miuix（澎湃/HyperOS 风）或 Material 3 */
enum class UiStyle(val label: String) {
    MIUIX("Miuix"),
    MATERIAL("Material");

    companion object {
        fun fromName(name: String?): UiStyle =
            entries.firstOrNull { it.name == name } ?: MIUIX
    }
}

val LocalUiStyle = staticCompositionLocalOf { UiStyle.MIUIX }
