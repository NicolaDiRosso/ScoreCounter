    package com.n380.scorecounter.ui.creatematch

    import android.app.Application
    import android.content.res.Configuration
    import androidx.activity.compose.BackHandler
    import androidx.compose.animation.AnimatedContent
    import androidx.compose.animation.animateColorAsState
    import androidx.compose.animation.core.FastOutSlowInEasing
    import androidx.compose.animation.core.tween
    import androidx.compose.animation.fadeIn
    import androidx.compose.animation.fadeOut
    import androidx.compose.animation.slideInHorizontally
    import androidx.compose.animation.slideOutHorizontally
    import androidx.compose.animation.togetherWith
    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.gestures.detectTapGestures
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.lazy.LazyColumn
    import androidx.compose.foundation.lazy.grid.GridCells
    import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
    import androidx.compose.foundation.lazy.grid.items
    import androidx.compose.foundation.lazy.grid.rememberLazyGridState
    import androidx.compose.foundation.lazy.items
    import androidx.compose.foundation.lazy.rememberLazyListState
    import androidx.compose.foundation.rememberScrollState
    import androidx.compose.foundation.shape.CircleShape
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.foundation.text.KeyboardActions
    import androidx.compose.foundation.text.KeyboardOptions
    import androidx.compose.foundation.verticalScroll
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.automirrored.filled.ArrowBack
    import androidx.compose.material.icons.automirrored.filled.MenuBook
    import androidx.compose.material.icons.automirrored.filled.TrendingDown
    import androidx.compose.material.icons.automirrored.filled.TrendingUp
    import androidx.compose.material.icons.filled.*
    import androidx.compose.material3.*
    import androidx.compose.runtime.*
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.focus.FocusDirection
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.graphics.vector.ImageVector
    import androidx.compose.ui.hapticfeedback.HapticFeedbackType
    import androidx.compose.ui.input.pointer.pointerInput
    import androidx.compose.ui.platform.LocalConfiguration
    import androidx.compose.ui.platform.LocalFocusManager
    import androidx.compose.ui.platform.LocalHapticFeedback
    import androidx.compose.ui.res.stringResource
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.text.input.ImeAction
    import androidx.compose.ui.text.input.KeyboardCapitalization
    import androidx.compose.ui.text.input.KeyboardType
    import androidx.compose.ui.text.style.TextAlign
    import androidx.compose.ui.unit.Dp
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.window.Dialog
    import androidx.compose.ui.window.DialogProperties
    import com.n380.scorecounter.R
    import com.n380.scorecounter.model.GamePreset
    import com.n380.scorecounter.ui.common.AutoResizedText
    import com.n380.scorecounter.ui.common.RoundedSquareIconButton
    // IMPORTAZIONE ESTETICA BARRA DI RICERCA DALLA HOME SCREEN:
    // Importiamo la funzione composable `HistorySearchBar` dal package `com.n380.scorecounter.ui.home`
    // (file `HistoryFilterComponents.kt`) al package `com.n380.scorecounter.ui.creatematch`
    // (file `GamePresetDialog.kt`) per riutilizzarne esclusivamente l'aspetto visivo della barra di ricerca
    // mantenendo invariata la logica di ricerca sui preset di gioco.
    import com.n380.scorecounter.ui.home.HistorySearchBar
    import com.n380.scorecounter.viewmodel.MatchViewModel
    import kotlinx.coroutines.launch

    /**
     * ====================================================================
     * PAGINE INTERNE DEL DIALOG PRESET DI GIOCO
     * ====================================================================
     */
    private enum class PresetDialogPage {
        LIST,
        EDITOR
    }

    /**
     * ====================================================================
     * EVENTO DI RIPRISTINO PRESET (PER SCORRIMENTO AUTOMATICO DOPO UNDO)
     * ====================================================================
     * Contiene l'ID del preset ripristinato, il suo indice originario e un
     * timestamp univoco per garantire l'esecuzione del LaunchedEffect anche
     * se lo stesso elemento viene eliminato e ripristinato più volte.
     */
    private data class RestoredPresetScrollEvent(
        val presetId: String,
        val fallbackIndex: Int,
        val timestamp: Long = System.nanoTime()
    )

    /**
     * ====================================================================
     * CATALOGO ICONE A TEMA GIOCO PER I PRESET
     * ====================================================================
     * Associa una chiave stringa persistibile a una risorsa vettoriale
     * Material Design coerente con giochi da tavolo, carte, party game e sport.
     */
    enum class GamePresetIcon(
        val key: String,
        val icon: ImageVector
    ) {
        DICE("dice", Icons.Default.Casino),
        CARDS("cards", Icons.Default.Style),
        CONTROLLER("controller", Icons.Default.SportsEsports),
        PUZZLE("puzzle", Icons.Default.Extension),
        QUIZ("quiz", Icons.Default.Quiz),
        NUMBERS("numbers", Icons.Default.Numbers),
        DRAWING("drawing", Icons.Default.Palette),
        MUSIC("music", Icons.Default.MusicNote),
        STRATEGY("strategy", Icons.Default.Castle),
        SOCCER("soccer", Icons.Default.SportsSoccer),
        BASKETBALL("basketball", Icons.Default.SportsBasketball),
        GOLF("golf", Icons.Default.SportsGolf);

        companion object {
            fun fromKey(key: String?): GamePresetIcon {
                return entries.find { it.key == key } ?: DICE
            }
        }
    }

    /**
     * ====================================================================
     * DIALOG: GESTIONE E SELEZIONE PRESET DI GIOCO PERSONALIZZATI
     * ====================================================================
     * Architettura unificata con layout adattivo per:
     * - Smartphone Portrait
     * - Smartphone Landscape (header compatto con ricerca inline, zero footer ridondante)
     * - Tablet Portrait & Landscape (proporzioni bilanciate senza spazi vuoti)
     *
     * COERENZA CROMATICA CON HOMESCREEN E CREATEMATCHSCREEN:
     * - Il contenitore esterno del Dialog funge da "tavolo contenitivo" chiaro in
     *   `MaterialTheme.colorScheme.surfaceVariant` (angoli a `24.dp`), mentre le card
     *   interne (`GamePresetCard` e `MatchSectionCard`) usano `MaterialTheme.colorScheme.surface`
     *   con bordo sottile per massimizzare contrasto, leggibilità e accessibilità.
     */
    @Composable
    fun GamePresetDialog(
        viewModel: MatchViewModel,
        onDismiss: () -> Unit,
        onPresetApplied: () -> Unit = {},
        onPresetReset: () -> Unit = {}
    ) {
        var currentPage by remember { mutableStateOf(PresetDialogPage.LIST) }
        var presetToEdit by remember { mutableStateOf<GamePreset?>(null) }
        var searchQuery by remember { mutableStateOf("") }

        // Stato per notificare alla lista/griglia di scorrere fino al preset appena ripristinato con Undo
        var restoredScrollEvent by remember { mutableStateOf<RestoredPresetScrollEvent?>(null) }

        val haptic = LocalHapticFeedback.current
        val coroutineScope = rememberCoroutineScope()
        val dialogSnackbarHostState = remember { SnackbarHostState() }

        val configuration = LocalConfiguration.current
        val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val isTablet = configuration.smallestScreenWidthDp >= 600
        val isCompactLandscape = isLandscape && !isTablet

        // OTTIMIZZAZIONE PRESTAZIONI: derivedStateOf evita di riallocare una nuova List
        // ad ogni singola ricomposizione, ricalcolando solo quando cambia davvero gamePresets.
        val allPresets by remember {
            derivedStateOf { viewModel.gamePresets.toList() }
        }

        val filteredPresets = remember(allPresets, searchQuery) {
            if (searchQuery.isBlank()) {
                allPresets
            } else {
                val cleanQuery = searchQuery.trim()
                allPresets.filter {
                    it.name.contains(cleanQuery, ignoreCase = true)
                }
            }
        }

        BackHandler(enabled = currentPage == PresetDialogPage.EDITOR) {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            currentPage = PresetDialogPage.LIST
            presetToEdit = null
        }

        // Dimensionamento responsivo del contenitore Dialog in base a dispositivo e orientamento
        val dialogModifier = when {
            isCompactLandscape -> {
                Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth(0.95f)
                    .fillMaxHeight(0.92f)
            }
            isTablet && isLandscape -> {
                Modifier
                    .widthIn(max = 780.dp)
                    .fillMaxWidth(0.82f)
                    .heightIn(min = 440.dp, max = 560.dp)
                    .fillMaxHeight(0.74f)
            }
            isTablet -> {
                Modifier
                    .widthIn(max = 580.dp)
                    .fillMaxWidth(0.78f)
                    .heightIn(max = 760.dp)
                    .fillMaxHeight(0.78f)
            }
            else -> {
                Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(0.94f)
                    .fillMaxHeight(0.84f)
            }
        }

        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = dialogModifier,
                shape = RoundedCornerShape(24.dp),
                // Tavolo contenitivo esterno coerente con HomeScreen e CreateMatchScreen
                color = MaterialTheme.colorScheme.surfaceVariant,
                shadowElevation = 12.dp,
                tonalElevation = 0.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = currentPage,
                        modifier = Modifier.fillMaxSize(),
                        transitionSpec = {
                            val slideSpec = tween<androidx.compose.ui.unit.IntOffset>(
                                durationMillis = 280,
                                easing = FastOutSlowInEasing
                            )
                            val fadeSpec = tween<Float>(durationMillis = 220)

                            if (targetState == PresetDialogPage.EDITOR) {
                                (slideInHorizontally(animationSpec = slideSpec) { width -> width } +
                                        fadeIn(animationSpec = fadeSpec))
                                    .togetherWith(
                                        slideOutHorizontally(animationSpec = slideSpec) { width -> -width } +
                                                fadeOut(animationSpec = fadeSpec)
                                    )
                                    .using(null)
                            } else {
                                (slideInHorizontally(animationSpec = slideSpec) { width -> -width } +
                                        fadeIn(animationSpec = fadeSpec))
                                    .togetherWith(
                                        slideOutHorizontally(animationSpec = slideSpec) { width -> width } +
                                                fadeOut(animationSpec = fadeSpec)
                                    )
                                    .using(null)
                            }
                        },
                        label = "GamePresetPageTransition"
                    ) { page ->
                        when (page) {
                            PresetDialogPage.LIST -> {
                                GamePresetListContent(
                                    presets = allPresets,
                                    filteredPresets = filteredPresets,
                                    searchQuery = searchQuery,
                                    onSearchQueryChange = { searchQuery = it },
                                    restoredScrollEvent = restoredScrollEvent,
                                    isLandscape = isLandscape,
                                    isCompactLandscape = isCompactLandscape,
                                    onDismiss = {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        onDismiss()
                                    },
                                    onResetPresets = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        viewModel.resetGamePreset()
                                        onPresetReset()
                                        onDismiss()
                                    },
                                    onCreateNew = {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        presetToEdit = null
                                        currentPage = PresetDialogPage.EDITOR
                                    },
                                    onApplyPreset = { preset ->
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        viewModel.applyGamePreset(preset)
                                        onPresetApplied()
                                        onDismiss()
                                    },
                                    onEditPreset = { preset ->
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        presetToEdit = preset
                                        currentPage = PresetDialogPage.EDITOR
                                    },
                                    onDeletePreset = { preset ->
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        val originalIndex = viewModel.gamePresets.indexOfFirst { it.id == preset.id }
                                        viewModel.removeGamePreset(preset)

                                        val appContext = viewModel.getApplication<Application>()
                                        val removedMsg = String.format(
                                            appContext.getString(R.string.msg_preset_rimosso),
                                            preset.name
                                        )
                                        val undoLabel = appContext.getString(R.string.btn_annulla_undo)

                                        coroutineScope.launch {
                                            dialogSnackbarHostState.currentSnackbarData?.dismiss()
                                            val result = dialogSnackbarHostState.showSnackbar(
                                                message = removedMsg,
                                                actionLabel = undoLabel,
                                                duration = SnackbarDuration.Short
                                            )
                                            if (result == SnackbarResult.ActionPerformed) {
                                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                                viewModel.restoreGamePreset(preset, originalIndex)
                                                // Segnaliamo alla lista/griglia di riportare in vista il preset ripristinato
                                                restoredScrollEvent = RestoredPresetScrollEvent(
                                                    presetId = preset.id,
                                                    fallbackIndex = originalIndex
                                                )
                                            }
                                        }
                                    }
                                )
                            }

                            PresetDialogPage.EDITOR -> {
                                GamePresetEditorContent(
                                    presetToEdit = presetToEdit,
                                    existingPresets = allPresets,
                                    isLandscape = isLandscape,
                                    isTablet = isTablet,
                                    isCompactLandscape = isCompactLandscape,
                                    onBack = {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        currentPage = PresetDialogPage.LIST
                                        presetToEdit = null
                                    },
                                    onSave = { name, initScore, targetScore, isLowestWins, iconKey ->
                                        val success = if (presetToEdit == null) {
                                            viewModel.addGamePreset(
                                                name = name,
                                                initialScore = initScore,
                                                targetScore = targetScore,
                                                isLowestScoreWins = isLowestWins,
                                                iconKey = iconKey
                                            )
                                        } else {
                                            viewModel.editGamePreset(
                                                id = presetToEdit!!.id,
                                                name = name,
                                                initialScore = initScore,
                                                targetScore = targetScore,
                                                isLowestScoreWins = isLowestWins,
                                                iconKey = iconKey
                                            )
                                        }

                                        if (success) {
                                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                            currentPage = PresetDialogPage.LIST
                                            presetToEdit = null

                                            val savedMsg = String.format(
                                                viewModel.getApplication<Application>()
                                                    .getString(R.string.msg_preset_salvato),
                                                name
                                            )
                                            coroutineScope.launch {
                                                dialogSnackbarHostState.currentSnackbarData?.dismiss()
                                                dialogSnackbarHostState.showSnackbar(
                                                    message = savedMsg,
                                                    duration = SnackbarDuration.Short
                                                )
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }

                    SnackbarHost(
                        hostState = dialogSnackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(
                                bottom = if (isCompactLandscape) 10.dp else 74.dp,
                                start = 16.dp,
                                end = 16.dp
                            )
                    ) { snackbarData ->
                        Snackbar(
                            snackbarData = snackbarData,
                            shape = RoundedCornerShape(14.dp),
                            containerColor = MaterialTheme.colorScheme.inverseSurface,
                            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                            actionColor = MaterialTheme.colorScheme.inversePrimary
                        )
                    }
                }
            }
        }
    }

    /**
     * ====================================================================
     * PAGINA 1: ELENCO DEI PRESET SALVATI (ADATTIVO)
     * ====================================================================
     */
    @Composable
    private fun GamePresetListContent(
        presets: List<GamePreset>,
        filteredPresets: List<GamePreset>,
        searchQuery: String,
        onSearchQueryChange: (String) -> Unit,
        restoredScrollEvent: RestoredPresetScrollEvent?,
        isLandscape: Boolean,
        isCompactLandscape: Boolean,
        onDismiss: () -> Unit,
        onResetPresets: () -> Unit,
        onCreateNew: () -> Unit,
        onApplyPreset: (GamePreset) -> Unit,
        onEditPreset: (GamePreset) -> Unit,
        onDeletePreset: (GamePreset) -> Unit
    ) {
        // Stati di scorrimento espliciti per controllare l'ancora della lista e della griglia
        val listState = rememberLazyListState()
        val gridState = rememberLazyGridState()
        val focusManager = LocalFocusManager.current
        val haptic = LocalHapticFeedback.current

        // FIX RIPRISTINO UNDO SULLA CARD IN CIMA:
        // Quando si elimina il primo elemento della lista (indice 0), LazyListState/LazyGridState
        // ancora la vista sull'elemento successivo. Premendo "Annulla", l'elemento ripristinato
        // viene reinserito sopra l'ancora corrente rimanendo fuori schermo in alto.
        // Questo effetto intercetta il ripristino e scorre dolcemente fino alla card ripristinata.
        LaunchedEffect(restoredScrollEvent) {
            val event = restoredScrollEvent ?: return@LaunchedEffect
            if (filteredPresets.isEmpty()) return@LaunchedEffect

            val maxIndex = (filteredPresets.size - 1).coerceAtLeast(0)
            val targetIndex = filteredPresets.indexOfFirst { it.id == event.presetId }
                .takeIf { it >= 0 }
                ?: event.fallbackIndex.coerceIn(0, maxIndex)

            if (isLandscape) {
                if (targetIndex <= gridState.firstVisibleItemIndex) {
                    gridState.animateScrollToItem(targetIndex)
                }
            } else {
                if (targetIndex <= listState.firstVisibleItemIndex) {
                    listState.animateScrollToItem(targetIndex)
                }
            }
        }

        if (isCompactLandscape) {
            // LAYOUT SMARTPHONE LANDSCAPE:
            // Header compatto a singola riga con Titolo + Pillola Azzera + Ricerca inline + "+ Nuovo preset" + Chiudi X.
            // Massimizza l'altezza utile per mostrare comodamente la griglia a 2 colonne dei preset.
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { focusManager.clearFocus() })
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AutoResizedText(
                        text = stringResource(R.string.titolo_preset_gioco),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )

                    PresetResetPill(
                        isCompact = true,
                        onClick = onResetPresets
                    )

                    if (presets.isNotEmpty()) {
                        // MODIFICA: Importazione della sola estetica della barra di ricerca della Home Screen
                        // (`HistorySearchBar` importata da `com.n380.scorecounter.ui.home` / `HistoryFilterComponents.kt`
                        // a `com.n380.scorecounter.ui.creatematch` / `GamePresetDialog.kt`).
                        // Con `showFilterButton = false` nascondiamo il pulsante filtri dello storico e
                        // manteniamo la ricerca sui preset tramite `searchQuery` / `onSearchQueryChange`.
                        HistorySearchBar(
                            query = searchQuery,
                            onQueryChange = onSearchQueryChange,
                            placeholderText = stringResource(R.string.hint_cerca_preset),
                            focusManager = focusManager,
                            haptic = haptic,
                            compact = true,
                            showFilterButton = false,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    Button(
                        onClick = onCreateNew,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        AutoResizedText(
                            text = stringResource(R.string.btn_crea_preset),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    RoundedSquareIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = stringResource(R.string.desc_chiudi_icon),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        containerColor = MaterialTheme.colorScheme.surface,
                        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        buttonSize = 38.dp,
                        onClick = onDismiss
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = if (presets.isEmpty() || filteredPresets.isEmpty()) {
                        Alignment.Center
                    } else {
                        Alignment.TopCenter
                    }
                ) {
                    when {
                        presets.isEmpty() -> {
                            GamePresetEmptyState(
                                isCompact = true,
                                modifier = Modifier.fillMaxWidth(0.75f)
                            )
                        }
                        filteredPresets.isEmpty() -> {
                            GamePresetNoSearchResults(modifier = Modifier.fillMaxWidth())
                        }
                        else -> {
                            LazyVerticalGrid(
                                state = gridState,
                                columns = GridCells.Fixed(2),
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 2.dp)
                            ) {
                                items(
                                    items = filteredPresets,
                                    key = { it.id },
                                    contentType = { "game_preset_card" }
                                ) { preset ->
                                    GamePresetCard(
                                        preset = preset,
                                        isCompact = true,
                                        onApply = { onApplyPreset(preset) },
                                        onEdit = { onEditPreset(preset) },
                                        onDelete = { onDeletePreset(preset) },
                                        // Animazione fluida di spostamento/comparsa in griglia
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // LAYOUT STANDARD (PORTRAIT SMARTPHONE & TABLET PORTRAIT/LANDSCAPE)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { focusManager.clearFocus() })
                    }
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Bookmark,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )

                    AutoResizedText(
                        text = stringResource(R.string.titolo_preset_gioco),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )

                    PresetResetPill(
                        isCompact = false,
                        onClick = onResetPresets
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                if (presets.isNotEmpty()) {
                    // MODIFICA: Importazione della sola estetica della barra di ricerca della Home Screen
                    // (`HistorySearchBar` importata da `com.n380.scorecounter.ui.home` / `HistoryFilterComponents.kt`
                    // a `com.n380.scorecounter.ui.creatematch` / `GamePresetDialog.kt`).
                    // Con `showFilterButton = false` nascondiamo il pulsante filtri dello storico e
                    // manteniamo la ricerca sui preset tramite `searchQuery` / `onSearchQueryChange`.
                    HistorySearchBar(
                        query = searchQuery,
                        onQueryChange = onSearchQueryChange,
                        placeholderText = stringResource(R.string.hint_cerca_preset),
                        focusManager = focusManager,
                        haptic = haptic,
                        compact = false,
                        showFilterButton = false,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = if (presets.isEmpty() || filteredPresets.isEmpty()) {
                        Alignment.Center
                    } else {
                        Alignment.TopCenter
                    }
                ) {
                    when {
                        presets.isEmpty() -> {
                            GamePresetEmptyState(
                                isCompact = false,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        filteredPresets.isEmpty() -> {
                            GamePresetNoSearchResults(
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        isLandscape -> {
                            LazyVerticalGrid(
                                state = gridState,
                                columns = GridCells.Fixed(2),
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(bottom = 4.dp)
                            ) {
                                items(
                                    items = filteredPresets,
                                    key = { it.id },
                                    contentType = { "game_preset_card" }
                                ) { preset ->
                                    GamePresetCard(
                                        preset = preset,
                                        isCompact = false,
                                        onApply = { onApplyPreset(preset) },
                                        onEdit = { onEditPreset(preset) },
                                        onDelete = { onDeletePreset(preset) },
                                        // Animazione fluida di spostamento/comparsa in griglia
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }
                        }

                        else -> {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 4.dp)
                            ) {
                                items(
                                    items = filteredPresets,
                                    key = { it.id },
                                    contentType = { "game_preset_card" }
                                ) { preset ->
                                    GamePresetCard(
                                        preset = preset,
                                        isCompact = false,
                                        onApply = { onApplyPreset(preset) },
                                        onEdit = { onEditPreset(preset) },
                                        onDelete = { onDeletePreset(preset) },
                                        // Animazione fluida di spostamento/comparsa nella lista
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    modifier = Modifier.padding(top = 12.dp, bottom = 12.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        AutoResizedText(
                            text = stringResource(R.string.btn_chiudi_gestione),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }

                    Button(
                        onClick = onCreateNew,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        AutoResizedText(
                            text = stringResource(R.string.btn_crea_preset),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    /**
     * Pillola rossa di azzeramento nell'intestazione del dialog:
     * - Forma a capsula (`CircleShape`) per distinguersi dai pulsanti quadrati delle card
     *   e richiamare la pillola "Preset" della schermata Nuova Sfida.
     * - Palette `error` coerente con l'icona cestino, abbinata a testo breve per eliminare
     *   ogni ambiguità sul significato della sola icona.
     */
    @Composable
    private fun PresetResetPill(
        onClick: () -> Unit,
        isCompact: Boolean = false,
        modifier: Modifier = Modifier
    ) {
        Surface(
            onClick = onClick,
            modifier = if (isCompact) modifier.height(38.dp) else modifier,
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.28f))
        ) {
            Row(
                modifier = Modifier
                    .then(if (isCompact) Modifier.fillMaxHeight() else Modifier)
                    .padding(
                        horizontal = if (isCompact) 10.dp else 12.dp,
                        vertical = if (isCompact) 0.dp else 7.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.RestartAlt,
                    contentDescription = stringResource(R.string.desc_reset_preset),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(if (isCompact) 15.dp else 16.dp)
                )
                AutoResizedText(
                    text = stringResource(R.string.btn_azzera),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 1
                )
            }
        }
    }

    /**
     * ====================================================================
     * PAGINA 2: CREAZIONE / MODIFICA PRESET (ADATTIVO)
     * ====================================================================
     * Riorganizzato in due sezioni modulari tramite `MatchSectionCard`
     * (da CreateMatchComponents.kt) sul tavolo chiaro `surfaceVariant`,
     * mantenendo la stessa gerarchia visiva della schermata Nuova Sfida:
     * 1. Identità del preset (Nome + Icona con anteprima nell'intestazione).
     * 2. Regole del gioco (Criterio di vittoria + Punti iniziali + Traguardo).
     */
    @Composable
    private fun GamePresetEditorContent(
        presetToEdit: GamePreset?,
        existingPresets: List<GamePreset>,
        isLandscape: Boolean,
        isTablet: Boolean,
        isCompactLandscape: Boolean,
        onBack: () -> Unit,
        onSave: (name: String, initialScore: Int, targetScore: Int, isLowestWins: Boolean, iconKey: String) -> Unit
    ) {
        var name by remember(presetToEdit) { mutableStateOf(presetToEdit?.name ?: "") }
        var selectedIcon by remember(presetToEdit) {
            mutableStateOf(GamePresetIcon.fromKey(presetToEdit?.iconKey))
        }
        var initialScoreText by remember(presetToEdit) {
            mutableStateOf(presetToEdit?.initialScore?.toString() ?: "0")
        }
        var targetScoreText by remember(presetToEdit) {
            mutableStateOf(
                presetToEdit?.targetScore?.let { if (it > 0) it.toString() else "" } ?: ""
            )
        }
        var isLowestWins by remember(presetToEdit) {
            mutableStateOf(presetToEdit?.isLowestScoreWins ?: false)
        }

        var errorMessage by remember { mutableStateOf<String?>(null) }
        val focusManager = LocalFocusManager.current
        val haptic = LocalHapticFeedback.current

        val errRequired = stringResource(R.string.err_nome_preset_obbligatorio)
        val errDuplicate = stringResource(R.string.err_preset_esistente)

        fun validateAndSave() {
            val cleanName = name.trim()
            if (cleanName.isBlank()) {
                errorMessage = errRequired
                return
            }

            val duplicate = existingPresets.any {
                it.name.equals(cleanName, ignoreCase = true) && it.id != presetToEdit?.id
            }
            if (duplicate) {
                errorMessage = errDuplicate
                return
            }

            val initScore = initialScoreText.toIntOrNull() ?: 0
            val targetScore = (targetScoreText.toIntOrNull() ?: 0).coerceAtLeast(0)
            onSave(cleanName, initScore, targetScore, isLowestWins, selectedIcon.key)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = if (isCompactLandscape) 14.dp else 20.dp,
                    vertical = if (isCompactLandscape) 10.dp else 20.dp
                )
        ) {
            // --------------------------------------------------------------------
            // INTESTAZIONE EDITOR PULITA (Solo Titolo, senza pulsanti ridondanti)
            // --------------------------------------------------------------------
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = if (isCompactLandscape) 8.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AutoResizedText(
                    text = stringResource(
                        if (presetToEdit == null) R.string.titolo_nuovo_preset
                        else R.string.titolo_modifica_preset_gioco
                    ),
                    style = if (isCompactLandscape) {
                        MaterialTheme.typography.titleMedium
                    } else {
                        MaterialTheme.typography.titleLarge
                    },
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                modifier = Modifier.padding(bottom = if (isCompactLandscape) 8.dp else 12.dp)
            )

            // --------------------------------------------------------------------
            // CORPO DEL FORM CON SEZIONI MODULARI (MatchSectionCard)
            // --------------------------------------------------------------------
            val identitySectionTitle = stringResource(R.string.label_nome_preset).removeSuffix(":")
            val rulesSectionTitle = stringResource(R.string.titolo_regole_gioco)

            when {
                isCompactLandscape -> {
                    // 1. SMARTPHONE LANDSCAPE: Due MatchSectionCard compatte affiancate
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MatchSectionCard(
                            title = identitySectionTitle,
                            icon = selectedIcon.icon,
                            compactMode = true,
                            modifier = Modifier.weight(1.05f)
                        ) {
                            PresetNameTextField(
                                name = name,
                                selectedIcon = selectedIcon.icon,
                                onNameChange = {
                                    name = it
                                    errorMessage = null
                                },
                                errorMessage = errorMessage,
                                onNext = { focusManager.moveFocus(FocusDirection.Right) }
                            )

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)
                            )

                            PresetIconSelector(
                                selectedIcon = selectedIcon,
                                tileHeight = 34.dp,
                                spacing = 6.dp,
                                onIconSelected = { icon ->
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    selectedIcon = icon
                                }
                            )
                        }

                        MatchSectionCard(
                            title = rulesSectionTitle,
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            compactMode = true,
                            modifier = Modifier.weight(0.95f)
                        ) {
                            PresetWinningCriterionSelector(
                                isLowestWins = isLowestWins,
                                onCriterionChange = { lowest ->
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    isLowestWins = lowest
                                }
                            )

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PresetInitialScoreTextField(
                                    value = initialScoreText,
                                    onValueChange = { initialScoreText = it },
                                    onNext = { focusManager.moveFocus(FocusDirection.Right) },
                                    modifier = Modifier.weight(1f)
                                )

                                PresetTargetScoreTextField(
                                    value = targetScoreText,
                                    onValueChange = { targetScoreText = it },
                                    onDone = { focusManager.clearFocus() },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                isLandscape && isTablet -> {
                    // 2. TABLET LANDSCAPE: Griglia a 2 colonne con MatchSectionCard bilanciate
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max)
                            .verticalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MatchSectionCard(
                            title = identitySectionTitle,
                            icon = selectedIcon.icon,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            PresetNameTextField(
                                name = name,
                                selectedIcon = selectedIcon.icon,
                                onNameChange = {
                                    name = it
                                    errorMessage = null
                                },
                                errorMessage = errorMessage,
                                onNext = { focusManager.moveFocus(FocusDirection.Right) }
                            )

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 10.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)
                            )

                            PresetIconSelector(
                                selectedIcon = selectedIcon,
                                tileHeight = 42.dp,
                                spacing = 8.dp,
                                onIconSelected = { icon ->
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    selectedIcon = icon
                                }
                            )
                        }

                        MatchSectionCard(
                            title = rulesSectionTitle,
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            PresetWinningCriterionSelector(
                                isLowestWins = isLowestWins,
                                onCriterionChange = { lowest ->
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    isLowestWins = lowest
                                }
                            )

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 10.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)
                            )

                            PresetInitialScoreTextField(
                                value = initialScoreText,
                                onValueChange = { initialScoreText = it },
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            PresetTargetScoreTextField(
                                value = targetScoreText,
                                onValueChange = { targetScoreText = it },
                                onDone = { focusManager.clearFocus() }
                            )
                        }
                    }
                }

                else -> {
                    // 3. PORTRAIT (SMARTPHONE E TABLET): Sezioni ordinate verticalmente come in Nuova Sfida
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MatchSectionCard(
                            title = identitySectionTitle,
                            icon = selectedIcon.icon,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            PresetNameTextField(
                                name = name,
                                selectedIcon = selectedIcon.icon,
                                onNameChange = {
                                    name = it
                                    errorMessage = null
                                },
                                errorMessage = errorMessage,
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            )

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 12.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)
                            )

                            PresetIconSelector(
                                selectedIcon = selectedIcon,
                                tileHeight = 42.dp,
                                spacing = 8.dp,
                                onIconSelected = { icon ->
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    selectedIcon = icon
                                }
                            )
                        }

                        MatchSectionCard(
                            title = rulesSectionTitle,
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            PresetWinningCriterionSelector(
                                isLowestWins = isLowestWins,
                                onCriterionChange = { lowest ->
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    isLowestWins = lowest
                                }
                            )

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 12.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)
                            )

                            PresetInitialScoreTextField(
                                value = initialScoreText,
                                onValueChange = { initialScoreText = it },
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            PresetTargetScoreTextField(
                                value = targetScoreText,
                                onValueChange = { targetScoreText = it },
                                onDone = { focusManager.clearFocus() }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                modifier = Modifier.padding(
                    top = if (isCompactLandscape) 8.dp else 12.dp,
                    bottom = if (isCompactLandscape) 8.dp else 12.dp
                )
            )

            // --------------------------------------------------------------------
            // FOOTER EDITOR: INDIETRO + SALVA
            // --------------------------------------------------------------------
            val footerButtonHeight = if (isCompactLandscape) 42.dp else 50.dp
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier
                        .weight(1f)
                        .height(footerButtonHeight),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    AutoResizedText(
                        text = stringResource(R.string.btn_indietro),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = {
                        focusManager.clearFocus()
                        validateAndSave()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(footerButtonHeight),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    AutoResizedText(
                        text = stringResource(R.string.btn_salva),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }

    /**
     * ====================================================================
     * SELETTORE ICONA DEL PRESET (GRIGLIA 2x6)
     * ====================================================================
     */
    @Composable
    private fun PresetIconSelector(
        selectedIcon: GamePresetIcon,
        onIconSelected: (GamePresetIcon) -> Unit,
        tileHeight: Dp = 42.dp,
        spacing: Dp = 8.dp
    ) {
        val rows = remember { GamePresetIcon.entries.chunked(6) }

        Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
            AutoResizedText(
                text = stringResource(R.string.label_icona_preset).removeSuffix(":"),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                modifier = Modifier.padding(start = 2.dp)
            )

            Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
                rows.forEach { rowIcons ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing)
                    ) {
                        rowIcons.forEach { presetIcon ->
                            val isSelected = presetIcon == selectedIcon
                            val containerColor by animateColorAsState(
                                targetValue = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                },
                                animationSpec = tween(180),
                                label = "iconTileBg"
                            )
                            val iconTint by animateColorAsState(
                                targetValue = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                animationSpec = tween(180),
                                label = "iconTileTint"
                            )

                            Surface(
                                onClick = { onIconSelected(presetIcon) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(tileHeight),
                                shape = RoundedCornerShape(12.dp),
                                color = containerColor,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    }
                                )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = presetIcon.icon,
                                        contentDescription = stringResource(R.string.desc_icona_preset),
                                        tint = iconTint,
                                        modifier = Modifier.size(if (tileHeight < 38.dp) 18.dp else 20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * ====================================================================
     * CAMPI RIUTILIZZABILI DELL'EDITOR PRESET
     * ====================================================================
     */
    @Composable
    private fun PresetNameTextField(
        name: String,
        selectedIcon: ImageVector,
        onNameChange: (String) -> Unit,
        errorMessage: String?,
        onNext: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = {
                AutoResizedText(
                    text = stringResource(R.string.label_nome_preset),
                    maxLines = 1
                )
            },
            placeholder = {
                AutoResizedText(
                    text = stringResource(R.string.hint_nome_preset),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    maxLines = 1
                )
            },
            leadingIcon = {
                val iconColor = if (errorMessage != null) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                }
                Icon(
                    imageVector = selectedIcon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = if (name.isNotEmpty()) {
                {
                    ClearInputTrailingButton(onClear = { onNameChange("") })
                }
            } else null,
            isError = errorMessage != null,
            supportingText = errorMessage?.let {
                {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(onNext = { onNext() }),
            modifier = modifier.fillMaxWidth()
        )
    }

    @Composable
    private fun PresetInitialScoreTextField(
        value: String,
        onValueChange: (String) -> Unit,
        onNext: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = { input ->
                if (input.isEmpty() || input == "-" || input.toIntOrNull() != null) {
                    onValueChange(input)
                }
            },
            label = {
                AutoResizedText(
                    text = stringResource(R.string.label_punti_iniziali_preset),
                    maxLines = 1
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Flag,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = if (value.isNotEmpty() && value != "0") {
                {
                    ClearInputTrailingButton(onClear = { onValueChange("0") })
                }
            } else null,
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(onNext = { onNext() }),
            modifier = modifier.fillMaxWidth()
        )
    }

    @Composable
    private fun PresetTargetScoreTextField(
        value: String,
        onValueChange: (String) -> Unit,
        onDone: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        // Riscontro visivo coerente con GameRulesSectionContent quando il traguardo è attivo (> 0)
        val isTargetScoreActive = (value.toIntOrNull() ?: 0) > 0

        OutlinedTextField(
            value = value,
            onValueChange = { input ->
                if (input.isEmpty() || (input.toIntOrNull() != null && !input.startsWith("-"))) {
                    onValueChange(input)
                }
            },
            label = {
                AutoResizedText(
                    text = stringResource(R.string.label_traguardo_preset),
                    maxLines = 1
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = if (value.isNotEmpty()) {
                {
                    ClearInputTrailingButton(onClear = { onValueChange("") })
                }
            } else null,
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = if (isTargetScoreActive) {
                OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.14f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.50f),
                    focusedLabelColor = MaterialTheme.colorScheme.primary,
                    unfocusedLabelColor = MaterialTheme.colorScheme.primary
                )
            } else {
                OutlinedTextFieldDefaults.colors()
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = modifier.fillMaxWidth()
        )
    }

    @Composable
    private fun PresetWinningCriterionSelector(
        isLowestWins: Boolean,
        onCriterionChange: (Boolean) -> Unit
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AutoResizedText(
                text = stringResource(R.string.label_criterio_vittoria).removeSuffix(":"),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                modifier = Modifier.padding(start = 2.dp)
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !isLowestWins,
                    onClick = { onCriterionChange(false) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                ) {
                    AutoResizedText(
                        text = stringResource(R.string.opt_piu_alto),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                SegmentedButton(
                    selected = isLowestWins,
                    onClick = { onCriterionChange(true) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.TrendingDown,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                ) {
                    AutoResizedText(
                        text = stringResource(R.string.opt_piu_basso),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }

    /**
     * ====================================================================
     * CARD DEL SINGOLO PRESET NELLA LISTA
     * ====================================================================
     * Utilizza `AutoResizedText` sia per il titolo della card che per le informazioni
     * interne, garantendo un adattamento tipografico dinamico e fluido.
     * Usa `MaterialTheme.colorScheme.surface` per staccarsi nettamente dal tavolo
     * esterno `surfaceVariant` (stesso schema cromatico di MatchHistoryCard).
     *
     * LAYOUT COMPATTO A DUE RIGHE:
     * - Riga 1: Icona del gioco + Nome preset + Pulsanti Modifica ed Elimina.
     * - Riga 2: I tre indicatori essenziali (punti iniziali, criterio di vittoria,
     *   traguardo) resi come semplice icona + valore senza bordo né sfondo, affiancati
     *   sulla stessa riga al pulsante "Applica" che risalta come unica azione principale.
     */
    @Composable
    private fun GamePresetCard(
        preset: GamePreset,
        isCompact: Boolean = false,
        onApply: () -> Unit,
        onEdit: () -> Unit,
        onDelete: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        val presetIcon = remember(preset.iconKey) {
            GamePresetIcon.fromKey(preset.iconKey).icon
        }
        val cellHeight = if (isCompact) 32.dp else 36.dp

        Card(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(if (isCompact) 14.dp else 18.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (isCompact) 10.dp else 14.dp),
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp)
            ) {
                // RIGA 1: Icona preset + Titolo + Azioni secondarie (Modifica / Elimina)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            modifier = Modifier.size(cellHeight),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = presetIcon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(if (isCompact) 17.dp else 19.dp)
                                )
                            }
                        }

                        // Titolo della card con AutoResizedText per adattarsi dinamicamente
                        AutoResizedText(
                            text = preset.name,
                            style = if (isCompact) {
                                MaterialTheme.typography.titleSmall
                            } else {
                                MaterialTheme.typography.titleMedium
                            },
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }

                    RoundedSquareIconButton(
                        icon = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.desc_modifica_icon),
                        tint = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                        buttonSize = cellHeight,
                        onClick = onEdit
                    )

                    RoundedSquareIconButton(
                        icon = Icons.Default.DeleteOutline,
                        contentDescription = stringResource(R.string.desc_elimina_icon),
                        tint = MaterialTheme.colorScheme.error,
                        containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                        borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.28f),
                        buttonSize = cellHeight,
                        onClick = onDelete
                    )
                }

                // RIGA 2: Indicatori testuali essenziali (senza bordo/sfondo) + Pulsante Applica
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Gruppo dei 3 parametri principali affiancati che occupa lo spazio residuo a sinistra
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 1. Punti iniziali: icona bandierina + valore numerico
                        PresetDetailBadge(
                            icon = Icons.Default.Flag,
                            text = "${preset.initialScore}",
                            isCompact = isCompact
                        )

                        // 2. Criterio di vittoria: freccia su/giù + testo compatto ("Più alto" / "Più basso")
                        // weight(1f, fill = false) permette al testo di adattarsi su schermi stretti senza comprimere i numeri
                        PresetDetailBadge(
                            icon = if (preset.isLowestScoreWins) {
                                Icons.AutoMirrored.Filled.TrendingDown
                            } else {
                                Icons.AutoMirrored.Filled.TrendingUp
                            },
                            text = if (preset.isLowestScoreWins) {
                                stringResource(R.string.opt_piu_basso)
                            } else {
                                stringResource(R.string.opt_piu_alto)
                            },
                            iconTint = if (preset.isLowestScoreWins) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            isCompact = isCompact,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        // 3. Traguardo: icona trofeo + punteggio obiettivo (oppure "—" se disattivato)
                        PresetDetailBadge(
                            icon = Icons.Default.EmojiEvents,
                            text = if (preset.targetScore > 0) "${preset.targetScore}" else "—",
                            isCompact = isCompact
                        )
                    }

                    // Pulsante principale Applica: unico elemento pieno sulla riga per massima chiarezza visiva
                    Button(
                        onClick = onApply,
                        shape = RoundedCornerShape(12.dp),
                        // Rimuoviamo l'elevation per evitare layer d'ombra ripetuti in lista scorrevole
                        elevation = null,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier.height(cellHeight)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        AutoResizedText(
                            text = stringResource(R.string.btn_applica_preset),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    /**
     * Indicatore inline minimalista (senza sfondo né bordo) per i parametri del preset,
     * progettato per non essere confuso con un pulsante interattivo.
     */
    @Composable
    private fun PresetDetailBadge(
        icon: ImageVector,
        text: String,
        modifier: Modifier = Modifier,
        isCompact: Boolean = false,
        iconTint: Color = MaterialTheme.colorScheme.primary
    ) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(if (isCompact) 14.dp else 16.dp)
            )
            // Informazione testuale con AutoResizedText per adattarsi dinamicamente
            AutoResizedText(
                text = text,
                style = if (isCompact) {
                    MaterialTheme.typography.labelSmall
                } else {
                    MaterialTheme.typography.labelMedium
                },
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }

    @Composable
    private fun GamePresetEmptyState(
        isCompact: Boolean,
        modifier: Modifier = Modifier
    ) {
        Card(
            modifier = modifier,
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = if (isCompact) 14.dp else 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp)
            ) {
                Surface(
                    modifier = Modifier.size(if (isCompact) 42.dp else 64.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Extension,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(if (isCompact) 22.dp else 32.dp)
                        )
                    }
                }

                AutoResizedText(
                    text = stringResource(R.string.msg_nessun_preset),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )

                Text(
                    text = stringResource(R.string.desc_nessun_preset),
                    style = if (isCompact) {
                        MaterialTheme.typography.bodySmall
                    } else {
                        MaterialTheme.typography.bodyMedium
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(0.92f)
                )
            }
        }
    }

    @Composable
    private fun GamePresetNoSearchResults(
        modifier: Modifier = Modifier
    ) {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.SearchOff,
                contentDescription = null,
                modifier = Modifier.size(44.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
            )
            AutoResizedText(
                text = stringResource(R.string.titolo_nessun_risultato),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }