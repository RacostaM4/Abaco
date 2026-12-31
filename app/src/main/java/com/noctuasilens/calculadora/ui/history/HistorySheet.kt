package com.noctuasilens.calculadora.ui.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.noctuasilens.calculadora.domain.model.HistoryEntry
import com.noctuasilens.calculadora.ui.i18n.LocalCifraLanguage
import com.noctuasilens.calculadora.ui.i18n.ctr
import com.noctuasilens.core.design.NoctuaThemeTokens
import com.noctuasilens.core.design.designsystem.NoctuaEmptyState
import com.noctuasilens.core.design.designsystem.NoctuaMonoFontFamily
import com.noctuasilens.core.design.designsystem.NoctuaSurfaceDivider
import com.noctuasilens.core.design.designsystem.rememberNoctuaHaptics
import com.noctuasilens.core.security.DialogSecureScreenEffect
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistorySheet(
    history: List<HistoryEntry>,
    historyEnabled: Boolean,
    flagSecureEnabled: Boolean = true,
    onSelectEntry: (HistoryEntry) -> Unit,
    onUpdateLabel: (String, String) -> Unit = { _, _ -> },
    onClearHistory: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NoctuaThemeTokens.colors
    val haptics = rememberNoctuaHaptics()
    val language = LocalCifraLanguage.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var editingEntry by remember { mutableStateOf<HistoryEntry?>(null) }
    var labelDraft by remember { mutableStateOf("") }

    val formatter = remember(language) {
        val locale = Locale.getDefault()
        DateTimeFormatter.ofPattern("dd MMM · HH:mm", locale)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.textPrimary
    ) {
        DialogSecureScreenEffect(enabled = flagSecureEnabled)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = ctr("Historial cifrado", "Encrypted history"),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                }

                if (history.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            haptics.securityConfirm()
                            onClearHistory()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = colors.danger,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = ctr("Borrar historial", "Clear history"),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.danger
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = ctr(
                    "Guardado únicamente en este dispositivo con AES-256-GCM.",
                    "Stored locally on this device only using AES-256-GCM."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted
            )

            Spacer(modifier = Modifier.height(14.dp))

            when {
                !historyEnabled -> {
                    NoctuaEmptyState(
                        icon = Icons.Rounded.History,
                        title = ctr("Historial desactivado", "History disabled"),
                        subtitle = ctr(
                            "Actívalo en Ajustes si deseas guardar operaciones cifradas localmente.",
                            "Enable it in Settings if you want to save encrypted local calculations."
                        )
                    )
                }
                history.isEmpty() -> {
                    NoctuaEmptyState(
                        icon = Icons.Rounded.History,
                        title = ctr("Sin operaciones guardadas", "No saved calculations"),
                        subtitle = ctr(
                            "Tus cálculos aparecerán aquí cifrados al presionar =.",
                            "Your calculations will appear here encrypted when you press =."
                        )
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                    ) {
                        itemsIndexed(history, key = { _, item -> item.id }) { index, entry ->
                            if (index > 0) {
                                NoctuaSurfaceDivider()
                            }
                            val timeLabel = remember(entry.timestampMs, formatter) {
                                Instant.ofEpochMilli(entry.timestampMs)
                                    .atZone(ZoneId.systemDefault())
                                    .format(formatter)
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptics.subtlePress()
                                        onSelectEntry(entry)
                                    }
                                    .padding(vertical = 12.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (entry.label.isNotBlank()) {
                                            "${entry.label} · $timeLabel"
                                        } else {
                                            timeLabel
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (entry.label.isNotBlank()) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        color = if (entry.label.isNotBlank()) colors.primary else colors.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                        textAlign = TextAlign.Start
                                    )
                                    IconButton(
                                        onClick = {
                                            haptics.subtlePress()
                                            labelDraft = entry.label
                                            editingEntry = entry
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = ctr("Nombrar cálculo", "Name calculation"),
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = entry.expression,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = NoctuaMonoFontFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = colors.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "= ${entry.result}",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = NoctuaMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = colors.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val target = editingEntry
    if (target != null) {
        AlertDialog(
            onDismissRequest = { editingEntry = null },
            containerColor = colors.surface,
            title = {
                DialogSecureScreenEffect(enabled = flagSecureEnabled)
                Text(
                    text = ctr("Nombrar cálculo", "Name calculation"),
                    color = colors.textPrimary
                )
            },
            text = {
                OutlinedTextField(
                    value = labelDraft,
                    onValueChange = { labelDraft = it.take(48) },
                    singleLine = true,
                    placeholder = {
                        Text(ctr("Ej. Renta marzo", "e.g. March rent"))
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.securityConfirm()
                        onUpdateLabel(target.id, labelDraft)
                        editingEntry = null
                    }
                ) {
                    Text(ctr("Guardar", "Save"), color = colors.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingEntry = null }) {
                    Text(ctr("Cancelar", "Cancel"), color = colors.textSecondary)
                }
            }
        )
    }
}
