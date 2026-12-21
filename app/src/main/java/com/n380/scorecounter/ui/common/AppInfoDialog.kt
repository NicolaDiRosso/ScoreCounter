    package com.n380.scorecounter.ui.common

    import android.content.res.Configuration
    import androidx.annotation.StringRes
    import androidx.compose.animation.AnimatedVisibility
    import androidx.compose.animation.core.FastOutSlowInEasing
    import androidx.compose.animation.core.animateFloatAsState
    import androidx.compose.animation.core.tween
    import androidx.compose.animation.expandVertically
    import androidx.compose.animation.fadeIn
    import androidx.compose.animation.fadeOut
    import androidx.compose.animation.shrinkVertically
    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.clickable
    import androidx.compose.foundation.interaction.MutableInteractionSource
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.lazy.grid.GridCells
    import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
    import androidx.compose.foundation.lazy.grid.itemsIndexed
    import androidx.compose.foundation.rememberScrollState
    import androidx.compose.foundation.shape.CircleShape
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.foundation.verticalScroll
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.automirrored.filled.MenuBook
    import androidx.compose.material.icons.automirrored.filled.ShowChart
    import androidx.compose.material.icons.automirrored.filled.TrendingUp
    import androidx.compose.material.icons.filled.*
    import androidx.compose.material3.*
    import androidx.compose.runtime.*
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.draw.clip
    import androidx.compose.ui.graphics.graphicsLayer
    import androidx.compose.ui.graphics.vector.ImageVector
    import androidx.compose.ui.hapticfeedback.HapticFeedbackType
    import androidx.compose.ui.platform.LocalConfiguration
    import androidx.compose.ui.platform.LocalHapticFeedback
    import androidx.compose.ui.res.stringResource
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.text.style.TextAlign
    import androidx.compose.ui.text.style.TextOverflow
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.window.Dialog
    import androidx.compose.ui.window.DialogProperties
    import com.n380.scorecounter.R

    /**
     * ====================================================================
     * MODELLI DATI UNIFICATI PER I DIALOG INFORMATIVI (ScoreCounter)
     * ====================================================================
     */

    /**
     * Singola riga puntata all'interno di una card raggruppata
     * (Segnaposto circolare + Parola chiave in grassetto + Descrizione).
     */
    data class InfoBulletItem(
        val icon: ImageVector,
        @StringRes val keywordRes: Int,
        @StringRes val descRes: Int
    )

    /**
     * Singola card semplice (utilizzabile sia in modalità espandibile a tendina
     * sia come scheda compatta sempre aperta).
     */
    data class InfoSimpleCardItem(
        @StringRes val titleRes: Int,
        @StringRes val msgRes: Int
    )

    /**
     * Macro-sezione raggruppata con intestazione propria, divisore e lista di sotto-voci puntate.
     */
    data class InfoGroupedSectionItem(
        @StringRes val sectionTitleRes: Int,
        val sectionIcon: ImageVector,
        val bullets: List<InfoBulletItem>
    )

    /**
     * Strategia di contenuto supportata dal dialog unificato:
     * - [SimpleCards]: Lista di card singole (espandibili a fisarmonica o sempre aperte).
     * - [GroupedSections]: Lista di macro-sezioni con elenco puntato strutturato
     *   (espandibili/richiudibili se [collapsible] = true, con stato iniziale definito da [initiallyExpanded]).
     */
    sealed interface AppInfoContent {
        data class SimpleCards(
            val items: List<InfoSimpleCardItem>,
            val expandable: Boolean = true
        ) : AppInfoContent

        data class GroupedSections(
            val sections: List<InfoGroupedSectionItem>,
            val collapsible: Boolean = true,
            val initiallyExpanded: Boolean = false
        ) : AppInfoContent
    }

    /**
     * Configurazione completa per istanziare qualsiasi dialog informativo o guida dell'app.
     */
    data class AppInfoDialogConfig(
        @StringRes val titleRes: Int,
        @StringRes val subtitleRes: Int? = null,
        val headerIcon: ImageVector = Icons.Filled.Info,
        @StringRes val headerIconDescRes: Int? = R.string.desc_info_icon,
        val dismissOnClickOutside: Boolean = true,
        val content: AppInfoContent
    )

    /**
     * ====================================================================
     * PRESET PRONTI ALL'USO PER I 3 DIALOG PRINCIPALI DELL'APP
     * ====================================================================
     */
    object AppInfoPresets {

        /**
         * 1. Dialog "Info funzionalità" (Schermata partita - CounterScreen):
         *    7 card espandibili con altezza dialog aderente al contenuto e scorrimento interno.
         */
        fun featureInfo(): AppInfoDialogConfig = AppInfoDialogConfig(
            titleRes = R.string.titolo_info_funzionalita,
            subtitleRes = R.string.desc_info_funzionalita,
            headerIcon = Icons.Filled.Info,
            headerIconDescRes = R.string.desc_info_icon,
            dismissOnClickOutside = true,
            content = AppInfoContent.SimpleCards(
                expandable = true,
                items = listOf(
                    InfoSimpleCardItem(R.string.titolo_info_punteggio, R.string.msg_info_punteggio),
                    InfoSimpleCardItem(R.string.titolo_info_fire, R.string.msg_info_fire),
                    InfoSimpleCardItem(R.string.titolo_info_manuale, R.string.msg_info_manuale),
                    InfoSimpleCardItem(R.string.titolo_info_cronologia, R.string.msg_info_cronologia),
                    InfoSimpleCardItem(R.string.titolo_info_dado, R.string.msg_info_dado),
                    InfoSimpleCardItem(R.string.titolo_info_timer, R.string.msg_info_timer),
                    InfoSimpleCardItem(R.string.titolo_info_sorteggio, R.string.msg_info_sorteggio)
                )
            )
        )

        /**
         * 2. Dialog "Guida alla nuova sfida" (Creazione partita - CreateMatchScreen):
         *    3 macro-card raggruppate compatte all'apertura (chiuse di default),
         *    così l'utente può espandere liberamente solo le sezioni che desidera leggere.
         */
        fun createMatchInfo(): AppInfoDialogConfig = AppInfoDialogConfig(
            titleRes = R.string.titolo_info_nuova_sfida,
            subtitleRes = null,
            headerIcon = Icons.Filled.Info,
            headerIconDescRes = R.string.desc_info_icon,
            dismissOnClickOutside = true,
            content = AppInfoContent.GroupedSections(
                collapsible = true,
                initiallyExpanded = false,
                sections = listOf(
                    // CARD 1: Regole del gioco
                    InfoGroupedSectionItem(
                        sectionTitleRes = R.string.titolo_regole_gioco,
                        sectionIcon = Icons.AutoMirrored.Filled.MenuBook,
                        bullets = listOf(
                            InfoBulletItem(Icons.Default.BookmarkBorder, R.string.label_regola_preset, R.string.desc_regola_preset),
                            InfoBulletItem(Icons.Filled.SportsEsports, R.string.label_regola_nome, R.string.desc_regola_nome),
                            InfoBulletItem(Icons.Filled.History, R.string.label_regola_recenti, R.string.desc_regola_recenti),
                            InfoBulletItem(Icons.AutoMirrored.Filled.TrendingUp, R.string.label_regola_punteggio, R.string.desc_regola_punteggio),
                            InfoBulletItem(Icons.Filled.EmojiEvents, R.string.label_regola_traguardo, R.string.desc_regola_traguardo),
                            InfoBulletItem(Icons.Filled.Alarm, R.string.info_durata_sfida_titolo, R.string.info_durata_sfida_desc)
                        )
                    ),
                    // CARD 2: Gestione partecipanti
                    InfoGroupedSectionItem(
                        sectionTitleRes = R.string.titolo_gestione_partecipanti,
                        sectionIcon = Icons.Filled.PersonAddAlt1,
                        bullets = listOf(
                            InfoBulletItem(Icons.Filled.Group, R.string.label_partecipanti_rapidi, R.string.desc_partecipanti_rapidi),
                            InfoBulletItem(Icons.Filled.PersonAdd, R.string.label_partecipanti_manuale, R.string.desc_partecipanti_manuale)
                        )
                    ),
                    // CARD 3: Tavolo partecipanti
                    InfoGroupedSectionItem(
                        sectionTitleRes = R.string.titolo_tavolo_partecipanti,
                        sectionIcon = Icons.Filled.Groups,
                        bullets = listOf(
                            InfoBulletItem(Icons.Filled.SwapVert, R.string.label_tavolo_ordine, R.string.desc_tavolo_ordine),
                            InfoBulletItem(Icons.Filled.Edit, R.string.label_tavolo_modifica, R.string.desc_tavolo_modifica)
                        )
                    )
                )
            )
        )

        /**
         * 3. Dialog "Come leggere il grafico" (Analisi e Risultati):
         *    5 schede espandibili a fisarmonica (compattate di default per una consultazione pulita),
         *    che riutilizzano lo stesso componente `AppInfoContent.SimpleCards` (principio DRY).
         */
        fun chartGuide(): AppInfoDialogConfig = AppInfoDialogConfig(
            titleRes = R.string.titolo_guida_grafico,
            subtitleRes = R.string.desc_guida_grafico,
            headerIcon = Icons.AutoMirrored.Filled.ShowChart,
            headerIconDescRes = R.string.desc_info_grafico,
            dismissOnClickOutside = true,
            content = AppInfoContent.SimpleCards(
                expandable = true,
                items = listOf(
                    InfoSimpleCardItem(R.string.titolo_guida_punti, R.string.msg_guida_punti),
                    InfoSimpleCardItem(R.string.titolo_guida_tempo, R.string.msg_guida_tempo),
                    InfoSimpleCardItem(R.string.titolo_guida_pallini, R.string.msg_guida_pallini),
                    InfoSimpleCardItem(R.string.titolo_guida_sorpassi, R.string.msg_guida_sorpassi),
                    InfoSimpleCardItem(R.string.titolo_guida_zoom, R.string.msg_guida_zoom)
                )
            )
        )
    }

    /**
     * ====================================================================
     * ANIMAZIONE D'INGRESSO A CASCATA (Staggered Reveal su graphicsLayer)
     * ====================================================================
     * Applica una comparsa sfalsata per indice (55 ms per elemento) operando
     * esclusivamente sul layer grafico GPU (`graphicsLayer`), senza provocare
     * ricalcoli del layout e garantendo fluidità anche su dispositivi di fascia media.
     */
    @Composable
    private fun dialogStaggeredModifier(
        index: Int,
        started: Boolean
    ): Modifier {
        val delay = (index * 55).coerceAtMost(240)
        val alpha by animateFloatAsState(
            targetValue = if (started) 1f else 0f,
            animationSpec = tween(
                durationMillis = 260,
                delayMillis = delay,
                easing = FastOutSlowInEasing
            ),
            label = "dialogItemAlpha"
        )
        val offsetY by animateFloatAsState(
            targetValue = if (started) 0f else 22f,
            animationSpec = tween(
                durationMillis = 300,
                delayMillis = delay,
                easing = FastOutSlowInEasing
            ),
            label = "dialogItemOffsetY"
        )
        return Modifier.graphicsLayer {
            this.alpha = alpha
            translationY = offsetY
        }
    }

    /**
     * ====================================================================
     * SMART DISPATCHER ADATTIVO (Landscape Split-Screen & Portrait Modal)
     * ====================================================================
     * Uniforma il Design System Material 3 Expressive su tutti i dialog informativi:
     * - Nessun riquadro esterno superfluo attorno alle card ("scatola dentro scatola").
     * - Badge tonale con bordo sull'icona dell'intestazione.
     * - Contenitore radice a dimensione fissa nel `Dialog` per evitare il
     *   ridimensionamento continuo della finestra Android (`WindowManager`) durante
     *   l'espansione/compressione delle card, rendendo l'animazione fluida a 60/120 fps.
     */
    @Composable
    fun AppInfoDialog(
        config: AppInfoDialogConfig,
        onDismissRequest: () -> Unit
    ) {
        val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

        if (isLandscape) {
            AppInfoDialogLandscape(
                config = config,
                onDismissRequest = onDismissRequest
            )
        } else {
            AppInfoDialogPortrait(
                config = config,
                onDismissRequest = onDismissRequest
            )
        }
    }

    /**
     * LAYOUT ORIZZONTALE (Landscape Split-Screen)
     */
    @Composable
    private fun AppInfoDialogLandscape(
        config: AppInfoDialogConfig,
        onDismissRequest: () -> Unit
    ) {
        val haptic = LocalHapticFeedback.current
        val screenHeight = LocalConfiguration.current.screenHeightDp.dp
        val maxDialogHeight = screenHeight * 0.88f
        val maxInnerHeight = maxDialogHeight - 32.dp

        // Innesca l'animazione a cascata delle card all'apertura del dialog
        var startStagger by remember(config) { mutableStateOf(false) }
        LaunchedEffect(config) { startStagger = true }

        Dialog(
            onDismissRequest = {
                if (config.dismissOnClickOutside) onDismissRequest()
            },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnClickOutside = config.dismissOnClickOutside,
                dismissOnBackPress = config.dismissOnClickOutside
            )
        ) {
            // 🧠 CONTENITORE A DIMENSIONE FISSA:
            // Evita che Android ridimensioni la `DialogWindow` ad ogni frame di animazione
            // (causa principale di scatti durante `expandVertically` / `shrinkVertically`).
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .displayCutoutPadding(),
                contentAlignment = Alignment.Center
            ) {
                // Area trasparente cliccabile attorno al dialog per la chiusura al tocco esterno
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (config.dismissOnClickOutside) onDismissRequest()
                        }
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .wrapContentHeight()
                        .heightIn(max = maxDialogHeight),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.background,
                    shadowElevation = 12.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // PANNELLO SINISTRO (~30%): Badge icona bordato + Titolo + Sottotitolo opzionale + Pulsante
                        Column(
                            modifier = Modifier
                                .weight(0.30f)
                                .heightIn(max = maxInnerHeight)
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Surface(
                                modifier = Modifier.size(52.dp),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = config.headerIcon,
                                        contentDescription = config.headerIconDescRes?.let { stringResource(it) },
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = stringResource(config.titleRes),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center
                            )

                            if (config.subtitleRes != null) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(config.subtitleRes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    onDismissRequest()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                AutoResizedText(
                                    text = stringResource(R.string.btn_ho_capito),
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        // PANNELLO DESTRO (~70%): Contenuto adattivo senza riquadro esterno
                        val rightPanelModifier = Modifier
                            .weight(0.70f)
                            .heightIn(max = maxInnerHeight)

                        when (val content = config.content) {
                            is AppInfoContent.SimpleCards -> {
                                // Griglia a 2 colonne per massimizzare la compattezza orizzontale
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(2),
                                    modifier = rightPanelModifier,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(vertical = 2.dp)
                                ) {
                                    itemsIndexed(content.items) { index, item ->
                                        InfoSimpleCard(
                                            item = item,
                                            expandable = content.expandable,
                                            modifier = dialogStaggeredModifier(index, startStagger)
                                        )
                                    }
                                }
                            }

                            is AppInfoContent.GroupedSections -> {
                                // Colonna singola scorrevole senza overhead di riciclo per animazioni fluide
                                Column(
                                    modifier = rightPanelModifier
                                        .verticalScroll(rememberScrollState())
                                        .padding(vertical = 2.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    content.sections.forEachIndexed { index, section ->
                                        InfoGroupedSectionCard(
                                            section = section,
                                            collapsible = content.collapsible,
                                            initiallyExpanded = content.initiallyExpanded,
                                            modifier = dialogStaggeredModifier(index, startStagger)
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

    /**
     * LAYOUT VERTICALE (Portrait)
     */
    @Composable
    private fun AppInfoDialogPortrait(
        config: AppInfoDialogConfig,
        onDismissRequest: () -> Unit
    ) {
        val haptic = LocalHapticFeedback.current
        val screenHeight = LocalConfiguration.current.screenHeightDp.dp
        val maxDialogHeight = screenHeight * 0.88f

        // Innesca l'animazione a cascata delle card all'apertura del dialog
        var startStagger by remember(config) { mutableStateOf(false) }
        LaunchedEffect(config) { startStagger = true }

        Dialog(
            onDismissRequest = {
                if (config.dismissOnClickOutside) onDismissRequest()
            },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnClickOutside = config.dismissOnClickOutside,
                dismissOnBackPress = config.dismissOnClickOutside
            )
        ) {
            // 🧠 CONTENITORE A DIMENSIONE FISSA:
            // Mantiene costante la geometria della finestra di sistema mentre la card interna
            // si espande e si contrae in modo morbido e continuo.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .displayCutoutPadding(),
                contentAlignment = Alignment.Center
            ) {
                // Area trasparente cliccabile attorno al dialog per la chiusura al tocco esterno
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (config.dismissOnClickOutside) onDismissRequest()
                        }
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .wrapContentHeight()
                        .heightIn(max = maxDialogHeight),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.background,
                    shadowElevation = 12.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 1. INTESTAZIONE UNIFICATA (Badge icona bordato + Titolo + Sottotitolo opzionale)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                modifier = Modifier.size(40.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = config.headerIcon,
                                        contentDescription = config.headerIconDescRes?.let { stringResource(it) },
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(config.titleRes),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (config.subtitleRes != null) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(config.subtitleRes),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // 2. LISTA SCORREVOLE DELLE CARD (Column lineare per animazioni fluide senza scatti)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            when (val content = config.content) {
                                is AppInfoContent.SimpleCards -> {
                                    content.items.forEachIndexed { index, item ->
                                        InfoSimpleCard(
                                            item = item,
                                            expandable = content.expandable,
                                            modifier = dialogStaggeredModifier(index, startStagger)
                                        )
                                    }
                                }

                                is AppInfoContent.GroupedSections -> {
                                    content.sections.forEachIndexed { index, section ->
                                        InfoGroupedSectionCard(
                                            section = section,
                                            collapsible = content.collapsible,
                                            initiallyExpanded = content.initiallyExpanded,
                                            modifier = dialogStaggeredModifier(index, startStagger)
                                        )
                                    }
                                }
                            }
                        }

                        // 3. PULSANTE INFERIORE DI CONFERMA
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onDismissRequest()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(8.dp))
                            AutoResizedText(
                                text = stringResource(R.string.btn_ho_capito),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        }
    }

    /**
     * ====================================================================
     * COMPONENTI CARD INTERNI
     * ====================================================================
     */

    /**
     * Card singola: supporta sia l'espansione fluida a tendina ([expandable] = true)
     * sia la visualizzazione statica sempre aperta ([expandable] = false).
     */
    @Composable
    private fun InfoSimpleCard(
        item: InfoSimpleCardItem,
        expandable: Boolean,
        modifier: Modifier = Modifier
    ) {
        var isExpanded by remember { mutableStateOf(!expandable) }
        val haptic = LocalHapticFeedback.current

        val cardShape = RoundedCornerShape(14.dp)

        Surface(
            modifier = modifier
                .fillMaxWidth()
                .clip(cardShape)
                .then(
                    if (expandable) {
                        Modifier.clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            isExpanded = !isExpanded
                        }
                    } else {
                        Modifier
                    }
                ),
            shape = cardShape,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(item.titleRes),
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        maxLines = if (expandable) 1 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (expandable) {
                        Spacer(modifier = Modifier.width(6.dp))
                        // 🧠 REFACTORING: Utilizzo del componente condiviso `ExpandableChevronBadge` da CommonUiComponents.kt.
                        // Uniforma la freccia rotante in un badge tonale arrotondato a 8.dp coerente con HomeScreen e GlobalStatsScreen.
                        ExpandableChevronBadge(isExpanded = isExpanded)
                    }
                }

                if (expandable) {
                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = expandVertically(
                            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
                        ) + fadeIn(animationSpec = tween(durationMillis = 220)),
                        exit = shrinkVertically(
                            animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)
                        ) + fadeOut(animationSpec = tween(durationMillis = 180))
                    ) {
                        Column(modifier = Modifier.padding(top = 6.dp)) {
                            HorizontalDivider(
                                modifier = Modifier.padding(bottom = 6.dp),
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                            )
                            Text(
                                text = stringResource(item.msgRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Start
                            )
                        }
                    }
                } else {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 6.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                    )
                    Text(
                        text = stringResource(item.msgRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Start
                    )
                }
            }
        }
    }

    /**
     * Card raggruppata con intestazione di sezione, divisore e sotto-voci puntate
     * con segnaposto circolare piatto (Material 3 Expressive).
     * Supporta inoltre la compressione/espansione fluida tramite [collapsible]
     * e lo stato iniziale compatto tramite [initiallyExpanded].
     */
    @Composable
    private fun InfoGroupedSectionCard(
        section: InfoGroupedSectionItem,
        collapsible: Boolean = true,
        initiallyExpanded: Boolean = false,
        modifier: Modifier = Modifier
    ) {
        var isExpanded by remember(section.sectionTitleRes, initiallyExpanded) {
            mutableStateOf(!collapsible || initiallyExpanded)
        }
        val haptic = LocalHapticFeedback.current

        val cardShape = RoundedCornerShape(16.dp)

        Surface(
            modifier = modifier
                .fillMaxWidth()
                .clip(cardShape)
                .then(
                    if (collapsible) {
                        Modifier.clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            isExpanded = !isExpanded
                        }
                    } else {
                        Modifier
                    }
                ),
            shape = cardShape,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(11.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = section.sectionIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(section.sectionTitleRes),
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    if (collapsible) {
                        // 🧠 REFACTORING: Utilizzo del componente condiviso `ExpandableChevronBadge` da CommonUiComponents.kt.
                        // Uniforma la freccia rotante in un badge tonale arrotondato a 8.dp coerente con HomeScreen e GlobalStatsScreen.
                        ExpandableChevronBadge(isExpanded = isExpanded)
                    }
                }

                AnimatedVisibility(
                    visible = !collapsible || isExpanded,
                    enter = expandVertically(
                        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(durationMillis = 220)),
                    exit = shrinkVertically(
                        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(durationMillis = 180))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(
                            modifier = Modifier.padding(top = 6.dp, bottom = 8.dp),
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                        )

                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            section.bullets.forEach { bullet ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Segnaposto circolare non cliccabile coerente col Design System
                                    Surface(
                                        modifier = Modifier.size(32.dp),
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = bullet.icon,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = stringResource(bullet.keywordRes).removeSuffix(":"),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = stringResource(bullet.descRes),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Start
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