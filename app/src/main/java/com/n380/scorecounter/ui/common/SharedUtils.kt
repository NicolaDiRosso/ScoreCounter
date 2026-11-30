package com.n380.scorecounter.ui.common

    import android.content.Context
    import android.content.Intent
    import android.widget.Toast
    import androidx.compose.animation.animateColorAsState
    import androidx.compose.animation.core.*
    import androidx.compose.foundation.BorderStroke
    import androidx.compose.ui.graphics.graphicsLayer
    import androidx.compose.ui.graphics.vector.ImageVector
    import androidx.compose.foundation.Canvas
    import androidx.compose.foundation.background
    import androidx.compose.foundation.border // <-- IMPORTANTE: Serve per disegnare il bordo del cerchio selezionato
    import androidx.compose.foundation.clickable
    import androidx.compose.foundation.horizontalScroll
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.rememberScrollState
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.filled.*
    import androidx.compose.material3.FilterChip
    import androidx.compose.material3.FilterChipDefaults
    import androidx.compose.material3.Icon
    import androidx.compose.material3.MaterialTheme
    import androidx.compose.material3.Surface
    import androidx.compose.ui.text.style.TextAlign
    import androidx.compose.material3.Text
    import androidx.compose.runtime.*
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.draw.alpha
    import androidx.compose.ui.draw.clip
    import androidx.compose.ui.draw.drawWithContent
    import androidx.compose.ui.geometry.Offset
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.unit.Dp
    import androidx.compose.ui.graphics.Brush // Serve per il pallino arcobaleno
    import androidx.compose.ui.graphics.nativeCanvas // PERMETTE DI DISEGNARE TESTI NEL CANVAS
    import androidx.compose.ui.graphics.drawscope.clipRect
    import androidx.compose.ui.graphics.toArgb
    import androidx.compose.ui.hapticfeedback.HapticFeedbackType
    import androidx.compose.ui.platform.LocalHapticFeedback
    import androidx.compose.ui.res.stringResource
    import androidx.compose.ui.text.TextStyle
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.sp
    import androidx.compose.ui.unit.isSpecified
    import android.graphics.Bitmap
    import android.graphics.Paint
    import android.graphics.Typeface
    import java.io.File
    import java.io.FileOutputStream
    import androidx.core.content.FileProvider
    import android.net.Uri
    import androidx.compose.ui.graphics.Path
    import androidx.compose.ui.graphics.StrokeCap
    import androidx.compose.ui.graphics.StrokeJoin
    import androidx.compose.ui.graphics.drawscope.Stroke
    import androidx.compose.ui.text.style.TextDecoration
    import androidx.compose.ui.unit.TextUnit
    import com.n380.scorecounter.R // 🌍 I18N: Import fondamentale per accedere agli ID del dizionario
    import com.n380.scorecounter.model.PlayerRecord
    import com.n380.scorecounter.model.calculateRankings
    import java.text.SimpleDateFormat
    import java.util.*
    import kotlin.math.cos
    import kotlin.math.sin
    import kotlin.random.Random

    // ====================================================================
    // FUNZIONE DI SUPPORTO: Formatta i secondi per la visualizzazione UI
    // ====================================================================
    // 🧠 LOGICA FORMATTAZIONE DURATA PARTITA:
    // - Sotto 1 ora (totalSeconds < 3600): Mantiene il formato "MM:SS" con padding a due cifre
    //   così da mostrare lo scorrimento dei secondi nelle sfide brevi (es. "45:12", "09:05").
    // - Da 1 ora in poi (totalSeconds >= 3600): Converte la durata nel formato compatto
    //   ore e minuti "${hours}h ${minutes}m" (es. "1h 58m", "2h 00m").
    // Nota: 'totalSeconds' (o durationSeconds) nel ViewModel, nei modelli e nel database
    // resta SEMPRE salvato rigorosamente in SECONDI per non alterare calcoli o salvataggi.
    fun formatTime(totalSeconds: Long): String {
        return if (totalSeconds >= 3600) {
            val hours = totalSeconds / 3600
            val minutes = (totalSeconds % 3600) / 60
            "${hours}h ${minutes.toString().padStart(2, '0')}m"
        } else {
            val m = totalSeconds / 60
            val s = totalSeconds % 60
            "${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
        }
    }

    // 🧠 LEZIONE TEORICA I18N: Formattazione Universale
    // Non "forziamo" più la lingua italiana fissa (Locale.ITALIAN). Usiamo `Locale.getDefault()`.
    // Il telefono capirà da solo se l'utente è americano, e stamperà la data come piace a lui!
    // FUNZIONE DI SUPPORTO: Formatta i millisecondi in una Data (Es. 8 Nov 2026)
    fun formatDate(timestamp: Long): String {
        if (timestamp == 0L) return ""
        val sdf = SimpleDateFormat("d MMM yyyy", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    // ====================================================================
    // ====================================================================
// 🧠 COMPONENTE WRAPPER: SFUMATURA LATERALE (Faded Right Edge)
// ====================================================================
// Questo componente agisce come una "cornice magica". Applica il principio DRY (Don't Repeat Yourself).
// Qualsiasi cosa tu ci metta dentro (il parametro 'content'), riceverà automaticamente
// un elegante effetto sfumato sul bordo destro, prevenendo il problema del "Falso Fondo" nelle liste scorrevoli.
    @Composable
    fun FadedRightEdgeWrapper(
        modifier: Modifier = Modifier,
        fadeWidth: Dp = 40.dp, // Larghezza predefinita del velo sfumato
        fadeColor: Color = MaterialTheme.colorScheme.surface, // Il colore verso cui sfumare
        content: @Composable () -> Unit // Questo è lo "Slot API": il buco dove infileremo le nostre LazyRow
    ) {
        // 1. Il Box principale che tiene insieme tutto
        Box(modifier = modifier) {

            // 2. Disegniamo prima il contenuto passato da chi usa la funzione (es. la lista dei titoli)
            content()

            // 3. Disegniamo sopra al contenuto il velo sfumato
            Box(
                modifier = Modifier.matchParentSize() // Si adatta alle esatte dimensioni del contenuto
            ) {
                Spacer(
                    modifier = Modifier
                        .width(fadeWidth)
                        .fillMaxHeight() // Copre tutta l'altezza del contenitore
                        .align(Alignment.CenterEnd) // Lo blocchiamo a destra
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent, // Parte trasparente che mostra gli elementi sotto
                                    fadeColor // Colore solido che copre l'ultimo pezzetto
                                )
                            )
                        )
                )
            }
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
     * COMPONENTE DIDATTICO: ScoreChart(GRAFICO DEI PUNTEGGI)
     * Disegna il grafico cartesiano dei punteggi usando la geometria vettoriale (Canvas).
     * * @param players Lista dei giocatori con i loro storici punti.
     * @param modifier Modificatore per gestire dimensioni e padding esterni.
     * @param isDetailed Se VERO, il grafico disegna la griglia di sfondo, l'Asse Y (Punteggi) e l'Asse X (Cronologia).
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
// Riceve la lista dei giocatori, la grandezza (isDetailed) e la durata.
    @Composable
    fun ScoreChart(
        players: List<PlayerRecord>,
        modifier: Modifier = Modifier,
        isDetailed: Boolean = false, // 🧠 L'INTERRUTTORE: Se è false, disegna in piccolo. Se è true, in grande.
        durationSeconds: Long = 0L,
        showTimeZoom: Boolean = true // 🧠 CONTROLLO VISIBILITÀ SELETTORE: Se false, nasconde le pillole dello zoom (es. nei Risultati)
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
            // 🧠 SELETTORE A QUARTI TEMPORALI CON DESELEZIONE INDIVIDUALE
            // (Mostrato solo se isDetailed == true E showTimeZoom == true)
            // ====================================================================
            if (isDetailed && showTimeZoom) {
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

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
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
            }

            // ====================================================================
            // 🎨 4. LA TELA DA DISEGNO (CANVAS) CON ZOOM VETTORIALE ANIMATO
            // ====================================================================
            Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {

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

            // ====================================================================
            // 🧠 6. LA LEGENDA INTERATTIVA (Evoluzione in Badge / Tonal Chips)
            // ====================================================================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if(isDetailed) 4.dp else 2.dp) // Ridotto il padding superiore per avvicinare la legenda ed eliminare gli spazi vuoti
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
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))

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
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp)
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
                                .size(if(isDetailed) 14.dp else 10.dp) // Più piccolo nel widget della Home
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(4.dp)) // Quadratino smussato dolce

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
                            style = if(isDetailed) MaterialTheme.typography.bodySmall else MaterialTheme.typography.labelSmall,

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

    // ====================================================================
    // IL MOTORE GRAFICO DEI CORIANDOLI
    // ====================================================================
    @Composable
    fun ConfettiExplosion(colors: List<Color>, onAnimationFinished: () -> Unit) {
        // Animatable: Il "timer/percentuale" dell'animazione. Parte da 0.0f (0%) e arriverà a 1.0f (100%).
        val animationProgress = remember { Animatable(0f) }

        // LaunchedEffect fa partire il codice interno asincrono solo UNA VOLTA appena la funzione appare sullo schermo del telefono.
        LaunchedEffect(Unit) {
            animationProgress.animateTo(
                targetValue = 1f, // L'obiettivo è arrivare a 1
                // tween: Stabilisce che ci vorranno esattamente 1200 millisecondi (1.2 secondi) di orologio reale.
                // FastOutSlowInEasing fa sì che l'animazione parta "col botto" scattante in modo realistico e poi rallenti dolcemente cadendo.
                animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing)
            )
            // Quando la funzione animateTo ha finito di viaggiare verso l'1 (l'animazione è morta), diciamo all'app madre che abbiamo terminato!
            onAnimationFinished()
        }

        // Generazione della FISICA VETTORIALE dei coriandoli.
        // Il "remember" ci garantisce che generiamo i 60 pallini casuali solo una singola volta all'inizio della scena,
        // e non 60 volte al secondo per ogni frame video (cosa che distruggerebbe il processore fondendo il telefono)!
        val particles = remember {
            List(60) { // Creiamo 60 elementi (coriandoli fisici)
                // 1. Direzione (Angolo Geometrico): Calcoliamo un angolo casuale da 0 a 360°.
                // Nella matematica di Kotlin si usa il "Radiante" e non il grado centigrado. L'angolo giro completo (360°) equivale a 2 volte il Pi Greco.
                val angle = Random.nextDouble(0.0, 2 * Math.PI)

                // 2. Velocità Esplosiva: Una velocità sparata a caso tra 600 e 1800 per dare l'effetto di un'esplosione caotica e irregolare (non circolare perfetta).
                val speed = Random.nextFloat() * 1200f + 600f

                // 3. Colore Decorativo: Peschiamo un colore a caso dalla lista che ci hanno passato dai Material Colors poco fa!
                val color = colors.random()

                // Restituiamo in modo raggruppato una "Triple", ovvero un super-oggetto contenente queste tre specifiche caratteristiche vitali.
                Triple(angle, speed, color)
            }
        }

        // Canvas: La tela digitale trasparente (nuda e cruda) che occupa tutto l'intero schermo in primo piano, usata per il rendering super-veloce in 2D.
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Identifichiamo la coordinata del punto esatto centrale dello schermo, dividendone semplicemente larghezza e altezza a metà.
            val center = Offset(size.width / 2, size.height / 2)

            // Progress avanzerà continuamente nel tempo, frame dopo frame (0.1, 0.2, ... 1.0)
            val progress = animationProgress.value

            // Per OGNUNO dei 60 pallini memorizzati (coriandoli), disegniamo e aggiorniamo la sua posizione esatta in questo preciso millisecondo logico.
            particles.forEach { (angle, speed, color) ->
                // Distanza viaggiata dal centro = velocità di base moltiplicata per il tempo percentuale trascorso.
                val distance = speed * progress

                // Gravità Terrestre: Un numero finto che cresce in modo esponenziale per far "cadere" la Y del pallino verso il basso simulando il suo peso!
                val gravity = progress * progress * 800f

                // Calcolo effettivo della posizione (X e Y cartesiane):
                // - il Coseno trigonometrico di un angolo calcola la distanza e lo spostamento orizzontale (X)
                // - il Seno trigonometrico dell'angolo calcola la distanza logica verticale (Y) aggiungendo anche il peso in basso della gravità.
                val x = center.x + (cos(angle) * distance).toFloat()
                val y = center.y + (sin(angle) * distance).toFloat() + gravity

                // Trasparenza visiva o sfumatura (Alpha): 1.0 è solido e opaco, 0.0 è invisibile e trasparente come il vetro.
                // Sottraendo matematicamente 'progress' a 1, i coriandoli svaniranno gradualmente come fumo man mano che il tempo passa alla fine dell'esplosione.
                val alpha = (1f - progress).coerceIn(0f, 1f)

                // Finiti i calcoli, diciamo fisicamente alla tela in C++ (Canvas) di dipingere un cerchio solido con quelle esatte coordinate appena trovate.
                drawCircle(
                    color = color.copy(alpha = alpha),
                    radius = 18f, // Raggio: La grandezza totale misurata in pixel fisici del nostro coriandolo
                    center = Offset(x, y)
                )
            }
        }
    }

    // ======================================================================================
    //  TonalActionPill (Bottone per micro-azioni come quello "GESTISCI" di gestisci giocatori rapidi)
    // ======================================================================================
    /**
     * Crea un pulsante "Tonal" (sfondo semi-trasparente e bordo leggero).
     * È lo standard del nostro Design System per le azioni secondarie o le impostazioni.
     * * @param text Il testo da mostrare dentro il bottone.
     * @param onClick L'azione da eseguire quando viene premuto.
     * @param modifier Permette di aggiungere padding o allineamenti dall'esterno.
     * @param icon L'icona opzionale da mostrare a sinistra del testo.
     */
    @Composable
    fun TonalActionPill(
        onClick: () -> Unit,//funzione onClick che non richiede dati in ingresso, ed esegue un'azione senza restituire un risultato matematico
        modifier: Modifier = Modifier,
        // PARAMETRO CON VALORE DI DEFAULT:
        // La sintassi "= MaterialTheme..." significa: "Questo è il colore base.
        // Se lo sviluppatore che mi usa non inserisce nulla, io sarò (Primary).
        // Ma se mi passa un colore diverso, io obbedirò e cambierò!"
        baseColor: Color = MaterialTheme.colorScheme.primary,
        // SLOT API E LAMBDA:
        // 1. "@Composable": Dichiara che questo parametro accetta codice che disegna UI (es. Icon, Text).
        // 2. "RowScope.()": Dona al codice che verrà inserito i "superpoteri" di una Row
        //    (permettendo a chi usa il bottone di usare ad esempio Modifier.weight).
        // 3. "-> Unit": È una funzione Lambda. Significa "Esegui un blocco di istruzioni senza restituire dati matematici".
        content: @Composable RowScope.() -> Unit
    ) {
        // 1. LA SCATOLA ESTERNA (Il comportamento fisico e i colori)
        Surface(
            onClick = onClick,
            // 🧠 DESIGN CHANGE: Stondatura aumentata a 20.dp per coerenza con i pulsanti d'azione (Soft Pill)
            shape = RoundedCornerShape(20.dp),
            // COLORE: Azzurrino pastello (Colore primario con 12% di opacità)
            color = baseColor.copy(alpha = 0.12f),
            // BORDO: Sottile e semi-trasparente
            border = BorderStroke(1.dp, baseColor.copy(alpha = 0.3f)),
            modifier = modifier
        ) {
            // 2. L'IMPALCATURA INTERNA (Come vengono disposti gli elementi)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                // PADDING INTERNO: Il "vestito su misura" del bottone
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                // Qui dentro viene "iniettato" il contenuto personalizzato
                // - Il "content" a SINISTRA è il parametro ufficiale richiesto dal componente Row di Jetpack Compose.
                // - Il "content" a DESTRA è la variabile che abbiamo definito noi qui sopra,
                //   che contiene la grafica (es. Icona e Testo) passata dalla schermata che usa questo bottone.
                // Stiamo dicendo: "Prendi la grafica che ci hanno fornito e stampala esattamente in questo punto".
                content = content
            )
        }
    }

    // ====================================================================
    // COMPONENTE RIUSABILE: FilledActionPill (Bottone Solido e Pieno)
    // ====================================================================
    @Composable
    fun FilledActionPill(
        onClick: () -> Unit,
        modifier: Modifier = Modifier,
        // Di default usa il colore Primario solido
        containerColor: Color = MaterialTheme.colorScheme.primary,
        content: @Composable RowScope.() -> Unit
    ) {
        Surface(
            onClick = onClick,
            // 🧠 DESIGN CHANGE: Stondatura aumentata a 20.dp per coerenza
            shape = RoundedCornerShape(20.dp),
            // 🎨 Niente '.copy(alpha = ...)'! Il colore qui è pieno al 100%
            color = containerColor,
            // Niente bordino, non serve su un pulsante pieno
            modifier = modifier
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                content = content
            )
        }
    }


    /**
     * Pulsante compatto quadrato-stondato (8.dp) progettato per stare dentro i campi di testo
     * con shape RoundedCornerShape(12.dp), mantenendo la bordatura distintiva di ScoreCounter
     * senza creare conflitti geometrici con gli angoli del campo.
     */
    @Composable
    fun ClearInputButton(
        onClick: () -> Unit,
        contentDescription: String,
        modifier: Modifier = Modifier
    ) {
        Surface(
            onClick = onClick,
            modifier = modifier.size(32.dp),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            )
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Clear,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }


    // ====================================================================
    // COMPONENTE: SELETTORE COLORI (ColorPicker)
    // ====================================================================

    /**
     * playerPalette: Una lista fissa di colori vibranti in stile Material 3 Expressive.
     * Questi colori sono stati scelti per garantire un ottimo contrasto visivo tra i giocatori.
     */
    val playerPalette = listOf(
        Color(0xFFE53935), Color(0xFFD81B60), Color(0xFFC972F5), Color(0xFF8349EF),
        Color(0xFF1E88E5), Color(0xFF039BE5), Color(0xFF00ACC1), Color(0xFF00897B),
        Color(0xFF43A047), Color(0xFFC0AC29), Color(0xFFFB8C00), Color(0xFFF4511E)
    )

    // ====================================================================
    // MOTORE DI GENERAZIONE TESTO CONDIVISIONE (BUILDER ASTRATTO)
    // ====================================================================
    /**
     * 🧠 LEZIONE TEORICA I18N: Dependency Injection e Funzioni di Business
     * Questa NON è una funzione @Composable, quindi non possiamo usare il comodo stringResource() qui dentro.
     * Ma abbiamo bisogno delle frasi tradotte (es. "Risultati", "Durata", ecc.) per inviare il testo corretto!
     * * SOLUZIONE (Dependency Injection):
     * Modifichiamo l'intestazione della funzione richiedendo il 'Context' di Android come parametro obbligatorio.
     * Così, chiunque invocherà questa funzione (es. la ResultsScreen), dovrà passargli il context in modo
     * che questa funzione possa "aprire il dizionario" dall'esterno usando 'context.getString(R.string...)'.
     *
     * (Inoltre, per non impazzire con i segnaposto misti tra stringhe costruite e dizionario,
     * abbiamo optato per spezzettare le etichette principali).
     */
    fun buildMatchShareText(
        context: Context, // 🌍 I18N: Parametro aggiunto per l'accesso ai file di sistema!
        title: String,
        durationSeconds: Long,
        timestamp: Long,
        rankedPlayersData: List<Pair<String, Int>>,
        cecchinoData: Pair<String, Int>?,
        inarrestabileData: Pair<String, Int>?,
        gamberoData: Pair<String, Int>?,
        feniceData: Pair<String, Int>?,
        isLowestScoreWins: Boolean = false
    ): String {
        return buildString {
            // Appende il titolo della sfida
            appendLine("🏆 ${context.getString(R.string.share_title_prefix)} $title")

            // Inclusione esplicita del criterio di vittoria se la partita usava la modalità punteggio più basso
            if (isLowestScoreWins) {
                appendLine("🎯 ${context.getString(R.string.label_criterio_basso)}")
            }

            // Logica condizionale per l'inclusione del tempo di gioco
            if (durationSeconds > 0) {
                appendLine("⏱️ ${context.getString(R.string.share_duration_prefix)} ${formatTime(durationSeconds)}")
            }

            if (timestamp > 0L) {
                appendLine("📅 ${context.getString(R.string.share_date_prefix)} ${formatDate(timestamp)}")
            }

            appendLine() // Separatore visivo dell'intestazione

            // 🧠 GESTIONE EX-AEQUO (PAREGGIO) NELLA CONDIVISIONE TESTUALE:
            // Calcoliamo la posizione con la logica standard competition ranking (1, 1, 3...).
            // Se due giocatori sono al 1° posto a pari merito, entrambi ricevono la medaglia d'oro 🥇 1°,
            // e il giocatore successivo riceve la posizione 3° (🥉 3°), evitando assegnazioni arbitrarie.
            val rankedWithPositions = calculateRankings(rankedPlayersData) { it.second }
            rankedWithPositions.forEach { (playerPair, rank) ->
                val (name, score) = playerPair
                val medal = when (rank) {
                    1 -> "🥇 1°"
                    2 -> "🥈 2°"
                    3 -> "🥉 3°"
                    else -> "- $rank°"
                }
                appendLine("$medal $name - $score ${context.getString(R.string.share_points_suffix)}")
            }

            // GESTIONE PREMI
            if (cecchinoData != null || inarrestabileData != null || gamberoData != null || feniceData != null) {
                appendLine("\n🏅 ${context.getString(R.string.share_awards_title)}")

                cecchinoData?.let { (name, value) ->
                    appendLine("  🎯 ${context.getString(R.string.premio_cecchino)}: $name")
                    appendLine("        (+$value ${context.getString(R.string.share_sniper_detail)})")
                }

                inarrestabileData?.let { (name, value) ->
                    appendLine("  🔥 ${context.getString(R.string.premio_inarrestabile)}: $name")
                    appendLine("         ($value ${context.getString(R.string.share_fire_detail)})")
                }

                gamberoData?.let { (name, value) ->
                    appendLine("  🦞 ${context.getString(R.string.premio_gambero)}: $name")
                    appendLine("        (-$value ${context.getString(R.string.share_crab_detail)})")
                }

                feniceData?.let { (name, value) ->
                    appendLine("  🦅 ${context.getString(R.string.premio_fenice)}: $name")
                    appendLine("         (${context.getString(R.string.share_phoenix_detail_start)} +$value ${context.getString(R.string.share_phoenix_detail_end)})")
                }
            }

            appendLine("\n${context.getString(R.string.share_footer_generated)}")
            append(context.getString(R.string.testo_copyright))
        }
    }

    // ====================================================================
    // GESTORE INTENT DI SISTEMA (OS COMMUNICATION)
    // ====================================================================
    /**
     * Isola l'implementazione specifica di Android (Context e Intent).
     * Mantenere la logica di UI separata dalla logica di Sistema Operativo
     * è un pilastro della Clean Architecture.
     */
    fun launchShareIntent(context: Context, shareText: String) {
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, shareText)
            type = "text/plain"
        }
        // 🌍 I18N: Usa context.getString invece di un testo fisso come "Condividi Classifica"
        val shareIntent = Intent.createChooser(sendIntent, context.getString(R.string.share_intent_chooser))
        context.startActivity(shareIntent)
    }

    /**
     * Esegue la condivisione combinata di Testo + Immagine (Bitmap).
     * 1. Salva il Bitmap nella cache temporanea.
     * 2. Ottiene un Uri sicuro tramite FileProvider.
     * 3. Lancia l'Intent ACTION_SEND.
     */
    fun launchShareIntentWithImage(context: Context, shareText: String, bitmap: Bitmap) {
        try {
            // A. PREPARAZIONE CARTELLA CACHE
            // Creiamo una sottocartella "images" nella cache dell'app
            val cachePath = File(context.cacheDir, "images")
            cachePath.mkdirs() // Crea la cartella se non esiste

            // B. SALVATAGGIO FISICO DEL FILE
            // Usiamo un nome fisso "chart_share.png" che verrà sovrascritto ad ogni invio per non occupare spazio
            val file = File(cachePath, "chart_share.png")
            val stream = FileOutputStream(file)
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            stream.close()

            // C. GENERAZIONE URI SICURO (L'AUTORIZZAZIONE)
            // Utilizziamo l'authority definita nel Manifest (com.n380.scorecounter.fileprovider)
            val contentUri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            // D. CREAZIONE E LANCIO INTENT
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_TEXT, shareText) // Il testo del report
                putExtra(Intent.EXTRA_STREAM, contentUri) // L'immagine del grafico
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) // Permette all'app ricevente di leggere l'Uri
            }

            // Lancio del selettore di sistema
            val chooser = Intent.createChooser(shareIntent, context.getString(R.string.share_intent_chooser))
            context.startActivity(chooser)

        } catch (e: Exception) {
            e.printStackTrace()
            // Fallback: se il salvataggio immagine fallisce, invia almeno il testo
            launchShareIntent(context, shareText)
        }
    }

    /**
     * Condivide il file di backup JSON tramite Intent nativo di Android (FileProvider).
     * 🧠 SPIEGAZIONE DIDATTICA:
     * 1. Salva la stringa JSON formattata in un file temporaneo `.json` nella cache dell'app.
     * 2. Genera un Content URI sicuro tramite FileProvider.
     * 3. Lancia l'Intent ACTION_SEND concedendo i permessi di lettura temporanei all'app ricevente (es. WhatsApp, Email, Drive).
     */
    fun shareBackupJsonFile(context: Context, jsonString: String, fileName: String) {
        try {
            val cachePath = File(context.cacheDir, "backups")
            cachePath.mkdirs()
            val file = File(cachePath, fileName)
            FileOutputStream(file).use { out ->
                out.write(jsonString.toByteArray(Charsets.UTF_8))
            }

            val contentUri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, fileName)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(shareIntent, context.getString(R.string.share_intent_chooser))
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, context.getString(R.string.msg_backup_errore), Toast.LENGTH_SHORT).show()
        }
    }

    // ====================================================================
    // COMPONENTE CUSTOM: TESTO AUTO-ADATTIVO (Architettura Reattiva Iterativa)
    // ====================================================================
    @Composable
    fun AutoResizedText(
        text: String,
        modifier: Modifier = Modifier,
        style: TextStyle = MaterialTheme.typography.titleMedium,
        color: Color = style.color,
        fontWeight: FontWeight? = style.fontWeight,
        textAlign: TextAlign? = style.textAlign
    ) {
        // 🧠 SICUREZZA DIMENSIONE FONT (PROTEZIONE ANTI-CRASH):
        // Se `style.fontSize` non è specificato (Unspecified), impostiamo una dimensione base di 16.sp
        // prima di eseguire operazioni matematiche di riduzione percentuale (fontSize * 0.92f).
        val initialFontSize = if (style.fontSize.isSpecified) style.fontSize else 16.sp

        // 🧠 PREVENZIONE FLICKERING SU TESTO IN CONTINUO AGGIORNAMENTO (Es. Cronometri):
        // Manteniamo la memoria di `resizedStyle` agganciata allo `style` base anziché al valore del `text`.
        // In questo modo, quando il testo varia ogni secondo (es. da "00:01" a "00:02"), il componente
        // non azzera la variabile `readyToDraw` mantenendo attivo il disegno continuo senza alcun fotogramma bianco (flickering).
        var resizedStyle by remember(style, textAlign) {
            mutableStateOf(
                style.copy(
                    fontSize = initialFontSize,
                    lineHeight = TextUnit.Unspecified,
                    textAlign = textAlign ?: style.textAlign
                )
            )
        }

        var readyToDraw by remember(style) {
            mutableStateOf(true)
        }

        Text(
            text = text,
            modifier = modifier.drawWithContent {
                if (readyToDraw) {
                    drawContent()
                }
            },
            style = resizedStyle,
            color = color,
            fontWeight = fontWeight,
            softWrap = false,
            maxLines = 1,
            onTextLayout = { result ->
                if (result.hasVisualOverflow) {
                    if (resizedStyle.fontSize.isSpecified && resizedStyle.fontSize.value > 8f) {
                        resizedStyle = resizedStyle.copy(
                            fontSize = resizedStyle.fontSize * 0.92f
                        )
                    } else {
                        readyToDraw = true
                    }
                } else {
                    readyToDraw = true
                }
            }
        )
    }

    // ====================================================================================
    // GRAFICA E FUNZIONAMENTO BOTTONI DEI TITOLI E GIOCATORI RAPIDI IN CREATEMATCHSCREEN
    // ====================================================================================
    /**
     * Funzione Composable riutilizzabile che incapsula e personalizza il FilterChip nativo.
     * Utilizziamo questo componente per garantire che tutti i pulsanti di selezione rapida
     * abbiano lo stesso stile, altezza e comportamento tipografico in tutta l'applicazione.
     * 
     * @param text La scritta da mostrare (es. il nome del giocatore o del titolo)
     * @param isSelected Booleana che determina se il chip è colorato (attivo) o vuoto
     * @param onClick La funzione da eseguire quando l'utente tocca il chip
     * @param leadingIcon Un'icona opzionale da mostrare a sinistra del testo
     */
    @Composable
    fun CustomSelectableChip(
        text: String,
        isSelected: Boolean,
        onClick: () -> Unit,
        leadingIcon: ImageVector? = null
    ) {
         val haptic = LocalHapticFeedback.current

        // ====================================================================================
        // 🧠 FIX UI: SURFACE WRAPPER PER L'EFFETTO "SOLLEVATO"
        // ====================================================================
        // Avvolgiamo il FilterChip in una Surface. In Jetpack Compose, la Surface è il modo
        // migliore per dare "corpo fisico" a un componente e proiettare un'ombra reale
        // (Elevation) sul bordo esterno, proprio come abbiamo fatto per le card di gestione.
        Surface(
            // Usiamo il colore 'surface' pulito per far risaltare il pulsante sopra
            // lo sfondo 'surfaceVariant' più scuro del tavolo.
            color = MaterialTheme.colorScheme.surface,
            // 🧠 DESIGN CHANGE: Stondatura aumentata a 20.dp (stile Input precedente) per un look più tondo.
            shape = RoundedCornerShape(20.dp),
            // 🎨 EFFETTO OMBRA: Impostiamo un'elevazione di 4.dp per creare un distacco
            // visibile e premium dallo sfondo, dando l'effetto che la card sia "sollevata".
            shadowElevation = 4.dp,
            // tonalElevation aggiunge una leggera tinta del colore primario allo sfondo (Material 3)
            tonalElevation = 2.dp
        ) {
            // IL COMPONENTE NATIVO FILTERCHIP (Material 3):
            // È un costrutto standard di Google nato specificamente per gestire selezioni binarie (on/off).
            // Riceve il parametro 'selected' e gestisce in autonomia le transizioni cromatiche e le animazioni
            // di riempimento, sollevando lo sviluppatore dal dover calcolare manualmente i cambi di layout visivi.
            FilterChip(
                // Sincronizziamo lo stato visivo interno del chip con la variabile booleana passata come argomento.
                selected = isSelected,

                // Colleghiamo l'evento di pressione fisica dello schermo alla Lambda ricevuta dall'esterno.
                // 🧠 FEEDBACK APTICO NATIVO: Eseguiamo la vibrazione al tocco prima di lanciare la callback di business logic.
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    onClick()
                },

                // Specifichiamo una dimensione minima verticale di 48.dp. Questa misura rispetta le regole
                // globali di accessibilità Android (Touch Target) per garantire una pressione comoda con il pollice.
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),

                // Slot dedicato al contenuto testuale. Iniettiamo l'AutoResizedText custom del progetto:
                // se l'utente scrive un nome o un titolo molto lungo, il font scala matematicamente verso il basso
                // impedendo la collisione visiva o la rottura dei confini fisici del chip.
                label = {
                    // Utilizziamo AutoResizedText per gestire nomi o titoli lunghi,
                    // evitando che il testo esca dai confini del pulsante o si sovrapponga.
                    AutoResizedText(
                        text = text,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                },

                // 🧠 DESIGN CHANGE: Ripetiamo la forma a 20.dp per far combaciare perfettamente il chip alla Surface.
                shape = RoundedCornerShape(20.dp),

                // 🧠 RENDERING CONDIZIONALE DELL'ELEMENTO ICONA:
                // Eseguiamo una valutazione logica 'if' direttamente all'interno dello slot della proprietà.
                // - Se leadingIcon contiene dati (not null), Compose alloca la struttura grafica 'Icon' a 18.dp.
                // - Se leadingIcon è null, la proprietà riceve il valore null e Compose salta completamente
                //   il disegno dell'oggetto, ottimizzando l'uso della memoria e lo spazio a schermo.
                leadingIcon = if (leadingIcon != null) {
                    { Icon(imageVector = leadingIcon, contentDescription = null, modifier = Modifier.size(18.dp)) }
                } else null,

                // Configurazione dei colori: abbiamo rimosso l'override del labelColor
                // per ripristinare il colore predefinito del tema (onSurfaceVariant/onSurface),
                // mantenendo invece il colore di accento per lo stato selezionato.
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),

                // 🧠 MODULAZIONE DINAMICA DEL CONTORNO (Micro-interazione visiva):
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    // Se il chip è disattivato, disegna una linea perimetrale sottile del colore primario dell'app.
                    borderColor = MaterialTheme.colorScheme.primary,
                    // Se il chip viene selezionato, il bordo diventa totalmente trasparente, poiché il corpo
                    // del pulsante si riempie visivamente in modalità solida (Color.Transparent evita sovrapposizioni).
                    selectedBorderColor = Color.Transparent
                )
            )
        }
    }

    /**
     * ====================================================================
     * COMPONENTE ANIMATO RIUTILIZZABILE: AnimatedSelectableChip
     * ====================================================================
     * 🧠 SPIEGAZIONE TEORICA E TECNICA DETTAGLIATA:
     * Questo composable implementa un chip di selezione con animazioni fluide in stile Material You.
     * Quando lo stato `isSelected` passa da false a true (o viceversa):
     * 1. `animateFloatAsState` (Scale Bounce): Varia la scala geometrica della card da 1.0f a 1.04f (4% di ingrandimento)
     *    applicando una fisica a molla elastica (`spring(dampingRatio = Spring.DampingRatioMediumBouncy)`).
     * 2. `animateColorAsState` (Colore Sfondo): Transizione cromatica fluida dal colore neutro di superficie (`surfaceVariant`)
     *    al colore primario in evidenza (`primaryContainer`), oppure al colore preferito del giocatore (`customColor`).
     * 3. `animateColorAsState` (Colore Bordo): Transizione cromatica del contorno perimetrale tra il contorno di default
     *    e il colore primario (o preferito) dell'app.
     * 4. `animateDpAsState` (Spessore Bordo): Modifica lo spessore del tratto del bordo da 1.dp a 2.dp quando selezionato.
     * 5. `AutoResizedText`: Componente tipografico intelligente che scala automaticamente il testo per impedire
     *    qualsiasi troncamento o overflow su schermi di dimensioni differenti.
     */
    @Composable
    fun AnimatedSelectableChip(
        text: String,                                     // Il testo o etichetta da visualizzare all'interno del chip
        isSelected: Boolean,                              // Stato booleano che indica se questo specifico chip è attualmente attivo/selezionato
        onClick: () -> Unit,                              // Callback lambda eseguita quando l'utente tocca il chip
        modifier: Modifier = Modifier,                    // Modificatore Compose per personalizzare layout, padding o larghezza esterna
        height: Dp? = 46.dp,                              // Altezza fissa opzionale del chip (null per consentire fillMaxHeight in landscape)
        shapeRadius: Dp = 16.dp,                          // Raggio di arrotondamento degli angoli (default 16.dp per stile Material You)
        textStyle: TextStyle = MaterialTheme.typography.titleMedium, // Stile tipografico predefinito con dimensione definita
        customColor: Color? = null,                       // Colore preferito opzionale del giocatore rapido (null = comportamento standard)
        trailingContent: @Composable (() -> Unit)? = null // Slot opzionale in alto a destra per elementi aggiuntivi (es. tasto matita)
    ) {
        // Otteniamo il riferimento al servizio di vibrazione aptica del sistema
        val haptic = LocalHapticFeedback.current

        // 🧠 ANIMATE FLOAT AS STATE: Anima il fattore di scala (zoom) con una molla elastica
        val cardScale by animateFloatAsState(
            targetValue = if (isSelected) 1.04f else 1.0f, // 1.04f = ingrandimento del 4% se selezionato, 1.0f = dimensione normale
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy, // Rigidità dello smorzamento elastico (effetto rimbalzo gradevole)
                stiffness = Spring.StiffnessLow                 // Rigidità bassa per un movimento morbido e fluido
            ),
            label = "AnimatedChipScale"
        )

        // 🧠 GESTIONE CROMATICA DINAMICA (Colore Preferito vs Colore Standard del Tema):
        // - Se il giocatore ha un colore preferito (`customColor != null`):
        //   • Quando è già al tavolo (`isSelected = true`): sfondo pieno all'85% di opacità per evidenziarlo chiaramente.
        //   • Quando non è ancora al tavolo (`isSelected = false`): tinta leggera al 28% per anticipare il suo colore.
        // - Se non ha un colore preferito (`customColor == null`): mantiene i colori standard Material 3.
        val targetBgColor = if (customColor != null) {
            if (isSelected) customColor.copy(alpha = 0.85f) else customColor.copy(alpha = 0.28f)
        } else {
            if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        }

        // 🧠 ANIMATE COLOR AS STATE: Anima il colore dello sfondo in modo fluido (tween di 250ms)
        val animatedBgColor by animateColorAsState(
            targetValue = targetBgColor,
            animationSpec = tween(durationMillis = 250),
            label = "AnimatedChipBgColor"
        )

        // 🧠 ANIMATE COLOR AS STATE: Anima il colore del bordo perimetrale
        val targetBorderColor = if (customColor != null) {
            if (isSelected) customColor else customColor.copy(alpha = 0.5f)
        } else {
            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        }

        val animatedBorderColor by animateColorAsState(
            targetValue = targetBorderColor,
            animationSpec = tween(durationMillis = 250),
            label = "AnimatedChipBorderColor"
        )

        // 🧠 ANIMATE DP AS STATE: Anima lo spessore del bordo (1dp inattivo, 2dp attivo)
        val animatedBorderWidth by animateDpAsState(
            targetValue = if (isSelected) 2.dp else 1.dp,
            animationSpec = tween(durationMillis = 250),
            label = "AnimatedChipBorderWidth"
        )

        // 🧠 CONTRASTO TIPOGRAFICO GARANTITO:
        // Se il chip ha uno sfondo colorato pieno (`customColor != null && isSelected`), forziamo il testo a Bianco puro
        // per garantire la massima leggibilità su qualsiasi tonalità scelta dall'utente (rosso, viola, verde, ecc.).
        val chipTextColor = when {
            customColor != null && isSelected -> Color.White
            isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }

        // Superficie interattiva di Material 3 con forma e colori dinamici
        Surface(
            onClick = {
                // Esegue un feedback aptico di conferma al tocco
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                // Esegue l'azione di click passata dall'esterno
                onClick()
            },
            modifier = modifier
                .run { if (height != null) height(height) else this } // Imposta l'altezza fissa solo se specificata
                .graphicsLayer {
                    // Applica l'effetto di scala calcolato da animateFloatAsState
                    scaleX = cardScale
                    scaleY = cardScale
                },
            shape = RoundedCornerShape(shapeRadius), // Arrotondamento degli angoli
            color = animatedBgColor,                // Colore di sfondo animato
            border = BorderStroke(width = animatedBorderWidth, color = animatedBorderColor) // Bordo animato
        ) {
            // Contenitore interno centrato per il testo e l'eventuale contenuto secondario
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                // 🧠 PREVENZIONE SOVRAPPOSIZIONE TESTO-ICONA:
                // Se è presente un elemento trailing (es. la matita di modifica in alto a destra),
                // isoliamo il testo applicando un padding bilanciato a destra e a sinistra (22.dp).
                // In questo modo AutoResizedText misura solo lo spazio libero a disposizione e riduce il font
                // senza mai sovrapporsi o compenetrarsi con l'icona!
                val sidePadding = if (trailingContent != null) 22.dp else 4.dp

                AutoResizedText(
                    text = text,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium, // Grassetto marcato se selezionato
                    style = textStyle,
                    color = chipTextColor,
                    modifier = Modifier.padding(start = sidePadding, end = sidePadding)
                )

                // Rendering opzionale dell'elemento in alto a destra se fornito dallo slot
                if (trailingContent != null) {
                    Box(modifier = Modifier.align(Alignment.TopEnd)) {
                        trailingContent()
                    }
                }
            }
        }
    }