    package com.n380.scorecounter.ui.creatematch

    import androidx.compose.animation.AnimatedVisibility
    import androidx.compose.animation.expandVertically
    import androidx.compose.animation.fadeIn
    import androidx.compose.animation.shrinkVertically
    import androidx.compose.animation.fadeOut
    import androidx.compose.animation.core.Animatable
    import androidx.compose.animation.core.FastOutSlowInEasing
    import androidx.compose.animation.core.Spring
    import androidx.compose.animation.core.spring
    import androidx.compose.animation.core.tween
    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.clickable
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.lazy.LazyRow
    import androidx.compose.foundation.lazy.items
    import androidx.compose.foundation.shape.CircleShape
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.foundation.text.KeyboardActions
    import androidx.compose.foundation.text.KeyboardOptions
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.automirrored.filled.TrendingDown
    import androidx.compose.material.icons.automirrored.filled.TrendingUp
    import androidx.compose.material.icons.filled.*
    import androidx.compose.material3.*
    import androidx.compose.runtime.*
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.draw.clip
    import androidx.compose.ui.focus.FocusManager
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.graphics.graphicsLayer
    import androidx.compose.ui.graphics.toArgb
    import androidx.compose.ui.graphics.vector.ImageVector
    import androidx.compose.ui.hapticfeedback.HapticFeedback
    import androidx.compose.ui.hapticfeedback.HapticFeedbackType
    import androidx.compose.ui.layout.onPlaced
    import androidx.compose.ui.layout.positionInParent
    import androidx.compose.ui.platform.LocalDensity
    import androidx.compose.ui.platform.SoftwareKeyboardController
    import androidx.compose.ui.res.stringResource
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.text.input.ImeAction
    import androidx.compose.ui.text.input.KeyboardType
    import androidx.compose.ui.text.style.TextOverflow
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.zIndex
    import com.n380.scorecounter.R
    import com.n380.scorecounter.ui.common.ScoreCounterTimePickerPage
    import androidx.compose.ui.window.Dialog
    import androidx.compose.ui.window.DialogProperties
    import com.n380.scorecounter.model.Player
    import com.n380.scorecounter.ui.common.AnimatedSelectableChip
    import com.n380.scorecounter.ui.common.AnimatedSelectableSurface
    import com.n380.scorecounter.ui.common.AutoResizedText
    import com.n380.scorecounter.ui.common.ClearInputButton
    import com.n380.scorecounter.ui.common.FadedRightEdgeWrapper
    import com.n380.scorecounter.ui.common.TonalActionPill
    import com.n380.scorecounter.ui.common.playerPalette
    import com.n380.scorecounter.ui.counter.PlayerAtTableCard
    import com.n380.scorecounter.viewmodel.MatchViewModel
    import kotlinx.coroutines.CoroutineScope
    import kotlinx.coroutines.delay
    import kotlinx.coroutines.launch
    import kotlin.math.abs

    /**
     * ====================================================================
     * COMPONENTI MODULARI CONDIVISI: SCHERMATA NUOVA SFIDA
     * ====================================================================
     * 🧠 CONCETTO ARCHITETTURALE (Single Source of Truth Visiva - Principio DRY):
     * Raccoglie in un unico file i 3 macro-blocchi della creazione partita
     * ("Regole del gioco", "Gestione partecipanti", "Tavolo partecipanti") e il dock
     * inferiore di avvio, garantendo coerenza estetica tra Smartphone, Tablet e Landscape.
     * ====================================================================
     */

    /**
     * Contenitore uniforme Material 3 Expressive per ciascuno dei 3 macro-blocchi.
     */
    @Composable
    fun MatchSectionCard(
        title: String,
        icon: ImageVector,
        modifier: Modifier = Modifier,
        compactMode: Boolean = false,
        trailingHeaderContent: (@Composable () -> Unit)? = null,
        content: @Composable ColumnScope.() -> Unit
    ) {
        val cardPadding = if (compactMode) 14.dp else 16.dp
        val badgeSize = if (compactMode) 32.dp else 36.dp
        val iconSize = if (compactMode) 18.dp else 20.dp

        Card(
            modifier = modifier,
            // SMUSSATURA MORBIDA COERENTE CON LE ALTRE SCHERMATE DELL'APP
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(cardPadding)
            ) {
                // Intestazione sezione con badge icona tonale (coerente con CreateMatchInfoDialog)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = if (compactMode) 8.dp else 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(badgeSize),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(iconSize)
                            )
                        }
                    }

                    AutoResizedText(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )

                    trailingHeaderContent?.invoke()
                }

                HorizontalDivider(
                    modifier = Modifier.padding(bottom = if (compactMode) 10.dp else 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )

                content()
            }
        }
    }

    /**
     * ====================================================================
     * PULSANTE "X" DI CANCELLAZIONE RAPIDA PER CAMPI DI TESTO
     * ====================================================================
     * 🧠 UX & COERENZA GRAFICA: Riutilizza l'helper condiviso 'ClearInputButton' da CommonUiComponents.kt
     * (utilizzato anche nella barra di ricerca di HomeScreen) per garantire identiche dimensioni (32.dp),
     * forma (8.dp), bordo, icona 'Clear' e feedback aptico su tutta l'applicazione.
     */
    @Composable
    fun ClearInputTrailingButton(
        onClear: () -> Unit,
        contentDescription: String? = null
    ) {
        ClearInputButton(
            onClick = onClear,
            contentDescription = contentDescription ?: stringResource(R.string.btn_cancella),
            modifier = Modifier.padding(end = 6.dp)
        )
    }

    /**
     * ====================================================================
     * ICONA DIREZIONALE ANIMATA PER CRITERIO DI VITTORIA (Più alto / Più basso)
     * ====================================================================
     * 🧠 MICRO-INTERAZIONE MATERIAL 3 EXPRESSIVE (graphicsLayer + Spring):
     * Quando `selected` diventa `true` (sia al tocco dell'utente sia applicando un preset),
     * l'icona compie uno scatto diagonale rapido lungo la direzione della propria freccia
     * (`+2.5.dp` sull'asse X e `-4.dp` verso l'alto per `isUpward = true`, oppure `+4.dp` verso
     * il basso per `isUpward = false`) con un leggero impulso di scala (`1.18f`), per poi
     * ristabilizzarsi al centro con una molla morbida.
     * L'uso di `graphicsLayer` evita qualsiasi ricalcolo di layout, mantenendo immobile il testo accanto.
     */
    @Composable
    fun AnimatedTrendIcon(
        imageVector: ImageVector,
        selected: Boolean,
        isUpward: Boolean,
        modifier: Modifier = Modifier
    ) {
        val density = LocalDensity.current
        val offsetY = remember { Animatable(0f) }
        val offsetX = remember { Animatable(0f) }
        val scale = remember { Animatable(1f) }

        // Evita di far scattare l'animazione al primo render quando si apre la schermata
        var isFirstRender by remember { mutableStateOf(true) }

        LaunchedEffect(selected) {
            if (isFirstRender) {
                isFirstRender = false
                return@LaunchedEffect
            }

            if (selected) {
                val peakY = with(density) { (if (isUpward) -4.dp else 4.dp).toPx() }
                val peakX = with(density) { 2.5.dp.toPx() }

                // 1. Slancio rapido verso la punta della freccia + ritorno elastico stabile
                launch {
                    offsetY.animateTo(
                        targetValue = peakY,
                        animationSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing)
                    )
                    offsetY.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }
                launch {
                    offsetX.animateTo(
                        targetValue = peakX,
                        animationSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing)
                    )
                    offsetX.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }
                launch {
                    scale.animateTo(
                        targetValue = 1.18f,
                        animationSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing)
                    )
                    scale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }
            } else {
                // Ripristino immediato se l'opzione viene deselezionata durante l'animazione
                launch { offsetY.snapTo(0f) }
                launch { offsetX.snapTo(0f) }
                launch { scale.snapTo(1f) }
            }
        }

        Icon(
            imageVector = imageVector,
            contentDescription = null,
            modifier = modifier.graphicsLayer {
                translationX = offsetX.value
                translationY = offsetY.value
                scaleX = scale.value
                scaleY = scale.value
            }
        )
    }

    /**
     * ====================================================================
     * MACRO-BLOCCO 1: REGOLE DEL GIOCO
     * ====================================================================
     */
    @Composable
    fun GameRulesSectionContent(
        viewModel: MatchViewModel,
        showError: Boolean,
        onClearError: () -> Unit,
        haptic: HapticFeedback,
        focusManager: FocusManager,
        keyboardController: SoftwareKeyboardController?,
        compactMode: Boolean = false
    ) {
        // 🧠 BARRA ANIMATA PRESET ATTIVO (Stile Material 3 Expressive):
        // Visibile ESCLUSIVAMENTE quando un preset di gioco è stato applicato (`viewModel.appliedPreset != null`).
        // Mantiene in memoria l'ultimo preset valido durante l'uscita per evitare lo scatto istantaneo
        // e permettere a `shrinkVertically + fadeOut` di completare la dissolvenza in modo fluido.
        val currentPreset = viewModel.appliedPreset
        val displayedPresetState = remember { mutableStateOf(currentPreset) }
        if (currentPreset != null) {
            displayedPresetState.value = currentPreset
        }

        AnimatedVisibility(
            visible = currentPreset != null,
            enter = expandVertically(
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            ) + fadeIn(
                animationSpec = tween(durationMillis = 240)
            ),
            exit = shrinkVertically(
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
            ) + fadeOut(
                animationSpec = tween(durationMillis = 200)
            )
        ) {
            displayedPresetState.value?.let { preset ->
                val presetIcon = GamePresetIcon.fromKey(preset.iconKey).icon

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // LATO SINISTRO: Icona + Dicitura "Preset: <Nome>"
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = presetIcon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            AutoResizedText(
                                text = stringResource(R.string.label_preset_attivo, preset.name),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // LATO DESTRO: Pulsante "Azzera" con accento rossastro coerente con le azioni di reset
                        TonalActionPill(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.resetGamePreset()
                                onClearError()
                            },
                            containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                            borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.RestartAlt,
                                contentDescription = stringResource(R.string.desc_reset_preset),
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.error
                            )
                            AutoResizedText(
                                text = stringResource(R.string.btn_azzera_preset),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        // INPUT: TITOLO SFIDA
        OutlinedTextField(
            value = viewModel.matchTitle,
            onValueChange = {
                val safeTitle = com.n380.scorecounter.model.InputLimits.clamp(
                    it,
                    com.n380.scorecounter.model.InputLimits.MAX_MATCH_TITLE_LENGTH
                )
                viewModel.matchTitle = safeTitle
                // Se l'utente scrive qualcosa, rimuoviamo l'eventuale segnale di errore rosso
                if (safeTitle.isNotBlank()) onClearError()
            },
            label = {
                AutoResizedText(
                    text = stringResource(R.string.hint_nome_sfida),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            modifier = Modifier.fillMaxWidth(),
            // Stondatura coerente a 12.dp (stile campi di testo)
            shape = RoundedCornerShape(12.dp),
            isError = showError && viewModel.matchTitle.isBlank(),
            // GESTIONE SPAZIO DINAMICO: se non c'è errore, impostiamo supportingText a null per far
            // collassare lo spazio vuoto inferiore e mantenere i titoli recenti vicini al campo.
            supportingText = if (showError && viewModel.matchTitle.isBlank()) {
                {
                    Text(
                        text = stringResource(R.string.err_nome_sfida_obbligatorio),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            } else null,
            leadingIcon = {
                val iconColor = if (showError && viewModel.matchTitle.isBlank()) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                }
                Icon(Icons.Default.VideogameAsset, contentDescription = null, tint = iconColor)
            },
            // Pulsante "X" rapido visibile solo se il titolo non è vuoto (riutilizza ClearInputButton condiviso)
            trailingIcon = if (viewModel.matchTitle.isNotEmpty()) {
                {
                    ClearInputTrailingButton(
                        onClear = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            viewModel.matchTitle = ""
                        }
                    )
                }
            } else null,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onDone = { keyboardController?.hide() })
        )

        // CRONOLOGIA TITOLI RECENTI (SISTEMA DI SUGGERIMENTO RAPIDO)
        // Senza padding inferiore perché il `HorizontalDivider` subito sotto gestisce già il ritmo
        // simmetrico (`12.dp` in portrait, `8.dp` in landscape), coerente con `Giocatori rapidi`.
        if (viewModel.matchTitleHistory.isNotEmpty()) {
            Column(
                modifier = Modifier.padding(top = if (compactMode) 8.dp else 12.dp)
            ) {
                AutoResizedText(
                    text = stringResource(R.string.label_titoli_recenti).removeSuffix(":"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 6.dp, start = 2.dp)
                )

                // Wrapper con sfumatura sul bordo destro per segnalare lo scorrimento orizzontale
                FadedRightEdgeWrapper(modifier = Modifier.fillMaxWidth()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                        // 🧠 PADDING ORIZZONTALE MARGINE SINISTRO (start = 6.dp):
                        // Previene il taglio/clip del bordo esterno della prima chip selezionata a sinistra
                        contentPadding = PaddingValues(start = 6.dp, end = 36.dp)
                    ) {
                        items(viewModel.matchTitleHistory) { recentTitle ->
                            val isSelected = viewModel.matchTitle == recentTitle

                            AnimatedSelectableChip(
                                text = recentTitle,
                                isSelected = isSelected,
                                onClick = {
                                    haptic.performHapticFeedback(
                                        if (isSelected) HapticFeedbackType.LongPress
                                        else HapticFeedbackType.Confirm
                                    )
                                    // Logica Toggle: deseleziona se già attivo, altrimenti compila il campo
                                    if (isSelected) {
                                        viewModel.matchTitle = ""
                                    } else {
                                        viewModel.matchTitle = recentTitle
                                        onClearError()
                                    }
                                    focusManager.clearFocus()
                                }
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = if (compactMode) 8.dp else 12.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)
        )

        // SELETTORE CRITERIO DI VITTORIA (Più alto vs Più basso)
        // `bottom = 2.dp` compensa i 4.dp invisibili superiori del touch target (48.dp su 40.dp visivi)
        // di `SegmentedButton`, mantenendo una distanza reale di 6.dp coerente con `Titoli recenti`.
        AutoResizedText(
            text = stringResource(R.string.label_criterio_vittoria).removeSuffix(":"),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 2.dp, start = 2.dp)
        )

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth()
        ) {
            // Pulsante 1: Vince il punteggio più alto (con freccia ascendente animata)
            SegmentedButton(
                selected = !viewModel.isLowestScoreWins,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    viewModel.isLowestScoreWins = false
                },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                icon = {
                    AnimatedTrendIcon(
                        imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                        selected = !viewModel.isLowestScoreWins,
                        isUpward = true,
                        modifier = Modifier.size(18.dp)
                    )
                }
            ) {
                AutoResizedText(
                    text = stringResource(R.string.opt_piu_alto),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge
                )
            }

            // Pulsante 2: Vince il punteggio più basso (con freccia discendente animata)
            SegmentedButton(
                selected = viewModel.isLowestScoreWins,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    viewModel.isLowestScoreWins = true
                },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                icon = {
                    AnimatedTrendIcon(
                        imageVector = Icons.AutoMirrored.Filled.TrendingDown,
                        selected = viewModel.isLowestScoreWins,
                        isUpward = false,
                        modifier = Modifier.size(18.dp)
                    )
                }
            ) {
                AutoResizedText(
                    text = stringResource(R.string.opt_piu_basso),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        // `top = 8.dp` (4.dp in landscape) compensa i 4.dp invisibili inferiori del touch target di
        // `SegmentedButton` (`4.dp` + `8.dp` = `12.dp` visivi sopra, `12.dp` sotto; `8.dp` / `8.dp` in landscape).
        HorizontalDivider(
            modifier = Modifier.padding(
                top = if (compactMode) 4.dp else 8.dp,
                bottom = if (compactMode) 8.dp else 12.dp
            ),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)
        )

        // SEZIONE LIMITI DI FINE PARTITA (Opzionali: Traguardo e/o Durata massima)
        // `bottom = 2.dp` si somma agli 8.dp riservati da `OutlinedTextField` (e da `Durata sfida`)
        // per l'etichetta flottante: offre respiro quando `Traguardo` fluttua in alto senza creare eccessi.
        AutoResizedText(
            text = stringResource(R.string.label_limiti_sfida),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 2.dp, start = 2.dp)
        )

        // 🧠 RIGA OPZIONI REGOLE: TRAGUARDO CORTO + DURATA MASSIMA PARTITA
        // OutlinedTextField riserva 8.dp in alto per l'etichetta flottante (`label`).
        // Usando `IntrinsicSize.Min` sulla Row e `padding(top = 8.dp).fillMaxHeight()` sul pulsante
        // Durata max, i bordi superiori e inferiori dei due controlli coincidono perfettamente.
        var showMaxDurationPicker by remember { mutableStateOf(false) }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // LATO SINISTRO: PUNTEGGIO TRAGUARDO (Opzionale)
            val isTargetScoreActive = (viewModel.targetScore.toIntOrNull() ?: 0) > 0

            OutlinedTextField(
                value = viewModel.targetScore,
                onValueChange = { newValue ->
                    if (newValue.isEmpty() || (newValue.length <= com.n380.scorecounter.model.InputLimits.MAX_TARGET_SCORE_DIGITS && newValue.all { it.isDigit() })) {
                        viewModel.targetScore = newValue
                    }
                },
                label = {
                    AutoResizedText(
                        text = stringResource(R.string.label_traguardo_corto),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                modifier = Modifier.weight(1.15f),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                shape = RoundedCornerShape(12.dp),
                colors = if (isTargetScoreActive) {
                    OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.14f),
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.50f),
                        focusedLabelColor = MaterialTheme.colorScheme.primary,
                        unfocusedLabelColor = MaterialTheme.colorScheme.primary
                    )
                } else {
                    OutlinedTextFieldDefaults.colors()
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = if (viewModel.targetScore.isNotEmpty()) {
                    {
                        ClearInputTrailingButton(
                            onClear = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                viewModel.targetScore = ""
                            }
                        )
                    }
                } else null
            )

            // LATO DESTRO: DURATA MASSIMA PARTITA (Stile unificato con i chip selezionabili dell'app)
            // Riutilizza `AnimatedSelectableSurface` (raggio 20.dp, sfondo `surfaceVariant` al 60% da
            // inattivo, `primaryContainer` + bordo `primary` da 2.dp quando attivo) per differenziarlo
            // chiaramente dai campi di testo a raggio 12.dp come `Nome della sfida` e `Traguardo`.
            val isMaxDurationActive = (viewModel.maxDurationSeconds ?: 0L) > 0L
            val formattedDurationText = remember(viewModel.maxDurationSeconds) {
                viewModel.maxDurationSeconds?.let { totalSecs ->
                    val hrs = (totalSecs / 3600).toInt()
                    val mins = ((totalSecs % 3600) / 60).toInt()
                    if (hrs > 0) String.format(java.util.Locale.getDefault(), "%dh %02dm", hrs, mins)
                    else String.format(java.util.Locale.getDefault(), "%d min", mins)
                } ?: ""
            }

            AnimatedSelectableSurface(
                isSelected = isMaxDurationActive,
                onClick = {
                    // Il feedback aptico `Confirm` è già gestito internamente da `AnimatedSelectableSurface`
                    focusManager.clearFocus()
                    showMaxDurationPicker = true
                },
                shapeRadius = 20.dp,
                // Bounce attenuato (1.02f anziché 1.04f) per restare in linea con l'effetto molla dei chip
                // evitando che il bordo destro sporga visivamente rispetto a `SegmentedButton` e `OutlinedTextField`.
                selectedScale = 1.02f,
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 8.dp) // Compensa esattamente lo spazio dell'etichetta flottante di OutlinedTextField
                    .fillMaxHeight()
                    .zIndex(if (isMaxDurationActive) 1f else 0f)
            ) { contentColor ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = if (isMaxDurationActive) 10.dp else 12.dp,
                            end = if (isMaxDurationActive) 8.dp else 12.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (isMaxDurationActive) {
                        Arrangement.Start
                    } else {
                        Arrangement.Center
                    }
                ) {
                    Icon(
                        imageVector = Icons.Filled.Alarm,
                        contentDescription = null,
                        // Segue il `contentColor` animato (`onSurfaceVariant` inattivo, `onPrimaryContainer` attivo)
                        tint = contentColor,
                        modifier = Modifier.size(18.dp)
                    )

                    Spacer(modifier = Modifier.width(if (isMaxDurationActive) 5.dp else 6.dp))

                    AutoResizedText(
                        text = if (isMaxDurationActive) {
                            formattedDurationText
                        } else {
                            stringResource(R.string.label_durata_max_partita)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isMaxDurationActive) FontWeight.ExtraBold else FontWeight.Medium,
                        color = contentColor,
                        // Da attivo riempie lo spazio fino alla `X`; da inattivo (`fill = false`) resta centrato
                        // insieme all'icona, ridimensionandosi automaticamente solo se il testo è troppo lungo.
                        modifier = Modifier.weight(1f, fill = isMaxDurationActive)
                    )

                    if (isMaxDurationActive) {
                        Spacer(modifier = Modifier.width(4.dp))

                        // Usa direttamente `ClearInputButton` (senza il padding extra di `ClearInputTrailingButton`)
                        // con colori calibrati su `onPrimaryContainer` per garantire contrasto pieno sul `primaryContainer`.
                        ClearInputButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                viewModel.setInitialMaxDuration(null)
                            },
                            contentDescription = stringResource(R.string.btn_cancella),
                            tint = contentColor,
                            containerColor = contentColor.copy(alpha = 0.14f),
                            borderColor = contentColor.copy(alpha = 0.32f)
                        )
                    }
                }
            }
        }

        // 🧠 DIALOGO SELETTORE DURATA MASSIMA (ScoreCounterTimePickerPage Condiviso)
        if (showMaxDurationPicker) {
            val initialSecs = viewModel.maxDurationSeconds ?: 0L
            val initHour = (initialSecs / 3600).toInt()
            val initMin = ((initialSecs % 3600) / 60).toInt()

            Dialog(
                onDismissRequest = { showMaxDurationPicker = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .widthIn(max = 440.dp)
                        .padding(16.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                ) {
                    ScoreCounterTimePickerPage(
                        title = stringResource(R.string.label_durata_max_partita),
                        initialHour = initHour,
                        initialMinute = initMin,
                        isEndBound = false,
                        onBack = { showMaxDurationPicker = false },
                        onConfirmTime = { hour, minute ->
                            val totalSecs = (hour * 3600L) + (minute * 60L)
                            val selectedSecs = if (totalSecs > 0L) totalSecs else null
                            viewModel.setInitialMaxDuration(selectedSecs)
                            showMaxDurationPicker = false
                        },
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
    }

    /**
     * ====================================================================
     * MACRO-BLOCCO 2: GESTIONE PARTECIPANTI (Giocatori Rapidi + Manuale)
     * ====================================================================
     */
    @Composable
    fun ParticipantsInputSectionContent(
        viewModel: MatchViewModel,
        newPlayerName: String,
        onNewPlayerNameChange: (String) -> Unit,
        onShowFavoritesDialog: () -> Unit,
        haptic: HapticFeedback,
        focusManager: FocusManager,
        compactMode: Boolean = false
    ) {
        // RIGA SUPERIORE: Titolo "Giocatori rapidi" + Pillola "Gestisci"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.label_giocatori_rapidi).removeSuffix(":"),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            TonalActionPill(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    onShowFavoritesDialog()
                }
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(15.dp)
                )
                AutoResizedText(
                    text = stringResource(R.string.btn_gestisci),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // CAROSELLO GIOCATORI RAPIDI PREFERITI
        if (viewModel.favoriteNames.isNotEmpty()) {
            FadedRightEdgeWrapper(modifier = Modifier.fillMaxWidth()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                    // 🧠 PADDING ORIZZONTALE MARGINE SINISTRO (start = 6.dp):
                    // Previene il taglio/clip del bordo esterno della prima chip selezionata a sinistra
                    contentPadding = PaddingValues(start = 6.dp, end = 36.dp)
                ) {
                    items(viewModel.favoritePlayers) { favPlayer ->
                        val isAlreadyAtTable = viewModel.players.any {
                            it.name.equals(favPlayer.name, ignoreCase = true)
                        }
                        // 🧠 EREDITARIETÀ COLORE PREFERITO:
                        // Se il preferito ha un colore associato, lo passiamo alla chip in anteprima.
                        val preferredColor = favPlayer.color?.let { Color(it) }

                        AnimatedSelectableChip(
                            text = favPlayer.name,
                            isSelected = isAlreadyAtTable,
                            customColor = preferredColor,
                            onClick = {
                                if (!isAlreadyAtTable) {
                                    // Se il giocatore rapido ha un colore salvato usa quello;
                                    // altrimenti pesca un colore non ancora usato dalla palette.
                                    val finalColor = favPlayer.color ?: run {
                                        val usedColors = viewModel.players.map { it.color }
                                        val availableColors =
                                            playerPalette.filter { it.toArgb() !in usedColors }
                                        if (availableColors.isNotEmpty()) availableColors.random()
                                            .toArgb()
                                        else playerPalette.random().toArgb()
                                    }
                                    viewModel.addPlayer(favPlayer.name, finalColor)
                                } else {
                                    if (viewModel.players.size == 1) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    val playerToRemove = viewModel.players.find {
                                        it.name.equals(favPlayer.name, ignoreCase = true)
                                    }
                                    playerToRemove?.let { viewModel.removePlayer(it) }
                                }
                            }
                        )
                    }
                }
            }
        } else {
            Text(
                text = stringResource(R.string.msg_nessun_giocatore_rapido),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = if (compactMode) 8.dp else 12.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)
        )

        // SEZIONE AGGIUNTA MANUALE
        // `bottom = 2.dp` si uniforma a `Limiti sfida (opzionali)`: sommato agli 8.dp riservati da
        // `OutlinedTextField` per la label flottante mantiene la stessa spaziatura tra le due card.
        Text(
            text = stringResource(R.string.label_aggiungi_manualmente).removeSuffix(":"),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 2.dp, start = 2.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = newPlayerName,
                onValueChange = { input ->
                    onNewPlayerNameChange(
                        com.n380.scorecounter.model.InputLimits.clamp(
                            input,
                            com.n380.scorecounter.model.InputLimits.MAX_PLAYER_NAME_LENGTH
                        )
                    )
                },
                modifier = Modifier.weight(1f),
                label = {
                    Text(
                        text = stringResource(R.string.hint_nome_giocatore),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                shape = RoundedCornerShape(12.dp),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
            )

            val trimmedPlayerName = newPlayerName.trim()
            val isAddPlayerEnabled = trimmedPlayerName.isNotEmpty() && viewModel.players.none {
                it.name.equals(trimmedPlayerName, ignoreCase = true)
            }

            // 🧠 ALLINEAMENTO ALTEZZA CON OUTLINEDTEXTFIELD E STONDATURA DA PULSANTE:
            // OutlinedTextField con label riserva 8.dp in alto per l'etichetta fluttuante;
            // combinando `IntrinsicSize.Min` sulla Row con `padding(top = 8.dp).fillMaxHeight()`
            // il pulsante mantiene la stessa altezza del riquadro bordato del campo nome (anche con
            // font di sistema ingranditi), mentre `RoundedCornerShape(20.dp)` lo differenzia dal
            // campo di testo (`12.dp`) allineandolo allo stile di `Durata sfida` e delle pillole piene.
            Button(
                onClick = {
                    if (isAddPlayerEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        val usedColors = viewModel.players.map { it.color }
                        val availableColors = playerPalette.filter { it.toArgb() !in usedColors }
                        val finalColor = if (availableColors.isNotEmpty()) availableColors.random() else playerPalette.random()

                        viewModel.addPlayer(trimmedPlayerName, finalColor.toArgb())
                        onNewPlayerNameChange("")
                    }
                },
                modifier = Modifier
                    .padding(top = 8.dp)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(20.dp),
                border = if (isAddPlayerEnabled) null else BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                ),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isAddPlayerEnabled) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                    contentColor = if (isAddPlayerEnabled) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                )
            ) {
                Text(
                    text = stringResource(R.string.btn_aggiungi),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    /**
     * ====================================================================
     * BADGE CONTATORE PARTECIPANTI NON-CLICCABILE (Condiviso Portrait/Landscape)
     * ====================================================================
     * 🧠 FIX AFFORDANCE VISIVA:
     * Usiamo `CircleShape` con tinta traslucida (`primary.copy(alpha = 0.12f)`) e bordo delicato
     * al posto di un quadrato pieno `primary`, così l'indicatore si legge immediatamente come
     * contatore di sola lettura e non viene scambiato per un pulsante interattivo.
     */
    @Composable
    fun ParticipantsCounterBadge(count: Int) {
        Surface(
            modifier = Modifier.defaultMinSize(minWidth = 28.dp, minHeight = 28.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            ) {
                Text(
                    text = "$count",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    /**
     * ====================================================================
     * EMPTY STATE UNIFICATO PER IL TAVOLO PARTECIPANTI
     * ====================================================================
     */
    @Composable
    fun EmptyTablePlaceholder(modifier: Modifier = Modifier) {
        Surface(
            modifier = modifier,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Filled.PersonAdd,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(34.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                AutoResizedText(
                    text = stringResource(R.string.msg_tavolo_vuoto),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.outline,
                    fontWeight = FontWeight.Bold
                )
                AutoResizedText(
                    text = stringResource(R.string.desc_tavolo_vuoto),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)
                )
            }
        }
    }

    /**
     * ====================================================================
     * ANIMAZIONE FLUIDA RIORDINO CARD IN COLONNA (Material 3 Expressive)
     * ====================================================================
     * 🧠 CONCETTO DIDATTICO (onPlaced + Animatable Spring):
     * In Portrait il "Tavolo partecipanti" è inserito in una `Column` scorrevole,
     * dove non è possibile annidare una `LazyColumn`. Abbinando `key(player.name)`
     * a questo modificatore, ogni card memorizza la propria coordinata verticale `Y`
     * precedente (`onPlaced`) e, quando cambia ordine, anima fluidamente lo scarto
     * tramite `graphicsLayer` con fisica `spring` e priorità visiva (`zIndex`).
     */
    @Composable
    fun Modifier.animateColumnItemPlacement(
        isPriorityMover: Boolean = false
    ): Modifier {
        val offsetY = remember { Animatable(0f) }
        var lastY by remember { mutableStateOf<Float?>(null) }
        val scope = rememberCoroutineScope()
        val isMoving = abs(offsetY.value) > 0.5f

        return this
            .zIndex(if (isMoving && isPriorityMover) 1f else 0f)
            .onPlaced { coordinates ->
                val newY = coordinates.positionInParent().y
                val previousY = lastY
                lastY = newY
                if (previousY != null && previousY != newY) {
                    val deltaY = previousY - newY
                    scope.launch {
                        offsetY.snapTo(offsetY.value + deltaY)
                        offsetY.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(
                                dampingRatio = 0.82f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                    }
                }
            }
            .graphicsLayer {
                translationY = offsetY.value
                val activeProgress = (abs(offsetY.value) / 120f).coerceIn(0f, 1f)
                val scale = if (isPriorityMover) 1f + (0.015f * activeProgress) else 1f
                scaleX = scale
                scaleY = scale
            }
    }

    /**
     * ====================================================================
     * SINGOLA RIGA GIOCATORE AL TAVOLO CON LOGICA DI RIMOZIONE + UNDO
     * (Preserva al 100% l'estetica originale di PlayerAtTableCard)
     * ====================================================================
     */
    @Composable
    fun TablePlayerRowItem(
        player: Player,
        index: Int,
        totalCount: Int,
        isNavigating: Boolean,
        viewModel: MatchViewModel,
        onEditPlayer: (Player) -> Unit,
        snackbarHostState: SnackbarHostState,
        coroutineScope: CoroutineScope,
        modifier: Modifier = Modifier,
        onPlayerMoved: ((String) -> Unit)? = null
    ) {
        val msgRimozione = stringResource(R.string.msg_giocatore_rimosso, player.name)
        val btnAnnullaUndo = stringResource(R.string.btn_annulla_undo)

        Box(modifier = modifier) {
            PlayerAtTableCard(
                player = player,
                isFirst = index == 0,
                isLast = index == totalCount - 1,
                onMoveUp = {
                    onPlayerMoved?.invoke(player.name)
                    viewModel.movePlayer(index, index - 1)
                },
                onMoveDown = {
                    onPlayerMoved?.invoke(player.name)
                    viewModel.movePlayer(index, index + 1)
                },
                onEdit = { onEditPlayer(player) },
                onRemove = {
                    // Guard Statement: blocca l'esecuzione se l'app sta già navigando
                    if (!isNavigating) {
                        val removedIndex = index
                        val removedPlayer = player
                        viewModel.removePlayer(player)

                        coroutineScope.launch {
                            launch {
                                delay(3000L)
                                snackbarHostState.currentSnackbarData?.dismiss()
                            }
                            val result = snackbarHostState.showSnackbar(
                                message = msgRimozione,
                                actionLabel = btnAnnullaUndo,
                                duration = SnackbarDuration.Indefinite
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                viewModel.restorePlayer(removedIndex, removedPlayer)
                            }
                        }
                    }
                }
            )
        }
    }

    /**
     * ====================================================================
     * BARRA INFERIORE DI AVVIO SFIDA (Portrait Smartphone & Tablet)
     * ====================================================================
     */
    @Composable
    fun StartMatchBottomDock(
        canStart: Boolean,
        onStartClick: () -> Unit
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background.copy(alpha = 0.96f),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Button(
                    onClick = onStartClick,
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .height(60.dp),
                    shape = RoundedCornerShape(18.dp),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = if (canStart) 6.dp else 0.dp
                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (canStart)
                            MaterialTheme.colorScheme.primaryContainer
                        else
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                        contentColor = if (canStart)
                            MaterialTheme.colorScheme.onPrimaryContainer
                        else
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = stringResource(R.string.desc_inizia_icon),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(26.dp)
                    )
                    Text(
                        text = stringResource(R.string.btn_inizia_sfida),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }