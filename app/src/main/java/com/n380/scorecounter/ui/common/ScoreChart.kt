    package com.n380.scorecounter.ui.common

    import android.content.res.Configuration
    import android.graphics.Paint
    import android.graphics.Typeface
    import androidx.activity.compose.BackHandler
    import androidx.compose.animation.core.FastOutSlowInEasing
    import androidx.compose.animation.core.animateFloatAsState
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
    import androidx.compose.ui.unit.Dp
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.window.Dialog
    import androidx.compose.ui.window.DialogProperties
    import com.n380.scorecounter.R // 🌍 I18N: Import fondamentale per accedere agli ID del dizionario
    import com.n380.scorecounter.model.PlayerRecord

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
     * @param showExpandButton Se VERO, mostra in alto a destra il pulsante tonale per espandere il grafico in Landscape a tutto schermo.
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
        showExpandButton: Boolean = true // 🔍 CONTROLLO ESPANSIONE FULLSCREEN: Mostra l'icona in alto a destra in stile ScoreCounter
    ) {
        val haptic = LocalHapticFeedback.current
        var isFullscreenExpanded by remember { mutableStateOf(false) }

        // PROTEZIONE ANTI-CRASH: Se non ci sono giocatori o turni validi, non disegnare nulla.
        if (players.isEmpty()) return
        val validPlayers = players.filter { (it.scoreHistory ?: emptyList()).isNotEmpty() }
        if (validPlayers.isEmpty()) return

        // Rendering principale del grafico (compatto o dettagliato) con pulsante di espansione in alto a destra
        ScoreChartContent(
            players = players,
            modifier = modifier,
            isDetailed = isDetailed,
            durationSeconds = durationSeconds,
            showTimeZoom = showTimeZoom,
            topRightAction = if (showExpandButton) {
                {
                    ChartCornerActionButton(
                        icon = Icons.Filled.OpenInFull,
                        contentDescription = null,
                        isCompact = !isDetailed,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            isFullscreenExpanded = true
                        }
                    )
                }
            } else null
        )

        // Dialogo a tutto schermo forzato in modalità Landscape con pulsante "X" in alto a destra e supporto gesture Indietro
        if (isFullscreenExpanded) {
            ScoreChartFullscreenLandscapeDialog(
                players = players,
                durationSeconds = durationSeconds,
                onDismiss = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    isFullscreenExpanded = false
                }
            )
        }
    }

    /**
     * Pulsante d'azione compatto in alto a destra in stile ScoreCounter (tonale con bordatura sottile),
     * usato sia per espandere il grafico in Landscape sia per chiuderlo ("X") nella stessa posizione.
     */
    @Composable
    private fun ChartCornerActionButton(
        icon: ImageVector,
        contentDescription: String?,
        onClick: () -> Unit,
        modifier: Modifier = Modifier,
        isCompact: Boolean = false
    ) {
        val buttonSize = if (isCompact) 28.dp else 34.dp
        val iconSize = if (isCompact) 15.dp else 18.dp
        val cornerRadius = if (isCompact) 9.dp else 11.dp

        // Doppio strato (base opaca `surface` + tinta `primary` al 12%) per garantire leggibilità
        // anche quando il pulsante è sovrapposto all'angolo superiore destro del Canvas compatto
        Surface(
            onClick = onClick,
            modifier = modifier.size(buttonSize),
            shape = RoundedCornerShape(cornerRadius),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.32f)
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }

    /**
     * ====================================================================
     * DIALOGO FULLSCREEN FORZATO IN LANDSCAPE (ScoreChartFullscreenLandscapeDialog)
     * ====================================================================
     * Mostra il grafico dettagliato a tutto schermo sempre in orientamento orizzontale (Landscape),
     * indipendentemente dall'orientamento corrente del telefono, senza ricreare l'Activity:
     * - Se il telefono è in Portrait, ruota il contenitore di 90° scambiando larghezza e altezza,
     *   mantenendo nativamente funzionanti tutti i tocchi sui quarti, sulla legenda e sulla "X".
     * - Se il telefono è già in Landscape, occupa direttamente l'intero schermo.
     * - Supporta sia il pulsante "X" in alto a destra sia il tasto / gesture Indietro di sistema.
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

        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = true,
                dismissOnClickOutside = false
            )
        ) {
            // Intercetta esplicitamente anche la gesture / tasto Indietro di sistema
            BackHandler(enabled = true) {
                onDismiss()
            }

            // Contenitore a schermo intero che forza la geometria Landscape anche quando il device è verticale
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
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
                                    rotationZ = 90f
                                }
                        } else {
                            Modifier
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
                        // Al posto del pulsante di espansione compare la "X" nella stessa identica posizione in alto a destra
                        topRightAction = {
                            ChartCornerActionButton(
                                icon = Icons.Filled.Close,
                                contentDescription = textChiudi,
                                isCompact = false,
                                onClick = onDismiss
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
        var hiddenPlayers by remember { mutableStateOf(setOf<String>()) }

        // 🧠 SELEZIONE QUARTI TEMPORALI CON DESELEZIONE SINGOLA:
        // Utilizziamo un `Set<Int>` per memorizzare i singoli quarti attivi (es. {1, 3}).
        // Un insieme vuoto `emptySet()` indica che nessuna restrizione è attiva ("Tutta la partita").
        var selectedQuarters by remember { mutableStateOf(setOf<Int>()) }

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

        // Animiamo fluidamente anche il tetto massimo e minimo dell'asse Y dei punteggi!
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
            val showQuarterBar = isDetailed && showTimeZoom
            if (showQuarterBar || (isDetailed && topRightAction != null)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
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
                                selectedQuarters = emptySet()
                            } else {
                                val newSet = if (selectedQuarters.contains(q)) {
                                    selectedQuarters - q // Rimuove SOLO questo specifico quarto!
                                } else {
                                    selectedQuarters + q // Aggiunge questo specifico quarto!
                                }

                                // Se vengono selezionati tutti e 4 i quarti o l'insieme si svuota -> ripristina a "Tutta"
                                selectedQuarters = if (newSet.size >= 4) emptySet() else newSet
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .align(Alignment.Center)
                                // Lascia sempre margine libero a destra per il pulsante di espansione/chiusura
                                .padding(end = if (topRightAction != null) 42.dp else 0.dp),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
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
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Pulsante in alto a destra (Espandi in Landscape oppure Chiudi "X")
                    if (topRightAction != null) {
                        Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                            topRightAction()
                        }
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

                    val padYTop = if (isDetailed) 10.dp.toPx() else 4.dp.toPx()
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
                            value.toInt().toString(),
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
                    // Applichiamo una maschera di ritaglio rettangolare delimitata esattamente dall'area della griglia
                    // [left = padX, top = padYTop, right = padX + drawW, bottom = padYTop + drawH].
                    // In questo modo, quando l'utente seleziona un quarto temporale o applica lo zoom,
                    // i sentieri vettoriali (Path) e i pallini dei punti vengono tagliati di netto ai bordi della griglia
                    // evitando qualsiasi sbavatura o tracimazione verso l'esterno.
                    clipRect(
                        left = padX,
                        top = padYTop,
                        right = padX + drawW,
                        bottom = padYTop + drawH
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

                // Nei grafici compatti (`!isDetailed`), mostra il pulsante di espansione in sovrimpressione in alto a destra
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
                                hiddenPlayers = if (isHidden) {
                                    hiddenPlayers - player.name
                                } else {
                                    hiddenPlayers + player.name
                                }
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