package com.n380.scorecounter.ui.common

import android.content.res.Configuration
import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border // <-- IMPORTANTE: Serve per disegnare il bordo del cerchio selezionato
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas // PERMETTE DI DISEGNARE TESTI NEL CANVAS
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.n380.scorecounter.R // 🌍 I18N: Import fondamentale per accedere agli ID del dizionario
import com.n380.scorecounter.model.PlayerRecord
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

// ====================================================================
// SAVER PERSISTENTI PER ROTAZIONE SCHERMO (Configuration Change)
// ====================================================================
// Salva in modo sicuro i Set dentro il Bundle di Android così che, ruotando
// fisicamente il dispositivo da Portrait a Landscape (e viceversa),
// non vadano persi né i giocatori nascosti né i quarti selezionati.
private val stringSetStateSaver = listSaver<MutableState<Set<String>>, String>(
    save = { it.value.toList() },
    restore = { mutableStateOf(it.toSet()) }
)

private val intSetStateSaver = listSaver<MutableState<Set<Int>>, Int>(
    save = { it.value.toList() },
    restore = { mutableStateOf(it.toSet()) }
)

/**
 * ====================================================================
 * CONTROLLER DI PERSISTENZA FULLSCREEN (Survives Activity Recreation)
 * ====================================================================
 * Quando l'utente ruota fisicamente il telefono da Portrait a Landscape (o viceversa),
 * Android distrugge e ricrea l'Activity e le schermate che usano rami separati
 * (`if (isLandscape) ... else ...`) cambiano posizione nella gerarchia Compose.
 *
 * Questo controller mantiene viva la sessione del grafico espanso (inclusi quarti attivi,
 * giocatori nascosti e flag `hasPlayedEntrance`) durante il cambio di configurazione,
 * chiudendola solo quando l'utente preme "X" o usa la gesture Indietro.
 */
private object ScoreChartFullscreenController {
    var activePlayerSignature by mutableStateOf<List<String>?>(null)
    var hasPlayedEntrance by mutableStateOf(false)
    var hiddenPlayers by mutableStateOf<Set<String>>(emptySet())
    var selectedQuarters by mutableStateOf<Set<Int>>(emptySet())

    fun open(playerSignature: List<String>) {
        activePlayerSignature = playerSignature
        hasPlayedEntrance = false
        hiddenPlayers = emptySet()
        selectedQuarters = emptySet()
    }

    fun isMatchingActive(playerSignature: List<String>): Boolean {
        return activePlayerSignature != null && activePlayerSignature == playerSignature
    }

    fun close() {
        activePlayerSignature = null
        hasPlayedEntrance = false
        hiddenPlayers = emptySet()
        selectedQuarters = emptySet()
    }
}

// ====================================================================
// IL MOTORE DEL GRAFICO A LINEE (ScoreChart / Game Stats)
// ====================================================================

/**
 * ---> LEZIONE: PARAMETRI OPZIONALI <---
 * Abbiamo aggiunto 'isDetailed: Boolean = false'.
 * Il "= false" significa che è un parametro opzionale. Se non lo scrivi quando chiami
 * la funzione (come fai nella card piccola), lui assume che sia falso.
 * Se invece scrivi 'isDetailed = true' (come faremo nel grafico gigante), attiverà gli assi!
 */
/**
 * COMPONENTE DIDATTICO: ScoreChart (GRAFICO DEI PUNTEGGI)
 * Disegna il grafico cartesiano dei punteggi usando la geometria vettoriale (Canvas).
 *
 * @param players Lista dei giocatori con i loro storici punti.
 * @param modifier Modificatore per gestire dimensioni e padding esterni.
 * @param isDetailed Se VERO, il grafico disegna la griglia di sfondo, l'Asse Y (Punteggi) e l'Asse X (Cronologia).
 * @param durationSeconds Durata totale della partita in secondi per etichettare l'asse temporale.
 * @param showTimeZoom Se VERO (e `isDetailed == true`), mostra le pillole di zoom sui 4 quarti.
 * @param showExpandButton Se VERO, mostra in alto a destra il pulsante Primary per espandere il grafico in Landscape a tutto schermo.
 */
/**
 * FUNZIONE: ScoreChart
 * SCOPO: Rendering grafico dell'andamento dei punteggi nel tempo.
 * LOGICA: Utilizza un sistema di coordinate cartesiane dove l'asse X rappresenta il tempo
 * e l'asse Y il punteggio. Il sistema calcola dinamicamente i rapporti di scala
 * per far rientrare i dati all'interno della dimensione del Canvas.
 */

// ====================================================================
// 📊 COMPONENTE: GRAFICO INTERATTIVO (ScoreChart)
// ====================================================================
// Questa è una funzione "Composable", ovvero disegna UI.
// Riceve la lista dei giocatori, la grandezza (isDetailed), la durata e l'opzione di espansione a tutto schermo.
@Composable
fun ScoreChart(
    players: List<PlayerRecord>,
    modifier: Modifier = Modifier,
    isDetailed: Boolean = false, // 🧠 L'INTERRUTTORE: Se è false, disegna in piccolo. Se è true, in grande.
    durationSeconds: Long = 0L,
    showTimeZoom: Boolean = true, // 🧠 CONTROLLO VISIBILITÀ SELETTORE: Se false, nasconde le pillole dello zoom
    showExpandButton: Boolean = true // 🔍 CONTROLLO ESPANSIONE FULLSCREEN: Mostra il pulsante Primary in alto a destra
) {
    val haptic = LocalHapticFeedback.current

    // PROTEZIONE ANTI-CRASH: Se non ci sono giocatori o turni validi, non disegnare nulla.
    if (players.isEmpty()) return
    val validPlayers = players.filter { (it.scoreHistory ?: emptyList()).isNotEmpty() }
    if (validPlayers.isEmpty()) return

    // Firma stabile della partita basata sui nomi dei giocatori: sopravvive anche se il timer
    // o i punteggi si aggiornano in tempo reale mentre il telefono viene ruotato.
    val playerSignature = remember(validPlayers) { validPlayers.map { it.name } }

    // Stato reattivo letto direttamente dal controller singleton: non viene azzerato né quando
    // cambia ramo di layout (if isLandscape ... else ...) né quando l'Activity viene ricreata.
    val isFullscreenExpanded = ScoreChartFullscreenController.isMatchingActive(playerSignature)

    // Rendering principale del grafico (compatto o dettagliato) con pulsante Primary in alto a destra
    ScoreChartContent(
        players = players,
        modifier = modifier,
        isDetailed = isDetailed,
        durationSeconds = durationSeconds,
        showTimeZoom = showTimeZoom,
        useSharedFullscreenState = false,
        topRightAction = if (showExpandButton) {
            {
                ChartCornerActionButton(
                    icon = Icons.Filled.OpenInFull,
                    contentDescription = null,
                    isCompact = !isDetailed,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        ScoreChartFullscreenController.open(playerSignature)
                    }
                )
            }
        } else null
    )

    // Dialogo a tutto schermo forzato in modalità Landscape: resta aperto durante qualsiasi rotazione
    // fisica del dispositivo e si chiude esclusivamente premendo "X" o con la gesture Indietro.
    if (isFullscreenExpanded) {
        ScoreChartFullscreenLandscapeDialog(
            players = players,
            durationSeconds = durationSeconds,
            onDismiss = {
                ScoreChartFullscreenController.close()
            }
        )
    }
}

/**
 * 🎨 PULSANTE D'AZIONE PRIMARIO IN ALTO A DESTRA (ChartCornerActionButton)
 * Proporzionato otticamente alla barra dei quarti adiacente (principio Figure-Ground):
 * - Nella vista dettagliata misura `36.dp` con `RoundedCornerShape(12.dp)`, identici all'altezza
 *   e alla raggiatura interna delle pillole attive ("Tutta", "1° Q", ecc.) del selettore quarti.
 * - Nella vista compatta (`isCompact = true`) misura `30.dp` con `RoundedCornerShape(10.dp)`.
 * - Colore pieno `MaterialTheme.colorScheme.primary` con icona `onPrimary` ed elevazione.
 */
@Composable
private fun ChartCornerActionButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false
) {
    val buttonSize = if (isCompact) 30.dp else 36.dp
    val iconSize = if (isCompact) 16.dp else 18.dp
    val cornerRadius = if (isCompact) 10.dp else 12.dp

    Surface(
        onClick = onClick,
        modifier = modifier.size(buttonSize),
        shape = RoundedCornerShape(cornerRadius),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shadowElevation = 2.dp
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * Interpolazione lineare pura tra due valori Float (usata per calcolare scala e rotazione fluida).
 */
private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float {
    return start + (stop - start) * fraction
}

/**
 * ====================================================================
 * DIALOGO FULLSCREEN FORZATO IN LANDSCAPE CON ANIMAZIONE DI ROTAZIONE
 * ====================================================================
 * Mostra il grafico dettagliato a tutto schermo sempre in orientamento orizzontale (Landscape),
 * indipendentemente dall'orientamento corrente del telefono, e sopravvive alle rotazioni fisiche:
 * - 🧠 ANIMAZIONE FISICA FLUIDA (`transitionProgress` 0f -> 1f):
 *   • Su telefono in Portrait: la card del grafico parte dritta (`0°`) a scala ridotta (`0.72f`)
 *     e ruota fluidamente di `90°` espandendosi fino a riempire l'intero schermo in Landscape.
 *   • Su telefono già in Landscape: esegue un'espansione elastica con micro-assestamento angolare.
 * - 🔄 ROTAZIONE INVISIBILE TRA PORTRAIT E LANDSCAPE:
 *   • Se l'utente apre il grafico in Portrait e poi ruota fisicamente il telefono in Landscape
 *     (o viceversa), `ScoreChartFullscreenController.hasPlayedEntrance` risulta già `true`:
 *     il dialogo resta aperto a scala `1.0f` e il grafico rimane sempre orizzontale agli occhi
 *     dell'utente, preservando quarti selezionati e giocatori filtrati.
 *   • In chiusura (sia da pulsante "X" sia da gesture Indietro): riavvolge l'animazione
 *     prima di smontare il dialogo, evitando qualsiasi stacco brusco.
 */
@Composable
private fun ScoreChartFullscreenLandscapeDialog(
    players: List<PlayerRecord>,
    durationSeconds: Long,
    onDismiss: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val isDevicePortrait = configuration.orientation == Configuration.ORIENTATION_PORTRAIT
    val textChiudi = stringResource(R.string.btn_chiudi)
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    // Se l'ingresso è già avvenuto prima della rotazione del telefono, parte già aperto a 1f
    val alreadyEntered = ScoreChartFullscreenController.hasPlayedEntrance
    val transitionProgress = remember { Animatable(if (alreadyEntered) 1f else 0f) }
    var isClosing by remember { mutableStateOf(false) }

    // Avvia l'animazione fluida di rotazione ed espansione solo alla prima apertura
    LaunchedEffect(Unit) {
        if (!ScoreChartFullscreenController.hasPlayedEntrance) {
            transitionProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.84f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            ScoreChartFullscreenController.hasPlayedEntrance = true
        }
    }

    // Funzione unificata di chiusura animata (usata sia dalla "X" sia dal tasto/gesture Indietro)
    val triggerAnimatedDismiss: () -> Unit = {
        if (!isClosing) {
            isClosing = true
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            coroutineScope.launch {
                transitionProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = 300,
                        easing = FastOutSlowInEasing
                    )
                )
                onDismiss()
            }
        }
    }

    Dialog(
        onDismissRequest = triggerAnimatedDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        // Intercetta la gesture / tasto Indietro di sistema per eseguire l'animazione inversa
        BackHandler(enabled = true) {
            triggerAnimatedDismiss()
        }

        val progress = transitionProgress.value
        val backdropAlpha = (0.76f * progress).coerceIn(0f, 0.76f)
        val cardAlpha = (progress / 0.30f).coerceIn(0f, 1f)
        val cardScale = if (isDevicePortrait) {
            lerpFloat(0.72f, 1.0f, progress)
        } else {
            lerpFloat(0.84f, 1.0f, progress)
        }
        // In Portrait ruota fluidamente da 0° a 90°; in Landscape resta orizzontale (0°)
        val cardRotation = if (isDevicePortrait) {
            90f * progress
        } else {
            if (alreadyEntered) 0f else lerpFloat(-4f, 0f, progress)
        }

        // Contenitore a schermo intero con sfondo oscurato animato e rotazione hardware-accelerated
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = backdropAlpha))
                .then(
                    if (isDevicePortrait) {
                        Modifier
                            .layout { measurable, constraints ->
                                // Scambia i vincoli larghezza/altezza per misurare la UI in vero formato Landscape
                                val landscapePlaceable = measurable.measure(
                                    Constraints(
                                        minWidth = constraints.minHeight,
                                        maxWidth = constraints.maxHeight,
                                        minHeight = constraints.minWidth,
                                        maxHeight = constraints.maxWidth
                                    )
                                )
                                layout(landscapePlaceable.height, landscapePlaceable.width) {
                                    landscapePlaceable.place(
                                        x = (landscapePlaceable.height - landscapePlaceable.width) / 2,
                                        y = (landscapePlaceable.width - landscapePlaceable.height) / 2
                                    )
                                }
                            }
                            .graphicsLayer {
                                rotationZ = cardRotation
                                scaleX = cardScale
                                scaleY = cardScale
                                alpha = cardAlpha
                            }
                    } else {
                        Modifier.graphicsLayer {
                            rotationZ = cardRotation
                            scaleX = cardScale
                            scaleY = cardScale
                            alpha = cardAlpha
                        }
                    }
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.background,
                shadowElevation = 16.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            ) {
                ScoreChartContent(
                    players = players,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    isDetailed = true,
                    durationSeconds = durationSeconds,
                    showTimeZoom = true,
                    useSharedFullscreenState = true,
                    // Al posto del pulsante di espansione compare la "X" nella stessa identica posizione in alto a destra
                    topRightAction = {
                        ChartCornerActionButton(
                            icon = Icons.Filled.Close,
                            contentDescription = textChiudi,
                            isCompact = false,
                            onClick = triggerAnimatedDismiss
                        )
                    }
                )
            }
        }
    }
}

/**
 * Implementazione interna condivisa tra la vista normale e la vista fullscreen Landscape,
 * con slot `topRightAction` per ospitare il pulsante di espansione oppure la "X" di chiusura.
 */
@Composable
private fun ScoreChartContent(
    players: List<PlayerRecord>,
    modifier: Modifier = Modifier,
    isDetailed: Boolean = false,
    durationSeconds: Long = 0L,
    showTimeZoom: Boolean = true,
    useSharedFullscreenState: Boolean = false,
    topRightAction: (@Composable () -> Unit)? = null
) {
    // Estraiamo il motore di vibrazione del telefono (Serve per far vibrare i quadratini)
    val haptic = LocalHapticFeedback.current

    // Traduzioni base
    val labelInizio = stringResource(R.string.label_chart_inizio)
    val labelMeta = stringResource(R.string.label_chart_meta)
    val labelFine = stringResource(R.string.label_chart_fine)

    // ====================================================================
    // 🧠 1. GESTIONE DELLO STATO (La Memoria)
    // ====================================================================
    // 'hiddenPlayers' è una scatola magica che ricorda i nomi dei giocatori spenti.
    // Usiamo 'Set' (Insieme matematico) e non 'List' perché in un Set ogni nome
    // può esserci una volta sola (non possono esserci due "Marco" nascosti).
    var localHiddenPlayers by rememberSaveable(saver = stringSetStateSaver) {
        mutableStateOf(emptySet())
    }
    val hiddenPlayers = if (useSharedFullscreenState) {
        ScoreChartFullscreenController.hiddenPlayers
    } else {
        localHiddenPlayers
    }
    val updateHiddenPlayers: (Set<String>) -> Unit = { updated ->
        if (useSharedFullscreenState) {
            ScoreChartFullscreenController.hiddenPlayers = updated
        } else {
            localHiddenPlayers = updated
        }
    }

    // 🧠 SELEZIONE QUARTI TEMPORALI CON DESELEZIONE SINGOLA:
    // Utilizziamo un `Set<Int>` per memorizzare i singoli quarti attivi (es. {1, 3}).
    // Un insieme vuoto `emptySet()` indica che nessuna restrizione è attiva ("Tutta la partita").
    var localSelectedQuarters by rememberSaveable(saver = intSetStateSaver) {
        mutableStateOf(emptySet())
    }
    val selectedQuarters = if (useSharedFullscreenState) {
        ScoreChartFullscreenController.selectedQuarters
    } else {
        localSelectedQuarters
    }
    val updateSelectedQuarters: (Set<Int>) -> Unit = { updated ->
        if (useSharedFullscreenState) {
            ScoreChartFullscreenController.selectedQuarters = updated
        } else {
            localSelectedQuarters = updated
        }
    }

    // PROTEZIONE ANTI-CRASH: Se non ci sono giocatori, fermati e non disegnare nulla.
    if (players.isEmpty()) return

    // Filtriamo via i giocatori che hanno 0 round giocati (evita calcoli su grafici vuoti)
    val validPlayers = players.filter { (it.scoreHistory ?: emptyList()).isNotEmpty() }
    if (validPlayers.isEmpty()) return

    // 🧠 IL FILTRAGGIO REATTIVO
    // Creiamo una lista 'visiblePlayers' prendendo i validPlayers, MA escludendo (!)
    // quelli il cui nome è finito dentro la nostra scatola 'hiddenPlayers'.
    val visiblePlayers = validPlayers.filter { !hiddenPlayers.contains(it.name) }

    // ====================================================================
    // 🧠 2. LA MATEMATICA DELL'AUTO-ZOOM E TRANSIZIONE ANIMATA (60 FPS)
    // ====================================================================
    // Calcoliamo la dimensione massima della cronologia dei turni tra i giocatori visibili
    val maxTurnCount = visiblePlayers.mapNotNull { it.scoreHistory?.size }.maxOrNull() ?: 1
    val maxTurnIndex = (maxTurnCount - 1).coerceAtLeast(1).toFloat()

    // Calcoliamo i turni di inizio e fine dell'intervallo selezionato in base ai quarti attivi
    val (targetStartTurn, targetEndTurn) = if (selectedQuarters.isEmpty()) {
        Pair(0f, maxTurnIndex)
    } else {
        val minQ = selectedQuarters.minOrNull() ?: 1
        val maxQ = selectedQuarters.maxOrNull() ?: 4
        val startFraction = (minQ - 1) * 0.25f
        val endFraction = maxQ * 0.25f
        Pair(maxTurnIndex * startFraction, maxTurnIndex * endFraction)
    }

    // 🧠 ANIMAZIONI FLUIDE (animateFloatAsState):
    // Quando l'utente seleziona o estende l'intervallo di quarti, queste variabili animano
    // gradualmente i turni di inizio e fine in 400 millisecondi con curva fisica 'FastOutSlowInEasing'.
    val animStartTurn by animateFloatAsState(
        targetValue = targetStartTurn,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "animStartTurn"
    )
    val animEndTurn by animateFloatAsState(
        targetValue = targetEndTurn,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "animEndTurn"
    )

    // Ricaviamo il punteggio minimo e massimo all'interno del segmento di tempo selezionato
    val sliceStartIdx = targetStartTurn.toInt().coerceIn(0, maxTurnIndex.toInt())
    val sliceEndIdx = targetEndTurn.toInt().coerceIn(sliceStartIdx, maxTurnIndex.toInt())

    val globalMaxScore = visiblePlayers.mapNotNull { it.scoreHistory?.maxOrNull() }.maxOrNull() ?: 0
    val globalMinScore = visiblePlayers.mapNotNull { it.scoreHistory?.minOrNull() }.minOrNull() ?: 0

    val targetMaxScore = visiblePlayers.flatMap { player ->
        val h = player.scoreHistory ?: emptyList()
        if (h.isEmpty()) emptyList()
        else {
            val start = sliceStartIdx.coerceIn(0, h.size - 1)
            val end = (sliceEndIdx + 1).coerceIn(start + 1, h.size)
            h.subList(start, end)
        }
    }.maxOrNull() ?: globalMaxScore

    val targetMinScore = visiblePlayers.flatMap { player ->
        val h = player.scoreHistory ?: emptyList()
        if (h.isEmpty()) emptyList()
        else {
            val start = sliceStartIdx.coerceIn(0, h.size - 1)
            val end = (sliceEndIdx + 1).coerceIn(start + 1, h.size)
            h.subList(start, end)
        }
    }.minOrNull() ?: globalMinScore

    // Animiamo fluidamente il tetto massimo e minimo dell'asse Y ancorati ai punteggi reali,
    // così la riga di base mostra sempre il punteggio di partenza/minimo e quella in cima il picco.
    val animMaxScore by animateFloatAsState(
        targetValue = targetMaxScore.toFloat(),
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "animMaxScore"
    )
    val animMinScore by animateFloatAsState(
        targetValue = targetMinScore.toFloat(),
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "animMinScore"
    )

    // ====================================================================
    // 3. I COLORI ADATTIVI (Chiaro/Scuro)
    // ====================================================================
    val nativeAdaptiveTextColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val adaptiveGridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDetailed) 0.2f else 0.1f)
    val adaptiveTickColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)

    // Colonna principale che conterrà il Selettore a Quarti, il Canvas (centro) e la Legenda (sotto)
    Column(modifier = modifier) {

        // ====================================================================
        // 🧠 SELETTORE A QUARTI TEMPORALI + PULSANTE ESPANSIONE/CHIUSURA IN ALTO A DESTRA
        // ====================================================================
        // Le pillole interne dei quarti (`42.dp - 6.dp = 36.dp`, raggio `12.dp`) e il pulsante
        // Primary a destra (`36.dp`, raggio `12.dp`) condividono la stessa identica dimensione
        // ottica per risultare perfettamente equilibrati sulla stessa riga.
        val showQuarterBar = isDetailed && showTimeZoom
        if (showQuarterBar || (isDetailed && topRightAction != null)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = if (showQuarterBar) {
                    Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                } else {
                    Arrangement.End
                },
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showQuarterBar) {
                    val segments = listOf(
                        Pair(0, stringResource(R.string.label_segmento_tutta)),
                        Pair(1, stringResource(R.string.label_segmento_q1)),
                        Pair(2, stringResource(R.string.label_segmento_q2)),
                        Pair(3, stringResource(R.string.label_segmento_q3)),
                        Pair(4, stringResource(R.string.label_segmento_q4))
                    )

                    // 🧠 LOGICA DEDICATA: DESELEZIONE SINGOLA DEI QUARTI
                    // Quando si tocca "Tutta" (q == 0), svuota l'insieme (torna a 0% - 100%).
                    // Quando si tocca un quarto q (1..4):
                    // - Se q è GIA' presente nell'insieme `selectedQuarters`: lo RIMUOVE (deseleziona SOLO quel quarto q).
                    // - Se q NON è presente: lo AGGIUNGE all'insieme.
                    // - Se l'insieme risultante contiene tutti e 4 i quarti o si svuota: si azzera tornando a "Tutta".
                    val onQuarterClick: (Int) -> Unit = { q ->
                        if (q == 0) {
                            updateSelectedQuarters(emptySet())
                        } else {
                            val newSet = if (selectedQuarters.contains(q)) {
                                selectedQuarters - q // Rimuove SOLO questo specifico quarto!
                            } else {
                                selectedQuarters + q // Aggiunge questo specifico quarto!
                            }

                            // Se vengono selezionati tutti e 4 i quarti o l'insieme si svuota -> ripristina a "Tutta"
                            updateSelectedQuarters(if (newSet.size >= 4) emptySet() else newSet)
                        }
                    }

                    Surface(
                        modifier = Modifier
                            // `fill = false` mantiene il selettore compatto al centro finché c'è spazio,
                            // proteggendo comunque il pulsante a destra se le etichette tradotte sono lunghe
                            .weight(1f, fill = false)
                            .height(42.dp),
                        shape = RoundedCornerShape(15.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxHeight()
                                .horizontalScroll(rememberScrollState())
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            segments.forEach { (index, label) ->
                                val isSelected = if (index == 0) {
                                    selectedQuarters.isEmpty()
                                } else {
                                    selectedQuarters.contains(index)
                                }

                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        onQuarterClick(index)
                                    },
                                    modifier = Modifier.fillMaxHeight(),
                                    // Raggio concentrico perfetto: 15.dp esterno - 3.dp padding = 12.dp interno
                                    // (identico al raggio e all'altezza 36.dp del pulsante Primary adiacente)
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 11.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Pulsante Primary quadrato stondato in alto a destra (Espandi in Landscape oppure Chiudi "X")
                if (topRightAction != null) {
                    topRightAction()
                }
            }
        }

        // ====================================================================
        // 🎨 4. LA TELA DA DISEGNO (CANVAS) CON ZOOM VETTORIALE ANIMATO
        // ====================================================================
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {

                val padYTop = if (isDetailed) 14.dp.toPx() else 6.dp.toPx()
                val padYBottom = if (isDetailed) 32.dp.toPx() else 20.dp.toPx() // Ridotto da 50 a 32 per eliminare lo spazio vuoto inferiore
                val padX = if (isDetailed) 20.dp.toPx() else 12.dp.toPx()

                val drawW = (size.width - padX * 2).coerceAtLeast(1f)
                val drawH = (size.height - padYTop - padYBottom).coerceAtLeast(1f)

                val yRange = (animMaxScore - animMinScore).coerceAtLeast(1f)
                val turnSpan = (animEndTurn - animStartTurn).coerceAtLeast(0.001f)

                // 🧠 IL PENNELLO DEL TESTO
                val textPaint = Paint().apply {
                    color = nativeAdaptiveTextColor
                    textSize = if (isDetailed) 32f else 22f
                    textAlign = Paint.Align.RIGHT
                    typeface = Typeface.DEFAULT_BOLD
                }

                // --------------------------------------------------------------------
                // ASSE Y (Le fasce orizzontali dei Punteggi)
                // --------------------------------------------------------------------
                val ySteps = if (isDetailed) 4 else 2
                for (i in 0..ySteps) {
                    val y = padYTop + drawH - (i * (drawH / ySteps))

                    drawLine(
                        color = adaptiveGridColor,
                        start = Offset(padX, y),
                        end = Offset(padX + drawW, y),
                        strokeWidth = if (isDetailed) 2f else 1f
                    )

                    val value = animMinScore + (yRange / ySteps) * i

                    val textOffsetX = if (isDetailed) 24f else 16f
                    val textOffsetY = if (isDetailed) 10f else 8f

                    drawContext.canvas.nativeCanvas.drawText(
                        value.roundToInt().toString(),
                        padX - textOffsetX,
                        y + textOffsetY,
                        textPaint
                    )
                }

                // --------------------------------------------------------------------
                // ASSE X (Le fasce verticali del Tempo)
                // --------------------------------------------------------------------
                textPaint.textAlign = Paint.Align.CENTER
                val xSteps = if (isDetailed) 4 else 2
                for (i in 0..xSteps) {
                    val xPos = padX + i * (drawW / xSteps)

                    drawLine(
                        color = adaptiveGridColor,
                        start = Offset(xPos, padYTop),
                        end = Offset(xPos, padYTop + drawH),
                        strokeWidth = if (isDetailed) 2f else 1f
                    )
                    drawLine(
                        color = adaptiveTickColor,
                        start = Offset(xPos, size.height - padYBottom),
                        end = Offset(xPos, size.height - padYBottom + (if (isDetailed) 12f else 6f)),
                        strokeWidth = if (isDetailed) 3f else 2f
                    )

                    val label = if (durationSeconds > 0) {
                        val currentStartSec = (durationSeconds.toFloat() * (animStartTurn / maxTurnIndex))
                        val currentEndSec = (durationSeconds.toFloat() * (animEndTurn / maxTurnIndex))
                        val fractionSec = currentStartSec + ((currentEndSec - currentStartSec) / xSteps) * i
                        formatTime(fractionSec.toLong())
                    } else {
                        if (isDetailed) {
                            when (i) {
                                0 -> labelInizio
                                1 -> "1/4"
                                2 -> labelMeta
                                3 -> "3/4"
                                else -> labelFine
                            }
                        } else {
                            when (i) {
                                0 -> labelInizio
                                1 -> labelMeta
                                else -> labelFine
                            }
                        }
                    }
                    val textBottomOffset = if (isDetailed) 45f else 30f
                    drawContext.canvas.nativeCanvas.drawText(label, xPos, size.height - padYBottom + textBottomOffset, textPaint)
                }

                // --------------------------------------------------------------------
                // 🧠 5. DISEGNO DEI SENTIERI CON CURVE DI BÉZIER MORBIDE E ZOOM FLUIDO
                // --------------------------------------------------------------------
                // NOTA BENE: Questo ciclo analizza SOLO 'visiblePlayers'.
                // I giocatori spenti sono ignorati, quindi non vengono disegnati!
                // 🛡️ RITAGLIO RIGOROSO AI CONFINI DELLA GRIGLIA (clipRect):
                // Estendiamo di `strokeBleed` (4.dp) su tutti e 4 i lati della griglia così che
                // le curve e i pallini posizionati esattamente sul punteggio massimo (in cima),
                // sul punteggio minimo (in basso) o agli estremi temporali non vengano tagliati a metà,
                // mantenendo comunque un ritaglio pulito durante le transizioni di zoom.
                val strokeBleed = if (isDetailed) 4.dp.toPx() else 2.dp.toPx()
                clipRect(
                    left = padX - strokeBleed,
                    top = padYTop - strokeBleed,
                    right = padX + drawW + strokeBleed,
                    bottom = padYTop + drawH + strokeBleed
                ) {
                    visiblePlayers.forEach { player ->
                        val color = Color(player.color)
                        val path = Path()
                        val history = player.scoreHistory ?: emptyList()

                        if (history.isNotEmpty()) {
                            // 🧠 ESTRAZIONE COORDINATE CARTESIANE
                            // Prima raccogliamo tutti i punti (Offset) calcolando le loro X e Y sul Canvas
                            val points = history.mapIndexed { turn, score ->
                                val normX = (turn.toFloat() - animStartTurn) / turnSpan
                                val x = padX + (normX * drawW)

                                val normY = (score.toFloat() - animMinScore) / yRange
                                val y = padYTop + drawH - (normY * drawH)

                                Offset(x, y)
                            }

                            if (points.isNotEmpty()) {
                                // Posizioniamo la penna del Canvas sul primo punto del giocatore
                                path.moveTo(points[0].x, points[0].y)

                                if (points.size == 1) {
                                    // Se la partita ha un solo punto (inizio), disegna un singolo cerchio
                                    val radius = if (isDetailed) 4.dp.toPx() else 2.dp.toPx()
                                    drawCircle(color, radius, points[0])
                                } else {
                                    // 🧠 MATEMATICA DELLE CURVE DI BÉZIER CUBICHE (cubicTo):
                                    // Invece di tracciare spigoli acuminati con lineTo, calcoliamo due punti di controllo
                                    // intermedi (controlPoint1 e controlPoint2) posizionati a metà della distanza X.
                                    // Questo crea una tangenza orizzontale morbida che elimina qualsiasi angolo acuto.
                                    for (i in 0 until points.size - 1) {
                                        val p1 = points[i] // Punto di partenza (es. Turno 1)
                                        val p2 = points[i + 1] // Punto di arrivo (es. Turno 2)

                                        val dx = p2.x - p1.x // Distanza orizzontale tra i due turni
                                        // Magnete 1: Parte dall'altezza di p1 ma si sposta a metà strada verso p2
                                        val controlPoint1 = Offset(p1.x + dx / 2f, p1.y)
                                        // Magnete 2: Arriva all'altezza di p2 partendo da metà strada
                                        val controlPoint2 = Offset(p1.x + dx / 2f, p2.y)

                                        path.cubicTo(
                                            controlPoint1.x, controlPoint1.y,
                                            controlPoint2.x, controlPoint2.y,
                                            p2.x, p2.y
                                        )
                                    }

                                    // Disegniamo i pallini decorativi sui singoli punti all'interno dei confini visibili
                                    points.forEach { pt ->
                                        if (pt.x in (padX - 10f)..(padX + drawW + 10f)) {
                                            val radius = if (isDetailed) 3.dp.toPx() else 1.5.dp.toPx()
                                            drawCircle(color, radius, pt)
                                        }
                                    }
                                }
                            }
                        }

                        // Stampa il sentiero morbido (Path) sulla tela con cappucci arrotondati (StrokeCap.Round)
                        drawPath(
                            path = path,
                            color = color,
                            style = Stroke(
                                width = if (isDetailed) 3.dp.toPx() else 1.5.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }
            } // <-- Fine Canvas

            // Nei grafici compatti (`!isDetailed`), mostra il pulsante Primary in sovrimpressione in alto a destra
            if (!isDetailed && topRightAction != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 2.dp, end = 2.dp)
                ) {
                    topRightAction()
                }
            }
        }

        // ====================================================================
        // 🧠 6. LA LEGENDA INTERATTIVA (Evoluzione in Badge / Tonal Chips)
        // ====================================================================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = if (isDetailed) 4.dp else 2.dp) // Ridotto il padding superiore per avvicinare la legenda ed eliminare gli spazi vuoti
                // Permette di scorrere i bottoni lateralmente se ci sono molti giocatori
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.Center
        ) {
            // Iteriamo su TUTTI i giocatori validi per mostrarli in fondo al grafico
            validPlayers.forEach { player ->
                // Controlliamo la memoria: questo specifico giocatore è spento?
                val isHidden = hiddenPlayers.contains(player.name)

                // 🧠 IL BADGE COERENTE (La riga diventa un pulsante a pillola)
                // Usiamo i modificatori per ricreare lo stile Tonal ad onde con bordo dell'app.
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        // Spazio esterno tra una pillola e l'altra
                        .padding(end = 10.dp, bottom = 4.dp)

                        // 1. STONDATURA: Taglia l'effetto onda del click a raggio 20.dp (stilo Soft Pill)
                        .clip(RoundedCornerShape(20.dp))

                        // 2. SFUMATURA DI SFONDO (BACKGROUND):
                        // - Se attivo: Colore Primario molto sfumato (12% opacità), stile TonalButton.
                        // - Se spento: Sfondo trasparente per far "svuotare" la casella.
                        .background(
                            if (isHidden) Color.Transparent
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        )

                        // 3. IL BORDO COERENTE (BORDER):
                        // - Se attivo: Bordino sottile azzurro/blu primario (30% opacità).
                        // - Se spento: Bordino grigio neutro sbiadito (20% opacità).
                        .border(
                            width = 1.dp,
                            color = if (isHidden) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(20.dp)
                        )

                        // 🧠 LA HITBOX (Area Cliccabile): Abilitata su tutto il riquadro
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm) // Innesca micro-vibrazione

                            // Logica degli insiemi: accende o spegne inserendo/rimuovendo dal Set
                            updateHiddenPlayers(
                                if (isHidden) {
                                    hiddenPlayers - player.name
                                } else {
                                    hiddenPlayers + player.name
                                }
                            )
                        }

                        // Padding interno: fa respirare quadratino e testo dentro la scatola
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    // --------------------------------------------------------
                    // 🎨 IL QUADRATINO DELLA LEGENDA (Chiave di lettura fissa)
                    // --------------------------------------------------------
                    Box(
                        modifier = Modifier
                            .size(if (isDetailed) 14.dp else 10.dp) // Più piccolo nel widget della Home
                            .clip(RoundedCornerShape(4.dp)) // Quadratino smussato dolce

                            // 🧠 LA TUA RICHIESTA: Il colore di sfondo resta fisso al 100%!
                            .background(Color(player.color))

                            // Sfumiamo leggermente l'opacità complessiva del quadratino solo se spento (alpha 40%)
                            // per accordarsi elegantemente con il testo cancellato, ma senza nascondere il colore.
                            .let { modificatore ->
                                if (isHidden) modificatore.alpha(0.4f) else modificatore
                            }
                    )

                    // --------------------------------------------------------
                    // 📝 IL NOME DEL GIOCATORE (Grassetto!)
                    // --------------------------------------------------------
                    Text(
                        text = player.name,
                        style = if (isDetailed) MaterialTheme.typography.bodySmall else MaterialTheme.typography.labelSmall,

                        // Forza il testo ad essere in GRASSETTO per massima leggibilità
                        fontWeight = FontWeight.Bold,

                        modifier = Modifier.padding(start = 6.dp),

                        // GESTIONE DINAMICA DEL COLORE E DELLA LINEA:
                        // - Se attivo: Prende il colore Primario (Blu/Azzurro del tema) per staccare dallo sfondo.
                        // - Se spento: Sbiadisce in un grigio neutro al 40% di opacità.
                        color = if (isHidden) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                        else MaterialTheme.colorScheme.primary,

                        // Applica la cancellatura (LineThrough) orizzontale solo quando escluso dal grafico
                        textDecoration = if (isHidden) TextDecoration.LineThrough else null
                    )
                }
            }
        }
    }
}