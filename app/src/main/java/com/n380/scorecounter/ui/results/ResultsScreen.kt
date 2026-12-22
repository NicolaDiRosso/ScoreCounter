    package com.n380.scorecounter.ui.results

    import android.content.res.Configuration
    import androidx.compose.animation.core.*
    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.layout.size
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
    import androidx.compose.runtime.saveable.rememberSaveable
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.graphics.graphicsLayer
    import androidx.compose.ui.hapticfeedback.HapticFeedbackType
    import androidx.compose.ui.platform.LocalConfiguration
    import androidx.compose.ui.platform.LocalContext
    import androidx.compose.ui.platform.LocalHapticFeedback
    import androidx.compose.ui.res.stringResource // 🌍 I18N: Import fondamentale per la traduzione
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.zIndex
    import com.n380.scorecounter.R // 🌍 I18N: Import per l'accesso agli ID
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
    import com.n380.scorecounter.ui.common.triggerFireworksHaptic
    import com.n380.scorecounter.ui.creatematch.MatchSectionCard
    import com.n380.scorecounter.viewmodel.MatchViewModel
    import kotlinx.coroutines.launch

    // ====================================================================
    // LA SCHERMATA DELLA CLASSIFICA (RISULTATI) - VERSIONE ANIMATA
    // ====================================================================

    @Composable
    fun ResultsScreen(
        viewModel: MatchViewModel,
        onNavigateHome: () -> Unit,
        onNavigateToCounter: () -> Unit
    ) {
        /**
         * IL COMMENTO DELLA LAMBDA EXPRESSION
         * Dove:
         * val rankedPlayers = Stiamo creando una nuova variabile immutabile (val) che chiamiamo "giocatori classificati".
         * Nota importante: questa operazione non va a scombinare la lista originale dentro il ViewModel;
         * prende l'elenco originale, lo ordina e salva il risultato ordinato dentro questo nuovo cassetto.
         *
         * viewModel.players = Questa è la nostra lista di partenza.
         * Immagina che contenga: [Marco(Punti: 5), Andrea(Punti: 12), Daniele(Punti: -2)].
         *
         * sortedByDescending = Questa è una funzione integrata (già pronta) di Kotlin che lavora sulle liste.
         * Si traduce letteralmente come:
         * sorted: Ordina
         * By: In base a...
         * Descending: Dal più grande al più piccolo.
         * { player -> player.score } (La vera magia: La Lambda)
         * Le parentesi graffe indicano una Lambda Expression (una funzione passata al volo).
         * La funzione sortedByDescending è stupida: sa come ordinare i numeri, ma non sa cos'è un "Giocatore".
         * Quindi ti chiede: "Ehi, mi hai dato una lista di oggetti Giocatore. Io non so come confrontarli.
         * Qual è il numero che devo guardare per metterli in ordine?"
         * Questa formula risponde a quella domanda. Si legge così in italiano:
         * "Prendi ogni singolo player, guarda la freccia -> e restituiscimi il suo player.score".
         */
        // Classifica ordinata in base al criterio di vittoria attivo (crescente per punteggio minore, decrescente per punteggio maggiore)
        val rankedPlayers = if (viewModel.isLowestScoreWins) {
            viewModel.players.sortedBy { player -> player.score }
        } else {
            viewModel.players.sortedByDescending { player -> player.score }
        }

        val haptic = LocalHapticFeedback.current

        // Recuperiamo il Contesto per poter lanciare l'Intento di Condivisione
        val context = LocalContext.current

        // Appena entriamo in questa schermata, l'esplosione è VERA di default!
        // In questo modo, l'animazione partirà all'istante in cui compare la grafica.
        var showConfetti by rememberSaveable { mutableStateOf(true) }

        // 🧠 STATO UNIVOCO E ONE-SHOT PER IL FEEDBACK APTICO CELEBRATIVO:
        // 'rememberSaveable' memorizza che la vibrazione celebrativa è già stata eseguita per questa partita.
        // In questo modo, se l'utente ruota lo schermo (Portrait <-> Landscape) o se la UI si ricompone,
        // l'effetto tattile NON verrà mai riprodotto una seconda volta.
        var hasPlayedFireworksHaptic by rememberSaveable { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            if (!hasPlayedFireworksHaptic) {
                triggerFireworksHaptic(context)
                hasPlayedFireworksHaptic = true
            }
        }

        val coroutineScope = rememberCoroutineScope()

        // ====================================================================
        // PREVENZIONE DOPPIO CLICK (Debounce)
        // ====================================================================
        // TEORIA COMPOSE: 'remember' dice a Compose di non dimenticarsi questo valore
        // quando la UI si ricarica (Recomposition). 'mutableStateOf' crea un contenitore
        // reattivo. Parte da 'false' (non ho ancora cliccato).
        var isClosing by remember { mutableStateOf(false) }

        // ======================================================
        // ---> LOGICA ANIMAZIONE A CASCATA (Staggered) <---
        // ======================================================
        // Creiamo un "interruttore" che parte su 'false' e diventa 'true' appena entriamo nella pagina.
        // Questo innesca tutte le animazioni di entrata simultaneamente.
        var startAnimation by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            startAnimation = true
        }

        // Variabile di Stato per controllare la visibilità del popup guida grafico
        var showChartInfoDialog by remember { mutableStateOf(false) }

        // Variabile di Stato per controllare la visibilità del dialogo per la nota della partita
        var showNoteDialog by remember { mutableStateOf(false) }

        // 🧠 LETTURA REATTIVA DEL MATCH CORRENTE E DELLA NOTA SALVATA:
        // `currentMatch` legge in modo reattivo la partita più recente in `viewModel.history`.
        // Quando l'utente salva o modifica la nota tramite `updateMatchNote`, Compose aggiorna
        // istantaneamente sia il colore del pulsante sia il contenuto del dialogo.
        val currentMatch = viewModel.history.firstOrNull()
        val currentNote = currentMatch?.note

        // 🧠 FIX WARNING: Estraiamo la stringa di fallback qui, nel contesto Composable corretto.
        // In questo modo evitiamo di usare context.getString() dentro l'onClick, risolvendo l'avviso dell'IDE.
        val fallbackTitle = stringResource(R.string.sfida_senza_nome)

        // ---> CALCOLO STATISTICHE <---
        //-----> CECCHINO <-----
        // Usiamo 'remember' così il calcolo viene fatto UNA SOLA VOLTA quando si apre la schermata,
        // e non viene ricalcolato ogni volta che Compose ridisegna un frame dell'animazione dei coriandoli!
        val cecchinoStat = remember { viewModel.getCecchino() }

        //-----> INARRESATBILE <-----
        val inarrestabileStat = remember { viewModel.getInarrestabile() }
        //-----> IL GAMBERO <-----
        val gamberoStat = remember { viewModel.getGambero() }

        //-----> LA FENICE <-----
        val feniceStat = remember { viewModel.getRitornoDiFiamma() }
        val dittatoreStat = remember { viewModel.getDittatore() }
        val predatoreStat = remember { viewModel.getPredatore() }
        val testaATestaStat = remember { viewModel.getTestaATesta() }
        val lumacaStat = remember { viewModel.getLumaca() }
        val dieselStat = remember { viewModel.getDiesel() }


        // FUNZIONE DI SUPPORTO INTERNA: Crea l'effetto "comparsa e scivolamento"
        // Spiegazione: prende un 'indice' (la posizione dell'oggetto) e calcola un ritardo basato su di esso.
        @Composable
        fun staggeredModifier(index: Int): Modifier {
            // Animiamo la trasparenza (da 0 a 1)
            val alpha by animateFloatAsState(
                targetValue = if (startAnimation) 1f else 0f,
                // Ogni elemento aspetta 150ms moltiplicato per la sua posizione (0, 150, 300...) per creare la "cascata"
                animationSpec = tween(
                    durationMillis = 1000,
                    delayMillis = index * 150,
                    easing = FastOutSlowInEasing
                ),
                label = "alpha"
            )
            // Animiamo la posizione verticale (scivola verso l'alto di 40 pixel)
            val translateY by animateFloatAsState(
                targetValue = if (startAnimation) 0f else 40f,
                animationSpec = tween(
                    durationMillis = 600,
                    delayMillis = index * 150,
                    easing = FastOutSlowInEasing
                ),
                label = "y"
            )

            // Modifier.graphicsLayer applica gli effetti calcolati sopra all'elemento finale senza far ricalcolare l'intera pagina ad Android
            return Modifier.graphicsLayer(alpha = alpha, translationY = translateY)
        }
        // ======================================================

        // Rilevamento dell'orientamento dello schermo
        val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

        if (isLandscape) {
            // ====================================================================
            // ORIENTAMENTO ORIZZONTALE (LANDSCAPE) -> DELEGATO A ResultsScreenLandscape.kt
            // ====================================================================
            ResultsScreenLandscape(
                viewModel = viewModel,
                rankedPlayers = rankedPlayers,
                cecchinoStat = cecchinoStat,
                inarrestabileStat = inarrestabileStat,
                gamberoStat = gamberoStat,
                feniceStat = feniceStat,
                dittatoreStat = dittatoreStat,
                predatoreStat = predatoreStat,
                testaATestaStat = testaATestaStat,
                lumacaStat = lumacaStat,
                dieselStat = dieselStat,
                isClosing = isClosing,
                onIsClosingChange = { isClosing = it },
                showConfetti = showConfetti,
                onShowConfettiChange = { showConfetti = it },
                onNavigateHome = onNavigateHome,
                onNavigateToCounter = onNavigateToCounter
            )
        } else {
            // ====================================================================
            // ORIENTAMENTO VERTICALE (PORTRAIT) -> SCAFFOLD STANDARD
            // ====================================================================
            Box(modifier = Modifier.fillMaxSize()) {

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Color.Transparent,
                    bottomBar = {
                        // ---> LEZIONE: IL "DOCK" ANCORATO AI BORDI <---
                        // Rimuoviamo il padding esterno per far aderire la Surface ai bordi fisici.
                        Surface(
                            modifier = staggeredModifier(rankedPlayers.size + 3),
                            color = MaterialTheme.colorScheme.background.copy(alpha = 0.95f),

                            // Modifichiamo la forma: arrotondiamo SOLO gli angoli superiori (24.dp).
                            // Gli angoli inferiori resteranno a 0.dp (piatti) per combaciare con il vetro del telefono.
                            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                            border = BorderStroke(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding() // Protezione dalla barra bianca di sistema Android
                                    // Il padding INTERNO a 16.dp garantisce che i bottoni non tocchino
                                    // i bordi dello schermo, rimanendo larghi esattamente quanto le card sopra!
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                // Distanziatore orizzontale tra i due bottoni
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {

                                // ========================================================
                                // TASTO SECONDARIO OUTLINED (A SINISTRA): RIVINCITA
                                // ========================================================
                                // Stile identico al pulsante "Chiudi" dei dialog (DiceDialog / TimerDialog):
                                // bordo outline da 1.dp, testo e icona in onSurface per chiaro contrasto
                                // subordinato rispetto all'azione primaria "Home".
                                OutlinedButton(
                                    onClick = {
                                        if (!isClosing) {
                                            isClosing = true
                                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                            onNavigateToCounter()
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(60.dp),
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Replay,
                                        contentDescription = stringResource(R.string.desc_rivincita), // I18N
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(end = 8.dp).size(24.dp)
                                    )
                                    AutoResizedText(
                                        text = stringResource(R.string.btn_rivincita), // I18N
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                // ========================================================
                                // TASTO PRIMARIO (A DESTRA): TORNA ALLA HOME (CALL TO ACTION)
                                // ========================================================
                                // Mantiene il massimo risalto visivo (primaryContainer) e la posizione
                                // naturale in basso a destra come azione principale di chiusura sessione.
                                Button(
                                    onClick = {
                                        if (!isClosing) {
                                            isClosing = true
                                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                            onNavigateHome()
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(60.dp),
                                    shape = RoundedCornerShape(18.dp),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Home,
                                        contentDescription = stringResource(R.string.desc_home_icon), // I18N
                                        modifier = Modifier.padding(end = 8.dp).size(24.dp)
                                    )
                                    AutoResizedText(
                                        text = stringResource(R.string.btn_torna_home), // I18N
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(horizontal = 16.dp)
                    ) {

                        // ====================================================================
                        // --- INTESTAZIONE (Titolo a sinistra + Pulsanti quadrato-stondati a destra) ---
                        // ====================================================================
                        // Allineata allo schema di Home, Nuova sfida e CounterScreen.
                        // I metadati della partita sono ora integrati come footer discreti dentro
                        // le rispettive sezioni (Classifica finale e Andamento punteggi), così lo
                        // spazio verticale recuperato va tutto a favore del podio e del grafico.
                        val hasNote = !currentNote.isNullOrBlank()
                        val activeColorScheme = MaterialTheme.colorScheme

                        Row(
                            modifier = staggeredModifier(0)
                                .fillMaxWidth()
                                .padding(top = 12.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Titolo della sfida a sinistra con ridimensionamento automatico
                            AutoResizedText(
                                text = viewModel.matchTitle.ifEmpty { stringResource(R.string.titolo_sfida_default) }, // 🌍 I18N
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 4.dp)
                            )

                            // 🧠 GERARCHIA CROMATICA E TOGGLE DEL PULSANTE NOTA (Material 3 Expressive):
                            // Riutilizza `AnimatedSelectableSurface` con angoli stondati a 12.dp
                            // (proporzionali ai 10.dp su 36.dp di `RoundedSquareIconButton`) per mantenere
                            // coerenza con la stondatura tipica dei pulsanti dell'app.
                            AnimatedSelectableSurface(
                                isSelected = hasNote,
                                onClick = {
                                    // Il feedback aptico `Confirm` è già gestito internamente da `AnimatedSelectableSurface`
                                    showNoteDialog = true
                                },
                                shapeRadius = 12.dp,
                                selectedScale = 1.02f, // Bounce contenuto per evitare sovrapposizioni con Condividi
                                modifier = Modifier
                                    .size(40.dp)
                                    .zIndex(if (hasNote) 1f else 0f)
                            ) { contentColor ->
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        imageVector = if (hasNote) Icons.Filled.EditNote else Icons.Outlined.EditNote,
                                        contentDescription = stringResource(
                                            if (hasNote) R.string.desc_icona_nota_modifica else R.string.desc_icona_nota_partita
                                        ),
                                        tint = contentColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            // PULSANTE QUADRATO-STONDATO CONDIVIDI RISULTATI (12.dp su 40.dp, coerente con Nota)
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
                                modifier = Modifier.size(40.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = stringResource(R.string.desc_condividi),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // ====================================================================
                        // ---> IL TAVOLO (Scatola Grigia Contenitiva) <---
                        // ====================================================================
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                // weight(1f) permette alla card di occupare tutto lo spazio fino ai bottoni
                                .weight(1f)
                                .padding(bottom = 16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            // Stondatura completa a 24.dp per coerenza con la CounterScreen
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            // LazyColumn rimossa: usiamo una Column DENTRO il tavolo, per scorrere i giocatori e il grafico.
                            // 🧠 KOTLIN & COMPOSE TEORIA: Column vs LazyColumn
                            // Sostituendo la LazyColumn con una Column dotata di verticalScroll, forziamo Compose
                            // a generare immediatamente anche le card fuori schermo all'apertura della pagina.
                            // In questo modo il timer dell'animazione a cascata scatterà per tutte in perfetta sequenza!
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    // Aggiungiamo lo scorrimento manuale fluido al posto della LazyColumn
                                    .verticalScroll(rememberScrollState())
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {

                                // Controllo di sicurezza
                                if (rankedPlayers.isNotEmpty()) {

                                    // --- 1. SEZIONE: CLASSIFICA FINALE (MatchSectionCard) ---
                                    // 🧠 SPIEGAZIONE DIDATTICA:
                                    // Calcoliamo le posizioni reali secondo lo standard competition ranking (1, 1, 3...):
                                    // Se due o più giocatori finiscono a pari merito al primo posto,
                                    // tutti ricevono position = 1. Questo fa scattare su ciascuna card lo stile vincente pieno,
                                    // l'elevazione, lo shimmer animato e il badge 1° posto dorato ad alto contrasto.
                                    val rankedWithPositions = remember(rankedPlayers) {
                                        calculateRankings(rankedPlayers) { it.score }
                                    }

                                    MatchSectionCard(
                                        title = stringResource(R.string.titolo_classifica_finale),
                                        icon = Icons.Filled.EmojiEvents,
                                        compactMode = true,
                                        modifier = staggeredModifier(1).fillMaxWidth()
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            rankedWithPositions.forEachIndexed { index, (player, position) ->
                                                ResultPlayerRow(
                                                    player = player,
                                                    position = position, // Posizione calcolata con ex-aequo (1 per tutti i primi posti)
                                                    modifier = staggeredModifier(index + 1)
                                                )
                                            }
                                        }

                                        // Footer discreto integrato: criterio di vittoria ed eventuale traguardo
                                        ResultsStandingsFooter(
                                            isLowestScoreWins = viewModel.isLowestScoreWins,
                                            targetScore = viewModel.targetScore,
                                            modifier = staggeredModifier(rankedPlayers.size + 1)
                                        )
                                    }

                                    // --- 2. SEZIONE: ANDAMENTO PUNTEGGI (MatchSectionCard) ---
                                    val recordsForChart = viewModel.players.map {
                                        PlayerRecord(
                                            it.name,
                                            it.score,
                                            it.scoreHistory.toList(),
                                            it.fireComboCount,
                                            it.color
                                        )
                                    }

                                    MatchSectionCard(
                                        title = stringResource(R.string.titolo_andamento_punteggi), // 🌍 I18N
                                        icon = Icons.AutoMirrored.Filled.ShowChart,
                                        compactMode = true,
                                        modifier = staggeredModifier(rankedPlayers.size + 2).fillMaxWidth(),
                                        trailingHeaderContent = {
                                            // TASTO INFO PER GUIDA GRAFICO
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
                                        // Grafico direttamente su `surface` della MatchSectionCard (zero scatola dentro scatola)
                                        ScoreChart(
                                            players = recordsForChart,
                                            isDetailed = true,
                                            showTimeZoom = true, // 🧠 ATTIVA I CONTROLLI DI ZOOM A QUARTI E PANORAMICA TEMPORALE INTERATTIVA
                                            durationSeconds = viewModel.matchDurationSeconds, // Passiamo la durata reale della sfida
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(276.dp)
                                        )

                                        // Footer discreto integrato: durata effettiva ed eventuale timer massimo
                                        ResultsChartDurationFooter(
                                            durationSeconds = viewModel.matchDurationSeconds,
                                            maxDurationSeconds = viewModel.initialMaxDurationSeconds ?: viewModel.maxDurationSeconds
                                        )
                                    }

                                    // --- 3. SEZIONE: PREMI PARTITA (MatchSectionCard con card tinteggiate stile "Scarto record") ---
                                    // 🧠 CONTROLLO PREFERENZE (Nascondi Premi di Partita):
                                    // Se l'impostazione "Nascondi premi di partita" è attiva, l'intera sezione dei trofei viene nascosta.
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
                                            title = stringResource(R.string.btn_premi_partita), // 🌍 I18N
                                            icon = Icons.Filled.EmojiEvents,
                                            compactMode = true,
                                            modifier = staggeredModifier(rankedPlayers.size + 3).fillMaxWidth()
                                        ) {
                                            // Spaziatura verticale tra le card colorate al posto dei divisori esterni
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                activeAwards.forEachIndexed { index, award ->
                                                    ResultAwardRow(
                                                        award = award,
                                                        modifier = staggeredModifier(rankedPlayers.size + 3 + index)
                                                    )
                                                }
                                            }
                                        }
                                    } // <-- Fine blocco Premi Partita
                                } // <-- Fine controllo rankedPlayers.isNotEmpty()
                            } // <-- Fine della Column (ex LazyColumn)
                        } // <-- FINE DEL TAVOLO (Card contenitiva)
                    }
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

                // =========================================================
                // ESECUZIONE DELL'ANIMAZIONE CORIANDOLI (Sovrapposta in alto)
                // =========================================================
                // Se la preferenza nelle Impostazioni è attiva e `showConfetti` è "true", scoppiano i coriandoli!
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
                        onAnimationFinished = {
                            showConfetti = false
                        }
                    )
                }

                // POPUP GUIDA GRAFICO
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