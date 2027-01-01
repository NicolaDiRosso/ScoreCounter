    package com.n380.scorecounter.ui.common

    import android.graphics.Paint
    import android.graphics.Typeface
    import androidx.compose.animation.AnimatedVisibility
    import androidx.compose.animation.core.FastOutSlowInEasing
    import androidx.compose.animation.core.animateFloatAsState
    import androidx.compose.animation.core.tween
    import androidx.compose.animation.expandHorizontally
    import androidx.compose.animation.fadeIn
    import androidx.compose.animation.fadeOut
    import androidx.compose.animation.shrinkHorizontally
    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.Canvas
    import androidx.compose.foundation.background
    import androidx.compose.foundation.border
    import androidx.compose.foundation.clickable
    import androidx.compose.foundation.gestures.detectHorizontalDragGestures
    import androidx.compose.foundation.gestures.detectTapGestures
    import androidx.compose.foundation.horizontalScroll
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.rememberScrollState
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.material.icons.Icons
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
    import androidx.compose.ui.geometry.CornerRadius
    import androidx.compose.ui.geometry.Offset
    import androidx.compose.ui.geometry.Size
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.graphics.Path
    import androidx.compose.ui.graphics.StrokeCap
    import androidx.compose.ui.graphics.StrokeJoin
    import androidx.compose.ui.graphics.drawscope.Stroke
    import androidx.compose.ui.graphics.drawscope.clipRect
    import androidx.compose.ui.graphics.nativeCanvas
    import androidx.compose.ui.graphics.toArgb
    import androidx.compose.ui.graphics.vector.ImageVector
    import androidx.compose.ui.hapticfeedback.HapticFeedbackType
    import androidx.compose.ui.input.pointer.pointerInput
    import androidx.compose.ui.platform.LocalDensity
    import androidx.compose.ui.platform.LocalHapticFeedback
    import androidx.compose.ui.res.stringResource
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.text.style.TextDecoration
    import androidx.compose.ui.text.style.TextOverflow
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.sp
    import com.n380.scorecounter.R
    import com.n380.scorecounter.model.PlayerRecord
    import java.util.UUID
    import kotlin.math.ceil
    import kotlin.math.floor
    import kotlin.math.log10
    import kotlin.math.pow
    import kotlin.math.roundToInt

    // =====================================================================
    // SAVER PERSISTENTI PER ROTAZIONE SCHERMO (Configuration Change)
    // =====================================================================
    private val stringSetStateSaver = listSaver<MutableState<Set<String>>, String>(
        save = { it.value.toList() },
        restore = { mutableStateOf(it.toSet()) }
    )

    private val intSetStateSaver = listSaver<MutableState<Set<Int>>, Int>(
        save = { it.value.toList() },
        restore = { mutableStateOf(it.toSet()) }
    )

    /**
     * Calcola un asse Y con valori interi univoci ed equidistanti (es. 13, 14, 15, 16 invece di 13, 14, 15, 15, 16).
     * Restituisce `Triple(minimoMostrato, massimoMostrato, stepIntero)`.
     */
    private fun computeNiceYAxis(
        minScore: Int,
        maxScore: Int,
        maxSteps: Int
    ): Triple<Int, Int, Int> {
        val safeMaxSteps = maxSteps.coerceAtLeast(1)

        // Caso limite: tutti i punti visibili hanno lo stesso punteggio (linea piatta)
        if (minScore == maxScore) {
            return when {
                minScore == 0 && safeMaxSteps >= 2 -> Triple(0, 2, 1)
                minScore == 0 -> Triple(0, 1, 1)
                safeMaxSteps >= 2 -> Triple(minScore - 1, minScore + 1, 1)
                else -> Triple(minScore, minScore + 1, 1)
            }
        }

        val rawRange = maxScore - minScore
        val rawStep = ceil(rawRange.toDouble() / safeMaxSteps).toInt().coerceAtLeast(1)

        // Per step piccoli (1..5) mantiene il passo intero esatto:
        // es. 13..16 -> step 1 (13, 14, 15, 16), 0..2 -> step 1 (0, 1, 2), 0..16 -> step 4 (0, 4, 8, 12, 16).
        // Per step più grandi arrotonda a multipli puliti (1, 2, 5, 10 × 10^n).
        val niceStep = when {
            rawStep <= 5 -> rawStep
            else -> {
                val magnitude = 10.0.pow(floor(log10(rawStep.toDouble()))).toInt().coerceAtLeast(1)
                val normalized = rawStep.toDouble() / magnitude
                val niceNorm = when {
                    normalized <= 1.0 -> 1
                    normalized <= 2.0 -> 2
                    normalized <= 5.0 -> 5
                    else -> 10
                }
                (niceNorm * magnitude).coerceAtLeast(rawStep)
            }
        }

        val niceMin = floor(minScore.toDouble() / niceStep).toInt() * niceStep
        var niceMax = ceil(maxScore.toDouble() / niceStep).toInt() * niceStep
        if (niceMax <= niceMin) niceMax = niceMin + niceStep

        return Triple(niceMin, niceMax, niceStep)
    }

    // ====================================================================
    // 📊 COMPONENTE: GRAFICO INTERATTIVO (ScoreChart)
    // ====================================================================
    @Composable
    fun ScoreChart(
        players: List<PlayerRecord>,
        modifier: Modifier = Modifier,
        isDetailed: Boolean = false,
        durationSeconds: Long = 0L,
        showTimeZoom: Boolean = true,
        showExpandButton: Boolean = true,
        showLegend: Boolean = true,
        // Abilitato di default solo in vista dettagliata per non bloccare il tap di espansione nelle card compatte
        enableInspection: Boolean = isDetailed
    ) {
        val haptic = LocalHapticFeedback.current

        if (players.isEmpty()) return
        val validPlayers = players.filter { (it.scoreHistory ?: emptyList()).isNotEmpty() }
        if (validPlayers.isEmpty()) return

        val playerSignature = remember(validPlayers) { validPlayers.map { it.name } }
        val chartKey = rememberSaveable { UUID.randomUUID().toString() }

        DisposableEffect(chartKey) {
            ScoreChartFullscreenController.registerChart(chartKey)
            onDispose {
                ScoreChartFullscreenController.unregisterChart(chartKey)
            }
        }

        SideEffect {
            ScoreChartFullscreenController.tryAdoptIfOrphaned(chartKey, playerSignature)
        }

        val isFullscreenExpanded = ScoreChartFullscreenController.isMatchingActive(chartKey)

        ScoreChartContent(
            players = players,
            modifier = modifier,
            isDetailed = isDetailed,
            durationSeconds = durationSeconds,
            showTimeZoom = showTimeZoom,
            showLegend = showLegend,
            enableInspection = enableInspection,
            useSharedFullscreenState = false,
            topRightAction = if (showExpandButton) {
                {
                    ChartCornerActionButton(
                        icon = Icons.Filled.OpenInFull,
                        contentDescription = null,
                        isCompact = !isDetailed,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            ScoreChartFullscreenController.open(chartKey, playerSignature)
                        }
                    )
                }
            } else null
        )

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
    - 🎨 PULSANTE D'AZIONE PRIMARIO IN ALTO A DESTRA (ChartCornerActionButton)
     */
    @Composable
    internal fun ChartCornerActionButton(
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
    - Implementazione interna condivisa tra la vista normale e la vista fullscreen Landscape.
     */
    @Composable
    internal fun ScoreChartContent(
        players: List<PlayerRecord>,
        modifier: Modifier = Modifier,
        isDetailed: Boolean = false,
        durationSeconds: Long = 0L,
        showTimeZoom: Boolean = true,
        showLegend: Boolean = true,
        enableInspection: Boolean = isDetailed,
        useSharedFullscreenState: Boolean = false,
        topRightAction: (@Composable () -> Unit)? = null
    ) {
        val haptic = LocalHapticFeedback.current
        val density = LocalDensity.current

        val labelInizio = stringResource(R.string.label_chart_inizio)
        val labelMeta = stringResource(R.string.label_chart_meta)
        val labelFine = stringResource(R.string.label_chart_fine)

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

        // Stato dell'istante selezionato con tap/drag sul grafico (null = nessuna barra verticale attiva)
        var localSelectedTurnIndex by rememberSaveable {
            mutableStateOf<Int?>(null)
        }
        val selectedTurnIndex = if (useSharedFullscreenState) {
            ScoreChartFullscreenController.selectedTurnIndex
        } else {
            localSelectedTurnIndex
        }
        val updateSelectedTurnIndex: (Int?) -> Unit = { updated ->
            if (useSharedFullscreenState) {
                ScoreChartFullscreenController.selectedTurnIndex = updated
            } else {
                localSelectedTurnIndex = updated
            }
        }

        if (players.isEmpty()) return
        val validPlayers = players.filter { (it.scoreHistory ?: emptyList()).isNotEmpty() }
        if (validPlayers.isEmpty()) return

        val visiblePlayers = validPlayers.filter { !hiddenPlayers.contains(it.name) }

        val maxTurnCount = visiblePlayers.mapNotNull { it.scoreHistory?.size }.maxOrNull() ?: 1
        val maxTurnIndex = (maxTurnCount - 1).coerceAtLeast(1).toFloat()

        val (targetStartTurn, targetEndTurn) = if (selectedQuarters.isEmpty()) {
            Pair(0f, maxTurnIndex)
        } else {
            val minQ = selectedQuarters.minOrNull() ?: 1
            val maxQ = selectedQuarters.maxOrNull() ?: 4
            val startFraction = (minQ - 1) * 0.25f
            val endFraction = maxQ * 0.25f
            Pair(maxTurnIndex * startFraction, maxTurnIndex * endFraction)
        }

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

        // Usa floor/ceil così eventuali frazioni di quadrante includono gli estremi reali dei segmenti visibili
        val sliceStartIdx = floor(targetStartTurn.toDouble()).toInt().coerceIn(0, maxTurnIndex.toInt())
        val sliceEndIdx = ceil(targetEndTurn.toDouble()).toInt().coerceIn(sliceStartIdx, maxTurnIndex.toInt())

        // Pulisce la barra verticale se il cambio quadrante esclude l'istante selezionato o spariscono le linee visibili
        LaunchedEffect(sliceStartIdx, sliceEndIdx, visiblePlayers.isEmpty(), enableInspection) {
            if (!enableInspection || visiblePlayers.isEmpty()) {
                if (selectedTurnIndex != null) updateSelectedTurnIndex(null)
            } else if (selectedTurnIndex != null && (selectedTurnIndex < sliceStartIdx || selectedTurnIndex > sliceEndIdx)) {
                updateSelectedTurnIndex(null)
            }
        }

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

        // Asse Y intero pulito senza valori duplicati e perfettamente allineato ai punti del grafico
        val maxYSteps = if (isDetailed) 4 else 2
        val (displayMinScore, displayMaxScore, yAxisStep) = remember(targetMinScore, targetMaxScore, maxYSteps) {
            computeNiceYAxis(targetMinScore, targetMaxScore, maxYSteps)
        }
        val yAxisTicks = remember(displayMinScore, displayMaxScore, yAxisStep) {
            generateSequence(displayMinScore) { it + yAxisStep }
                .takeWhile { it <= displayMaxScore }
                .toList()
        }

        val animMaxScore by animateFloatAsState(
            targetValue = displayMaxScore.toFloat(),
            animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
            label = "animMaxScore"
        )
        val animMinScore by animateFloatAsState(
            targetValue = displayMinScore.toFloat(),
            animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
            label = "animMinScore"
        )

        val primaryColor = MaterialTheme.colorScheme.primary
        val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
        val surfaceColor = MaterialTheme.colorScheme.background
        val nativeAdaptiveTextColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
        val nativeOnPrimaryColor = onPrimaryColor.toArgb()
        val adaptiveGridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDetailed) 0.2f else 0.1f)
        val adaptiveTickColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)

        // Padding calcolato dinamicamente sulle etichette reali e condiviso tra Canvas e gesture detector
        val axisTextSizePx = with(density) { (if (isDetailed) 11.5.sp else 9.sp).toPx() }
        val axisPaint = remember(axisTextSizePx, nativeAdaptiveTextColor) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = nativeAdaptiveTextColor
                textSize = axisTextSizePx
                typeface = Typeface.DEFAULT_BOLD
                fontFeatureSettings = "tnum"
            }
        }
        val widestYLabel = remember(displayMinScore, displayMaxScore) {
            listOf(displayMinScore.toString(), displayMaxScore.toString()).maxByOrNull { it.length } ?: "0"
        }
        val padLeftPx = remember(widestYLabel, axisTextSizePx, isDetailed, density) {
            val labelWidth = axisPaint.measureText(widestYLabel)
            val gap = with(density) { (if (isDetailed) 8.dp else 5.dp).toPx() }
            val minPad = with(density) { (if (isDetailed) 26.dp else 18.dp).toPx() }
            (labelWidth + gap).coerceAtLeast(minPad)
        }
        val sampleEndXLabel = if (durationSeconds > 0L) formatTime(durationSeconds) else labelFine
        val padRightPx = remember(sampleEndXLabel, axisTextSizePx, isDetailed, density) {
            val halfLabelW = axisPaint.measureText(sampleEndXLabel) / 2f
            val extra = with(density) { (if (isDetailed) 6.dp else 4.dp).toPx() }
            val minPad = with(density) { (if (isDetailed) 20.dp else 12.dp).toPx() }
            (halfLabelW + extra).coerceAtLeast(minPad)
        }
        // Spazio superiore extra in modalità interattiva per la pillola orario sopra la barra verticale
        val padYTopPx = with(density) {
            when {
                isDetailed && enableInspection -> 28.dp.toPx()
                isDetailed -> 14.dp.toPx()
                else -> 6.dp.toPx()
            }
        }
        val padYBottomPx = with(density) { (if (isDetailed) 28.dp else 20.dp).toPx() }

        // Riferimenti aggiornati per evitare la cancellazione dei gesture pointerInput durante le animazioni
        val currentStartTurn by rememberUpdatedState(targetStartTurn)
        val currentEndTurn by rememberUpdatedState(targetEndTurn)
        val currentMaxTurnIndex by rememberUpdatedState(maxTurnIndex)
        val currentPadLeft by rememberUpdatedState(padLeftPx)
        val currentPadRight by rememberUpdatedState(padRightPx)
        val currentSelectedTurn by rememberUpdatedState(selectedTurnIndex)
        val currentUpdateSelectedTurn by rememberUpdatedState(updateSelectedTurnIndex)

        val resolveTurnFromX: (Float, Float) -> Int = { xPx, canvasWidthPx ->
            val drawW = (canvasWidthPx - currentPadLeft - currentPadRight).coerceAtLeast(1f)
            val fraction = ((xPx - currentPadLeft) / drawW).coerceIn(0f, 1f)
            val rawTurn = currentStartTurn + fraction * (currentEndTurn - currentStartTurn)
            val maxIdx = currentMaxTurnIndex.toInt()
            val minValid = ceil(currentStartTurn.toDouble()).toInt().coerceIn(0, maxIdx)
            val maxValid = floor(currentEndTurn.toDouble()).toInt().coerceIn(minValid, maxIdx)
            rawTurn.roundToInt().coerceIn(minValid, maxValid)
        }

        val pillTextSizePx = with(density) { 10.5.sp.toPx() }
        val pillPaint = remember(pillTextSizePx, nativeOnPrimaryColor) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = nativeOnPrimaryColor
                textSize = pillTextSizePx
                textAlign = Paint.Align.CENTER
                typeface = Typeface.DEFAULT_BOLD
                fontFeatureSettings = "tnum"
            }
        }

        Column(modifier = modifier) {

            val showQuarterBar = isDetailed && showTimeZoom
            if (showQuarterBar || (isDetailed && topRightAction != null)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = if (showQuarterBar) {
                        Arrangement.spacedBy(8.dp)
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

                        val onQuarterClick: (Int) -> Unit = { q ->
                            if (q == 0) {
                                updateSelectedQuarters(emptySet())
                            } else {
                                val newSet = if (selectedQuarters.contains(q)) {
                                    selectedQuarters - q
                                } else {
                                    selectedQuarters + q
                                }
                                updateSelectedQuarters(if (newSet.size >= 4) emptySet() else newSet)
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp),
                            shape = RoundedCornerShape(15.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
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
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 2.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (topRightAction != null) {
                        topRightAction()
                    }
                }
            }

            // Modifier interattivo per tap e trascinamento orizzontale (lascia libero lo scroll verticale del genitore)
            val inspectionModifier = if (enableInspection && visiblePlayers.isNotEmpty()) {
                Modifier
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val tappedTurn = resolveTurnFromX(offset.x, size.width.toFloat())
                            val nextTurn = if (currentSelectedTurn == tappedTurn) null else tappedTurn
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            currentUpdateSelectedTurn(nextTurn)
                        }
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                val turn = resolveTurnFromX(offset.x, size.width.toFloat())
                                if (turn != currentSelectedTurn) {
                                    currentUpdateSelectedTurn(turn)
                                }
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val turn = resolveTurnFromX(change.position.x, size.width.toFloat())
                                if (turn != currentSelectedTurn) {
                                    currentUpdateSelectedTurn(turn)
                                }
                            }
                        )
                    }
            } else {
                Modifier
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(inspectionModifier)
                ) {
                    val drawW = (size.width - padLeftPx - padRightPx).coerceAtLeast(1f)
                    val drawH = (size.height - padYTopPx - padYBottomPx).coerceAtLeast(1f)

                    val yRange = (animMaxScore - animMinScore).coerceAtLeast(1f)
                    val turnSpan = (animEndTurn - animStartTurn).coerceAtLeast(0.001f)

                    // 1. Griglia ed etichette intere dell'asse Y posizionate sul valore reale del tick
                    axisPaint.textAlign = Paint.Align.RIGHT
                    val yFontMetrics = axisPaint.fontMetrics
                    val yTextCenterShift = -(yFontMetrics.ascent + yFontMetrics.descent) / 2f
                    val yLabelGapPx = if (isDetailed) 8.dp.toPx() else 5.dp.toPx()

                    yAxisTicks.forEach { tickValue ->
                        val normY = (tickValue.toFloat() - animMinScore) / yRange
                        val y = padYTopPx + drawH - (normY * drawH)

                        // Evita sovrapposizioni sull'asse X durante la transizione fluida dello zoom
                        if (y in (padYTopPx - 2f)..(padYTopPx + drawH + 2f)) {
                            drawLine(
                                color = adaptiveGridColor,
                                start = Offset(padLeftPx, y),
                                end = Offset(padLeftPx + drawW, y),
                                strokeWidth = if (isDetailed) 2f else 1f
                            )

                            drawContext.canvas.nativeCanvas.drawText(
                                tickValue.toString(),
                                padLeftPx - yLabelGapPx,
                                y + yTextCenterShift,
                                axisPaint
                            )
                        }
                    }

                    // 2. Griglia ed etichette temporali dell'asse X
                    axisPaint.textAlign = Paint.Align.CENTER
                    val xSteps = if (isDetailed) 4 else 2
                    val tickHeightPx = if (isDetailed) 5.dp.toPx() else 3.dp.toPx()
                    val xTextBaseline = size.height - padYBottomPx + tickHeightPx - axisPaint.fontMetrics.ascent + (if (isDetailed) 2.dp.toPx() else 1.dp.toPx())

                    for (i in 0..xSteps) {
                        val xPos = padLeftPx + i * (drawW / xSteps)

                        drawLine(
                            color = adaptiveGridColor,
                            start = Offset(xPos, padYTopPx),
                            end = Offset(xPos, padYTopPx + drawH),
                            strokeWidth = if (isDetailed) 2f else 1f
                        )
                        drawLine(
                            color = adaptiveTickColor,
                            start = Offset(xPos, size.height - padYBottomPx),
                            end = Offset(xPos, size.height - padYBottomPx + tickHeightPx),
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
                        drawContext.canvas.nativeCanvas.drawText(label, xPos, xTextBaseline, axisPaint)
                    }

                    // 3. Fascia verticale di selezione (sotto le curve così i punti restano in primo piano)
                    val inspectedTurn = if (enableInspection) selectedTurnIndex else null
                    val selectedX = if (inspectedTurn != null && visiblePlayers.isNotEmpty()) {
                        val normX = (inspectedTurn.toFloat() - animStartTurn) / turnSpan
                        padLeftPx + (normX * drawW)
                    } else null

                    if (selectedX != null && selectedX in (padLeftPx - 2f)..(padLeftPx + drawW + 2f)) {
                        val approxTurnWidth = drawW / turnSpan.coerceAtLeast(1f)
                        val bandWidth = (approxTurnWidth * 0.6f).coerceIn(12.dp.toPx(), 26.dp.toPx())
                        val bandLeft = (selectedX - bandWidth / 2f).coerceAtLeast(padLeftPx - bandWidth / 2f)

                        drawRoundRect(
                            color = primaryColor.copy(alpha = 0.18f),
                            topLeft = Offset(bandLeft, padYTopPx),
                            size = Size(bandWidth, drawH),
                            cornerRadius = CornerRadius(bandWidth / 2f, bandWidth / 2f)
                        )
                        drawLine(
                            color = primaryColor.copy(alpha = 0.65f),
                            start = Offset(selectedX, padYTopPx),
                            end = Offset(selectedX, padYTopPx + drawH),
                            strokeWidth = 1.5.dp.toPx()
                        )
                    }

                    // 4. Curve dei giocatori e punti base (ritagliati dentro l'area del grafico)
                    val strokeBleed = if (isDetailed) 4.dp.toPx() else 2.dp.toPx()
                    clipRect(
                        left = padLeftPx - strokeBleed,
                        top = padYTopPx - strokeBleed,
                        right = padLeftPx + drawW + strokeBleed,
                        bottom = padYTopPx + drawH + strokeBleed
                    ) {
                        visiblePlayers.forEach { player ->
                            val color = Color(player.color)
                            val path = Path()
                            val history = player.scoreHistory ?: emptyList()

                            if (history.isNotEmpty()) {
                                val points = history.mapIndexed { turn, score ->
                                    val normX = (turn.toFloat() - animStartTurn) / turnSpan
                                    val x = padLeftPx + (normX * drawW)

                                    val normY = (score.toFloat() - animMinScore) / yRange
                                    val y = padYTopPx + drawH - (normY * drawH)

                                    Offset(x, y)
                                }

                                if (points.isNotEmpty()) {
                                    path.moveTo(points[0].x, points[0].y)

                                    if (points.size == 1) {
                                        val radius = if (isDetailed) 4.dp.toPx() else 2.dp.toPx()
                                        drawCircle(color, radius, points[0])
                                    } else {
                                        for (i in 0 until points.size - 1) {
                                            val p1 = points[i]
                                            val p2 = points[i + 1]
                                            val dx = p2.x - p1.x
                                            val controlPoint1 = Offset(p1.x + dx / 2f, p1.y)
                                            val controlPoint2 = Offset(p1.x + dx / 2f, p2.y)

                                            path.cubicTo(
                                                controlPoint1.x, controlPoint1.y,
                                                controlPoint2.x, controlPoint2.y,
                                                p2.x, p2.y
                                            )
                                        }

                                        points.forEach { pt ->
                                            if (pt.x in (padLeftPx - 10f)..(padLeftPx + drawW + 10f)) {
                                                val radius = if (isDetailed) 3.dp.toPx() else 1.5.dp.toPx()
                                                drawCircle(color, radius, pt)
                                            }
                                        }
                                    }
                                }
                            }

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

                    // 5. Marker evidenziati e pillola orario dell'istante selezionato (fuori dal clipRect per evitare tagli)
                    if (inspectedTurn != null && selectedX != null && selectedX in (padLeftPx - 2f)..(padLeftPx + drawW + 2f)) {
                        val outerRadius = 6.5.dp.toPx()
                        val innerRadius = 4.5.dp.toPx()

                        visiblePlayers.forEach { player ->
                            val history = player.scoreHistory ?: emptyList()
                            if (inspectedTurn in history.indices) {
                                val score = history[inspectedTurn]
                                val normY = (score.toFloat() - animMinScore) / yRange
                                val ptY = padYTopPx + drawH - (normY * drawH)
                                val center = Offset(selectedX, ptY)

                                // Bordo del colore sfondo per far staccare il pallino anche quando più curve si incrociano
                                drawCircle(color = surfaceColor, radius = outerRadius, center = center)
                                drawCircle(color = Color(player.color), radius = innerRadius, center = center)
                            }
                        }

                        val pillLabel = if (durationSeconds > 0L) {
                            val secAtTurn = (durationSeconds.toFloat() * (inspectedTurn.toFloat() / maxTurnIndex)).toLong()
                            formatTime(secAtTurn)
                        } else {
                            when (inspectedTurn) {
                                0 -> labelInizio
                                maxTurnIndex.toInt() -> labelFine
                                else -> "$inspectedTurn/${maxTurnIndex.toInt()}"
                            }
                        }

                        val pillHPad = 8.dp.toPx()
                        val pillHeight = 20.dp.toPx()
                        val pillTop = 2.dp.toPx()
                        val pillWidth = pillPaint.measureText(pillLabel) + pillHPad * 2f
                        val pillLeft = (selectedX - pillWidth / 2f)
                            .coerceIn(padLeftPx, (padLeftPx + drawW - pillWidth).coerceAtLeast(padLeftPx))

                        drawRoundRect(
                            color = primaryColor,
                            topLeft = Offset(pillLeft, pillTop),
                            size = Size(pillWidth, pillHeight),
                            cornerRadius = CornerRadius(pillHeight / 2f, pillHeight / 2f)
                        )

                        val fm = pillPaint.fontMetrics
                        val textBaseline = pillTop + (pillHeight / 2f) - (fm.ascent + fm.descent) / 2f
                        drawContext.canvas.nativeCanvas.drawText(
                            pillLabel,
                            pillLeft + pillWidth / 2f,
                            textBaseline,
                            pillPaint
                        )
                    }
                }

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

            // Legenda interattiva dei partecipanti (disattivabile per l'export grafico statico)
            if (showLegend) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (isDetailed) 4.dp else 2.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.Center
                ) {
                    validPlayers.forEach { player ->
                        val isHidden = hiddenPlayers.contains(player.name)
                        val inspectedScore = if (enableInspection && selectedTurnIndex != null) {
                            val h = player.scoreHistory ?: emptyList()
                            if (selectedTurnIndex < h.size) h[selectedTurnIndex] else h.lastOrNull()
                        } else null

                        // Memorizza l'ultimo valore valido per evitare flash vuoti durante la chiusura animata del badge
                        val lastValidScore = remember(player.name) { mutableStateOf<Int?>(null) }
                        SideEffect {
                            if (inspectedScore != null) {
                                lastValidScore.value = inspectedScore
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .padding(end = 10.dp, bottom = 4.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    if (isHidden) Color.Transparent
                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isHidden) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    updateHiddenPlayers(
                                        if (isHidden) {
                                            hiddenPlayers - player.name
                                        } else {
                                            hiddenPlayers + player.name
                                        }
                                    )
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isDetailed) 14.dp else 10.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(player.color))
                                    .let { modificatore ->
                                        if (isHidden) modificatore.alpha(0.4f) else modificatore
                                    }
                            )

                            Text(
                                text = player.name,
                                style = if (isDetailed) MaterialTheme.typography.bodySmall else MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 6.dp),
                                color = if (isHidden) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                else MaterialTheme.colorScheme.primary,
                                textDecoration = if (isHidden) TextDecoration.LineThrough else null
                            )

                            // Punteggio istantaneo del giocatore all'istante selezionato sulla barra verticale
                            AnimatedVisibility(
                                visible = inspectedScore != null && !isHidden,
                                enter = fadeIn(tween(150)) + expandHorizontally(tween(180)),
                                exit = fadeOut(tween(120)) + shrinkHorizontally(tween(150))
                            ) {
                                Text(
                                    text = (inspectedScore ?: lastValidScore.value)?.toString().orEmpty(),
                                    style = (if (isDetailed) MaterialTheme.typography.bodySmall else MaterialTheme.typography.labelSmall).copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier
                                        .padding(start = 6.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.primary)
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }