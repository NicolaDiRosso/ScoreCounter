package com.n380.scorecounter.ui.screens

// ====================================================================
// 1. AREA IMPORTAZIONI E LIBRERIE
// ====================================================================
import android.content.Context // Accesso ai servizi di sistema (VibratorManager, RingtoneManager)
import android.content.res.Configuration // Rilevamento orientamento schermo (Portrait / Landscape)
import android.media.Ringtone // Gestione riproduzione suoneria di allarme allo scadere del timer
import android.media.RingtoneManager // Recupero suoneria di allarme/notifica predefinita del dispositivo
import android.net.Uri // Identificativo URI della suoneria di sistema
import android.os.VibrationEffect // Effetti di vibrazione modulati (Crescendo Haptic + allarme continuo)
import android.os.VibratorManager // Gestore hardware del motore di vibrazione (Android 12+)
import android.view.WindowManager // Configurazione modalità softInput della finestra Dialog
import androidx.activity.compose.BackHandler // Intercetta il tasto Indietro per fermare sveglia/vibrazione alla chiusura
import androidx.compose.animation.AnimatedVisibility // Animazione fluida comparsa/scomparsa preset e pulsanti
import androidx.compose.animation.animateColorAsState // Transizione cromatica graduale (Primario -> Arancione -> Rosso)
import androidx.compose.animation.animateContentSize // Ridimensionamento fluido dei contenitori quando cambiano i tasti
import androidx.compose.animation.core.tween // Durata e curva delle transizioni animate
import androidx.compose.animation.expandHorizontally // Espansione orizzontale dei pulsanti Pausa/Stop
import androidx.compose.animation.expandVertically // Espansione verticale della griglia preset
import androidx.compose.animation.fadeIn // Comparsa graduale
import androidx.compose.animation.fadeOut // Scomparsa graduale
import androidx.compose.animation.shrinkHorizontally // Contrazione orizzontale pulsanti
import androidx.compose.animation.shrinkVertically // Contrazione verticale della griglia preset
import androidx.compose.foundation.BorderStroke // Bordi sottili per Surface e pulsanti Material 3
import androidx.compose.foundation.layout.* // Layout di base (Box, Row, Column, Spacer, Padding, Alignment)
import androidx.compose.foundation.shape.RoundedCornerShape // Angoli arrotondati Material 3 Expressive
import androidx.compose.foundation.text.BasicTextField // Campo numerico invisibile sovrapposto al display digitale MM:SS
import androidx.compose.foundation.text.KeyboardActions // Gestione tasto Conferma/Done sulla tastiera numerica
import androidx.compose.foundation.text.KeyboardOptions // Configurazione tastiera numerica
import androidx.compose.material.icons.Icons // Catalogo icone vettoriali Material Design
import androidx.compose.material.icons.filled.Check // Icona spunta per salvataggio preset
import androidx.compose.material.icons.filled.Close // Icona chiusura finestra dialogo
import androidx.compose.material.icons.filled.Edit // Icona matita per modificare i singoli preset
import androidx.compose.material.icons.filled.Pause // Icona pausa timer
import androidx.compose.material.icons.filled.PlayArrow // Icona avvio/ripresa timer
import androidx.compose.material.icons.filled.Stop // Icona arresto timer e sveglia
import androidx.compose.material.icons.filled.Timer // Icona vettoriale cronometro/timer al posto dell'emoji
import androidx.compose.material3.* // Componenti Material 3 (Surface, Text, Button, OutlinedButton)
import androidx.compose.runtime.* // Stato reattivo Compose (remember, mutableStateOf, LaunchedEffect, SideEffect)
import androidx.compose.runtime.saveable.rememberSaveable // Persistenza stato alla rotazione dello schermo
import androidx.compose.ui.Alignment // Allineamento elementi negli assi X e Y
import androidx.compose.ui.Modifier // Modificatori di dimensioni, spaziature, bordi e interazioni
import androidx.compose.ui.focus.FocusRequester // Puntatore programmabile per attivare il focus sul campo preset
import androidx.compose.ui.focus.focusRequester // Collega il FocusRequester al BasicTextField
import androidx.compose.ui.focus.onFocusChanged // Rileva quando l'utente tocca il display per inserire un tempo libero
import androidx.compose.ui.graphics.Color // Rappresentazione colori RGB/ARGB
import androidx.compose.ui.graphics.SolidColor // Pennello trasparente per nascondere il cursore standard
import androidx.compose.ui.hapticfeedback.HapticFeedbackType // Tipi di feedback tattile di sistema
import androidx.compose.ui.platform.LocalConfiguration // Lettura orientamento e dimensioni dello schermo
import androidx.compose.ui.platform.LocalContext // Contesto Android per servizi audio e vibrazione
import androidx.compose.ui.platform.LocalFocusManager // Chiusura tastiera alla conferma o all'avvio del timer
import androidx.compose.ui.platform.LocalHapticFeedback // Motore di feedback aptico
import androidx.compose.ui.platform.LocalSoftwareKeyboardController // Controllo apertura/chiusura tastiera IME
import androidx.compose.ui.platform.LocalView // Accesso alla View radice del Dialog per configurare WindowManager
import androidx.compose.ui.res.stringResource // Lettura stringhe localizzate da strings.xml
import androidx.compose.ui.text.TextStyle // Stile tipografico
import androidx.compose.ui.text.font.FontWeight // Pesi tipografici (Bold, ExtraBold, Black)
import androidx.compose.ui.text.input.ImeAction // Azione principale tastiera (Done)
import androidx.compose.ui.text.input.KeyboardType // Tipo tastiera (Number)
import androidx.compose.ui.text.style.TextAlign // Allineamento orizzontale testo
import androidx.compose.ui.text.style.TextOverflow // Gestione sicura overflow su singola riga
import androidx.compose.ui.unit.dp // Unità Dp indipendente dalla densità
import androidx.compose.ui.unit.sp // Unità Sp scalabile per tipografia
import androidx.compose.ui.window.Dialog // Finestra modale sovrapposta
import androidx.compose.ui.window.DialogProperties // Proprietà avanzate per la finestra Dialog
import androidx.compose.ui.window.DialogWindowProvider // Accesso diretto alla Window sottostante il Dialog
import androidx.lifecycle.viewmodel.compose.viewModel // Integrazione ViewModel per leggere/salvare i 4 preset
import com.n380.scorecounter.R // Risorse XML del progetto
import com.n380.scorecounter.ui.components.AnimatedSelectableChip // Chip animato condiviso per i 4 preset rapidi
import com.n380.scorecounter.ui.components.AutoResizedText // Testo auto-adattivo per intestazioni
import com.n380.scorecounter.ui.screens.landscape.TimerDialogLandscape // Layout orizzontale dedicato (Tablet & Smartphone)
import com.n380.scorecounter.viewmodel.MatchViewModel // ViewModel della partita corrente
import kotlinx.coroutines.delay // Sospensione non bloccante per il tick da 1 secondo e per il focus
import java.util.Locale // Formattazione Sentence case rispettando la lingua corrente
import kotlin.math.abs // Valore assoluto per visualizzare il tempo negativo dopo lo zero ("-00:05")

/**
 * ====================================================================
 * FUNZIONI DI UTILITÀ PER IL TIMER
 * ====================================================================
 * - `formatRawTimeToMMSS()`: Converte una stringa di cifre (es. "0030" -> "00:30").
 * - `stripTimerEmojis()`: Pulisce eventuali emoji residue nelle risorse XML.
 * - `toTimerSentenceCase()`: Normalizza stringhe tutto maiuscolo ("AVVIA TIMER" -> "Avvia timer")
 *   mantenendo coerenza tipografica con tutti gli altri dialog dell'app.
 */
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

/**
 * ====================================================================
 * MICRO-RIQUADRO MATITA PER MODIFICA PRESET (Material 3 Expressive)
 * ====================================================================
 * 🧠 SCELTA UI/UX:
 * Racchiude l'icona di modifica in una piccola superficie arrotondata (`28.dp` su mobile,
 * `32.dp` su tablet) con bordino sottile da `1.dp` e sfondo tonal contrastato.
 * Questo comunica chiaramente che si tratta di un pulsante secondario cliccabile
 * separato dalla selezione rapida del preset, evitando anche che l'area di tocco
 * interferisca con le cifre centrali `MM:SS`.
 */
@Composable
internal fun TimerPresetEditBadge(
    isSelected: Boolean,
    enabled: Boolean,
    isLargeScreen: Boolean = false,
    onClick: () -> Unit
) {
    val badgeSize = if (isLargeScreen) 32.dp else 28.dp
    val cornerRadius = if (isLargeScreen) 10.dp else 8.dp
    val iconSize = if (isLargeScreen) 16.dp else 14.dp

    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .padding(5.dp)
            .size(badgeSize),
        shape = RoundedCornerShape(cornerRadius),
        color = if (isSelected) {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
        } else {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
            }
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Filled.Edit,
                contentDescription = stringResource(R.string.desc_modifica_icon),
                tint = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                },
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * ====================================================================
 * COMPONENTE PRINCIPALE UNIFICATO: TimerDialog
 * ====================================================================
 * 🧠 ARCHITETTURA E PERSISTENZA DI STATO:
 * Utilizza `rememberSaveable` per tutte le variabili critiche del conto alla rovescia
 * (`isRunning`, `isPaused`, `timeLeft`, `rawInput`): se l'utente ruota lo schermo mentre
 * il timer sta scorrendo, Android passa istantaneamente dal layout Portrait (`TimerDialogPortrait`)
 * a quello Landscape (`TimerDialogLandscape`) mantenendo intatto il tempo residuo senza interruzioni.
 */
@Composable
fun TimerDialog(
    initialRawInput: String,
    onInputChanged: (String) -> Unit,
    onDismiss: () -> Unit,
    viewModel: MatchViewModel = viewModel()
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current

    val vibratorManager = remember { context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager }
    val vibrator = remember { vibratorManager.defaultVibrator }

    // Stato persistito contro la rotazione dello schermo
    var isRunning by rememberSaveable { mutableStateOf(false) }
    var isPaused by rememberSaveable { mutableStateOf(false) }
    var timeLeft by rememberSaveable { mutableLongStateOf(0L) }
    var activeRingtone by remember { mutableStateOf<Ringtone?>(null) }
    var rawInput by rememberSaveable { mutableStateOf(initialRawInput) }

    // Lista dei 4 preset caricata reattivamente dal ViewModel
    val presets = viewModel.timerPresets

    // Stato per il popup di modifica del singolo preset
    var presetToEditIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var editingRawValue by rememberSaveable { mutableStateOf("") }
    var isTextFieldFocused by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(rawInput) {
        onInputChanged(rawInput)
    }

    val stopAllAlarms: () -> Unit = {
        vibrator.cancel()
        activeRingtone?.stop()
        activeRingtone = null
    }

    BackHandler {
        stopAllAlarms()
        onDismiss()
    }

    // Motore del conto alla rovescia (tick da 1 secondo + Crescendo Haptic + sveglia allo zero)
    LaunchedEffect(isRunning, timeLeft) {
        if (isRunning) {
            delay(1000L)
            if (!isRunning) return@LaunchedEffect

            timeLeft -= 1

            // Vibrazione crescente negli ultimi 3 secondi (3, 2, 1)
            if (timeLeft in 1..3 && activeRingtone == null) {
                val amplitude = when (timeLeft) {
                    3L -> 60
                    2L -> 140
                    1L -> 255
                    else -> 255
                }
                vibrator.vibrate(VibrationEffect.createOneShot(180L, amplitude))
            } else if (timeLeft <= 0 && activeRingtone == null) {
                triggerContinuousAlarm(vibrator)
                activeRingtone = riproduciSuonoTimer(context)
            }
        }
    }

    // Animazione cromatica progressiva del display (Primario -> Arancione <= 10s -> Rosso <= 0s)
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

    // Azione comune di avvio timer
    val startTimer: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        focusManager.clearFocus()
        val padded = rawInput.padStart(4, '0')
        val m = padded.substring(0, 2).toLongOrNull() ?: 0L
        val s = padded.substring(2, 4).toLongOrNull() ?: 0L
        val totalSeconds = (m * 60) + s

        if (totalSeconds > 0) {
            timeLeft = totalSeconds
            isRunning = true
            isPaused = false
        }
    }

    // Azione comune Pausa / Riprendi
    val togglePauseResume: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
        stopAllAlarms()
        if (isRunning) {
            isRunning = false
            isPaused = true
        } else {
            isRunning = true
            isPaused = false
        }
    }

    // Azione comune Arresto timer e sveglia
    val stopTimer: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        isRunning = false
        isPaused = false
        stopAllAlarms()
    }

    // Azione comune chiusura finestra
    val closeDialog: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
        stopAllAlarms()
        onDismiss()
    }

    // ====================================================================
    // DIALOGO MODALE DI MODIFICA DEL SINGOLO PRESET TIMER
    // ====================================================================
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

    // ====================================================================
    // ROUTING TRA LAYOUT ORIZZONTALE (Landscape) E VERTICALE (Portrait)
    // ====================================================================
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

/**
 * ====================================================================
 * LAYOUT VERTICALE (Portrait) PER SMARTPHONE E TABLET
 * ====================================================================
 * - Preset alti (`64.dp` su smartphone, `72.dp` su tablet) per garantire
 *   un'ottima superficie di tocco verticale e dare pieno respiro tra le cifre
 *   `00:10` e il micro-riquadro della matita in alto a destra.
 */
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
    val focusManager = LocalFocusManager.current
    val presetHeight = if (isTabletPortrait) 72.dp else 64.dp

    Dialog(
        onDismissRequest = onDismiss,
        // `dismissOnClickOutside = false` evita chiusure involontarie mentre il timer scorre
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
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
                // 1. INTESTAZIONE CON ICONA VETTORIALE (Zero emoji)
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

                // 2. DISPLAY DIGITALE PRINCIPALE (Cifre tabulari `tnum` per zero tremolii durante il countdown)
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
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { focusManager.clearFocus() }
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

                // 3. GRIGLIA 2x2 DEI 4 PRESET RAPIDI EDITABILI (Altezza generosa `64.dp`/`72.dp` + micro-riquadro matita)
                AnimatedVisibility(
                    visible = !isRunning && !isPaused,
                    enter = fadeIn(tween(220)) + expandVertically(tween(220)),
                    exit = fadeOut(tween(180)) + shrinkVertically(tween(180))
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
                                            onClick = { onSelectPreset(rawPreset) },
                                            height = presetHeight,
                                            shapeRadius = 16.dp,
                                            textStyle = MaterialTheme.typography.titleLarge,
                                            modifier = Modifier.weight(1f),
                                            trailingContent = {
                                                TimerPresetEditBadge(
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

                // 4. PULSANTI D'AZIONE INFERIORI
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isRunning || isPaused) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AnimatedVisibility(
                                visible = timeLeft > 0,
                                enter = fadeIn(tween(250)) + expandHorizontally(tween(250)),
                                exit = fadeOut(tween(250)) + shrinkHorizontally(tween(250)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Button(
                                    onClick = onTogglePauseResume,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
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
                                    modifier = Modifier.size(if (timeLeft > 0) 26.dp else 22.dp)
                                )
                                AnimatedVisibility(
                                    visible = timeLeft <= 0,
                                    enter = fadeIn(tween(250)) + expandHorizontally(tween(250)),
                                    exit = fadeOut(tween(250)) + shrinkHorizontally(tween(250))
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
                            onClick = onStartTimer,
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
                        onClick = onDismiss,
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

/**
 * ====================================================================
 * POPUP MODALE DI MODIFICA DEL SINGOLO PRESET TIMER
 * ====================================================================
 */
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
    val keyboardController = LocalSoftwareKeyboardController.current
    val view = LocalView.current

    SideEffect {
        val dialogWindow = (view as? DialogWindowProvider)?.window
            ?: (view.parent as? DialogWindowProvider)?.window
        dialogWindow?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN)
    }

    LaunchedEffect(Unit) {
        delay(150)
        focusRequesterPreset.requestFocus()
        keyboardController?.show()
    }

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false
        )
    ) {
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
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(onDone = { onSave() }),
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
                            onClick = onCancel,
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
                            onClick = onSave,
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

/**
 * ====================================================================
 * WRAPPER RETROCOMPATIBILE: TimerSettingsDialog
 * ====================================================================
 */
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

/**
 * ====================================================================
 * LOGICA DI VIBRAZIONE CONTINUA ALLO SCADERE DEL TIMER
 * ====================================================================
 */
private fun triggerContinuousAlarm(vibrator: android.os.Vibrator) {
    val timings = longArrayOf(0, 400, 200, 400, 200)
    val amplitudes = intArrayOf(0, 255, 0, 255, 0)
    vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, 0))
}

/**
 * ====================================================================
 * GESTORE AUDIO: Suono di Allarme (RingtoneManager)
 * ====================================================================
 */
private fun riproduciSuonoTimer(context: Context): Ringtone? {
    return try {
        var suonoUri: Uri? = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        if (suonoUri == null) {
            suonoUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }
        val ringtone = RingtoneManager.getRingtone(context, suonoUri)
        ringtone?.play()
        ringtone
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}