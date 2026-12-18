    package com.n380.scorecounter.ui.common

    import androidx.compose.animation.animateColorAsState
    import androidx.compose.animation.core.tween
    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.clickable
    import androidx.compose.foundation.gestures.awaitEachGesture
    import androidx.compose.foundation.gestures.awaitFirstDown
    import androidx.compose.foundation.gestures.waitForUpOrCancellation
    import androidx.compose.foundation.interaction.MutableInteractionSource
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.foundation.text.BasicTextField
    import androidx.compose.foundation.text.KeyboardActions
    import androidx.compose.foundation.text.KeyboardOptions
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.automirrored.filled.ArrowBack
    import androidx.compose.material.icons.filled.Alarm
    import androidx.compose.material.icons.filled.Check
    import androidx.compose.material.icons.filled.KeyboardArrowDown
    import androidx.compose.material.icons.filled.KeyboardArrowUp
    import androidx.compose.material.icons.outlined.Schedule
    import androidx.compose.material3.*
    import androidx.compose.runtime.*
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.focus.FocusManager
    import androidx.compose.ui.focus.FocusRequester
    import androidx.compose.ui.focus.focusRequester
    import androidx.compose.ui.focus.onFocusChanged
    import androidx.compose.ui.graphics.SolidColor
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
    import com.n380.scorecounter.R
    import java.util.Locale
    import kotlinx.coroutines.delay
    import kotlinx.coroutines.isActive
    import kotlinx.coroutines.launch

    /**
     * ====================================================================
     * COMPONENTE COMUNE: PAGINA SELETTORE ORA DIGITALE IBRIDO (ScoreCounterTimePickerPage)
     * ====================================================================
     * 🧠 REFACTORING COMPONENTE CONDIVISO:
     * Estratto dal filtro dello storico sfide per consentirne il riutilizzo sia per la selezione
     * del range temporale nel filtro della Home, sia per impostare la durata massima della partita
     * nella schermata "Nuova sfida".
     *
     * Funzionalità:
     * - Digitazione diretta da tastiera toccando i riquadri di Ore o Minuti (con validazione 00..23 / 00..59).
     * - Pulsanti ▲ / ▼ per regolazione rapida ±1 con accelerazione progressiva sulla pressione prolungata.
     * - Layout adattivo: verticale in portrait/tablet e affiancato in landscape mobile.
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

            if (isLandscapeCompact) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.40f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // 🧠 INTESTAZIONE COERENTE CON LE SECTION CARD (Landscape)
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.size(32.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Alarm,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                AutoResizedText(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(top = 10.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onBack()
                                },
                                shape = RoundedCornerShape(13.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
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
                                onClick = {
                                    focusManager.clearFocus()
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    onConfirmTime(hour, minute)
                                },
                                shape = RoundedCornerShape(13.dp),
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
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
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                        modifier = Modifier.weight(0.60f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            EditableTimeUnitColumn(
                                label = stringResource(R.string.label_ore),
                                value = hour,
                                inputText = hourInputText,
                                isFocused = isHourFocused,
                                focusRequester = hourFocusRequester,
                                onFocusChanged = { focused ->
                                    isHourFocused = focused
                                    if (focused) {
                                        hourBeforeFocus = hour
                                        hourInputText = ""
                                    }
                                },
                                onInputTextChange = handleHourInput,
                                onIncrement = {
                                    hour = (hour + 1) % 24
                                    hourBeforeFocus = hour
                                    hourInputText = ""
                                },
                                onDecrement = {
                                    hour = if (hour - 1 < 0) 23 else hour - 1
                                    hourBeforeFocus = hour
                                    hourInputText = ""
                                },
                                stepperHeight = 32.dp,
                                numberFontSize = 32.sp,
                                haptic = haptic,
                                focusManager = focusManager,
                                modifier = Modifier.weight(1f)
                            )

                            Text(
                                text = ":",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )

                            EditableTimeUnitColumn(
                                label = stringResource(R.string.label_minuti),
                                value = minute,
                                inputText = minuteInputText,
                                isFocused = isMinuteFocused,
                                focusRequester = minuteFocusRequester,
                                onFocusChanged = { focused ->
                                    isMinuteFocused = focused
                                    if (focused) {
                                        minuteBeforeFocus = minute
                                        minuteInputText = ""
                                    }
                                },
                                onInputTextChange = handleMinuteInput,
                                onIncrement = {
                                    minute = (minute + 1) % 60
                                    minuteBeforeFocus = minute
                                    minuteInputText = ""
                                },
                                onDecrement = {
                                    minute = if (minute - 1 < 0) 59 else minute - 1
                                    minuteBeforeFocus = minute
                                    minuteInputText = ""
                                },
                                stepperHeight = 32.dp,
                                numberFontSize = 32.sp,
                                haptic = haptic,
                                focusManager = focusManager,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // 🧠 INTESTAZIONE COERENTE CON LE SECTION CARD DELL'APP (Badge icona tonale + Titolo + Divider):
                    // Rimuove la ripetizione ridondante dell'orario già visibile nei riquadri Ore/Minuti sottostanti.
                    if (title.isNotEmpty()) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.size(36.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Alarm,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                AutoResizedText(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(top = 12.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 18.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            EditableTimeUnitColumn(
                                label = stringResource(R.string.label_ore),
                                value = hour,
                                inputText = hourInputText,
                                isFocused = isHourFocused,
                                focusRequester = hourFocusRequester,
                                onFocusChanged = { focused ->
                                    isHourFocused = focused
                                    if (focused) {
                                        hourBeforeFocus = hour
                                        hourInputText = ""
                                    }
                                },
                                onInputTextChange = handleHourInput,
                                onIncrement = {
                                    hour = (hour + 1) % 24
                                    hourBeforeFocus = hour
                                    hourInputText = ""
                                },
                                onDecrement = {
                                    hour = if (hour - 1 < 0) 23 else hour - 1
                                    hourBeforeFocus = hour
                                    hourInputText = ""
                                },
                                stepperHeight = 36.dp,
                                numberFontSize = 42.sp,
                                haptic = haptic,
                                focusManager = focusManager,
                                modifier = Modifier.weight(1f)
                            )

                            Text(
                                text = ":",
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )

                            EditableTimeUnitColumn(
                                label = stringResource(R.string.label_minuti),
                                value = minute,
                                inputText = minuteInputText,
                                isFocused = isMinuteFocused,
                                focusRequester = minuteFocusRequester,
                                onFocusChanged = { focused ->
                                    isMinuteFocused = focused
                                    if (focused) {
                                        minuteBeforeFocus = minute
                                        minuteInputText = ""
                                    }
                                },
                                onInputTextChange = handleMinuteInput,
                                onIncrement = {
                                    minute = (minute + 1) % 60
                                    minuteBeforeFocus = minute
                                    minuteInputText = ""
                                },
                                onDecrement = {
                                    minute = if (minute - 1 < 0) 59 else minute - 1
                                    minuteBeforeFocus = minute
                                    minuteInputText = ""
                                },
                                stepperHeight = 36.dp,
                                numberFontSize = 42.sp,
                                haptic = haptic,
                                focusManager = focusManager,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                focusManager.clearFocus()
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onBack()
                            },
                            shape = RoundedCornerShape(16.dp),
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
                            onClick = {
                                focusManager.clearFocus()
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onConfirmTime(hour, minute)
                            },
                            shape = RoundedCornerShape(16.dp),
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
    private fun EditableTimeUnitColumn(
        label: String,
        value: Int,
        inputText: String,
        isFocused: Boolean,
        focusRequester: FocusRequester,
        onFocusChanged: (Boolean) -> Unit,
        onInputTextChange: (String) -> Unit,
        onIncrement: () -> Unit,
        onDecrement: () -> Unit,
        stepperHeight: Dp,
        numberFontSize: TextUnit,
        haptic: HapticFeedback,
        focusManager: FocusManager,
        modifier: Modifier = Modifier
    ) {
        val displayValueString = remember(value, inputText, isFocused) {
            if (isFocused && inputText.isNotEmpty()) {
                inputText
            } else {
                String.format(Locale.getDefault(), "%02d", value)
            }
        }

        val boxBorderColor by animateColorAsState(
            targetValue = if (isFocused) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
            },
            animationSpec = tween(durationMillis = 200),
            label = "BoxBorderAnimation"
        )

        val boxContainerColor by animateColorAsState(
            targetValue = if (isFocused) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
            } else {
                MaterialTheme.colorScheme.surface
            },
            animationSpec = tween(durationMillis = 200),
            label = "BoxContainerAnimation"
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = modifier
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(6.dp))

            RepeatableTimeStepButton(
                icon = Icons.Filled.KeyboardArrowUp,
                contentDescription = stringResource(R.string.desc_aumenta_unita_tempo, label),
                onPressStart = { focusManager.clearFocus() },
                onStep = onIncrement,
                height = stepperHeight,
                haptic = haptic,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(6.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = boxContainerColor,
                border = BorderStroke(if (isFocused) 2.dp else 1.dp, boxBorderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        focusRequester.requestFocus()
                    }
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    Text(
                        text = displayValueString,
                        style = TextStyle(
                            fontSize = numberFontSize,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            fontFeatureSettings = "tnum"
                        )
                    )

                    BasicTextField(
                        value = inputText,
                        onValueChange = onInputTextChange,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(onNext = { focusManager.clearFocus() }),
                        singleLine = true,
                        cursorBrush = SolidColor(androidx.compose.ui.graphics.Color.Transparent),
                        textStyle = TextStyle(color = androidx.compose.ui.graphics.Color.Transparent),
                        modifier = Modifier
                            .size(1.dp)
                            .focusRequester(focusRequester)
                            .onFocusChanged { state -> onFocusChanged(state.isFocused) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            RepeatableTimeStepButton(
                icon = Icons.Filled.KeyboardArrowDown,
                contentDescription = stringResource(R.string.desc_riduci_unita_tempo, label),
                onPressStart = { focusManager.clearFocus() },
                onStep = onDecrement,
                height = stepperHeight,
                haptic = haptic,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    @Composable
    private fun RepeatableTimeStepButton(
        icon: ImageVector,
        contentDescription: String,
        onPressStart: () -> Unit,
        onStep: () -> Unit,
        height: Dp,
        haptic: HapticFeedback,
        modifier: Modifier = Modifier
    ) {
        val coroutineScope = rememberCoroutineScope()
        val currentOnPressStart by rememberUpdatedState(onPressStart)
        val currentOnStep by rememberUpdatedState(onStep)
        val currentHaptic by rememberUpdatedState(haptic)

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)),
            modifier = modifier
                .height(height)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        currentOnPressStart()
                        currentHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        currentOnStep()

                        var initialDelay = 400L
                        val minDelay = 70L
                        val accelerationFactor = 0.82f

                        val stepJob = coroutineScope.launch {
                            delay(initialDelay)
                            while (isActive) {
                                currentHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                currentOnStep()
                                delay(initialDelay)
                                initialDelay = (initialDelay * accelerationFactor)
                                    .toLong()
                                    .coerceAtLeast(minDelay)
                            }
                        }

                        waitForUpOrCancellation()
                        stepJob.cancel()
                    }
                }
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }