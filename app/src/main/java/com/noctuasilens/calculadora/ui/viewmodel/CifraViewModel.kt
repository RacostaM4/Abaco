package com.noctuasilens.calculadora.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.noctuasilens.calculadora.data.preferences.CifraSettingsStore
import com.noctuasilens.calculadora.data.storage.EncryptedHistoryRepository
import com.noctuasilens.calculadora.domain.CifraMathEngine
import com.noctuasilens.calculadora.domain.EvalResult
import com.noctuasilens.calculadora.domain.MathErrorType
import com.noctuasilens.calculadora.domain.model.AbacoMode
import com.noctuasilens.calculadora.domain.model.AngleMode
import com.noctuasilens.calculadora.domain.model.CifraLanguage
import com.noctuasilens.calculadora.domain.model.CifraSettings
import com.noctuasilens.calculadora.domain.model.HistoryEntry
import com.noctuasilens.core.design.NoctuaThemeMode
import com.noctuasilens.core.design.designsystem.NoctuaPersonality
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class ActiveScreen {
    HOME,
    SETTINGS,
    ABOUT
}

data class CifraUiState(
    val settings: CifraSettings = CifraSettings(),
    val activeScreen: ActiveScreen = ActiveScreen.HOME,
    val activeMode: AbacoMode = AbacoMode.BASIC,
    val expression: String = "",
    val previewResult: String = "",
    val justEvaluated: Boolean = false,
    val errorType: MathErrorType? = null,
    val history: List<HistoryEntry> = emptyList(),
    val historyLoadFailed: Boolean = false,
    val isHistorySheetOpen: Boolean = false,
    val isReplayingOnboarding: Boolean = false
)

class CifraViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsStore = CifraSettingsStore(application)
    private val historyRepository = EncryptedHistoryRepository(application)

    private val _uiState = MutableStateFlow(
        CifraUiState(
            settings = settingsStore.load()
        )
    )
    val uiState: StateFlow<CifraUiState> = _uiState.asStateFlow()

    private var historyLoadJob: Job? = null

    init {
        if (_uiState.value.settings.historyEnabled) {
            loadHistoryAsync()
        }
    }

    private fun loadHistoryAsync() {
        historyLoadJob?.cancel()
        historyLoadJob = viewModelScope.launch(Dispatchers.IO) {
            historyRepository.loadHistoryResult()
                .onSuccess { loaded ->
                    _uiState.update { it.copy(history = loaded, historyLoadFailed = false) }
                }
                .onFailure {
                    _uiState.update { it.copy(history = emptyList(), historyLoadFailed = true) }
                }
        }
    }

    private fun persistSettings(updated: CifraSettings) {
        settingsStore.save(updated)
        _uiState.update { it.copy(settings = updated) }
    }

    // Navigation
    fun navigateTo(screen: ActiveScreen) {
        _uiState.update { it.copy(activeScreen = screen, isHistorySheetOpen = false) }
    }

    fun setMode(mode: AbacoMode) {
        val sci = when (mode) {
            AbacoMode.SCIENTIFIC -> true
            AbacoMode.BASIC -> false
            else -> _uiState.value.settings.scientificExpanded
        }
        if (sci != _uiState.value.settings.scientificExpanded) {
            persistSettings(_uiState.value.settings.copy(scientificExpanded = sci))
        }
        _uiState.update { it.copy(activeMode = mode) }
    }

    fun openHistorySheet() {
        _uiState.update { it.copy(isHistorySheetOpen = true) }
    }

    fun closeHistorySheet() {
        _uiState.update { it.copy(isHistorySheetOpen = false) }
    }

    // Onboarding
    fun completeOnboarding() {
        val updated = _uiState.value.settings.copy(onboardingCompleted = true)
        persistSettings(updated)
        _uiState.update { it.copy(isReplayingOnboarding = false) }
    }

    fun replayOnboarding() {
        _uiState.update { it.copy(isReplayingOnboarding = true, activeScreen = ActiveScreen.HOME) }
    }

    // Settings
    fun setThemeMode(mode: NoctuaThemeMode) {
        persistSettings(_uiState.value.settings.copy(themeMode = mode))
    }

    fun setPersonality(personality: NoctuaPersonality) {
        persistSettings(_uiState.value.settings.copy(personality = personality))
    }

    fun setLanguage(language: CifraLanguage) {
        persistSettings(_uiState.value.settings.copy(language = language))
    }

    fun setFlagSecureEnabled(enabled: Boolean) {
        persistSettings(_uiState.value.settings.copy(flagSecureEnabled = enabled))
    }

    fun setHistoryEnabled(enabled: Boolean) {
        val updated = _uiState.value.settings.copy(historyEnabled = enabled)
        persistSettings(updated)
        if (enabled) {
            loadHistoryAsync()
        } else {
            historyLoadJob?.cancel()
            historyLoadJob = null
            _uiState.update { it.copy(history = emptyList(), historyLoadFailed = false) }
        }
    }

    fun toggleScientificExpanded() {
        val next = !_uiState.value.settings.scientificExpanded
        persistSettings(_uiState.value.settings.copy(scientificExpanded = next))
        _uiState.update {
            it.copy(activeMode = if (next) AbacoMode.SCIENTIFIC else AbacoMode.BASIC)
        }
    }

    fun toggleAngleMode() {
        val next = if (_uiState.value.settings.angleMode == AngleMode.DEG) AngleMode.RAD else AngleMode.DEG
        persistSettings(_uiState.value.settings.copy(angleMode = next))
        recomputePreview(_uiState.value.expression, next)
    }

    // Calculator input
    fun appendDigit(digit: String) {
        val state = _uiState.value
        val nextExpr = if (state.justEvaluated) digit else state.expression + digit
        updateExpression(nextExpr, justEvaluated = false)
    }

    fun appendDecimal() {
        val state = _uiState.value
        val base = if (state.justEvaluated) "" else state.expression
        val lastNumberSegment = base.takeLastWhile { it.isDigit() || it == '.' }
        if (lastNumberSegment.contains('.')) return

        val nextExpr = if (lastNumberSegment.isEmpty()) {
            base + "0."
        } else {
            base + "."
        }
        updateExpression(nextExpr, justEvaluated = false)
    }

    fun appendOperator(op: String) {
        val state = _uiState.value
        val current = state.expression
        if (current.isEmpty()) {
            if (op == "−") {
                updateExpression("−", justEvaluated = false)
            }
            return
        }
        val last = current.last()
        val isOperatorChar = last in listOf('+', '−', '×', '÷', '^')
        val nextExpr = when {
            isOperatorChar -> {
                if (op == "−" && (last == '×' || last == '÷' || last == '^')) {
                    current + op
                } else {
                    current.dropLast(1) + op
                }
            }
            last == '(' && op != "−" -> current
            else -> current + op
        }
        updateExpression(nextExpr, justEvaluated = false)
    }

    fun appendPercent() {
        val state = _uiState.value
        val current = state.expression
        if (current.isEmpty()) return
        val last = current.last()
        if (last.isDigit() || last == ')' || last == 'π' || last == 'e' || last == '!') {
            updateExpression(current + "%", justEvaluated = false)
        }
    }

    fun appendSmartParenthesis() {
        val state = _uiState.value
        val base = if (state.justEvaluated) "" else state.expression
        val openCount = base.count { it == '(' }
        val closeCount = base.count { it == ')' }
        val last = base.lastOrNull()

        val shouldClose = openCount > closeCount &&
            last != null &&
            (last.isDigit() || last == ')' || last == '%' || last == '!' || last == 'π' || last == 'e')

        val nextExpr = if (shouldClose) "$base)" else "$base("
        updateExpression(nextExpr, justEvaluated = false)
    }

    fun appendFunction(fnName: String) {
        val state = _uiState.value
        val base = if (state.justEvaluated) "" else state.expression
        updateExpression("$base$fnName(", justEvaluated = false)
    }

    fun appendSymbol(symbol: String) {
        val state = _uiState.value
        val base = if (state.justEvaluated && symbol != "!") "" else state.expression
        if (symbol == "!" && (base.isEmpty() || base.last() in listOf('+', '−', '×', '÷', '^', '('))) {
            return
        }
        updateExpression(base + symbol, justEvaluated = false)
    }

    fun backspace() {
        val state = _uiState.value
        val expr = state.expression
        if (expr.isEmpty()) return

        // Delete multi-character function tokens cleanly (e.g., "sin(", "cos(", "tan(", "log(", "ln(")
        val tokensToDelete = listOf("sin(", "cos(", "tan(", "log(", "ln(")
        val matchedFn = tokensToDelete.firstOrNull { expr.endsWith(it) }
        val nextExpr = if (matchedFn != null) {
            expr.dropLast(matchedFn.length)
        } else {
            expr.dropLast(1)
        }
        updateExpression(nextExpr, justEvaluated = false)
    }

    fun clearAll() {
        _uiState.update {
            it.copy(
                expression = "",
                previewResult = "",
                justEvaluated = false,
                errorType = null
            )
        }
    }

    /**
     * Evaluates the current expression. Returns `true` on success and `false` on error
     * so the UI can trigger matching haptic feedback (`securityConfirm` vs `caution`).
     */
    fun evaluateExpression(): Boolean {
        val state = _uiState.value
        val raw = state.expression.trim()
        if (raw.isEmpty()) return true

        val result = CifraMathEngine.evaluate(
            rawExpression = raw,
            angleMode = state.settings.angleMode,
            autoCloseParens = true
        )

        return when (result) {
            is EvalResult.Success -> {
                val formatted = result.formatted
                val shouldRecord = state.settings.historyEnabled && !state.historyLoadFailed && raw != formatted
                if (shouldRecord) {
                    val entry = HistoryEntry(
                        id = UUID.randomUUID().toString(),
                        expression = raw,
                        result = formatted,
                        timestampMs = System.currentTimeMillis()
                    )
                    val updatedHistory = (listOf(entry) + state.history)
                        .take(EncryptedHistoryRepository.DEFAULT_MAX_ENTRIES)
                    _uiState.update {
                        it.copy(
                            expression = formatted,
                            previewResult = "",
                            justEvaluated = true,
                            errorType = null,
                            history = updatedHistory
                        )
                    }
                    val pendingLoad = historyLoadJob
                    viewModelScope.launch(Dispatchers.IO) {
                        pendingLoad?.join()
                        if (!historyRepository.lastLoadFailed) {
                            runCatching { historyRepository.saveHistory(updatedHistory) }
                        }
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            expression = formatted,
                            previewResult = "",
                            justEvaluated = true,
                            errorType = null
                        )
                    }
                }
                true
            }
            is EvalResult.Error -> {
                _uiState.update {
                    it.copy(
                        errorType = result.type,
                        previewResult = "",
                        justEvaluated = false
                    )
                }
                false
            }
        }
    }

    fun copyableValue(): String {
        val state = _uiState.value
        return when {
            state.previewResult.isNotEmpty() -> state.previewResult
            state.expression.isNotEmpty() && state.errorType == null -> {
                val eval = CifraMathEngine.evaluate(
                    rawExpression = state.expression,
                    angleMode = state.settings.angleMode,
                    autoCloseParens = true
                )
                if (eval is EvalResult.Success) eval.formatted else state.expression
            }
            else -> ""
        }
    }

    fun reuseHistoryEntry(entry: HistoryEntry) {
        updateExpression(entry.result, justEvaluated = false)
        _uiState.update { it.copy(isHistorySheetOpen = false) }
    }

    fun updateHistoryLabel(entryId: String, label: String) {
        val trimmed = label.trim().take(48)
        val updated = _uiState.value.history.map { entry ->
            if (entry.id == entryId) entry.copy(label = trimmed) else entry
        }
        _uiState.update { it.copy(history = updated) }
        if (_uiState.value.settings.historyEnabled && !_uiState.value.historyLoadFailed) {
            val pendingLoad = historyLoadJob
            viewModelScope.launch(Dispatchers.IO) {
                pendingLoad?.join()
                if (!historyRepository.lastLoadFailed) {
                    runCatching { historyRepository.saveHistory(updated) }
                }
            }
        }
    }

    fun clearHistory() {
        historyLoadJob?.cancel()
        historyLoadJob = null
        _uiState.update { it.copy(history = emptyList(), historyLoadFailed = false) }
        viewModelScope.launch(Dispatchers.IO) {
            historyRepository.wipeAll()
        }
    }

    private fun updateExpression(nextExpr: String, justEvaluated: Boolean) {
        _uiState.update {
            it.copy(
                expression = nextExpr,
                justEvaluated = justEvaluated,
                errorType = null
            )
        }
        recomputePreview(nextExpr, _uiState.value.settings.angleMode)
    }

    private fun recomputePreview(expr: String, angleMode: AngleMode) {
        val trimmed = expr.trim()
        if (trimmed.isEmpty()) {
            _uiState.update { it.copy(previewResult = "") }
            return
        }
        val eval = CifraMathEngine.evaluate(
            rawExpression = trimmed,
            angleMode = angleMode,
            autoCloseParens = true
        )
        val preview = when (eval) {
            is EvalResult.Success -> if (eval.formatted == trimmed) "" else eval.formatted
            is EvalResult.Error -> ""
        }
        _uiState.update { it.copy(previewResult = preview) }
    }
}
