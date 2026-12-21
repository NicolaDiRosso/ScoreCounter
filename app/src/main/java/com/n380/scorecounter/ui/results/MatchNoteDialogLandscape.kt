package com.n380.scorecounter.ui.results

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.n380.scorecounter.R
import com.n380.scorecounter.ui.common.AutoResizedText

/**
 * ====================================================================
 * DIALOGO NOTA OTTIMIZZATO PER SMARTPHONE ORIZZONTALE (LANDSCAPE)
 * ====================================================================
 * 🧠 DESIGN A 2 COLONNE AFFIANCATE (Split-View Anti-Tastiera):
 * - Su smartphone in orizzontale l'altezza utile scende sotto i ~200dp
 *   non appena si apre la tastiera virtuale.
 * - Dividendo la card in due colonne (42% controlli a sinistra, 58% area
 *   di testo a destra) con `.imePadding()`, il campo di digitazione e
 *   i pulsanti "Cancella", "Chiudi" e "Salva" restano sempre visibili
 *   contemporaneamente sopra la tastiera senza mai coprirsi.
 * ====================================================================
 */
@Composable
fun MatchNoteDialogLandscape(
    initialNote: String?,
    onDismiss: () -> Unit,
    onSaveNote: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current

    var draftText by rememberSaveable(initialNote) {
        mutableStateOf(initialNote.orEmpty())
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
                .imePadding()
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = onDismiss
                )
                .padding(horizontal = 20.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 780.dp)
                    .heightIn(min = 180.dp, max = 290.dp)
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = {}
                    ),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                shadowElevation = 12.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // COLONNA SINISTRA (42%): Intestazione, Sottotitolo, Cancella/Contatore e Azioni
                    Column(
                        modifier = Modifier
                            .weight(0.42f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.EditNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                AutoResizedText(
                                    text = stringResource(R.string.titolo_dialog_nota),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            val subtitleRes = if (!initialNote.isNullOrBlank()) {
                                R.string.sottotitolo_dialog_nota_modifica
                            } else {
                                R.string.sottotitolo_dialog_nota
                            }

                            AdaptiveSubtitleText(
                                text = stringResource(subtitleRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            NoteClearAndCounterRow(
                                currentLength = draftText.length,
                                maxLength = MAX_NOTE_LENGTH,
                                onClear = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    draftText = ""
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                AutoResizedText(
                                    text = stringResource(R.string.btn_chiudi_nota),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }

                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    onSaveNote(draftText)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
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
                    }

                    // COLONNA DESTRA (58%): Campo di testo esteso a tutta altezza
                    OutlinedTextField(
                        value = draftText,
                        onValueChange = { updated ->
                            if (updated.length <= MAX_NOTE_LENGTH) {
                                draftText = updated
                            }
                        },
                        modifier = Modifier
                            .weight(0.58f)
                            .fillMaxHeight(),
                        shape = RoundedCornerShape(16.dp),
                        placeholder = {
                            AutoResizedText(
                                text = stringResource(R.string.hint_nota_partita),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    )
                }
            }
        }
    }
}

/**
 * ====================================================================
 * DIALOGO NOTA OTTIMIZZATO PER TABLET E SCHERMI GRANDI (Portrait & Landscape)
 * ====================================================================
 * 🧠 PROPORZIONI ESPRESSIVE PER GRANDI SCHERMI (`width >= 600dp`, `height >= 480dp`):
 * - Larghezza ampia e bilanciata (`480.dp` - `580.dp`) invece della colonna stretta
 *   dell'AlertDialog standard.
 * - Area di testo più alta (`minLines = 5`, `maxLines = 8`), padding generosi (`24.dp`)
 *   e pulsanti ergonomici (`52.dp`).
 * ====================================================================
 */
@Composable
fun MatchNoteDialogTablet(
    initialNote: String?,
    onDismiss: () -> Unit,
    onSaveNote: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current

    var draftText by rememberSaveable(initialNote) {
        mutableStateOf(initialNote.orEmpty())
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
                .imePadding()
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = onDismiss
                )
                .padding(horizontal = 32.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(min = 480.dp, max = 580.dp)
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = {}
                    ),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                shadowElevation = 14.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EditNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        AutoResizedText(
                            text = stringResource(R.string.titolo_dialog_nota),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    AdaptiveSubtitleText(
                        text = stringResource(R.string.sottotitolo_dialog_nota),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )

                    OutlinedTextField(
                        value = draftText,
                        onValueChange = { updated ->
                            if (updated.length <= MAX_NOTE_LENGTH) {
                                draftText = updated
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 5,
                        maxLines = 8,
                        shape = RoundedCornerShape(18.dp),
                        textStyle = MaterialTheme.typography.bodyLarge,
                        placeholder = {
                            AutoResizedText(
                                text = stringResource(R.string.hint_nota_partita),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    )

                    NoteClearAndCounterRow(
                        currentLength = draftText.length,
                        maxLength = MAX_NOTE_LENGTH,
                        onClear = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            draftText = ""
                        }
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDismiss()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            AutoResizedText(
                                text = stringResource(R.string.btn_chiudi_nota),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onSaveNote(draftText)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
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
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        }
    }
}