package com.n380.scorecounter.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.VibrationEffect
import android.os.VibratorManager
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.n380.scorecounter.MainActivity
import com.n380.scorecounter.R

// ====================================================================
// CONTROLLER CENTRALIZZATO AUDIO & VIBRAZIONE DEL TIMER DI GIOCO
// ====================================================================
// 🧠 PERCHÉ È QUI E NON DENTRO TimerDialog:
// Se il riferimento al `Ringtone` restava in una variabile `remember` di Compose,
// un secondo ON_RESUME o il tasto "Ferma" nella notifica (BroadcastReceiver)
// non potevano mai fermare la suoneria precedente, lasciandola suonare all'infinito.
// Centralizzandolo in un singleton con `applicationContext`, esiste al massimo
// UNA sola suoneria attiva alla volta e chiunque può fermarla istantaneamente.
object TimerSoundController {
    @Volatile
    private var activeRingtone: Ringtone? = null

    /** Avvia sveglia (in loop su canale USAGE_ALARM) e vibrazione continua, fermando prima eventuali suoni residui. */
    @Synchronized
    fun startAlarm(context: Context) {
        val appContext = context.applicationContext
        // 1. Ferma sempre un eventuale ringtone o vibrazione già attivi (evita doppioni e leak)
        stopAlarm(appContext)

        // 2. Avvia la vibrazione continua ad onda solo se il dispositivo dispone del motore aptico
        val vibrator = appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
        if (vibrator?.hasVibrator() == true) {
            val timings = longArrayOf(0L, 400L, 200L, 400L, 200L)
            val amplitudes = intArrayOf(0, 255, 0, 255, 0)
            // L'indice `0` indica di ripetere il pattern dall'inizio finché non viene chiamato `cancel()`
            vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, 0))
        }

        // 3. Riproduce la suoneria predefinita di sistema sul flusso sveglia (USAGE_ALARM)
        activeRingtone = try {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            RingtoneManager.getRingtone(appContext, soundUri)?.apply {
                audioAttributes = AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .build()
                // Su minSdk 34+ `isLooping` è sempre supportato e ripete la sveglia senza interruzioni
                isLooping = true
                play()
            }
        } catch (_: Exception) {
            null
        }
    }

    /** Vibrazione breve crescente negli ultimi 3 secondi (3, 2, 1) del timer di gioco. */
    fun vibrateCountdownTick(context: Context, remainingSeconds: Long) {
        val vibrator = context.applicationContext
            .getSystemService(VibratorManager::class.java)?.defaultVibrator ?: return
        if (!vibrator.hasVibrator()) return
        val amplitude = when (remainingSeconds) {
            3L -> 60
            2L -> 140
            1L -> 255
            else -> 255
        }
        vibrator.vibrate(VibrationEffect.createOneShot(180L, amplitude))
    }

    /** Ferma immediatamente sia la suoneria sia la vibrazione del timer di gioco. */
    @Synchronized
    fun stopAlarm(context: Context) {
        val appContext = context.applicationContext
        try {
            activeRingtone?.stop()
        } catch (_: Exception) {
            // Alcuni dispositivi sollevano eccezioni se il ringtone è già stato rilasciato dal sistema
        } finally {
            activeRingtone = null
        }

        try {
            appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator?.cancel()
        } catch (_: Exception) {
            // Ignora eventuali errori di servizio hardware non disponibile
        }
    }
}

// ====================================================================
// GESTORE CANALI E NOTIFICHE LOCALI TIMER
// ====================================================================
object TimerNotificationManager {

    fun hasNotificationPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED

    /** Crea (in modo idempotente) i due canali: silenzioso in corso e sveglia alla scadenza. */
    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        // Canale 1: notifica silenziosa con countdown live in background
        val ongoingChannel = NotificationChannel(
            TimerNotificationConstants.CHANNEL_ONGOING_ID,
            context.getString(R.string.notif_channel_ongoing_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notif_channel_ongoing_desc)
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        // Canale 2: notifica di scadenza con suoneria sveglia e vibrazione
        val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttributes = AudioAttributes.Builder()
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .setUsage(AudioAttributes.USAGE_ALARM)
            .build()

        val expiredChannel = NotificationChannel(
            TimerNotificationConstants.CHANNEL_EXPIRED_ID,
            context.getString(R.string.notif_channel_expired_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_expired_desc)
            setSound(alarmUri, audioAttributes)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 500L, 250L, 500L, 250L, 700L)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        manager.createNotificationChannel(ongoingChannel)
        manager.createNotificationChannel(expiredChannel)
    }

    /**
     * Mostra la notifica silenziosa della partita in background con cronometro nativo Android:
     * - Countdown se `isCountdown && !isOvertime` (`referenceTimeMillis` = timestamp di scadenza)
     * - Count-up rosso se `isOvertime` (`referenceTimeMillis` = timestamp di inizio overtime)
     * - Count-up normale se non c'è limite (`referenceTimeMillis` = timestamp di avvio virtuale)
     *
     * Visualizzazione pulita: il cronometro vive nativamente nell'header (`ScoreCounter • 00:37`),
     * quindi evitiamo righe di testo ridondanti come "Tempo rimanente della sfida" nel countdown/count-up
     * normale e lasciamo una seconda riga solo durante l'Overtime.
     */
    @SuppressLint("MissingPermission")
    fun showOngoingMatchNotification(
        context: Context,
        matchTitle: String,
        isCountdown: Boolean,
        isOvertime: Boolean,
        referenceTimeMillis: Long
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val resolvedTitle = matchTitle.ifBlank { context.getString(R.string.titolo_sfida_default) }
        val displayTitle: CharSequence = if (isOvertime) {
            coloredText(resolvedTitle, TimerNotificationConstants.EXPIRED_ALERT_COLOR)
        } else {
            resolvedTitle
        }

        val builder = NotificationCompat.Builder(context, TimerNotificationConstants.CHANNEL_ONGOING_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(displayTitle)
            .setWhen(referenceTimeMillis)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(isCountdown && !isOvertime)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openMatchPendingIntent(context, openGameTimer = false))

        // Mostra il corpo rosso solo in Overtime per non duplicare/staccare l'indicazione del timer
        if (isOvertime) {
            builder
                .setContentText(
                    coloredText(
                        context.getString(R.string.notif_match_overtime_running),
                        TimerNotificationConstants.EXPIRED_ALERT_COLOR
                    )
                )
                .setColor(TimerNotificationConstants.EXPIRED_ALERT_COLOR)
        }

        postSafely(context, TimerNotificationConstants.NOTIFICATION_ID_MATCH_ONGOING, builder.build())
    }

    /** Mostra la notifica silenziosa col countdown del Timer di gioco (`TimerDialog`). */
    @SuppressLint("MissingPermission")
    fun showOngoingGameTimerNotification(context: Context, endTimeMillis: Long) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        // Layout pulito a 2 righe: "ScoreCounter • 00:30" + "Timer di gioco" (senza riga superflua sotto)
        val notification = NotificationCompat.Builder(context, TimerNotificationConstants.CHANNEL_ONGOING_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(context.getString(R.string.notif_game_timer_title))
            .setWhen(endTimeMillis)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openMatchPendingIntent(context, openGameTimer = true))
            .build()

        postSafely(context, TimerNotificationConstants.NOTIFICATION_ID_GAME_ONGOING, notification)
    }

    /**
     * Sostituisce la notifica silenziosa con l'avviso rosso di tempo scaduto
     * (suoneria sveglia + vibrazione + visibilità sulla lock screen).
     */
    @SuppressLint("MissingPermission")
    fun showExpiredNotification(
        context: Context,
        isGameTimer: Boolean,
        matchTitle: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val ongoingId = if (isGameTimer) {
            TimerNotificationConstants.NOTIFICATION_ID_GAME_ONGOING
        } else {
            TimerNotificationConstants.NOTIFICATION_ID_MATCH_ONGOING
        }
        val expiredId = if (isGameTimer) {
            TimerNotificationConstants.NOTIFICATION_ID_GAME_EXPIRED
        } else {
            TimerNotificationConstants.NOTIFICATION_ID_MATCH_EXPIRED
        }
        val stopRequestCode = if (isGameTimer) {
            TimerNotificationConstants.REQ_STOP_GAME
        } else {
            TimerNotificationConstants.REQ_STOP_MATCH
        }

        // Rimuove prima il countdown silenzioso per mantenere pulita la tendina
        NotificationManagerCompat.from(context).cancel(ongoingId)

        val baseTitle = if (isGameTimer) {
            context.getString(R.string.notif_game_timer_title)
        } else {
            matchTitle.ifBlank { context.getString(R.string.titolo_sfida_default) }
        }
        val redTitle = coloredText("00:00 • $baseTitle", TimerNotificationConstants.EXPIRED_ALERT_COLOR)
        val redBody = coloredText(
            context.getString(
                if (isGameTimer) R.string.notif_game_timer_expired_body
                else R.string.notif_match_expired_body
            ),
            TimerNotificationConstants.EXPIRED_ALERT_COLOR
        )

        // PendingIntent distinto: se è il timer di gioco, l'app aprirà anche direttamente `TimerDialog`
        val openIntent = openMatchPendingIntent(context, openGameTimer = isGameTimer)
        val stopIntent = PendingIntent.getBroadcast(
            context,
            stopRequestCode,
            Intent(context, TimerAlarmReceiver::class.java).apply {
                action = TimerNotificationConstants.ACTION_DISMISS_EXPIRED_NOTIFICATION
                putExtra(TimerNotificationConstants.EXTRA_NOTIFICATION_ID, expiredId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, TimerNotificationConstants.CHANNEL_EXPIRED_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(redTitle)
            .setContentText(redBody)
            .setColor(TimerNotificationConstants.EXPIRED_ALERT_COLOR)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setContentIntent(openIntent)
            // Anche eliminando la notifica con uno swipe laterale fermiamo l'audio e puliamo lo stato pendente
            .setDeleteIntent(stopIntent)
            .addAction(
                NotificationCompat.Action.Builder(
                    0,
                    context.getString(R.string.notif_action_stop),
                    stopIntent
                ).build()
            )
            .addAction(
                NotificationCompat.Action.Builder(
                    0,
                    context.getString(R.string.notif_action_open_match),
                    openIntent
                ).build()
            )
            .build()

        // Sui dispositivi che la rispettano, ripete la suoneria finché l'utente non interagisce
        notification.flags = notification.flags or Notification.FLAG_INSISTENT

        postSafely(context, expiredId, notification)
    }

    fun cancelOngoingMatch(context: Context) {
        NotificationManagerCompat.from(context).cancel(TimerNotificationConstants.NOTIFICATION_ID_MATCH_ONGOING)
    }

    fun cancelOngoingGame(context: Context) {
        NotificationManagerCompat.from(context).cancel(TimerNotificationConstants.NOTIFICATION_ID_GAME_ONGOING)
    }

    fun cancelExpiredMatch(context: Context) {
        NotificationManagerCompat.from(context).cancel(TimerNotificationConstants.NOTIFICATION_ID_MATCH_EXPIRED)
    }

    fun cancelExpiredGame(context: Context) {
        NotificationManagerCompat.from(context).cancel(TimerNotificationConstants.NOTIFICATION_ID_GAME_EXPIRED)
    }

    fun cancelAllOngoing(context: Context) {
        cancelOngoingMatch(context)
        cancelOngoingGame(context)
    }

    fun cancelAll(context: Context) {
        cancelAllOngoing(context)
        cancelExpiredMatch(context)
        cancelExpiredGame(context)
    }

    private fun openMatchPendingIntent(context: Context, openGameTimer: Boolean): PendingIntent {
        val action = if (openGameTimer) {
            TimerNotificationConstants.ACTION_OPEN_GAME_TIMER
        } else {
            TimerNotificationConstants.ACTION_OPEN_ACTIVE_MATCH
        }
        val requestCode = if (openGameTimer) {
            TimerNotificationConstants.REQ_OPEN_GAME_TIMER
        } else {
            TimerNotificationConstants.REQ_OPEN_MATCH
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            this.action = action
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun coloredText(text: String, color: Int): CharSequence =
        SpannableString(text).apply {
            setSpan(ForegroundColorSpan(color), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

    @SuppressLint("MissingPermission")
    private fun postSafely(context: Context, id: Int, notification: Notification) {
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
            // Permesso notifiche revocato tra il controllo e l'invio: ignora senza crash
        }
    }
}