    package com.n380.scorecounter.ui.home

    import androidx.compose.animation.AnimatedVisibility
    import androidx.compose.animation.animateColorAsState
    import androidx.compose.animation.core.FastOutSlowInEasing
    import androidx.compose.animation.core.tween
    import androidx.compose.animation.expandVertically
    import androidx.compose.animation.fadeIn
    import androidx.compose.animation.fadeOut
    import androidx.compose.animation.shrinkVertically
    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.background
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.lazy.LazyRow
    import androidx.compose.foundation.lazy.rememberLazyListState
    import androidx.compose.foundation.shape.CircleShape
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.foundation.text.KeyboardActions
    import androidx.compose.foundation.text.KeyboardOptions
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.automirrored.filled.TrendingDown
    import androidx.compose.material.icons.automirrored.filled.TrendingUp
    import androidx.compose.material.icons.filled.Check
    import androidx.compose.material.icons.filled.Close
    import androidx.compose.material.icons.filled.EmojiEvents
    import androidx.compose.material.icons.filled.FilterList
    import androidx.compose.material.icons.filled.Search
    import androidx.compose.material.icons.outlined.EditNote
    import androidx.compose.material3.*
    import androidx.compose.runtime.*
    import androidx.compose.runtime.saveable.Saver
    import androidx.compose.runtime.saveable.listSaver
    import androidx.compose.runtime.saveable.rememberSaveable
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.draw.drawWithContent
    import androidx.compose.ui.focus.FocusManager
    import androidx.compose.ui.focus.FocusRequester
    import androidx.compose.ui.focus.focusRequester
    import androidx.compose.ui.focus.onFocusChanged
    import androidx.compose.ui.geometry.Offset
    import androidx.compose.ui.geometry.Size
    import androidx.compose.ui.graphics.BlendMode
    import androidx.compose.ui.graphics.Brush
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.graphics.CompositingStrategy
    import androidx.compose.ui.graphics.graphicsLayer
    import androidx.compose.ui.graphics.vector.ImageVector
    import androidx.compose.ui.hapticfeedback.HapticFeedback
    import androidx.compose.ui.hapticfeedback.HapticFeedbackType
    import androidx.compose.ui.res.stringResource
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.text.input.ImeAction
    import androidx.compose.ui.text.style.TextAlign
    import androidx.compose.ui.text.style.TextOverflow
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.sp
    import com.n380.scorecounter.R
    import com.n380.scorecounter.model.MatchRecord
    import com.n380.scorecounter.model.getWinnerNames
    import com.n380.scorecounter.ui.common.ClearInputButton

    /**
     * ====================================================================
     * STATE HOLDER UNIFICATO: HistoryFilterState
     * ====================================================================
     * Concentra in un'unica classe persistente alla rotazione (`Saver`)
     * tutto lo stato della barra di ricerca e dei filtri rapidi dello storico,
     * evitando di duplicare logica e parametri tra `HomeScreen` (Portrait)
     * e `HomeScreenLandscape` (Landscape).
     */
    @Stable
    class HistoryFilterState(
        initialSearchQuery: String = "",
        initialFilterPanelOpen: Boolean = false,
        initialOnlyNotes: Boolean = false,
        initialHighestScoreWins: Boolean = false,
        initialLowestScoreWins: Boolean = false,
        initialTiesOnly: Boolean = false
    ) {
        var searchQuery by mutableStateOf(initialSearchQuery)
        var isFilterPanelOpen by mutableStateOf(initialFilterPanelOpen)
        var filterOnlyNotes by mutableStateOf(initialOnlyNotes)
        var filterHighestScoreWins by mutableStateOf(initialHighestScoreWins)
        var filterLowestScoreWins by mutableStateOf(initialLowestScoreWins)
        var filterTiesOnly by mutableStateOf(initialTiesOnly)

        /** Numero totale di filtri rapidi attualmente attivi (usato per il badge sull'icona filtro). */
        val activeFilterCount: Int
            get() = listOf(
                filterOnlyNotes,
                filterHighestScoreWins,
                filterLowestScoreWins,
                filterTiesOnly
            ).count { it }

        val hasActiveFilters: Boolean
            get() = activeFilterCount > 0

        fun toggleFilterPanel() {
            isFilterPanelOpen = !isFilterPanelOpen
        }

        fun toggleOnlyNotes() {
            filterOnlyNotes = !filterOnlyNotes
        }

        /** Attiva/disattiva il filtro "Punteggio massimo", escludendo automaticamente "Punteggio minimo". */
        fun toggleHighestScoreWins() {
            val next = !filterHighestScoreWins
            filterHighestScoreWins = next
            if (next) filterLowestScoreWins = false
        }

        /** Attiva/disattiva il filtro "Punteggio minimo", escludendo automaticamente "Punteggio massimo". */
        fun toggleLowestScoreWins() {
            val next = !filterLowestScoreWins
            filterLowestScoreWins = next
            if (next) filterHighestScoreWins = false
        }

        fun toggleTiesOnly() {
            filterTiesOnly = !filterTiesOnly
        }

        /** Azzera tutti i filtri rapidi mantenendo intatto l'eventuale testo di ricerca. */
        fun resetFilters() {
            filterOnlyNotes = false
            filterHighestScoreWins = false
            filterLowestScoreWins = false
            filterTiesOnly = false
        }

        /** Azzera sia il testo digitato nella barra di ricerca sia tutti i filtri rapidi. */
        fun resetAll() {
            searchQuery = ""
            resetFilters()
        }

        /** Applica ricerca testuale e filtri combinati (logica AND) alla lista delle partite. */
        fun filterMatches(history: List<MatchRecord>): List<MatchRecord> {
            val trimmedQuery = searchQuery.trim()
            return history.filter { match ->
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

                textMatches && matchesNotesFilter && matchesCriterionFilter && matchesTiesFilter
            }
        }

        companion object {
            val Saver: Saver<HistoryFilterState, Any> = listSaver(
                save = { state ->
                    listOf(
                        state.searchQuery,
                        state.isFilterPanelOpen,
                        state.filterOnlyNotes,
                        state.filterHighestScoreWins,
                        state.filterLowestScoreWins,
                        state.filterTiesOnly
                    )
                },
                restore = { saved ->
                    HistoryFilterState(
                        initialSearchQuery = saved[0] as String,
                        initialFilterPanelOpen = saved[1] as Boolean,
                        initialOnlyNotes = saved[2] as Boolean,
                        initialHighestScoreWins = saved[3] as Boolean,
                        initialLowestScoreWins = saved[4] as Boolean,
                        initialTiesOnly = saved[5] as Boolean
                    )
                }
            )
        }
    }

    /** Istanzia e salva `HistoryFilterState` nel Bundle di sistema attraverso rotazioni e cambi di configurazione. */
    @Composable
    fun rememberHistoryFilterState(): HistoryFilterState {
        return rememberSaveable(saver = HistoryFilterState.Saver) {
            HistoryFilterState()
        }
    }

    /**
     * Restituisce la lista filtrata con memoization reattiva: ricalcola solo quando
     * cambia uno dei criteri di `HistoryFilterState` o il contenuto di `history`.
     */
    @Composable
    fun HistoryFilterState.rememberFilteredMatches(
        history: List<MatchRecord>
    ): List<MatchRecord> {
        val snapshot = history.toList()
        return remember(
            searchQuery,
            filterOnlyNotes,
            filterHighestScoreWins,
            filterLowestScoreWins,
            filterTiesOnly,
            snapshot
        ) {
            filterMatches(snapshot)
        }
    }

    /**
     * ====================================================================
     * COMPONENTE UI: BARRA DI RICERCA STORICO (HistorySearchBar)
     * ====================================================================
     * Barra di ricerca Material 3 Expressive a pillola morbida (24.dp),
     * con bordo e icona reattivi al focus, pulsante rapido di pulizia,
     * pulsante filtri con contatore attivo e piena resilienza ai font grandi.
     */
    @Composable
    fun HistorySearchBar(
        filterState: HistoryFilterState,
        focusManager: FocusManager,
        haptic: HapticFeedback,
        compact: Boolean = false,
        showFilterButton: Boolean = true,
        focusRequester: FocusRequester = remember { FocusRequester() },
        modifier: Modifier = Modifier
    ) {
        var isFocused by remember { mutableStateOf(false) }

        val iconTint by animateColorAsState(
            targetValue = if (isFocused || filterState.searchQuery.isNotEmpty()) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            animationSpec = tween(200),
            label = "searchIconTint"
        )

        OutlinedTextField(
            value = filterState.searchQuery,
            onValueChange = { filterState.searchQuery = it },
            modifier = modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .onFocusChanged { isFocused = it.isFocused },
            textStyle = (if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge).copy(
                color = MaterialTheme.colorScheme.onSurface
            ),
            placeholder = {
                Text(
                    text = stringResource(R.string.hint_cerca_sfida),
                    style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = stringResource(R.string.desc_cerca_icon),
                    tint = iconTint,
                    modifier = Modifier
                        .size(if (compact) 20.dp else 22.dp)
                        .offset(x = 6.dp)
                )
            },
            trailingIcon = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(end = if (compact) 6.dp else 8.dp)
                ) {
                    if (filterState.searchQuery.isNotEmpty()) {
                        ClearInputButton(
                            onClick = {
                                filterState.searchQuery = ""
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            },
                            contentDescription = stringResource(R.string.btn_cancella)
                        )
                    }

                    if (showFilterButton) {
                        val hasActiveFilters = filterState.hasActiveFilters
                        val isFilterPanelOpen = filterState.isFilterPanelOpen
                        val activeFilterCount = filterState.activeFilterCount

                        val filterContainerColor by animateColorAsState(
                            targetValue = when {
                                hasActiveFilters -> MaterialTheme.colorScheme.primaryContainer
                                isFilterPanelOpen -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            },
                            animationSpec = tween(200),
                            label = "filterContainerColor"
                        )

                        val filterIconTint by animateColorAsState(
                            targetValue = when {
                                hasActiveFilters -> MaterialTheme.colorScheme.onPrimaryContainer
                                isFilterPanelOpen -> MaterialTheme.colorScheme.onSecondaryContainer
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = tween(200),
                            label = "filterIconTint"
                        )

                        val filterBorderColor by animateColorAsState(
                            targetValue = if (hasActiveFilters || isFilterPanelOpen) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            } else {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                            },
                            animationSpec = tween(200),
                            label = "filterBorderColor"
                        )

                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                filterState.toggleFilterPanel()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = filterContainerColor,
                            border = BorderStroke(1.dp, filterBorderColor),
                            modifier = Modifier.size(if (compact) 32.dp else 36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.FilterList,
                                    contentDescription = stringResource(R.string.desc_filtri_ricerca),
                                    tint = filterIconTint,
                                    modifier = Modifier.size(if (compact) 18.dp else 20.dp)
                                )

                                // Badge numerico circolare che indica quanti filtri sono attivi
                                // anche quando il pannello è chiuso per risparmiare spazio
                                if (hasActiveFilters) {
                                    val badgeLabel = if (activeFilterCount > 0) "$activeFilterCount" else ""
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = (-1).dp, y = 1.dp)
                                            .size(if (badgeLabel.isNotEmpty()) 13.dp else 8.dp)
                                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                                    ) {
                                        if (badgeLabel.isNotEmpty()) {
                                            Text(
                                                text = badgeLabel,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                fontSize = 8.sp,
                                                lineHeight = 8.sp,
                                                fontWeight = FontWeight.ExtraBold,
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
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = { focusManager.clearFocus() }
            ),
            shape = RoundedCornerShape(24.dp),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
            )
        )
    }

    /**
     * ====================================================================
     * COMPONENTE UI: VASSOIO FILTRI RAPIDI STORICO (HistoryFilterChipsRow)
     * ====================================================================
     * Fascia orizzontale scorrevole unificata per Portrait (`compact = false`)
     * e Landscape (`compact = true`).
     * Applica un margine interno tra la `Surface` esterna e la `LazyRow`,
     * abbinato a una dissolvenza dinamica ai bordi (`DstIn` su layer offscreen)
     * attiva solo sui lati effettivamente scorrevoli: in questo modo le pillole
     * sfumano dolcemente prima di raggiungere il bordo del contenitore,
     * eliminando l'effetto di testo tagliato a filo cornice.
     */
    @Composable
    fun HistoryFilterChipsRow(
        filterState: HistoryFilterState,
        haptic: HapticFeedback,
        compact: Boolean = false,
        modifier: Modifier = Modifier
    ) {
        val listState = rememberLazyListState()
        val showStartFade by remember { derivedStateOf { listState.canScrollBackward } }
        val showEndFade by remember { derivedStateOf { listState.canScrollForward } }

        AnimatedVisibility(
            visible = filterState.isFilterPanelOpen,
            enter = expandVertically(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                    fadeIn(animationSpec = tween(180)),
            exit = shrinkVertically(animationSpec = tween(180, easing = FastOutSlowInEasing)) +
                    fadeOut(animationSpec = tween(150)),
            modifier = modifier
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (compact) 10.dp else 16.dp,
                        vertical = if (compact) 4.dp else 6.dp
                    ),
                shape = RoundedCornerShape(if (compact) 16.dp else 20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
            ) {
                // Il padding orizzontale sul viewport della LazyRow crea una zona cuscinetto
                // tra i contenuti scorrevoli e il bordo arrotondato della Surface esterna;
                // la maschera DstIn dissolve gradualmente eventuali pillole tagliate ai lati.
                LazyRow(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (compact) 6.dp else 8.dp)
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                        .drawWithContent {
                            drawContent()
                            val fadeWidthPx = (if (compact) 18.dp else 22.dp).toPx()
                            if (showStartFade && fadeWidthPx > 0f) {
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(Color.Transparent, Color.Black),
                                        startX = 0f,
                                        endX = fadeWidthPx
                                    ),
                                    topLeft = Offset.Zero,
                                    size = Size(fadeWidthPx, size.height),
                                    blendMode = BlendMode.DstIn
                                )
                            }
                            if (showEndFade && fadeWidthPx > 0f) {
                                val startX = (size.width - fadeWidthPx).coerceAtLeast(0f)
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(Color.Black, Color.Transparent),
                                        startX = startX,
                                        endX = size.width
                                    ),
                                    topLeft = Offset(startX, 0f),
                                    size = Size(size.width - startX, size.height),
                                    blendMode = BlendMode.DstIn
                                )
                            }
                        },
                    contentPadding = PaddingValues(
                        horizontal = if (compact) 2.dp else 4.dp,
                        vertical = if (compact) 6.dp else 8.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item(key = "filter_notes") {
                        HistoryExpressiveFilterPill(
                            label = stringResource(R.string.label_filtro_note),
                            icon = Icons.Outlined.EditNote,
                            selected = filterState.filterOnlyNotes,
                            compact = compact,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                filterState.toggleOnlyNotes()
                            }
                        )
                    }
                    item(key = "filter_max") {
                        HistoryExpressiveFilterPill(
                            label = stringResource(R.string.label_filtro_max),
                            icon = Icons.AutoMirrored.Filled.TrendingUp,
                            selected = filterState.filterHighestScoreWins,
                            compact = compact,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                filterState.toggleHighestScoreWins()
                            }
                        )
                    }
                    item(key = "filter_min") {
                        HistoryExpressiveFilterPill(
                            label = stringResource(R.string.label_filtro_min),
                            icon = Icons.AutoMirrored.Filled.TrendingDown,
                            selected = filterState.filterLowestScoreWins,
                            compact = compact,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                filterState.toggleLowestScoreWins()
                            }
                        )
                    }
                    item(key = "filter_ties") {
                        HistoryExpressiveFilterPill(
                            label = stringResource(R.string.label_filtro_pareggi),
                            icon = Icons.Filled.EmojiEvents,
                            selected = filterState.filterTiesOnly,
                            compact = compact,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                filterState.toggleTiesOnly()
                            }
                        )
                    }

                    if (filterState.hasActiveFilters) {
                        item(key = "filter_reset") {
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    filterState.resetFilters()
                                },
                                shape = RoundedCornerShape(if (compact) 11.dp else 13.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.30f)),
                                modifier = Modifier.height(if (compact) 32.dp else 36.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = if (compact) 9.dp else 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(if (compact) 14.dp else 16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.btn_azzera_filtri),
                                        style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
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
    }

    /**
     * Pillola selezionabile Material 3 Expressive per i filtri dello storico.
     * Anima colore di sfondo, bordo e icona di spunta, mantenendo la larghezza
     * intrinseca dell'etichetta su singola riga all'interno della fascia scorrevole.
     */
    @Composable
    private fun HistoryExpressiveFilterPill(
        label: String,
        icon: ImageVector,
        selected: Boolean,
        compact: Boolean,
        onClick: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        val containerColor by animateColorAsState(
            targetValue = if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
            },
            animationSpec = tween(180),
            label = "filterPillContainer"
        )

        val contentColor by animateColorAsState(
            targetValue = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            animationSpec = tween(180),
            label = "filterPillContent"
        )

        val borderColor by animateColorAsState(
            targetValue = if (selected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
            },
            animationSpec = tween(180),
            label = "filterPillBorder"
        )

        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(if (compact) 11.dp else 13.dp),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = modifier.height(if (compact) 32.dp else 36.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = if (compact) 10.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 6.dp)
            ) {
                Icon(
                    imageVector = if (selected) Icons.Filled.Check else icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(if (compact) 15.dp else 17.dp)
                )

                Text(
                    text = label,
                    style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    color = contentColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }

    /**
     * ====================================================================
     * COMPONENTE UI: EMPTY STATE STORICO (HistoryEmptyState)
     * ====================================================================
     * Gestisce sia la cronologia totalmente vuota sia l'assenza di risultati
     * di ricerca/filtri con badge icona tonale traslucido coerente col Design System.
     */
    @Composable
    fun HistoryEmptyState(
        isSearchEmpty: Boolean,
        compact: Boolean = false,
        onResetFiltersAndSearch: (() -> Unit)? = null,
        modifier: Modifier = Modifier
    ) {
        val icon = if (isSearchEmpty) Icons.Filled.Search else Icons.Filled.EmojiEvents
        val titleRes = if (isSearchEmpty) R.string.titolo_nessun_risultato else R.string.titolo_cronologia_vuota
        val subtitleRes = if (isSearchEmpty) R.string.desc_prova_altra_ricerca else R.string.desc_inizia_sfida

        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.padding(horizontal = if (compact) 16.dp else 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Badge icona traslucido non-cliccabile
                Surface(
                    modifier = Modifier.size(if (compact) 64.dp else 84.dp),
                    shape = RoundedCornerShape(if (compact) 20.dp else 26.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(if (compact) 32.dp else 42.dp),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (compact) 12.dp else 16.dp))

                Text(
                    text = stringResource(titleRes),
                    style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(subtitleRes),
                    style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                )

                // 🧠 AZIONE RAPIDA RESET NELLO STATO VUOTO DI RICERCA/FILTRI:
                // Offre un pulsante chiaro per azzerare filtri e testo digitato con un solo tocco.
                if (isSearchEmpty && onResetFiltersAndSearch != null) {
                    Spacer(modifier = Modifier.height(if (compact) 12.dp else 16.dp))
                    OutlinedButton(
                        onClick = onResetFiltersAndSearch,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.btn_azzera_filtri),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }