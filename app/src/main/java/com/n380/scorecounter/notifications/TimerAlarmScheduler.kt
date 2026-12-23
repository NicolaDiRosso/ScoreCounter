package com.n380.scorecounter.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

// ====================================================================
// PIANIFICATORE ALLARMI (AlarmManager con fallback sicuro)
// ====================================================================
object TimerAlarmScheduler {

    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return false
        return alarmManager.canScheduleExactAlarms()
    }

    /** Intent pronto per aprire le impostazioni "Sveglie e promemoria" se vorrai offrirlo in futuro. */
    fun createExactAlarmSettingsIntent(context: Context): Intent =
        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }

    fun scheduleMatchExpiry(context: Context, endTimeMillis: Long, matchTitle: String) {
        if (endTimeMillis <= System.currentTimeMillis()) return
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = buildMatchAlarmIntent(context, endTimeMillis, matchTitle)
        scheduleExactOrFallback(alarmManager, endTimeMillis, pendingIntent)
    }

    fun cancelMatchExpiry(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            TimerNotificationConstants.REQ_ALARM_MATCH,
            Intent(context, TimerAlarmReceiver::class.java).apply {
                action = TimerNotificationConstants.ACTION_MATCH_TIMER_EXPIRED
            },
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    fun scheduleGameTimerExpiry(context: Context, endTimeMillis: Long) {
        if (endTimeMillis <= System.currentTimeMillis()) return
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = buildGameAlarmIntent(context, endTimeMillis)
        scheduleExactOrFallback(alarmManager, endTimeMillis, pendingIntent)
    }

    fun cancelGameTimerExpiry(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            TimerNotificationConstants.REQ_ALARM_GAME,
            Intent(context, TimerAlarmReceiver::class.java).apply {
                action = TimerNotificationConstants.ACTION_GAME_TIMER_EXPIRED
            },
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    /** Ripianifica eventuali timer attivi quando l'utente concede "Sveglie e promemoria". */
    fun rescheduleActiveAlarms(context: Context) {
        val now = System.currentTimeMillis()
        if (TimerAlarmStore.isMatchRunning(context) && !TimerAlarmStore.isMatchOvertime(context)) {
            val matchEnd = TimerAlarmStore.getMatchEndTimeMillis(context)
            if (matchEnd > now) {
                scheduleMatchExpiry(context, matchEnd, TimerAlarmStore.getMatchTitle(context))
            }
        }
        if (TimerAlarmStore.isGameTimerRunning(context)) {
            val gameEnd = TimerAlarmStore.getGameTimerEndTimeMillis(context)
            if (gameEnd > now) {
                scheduleGameTimerExpiry(context, gameEnd)
            }
        }
    }

    private fun buildMatchAlarmIntent(
        context: Context,
        endTimeMillis: Long,
        matchTitle: String
    ): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            TimerNotificationConstants.REQ_ALARM_MATCH,
            Intent(context, TimerAlarmReceiver::class.java).apply {
                action = TimerNotificationConstants.ACTION_MATCH_TIMER_EXPIRED
                putExtra(TimerNotificationConstants.EXTRA_EXPECTED_END_MILLIS, endTimeMillis)
                putExtra(TimerNotificationConstants.EXTRA_MATCH_TITLE, matchTitle)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun buildGameAlarmIntent(
        context: Context,
        endTimeMillis: Long
    ): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            TimerNotificationConstants.REQ_ALARM_GAME,
            Intent(context, TimerAlarmReceiver::class.java).apply {
                action = TimerNotificationConstants.ACTION_GAME_TIMER_EXPIRED
                putExtra(TimerNotificationConstants.EXTRA_EXPECTED_END_MILLIS, endTimeMillis)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun scheduleExactOrFallback(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        if (alarmManager.canScheduleExactAlarms()) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
                return
            } catch (_: SecurityException) {
                // Fallback sicuro se il permesso viene revocato tra il controllo e l'invocazione
            }
        }
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
    }
}