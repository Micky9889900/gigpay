package com.frostcoregames.gigpay

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

object AppLanguages {
    val ALL = listOf(
        "en" to "English",
        "pt" to "Português",
        "es" to "Español",
        "fr" to "Français",
        "de" to "Deutsch",
        "pl" to "Polski",
        "ro" to "Română",
        "ar" to "العربية"
    )

    fun apply(tag: String) {
        val locales = if (tag.isBlank()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag)
        if (AppCompatDelegate.getApplicationLocales() != locales) {
            AppCompatDelegate.setApplicationLocales(locales)
        }
    }

    fun currentLanguage(savedTag: String): String {
        if (savedTag.isNotBlank()) return savedTag
        val app = AppCompatDelegate.getApplicationLocales()
        val lang = if (!app.isEmpty) app[0]?.language else java.util.Locale.getDefault().language
        return lang ?: "en"
    }
}
