    package com.n380.scorecounter.ui.home

    // ====================================================================
    // 1. AREA IMPORTAZIONI E LIBRERIE
    // ====================================================================
    import androidx.compose.animation.AnimatedContent
    import androidx.compose.animation.animateColorAsState
    import androidx.compose.animation.core.Animatable
    import androidx.compose.animation.core.FastOutSlowInEasing
    import androidx.compose.animation.core.LinearEasing
    import androidx.compose.animation.core.RepeatMode
    import androidx.compose.animation.core.animateDpAsState
    import androidx.compose.animation.core.animateFloat
    import androidx.compose.animation.core.animateFloatAsState
    import androidx.compose.animation.core.infiniteRepeatable
    import androidx.compose.animation.core.rememberInfiniteTransition
    import androidx.compose.animation.core.tween
    import androidx.compose.animation.fadeIn
    import androidx.compose.animation.fadeOut
    import androidx.compose.animation.slideInVertically
    import androidx.compose.animation.slideOutVertically
    import androidx.compose.animation.togetherWith
    import androidx.compose.animation.AnimatedVisibility
    import androidx.compose.animation.expandVertically
    import androidx.compose.animation.shrinkVertically
    import androidx.compose.material.icons.filled.KeyboardArrowDown
    import androidx.compose.ui.draw.clipToBounds
    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.Canvas
    import androidx.compose.foundation.ExperimentalFoundationApi
    import androidx.compose.foundation.background
    import androidx.compose.foundation.clickable
    import androidx.compose.foundation.interaction.collectIsDraggedAsState
    import androidx.compose.foundation.layout.Arrangement
    import androidx.compose.foundation.layout.Box
    import androidx.compose.foundation.layout.BoxScope
    import androidx.compose.foundation.layout.Column
    import androidx.compose.foundation.layout.PaddingValues
    import androidx.compose.foundation.layout.Row
    import androidx.compose.foundation.layout.Spacer
    import androidx.compose.foundation.layout.fillMaxHeight
    import androidx.compose.foundation.layout.fillMaxSize
    import androidx.compose.foundation.layout.fillMaxWidth
    import androidx.compose.foundation.layout.height
    import androidx.compose.foundation.layout.padding
    import androidx.compose.foundation.layout.requiredSize
    import androidx.compose.foundation.layout.size
    import androidx.compose.foundation.layout.width
    import androidx.compose.foundation.pager.HorizontalPager
    import androidx.compose.foundation.pager.rememberPagerState
    import androidx.compose.foundation.shape.CircleShape
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.automirrored.filled.TrendingDown
    import androidx.compose.material.icons.automirrored.filled.TrendingUp
    import androidx.compose.material.icons.filled.Add
    import androidx.compose.material.icons.filled.BarChart
    import androidx.compose.material.icons.filled.Casino
    import androidx.compose.material.icons.filled.DragHandle
    import androidx.compose.material.icons.filled.EmojiEvents
    import androidx.compose.material.icons.filled.Flag
    import androidx.compose.material.icons.filled.Groups
    import androidx.compose.material.icons.filled.History
    import androidx.compose.material.icons.filled.Home
    import androidx.compose.material.icons.filled.MilitaryTech
    import androidx.compose.material.icons.filled.PlayArrow
    import androidx.compose.material.icons.filled.Refresh
    import androidx.compose.material.icons.filled.Remove
    import androidx.compose.material.icons.filled.Schedule
    import androidx.compose.material.icons.filled.Search
    import androidx.compose.material.icons.filled.Shuffle
    import androidx.compose.material.icons.filled.SwapHoriz
    import androidx.compose.material.icons.filled.Timer
    import androidx.compose.material.icons.filled.Tune
    import androidx.compose.material.icons.filled.VideogameAsset
    import androidx.compose.material.icons.filled.Whatshot
    import androidx.compose.material3.Icon
    import androidx.compose.material3.MaterialTheme
    import androidx.compose.material3.Surface
    import androidx.compose.material3.Text
    import androidx.compose.runtime.Composable
    import androidx.compose.runtime.LaunchedEffect
    import androidx.compose.runtime.getValue
    import androidx.compose.runtime.mutableIntStateOf
    import androidx.compose.runtime.remember
    import androidx.compose.runtime.rememberCoroutineScope
    import androidx.compose.runtime.setValue
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.draw.clip
    import androidx.compose.ui.geometry.Offset
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.graphics.Path
    import androidx.compose.ui.graphics.PathMeasure
    import androidx.compose.ui.graphics.StrokeCap
    import androidx.compose.ui.graphics.drawscope.Stroke
    import androidx.compose.ui.graphics.graphicsLayer
    import androidx.compose.ui.hapticfeedback.HapticFeedbackType
    import androidx.compose.ui.platform.LocalHapticFeedback
    import androidx.compose.ui.res.stringResource
    import androidx.compose.ui.semantics.contentDescription
    import androidx.compose.ui.semantics.semantics
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.text.style.TextAlign
    import androidx.compose.ui.unit.Dp
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.sp
    import com.n380.scorecounter.R
    import com.n380.scorecounter.ui.common.AutoResizedText
    import kotlin.math.absoluteValue
    import kotlinx.coroutines.delay
    import kotlinx.coroutines.isActive
    import kotlinx.coroutines.launch

    /**
     * ====================================================================
     * VETRINA ANIMATA MATERIAL YOU PER SCHERMATA INFO (AboutAppShowcase)
     * ====================================================================
     * 🧠 CONCETTO ARCHITETTURALE (Pure Compose Vector & Motion):
     * Sostituisce il blocco statico di testo in "Cosa puoi fare" con un
     * carosello interattivo di 5 miniature animabili dello smartphone che
     * ripercorrono l'intero ciclo d'uso di ScoreCounter:
     * 1. `HistoryShowcaseScreen`: storico sfide, ricerca/filtri e tocco su "Nuova sfida".
     * 2. `CreateMatchShowcaseScreen`: regole partita e tavolo partecipanti.
     * 3. `CounterShowcaseScreen`: barra strumenti (Timer/Dado/Turno) e punti live.
     * 4. `ResultsShowcaseScreen`: podio finale, grafico andamento e premi.
     * 5. `StatsShowcaseScreen`: apertura sincronizzata dalla Home (tasto Statistiche
     *    in alto a destra) -> tab "Generali" -> tab "Duelli" testa a testa (1 vs 1).
     *
     * Perché questa soluzione non usa file GIF/MP4 o librerie esterne (es. Lottie):
     * 1. **Material You 100% dinamico**: ogni elemento (cornici, pulsanti, grafici,
     *    onde di tocco) legge direttamente `MaterialTheme.colorScheme` (`primary`,
     *    `secondary`, `tertiary`, `primaryContainer`, `errorContainer`). Cambiando
     *    sfondo del telefono o tema Chiaro/Scuro, le miniature si ricolorano
     *    istantaneamente.
     * 2. **Vettorialità pura ad ogni risoluzione**: essendo disegnate con
     *    primitive Compose (`Surface`, `Icon` vettoriali e `Canvas`), restano
     *    nitidissime sia su smartphone compatti sia su tablet ad alta densità.
     * 3. **Zero peso aggiuntivo sull'APK**: nessun asset raster o file JSON esterno.
     */
    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    fun AboutAppShowcaseSection(
        compact: Boolean = false,
        modifier: Modifier = Modifier
    ) {
        // Numero complessivo di schermate dimostrative nel carosello
        val totalPages = 5

        // Stato del carosello orizzontale con 5 pagine (indici 0..4)
        val pagerState = rememberPagerState(pageCount = { totalPages })

        // Rileva in tempo reale se l'utente sta trascinando manualmente col dito
        val isDragged by pagerState.interactionSource.collectIsDraggedAsState()

        // Contatore incrementato quando l'utente tocca una pillola-indicatore,
        // utile per resettare il timer di permanenza dopo una selezione manuale
        var manualSelectionTick by remember { mutableIntStateOf(0) }

        val coroutineScope = rememberCoroutineScope()
        val haptic = LocalHapticFeedback.current

        // 🧠 SCORRIMENTO AUTOMATICO GENTILE (FIX BLOCCO A METÀ):
        // IMPORTANTE: NON inserire `pagerState.currentPage` nelle chiavi del `LaunchedEffect`!
        // Durante `animateScrollToPage()`, `currentPage` cambia valore al 50% dello
        // scorrimento: se fosse una chiave del `LaunchedEffect`, Compose cancellerebbe
        // la coroutine proprio a metà animazione lasciando la card congelata al centro.
        // Inoltre, la 5ª card (`settledPage == 4`) riceve 6,0 secondi complessivi per
        // completare tutta la sequenza narrativa (Home -> Tap Statistiche -> Generali -> Duelli)
        // prima di scorrere fluidamente alla 1ª card.
        LaunchedEffect(isDragged, manualSelectionTick) {
            if (!isDragged) {
                while (true) {
                    val stayDurationMs = if (pagerState.settledPage == 4) 6000L else 4500L
                    delay(stayDurationMs)
                    val nextPage = (pagerState.settledPage + 1) % totalPages
                    pagerState.animateScrollToPage(
                        page = nextPage,
                        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
                    )
                }
            }
        }

        // Associazione 1-a-1 tra ciascuna delle 5 schermate animate e la relativa
        // icona + stringa localizzata definita in `strings.xml`.
        val stepMetadata = listOf(
            Pair(Icons.Filled.History, stringResource(R.string.showcase_step_storico)),
            Pair(Icons.Filled.Tune, stringResource(R.string.showcase_step_configurazione)),
            Pair(Icons.Filled.Whatshot, stringResource(R.string.showcase_step_contatore)),
            Pair(Icons.Filled.EmojiEvents, stringResource(R.string.showcase_step_risultati)),
            Pair(Icons.Filled.BarChart, stringResource(R.string.showcase_step_statistiche))
        )

        val showcaseDescription = stringResource(R.string.desc_vetrina_anteprime)

        Column(
            modifier = modifier
                .fillMaxWidth()
                .semantics { contentDescription = showcaseDescription },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
        ) {
            // 1. CAROSELLO DELLE 5 MINIATURE ANIMATE DELLO SMARTPHONE
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = if (compact) 28.dp else 44.dp),
                pageSpacing = if (compact) 12.dp else 16.dp,
                modifier = Modifier.fillMaxWidth()
            ) { pageIndex ->
                // Calcola la distanza normalizzata [0f..1f] dal centro del carosello
                // per applicare un leggero effetto di profondità (scala e trasparenza)
                // alle miniature adiacenti senza appesantire il layout.
                val pageOffset = (
                        (pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction
                        ).absoluteValue.coerceIn(0f, 1f)
                val itemScale = 1f - (0.08f * pageOffset)
                val itemAlpha = 1f - (0.45f * pageOffset)

                // La 5ª card attiva la sua sequenza narrativa solo quando è stabilizzata
                // al centro dello schermo, così parte sempre dall'inizio (HomeScreen)
                val isPageSettled = pagerState.settledPage == pageIndex

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = itemScale
                            scaleY = itemScale
                            alpha = itemAlpha
                        },
                    contentAlignment = Alignment.Center
                ) {
                    PhoneWireframeContainer(compact = compact) {
                        when (pageIndex) {
                            0 -> HistoryShowcaseScreen(compact = compact)
                            1 -> CreateMatchShowcaseScreen(compact = compact)
                            2 -> CounterShowcaseScreen(compact = compact)
                            3 -> ResultsShowcaseScreen(compact = compact)
                            4 -> StatsShowcaseScreen(
                                compact = compact,
                                isPageActive = isPageSettled
                            )
                        }
                    }
                }
            }

            // 2. INDICATORI DI PAGINA A PILLOLA (Stile Material 3 Expressive)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(totalPages) { index ->
                    val isSelected = pagerState.currentPage == index
                    val indicatorDescription = stringResource(
                        R.string.desc_pagina_anteprima,
                        index + 1,
                        totalPages
                    )
                    val indicatorWidth by animateDpAsState(
                        targetValue = if (isSelected) 22.dp else 7.dp,
                        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
                        label = "showcaseIndicatorWidth"
                    )
                    val indicatorColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        },
                        animationSpec = tween(250),
                        label = "showcaseIndicatorColor"
                    )

                    Box(
                        modifier = Modifier
                            .height(7.dp)
                            .width(indicatorWidth)
                            .clip(CircleShape)
                            .background(indicatorColor)
                            .semantics { contentDescription = indicatorDescription }
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                manualSelectionTick++
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(
                                        page = index,
                                        animationSpec = tween(
                                            durationMillis = 420,
                                            easing = FastOutSlowInEasing
                                        )
                                    )
                                }
                            }
                    )
                }
            }

            // 3. DIDASCALIA DINAMICA SINCRONIZZATA CON LA SCHEDA CORRENTE
            AnimatedContent(
                targetState = pagerState.currentPage,
                transitionSpec = {
                    (fadeIn(tween(220)) + slideInVertically { it / 4 }) togetherWith
                            (fadeOut(tween(180)) + slideOutVertically { -it / 4 })
                },
                label = "showcaseCaptionTransition"
            ) { pageIndex ->
                // Leggiamo icona e testo dal parametro `pageIndex` della lambda (non da `pagerState.currentPage`)
                // così durante il crossfade la vecchia didascalia esce correttamente mentre la nuova entra.
                val (activeIcon, activeDescription) = stepMetadata[pageIndex]
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.20f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (compact) 10.dp else 12.dp,
                                vertical = if (compact) 8.dp else 10.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(if (compact) 28.dp else 32.dp),
                            shape = RoundedCornerShape(9.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = activeIcon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(if (compact) 16.dp else 18.dp)
                                )
                            }
                        }

                        Text(
                            text = activeDescription,
                            style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    /**
     * ====================================================================
     * SAGOMA SMARTPHONE MATERIAL YOU (Cornice + Fotocamera Punch-Hole)
     * ====================================================================
     * Contenitore vettoriale che riproduce la scocca di uno smartphone moderno
     * con proporzioni calibrate (132×238 dp in Portrait / Tablet, 110×198 dp
     * in Landscape compatto) così da risultare leggero ed equilibrato su
     * qualsiasi dimensione di schermo.
     */
    @Composable
    private fun PhoneWireframeContainer(
        compact: Boolean,
        content: @Composable BoxScope.() -> Unit
    ) {
        val primaryColor = MaterialTheme.colorScheme.primary
        // Proporzioni ispirate all'illustrazione di sistema Google ("Condividi batteria"):
        // rapporto ~1.92 (meno allungato del 20:9 puro) con angoli più netti per un aspetto Pixel realistico.
        val phoneWidth = if (compact) 108.dp else 128.dp
        val phoneHeight = if (compact) 208.dp else 246.dp

        Surface(
            modifier = Modifier
                .width(phoneWidth)
                .height(phoneHeight),
            shape = RoundedCornerShape(if (compact) 12.dp else 14.dp),
            color = primaryColor.copy(alpha = 0.05f),
            border = BorderStroke(
                width = if (compact) 1.8.dp else 2.2.dp,
                color = primaryColor
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = if (compact) 7.dp else 9.dp,
                        vertical = if (compact) 6.dp else 8.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Foro fotocamera superiore centrato (Punch-hole)
                Box(
                    modifier = Modifier
                        .size(if (compact) 4.dp else 4.5.dp)
                        .clip(CircleShape)
                        .background(primaryColor)
                )

                Spacer(modifier = Modifier.height(if (compact) 6.dp else 7.dp))

                // Area schermo interno animata
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    content = content
                )
            }
        }
    }

    /**
     * ====================================================================
     * ONDA CONCENTRICA DI TOCCO ANIMATA (Material You Touch Ripple)
     * ====================================================================
     * Disegna tramite `Canvas` due cerchi concentrici che si espandono e
     * dissolvono sincronizzati con la timeline `progress` (`0f..1f`),
     * simulando visivamente il tocco di un dito sul pulsante sottostante.
     *
     * 🧠 NOTA LAYOUT: Usa `Modifier.requiredSize(maxRadius * 2)` affinché
     * il `Canvas` disegni l'onda concentrica oltre i bordi del pulsante
     * senza alterare l'ingombro del contenitore padre (evitando spostamenti
     * orizzontali dei pulsanti allineati tramite `SpaceBetween`).
     */
    @Composable
    private fun AnimatedTouchRipple(
        progress: Float,
        color: Color = MaterialTheme.colorScheme.primary,
        maxRadius: Dp = 20.dp
    ) {
        // Attiva l'espansione dei cerchi concentrici nella seconda metà del ciclo (0.45f -> 1.0f)
        val ripplePhase = ((progress - 0.45f) / 0.55f).coerceIn(0f, 1f)
        if (ripplePhase > 0f) {
            Canvas(modifier = Modifier.requiredSize(maxRadius * 2)) {
                val baseRadius = size.minDimension / 2f
                val alphaOuter = (1f - ripplePhase) * 0.55f
                val alphaInner = (1f - ripplePhase) * 0.85f

                // Cerchio esterno espanso oltre il perimetro del tasto
                drawCircle(
                    color = color.copy(alpha = alphaOuter),
                    radius = baseRadius * (0.55f + 0.45f * ripplePhase),
                    style = Stroke(width = 1.6.dp.toPx())
                )
                // Cerchio intermedio nitido attorno al punto di contatto
                drawCircle(
                    color = color.copy(alpha = alphaInner),
                    radius = baseRadius * (0.42f + 0.36f * ripplePhase),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
    }

    /**
     * ====================================================================
     * BERSAGLIO INTERATTIVO PER LA SCHERMATA HOME RIUTILIZZABILE
     * ====================================================================
     * Permette a `HomeScreenWireframeContent` di animare il tocco su due
     * diversi punti d'ingresso dell'app senza duplicare codice UI:
     * - `NEW_MATCH`: tocca il pulsante inferiore **Nuova sfida** (Schermata 1).
     * - `STATS`: tocca il pulsante circolare **Statistiche** in alto a
     *   destra prima di aprire la schermata delle statistiche (Schermata 5).
     */
    private enum class HomeShowcaseTarget {
        NEW_MATCH,
        STATS
    }

    /**
     * ====================================================================
     * COMPONENTE RIUTILIZZABILE: HOME SCREEN STILIZZATA (Storico + Ricerca)
     * ====================================================================
     * Riproduce fedelmente la `HomeScreen` reale:
     * 1. **Intestazione**: barra titolo "Storico sfide" + pulsante circolare
     *    delle Statistiche (`BarChart`) in alto a destra.
     * 2. **Barra di ricerca**: lente d'ingrandimento (`Search`), campo di
     *    ricerca stilizzato e icona filtri avanzati (`Tune`).
     * 3. **Lista sfide recenti**: 3 card stilizzate con pulsazione della più
     *    recente, seguite dal pulsante inferiore **Nuova sfida**.
     *
     * Il parametro `targetAction` determina quale controllo riceve la
     * pressione animata e l'onda concentrica `AnimatedTouchRipple`.
     */
    @Composable
    private fun HomeScreenWireframeContent(
        compact: Boolean,
        cycle: Float,
        targetAction: HomeShowcaseTarget
    ) {
        val primaryColor = MaterialTheme.colorScheme.primary

        val isPressed = cycle in 0.48f..0.74f
        val newMatchScale by animateFloatAsState(
            targetValue = if (targetAction == HomeShowcaseTarget.NEW_MATCH && isPressed) 0.94f else 1f,
            animationSpec = tween(140),
            label = "homeNewMatchScale"
        )
        val statsButtonScale by animateFloatAsState(
            targetValue = if (targetAction == HomeShowcaseTarget.STATS && isPressed) 0.82f else 1f,
            animationSpec = tween(140),
            label = "homeStatsBtnScale"
        )

        val statsBtnSize = if (compact) 15.dp else 18.dp

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(if (compact) 3.5.dp else 5.dp)) {
                // 1. Intestazione Home: titolo "Storico sfide" + tasto tondo Statistiche
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(if (compact) 4.5.dp else 5.5.dp)
                            .clip(CircleShape)
                            .background(primaryColor.copy(alpha = 0.80f))
                    )

                    // Contenitore a dimensione fissa per il tasto Statistiche in alto a destra:
                    // quando `targetAction == STATS`, mostra un alone di evidenza + onda di tocco
                    // ben visibile intorno al pulsante circolare senza spostare la riga
                    Box(
                        modifier = Modifier.size(statsBtnSize),
                        contentAlignment = Alignment.Center
                    ) {
                        if (targetAction == HomeShowcaseTarget.STATS && isPressed) {
                            Box(
                                modifier = Modifier
                                    .requiredSize(statsBtnSize + 8.dp)
                                    .clip(CircleShape)
                                    .background(primaryColor.copy(alpha = 0.24f))
                            )
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = statsButtonScale
                                    scaleY = statsButtonScale
                                },
                            shape = CircleShape,
                            color = primaryColor
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.BarChart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(if (compact) 9.dp else 11.dp)
                                )
                            }
                        }

                        if (targetAction == HomeShowcaseTarget.STATS) {
                            AnimatedTouchRipple(
                                progress = cycle,
                                color = primaryColor,
                                maxRadius = if (compact) 16.dp else 19.dp
                            )
                        }
                    }
                }

                // 2. Barra di ricerca iniziale stilizzata (Lente + testo + icona Filtri)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (compact) 16.dp else 19.dp),
                    shape = RoundedCornerShape(9.dp),
                    color = primaryColor.copy(alpha = 0.08f),
                    border = BorderStroke(0.8.dp, primaryColor.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = primaryColor.copy(alpha = 0.70f),
                            modifier = Modifier.size(if (compact) 8.5.dp else 10.dp)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(if (compact) 2.5.dp else 3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.68f)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(primaryColor.copy(alpha = 0.35f))
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = null,
                            tint = primaryColor.copy(alpha = 0.75f),
                            modifier = Modifier.size(if (compact) 8.5.dp else 10.dp)
                        )
                    }
                }

                // 3. Card dello storico stilizzate
                val barWidths = listOf(0.65f to 0.45f, 0.78f to 0.35f, 0.55f to 0.50f)
                barWidths.forEachIndexed { idx, (topRatio, bottomRatio) ->
                    val pulseAlpha = if (idx == 0) 0.14f + 0.06f * (1f - cycle) else 0.11f
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (compact) 22.dp else 27.dp),
                        shape = RoundedCornerShape(7.dp),
                        color = primaryColor.copy(alpha = pulseAlpha),
                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.20f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (compact) 6.dp else 7.dp)
                                    .clip(CircleShape)
                                    .background(primaryColor)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(topRatio)
                                        .height(if (compact) 3.dp else 4.dp)
                                        .clip(CircleShape)
                                        .background(primaryColor.copy(alpha = 0.85f))
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(bottomRatio)
                                        .height(if (compact) 2.5.dp else 3.dp)
                                        .clip(CircleShape)
                                        .background(primaryColor.copy(alpha = 0.38f))
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(if (compact) 7.dp else 9.dp)
                                    .height(if (compact) 3.dp else 4.dp)
                                    .clip(CircleShape)
                                    .background(primaryColor.copy(alpha = 0.45f))
                            )
                        }
                    }
                }
            }

            // Pulsante inferiore "Nuova sfida"
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (compact) 24.dp else 29.dp)
                        .graphicsLayer {
                            scaleX = newMatchScale
                            scaleY = newMatchScale
                        },
                    shape = RoundedCornerShape(8.dp),
                    color = primaryColor
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(if (compact) 11.dp else 13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        AutoResizedText(
                            text = stringResource(R.string.btn_nuova_sfida),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = if (compact) 8.5.sp else 9.5.sp),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }

                if (targetAction == HomeShowcaseTarget.NEW_MATCH) {
                    AnimatedTouchRipple(
                        progress = cycle,
                        color = MaterialTheme.colorScheme.onPrimary,
                        maxRadius = if (compact) 17.dp else 20.dp
                    )
                }
            }
        }
    }

    /**
     * ====================================================================
     * SCHERMATA 1: STORICO PARTITE, RICERCA E NUOVA SFIDA
     * ====================================================================
     * Delega il rendering a `HomeScreenWireframeContent` impostando come
     * bersaglio del tocco il pulsante inferiore **Nuova sfida**.
     */
    @Composable
    private fun HistoryShowcaseScreen(compact: Boolean) {
        val infiniteTransition = rememberInfiniteTransition(label = "historyShowcase")
        val cycle by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "historyCycle"
        )

        HomeScreenWireframeContent(
            compact = compact,
            cycle = cycle,
            targetAction = HomeShowcaseTarget.NEW_MATCH
        )
    }

    /**
     * ====================================================================
     * SCHERMATA 2: CONFIGURAZIONE SFIDA (Regole + Tavolo Partecipanti)
     * ====================================================================
     * Riproduce fedelmente le due sezioni principali di `CreateMatchScreen`:
     * 1. **Regole del gioco**: campo nome sfida + selettore animato tra
     *    "Punteggio più alto" (`TrendingUp`) e "Punteggio più basso" (`TrendingDown`).
     * 2. **Tavolo partecipanti**: card contenitiva con intestazione e 3 righe
     *    giocatore stilizzate (`primary`, `tertiary`, `secondary`) con pallino
     *    identificativo, barra nome e maniglia di ordinamento al tavolo.
     */
    @Composable
    private fun CreateMatchShowcaseScreen(compact: Boolean) {
        val primaryColor = MaterialTheme.colorScheme.primary
        val tertiaryColor = MaterialTheme.colorScheme.tertiary
        val secondaryColor = MaterialTheme.colorScheme.secondary

        val infiniteTransition = rememberInfiniteTransition(label = "createMatchShowcase")
        val cycle by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "createMatchCycle"
        )

        // Alterna visivamente la selezione tra Più alto e Più basso prima del tocco su Avvia
        val selectLowest = cycle in 0.25f..0.55f
        val isPressed = cycle in 0.60f..0.78f
        val buttonScale by animateFloatAsState(
            targetValue = if (isPressed) 0.94f else 1f,
            animationSpec = tween(140),
            label = "createBtnScale"
        )

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Barra titolo schermata in alto
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.58f)
                        .height(if (compact) 4.5.dp else 5.5.dp)
                        .clip(CircleShape)
                        .background(primaryColor.copy(alpha = 0.75f))
                )

                // 1. Contenitore Regole del gioco: campo nome + selettore criterio vittoria
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = primaryColor.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.22f))
                ) {
                    Column(
                        modifier = Modifier.padding(if (compact) 4.dp else 6.dp),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 3.5.dp else 4.5.dp)
                    ) {
                        // Campo titolo con icona controller
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (compact) 16.dp else 19.dp),
                            shape = RoundedCornerShape(5.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VideogameAsset,
                                    contentDescription = null,
                                    tint = primaryColor,
                                    modifier = Modifier.size(if (compact) 9.dp else 11.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.72f)
                                        .height(if (compact) 3.dp else 4.dp)
                                        .clip(CircleShape)
                                        .background(primaryColor)
                                )
                            }
                        }

                        // Selettore Più alto / Più basso animato
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (compact) 16.dp else 19.dp),
                            shape = RoundedCornerShape(5.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.55f))
                        ) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(if (!selectLowest) primaryColor else Color.Transparent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                        contentDescription = null,
                                        tint = if (!selectLowest) MaterialTheme.colorScheme.onPrimary else primaryColor,
                                        modifier = Modifier.size(if (compact) 9.dp else 11.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(if (selectLowest) primaryColor else Color.Transparent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.TrendingDown,
                                        contentDescription = null,
                                        tint = if (selectLowest) MaterialTheme.colorScheme.onPrimary else primaryColor,
                                        modifier = Modifier.size(if (compact) 9.dp else 11.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Card stilizzata "Tavolo partecipanti" con i 3 giocatori al tavolo
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = primaryColor.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.22f))
                ) {
                    Column(
                        modifier = Modifier.padding(if (compact) 4.dp else 6.dp),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 4.dp)
                    ) {
                        // Intestazione tavolo (icona gruppo + barra titolo sezione)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Groups,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(if (compact) 9.dp else 11.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.52f)
                                    .height(if (compact) 3.dp else 3.5.dp)
                                    .clip(CircleShape)
                                    .background(primaryColor.copy(alpha = 0.70f))
                            )
                        }

                        // 3 righe giocatore al tavolo con colore, nome stilizzato e maniglia ordine
                        val tablePlayers = listOf(
                            Pair(primaryColor, 0.65f),
                            Pair(tertiaryColor, 0.50f),
                            Pair(secondaryColor, 0.72f)
                        )
                        tablePlayers.forEach { (playerColor, nameWidthRatio) ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (compact) 14.dp else 17.dp),
                                shape = RoundedCornerShape(5.dp),
                                color = playerColor.copy(alpha = 0.20f),
                                border = BorderStroke(0.8.dp, playerColor.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    // Pallino colore giocatore
                                    Box(
                                        modifier = Modifier
                                            .size(if (compact) 5.5.dp else 6.5.dp)
                                            .clip(CircleShape)
                                            .background(playerColor)
                                    )
                                    // Nome giocatore stilizzato
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(if (compact) 2.5.dp else 3.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(nameWidthRatio)
                                                .fillMaxHeight()
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
                                        )
                                    }
                                    // Icona ordinamento posti al tavolo
                                    Icon(
                                        imageVector = Icons.Filled.DragHandle,
                                        contentDescription = null,
                                        tint = primaryColor.copy(alpha = 0.55f),
                                        modifier = Modifier.size(if (compact) 8.dp else 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Pulsante inferiore di avvio con onda di tocco
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (compact) 24.dp else 29.dp)
                        .graphicsLayer {
                            scaleX = buttonScale
                            scaleY = buttonScale
                        },
                    shape = RoundedCornerShape(8.dp),
                    color = primaryColor
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(if (compact) 11.dp else 13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        AutoResizedText(
                            text = stringResource(R.string.btn_inizia_sfida),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = if (compact) 8.5.sp else 9.5.sp),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }

                AnimatedTouchRipple(
                    progress = cycle,
                    color = MaterialTheme.colorScheme.onPrimary,
                    maxRadius = if (compact) 17.dp else 20.dp
                )
            }
        }
    }

    /**
     * ====================================================================
     * SCHERMATA 3: CONTATORE PUNTI DAL VIVO (Barra Strumenti + "+1")
     * ====================================================================
     * Riproduce il layout della schermata `CounterScreen` in partita:
     * 1. **Barra strumenti superiore stilizzata**: orologio cronometro a
     *    sinistra e i 3 pulsanti rapidi **Timer**, **Dado** (`Casino`) e
     *    **Turno** (`Shuffle`) a destra.
     * 2. **Card dei 3 giocatori**: ciascuna con tasto `-`, punteggio centrale
     *    (con transizione numerica tabellare `11 -> 12` sulla prima riga) e
     *    tasto `+` ancorato senza slittamenti orizzontali durante il ripple.
     * 3. **Barra azioni inferiore**: Reset e Fine partita.
     */
    @Composable
    private fun CounterShowcaseScreen(compact: Boolean) {
        val primaryColor = MaterialTheme.colorScheme.primary
        val tertiaryColor = MaterialTheme.colorScheme.tertiary
        val secondaryColor = MaterialTheme.colorScheme.secondary

        val infiniteTransition = rememberInfiniteTransition(label = "counterShowcase")
        val cycle by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "counterCycle"
        )

        // Il punteggio del primo giocatore scatta da 11 a 12 quando il tocco preme sul "+"
        val incremented = cycle >= 0.52f
        val firstPlayerScore = if (incremented) 12 else 11
        val plusPressed = cycle in 0.45f..0.62f
        val plusScale by animateFloatAsState(
            targetValue = if (plusPressed) 0.86f else 1f,
            animationSpec = tween(120),
            label = "plusBtnScale"
        )

        val actionBtnSize = if (compact) 16.dp else 20.dp

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.5.dp)) {
                // 1. Barra strumenti superiore stilizzata (Orologio + Timer, Dado, Turno)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (compact) 20.dp else 24.dp),
                    shape = RoundedCornerShape(7.dp),
                    color = primaryColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.24f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        // Indicatore cronometro a sinistra (icona orologio + barra tempo)
                        Row(
                            modifier = Modifier.weight(1.1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(if (compact) 8.dp else 9.5.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.78f)
                                    .height(if (compact) 3.dp else 3.5.dp)
                                    .clip(CircleShape)
                                    .background(primaryColor.copy(alpha = 0.75f))
                            )
                        }

                        // 3 pillole strumenti: Timer, Dado, Turno (chi inizia)
                        listOf(
                            Icons.Filled.Timer,
                            Icons.Filled.Casino,
                            Icons.Filled.Shuffle
                        ).forEach { toolIcon ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(if (compact) 13.dp else 16.dp),
                                shape = RoundedCornerShape(4.dp),
                                color = primaryColor
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = toolIcon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(if (compact) 8.dp else 9.5.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Card giocatori colorate con pulsanti - / punteggio / +
                val rows = listOf(
                    Triple(primaryColor, firstPlayerScore, true),
                    Triple(tertiaryColor, 8, false),
                    Triple(secondaryColor, 15, false)
                )

                rows.forEach { (pillColor, scoreValue, isInteractiveRow) ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (compact) 27.dp else 33.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = pillColor.copy(alpha = 0.24f),
                        border = BorderStroke(1.dp, pillColor.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Pulsante "-"
                            Surface(
                                modifier = Modifier.size(actionBtnSize),
                                shape = RoundedCornerShape(5.dp),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Remove,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(if (compact) 9.5.dp else 11.5.dp)
                                    )
                                }
                            }

                            // Punteggio centrale animato
                            AnimatedContent(
                                targetState = scoreValue,
                                transitionSpec = {
                                    (fadeIn(tween(160)) + slideInVertically { -it / 2 }) togetherWith
                                            (fadeOut(tween(140)) + slideOutVertically { it / 2 })
                                },
                                label = "scoreTickTransition"
                            ) { targetScore ->
                                Text(
                                    text = "$targetScore",
                                    style = (if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge).copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                            }

                            // Pulsante "+" con dimensione fissa: il ripple usa `requiredSize`
                            // così non sposta mai il pulsante verso sinistra durante l'animazione
                            Box(
                                modifier = Modifier.size(actionBtnSize),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            if (isInteractiveRow) {
                                                scaleX = plusScale
                                                scaleY = plusScale
                                            }
                                        },
                                    shape = RoundedCornerShape(5.dp),
                                    color = primaryColor
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(if (compact) 9.5.dp else 11.5.dp)
                                        )
                                    }
                                }

                                if (isInteractiveRow) {
                                    AnimatedTouchRipple(
                                        progress = cycle,
                                        color = primaryColor,
                                        maxRadius = if (compact) 15.dp else 18.dp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Barra azioni inferiore (Reset + Fine partita)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(if (compact) 21.dp else 25.dp),
                    shape = RoundedCornerShape(6.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.55f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(if (compact) 11.dp else 13.dp)
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(if (compact) 21.dp else 25.dp),
                    shape = RoundedCornerShape(6.dp),
                    color = primaryColor
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Flag,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(if (compact) 11.dp else 13.dp)
                        )
                    }
                }
            }
        }
    }

    /**
     * ====================================================================
     * SCHERMATA 4: PODIO, GRAFICO ANDAMENTO E PREMI
     * ====================================================================
     * Disegna vettorialmente 3 curve di Bézier cubiche (`Path.cubicTo`) su
     * `Canvas` e usa `PathMeasure.getSegment()` per tracciarle progressivamente
     * da sinistra a destra durante il ciclo dell'animazione, seguite dalla
     * card **Premi partita** con righe premio (la prima si espande con la
     * propria descrizione stilizzata, fedele a `ResultsScreen`) e dal tocco
     * finale sul pulsante Home.
     */
    @Composable
    private fun ResultsShowcaseScreen(compact: Boolean) {
        val primaryColor = MaterialTheme.colorScheme.primary
        val tertiaryColor = MaterialTheme.colorScheme.tertiary
        val secondaryColor = MaterialTheme.colorScheme.secondary

        val infiniteTransition = rememberInfiniteTransition(label = "resultsShowcase")
        val cycle by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                // Ciclo da 3,6s: lascia il tempo di seguire disegno grafico,
                // espansione/lettura del premio e tocco finale sul tasto Home
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "resultsCycle"
        )

        // Disegna progressivamente le curve del grafico nella prima parte del ciclo
        val chartProgress = (cycle / 0.36f).coerceIn(0.15f, 1f)

        // Onda di tocco sulla freccia del 1° premio poco prima dell'espansione
        val awardTapProgress = if (cycle in 0.28f..0.44f) {
            0.45f + ((cycle - 0.28f) / 0.16f) * 0.55f
        } else {
            0f
        }
        // Mantiene il 1° premio aperto per mostrare le righe stilizzate della descrizione
        val isFirstAwardExpanded = cycle in 0.40f..0.78f
        val chevronRotation by animateFloatAsState(
            targetValue = if (isFirstAwardExpanded) 180f else 0f,
            animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
            label = "awardChevronRotation"
        )

        // Pressione e onda di tocco sul pulsante Home spostate in coda al ciclo
        // così non si sovrappongono visivamente all'animazione della card dei premi
        val homePressed = cycle in 0.78f..0.90f
        val homeScale by animateFloatAsState(
            targetValue = if (homePressed) 0.93f else 1f,
            animationSpec = tween(140),
            label = "homeBtnScale"
        )
        val homeRippleProgress = if (cycle in 0.74f..0.94f) {
            0.45f + ((cycle - 0.74f) / 0.20f) * 0.55f
        } else {
            0f
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(if (compact) 3.5.dp else 4.dp)
        ) {
            // 1. Card podio vincitore con trofeo
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 22.dp else 26.dp),
                shape = RoundedCornerShape(7.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.30f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(if (compact) 12.dp else 14.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.78f)
                                .height(if (compact) 3.dp else 3.5.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onPrimaryContainer)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.52f)
                                .height(if (compact) 2.dp else 2.5.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.50f))
                        )
                    }
                }
            }

            // 2. Card grafico andamento (solo grafico pulito, senza pillole premio duplicate)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 48.dp else 56.dp),
                shape = RoundedCornerShape(8.dp),
                color = primaryColor.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.22f))
            ) {
                // Grafico a linee curve animato
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (compact) 4.dp else 5.dp)
                ) {
                    val w = size.width
                    val h = size.height

                    // Griglia sottile di sfondo
                    val gridColor = primaryColor.copy(alpha = 0.14f)
                    for (i in 1..2) {
                        val y = h * (i / 3f)
                        drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
                    }

                    val curves = listOf(
                        Triple(primaryColor, 0.85f, 0.12f),
                        Triple(tertiaryColor, 0.90f, 0.38f),
                        Triple(secondaryColor, 0.95f, 0.62f)
                    )

                    curves.forEach { (lineColor, startYRatio, endYRatio) ->
                        val fullPath = Path().apply {
                            moveTo(0f, h * startYRatio)
                            cubicTo(
                                w * 0.45f, h * (startYRatio - 0.05f),
                                w * 0.72f, h * ((startYRatio + endYRatio) * 0.45f),
                                w, h * endYRatio
                            )
                        }
                        val partialPath = Path()
                        val measure = PathMeasure()
                        measure.setPath(fullPath, false)
                        measure.getSegment(0f, measure.length * chartProgress, partialPath, true)

                        drawPath(
                            path = partialPath,
                            color = lineColor,
                            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
            }

            // 3. Card "Premi partita" con altezza ancorata (`weight(1f)`):
            // in questo modo l'espansione del 1° premio avviene internamente
            // senza spostare mai il grafico sopra o i pulsanti sotto.
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(9.dp),
                color = primaryColor.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.22f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds()
                        .padding(if (compact) 4.dp else 5.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 3.5.dp)
                ) {
                    // Intestazione "Premi partita" (riquadro trofeo + barra titolo)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(if (compact) 10.dp else 12.dp),
                            shape = RoundedCornerShape(3.5.dp),
                            color = primaryColor.copy(alpha = 0.18f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = primaryColor,
                                    modifier = Modifier.size(if (compact) 6.5.dp else 8.dp)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.46f)
                                .height(if (compact) 2.5.dp else 3.dp)
                                .clip(CircleShape)
                                .background(primaryColor.copy(alpha = 0.78f))
                        )
                    }

                    // Linea divisoria sottile sotto l'intestazione (come in ResultsScreen)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.6.dp)
                            .background(primaryColor.copy(alpha = 0.16f))
                    )

                    // Due righe premio stilizzate (la 1ª si espande per mostrare la descrizione)
                    val awardRows = listOf(
                        Triple(tertiaryColor, Icons.Filled.Whatshot, true),
                        Triple(primaryColor, Icons.Filled.MilitaryTech, false)
                    )

                    awardRows.forEach { (accentColor, awardIcon, isExpandable) ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(6.dp),
                            color = accentColor.copy(alpha = 0.16f),
                            border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = if (compact) 3.5.dp else 4.5.dp,
                                        vertical = if (compact) 3.dp else 3.5.dp
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 4.dp)
                                ) {
                                    // Riquadro icona del premio
                                    Surface(
                                        modifier = Modifier.size(if (compact) 12.dp else 14.dp),
                                        shape = RoundedCornerShape(4.dp),
                                        color = accentColor.copy(alpha = 0.22f),
                                        border = BorderStroke(0.6.dp, accentColor.copy(alpha = 0.50f))
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = awardIcon,
                                                contentDescription = null,
                                                tint = accentColor,
                                                modifier = Modifier.size(if (compact) 7.5.dp else 9.dp)
                                            )
                                        }
                                    }

                                    // Colonna centrale: nome premio (sottile) + nome giocatore (evidenziato)
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(if (isExpandable) 0.72f else 0.64f)
                                                .height(if (compact) 1.8.dp else 2.dp)
                                                .clip(CircleShape)
                                                .background(accentColor.copy(alpha = 0.58f))
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(if (isExpandable) 0.52f else 0.58f)
                                                .height(if (compact) 2.2.dp else 2.6.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f))
                                        )
                                    }

                                    // Pillola valore sintetico (es. "+8 pt" / "12 turni")
                                    Surface(
                                        modifier = Modifier
                                            .width(if (compact) 15.dp else 18.dp)
                                            .height(if (compact) 8.5.dp else 10.dp),
                                        shape = RoundedCornerShape(3.5.dp),
                                        color = accentColor.copy(alpha = 0.14f),
                                        border = BorderStroke(0.6.dp, accentColor.copy(alpha = 0.55f))
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Box(
                                                modifier = Modifier
                                                    .width(if (compact) 8.dp else 10.dp)
                                                    .height(1.8.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
                                            )
                                        }
                                    }

                                    // Freccia circolare di espansione con onda di tocco sulla 1ª riga
                                    Box(
                                        modifier = Modifier.size(if (compact) 9.dp else 10.5.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Surface(
                                            modifier = Modifier.fillMaxSize(),
                                            shape = CircleShape,
                                            color = accentColor.copy(alpha = 0.24f)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                                    modifier = Modifier
                                                        .size(if (compact) 7.dp else 8.5.dp)
                                                        .graphicsLayer {
                                                            if (isExpandable) {
                                                                rotationZ = chevronRotation
                                                            }
                                                        }
                                                )
                                            }
                                        }

                                        if (isExpandable && awardTapProgress > 0f) {
                                            AnimatedTouchRipple(
                                                progress = awardTapProgress,
                                                color = accentColor,
                                                maxRadius = if (compact) 9.dp else 11.dp
                                            )
                                        }
                                    }
                                }

                                // Area espandibile con descrizione stilizzata del premio (solo sulla 1ª riga)
                                if (isExpandable) {
                                    AnimatedVisibility(
                                        visible = isFirstAwardExpanded,
                                        enter = expandVertically(
                                            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                                        ) + fadeIn(tween(200)),
                                        exit = shrinkVertically(
                                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                                        ) + fadeOut(tween(160))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = if (compact) 2.5.dp else 3.dp),
                                            verticalArrangement = Arrangement.spacedBy(if (compact) 1.8.dp else 2.2.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(0.6.dp)
                                                    .background(accentColor.copy(alpha = 0.25f))
                                            )
                                            Spacer(modifier = Modifier.height(0.5.dp))
                                            // 3 righe stilizzate che simulano il testo descrittivo del premio
                                            listOf(0.92f, 0.78f, 0.48f).forEach { lineRatio ->
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(lineRatio)
                                                        .height(if (compact) 1.6.dp else 2.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f))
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

            // 4. Pulsanti inferiori: Rivincita + Home (con onda di tocco)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(if (compact) 20.dp else 23.dp),
                    shape = RoundedCornerShape(6.dp),
                    color = primaryColor.copy(alpha = 0.22f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(if (compact) 10.dp else 12.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (compact) 20.dp else 23.dp)
                            .graphicsLayer {
                                scaleX = homeScale
                                scaleY = homeScale
                            },
                        shape = RoundedCornerShape(6.dp),
                        color = primaryColor
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Home,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(if (compact) 10.dp else 12.dp)
                            )
                        }
                    }

                    if (homeRippleProgress > 0f) {
                        AnimatedTouchRipple(
                            progress = homeRippleProgress,
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxRadius = if (compact) 13.dp else 16.dp
                        )
                    }
                }
            }
        }
    }

    /**
     * ====================================================================
     * SCHERMATA 5: ACCESSO DALLA HOME -> STATISTICHE GENERALI E DUELLI
     * ====================================================================
     * 🧠 SINCRONIZZAZIONE CON IL CAROSELLO (`isPageActive`):
     * A differenza delle schermate a vista singola, questa anteprima racconta
     * una navigazione multi-step. Usando `Animatable(0f)` pilotato da
     * `LaunchedEffect(isPageActive)` anziché `rememberInfiniteTransition`:
     * - Ogni volta che l'utente arriva sulla 5ª card, l'animazione parte
     *   sempre esattamente da `0f` (**HomeScreen**), mai a metà ciclo.
     * - **Fase 0 (`0.00f .. 0.34f`, ~1,8s) — HomeScreen**:
     *   Mostra la Home, poi preme con onda concentrica ben visibile il
     *   pulsante circolare **Statistiche** (`BarChart`) in alto a destra.
     * - **Fase 1 (`0.34f .. 0.68f`, ~1,8s) — Tab "Generali"**:
     *   Apre `GlobalStatsScreen` su **Generali** (Campione Assoluto + Riepilogo
     *   + Record), poi mostra il tocco sul tab di destra (**Duelli**).
     * - **Fase 2 (`0.68f .. 1.00f`, ~1,6s + sosta) — Tab "Duelli" (1 vs 1)**:
     *   Commuta su **Duelli** (`3 VS 4` + barra percentuale bicolore) e resta
     *   ferma in lettura finché il carosello non scorre alla 1ª card.
     */
    @Composable
    private fun StatsShowcaseScreen(
        compact: Boolean,
        isPageActive: Boolean
    ) {
        val primaryColor = MaterialTheme.colorScheme.primary
        val tertiaryColor = MaterialTheme.colorScheme.tertiary

        val cycleAnimatable = remember { Animatable(0f) }

        LaunchedEffect(isPageActive) {
            if (isPageActive) {
                cycleAnimatable.snapTo(0f)
                while (isActive) {
                    cycleAnimatable.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 5200, easing = LinearEasing)
                    )
                    // Sosta su "Duelli" così il carosello scorre alla 1ª card senza
                    // mai mostrare un ritorno brusco alla Home; se l'utente resta
                    // manualmente su questa card oltre i 7s, riparte dall'inizio.
                    delay(1800L)
                    cycleAnimatable.snapTo(0f)
                }
            } else {
                cycleAnimatable.snapTo(0f)
            }
        }

        val cycle = cycleAnimatable.value

        // Suddivide il ciclo in 3 stadi narrativi:
        // 0 = HomeScreen (tocco su icona Statistiche in alto a destra)
        // 1 = GlobalStatsScreen -> Tab "Generali"
        // 2 = GlobalStatsScreen -> Tab "Duelli"
        val statsStage = when {
            cycle < 0.34f -> 0
            cycle < 0.68f -> 1
            else -> 2
        }

        // Mappa [0.00f..0.34f] su [0f..1f]:
        // - [0.00f..0.14f] -> [0.00f..0.41f]: HomeScreen ferma e leggibile
        // - [0.14f..0.34f] -> [0.41f..1.00f]: pressione + onda concentrica sul tasto Statistiche
        val homeEntryCycle = (cycle / 0.34f).coerceIn(0f, 1f)

        // Mappa [0.54f..0.68f] su [0.45f..1.0f] per attivare l'onda di tocco
        // sul tab "Duelli" un istante prima del passaggio allo stadio 2
        val tabTapProgress = if (cycle in 0.54f..0.68f) {
            0.45f + ((cycle - 0.54f) / 0.14f) * 0.55f
        } else {
            0f
        }

        // Transizione esterna tra HomeScreen (stadio 0) e Schermata Statistiche (stadi 1..2)
        AnimatedContent(
            targetState = statsStage == 0,
            transitionSpec = {
                (fadeIn(tween(240)) + slideInVertically { it / 8 }) togetherWith fadeOut(tween(180))
            },
            modifier = Modifier.fillMaxSize(),
            label = "statsScreenNavigationTransition"
        ) { isHomeEntry ->
            if (isHomeEntry) {
                HomeScreenWireframeContent(
                    compact = compact,
                    cycle = homeEntryCycle,
                    targetAction = HomeShowcaseTarget.STATS
                )
            } else {
                val showDuels = statsStage == 2

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp)
                ) {
                    // 1. Selettore superiore stilizzato: "Generali" | "Duelli"
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (compact) 17.dp else 20.dp),
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.55f))
                    ) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            // Tab sinistro: Generali
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(if (!showDuels) primaryColor else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = if (!showDuels) MaterialTheme.colorScheme.onPrimary else primaryColor,
                                    modifier = Modifier.size(if (compact) 9.dp else 11.dp)
                                )
                            }

                            // Tab destro: Duelli (con onda di tocco al momento della commutazione)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(if (showDuels) primaryColor else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Groups,
                                    contentDescription = null,
                                    tint = if (showDuels) MaterialTheme.colorScheme.onPrimary else primaryColor,
                                    modifier = Modifier.size(if (compact) 9.dp else 11.dp)
                                )

                                if (tabTapProgress > 0f) {
                                    AnimatedTouchRipple(
                                        progress = tabTapProgress,
                                        color = primaryColor,
                                        maxRadius = if (compact) 15.dp else 18.dp
                                    )
                                }
                            }
                        }
                    }

                    // 2. Contenuto animato sincronizzato con il tab attivo ("Generali" vs "Duelli")
                    AnimatedContent(
                        targetState = showDuels,
                        transitionSpec = {
                            fadeIn(tween(240)) togetherWith fadeOut(tween(200))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        label = "statsTabContentTransition"
                    ) { isDuelsTab ->
                        if (!isDuelsTab) {
                            // VISTA A: STATISTICHE GENERALI (Campione Assoluto + Riepilogo)
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
                            ) {
                                // Card Campione Assoluto (primaryContainer + coccarda)
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(if (compact) 46.dp else 56.dp),
                                    shape = RoundedCornerShape(9.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.30f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = if (compact) 6.dp else 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 4.dp)
                                        ) {
                                            // Etichetta "CAMPIONE ASSOLUTO"
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(0.65f)
                                                    .height(if (compact) 2.5.dp else 3.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.60f))
                                            )
                                            // Nome campione
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(0.55f)
                                                    .height(if (compact) 4.5.dp else 5.5.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.onPrimaryContainer)
                                            )
                                            // Pillola scura "5 VITTORIE"
                                            Surface(
                                                modifier = Modifier
                                                    .width(if (compact) 36.dp else 44.dp)
                                                    .height(if (compact) 10.dp else 12.dp),
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.surface
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(horizontal = 4.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(2.5.dp)
                                                            .clip(CircleShape)
                                                            .background(primaryColor)
                                                    )
                                                }
                                            }
                                        }

                                        Icon(
                                            imageVector = Icons.Filled.MilitaryTech,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(if (compact) 22.dp else 28.dp)
                                        )
                                    }
                                }

                                // Card Riepilogo generale (2 righe metrica + pillola valore)
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(if (compact) 46.dp else 56.dp),
                                    shape = RoundedCornerShape(9.dp),
                                    color = primaryColor.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.22f))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(
                                                horizontal = if (compact) 6.dp else 7.dp,
                                                vertical = if (compact) 5.dp else 6.dp
                                            ),
                                        verticalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        listOf(0.58f, 0.66f).forEach { labelRatio ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(labelRatio)
                                                        .height(if (compact) 3.dp else 3.5.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f))
                                                )
                                                Surface(
                                                    modifier = Modifier
                                                        .width(if (compact) 20.dp else 25.dp)
                                                        .height(if (compact) 11.dp else 13.dp),
                                                    shape = CircleShape,
                                                    color = primaryColor.copy(alpha = 0.20f)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Box(
                                                            modifier = Modifier
                                                                .width(if (compact) 10.dp else 12.dp)
                                                                .height(2.5.dp)
                                                                .clip(CircleShape)
                                                                .background(primaryColor)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Card Record di punti compatta in basso
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(if (compact) 28.dp else 34.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    color = primaryColor.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.22f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = if (compact) 6.dp else 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.52f)
                                                .height(if (compact) 3.dp else 3.5.dp)
                                                .clip(CircleShape)
                                                .background(primaryColor.copy(alpha = 0.80f))
                                        )
                                        Surface(
                                            modifier = Modifier
                                                .width(if (compact) 22.dp else 27.dp)
                                                .height(if (compact) 12.dp else 14.dp),
                                            shape = CircleShape,
                                            color = primaryColor.copy(alpha = 0.22f)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Box(
                                                    modifier = Modifier
                                                        .width(if (compact) 11.dp else 14.dp)
                                                        .height(2.5.dp)
                                                        .clip(CircleShape)
                                                        .background(primaryColor)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // VISTA B: CONFRONTO TESTA A TESTA (Duelli 1 vs 1)
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
                            ) {
                                // 1. Card selezione giocatori (Giocatore 1 <-> Giocatore 2)
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(if (compact) 26.dp else 31.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    color = primaryColor.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.22f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        // Pillola Giocatore 1
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(if (compact) 16.dp else 19.dp),
                                            shape = RoundedCornerShape(5.dp),
                                            color = primaryColor.copy(alpha = 0.18f),
                                            border = BorderStroke(0.8.dp, primaryColor.copy(alpha = 0.55f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(if (compact) 6.dp else 7.dp)
                                                        .clip(CircleShape)
                                                        .background(primaryColor)
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(0.75f)
                                                        .height(2.5.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.80f))
                                                )
                                            }
                                        }

                                        // Pulsante centrale scambio giocatori
                                        Surface(
                                            modifier = Modifier.size(if (compact) 15.dp else 18.dp),
                                            shape = RoundedCornerShape(5.dp),
                                            color = primaryColor
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.SwapHoriz,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.size(if (compact) 9.dp else 11.dp)
                                                )
                                            }
                                        }

                                        // Pillola Giocatore 2
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(if (compact) 16.dp else 19.dp),
                                            shape = RoundedCornerShape(5.dp),
                                            color = tertiaryColor.copy(alpha = 0.18f),
                                            border = BorderStroke(0.8.dp, tertiaryColor.copy(alpha = 0.55f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(if (compact) 6.dp else 7.dp)
                                                        .clip(CircleShape)
                                                        .background(tertiaryColor)
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(0.75f)
                                                        .height(2.5.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.80f))
                                                )
                                            }
                                        }
                                    }
                                }

                                // 2. Card Scontri diretti (Box 3 vs 4 + barra percentuale bicolore)
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(if (compact) 84.dp else 102.dp),
                                    shape = RoundedCornerShape(9.dp),
                                    color = primaryColor.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.22f))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(if (compact) 5.dp else 7.dp),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        // Due riquadri punteggio con badge centrale "VS"
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            // Box vittorie Giocatore 1
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight(),
                                                shape = RoundedCornerShape(7.dp),
                                                color = primaryColor.copy(alpha = 0.20f),
                                                border = BorderStroke(0.8.dp, primaryColor.copy(alpha = 0.45f))
                                            ) {
                                                Column(
                                                    modifier = Modifier.fillMaxSize(),
                                                    verticalArrangement = Arrangement.Center,
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text(
                                                        text = "3",
                                                        style = (if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall).copy(
                                                            fontFeatureSettings = "tnum"
                                                        ),
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .width(if (compact) 14.dp else 18.dp)
                                                            .height(2.5.dp)
                                                            .clip(CircleShape)
                                                            .background(primaryColor.copy(alpha = 0.65f))
                                                    )
                                                }
                                            }

                                            // Badge centrale "VS"
                                            Surface(
                                                shape = RoundedCornerShape(5.dp),
                                                color = primaryColor
                                            ) {
                                                Text(
                                                    text = "VS",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = if (compact) 7.sp else 8.sp
                                                    ),
                                                    fontWeight = FontWeight.Black,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                )
                                            }

                                            // Box vittorie Giocatore 2
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight(),
                                                shape = RoundedCornerShape(7.dp),
                                                color = tertiaryColor.copy(alpha = 0.20f),
                                                border = BorderStroke(0.8.dp, tertiaryColor.copy(alpha = 0.45f))
                                            ) {
                                                Column(
                                                    modifier = Modifier.fillMaxSize(),
                                                    verticalArrangement = Arrangement.Center,
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text(
                                                        text = "4",
                                                        style = (if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall).copy(
                                                            fontFeatureSettings = "tnum"
                                                        ),
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .width(if (compact) 14.dp else 18.dp)
                                                            .height(2.5.dp)
                                                            .clip(CircleShape)
                                                            .background(tertiaryColor.copy(alpha = 0.65f))
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(if (compact) 4.dp else 5.dp))

                                        // Barra bicolore percentuale vittorie (43% vs 57%)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(if (compact) 4.dp else 5.dp)
                                                .clip(CircleShape)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(0.43f)
                                                    .fillMaxHeight()
                                                    .background(primaryColor)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .weight(0.57f)
                                                    .fillMaxHeight()
                                                    .background(tertiaryColor)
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