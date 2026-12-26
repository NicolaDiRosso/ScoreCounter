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
object TimerSoundController {
    @Volatile
    private var activeRingtone: Ringtone? = null

    /** Avvia sveglia (in loop su canale USAGE_ALARM) e vibrazione continua, fermando prima eventuali suoni residui. */
    @Synchronized
    fun startAlarm(context: Context) {
        val appContext = context.applicationContext
        stopAlarm(appContext)

        val vibrator = appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
        if (vibrator?.hasVibrator() == true) {
            val timings = longArrayOf(0L, 400L, 200L, 400L, 200L)
            val amplitudes = intArrayOf(0, 255, 0, 255, 0)
            vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, 0))
        }

        activeRingtone = try {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            RingtoneManager.getRingtone(appContext, soundUri)?.apply {
                audioAttributes = AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .build()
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

    /** Controlla se una notifica è ancora realmente visibile nella tendina di sistema. */
    fun isNotificationActive(context: Context, notificationId: Int): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return true
        return try {
            manager.activeNotifications.any { it.id == notificationId }
        } catch (_: Exception) {
            true
        }
    }

    /** Crea (in modo idempotente) i due canali: silenzioso in corso e sveglia alla scadenza. */
    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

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

    @SuppressLint("MissingPermission")
    fun showOngoingGameTimerNotification(context: Context, endTimeMillis: Long) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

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

    @SuppressLint("MissingPermission")
    fun showExpiredNotification(
        context: Context,
        isGameTimer: Boolean,
        matchTitle: String
    ) {
        if (!hasNotificationPermission(context)) {
            if (isGameTimer) TimerAlarmStore.setGameExpiredNotifPosted(context, false)
            return
        }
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

        val builder = NotificationCompat.Builder(context, TimerNotificationConstants.CHANNEL_EXPIRED_ID)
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
            .setDeleteIntent(stopIntent)

        if (isGameTimer) {
            builder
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
        } else {
            // Azioni dedicate per il timer globale scaduto: termina partita o aggiungi +1 minuto
            val endMatchIntent = PendingIntent.getActivity(
                context,
                TimerNotificationConstants.REQ_END_MATCH,
                Intent(context, MainActivity::class.java).apply {
                    action = TimerNotificationConstants.ACTION_END_MATCH_FROM_NOTIFICATION
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val addOneMinuteIntent = PendingIntent.getBroadcast(
                context,
                TimerNotificationConstants.REQ_ADD_ONE_MIN_MATCH,
                Intent(context, TimerAlarmReceiver::class.java).apply {
                    action = TimerNotificationConstants.ACTION_MATCH_ADD_ONE_MIN
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            builder
                .addAction(
                    NotificationCompat.Action.Builder(
                        0,
                        context.getString(R.string.notif_action_end_match),
                        endMatchIntent
                    ).build()
                )
                .addAction(
                    NotificationCompat.Action.Builder(
                        0,
                        context.getString(R.string.notif_action_add_one_min),
                        addOneMinuteIntent
                    ).build()
                )
        }

        val notification = builder.build()
        notification.flags = notification.flags or Notification.FLAG_INSISTENT

        val posted = postSafely(context, expiredId, notification)
        if (isGameTimer) {
            TimerAlarmStore.setGameExpiredNotifPosted(context, posted)
        }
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
    private fun postSafely(context: Context, id: Int, notification: Notification): Boolean {
        return try {
            NotificationManagerCompat.from(context).notify(id, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}