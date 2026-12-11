package com.n380.scorecounter.ui.creatematch

import android.content.res.Configuration
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.ui.zIndex
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonAddAlt1
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.n380.scorecounter.R
import com.n380.scorecounter.model.FavoritePlayer
import com.n380.scorecounter.model.Player
import com.n380.scorecounter.ui.common.AnimatedParticipantTable
import com.n380.scorecounter.ui.common.AutoResizedText
import com.n380.scorecounter.ui.common.TonalActionPill
import com.n380.scorecounter.viewmodel.MatchViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
- ====================================================================
- SCHERMATA CREAZIONE SFIDA (Smartphone Portrait, Tablet Portrait & Routing Landscape)
- ====================================================================
- Definizione dei parametri iniziali (titolo, obiettivo, criterio vittoria) e gestione dei partecipanti.
- 🧠 COERENZA ARCHITETTURALE CON IL RESTO DELL'APP:
- - Preserva il grande contenitore esterno ("tavolo contenitivo" in `surfaceVariant`
-   con angoli a `24.dp`) che raccoglie i 3 macro-blocchi, mantenendo l'identità visiva delle altre
-   schermate di ScoreCounter ma con padding ottimizzato (`10.dp`) per non comprimere i contenuti.
- - Layout adattivo Tablet Portrait (`screenWidthDp >= 600`): affianca in una griglia 2 colonne
-   "Regole del gioco" e "Gestione partecipanti" lasciando il "Tavolo partecipanti" a tutta larghezza.
- ====================================================================
 */
@Composable
fun CreateMatchScreen(
    viewModel: MatchViewModel, // Riferimento al ViewModel per la gestione persistente dello stato
    onNavigateToCounter: () -> Unit // Funzione di callback per la navigazione alla schermata successiva
) {
    // VARIABILI DI STATO LOCALI: GESTIONE GIOCATORI MANUALE
    var newPlayerName by remember { mutableStateOf("") }

    // Memorizzazione temporanea del giocatore selezionato per la modifica tramite l'icona matita
    var playerToEdit by remember { mutableStateOf<Player?>(null) }

    // Traccia l'ultimo giocatore spostato per dargli priorità visiva (zIndex) durante lo scambio
    var lastMovedPlayerName by remember { mutableStateOf<String?>(null) }

    // STATI PER LA GESTIONE DEI GIOCATORI RAPIDI (PREFERITI) E PRESET
    var showFavoritesDialog by remember { mutableStateOf(false) }
    var showGamePresetDialog by rememberSaveable { mutableStateOf(false) }
    var favToEdit by remember { mutableStateOf<FavoritePlayer?>(null) }

    // Stato per la visualizzazione del dialogo informativo della nuova sfida
    var showInfoDialog by rememberSaveable { mutableStateOf(false) }

    // LOGICA DI VALIDAZIONE PER L'AVVIO DELLA SFIDA
    val canStart = viewModel.matchTitle.isNotBlank() && viewModel.players.isNotEmpty()
    var showError by remember { mutableStateOf(false) }

    // BLOCCO ANTI-CRASH (State Lock) per prevenire Race Conditions durante la navigazione
    var isNavigating by remember { mutableStateOf(false) }

    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    // ==========================================================
    // 🧠 FIX UX: GESTIONE DELLO SCORRIMENTO E ANIMAZIONE
    // ==========================================================
    val scrollState = rememberScrollState()

    // Osserva la grandezza della lista giocatori: al primo giocatore aggiunto scorre verso il tavolo
    LaunchedEffect(viewModel.players.size) {
        if (viewModel.players.size == 1) {
            delay(100)
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    // ESTRAZIONE STRINGHE PRE-ONCLICK (Regola Composable Context)
    val errTitoloGiocatori = stringResource(R.string.err_titolo_e_giocatori)
    val errSoloTitolo = stringResource(R.string.err_solo_titolo)
    val errSoloGiocatori = stringResource(R.string.err_solo_giocatori)
    val msgPresetAzzerato = stringResource(R.string.msg_preset_azzerato)

    // --------------------------------------------------------------------
    // RILEVAMENTO ORIENTAMENTO E CLASSE DISPOSITIVO (Smartphone vs Tablet)
    // --------------------------------------------------------------------
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isTabletPortrait = !isLandscape && configuration.screenWidthDp >= 600

    if (isLandscape) {
        // ====================================================================
        // ORIENTAMENTO ORIZZONTALE (LANDSCAPE) -> DELEGATO A CreateMatchScreenLandscape.kt
        // ====================================================================
        CreateMatchScreenLandscape(
            viewModel = viewModel,
            newPlayerName = newPlayerName,
            onNewPlayerNameChange = { newPlayerName = it },
            playerToEdit = playerToEdit,
            onPlayerToEditChange = { playerToEdit = it },
            showError = showError,
            onShowErrorChange = { showError = it },
            canStart = canStart,
            isNavigating = isNavigating,
            onIsNavigatingChange = { isNavigating = it },
            onShowFavoritesDialog = { showFavoritesDialog = true },
            onShowGamePresetDialog = { showGamePresetDialog = true },
            onNavigateToCounter = onNavigateToCounter,
            onShowInfoDialogChange = { showInfoDialog = it },
            haptic = haptic,
            focusManager = focusManager,
            keyboardController = keyboardController,
            snackbarHostState = snackbarHostState,
            coroutineScope = coroutineScope
        )
    } else {
        // ====================================================================
        // ORIENTAMENTO VERTICALE (PORTRAIT SMARTPHONE & TABLET)
        // ====================================================================
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent, // Supporto per la visualizzazione del pattern grafico sottostante
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                StartMatchBottomDock(
                    canStart = canStart,
                    onStartClick = {
                        // 1. CONTROLLO LUCCHETTO
                        if (isNavigating) return@StartMatchBottomDock

                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)

                        // 2. LETTURA STATO ATTUALE
                        val isTitleValid = viewModel.matchTitle.isNotBlank()
                        val arePlayersPresent = viewModel.players.isNotEmpty()

                        // 3. DECISIONE (Bivio Logico)
                        if (isTitleValid && arePlayersPresent) {
                            viewModel.addTitleToHistory(viewModel.matchTitle)
                            isNavigating = true
                            onNavigateToCounter()
                        } else {
                            showError = true

                            val errorMessage = when {
                                !isTitleValid && !arePlayersPresent -> errTitoloGiocatori
                                !isTitleValid -> errSoloTitolo
                                else -> errSoloGiocatori
                            }

                            // 🧠 ANIMAZIONE DI SCORRIMENTO FLUIDO CON RALLENTAMENTO FINALE (Easing)
                            if (!isTitleValid) {
                                coroutineScope.launch {
                                    scrollState.animateScrollTo(
                                        value = 0,
                                        animationSpec = tween(
                                            durationMillis = 600,
                                            easing = FastOutSlowInEasing
                                        )
                                    )
                                }
                            }

                            coroutineScope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar(
                                    message = errorMessage,
                                    duration = SnackbarDuration.Short
                                )
                            }
                        }
                    }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        // Su Tablet Portrait limitiamo la larghezza massima per proporzioni ottimali
                        .widthIn(max = if (isTabletPortrait) 920.dp else 600.dp)
                        .fillMaxSize()
                        .padding(horizontal = if (isTabletPortrait) 24.dp else 16.dp)
                ) {
                    // 1. INTESTAZIONE SUPERIORE FISSA (Titolo + Pulsante Info tonale)
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.titolo_nuova_sfida),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        FilledTonalIconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                showInfoDialog = true
                            },
                            modifier = Modifier.size(42.dp),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = stringResource(R.string.desc_info_icon),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // 2. IL GRANDE TAVOLO CONTENITIVO (Contenitore esterno perfettamente identico a HomeScreen)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(bottom = 12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        // AREA SCORREVOLE INTERNA DEI 3 MACRO-BLOCCHI
                        val presetHeaderPill: @Composable () -> Unit = {
                            TonalActionPill(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    showGamePresetDialog = true
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BookmarkBorder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(15.dp)
                                )
                                AutoResizedText(
                                    text = stringResource(R.string.btn_preset_sfida),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(scrollState)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (isTabletPortrait) {
                                // ============================================================
                                // 🧠 LAYOUT TABLET PORTRAIT: Griglia 2 Colonne per Configurazione
                                // ============================================================
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // SEZIONE 1: REGOLE DEL GIOCO
                                    MatchSectionCard(
                                        title = stringResource(R.string.titolo_regole_gioco),
                                        icon = Icons.AutoMirrored.Filled.MenuBook,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                        trailingHeaderContent = presetHeaderPill
                                    ) {
                                        GameRulesSectionContent(
                                            viewModel = viewModel,
                                            showError = showError,
                                            onClearError = { showError = false },
                                            haptic = haptic,
                                            focusManager = focusManager,
                                            keyboardController = keyboardController
                                        )
                                    }

                                    // SEZIONE 2: GESTIONE PARTECIPANTI
                                    MatchSectionCard(
                                        title = stringResource(R.string.titolo_gestione_partecipanti),
                                        icon = Icons.Filled.PersonAddAlt1,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    ) {
                                        ParticipantsInputSectionContent(
                                            viewModel = viewModel,
                                            newPlayerName = newPlayerName,
                                            onNewPlayerNameChange = { newPlayerName = it },
                                            onShowFavoritesDialog = { showFavoritesDialog = true },
                                            haptic = haptic,
                                            focusManager = focusManager
                                        )
                                    }
                                }
                            } else {
                                // ============================================================
                                // LAYOUT SMARTPHONE PORTRAIT: Colonna singola pulita e ariosa
                                // ============================================================
                                // SEZIONE 1: REGOLE DEL GIOCO
                                MatchSectionCard(
                                    title = stringResource(R.string.titolo_regole_gioco),
                                    icon = Icons.AutoMirrored.Filled.MenuBook,
                                    modifier = Modifier.fillMaxWidth(),
                                    trailingHeaderContent = presetHeaderPill
                                ) {
                                    GameRulesSectionContent(
                                        viewModel = viewModel,
                                        showError = showError,
                                        onClearError = { showError = false },
                                        haptic = haptic,
                                        focusManager = focusManager,
                                        keyboardController = keyboardController
                                    )
                                }

                                // SEZIONE 2: GESTIONE PARTECIPANTI
                                MatchSectionCard(
                                    title = stringResource(R.string.titolo_gestione_partecipanti),
                                    icon = Icons.Filled.PersonAddAlt1,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    ParticipantsInputSectionContent(
                                        viewModel = viewModel,
                                        newPlayerName = newPlayerName,
                                        onNewPlayerNameChange = { newPlayerName = it },
                                        onShowFavoritesDialog = { showFavoritesDialog = true },
                                        haptic = haptic,
                                        focusManager = focusManager
                                    )
                                }
                            }

                            // SEZIONE 3: TAVOLO PARTECIPANTI (Elenco attivo con AnimatedParticipantTable per animare anche la prima card)
                            MatchSectionCard(
                                title = stringResource(R.string.titolo_tavolo_partecipanti),
                                icon = Icons.Filled.Groups,
                                modifier = Modifier.fillMaxWidth(),
                                trailingHeaderContent = {
                                    ParticipantsCounterBadge(count = viewModel.players.size)
                                }
                            ) {
                                // Gestisce animazioni di ingresso ("respiro"), uscita fluida e cambio stato vuoto (inclusa la prima card)
                                AnimatedParticipantTable(
                                    items = viewModel.players,
                                    keySelector = { player -> player.name },
                                    scrollable = false,
                                    modifier = Modifier.fillMaxWidth(),
                                    emptyContent = {
                                        EmptyTablePlaceholder(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(116.dp)
                                        )
                                    }
                                ) { player, index, totalCount, isExiting, itemModifier ->
                                    val isPriorityMover = lastMovedPlayerName == player.name
                                    TablePlayerRowItem(
                                        player = player,
                                        index = index,
                                        totalCount = totalCount,
                                        // Disabilita i pulsanti della card mentre sta completando l'animazione di uscita
                                        isNavigating = isNavigating || isExiting,
                                        viewModel = viewModel,
                                        onEditPlayer = { playerToEdit = it },
                                        snackbarHostState = snackbarHostState,
                                        coroutineScope = coroutineScope,
                                        onPlayerMoved = { movedName ->
                                            lastMovedPlayerName = movedName
                                        },
                                        modifier = itemModifier
                                            .zIndex(if (isPriorityMover) 1f else 0f)
                                            .animateColumnItemPlacement(
                                                isPriorityMover = isPriorityMover
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ====================================================================
    // MODALE UNIFICATO: MODIFICA GIOCATORE AL TAVOLO
    // ====================================================================
    playerToEdit?.let { player ->
        EditPlayerDialog(
            dialogTitle = stringResource(R.string.titolo_modifica_giocatore),
            colorSectionLabel = stringResource(R.string.label_nuovo_colore),
            initialName = player.name,
            initialColor = player.color,
            savedCustomColor = viewModel.savedCustomColor,
            allowNoColor = false,
            onDismiss = { playerToEdit = null },
            onSave = { newName, newColor, isFromHsl ->
                player.name = newName
                if (newColor != null) {
                    viewModel.updatePlayerColor(player, newColor)
                    if (isFromHsl) {
                        viewModel.saveCustomColor(newColor)
                    }
                }
                playerToEdit = null
            }
        )
    }

    // ====================================================================
    // DIALOG: GESTIONE GIOCATORI RAPIDI (PREFERITI)
    // ====================================================================
    if (showFavoritesDialog) {
        ManageFavoritesDialog(
            viewModel = viewModel,
            onEditFavorite = { favToEdit = it },
            onDismiss = { showFavoritesDialog = false }
        )
    }

    // ====================================================================
    // MODALE UNIFICATO: MODIFICA GIOCATORE RAPIDO (PREFERITO)
    // ====================================================================
    favToEdit?.let { favPlayer ->
        EditPlayerDialog(
            dialogTitle = stringResource(R.string.titolo_modifica_giocatore_rapido),
            colorSectionLabel = stringResource(R.string.label_colore_preferito),
            initialName = favPlayer.name,
            initialColor = favPlayer.color,
            savedCustomColor = viewModel.savedCustomColor,
            allowNoColor = true,
            isNameDuplicate = { candidateName ->
                viewModel.favoritePlayers.any {
                    !it.name.equals(favPlayer.name, ignoreCase = true) &&
                            it.name.equals(candidateName, ignoreCase = true)
                }
            },
            onDismiss = { favToEdit = null },
            onSave = { newName, newColor, isFromHsl ->
                viewModel.editFavorite(favPlayer.name, newName, newColor)
                if (newColor != null && isFromHsl) {
                    viewModel.saveCustomColor(newColor)
                }
                favToEdit = null
            }
        )
    }

    // 🧠 POPUP GUIDA NUOVA SFIDA: Dialogo informativo adattivo
    if (showInfoDialog) {
        CreateMatchInfoDialog(onDismissRequest = { showInfoDialog = false })
    }

    // ====================================================================
    // DIALOG: GESTIONE PRESET DI GIOCO PERSONALIZZATI
    // ====================================================================
    if (showGamePresetDialog) {
        GamePresetDialog(
            viewModel = viewModel,
            onDismiss = { showGamePresetDialog = false },
            onPresetReset = {
                showError = false
                coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = msgPresetAzzerato,
                        duration = SnackbarDuration.Short
                    )
                }
            }
        )
    }
}