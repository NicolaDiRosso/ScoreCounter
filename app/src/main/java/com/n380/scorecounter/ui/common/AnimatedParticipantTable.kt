package com.n380.scorecounter.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Rappresenta una singola voce tracciata all'interno di [AnimatedParticipantTable].
 * Mantiene lo stato di transizione ([visibilityState]) separato dalla lista sorgente
 * così da consentire l'animazione completa di uscita anche dopo che l'elemento è stato
 * rimosso dal ViewModel.
 */
private class AnimatedTableEntry<T, K>(
    val key: K,
    initialItem: T,
    initialIndex: Int,
    initiallyVisible: Boolean
) {
    var item: T = initialItem
    var lastKnownIndex: Int = initialIndex
    val visibilityState = MutableTransitionState(initiallyVisible).apply {
        targetState = true
    }
}

/**
 * ====================================================================
 * COMPONENTE RIUTILIZZABILE: AnimatedParticipantTable
 * ====================================================================
 * Gestisce le animazioni Material 3 Expressive di ingresso, uscita, riordino e
 * transizione dello stato vuoto per le card dei partecipanti al tavolo, sia in
 * orientamento Portrait (`scrollable = false`) sia in Landscape (`scrollable = true`).
 *
 * - Ingresso ("respiro" morbido): combinazione di espansione verticale elastica,
 *   dissolvenza, leggera traslazione dal basso e scala elastica (`0.88f -> 1.0f`).
 * - Uscita: contrazione verticale fluida, dissolvenza e riduzione di scala (`1.0f -> 0.90f`),
 *   esponendo il flag `isExiting` per inibire i tocchi durante la scomparsa.
 */
@Composable
fun <T, K : Any> AnimatedParticipantTable(
    items: List<T>,
    keySelector: (T) -> K,
    modifier: Modifier = Modifier,
    scrollable: Boolean = false,
    itemSpacing: Dp = 6.dp,
    emptyContent: @Composable () -> Unit,
    itemContent: @Composable (
        item: T,
        index: Int,
        totalCount: Int,
        isExiting: Boolean,
        itemModifier: Modifier
    ) -> Unit
) {
    // Registro interno delle voci animate (inizializzato senza animazioni spurie all'apertura)
    val entries = remember {
        mutableStateListOf<AnimatedTableEntry<T, K>>().apply {
            items.forEachIndexed { index, element ->
                add(
                    AnimatedTableEntry(
                        key = keySelector(element),
                        initialItem = element,
                        initialIndex = index,
                        initiallyVisible = true
                    )
                )
            }
        }
    }

    // Stato di scorrimento interno usato solo quando `scrollable = true` (es. Landscape)
    val internalScrollState = rememberScrollState()
    var previousActiveCount by remember { mutableIntStateOf(items.size) }

    // Istantanea ordinata dei dati correnti per sincronizzare aggiunte, rimozioni e riordini
    val itemsSnapshot = items.mapIndexed { index, element ->
        Triple(keySelector(element), element, index)
    }

    LaunchedEffect(itemsSnapshot) {
        val incomingByKey = itemsSnapshot.associateBy { it.first }
        val existingByKey = entries.associateBy { it.key }
        val updatedOrder = ArrayList<AnimatedTableEntry<T, K>>(entries.size + itemsSnapshot.size)

        // 1. Allinea tutte le voci attive nell'ordine esatto della lista corrente
        for ((itemKey, element, index) in itemsSnapshot) {
            val existing = existingByKey[itemKey]
            if (existing != null) {
                existing.item = element
                existing.lastKnownIndex = index
                // Se il giocatore era in uscita ed è stato riaggiunto subito, inverte l'uscita
                if (!existing.visibilityState.targetState) {
                    existing.visibilityState.targetState = true
                }
                updatedOrder.add(existing)
            } else {
                // Nuovo partecipante aggiunto al tavolo: parte invisibile per animare l'ingresso
                updatedOrder.add(
                    AnimatedTableEntry(
                        key = itemKey,
                        initialItem = element,
                        initialIndex = index,
                        initiallyVisible = false
                    )
                )
            }
        }

        // 2. Conserva temporaneamente le voci appena rimosse affinché completino l'uscita
        for (oldEntry in entries) {
            if (oldEntry.key !in incomingByKey) {
                oldEntry.visibilityState.targetState = false
                // Reinserisce la voce in uscita vicino alla sua posizione originale
                val insertPos = oldEntry.lastKnownIndex.coerceIn(0, updatedOrder.size)
                updatedOrder.add(insertPos, oldEntry)
            }
        }

        entries.clear()
        entries.addAll(updatedOrder)

        // 3. In modalità scorrevole (Landscape), scorre dolcemente verso il basso se viene aggiunto un nuovo giocatore
        if (scrollable && itemsSnapshot.size > previousActiveCount && itemsSnapshot.size > 1) {
            internalScrollState.animateScrollTo(
                value = internalScrollState.maxValue,
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
            )
        }
        previousActiveCount = itemsSnapshot.size
    }

    // Mappa rapida degli indici reali tra i soli giocatori attivi (escludendo quelli in uscita)
    val activeIndexByKey = remember(itemsSnapshot) {
        itemsSnapshot.associate { (itemKey, _, index) -> itemKey to index }
    }

    val containerModifier = modifier.animateContentSize(
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessMediumLow
        )
    )

    Box(modifier = containerModifier) {
        // 1. STATO VUOTO CON TRANSIZIONE MORBIDA
        AnimatedVisibility(
            visible = items.isEmpty() && entries.isEmpty(),
            enter = fadeIn(
                animationSpec = tween(durationMillis = 260, delayMillis = 60, easing = FastOutSlowInEasing)
            ) + scaleIn(
                initialScale = 0.94f,
                animationSpec = spring(
                    dampingRatio = 0.80f,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
            exit = fadeOut(
                animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)
            ) + shrinkVertically(
                animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing)
            )
        ) {
            emptyContent()
        }

        // 2. ELENCO PARTECIPANTI CON ANIMAZIONE DI INGRESSO E USCITA
        if (entries.isNotEmpty()) {
            val columnModifier = if (scrollable) {
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(internalScrollState)
            } else {
                Modifier.fillMaxWidth()
            }

            Column(modifier = columnModifier) {
                entries.forEach { entry ->
                    key(entry.key) {
                        val isExiting = !entry.visibilityState.targetState

                        // Rimuove definitivamente la voce dal registro una volta terminata l'animazione di uscita
                        LaunchedEffect(entry.visibilityState.isIdle, entry.visibilityState.targetState) {
                            if (entry.visibilityState.isIdle && !entry.visibilityState.targetState) {
                                entries.remove(entry)
                            }
                        }

                        val activeIndex = activeIndexByKey[entry.key] ?: entry.lastKnownIndex
                        val isLastActiveItem = !isExiting && activeIndex == items.lastIndex

                        AnimatedVisibility(
                            visibleState = entry.visibilityState,
                            enter = expandVertically(
                                animationSpec = spring(
                                    dampingRatio = 0.78f,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                expandFrom = Alignment.Top
                            ) + fadeIn(
                                animationSpec = tween(
                                    durationMillis = 260,
                                    easing = FastOutSlowInEasing
                                )
                            ) + scaleIn(
                                initialScale = 0.88f,
                                transformOrigin = TransformOrigin(0.5f, 0.5f),
                                animationSpec = spring(
                                    dampingRatio = 0.66f,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ) + slideInVertically(
                                initialOffsetY = { fullHeight -> fullHeight / 4 },
                                animationSpec = spring(
                                    dampingRatio = 0.78f,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ),
                            exit = shrinkVertically(
                                animationSpec = tween(
                                    durationMillis = 230,
                                    easing = FastOutSlowInEasing
                                ),
                                shrinkTowards = Alignment.Top
                            ) + fadeOut(
                                animationSpec = tween(
                                    durationMillis = 180,
                                    easing = FastOutSlowInEasing
                                )
                            ) + scaleOut(
                                targetScale = 0.90f,
                                transformOrigin = TransformOrigin(0.5f, 0.5f),
                                animationSpec = tween(
                                    durationMillis = 200,
                                    easing = FastOutSlowInEasing
                                )
                            )
                        ) {
                            // Lo spazio inferiore viene animato insieme alla card così da contrarsi
                            // senza scatti quando un elemento esce dalla lista
                            val spacingModifier = Modifier.padding(
                                bottom = if (!isLastActiveItem) itemSpacing else 0.dp
                            )

                            itemContent(
                                entry.item,
                                activeIndex,
                                items.size.coerceAtLeast(1),
                                isExiting,
                                spacingModifier
                            )
                        }
                    }
                }
            }
        }
    }
}