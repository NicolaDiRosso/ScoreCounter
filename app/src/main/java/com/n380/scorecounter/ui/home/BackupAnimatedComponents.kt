package com.n380.scorecounter.ui.home

// ====================================================================
// 1. AREA IMPORTAZIONI E LIBRERIE
// ====================================================================
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlin.math.PI
import kotlin.math.sin

/**
 * ====================================================================
 * ANIMAZIONE 1: ESPORTA SALVATAGGI (Ponte Connesso + Compressione .JSON)
 * ====================================================================
 * Coreografia continua senza spazi staccati:
 * - Un ponte tonale Material You si innesta fisicamente sotto entrambi i
 *   riquadri laterali (`Storage` e `.JSON`), eliminando ogni vuoto;
 * - Sullo sfondo del ponte scorrono tre micro-aeroplanini watermark come
 *   easter egg;
 * - Due convogli sfalsati di 3 schede dati emergono dall'archivio app e
 *   si comprimono prima di entrare nel file `.JSON` a destra.
 */
@Composable
internal fun BackupExportFlowAnimation(
    compact: Boolean = false,
    isTablet: Boolean = false,
    modifier: Modifier = Modifier
) {
    val outlineColor = MaterialTheme.colorScheme.outline

    // Ciclo continuo fluido; ogni mezzo ciclo (0.5f) parte un nuovo convoglio
    val infiniteTransition = rememberInfiniteTransition(label = "export_compression_flow")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "export_compression_progress"
    )

    val batchPhase = (progress * 2f) % 1f

    val sourcePulse = if (batchPhase < 0.32f) {
        sin((batchPhase / 0.32f) * PI).toFloat()
    } else {
        0f
    }

    val arrivalPulse = if (batchPhase > 0.64f) {
        sin(((batchPhase - 0.64f) / 0.36f) * PI).toFloat()
    } else {
        0f
    }

    val containerHeight: Dp = when {
        isTablet -> 114.dp
        compact -> 60.dp
        else -> 86.dp
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(containerHeight),
        shape = RoundedCornerShape(if (compact) 14.dp else 18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, outlineColor.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isTablet) 20.dp else if (compact) 10.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // NODO SINISTRO (zIndex 2f): Archivio locale dell'app
            AppStorageNode(
                pulse = sourcePulse,
                showRestoredCheck = false,
                checkPulse = 0f,
                compact = compact,
                isTablet = isTablet,
                modifier = Modifier.zIndex(2f)
            )

            // PONTE CENTRALE CONNESSO (zIndex 1f): Innesto diretto sotto i due nodi
            ConnectedTransferBridge(
                progress = progress,
                isDecompressing = false,
                compact = compact,
                isTablet = isTablet,
                modifier = Modifier
                    .weight(1f)
                    .zIndex(1f)
            )

            // NODO DESTRO (zIndex 2f): Badge unificato `.JSON`
            BackupJsonFileNode(
                pulse = arrivalPulse,
                compact = compact,
                isTablet = isTablet,
                modifier = Modifier.zIndex(2f)
            )
        }
    }
}

/**
 * ====================================================================
 * ANIMAZIONE 2: IMPORTA SALVATAGGI (Ponte Connesso + Decompressione)
 * ====================================================================
 * Coreografia speculare continua:
 * - Dal badge `.JSON` a sinistra due gruppi sfalsati di schede entrano
 *   nel ponte centrale in formato compatto;
 * - Attraversando il ponte si decomprimono aprendosi in 3 schede dati
 *   prima di rientrare direttamente nell'archivio dell'app a destra.
 */
@Composable
internal fun BackupImportFlowAnimation(
    compact: Boolean = false,
    isTablet: Boolean = false,
    modifier: Modifier = Modifier
) {
    val outlineColor = MaterialTheme.colorScheme.outline

    val infiniteTransition = rememberInfiniteTransition(label = "import_decompression_flow")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "import_decompression_progress"
    )

    val batchPhase = (progress * 2f) % 1f

    val sourcePulse = if (batchPhase < 0.32f) {
        sin((batchPhase / 0.32f) * PI).toFloat()
    } else {
        0f
    }

    val arrivalPulse = if (batchPhase > 0.64f) {
        sin(((batchPhase - 0.64f) / 0.36f) * PI).toFloat()
    } else {
        0f
    }

    val containerHeight: Dp = when {
        isTablet -> 114.dp
        compact -> 60.dp
        else -> 86.dp
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(containerHeight),
        shape = RoundedCornerShape(if (compact) 14.dp else 18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, outlineColor.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isTablet) 20.dp else if (compact) 10.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // NODO SINISTRO (zIndex 2f): Badge unificato `.JSON`
            BackupJsonFileNode(
                pulse = sourcePulse,
                compact = compact,
                isTablet = isTablet,
                modifier = Modifier.zIndex(2f)
            )

            // PONTE CENTRALE CONNESSO (zIndex 1f): Decompressione continua
            ConnectedTransferBridge(
                progress = progress,
                isDecompressing = true,
                compact = compact,
                isTablet = isTablet,
                modifier = Modifier
                    .weight(1f)
                    .zIndex(1f)
            )

            // NODO DESTRO (zIndex 2f): Archivio app con spunta di conferma ripristino
            AppStorageNode(
                pulse = arrivalPulse,
                showRestoredCheck = true,
                checkPulse = arrivalPulse,
                compact = compact,
                isTablet = isTablet,
                modifier = Modifier.zIndex(2f)
            )
        }
    }
}

/**
 * ====================================================================
 * NODO ARCHIVIO APP (Identico per Esportazione e Importazione)
 * ====================================================================
 */
@Composable
private fun AppStorageNode(
    pulse: Float,
    showRestoredCheck: Boolean,
    checkPulse: Float,
    compact: Boolean,
    isTablet: Boolean,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val onPrimaryContainer = MaterialTheme.colorScheme.onPrimaryContainer

    val boxSize = if (isTablet) 64.dp else if (compact) 42.dp else 52.dp
    val cornerRadius = if (compact) 12.dp else 15.dp

    Box(
        modifier = modifier.size(boxSize),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = 1f + (0.06f * pulse)
                    scaleX = s
                    scaleY = s
                }
                .clip(RoundedCornerShape(cornerRadius))
                .background(primaryContainer)
                .border(
                    width = (1f + (0.8f * pulse)).dp,
                    color = primaryColor.copy(alpha = 0.32f + (0.45f * pulse)),
                    shape = RoundedCornerShape(cornerRadius)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Storage,
                contentDescription = null,
                tint = onPrimaryContainer,
                modifier = Modifier.size(if (isTablet) 28.dp else if (compact) 19.dp else 24.dp)
            )
        }

        // Badge circolare con spunta di conferma durante l'importazione
        if (showRestoredCheck) {
            val checkScale = 0.94f + (0.14f * checkPulse)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 3.dp, y = (-3).dp)
                    .size(if (isTablet) 22.dp else if (compact) 15.dp else 18.dp)
                    .graphicsLayer {
                        scaleX = checkScale
                        scaleY = checkScale
                    }
                    .clip(CircleShape)
                    .background(primaryColor)
                    .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(if (isTablet) 13.dp else if (compact) 9.dp else 11.dp)
                )
            }
        }
    }
}

/**
 * ====================================================================
 * NODO UNIFICATO FILE .JSON (Identico per Esportazione e Importazione)
 * ====================================================================
 */
@Composable
private fun BackupJsonFileNode(
    pulse: Float,
    compact: Boolean,
    isTablet: Boolean,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryContainer = MaterialTheme.colorScheme.secondaryContainer
    val onSecondaryContainer = MaterialTheme.colorScheme.onSecondaryContainer

    val nodeWidth = if (isTablet) 64.dp else if (compact) 46.dp else 54.dp
    val nodeHeight = if (isTablet) 64.dp else if (compact) 42.dp else 52.dp
    val cornerRadius = if (compact) 12.dp else 15.dp

    Column(
        modifier = modifier
            .size(width = nodeWidth, height = nodeHeight)
            .graphicsLayer {
                val scale = 1f + (0.06f * pulse)
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(cornerRadius))
            .background(secondaryContainer)
            .border(
                width = (1f + (0.8f * pulse)).dp,
                color = primaryColor.copy(alpha = 0.30f + (0.45f * pulse)),
                shape = RoundedCornerShape(cornerRadius)
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Filled.FolderZip,
            contentDescription = null,
            tint = onSecondaryContainer,
            modifier = Modifier.size(if (isTablet) 23.dp else if (compact) 15.dp else 19.dp)
        )
        Spacer(Modifier.height(if (compact) 1.dp else 2.dp))
        Text(
            text = ".JSON",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = if (isTablet) 10.sp else if (compact) 8.sp else 9.sp,
                lineHeight = if (isTablet) 11.sp else if (compact) 9.sp else 10.sp,
                letterSpacing = 0.4.sp
            ),
            fontWeight = FontWeight.Black,
            color = onSecondaryContainer
        )
    }
}

/**
 * ====================================================================
 * PONTE CONTINUO ANCORATO + EASTER EGG AEROPLANINI + DOPPIA ONDA SCHEDE
 * ====================================================================
 * Si estende leggermente sotto i due riquadri laterali tramite `layout`
 * in modo da creare un collegamento architettonico continuo privo di
 * bordi sospesi:
 * 1. Sfondo tonale Material You + binari guida tratteggiati;
 * 2. Tre piccoli aeroplanini a freccia (`✈️`) sullo sfondo come easter egg;
 * 3. Doppio convoglio sfalsato di 3 schede dati che scorre da un nodo all'altro.
 */
@Composable
private fun ConnectedTransferBridge(
    progress: Float,
    isDecompressing: Boolean,
    compact: Boolean,
    isTablet: Boolean,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val outlineColor = MaterialTheme.colorScheme.outline

    // Altezza leggermente rientrata rispetto ai nodi laterali (52dp -> 46dp)
    // per innestarsi con eleganza sotto entrambi i riquadri
    val bridgeHeight = if (isTablet) 58.dp else if (compact) 38.dp else 46.dp
    val sideOverlap = if (isTablet) 12.dp else if (compact) 8.dp else 10.dp

    val cardWidth = if (isTablet) 42.dp else if (compact) 25.dp else 32.dp
    val cardHeight = if (isTablet) 17.dp else if (compact) 10.dp else 13.dp
    val maxSpreadY = if (isTablet) 17.dp else if (compact) 10.dp else 13.5.dp

    BoxWithConstraints(
        modifier = modifier
            .height(bridgeHeight)
            // Estende il ponte sotto i due nodi adiacenti (zIndex 2f) eliminando ogni gap
            .layout { measurable, constraints ->
                val overlapPx = sideOverlap.roundToPx()
                val expandedWidth = constraints.maxWidth + (overlapPx * 2)
                val placeable = measurable.measure(
                    constraints.copy(
                        minWidth = expandedWidth,
                        maxWidth = expandedWidth
                    )
                )
                layout(constraints.maxWidth, placeable.height) {
                    placeable.placeRelative(x = -overlapPx, y = 0)
                }
            }
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        surfaceColor.copy(alpha = 0.72f),
                        surfaceColor.copy(alpha = 0.90f),
                        surfaceColor.copy(alpha = 0.72f)
                    )
                )
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        // SFONDO DEL PONTE: Bordi superiore/inferiore, corsie tratteggiate ed easter egg aeroplani
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerY = size.height / 2f
            val overlapPx = sideOverlap.toPx()
            val visibleStart = overlapPx
            val visibleEnd = (size.width - overlapPx).coerceAtLeast(visibleStart + 4f)
            val borderStroke = 1.dp.toPx()

            // Pareti superiore e inferiore del ponte che collegano i due riquadri
            drawLine(
                color = outlineColor.copy(alpha = 0.28f),
                start = Offset(0f, borderStroke / 2f),
                end = Offset(size.width, borderStroke / 2f),
                strokeWidth = borderStroke
            )
            drawLine(
                color = outlineColor.copy(alpha = 0.28f),
                start = Offset(0f, size.height - borderStroke / 2f),
                end = Offset(size.width, size.height - borderStroke / 2f),
                strokeWidth = borderStroke
            )

            // Tre sottili corsie guida tratteggiate lungo la parte visibile del ponte
            val laneOffset = maxSpreadY.toPx() * 0.85f
            val dashEffect = PathEffect.dashPathEffect(
                intervals = floatArrayOf(4.dp.toPx(), 5.dp.toPx()),
                phase = 0f
            )
            listOf(-laneOffset, 0f, laneOffset).forEachIndexed { idx, yOff ->
                drawLine(
                    color = outlineColor.copy(alpha = if (idx == 1) 0.16f else 0.10f),
                    start = Offset(visibleStart + 4.dp.toPx(), centerY + yOff),
                    end = Offset(visibleEnd - 4.dp.toPx(), centerY + yOff),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = dashEffect
                )
            }

            // EASTER EGG: Tre piccoli aeroplanini a freccia rivolti verso destra
            val planeFractions = listOf(0.28f, 0.50f, 0.72f)
            val planeLength = if (isTablet) 19.dp.toPx() else if (compact) 12.dp.toPx() else 15.dp.toPx()
            val planeSpan = planeLength * 0.92f

            planeFractions.forEach { frac ->
                val cx = visibleStart + ((visibleEnd - visibleStart) * frac)
                val halfL = planeLength / 2f
                val halfW = planeSpan / 2f

                // Sagoma vettoriale pulita di un aeroplano con ali a freccia e impennaggio
                val planePath = Path().apply {
                    // Muso
                    moveTo(cx + halfL, centerY)
                    // Lato superiore fusoliera -> radice ala
                    lineTo(cx + planeLength * 0.13f, centerY - planeLength * 0.075f)
                    // Ala superiore a freccia
                    lineTo(cx - planeLength * 0.14f, centerY - halfW)
                    lineTo(cx - planeLength * 0.24f, centerY - halfW)
                    lineTo(cx - planeLength * 0.08f, centerY - planeLength * 0.075f)
                    // Coda superiore -> stabilizzatore
                    lineTo(cx - planeLength * 0.34f, centerY - planeLength * 0.055f)
                    lineTo(cx - planeLength * 0.47f, centerY - halfW * 0.44f)
                    lineTo(cx - halfL, centerY - halfW * 0.44f)
                    lineTo(cx - planeLength * 0.43f, centerY)
                    // Impennaggio inferiore (simmetrico)
                    lineTo(cx - halfL, centerY + halfW * 0.44f)
                    lineTo(cx - planeLength * 0.47f, centerY + halfW * 0.44f)
                    lineTo(cx - planeLength * 0.34f, centerY + planeLength * 0.055f)
                    // Ala inferiore a freccia
                    lineTo(cx - planeLength * 0.08f, centerY + planeLength * 0.075f)
                    lineTo(cx - planeLength * 0.24f, centerY + halfW)
                    lineTo(cx - planeLength * 0.14f, centerY + halfW)
                    lineTo(cx + planeLength * 0.13f, centerY + planeLength * 0.075f)
                    close()
                }

                drawPath(
                    path = planePath,
                    color = primaryColor.copy(alpha = 0.17f)
                )
            }
        }

        // DOPPIA ONDA SFALSATA DI SCHEDE DATI (Emergono da dietro un nodo ed entrano nell'altro)
        val travelStart = 0.dp
        val travelEnd = (maxWidth - cardWidth).coerceAtLeast(0.dp)
        val totalDistance = travelEnd - travelStart

        val staggeredWaves = listOf(progress, (progress + 0.5f) % 1f)
        val drawOrder = listOf(0, 2, 1) // La scheda centrale resta in primo piano

        staggeredWaves.forEach { waveT ->
            drawOrder.forEach { index ->
                val stagger = when (index) {
                    1 -> 0f
                    0 -> 0.025f
                    else -> 0.048f
                }
                val localT = (waveT - stagger + 1f) % 1f
                val smoothX = (localT * 0.40f) + (FastOutSlowInEasing.transform(localT) * 0.60f)

                val spreadFactor: Float
                val cardScale: Float

                if (!isDecompressing) {
                    // ESPORTAZIONE: escono aperte da dietro l'archivio e si comprimono verso `.JSON`
                    if (localT < 0.25f) {
                        val openRatio = FastOutSlowInEasing.transform((localT / 0.25f).coerceIn(0f, 1f))
                        spreadFactor = 0.25f + (0.75f * openRatio)
                        cardScale = 0.80f + (0.20f * openRatio)
                    } else if (localT < 0.52f) {
                        spreadFactor = 1f
                        cardScale = 1f
                    } else if (localT < 0.88f) {
                        val compressRatio = FastOutSlowInEasing.transform(((localT - 0.52f) / 0.36f).coerceIn(0f, 1f))
                        spreadFactor = 1f - compressRatio
                        cardScale = 1f - (0.32f * compressRatio)
                    } else {
                        spreadFactor = 0f
                        cardScale = 0.68f
                    }
                } else {
                    // IMPORTAZIONE: escono compatte da dietro `.JSON` e si decomprimono verso l'app
                    if (localT < 0.14f) {
                        spreadFactor = 0f
                        cardScale = 0.68f
                    } else if (localT < 0.50f) {
                        val expandRatio = FastOutSlowInEasing.transform(((localT - 0.14f) / 0.36f).coerceIn(0f, 1f))
                        spreadFactor = expandRatio
                        cardScale = 0.68f + (0.32f * expandRatio)
                    } else if (localT < 0.76f) {
                        spreadFactor = 1f
                        cardScale = 1f
                    } else {
                        val dockRatio = FastOutSlowInEasing.transform(((localT - 0.76f) / 0.24f).coerceIn(0f, 1f))
                        spreadFactor = 1f - (0.75f * dockRatio)
                        cardScale = 1f - (0.20f * dockRatio)
                    }
                }

                // Dissolvenza dolce mentre scivolano sotto i riquadri laterali
                val edgeAlpha = when {
                    localT < 0.08f -> (localT / 0.08f).coerceIn(0f, 1f)
                    localT > 0.92f -> ((1f - localT) / 0.08f).coerceIn(0f, 1f)
                    else -> 1f
                }

                val laneMultiplier = (index - 1).toFloat() // -1f (alto), 0f (centro), +1f (basso)
                val currentX = travelStart + (totalDistance * smoothX)
                val currentY = maxSpreadY * laneMultiplier * spreadFactor
                val tiltDegrees = 4.5f * laneMultiplier * spreadFactor

                DataFileMiniCard(
                    laneIndex = index,
                    compact = compact,
                    isTablet = isTablet,
                    modifier = Modifier
                        .offset(x = currentX, y = currentY)
                        .size(width = cardWidth, height = cardHeight)
                        .graphicsLayer {
                            scaleX = cardScale
                            scaleY = cardScale
                            rotationZ = tiltDegrees
                            alpha = edgeAlpha
                        }
                )
            }
        }
    }
}

/**
 * ====================================================================
 * MINI-SCHEDA DATI MATERIAL YOU (Partite / Giocatori / Impostazioni)
 * ====================================================================
 */
@Composable
private fun DataFileMiniCard(
    laneIndex: Int,
    compact: Boolean,
    isTablet: Boolean,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val accentColor = when (laneIndex) {
        0 -> primaryColor
        1 -> tertiaryColor
        else -> primaryColor.copy(alpha = 0.82f)
    }

    val shape = RoundedCornerShape(if (isTablet) 6.dp else if (compact) 4.dp else 5.dp)

    Row(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = primaryColor.copy(alpha = 0.45f),
                shape = shape
            )
            .padding(horizontal = if (isTablet) 6.dp else if (compact) 3.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (isTablet) 5.dp else if (compact) 2.5.dp else 3.5.dp)
    ) {
        // Indicatore categoria dati (pallino colorato Material You)
        Box(
            modifier = Modifier
                .size(if (isTablet) 6.dp else if (compact) 3.5.dp else 4.5.dp)
                .clip(CircleShape)
                .background(accentColor)
        )

        // Righe schematiche del contenuto salvato
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(if (isTablet) 2.dp else 1.5.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isTablet) 2.6.dp else 1.8.dp)
                    .clip(CircleShape)
                    .background(primaryColor.copy(alpha = 0.75f))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .height(if (isTablet) 2.2.dp else 1.6.dp)
                    .clip(CircleShape)
                    .background(primaryColor.copy(alpha = 0.38f))
            )
        }
    }
}