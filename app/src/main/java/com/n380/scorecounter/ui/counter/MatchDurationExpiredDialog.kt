package com.n380.scorecounter.ui.counter

import android.content.Context
import android.content.res.Configuration
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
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
 * - Si adatta in modo responsivo a smartphone e tablet sia in verticale (colonna singola)
 *   sia in orizzontale (layout a 2 colonne affiancate), con scorrimento verticale di sicurezza
 *   (`verticalScroll`) e rispetto delle barre di sistema/cutout per evitare tagli dei pulsanti.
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

    // Rilevamento orientamento e classe schermo (coerente con DiceDialogLandscape e TimerDialogLandscape)
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isTabletLandscape = configuration.screenWidthDp >= 840 && configuration.screenHeightDp >= 500
    val isCompactLandscape = isLandscape && !isTabletLandscape
    val isTabletPortrait = !isLandscape && configuration.screenWidthDp >= 600

    // Inizializzazione sicura del motore di vibrazione hardware (Android 12+)
    val vibratorManager = remember {
        context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
    }
    val vibrator = remember { vibratorManager?.defaultVibrator }

    // Riferimento alla suoneria di allarme attualmente in riproduzione
    var activeRingtone by remember { mutableStateOf<Ringtone?>(null) }

    // Funzione centralizzata per interrompere immediatamente sia vibrazione che audio
    val stopAllAlarms: () -> Unit = {
        vibrator?.cancel()
        activeRingtone?.stop()
        activeRingtone = null
    }

    // All'apertura del dialogo fa partire subito la vibrazione continua e il suono della sveglia
    LaunchedEffect(Unit) {
        if (vibrator != null && vibrator.hasVibrator()) {
            avviaVibrazioneAllarmePartita(vibrator)
        }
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

    // Dimensioni e spaziature calibrate per Smartphone/Tablet Portrait e Landscape
    val outerCardShape = RoundedCornerShape(
        if (isCompactLandscape) 24.dp else 28.dp
    )
    val badgeSize = when {
        isCompactLandscape -> 52.dp
        isTabletLandscape || isTabletPortrait -> 68.dp
        else -> 64.dp
    }
    val buttonHeight = if (isTabletLandscape || isTabletPortrait) 52.dp else 48.dp
    val maxHeightFraction = if (isLandscape) 0.90f else 0.88f

    Dialog(
        onDismissRequest = {
            stopAllAlarms()
            onContinue()
        },
        // `usePlatformDefaultWidth = false` sblocca la larghezza in landscape;
        // `decorFitsSystemWindows = false` permette di gestire in sicurezza cutout e barre di sistema
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        // Contenitore a schermo intero senza click esterno (mantiene `dismissOnClickOutside = false`)
        // che applica margini sicuri rispetto a status bar, gesture bar e fotocamera laterale in landscape
        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .displayCutoutPadding()
                .padding(
                    horizontal = if (isCompactLandscape) 16.dp else 20.dp,
                    vertical = if (isCompactLandscape) 10.dp else 16.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .then(
                        when {
                            isTabletLandscape -> Modifier.widthIn(max = 720.dp).fillMaxWidth(0.72f)
                            isCompactLandscape -> Modifier.widthIn(max = 760.dp).fillMaxWidth(0.94f)
                            isTabletPortrait -> Modifier.widthIn(max = 460.dp).fillMaxWidth(0.76f)
                            else -> Modifier.widthIn(max = 420.dp).fillMaxWidth(0.92f)
                        }
                    )
                    .wrapContentHeight()
                    .heightIn(max = screenHeight * maxHeightFraction),
                shape = outerCardShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                shadowElevation = 12.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            ) {
                if (isLandscape) {
                    // ====================================================================
                    // LAYOUT ORIZZONTALE (Smartphone & Tablet Landscape): 2 COLONNE AFFIANCATE
                    // ====================================================================
                    // `verticalScroll` sul Row garantisce che nessun pulsante resti mai tagliato
                    // anche su schermi molto bassi, split-screen, traduzioni lunghe o font grandi.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(
                                horizontal = if (isTabletLandscape) 28.dp else 20.dp,
                                vertical = if (isTabletLandscape) 26.dp else 18.dp
                            ),
                        horizontalArrangement = Arrangement.spacedBy(if (isTabletLandscape) 24.dp else 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Colonna sinistra (46%): badge allarme, titolo e descrizione
                        Column(
                            modifier = Modifier.weight(0.46f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            MatchExpiredHeader(
                                badgeSize = badgeSize,
                                isCompact = isCompactLandscape
                            )
                        }

                        // Colonna destra (54%): pannello tonale con le 4 azioni rapide
                        Column(
                            modifier = Modifier.weight(0.54f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            MatchExpiredActionsPanel(
                                buttonHeight = buttonHeight,
                                isCompact = isCompactLandscape,
                                haptic = haptic,
                                onStopAllAlarms = stopAllAlarms,
                                onAddMinutes = onAddMinutes,
                                onContinue = onContinue,
                                onEndMatch = onEndMatch
                            )
                        }
                    }
                } else {
                    // ====================================================================
                    // LAYOUT VERTICALE (Smartphone & Tablet Portrait): COLONNA SINGOLA
                    // ====================================================================
                    // Anche in portrait abilitiamo lo scroll verticale per proteggere da split-screen
                    // e scale di testo elevate.
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(
                                horizontal = if (isTabletPortrait) 28.dp else 22.dp,
                                vertical = if (isTabletPortrait) 28.dp else 24.dp
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        MatchExpiredHeader(
                            badgeSize = badgeSize,
                            isCompact = false
                        )

                        Spacer(modifier = Modifier.height(if (isTabletPortrait) 24.dp else 20.dp))

                        MatchExpiredActionsPanel(
                            buttonHeight = buttonHeight,
                            isCompact = false,
                            haptic = haptic,
                            onStopAllAlarms = stopAllAlarms,
                            onAddMinutes = onAddMinutes,
                            onContinue = onContinue,
                            onEndMatch = onEndMatch
                        )
                    }
                }
            }
        }
    }
}

/**
 * Sezione intestazione condivisa tra layout verticale e orizzontale:
 * badge icona allarme in stile Material 3 con bordo sottile, titolo adattivo e testo descrittivo.
 */
@Composable
private fun MatchExpiredHeader(
    badgeSize: Dp,
    isCompact: Boolean
) {
    // Badge icona allarme in stile Material 3 con contenitore dedicato
    Surface(
        shape = RoundedCornerShape(if (isCompact) 16.dp else 20.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.25f)),
        modifier = Modifier.size(badgeSize)
    ) {
        Icon(
            imageVector = Icons.Filled.Alarm,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier
                .padding(if (isCompact) 12.dp else 14.dp)
                .fillMaxSize()
        )
    }

    Spacer(modifier = Modifier.height(if (isCompact) 12.dp else 18.dp))

    // Titolo principale del dialogo
    AutoResizedText(
        text = stringResource(R.string.titolo_durata_partita_scaduta),
        style = if (isCompact) {
            MaterialTheme.typography.titleLarge
        } else {
            MaterialTheme.typography.headlineSmall
        },
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center
    )

    Spacer(modifier = Modifier.height(if (isCompact) 6.dp else 10.dp))

    // Messaggio descrittivo che informa l'utente dello scadere del tempo limite
    Text(
        text = stringResource(R.string.msg_durata_partita_scaduta),
        style = if (isCompact) {
            MaterialTheme.typography.bodySmall
        } else {
            MaterialTheme.typography.bodyMedium
        },
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}

/**
 * Pannello tonale contenente i 4 pulsanti di azione, raggruppati in modo coerente con
 * le card secondarie di `TimerDialogLandscape` e `DiceDialog`:
 * - Riga superiore: estensioni rapide del tempo (`+1 min`, `+5 min`)
 * - Riga inferiore: decisioni definitive (`Continua`, `Termina partita`)
 */
@Composable
private fun MatchExpiredActionsPanel(
    buttonHeight: Dp,
    isCompact: Boolean,
    haptic: HapticFeedback,
    onStopAllAlarms: () -> Unit,
    onAddMinutes: (Int) -> Unit,
    onContinue: () -> Unit,
    onEndMatch: () -> Unit
) {
    // Padding orizzontale ridotto nei bottoni per dare respiro alle etichette localizzate più lunghe
    val buttonContentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
    val buttonGap = if (isCompact) 10.dp else 12.dp

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (isCompact) 12.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(buttonGap)
        ) {
            // Riga superiore: estensioni rapide del tempo (+1 min / +5 min)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(buttonGap)
            ) {
                FilledTonalButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        onStopAllAlarms()
                        onAddMinutes(1)
                    },
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = buttonContentPadding,
                    modifier = Modifier
                        .weight(1f)
                        .height(buttonHeight)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    AutoResizedText(
                        text = stringResource(R.string.btn_aggiungi_1_min),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                FilledTonalButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        onStopAllAlarms()
                        onAddMinutes(5)
                    },
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = buttonContentPadding,
                    modifier = Modifier
                        .weight(1f)
                        .height(buttonHeight)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    AutoResizedText(
                        text = stringResource(R.string.btn_aggiungi_5_min),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Riga inferiore: decisioni definitive (Continua / Termina partita)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(buttonGap)
            ) {
                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onStopAllAlarms()
                        onContinue()
                    },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = buttonContentPadding,
                    modifier = Modifier
                        .weight(1f)
                        .height(buttonHeight)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    AutoResizedText(
                        text = stringResource(R.string.btn_continua_partita),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onStopAllAlarms()
                        onEndMatch()
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    contentPadding = buttonContentPadding,
                    modifier = Modifier
                        .weight(1f)
                        .height(buttonHeight)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Flag,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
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