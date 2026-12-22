package com.n380.scorecounter.ui.results

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
 * COMPONENTE OVERLAY ANALISI PARTITA ORIZZONTALE (MatchAnalysisOverlayLandscape.kt)
 * ====================================================================
 * Allineato alla struttura a 2 colonne asimmetriche di `ResultsScreenLandscape.kt`,
 * preservando al tempo stesso le unicità dell'analisi dello storico:
 * - Sinistra (40% smartphone / 42% tablet): Titolo "Analisi partita" fuori dalla card,
 *   tavolo contenitivo con riepilogo sfida (titolo + vincitore), `MatchSectionCard`
 *   "Classifica finale" (con footer criterio di vittoria), nota espandibile della partita
 *   e dock inferiore ancorato con il pulsante primario "Chiudi analisi".
 * - Destra (60% smartphone / 58% tablet): Tavolo scorrevole con `MatchSectionCard`
 *   "Andamento punteggi" (grafico proporzionato come in `ResultsScreenLandscape` + footer durata)
 *   seguita da `MatchSectionCard` "Premi partita" (colonna singola su smartphone, griglia a
 *   2 colonne su tablet).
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
    // Distingue i veri tablet/foldable dagli smartphone semplicemente ruotati in landscape
    val isTablet = LocalConfiguration.current.smallestScreenWidthDp >= 600
    val compactMode = !isTablet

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
            AppBackground(style = backgroundStyle)

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding() // Protezione da orologio e notifiche di sistema
                    .displayCutoutPadding() // Protezione da notch/fori camera in landscape
                    .navigationBarsPadding() // Protezione dalla barra di navigazione Android
                    .padding(
                        horizontal = if (isTablet) 24.dp else 16.dp,
                        vertical = if (isTablet) 14.dp else 8.dp
                    ),
                horizontalArrangement = Arrangement.spacedBy(if (isTablet) 20.dp else 16.dp)
            ) {
                // ====================================================================
                // COLONNA SINISTRA: TITOLO, RIEPILOGO, CLASSIFICA, NOTA & DOCK
                // ====================================================================
                Column(
                    modifier = Modifier
                        .weight(if (isTablet) 0.42f else 0.40f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Intestazione pagina fuori dalla card (coerente con Home, Nuova sfida e ResultsScreenLandscape)
                    AutoResizedText(
                        text = stringResource(R.string.titolo_analisi_partita),
                        style = if (isTablet) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 4.dp, bottom = 6.dp)
                    )

                    // Tavolo contenitivo scorrevole (surfaceVariant): ospita riepilogo, classifica e nota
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
                                .verticalScroll(leftScrollState)
                                .padding(if (isTablet) 14.dp else 10.dp),
                            verticalArrangement = Arrangement.spacedBy(if (isTablet) 12.dp else 10.dp)
                        ) {
                            // 0. Riepilogo sfida (unicità dell'analisi dello storico: titolo + vincitore)
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.Start,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    AutoResizedText(
                                        text = match.title.ifEmpty { stringResource(R.string.titolo_sfida_default) },
                                        style = if (isTablet) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    AutoResizedText(
                                        text = stringResource(
                                            R.string.label_vinta_da_con_punti,
                                            match.getWinnerFormattedNames(),
                                            actualWinningScore
                                        ),
                                        style = (if (isTablet) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.labelLarge).copy(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            // 1. Classifica finale (MatchSectionCard + ResultPlayerRow + Footer criterio)
                            MatchSectionCard(
                                title = stringResource(R.string.titolo_classifica_finale),
                                icon = Icons.Filled.EmojiEvents,
                                compactMode = compactMode,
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
                                            compact = compactMode
                                        )
                                    }
                                }

                                // Footer discreto integrato: criterio di vittoria senza aspetto da pulsante
                                ResultsStandingsFooter(
                                    isLowestScoreWins = match.isLowestScoreWins,
                                    targetScore = "",
                                    compact = compactMode
                                )
                            }

                            // 2. Nota partita (unicità dell'analisi dello storico: espandibile e modificabile)
                            MatchNoteAnalysisSection(
                                note = currentNote,
                                onSaveNote = handleSaveNote,
                                onExpanded = { noteExpandScrollTrigger++ }
                            )
                        }
                    }

                    // Dock inferiore sinistro: pulsante primario "Chiudi analisi" (coerente con ResultsScreenLandscape)
                    Surface(
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.95f),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ) {
                        Box(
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
                                    .height(if (isTablet) 56.dp else 50.dp),
                                shape = RoundedCornerShape(18.dp),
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
                // COLONNA DESTRA: GRAFICO & PREMI PARTITA (COME ResultsScreenLandscape)
                // ====================================================================
                // La colonna destra scorre verticalmente e ospita prima "Andamento punteggi"
                // con altezza proporzionata al grafico e subito sotto "Premi partita".
                Card(
                    modifier = Modifier
                        .weight(if (isTablet) 0.58f else 0.60f)
                        .fillMaxHeight(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(if (isTablet) 14.dp else 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // SEZIONE 1: ANDAMENTO PUNTEGGI (Altezza proporzionata come in ResultsScreenLandscape)
                        MatchSectionCard(
                            title = stringResource(R.string.titolo_andamento_punteggi),
                            icon = Icons.AutoMirrored.Filled.ShowChart,
                            compactMode = compactMode,
                            modifier = Modifier.fillMaxWidth(),
                            trailingHeaderContent = {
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
                        ) {
                            ScoreChart(
                                players = match.allPlayers,
                                isDetailed = true,
                                durationSeconds = match.durationSeconds,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    // 260.dp su smartphone landscape (identico a ResultsScreenLandscape),
                                    // 340.dp su tablet per sfruttare il maggior respiro verticale
                                    .height(if (isTablet) 340.dp else 260.dp)
                            )

                            // Footer discreto integrato: durata effettiva della sfida (se > 0)
                            ResultsChartDurationFooter(
                                durationSeconds = match.durationSeconds,
                                maxDurationSeconds = null,
                                compact = compactMode
                            )
                        }

                        // SEZIONE 2: PREMI PARTITA (Sotto il grafico, come in ResultsScreenLandscape)
                        // Colonna singola su smartphone landscape per massima leggibilità;
                        // griglia a 2 colonne su tablet landscape per valorizzare lo spazio orizzontale.
                        if (!hideMatchAwards && activeAwards.isNotEmpty()) {
                            MatchSectionCard(
                                title = stringResource(R.string.btn_premi_partita),
                                icon = Icons.Filled.EmojiEvents,
                                compactMode = compactMode,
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
                                                        ResultAwardRow(
                                                            award = award,
                                                            compact = false
                                                        )
                                                    }
                                                }
                                                // Spaziatore invisibile per mantenere allineamento in caso di numero dispari di premi
                                                if (rowItems.size == 1) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                } else {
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
