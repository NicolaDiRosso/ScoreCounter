package com.n380.scorecounter.ui.results

import android.content.res.Configuration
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource // 🌍 I18N: Import per il sistema di traduzione nativo Android
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.n380.scorecounter.R // 🌍 I18N: Accesso all'indice (R)estources
import com.n380.scorecounter.model.*

import com.n380.scorecounter.ui.common.AppBackground
import com.n380.scorecounter.ui.common.AutoResizedText
import com.n380.scorecounter.ui.counter.AwardCard
import com.n380.scorecounter.ui.common.BackgroundStyle
import com.n380.scorecounter.ui.common.AppInfoDialog
import com.n380.scorecounter.ui.common.AppInfoPresets
import com.n380.scorecounter.ui.common.ScoreChart
import com.n380.scorecounter.ui.common.formatTime
import com.n380.scorecounter.ui.counter.PlayerResultCard
import kotlinx.coroutines.withTimeoutOrNull

/**
 * ====================================================================
 * COMPONENTE SCHERMATA: OVERLAY ANALISI PARTITA
 * ====================================================================
 * Gestisce esclusivamente la visualizzazione in primo piano del grafico,
 * dei premi e dell'eventuale nota di una partita passata. Estratto da HomeScreen per pulizia.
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

    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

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
        // ORIENTAMENTO VERTICALE (PORTRAIT) -> OVERLAY STANDARD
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

        Surface(
            modifier = Modifier.fillMaxSize(),
            // Riportiamo il colore a solido (senza alpha) perché lo sfondo a icone
            // riempirà visivamente lo spazio.
            color = MaterialTheme.colorScheme.background
        ) {
            // 🧠 LEZIONE Z-INDEX: Il Box ci permette di sovrapporre i livelli.
            Box(modifier = Modifier.fillMaxSize()) {

                // LIVELLO 0 (Sfondo): Dipingiamo lo sfondo attivo scelto nelle Impostazioni
                // per coerenza con il resto dell'app.
                AppBackground(style = backgroundStyle)

                // LIVELLO 1 (Contenuto): La struttura a colonna che separa area dati e dock comandi.
                Column(modifier = Modifier.fillMaxSize()) {

                    // AREA DATI: Contiene Titolo Schermata, Card Riepilogativa e Tavolo.
                    Column(
                        modifier = Modifier
                            .weight(1f) // Prende tutto lo spazio tranne il dock inferiore
                            // 🧠 LEZIONE SPAZIATURA: Usiamo 'statusBarsPadding' invece di 'systemBarsPadding'.
                            // 'systemBars' aggiungerebbe spazio anche in basso (barra navigazione),
                            // raddoppiando il vuoto dato che il Dock ha già il suo 'navigationBarsPadding'.
                            .statusBarsPadding()
                            .padding(start = 16.dp, end = 16.dp, top = 16.dp)
                    ) {
                        // ====================================================================
                        // --- TITOLO SCHERMATA (IN ALTO A SINISTRA COME TUTTE LE PAGINE) ---
                        // ====================================================================
                        // 🧠 COERENZA CON IL DESIGN SYSTEM:
                        // Ogni schermata principale (Storico sfide, Nuova sfida, Statistiche,
                        // Impostazioni) usa 'displaySmall' in grassetto ancorato a sinistra.
                        // AutoResizedText garantisce che anche in lingue con parole più lunghe
                        // il titolo resti sempre su una sola riga senza andare a capo.
                        AutoResizedText(
                            text = stringResource(R.string.titolo_analisi_partita),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        )

                        // ====================================================================
                        // ---> RIQUADRO SUPERIORE RIEPILOGATIVO DELLA SFIDA <---
                        // ====================================================================
                        // 🧠 ALLINEAMENTO VISIVO COERENTE:
                        // Manteniamo tutti gli elementi allineati a sinistra (Alignment.Start)
                        // per seguire lo stesso asse ottico del titolo della schermata sopra,
                        // evitando il contrasto tra titoli a sinistra e blocchi centrati.
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.Start,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // 1. Nome della partita disputata
                                AutoResizedText(
                                    text = match.title.ifEmpty { stringResource(R.string.titolo_sfida_default) },
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                // 2. Vincitore e punteggio finale
                                // 🧠 CALCOLO ADATTIVO DEL PUNTEGGIO VINCENTE:
                                // 'match.getWinners()' determina il vincitore corretto in base a 'isLowestScoreWins':
                                // - Se true: estrae il punteggio MINIMO tra i partecipanti.
                                // - Se false: estrae il punteggio MASSIMO tra i partecipanti.
                                val actualWinningScore = match.getWinners().firstOrNull()?.score ?: match.winningScore

                                AutoResizedText(
                                    text = stringResource(
                                        R.string.label_vinta_da_con_punti,
                                        match.getWinnerFormattedNames(),
                                        actualWinningScore
                                    ),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                // Divisore orizzontale sottile tra dati principali e metadati tecnici
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 2.dp),
                                    thickness = 1.dp,
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                                )

                                // 3. Riga Metadati (Durata | Criterio di Vittoria)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Durata della partita (se > 0)
                                    if (match.durationSeconds > 0) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Schedule,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            // 🧠 FORMATTAZIONE DURATA: formatTime restituisce "MM:SS" (<1h) o "Xh YYm" (>=1h) su 1 singola riga.
                                            Text(
                                                text = formatTime(match.durationSeconds),
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }

                                        // Separatore verticale discreto tra durata e criterio di vittoria
                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .height(16.dp)
                                                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                        )
                                    }

                                    // Criterio di vittoria (Punteggio minimo / Punteggio massimo)
                                    val isLowest = match.isLowestScoreWins
                                    Row(
                                        modifier = Modifier.weight(1f, fill = false),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isLowest) Icons.AutoMirrored.Filled.TrendingDown else Icons.AutoMirrored.Filled.TrendingUp,
                                            contentDescription = null,
                                            tint = if (isLowest) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        AutoResizedText(
                                            text = stringResource(if (isLowest) R.string.badge_punteggio_minimo else R.string.badge_punteggio_massimo),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isLowest) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        // ====================================================================
                        // ---> IL TAVOLO (Struttura verticale identica ai Risultati) <---
                        // ====================================================================
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                // 🧠 FIX GEOMETRICO: Aggiungiamo 'padding(bottom = 16.dp)'.
                                // In questo modo, la distanza tra la fine del tavolo grigio e l'inizio del dock
                                // è di esattamente 16.dp, rispecchiando perfettamente il layout della Homepage
                                // e della ResultsScreen.
                                .padding(bottom = 16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            // 🧠 RECOMPOSITION: Usiamo Column + verticalScroll invece di LazyColumn.
                            // Forziamo il caricamento immediato di tutti gli elementi per avere animazioni fluide.
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(scrollState) // Rende il contenuto del Tavolo scorrevole.
                                    .padding(top = 16.dp, start = 12.dp, end = 12.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp) // Spazio automatico tra i figli.
                            ) {
                                // ====================================================================
                                // --- SEZIONE: CLASSIFICA FINALE GIOCATORI ---
                                // ====================================================================
                                // 🧠 ORDINAMENTO ADATTIVO AL CRITERIO DI VITTORIA (Punteggio Minimo vs Massimo):
                                // 'match.getRankedPlayers()' ordina i partecipanti in base a 'isLowestScoreWins':
                                // - Se true: il 1° posto spetta al punteggio minore (es. 5 pt vince su 12 pt).
                                // - Se false: il 1° posto spetta al punteggio maggiore (es. 12 pt vince su 5 pt).
                                // Gestisce automaticamente le posizioni ex-aequo (es. due primi posti `1°`).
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

                                // ====================================================================
                                // --- SEZIONE: ANDAMENTO PUNTEGGI (CON ICONA) ---
                                // ====================================================================
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp)
                                ) {
                                    // Inserimento icona tematica per il grafico a linee
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ShowChart,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    AutoResizedText(
                                        // 🧠 LEZIONE I18N: Riutilizzo
                                        // Questa stringa è identica a quella che abbiamo creato nel file ResultsScreen.kt.
                                        // Poiché abbiamo già la chiave 'R.string.titolo_andamento_punteggi',
                                        // la riutilizziamo direttamente senza sprecare spazio nel file XML.
                                        text = stringResource(R.string.titolo_andamento_punteggi),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    // Molla spaziale (Weight): Spinge il pulsante seguente a destra
                                    Spacer(modifier = Modifier.weight(1f))

                                    // Pulsante Informativo ancorato a destra
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            showChartInfoDialog = true
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Info,
                                            contentDescription = stringResource(R.string.desc_info_grafico), // 🌍 I18N
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                // =========================================================
                                // POPUP INFORMATIVO SULLA LETTURA DEL GRAFICO (Componente Adattivo)
                                // =========================================================
                                if (showChartInfoDialog) {
                                    AppInfoDialog(
                                        config = AppInfoPresets.chartGuide(),
                                        onDismissRequest = {
                                            showChartInfoDialog = false
                                        }
                                    )
                                }

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(310.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    // Invochiamo il componente ScoreChart passando i dati necessari per la cronologia.
                                    ScoreChart(
                                        // Passiamo la lista dei record dei giocatori salvati nel match.
                                        players = match.allPlayers,

                                        // Attiviamo la visualizzazione degli assi e delle etichette (dettagli).
                                        isDetailed = true,

                                        // PASSAGGIO DELLA DURATA: Questo e' il dato fondamentale per l' asse X.
                                        // match.durationSeconds contiene i secondi totali registrati dal cronometro
                                        // durante la sessione di gioco.
                                        durationSeconds = match.durationSeconds,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(12.dp)
                                    )
                                }

                                // Calcolo di tutti i premi storici della partita tramite le extension functions definite nel modello dati
                                val storiciCecchino = remember(match) { match.getHistoricalCecchino() }
                                val storiciInarrestabile = remember(match) { match.getHistoricalInarrestabile() }
                                val storiciGambero = remember(match) { match.getHistoricalGambero() }
                                val storiciFenice = remember(match) { match.getHistoricalFenice() }
                                val storiciDittatore = remember(match) { match.getHistoricalDittatore() }
                                val storiciPredatore = remember(match) { match.getHistoricalPredatore() }
                                val storiciTestaATesta = remember(match) { match.getHistoricalTestaATesta() }
                                val storiciLumaca = remember(match) { match.getHistoricalLumaca() }
                                val storiciDiesel = remember(match) { match.getHistoricalDiesel() }

                                // Condizione di rendering: visualizza la sezione dei premi solo se l'impostazione "Nascondi premi di partita" è disattivata e se almeno un premio è presente
                                if (!hideMatchAwards && (storiciCecchino != null || storiciInarrestabile != null || storiciGambero != null || storiciFenice != null || storiciDittatore != null || storiciPredatore != null || storiciTestaATesta != null || storiciLumaca != null || storiciDiesel != null)) {

                                    Spacer(modifier = Modifier.height(4.dp))

                                    // ====================================================================
                                    // --- SEZIONE: PREMI PARTITA (ICONIZZATA E PULSANTE A DESTRA) ---
                                    // ====================================================================
                                    // --------------------------------------------------------------------
                                    // 🧠 Intestazione con Icona Informativa
                                    // Usiamo una Row per allineare perfettamente al centro l'icona e il titolo.
                                    // --------------------------------------------------------------------
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth() // Occupa tutta la larghezza per spingere l'info a destra
                                            .padding(horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        // 1. ICONA PREMI
                                        Icon(
                                            imageVector = Icons.Filled.EmojiEvents, // Icona trofeo/premi
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )

                                        Spacer(modifier = Modifier.width(8.dp))

                                        // 2. TITOLO SEZIONE
                                        AutoResizedText(
                                            text = stringResource(R.string.btn_premi_partita), // 🌍 I18N: Riutilizzo chiave da ResultsScreen
                                            // Usiamo lo stesso stile tipografico di "Andamento Partita" per mantenere coerenza visiva
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    // ====================================================================
                                    // 🧠 REFACTORING: UTILIZZO DEL COMPONENTE 'AwardCard'
                                    // Grazie al nostro nuovo mattoncino, abbiamo eliminato centinaia di righe
                                    // di codice duplicato. Passiamo solo i dati grezzi, e la grafica si autogenera!
                                    // ====================================================================

                                    // --- CARD PREMIO: CECCHINO 🎯 ---
                                    storiciCecchino?.let { (player, punti) ->
                                        AwardCard(
                                            icon = "🎯",
                                            title = stringResource(R.string.premio_cecchino),
                                            playerName = player.name,
                                            playerColorInt = player.color,
                                            valueText = stringResource(
                                                if (match.isLowestScoreWins) R.string.label_punti_negativi else R.string.label_punti_positivi,
                                                punti
                                            ),
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        )
                                    }

                                    // --- CARD PREMIO: INARRESTABILE 🔥 ---
                                    storiciInarrestabile?.let { (player, combo) ->
                                        AwardCard(
                                            icon = "🔥",
                                            title = stringResource(R.string.premio_inarrestabile),
                                            playerName = player.name,
                                            playerColorInt = player.color,
                                            valueText = stringResource(R.string.label_combo, combo),
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        )
                                    }

                                    // --- CARD PREMIO: IL GAMBERO 🦞 ---
                                    storiciGambero?.let { (player, punti) ->
                                        AwardCard(
                                            icon = "🦞",
                                            title = stringResource(R.string.premio_gambero),
                                            playerName = player.name,
                                            playerColorInt = player.color,
                                            valueText = stringResource(
                                                if (match.isLowestScoreWins) R.string.label_punti_positivi else R.string.label_punti_negativi,
                                                punti
                                            ),
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        )
                                    }

                                    // --- CARD PREMIO: LA FENICE 🦅 ---
                                    storiciFenice?.let { (player, punti) ->
                                        AwardCard(
                                            icon = "🦅",
                                            title = stringResource(R.string.premio_fenice),
                                            playerName = player.name,
                                            playerColorInt = player.color,
                                            valueText = stringResource(
                                                if (match.isLowestScoreWins) R.string.label_punti_negativi else R.string.label_punti_positivi,
                                                punti
                                            ),
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        )
                                    }

                                    // --- CARD PREMIO: IL DITTATORE 👑 ---
                                    storiciDittatore?.let { (player, turni) ->
                                        AwardCard(
                                            icon = "👑",
                                            title = stringResource(R.string.premio_dittatore),
                                            playerName = player.name,
                                            playerColorInt = player.color,
                                            valueText = pluralStringResource(R.plurals.plural_turni, turni, turni),
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        )
                                    }

                                    // --- CARD PREMIO: IL PREDATORE 🐺 ---
                                    storiciPredatore?.let { (player, sorpassi) ->
                                        AwardCard(
                                            icon = "🐺",
                                            title = stringResource(R.string.premio_predatore),
                                            playerName = player.name,
                                            playerColorInt = player.color,
                                            valueText = pluralStringResource(R.plurals.plural_sorpassi, sorpassi, sorpassi),
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        )
                                    }

                                    // --- CARD PREMIO: TESTA A TESTA 🤝 ---
                                    storiciTestaATesta?.let { (p1, p2) ->
                                        AwardCard(
                                            icon = "🤝",
                                            title = stringResource(R.string.premio_testa_a_testa),
                                            playerName = stringResource(R.string.label_testa_a_testa_valore, p1.name, p2.name),
                                            playerColorInt = p1.color,
                                            valueText = "",
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        )
                                    }

                                    // --- CARD PREMIO: LA LUMACA 🐌 ---
                                    storiciLumaca?.let { (player, variazioni) ->
                                        AwardCard(
                                            icon = "🐌",
                                            title = stringResource(R.string.premio_lumaca),
                                            playerName = player.name,
                                            playerColorInt = player.color,
                                            valueText = pluralStringResource(R.plurals.plural_variazioni, variazioni, variazioni),
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        )
                                    }

                                    // --- CARD PREMIO: IL DIESEL 🚂 ---
                                    storiciDiesel?.let { (player, percentuale) ->
                                        AwardCard(
                                            icon = "🚂",
                                            title = stringResource(R.string.premio_diesel),
                                            playerName = player.name,
                                            playerColorInt = player.color,
                                            valueText = stringResource(R.string.label_percentuale, percentuale),
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        )
                                    }
                                }

                                // ====================================================================
                                // --- SEZIONE: NOTA PARTITA (ESPANDIBILE E MODIFICABILE) ---
                                // ====================================================================
                                // 🧠 POSIZIONAMENTO IN CHIUSURA:
                                // Chiude l'analisi della partita dopo classifica, grafico e premi,
                                // offrendo un'anteprima compatta espandibile e l'accesso diretto a MatchNoteDialog.
                                Spacer(modifier = Modifier.height(4.dp))
                                MatchNoteAnalysisSection(
                                    note = currentNote,
                                    onSaveNote = handleSaveNote,
                                    onExpanded = { noteExpandScrollTrigger++ },
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                        }
                    }

                    // ====================================================================
                    // ---> DOCK INFERIORE (Uniformato a ResultsScreen.kt) <---
                    // ====================================================================
                    Surface(
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.95f),
                        // Arrotondamento solo in alto per incollarlo al fondo dello schermo
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding() // Rispetta lo spazio della barra di navigazione Android
                                .padding(
                                    horizontal = 16.dp,
                                    vertical = 14.dp
                                ) // Spaziatura interna uniforme a ResultsScreen
                        ) {
                            // --------------------------------------------------------------------
                            // PULSANTE CHIUDI ANALISI (Azione Primaria - Stile ResultsScreen)
                            // --------------------------------------------------------------------
                            Button(
                                onClick = {
                                    // Aggiunta la vibrazione per coerenza tattile
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onClose() // 🧠 TRIGGER DELLA LAMBDA: Segnala alla Home di chiudere
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(64.dp), // Altezza uniformata ai pulsanti principali di ResultsScreen
                                shape = RoundedCornerShape(20.dp), // Angoli coerenti col Design System
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.desc_chiudi_icon), // 🌍 I18N: Riutilizzo
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .size(26.dp)
                                )
                                AutoResizedText(
                                    text = stringResource(R.string.btn_chiudi_analisi), // 🌍 I18N: Estratto stringa pulsante
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}