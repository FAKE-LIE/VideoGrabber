package com.videograbber.app.i18n

import android.content.Context
import android.content.res.Configuration
import com.videograbber.app.domain.model.AppLanguage
import java.util.Locale

object AppLanguageManager {
    @Volatile
    private var currentLanguage: AppLanguage = AppLanguage.ZH_CN

    fun setCurrentLanguage(language: AppLanguage) {
        currentLanguage = language
        Locale.setDefault(language.locale)
    }

    fun currentLanguage(): AppLanguage = currentLanguage

    /**
     * Creates a configuration context for the selected in-app language. The
     * Activity calls this from attachBaseContext, so Compose and string
     * resources use the same locale.
     */
    fun applyLanguage(context: Context, language: AppLanguage): Context {
        setCurrentLanguage(language)

        val configuration = Configuration(context.resources.configuration)
        configuration.setLocale(language.locale)
        configuration.setLayoutDirection(language.locale)
        return context.createConfigurationContext(configuration)
    }

    fun localizedContext(context: Context): Context =
        applyLanguage(context, currentLanguage)
}
