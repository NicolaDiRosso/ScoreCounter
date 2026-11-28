package com.n380.scorecounter.ui.screens

// ====================================================================
// 1. AREA IMPORTAZIONI E LIBRERIE
// ====================================================================
import android.content.res.Configuration // Import per rilevare l'orientamento hardware (Portrait o Landscape)
import androidx.activity.compose.BackHandler // Intercetta il tasto Indietro di sistema per gestire la navigazione interna
import androidx.compose.animation.core.Animatable // Gestore nativo per variabili numeriche animate ad alte prestazioni (60/120 FPS)
import androidx.compose.animation.core.FastOutSlowInEasing // Curva di accelerazione/decelerazione fluida per le animazioni
import androidx.compose.animation.core.LinearEasing // Curva a velocità costante per l'impatto del dado
import androidx.compose.animation.core.Spring // Costanti fisiche per le animazioni a molla di Jetpack Compose
import androidx.compose.animation.core.spring // Funzione per creare un'animazione con comportamento elastico (Spring)
import androidx.compose.animation.core.tween // Funzione per configurare la durata in millisecondi delle transizioni
import androidx.compose.foundation.BorderStroke // Strumento per tracciare bordi sottili attorno a Surface e pulsanti
import androidx.compose.foundation.background // Modificatore per applicare colori di sfondo (es. pallini del D6)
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
import androidx.compose.ui.graphics.Color // Rappresentazione dei colori nei formati RGB o ARGB
import androidx.compose.ui.graphics.graphicsLayer // Layer grafico GPU per rotazioni 3D, scala, opacità e cameraDistance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType // Tipi di vibrazioni tattili del sistema operativo
import androidx.compose.ui.platform.LocalConfiguration // Fornisce informazioni sulla configurazione corrente dello schermo
import androidx.compose.ui.platform.LocalFocusManager // Permette di chiudere la tastiera virtuale alla conferma
import androidx.compose.ui.platform.LocalHapticFeedback // Accede al motore di vibrazione aptica del dispositivo
import androidx.compose.ui.res.stringResource // Permette di leggere le stringhe tradotte dai file XML delle risorse
import androidx.compose.ui.text.font.FontWeight // Definizione del peso del testo (Bold, Black)
import androidx.compose.ui.text.input.ImeAction // Azione principale della tastiera (Done / Conferma)
import androidx.compose.ui.text.input.KeyboardType // Tipo di tastiera (Number per sole cifre)
import androidx.compose.ui.text.style.TextAlign // Allineamento orizzontale del testo (Center, Start, End)
import androidx.compose.ui.unit.Dp // Unità di misura indipendente dalla densità dei pixel
import androidx.compose.ui.unit.dp // Costruttore per valori Dp
import androidx.compose.ui.unit.sp // Unità di misura scalabile per la tipografia
import androidx.compose.ui.window.Dialog // Componente per creare finestre sovrapposte (Dialoghi modali)
import androidx.compose.ui.window.DialogProperties // Proprietà avanzate per configurare il comportamento del Dialog
import com.n380.scorecounter.R // Riferimento generato agli ID delle risorse XML del progetto
import com.n380.scorecounter.ui.components.AnimatedSelectableChip // Chip animato riutilizzabile per i preset rapidi
import com.n380.scorecounter.ui.components.AutoResizedText // Componente custom che ridimensiona il testo su una riga
import com.n380.scorecounter.ui.components.DialogAnimatedContent // Transizione fluida GPU + snap per finestre Dialog
import com.n380.scorecounter.ui.screens.landscape.DiceDialogLandscape // Layout orizzontale dedicato (Smartphone + Tablet)
import kotlinx.coroutines.delay // Funzione di sospensione non bloccante per l'effetto Slot Machine
import kotlinx.coroutines.launch // Avvia animazioni 3D concorrenti in parallelo
import java.util.Locale // Gestione formattazione maiuscole/minuscole rispettando la lingua corrente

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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 28.dp, horizontal = 16.dp),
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
 * ====================================================================
 * COMPONENTE DADO FISICO MATERIAL YOU 3D (Tumbling Animation & Pips)
 * ====================================================================
 * 🧠 SPIEGAZIONE TEORICA E TECNICA DETTAGLIATA:
 * Questo componente ricrea la fisica tridimensionale di un dado reale:
 * 1. `graphicsLayer`: Applica trasformazioni 3D sull'asse Z (rotazione) e sull'asse X (ribaltamento),
 *    con prospettiva di profondità `cameraDistance`.
 * 2. `Animatable`: Gestisce accelerazione e rimbalzo con la curva elastica `spring()`.
 * 3. Effetto "Slot Machine": Durante i ~600ms di ruzzolamento, una Coroutine fa scorrere numeri casuali
 *    ogni 50ms accompagnati da micro-vibrazioni tattili (`Haptic Ticks`).
 * 4. 🛡️ SISTEMA ANTI-INCLINAZIONE (Anti-Tilt Safety Net):
 *    I target di rotazione sono multipli interi esatti di 360° (`rollCount * 720f` e `rollCount * 360f`).
 *    Nel blocco `finally`, anche in caso di click frenetici su "Rilancia", gli angoli vengono forzati
 *    a riallinearsi perfettamente piatti rispetto allo schermo (`angle % 360 == 0`).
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

    // 🧠 ANIMATABLE COMPOSE: Tre contenitori per variabili animate ad alte prestazioni (60/120 FPS)
    val rotationZ = remember { Animatable(0f) } // Rotazione oraria/antioraria sul piano 2D dello schermo
    val rotationX = remember { Animatable(0f) } // Ribaltamento 3D in avanti/indietro lungo l'asse X
    val scale = remember { Animatable(1f) }     // Schiacciamento e rimbalzo all'impatto sul tavolo

    // Numero temporaneo visualizzato durante il ruzzolamento
    var displayedNumber by remember { mutableIntStateOf(result) }

    LaunchedEffect(rollCount) {
        if (rollCount > 0) {
            try {
                val targetZ = rollCount * 720f // 2 rotazioni complete a 360° sull'asse Z
                val targetX = rollCount * 360f // 1 ribaltamento completo a 360° sull'asse X

                launch {
                    rotationZ.animateTo(
                        targetValue = targetZ,
                        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    rotationX.animateTo(
                        targetValue = targetX,
                        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    // Sequenza di schiacciamento e rimbalzo elastico all'impatto (Impact Bounce)
                    scale.animateTo(1.16f, tween(180, easing = FastOutSlowInEasing))
                    scale.animateTo(0.88f, tween(150, easing = LinearEasing))
                    scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
                }

                // Ciclo di Flicker rapido dei numeri casuali ("Effetto Slot Machine")
                val startTime = System.currentTimeMillis()
                val duration = 600L
                while (System.currentTimeMillis() - startTime < duration) {
                    displayedNumber = (1..diceSides).random()
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    delay(50L)
                }

                // Assestamento finale sul valore reale con vibrazione di impatto
                displayedNumber = result
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            } finally {
                // 🛡️ CLAUSOLA FINALLY (Anti-Tilt Safety Net):
                // Riporta istantaneamente rotazione e scala a multipli esatti di 360° anche in caso di click rapidi.
                rotationZ.snapTo(rollCount * 720f)
                rotationX.snapTo(rollCount * 360f)
                scale.snapTo(1f)
                displayedNumber = result
            }
        } else {
            displayedNumber = result
        }
    }

    // 🎨 FACCIA DEL DADO IN STILE MATERIAL YOU 3D (Squircle con Elevation e Bordo)
    Surface(
        modifier = modifier
            .size(diceSize)
            .graphicsLayer {
                this.rotationZ = rotationZ.value
                this.rotationX = rotationX.value
                this.scaleX = scale.value
                this.scaleY = scale.value
                this.cameraDistance = 14f * density
            },
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary),
        shadowElevation = 8.dp,
        tonalElevation = 6.dp
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        ) {
            // Pallini tradizionali sulla faccia per il dado classico a 6 facce (D6)
            if (diceSides == 6 && displayedNumber in 1..6) {
                DicePipsOverlay(
                    number = displayedNumber,
                    diceSize = diceSize,
                    pipColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.25f)
                )
            }

            // Numero principale proporzionato alla dimensione del dado e con cifre tabulari (`tnum`)
            val digitCount = "$displayedNumber".length
            val scaleFactor = diceSize.value / 140f
            val targetFontSize = when {
                digitCount >= 4 -> (28f * scaleFactor).sp
                digitCount == 3 -> (38f * scaleFactor).sp
                else -> (58f * scaleFactor).sp
            }

            Text(
                text = "$displayedNumber",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = targetFontSize,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * ====================================================================
 * COMPONENTE PER I PALLINI TRADIZIONALI DEL DADO (PIPS D6)
 * ====================================================================
 */
@Composable
private fun DicePipsOverlay(
    number: Int,     // Il valore del numero corrente (1..6)
    diceSize: Dp,    // Dimensione del dado per scalare proporzionalmente pallini e margini
    pipColor: Color  // Il colore da applicare ai pallini
) {
    Box(modifier = Modifier.fillMaxSize()) {
        val dotSize = diceSize * 0.105f
        val margin = diceSize * 0.088f

        val showTopLeft = number in listOf(2, 3, 4, 5, 6)
        val showTopRight = number in listOf(4, 5, 6)
        val showCenter = number in listOf(1, 3, 5)
        val showMiddleLeft = number == 6
        val showMiddleRight = number == 6
        val showBottomLeft = number in listOf(4, 5, 6)
        val showBottomRight = number in listOf(2, 3, 4, 5, 6)

        if (showTopLeft) Box(modifier = Modifier.align(Alignment.TopStart).padding(margin).size(dotSize).clip(RoundedCornerShape(50)).background(pipColor))
        if (showTopRight) Box(modifier = Modifier.align(Alignment.TopEnd).padding(margin).size(dotSize).clip(RoundedCornerShape(50)).background(pipColor))
        if (showMiddleLeft) Box(modifier = Modifier.align(Alignment.CenterStart).padding(margin).size(dotSize).clip(RoundedCornerShape(50)).background(pipColor))
        if (showCenter) Box(modifier = Modifier.align(Alignment.Center).size(dotSize).clip(RoundedCornerShape(50)).background(pipColor))
        if (showMiddleRight) Box(modifier = Modifier.align(Alignment.CenterEnd).padding(margin).size(dotSize).clip(RoundedCornerShape(50)).background(pipColor))
        if (showBottomLeft) Box(modifier = Modifier.align(Alignment.BottomStart).padding(margin).size(dotSize).clip(RoundedCornerShape(50)).background(pipColor))
        if (showBottomRight) Box(modifier = Modifier.align(Alignment.BottomEnd).padding(margin).size(dotSize).clip(RoundedCornerShape(50)).background(pipColor))
    }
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