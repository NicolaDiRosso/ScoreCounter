package com.n380.scorecounter.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import com.n380.scorecounter.R
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import android.content.res.Configuration
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.n380.scorecounter.model.MatchRecord
import com.n380.scorecounter.model.getWinnerNames
import com.n380.scorecounter.ui.common.AutoResizedText
import com.n380.scorecounter.ui.settings.BackupRestoreDialog
import com.n380.scorecounter.ui.common.FilledActionPill
import com.n380.scorecounter.ui.common.SlideUpAnimatedVisibility
import com.n380.scorecounter.ui.results.MatchAnalysisOverlay
import com.n380.scorecounter.viewmodel.MatchViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: MatchViewModel,
    // I parametri di tipo "() -> Unit" sono funzioni di callback (Lambda).
    // Invece di passare un dato, passiamo un'azione. Quando l'utente preme un tasto qui,
    // eseguiamo questa funzione per delegare la navigazione al file MainActivity che gestisce le rotte.
    onNavigateToCreate: () -> Unit,
    onNavigateToCounter: () -> Unit,
    onNavigateToStats: () -> Unit,
    onNavigateToSettings: () -> Unit = {},
    autoFocusSearch: Boolean = false,
    onSearchAutoFocusConsumed: () -> Unit = {}
) {
    // --------------------------------------------------------------------
    // COMPOSITION LOCALS E COROUTINES
    // --------------------------------------------------------------------
    // 🧠 GESTIONE AUTO-FOCUS BARRA DI RICERCA DA SHORTCUT ("Cerca nello storico"):
    // Il FocusRequester viene condiviso sia nel layout Portrait che Landscape per consentire
    // alla scorciatoia da launcher di attivare il cursore ed alzare la tastiera virtuale.
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(autoFocusSearch) {
        if (autoFocusSearch) {
            // Breve attesa per consentire il completamento della transizione di ingresso della schermata
            kotlinx.coroutines.delay(350)
            focusRequester.requestFocus()
            onSearchAutoFocusConsumed()
        }
    }
    // CompositionLocal è un meccanismo di Compose per passare dati impliciti attraverso l'albero della UI
    // senza doverli passare manualmente in ogni singola funzione come parametro.
    val haptic = LocalHapticFeedback.current // Fornisce l'accesso al motore di vibrazione hardware.
    val context =
        LocalContext.current // Il contesto Android base, necessario per lanciare Intent (es. condivisione).

    // SnackbarHostState gestisce la coda dei messaggi a comparsa (Snackbar).
    // remember fa sì che l'oggetto non venga ricreato a ogni ricomposizione della UI.
    val snackbarHostState = remember { SnackbarHostState() }

    // rememberCoroutineScope apre un canale sicuro per lanciare processi asincroni (background)
    // legati al ciclo di vita di questa schermata. Se la schermata muore, i processi si fermano.
    val coroutineScope = rememberCoroutineScope()

    // PROPRIETÀ: Formattatore per l'ora (HH:mm -> es. 14:30)
    // Utilizziamo la Classe SimpleDateFormat
    val timeFormatter = remember {
        SimpleDateFormat("HH:mm", Locale.getDefault())
    }

    // --------------------------------------------------------------------
    // GESTIONE DELLO STATO (STATE MANAGEMENT)
    // --------------------------------------------------------------------
    // mutableIntStateOf crea una variabile "osservabile". Quando il suo valore cambia,
    // Compose ricalcola (ricompone) automaticamente solo le parti di UI che la stanno leggendo.
    // rememberSaveable fa in modo che il dato sopravviva non solo alle ricomposizioni,
    // ma anche ai cambi di configurazione del sistema (come la rotazione del display).
    var expandedMatchIndex by rememberSaveable { mutableIntStateOf(-1) }


    // Stato per la visibilità del dialogo "Informazioni App"
    var showAboutDialog by rememberSaveable { mutableStateOf(false) }

    // Stato per la visibilità del dialogo "Backup e Ripristino Dati"
    var showBackupDialog by rememberSaveable { mutableStateOf(false) }

    // Stato per l'apertura del Menu a Tendina "Altre Opzioni"
    var showTopMenu by remember { mutableStateOf(false) }

    // GESTIONE DI STATO (UI State):
    // Variabile booleana che governa l'iniezione nel grafo grafico del dialogo "Supporta il progetto".
    // Utilizziamo 'rememberSaveable' (non un semplice 'remember') affinché il booleano venga
    // salvato nel 'Bundle' di sistema. Se l'utente ruota lo schermo mentre sta leggendo
    // il tuo messaggio, il sistema operativo non distruggerà e chiuderà il popup inavvertitamente.
    var showDonationDialog by rememberSaveable { mutableStateOf(false) }

    // Valutazione reattiva: Se l'indice è valido (>= 0), recuperiamo i dati della partita dal ViewModel.
    val expandedMatch =
        if (expandedMatchIndex >= 0) viewModel.history.getOrNull(expandedMatchIndex) else null

    // Variabile di cache (Memoria Fantasma). Usa solo 'remember' perché deve sopravvivere solo
    // per pochi millisecondi durante l'animazione di uscita, non serve salvarla nel disco.
    var lastMatch by remember { mutableStateOf<MatchRecord?>(null) }

    // --------------------------------------------------------------------
    // STATO CONDIVISO DI RICERCA E FILTRI RAPIDI (PERSISTENTE ALLA ROTAZIONE)
    // --------------------------------------------------------------------
    // Dichiarando sia `searchQuery` sia i filtri a questo livello superiore con `rememberSaveable`,
    // il testo digitato e i filtri selezionati restano intatti quando si ruota il telefono
    // tra Portrait e Landscape.
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterOnlyNotes by rememberSaveable { mutableStateOf(false) }
    var filterHighestScoreWins by rememberSaveable { mutableStateOf(false) }
    var filterLowestScoreWins by rememberSaveable { mutableStateOf(false) }
    var filterTiesOnly by rememberSaveable { mutableStateOf(false) }
    var isFilterPanelOpen by rememberSaveable { mutableStateOf(false) }

    // Conteggio dei filtri rapidi attualmente attivi (usato per il badge sull'icona filtro)
    val activeFilterCount = listOf(
        filterOnlyNotes,
        filterHighestScoreWins,
        filterLowestScoreWins,
        filterTiesOnly
    ).count { it }
    val hasActiveFilters = activeFilterCount > 0

    // Sincronizzazione: ogni volta che expandedMatch riceve una partita, aggiorniamo la cache.
    if (expandedMatch != null) {
        lastMatch = expandedMatch
    }

    // ====================================================================
    // Animazione Anti-Crash (Lifecycle Observer)
    // ====================================================================
    val lifecycleOwner = LocalLifecycleOwner.current
    var showNewMatchButton by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                // Quando la schermata torna in primo piano, INNESCA L'ANIMAZIONE
                showNewMatchButton = true
            } else if (event == Lifecycle.Event.ON_PAUSE) {
                // Quando l'utente va via (es. entra nella partita), NASCONDI il bottone
                // così sarà pronto per essere ri-animato al suo ritorno.
                showNewMatchButton = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // --------------------------------------------------------------------
    // INTERCETTAZIONE EVENTI DI SISTEMA (PREDICTIVE BACK DISPATCHER)
    // --------------------------------------------------------------------
    // 🧠 SPIEGAZIONE DIDATTICA:
    // BackHandler si collega all'OnBackInvokedDispatcher di sistema (API 34+).
    // Quando la card dettagli della partita è espansa (expandedMatch != null), `enabled = true` indica al sistema
    // che la gesture indietro deve chiudere solo il dettaglio espanso anziché uscire dall'applicazione.
    // Se la card non è espansa (`enabled = false`), BackHandler si disattiva e cede il controllo al sistema operativo.
    BackHandler(enabled = expandedMatch != null) {
        // Riportando l'indice a -1, inneschiamo una reazione a catena: expandedMatch diventa null,
        // e AnimatedVisibility in fondo al file lancia l'animazione di uscita.
        expandedMatchIndex = -1
    }

    // --------------------------------------------------------------------
    // DIALOGO MODALE: RIPRISTINO PARTITA IN SOSPESO
    // --------------------------------------------------------------------
    if (viewModel.showResumeMatchDialog) {
        AlertDialog(
            // Assegnando una lambda vuota { } a onDismissRequest, stiamo intenzionalmente
            // bloccando la chiusura del popup tramite tocco esterno o tasto indietro.
            // Questo forza l'utente a prendere una decisione esplicita (Riprendi o Cancella).
            onDismissRequest = { },

            // L'inserimento dell'icona sposta automaticamente il layout del dialogo
            // secondo le specifiche Material 3, centrando icona e titolo per dare enfasi.
            icon = {
                Icon(
                    imageVector = Icons.Filled.Restore, // Oppure .PauseCircle o .SportsEsports
                    contentDescription = stringResource(R.string.desc_ripristina_salvataggio), // Descrizione accessibilità per l'icona di ripristino
                    // Essendo un'opportunità per l'utente (non un'azione distruttiva),
                    // usiamo il colore primario dell'app e non quello di errore.
                    tint = MaterialTheme.colorScheme.primary,
                    // L'uso di Modifier.size permette di alterare il bounding box (la scatola invisibile) dell'icona.
                    // Passando a 36.dp (o 48.dp se la vuoi gigantesca), aumentiamo l'ingombro visivo del 50%.
                    // Essendo un'immagine vettoriale (imageVector), si ingrandirà senza sgranare o perdere qualità.
                    modifier = Modifier.size(36.dp)

                )
            },

            title = {
                AutoResizedText(
                    text = stringResource(R.string.titolo_partita_in_sospeso), // Titolo del dialogo partita pendente
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(stringResource(R.string.msg_riprendi_partita)) // Messaggio che chiede se riprendere la partita
            },

            // Per uniformare il Design System dell'app, bypassiamo l'allineamento
            // a destra predefinito di Material 3 raggruppando le azioni nel confirmButton.
            confirmButton = {
                Row(
                    // fillMaxWidth() forza il contenitore a occupare tutta la larghezza disponibile.
                    modifier = Modifier.fillMaxWidth(),
                    // spacedBy(12.dp) garantisce una separazione esatta e immutabile di 12 pixel
                    // tra i due pulsanti, creando un "respiro" visivo coerente.
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    // AZIONE SECONDARIA / DISTRUTTIVA
                    // Utilizziamo un OutlinedButton per indicare che questa è l'opzione
                    // secondaria. Dal momento che l'azione comporta la perdita dei dati (cancellazione
                    // del backup), applichiamo la semantica 'Error' al contenuto e al bordo.
                    OutlinedButton(
                        onClick = {
                            // Invocazione della logica di business: purga il database dal salvataggio temporaneo
                            viewModel.clearBackup()
                            // Modifica dello stato osservato per smontare (nascondere) l'AlertDialog
                            viewModel.showResumeMatchDialog = false
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        },
                        modifier = Modifier
                            // Il weight(1f) su entrambi i pulsanti istruisce l'engine di rendering
                            // a dividere equamente lo spazio orizzontale rimanente (50/50).
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(20.dp),
                        // Sovrascrittura mirata dei colori del bottone delineato per indicare pericolo
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        // Applichiamo un bordo spesso 1 pixel usando lo stesso colore di errore
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.error
                        )
                    ) {
                        AutoResizedText(
                            text = stringResource(R.string.btn_cancella),
                            fontWeight = FontWeight.Bold,
                        ) // Testo pulsante per cancellare il backup
                    }

                    // AZIONE PRIMARIA / COSTRUTTIVA
                    // Il pulsante Filled rappresenta l'azione suggerita o principale (Happy Path).
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            // Invocazione della logica di business: carica i dati dal DB al ViewModel
                            viewModel.resumeBackupMatch()
                            // Callback di navigazione passata dal livello superiore per cambiare schermata
                            onNavigateToCounter()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        AutoResizedText(
                            text = stringResource(R.string.btn_riprendi), // Testo pulsante per riprendere la partita
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        )
    }

    // --------------------------------------------------------------------
    // DIALOGO MODALE: INFORMAZIONI APP (ABOUT)
    // --------------------------------------------------------------------
    // Essendo stato estratto in un file dedicato (HomeDialogComponents.kt),
    // qui applichiamo il principio dello "State Hoisting": passiamo solo la lambda di spegnimento.
    if (showAboutDialog) {
        AboutAppDialog(onDismiss = { showAboutDialog = false })
    }

    // --------------------------------------------------------------------
    // DIALOGO MODALE: MESSAGGIO DEL PROGRAMMATORE (DONAZIONI E SUPPORTO)
    // --------------------------------------------------------------------
    if (showDonationDialog) {
        DonationDialog(onDismiss = { showDonationDialog = false })
    }

    // --------------------------------------------------------------------
    // DIALOGO MODALE: BACKUP E RIPRISTINO DATI
    // --------------------------------------------------------------------
    if (showBackupDialog) {
        BackupRestoreDialog(
            viewModel = viewModel,
            onDismiss = { showBackupDialog = false },
            onImportSuccess = { successMessage ->
                showBackupDialog = false // 🧠 CHIUDE TUTTI I POPUP DEL BACKUP
                coroutineScope.launch {
                    // 🧠 MOSTRA IL BANNER (SNACKBAR) SULLA HOME CON IL MESSAGGIO DI CONFERMA
                    snackbarHostState.showSnackbar(successMessage)
                }
            }
        )
    }

    // --------------------------------------------------------------------
    // RILEVAMENTO ORIENTAMENTO SCHERMO (RESPONSIVE ROUTING)
    // --------------------------------------------------------------------
    // LocalConfiguration.current ci permette di leggere in tempo reale se il telefono è ruotato in Landscape.
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    if (isLandscape) {
        // ====================================================================
        // ORIENTAMENTO ORIZZONTALE (LANDSCAPE) -> DELEGATO A HomeScreenLandscape.kt
        // ====================================================================
        HomeScreenLandscape(
            viewModel = viewModel,
            onNavigateToCreate = onNavigateToCreate,
            onNavigateToStats = onNavigateToStats,
            onNavigateToSettings = onNavigateToSettings,
            onShowDonationDialog = { showDonationDialog = true },
            onShowAboutDialog = { showAboutDialog = true },
            onShowBackupDialog = { showBackupDialog = true },
            expandedMatchIndex = expandedMatchIndex,
            onExpandedMatchIndexChange = { expandedMatchIndex = it },
            timeFormatter = timeFormatter,
            haptic = haptic,
            context = context,
            coroutineScope = coroutineScope,
            snackbarHostState = snackbarHostState,
            showNewMatchButton = showNewMatchButton,
            focusRequester = focusRequester,
            searchQuery = searchQuery,
            onSearchQueryChange = { searchQuery = it },
            activeFilterCount = activeFilterCount,
            hasActiveFilters = hasActiveFilters,
            isFilterPanelOpen = isFilterPanelOpen,
            onToggleFilterPanel = { isFilterPanelOpen = !isFilterPanelOpen },
            filterOnlyNotes = filterOnlyNotes,
            onFilterOnlyNotesChange = { filterOnlyNotes = it },
            filterHighestScoreWins = filterHighestScoreWins,
            onFilterHighestScoreWinsChange = { selected ->
                filterHighestScoreWins = selected
                if (selected) filterLowestScoreWins = false
            },
            filterLowestScoreWins = filterLowestScoreWins,
            onFilterLowestScoreWinsChange = { selected ->
                filterLowestScoreWins = selected
                if (selected) filterHighestScoreWins = false
            },
            filterTiesOnly = filterTiesOnly,
            onFilterTiesOnlyChange = { filterTiesOnly = it },
            onResetFilters = {
                filterOnlyNotes = false
                filterHighestScoreWins = false
                filterLowestScoreWins = false
                filterTiesOnly = false
            }
        )
    } else {
        // --------------------------------------------------------------------
        // SCAFFOLD: L'ARCHITETTURA BASE E GLI "SLOT" MATERIAL (ORIENTAMENTO VERTICALE)
        // --------------------------------------------------------------------
        // Lo Scaffold non è un semplice contenitore, ma uno schema pre-fabbricato da Google.
        // Possiede degli "Slot" (buchi) specifici per posizionare gli elementi (TopBar, BottomBar, FAB).
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },


            // ====================================================================
            // NUOVO DOCK INFERIORE (Ancorato ai bordi dello schermo)
            // ====================================================================
            bottomBar = {
                // ---> LEZIONE: SURFACE ANCORATA (Senza margini esterni) <---
                // Abbiamo rimosso il 'modifier = Modifier.padding(...)' dalla Surface.
                // Senza margini esterni, la Surface si espande automaticamente fino a toccare
                // i bordi fisici laterali e il bordo inferiore dello schermo del telefono.
                Surface(
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.95f),
                    // ---> FIX GEOMETRICO: ARROTONDAMENTO PARZIALE <---
                    // Usiamo topStart e topEnd a 24.dp per creare la curva morbida solo in alto.
                    // Non specificando bottomStart e bottomEnd, essi rimangono a 0.dp (angoli retti),
                    // permettendo al dock di "incollarsi" perfettamente alla base dello schermo.
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            // ---> LEZIONE: PROTEZIONE DI SISTEMA <---
                            .navigationBarsPadding() //"spinge" in alto il contenuto interno solo di quel
                            // tanto che basta per non finire sotto la riga orizzontale bianca di Android.
                            //.navigationBarsPadding()
                            // ---> FIX ALTEZZA: PADDING INTERNO <---
                            // Qui decidiamo quanto il bottone è distante dai bordi del dock (la Surface).
                            // Usando 'horizontal = 16.dp' teniamo il bottone allineato con le card sopra.
                            // Usando 'vertical = 16.dp' riduciamo lo spazio vuoto sotto e sopra il bottone,
                            // evitando che risulti "troppo rialzato" rispetto alla base dello schermo.
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                    ) {

                        // -------------------------------------------
                        // IL GARAGE FISSO
                        // -------------------------------------------
                        // Definizione di un Box ad altezza invariabile (72dp) per stabilizzare il layout.
                        // La rimozione del padding orizzontale in questo livello assicura che il pulsante
                        // occupi l'intera larghezza consentita dal contenitore padre (Column),
                        // garantendo simmetria geometrica con la schermata CreateMatchScreen.
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp), // Altezza bloccata per prevenire oscillazioni del tavolo soprastante
                            contentAlignment = Alignment.TopCenter // Posizionamento del contenuto al vertice centrale
                        ) {
                            // ====================================================================
                            // IL BOTTONE ANIMATO (Ora usa il componente globale DRY)
                            // ====================================================================
                            // Invochiamo il nostro guscio riutilizzabile. Tutta la logica di scorrimento,
                            // tempistiche e trasparenze è nascosta e sicura nel file AnimationComponents.kt
                            SlideUpAnimatedVisibility(
                                visible = showNewMatchButton
                            ) {
                                // Questo è il "content" che viene iniettato nello slot!
                                Button(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        // Facciamo comunque la pulizia di sicurezza
                                        viewModel.clearMatch()
                                        onNavigateToCreate()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(72.dp),
                                    shape = RoundedCornerShape(24.dp),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        modifier = Modifier.padding(end = 8.dp).size(28.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.btn_nuova_sfida), // Testo del pulsante flottante per una nuova sfida
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding -> // <-- L'innerPadding contiene le misure degli ingombri di sistema (orologio, barra di navigazione in basso e il nostro FAB)

            // --------------------------------------------------------------------
            // IL CONTENITORE PRINCIPALE E IL CONCETTO DI "EDGE-TO-EDGE"
            // --------------------------------------------------------------------
            // LEZIONE CRITICA: Abbiamo rimosso '.padding(innerPadding)' da questo Column.
            // Se lo avessimo lasciato, il Column si sarebbe fermato PRIMA del FAB, creando un vuoto.
            // Togliendolo, diciamo al Column di ignorare gli ingombri e di espandersi al 100%
            // dello schermo, "infilandosi" fisicamente anche sotto il FAB e la status bar.
            Column(modifier = Modifier.fillMaxSize()) {

                // INTESTAZIONE (Titolo e Bottone Statistiche)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        // Poiché il genitore (Column) ora ignora gli ingombri, dobbiamo dire manualmente
                        // all'intestazione di non finire "sotto" l'orologio e la batteria del telefono.
                        // calculateTopPadding() recupera i pixel esatti della barra di sistema superiore.
                        .padding(
                            top = innerPadding.calculateTopPadding() + 16.dp,
                            start = 16.dp,
                            end = 16.dp,
                            bottom = 24.dp
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // -------------------------------------------------
                    // IL MODIFICATORE WEIGHT E IL CONTROLLO SPAZIALE
                    // -------------------------------------------------
                    // In una 'Row', gli elementi senza 'weight' prendono tutto lo spazio di cui hanno bisogno.
                    // Se il titolo è troppo lungo, rischierebbe di finire "sotto" le icone a destra.
                    //
                    // LA SOLUZIONE:
                    // 1. Modifier.weight(1f): Obbliga il titolo a occupare SOLO lo spazio che avanza
                    //    dopo che le icone a destra si sono posizionate. Crea un confine invalicabile.
                    // 2. padding(end = 16.dp): Garantisce una "zona di rispetto" tra la fine del testo
                    //    e l'inizio della prima icona (il cuore), evitando che si tocchino.
                    // 3. AutoResizedText: Avendo ora un confine preciso (il weight), il componente
                    //    può calcolare quanto deve rimpicciolire il font per far stare tutto in una riga.
                    // ====================================================================
                    AutoResizedText(
                        text = stringResource(R.string.titolo_storico_sfide),//Titolo principale della schermata Home
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    )

                    // UX: Raggruppiamo i pulsanti in alto a destra in una sotto-riga (Row)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {

                        // ==========================================================
                        // 1. PULSANTE STATISTICHE GLOBALI (Azione Primaria Bordo Pista)
                        // ==========================================================
                        // 🧠 STRATEGIA UX CHIAVE: Le Statistiche Globali sono una funzionalità core di gioco
                        // (non una semplice opzione di sistema) che l'utente consulta di frequente per i record.
                        // Di conseguenza, la lasciamo IN EVIDENZA fuori dal menu come pulsante d'accesso rapido diretto!
                        val isTablet = LocalConfiguration.current.smallestScreenWidthDp >= 600
                        val menuWidthModifier = if (isTablet) Modifier.widthIn(
                            min = 340.dp,
                            max = 400.dp
                        ) else Modifier.widthIn(min = 220.dp, max = 280.dp)
                        val menuItemTextStyle =
                            if (isTablet) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium
                        val menuItemFontWeight =
                            if (isTablet) FontWeight.Bold else FontWeight.SemiBold
                        val menuItemIconSize = if (isTablet) 28.dp else 22.dp
                        val pillIconSize = if (isTablet) 36.dp else 30.dp

                        if (viewModel.history.isNotEmpty()) {
                            FilledActionPill(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onNavigateToStats()
                                },
                                containerColor = MaterialTheme.colorScheme.primary
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.BarChart,
                                    contentDescription = stringResource(R.string.desc_statistiche_globali),
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(pillIconSize)
                                )
                            }
                        }

                        // ==========================================================
                        // 2. MENU A TENDINA "ALTRE OPZIONI" (DropdownMenu Material 3 Adattivo)
                        // ==========================================================
                        // 🧠 REATTIVITÀ DINAMICA SCHERMO (Tablet vs Smartphone):
                        // smallestScreenWidthDp >= 600 identifica i Tablet.
                        // Su Tablet la larghezza del menu passa a 340-400dp, il font passa a titleMedium
                        // e le icone salgono a 28dp per un'armonia visiva perfetta su schermi grandi.
                        Box {
                            FilledActionPill(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    showTopMenu = !showTopMenu
                                },
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MoreVert,
                                    contentDescription = stringResource(R.string.desc_menu_opzioni),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(if (isTablet) 32.dp else 28.dp)
                                )
                            }

                            // DROPDOWN MENU MATERIAL 3 DINAMICO
                            DropdownMenu(
                                expanded = showTopMenu,
                                onDismissRequest = { showTopMenu = false },
                                modifier = Modifier
                                    .then(menuWidthModifier)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .border(
                                        BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                        ),
                                        shape = RoundedCornerShape(16.dp)
                                    ),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                // POSIZIONE 1: IMPOSTAZIONI E PREFERENZE (Nuova voce principale in cima alle opzioni)
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(R.string.titolo_impostazioni),
                                            fontWeight = menuItemFontWeight,
                                            style = menuItemTextStyle
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Settings,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(menuItemIconSize)
                                        )
                                    },
                                    modifier = if (isTablet) Modifier.padding(vertical = 4.dp) else Modifier,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        showTopMenu = false
                                        onNavigateToSettings()
                                    }
                                )

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(
                                        alpha = 0.4f
                                    )
                                )

                                // POSIZIONE 2: BACKUP E RIPRISTINO DATI (Utility critica salvataggi)
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(R.string.titolo_backup_dialog),
                                            fontWeight = menuItemFontWeight,
                                            style = menuItemTextStyle
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Storage,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(menuItemIconSize)
                                        )
                                    },
                                    modifier = if (isTablet) Modifier.padding(vertical = 4.dp) else Modifier,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        showTopMenu = false
                                        showBackupDialog = true
                                    }
                                )

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(
                                        alpha = 0.4f
                                    )
                                )

                                // POSIZIONE 3: SOSTIENI SCORECOUNTER (Supporto sviluppatore)
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(R.string.titolo_donazione),
                                            fontWeight = menuItemFontWeight,
                                            style = menuItemTextStyle
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Favorite,
                                            contentDescription = null,
                                            tint = Color(0xFFE91E63),
                                            modifier = Modifier.size(menuItemIconSize)
                                        )
                                    },
                                    modifier = if (isTablet) Modifier.padding(vertical = 4.dp) else Modifier,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        showTopMenu = false
                                        showDonationDialog = true
                                    }
                                )

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(
                                        alpha = 0.4f
                                    )
                                )

                                // POSIZIONE 4: INFORMAZIONI APP (Guida & Feedback)
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(R.string.app_name),
                                            fontWeight = menuItemFontWeight,
                                            style = menuItemTextStyle
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Help,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(menuItemIconSize)
                                        )
                                    },
                                    modifier = if (isTablet) Modifier.padding(vertical = 4.dp) else Modifier,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        showTopMenu = false
                                        showAboutDialog = true
                                    }
                                )
                            }
                        }
                    }
                }

                // ====================================================================
                // ---> IL TAVOLO DELLO STORICO (Scatola Grigia Contenitiva) <---
                // ====================================================================
                // Usiamo weight(1f) per dire alla Card: "Espanditi prendendo tutto lo spazio verticale vuoto"
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 16.dp) // Allinea il tavolo all'intestazione in alto
                        // 🧠 FIX GEOMETRICO (L'illusione ottica svelata):
                        // Prima il tavolo scivolava DIETRO il dock inferiore. Aggiungendo 'innerPadding.calculateBottomPadding()'
                        // "appoggiamo" il fondo del tavolo esattamente sopra il dock, mantenendo 16.dp di respiro,
                        // e svelando i bordi inferiori stondati.
                        .padding(bottom = innerPadding.calculateBottomPadding() + 16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(24.dp) // Stondatura Material 3 massiccia
                ) {
                    // ISTANZIAMO IL FOCUS MANAGER
                    // Estrae il gestore globale del focus (che sa chi ha il cursore lampeggiante in questo momento)
                    val focusManager = LocalFocusManager.current

                    // --------------------------------------------------------------------
                    // LOGICA DI FILTRAGGIO E MEMOIZATION (CACHE) CON LOGICA AND COMBINATA
                    // --------------------------------------------------------------------
                    // `remember` ricalcola la lista filtrata solo al variare del testo digitato,
                    // dello stato dei filtri attivi o delle partite presenti in ViewModel.
                    // 🧠 FIX COMPOSE: Usiamo `viewModel.history.toList()` come chiave per `remember`
                    // in modo che qualsiasi caricamento da DataStore o aggiornamento alla lista reattiva
                    // (SnapshotStateList) faccia ricalcolare correttamente `filteredHistory`.
                    val filteredHistory = remember(
                        searchQuery,
                        filterOnlyNotes,
                        filterHighestScoreWins,
                        filterLowestScoreWins,
                        filterTiesOnly,
                        viewModel.history.toList()
                    ) {
                        val trimmedQuery = searchQuery.trim()
                        viewModel.history.filter { match ->
                            // 1. Ricerca testuale su Titolo sfida, Nomi Giocatori e Contenuto della Nota
                            val textMatches = if (trimmedQuery.isEmpty()) {
                                true
                            } else {
                                match.title.contains(trimmedQuery, ignoreCase = true) ||
                                        match.allPlayers.any { it.name.contains(trimmedQuery, ignoreCase = true) } ||
                                        (!match.note.isNullOrBlank() && match.note.contains(trimmedQuery, ignoreCase = true))
                            }

                            // 2. Filtro: Solo partite con nota salvata
                            val matchesNotesFilter = !filterOnlyNotes || !match.note.isNullOrBlank()

                            // 3. Filtro: Criterio vittoria Punteggio massimo / minimo (mutuamente escludenti)
                            val matchesCriterionFilter = when {
                                filterHighestScoreWins -> !match.isLowestScoreWins
                                filterLowestScoreWins -> match.isLowestScoreWins
                                else -> true
                            }

                            // 4. Filtro: Solo partite terminate in pareggio (Ex-aequo)
                            val matchesTiesFilter = !filterTiesOnly || (match.getWinnerNames().size > 1)

                            // Combinazione logica AND: la partita viene mostrata solo se rispetta tutti i criteri attivi
                            textMatches && matchesNotesFilter && matchesCriterionFilter && matchesTiesFilter
                        }
                    }

                    // Struttura verticale per impilare la barra di ricerca sopra la lista scorrevole.
                    // Questa Column incorpora l'INTERCETTAZIONE DEI TOCCHI A VUOTO SULLA COLUMN PADRE
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            // pointerInput crea un recettore di eventi tattili su tutta l'area di questa colonna.
                            // detectTapGestures ascolta i tap: se l'utente tocca uno spazio vuoto (non una card),
                            // innesca 'focusManager.clearFocus()', spegnendo il cursore e abbassando la tastiera.
                            // N.B: Questo non bloccherà i click sulle singole partite, perché Compose è intelligente
                            // e dà la precedenza ai click sui "figli" prima che ai "padri".
                            .pointerInput(Unit) {
                                detectTapGestures(onTap = {
                                    focusManager.clearFocus()
                                })
                            }
                    ) {

                        // --------------------------------------------------------------------
                        // COMPONENTE UI: BARRA DI RICERCA ESTRATTA IN MatchHistoryCardComponents.kt
                        // --------------------------------------------------------------------
                        // Appare solo se il database non è totalmente vuoto
                        if (viewModel.history.isNotEmpty()) {
                            HistorySearchBar(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                focusManager = focusManager,
                                haptic = haptic,
                                compact = false,
                                activeFilterCount = activeFilterCount,
                                hasActiveFilters = hasActiveFilters,
                                isFilterPanelOpen = isFilterPanelOpen,
                                onToggleFilterPanel = { isFilterPanelOpen = !isFilterPanelOpen },
                                focusRequester = focusRequester,
                                modifier = Modifier.padding(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 16.dp,
                                    bottom = 4.dp
                                )
                            )

                            // 🧠 VASSOIO TONALE DEI FILTRI RAPIDI (PORTRAIT - GRIGLIA SIMMETRICA 2x2):
                            // Espande con animazione fluida un pannello integrato coerente con lo stile delle card,
                            // mostrando tutti e 4 i filtri subito leggibili e attivabili senza scorrimento orizzontale.
                            HistoryFilterChipsRow(
                                isVisible = isFilterPanelOpen,
                                filterOnlyNotes = filterOnlyNotes,
                                onFilterOnlyNotesChange = { filterOnlyNotes = it },
                                filterHighestScoreWins = filterHighestScoreWins,
                                onFilterHighestScoreWinsChange = { selected ->
                                    filterHighestScoreWins = selected
                                    if (selected) filterLowestScoreWins = false
                                },
                                filterLowestScoreWins = filterLowestScoreWins,
                                onFilterLowestScoreWinsChange = { selected ->
                                    filterLowestScoreWins = selected
                                    if (selected) filterHighestScoreWins = false
                                },
                                filterTiesOnly = filterTiesOnly,
                                onFilterTiesOnlyChange = { filterTiesOnly = it },
                                hasActiveFilters = hasActiveFilters,
                                onResetFilters = {
                                    filterOnlyNotes = false
                                    filterHighestScoreWins = false
                                    filterLowestScoreWins = false
                                    filterTiesOnly = false
                                },
                                haptic = haptic,
                                compact = false
                            )
                        }

                        // --------------------------------------------------------------------
                        // GESTIONE DEGLI EMPTY STATE (STATI VUOTI) E RENDERING DELLA LISTA
                        // --------------------------------------------------------------------
                        if (viewModel.history.isEmpty()) {
                            // CASO 1: EMPTY STATE ASSOLUTO (Database Totalmente Vuoto)
                            HistoryEmptyState(isSearchEmpty = false, compact = false)
                        } else if (filteredHistory.isEmpty()) {
                            // CASO 2: EMPTY STATE RELATIVO (Nessun Risultato per Filtri o Ricerca)
                            HistoryEmptyState(
                                isSearchEmpty = true,
                                compact = false,
                                hasActiveFilters = hasActiveFilters,
                                onResetFiltersAndSearch = {
                                    searchQuery = ""
                                    filterOnlyNotes = false
                                    filterHighestScoreWins = false
                                    filterLowestScoreWins = false
                                    filterTiesOnly = false
                                }
                            )
                        } else {
                            // ====================================================================
                            // CASO 3: RENDERING DELLA LISTA (Dati Presenti e/o Filtrati)
                            // ====================================================================
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(
                                    top = 8.dp, // Ridotto rispetto a prima perché c'è già la barra di ricerca sopra
                                    start = 12.dp,
                                    end = 12.dp,
                                    bottom = 16.dp
                                )
                            ) {
                                // Iteriamo su 'filteredHistory' delegando la card al componente unificato
                                // (in cui l'icona interna di espansione fullscreen di ScoreChart è disattivata per prevenire duplicazioni visive)
                                items(filteredHistory) { record ->
                                    MatchHistoryCard(
                                        record = record,
                                        timeFormatter = timeFormatter,
                                        haptic = haptic,
                                        context = context,
                                        coroutineScope = coroutineScope,
                                        snackbarHostState = snackbarHostState,
                                        onOpenFullChart = {
                                            expandedMatchIndex = viewModel.history.indexOf(record)
                                        },
                                        onDeleteMatch = {
                                            val removedIndex = viewModel.history.indexOf(record)
                                            viewModel.deleteMatch(record)
                                            removedIndex
                                        },
                                        onRestoreMatch = { index, restoredRecord ->
                                            viewModel.restoreMatch(index, restoredRecord)
                                        },
                                        compact = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ============================================================================
        // LAYER MODALE: OVERLAY DEL GRAFICO DETTAGLIATO (ESTRATTO)
        // ============================================================================
        // LEZIONE Z-INDEX: In Jetpack Compose, l'ordine in cui scrivi il codice determina
        // l'ordine in cui gli elementi vengono impilati l'uno sull'altro (Asse Z).
        // --------------------------------------------------------------------
        // COMPONENTE: AnimatedVisibility (Gestore delle Transizioni di Stato)
        // --------------------------------------------------------------------
        // Questo Composable osserva un booleano e gestisce l'aggiunta/rimozione del contenuto
        // dal grafo della UI. A differenza di un 'if' standard, mantiene il componente
        // in memoria durante tutta la durata dell'animazione di uscita (ExitTransition).
        AnimatedVisibility(
            // TRIGGER DI STATO: Valuta la nullabilità dell'oggetto.
            // Se 'expandedMatch' contiene un'istanza, 'visible' diventa true.
            // Compose attiva una "Recomposition" e innesca la 'EnterTransition'.
            visible = expandedMatch != null,

            // --------------------------------------------------------------------
            // FASE DI ENTRATA (EnterTransition)
            // --------------------------------------------------------------------
            // Combiniamo due trasformazioni distinte tramite l'operatore '+'.
            enter = fadeIn(
                // Tween (Interpolazione Temporale): Definisce una durata fissa di 200ms.
                animationSpec = tween(200)
            ) + slideInVertically(
                // OFFSET INIZIALE: Determina la coordinata Y di partenza.
                // 'it' rappresenta l'altezza totale (in pixel) del contenuto dell'overlay.
                // Dividendo per 10, il componente non parte dal fondo dello schermo,
                // ma "slitta" verso l'alto solo per l'ultimo 10% della sua altezza,
                // creando un effetto di comparsa più elegante e meno invasivo.
                initialOffsetY = { it / 10 },

                // EASING (Curva di Velocità): FastOutSlowInEasing.
                // Utilizza una curva di Bezier cubica (0.4, 0.0, 0.2, 1.0).
                // L'animazione parte velocemente e decelera verso la fine,
                // simulando il comportamento fisico di un oggetto che si ferma.
                animationSpec = tween(200, easing = FastOutSlowInEasing)
            ),

            // --------------------------------------------------------------------
            // FASE DI USCITA (ExitTransition)
            // --------------------------------------------------------------------
            exit = fadeOut(
                // Aumentiamo la durata a 200ms per rendere la sparizione meno brusca.
                animationSpec = tween(200)
            ) + slideOutVertically(
                // TARGET OFFSET: Punto di arrivo della coordinata Y durante l'uscita.
                // Muove il componente verso il basso del 10% della sua altezza prima di rimuoverlo.
                targetOffsetY = { it / 10 },

                // EASING: FastOutLinearInEasing.
                // Parte velocemente e mantiene un'accelerazione costante fino alla scomparsa.
                // Ideale per componenti che lasciano lo schermo, poiché suggerisce
                // che l'oggetto stia acquisendo slancio per uscire dal campo visivo.
                animationSpec = tween(200, easing = FastOutLinearInEasing)
            )
        ) {
            lastMatch?.let { match ->
                // Invochiamo il nostro file esterno, passandogli i dati e
                // dicendogli cosa fare quando l'utente preme il tasto "Chiudi" o salva una nota.
                MatchAnalysisOverlay(
                    match = match,
                    hideMatchAwards = viewModel.hideMatchAwards,
                    backgroundStyle = viewModel.backgroundStyle,
                    onSaveNote = { newNote ->
                        viewModel.updateMatchNote(match.timestamp, newNote)
                    },
                    onClose = {
                        expandedMatchIndex =
                            -1 // 🧠 STATE: Cambiando l'indice a -1, la Home nasconde l'overlay.
                    }
                )
            }
        }
    }
}