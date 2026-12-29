package com.n380.scorecounter.ui.results

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.n380.scorecounter.R
import com.n380.scorecounter.ui.common.AutoResizedText

// Lunghezza massima consentita per l'appunto della partita (evita testi eccessivi nei backup JSON e nelle card)
import com.n380.scorecounter.model.InputLimits

internal const val MAX_NOTE_LENGTH = InputLimits.MAX_NOTE_LENGTH

/**
 * ====================================================================
 * DIALOGO MODALE PER L'APPUNTO DELLA PARTITA (Adattivo Multi-Dispositivo)
 * ====================================================================
 * Smista automaticamente tra:
 * 1. Tablet / Schermi Grandi (`width >= 600dp` e `height >= 480dp`) -> `MatchNoteDialogTablet`
 * 2. Smartphone Orizzontale (`orientation == LANDSCAPE` e `height < 480dp`) -> `MatchNoteDialogLandscape`
 * 3. Smartphone Verticale (`PORTRAIT`) -> Layout verticale compatto qui sotto
 * ====================================================================
 */
@Composable
fun MatchNoteDialog(
    initialNote: String?,
    onDismiss: () -> Unit,
    onSaveNote: (String) -> Unit
) {
    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp
    val screenHeightDp = configuration.screenHeightDp

    val isTabletOrLargeScreen = screenWidthDp >= 600 && screenHeightDp >= 480
    val isPhoneLandscape =
        configuration.orientation == Configuration.ORIENTATION_LANDSCAPE && !isTabletOrLargeScreen

    when {
        isTabletOrLargeScreen -> {
            MatchNoteDialogTablet(
                initialNote = initialNote,
                onDismiss = onDismiss,
                onSaveNote = onSaveNote
            )
        }

        isPhoneLandscape -> {
            MatchNoteDialogLandscape(
                initialNote = initialNote,
                onDismiss = onDismiss,
                onSaveNote = onSaveNote
            )
        }

        else -> {
            MatchNoteDialogPortrait(
                initialNote = initialNote,
                onDismiss = onDismiss,
                onSaveNote = onSaveNote
            )
        }
    }
}

/**
 * Layout Smartphone Verticale (Portrait) con pulsante "Cancella" esterno al campo.
 */
@Composable
private fun MatchNoteDialogPortrait(
    initialNote: String?,
    onDismiss: () -> Unit,
    onSaveNote: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current

    var draftText by rememberSaveable(initialNote) {
        mutableStateOf(initialNote.orEmpty())
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = onDismiss
                )
                .padding(horizontal = 18.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = {}
                    ),
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                shadowElevation = 12.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Intestazione con icona e titolo
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EditNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        AutoResizedText(
                            text = stringResource(R.string.titolo_dialog_nota),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Sottotitolo adattivo su massimo 2 righe (dinamico tra creazione e modifica nota)
                    val subtitleRes = if (!initialNote.isNullOrBlank()) {
                        R.string.sottotitolo_dialog_nota_modifica
                    } else {
                        R.string.sottotitolo_dialog_nota
                    }

                    AdaptiveSubtitleText(
                        text = stringResource(subtitleRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )

                    // Campo di testo pulito a larghezza piena
                    OutlinedTextField(
                        value = draftText,
                        onValueChange = { updated ->
                            if (updated.length <= MAX_NOTE_LENGTH) {
                                draftText = updated
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 4,
                        maxLines = 6,
                        shape = RoundedCornerShape(16.dp),
                        placeholder = {
                            AutoResizedText(
                                text = stringResource(R.string.hint_nota_partita),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    )

                    // Riga inferiore: Pulsante "Cancella" a sinistra + Contatore a destra
                    NoteClearAndCounterRow(
                        currentLength = draftText.length,
                        maxLength = MAX_NOTE_LENGTH,
                        onClear = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            draftText = ""
                        }
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    // Pulsanti Chiudi e Salva
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDismiss()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            AutoResizedText(
                                text = stringResource(R.string.btn_chiudi_nota),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onSaveNote(draftText)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            AutoResizedText(
                                text = stringResource(R.string.btn_salva_nota),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Riga riutilizzabile con pulsante "Cancella" (stondatura coerente con Chiudi/Salva)
 * a sinistra e contatore caratteri allineato a destra.
 */
@Composable
internal fun NoteClearAndCounterRow(
    currentLength: Int,
    maxLength: Int,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasText = currentLength > 0

    val containerColor by animateColorAsState(
        targetValue = if (hasText) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        },
        animationSpec = tween(durationMillis = 180),
        label = "ClearBtnContainer"
    )

    val contentColor by animateColorAsState(
        targetValue = if (hasText) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        },
        animationSpec = tween(durationMillis = 180),
        label = "ClearBtnContent"
    )

    val borderColor by animateColorAsState(
        targetValue = if (hasText) {
            MaterialTheme.colorScheme.outline.copy(alpha = 0.38f)
        } else {
            MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
        },
        animationSpec = tween(durationMillis = 180),
        label = "ClearBtnBorder"
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            onClick = onClear,
            enabled = hasText,
            shape = RoundedCornerShape(14.dp),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.height(36.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                NoteEraserIcon(
                    tint = contentColor,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = stringResource(R.string.btn_cancella_nota),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        Text(
            text = "$currentLength/$maxLength",
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End
        )
    }
}

/**
 * Icona vettoriale gomma da cancellare (indipendente dalla versione di material-icons-extended).
 */
@Composable
internal fun NoteEraserIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = w * 0.11f

        val bodyPath = Path().apply {
            moveTo(w * 0.56f, h * 0.14f)
            lineTo(w * 0.88f, h * 0.46f)
            lineTo(w * 0.46f, h * 0.88f)
            lineTo(w * 0.24f, h * 0.88f)
            lineTo(w * 0.12f, h * 0.76f)
            close()
        }

        drawPath(
            path = bodyPath,
            color = tint,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Linea diagonale interna che separa la punta della gomma
        drawLine(
            color = tint,
            start = Offset(w * 0.34f, h * 0.36f),
            end = Offset(w * 0.66f, h * 0.68f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )

        // Linea di base sotto la gomma
        drawLine(
            color = tint,
            start = Offset(w * 0.44f, h * 0.88f),
            end = Offset(w * 0.88f, h * 0.88f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

/**
 * ====================================================================
 * SEZIONE ESPANDIBILE NOTA PER ANALISI PARTITA (Portrait & Landscape)
 * ====================================================================
 */
@Composable
fun MatchNoteAnalysisSection(
    note: String?,
    onSaveNote: (String) -> Unit,
    onExpanded: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    var showEditDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(note) {
        if (note.isNullOrBlank()) {
            isExpanded = false
        }
    }

    if (note.isNullOrBlank()) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    showEditDialog = true
                },
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.EditNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )

                AutoResizedText(
                    text = stringResource(R.string.hint_nota_partita),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = stringResource(R.string.desc_icona_nota_partita),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    } else {
        val cleanedNote = note.trim()
        val singleLinePreview = remember(cleanedNote) {
            cleanedNote.replace("\n", " ")
        }

        val borderColor by animateColorAsState(
            targetValue = if (isExpanded) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
            },
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
            label = "NoteBorderColor"
        )

        val arrowRotation by animateFloatAsState(
            targetValue = if (isExpanded) 180f else 0f,
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
            label = "NoteArrowRotation"
        )

        Surface(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
            border = BorderStroke(width = 1.dp, color = borderColor)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val nextState = !isExpanded
                            isExpanded = nextState
                            if (nextState) {
                                onExpanded()
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 11.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 34.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EditNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )

                        AutoResizedText(
                            text = stringResource(R.string.label_nota_partita),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )

                        AnimatedVisibility(
                            visible = isExpanded,
                            enter = fadeIn(animationSpec = tween(durationMillis = 180)) +
                                    scaleIn(
                                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                                        initialScale = 0.85f
                                    ),
                            exit = fadeOut(animationSpec = tween(durationMillis = 140)) +
                                    scaleOut(
                                        animationSpec = tween(durationMillis = 140),
                                        targetScale = 0.85f
                                    )
                        ) {
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showEditDialog = true
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = stringResource(R.string.desc_icona_nota_partita),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .graphicsLayer { rotationZ = arrowRotation }
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !isExpanded,
                        enter = expandVertically(
                            animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                            expandFrom = Alignment.Top
                        ) + fadeIn(animationSpec = tween(durationMillis = 200)),
                        exit = shrinkVertically(
                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                            shrinkTowards = Alignment.Top
                        ) + fadeOut(animationSpec = tween(durationMillis = 140))
                    ) {
                        Text(
                            text = singleLinePreview,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = isExpanded,
                    enter = expandVertically(
                        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                        expandFrom = Alignment.Top
                    ) + fadeIn(animationSpec = tween(durationMillis = 220)),
                    exit = shrinkVertically(
                        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                        shrinkTowards = Alignment.Top
                    ) + fadeOut(animationSpec = tween(durationMillis = 150))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                        )

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        ) {
                            Text(
                                text = cleanedNote,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        MatchNoteDialog(
            initialNote = note,
            onDismiss = { showEditDialog = false },
            onSaveNote = { updatedNote ->
                onSaveNote(updatedNote)
                showEditDialog = false
                if (isExpanded && updatedNote.isNotBlank()) {
                    onExpanded()
                }
            }
        )
    }
}

/**
 * Helper locale multi-riga per il sottotitolo del dialogo:
 * riduce progressivamente fontSize e lineHeight finché l'intero testo entra
 * nelle righe consentite senza mai tagliare parole con i puntini di sospensione.
 */
@Composable
internal fun AdaptiveSubtitleText(
    text: String,
    style: TextStyle,
    color: Color,
    maxLines: Int = 2,
    minScaleFactor: Float = 0.72f,
    modifier: Modifier = Modifier
) {
    var scaleFactor by remember(text, style, maxLines) { mutableFloatStateOf(1f) }
    var readyToDraw by remember(text, style, maxLines) { mutableStateOf(false) }

    val scaledFontSize = if (style.fontSize.isSpecified) {
        style.fontSize * scaleFactor
    } else {
        TextUnit.Unspecified
    }
    val scaledLineHeight = if (style.lineHeight.isSpecified) {
        style.lineHeight * scaleFactor
    } else {
        TextUnit.Unspecified
    }

    Text(
        text = text,
        modifier = modifier.drawWithContent {
            if (readyToDraw) drawContent()
        },
        style = style.copy(
            fontSize = scaledFontSize,
            lineHeight = scaledLineHeight
        ),
        color = color,
        softWrap = true,
        maxLines = maxLines,
        overflow = TextOverflow.Clip,
        onTextLayout = { layoutResult ->
            val hasOverflow = layoutResult.didOverflowWidth || layoutResult.didOverflowHeight
            if (hasOverflow && scaleFactor > minScaleFactor) {
                scaleFactor = (scaleFactor * 0.92f).coerceAtLeast(minScaleFactor)
            } else {
                readyToDraw = true
            }
        }
    )
}