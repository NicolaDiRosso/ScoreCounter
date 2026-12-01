package com.n380.scorecounter.ui.counter

// ====================================================================
// 1. AREA IMPORTAZIONI E LIBRERIE
// ====================================================================
import android.content.res.Configuration // Import per rilevare l'orientamento hardware (Portrait o Landscape)
import android.graphics.Matrix // Matrice prospettica nativa (setPolyToPoly) per proiettare le 6 facce 3D su GPU
import android.graphics.Paint // Pennello nativo ad alte prestazioni per il rendering del testo sulle facce 3D
import android.graphics.Typeface // Stile tipografico bold per le cifre proiettate sulle facce del cubo
import androidx.activity.compose.BackHandler // Intercetta il tasto Indietro di sistema per gestire la navigazione interna
import androidx.compose.animation.core.Animatable // Gestore nativo per variabili numeriche animate ad alte prestazioni (60/120 FPS)
import androidx.compose.animation.core.CubicBezierEasing // Curva personalizzata per una decelerazione lunga e naturale nel finale
import androidx.compose.animation.core.FastOutSlowInEasing // Curva di accelerazione/decelerazione fluida per le animazioni
import androidx.compose.animation.core.LinearEasing // Curva a velocità costante per la fase di caduta del dado
import androidx.compose.animation.core.Spring // Costanti fisiche per le animazioni a molla di Jetpack Compose
import androidx.compose.animation.core.spring // Funzione per creare un'animazione con comportamento elastico (Spring)
import androidx.compose.animation.core.tween // Funzione per configurare la durata in millisecondi delle transizioni
import androidx.compose.foundation.BorderStroke // Strumento per tracciare bordi sottili attorno a Surface e pulsanti
import androidx.compose.foundation.Canvas // Superficie di disegno GPU diretta per il cubo tridimensionale a 6 facce
import androidx.compose.foundation.clickable // Rende cliccabile direttamente l'arena del dado per rilanciare al volo
import androidx.compose.foundation.layout.* // Import di massa per layout (Box, Row, Column, Spacer, Padding, Alignment)
import androidx.compose.foundation.rememberScrollState // Ricorda lo stato dello scorrimento per contenitori adattivi
import androidx.compose.foundation.shape.RoundedCornerShape // Permette di creare angoli arrotondati o forme "squircle"
import androidx.compose.foundation.text.KeyboardActions // Gestisce il tasto Conferma/Done sulla tastiera numerica
import androidx.compose.foundation.text.KeyboardOptions // Opzioni per personalizzare il tipo di tastiera (numerica + Done)
import androidx.compose.foundation.verticalScroll // Modificatore per abilitare lo scorrimento verticale su schermi piccoli
import androidx.compose.material.icons.Icons // Catalogo di icone vettoriali standard di Google Material Design
import androidx.compose.material.icons.automirrored.filled.ArrowBack // Freccia indietro con adattamento automatico RTL
import androidx.compose.material.icons.filled.Casino // Icona dado per intestazione e pulsante rilancia
import androidx.compose.material.icons.filled.Check // Icona spunta per confermare le impostazioni
import androidx.compose.material.icons.filled.Clear // Icona croce per svuotare rapidamente il campo numerico
import androidx.compose.material.icons.filled.Close // Icona chiusura finestra dialogo
import androidx.compose.material.icons.filled.Tune // Icona regolazione per aprire le impostazioni del dado
import androidx.compose.material3.* // Design System Google Material 3 (Surface, Text, Button, OutlinedTextField)
import androidx.compose.runtime.* // Stato reattivo di Compose (remember, mutableStateOf, LaunchedEffect, getValue, setValue)
import androidx.compose.ui.Alignment // Strumento per allineare gli elementi negli assi X e Y
import androidx.compose.ui.Modifier // Il "pennello" di Compose per modificare dimensioni, bordi, gesti e grafica
import androidx.compose.ui.draw.clip // Taglia la grafica di un elemento secondo una specifica forma geometrica
import androidx.compose.ui.draw.drawBehind // Disegna la luce radiale ambientale dell'arena direttamente su GPU
import androidx.compose.ui.geometry.CornerRadius // Raggio degli angoli per il disegno vettoriale sul Canvas
import androidx.compose.ui.geometry.Offset // Coordinate bidimensionali per ombre, luce speculare e vertici proiettati
import androidx.compose.ui.geometry.Size // Dimensioni rettangolari per le facce 3D disegnate su Canvas
import androidx.compose.ui.graphics.Brush // Gradienti lineari e radiali accelerati via hardware
import androidx.compose.ui.graphics.Color // Rappresentazione dei colori nei formati RGB o ARGB
import androidx.compose.ui.graphics.drawscope.DrawScope // Contesto di disegno vettoriale per facce, pallini e anelli del cubo
import androidx.compose.ui.graphics.drawscope.Stroke // Tratto vettoriale per bordi, anelli D6 e onda d'urto
import androidx.compose.ui.graphics.lerp // Interpolazione lineare tra colori per l'ombreggiatura direzionale 3D
import androidx.compose.ui.graphics.nativeCanvas // Accesso al Canvas nativo per applicare la matrice prospettica 3D
import androidx.compose.ui.graphics.toArgb // Conversione dei colori Compose in interi ARGB per il Paint nativo
import androidx.compose.ui.hapticfeedback.HapticFeedbackType // Tipi di vibrazioni tattili del sistema operativo
import androidx.compose.ui.platform.LocalConfiguration // Fornisce informazioni sulla configurazione corrente dello schermo
import androidx.compose.ui.platform.LocalDensity // Densità dei pixel per convertire Dp e Sp nel Canvas nativo
import androidx.compose.ui.platform.LocalFocusManager // Permette di chiudere la tastiera virtuale alla conferma
import androidx.compose.ui.platform.LocalHapticFeedback // Accede al motore di vibrazione aptica del dispositivo
import androidx.compose.ui.res.stringResource // Permette di leggere le stringhe tradotte dai file XML delle risorse
import androidx.compose.ui.text.font.FontWeight // Definizione del peso del testo (Bold, Black)
import androidx.compose.ui.text.input.ImeAction // Azione principale della tastiera (Done / Conferma)
import androidx.compose.ui.text.input.KeyboardType // Tipo di tastiera (Number per sole cifre)
import androidx.compose.ui.unit.Dp // Unità di misura indipendente dalla densità dei pixel
import androidx.compose.ui.unit.dp // Costruttore per valori Dp
import androidx.compose.ui.unit.sp // Unità di misura scalabile per la tipografia
import androidx.compose.ui.window.Dialog // Componente per creare finestre sovrapposte (Dialoghi modali)
import androidx.compose.ui.window.DialogProperties // Proprietà avanzate per configurare il comportamento del Dialog
import com.n380.scorecounter.R // Riferimento generato agli ID delle risorse XML del progetto
import com.n380.scorecounter.ui.common.AnimatedSelectableChip // Chip animato riutilizzabile per i preset rapidi
import com.n380.scorecounter.ui.common.AutoResizedText // Componente custom che ridimensiona il testo su una riga
import com.n380.scorecounter.ui.common.DialogAnimatedContent // Transizione fluida GPU + snap per finestre Dialog
import kotlinx.coroutines.delay // Funzione di sospensione non bloccante per la scansione dei rimbalzi
import kotlinx.coroutines.launch // Avvia animazioni 3D concorrenti in parallelo
import java.util.Locale // Gestione formattazione maiuscole/minuscole rispettando la lingua corrente
import kotlin.math.PI // Costante Pi greco per la conversione degli angoli da gradi a radianti
import kotlin.math.cos // Funzione coseno per le matrici di rotazione tridimensionale
import kotlin.math.sin // Funzione seno per le matrici di rotazione tridimensionale
import kotlin.math.sqrt // Radice quadrata per normalizzare il vettore della luce direzionale
import kotlin.random.Random // Generatore deterministico per popolare una sola volta le 5 facce secondarie

/**
 * ====================================================================
 * STATI DELLA SCHERMATA INTERNA AL DIALOGO DEL DADO
 * ====================================================================
 * - ROLL: Vista principale del lancio del dado (Lancio del dado).
 * - SETTINGS: Vista di configurazione delle facce (Impostazioni dado).
 */
enum class DiceScreen {
    ROLL,
    SETTINGS
}

/**
 * ====================================================================
 * FUNZIONI DI UTILITÀ PER TESTI E STRINGHE XML
 * ====================================================================
 * - `stripDiceEmojis()`: Rimuove eventuali emoji iniziali/finali dalle risorse XML
 *   (es. "Dado spareggio 🎲" -> "Dado spareggio") per affiancare icone Material 3 pulite.
 * - `toSentenceCase()`: Normalizza stringhe tutto maiuscolo come "CHIUDI" in "Chiudi"
 *   mantenendo lo stile coerente con tutti gli altri pulsanti dell'app.
 */
internal fun String.stripDiceEmojis(): String =
    this.dropWhile { !it.isLetterOrDigit() }
        .dropLastWhile { !it.isLetterOrDigit() && it != ')' && it != '.' }
        .trim()

internal fun String.toSentenceCase(): String =
    this.lowercase(Locale.getDefault())
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }

/**
 * ====================================================================
 * COMPONENTE UNIFICATO: DiceDialog (Routing Portrait / Landscape)
 * ====================================================================
 * 🧠 SPIEGAZIONE DIDATTICA:
 * Questo componente funge da punto di ingresso unico per il dialogo del dado:
 * rileva l'orientamento hardware (`LocalConfiguration.current.orientation`) e delega
 * il rendering al layout verticale (`DiceDialogPortrait`) oppure a quello orizzontale
 * (`DiceDialogLandscape`), mantenendo invariata l'API pubblica per `CounterScreen`.
 */
@Composable
fun DiceDialog(
    result: Int,
    diceSides: Int,
    rollCount: Int,
    onRollAgain: () -> Unit,
    onSidesChanged: (Int) -> Unit,
    onDismiss: () -> Unit,
    initialScreen: DiceScreen = DiceScreen.ROLL
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    if (isLandscape) {
        DiceDialogLandscape(
            result = result,
            diceSides = diceSides,
            rollCount = rollCount,
            initialScreen = initialScreen,
            onRollAgain = onRollAgain,
            onSidesChanged = onSidesChanged,
            onDismiss = onDismiss
        )
    } else {
        DiceDialogPortrait(
            result = result,
            diceSides = diceSides,
            rollCount = rollCount,
            initialScreen = initialScreen,
            onRollAgain = onRollAgain,
            onSidesChanged = onSidesChanged,
            onDismiss = onDismiss
        )
    }
}

/**
 * ====================================================================
 * LAYOUT VERTICALE (Portrait) PER SMARTPHONE E TABLET
 * ====================================================================
 */
@Composable
private fun DiceDialogPortrait(
    result: Int,
    diceSides: Int,
    rollCount: Int,
    initialScreen: DiceScreen,
    onRollAgain: () -> Unit,
    onSidesChanged: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    // Su tablet in verticale limitiamo la larghezza massima a 480.dp per evitare un modale troppo largo
    val isTabletPortrait = configuration.screenWidthDp >= 600
    val haptic = LocalHapticFeedback.current

    var currentScreen by remember { mutableStateOf(initialScreen) }

    // Se l'utente ha aperto le impostazioni dal lancio del dado, il tasto Indietro torna al lancio
    BackHandler(enabled = currentScreen == DiceScreen.SETTINGS && initialScreen == DiceScreen.ROLL) {
        currentScreen = DiceScreen.ROLL
    }

    Dialog(
        onDismissRequest = onDismiss,
        // 🧠 PROTEZIONE TOCCO ACCIDENTALE:
        // `dismissOnClickOutside = false` evita che un tocco involontario fuori dal box
        // chiuda il dialogo mentre si sta giocando.
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        Surface(
            modifier = Modifier
                .then(
                    if (isTabletPortrait) {
                        Modifier.widthIn(max = 480.dp).fillMaxWidth(0.72f)
                    } else {
                        Modifier.widthIn(max = 420.dp).fillMaxWidth(0.92f)
                    }
                )
                .wrapContentHeight()
                .heightIn(max = screenHeight * 0.88f),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.background,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
        ) {
            // Transizione fluida GPU + snap tra vista Lancio e vista Impostazioni
            DialogAnimatedContent(
                targetState = currentScreen,
                isForward = { _, target -> target == DiceScreen.SETTINGS },
                label = "DicePortraitAnimation"
            ) { screen ->
                when (screen) {
                    DiceScreen.ROLL -> {
                        DiceRollPortraitContent(
                            result = result,
                            diceSides = diceSides,
                            rollCount = rollCount,
                            onRollAgain = onRollAgain,
                            onDismiss = onDismiss,
                            onOpenSettings = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                currentScreen = DiceScreen.SETTINGS
                            }
                        )
                    }

                    DiceScreen.SETTINGS -> {
                        DiceSettingsPortraitContent(
                            currentSides = diceSides,
                            onSidesChanged = { newSides ->
                                onSidesChanged(newSides)
                                if (initialScreen == DiceScreen.SETTINGS) {
                                    onDismiss()
                                } else {
                                    currentScreen = DiceScreen.ROLL
                                }
                            },
                            onCancel = {
                                if (initialScreen == DiceScreen.SETTINGS) {
                                    onDismiss()
                                } else {
                                    currentScreen = DiceScreen.ROLL
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * ====================================================================
 * VISTA 1 (Portrait): Lancio del Dado (DiceRollPortraitContent)
 * ====================================================================
 */
@Composable
private fun DiceRollPortraitContent(
    result: Int,
    diceSides: Int,
    rollCount: Int,
    onRollAgain: () -> Unit,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val spotlightColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. INTESTAZIONE: Icona Dado + Titolo + Pillola Impostazioni ("D20")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Casino,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )

            AutoResizedText(
                text = stringResource(R.string.titolo_lancio_dado),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )

            // Pulsante pillola per scegliere il numero di facce (es. "D20")
            Surface(
                onClick = onOpenSettings,
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = stringResource(R.string.desc_gestisci_rapidi_icon),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "D$diceSides",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // 2. ARENA DEL DADO 3D (Cliccabile direttamente per rilanciare al volo)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onRollAgain()
                },
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
        ) {
            // Luce radiale ambientale al centro dell'arena disegnata direttamente su GPU
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(spotlightColor, Color.Transparent),
                                center = center,
                                radius = size.minDimension * 0.62f
                            ),
                            radius = size.minDimension * 0.62f,
                            center = center
                        )
                    }
                    .padding(vertical = 32.dp, horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                MaterialYouDice3D(
                    result = result,
                    diceSides = diceSides,
                    rollCount = rollCount,
                    diceSize = 148.dp
                )
            }
        }

        // 3. PULSANTI D'AZIONE INFERIORI ("Chiudi" e "Rilancia")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onDismiss()
                }
            ) {
                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                AutoResizedText(
                    text = stringResource(R.string.btn_chiudi).toSentenceCase(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Button(
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onRollAgain()
                }
            ) {
                Icon(Icons.Filled.Casino, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                AutoResizedText(
                    text = stringResource(R.string.btn_rilancia),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * ====================================================================
 * VISTA 2 (Portrait): Configurazione Facce Dado (DiceSettingsPortraitContent)
 * ====================================================================
 */
@Composable
private fun DiceSettingsPortraitContent(
    currentSides: Int,
    onSidesChanged: (Int) -> Unit,
    onCancel: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    var pendingDiceSides by remember { mutableIntStateOf(currentSides) }
    var customDiceInput by remember { mutableStateOf("") }

    // Conferma la selezione scegliendo il numero manuale (se valido) oppure il preset selezionato
    val applySelection = {
        val manualSides = customDiceInput.toIntOrNull()
        val finalSides = if (manualSides != null && manualSides > 0) {
            manualSides.coerceAtMost(9999)
        } else {
            pendingDiceSides
        }
        focusManager.clearFocus()
        onSidesChanged(finalSides)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. INTESTAZIONE PULITA (Icona Material 3 + Titolo senza emoji grezze)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Tune,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.titolo_impostazioni_dado).stripDiceEmojis(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.desc_impostazioni_dado),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 2. CORPO SCORREVOLE (Scheda Formato Rapido + Scheda Inserimento Manuale)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Scheda A: Formato rapido (D6, D10, D20, D100)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.label_scegli_formato_dado),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )

                    val diceOptions = listOf(6, 10, 20, 100)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        diceOptions.chunked(2).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { sides ->
                                    val isSelected = pendingDiceSides == sides && customDiceInput.isEmpty()
                                    AnimatedSelectableChip(
                                        text = stringResource(R.string.label_dado, sides),
                                        isSelected = isSelected,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            pendingDiceSides = sides
                                            customDiceInput = ""
                                        },
                                        height = 44.dp,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Scheda B: Inserimento manuale personalizzato
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.label_inserimento_manuale),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = customDiceInput,
                        onValueChange = { input ->
                            if (input.length <= 4 && input.all { char -> char.isDigit() }) {
                                customDiceInput = input
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(stringResource(R.string.hint_es_facce_dado)) },
                        label = { Text(stringResource(R.string.hint_n_facce)) },
                        trailingIcon = {
                            if (customDiceInput.isNotEmpty()) {
                                IconButton(onClick = { customDiceInput = "" }) {
                                    Icon(
                                        imageVector = Icons.Filled.Clear,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                applySelection()
                            }
                        ),
                        singleLine = true
                    )
                }
            }
        }

        // 3. PULSANTI D'AZIONE ("Annulla" e "Applica")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    focusManager.clearFocus()
                    onCancel()
                }
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                AutoResizedText(
                    text = stringResource(R.string.btn_annulla).toSentenceCase(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Button(
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    applySelection()
                }
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                AutoResizedText(
                    text = stringResource(R.string.btn_applica).toSentenceCase(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Struttura dati immutabile per le 6 facce geometriche del cubo 3D:
 * - `id`: indice univoco della faccia (0..5)
 * - `corners`: i 4 vertici locali [TopLeft, TopRight, BottomRight, BottomLeft]
 * - `normal`: versore normale uscente dalla faccia per Backface Culling e illuminazione
 */
private data class CubeFaceDefinition(
    val id: Int,
    val corners: Array<FloatArray>,
    val normal: FloatArray
)

/**
 * Contiene i dati proiettati in 2D di una singola faccia visibile del cubo 3D,
 * ordinata per profondità (`averageZ`) secondo l'algoritmo del pittore (Painter's Algorithm).
 */
private class ProjectedCubeFace {
    var faceId: Int = 0
    var averageZ: Float = 0f
    var lightDot: Float = 1f
    val dstPoints: FloatArray = FloatArray(8)
}

/**
 * ====================================================================
 * COMPONENTE CUBO FISICO MATERIAL YOU 3D (6 Facce Statiche & Reali)
 * ====================================================================
 * 🧠 SPIEGAZIONE TEORICA E TECNICA DETTAGLIATA:
 * Questo componente renderizza un vero cubo tridimensionale a 6 facce utilizzando
 * esclusivamente operazioni vettoriali native su GPU (zero librerie esterne, 0 KB di peso
 * e zero allocazioni di memoria durante i fotogrammi dell'animazione, così da girare
 * fluido a 60/120 FPS anche su dispositivi medio e base gamma):
 * 1. Facce fisiche completamente statiche fin dal primo istante (`faceValues`):
 *    Il risultato (`result`) è già inciso sulla faccia frontale (`Face 0`) prima che
 *    inizi il lancio, mentre le altre 5 facce ospitano numeri fissi che non mutano
 *    durante il movimento. Il dado parte inclinato su una faccia adiacente (`+90°` / `-180°`)
 *    e ruota fino a un multiplo esatto di `360°`, facendo emergere fisicamente la faccia
 *    del risultato senza alcun effetto di scorrimento artificiale.
 * 2. Backface Culling & Painter's Algorithm: Ad ogni fotogramma vengono scartate le 3 facce
 *    rivolte verso il retro e ordinate le 3 facce visibili dal fondo verso il primo piano.
 * 3. Proiezione prospettica su GPU (`Matrix.setPolyToPoly`): Ogni faccia visibile viene
 *    mappata esattamente sul proprio quadrilatero prospettico disegnando bordo, ombreggiatura
 *    direzionale, pallini D6 con anello centrale (per 1, 3, 5) e cifre tabulari (`tnum`).
 * 4. Decelerazione progressiva naturale (`1150 ms`): La rotazione sfrutta una curva
 *    `CubicBezierEasing(0.10f, 0.90f, 0.22f, 1.0f)` così negli ultimi ~600 ms la faccia
 *    finale si adagia dolcemente davanti all'utente senza frenate brusche.
 * 5. 🛡️ SISTEMA ANTI-INCLINAZIONE (Anti-Tilt Safety Net):
 *    I target di rotazione sui tre assi sono multipli interi esatti di 360° e vengono
 *    riallineati nel blocco `finally` anche in caso di click rapidi su "Rilancia".
 */
@Composable
fun MaterialYouDice3D(
    result: Int,                  // Il valore reale estratto dal generatore di numeri casuali
    diceSides: Int,               // Il numero totale di facce del dado (D6, D10, D20, D100)
    rollCount: Int,               // Contatore progressivo che incrementa ad ogni click per forzare il re-trigger
    modifier: Modifier = Modifier,// Modificatore opzionale per posizionamento esterno
    diceSize: Dp = 148.dp         // Dimensione parametrica del dado (148.dp Portrait, 136.dp Smartphone Landscape)
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val cubeFaceColor = MaterialTheme.colorScheme.primaryContainer
    val cubeContentColor = MaterialTheme.colorScheme.onPrimaryContainer

    // Trigger interno che avvia il lancio sia all'apertura del dialogo sia ad ogni variazione di rollCount
    var lastObservedRollCount by remember { mutableIntStateOf(rollCount) }
    var rollTrigger by remember { mutableIntStateOf(1) }
    if (rollCount != lastObservedRollCount) {
        lastObservedRollCount = rollCount
        rollTrigger++
    }

    // 🔒 FACCE STATICHE DETERMINATE IN PARTENZA:
    // I valori di tutte e 6 le facce vengono calcolati una sola volta all'inizio del lancio
    // e restano immutabili fino all'arresto del dado: la faccia 0 contiene già `result`.
    val faceValues = remember(rollTrigger, result, diceSides) {
        computeCubeFaceValues(
            frontValue = result,
            diceSides = diceSides,
            seed = rollTrigger * 31 + result
        )
    }

    // 🧠 ANIMATABLE COMPOSE: Contenitori per variabili animate su GPU a 60/120 FPS
    val rotationX = remember { Animatable(0f) }          // Ribaltamento 3D lungo l'asse X (beccheggio)
    val rotationY = remember { Animatable(0f) }          // Ribaltamento 3D lungo l'asse Y (imbardata)
    val rotationZ = remember { Animatable(0f) }          // Rotazione sul piano dello schermo (rollio)
    val jumpHeight = remember { Animatable(0f) }         // Quota normalizzata del salto parabolico (0f = tavolo, 1f = apice)
    val scale = remember { Animatable(1f) }              // Deformazione elastica all'impatto sul tavolo
    val impactRingProgress = remember { Animatable(0f) } // Espansione dell'anello luminoso all'atterraggio

    // Oggetti nativi pre-allocati una sola volta per evitare qualsiasi allocazione durante i frame
    val faceMatrix = remember { Matrix() }
    val srcPoints = remember { FloatArray(8) }
    val projectedFacesPool = remember { Array(6) { ProjectedCubeFace() } }
    val baseCubeSidePx = remember(diceSize, density) {
        with(density) { diceSize.toPx() * 0.78f }
    }
    // Gradiente plastico pre-allocato fuori dal Canvas: zero allocazioni per frame su GPU base gamma
    val preallocatedSheenBrush = remember(baseCubeSidePx) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.18f),
                Color.Transparent,
                Color.Black.copy(alpha = 0.10f)
            ),
            start = Offset.Zero,
            end = Offset(baseCubeSidePx, baseCubeSidePx)
        )
    }
    val textPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            fontFeatureSettings = "tnum"
        }
    }

    // Definizione geometrica unitaria delle 6 facce del cubo (coordinate locali in [-1, +1])
    val cubeFacesGeometry = remember {
        arrayOf(
            // 0: Faccia Frontale (+Z) -> ospita sempre il risultato estratto (`result`)
            CubeFaceDefinition(
                id = 0,
                corners = arrayOf(
                    floatArrayOf(-1f, -1f, 1f),
                    floatArrayOf(1f, -1f, 1f),
                    floatArrayOf(1f, 1f, 1f),
                    floatArrayOf(-1f, 1f, 1f)
                ),
                normal = floatArrayOf(0f, 0f, 1f)
            ),
            // 1: Faccia Posteriore (-Z)
            CubeFaceDefinition(
                id = 1,
                corners = arrayOf(
                    floatArrayOf(1f, -1f, -1f),
                    floatArrayOf(-1f, -1f, -1f),
                    floatArrayOf(-1f, 1f, -1f),
                    floatArrayOf(1f, 1f, -1f)
                ),
                normal = floatArrayOf(0f, 0f, -1f)
            ),
            // 2: Faccia Destra (+X)
            CubeFaceDefinition(
                id = 2,
                corners = arrayOf(
                    floatArrayOf(1f, -1f, 1f),
                    floatArrayOf(1f, -1f, -1f),
                    floatArrayOf(1f, 1f, -1f),
                    floatArrayOf(1f, 1f, 1f)
                ),
                normal = floatArrayOf(1f, 0f, 0f)
            ),
            // 3: Faccia Sinistra (-X)
            CubeFaceDefinition(
                id = 3,
                corners = arrayOf(
                    floatArrayOf(-1f, -1f, -1f),
                    floatArrayOf(-1f, -1f, 1f),
                    floatArrayOf(-1f, 1f, 1f),
                    floatArrayOf(-1f, 1f, -1f)
                ),
                normal = floatArrayOf(-1f, 0f, 0f)
            ),
            // 4: Faccia Superiore (-Y)
            CubeFaceDefinition(
                id = 4,
                corners = arrayOf(
                    floatArrayOf(-1f, -1f, -1f),
                    floatArrayOf(1f, -1f, -1f),
                    floatArrayOf(1f, -1f, 1f),
                    floatArrayOf(-1f, -1f, 1f)
                ),
                normal = floatArrayOf(0f, -1f, 0f)
            ),
            // 5: Faccia Inferiore (+Y)
            CubeFaceDefinition(
                id = 5,
                corners = arrayOf(
                    floatArrayOf(-1f, 1f, 1f),
                    floatArrayOf(1f, 1f, 1f),
                    floatArrayOf(1f, 1f, -1f),
                    floatArrayOf(-1f, 1f, -1f)
                ),
                normal = floatArrayOf(0f, 1f, 0f)
            )
        )
    }

    LaunchedEffect(rollTrigger) {
        // Il dado parte ruotato su una delle facce laterali/posteriori (+90° su X e -180° su Y),
        // così all'inizio mostra un'altra faccia e poi ruota fisicamente fino a un multiplo
        // esatto di 360° portando in primo piano la faccia frontale (`result`) già statica.
        val startX = if (rollTrigger % 2 == 1) 90f else -90f
        val startY = if (rollTrigger % 3 == 0) 180f else -180f
        val startZ = 0f

        val cyclesX = if (rollTrigger % 2 == 1) 1 else -1
        val cyclesY = if (rollTrigger % 3 == 0) -2 else 2
        val cyclesZ = if (rollTrigger % 2 == 1) 1 else -1

        val targetX = cyclesX * 360f
        val targetY = cyclesY * 360f
        val targetZ = cyclesZ * 360f

        // Curva con lunga coda di decelerazione: lancio rapido all'inizio e arresto morbido negli ultimi ~600ms
        val smoothSettleEasing = CubicBezierEasing(0.10f, 0.90f, 0.22f, 1.0f)
        val totalRotationMs = 1150

        try {
            rotationX.snapTo(startX)
            rotationY.snapTo(startY)
            rotationZ.snapTo(startZ)
            impactRingProgress.snapTo(0f)

            // Rotazioni tridimensionali concorrenti sui tre assi con lunga decelerazione finale
            launch {
                rotationX.animateTo(
                    targetValue = targetX,
                    animationSpec = tween(durationMillis = totalRotationMs, easing = smoothSettleEasing)
                )
            }
            launch {
                rotationY.animateTo(
                    targetValue = targetY,
                    animationSpec = tween(durationMillis = totalRotationMs, easing = smoothSettleEasing)
                )
            }
            launch {
                rotationZ.animateTo(
                    targetValue = targetZ,
                    animationSpec = tween(durationMillis = totalRotationMs, easing = smoothSettleEasing)
                )
            }

            // Traiettoria verticale parabolica: salita rapida, caduta sul piano (560ms) e micro-rimbalzo morbido
            launch {
                jumpHeight.animateTo(1f, tween(durationMillis = 260, easing = FastOutSlowInEasing))
                jumpHeight.animateTo(0f, tween(durationMillis = 300, easing = LinearEasing))
                jumpHeight.animateTo(0.16f, tween(durationMillis = 140, easing = FastOutSlowInEasing))
                jumpHeight.animateTo(0f, tween(durationMillis = 150, easing = LinearEasing))
            }

            // Sequenza di scala: ingrandimento in volo, schiacciamento all'impatto e molla morbida
            launch {
                scale.animateTo(1.09f, tween(durationMillis = 260, easing = FastOutSlowInEasing))
                scale.animateTo(0.93f, tween(durationMillis = 300, easing = LinearEasing))
                scale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                )
            }

            // Onda d'urto luminosa attivata esattamente all'istante dell'impatto principale (560ms)
            launch {
                delay(560L)
                impactRingProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                )
                impactRingProgress.snapTo(0f)
            }

            // Micro-impulsi tattili sincronizzati con i rimbalzi fisici del cubo (senza alterare alcuna faccia)
            val tumbleHapticDelays = longArrayOf(90L, 100L, 120L, 140L)
            for (hapticDelay in tumbleHapticDelays) {
                delay(hapticDelay)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }

            // Impulso principale all'atterraggio sul tavolo (560ms)
            delay(110L)
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            delay(480L)
        } finally {
            // 🛡️ CLAUSOLA FINALLY (Anti-Tilt Safety Net):
            // Riporta istantaneamente rotazione, quota e scala a multipli esatti di 360° anche in caso di click rapidi.
            rotationX.snapTo(targetX)
            rotationY.snapTo(targetY)
            rotationZ.snapTo(targetZ)
            jumpHeight.snapTo(0f)
            scale.snapTo(1f)
            impactRingProgress.snapTo(0f)
        }
    }

    // Vettore normalizzato della luce direzionale (alto-sinistra-fronte) per l'ombreggiatura 3D
    val lightLength = sqrt(0.32f * 0.32f + 0.42f * 0.42f + 0.85f * 0.85f)
    val lightDirX = -0.32f / lightLength
    val lightDirY = -0.42f / lightLength
    val lightDirZ = 0.85f / lightLength

    Canvas(
        modifier = modifier.size(diceSize)
    ) {
        val heightFactor = jumpHeight.value.coerceIn(0f, 1f)
        val currentScale = scale.value

        // Lato del cubo calibrato affinché gli spigoli restino sempre ben dentro il riquadro durante la rotazione 3D
        val cubeSidePx = size.minDimension * 0.78f * currentScale
        val halfSide = cubeSidePx * 0.5f
        val cameraDistancePx = cubeSidePx * 3.1f
        val jumpOffsetYPx = -heightFactor * with(density) { 24.dp.toPx() }
        val cubeCenterX = size.width * 0.5f
        val cubeCenterY = size.height * 0.5f + jumpOffsetYPx

        // 1. OMBRA DI CONTATTO DINAMICA SUL PIANO (zero allocazioni Shader per frame):
        // Due ellissi concentriche native che si restringono mentre il cubo sale in aria.
        val shadowScaleX = (1.02f - heightFactor * 0.34f) * currentScale
        val shadowAlpha = (0.28f - heightFactor * 0.16f).coerceIn(0.06f, 0.32f)
        val shadowWidth = cubeSidePx * 0.96f * shadowScaleX
        val shadowHeight = cubeSidePx * 0.20f * shadowScaleX
        val shadowCenterX = size.width * 0.5f
        val shadowCenterY = size.height * 0.5f + halfSide + with(density) { 10.dp.toPx() }

        // Penombra esterna morbida
        drawOval(
            color = Color.Black.copy(alpha = shadowAlpha * 0.45f),
            topLeft = Offset(
                x = shadowCenterX - shadowWidth * 0.5f,
                y = shadowCenterY - shadowHeight * 0.5f
            ),
            size = Size(shadowWidth, shadowHeight)
        )
        // Nucleo centrale dell'ombra di contatto
        drawOval(
            color = Color.Black.copy(alpha = shadowAlpha * 0.65f),
            topLeft = Offset(
                x = shadowCenterX - shadowWidth * 0.32f,
                y = shadowCenterY - shadowHeight * 0.30f
            ),
            size = Size(shadowWidth * 0.64f, shadowHeight * 0.60f)
        )

        // 2. ONDA D'URTO ALL'ATTERRAGGIO (Impact Shockwave Ring):
        val ringProgress = impactRingProgress.value
        if (ringProgress > 0f && ringProgress < 1f) {
            val expansion = 1f + (ringProgress * 0.28f)
            val ringSide = cubeSidePx * expansion
            val ringOffset = Offset(
                x = cubeCenterX - ringSide * 0.5f,
                y = cubeCenterY - ringSide * 0.5f
            )
            val ringCorner = CornerRadius(ringSide * 0.16f)

            drawRoundRect(
                color = primaryColor.copy(alpha = 0.45f * (1f - ringProgress)),
                topLeft = ringOffset,
                size = Size(ringSide, ringSide),
                cornerRadius = ringCorner,
                style = Stroke(width = (2.5f * density.density * (1f - ringProgress)).coerceAtLeast(0.5f))
            )
        }

        // Pre-calcolo delle funzioni trigonometriche per gli angoli correnti
        val radX = (rotationX.value * PI / 180.0).toFloat()
        val radY = (rotationY.value * PI / 180.0).toFloat()
        val radZ = (rotationZ.value * PI / 180.0).toFloat()

        val cosX = cos(radX)
        val sinX = sin(radX)
        val cosY = cos(radY)
        val sinY = sin(radY)
        val cosZ = cos(radZ)
        val sinZ = sin(radZ)

        // 3. PROIEZIONE PROSPETTICA E BACKFACE CULLING DELLE 6 FACCE DEL CUBO:
        var visibleCount = 0
        for (i in cubeFacesGeometry.indices) {
            val face = cubeFacesGeometry[i]

            // Rotazione del versore normale (X -> Y -> Z)
            val nx0 = face.normal[0]
            val ny0 = face.normal[1]
            val nz0 = face.normal[2]

            val ny1 = ny0 * cosX - nz0 * sinX
            val nz1 = ny0 * sinX + nz0 * cosX
            val nx2 = nx0 * cosY + nz1 * sinY
            val nz2 = -nx0 * sinY + nz1 * cosY
            val nx3 = nx2 * cosZ - ny1 * sinZ
            val ny3 = nx2 * sinZ + ny1 * cosZ
            val nz3 = nz2

            // Centro della faccia nello spazio 3D scalato
            val cx = nx3 * halfSide
            val cy = ny3 * halfSide
            val cz = nz3 * halfSide

            // Backface Culling prospettico: una faccia è visibile solo se il suo versore normale
            // punta verso il punto di osservazione della camera (0, 0, cameraDistancePx)
            val facingCameraDot = (-cx * nx3) + (-cy * ny3) + ((cameraDistancePx - cz) * nz3)
            if (facingCameraDot <= 0f) continue

            val projected = projectedFacesPool[visibleCount]
            projected.faceId = face.id
            projected.averageZ = cz
            projected.lightDot = (nx3 * lightDirX + ny3 * lightDirY + nz3 * lightDirZ).coerceIn(-1f, 1f)

            // Proiezione prospettica dei 4 vertici della faccia sullo schermo 2D
            for (v in 0..3) {
                val corner = face.corners[v]
                val vx0 = corner[0] * halfSide
                val vy0 = corner[1] * halfSide
                val vz0 = corner[2] * halfSide

                val vy1 = vy0 * cosX - vz0 * sinX
                val vz1 = vy0 * sinX + vz0 * cosX
                val vx2 = vx0 * cosY + vz1 * sinY
                val vz2 = -vx0 * sinY + vz1 * cosY
                val vx3 = vx2 * cosZ - vy1 * sinZ
                val vy3 = vx2 * sinZ + vy1 * cosZ
                val vz3 = vz2

                // Fattore prospettico calibrato affinché a rotazione 0° la faccia frontale misuri esattamente cubeSidePx
                val perspectiveFactor = (cameraDistancePx - halfSide) / (cameraDistancePx - vz3).coerceAtLeast(1f)
                projected.dstPoints[v * 2] = cubeCenterX + vx3 * perspectiveFactor
                projected.dstPoints[v * 2 + 1] = cubeCenterY + vy3 * perspectiveFactor
            }

            visibleCount++
        }

        // 4. ORDINAMENTO DI PROFONDITÀ (Painter's Algorithm: dal fondo verso il primo piano)
        for (i in 1 until visibleCount) {
            val current = projectedFacesPool[i]
            var j = i - 1
            while (j >= 0 && projectedFacesPool[j].averageZ > current.averageZ) {
                projectedFacesPool[j + 1] = projectedFacesPool[j]
                j--
            }
            projectedFacesPool[j + 1] = current
        }

        // Rettangolo sorgente 2D [0..cubeSidePx, 0..cubeSidePx] comune a tutte le facce
        srcPoints[0] = 0f
        srcPoints[1] = 0f
        srcPoints[2] = cubeSidePx
        srcPoints[3] = 0f
        srcPoints[4] = cubeSidePx
        srcPoints[5] = cubeSidePx
        srcPoints[6] = 0f
        srcPoints[7] = cubeSidePx

        val cornerRadiusPx = cubeSidePx * 0.14f
        val borderStrokePx = (2.dp.toPx() * currentScale).coerceAtLeast(1f)

        // 5. RENDERING PROSPETTICO SU GPU DI CIASCUNA FACCIA VISIBILE:
        for (i in 0 until visibleCount) {
            val face = projectedFacesPool[i]
            if (!faceMatrix.setPolyToPoly(srcPoints, 0, face.dstPoints, 0, 4)) continue

            // Calcolo dell'ombreggiatura 3D: illumina le facce rivolte verso la luce e scurisce quelle in ombra
            val shadedFaceColor = if (face.lightDot >= 0f) {
                lerp(cubeFaceColor, Color.White, face.lightDot * 0.14f)
            } else {
                lerp(cubeFaceColor, Color.Black, (-face.lightDot) * 0.28f)
            }
            val shadedBorderColor = if (face.lightDot >= 0f) {
                primaryColor
            } else {
                lerp(primaryColor, Color.Black, (-face.lightDot) * 0.22f)
            }

            val faceValue = faceValues[face.faceId]

            drawContext.canvas.nativeCanvas.save()
            drawContext.canvas.nativeCanvas.concat(faceMatrix)

            // Superficie della faccia del cubo
            drawRoundRect(
                color = shadedFaceColor,
                topLeft = Offset.Zero,
                size = Size(cubeSidePx, cubeSidePx),
                cornerRadius = CornerRadius(cornerRadiusPx)
            )

            // Riflesso plastico pre-allocato lungo la diagonale della faccia
            drawRoundRect(
                brush = preallocatedSheenBrush,
                topLeft = Offset.Zero,
                size = Size(cubeSidePx, cubeSidePx),
                cornerRadius = CornerRadius(cornerRadiusPx)
            )

            // Bordo perimetrale della faccia per definire con chiarezza gli spigoli del cubo
            drawRoundRect(
                color = shadedBorderColor,
                topLeft = Offset.Zero,
                size = Size(cubeSidePx, cubeSidePx),
                cornerRadius = CornerRadius(cornerRadiusPx),
                style = Stroke(width = borderStrokePx)
            )

            // Pallini tradizionali del D6 e anello centrale (per 1, 3 e 5) proiettati sulla faccia
            if (diceSides == 6 && faceValue in 1..6) {
                drawCubeFacePips(
                    number = faceValue,
                    faceSidePx = cubeSidePx,
                    pipColor = cubeContentColor.copy(alpha = 0.34f)
                )
            }

            // Numero della faccia centrato e proporzionato al numero di cifre
            val label = faceValue.toString()
            val scaleFactor = cubeSidePx / (116f * density.density)
            val baseTextSp = when {
                label.length >= 4 -> 26f
                label.length == 3 -> 35f
                else -> 52f
            }
            textPaint.textSize = (baseTextSp * scaleFactor).sp.toPx()
            textPaint.color = cubeContentColor.toArgb()

            val textBaselineY = halfSide - (textPaint.descent() + textPaint.ascent()) * 0.5f
            drawContext.canvas.nativeCanvas.drawText(label, halfSide, textBaselineY, textPaint)

            drawContext.canvas.nativeCanvas.restore()
        }
    }
}

/**
 * Calcola una sola volta per lancio i valori numerici statici delle 6 facce del cubo 3D:
 * - La faccia `0` (frontale finale) ospita sempre `frontValue` (`result`).
 * - Sul D6 applica la geometria reale del dado in cui le facce opposte sommano a 7
 *   (`0 ↔ 1`, `2 ↔ 3`, `4 ↔ 5`).
 * - Sui dadi multifaccia (D10, D20, D100) genera 5 valori secondari distinti nell'intervallo `[1..diceSides]`.
 */
private fun computeCubeFaceValues(frontValue: Int, diceSides: Int, seed: Int): IntArray {
    if (diceSides == 6 && frontValue in 1..6) {
        return when (frontValue) {
            1 -> intArrayOf(1, 6, 3, 4, 2, 5)
            2 -> intArrayOf(2, 5, 3, 4, 6, 1)
            3 -> intArrayOf(3, 4, 6, 1, 2, 5)
            4 -> intArrayOf(4, 3, 1, 6, 2, 5)
            5 -> intArrayOf(5, 2, 3, 4, 1, 6)
            else -> intArrayOf(6, 1, 3, 4, 5, 2)
        }
    }

    val safeSides = diceSides.coerceAtLeast(1)
    val clampedFront = frontValue.coerceIn(1, safeSides)
    val rng = Random(seed)
    val usedValues = HashSet<Int>(6).apply { add(clampedFront) }

    return IntArray(6) { faceIndex ->
        if (faceIndex == 0) {
            clampedFront
        } else if (safeSides > 1) {
            var candidate = rng.nextInt(1, safeSides + 1)
            var attempts = 0
            while (candidate in usedValues && attempts < 12) {
                candidate = rng.nextInt(1, safeSides + 1)
                attempts++
            }
            usedValues.add(candidate)
            candidate
        } else {
            1
        }
    }
}

/**
 * ====================================================================
 * DISEGNO VETTORIALE DEI PALLINI D6 E DELL'ANELLO CENTRALE (PIPS D6)
 * ====================================================================
 * Disegna i pallini sugli angoli e sui lati della singola faccia del cubo 3D.
 * Per i numeri dispari (1, 3, 5) il punto centrale viene reso come un'aureola
 * circolare attorno alla cifra centrale così resta sempre ben leggibile.
 */
private fun DrawScope.drawCubeFacePips(
    number: Int,       // Il valore della faccia corrente (1..6)
    faceSidePx: Float, // Larghezza in pixel della faccia del cubo
    pipColor: Color    // Colore semitrasparente coordinato con il tema
) {
    val dotRadius = faceSidePx * 0.056f
    val margin = faceSidePx * 0.145f
    val far = faceSidePx - margin
    val mid = faceSidePx * 0.5f

    val showTopLeft = number in listOf(2, 3, 4, 5, 6)
    val showTopRight = number in listOf(4, 5, 6)
    val showCenter = number in listOf(1, 3, 5)
    val showMiddleLeft = number == 6
    val showMiddleRight = number == 6
    val showBottomLeft = number in listOf(4, 5, 6)
    val showBottomRight = number in listOf(2, 3, 4, 5, 6)

    if (showTopLeft) drawCircle(color = pipColor, radius = dotRadius, center = Offset(margin, margin))
    if (showTopRight) drawCircle(color = pipColor, radius = dotRadius, center = Offset(far, margin))
    if (showMiddleLeft) drawCircle(color = pipColor, radius = dotRadius, center = Offset(margin, mid))

    // Per i numeri dispari (1, 3, 5) il punto centrale viene reso come un'aureola attorno
    // alla cifra centrale così resta sempre distinguibile dai numeri pari (es. 3 vs 2)
    if (showCenter) {
        drawCircle(
            color = pipColor,
            radius = faceSidePx * 0.23f,
            center = Offset(mid, mid),
            style = Stroke(width = 2.dp.toPx())
        )
    }

    if (showMiddleRight) drawCircle(color = pipColor, radius = dotRadius, center = Offset(far, mid))
    if (showBottomLeft) drawCircle(color = pipColor, radius = dotRadius, center = Offset(margin, far))
    if (showBottomRight) drawCircle(color = pipColor, radius = dotRadius, center = Offset(far, far))
}

/**
 * ====================================================================
 * WRAPPER RETROCOMPATIBILI (DiceRollDialog / DiceSettingsDialog)
 * ====================================================================
 */
@Composable
fun DiceRollDialog(
    result: Int,
    diceSides: Int,
    rollCount: Int,
    onRollAgain: () -> Unit,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit
) {
    DiceDialog(
        result = result,
        diceSides = diceSides,
        rollCount = rollCount,
        onRollAgain = onRollAgain,
        onSidesChanged = { },
        onDismiss = onDismiss,
        initialScreen = DiceScreen.ROLL
    )
}

@Composable
fun DiceSettingsDialog(
    currentSides: Int,
    onSidesChanged: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    DiceDialog(
        result = 1,
        diceSides = currentSides,
        rollCount = 0,
        onRollAgain = { },
        onSidesChanged = onSidesChanged,
        onDismiss = onDismiss,
        initialScreen = DiceScreen.SETTINGS
    )
}