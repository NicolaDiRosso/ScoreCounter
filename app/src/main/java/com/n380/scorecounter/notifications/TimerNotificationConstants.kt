package com.n380.scorecounter.notifications

// ====================================================================
// COSTANTI CENTRALIZZATE PER NOTIFICHE E ALLARMI TIMER
// ====================================================================
object TimerNotificationConstants {
    // ID dei canali di notifica (Android 8+)
    const val CHANNEL_ONGOING_ID = "scorecounter_timer_ongoing"
    const val CHANNEL_EXPIRED_ID = "scorecounter_timer_expired"

    // ID distinti per evitare che l'aggiornamento di una notifica silenziosa
    // sopprima il suono dell'allarme su Android 16
    const val NOTIFICATION_ID_MATCH_ONGOING = 1001
    const val NOTIFICATION_ID_GAME_ONGOING = 1002
    const val NOTIFICATION_ID_MATCH_EXPIRED = 2001
    const val NOTIFICATION_ID_GAME_EXPIRED = 2002

    // Request code distinti per PendingIntent (allarmi, apertura app e stop).
    // Ogni PendingIntent deve avere un proprio requestCode univoco per evitare
    // che Android sovrascriva l'Intent della partita globale con quello del timer di gioco.
    const val REQ_ALARM_MATCH = 3001
    const val REQ_ALARM_GAME = 3002
    const val REQ_OPEN_MATCH = 4001
    const val REQ_OPEN_GAME_TIMER = 4002
    const val REQ_STOP_MATCH = 5001
    const val REQ_STOP_GAME = 5002
    const val REQ_END_MATCH = 5003
    const val REQ_ADD_ONE_MIN_MATCH = 5004

    // Azioni degli Intent
    const val ACTION_OPEN_ACTIVE_MATCH = "com.n380.scorecounter.ACTION_OPEN_ACTIVE_MATCH"
    // Azione dedicata per riaprire direttamente CounterScreen + TimerDialog
    const val ACTION_OPEN_GAME_TIMER = "com.n380.scorecounter.ACTION_OPEN_GAME_TIMER"
    const val ACTION_MATCH_TIMER_EXPIRED = "com.n380.scorecounter.ACTION_MATCH_TIMER_EXPIRED"
    const val ACTION_GAME_TIMER_EXPIRED = "com.n380.scorecounter.ACTION_GAME_TIMER_EXPIRED"
    const val ACTION_DISMISS_EXPIRED_NOTIFICATION = "com.n380.scorecounter.ACTION_DISMISS_EXPIRED_NOTIFICATION"
    // Azioni rapide dalla notifica di scadenza del timer globale partita
    const val ACTION_END_MATCH_FROM_NOTIFICATION = "com.n380.scorecounter.ACTION_END_MATCH_FROM_NOTIFICATION"
    const val ACTION_MATCH_ADD_ONE_MIN = "com.n380.scorecounter.ACTION_MATCH_ADD_ONE_MIN"

    // Extra passati negli Intent
    const val EXTRA_EXPECTED_END_MILLIS = "extra_expected_end_millis"
    const val EXTRA_MATCH_TITLE = "extra_match_title"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

    // Tonalità rossa di errore ad alto contrasto (leggibile su temi chiari e scuri)
    const val EXPIRED_ALERT_COLOR = 0xFFD32F2F.toInt()
}