package com.tdvorak.nothingmodes.strings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class AppLocalesTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    @Config(sdk = [32], qualifiers = "en")
    fun legacyPickerChangesResourcesAndResetsToSystem() {
        val systemLocale = context.resources.configuration.locales[0]
        for ((language, label) in listOf(
            AppLocale.GERMAN to "Sprache",
            AppLocale.FRENCH to "Langue",
            AppLocale.SYSTEM to "Language",
        )) {
            AppLocales.set(context, language)
            assertEquals(language, AppLocales.current(context))
            val localized = AppLocales.wrapContext(context)
            assertEquals(label, localized.getString(R.string.settings_language))
            assertEquals(localized.resources.configuration.locales[0], Locale.getDefault())
        }
        assertEquals(systemLocale, Locale.getDefault())
    }

    @Test
    @Config(sdk = [34])
    fun frameworkPickerRoundTripsEachChoiceAndReset() {
        for (language in AppLocale.selectable + AppLocale.SYSTEM) {
            AppLocales.set(context, language)
            assertEquals(language, AppLocales.current(context))
        }
        assertEquals(AppLocale.FRENCH, AppLocale.fromTag("fr-CA"))
        assertEquals(AppLocale.GERMAN, AppLocale.fromTag("de_AT"))
        assertEquals(AppLocale.SYSTEM, AppLocale.fromTag("unknown"))
    }
}
