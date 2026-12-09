package com.n380.scorecounter.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.n380.scorecounter.R
import com.n380.scorecounter.ui.common.AutoResizedText
import java.util.Locale

/**
 * ====================================================================
 * PAGINA SELETTORE ORA DIGITALE IBRIDO (ScoreCounterTimePickerPage)
 * ====================================================================
 * - Digitazione diretta da tastiera toccando i riquadri di Ore o Minuti,
 *   con passaggio automatico dalle ore ai minuti e validazione 00..23 / 00..59.
 * - Pulsanti ▲ / ▼ per regolazione rapida ±1.
 * - Layout adattivo: verticale in portrait/tablet, split affiancato
 *   in landscape su smartphone.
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

    val formattedTimePreview = remember(hour, minute) {
        String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
    }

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
                    // Ignora la seconda cifra se supera 23 (es. 29) mantenendo la prima cifra valida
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
            // ============================================================
            // LAYOUT LANDSCAPE MOBILE (AFFIANCATO E COMPATTO)
            // ============================================================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Colonna sinistra: Titolo, anteprima orario e azioni
                Column(
                    modifier = Modifier
                        .weight(0.40f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Column {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formattedTimePreview,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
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

                // Colonna destra: Card con Ore e Minuti editabili + stepper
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
                            imeAction = ImeAction.Next,
                            onImeAction = { minuteFocusRequester.requestFocus() },
                            onFocusChanged = { focused ->
                                isHourFocused = focused
                                if (focused) {
                                    hourBeforeFocus = hour
                                    hourInputText = ""
                                } else {
                                    hourInputText = ""
                                }
                            },
                            onInputChanged = handleHourInput,
                            onIncrement = {
                                focusManager.clearFocus()
                                hourInputText = ""
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                hour = (hour + 1) % 24
                            },
                            onDecrement = {
                                focusManager.clearFocus()
                                hourInputText = ""
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                hour = (hour + 23) % 24
                            },
                            stepperHeight = 30.dp,
                            valueBoxHeight = 52.dp,
                            valueFontSize = 26.sp,
                            haptic = haptic,
                            modifier = Modifier.weight(1f)
                        )

                        Text(
                            text = ":",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                        )

                        EditableTimeUnitColumn(
                            label = stringResource(R.string.label_minuti),
                            value = minute,
                            inputText = minuteInputText,
                            isFocused = isMinuteFocused,
                            focusRequester = minuteFocusRequester,
                            imeAction = ImeAction.Done,
                            onImeAction = { focusManager.clearFocus() },
                            onFocusChanged = { focused ->
                                isMinuteFocused = focused
                                if (focused) {
                                    minuteBeforeFocus = minute
                                    minuteInputText = ""
                                } else {
                                    minuteInputText = ""
                                }
                            },
                            onInputChanged = handleMinuteInput,
                            onIncrement = {
                                focusManager.clearFocus()
                                minuteInputText = ""
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                minute = (minute + 1) % 60
                            },
                            onDecrement = {
                                focusManager.clearFocus()
                                minuteInputText = ""
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                minute = (minute + 59) % 60
                            },
                            stepperHeight = 30.dp,
                            valueBoxHeight = 52.dp,
                            valueFontSize = 26.sp,
                            haptic = haptic,
                            modifier = Modifier.weight(1f)
                        )
                    }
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
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(25.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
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
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EditableTimeUnitColumn(
                            label = stringResource(R.string.label_ore),
                            value = hour,
                            inputText = hourInputText,
                            isFocused = isHourFocused,
                            focusRequester = hourFocusRequester,
                            imeAction = ImeAction.Next,
                            onImeAction = { minuteFocusRequester.requestFocus() },
                            onFocusChanged = { focused ->
                                isHourFocused = focused
                                if (focused) {
                                    hourBeforeFocus = hour
                                    hourInputText = ""
                                } else {
                                    hourInputText = ""
                                }
                            },
                            onInputChanged = handleHourInput,
                            onIncrement = {
                                focusManager.clearFocus()
                                hourInputText = ""
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                hour = (hour + 1) % 24
                            },
                            onDecrement = {
                                focusManager.clearFocus()
                                hourInputText = ""
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                hour = (hour + 23) % 24
                            },
                            stepperHeight = 38.dp,
                            valueBoxHeight = 68.dp,
                            valueFontSize = 32.sp,
                            haptic = haptic,
                            modifier = Modifier.weight(1f)
                        )

                        Text(
                            text = ":",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp)
                        )

                        EditableTimeUnitColumn(
                            label = stringResource(R.string.label_minuti),
                            value = minute,
                            inputText = minuteInputText,
                            isFocused = isMinuteFocused,
                            focusRequester = minuteFocusRequester,
                            imeAction = ImeAction.Done,
                            onImeAction = { focusManager.clearFocus() },
                            onFocusChanged = { focused ->
                                isMinuteFocused = focused
                                if (focused) {
                                    minuteBeforeFocus = minute
                                    minuteInputText = ""
                                } else {
                                    minuteInputText = ""
                                }
                            },
                            onInputChanged = handleMinuteInput,
                            onIncrement = {
                                focusManager.clearFocus()
                                minuteInputText = ""
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                minute = (minute + 1) % 60
                            },
                            onDecrement = {
                                focusManager.clearFocus()
                                minuteInputText = ""
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                minute = (minute + 59) % 60
                            },
                            stepperHeight = 38.dp,
                            valueBoxHeight = 68.dp,
                            valueFontSize = 32.sp,
                            haptic = haptic,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            focusManager.clearFocus()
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
                        onClick = {
                            focusManager.clearFocus()
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            onConfirmTime(hour, minute)
                        },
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
private fun EditableTimeUnitColumn(
    label: String,
    value: Int,
    inputText: String,
    isFocused: Boolean,
    focusRequester: FocusRequester,
    imeAction: ImeAction,
    onImeAction: () -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    onInputChanged: (String) -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    stepperHeight: Dp,
    valueBoxHeight: Dp,
    valueFontSize: TextUnit,
    haptic: HapticFeedback,
    modifier: Modifier = Modifier
) {
    val boxContainerColor by animateColorAsState(
        targetValue = if (isFocused) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
        } else {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)
        },
        animationSpec = tween(180),
        label = "timeBoxContainer"
    )

    val boxBorderColor by animateColorAsState(
        targetValue = if (isFocused) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
        },
        animationSpec = tween(180),
        label = "timeBoxBorder"
    )

    val formattedValue = remember(value) {
        String.format(Locale.getDefault(), "%02d", value)
    }

    val fieldText = if (isFocused) inputText else formattedValue

    val numberTextStyle = MaterialTheme.typography.headlineMedium.copy(
        fontSize = valueFontSize,
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        fontFeatureSettings = "tnum"
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (isFocused) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )

        // Pulsante +1
        Surface(
            onClick = onIncrement,
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.32f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(stepperHeight)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowUp,
                    contentDescription = stringResource(R.string.desc_aumenta_unita_tempo, label),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Riquadro centrale digitabile da tastiera
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = boxContainerColor,
            border = BorderStroke(if (isFocused) 2.2.dp else 1.5.dp, boxBorderColor),
            modifier = Modifier
                .fillMaxWidth()
                .height(valueBoxHeight)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    focusRequester.requestFocus()
                }
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                BasicTextField(
                    value = fieldText,
                    onValueChange = onInputChanged,
                    singleLine = true,
                    textStyle = numberTextStyle,
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = imeAction
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { onImeAction() },
                        onDone = { onImeAction() }
                    ),
                    decorationBox = { innerTextField ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (isFocused && inputText.isEmpty()) {
                                Text(
                                    text = formattedValue,
                                    style = numberTextStyle.copy(
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            innerTextField()
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .focusRequester(focusRequester)
                        .onFocusChanged { focusState ->
                            if (focusState.isFocused && !isFocused) {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            }
                            onFocusChanged(focusState.isFocused)
                        }
                )

                // Piccola icona matita per segnalare la modificabilità da tastiera
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(
                        alpha = if (isFocused) 0.90f else 0.45f
                    ),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 7.dp)
                        .size(12.dp)
                )
            }
        }

        // Pulsante -1
        Surface(
            onClick = onDecrement,
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.32f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(stepperHeight)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.desc_riduci_unita_tempo, label),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}