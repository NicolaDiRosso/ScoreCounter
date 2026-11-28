package com.n380.scorecounter.ui.screens.landscape

// ====================================================================
// 1. AREA IMPORTAZIONI E LIBRERIE
// ====================================================================
import android.view.WindowManager // Configurazione modalità softInput della finestra Dialog
import androidx.activity.compose.BackHandler // Intercetta il tasto Indietro di sistema per tornare al lancio
import androidx.compose.foundation.BorderStroke // Bordi sottili per Surface e pulsanti Material 3
import androidx.compose.foundation.clickable // Rende cliccabile direttamente l'arena del dado 3D
import androidx.compose.foundation.layout.* // Layout di base (Box, Row, Column, Spacer, Padding, IntrinsicSize)
import androidx.compose.foundation.rememberScrollState // Ricorda lo stato dello scorrimento su tablet
import androidx.compose.foundation.shape.RoundedCornerShape // Angoli arrotondati Material 3
import androidx.compose.foundation.text.KeyboardActions // Gestisce il tasto Done/Conferma dalla tastiera numerica
import androidx.compose.foundation.text.KeyboardOptions // Configura la tastiera numerica
import androidx.compose.foundation.verticalScroll // Scorrimento verticale sicuro
import androidx.compose.material.icons.Icons // Catalogo icone vettoriali Material Design
import androidx.compose.material.icons.automirrored.filled.ArrowBack // Freccia indietro adattiva RTL
import androidx.compose.material.icons.filled.Casino // Icona dado per intestazione e pulsante rilancia
import androidx.compose.material.icons.filled.Check // Icona spunta per conferma impostazioni
import androidx.compose.material.icons.filled.Clear // Icona pulizia rapida campo numerico
import androidx.compose.material.icons.filled.Close // Icona chiusura finestra dialogo
import androidx.compose.material.icons.filled.Tune // Icona regolazione formato dado
import androidx.compose.material3.* // Componenti Material 3 (Surface, Text, Button, OutlinedTextField)
import androidx.compose.runtime.* // Stato reattivo Compose (remember, mutableStateOf, mutableIntStateOf)
import androidx.compose.ui.Alignment // Allineamento elementi negli assi X e Y
import androidx.compose.ui.Modifier // Modificatori di dimensioni, spaziature, bordi e interazioni
import androidx.compose.ui.draw.clip // Ritaglio geometrico per effetti ripple cliccabili
import androidx.compose.ui.hapticfeedback.HapticFeedbackType // Tipi di feedback aptico (vibrazioni)
import androidx.compose.ui.platform.LocalConfiguration // Lettura dimensioni schermo per distinguere Smartphone e Tablet
import androidx.compose.ui.platform.LocalFocusManager // Chiusura tastiera alla conferma
import androidx.compose.ui.platform.LocalHapticFeedback // Accesso al motore di vibrazione del dispositivo
import androidx.compose.ui.platform.LocalView // Accesso alla View radice del Dialog per recuperare la Window
import androidx.compose.ui.res.stringResource // Lettura stringhe tradotte da strings.xml
import androidx.compose.ui.text.font.FontWeight // Pesi tipografici (Bold, Black)
import androidx.compose.ui.text.input.ImeAction // Azione IME della tastiera (Done)
import androidx.compose.ui.text.input.KeyboardType // Tipo tastiera numerica
import androidx.compose.ui.text.style.TextOverflow // Gestione sicura del testo su singola riga
import androidx.compose.ui.unit.Dp // Unità di misura indipendente dalla densità
import androidx.compose.ui.unit.dp // Costruttore valori Dp
import androidx.compose.ui.window.Dialog // Finestra modale sovrapposta
import androidx.compose.ui.window.DialogProperties // Proprietà avanzate per la finestra Dialog
import androidx.compose.ui.window.DialogWindowProvider // Accesso diretto alla Window di sistema del Dialog
import com.n380.scorecounter.R // Risorse XML del progetto
import com.n380.scorecounter.ui.components.AnimatedSelectableChip // Chip animato per i preset rapidi (D6, D10, D20, D100)
import com.n380.scorecounter.ui.components.AutoResizedText // Testo auto-adattivo per titoli lunghi
import com.n380.scorecounter.ui.components.DialogAnimatedContent // Transizione fluida GPU + snap tra schermate
import com.n380.scorecounter.ui.screens.DiceScreen // Enum degli stati interni (ROLL / SETTINGS)
import com.n380.scorecounter.ui.screens.MaterialYouDice3D // Dado 3D con fisica e pallini D6
import com.n380.scorecounter.ui.screens.stripDiceEmojis // Helper pulizia emoji dalle stringhe XML
import com.n380.scorecounter.ui.screens.toSentenceCase // Helper formattazione Sentence case ("Chiudi")

/**
 * ====================================================================
 * LAYOUT ORIZZONTALE (Landscape) PER IL DIALOGO DEL DADO
 * ====================================================================
 * 🧠 ARCHITETTURA A PROVA DI BOMBA PER TASTIERA SU SMARTPHONE LANDSCAPE:
 * 1. NESSUN CAMBIO DI ALBERO UI AL FOCUS:
 *    L'`OutlinedTextField` ("N° facce") rimane sempre nella stessa identica posizione
 *    della gerarchia Compose. Non viene mai spostato o ricreato quando l'utente lo tocca,
 *    impedendo la perdita di focus e il rimbalzo/chiusura istantanea della tastiera.
 * 2. FINESTRA STABILE (`SOFT_INPUT_ADJUST_PAN` + `DialogProperties` standard):
 *    Impostiamo `SOFT_INPUT_ADJUST_PAN` sulla `Window` del `Dialog` senza forzare
 *    `decorFitsSystemWindows = false`, evitando che `WindowManager` schiacci il dialogo
 *    e chiuda la tastiera per mancanza di altezza.
 * 3. POSIZIONAMENTO IN ALTO (`Alignment.TopCenter`) IN IMPOSTAZIONI SMARTPHONE:
 *    Su Smartphone Landscape, la vista `SETTINGS` è ancorata nella parte alta dello schermo
 *    con un layout compatto (~180dp totali: barra superiore con titolo + Annulla/Applica,
 *    e sotto le due schede affiancate Formato rapido / Inserimento manuale).
 *    In questo modo il campo numerico e i tasti di conferma restano sempre interamente
 *    sopra la tastiera quando l'utente digita.
 */
@Composable
internal fun DiceDialogLandscape(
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

    // Distinguiamo Tablet Landscape (es. 1280x800dp) da Smartphone Landscape (es. 915x412dp)
    val isTabletLandscape = configuration.screenWidthDp >= 840 && configuration.screenHeightDp >= 500

    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val view = LocalView.current

    var currentScreen by remember { mutableStateOf(initialScreen) }
    var pendingDiceSides by remember(diceSides) { mutableIntStateOf(diceSides) }
    var customDiceInput by remember { mutableStateOf("") }

    // 🧠 CONFIGURAZIONE WINDOW DEL DIALOG:
    // Recupera la Window sottostante (sia che LocalView sia DialogLayout sia il suo parent)
    // e imposta `SOFT_INPUT_ADJUST_PAN` affinché la tastiera salga sempre senza schiacciare il Dialog.
    SideEffect {
        val dialogWindow = (view as? DialogWindowProvider)?.window
            ?: (view.parent as? DialogWindowProvider)?.window
        dialogWindow?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN)
    }

    // Se ci troviamo nelle impostazioni aperte dal lancio del dado, il tasto Indietro torna al lancio
    BackHandler(enabled = currentScreen == DiceScreen.SETTINGS && initialScreen == DiceScreen.ROLL) {
        focusManager.clearFocus()
        currentScreen = DiceScreen.ROLL
    }

    // Applica il nuovo numero di facce (manuale se valido, altrimenti preset selezionato)
    val applySettings: () -> Unit = {
        val manualSides = customDiceInput.toIntOrNull()
        val finalSides = if (manualSides != null && manualSides > 0) {
            manualSides.coerceAtMost(9999)
        } else {
            pendingDiceSides
        }
        focusManager.clearFocus()
        onSidesChanged(finalSides)
        if (initialScreen == DiceScreen.SETTINGS) {
            onDismiss()
        } else {
            currentScreen = DiceScreen.ROLL
        }
    }

    // Ripristina i valori iniziali e chiude la vista impostazioni
    val cancelSettings: () -> Unit = {
        focusManager.clearFocus()
        pendingDiceSides = diceSides
        customDiceInput = ""
        if (initialScreen == DiceScreen.SETTINGS) {
            onDismiss()
        } else {
            currentScreen = DiceScreen.ROLL
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        // Usiamo `decorFitsSystemWindows = true` (default) per lasciare gestire a Android
        // la finestra del Dialog senza conflitti di ridimensionamento con la tastiera.
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false
        )
    ) {
        // Su Smartphone Landscape, quando siamo nelle impostazioni (`SETTINGS`), ancoriamo il modale
        // in alto (`Alignment.TopCenter`) così il campo di testo resta sempre sopra la tastiera.
        val alignTopForSmartphoneSettings = !isTabletLandscape && currentScreen == DiceScreen.SETTINGS

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (alignTopForSmartphoneSettings) {
                        Modifier.padding(top = 6.dp, bottom = 6.dp)
                    } else {
                        Modifier.wrapContentHeight()
                    }
                ),
            contentAlignment = if (alignTopForSmartphoneSettings) Alignment.TopCenter else Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .then(
                        if (isTabletLandscape) {
                            Modifier.widthIn(max = 560.dp).fillMaxWidth(0.62f)
                        } else {
                            Modifier.widthIn(max = 780.dp).fillMaxWidth(0.92f)
                        }
                    )
                    .wrapContentHeight()
                    .heightIn(max = screenHeight * 0.94f),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.background,
                shadowElevation = 12.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            ) {
                // Transizione fluida GPU + snap tra vista Lancio e vista Impostazioni
                DialogAnimatedContent(
                    targetState = currentScreen,
                    isForward = { _, target -> target == DiceScreen.SETTINGS },
                    label = "DiceLandscapeAnimation"
                ) { screen ->
                    when (screen) {
                        // ============================================================
                        // VISTA 1: LANCIO DEL DADO (Tablet & Smartphone Landscape)
                        // ============================================================
                        DiceScreen.ROLL -> {
                            val outerPadding = if (isTabletLandscape) 22.dp else 18.dp
                            val sectionSpacing = if (isTabletLandscape) 18.dp else 12.dp
                            val arenaVerticalPadding = if (isTabletLandscape) 28.dp else 18.dp
                            val diceSize = if (isTabletLandscape) 156.dp else 136.dp
                            val buttonHeight = if (isTabletLandscape) 52.dp else 48.dp

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(outerPadding),
                                verticalArrangement = Arrangement.spacedBy(sectionSpacing),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // 1. Intestazione unica: Icona Dado + Titolo + Pillola D20 in alto a destra
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Casino,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(if (isTabletLandscape) 32.dp else 28.dp)
                                    )
                                    AutoResizedText(
                                        text = stringResource(R.string.titolo_lancio_dado),
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Black,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )

                                    Surface(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                            pendingDiceSides = diceSides
                                            customDiceInput = ""
                                            currentScreen = DiceScreen.SETTINGS
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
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

                                // 2. Arena centrale del dado 3D (cliccabile direttamente per rilanciare)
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
                                            .padding(vertical = arenaVerticalPadding, horizontal = 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        MaterialYouDice3D(
                                            result = result,
                                            diceSides = diceSides,
                                            rollCount = rollCount,
                                            diceSize = diceSize
                                        )
                                    }
                                }

                                // 3. Pulsanti d'azione inferiori ("Chiudi" e "Rilancia")
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedButton(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(buttonHeight),
                                        shape = RoundedCornerShape(18.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onDismiss()
                                        }
                                    ) {
                                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.btn_chiudi).toSentenceCase(),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Button(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(buttonHeight),
                                        shape = RoundedCornerShape(18.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onRollAgain()
                                        }
                                    ) {
                                        Icon(Icons.Filled.Casino, contentDescription = null, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.btn_rilancia),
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

                        // ============================================================
                        // VISTA 2: IMPOSTAZIONI DADO (Tablet & Smartphone Landscape)
                        // ============================================================
                        DiceScreen.SETTINGS -> {
                            if (isTabletLandscape) {
                                // --------------------------------------------------------
                                // TABLET LANDSCAPE: Layout ampio con 2 schede impilate
                                // --------------------------------------------------------
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(22.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Tune,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(30.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            AutoResizedText(
                                                text = stringResource(R.string.titolo_impostazioni_dado).stripDiceEmojis(),
                                                style = MaterialTheme.typography.headlineSmall,
                                                fontWeight = FontWeight.Black,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = stringResource(R.string.desc_impostazioni_dado),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        DiceQuickPresetsCard(
                                            pendingDiceSides = pendingDiceSides,
                                            customDiceInput = customDiceInput,
                                            chipHeight = 46.dp,
                                            cardPadding = 14.dp,
                                            onSelectSides = { sides ->
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                pendingDiceSides = sides
                                                customDiceInput = ""
                                            }
                                        )
                                        DiceManualInputCard(
                                            customDiceInput = customDiceInput,
                                            cardPadding = 14.dp,
                                            onInputChanged = { customDiceInput = it },
                                            onDone = {
                                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                                applySettings()
                                            }
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        OutlinedButton(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(52.dp),
                                            shape = RoundedCornerShape(18.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                                cancelSettings()
                                            }
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(20.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = stringResource(R.string.btn_annulla).toSentenceCase(),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Button(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(52.dp),
                                            shape = RoundedCornerShape(18.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            ),
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                                applySettings()
                                            }
                                        ) {
                                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = stringResource(R.string.btn_applica).toSentenceCase(),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            } else {
                                // --------------------------------------------------------
                                // SMARTPHONE LANDSCAPE: Layout compatto ancorato in alto
                                // --------------------------------------------------------
                                // Mettendo Titolo a sinistra e Annulla/Applica a destra nella
                                // stessa barra superiore risparmiamo ~55dp di altezza verticale:
                                // così l'intero dialogo sta nella parte alta dello schermo e
                                // quando si apre la tastiera l'input resta completamente visibile!
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // 1. Barra superiore unica: Icona + Titolo a sinistra | Annulla + Applica a destra
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Tune,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        AutoResizedText(
                                            text = stringResource(R.string.titolo_impostazioni_dado).stripDiceEmojis(),
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Black,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.weight(1f)
                                        )

                                        OutlinedButton(
                                            modifier = Modifier.height(40.dp),
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                                cancelSettings()
                                            }
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = stringResource(R.string.btn_annulla).toSentenceCase(),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }

                                        Button(
                                            modifier = Modifier.height(40.dp),
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            ),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                                applySettings()
                                            }
                                        ) {
                                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = stringResource(R.string.btn_applica).toSentenceCase(),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }

                                    // 2. Due schede affiancate con altezza identica (`IntrinsicSize.Max`):
                                    // A sinistra i 4 preset rapidi (D6, D10, D20, D100),
                                    // a destra il campo libero "N° facce" sempre stabile (mai rimontato al focus!).
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Max),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        DiceQuickPresetsCard(
                                            pendingDiceSides = pendingDiceSides,
                                            customDiceInput = customDiceInput,
                                            chipHeight = 36.dp,
                                            cardPadding = 10.dp,
                                            modifier = Modifier
                                                .weight(1.05f)
                                                .fillMaxHeight(),
                                            onSelectSides = { sides ->
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                focusManager.clearFocus()
                                                pendingDiceSides = sides
                                                customDiceInput = ""
                                            }
                                        )
                                        DiceManualInputCard(
                                            customDiceInput = customDiceInput,
                                            cardPadding = 10.dp,
                                            modifier = Modifier
                                                .weight(0.95f)
                                                .fillMaxHeight(),
                                            onInputChanged = { customDiceInput = it },
                                            onDone = {
                                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                                applySettings()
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

/**
 * ====================================================================
 * SCHEDA FORMATI RAPIDI (D6, D10, D20, D100)
 * ====================================================================
 */
@Composable
private fun DiceQuickPresetsCard(
    pendingDiceSides: Int,
    customDiceInput: String,
    chipHeight: Dp,
    cardPadding: Dp,
    modifier: Modifier = Modifier,
    onSelectSides: (Int) -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(cardPadding),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(R.string.label_scegli_formato_dado),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )

            val diceOptions = listOf(6, 10, 20, 100)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                diceOptions.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowItems.forEach { sides ->
                            val isSelected = pendingDiceSides == sides && customDiceInput.isEmpty()
                            AnimatedSelectableChip(
                                text = stringResource(R.string.label_dado, sides),
                                isSelected = isSelected,
                                onClick = { onSelectSides(sides) },
                                height = chipHeight,
                                modifier = Modifier.weight(1f)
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
 * SCHEDA INSERIMENTO MANUALE PERSONALIZZATO (N° facce)
 * ====================================================================
 */
@Composable
private fun DiceManualInputCard(
    customDiceInput: String,
    cardPadding: Dp,
    modifier: Modifier = Modifier,
    onInputChanged: (String) -> Unit,
    onDone: () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(cardPadding),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(R.string.label_inserimento_manuale),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                OutlinedTextField(
                    value = customDiceInput,
                    onValueChange = { input ->
                        if (input.length <= 4 && input.all { char -> char.isDigit() }) {
                            onInputChanged(input)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(stringResource(R.string.hint_es_facce_dado), maxLines = 1) },
                    label = { Text(stringResource(R.string.hint_n_facce), maxLines = 1) },
                    trailingIcon = {
                        if (customDiceInput.isNotEmpty()) {
                            IconButton(onClick = { onInputChanged("") }) {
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
                    keyboardActions = KeyboardActions(onDone = { onDone() }),
                    singleLine = true
                )
            }
        }
    }
}