package com.n380.scorecounter.ui.counter

import android.Manifest
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.VibrationEffect
import android.os.VibratorManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource // 🌍 I18N: Import fondamentale per le traduzioni UI
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
// Importiamo la classe Lifecycle per gestire il ciclo di vita della schermata.
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.n380.scorecounter.R // 🌍 I18N: Import per l'accesso ai file di risorsa XML
import com.n380.scorecounter.model.Player
import com.n380.scorecounter.notifications.TimerAlarmStore
import com.n380.scorecounter.notifications.TimerNotificationManager
import com.n380.scorecounter.notifications.TimerSoundController
import com.n380.scorecounter.ui.common.AnimatedLeaderboardGrid
import com.n380.scorecounter.ui.common.AutoResizedText
import com.n380.scorecounter.ui.common.formatTime
import com.n380.scorecounter.ui.common.rememberLeaderboardReorderState
import com.n380.scorecounter.ui.common.AppInfoDialog
import com.n380.scorecounter.ui.common.AppInfoPresets
import com.n380.scorecounter.ui.common.AppSnackbarHost
import com.n380.scorecounter.viewmodel.MatchViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

// ====================================================================
// SCHERMATA DEL CONTATORE: Gestione dei punteggi in tempo reale durante la partita.
// ====================================================================

@Composable
fun CounterScreen(
    viewModel: MatchViewModel,
    onNavigateToResults: () -> Unit,
    // Aggiungiamo un parametro per gestire l'uscita d'emergenza verso la Home
    onNavigateHome: () -> Unit,
    // Parametri opzionali per aprire automaticamente `TimerDialog` quando l'utente tocca la notifica dedicata
    openGameTimerRequest: Boolean = false,
    onOpenGameTimerHandled: () -> Unit = {}
) {
    // Stato per decidere se mostrare il popup di conferma azzeramento
    var showResetDialog by remember { mutableStateOf(false) }

    // ---> Stato per decidere se mostrare il popup di Fine Partita
    var showEndMatchDialog by remember { mutableStateOf(false) }

    // Variabile che indica se mostrare l'avviso di uscita "Salva-Vita" (se si preme Indietro per sbaglio)
    var showExitWarning by remember { mutableStateOf(false) }

    // Variabile per ricordare il tempo impostato manualemnte nel timer:
    var savedTimerMemory by rememberSaveable { mutableStateOf("") }

    // ---> STATI PER IL DADO VIRTUALE <---
    var showDiceDialog by rememberSaveable { mutableStateOf(false) }

    // ---> STATI PER IL PULSANTE TIMER VIRTUALE <---
    var showTimerDialog by rememberSaveable { mutableStateOf(false) }

    // Stato per mostrare il popup delle impostazioni del dado
    var showDiceSettingsDialog by rememberSaveable { mutableStateOf(false) }

    var diceResult by rememberSaveable { mutableIntStateOf(1) }
    // Contatore univoco per forzare l'aggiornamento dell'interfaccia ad ogni click
    var diceRollCount by rememberSaveable { mutableIntStateOf(0) }

    // --->Ricorda QUALE giocatore stiamo modificando manualmente con la tastiera <---
    // Se è "null", il popup per l'inserimento manuale è nascosto.
    var playerForManualEdit by remember { mutableStateOf<Player?>(null) }

    // STATO TUTORIAL: Controlla l'apertura del popup centrale con le regole nascoste (Manuale)
    var showInfoDialog by remember { mutableStateOf(false) }

    // Stato per la gestione della visibilità del dialogo della cronologia punteggi
    var showScoreHistoryDialog by rememberSaveable { mutableStateOf(false) }

    // Helper per forzare l'apertura pulita di `TimerDialog` chiudendo altri dialoghi secondari sovrapposti
    val forceOpenGameTimerDialog: () -> Unit = {
        showResetDialog = false
        showEndMatchDialog = false
        showExitWarning = false
        showDiceDialog = false
        showDiceSettingsDialog = false
        showInfoDialog = false
        showScoreHistoryDialog = false
        playerForManualEdit = null
        showTimerDialog = true
    }

    // Risponde alla richiesta proveniente da MainActivity (tap su notifica del timer di gioco)
    LaunchedEffect(openGameTimerRequest) {
        if (openGameTimerRequest) {
            forceOpenGameTimerDialog()
            onOpenGameTimerHandled()
        }
    }

    // ====================================================================
    // PROTEZIONE ANTI-SOVRAPPOSIZIONE DIALOGHI (Click & Multi-Touch Simultanei)
    // ====================================================================
    // Controlla in tempo reale (leggendo direttamente i MutableState di Compose) se almeno
    // un dialogo modale è già aperto. Quando l'utente preme due pulsanti nello stesso istante
    // (es. Timer e Dado con due dita), Compose esegue i due onClick in sequenza nello stesso frame
    // prima della ricomposizione: il primo click aggiorna subito il MutableState e questa funzione
    // blocca immediatamente il secondo click, impedendo l'apertura sovrapposta di due schede.
    val isAnyDialogOpen: () -> Boolean = {
        showResetDialog ||
                showEndMatchDialog ||
                showExitWarning ||
                showDiceDialog ||
                showDiceSettingsDialog ||
                showTimerDialog ||
                showInfoDialog ||
                showScoreHistoryDialog ||
                playerForManualEdit != null
    }

    // Cancello esclusivo: esegue l'azione di apertura solo se nessun altro popup è già attivo
    val openExclusiveDialog: (onOpen: () -> Unit) -> Unit = { onOpen ->
        if (!isAnyDialogOpen()) {
            onOpen()
        }
    }

    // SISTEMA SNACKBAR (Tasto Annulla Azzeramento)
    val snackbarHostState = remember { SnackbarHostState() }

    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    // 🎲 STATO E LOGICA TURNO PRIMO GIOCATORE ("Roulette" casuale)
    // Memorizza l'indice del giocatore attualmente illuminato durante i salti della roulette
    var highlightedPlayerIndex by remember { mutableStateOf<Int?>(null) }
    // Memorizza l'indice del giocatore estratto vincitore per mostrare il badge "Inizia!"
    var selectedFirstPlayerIndex by remember { mutableStateOf<Int?>(null) }
    // Flag booleano di protezione che disabilita il pulsante "Turno" durante l'animazione per evitare click sovrapposti
    var isRaffleAnimating by remember { mutableStateOf(false) }

    // 🧠 FUNZIONE AZIONE TURNO (Estrazione casuale con animazione a rallentamento progressivo):
    val startRaffle: () -> Unit = {
        val playerCount = viewModel.players.size
        if (playerCount >= 2 && !isRaffleAnimating && !isAnyDialogOpen()) {
            isRaffleAnimating = true
            selectedFirstPlayerIndex = null
            highlightedPlayerIndex = null

            coroutineScope.launch {
                // 1. Estrazione del vincitore in modo puramente casuale tramite Random.nextInt
                val winnerIndex = Random.nextInt(playerCount)

                // 2. Calcolo dei passi della roulette per durare circa 1,8 secondi (14 passi da 50ms a 220ms)
                val minSteps = 14
                val extraSteps = (winnerIndex - (minSteps % playerCount) + playerCount) % playerCount
                val totalSteps = minSteps + extraSteps

                var currentDelay = 50L
                val delayIncrement = (220L - 50L) / totalSteps

                for (step in 0..totalSteps) {
                    val currentIndex = step % playerCount
                    highlightedPlayerIndex = currentIndex
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    delay(currentDelay)
                    currentDelay += delayIncrement
                }

                // 3. Arresto sul vincitore estratto con vibrazione tattile di conferma
                highlightedPlayerIndex = winnerIndex
                selectedFirstPlayerIndex = winnerIndex
                isRaffleAnimating = false
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            }
        }
    }

    // Funzione di utilità per azzerare l'evidenziazione del turno al tocco o alla modifica del punteggio
    val clearRaffle: () -> Unit = {
        highlightedPlayerIndex = null
        selectedFirstPlayerIndex = null
    }


    // ---> AVVIO CRONOMETRO AUTOMATICO <---
    // LaunchedEffect fa partire un blocco di codice non appena questa pagina viene "disegnata" sullo schermo.
    // Rete di sicurezza: non avvia mai il cronometro se la partita è rimasta con 0 giocatori.
    LaunchedEffect(Unit) {
        if (viewModel.players.isNotEmpty()) {
            viewModel.startTimer()
        } else {
            onNavigateHome()
        }
    }

    // ====================================================================
    // LOGICA CRONOMETRO INTELLIGENTE (Pausa automatica in background)
    // ====================================================================

    // 1. LocalLifecycleOwner: Recupera il "proprietario" del ciclo di vita.
    // In Android, ogni schermata ha un ciclo di vita (nasce, diventa visibile, va in pausa, muore).
    // Con questo comando otteniamo l'oggetto che "governa" queste fasi per la pagina attuale.
    val lifecycleOwner = LocalLifecycleOwner.current

    // 2. LA VARIABILE: isTimerRunning
    // Creiamo una variabile locale per ricordare se il cronometro sta attualmente girando.
    // 🧠 GESTIONE CICLO DI VITA & NOTIFICHE TIMER IN BACKGROUND:
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Avvio senza permessi in caso di rifiuto dell'utente */ }

    LaunchedEffect(viewModel.maxDurationSeconds) {
        if (viewModel.maxDurationSeconds != null) {
            if (!TimerNotificationManager.hasNotificationPermission(context)) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // 4. DisposableEffect: Un effetto speciale di Compose.
    // "Disposable" significa "usa e getta". Serve per attivare una funzione quando la schermata
    // appare, e DEVE avere una funzione 'onDispose' alla fine per "pulire" tutto quando la schermata si chiude.
    DisposableEffect(lifecycleOwner) {

        // Creiamo la nostra "spia" (Observer) che ascolta i cambiamenti del telefono.
        val observer = LifecycleEventObserver { _, event ->
            // Controlliamo quale evento è appena successo
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    // Mostra la notifica silenziosa con il cronometro live solo se la partita è attiva in background
                    if (TimerAlarmStore.isMatchRunning(context)) {
                        val maxSecs = TimerAlarmStore.getMatchMaxDurationSeconds(context)
                        val isOvertime = TimerAlarmStore.isMatchOvertime(context)
                        val baseSecs = TimerAlarmStore.getMatchBaseSeconds(context)
                        val startedAt = TimerAlarmStore.getMatchStartedAtMillis(context)
                        val endMillis = TimerAlarmStore.getMatchEndTimeMillis(context)
                        val title = TimerAlarmStore.getMatchTitle(context)

                        val isCountdown = maxSecs != null
                        val referenceTimeMillis = when {
                            isCountdown && !isOvertime -> endMillis
                            isOvertime && maxSecs != null -> startedAt + (maxSecs - baseSecs) * 1000L
                            else -> startedAt - baseSecs * 1000L
                        }

                        TimerNotificationManager.showOngoingMatchNotification(
                            context = context,
                            matchTitle = title,
                            isCountdown = isCountdown,
                            isOvertime = isOvertime,
                            referenceTimeMillis = referenceTimeMillis
                        )
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    // Cancella la notifica silenziosa e sincronizza i secondi del timer con l'orologio reale
                    TimerNotificationManager.cancelOngoingMatch(context)
                    viewModel.syncTimerWithClock()

                    // Gestione sincronizzazione timer di gioco quando `TimerDialog` non è ancora montato:
                    if (!showTimerDialog) {
                        when {
                            // Se l'utente aveva già premuto "Ferma" sulla notifica, consumiamo il flag e assicuriamo il silenzio
                            TimerAlarmStore.consumeGameTimerStoppedFromNotification(context) -> {
                                TimerSoundController.stopAlarm(context)
                                TimerNotificationManager.cancelExpiredGame(context)
                            }
                            // Se il timer di gioco è scaduto in background (es. utente rientra dall'icona app),
                            // apriamo automaticamente `TimerDialog` così può fermare subito la sveglia dal tasto rosso
                            TimerAlarmStore.isGameTimerExpiredPending(context) -> {
                                forceOpenGameTimerDialog()
                            }
                        }
                    }
                }
                else -> {}
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    // ====================================================================

    // ---> SCHERMO SEMPRE ACCESO (Centralizzato in MainActivity tramite preferenze utente) <---
    // 🧠 NOTA ARCHITETTURALE: La gestione della flag 'FLAG_KEEP_SCREEN_ON' è ora gestita
    // reattivamente a livello di 'MainActivity' in base all'impostazione scelta dall'utente:
    // - "Solo in partita" (attiva durante 'counter')
    // - "Sempre attivo" (attiva in tutta l'app)
    // - "Disattivato" (disattivata ovunque)

    // ---> IL SALVA-VITA (BackHandler) <---
    // Intercetta il tasto "Indietro" fisico o lo swipe back del telefono.
    // Invece di uscire direttamente, cambia lo stato per far apparire il dialogo di conferma.
    BackHandler {
        // 🧠 BUG FIX: DOPPIA VIBRAZIONE
        // Abbiamo rimosso 'haptic.performHapticFeedback(HapticFeedbackType.LongPress)' da qui.
        // Motivo tecnico: I sistemi Android moderni forniscono già un feedback tattile nativo
        // quando viene eseguita la gesture "Back". Aggiungendone uno manuale, l'utente
        // percepiva un fastidioso "doppio colpo". Lasciando fare al sistema, il feedback
        // rimane singolo, pulito e coerente con il resto del sistema operativo.
        openExclusiveDialog {
            showExitWarning = true
        }
    }

    val vibratorManager = remember {
        context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
    }
    val vibrator = remember { vibratorManager?.defaultVibrator }

    // 🧠 LOGICA CONTO ALLA ROVESCIA GLOBALE ED EFFETTI CELEBRATIVI/AVVISO:
    // Quando è impostata una durata massima per la sfida, gestisce l'avviso a 1 minuto dalla fine,
    // la vibrazione crescente negli ultimi 3 secondi (3, 2, 1) e l'apertura del dialogo a tempo scaduto.
    LaunchedEffect(viewModel.matchDurationSeconds, viewModel.maxDurationSeconds, viewModel.isOvertimeMode) {
        val maxSecs = viewModel.maxDurationSeconds
        if (maxSecs != null && !viewModel.isOvertimeMode) {
            val remaining = maxSecs - viewModel.matchDurationSeconds

            // Avviso ad 1 minuto dalla fine (60 secondi rimanenti): 3 vibrazioni consecutive veloci
            if (remaining == 60L) {
                if (vibrator != null && vibrator.hasVibrator()) {
                    val timings = longArrayOf(0L, 120L, 90L, 120L, 90L, 120L)
                    val amplitudes = intArrayOf(0, 220, 0, 220, 0, 220)
                    vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                } else {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            }

            // Vibrazione crescente negli ultimi 3 secondi (3, 2, 1s) ispirata a `TimerDialog.kt`
            if (remaining in 1L..3L && vibrator != null && vibrator.hasVibrator()) {
                val amplitude = when (remaining) {
                    3L -> 60
                    2L -> 140
                    1L -> 255
                    else -> 255
                }
                vibrator.vibrate(VibrationEffect.createOneShot(180L, amplitude))
            }

            // Scadenza durata limite: sospende il cronometro e mostra MatchDurationExpiredDialog
            if (remaining <= 0L && !viewModel.showDurationExpiredDialog) {
                viewModel.pauseTimer()
                viewModel.showDurationExpiredDialog = true
            }
        }
    }

    // --------------------------------------------------------------------
    // ORDINAMENTO DINAMICO CLASSIFICA & PROTEZIONE TOCCHI IN RIORDINO
    // --------------------------------------------------------------------
    // Calcoliamo l'elenco visualizzato (ordinato per classifica se attivo) e lo stato
    // condiviso tra Portrait e Landscape per animare fluidamente gli scambi e bloccare
    // temporaneamente (~300 ms) i controlli punteggio solo quando cambia l'ordine delle card.
    val displayedPlayers = getDisplayedLeaderboardPlayers(viewModel)
    val leaderboardState = rememberLeaderboardReorderState(
        viewModel = viewModel,
        displayedPlayers = displayedPlayers
    )

    // --------------------------------------------------------------------
    // RILEVAMENTO ORIENTAMENTO SCHERMO (RESPONSIVE ROUTING)
    // --------------------------------------------------------------------
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    if (isLandscape) {
        // ====================================================================
        // ORIENTAMENTO ORIZZONTALE (LANDSCAPE) -> DELEGATO A CounterScreenLandscape.kt
        // ====================================================================
        CounterScreenLandscape(
            viewModel = viewModel,
            displayedPlayers = displayedPlayers,
            leaderboardState = leaderboardState,
            onNavigateToResults = onNavigateToResults,
            onNavigateHome = onNavigateHome,
            showResetDialog = showResetDialog,
            onShowResetDialogChange = { open ->
                if (open) openExclusiveDialog { showResetDialog = true } else showResetDialog = false
            },
            showEndMatchDialog = showEndMatchDialog,
            onShowEndMatchDialogChange = { open ->
                if (open) openExclusiveDialog { showEndMatchDialog = true } else showEndMatchDialog = false
            },
            showInfoDialog = showInfoDialog,
            onShowInfoDialogChange = { open ->
                if (open) openExclusiveDialog { showInfoDialog = true } else showInfoDialog = false
            },
            showScoreHistoryDialog = showScoreHistoryDialog,
            onShowScoreHistoryDialogChange = { open ->
                if (open) openExclusiveDialog { showScoreHistoryDialog = true } else showScoreHistoryDialog = false
            },
            showTimerDialog = showTimerDialog,
            onShowTimerDialogChange = { open ->
                if (open) openExclusiveDialog { showTimerDialog = true } else showTimerDialog = false
            },
            showDiceDialog = showDiceDialog,
            onShowDiceDialogChange = { open ->
                if (open) openExclusiveDialog { showDiceDialog = true } else showDiceDialog = false
            },
            diceResult = diceResult,
            onDiceResultChange = { diceResult = it },
            diceRollCount = diceRollCount,
            onDiceRollCountChange = { diceRollCount = it },
            playerForManualEdit = playerForManualEdit,
            onPlayerForManualEditChange = { player ->
                if (player != null) {
                    openExclusiveDialog { playerForManualEdit = player }
                } else {
                    playerForManualEdit = null
                }
            },
            isAnyDialogOpen = isAnyDialogOpen,
            haptic = haptic,
            snackbarHostState = snackbarHostState,
            highlightedPlayerIndex = highlightedPlayerIndex,
            selectedFirstPlayerIndex = selectedFirstPlayerIndex,
            isRaffleAnimating = isRaffleAnimating,
            onStartRaffle = startRaffle,
            onClearRaffle = clearRaffle
        )
    } else {
        // ====================================================================
        // ORIENTAMENTO VERTICALE (PORTRAIT) -> SCAFFOLD STANDARD
        // ====================================================================
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,

            // Montiamo la Snackbar in questa schermata per gli avvisi
            snackbarHost = { AppSnackbarHost(snackbarHostState) },
            // Usiamo la "bottomBar" (barra inferiore) dello Scaffold per i tasti principali d'azione
            // --------------------------------------------------------------------
            // BOTTOM BAR: IL "DOCK" DEI COMANDI
            // --------------------------------------------------------------------
            bottomBar = {
                // ---> LEZIONE: LA PIATTAFORMA VISIVA (Surface) <---
                // Invece di lasciare i bottoni sospesi nel vuoto, li avvolgiamo in una Surface.
                // Questa agirà come un "muro" semi-trasparente che nasconde le carte che scorrono sotto,
                // eliminando il rumore visivo e dando risalto ai bottoni.
                Surface(
                    // Sfondo scuro (colore di background del tema) quasi solido al 95%
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.95f),
                    // ANGOLI SUPERIORI ARROTONDATI
                    // Usiamo RoundedCornerShape specificando SOLO gli angoli in alto (topStart e topEnd).
                    // Mettendo 24.dp creiamo una curva morbida che "abbraccia" visivamente i bottoni da 20.dp,
                    // mentre gli angoli in basso restano a 0.dp (piatti) per aderire al vetro del telefono.
                    shape = RoundedCornerShape(24.dp),
                    // Bordo superiore sottilissimo per staccare nettamente la barra dalla lista
                    border = BorderStroke(width = 1.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            // navigationBarsPadding() assicura che i bottoni non finiscano MAI sotto
                            // la barra di navigazione nativa di Android (quella con la linea bianca in basso).
                            .navigationBarsPadding()
                            // Padding interno della barra
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // ========================================================
                        // TASTO SECONDARIO: AZZERA (GHOST BUTTON)
                        // ========================================================
                        OutlinedButton(
                            onClick = {
                                if (viewModel.isNavigationLocked || isAnyDialogOpen()) return@OutlinedButton
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                diceRollCount++

                                // 🧠 LOGICA DIDATTICA (Conferma Azioni Rapide):
                                // Verifichiamo se l'utente ha attivato la richiesta di conferma nelle impostazioni.
                                if (viewModel.confirmQuickActions) {
                                    showResetDialog = true // Mostra il dialogo di conferma azzeramento
                                } else {
                                    viewModel.resetScoresWithUndo() // Esegue l'azzeramento istantaneamente senza dialoghi
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(60.dp), // Altezza Expressive massiccia
                            shape = RoundedCornerShape(20.dp), // Angoli coerenti col Design System
                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f))
                        ) {
                            // 🧠 LEZIONE UI: Aggiunta dell'Ancora Visiva (Icona)
                            Icon(
                                imageVector = Icons.Filled.Refresh, // L'icona universale di ripristino
                                contentDescription = null, // Già spiegato dal testo a fianco, non serve per i non vedenti
                                modifier = Modifier
                                    .padding(end = 8.dp) // Spaziatura aurea di Material Design
                                    .size(28.dp) // Dimensione decisa e massiccia in linea con il testo
                            )

                            AutoResizedText(
                                // 🌍 I18N: Lettura nativa.
                                text = stringResource(R.string.btn_azzera),
                                // Utilizziamo lo stile titleLarge (Proprietà di MaterialTheme)
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // ========================================================
                        // TASTO PRIMARIO: FINE MATCH (CALL TO ACTION)
                        // ========================================================
                        // Usiamo 'enabled' collegandolo alla logica del ViewModel.
                        // Il pulsante sarà grigio e non cliccabile se nessuno ha ancora giocato.
                        Button(
                            enabled = viewModel.canEndMatch,
                            onClick = {
                                // PROTEZIONE LUCCHETTO: Ignora se stiamo azzerando o c'è già un dialogo aperto
                                if (viewModel.isNavigationLocked || isAnyDialogOpen()) return@Button
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                                // 🧠 LOGICA DIDATTICA (Conferma Azioni Rapide):
                                // Se attivo, mette in pausa il timer e apre il dialogo di fine partita.
                                // Se disattivo, chiude istantaneamente la partita, salva e naviga ai risultati.
                                if (viewModel.confirmQuickActions) {
                                    viewModel.pauseTimer()
                                    showEndMatchDialog = true
                                } else {
                                    if (viewModel.lockNavigation()) {
                                        viewModel.pauseTimer()
                                        viewModel.saveCurrentMatch()
                                        onNavigateToResults()
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(60.dp), // Altezza Expressive massiccia
                            shape = RoundedCornerShape(20.dp), // Angoli coerenti col Design System
                            // L'elevazione (ombra) sparisce se il tasto è disattivato per non sembrare "premibile"
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = if (viewModel.canEndMatch) 8.dp else 0.dp
                            ),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                // Colori per lo stato disattivato (Material 3 Standard: 12% sfondo, 38% testo)
                                disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                                disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            )
                        ) {
                            // 🧠 LEZIONE UI: L'icona erediterà dinamicamente il colore 'onPrimaryContainer'
                            // o 'disabledContentColor' in automatico da ButtonDefaults!
                            Icon(
                                imageVector = Icons.Filled.Flag, // La bandiera del traguardo per indicare la fine
                                contentDescription = null,
                                modifier = Modifier
                                    .padding(end = 8.dp) // Spaziatura aurea
                                    .size(28.dp)
                            )

                            AutoResizedText(
                                // 🌍 I18N: Testo estratto.
                                text = stringResource(R.string.btn_fine_match),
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
                // 1. RIGA IN ALTO: TITOLO A SINISTRA E AZIONI SECONDARIE A DESTRA
                // ====================================================================
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AutoResizedText(
                        // ====================================================================
                        // 🧠 LEZIONE TEORICA I18N: Condizioni Logiche e Traduzioni
                        // ====================================================================
                        // Il Kotlin valuta lespressioni condizionali in linea (Inline If).
                        // Se il ViewModel non ha un titolo (l'utente ha skippato la compilazione),
                        // passiamo la traduzione ufficiale (es. "Sfida" in IT, "Challenge" in EN).
                        // Altrimenti, stampiamo esattamente ciò che l'utente ha digitato in CreateMatchScreen!
                        text = if (viewModel.matchTitle.isEmpty()) stringResource(R.string.titolo_sfida_default) else viewModel.matchTitle,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    )

                    // Pulsanti d'azione secondari circolari ad ampiezza discreta: Cronologia e Info
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Pulsante circolare Cronologia (abilitato solo se è stato assegnato almeno un punto)
                        val isHistoryEnabled = viewModel.scoreActions.isNotEmpty()
                        FilledIconButton(
                            onClick = {
                                if (isHistoryEnabled) {
                                    openExclusiveDialog {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        showScoreHistoryDialog = true
                                    }
                                }
                            },
                            enabled = isHistoryEnabled,
                            modifier = Modifier.size(36.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = if (isHistoryEnabled) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
                                contentColor = if (isHistoryEnabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
                                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = stringResource(R.string.desc_cronologia_icon),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Pulsante circolare Info
                        FilledIconButton(
                            onClick = {
                                openExclusiveDialog {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    showInfoDialog = true
                                }
                            },
                            modifier = Modifier.size(36.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) {
                            Icon(
                                Icons.Filled.Info,
                                contentDescription = stringResource(R.string.desc_info_icon),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // ====================================================================
                // 2. BARRA DEGLI STRUMENTI (Toolbar Card)
                // ====================================================================
                // 🧠 DESIGN CHOICE: Abbiamo incapsulato gli strumenti in una Card dedicata.
                // Questo crea un "ponte" visivo tra il titolo e la lista giocatori,
                // dando ordine a pulsanti che prima sembravano "galleggiare" nel vuoto.
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 12.dp),
                    shape = RoundedCornerShape(20.dp),
                    // Usiamo surfaceVariant con un tocco di trasparenza per non appesantire troppo la parte alta
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.80f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp), // Padding interno calibrato
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        // --- BLOCCO SINISTRO: Indicatore del Tempo trascorso e Obiettivo ---
                        // 🧠 RESPIRO PER IL TEMPO DI GIOCO (ARMONIA GRAFICA):
                        // Aumentiamo il padding a destra (padding end = 12.dp) per la Column del cronometro (🕒 32:10).
                        // In questo modo le cifre del tempo che scorre hanno un generoso respiro visivo e non risultano mai schiacciate contro il pulsante Timer!
                        Column(
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            // Allineamento verticale perfetto: aggiungiamo padding(start = 4.dp)
                            // per allineare l'icona dell'orologio esattamente con la 'T' di "Traguardo" sottostante.
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 4.dp)
                            ) {
                                val isCountdownActive = viewModel.maxDurationSeconds != null
                                val remainingSeconds = if (isCountdownActive) {
                                    viewModel.maxDurationSeconds!! - viewModel.matchDurationSeconds
                                } else 0L

                                Icon(
                                    imageVector = if (isCountdownActive) Icons.Filled.Alarm else Icons.Filled.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp).padding(end = 4.dp),
                                    tint = if (isCountdownActive && (remainingSeconds <= 60L || viewModel.isOvertimeMode)) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (isCountdownActive) formatTime(remainingSeconds) else formatTime(viewModel.matchDurationSeconds),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (isCountdownActive && (remainingSeconds <= 60L || viewModel.isOvertimeMode)) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            // RIGA OBIETTIVO: Traguardo (se impostato)
                            if (viewModel.targetScore.isNotBlank()) {
                                AutoResizedText(
                                    text = stringResource(R.string.desc_obbiettivo, viewModel.targetScore),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                    modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                                )
                            }
                        }

                        // --- BLOCCO DESTRO: I TRE STRUMENTI (Timer, Dado, Sorteggio) A TUTTA LARGHEZZA ---
                        // 🧠 ESPANSIONE DINAMICA A TUTTA LARGHEZZA:
                        // Assegnando Modifier.weight(1f) alla Row genitore dei 3 pulsanti, questa si espande fino a toccare il bordo destro della Card.
                        // Ciascuno dei 3 pulsanti riceve Modifier.weight(1f), distribuendo il 100% dello spazio orizzontale rimanente in modo uniforme!
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            // PULSANTE TIMER: Per impostare conti alla rovescia
                            // Protetto da openExclusiveDialog: se premuto insieme a Dado, vince solo il primo
                            FilledTonalButton(
                                onClick = {
                                    openExclusiveDialog {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        showTimerDialog = true
                                    }
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                contentPadding = PaddingValues(horizontal = 2.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                            ) {
                                Icon(Icons.Filled.Timer, null, modifier = Modifier.size(18.dp).padding(end = 4.dp))
                                AutoResizedText(
                                    text = stringResource(R.string.btn_timer),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // PULSANTE DADO: Per estrazioni casuali
                            // Protetto da openExclusiveDialog: se premuto insieme a Timer, vince solo il primo
                            FilledTonalButton(
                                onClick = {
                                    openExclusiveDialog {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        diceResult = (1..viewModel.diceSides).random()
                                        showDiceDialog = true
                                    }
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                contentPadding = PaddingValues(horizontal = 2.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            ) {
                                Icon(Icons.Filled.Casino, null, modifier = Modifier.size(18.dp).padding(end = 4.dp))
                                AutoResizedText(stringResource(R.string.btn_dado), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            }

                            // PULSANTE TURNO: Per la scelta casuale del primo giocatore che inizia la partita
                            FilledTonalButton(
                                onClick = {
                                    if (!isAnyDialogOpen()) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        startRaffle()
                                    }
                                },
                                enabled = viewModel.players.size >= 2 && !isRaffleAnimating,
                                modifier = Modifier
                                    .height(48.dp)
                                    .weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                contentPadding = PaddingValues(horizontal = 2.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            ) {
                                Icon(Icons.Filled.Shuffle, null, modifier = Modifier.size(18.dp).padding(end = 4.dp))
                                AutoResizedText(
                                    text = stringResource(R.string.btn_sorteggio),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // ---> CALCOLO DELLA CORONA DEL LEADER IN TEMPO REALE <---
                // Calcoliamo il punteggio rilevante per il leader in base al criterio di vittoria attivo (minimo se vince il più basso, massimo altrimenti)
                val winningScore = if (viewModel.isLowestScoreWins) {
                    viewModel.players.minOfOrNull { it.score } ?: 0
                } else {
                    viewModel.players.maxOfOrNull { it.score } ?: 0
                }
                val maxScore = viewModel.players.maxOfOrNull { it.score } ?: 0

                // ---> CONTROLLO VITTORIA AUTOMATICA <---
                // LaunchedEffect(maxScore) è un "osservatore spia". Gli diciamo di tenere d'occhio la variabile "maxScore".
                // Ogni volta che i punti di un giocatore cambiano alzando l'asticella, lui esegue questo blocco alla velocità della luce.
                LaunchedEffect(maxScore) {
                    // Trasformiamo il testo dell'obiettivo in un numero vero (Int). Se il campo è vuoto, diventa "null".
                    val target = viewModel.targetScore.toIntOrNull()

                    // Regola della Vittoria: Se l'obiettivo esiste, è maggiore di 0, e il leader ha raggiunto o superato l'obiettivo...
                    if (target != null && target > 0 && maxScore >= target) {
                        // Usiamo il lucchetto del ViewModel per l'autopilota!
                        // In questo modo se l'utente preme "Azzera" lo stesso istante, non esplode nulla.
                        if (viewModel.lockNavigation()) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress) // Vibrazione della vittoria!
                            viewModel.pauseTimer() // Fermiamo l'orologio
                            // 💾 SALVATAGGIO AUTOMATICO (AUTO-SAVE)
                            // Nel momento esatto in cui l'autopilota dichiara la fine,
                            viewModel.saveCurrentMatch()// sigilliamo i dati nel database prima di cambiare pagina!
                            onNavigateToResults() // Passiamo automaticamente alla schermata finale dei coriandoli!
                        }
                    }
                }

                // ---> IL NUOVO CONTENITORE DEL TAVOLO (Box di Sfondo) <---
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        // weight(1f) dice alla Card: "Allungati occupando tutto lo spazio vuoto che c'è tra
                        // l'intestazione in alto e i bottoni in basso"
                        .weight(1f)
                        // Aggiungiamo un margine inferiore per non farla incollare ai tasti "Azzera/Fine Match"
                        .padding(bottom = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    // ---> MODIFICA 1: Stondatura completa <---
                    // Scrivendo solo 24.dp (senza specificare top o bottom), Android stonda tutti e 4 gli angoli!
                    shape = RoundedCornerShape(24.dp)
                ) {
                    // 🧠 ARCHITETTURA RESPONSIVA ADATTIVA (BoxWithConstraints):
                    // Misuriamo l'altezza e la larghezza reali a disposizione del tavolo.
                    // Invece di imporre soglie rigide per numero di giocatori, calcoliamo lo spazio
                    // effettivo disponibile per ciascuna riga (`rowHeight`):
                    // - Se `rowHeight >= minCompactCardHeight` (64.dp), distribuiamo tutte le card
                    //   riempiendo il 100% del tavolo senza vuoti inferiori.
                    // - Se `rowHeight >= minExpandedCardHeight` (96.dp), le card adottano il layout
                    //   espanso a due fasce; altrimenti usano il layout compatto ad altezza espansa.
                    // - Solo quando i giocatori sono troppo numerosi (`rowHeight < 64.dp`) si attiva
                    //   lo scorrimento fluido mantenendo la dimensione minima garantita.
                    val tablePadding = 12.dp // Margine perimetrale uniforme su tutti e 4 i lati del tavolo
                    val spacingBetweenCards = tablePadding // 🧠 Distanza tra le varie card IDENTICA al margine perimetrale!

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(tablePadding) // 🧠 Margine esterno perfettamente uniforme sui 4 lati (top, bottom, start, end)
                    ) {
                        val availableWidth = maxWidth
                        val availableHeight = maxHeight
                        val playerCount = displayedPlayers.size

                        // 🧠 SOGLIE MINIME DI ERGONOMIA:
                        // - minExpandedCardHeight (96.dp): altezza minima per il layout a due righe (nome sopra, pulsanti sotto).
                        // - minCompactCardHeight (64.dp): altezza minima confortevole al tocco per il layout su singola riga.
                        val minExpandedCardHeight = 96.dp
                        val minCompactCardHeight = 64.dp

                        // Schermi ampi (tablet / foldable aperto in verticale con larghezza >= 540.dp)
                        val isTabletOrWide = availableWidth >= 540.dp
                        val useTwoColumns = isTabletOrWide && playerCount >= 2
                        val numColumns = if (useTwoColumns) 2 else 1
                        val numRows = if (playerCount > 0) (playerCount + numColumns - 1) / numColumns else 0

                        val totalSpacing = spacingBetweenCards * (numRows - 1).coerceAtLeast(0)
                        val rowHeight = if (numRows > 0) (availableHeight - totalSpacing) / numRows else availableHeight

                        val fitsWithoutScroll = playerCount >= 1 && rowHeight >= minCompactCardHeight
                        val isExpandedMode = rowHeight >= minExpandedCardHeight

                        if (fitsWithoutScroll) {
                            // 🌟 GRIGLIA UNIFICATA AD 1 O 2 COLONNE (Smartphone Portrait & Tablet Portrait):
                            // Tutti i giocatori condividono lo stesso contenitore Compose (`AnimatedLeaderboardGrid`),
                            // garantendo che su tablet gli scambi tra colonna sinistra e destra animino fluidamente
                            // in 2D senza distruggere né ricreare le card!
                            AnimatedLeaderboardGrid(
                                items = displayedPlayers,
                                keySelector = { it.name },
                                columns = numColumns,
                                spacing = spacingBetweenCards,
                                columnMajor = useTwoColumns,
                                animatePlacement = viewModel.dynamicLeaderboardSorting,
                                priorityKey = leaderboardState.lastMovedPlayerName,
                                singleItemMinHeight = 140.dp,
                                singleItemMaxHeight = 230.dp,
                                modifier = Modifier.fillMaxSize()
                            ) { p ->
                                val isLeader = if (viewModel.isLowestScoreWins) p.score == winningScore else (p.score == winningScore && winningScore > 0)
                                val playerIndex = viewModel.players.indexOf(p)
                                val isRaffleHighlighted = (highlightedPlayerIndex != null && highlightedPlayerIndex == playerIndex)
                                val showStartBadge = (!isRaffleAnimating && selectedFirstPlayerIndex != null && selectedFirstPlayerIndex == playerIndex)

                                PlayerScoreCard(
                                    player = p,
                                    isLeader = isLeader,
                                    isRaffleHighlighted = isRaffleHighlighted,
                                    showStartBadge = showStartBadge,
                                    isScoreButtonsEnabled = !isRaffleAnimating,
                                    isReorderInputLocked = leaderboardState.isInputLocked,
                                    positiveStep = viewModel.longPressPositiveStep,
                                    negativeStep = viewModel.longPressNegativeStep,
                                    totalPlayers = playerCount,
                                    isExpandedMode = isExpandedMode,
                                    // Propaga l'impostazione punteggi negativi per disabilitare il tasto '-' a 0 se disattivata
                                    allowNegativeScores = viewModel.allowNegativeScores,
                                    modifier = Modifier.fillMaxSize(),
                                    onScoreChange = { amount ->
                                        leaderboardState.handleScoreChange(p, amount) { clearRaffle() }
                                    },
                                    onScoreClick = {
                                        if (!leaderboardState.isInputLocked) {
                                            openExclusiveDialog { playerForManualEdit = p }
                                        }
                                    },
                                    onCardClick = { clearRaffle() }
                                )
                            }
                        } else {
                            // 📊 SCORRIMENTO FLUIDO AD ALTA DENSITÀ (Quando i giocatori superano la capacità dello schermo)
                            // Mantiene garantita l'altezza minima confortevole di ciascuna card senza comprimerla ulteriormente.
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(spacingBetweenCards)
                            ) {
                                items(
                                    items = displayedPlayers,
                                    key = { player -> player.name } // Chiave stabile per animazioni fluide
                                ) { p ->
                                    val isLeader = if (viewModel.isLowestScoreWins) p.score == winningScore else (p.score == winningScore && winningScore > 0)
                                    val playerIndex = viewModel.players.indexOf(p)
                                    val isRaffleHighlighted = (highlightedPlayerIndex != null && highlightedPlayerIndex == playerIndex)
                                    val showStartBadge = (!isRaffleAnimating && selectedFirstPlayerIndex != null && selectedFirstPlayerIndex == playerIndex)
                                    val isPriorityMover = leaderboardState.lastMovedPlayerName == p.name

                                    PlayerScoreCard(
                                        player = p,
                                        isLeader = isLeader,
                                        isRaffleHighlighted = isRaffleHighlighted,
                                        showStartBadge = showStartBadge,
                                        isScoreButtonsEnabled = !isRaffleAnimating,
                                        isReorderInputLocked = leaderboardState.isInputLocked,
                                        positiveStep = viewModel.longPressPositiveStep,
                                        negativeStep = viewModel.longPressNegativeStep,
                                        totalPlayers = playerCount,
                                        isExpandedMode = false,
                                        // Propaga l'impostazione punteggi negativi per disabilitare il tasto '-' a 0 se disattivata
                                        allowNegativeScores = viewModel.allowNegativeScores,
                                        modifier = Modifier
                                            .zIndex(if (isPriorityMover) 1f else 0f)
                                            .animateItem(
                                                fadeInSpec = tween(durationMillis = 220),
                                                fadeOutSpec = tween(durationMillis = 180),
                                                placementSpec = spring(
                                                    dampingRatio = 0.94f,
                                                    stiffness = 230f
                                                )
                                            ),
                                        onScoreChange = { amount ->
                                            leaderboardState.handleScoreChange(p, amount) { clearRaffle() }
                                        },
                                        onScoreClick = {
                                            if (!leaderboardState.isInputLocked) {
                                                openExclusiveDialog { playerForManualEdit = p }
                                            }
                                        },
                                        onCardClick = { clearRaffle() }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // =========================================================================================
    // MODALE INSERIMENTO MANUALE: GESTIONE AVANZATA DEL FOCUS, TESTO ED ESPRESSIONI A CATENA
    // =========================================================================================
    if (playerForManualEdit != null) {
        ScoreEditDialog(
            player = playerForManualEdit!!,
            viewModel = viewModel,
            onDismiss = { playerForManualEdit = null }
        )
    }

    // --------------------------------------------------------------------
    // DIALOGO DI CONFERMA: AZZERAMENTO PUNTEGGI
    // --------------------------------------------------------------------
    // L'espressione 'if (showResetDialog)' agisce come un interruttore di rendering.
    // In Compose, se questa condizione è falsa, il codice al suo interno non viene
    // ignorato, ma non viene proprio disegnato sullo schermo.
    if (showResetDialog) {

        // AlertDialog è il componente standard Material 3 per creare popup modali.
        // Un popup modale blocca tutte le interazioni con la schermata sottostante.
        AlertDialog(
            // onDismissRequest è un evento che viene scatenato da Android quando l'utente
            // clicca lo sfondo scuro fuori dal popup, oppure preme il tasto indietro fisico.
            onDismissRequest = {
                showResetDialog = false
            },

            // icon posiziona un'immagine in alto al centro del popup.
            icon = {
                Icon(
                    imageVector = Icons.Filled.Warning, // L'icona vettoriale predefinita di sistema
                    contentDescription = stringResource(R.string.desc_attenzione_icon), // 🌍 I18N: Testo invisibile letto dagli screen reader per ciechi
                    // tint colora l'icona. Usiamo MaterialTheme.colorScheme.error per
                    // estrarre il colore rosso dinamico previsto dal tema del telefono.
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(36.dp),
                )
            },

            // title è l'intestazione in grassetto.
            title = {
                Text(
                    text = stringResource(R.string.titolo_conferma_azzeramento), // 🌍 I18N
                    fontWeight = FontWeight.Bold
                )
            },

            // text è il corpo del messaggio.
            text = {
                Text(
                    text = stringResource(R.string.msg_conferma_azzeramento), // 🌍 I18N
                    textAlign = TextAlign.Justify,// l'oggetto TextAlign con Justify ci permette di giustificare il testo
                )
            },

            // confirmButton è l'area in basso a destra destinata ai pulsanti.
            // Per aggirare il suo allineamento nativo a destra, passiamo come parametro
            // una Row (Riga) che prenderà il controllo totale dello spazio.
            confirmButton = {
                Row(
                    // Modifier.fillMaxWidth() impone alla riga di allargarsi orizzontalmente al 100%.
                    modifier = Modifier.fillMaxWidth(),
                    // horizontalArrangement definisce la gestione dello spazio vuoto.
                    // spacedBy(12.dp) inietta esattamente 12 pixel di spazio rigido e non
                    // comprimibile tra i pulsanti che inseriremo all'interno della riga.
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    // OutlinedButton è un pulsante trasparente delineato solo da un bordo.
                    // Visivamente indica un'azione secondaria (di fuga o annullamento).
                    OutlinedButton(
                        // onClick è una lambda (una funzione): definisce il codice che
                        // verrà eseguito nel millisecondo esatto in cui il pulsante viene premuto.
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            showResetDialog = false
                        },
                        // I Modifiers in Compose sono a cascata e definiscono forma e spazio.
                        modifier = Modifier
                            // weight(1f) è una proporzione. Essendoci due bottoni con weight(1f),
                            // Compose calcola lo spazio totale, toglie i 12dp centrali,
                            // e divide il resto esattamente in due metà uguali (50% e 50%).
                            .weight(1f)
                            // height(48.dp) forza l'altezza verticale a 48 pixel (standard accessibilità touch).
                            .height(48.dp),
                        // shape definisce i contorni. RoundedCornerShape smussa gli angoli.
                        // 20.dp è un raggio molto alto, creando il tipico effetto a "pillola".
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        AutoResizedText(text = stringResource(R.string.btn_annulla), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold) // 🌍 I18N: Riutilizzo chiave Annulla
                    }

                    // Button è il pulsante pieno (Filled) standard. Indica l'azione primaria.
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            // viewModel è l'oggetto che contiene le logiche di calcolo.
                            // Invochiamo la sua funzione per manipolare la lista punti in background.
                            viewModel.resetScoresWithUndo()
                            showResetDialog = false
                        },
                        // Riapplichiamo l'esatto stesso Modifier del pulsante precedente
                        // per garantire la perfetta simmetria geometrica.
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(20.dp),
                        // colors permette di sovrascrivere lo schema colori predefinito del pulsante.
                        colors = ButtonDefaults.buttonColors(
                            // containerColor stabilisce il colore di riempimento.
                            // Applichiamo la semantica 'error' (rosso) per indicare azioni irreversibili.
                            containerColor = MaterialTheme.colorScheme.error,
                            // contentColor stabilisce il colore di ciò che sta dentro il bottone (es: il testo).
                            // 'onError' è un colore generato da sistema per essere sempre leggibile sul rosso.
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) {
                        AutoResizedText(
                            text = stringResource(R.string.btn_conferma_azzera), // 🌍 I18N
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        )
    }

    // ====================================================================
    // DIALOGHI MODALI CONDIVISI (Renderizzati sia in Portrait sia in Landscape)
    // ====================================================================
    // --------------------------------------------------------------------
    // DIALOGO DI CONFERMA: FINE PARTITA E SALVATAGGIO AUTOMATICO
    // --------------------------------------------------------------------
    if (showEndMatchDialog) {
        AlertDialog(
            onDismissRequest = {
                // Se l'utente tocca fuori dal popup, consideriamolo come un "Annulla"
                showEndMatchDialog = false
                viewModel.startTimer() // 🕒 FIX: Facciamo ripartire il tempo!
            },
            icon = {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp),
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.titolo_conferma_fine), // 🌍 I18N
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.msg_conferma_fine), // 🌍 I18N
                    textAlign = TextAlign.Justify,
                )
            },
            confirmButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // TASTO DI SINISTRA: ANNULLA E RIPRENDI
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            showEndMatchDialog = false
                            // 🕒 FIX: L'utente ha cambiato idea. La partita continua, il tempo riparte!
                            viewModel.startTimer()
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        AutoResizedText(text = stringResource(R.string.btn_annulla), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }

                    // TASTO DI DESTRA: CONCLUDI E SALVA
                    Button(
                        onClick = {
                            // IL MOMENTO DELLA VERITÀ: Tentiamo di chiudere il lucchetto!
                            if (viewModel.lockNavigation()) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                showEndMatchDialog = false
                                viewModel.pauseTimer()

                                // 💾 LA LEZIONE: SALVATAGGIO AUTOMATICO (AUTO-SAVE)
                                // Salviamo silenziosamente e istantaneamente i dati.
                                viewModel.saveCurrentMatch()

                                onNavigateToResults()
                            }
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        AutoResizedText(
                            text = stringResource(R.string.btn_concludi), // 🌍 I18N
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        )
    }

    // --------------------------------------------------------------------
    // DIALOGO SALVA-VITA: USCITA ACCIDENTALE
    // --------------------------------------------------------------------
    if (showExitWarning) {
        AlertDialog(
            // 🧠 FIX UI: Sistemata la lambda onDismissRequest.
            // Se l'utente clicca fuori dal popup, resettiamo correttamente lo stato.
            onDismissRequest = { showExitWarning = false },

            // L'icona in alto al centro cattura l'attenzione e contestualizza l'azione.
            icon = {
                Icon(
                    // ExitToApp è l'icona standard Material per l'abbandono di una schermata o app.
                    // Usiamo AutoMirrored per garantire il corretto orientamento in lingue RTL (Right-to-Left).
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = stringResource(R.string.desc_uscita_icon), // 🌍 I18N: Descrizione per non vedenti
                    // Essendo un'azione potenzialmente distruttiva, applichiamo il colore di errore.
                    tint = MaterialTheme.colorScheme.error,
                    // Ingrandiamo l'icona per darle maggiore peso visivo, come fatto nei dialoghi precedenti.
                    modifier = Modifier.size(36.dp),
                )
            },
            title = {
                AutoResizedText(
                    text = stringResource(R.string.titolo_conferma_uscita), // 🌍 I18N
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.msg_conferma_uscita), // 🌍 I18N
                    textAlign = TextAlign.Justify,// l'oggetto TextAlign con Justify ci permette di giustificare il testo
                )
            },
            // Replicando l'architettura del popup precedente, creiamo coerenza per l'utente.
            // Imparerà che due bottoni larghi colorati in un certo modo significano sempre la stessa cosa.
            confirmButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            showExitWarning = false
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        AutoResizedText(stringResource(R.string.btn_annulla), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold) // 🌍 I18N: Riutilizzo chiave
                    }

                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            showExitWarning = false
                            // onNavigateHome è una lambda passata dal livello superiore dell'app.
                            // Serve per istruire il "NavHost" a distruggere questa schermata e mostrare la Home.
                            onNavigateHome()
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) {
                        AutoResizedText(
                            text = stringResource(R.string.btn_conferma_uscita), // 🌍 I18N
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        )
    }

    // ====================================================================
    // POPUP UNIFICATO DEL DADO E TIMER IN MUTUA ESCLUSIONE (if / else if)
    // ====================================================================
    // Oltre al blocco sui click simultanei, l'uso di `else if` impedisce fisicamente
    // al motore di composizione di montare insieme la finestra del Dado e quella del Timer.
    if (showDiceDialog || showDiceSettingsDialog) {
        DiceDialog(
            result = diceResult,
            diceSides = viewModel.diceSides,
            rollCount = diceRollCount,
            initialScreen = if (showDiceSettingsDialog) DiceScreen.SETTINGS else DiceScreen.ROLL,
            onRollAgain = {
                diceResult = (1..viewModel.diceSides).random()
                diceRollCount++
            },
            onSidesChanged = { newSides ->
                viewModel.diceSides = newSides
            },
            onDismiss = {
                showDiceDialog = false
                showDiceSettingsDialog = false
            }
        )
    } else if (showTimerDialog) {
        // ---> POPUP DEL TIMER <---
        // Viene invocato dal file TimerDialog.kt che abbiamo creato a parte
        TimerSettingsDialog(
            // 1. Passagli la memoria salvata
            initialRawInput = savedTimerMemory,

            // 2. Quando l'utente digita, salva il nuovo numero nella cassaforte
            onInputChanged = { nuovoValore ->
                savedTimerMemory = nuovoValore
            },

            onDismiss = {
                showTimerDialog = false
            },

            // 🧠 CONDIVISIONE DELLO STATO (Single Source of Truth):
            // Passiamo esplicitamente l'istanza condivisa di MatchViewModel. In questo modo
            // i preset del timer modificati nel dialogo aggiornano la memoria dell'app
            // e vengono inclusi immediatamente nell'esportazione del file di backup JSON.
            viewModel = viewModel
        )
    }

    // POPUP TUTORIAL: SPIEGAZIONE DELLE MECCANICHE NASCOSTE DELL'APP
    if (showInfoDialog) {
        AppInfoDialog(
            config = AppInfoPresets.featureInfo(),
            onDismissRequest = {
                showInfoDialog = false
            }
        )
    }

    // Dialogo modale per la visualizzazione della cronologia punteggi e annulla ultima mossa
    if (showScoreHistoryDialog) {
        ScoreHistoryDialog(
            viewModel = viewModel,
            onDismissRequest = {
                showScoreHistoryDialog = false
            }
        )
    }

    // 🧠 DIALOGO SCADENZA TEMPO LIMITE PARTITA (MatchDurationExpiredDialog)
    if (viewModel.showDurationExpiredDialog) {
        MatchDurationExpiredDialog(
            onAddMinutes = { minutes ->
                viewModel.addMaxDurationMinutes(minutes)
            },
            onContinue = {
                viewModel.continueMatchBeyondDuration()
            },
            onEndMatch = {
                // Blocchiamo la navigazione PRIMA di eseguire la chiusura per evitare
                // che un doppio tocco rapido invochi due volte endMatchFromDurationExpired().
                if (viewModel.lockNavigation()) {
                    viewModel.endMatchFromDurationExpired()
                    viewModel.saveCurrentMatch()
                    onNavigateToResults()
                }
            }
        )
    }
}