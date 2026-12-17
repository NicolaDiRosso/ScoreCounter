package com.n380.scorecounter.ui.stats

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.n380.scorecounter.R
import com.n380.scorecounter.model.HeadToHeadStats
import com.n380.scorecounter.model.VsPlayerOption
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
import com.n380.scorecounter.ui.common.formatDate
import com.n380.scorecounter.ui.common.formatTime
import com.n380.scorecounter.viewmodel.MatchViewModel

/**
- ====================================================================
- SCHERMATA DIDATTICA: GlobalStatsScreenLandscape (Statistiche in Orizzontale)
- ====================================================================
- 🧠 CONCETTI TEORICI CHIAVE DI JETPACK COMPOSE (REATTIVITÀ ORIZZONTALE):
 *
- 1. ARCHITETTURA A 2 PANNELLI (Row + Weights):
-    - Pannello Sinistro (weight = 0.36f): Contiene il Titolo, il Selettore a schede,
-      la Tavola contenitiva (Statistiche Generali oppure Selettori + Tabellone VS),
-      ed il pulsante "Chiudi Statistiche" distanziato in basso.
-    - Pannello Destro (weight = 0.64f): Contiene una Griglia Adattiva a 2-3 colonne (LazyVerticalGrid)
-      che mostra i record storici (in modalità Generali) oppure le metriche incrociate (in modalità VS).
- ====================================================================
 */
@Composable
fun GlobalStatsScreenLandscape(
    viewModel: MatchViewModel,
    onNavigateBack: () -> Unit,
    selectedTabIndex: Int = 0,
    onTabSelected: (Int) -> Unit = {},
    availableVsPlayers: List<VsPlayerOption> = emptyList(),
    selectedPlayer1: String? = null,
    onPlayer1Selected: (String) -> Unit = {},
    selectedPlayer2: String? = null,
    onPlayer2Selected: (String) -> Unit = {},
    vsStats: HeadToHeadStats? = null,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var isClosing by remember { mutableStateOf(false) }

    // --------------------------------------------------------------------
    // MATEMATICA E CALCOLO DEI RECORD STORICI
    // 🧠 FIX PERFORMANCE ANIMAZIONI: Avvolgiamo i calcoli in `remember` così espandere o
    // chiudere una card non riscansiona tutto lo storico sul thread UI ad ogni tap!
    // --------------------------------------------------------------------
    val totalMatches = viewModel.history.size
    val totalSeconds = remember(viewModel.history, viewModel.history.size) {
        viewModel.history.sumOf { it.durationSeconds }
    }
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
    val highestScoreRecord = remember(viewModel.history, viewModel.history.size) {
        viewModel.history.filter { !it.isLowestScoreWins }.maxByOrNull { it.winningScore }
    }
    val longestMatch = remember(viewModel.history, viewModel.history.size) {
        viewModel.history.filter { it.durationSeconds > 0 }.maxByOrNull { it.durationSeconds }
    }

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

    val allHistoricalPlayers = remember(viewModel.history, viewModel.history.size) {
        viewModel.history.flatMap { it.allPlayers }
    }
    val fireStatsMap = remember(allHistoricalPlayers) {
        allHistoricalPlayers
            .groupBy { it.name }
            .mapValues { entry -> entry.value.sumOf { it.fireComboCount } }
    }
    val topArsonist = remember(fireStatsMap) {
        fireStatsMap.maxByOrNull { it.value }
    }

    val globalSniper = remember(viewModel.history, viewModel.history.size) {
        viewModel.history
            .mapNotNull { match -> match.getHistoricalCecchino()?.let { Triple(match, it.first, it.second) } }
            .maxByOrNull { it.third }
    }

    val globalCrab = remember(viewModel.history, viewModel.history.size) {
        viewModel.history
            .mapNotNull { match -> match.getHistoricalGambero()?.let { Triple(match, it.first, it.second) } }
            .maxByOrNull { it.third }
    }

    val globalPhoenix = remember(viewModel.history, viewModel.history.size) {
        viewModel.history
            .mapNotNull { match -> match.getHistoricalFenice()?.let { Triple(match, it.first, it.second) } }
            .maxByOrNull { it.third }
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
            .maxByOrNull { it.second.score }
    }

    val globalSnail = remember(viewModel.history, viewModel.history.size) {
        viewModel.history
            .mapNotNull { match -> match.getHistoricalLumaca()?.let { Triple(match, it.first, it.second) } }
            .minByOrNull { it.third }
    }

    val globalDiesel = remember(viewModel.history, viewModel.history.size) {
        viewModel.history
            .mapNotNull { match -> match.getHistoricalDiesel()?.let { Triple(match, it.first, it.second) } }
            .maxByOrNull { it.third }
    }

    // Stati di espansione locale per le card dei record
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

    Row(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding() // 📸 Protezione hardware fotocamera frontale
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ====================================================================
        // 🏛️ PANNELLO DI SINISTRA: TITOLO, TAVOLA CONTENITIVA E TASTO CHIUDI
        // ====================================================================
        Column(
            modifier = Modifier
                .weight(0.36f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // TITOLO DELLA PAGINA "Statistiche Partite"
            AutoResizedText(
                text = stringResource(R.string.titolo_statistiche_partite),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp, start = 2.dp)
            )

            // ------------------------------------------------------------
            // SELETTORE A SCHEDE CENTRATO SOTTO IL TITOLO (Generali vs Confronto VS)
            // ------------------------------------------------------------
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SegmentedButton(
                        selected = selectedTabIndex == 0,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            onTabSelected(0)
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        AutoResizedText(
                            text = stringResource(R.string.tab_statistiche_generali),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    SegmentedButton(
                        selected = selectedTabIndex == 1,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            onTabSelected(1)
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        AutoResizedText(
                            text = stringResource(R.string.tab_confronto_vs),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            if (selectedTabIndex == 1) {
                // 🧠 PANNELLO SINISTRO VS: Selettori sfidanti + Tabellone sintetico
                VsComparisonLeftPanel(
                    availablePlayers = availableVsPlayers,
                    selectedPlayer1 = selectedPlayer1,
                    onPlayer1Selected = onPlayer1Selected,
                    selectedPlayer2 = selectedPlayer2,
                    onPlayer2Selected = onPlayer2Selected,
                    stats = vsStats,
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = 10.dp)
                )
            } else {
                // ------------------------------------------------------------
                // TAVOLA CONTENITIVA (SURFACE VARIANT 24dp): RAGGRUPPA CAMPIONE & RIEPILOGO
                // ------------------------------------------------------------
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(bottom = 10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // ------------------------------------------------------------
                        // CARD 1: CAMPIONE ASSOLUTO (Componente dedicato ChampionHeroCard)
                        // ------------------------------------------------------------
                        ChampionHeroCard(
                            bestPlayerNames = bestPlayerNames,
                            winsCount = bestPlayer?.value ?: 0,
                            isCompact = true
                        )

                        // ------------------------------------------------------------
                        // CARD 2: RIEPILOGO GENERALE (Partite Giocate e Tempo Totale)
                        // ------------------------------------------------------------
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = stringResource(R.string.titolo_riepilogo_generale),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Style,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        AutoResizedText(
                                            text = stringResource(R.string.label_partite_giocate),
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(start = 6.dp)
                                        )
                                    }
                                    MetricPillBadgeLandscape(text = "$totalMatches")
                                }

                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Timer,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        AutoResizedText(
                                            text = stringResource(R.string.label_tempo_giocato),
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(start = 6.dp)
                                        )
                                    }
                                    MetricPillBadgeLandscape(text = formatTime(totalSeconds))
                                }
                            }
                        }
                    }
                }
            }

            // ------------------------------------------------------------
            // PULSANTE × CHIUDI STATISTICHE (Ancorato in Basso con Spaziatura Pulita)
            // ------------------------------------------------------------
            Surface(
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.95f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                Button(
                    onClick = {
                        if (!isClosing) {
                            isClosing = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onNavigateBack()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.desc_chiudi_icon),
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(22.dp)
                    )
                    Text(
                        text = stringResource(R.string.btn_chiudi_statistiche),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // ====================================================================
        // 📋 PANNELLO DI DESTRA: GRIGLIA DEI RECORD UNIFORME A 2 COLONNE
        // ====================================================================
        if (selectedTabIndex == 1) {
            // 🧠 PANNELLO DESTRO VS: Griglia comparativa delle metriche e dei premi condivisi
            VsComparisonRightPanel(
                availablePlayers = availableVsPlayers,
                stats = vsStats,
                modifier = Modifier.weight(0.64f)
            )
        } else {
            Card(
                modifier = Modifier
                    .weight(0.64f)
                    .fillMaxHeight(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(24.dp)
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 230.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. RECORD DI PUNTI
                    item(key = "land_record_punti") {
                        UnifiedGlobalStatCardLandscape(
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

                    // 2. LA PARTITA INFINITA
                    item(key = "land_partita_infinita") {
                        UnifiedGlobalStatCardLandscape(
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

                    // 3. IL DITTATORE
                    item(key = "land_dittatore") {
                        val hasDictator = dictatorMatch != null && dictatorMargin > 0
                        UnifiedGlobalStatCardLandscape(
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

                    // 4. IL PIROMANE
                    item(key = "land_piromane") {
                        val hasArsonist = topArsonist != null && topArsonist.value > 0
                        UnifiedGlobalStatCardLandscape(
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

                    // 5. MIGLIOR CECCHINO
                    item(key = "land_cecchino") {
                        UnifiedGlobalStatCardLandscape(
                            title = stringResource(R.string.titolo_miglior_cecchino),
                            isExpanded = isExpSniper,
                            onToggleExpand = if (globalSniper != null) {
                                { isExpSniper = !isExpSniper }
                            } else null,
                            primaryValue = globalSniper?.second?.name,
                            subtitle = globalSniper?.let {
                                stringResource(R.string.label_in_partita, it.first.title)
                            },
                            metricText = globalSniper?.let {
                                "${if (it.first.isLowestScoreWins) "-" else "+"}${it.third}${stringResource(R.string.suffix_pt)}"
                            },
                            expandedDescription = stringResource(R.string.desc_miglior_cecchino),
                            expandedDateText = globalSniper?.let {
                                stringResource(
                                    R.string.label_giocata_il,
                                    formatDate(it.first.timestamp)
                                )
                            },
                            emptyMessage = stringResource(R.string.msg_nessun_record)
                        )
                    }

                    // 6. IL RE DEI GAMBERI
                    item(key = "land_gambero") {
                        UnifiedGlobalStatCardLandscape(
                            title = stringResource(R.string.titolo_re_gamberi),
                            isExpanded = isExpCrab,
                            onToggleExpand = if (globalCrab != null) {
                                { isExpCrab = !isExpCrab }
                            } else null,
                            primaryValue = globalCrab?.second?.name,
                            subtitle = globalCrab?.let {
                                stringResource(R.string.label_in_partita, it.first.title)
                            },
                            metricText = globalCrab?.let {
                                "${if (it.first.isLowestScoreWins) "+" else "-"}${it.third}${stringResource(R.string.suffix_pt)}"
                            },
                            metricAccentColor = MaterialTheme.colorScheme.error,
                            expandedDescription = stringResource(R.string.desc_re_gamberi),
                            expandedDateText = globalCrab?.let {
                                stringResource(
                                    R.string.label_giocata_il,
                                    formatDate(it.first.timestamp)
                                )
                            },
                            emptyMessage = stringResource(R.string.msg_nessun_record)
                        )
                    }

                    // 7. FENICE SUPREMA
                    item(key = "land_fenice") {
                        UnifiedGlobalStatCardLandscape(
                            title = stringResource(R.string.titolo_fenice_suprema),
                            isExpanded = isExpPhoenix,
                            onToggleExpand = if (globalPhoenix != null) {
                                { isExpPhoenix = !isExpPhoenix }
                            } else null,
                            primaryValue = globalPhoenix?.second?.name,
                            subtitle = globalPhoenix?.let {
                                stringResource(R.string.label_in_partita, it.first.title)
                            },
                            metricText = globalPhoenix?.let {
                                "${if (it.first.isLowestScoreWins) "-" else "+"}${it.third}${stringResource(R.string.suffix_pt)}"
                            },
                            expandedDescription = stringResource(R.string.desc_fenice_suprema),
                            expandedDateText = globalPhoenix?.let {
                                stringResource(
                                    R.string.label_giocata_il,
                                    formatDate(it.first.timestamp)
                                )
                            },
                            emptyMessage = stringResource(R.string.msg_nessun_record)
                        )
                    }

                    // 8. DITTATORE ASSOLUTO
                    item(key = "land_dittatore_assoluto") {
                        UnifiedGlobalStatCardLandscape(
                            title = stringResource(R.string.titolo_dittatore_assoluto),
                            isExpanded = isExpDictator,
                            onToggleExpand = if (globalDictator != null) {
                                { isExpDictator = !isExpDictator }
                            } else null,
                            primaryValue = globalDictator?.second?.name,
                            subtitle = globalDictator?.let {
                                stringResource(R.string.label_in_partita, it.first.title)
                            },
                            metricText = globalDictator?.let {
                                pluralStringResource(R.plurals.plural_turni, it.third, it.third)
                            },
                            expandedDescription = stringResource(R.string.desc_dittatore_assoluto),
                            expandedDateText = globalDictator?.let {
                                stringResource(
                                    R.string.label_giocata_il,
                                    formatDate(it.first.timestamp)
                                )
                            },
                            emptyMessage = stringResource(R.string.msg_nessun_record)
                        )
                    }

                    // 9. PREDATORE ALFA
                    item(key = "land_predatore") {
                        UnifiedGlobalStatCardLandscape(
                            title = stringResource(R.string.titolo_predatore_alfa),
                            isExpanded = isExpPredator,
                            onToggleExpand = if (globalPredator != null) {
                                { isExpPredator = !isExpPredator }
                            } else null,
                            primaryValue = globalPredator?.second?.name,
                            subtitle = globalPredator?.let {
                                stringResource(R.string.label_in_partita, it.first.title)
                            },
                            metricText = globalPredator?.let {
                                pluralStringResource(R.plurals.plural_sorpassi, it.third, it.third)
                            },
                            expandedDescription = stringResource(R.string.desc_predatore_alfa),
                            expandedDateText = globalPredator?.let {
                                stringResource(
                                    R.string.label_giocata_il,
                                    formatDate(it.first.timestamp)
                                )
                            },
                            emptyMessage = stringResource(R.string.msg_nessun_record)
                        )
                    }

                    // 10. TESTA A TESTA EPICO
                    item(key = "land_testa_a_testa") {
                        UnifiedGlobalStatCardLandscape(
                            title = stringResource(R.string.titolo_testa_a_testa_epico),
                            isExpanded = isExpNeckAndNeck,
                            onToggleExpand = if (globalNeckAndNeck != null) {
                                { isExpNeckAndNeck = !isExpNeckAndNeck }
                            } else null,
                            primaryValue = globalNeckAndNeck?.let {
                                stringResource(
                                    R.string.label_testa_a_testa_valore,
                                    it.second.name,
                                    it.third.name
                                )
                            },
                            subtitle = globalNeckAndNeck?.let {
                                stringResource(R.string.label_in_partita, it.first.title)
                            },
                            metricText = globalNeckAndNeck?.let {
                                "${it.second.score}${stringResource(R.string.suffix_pt)}"
                            },
                            expandedDescription = stringResource(R.string.desc_testa_a_testa_epico),
                            expandedDateText = globalNeckAndNeck?.let {
                                stringResource(
                                    R.string.label_giocata_il,
                                    formatDate(it.first.timestamp)
                                )
                            },
                            emptyMessage = stringResource(R.string.msg_nessun_record)
                        )
                    }

                    // 11. LUMACA D'ORO
                    item(key = "land_lumaca") {
                        UnifiedGlobalStatCardLandscape(
                            title = stringResource(R.string.titolo_lumaca_d_oro),
                            isExpanded = isExpSnail,
                            onToggleExpand = if (globalSnail != null) {
                                { isExpSnail = !isExpSnail }
                            } else null,
                            primaryValue = globalSnail?.second?.name,
                            subtitle = globalSnail?.let {
                                stringResource(R.string.label_in_partita, it.first.title)
                            },
                            metricText = globalSnail?.let {
                                pluralStringResource(R.plurals.plural_variazioni, it.third, it.third)
                            },
                            expandedDescription = stringResource(R.string.desc_lumaca_d_oro),
                            expandedDateText = globalSnail?.let {
                                stringResource(
                                    R.string.label_giocata_il,
                                    formatDate(it.first.timestamp)
                                )
                            },
                            emptyMessage = stringResource(R.string.msg_nessun_record)
                        )
                    }

                    // 12. MOTORE DIESEL
                    item(key = "land_diesel") {
                        UnifiedGlobalStatCardLandscape(
                            title = stringResource(R.string.titolo_motore_diesel),
                            isExpanded = isExpDiesel,
                            onToggleExpand = if (globalDiesel != null) {
                                { isExpDiesel = !isExpDiesel }
                            } else null,
                            primaryValue = globalDiesel?.second?.name,
                            subtitle = globalDiesel?.let {
                                stringResource(R.string.label_in_partita, it.first.title)
                            },
                            metricText = globalDiesel?.let { "${it.third}%" },
                            expandedDescription = stringResource(R.string.desc_motore_diesel),
                            expandedDateText = globalDiesel?.let {
                                stringResource(
                                    R.string.label_giocata_il,
                                    formatDate(it.first.timestamp)
                                )
                            },
                            emptyMessage = stringResource(R.string.msg_nessun_record)
                        )
                    }
                }
            }
        }
    }
}

/**
- ====================================================================
- COMPONENTE UNIFICATO: UnifiedGlobalStatCardLandscape (Landscape)
- ====================================================================
- Mantiene il nome/titolo a sinistra protetto con `weight(1f)` e `maxLines = 1`
- nello stato chiuso (evitando collisioni con il badge numerico anche con nomi
- doppi come nel "Testa a Testa Epico") e allinea tutte le metriche in pillole tabulari.
 */
@Composable
private fun UnifiedGlobalStatCardLandscape(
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
    val cardShape = RoundedCornerShape(18.dp)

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
            // Mettendo .clip(cardShape) PRIMA di .clickable, l'effetto ripple al tap
            // viene ritagliato lungo gli angoli curvi da 18.dp.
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
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp)
                )
                if (onToggleExpand != null) {
                    // 🧠 REFACTORING: Eredita il componente condiviso `ExpandableChevronBadge` (principio DRY).
                    // Uniforma la freccia rotante in un badge tonale circolare coerente con HomeScreen e AppInfoDialog.
                    ExpandableChevronBadge(isExpanded = isExpanded)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (primaryValue != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 🧠 FIX SCATTO `maxLines`: `animateContentSize` applicato solo alla colonna testo
                    // anima il cambio da 1 riga a N righe senza doppia animazione sulla Column esterna.
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                            .animateContentSize(animationSpec = cardSizeAnimSpec),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = primaryValue,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = if (isExpanded) Int.MAX_VALUE else 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (subtitle != null) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = if (isExpanded) Int.MAX_VALUE else 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (metricText != null) {
                        Column(horizontalAlignment = Alignment.End) {
                            MetricPillBadgeLandscape(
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
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }
                    }
                }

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
                            modifier = Modifier.padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            HorizontalDivider(
                                modifier = Modifier.padding(bottom = 4.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                            )
                            if (expandedDescription != null) {
                                Text(
                                    text = expandedDescription,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (expandedDateText != null) {
                                Text(
                                    text = expandedDateText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = emptyMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
- Versione compatta per Landscape della pillola metrica con cifre tabulari (`tnum`).
- 🧠 UNIFORMITÀ DIMENSIONALE:
- `widthIn(min = 72.dp, max = 92.dp)` allinea verticalmente tutte le pillole nella
- griglia a 2 colonne senza comprimere i nomi nella colonna di sinistra.
 */
@Composable
private fun MetricPillBadgeLandscape(
    text: String,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    Surface(
        modifier = Modifier.widthIn(min = 72.dp, max = 92.dp),
        shape = RoundedCornerShape(10.dp),
        color = accentColor.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f))
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            AutoResizedText(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Black,
                color = accentColor
            )
        }
    }
}