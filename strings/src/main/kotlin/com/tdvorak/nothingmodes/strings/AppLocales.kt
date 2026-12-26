package com.tdvorak.nothingmodes.strings

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/**
 * Supported app locales. Adding a new language takes three edits:
 * 1. Create strings/src/main/res/values-<tag>/strings.xml
 * 2. Add an entry here
 * 3. Add the tag to localeFilters in app/build.gradle.kts
 */
enum class AppLocale(
    val tag: String,
    val nativeName: String,
    val englishName: String,
) {
    SYSTEM("", "", "System default"),
    ENGLISH("en", "English", "English"),
    SPANISH("es", "Español", "Spanish"),
    HINDI("hi", "हिन्दी", "Hindi"),
    CZECH("cs", "Čeština", "Czech"),
    GERMAN("de", "Deutsch", "German"),
    FRENCH("fr", "Français", "French"),
    ;

    companion object {
        val selectable: List<AppLocale> = entries.toList()

        fun fromTag(rawTag: String?): AppLocale {
            val tag = rawTag?.trim().orEmpty()
            if (tag.isEmpty()) return SYSTEM
            entries.firstOrNull { it.tag.equals(tag, ignoreCase = true) }?.let { return it }
            val primary = tag.substringBefore('-').substringBefore('_')
            return entries.firstOrNull {
                it.tag.isNotEmpty() && it.tag.substringBefore('-').equals(primary, ignoreCase = true)
            } ?: SYSTEM
        }
    }
}

/**
 * Per-app language helper shared by all Android modules.
 * - API 33+: delegates to system [LocaleManager] so System Settings and the in-app picker stay synced.
 * - API 28-32: persists the tag in SharedPreferences and applies it through [wrapContext] + recreate().
 */
object AppLocales {
    private const val PREFS_NAME = "nothing_modes_prefs"
    private const val KEY_LOCALE_TAG = "app_locale_tag"

    fun current(context: Context): AppLocale {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val manager = context.getSystemService(LocaleManager::class.java)
            val appLocales = manager?.applicationLocales
            if (appLocales == null || appLocales.isEmpty) return AppLocale.SYSTEM
            return AppLocale.fromTag(appLocales[0]?.toLanguageTag())
        }
        val tag = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_LOCALE_TAG, "")
        return AppLocale.fromTag(tag)
    }

    fun set(
        context: Context,
        locale: AppLocale,
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            prefs.edit().putString(KEY_LOCALE_TAG, locale.tag).apply()
            val manager = context.getSystemService(LocaleManager::class.java)
            val target =
                if (locale == AppLocale.SYSTEM) {
                    LocaleList.getEmptyLocaleList()
                } else {
                    LocaleList.forLanguageTags(locale.tag)
                }
            manager?.applicationLocales = target
        } else {
            prefs.edit().putString(KEY_LOCALE_TAG, locale.tag).commit()
            if (context is Activity) {
                context.recreate()
            }
        }
    }

    fun wrapContext(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
        val tag = base.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_LOCALE_TAG, "").orEmpty()
        if (tag.isBlank()) {
            // Reset formatters too when returning from an explicit app language.
            Locale.setDefault(base.resources.configuration.locales[0])
            return base
        }
        return applyLocaleToContext(base, tag)
    }

    /** Applies a specific BCP-47 tag to [base] (also used by unit tests). */
    fun applyLocaleToContext(
        base: Context,
        tag: String,
    ): Context {
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }

    fun displayLabel(
        context: Context,
        locale: AppLocale,
    ): String =
        if (locale == AppLocale.SYSTEM) {
            context.getString(R.string.language_system_default)
        } else {
            locale.nativeName
        }
}
