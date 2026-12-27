package com.noctuasilens.calculadora.ui.onboarding

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.noctuasilens.calculadora.ui.i18n.ctr
import com.noctuasilens.core.design.NoctuaBadge
import com.noctuasilens.core.design.NoctuaPrimaryButton
import com.noctuasilens.core.design.NoctuaThemeTokens
import com.noctuasilens.core.design.designsystem.NoctuaHalftoneBackground
import com.noctuasilens.core.design.designsystem.NoctuaPanel
import com.noctuasilens.core.design.designsystem.rememberNoctuaHaptics
import kotlinx.coroutines.launch

private data class OnboardingPageData(
    val icon: ImageVector,
    val badgeEs: String,
    val badgeEn: String,
    val titleEs: String,
    val titleEn: String,
    val bodyEs: String,
    val bodyEn: String
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CifraOnboardingScreen(
    onStartTour: () -> Unit,
    onSkip: () -> Unit
) {
    val colors = NoctuaThemeTokens.colors
    val haptics = rememberNoctuaHaptics()
    val scope = rememberCoroutineScope()

    val pages = listOf(
        OnboardingPageData(
            icon = Icons.Rounded.Calculate,
            badgeEs = "DECIMAL128 · 100% OFFLINE",
            badgeEn = "DECIMAL128 · 100% OFFLINE",
            titleEs = "Precisión exacta y privada",
            titleEn = "Exact and private precision",
            bodyEs = "Cálculos base-10 exactos sin errores de punto flotante (0.1 + 0.2 = 0.3), modo científico completo y cero permisos de red.",
            bodyEn = "Exact base-10 arithmetic with zero floating-point drift (0.1 + 0.2 = 0.3), full scientific mode, and zero network permissions."
        ),
        OnboardingPageData(
            icon = Icons.Rounded.Lock,
            badgeEs = "AES-256-GCM · KEYSTORE",
            badgeEn = "AES-256-GCM · KEYSTORE",
            titleEs = "Historial cifrado opcional",
            titleEn = "Optional encrypted history",
            bodyEs = "Tu historial se guarda cifrado localmente en tu dispositivo con AndroidKeyStore. Puedes desactivarlo o borrarlo con un toque cuando quieras.",
            bodyEn = "Your calculation history is stored encrypted locally using AndroidKeyStore. Disable or wipe it in one tap whenever you want."
        )
    )

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val isLastPage = pagerState.currentPage == pages.lastIndex

    NoctuaHalftoneBackground(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ábaco",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
                TextButton(
                    onClick = {
                        haptics.subtlePress()
                        onSkip()
                    }
                ) {
                    Text(
                        text = ctr("Omitir", "Skip"),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textMuted
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { pageIndex ->
                val page = pages[pageIndex]
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    NoctuaPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(colors.primarySubtle),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = page.icon,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                            }

                            NoctuaBadge(
                                text = ctr(page.badgeEs, page.badgeEn),
                                accentColor = colors.primary
                            )

                            Text(
                                text = ctr(page.titleEs, page.titleEn),
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = ctr(page.bodyEs, page.bodyEn),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(pages.size) { index ->
                        val active = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .size(width = if (active) 24.dp else 8.dp, height = 8.dp)
                                .clip(CircleShape)
                                .background(if (active) colors.primary else colors.border)
                        )
                    }
                }

                NoctuaPrimaryButton(
                    text = if (isLastPage) {
                        ctr("Iniciar recorrido guiado", "Start guided tour")
                    } else {
                        ctr("Siguiente", "Next")
                    },
                    onClick = {
                        if (isLastPage) {
                            haptics.securityConfirm()
                            onStartTour()
                        } else {
                            haptics.subtlePress()
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
