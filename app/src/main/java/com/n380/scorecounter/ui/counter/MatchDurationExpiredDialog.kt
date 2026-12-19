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
    import androidx.compose.foundation.layout.IntrinsicSize
    import androidx.compose.foundation.layout.PaddingValues
    import androidx.compose.foundation.layout.Row
    import androidx.compose.foundation.layout.Spacer
    import androidx.compose.foundation.layout.displayCutoutPadding
    import androidx.compose.foundation.layout.fillMaxHeight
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
    import androidx.compose.material3.HorizontalDivider
    import androidx.compose.material3.Icon
    import androidx.compose.material3.MaterialTheme
    import androidx.compose.material3.OutlinedButton
    import androidx.compose.material3.Surface
    import androidx.compose.material3.Text
    import androidx.compose.material3.VerticalDivider
    import androidx.compose.runtime.Composable
    import androidx.compose.runtime.DisposableEffect
    import androidx.compose.runtime.LaunchedEffect
    import androidx.compose.runtime.getValue
    import androidx.compose.runtime.mutableStateOf
    import androidx.compose.runtime.remember
    import androidx.compose.runtime.setValue
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.graphics.luminance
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
     * STRUTTURA VISIVA (allineata a `DiceDialog` e `TimerDialog`):
     * - Superficie esterna `MaterialTheme.colorScheme.surfaceContainerHigh` per uno stacco netto dallo scrim scuro in entrambi i temi.
     * - Intestazione unica in alto: icona `Alarm` + titolo in `error` a sinistra e pillola `00:00` a destra.
     * - Unica card interna (`surfaceVariant` al 75%, raggio `20.dp`) per la massima contrastività visiva
     *   della descrizione e dei due chip rapidi `+1 min` / `+5 min` (divisore verticale in landscape,
     *   orizzontale in portrait).
     * - Azioni definitive `Continua` e `Termina` staccate fuori dalla card in basso, coerenti con
     *   `Chiudi` / `Rilancia` e `Avvia timer` / `Chiudi`.
     *
     * A COSA SERVE:
     * - Segnala la scadenza del tempo con suoneria di allarme di sistema e vibrazione continua.
     * - Ferma in sicurezza sveglia e vibrazione non appena l'utente sceglie un'azione o preme Indietro.
     * - Si adatta in modo ottimale a smartphone e tablet sia in portrait sia in landscape, proteggendo
     *   cutout, barre di sistema e schermi bassi / split-screen tramite `verticalScroll`.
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
        val isTablet = isTabletLandscape || isTabletPortrait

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

        // Dimensioni e spaziature calibrate per coerente armonia con DiceDialog e TimerDialog
        val sectionSpacing = when {
            isCompactLandscape -> 14.dp
            isTablet -> 18.dp
            else -> 16.dp
        }
        val horizontalPadding = when {
            isTabletLandscape -> 24.dp
            isTabletPortrait -> 24.dp
            else -> 20.dp
        }
        val verticalPadding = when {
            isCompactLandscape -> 18.dp
            isTablet -> 22.dp
            else -> 20.dp
        }
        val buttonHeight = if (isTablet) 52.dp else 48.dp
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
                // Superficie esterna identica per colore, bordo e raggio a DiceDialog e TimerDialog
                Surface(
                    modifier = Modifier
                        .then(
                            when {
                                isTabletLandscape -> Modifier.widthIn(max = 760.dp).fillMaxWidth(0.72f)
                                isCompactLandscape -> Modifier.widthIn(max = 680.dp).fillMaxWidth(0.88f)
                                isTabletPortrait -> Modifier.widthIn(max = 480.dp).fillMaxWidth(0.76f)
                                else -> Modifier.widthIn(max = 420.dp).fillMaxWidth(0.92f)
                            }
                        )
                        .wrapContentHeight()
                        .heightIn(max = screenHeight * maxHeightFraction),
                    shape = RoundedCornerShape(24.dp),
                    // 🧠 STACCO CROMATICO DALLE SUPERFICI:
                    // `surfaceContainerHigh` offre un'elevazione cromatica ben definita sia in tema chiaro sia in tema scuro,
                    // prevenendo che il corpo del dialogo si confonda con l'oscuramento (scrim) dello sfondo della partita.
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shadowElevation = 12.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
                        verticalArrangement = Arrangement.spacedBy(sectionSpacing)
                    ) {
                        // 1. Intestazione orizzontale: icona + titolo a sinistra, pillola "00:00" a destra
                        MatchExpiredHeaderRow(isTablet = isTablet)

                        // 2. Card interna unica: descrizione del tempo scaduto + estensioni rapide (+1/+5 min)
                        MatchExpiredInfoAndExtendCard(
                            isLandscape = isLandscape,
                            isTablet = isTablet,
                            buttonHeight = buttonHeight,
                            haptic = haptic,
                            onStopAllAlarms = stopAllAlarms,
                            onAddMinutes = onAddMinutes
                        )

                        // 3. Azioni definitive staccate fuori dalla card: Continua / Termina
                        MatchExpiredPrimaryActions(
                            isTablet = isTablet,
                            buttonHeight = buttonHeight,
                            haptic = haptic,
                            onStopAllAlarms = stopAllAlarms,
                            onContinue = onContinue,
                            onEndMatch = onEndMatch
                        )
                    }
                }
            }
        }
    }

    /**
     * Riga di intestazione coerente con `DiceDialog` (`[Casino] Lancio del dado   [D6]`) e `TimerDialog`:
     * icona `Alarm` + titolo in `error` a sinistra e pillola tonale `00:00` in alto a destra.
     */
    @Composable
    private fun MatchExpiredHeaderRow(
        isTablet: Boolean
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Alarm,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(if (isTablet) 32.dp else 28.dp)
            )

            AutoResizedText(
                text = stringResource(R.string.titolo_durata_partita_scaduta),
                style = if (isTablet) {
                    MaterialTheme.typography.headlineMedium
                } else {
                    MaterialTheme.typography.headlineSmall
                },
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Start,
                modifier = Modifier.weight(1f)
            )
        }
    }

    /**
     * Unica card tonale interna che racchiude il messaggio di scadenza e le due estensioni rapide
     * `+ 1 min` / `+ 5 min`, stilate con `surfaceVariant` al 75% per garantire un ottimo contrasto visivo
     * sia per il testo che per i chip tonali, senza rubare scena alle azioni definitive fuori dalla card.
     */
    @Composable
    private fun MatchExpiredInfoAndExtendCard(
        isLandscape: Boolean,
        isTablet: Boolean,
        buttonHeight: Dp,
        haptic: HapticFeedback,
        onStopAllAlarms: () -> Unit,
        onAddMinutes: (Int) -> Unit
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            // 🧠 CONTRASTO E GERARCHIA INTERNA:
            // `surfaceVariant` al 75% di opacità stacca nettamente dalla superficie `surfaceContainerHigh` del dialogo,
            // fornendo una base definita su cui il testo `onSurfaceVariant` e i chip `ExtendTimeChipButton` risultano perfettamente leggibili.
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.30f))
        ) {
            if (isLandscape) {
                // Landscape (smartphone e tablet): descrizione a sinistra, divisore verticale, +1/+5 a destra
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .padding(
                            horizontal = if (isTablet) 20.dp else 16.dp,
                            vertical = if (isTablet) 18.dp else 14.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isTablet) 20.dp else 16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.msg_durata_partita_scaduta),
                        style = if (isTablet) {
                            MaterialTheme.typography.bodyLarge
                        } else {
                            MaterialTheme.typography.bodyMedium
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.weight(1.1f)
                    )

                    VerticalDivider(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(vertical = 2.dp)
                            .width(1.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
                    )

                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ExtendTimeChipButton(
                            label = stringResource(R.string.btn_aggiungi_1_min),
                            buttonHeight = buttonHeight,
                            isTablet = isTablet,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onStopAllAlarms()
                                onAddMinutes(1)
                            }
                        )

                        ExtendTimeChipButton(
                            label = stringResource(R.string.btn_aggiungi_5_min),
                            buttonHeight = buttonHeight,
                            isTablet = isTablet,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onStopAllAlarms()
                                onAddMinutes(5)
                            }
                        )
                    }
                }
            } else {
                // Portrait (smartphone e tablet): descrizione sopra, divisore orizzontale, +1/+5 sotto
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(if (isTablet) 20.dp else 16.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isTablet) 16.dp else 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.msg_durata_partita_scaduta),
                        style = if (isTablet) {
                            MaterialTheme.typography.bodyLarge
                        } else {
                            MaterialTheme.typography.bodyMedium
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f),
                        thickness = 1.dp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ExtendTimeChipButton(
                            label = stringResource(R.string.btn_aggiungi_1_min),
                            buttonHeight = buttonHeight,
                            isTablet = isTablet,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onStopAllAlarms()
                                onAddMinutes(1)
                            }
                        )

                        ExtendTimeChipButton(
                            label = stringResource(R.string.btn_aggiungi_5_min),
                            buttonHeight = buttonHeight,
                            isTablet = isTablet,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onStopAllAlarms()
                                onAddMinutes(5)
                            }
                        )
                    }
                }
            }
        }
    }

    /**
     * Chip tonale neutro per le estensioni rapide (`+ 1 min` / `+ 5 min`), senza colori `primary`
     * né `secondary`: si stacca dalla card interna usando `surfaceContainerHighest` in tema scuro
     * e `surfaceContainerLowest` con leggera ombra in tema chiaro, bordo `outline` ben definito
     * e contenuto (testo + icona `+`) in `onSurface`.
     */
    @Composable
    private fun ExtendTimeChipButton(
        label: String,
        buttonHeight: Dp,
        isTablet: Boolean,
        modifier: Modifier = Modifier,
        onClick: () -> Unit
    ) {
        val isDarkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f

        val containerColor = if (isDarkTheme) {
            MaterialTheme.colorScheme.surfaceContainerHighest
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        }

        val borderStroke = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(
                alpha = if (isDarkTheme) 0.55f else 0.45f
            )
        )

        val elevation = ButtonDefaults.filledTonalButtonElevation(
            defaultElevation = if (isDarkTheme) 0.dp else 2.dp,
            pressedElevation = 0.dp
        )

        FilledTonalButton(
            onClick = onClick,
            shape = RoundedCornerShape(16.dp),
            border = borderStroke,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = containerColor,
                contentColor = MaterialTheme.colorScheme.onSurface
            ),
            elevation = elevation,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
            modifier = modifier.height(buttonHeight)
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(if (isTablet) 20.dp else 18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            AutoResizedText(
                text = label,
                style = if (isTablet) {
                    MaterialTheme.typography.titleMedium
                } else {
                    MaterialTheme.typography.labelLarge
                },
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }

    /**
     * Decisioni definitive esterne alla card interna:
     * `Continua` (`OutlinedButton`, parallelo a `Chiudi`) e `Termina` (`Button` in `error`).
     */
    @Composable
    private fun MatchExpiredPrimaryActions(
        isTablet: Boolean,
        buttonHeight: Dp,
        haptic: HapticFeedback,
        onStopAllAlarms: () -> Unit,
        onContinue: () -> Unit,
        onEndMatch: () -> Unit
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onStopAllAlarms()
                    onContinue()
                },
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(buttonHeight)
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(if (isTablet) 22.dp else 20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                AutoResizedText(
                    text = stringResource(R.string.btn_continua_partita),
                    style = MaterialTheme.typography.titleMedium,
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
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(buttonHeight)
            ) {
                Icon(
                    imageVector = Icons.Filled.Flag,
                    contentDescription = null,
                    modifier = Modifier.size(if (isTablet) 22.dp else 20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                AutoResizedText(
                    text = stringResource(R.string.btn_termina_partita),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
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