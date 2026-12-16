package com.n380.scorecounter.ui.common

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * ====================================================================
 * EFFETTO APTICO CELEBRATIVO PERSONALIZZATO ("Salita + Esplosione + Scintille")
 * ====================================================================
 */
fun triggerFireworksHaptic(context: Context) {
    try {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

        if (vibrator == null || !vibrator.hasVibrator()) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val canDoPrimitives = vibrator.areAllPrimitivesSupported(
                VibrationEffect.Composition.PRIMITIVE_QUICK_RISE,
                VibrationEffect.Composition.PRIMITIVE_THUD,
                VibrationEffect.Composition.PRIMITIVE_TICK
            )
            if (canDoPrimitives) {
                val composition = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.75f)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 1.0f)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.35f, 20)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.20f, 30)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.10f, 40)
                    .compose()

                vibrator.vibrate(composition)
                return
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (vibrator.hasAmplitudeControl()) {
                val timings = longArrayOf(0, 180, 100, 30, 50, 30, 40, 50)
                val amplitudes = intArrayOf(0, 120, 255, 0, 90, 0, 50, 0)
                val waveform = VibrationEffect.createWaveform(timings, amplitudes, -1)
                vibrator.vibrate(waveform)
            } else {
                val oneShot = VibrationEffect.createOneShot(120, VibrationEffect.DEFAULT_AMPLITUDE)
                vibrator.vibrate(oneShot)
            }
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(120)
        }
    } catch (_: Exception) {
    }
}

private enum class ExpressiveParticleShape {
    RIBBON,       // Nastro sottile che ruota in 3D
    PILL,         // Pillola Material 3
    SQUIRCLE,     // Squircle compatto
    FOUR_STAR     // Scintilla Material 3 a 4 punte
}

private enum class EmitterSource {
    WINNER_BURST, // Esplosione radiale ampia dalla zona del vincitore
    LEFT_CANNON,  // Cannone laterale sinistro verso l'alto-destra
    RIGHT_CANNON  // Cannone laterale destro verso l'alto-sinistra
}

/**
 * Modello immutabile pre-calcolato per ogni coriandolo.
 * Zero allocazioni in fase di `draw` -> 60/120 fps garantiti su qualsiasi device.
 */
private class ExpressiveConfettiParticle(
    val emitter: EmitterSource,
    val launchAngleRad: Float,
    val initialOffsetRatio: Float, // Evita qualsiasi grumo iniziale al frame 0
    val velocityScale: Float,
    val gravityScale: Float,
    val flutterFreq: Float,
    val flutterAmpDp: Float,
    val flutterPhase: Float,
    val initialRotationDeg: Float,
    val spinSpeedDeg: Float,
    val flipSpeed: Float,
    val flipPhase: Float,
    val widthDp: Float,
    val heightDp: Float,
    val depthAlpha: Float,
    val shape: ExpressiveParticleShape,
    val color: Color
)

/**
 * ====================================================================
 * CELEBRAZIONE MATERIAL 3 EXPRESSIVE (Snap Burst + Dispersione Rapida)
 * ====================================================================
 * - Durata rapida (1650 ms) con curva balistica scattante: nessuna lentezza
 *   e nessun ammasso iniziale.
 * - Pre-dispersione radiale + altissima varianza di velocità: i coriandoli
 *   coprono subito l'intera larghezza dello schermo svanendo in modo pulito.
 */
@Composable
fun ConfettiExplosion(
    colors: List<Color>,
    winnerColors: List<Color> = emptyList(),
    onAnimationFinished: () -> Unit
) {
    val palette = remember(colors, winnerColors) {
        val goldAccent = Color(0xFFFFD54F)
        val brightWinner = winnerColors.map { lerp(it, Color.White, 0.25f) }
        val brightTheme = colors.map { lerp(it, Color.White, 0.20f) }
        val merged = (winnerColors + brightWinner + listOf(goldAccent) + brightTheme + colors).distinct()
        merged.ifEmpty { listOf(Color(0xFFFFD54F), Color(0xFF80D8FF), Color(0xFFFF80AB)) }
    }

    val animationProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        animationProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1650, easing = LinearEasing)
        )
        onAnimationFinished()
    }

    // 105 particelle ben distanziate con ampia varianza di velocità
    val particles = remember(palette) {
        List(105) { index ->
            val emitter = when {
                index < 45 -> EmitterSource.WINNER_BURST
                index % 2 == 0 -> EmitterSource.LEFT_CANNON
                else -> EmitterSource.RIGHT_CANNON
            }

            val depthLayer = index % 3
            val depthScale = when (depthLayer) {
                0 -> 0.72f
                1 -> 0.96f
                else -> 1.22f
            }
            val depthAlpha = when (depthLayer) {
                0 -> 0.72f
                1 -> 0.92f
                else -> 1.0f
            }

            // Angoli molto ampi per evitare qualsiasi effetto "fascio stretto"
            val angleDeg = when (emitter) {
                EmitterSource.WINNER_BURST -> Random.nextDouble(0.0, 360.0)
                EmitterSource.LEFT_CANNON -> Random.nextDouble(-85.0, -25.0)
                EmitterSource.RIGHT_CANNON -> Random.nextDouble(-155.0, -95.0)
            }

            val shape = when (Random.nextInt(10)) {
                0, 1, 2, 3 -> ExpressiveParticleShape.RIBBON
                4, 5, 6 -> ExpressiveParticleShape.PILL
                7, 8 -> ExpressiveParticleShape.SQUIRCLE
                else -> ExpressiveParticleShape.FOUR_STAR
            }

            val baseW = when (shape) {
                ExpressiveParticleShape.FOUR_STAR -> Random.nextFloat() * 4f + 10f
                ExpressiveParticleShape.SQUIRCLE -> Random.nextFloat() * 3f + 7f
                else -> Random.nextFloat() * 2.5f + 5.5f
            } * depthScale

            val baseH = when (shape) {
                ExpressiveParticleShape.RIBBON -> baseW * (Random.nextFloat() * 0.8f + 2.1f)
                ExpressiveParticleShape.PILL -> baseW * (Random.nextFloat() * 0.4f + 1.6f)
                else -> baseW
            }

            ExpressiveConfettiParticle(
                emitter = emitter,
                launchAngleRad = (angleDeg * PI / 180.0).toFloat(),
                // Già leggermente dispersi al frame 0 per eliminare il "grumo" iniziale
                initialOffsetRatio = Random.nextFloat() * 0.14f + 0.04f,
                // Forte differenza di velocità tra particelle vicine e lontane
                velocityScale = when (emitter) {
                    EmitterSource.WINNER_BURST -> Random.nextFloat() * 0.95f + 0.35f
                    else -> Random.nextFloat() * 0.85f + 0.65f
                },
                gravityScale = Random.nextFloat() * 0.35f + 0.85f,
                flutterFreq = Random.nextFloat() * 5f + 7f,
                flutterAmpDp = (Random.nextFloat() * 14f + 6f) * depthScale,
                flutterPhase = Random.nextFloat() * (2f * PI.toFloat()),
                initialRotationDeg = Random.nextFloat() * 360f,
                spinSpeedDeg = (Random.nextFloat() * 520f + 240f) * if (Random.nextBoolean()) 1f else -1f,
                flipSpeed = Random.nextFloat() * 11f + 9f,
                flipPhase = Random.nextFloat() * (2f * PI.toFloat()),
                widthDp = baseW,
                heightDp = baseH,
                depthAlpha = depthAlpha,
                shape = shape,
                color = palette[index % palette.size]
            )
        }
    }

    val starPath = remember {
        Path().apply {
            val outer = 1f
            moveTo(0f, -outer)
            quadraticTo(0f, 0f, outer, 0f)
            quadraticTo(0f, 0f, 0f, outer)
            quadraticTo(0f, 0f, -outer, 0f)
            quadraticTo(0f, 0f, 0f, -outer)
            close()
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val t = animationProgress.value
        val w = size.width
        val h = size.height
        val isLandscape = w > h

        val crownOrigin = if (isLandscape) {
            Offset(w * 0.26f, h * 0.26f)
        } else {
            Offset(w * 0.50f, h * 0.23f)
        }
        val leftCannonOrigin = if (isLandscape) {
            Offset(w * 0.04f, h * 0.62f)
        } else {
            Offset(w * 0.05f, h * 0.54f)
        }
        val rightCannonOrigin = if (isLandscape) {
            Offset(w * 0.52f, h * 0.62f)
        } else {
            Offset(w * 0.95f, h * 0.54f)
        }

        // Flash radiale rapido dietro la card del 1° posto (primi ~240 ms)
        if (t < 0.15f) {
            val pulse = (t / 0.15f).coerceIn(0f, 1f)
            val easedPulse = 1f - (1f - pulse).pow(3)
            drawCircle(
                color = palette.first().copy(alpha = (1f - pulse) * 0.26f),
                radius = minOf(w, h) * (0.06f + 0.36f * easedPulse),
                center = crownOrigin
            )
        }

        // Curva balistica scattante: apertura esplosiva immediata (1 - (1 - t)^3.2)
        val burstEase = 1f - (1f - t).pow(3.2f)
        val maxSpread = if (isLandscape) w * 0.52f else w * 0.78f
        val gravityDrop = h * 0.42f

        // Dissolvenza fluida nell'ultimo 35% così non spariscono di colpo
        val globalAlpha = when {
            t > 0.65f -> ((1f - t) / 0.35f).coerceIn(0f, 1f)
            else -> 1f
        }

        particles.forEach { p ->
            val origin = when (p.emitter) {
                EmitterSource.WINNER_BURST -> crownOrigin
                EmitterSource.LEFT_CANNON -> leftCannonOrigin
                EmitterSource.RIGHT_CANNON -> rightCannonOrigin
            }

            // Spostamento radiale già aperto al frame 0 + slancio immediato
            val radialDistance = maxSpread * p.velocityScale * (p.initialOffsetRatio + burstEase)

            // Leggera oscillazione solo nella seconda metà quando rallentano
            val flutterStrength = ((t - 0.15f) / 0.85f).coerceIn(0f, 1f)
            val flutterX = sin(t * p.flutterFreq + p.flutterPhase) *
                    p.flutterAmpDp.dp.toPx() * flutterStrength

            // Caduta gravitazionale contenuta per non trascinare un "mucchio" in basso
            val fallY = gravityDrop * p.gravityScale * (t * t)

            val x = origin.x + cos(p.launchAngleRad) * radialDistance + flutterX
            val y = origin.y + sin(p.launchAngleRad) * radialDistance + fallY

            if (y > h + 50f || x < -50f || x > w + 50f) return@forEach

            val flipCos = cos(t * p.flipSpeed + p.flipPhase)
            val scaleX3D = 0.22f + 0.78f * abs(flipCos)
            val rotationDeg = p.initialRotationDeg + p.spinSpeedDeg * t

            val alpha = (globalAlpha * p.depthAlpha).coerceIn(0f, 1f)
            val highlightBoost = (1f - abs(flipCos)).coerceIn(0f, 1f) * 0.35f
            val finalColor = lerp(p.color, Color.White, highlightBoost).copy(alpha = alpha)

            val particleW = p.widthDp.dp.toPx()
            val particleH = p.heightDp.dp.toPx()

            withTransform({
                translate(left = x, top = y)
                rotate(degrees = rotationDeg, pivot = Offset.Zero)
                scale(scaleX = scaleX3D, scaleY = 1f, pivot = Offset.Zero)
            }) {
                when (p.shape) {
                    ExpressiveParticleShape.RIBBON -> {
                        drawRoundRect(
                            color = finalColor,
                            topLeft = Offset(-particleW / 2f, -particleH / 2f),
                            size = Size(particleW, particleH),
                            cornerRadius = CornerRadius(particleW * 0.3f, particleW * 0.3f)
                        )
                    }
                    ExpressiveParticleShape.PILL -> {
                        drawRoundRect(
                            color = finalColor,
                            topLeft = Offset(-particleW / 2f, -particleH / 2f),
                            size = Size(particleW, particleH),
                            cornerRadius = CornerRadius(particleW / 2f, particleW / 2f)
                        )
                    }
                    ExpressiveParticleShape.SQUIRCLE -> {
                        drawRoundRect(
                            color = finalColor,
                            topLeft = Offset(-particleW / 2f, -particleW / 2f),
                            size = Size(particleW, particleW),
                            cornerRadius = CornerRadius(particleW * 0.36f, particleW * 0.36f)
                        )
                    }
                    ExpressiveParticleShape.FOUR_STAR -> {
                        val starRadius = particleW * 0.75f
                        withTransform({
                            scale(scaleX = starRadius, scaleY = starRadius, pivot = Offset.Zero)
                        }) {
                            drawPath(path = starPath, color = finalColor)
                        }
                    }
                }
            }
        }
    }
}