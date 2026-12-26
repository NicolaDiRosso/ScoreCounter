package com.n380.scorecounter.notifications

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat

// ====================================================================
// RECEIVER DI SCADENZA TIMER E AZIONI RAPIDE DA NOTIFICA
// ====================================================================
class TimerAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            TimerNotificationConstants.ACTION_MATCH_TIMER_EXPIRED -> {
                val expectedEnd = intent.getLongExtra(TimerNotificationConstants.EXTRA_EXPECTED_END_MILLIS, 0L)
                val storedEnd = TimerAlarmStore.getMatchEndTimeMillis(context)

                if (!TimerAlarmStore.isMatchRunning(context) || storedEnd <= 0L) return
                if (expectedEnd != 0L && expectedEnd != storedEnd) return
                if (TimerAlarmStore.isAppInForeground(context)) return

                val title = intent.getStringExtra(TimerNotificationConstants.EXTRA_MATCH_TITLE)
                    ?.ifBlank { TimerAlarmStore.getMatchTitle(context) }
                    .orEmpty()

                TimerAlarmStore.markMatchExpired(context)
                TimerNotificationManager.showExpiredNotification(
                    context = context,
                    isGameTimer = false,
                    matchTitle = title
                )
            }

            TimerNotificationConstants.ACTION_GAME_TIMER_EXPIRED -> {
                val expectedEnd = intent.getLongExtra(TimerNotificationConstants.EXTRA_EXPECTED_END_MILLIS, 0L)
                val storedEnd = TimerAlarmStore.getGameTimerEndTimeMillis(context)

                if (!TimerAlarmStore.isGameTimerRunning(context) || storedEnd <= 0L) return
                if (expectedEnd != 0L && expectedEnd != storedEnd) return
                if (TimerAlarmStore.isAppInForeground(context)) return

                TimerAlarmStore.markGameTimerExpired(context)
                TimerNotificationManager.showExpiredNotification(
                    context = context,
                    isGameTimer = true,
                    matchTitle = ""
                )
            }

            TimerNotificationConstants.ACTION_DISMISS_EXPIRED_NOTIFICATION -> {
                val notifId = intent.getIntExtra(TimerNotificationConstants.EXTRA_NOTIFICATION_ID, 0)
                if (notifId != 0) {
                    NotificationManagerCompat.from(context).cancel(notifId)
                }

                when (notifId) {
                    TimerNotificationConstants.NOTIFICATION_ID_GAME_EXPIRED -> {
                        TimerNotificationManager.cancelExpiredGame(context)
                        TimerSoundController.stopAlarm(context)
                        TimerAlarmScheduler.cancelGameTimerExpiry(context)
                        TimerAlarmStore.markGameTimerStoppedFromNotification(context)
                    }
                    TimerNotificationConstants.NOTIFICATION_ID_MATCH_EXPIRED -> {
                        TimerNotificationManager.cancelExpiredMatch(context)
                        TimerSoundController.stopAlarm(context)
                        TimerAlarmStore.setMatchExpiredPending(context, false)
                    }
                }
            }

            TimerNotificationConstants.ACTION_MATCH_ADD_ONE_MIN -> {
                // Estende di 60 secondi il timer globale direttamente dalla notifica (lock screen / tendina)
                // interrompendo subito sia la suoneria della notifica sia eventuali sveglie attive in TimerSoundController.
                TimerNotificationManager.cancelExpiredMatch(context)
                TimerSoundController.stopAlarm(context)
                val baseSeconds = TimerAlarmStore.getMatchBaseSeconds(context)
                val previousMax = TimerAlarmStore.getMatchMaxDurationSeconds(context) ?: baseSeconds
                val newMaxSeconds = previousMax + 60L
                val nowMillis = System.currentTimeMillis()
                val newEndTimeMillis = nowMillis + 60_000L
                val matchTitle = TimerAlarmStore.getMatchTitle(context)

                TimerAlarmStore.saveMatchTimerStarted(
                    context = context,
                    baseSeconds = previousMax,
                    startedAtMillis = nowMillis,
                    maxDurationSeconds = newMaxSeconds,
                    endTimeMillis = newEndTimeMillis,
                    isOvertime = false,
                    matchTitle = matchTitle
                )
                TimerAlarmScheduler.scheduleMatchExpiry(context, newEndTimeMillis, matchTitle)
                TimerNotificationManager.showOngoingMatchNotification(
                    context = context,
                    matchTitle = matchTitle,
                    isCountdown = true,
                    isOvertime = false,
                    referenceTimeMillis = newEndTimeMillis
                )
            }

            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> {
                TimerAlarmScheduler.rescheduleActiveAlarms(context)
            }
        }
    }
}