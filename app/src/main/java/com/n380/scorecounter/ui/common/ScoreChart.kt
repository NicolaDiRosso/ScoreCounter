package com.n380.scorecounter.ui.common

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.n380.scorecounter.R
import com.n380.scorecounter.model.PlayerRecord
import java.util.UUID
import kotlin.math.roundToInt

// ====================================================================
// SAVER PERSISTENTI PER ROTAZIONE SCHERMO (Configuration Change)
// ====================================================================
private val stringSetStateSaver = listSaver<MutableState<Set<String>>, String>(
    save = { it.value.toList() },
    restore = { mutableStateOf(it.toSet()) }
)

private val intSetStateSaver = listSaver<MutableState<Set<Int>>, Int>(
    save = { it.value.toList() },
    restore = { mutableStateOf(it.toSet()) }
)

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
    showLegend: Boolean = true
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
 * 🎨 PULSANTE D'AZIONE PRIMARIO IN ALTO A DESTRA (ChartCornerActionButton)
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
 * Implementazione interna condivisa tra la vista normale e la vista fullscreen Landscape.
 */
@Composable
internal fun ScoreChartContent(
    players: List<PlayerRecord>,
    modifier: Modifier = Modifier,
    isDetailed: Boolean = false,
    durationSeconds: Long = 0L,
    showTimeZoom: Boolean = true,
    showLegend: Boolean = true,
    useSharedFullscreenState: Boolean = false,
    topRightAction: (@Composable () -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current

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

    val nativeAdaptiveTextColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val adaptiveGridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDetailed) 0.2f else 0.1f)
    val adaptiveTickColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)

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

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {

                val padYTop = if (isDetailed) 14.dp.toPx() else 6.dp.toPx()
                val padYBottom = if (isDetailed) 32.dp.toPx() else 20.dp.toPx()
                val padX = if (isDetailed) 20.dp.toPx() else 12.dp.toPx()

                val drawW = (size.width - padX * 2).coerceAtLeast(1f)
                val drawH = (size.height - padYTop - padYBottom).coerceAtLeast(1f)

                val yRange = (animMaxScore - animMinScore).coerceAtLeast(1f)
                val turnSpan = (animEndTurn - animStartTurn).coerceAtLeast(0.001f)

                val textPaint = Paint().apply {
                    color = nativeAdaptiveTextColor
                    textSize = if (isDetailed) 32f else 22f
                    textAlign = Paint.Align.RIGHT
                    typeface = Typeface.DEFAULT_BOLD
                }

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
                            val points = history.mapIndexed { turn, score ->
                                val normX = (turn.toFloat() - animStartTurn) / turnSpan
                                val x = padX + (normX * drawW)

                                val normY = (score.toFloat() - animMinScore) / yRange
                                val y = padYTop + drawH - (normY * drawH)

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
                                        if (pt.x in (padX - 10f)..(padX + drawW + 10f)) {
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
                    }
                }
            }
        }
    }
}