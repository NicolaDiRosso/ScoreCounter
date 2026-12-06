package com.n380.scorecounter.ui.common

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush // Serve per la sfumatura laterale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.n380.scorecounter.R // 🌍 I18N: Import fondamentale per accedere agli ID del dizionario
import com.n380.scorecounter.model.calculateRankings
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// ====================================================================
// FUNZIONE DI SUPPORTO: Formatta i secondi per la visualizzazione UI
// ====================================================================
// 🧠 LOGICA FORMATTAZIONE DURATA PARTITA:
// - Sotto 1 ora (totalSeconds < 3600): Mantiene il formato "MM:SS" con padding a due cifre
//   così da mostrare lo scorrimento dei secondi nelle sfide brevi (es. "45:12", "09:05").
// - Da 1 ora in poi (totalSeconds >= 3600): Converte la durata nel formato compatto
//   ore e minuti "${hours}h ${minutes}m" (es. "1h 58m", "2h 00m").
// Nota: 'totalSeconds' (o durationSeconds) nel ViewModel, nei modelli e nel database
// resta SEMPRE salvato rigorosamente in SECONDI per non alterare calcoli o salvataggi.
fun formatTime(totalSeconds: Long): String {
    return if (totalSeconds >= 3600) {
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        "${hours}h ${minutes.toString().padStart(2, '0')}m"
    } else {
        val m = totalSeconds / 60
        val s = totalSeconds % 60
        "${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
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

// ====================================================================
// 🧠 COMPONENTE WRAPPER: SFUMATURA LATERALE (Faded Right Edge)
// ====================================================================
// Questo componente agisce come una "cornice magica". Applica il principio DRY (Don't Repeat Yourself).
// Qualsiasi cosa tu ci metta dentro (il parametro 'content'), riceverà automaticamente
// un elegante effetto sfumato sul bordo destro, prevenendo il problema del "Falso Fondo" nelle liste scorrevoli.
@Composable
fun FadedRightEdgeWrapper(
    modifier: Modifier = Modifier,
    fadeWidth: Dp = 40.dp, // Larghezza predefinita del velo sfumato
    fadeColor: Color = MaterialTheme.colorScheme.surface, // Il colore verso cui sfumare
    content: @Composable () -> Unit // Questo è lo "Slot API": il buco dove infileremo le nostre LazyRow
) {
    // 1. Il Box principale che tiene insieme tutto
    Box(modifier = modifier) {

        // 2. Disegniamo prima il contenuto passato da chi usa la funzione (es. la lista dei titoli)
        content()

        // 3. Disegniamo sopra al contenuto il velo sfumato
        Box(
            modifier = Modifier.matchParentSize() // Si adatta alle esatte dimensioni del contenuto
        ) {
            Spacer(
                modifier = Modifier
                    .width(fadeWidth)
                    .fillMaxHeight() // Copre tutta l'altezza del contenitore
                    .align(Alignment.CenterEnd) // Lo blocchiamo a destra
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent, // Parte trasparente che mostra gli elementi sotto
                                fadeColor // Colore solido che copre l'ultimo pezzetto
                            )
                        )
                    )
            )
        }
    }
}

/**
 * ====================================================================
 * 🧠 EFFETTO APTICO CELEBRATIVO PERSONALIZZATO ("Salita + Esplosione + Scintille")
 * ====================================================================
 * Funzione helper riutilizzabile che genera un feedback tattile articolato e realistico
 * sincronizzato con lo scoppio visivo dei coriandoli/fuochi d'artificio alla fine del match.
 *
 * PROGETTAZIONE DEL CONCETTO APTICO:
 * 1. Fase di salita (Build-up, ~150-200 ms): vibrazione dinamica in crescendo.
 * 2. Esplosione (Burst, ~100 ms): colpo pieno e deciso al picco dell'animazione.
 * 3. Scintille/Coda (Crackle, ~200 ms): micro-impulsi rapidi a intensità decrescente.
 *
 * ARCHITETTURA A DUE LIVELLI CON FALLBACK:
 * - Livello 1 — HD Haptics (API 30+ / Android 11+): `VibrationEffect.Composition`
 *   Verifica il supporto hardware per `PRIMITIVE_QUICK_RISE`, `PRIMITIVE_THUD` e `PRIMITIVE_TICK`.
 * - Livello 2 — Fallback Waveform con ampiezze modulate (API 26+): `VibrationEffect.createWaveform`
 *   Sfrutta il controllo d'ampiezza modulando i livelli da 0 a 255.
 * - Livello 3 — Fallback Base: `VibrationEffect.createOneShot` (~120 ms).
 *
 * SICUREZZA:
 * L'intero blocco è racchiuso in `try-catch` per evitare crash su dispositivi senza vibrazione.
 */
fun triggerFireworksHaptic(context: Context) {
    try {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

        if (vibrator == null || !vibrator.hasVibrator()) return

        // --------------------------------------------------------------------
        // LIVELLO 1: HD HAPTICS VIA VIBRATIONEFFECT.COMPOSITION (API 30+)
        // --------------------------------------------------------------------
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val canDoPrimitives = vibrator.areAllPrimitivesSupported(
                VibrationEffect.Composition.PRIMITIVE_QUICK_RISE,
                VibrationEffect.Composition.PRIMITIVE_THUD,
                VibrationEffect.Composition.PRIMITIVE_TICK
            )
            if (canDoPrimitives) {
                val composition = VibrationEffect.startComposition()
                    // 1. Salita (Build-up): Quick Rise al 75% di intensità (~150 ms)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.75f)
                    // 2. Esplosione (Burst): Thud al 100% di intensità (colpo secco e pieno)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 1.0f)
                    // 3. Scintille/Coda (Crackle): Micro-impulsi Tick a scala decrescente
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.35f, 20)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.20f, 30)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.10f, 40)
                    .compose()

                vibrator.vibrate(composition)
                return
            }
        }

        // --------------------------------------------------------------------
        // LIVELLO 2: FALLBACK WAVEFORM CON CONTROLLO D'AMPIEZZA (API 26+)
        // --------------------------------------------------------------------
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (vibrator.hasAmplitudeControl()) {
                // Sequenza temporale (ms): Inizio (0), Salita (180ms), Picco (100ms), Pausa (30ms), Scintilla 1 (50ms), Pausa (30ms), Scintilla 2 (40ms), Coda (50ms)
                val timings = longArrayOf(0, 180, 100, 30, 50, 30, 40, 50)
                // Modulazione ampiezza (0-255): 0 -> 120 (crescendo) -> 255 (esplosione) -> 0 -> 90 -> 0 -> 50 -> 0
                val amplitudes = intArrayOf(0, 120, 255, 0, 90, 0, 50, 0)

                val waveform = VibrationEffect.createWaveform(timings, amplitudes, -1)
                vibrator.vibrate(waveform)
            } else {
                // Impulso singolo secco per dispositivi privi di modulazione d'ampiezza
                val oneShot = VibrationEffect.createOneShot(120, VibrationEffect.DEFAULT_AMPLITUDE)
                vibrator.vibrate(oneShot)
            }
        } else {
            // Fallback per versioni Android antecedenti ad API 26
            @Suppress("DEPRECATION")
            vibrator.vibrate(120)
        }
    } catch (e: Exception) {
        // Silenziamo ogni eccezione per prevenire crash su emulatori o hardware privi di vibrazione
    }
}

// ====================================================================
// IL MOTORE GRAFICO DEI CORIANDOLI
// ====================================================================
@Composable
fun ConfettiExplosion(colors: List<Color>, onAnimationFinished: () -> Unit) {
    // Animatable: Il "timer/percentuale" dell'animazione. Parte da 0.0f (0%) e arriverà a 1.0f (100%).
    val animationProgress = remember { Animatable(0f) }

    // LaunchedEffect fa partire il codice interno asincrono solo UNA VOLTA appena la funzione appare sullo schermo del telefono.
    LaunchedEffect(Unit) {
        animationProgress.animateTo(
            targetValue = 1f, // L'obiettivo è arrivare a 1
            // tween: Stabilisce che ci vorranno esattamente 1200 millisecondi (1.2 secondi) di orologio reale.
            // FastOutSlowInEasing fa sì che l'animazione parta "col botto" scattante in modo realistico e poi rallenti dolcemente cadendo.
            animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing)
        )
        // Quando la funzione animateTo ha finito di viaggiare verso l'1 (l'animazione è morta), diciamo all'app madre che abbiamo terminato!
        onAnimationFinished()
    }

    // Generazione della FISICA VETTORIALE dei coriandoli.
    // Il "remember" ci garantisce che generiamo i 60 pallini casuali solo una singola volta all'inizio della scena,
    // e non 60 volte al secondo per ogni frame video (cosa che distruggerebbe il processore fondendo il telefono)!
    val particles = remember {
        List(60) { // Creiamo 60 elementi (coriandoli fisici)
            // 1. Direzione (Angolo Geometrico): Calcoliamo un angolo casuale da 0 a 360°.
            // Nella matematica di Kotlin si usa il "Radiante" e non il grado centigrado. L'angolo giro completo (360°) equivale a 2 volte il Pi Greco.
            val angle = Random.nextDouble(0.0, 2 * Math.PI)

            // 2. Velocità Esplosiva: Una velocità sparata a caso tra 600 e 1800 per dare l'effetto di un'esplosione caotica e irregolare (non circolare perfetta).
            val speed = Random.nextFloat() * 1200f + 600f

            // 3. Colore Decorativo: Peschiamo un colore a caso dalla lista che ci hanno passato dai Material Colors poco fa!
            val color = colors.random()

            // Restituiamo in modo raggruppato una "Triple", ovvero un super-oggetto contenente queste tre specifiche caratteristiche vitali.
            Triple(angle, speed, color)
        }
    }

    // Canvas: La tela digitale trasparente (nuda e cruda) che occupa tutto l'intero schermo in primo piano, usata per il rendering super-veloce in 2D.
    Canvas(modifier = Modifier.fillMaxSize()) {
        // Identifichiamo la coordinata del punto esatto centrale dello schermo, dividendone semplicemente larghezza e altezza a metà.
        val center = Offset(size.width / 2, size.height / 2)

        // Progress avanzerà continuamente nel tempo, frame dopo frame (0.1, 0.2, ... 1.0)
        val progress = animationProgress.value

        // Per OGNUNO dei 60 pallini memorizzati (coriandoli), disegniamo e aggiorniamo la sua posizione esatta in questo preciso millisecondo logico.
        particles.forEach { (angle, speed, color) ->
            // Distanza viaggiata dal centro = velocità di base moltiplicata per il tempo percentuale trascorso.
            val distance = speed * progress

            // Gravità Terrestre: Un numero finto che cresce in modo esponenziale per far "cadere" la Y del pallino verso il basso simulando il suo peso!
            val gravity = progress * progress * 800f

            // Calcolo effettivo della posizione (X e Y cartesiane):
            // - il Coseno trigonometrico di un angolo calcola la distanza e lo spostamento orizzontale (X)
            // - il Seno trigonometrico dell'angolo calcola la distanza logica verticale (Y) aggiungendo anche il peso in basso della gravità.
            val x = center.x + (cos(angle) * distance).toFloat()
            val y = center.y + (sin(angle) * distance).toFloat() + gravity

            // Trasparenza visiva o sfumatura (Alpha): 1.0 è solido e opaco, 0.0 è invisibile e trasparente come il vetro.
            // Sottraendo matematicamente 'progress' a 1, i coriandoli svaniranno gradualmente come fumo man mano che il tempo passa alla fine dell'esplosione.
            val alpha = (1f - progress).coerceIn(0f, 1f)

            // Finiti i calcoli, diciamo fisicamente alla tela in C++ (Canvas) di dipingere un cerchio solido con quelle esatte coordinate appena trovate.
            drawCircle(
                color = color.copy(alpha = alpha),
                radius = 18f, // Raggio: La grandezza totale misurata in pixel fisici del nostro coriandolo
                center = Offset(x, y)
            )
        }
    }
}

// ======================================================================================
//  TonalActionPill (Bottone per micro-azioni come quello "GESTISCI" di gestisci giocatori rapidi)
// ======================================================================================
/**
 * Crea un pulsante "Tonal" (sfondo semi-trasparente e bordo leggero).
 * È lo standard del nostro Design System per le azioni secondarie o le impostazioni.
 *
 * @param onClick L'azione da eseguire quando viene premuto.
 * @param modifier Permette di aggiungere padding o allineamenti dall'esterno.
 * @param baseColor Colore base del pulsante (default Primary).
 * @param content Contenuto grafico interno del pulsante (es. Icon e Text).
 */
@Composable
fun TonalActionPill(
    onClick: () -> Unit, // funzione onClick che non richiede dati in ingresso, ed esegue un'azione senza restituire un risultato matematico
    modifier: Modifier = Modifier,
    // PARAMETRO CON VALORE DI DEFAULT:
    // La sintassi "= MaterialTheme..." significa: "Questo è il colore base.
    // Se lo sviluppatore che mi usa non inserisce nulla, io sarò (Primary).
    // Ma se mi passa un colore diverso, io obbedirò e cambierò!"
    baseColor: Color = MaterialTheme.colorScheme.primary,
    // SLOT API E LAMBDA:
    // 1. "@Composable": Dichiara che questo parametro accetta codice che disegna UI (es. Icon, Text).
    // 2. "RowScope.()": Dona al codice che verrà inserito i "superpoteri" di una Row
    //    (permettendo a chi usa il bottone di usare ad esempio Modifier.weight).
    // 3. "-> Unit": È una funzione Lambda. Significa "Esegui un blocco di istruzioni senza restituire dati matematici".
    content: @Composable RowScope.() -> Unit
) {
    // 1. LA SCATOLA ESTERNA (Il comportamento fisico e i colori)
    Surface(
        onClick = onClick,
        // 🧠 DESIGN CHANGE: Stondatura aumentata a 20.dp per coerenza con i pulsanti d'azione (Soft Pill)
        shape = RoundedCornerShape(20.dp),
        // COLORE: Azzurrino pastello (Colore primario con 12% di opacità)
        color = baseColor.copy(alpha = 0.12f),
        // BORDO: Sottile e semi-trasparente
        border = BorderStroke(1.dp, baseColor.copy(alpha = 0.3f)),
        modifier = modifier
    ) {
        // 2. L'IMPALCATURA INTERNA (Come vengono disposti gli elementi)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            // PADDING INTERNO: Il "vestito su misura" del bottone
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            // Qui dentro viene "iniettato" il contenuto personalizzato
            // - Il "content" a SINISTRA è il parametro ufficiale richiesto dal componente Row di Jetpack Compose.
            // - Il "content" a DESTRA è la variabile che abbiamo definito noi qui sopra,
            //   che contiene la grafica (es. Icona e Testo) passata dalla schermata che usa questo bottone.
            // Stiamo dicendo: "Prendi la grafica che ci hanno fornito e stampala esattamente in questo punto".
            content = content
        )
    }
}

// ====================================================================
// COMPONENTE RIUSABILE: FilledActionPill (Bottone Solido e Pieno)
// ====================================================================
@Composable
fun FilledActionPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    // Di default usa il colore Primario solido
    containerColor: Color = MaterialTheme.colorScheme.primary,
    content: @Composable RowScope.() -> Unit
) {
    Surface(
        onClick = onClick,
        // 🧠 DESIGN CHANGE: Stondatura aumentata a 20.dp per coerenza
        shape = RoundedCornerShape(20.dp),
        // 🎨 Niente '.copy(alpha = ...)'! Il colore qui è pieno al 100%
        color = containerColor,
        // Niente bordino, non serve su un pulsante pieno
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            content = content
        )
    }
}

/**
 * Pulsante compatto quadrato-stondato (8.dp) progettato per stare dentro i campi di testo
 * con shape RoundedCornerShape(12.dp), mantenendo la bordatura distintiva di ScoreCounter
 * senza creare conflitti geometrici con gli angoli del campo.
 */
@Composable
fun ClearInputButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.size(32.dp),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Filled.Clear,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

// ====================================================================
// COMPONENTE: SELETTORE COLORI (ColorPicker)
// ====================================================================

/**
 * playerPalette: Una lista fissa di colori vibranti in stile Material 3 Expressive.
 * Questi colori sono stati scelti per garantire un ottimo contrasto visivo tra i giocatori.
 */
val playerPalette = listOf(
    Color(0xFFE53935), Color(0xFFD81B60), Color(0xFFC972F5), Color(0xFF8349EF),
    Color(0xFF1E88E5), Color(0xFF039BE5), Color(0xFF00ACC1), Color(0xFF00897B),
    Color(0xFF43A047), Color(0xFFC0AC29), Color(0xFFFB8C00), Color(0xFFF4511E)
)

// ====================================================================
// MOTORE DI GENERAZIONE TESTO CONDIVISIONE (BUILDER ASTRATTO)
// ====================================================================
/**
 * 🧠 LEZIONE TEORICA I18N: Dependency Injection e Funzioni di Business
 * Questa NON è una funzione @Composable, quindi non possiamo usare il comodo stringResource() qui dentro.
 * Ma abbiamo bisogno delle frasi tradotte (es. "Risultati", "Durata", ecc.) per inviare il testo corretto!
 *
 * SOLUZIONE (Dependency Injection):
 * Modifichiamo l'intestazione della funzione richiedendo il 'Context' di Android come parametro obbligatorio.
 * Così, chiunque invocherà questa funzione (es. la ResultsScreen), dovrà passargli il context in modo
 * che questa funzione possa "aprire il dizionario" dall'esterno usando 'context.getString(R.string...)'.
 *
 * (Inoltre, per non impazzire con i segnaposto misti tra stringhe costruite e dizionario,
 * abbiamo optato per spezzettare le etichette principali).
 */
fun buildMatchShareText(
    context: Context, // 🌍 I18N: Parametro aggiunto per l'accesso ai file di sistema!
    title: String,
    durationSeconds: Long,
    timestamp: Long,
    rankedPlayersData: List<Pair<String, Int>>,
    cecchinoData: Pair<String, Int>?,
    inarrestabileData: Pair<String, Int>?,
    gamberoData: Pair<String, Int>?,
    feniceData: Pair<String, Int>?,
    isLowestScoreWins: Boolean = false
): String {
    return buildString {
        // Appende il titolo della sfida
        appendLine("🏆 ${context.getString(R.string.share_title_prefix)} $title")

        // Inclusione esplicita del criterio di vittoria se la partita usava la modalità punteggio più basso
        if (isLowestScoreWins) {
            appendLine("🎯 ${context.getString(R.string.label_criterio_basso)}")
        }

        // Logica condizionale per l'inclusione del tempo di gioco
        if (durationSeconds > 0) {
            appendLine("⏱️ ${context.getString(R.string.share_duration_prefix)} ${formatTime(durationSeconds)}")
        }

        if (timestamp > 0L) {
            appendLine("📅 ${context.getString(R.string.share_date_prefix)} ${formatDate(timestamp)}")
        }

        appendLine() // Separatore visivo dell'intestazione

        // 🧠 GESTIONE EX-AEQUO (PAREGGIO) NELLA CONDIVISIONE TESTUALE:
        // Calcoliamo la posizione con la logica standard competition ranking (1, 1, 3...).
        // Se due giocatori sono al 1° posto a pari merito, entrambi ricevono la medaglia d'oro 🥇 1°,
        // e il giocatore successivo riceve la posizione 3° (🥉 3°), evitando assegnazioni arbitrarie.
        val rankedWithPositions = calculateRankings(rankedPlayersData) { it.second }
        rankedWithPositions.forEach { (playerPair, rank) ->
            val (name, score) = playerPair
            val medal = when (rank) {
                1 -> "🥇 1°"
                2 -> "🥈 2°"
                3 -> "🥉 3°"
                else -> "- $rank°"
            }
            appendLine("$medal $name - $score ${context.getString(R.string.share_points_suffix)}")
        }

        // GESTIONE PREMI
        if (cecchinoData != null || inarrestabileData != null || gamberoData != null || feniceData != null) {
            appendLine("\n🏅 ${context.getString(R.string.share_awards_title)}")

            cecchinoData?.let { (name, value) ->
                appendLine("  🎯 ${context.getString(R.string.premio_cecchino)}: $name")
                appendLine("        (+$value ${context.getString(R.string.share_sniper_detail)})")
            }

            inarrestabileData?.let { (name, value) ->
                appendLine("  🔥 ${context.getString(R.string.premio_inarrestabile)}: $name")
                appendLine("         ($value ${context.getString(R.string.share_fire_detail)})")
            }

            gamberoData?.let { (name, value) ->
                appendLine("  🦞 ${context.getString(R.string.premio_gambero)}: $name")
                appendLine("        (-$value ${context.getString(R.string.share_crab_detail)})")
            }

            feniceData?.let { (name, value) ->
                appendLine("  🦅 ${context.getString(R.string.premio_fenice)}: $name")
                appendLine("         (${context.getString(R.string.share_phoenix_detail_start)} +$value ${context.getString(R.string.share_phoenix_detail_end)})")
            }
        }

        appendLine("\n${context.getString(R.string.share_footer_generated)}")
        append(context.getString(R.string.testo_copyright))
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
        val stream = FileOutputStream(file)
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        stream.close()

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

// ====================================================================
// COMPONENTE CUSTOM: TESTO AUTO-ADATTIVO (Architettura Reattiva Iterativa)
// ====================================================================
@Composable
fun AutoResizedText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    color: Color = style.color,
    fontWeight: FontWeight? = style.fontWeight,
    textAlign: TextAlign? = style.textAlign
) {
    // 🧠 SICUREZZA DIMENSIONE FONT (PROTEZIONE ANTI-CRASH):
    // Se `style.fontSize` non è specificato (Unspecified), impostiamo una dimensione base di 16.sp
    // prima di eseguire operazioni matematiche di riduzione percentuale (fontSize * 0.92f).
    val initialFontSize = if (style.fontSize.isSpecified) style.fontSize else 16.sp

    // 🧠 PREVENZIONE FLICKERING SU TESTO IN CONTINUO AGGIORNAMENTO (Es. Cronometri):
    // Manteniamo la memoria di `resizedStyle` agganciata allo `style` base anziché al valore del `text`.
    // In questo modo, quando il testo varia ogni secondo (es. da "00:01" a "00:02"), il componente
    // non azzera la variabile `readyToDraw` mantenendo attivo il disegno continuo senza alcun fotogramma bianco (flickering).
    var resizedStyle by remember(style, textAlign) {
        mutableStateOf(
            style.copy(
                fontSize = initialFontSize,
                lineHeight = TextUnit.Unspecified,
                textAlign = textAlign ?: style.textAlign
            )
        )
    }

    var readyToDraw by remember(style) {
        mutableStateOf(true)
    }

    Text(
        text = text,
        modifier = modifier.drawWithContent {
            if (readyToDraw) {
                drawContent()
            }
        },
        style = resizedStyle,
        color = color,
        fontWeight = fontWeight,
        softWrap = false,
        maxLines = 1,
        onTextLayout = { result ->
            if (result.hasVisualOverflow) {
                if (resizedStyle.fontSize.isSpecified && resizedStyle.fontSize.value > 8f) {
                    resizedStyle = resizedStyle.copy(
                        fontSize = resizedStyle.fontSize * 0.92f
                    )
                } else {
                    readyToDraw = true
                }
            } else {
                readyToDraw = true
            }
        }
    )
}

// ====================================================================================
// GRAFICA E FUNZIONAMENTO BOTTONI DEI TITOLI E GIOCATORI RAPIDI IN CREATEMATCHSCREEN
// ====================================================================================
/**
 * Funzione Composable riutilizzabile che incapsula e personalizza il FilterChip nativo.
 * Utilizziamo questo componente per garantire che tutti i pulsanti di selezione rapida
 * abbiano lo stesso stile, altezza e comportamento tipografico in tutta l'applicazione.
 *
 * @param text La scritta da mostrare (es. il nome del giocatore o del titolo)
 * @param isSelected Booleana che determina se il chip è colorato (attivo) o vuoto
 * @param onClick La funzione da eseguire quando l'utente tocca il chip
 * @param leadingIcon Un'icona opzionale da mostrare a sinistra del testo
 */
@Composable
fun CustomSelectableChip(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    leadingIcon: ImageVector? = null
) {
    val haptic = LocalHapticFeedback.current

    // ====================================================================================
    // 🧠 FIX UI: SURFACE WRAPPER PER L'EFFETTO "SOLLEVATO"
    // ====================================================================
    // Avvolgiamo il FilterChip in una Surface. In Jetpack Compose, la Surface è il modo
    // migliore per dare "corpo fisico" a un componente e proiettare un'ombra reale
    // (Elevation) sul bordo esterno, proprio come abbiamo fatto per le card di gestione.
    Surface(
        // Usiamo il colore 'surface' pulito per far risaltare il pulsante sopra
        // lo sfondo 'surfaceVariant' più scuro del tavolo.
        color = MaterialTheme.colorScheme.surface,
        // 🧠 DESIGN CHANGE: Stondatura aumentata a 20.dp (stile Input precedente) per un look più tondo.
        shape = RoundedCornerShape(20.dp),
        // 🎨 EFFETTO OMBRA: Impostiamo un'elevazione di 4.dp per creare un distacco
        // visibile e premium dallo sfondo, dando l'effetto che la card sia "sollevata".
        shadowElevation = 4.dp,
        // tonalElevation aggiunge una leggera tinta del colore primario allo sfondo (Material 3)
        tonalElevation = 2.dp
    ) {
        // IL COMPONENTE NATIVO FILTERCHIP (Material 3):
        // È un costrutto standard di Google nato specificamente per gestire selezioni binarie (on/off).
        // Riceve il parametro 'selected' e gestisce in autonomia le transizioni cromatiche e le animazioni
        // di riempimento, sollevando lo sviluppatore dal dover calcolare manualmente i cambi di layout visivi.
        FilterChip(
            // Sincronizziamo lo stato visivo interno del chip con la variabile booleana passata come argomento.
            selected = isSelected,

            // Colleghiamo l'evento di pressione fisica dello schermo alla Lambda ricevuta dall'esterno.
            // 🧠 FEEDBACK APTICO NATIVO: Eseguiamo la vibrazione al tocco prima di lanciare la callback di business logic.
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                onClick()
            },

            // Specifichiamo una dimensione minima verticale di 48.dp. Questa misura rispetta le regole
            // globali di accessibilità Android (Touch Target) per garantire una pressione comoda con il pollice.
            modifier = Modifier.defaultMinSize(minHeight = 48.dp),

            // Slot dedicato al contenuto testuale. Iniettiamo l'AutoResizedText custom del progetto:
            // se l'utente scrive un nome o un titolo molto lungo, il font scala matematicamente verso il basso
            // impedendo la collisione visiva o la rottura dei confini fisici del chip.
            label = {
                // Utilizziamo AutoResizedText per gestire nomi o titoli lunghi,
                // evitando che il testo esca dai confini del pulsante o si sovrapponga.
                AutoResizedText(
                    text = text,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            },

            // 🧠 DESIGN CHANGE: Ripetiamo la forma a 20.dp per far combaciare perfettamente il chip alla Surface.
            shape = RoundedCornerShape(20.dp),

            // 🧠 RENDERING CONDIZIONALE DELL'ELEMENTO ICONA:
            // Eseguiamo una valutazione logica 'if' direttamente all'interno dello slot della proprietà.
            // - Se leadingIcon contiene dati (not null), Compose alloca la struttura grafica 'Icon' a 18.dp.
            // - Se leadingIcon è null, la proprietà riceve il valore null e Compose salta completamente
            //   il disegno dell'oggetto, ottimizzando l'uso della memoria e lo spazio a schermo.
            leadingIcon = if (leadingIcon != null) {
                { Icon(imageVector = leadingIcon, contentDescription = null, modifier = Modifier.size(18.dp)) }
            } else null,

            // Configurazione dei colori: abbiamo rimosso l'override del labelColor
            // per ripristinare il colore predefinito del tema (onSurfaceVariant/onSurface),
            // mantenendo invece il colore di accento per lo stato selezionato.
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
            ),

            // 🧠 MODULAZIONE DINAMICA DEL CONTORNO (Micro-interazione visiva):
            border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = isSelected,
                // Se il chip è disattivato, disegna una linea perimetrale sottile del colore primario dell'app.
                borderColor = MaterialTheme.colorScheme.primary,
                // Se il chip viene selezionato, il bordo diventa totalmente trasparente, poiché il corpo
                // del pulsante si riempie visivamente in modalità solida (Color.Transparent evita sovrapposizioni).
                selectedBorderColor = Color.Transparent
            )
        )
    }
}

/**
 * ====================================================================
 * COMPONENTE ANIMATO RIUTILIZZABILE: AnimatedSelectableChip
 * ====================================================================
 * 🧠 SPIEGAZIONE TEORICA E TECNICA DETTAGLIATA:
 * Questo composable implementa un chip di selezione con animazioni fluide in stile Material You.
 * Quando lo stato `isSelected` passa da false a true (o viceversa):
 * 1. `animateFloatAsState` (Scale Bounce): Varia la scala geometrica della card da 1.0f a 1.04f (4% di ingrandimento)
 *    applicando una fisica a molla elastica (`spring(dampingRatio = Spring.DampingRatioMediumBouncy)`).
 * 2. `animateColorAsState` (Colore Sfondo): Transizione cromatica fluida dal colore neutro di superficie (`surfaceVariant`)
 *    al colore primario in evidenza (`primaryContainer`), oppure al colore preferito del giocatore (`customColor`).
 * 3. `animateColorAsState` (Colore Bordo): Transizione cromatica del contorno perimetrale tra il contorno di default
 *    e il colore primario (o preferito) dell'app.
 * 4. `animateDpAsState` (Spessore Bordo): Modifica lo spessore del tratto del bordo da 1.dp a 2.dp quando selezionato.
 * 5. `AutoResizedText`: Componente tipografico intelligente che scala automaticamente il testo per impedire
 *    qualsiasi troncamento o overflow su schermi di dimensioni differenti.
 */
@Composable
fun AnimatedSelectableChip(
    text: String,                                     // Il testo o etichetta da visualizzare all'interno del chip
    isSelected: Boolean,                              // Stato booleano che indica se questo specifico chip è attualmente attivo/selezionato
    onClick: () -> Unit,                              // Callback lambda eseguita quando l'utente tocca il chip
    modifier: Modifier = Modifier,                    // Modificatore Compose per personalizzare layout, padding o larghezza esterna
    height: Dp? = 46.dp,                              // Altezza fissa opzionale del chip (null per consentire fillMaxHeight in landscape)
    shapeRadius: Dp = 16.dp,                          // Raggio di arrotondamento degli angoli (default 16.dp per stile Material You)
    textStyle: TextStyle = MaterialTheme.typography.titleMedium, // Stile tipografico predefinito con dimensione definita
    customColor: Color? = null,                       // Colore preferito opzionale del giocatore rapido (null = comportamento standard)
    trailingContent: @Composable (() -> Unit)? = null // Slot opzionale in alto a destra per elementi aggiuntivi (es. tasto matita)
) {
    // Otteniamo il riferimento al servizio di vibrazione aptica del sistema
    val haptic = LocalHapticFeedback.current

    // 🧠 ANIMATE FLOAT AS STATE: Anima il fattore di scala (zoom) con una molla elastica
    val cardScale by animateFloatAsState(
        targetValue = if (isSelected) 1.04f else 1.0f, // 1.04f = ingrandimento del 4% se selezionato, 1.0f = dimensione normale
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy, // Rigidità dello smorzamento elastico (effetto rimbalzo gradevole)
            stiffness = Spring.StiffnessLow                 // Rigidità bassa per un movimento morbido e fluido
        ),
        label = "AnimatedChipScale"
    )

    // 🧠 GESTIONE CROMATICA DINAMICA (Colore Preferito vs Colore Standard del Tema):
    // - Se il giocatore ha un colore preferito (`customColor != null`):
    //   • Quando è già al tavolo (`isSelected = true`): sfondo pieno all'85% di opacità per evidenziarlo chiaramente.
    //   • Quando non è ancora al tavolo (`isSelected = false`): tinta leggera al 28% per anticipare il suo colore.
    // - Se non ha un colore preferito (`customColor == null`): mantiene i colori standard Material 3.
    val targetBgColor = if (customColor != null) {
        if (isSelected) customColor.copy(alpha = 0.85f) else customColor.copy(alpha = 0.28f)
    } else {
        if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    }

    // 🧠 ANIMATE COLOR AS STATE: Anima il colore dello sfondo in modo fluido (tween di 250ms)
    val animatedBgColor by animateColorAsState(
        targetValue = targetBgColor,
        animationSpec = tween(durationMillis = 250),
        label = "AnimatedChipBgColor"
    )

    // 🧠 ANIMATE COLOR AS STATE: Anima il colore del bordo perimetrale
    val targetBorderColor = if (customColor != null) {
        if (isSelected) customColor else customColor.copy(alpha = 0.5f)
    } else {
        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
    }

    val animatedBorderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = tween(durationMillis = 250),
        label = "AnimatedChipBorderColor"
    )

    // 🧠 ANIMATE DP AS STATE: Anima lo spessore del bordo (1dp inattivo, 2dp attivo)
    val animatedBorderWidth by animateDpAsState(
        targetValue = if (isSelected) 2.dp else 1.dp,
        animationSpec = tween(durationMillis = 250),
        label = "AnimatedChipBorderWidth"
    )

    // 🧠 CONTRASTO TIPOGRAFICO GARANTITO:
    // Se il chip ha uno sfondo colorato pieno (`customColor != null && isSelected`), forziamo il testo a Bianco puro
    // per garantire la massima leggibilità su qualsiasi tonalità scelta dall'utente (rosso, viola, verde, ecc.).
    val chipTextColor = when {
        customColor != null && isSelected -> Color.White
        isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    // Superficie interattiva di Material 3 con forma e colori dinamici
    Surface(
        onClick = {
            // Esegue un feedback aptico di conferma al tocco
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            // Esegue l'azione di click passata dall'esterno
            onClick()
        },
        modifier = modifier
            .run { if (height != null) height(height) else this } // Imposta l'altezza fissa solo se specificata
            .graphicsLayer {
                // Applica l'effetto di scala calcolato da animateFloatAsState
                scaleX = cardScale
                scaleY = cardScale
            },
        shape = RoundedCornerShape(shapeRadius), // Arrotondamento degli angoli
        color = animatedBgColor,                // Colore di sfondo animato
        border = BorderStroke(width = animatedBorderWidth, color = animatedBorderColor) // Bordo animato
    ) {
        // Contenitore interno centrato per il testo e l'eventuale contenuto secondario
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            // 🧠 PREVENZIONE SOVRAPPOSIZIONE TESTO-ICONA:
            // Se è presente un elemento trailing (es. la matita di modifica in alto a destra),
            // isoliamo il testo applicando un padding bilanciato a destra e a sinistra (22.dp).
            // In questo modo AutoResizedText misura solo lo spazio libero a disposizione e riduce il font
            // senza mai sovrapporsi o compenetrarsi con l'icona!
            val sidePadding = if (trailingContent != null) 22.dp else 4.dp

            AutoResizedText(
                text = text,
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium, // Grassetto marcato se selezionato
                style = textStyle,
                color = chipTextColor,
                modifier = Modifier.padding(start = sidePadding, end = sidePadding)
            )

            // Rendering opzionale dell'elemento in alto a destra se fornito dallo slot
            if (trailingContent != null) {
                Box(modifier = Modifier.align(Alignment.TopEnd)) {
                    trailingContent()
                }
            }
        }
    }
}