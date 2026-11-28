package com.n380.scorecounter.ui.screens.landscape

// ====================================================================
// 1. AREA IMPORTAZIONI E LIBRERIE
// ====================================================================
import android.view.WindowManager // Configurazione modalità softInput della finestra Dialog
import androidx.compose.animation.AnimatedVisibility // Animazione fluida comparsa/scomparsa tasti Pausa/Stop
import androidx.compose.animation.animateContentSize // Ridimensionamento fluido riga controlli
import androidx.compose.animation.core.tween // Durata animazioni
import androidx.compose.animation.expandHorizontally // Espansione orizzontale pulsanti
import androidx.compose.animation.fadeIn // Comparsa graduale
import androidx.compose.animation.fadeOut // Scomparsa graduale
import androidx.compose.animation.shrinkHorizontally // Contrazione orizzontale pulsanti
import androidx.compose.foundation.BorderStroke // Bordi sottili per Surface e pulsanti Material 3
import androidx.compose.foundation.layout.* // Layout di base (Box, Row, Column, Spacer, Padding, IntrinsicSize)
import androidx.compose.foundation.shape.RoundedCornerShape // Angoli arrotondati Material 3 Expressive
import androidx.compose.foundation.text.BasicTextField // Campo numerico invisibile sovrapposto al display digitale MM:SS
import androidx.compose.foundation.text.KeyboardActions // Gestione tasto Conferma/Done sulla tastiera numerica
import androidx.compose.foundation.text.KeyboardOptions // Configurazione tastiera numerica
import androidx.compose.material.icons.Icons // Catalogo icone vettoriali Material Design
import androidx.compose.material.icons.filled.Close // Icona chiusura finestra dialogo
import androidx.compose.material.icons.filled.Pause // Icona pausa timer
import androidx.compose.material.icons.filled.PlayArrow // Icona avvio/ripresa timer
import androidx.compose.material.icons.filled.Schedule // Icona orologio per intestazione preset rapidi
import androidx.compose.material.icons.filled.Stop // Icona arresto timer e sveglia
import androidx.compose.material.icons.filled.Timer // Icona vettoriale cronometro/timer al posto dell'emoji
import androidx.compose.material3.* // Componenti Material 3 (Surface, Text, Button, OutlinedButton)
import androidx.compose.runtime.Composable // Annotazione Composable
import androidx.compose.runtime.SideEffect // Applica SOFT_INPUT_ADJUST_PAN alla finestra del Dialog
import androidx.compose.ui.Alignment // Allineamento elementi negli assi X e Y
import androidx.compose.ui.Modifier // Modificatori di dimensioni, spaziature, bordi e interazioni
import androidx.compose.ui.draw.alpha // Attenuazione visiva dei preset quando il countdown è in corso
import androidx.compose.ui.focus.onFocusChanged // Rileva quando il display digitale riceve il focus per digitare
import androidx.compose.ui.graphics.Color // Rappresentazione colori RGB/ARGB
import androidx.compose.ui.graphics.SolidColor // Pennello trasparente per nascondere il cursore standard
import androidx.compose.ui.platform.LocalConfiguration // Distingue Tablet Landscape da Smartphone Landscape
import androidx.compose.ui.platform.LocalFocusManager // Chiusura tastiera alla conferma
import androidx.compose.ui.platform.LocalView // Accesso alla View radice del Dialog per configurare WindowManager
import androidx.compose.ui.res.stringResource // Lettura stringhe localizzate da strings.xml
import androidx.compose.ui.text.TextStyle // Stile tipografico
import androidx.compose.ui.text.font.FontWeight // Pesi tipografici (Bold, Black)
import androidx.compose.ui.text.input.ImeAction // Azione IME della tastiera (Done)
import androidx.compose.ui.text.input.KeyboardType // Tipo tastiera (Number)
import androidx.compose.ui.text.style.TextAlign // Allineamento orizzontale testo
import androidx.compose.ui.text.style.TextOverflow // Gestione sicura overflow su singola riga
import androidx.compose.ui.unit.dp // Unità Dp indipendente dalla densità
import androidx.compose.ui.unit.sp // Unità Sp scalabile per tipografia
import androidx.compose.ui.window.Dialog // Finestra modale sovrapposta
import androidx.compose.ui.window.DialogProperties // Proprietà avanzate per la finestra Dialog
import androidx.compose.ui.window.DialogWindowProvider // Accesso diretto alla Window sottostante il Dialog
import com.n380.scorecounter.R // Risorse XML del progetto
import com.n380.scorecounter.ui.components.AnimatedSelectableChip // Chip animato condiviso per i 4 preset rapidi
import com.n380.scorecounter.ui.components.AutoResizedText // Testo auto-adattivo per intestazioni
import com.n380.scorecounter.ui.screens.TimerPresetEditBadge // Micro-riquadro arrotondato condiviso per la matita
import com.n380.scorecounter.ui.screens.formatRawTimeToMMSS // Formattazione cifra grezza -> "MM:SS"
import com.n380.scorecounter.ui.screens.stripTimerEmojis // Rimozione emoji residue dal titolo
import com.n380.scorecounter.ui.screens.toTimerSentenceCase // Formattazione Sentence case ("Avvia timer", "Chiudi")
import kotlin.math.abs // Valore assoluto per conteggio negativo dopo lo zero ("-00:05")

/**
 * ====================================================================
 * LAYOUT ORIZZONTALE (Landscape) PER IL DIALOGO DEL TIMER
 * ====================================================================
 * 🧠 PROPORZIONI CALIBRATE PER SCHERMI GRANDI (Tablet) E SMARTPHONE LANDSCAPE:
 * 1. TABLET LANDSCAPE (`screenWidthDp >= 840 && screenHeightDp >= 500`):
 *    - Modale ampio (`max = 980.dp`, `84%` dello schermo) che sfrutta l'ampiezza del tablet.
 *    - Preset rapidi grandi (`96.dp` di altezza) con testo `headlineMedium`, micro-riquadro
 *      matita `32.dp` in alto a destra, display digitale a `72.sp` e pulsanti da `58.dp`.
 * 2. SMARTPHONE LANDSCAPE:
 *    - Modale compatto (`max = 820.dp`, `92%` dello schermo), preset da `56.dp` con
 *      micro-riquadro matita `28.dp` e pulsanti da `48.dp`.
 * 3. SIMMETRIA TRA LE DUE COLONNE:
 *    - `IntrinsicSize.Max` + `fillMaxHeight()` allinea bordo superiore e inferiore della
 *      colonna sinistra (display + pulsanti) con la scheda preset a destra.
 */
@Composable
internal fun TimerDialogLandscape(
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
    // Distinguiamo Tablet Landscape (es. 1280x800dp) da Smartphone Landscape (es. 915x412dp)
    val isTabletLandscape = configuration.screenWidthDp >= 840 && configuration.screenHeightDp >= 500

    val focusManager = LocalFocusManager.current
    val view = LocalView.current

    // Configura SOFT_INPUT_ADJUST_PAN per evitare che la tastiera schiacci il modale
    SideEffect {
        val dialogWindow = (view as? DialogWindowProvider)?.window
            ?: (view.parent as? DialogWindowProvider)?.window
        dialogWindow?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN)
    }

    // Parametri proporzionati per Tablet Landscape vs Smartphone Landscape
    val outerPadding = if (isTabletLandscape) 26.dp else 16.dp
    val columnSpacing = if (isTabletLandscape) 24.dp else 14.dp
    val innerSpacing = if (isTabletLandscape) 16.dp else 10.dp
    val digitFontSize = if (isTabletLandscape) 72.sp else 46.sp
    val presetCardHeight = if (isTabletLandscape) 96.dp else 56.dp
    val buttonHeight = if (isTabletLandscape) 58.dp else 48.dp

    Dialog(
        onDismissRequest = onDismiss,
        // `dismissOnClickOutside = false` impedisce chiusure accidentali durante la partita
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            modifier = Modifier
                .then(
                    if (isTabletLandscape) {
                        Modifier.widthIn(max = 980.dp).fillMaxWidth(0.84f)
                    } else {
                        Modifier.widthIn(max = 820.dp).fillMaxWidth(0.92f)
                    }
                )
                .wrapContentHeight()
                .heightIn(max = screenHeight * 0.92f),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.background,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
        ) {
            // `IntrinsicSize.Max` garantisce che la colonna sinistra (Display + Pulsanti)
            // e la colonna destra (Scheda Preset Rapidi) abbiano esattamente la stessa altezza totale.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max)
                    .padding(outerPadding),
                horizontalArrangement = Arrangement.spacedBy(columnSpacing)
            ) {
                // ============================================================
                // COLONNA SINISTRA (46%): TITOLO, DISPLAY DIGITALE & CONTROLLI
                // ============================================================
                Column(
                    modifier = Modifier
                        .weight(0.46f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(innerSpacing)
                ) {
                    // 1. Intestazione con icona vettoriale `Icons.Filled.Timer`
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(if (isTabletLandscape) 34.dp else 28.dp)
                        )
                        AutoResizedText(
                            text = stringResource(R.string.titolo_timer_sfida).stripTimerEmojis(),
                            style = if (isTabletLandscape) {
                                MaterialTheme.typography.headlineMedium
                            } else {
                                MaterialTheme.typography.headlineSmall
                            },
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // 2. Display Digitale (`weight(1f)` per allinearsi perfettamente alla scheda preset a destra)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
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
                                .fillMaxSize()
                                .padding(vertical = if (isTabletLandscape) 24.dp else 12.dp, horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isRunning || isPaused) {
                                val totalSeconds = abs(timeLeft)
                                val m = totalSeconds / 60
                                val s = totalSeconds % 60
                                val sign = if (timeLeft < 0) "-" else ""

                                Text(
                                    text = "$sign%02d:%02d".format(m, s),
                                    style = MaterialTheme.typography.displayMedium.copy(
                                        fontSize = digitFontSize,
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
                                            style = MaterialTheme.typography.displayMedium.copy(
                                                fontSize = digitFontSize,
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

                    // 3. Pulsanti d'azione inferiori (Avvia / Pausa+Stop / Chiudi)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(if (isTabletLandscape) 10.dp else 8.dp)
                    ) {
                        if (isRunning || isPaused) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateContentSize(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                                            .height(buttonHeight),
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
                                            modifier = Modifier.size(if (isTabletLandscape) 28.dp else 24.dp)
                                        )
                                    }
                                }

                                Button(
                                    onClick = onStopTimer,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(buttonHeight),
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
                                                style = if (isTabletLandscape) {
                                                    MaterialTheme.typography.titleLarge
                                                } else {
                                                    MaterialTheme.typography.titleMedium
                                                },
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
                                    .height(buttonHeight),
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(if (isTabletLandscape) 26.dp else 22.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.btn_avvia_timer).toTimerSentenceCase(),
                                    style = if (isTabletLandscape) {
                                        MaterialTheme.typography.titleLarge
                                    } else {
                                        MaterialTheme.typography.titleMedium
                                    },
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
                                .height(buttonHeight),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.desc_chiudi_icon),
                                modifier = Modifier.size(if (isTabletLandscape) 24.dp else 20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.btn_chiudi).toTimerSentenceCase(),
                                style = if (isTabletLandscape) {
                                    MaterialTheme.typography.titleLarge
                                } else {
                                    MaterialTheme.typography.titleMedium
                                },
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // ============================================================
                // COLONNA DESTRA (54%): SCHEDA 4 PRESET RAPIDI EDITABILI (2x2)
                // ============================================================
                Surface(
                    modifier = Modifier
                        .weight(0.54f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(if (isTabletLandscape) 20.dp else 12.dp)
                            .alpha(if (isRunning || isPaused) 0.55f else 1f),
                        verticalArrangement = Arrangement.spacedBy(if (isTabletLandscape) 14.dp else 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(if (isTabletLandscape) 24.dp else 20.dp)
                            )
                            AutoResizedText(
                                text = stringResource(R.string.titolo_preset_rapidi),
                                style = if (isTabletLandscape) {
                                    MaterialTheme.typography.titleLarge
                                } else {
                                    MaterialTheme.typography.titleMedium
                                },
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Griglia 2x2 ampia e ben distanziata sia su Tablet (`96.dp`) che su Smartphone (`56.dp`)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(
                                space = if (isTabletLandscape) 14.dp else 10.dp,
                                alignment = Alignment.CenterVertically
                            )
                        ) {
                            val rows = presets.chunked(2)
                            rows.forEachIndexed { rowIndex, rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(if (isTabletLandscape) 14.dp else 10.dp)
                                ) {
                                    rowItems.forEachIndexed { colIndex, rawPreset ->
                                        val actualIndex = rowIndex * 2 + colIndex
                                        val formattedText = formatRawTimeToMMSS(rawPreset)
                                        val isPresetSelected = (rawInput == rawPreset) && !isRunning && !isPaused

                                        AnimatedSelectableChip(
                                            text = formattedText,
                                            isSelected = isPresetSelected,
                                            onClick = {
                                                if (!isRunning && !isPaused) {
                                                    focusManager.clearFocus()
                                                    onSelectPreset(rawPreset)
                                                }
                                            },
                                            height = presetCardHeight,
                                            shapeRadius = if (isTabletLandscape) 18.dp else 16.dp,
                                            textStyle = if (isTabletLandscape) {
                                                MaterialTheme.typography.headlineMedium
                                            } else {
                                                MaterialTheme.typography.titleLarge
                                            },
                                            modifier = Modifier.weight(1f),
                                            trailingContent = {
                                                TimerPresetEditBadge(
                                                    isSelected = isPresetSelected,
                                                    enabled = !isRunning && !isPaused,
                                                    isLargeScreen = isTabletLandscape,
                                                    onClick = {
                                                        if (!isRunning && !isPaused) {
                                                            onEditPreset(actualIndex, rawPreset)
                                                        }
                                                    }
                                                )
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
}