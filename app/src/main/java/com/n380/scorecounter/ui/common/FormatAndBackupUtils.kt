package com.n380.scorecounter.ui.common

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.n380.scorecounter.R
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ====================================================================
// FUNZIONE DI SUPPORTO: Formatta i secondi per la visualizzazione UI
// ====================================================================
// 🧠 LOGICA FORMATTAZIONE DURATA PARTITA:
// - Applica abs(totalSeconds) prima della divisione e antepone "-" solo se totalSeconds < 0,
//   evitando output anomali (-1:-05 o -00:00) e gestendo fluidamente il countdown in Overtime.
// - Sotto 1 ora (absSeconds < 3600): Mantiene il formato "MM:SS" (o "-MM:SS") con padding.
// - Da 1 ora in poi (absSeconds >= 3600): Converte la durata nel formato ore e minuti (es. "1h 58m" o "-1h 58m").
// Nota: 'totalSeconds' (o durationSeconds) nel ViewModel, nei modelli e nel database
// resta SEMPRE salvato rigorosamente in SECONDI per non alterare calcoli o salvataggi.
fun formatTime(totalSeconds: Long): String {
    val sign = if (totalSeconds < 0) "-" else ""
    val absSecs = kotlin.math.abs(totalSeconds)
    return if (absSecs >= 3600) {
        val hours = absSecs / 3600
        val minutes = (absSecs % 3600) / 60
        "${sign}${hours}h ${minutes.toString().padStart(2, '0')}m"
    } else {
        val m = absSecs / 60
        val s = absSecs % 60
        "${sign}${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
    }
}

// 🧠 LEZIONE TEORICA I18N: Formattazione Universale
// Non "forziamo" più la lingua italiana fissa (Locale.ITALIAN). Usiamo `Locale.getDefault()`.
// Il telefono capirà da solo se l'utente è americano, e stamperà la data come piace a lui!
// FUNZIONE DI SUPPORTO: Formatta i millisecondi in una Data (Es. 8 Nov 2026)
fun formatDate(timestamp: Long): String {
    if (timestamp == 0L) return ""
    val sdf = SimpleDateFormat("d MMM yyyy", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

/**
 * Condivide il file di backup JSON tramite Intent nativo di Android (FileProvider).
 * 🧠 SPIEGAZIONE DIDATTICA:
 * 1. Salva la stringa JSON formattata in un file temporaneo `.json` nella cache dell'app.
 * 2. Genera un Content URI sicuro tramite FileProvider.
 * 3. Lancia l'Intent ACTION_SEND concedendo i permessi di lettura temporanei all'app ricevente (es. WhatsApp, Email, Drive).
 */
fun shareBackupJsonFile(context: Context, jsonString: String, fileName: String) {
    try {
        val cachePath = File(context.cacheDir, "backups")
        cachePath.mkdirs()
        val file = File(cachePath, fileName)
        FileOutputStream(file).use { out ->
            out.write(jsonString.toByteArray(Charsets.UTF_8))
        }

        val contentUri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, contentUri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(shareIntent, context.getString(R.string.share_intent_chooser))
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    } catch (e: Exception) {
        e.printStackTrace()
        Toast.makeText(context, context.getString(R.string.msg_backup_errore), Toast.LENGTH_SHORT).show()
    }
}