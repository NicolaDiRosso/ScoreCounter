package com.n380.scorecounter.ui.results

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.n380.scorecounter.R
import com.n380.scorecounter.model.MatchRecord
import com.n380.scorecounter.model.Player
import com.n380.scorecounter.model.getRankedPlayers
import com.n380.scorecounter.model.getWinnerFormattedNames
import com.n380.scorecounter.model.getWinners
import com.n380.scorecounter.ui.common.AppBackground
import com.n380.scorecounter.ui.common.AppInfoDialog
import com.n380.scorecounter.ui.common.AppInfoPresets
import com.n380.scorecounter.ui.common.AutoResizedText
import com.n380.scorecounter.ui.common.BackgroundStyle
import com.n380.scorecounter.ui.common.ScoreChart
import com.n380.scorecounter.ui.creatematch.MatchSectionCard
import kotlinx.coroutines.withTimeoutOrNull

/**
 * ====================================================================
 * COMPONENTE SCHERMATA: OVERLAY ANALISI PARTITA
 * ====================================================================
 * Gestisce esclusivamente la visualizzazione in primo piano di classifica, grafico,
 * premi e nota di una partita passata. Allineata allo stile Material 3 Expressive di
 * `ResultsScreen.kt` e `ResultsComponents.kt`, con adattamento dedicato per smartphone
 * portrait, landscape (`MatchAnalysisOverlayLandscape`) e tablet/foldable.
 */
@Composable
fun MatchAnalysisOverlay(
    match: MatchRecord,
    hideMatchAwards: Boolean = false,
    backgroundStyle: BackgroundStyle = BackgroundStyle.ICONS,
    onSaveNote: (String) -> Unit = {}, // Callback per salvare la nota aggiornata nello storico
    onClose: () -> Unit // Funzione lambda chiamata quando si preme "Chiudi Analisi"
) {
    val haptic = LocalHapticFeedback.current
    val configuration = LocalConfiguration.current

    // Distinzione esplicita tra tablet/foldable e smartphone ruotato in orizzontale
    val isTablet = configuration.smallestScreenWidthDp >= 600
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    // Controllo visibilità della guida alla lettura del grafico.
    var showChartInfoDialog by rememberSaveable { mutableStateOf(false) }

    // 🧠 STATO REATTIVO DELLA NOTA (Ottimistico + Sopravvive alla rotazione):
    // Anche se il chiamante passa uno snapshot statico di `MatchRecord`, manteniamo
    // sincronizzata la nota localmente oltre a propagare il salvataggio al ViewModel.
    var currentNote by rememberSaveable(match.timestamp, match.note) {
        mutableStateOf(match.note)
    }
    val handleSaveNote: (String) -> Unit = { updatedNote ->
        currentNote = updatedNote.trim().ifEmpty { null }
        onSaveNote(updatedNote)
    }

    if (isLandscape) {
        // ====================================================================
        // ORIENTAMENTO ORIZZONTALE (LANDSCAPE) -> DELEGATO A MatchAnalysisOverlayLandscape.kt
        // ====================================================================
        MatchAnalysisOverlayLandscape(
            match = match.copy(note = currentNote),
            hideMatchAwards = hideMatchAwards,
            backgroundStyle = backgroundStyle,
            showChartInfoDialog = showChartInfoDialog,
            onShowChartInfoDialogChange = { showChartInfoDialog = it },
            onSaveNote = handleSaveNote,
            onClose = onClose
        )
    } else {
        // ====================================================================
        // ORIENTAMENTO VERTICALE (PORTRAIT SMARTPHONE & TABLET)
        // ====================================================================
        val scrollState = rememberScrollState()
        var noteExpandScrollTrigger by remember { mutableIntStateOf(0) }

        // 🧠 AUTO-SCROLL FRAME-BY-FRAME SENZA MICRO-SCATTI:
        // Invece di usare un `delay` fisso e un `animateScrollTo` con target parziale,
        // osserviamo `snapshotFlow { scrollState.maxValue }` per tutta la durata
        // dell'animazione di espansione (340ms): ogni singolo pixel aggiunto alla card
        // viene seguito immediatamente nello stesso frame di rendering.
        LaunchedEffect(noteExpandScrollTrigger) {
            if (noteExpandScrollTrigger > 0) {
                withTimeoutOrNull(340L) {
                    snapshotFlow { scrollState.maxValue }
                        .collect { maxVal ->
                            if (scrollState.value < maxVal) {
                                scrollState.scrollTo(maxVal)
                            }
                        }
                }
            }
        }

        val activeAwards = buildHistoricalResultAwards(match)
        val rankedPlayersWithPositions = remember(match) { match.getRankedPlayers() }
        val actualWinningScore = remember(match) {
            match.getWinners().firstOrNull()?.score ?: match.winningScore
        }

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // LIVELLO 0 (Sfondo dinamico coerente con il resto dell'app)
                AppBackground(style = backgroundStyle)

                // LIVELLO 1 (Contenuto + Dock inferiore)
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // AREA DATI: centrata e limitata in larghezza su tablet portrait
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = if (isTablet) 840.dp else 640.dp)
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .displayCutoutPadding()
                            .padding(start = 16.dp, end = 16.dp, top = 12.dp)
                    ) {
                        // --- INTESTAZIONE PAGINA (Coerente con Home, Nuova sfida e ResultsScreen) ---
                        AutoResizedText(
                            text = stringResource(R.string.titolo_analisi_partita),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                        )

                        // ====================================================================
                        // ---> IL TAVOLO (Card surfaceVariant contenitiva, stile ResultsScreen) <---
                        // ====================================================================
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(bottom = 16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(scrollState)
                                    .padding(if (isTablet) 16.dp else 12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // 0. RIEPILOGO SFIDA (Titolo partita + vincitore con punteggio)
                                // I metadati tecnici (criterio vittoria e durata) sono integrati come
                                // footer discreti dentro "Classifica finale" e "Andamento punteggi".
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        horizontalAlignment = Alignment.Start,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        AutoResizedText(
                                            text = match.title.ifEmpty { stringResource(R.string.titolo_sfida_default) },
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        AutoResizedText(
                                            text = stringResource(
                                                R.string.label_vinta_da_con_punti,
                                                match.getWinnerFormattedNames(),
                                                actualWinningScore
                                            ),
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                // 1. SEZIONE: CLASSIFICA FINALE (MatchSectionCard + ResultPlayerRow + Footer)
                                MatchSectionCard(
                                    title = stringResource(R.string.titolo_classifica_finale),
                                    icon = Icons.Filled.EmojiEvents,
                                    compactMode = !isTablet,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        rankedPlayersWithPositions.forEach { (playerRecord, position) ->
                                            val tempPlayer = remember(playerRecord) {
                                                Player(playerRecord.name, playerRecord.score).apply {
                                                    color = playerRecord.color
                                                }
                                            }
                                            ResultPlayerRow(
                                                player = tempPlayer,
                                                position = position,
                                                compact = false
                                            )
                                        }
                                    }

                                    // Footer discreto integrato: criterio di vittoria
                                    ResultsStandingsFooter(
                                        isLowestScoreWins = match.isLowestScoreWins,
                                        targetScore = ""
                                    )
                                }

                                // 2. SEZIONE: ANDAMENTO PUNTEGGI (MatchSectionCard + ScoreChart + Footer durata)
                                MatchSectionCard(
                                    title = stringResource(R.string.titolo_andamento_punteggi),
                                    icon = Icons.AutoMirrored.Filled.ShowChart,
                                    compactMode = !isTablet,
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
                                        players = match.allPlayers,
                                        isDetailed = true,
                                        durationSeconds = match.durationSeconds,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(if (isTablet) 340.dp else 276.dp)
                                    )

                                    // Footer discreto integrato: durata effettiva della sfida (se > 0)
                                    ResultsChartDurationFooter(
                                        durationSeconds = match.durationSeconds,
                                        maxDurationSeconds = null
                                    )
                                }

                                // 3. SEZIONE: PREMI PARTITA (MatchSectionCard + ResultAwardRow)
                                // Su tablet portrait i premi sono organizzati in griglia a 2 colonne.
                                if (!hideMatchAwards && activeAwards.isNotEmpty()) {
                                    MatchSectionCard(
                                        title = stringResource(R.string.btn_premi_partita),
                                        icon = Icons.Filled.EmojiEvents,
                                        compactMode = !isTablet,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        if (isTablet) {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                activeAwards.chunked(2).forEach { rowItems ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        rowItems.forEach { award ->
                                                            Box(modifier = Modifier.weight(1f)) {
                                                                ResultAwardRow(award = award)
                                                            }
                                                        }
                                                        if (rowItems.size == 1) {
                                                            Spacer(modifier = Modifier.weight(1f))
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                activeAwards.forEach { award ->
                                                    ResultAwardRow(award = award)
                                                }
                                            }
                                        }
                                    }
                                }

                                // 4. SEZIONE: NOTA PARTITA (Espandibile e modificabile)
                                MatchNoteAnalysisSection(
                                    note = currentNote,
                                    onSaveNote = handleSaveNote,
                                    onExpanded = { noteExpandScrollTrigger++ }
                                )
                            }
                        }
                    }

                    // ====================================================================
                    // ---> DOCK INFERIORE (Uniformato a ResultsScreen.kt) <---
                    // ====================================================================
                    Surface(
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.95f),
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onClose()
                                },
                                modifier = Modifier
                                    .widthIn(max = if (isTablet) 420.dp else 640.dp)
                                    .fillMaxWidth()
                                    .height(60.dp),
                                shape = RoundedCornerShape(18.dp),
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
                                        .size(24.dp)
                                )
                                AutoResizedText(
                                    text = stringResource(R.string.btn_chiudi_analisi),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // POPUP GUIDA GRAFICO (Componente Adattivo)
                if (showChartInfoDialog) {
                    AppInfoDialog(
                        config = AppInfoPresets.chartGuide(),
                        onDismissRequest = {
                            showChartInfoDialog = false
                        }
                    )
                }
            }
        }
    }
}
