package com.n380.scorecounter.ui.common

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Enumerazione degli stili di sfondo disponibili nell'applicazione.
 * - ICONS: Sfondo con griglia decorativa di icone tematiche in filigrana.
 * - SOLID: Sfondo a tinta unita basato sul colore di background del tema attivo.
 * - GRADIENT: Bagliore sfumato radiale basato sui colori dinamici Material You.
 * - DOTS: Trama regolare a puntini stile taccuino segnapunti.
 * - GEOMETRIC: Reticolato diagonale a rombi stile plancia da gioco.
 * - WAVES: Onde sinusoidali morbide e rilassanti sul fondo dello schermo.
 * - ANIMATED_ICONS: Icone tematiche che galleggiano sul posto con micro-rotazione a pendolo e respiro morbido.
 * - ANIMATED_NUMBERS: Numeri e punteggi in filigrana che fluttuano lentamente verso l'alto.
 * - ANIMATED_PARTICLES: Particelle luminose (lucciole) con effetto parallasse morbido.
 * - ANIMATED_WAVES: Onde sinusoidali viventi che oscillano armoniosamente.
 * - ANIMATED_AURORA: Bagliori radiali Material You che respirano e si spostano lentamente.
 * - ANIMATED_STARS: Scintille e stelle di vittoria a 4 punte che pulsano in filigrana.
 * - HEXAGONS: Trama esagonale stile plancia strategica da tavolo.
 * - CONCENTRIC_RINGS: Cerchi concentrici minimalisti stile bersaglio/radar.
 * - PLUS_GRID: Reticolato tecnico di piccoli simboli '+' segnapunti.
 * - ANIMATED_HEXAGONS: Plancia esagonale con celle che si illuminano a onda.
 * - ANIMATED_RINGS: Impulsi circolari concentrici che si espandono e dissolvono.
 * - ANIMATED_SHAPES: Forme geometriche Material You che fluttuano e ruotano lentamente.
 */
enum class BackgroundStyle(val isAnimated: Boolean) {
    ICONS(isAnimated = false),
    SOLID(isAnimated = false),
    GRADIENT(isAnimated = false),
    DOTS(isAnimated = false),
    GEOMETRIC(isAnimated = false),
    WAVES(isAnimated = false),
    ANIMATED_ICONS(isAnimated = true),
    ANIMATED_NUMBERS(isAnimated = true),
    ANIMATED_PARTICLES(isAnimated = true),
    ANIMATED_WAVES(isAnimated = true),
    ANIMATED_AURORA(isAnimated = true),
    ANIMATED_STARS(isAnimated = true),
    HEXAGONS(isAnimated = false),
    CONCENTRIC_RINGS(isAnimated = false),
    PLUS_GRID(isAnimated = false),
    ANIMATED_HEXAGONS(isAnimated = true),
    ANIMATED_RINGS(isAnimated = true),
    ANIMATED_SHAPES(isAnimated = true);

    companion object {
        /**
         * Converte un intero letto dal DataStore nel corrispondente BackgroundStyle.
         * Fornisce ICONS come piano di riserva (fallback) in caso di valori non validi.
         */
        fun fromInt(value: Int): BackgroundStyle {
            return entries.getOrNull(value) ?: ICONS
        }
    }
}

/**
 * ====================================================================
 * COMPONENTE PRINCIPALE SFONDO APP (AppBackground)
 * ====================================================================
 * 🧠 SPIEGAZIONE DIDATTICA:
 * Questo composable funge da selettore centrale per il rendering dello sfondo.
 * Applica sempre il colore solido di base del tema attivo (chiaro, scuro o Material You)
 * e, se lo stile lo prevede, sovrappone il livello decorativo corrispondente.
 *
 * @param animate Se `false` (usato nelle miniature della griglia di selezione), renderizza
 * il fotogramma fisso senza allocare `rememberInfiniteTransition`, evitando di far girare
 * molte animazioni simultanee su dispositivi di fascia medio-bassa.
 */
@Composable
fun AppBackground(
    style: BackgroundStyle = BackgroundStyle.ICONS,
    animate: Boolean = true,
    modifier: Modifier = Modifier
) {
    // Contenitore radice che garantisce sempre il colore di sfondo del tema attivo (Chiaro o Scuro)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when (style) {
            BackgroundStyle.ICONS -> PatternedBackground()
            BackgroundStyle.SOLID -> {
                // 🧠 TINTA UNITA: Nessun pattern decorativo viene sovrapposto.
                // Rimane visibile unicamente il colore solido MaterialTheme.colorScheme.background del tema attivo.
            }
            BackgroundStyle.GRADIENT -> AuroraGradientBackground()
            BackgroundStyle.DOTS -> DotGridBackground()
            BackgroundStyle.GEOMETRIC -> GeometricBoardBackground()
            BackgroundStyle.WAVES -> WavesBackground()
            BackgroundStyle.HEXAGONS -> HexagonBoardBackground()
            BackgroundStyle.CONCENTRIC_RINGS -> ConcentricRingsBackground()
            BackgroundStyle.PLUS_GRID -> PlusGridBackground()
            BackgroundStyle.ANIMATED_ICONS -> AnimatedIconsBackground(animate = animate)
            BackgroundStyle.ANIMATED_NUMBERS -> AnimatedNumbersBackground(animate = animate)
            BackgroundStyle.ANIMATED_PARTICLES -> AnimatedParticlesBackground(animate = animate)
            BackgroundStyle.ANIMATED_WAVES -> AnimatedWavesBackground(animate = animate)
            BackgroundStyle.ANIMATED_AURORA -> AnimatedAuroraBackground(animate = animate)
            BackgroundStyle.ANIMATED_STARS -> AnimatedStarsBackground(animate = animate)
            BackgroundStyle.ANIMATED_HEXAGONS -> AnimatedHexagonsBackground(animate = animate)
            BackgroundStyle.ANIMATED_RINGS -> AnimatedRingsBackground(animate = animate)
            BackgroundStyle.ANIMATED_SHAPES -> AnimatedShapesBackground(animate = animate)
        }
    }
}

/**
 * ====================================================================
 * HELPER INTERNO PER PROGRESSO INFINITO CONDIZIONALE
 * ====================================================================
 * 🧠 SPIEGAZIONE DIDATTICA:
 * Restituisce un valore animato continuo tra `0f` e `1f` solo quando `animate == true`.
 * Quando `animate == false` (miniature statiche), restituisce immediatamente `0.25f`
 * senza avviare alcun ciclo di animazione sul thread UI.
 */
@Composable
private fun rememberOptionalInfiniteProgress(
    animate: Boolean,
    durationMillis: Int,
    label: String
): State<Float> {
    if (!animate) return remember { mutableFloatStateOf(0.25f) }
    val infiniteTransition = rememberInfiniteTransition(label = label)
    return infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "${label}_Progress"
    )
}

/**
 * ====================================================================
 * COMPONENTE: SFONDO DECORATIVO GLOBALE A ICONE (PatternedBackground)
 * ====================================================================
 * 🧠 SPIEGAZIONE DIDATTICA:
 * Disegna una griglia fitta di icone a tema (giochi, carte, coppe, dadi, stelle)
 * con opacità ridotta al 5%, creando un'elegante filigrana di sfondo a scacchiera sfalsata.
 */
@Composable
fun PatternedBackground() {
    // La lista delle nostre icone a tema (Giochi, Anime, Carte, Coppe, Timer, Medaglie, Dadi, ecc.)
    val icons = listOf(
        Icons.Filled.VideogameAsset,   // Controller Classico
        Icons.Filled.Style,            // Carte
        Icons.Filled.Tv,               // Anime/Schermo
        Icons.Filled.EmojiEvents,      // Coppa del vincitore
        Icons.Filled.Timer,            // Cronometro
        Icons.Filled.WorkspacePremium, // Medaglia/Corona

        // ICONE TEMATICHE ESCLUSIVE PER LO SFONDO
        Icons.Filled.Casino,           // Dadi (Perfetto per i giochi da tavolo!)
        Icons.Filled.SportsEsports,    // Controller Moderno (Per tornei e console)
        Icons.Filled.Extension,        // Pezzo di Puzzle (Per giochi di strategia e logica)
        Icons.Filled.Star,             // Stella (Il classico simbolo dei punti)
        Icons.Filled.FlashOn,          // Fulmine (Richiama la combo "On Fire" e la velocità)
    )

    // Parametri geometrici della griglia e dell'inclinazione diagonale
    val iconSize = 36.dp           // Dimensione di ogni singola icona
    val horizontalSpacing = 43.dp  // Spazio orizzontale tra due icone sulla stessa riga
    val verticalSpacing = 15.dp    // Spazio verticale tra una riga e l'altra
    val diagonalAngle = -40f       // Angolo di inclinazione dell'intera trama (in gradi)

    // Usiamo BoxWithConstraints per leggere le dimensioni reali dello schermo (smartphone o tablet)
    // o del riquadro di anteprima, garantendo una copertura totale senza bordi vuoti.
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // Calcoliamo la diagonale del contenitore con un margine extra (+ 120.dp):
        // ruotando un rettangolo di 40°, serve un quadrato grande almeno quanto la sua diagonale
        // per coprire anche tutti e quattro gli angoli dello schermo.
        val diagonalDp = (hypot(maxWidth.value, maxHeight.value) + 120f).dp

        // Calcoliamo dinamicamente quante righe e colonne servono per riempire l'intera diagonale
        val rowStep = iconSize.value + verticalSpacing.value
        val colStep = iconSize.value + horizontalSpacing.value
        val rows = ceil(diagonalDp.value / rowStep).toInt().coerceAtLeast(1)
        val cols = ceil(diagonalDp.value / colStep).toInt().coerceAtLeast(1)

        // ---> IL MOTORE CASUALE BLOCCATO <---
        // Creiamo una "mappa" bidimensionale fissa dimensionata su righe e colonne calcolate.
        // Grazie a 'remember(rows, cols)' la griglia non sfarfalla mai durante l'uso dell'app!
        val randomGrid = remember(rows, cols) {
            List(rows) { // Righe calcolate dinamicamente
                List(cols) { // Colonne calcolate dinamicamente
                    icons.random() // Sceglie un'icona totalmente a caso per ogni singola cella
                }
            }
        }

        // Contenitore quadrato grande quanto la diagonale, ruotato di -40 gradi
        Column(
            verticalArrangement = Arrangement.spacedBy(verticalSpacing), // Mette 15 dp di vuoto tra un'icona e l'altra in verticale
            modifier = Modifier
                .requiredSize(diagonalDp) // Forza la dimensione piena senza farsi tagliare dai bordi dello schermo
                .graphicsLayer {
                    rotationZ = diagonalAngle // Ruota l'intera griglia per creare le linee diagonali
                }
        ) {
            for (row in 0 until rows) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(horizontalSpacing), // Mette 43 dp di vuoto in orizzontale
                    // IL TRUCCO: Sfalsiamo leggermente le righe dispari per fare l'effetto "muro di mattoni" sfalsato
                    modifier = if (row % 2 == 0) Modifier else Modifier.padding(start = 36.dp)
                ) {
                    for (col in 0 until cols) {
                        val icon = randomGrid[row][col] // Legge l'icona salvata nella mappa casuale

                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            // Usiamo il colore del testo, ma con opacità al 5% (0.05f). Ombra elegantissima!
                            tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f),
                            modifier = Modifier
                                .size(iconSize)
                                .graphicsLayer {
                                    // Controtiriamo ogni singola icona (+40 gradi) per mantenerla perfettamente dritta!
                                    rotationZ = -diagonalAngle
                                }
                        )
                    }
                }
            }
        }
    }
}

/**
 * ====================================================================
 * COMPONENTE: SFONDO SFUMATO DINAMICO "AURORA" (AuroraGradientBackground)
 * ====================================================================
 * 🧠 SPIEGAZIONE DIDATTICA:
 * Sovrappone due bagliori radiali morbidissimi (uno in alto a sinistra con il colore
 * `primary` del tema e uno in basso a destra con il colore `tertiary`), mantenendo
 * l'opacità bassa (10% - 14%) per preservare il contrasto assoluto delle card.
 */
@Composable
fun AuroraGradientBackground() {
    val primaryGlow = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    val tertiaryGlow = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.11f)

    Canvas(modifier = Modifier.fillMaxSize()) {
        // Bagliore superiore sinistro (colore primario del tema Material You)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(primaryGlow, Color.Transparent),
                center = Offset(x = size.width * 0.15f, y = size.height * 0.12f),
                radius = size.maxDimension * 0.75f
            )
        )

        // Bagliore inferiore destro (colore terziario del tema Material You)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(tertiaryGlow, Color.Transparent),
                center = Offset(x = size.width * 0.85f, y = size.height * 0.88f),
                radius = size.maxDimension * 0.75f
            )
        )
    }
}

/**
 * ====================================================================
 * COMPONENTE: SFONDO TACCUINO A PUNTINI (DotGridBackground)
 * ====================================================================
 * 🧠 SPIEGAZIONE DIDATTICA:
 * Disegna direttamente su Canvas una griglia regolare di piccoli puntini
 * (stile taccuino segnapunti / bullet journal) con opacità al 10%.
 * È leggerissimo per la GPU e si adatta sia allo schermo intero che alle miniature.
 */
@Composable
fun DotGridBackground() {
    val dotColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.10f)

    Canvas(modifier = Modifier.fillMaxSize()) {
        // Distanza tra un puntino e il successivo (in pixel convertiti da dp)
        val spacingPx = 22.dp.toPx()
        val radiusPx = 1.6.dp.toPx()

        var y = spacingPx / 2f
        while (y < size.height) {
            var x = spacingPx / 2f
            while (x < size.width) {
                drawCircle(
                    color = dotColor,
                    radius = radiusPx,
                    center = Offset(x, y)
                )
                x += spacingPx
            }
            y += spacingPx
        }
    }
}

/**
 * ====================================================================
 * COMPONENTE: SFONDO PLANCIA GEOMETRICA (GeometricBoardBackground)
 * ====================================================================
 * 🧠 SPIEGAZIONE DIDATTICA:
 * Crea un reticolato diagonale a rombi sottili ispirato alle plance dei giochi
 * da tavolo strategici, disegnando linee incrociate a 45° con opacità al 6%.
 */
@Composable
fun GeometricBoardBackground() {
    val lineColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.06f)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val stepPx = 34.dp.toPx()
        val strokeWidthPx = 1.dp.toPx()
        val maxSpan = size.width + size.height

        // Linee diagonali discendenti (da in alto a sinistra verso in basso a destra)
        var offset = -size.height
        while (offset < maxSpan) {
            drawLine(
                color = lineColor,
                start = Offset(offset, 0f),
                end = Offset(offset + size.height, size.height),
                strokeWidth = strokeWidthPx
            )
            offset += stepPx
        }

        // Linee diagonali ascendenti (da in basso a sinistra verso in alto a destra)
        offset = 0f
        while (offset < maxSpan) {
            drawLine(
                color = lineColor,
                start = Offset(offset, 0f),
                end = Offset(offset - size.height, size.height),
                strokeWidth = strokeWidthPx
            )
            offset += stepPx
        }
    }
}

/**
 * ====================================================================
 * COMPONENTE: SFONDO ONDE ZEN (WavesBackground)
 * ====================================================================
 * 🧠 SPIEGAZIONE DIDATTICA:
 * Disegna tre onde sinusoidali morbide e stratificate nella fascia inferiore
 * e centrale dello schermo, usando il colore primario del tema a bassa opacità.
 */
@Composable
fun WavesBackground() {
    val waveColorPrimary = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
    val waveColorSecondary = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        // Funzione interna di supporto per disegnare una singola onda sinusoidale piena
        fun drawWave(baseHeightRatio: Float, amplitudeRatio: Float, phaseShift: Float, color: Color) {
            val path = Path()
            val baseY = height * baseHeightRatio
            val amplitude = height * amplitudeRatio

            path.moveTo(0f, height)
            path.lineTo(0f, baseY)

            val step = (width / 40f).coerceAtLeast(4f)
            var x = 0f
            while (x <= width + step) {
                val angle = (x / width) * (2.0 * PI) + phaseShift
                val y = baseY + (sin(angle) * amplitude).toFloat()
                path.lineTo(x, y)
                x += step
            }

            path.lineTo(width, height)
            path.close()
            drawPath(path = path, color = color)
        }

        // Tre strati sovrapposti con sfasamento per dare profondità fluida
        drawWave(baseHeightRatio = 0.45f, amplitudeRatio = 0.05f, phaseShift = 0.0f, color = waveColorSecondary)
        drawWave(baseHeightRatio = 0.65f, amplitudeRatio = 0.06f, phaseShift = 2.1f, color = waveColorSecondary)
        drawWave(baseHeightRatio = 0.82f, amplitudeRatio = 0.05f, phaseShift = 4.2f, color = waveColorPrimary)
    }
}

/**
 * ====================================================================
 * COMPONENTE: SFONDO ALVEARE ESAGONALE (HexagonBoardBackground)
 * ====================================================================
 * 🧠 SPIEGAZIONE DIDATTICA:
 * Disegna su Canvas una tassellatura regolare ad esagoni a punta in alto,
 * ispirata alle plance dei giochi strategici da tavolo (es. Catan), con
 * tratto sottile al 6% di opacità per un effetto tecnico e ordinato.
 */
@Composable
fun HexagonBoardBackground() {
    val lineColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.06f)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val radius = 26.dp.toPx()
        val strokeWidthPx = 1.dp.toPx()
        val hexWidth = sqrt(3f) * radius
        val rowHeight = 1.5f * radius

        val cols = ceil(size.width / hexWidth).toInt() + 2
        val rows = ceil(size.height / rowHeight).toInt() + 2
        val path = Path()

        for (row in -1 until rows) {
            val cy = row * rowHeight
            val xOffset = if (row % 2 != 0) hexWidth / 2f else 0f
            for (col in -1 until cols) {
                val cx = col * hexWidth + xOffset
                for (i in 0 until 6) {
                    val angleRad = PI / 180.0 * (60 * i - 30)
                    val px = cx + (radius * cos(angleRad)).toFloat()
                    val py = cy + (radius * sin(angleRad)).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
            }
        }

        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = strokeWidthPx)
        )
    }
}

/**
 * ====================================================================
 * COMPONENTE: SFONDO BERSAGLIO CONCENTRICO (ConcentricRingsBackground)
 * ====================================================================
 * 🧠 SPIEGAZIONE DIDATTICA:
 * Disegna una serie di cerchi concentrici sottili che si irradiano dal centro
 * dello schermo sfumando progressivamente verso i bordi esterni, richiamando
 * un bersaglio di precisione o un radar minimalista Material You.
 */
@Composable
fun ConcentricRingsBackground() {
    val ringColor = MaterialTheme.colorScheme.primary

    Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width * 0.5f, size.height * 0.45f)
        val stepPx = 30.dp.toPx()
        val strokeWidthPx = 1.1.dp.toPx()
        val maxRadius = hypot(size.width, size.height) * 0.75f

        var radius = stepPx
        while (radius < maxRadius) {
            val fadeFactor = (1f - (radius / maxRadius)).coerceIn(0.15f, 1f)
            drawCircle(
                color = ringColor.copy(alpha = 0.09f * fadeFactor),
                radius = radius,
                center = center,
                style = Stroke(width = strokeWidthPx)
            )
            radius += stepPx
        }
    }
}

/**
 * ====================================================================
 * COMPONENTE: SFONDO SEGNAPUNTI '+' (PlusGridBackground)
 * ====================================================================
 * 🧠 SPIEGAZIONE DIDATTICA:
 * Disegna una griglia regolare di piccoli simboli '+' minimalisti, evocando
 * la carta millimetrata tecnica e il gesto di aggiungere punti in partita.
 */
@Composable
fun PlusGridBackground() {
    val plusColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val spacingPx = 28.dp.toPx()
        val armPx = 3.5.dp.toPx()
        val strokeWidthPx = 1.2.dp.toPx()

        var y = spacingPx / 2f
        while (y < size.height) {
            var x = spacingPx / 2f
            while (x < size.width) {
                // Tratto orizzontale del '+'
                drawLine(
                    color = plusColor,
                    start = Offset(x - armPx, y),
                    end = Offset(x + armPx, y),
                    strokeWidth = strokeWidthPx
                )
                // Tratto verticale del '+'
                drawLine(
                    color = plusColor,
                    start = Offset(x, y - armPx),
                    end = Offset(x, y + armPx),
                    strokeWidth = strokeWidthPx
                )
                x += spacingPx
            }
            y += spacingPx
        }
    }
}

/**
 * ====================================================================
 * COMPONENTE 1 ANIMATO: ICONE ANIMATE (AnimatedIconsBackground)
 * ====================================================================
 * 🧠 SPIEGAZIONE DIDATTICA:
 * Versione animata di [PatternedBackground] basata su un unico `Canvas` con
 * `rememberVectorPainter` (estremamente leggera per GPU e memoria rispetto a
 * decine di `Icon` composable): le icone restano disposte in una griglia a
 * mattoni sfalsata e ciascuna galleggia sul posto lungo una piccola ellisse,
 * dondola dolcemente a pendolo e respira in scala e opacità in modo sfasato.
 * Tutte le formule usano multipli interi di `2 * PI`, garantendo un loop
 * infinito perfettamente fluido senza alcuno scatto al riavvio.
 */
@Composable
fun AnimatedIconsBackground(animate: Boolean = true) {
    val icons = remember {
        listOf(
            Icons.Filled.VideogameAsset,
            Icons.Filled.Style,
            Icons.Filled.Tv,
            Icons.Filled.EmojiEvents,
            Icons.Filled.Timer,
            Icons.Filled.WorkspacePremium,
            Icons.Filled.Casino,
            Icons.Filled.SportsEsports,
            Icons.Filled.Extension,
            Icons.Filled.Star,
            Icons.Filled.FlashOn,
        )
    }

    // Conversione singola dei vettori in Painter riutilizzabili per il disegno su Canvas
    val painters = icons.map { rememberVectorPainter(image = it) }

    val iconColor = MaterialTheme.colorScheme.onBackground
    val tintFilter = remember(iconColor) { ColorFilter.tint(iconColor) }

    // Ciclo continuo rilassante di 12 secondi (loop perfetto su 2 * PI)
    val progressState = rememberOptionalInfiniteProgress(
        animate = animate,
        durationMillis = 12000,
        label = "AnimatedIconsTransition"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val progress = progressState.value
        val angleRad = progress * 2.0 * PI
        val w = size.width
        val h = size.height

        // Scala armoniosa nelle anteprime compatte lasciando invariate le dimensioni reali su schermo
        val densityScale = (size.minDimension / 300.dp.toPx()).coerceIn(0.55f, 1.0f)

        val iconSizePx = 34.dp.toPx() * densityScale
        val halfIconPx = iconSizePx / 2f
        val iconDrawSize = Size(iconSizePx, iconSizePx)
        val colStepPx = 74.dp.toPx() * densityScale
        val rowStepPx = 66.dp.toPx() * densityScale
        val floatAmpXPx = 3.5.dp.toPx() * densityScale
        val floatAmpYPx = 6.dp.toPx() * densityScale

        val rows = ceil(h / rowStepPx).toInt() + 1
        val cols = ceil(w / colStepPx).toInt() + 2

        for (row in 0 until rows) {
            val baseY = row * rowStepPx + rowStepPx * 0.4f
            // Sfalsamento "a muro di mattoni" sulle righe dispari
            val rowOffsetX = if (row % 2 != 0) colStepPx * 0.5f else 0f

            for (col in 0 until cols) {
                val baseX = col * colStepPx + colStepPx * 0.25f - rowOffsetX

                // Salta eventuali celle completamente fuori dal riquadro visibile
                if (baseX < -iconSizePx || baseX > w + iconSizePx ||
                    baseY < -iconSizePx || baseY > h + iconSizePx
                ) continue

                // Fase deterministica sfasata per cella: ogni icona si muove col proprio ritmo
                val phase = row * 0.85 + col * 1.15
                val direction = if ((row + col) % 2 == 0) 1f else -1f

                // Galleggiamento ellittico morbido sul posto
                val x = baseX + cos(angleRad + phase * 1.3).toFloat() * floatAmpXPx
                val y = baseY + sin(angleRad + phase).toFloat() * floatAmpYPx

                // Lieve inclinazione di riposo + oscillazione a pendolo (±11°)
                val baseTilt = (((row * 7 + col * 13) % 11) - 5) * 1.6f
                val angle = baseTilt + sin(angleRad + phase + 0.7).toFloat() * 11f * direction

                // Respiro sincronizzato su scala (0.90f–1.08f) e opacità discreta (3.2%–8.0%)
                val breath = 0.5f + 0.5f * sin(angleRad + phase * 0.9 - row * 0.3).toFloat()
                val scale = 0.90f + 0.18f * breath
                val alpha = 0.032f + 0.048f * breath

                val iconIndex = (row * 5 + col * 3 + (row / 2) * 2) % painters.size
                val painter = painters[iconIndex]

                withTransform({
                    translate(left = x, top = y)
                    rotate(degrees = angle, pivot = Offset.Zero)
                    scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
                    translate(left = -halfIconPx, top = -halfIconPx)
                }) {
                    with(painter) {
                        draw(
                            size = iconDrawSize,
                            alpha = alpha,
                            colorFilter = tintFilter
                        )
                    }
                }
            }
        }
    }
}

/**
 * ====================================================================
 * COMPONENTE 2 ANIMATO: NUMERI FLUTTUANTI (AnimatedNumbersBackground)
 * ====================================================================
 * 🧠 SPIEGAZIONE DIDATTICA:
 * Disegna su Canvas nativo (tramite `nativeCanvas.drawText`) una costellazione
 * di numeri e punteggi (+1, 10, 100, +5, 7, 42, ecc.) che salgono lentamente
 * dal basso verso l'alto con un leggero ondeggiamento orizzontale e rotazione
 * armoniosa. Il margine esterno di 80.dp sopra e sotto assicura che ogni numero
 * esca completamente dall'area visibile prima di rientrare dal basso.
 */
@Composable
fun AnimatedNumbersBackground(animate: Boolean = true) {
    val textColorArgb = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.06f).toArgb()

    // Animazione continua da 0 a 1 in 24 secondi per un movimento lento e rilassante
    val progressState = rememberOptionalInfiniteProgress(
        animate = animate,
        durationMillis = 24000,
        label = "AnimatedNumbersTransition"
    )

    // Elenco pre-calcolato di 18 particelle numeriche con posizioni, dimensioni e velocità sfalsate
    val particles = remember {
        listOf(
            NumberParticle("+1", 0.08f, 0.12f, 22f, 1, 0.02f, 0f, -12f),
            NumberParticle("10", 0.24f, 0.35f, 28f, 2, 0.025f, 1.1f, 10f),
            NumberParticle("+5", 0.42f, 0.18f, 20f, 1, 0.018f, 2.3f, -8f),
            NumberParticle("100", 0.62f, 0.45f, 30f, 1, 0.022f, 0.7f, 14f),
            NumberParticle("7", 0.80f, 0.22f, 26f, 2, 0.02f, 3.4f, -15f),
            NumberParticle("42", 0.92f, 0.60f, 24f, 1, 0.015f, 1.9f, 9f),
            NumberParticle("+10", 0.14f, 0.68f, 25f, 2, 0.022f, 4.1f, 12f),
            NumberParticle("21", 0.33f, 0.82f, 27f, 1, 0.02f, 2.8f, -10f),
            NumberParticle("1°", 0.52f, 0.74f, 29f, 2, 0.018f, 0.4f, 8f),
            NumberParticle("+2", 0.71f, 0.88f, 21f, 1, 0.025f, 3.7f, -14f),
            NumberParticle("99", 0.86f, 0.92f, 26f, 2, 0.02f, 1.5f, 11f),
            NumberParticle("0", 0.05f, 0.44f, 24f, 1, 0.016f, 5.0f, -6f),
            NumberParticle("+3", 0.28f, 0.56f, 22f, 1, 0.024f, 2.1f, 15f),
            NumberParticle("50", 0.48f, 0.40f, 26f, 2, 0.02f, 4.6f, -11f),
            NumberParticle("8", 0.66f, 0.10f, 23f, 1, 0.021f, 1.3f, 7f),
            NumberParticle("12", 0.77f, 0.54f, 25f, 1, 0.019f, 3.0f, -9f),
            NumberParticle("+1", 0.90f, 0.30f, 20f, 2, 0.023f, 0.9f, 13f),
            NumberParticle("25", 0.18f, 0.94f, 24f, 1, 0.017f, 4.4f, -13f)
        )
    }

    val paint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val progress = progressState.value
        val w = size.width
        val h = size.height
        val scaleFactor = (w.coerceAtLeast(140f) / 360f).coerceIn(0.45f, 1.35f)
        val offscreenMarginPx = 80.dp.toPx()
        paint.color = textColorArgb

        particles.forEach { p ->
            // Posizione verticale ciclica con ampio margine fuori schermo (80.dp) per evitare tagli sui bordi
            val rawY = (p.startYRatio - progress * p.speedMultiplier) % 1f
            val normalizedY = if (rawY < 0f) rawY + 1f else rawY
            val y = normalizedY * (h + offscreenMarginPx * 2f) - offscreenMarginPx

            // Leggero ondeggiamento orizzontale armonioso
            val sway = sin(progress * 2.0 * PI * p.speedMultiplier + p.phase).toFloat() * (w * p.swayAmplitudeRatio)
            val x = p.xRatio * w + sway

            // Leggera oscillazione dell'angolo di inclinazione
            val angle = p.baseRotation + cos(progress * 2.0 * PI + p.phase).toFloat() * 6f

            paint.textSize = p.fontSizeSp.sp.toPx() * scaleFactor

            drawContext.canvas.nativeCanvas.apply {
                save()
                translate(x, y)
                rotate(angle)
                drawText(p.label, 0f, 0f, paint)
                restore()
            }
        }
    }
}

/**
 * ====================================================================
 * COMPONENTE 3 ANIMATO: LUCCIOLE / PARTICELLE (AnimatedParticlesBackground)
 * ====================================================================
 * 🧠 SPIEGAZIONE DIDATTICA:
 * Disegna su Canvas 22 sfere morbide con effetto parallasse (particelle grandi più
 * luminose e veloci, particelle piccole più tenui e lente) basate sui colori
 * `primary` e `tertiary` del tema Material You, salendo dolcemente verso l'alto.
 */
@Composable
fun AnimatedParticlesBackground(animate: Boolean = true) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    val progressState = rememberOptionalInfiniteProgress(
        animate = animate,
        durationMillis = 20000,
        label = "AnimatedParticlesTransition"
    )

    val particles = remember {
        listOf(
            GlowParticle(0.10f, 0.15f, 4.5f, 1, 0.03f, 0.2f, 0.13f, true),
            GlowParticle(0.22f, 0.62f, 2.8f, 1, 0.02f, 1.4f, 0.08f, false),
            GlowParticle(0.35f, 0.30f, 5.2f, 2, 0.035f, 2.5f, 0.14f, false),
            GlowParticle(0.48f, 0.80f, 3.2f, 1, 0.02f, 0.9f, 0.09f, true),
            GlowParticle(0.60f, 0.22f, 4.8f, 2, 0.03f, 3.8f, 0.12f, true),
            GlowParticle(0.75f, 0.50f, 2.6f, 1, 0.015f, 1.8f, 0.07f, false),
            GlowParticle(0.88f, 0.18f, 5.0f, 1, 0.03f, 4.3f, 0.14f, false),
            GlowParticle(0.16f, 0.88f, 3.6f, 2, 0.025f, 2.9f, 0.10f, false),
            GlowParticle(0.30f, 0.45f, 2.5f, 1, 0.02f, 0.5f, 0.07f, true),
            GlowParticle(0.44f, 0.10f, 4.2f, 2, 0.03f, 3.1f, 0.12f, false),
            GlowParticle(0.56f, 0.68f, 5.4f, 1, 0.035f, 1.2f, 0.15f, true),
            GlowParticle(0.68f, 0.90f, 3.0f, 2, 0.02f, 4.7f, 0.09f, false),
            GlowParticle(0.82f, 0.72f, 4.4f, 1, 0.03f, 2.1f, 0.13f, true),
            GlowParticle(0.93f, 0.40f, 2.8f, 2, 0.02f, 3.5f, 0.08f, false),
            GlowParticle(0.07f, 0.52f, 3.8f, 1, 0.025f, 1.6f, 0.11f, true),
            GlowParticle(0.26f, 0.95f, 4.6f, 2, 0.03f, 4.0f, 0.13f, false),
            GlowParticle(0.52f, 0.36f, 2.7f, 1, 0.02f, 2.4f, 0.08f, false),
            GlowParticle(0.72f, 0.12f, 4.0f, 1, 0.025f, 0.8f, 0.11f, true)
        )
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val progress = progressState.value
        val w = size.width
        val h = size.height
        val sizeScale = (w.coerceAtLeast(140f) / 360f).coerceIn(0.55f, 1.3f)

        particles.forEach { p ->
            val rawY = (p.startYRatio - progress * p.speedMultiplier) % 1f
            val normalizedY = if (rawY < 0f) rawY + 1f else rawY
            val y = normalizedY * (h + 40.dp.toPx()) - 20.dp.toPx()

            val sway = sin(progress * 2.0 * PI * p.speedMultiplier + p.phase).toFloat() * (w * p.swayRatio)
            val x = p.xRatio * w + sway

            // Pulsazione morbida della luminosità durante il movimento
            val pulse = 0.75f + 0.25f * sin(progress * 4.0 * PI + p.phase).toFloat()
            val baseColor = if (p.usePrimary) primaryColor else tertiaryColor

            drawCircle(
                color = baseColor.copy(alpha = p.maxAlpha * pulse),
                radius = p.radiusDp.dp.toPx() * sizeScale,
                center = Offset(x, y)
            )
        }
    }
}

/**
 * ====================================================================
 * COMPONENTE 4 ANIMATO: ONDE VIVE (AnimatedWavesBackground)
 * ====================================================================
 * 🧠 SPIEGAZIONE DIDATTICA:
 * Versione fluida e animata di [WavesBackground]: fa scorrere continuamente
 * la fase delle tre onde sinusoidali sul fondo dello schermo in un loop
 * perfetto (variazione di fase esatta di `2 * PI`), creando l'effetto di una
 * marea calma e rilassante.
 */
@Composable
fun AnimatedWavesBackground(animate: Boolean = true) {
    val waveColorPrimary = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
    val waveColorSecondary = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)

    val progressState = rememberOptionalInfiniteProgress(
        animate = animate,
        durationMillis = 14000,
        label = "AnimatedWavesTransition"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val progress = progressState.value
        val width = size.width
        val height = size.height
        val animatedPhase = (progress * 2.0 * PI).toFloat()

        fun drawAnimatedWave(
            baseHeightRatio: Float,
            amplitudeRatio: Float,
            phaseOffset: Float,
            direction: Float,
            color: Color
        ) {
            val path = Path()
            val baseY = height * baseHeightRatio
            val amplitude = height * amplitudeRatio

            path.moveTo(0f, height)
            path.lineTo(0f, baseY)

            val step = (width / 40f).coerceAtLeast(4f)
            var x = 0f
            while (x <= width + step) {
                val angle = (x / width) * (2.0 * PI) + phaseOffset + (animatedPhase * direction)
                val y = baseY + (sin(angle) * amplitude).toFloat()
                path.lineTo(x, y)
                x += step
            }

            path.lineTo(width, height)
            path.close()
            drawPath(path = path, color = color)
        }

        // Onde contrapposte per un movimento naturale e tridimensionale
        drawAnimatedWave(0.45f, 0.05f, 0.0f, 1f, waveColorSecondary)
        drawAnimatedWave(0.65f, 0.06f, 2.1f, -1f, waveColorSecondary)
        drawAnimatedWave(0.82f, 0.05f, 4.2f, 1f, waveColorPrimary)
    }
}

/**
 * ====================================================================
 * COMPONENTE 5 ANIMATO: AURORA VIVA (AnimatedAuroraBackground)
 * ====================================================================
 * 🧠 SPIEGAZIONE DIDATTICA:
 * Versione viva di [AuroraGradientBackground]: i due bagliori radiali
 * Material You (`primary` e `tertiary`) orbitano lentamente lungo traiettorie
 * ellittiche morbide e modulano dolcemente il loro raggio (effetto "respiro").
 */
@Composable
fun AnimatedAuroraBackground(animate: Boolean = true) {
    val primaryGlow = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
    val tertiaryGlow = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f)

    val progressState = rememberOptionalInfiniteProgress(
        animate = animate,
        durationMillis = 16000,
        label = "AnimatedAuroraTransition"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val progress = progressState.value
        val angle = progress * 2.0 * PI

        // Primo bagliore (primary) che orbita morbidamente nella parte superiore
        val c1X = size.width * (0.25f + 0.18f * cos(angle).toFloat())
        val c1Y = size.height * (0.20f + 0.12f * sin(angle).toFloat())
        val r1 = size.maxDimension * (0.72f + 0.08f * sin(angle).toFloat())

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(primaryGlow, Color.Transparent),
                center = Offset(c1X, c1Y),
                radius = r1.coerceAtLeast(1f)
            )
        )

        // Secondo bagliore (tertiary) che orbita in fase opposta nella parte inferiore
        val c2X = size.width * (0.75f - 0.18f * cos(angle).toFloat())
        val c2Y = size.height * (0.80f - 0.12f * sin(angle).toFloat())
        val r2 = size.maxDimension * (0.72f + 0.08f * cos(angle).toFloat())

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(tertiaryGlow, Color.Transparent),
                center = Offset(c2X, c2Y),
                radius = r2.coerceAtLeast(1f)
            )
        )
    }
}

/**
 * ====================================================================
 * COMPONENTE 6 ANIMATO: STELLE E SCINTILLE (AnimatedStarsBackground)
 * ====================================================================
 * 🧠 SPIEGAZIONE DIDATTICA:
 * Disegna su Canvas una costellazione di stelle a 4 punte (scintille di vittoria)
 * che pulsano lentamente di dimensione e luminosità in modo sfasato, creando
 * un'atmosfera elegante e festosa ma sempre discreta (opacità max 11%).
 */
@Composable
fun AnimatedStarsBackground(animate: Boolean = true) {
    val starColor = MaterialTheme.colorScheme.primary

    val progressState = rememberOptionalInfiniteProgress(
        animate = animate,
        durationMillis = 12000,
        label = "AnimatedStarsTransition"
    )

    val stars = remember {
        listOf(
            StarParticle(0.12f, 0.14f, 9f, 0.0f),
            StarParticle(0.32f, 0.24f, 6f, 1.2f),
            StarParticle(0.55f, 0.12f, 10f, 2.4f),
            StarParticle(0.82f, 0.18f, 7f, 3.6f),
            StarParticle(0.18f, 0.42f, 7f, 4.8f),
            StarParticle(0.45f, 0.38f, 11f, 0.8f),
            StarParticle(0.72f, 0.45f, 8f, 2.0f),
            StarParticle(0.90f, 0.52f, 6f, 3.2f),
            StarParticle(0.10f, 0.70f, 10f, 4.4f),
            StarParticle(0.36f, 0.65f, 7f, 5.4f),
            StarParticle(0.62f, 0.74f, 9f, 1.6f),
            StarParticle(0.85f, 0.80f, 11f, 2.8f),
            StarParticle(0.24f, 0.88f, 8f, 4.0f),
            StarParticle(0.50f, 0.90f, 6f, 5.0f),
            StarParticle(0.76f, 0.92f, 7f, 0.4f)
        )
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val progress = progressState.value
        val w = size.width
        val h = size.height
        val sizeScale = (w.coerceAtLeast(140f) / 360f).coerceIn(0.55f, 1.3f)

        stars.forEach { s ->
            // Pulsazione sinusoidale sfasata tra 0.35 e 1.0
            val wave = 0.5f + 0.5f * sin(progress * 2.0 * PI + s.phase).toFloat()
            val scale = 0.55f + 0.45f * wave
            val alpha = 0.03f + 0.08f * wave

            val cx = s.xRatio * w
            val cy = s.yRatio * h
            val outerR = s.radiusDp.dp.toPx() * sizeScale * scale
            val innerR = outerR * 0.28f

            // Disegno stella a 4 punte (scintilla)
            val path = Path().apply {
                moveTo(cx, cy - outerR)
                lineTo(cx + innerR, cy - innerR)
                lineTo(cx + outerR, cy)
                lineTo(cx + innerR, cy + innerR)
                lineTo(cx, cy + outerR)
                lineTo(cx - innerR, cy + innerR)
                lineTo(cx - outerR, cy)
                lineTo(cx - innerR, cy - innerR)
                close()
            }

            drawPath(
                path = path,
                color = starColor.copy(alpha = alpha)
            )
        }
    }
}

/**
 * ====================================================================
 * COMPONENTE 7 ANIMATO: ALVEARE VIVO (AnimatedHexagonsBackground)
 * ====================================================================
 * 🧠 SPIEGAZIONE DIDATTICA:
 * Versione animata di [HexagonBoardBackground]: oltre al reticolato esagonale,
 * illumina e spegne dolcemente singole caselle della plancia secondo un'onda
 * diagonale continua e sfasata, simulando una mappa strategica interattiva.
 */
@Composable
fun AnimatedHexagonsBackground(animate: Boolean = true) {
    val lineColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.05f)
    val tileColor = MaterialTheme.colorScheme.primary

    val progressState = rememberOptionalInfiniteProgress(
        animate = animate,
        durationMillis = 12000,
        label = "AnimatedHexagonsTransition"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val progress = progressState.value
        val radius = 26.dp.toPx()
        val strokeWidthPx = 1.dp.toPx()
        val hexWidth = sqrt(3f) * radius
        val rowHeight = 1.5f * radius

        val cols = ceil(size.width / hexWidth).toInt() + 2
        val rows = ceil(size.height / rowHeight).toInt() + 2
        val gridPath = Path()
        val cellPath = Path()

        for (row in -1 until rows) {
            val cy = row * rowHeight
            val xOffset = if (row % 2 != 0) hexWidth / 2f else 0f
            for (col in -1 until cols) {
                val cx = col * hexWidth + xOffset

                // Costruiamo l'esagono singolo
                cellPath.reset()
                for (i in 0 until 6) {
                    val angleRad = PI / 180.0 * (60 * i - 30)
                    val px = cx + (radius * cos(angleRad)).toFloat()
                    val py = cy + (radius * sin(angleRad)).toFloat()
                    if (i == 0) cellPath.moveTo(px, py) else cellPath.lineTo(px, py)
                }
                cellPath.close()
                gridPath.addPath(cellPath)

                // Onda di attivazione deterministica per singola casella (loop perfetto su 2 * PI)
                val phase = (row * 0.65 + col * 0.45)
                val wave = sin(progress * 2.0 * PI - phase).toFloat()
                if (wave > 0.25f) {
                    val intensity = ((wave - 0.25f) / 0.75f)
                    drawPath(
                        path = cellPath,
                        color = tileColor.copy(alpha = 0.08f * intensity)
                    )
                }
            }
        }

        drawPath(
            path = gridPath,
            color = lineColor,
            style = Stroke(width = strokeWidthPx)
        )
    }
}

/**
 * ====================================================================
 * COMPONENTE 8 ANIMATO: ONDE RADAR / IMPULSI (AnimatedRingsBackground)
 * ====================================================================
 * 🧠 SPIEGAZIONE DIDATTICA:
 * Genera 5 anelli concentrici che nascono dal centro dello schermo, si espandono
 * verso i bordi e sfumano gradualmente fino a scomparire (alpha = 0) prima di
 * ricominciare dal centro in un ciclo infinito perfettamente continuo.
 */
@Composable
fun AnimatedRingsBackground(animate: Boolean = true) {
    val ringColor = MaterialTheme.colorScheme.primary

    val progressState = rememberOptionalInfiniteProgress(
        animate = animate,
        durationMillis = 15000,
        label = "AnimatedRingsTransition"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val progress = progressState.value
        val center = Offset(size.width * 0.5f, size.height * 0.45f)
        val maxRadius = hypot(size.width, size.height) * 0.72f
        val strokeWidthPx = 1.4.dp.toPx()
        val ringCount = 5

        for (i in 0 until ringCount) {
            val t = (progress + i.toFloat() / ringCount) % 1f
            val radius = maxRadius * t
            // Fade-in rapido alla nascita e fade-out morbido prima del bordo esterno
            val envelope = sin(t * PI).toFloat().coerceAtLeast(0f) * (1f - t * 0.35f)

            if (radius > 1f && envelope > 0.005f) {
                drawCircle(
                    color = ringColor.copy(alpha = 0.12f * envelope),
                    radius = radius,
                    center = center,
                    style = Stroke(width = strokeWidthPx)
                )
            }
        }
    }
}

/**
 * ====================================================================
 * COMPONENTE 9 ANIMATO: FORME MATERIAL / PEDINE (AnimatedShapesBackground)
 * ====================================================================
 * 🧠 SPIEGAZIONE DIDATTICA:
 * Disegna una costellazione di forme geometriche tipiche del linguaggio
 * Material 3 Expressive e delle pedine da tavolo (cerchi, quadrati arrotondati,
 * pillole e triangoli) che salgono lentamente ruotando su se stesse.
 */
@Composable
fun AnimatedShapesBackground(animate: Boolean = true) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    val progressState = rememberOptionalInfiniteProgress(
        animate = animate,
        durationMillis = 26000,
        label = "AnimatedShapesTransition"
    )

    val shapes = remember {
        listOf(
            ShapeParticle(ShapeKind.CIRCLE, 0.12f, 0.15f, 13f, 1, 0.025f, 0.2f, 15f, 1f, true, false),
            ShapeParticle(ShapeKind.SQUIRCLE, 0.30f, 0.42f, 15f, 1, 0.02f, 1.3f, 25f, -1f, false, true),
            ShapeParticle(ShapeKind.PILL, 0.52f, 0.20f, 16f, 2, 0.03f, 2.4f, -35f, 1f, true, true),
            ShapeParticle(ShapeKind.TRIANGLE, 0.76f, 0.35f, 14f, 1, 0.02f, 0.8f, 10f, -1f, false, false),
            ShapeParticle(ShapeKind.SQUIRCLE, 0.88f, 0.68f, 13f, 2, 0.025f, 3.6f, 40f, 1f, true, false),
            ShapeParticle(ShapeKind.CIRCLE, 0.18f, 0.74f, 11f, 1, 0.02f, 4.1f, 0f, 1f, false, true),
            ShapeParticle(ShapeKind.TRIANGLE, 0.42f, 0.82f, 15f, 1, 0.025f, 1.9f, -20f, -1f, true, false),
            ShapeParticle(ShapeKind.PILL, 0.66f, 0.88f, 14f, 2, 0.02f, 3.0f, 30f, 1f, false, false),
            ShapeParticle(ShapeKind.CIRCLE, 0.82f, 0.12f, 10f, 1, 0.018f, 5.0f, 0f, -1f, true, true),
            ShapeParticle(ShapeKind.SQUIRCLE, 0.08f, 0.48f, 14f, 2, 0.022f, 2.7f, -15f, 1f, false, false),
            ShapeParticle(ShapeKind.PILL, 0.38f, 0.60f, 13f, 1, 0.02f, 4.6f, 20f, -1f, true, false),
            ShapeParticle(ShapeKind.TRIANGLE, 0.60f, 0.52f, 12f, 2, 0.025f, 1.1f, 50f, 1f, false, true)
        )
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val progress = progressState.value
        val w = size.width
        val h = size.height
        val sizeScale = (w.coerceAtLeast(140f) / 360f).coerceIn(0.55f, 1.3f)
        val offscreenMarginPx = 60.dp.toPx()
        val strokeWidthPx = 1.6.dp.toPx()

        shapes.forEach { s ->
            val rawY = (s.startYRatio - progress * s.speedMultiplier) % 1f
            val normalizedY = if (rawY < 0f) rawY + 1f else rawY
            val y = normalizedY * (h + offscreenMarginPx * 2f) - offscreenMarginPx

            val sway = sin(progress * 2.0 * PI * s.speedMultiplier + s.phase).toFloat() * (w * s.swayRatio)
            val x = s.xRatio * w + sway

            // Rotazione completa di 360° sul ciclo per garantire continuità assoluta
            val angle = s.baseRotation + progress * 360f * s.rotationDir
            val r = s.radiusDp.dp.toPx() * sizeScale
            val color = (if (s.usePrimary) primaryColor else tertiaryColor)
                .copy(alpha = if (s.outlined) 0.10f else 0.07f)

            withTransform({
                translate(left = x, top = y)
                rotate(degrees = angle, pivot = Offset.Zero)
            }) {
                when (s.kind) {
                    ShapeKind.CIRCLE -> {
                        if (s.outlined) {
                            drawCircle(color = color, radius = r, center = Offset.Zero, style = Stroke(strokeWidthPx))
                        } else {
                            drawCircle(color = color, radius = r, center = Offset.Zero)
                        }
                    }
                    ShapeKind.SQUIRCLE -> {
                        val side = r * 1.8f
                        val topLeft = Offset(-side / 2f, -side / 2f)
                        val corner = CornerRadius(side * 0.28f, side * 0.28f)
                        if (s.outlined) {
                            drawRoundRect(color = color, topLeft = topLeft, size = Size(side, side), cornerRadius = corner, style = Stroke(strokeWidthPx))
                        } else {
                            drawRoundRect(color = color, topLeft = topLeft, size = Size(side, side), cornerRadius = corner)
                        }
                    }
                    ShapeKind.PILL -> {
                        val pillW = r * 2.3f
                        val pillH = r * 1.05f
                        val topLeft = Offset(-pillW / 2f, -pillH / 2f)
                        val corner = CornerRadius(pillH / 2f, pillH / 2f)
                        if (s.outlined) {
                            drawRoundRect(color = color, topLeft = topLeft, size = Size(pillW, pillH), cornerRadius = corner, style = Stroke(strokeWidthPx))
                        } else {
                            drawRoundRect(color = color, topLeft = topLeft, size = Size(pillW, pillH), cornerRadius = corner)
                        }
                    }
                    ShapeKind.TRIANGLE -> {
                        val path = Path().apply {
                            for (i in 0 until 3) {
                                val a = Math.toRadians((i * 120.0) - 90.0)
                                val px = (r * 1.15f * cos(a)).toFloat()
                                val py = (r * 1.15f * sin(a)).toFloat()
                                if (i == 0) moveTo(px, py) else lineTo(px, py)
                            }
                            close()
                        }
                        if (s.outlined) {
                            drawPath(path = path, color = color, style = Stroke(strokeWidthPx))
                        } else {
                            drawPath(path = path, color = color)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Modello dati immutabile per ciascun numero fluttuante disegnato su Canvas.
 */
private data class NumberParticle(
    val label: String,
    val xRatio: Float,
    val startYRatio: Float,
    val fontSizeSp: Float,
    val speedMultiplier: Int,
    val swayAmplitudeRatio: Float,
    val phase: Float,
    val baseRotation: Float
)

/**
 * Modello dati immutabile per ciascuna particella luminosa (lucciola) su Canvas.
 */
private data class GlowParticle(
    val xRatio: Float,
    val startYRatio: Float,
    val radiusDp: Float,
    val speedMultiplier: Int,
    val swayRatio: Float,
    val phase: Float,
    val maxAlpha: Float,
    val usePrimary: Boolean
)

/**
 * Modello dati immutabile per ciascuna stella a 4 punte su Canvas.
 */
private data class StarParticle(
    val xRatio: Float,
    val yRatio: Float,
    val radiusDp: Float,
    val phase: Float
)

private enum class ShapeKind {
    CIRCLE, SQUIRCLE, PILL, TRIANGLE
}

/**
 * Modello dati immutabile per ciascuna forma geometrica fluttuante su Canvas.
 */
private data class ShapeParticle(
    val kind: ShapeKind,
    val xRatio: Float,
    val startYRatio: Float,
    val radiusDp: Float,
    val speedMultiplier: Int,
    val swayRatio: Float,
    val phase: Float,
    val baseRotation: Float,
    val rotationDir: Float,
    val usePrimary: Boolean,
    val outlined: Boolean
)