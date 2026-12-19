    package com.n380.scorecounter.ui.common

    import androidx.compose.animation.animateColorAsState
    import androidx.compose.animation.core.RepeatMode
    import androidx.compose.animation.core.Spring
    import androidx.compose.animation.core.animateDpAsState
    import androidx.compose.animation.core.animateFloat
    import androidx.compose.animation.core.animateFloatAsState
    import androidx.compose.animation.core.infiniteRepeatable
    import androidx.compose.animation.core.rememberInfiniteTransition
    import androidx.compose.animation.core.spring
    import androidx.compose.animation.core.tween
    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.background
    import androidx.compose.foundation.clickable
    import androidx.compose.foundation.gestures.awaitEachGesture
    import androidx.compose.foundation.gestures.awaitFirstDown
    import androidx.compose.foundation.gestures.waitForUpOrCancellation
    import androidx.compose.foundation.interaction.MutableInteractionSource
    import androidx.compose.foundation.layout.Arrangement
    import androidx.compose.foundation.layout.Box
    import androidx.compose.foundation.layout.BoxWithConstraints
    import androidx.compose.foundation.layout.Column
    import androidx.compose.foundation.layout.IntrinsicSize
    import androidx.compose.foundation.layout.PaddingValues
    import androidx.compose.foundation.layout.Row
    import androidx.compose.foundation.layout.Spacer
    import androidx.compose.foundation.layout.fillMaxHeight
    import androidx.compose.foundation.layout.fillMaxSize
    import androidx.compose.foundation.layout.fillMaxWidth
    import androidx.compose.foundation.layout.height
    import androidx.compose.foundation.layout.padding
    import androidx.compose.foundation.layout.size
    import androidx.compose.foundation.layout.width
    import androidx.compose.foundation.shape.CircleShape
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.foundation.text.BasicTextField
    import androidx.compose.foundation.text.KeyboardActions
    import androidx.compose.foundation.text.KeyboardOptions
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.automirrored.filled.ArrowBack
    import androidx.compose.material.icons.filled.Alarm
    import androidx.compose.material.icons.filled.Check
    import androidx.compose.material.icons.rounded.KeyboardArrowDown
    import androidx.compose.material.icons.rounded.KeyboardArrowUp
    import androidx.compose.material3.Button
    import androidx.compose.material3.ButtonDefaults
    import androidx.compose.material3.HorizontalDivider
    import androidx.compose.material3.Icon
    import androidx.compose.material3.MaterialTheme
    import androidx.compose.material3.OutlinedButton
    import androidx.compose.material3.Surface
    import androidx.compose.material3.Text
    import androidx.compose.runtime.Composable
    import androidx.compose.runtime.getValue
    import androidx.compose.runtime.mutableIntStateOf
    import androidx.compose.runtime.mutableStateOf
    import androidx.compose.runtime.remember
    import androidx.compose.runtime.rememberCoroutineScope
    import androidx.compose.runtime.rememberUpdatedState
    import androidx.compose.runtime.setValue
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.draw.alpha
    import androidx.compose.ui.focus.FocusManager
    import androidx.compose.ui.focus.FocusRequester
    import androidx.compose.ui.focus.focusRequester
    import androidx.compose.ui.focus.onFocusChanged
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.graphics.SolidColor
    import androidx.compose.ui.graphics.graphicsLayer
    import androidx.compose.ui.graphics.luminance
    import androidx.compose.ui.graphics.vector.ImageVector
    import androidx.compose.ui.hapticfeedback.HapticFeedback
    import androidx.compose.ui.hapticfeedback.HapticFeedbackType
    import androidx.compose.ui.input.pointer.pointerInput
    import androidx.compose.ui.platform.LocalFocusManager
    import androidx.compose.ui.platform.LocalHapticFeedback
    import androidx.compose.ui.res.stringResource
    import androidx.compose.ui.text.TextStyle
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.text.input.ImeAction
    import androidx.compose.ui.text.input.KeyboardType
    import androidx.compose.ui.text.style.TextAlign
    import androidx.compose.ui.unit.Dp
    import androidx.compose.ui.unit.TextUnit
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.sp
    import androidx.compose.ui.zIndex
    import com.n380.scorecounter.R
    import java.util.Locale
    import kotlinx.coroutines.delay
    import kotlinx.coroutines.isActive
    import kotlinx.coroutines.launch

    /**
     * ====================================================================
     * COMPONENTE COMUNE: SELETTORE ORA/DURATA IBRIDO (ScoreCounterTimePickerPage)
     * ====================================================================
     * Stile Material 3 Expressive:
     * - Elimina i contenitori annidati superflui: le due unità ("Ore" / "Minuti") poggiano
     *   direttamente sulla superficie del dialog come due capsule connesse (▲ + valore + ▼).
     * - I due punti (:) sono disegnati geometricamente e allineati strictly alla riga dei numeri.
     * - Feedback tattile e visivo su ogni interazione: morphing degli angoli e scala elastica
     *   sul campo in modifica, pressione animata sui pulsanti stepper e aptica stratificata.
     * - Layout adattivo DRY: verticale in portrait/tablet e Two-Pane in landscape compatto.
     */
    @Composable
    fun ScoreCounterTimePickerPage(
        title: String,
        initialHour: Int,
        initialMinute: Int,
        isEndBound: Boolean,
        onBack: () -> Unit,
        onConfirmTime: (hour: Int, minute: Int) -> Unit,
        modifier: Modifier = Modifier
    ) {
        val haptic = LocalHapticFeedback.current
        val focusManager = LocalFocusManager.current

        var hour by remember { mutableIntStateOf(initialHour.coerceIn(0, 23)) }
        var minute by remember { mutableIntStateOf(initialMinute.coerceIn(0, 59)) }

        var hourBeforeFocus by remember { mutableIntStateOf(hour) }
        var minuteBeforeFocus by remember { mutableIntStateOf(minute) }

        var hourInputText by remember { mutableStateOf("") }
        var minuteInputText by remember { mutableStateOf("") }

        var isHourFocused by remember { mutableStateOf(false) }
        var isMinuteFocused by remember { mutableStateOf(false) }

        val hourFocusRequester = remember { FocusRequester() }
        val minuteFocusRequester = remember { FocusRequester() }

        val handleHourInput: (String) -> Unit = { raw ->
            val digits = raw.filter { it.isDigit() }
            when {
                digits.isEmpty() -> {
                    hourInputText = ""
                    hour = hourBeforeFocus
                }
                digits.length == 1 -> {
                    val firstChar = digits[0]
                    val firstDigit = firstChar.digitToInt()
                    if (firstDigit > 2) {
                        hour = firstDigit
                        hourInputText = ""
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        minuteFocusRequester.requestFocus()
                    } else {
                        hour = firstDigit
                        hourInputText = firstChar.toString()
                    }
                }
                else -> {
                    val twoDigits = digits.take(2)
                    val parsed = twoDigits.toIntOrNull()
                    if (parsed != null && parsed in 0..23) {
                        hour = parsed
                        hourInputText = ""
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        minuteFocusRequester.requestFocus()
                    } else {
                        val validFirst = digits.take(1)
                        hourInputText = validFirst
                        hour = validFirst.toInt()
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }
            }
        }

        val handleMinuteInput: (String) -> Unit = { raw ->
            val digits = raw.filter { it.isDigit() }
            when {
                digits.isEmpty() -> {
                    minuteInputText = ""
                    minute = minuteBeforeFocus
                }
                digits.length == 1 -> {
                    val firstChar = digits[0]
                    val firstDigit = firstChar.digitToInt()
                    if (firstDigit > 5) {
                        minute = firstDigit
                        minuteInputText = ""
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        focusManager.clearFocus()
                    } else {
                        minute = firstDigit
                        minuteInputText = firstChar.toString()
                    }
                }
                else -> {
                    val twoDigits = digits.take(2)
                    val parsed = twoDigits.toIntOrNull()
                    if (parsed != null && parsed in 0..59) {
                        minute = parsed
                        minuteInputText = ""
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        focusManager.clearFocus()
                    } else {
                        val validFirst = digits.take(1)
                        minuteInputText = validFirst
                        minute = validFirst.toInt()
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }
            }
        }

        BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
            val isLandscapeCompact = maxHeight < 480.dp && maxWidth > maxHeight
            val isTablet = maxWidth >= 520.dp && !isLandscapeCompact

            val stepperHeight = when {
                isLandscapeCompact -> 42.dp
                isTablet -> 52.dp
                else -> 48.dp
            }
            val digitTileHeight = when {
                isLandscapeCompact -> 66.dp
                isTablet -> 104.dp
                else -> 92.dp
            }
            val numberFontSize = when {
                isLandscapeCompact -> 36.sp
                isTablet -> 58.sp
                else -> 52.sp
            }
            val actionButtonHeight = if (isTablet) 52.dp else 48.dp

            val onConfirmClick: () -> Unit = {
                focusManager.clearFocus()
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                onConfirmTime(hour, minute)
            }
            val onCancelClick: () -> Unit = {
                focusManager.clearFocus()
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onBack()
            }

            val selectorContent: @Composable () -> Unit = {
                TimeUnitsSelectorRow(
                    hour = hour,
                    minute = minute,
                    hourInputText = hourInputText,
                    minuteInputText = minuteInputText,
                    isHourFocused = isHourFocused,
                    isMinuteFocused = isMinuteFocused,
                    hourFocusRequester = hourFocusRequester,
                    minuteFocusRequester = minuteFocusRequester,
                    onHourFocusChanged = { focused ->
                        isHourFocused = focused
                        if (focused) {
                            hourBeforeFocus = hour
                            hourInputText = ""
                        }
                    },
                    onMinuteFocusChanged = { focused ->
                        isMinuteFocused = focused
                        if (focused) {
                            minuteBeforeFocus = minute
                            minuteInputText = ""
                        }
                    },
                    onHourInputChange = handleHourInput,
                    onMinuteInputChange = handleMinuteInput,
                    onHourIncrement = {
                        hour = (hour + 1) % 24
                        hourBeforeFocus = hour
                        hourInputText = ""
                    },
                    onHourDecrement = {
                        hour = if (hour - 1 < 0) 23 else hour - 1
                        hourBeforeFocus = hour
                        hourInputText = ""
                    },
                    onMinuteIncrement = {
                        minute = (minute + 1) % 60
                        minuteBeforeFocus = minute
                        minuteInputText = ""
                    },
                    onMinuteDecrement = {
                        minute = if (minute - 1 < 0) 59 else minute - 1
                        minuteBeforeFocus = minute
                        minuteInputText = ""
                    },
                    isCompact = isLandscapeCompact,
                    stepperHeight = stepperHeight,
                    digitTileHeight = digitTileHeight,
                    numberFontSize = numberFontSize,
                    haptic = haptic,
                    focusManager = focusManager
                )
            }

            if (isLandscapeCompact) {
                // Layout Two-Pane in landscape compatto: titolo + azioni impilate a sinistra, selettore a destra
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.42f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (title.isNotEmpty()) {
                            TimePickerHeader(
                                title = title,
                                isCompact = true
                            )
                        } else {
                            Spacer(modifier = Modifier.height(4.dp))
                        }

                        // Azioni impilate a piena larghezza per evitare testi compressi e garantire 48.dp
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ConfirmActionButton(
                                buttonHeight = actionButtonHeight,
                                onClick = onConfirmClick,
                                modifier = Modifier.fillMaxWidth()
                            )
                            CancelActionButton(
                                buttonHeight = actionButtonHeight,
                                onClick = onCancelClick,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Box(
                        modifier = Modifier.weight(0.58f),
                        contentAlignment = Alignment.Center
                    ) {
                        selectorContent()
                    }
                }
            } else {
                // Layout Portrait & Tablet: flusso verticale arioso senza contenitori superflui
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(if (isTablet) 24.dp else 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (title.isNotEmpty()) {
                        TimePickerHeader(
                            title = title,
                            isCompact = false
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (isTablet) 8.dp else 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        selectorContent()
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CancelActionButton(
                            buttonHeight = actionButtonHeight,
                            onClick = onCancelClick,
                            modifier = Modifier.weight(1f)
                        )
                        ConfirmActionButton(
                            buttonHeight = actionButtonHeight,
                            onClick = onConfirmClick,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    /**
     * Intestazione coerente con le Section Card dell'app (badge tonale + titolo + divider sottile).
     */
    @Composable
    private fun TimePickerHeader(
        title: String,
        isCompact: Boolean
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 10.dp else 12.dp)
            ) {
                Surface(
                    modifier = Modifier.size(if (isCompact) 32.dp else 38.dp),
                    shape = RoundedCornerShape(if (isCompact) 10.dp else 12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Alarm,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(if (isCompact) 18.dp else 20.dp)
                        )
                    }
                }

                AutoResizedText(
                    text = title,
                    style = if (isCompact) {
                        MaterialTheme.typography.titleMedium
                    } else {
                        MaterialTheme.typography.titleLarge
                    },
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(top = if (isCompact) 10.dp else 14.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            )
        }
    }

    /**
     * Griglia allineata a 4 righe condivisa tra portrait e landscape:
     * 1) Etichette ("Ore" / "Minuti")
     * 2) Pulsanti stepper superiori (▲)
     * 3) Riquadri numerici affiancati ai due punti (:) -> allineamento verticale garantito al pixel
     * 4) Pulsanti stepper inferiori (▼)
     */
    @Composable
    private fun TimeUnitsSelectorRow(
        hour: Int,
        minute: Int,
        hourInputText: String,
        minuteInputText: String,
        isHourFocused: Boolean,
        isMinuteFocused: Boolean,
        hourFocusRequester: FocusRequester,
        minuteFocusRequester: FocusRequester,
        onHourFocusChanged: (Boolean) -> Unit,
        onMinuteFocusChanged: (Boolean) -> Unit,
        onHourInputChange: (String) -> Unit,
        onMinuteInputChange: (String) -> Unit,
        onHourIncrement: () -> Unit,
        onHourDecrement: () -> Unit,
        onMinuteIncrement: () -> Unit,
        onMinuteDecrement: () -> Unit,
        isCompact: Boolean,
        stepperHeight: Dp,
        digitTileHeight: Dp,
        numberFontSize: TextUnit,
        haptic: HapticFeedback,
        focusManager: FocusManager
    ) {
        val hourLabel = stringResource(R.string.label_ore)
        val minuteLabel = stringResource(R.string.label_minuti)

        val outerCapRadius = if (isCompact) 18.dp else 24.dp
        val innerCapRadius = if (isCompact) 6.dp else 8.dp
        val tileGap = if (isCompact) 3.dp else 4.dp
        val colonColumnWidth = if (isCompact) 24.dp else 32.dp

        val topCapShape = RoundedCornerShape(
            topStart = outerCapRadius,
            topEnd = outerCapRadius,
            bottomStart = innerCapRadius,
            bottomEnd = innerCapRadius
        )
        val bottomCapShape = RoundedCornerShape(
            topStart = innerCapRadius,
            topEnd = innerCapRadius,
            bottomStart = outerCapRadius,
            bottomEnd = outerCapRadius
        )

        Column(modifier = Modifier.fillMaxWidth()) {
            // Riga 1: Etichette Ore / Minuti
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TimeUnitLabel(
                    text = hourLabel,
                    isActive = isHourFocused,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(colonColumnWidth))
                TimeUnitLabel(
                    text = minuteLabel,
                    isActive = isMinuteFocused,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(if (isCompact) 6.dp else 10.dp))

            // Riga 2: Pulsanti ▲ connessi alla sommità delle capsule
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RepeatableTimeStepButton(
                    icon = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = stringResource(R.string.desc_aumenta_unita_tempo, hourLabel),
                    shape = topCapShape,
                    height = stepperHeight,
                    iconSize = if (isCompact) 22.dp else 26.dp,
                    onPressStart = { focusManager.clearFocus() },
                    onStep = onHourIncrement,
                    haptic = haptic,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(colonColumnWidth))
                RepeatableTimeStepButton(
                    icon = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = stringResource(R.string.desc_aumenta_unita_tempo, minuteLabel),
                    shape = topCapShape,
                    height = stepperHeight,
                    iconSize = if (isCompact) 22.dp else 26.dp,
                    onPressStart = { focusManager.clearFocus() },
                    onStep = onMinuteIncrement,
                    haptic = haptic,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(tileGap))

            // Riga 3: Hero tile numerici + separatore geometrico centrato perfettamente sui numeri
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EditableTimeDigitTile(
                    value = hour,
                    inputText = hourInputText,
                    isFocused = isHourFocused,
                    isCompact = isCompact,
                    height = digitTileHeight,
                    fontSize = numberFontSize,
                    focusRequester = hourFocusRequester,
                    imeAction = ImeAction.Next,
                    onImeAction = { minuteFocusRequester.requestFocus() },
                    onFocusChanged = onHourFocusChanged,
                    onInputTextChange = onHourInputChange,
                    modifier = Modifier.weight(1f)
                )

                TimeColonDots(
                    isAnyFocused = isHourFocused || isMinuteFocused,
                    isCompact = isCompact,
                    modifier = Modifier.width(colonColumnWidth)
                )

                EditableTimeDigitTile(
                    value = minute,
                    inputText = minuteInputText,
                    isFocused = isMinuteFocused,
                    isCompact = isCompact,
                    height = digitTileHeight,
                    fontSize = numberFontSize,
                    focusRequester = minuteFocusRequester,
                    imeAction = ImeAction.Done,
                    onImeAction = { focusManager.clearFocus() },
                    onFocusChanged = onMinuteFocusChanged,
                    onInputTextChange = onMinuteInputChange,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(tileGap))

            // Riga 4: Pulsanti ▼ connessi alla base delle capsule
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RepeatableTimeStepButton(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.desc_riduci_unita_tempo, hourLabel),
                    shape = bottomCapShape,
                    height = stepperHeight,
                    iconSize = if (isCompact) 22.dp else 26.dp,
                    onPressStart = { focusManager.clearFocus() },
                    onStep = onHourDecrement,
                    haptic = haptic,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(colonColumnWidth))
                RepeatableTimeStepButton(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.desc_riduci_unita_tempo, minuteLabel),
                    shape = bottomCapShape,
                    height = stepperHeight,
                    iconSize = if (isCompact) 22.dp else 26.dp,
                    onPressStart = { focusManager.clearFocus() },
                    onStep = onMinuteDecrement,
                    haptic = haptic,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    @Composable
    private fun TimeUnitLabel(
        text: String,
        isActive: Boolean,
        modifier: Modifier = Modifier
    ) {
        val labelColor by animateColorAsState(
            targetValue = if (isActive) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            animationSpec = tween(durationMillis = 180),
            label = "TimeUnitLabelColor"
        )

        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = labelColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = modifier
        )
    }

    /**
     * Separatore ":" disegnato con due punti circolari Material 3 Expressive, indipendente dalle
     * metriche verticali del font di sistema per un centraggio sempre perfetto tra i due numeri.
     */
    @Composable
    private fun TimeColonDots(
        isAnyFocused: Boolean,
        isCompact: Boolean,
        modifier: Modifier = Modifier
    ) {
        val dotColor by animateColorAsState(
            targetValue = if (isAnyFocused) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
            },
            animationSpec = tween(durationMillis = 200),
            label = "TimeColonColor"
        )

        val dotSize = if (isCompact) 5.dp else 6.5.dp
        val dotSpacing = if (isCompact) 8.dp else 11.dp

        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(dotSpacing)
        ) {
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .background(color = dotColor, shape = CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .background(color = dotColor, shape = CircleShape)
            )
        }
    }

    /**
     * Tile centrale editabile per Ore o Minuti:
     * - In stato idle usa superfici tonali neutre morbide (evita l'effetto "buco nero" in tema scuro).
     * - In stato focus morphing angolare, leggero bounce elastico (1.03f), primaryContainer, bordo
     *   primary da 2.dp e barra cursore pulsante in basso per segnalare la digitazione attiva.
     */
    @Composable
    private fun EditableTimeDigitTile(
        value: Int,
        inputText: String,
        isFocused: Boolean,
        isCompact: Boolean,
        height: Dp,
        fontSize: TextUnit,
        focusRequester: FocusRequester,
        imeAction: ImeAction,
        onImeAction: () -> Unit,
        onFocusChanged: (Boolean) -> Unit,
        onInputTextChange: (String) -> Unit,
        modifier: Modifier = Modifier
    ) {
        val isDarkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f

        val displayValueString = remember(value, inputText, isFocused) {
            if (isFocused && inputText.isNotEmpty()) {
                inputText
            } else {
                String.format(Locale.getDefault(), "%02d", value)
            }
        }

        // Colori neutri adattivi quando non selezionato per massimo stacco morbido dal dialog
        val idleContainerColor = if (isDarkTheme) {
            MaterialTheme.colorScheme.surfaceContainerHighest
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        }

        val containerColor by animateColorAsState(
            targetValue = if (isFocused) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                idleContainerColor
            },
            animationSpec = tween(durationMillis = 180),
            label = "DigitTileContainer"
        )

        val borderColor by animateColorAsState(
            targetValue = if (isFocused) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = if (isDarkTheme) 0.28f else 0.22f)
            },
            animationSpec = tween(durationMillis = 180),
            label = "DigitTileBorderColor"
        )

        val borderWidth by animateDpAsState(
            targetValue = if (isFocused) 2.dp else 1.dp,
            animationSpec = tween(durationMillis = 180),
            label = "DigitTileBorderWidth"
        )

        val cornerRadius by animateDpAsState(
            targetValue = when {
                isFocused && isCompact -> 18.dp
                isFocused -> 22.dp
                isCompact -> 8.dp
                else -> 10.dp
            },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "DigitTileCorner"
        )

        val scale by animateFloatAsState(
            targetValue = if (isFocused) 1.03f else 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "DigitTileScale"
        )

        val textColor by animateColorAsState(
            targetValue = if (isFocused) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            animationSpec = tween(durationMillis = 180),
            label = "DigitTileTextColor"
        )

        Surface(
            shape = RoundedCornerShape(cornerRadius),
            color = containerColor,
            border = BorderStroke(borderWidth, borderColor),
            shadowElevation = if (!isDarkTheme && !isFocused) 2.dp else 0.dp,
            modifier = modifier
                .height(height)
                .zIndex(if (isFocused) 1f else 0f)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    focusRequester.requestFocus()
                }
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Text(
                    text = displayValueString,
                    maxLines = 1,
                    softWrap = false,
                    style = TextStyle(
                        fontSize = fontSize,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        textAlign = TextAlign.Center,
                        fontFeatureSettings = "tnum"
                    )
                )

                // Indicatore cursore attivo in basso, composto solo quando il campo è in focus
                if (isFocused) {
                    val infiniteTransition = rememberInfiniteTransition(label = "CursorBlink")
                    val cursorAlpha by infiniteTransition.animateFloat(
                        initialValue = 1f,
                        targetValue = 0.2f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 550),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "CursorAlpha"
                    )

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = if (isCompact) 7.dp else 10.dp)
                            .width(if (isCompact) 22.dp else 28.dp)
                            .height(3.dp)
                            .alpha(cursorAlpha)
                            .background(
                                color = MaterialTheme.colorScheme.primary,
                                shape = CircleShape
                            )
                    )
                }

                // Input numerico invisibile per consentire la digitazione diretta da tastiera
                BasicTextField(
                    value = inputText,
                    onValueChange = onInputTextChange,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = imeAction
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { onImeAction() },
                        onDone = { onImeAction() }
                    ),
                    singleLine = true,
                    cursorBrush = SolidColor(Color.Transparent),
                    textStyle = TextStyle(color = Color.Transparent),
                    modifier = Modifier
                        .size(1.dp)
                        .focusRequester(focusRequester)
                        .onFocusChanged { state -> onFocusChanged(state.isFocused) }
                )
            }
        }
    }

    /**
     * Pulsante stepper (▲ / ▼) a capsula connessa con accelerazione progressiva sulla pressione
     * prolungata, feedback aptico nativo e micro-animazione elastica di scala e colore al tocco.
     */
    @Composable
    private fun RepeatableTimeStepButton(
        icon: ImageVector,
        contentDescription: String,
        shape: RoundedCornerShape,
        height: Dp,
        iconSize: Dp,
        onPressStart: () -> Unit,
        onStep: () -> Unit,
        haptic: HapticFeedback,
        modifier: Modifier = Modifier
    ) {
        val isDarkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
        val coroutineScope = rememberCoroutineScope()
        val currentOnPressStart by rememberUpdatedState(onPressStart)
        val currentOnStep by rememberUpdatedState(onStep)
        val currentHaptic by rememberUpdatedState(haptic)

        var isPressed by remember { mutableStateOf(false) }

        val pressScale by animateFloatAsState(
            targetValue = if (isPressed) 0.94f else 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessHigh
            ),
            label = "StepperPressScale"
        )

        val idleContainerColor = MaterialTheme.colorScheme.onSurface.copy(
            alpha = if (isDarkTheme) 0.09f else 0.06f
        )
        val containerColor by animateColorAsState(
            targetValue = if (isPressed) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                idleContainerColor
            },
            animationSpec = tween(durationMillis = 120),
            label = "StepperContainerColor"
        )

        val borderColor by animateColorAsState(
            targetValue = if (isPressed) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = if (isDarkTheme) 0.22f else 0.16f)
            },
            animationSpec = tween(durationMillis = 120),
            label = "StepperBorderColor"
        )

        val iconTint by animateColorAsState(
            targetValue = if (isPressed) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
            },
            animationSpec = tween(durationMillis = 120),
            label = "StepperIconTint"
        )

        Surface(
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = modifier
                .height(height)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        try {
                            isPressed = true
                            currentOnPressStart()
                            currentHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentOnStep()

                            var stepDelay = 400L
                            val minDelay = 70L
                            val accelerationFactor = 0.82f

                            val stepJob = coroutineScope.launch {
                                delay(stepDelay)
                                while (isActive) {
                                    currentHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    currentOnStep()
                                    delay(stepDelay)
                                    stepDelay = (stepDelay * accelerationFactor)
                                        .toLong()
                                        .coerceAtLeast(minDelay)
                                }
                            }

                            try {
                                waitForUpOrCancellation()
                            } finally {
                                stepJob.cancel()
                            }
                        } finally {
                            isPressed = false
                        }
                    }
                }
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = iconTint,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }

    /**
     * Pulsante secondario "Annulla" allineato allo stile pillola (raggio 20.dp) del Design System.
     */
    @Composable
    private fun CancelActionButton(
        buttonHeight: Dp,
        onClick: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        OutlinedButton(
            onClick = onClick,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurface
            ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
            modifier = modifier.height(buttonHeight)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            AutoResizedText(
                text = stringResource(R.string.btn_annulla),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }

    /**
     * Pulsante primario "Conferma" in stile FilledActionPill (raggio 20.dp, senza bordo ridondante).
     */
    @Composable
    private fun ConfirmActionButton(
        buttonHeight: Dp,
        onClick: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        Button(
            onClick = onClick,
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
            modifier = modifier.height(buttonHeight)
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            AutoResizedText(
                text = stringResource(R.string.btn_conferma),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
    }