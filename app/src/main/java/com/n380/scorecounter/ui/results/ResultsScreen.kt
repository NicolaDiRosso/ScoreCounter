    package com.n380.scorecounter.ui.results

    import androidx.compose.animation.core.*
    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.background
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.layout.size
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.automirrored.filled.ShowChart
    import androidx.compose.material.icons.filled.Home
    import androidx.compose.material.icons.filled.Replay
    import androidx.compose.material.icons.filled.Share
    import androidx.compose.material3.*
    import androidx.compose.material.icons.filled.EditNote
    import androidx.compose.material.icons.outlined.EditNote
    import androidx.compose.runtime.*
    import androidx.compose.runtime.saveable.rememberSaveable
    import com.n380.scorecounter.ui.common.triggerFireworksHaptic
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.graphics.graphicsLayer
    import androidx.compose.ui.hapticfeedback.HapticFeedbackType
    import androidx.compose.ui.platform.LocalContext
    import androidx.compose.ui.platform.LocalHapticFeedback
    import androidx.compose.ui.res.pluralStringResource
    import androidx.compose.ui.res.stringResource // 🌍 I18N: Import fondamentale per la traduzione
    import android.content.res.Configuration
    import androidx.compose.ui.platform.LocalConfiguration
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.zIndex
    import androidx.compose.foundation.rememberScrollState
    import androidx.compose.foundation.verticalScroll
    import androidx.compose.material.icons.filled.EmojiEvents
    import androidx.compose.material.icons.filled.Info
    import androidx.compose.material.icons.filled.Schedule
    import androidx.compose.material.icons.automirrored.filled.TrendingDown
    import androidx.compose.material.icons.automirrored.filled.TrendingUp
    import com.n380.scorecounter.R // 🌍 I18N: Import per l'accesso agli ID
    import com.n380.scorecounter.model.PlayerRecord
    import com.n380.scorecounter.model.calculateRankings
    import com.n380.scorecounter.ui.common.AnimatedSelectableSurface
    import com.n380.scorecounter.ui.common.AutoResizedText
    import com.n380.scorecounter.ui.counter.AwardCard
    import com.n380.scorecounter.ui.common.ConfettiExplosion
    import com.n380.scorecounter.ui.counter.PlayerResultCard
    import com.n380.scorecounter.ui.common.ScoreChart
    import com.n380.scorecounter.ui.common.buildMatchShareText
    import com.n380.scorecounter.ui.common.formatTime
    import com.n380.scorecounter.ui.common.shareMatchReport
    import com.n380.scorecounter.viewmodel.MatchViewModel
    import kotlinx.coroutines.launch
    import com.n380.scorecounter.ui.common.AppInfoDialog
    import com.n380.scorecounter.ui.common.AppInfoPresets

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
                                // TASTO SECONDARIO TONALE (A SINISTRA): RIVINCITA
                                // ========================================================
                                // 🧠 UX MATERIAL 3 & COERENZA CROMATICA:
                                // Usiamo 'primaryContainer' attenuato (alpha = 0.72f) con 'onPrimaryContainer'
                                // (lo stesso schema dei tasti strumento in CounterScreen). In questo modo:
                                // - In Dark Mode entrambi i pulsanti hanno testo e icona scuri su sfondo chiaro;
                                // - Si adattano automaticamente a Light Mode e Material You (Dynamic Color);
                                // - Resta comunque subordinato al tasto primario 'Home' (pieno al 100% e con ombra).
                                FilledTonalButton(
                                    onClick = {
                                        if (!isClosing) {
                                            isClosing = true
                                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                            onNavigateToCounter()
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(64.dp),
                                    shape = RoundedCornerShape(20.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Replay,
                                        contentDescription = stringResource(R.string.desc_rivincita), // I18N
                                        modifier = Modifier.padding(end = 8.dp).size(26.dp)
                                    )
                                    AutoResizedText(
                                        text = stringResource(R.string.btn_rivincita), // I18N
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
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
                                        .height(64.dp),
                                    shape = RoundedCornerShape(20.dp),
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
                                        modifier = Modifier.padding(end = 8.dp).size(26.dp)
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

                        // --- INTESTAZIONE (Titolo della Sfida) ---
                        Column(
                            modifier = staggeredModifier(0).fillMaxWidth()
                                .padding(top = 16.dp, bottom = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // 🧠 UI REFINEMENT: Titolo pagina adattivo
                            AutoResizedText(
                                text = viewModel.matchTitle.ifEmpty { stringResource(R.string.titolo_sfida_default) }, // 🌍 I18N
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        // ====================================================================
                        // ---> RIQUADRO SUPERIORE RIEPILOGATIVO CON PULSANTE CONDIVIDI <---
                        // ====================================================================
                        // Stesso stile visivo del riquadro grande sottostante (surfaceVariant, RoundedCornerShape 24.dp)
                        // con divisori simmetrici e stondatura concentrica (14.dp) sul pulsante Condividi.
                        Card(
                            modifier = staggeredModifier(0)
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // INFORMAZIONI DI PARTITA (Durata, divisore sottile e Criterio di Vittoria)
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Durata della partita (se > 0)
                                    if (viewModel.matchDurationSeconds > 0) {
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
                                                text = formatTime(viewModel.matchDurationSeconds),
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

                                    // Criterio di vittoria (Icona e testo localizzato adattivo)
                                    val isLowest = viewModel.isLowestScoreWins
                                    val criterionText = stringResource(if (isLowest) R.string.badge_punteggio_minimo else R.string.badge_punteggio_massimo)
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
                                            text = criterionText,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isLowest) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                val hasNote = !currentNote.isNullOrBlank()

                                // Separatore verticale discreto prima del gruppo pulsanti d'azione
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(20.dp)
                                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                )

                                // Gruppo pulsanti azione affiancati (Nota e Condividi) senza separatore tra di essi
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // 🧠 GERARCHIA CROMATICA E RIQUADRO DEL PULSANTE NOTA (Material 3 Expressive):
                                    // Riutilizza `AnimatedSelectableSurface` (lo stesso motore dei Titoli recenti)
                                    // per unificare la scala elastica, il bordo dinamico e le transizioni cromatica.
                                    // - Nota assente (vuota): sfumatura neutra `surfaceVariant` (60%), bordo `outline` da 1.dp e icona tracciata `Outlined.EditNote`.
                                    // - Nota presente (salvata): riquadro primario `primaryContainer`, bordo `primary` da 2.dp e icona piena `Filled.EditNote`.
                                    AnimatedSelectableSurface(
                                        isSelected = hasNote,
                                        onClick = {
                                            // Il feedback aptico `Confirm` è già gestito internamente da `AnimatedSelectableSurface`
                                            showNoteDialog = true
                                        },
                                        shapeRadius = 14.dp,
                                        selectedScale = 1.02f, // Bounce contenuto per evitare sovrapposizioni visive con Condividi
                                        modifier = Modifier
                                            .size(38.dp)
                                            .zIndex(if (hasNote) 1f else 0f)
                                    ) { contentColor ->
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                            Icon(
                                                imageVector = if (hasNote) Icons.Filled.EditNote else Icons.Outlined.EditNote,
                                                contentDescription = stringResource(
                                                    if (hasNote) R.string.desc_icona_nota_modifica else R.string.desc_icona_nota_partita
                                                ),
                                                tint = contentColor,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }

                                    val activeColorScheme = MaterialTheme.colorScheme

                                    // PULSANTE CONDIVIDI RISULTATI (Stondatura 14.dp concentrica con la Card da 24.dp)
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
                                    modifier = Modifier.size(38.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Share,
                                        contentDescription = stringResource(R.string.desc_condividi),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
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
                                    // Il padding interno sostituisce il 'contentPadding' che avevamo prima
                                    .padding(top = 16.dp, start = 12.dp, end = 12.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {

                                // Controllo di sicurezza
                                if (rankedPlayers.isNotEmpty()) {

                                    // --- LA CLASSIFICA GIOCATORI (CON GESTIONE PAREGGIO EX-AEQUO) ---
                                    // 🧠 SPIEGAZIONE DIDATTICA:
                                    // Calcoliamo le posizioni reali secondo lo standard competition ranking (1, 1, 3...):
                                    // Se due o più giocatori finiscono a pari merito al primo posto,
                                    // tutti ricevono position = 1. Questo fa scattare su ciascuna card lo stile vincente pieno,
                                    // l'elevazione a 8.dp, lo shimmer animato e l'icona del trofeo dorato.
                                    val rankedWithPositions = remember(rankedPlayers) {
                                        calculateRankings(rankedPlayers) { it.score }
                                    }

                                    // Utilizziamo forEachIndexed al posto di itemsIndexed (che è esclusivo delle LazyColumn)
                                    rankedWithPositions.forEachIndexed { index, (player, position) ->
                                        PlayerResultCard(
                                            player = player,
                                            position = position, // Posizione calcolata con ex-aequo (1 per tutti i primi posti)
                                            modifier = staggeredModifier(index + 1)
                                        )
                                    }

                                    // --- GRAFICO FINALE ---
                                    // Avendo rimosso la LazyColumn, non siamo più costretti a racchiudere i blocchi
                                    // dentro 'item { ... }'. I componenti possono essere inseriti liberamente.

                                    // Ridotto da 24.dp a 8.dp per avvicinare il grafico alla classifica
                                    Spacer(modifier = Modifier.height(8.dp))

                                    Column(
                                        modifier = staggeredModifier(rankedPlayers.size + 2) // Animazione finale
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp)
                                    ) {
                                        // ====================================================================
                                        // --- SEZIONE: ANDAMENTO PUNTEGGI (CON ICONA) ---
                                        // ====================================================================
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(bottom = 4.dp)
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
                                                text = stringResource(R.string.titolo_andamento_punteggi), // 🌍 I18N
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            // Molla spaziale (Weight): Spinge il pulsante seguente a destra
                                            Spacer(modifier = Modifier.weight(1f))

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

                                        val recordsForChart = viewModel.players.map {
                                            PlayerRecord(
                                                it.name,
                                                it.score,
                                                it.scoreHistory.toList(),
                                                it.fireComboCount,
                                                it.color
                                            )
                                        }

                                        // Sfondo del grafico (altezza estesa a 280.dp per proporzioni ottimali della curva dei punti e dei controlli zoom)
                                        Card(
                                            modifier = Modifier.fillMaxWidth().height(280.dp),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                            shape = RoundedCornerShape(16.dp)
                                        ) {
                                            ScoreChart(
                                                players = recordsForChart,
                                                isDetailed = true,
                                                showTimeZoom = true, // 🧠 ATTIVA I CONTROLLI DI ZOOM A QUARTI E PANORAMICA TEMPORALE INTERATTIVA
                                                durationSeconds = viewModel.matchDurationSeconds, // Passiamo la durata reale della sfida
                                                modifier = Modifier.fillMaxSize().padding(12.dp)
                                            )
                                        }
                                    }

                                    // 🧠 CONTROLLO PREFERENZE (Nascondi Premi di Partita):
                                    // Se l'impostazione "Nascondi premi di partita" è attiva, l'intera sezione dei trofei e il pulsante info vengono nascosti.
                                    if (!viewModel.hideMatchAwards && (cecchinoStat != null || inarrestabileStat != null || gamberoStat != null || feniceStat != null || dittatoreStat != null || predatoreStat != null || testaATestaStat != null || lumacaStat != null || dieselStat != null)) {

                                        // Diamo un respiro di 12.dp per separare bene il blocco del grafico da quello dei premi
                                        Spacer(modifier = Modifier.height(12.dp))

                                        // ====================================================================
                                        // --- SEZIONE: PREMI PARTITA (ICONIZZATA E PULSANTE A DESTRA) ---
                                        // ====================================================================
                                        // 🧠 ANIMAZIONE A CASCATA: Applichiamo lo 'staggeredModifier' all'intera Row.
                                        // Usiamo l'indice (rankedPlayers.size + 3) per far apparire l'intestazione dei premi
                                        // subito dopo il grafico, ma poco prima della prima AwardCard.
                                        Row(
                                            modifier = staggeredModifier(rankedPlayers.size + 3)
                                                .fillMaxWidth(), // Occupa tutta la larghezza per spingere l'info a destra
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
                                                text = stringResource(R.string.btn_premi_partita), // 🌍 I18N
                                                // Usiamo lo stesso stile tipografico di "Andamento Partita" per mantenere coerenza visiva
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }


                                        // ====================================================================
                                        // STATISTICHE AVANZATE: IL CECCHINO 🎯
                                        // ====================================================================
                                        // 🧠 KOTLIN SCOPE FUNCTIONS: '?.let' esegue il blocco solo se cecchinoStat esiste.
                                        cecchinoStat?.let { stat ->
                                            val (sniperPlayer, maxJump) = stat
                                            // Usiamo il nostro componente globale.
                                            // 🧠 TEORIA: Passiamo lo 'staggeredModifier' per innescare l'animazione di entrata!
                                            AwardCard(
                                                icon = "🎯",
                                                title = stringResource(R.string.premio_cecchino), // 🌍 I18N
                                                playerName = sniperPlayer.name,
                                                playerColorInt = sniperPlayer.color,
                                                valueText = stringResource(
                                                    if (viewModel.isLowestScoreWins) R.string.label_punti_negativi else R.string.label_punti_positivi,
                                                    maxJump
                                                ), // 🌍 I18N: Placeholder %d
                                                modifier = staggeredModifier(rankedPlayers.size + 3).padding(
                                                    horizontal = 4.dp
                                                )
                                            )
                                        }

                                        // ====================================================================
                                        // STATISTICHE AVANZATE: L'INARRESTABILE 🔥
                                        // ====================================================================
                                        inarrestabileStat?.let { stat ->
                                            val (firePlayer, comboCount) = stat
                                            Spacer(modifier = Modifier.height(4.dp)) // Distanziatore
                                            AwardCard(
                                                icon = "🔥",
                                                title = stringResource(R.string.premio_inarrestabile), // 🌍 I18N
                                                playerName = firePlayer.name,
                                                playerColorInt = firePlayer.color,
                                                valueText = stringResource(R.string.label_combo, comboCount), // 🌍 I18N: Placeholder %d
                                                modifier = staggeredModifier(rankedPlayers.size + 4).padding(
                                                    horizontal = 4.dp
                                                )
                                            )
                                        }

                                        // ====================================================================
                                        // STATISTICHE AVANZATE: IL GAMBERO 🦞
                                        // ====================================================================
                                        gamberoStat?.let { stat ->
                                            val (gamberoPlayer, pointsLost) = stat
                                            Spacer(modifier = Modifier.height(4.dp))
                                            AwardCard(
                                                icon = "🦞",
                                                title = stringResource(R.string.premio_gambero), // 🌍 I18N
                                                playerName = gamberoPlayer.name,
                                                playerColorInt = gamberoPlayer.color,
                                                valueText = stringResource(
                                                    if (viewModel.isLowestScoreWins) R.string.label_punti_positivi else R.string.label_punti_negativi,
                                                    pointsLost
                                                ), // 🌍 I18N: Placeholder %d
                                                modifier = staggeredModifier(rankedPlayers.size + 5).padding(
                                                    horizontal = 4.dp
                                                )
                                            )
                                        }

                                        // ====================================================================
                                        // STATISTICHE AVANZATE: LA FENICE 🦅
                                        // ====================================================================
                                        feniceStat?.let { stat ->
                                            val (comebackPlayer, recoveryPoints) = stat
                                            Spacer(modifier = Modifier.height(8.dp))
                                            AwardCard(
                                                icon = "🦅",
                                                title = stringResource(R.string.premio_fenice), // 🌍 I18N
                                                playerName = comebackPlayer.name,
                                                playerColorInt = comebackPlayer.color,
                                                valueText = stringResource(
                                                    if (viewModel.isLowestScoreWins) R.string.label_punti_negativi else R.string.label_punti_positivi,
                                                    recoveryPoints
                                                ), // 🌍 I18N: Placeholder %d
                                                modifier = staggeredModifier(rankedPlayers.size + 6).padding(
                                                    horizontal = 4.dp
                                                )
                                            )
                                        }

                                        // ====================================================================
                                        // STATISTICHE AVANZATE: IL DITTATORE 👑
                                        // ====================================================================
                                        dittatoreStat?.let { stat ->
                                            val (dictatorPlayer, turns) = stat
                                            Spacer(modifier = Modifier.height(8.dp))
                                            AwardCard(
                                                icon = "👑",
                                                title = stringResource(R.string.premio_dittatore),
                                                playerName = dictatorPlayer.name,
                                                playerColorInt = dictatorPlayer.color,
                                                valueText = pluralStringResource(R.plurals.plural_turni, turns, turns),
                                                modifier = staggeredModifier(rankedPlayers.size + 7).padding(
                                                    horizontal = 4.dp
                                                )
                                            )
                                        }

                                        // ====================================================================
                                        // STATISTICHE AVANZATE: IL PREDATORE 🐺
                                        // ====================================================================
                                        predatoreStat?.let { stat ->
                                            val (predatorPlayer, overtakes) = stat
                                            Spacer(modifier = Modifier.height(8.dp))
                                            AwardCard(
                                                icon = "🐺",
                                                title = stringResource(R.string.premio_predatore),
                                                playerName = predatorPlayer.name,
                                                playerColorInt = predatorPlayer.color,
                                                valueText = pluralStringResource(R.plurals.plural_sorpassi, overtakes, overtakes),
                                                modifier = staggeredModifier(rankedPlayers.size + 8).padding(
                                                    horizontal = 4.dp
                                                )
                                            )
                                        }

                                        // ====================================================================
                                        // STATISTICHE AVANZATE: TESTA A TESTA 🤝
                                        // ====================================================================
                                        testaATestaStat?.let { stat ->
                                            val (p1, p2) = stat
                                            Spacer(modifier = Modifier.height(8.dp))
                                            AwardCard(
                                                icon = "🤝",
                                                title = stringResource(R.string.premio_testa_a_testa),
                                                playerName = stringResource(R.string.label_testa_a_testa_valore, p1.name, p2.name),
                                                playerColorInt = p1.color,
                                                valueText = "",
                                                modifier = staggeredModifier(rankedPlayers.size + 9).padding(
                                                    horizontal = 4.dp
                                                )
                                            )
                                        }

                                        // ====================================================================
                                        // STATISTICHE AVANZATE: LA LUMACA 🐌
                                        // ====================================================================
                                        lumacaStat?.let { stat ->
                                            val (snailPlayer, variations) = stat
                                            Spacer(modifier = Modifier.height(8.dp))
                                            AwardCard(
                                                icon = "🐌",
                                                title = stringResource(R.string.premio_lumaca),
                                                playerName = snailPlayer.name,
                                                playerColorInt = snailPlayer.color,
                                                valueText = pluralStringResource(R.plurals.plural_variazioni, variations, variations),
                                                modifier = staggeredModifier(rankedPlayers.size + 10).padding(
                                                    horizontal = 4.dp
                                                )
                                            )
                                        }

                                        // ====================================================================
                                        // STATISTICHE AVANZATE: IL DIESEL 🚂
                                        // ====================================================================
                                        dieselStat?.let { stat ->
                                            val (dieselPlayer, percentage) = stat
                                            Spacer(modifier = Modifier.height(8.dp))
                                            AwardCard(
                                                icon = "🚂",
                                                title = stringResource(R.string.premio_diesel),
                                                playerName = dieselPlayer.name,
                                                playerColorInt = dieselPlayer.color,
                                                valueText = stringResource(R.string.label_percentuale, percentage),
                                                modifier = staggeredModifier(rankedPlayers.size + 11).padding(
                                                    horizontal = 4.dp
                                                )
                                            )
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