package com.n380.scorecounter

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.n380.scorecounter.notifications.TimerAlarmStore
import com.n380.scorecounter.notifications.TimerNotificationConstants
import com.n380.scorecounter.notifications.TimerNotificationManager
import com.n380.scorecounter.notifications.TimerSoundController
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

val Context.dataStore by preferencesDataStore(name = "score_counter_prefs")

class MainActivity : ComponentActivity() {

    companion object {
        private const val KEY_ACTION_TOKEN = "key_shortcut_action_token"
    }

    private var shortcutActionState by androidx.compose.runtime.mutableStateOf<String?>(null)
    private var shortcutActionToken by androidx.compose.runtime.mutableIntStateOf(0)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == TimerNotificationConstants.ACTION_OPEN_GAME_TIMER) {
            TimerAlarmStore.setGameExpiredNotifPosted(this, false)
        }
        shortcutActionState = intent.action
        if (intent.action != null) {
            shortcutActionToken += 1
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_ACTION_TOKEN, shortcutActionToken)
    }

    override fun onStart() {
        super.onStart()
        TimerAlarmStore.setAppInForeground(this, true)
        TimerNotificationManager.cancelAllOngoing(this)
    }

    override fun onStop() {
        super.onStop()
        TimerAlarmStore.setAppInForeground(this, false)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        shortcutActionToken = savedInstanceState?.getInt(KEY_ACTION_TOKEN, 0) ?: 0
        if (savedInstanceState == null && intent?.action != null) {
            if (intent.action == TimerNotificationConstants.ACTION_OPEN_GAME_TIMER) {
                TimerAlarmStore.setGameExpiredNotifPosted(this, false)
            }
            shortcutActionState = intent.action
            shortcutActionToken += 1
        }
        setContent {
            val matchViewModel: MatchViewModel = viewModel()

            val isDarkTheme = when (matchViewModel.appTheme) {
                1 -> true
                2 -> false
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }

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
                    Box(
                        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
                    ) {
                        AppBackground(style = matchViewModel.backgroundStyle)
                        val navController = rememberNavController()
                        val currentBackStackEntry by navController.currentBackStackEntryAsState()
                        val currentRoute = currentBackStackEntry?.destination?.route

                        androidx.compose.runtime.LaunchedEffect(matchViewModel.keepScreenOnMode, currentRoute) {
                            val shouldKeepScreenOn = when (matchViewModel.keepScreenOnMode) {
                                1 -> true
                                0 -> currentRoute == "counter"
                                else -> false
                            }

                            if (shouldKeepScreenOn) {
                                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                            } else {
                                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                            }
                        }

                        androidx.compose.runtime.LaunchedEffect(matchViewModel.appOrientation) {
                            requestedOrientation = when (matchViewModel.appOrientation) {
                                1 -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                2 -> ActivityInfo.SCREEN_ORIENTATION_USER_PORTRAIT
                                else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                            }
                        }

                        var consumedActionToken by rememberSaveable { androidx.compose.runtime.mutableIntStateOf(0) }
                        var autoFocusSearch by rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
                        var pendingOpenGameTimer by rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
                        var showNewMatchConfirmDialog by rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }

                        if (showNewMatchConfirmDialog) {
                            com.n380.scorecounter.ui.common.ExpressiveConfirmDialog(
                                icon = Icons.Filled.Restore,
                                iconTint = MaterialTheme.colorScheme.primary,
                                title = androidx.compose.ui.res.stringResource(R.string.dialog_new_match_confirm_title),
                                message = androidx.compose.ui.res.stringResource(R.string.dialog_new_match_confirm_message),
                                dismissLabel = androidx.compose.ui.res.stringResource(R.string.dialog_new_match_discard_and_create),
                                confirmLabel = androidx.compose.ui.res.stringResource(R.string.dialog_new_match_resume),
                                dismissContentColor = MaterialTheme.colorScheme.error,
                                dismissBorderColor = MaterialTheme.colorScheme.error,
                                confirmContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                confirmContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                onDismissRequest = { showNewMatchConfirmDialog = false },
                                onDismissClick = {
                                    showNewMatchConfirmDialog = false
                                    matchViewModel.clearMatch()
                                    navController.navigate("create") {
                                        launchSingleTop = true
                                        popUpTo("home") { inclusive = false }
                                    }
                                },
                                onConfirmClick = {
                                    showNewMatchConfirmDialog = false
                                    if (matchViewModel.players.isNotEmpty()) {
                                        navController.navigate("counter") {
                                            launchSingleTop = true
                                            popUpTo("home") { inclusive = false }
                                        }
                                    } else if (matchViewModel.showResumeMatchDialog) {
                                        matchViewModel.resumeBackupMatch()
                                        navController.navigate("counter") {
                                            launchSingleTop = true
                                            popUpTo("home") { inclusive = false }
                                        }
                                    }
                                }
                            )
                        }

                        // Unico punto centralizzato (token-based) per tutte le action di widget, shortcut e notifiche.
                        // Rimosso il vecchio LaunchedEffect duplicato (`widgetNavigated`) che non consumava l'intent
                        // e rischiava conflitti tra cold start, onNewIntent e rotazioni di schermo.
                        androidx.compose.runtime.LaunchedEffect(shortcutActionState, shortcutActionToken) {
                            val action = shortcutActionState
                            val token = shortcutActionToken
                            if (action != null && token != consumedActionToken) {
                                when (action) {
                                    "ACTION_NEW_MATCH", "com.n380.scorecounter.ACTION_NEW_MATCH" -> {
                                        // Se esiste già una partita attiva in RAM o un backup da riprendere,
                                        // chiediamo conferma esplicita prima di distruggere i progressi.
                                        if (matchViewModel.players.isNotEmpty() || matchViewModel.showResumeMatchDialog) {
                                            showNewMatchConfirmDialog = true
                                        } else {
                                            matchViewModel.clearMatch()
                                            navController.navigate("create") {
                                                launchSingleTop = true
                                                popUpTo("home") { inclusive = false }
                                            }
                                        }
                                    }
                                    "com.n380.scorecounter.ACTION_SEARCH_HISTORY" -> {
                                        autoFocusSearch = true
                                        navController.navigate("home") {
                                            popUpTo("home") { inclusive = true }
                                        }
                                    }
                                    "com.n380.scorecounter.ACTION_GLOBAL_STATS" -> {
                                        navController.navigate("stats") {
                                            popUpTo("home") { inclusive = false }
                                        }
                                    }
                                    TimerNotificationConstants.ACTION_OPEN_ACTIVE_MATCH -> {
                                        if (matchViewModel.players.isNotEmpty() && currentRoute != "counter") {
                                            navController.navigate("counter") {
                                                popUpTo("home") { inclusive = false }
                                            }
                                        }
                                    }
                                    TimerNotificationConstants.ACTION_END_MATCH_FROM_NOTIFICATION -> {
                                        // Riutilizza la chiusura standard di scadenza tempo limite partita
                                        matchViewModel.endMatchFromDurationExpired()
                                        if (matchViewModel.players.isNotEmpty() && matchViewModel.lockNavigation()) {
                                            matchViewModel.saveCurrentMatch()
                                            navController.navigate("results") {
                                                popUpTo("home") { inclusive = false }
                                            }
                                        }
                                    }
                                    TimerNotificationConstants.ACTION_OPEN_GAME_TIMER -> {
                                        TimerAlarmStore.setGameExpiredNotifPosted(this@MainActivity, false)
                                        TimerNotificationManager.cancelOngoingGame(this@MainActivity)
                                        TimerNotificationManager.cancelExpiredGame(this@MainActivity)
                                        if (matchViewModel.players.isNotEmpty()) {
                                            pendingOpenGameTimer = true
                                            if (currentRoute != "counter") {
                                                navController.navigate("counter") {
                                                    popUpTo("home") { inclusive = false }
                                                }
                                            }
                                        } else {
                                            TimerSoundController.stopAlarm(this@MainActivity)
                                            TimerAlarmStore.clearGameTimer(this@MainActivity)
                                        }
                                    }
                                }
                                consumedActionToken = token
                                intent?.action = null
                                shortcutActionState = null
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = "home",
                            enterTransition = {
                                slideInHorizontally(
                                    initialOffsetX = { fullWidth -> fullWidth },
                                    animationSpec = tween(300, easing = FastOutSlowInEasing)
                                ) + fadeIn(animationSpec = tween(300))
                            },
                            exitTransition = {
                                slideOutHorizontally(
                                    targetOffsetX = { fullWidth -> -fullWidth / 3 },
                                    animationSpec = tween(300, easing = FastOutSlowInEasing)
                                ) + fadeOut(animationSpec = tween(300))
                            },
                            popEnterTransition = {
                                slideInHorizontally(
                                    initialOffsetX = { fullWidth -> -fullWidth / 3 },
                                    animationSpec = tween(300, easing = FastOutSlowInEasing)
                                ) + fadeIn(animationSpec = tween(300))
                            },
                            popExitTransition = {
                                slideOutHorizontally(
                                    targetOffsetX = { fullWidth -> fullWidth },
                                    animationSpec = tween(300, easing = FastOutSlowInEasing)
                                ) + fadeOut(animationSpec = tween(300))
                            }
                        ) {
                            composable("home") {
                                // Helper DRY anti-doppio-click per le transizioni principali dalla Home:
                                // impedisce tocchi simultanei su due voci o duplicazioni nello stack.
                                var lastNavTime by remember { mutableLongStateOf(0L) }
                                val navigateOnce: (String) -> Unit = { route ->
                                    val now = android.os.SystemClock.elapsedRealtime()
                                    if (now - lastNavTime > 400L) {
                                        lastNavTime = now
                                        navController.navigate(route) {
                                            launchSingleTop = true
                                        }
                                    }
                                }
                                HomeScreen(
                                    viewModel = matchViewModel,
                                    // clearMatch() viene già eseguito da HomeScreen prima del callback
                                    onNavigateToCreate = { navigateOnce("create") },
                                    onNavigateToCounter = { navigateOnce("counter") },
                                    onNavigateToStats = { navigateOnce("stats") },
                                    onNavigateToSettings = { navigateOnce("settings") },
                                    onNavigateToDonation = { navigateOnce("donation") },
                                    onNavigateToAbout = { navigateOnce("about") },
                                    onNavigateToBackup = { navigateOnce("backup") },
                                    autoFocusSearch = autoFocusSearch,
                                    onSearchAutoFocusConsumed = { autoFocusSearch = false }
                                )
                            }

                            composable("create") {
                                CreateMatchScreen(
                                    viewModel = matchViewModel,
                                    onNavigateToCounter = {
                                        // Guardia difensiva finale: non naviga mai al contatore se la lista
                                        // giocatori si è svuotata nello stesso frame del tap su "Inizia sfida".
                                        if (matchViewModel.players.isNotEmpty()) {
                                            navController.navigate("counter") {
                                                launchSingleTop = true
                                            }
                                        }
                                    }
                                )
                            }

                            composable("counter") {
                                CounterScreen(
                                    viewModel = matchViewModel,
                                    openGameTimerRequest = pendingOpenGameTimer,
                                    onOpenGameTimerHandled = { pendingOpenGameTimer = false },
                                    onNavigateToResults = {
                                        navController.navigate("results") {
                                            launchSingleTop = true
                                            popUpTo("home") { inclusive = false }
                                        }
                                    },
                                    onNavigateHome = {
                                        matchViewModel.clearMatch()
                                        navController.popBackStack("home", inclusive = false)
                                    }
                                )
                            }

                            composable("results") {
                                ResultsScreen(
                                    viewModel = matchViewModel,
                                    onNavigateHome = {
                                        matchViewModel.clearMatch()
                                        navController.popBackStack("home", inclusive = false)
                                    },
                                    onNavigateToCounter = {
                                        matchViewModel.startRematch()
                                        navController.navigate("counter") {
                                            launchSingleTop = true
                                            popUpTo("home") { inclusive = false }
                                        }
                                    }
                                )
                                BackHandler {
                                    matchViewModel.clearMatch()
                                    navController.popBackStack("home", inclusive = false)
                                }
                            }

                            composable("stats") {
                                GlobalStatsScreen(
                                    viewModel = matchViewModel,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }

                            composable("settings") {
                                SettingsScreen(
                                    viewModel = matchViewModel,
                                    onNavigateBack = { navController.popBackStack() },
                                    onNavigateToBackgroundSettings = {
                                        navController.navigate("background_settings") {
                                            launchSingleTop = true
                                        }
                                    }
                                )
                            }

                            composable("background_settings") {
                                BackgroundSettingsScreen(
                                    viewModel = matchViewModel,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }

                            composable("donation") {
                                DonationScreen(
                                    viewModel = matchViewModel,
                                    onNavigateBack = { navController.popBackStack() },
                                    onNavigateToSupporters = {
                                        navController.navigate("supporters") {
                                            launchSingleTop = true
                                        }
                                    }
                                )
                            }

                            composable("about") {
                                AboutAppScreen(
                                    viewModel = matchViewModel,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }

                            composable("supporters") {
                                SupportersScreen(
                                    viewModel = matchViewModel,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }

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