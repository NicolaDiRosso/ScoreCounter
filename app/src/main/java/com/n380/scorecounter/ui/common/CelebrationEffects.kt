package com.n380.scorecounter.ui.common

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * ====================================================================
 * 🧠 EFFETTO APTICO CELEBRATIVO PERSONALIZZATO ("Salita + Esplosione + Scintille")
 * ====================================================================
 * Funzione helper riutilizzabile che genera un feedback tattile articolato e realistico
 * sincronizzato con lo scoppio visivo dei coriandoli/fuochi d'artificio alla fine del match.
 *
 * PROGETTAZIONE DEL CONCETTO APTICO:
 * 1. Fase di salita (Build-up, ~150-200 ms): vibrazione dinamica in crescendo.
 * 2. Esplosione (Burst, ~100 ms): colpo pieno e deciso al picco dell'animazione.
 * 3. Scintille/Coda (Crackle, ~200 ms): micro-impulsi rapidi a intensità decrescente.
 *
 * ARCHITETTURA A DUE LIVELLI CON FALLBACK:
 * - Livello 1 — HD Haptics (API 30+ / Android 11+): `VibrationEffect.Composition`
 *   Verifica il supporto hardware per `PRIMITIVE_QUICK_RISE`, `PRIMITIVE_THUD` e `PRIMITIVE_TICK`.
 * - Livello 2 — Fallback Waveform con ampiezze modulate (API 26+): `VibrationEffect.createWaveform`
 *   Sfrutta il controllo d'ampiezza modulando i livelli da 0 a 255.
 * - Livello 3 — Fallback Base: `VibrationEffect.createOneShot` (~120 ms).
 *
 * SICUREZZA:
 * L'intero blocco è racchiuso in `try-catch` per evitare crash su dispositivi senza vibrazione.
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

        // --------------------------------------------------------------------
        // LIVELLO 1: HD HAPTICS VIA VIBRATIONEFFECT.COMPOSITION (API 30+)
        // --------------------------------------------------------------------
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val canDoPrimitives = vibrator.areAllPrimitivesSupported(
                VibrationEffect.Composition.PRIMITIVE_QUICK_RISE,
                VibrationEffect.Composition.PRIMITIVE_THUD,
                VibrationEffect.Composition.PRIMITIVE_TICK
            )
            if (canDoPrimitives) {
                val composition = VibrationEffect.startComposition()
                    // 1. Salita (Build-up): Quick Rise al 75% di intensità (~150 ms)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.75f)
                    // 2. Esplosione (Burst): Thud al 100% di intensità (colpo secco e pieno)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 1.0f)
                    // 3. Scintille/Coda (Crackle): Micro-impulsi Tick a scala decrescente
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.35f, 20)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.20f, 30)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.10f, 40)
                    .compose()

                vibrator.vibrate(composition)
                return
            }
        }

        // --------------------------------------------------------------------
        // LIVELLO 2: FALLBACK WAVEFORM CON CONTROLLO D'AMPIEZZA (API 26+)
        // --------------------------------------------------------------------
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (vibrator.hasAmplitudeControl()) {
                // Sequenza temporale (ms): Inizio (0), Salita (180ms), Picco (100ms), Pausa (30ms), Scintilla 1 (50ms), Pausa (30ms), Scintilla 2 (40ms), Coda (50ms)
                val timings = longArrayOf(0, 180, 100, 30, 50, 30, 40, 50)
                // Modulazione ampiezza (0-255): 0 -> 120 (crescendo) -> 255 (esplosione) -> 0 -> 90 -> 0 -> 50 -> 0
                val amplitudes = intArrayOf(0, 120, 255, 0, 90, 0, 50, 0)

                val waveform = VibrationEffect.createWaveform(timings, amplitudes, -1)
                vibrator.vibrate(waveform)
            } else {
                // Impulso singolo secco per dispositivi privi di modulazione d'ampiezza
                val oneShot = VibrationEffect.createOneShot(120, VibrationEffect.DEFAULT_AMPLITUDE)
                vibrator.vibrate(oneShot)
            }
        } else {
            // Fallback per versioni Android antecedenti ad API 26
            @Suppress("DEPRECATION")
            vibrator.vibrate(120)
        }
    } catch (_: Exception) {
        // Silenziamo ogni eccezione per prevenire crash su emulatori o hardware privi di vibrazione
    }
}

// ====================================================================
// IL MOTORE GRAFICO DEI CORIANDOLI
// ====================================================================
@Composable
fun ConfettiExplosion(colors: List<Color>, onAnimationFinished: () -> Unit) {
    // Animatable: Il "timer/percentuale" dell'animazione. Parte da 0.0f (0%) e arriverà a 1.0f (100%).
    val animationProgress = remember { Animatable(0f) }

    // LaunchedEffect fa partire il codice interno asincrono solo UNA VOLTA appena la funzione appare sullo schermo del telefono.
    LaunchedEffect(Unit) {
        animationProgress.animateTo(
            targetValue = 1f, // L'obiettivo è arrivare a 1
            // tween: Stabilisce che ci vorranno esattamente 1200 millisecondi (1.2 secondi) di orologio reale.
            // FastOutSlowInEasing fa sì che l'animazione parta "col botto" scattante in modo realistico e poi rallenti dolcemente cadendo.
            animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing)
        )
        // Quando la funzione animateTo ha finito di viaggiare verso l'1 (l'animazione è morta), diciamo all'app madre che abbiamo terminato!
        onAnimationFinished()
    }

    // Generazione della FISICA VETTORIALE dei coriandoli.
    // Il "remember" ci garantisce che generiamo i 60 pallini casuali solo una singola volta all'inizio della scena,
    // e non 60 volte al secondo per ogni frame video (cosa che distruggerebbe il processore fondendo il telefono)!
    val particles = remember {
        List(60) { // Creiamo 60 elementi (coriandoli fisici)
            // 1. Direzione (Angolo Geometrico): Calcoliamo un angolo casuale da 0 a 360°.
            // Nella matematica di Kotlin si usa il "Radiante" e non il grado centigrado. L'angolo giro completo (360°) equivale a 2 volte il Pi Greco.
            val angle = Random.nextDouble(0.0, 2 * Math.PI)

            // 2. Velocità Esplosiva: Una velocità sparata a caso tra 600 e 1800 per dare l'effetto di un'esplosione caotica e irregolare (non circolare perfetta).
            val speed = Random.nextFloat() * 1200f + 600f

            // 3. Colore Decorativo: Peschiamo un colore a caso dalla lista che ci hanno passato dai Material Colors poco fa!
            val color = colors.random()

            // Restituiamo in modo raggruppato una "Triple", ovvero un super-oggetto contenente queste tre specifiche caratteristiche vitali.
            Triple(angle, speed, color)
        }
    }

    // Canvas: La tela digitale trasparente (nuda e cruda) che occupa tutto l'intero schermo in primo piano, usata per il rendering super-veloce in 2D.
    Canvas(modifier = Modifier.fillMaxSize()) {
        // Identifichiamo la coordinata del punto esatto centrale dello schermo, dividendone semplicemente larghezza e altezza a metà.
        val center = Offset(size.width / 2, size.height / 2)

        // Progress avanzerà continuamente nel tempo, frame dopo frame (0.1, 0.2, ... 1.0)
        val progress = animationProgress.value

        // Per OGNUNO dei 60 pallini memorizzati (coriandoli), disegniamo e aggiorniamo la sua posizione esatta in questo preciso millisecondo logico.
        particles.forEach { (angle, speed, color) ->
            // Distanza viaggiata dal centro = velocità di base moltiplicata per il tempo percentuale trascorso.
            val distance = speed * progress

            // Gravità Terrestre: Un numero finto che cresce in modo esponenziale per far "cadere" la Y del pallino verso il basso simulando il suo peso!
            val gravity = progress * progress * 800f

            // Calcolo effettivo della posizione (X e Y cartesiane):
            // - il Coseno trigonometrico di un angolo calcola la distanza e lo spostamento orizzontale (X)
            // - il Seno trigonometrico dell'angolo calcola la distanza logica verticale (Y) aggiungendo anche il peso in basso della gravità.
            val x = center.x + (cos(angle) * distance).toFloat()
            val y = center.y + (sin(angle) * distance).toFloat() + gravity

            // Trasparenza visiva o sfumatura (Alpha): 1.0 è solido e opaco, 0.0 è invisibile e trasparente come il vetro.
            // Sottraendo matematicamente 'progress' a 1, i coriandoli svaniranno gradualmente come fumo man mano che il tempo passa alla fine dell'esplosione.
            val alpha = (1f - progress).coerceIn(0f, 1f)

            // Finiti i calcoli, diciamo fisicamente alla tela in C++ (Canvas) di dipingere un cerchio solido con quelle esatte coordinate appena trovate.
            drawCircle(
                color = color.copy(alpha = alpha),
                radius = 18f, // Raggio: La grandezza totale misurata in pixel fisici del nostro coriandolo
                center = Offset(x, y)
            )
        }
    }
}