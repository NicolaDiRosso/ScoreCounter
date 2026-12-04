package com.n380.scorecounter.ui.counter

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.n380.scorecounter.R
import com.n380.scorecounter.model.Player
import com.n380.scorecounter.ui.common.AutoResizedText
import com.n380.scorecounter.ui.common.ClearInputButton
import com.n380.scorecounter.viewmodel.MatchViewModel
import kotlinx.coroutines.delay

// Set centralizzato degli operatori aritmetici supportati nelle espressioni a catena
private val ARITHMETIC_OPERATORS = setOf('+', '-', '×', '÷')

/**
 * ====================================================================
 * COMPONENTE: ScoreEditDialog (Modale Modifica Punteggio Manuale)
 * ====================================================================
 * Dialog adattivo per la modifica manuale del punteggio con supporto alle
 * espressioni aritmetiche a catena (es. 45+15×2-5÷5), anteprima live comparativa
 * e tastierino numerico ottimizzato.
 *
 * 🧠 RESPONSIVE ROUTING:
 * - Smartphone in orizzontale (isCompactLandscape): adotta un layout orizzontale
 *   a 3 fasce (intestazione compatta, area input+anteprima con barra unificata
 *   dei 4 operatori sottostante, pulsanti Annulla/Salva a tutta larghezza) con
 *   scorrimento verticale automatico sopra la tastiera.
 * - Smartphone verticale e Tablet (Portrait & Landscape): adotta l'AlertDialog
 *   standard Material 3, dove lo spazio verticale è ampiamente sufficiente.
 */
@Composable
fun ScoreEditDialog(
    player: Player,
    viewModel: MatchViewModel,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    // =========================================================================================
    // MODALE INSERIMENTO MANUALE: GESTIONE AVANZATA DEL FOCUS, TESTO ED ESPRESSIONI A CATENA
    // =========================================================================================
    // 1. STATE MANAGEMENT (Gestione dello Stato e del Cursore)
    // Usiamo TextFieldValue invece di String. Una String contiene solo i caratteri.
    // TextFieldValue è una data class complessa che memorizza:
    // - text: La stringa attuale (es. "45" oppure "45+15×2-5").
    // - selection: L'oggetto TextRange che definisce dove si trova il cursore o la selezione evidenziata.
    // - composition: Usato per le tastiere predittive.
    var scoreInput by remember {
        // dichiariamo la variabile immutabile initialText con il punteggio attuale convertito in stringa
        val initialText = player.score.toString()
        mutableStateOf(
            TextFieldValue(
                text = initialText,
                // TextRange mappa un intervallo. Passando un solo valore (la lunghezza della stringa),
                // diciamo al motore di rendering del testo di piazzare il 'Caret' (cursore) alla fine.
                selection = TextRange(initialText.length)
            )
        )
    }

    // 🧠 CALCOLO IN TEMPO REALE DELL'ESPRESSIONE A CATENA:
    // Valutiamo live la stringa digitata rispettando la precedenza di × e ÷ rispetto a + e -.
    // Se il campo è vuoto, contiene solo un segno isolato o divide per zero, restituisce null.
    val evaluatedScore = remember(scoreInput.text) {
        evaluateChainedExpression(scoreInput.text)
    }

    // Calcoliamo anche la differenza rispetto al punteggio iniziale del giocatore per mostrarla nell'anteprima
    val currentPlayerScore = player.score
    val previewDelta = evaluatedScore?.let { it - currentPlayerScore }

    // 2. FOCUS TREE (Albero del Focus)
    // FocusRequester è un proxy che ci permette di inviare comandi all'albero del focus di Compose.
    // Lo agganceremo al Modifier dell'OutlinedTextField più in basso.
    val focusRequester = remember { FocusRequester() }

    // 3. SIDE EFFECTS (Effetti Collaterali)
    // LaunchedEffect entra nel ciclo di vita della composizione. La chiave 'Unit' significa
    // che la coroutine al suo interno verrà lanciata una sola volta (al momento dell'attacco del nodo).
    LaunchedEffect(Unit) {
        // Sospendiamo la coroutine per 100 millisecondi.
        // Motivo tecnico: L'AlertDialog/Dialog ha un'animazione di entrata (Fade-In/Scale-In).
        // Se richiediamo il focus prima che il layout node sia stato completato e misurato dal sistema
        // (Window Manager), la richiesta viene scartata (Ignored). Il delay garantisce che il nodo sia pronto.
        delay(100)
        focusRequester.requestFocus() // Spinge programmaticamente l'evento di focus sul nodo collegato.
    }

    // 🧠 FUNZIONE DI SUPPORTO PER I 4 TASTI RAPIDI (−, +, ×, ÷):
    // Inserisce l'operatore nella posizione corrente del cursore, evitando doppi operatori consecutivi
    // (es. se prima del cursore c'è già un '+' e premi '×', lo sostituisce con '×') ed impedendo
    // l'inserimento di '×' o '÷' all'inizio assoluto dell'espressione.
    val insertOperator: (Char) -> Unit = { op ->
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val currentText = scoreInput.text
        val start = scoreInput.selection.min.coerceIn(0, currentText.length)
        val end = scoreInput.selection.max.coerceIn(0, currentText.length)

        val beforeCursor = currentText.substring(0, start)
        val afterCursor = currentText.substring(end)

        // Rimuoviamo un eventuale operatore immediatamente precedente al cursore per sostituirlo
        val hasTrailingOperator = beforeCursor.lastOrNull() in ARITHMETIC_OPERATORS
        val cleanedBefore = if (hasTrailingOperator) {
            beforeCursor.dropLast(1)
        } else {
            beforeCursor
        }

        // Un'espressione può iniziare solo con una cifra oppure con i segni unari '+' o '-'
        if (cleanedBefore.isEmpty() && (op == '×' || op == '÷')) {
            focusRequester.requestFocus()
        } else {
            val updatedText = normalizeExpressionInput(cleanedBefore + op + afterCursor)
            val newCursorPos = (cleanedBefore.length + 1).coerceAtMost(updatedText.length)

            scoreInput = TextFieldValue(
                text = updatedText,
                selection = TextRange(newCursorPos)
            )
            focusRequester.requestFocus()
        }
    }

    val onScoreInputChange: (TextFieldValue) -> Unit = { newValue ->
        // Sanitizziamo e normalizziamo l'espressione (accetta cifre, '+', '-', '×' e '÷')
        val sanitizedText = normalizeExpressionInput(newValue.text)
        val adjustedCursor = newValue.selection.end.coerceIn(0, sanitizedText.length)
        scoreInput = TextFieldValue(
            text = sanitizedText,
            selection = TextRange(adjustedCursor)
        )
    }

    val onClearInput: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        scoreInput = TextFieldValue(text = "", selection = TextRange(0))
        focusRequester.requestFocus()
    }

    // 🧠 VALIDAZIONE PUNTEGGI NEGATIVI:
    // Verifica che il punteggio valutato sia valido e >= 0 se i punteggi negativi sono disabilitati.
    val applyChanges: () -> Unit = {
        if (evaluatedScore != null && (viewModel.allowNegativeScores || evaluatedScore >= 0)) {
            // Calcolo del delta per non distruggere le statistiche/combo basate sull'aggiunta.
            val diff = evaluatedScore - player.score
            viewModel.updatePlayerScore(player, diff)

            // Azzera lo stato, innescando la recomposition che distruggerà il Dialog.
            onDismiss()
        }
    }

    // Rilevamento orientamento e tipologia dispositivo:
    // Sui Tablet (smallestScreenWidthDp >= 600) usiamo il dialog standard anche in landscape
    // per evitare un dialog eccessivamente largo con spazi vuoti.
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isTablet = configuration.smallestScreenWidthDp >= 600
    val isCompactLandscape = isLandscape && !isTablet

    if (isCompactLandscape) {
        ScoreEditDialogLandscape(
            playerName = player.name,
            currentScore = currentPlayerScore,
            scoreInput = scoreInput,
            evaluatedScore = evaluatedScore,
            previewDelta = previewDelta,
            focusRequester = focusRequester,
            haptic = haptic,
            onScoreInputChange = onScoreInputChange,
            onClearInput = onClearInput,
            onInsertOperator = insertOperator,
            onApplyChanges = applyChanges,
            onDismiss = onDismiss,
            allowNegativeScores = viewModel.allowNegativeScores
        )
    } else {
        ScoreEditDialogPortrait(
            playerName = player.name,
            currentScore = currentPlayerScore,
            scoreInput = scoreInput,
            evaluatedScore = evaluatedScore,
            previewDelta = previewDelta,
            focusRequester = focusRequester,
            haptic = haptic,
            onScoreInputChange = onScoreInputChange,
            onClearInput = onClearInput,
            onInsertOperator = insertOperator,
            onApplyChanges = applyChanges,
            onDismiss = onDismiss,
            allowNegativeScores = viewModel.allowNegativeScores
        )
    }
}

/**
 * ====================================================================
 * SUB-COMPONENTE UI: ArithmeticOperatorsRow (Barra Unificata 4 Operatori)
 * ====================================================================
 * Racchiude i quattro operatori aritmetici (−, +, ×, ÷) in un'unica barra
 * segmentata dal colore tonale uniforme con divisori verticali sottili.
 * Questo approccio mantiene coerenza cromatica con Material 3 ed evita
 * sia il contrasto multicolore sia l'ambiguità di uno switch di stato.
 */
@Composable
private fun ArithmeticOperatorsRow(
    buttonHeight: Dp,
    onInsertOperator: (Char) -> Unit,
    modifier: Modifier = Modifier
) {
    val operators = listOf(
        "−" to '-',
        "+" to '+',
        "×" to '×',
        "÷" to '÷'
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(buttonHeight),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f),
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.30f))
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            operators.forEachIndexed { index, (symbol, operatorChar) ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onInsertOperator(operatorChar) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = symbol,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Divisore verticale sottile tra i segmenti per separare chiaramente le aree tattili
                if (index < operators.lastIndex) {
                    VerticalDivider(
                        modifier = Modifier
                            .fillMaxHeight(0.55f)
                            .width(1.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                    )
                }
            }
        }
    }
}

/**
 * ====================================================================
 * SUB-COMPONENTE UI: ScorePreviewCard (Anteprima Live Comparativa)
 * ====================================================================
 * Mostra la transizione chiara tra il punteggio attuale del giocatore e il
 * risultato calcolato dall'espressione (es. "3  →  8  [+5]"), evidenziando
 * lo scarto tramite un badge tonale compatto.
 */
@Composable
private fun ScorePreviewCard(
    currentScore: Int,
    evaluatedScore: Int?,
    previewDelta: Int?,
    height: Dp,
    modifier: Modifier = Modifier,
    isError: Boolean = false
) {
    Surface(
        modifier = modifier.height(height),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            // 1. Punteggio attuale di partenza (attenuato per dare gerarchia al risultato)
            Text(
                text = currentScore.toString(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                maxLines = 1,
                softWrap = false
            )

            // 2. Freccia direzionale di transizione
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier
                    .padding(horizontal = 10.dp)
                    .size(18.dp)
            )

            // 3. Punteggio finale calcolato in tempo reale (rosso se bloccato sotto zero)
            AutoResizedText(
                text = evaluatedScore?.toString() ?: "—",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Black,
                color = when {
                    isError -> MaterialTheme.colorScheme.error
                    evaluatedScore != null -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                }
            )

            // 4. Badge compatto con lo scarto (delta) rispetto al punteggio iniziale
            if (previewDelta != null && previewDelta != 0) {
                val isPositive = previewDelta > 0
                val deltaLabel = if (isPositive) "+$previewDelta" else previewDelta.toString()
                val badgeContainer = if (isPositive) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.errorContainer
                }
                val badgeContent = if (isPositive) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onErrorContainer
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeContainer,
                    contentColor = badgeContent
                ) {
                    Text(
                        text = deltaLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

/**
 * ====================================================================
 * 4A. LAYOUT ORIZZONTALE A 3 FASCE (Smartphone Landscape Dialog)
 * ====================================================================
 * 🧠 UX & UI DESIGN:
 * Mantiene proporzioni ariose e ben bilanciate (larghezza massima 520.dp):
 * - Fascia 1: Intestazione compatta con icona calcolatrice, titolo e descrizione
 * - Fascia 2: [ Campo di testo + X ] affiancato a [ Punteggio attuale → Risultato ±Delta ]
 *             con la barra unificata [ − | + | × | ÷ ] subito sotto
 * - Fascia 3: Pulsanti Annulla / Salva simmetrici in basso
 * L'abbinamento di `decorFitsSystemWindows = false` e `.imePadding()` sulla Surface
 * adatta automaticamente l'altezza della scheda allo spazio visibile sopra la tastiera,
 * rendendo scorrevole la Column interna senza comprimere i controlli.
 */
@Composable
private fun ScoreEditDialogLandscape(
    playerName: String,
    currentScore: Int,
    scoreInput: TextFieldValue,
    evaluatedScore: Int?,
    previewDelta: Int?,
    focusRequester: FocusRequester,
    haptic: HapticFeedback,
    onScoreInputChange: (TextFieldValue) -> Unit,
    onClearInput: () -> Unit,
    onInsertOperator: (Char) -> Unit,
    onApplyChanges: () -> Unit,
    onDismiss: () -> Unit,
    allowNegativeScores: Boolean = true
) {
    Dialog(
        // Callback invocata dal sistema se l'utente tocca lo 'Scrim' (sfondo oscurato) o preme il tasto Back.
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier
                .statusBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .wrapContentHeight(),
            shape = RoundedCornerShape(24.dp), // Angoli arrotondati dell'intero popup
            // 'containerColor' definisce il colore del "corpo" del dialog (coerente con AlertDialog).
            color = MaterialTheme.colorScheme.surfaceVariant,
            tonalElevation = 6.dp,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        ) {
            // verticalScroll consente di scorrere il dialog dentro lo spazio disponibile sopra la tastiera
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // FASCIA 1: INTESTAZIONE COMPATTA (Badge icona + Titolo + Sottotitolo)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Calculate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        AutoResizedText(
                            text = stringResource(R.string.titolo_modifica_punteggio), // 🌍 I18N
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        // ====================================================================
                        // 🧠 LEZIONE TEORICA I18N: Stringhe Dinamiche nel Testo Descrittivo
                        // ====================================================================
                        AutoResizedText(
                            text = stringResource(
                                R.string.msg_inserisci_nuovo_punteggio,
                                playerName
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // FASCIA 2: AREA DI CALCOLO UNIFICATA (Input + Anteprima sopra, 4 Operatori sotto)
                // 🧠 STATO ERRORE PUNTEGGI NEGATIVI: evidenziato quando l'impostazione li blocca e il calcolo è < 0
                val isNegativeScoreBlocked = !allowNegativeScores && evaluatedScore != null && evaluatedScore < 0
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 5. COMPONENTE UI: CAMPO TESTUALE PER ESPRESSIONI A CATENA
                        OutlinedTextField(
                            value = scoreInput, // Associa lo stato (TextFieldValue) alla UI
                            onValueChange = onScoreInputChange,
                            isError = isNegativeScoreBlocked,
                            // Binding del FocusRequester al modificatore di questo specifico componente.
                            modifier = Modifier
                                .weight(1.25f)
                                .focusRequester(focusRequester),
                            // Stondatura coerente con i campi di testo (Module style)
                            shape = RoundedCornerShape(12.dp),
                            // singleLine disabilita il comportamento "multiline" (non crea a capo "\n")
                            // ed è propedeutico affinché imeAction venga rispettata dalla tastiera (IME).
                            singleLine = true,
                            // Pulsante rapido di pulizia coerente con la barra di ricerca della Home
                            trailingIcon = {
                                if (scoreInput.text.isNotEmpty()) {
                                    ClearInputButton(
                                        onClick = onClearInput,
                                        contentDescription = stringResource(R.string.btn_cancella),
                                        modifier = Modifier.padding(end = 6.dp)
                                    )
                                }
                            },
                            // Configurazione dell'Input Method Editor (IME) del sistema Android.
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number, // Forza il layout numerico dell'hardware/software.
                                imeAction = ImeAction.Done          // Setta l'action button della tastiera su "Fatto/Spunta".
                            ),
                            // Intercettazione dell'evento emesso dalla tastiera (quando l'utente preme la Spunta).
                            keyboardActions = KeyboardActions(
                                onDone = { onApplyChanges() }
                            )
                        )

                        // Riquadro con anteprima comparativa live (punteggio attuale -> risultato ±delta)
                        ScorePreviewCard(
                            currentScore = currentScore,
                            evaluatedScore = evaluatedScore,
                            previewDelta = previewDelta,
                            height = 56.dp,
                            isError = isNegativeScoreBlocked,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Barra unificata con i 4 operatori aritmetici (−, +, ×, ÷) a tutta larghezza
                    ArithmeticOperatorsRow(
                        buttonHeight = 42.dp,
                        onInsertOperator = onInsertOperator
                    )

                    if (isNegativeScoreBlocked) {
                        Text(
                            text = stringResource(R.string.msg_punteggio_negativo_disabilitato),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                // FASCIA 3: PULSANTI ANNULLA / SALVA A TUTTA LARGHEZZA (Pattern Material 3)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // OutlinedButton è usato per azioni secondarie/distruttive deboli (Cancel/Annulla).
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        AutoResizedText(
                            text = stringResource(R.string.btn_annulla),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        ) // 🌍 I18N: Riutilizzo chiave Annulla
                    }

                    // 🧠 VALIDAZIONE SOGLIA PUNTEGGI NEGATIVI:
                    // Se i punteggi negativi sono disabilitati, il pulsante Salva si disattiva se il calcolo risulta < 0.
                    val isConfirmEnabled = evaluatedScore != null && (allowNegativeScores || evaluatedScore >= 0)
                    Button(
                        enabled = isConfirmEnabled,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            onApplyChanges()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(stringResource(R.string.btn_salva), fontWeight = FontWeight.Bold) // 🌍 I18N: Riutilizzo chiave Salva
                    }
                }
            }
        }
    }
}

/**
 * ====================================================================
 * 4B. LAYOUT STANDARD (Smartphone Portrait & Tablet - AlertDialog M3)
 * ====================================================================
 */
@Composable
private fun ScoreEditDialogPortrait(
    playerName: String,
    currentScore: Int,
    scoreInput: TextFieldValue,
    evaluatedScore: Int?,
    previewDelta: Int?,
    focusRequester: FocusRequester,
    haptic: HapticFeedback,
    onScoreInputChange: (TextFieldValue) -> Unit,
    onClearInput: () -> Unit,
    onInsertOperator: (Char) -> Unit,
    onApplyChanges: () -> Unit,
    onDismiss: () -> Unit,
    allowNegativeScores: Boolean = true
) {
    // 4. COMPONENTE UI: ALERT DIALOG (Material 3)
    AlertDialog(
        // Callback invocata dal sistema se l'utente tocca lo 'Scrim' (sfondo oscurato) o preme il tasto Back.
        onDismissRequest = onDismiss,
        // icon posiziona un'immagine in alto al centro del popup.
        icon = {
            Icon(
                imageVector = Icons.Filled.Calculate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
        },
        // title è l'intestazione in grassetto.
        title = {
            Text(
                text = stringResource(R.string.titolo_modifica_punteggio), // 🌍 I18N
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        },
        // text è il corpo del messaggio.
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                // ====================================================================
                // 🧠 LEZIONE TEORICA I18N: Stringhe Dinamiche nel Testo Descrittivo
                // ====================================================================
                // Anche qui, nel testo discorsivo, usiamo il placeholder '%s'.
                // Nel file XML: <string name="msg_inserisci_nuovo_punteggio">Inserisci il nuovo punteggio totale per %s:</string>
                // Passiamo il nome del giocatore in modo pulito alla funzione stringResource.
                Text(
                    text = stringResource(R.string.msg_inserisci_nuovo_punteggio, playerName),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // 🧠 STATO ERRORE PUNTEGGI NEGATIVI: evidenziato quando l'impostazione li blocca e il calcolo è < 0
                val isNegativeScoreBlocked = !allowNegativeScores && evaluatedScore != null && evaluatedScore < 0

                // 5. COMPONENTE UI: CAMPO TESTUALE PER ESPRESSIONI A CATENA
                OutlinedTextField(
                    value = scoreInput, // Associa lo stato (TextFieldValue) alla UI
                    onValueChange = onScoreInputChange,
                    isError = isNegativeScoreBlocked,
                    // Binding del FocusRequester al modificatore di questo specifico componente.
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    // Stondatura coerente con i campi di testo (Module style)
                    shape = RoundedCornerShape(12.dp),
                    // singleLine disabilita il comportamento "multiline" (non crea a capo "\n")
                    // ed è propedeutico affinché imeAction venga rispettata dalla tastiera (IME).
                    singleLine = true,
                    // Pulsante rapido di pulizia coerente con la barra di ricerca della Home
                    trailingIcon = {
                        if (scoreInput.text.isNotEmpty()) {
                            ClearInputButton(
                                onClick = onClearInput,
                                contentDescription = stringResource(R.string.btn_cancella),
                                modifier = Modifier.padding(end = 8.dp)
                            )
                        }
                    },
                    // Configurazione dell'Input Method Editor (IME) del sistema Android.
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number, // Forza il layout numerico dell'hardware/software.
                        imeAction = ImeAction.Done          // Setta l'action button della tastiera su "Fatto/Spunta".
                    ),
                    // Intercettazione dell'evento emesso dalla tastiera (quando l'utente preme la Spunta).
                    keyboardActions = KeyboardActions(
                        onDone = { onApplyChanges() }
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                // 6. BARRA UNIFICATA DEI 4 OPERATORI (−, +, ×, ÷) E ANTEPRIMA COMPARATIVA LIVE
                // 🧠 UX DESIGN: Poiché le tastiere numeriche su Android nascondono '+', '×' e '÷',
                // raccogliamo i 4 operatori in un'unica barra segmentata dal tono uniforme e
                // mostriamo subito sotto la transizione "punteggio attuale → punteggio finale ±delta".
                ArithmeticOperatorsRow(
                    buttonHeight = 42.dp,
                    onInsertOperator = onInsertOperator
                )

                Spacer(modifier = Modifier.height(8.dp))

                ScorePreviewCard(
                    currentScore = currentScore,
                    evaluatedScore = evaluatedScore,
                    previewDelta = previewDelta,
                    height = 48.dp,
                    isError = isNegativeScoreBlocked,
                    modifier = Modifier.fillMaxWidth()
                )

                if (isNegativeScoreBlocked) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.msg_punteggio_negativo_disabilitato),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            // Layout orizzontale per i pulsanti (Pattern Material 3: Tasti affiancati a peso uguale)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // OutlinedButton è usato per azioni secondarie/distruttive deboli (Cancel/Annulla).
                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    AutoResizedText(
                        text = stringResource(R.string.btn_annulla),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    ) // 🌍 I18N: Riutilizzo chiave Annulla
                }

                // 🧠 VALIDAZIONE SOGLIA PUNTEGGI NEGATIVI:
                // Se i punteggi negativi sono disabilitati, il pulsante Salva si disattiva se il calcolo risulta < 0.
                val isConfirmEnabled = evaluatedScore != null && (allowNegativeScores || evaluatedScore >= 0)
                Button(
                    enabled = isConfirmEnabled,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        onApplyChanges()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(stringResource(R.string.btn_salva), fontWeight = FontWeight.Bold) // 🌍 I18N: Riutilizzo chiave Salva
                }
            }
        },
        dismissButton = null, // Spegniamo il tasto di default perché abbiamo integrato "Annulla" nella Row
        shape = RoundedCornerShape(24.dp), // Angoli arrotondati dell'intero popup
        containerColor = MaterialTheme.colorScheme.surfaceVariant // 'containerColor' definisce il colore del "corpo" del dialog.
    )
}

/**
 * ====================================================================
 * HELPER PARSER ESPRESSIONI A CATENA (Addizioni, Sottrazioni, Moltiplicazioni e Divisioni)
 * ====================================================================
 * Filtra e normalizza l'input dell'utente ammettendo solo cifre e segni (+, -, ×, ÷),
 * convertendo eventuali caratteri ASCII (*, /, −) nei simboli tipografici standard
 * ed evitando due operatori consecutivi (es. "45+×" viene normalizzato in "45×").
 */
private fun normalizeExpressionInput(raw: String): String {
    val result = StringBuilder()
    for (rawChar in raw) {
        val ch = when (rawChar) {
            '*' -> '×'
            '/' -> '÷'
            '−' -> '-'
            else -> rawChar
        }

        if (ch.isDigit()) {
            result.append(ch)
        } else if (ch in ARITHMETIC_OPERATORS) {
            if (result.isEmpty()) {
                // All'inizio dell'espressione sono ammessi solo i segni unari '+' e '-'
                if (ch == '+' || ch == '-') {
                    result.append(ch)
                }
            } else if (result.last() in ARITHMETIC_OPERATORS) {
                // Se l'unico carattere presente è un segno iniziale, non lo sostituiamo con '×' o '÷'
                if (result.length == 1 && (ch == '×' || ch == '÷')) {
                    continue
                }
                // Sostituisce l'operatore precedente anziché accodarlo
                result.setCharAt(result.length - 1, ch)
            } else {
                result.append(ch)
            }
        }
    }
    return result.toString()
}

/**
 * Valuta un'espressione composta da +, -, × e ÷ rispettando la precedenza standard
 * degli operatori (prima moltiplicazioni e divisioni da sinistra a destra, poi somme e sottrazioni).
 * Se l'utente ha appena digitato un operatore finale in sospeso (es. "45×"), calcola comunque
 * il risultato parziale valido ("45") per mantenere fluida l'anteprima live.
 * Restituisce null se non è presente alcuna cifra valida oppure in caso di divisione per zero.
 */
private fun evaluateChainedExpression(input: String): Int? {
    val cleaned = input.trim().trimEnd('+', '-', '×', '÷')
    if (cleaned.isEmpty()) return null

    // Fase 1: Tokenizzazione in lista di numeri (Long) e operatori (+, -, ×, ÷)
    val numbers = mutableListOf<Long>()
    val operators = mutableListOf<Char>()
    var currentSign = 1L
    var currentNumber = StringBuilder()
    var expectingNumber = true

    for (ch in cleaned) {
        when {
            ch.isDigit() -> {
                currentNumber.append(ch)
                expectingNumber = false
            }
            ch in ARITHMETIC_OPERATORS -> {
                if (expectingNumber) {
                    // Gestisce eventuale segno unario iniziale (+ o -)
                    if (ch == '-') currentSign = -1L
                } else {
                    val value = currentNumber.toString().toLongOrNull() ?: return null
                    numbers.add(currentSign * value)
                    operators.add(ch)
                    currentNumber = StringBuilder()
                    currentSign = 1L
                    expectingNumber = true
                }
            }
        }
    }

    if (currentNumber.isNotEmpty()) {
        val value = currentNumber.toString().toLongOrNull() ?: return null
        numbers.add(currentSign * value)
    }

    if (numbers.isEmpty()) return null

    // Fase 2: Risoluzione prioritaria di moltiplicazioni (×) e divisioni (÷) da sinistra a destra
    val additiveNumbers = mutableListOf(numbers[0])
    val additiveOperators = mutableListOf<Char>()

    for (i in operators.indices) {
        val op = operators[i]
        val nextNum = numbers.getOrNull(i + 1) ?: break
        when (op) {
            '×' -> {
                val prev = additiveNumbers.removeAt(additiveNumbers.lastIndex)
                additiveNumbers.add(prev * nextNum)
            }
            '÷' -> {
                // Protezione contro la divisione per zero
                if (nextNum == 0L) return null
                val prev = additiveNumbers.removeAt(additiveNumbers.lastIndex)
                additiveNumbers.add(prev / nextNum)
            }
            else -> {
                additiveOperators.add(op)
                additiveNumbers.add(nextNum)
            }
        }
    }

    // Fase 3: Risoluzione lineare di addizioni (+) e sottrazioni (-)
    var total = additiveNumbers[0]
    for (i in additiveOperators.indices) {
        val op = additiveOperators[i]
        val nextNum = additiveNumbers.getOrNull(i + 1) ?: break
        total = if (op == '-') total - nextNum else total + nextNum
    }

    return total.coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt()
}