package com.noctuasilens.calculadora.domain.model

import com.noctuasilens.core.design.NoctuaThemeMode
import com.noctuasilens.core.design.designsystem.NoctuaPersonality
import kotlinx.serialization.Serializable

@Serializable
data class HistoryEntry(
    val id: String,
    val expression: String,
    val result: String,
    val timestampMs: Long,
    val label: String = ""
)

@Serializable
enum class AbacoMode {
    BASIC,
    SCIENTIFIC,
    PROGRAMMER,
    CONVERTER_FINANCE,
    GRAPH
}

@Serializable
enum class AngleMode {
    DEG,
    RAD
}

@Serializable
enum class CifraLanguage {
    ES,
    EN
}

data class CifraSettings(
    val themeMode: NoctuaThemeMode = NoctuaThemeMode.DARK,
    val personality: NoctuaPersonality = NoctuaPersonality.CLASSIC,
    val language: CifraLanguage = CifraLanguage.ES,
    val historyEnabled: Boolean = true,
    val flagSecureEnabled: Boolean = true,
    val angleMode: AngleMode = AngleMode.DEG,
    val onboardingCompleted: Boolean = false,
    val scientificExpanded: Boolean = false
)
