package com.n380.scorecounter.ui.common

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.n380.scorecounter.R
import com.n380.scorecounter.model.PlayerRecord
import kotlinx.coroutines.launch

/**
 * ====================================================================
 * CONTROLLER DI PERSISTENZA FULLSCREEN (Survives Activity Recreation)
 * ====================================================================
 * Mantiene viva la sessione del grafico espanso (quarti selezionati, giocatori filtrati
 * e stato `hasPlayedEntrance`) quando l'utente ruota fisicamente il telefono tra
 * Portrait e Landscape, chiudendola solo tramite pulsante "X" o gesture Indietro.
 */
internal object ScoreChartFullscreenController {
    var activePlayerSignature by mutableStateOf<List<String>?>(null)
    var hasPlayedEntrance by mutableStateOf(false)
    var hiddenPlayers by mutableStateOf<Set<String>>(emptySet())
    var selectedQuarters by mutableStateOf<Set<Int>>(emptySet())

    fun open(playerSignature: List<String>) {
        activePlayerSignature = playerSignature
        hasPlayedEntrance = false
        hiddenPlayers = emptySet()
        selectedQuarters = emptySet()
    }

    fun isMatchingActive(playerSignature: List<String>): Boolean {
        return activePlayerSignature != null && activePlayerSignature == playerSignature
    }

    fun close() {
        activePlayerSignature = null
        hasPlayedEntrance = false
        hiddenPlayers = emptySet()
        selectedQuarters = emptySet()
    }
}

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float {
    return start + (stop - start) * fraction
}

// Curva fluida Material 3 Emphasized Accelerate-Decelerate per il rientro nella card
private val ChartDockEasing = CubicBezierEasing(0.32f, 0.0f, 0.20f, 1.0f)

/**
 * ====================================================================
 * DIALOGO FULLSCREEN LANDSCAPE CON COREOGRAFIA GPU-ACCELERATED
 * ====================================================================
 * Utilizza esclusivamente trasformazioni matriciali in `graphicsLayer` (zero blur,
 * zero re-layout e zero re-rasterizzazione del Canvas durante il movimento) per garantire
 * 60/120 FPS fluidi anche su GPU datate:
 *
 * - APERTURA ("Rise, Tilt & Landscape Lock"):
 *   1. La card emerge dal basso (`+36.dp` -> `0.dp`) con una leggera inclinazione 3D (`rotationX`)
 *      e raggiunge opacità piena entro i primi millisecondi.
 *   2. Ruota fluidamente di `90°` espandendosi a tutto schermo con un leggero assestamento elastico.
 *   3. I controlli interni (barra quarti, "X", legenda) si stabilizzano con micro-ritardo sfalsato.
 *
 * - CHIUSURA ("Fold-Back & Dock"):
 *   1. La card resta completamente solida e opaca (`alpha = 1f`) per quasi tutta la controrotazione
 *      (`90° -> 0°`) e il rientro verso la card sottostante, evitando dissolvenze premature a mezz'aria.
 *   2. Solo negli ultimi `70 ms` di rientro si dissolve dolcemente insieme allo sfondo.
 */
@Composable
internal fun ScoreChartFullscreenLandscapeDialog(
    players: List<PlayerRecord>,
    durationSeconds: Long,
    onDismiss: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val isDevicePortrait = configuration.orientation == Configuration.ORIENTATION_PORTRAIT
    val density = LocalDensity.current.density
    val textChiudi = stringResource(R.string.btn_chiudi)
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    val alreadyEntered = ScoreChartFullscreenController.hasPlayedEntrance
    val transitionProgress = remember { Animatable(if (alreadyEntered) 1f else 0f) }
    var isClosing by remember { mutableStateOf(false) }

    // Apertura elastica con leggero rimbalzo meccanico all'aggancio in Landscape
    LaunchedEffect(Unit) {
        if (!ScoreChartFullscreenController.hasPlayedEntrance) {
            transitionProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.80f,
                    stiffness = 600f
                )
            )
            ScoreChartFullscreenController.hasPlayedEntrance = true
        }
    }

    // Chiusura coreografata (usata sia dalla "X" sia dal tasto/gesture Indietro)
    val triggerAnimatedDismiss: () -> Unit = {
        if (!isClosing) {
            isClosing = true
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            coroutineScope.launch {
                transitionProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = 200,
                        easing = ChartDockEasing
                    )
                )
                onDismiss()
            }
        }
    }

    Dialog(
        onDismissRequest = triggerAnimatedDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        BackHandler(enabled = true) {
            triggerAnimatedDismiss()
        }

        val p = transitionProgress.value
        // Normalizza il progresso per le curve secondarie senza oltrepassare [0f, 1f] durante l'overshoot dello spring
        val clampedP = p.coerceIn(0f, 1f)

        // Sfondo oscurato progressivo
        val backdropAlpha = (0.78f * clampedP).coerceIn(0f, 0.78f)

        // Opacità asimmetrica:
        // - In apertura: diventa 100% solida subito (entro p = 0.22) per godersi tutta la rotazione.
        // - In chiusura: resta 100% solida fino a p = 0.22 e sfuma solo negli ultimi istanti del rientro.
        val cardAlpha = (clampedP / 0.22f).coerceIn(0f, 1f)

        // Scala fluida (include il leggero overshoot dello spring all'aggancio in apertura)
        val cardScale = if (isDevicePortrait) {
            lerpFloat(0.74f, 1.0f, p)
        } else {
            lerpFloat(0.80f, 1.0f, p)
        }

        // Rotazione principale Z (0° -> 90° in Portrait; lieve basculamento -5° -> 0° se già in Landscape)
        val cardRotationZ = if (isDevicePortrait) {
            90f * p
        } else {
            if (alreadyEntered && !isClosing) 0f else lerpFloat(-5f, 0f, p)
        }

        // Inclinazione prospettica 3D sull'asse X: dà profondità fisica all'emersione e al rientro
        val cardRotationX = if (isClosing) {
            lerpFloat(-8f, 0f, clampedP)
        } else {
            lerpFloat(10f, 0f, clampedP)
        }

        // Traslazione verticale: emerge dal basso all'apertura e rientra verso il basso alla chiusura
        val cardTranslationY = with(LocalDensity.current) {
            if (isClosing) {
                lerpFloat(32.dp.toPx(), 0f, clampedP)
            } else {
                lerpFloat(36.dp.toPx(), 0f, clampedP)
            }
        }

        // Micro-assestamento sfalsato dei controlli interni nella seconda metà dell'apertura
        val innerControlsProgress = ((clampedP - 0.35f) / 0.65f).coerceIn(0f, 1f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = backdropAlpha))
                .then(
                    if (isDevicePortrait) {
                        Modifier
                            .layout { measurable, constraints ->
                                val landscapePlaceable = measurable.measure(
                                    Constraints(
                                        minWidth = constraints.minHeight,
                                        maxWidth = constraints.maxHeight,
                                        minHeight = constraints.minWidth,
                                        maxHeight = constraints.maxWidth
                                    )
                                )
                                layout(landscapePlaceable.height, landscapePlaceable.width) {
                                    landscapePlaceable.place(
                                        x = (landscapePlaceable.height - landscapePlaceable.width) / 2,
                                        y = (landscapePlaceable.width - landscapePlaceable.height) / 2
                                    )
                                }
                            }
                            .graphicsLayer {
                                cameraDistance = 16f * density
                                rotationZ = cardRotationZ
                                rotationX = cardRotationX
                                translationY = cardTranslationY
                                scaleX = cardScale
                                scaleY = cardScale
                                alpha = cardAlpha
                            }
                    } else {
                        Modifier.graphicsLayer {
                            cameraDistance = 16f * density
                            rotationZ = cardRotationZ
                            rotationX = cardRotationX
                            translationY = cardTranslationY
                            scaleX = cardScale
                            scaleY = cardScale
                            alpha = cardAlpha
                        }
                    }
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.background,
                shadowElevation = 16.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            // Leggero respiro interno sincronizzato con la chiusura della card
                            val innerScale = lerpFloat(0.95f, 1.0f, innerControlsProgress)
                            scaleX = innerScale
                            scaleY = innerScale
                            alpha = lerpFloat(0.45f, 1.0f, innerControlsProgress)
                        }
                ) {
                    ScoreChartContent(
                        players = players,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        isDetailed = true,
                        durationSeconds = durationSeconds,
                        showTimeZoom = true,
                        useSharedFullscreenState = true,
                        topRightAction = {
                            ChartCornerActionButton(
                                icon = Icons.Filled.Close,
                                contentDescription = textChiudi,
                                isCompact = false,
                                onClick = triggerAnimatedDismiss
                            )
                        }
                    )
                }
            }
        }
    }
}