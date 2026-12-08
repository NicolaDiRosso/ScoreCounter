package com.n380.scorecounter.ui.home

// ====================================================================
// 1. AREA IMPORTAZIONI E LIBRERIE
// ====================================================================
import android.content.Context // Contesto Android per Intent di condivisione e risorse string
import android.view.View // Riferimento alla View nativa per cattura Bitmap del grafico
import androidx.compose.animation.AnimatedVisibility // Animazione fluida di apertura/chiusura dettagli card
import androidx.compose.animation.animateColorAsState // Transizione cromatica del bordo card espansa
import androidx.compose.animation.core.FastOutSlowInEasing // Easing per espansione pannello filtri
import androidx.compose.animation.core.MutableTransitionState // Stato per rilevare il completamento dell'animazione
import androidx.compose.animation.core.animateFloatAsState // Rotazione fluida della freccia di espansione
import androidx.compose.animation.core.tween // Curva temporale per le micro-animazioni
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke // Bordi sottili Material 3 Expressive
import androidx.compose.foundation.ExperimentalFoundationApi // Supporto a combinedClickable sul grafico
import androidx.compose.foundation.background // Sfondo per il badge numerico dei filtri attivi
import androidx.compose.foundation.combinedClickable // Tap e pressione prolungata sul mini-grafico
import androidx.compose.foundation.layout.* // Layout di base (Box, Row, Column, Spacer, Padding, Alignment)
import androidx.compose.foundation.lazy.LazyRow // Riga scorrevole orizzontale dei filtri (Portrait e Landscape)
import androidx.compose.foundation.lazy.rememberLazyListState // Stato scorrimento per dissolvenza dinamica ai bordi
import androidx.compose.foundation.shape.CircleShape // Forma circolare per il pulsante chevron e il badge filtri
import androidx.compose.foundation.shape.RoundedCornerShape // Angoli arrotondati Material 3 Expressive
import androidx.compose.foundation.text.KeyboardActions // Gestione tasto "Cerca" sulla tastiera virtuale
import androidx.compose.foundation.text.KeyboardOptions // Configurazione ImeAction.Search
import androidx.compose.material.icons.Icons // Catalogo icone vettoriali Material Design
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Check // Icona spunta animata sulle pillole filtro selezionate
import androidx.compose.material.icons.filled.Close // Icona azzera filtri
import androidx.compose.material.icons.filled.Delete // Icona eliminazione partita
import androidx.compose.material.icons.filled.EmojiEvents // Icona trofeo vincitore / primo classificato
import androidx.compose.material.icons.filled.ExpandMore // Icona freccia espansione card
import androidx.compose.material.icons.filled.FilterList // Icona pulsante filtri ricerca
import androidx.compose.material.icons.filled.Group // Icona numero partecipanti nella pillola metadati
import androidx.compose.material.icons.filled.Insights // Icona intestazione grafico andamento punti
import androidx.compose.material.icons.filled.OpenInFull // Icona espansione grafico a schermo intero
import androidx.compose.material.icons.filled.Schedule // Icona orologio per data e ora partita
import androidx.compose.material.icons.filled.Search // Icona lente barra di ricerca / empty state
import androidx.compose.material.icons.filled.Share // Icona condivisione report e immagine grafico
import androidx.compose.material.icons.filled.Timer // Icona cronometro durata partita
import androidx.compose.material.icons.outlined.EditNote // Icona discreta presenza nota salvata nella partita
import androidx.compose.material3.* // Componenti Material 3 (Card, Surface, Text, Icon, OutlinedTextField)
import androidx.compose.runtime.* // Gestione stato Compose (remember, mutableStateOf, getValue, setValue)
import androidx.compose.ui.Alignment // Allineamento elementi negli assi X e Y
import androidx.compose.ui.Modifier // Modificatori di dimensioni, spaziature, bordi e interazioni
import androidx.compose.ui.draw.clip // Ritaglio angoli arrotondati per aree cliccabili
import androidx.compose.ui.draw.drawWithContent // Maschera sfumata sui bordi scorrevoli dei filtri
import androidx.compose.ui.focus.FocusManager // Gestore focus per chiudere la tastiera alla ricerca
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged // Rileva lo stato attivo della barra di ricerca
import androidx.compose.ui.geometry.Offset // Coordinate per la sfumatura dei bordi scorrevoli
import androidx.compose.ui.geometry.Size // Dimensioni area sfumatura dei bordi scorrevoli
import androidx.compose.ui.graphics.BlendMode // Fusione DstIn per dissolvenza trasparente ai bordi
import androidx.compose.ui.graphics.Brush // Gradiente lineare per sfumatura ai bordi scorrevoli
import androidx.compose.ui.graphics.Color // Colore trasparente e primario per l'icona del filtro
import androidx.compose.ui.graphics.CompositingStrategy // Buffer offscreen per mascheratura pulita dei filtri
import androidx.compose.ui.graphics.graphicsLayer // Rotazione GPU-accelerated dell'icona chevron e layer offscreen
import androidx.compose.ui.graphics.vector.ImageVector // Tipo vettoriale per le icone delle pillole filtro
import androidx.compose.ui.hapticfeedback.HapticFeedback // Interfaccia motore vibrazione aptica
import androidx.compose.ui.hapticfeedback.HapticFeedbackType // Tipologie di feedback tattile
import androidx.compose.ui.platform.ComposeView // Wrapper View per esportare il Composable in Bitmap
import androidx.compose.ui.res.stringResource // Lettura stringhe localizzate da strings.xml
import androidx.compose.ui.text.font.FontWeight // Pesi tipografici (Medium, SemiBold, Bold, ExtraBold)
import androidx.compose.ui.text.input.ImeAction // Azione tastiera Search
import androidx.compose.ui.text.style.TextAlign // Allineamento orizzontale del testo
import androidx.compose.ui.text.style.TextOverflow // Troncamento pulito con puntini (...)
import androidx.compose.ui.unit.dp // Unità Dp indipendente dalla densità
import androidx.compose.ui.unit.sp // Unità Sp per il badge numerico compatto dei filtri
import androidx.compose.ui.viewinterop.AndroidView // Ospita ComposeView dentro la gerarchia Compose
import androidx.core.view.drawToBitmap // Estrazione Bitmap dal grafico per condivisione social
import com.n380.scorecounter.R // Risorse XML del progetto
import com.n380.scorecounter.model.MatchRecord // Modello dati della singola partita salvata
import com.n380.scorecounter.model.getHistoricalCecchino // Calcolo premio storico Cecchino
import com.n380.scorecounter.model.getHistoricalFenice // Calcolo premio storico Fenice
import com.n380.scorecounter.model.getHistoricalGambero // Calcolo premio storico Gambero
import com.n380.scorecounter.model.getHistoricalInarrestabile // Calcolo premio storico Inarrestabile
import com.n380.scorecounter.model.getRankedPlayers // Calcolo classifica con gestione ex-aequo
import com.n380.scorecounter.model.getWinnerFormattedNames // Formattazione nomi vincitori
import com.n380.scorecounter.model.getWinnerNames // Lista nomi vincitori
import com.n380.scorecounter.ui.common.ClearInputButton
import com.n380.scorecounter.ui.common.ScoreChart
import com.n380.scorecounter.ui.common.buildMatchShareText
import com.n380.scorecounter.ui.common.formatDate
import com.n380.scorecounter.ui.common.formatTime
import com.n380.scorecounter.ui.common.launchShareIntent
import com.n380.scorecounter.ui.common.launchShareIntentWithImage
import kotlinx.coroutines.CoroutineScope // Scope coroutine per lancio Snackbar e condivisione
import kotlinx.coroutines.launch // Avvio coroutine asincrone
import java.text.SimpleDateFormat // Formattazione orario partita
import java.util.Date // Conversione timestamp millisecondi in Date

/**
 * ====================================================================
 * COMPONENTE UI: BARRA DI RICERCA STORICO (HistorySearchBar)
 * ====================================================================
 * Barra di ricerca Material 3 Expressive a pillola morbida (24.dp),
 * con bordo e icona reattivi al focus, pulsante rapido di pulizia,
 * pulsante filtri con contatore attivo e piena resilienza ai font grandi.
 */
@Composable
fun HistorySearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    focusManager: FocusManager,
    haptic: HapticFeedback,
    compact: Boolean = false,
    activeFilterCount: Int = 0,
    hasActiveFilters: Boolean = activeFilterCount > 0,
    isFilterPanelOpen: Boolean = false,
    onToggleFilterPanel: (() -> Unit)? = null,
    focusRequester: FocusRequester = remember { FocusRequester() },
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }

    val iconTint by animateColorAsState(
        targetValue = if (isFocused || query.isNotEmpty()) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(200),
        label = "searchIconTint"
    )

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .onFocusChanged { isFocused = it.isFocused },
        textStyle = (if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge).copy(
            color = MaterialTheme.colorScheme.onSurface
        ),
        placeholder = {
            Text(
                text = stringResource(R.string.hint_cerca_sfida),
                style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = stringResource(R.string.desc_cerca_icon),
                tint = iconTint,
                modifier = Modifier.size(if (compact) 20.dp else 22.dp)
            )
        },
        trailingIcon = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(end = if (compact) 6.dp else 8.dp)
            ) {
                if (query.isNotEmpty()) {
                    ClearInputButton(
                        onClick = {
                            onQueryChange("")
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        },
                        contentDescription = stringResource(R.string.btn_cancella)
                    )
                }

                if (onToggleFilterPanel != null) {
                    val filterContainerColor by animateColorAsState(
                        targetValue = when {
                            hasActiveFilters -> MaterialTheme.colorScheme.primaryContainer
                            isFilterPanelOpen -> MaterialTheme.colorScheme.secondaryContainer
                            else -> Color.Transparent
                        },
                        animationSpec = tween(200),
                        label = "filterContainerColor"
                    )

                    val filterIconTint by animateColorAsState(
                        targetValue = when {
                            hasActiveFilters -> MaterialTheme.colorScheme.onPrimaryContainer
                            isFilterPanelOpen -> MaterialTheme.colorScheme.onSecondaryContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = tween(200),
                        label = "filterIconTint"
                    )

                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleFilterPanel()
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = filterContainerColor,
                        border = if (hasActiveFilters || isFilterPanelOpen) {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f))
                        } else {
                            null
                        },
                        modifier = Modifier.size(if (compact) 32.dp else 36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.FilterList,
                                contentDescription = stringResource(R.string.desc_filtri_ricerca),
                                tint = filterIconTint,
                                modifier = Modifier.size(if (compact) 18.dp else 20.dp)
                            )

                            // Badge numerico circolare che indica quanti filtri sono attivi
                            // anche quando il pannello è chiuso per risparmiare spazio
                            if (hasActiveFilters) {
                                val badgeLabel = if (activeFilterCount > 0) "$activeFilterCount" else ""
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = (-1).dp, y = 1.dp)
                                        .size(if (badgeLabel.isNotEmpty()) 13.dp else 8.dp)
                                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                                ) {
                                    if (badgeLabel.isNotEmpty()) {
                                        Text(
                                            text = badgeLabel,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontSize = 8.sp,
                                            lineHeight = 8.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
            onSearch = { focusManager.clearFocus() }
        ),
        shape = RoundedCornerShape(24.dp),
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
        )
    )
}

/**
 * ====================================================================
 * COMPONENTE UI: EMPTY STATE STORICO (HistoryEmptyState)
 * ====================================================================
 * Gestisce sia la cronologia totalmente vuota sia l'assenza di risultati
 * di ricerca/filtri con badge icona tonale traslucido coerente col Design System.
 */
@Composable
fun HistoryEmptyState(
    isSearchEmpty: Boolean,
    compact: Boolean = false,
    hasActiveFilters: Boolean = false,
    onResetFiltersAndSearch: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val icon = if (isSearchEmpty) Icons.Filled.Search else Icons.Filled.EmojiEvents
    val titleRes = if (isSearchEmpty) R.string.titolo_nessun_risultato else R.string.titolo_cronologia_vuota
    val subtitleRes = if (isSearchEmpty) R.string.desc_prova_altra_ricerca else R.string.desc_inizia_sfida

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(horizontal = if (compact) 16.dp else 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Badge icona traslucido non-cliccabile
            Surface(
                modifier = Modifier.size(if (compact) 64.dp else 84.dp),
                shape = RoundedCornerShape(if (compact) 20.dp else 26.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(if (compact) 32.dp else 42.dp),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (compact) 12.dp else 16.dp))

            Text(
                text = stringResource(titleRes),
                style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(subtitleRes),
                style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
            )

            // 🧠 AZIONE RAPIDA RESET NELLO STATO VUOTO DI RICERCA/FILTRI:
            // Offre un pulsante chiaro per azzerare filtri e testo digitato con un solo tocco.
            if (isSearchEmpty && onResetFiltersAndSearch != null) {
                Spacer(modifier = Modifier.height(if (compact) 12.dp else 16.dp))
                OutlinedButton(
                    onClick = onResetFiltersAndSearch,
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.btn_azzera_filtri),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * ====================================================================
 * COMPONENTE UI: VASSOIO FILTRI RAPIDI STORICO (HistoryFilterChipsRow)
 * ====================================================================
 * Fascia orizzontale scorrevole unificata per Portrait (`compact = false`)
 * e Landscape (`compact = true`).
 * Applica un margine interno tra la `Surface` esterna e la `LazyRow`,
 * abbinato a una dissolvenza dinamica ai bordi (`DstIn` su layer offscreen)
 * attiva solo sui lati effettivamente scorrevoli: in questo modo le pillole
 * sfumano dolcemente prima di raggiungere il bordo del contenitore,
 * eliminando l'effetto di testo tagliato a filo cornice.
 */
@Composable
fun HistoryFilterChipsRow(
    isVisible: Boolean,
    filterOnlyNotes: Boolean,
    onFilterOnlyNotesChange: (Boolean) -> Unit,
    filterHighestScoreWins: Boolean,
    onFilterHighestScoreWinsChange: (Boolean) -> Unit,
    filterLowestScoreWins: Boolean,
    onFilterLowestScoreWinsChange: (Boolean) -> Unit,
    filterTiesOnly: Boolean,
    onFilterTiesOnlyChange: (Boolean) -> Unit,
    hasActiveFilters: Boolean,
    onResetFilters: () -> Unit,
    haptic: HapticFeedback,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val showStartFade by remember { derivedStateOf { listState.canScrollBackward } }
    val showEndFade by remember { derivedStateOf { listState.canScrollForward } }

    AnimatedVisibility(
        visible = isVisible,
        enter = expandVertically(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                fadeIn(animationSpec = tween(180)),
        exit = shrinkVertically(animationSpec = tween(180, easing = FastOutSlowInEasing)) +
                fadeOut(animationSpec = tween(150)),
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 10.dp else 16.dp,
                    vertical = if (compact) 4.dp else 6.dp
                ),
            shape = RoundedCornerShape(if (compact) 16.dp else 20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
        ) {
            // Il padding orizzontale sul viewport della LazyRow crea una zona cuscinetto
            // tra i contenuti scorrevoli e il bordo arrotondato della Surface esterna;
            // la maschera DstIn dissolve gradualmente eventuali pillole tagliate ai lati.
            LazyRow(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (compact) 6.dp else 8.dp)
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        val fadeWidthPx = (if (compact) 18.dp else 22.dp).toPx()
                        if (showStartFade && fadeWidthPx > 0f) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color.Transparent, Color.Black),
                                    startX = 0f,
                                    endX = fadeWidthPx
                                ),
                                topLeft = Offset.Zero,
                                size = Size(fadeWidthPx, size.height),
                                blendMode = BlendMode.DstIn
                            )
                        }
                        if (showEndFade && fadeWidthPx > 0f) {
                            val startX = (size.width - fadeWidthPx).coerceAtLeast(0f)
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color.Black, Color.Transparent),
                                    startX = startX,
                                    endX = size.width
                                ),
                                topLeft = Offset(startX, 0f),
                                size = Size(size.width - startX, size.height),
                                blendMode = BlendMode.DstIn
                            )
                        }
                    },
                contentPadding = PaddingValues(
                    horizontal = if (compact) 2.dp else 4.dp,
                    vertical = if (compact) 6.dp else 8.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item(key = "filter_notes") {
                    HistoryExpressiveFilterPill(
                        label = stringResource(R.string.label_filtro_note),
                        icon = Icons.Outlined.EditNote,
                        selected = filterOnlyNotes,
                        compact = compact,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onFilterOnlyNotesChange(!filterOnlyNotes)
                        }
                    )
                }
                item(key = "filter_max") {
                    HistoryExpressiveFilterPill(
                        label = stringResource(R.string.label_filtro_max),
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        selected = filterHighestScoreWins,
                        compact = compact,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onFilterHighestScoreWinsChange(!filterHighestScoreWins)
                        }
                    )
                }
                item(key = "filter_min") {
                    HistoryExpressiveFilterPill(
                        label = stringResource(R.string.label_filtro_min),
                        icon = Icons.AutoMirrored.Filled.TrendingDown,
                        selected = filterLowestScoreWins,
                        compact = compact,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onFilterLowestScoreWinsChange(!filterLowestScoreWins)
                        }
                    )
                }
                item(key = "filter_ties") {
                    HistoryExpressiveFilterPill(
                        label = stringResource(R.string.label_filtro_pareggi),
                        icon = Icons.Filled.EmojiEvents,
                        selected = filterTiesOnly,
                        compact = compact,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onFilterTiesOnlyChange(!filterTiesOnly)
                        }
                    )
                }

                if (hasActiveFilters) {
                    item(key = "filter_reset") {
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onResetFilters()
                            },
                            shape = RoundedCornerShape(if (compact) 11.dp else 13.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.30f)),
                            modifier = Modifier.height(if (compact) 32.dp else 36.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = if (compact) 9.dp else 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(if (compact) 14.dp else 16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.btn_azzera_filtri),
                                    style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Pillola selezionabile Material 3 Expressive per i filtri dello storico.
 * Anima colore di sfondo, bordo e icona di spunta, mantenendo la larghezza
 * intrinseca dell'etichetta su singola riga all'interno della fascia scorrevole.
 */
@Composable
private fun HistoryExpressiveFilterPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
        },
        animationSpec = tween(180),
        label = "filterPillContainer"
    )

    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(180),
        label = "filterPillContent"
    )

    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
        },
        animationSpec = tween(180),
        label = "filterPillBorder"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(if (compact) 11.dp else 13.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.height(if (compact) 32.dp else 36.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 10.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 6.dp)
        ) {
            Icon(
                imageVector = if (selected) Icons.Filled.Check else icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else contentColor,
                modifier = Modifier.size(if (compact) 15.dp else 17.dp)
            )

            Text(
                text = label,
                style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * ====================================================================
 * COMPONENTE UI: CARD PARTITA NELLO STORICO (MatchHistoryCard)
 * ====================================================================
 * Card unificata Material 3 Expressive per Portrait (compact = false)
 * e Landscape (compact = true).
 * - Stato chiuso: layout compatto a due righe con titolo adattivo,
 *   pillola durata con cifre tabulari, vincitore/i, badge nota (se presente),
 *   badge numero giocatori e freccia rotante.
 * - Stato aperto: classifica podio modulare, mini-grafico interattivo
 *   fotografabile come Bitmap e footer con azioni tonali Condividi/Elimina.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MatchHistoryCard(
    record: MatchRecord,
    timeFormatter: SimpleDateFormat,
    haptic: HapticFeedback,
    context: Context,
    coroutineScope: CoroutineScope,
    snackbarHostState: SnackbarHostState,
    onOpenFullChart: () -> Unit,
    onDeleteMatch: () -> Int,
    onRestoreMatch: (Int, MatchRecord) -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    // 🧠 GESTIONE STATO ESPANSIONE E TRANSIZIONE ANIMATA (MutableTransitionState):
    // Utilizziamo MutableTransitionState per tracciare con precisione lo stato dell'animazione.
    // 'expandedState.isIdle' indica se la transizione è ferma, permettendo di disabilitare
    // i pulsanti d'azione durante l'apertura/chiusura della card ed evitare tocchi accidentali.
    val expandedState = remember { MutableTransitionState(false) }
    val expanded = expandedState.targetState

    // 📸 RIFERIMENTO ALLA VISTA: Salviamo un riferimento alla View di sistema
    // per poter "fotografare" il grafico di questa specifica card.
    var chartViewByCard by remember { mutableStateOf<View?>(null) }

    // Animazione fluida del bordo quando la card viene espansa
    val cardBorderColor by animateColorAsState(
        targetValue = if (expanded) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
        },
        animationSpec = tween(220),
        label = "historyCardBorder"
    )

    // Rotazione fluida (0° -> 180°) della freccia di espansione
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(220),
        label = "historyChevronRotation"
    )

    val cardCornerRadius = if (compact) 16.dp else 18.dp
    // Padding differenziato (orizzontale più ampio, verticale compatto) per ridurre
    // l'altezza della card chiusa mantenendo respiro visivo e resistenza ai font grandi.
    val cardHorizontalPadding = if (compact) 10.dp else 14.dp
    val cardVerticalPadding = if (compact) 9.dp else 11.dp

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(cardCornerRadius))
            .combinedClickable(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    expandedState.targetState = !expandedState.targetState
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onOpenFullChart()
                }
            ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(cardCornerRadius),
        border = BorderStroke(width = 1.dp, color = cardBorderColor)
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = cardHorizontalPadding,
                vertical = cardVerticalPadding
            )
        ) {

            // ================================================================
            // PARTE SEMPRE VISIBILE DELLA CARD (STATO CHIUSO - COMPATTO)
            // ================================================================
            // RIGA 1: TITOLO SFIDA + PILLOLA DURATA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = if (expanded) Alignment.Top else Alignment.CenterVertically
            ) {
                Text(
                    text = record.title,
                    style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    // A card chiusa limitiamo a 1 riga con puntini (...) per mantenere tutte le card
                    // uniformi e compatte; espandendo la card viene mostrato l'intero titolo.
                    maxLines = if (expanded) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = if (compact) 6.dp else 10.dp)
                )

                if (record.durationSeconds > 0) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = if (compact) 5.dp else 7.dp,
                                vertical = if (compact) 2.dp else 3.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = null,
                                modifier = Modifier.size(if (compact) 11.dp else 13.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatTime(record.durationSeconds),
                                style = (if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium).copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // RIGA 2: VINCITORE/I + BADGE NOTA + BADGE GIOCATORI + CHEVRON ROTANTE
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (compact) 4.dp else 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = if (expanded) Alignment.Top else Alignment.CenterVertically
            ) {
                // 🧠 GESTIONE EX-AEQUO (PAREGGIO):
                // Se ci sono 2 o più vincitori a pari merito, utilizziamo l'etichetta plurale "Vincitori: ..."
                // altrimenti manteniamo la classica dicitura singolare "Vincitore: ...".
                val winnerNames = record.getWinnerNames()
                val isMultipleWinners = winnerNames.size > 1
                val formattedWinners = record.getWinnerFormattedNames()
                val labelRes = if (isMultipleWinners) R.string.label_vincitori else R.string.label_vincitore

                // Il blocco dei badge a destra viene misurato per primo con larghezza fissa,
                // mentre 'weight(1f)' assegna al testo del vincitore tutto lo spazio residuo
                // evitandone la compressione anche in presenza di nomi lunghi o pareggi.
                Text(
                    text = stringResource(labelRes, formattedWinners),
                    style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    // A card chiusa limitiamo a 1 riga con puntini (...); a card espansa mostra tutti i nomi.
                    maxLines = if (expanded) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = if (compact) 6.dp else 8.dp)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
                ) {
                    val hasNote = !record.note.isNullOrBlank()
                    val hasPlayers = record.allPlayers.isNotEmpty()

                    // Sotto-riga con IntrinsicSize.Min per uniformare al pixel l'altezza
                    // del badge nota con quella del badge partecipanti (anche con font ingranditi).
                    if (hasNote || hasPlayers) {
                        Row(
                            modifier = Modifier.height(IntrinsicSize.Min),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
                        ) {
                            // Pillola discreta con icona nota (visibile solo se è presente un appunto valido)
                            if (hasNote) {
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .defaultMinSize(minHeight = if (compact) 18.dp else 20.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(
                                            horizontal = if (compact) 5.dp else 6.dp,
                                            vertical = 2.dp
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.EditNote,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(if (compact) 13.dp else 15.dp)
                                        )
                                    }
                                }
                            }

                            // Pillola discreta con il numero di partecipanti
                            if (hasPlayers) {
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxHeight()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(
                                            horizontal = if (compact) 5.dp else 6.dp,
                                            vertical = 2.dp
                                        ),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Group,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(if (compact) 11.dp else 13.dp)
                                        )
                                        Text(
                                            text = "${record.allPlayers.size}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Indicatore circolare con freccia rotante
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                        modifier = Modifier.size(if (compact) 22.dp else 26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(if (compact) 16.dp else 18.dp)
                                    .graphicsLayer { rotationZ = chevronRotation }
                            )
                        }
                    }
                }
            }

            // ================================================================
            // PARTE ESPANDIBILE (DETTAGLI E GRAFICO - MATERIAL 3 EXPRESSIVE)
            // ================================================================
            AnimatedVisibility(visibleState = expandedState) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (compact) 10.dp else 12.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
                ) {
                    // ==========================================================
                    // 1. MODULO CLASSIFICA E PODIO
                    // ==========================================================
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(if (compact) 14.dp else 16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(if (compact) 8.dp else 12.dp),
                            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
                        ) {
                            // 🧠 GESTIONE CLASSIFICA CON EX-AEQUO:
                            // Calcola la posizione effettiva con standard ranking (es. due 1° posti seguiti da un 3°).
                            val rankedPlayersWithPositions = record.getRankedPlayers()

                            rankedPlayersWithPositions.forEach { (playerRecord, position) ->
                                val isFirst = position == 1

                                if (isFirst) {
                                    // Riquadro in evidenza per il primo classificato (o vincitori a pari merito)
                                    // Usa primaryContainer opaco + onPrimaryContainer per contrasto perfetto in ogni tema
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(if (compact) 10.dp else 12.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(
                                                    horizontal = if (compact) 8.dp else 12.dp,
                                                    vertical = if (compact) 6.dp else 8.dp
                                                ),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(end = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.EmojiEvents,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier
                                                        .size(if (compact) 16.dp else 20.dp)
                                                        .padding(end = if (compact) 4.dp else 6.dp)
                                                )
                                                Text(
                                                    text = stringResource(
                                                        R.string.label_classifica_primo,
                                                        playerRecord.name
                                                    ),
                                                    style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            // Pillola punteggio del vincitore
                                            Surface(
                                                shape = RoundedCornerShape(if (compact) 6.dp else 8.dp),
                                                color = MaterialTheme.colorScheme.primary
                                            ) {
                                                Text(
                                                    text = stringResource(
                                                        R.string.label_punti,
                                                        playerRecord.score
                                                    ),
                                                    style = (if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge).copy(
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(
                                                        horizontal = if (compact) 7.dp else 10.dp,
                                                        vertical = if (compact) 3.dp else 4.dp
                                                    )
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    // Riga pulita con badge posizione per 2°, 3°, ecc.
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = if (compact) 4.dp else 6.dp, vertical = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(if (compact) 6.dp else 8.dp),
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                modifier = Modifier.defaultMinSize(
                                                    minWidth = if (compact) 22.dp else 26.dp,
                                                    minHeight = if (compact) 22.dp else 26.dp
                                                )
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 4.dp)
                                                ) {
                                                    Text(
                                                        text = "$position°",
                                                        style = (if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium).copy(
                                                            fontFeatureSettings = "tnum"
                                                        ),
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(if (compact) 6.dp else 10.dp))
                                            Text(
                                                text = playerRecord.name,
                                                style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Text(
                                            text = stringResource(
                                                R.string.label_punti,
                                                playerRecord.score
                                            ),
                                            style = (if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyLarge).copy(
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(end = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // ==========================================================
                    // 2. MODULO GRAFICO ANDAMENTO PUNTEGGI (INTERATTIVO)
                    // ==========================================================
                    val validHistory = record.allPlayers.any {
                        (it.scoreHistory ?: emptyList()).size > 1
                    }
                    if (validHistory) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(if (compact) 14.dp else 16.dp))
                                .combinedClickable(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onOpenFullChart()
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onOpenFullChart()
                                    }
                                ),
                            shape = RoundedCornerShape(if (compact) 14.dp else 16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(if (compact) 8.dp else 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Insights,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(if (compact) 15.dp else 18.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.titolo_andamento_punteggi),
                                            style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(if (compact) 6.dp else 8.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.OpenInFull,
                                            contentDescription = stringResource(R.string.desc_espandi_grafico),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .padding(if (compact) 4.dp else 5.dp)
                                                .size(if (compact) 12.dp else 14.dp)
                                        )
                                    }
                                }

                                // 🧠 TEORIA ANDROID VIEW WRAPPER PER CATTURA BITMAP:
                                // Avvolgiamo ScoreChart in una ComposeView salvandone il riferimento in chartViewByCard
                                // così da poter fotografare il grafico come immagine quando l'utente preme Condividi.
                                val chartHeight = if (compact) 100.dp else 120.dp
                                val chartTopPadding = if (compact) 4.dp else 8.dp

                                AndroidView(
                                    factory = { ctx ->
                                        ComposeView(ctx).apply {
                                            chartViewByCard = this
                                            setContent {
                                                ScoreChart(
                                                    players = record.allPlayers,
                                                    showExpandButton = false, // 🧠 UNICITÀ PULSANTE ESPANSIONE: Disattiva l'icona interna di espansione fullscreen in ScoreChart per eliminare la duplicazione visiva nelle card della HomeScreen
                                                    modifier = Modifier
                                                        .height(chartHeight)
                                                        .fillMaxWidth()
                                                        .padding(top = chartTopPadding)
                                                )
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    update = { view ->
                                        (view as ComposeView).setContent {
                                            ScoreChart(
                                                players = record.allPlayers,
                                                showExpandButton = false, // 🧠 UNICITÀ PULSANTE ESPANSIONE: Disattiva l'icona interna di espansione fullscreen in ScoreChart per eliminare la duplicazione visiva nelle card della HomeScreen
                                                modifier = Modifier
                                                    .height(chartHeight)
                                                    .fillMaxWidth()
                                                    .padding(top = chartTopPadding)
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }

                    // ==========================================================
                    // 3. FOOTER: DATA/ORA E PULSANTI AZIONE TONALI (CONDIVIDI / ELIMINA)
                    // ==========================================================
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // BLOCCO SINISTRO: ICONA OROLOGIO + ORA E DATA (Resiliente ai font ingranditi)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = if (compact) 8.dp else 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                modifier = Modifier.size(if (compact) 14.dp else 16.dp)
                            )
                            Spacer(modifier = Modifier.width(if (compact) 4.dp else 6.dp))
                            Text(
                                text = stringResource(
                                    R.string.label_data_ora_partita,
                                    timeFormatter.format(Date(record.timestamp)),
                                    if (record.timestamp > 0L) formatDate(record.timestamp) else ""
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // BLOCCO DESTRO: PULSANTI TONALI ARROTONDATI CONDIVIDI ED ELIMINA
                        val actionBtnSize = if (compact) 36.dp else 40.dp
                        val actionBtnRadius = if (compact) 10.dp else 12.dp
                        val actionIconSize = if (compact) 17.dp else 20.dp

                        // 🧠 INIBIZIONE TEMPORANEA PULSANTI DURANTE TRANSIZIONE ANIMATA:
                        // 'isActionsEnabled' è true SOLO quando la card ha completato la transizione ed è ferma e aperta
                        // (expandedState.isIdle && expandedState.currentState). Durante l'apertura o la chiusura della card,
                        // i tocchi accidentali sui pulsanti Condividi ed Elimina vengono ignorati per prevenire cancellazioni o condivisioni non intenzionali.
                        val isActionsEnabled = expandedState.isIdle && expandedState.currentState

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
                        ) {
                            // Pulsante tonale Condividi (cattura Bitmap del grafico + testo report)
                            Surface(
                                onClick = {
                                    if (!isActionsEnabled) return@Surface
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                                    val playersData = record.allPlayers.map { Pair(it.name, it.score) }
                                    val mappedCecchino = record.getHistoricalCecchino()?.let { Pair(it.first.name, it.second) }
                                    val mappedInarrestabile = record.getHistoricalInarrestabile()?.let { Pair(it.first.name, it.second) }
                                    val mappedGambero = record.getHistoricalGambero()?.let { Pair(it.first.name, it.second) }
                                    val mappedFenice = record.getHistoricalFenice()?.let { Pair(it.first.name, it.second) }

                                    val shareText = buildMatchShareText(
                                        context = context,
                                        title = record.title,
                                        durationSeconds = record.durationSeconds,
                                        timestamp = record.timestamp,
                                        rankedPlayersData = playersData,
                                        cecchinoData = mappedCecchino,
                                        inarrestabileData = mappedInarrestabile,
                                        gamberoData = mappedGambero,
                                        feniceData = mappedFenice
                                    )

                                    coroutineScope.launch {
                                        try {
                                            val bitmap = chartViewByCard?.drawToBitmap()
                                            if (bitmap != null) {
                                                launchShareIntentWithImage(
                                                    context,
                                                    shareText,
                                                    bitmap
                                                )
                                            } else {
                                                launchShareIntent(context, shareText)
                                            }
                                        } catch (_: Exception) {
                                            launchShareIntent(context, shareText)
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(actionBtnRadius),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier.size(actionBtnSize)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Share,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(actionIconSize)
                                    )
                                }
                            }

                            // Pulsante tonale Elimina (eliminazione ottimistica con Undo Snackbar)
                            Surface(
                                onClick = {
                                    if (!isActionsEnabled) return@Surface
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    val removedIndex = onDeleteMatch()

                                    coroutineScope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        val result = snackbarHostState.showSnackbar(
                                            message = context.getString(R.string.msg_partita_eliminata),
                                            actionLabel = context.getString(R.string.btn_annulla_undo),
                                            duration = SnackbarDuration.Short
                                        )
                                        if (result == SnackbarResult.ActionPerformed) {
                                            onRestoreMatch(removedIndex, record)
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(actionBtnRadius),
                                color = MaterialTheme.colorScheme.errorContainer,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier.size(actionBtnSize)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = stringResource(R.string.desc_elimina_icon),
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(actionIconSize)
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