    package com.n380.scorecounter.ui.counter

    import android.Manifest
    import android.content.res.Configuration
    import android.view.WindowManager
    import androidx.activity.compose.BackHandler
    import androidx.activity.compose.rememberLauncherForActivityResult
    import androidx.activity.result.contract.ActivityResultContracts
    import androidx.lifecycle.Lifecycle
    import androidx.lifecycle.LifecycleEventObserver
    import androidx.lifecycle.compose.LocalLifecycleOwner
    import androidx.compose.animation.AnimatedVisibility
    import androidx.compose.animation.animateColorAsState
    import androidx.compose.animation.core.FastOutSlowInEasing
    import androidx.compose.animation.core.animateDpAsState
    import androidx.compose.animation.core.animateFloatAsState
    import androidx.compose.animation.core.tween
    import androidx.compose.animation.expandHorizontally
    import androidx.compose.animation.expandVertically
    import androidx.compose.animation.fadeIn
    import androidx.compose.animation.fadeOut
    import androidx.compose.animation.shrinkHorizontally
    import androidx.compose.animation.shrinkVertically
    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.foundation.text.BasicTextField
    import androidx.compose.foundation.text.KeyboardActions
    import androidx.compose.foundation.text.KeyboardOptions
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.filled.Check
    import androidx.compose.material.icons.filled.Close
    import androidx.compose.material.icons.filled.Edit
    import androidx.compose.material.icons.filled.Pause
    import androidx.compose.material.icons.filled.PlayArrow
    import androidx.compose.material.icons.filled.Stop
    import androidx.compose.material.icons.filled.Timer
    import androidx.compose.material3.*
    import androidx.compose.runtime.*
    import androidx.compose.runtime.saveable.rememberSaveable
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.focus.FocusRequester
    import androidx.compose.ui.focus.focusRequester
    import androidx.compose.ui.focus.onFocusChanged
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.graphics.SolidColor
    import androidx.compose.ui.graphics.graphicsLayer
    import androidx.compose.ui.hapticfeedback.HapticFeedbackType
    import androidx.compose.ui.platform.LocalConfiguration
    import androidx.compose.ui.platform.LocalContext
    import androidx.compose.ui.platform.LocalFocusManager
    import androidx.compose.ui.platform.LocalHapticFeedback
    import androidx.compose.ui.platform.LocalSoftwareKeyboardController
    import androidx.compose.ui.platform.LocalView
    import androidx.compose.ui.res.stringResource
    import androidx.compose.ui.text.TextStyle
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.text.input.ImeAction
    import androidx.compose.ui.text.input.KeyboardType
    import androidx.compose.ui.text.style.TextAlign
    import androidx.compose.ui.text.style.TextOverflow
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.sp
    import androidx.compose.ui.window.Dialog
    import androidx.compose.ui.window.DialogProperties
    import androidx.compose.ui.window.DialogWindowProvider
    import androidx.lifecycle.viewmodel.compose.viewModel
    import com.n380.scorecounter.R
    import com.n380.scorecounter.notifications.TimerAlarmScheduler
    import com.n380.scorecounter.notifications.TimerAlarmStore
    import com.n380.scorecounter.notifications.TimerNotificationConstants
    import com.n380.scorecounter.notifications.TimerNotificationManager
    import com.n380.scorecounter.notifications.TimerSoundController
    import com.n380.scorecounter.ui.common.AnimatedSelectableChip
    import com.n380.scorecounter.ui.common.AutoResizedText
    import com.n380.scorecounter.viewmodel.MatchViewModel
    import kotlinx.coroutines.delay
    import java.util.Locale
    import kotlin.math.abs

    internal fun formatRawTimeToMMSS(raw: String): String {
        val padded = raw.padStart(4, '0')
        val m = padded.substring(0, 2)
        val s = padded.substring(2, 4)
        return "$m:$s"
    }

    internal fun String.stripTimerEmojis(): String =
        this.dropWhile { !it.isLetterOrDigit() }
            .dropLastWhile { !it.isLetterOrDigit() && it != ')' && it != '.' }
            .trim()

    internal fun String.toTimerSentenceCase(): String =
        this.lowercase(Locale.getDefault())
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }

    @Composable
    internal fun TimerPresetEditIcon(
        isSelected: Boolean,
        enabled: Boolean,
        isLargeScreen: Boolean = false,
        onClick: () -> Unit
    ) {
        val buttonSize = if (isLargeScreen) 30.dp else 26.dp
        val iconSize = if (isLargeScreen) 17.dp else 15.dp

        IconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier
                .padding(3.dp)
                .size(buttonSize)
        ) {
            Icon(
                imageVector = Icons.Filled.Edit,
                contentDescription = stringResource(R.string.desc_modifica_icon),
                tint = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
                } else {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                },
                modifier = Modifier.size(iconSize)
            )
        }
    }

    @Composable
    fun TimerDialog(
        initialRawInput: String,
        onInputChanged: (String) -> Unit,
        onDismiss: () -> Unit,
        viewModel: MatchViewModel = viewModel()
    ) {
        val context = LocalContext.current
        val haptic = LocalHapticFeedback.current
        val lifecycleOwner = LocalLifecycleOwner.current

        val permissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { /* Rifiuto o conferma permessi notifica */ }

        var isRunning by rememberSaveable { mutableStateOf(false) }
        var isPaused by rememberSaveable { mutableStateOf(false) }
        var timeLeft by rememberSaveable { mutableLongStateOf(0L) }
        var hasExpiredAlarmFired by rememberSaveable { mutableStateOf(false) }
        var rawInput by rememberSaveable { mutableStateOf(initialRawInput) }
        // Ferma il countdown interno di Compose quando l'app è in background
        var isInForeground by remember { mutableStateOf(true) }

        val stopAllAlarms: () -> Unit = {
            TimerSoundController.stopAlarm(context)
        }

        val closeDialog: () -> Unit = {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            stopAllAlarms()
            hasExpiredAlarmFired = false
            TimerAlarmStore.clearGameTimer(context)
            TimerAlarmScheduler.cancelGameTimerExpiry(context)
            TimerNotificationManager.cancelOngoingGame(context)
            TimerNotificationManager.cancelExpiredGame(context)
            onDismiss()
        }

        // Resetta lo stato e chiude il dialog quando il timer è stato fermato dalla notifica.
        // (Se in futuro preferisci mostrare comunque il dialog dei preset, ti basta rimuovere `onDismiss()`.)
        val handleStoppedExternally: () -> Unit = {
            stopAllAlarms()
            TimerAlarmStore.clearGameTimer(context)
            TimerAlarmScheduler.cancelGameTimerExpiry(context)
            TimerNotificationManager.cancelExpiredGame(context)
            TimerNotificationManager.cancelOngoingGame(context)
            timeLeft = 0L
            isRunning = false
            isPaused = false
            hasExpiredAlarmFired = false
            onDismiss()
        }

        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> {
                        isInForeground = true
                    }
                    Lifecycle.Event.ON_STOP -> {
                        isInForeground = false
                        if (isRunning && timeLeft > 0L) {
                            val endMillis = TimerAlarmStore.getGameTimerEndTimeMillis(context)
                            if (endMillis > System.currentTimeMillis()) {
                                TimerNotificationManager.showOngoingGameTimerNotification(context, endMillis)
                            }
                        }
                    }
                    Lifecycle.Event.ON_RESUME -> {
                        isInForeground = true
                        TimerNotificationManager.cancelOngoingGame(context)

                        val stoppedFromNotification = TimerAlarmStore.consumeGameTimerStoppedFromNotification(context)
                        val expiredPending = TimerAlarmStore.isGameTimerExpiredPending(context)
                        // Fallback: se la notifica rossa era stata pubblicata ma non è più presente nella tendina
                        // (es. "Cancella tutto" o mancato aggiornamento del receiver), il timer va considerato fermato.
                        val expiredNotifDismissedExternally = expiredPending &&
                                TimerAlarmStore.wasGameExpiredNotifPosted(context) &&
                                TimerNotificationManager.hasNotificationPermission(context) &&
                                !TimerNotificationManager.isNotificationActive(
                                    context,
                                    TimerNotificationConstants.NOTIFICATION_ID_GAME_EXPIRED
                                )

                        when {
                            // Caso 1: Timer fermato dalla notifica (o rimosso dalla tendina)
                            stoppedFromNotification || expiredNotifDismissedExternally -> {
                                handleStoppedExternally()
                            }

                            // Caso 2: Timer scaduto in background e notifica ancora attiva (o permessi negati)
                            expiredPending -> {
                                TimerAlarmStore.clearGameTimer(context)
                                TimerAlarmScheduler.cancelGameTimerExpiry(context)
                                TimerNotificationManager.cancelExpiredGame(context)
                                timeLeft = 0L
                                isRunning = true
                                isPaused = false
                                hasExpiredAlarmFired = true
                                TimerSoundController.startAlarm(context)
                            }

                            // Caso 3: Timer ancora in corso secondo lo store -> sincronizza i secondi reali
                            TimerAlarmStore.isGameTimerRunning(context) -> {
                                val endMillis = TimerAlarmStore.getGameTimerEndTimeMillis(context)
                                val remainingMillis = endMillis - System.currentTimeMillis()
                                if (remainingMillis <= 0L) {
                                    TimerAlarmStore.clearGameTimer(context)
                                    TimerAlarmScheduler.cancelGameTimerExpiry(context)
                                    TimerNotificationManager.cancelExpiredGame(context)
                                    timeLeft = 0L
                                    isRunning = true
                                    isPaused = false
                                    hasExpiredAlarmFired = true
                                    TimerSoundController.startAlarm(context)
                                } else {
                                    timeLeft = (remainingMillis + 999L) / 1000L
                                    isRunning = true
                                    isPaused = false
                                    hasExpiredAlarmFired = false
                                }
                            }

                            // Caso 4 (rete di sicurezza): la UI risultava in corsa senza allarme attivo né scadenza nello store
                            isRunning && !isPaused && !hasExpiredAlarmFired -> {
                                handleStoppedExternally()
                            }
                        }
                    }
                    else -> {}
                }
            }

            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                TimerSoundController.stopAlarm(context)
            }
        }

        val presets = viewModel.timerPresets
        var presetToEditIndex by rememberSaveable { mutableStateOf<Int?>(null) }
        var editingRawValue by rememberSaveable { mutableStateOf("") }
        var isTextFieldFocused by rememberSaveable { mutableStateOf(false) }

        LaunchedEffect(rawInput) {
            onInputChanged(rawInput)
        }

        BackHandler {
            closeDialog()
        }

        // Il tick gira solo in primo piano; in background la sorgente di verità è TimerAlarmStore + AlarmManager
        LaunchedEffect(isRunning, timeLeft, isInForeground) {
            if (isRunning && isInForeground) {
                delay(1000L)
                if (!isRunning || !isInForeground) return@LaunchedEffect

                timeLeft -= 1

                if (timeLeft in 1..3 && !hasExpiredAlarmFired) {
                    TimerSoundController.vibrateCountdownTick(context, timeLeft)
                } else if (timeLeft <= 0 && !hasExpiredAlarmFired) {
                    hasExpiredAlarmFired = true
                    TimerAlarmScheduler.cancelGameTimerExpiry(context)
                    TimerAlarmStore.clearGameTimer(context)
                    TimerSoundController.startAlarm(context)
                }
            }
        }

        val displayColor by animateColorAsState(
            targetValue = when {
                !isRunning && !isPaused -> MaterialTheme.colorScheme.primary
                timeLeft <= 0 -> Color(0xFFE8514C)
                timeLeft <= 10 -> Color(0xFFEE9850)
                else -> MaterialTheme.colorScheme.primary
            },
            animationSpec = tween(durationMillis = 1000),
            label = "TimerColorAnimation"
        )

        val startTimer: () -> Unit = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            // Nota: focus e chiusura tastiera ora vengono eseguiti direttamente dentro il blocco Dialog
            // di TimerDialogPortrait e TimerDialogLandscape (dove LocalFocusManager punta alla Window corretta).
            val padded = rawInput.padStart(4, '0')
            val m = padded.substring(0, 2).toLongOrNull() ?: 0L
            val s = padded.substring(2, 4).toLongOrNull() ?: 0L
            val totalSeconds = (m * 60) + s

            if (totalSeconds > 0) {
                if (!TimerNotificationManager.hasNotificationPermission(context)) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                stopAllAlarms()
                hasExpiredAlarmFired = false
                TimerNotificationManager.cancelExpiredGame(context)
                timeLeft = totalSeconds
                isRunning = true
                isPaused = false
                val endMillis = System.currentTimeMillis() + totalSeconds * 1000L
                TimerAlarmStore.saveGameTimerStarted(context, endMillis)
                TimerAlarmScheduler.scheduleGameTimerExpiry(context, endMillis)
            }
        }

        val togglePauseResume: () -> Unit = {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            stopAllAlarms()
            hasExpiredAlarmFired = false
            TimerNotificationManager.cancelExpiredGame(context)
            if (isRunning) {
                isRunning = false
                isPaused = true
                TimerAlarmStore.clearGameTimer(context)
                TimerAlarmScheduler.cancelGameTimerExpiry(context)
                TimerNotificationManager.cancelOngoingGame(context)
            } else {
                if (timeLeft > 0) {
                    if (!TimerNotificationManager.hasNotificationPermission(context)) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    isRunning = true
                    isPaused = false
                    val endMillis = System.currentTimeMillis() + timeLeft * 1000L
                    TimerAlarmStore.saveGameTimerStarted(context, endMillis)
                    TimerAlarmScheduler.scheduleGameTimerExpiry(context, endMillis)
                }
            }
        }

        val stopTimer: () -> Unit = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            isRunning = false
            isPaused = false
            timeLeft = 0L
            hasExpiredAlarmFired = false
            stopAllAlarms()
            TimerAlarmStore.clearGameTimer(context)
            TimerAlarmScheduler.cancelGameTimerExpiry(context)
            TimerNotificationManager.cancelOngoingGame(context)
            TimerNotificationManager.cancelExpiredGame(context)
        }

        if (presetToEditIndex != null) {
            EditTimerPresetDialog(
                editingRawValue = editingRawValue,
                onValueChange = { newValue ->
                    val digits = newValue.filter { it.isDigit() }
                    editingRawValue = digits.takeLast(4)
                },
                onSave = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    presetToEditIndex?.let { index ->
                        val sanitized = editingRawValue.filter { it.isDigit() }.padStart(4, '0').takeLast(4)
                        viewModel.updateTimerPreset(index, sanitized)
                    }
                    presetToEditIndex = null
                },
                onCancel = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    presetToEditIndex = null
                }
            )
        }

        val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

        if (isLandscape) {
            TimerDialogLandscape(
                isRunning = isRunning,
                isPaused = isPaused,
                timeLeft = timeLeft,
                rawInput = rawInput,
                displayColor = displayColor,
                isTextFieldFocused = isTextFieldFocused,
                presets = presets,
                onRawInputChanged = { newValue ->
                    val digits = newValue.filter { it.isDigit() }
                    rawInput = digits.takeLast(4)
                },
                onTextFieldFocusChanged = { focused -> isTextFieldFocused = focused },
                onSelectPreset = { presetValue -> rawInput = presetValue },
                onEditPreset = { index, presetValue ->
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    presetToEditIndex = index
                    editingRawValue = presetValue
                },
                onStartTimer = startTimer,
                onTogglePauseResume = togglePauseResume,
                onStopTimer = stopTimer,
                onDismiss = closeDialog
            )
        } else {
            TimerDialogPortrait(
                isRunning = isRunning,
                isPaused = isPaused,
                timeLeft = timeLeft,
                rawInput = rawInput,
                displayColor = displayColor,
                isTextFieldFocused = isTextFieldFocused,
                presets = presets,
                onRawInputChanged = { newValue ->
                    val digits = newValue.filter { it.isDigit() }
                    rawInput = digits.takeLast(4)
                },
                onTextFieldFocusChanged = { focused -> isTextFieldFocused = focused },
                onSelectPreset = { presetValue -> rawInput = presetValue },
                onEditPreset = { index, presetValue ->
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    presetToEditIndex = index
                    editingRawValue = presetValue
                },
                onStartTimer = startTimer,
                onTogglePauseResume = togglePauseResume,
                onStopTimer = stopTimer,
                onDismiss = closeDialog
            )
        }
    }

    @Composable
    private fun TimerDialogPortrait(
        isRunning: Boolean,
        isPaused: Boolean,
        timeLeft: Long,
        rawInput: String,
        displayColor: Color,
        isTextFieldFocused: Boolean,
        presets: List<String>,
        onRawInputChanged: (String) -> Unit,
        onTextFieldFocusChanged: (Boolean) -> Unit,
        onSelectPreset: (String) -> Unit,
        onEditPreset: (Int, String) -> Unit,
        onStartTimer: () -> Unit,
        onTogglePauseResume: () -> Unit,
        onStopTimer: () -> Unit,
        onDismiss: () -> Unit
    ) {
        val configuration = LocalConfiguration.current
        val screenHeight = configuration.screenHeightDp.dp
        val isTabletPortrait = configuration.screenWidthDp >= 600
        val presetHeight = if (isTabletPortrait) 72.dp else 64.dp

        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
        ) {
            // IMPORTANTE: LocalFocusManager e LocalSoftwareKeyboardController vanno letti DENTRO il Dialog,
            // altrimenti puntano alla Window dell'Activity invece che alla Window del Dialog.
            val dialogFocusManager = LocalFocusManager.current
            val dialogKeyboardController = LocalSoftwareKeyboardController.current

            // Abbassa prima la tastiera della Window del Dialog e poi rilascia il focus dal campo
            val dismissKeyboard: () -> Unit = {
                dialogKeyboardController?.hide()
                dialogFocusManager.clearFocus()
            }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .then(
                            if (isTabletPortrait) {
                                Modifier.widthIn(max = 500.dp).fillMaxWidth(0.74f)
                            } else {
                                Modifier.widthIn(max = 420.dp).fillMaxWidth(0.92f)
                            }
                        )
                        .wrapContentHeight()
                        .heightIn(max = screenHeight * 0.92f),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.background,
                    shadowElevation = 12.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                            AutoResizedText(
                                text = stringResource(R.string.titolo_timer_sfida).stripTimerEmojis(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(
                                width = if (isTextFieldFocused && !isRunning && !isPaused) 2.dp else 1.dp,
                                color = if (isTextFieldFocused && !isRunning && !isPaused) {
                                    displayColor
                                } else {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                }
                            )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 26.dp, horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isRunning || isPaused) {
                                    val totalSeconds = abs(timeLeft)
                                    val m = totalSeconds / 60
                                    val s = totalSeconds % 60
                                    val sign = if (timeLeft < 0) "-" else ""

                                    Text(
                                        text = "$sign%02d:%02d".format(m, s),
                                        style = MaterialTheme.typography.displayLarge.copy(
                                            fontSize = 56.sp,
                                            fontWeight = FontWeight.Black,
                                            fontFeatureSettings = "tnum",
                                            color = displayColor
                                        ),
                                        textAlign = TextAlign.Center
                                    )
                                } else {
                                    val formattedDisplay = formatRawTimeToMMSS(rawInput)

                                    BasicTextField(
                                        value = rawInput,
                                        onValueChange = onRawInputChanged,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onFocusChanged { focusState -> onTextFieldFocusChanged(focusState.isFocused) },
                                        // `singleLine = true` forza la spunta della tastiera a emettere sempre `ImeAction.Done`
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Number,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = { dismissKeyboard() }
                                        ),
                                        textStyle = TextStyle(color = Color.Transparent),
                                        cursorBrush = SolidColor(Color.Transparent),
                                        decorationBox = {
                                            Text(
                                                text = formattedDisplay,
                                                style = MaterialTheme.typography.displayLarge.copy(
                                                    fontSize = 56.sp,
                                                    fontWeight = FontWeight.Black,
                                                    fontFeatureSettings = "tnum",
                                                    color = if (isTextFieldFocused) displayColor else displayColor.copy(alpha = 0.72f)
                                                ),
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = !isRunning && !isPaused,
                            enter = fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                                    expandVertically(tween(240, easing = FastOutSlowInEasing)),
                            exit = fadeOut(tween(200, easing = FastOutSlowInEasing)) +
                                    shrinkVertically(tween(220, easing = FastOutSlowInEasing))
                        ) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.titolo_preset_rapidi),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )

                                    val rows = presets.chunked(2)
                                    rows.forEachIndexed { rowIndex, rowItems ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            rowItems.forEachIndexed { colIndex, rawPreset ->
                                                val actualIndex = rowIndex * 2 + colIndex
                                                val formattedText = formatRawTimeToMMSS(rawPreset)
                                                val isPresetSelected = (rawInput == rawPreset)

                                                AnimatedSelectableChip(
                                                    text = formattedText,
                                                    isSelected = isPresetSelected,
                                                    onClick = {
                                                        // Chiude la tastiera anche selezionando un preset (coerenza col Landscape)
                                                        dismissKeyboard()
                                                        onSelectPreset(rawPreset)
                                                    },
                                                    height = presetHeight,
                                                    shapeRadius = 16.dp,
                                                    textStyle = MaterialTheme.typography.titleLarge,
                                                    modifier = Modifier.weight(1f),
                                                    trailingContent = {
                                                        TimerPresetEditIcon(
                                                            isSelected = isPresetSelected,
                                                            enabled = true,
                                                            isLargeScreen = isTabletPortrait,
                                                            onClick = { onEditPreset(actualIndex, rawPreset) }
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (isRunning || isPaused) {
                                val isExpired = timeLeft <= 0
                                val pauseWeight by animateFloatAsState(
                                    targetValue = if (isExpired) 0.0001f else 1f,
                                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                                    label = "PauseWeightPortrait"
                                )
                                val pauseAlpha by animateFloatAsState(
                                    targetValue = if (isExpired) 0f else 1f,
                                    animationSpec = tween(durationMillis = 160),
                                    label = "PauseAlphaPortrait"
                                )
                                val buttonsGap by animateDpAsState(
                                    targetValue = if (isExpired) 0.dp else 12.dp,
                                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                                    label = "ButtonsGapPortrait"
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (pauseWeight > 0.005f) {
                                        Button(
                                            onClick = onTogglePauseResume,
                                            enabled = !isExpired,
                                            contentPadding = PaddingValues(0.dp),
                                            modifier = Modifier
                                                .weight(pauseWeight)
                                                .height(52.dp)
                                                .graphicsLayer { alpha = pauseAlpha },
                                            shape = RoundedCornerShape(18.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isRunning) {
                                                    MaterialTheme.colorScheme.secondary
                                                } else {
                                                    MaterialTheme.colorScheme.primary
                                                }
                                            )
                                        ) {
                                            Icon(
                                                imageVector = if (isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                contentDescription = null,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(buttonsGap))
                                    }

                                    Button(
                                        onClick = onStopTimer,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp),
                                        shape = RoundedCornerShape(18.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.error
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Stop,
                                            contentDescription = null,
                                            modifier = Modifier.size(if (isExpired) 22.dp else 26.dp)
                                        )
                                        AnimatedVisibility(
                                            visible = isExpired,
                                            enter = fadeIn(tween(200, delayMillis = 60)) + expandHorizontally(tween(220)),
                                            exit = fadeOut(tween(140)) + shrinkHorizontally(tween(180))
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = stringResource(R.string.btn_ferma_timer).toTimerSentenceCase(),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                Button(
                                    onClick = {
                                        dismissKeyboard()
                                        onStartTimer()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                ) {
                                    Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.btn_avvia_timer).toTimerSentenceCase(),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    dismissKeyboard()
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.desc_chiudi_icon),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.btn_chiudi).toTimerSentenceCase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun EditTimerPresetDialog(
        editingRawValue: String,
        onValueChange: (String) -> Unit,
        onSave: () -> Unit,
        onCancel: () -> Unit
    ) {
        val configuration = LocalConfiguration.current
        val isSmartphoneLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE &&
                configuration.screenHeightDp < 500
        val focusRequesterPreset = remember { FocusRequester() }

        Dialog(
            onDismissRequest = onCancel,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnClickOutside = false
            )
        ) {
            // Spostati dentro il Dialog così SOFT_INPUT_ADJUST_PAN, show() e hide()
            // puntano davvero alla Window di EditTimerPresetDialog e non all'Activity.
            val dialogFocusManager = LocalFocusManager.current
            val dialogKeyboardController = LocalSoftwareKeyboardController.current
            val dialogView = LocalView.current

            val dismissKeyboard: () -> Unit = {
                dialogKeyboardController?.hide()
                dialogFocusManager.clearFocus()
            }

            SideEffect {
                val dialogWindow = (dialogView as? DialogWindowProvider)?.window
                    ?: (dialogView.parent as? DialogWindowProvider)?.window
                dialogWindow?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN)
            }

            LaunchedEffect(Unit) {
                delay(150)
                focusRequesterPreset.requestFocus()
                dialogKeyboardController?.show()
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (isSmartphoneLandscape) 6.dp else 0.dp),
                contentAlignment = if (isSmartphoneLandscape) Alignment.TopCenter else Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .widthIn(max = if (isSmartphoneLandscape) 460.dp else 380.dp)
                        .fillMaxWidth(if (isSmartphoneLandscape) 0.72f else 0.90f)
                        .wrapContentHeight(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.background,
                    shadowElevation = 16.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(if (isSmartphoneLandscape) 14.dp else 20.dp),
                        verticalArrangement = Arrangement.spacedBy(if (isSmartphoneLandscape) 10.dp else 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            AutoResizedText(
                                text = stringResource(R.string.titolo_modifica_preset).stripTimerEmojis(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        val formattedDisplay = formatRawTimeToMMSS(editingRawValue)

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = if (isSmartphoneLandscape) 10.dp else 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicTextField(
                                    value = editingRawValue,
                                    onValueChange = onValueChange,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(focusRequesterPreset),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            dismissKeyboard()
                                            onSave()
                                        }
                                    ),
                                    textStyle = TextStyle(color = Color.Transparent),
                                    cursorBrush = SolidColor(Color.Transparent),
                                    decorationBox = {
                                        Text(
                                            text = formattedDisplay,
                                            style = MaterialTheme.typography.displayMedium.copy(
                                                fontSize = if (isSmartphoneLandscape) 36.sp else 44.sp,
                                                fontWeight = FontWeight.Black,
                                                fontFeatureSettings = "tnum",
                                                color = MaterialTheme.colorScheme.primary
                                            ),
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )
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
                                    dismissKeyboard()
                                    onCancel()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(if (isSmartphoneLandscape) 44.dp else 48.dp),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.btn_annulla).toTimerSentenceCase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Button(
                                onClick = {
                                    dismissKeyboard()
                                    onSave()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(if (isSmartphoneLandscape) 44.dp else 48.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.btn_salva).toTimerSentenceCase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun TimerSettingsDialog(
        initialRawInput: String,
        onInputChanged: (String) -> Unit,
        onDismiss: () -> Unit,
        viewModel: MatchViewModel = viewModel()
    ) {
        TimerDialog(
            initialRawInput = initialRawInput,
            onInputChanged = onInputChanged,
            onDismiss = onDismiss,
            viewModel = viewModel
        )
    }