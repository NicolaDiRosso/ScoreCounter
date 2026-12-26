package com.n380.scorecounter.notifications

import android.content.Context
import android.content.SharedPreferences

// ====================================================================
// ARCHIVIO SINCRONO STATO TIMER (SharedPreferences dedicato)
// ====================================================================
// 🧠 SPIEGAZIONE DIDATTICA:
// Mantiene i timestamp reali indipendentemente dal ciclo di vita della UI
// e senza alterare lo schema JSON del backup partite (`MatchBackup`).
object TimerAlarmStore {
    private const val PREFS_NAME = "score_counter_timer_state"

    private const val KEY_APP_IN_FOREGROUND = "app_in_foreground"

    // Cronometro / countdown globale della partita
    private const val KEY_MATCH_RUNNING = "match_is_running"
    private const val KEY_MATCH_BASE_SECONDS = "match_base_seconds"
    private const val KEY_MATCH_STARTED_AT_MILLIS = "match_started_at_millis"
    private const val KEY_MATCH_MAX_DURATION_SECONDS = "match_max_duration_seconds"
    private const val KEY_MATCH_END_TIME_MILLIS = "match_end_time_millis"
    private const val KEY_MATCH_IS_OVERTIME = "match_is_overtime"
    private const val KEY_MATCH_TITLE = "match_title"
    private const val KEY_MATCH_EXPIRED_PENDING = "match_expired_pending"

    // Timer di gioco interattivo (TimerDialog)
    private const val KEY_GAME_RUNNING = "game_is_running"
    private const val KEY_GAME_END_TIME_MILLIS = "game_end_time_millis"
    private const val KEY_GAME_EXPIRED_PENDING = "game_expired_pending"
    // Segnala alla UI che l'utente ha già fermato o rimosso la notifica di scadenza
    // mentre l'app era in background, così ON_RESUME può chiudere TimerDialog senza farlo risuonare.
    private const val KEY_GAME_STOPPED_FROM_NOTIFICATION = "game_stopped_from_notification"
    // Traccia se la notifica rossa 2002 è stata effettivamente pubblicata, per il controllo
    // di sicurezza tramite `activeNotifications` (senza impattare chi ha negato il permesso notifiche).
    private const val KEY_GAME_EXPIRED_NOTIF_POSTED = "game_expired_notif_posted"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun setAppInForeground(context: Context, inForeground: Boolean) {
        prefs(context).edit().putBoolean(KEY_APP_IN_FOREGROUND, inForeground).apply()
    }

    fun isAppInForeground(context: Context): Boolean =
        prefs(context).getBoolean(KEY_APP_IN_FOREGROUND, true)

    fun saveMatchTimerStarted(
        context: Context,
        baseSeconds: Long,
        startedAtMillis: Long,
        maxDurationSeconds: Long?,
        endTimeMillis: Long,
        isOvertime: Boolean,
        matchTitle: String
    ) {
        prefs(context).edit()
            .putBoolean(KEY_MATCH_RUNNING, true)
            .putLong(KEY_MATCH_BASE_SECONDS, baseSeconds.coerceAtLeast(0L))
            .putLong(KEY_MATCH_STARTED_AT_MILLIS, startedAtMillis)
            .putLong(KEY_MATCH_MAX_DURATION_SECONDS, maxDurationSeconds ?: -1L)
            .putLong(KEY_MATCH_END_TIME_MILLIS, endTimeMillis)
            .putBoolean(KEY_MATCH_IS_OVERTIME, isOvertime)
            .putString(KEY_MATCH_TITLE, matchTitle)
            .putBoolean(KEY_MATCH_EXPIRED_PENDING, false)
            .commit()
    }

    fun saveMatchTimerPaused(context: Context, currentSeconds: Long) {
        prefs(context).edit()
            .putBoolean(KEY_MATCH_RUNNING, false)
            .putLong(KEY_MATCH_BASE_SECONDS, currentSeconds.coerceAtLeast(0L))
            .putLong(KEY_MATCH_STARTED_AT_MILLIS, 0L)
            .putLong(KEY_MATCH_END_TIME_MILLIS, 0L)
            .commit()
    }

    fun markMatchExpired(context: Context) {
        val p = prefs(context)
        val maxSecs = p.getLong(KEY_MATCH_MAX_DURATION_SECONDS, -1L)
        val base = if (maxSecs > 0L) maxSecs else p.getLong(KEY_MATCH_BASE_SECONDS, 0L)
        p.edit()
            .putBoolean(KEY_MATCH_RUNNING, false)
            .putLong(KEY_MATCH_BASE_SECONDS, base)
            .putLong(KEY_MATCH_STARTED_AT_MILLIS, 0L)
            .putLong(KEY_MATCH_END_TIME_MILLIS, 0L)
            .putBoolean(KEY_MATCH_EXPIRED_PENDING, true)
            .commit()
    }

    fun clearMatchTimer(context: Context) {
        prefs(context).edit()
            .putBoolean(KEY_MATCH_RUNNING, false)
            .putLong(KEY_MATCH_BASE_SECONDS, 0L)
            .putLong(KEY_MATCH_STARTED_AT_MILLIS, 0L)
            .putLong(KEY_MATCH_MAX_DURATION_SECONDS, -1L)
            .putLong(KEY_MATCH_END_TIME_MILLIS, 0L)
            .putBoolean(KEY_MATCH_IS_OVERTIME, false)
            .putString(KEY_MATCH_TITLE, "")
            .putBoolean(KEY_MATCH_EXPIRED_PENDING, false)
            .commit()
    }

    fun isMatchRunning(context: Context): Boolean =
        prefs(context).getBoolean(KEY_MATCH_RUNNING, false)

    fun getMatchBaseSeconds(context: Context): Long =
        prefs(context).getLong(KEY_MATCH_BASE_SECONDS, 0L)

    fun getMatchStartedAtMillis(context: Context): Long =
        prefs(context).getLong(KEY_MATCH_STARTED_AT_MILLIS, 0L)

    fun getMatchMaxDurationSeconds(context: Context): Long? {
        val value = prefs(context).getLong(KEY_MATCH_MAX_DURATION_SECONDS, -1L)
        return if (value > 0L) value else null
    }

    fun getMatchEndTimeMillis(context: Context): Long =
        prefs(context).getLong(KEY_MATCH_END_TIME_MILLIS, 0L)

    fun isMatchOvertime(context: Context): Boolean =
        prefs(context).getBoolean(KEY_MATCH_IS_OVERTIME, false)

    fun getMatchTitle(context: Context): String =
        prefs(context).getString(KEY_MATCH_TITLE, "").orEmpty()

    fun isMatchExpiredPending(context: Context): Boolean =
        prefs(context).getBoolean(KEY_MATCH_EXPIRED_PENDING, false)

    fun setMatchExpiredPending(context: Context, pending: Boolean) {
        prefs(context).edit().putBoolean(KEY_MATCH_EXPIRED_PENDING, pending).commit()
    }

    /** Calcola i secondi reali trascorsi usando il timestamp salvato. */
    fun computeCurrentMatchDurationSeconds(context: Context, nowMillis: Long = System.currentTimeMillis()): Long {
        val base = getMatchBaseSeconds(context)
        if (!isMatchRunning(context)) return base
        val startedAt = getMatchStartedAtMillis(context)
        if (startedAt <= 0L) return base
        val deltaSeconds = ((nowMillis - startedAt) / 1000L).coerceAtLeast(0L)
        return base + deltaSeconds
    }

    // ---- Timer di gioco (TimerDialog) ----
    // Usiamo commit() per garantire persistenza sincrona immediata tra BroadcastReceiver e UI.

    fun saveGameTimerStarted(context: Context, endTimeMillis: Long) {
        prefs(context).edit()
            .putBoolean(KEY_GAME_RUNNING, true)
            .putLong(KEY_GAME_END_TIME_MILLIS, endTimeMillis)
            .putBoolean(KEY_GAME_EXPIRED_PENDING, false)
            .putBoolean(KEY_GAME_STOPPED_FROM_NOTIFICATION, false)
            .putBoolean(KEY_GAME_EXPIRED_NOTIF_POSTED, false)
            .commit()
    }

    fun markGameTimerExpired(context: Context) {
        prefs(context).edit()
            .putBoolean(KEY_GAME_RUNNING, false)
            .putLong(KEY_GAME_END_TIME_MILLIS, 0L)
            .putBoolean(KEY_GAME_EXPIRED_PENDING, true)
            .putBoolean(KEY_GAME_STOPPED_FROM_NOTIFICATION, false)
            .commit()
    }

    /**
     * Chiamata quando l'utente preme "Ferma" o elimina con swipe la notifica del timer di gioco.
     * Cancella lo stato attivo/scaduto e attiva il flag che informa la UI al prossimo ON_RESUME.
     */
    fun markGameTimerStoppedFromNotification(context: Context) {
        prefs(context).edit()
            .putBoolean(KEY_GAME_RUNNING, false)
            .putLong(KEY_GAME_END_TIME_MILLIS, 0L)
            .putBoolean(KEY_GAME_EXPIRED_PENDING, false)
            .putBoolean(KEY_GAME_STOPPED_FROM_NOTIFICATION, true)
            .putBoolean(KEY_GAME_EXPIRED_NOTIF_POSTED, false)
            .commit()
    }

    fun clearGameTimer(context: Context) {
        prefs(context).edit()
            .putBoolean(KEY_GAME_RUNNING, false)
            .putLong(KEY_GAME_END_TIME_MILLIS, 0L)
            .putBoolean(KEY_GAME_EXPIRED_PENDING, false)
            .putBoolean(KEY_GAME_STOPPED_FROM_NOTIFICATION, false)
            .putBoolean(KEY_GAME_EXPIRED_NOTIF_POSTED, false)
            .commit()
    }

    fun setGameExpiredNotifPosted(context: Context, posted: Boolean) {
        prefs(context).edit().putBoolean(KEY_GAME_EXPIRED_NOTIF_POSTED, posted).commit()
    }

    fun wasGameExpiredNotifPosted(context: Context): Boolean =
        prefs(context).getBoolean(KEY_GAME_EXPIRED_NOTIF_POSTED, false)

    fun isGameTimerRunning(context: Context): Boolean =
        prefs(context).getBoolean(KEY_GAME_RUNNING, false)

    fun getGameTimerEndTimeMillis(context: Context): Long =
        prefs(context).getLong(KEY_GAME_END_TIME_MILLIS, 0L)

    fun isGameTimerExpiredPending(context: Context): Boolean =
        prefs(context).getBoolean(KEY_GAME_EXPIRED_PENDING, false)

    fun setGameTimerExpiredPending(context: Context, pending: Boolean) {
        prefs(context).edit().putBoolean(KEY_GAME_EXPIRED_PENDING, pending).commit()
    }

    /**
     * Legge e azzera in un solo passaggio il flag di arresto da notifica.
     * Ritorna true una sola volta per evitare reset ripetuti al successivo ON_RESUME.
     */
    fun consumeGameTimerStoppedFromNotification(context: Context): Boolean {
        val p = prefs(context)
        val wasStopped = p.getBoolean(KEY_GAME_STOPPED_FROM_NOTIFICATION, false)
        if (wasStopped) {
            p.edit().putBoolean(KEY_GAME_STOPPED_FROM_NOTIFICATION, false).commit()
        }
        return wasStopped
    }
}