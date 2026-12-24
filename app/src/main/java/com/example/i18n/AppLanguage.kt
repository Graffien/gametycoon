package com.example.i18n

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(
    val code: String,
    val nativeName: String,
    val shortBadge: String
) {
    TR("tr", "Türkçe", "TR"),
    EN("en", "English", "EN"),
    DE("de", "Deutsch", "DE"),
    ES("es", "Español", "ES"),
    FR("fr", "Français", "FR");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: TR
    }
}

object LanguagePrefs {
    private const val PREFS_NAME = "pixelforge_language_prefs"
    private const val KEY_LANG = "selected_language_code"

    fun loadLanguage(context: Context): AppLanguage {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_LANG, null)
        return if (saved != null) AppLanguage.fromCode(saved) else AppLanguage.TR
    }

    fun saveLanguage(context: Context, language: AppLanguage) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANG, language.code)
            .apply()
    }
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.TR }
val LocalAppStrings = staticCompositionLocalOf { turkishStrings }
