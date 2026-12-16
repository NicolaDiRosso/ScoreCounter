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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * ====================================================================
 * ANIMAZIONE 1: FLUSSO ESPORTAZIONE BACKUP (App -> File .JSON sicuro)
 * ====================================================================
 * Illustra visivamente il salvataggio dei dati dell'app (partite,
 * giocatori e impostazioni) verso un archivio `.json` verificato.
 * Si adatta automaticamente a Portrait, Smartphone Landscape (`compact`)
 * e Tablet Landscape (`isTablet`).
 */
@Composable
internal fun BackupExportFlowAnimation(
    compact: Boolean = false,
    isTablet: Boolean = false,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val onPrimaryContainer = MaterialTheme.colorScheme.onPrimaryContainer
    val outlineColor = MaterialTheme.colorScheme.outline

    // Ciclo continuo che anima il pacchetto dati dall'app verso il file di backup
    val infiniteTransition = rememberInfiniteTransition(label = "export_backup_flow")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "export_packet_progress"
    )

    // Impulso di conferma sul file di destinazione quando il pacchetto arriva
    val destinationPulse = if (progress > 0.72f) {
        ((progress - 0.72f) / 0.28f).coerceIn(0f, 1f)
    } else {
        0f
    }
    val badgeScale = 1f + (0.12f * kotlin.math.sin(destinationPulse * Math.PI).toFloat())

    val containerHeight: Dp = when {
        isTablet -> 112.dp
        compact -> 56.dp
        else -> 82.dp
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
                .padding(horizontal = if (isTablet) 18.dp else if (compact) 10.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
        ) {
            // NODO SINISTRO: Archivio locale ScoreCounter (partite e impostazioni)
            Box(
                modifier = Modifier
                    .size(if (isTablet) 58.dp else if (compact) 38.dp else 48.dp)
                    .graphicsLayer {
                        // Leggera contrazione al momento dell'invio dati
                        val launchScale = if (progress < 0.2f) 1f + (0.06f * (progress / 0.2f)) else 1f
                        scaleX = launchScale
                        scaleY = launchScale
                    }
                    .clip(RoundedCornerShape(if (compact) 11.dp else 14.dp))
                    .background(primaryContainer)
                    .border(
                        width = 1.dp,
                        color = primaryColor.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(if (compact) 11.dp else 14.dp)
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

            // TRACCIATO CENTRALE ANIMATO: Linea tratteggiata + pacchetto dati + freccia
            AnimatedTransferTrack(
                progress = progress,
                compact = compact,
                modifier = Modifier.weight(1f)
            )

            // NODO DESTRO: Scheda file `.JSON` con badge scudo di protezione animato
            Row(
                modifier = Modifier
                    .height(if (isTablet) 62.dp else if (compact) 40.dp else 50.dp)
                    .clip(RoundedCornerShape(if (compact) 11.dp else 14.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                primaryContainer.copy(alpha = 0.45f),
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = primaryColor.copy(alpha = 0.28f + (0.35f * destinationPulse)),
                        shape = RoundedCornerShape(if (compact) 11.dp else 14.dp)
                    )
                    .padding(horizontal = if (isTablet) 14.dp else if (compact) 8.dp else 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
            ) {
                // Badge scudo che pulsa al completamento del salvataggio
                Box(
                    modifier = Modifier
                        .size(if (isTablet) 34.dp else if (compact) 22.dp else 28.dp)
                        .graphicsLayer {
                            scaleX = badgeScale
                            scaleY = badgeScale
                        }
                        .clip(RoundedCornerShape(8.dp))
                        .background(primaryColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(if (isTablet) 19.dp else if (compact) 13.dp else 16.dp)
                    )
                }

                // Etichetta file `.JSON` e barre schematiche del contenuto
                Column(
                    verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)
                ) {
                    Text(
                        text = ".JSON",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (isTablet) 12.sp else if (compact) 9.sp else 11.sp,
                            letterSpacing = 0.5.sp
                        ),
                        fontWeight = FontWeight.Black,
                        color = primaryColor
                    )
                    // Barra schematica che si illumina all'arrivo dei dati
                    Box(
                        modifier = Modifier
                            .width(if (isTablet) 46.dp else if (compact) 28.dp else 36.dp)
                            .height(if (compact) 3.dp else 4.dp)
                            .clip(CircleShape)
                            .background(primaryColor.copy(alpha = 0.35f + (0.55f * destinationPulse)))
                    )
                }
            }
        }
    }
}

/**
 * ====================================================================
 * ANIMAZIONE 2: FLUSSO IMPORTAZIONE BACKUP (File .JSON -> Ripristino App)
 * ====================================================================
 * Illustra visivamente la lettura di un file `.json` esterno e il
 * ripopolamento sicuro dello storico sfide dentro ScoreCounter.
 */
@Composable
internal fun BackupImportFlowAnimation(
    compact: Boolean = false,
    isTablet: Boolean = false,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryContainer = MaterialTheme.colorScheme.secondaryContainer
    val onSecondaryContainer = MaterialTheme.colorScheme.onSecondaryContainer
    val outlineColor = MaterialTheme.colorScheme.outline

    // Ciclo continuo che anima il trasferimento dal file `.json` all'archivio app
    val infiniteTransition = rememberInfiniteTransition(label = "import_backup_flow")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "import_packet_progress"
    )

    // Attivazione progressiva delle righe dello storico quando il pacchetto raggiunge l'app
    val restoreFill = if (progress > 0.65f) {
        ((progress - 0.65f) / 0.35f).coerceIn(0f, 1f)
    } else {
        0f
    }

    val containerHeight: Dp = when {
        isTablet -> 112.dp
        compact -> 56.dp
        else -> 82.dp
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
                .padding(horizontal = if (isTablet) 18.dp else if (compact) 10.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
        ) {
            // NODO SINISTRO: File di backup `.JSON` selezionato dal dispositivo
            Column(
                modifier = Modifier
                    .height(if (isTablet) 62.dp else if (compact) 40.dp else 50.dp)
                    .clip(RoundedCornerShape(if (compact) 11.dp else 14.dp))
                    .background(secondaryContainer.copy(alpha = 0.78f))
                    .border(
                        width = 1.dp,
                        color = primaryColor.copy(alpha = 0.28f),
                        shape = RoundedCornerShape(if (compact) 11.dp else 14.dp)
                    )
                    .padding(horizontal = if (isTablet) 14.dp else if (compact) 8.dp else 11.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.FolderZip,
                    contentDescription = null,
                    tint = onSecondaryContainer,
                    modifier = Modifier.size(if (isTablet) 22.dp else if (compact) 14.dp else 18.dp)
                )
                if (!compact) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = ".JSON",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (isTablet) 10.sp else 9.sp,
                            letterSpacing = 0.4.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = onSecondaryContainer
                    )
                }
            }

            // TRACCIATO CENTRALE ANIMATO: Flusso di ripristino verso l'app
            AnimatedTransferTrack(
                progress = progress,
                compact = compact,
                modifier = Modifier.weight(1f)
            )

            // NODO DESTRO: Mini scheda storico dell'app che si ripopola con spunta di conferma
            Row(
                modifier = Modifier
                    .height(if (isTablet) 62.dp else if (compact) 40.dp else 50.dp)
                    .clip(RoundedCornerShape(if (compact) 11.dp else 14.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        width = 1.dp,
                        color = primaryColor.copy(alpha = 0.25f + (0.4f * restoreFill)),
                        shape = RoundedCornerShape(if (compact) 11.dp else 14.dp)
                    )
                    .padding(horizontal = if (isTablet) 14.dp else if (compact) 8.dp else 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
            ) {
                // Tre righe schematiche che rappresentano le partite ripristinate
                Column(
                    verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 4.dp)
                ) {
                    val rowWidths = if (isTablet) {
                        listOf(48.dp, 38.dp, 44.dp)
                    } else if (compact) {
                        listOf(28.dp, 22.dp, 26.dp)
                    } else {
                        listOf(38.dp, 30.dp, 34.dp)
                    }

                    rowWidths.forEachIndexed { index, barWidth ->
                        val rowAlpha = (0.28f + (0.65f * ((restoreFill * 3f - index * 0.4f).coerceIn(0f, 1f))))
                        Box(
                            modifier = Modifier
                                .width(barWidth)
                                .height(if (compact) 3.dp else 4.dp)
                                .clip(CircleShape)
                                .background(primaryColor.copy(alpha = rowAlpha))
                        )
                    }
                }

                // Spunta circolare che si illumina a ripristino completato
                Box(
                    modifier = Modifier
                        .size(if (isTablet) 26.dp else if (compact) 18.dp else 22.dp)
                        .clip(CircleShape)
                        .background(primaryColor.copy(alpha = 0.14f + (0.86f * restoreFill))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = if (restoreFill > 0.5f) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            primaryColor
                        },
                        modifier = Modifier.size(if (isTablet) 15.dp else if (compact) 11.dp else 13.dp)
                    )
                }
            }
        }
    }
}

/**
 * ====================================================================
 * COMPONENTE CONDIVISO: TRACCIATO DIREZIONALE CON PACCHETTO ANIMATO
 * ====================================================================
 * Disegna una linea tratteggiata orizzontale con una sfera luminosa che
 * scorre da sinistra a destra e un badge centrale con freccia direzionale.
 */
@Composable
private fun AnimatedTransferTrack(
    progress: Float,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.outline

    Box(
        modifier = modifier.fillMaxHeight(),
        contentAlignment = Alignment.Center
    ) {
        // Tracciato tratteggiato e pacchetto dati scorrevole
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerY = size.height / 2f
            val startX = 4.dp.toPx()
            val endX = size.width - 4.dp.toPx()

            // Linea guida tratteggiata di base
            drawLine(
                color = outlineColor.copy(alpha = 0.35f),
                start = Offset(startX, centerY),
                end = Offset(endX, centerY),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(
                    intervals = floatArrayOf(6.dp.toPx(), 5.dp.toPx()),
                    phase = 0f
                )
            )

            // Pacchetto dati luminoso che attraversa il tracciato
            val packetX = startX + ((endX - startX) * progress)
            drawCircle(
                color = primaryColor.copy(alpha = 0.25f),
                radius = if (compact) 7.dp.toPx() else 9.dp.toPx(),
                center = Offset(packetX, centerY)
            )
            drawCircle(
                color = primaryColor,
                radius = if (compact) 3.5.dp.toPx() else 4.5.dp.toPx(),
                center = Offset(packetX, centerY)
            )
        }

        // Badge circolare centrale con freccia vettoriale direzionale (->)
        Surface(
            modifier = Modifier.size(if (compact) 22.dp else 26.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, outlineColor.copy(alpha = 0.35f))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val arrowHalf = size.width * 0.22f
                val stroke = 1.8.dp.toPx()

                // Asta orizzontale della freccia
                drawLine(
                    color = primaryColor,
                    start = Offset(cx - arrowHalf, cy),
                    end = Offset(cx + arrowHalf, cy),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                // Punta superiore
                drawLine(
                    color = primaryColor,
                    start = Offset(cx + (arrowHalf * 0.2f), cy - (arrowHalf * 0.75f)),
                    end = Offset(cx + arrowHalf, cy),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                // Punta inferiore
                drawLine(
                    color = primaryColor,
                    start = Offset(cx + (arrowHalf * 0.2f), cy + (arrowHalf * 0.75f)),
                    end = Offset(cx + arrowHalf, cy),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}