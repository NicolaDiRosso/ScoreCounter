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
    import androidx.compose.foundation.horizontalScroll
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.lazy.LazyColumn
    import androidx.compose.foundation.lazy.items
    import androidx.compose.foundation.lazy.LazyRow
    import androidx.compose.foundation.lazy.items
    import androidx.compose.foundation.lazy.rememberLazyListState
    import androidx.compose.foundation.rememberScrollState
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
    import androidx.compose.ui.text.style.TextOverflow
    import androidx.compose.ui.unit.Dp
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.window.Dialog
    import androidx.compose.ui.window.DialogProperties
    import com.n380.scorecounter.R
    import com.n380.scorecounter.model.FavoritePlayer
    import com.n380.scorecounter.model.GamePreset
    import com.n380.scorecounter.ui.common.AnimatedSelectableChip
    import com.n380.scorecounter.ui.common.AnimatedSelectableSurface
    import com.n380.scorecounter.ui.common.AppSnackbarHost
    import com.n380.scorecounter.ui.common.AutoResizedText
    import com.n380.scorecounter.ui.common.FadedRightEdgeWrapper
    import com.n380.scorecounter.ui.common.RoundedSquareIconButton
    import com.n380.scorecounter.ui.common.ScoreCounterTimePickerPage
    import com.n380.scorecounter.ui.common.TonalActionPill
    import com.n380.scorecounter.ui.home.HistorySearchBar
    import com.n380.scorecounter.viewmodel.MatchViewModel
    import java.util.Locale
    import kotlinx.coroutines.launch

    /**
     * ====================================================================
     * PAGINE INTERNE DEL DIALOG PRESET DI GIOCO
     * ====================================================================
     */
    internal enum class PresetDialogPage {
        LIST,
        EDITOR
    }

    internal const val PRESET_CARD_CONTENT_TYPE = "game_preset_card"

    /**
     * ====================================================================
     * EVENTO DI RIPRISTINO PRESET (PER SCORRIMENTO AUTOMATICO DOPO UNDO)
     * ====================================================================
     */
    internal data class RestoredPresetScrollEvent(
        val presetId: String,
        val fallbackIndex: Int,
        val timestamp: Long = System.nanoTime()
    )

    /**
     * ====================================================================
     * CATALOGO ICONE A TEMA GIOCO PER I PRESET
     * ====================================================================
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
     * Orchestratore principale:
     * - Gestisce stato, ricerca, creazione/modifica e Snackbar Undo.
     * - Calibra le proporzioni del Dialog su Smartphone e Tablet (Portrait e Landscape).
     * - Delega i layout orizzontali a `GamePresetDialogLandscape.kt`.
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
        var restoredScrollEvent by remember { mutableStateOf<RestoredPresetScrollEvent?>(null) }

        val haptic = LocalHapticFeedback.current
        val coroutineScope = rememberCoroutineScope()
        val dialogSnackbarHostState = remember { SnackbarHostState() }

        val configuration = LocalConfiguration.current
        val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val isTablet = configuration.smallestScreenWidthDp >= 600
        val isCompactLandscape = isLandscape && !isTablet

        val allPresets by remember {
            derivedStateOf { viewModel.gamePresets.toList() }
        }

        val favoritePlayers by remember {
            derivedStateOf { viewModel.favoritePlayers.toList() }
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

        // Dimensionamento responsivo calibrato per Smartphone e Tablet senza riempire l'intero schermo
        val dialogModifier = when {
            isCompactLandscape -> {
                Modifier
                    .widthIn(max = 880.dp)
                    .fillMaxWidth(0.95f)
                    .fillMaxHeight(0.92f)
            }
            isTablet && isLandscape -> {
                Modifier
                    .widthIn(max = 1040.dp)
                    .fillMaxWidth(0.88f)
                    .heightIn(min = 560.dp, max = 720.dp)
                    .fillMaxHeight(0.84f)
            }
            isTablet -> {
                Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth(0.84f)
                    .heightIn(min = 600.dp, max = 880.dp)
                    .fillMaxHeight(0.82f)
            }
            else -> {
                Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(0.94f)
                    .fillMaxHeight(0.84f)
            }
        }

        val handleDismiss: () -> Unit = {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            onDismiss()
        }

        val handleResetPresets: () -> Unit = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            viewModel.resetGamePreset()
            onPresetReset()
            onDismiss()
        }

        val handleCreateNew: () -> Unit = {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            presetToEdit = null
            currentPage = PresetDialogPage.EDITOR
        }

        val handleApplyPreset: (GamePreset) -> Unit = { preset ->
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            viewModel.applyGamePreset(preset)
            onPresetApplied()
            onDismiss()
        }

        val handleEditPreset: (GamePreset) -> Unit = { preset ->
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            presetToEdit = preset
            currentPage = PresetDialogPage.EDITOR
        }

        val handleDeletePreset: (GamePreset) -> Unit = { preset ->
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
                    restoredScrollEvent = RestoredPresetScrollEvent(
                        presetId = preset.id,
                        fallbackIndex = originalIndex
                    )
                }
            }
        }

        val handleSavePreset: (String, Int, Int, Boolean, Long?, List<String>, String) -> Unit =
            { name, initScore, targetScore, isLowestWins, maxDurationSecs, quickPlayerNames, iconKey ->
                val success = if (presetToEdit == null) {
                    viewModel.addGamePreset(
                        name = name,
                        initialScore = initScore,
                        targetScore = targetScore,
                        isLowestScoreWins = isLowestWins,
                        maxDurationSeconds = maxDurationSecs,
                        quickPlayerNames = quickPlayerNames,
                        iconKey = iconKey
                    )
                } else {
                    viewModel.editGamePreset(
                        id = presetToEdit!!.id,
                        name = name,
                        initialScore = initScore,
                        targetScore = targetScore,
                        isLowestScoreWins = isLowestWins,
                        maxDurationSeconds = maxDurationSecs,
                        quickPlayerNames = quickPlayerNames,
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

        Dialog(
            onDismissRequest = onDismiss,
            // 🧠 PROTEZIONE CHIUSURA ACCIDENTALE:
            // `dismissOnClickOutside = false` impedisce la chiusura involontaria del dialogo se l'utente tocca per sbaglio lo sfondo scuro.
            // Il dialogo si chiude esclusivamente con il pulsante "Chiudi" o tramite la gesture/tasto "Indietro" di sistema.
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnClickOutside = false
            )
        ) {
            Surface(
                modifier = dialogModifier,
                shape = RoundedCornerShape(24.dp),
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
                                if (isLandscape) {
                                    GamePresetLandscapeListContent(
                                        presets = allPresets,
                                        filteredPresets = filteredPresets,
                                        searchQuery = searchQuery,
                                        onSearchQueryChange = { searchQuery = it },
                                        restoredScrollEvent = restoredScrollEvent,
                                        isCompactLandscape = isCompactLandscape,
                                        onDismiss = handleDismiss,
                                        onResetPresets = handleResetPresets,
                                        onCreateNew = handleCreateNew,
                                        onApplyPreset = handleApplyPreset,
                                        onEditPreset = handleEditPreset,
                                        onDeletePreset = handleDeletePreset
                                    )
                                } else {
                                    GamePresetPortraitListContent(
                                        presets = allPresets,
                                        filteredPresets = filteredPresets,
                                        searchQuery = searchQuery,
                                        onSearchQueryChange = { searchQuery = it },
                                        restoredScrollEvent = restoredScrollEvent,
                                        isTablet = isTablet,
                                        onDismiss = handleDismiss,
                                        onResetPresets = handleResetPresets,
                                        onCreateNew = handleCreateNew,
                                        onApplyPreset = handleApplyPreset,
                                        onEditPreset = handleEditPreset,
                                        onDeletePreset = handleDeletePreset
                                    )
                                }
                            }

                            PresetDialogPage.EDITOR -> {
                                if (isLandscape) {
                                    GamePresetLandscapeEditorContent(
                                        presetToEdit = presetToEdit,
                                        existingPresets = allPresets,
                                        favoritePlayers = favoritePlayers,
                                        isCompactLandscape = isCompactLandscape,
                                        onBack = {
                                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                            currentPage = PresetDialogPage.LIST
                                            presetToEdit = null
                                        },
                                        onSave = handleSavePreset
                                    )
                                } else {
                                    GamePresetPortraitEditorContent(
                                        presetToEdit = presetToEdit,
                                        existingPresets = allPresets,
                                        favoritePlayers = favoritePlayers,
                                        isTablet = isTablet,
                                        onBack = {
                                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                            currentPage = PresetDialogPage.LIST
                                            presetToEdit = null
                                        },
                                        onSave = handleSavePreset
                                    )
                                }
                            }
                        }
                    }

                    AppSnackbarHost(
                        hostState = dialogSnackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(
                                bottom = if (isCompactLandscape) 12.dp else 76.dp,
                                start = 16.dp,
                                end = 16.dp
                            )
                    )
                }
            }
        }
    }

    /**
     * ====================================================================
     * PAGINA 1 (PORTRAIT): ELENCO DEI PRESET (SMARTPHONE & TABLET)
     * ====================================================================
     */
    @Composable
    private fun GamePresetPortraitListContent(
        presets: List<GamePreset>,
        filteredPresets: List<GamePreset>,
        searchQuery: String,
        onSearchQueryChange: (String) -> Unit,
        restoredScrollEvent: RestoredPresetScrollEvent?,
        isTablet: Boolean,
        onDismiss: () -> Unit,
        onResetPresets: () -> Unit,
        onCreateNew: () -> Unit,
        onApplyPreset: (GamePreset) -> Unit,
        onEditPreset: (GamePreset) -> Unit,
        onDeletePreset: (GamePreset) -> Unit
    ) {
        val listState = rememberLazyListState()
        val focusManager = LocalFocusManager.current
        val haptic = LocalHapticFeedback.current
        val outerPadding = if (isTablet) 24.dp else 20.dp

        LaunchedEffect(restoredScrollEvent) {
            val event = restoredScrollEvent ?: return@LaunchedEffect
            if (filteredPresets.isEmpty()) return@LaunchedEffect

            val maxIndex = (filteredPresets.size - 1).coerceAtLeast(0)
            val targetIndex = filteredPresets.indexOfFirst { it.id == event.presetId }
                .takeIf { it >= 0 }
                ?: event.fallbackIndex.coerceIn(0, maxIndex)

            if (targetIndex <= listState.firstVisibleItemIndex) {
                listState.animateScrollToItem(targetIndex)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { focusManager.clearFocus() })
                }
                .padding(outerPadding)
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
                    modifier = Modifier.size(if (isTablet) 30.dp else 28.dp)
                )

                AutoResizedText(
                    text = stringResource(R.string.titolo_preset_gioco),
                    style = if (isTablet) {
                        MaterialTheme.typography.headlineSmall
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
                modifier = Modifier.padding(bottom = 12.dp)
            )

            if (presets.isNotEmpty()) {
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

                    else -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(if (isTablet) 12.dp else 10.dp),
                            contentPadding = PaddingValues(bottom = 4.dp)
                        ) {
                            items(
                                items = filteredPresets,
                                key = { it.id },
                                contentType = { PRESET_CARD_CONTENT_TYPE }
                            ) { preset ->
                                GamePresetCard(
                                    preset = preset,
                                    isCompact = false,
                                    onApply = { onApplyPreset(preset) },
                                    onEdit = { onEditPreset(preset) },
                                    onDelete = { onDeletePreset(preset) },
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

            val footerHeight = if (isTablet) 54.dp else 50.dp
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(footerHeight),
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
                        .height(footerHeight),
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

    /**
     * ====================================================================
     * PAGINA 2 (PORTRAIT): CREAZIONE / MODIFICA PRESET (SMARTPHONE & TABLET)
     * ====================================================================
     */
    @Composable
    private fun GamePresetPortraitEditorContent(
        presetToEdit: GamePreset?,
        existingPresets: List<GamePreset>,
        favoritePlayers: List<FavoritePlayer>,
        isTablet: Boolean,
        onBack: () -> Unit,
        onSave: (name: String, initialScore: Int, targetScore: Int, isLowestWins: Boolean, maxDurationSeconds: Long?, quickPlayerNames: List<String>, iconKey: String) -> Unit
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
        var maxDurationSeconds by remember(presetToEdit) {
            mutableStateOf<Long?>(presetToEdit?.maxDurationSeconds?.let { if (it > 0L) it else null })
        }
        var showMaxDurationPicker by remember { mutableStateOf(false) }

        val selectedQuickPlayers = remember(presetToEdit) {
            mutableStateListOf<String>().apply {
                addAll(presetToEdit?.quickPlayerNames.orEmpty())
            }
        }

        var errorMessage by remember { mutableStateOf<String?>(null) }
        val focusManager = LocalFocusManager.current
        val haptic = LocalHapticFeedback.current
        val outerPadding = if (isTablet) 24.dp else 20.dp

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
            val normDuration = if (maxDurationSeconds != null && maxDurationSeconds!! > 0L) maxDurationSeconds else null
            onSave(cleanName, initScore, targetScore, isLowestWins, normDuration, selectedQuickPlayers.toList(), selectedIcon.key)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(outerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AutoResizedText(
                    text = stringResource(
                        if (presetToEdit == null) R.string.titolo_nuovo_preset
                        else R.string.titolo_modifica_preset_gioco
                    ),
                    style = if (isTablet) {
                        MaterialTheme.typography.headlineSmall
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
                modifier = Modifier.padding(bottom = 12.dp)
            )

            val identitySectionTitle = stringResource(R.string.label_nome_preset).removeSuffix(":")
            val rulesSectionTitle = stringResource(R.string.titolo_regole_gioco)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(if (isTablet) 14.dp else 10.dp)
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
                        tileHeight = if (isTablet) 46.dp else 42.dp,
                        spacing = if (isTablet) 10.dp else 8.dp,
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PresetTargetScoreTextField(
                            value = targetScoreText,
                            onValueChange = { targetScoreText = it },
                            onDone = { focusManager.clearFocus() },
                            modifier = Modifier.weight(1.15f)
                        )

                        val isMaxDurationActive = (maxDurationSeconds ?: 0L) > 0L
                        val formattedDurationText = remember(maxDurationSeconds) {
                            maxDurationSeconds?.let { totalSecs ->
                                val hrs = (totalSecs / 3600).toInt()
                                val mins = ((totalSecs % 3600) / 60).toInt()
                                if (hrs > 0) String.format(java.util.Locale.getDefault(), "%dh %02dm", hrs, mins)
                                else String.format(java.util.Locale.getDefault(), "%d min", mins)
                            } ?: ""
                        }

                        AnimatedSelectableSurface(
                            isSelected = isMaxDurationActive,
                            onClick = {
                                focusManager.clearFocus()
                                showMaxDurationPicker = true
                            },
                            shapeRadius = 20.dp,
                            selectedScale = 1.02f,
                            modifier = Modifier
                                .weight(1f)
                                .padding(top = 8.dp)
                                .height(56.dp)
                        ) { contentColor ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = if (isMaxDurationActive) Arrangement.Start else Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Alarm,
                                    contentDescription = null,
                                    tint = contentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                AutoResizedText(
                                    text = if (isMaxDurationActive) formattedDurationText else stringResource(R.string.label_durata_max_partita),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isMaxDurationActive) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = contentColor
                                )
                                if (isMaxDurationActive) {
                                    Spacer(modifier = Modifier.weight(1f))
                                    ClearInputTrailingButton(
                                        onClear = {
                                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                            maxDurationSeconds = null
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (showMaxDurationPicker) {
                        val initialSecs = maxDurationSeconds ?: 0L
                        val initHour = (initialSecs / 3600).toInt()
                        val initMin = ((initialSecs % 3600) / 60).toInt()

                        Dialog(
                            onDismissRequest = { showMaxDurationPicker = false },
                            properties = DialogProperties(usePlatformDefaultWidth = false)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth(0.92f)
                                    .widthIn(max = 440.dp)
                                    .padding(16.dp),
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            ) {
                                ScoreCounterTimePickerPage(
                                    title = stringResource(R.string.label_durata_max_partita),
                                    initialHour = initHour,
                                    initialMinute = initMin,
                                    isEndBound = false,
                                    onBack = { showMaxDurationPicker = false },
                                    onConfirmTime = { hour, minute ->
                                        val totalSecs = (hour * 3600L) + (minute * 60L)
                                        maxDurationSeconds = if (totalSecs > 0L) totalSecs else null
                                        showMaxDurationPicker = false
                                    },
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }
                }

                // MACRO-BLOCCO 3: GIOCATORI RAPIDI PREIMPOSTABILI NEL PRESET
                PresetQuickPlayersCard(
                    favoritePlayers = favoritePlayers,
                    selectedPlayerNames = selectedQuickPlayers.toList(),
                    onTogglePlayer = { pName ->
                        val existingIdx = selectedQuickPlayers.indexOfFirst { it.equals(pName, ignoreCase = true) }
                        if (existingIdx >= 0) {
                            selectedQuickPlayers.removeAt(existingIdx)
                        } else {
                            selectedQuickPlayers.add(pName)
                        }
                    },
                    onClearAll = { selectedQuickPlayers.clear() },
                    compactMode = false,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                modifier = Modifier.padding(top = 12.dp, bottom = 12.dp)
            )

            val footerButtonHeight = if (isTablet) 54.dp else 50.dp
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

    // ====================================================================
    // COMPONENTI CONDIVISI TRA PORTRAIT E LANDSCAPE
    // ====================================================================

    /**
     * Card dedicata ai giocatori rapidi preimpostabili nel preset.
     * Riutilizza MatchSectionCard, ParticipantsCounterBadge, TonalActionPill e AnimatedSelectableChip.
     */
    @Composable
    internal fun PresetQuickPlayersCard(
        favoritePlayers: List<FavoritePlayer>,
        selectedPlayerNames: List<String>,
        onTogglePlayer: (String) -> Unit,
        onClearAll: () -> Unit,
        compactMode: Boolean = false,
        modifier: Modifier = Modifier
    ) {
        val haptic = LocalHapticFeedback.current

        data class PresetQuickPlayerChipItem(
            val name: String,
            val color: Color?,
            val isSelected: Boolean
        )

        val quickPlayerChipItems = remember(favoritePlayers, selectedPlayerNames) {
            val favItems = favoritePlayers.map { fav ->
                val isSelected = selectedPlayerNames.any { it.equals(fav.name, ignoreCase = true) }
                val color = fav.color?.let { Color(it) }
                PresetQuickPlayerChipItem(fav.name, color, isSelected)
            }
            val orphanNames = selectedPlayerNames.filter { sel ->
                favoritePlayers.none { it.name.equals(sel, ignoreCase = true) }
            }.map { sel ->
                PresetQuickPlayerChipItem(sel, null, isSelected = true)
            }
            (favItems + orphanNames).distinctBy { it.name.lowercase(Locale.ROOT) }
        }

        MatchSectionCard(
            title = stringResource(R.string.label_giocatori_rapidi).removeSuffix(":"),
            icon = Icons.Default.Group,
            compactMode = compactMode,
            modifier = modifier,
            trailingHeaderContent = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ParticipantsCounterBadge(count = selectedPlayerNames.size)

                    if (selectedPlayerNames.isNotEmpty()) {
                        TonalActionPill(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onClearAll()
                            },
                            containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                            borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.RestartAlt,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = MaterialTheme.colorScheme.error
                            )
                            AutoResizedText(
                                text = stringResource(R.string.btn_azzera),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        ) {
            if (quickPlayerChipItems.isEmpty()) {
                Text(
                    text = stringResource(R.string.msg_nessun_giocatore_rapido),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    modifier = Modifier.padding(vertical = 4.dp, horizontal = 2.dp)
                )
            } else {
                FadedRightEdgeWrapper(modifier = Modifier.fillMaxWidth()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(start = 6.dp, end = 36.dp)
                    ) {
                        items(quickPlayerChipItems, key = { it.name.lowercase(Locale.ROOT) }) { item ->
                            AnimatedSelectableChip(
                                text = item.name,
                                isSelected = item.isSelected,
                                customColor = item.color,
                                onClick = { onTogglePlayer(item.name) }
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    internal fun PresetResetPill(
        onClick: () -> Unit,
        isCompact: Boolean = false,
        fillWidth: Boolean = false,
        modifier: Modifier = Modifier
    ) {
        Surface(
            onClick = onClick,
            modifier = modifier
                .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                .then(if (isCompact) Modifier.height(40.dp) else Modifier),
            shape = RoundedCornerShape(if (isCompact) 14.dp else 12.dp),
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
                horizontalArrangement = Arrangement.spacedBy(
                    space = 5.dp,
                    alignment = Alignment.CenterHorizontally
                )
            ) {
                Icon(
                    imageVector = Icons.Default.RestartAlt,
                    contentDescription = stringResource(R.string.desc_reset_preset),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(if (isCompact) 16.dp else 16.dp)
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

    @Composable
    internal fun PresetIconSelector(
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

    @Composable
    internal fun PresetNameTextField(
        name: String,
        selectedIcon: ImageVector,
        onNameChange: (String) -> Unit,
        errorMessage: String?,
        onNext: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { input ->
                onNameChange(
                    com.n380.scorecounter.model.InputLimits.clamp(
                        input,
                        com.n380.scorecounter.model.InputLimits.MAX_PRESET_NAME_LENGTH
                    )
                )
            },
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
    internal fun PresetInitialScoreTextField(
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
    internal fun PresetTargetScoreTextField(
        value: String,
        onValueChange: (String) -> Unit,
        onDone: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        val isTargetScoreActive = (value.toIntOrNull() ?: 0) > 0

        OutlinedTextField(
            value = value,
            onValueChange = { input ->
                if (input.isEmpty() || (input.length <= com.n380.scorecounter.model.InputLimits.MAX_TARGET_SCORE_DIGITS && input.toIntOrNull() != null && !input.startsWith("-"))) {
                    onValueChange(input)
                }
            },
            label = {
                AutoResizedText(
                    text = stringResource(R.string.hint_traguardo),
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
    internal fun PresetWinningCriterionSelector(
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

    @Composable
    internal fun GamePresetCard(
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PresetDetailBadge(
                            icon = Icons.Default.Flag,
                            text = "${preset.initialScore}",
                            isCompact = isCompact
                        )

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

                        PresetDetailBadge(
                            icon = Icons.Default.EmojiEvents,
                            text = if (preset.targetScore > 0) "${preset.targetScore}" else "—",
                            isCompact = isCompact
                        )

                        if (preset.maxDurationSeconds != null && preset.maxDurationSeconds > 0L) {
                            val hrs = (preset.maxDurationSeconds / 3600).toInt()
                            val mins = ((preset.maxDurationSeconds % 3600) / 60).toInt()
                            val durationText = if (hrs > 0) {
                                String.format(java.util.Locale.getDefault(), "%dh %02dm", hrs, mins)
                            } else {
                                String.format(java.util.Locale.getDefault(), "%d min", mins)
                            }

                            PresetDetailBadge(
                                icon = Icons.Filled.Alarm,
                                text = durationText,
                                isCompact = isCompact
                            )
                        }
                    }

                    Button(
                        onClick = onApply,
                        shape = RoundedCornerShape(12.dp),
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

                val quickNames = remember(preset.quickPlayerNames) {
                    preset.quickPlayerNames.orEmpty().filter { it.isNotBlank() }
                }
                if (quickNames.isNotEmpty()) {
                    HorizontalDivider(
                        modifier = Modifier.padding(top = if (isCompact) 2.dp else 4.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Group,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(if (isCompact) 14.dp else 16.dp)
                        )
                        ParticipantsCounterBadge(count = quickNames.size)

                        FadedRightEdgeWrapper(
                            fadeColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(end = 28.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = quickNames.joinToString(", "),
                                    style = if (isCompact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    internal fun PresetDetailBadge(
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
    internal fun GamePresetEmptyState(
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
    internal fun GamePresetNoSearchResults(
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