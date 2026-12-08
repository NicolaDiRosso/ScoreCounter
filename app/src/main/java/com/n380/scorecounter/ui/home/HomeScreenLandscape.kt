package com.n380.scorecounter.ui.home

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.n380.scorecounter.R
import com.n380.scorecounter.model.getWinnerNames
import com.n380.scorecounter.ui.common.AutoResizedText
import com.n380.scorecounter.ui.common.SlideUpAnimatedVisibility
import com.n380.scorecounter.ui.results.MatchAnalysisOverlayLandscape
import com.n380.scorecounter.viewmodel.MatchViewModel
import kotlinx.coroutines.CoroutineScope
import java.text.SimpleDateFormat

/**
 * ====================================================================
 * SCHERMATA DIDATTICA: HomeScreenLandscape (Modalità Orizzontale Reattiva)
 * ====================================================================
 * 🧠 CONCETTI TEORICI CHIAVE DI JETPACK COMPOSE (SUDDIVISI PER L'INSEGNAMENTO):
 *
 * 1. LAYOUT RESPONSIVE ED ESPANSO (DISPOSIZIONE A 2 COLONNE):
 *    In orientamento Landscape (orizzontale), l'altezza dello schermo scende a ~360-400dp.
 *    I layout verticali a colonna singola soffrono perché gli elementi si schiacciano.
 *    Soluzione: Usiamo una `Row` per creare due pannelli affiancati:
 *    - Pannello Sinistro (weight = 0.36f): Comandi principali (Titolo, Action Cards, Tasto Nuova Sfida).
 *    - Pannello Destro (weight = 0.64f): Tavolo dello storico con griglia multi-colonna di partite.
 *
 * 2. WINDOW INSETS & HARDWARE CUTOUT (displayCutoutPadding):
 *    Gli smartphone moderni possiedono fori per la fotocamera (punch-hole) o tacche (notch)
 *    posizionati a sinistra, destra o al centro.
 *    Usando `Modifier.displayCutoutPadding()`, Android calcola la coordinata esatta dell'hardware
 *    e sposta la UI lontano dalla lente della fotocamera su QUALSIASI dispositivo!
 *
 * 3. GRIGLIA CALIBRATA SMARTPHONE VS TABLET:
 *    - Su Smartphone Landscape (`smallestScreenWidthDp < 600`): usiamo `GridCells.Fixed(2)`
 *      per garantire sempre 2 card compatte affiancate senza mai ricadere in 1 colonna singola
 *      a causa dei margini del foro fotocamera.
 *    - Su Tablet Landscape (`smallestScreenWidthDp >= 600`): usiamo `GridCells.Adaptive(minSize = 210.dp)`
 *      per ottenere dinamicamente 3 o più colonne in base alla diagonale del tablet!
 *
 * 4. RIDIMENSIONAMENTO AUTOMATICO DEI TESTI (AutoResizedText):
 *    I testi usano `AutoResizedText` per calcolare lo spazio in Dp disponibile. Se l'utente imposta
 *    un font gigante dalle impostazioni Android, il testo riduce la sua dimensione sp per non tagliarsi.
 * ====================================================================
 */
@Composable
fun HomeScreenLandscape(
    viewModel: MatchViewModel,
    onNavigateToCreate: () -> Unit,
    onNavigateToStats: () -> Unit,
    onNavigateToSettings: () -> Unit = {},
    onShowDonationDialog: () -> Unit,
    onShowAboutDialog: () -> Unit,
    onShowBackupDialog: () -> Unit,
    expandedMatchIndex: Int,
    onExpandedMatchIndexChange: (Int) -> Unit,
    timeFormatter: SimpleDateFormat,
    haptic: HapticFeedback,
    context: Context,
    coroutineScope: CoroutineScope,
    snackbarHostState: SnackbarHostState,
    showNewMatchButton: Boolean,
    focusRequester: FocusRequester,
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    activeFilterCount: Int = 0,
    hasActiveFilters: Boolean = false,
    isFilterPanelOpen: Boolean = false,
    onToggleFilterPanel: (() -> Unit)? = null,
    filterOnlyNotes: Boolean = false,
    onFilterOnlyNotesChange: (Boolean) -> Unit = {},
    filterHighestScoreWins: Boolean = false,
    onFilterHighestScoreWinsChange: (Boolean) -> Unit = {},
    filterLowestScoreWins: Boolean = false,
    onFilterLowestScoreWinsChange: (Boolean) -> Unit = {},
    filterTiesOnly: Boolean = false,
    onFilterTiesOnlyChange: (Boolean) -> Unit = {},
    onResetFilters: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // 🧠 BOX IN OVERLAY: Permette di posizionare la SnackbarHost in basso al centro in modalità landscape
    Box(modifier = modifier.fillMaxSize()) {
        // 🧠 TEORIA: La Row dispone gli elementi da sinistra a destra (Asse X).
        Row(
            modifier = Modifier
                .fillMaxSize() // Occupa l'intero display del dispositivo
                // 🧠 TEORIA STATUS BARS PADDING:
                // .statusBarsPadding() garantisce che la UI non finisca sotto l'orologio e la batteria in alto.
                .statusBarsPadding()
                // 🧠 TEORIA NAVIGATION BARS PADDING:
                // .navigationBarsPadding() garantisce che la UI non finisca sotto la barra bianca dei gesti Android in basso.
                .navigationBarsPadding()
                // 📸 TEORIA PROTEZIONE FOTOCAMERA / PUNCH-HOLE:
                // .displayCutoutPadding() interroga il WindowManager di Android per ottenere il rettangolo esatto del foro
                // o tacca della fotocamera (a sinistra, a destra o al centro). Aggiunge il margine necessario solo sul lato
                // dove si trova la lente, spostando i pulsanti al sicuro ed evitando qualsiasi sovrapposizione!
                .displayCutoutPadding()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp) // Distanza tra pannello sinistro e destro
        ) {
            // ====================================================================
            // 🏛️ PANNELLO DI SINISTRA: TITOLO, TAVOLA CONTENITIVA E NUOVA SFIDA
            // ====================================================================
            Column(
                modifier = Modifier
                    .weight(0.36f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // TITOLO DELLA PAGINA "Storico Sfide"
                // 🧠 DESIGN ORIZZONTALE LANDSCAPE:
                // Nel pannello di sinistra della vista landscape, tutte le schede azione
                // (Statistiche Globali, Impostazioni, Backup & Ripristino, Sostieni ScoreCounter e Info)
                // sono già chiaramente visibili ed estese all'interno della tavola contenitiva qui sotto.
                // Di conseguenza, l'intestazione rimane pulita con il solo titolo principale.
                AutoResizedText(
                    text = stringResource(R.string.titolo_storico_sfide),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp, start = 2.dp)
                )

                // ------------------------------------------------------------
                // TAVOLA CONTENITIVA (SURFACE VARIANT 24dp): RAGGRUPPA LE SCHEDE AZIONE
                // ------------------------------------------------------------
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
                            .padding(12.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // ------------------------------------------------------------
                        // CARD AZIONE 1: STATISTICHE GLOBALI
                        // ------------------------------------------------------------
                        if (viewModel.history.isNotEmpty()) {
                            HomeLandscapeActionCard(
                                icon = Icons.Filled.BarChart,
                                title = stringResource(R.string.title_statistiche_landscape),
                                subtitle = stringResource(R.string.subtitle_statistiche_landscape),
                                containerColor = MaterialTheme.colorScheme.surface,
                                iconBackgroundColor = MaterialTheme.colorScheme.primary,
                                iconTintColor = MaterialTheme.colorScheme.onPrimary,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onNavigateToStats()
                                }
                            )
                        }

                        // ------------------------------------------------------------
                        // CARD AZIONE 2: IMPOSTAZIONI E PREFERENZE
                        // ------------------------------------------------------------
                        HomeLandscapeActionCard(
                            icon = Icons.Filled.Settings,
                            title = stringResource(R.string.titolo_impostazioni),
                            subtitle = stringResource(R.string.titolo_impostazioni_esteso),
                            containerColor = MaterialTheme.colorScheme.surface,
                            iconBackgroundColor = MaterialTheme.colorScheme.primaryContainer,
                            iconTintColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onNavigateToSettings()
                            }
                        )

                        // ------------------------------------------------------------
                        // CARD AZIONE 3: BACKUP E RIPRISTINO DATI
                        // ------------------------------------------------------------
                        HomeLandscapeActionCard(
                            icon = Icons.Filled.Storage,
                            title = stringResource(R.string.titolo_backup_dialog),
                            subtitle = stringResource(R.string.desc_backup_dialog),
                            containerColor = MaterialTheme.colorScheme.surface,
                            iconBackgroundColor = MaterialTheme.colorScheme.secondary,
                            iconTintColor = MaterialTheme.colorScheme.onSecondary,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onShowBackupDialog()
                            }
                        )

                        // ------------------------------------------------------------
                        // CARD AZIONE 4: SOSTIENI SCORECOUNTER (DONAZIONE)
                        // ------------------------------------------------------------
                        HomeLandscapeActionCard(
                            icon = Icons.Filled.Favorite,
                            title = stringResource(R.string.title_sostieni_landscape),
                            subtitle = stringResource(R.string.subtitle_sostieni_landscape),
                            containerColor = MaterialTheme.colorScheme.surface,
                            iconBackgroundColor = MaterialTheme.colorScheme.tertiary,
                            iconTintColor = MaterialTheme.colorScheme.onTertiary,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onShowDonationDialog()
                            }
                        )

                        // ------------------------------------------------------------
                        // CARD AZIONE 5: INFO APP & FEEDBACK
                        // ------------------------------------------------------------
                        HomeLandscapeActionCard(
                            icon = Icons.AutoMirrored.Filled.Help,
                            title = stringResource(R.string.title_info_landscape),
                            subtitle = stringResource(R.string.subtitle_info_landscape),
                            containerColor = MaterialTheme.colorScheme.surface,
                            iconBackgroundColor = MaterialTheme.colorScheme.primary,
                            iconTintColor = MaterialTheme.colorScheme.onPrimary,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onShowAboutDialog()
                            }
                        )
                    }
                }

                // ------------------------------------------------------------
                // PULSANTE + NUOVA SFIDA (Ancorato in Basso nel Pannello Sinistro)
                // ------------------------------------------------------------
                SlideUpAnimatedVisibility(
                    visible = showNewMatchButton
                ) {
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.clearMatch()
                            onNavigateToCreate()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(20.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(22.dp)
                        )
                        AutoResizedText(
                            text = stringResource(R.string.btn_nuova_sfida),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // ====================================================================
            // 📋 PANNELLO DI DESTRA: TAVOLO STORICO CON GRIGLIA MATCH MULTI-COLONNA
            // ====================================================================
            // 🧠 TEORIA WEIGHT: Modifier.weight(0.64f) assegna il rimanente 64% di larghezza a questo contenitore,
            // garantendo spazio ottimale per 2 card affiancate su smartphone e 3+ card su tablet.
            Card(
                modifier = Modifier
                    .weight(0.64f)
                    .fillMaxHeight(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(24.dp)
            ) {
                HomeHistoryGridTableContent(
                    viewModel = viewModel,
                    timeFormatter = timeFormatter,
                    haptic = haptic,
                    context = context,
                    coroutineScope = coroutineScope,
                    snackbarHostState = snackbarHostState,
                    onExpandMatch = onExpandedMatchIndexChange,
                    focusRequester = focusRequester,
                    searchQuery = searchQuery,
                    onSearchQueryChange = onSearchQueryChange,
                    activeFilterCount = activeFilterCount,
                    hasActiveFilters = hasActiveFilters,
                    isFilterPanelOpen = isFilterPanelOpen,
                    onToggleFilterPanel = onToggleFilterPanel,
                    filterOnlyNotes = filterOnlyNotes,
                    onFilterOnlyNotesChange = onFilterOnlyNotesChange,
                    filterHighestScoreWins = filterHighestScoreWins,
                    onFilterHighestScoreWinsChange = onFilterHighestScoreWinsChange,
                    filterLowestScoreWins = filterLowestScoreWins,
                    onFilterLowestScoreWinsChange = onFilterLowestScoreWinsChange,
                    filterTiesOnly = filterTiesOnly,
                    onFilterTiesOnlyChange = onFilterTiesOnlyChange,
                    onResetFilters = onResetFilters
                )
            }
        }

        // ==========================================================
        // HOST DELLE NOTIFICHE (SnackbarHost per la modalità Landscape)
        // ==========================================================
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
        )

        // ==========================================================
        // OVERLAY ANALISI PARTITA IN LANDSCAPE (MatchAnalysisOverlayLandscape)
        // ==========================================================
        // 🧠 FONDAMENTALE LANDSCAPE:
        // Quando l'utente seleziona o espande una partita dallo storico della HomeScreen in orientamento orizzontale,
        // 'expandedMatchIndex' diventa valido (>= 0). Questo blocco 'SlideUpAnimatedVisibility' fa scivolare dal basso
        // il dialogo di analisi dettagliata 'MatchAnalysisOverlayLandscape' a tutto schermo orizzontale.
        val lastMatch = viewModel.history.getOrNull(expandedMatchIndex)
        SlideUpAnimatedVisibility(
            visible = lastMatch != null,
            modifier = Modifier.fillMaxSize()
        ) {
            lastMatch?.let { match ->
                MatchAnalysisOverlayLandscape(
                    match = match,
                    hideMatchAwards = viewModel.hideMatchAwards,
                    backgroundStyle = viewModel.backgroundStyle,
                    onSaveNote = { newNote ->
                        viewModel.updateMatchNote(match.timestamp, newNote)
                    },
                    onClose = {
                        onExpandedMatchIndexChange(-1)
                    }
                )
            }
        }
    }
}

/**
 * ====================================================================
 * COMPONENTE DIDATTICO: HomeLandscapeActionCard
 * ====================================================================
 * Una Card d'azione orizzontale elegante che mostra una pillola con l'icona
 * a sinistra, affiancata da Titolo e Sottotitolo adattivi a destra.
 * ====================================================================
 */
@Composable
private fun HomeLandscapeActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    containerColor: Color,
    iconBackgroundColor: Color,
    iconTintColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 🧠 TEORIA BORDURA MATERIAL YOU:
    // border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)):
    // Aggiunge un bordo sottile ed elegante attorno alla scheda che utilizza il colore 'outline'
    // del sistema Material 3 (Material You), garantendo distinzione visiva e coerenza col tema attivo.
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(
            width = 2.dp, // bordo dei pulsanti azione laterali
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Pillola dell'icona
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = iconBackgroundColor,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTintColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Colonna con Titolo e Sottotitolo (AutoResizedText previene tagli indesiderati)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                AutoResizedText(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                AutoResizedText(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }
        }
    }
}

/**
 * ====================================================================
 * COMPONENTE DIDATTICO: HomeHistoryGridTableContent
 * ====================================================================
 * 🧠 TEORIA GRIGLIE COMPOSE (LazyVerticalGrid: Smartphone vs Tablet):
 * `smallestScreenWidthDp >= 600` è lo standard ufficiale Android per distinguere
 * un Tablet da uno Smartphone indipendentemente dall'orientamento.
 * - Smartphone Landscape: `GridCells.Fixed(2)` affianca sempre 2 card compatte.
 * - Tablet Landscape: `GridCells.Adaptive(minSize = 210.dp)` genera 3 o 4 colonne.
 * ====================================================================
 */
@Composable
private fun HomeHistoryGridTableContent(
    viewModel: MatchViewModel,
    timeFormatter: SimpleDateFormat,
    haptic: HapticFeedback,
    context: Context,
    coroutineScope: CoroutineScope,
    snackbarHostState: SnackbarHostState,
    onExpandMatch: (Int) -> Unit,
    focusRequester: FocusRequester,
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    activeFilterCount: Int = 0,
    hasActiveFilters: Boolean = false,
    isFilterPanelOpen: Boolean = false,
    onToggleFilterPanel: (() -> Unit)? = null,
    filterOnlyNotes: Boolean = false,
    onFilterOnlyNotesChange: (Boolean) -> Unit = {},
    filterHighestScoreWins: Boolean = false,
    onFilterHighestScoreWinsChange: (Boolean) -> Unit = {},
    filterLowestScoreWins: Boolean = false,
    onFilterLowestScoreWinsChange: (Boolean) -> Unit = {},
    filterTiesOnly: Boolean = false,
    onFilterTiesOnlyChange: (Boolean) -> Unit = {},
    onResetFilters: () -> Unit = {}
) {
    val focusManager = LocalFocusManager.current
    val isTablet = LocalConfiguration.current.smallestScreenWidthDp >= 600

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                // Tocco a vuoto per chiudere la tastiera
                detectTapGestures(onTap = {
                    focusManager.clearFocus()
                })
            }
    ) {
        // --------------------------------------------------------------------
        // BARRA DI RICERCA UNIFICATA (HistorySearchBar)
        // --------------------------------------------------------------------
        if (viewModel.history.isNotEmpty()) {
            HistorySearchBar(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                focusManager = focusManager,
                haptic = haptic,
                compact = true,
                activeFilterCount = activeFilterCount,
                hasActiveFilters = hasActiveFilters,
                isFilterPanelOpen = isFilterPanelOpen,
                onToggleFilterPanel = onToggleFilterPanel,
                focusRequester = focusRequester,
                modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 2.dp)
            )

            // 🧠 VASSOIO TONALE DEI FILTRI RAPIDI (LANDSCAPE COMPATTO SU SINGOLA RIGA)
            HistoryFilterChipsRow(
                isVisible = isFilterPanelOpen,
                filterOnlyNotes = filterOnlyNotes,
                onFilterOnlyNotesChange = onFilterOnlyNotesChange,
                filterHighestScoreWins = filterHighestScoreWins,
                onFilterHighestScoreWinsChange = onFilterHighestScoreWinsChange,
                filterLowestScoreWins = filterLowestScoreWins,
                onFilterLowestScoreWinsChange = onFilterLowestScoreWinsChange,
                filterTiesOnly = filterTiesOnly,
                onFilterTiesOnlyChange = onFilterTiesOnlyChange,
                hasActiveFilters = hasActiveFilters,
                onResetFilters = onResetFilters,
                haptic = haptic,
                compact = true
            )
        }

        // STATI VUOTI E GRIGLIA DEI MATCH
        if (viewModel.history.isEmpty()) {
            HistoryEmptyState(isSearchEmpty = false, compact = true)
        } else if (filteredHistory.isEmpty()) {
            HistoryEmptyState(
                isSearchEmpty = true,
                compact = true,
                hasActiveFilters = hasActiveFilters,
                onResetFiltersAndSearch = {
                    onSearchQueryChange("")
                    onResetFilters()
                }
            )
        } else {
            // 🧠 GRIGLIA ADATTIVA CALIBRATA:
            // Su Tablet crea dinamicamente 3+ colonne; su Smartphone fissa 2 colonne
            // affiancate evitando il ripiegamento a 1 sola colonna sui display con foro fotocamera.
            val gridColumns = if (isTablet) {
                GridCells.Adaptive(minSize = 210.dp)
            } else {
                GridCells.Fixed(2)
            }

            LazyVerticalGrid(
                columns = gridColumns,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Iteriamo sulle partite filtrate per la griglia landscape usando MatchHistoryCard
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
                            onExpandMatch(viewModel.history.indexOf(record))
                        },
                        onDeleteMatch = {
                            val removedIndex = viewModel.history.indexOf(record)
                            viewModel.deleteMatch(record)
                            removedIndex
                        },
                        onRestoreMatch = { index, restoredRecord ->
                            viewModel.restoreMatch(index, restoredRecord)
                        },
                        compact = true
                    )
                }
            }
        }
    }
}