package com.n380.scorecounter.ui.common

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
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
import com.n380.scorecounter.ui.theme.ScoreCounterTheme
import com.n380.scorecounter.ui.theme.Typography
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// ====================================================================
// MOTORE DI GENERAZIONE TESTO CONDIVISIONE (WHATSAPP / TELEGRAM / TXT)
// ====================================================================
/**
- 🧠 LEZIONE TEORICA I18N: Dependency Injection e Funzioni di Business
- Questa NON è una funzione @Composable, quindi non possiamo usare stringResource() qui dentro.
- Riceve il `Context` di Android per leggere le stringhe localizzate da `strings.xml`
- e formatta il riepilogo della partita in stile compatto e moderno (Proposta A),
- evitando righe spezzate su WhatsApp/Telegram e restando leggibile anche in `.txt`.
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
                val prefix = if (isLowestScoreWins) "-" else "+"
                appendLine("🎯 *${context.getString(R.string.premio_cecchino)}:* $name ($prefix$value $pointsSuffix)")
            }

            inarrestabileData?.let { (name, value) ->
                appendLine("🔥 *${context.getString(R.string.premio_inarrestabile)}:* $name ($value combo)")
            }

            gamberoData?.let { (name, value) ->
                val prefix = if (isLowestScoreWins) "+" else "-"
                appendLine("🦞 *${context.getString(R.string.premio_gambero)}:* $name ($prefix$value $pointsSuffix)")
            }

            feniceData?.let { (name, value) ->
                val prefix = if (isLowestScoreWins) "-" else "+"
                appendLine("🦅 *${context.getString(R.string.premio_fenice)}:* $name ($prefix$value $pointsSuffix)")
            }

            dittatoreData?.let { (name, value) ->
                appendLine("👑 *${context.getString(R.string.premio_dittatore)}:* $name (${context.resources.getQuantityString(R.plurals.plural_turni, value, value)})")
            }

            predatoreData?.let { (name, value) ->
                appendLine("🐺 *${context.getString(R.string.premio_predatore)}:* $name (${context.resources.getQuantityString(R.plurals.plural_sorpassi, value, value)})")
            }

            testaATestaData?.let { (p1Name, p2Name) ->
                appendLine("🤝 *${context.getString(R.string.premio_testa_a_testa)}:* $p1Name & $p2Name")
            }

            lumacaData?.let { (name, value) ->
                val variationsText = context.resources.getQuantityString(R.plurals.plural_variazioni, value, value)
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
// CARD GRAFICA PER L'ESPORTAZIONE DEL GRAFICO (TITOLO + SCORECHART + LEGENDA)
// ====================================================================
/**
- Composable dedicato al rendering offscreen dell'immagine condivisa:
- sincronizza automaticamente la palette Material 3 attiva nell'app (Chiaro/Scuro + Material You),
- mostra il titolo della sfida, il grafico `ScoreChart` e una griglia compatta a 2 colonne con
- i partecipanti (colore linea, posizione, nome e punteggio) in stile coerente con le card dell'app.
 */
@Composable
fun MatchShareChartCard(
    title: String,
    players: List<PlayerRecord>,
    durationSeconds: Long = 0L,
    timestamp: Long = 0L,
    isLowestScoreWins: Boolean = false,
    colorScheme: ColorScheme? = null,
    modifier: Modifier = Modifier
) {
    val content: @Composable () -> Unit = {
        val sortedPlayers = if (isLowestScoreWins) {
            players.sortedBy { it.score }
        } else {
            players.sortedByDescending { it.score }
        }
        val rankedPlayers = calculateRankings(sortedPlayers) { it.score }

        Box(
            modifier = modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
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
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                            )
                        ) {
                            Text(
                                text = stringResource(R.string.titolo_andamento_punteggi),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                style = MaterialTheme.typography.labelSmall,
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
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }

                    // Titolo della sfida in grande evidenza
                    Text(
                        text = title,
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Contenitore del grafico (showLegend = false perché usiamo la griglia dedicata sotto)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                    ) {
                        ScoreChart(
                            players = players,
                            showExpandButton = false,
                            showLegend = false,
                            durationSeconds = durationSeconds,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .padding(horizontal = 20.dp, vertical = 14.dp)
                        )
                    }

                    // Griglia compatta a 2 colonne con i partecipanti (colore linea, posizione, nome, punteggio)
                    if (rankedPlayers.isNotEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rankedPlayers.chunked(2).forEach { rowItems ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowItems.forEach { (player, position) ->
                                        ShareParticipantLegendCard(
                                            player = player,
                                            position = position,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                    }
                                    if (rowItems.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    // Watermark discreto in basso a destra
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    if (colorScheme != null) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    } else {
        ScoreCounterTheme(content = content)
    }
}

/**
- Card compatta partecipante per la legenda dell'immagine condivisa:
- richiama l'estetica di `PlayerResultCard` (barra laterale colorata + sfondo tenue)
- e della legenda di `ScoreChart` (swatch colore della linea), con badge podio
- Oro / Argento / Bronzo e supporto fino a 2 righe per i nomi più lunghi.
 */
@Composable
private fun ShareParticipantLegendCard(
    player: PlayerRecord,
    position: Int,
    modifier: Modifier = Modifier
) {
    val playerColor = Color(player.color)
    val isWinner = position == 1
    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    // Gerarchia cromatica pulita per podio (Oro, Argento, Bronzo) e badge neutro per 4°+
    val (badgeBg, badgeBorder, badgeTextColor) = when (position) {
        1 -> Triple(
            Color(0xFFFFB300).copy(alpha = if (isDarkSurface) 0.22f else 0.18f),
            Color(0xFFFFB300).copy(alpha = if (isDarkSurface) 0.55f else 0.65f),
            if (isDarkSurface) Color(0xFFFFD54F) else Color(0xFF9A6700)
        )
        2 -> Triple(
            Color(0xFF94A3B8).copy(alpha = if (isDarkSurface) 0.22f else 0.18f),
            Color(0xFF94A3B8).copy(alpha = if (isDarkSurface) 0.50f else 0.55f),
            if (isDarkSurface) Color(0xFFE2E8F0) else Color(0xFF334155)
        )
        3 -> Triple(
            Color(0xFFCD7F32).copy(alpha = if (isDarkSurface) 0.22f else 0.16f),
            Color(0xFFCD7F32).copy(alpha = if (isDarkSurface) 0.50f else 0.55f),
            if (isDarkSurface) Color(0xFFFDBA74) else Color(0xFF9A3412)
        )
        else -> Triple(
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
            MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    val trophyTint = if (isDarkSurface) Color(0xFFFFCA28) else Color(0xFFD97706)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isWinner) 1.5.dp else 1.dp,
            color = playerColor.copy(alpha = if (isWinner) 0.70f else 0.35f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(playerColor.copy(alpha = if (isWinner) 0.15f else 0.08f))
                .drawBehind {
                    drawRect(
                        color = playerColor,
                        size = Size(width = 6.dp.toPx(), height = size.height)
                    )
                }
                .padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = badgeBg,
                    border = BorderStroke(1.dp, badgeBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (isWinner) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = trophyTint,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Text(
                            text = "$position°",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = badgeTextColor,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.label_punti, player.score),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(playerColor)
                )
                AutoResizedText(
                    text = player.name,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        lineHeight = 17.sp
                    ),
                    fontWeight = if (isWinner) FontWeight.ExtraBold else FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    modifier = Modifier.weight(1f)
                )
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
- Renderizza offscreen `MatchShareChartCard` (Titolo sfida + Grafico ottimizzato + Legenda)
- producendo una `Bitmap` nitida senza tagli sugli assi né limiti di altezza schermo,
- indipendente dalle dimensioni dello schermo del dispositivo.
 */
suspend fun captureMatchChartBitmap(
    context: Context,
    title: String,
    players: List<PlayerRecord>,
    durationSeconds: Long = 0L,
    timestamp: Long = 0L,
    isLowestScoreWins: Boolean = false,
    colorScheme: ColorScheme? = null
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
                timestamp = timestamp,
                isLowestScoreWins = isLowestScoreWins,
                colorScheme = colorScheme
            )
        }
    }

    decorView.addView(
        composeView,
        FrameLayout.LayoutParams(targetWidthPx, ViewGroup.LayoutParams.WRAP_CONTENT)
    )

    return try {
        val widthSpec = View.MeasureSpec.makeMeasureSpec(targetWidthPx, View.MeasureSpec.EXACTLY)
        val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)

        // Attende il primo frame Compose e misura senza vincoli di altezza dello schermo
        withFrameNanos { }
        composeView.measure(widthSpec, heightSpec)
        composeView.layout(0, 0, composeView.measuredWidth, composeView.measuredHeight)

        // Secondo frame per completare eventuali sub-layout (es. grafico) e riallineare l'altezza finale
        withFrameNanos { }
        composeView.measure(widthSpec, heightSpec)
        composeView.layout(0, 0, composeView.measuredWidth, composeView.measuredHeight)

        if (composeView.measuredWidth > 0 && composeView.measuredHeight > 0) {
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
- Punto di ingresso unico per condividere una partita salvata (`MatchRecord`):
- genera automaticamente l'immagine con Titolo + Grafico ottimizzato (se disponibile)
- e la allega al report testuale tramite il selettore di sistema Android.
 */
suspend fun shareMatchReport(
    context: Context,
    record: MatchRecord,
    shareText: String,
    colorScheme: ColorScheme? = null
) {
    shareMatchReport(
        context = context,
        title = record.title,
        players = record.allPlayers,
        durationSeconds = record.durationSeconds,
        timestamp = record.timestamp,
        shareText = shareText,
        isLowestScoreWins = record.isLowestScoreWins,
        colorScheme = colorScheme
    )
}

/**
- Overload diretto per schermate che dispongono dei singoli campi della partita
- (es. `ResultsScreen` a fine partita).
 */
suspend fun shareMatchReport(
    context: Context,
    title: String,
    players: List<PlayerRecord>,
    durationSeconds: Long = 0L,
    timestamp: Long = 0L,
    shareText: String,
    isLowestScoreWins: Boolean = false,
    colorScheme: ColorScheme? = null
) {
    // 🧠 DISPATCHER SWITCHING:
    // 1. Il rendering e cattura della ComposeView deve essere eseguito sul Main/UI Thread
    val bitmap = withContext(Dispatchers.Main) {
        captureMatchChartBitmap(
            context = context,
            title = title,
            players = players,
            durationSeconds = durationSeconds,
            timestamp = timestamp,
            isLowestScoreWins = isLowestScoreWins,
            colorScheme = colorScheme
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
- Isola l'implementazione specifica di Android (Context e Intent).
- Mantenere la logica di UI separata dalla logica di Sistema Operativo
- è un pilastro della Clean Architecture.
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
- Esegue la condivisione combinata di Testo + Immagine (Bitmap).
- 1. Salva il Bitmap nella cache temporanea.
- 2. Ottiene un Uri sicuro tramite FileProvider.
- 3. Lancia l'Intent ACTION_SEND.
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