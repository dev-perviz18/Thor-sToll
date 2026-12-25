package com.thorstoll.app.model

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

enum class ThemeMode { Dark, Light, Custom }

enum class Accent(val color: Color) {
    Gold(Color(0xFFE4C27A)),
    Ice(Color(0xFF7EE7FF)),
    Violet(Color(0xFFC9B6FF)),
    Emerald(Color(0xFF7DECB8)),
    Rose(Color(0xFFFFB3C7)),
}

class AppModel(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("thorstoll", Context.MODE_PRIVATE)

    var lang by mutableStateOf(sp.getString(KEY_LANG, "az") ?: "az")
        private set
    var lite by mutableStateOf(sp.getBoolean(KEY_LITE, false))
        private set
    var theme by mutableStateOf(parseTheme(sp.getString(KEY_THEME, null)))
        private set
    var accent by mutableStateOf(parseAccent(sp.getString(KEY_ACCENT, null)))
        private set

    @JvmName("updateLang")
    fun setLang(value: String) {
        lang = value
        sp.edit().putString(KEY_LANG, value).apply()
    }

    @JvmName("updateLite")
    fun setLite(value: Boolean) {
        lite = value
        sp.edit().putBoolean(KEY_LITE, value).apply()
    }

    @JvmName("updateTheme")
    fun setTheme(value: ThemeMode) {
        theme = value
        sp.edit().putString(KEY_THEME, value.name).apply()
    }

    @JvmName("updateAccent")
    fun setAccent(value: Accent) {
        accent = value
        sp.edit().putString(KEY_ACCENT, value.name).apply()
    }

    private companion object {
        const val KEY_LANG = "lang"
        const val KEY_LITE = "lite"
        const val KEY_THEME = "theme"
        const val KEY_ACCENT = "accent"

        fun parseTheme(raw: String?): ThemeMode =
            ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.Dark

        fun parseAccent(raw: String?): Accent =
            Accent.entries.firstOrNull { it.name == raw } ?: Accent.Gold
    }
}
