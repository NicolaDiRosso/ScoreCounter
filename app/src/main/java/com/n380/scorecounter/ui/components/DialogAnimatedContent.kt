package com.n380.scorecounter.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset

/**
 * ====================================================================
 * COMPONENTE RIUTILIZZABILE: TRANSIZIONE FLUIDA PER DIALOGHI (GPU + SNAP)
 * ====================================================================
 * Wrapper generico attorno ad `AnimatedContent` progettato specificamente
 * per gestire cambi di schermata interni a un `Dialog` Android senza scatti.
 *
 * 🧠 PERCHÉ È STATO ESTRATTO IN UN COMPONENTE DEDICATO:
 * 1. Accelerazione GPU (`Modifier.graphicsLayer()`): isola lo scorrimento
 *    orizzontale in un layer hardware dedicato (RenderNode), evitando ricalcoli
 *    CPU ad ogni pixel spostato e garantendo 60/120 FPS stabili.
 * 2. Ridimensionamento istantaneo finestra (`SizeTransform` con `snap()`):
 *    su Android un `Dialog` è una finestra separata gestita dal WindowManager.
 *    Interpolare l'altezza frame-per-frame causa chiamate IPC continue al sistema
 *    operativo e schiaccia temporaneamente i pulsanti in basso (es. "Chiudi").
 *    Con `snap()`, la finestra assume subito al Frame 0 l'altezza finale della
 *    nuova vista mentre il contenuto scorre e sfuma in modo fluido.
 *
 * @param targetState Lo stato corrente da visualizzare (es. enum, Boolean, Int).
 * @param isForward Lambda che stabilisce la direzione dello scorrimento:
 *                  `true` = avanza (entra da destra, esce a sinistra);
 *                  `false` = torna indietro (entra da sinistra, esce a destra).
 * @param modifier Eventuali modificatori esterni (es. `Modifier.weight(...)`).
 * @param label Etichetta di debug per l'Animation Preview di Android Studio.
 * @param content Il contenuto Composable da renderizzare per ogni stato `S`.
 */
@Composable
fun <S> DialogAnimatedContent(
    targetState: S,
    isForward: (initialState: S, targetState: S) -> Boolean,
    modifier: Modifier = Modifier,
    label: String = "DialogAnimatedContent",
    content: @Composable AnimatedContentScope.(targetState: S) -> Unit
) {
    AnimatedContent(
        targetState = targetState,
        // Applichiamo graphicsLayer() sul contenitore per delegare il rendering alla GPU
        modifier = modifier.graphicsLayer(),
        transitionSpec = {
            val slideTween = tween<IntOffset>(durationMillis = 200, easing = FastOutSlowInEasing)
            val fadeTween = tween<Float>(durationMillis = 180, easing = FastOutSlowInEasing)

            // Determiniamo la direzione orizzontale in base alla logica di navigazione del chiamante
            val contentTransform = if (isForward(initialState, targetState)) {
                (slideInHorizontally(animationSpec = slideTween) { width -> width / 5 } +
                        fadeIn(animationSpec = fadeTween)) togetherWith
                        (slideOutHorizontally(animationSpec = slideTween) { width -> -width / 5 } +
                                fadeOut(animationSpec = fadeTween))
            } else {
                (slideInHorizontally(animationSpec = slideTween) { width -> -width / 5 } +
                        fadeIn(animationSpec = fadeTween)) togetherWith
                        (slideOutHorizontally(animationSpec = slideTween) { width -> width / 5 } +
                                fadeOut(animationSpec = fadeTween))
            }

            // Impostiamo subito la dimensione finale al Frame 0 (snap) per evitare lag del Dialog
            contentTransform.using(
                SizeTransform(clip = false) { _, _ -> snap() }
            )
        },
        label = label,
        content = content
    )
}