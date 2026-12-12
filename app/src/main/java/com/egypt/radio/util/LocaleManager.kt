package com.egypt.radio.util

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * App-level language override.
 *
 * Wraps the *activity* context in `attachBaseContext` so the whole process uses
 * the chosen locale. This replaces the old, deprecated
 * `resources.updateConfiguration(...) + recreate()` approach, which leaked
 * configuration changes into the rest of the system.
 */
object LocaleManager {

    fun wrap(base: Context, languageCode: String): Context {
        val locale = if (languageCode == "ar") Locale.forLanguageTag("ar-EG") else Locale.ENGLISH
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        return base.createConfigurationContext(config)
    }
}
