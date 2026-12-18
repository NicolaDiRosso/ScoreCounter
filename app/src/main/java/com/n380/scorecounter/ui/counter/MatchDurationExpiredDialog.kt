package com.n380.scorecounter.ui.counter

import android.content.Context
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.n380.scorecounter.R
import com.n380.scorecounter.ui.common.AutoResizedText

/**
 * COS'È QUESTO FILE:
 * `MatchDurationExpiredDialog.kt` definisce la finestra di dialogo modale (Material 3 Expressive)
 * che appare automaticamente durante una partita in `CounterScreen` quando il conto alla rovescia
 * globale impostato nella schermata "Nuova sfida" raggiunge lo zero.
 *
 * A COSA SERVE:
 * - Segnala immediatamente la scadenza del tempo tramite suoneria di allarme di sistema e
 *   vibrazione continua (ispirata a `TimerDialog.kt`).
 * - Ferma in sicurezza sveglia e vibrazione non appena l'utente sceglie un'azione o chiude
 *   il dialogo con il tasto Indietro.
 * - Offre 4 azioni rapide e chiare:
 *   1. `+1 min` (`onAddMinutes(1)`): prolunga la durata limite di 1 minuto e riprende la partita.
 *   2. `+5 min` (`onAddMinutes(5)`): prolunga la durata limite di 5 minuti e riprende la partita.
 *   3. `Continua` (`onContinue`): rimuove/ignora il limite di tempo e prosegue la sfida.
 *   4. `Termina partita` (`onEndMatch`): conclude la sfida e passa alla schermata dei risultati.
 */
@Composable
fun MatchDurationExpiredDialog(
    onAddMinutes: (Int) -> Unit,
    onContinue: () -> Unit,
    onEndMatch: () -> Unit
) {
    // Accesso al contesto Android per recuperare il servizio di vibrazione e la suoneria di allarme
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    // Inizializzazione del motore di vibrazione hardware (Android 12+)
    val vibratorManager = remember {
        context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
    }
    val vibrator = remember { vibratorManager.defaultVibrator }

    // Riferimento alla suoneria di allarme attualmente in riproduzione
    var activeRingtone by remember { mutableStateOf<Ringtone?>(null) }

    // Funzione centralizzata per interrompere immediatamente sia vibrazione che audio
    val stopAllAlarms: () -> Unit = {
        vibrator.cancel()
        activeRingtone?.stop()
        activeRingtone = null
    }

    // All'apertura del dialogo fa partire subito la vibrazione continua e il suono della sveglia
    LaunchedEffect(Unit) {
        avviaVibrazioneAllarmePartita(vibrator)
        activeRingtone = riproduciSuonoAllarmePartita(context)
    }

    // Garantisce che sveglia e vibrazione vengano sempre fermate quando il dialogo scompare
    DisposableEffect(Unit) {
        onDispose {
            stopAllAlarms()
        }
    }

    // Se l'utente preme il tasto fisico/gesture Indietro, ferma l'allarme e continua la partita
    BackHandler {
        stopAllAlarms()
        onContinue()
    }

    Dialog(
        onDismissRequest = {
            stopAllAlarms()
            onContinue()
        },
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Badge icona allarme in stile Material 3 con contenitore dedicato
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.size(64.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Alarm,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier
                            .padding(14.dp)
                            .size(36.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Titolo principale del dialogo
                AutoResizedText(
                    text = stringResource(R.string.titolo_durata_partita_scaduta),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Messaggio descrittivo che informa l'utente dello scadere del tempo limite
                Text(
                    text = stringResource(R.string.msg_durata_partita_scaduta),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Riga superiore: estensioni rapide del tempo (+1 min / +5 min)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            stopAllAlarms()
                            onAddMinutes(1)
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        AutoResizedText(
                            text = stringResource(R.string.btn_aggiungi_1_min),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    FilledTonalButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            stopAllAlarms()
                            onAddMinutes(5)
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        AutoResizedText(
                            text = stringResource(R.string.btn_aggiungi_5_min),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Riga inferiore: decisioni definitive (Continua / Termina partita)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            stopAllAlarms()
                            onContinue()
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        AutoResizedText(
                            text = stringResource(R.string.btn_continua_partita),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            stopAllAlarms()
                            onEndMatch()
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Flag,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        AutoResizedText(
                            text = stringResource(R.string.btn_termina_partita),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Avvia uno schema di vibrazione intermittente continuo finché l'utente non ferma l'allarme.
 */
private fun avviaVibrazioneAllarmePartita(vibrator: Vibrator) {
    val timings = longArrayOf(0L, 450L, 250L)
    val amplitudes = intArrayOf(0, 255, 0)
    vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, 0))
}

/**
 * Riproduce la suoneria di allarme predefinita del telefono (o notifica come fallback).
 */
private fun riproduciSuonoAllarmePartita(context: Context): Ringtone? {
    return try {
        var suonoUri: Uri? = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        if (suonoUri == null) {
            suonoUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }
        val ringtone = RingtoneManager.getRingtone(context, suonoUri)
        ringtone?.play()
        ringtone
    } catch (_: Exception) {
        null
    }
}