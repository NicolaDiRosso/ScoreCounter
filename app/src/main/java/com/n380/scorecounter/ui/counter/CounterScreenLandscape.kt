package com.n380.scorecounter.ui.counter

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.n380.scorecounter.R
import com.n380.scorecounter.model.Player
import com.n380.scorecounter.ui.common.AutoResizedText
import com.n380.scorecounter.ui.common.formatTime
import com.n380.scorecounter.viewmodel.MatchViewModel

/**
 * ====================================================================
 * SCHERMATA DIDATTICA: CounterScreenLandscape (Segnapunti Orizzontale Rifinito)
 * ====================================================================
 * 🧠 CONCETTI TEORICI CHIAVE DI JETPACK COMPOSE (REATTIVITÀ & CONTRASTO):
 *
 * 1. LARGHEZZA SNELLA DEL PANNELLO CONTROLLI (weight = 0.24f):
 *    Invece di occupare il 30% dello schermo con controlli larghi, la colonna sinistra viene snellita al 24%
 *    per lasciare il **76% della larghezza** alla griglia dei giocatori a destra, evitando troncamenti di testo.
 *
 * 2. RIQUADRO UNIFICATO PER TIMER E INFO CON MATERIAL YOU CONTRAST:
 *    - Il cronometro della durata ed il tasto *Info* sono uniti in un **unico riquadro compatto** (`Card`).
 *    - Usando `secondaryContainer` come sfondo e `onSecondaryContainer` come testo/icona, garantiamo
 *      il **100% di contrasto ed accessibilità WCAG** sia in Tema Chiaro che in Tema Scuro!
 *
 * 3. GRIGLIA ADATTIVA E MULTI-DISPOSITIVO:
 *    - Smartphone landscape: **2 colonne affiancate** che riempiono il 100% dello spazio verticale.
 *    - Tablet landscape: **2, 3 o 4 colonne affiancate** calcolate dinamicamente in base alla larghezza reale,
 *      con modalità espansa verticale (nome sopra, punteggio e comandi sotto) attiva su tutte le colonne.
 * ====================================================================
 */
@Composable
fun CounterScreenLandscape(
    viewModel: MatchViewModel,
    onNavigateToResults: () -> Unit,
    onNavigateHome: () -> Unit,
    showResetDialog: Boolean,
    onShowResetDialogChange: (Boolean) -> Unit,
    showEndMatchDialog: Boolean,
    onShowEndMatchDialogChange: (Boolean) -> Unit,
    showInfoDialog: Boolean,
    onShowInfoDialogChange: (Boolean) -> Unit,
    showScoreHistoryDialog: Boolean,
    onShowScoreHistoryDialogChange: (Boolean) -> Unit,
    showTimerDialog: Boolean,
    onShowTimerDialogChange: (Boolean) -> Unit,
    showDiceDialog: Boolean,
    onShowDiceDialogChange: (Boolean) -> Unit,
    diceResult: Int,
    onDiceResultChange: (Int) -> Unit,
    diceRollCount: Int,
    onDiceRollCountChange: (Int) -> Unit,
    playerForManualEdit: Player?,
    onPlayerForManualEditChange: (Player?) -> Unit,
    // Callback sincrona ereditata da CounterScreen: legge i MutableState dal vivo per bloccare click simultanei
    isAnyDialogOpen: () -> Boolean = { false },
    haptic: HapticFeedback,
    snackbarHostState: SnackbarHostState,
    highlightedPlayerIndex: Int? = null,
    selectedFirstPlayerIndex: Int? = null,
    isRaffleAnimating: Boolean = false,
    onStartRaffle: () -> Unit = {},
    onClearRaffle: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // Calcolo del punteggio rilevante per il leader in base al criterio di vittoria attivo
    val winningScore = if (viewModel.isLowestScoreWins) {
        viewModel.players.minOfOrNull { it.score } ?: 0
    } else {
        viewModel.players.maxOfOrNull { it.score } ?: 0
    }
    val maxScore = viewModel.players.maxOfOrNull { it.score } ?: 0

    Row(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding() // 📸 Protezione hardware fotocamera
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ====================================================================
        // 🏛️ COLONNA DI SINISTRA (0.24f larghezza): TITOLO, TIMER/INFO & AZIONI
        // ====================================================================
        Column(
            modifier = Modifier
                .weight(0.24f) // 🧠 UX FIX: Ridotta larghezza al 24% per allargare la griglia a destra
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // BLOCCO SUPERIORE SCORREVOLE (Titolo, Badge del tempo e Tools)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // TITOLO DELLA SFIDA A LARGHEZZA PIENA PER MASSIMO RESPIRO
                AutoResizedText(
                    text = if (viewModel.matchTitle.isEmpty()) stringResource(R.string.titolo_sfida_default) else viewModel.matchTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 2.dp)
                )

                if (viewModel.targetScore.isNotBlank()) {
                    Text(
                        text = stringResource(R.string.desc_obbiettivo, viewModel.targetScore),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                        modifier = Modifier.padding(start = 2.dp)
                    )
                }

                // ------------------------------------------------------------
                // CARD STRUMENTI (Timer e Dado)
                // ------------------------------------------------------------
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // RIGA SUPERIORE DEGLI STRUMENTI: Tasto Info (metà larghezza) + Badge del tempo di gioco (metà larghezza)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // TASTO INFO (Larghezza dimezzata con weight(1f))
                            FilledTonalButton(
                                onClick = {
                                    if (isAnyDialogOpen()) return@FilledTonalButton
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onShowInfoDialogChange(true)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                contentPadding = PaddingValues(horizontal = 4.dp)
                            ) {
                                Icon(Icons.Filled.Info, null, modifier = Modifier.size(16.dp).padding(end = 4.dp))
                                AutoResizedText(
                                    text = stringResource(R.string.desc_info_icon),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // Pulsante compatto gemello circolare per l'apertura della cronologia punteggi e annulla mossa (abilitato solo se c'è almeno un punto)
                            val isHistoryEnabled = viewModel.scoreActions.isNotEmpty()
                            FilledIconButton(
                                onClick = {
                                    if (isHistoryEnabled && !isAnyDialogOpen()) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onShowScoreHistoryDialogChange(true)
                                    }
                                },
                                enabled = isHistoryEnabled,
                                modifier = Modifier.size(44.dp),
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = if (isHistoryEnabled) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f),
                                    contentColor = if (isHistoryEnabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.38f),
                                    disabledContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f),
                                    disabledContentColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.38f)
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.History,
                                    contentDescription = stringResource(R.string.desc_cronologia_icon),
                                    tint = if (isHistoryEnabled) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.38f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // BADGE TEMPO DI GIOCO (Larghezza dimezzata con weight(1f))
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp).padding(end = 4.dp)
                                    )
                                    // Configurazione delle cifre tabulari (fontFeatureSettings = "tnum")
                                    // Questa proprieta OpenType garantisce che tutte le cifre (0-9) abbiano la stessa identica larghezza fissa.
                                    // In questo modo si evita lo scostamento orizzontale dei numeri e si azzera lo sfarfallio di AutoResizedText.
                                    AutoResizedText(
                                        text = formatTime(viewModel.matchDurationSeconds),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // TASTO TIMER
                        // Verifica isAnyDialogOpen() prima di procedere: se l'utente ha toccato Dado 1ms prima, si ferma subito
                        FilledTonalButton(
                            onClick = {
                                if (isAnyDialogOpen()) return@FilledTonalButton
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onShowTimerDialogChange(true)
                            },
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                            contentPadding = PaddingValues(horizontal = 4.dp), // 🧠 Padding interno ridotto per prevenire tagli di testo in tutte le lingue
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        ) {
                            Icon(Icons.Filled.Timer, null, modifier = Modifier.size(16.dp).padding(end = 4.dp))
                            AutoResizedText(
                                text = stringResource(R.string.btn_timer),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // 🧠 STRUMENTI AFFIANCATI (DADO & SORTEGGIO SU UN'UNICA RIGA)
                        // Disponiamo Dado e Sorteggio affiancati su un'unica riga subito sotto il Timer
                        // per mantenere intatta la struttura e non comprimere i pulsanti Azzera e Concludi in basso.
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // TASTO DADO
                            // Verifica isAnyDialogOpen() prima di procedere: se l'utente ha toccato Timer 1ms prima, si ferma subito
                            FilledTonalButton(
                                onClick = {
                                    if (isAnyDialogOpen()) return@FilledTonalButton
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onDiceResultChange((1..viewModel.diceSides).random())
                                    onDiceRollCountChange(diceRollCount + 1)
                                    onShowDiceDialogChange(true)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                contentPadding = PaddingValues(horizontal = 4.dp), // 🧠 Padding interno ridotto per adattare AutoResizedText
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            ) {
                                Icon(Icons.Filled.Casino, null, modifier = Modifier.size(16.dp).padding(end = 4.dp))
                                AutoResizedText(
                                    text = stringResource(R.string.btn_dado),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // TASTO TURNO: Per la scelta casuale del primo giocatore che inizia la partita
                            FilledTonalButton(
                                onClick = {
                                    if (isAnyDialogOpen()) return@FilledTonalButton
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onStartRaffle()
                                },
                                enabled = viewModel.players.size >= 2 && !isRaffleAnimating,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                contentPadding = PaddingValues(horizontal = 4.dp), // 🧠 Padding interno ridotto per adattare AutoResizedText
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            ) {
                                Icon(Icons.Filled.Shuffle, null, modifier = Modifier.size(16.dp).padding(end = 4.dp))
                                AutoResizedText(
                                    text = stringResource(R.string.btn_sorteggio),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // ------------------------------------------------------------
            // AZIONI PARTITA IMPILATE IN BASSO (Azzera & Concludi)
            // ------------------------------------------------------------
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // TASTO AZZERA
                OutlinedButton(
                    onClick = {
                        if (viewModel.isNavigationLocked || isAnyDialogOpen()) return@OutlinedButton
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDiceRollCountChange(diceRollCount + 1)
                        if (viewModel.confirmQuickActions) {
                            onShowResetDialogChange(true)
                        } else {
                            viewModel.resetScoresWithUndo()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f))
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 4.dp).size(18.dp)
                    )
                    AutoResizedText(
                        text = stringResource(R.string.btn_azzera),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                // TASTO CONCLUDI / FINE MATCH
                Button(
                    enabled = viewModel.canEndMatch,
                    onClick = {
                        if (viewModel.isNavigationLocked || isAnyDialogOpen()) return@Button
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (viewModel.confirmQuickActions) {
                            viewModel.pauseTimer()
                            onShowEndMatchDialogChange(true)
                        } else {
                            if (viewModel.lockNavigation()) {
                                viewModel.pauseTimer()
                                viewModel.saveCurrentMatch()
                                onNavigateToResults()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = if (viewModel.canEndMatch) 6.dp else 0.dp
                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Flag,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 4.dp).size(18.dp)
                    )
                    AutoResizedText(
                        text = stringResource(R.string.btn_fine_match),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // ====================================================================
        // 📋 PANNELLO DI DESTRA (0.76f larghezza): TAVOLO RESPONSIVO ADATTIVO
        // ====================================================================
        Card(
            modifier = Modifier
                .weight(0.76f) // 🧠 Allargato al 76% per dare massimo respiro e armonia al tavolo
                .fillMaxHeight(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
        ) {
            // 🧠 LOGICA DIDATTICA (Ordinamento Dinamico Classifica):
            // Verifichiamo se l'impostazione "Ordinamento dinamico classifica" è attiva:
            // 1. Ordine discendente per punteggio (compareByDescending { it.score })
            // 2. A parità di punteggio, l'ultimo ad aver segnato sale in cima (thenByDescending { it.lastScoreUpdateTime })
            val displayedPlayers = if (viewModel.dynamicLeaderboardSorting) {
                viewModel.players.sortedWith(
                    if (viewModel.isLowestScoreWins) {
                        compareBy<Player> { it.score }
                            .thenByDescending { it.lastScoreUpdateTime }
                    } else {
                        compareByDescending<Player> { it.score }
                            .thenByDescending { it.lastScoreUpdateTime }
                    }
                )
            } else {
                viewModel.players
            }

            val tablePadding = 12.dp // Margine perimetrale uniforme sui 4 lati del tavolo da gioco
            val spacingBetweenCards = 10.dp // Spaziatura uniforme tra le varie card e righe

            // 🧠 ARCHITETTURA RESPONSIVA ADATTIVA (BoxWithConstraints):
            // Misuriamo l'altezza e la larghezza reali a disposizione all'interno del tavolo.
            // Calcoliamo dinamicamente colonne, righe e altezza disponibile per riempire il 100%
            // dello spazio senza lasciare vuoti inferiori finché ogni riga rispetta la soglia minima.
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(tablePadding)
            ) {
                val availableWidth = maxWidth
                val availableHeight = maxHeight
                val playerCount = displayedPlayers.size

                // 🧠 DISTINZIONE SMARTPHONE LANDSCAPE vs TABLET LANDSCAPE:
                // Su smartphone landscape l'altezza utile del tavolo è < 450.dp (tipicamente 330-410.dp),
                // mentre su tablet landscape sia la larghezza (>= 680.dp) che l'altezza (>= 450.dp) sono ampie.
                // In questo modo manteniamo invariato al 100% il comportamento su smartphone e ottimizziamo
                // le griglie multi-colonna su tablet (2, 3 o 4 colonne con nome posizionato sopra il punteggio).
                val isTabletLandscape = availableWidth >= 680.dp && availableHeight >= 450.dp

                val numColumns = when {
                    playerCount <= 1 -> 1
                    isTabletLandscape && availableWidth >= 900.dp && playerCount >= 7 -> 4
                    isTabletLandscape && availableWidth >= 680.dp && playerCount >= 5 -> 3
                    else -> 2
                }

                // 🧠 CALCOLO DEL NUMERO DI RIGHE E DELL'ALTEZZA DISPONIBILE PER CIASCUNA RIGA:
                val numRows = if (playerCount > 0) (playerCount + numColumns - 1) / numColumns else 0
                val totalSpacing = spacingBetweenCards * (numRows - 1).coerceAtLeast(0)
                val rowHeight = if (numRows > 0) (availableHeight - totalSpacing) / numRows else availableHeight
                val columnWidth = if (numColumns > 0) {
                    (availableWidth - spacingBetweenCards * (numColumns - 1).coerceAtLeast(0)) / numColumns
                } else {
                    availableWidth
                }

                // 🧠 SOGLIE DINAMICHE ESPANSA vs COMPATTA:
                // - rowHeight >= 110.dp e columnWidth >= 170.dp -> Modalità Espansa a due fasce (nome sopra, comandi sotto)
                // - rowHeight in 50..109.dp -> Modalità Compatta scalabile che riempie tutta l'altezza (smartphone landscape 5-8 giocatori)
                // - rowHeight < 50.dp -> Soglia minima superata: scorrimento fluido con altezza minima garantita
                val minExpandedCardHeight = 110.dp
                val minCompactCardHeight = 50.dp

                val isExpandedMode = rowHeight >= minExpandedCardHeight && columnWidth >= 170.dp
                val fitsWithoutScroll = playerCount > 0 && rowHeight >= minCompactCardHeight

                if (fitsWithoutScroll) {
                    // 🌟 DISTRIBUZIONE UNIFORME DELLO SPAZIO (ZERO VUOTI INFERIORI):
                    // Suddividiamo i giocatori in blocchi di righe (`chunked(numColumns)`).
                    // Assegnando `Modifier.weight(1f)` a ogni riga, queste occupano esattamente
                    // tutta l'altezza del tavolo, espandendosi proporzionalmente ed eliminando il vuoto inferiore.
                    val playerRows = displayedPlayers.chunked(numColumns)

                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(spacingBetweenCards)
                    ) {
                        playerRows.forEach { rowPlayers ->
                            val rowModifier = if (playerCount == 1) {
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 130.dp, max = 240.dp)
                            } else {
                                Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            }

                            Row(
                                modifier = rowModifier,
                                horizontalArrangement = Arrangement.spacedBy(spacingBetweenCards)
                            ) {
                                rowPlayers.forEach { player ->
                                    key(player.name) {
                                        val isLeader = if (viewModel.isLowestScoreWins) player.score == winningScore else (winningScore > 0 && player.score == winningScore)
                                        val playerIndex = viewModel.players.indexOf(player)
                                        val isRaffleHighlighted = (highlightedPlayerIndex != null && highlightedPlayerIndex == playerIndex)
                                        val showStartBadge = (!isRaffleAnimating && selectedFirstPlayerIndex != null && selectedFirstPlayerIndex == playerIndex)

                                        PlayerScoreCard(
                                            player = player,
                                            isLeader = isLeader,
                                            isRaffleHighlighted = isRaffleHighlighted,
                                            showStartBadge = showStartBadge,
                                            isScoreButtonsEnabled = !isRaffleAnimating,
                                            positiveStep = viewModel.longPressPositiveStep,
                                            negativeStep = viewModel.longPressNegativeStep,
                                            totalPlayers = playerCount,
                                            isExpandedMode = isExpandedMode,
                                            // Propaga l'impostazione punteggi negativi per disabilitare il tasto '-' a 0 se disattivata
                                            allowNegativeScores = viewModel.allowNegativeScores,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight(),
                                            onScoreChange = { amount ->
                                                onClearRaffle()
                                                viewModel.updatePlayerScore(player, amount)
                                            },
                                            onScoreClick = {
                                                if (!isAnyDialogOpen()) {
                                                    onPlayerForManualEditChange(player)
                                                }
                                            },
                                            onCardClick = { onClearRaffle() }
                                        )
                                    }
                                }

                                // 🧠 BILANCIAMENTO VISIVO PER RIGHE INCOMPLETE:
                                // Se l'ultima riga ha meno partecipanti rispetto al numero di colonne (es. 3 giocatori in 2 colonne o 7 in 4 colonne),
                                // inseriamo uno o più Spacer con weight(1f) per mantenere le colonne simmetriche
                                // evitando che l'ultima card diventi sproporzionatamente larga.
                                repeat(numColumns - rowPlayers.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                } else {
                    // 📊 SCORRIMENTO DINAMICO AD ALTA DENSITÀ CON ALTEZZA MINIMA GARANTITA:
                    // Su tablet landscape manteniamo comunque la modalità espansa (nome sopra il punteggio)
                    // con altezza minima 116.dp per evitare che le colonne multiple schiaccino i nomi.
                    val useExpandedInGrid = isTabletLandscape
                    val gridMinItemHeight = if (useExpandedInGrid) 116.dp else 54.dp

                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 200.dp),
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(spacingBetweenCards),
                        verticalArrangement = Arrangement.spacedBy(spacingBetweenCards)
                    ) {
                        items(
                            items = displayedPlayers,
                            key = { player -> player.name }
                        ) { player ->
                            val isLeader = if (viewModel.isLowestScoreWins) player.score == winningScore else (winningScore > 0 && player.score == winningScore)
                            val playerIndex = viewModel.players.indexOf(player)
                            val isRaffleHighlighted = (highlightedPlayerIndex != null && highlightedPlayerIndex == playerIndex)
                            val showStartBadge = (!isRaffleAnimating && selectedFirstPlayerIndex != null && selectedFirstPlayerIndex == playerIndex)

                            PlayerScoreCard(
                                player = player,
                                isLeader = isLeader,
                                isRaffleHighlighted = isRaffleHighlighted,
                                showStartBadge = showStartBadge,
                                isScoreButtonsEnabled = !isRaffleAnimating,
                                positiveStep = viewModel.longPressPositiveStep,
                                negativeStep = viewModel.longPressNegativeStep,
                                totalPlayers = displayedPlayers.size,
                                isExpandedMode = useExpandedInGrid,
                                // Propaga l'impostazione punteggi negativi per disabilitare il tasto '-' a 0 se disattivata
                                allowNegativeScores = viewModel.allowNegativeScores,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = gridMinItemHeight),
                                onScoreChange = { amount ->
                                    onClearRaffle()
                                    viewModel.updatePlayerScore(player, amount)
                                },
                                onScoreClick = {
                                    if (!isAnyDialogOpen()) {
                                        onPlayerForManualEditChange(player)
                                    }
                                },
                                onCardClick = { onClearRaffle() }
                            )
                        }
                    }
                }
            }
        }
    }
}