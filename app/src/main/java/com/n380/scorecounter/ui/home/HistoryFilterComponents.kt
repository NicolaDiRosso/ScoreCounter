    package com.n380.scorecounter.ui.home

    import android.content.Context
    import android.text.format.DateFormat
    import androidx.activity.compose.BackHandler
    import androidx.annotation.StringRes
    import androidx.compose.animation.AnimatedContent
    import androidx.compose.animation.SizeTransform
    import androidx.compose.animation.animateColorAsState
    import androidx.compose.animation.core.Animatable
    import androidx.compose.animation.core.CubicBezierEasing
    import androidx.compose.animation.core.Spring
    import androidx.compose.animation.core.animateFloatAsState
    import androidx.compose.animation.core.spring
    import androidx.compose.animation.core.tween
    import androidx.compose.animation.fadeIn
    import androidx.compose.animation.fadeOut
    import androidx.compose.animation.slideInHorizontally
    import androidx.compose.animation.slideOutHorizontally
    import androidx.compose.animation.togetherWith
    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.background
    import androidx.compose.foundation.clickable
    import androidx.compose.foundation.gestures.detectVerticalDragGestures
    import androidx.compose.foundation.interaction.MutableInteractionSource
    import androidx.compose.foundation.interaction.collectIsPressedAsState
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.rememberScrollState
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.foundation.text.KeyboardActions
    import androidx.compose.foundation.text.KeyboardOptions
    import androidx.compose.foundation.verticalScroll
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.automirrored.filled.TrendingDown
    import androidx.compose.material.icons.automirrored.filled.TrendingUp
    import androidx.compose.material.icons.filled.Check
    import androidx.compose.material.icons.filled.Close
    import androidx.compose.material.icons.filled.DateRange
    import androidx.compose.material.icons.filled.EmojiEvents
    import androidx.compose.material.icons.filled.FilterList
    import androidx.compose.material.icons.filled.Refresh
    import androidx.compose.material.icons.filled.Search
    import androidx.compose.material.icons.filled.Tune
    import androidx.compose.material.icons.outlined.EditNote
    import androidx.compose.material.icons.outlined.Schedule
    import androidx.compose.material3.*
    import androidx.compose.runtime.*
    import androidx.compose.runtime.saveable.Saver
    import androidx.compose.runtime.saveable.listSaver
    import androidx.compose.runtime.saveable.rememberSaveable
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.draw.scale
    import androidx.compose.ui.focus.FocusManager
    import androidx.compose.ui.focus.FocusRequester
    import androidx.compose.ui.focus.focusRequester
    import androidx.compose.ui.focus.onFocusChanged
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.graphics.graphicsLayer
    import androidx.compose.ui.graphics.vector.ImageVector
    import androidx.compose.ui.hapticfeedback.HapticFeedback
    import androidx.compose.ui.hapticfeedback.HapticFeedbackType
    import androidx.compose.ui.input.pointer.pointerInput
    import androidx.compose.ui.layout.onSizeChanged
    import androidx.compose.ui.platform.LocalContext
    import androidx.compose.ui.platform.LocalDensity
    import androidx.compose.ui.platform.LocalHapticFeedback
    import androidx.compose.ui.platform.LocalView
    import androidx.compose.ui.res.stringResource
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.text.input.ImeAction
    import androidx.compose.ui.text.style.TextAlign
    import androidx.compose.ui.text.style.TextOverflow
    import androidx.compose.ui.unit.Dp
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.sp
    import androidx.compose.ui.window.Dialog
    import androidx.compose.ui.window.DialogProperties
    import androidx.compose.ui.window.DialogWindowProvider
    import com.n380.scorecounter.R
    import com.n380.scorecounter.model.MatchRecord
    import com.n380.scorecounter.model.getWinnerNames
    import com.n380.scorecounter.ui.common.AnimatedSelectableChip
    import com.n380.scorecounter.ui.common.AutoResizedText
    import com.n380.scorecounter.ui.common.ClearInputButton
    import java.text.SimpleDateFormat
    import java.util.Calendar
    import java.util.Date
    import java.util.Locale
    import java.util.TimeZone
    import kotlinx.coroutines.launch

    /**
     * Curva decelerata per l'apertura verticale del foglio modale.
     */
    internal val ScoreCounterDecelerateEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)

    /**
     * Curva calibrata per la chiusura verso il basso del pannello.
     */
    internal val ScoreCounterSheetDismissEasing = CubicBezierEasing(0.22f, 0.85f, 0.25f, 1.0f)

    /**
     * Curva per lo scorrimento orizzontale tra filtri, calendario e selettore ora:
     * accelerazione iniziale morbida e decelerazione prolungata verso la fine.
     */
    internal val ScoreCounterPageSlideEasing = CubicBezierEasing(0.25f, 0.05f, 0.15f, 1.0f)

    /**
     * Sotto-pagine interne al foglio filtri con transizione orizzontale.
     */
    private enum class FilterSheetPage {
        MAIN_FILTERS,
        START_DATE_PICKER,
        END_DATE_PICKER,
        START_TIME_PICKER,
        END_TIME_PICKER
    }

    /**
     * ====================================================================
     * PRESET TEMPORALI RAPIDI: DateRangePreset
     * ====================================================================
     */
    enum class DateRangePreset(@StringRes val labelRes: Int) {
        ALL(R.string.preset_periodo_sempre),
        TODAY(R.string.preset_periodo_oggi),
        LAST_7_DAYS(R.string.preset_periodo_ultimi_7_giorni),
        THIS_MONTH(R.string.preset_periodo_questo_mese),
        CUSTOM(R.string.preset_periodo_personalizzato)
    }

    /**
     * ====================================================================
     * STATE HOLDER UNIFICATO: HistoryFilterState
     * ====================================================================
     */
    @Stable
    class HistoryFilterState(
        initialSearchQuery: String = "",
        initialFilterPanelOpen: Boolean = false,
        initialOnlyNotes: Boolean = false,
        initialHighestScoreWins: Boolean = false,
        initialLowestScoreWins: Boolean = false,
        initialTiesOnly: Boolean = false,
        initialStartTimestamp: Long? = null,
        initialEndTimestamp: Long? = null
    ) {
        var searchQuery by mutableStateOf(initialSearchQuery)
        var isFilterPanelOpen by mutableStateOf(initialFilterPanelOpen)
        var filterOnlyNotes by mutableStateOf(initialOnlyNotes)
        var filterHighestScoreWins by mutableStateOf(initialHighestScoreWins)
        var filterLowestScoreWins by mutableStateOf(initialLowestScoreWins)
        var filterTiesOnly by mutableStateOf(initialTiesOnly)

        var filterStartTimestamp by mutableStateOf(initialStartTimestamp)
        var filterEndTimestamp by mutableStateOf(initialEndTimestamp)

        val hasDateFilter: Boolean
            get() = filterStartTimestamp != null || filterEndTimestamp != null

        val activeDatePreset: DateRangePreset
            get() {
                val start = filterStartTimestamp
                val end = filterEndTimestamp
                if (start == null && end == null) return DateRangePreset.ALL

                val todayRange = computePresetBounds(DateRangePreset.TODAY)
                if (start == todayRange.first && end == todayRange.second) return DateRangePreset.TODAY

                val last7Range = computePresetBounds(DateRangePreset.LAST_7_DAYS)
                if (start == last7Range.first && end == last7Range.second) return DateRangePreset.LAST_7_DAYS

                val monthRange = computePresetBounds(DateRangePreset.THIS_MONTH)
                if (start == monthRange.first && end == monthRange.second) return DateRangePreset.THIS_MONTH

                return DateRangePreset.CUSTOM
            }

        val activeFilterCount: Int
            get() = listOf(
                filterOnlyNotes,
                filterHighestScoreWins,
                filterLowestScoreWins,
                filterTiesOnly,
                hasDateFilter
            ).count { it }

        val hasActiveFilters: Boolean
            get() = activeFilterCount > 0

        fun toggleFilterPanel() {
            isFilterPanelOpen = !isFilterPanelOpen
        }

        fun closeFilterPanel() {
            isFilterPanelOpen = false
        }

        fun toggleOnlyNotes() {
            filterOnlyNotes = !filterOnlyNotes
        }

        fun toggleHighestScoreWins() {
            val next = !filterHighestScoreWins
            filterHighestScoreWins = next
            if (next) filterLowestScoreWins = false
        }

        fun toggleLowestScoreWins() {
            val next = !filterLowestScoreWins
            filterLowestScoreWins = next
            if (next) filterHighestScoreWins = false
        }

        fun toggleTiesOnly() {
            filterTiesOnly = !filterTiesOnly
        }

        fun applyDatePreset(preset: DateRangePreset) {
            if (preset == DateRangePreset.CUSTOM) return
            val (start, end) = computePresetBounds(preset)
            filterStartTimestamp = start
            filterEndTimestamp = end
        }

        fun setStartDate(utcDateMillis: Long) {
            val existingCal = filterStartTimestamp?.let { millisToLocalCalendar(it) }
            val hour = existingCal?.get(Calendar.HOUR_OF_DAY) ?: 0
            val minute = existingCal?.get(Calendar.MINUTE) ?: 0

            val newStart = buildLocalTimestampFromUtcPicker(
                utcDateMillis = utcDateMillis,
                hour = hour,
                minute = minute,
                isEndOfMinute = false
            )
            filterStartTimestamp = newStart

            val currentEnd = filterEndTimestamp
            if (currentEnd != null && newStart > currentEnd) {
                filterEndTimestamp = buildLocalTimestampFromUtcPicker(
                    utcDateMillis = utcDateMillis,
                    hour = 23,
                    minute = 59,
                    isEndOfMinute = true
                )
            }
        }

        fun setStartTime(hour: Int, minute: Int) {
            val baseMillis = filterStartTimestamp ?: System.currentTimeMillis()
            val cal = millisToLocalCalendar(baseMillis).apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val newStart = cal.timeInMillis
            filterStartTimestamp = newStart

            val currentEnd = filterEndTimestamp
            if (currentEnd != null && newStart > currentEnd) {
                filterEndTimestamp = cal.apply {
                    set(Calendar.SECOND, 59)
                    set(Calendar.MILLISECOND, 999)
                }.timeInMillis
            }
        }

        fun clearStartBound() {
            filterStartTimestamp = null
        }

        fun setEndDate(utcDateMillis: Long) {
            val existingCal = filterEndTimestamp?.let { millisToLocalCalendar(it) }
            val hour = existingCal?.get(Calendar.HOUR_OF_DAY) ?: 23
            val minute = existingCal?.get(Calendar.MINUTE) ?: 59

            val newEnd = buildLocalTimestampFromUtcPicker(
                utcDateMillis = utcDateMillis,
                hour = hour,
                minute = minute,
                isEndOfMinute = true
            )
            filterEndTimestamp = newEnd

            val currentStart = filterStartTimestamp
            if (currentStart != null && newEnd < currentStart) {
                filterStartTimestamp = buildLocalTimestampFromUtcPicker(
                    utcDateMillis = utcDateMillis,
                    hour = 0,
                    minute = 0,
                    isEndOfMinute = false
                )
            }
        }

        fun setEndTime(hour: Int, minute: Int) {
            val baseMillis = filterEndTimestamp ?: System.currentTimeMillis()
            val cal = millisToLocalCalendar(baseMillis).apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }
            val newEnd = cal.timeInMillis
            filterEndTimestamp = newEnd

            val currentStart = filterStartTimestamp
            if (currentStart != null && newEnd < currentStart) {
                filterStartTimestamp = cal.apply {
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            }
        }

        fun clearEndBound() {
            filterEndTimestamp = null
        }

        fun clearDateFilter() {
            filterStartTimestamp = null
            filterEndTimestamp = null
        }

        fun resetFilters() {
            filterOnlyNotes = false
            filterHighestScoreWins = false
            filterLowestScoreWins = false
            filterTiesOnly = false
            clearDateFilter()
        }

        fun resetAll() {
            searchQuery = ""
            resetFilters()
        }

        fun filterMatches(history: List<MatchRecord>): List<MatchRecord> {
            val trimmedQuery = searchQuery.trim()
            val startBound = filterStartTimestamp
            val endBound = filterEndTimestamp

            return history.filter { match ->
                val textMatches = if (trimmedQuery.isEmpty()) {
                    true
                } else {
                    match.title.contains(trimmedQuery, ignoreCase = true) ||
                            match.allPlayers.any { it.name.contains(trimmedQuery, ignoreCase = true) } ||
                            (!match.note.isNullOrBlank() && match.note.contains(trimmedQuery, ignoreCase = true))
                }

                val matchesNotesFilter = !filterOnlyNotes || !match.note.isNullOrBlank()

                val matchesCriterionFilter = when {
                    filterHighestScoreWins -> !match.isLowestScoreWins
                    filterLowestScoreWins -> match.isLowestScoreWins
                    else -> true
                }

                val matchesTiesFilter = !filterTiesOnly || (match.getWinnerNames().size > 1)

                val matchesDateRange = (startBound == null || match.timestamp >= startBound) &&
                        (endBound == null || match.timestamp <= endBound)

                textMatches &&
                        matchesNotesFilter &&
                        matchesCriterionFilter &&
                        matchesTiesFilter &&
                        matchesDateRange
            }
        }

        companion object {
            private const val NULL_TIMESTAMP_SENTINEL = -1L

            val Saver: Saver<HistoryFilterState, Any> = listSaver(
                save = { state ->
                    listOf(
                        state.searchQuery,
                        state.isFilterPanelOpen,
                        state.filterOnlyNotes,
                        state.filterHighestScoreWins,
                        state.filterLowestScoreWins,
                        state.filterTiesOnly,
                        state.filterStartTimestamp ?: NULL_TIMESTAMP_SENTINEL,
                        state.filterEndTimestamp ?: NULL_TIMESTAMP_SENTINEL
                    )
                },
                restore = { saved ->
                    val rawStart = saved.getOrNull(6) as? Long ?: NULL_TIMESTAMP_SENTINEL
                    val rawEnd = saved.getOrNull(7) as? Long ?: NULL_TIMESTAMP_SENTINEL
                    HistoryFilterState(
                        initialSearchQuery = saved[0] as String,
                        initialFilterPanelOpen = saved[1] as Boolean,
                        initialOnlyNotes = saved[2] as Boolean,
                        initialHighestScoreWins = saved[3] as Boolean,
                        initialLowestScoreWins = saved[4] as Boolean,
                        initialTiesOnly = saved[5] as Boolean,
                        initialStartTimestamp = rawStart.takeIf { it != NULL_TIMESTAMP_SENTINEL },
                        initialEndTimestamp = rawEnd.takeIf { it != NULL_TIMESTAMP_SENTINEL }
                    )
                }
            )
        }
    }

    @Composable
    fun rememberHistoryFilterState(): HistoryFilterState {
        return rememberSaveable(saver = HistoryFilterState.Saver) {
            HistoryFilterState()
        }
    }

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
            filterStartTimestamp,
            filterEndTimestamp,
            snapshot
        ) {
            filterMatches(snapshot)
        }
    }

    /**
     * ====================================================================
     * COMPONENTE UI: BARRA DI RICERCA CONDIVISA (HistorySearchBar)
     * ====================================================================
     * MODIFICA ARCHITETTURALE PER ESPORTAZIONE ESTETICA:
     * Questa funzione (`HistorySearchBar`) è stata disaccoppiata da `HistoryFilterState`
     * tramite un overload generico basato su `query` e `onQueryChange`.
     *
     * - Da dove viene esportata: `com.n380.scorecounter.ui.home` (`HistoryFilterComponents.kt`)
     * - Dove viene importata: `com.n380.scorecounter.ui.creatematch` (`GamePresetDialog.kt`)
     *   oltre a rimanere utilizzata in `HomeScreen.kt` e `HomeScreenLandscape.kt`.
     *
     * In questo modo `GamePresetDialog.kt` importa SOLO l'estetica della barra della Home Screen
     * (forma a pillola 24.dp, sfondo `surface`, bordo sottile, lente animata e `ClearInputButton`),
     * disattivando il pulsante filtri (`showFilterButton = false`) e mantenendo la ricerca sui preset.
     */
    @Composable
    fun HistorySearchBar(
        query: String,
        onQueryChange: (String) -> Unit,
        placeholderText: String,
        focusManager: FocusManager,
        haptic: HapticFeedback,
        compact: Boolean = false,
        showFilterButton: Boolean = false,
        hasActiveFilters: Boolean = false,
        isFilterPanelOpen: Boolean = false,
        activeFilterCount: Int = 0,
        onToggleFilterPanel: () -> Unit = {},
        focusRequester: FocusRequester = remember { FocusRequester() },
        modifier: Modifier = Modifier
    ) {
        var isFocused by remember { mutableStateOf(false) }

        val iconTint by animateColorAsState(
            targetValue = if (isFocused || query.isNotEmpty()) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            animationSpec = tween(200),
            label = "searchIconTint"
        )

        OutlinedTextField(
            value = query,
            onValueChange = { input ->
                onQueryChange(
                    com.n380.scorecounter.model.InputLimits.clamp(
                        input,
                        com.n380.scorecounter.model.InputLimits.MAX_SEARCH_QUERY_LENGTH
                    )
                )
            },
            modifier = modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .onFocusChanged { isFocused = it.isFocused },
            textStyle = (if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge).copy(
                color = MaterialTheme.colorScheme.onSurface
            ),
            placeholder = {
                Text(
                    text = placeholderText,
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
            trailingIcon = if (query.isNotEmpty() || showFilterButton) {
                {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(end = if (compact) 6.dp else 8.dp)
                    ) {
                        if (query.isNotEmpty()) {
                            ClearInputButton(
                                onClick = {
                                    onQueryChange("")
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                },
                                contentDescription = stringResource(R.string.btn_cancella)
                            )
                        }

                        if (showFilterButton) {
                            val filterContainerColor by animateColorAsState(
                                targetValue = when {
                                    hasActiveFilters -> MaterialTheme.colorScheme.primary
                                    isFilterPanelOpen -> MaterialTheme.colorScheme.primaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                },
                                animationSpec = tween(200),
                                label = "filterContainerColor"
                            )

                            val filterIconTint by animateColorAsState(
                                targetValue = when {
                                    hasActiveFilters -> MaterialTheme.colorScheme.onPrimary
                                    isFilterPanelOpen -> MaterialTheme.colorScheme.onPrimaryContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                animationSpec = tween(200),
                                label = "filterIconTint"
                            )

                            val filterBorderColor by animateColorAsState(
                                targetValue = if (hasActiveFilters || isFilterPanelOpen) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
                                },
                                animationSpec = tween(200),
                                label = "filterBorderColor"
                            )

                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    focusManager.clearFocus()
                                    onToggleFilterPanel()
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = filterContainerColor,
                                border = BorderStroke(
                                    width = if (hasActiveFilters || isFilterPanelOpen) 1.5.dp else 1.dp,
                                    color = filterBorderColor
                                ),
                                modifier = Modifier.size(if (compact) 32.dp else 36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.FilterList,
                                        contentDescription = stringResource(R.string.desc_filtri_ricerca),
                                        tint = filterIconTint,
                                        modifier = Modifier.size(if (compact) 18.dp else 20.dp)
                                    )

                                    if (hasActiveFilters && activeFilterCount > 0) {
                                        Surface(
                                            shape = RoundedCornerShape(5.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .offset(x = (-2).dp, y = 2.dp)
                                                .size(13.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "$activeFilterCount",
                                                    color = MaterialTheme.colorScheme.primary,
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
                }
            } else null,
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
     * Overload specifico per lo storico sfide (`HomeScreen.kt` e `HomeScreenLandscape.kt`):
     * collega automaticamente `HistoryFilterState` e attiva il pulsante dei filtri avanzati.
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
        HistorySearchBar(
            query = filterState.searchQuery,
            onQueryChange = { filterState.searchQuery = it },
            placeholderText = stringResource(R.string.hint_cerca_sfida),
            focusManager = focusManager,
            haptic = haptic,
            compact = compact,
            showFilterButton = showFilterButton,
            hasActiveFilters = filterState.hasActiveFilters,
            isFilterPanelOpen = filterState.isFilterPanelOpen,
            activeFilterCount = filterState.activeFilterCount,
            onToggleFilterPanel = { filterState.toggleFilterPanel() },
            focusRequester = focusRequester,
            modifier = modifier
        )
    }

    /**
     * ====================================================================
     * ORCHESTRATORE FOGLIO FILTRI (HistoryFilterChipsRow)
     * ====================================================================
     */
    @Composable
    fun HistoryFilterChipsRow(
        filterState: HistoryFilterState,
        haptic: HapticFeedback,
        compact: Boolean = false,
        matchingCount: Int? = null,
        modifier: Modifier = Modifier
    ) {
        if (filterState.isFilterPanelOpen) {
            HistoryFilterBottomSheet(
                filterState = filterState,
                haptic = haptic,
                compact = compact,
                matchingCount = matchingCount,
                onDismiss = { filterState.closeFilterPanel() }
            )
        }
    }

    /**
     * ====================================================================
     * FOGLIO MODALE FILTRI CON NAVIGAZIONE ORIZZONTALE INTERNA E ZERO FLASH
     * ====================================================================
     */
    @Composable
    private fun HistoryFilterBottomSheet(
        filterState: HistoryFilterState,
        haptic: HapticFeedback,
        compact: Boolean,
        matchingCount: Int?,
        onDismiss: () -> Unit
    ) {
        val scope = rememberCoroutineScope()
        val density = LocalDensity.current
        val openProgress = remember { Animatable(0f) }
        var isClosing by remember { mutableStateOf(false) }
        var sheetHeightPx by remember { mutableFloatStateOf(0f) }
        var dragOffsetPx by remember { mutableFloatStateOf(0f) }

        var currentPage by remember { mutableStateOf(FilterSheetPage.MAIN_FILTERS) }

        LaunchedEffect(Unit) {
            openProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 380,
                    easing = ScoreCounterDecelerateEasing
                )
            )
        }

        val animateAndDismiss: () -> Unit = {
            if (!isClosing) {
                isClosing = true
                scope.launch {
                    openProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(
                            durationMillis = 360,
                            easing = ScoreCounterSheetDismissEasing
                        )
                    )
                    onDismiss()
                }
            }
        }

        Dialog(
            onDismissRequest = {
                if (currentPage != FilterSheetPage.MAIN_FILTERS) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    currentPage = FilterSheetPage.MAIN_FILTERS
                } else {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    animateAndDismiss()
                }
            },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            BackHandler(enabled = !isClosing) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                if (currentPage != FilterSheetPage.MAIN_FILTERS) {
                    currentPage = FilterSheetPage.MAIN_FILTERS
                } else {
                    animateAndDismiss()
                }
            }

            val view = LocalView.current
            SideEffect {
                (view.parent as? DialogWindowProvider)?.window?.let { window ->
                    window.setDimAmount(0f)
                    window.setWindowAnimations(0)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .imePadding(),
                contentAlignment = Alignment.BottomCenter
            ) {
                // Scrim scuro GPU-accelerated sincronizzato con openProgress
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = openProgress.value }
                        .background(Color.Black.copy(alpha = 0.52f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (currentPage != FilterSheetPage.MAIN_FILTERS) {
                                    currentPage = FilterSheetPage.MAIN_FILTERS
                                } else {
                                    animateAndDismiss()
                                }
                            }
                        )
                )

                Surface(
                    shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .padding(top = 6.dp)
                        .onSizeChanged { size ->
                            if (size.height > 0) {
                                sheetHeightPx = size.height.toFloat()
                            }
                        }
                        .graphicsLayer {
                            val fallbackHeight = with(density) { 520.dp.toPx() }
                            val effectiveHeight = if (sheetHeightPx > 0f) sheetHeightPx else fallbackHeight
                            translationY = (1f - openProgress.value) * effectiveHeight + dragOffsetPx
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    ) {
                        val isLandscapeCompact = maxHeight < 480.dp && maxWidth > maxHeight
                        val isWideLayout = compact || maxWidth >= 600.dp

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = if (isWideLayout) 22.dp else 18.dp)
                                .padding(bottom = if (isLandscapeCompact) 10.dp else 16.dp)
                        ) {
                            // Maniglia superiore trascinabile per chiudere il pannello
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pointerInput(currentPage) {
                                        detectVerticalDragGestures(
                                            onDragEnd = {
                                                val dismissThreshold = with(density) { 90.dp.toPx() }
                                                if (dragOffsetPx > dismissThreshold) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    animateAndDismiss()
                                                } else {
                                                    scope.launch {
                                                        val snapBack = Animatable(dragOffsetPx)
                                                        snapBack.animateTo(
                                                            targetValue = 0f,
                                                            animationSpec = tween(
                                                                durationMillis = 260,
                                                                easing = ScoreCounterDecelerateEasing
                                                            )
                                                        ) {
                                                            dragOffsetPx = value
                                                        }
                                                    }
                                                }
                                            },
                                            onDragCancel = { dragOffsetPx = 0f },
                                            onVerticalDrag = { change, dragAmount ->
                                                change.consume()
                                                dragOffsetPx = (dragOffsetPx + dragAmount).coerceAtLeast(0f)
                                            }
                                        )
                                    }
                                    .padding(
                                        top = if (isLandscapeCompact) 7.dp else 10.dp,
                                        bottom = if (isLandscapeCompact) 6.dp else 10.dp
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(38.dp)
                                        .height(4.dp)
                                        .background(
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                            shape = RoundedCornerShape(2.dp)
                                        )
                                )
                            }

                            // ------------------------------------------------------------
                            // NAVIGAZIONE ORIZZONTALE INTERNA:
                            // Accelerazione iniziale morbida e decelerazione prolungata
                            // sul finale (460 ms) sia in apertura sia al rientro.
                            // ------------------------------------------------------------
                            AnimatedContent(
                                targetState = currentPage,
                                transitionSpec = {
                                    val isForward = targetState != FilterSheetPage.MAIN_FILTERS
                                    val slideDuration = 460
                                    val slideSpec = tween<androidx.compose.ui.unit.IntOffset>(
                                        durationMillis = slideDuration,
                                        easing = ScoreCounterPageSlideEasing
                                    )

                                    if (isForward) {
                                        (slideInHorizontally(animationSpec = slideSpec) { fullWidth -> fullWidth } +
                                                fadeIn(tween(durationMillis = 340, delayMillis = 50)))
                                            .togetherWith(
                                                slideOutHorizontally(animationSpec = slideSpec) { fullWidth ->
                                                    -(fullWidth * 0.45f).toInt()
                                                } + fadeOut(tween(durationMillis = 260))
                                            )
                                    } else {
                                        (slideInHorizontally(animationSpec = slideSpec) { fullWidth ->
                                            -(fullWidth * 0.45f).toInt()
                                        } + fadeIn(tween(durationMillis = 340, delayMillis = 50)))
                                            .togetherWith(
                                                slideOutHorizontally(animationSpec = slideSpec) { fullWidth -> fullWidth } +
                                                        fadeOut(tween(durationMillis = 260))
                                            )
                                    }.using(
                                        SizeTransform(
                                            clip = true,
                                            sizeAnimationSpec = { _, _ ->
                                                tween(
                                                    durationMillis = 440,
                                                    easing = ScoreCounterPageSlideEasing
                                                )
                                            }
                                        )
                                    )
                                },
                                label = "filterSheetHorizontalNav"
                            ) { page ->
                                when (page) {
                                    FilterSheetPage.MAIN_FILTERS -> {
                                        FilterSheetMainPageContent(
                                            filterState = filterState,
                                            haptic = haptic,
                                            isWideLayout = isWideLayout,
                                            isLandscapeCompact = isLandscapeCompact,
                                            matchingCount = matchingCount,
                                            onCloseSheet = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                animateAndDismiss()
                                            },
                                            onOpenStartDate = {
                                                currentPage = FilterSheetPage.START_DATE_PICKER
                                            },
                                            onOpenEndDate = {
                                                currentPage = FilterSheetPage.END_DATE_PICKER
                                            },
                                            onOpenStartTime = {
                                                currentPage = FilterSheetPage.START_TIME_PICKER
                                            },
                                            onOpenEndTime = {
                                                currentPage = FilterSheetPage.END_TIME_PICKER
                                            }
                                        )
                                    }

                                    FilterSheetPage.START_DATE_PICKER -> {
                                        ScoreCounterDatePickerPage(
                                            title = stringResource(R.string.titolo_dialog_data_inizio),
                                            initialLocalMillis = filterState.filterStartTimestamp,
                                            onBack = {
                                                currentPage = FilterSheetPage.MAIN_FILTERS
                                            },
                                            onConfirmUtcMillis = { utcMillis ->
                                                filterState.setStartDate(utcMillis)
                                                currentPage = FilterSheetPage.MAIN_FILTERS
                                            }
                                        )
                                    }

                                    FilterSheetPage.END_DATE_PICKER -> {
                                        ScoreCounterDatePickerPage(
                                            title = stringResource(R.string.titolo_dialog_data_fine),
                                            initialLocalMillis = filterState.filterEndTimestamp,
                                            onBack = {
                                                currentPage = FilterSheetPage.MAIN_FILTERS
                                            },
                                            onConfirmUtcMillis = { utcMillis ->
                                                filterState.setEndDate(utcMillis)
                                                currentPage = FilterSheetPage.MAIN_FILTERS
                                            }
                                        )
                                    }

                                    FilterSheetPage.START_TIME_PICKER -> {
                                        val cal = remember(filterState.filterStartTimestamp) {
                                            millisToLocalCalendar(
                                                filterState.filterStartTimestamp ?: System.currentTimeMillis()
                                            )
                                        }
                                        val initialHour = if (filterState.filterStartTimestamp != null) {
                                            cal.get(Calendar.HOUR_OF_DAY)
                                        } else {
                                            0
                                        }
                                        val initialMinute = if (filterState.filterStartTimestamp != null) {
                                            cal.get(Calendar.MINUTE)
                                        } else {
                                            0
                                        }

                                        ScoreCounterTimePickerPage(
                                            title = stringResource(R.string.titolo_dialog_ora_inizio),
                                            initialHour = initialHour,
                                            initialMinute = initialMinute,
                                            isEndBound = false,
                                            onBack = {
                                                currentPage = FilterSheetPage.MAIN_FILTERS
                                            },
                                            onConfirmTime = { hour: Int, minute: Int ->
                                                filterState.setStartTime(hour, minute)
                                                currentPage = FilterSheetPage.MAIN_FILTERS
                                            }
                                        )
                                    }

                                    FilterSheetPage.END_TIME_PICKER -> {
                                        val cal = remember(filterState.filterEndTimestamp) {
                                            millisToLocalCalendar(
                                                filterState.filterEndTimestamp ?: System.currentTimeMillis()
                                            )
                                        }
                                        val initialHour = if (filterState.filterEndTimestamp != null) {
                                            cal.get(Calendar.HOUR_OF_DAY)
                                        } else {
                                            23
                                        }
                                        val initialMinute = if (filterState.filterEndTimestamp != null) {
                                            cal.get(Calendar.MINUTE)
                                        } else {
                                            59
                                        }

                                        ScoreCounterTimePickerPage(
                                            title = stringResource(R.string.titolo_dialog_ora_fine),
                                            initialHour = initialHour,
                                            initialMinute = initialMinute,
                                            isEndBound = true,
                                            onBack = {
                                                currentPage = FilterSheetPage.MAIN_FILTERS
                                            },
                                            onConfirmTime = { hour: Int, minute: Int ->
                                                filterState.setEndTime(hour, minute)
                                                currentPage = FilterSheetPage.MAIN_FILTERS
                                            }
                                        )
                                    }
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
     * PAGINA PRINCIPALE DEL FOGLIO FILTRI (FilterSheetMainPageContent)
     * ====================================================================
     */
    @Composable
    private fun FilterSheetMainPageContent(
        filterState: HistoryFilterState,
        haptic: HapticFeedback,
        isWideLayout: Boolean,
        isLandscapeCompact: Boolean,
        matchingCount: Int?,
        onCloseSheet: () -> Unit,
        onOpenStartDate: () -> Unit,
        onOpenEndDate: () -> Unit,
        onOpenStartTime: () -> Unit,
        onOpenEndTime: () -> Unit
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Intestazione
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.FilterList,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(if (isLandscapeCompact) 22.dp else 26.dp)
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AutoResizedText(
                                text = stringResource(R.string.titolo_filtri_storico),
                                style = if (isLandscapeCompact) {
                                    MaterialTheme.typography.titleMedium
                                } else {
                                    MaterialTheme.typography.titleLarge
                                },
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f, fill = false)
                            )

                            if (isLandscapeCompact && matchingCount != null) {
                                FilterMatchingCountText(matchingCount = matchingCount)
                            }
                        }

                        if (!isLandscapeCompact && matchingCount != null) {
                            Spacer(modifier = Modifier.height(2.dp))
                            FilterMatchingCountText(matchingCount = matchingCount)
                        }
                    }
                }

                ScoreCounterSquareIconButton(
                    icon = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.desc_chiudi_icon),
                    size = if (isLandscapeCompact) 34.dp else 38.dp,
                    iconSize = if (isLandscapeCompact) 16.dp else 18.dp,
                    cornerRadius = 11.dp,
                    onClick = onCloseSheet
                )
            }

            Spacer(modifier = Modifier.height(if (isLandscapeCompact) 8.dp else 14.dp))

            // Corpo scorrevole con card Periodo e Caratteristiche sfida
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(if (isLandscapeCompact) 10.dp else 14.dp)
            ) {
                if (isWideLayout) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PeriodFilterSectionCard(
                            filterState = filterState,
                            haptic = haptic,
                            onOpenStartDate = onOpenStartDate,
                            onOpenStartTime = onOpenStartTime,
                            onOpenEndDate = onOpenEndDate,
                            onOpenEndTime = onOpenEndTime,
                            modifier = Modifier
                                .weight(1.1f)
                                .fillMaxHeight()
                        )

                        AttributesFilterSectionCard(
                            filterState = filterState,
                            modifier = Modifier
                                .weight(0.9f)
                                .fillMaxHeight()
                        )
                    }
                } else {
                    PeriodFilterSectionCard(
                        filterState = filterState,
                        haptic = haptic,
                        onOpenStartDate = onOpenStartDate,
                        onOpenStartTime = onOpenStartTime,
                        onOpenEndDate = onOpenEndDate,
                        onOpenEndTime = onOpenEndTime,
                        modifier = Modifier.fillMaxWidth()
                    )

                    AttributesFilterSectionCard(
                        filterState = filterState,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (isLandscapeCompact) 10.dp else 16.dp))

            // Footer con pulsanti gemelli 50% / 50%
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 🧠 COERENZA CROMATICA AZIONI DI RESET:
                // Allineato alla resa cromatica del pulsante "Azzera preset" (`CreateMatchComponents.kt`):
                // quando attivo usa `error` (alpha = 0.12f) per lo sfondo, `error` (alpha = 0.35f) per il bordo
                // e `error` per il contenuto (testo e icona), garantendo un alto contrasto in tema chiaro e scuro.
                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        filterState.resetFilters()
                    },
                    enabled = filterState.hasActiveFilters,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (filterState.hasActiveFilters) {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
                        }
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (filterState.hasActiveFilters) {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                        } else {
                            Color.Transparent
                        },
                        contentColor = MaterialTheme.colorScheme.error,
                        disabledContainerColor = Color.Transparent,
                        disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    ),
                    contentPadding = PaddingValues(
                        horizontal = 12.dp,
                        vertical = if (isLandscapeCompact) 8.dp else 12.dp
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(if (isLandscapeCompact) 42.dp else 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    AutoResizedText(
                        text = stringResource(R.string.btn_azzera_filtri),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        onCloseSheet()
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(
                        horizontal = 12.dp,
                        vertical = if (isLandscapeCompact) 8.dp else 12.dp
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(if (isLandscapeCompact) 42.dp else 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    AutoResizedText(
                        text = stringResource(R.string.btn_applica),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }

    @Composable
    private fun FilterMatchingCountText(
        matchingCount: Int,
        modifier: Modifier = Modifier
    ) {
        val contentColor by animateColorAsState(
            targetValue = if (matchingCount == 0) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.primary
            },
            animationSpec = tween(180),
            label = "matchingTextContent"
        )

        val labelText = when (matchingCount) {
            0 -> stringResource(R.string.btn_mostra_zero_sfide)
            1 -> stringResource(R.string.btn_mostra_una_sfida)
            else -> stringResource(R.string.btn_mostra_sfide, matchingCount)
        }

        AnimatedContent(
            targetState = labelText,
            transitionSpec = {
                fadeIn(tween(150)).togetherWith(fadeOut(tween(100)))
            },
            label = "matchingCountLabel",
            modifier = modifier
        ) { currentLabel ->
            Text(
                text = currentLabel,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    /**
     * ====================================================================
     * SEZIONE 1: CARD PERIODO (PRESET GRIGLIA 2x2 + SELETTORI "DAL" / "AL")
     * ====================================================================
     */
    @Composable
    private fun PeriodFilterSectionCard(
        filterState: HistoryFilterState,
        haptic: HapticFeedback,
        onOpenStartDate: () -> Unit,
        onOpenStartTime: () -> Unit,
        onOpenEndDate: () -> Unit,
        onOpenEndTime: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        val activePreset = filterState.activeDatePreset

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
            modifier = modifier
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.DateRange,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = stringResource(R.string.titolo_sezione_periodo),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnimatedSelectableChip(
                            text = stringResource(DateRangePreset.ALL.labelRes),
                            isSelected = activePreset == DateRangePreset.ALL,
                            onClick = { filterState.applyDatePreset(DateRangePreset.ALL) },
                            height = 44.dp,
                            shapeRadius = 14.dp,
                            textStyle = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.weight(1f)
                        )
                        AnimatedSelectableChip(
                            text = stringResource(DateRangePreset.TODAY.labelRes),
                            isSelected = activePreset == DateRangePreset.TODAY,
                            onClick = { filterState.applyDatePreset(DateRangePreset.TODAY) },
                            height = 44.dp,
                            shapeRadius = 14.dp,
                            textStyle = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnimatedSelectableChip(
                            text = stringResource(DateRangePreset.LAST_7_DAYS.labelRes),
                            isSelected = activePreset == DateRangePreset.LAST_7_DAYS,
                            onClick = { filterState.applyDatePreset(DateRangePreset.LAST_7_DAYS) },
                            height = 44.dp,
                            shapeRadius = 14.dp,
                            textStyle = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.weight(1f)
                        )
                        AnimatedSelectableChip(
                            text = stringResource(DateRangePreset.THIS_MONTH.labelRes),
                            isSelected = activePreset == DateRangePreset.THIS_MONTH,
                            onClick = { filterState.applyDatePreset(DateRangePreset.THIS_MONTH) },
                            height = 44.dp,
                            shapeRadius = 14.dp,
                            textStyle = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DateTimeBoundCard(
                        boundLabel = stringResource(R.string.label_periodo_dal),
                        timestampMillis = filterState.filterStartTimestamp,
                        onSelectDate = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            onOpenStartDate()
                        },
                        onSelectTime = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            onOpenStartTime()
                        },
                        onClear = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            filterState.clearStartBound()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )

                    DateTimeBoundCard(
                        boundLabel = stringResource(R.string.label_periodo_al),
                        timestampMillis = filterState.filterEndTimestamp,
                        onSelectDate = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            onOpenEndDate()
                        },
                        onSelectTime = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            onOpenEndTime()
                        },
                        onClear = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            filterState.clearEndBound()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }

    @Composable
    private fun DateTimeBoundCard(
        boundLabel: String,
        timestampMillis: Long?,
        onSelectDate: () -> Unit,
        onSelectTime: () -> Unit,
        onClear: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        val context = LocalContext.current
        val isSet = timestampMillis != null

        val containerColor by animateColorAsState(
            targetValue = if (isSet) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
            } else {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
            },
            animationSpec = tween(200),
            label = "boundCardContainer"
        )

        val cardBorderColor by animateColorAsState(
            targetValue = if (isSet) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)
            },
            animationSpec = tween(200),
            label = "boundCardBorder"
        )

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = containerColor,
            border = BorderStroke(if (isSet) 1.5.dp else 1.dp, cardBorderColor),
            modifier = modifier
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = boundLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isSet) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )

                    if (isSet) {
                        ScoreCounterSquareIconButton(
                            icon = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.btn_cancella),
                            size = 24.dp,
                            iconSize = 13.dp,
                            cornerRadius = 8.dp,
                            isHighlighted = true,
                            onClick = onClear
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    onClick = onSelectDate,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isSet) 1.5.dp else 1.dp,
                        color = if (isSet) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.32f)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DateRange,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        AutoResizedText(
                            text = if (timestampMillis != null) {
                                formatShortDate(timestampMillis)
                            } else {
                                stringResource(R.string.hint_scegli_data)
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = if (isSet) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (isSet) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Start
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Surface(
                    onClick = onSelectTime,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isSet) 1.2.dp else 1.dp,
                        color = if (isSet) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.70f)
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = if (isSet) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(15.dp)
                        )
                        AutoResizedText(
                            text = if (timestampMillis != null) {
                                formatHourMinute(context, timestampMillis)
                            } else {
                                stringResource(R.string.hint_scegli_ora)
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = if (isSet) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSet) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Start
                        )
                    }
                }
            }
        }
    }

    /**
     * ====================================================================
     * SEZIONE 2: CARD CARATTERISTICHE SFIDA (GRIGLIA 2x2 CON ICONE)
     * ====================================================================
     */
    @Composable
    private fun AttributesFilterSectionCard(
        filterState: HistoryFilterState,
        modifier: Modifier = Modifier
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
            modifier = modifier
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = stringResource(R.string.titolo_sezione_caratteristiche),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterIconSelectableChip(
                            text = stringResource(R.string.label_filtro_note),
                            icon = Icons.Outlined.EditNote,
                            isSelected = filterState.filterOnlyNotes,
                            onClick = { filterState.toggleOnlyNotes() },
                            modifier = Modifier.weight(1f)
                        )

                        FilterIconSelectableChip(
                            text = stringResource(R.string.label_filtro_pareggi),
                            icon = Icons.Filled.EmojiEvents,
                            isSelected = filterState.filterTiesOnly,
                            onClick = { filterState.toggleTiesOnly() },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterIconSelectableChip(
                            text = stringResource(R.string.label_filtro_max),
                            icon = Icons.AutoMirrored.Filled.TrendingUp,
                            isSelected = filterState.filterHighestScoreWins,
                            onClick = { filterState.toggleHighestScoreWins() },
                            modifier = Modifier.weight(1f)
                        )

                        FilterIconSelectableChip(
                            text = stringResource(R.string.label_filtro_min),
                            icon = Icons.AutoMirrored.Filled.TrendingDown,
                            isSelected = filterState.filterLowestScoreWins,
                            onClick = { filterState.toggleLowestScoreWins() },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun FilterIconSelectableChip(
        text: String,
        icon: ImageVector,
        isSelected: Boolean,
        onClick: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        val haptic = LocalHapticFeedback.current
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()

        val scale by animateFloatAsState(
            targetValue = if (isPressed) 0.95f else 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "filterChipScale"
        )

        val containerColor by animateColorAsState(
            targetValue = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            },
            animationSpec = tween(180),
            label = "filterChipContainer"
        )

        val contentColor by animateColorAsState(
            targetValue = if (isSelected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            animationSpec = tween(180),
            label = "filterChipContent"
        )

        val iconTint by animateColorAsState(
            targetValue = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            animationSpec = tween(180),
            label = "filterChipIcon"
        )

        val borderColor by animateColorAsState(
            targetValue = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
            },
            animationSpec = tween(180),
            label = "filterChipBorder"
        )

        Surface(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                onClick()
            },
            interactionSource = interactionSource,
            shape = RoundedCornerShape(14.dp),
            color = containerColor,
            border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
            modifier = modifier
                .height(46.dp)
                .scale(scale)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                AutoResizedText(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = contentColor
                )
            }
        }
    }

    @Composable
    internal fun ScoreCounterSquareIconButton(
        icon: ImageVector,
        contentDescription: String?,
        onClick: () -> Unit,
        modifier: Modifier = Modifier,
        size: Dp = 36.dp,
        iconSize: Dp = 18.dp,
        cornerRadius: Dp = 11.dp,
        isHighlighted: Boolean = false
    ) {
        val bgColor = if (isHighlighted) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        }
        val borderColor = if (isHighlighted) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)
        }
        val tintColor = if (isHighlighted) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }

        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(cornerRadius),
            color = bgColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = modifier.size(size)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tintColor,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }

    /**
     * ====================================================================
     * COMPONENTE UI: EMPTY STATE STORICO (HistoryEmptyState)
     * ====================================================================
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

                if (isSearchEmpty && onResetFiltersAndSearch != null) {
                    Spacer(modifier = Modifier.height(if (compact) 12.dp else 16.dp))
                    OutlinedButton(
                        onClick = onResetFiltersAndSearch,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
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

    // ====================================================================
    // UTILITY TEMPORALI E CONVERSIONE FUSO ORARIO (TIMEZONE-SAFE)
    // ====================================================================

    internal fun millisToLocalCalendar(millis: Long): Calendar {
        return Calendar.getInstance().apply { timeInMillis = millis }
    }

    private fun computePresetBounds(preset: DateRangePreset): Pair<Long?, Long?> {
        if (preset == DateRangePreset.ALL || preset == DateRangePreset.CUSTOM) {
            return null to null
        }

        val endCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }

        val startCal = Calendar.getInstance().apply {
            when (preset) {
                DateRangePreset.TODAY -> Unit
                DateRangePreset.LAST_7_DAYS -> add(Calendar.DAY_OF_YEAR, -6)
                DateRangePreset.THIS_MONTH -> set(Calendar.DAY_OF_MONTH, 1)
                else -> Unit
            }
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        return startCal.timeInMillis to endCal.timeInMillis
    }

    private fun buildLocalTimestampFromUtcPicker(
        utcDateMillis: Long,
        hour: Int,
        minute: Int,
        isEndOfMinute: Boolean
    ): Long {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcDateMillis
        }
        val localCal = Calendar.getInstance().apply {
            clear()
            set(
                utcCal.get(Calendar.YEAR),
                utcCal.get(Calendar.MONTH),
                utcCal.get(Calendar.DAY_OF_MONTH),
                hour,
                minute,
                if (isEndOfMinute) 59 else 0
            )
            set(Calendar.MILLISECOND, if (isEndOfMinute) 999 else 0)
        }
        return localCal.timeInMillis
    }

    private fun formatShortDate(millis: Long): String {
        val formatter = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        return formatter.format(Date(millis))
    }

    private fun formatHourMinute(context: Context, millis: Long): String {
        val pattern = if (DateFormat.is24HourFormat(context)) "HH:mm" else "hh:mm a"
        return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(millis))
    }