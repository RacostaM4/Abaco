package com.noctuasilens.calculadora.data.preferences

import android.content.Context
import com.noctuasilens.calculadora.domain.model.AngleMode
import com.noctuasilens.calculadora.domain.model.CifraLanguage
import com.noctuasilens.calculadora.domain.model.CifraSettings
import com.noctuasilens.core.design.NoctuaThemeMode
import com.noctuasilens.core.design.designsystem.NoctuaPersonality

class CifraSettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): CifraSettings {
        val themeRaw = prefs.getString(KEY_THEME, NoctuaThemeMode.DARK.name)
        val theme = NoctuaThemeMode.entries.firstOrNull { it.name == themeRaw } ?: NoctuaThemeMode.DARK
        val personality = NoctuaPersonality.fromStorageValue(prefs.getString(KEY_PERSONALITY, null))
        val langRaw = prefs.getString(KEY_LANGUAGE, CifraLanguage.ES.name)
        val language = CifraLanguage.entries.firstOrNull { it.name == langRaw } ?: CifraLanguage.ES
        val angleRaw = prefs.getString(KEY_ANGLE_MODE, AngleMode.DEG.name)
        val angleMode = AngleMode.entries.firstOrNull { it.name == angleRaw } ?: AngleMode.DEG

        return CifraSettings(
            themeMode = theme,
            personality = personality,
            language = language,
            historyEnabled = prefs.getBoolean(KEY_HISTORY_ENABLED, true),
            flagSecureEnabled = prefs.getBoolean(KEY_FLAG_SECURE, true),
            angleMode = angleMode,
            onboardingCompleted = prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false),
            scientificExpanded = prefs.getBoolean(KEY_SCIENTIFIC_EXPANDED, false)
        )
    }

    fun save(settings: CifraSettings) {
        prefs.edit()
            .putString(KEY_THEME, settings.themeMode.name)
            .putString(KEY_PERSONALITY, settings.personality.name)
            .putString(KEY_LANGUAGE, settings.language.name)
            .putBoolean(KEY_HISTORY_ENABLED, settings.historyEnabled)
            .putBoolean(KEY_FLAG_SECURE, settings.flagSecureEnabled)
            .putString(KEY_ANGLE_MODE, settings.angleMode.name)
            .putBoolean(KEY_ONBOARDING_COMPLETED, settings.onboardingCompleted)
            .putBoolean(KEY_SCIENTIFIC_EXPANDED, settings.scientificExpanded)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "cifra_settings"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_PERSONALITY = "personality"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_HISTORY_ENABLED = "history_enabled"
        private const val KEY_FLAG_SECURE = "flag_secure"
        private const val KEY_ANGLE_MODE = "angle_mode"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        private const val KEY_SCIENTIFIC_EXPANDED = "scientific_expanded"
    }
}
