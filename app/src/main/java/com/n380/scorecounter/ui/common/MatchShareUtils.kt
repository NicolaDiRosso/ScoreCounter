package com.n380.scorecounter.ui.common

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.view.drawToBitmap
import com.n380.scorecounter.R
import com.n380.scorecounter.model.MatchRecord
import com.n380.scorecounter.model.PlayerRecord
import com.n380.scorecounter.model.calculateRankings
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// ====================================================================
// PALETTE DEDICATA ALLA CARD GRAFICA CONDIVISA (ALTO CONTRASTO)
// ====================================================================
private val ShareCardDarkColorScheme = darkColorScheme(
    primary = Color(0xFF93C5FD),
    onPrimary = Color(0xFF0F172A),
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFFA5B4FC),
    surface = Color(0xFF131C31),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF475569)
)

// ====================================================================
// MOTORE DI GENERAZIONE TESTO CONDIVISIONE (WHATSAPP / TELEGRAM / TXT)
// ====================================================================
/**
 * 🧠 LEZIONE TEORICA I18N: Dependency Injection e Funzioni di Business
 * Questa NON è una funzione @Composable, quindi non possiamo usare stringResource() qui dentro.
 * Riceve il `Context` di Android per leggere le stringhe localizzate da `strings.xml`
 * e formatta il riepilogo della partita in stile compatto e moderno (Proposta A),
 * evitando righe spezzate su WhatsApp/Telegram e restando leggibile anche in `.txt`.
 */
fun buildMatchShareText(
    context: Context,
    title: String,
    durationSeconds: Long,
    timestamp: Long,
    rankedPlayersData: List<Pair<String, Int>>,
    cecchinoData: Pair<String, Int>?,
    inarrestabileData: Pair<String, Int>?,
    gamberoData: Pair<String, Int>?,
    feniceData: Pair<String, Int>?,
    dittatoreData: Pair<String, Int>?,
    predatoreData: Pair<String, Int>?,
    testaATestaData: Pair<String, String>?,
    lumacaData: Pair<String, Int>?,
    dieselData: Pair<String, Int>?,
    isLowestScoreWins: Boolean = false,
    note: String? = null
): String {
    return buildString {
        // 1. Intestazione sfida compatta (titolo diretto senza prefissi ridondanti)
        appendLine("🏆 *${title.trim()}*")

        if (isLowestScoreWins) {
            appendLine("🎯 _${context.getString(R.string.label_criterio_basso)}_")
        }

        // Metadati durata e data su una singola riga compatta (zero a capo accidentali)
        val metaParts = buildList {
            if (durationSeconds > 0) {
                add("⏱️ ${formatTime(durationSeconds)}")
            }
            if (timestamp > 0L) {
                add("📅 ${formatDate(timestamp)}")
            }
        }
        if (metaParts.isNotEmpty()) {
            appendLine(metaParts.joinToString("  •  "))
        }

        appendLine()

        // 2. Classifica con gestione Ex-Aequo (standard competition ranking: 1, 1, 3...)
        // Podio in grassetto con medaglie, posizioni successive pulite e ordinate
        val pointsSuffix = context.getString(R.string.share_points_suffix)
        val rankedWithPositions = calculateRankings(rankedPlayersData) { it.second }
        rankedWithPositions.forEach { (playerPair, rank) ->
            val (name, score) = playerPair
            val row = when (rank) {
                1 -> "🥇 *$name* — $score $pointsSuffix"
                2 -> "🥈 *$name* — $score $pointsSuffix"
                3 -> "🥉 *$name* — $score $pointsSuffix"
                else -> "$rank° $name — $score $pointsSuffix"
            }
            appendLine(row)
        }

        // 3. Tutti i 9 premi speciali in formato compatto su singola riga
        val hasAnyAward = cecchinoData != null || inarrestabileData != null || gamberoData != null ||
                feniceData != null || dittatoreData != null || predatoreData != null ||
                testaATestaData != null || lumacaData != null || dieselData != null

        if (hasAnyAward) {
            // Normalizza l'etichetta localizzata evitando tutto-maiuscolo e due punti ridondanti
            val cleanAwardsHeader = context.getString(R.string.share_awards_title)
                .trimEnd(':')
                .lowercase()
                .replaceFirstChar { it.titlecase() }

            appendLine()
            appendLine("*$cleanAwardsHeader*")

            cecchinoData?.let { (name, value) ->
                appendLine("🎯 *${context.getString(R.string.premio_cecchino)}:* $name (+$value $pointsSuffix)")
            }

            inarrestabileData?.let { (name, value) ->
                appendLine("🔥 *${context.getString(R.string.premio_inarrestabile)}:* $name ($value combo)")
            }

            gamberoData?.let { (name, value) ->
                appendLine("🦞 *${context.getString(R.string.premio_gambero)}:* $name (-$value $pointsSuffix)")
            }

            feniceData?.let { (name, value) ->
                appendLine("🦅 *${context.getString(R.string.premio_fenice)}:* $name (+$value $pointsSuffix)")
            }

            dittatoreData?.let { (name, value) ->
                appendLine("👑 *${context.getString(R.string.premio_dittatore)}:* $name (${context.getString(R.string.label_turni, value)})")
            }

            predatoreData?.let { (name, value) ->
                appendLine("🐺 *${context.getString(R.string.premio_predatore)}:* $name (${context.getString(R.string.label_sorpassi, value)})")
            }

            testaATestaData?.let { (p1Name, p2Name) ->
                appendLine("🤝 *${context.getString(R.string.premio_testa_a_testa)}:* $p1Name & $p2Name")
            }

            lumacaData?.let { (name, value) ->
                val variationsText = if (value == 1) {
                    context.getString(R.string.label_una_variazione)
                } else {
                    context.getString(R.string.label_variazioni, value)
                }
                appendLine("🐌 *${context.getString(R.string.premio_lumaca)}:* $name ($variationsText)")
            }

            dieselData?.let { (name, value) ->
                appendLine("🚂 *${context.getString(R.string.premio_diesel)}:* $name ($value%)")
            }
        }

        // 4. Nota della partita (se presente)
        if (!note.isNullOrBlank()) {
            appendLine()
            appendLine("📝 _${note.trim()}_")
        }

        // 5. Firma sobria e pulita su singola riga
        val cleanFooter = context.getString(R.string.share_footer_generated)
            .replace("🎮", "")
            .trim()
        appendLine()
        append("_${cleanFooter}_")
    }
}

// ====================================================================
// CARD GRAFICA PER L'ESPORTAZIONE DEL GRAFICO (TITOLO + SCORECHART)
// ====================================================================
/**
 * Composable dedicato al rendering offscreen dell'immagine condivisa:
 * mostra il titolo della sfida in alto e il solo grafico `ScoreChart`
 * (senza la barra dei partecipanti, già elencati nella classifica testuale)
 * con margini laterali ampi affinché gli assi ("Inizio", "Metà", "Fine")
 * siano nitidi e mai tagliati sui bordi.
 */
@Composable
fun MatchShareChartCard(
    title: String,
    players: List<PlayerRecord>,
    durationSeconds: Long = 0L,
    timestamp: Long = 0L,
    modifier: Modifier = Modifier
) {
    MaterialTheme(colorScheme = ShareCardDarkColorScheme) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0B1120),
                            Color(0xFF111C35)
                        )
                    )
                )
                .padding(18.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF16223B),
                border = BorderStroke(1.dp, Color(0xFF334155))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Riga superiore: badge sezione + durata/data compatte
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF93C5FD).copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color(0xFF93C5FD).copy(alpha = 0.28f))
                        ) {
                            Text(
                                text = stringResource(R.string.titolo_andamento_punteggi),
                                color = Color(0xFF93C5FD),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }

                        val subMeta = buildList {
                            if (durationSeconds > 0) add(formatTime(durationSeconds))
                            if (timestamp > 0L) add(formatDate(timestamp))
                        }.joinToString(" • ")

                        if (subMeta.isNotEmpty()) {
                            Text(
                                text = subMeta,
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }

                    // Titolo della sfida in grande evidenza
                    Text(
                        text = title,
                        color = Color(0xFFF8FAFC),
                        fontSize = 21.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Contenitore del solo grafico (showLegend = false) con padding laterale extra per proteggere "Fine"
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF0F172A),
                        border = BorderStroke(1.dp, Color(0xFF1E293B))
                    ) {
                        ScoreChart(
                            players = players,
                            showExpandButton = false,
                            showLegend = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .padding(horizontal = 20.dp, vertical = 14.dp)
                        )
                    }

                    // Watermark discreto in basso a destra
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            color = Color(0xFF64748B),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

// ====================================================================
// RENDERING OFFSCREEN E LANCIO CONDIVISIONE COMPLETA
// ====================================================================
private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Renderizza offscreen `MatchShareChartCard` (Titolo sfida + Grafico ottimizzato)
 * producendo una `Bitmap` nitida senza tagli sugli assi, indipendente dalle dimensioni
 * della card sullo schermo.
 */
suspend fun captureMatchChartBitmap(
    context: Context,
    title: String,
    players: List<PlayerRecord>,
    durationSeconds: Long = 0L,
    timestamp: Long = 0L
): Bitmap? {
    val hasValidChart = players.any { (it.scoreHistory ?: emptyList()).size > 1 }
    if (!hasValidChart) return null

    val activity = context.findActivity() ?: return null
    val decorView = activity.window?.decorView as? ViewGroup ?: return null

    val density = context.resources.displayMetrics.density
    val targetWidthPx = (420f * density).toInt().coerceAtLeast(720)

    val composeView = ComposeView(activity).apply {
        alpha = 0f
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
        setContent {
            MatchShareChartCard(
                title = title,
                players = players,
                durationSeconds = durationSeconds,
                timestamp = timestamp
            )
        }
    }

    decorView.addView(
        composeView,
        FrameLayout.LayoutParams(targetWidthPx, ViewGroup.LayoutParams.WRAP_CONTENT)
    )

    return try {
        // Attende due frame Compose per completare composizione, misura e sub-layout del grafico
        withFrameNanos { }
        withFrameNanos { }

        if (composeView.width > 0 && composeView.height > 0) {
            composeView.drawToBitmap()
        } else {
            null
        }
    } catch (_: Exception) {
        null
    } finally {
        decorView.removeView(composeView)
    }
}

/**
 * Punto di ingresso unico per condividere una partita salvata (`MatchRecord`):
 * genera automaticamente l'immagine con Titolo + Grafico ottimizzato (se disponibile)
 * e la allega al report testuale tramite il selettore di sistema Android.
 */
suspend fun shareMatchReport(
    context: Context,
    record: MatchRecord,
    shareText: String
) {
    shareMatchReport(
        context = context,
        title = record.title,
        players = record.allPlayers,
        durationSeconds = record.durationSeconds,
        timestamp = record.timestamp,
        shareText = shareText
    )
}

/**
 * Overload diretto per schermate che dispongono dei singoli campi della partita
 * (es. `ResultsScreen` a fine partita).
 */
suspend fun shareMatchReport(
    context: Context,
    title: String,
    players: List<PlayerRecord>,
    durationSeconds: Long = 0L,
    timestamp: Long = 0L,
    shareText: String
) {
    // 🧠 DISPATCHER SWITCHING:
    // 1. Il rendering e cattura della ComposeView deve essere eseguito sul Main/UI Thread
    val bitmap = withContext(Dispatchers.Main) {
        captureMatchChartBitmap(
            context = context,
            title = title,
            players = players,
            durationSeconds = durationSeconds,
            timestamp = timestamp
        )
    }

    // 2. La scrittura dell'immagine su disco (I/O) viene eseguita sul Worker/IO Thread
    withContext(Dispatchers.IO) {
        if (bitmap != null) {
            launchShareIntentWithImage(context, shareText, bitmap)
        } else {
            launchShareIntent(context, shareText)
        }
    }
}

// ====================================================================
// GESTORE INTENT DI SISTEMA (OS COMMUNICATION)
// ====================================================================
/**
 * Isola l'implementazione specifica di Android (Context e Intent).
 * Mantenere la logica di UI separata dalla logica di Sistema Operativo
 * è un pilastro della Clean Architecture.
 */
fun launchShareIntent(context: Context, shareText: String) {
    val sendIntent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TEXT, shareText)
        type = "text/plain"
    }
    // 🌍 I18N: Usa context.getString invece di un testo fisso come "Condividi Classifica"
    val shareIntent = Intent.createChooser(sendIntent, context.getString(R.string.share_intent_chooser))
    context.startActivity(shareIntent)
}

/**
 * Esegue la condivisione combinata di Testo + Immagine (Bitmap).
 * 1. Salva il Bitmap nella cache temporanea.
 * 2. Ottiene un Uri sicuro tramite FileProvider.
 * 3. Lancia l'Intent ACTION_SEND.
 */
fun launchShareIntentWithImage(context: Context, shareText: String, bitmap: Bitmap) {
    try {
        // A. PREPARAZIONE CARTELLA CACHE
        // Creiamo una sottocartella "images" nella cache dell'app
        val cachePath = File(context.cacheDir, "images")
        cachePath.mkdirs() // Crea la cartella se non esiste

        // B. SALVATAGGIO FISICO DEL FILE
        // Usiamo un nome fisso "chart_share.png" che verrà sovrascritto ad ogni invio per non occupare spazio
        val file = File(cachePath, "chart_share.png")
        FileOutputStream(file).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }

        // C. GENERAZIONE URI SICURO (L'AUTORIZZAZIONE)
        // Utilizziamo l'authority definita nel Manifest (com.n380.scorecounter.fileprovider)
        val contentUri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        // D. CREAZIONE E LANCIO INTENT
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_TEXT, shareText) // Il testo del report
            putExtra(Intent.EXTRA_STREAM, contentUri) // L'immagine del grafico
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) // Permette all'app ricevente di leggere l'Uri
        }

        // Lancio del selettore di sistema
        val chooser = Intent.createChooser(shareIntent, context.getString(R.string.share_intent_chooser))
        context.startActivity(chooser)
    } catch (e: Exception) {
        e.printStackTrace()
        // Fallback: se il salvataggio immagine fallisce, invia almeno il testo
        launchShareIntent(context, shareText)
    }
}