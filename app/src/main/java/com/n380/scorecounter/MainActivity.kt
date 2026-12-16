package com.n380.scorecounter

// ====================================================================
// 1. AREA IMPORTAZIONI (Solo quelle necessarie per l'avvio!)
// ====================================================================
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.n380.scorecounter.ui.common.AppBackground
import com.n380.scorecounter.ui.settings.BackgroundSettingsScreen
import com.n380.scorecounter.ui.counter.CounterScreen
import com.n380.scorecounter.ui.creatematch.CreateMatchScreen
import com.n380.scorecounter.ui.stats.GlobalStatsScreen
import com.n380.scorecounter.ui.home.AboutAppScreen
import com.n380.scorecounter.ui.home.BackupScreen
import com.n380.scorecounter.ui.home.HomeScreen
import com.n380.scorecounter.ui.home.DonationScreen
import com.n380.scorecounter.ui.home.SupportersScreen
import com.n380.scorecounter.ui.results.ResultsScreen
import com.n380.scorecounter.ui.settings.SettingsScreen
import com.n380.scorecounter.ui.theme.ScoreCounterTheme
import com.n380.scorecounter.viewmodel.MatchViewModel

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

// ====================================================================
// 2. INIZIALIZZAZIONE DEL DATABASE (DataStore) E FUNZIONI DI SUPPORTO
// ====================================================================
// LEZIONE: Questa riga crea un "collegamento" globale alla memoria fisica del telefono.
val Context.dataStore by preferencesDataStore(name = "score_counter_prefs")

// ====================================================================
// 3. MAIN ACTIVITY (Il punto d'ingresso e Vigile Urbano)
// ====================================================================
class MainActivity : ComponentActivity() {

    // 🧠 STATO REATTIVO DELL'ACTION DELL'INTENT:
    // Traccia l'azione dell'Intent sia all'avvio a freddo (Cold Start)
    // sia quando l'app è già aperta in background o primo piano (Warm Start tramite onNewIntent).
    private var shortcutActionState by androidx.compose.runtime.mutableStateOf<String?>(null)

    /**
     * 🧠 GESTIONE WARM START (App già aperta in background o primo piano):
     * Quando l'app è già in esecuzione e l'utente seleziona una scorciatoia dal launcher,
     * Android invoca `onNewIntent` anziché ricreare l'Activity da zero (Cold Start).
     * Aggiorniamo l'intent dell'activity e lo stato reattivo per guidare il NavController.
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        shortcutActionState = intent.action
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        shortcutActionState = intent?.action
        setContent {
            // INIZIALIZZAZIONE STRUMENTI ARCHITETTURALI
            // 🧠 SPIEGAZIONE DIDATTICA:
            // Creiamo 'matchViewModel' prima di 'ScoreCounterTheme' in modo che il tema
            // possa osservare in tempo reale lo stato 'matchViewModel.appTheme'.
            val matchViewModel: MatchViewModel = viewModel()

            // Risoluzione reattiva del tema:
            // - 0 (Sistema): darkTheme = isSystemInDarkTheme() (segue Android)
            // - 1 (Scuro): darkTheme = true (forza Dark con Material You nativo)
            // - 2 (Chiaro): darkTheme = false (forza Light con Material You nativo)
            val isDarkTheme = when (matchViewModel.appTheme) {
                1 -> true
                2 -> false
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }

            // 🧠 SPIEGAZIONE DIDATTICA (Sobrascrittura Reattiva di LocalHapticFeedback):
            // Intercettiamo il provider di feedback aptico nativo di Android (`LocalHapticFeedback.current`).
            // Creiamo un wrapper reattivo che verifica la preferenza dell'utente (`matchViewModel.isHapticFeedbackEnabled`).
            // - Se abilitato (true): delega la vibrazione al servizio di sistema.
            // - Se disabilitato (false): intercetta la chiamata silenziando ogni vibrazione nell'intera app.
            val systemHaptic = androidx.compose.ui.platform.LocalHapticFeedback.current
            val customHaptic = androidx.compose.runtime.remember(systemHaptic, matchViewModel.isHapticFeedbackEnabled) {
                object : androidx.compose.ui.hapticfeedback.HapticFeedback {
                    override fun performHapticFeedback(hapticFeedbackType: androidx.compose.ui.hapticfeedback.HapticFeedbackType) {
                        if (matchViewModel.isHapticFeedbackEnabled) {
                            systemHaptic.performHapticFeedback(hapticFeedbackType)
                        }
                    }
                }
            }

            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalHapticFeedback provides customHaptic
            ) {
                ScoreCounterTheme(darkTheme = isDarkTheme) {

                // ====================================================================
                // ---> Il Livello Base <---
                // ====================================================================
                // In Jetpack Compose, il 'Box' serve a sovrapporre gli elementi l'uno sopra l'altro,
                // come i livelli (layer) di Photoshop. Il primo elemento scritto sta SOTTO, l'ultimo sta SOPRA.
                Box(
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
                ) {

                    // LIVELLO 1 (Lo Sfondo): Dipingiamo il muro con lo stile di sfondo attivo (es. ICONS).
                    AppBackground(style = matchViewModel.backgroundStyle)

                    // INIZIALIZZAZIONE STRUMENTI:
                    // Creiamo il "Vigile Urbano" che sposta l'utente da una stanza all'altra
                    val navController = rememberNavController()

                    // ====================================================================
                    // 🧠 GESTIONE REATTIVA: SCHERMO SEMPRE ATTIVO (FLAG_KEEP_SCREEN_ON)
                    // ====================================================================
                    // LaunchedEffect osserva congiuntamente la modalità scelta nelle Impostazioni
                    // e la schermata attualmente aperta nel NavController:
                    // - Modalità 1 (Sempre attivo): la finestra di Android mantiene il display acceso ovunque nell'app.
                    // - Modalità 0 (Solo in partita): attiva la flag SOLO quando ci troviamo nella rotta "counter".
                    // - Modalità 2 (Disattivato): rimuove sempre la flag, rispettando lo standby del telefono.
                    val currentBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentRoute = currentBackStackEntry?.destination?.route

                    androidx.compose.runtime.LaunchedEffect(matchViewModel.keepScreenOnMode, currentRoute) {
                        val shouldKeepScreenOn = when (matchViewModel.keepScreenOnMode) {
                            1 -> true // Sempre attivo
                            0 -> currentRoute == "counter" // Solo in partita
                            else -> false // Disattivato
                        }

                        if (shouldKeepScreenOn) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        }
                    }

                    // ====================================================================
                    // 🧠 SINCRONIZZAZIONE REATTIVA: BLOCCO ORIENTAMENTO SCHERMO
                    // ====================================================================
                    // LaunchedEffect osserva la proprietà reattiva 'matchViewModel.appOrientation'.
                    // Ogni volta che l'utente seleziona una voce nella schermata Impostazioni:
                    // - Valore 0: Auto -> SCREEN_ORIENTATION_UNSPECIFIED (segue i sensori del telefono e le rotazioni dell'utente).
                    // - Valore 1: Orizzontale -> SCREEN_ORIENTATION_SENSOR_LANDSCAPE (forza la modalità Landscape orizzontale).
                    // - Valore 2: Verticale -> SCREEN_ORIENTATION_USER_PORTRAIT (forza la modalità Portrait verticale).
                    // Essendo eseguito a livello di Activity, il cambio di orientamento si applica
                    // istantaneamente all'intero hardware del display senza ritardi né sfarfallii.
                    androidx.compose.runtime.LaunchedEffect(matchViewModel.appOrientation) {
                        requestedOrientation = when (matchViewModel.appOrientation) {
                            1 -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            2 -> ActivityInfo.SCREEN_ORIENTATION_USER_PORTRAIT
                            else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                        }
                    }

                    // ====================================================================
                    // CONTROLLO DI SICUREZZA PER LA ROTAZIONE DELLO SCHERMO
                    // ====================================================================
                    // In Android, se l'utente gira il telefono di lato, la MainActivity viene
                    // distrutta e ricreata. Usiamo 'rememberSaveable' per creare una variabile
                    // booleana (true/false) che sopravvive alla rotazione. Ci serve per ricordare
                    // se abbiamo gia' eseguito il salto dal widget, evitando che l'app continui
                    // a riaprire la schermata 'create' da sola ogni volta che si gira lo schermo.
                    var widgetNavigated by rememberSaveable {
                        androidx.compose.runtime.mutableStateOf(false)
                    }

                    // ====================================================================
                    // GESTIONE DEL REINDIRIZZAMENTO AUTOMATICO (WIDGET LAUNCH)
                    // ====================================================================
                    // 'LaunchedEffect' e' un componente speciale di Compose che esegue il codice
                    // al suo interno una sola volta quando la schermata viene preparata.
                    androidx.compose.runtime.LaunchedEffect(intent?.action) {
                        // Controlliamo se l'azione dell'intent corrisponde alla parola d'ordine del widget
                        // e ci assicuriamo (tramite la variabile sopra) di non averlo gia' fatto.
                        if (intent?.action == "ACTION_NEW_MATCH" && !widgetNavigated) {
                            // 1. Puliamo la memoria da eventuali partite rimaste in sospeso
                            matchViewModel.clearMatch()
                            // 2. Ordiniamo al navController di fare immediatamente un passo avanti verso la creazione
                            navController.navigate("create")
                            // 3. Segnamo come "fatto" il passaggio, cosi' blocchiamo futuri loop alla rotazione
                            widgetNavigated = true
                        }
                    }

                    // ====================================================================
                    // 🧠 GESTIONE DEL REINDIRIZZAMENTO DA APP SHORTCUTS (STATIC SHORTCUTS)
                    // ====================================================================
                    // Usiamo 'rememberSaveable' per tracciare l'azione già consumata.
                    // Questo previene bug di navigazione ripetuta quando l'utente ruota lo schermo
                    // o quando l'Activity viene ricreata.
                    var consumedAction by rememberSaveable { androidx.compose.runtime.mutableStateOf<String?>(null) }
                    var autoFocusSearch by rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }

                    androidx.compose.runtime.LaunchedEffect(shortcutActionState, consumedAction) {
                        val action = shortcutActionState
                        if (action != null && action != consumedAction) {
                            when (action) {
                                // 1. Nuova Partita (Widget o App Shortcut)
                                "ACTION_NEW_MATCH", "com.n380.scorecounter.ACTION_NEW_MATCH" -> {
                                    matchViewModel.clearMatch()
                                    navController.navigate("create") {
                                        popUpTo("home") { inclusive = false }
                                    }
                                }
                                // 2. Cerca nello storico (App Shortcut)
                                "com.n380.scorecounter.ACTION_SEARCH_HISTORY" -> {
                                    autoFocusSearch = true
                                    navController.navigate("home") {
                                        popUpTo("home") { inclusive = true }
                                    }
                                }
                                // 3. Statistiche Globali (App Shortcut)
                                "com.n380.scorecounter.ACTION_GLOBAL_STATS" -> {
                                    navController.navigate("stats") {
                                        popUpTo("home") { inclusive = false }
                                    }
                                }
                            }
                            consumedAction = action
                            intent?.action = null
                            shortcutActionState = null
                        }
                    }

                    // LIVELLO 2 (Le Stanze): Il NavHost gestisce il grafo di navigazione con animazioni predittive (Predictive Back).
                    // 🧠 INTEGRAZIONE PREDICTIVE BACK GESTURE (ANDROID 14+ / API 34+):
                    // Grazie all'attributo `android:enableOnBackInvokedCallback="true"` nel Manifest e alle transizioni
                    // configurate qui sotto, il NavHost di Jetpack Compose si collega al `OnBackInvokedDispatcher` di sistema.
                    // Quando l'utente esegue lo swipe "Indietro" dal bordo del display:
                    // 1. Android OS cattura e mostra in anteprima la schermata di destinazione sottostante in tempo reale.
                    // 2. La schermata corrente risponde traslando verso destra (popExitTransition) in coordinazione col movimento del dito.
                    // 3. Se il gesto viene rilasciato, la navigazione si completa; se viene annullato, la schermata torna al 100%.
                    NavHost(
                        navController = navController,
                        startDestination = "home",
                        enterTransition = {
                            // Avanzamento verso nuova schermata: scivola da destra a sinistra (+fullWidth -> 0)
                            slideInHorizontally(
                                initialOffsetX = { fullWidth -> fullWidth },
                                animationSpec = tween(300, easing = FastOutSlowInEasing)
                            ) + fadeIn(animationSpec = tween(300))
                        },
                        exitTransition = {
                            // Uscita verso nuova schermata: la schermata attuale scivola a sinistra (0 -> -fullWidth/3)
                            slideOutHorizontally(
                                targetOffsetX = { fullWidth -> -fullWidth / 3 },
                                animationSpec = tween(300, easing = FastOutSlowInEasing)
                            ) + fadeOut(animationSpec = tween(300))
                        },
                        popEnterTransition = {
                            // Predictive Back Rientro: la schermata precedente ricompare da sinistra (-fullWidth/3 -> 0)
                            slideInHorizontally(
                                initialOffsetX = { fullWidth -> -fullWidth / 3 },
                                animationSpec = tween(300, easing = FastOutSlowInEasing)
                            ) + fadeIn(animationSpec = tween(300))
                        },
                        popExitTransition = {
                            // Predictive Back Uscita: la schermata corrente scivola a destra (0 -> +fullWidth) svelando l'anteprima
                            slideOutHorizontally(
                                targetOffsetX = { fullWidth -> fullWidth },
                                animationSpec = tween(300, easing = FastOutSlowInEasing)
                            ) + fadeOut(animationSpec = tween(300))
                        }
                    ) {

                        // ROTTA 1: La Home (Storico)
                        composable("home") {
                            HomeScreen(
                                viewModel = matchViewModel,
                                onNavigateToCreate = {
                                    matchViewModel.clearMatch()
                                    navController.navigate("create")
                                },
                                onNavigateToCounter = { navController.navigate("counter") },
                                onNavigateToStats = { navController.navigate("stats") },
                                onNavigateToSettings = { navController.navigate("settings") },
                                onNavigateToDonation = { navController.navigate("donation") },
                                onNavigateToAbout = { navController.navigate("about") },
                                onNavigateToBackup = { navController.navigate("backup") },
                                autoFocusSearch = autoFocusSearch,
                                onSearchAutoFocusConsumed = { autoFocusSearch = false }
                            )
                        }

                        // ROTTA 2: Creazione Partita
                        composable("create") {
                            CreateMatchScreen(
                                viewModel = matchViewModel,
                                onNavigateToCounter = { navController.navigate("counter") }
                            )
                        }

                        // ROTTA 3: Il Contatore della Partita
                        composable("counter") {
                            CounterScreen(
                                viewModel = matchViewModel,
                                onNavigateToResults = {
                                    // IRREVERSIBILITÀ DELLA NAVIGAZIONE:
                                    // Navighiamo verso i risultati, ma diciamo al NavController di
                                    // distruggere tutte le schermate intermedie fino alla Home.
                                    // In questo modo la gesture "Indietro" salterà il Counter!
                                    navController.navigate("results") {
                                        popUpTo("home") { inclusive = false }
                                    }
                                },
                                onNavigateHome = {
                                    matchViewModel.clearMatch()
                                    navController.popBackStack("home", inclusive = false)
                                }
                            )
                        }

                        // ROTTA 4: I Risultati (Podio Read-Only)
                        composable("results") {
                            ResultsScreen(
                                viewModel = matchViewModel,
                                onNavigateHome = {
                                    // 🧹 PULIZIA MEMORIA
                                    // Dato che la partita è già salvata, quando l'utente lascia
                                    // i risultati per tornare alla Home, ripuliamo il ViewModel
                                    // in modo che sia vergine e pronto per la prossima sfida!
                                    matchViewModel.clearMatch()

                                    navController.popBackStack(
                                        "home",
                                        inclusive = false
                                    )
                                },
                                onNavigateToCounter = {
                                    // 🔄 AVVIO RIVINCITA:
                                    // Mantiene i giocatori e le impostazioni azzerando i punteggi e il cronometro,
                                    // e naviga immediatamente alla schermata del contatore di gioco.
                                    matchViewModel.startRematch()
                                    navController.navigate("counter") {
                                        popUpTo("home") { inclusive = false }
                                    }
                                }
                            )
                            // 🛡️ DATA LOSS PREVENTION (Hardware Back Button / Predictive Back Gesture)
                            // 🧠 INTEGRITA' DATI: Se l'utente nei Risultati esegue la gesture "Indietro" predittiva,
                            // l'evento OnBackInvoked intercetta il completamento del gesto per ripulire la RAM nel
                            // ViewModel prima di rientrare alla schermata Home.
                            BackHandler {
                                matchViewModel.clearMatch()
                                navController.popBackStack("home", inclusive = false)
                            }
                        }

                        // ROTTA 5: Statistiche Globali
                        composable("stats") {
                            GlobalStatsScreen(
                                viewModel = matchViewModel,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        // ROTTA 6: Impostazioni e Preferenze
                        composable("settings") {
                            SettingsScreen(
                                viewModel = matchViewModel,
                                onNavigateBack = { navController.popBackStack() },
                                onNavigateToBackgroundSettings = { navController.navigate("background_settings") }
                            )
                        }

                        // ROTTA 7: Sfondo App (Selezione dello Stile di Sfondo)
                        composable("background_settings") {
                            BackgroundSettingsScreen(
                                viewModel = matchViewModel,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        // ROTTA 8: Schermata Donazioni e Supporto Sostenitori
                        composable("donation") {
                            DonationScreen(
                                viewModel = matchViewModel,
                                onNavigateBack = { navController.popBackStack() },
                                onNavigateToSupporters = { navController.navigate("supporters") }
                            )
                        }

                        // ROTTA 9: Schermata Informazioni App (About)
                        composable("about") {
                            AboutAppScreen(
                                viewModel = matchViewModel,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        // ROTTA 10: Albo Celebrativo dei Sostenitori
                        composable("supporters") {
                            SupportersScreen(
                                viewModel = matchViewModel,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        // ROTTA 11: Schermata Backup e Ripristino Dati
                        composable("backup") {
                            BackupScreen(
                                viewModel = matchViewModel,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
}