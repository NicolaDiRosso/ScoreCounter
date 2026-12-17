package com.n380.scorecounter.ui.stats

import android.content.res.Configuration
import androidx.compose.animation.* // Per AnimatedVisibility e transizioni
import androidx.compose.animation.core.* // Strumenti per animazioni e rotazioni
import androidx.compose.foundation.BorderStroke // Per i bordi del dock e delle card
import androidx.compose.foundation.clickable // Per rendere le card interattive
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType // Per il feedback tattile al click
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource // Import fondamentale per la lettura dei dizionari XML
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.n380.scorecounter.R // Import per accedere agli ID delle risorse del progetto
import com.n380.scorecounter.model.calculateHeadToHeadStats
import com.n380.scorecounter.model.extractAvailableVsPlayers
import com.n380.scorecounter.model.findMostFrequentPair
import com.n380.scorecounter.model.getHistoricalCecchino
import com.n380.scorecounter.model.getHistoricalDiesel
import com.n380.scorecounter.model.getHistoricalDittatore
import com.n380.scorecounter.model.getHistoricalFenice
import com.n380.scorecounter.model.getHistoricalGambero
import com.n380.scorecounter.model.getHistoricalLumaca
import com.n380.scorecounter.model.getHistoricalPredatore
import com.n380.scorecounter.model.getHistoricalTestaATesta
import com.n380.scorecounter.model.getWinnerFormattedNames
import com.n380.scorecounter.model.getWinnerNames
import com.n380.scorecounter.ui.common.AutoResizedText
import com.n380.scorecounter.ui.common.ExpandableChevronBadge
import com.n380.scorecounter.ui.common.formatDate // Per mostrare la data nelle card espanse
import com.n380.scorecounter.ui.common.formatTime
import com.n380.scorecounter.viewmodel.MatchViewModel

/**
- ====================================================================
- SCHERMATA DELLE STATISTICHE GLOBALI (Data Analysis)
- Questa schermata analizza l'intero database dello storico per estrarre curiosità e record.
- ====================================================================
 */
@Composable
fun GlobalStatsScreen(
    viewModel: MatchViewModel,
    onNavigateBack: () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    // ====================================================================
    // FIX BUG: PREVENZIONE DOPPIO CLICK (Debounce)
    // ====================================================================
    // TEORIA COMPOSE: 'remember' dice a Compose di non dimenticarsi questo valore
    // quando la UI si ricarica (Recomposition). 'mutableStateOf' crea un contenitore
    // reattivo. Parte da 'false' (non ho ancora cliccato).
    var isClosing by remember { mutableStateOf(false) }

    // ====================================================================
    // STATI DI ESPANSIONE PER LE CARD (UX simile alla Home)
    // ====================================================================
    // Questi stati controllano se le card dei record mostrano solo un riassunto
    // o se si espandono per mostrare il titolo completo, la descrizione e la data della partita.
    var isExpRecord by remember { mutableStateOf(false) }
    var isExpInfinita by remember { mutableStateOf(false) }
    var isExpDittatore by remember { mutableStateOf(false) }
    var isExpPiromane by remember { mutableStateOf(false) }
    var isExpSniper by remember { mutableStateOf(false) }
    var isExpCrab by remember { mutableStateOf(false) }
    var isExpPhoenix by remember { mutableStateOf(false) }
    var isExpDictator by remember { mutableStateOf(false) }
    var isExpPredator by remember { mutableStateOf(false) }
    var isExpNeckAndNeck by remember { mutableStateOf(false) }
    var isExpSnail by remember { mutableStateOf(false) }
    var isExpDiesel by remember { mutableStateOf(false) }

    // ====================================================================
    // ---> LA LOGICA DEI CALCOLI (MATEMATICA DIETRO LE QUINTE) <---
    // Qui usiamo le funzioni "Collection" di Kotlin per analizzare l'intero Database (history).
    // 🧠 FIX PERFORMANCE ANIMAZIONI: Avvolgiamo i calcoli in `remember` così espandere o
    // chiudere una card non riscansiona tutto lo storico sul thread UI ad ogni tap!
    // ====================================================================

    // 1. PARTITE TOTALI: Semplicemente la dimensione (size) della lista dello storico.
    // '.size' conta semplicemente quanti elementi (partite) ci sono nella lista dello storico.
    val totalMatches = viewModel.history.size

    // 2. TEMPO TOTALE GIOCATO:
    // '.sumOf' scorre automaticamente tutte le partite, prende la variabile 'durationSeconds'
    // di ognuna di esse e le somma tutte insieme in un colpo solo.
    val totalSeconds = remember(viewModel.history, viewModel.history.size) {
        viewModel.history.sumOf { it.durationSeconds }
    }

    // 3. CAMPIONE ASSOLUTO (Chi ha vinto più partite in assoluto?):
    // 🧠 GESTIONE PAREGGIO: Con flatMap { it.getWinnerNames() }, in caso di pareggio a pari merito
    // ogni vincitore riceve correttamente +1 vittoria nelle statistiche globali.
    val winsMap = remember(viewModel.history, viewModel.history.size) {
        viewModel.history.flatMap { it.getWinnerNames() }.groupingBy { it }.eachCount()
    }
    val maxWins = remember(winsMap) { winsMap.values.maxOrNull() ?: 0 }
    val bestPlayer = remember(winsMap) { winsMap.maxByOrNull { it.value } }
    val bestPlayerNames = remember(winsMap, maxWins) {
        if (maxWins > 0) {
            winsMap.filterValues { it == maxWins }.keys.joinToString(", ")
        } else null
    }

    // 4. RECORD DI PUNTI (Il punteggio più alto mai registrato da un vincitore):
    // maxByOrNull scansiona tutto lo storico e trova LA PARTITA in cui 'winningScore' era il più alto in assoluto.
    val highestScoreRecord = remember(viewModel.history, viewModel.history.size) {
        viewModel.history.filter { !it.isLowestScoreWins }.maxByOrNull { it.winningScore }
    }

    // 5. LA PARTITA INFINITA (La partita più lunga in assoluto)
    // 1. filter: Filtriamo lo storico tenendo SOLO le partite che hanno almeno 1 secondo (ignoriamo quelle finite subito).
    // 2. maxByOrNull: Tra queste, troviamo quella con il numero di 'durationSeconds' più alto in assoluto!
    val longestMatch = remember(viewModel.history, viewModel.history.size) {
        viewModel.history.filter { it.durationSeconds > 0 }.maxByOrNull { it.durationSeconds }
    }

    // 6. IL DITTATORE (Vittoria col maggior distacco)
    // 1. Filtriamo le partite tenendo solo quelle che hanno almeno 2 giocatori.
    // 2. maxByOrNull calcola la differenza (distacco) tra il 1° e il 2° classificato e trova il valore più alto!
    val dictatorMatch = remember(viewModel.history, viewModel.history.size) {
        viewModel.history
            .filter { it.allPlayers.size >= 2 }
            .maxByOrNull { match ->
                if (match.isLowestScoreWins) {
                    match.allPlayers[1].score - match.allPlayers[0].score
                } else {
                    match.allPlayers[0].score - match.allPlayers[1].score
                }
            }
    }

    val dictatorMargin = remember(dictatorMatch) {
        if (dictatorMatch != null) {
            if (dictatorMatch.isLowestScoreWins) {
                dictatorMatch.allPlayers[1].score - dictatorMatch.allPlayers[0].score
            } else {
                dictatorMatch.allPlayers[0].score - dictatorMatch.allPlayers[1].score
            }
        } else 0
    }

    // ====================================================================
    // ---> 7. IL PIROMANE (Più combo "On Fire" in assoluto) <---
    // ====================================================================
    // 1. Creiamo una lista piatta di TUTTI i giocatori che sono mai esistiti in ogni partita dello storico
    val allHistoricalPlayers = remember(viewModel.history, viewModel.history.size) {
        viewModel.history.flatMap { it.allPlayers }
    }

    // 2. Raggruppiamo per nome e sommiamo tutti i loro 'fireComboCount'
    val fireStatsMap = remember(allHistoricalPlayers) {
        allHistoricalPlayers
            .groupBy { it.name } // Raggruppiamo (in cassetti) tutti i dati delle partite di un giocatore per il suo nome
            .mapValues { entry -> entry.value.sumOf { it.fireComboCount } }
    }

    // 3. Troviamo chi ha il totale più alto (Il Piromane Supremo)
    val topArsonist = remember(fireStatsMap) {
        fireStatsMap.maxByOrNull { it.value }
    }

    // ====================================================================
    // ---> I RECORD GLOBALI DEI PREMI <---
    // ====================================================================
    // mapNotNull estrae i premi dalle partite ma scarta automaticamente
    // e silenziosamente tutte le partite in cui il premio non c'era (null).
    // Dopodiché, maxByOrNull trova la partita in cui il punteggio di quel premio è stato il più alto in assoluto!
    val globalSniper = remember(viewModel.history, viewModel.history.size) {
        viewModel.history
            .mapNotNull { match -> match.getHistoricalCecchino()?.let { Triple(match, it.first, it.second) } }
            .maxByOrNull { it.third } // it.third è il punteggio del salto
    }

    val globalCrab = remember(viewModel.history, viewModel.history.size) {
        viewModel.history
            .mapNotNull { match -> match.getHistoricalGambero()?.let { Triple(match, it.first, it.second) } }
            .maxByOrNull { it.third } // it.third sono i punti persi
    }

    val globalPhoenix = remember(viewModel.history, viewModel.history.size) {
        viewModel.history
            .mapNotNull { match -> match.getHistoricalFenice()?.let { Triple(match, it.first, it.second) } }
            .maxByOrNull { it.third } // it.third sono i punti recuperati
    }

    val globalDictator = remember(viewModel.history, viewModel.history.size) {
        viewModel.history
            .mapNotNull { match -> match.getHistoricalDittatore()?.let { Triple(match, it.first, it.second) } }
            .maxByOrNull { it.third }
    }

    val globalPredator = remember(viewModel.history, viewModel.history.size) {
        viewModel.history
            .mapNotNull { match -> match.getHistoricalPredatore()?.let { Triple(match, it.first, it.second) } }
            .maxByOrNull { it.third }
    }

    val globalNeckAndNeck = remember(viewModel.history, viewModel.history.size) {
        viewModel.history
            .mapNotNull { match -> match.getHistoricalTestaATesta()?.let { Triple(match, it.first, it.second) } }
            .maxByOrNull { it.second.score } // Restituisce quello col punteggio complessivo più alto
    }

    val globalSnail = remember(viewModel.history, viewModel.history.size) {
        viewModel.history
            .mapNotNull { match -> match.getHistoricalLumaca()?.let { Triple(match, it.first, it.second) } }
            .minByOrNull { it.third } // Per la lumaca cerchiamo il minimo numero di variazioni
    }

    val globalDiesel = remember(viewModel.history, viewModel.history.size) {
        viewModel.history
            .mapNotNull { match -> match.getHistoricalDiesel()?.let { Triple(match, it.first, it.second) } }
            .maxByOrNull { it.third }
    }

    // ====================================================================
    // STATO SCHEDA ATTIVA (0 = Generali, 1 = Confronto VS) E SFIDANTI
    // ====================================================================
    // 🧠 TEORIA COMPOSE (State Hoisting & Sopravvivenza alla Rotazione):
    // Dichiarando questi stati in cima a GlobalStatsScreen (prima del bivio
    // Portrait / Landscape), se ruoti il telefono mentre consulti un confronto VS
    // Compose mantiene sia la scheda attiva sia i due giocatori selezionati!
    var selectedTabIndex by remember { mutableIntStateOf(0) }

    // 🧠 OTTIMIZZAZIONE CON `remember(key)`:
    // Ricalcola la lista dei giocatori disponibili solo se cambia il numero di partite nello storico.
    val availableVsPlayers = remember(viewModel.history.size) {
        extractAvailableVsPlayers(viewModel.history)
    }

    // Calcola la coppia che ha disputato il maggior numero di sfide insieme
    // per garantire una schermata iniziale subito significativa e senza stati vuoti
    val defaultVsPair = remember(viewModel.history.size, availableVsPlayers) {
        findMostFrequentPair(viewModel.history, availableVsPlayers)
    }

    var selectedPlayer1 by remember(defaultVsPair) {
        mutableStateOf(defaultVsPair?.first)
    }
    var selectedPlayer2 by remember(defaultVsPair) {
        mutableStateOf(defaultVsPair?.second)
    }

    // Ricalcola le statistiche incrociate solo quando cambia uno dei due sfidanti o lo storico
    val vsStats = remember(selectedPlayer1, selectedPlayer2, viewModel.history.size) {
        val p1 = selectedPlayer1
        val p2 = selectedPlayer2
        if (p1 != null && p2 != null) {
            calculateHeadToHeadStats(p1, p2, viewModel.history)
        } else null
    }

    // --------------------------------------------------------------------
    // RILEVAMENTO ORIENTAMENTO SCHERMO (RESPONSIVE ROUTING)
    // --------------------------------------------------------------------
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    if (isLandscape) {
        // ====================================================================
        // ORIENTAMENTO ORIZZONTALE (LANDSCAPE) -> DELEGATO A GlobalStatsScreenLandscape.kt
        // ====================================================================
        GlobalStatsScreenLandscape(
            viewModel = viewModel,
            onNavigateBack = onNavigateBack,
            selectedTabIndex = selectedTabIndex,
            onTabSelected = { selectedTabIndex = it },
            availableVsPlayers = availableVsPlayers,
            selectedPlayer1 = selectedPlayer1,
            onPlayer1Selected = { selectedPlayer1 = it },
            selectedPlayer2 = selectedPlayer2,
            onPlayer2Selected = { selectedPlayer2 = it },
            vsStats = vsStats
        )
    } else {
        // ====================================================================
        // ORIENTAMENTO VERTICALE (PORTRAIT) -> SCAFFOLD STANDARD
        // ====================================================================
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            // Usiamo il nostro solito trucco per far vedere il pattern di icone sullo sfondo!
            containerColor = Color.Transparent,

            // ====================================================================
            // NUOVO DOCK INFERIORE (Esattamente uguale a HomeScreen)
            // ====================================================================
            bottomBar = {
                Surface(
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.95f),
                    // FIX GEOMETRICO: ARROTONDAMENTO PARZIALE
                    // Usiamo topStart e topEnd a 24.dp per creare la curva morbida solo in alto.
                    // Permette al dock di "incollarsi" perfettamente alla base dello schermo.
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            // PROTEZIONE DI SISTEMA: navigationBarsPadding()
                            // "spinge" in alto il contenuto interno solo di quel tanto che basta per
                            // non finire sotto la barra di navigazione di Android.
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                    ) {
                        // ====================================================================
                        // --- BOTTONE DI CHIUSURA (Estetica Nuova Sfida della Home) ---
                        // ====================================================================
                        Button(
                            onClick = {
                                // FIX BUG: PREVENZIONE DOPPIO CLICK (Debounce)
                                if (!isClosing) {
                                    isClosing = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onNavigateBack()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp),
                            shape = RoundedCornerShape(20.dp),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.desc_chiudi_icon),
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .size(28.dp)
                            )
                            Text(
                                text = stringResource(R.string.btn_chiudi_statistiche),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->

            // FIX ARCHITETTURALE: Scroll del Contenuto vs Scroll della Pagina
            // L'intestazione e il selettore a schede restano FISSI in alto, mentre scorre il tavolo.
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp)
            ) {
                // ==============================================================
                // ---> INTESTAZIONE DELLA PAGINA (Fissa in alto) <---
                // ==============================================================
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(R.string.titolo_statistiche_partite),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // ====================================================================
                // ---> SELETTORE A SCHEDE CENTRATO SOTTO IL TITOLO (Generali vs VS) <---
                // ====================================================================
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SegmentedButton(
                            selected = selectedTabIndex == 0,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                selectedTabIndex = 0
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                        ) {
                            AutoResizedText(
                                text = stringResource(R.string.tab_statistiche_generali),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        SegmentedButton(
                            selected = selectedTabIndex == 1,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                selectedTabIndex = 1
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                        ) {
                            AutoResizedText(
                                text = stringResource(R.string.tab_confronto_vs),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                // ====================================================================
                // ---> IL TAVOLO DELLE STATISTICHE <---
                // ====================================================================
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(bottom = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    // 🧠 TRANSIZIONE A SCORRIMENTO ORIZZONTALE (Slide In/Out)
                    AnimatedContent(
                        targetState = selectedTabIndex,
                        transitionSpec = {
                            if (targetState > initialState) {
                                slideInHorizontally(
                                    initialOffsetX = { fullWidth -> fullWidth },
                                    animationSpec = tween(300, easing = FastOutSlowInEasing)
                                ) + fadeIn(animationSpec = tween(300)) togetherWith
                                        slideOutHorizontally(
                                            targetOffsetX = { fullWidth -> -fullWidth },
                                            animationSpec = tween(300, easing = FastOutSlowInEasing)
                                        ) + fadeOut(animationSpec = tween(300))
                            } else {
                                slideInHorizontally(
                                    initialOffsetX = { fullWidth -> -fullWidth },
                                    animationSpec = tween(300, easing = FastOutSlowInEasing)
                                ) + fadeIn(animationSpec = tween(300)) togetherWith
                                        slideOutHorizontally(
                                            targetOffsetX = { fullWidth -> fullWidth },
                                            animationSpec = tween(300, easing = FastOutSlowInEasing)
                                        ) + fadeOut(animationSpec = tween(300))
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                        label = "GlobalStatsTabTransition"
                    ) { tab ->
                        if (tab == 1) {
                            // Vista dedicata al confronto diretto testa a testa tra due giocatori
                            VsComparisonContent(
                                availablePlayers = availableVsPlayers,
                                selectedPlayer1 = selectedPlayer1,
                                onPlayer1Selected = { selectedPlayer1 = it },
                                selectedPlayer2 = selectedPlayer2,
                                onPlayer2Selected = { selectedPlayer2 = it },
                                stats = vsStats
                            )
                        } else {
                            // 🧠 OTTIMIZZAZIONE LAZYCOLUMN:
                            // Ogni card è un `item` indipendente anziché un blocco unico: Compose
                            // misura e disegna solo le card visibili, rendendo lo scroll fluido a 120 FPS.
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // ==============================================================
                                // --- 1. IL CAMPIONE ASSOLUTO (Componente dedicato ChampionHeroCard) ---
                                // ==============================================================
                                item(key = "campione_assoluto") {
                                    ChampionHeroCard(
                                        bestPlayerNames = bestPlayerNames,
                                        winsCount = bestPlayer?.value ?: 0,
                                        isCompact = false
                                    )
                                }

                                // ==============================================================
                                // --- 2. RIEPILOGO GENERALE (Partite e Tempo) ---
                                // ==============================================================
                                item(key = "riepilogo_generale") {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surface
                                        ),
                                        shape = RoundedCornerShape(20.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                        )
                                    ) {
                                        Column(modifier = Modifier.padding(18.dp)) {
                                            Text(
                                                text = stringResource(R.string.titolo_riepilogo_generale),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )

                                            Spacer(modifier = Modifier.height(12.dp))

                                            // Riga Partite Giocate
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .padding(end = 12.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Style,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    AutoResizedText(
                                                        text = stringResource(R.string.label_partite_giocate),
                                                        style = MaterialTheme.typography.bodyLarge,
                                                        modifier = Modifier.padding(start = 10.dp)
                                                    )
                                                }
                                                MetricPillBadge(text = "$totalMatches")
                                            }

                                            HorizontalDivider(
                                                modifier = Modifier.padding(vertical = 12.dp),
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                            )

                                            // Riga Tempo Totale Giocato
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .padding(end = 12.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Timer,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    AutoResizedText(
                                                        text = stringResource(R.string.label_tempo_giocato),
                                                        style = MaterialTheme.typography.bodyLarge,
                                                        modifier = Modifier.padding(start = 10.dp)
                                                    )
                                                }
                                                MetricPillBadge(text = formatTime(totalSeconds))
                                            }
                                        }
                                    }
                                }

                                // ==============================================================
                                // --- 3. IL RECORD DI PUNTI ---
                                // ==============================================================
                                item(key = "record_punti") {
                                    UnifiedGlobalStatCard(
                                        title = stringResource(R.string.titolo_record_punti),
                                        isExpanded = isExpRecord,
                                        onToggleExpand = if (highestScoreRecord != null) {
                                            { isExpRecord = !isExpRecord }
                                        } else null,
                                        primaryValue = highestScoreRecord?.getWinnerFormattedNames(),
                                        subtitle = highestScoreRecord?.let {
                                            stringResource(R.string.label_in_partita, it.title)
                                        },
                                        metricText = highestScoreRecord?.let {
                                            "${it.winningScore}${stringResource(R.string.suffix_pt)}"
                                        },
                                        expandedDescription = stringResource(R.string.desc_record_punti),
                                        expandedDateText = highestScoreRecord?.let {
                                            stringResource(
                                                R.string.label_data_record,
                                                formatDate(it.timestamp)
                                            )
                                        },
                                        emptyMessage = stringResource(R.string.msg_nessun_record)
                                    )
                                }

                                // ==============================================================
                                // --- 4. LA PARTITA INFINITA ---
                                // ==============================================================
                                item(key = "partita_infinita") {
                                    UnifiedGlobalStatCard(
                                        title = stringResource(R.string.titolo_partita_infinita),
                                        isExpanded = isExpInfinita,
                                        onToggleExpand = if (longestMatch != null) {
                                            { isExpInfinita = !isExpInfinita }
                                        } else null,
                                        primaryValue = longestMatch?.title,
                                        subtitle = longestMatch?.let {
                                            stringResource(
                                                R.string.label_vinta_da,
                                                it.getWinnerFormattedNames()
                                            )
                                        },
                                        metricText = longestMatch?.let {
                                            formatTime(it.durationSeconds)
                                        },
                                        expandedDateText = longestMatch?.let {
                                            stringResource(
                                                R.string.label_giocata_il,
                                                formatDate(it.timestamp)
                                            )
                                        },
                                        emptyMessage = stringResource(R.string.msg_nessuna_partita_cronometrata)
                                    )
                                }

                                // ==============================================================
                                // --- 5. IL DITTATORE (Maggior Distacco) ---
                                // ==============================================================
                                item(key = "dittatore_distacco") {
                                    val hasDictator = dictatorMatch != null && dictatorMargin > 0
                                    UnifiedGlobalStatCard(
                                        title = stringResource(R.string.titolo_dittatore),
                                        isExpanded = isExpDittatore,
                                        onToggleExpand = if (hasDictator) {
                                            { isExpDittatore = !isExpDittatore }
                                        } else null,
                                        primaryValue = if (hasDictator) {
                                            dictatorMatch?.getWinnerFormattedNames()
                                        } else null,
                                        subtitle = if (hasDictator) {
                                            dictatorMatch?.let {
                                                stringResource(R.string.label_ha_dominato_in, it.title)
                                            }
                                        } else null,
                                        metricText = if (hasDictator) {
                                            val sign = if (dictatorMatch?.isLowestScoreWins == true) "-" else "+"
                                            "$sign$dictatorMargin${stringResource(R.string.suffix_pt)}"
                                        } else null,
                                        metricSubLabel = if (hasDictator) {
                                            stringResource(R.string.label_dal_secondo_posto)
                                        } else null,
                                        expandedDateText = if (hasDictator) {
                                            dictatorMatch?.let {
                                                stringResource(
                                                    R.string.label_data_dominio,
                                                    formatDate(it.timestamp)
                                                )
                                            }
                                        } else null,
                                        emptyMessage = stringResource(R.string.msg_nessun_dominio)
                                    )
                                }

                                // ==============================================================
                                // --- 6. IL PIROMANE (Record Combo On Fire) ---
                                // ==============================================================
                                item(key = "piromane") {
                                    val hasArsonist = topArsonist != null && topArsonist.value > 0
                                    UnifiedGlobalStatCard(
                                        title = stringResource(R.string.titolo_piromane),
                                        isExpanded = isExpPiromane,
                                        onToggleExpand = if (hasArsonist) {
                                            { isExpPiromane = !isExpPiromane }
                                        } else null,
                                        primaryValue = if (hasArsonist) topArsonist?.key else null,
                                        subtitle = if (hasArsonist) {
                                            stringResource(R.string.desc_piromane)
                                        } else null,
                                        metricText = if (hasArsonist) "${topArsonist?.value}" else null,
                                        metricSubLabel = if (hasArsonist) {
                                            pluralStringResource(
                                                R.plurals.plural_volte_on_fire,
                                                topArsonist?.value ?: 0,
                                                topArsonist?.value ?: 0
                                            )
                                        } else null,
                                        metricAccentColor = Color(0xFFF3AF38),
                                        expandedDateText = if (hasArsonist) {
                                            stringResource(R.string.msg_record_storico)
                                        } else null,
                                        emptyMessage = stringResource(R.string.msg_nessun_piromane)
                                    )
                                }

                                // ==============================================================
                                // --- 7. MIGLIOR CECCHINO ---
                                // ==============================================================
                                if (globalSniper != null) {
                                    item(key = "premio_cecchino") {
                                        UnifiedGlobalStatCard(
                                            title = stringResource(R.string.titolo_miglior_cecchino),
                                            isExpanded = isExpSniper,
                                            onToggleExpand = { isExpSniper = !isExpSniper },
                                            primaryValue = globalSniper.second.name,
                                            subtitle = stringResource(
                                                R.string.label_in_partita,
                                                globalSniper.first.title
                                            ),
                                            metricText = "${if (globalSniper.first.isLowestScoreWins) "-" else "+"}${globalSniper.third}${stringResource(R.string.suffix_pt)}",
                                            expandedDescription = stringResource(R.string.desc_miglior_cecchino),
                                            expandedDateText = stringResource(
                                                R.string.label_giocata_il,
                                                formatDate(globalSniper.first.timestamp)
                                            )
                                        )
                                    }
                                }

                                // ==============================================================
                                // --- 8. IL RE DEI GAMBERI ---
                                // ==============================================================
                                if (globalCrab != null) {
                                    item(key = "premio_gambero") {
                                        UnifiedGlobalStatCard(
                                            title = stringResource(R.string.titolo_re_gamberi),
                                            isExpanded = isExpCrab,
                                            onToggleExpand = { isExpCrab = !isExpCrab },
                                            primaryValue = globalCrab.second.name,
                                            subtitle = stringResource(
                                                R.string.label_in_partita,
                                                globalCrab.first.title
                                            ),
                                            metricText = "${if (globalCrab.first.isLowestScoreWins) "+" else "-"}${globalCrab.third}${stringResource(R.string.suffix_pt)}",
                                            metricAccentColor = MaterialTheme.colorScheme.error,
                                            expandedDescription = stringResource(R.string.desc_re_gamberi),
                                            expandedDateText = stringResource(
                                                R.string.label_giocata_il,
                                                formatDate(globalCrab.first.timestamp)
                                            )
                                        )
                                    }
                                }

                                // ==============================================================
                                // --- 9. LA FENICE SUPREMA ---
                                // ==============================================================
                                if (globalPhoenix != null) {
                                    item(key = "premio_fenice") {
                                        UnifiedGlobalStatCard(
                                            title = stringResource(R.string.titolo_fenice_suprema),
                                            isExpanded = isExpPhoenix,
                                            onToggleExpand = { isExpPhoenix = !isExpPhoenix },
                                            primaryValue = globalPhoenix.second.name,
                                            subtitle = stringResource(
                                                R.string.label_in_partita,
                                                globalPhoenix.first.title
                                            ),
                                            metricText = "${if (globalPhoenix.first.isLowestScoreWins) "-" else "+"}${globalPhoenix.third}${stringResource(R.string.suffix_pt)}",
                                            expandedDescription = stringResource(R.string.desc_fenice_suprema),
                                            expandedDateText = stringResource(
                                                R.string.label_giocata_il,
                                                formatDate(globalPhoenix.first.timestamp)
                                            )
                                        )
                                    }
                                }

                                // ==============================================================
                                // --- 10. DITTATORE ASSOLUTO ---
                                // ==============================================================
                                if (globalDictator != null) {
                                    item(key = "premio_dittatore_assoluto") {
                                        UnifiedGlobalStatCard(
                                            title = stringResource(R.string.titolo_dittatore_assoluto),
                                            isExpanded = isExpDictator,
                                            onToggleExpand = { isExpDictator = !isExpDictator },
                                            primaryValue = globalDictator.second.name,
                                            subtitle = stringResource(
                                                R.string.label_in_partita,
                                                globalDictator.first.title
                                            ),
                                            metricText = pluralStringResource(
                                                R.plurals.plural_turni,
                                                globalDictator.third,
                                                globalDictator.third
                                            ),
                                            expandedDescription = stringResource(R.string.desc_dittatore_assoluto),
                                            expandedDateText = stringResource(
                                                R.string.label_giocata_il,
                                                formatDate(globalDictator.first.timestamp)
                                            )
                                        )
                                    }
                                }

                                // ==============================================================
                                // --- 11. PREDATORE ALFA ---
                                // ==============================================================
                                if (globalPredator != null) {
                                    item(key = "premio_predatore") {
                                        UnifiedGlobalStatCard(
                                            title = stringResource(R.string.titolo_predatore_alfa),
                                            isExpanded = isExpPredator,
                                            onToggleExpand = { isExpPredator = !isExpPredator },
                                            primaryValue = globalPredator.second.name,
                                            subtitle = stringResource(
                                                R.string.label_in_partita,
                                                globalPredator.first.title
                                            ),
                                            metricText = pluralStringResource(
                                                R.plurals.plural_sorpassi,
                                                globalPredator.third,
                                                globalPredator.third
                                            ),
                                            expandedDescription = stringResource(R.string.desc_predatore_alfa),
                                            expandedDateText = stringResource(
                                                R.string.label_giocata_il,
                                                formatDate(globalPredator.first.timestamp)
                                            )
                                        )
                                    }
                                }

                                // ==============================================================
                                // --- 12. LUMACA D'ORO ---
                                // ==============================================================
                                if (globalSnail != null) {
                                    item(key = "premio_lumaca") {
                                        UnifiedGlobalStatCard(
                                            title = stringResource(R.string.titolo_lumaca_d_oro),
                                            isExpanded = isExpSnail,
                                            onToggleExpand = { isExpSnail = !isExpSnail },
                                            primaryValue = globalSnail.second.name,
                                            subtitle = stringResource(
                                                R.string.label_in_partita,
                                                globalSnail.first.title
                                            ),
                                            metricText = pluralStringResource(
                                                R.plurals.plural_variazioni,
                                                globalSnail.third,
                                                globalSnail.third
                                            ),
                                            expandedDescription = stringResource(R.string.desc_lumaca_d_oro),
                                            expandedDateText = stringResource(
                                                R.string.label_giocata_il,
                                                formatDate(globalSnail.first.timestamp)
                                            )
                                        )
                                    }
                                }

                                // ==============================================================
                                // --- 13. MOTORE DIESEL ---
                                // ==============================================================
                                if (globalDiesel != null) {
                                    item(key = "premio_diesel") {
                                        UnifiedGlobalStatCard(
                                            title = stringResource(R.string.titolo_motore_diesel),
                                            isExpanded = isExpDiesel,
                                            onToggleExpand = { isExpDiesel = !isExpDiesel },
                                            primaryValue = globalDiesel.second.name,
                                            subtitle = stringResource(
                                                R.string.label_in_partita,
                                                globalDiesel.first.title
                                            ),
                                            metricText = "${globalDiesel.third}%",
                                            expandedDescription = stringResource(R.string.desc_motore_diesel),
                                            expandedDateText = stringResource(
                                                R.string.label_giocata_il,
                                                formatDate(globalDiesel.first.timestamp)
                                            )
                                        )
                                    }
                                }

                                // ==============================================================
                                // --- 14. TESTA A TESTA PIÙ EPICO ---
                                // ==============================================================
                                if (globalNeckAndNeck != null) {
                                    item(key = "premio_testa_a_testa") {
                                        UnifiedGlobalStatCard(
                                            title = stringResource(R.string.titolo_testa_a_testa_epico),
                                            isExpanded = isExpNeckAndNeck,
                                            onToggleExpand = { isExpNeckAndNeck = !isExpNeckAndNeck },
                                            primaryValue = stringResource(
                                                R.string.label_testa_a_testa_valore,
                                                globalNeckAndNeck.second.name,
                                                globalNeckAndNeck.third.name
                                            ),
                                            subtitle = stringResource(
                                                R.string.label_in_partita,
                                                globalNeckAndNeck.first.title
                                            ),
                                            metricText = "${globalNeckAndNeck.second.score}${stringResource(R.string.suffix_pt)}",
                                            expandedDescription = stringResource(R.string.desc_testa_a_testa_epico),
                                            expandedDateText = stringResource(
                                                R.string.label_giocata_il,
                                                formatDate(globalNeckAndNeck.first.timestamp)
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
- ====================================================================
- COMPONENTE UNIFICATO: UnifiedGlobalStatCard (Portrait)
- ====================================================================
- 🧠 DESIGN SYSTEM & COERENZA VISIVA (Material 3 Expressive):
- Uniforma tipografia, spaziatura, bordi e allineamento delle metriche
- su tutte le card dei record e dei premi:
- - Intestazione uniforme con freccia di espansione animata a destra.
- - Nome protagonista su 1 riga (con ellissi) quando chiuso, espandibile al click.
- - Pillola metrica tabulare (`tnum`) con dimensioni vincolate per allineamento verticale.
 */
@Composable
private fun UnifiedGlobalStatCard(
    title: String,
    isExpanded: Boolean,
    onToggleExpand: (() -> Unit)?,
    primaryValue: String?,
    subtitle: String? = null,
    metricText: String? = null,
    metricSubLabel: String? = null,
    metricAccentColor: Color = MaterialTheme.colorScheme.primary,
    expandedDescription: String? = null,
    expandedDateText: String? = null,
    emptyMessage: String = ""
) {
    val haptic = LocalHapticFeedback.current

    // Forma condivisa tra ritaglio del ripple (.clip) e contenitore Card
    val cardShape = RoundedCornerShape(20.dp)

    // 🧠 FIX FLUIDITÀ E SINCRONIZZAZIONE ANIMAZIONI:
    // Stessa durata e stessa curva (`tween` + `FastOutSlowInEasing`) sia per la crescita
    // di `primaryValue`/`subtitle` sia per `expandVertically`/`shrinkVertically`, così
    // la card intera si espande e richiude come un blocco unico perfettamente fluido.
    val cardSizeAnimSpec = remember {
        tween<IntSize>(
            durationMillis = 300,
            easing = FastOutSlowInEasing
        )
    }
    val expandFadeSpec = remember {
        tween<Float>(
            durationMillis = 250,
            easing = FastOutSlowInEasing
        )
    }
    val collapseFadeSpec = remember {
        tween<Float>(
            durationMillis = 180,
            easing = FastOutSlowInEasing
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            // 🧠 FIX ILLUMINAZIONE SPIGOLOSA AL TOCCO:
            // Card applica il ritaglio internamente DOPO il modifier esterno: mettendo
            // .clip(cardShape) PRIMA di .clickable, l'onda luminosa del tap segue
            // esattamente i bordi arrotondati da 20.dp senza angoli retti esterni!
            .clip(cardShape)
            .then(
                if (onToggleExpand != null) {
                    Modifier.clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleExpand()
                    }
                } else Modifier
            ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = cardShape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // 1. INTESTAZIONE UNIFORME (Titolo a sinistra, freccia animata a destra)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                if (onToggleExpand != null) {
                    // 🧠 REFACTORING: Eredita il componente condiviso `ExpandableChevronBadge` (principio DRY).
                    // Uniforma la freccia rotante in un badge tonale circolare coerente con HomeScreen e AppInfoDialog.
                    ExpandableChevronBadge(isExpanded = isExpanded)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 2. CORPO PRINCIPALE O STATO VUOTO
            if (primaryValue != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Colonna sinistra: Protagonista + Sottotitolo contestuale
                    // 🧠 FIX SCATTO `maxLines`: `animateContentSize` applicato solo qui (non sulla
                    // Column esterna con AnimatedVisibility) anima il cambio da 1 riga a N righe
                    // senza interferire con l'espansione dei dettagli sotto.
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                            .animateContentSize(animationSpec = cardSizeAnimSpec),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = primaryValue,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface,
                            // 1 sola riga nello stato compatto evita spezzamenti antiestetici
                            // come "Silhoue-tte"; al tocco si espande senza tagli.
                            maxLines = if (isExpanded) Int.MAX_VALUE else 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (subtitle != null) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = if (isExpanded) Int.MAX_VALUE else 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Colonna destra: Pillola Metrica Uniforme + eventuale sotto-etichetta
                    if (metricText != null) {
                        Column(horizontalAlignment = Alignment.End) {
                            MetricPillBadge(
                                text = metricText,
                                accentColor = metricAccentColor
                            )
                            if (metricSubLabel != null) {
                                Text(
                                    text = metricSubLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }
                }

                // 3. DETTAGLI ESPANDIBILI (Descrizione premio + Data partita)
                val hasExpandedContent = expandedDescription != null || expandedDateText != null
                if (hasExpandedContent) {
                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = expandVertically(
                            animationSpec = cardSizeAnimSpec,
                            expandFrom = Alignment.Top
                        ) + fadeIn(animationSpec = expandFadeSpec),
                        exit = shrinkVertically(
                            animationSpec = cardSizeAnimSpec,
                            shrinkTowards = Alignment.Top
                        ) + fadeOut(animationSpec = collapseFadeSpec)
                    ) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            HorizontalDivider(
                                modifier = Modifier.padding(bottom = 6.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                            )
                            if (expandedDescription != null) {
                                Text(
                                    text = expandedDescription,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                                )
                            }
                            if (expandedDateText != null) {
                                Text(
                                    text = expandedDateText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = emptyMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
- Pillola tonale uniforme per i valori numerici delle statistiche (cifre tabulari `tnum`).
- 🧠 UNIFORMITÀ DIMENSIONALE:
- `widthIn(min = 88.dp, max = 108.dp)` garantisce che tutti i punteggi corti ("10", "52pt",
- "+1pt", "-2pt") occupino la stessa larghezza visiva formando una colonna ordinata,
- mentre i testi più lunghi ("9h 19m", "111 turni") restano entro 108.dp adattando il testo.
 */
@Composable
private fun MetricPillBadge(
    text: String,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    Surface(
        modifier = Modifier.widthIn(min = 88.dp, max = 108.dp),
        shape = RoundedCornerShape(14.dp),
        color = accentColor.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f))
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            AutoResizedText(
                text = text,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Black,
                color = accentColor
            )
        }
    }
}