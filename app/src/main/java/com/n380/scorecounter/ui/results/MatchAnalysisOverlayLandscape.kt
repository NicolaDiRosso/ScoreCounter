package com.n380.scorecounter.ui.results

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.n380.scorecounter.R
import com.n380.scorecounter.model.MatchRecord
import com.n380.scorecounter.model.Player
import com.n380.scorecounter.model.getHistoricalCecchino
import com.n380.scorecounter.model.getHistoricalDiesel
import com.n380.scorecounter.model.getHistoricalDittatore
import com.n380.scorecounter.model.getHistoricalFenice
import com.n380.scorecounter.model.getHistoricalGambero
import com.n380.scorecounter.model.getHistoricalInarrestabile
import com.n380.scorecounter.model.getHistoricalLumaca
import com.n380.scorecounter.model.getHistoricalPredatore
import com.n380.scorecounter.model.getHistoricalTestaATesta
import com.n380.scorecounter.model.getRankedPlayers
import com.n380.scorecounter.model.getWinnerFormattedNames
import com.n380.scorecounter.model.getWinners
import com.n380.scorecounter.ui.common.AppBackground
import com.n380.scorecounter.ui.common.AutoResizedText
import com.n380.scorecounter.ui.common.BackgroundStyle
import com.n380.scorecounter.ui.common.ScoreChart
import com.n380.scorecounter.ui.common.formatTime
import com.n380.scorecounter.ui.common.AppInfoDialog
import com.n380.scorecounter.ui.common.AppInfoPresets
import com.n380.scorecounter.ui.counter.AwardCard
import com.n380.scorecounter.ui.counter.PlayerResultCard
import kotlinx.coroutines.withTimeoutOrNull

/**
 * ====================================================================
 * COMPONENTE OVERLAY ANALISI PARTITA ORIZZONTALE (MatchAnalysisOverlayLandscape.kt)
 * ====================================================================
 * Design System a 2 Colonne Asimmetriche (coerente con HomeScreenLandscape e CreateMatchScreenLandscape):
 * - Sinistra (~40%): Titolo schermata "Analisi partita" in alto a sinistra fuori dalla card,
 *   Card con scheda riepilogativa match + Premi della Partita + Nota, e Dock ancorato "Chiudi Analisi".
 * - Destra (~60%): Grafico a linee a TUTTA ALTEZZA con cronologia completa.
 * ====================================================================
 */
@Composable
fun MatchAnalysisOverlayLandscape(
    match: MatchRecord,
    hideMatchAwards: Boolean = false,
    backgroundStyle: BackgroundStyle = BackgroundStyle.ICONS,
    showChartInfoDialog: Boolean = false,
    onShowChartInfoDialogChange: (Boolean) -> Unit = {},
    onSaveNote: (String) -> Unit = {},
    onClose: () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    // 🧠 GESTIONE STATO DIALOGHI INFO (Chart):
    // Se non gestito esternamente, manteniamo lo stato localmente all'overlay
    var internalShowChartDialog by remember { mutableStateOf(false) }

    val actualShowChartDialog = showChartInfoDialog || internalShowChartDialog
    val effectiveOnShowChart: (Boolean) -> Unit = {
        internalShowChartDialog = it
        onShowChartInfoDialogChange(it)
    }

    // 🧠 STATO REATTIVO DELLA NOTA:
    // Mantiene sincronizzata l'anteprima espandibile in tempo reale al salvataggio
    var currentNote by rememberSaveable(match.timestamp, match.note) {
        mutableStateOf(match.note)
    }
    val handleSaveNote: (String) -> Unit = { updatedNote ->
        currentNote = updatedNote.trim().ifEmpty { null }
        onSaveNote(updatedNote)
    }

    val leftScrollState = rememberScrollState()
    var noteExpandScrollTrigger by remember { mutableIntStateOf(0) }

    // 🧠 AUTO-SCROLL FRAME-BY-FRAME IN LANDSCAPE:
    // Accompagna l'espansione della nota sulla colonna sinistra senza ritardi né saltelli
    LaunchedEffect(noteExpandScrollTrigger) {
        if (noteExpandScrollTrigger > 0) {
            withTimeoutOrNull(340L) {
                snapshotFlow { leftScrollState.maxValue }
                    .collect { maxVal ->
                        if (leftScrollState.value < maxVal) {
                            leftScrollState.scrollTo(maxVal)
                        }
                    }
            }
        }
    }

    // CALCOLO PREMI STORICI
    val storiciCecchino = remember(match) { match.getHistoricalCecchino() }
    val storiciInarrestabile = remember(match) { match.getHistoricalInarrestabile() }
    val storiciGambero = remember(match) { match.getHistoricalGambero() }
    val storiciFenice = remember(match) { match.getHistoricalFenice() }
    val storiciDittatore = remember(match) { match.getHistoricalDittatore() }
    val storiciPredatore = remember(match) { match.getHistoricalPredatore() }
    val storiciTestaATesta = remember(match) { match.getHistoricalTestaATesta() }
    val storiciLumaca = remember(match) { match.getHistoricalLumaca() }
    val storiciDiesel = remember(match) { match.getHistoricalDiesel() }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {

            AppBackground(style = backgroundStyle)

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding() // 🧠 PROTEZIONE STATUS BAR: Evita sovrapposizioni con l'orologio di sistema
                    .displayCutoutPadding() // 🧠 PROTEZIONE NOTCH: Evita che fotocamere fisiche o fori coprano la UI
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // ====================================================================
                // COLONNA SINISTRA (40% LARGHEZZA): TITOLO, RIEPILOGO, PREMI & CHIUDI
                // ====================================================================
                Column(
                    modifier = Modifier
                        .weight(0.40f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // 🧠 COERENZA LANDSCAPE (IDENTICO A "Storico sfide" E "Nuova sfida"):
                    // Il titolo della schermata sta sempre in alto a sinistra SOPRA la card,
                    // con 'headlineMedium', Bold e colore 'primary'.
                    AutoResizedText(
                        text = stringResource(R.string.titolo_analisi_partita),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp, start = 2.dp)
                    )

                    // TAVOLO RIEPILOGO MATCH E PREMI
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
                            // 🧠 FASCIA UNIFICATA DATI DELLA SFIDA:
                            // Raccoglie nome della partita, vincitore, durata e criterio di vittoria
                            // dentro una Surface 'surface' semi-trasparente (alpha = 0.55f) allineata
                            // a sinistra per una lettura ordinata e immediata.
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.Start,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    // 1. Titolo della partita disputata
                                    AutoResizedText(
                                        text = match.title.ifEmpty { stringResource(R.string.titolo_sfida_default) },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    // 2. Vincitore e punteggio finale
                                    // 🧠 CALCOLO ADATTIVO DEL PUNTEGGIO VINCENTE:
                                    // 'match.getWinners()' calcola il vincitore corretto basandosi su 'isLowestScoreWins':
                                    // - Se true: estrae il punteggio MINIMO tra i partecipanti.
                                    // - Se false: estrae il punteggio MASSIMO tra i partecipanti.
                                    val actualWinningScore = match.getWinners().firstOrNull()?.score ?: match.winningScore

                                    AutoResizedText(
                                        text = stringResource(
                                            R.string.label_vinta_da_con_punti,
                                            match.getWinnerFormattedNames(),
                                            actualWinningScore
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )

                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 2.dp),
                                        thickness = 1.dp,
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                                    )

                                    // 3. Metadati tecnici: Durata | Criterio di vittoria
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (match.durationSeconds > 0) {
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
                                                    text = formatTime(match.durationSeconds),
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

                                        val isLowest = match.isLowestScoreWins
                                        Row(
                                            modifier = Modifier.weight(1f, fill = false),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isLowest) Icons.AutoMirrored.Filled.TrendingDown else Icons.AutoMirrored.Filled.TrendingUp,
                                                contentDescription = null,
                                                tint = if (isLowest) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            AutoResizedText(
                                                text = stringResource(if (isLowest) R.string.badge_punteggio_minimo else R.string.badge_punteggio_massimo),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isLowest) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            // Area Scorrevole Classifica, Premi Partita e Nota
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(leftScrollState),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // --- SEZIONE: CLASSIFICA FINALE GIOCATORI ---
                                // 🧠 ORDINAMENTO ADATTIVO AL CRITERIO DI VITTORIA:
                                // 'match.getRankedPlayers()' ordina i partecipanti in base a 'isLowestScoreWins':
                                // - Se true: il 1° posto spetta al punteggio minore (es. 5 pt vince su 12 pt).
                                // - Se false: il 1° posto spetta al punteggio maggiore (es. 12 pt vince su 5 pt).
                                val rankedPlayersWithPositions = remember(match) { match.getRankedPlayers() }

                                rankedPlayersWithPositions.forEach { (playerRecord, position) ->
                                    val tempPlayer = remember(playerRecord) {
                                        Player(playerRecord.name, playerRecord.score).apply {
                                            color = playerRecord.color
                                        }
                                    }
                                    PlayerResultCard(
                                        player = tempPlayer,
                                        position = position
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))
                                if (!hideMatchAwards && (storiciCecchino != null || storiciInarrestabile != null || storiciGambero != null || storiciFenice != null || storiciDittatore != null || storiciPredatore != null || storiciTestaATesta != null || storiciLumaca != null || storiciDiesel != null)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.EmojiEvents,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        AutoResizedText(
                                            text = stringResource(R.string.btn_premi_partita),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    // CARTE PREMI STORICI
                                    storiciCecchino?.let { (player, punti) ->
                                        AwardCard(
                                            icon = "🎯",
                                            title = stringResource(R.string.premio_cecchino),
                                            playerName = player.name,
                                            playerColorInt = player.color,
                                            valueText = stringResource(
                                                if (match.isLowestScoreWins) R.string.label_punti_negativi else R.string.label_punti_positivi,
                                                punti
                                            )
                                        )
                                    }

                                    storiciInarrestabile?.let { (player, combo) ->
                                        AwardCard(
                                            icon = "🔥",
                                            title = stringResource(R.string.premio_inarrestabile),
                                            playerName = player.name,
                                            playerColorInt = player.color,
                                            valueText = stringResource(R.string.label_combo, combo)
                                        )
                                    }

                                    storiciGambero?.let { (player, punti) ->
                                        AwardCard(
                                            icon = "🦞",
                                            title = stringResource(R.string.premio_gambero),
                                            playerName = player.name,
                                            playerColorInt = player.color,
                                            valueText = stringResource(
                                                if (match.isLowestScoreWins) R.string.label_punti_positivi else R.string.label_punti_negativi,
                                                punti
                                            )
                                        )
                                    }

                                    storiciFenice?.let { (player, punti) ->
                                        AwardCard(
                                            icon = "🦅",
                                            title = stringResource(R.string.premio_fenice),
                                            playerName = player.name,
                                            playerColorInt = player.color,
                                            valueText = stringResource(
                                                if (match.isLowestScoreWins) R.string.label_punti_negativi else R.string.label_punti_positivi,
                                                punti
                                            )
                                        )
                                    }

                                    storiciDittatore?.let { (player, turni) ->
                                        AwardCard(
                                            icon = "👑",
                                            title = stringResource(R.string.premio_dittatore),
                                            playerName = player.name,
                                            playerColorInt = player.color,
                                            valueText = pluralStringResource(R.plurals.plural_turni, turni, turni)
                                        )
                                    }

                                    storiciPredatore?.let { (player, sorpassi) ->
                                        AwardCard(
                                            icon = "🐺",
                                            title = stringResource(R.string.premio_predatore),
                                            playerName = player.name,
                                            playerColorInt = player.color,
                                            valueText = pluralStringResource(R.plurals.plural_sorpassi, sorpassi, sorpassi)
                                        )
                                    }

                                    storiciTestaATesta?.let { (p1, p2) ->
                                        AwardCard(
                                            icon = "🤝",
                                            title = stringResource(R.string.premio_testa_a_testa),
                                            playerName = stringResource(
                                                R.string.label_testa_a_testa_valore,
                                                p1.name,
                                                p2.name
                                            ),
                                            playerColorInt = p1.color,
                                            valueText = "" // Nessun valore extra numerico da mostrare
                                        )
                                    }

                                    storiciLumaca?.let { (player, variazioni) ->
                                        AwardCard(
                                            icon = "🐌",
                                            title = stringResource(R.string.premio_lumaca),
                                            playerName = player.name,
                                            playerColorInt = player.color,
                                            valueText = pluralStringResource(R.plurals.plural_variazioni, variazioni, variazioni)
                                        )
                                    }

                                    storiciDiesel?.let { (player, percentuale) ->
                                        AwardCard(
                                            icon = "🚂",
                                            title = stringResource(R.string.premio_diesel),
                                            playerName = player.name,
                                            playerColorInt = player.color,
                                            valueText = stringResource(
                                                R.string.label_percentuale,
                                                percentuale
                                            )
                                        )
                                    }
                                }

                                // --- SEZIONE: NOTA PARTITA (ESPANDIBILE E MODIFICABILE) ---
                                Spacer(modifier = Modifier.height(4.dp))
                                MatchNoteAnalysisSection(
                                    note = currentNote,
                                    onSaveNote = handleSaveNote,
                                    onExpanded = { noteExpandScrollTrigger++ }
                                )
                            }
                        }
                    }

                    // TASTO CHIUDI ANALISI ANCORATO IN BASSO A SINISTRA (Stile ResultsScreenLandscape)
                    Surface(
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.95f),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onClose()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(16.dp),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.desc_chiudi_icon),
                                    modifier = Modifier
                                        .padding(end = 6.dp)
                                        .size(20.dp)
                                )
                                AutoResizedText(
                                    text = stringResource(R.string.btn_chiudi_analisi),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // ====================================================================
                // COLONNA DESTRA (60% LARGHEZZA): GRAFICO SCORECHART A TUTTA ALTEZZA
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
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Header Sezione Grafico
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
                                    effectiveOnShowChart(true)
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

                        // GRAFICO A TUTTA ALTEZZA
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            ScoreChart(
                                players = match.allPlayers,
                                isDetailed = true,
                                durationSeconds = match.durationSeconds,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp)
                            )
                        }
                    }
                }
            }

            // POPUP GUIDA GRAFICO (Componente Adattivo)
            if (actualShowChartDialog) {
                AppInfoDialog(
                    config = AppInfoPresets.chartGuide(),
                    onDismissRequest = {
                        effectiveOnShowChart(false)
                    }
                )
            }

        }
    }
}