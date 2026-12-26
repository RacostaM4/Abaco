package com.noctuasilens.calculadora.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import com.noctuasilens.calculadora.domain.MathErrorType
import com.noctuasilens.calculadora.domain.model.CifraLanguage

val LocalCifraLanguage = staticCompositionLocalOf { CifraLanguage.ES }

@Composable
fun ctr(es: String, en: String): String =
    if (LocalCifraLanguage.current == CifraLanguage.EN) en else es

fun mathErrorLabel(error: MathErrorType, language: CifraLanguage): String = when (language) {
    CifraLanguage.ES -> when (error) {
        MathErrorType.DIVISION_BY_ZERO -> "No se puede dividir entre cero"
        MathErrorType.INVALID_EXPRESSION -> "Expresión no válida"
        MathErrorType.DOMAIN_ERROR -> "Error de dominio"
        MathErrorType.OVERFLOW -> "Número fuera de rango"
    }
    CifraLanguage.EN -> when (error) {
        MathErrorType.DIVISION_BY_ZERO -> "Cannot divide by zero"
        MathErrorType.INVALID_EXPRESSION -> "Invalid expression"
        MathErrorType.DOMAIN_ERROR -> "Domain error"
        MathErrorType.OVERFLOW -> "Number out of range"
    }
}
