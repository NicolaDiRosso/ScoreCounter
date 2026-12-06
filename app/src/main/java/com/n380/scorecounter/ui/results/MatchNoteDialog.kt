package com.n380.scorecounter.ui.results

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import com.n380.scorecounter.R
import com.n380.scorecounter.ui.common.AutoResizedText
import com.n380.scorecounter.ui.common.ClearInputButton

// Lunghezza massima consentita per l'appunto della partita (evita testi eccessivi nei backup JSON e nelle card)
private const val MAX_NOTE_LENGTH = 300

/**
 * ====================================================================
 * DIALOGO MODALE PER L'APPUNTO DELLA PARTITA (Material 3 Expressive)
 * ====================================================================
 * 🧠 CONCETTI TEORICI CHIAVE DI JETPACK COMPOSE:
 *
 * 1. DISACCOPPIAMENTO E RIUTILIZZABILITÀ (Stateless / Callback-Driven):
 *    Questo dialogo non dipende direttamente da `MatchViewModel` né da una
 *    schermata specifica: riceve la nota attuale (`initialNote`) e comunica
 *    il risultato tramite `onSaveNote(String)`. In questo modo può essere
 *    riutilizzato identico sia in `ResultsScreen` (Portrait e Landscape)
 *    sia nella futura vista di Analisi Partita (`MatchAnalysisOverview`).
 *
 * 2. STATO LOCALE DI BOZZA (`remember(initialNote)`):
 *    Le modifiche digitate dall'utente restano confinate nella variabile locale
 *    `draftText` finché non viene premuto il pulsante "Salva". Se l'utente
 *    tocca "Chiudi" o preme Indietro, la bozza viene scartata senza sporcare
 *    lo storico salvato.
 * ====================================================================
 */
@Composable
fun MatchNoteDialog(
    initialNote: String?,
    onDismiss: () -> Unit,
    onSaveNote: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current

    // Stato locale del testo in fase di modifica, inizializzato con l'eventuale nota già salvata
    var draftText by remember(initialNote) {
        mutableStateOf(initialNote.orEmpty())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 6.dp,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.EditNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                AutoResizedText(
                    text = stringResource(R.string.titolo_dialog_nota),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Sottotitolo adattivo su massimo 2 righe: riduce leggermente il font se necessario
                // evitando qualsiasi troncamento con "..." in tutte le lingue supportate.
                AdaptiveSubtitleText(
                    text = stringResource(R.string.sottotitolo_dialog_nota),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )

                Spacer(modifier = Modifier.height(2.dp))

                // Campo di testo multi-riga con pulsante rapido di svuotamento nel trailingIcon
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { updated ->
                        // Limita l'inserimento a MAX_NOTE_LENGTH caratteri
                        if (updated.length <= MAX_NOTE_LENGTH) {
                            draftText = updated
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(16.dp),
                    placeholder = {
                        AutoResizedText(
                            text = stringResource(R.string.hint_nota_partita),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    },
                    trailingIcon = if (draftText.isNotEmpty()) {
                        {
                            ClearInputButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    draftText = ""
                                },
                                contentDescription = stringResource(R.string.desc_cancella_nota),
                                modifier = Modifier.padding(end = 6.dp)
                            )
                        }
                    } else null
                )

                // Contatore discreto dei caratteri allineato sotto l'angolo destro del campo
                Text(
                    text = "${draftText.length}/$MAX_NOTE_LENGTH",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Pulsante Chiudi (annulla senza salvare)
                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    AutoResizedText(
                        text = stringResource(R.string.btn_chiudi_nota),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                // Pulsante Salva (conferma e salva nello storico)
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        onSaveNote(draftText)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    AutoResizedText(
                        text = stringResource(R.string.btn_salva_nota),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        },
        dismissButton = null
    )
}

/**
 * Helper locale multi-riga per il sottotitolo del dialogo:
 * riduce progressivamente fontSize e lineHeight finché l'intero testo entra
 * nelle righe consentite senza mai tagliare parole con i puntini di sospensione.
 */
@Composable
private fun AdaptiveSubtitleText(
    text: String,
    style: TextStyle,
    color: Color,
    maxLines: Int = 2,
    minScaleFactor: Float = 0.72f,
    modifier: Modifier = Modifier
) {
    var scaleFactor by remember(text, style, maxLines) { mutableFloatStateOf(1f) }
    var readyToDraw by remember(text, style, maxLines) { mutableStateOf(false) }

    val scaledFontSize = if (style.fontSize.isSpecified) {
        style.fontSize * scaleFactor
    } else {
        TextUnit.Unspecified
    }
    val scaledLineHeight = if (style.lineHeight.isSpecified) {
        style.lineHeight * scaleFactor
    } else {
        TextUnit.Unspecified
    }

    Text(
        text = text,
        modifier = modifier.drawWithContent {
            if (readyToDraw) drawContent()
        },
        style = style.copy(
            fontSize = scaledFontSize,
            lineHeight = scaledLineHeight
        ),
        color = color,
        softWrap = true,
        maxLines = maxLines,
        overflow = TextOverflow.Clip,
        onTextLayout = { layoutResult ->
            val hasOverflow = layoutResult.didOverflowWidth || layoutResult.didOverflowHeight
            if (hasOverflow && scaleFactor > minScaleFactor) {
                scaleFactor = (scaleFactor * 0.92f).coerceAtLeast(minScaleFactor)
            } else {
                readyToDraw = true
            }
        }
    )
}
