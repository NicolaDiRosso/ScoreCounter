package com.n380.scorecounter.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.n380.scorecounter.model.Player
import com.n380.scorecounter.ui.counter.getDisplayedLeaderboardPlayers
import com.n380.scorecounter.viewmodel.MatchViewModel
import kotlinx.coroutines.delay

// ====================================================================
// LO "SLOT API" PATTERN E LE ANIMAZIONI RIUTILIZZABILI
// ====================================================================
// Creiamo un "guscio" animato.
// Il parametro `content: @Composable () -> Unit` è la "fessura" (slot) in cui
// potremo infilare qualsiasi bottone o testo vogliamo animare.
@Composable
fun SlideUpAnimatedVisibility(
    visible: Boolean, // L'interruttore: se è true appare, se è false scompare
    modifier: Modifier = Modifier, // Permette di applicare padding o dimensioni dall'esterno
    content: @Composable () -> Unit // Il blocco di grafica che andrà "dentro" l'animazione
) {
    // AnimatedVisibility è il motore di base di Compose per far apparire/scomparire le cose
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,

        // ----------------------------------------------------------------
        // ANIMAZIONE DI ENTRATA (Quando visible diventa true)
        // ----------------------------------------------------------------
        // Uniamo due effetti col simbolo '+': Scorrimento dal basso + Dissolvenza (Fade)
        enter = slideInVertically(
            // initialOffsetY ci chiede: "Da quale posizione verticale (Y) devo far partire l'oggetto?"
            // Compose ci fornisce in ingresso l'altezza in pixel calcolata dell'oggetto (altezzaTotale).
            // Dicendogli di partire da 'altezzaTotale', l'oggetto partirà esattamente un intero
            // "piano" più in basso rispetto a dove dovrebbe stare, risultando invisibile fuori dallo schermo.
            initialOffsetY = { altezzaTotale ->
                altezzaTotale
            },
            animationSpec = tween(
                durationMillis = 200,            // L'animazione dura 0.2 secondi
                easing = FastOutSlowInEasing     // Parte scattante e frena dolcemente alla fine
            )
        ) + fadeIn(
            // Contemporaneamente allo scorrimento, l'oggetto passa da trasparente a opaco
            animationSpec = tween(durationMillis = 200)
        ),

        // ----------------------------------------------------------------
        // ANIMAZIONE DI USCITA (Quando visible diventa false)
        // ----------------------------------------------------------------
        // Uniamo due effetti: Scorrimento verso il basso + Sparizione
        exit = slideOutVertically(
            // targetOffsetY ci chiede: "Verso quale posizione (Y) devo spingere l'oggetto per nasconderlo?"
            // Gli diciamo di spingerlo verso il basso di una distanza pari alla sua 'altezzaTotale'.
            targetOffsetY = { altezzaTotale ->
                altezzaTotale
            },
            animationSpec = tween(
                durationMillis = 200,
                easing = FastOutLinearInEasing // Parte veloce e mantiene velocità costante uscendo
            )
        ) + fadeOut(
            // Contemporaneamente allo scorrimento, l'oggetto svanisce diventando trasparente
            animationSpec = tween(durationMillis = 200)
        ),

        // ----------------------------------------------------------------
        // L'INIEZIONE DEL CONTENUTO (Lo Slot)
        // ----------------------------------------------------------------
        // Eseguiamo la funzione grafica che ci è stata passata in ingresso.
        content = {
            content()
        }
    )
}

// ====================================================================
// GESTIONE ORDINAMENTO DINAMICO CLASSIFICA & PROTEZIONE TOCCHI IN RIORDINO
// ====================================================================
// Durata del blocco temporaneo degli input (~360 ms) applicato esclusivamente
// quando una variazione di punteggio provoca un effettivo cambio d'ordine in classifica.
private const val LEADERBOARD_REORDER_LOCK_MS = 360L

/**
- Stato condiviso tra layout Portrait (Smartphone/Tablet) e Landscape (Smartphone/Tablet)
- per rilevare i sorpassi in classifica, attribuire priorità visiva (`zIndex`) alla card
- protagonista dello scambio e bloccare temporaneamente i controlli punteggio solo
- durante l'animazione di riordino.
 */
@Stable
class LeaderboardReorderState(
    private val viewModel: MatchViewModel
) {
    // Attivo per ~360 ms solo quando almeno due card si scambiano posizione
    var isInputLocked by mutableStateOf(false)
        private set

    // Giocatore responsabile dell'ultimo cambio posizione (scivola visivamente sopra le altre card)
    var lastMovedPlayerName by mutableStateOf<String?>(null)
        private set

    // Memoria dell'ultimo ordine osservato per rilevare scambi reali senza bloccare i semplici incrementi
    private var previousOrder: List<String>? = null

    // Contatore incrementale per riavviare in sicurezza il timer di sblocco in LaunchedEffect
    var lockTriggerCount by mutableIntStateOf(0)
        private set

    /**
    - Confronta l'ordine attuale con il precedente; gestisce anche modifiche esterne
    - ai punteggi (es. dialogo modifica manuale, cronologia Undo/Redo o reset).
     */
    fun onOrderObserved(currentOrder: List<String>, candidates: List<Player>) {
        val prev = previousOrder
        previousOrder = currentOrder

        if (viewModel.dynamicLeaderboardSorting && prev != null && prev.size == currentOrder.size && prev != currentOrder) {
            val changedNames = currentOrder.indices
                .filter { idx -> currentOrder[idx] != prev[idx] }
                .map { idx -> currentOrder[idx] }
                .toSet()

            val newestChanged = candidates
                .filter { it.name in changedNames }
                .maxByOrNull { it.lastScoreUpdateTime }
            if (newestChanged != null) {
                lastMovedPlayerName = newestChanged.name
            }

            isInputLocked = true
            lockTriggerCount++
        }
    }

    /**
    - Applica la variazione di punteggio e attiva immediatamente il blocco input nello stesso frame
    - solo se la modifica altera effettivamente la sequenza dei giocatori in classifica.
     */
    fun handleScoreChange(player: Player, amount: Int, onBeforeUpdate: () -> Unit) {
        if (isInputLocked) return

        val orderBefore = getDisplayedLeaderboardPlayers(viewModel).map { it.name }
        onBeforeUpdate()
        viewModel.updatePlayerScore(player, amount)

        if (viewModel.dynamicLeaderboardSorting) {
            val orderAfter = getDisplayedLeaderboardPlayers(viewModel).map { it.name }
            if (orderBefore.size == orderAfter.size && orderBefore != orderAfter) {
                lastMovedPlayerName = player.name
                previousOrder = orderAfter
                isInputLocked = true
                lockTriggerCount++
            }
        }
    }

    fun releaseLock() {
        isInputLocked = false
    }
}

/**
- Ricorda e sincronizza [LeaderboardReorderState] con i cambi di classifica e il timer di sblocco.
 */
@Composable
fun rememberLeaderboardReorderState(
    viewModel: MatchViewModel,
    displayedPlayers: List<Player>
): LeaderboardReorderState {
    val state = remember(viewModel) { LeaderboardReorderState(viewModel) }
    val currentOrder = displayedPlayers.map { it.name }

    LaunchedEffect(currentOrder, viewModel.dynamicLeaderboardSorting) {
        state.onOrderObserved(currentOrder, displayedPlayers)
    }

    LaunchedEffect(state.lockTriggerCount) {
        if (state.isInputLocked) {
            delay(LEADERBOARD_REORDER_LOCK_MS)
            state.releaseLock()
        }
    }

    return state
}

private class GridItemAnimationHolder {
    val offset = Animatable(IntOffset.Zero, IntOffset.VectorConverter)
    // Stato reattivo Compose: garantisce che ogni card coinvolta in uno scambio
    // ricomponga il proprio LaunchedEffect senza mai saltare l'animazione di rientro.
    var lastTargetPos by mutableStateOf<IntOffset?>(null)
    var pendingDelta by mutableStateOf(IntOffset.Zero)
    var lastGeneration: Int = -1
    var lastHandledResizeGeneration: Int = -1
}

/**
- ====================================================================
- COMPONENTE RIUTILIZZABILE: AnimatedLeaderboardGrid (Material 3 Expressive)
- ====================================================================
- Contenitore unico ad alte prestazioni che dispone gli elementi su 1 o più colonne
- mantenendo tutti i figli sotto lo STESSO genitore Compose (`key(keySelector(item))`).
 *
- Rispetto alla suddivisione in `Column` o `Row` separati, impedisce la distruzione e
- ricreazione delle card quando un giocatore cambia colonna o riga (es. Tablet Portrait
- a 2 colonne o Tablet Landscape a 2/3/4 colonne), animando fluidamente ogni spostamento
- bidimensionale (verticale, orizzontale e diagonale) con fisica `spring`.
 *
- @param columnMajor Se `true`, riempie prima la colonna sinistra poi la destra (Tablet Portrait).
-                    Se `false`, riempie riga per riga da sinistra a destra (Landscape).
 */
@Composable
fun <T, K : Any> AnimatedLeaderboardGrid(
    items: List<T>,
    keySelector: (T) -> K,
    columns: Int,
    spacing: Dp,
    modifier: Modifier = Modifier,
    columnMajor: Boolean = false,
    animatePlacement: Boolean = true,
    priorityKey: K? = null,
    singleItemMinHeight: Dp = 140.dp,
    singleItemMaxHeight: Dp = 230.dp,
    itemContent: @Composable (item: T) -> Unit
) {
    if (items.isEmpty()) return

    val itemHolders = remember { mutableMapOf<K, GridItemAnimationHolder>() }
    var lastContainerSize by remember { mutableStateOf(IntSize.Zero) }
    var resizeGeneration by remember { mutableIntStateOf(0) }

    // Rimuove eventuali chiavi non più presenti nella lista
    val activeKeys = remember(items) { items.map(keySelector).toSet() }
    LaunchedEffect(activeKeys) {
        itemHolders.keys.retainAll(activeKeys)
    }

    Layout(
        modifier = modifier,
        content = {
            items.forEach { item ->
                val itemKey = keySelector(item)
                key(itemKey) {
                    val holder = remember(itemKey) {
                        itemHolders.getOrPut(itemKey) { GridItemAnimationHolder() }
                    }
                    val targetPos = holder.lastTargetPos

                    // Sincronizza il delta accumulato nello stesso frame e avvia lo scorrimento elastico
                    LaunchedEffect(targetPos, animatePlacement, resizeGeneration) {
                        if (holder.lastHandledResizeGeneration != resizeGeneration) {
                            holder.lastHandledResizeGeneration = resizeGeneration
                            holder.pendingDelta = IntOffset.Zero
                            if (holder.offset.value != IntOffset.Zero) {
                                holder.offset.snapTo(IntOffset.Zero)
                            }
                            return@LaunchedEffect
                        }
                        val consumed = holder.pendingDelta
                        if (consumed != IntOffset.Zero) {
                            holder.pendingDelta = IntOffset.Zero
                            if (animatePlacement) {
                                holder.offset.snapTo(holder.offset.value + consumed)
                            }
                        }
                        if (!animatePlacement) {
                            if (holder.offset.value != IntOffset.Zero) {
                                holder.offset.snapTo(IntOffset.Zero)
                            }
                        } else if (holder.offset.value != IntOffset.Zero) {
                            holder.offset.animateTo(
                                targetValue = IntOffset.Zero,
                                animationSpec = spring(
                                    dampingRatio = 0.94f, // Frizione morbida e progressiva senza rimbalzo
                                    stiffness = 230f      // Decelerazione dolce negli ultimi millisecondi
                                )
                            )
                        }
                    }

                    itemContent(item)
                }
            }
        }
    ) { measurables, constraints ->
        val count = measurables.size
        val containerWidth = constraints.maxWidth
        val containerHeight = constraints.maxHeight
        val spacingPx = spacing.roundToPx()

        val currentSize = IntSize(containerWidth, containerHeight)
        if (lastContainerSize != currentSize) {
            if (lastContainerSize != IntSize.Zero) {
                resizeGeneration++
            }
            lastContainerSize = currentSize
        }

        val effectiveColumns = columns.coerceIn(1, count)
        val numRows = (count + effectiveColumns - 1) / effectiveColumns

        val totalHorizontalSpacing = spacingPx * (effectiveColumns - 1).coerceAtLeast(0)
        val baseCellWidth = ((containerWidth - totalHorizontalSpacing) / effectiveColumns).coerceAtLeast(0)

        val singleMinH = singleItemMinHeight.roundToPx().coerceAtMost(containerHeight)
        val singleMaxH = singleItemMaxHeight.roundToPx().coerceAtMost(containerHeight).coerceAtLeast(singleMinH)
        val singleItemHeight = containerHeight.coerceIn(singleMinH, singleMaxH)

        val totalVerticalSpacing = spacingPx * (numRows - 1).coerceAtLeast(0)
        val baseCellHeight = if (count == 1) {
            singleItemHeight
        } else {
            ((containerHeight - totalVerticalSpacing) / numRows).coerceAtLeast(0)
        }

        val targetPositions = Array(count) { IntOffset.Zero }
        val placeables = measurables.mapIndexed { index, measurable ->
            val col = if (columnMajor) index / numRows else index % effectiveColumns
            val row = if (columnMajor) index % numRows else index / effectiveColumns

            val x = col * (baseCellWidth + spacingPx)
            val colEnd = if (col == effectiveColumns - 1) containerWidth else x + baseCellWidth
            val cellWidth = (colEnd - x).coerceAtLeast(0)

            val y = row * (baseCellHeight + spacingPx)
            val cellHeight = if (count == 1) {
                singleItemHeight
            } else {
                val rowEnd = if (row == numRows - 1) containerHeight else y + baseCellHeight
                (rowEnd - y).coerceAtLeast(0)
            }

            targetPositions[index] = IntOffset(x, y)
            measurable.measure(Constraints.fixed(width = cellWidth, height = cellHeight))
        }

        layout(containerWidth, containerHeight) {
            placeables.forEachIndexed { index, placeable ->
                val itemKey = keySelector(items[index])
                val holder = itemHolders.getOrPut(itemKey) { GridItemAnimationHolder() }
                val newTarget = targetPositions[index]

                if (holder.lastGeneration != resizeGeneration) {
                    holder.lastGeneration = resizeGeneration
                    holder.lastTargetPos = newTarget
                    holder.pendingDelta = IntOffset.Zero
                } else {
                    val prevTarget = holder.lastTargetPos
                    if (prevTarget != null && prevTarget != newTarget) {
                        if (animatePlacement) {
                            holder.pendingDelta += (prevTarget - newTarget)
                        }
                        holder.lastTargetPos = newTarget
                    } else if (prevTarget == null) {
                        holder.lastTargetPos = newTarget
                    }
                }

                val activeOffset = if (animatePlacement) {
                    holder.offset.value + holder.pendingDelta
                } else {
                    IntOffset.Zero
                }

                val isPriority = priorityKey != null && itemKey == priorityKey
                placeable.placeRelative(
                    x = newTarget.x + activeOffset.x,
                    y = newTarget.y + activeOffset.y,
                    zIndex = if (isPriority) 1f else 0f
                )
            }
        }
    }
}