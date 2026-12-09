package com.n380.scorecounter.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.n380.scorecounter.R
import com.n380.scorecounter.ui.common.AutoResizedText
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private const val SCORE_COUNTER_FIRST_YEAR = 2026

private enum class CalendarPickerViewMode {
    DAYS,
    MONTHS,
    YEARS
}

/**
 * ====================================================================
 * PAGINA CALENDARIO INTEGRATA NEL FOGLIO FILTRI (ScoreCounterDatePickerPage)
 * ====================================================================
 * - In portrait/tablet usa celle quadrate (`aspectRatio(1f)`).
 * - In landscape mobile (`maxHeight < 480.dp`) passa a un layout split
 *   affiancato con celle di altezza compatta (33 dp).
 * - Due pillole indipendenti (Mese e Anno) espandibili con transizione
 *   rapida Material 3 Expressive ad altezza fissa.
 */
@Composable
fun ScoreCounterDatePickerPage(
    title: String,
    initialLocalMillis: Long?,
    onBack: () -> Unit,
    onConfirmUtcMillis: (Long) -> Unit,
    modifier: Modifier = Modifier,
    earliestDataMillis: Long? = null,
    latestDataMillis: Long? = null
) {
    val haptic = LocalHapticFeedback.current
    val locale = Locale.getDefault()

    val todayCal = remember { Calendar.getInstance() }
    val currentYear = todayCal.get(Calendar.YEAR)
    val currentMonth = todayCal.get(Calendar.MONTH)

    val initialRawCal = remember(initialLocalMillis) {
        millisToLocalCalendar(initialLocalMillis ?: System.currentTimeMillis())
    }
    val initialYear = initialRawCal.get(Calendar.YEAR)
    val initialMonth = initialRawCal.get(Calendar.MONTH)

    val earliestCal = remember(earliestDataMillis) {
        earliestDataMillis?.let { millisToLocalCalendar(it) }
    }
    val latestCal = remember(latestDataMillis) {
        latestDataMillis?.let { millisToLocalCalendar(it) }
    }

    val minAllowedYear = remember(earliestCal, currentYear, initialYear) {
        val firstHistoryYear = earliestCal?.get(Calendar.YEAR)
            ?: minOf(SCORE_COUNTER_FIRST_YEAR, currentYear)
        minOf(firstHistoryYear, initialYear)
    }

    val maxAllowedYear = remember(latestCal, currentYear, minAllowedYear, initialYear) {
        val lastHistoryYear = latestCal?.get(Calendar.YEAR) ?: currentYear
        maxOf(lastHistoryYear, initialYear, minAllowedYear)
    }

    val minAllowedMonthInMinYear = remember(earliestCal, minAllowedYear, initialYear, initialMonth) {
        val baseMinMonth = if (earliestCal != null && earliestCal.get(Calendar.YEAR) == minAllowedYear) {
            earliestCal.get(Calendar.MONTH)
        } else {
            Calendar.JANUARY
        }
        if (initialYear == minAllowedYear) minOf(baseMinMonth, initialMonth) else baseMinMonth
    }

    val maxAllowedMonthInMaxYear = remember(latestCal, maxAllowedYear, currentYear, currentMonth, initialYear, initialMonth) {
        val baseMaxMonth = when {
            latestCal != null && latestCal.get(Calendar.YEAR) == maxAllowedYear -> latestCal.get(Calendar.MONTH)
            maxAllowedYear == currentYear -> currentMonth
            else -> Calendar.DECEMBER
        }
        if (initialYear == maxAllowedYear) maxOf(baseMaxMonth, initialMonth) else baseMaxMonth
    }

    val availableYears = remember(minAllowedYear, maxAllowedYear) {
        (minAllowedYear..maxAllowedYear).toList()
    }

    val validMonthsForYear: (Int) -> IntRange = { year ->
        val startMonth = if (year == minAllowedYear) minAllowedMonthInMinYear else Calendar.JANUARY
        val endMonth = if (year == maxAllowedYear) maxAllowedMonthInMaxYear else Calendar.DECEMBER
        startMonth..endMonth.coerceAtLeast(startMonth)
    }

    var selectedYear by remember(initialRawCal, minAllowedYear, maxAllowedYear) {
        mutableIntStateOf(initialYear.coerceIn(minAllowedYear, maxAllowedYear))
    }
    var selectedMonth by remember(initialRawCal, selectedYear) {
        mutableIntStateOf(initialMonth.coerceIn(validMonthsForYear(selectedYear)))
    }
    var selectedDay by remember(initialRawCal) {
        mutableIntStateOf(initialRawCal.get(Calendar.DAY_OF_MONTH))
    }

    var displayedYear by remember { mutableIntStateOf(selectedYear) }
    var displayedMonth by remember { mutableIntStateOf(selectedMonth) }

    var viewMode by remember { mutableStateOf(CalendarPickerViewMode.DAYS) }

    val canGoPreviousMonth = displayedYear > minAllowedYear ||
            (displayedYear == minAllowedYear && displayedMonth > minAllowedMonthInMinYear)
    val canGoNextMonth = displayedYear < maxAllowedYear ||
            (displayedYear == maxAllowedYear && displayedMonth < maxAllowedMonthInMaxYear)

    val previewFormatter = remember(locale) {
        SimpleDateFormat("EEE, dd MMM yyyy", locale)
    }
    val fullMonthFormatter = remember(locale) {
        SimpleDateFormat("MMMM", locale)
    }
    val shortMonthFormatter = remember(locale) {
        SimpleDateFormat("MMM", locale)
    }

    val formattedSelectedPreview = remember(selectedYear, selectedMonth, selectedDay, previewFormatter) {
        val cal = Calendar.getInstance().apply {
            clear()
            set(selectedYear, selectedMonth, selectedDay)
        }
        previewFormatter
            .format(Date(cal.timeInMillis))
            .replaceFirstChar { it.titlecase(locale) }
    }

    val displayedFullMonthLabel = remember(displayedYear, displayedMonth, fullMonthFormatter) {
        val cal = Calendar.getInstance().apply {
            clear()
            set(displayedYear, displayedMonth, 1)
        }
        fullMonthFormatter
            .format(Date(cal.timeInMillis))
            .replaceFirstChar { it.titlecase(locale) }
    }

    val displayedShortMonthLabel = remember(displayedYear, displayedMonth, shortMonthFormatter) {
        val cal = Calendar.getInstance().apply {
            clear()
            set(displayedYear, displayedMonth, 1)
        }
        shortMonthFormatter
            .format(Date(cal.timeInMillis))
            .trimEnd('.')
            .replaceFirstChar { it.titlecase(locale) }
    }

    val monthLabels = remember(locale, shortMonthFormatter) {
        val cal = Calendar.getInstance()
        (Calendar.JANUARY..Calendar.DECEMBER).map { monthIndex ->
            cal.clear()
            cal.set(2026, monthIndex, 1)
            shortMonthFormatter
                .format(Date(cal.timeInMillis))
                .trimEnd('.')
                .replaceFirstChar { it.titlecase(locale) }
        }
    }

    val weekdayHeaders = remember(locale) {
        val cal = Calendar.getInstance()
        val firstDay = cal.firstDayOfWeek
        val formatter = SimpleDateFormat("EEEEE", locale)
        (0 until 7).map { offset ->
            val dayOfWeek = ((firstDay - 1 + offset) % 7) + 1
            cal.set(Calendar.DAY_OF_WEEK, dayOfWeek)
            formatter.format(cal.time).uppercase(locale)
        }
    }

    val calendarCells = remember(displayedYear, displayedMonth) {
        val monthCal = Calendar.getInstance().apply {
            clear()
            set(displayedYear, displayedMonth, 1)
        }
        val firstDayOfWeek = monthCal.firstDayOfWeek
        val currentDayOfWeek = monthCal.get(Calendar.DAY_OF_WEEK)
        val leadingEmptyCells = (currentDayOfWeek - firstDayOfWeek + 7) % 7
        val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)

        buildList {
            repeat(leadingEmptyCells) { add(null) }
            for (day in 1..daysInMonth) {
                add(day)
            }
            while (size % 7 != 0) {
                add(null)
            }
        }
    }

    val onPreviousMonth: () -> Unit = {
        if (canGoPreviousMonth) {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            if (displayedMonth == Calendar.JANUARY) {
                displayedMonth = Calendar.DECEMBER
                displayedYear -= 1
            } else {
                displayedMonth -= 1
            }
        }
    }

    val onNextMonth: () -> Unit = {
        if (canGoNextMonth) {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            if (displayedMonth == Calendar.DECEMBER) {
                displayedMonth = Calendar.JANUARY
                displayedYear += 1
            } else {
                displayedMonth += 1
            }
        }
    }

    val handleMonthSelected: (Int) -> Unit = { month ->
        displayedMonth = month
        selectedYear = displayedYear
        selectedMonth = month
        val maxDay = Calendar.getInstance().apply {
            clear()
            set(displayedYear, month, 1)
        }.getActualMaximum(Calendar.DAY_OF_MONTH)
        if (selectedDay > maxDay) selectedDay = maxDay
        viewMode = CalendarPickerViewMode.DAYS
    }

    val handleYearSelected: (Int) -> Unit = { year ->
        val clampedMonth = displayedMonth.coerceIn(validMonthsForYear(year))
        displayedYear = year
        displayedMonth = clampedMonth
        selectedYear = year
        selectedMonth = clampedMonth
        val maxDay = Calendar.getInstance().apply {
            clear()
            set(year, clampedMonth, 1)
        }.getActualMaximum(Calendar.DAY_OF_MONTH)
        if (selectedDay > maxDay) selectedDay = maxDay
        viewMode = CalendarPickerViewMode.DAYS
    }

    val confirmSelection: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(selectedYear, selectedMonth, selectedDay, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        onConfirmUtcMillis(utcCal.timeInMillis)
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isLandscapeCompact = maxHeight < 480.dp && maxWidth > maxHeight

        if (isLandscapeCompact) {
            // ============================================================
            // LAYOUT LANDSCAPE MOBILE (SPLIT AFFIANCATO SENZA TAGLI)
            // ============================================================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.38f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DateRange,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                AutoResizedText(
                                    text = formattedSelectedPreview,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // Pillole separate Mese e Anno + Frecce navigazione
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SelectorTogglePill(
                                label = displayedShortMonthLabel,
                                isExpanded = viewMode == CalendarPickerViewMode.MONTHS,
                                compact = true,
                                onToggle = {
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    viewMode = if (viewMode == CalendarPickerViewMode.MONTHS) {
                                        CalendarPickerViewMode.DAYS
                                    } else {
                                        CalendarPickerViewMode.MONTHS
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )

                            SelectorTogglePill(
                                label = "$displayedYear",
                                isExpanded = viewMode == CalendarPickerViewMode.YEARS,
                                compact = true,
                                onToggle = {
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    viewMode = if (viewMode == CalendarPickerViewMode.YEARS) {
                                        CalendarPickerViewMode.DAYS
                                    } else {
                                        CalendarPickerViewMode.YEARS
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )

                            AnimatedVisibility(
                                visible = viewMode == CalendarPickerViewMode.DAYS,
                                enter = fadeIn(tween(150, easing = FastOutSlowInEasing)),
                                exit = fadeOut(tween(90, easing = LinearOutSlowInEasing))
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(modifier = Modifier.graphicsLayer { alpha = if (canGoPreviousMonth) 1f else 0.35f }) {
                                        ScoreCounterSquareIconButton(
                                            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                            contentDescription = stringResource(R.string.desc_mese_precedente),
                                            size = 32.dp,
                                            iconSize = 18.dp,
                                            cornerRadius = 10.dp,
                                            onClick = onPreviousMonth
                                        )
                                    }
                                    Box(modifier = Modifier.graphicsLayer { alpha = if (canGoNextMonth) 1f else 0.35f }) {
                                        ScoreCounterSquareIconButton(
                                            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = stringResource(R.string.desc_mese_successivo),
                                            size = 32.dp,
                                            iconSize = 18.dp,
                                            cornerRadius = 10.dp,
                                            onClick = onNextMonth
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onBack()
                            },
                            shape = RoundedCornerShape(13.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            AutoResizedText(
                                text = stringResource(R.string.btn_annulla),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = confirmSelection,
                            shape = RoundedCornerShape(13.dp),
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            AutoResizedText(
                                text = stringResource(R.string.btn_conferma),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                    modifier = Modifier.weight(0.62f)
                ) {
                    CalendarGridContent(
                        viewMode = viewMode,
                        monthLabels = monthLabels,
                        validMonthRange = validMonthsForYear(displayedYear),
                        availableYears = availableYears,
                        todayCal = todayCal,
                        displayedYear = displayedYear,
                        displayedMonth = displayedMonth,
                        selectedYear = selectedYear,
                        selectedMonth = selectedMonth,
                        selectedDay = selectedDay,
                        weekdayHeaders = weekdayHeaders,
                        calendarCells = calendarCells,
                        compactLandscape = true,
                        haptic = haptic,
                        onMonthSelected = handleMonthSelected,
                        onYearSelected = handleYearSelected,
                        onDaySelected = { dayNumber ->
                            selectedYear = displayedYear
                            selectedMonth = displayedMonth
                            selectedDay = dayNumber
                        }
                    )
                }
            }
        } else {
            // ============================================================
            // LAYOUT PORTRAIT / TABLET
            // ============================================================
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.DateRange,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(25.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        AutoResizedText(
                            text = formattedSelectedPreview,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f, fill = false)
                            ) {
                                SelectorTogglePill(
                                    label = displayedFullMonthLabel,
                                    isExpanded = viewMode == CalendarPickerViewMode.MONTHS,
                                    compact = false,
                                    onToggle = {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        viewMode = if (viewMode == CalendarPickerViewMode.MONTHS) {
                                            CalendarPickerViewMode.DAYS
                                        } else {
                                            CalendarPickerViewMode.MONTHS
                                        }
                                    },
                                    modifier = Modifier.weight(1f, fill = false)
                                )

                                SelectorTogglePill(
                                    label = "$displayedYear",
                                    isExpanded = viewMode == CalendarPickerViewMode.YEARS,
                                    compact = false,
                                    onToggle = {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        viewMode = if (viewMode == CalendarPickerViewMode.YEARS) {
                                            CalendarPickerViewMode.DAYS
                                        } else {
                                            CalendarPickerViewMode.YEARS
                                        }
                                    }
                                )
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            AnimatedVisibility(
                                visible = viewMode == CalendarPickerViewMode.DAYS,
                                enter = fadeIn(tween(150, easing = FastOutSlowInEasing)),
                                exit = fadeOut(tween(90, easing = LinearOutSlowInEasing))
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(modifier = Modifier.graphicsLayer { alpha = if (canGoPreviousMonth) 1f else 0.35f }) {
                                        ScoreCounterSquareIconButton(
                                            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                            contentDescription = stringResource(R.string.desc_mese_precedente),
                                            size = 36.dp,
                                            iconSize = 20.dp,
                                            cornerRadius = 11.dp,
                                            onClick = onPreviousMonth
                                        )
                                    }

                                    Box(modifier = Modifier.graphicsLayer { alpha = if (canGoNextMonth) 1f else 0.35f }) {
                                        ScoreCounterSquareIconButton(
                                            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = stringResource(R.string.desc_mese_successivo),
                                            size = 36.dp,
                                            iconSize = 20.dp,
                                            cornerRadius = 11.dp,
                                            onClick = onNextMonth
                                        )
                                    }
                                }
                            }
                        }

                        CalendarGridContent(
                            viewMode = viewMode,
                            monthLabels = monthLabels,
                            validMonthRange = validMonthsForYear(displayedYear),
                            availableYears = availableYears,
                            todayCal = todayCal,
                            displayedYear = displayedYear,
                            displayedMonth = displayedMonth,
                            selectedYear = selectedYear,
                            selectedMonth = selectedMonth,
                            selectedDay = selectedDay,
                            weekdayHeaders = weekdayHeaders,
                            calendarCells = calendarCells,
                            compactLandscape = false,
                            haptic = haptic,
                            onMonthSelected = handleMonthSelected,
                            onYearSelected = handleYearSelected,
                            onDaySelected = { dayNumber ->
                                selectedYear = displayedYear
                                selectedMonth = displayedMonth
                                selectedDay = dayNumber
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onBack()
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        AutoResizedText(
                            text = stringResource(R.string.btn_annulla),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = confirmSelection,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        AutoResizedText(
                            text = stringResource(R.string.btn_conferma),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectorTogglePill(
    label: String,
    isExpanded: Boolean,
    compact: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillContainerColor by animateColorAsState(
        targetValue = if (isExpanded) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "pillContainerColor"
    )

    val pillBorderColor by animateColorAsState(
        targetValue = if (isExpanded) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)
        },
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "pillBorderColor"
    )

    val pillTextColor by animateColorAsState(
        targetValue = if (isExpanded) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "pillTextColor"
    )

    val pillIconColor by animateColorAsState(
        targetValue = if (isExpanded) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.primary
        },
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "pillIconColor"
    )

    val arrowRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(200, easing = FastOutSlowInEasing),
        label = "pillArrowRotation"
    )

    Surface(
        onClick = onToggle,
        shape = CircleShape,
        color = pillContainerColor,
        border = BorderStroke(
            width = if (isExpanded) 1.5.dp else 1.dp,
            color = pillBorderColor
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 10.dp else 13.dp,
                vertical = if (compact) 6.dp else 8.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            AutoResizedText(
                text = label,
                style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = pillTextColor,
                textAlign = TextAlign.Start
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = pillIconColor,
                modifier = Modifier
                    .size(if (compact) 16.dp else 18.dp)
                    .graphicsLayer { rotationZ = arrowRotation }
            )
        }
    }
}

@Composable
private fun CalendarGridContent(
    viewMode: CalendarPickerViewMode,
    monthLabels: List<String>,
    validMonthRange: IntRange,
    availableYears: List<Int>,
    todayCal: Calendar,
    displayedYear: Int,
    displayedMonth: Int,
    selectedYear: Int,
    selectedMonth: Int,
    selectedDay: Int,
    weekdayHeaders: List<String>,
    calendarCells: List<Int?>,
    compactLandscape: Boolean,
    haptic: HapticFeedback,
    onMonthSelected: (Int) -> Unit,
    onYearSelected: (Int) -> Unit,
    onDaySelected: (Int) -> Unit
) {
    val density = LocalDensity.current
    val containerPadding = if (compactLandscape) 8.dp else 0.dp
    val rowSpacing = if (compactLandscape) 3.dp else 5.dp
    val colSpacing = if (compactLandscape) 3.dp else 4.dp

    // Mantiene stabile l'altezza del contenitore tra vista giorni, mesi e anni,
    // evitando qualsiasi salto verticale del BottomSheet.
    var daysGridHeightPx by remember { mutableIntStateOf(0) }
    val minStableHeight = remember(daysGridHeightPx, density, compactLandscape) {
        if (daysGridHeightPx > 0) {
            with(density) { daysGridHeightPx.toDp() }
        } else {
            if (compactLandscape) 210.dp else 264.dp
        }
    }

    AnimatedContent(
        targetState = viewMode,
        transitionSpec = {
            (fadeIn(animationSpec = tween(durationMillis = 180, delayMillis = 40, easing = FastOutSlowInEasing)) +
                    scaleIn(
                        initialScale = 0.94f,
                        animationSpec = tween(durationMillis = 180, delayMillis = 40, easing = FastOutSlowInEasing)
                    ))
                .togetherWith(
                    fadeOut(animationSpec = tween(durationMillis = 90, easing = LinearOutSlowInEasing)) +
                            scaleOut(
                                targetScale = 0.96f,
                                animationSpec = tween(durationMillis = 90, easing = LinearOutSlowInEasing)
                            )
                )
                .using(SizeTransform(clip = false))
        },
        label = "calendarModeTransition",
        modifier = Modifier
            .fillMaxWidth()
            .padding(containerPadding)
    ) { currentMode ->
        when (currentMode) {
            CalendarPickerViewMode.MONTHS -> {
                val pillHeight = if (compactLandscape) 36.dp else 44.dp
                val gridGap = if (compactLandscape) 6.dp else 10.dp

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = minStableHeight, max = minStableHeight)
                        .verticalScroll(rememberScrollState())
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(gridGap)
                    ) {
                        monthLabels.chunked(3).forEachIndexed { rowIndex, rowLabels ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(gridGap)
                            ) {
                                rowLabels.forEachIndexed { colIndex, label ->
                                    val monthIndex = rowIndex * 3 + colIndex
                                    val isMonthEnabled = monthIndex in validMonthRange
                                    ScoreCounterOptionPill(
                                        text = label,
                                        isSelected = monthIndex == displayedMonth,
                                        enabled = isMonthEnabled,
                                        height = pillHeight,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                            onMonthSelected(monthIndex)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            CalendarPickerViewMode.YEARS -> {
                val pillHeight = if (compactLandscape) 38.dp else 44.dp
                val gridGap = if (compactLandscape) 8.dp else 10.dp

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = minStableHeight, max = minStableHeight)
                        .verticalScroll(rememberScrollState())
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(gridGap)
                    ) {
                        if (availableYears.size < 3) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                availableYears.forEach { year ->
                                    ScoreCounterOptionPill(
                                        text = "$year",
                                        isSelected = year == displayedYear,
                                        height = pillHeight,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                            onYearSelected(year)
                                        },
                                        modifier = Modifier.width(if (compactLandscape) 96.dp else 108.dp)
                                    )
                                }
                            }
                        } else {
                            availableYears.chunked(3).forEach { rowYears ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(gridGap)
                                ) {
                                    rowYears.forEach { year ->
                                        ScoreCounterOptionPill(
                                            text = "$year",
                                            isSelected = year == displayedYear,
                                            height = pillHeight,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                                onYearSelected(year)
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(3 - rowYears.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            CalendarPickerViewMode.DAYS -> {
                Column(
                    verticalArrangement = Arrangement.spacedBy(if (compactLandscape) 4.dp else 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSizeChanged { size ->
                            if (size.height > 0) {
                                daysGridHeightPx = size.height
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(colSpacing)
                    ) {
                        weekdayHeaders.forEach { dayLetter ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(if (compactLandscape) 18.dp else 22.dp)
                            ) {
                                Text(
                                    text = dayLetter,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(rowSpacing)) {
                        calendarCells.chunked(7).forEach { week ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(colSpacing)
                            ) {
                                week.forEach { dayNumber ->
                                    val cellSizingModifier = if (compactLandscape) {
                                        Modifier
                                            .weight(1f)
                                            .height(33.dp)
                                    } else {
                                        Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                    }

                                    if (dayNumber == null) {
                                        Spacer(modifier = cellSizingModifier)
                                    } else {
                                        val isSelected = displayedYear == selectedYear &&
                                                displayedMonth == selectedMonth &&
                                                dayNumber == selectedDay

                                        val isToday = displayedYear == todayCal.get(Calendar.YEAR) &&
                                                displayedMonth == todayCal.get(Calendar.MONTH) &&
                                                dayNumber == todayCal.get(Calendar.DAY_OF_MONTH)

                                        ScoreCounterCalendarDayCell(
                                            dayNumber = dayNumber,
                                            isSelected = isSelected,
                                            isToday = isToday,
                                            compact = compactLandscape,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                                onDaySelected(dayNumber)
                                            },
                                            modifier = cellSizingModifier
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
}

@Composable
private fun ScoreCounterOptionPill(
    text: String,
    isSelected: Boolean,
    height: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "optionPillScale"
    )

    val containerColor by animateColorAsState(
        targetValue = when {
            isSelected -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
        },
        animationSpec = tween(160, easing = FastOutSlowInEasing),
        label = "optionPillContainer"
    )

    val textColor by animateColorAsState(
        targetValue = when {
            isSelected -> MaterialTheme.colorScheme.onPrimary
            else -> MaterialTheme.colorScheme.onSurface
        },
        animationSpec = tween(160, easing = FastOutSlowInEasing),
        label = "optionPillText"
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            isSelected -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
        },
        animationSpec = tween(160, easing = FastOutSlowInEasing),
        label = "optionPillBorder"
    )

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .height(height)
            .graphicsLayer { alpha = if (enabled) 1f else 0.35f }
            .scale(scale)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            AutoResizedText(
                text = text,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = textColor,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ScoreCounterCalendarDayCell(
    dayNumber: Int,
    isSelected: Boolean,
    isToday: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "dayCellScale"
    )

    val containerColor by animateColorAsState(
        targetValue = when {
            isSelected -> MaterialTheme.colorScheme.primary
            isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
            else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
        },
        animationSpec = tween(170),
        label = "dayCellContainer"
    )

    val textColor by animateColorAsState(
        targetValue = when {
            isSelected -> MaterialTheme.colorScheme.onPrimary
            isToday -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurface
        },
        animationSpec = tween(170),
        label = "dayCellText"
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            isSelected -> MaterialTheme.colorScheme.primary
            isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
        },
        animationSpec = tween(170),
        label = "dayCellBorder"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(if (compact) 9.dp else 11.dp),
        color = containerColor,
        border = BorderStroke(if (isSelected || isToday) 1.4.dp else 1.dp, borderColor),
        modifier = modifier.scale(scale)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "$dayNumber",
                style = (if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium).copy(
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = when {
                    isSelected -> FontWeight.ExtraBold
                    isToday -> FontWeight.Bold
                    else -> FontWeight.SemiBold
                },
                color = textColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}