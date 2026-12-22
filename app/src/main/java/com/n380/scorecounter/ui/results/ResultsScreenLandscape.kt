    package com.n380.scorecounter.ui.results

    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.rememberScrollState
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.foundation.verticalScroll
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.automirrored.filled.ShowChart
    import androidx.compose.material.icons.filled.EditNote
    import androidx.compose.material.icons.filled.EmojiEvents
    import androidx.compose.material.icons.filled.Home
    import androidx.compose.material.icons.filled.Info
    import androidx.compose.material.icons.filled.Replay
    import androidx.compose.material.icons.filled.Share
    import androidx.compose.material.icons.outlined.EditNote
    import androidx.compose.material3.*
    import androidx.compose.runtime.*
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.hapticfeedback.HapticFeedbackType
    import androidx.compose.ui.platform.LocalContext
    import androidx.compose.ui.platform.LocalHapticFeedback
    import androidx.compose.ui.res.stringResource
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.zIndex
    import com.n380.scorecounter.R
    import com.n380.scorecounter.model.Player
    import com.n380.scorecounter.model.PlayerRecord
    import com.n380.scorecounter.model.calculateRankings
    import com.n380.scorecounter.ui.common.AnimatedSelectableSurface
    import com.n380.scorecounter.ui.common.AppInfoDialog
    import com.n380.scorecounter.ui.common.AppInfoPresets
    import com.n380.scorecounter.ui.common.AutoResizedText
    import com.n380.scorecounter.ui.common.ConfettiExplosion
    import com.n380.scorecounter.ui.common.ScoreChart
    import com.n380.scorecounter.ui.common.buildMatchShareText
    import com.n380.scorecounter.ui.common.shareMatchReport
    import com.n380.scorecounter.ui.creatematch.MatchSectionCard
    import com.n380.scorecounter.viewmodel.MatchViewModel
    import kotlinx.coroutines.launch

    /**
     * ====================================================================
     * SCHERMATA RISULTATI ORIZZONTALE (ResultsScreenLandscape.kt)
     * ====================================================================
     * Design System a 2 Colonne Asimmetriche:
     * - Sinistra (~40%): Titolo + azioni (Nota / Condividi), Classifica finale
     *   (con footer criterio vittoria / traguardo) + Dock (Rivincita / Home).
     * - Destra (~60%): Grafico dell'andamento punteggi (con footer durata / timer)
     *   e card dei Premi della Partita.
     * ====================================================================
     */
    @Composable
    fun ResultsScreenLandscape(
        viewModel: MatchViewModel,
        rankedPlayers: List<Player>,
        cecchinoStat: Pair<Player, Int>?,
        inarrestabileStat: Pair<Player, Int>?,
        gamberoStat: Pair<Player, Int>?,
        feniceStat: Pair<Player, Int>?,
        dittatoreStat: Pair<Player, Int>?,
        predatoreStat: Pair<Player, Int>?,
        testaATestaStat: Pair<Player, Player>?,
        lumacaStat: Pair<Player, Int>?,
        dieselStat: Pair<Player, Int>?,
        isClosing: Boolean,
        onIsClosingChange: (Boolean) -> Unit,
        showConfetti: Boolean,
        onShowConfettiChange: (Boolean) -> Unit,
        onNavigateHome: () -> Unit,
        onNavigateToCounter: () -> Unit
    ) {
        val haptic = LocalHapticFeedback.current
        val context = LocalContext.current
        val coroutineScope = rememberCoroutineScope()
        var showChartInfoDialog by remember { mutableStateOf(false) }
        var showNoteDialog by remember { mutableStateOf(false) }

        // 🧠 LETTURA REATTIVA DEL MATCH CORRENTE E DELLA NOTA SALVATA:
        val currentMatch = viewModel.history.firstOrNull()
        val currentNote = currentMatch?.note

        val fallbackTitle = stringResource(R.string.sfida_senza_nome)

        Box(modifier = Modifier.fillMaxSize()) {

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding() // 🧠 PROTEZIONE STATUS BAR: Impedisce che l'orologio e le notifiche coprano la UI
                    .displayCutoutPadding() // 🧠 PROTEZIONE NOTCH: Evita che fotocamere fisiche o fori coprano la UI
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // ====================================================================
                // COLONNA SINISTRA (40% LARGHEZZA): HEADER, CLASSIFICA & DOCK
                // ====================================================================
                Column(
                    modifier = Modifier
                        .weight(0.40f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    val hasNote = !currentNote.isNullOrBlank()
                    val activeColorScheme = MaterialTheme.colorScheme

                    // INTESTAZIONE COERENTE CON HOME / NUOVA SFIDA / PORTRAIT:
                    // Titolo a sinistra + pulsanti quadrato-stondati (Nota e Condividi) a destra
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AutoResizedText(
                            text = viewModel.matchTitle.ifEmpty { stringResource(R.string.titolo_sfida_default) },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 4.dp)
                        )

                        // PULSANTE QUADRATO-STONDATO NOTA PARTITA (10.dp su 36.dp come `RoundedSquareIconButton`)
                        AnimatedSelectableSurface(
                            isSelected = hasNote,
                            onClick = {
                                showNoteDialog = true
                            },
                            shapeRadius = 10.dp,
                            selectedScale = 1.02f,
                            modifier = Modifier
                                .size(36.dp)
                                .zIndex(if (hasNote) 1f else 0f)
                        ) { contentColor ->
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    imageVector = if (hasNote) Icons.Filled.EditNote else Icons.Outlined.EditNote,
                                    contentDescription = stringResource(
                                        if (hasNote) R.string.desc_icona_nota_modifica else R.string.desc_icona_nota_partita
                                    ),
                                    tint = contentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // PULSANTE QUADRATO-STONDATO CONDIVIDI RISULTATI (10.dp su 36.dp come `RoundedSquareIconButton`)
                        FilledTonalIconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                val finalTitle = viewModel.matchTitle.ifEmpty { fallbackTitle }
                                val shareTimestamp = currentMatch?.timestamp ?: System.currentTimeMillis()
                                val playersData = rankedPlayers.map { Pair(it.name, it.score) }
                                val playersForShare = viewModel.players.map {
                                    PlayerRecord(
                                        name = it.name,
                                        score = it.score,
                                        scoreHistory = it.scoreHistory.toList(),
                                        fireComboCount = it.fireComboCount,
                                        color = it.color
                                    )
                                }

                                val mappedCecchino = cecchinoStat?.let { Pair(it.first.name, it.second) }
                                val mappedInarrestabile = inarrestabileStat?.let { Pair(it.first.name, it.second) }
                                val mappedGambero = gamberoStat?.let { Pair(it.first.name, it.second) }
                                val mappedFenice = feniceStat?.let { Pair(it.first.name, it.second) }
                                val mappedDittatore = dittatoreStat?.let { Pair(it.first.name, it.second) }
                                val mappedPredatore = predatoreStat?.let { Pair(it.first.name, it.second) }
                                val mappedTestaATesta = testaATestaStat?.let { Pair(it.first.name, it.second.name) }
                                val mappedLumaca = lumacaStat?.let { Pair(it.first.name, it.second) }
                                val mappedDiesel = dieselStat?.let { Pair(it.first.name, it.second) }

                                val shareText = buildMatchShareText(
                                    context = context,
                                    title = finalTitle,
                                    durationSeconds = viewModel.matchDurationSeconds,
                                    timestamp = shareTimestamp,
                                    rankedPlayersData = playersData,
                                    cecchinoData = mappedCecchino,
                                    inarrestabileData = mappedInarrestabile,
                                    gamberoData = mappedGambero,
                                    feniceData = mappedFenice,
                                    dittatoreData = mappedDittatore,
                                    predatoreData = mappedPredatore,
                                    testaATestaData = mappedTestaATesta,
                                    lumacaData = mappedLumaca,
                                    dieselData = mappedDiesel,
                                    isLowestScoreWins = viewModel.isLowestScoreWins,
                                    note = currentNote
                                )

                                coroutineScope.launch {
                                    shareMatchReport(
                                        context = context,
                                        title = finalTitle,
                                        players = playersForShare,
                                        durationSeconds = viewModel.matchDurationSeconds,
                                        timestamp = shareTimestamp,
                                        shareText = shareText,
                                        isLowestScoreWins = viewModel.isLowestScoreWins,
                                        colorScheme = activeColorScheme
                                    )
                                }
                            },
                            modifier = Modifier.size(36.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = stringResource(R.string.desc_condividi),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // CONTENITORE CLASSIFICA FINALE (MatchSectionCard dentro tavolo surfaceVariant)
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
                                .verticalScroll(rememberScrollState())
                                .padding(10.dp)
                        ) {
                            // 🧠 GESTIONE EX-AEQUO (PAREGGIO):
                            // Calcoliamo le posizioni affinché tutti i giocatori a pari merito al 1° posto
                            // ricevano position = 1 e la medesima evidenziazione grafica con badge dorato e shimmer.
                            val rankedWithPositions = remember(rankedPlayers) {
                                calculateRankings(rankedPlayers) { it.score }
                            }

                            MatchSectionCard(
                                title = stringResource(R.string.titolo_classifica_finale),
                                icon = Icons.Filled.EmojiEvents,
                                compactMode = true,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    rankedWithPositions.forEach { (player, position) ->
                                        ResultPlayerRow(
                                            player = player,
                                            position = position,
                                            compact = true
                                        )
                                    }
                                }

                                // Footer discreto integrato: in modalità `compact` impila criterio e traguardo
                                // così nella colonna al 40% entrambi i testi restano leggibili senza restringersi troppo.
                                ResultsStandingsFooter(
                                    isLowestScoreWins = viewModel.isLowestScoreWins,
                                    targetScore = viewModel.targetScore,
                                    compact = true
                                )
                            }
                        }
                    }

                    // DOCK BOTTONI D'AZIONE ANCORATO IN BASSO A SINISTRA
                    Surface(
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.95f),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // TASTO SECONDARIO OUTLINED (A SINISTRA): RIVINCITA
                            // Coerente con lo stile "Chiudi" dei dialog (DiceDialog / TimerDialog).
                            OutlinedButton(
                                onClick = {
                                    if (!isClosing) {
                                        onIsClosingChange(true)
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        onNavigateToCounter()
                                    }
                                },
                                modifier = Modifier.weight(1f).height(50.dp),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Replay,
                                    contentDescription = stringResource(R.string.desc_rivincita),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(end = 6.dp).size(19.dp)
                                )
                                AutoResizedText(
                                    text = stringResource(R.string.btn_rivincita),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            // TASTO PRIMARIO (A DESTRA): TORNA ALLA HOME (CALL TO ACTION)
                            Button(
                                onClick = {
                                    if (!isClosing) {
                                        onIsClosingChange(true)
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        onNavigateHome()
                                    }
                                },
                                modifier = Modifier.weight(1f).height(50.dp),
                                shape = RoundedCornerShape(18.dp),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Home,
                                    contentDescription = stringResource(R.string.desc_home_icon),
                                    modifier = Modifier.padding(end = 6.dp).size(19.dp)
                                )
                                AutoResizedText(
                                    text = stringResource(R.string.btn_torna_home),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // ====================================================================
                // COLONNA DESTRA (60% LARGHEZZA): GRAFICO & PREMI DELLA PARTITA
                // ====================================================================
                Card(
                    modifier = Modifier
                        .weight(0.60f)
                        .fillMaxHeight(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val recordsForChart = viewModel.players.map {
                            PlayerRecord(it.name, it.score, it.scoreHistory.toList(), it.fireComboCount, it.color)
                        }

                        // SEZIONE 1: ANDAMENTO PUNTEGGI (MatchSectionCard)
                        MatchSectionCard(
                            title = stringResource(R.string.titolo_andamento_punteggi),
                            icon = Icons.AutoMirrored.Filled.ShowChart,
                            compactMode = true,
                            modifier = Modifier.fillMaxWidth(),
                            trailingHeaderContent = {
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        showChartInfoDialog = true
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Info,
                                        contentDescription = stringResource(R.string.desc_info_grafico),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        ) {
                            ScoreChart(
                                players = recordsForChart,
                                isDetailed = true,
                                showTimeZoom = true, // 🧠 ATTIVA I CONTROLLI DI ZOOM A QUARTI E PANORAMICA TEMPORALE INTERATTIVA IN LANDSCAPE
                                durationSeconds = viewModel.matchDurationSeconds, // Passiamo la durata reale della sfida
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp)
                            )

                            // Footer discreto integrato: durata effettiva ed eventuale timer massimo
                            ResultsChartDurationFooter(
                                durationSeconds = viewModel.matchDurationSeconds,
                                maxDurationSeconds = viewModel.initialMaxDurationSeconds ?: viewModel.maxDurationSeconds,
                                compact = true
                            )
                        }

                        // SEZIONE 2: PREMI PARTITA (MatchSectionCard con card tinteggiate stile "Scarto record")
                        val activeAwards = buildActiveResultAwards(
                            isLowestScoreWins = viewModel.isLowestScoreWins,
                            cecchinoStat = cecchinoStat,
                            inarrestabileStat = inarrestabileStat,
                            gamberoStat = gamberoStat,
                            feniceStat = feniceStat,
                            dittatoreStat = dittatoreStat,
                            predatoreStat = predatoreStat,
                            testaATestaStat = testaATestaStat,
                            lumacaStat = lumacaStat,
                            dieselStat = dieselStat
                        )

                        if (!viewModel.hideMatchAwards && activeAwards.isNotEmpty()) {
                            MatchSectionCard(
                                title = stringResource(R.string.btn_premi_partita),
                                icon = Icons.Filled.EmojiEvents,
                                compactMode = true,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // Spaziatura verticale tra le card colorate al posto dei divisori esterni
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    activeAwards.forEach { award ->
                                        ResultAwardRow(
                                            award = award,
                                            compact = true
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ESPLOSIONE CORIANDOLI
            if (viewModel.showMatchConfetti && showConfetti) {
                val topScore = rankedPlayers.firstOrNull()?.score
                val winnerColors = remember(rankedPlayers, topScore) {
                    if (topScore == null) emptyList()
                    else rankedPlayers.filter { it.score == topScore }.map { Color(it.color) }
                }
                ConfettiExplosion(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.secondary,
                        MaterialTheme.colorScheme.tertiary
                    ),
                    winnerColors = winnerColors,
                    onAnimationFinished = { onShowConfettiChange(false) }
                )
            }

            // POPUP INFORMATIVO SULLA LETTURA DEL GRAFICO (Componente Adattivo)
            if (showChartInfoDialog) {
                AppInfoDialog(
                    config = AppInfoPresets.chartGuide(),
                    onDismissRequest = {
                        showChartInfoDialog = false
                    }
                )
            }

            // DIALOGO MODALE PER L'APPUNTO DELLA PARTITA
            if (showNoteDialog) {
                MatchNoteDialog(
                    initialNote = currentNote,
                    onDismiss = { showNoteDialog = false },
                    onSaveNote = { newText ->
                        currentMatch?.let { match ->
                            viewModel.updateMatchNote(match.timestamp, newText)
                        }
                        showNoteDialog = false
                    }
                )
            }
        }
    }