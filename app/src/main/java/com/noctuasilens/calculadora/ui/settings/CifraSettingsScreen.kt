package com.noctuasilens.calculadora.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.noctuasilens.calculadora.domain.model.CifraLanguage
import com.noctuasilens.calculadora.domain.model.CifraSettings
import com.noctuasilens.calculadora.ui.i18n.LocalCifraLanguage
import com.noctuasilens.calculadora.ui.i18n.ctr
import com.noctuasilens.core.crypto.AndroidKeyStoreProvider
import com.noctuasilens.core.crypto.HardwareSecurityTier
import com.noctuasilens.core.design.NoctuaThemeMode
import com.noctuasilens.core.design.NoctuaThemeTokens
import com.noctuasilens.core.design.designsystem.NoctuaGroupedSurface
import com.noctuasilens.core.design.designsystem.NoctuaHalftoneBackground
import com.noctuasilens.core.design.designsystem.NoctuaHardwareSecurityBadge
import com.noctuasilens.core.design.designsystem.NoctuaListRow
import com.noctuasilens.core.design.designsystem.NoctuaPersonality
import com.noctuasilens.core.design.designsystem.NoctuaPersonalitySelector
import com.noctuasilens.core.design.designsystem.NoctuaSectionHeader
import com.noctuasilens.core.design.designsystem.NoctuaSecurityBadgeLevel
import com.noctuasilens.core.design.designsystem.NoctuaSegmentedFilter
import com.noctuasilens.core.design.designsystem.NoctuaSurfaceDivider
import com.noctuasilens.core.design.designsystem.rememberNoctuaHaptics

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CifraSettingsScreen(
    settings: CifraSettings,
    historyCount: Int,
    onLanguageSelected: (CifraLanguage) -> Unit,
    onPersonalitySelected: (NoctuaPersonality) -> Unit,
    onThemeSelected: (NoctuaThemeMode) -> Unit,
    onHistoryEnabledChanged: (Boolean) -> Unit,
    onClearHistory: () -> Unit,
    onFlagSecureChanged: (Boolean) -> Unit,
    onReplayTour: () -> Unit,
    onOpenAbout: () -> Unit,
    onBack: () -> Unit
) {
    val colors = NoctuaThemeTokens.colors
    val spacing = NoctuaThemeTokens.spacing
    val haptics = rememberNoctuaHaptics()
    val context = LocalContext.current
    val isEnglish = LocalCifraLanguage.current == CifraLanguage.EN
    val badgeLevel = remember(context) {
        when (AndroidKeyStoreProvider.detectDeviceHardwareTier(context)) {
            HardwareSecurityTier.STRONGBOX -> NoctuaSecurityBadgeLevel.STRONGBOX
            HardwareSecurityTier.TEE_HARDWARE -> NoctuaSecurityBadgeLevel.TEE_HARDWARE
            HardwareSecurityTier.SOFTWARE -> NoctuaSecurityBadgeLevel.SOFTWARE
            HardwareSecurityTier.UNKNOWN -> NoctuaSecurityBadgeLevel.UNKNOWN
        }
    }

    val themeOptions = listOf(
        ctr("Oscuro", "Dark"),
        ctr("Claro", "Light"),
        "AMOLED",
        ctr("Esmeralda", "Emerald")
    )
    val themeModes = listOf(
        NoctuaThemeMode.DARK,
        NoctuaThemeMode.LIGHT,
        NoctuaThemeMode.AMOLED,
        NoctuaThemeMode.EMERALD
    )
    val selectedThemeIndex = themeModes.indexOf(settings.themeMode).coerceAtLeast(0)

    val langOptions = listOf("Español", "English")
    val selectedLangIndex = if (settings.language == CifraLanguage.EN) 1 else 0

    NoctuaHalftoneBackground(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                Column {
                    TopAppBar(
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = ctr("Volver", "Back"),
                                    tint = colors.textPrimary
                                )
                            }
                        },
                        title = {
                            Text(
                                text = ctr("Ajustes", "Settings"),
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.textPrimary
                            )
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                    )
                    HorizontalDivider(
                        color = colors.subtleDivider,
                        thickness = NoctuaThemeTokens.surfaceStyle.dividerThickness
                    )
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.screenHorizontal, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                // 1. Language
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NoctuaSectionHeader(title = ctr("Idioma", "Language"))
                    NoctuaSegmentedFilter(
                        options = langOptions,
                        selectedIndex = selectedLangIndex,
                        onOptionSelected = { index ->
                            onLanguageSelected(if (index == 1) CifraLanguage.EN else CifraLanguage.ES)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // 2. Personality Selector (CLASSIC / MANGA / TACTICAL)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NoctuaSectionHeader(title = ctr("Personalidad visual", "Visual personality"))
                    NoctuaPersonalitySelector(
                        selectedPersonality = settings.personality,
                        onSelectPersonality = onPersonalitySelected,
                        classicTitle = ctr("Clásico", "Classic"),
                        classicSubtitle = ctr("Sobrio", "Clean"),
                        mangaTitle = "Manga",
                        mangaSubtitle = ctr("Tinta", "Inked"),
                        tacticalTitle = ctr("Táctico", "Tactical"),
                        tacticalSubtitle = ctr("HUD oscuro", "Dark HUD")
                    )
                }

                // 3. 4 Themes
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NoctuaSectionHeader(title = ctr("Tema de color", "Color theme"))
                    NoctuaSegmentedFilter(
                        options = themeOptions,
                        selectedIndex = selectedThemeIndex,
                        onOptionSelected = { index ->
                            onThemeSelected(themeModes[index])
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // 4. Privacy & Encrypted History
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NoctuaSectionHeader(title = ctr("Privacidad y seguridad", "Privacy & security"))
                    NoctuaHardwareSecurityBadge(
                        level = badgeLevel,
                        isEnglish = isEnglish
                    )
                    NoctuaGroupedSurface {
                        NoctuaListRow(
                            title = ctr("Historial cifrado", "Encrypted history"),
                            subtitle = ctr(
                                "Guarda cálculos con AES-256-GCM en este dispositivo.",
                                "Save calculations with AES-256-GCM on this device."
                            ),
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            trailingControl = {
                                Switch(
                                    checked = settings.historyEnabled,
                                    onCheckedChange = {
                                        haptics.subtlePress()
                                        onHistoryEnabledChanged(it)
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedTrackColor = colors.primary,
                                        checkedThumbColor = colors.onPrimary
                                    )
                                )
                            },
                            showChevron = false
                        )

                        NoctuaSurfaceDivider(startIndent = 50.dp)

                        NoctuaListRow(
                            title = ctr("Borrar historial cifrado", "Wipe encrypted history"),
                            subtitle = if (historyCount > 0) {
                                ctr("$historyCount operaciones guardadas", "$historyCount saved calculations")
                            } else {
                                ctr("El historial está vacío", "History is empty")
                            },
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = if (historyCount > 0) colors.danger else colors.textMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            showChevron = false,
                            hapticOnClick = false,
                            onClick = if (historyCount > 0) {
                                {
                                    haptics.securityConfirm()
                                    onClearHistory()
                                }
                            } else null
                        )

                        NoctuaSurfaceDivider(startIndent = 50.dp)

                        NoctuaListRow(
                            title = ctr("Bloquear capturas (FLAG_SECURE)", "Block screenshots (FLAG_SECURE)"),
                            subtitle = ctr(
                                "Oculta Ábaco en recientes y bloquea capturas de pantalla.",
                                "Hides Ábaco in recents and blocks screenshots."
                            ),
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Rounded.Screenshot,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            trailingControl = {
                                Switch(
                                    checked = settings.flagSecureEnabled,
                                    onCheckedChange = {
                                        haptics.subtlePress()
                                        onFlagSecureChanged(it)
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedTrackColor = colors.primary,
                                        checkedThumbColor = colors.onPrimary
                                    )
                                )
                            },
                            showChevron = false
                        )
                    }
                }

                // 5. Help & About
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NoctuaSectionHeader(title = ctr("Ayuda e información", "Help & info"))
                    NoctuaGroupedSurface {
                        NoctuaListRow(
                            title = ctr("Repetir recorrido guiado", "Replay guided tour"),
                            subtitle = ctr(
                                "Muestra de nuevo la bienvenida y guía interactiva.",
                                "Show the welcome cards and interactive walkthrough again."
                            ),
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Rounded.Replay,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            hapticOnClick = true,
                            onClick = onReplayTour
                        )
                        NoctuaSurfaceDivider(startIndent = 50.dp)
                        NoctuaListRow(
                            title = ctr("Acerca de y Soporte", "About & Support"),
                            subtitle = ctr(
                                "Privacidad, código abierto y preguntas frecuentes.",
                                "Privacy policy, source code, and FAQs."
                            ),
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            hapticOnClick = true,
                            onClick = onOpenAbout
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
