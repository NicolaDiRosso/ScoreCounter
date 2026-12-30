package com.n380.scorecounter.ui.creatematch

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonAddAlt1
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.n380.scorecounter.R
import com.n380.scorecounter.model.Player
import com.n380.scorecounter.ui.common.AnimatedParticipantTable
import com.n380.scorecounter.ui.common.AppSnackbarHost
import com.n380.scorecounter.ui.common.AutoResizedText
import com.n380.scorecounter.ui.common.TonalActionPill
import com.n380.scorecounter.viewmodel.MatchViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
- ====================================================================
- SCHERMATA DIDATTICA: CreateMatchScreenLandscape (Master-Detail Landscape)
- ====================================================================
- 🧠 CONCETTI TEORICI CHIAVE DI JETPACK COMPOSE (LAYOUT MASTER-DETAIL LANDSCAPE):
 *
- 1. INTESTAZIONE SUPERIORE UNIFICATA E CONTENITORE ESTERNO COERENTE:
-    La barra "Nuova sfida + Info" resta in cima all'intero schermo così che entrambi i
-    pannelli partano alla stessa quota verticale. A sinistra il contenitore esterno
-    (`surfaceVariant` con angoli `24.dp`) raccoglie "Regole del gioco"
-    e "Gestione partecipanti" mantenendo la stessa gerarchia visiva del Portrait.
 *
- 2. WINDOW INSETS & HARDWARE CUTOUT (displayCutoutPadding):
-    Evita che controlli o testi finiscano sotto la fotocamera frontale / tacca.
- ====================================================================
 */
@Composable
fun CreateMatchScreenLandscape(
    viewModel: MatchViewModel,
    newPlayerName: String,
    onNewPlayerNameChange: (String) -> Unit,
    playerToEdit: Player?,
    onPlayerToEditChange: (Player?) -> Unit,
    showError: Boolean,
    onShowErrorChange: (Boolean) -> Unit,
    canStart: Boolean,
    isNavigating: Boolean,
    onIsNavigatingChange: (Boolean) -> Unit,
    onShowFavoritesDialog: () -> Unit,
    onShowGamePresetDialog: () -> Unit = {},
    onNavigateToCounter: () -> Unit,
    onShowInfoDialogChange: (Boolean) -> Unit,
    haptic: HapticFeedback,
    focusManager: FocusManager,
    keyboardController: SoftwareKeyboardController?,
    snackbarHostState: SnackbarHostState,
    coroutineScope: CoroutineScope,
    modifier: Modifier = Modifier
) {
    // Stringhe di errore pre-estratte dal contesto Composable
    val errTitoloGiocatori = stringResource(R.string.err_titolo_e_giocatori)
    val errSoloTitolo = stringResource(R.string.err_solo_titolo)
    val errSoloGiocatori = stringResource(R.string.err_solo_giocatori)

    // Stato scorrimento della colonna di configurazione sinistra
    val scrollState = rememberScrollState()

    // Traccia l'ultimo giocatore spostato per dargli priorità visiva durante lo scambio
    var lastMovedPlayerName by remember { mutableStateOf<String?>(null) }

    // Rilevamento Tablet Landscape (schermi ampi >= 840dp di larghezza) per calibrare margini e densità
    val isTabletLandscape = LocalConfiguration.current.screenWidthDp >= 840
    val outerPadding = if (isTabletLandscape) 20.dp else 12.dp
    val columnGap = if (isTabletLandscape) 16.dp else 12.dp

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding() // 📸 Protezione hardware fotocamera frontale
                .padding(outerPadding),
            verticalArrangement = Arrangement.spacedBy(if (isTabletLandscape) 14.dp else 10.dp)
        ) {
        // ====================================================================
        // BARRA SUPERIORE UNIFICATA (Allinea perfettamente i due pannelli sottostanti)
        // ====================================================================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AutoResizedText(
                text = stringResource(R.string.titolo_nuova_sfida),
                style = if (isTabletLandscape) MaterialTheme.typography.headlineLarge
                else MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )

            FilledTonalIconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onShowInfoDialogChange(true)
                },
                modifier = Modifier.size(if (isTabletLandscape) 42.dp else 38.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    contentColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = stringResource(R.string.desc_info_icon),
                    modifier = Modifier.size(if (isTabletLandscape) 22.dp else 20.dp)
                )
            }
        }

        // ====================================================================
        // WORKSPACE PRINCIPALE A 2 COLONNE BILANCIATE (Master - Detail)
        // ====================================================================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(columnGap)
        ) {
            // ----------------------------------------------------------------
            // 🏛️ PANNELLO MASTER (Sinistra): Contenitore esterno + Avvio Sfida
            // ----------------------------------------------------------------
            Column(
                modifier = Modifier
                    .weight(if (isTabletLandscape) 0.46f else 0.48f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Contenitore esterno perfettamente identico a HomeScreen che racchiude le 2 card di configurazione
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // SEZIONE 1: REGOLE DEL GIOCO
                        MatchSectionCard(
                            title = stringResource(R.string.titolo_regole_gioco),
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            compactMode = !isTabletLandscape,
                            modifier = Modifier.fillMaxWidth(),
                            trailingHeaderContent = {
                                TonalActionPill(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        onShowGamePresetDialog()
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
                        ) {
                            GameRulesSectionContent(
                                viewModel = viewModel,
                                showError = showError,
                                onClearError = { onShowErrorChange(false) },
                                haptic = haptic,
                                focusManager = focusManager,
                                keyboardController = keyboardController,
                                compactMode = !isTabletLandscape
                            )
                        }

                        // SEZIONE 2: GESTIONE PARTECIPANTI
                        MatchSectionCard(
                            title = stringResource(R.string.titolo_gestione_partecipanti),
                            icon = Icons.Filled.PersonAddAlt1,
                            compactMode = !isTabletLandscape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ParticipantsInputSectionContent(
                                viewModel = viewModel,
                                newPlayerName = newPlayerName,
                                onNewPlayerNameChange = onNewPlayerNameChange,
                                onShowFavoritesDialog = onShowFavoritesDialog,
                                haptic = haptic,
                                focusManager = focusManager,
                                compactMode = !isTabletLandscape
                            )
                        }
                    }
                }

                // PULSANTE "INIZIA SFIDA" ANCORATO IN BASSO A SINISTRA
                Button(
                    onClick = {
                        if (isNavigating) return@Button
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)

                        val isTitleValid = viewModel.matchTitle.isNotBlank()
                        val arePlayersPresent = viewModel.players.isNotEmpty()

                        if (isTitleValid && arePlayersPresent) {
                            // Stessa protezione atomica della variante Portrait: blocchiamo subito
                            // eventuali tocchi simultanei su "Elimina giocatore" prima di navigare.
                            onIsNavigatingChange(true)
                            if (viewModel.players.isEmpty()) {
                                onIsNavigatingChange(false)
                                return@Button
                            }
                            viewModel.addTitleToHistory(viewModel.matchTitle)
                            onNavigateToCounter()
                        } else {
                            onShowErrorChange(true)
                            val errorMessage = when {
                                !isTitleValid && !arePlayersPresent -> errTitoloGiocatori
                                !isTitleValid -> errSoloTitolo
                                else -> errSoloGiocatori
                            }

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
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isTabletLandscape) 56.dp else 52.dp),
                    shape = RoundedCornerShape(16.dp),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = if (canStart) 6.dp else 0.dp
                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (canStart) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                        contentColor = if (canStart) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = stringResource(R.string.desc_inizia_icon),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(24.dp)
                    )
                    Text(
                        text = stringResource(R.string.btn_inizia_sfida),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // ----------------------------------------------------------------
            // 📋 PANNELLO DETAIL (Destra): TAVOLO PARTECIPANTI A TUTTA ALTEZZA
            // ----------------------------------------------------------------
            Card(
                modifier = Modifier
                    .weight(if (isTabletLandscape) 0.54f else 0.52f)
                    .fillMaxHeight(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                shape = RoundedCornerShape(24.dp)
            ) {
                MatchSectionCard(
                    title = stringResource(R.string.titolo_tavolo_partecipanti),
                    icon = Icons.Filled.Groups,
                    compactMode = !isTabletLandscape,
                    trailingHeaderContent = {
                        ParticipantsCounterBadge(count = viewModel.players.size)
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                ) {
                    // Gestisce in modo unificato le animazioni di ingresso ("respiro"), uscita fluida
                    // e transizione dello stato vuoto (inclusa la prima card) nel pannello landscape
                    AnimatedParticipantTable(
                        items = viewModel.players,
                        keySelector = { player -> player.name },
                        scrollable = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        emptyContent = {
                            EmptyTablePlaceholder(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight()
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
                            onEditPlayer = onPlayerToEditChange,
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

        // ==========================================================
        // HOST DELLE NOTIFICHE (SnackbarHost per la modalità Landscape)
        // ==========================================================
        // 🧠 NOTIFICA ANNULLAMENTO RIMOZIONE (UNDO):
        // Mostra il messaggio temporaneo con l'azione "Annulla" quando un giocatore viene eliminato dal tavolo in landscape.
        AppSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
        )
    }
}