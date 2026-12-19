    package com.n380.scorecounter.ui.creatematch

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
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.foundation.verticalScroll
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.automirrored.filled.ArrowBack
    import androidx.compose.material.icons.automirrored.filled.MenuBook
    import androidx.compose.material.icons.filled.*
    import androidx.compose.material3.*
    import androidx.compose.runtime.*
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.focus.FocusDirection
    import androidx.compose.ui.input.pointer.pointerInput
    import androidx.compose.ui.platform.LocalFocusManager
    import androidx.compose.ui.platform.LocalHapticFeedback
    import androidx.compose.ui.hapticfeedback.HapticFeedbackType
    import androidx.compose.ui.res.stringResource
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.window.Dialog
    import androidx.compose.ui.window.DialogProperties
    import com.n380.scorecounter.R
    import com.n380.scorecounter.model.GamePreset
    import com.n380.scorecounter.ui.common.AnimatedSelectableSurface
    import com.n380.scorecounter.ui.common.AutoResizedText
    import com.n380.scorecounter.ui.common.ScoreCounterTimePickerPage
    import com.n380.scorecounter.ui.home.HistorySearchBar

    /**
     * ====================================================================
     * PAGINA 1 (LANDSCAPE): DISPATCHER TRA SMARTPHONE E TABLET
     * ====================================================================
     */
    @Composable
    internal fun GamePresetLandscapeListContent(
        presets: List<GamePreset>,
        filteredPresets: List<GamePreset>,
        searchQuery: String,
        onSearchQueryChange: (String) -> Unit,
        restoredScrollEvent: RestoredPresetScrollEvent?,
        isCompactLandscape: Boolean,
        onDismiss: () -> Unit,
        onResetPresets: () -> Unit,
        onCreateNew: () -> Unit,
        onApplyPreset: (GamePreset) -> Unit,
        onEditPreset: (GamePreset) -> Unit,
        onDeletePreset: (GamePreset) -> Unit
    ) {
        if (isCompactLandscape) {
            GamePresetCompactLandscapeList(
                presets = presets,
                filteredPresets = filteredPresets,
                searchQuery = searchQuery,
                onSearchQueryChange = onSearchQueryChange,
                restoredScrollEvent = restoredScrollEvent,
                onDismiss = onDismiss,
                onResetPresets = onResetPresets,
                onCreateNew = onCreateNew,
                onApplyPreset = onApplyPreset,
                onEditPreset = onEditPreset,
                onDeletePreset = onDeletePreset
            )
        } else {
            GamePresetTabletLandscapeList(
                presets = presets,
                filteredPresets = filteredPresets,
                searchQuery = searchQuery,
                onSearchQueryChange = onSearchQueryChange,
                restoredScrollEvent = restoredScrollEvent,
                onDismiss = onDismiss,
                onResetPresets = onResetPresets,
                onCreateNew = onCreateNew,
                onApplyPreset = onApplyPreset,
                onEditPreset = onEditPreset,
                onDeletePreset = onDeletePreset
            )
        }
    }

    /**
     * ====================================================================
     * SMARTPHONE LANDSCAPE: LAYOUT SPLIT-SCREEN (CONTROLLI A SINISTRA, PRESET A DESTRA)
     * ====================================================================
     * - Pannello Sinistro (38%): Intestazione + Barra di ricerca `HistorySearchBar`
     *   in alto; pulsante primario "+ Nuovo preset" e azioni secondarie "Chiudi" / "Azzera"
     *   raggruppate con logica in basso.
     * - Pannello Destro (62%): Lista scorrevole a colonna singola (`LazyColumn`) con card
     *   ampie e ben leggibili anche per nomi di gioco lunghi.
     */
    @Composable
    private fun GamePresetCompactLandscapeList(
        presets: List<GamePreset>,
        filteredPresets: List<GamePreset>,
        searchQuery: String,
        onSearchQueryChange: (String) -> Unit,
        restoredScrollEvent: RestoredPresetScrollEvent?,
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

        Row(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { focusManager.clearFocus() })
                }
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ----------------------------------------------------------------
            // PANNELLO SINISTRO: TITOLO + RICERCA + PULSANTI ORDINATI
            // ----------------------------------------------------------------
            Column(
                modifier = Modifier
                    .weight(0.38f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bookmark,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        AutoResizedText(
                            text = stringResource(R.string.titolo_preset_gioco),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (presets.isNotEmpty()) {
                        HistorySearchBar(
                            query = searchQuery,
                            onQueryChange = onSearchQueryChange,
                            placeholderText = stringResource(R.string.hint_cerca_preset),
                            focusManager = focusManager,
                            haptic = haptic,
                            compact = true,
                            showFilterButton = false,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Gruppo azioni in basso: azione primaria sopra, secondarie affiancate sotto
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onCreateNew,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        AutoResizedText(
                            text = stringResource(R.string.btn_crea_preset),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            AutoResizedText(
                                text = stringResource(R.string.btn_chiudi_gestione),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            VerticalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxHeight()
            )

            // ----------------------------------------------------------------
            // PANNELLO DESTRO: ELENCO DEI PRESET
            // ----------------------------------------------------------------
            Box(
                modifier = Modifier
                    .weight(0.62f)
                    .fillMaxHeight(),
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
                            modifier = Modifier.fillMaxWidth(0.92f)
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
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 2.dp)
                        ) {
                            items(
                                items = filteredPresets,
                                key = { it.id },
                                contentType = { PRESET_CARD_CONTENT_TYPE }
                            ) { preset ->
                                GamePresetCard(
                                    preset = preset,
                                    isCompact = true,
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
        }
    }

    /**
     * ====================================================================
     * TABLET LANDSCAPE: DIALOG ESPANSO CON GRIGLIA SPAZIOSA A 2 COLONNE
     * ====================================================================
     */
    @Composable
    private fun GamePresetTabletLandscapeList(
        presets: List<GamePreset>,
        filteredPresets: List<GamePreset>,
        searchQuery: String,
        onSearchQueryChange: (String) -> Unit,
        restoredScrollEvent: RestoredPresetScrollEvent?,
        onDismiss: () -> Unit,
        onResetPresets: () -> Unit,
        onCreateNew: () -> Unit,
        onApplyPreset: (GamePreset) -> Unit,
        onEditPreset: (GamePreset) -> Unit,
        onDeletePreset: (GamePreset) -> Unit
    ) {
        val gridState = rememberLazyGridState()
        val focusManager = LocalFocusManager.current
        val haptic = LocalHapticFeedback.current

        LaunchedEffect(restoredScrollEvent) {
            val event = restoredScrollEvent ?: return@LaunchedEffect
            if (filteredPresets.isEmpty()) return@LaunchedEffect

            val maxIndex = (filteredPresets.size - 1).coerceAtLeast(0)
            val targetIndex = filteredPresets.indexOfFirst { it.id == event.presetId }
                .takeIf { it >= 0 }
                ?: event.fallbackIndex.coerceIn(0, maxIndex)

            if (targetIndex <= gridState.firstVisibleItemIndex) {
                gridState.animateScrollToItem(targetIndex)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { focusManager.clearFocus() })
                }
                .padding(24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Bookmark,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                )

                AutoResizedText(
                    text = stringResource(R.string.titolo_preset_gioco),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                modifier = Modifier.padding(bottom = 14.dp)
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
                    modifier = Modifier.padding(bottom = 14.dp)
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
                            modifier = Modifier.fillMaxWidth(0.75f)
                        )
                    }

                    filteredPresets.isEmpty() -> {
                        GamePresetNoSearchResults(
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    else -> {
                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Fixed(2),
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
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
                modifier = Modifier.padding(top = 14.dp, bottom = 14.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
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
                        .height(52.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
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
     * PAGINA 2 (LANDSCAPE): CREAZIONE / MODIFICA PRESET (SMARTPHONE & TABLET)
     * ====================================================================
     */
    @Composable
    internal fun GamePresetLandscapeEditorContent(
        presetToEdit: GamePreset?,
        existingPresets: List<GamePreset>,
        isCompactLandscape: Boolean,
        onBack: () -> Unit,
        onSave: (name: String, initialScore: Int, targetScore: Int, isLowestWins: Boolean, maxDurationSeconds: Long?, iconKey: String) -> Unit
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
            val normDuration = if (maxDurationSeconds != null && maxDurationSeconds!! > 0L) maxDurationSeconds else null
            onSave(cleanName, initScore, targetScore, isLowestWins, normDuration, selectedIcon.key)
        }

        val identitySectionTitle = stringResource(R.string.label_nome_preset).removeSuffix(":")
        val rulesSectionTitle = stringResource(R.string.titolo_regole_gioco)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = if (isCompactLandscape) 14.dp else 24.dp,
                    vertical = if (isCompactLandscape) 10.dp else 22.dp
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = if (isCompactLandscape) 8.dp else 14.dp),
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
                        MaterialTheme.typography.headlineSmall
                    },
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                modifier = Modifier.padding(bottom = if (isCompactLandscape) 8.dp else 14.dp)
            )

            if (isCompactLandscape) {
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
            } else {
                // TABLET LANDSCAPE EDITOR: Due MatchSectionCard bilanciate con spazio verticale completo
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max)
                        .verticalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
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
                            modifier = Modifier.padding(vertical = 12.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)
                        )

                        PresetIconSelector(
                            selectedIcon = selectedIcon,
                            tileHeight = 46.dp,
                            spacing = 10.dp,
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
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                modifier = Modifier.padding(
                    top = if (isCompactLandscape) 8.dp else 14.dp,
                    bottom = if (isCompactLandscape) 8.dp else 14.dp
                )
            )

            val footerButtonHeight = if (isCompactLandscape) 42.dp else 52.dp
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 12.dp else 14.dp),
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