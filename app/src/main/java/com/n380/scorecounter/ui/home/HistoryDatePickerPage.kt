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
import androidx.compose.ui.platform.LocalConfiguration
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

/** Anno minimo predefinito dell'app usato come fallback se non ci sono dati storici precedenti. */
private const val SCORE_COUNTER_FIRST_YEAR = 2026

/**
 * Rappresenta le tre modalità di visualizzazione interna della griglia calendario.
 * Cambiando questo enum, [AnimatedContent] esegue una transizione fluida tra:
 * - [DAYS]: griglia mensile standard con i giorni della settimana (7 colonne).
 * - [MONTHS]: griglia 3x4 per saltare rapidamente a un mese specifico.
 * - [YEARS]: griglia a 3 colonne per selezionare l'anno.
 */
private enum class CalendarPickerViewMode {
    DAYS,
    MONTHS,
    YEARS
}

/**
 * ====================================================================
 * PAGINA CALENDARIO INTEGRATA NEL FOGLIO FILTRI (ScoreCounterDatePickerPage)
 * ====================================================================
 * Architettura adattiva a due rami basata sui vincoli reali del contenitore ([BoxWithConstraints]):
 * 1. **Landscape (Smartphone e Tablet, `maxWidth > maxHeight`)**:
 *    Usa un layout split affiancato (38%/40% controlli a sinistra, 62%/60% griglia a destra).
 *    Le celle dei giorni hanno altezza fissa (`33.dp` su telefono, `42.dp` su tablet) invece di
 *    `aspectRatio(1f)`, evitando che su tablet il calendario occupi l'intero schermo.
 * 2. **Portrait (Smartphone e Tablet, `maxWidth <= maxHeight`)**:
 *    Usa un layout verticale con celle quadrate (`aspectRatio(1f)`), limitando però la larghezza
 *    massima del riquadro calendario a `460.dp` sui tablet per mantenere proporzioni compatte.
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
    val configuration = LocalConfiguration.current
    val locale = remember(configuration) { Locale.getDefault() }

    // ====================================================================
    // 1. INIZIALIZZAZIONE DATE E CALCOLO DEI LIMITI CONSENTITI (BOUNDS)
    // ====================================================================

    // Istanza Calendar sul fuso orario locale per evidenziare il giorno odierno nella griglia.
    val todayCal = remember { Calendar.getInstance() }
    val currentYear = todayCal.get(Calendar.YEAR)
    val currentMonth = todayCal.get(Calendar.MONTH)

    // Converte il timestamp iniziale (o l'istante attuale se nullo) in un Calendar locale.
    // `remember(initialLocalMillis)` ricalcola l'oggetto solo se cambia la prop in ingresso.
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

    // Calcola l'anno minimo selezionabile: prende il più piccolo tra il primo anno dello storico
    // (o 2026) e l'anno eventualmente già impostato nel filtro, così una data già attiva resta valida.
    val minAllowedYear = remember(earliestCal, currentYear, initialYear) {
        val firstHistoryYear = earliestCal?.get(Calendar.YEAR)
            ?: minOf(SCORE_COUNTER_FIRST_YEAR, currentYear)
        minOf(firstHistoryYear, initialYear)
    }

    // Calcola l'anno massimo selezionabile garantendo sempre `maxAllowedYear >= minAllowedYear`.
    val maxAllowedYear = remember(latestCal, currentYear, minAllowedYear, initialYear) {
        val lastHistoryYear = latestCal?.get(Calendar.YEAR) ?: currentYear
        maxOf(lastHistoryYear, initialYear, minAllowedYear)
    }

    // Nel primo anno consentito, limita i mesi selezionabili a partire dal primo mese utile.
    val minAllowedMonthInMinYear = remember(earliestCal, minAllowedYear, initialYear, initialMonth) {
        val baseMinMonth = if (earliestCal != null && earliestCal.get(Calendar.YEAR) == minAllowedYear) {
            earliestCal.get(Calendar.MONTH)
        } else {
            Calendar.JANUARY
        }
        if (initialYear == minAllowedYear) minOf(baseMinMonth, initialMonth) else baseMinMonth
    }

    // Nell'ultimo anno consentito (es. l'anno corrente), impedisce di scorrere nei mesi futuri.
    val maxAllowedMonthInMaxYear = remember(latestCal, maxAllowedYear, currentYear, currentMonth, initialYear, initialMonth) {
        val baseMaxMonth = when {
            latestCal != null && latestCal.get(Calendar.YEAR) == maxAllowedYear -> latestCal.get(Calendar.MONTH)
            maxAllowedYear == currentYear -> currentMonth
            else -> Calendar.DECEMBER
        }
        if (initialYear == maxAllowedYear) maxOf(baseMaxMonth, initialMonth) else baseMaxMonth
    }

    // Crea la lista immutabile degli anni da mostrare nella griglia YEARS (es. [2026]).
    val availableYears = remember(minAllowedYear, maxAllowedYear) {
        (minAllowedYear..maxAllowedYear).toList()
    }

    // Lambda che restituisce l'intervallo `IntRange` dei mesi validi per un dato anno `year`.
    val validMonthsForYear: (Int) -> IntRange = { year ->
        val startMonth = if (year == minAllowedYear) minAllowedMonthInMinYear else Calendar.JANUARY
        val endMonth = if (year == maxAllowedYear) maxAllowedMonthInMaxYear else Calendar.DECEMBER
        // `coerceAtLeast` evita range invertiti nel caso limite in cui startMonth > endMonth.
        startMonth..endMonth.coerceAtLeast(startMonth)
    }

    // ====================================================================
    // 2. STATO INTERNO DELLA SELEZIONE E DEL MESE VISUALIZZATO
    // ====================================================================

    // Data effettivamente selezionata dall'utente (aggiornata al tap su un giorno/mese/anno).
    var selectedYear by remember(initialRawCal, minAllowedYear, maxAllowedYear) {
        mutableIntStateOf(initialYear.coerceIn(minAllowedYear, maxAllowedYear))
    }
    var selectedMonth by remember(initialRawCal, selectedYear) {
        mutableIntStateOf(initialMonth.coerceIn(validMonthsForYear(selectedYear)))
    }
    var selectedDay by remember(initialRawCal) {
        mutableIntStateOf(initialRawCal.get(Calendar.DAY_OF_MONTH))
    }

    // Anno e mese correntemente sfogliati nella griglia (possono differire da quelli selezionati
    // mentre l'utente usa le frecce `<` e `>` prima di toccare un nuovo giorno).
    var displayedYear by remember { mutableIntStateOf(selectedYear) }
    var displayedMonth by remember { mutableIntStateOf(selectedMonth) }

    // Modalità corrente della griglia (Giorni, Mesi o Anni).
    var viewMode by remember { mutableStateOf(CalendarPickerViewMode.DAYS) }

    // Flag booleani per abilitare/attenuare le frecce di navigazione mese precedente/successivo.
    val canGoPreviousMonth = displayedYear > minAllowedYear ||
            (displayedYear == minAllowedYear && displayedMonth > minAllowedMonthInMinYear)
    val canGoNextMonth = displayedYear < maxAllowedYear ||
            (displayedYear == maxAllowedYear && displayedMonth < maxAllowedMonthInMaxYear)

    // ====================================================================
    // 3. FORMATTER LOCALIZZATI E COSTRUZIONE CELLE DEL CALENDARIO
    // ====================================================================

    val previewFormatter = remember(locale) {
        SimpleDateFormat("EEE, dd MMM yyyy", locale)
    }
    val fullMonthFormatter = remember(locale) {
        SimpleDateFormat("MMMM", locale)
    }
    val shortMonthFormatter = remember(locale) {
        SimpleDateFormat("MMM", locale)
    }

    // Anteprima testuale nell'intestazione (es. "Mer, 09 Dic 2026" o "Wed, 09 Dec 2026").
    val formattedSelectedPreview = remember(selectedYear, selectedMonth, selectedDay, previewFormatter) {
        val cal = Calendar.getInstance().apply {
            clear()
            set(selectedYear, selectedMonth, selectedDay)
        }
        previewFormatter
            .format(Date(cal.timeInMillis))
            .replaceFirstChar { it.titlecase(locale) }
    }

    // Nome completo del mese visualizzato (es. "Dicembre" / "December").
    val displayedFullMonthLabel = remember(displayedYear, displayedMonth, fullMonthFormatter) {
        val cal = Calendar.getInstance().apply {
            clear()
            set(displayedYear, displayedMonth, 1)
        }
        fullMonthFormatter
            .format(Date(cal.timeInMillis))
            .replaceFirstChar { it.titlecase(locale) }
    }

    // Nome abbreviato del mese visualizzato senza punto finale (es. "Dic" / "Dec").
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

    // Lista dei 12 mesi abbreviati ("Gen".."Dic") per la griglia MONTHS.
    val monthLabels = remember(locale, shortMonthFormatter) {
        val cal = Calendar.getInstance()
        (Calendar.JANUARY..Calendar.DECEMBER).map { monthIndex ->
            cal.clear()
            // Usa un anno non bisestile di riferimento (2026) solo per estrarre i nomi dei mesi.
            cal.set(2026, monthIndex, 1)
            shortMonthFormatter
                .format(Date(cal.timeInMillis))
                .trimEnd('.')
                .replaceFirstChar { it.titlecase(locale) }
        }
    }

    // Iniziali dei 7 giorni della settimana ordinate in base al primo giorno della settimana
    // del Locale corrente (es. Lunedì in Italia, Domenica negli USA).
    val weekdayHeaders = remember(locale) {
        val cal = Calendar.getInstance()
        val firstDay = cal.firstDayOfWeek
        // "EEEEE" produce la singola lettera iniziale del giorno (es. L, M, M, G, V, S, D).
        val formatter = SimpleDateFormat("EEEEE", locale)
        (0 until 7).map { offset ->
            // Formula modulare per ciclare 1..7 partendo da `firstDayOfWeek`.
            val dayOfWeek = ((firstDay - 1 + offset) % 7) + 1
            cal.set(Calendar.DAY_OF_WEEK, dayOfWeek)
            formatter.format(cal.time).uppercase(locale)
        }
    }

    // Genera la lista piatta di celle (multiplo di 7) per il mese correntemente visualizzato:
    // - `null` rappresenta gli spazi vuoti prima del giorno 1 e dopo l'ultimo giorno del mese.
    // - `Int` (1..31) rappresenta i giorni effettivi del mese.
    val calendarCells = remember(displayedYear, displayedMonth) {
        val monthCal = Calendar.getInstance().apply {
            clear()
            set(displayedYear, displayedMonth, 1)
        }
        val firstDayOfWeek = monthCal.firstDayOfWeek
        val currentDayOfWeek = monthCal.get(Calendar.DAY_OF_WEEK)
        // Numero di celle vuote iniziali prima del 1° del mese (sempre nell'intervallo 0..6).
        val leadingEmptyCells = (currentDayOfWeek - firstDayOfWeek + 7) % 7
        val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)

        buildList {
            repeat(leadingEmptyCells) { add(null) }
            for (day in 1..daysInMonth) {
                add(day)
            }
            // Completa l'ultima riga fino a un multiplo di 7 per allineare le colonne.
            while (size % 7 != 0) {
                add(null)
            }
        }
    }

    // ====================================================================
    // 4. CALLBACK DI NAVIGAZIONE E CONFERMA
    // ====================================================================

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
        // Se era selezionato il 31 e il nuovo mese ha solo 30 (o 28/29) giorni,
        // riduce `selectedDay` all'ultimo giorno valido del mese per evitare date invalide.
        val maxDay = Calendar.getInstance().apply {
            clear()
            set(displayedYear, month, 1)
        }.getActualMaximum(Calendar.DAY_OF_MONTH)
        if (selectedDay > maxDay) selectedDay = maxDay
        viewMode = CalendarPickerViewMode.DAYS
    }

    val handleYearSelected: (Int) -> Unit = { year ->
        // Garantisce che il mese resti entro i limiti validi del nuovo anno scelto.
        val clampedMonth = displayedMonth.coerceIn(validMonthsForYear(year))
        displayedYear = year
        displayedMonth = clampedMonth
        selectedYear = year
        selectedMonth = clampedMonth
        // Gestisce anche il passaggio da anno bisestile (29 febbraio) a non bisestile (28 febbraio).
        val maxDay = Calendar.getInstance().apply {
            clear()
            set(year, clampedMonth, 1)
        }.getActualMaximum(Calendar.DAY_OF_MONTH)
        if (selectedDay > maxDay) selectedDay = maxDay
        viewMode = CalendarPickerViewMode.DAYS
    }

    val confirmSelection: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
        // Costruisce il timestamp a mezzanotte UTC (00:00:00.000) perché `HistoryFilterState`
        // si aspetta millisecondi UTC puri (come il MaterialDatePicker standard) per poi
        // convertirli nell'orario locale di inizio (00:00) o fine giornata (23:59).
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(selectedYear, selectedMonth, selectedDay, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        onConfirmUtcMillis(utcCal.timeInMillis)
    }

    // ====================================================================
    // 5. LAYOUT ADATTIVO (LANDSCAPE SPLIT VS PORTRAIT)
    // ====================================================================

    // `BoxWithConstraints` espone `maxWidth` e `maxHeight` effettivi concessi dal BottomSheet,
    // permettendo di adattare il layout in tempo reale anche in split-screen o rotazione.
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        // Attiva il layout split affiancato in QUALSIASI orientamento orizzontale (sia telefono
        // che tablet in landscape), evitando che su tablet il calendario diventi troppo alto.
        val isLandscape = maxWidth > maxHeight

        // Distingue uno schermo orizzontale compatto (smartphone, < 480 dp) da uno ampio (tablet).
        val isCompactPhoneLandscape = isLandscape && maxHeight < 480.dp

        if (isLandscape) {
            // ============================================================
            // RAMO A: LAYOUT LANDSCAPE SPLIT (TELEFONO E TABLET)
            // ============================================================
            // Su tablet diamo leggermente più spazio alla colonna sinistra (40%) così
            // anche i nomi completi dei mesi (es. "Settembre", "Dicembre") entrano comodamente.
            val leftPaneWeight = if (isCompactPhoneLandscape) 0.38f else 0.40f
            val rightPaneWeight = 1f - leftPaneWeight

            // `IntrinsicSize.Max` fa sì che la colonna sinistra assuma esattamente la stessa
            // altezza della griglia calendario a destra, ancorando i pulsanti in basso.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(if (isCompactPhoneLandscape) 14.dp else 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Colonna sinistra: intestazione, selettori Mese/Anno, frecce e pulsanti azione
                Column(
                    modifier = Modifier
                        .weight(leftPaneWeight)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(if (isCompactPhoneLandscape) 10.dp else 14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DateRange,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(if (isCompactPhoneLandscape) 22.dp else 25.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = if (isCompactPhoneLandscape) {
                                        MaterialTheme.typography.labelSmall
                                    } else {
                                        MaterialTheme.typography.labelMedium
                                    },
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                AutoResizedText(
                                    text = formattedSelectedPreview,
                                    style = if (isCompactPhoneLandscape) {
                                        MaterialTheme.typography.titleMedium
                                    } else {
                                        MaterialTheme.typography.titleLarge
                                    },
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // Riga controlli: pillola Mese + pillola Anno + frecce mese prec/succ
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SelectorTogglePill(
                                // Su telefono landscape usa l'abbreviazione ("Dic") per salvare spazio;
                                // su tablet landscape usa il nome completo ("Dicembre").
                                label = if (isCompactPhoneLandscape) {
                                    displayedShortMonthLabel
                                } else {
                                    displayedFullMonthLabel
                                },
                                isExpanded = viewMode == CalendarPickerViewMode.MONTHS,
                                compact = isCompactPhoneLandscape,
                                onToggle = {
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    viewMode = if (viewMode == CalendarPickerViewMode.MONTHS) {
                                        CalendarPickerViewMode.DAYS
                                    } else {
                                        CalendarPickerViewMode.MONTHS
                                    }
                                },
                                modifier = Modifier.weight(1.15f)
                            )

                            SelectorTogglePill(
                                label = "$displayedYear",
                                isExpanded = viewMode == CalendarPickerViewMode.YEARS,
                                compact = isCompactPhoneLandscape,
                                onToggle = {
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    viewMode = if (viewMode == CalendarPickerViewMode.YEARS) {
                                        CalendarPickerViewMode.DAYS
                                    } else {
                                        CalendarPickerViewMode.YEARS
                                    }
                                },
                                modifier = Modifier.weight(0.85f)
                            )

                            // Mostra le frecce `<` e `>` solo quando si sta visualizzando la griglia giorni
                            AnimatedVisibility(
                                visible = viewMode == CalendarPickerViewMode.DAYS,
                                enter = fadeIn(tween(150, easing = FastOutSlowInEasing)),
                                exit = fadeOut(tween(90, easing = LinearOutSlowInEasing))
                            ) {
                                val navBtnSize = if (isCompactPhoneLandscape) 32.dp else 36.dp
                                val navIconSize = if (isCompactPhoneLandscape) 18.dp else 20.dp
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    // `graphicsLayer { alpha = ... }` applica la trasparenza direttamente
                                    // in fase di disegno sulla GPU senza ricomporre il pulsante.
                                    Box(modifier = Modifier.graphicsLayer { alpha = if (canGoPreviousMonth) 1f else 0.35f }) {
                                        ScoreCounterSquareIconButton(
                                            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                            contentDescription = stringResource(R.string.desc_mese_precedente),
                                            size = navBtnSize,
                                            iconSize = navIconSize,
                                            cornerRadius = 10.dp,
                                            onClick = onPreviousMonth
                                        )
                                    }
                                    Box(modifier = Modifier.graphicsLayer { alpha = if (canGoNextMonth) 1f else 0.35f }) {
                                        ScoreCounterSquareIconButton(
                                            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = stringResource(R.string.desc_mese_successivo),
                                            size = navBtnSize,
                                            iconSize = navIconSize,
                                            cornerRadius = 10.dp,
                                            onClick = onNextMonth
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Pulsanti Annulla e Conferma ancorati in basso nella colonna sinistra
                    val actionBtnHeight = if (isCompactPhoneLandscape) 42.dp else 46.dp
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
                                .height(actionBtnHeight)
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
                                .height(actionBtnHeight)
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

                // Colonna destra: contenitore della griglia Giorni / Mesi / Anni
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                    modifier = Modifier.weight(rightPaneWeight)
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
                        isLandscapeSplit = true,
                        isCompactPhoneLandscape = isCompactPhoneLandscape,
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
            // RAMO B: LAYOUT PORTRAIT (SMARTPHONE E TABLET VERTICALE)
            // ============================================================
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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

                // `widthIn(max = 460.dp)` impedisce alla griglia con celle quadrate (`aspectRatio(1f)`)
                // di dilatarsi eccessivamente sui tablet tenuti in verticale.
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .widthIn(max = 460.dp)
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
                            isLandscapeSplit = false,
                            isCompactPhoneLandscape = false,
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

/**
 * Pillola interattiva per aprire/chiudere il selettore Mese o Anno, con rotazione animata
 * della freccetta (`arrowRotation`) e colori sincronizzati allo stato `isExpanded`.
 */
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

    // Ruota l'icona di 180 gradi quando il rispettivo menu (Mesi o Anni) è aperto.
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
            // `weight(1f, fill = false)` permette ad AutoResizedText di ridurre il font
            // se il nome del mese è lungo (es. "Settembre"), senza mai schiacciare la freccia.
            AutoResizedText(
                text = label,
                style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = pillTextColor,
                textAlign = TextAlign.Start,
                modifier = Modifier.weight(1f, fill = false)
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

/**
 * Contenuto centrale del calendario che gestisce il cambio fluido tra:
 * - Griglia Giorni ([CalendarPickerViewMode.DAYS])
 * - Griglia Mesi ([CalendarPickerViewMode.MONTHS])
 * - Griglia Anni ([CalendarPickerViewMode.YEARS])
 */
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
    isLandscapeSplit: Boolean,
    isCompactPhoneLandscape: Boolean,
    haptic: HapticFeedback,
    onMonthSelected: (Int) -> Unit,
    onYearSelected: (Int) -> Unit,
    onDaySelected: (Int) -> Unit
) {
    val density = LocalDensity.current

    // Spaziature calibrate in base al tipo di schermo:
    // - Smartphone landscape: ultra-compatto (33 dp a cella) per stare in ~330 dp verticali.
    // - Tablet landscape: proporzionato (42 dp a cella) per non riempire tutto il tablet.
    // - Portrait: celle quadrate (`aspectRatio(1f)`).
    val containerPadding = when {
        isCompactPhoneLandscape -> 8.dp
        isLandscapeSplit -> 12.dp
        else -> 0.dp
    }
    val rowSpacing = if (isCompactPhoneLandscape) 3.dp else 5.dp
    val colSpacing = if (isCompactPhoneLandscape) 3.dp else 4.dp

    // Memorizza l'altezza reale in pixel della griglia dei giorni quando viene misurata.
    // Quando l'utente apre Mesi o Anni, questo valore viene riutilizzato per mantenere
    // esattamente la stessa altezza del contenitore ed evitare salti del BottomSheet.
    var daysGridHeightPx by remember { mutableIntStateOf(0) }
    val minStableHeight = remember(daysGridHeightPx, density, isLandscapeSplit, isCompactPhoneLandscape) {
        if (daysGridHeightPx > 0) {
            with(density) { daysGridHeightPx.toDp() }
        } else {
            when {
                isCompactPhoneLandscape -> 210.dp
                isLandscapeSplit -> 290.dp
                else -> 264.dp
            }
        }
    }

    AnimatedContent(
        targetState = viewMode,
        transitionSpec = {
            // Entrata con leggero zoom-in (da 94% a 100%) e fade-in; uscita rapida con fade-out.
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
                val pillHeight = if (isCompactPhoneLandscape) 36.dp else 42.dp
                val gridGap = if (isCompactPhoneLandscape) 6.dp else 10.dp

                // NOTA ARCHITETTURALE:
                // Il `Box` esterno impone l'altezza fissa `minStableHeight` e centra il contenuto
                // (`Alignment.Center`). Il `verticalScroll` va messo sulla `Column` INTERNA (non sul
                // Box esterno): in questo modo, finché le 4 righe di mesi sono più basse del Box,
                // restano perfettamente centrate verticalmente; se invece il font di sistema è enorme,
                // la Column interna diventa scorrevole senza rompere l'allineamento.
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(minStableHeight)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(gridGap)
                    ) {
                        // Suddivide i 12 mesi in 4 righe da 3 colonne ciascuna.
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
                val pillHeight = if (isCompactPhoneLandscape) 38.dp else 42.dp
                val gridGap = if (isCompactPhoneLandscape) 8.dp else 10.dp

                // Stesso pattern del selettore Mesi: `height(minStableHeight)` sul Box esterno
                // + `verticalScroll` sulla Column interna, così un singolo anno (es. 2026)
                // appare centrato esattamente nel mezzo del riquadro.
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(minStableHeight)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(gridGap)
                    ) {
                        if (availableYears.size < 3) {
                            // Con 1 o 2 anni disponibili centra le pillole con larghezza fissa
                            // invece di allargarle a tutta riga.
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
                                        modifier = Modifier.width(if (isCompactPhoneLandscape) 96.dp else 112.dp)
                                    )
                                }
                            }
                        } else {
                            // Con 3 o più anni usa una griglia regolare a 3 colonne.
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
                                    // Aggiunge Spacer con lo stesso `weight(1f)` per allineare
                                    // l'ultima riga se non è completa (es. 4 o 5 anni).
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
                    verticalArrangement = Arrangement.spacedBy(if (isCompactPhoneLandscape) 4.dp else 6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        // Registra l'altezza reale della griglia giorni per stabilizzare
                        // le viste Mesi e Anni.
                        .onSizeChanged { size ->
                            if (size.height > 0) {
                                daysGridHeightPx = size.height
                            }
                        }
                ) {
                    // Intestazione con le iniziali dei 7 giorni della settimana
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(colSpacing)
                    ) {
                        weekdayHeaders.forEach { dayLetter ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(if (isCompactPhoneLandscape) 18.dp else 22.dp)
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

                    // Righe settimanali (7 celle per riga)
                    Column(verticalArrangement = Arrangement.spacedBy(rowSpacing)) {
                        calendarCells.chunked(7).forEach { week ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(colSpacing)
                            ) {
                                week.forEach { dayNumber ->
                                    // In landscape (telefono o tablet) usiamo un'altezza fissa
                                    // invece di `aspectRatio(1f)`, così su tablet ogni cella
                                    // misura ~58x42 dp anziché espandersi in altezza.
                                    val cellSizingModifier = when {
                                        isCompactPhoneLandscape -> Modifier
                                            .weight(1f)
                                            .height(33.dp)
                                        isLandscapeSplit -> Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                        else -> Modifier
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
                                            compact = isCompactPhoneLandscape,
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

/**
 * Pillola selezionabile usata nelle griglie Mesi e Anni, dotata di feedback elastico
 * al tocco (`spring`) e stato disabilitato per i mesi fuori dall'intervallo consentito.
 */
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
                    // `tnum` (tabular numerals) allinea le cifre alla stessa larghezza
                    // evitando micro-spostamenti visivi tra numeri diversi.
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = textColor,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Singola cella numerica del calendario che distingue visivamente tre stati:
 * 1. Giorno selezionato (`isSelected`): sfondo primario pieno e testo contrastato.
 * 2. Giorno odierno (`isToday`): sfondo primario tenue (14%) e bordo evidenziato.
 * 3. Giorno normale: superficie neutra leggera.
 */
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