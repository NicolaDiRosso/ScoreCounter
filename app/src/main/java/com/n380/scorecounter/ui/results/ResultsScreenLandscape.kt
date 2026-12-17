    package com.n380.scorecounter.ui.results

    import androidx.compose.animation.animateColorAsState
    import androidx.compose.animation.core.tween

    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.background
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.rememberScrollState
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.foundation.verticalScroll
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.automirrored.filled.ShowChart
    import androidx.compose.material.icons.filled.EmojiEvents
    import androidx.compose.material.icons.filled.Home
    import androidx.compose.material.icons.filled.Info
    import androidx.compose.material.icons.filled.Replay
    import androidx.compose.material.icons.filled.Schedule
    import androidx.compose.material.icons.filled.Share
    import androidx.compose.material.icons.automirrored.filled.TrendingDown
    import androidx.compose.material.icons.automirrored.filled.TrendingUp
    import androidx.compose.material.icons.filled.EditNote
    import androidx.compose.material.icons.outlined.EditNote
    import androidx.compose.material3.*
    import androidx.compose.runtime.*
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.hapticfeedback.HapticFeedbackType
    import androidx.compose.ui.platform.LocalContext
    import androidx.compose.ui.platform.LocalHapticFeedback
    import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.graphics.Color
    import com.n380.scorecounter.R
    import com.n380.scorecounter.model.Player
    import com.n380.scorecounter.model.PlayerRecord
    import com.n380.scorecounter.model.calculateRankings
    import com.n380.scorecounter.ui.common.AutoResizedText
    import com.n380.scorecounter.ui.common.ConfettiExplosion
    import com.n380.scorecounter.ui.common.ScoreChart
    import com.n380.scorecounter.ui.common.buildMatchShareText
    import com.n380.scorecounter.ui.common.formatTime
    import com.n380.scorecounter.ui.common.shareMatchReport
    import com.n380.scorecounter.ui.counter.AwardCard
    import com.n380.scorecounter.ui.counter.PlayerResultCard
    import com.n380.scorecounter.ui.common.AppInfoDialog
    import com.n380.scorecounter.ui.common.AppInfoPresets
    import com.n380.scorecounter.viewmodel.MatchViewModel
    import kotlinx.coroutines.launch

    /**
     * ====================================================================
     * SCHERMATA RISULTATI ORIZZONTALE (ResultsScreenLandscape.kt)
     * ====================================================================
     * Design System a 2 Colonne Asimmetriche:
     * - Sinistra (~40%): Titolo, barra riepilogativa (durata, criterio vittoria, Condividi), Classifica + Dock (Rivincita / Home).
     * - Destra (~60%): Grafico dell'andamento punteggi e griglia dei Premi della Partita.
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
                // COLONNA SINISTRA (40% LARGHEZZA): CLASSIFICA & BOTTONI D'AZIONE
                // ====================================================================
                Column(
                    modifier = Modifier
                        .weight(0.40f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // INTESTAZIONE E CLASSIFICA GIOCATORI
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
                        ) {
                            // Titolo della sfida pulito a tutta larghezza
                            AutoResizedText(
                                text = viewModel.matchTitle.ifEmpty { stringResource(R.string.titolo_sfida_default) },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp)
                            )

                            // 🧠 FASCIA UNIFICATA METADATI + CONDIVIDI:
                            // Raccoglie durata, criterio di vittoria e pulsante Condividi su una singola riga
                            // dentro una Surface 'surface' semi-trasparente per staccare nettamente dal fondo 'surfaceVariant'.
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Durata + Criterio di vittoria affiancati sulla sinistra
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (viewModel.matchDurationSeconds > 0) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Schedule,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                // 🧠 FORMATTAZIONE DURATA: formatTime restituisce "MM:SS" (<1h) o "Xh YYm" (>=1h) su 1 singola riga.
                                                Text(
                                                    text = formatTime(viewModel.matchDurationSeconds),
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }

                                            // Separatore verticale discreto tra durata e modalità vittoria
                                            Box(
                                                modifier = Modifier
                                                    .width(1.dp)
                                                    .height(14.dp)
                                                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                            )
                                        }

                                        val isLowest = viewModel.isLowestScoreWins
                                        val criterionText = stringResource(if (isLowest) R.string.badge_punteggio_minimo else R.string.badge_punteggio_massimo)
                                        Icon(
                                            imageVector = if (isLowest) Icons.AutoMirrored.Filled.TrendingDown else Icons.AutoMirrored.Filled.TrendingUp,
                                            contentDescription = criterionText,
                                            tint = if (isLowest) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    val hasNote = !currentNote.isNullOrBlank()

                                    // Separatore verticale prima del gruppo pulsanti d'azione
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height(16.dp)
                                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                    )

                                    // Gruppo pulsanti azione circolari affiancati (Nota e Condividi) senza separatore tra di essi
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        // 🧠 GERARCHIA CROMATICA E STATO NOTA (Material 3 Expressive):
                                        // - Nota assente (vuota): colore tenue `surfaceVariant` e icona tracciata `Outlined.EditNote`.
                                        //   Il pulsante resta attivo e cliccabile invitando all'azione senza rubare attenzione al vincitore.
                                        // - Nota presente (salvata): colore primario pieno `primary` e icona piena `Filled.EditNote`.
                                        val noteContainerColor by animateColorAsState(
                                            targetValue = if (hasNote) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                            },
                                            animationSpec = tween(durationMillis = 220),
                                            label = "noteContainerColorLandscape"
                                        )

                                        val noteContentColor by animateColorAsState(
                                            targetValue = if (hasNote) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            animationSpec = tween(durationMillis = 220),
                                            label = "noteContentColorLandscape"
                                        )

                                        // PULSANTE NOTA PARTITA (Squadrato con angoli arrotondati 11.dp, coordinato con Condividi)
                                        FilledTonalIconButton(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                showNoteDialog = true
                                            },
                                            modifier = Modifier.size(34.dp),
                                            shape = RoundedCornerShape(11.dp),
                                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                containerColor = noteContainerColor,
                                                contentColor = noteContentColor
                                            )
                                        ) {
                                            Icon(
                                                imageVector = if (hasNote) Icons.Filled.EditNote else Icons.Outlined.EditNote,
                                                contentDescription = stringResource(R.string.desc_icona_nota_partita),
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }

                                        val activeColorScheme = MaterialTheme.colorScheme

                                        // PULSANTE CONDIVIDI RISULTATI (Allineato sulla riga dei metadati)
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
                                            modifier = Modifier.size(34.dp),
                                            shape = RoundedCornerShape(11.dp),
                                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Share,
                                                contentDescription = stringResource(R.string.desc_condividi),
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Lista Classifica Scorrevole
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // 🧠 GESTIONE EX-AEQUO (PAREGGIO):
                                // Calcoliamo le posizioni affinché tutti i giocatori a pari merito al 1° posto
                                // ricevano position = 1 e la medesima evidenziazione grafica con trofeo e shimmer.
                                val rankedWithPositions = remember(rankedPlayers) {
                                    calculateRankings(rankedPlayers) { it.score }
                                }

                                rankedWithPositions.forEach { (player, position) ->
                                    PlayerResultCard(
                                        player = player,
                                        position = position
                                    )
                                }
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
                            // TASTO SECONDARIO TONALE (A SINISTRA): RIVINCITA
                            // Colore 'primaryContainer' attenuato (alpha = 0.72f) con 'onPrimaryContainer'
                            // per mantenere testo e icona scuri in Dark Mode e adattivi in ogni tema.
                            FilledTonalButton(
                                onClick = {
                                    if (!isClosing) {
                                        onIsClosingChange(true)
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        onNavigateToCounter()
                                    }
                                },
                                modifier = Modifier.weight(1f).height(52.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Filled.Replay, null, modifier = Modifier.padding(end = 6.dp).size(20.dp))
                                AutoResizedText(
                                    text = stringResource(R.string.btn_rivincita),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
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
                                modifier = Modifier.weight(1f).height(52.dp),
                                shape = RoundedCornerShape(16.dp),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(Icons.Filled.Home, null, modifier = Modifier.padding(end = 6.dp).size(20.dp))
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
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // INTESTAZIONE GRAFICO + ICONA INFO
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ShowChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            AutoResizedText(
                                text = stringResource(R.string.titolo_andamento_punteggi),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.weight(1f))

                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    showChartInfoDialog = true
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Filled.Info, stringResource(R.string.desc_info_grafico), tint = MaterialTheme.colorScheme.primary)
                            }
                        }

                        val recordsForChart = viewModel.players.map {
                            PlayerRecord(it.name, it.score, it.scoreHistory.toList(), it.fireComboCount, it.color)
                        }

                        // CONTAINER DEL GRAFICO (Altezza estesa a 270.dp per massima leggibilità della curva in landscape)
                        Card(
                            modifier = Modifier.fillMaxWidth().height(270.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            ScoreChart(
                                players = recordsForChart,
                                isDetailed = true,
                                showTimeZoom = true, // 🧠 ATTIVA I CONTROLLI DI ZOOM A QUARTI E PANORAMICA TEMPORALE INTERATTIVA IN LANDSCAPE
                                durationSeconds = viewModel.matchDurationSeconds, // Passiamo la durata reale della sfida
                                modifier = Modifier.fillMaxSize().padding(12.dp)
                            )
                        }

                        // AREA PREMI PARTITA (Nascosta se l'impostazione "Nascondi premi di partita" è attiva)
                        if (!viewModel.hideMatchAwards && (cecchinoStat != null || inarrestabileStat != null || gamberoStat != null || feniceStat != null || dittatoreStat != null || predatoreStat != null || testaATestaStat != null || lumacaStat != null || dieselStat != null)) {
                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.EmojiEvents, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                AutoResizedText(
                                    text = stringResource(R.string.btn_premi_partita),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            // GRIGLIA PREMI 2 COLONNE
                            val activeAwards = listOfNotNull(
                                cecchinoStat?.let { Pair("cecchino", it) },
                                inarrestabileStat?.let { Pair("inarrestabile", it) },
                                gamberoStat?.let { Pair("gambero", it) },
                                feniceStat?.let { Pair("fenice", it) },
                                dittatoreStat?.let { Pair("dittatore", it) },
                                predatoreStat?.let { Pair("predatore", it) },
                                testaATestaStat?.let { Pair("testaatesta", it) },
                                lumacaStat?.let { Pair("lumaca", it) },
                                dieselStat?.let { Pair("diesel", it) }
                            )

                            activeAwards.chunked(2).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowItems.forEach { award ->
                                        Box(modifier = Modifier.weight(1f)) {
                                            when (award.first) {
                                                "cecchino" -> {
                                                    val data = award.second as Pair<Player, Int>
                                                    AwardCard(
                                                        icon = "🎯",
                                                        title = stringResource(R.string.premio_cecchino),
                                                        playerName = data.first.name,
                                                        playerColorInt = data.first.color,
                                                        valueText = stringResource(
                                                            if (viewModel.isLowestScoreWins) R.string.label_punti_negativi else R.string.label_punti_positivi,
                                                            data.second
                                                        )
                                                    )
                                                }
                                                "inarrestabile" -> {
                                                    val data = award.second as Pair<Player, Int>
                                                    AwardCard(
                                                        icon = "🔥",
                                                        title = stringResource(R.string.premio_inarrestabile),
                                                        playerName = data.first.name,
                                                        playerColorInt = data.first.color,
                                                        valueText = stringResource(
                                                            R.string.label_combo,
                                                            data.second
                                                        )
                                                    )
                                                }
                                                "gambero" -> {
                                                    val data = award.second as Pair<Player, Int>
                                                    AwardCard(
                                                        icon = "🦞",
                                                        title = stringResource(R.string.premio_gambero),
                                                        playerName = data.first.name,
                                                        playerColorInt = data.first.color,
                                                        valueText = stringResource(
                                                            if (viewModel.isLowestScoreWins) R.string.label_punti_positivi else R.string.label_punti_negativi,
                                                            data.second
                                                        )
                                                    )
                                                }
                                                "fenice" -> {
                                                    val data = award.second as Pair<Player, Int>
                                                    AwardCard(
                                                        icon = "🦅",
                                                        title = stringResource(R.string.premio_fenice),
                                                        playerName = data.first.name,
                                                        playerColorInt = data.first.color,
                                                        valueText = stringResource(
                                                            if (viewModel.isLowestScoreWins) R.string.label_punti_negativi else R.string.label_punti_positivi,
                                                            data.second
                                                        )
                                                    )
                                                }
                                                "dittatore" -> {
                                                    val data = award.second as Pair<Player, Int>
                                                    AwardCard(
                                                        icon = "👑",
                                                        title = stringResource(R.string.premio_dittatore),
                                                        playerName = data.first.name,
                                                        playerColorInt = data.first.color,
                                                        valueText = pluralStringResource(
                                                            R.plurals.plural_turni,
                                                            data.second,
                                                            data.second
                                                        )
                                                    )
                                                }
                                                "predatore" -> {
                                                    val data = award.second as Pair<Player, Int>
                                                    AwardCard(
                                                        icon = "🐺",
                                                        title = stringResource(R.string.premio_predatore),
                                                        playerName = data.first.name,
                                                        playerColorInt = data.first.color,
                                                        valueText = pluralStringResource(
                                                            R.plurals.plural_sorpassi,
                                                            data.second,
                                                            data.second
                                                        )
                                                    )
                                                }
                                                "testaatesta" -> {
                                                    val data = award.second as Pair<Player, Player>
                                                    AwardCard(
                                                        icon = "🤝",
                                                        title = stringResource(R.string.premio_testa_a_testa),
                                                        playerName = stringResource(
                                                            R.string.label_testa_a_testa_valore,
                                                            data.first.name,
                                                            data.second.name
                                                        ),
                                                        playerColorInt = data.first.color,
                                                        valueText = ""
                                                    )
                                                }
                                                "lumaca" -> {
                                                    val data = award.second as Pair<Player, Int>
                                                    AwardCard(
                                                        icon = "🐌",
                                                        title = stringResource(R.string.premio_lumaca),
                                                        playerName = data.first.name,
                                                        playerColorInt = data.first.color,
                                                        valueText = pluralStringResource(
                                                            R.plurals.plural_variazioni,
                                                            data.second,
                                                            data.second
                                                        )
                                                    )
                                                }
                                                "diesel" -> {
                                                    val data = award.second as Pair<Player, Int>
                                                    AwardCard(
                                                        icon = "🚂",
                                                        title = stringResource(R.string.premio_diesel),
                                                        playerName = data.first.name,
                                                        playerColorInt = data.first.color,
                                                        valueText = stringResource(
                                                            R.string.label_percentuale,
                                                            data.second
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (rowItems.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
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