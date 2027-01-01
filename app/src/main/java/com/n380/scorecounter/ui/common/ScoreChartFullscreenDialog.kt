    package com.n380.scorecounter.ui.common

    import android.content.res.Configuration
    import android.view.WindowManager
    import androidx.activity.compose.BackHandler
    import androidx.compose.animation.core.Animatable
    import androidx.compose.animation.core.CubicBezierEasing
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
    import androidx.compose.runtime.SideEffect
    import androidx.compose.runtime.getValue
    import androidx.compose.runtime.mutableStateListOf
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
    import androidx.compose.ui.platform.LocalView
    import androidx.compose.ui.res.stringResource
    import androidx.compose.ui.unit.Constraints
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.window.Dialog
    import androidx.compose.ui.window.DialogProperties
    import androidx.compose.ui.window.DialogWindowProvider
    import com.n380.scorecounter.R
    import com.n380.scorecounter.model.PlayerRecord
    import kotlinx.coroutines.launch

    /**
    - ======================================================================
    - CONTROLLER DI PERSISTENZA FULLSCREEN (Single-Owner + Survives Rotation)
    - =======================================================================
    - Associa l'espansione fullscreen all'univoco `chartKey` del grafico toccato dall'utente,
    - impedendo l'apertura simultanea di più `Dialog` quando più `ScoreChart` della stessa
    - partita sono montati contemporaneamente (es. Analisi partita sopra la schermata di gioco).
    - Preserva comunque lo stato durante la rotazione fisica del dispositivo.
     */
    internal object ScoreChartFullscreenController {
        var activeChartKey by mutableStateOf<String?>(null)
        var activePlayerSignature by mutableStateOf<List<String>?>(null)
        var hasPlayedEntrance by mutableStateOf(false)
        var hiddenPlayers by mutableStateOf<Set<String>>(emptySet())
        var selectedQuarters by mutableStateOf<Set<Int>>(emptySet())
        // Mantiene attiva la barra verticale di ispezione anche ruotando fisicamente il dispositivo
        var selectedTurnIndex by mutableStateOf<Int?>(null)

        private val registeredChartKeys = mutableStateListOf<String>()

        fun registerChart(chartKey: String) {
            if (!registeredChartKeys.contains(chartKey)) {
                registeredChartKeys.add(chartKey)
            }
        }

        fun unregisterChart(chartKey: String) {
            registeredChartKeys.remove(chartKey)
        }

        fun open(chartKey: String, playerSignature: List<String>) {
            registerChart(chartKey)
            activeChartKey = chartKey
            activePlayerSignature = playerSignature
            hasPlayedEntrance = false
            hiddenPlayers = emptySet()
            selectedQuarters = emptySet()
            selectedTurnIndex = null
        }

        /**
        - Se dopo una rotazione fisica del telefono il vecchio ramo UI è stato smontato,
        - consente al primo grafico corrispondente nella nuova configurazione di ereditare
        - in modo esclusivo la sessione fullscreen già aperta.
         */
        fun tryAdoptIfOrphaned(chartKey: String, playerSignature: List<String>) {
            val currentKey = activeChartKey ?: return
            if (currentKey == chartKey) {
                registerChart(chartKey)
                return
            }
            if (!registeredChartKeys.contains(currentKey) && activePlayerSignature == playerSignature) {
                registerChart(chartKey)
                activeChartKey = chartKey
            }
        }

        fun isMatchingActive(chartKey: String): Boolean {
            return activeChartKey != null && activeChartKey == chartKey
        }

        fun close() {
            activeChartKey = null
            activePlayerSignature = null
            hasPlayedEntrance = false
            hiddenPlayers = emptySet()
            selectedQuarters = emptySet()
            selectedTurnIndex = null
        }
    }

    private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float {
        return start + (stop - start) * fraction
    }

    private val ChartDockEasing = CubicBezierEasing(0.32f, 0.0f, 0.20f, 1.0f)

    /**
    - ====================================================================
    - DIALOGO FULLSCREEN LANDSCAPE CON COREOGRAFIA GPU-ACCELERATED
    - ====================================================================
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
            val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
            SideEffect {
                dialogWindow?.let { window ->
                    window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                    window.setDimAmount(0f)
                    window.setWindowAnimations(0)
                }
            }

            BackHandler(enabled = true) {
                triggerAnimatedDismiss()
            }

            val p = transitionProgress.value
            val clampedP = p.coerceIn(0f, 1f)

            val backdropAlpha = (0.78f * clampedP).coerceIn(0f, 0.78f)
            val cardAlpha = (clampedP / 0.22f).coerceIn(0f, 1f)

            val cardScale = if (isDevicePortrait) {
                lerpFloat(0.74f, 1.0f, p)
            } else {
                lerpFloat(0.80f, 1.0f, p)
            }

            val cardRotationZ = if (isDevicePortrait) {
                90f * p
            } else {
                if (alreadyEntered && !isClosing) 0f else lerpFloat(-5f, 0f, p)
            }

            val cardRotationX = if (isClosing) {
                lerpFloat(-8f, 0f, clampedP)
            } else {
                lerpFloat(10f, 0f, clampedP)
            }

            val cardTranslationY = with(LocalDensity.current) {
                if (isClosing) {
                    lerpFloat(32.dp.toPx(), 0f, clampedP)
                } else {
                    lerpFloat(36.dp.toPx(), 0f, clampedP)
                }
            }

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
                            enableInspection = true,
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