    package com.n380.scorecounter.ui.stats

    import android.content.res.Configuration
    import androidx.compose.animation.AnimatedVisibility
    import androidx.compose.animation.animateColorAsState
    import androidx.compose.animation.animateContentSize
    import androidx.compose.animation.core.FastOutSlowInEasing
    import androidx.compose.animation.core.Spring
    import androidx.compose.animation.core.animateFloatAsState
    import androidx.compose.animation.core.spring
    import androidx.compose.animation.core.tween
    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.background
    import androidx.compose.foundation.border
    import androidx.compose.foundation.clickable
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.lazy.LazyColumn
    import androidx.compose.foundation.lazy.items
    import androidx.compose.foundation.shape.CircleShape
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.automirrored.filled.TrendingUp
    import androidx.compose.material.icons.filled.ArrowDropDown
    import androidx.compose.material.icons.filled.Bolt
    import androidx.compose.material.icons.filled.Check
    import androidx.compose.material.icons.filled.EmojiEvents
    import androidx.compose.material.icons.filled.Groups
    import androidx.compose.material.icons.filled.KeyboardArrowDown
    import androidx.compose.material.icons.filled.KeyboardArrowUp
    import androidx.compose.material.icons.filled.LocalFireDepartment
    import androidx.compose.material.icons.filled.Search
    import androidx.compose.material.icons.filled.SwapHoriz
    import androidx.compose.material.icons.filled.Timer
    import androidx.compose.material3.*
    import androidx.compose.runtime.*
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.draw.clip
    import androidx.compose.ui.draw.drawWithContent
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.graphics.graphicsLayer
    import androidx.compose.ui.graphics.vector.ImageVector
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
    import com.n380.scorecounter.model.HeadToHeadStats
    import com.n380.scorecounter.model.VsAwardType
    import com.n380.scorecounter.model.VsPlayerOption
    import com.n380.scorecounter.ui.common.AutoResizedText
    import com.n380.scorecounter.ui.common.ClearInputButton
    import com.n380.scorecounter.ui.common.formatTime
    import java.util.Locale

    /**
     * ====================================================================
     * VISTA CONFRONTO DIRETTO "DUELLI" (PORTRAIT + COMPONENTI MODULARI CONDIVISI)
     * ====================================================================
     * 🧠 CONCETTI TEORICI CHIAVE DI JETPACK COMPOSE:
     *
     * 1. RIUTILIZZO DEI COMPONENTI (Principio DRY - Don't Repeat Yourself):
     *    Le card `VsPlayerSelectorCard`, `VsScoreboardCard`, `VsDualMetricCard`,
     *    `VsBiggestMarginCard` e `VsAwardsComparisonCard` sono definite come
     *    funzioni `@Composable` pubbliche e indipendenti dal contenitore.
     *    In Portrait vengono impilate in una `LazyColumn` singola; in Landscape
     *    (`VsComparisonContentLandscape.kt`) vengono ridistribuite su 2 pannelli
     *    senza duplicare nemmeno una riga di codice grafico!
     *
     * 2. PERCHÉ UN DIALOGO CUSTOM CON RICERCA INVECE DI UN DROPDOWN MENU:
     *    In Jetpack Compose, inserire un `OutlinedTextField` dentro un `DropdownMenu`
     *    causa problemi di gestione del focus quando compare la tastiera virtuale.
     *    Aprire invece un `Dialog` dedicato (`usePlatformDefaultWidth = false`) con
     *    campo di ricerca e `LazyColumn` scorrevole offre un'esperienza fluida sia
     *    in Portrait sia in Landscape (Master-Detail Split).
     *
     * 3. PREVENZIONE CONFRONTO CON SE STESSI (Smart Swap):
     *    Se per Giocatore 1 scegli il giocatore già assegnato a Giocatore 2
     *    (o viceversa), i due sfidanti si scambiano automaticamente di posto.
     * ====================================================================
     */
    @Composable
    fun VsComparisonContent(
        availablePlayers: List<VsPlayerOption>,
        selectedPlayer1: String?,
        onPlayer1Selected: (String) -> Unit,
        selectedPlayer2: String?,
        onPlayer2Selected: (String) -> Unit,
        stats: HeadToHeadStats?,
        modifier: Modifier = Modifier
    ) {
        // CASO 1: Meno di 2 giocatori registrati nello storico globale
        if (availablePlayers.size < 2 || selectedPlayer1 == null || selectedPlayer2 == null || stats == null) {
            VsEmptyStateCard(
                title = stringResource(R.string.titolo_vs_pochi_giocatori),
                description = stringResource(R.string.desc_vs_pochi_giocatori),
                modifier = modifier
                    .fillMaxSize()
                    .padding(16.dp)
            )
            return
        }

        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. SELETTORE DEI DUE SFIDANTI (P1 <-> P2) CON FINESTRA DI RICERCA
            item {
                VsPlayerSelectorCard(
                    availablePlayers = availablePlayers,
                    selectedPlayer1 = selectedPlayer1,
                    onPlayer1Selected = onPlayer1Selected,
                    selectedPlayer2 = selectedPlayer2,
                    onPlayer2Selected = onPlayer2Selected
                )
            }

            // CASO 2: Entrambi i giocatori esistono nello storico, ma non hanno mai giocato insieme
            if (stats.sharedMatchesCount == 0) {
                item {
                    VsEmptyStateCard(
                        title = stringResource(R.string.titolo_vs_nessuna_sfida),
                        description = stringResource(
                            R.string.desc_vs_nessuna_sfida,
                            stats.player1Name,
                            stats.player2Name
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                // 2. TABELLONE PRINCIPALE SCONTRI DIRETTI + BARRA PROPORZIONALE
                item {
                    VsScoreboardCard(stats = stats)
                }

                // 3. MEDIA PUNTI NEGLI SCONTRI DIRETTI
                item {
                    VsDualMetricCard(
                        title = stringResource(R.string.titolo_media_punti_vs),
                        subtitle = stringResource(R.string.desc_media_punti_vs),
                        headerIcon = Icons.AutoMirrored.Filled.TrendingUp,
                        p1Name = stats.player1Name,
                        p1Color = stats.player1Color,
                        p1Value = String.format(Locale.ROOT, "%.1f", stats.p1AverageScore),
                        p2Name = stats.player2Name,
                        p2Color = stats.player2Color,
                        p2Value = String.format(Locale.ROOT, "%.1f", stats.p2AverageScore),
                        p1Highlights = stats.p1AverageScore > stats.p2AverageScore,
                        p2Highlights = stats.p2AverageScore > stats.p1AverageScore
                    )
                }

                // 4. VITTORIE ASSOLUTE AL TAVOLO (1° POSTO NELLE SFIDE CONDIVISE)
                item {
                    VsDualMetricCard(
                        title = stringResource(R.string.titolo_vittorie_tavolo_vs),
                        subtitle = stringResource(R.string.desc_vittorie_tavolo_vs),
                        headerIcon = Icons.Filled.EmojiEvents,
                        p1Name = stats.player1Name,
                        p1Color = stats.player1Color,
                        p1Value = "${stats.p1OverallMatchWins}",
                        p2Name = stats.player2Name,
                        p2Color = stats.player2Color,
                        p2Value = "${stats.p2OverallMatchWins}",
                        p1Highlights = stats.p1OverallMatchWins > stats.p2OverallMatchWins,
                        p2Highlights = stats.p2OverallMatchWins > stats.p1OverallMatchWins
                    )
                }

                // 5. SCARTO RECORD NEGLI SCONTRI DIRETTI
                item {
                    VsBiggestMarginCard(stats = stats)
                }

                // 6. COMBO ON FIRE NELLE SFIDE CONDIVISE
                item {
                    VsDualMetricCard(
                        title = stringResource(R.string.titolo_combo_fuoco_vs),
                        subtitle = stringResource(R.string.desc_combo_fuoco_vs),
                        headerIcon = Icons.Filled.LocalFireDepartment,
                        p1Name = stats.player1Name,
                        p1Color = stats.player1Color,
                        p1Value = "${stats.p1OnFireTotal}",
                        p2Name = stats.player2Name,
                        p2Color = stats.player2Color,
                        p2Value = "${stats.p2OnFireTotal}",
                        p1Highlights = stats.p1OnFireTotal > stats.p2OnFireTotal,
                        p2Highlights = stats.p2OnFireTotal > stats.p1OnFireTotal
                    )
                }

                // 7. TABELLA COMPARATIVA DEI PREMI CONQUISTATI NELLE PARTITE INSIEME
                item {
                    VsAwardsComparisonCard(stats = stats)
                }
            }
        }
    }

    /**
     * 🎨 STILE: Intestazione uniforme per le card della sezione Duelli (Material 3 Expressive).
     * Affianca un badge vettoriale squircle con tinteggiatura primaria al titolo auto-adattivo,
     * garantendo coerenza visiva e riconoscimento immediato tra tutte le card.
     */
    @Composable
    private fun VsSectionHeader(
        title: String,
        icon: ImageVector? = null, // 🧠 PARAMETRO FACOLTATIVO: Se null, l'icona viene omessa pulendo l'intestazione
        modifier: Modifier = Modifier,
        compact: Boolean = false,
        trailingContent: (@Composable () -> Unit)? = null
    ) {
        Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
        ) {
            // 🎨 STILE: Contenitore squircle tinteggiato per l'icona di sezione (disegnato solo se presente)
            if (icon != null) {
                Surface(
                    shape = RoundedCornerShape(if (compact) 8.dp else 10.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.size(if (compact) 26.dp else 30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(if (compact) 15.dp else 17.dp)
                        )
                    }
                }
            }

            // 📊 COMPONENTE: Titolo con riduzione automatica per evitare qualsiasi troncamento
            AutoResizedText(
                text = title,
                style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Start,
                modifier = Modifier.weight(1f)
            )

            if (trailingContent != null) {
                trailingContent()
            }
        }
    }

    /**
     * Testo adattivo resiliente per sottotitoli multi-riga con rilevamento di overflow:
     * Misura lo spazio reale disponibile tramite `onTextLayout` prima di disegnare il testo
     * (`drawWithContent`) e riduce progressivamente `fontSize` e `lineHeight` se rileva un
     * overflow orizzontale (`didOverflowWidth`) o verticale (`didOverflowHeight`).
     * Comunica al contenitore tramite `onOverflowStateChange` se il testo risulta ancora
     * troncato anche alla scala minima (`minScaleFactor`), così da attivare la tendina espandibile.
     */
    @Composable
    private fun VsAdaptiveText(
        text: String,
        style: TextStyle,
        modifier: Modifier = Modifier,
        color: Color = Color.Unspecified,
        fontWeight: FontWeight? = null,
        textAlign: TextAlign? = null,
        maxLines: Int = 1,
        minScaleFactor: Float = 0.62f,
        onOverflowStateChange: ((Boolean) -> Unit)? = null
    ) {
        // Ricalcola la scala da capo ogni volta che cambiano testo, stile o numero massimo di righe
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
                // Disegna solo quando la misura è stabilizzata per evitare sfarfallii visivi
                if (readyToDraw) drawContent()
            },
            style = style.copy(
                fontSize = scaledFontSize,
                lineHeight = scaledLineHeight
            ),
            color = color,
            fontWeight = fontWeight,
            textAlign = textAlign,
            softWrap = maxLines > 1,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { layoutResult ->
                val hasOverflow = layoutResult.didOverflowWidth || layoutResult.didOverflowHeight
                if (hasOverflow && scaleFactor > minScaleFactor) {
                    scaleFactor = (scaleFactor * 0.9f).coerceAtLeast(minScaleFactor)
                } else {
                    readyToDraw = true
                    onOverflowStateChange?.invoke(hasOverflow)
                }
            }
        )
    }

    /**
     * Card di selezione dei due sfidanti:
     * - Intestazione esplicativa "Scegli due giocatori a confronto" con icona vettoriale
     * - Due riquadri cliccabili colorati che aprono la finestra di selezione con ricerca
     * - Pulsante centrale animato per invertire istantaneamente Giocatore 1 e Giocatore 2
     *
     * @param compact Riduce i margini verticali in modalità Landscape, permettendo al
     *                tabellone sottostante di restare visibile senza scorrimento.
     */
    @Composable
    fun VsPlayerSelectorCard(
        availablePlayers: List<VsPlayerOption>,
        selectedPlayer1: String,
        onPlayer1Selected: (String) -> Unit,
        selectedPlayer2: String,
        onPlayer2Selected: (String) -> Unit,
        compact: Boolean = false,
        modifier: Modifier = Modifier
    ) {
        val haptic = LocalHapticFeedback.current
        val p1Option = availablePlayers.firstOrNull { it.name.equals(selectedPlayer1, ignoreCase = true) }
        val p2Option = availablePlayers.firstOrNull { it.name.equals(selectedPlayer2, ignoreCase = true) }

        // 🧠 STATO MODALE (0 = chiuso, 1 = scelta Giocatore 1, 2 = scelta Giocatore 2):
        // Usiamo un singolo intero al posto di due booleani separati per garantire che
        // non possano mai aprirsi due finestre contemporaneamente.
        var pickingForSlot by remember { mutableIntStateOf(0) }

        // 🧠 LOGICA ANIMAZIONE SCAMBIO: incrementa ad ogni tap per ruotare l'icona di 180° su GPU
        var swapTriggerCount by remember { mutableIntStateOf(0) }
        val swapIconRotation by animateFloatAsState(
            targetValue = swapTriggerCount * 180f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "swapIconRotation"
        )

        Card(
            modifier = modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (compact) 12.dp else 16.dp),
                verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
            ) {
                // 📊 COMPONENTE: Intestazione sezione con icona vettoriale
                VsSectionHeader(
                    title = stringResource(R.string.titolo_scegli_giocatori_vs),
                    icon = Icons.Filled.Groups,
                    compact = compact
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Riquadro cliccabile Giocatore 1
                    VsPlayerSlotBox(
                        label = stringResource(R.string.label_giocatore_1),
                        selectedName = p1Option?.name ?: selectedPlayer1,
                        selectedColor = p1Option?.color ?: 0xFF2196F3.toInt(),
                        compact = compact,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            pickingForSlot = 1
                        },
                        modifier = Modifier.weight(1f)
                    )

                    // 🎨 STILE: Pulsante centrale di scambio rapido P1 <-> P2 con rotazione GPU
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            swapTriggerCount += 1
                            val temp = selectedPlayer1
                            onPlayer1Selected(selectedPlayer2)
                            onPlayer2Selected(temp)
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier.size(if (compact) 38.dp else 44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.SwapHoriz,
                                contentDescription = stringResource(R.string.desc_scambia_giocatori),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier
                                    .size(if (compact) 19.dp else 21.dp)
                                    .graphicsLayer { rotationZ = swapIconRotation }
                            )
                        }
                    }

                    // Riquadro cliccabile Giocatore 2
                    VsPlayerSlotBox(
                        label = stringResource(R.string.label_giocatore_2),
                        selectedName = p2Option?.name ?: selectedPlayer2,
                        selectedColor = p2Option?.color ?: 0xFFF44336.toInt(),
                        compact = compact,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            pickingForSlot = 2
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Finestra modale adattiva (Portrait & Landscape Split) con ricerca ed elenco giocatori
        if (pickingForSlot == 1 || pickingForSlot == 2) {
            val isSlot1 = pickingForSlot == 1
            val currentSlotName = if (isSlot1) selectedPlayer1 else selectedPlayer2
            val otherSlotName = if (isSlot1) selectedPlayer2 else selectedPlayer1

            VsPlayerPickerDialog(
                dialogTitle = if (isSlot1) {
                    stringResource(R.string.titolo_dialog_scegli_g1)
                } else {
                    stringResource(R.string.titolo_dialog_scegli_g2)
                },
                availablePlayers = availablePlayers,
                currentSelectedName = currentSlotName,
                otherSlotName = otherSlotName,
                onDismiss = { pickingForSlot = 0 },
                onPlayerChosen = { chosenName ->
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    if (isSlot1) {
                        if (chosenName.equals(selectedPlayer2, ignoreCase = true)) {
                            onPlayer2Selected(selectedPlayer1)
                        }
                        onPlayer1Selected(chosenName)
                    } else {
                        if (chosenName.equals(selectedPlayer1, ignoreCase = true)) {
                            onPlayer1Selected(selectedPlayer2)
                        }
                        onPlayer2Selected(chosenName)
                    }
                    pickingForSlot = 0
                }
            )
        }
    }

    /**
     * 🎨 STILE: Riquadro singolo cliccabile in stile Material 3 Expressive:
     * Mostra una sfumatura traslucida (`alpha = 0.14f`) del colore del giocatore, un badge
     * circolare con l'iniziale, l'etichetta ("Giocatore 1/2"), il nome e la freccia a tendina.
     */
    @Composable
    private fun VsPlayerSlotBox(
        label: String,
        selectedName: String,
        selectedColor: Int,
        onClick: () -> Unit,
        compact: Boolean = false,
        modifier: Modifier = Modifier
    ) {
        val targetAccent = Color(selectedColor)
        // 🧠 LOGICA: Transizione cromatica fluida quando si cambia o si inverte giocatore
        val animatedAccent by animateColorAsState(
            targetValue = targetAccent,
            animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
            label = "slotAccentColor"
        )

        val initialChar = remember(selectedName) {
            selectedName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
        }

        Surface(
            onClick = onClick,
            modifier = modifier,
            color = animatedAccent.copy(alpha = 0.14f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, animatedAccent.copy(alpha = 0.65f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (compact) 8.dp else 10.dp,
                        vertical = if (compact) 8.dp else 10.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 🎨 STILE: Badge circolare con iniziale su sfondo pieno del colore giocatore
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(if (compact) 26.dp else 30.dp)
                        .clip(CircleShape)
                        .background(animatedAccent)
                ) {
                    Text(
                        text = initialChar,
                        style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.width(if (compact) 7.dp else 8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    AutoResizedText(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Start
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    AutoResizedText(
                        text = selectedName,
                        style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Start
                    )
                }

                Icon(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }

    /**
     * 📱 RESPONSIVE: Finestra di dialogo Material 3 Expressive per selezionare un giocatore con
     * barra di ricerca istantanea e layout adattivo Portrait / Landscape Split.
     *
     * 🧠 TEORIA COMPOSE (`DialogProperties(usePlatformDefaultWidth = false)` & Master-Detail):
     * - In Portrait: layout verticale compatto (`fillMaxWidth(0.92f)`) con barra di ricerca in alto,
     *   lista giocatori scorrevole al centro e pulsante *Annulla* (`48.dp`) in basso.
     * - In Landscape (`Configuration.ORIENTATION_LANDSCAPE`): layout affiancato a 2 colonne
     *   (`weight(0.42f)` a sinistra con titolo, barra di ricerca e pulsante *Annulla*;
     *   `weight(0.58f)` a destra con la `LazyColumn` dei giocatori) per sfruttare tutta la
     *   larghezza orizzontale evitando tagli verticali.
     */
    @Composable
    private fun VsPlayerPickerDialog(
        dialogTitle: String,
        availablePlayers: List<VsPlayerOption>,
        currentSelectedName: String,
        otherSlotName: String,
        onDismiss: () -> Unit,
        onPlayerChosen: (String) -> Unit
    ) {
        val haptic = LocalHapticFeedback.current
        val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

        // 🧠 LOGICA: Protezione anti-doppio clic durante la chiusura del dialogo
        var isClosing by remember { mutableStateOf(false) }
        var searchQuery by remember { mutableStateOf("") }

        val safeDismiss: () -> Unit = {
            if (!isClosing) {
                isClosing = true
                onDismiss()
            }
        }

        val filteredPlayers = remember(availablePlayers, searchQuery) {
            val query = searchQuery.trim()
            if (query.isEmpty()) {
                availablePlayers
            } else {
                availablePlayers.filter { it.name.contains(query, ignoreCase = true) }
            }
        }

        Dialog(
            onDismissRequest = safeDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = if (isLandscape) {
                    Modifier
                        .fillMaxWidth(0.88f)
                        .widthIn(max = 720.dp)
                        .fillMaxHeight(0.84f)
                } else {
                    Modifier
                        .fillMaxWidth(0.92f)
                        .widthIn(max = 460.dp)
                        .heightIn(max = 560.dp)
                },
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                shadowElevation = 12.dp,
                tonalElevation = 6.dp
            ) {
                if (isLandscape) {
                    // ============================================================
                    // 📱 RESPONSIVE: LAYOUT LANDSCAPE MASTER-DETAIL SPLIT
                    // ============================================================
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Colonna Sinistra (42%): Intestazione, Campo di ricerca e Pulsante Annulla
                        Column(
                            modifier = Modifier
                                .weight(0.42f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                VsSectionHeader(
                                    title = dialogTitle,
                                    icon = Icons.Filled.Groups,
                                    compact = false
                                )

                                VsPlayerSearchField(
                                    searchQuery = searchQuery,
                                    onSearchQueryChange = { searchQuery = it }
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    safeDismiss()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                AutoResizedText(
                                    text = stringResource(R.string.btn_annulla_dialog_vs),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // Colonna Destra (58%): Riquadro scorrevole con elenco giocatori
                        Surface(
                            modifier = Modifier
                                .weight(0.58f)
                                .fillMaxHeight(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                        ) {
                            VsPlayerPickerList(
                                filteredPlayers = filteredPlayers,
                                currentSelectedName = currentSelectedName,
                                otherSlotName = otherSlotName,
                                onPlayerSelected = { chosenName ->
                                    if (!isClosing) {
                                        isClosing = true
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        onPlayerChosen(chosenName)
                                    }
                                },
                                contentPadding = PaddingValues(10.dp),
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                } else {
                    // ============================================================
                    // 📱 RESPONSIVE: LAYOUT PORTRAIT A COLONNA SINGOLA
                    // ============================================================
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VsSectionHeader(
                            title = dialogTitle,
                            icon = Icons.Filled.Groups,
                            compact = false
                        )

                        VsPlayerSearchField(
                            searchQuery = searchQuery,
                            onSearchQueryChange = { searchQuery = it }
                        )

                        VsPlayerPickerList(
                            filteredPlayers = filteredPlayers,
                            currentSelectedName = currentSelectedName,
                            otherSlotName = otherSlotName,
                            onPlayerSelected = { chosenName ->
                                if (!isClosing) {
                                    isClosing = true
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    onPlayerChosen(chosenName)
                                }
                            },
                            contentPadding = PaddingValues(vertical = 2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .heightIn(max = 310.dp)
                        )

                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                safeDismiss()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            AutoResizedText(
                                text = stringResource(R.string.btn_annulla_dialog_vs),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }

    /**
     * 📊 COMPONENTE: Campo di ricerca condiviso tra Portrait e Landscape del dialogo giocatori.
     */
    @Composable
    private fun VsPlayerSearchField(
        searchQuery: String,
        onSearchQueryChange: (String) -> Unit,
        modifier: Modifier = Modifier
    ) {
        val haptic = LocalHapticFeedback.current

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            modifier = modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            placeholder = {
                Text(
                    text = stringResource(R.string.hint_cerca_giocatore),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    ClearInputButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSearchQueryChange("")
                        },
                        contentDescription = stringResource(R.string.btn_cancella)
                    )
                }
            }
        )
    }

    /**
     * 📊 COMPONENTE: Lista scorrevole delle card giocatore nel dialogo di selezione.
     */
    @Composable
    private fun VsPlayerPickerList(
        filteredPlayers: List<VsPlayerOption>,
        currentSelectedName: String,
        otherSlotName: String,
        onPlayerSelected: (String) -> Unit,
        contentPadding: PaddingValues,
        modifier: Modifier = Modifier
    ) {
        if (filteredPlayers.isEmpty()) {
            Box(
                modifier = modifier.padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.msg_nessun_giocatore_trovato),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = modifier,
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = filteredPlayers,
                    key = { it.name.lowercase() }
                ) { option ->
                    val playerColor = Color(option.color)
                    val isCurrentSlot = option.name.equals(currentSelectedName, ignoreCase = true)
                    val isOtherSlot = option.name.equals(otherSlotName, ignoreCase = true)

                    val cardContainerColor = if (isCurrentSlot) {
                        playerColor.copy(alpha = 0.24f)
                    } else {
                        playerColor.copy(alpha = 0.12f)
                    }

                    val cardBorderColor = if (isCurrentSlot) {
                        playerColor
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                    }

                    Surface(
                        onClick = { onPlayerSelected(option.name) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = cardContainerColor,
                        border = BorderStroke(if (isCurrentSlot) 2.dp else 1.dp, cardBorderColor)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 🎨 STRIP COLORATO DI ACCENTO A SINISTRA (coerente con PlayerAtTableCard e PlayerResultCard)
                            Box(
                                modifier = Modifier
                                    .width(10.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp))
                                    .background(playerColor)
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    AutoResizedText(
                                        text = option.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = if (isCurrentSlot) FontWeight.ExtraBold else FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Start
                                    )

                                    // Pillola discreta per il numero di partite giocate
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                                    ) {
                                        Text(
                                            text = if (option.totalMatchesPlayed == 1) {
                                                stringResource(R.string.label_una_partita_giocatore_vs)
                                            } else {
                                                stringResource(
                                                    R.string.label_partite_giocatore_vs,
                                                    option.totalMatchesPlayed
                                                )
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                // Badge circolare di selezione o scambio rapido
                                if (isCurrentSlot) {
                                    Surface(
                                        shape = CircleShape,
                                        color = playerColor.copy(alpha = 0.35f),
                                        border = BorderStroke(1.5.dp, playerColor)
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                } else if (isOtherSlot) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.30f))
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.SwapHoriz,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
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
     * Tabellone principale degli scontri diretti: punteggio grande P1 vs P2 in pod simmetrici,
     * barra proporzionale animata e riepilogo partite/tempo condiviso.
     *
     * @param compact Adatta dimensioni dei numeri e spaziature per il pannello sinistro in Landscape.
     */
    @Composable
    fun VsScoreboardCard(
        stats: HeadToHeadStats,
        compact: Boolean = false,
        modifier: Modifier = Modifier
    ) {
        // 🎨 STILE: Colori animati fluidamente quando l'utente cambia o inverte gli sfidanti
        val p1Color by animateColorAsState(
            targetValue = Color(stats.player1Color),
            animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
            label = "scoreboardP1Color"
        )
        val p2Color by animateColorAsState(
            targetValue = Color(stats.player2Color),
            animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
            label = "scoreboardP2Color"
        )

        // 🧠 PROTEZIONE DIVISIONE PER ZERO (`coerceAtLeast(1)`):
        // Garantisce matematicamente che il denominatore sia sempre almeno 1.
        val total = stats.sharedMatchesCount.coerceAtLeast(1)
        val p1Pct = ((stats.p1DirectWins.toFloat() / total) * 100).toInt()
        val p2Pct = ((stats.p2DirectWins.toFloat() / total) * 100).toInt()

        // 🧠 LOGICA ANIMAZIONE BARRA: interpola le frazioni P1 / Pareggi / P2 per una transizione fluida
        val animP1Fraction by animateFloatAsState(
            targetValue = stats.p1DirectWins.toFloat() / total,
            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            label = "animP1Fraction"
        )
        val animDrawsFraction by animateFloatAsState(
            targetValue = stats.draws.toFloat() / total,
            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            label = "animDrawsFraction"
        )
        val animP2Fraction by animateFloatAsState(
            targetValue = stats.p2DirectWins.toFloat() / total,
            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            label = "animP2Fraction"
        )

        val p1Leads = stats.p1DirectWins > stats.p2DirectWins
        val p2Leads = stats.p2DirectWins > stats.p1DirectWins

        Card(
            modifier = modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (compact) 12.dp else 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 📊 COMPONENTE: Intestazione sezione scontri diretti con icona vettoriale
                VsSectionHeader(
                    title = stringResource(R.string.titolo_scontri_diretti),
                    icon = Icons.Filled.EmojiEvents,
                    compact = compact
                )

                Spacer(modifier = Modifier.height(if (compact) 8.dp else 12.dp))

                // Riga Punteggio Principale: [Pod P1]  VS  [Pod P2] con altezza sincronizzata
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Pod Giocatore 1
                    VsScoreboardPlayerPod(
                        playerName = stats.player1Name,
                        accentColor = p1Color,
                        winsCount = stats.p1DirectWins,
                        winPercentage = p1Pct,
                        isLeading = p1Leads,
                        compact = compact,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )

                    // Emblema Centrale "VS" + eventuale conteggio pareggi
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f))
                        ) {
                            Text(
                                text = "VS",
                                style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(
                                    horizontal = if (compact) 9.dp else 11.dp,
                                    vertical = if (compact) 5.dp else 7.dp
                                )
                            )
                        }
                        if (stats.draws > 0) {
                            Spacer(modifier = Modifier.height(4.dp))
                            AutoResizedText(
                                text = if (stats.draws == 1) {
                                    stringResource(R.string.label_un_pareggio_vs)
                                } else {
                                    stringResource(R.string.label_pareggi_vs, stats.draws)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Pod Giocatore 2 (speculare al Giocatore 1)
                    VsScoreboardPlayerPod(
                        playerName = stats.player2Name,
                        accentColor = p2Color,
                        winsCount = stats.p2DirectWins,
                        winPercentage = p2Pct,
                        isLeading = p2Leads,
                        compact = compact,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }

                Spacer(modifier = Modifier.height(if (compact) 10.dp else 14.dp))

                // 🧠 BARRA PROPORZIONALE CON WEIGHT ANIMATI (P1 | Pareggi | P2):
                // In Compose `Modifier.weight()` richiede valori strettamente > 0f; per questo
                // renderizziamo ogni segmento solo se il valore animato supera una soglia minima.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (compact) 10.dp else 12.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), CircleShape)
                ) {
                    if (animP1Fraction > 0.001f) {
                        Box(
                            modifier = Modifier
                                .weight(animP1Fraction)
                                .fillMaxHeight()
                                .background(p1Color)
                        )
                    }
                    if (animDrawsFraction > 0.001f) {
                        Box(
                            modifier = Modifier
                                .weight(animDrawsFraction)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                        )
                    }
                    if (animP2Fraction > 0.001f) {
                        Box(
                            modifier = Modifier
                                .weight(animP2Fraction)
                                .fillMaxHeight()
                                .background(p2Color)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (compact) 8.dp else 12.dp))

                // 🎨 STILE: Footer strutturato in pillole per partite condivise e durata complessiva
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Groups,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            AutoResizedText(
                                text = if (stats.sharedMatchesCount == 1) {
                                    stringResource(R.string.label_una_sfida_insieme)
                                } else {
                                    stringResource(R.string.label_sfide_insieme, stats.sharedMatchesCount)
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (stats.totalSharedSeconds > 0) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Timer,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                AutoResizedText(
                                    text = formatTime(stats.totalSharedSeconds),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * 🎨 STILE: Pod simmetrico del tabellone principale per il singolo giocatore.
     * Usa un riempimento traslucido (`alpha = 0.15f`) quando il giocatore è in testa,
     * evitando riempimenti pieni che potrebbero sembrare pulsanti cliccabili.
     */
    @Composable
    private fun VsScoreboardPlayerPod(
        playerName: String,
        accentColor: Color,
        winsCount: Int,
        winPercentage: Int,
        isLeading: Boolean,
        compact: Boolean,
        modifier: Modifier = Modifier
    ) {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(16.dp),
            color = if (isLeading) {
                accentColor.copy(alpha = 0.15f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
            },
            border = BorderStroke(
                width = if (isLeading) 1.5.dp else 1.dp,
                color = if (isLeading) {
                    accentColor.copy(alpha = 0.75f)
                } else {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
                }
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = if (compact) 8.dp else 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                AutoResizedText(
                    text = playerName,
                    style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Capsula cromatico-identificativa del giocatore
                Box(
                    modifier = Modifier
                        .width(if (isLeading) 28.dp else 20.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = if (isLeading) 1f else 0.65f))
                )

                Spacer(modifier = Modifier.height(if (compact) 3.dp else 6.dp))

                AutoResizedText(
                    text = "$winsCount",
                    style = (if (compact) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displaySmall)
                        .copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "$winPercentage%",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }

    /**
     * Card comparativa a due colonne per una metrica numerica (es. Media punti, Vittorie al tavolo, Combo).
     * 🧠 ECCELLENZA UX/UI DESIGN & ACCESSIBILITÀ MATERIAL 3:
     * 1. INTESTAZIONE CON BADGE VETTORIALE (`VsSectionHeader`):
     *    Rende immediatamente riconoscibile la metrica anche a colpo d'occhio.
     * 2. DISPOSIZIONE SIMMETRICA CENTRATA (Column con Alignment.CenterHorizontally):
     *    Ogni pillola centra orizzontalmente e verticalmente nome, capsula colore e valore numerico.
     * 3. CIFRE TABELLARI (`fontFeatureSettings = "tnum"`):
     *    Garantisce che numeri con cifre diverse (es. `5.5` vs `12.0`) occupino una larghezza
     *    visiva bilanciata senza sbilanciare l'allineamento centrale.
     * 4. GERARCHIA VISIVA NON-INTERATTIVA (Anti-Button Confusion):
     *    Usa una sfumatura traslucida (`alpha = 0.15f`) del colore personale del giocatore vincitore
     *    abbinata a un bordo del suo stesso colore (`alpha = 0.75f`).
     * 5. TESTI RESILIENTI E TENDINA ESPANDIBILE SU OVERFLOW:
     *    Titolo e sottotitolo si ridimensionano automaticamente; se con caratteri di sistema
     *    molto grandi il sottotitolo dovesse eccedere le 2 righe, compare un pulsante a freccia
     *    che espande il testo completo senza alterare l'altezza base delle card affiancate.
     */
    @Composable
    fun VsDualMetricCard(
        title: String,
        p1Name: String,
        p1Color: Int,
        p1Value: String,
        p2Name: String,
        p2Color: Int,
        p2Value: String,
        p1Highlights: Boolean,
        p2Highlights: Boolean,
        subtitle: String? = null,
        headerIcon: ImageVector = Icons.AutoMirrored.Filled.TrendingUp,
        modifier: Modifier = Modifier
    ) {
        var hasSubtitleOverflow by remember(subtitle) { mutableStateOf(false) }
        var isExpanded by remember(subtitle) { mutableStateOf(false) }

        Card(
            modifier = modifier
                .fillMaxWidth()
                .animateContentSize()
                .then(
                    if (hasSubtitleOverflow) {
                        Modifier.clickable { isExpanded = !isExpanded }
                    } else {
                        Modifier
                    }
                ),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    VsSectionHeader(
                        title = title,
                        icon = headerIcon,
                        compact = true,
                        trailingContent = if (hasSubtitleOverflow) {
                            {
                                Icon(
                                    imageVector = if (isExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else null
                    )

                    if (subtitle != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        VsAdaptiveText(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            onOverflowStateChange = { hasSubtitleOverflow = it }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // IntrinsicSize.Max assicura che entrambe le pillole abbiano la stessa altezza
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Pillola Giocatore 1
                    VsPlayerMetricPill(
                        playerName = p1Name,
                        playerColor = p1Color,
                        value = p1Value,
                        isHighlighted = p1Highlights,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )

                    // Pillola Giocatore 2
                    VsPlayerMetricPill(
                        playerName = p2Name,
                        playerColor = p2Color,
                        value = p2Value,
                        isHighlighted = p2Highlights,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }

                // Tendina espandibile visibile solo se il sottotitolo ha richiesto troncamento
                if (subtitle != null) {
                    AnimatedVisibility(visible = isExpanded) {
                        Column(modifier = Modifier.padding(top = 10.dp)) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    /**
     * Singola pillola comparativa centrata: mostra nome, indicatore cromatico sottile e valore grande.
     * Quando `isHighlighted` è attivo, applica una velatura del colore del giocatore (`alpha = 0.15f`)
     * e un bordo definito nello stesso colore, mantenendo il testo ad alto contrasto su `onSurface`.
     */
    @Composable
    private fun VsPlayerMetricPill(
        playerName: String,
        playerColor: Int,
        value: String,
        isHighlighted: Boolean,
        modifier: Modifier = Modifier
    ) {
        val accentColor by animateColorAsState(
            targetValue = Color(playerColor),
            animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
            label = "metricPillAccent"
        )

        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(14.dp),
            color = if (isHighlighted) {
                accentColor.copy(alpha = 0.15f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f)
            },
            border = if (isHighlighted) {
                BorderStroke(1.5.dp, accentColor.copy(alpha = 0.75f))
            } else {
                BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                AutoResizedText(
                    text = playerName,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                    color = if (isHighlighted) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Capsula colore centrata sotto il nome: più marcata sul vincitore, più discreta sull'altro
                Box(
                    modifier = Modifier
                        .width(if (isHighlighted) 28.dp else 20.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = if (isHighlighted) 1f else 0.6f))
                )

                Spacer(modifier = Modifier.height(6.dp))

                AutoResizedText(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Black,
                    color = if (isHighlighted) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                    }
                )
            }
        }
    }

    /**
     * Card dedicata allo scarto record registrato nello stesso match tra i due giocatori.
     *
     * Allinea la propria struttura visiva alle card comparative (`VsDualMetricCard`):
     * - Intestazione in alto: icona vettoriale (`Bolt`), titolo e sottotitolo adattivo su 2 righe.
     * - Riquadro `Surface` centrato in basso: mostra il distacco numerico (`+X pt`), la barretta
     *   del colore del giocatore detentore del record e il riferimento all'incontro (`Da X in 'Y'`),
     *   mantenendo altezza e proporzioni uniformi con la card affiancata in Landscape.
     * - Se il titolo della partita o il sottotitolo superano lo spazio disponibile (es. font di
     *   sistema ingrandito), compare automaticamente una freccia per espandere il dettaglio completo.
     */
    @Composable
    fun VsBiggestMarginCard(
        stats: HeadToHeadStats,
        modifier: Modifier = Modifier
    ) {
        val targetRecordColor = when {
            stats.biggestMarginWinnerName.equals(stats.player1Name, ignoreCase = true) -> Color(stats.player1Color)
            stats.biggestMarginWinnerName.equals(stats.player2Name, ignoreCase = true) -> Color(stats.player2Color)
            else -> MaterialTheme.colorScheme.primary
        }
        val recordHolderColor by animateColorAsState(
            targetValue = targetRecordColor,
            animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
            label = "recordHolderColor"
        )
        val hasRecord = stats.biggestMargin > 0

        val subtitleText = stringResource(R.string.desc_scarto_massimo_vs)
        val detailText = if (hasRecord && stats.biggestMarginWinnerName != null && stats.biggestMarginMatchTitle != null) {
            stringResource(
                R.string.label_ottenuto_da_in,
                stats.biggestMarginWinnerName,
                stats.biggestMarginMatchTitle
            )
        } else {
            stringResource(R.string.msg_nessuno_scarto_vs)
        }

        var hasSubtitleOverflow by remember(subtitleText) { mutableStateOf(false) }
        var hasDetailOverflow by remember(detailText) { mutableStateOf(false) }
        val canExpand = hasSubtitleOverflow || hasDetailOverflow
        var isExpanded by remember(subtitleText, detailText) { mutableStateOf(false) }

        Card(
            modifier = modifier
                .fillMaxWidth()
                .animateContentSize()
                .then(
                    if (canExpand) {
                        Modifier.clickable { isExpanded = !isExpanded }
                    } else {
                        Modifier
                    }
                ),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Intestazione identica a VsDualMetricCard: icona + titolo + sottotitolo descrittivo
                Column {
                    VsSectionHeader(
                        title = stringResource(R.string.titolo_scarto_massimo_vs),
                        icon = Icons.Filled.Bolt,
                        compact = true,
                        trailingContent = if (canExpand) {
                            {
                                Icon(
                                    imageVector = if (isExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else null
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    VsAdaptiveText(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        onOverflowStateChange = { hasSubtitleOverflow = it }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Surface inferiore coordinato con le pillole delle altre metriche
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = if (hasRecord) {
                        recordHolderColor.copy(alpha = 0.15f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f)
                    },
                    border = BorderStroke(
                        width = if (hasRecord) 1.5.dp else 1.dp,
                        color = if (hasRecord) {
                            recordHolderColor.copy(alpha = 0.75f)
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        AutoResizedText(
                            text = if (hasRecord) "+${stats.biggestMargin} pt" else "0 pt",
                            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Black,
                            color = if (hasRecord) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                            }
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        // Capsula colore del giocatore detentore dello scarto record
                        Box(
                            modifier = Modifier
                                .width(if (hasRecord) 28.dp else 20.dp)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(
                                    if (hasRecord) recordHolderColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                )
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        VsAdaptiveText(
                            text = detailText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (hasRecord) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (hasRecord) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            onOverflowStateChange = { hasDetailOverflow = it }
                        )
                    }
                }

                // Tendina espandibile con il testo integrale in caso di overflow
                AnimatedVisibility(visible = isExpanded) {
                    Column(modifier = Modifier.padding(top = 10.dp)) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                        Spacer(modifier = Modifier.height(6.dp))
                        if (hasSubtitleOverflow) {
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                        Text(
                            text = detailText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }

    /**
     * Tabella comparativa dei premi conquistati da P1 e P2 nelle sole partite condivise.
     * 🎨 STILE: Ogni riga usa pillole numeriche con tinteggiatura del colore giocatore per
     * evidenziare immediatamente chi ha conquistato più volte ciascun riconoscimento.
     */
    @Composable
    fun VsAwardsComparisonCard(
        stats: HeadToHeadStats,
        modifier: Modifier = Modifier
    ) {
        val p1Color = Color(stats.player1Color)
        val p2Color = Color(stats.player2Color)

        Card(
            modifier = modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                VsSectionHeader(
                    title = stringResource(R.string.titolo_premi_condivisi_vs),
                    compact = true,
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (stats.awardsComparison.isEmpty()) {
                    Text(
                        text = stringResource(R.string.msg_nessun_premio_vs),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    // Intestazione colonne con badge colore dedicati a P1 e P2
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier.width(74.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = p1Color.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, p1Color.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                AutoResizedText(
                                    text = stats.player1Name,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Box(
                                    modifier = Modifier
                                        .width(20.dp)
                                        .height(2.5.dp)
                                        .clip(CircleShape)
                                        .background(p1Color)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        Surface(
                            modifier = Modifier.width(74.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = p2Color.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, p2Color.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                AutoResizedText(
                                    text = stats.player2Name,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Box(
                                    modifier = Modifier
                                        .width(20.dp)
                                        .height(2.5.dp)
                                        .clip(CircleShape)
                                        .background(p2Color)
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        stats.awardsComparison.forEach { row ->
                            val p1WinsAward = row.p1Count > row.p2Count
                            val p2WinsAward = row.p2Count > row.p1Count

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Pillola conteggio Giocatore 1
                                    VsAwardCountBadge(
                                        count = row.p1Count,
                                        accentColor = p1Color,
                                        isLeading = p1WinsAward,
                                        modifier = Modifier.width(62.dp)
                                    )

                                    AutoResizedText(
                                        text = getAwardLabel(row.type),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp)
                                    )

                                    // Pillola conteggio Giocatore 2
                                    VsAwardCountBadge(
                                        count = row.p2Count,
                                        accentColor = p2Color,
                                        isLeading = p2WinsAward,
                                        modifier = Modifier.width(62.dp)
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
     * 🎨 STILE: Badge numerico compatto per i conteggi della tabella premi condivisi.
     */
    @Composable
    private fun VsAwardCountBadge(
        count: Int,
        accentColor: Color,
        isLeading: Boolean,
        modifier: Modifier = Modifier
    ) {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(9.dp),
            color = if (isLeading) {
                accentColor.copy(alpha = 0.18f)
            } else {
                Color.Transparent
            },
            border = if (isLeading) {
                BorderStroke(1.dp, accentColor.copy(alpha = 0.65f))
            } else {
                null
            }
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = if (isLeading) FontWeight.Black else FontWeight.SemiBold,
                    color = if (isLeading) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }

    /**
     * Converte l'identificativo puro `VsAwardType` nell'etichetta localizzata con emoji.
     */
    @Composable
    private fun getAwardLabel(type: VsAwardType): String {
        return when (type) {
            VsAwardType.CECCHINO -> "🎯 ${stringResource(R.string.premio_cecchino)}"
            VsAwardType.INARRESTABILE -> "🔥 ${stringResource(R.string.premio_inarrestabile)}"
            VsAwardType.GAMBERO -> "🦞 ${stringResource(R.string.premio_gambero)}"
            VsAwardType.FENICE -> "🦅 ${stringResource(R.string.premio_fenice)}"
            VsAwardType.DITTATORE -> "👑 ${stringResource(R.string.premio_dittatore)}"
            VsAwardType.PREDATORE -> "🐺 ${stringResource(R.string.premio_predatore)}"
            VsAwardType.TESTA_A_TESTA -> "🤝 ${stringResource(R.string.premio_testa_a_testa)}"
            VsAwardType.LUMACA -> "🐌 ${stringResource(R.string.premio_lumaca)}"
            VsAwardType.DIESEL -> "🚂 ${stringResource(R.string.premio_diesel)}"
        }
    }

    /**
     * Stato vuoto pulito per quando mancano giocatori o sfide condivise.
     */
    @Composable
    fun VsEmptyStateCard(
        title: String,
        description: String,
        modifier: Modifier = Modifier
    ) {
        Card(
            modifier = modifier,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                AutoResizedText(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }