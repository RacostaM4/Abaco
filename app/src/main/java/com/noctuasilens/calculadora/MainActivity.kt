package com.noctuasilens.calculadora

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.noctuasilens.calculadora.domain.model.AbacoMode
import com.noctuasilens.calculadora.domain.model.CifraLanguage
import com.noctuasilens.core.security.NoctuaShortcutHelper
import com.noctuasilens.core.security.NoctuaShortcutSpec
import com.noctuasilens.calculadora.ui.history.HistorySheet
import com.noctuasilens.calculadora.ui.home.CifraHomeScreen
import com.noctuasilens.calculadora.ui.i18n.LocalCifraLanguage
import com.noctuasilens.calculadora.ui.onboarding.CifraOnboardingScreen
import com.noctuasilens.calculadora.ui.settings.CifraSettingsScreen
import com.noctuasilens.calculadora.ui.viewmodel.ActiveScreen
import com.noctuasilens.calculadora.ui.viewmodel.CifraViewModel
import com.noctuasilens.core.design.NoctuaTheme
import com.noctuasilens.core.design.branding.NoctuaAppBrand
import com.noctuasilens.core.design.branding.NoctuaBrandSplash
import com.noctuasilens.core.design.designsystem.LocalNoctuaSpotlightController
import com.noctuasilens.core.design.designsystem.NoctuaAboutConfig
import com.noctuasilens.core.design.designsystem.NoctuaAboutScreen
import com.noctuasilens.core.design.designsystem.NoctuaFaqItem
import com.noctuasilens.core.design.designsystem.NoctuaSpotlightOverlay
import com.noctuasilens.core.design.designsystem.NoctuaSpotlightStep
import com.noctuasilens.core.design.designsystem.rememberNoctuaSpotlightController
import com.noctuasilens.core.security.SecureScreenEffect

class MainActivity : ComponentActivity() {

    private val viewModel: CifraViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleShortcutIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsState()
            var showSplash by rememberSaveable { mutableStateOf(true) }
            val isEnglish = uiState.settings.language == CifraLanguage.EN
            val spotlightController = rememberNoctuaSpotlightController()

            LaunchedEffect(isEnglish) {
                NoctuaShortcutHelper.publishDynamicShortcuts(
                    context = this@MainActivity,
                    shortcuts = listOf(
                        NoctuaShortcutSpec(
                            id = "programmer",
                            shortLabel = if (isEnglish) "Programmer" else "Programador",
                            longLabel = if (isEnglish) "64-bit Programmer Mode" else "Modo Programador 64-bit",
                            iconRes = R.mipmap.ic_launcher,
                            intent = Intent(this@MainActivity, MainActivity::class.java).apply {
                                action = Intent.ACTION_VIEW
                                putExtra(EXTRA_START_MODE, AbacoMode.PROGRAMMER.name)
                            }
                        ),
                        NoctuaShortcutSpec(
                            id = "grapher",
                            shortLabel = if (isEnglish) "Grapher" else "Gráfica",
                            longLabel = if (isEnglish) "Interactive Function Grapher" else "Graficador de funciones",
                            iconRes = R.mipmap.ic_launcher,
                            intent = Intent(this@MainActivity, MainActivity::class.java).apply {
                                action = Intent.ACTION_VIEW
                                putExtra(EXTRA_START_MODE, AbacoMode.GRAPH.name)
                            }
                        )
                    )
                )
            }

            SecureScreenEffect(enabled = uiState.settings.flagSecureEnabled)

            val aboutConfig = remember {
                NoctuaAboutConfig(
                    brand = NoctuaAppBrand.ABACO,
                    appName = "Ábaco",
                    versionName = "0.2.1-alpha",
                    versionCode = 3,
                    securityBadgeEs = "100% Offline · DECIMAL128 · AES-256-GCM · 0 red",
                    securityBadgeEn = "100% Offline · DECIMAL128 · AES-256-GCM · 0 network",
                    supportEmail = "soporte@noctuasecurity.org",
                    privacyEmail = "privacidad@noctuasecurity.org",
                    privacyPolicyUrl = "https://racostam4.github.io/Abaco/privacy.html",
                    repositoryUrl = "https://github.com/RacostaM4/Abaco",
                    internetPermissionDeclared = false,
                    faqsEs = listOf(
                        NoctuaFaqItem(
                            question = "¿Por qué 0.1 + 0.2 da exactamente 0.3?",
                            answer = "Ábaco usa aritmética decimal de alta precisión (BigDecimal DECIMAL128) en lugar de punto flotante binario."
                        ),
                        NoctuaFaqItem(
                            question = "¿Ábaco envía mis cálculos a internet?",
                            answer = "No. La app no declara el permiso INTERNET ni contiene analítica, anuncios o rastreadores."
                        ),
                        NoctuaFaqItem(
                            question = "¿Cómo se protege mi historial?",
                            answer = "Es opcional y se cifra en tu dispositivo con AES-256-GCM y una llave generada en AndroidKeyStore. Puedes borrarlo con un toque."
                        ),
                        NoctuaFaqItem(
                            question = "¿Cómo funcionan los porcentajes?",
                            answer = "50% equivale a 0.5. En sumas y restas aplica contexto: 200 + 10% = 220 y 200 − 10% = 180."
                        )
                    ),
                    faqsEn = listOf(
                        NoctuaFaqItem(
                            question = "Why does 0.1 + 0.2 equal exactly 0.3?",
                            answer = "Ábaco uses high-precision base-10 decimal math (BigDecimal DECIMAL128) instead of binary floating-point."
                        ),
                        NoctuaFaqItem(
                            question = "Does Ábaco send my calculations online?",
                            answer = "No. The app does not declare the INTERNET permission and includes zero analytics, ads, or trackers."
                        ),
                        NoctuaFaqItem(
                            question = "How is my history protected?",
                            answer = "It is optional and encrypted locally on your device using AES-256-GCM with an AndroidKeyStore key. Wipe it in one tap anytime."
                        ),
                        NoctuaFaqItem(
                            question = "How do percentages work?",
                            answer = "50% evaluates to 0.5. In addition and subtraction it applies context: 200 + 10% = 220 and 200 − 10% = 180."
                        )
                    )
                )
            }

            val spotlightSteps = remember(isEnglish) {
                if (isEnglish) {
                    listOf(
                        NoctuaSpotlightStep(
                            targetId = "cifra_display",
                            title = "Exact DECIMAL128 Display",
                            description = "See live previews as you type with aligned tabular numbers and zero floating-point drift."
                        ),
                        NoctuaSpotlightStep(
                            targetId = "cifra_copy",
                            title = "One-tap Copy",
                            description = "Copy the current result directly to your clipboard without losing your expression."
                        ),
                        NoctuaSpotlightStep(
                            targetId = "cifra_scientific",
                            title = "Basic & Scientific",
                            description = "Expand sin, cos, tan (DEG/RAD), ln, log, roots, powers, constants, and factorials anytime."
                        ),
                        NoctuaSpotlightStep(
                            targetId = "cifra_history",
                            title = "Encrypted History",
                            description = "Review, reuse, or wipe locally encrypted calculations stored with AES-256-GCM."
                        ),
                        NoctuaSpotlightStep(
                            targetId = "cifra_settings",
                            title = "Themes & Privacy",
                            description = "Switch between Classic, Manga, and Tactical personalities, 4 themes, language, and FLAG_SECURE."
                        )
                    )
                } else {
                    listOf(
                        NoctuaSpotlightStep(
                            targetId = "cifra_display",
                            title = "Pantalla DECIMAL128 exacta",
                            description = "Vista previa en tiempo real con números tabulares alineados y sin errores de punto flotante."
                        ),
                        NoctuaSpotlightStep(
                            targetId = "cifra_copy",
                            title = "Copiar en un toque",
                            description = "Copia el resultado actual directamente al portapapeles sin perder tu expresión."
                        ),
                        NoctuaSpotlightStep(
                            targetId = "cifra_scientific",
                            title = "Básica y Científica",
                            description = "Despliega sin, cos, tan (DEG/RAD), ln, log, raíces, potencias, constantes y factorial."
                        ),
                        NoctuaSpotlightStep(
                            targetId = "cifra_history",
                            title = "Historial cifrado",
                            description = "Consulta, reutiliza o borra operaciones cifradas localmente con AES-256-GCM."
                        ),
                        NoctuaSpotlightStep(
                            targetId = "cifra_settings",
                            title = "Temas y privacidad",
                            description = "Cambia entre Clásico, Manga y Táctico, 4 temas, idioma y bloqueo de capturas."
                        )
                    )
                }
            }

            NoctuaTheme(
                mode = uiState.settings.themeMode,
                personality = uiState.settings.personality
            ) {
                CompositionLocalProvider(
                    LocalCifraLanguage provides uiState.settings.language,
                    LocalNoctuaSpotlightController provides spotlightController
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        when {
                            showSplash -> {
                                NoctuaBrandSplash(
                                    brand = NoctuaAppBrand.ABACO,
                                    onFinished = { showSplash = false }
                                )
                            }

                            !uiState.settings.onboardingCompleted || uiState.isReplayingOnboarding -> {
                                CifraOnboardingScreen(
                                    onStartTour = {
                                        viewModel.completeOnboarding()
                                        spotlightController.start()
                                    },
                                    onSkip = {
                                        viewModel.completeOnboarding()
                                    }
                                )
                            }

                            uiState.activeScreen == ActiveScreen.ABOUT -> {
                                BackHandler { viewModel.navigateTo(ActiveScreen.SETTINGS) }
                                NoctuaAboutScreen(
                                    config = aboutConfig,
                                    isEnglish = isEnglish,
                                    onBack = { viewModel.navigateTo(ActiveScreen.SETTINGS) },
                                    onReplayGuide = { viewModel.replayOnboarding() }
                                )
                            }

                            uiState.activeScreen == ActiveScreen.SETTINGS -> {
                                BackHandler { viewModel.navigateTo(ActiveScreen.HOME) }
                                CifraSettingsScreen(
                                    settings = uiState.settings,
                                    historyCount = uiState.history.size,
                                    onLanguageSelected = viewModel::setLanguage,
                                    onPersonalitySelected = viewModel::setPersonality,
                                    onThemeSelected = viewModel::setThemeMode,
                                    onHistoryEnabledChanged = viewModel::setHistoryEnabled,
                                    onClearHistory = viewModel::clearHistory,
                                    onFlagSecureChanged = viewModel::setFlagSecureEnabled,
                                    onReplayTour = { viewModel.replayOnboarding() },
                                    onOpenAbout = { viewModel.navigateTo(ActiveScreen.ABOUT) },
                                    onBack = { viewModel.navigateTo(ActiveScreen.HOME) }
                                )
                            }

                            else -> {
                                CifraHomeScreen(
                                    uiState = uiState,
                                    onDigit = viewModel::appendDigit,
                                    onDecimal = viewModel::appendDecimal,
                                    onOperator = viewModel::appendOperator,
                                    onPercent = viewModel::appendPercent,
                                    onSmartParen = viewModel::appendSmartParenthesis,
                                    onFunction = viewModel::appendFunction,
                                    onSymbol = viewModel::appendSymbol,
                                    onBackspace = viewModel::backspace,
                                    onClear = viewModel::clearAll,
                                    onEvaluate = viewModel::evaluateExpression,
                                    onCopyResult = viewModel::copyableValue,
                                    onToggleScientific = viewModel::toggleScientificExpanded,
                                    onToggleAngleMode = viewModel::toggleAngleMode,
                                    onSelectMode = viewModel::setMode,
                                    onOpenHistory = viewModel::openHistorySheet,
                                    onOpenSettings = { viewModel.navigateTo(ActiveScreen.SETTINGS) }
                                )

                                if (uiState.isHistorySheetOpen) {
                                    HistorySheet(
                                        history = uiState.history,
                                        historyEnabled = uiState.settings.historyEnabled,
                                        flagSecureEnabled = uiState.settings.flagSecureEnabled,
                                        onSelectEntry = viewModel::reuseHistoryEntry,
                                        onUpdateLabel = viewModel::updateHistoryLabel,
                                        onClearHistory = viewModel::clearHistory,
                                        onDismiss = viewModel::closeHistorySheet
                                    )
                                }
                            }
                        }

                        NoctuaSpotlightOverlay(
                            controller = spotlightController,
                            steps = spotlightSteps,
                            skipLabel = if (isEnglish) "Skip" else "Omitir",
                            backLabel = if (isEnglish) "Back" else "Anterior",
                            nextLabel = if (isEnglish) "Next" else "Siguiente",
                            finishLabel = if (isEnglish) "Done" else "Listo"
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShortcutIntent(intent)
    }

    private fun handleShortcutIntent(intent: Intent?) {
        val modeName = intent?.getStringExtra(EXTRA_START_MODE) ?: return
        val mode = runCatching { AbacoMode.valueOf(modeName) }.getOrNull() ?: return
        viewModel.setMode(mode)
    }

    companion object {
        const val EXTRA_START_MODE = "com.noctuasilens.calculadora.EXTRA_START_MODE"
    }
}
