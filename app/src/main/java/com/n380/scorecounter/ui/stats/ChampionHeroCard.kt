package com.n380.scorecounter.ui.stats

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.n380.scorecounter.R
import com.n380.scorecounter.ui.common.AutoResizedText

@Composable
fun ChampionHeroCard(
    bestPlayerNames: String?,
    winsCount: Int,
    // Quando è true (vista Landscape), riduce padding, raggi e dimensioni dei testi
    isCompact: Boolean = false,
    modifier: Modifier = Modifier
) {
    // Legge la densità dello schermo (conversione dp -> px) e lo zoom font impostato su Android
    val density = LocalDensity.current

    // Crea un unico "orologio" infinito sul thread grafico di Compose:
    // coordina tutte le animazioni della card senza pesare sulla CPU
    val infiniteTransition = rememberInfiniteTransition(label = "champion_hero_transition")

    // ====================================================================
    // 1. TRE ONDE ASINCRONE PER EFFETTO "RESPIRO" MESH (Material You)
    // ====================================================================
    // Usare tre cicli con durate non multiple tra loro (5.3s, 7.9s, 9.7s) fa sì che
    // le sfumature non si sovrappongano mai nello stesso punto, creando un movimento
    // pseudo-casuale, morbido e continuo su tutta la superficie della card.

    // Onda A (0f <-> 1f in 5,3 secondi): guida il respiro del colore secondario Material You
    val breathWaveA by infiniteTransition.animateFloat(
        initialValue = 0f, // Valore minimo dell'onda
        targetValue = 1f,  // Valore massimo dell'onda
        // animationSpec stabilisce "come" e "in quanto tempo" il numero cambia nel tempo
        animationSpec = infiniteRepeatable(
            // tween() calcola gradualmente tutti i valori intermedi tra initialValue e targetValue
            animation = tween(
                durationMillis = 5300,       // 5,3 secondi per ogni mezzo respiro
                easing = FastOutSlowInEasing // Accelera dolcemente al centro e rallenta ai punti di inversione
            ),
            // RepeatMode.Reverse: arrivato a 1f torna indietro verso 0f senza alcuno scatto
            repeatMode = RepeatMode.Reverse
        ),
        label = "champion_breath_wave_a"
    )

    // Onda B (0f <-> 1f in 7,9 secondi): guida il respiro del colore terziario Material You
    val breathWaveB by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 7900,       // Durata sfasata rispetto a breathWaveA per naturalità
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "champion_breath_wave_b"
    )

    // Onda C (0f <-> 1f in 9,7 secondi): modula la profondità del colore primario al centro
    val breathWaveC by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 9700,       // Ciclo ancora più lento per dare respiro all'intera card
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "champion_breath_wave_c"
    )

    // ====================================================================
    // 2. UNICO SBRILLUCCICHIO DIAGONALE SULLA CARD
    // ====================================================================

    // Scia luminosa singola che attraversa l'intera card ogni 4,8 secondi:
    // non ci sono bagliori secondari sfasati su badge o medaglia, così non appare alcun
    // secondo flash improvviso dopo il passaggio della luce principale
    val cardShimmerOffset by infiniteTransition.animateFloat(
        initialValue = -500f, // Parte fuori dal bordo sinistro per entrare dolcemente
        targetValue = 2000f,  // Esce oltre il bordo destro prima di ripartire
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 4800, // Un passaggio completo ogni 4,8 secondi
                easing = LinearEasing  // Velocità costante per tutta la traversata della luce
            ),
            // RepeatMode.Restart: appena la scia esce a destra ricomincia da sinistra
            repeatMode = RepeatMode.Restart
        ),
        label = "champion_card_shimmer"
    )

    // ====================================================================
    // 3. ANIMAZIONI DI MOVIMENTO DELLA MEDAGLIA E DEL TROFEO
    // ====================================================================

    // Levitazione verticale morbida (-1f = punto più alto, +1f = punto più basso)
    val medalFloatPhase by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 2200,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "champion_medal_float"
    )

    // Oscillazione pendolare delicata (-4,5 gradi <-> +4,5 gradi) con ciclo sfalsato (2800ms)
    val medalSwayAngle by infiniteTransition.animateFloat(
        initialValue = -4.5f,
        targetValue = 4.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 2800,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "champion_medal_sway"
    )

    // Micro-pulsazione condivisa tra la medaglia a destra e il trofeo nel badge (98% <-> 106%)
    val emblemPulse by infiniteTransition.animateFloat(
        initialValue = 0.98f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 1800,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "champion_emblem_pulse"
    )

    // ====================================================================
    // 4. TOKEN MATERIAL YOU & PROPORZIONI RESPONSIVE
    // ====================================================================

    val cardShape = RoundedCornerShape(if (isCompact) 20.dp else 22.dp)
    val badgeShape = RoundedCornerShape(if (isCompact) 10.dp else 14.dp)

    // Palette dinamica Material You del telefono:
    // Google garantisce che primaryContainer, secondaryContainer e tertiaryContainer abbiano
    // la stessa luminosità di base, mantenendo sempre leggibile il testo onPrimaryContainer
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val secondaryContainer = MaterialTheme.colorScheme.secondaryContainer
    val tertiaryContainer = MaterialTheme.colorScheme.tertiaryContainer
    val primaryAccent = MaterialTheme.colorScheme.primary
    val secondaryAccent = MaterialTheme.colorScheme.secondary
    val tertiaryAccent = MaterialTheme.colorScheme.tertiary
    val onContainerColor = MaterialTheme.colorScheme.onPrimaryContainer

    // Arricchisce leggermente i toni container con una punta (20%) dei relativi accenti:
    // rende le sfumature più vive e riconoscibili pur restando armoniche con il tema del telefono
    val secondaryMeshTone = lerp(secondaryContainer, secondaryAccent, 0.20f)
    val tertiaryMeshTone = lerp(tertiaryContainer, tertiaryAccent, 0.20f)
    val primaryMeshTone = lerp(primaryContainer, primaryAccent, 0.16f)

    // Converte l'ampiezza della levitazione da dp a pixel reali dello schermo
    val floatAmplitudePx = with(density) { (if (isCompact) 2.5.dp else 3.5.dp).toPx() }

    // coerceIn(min, max) blocca lo zoom font tra 0.90x e 1.30x così le icone restano proporzionate
    val clampedFontScale = density.fontScale.coerceIn(0.90f, 1.30f)

    // Dimensione del trofeo (EmojiEvents) nel badge, proporzionata al testo ma vincolata
    val trophyIconSize = if (isCompact) {
        (17.dp * clampedFontScale).coerceIn(15.dp, 21.dp)
    } else {
        (23.dp * clampedFontScale).coerceIn(21.dp, 28.dp)
    }

    // Bordo perimetrale sfumato che respira in sincronia con lo sfondo
    val cardBorderGradient = Brush.linearGradient(
        colors = listOf(
            onContainerColor.copy(alpha = 0.22f + breathWaveA * 0.14f),
            secondaryAccent.copy(alpha = 0.20f),
            onContainerColor.copy(alpha = 0.34f - breathWaveB * 0.12f)
        ),
        start = Offset.Zero,
        end = Offset.Infinite
    )

    // Unico sbrilluccichio diagonale sulla card
    val cardShimmerBrush = Brush.linearGradient(
        colors = listOf(
            Color.Transparent,
            Color.White.copy(alpha = 0.20f),
            Color.Transparent
        ),
        start = Offset(cardShimmerOffset, cardShimmerOffset),
        end = Offset(cardShimmerOffset + 420f, cardShimmerOffset + 420f)
    )

    // ====================================================================
    // 5. STRUTTURA VISIVA DELLA CARD
    // ====================================================================
    Card(
        modifier = modifier
            .fillMaxWidth()
            // .clip() viene applicato PRIMA di disegnare i gradienti per ritagliarli lungo gli angoli curvi
            .clip(cardShape)
            // drawWithContent disegna lo sfondo mesh vivo SOTTO i contenuti e lo shimmer SOPRA
            .drawWithContent {
                // 1) BASE SOLIDA MATERIAL YOU: garantisce copertura totale senza mai lasciare buchi
                drawRect(color = primaryContainer)

                // Raggio gigante (115% del lato lungo della card): essendo più grande della card stessa,
                // i gradienti radiali non mostrano MAI bordi circolari o fasci, ma sfumano ovunque
                val meshRadius = (maxOf(size.width, size.height) * 1.15f).coerceAtLeast(1f)

                // 2) NUVOLA DIFFUSA 1 (Colore Secondario Material You):
                // Si sposta dolcemente nella zona interna [25%..75%] mentre la sua intensità respira
                val cloud1Center = Offset(
                    x = size.width * (0.25f + breathWaveA * 0.50f),
                    y = size.height * (0.30f + breathWaveB * 0.40f)
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            secondaryMeshTone.copy(alpha = 0.42f + breathWaveA * 0.30f),
                            secondaryMeshTone.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = cloud1Center,
                        radius = meshRadius
                    )
                )

                // 3) NUVOLA DIFFUSA 2 (Colore Terziario Material You):
                // Si muove lungo una traiettoria opposta per mescolare le tinte in modo organico
                val cloud2Center = Offset(
                    x = size.width * (0.75f - breathWaveB * 0.50f),
                    y = size.height * (0.70f - breathWaveC * 0.40f)
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            tertiaryMeshTone.copy(alpha = 0.36f + breathWaveB * 0.28f),
                            tertiaryMeshTone.copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        center = cloud2Center,
                        radius = meshRadius * 0.95f
                    )
                )

                // 4) NUVOLA DIFFUSA 3 (Accento Primario Centrale):
                // Pulsa lentamente al centro dando profondità e continuità tra le altre due sfumature
                val cloud3Center = Offset(
                    x = size.width * (0.50f + (breathWaveC - 0.5f) * 0.34f),
                    y = size.height * (0.50f + (breathWaveA - 0.5f) * 0.28f)
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryMeshTone.copy(alpha = 0.34f + breathWaveC * 0.26f),
                            Color.Transparent
                        ),
                        center = cloud3Center,
                        radius = meshRadius * 0.90f
                    )
                )

                // 5) DISEGNA IL CONTENUTO (Titolo, Nome, Badge Vittorie e Medaglia)
                drawContent()

                // 6) UNICO SBRILLUCCICHIO DIAGONALE SOPRA TUTTO
                drawRect(brush = cardShimmerBrush)
            },
        // Trasparente perché lo sfondo vivo viene disegnato dentro drawWithContent
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        shape = cardShape,
        border = BorderStroke(
            width = 1.5.dp,
            brush = cardBorderGradient
        )
    ) {
        // BoxWithConstraints misura la larghezza reale (maxWidth) assegnata alla card su ogni dispositivo
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            // Applica solo il 40% dello zoom font per far crescere la medaglia in armonia col testo
            val fontBoost = 1f + (clampedFontScale - 1f) * 0.40f

            // Dimensiona la medaglia al 25% della larghezza card (22% in Landscape), vincolata con coerceIn
            val medalIconSize = if (isCompact) {
                (maxWidth * 0.22f * fontBoost).coerceIn(52.dp, 68.dp)
            } else {
                (maxWidth * 0.25f * fontBoost).coerceIn(78.dp, 104.dp)
            }

            // Contenitore leggermente più largo dell'icona per assorbire levitazione e rotazione senza tagli
            val medalSlotSize = medalIconSize + (if (isCompact) 8.dp else 10.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        vertical = if (isCompact) 14.dp else 20.dp,
                        horizontal = if (isCompact) 14.dp else 20.dp
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        // weight(1f) assegna alla colonna testi tutto lo spazio libero a sinistra
                        .weight(1f)
                        .padding(end = if (isCompact) 10.dp else 14.dp)
                ) {
                    AutoResizedText(
                        text = stringResource(R.string.titolo_campione_assoluto),
                        style = if (isCompact) {
                            MaterialTheme.typography.labelMedium
                        } else {
                            MaterialTheme.typography.titleSmall
                        },
                        color = onContainerColor.copy(alpha = 0.88f),
                        fontWeight = FontWeight.ExtraBold
                    )

                    AutoResizedText(
                        text = bestPlayerNames ?: stringResource(R.string.nessuno),
                        style = if (isCompact) {
                            MaterialTheme.typography.headlineMedium
                        } else {
                            MaterialTheme.typography.displayMedium
                        },
                        fontWeight = FontWeight.Black,
                        color = onContainerColor,
                        modifier = Modifier.padding(vertical = if (isCompact) 2.dp else 4.dp)
                    )

                    // Pillola ad alto contrasto: inverte sfondo e testo per staccare nettamente dal fondo
                    Surface(
                        modifier = Modifier.padding(top = if (isCompact) 6.dp else 10.dp),
                        shape = badgeShape,
                        color = onContainerColor,
                        shadowElevation = if (isCompact) 3.dp else 4.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = if (isCompact) 10.dp else 14.dp,
                                vertical = if (isCompact) 5.dp else 8.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = primaryContainer,
                                modifier = Modifier
                                    .size(trophyIconSize)
                                    .padding(end = if (isCompact) 4.dp else 6.dp)
                                    // graphicsLayer applica lo zoom direttamente sulla GPU senza ricalcolare il layout
                                    .graphicsLayer {
                                        scaleX = emblemPulse
                                        scaleY = emblemPulse
                                    }
                            )
                            Text(
                                text = stringResource(R.string.label_vittorie, winsCount),
                                // "tnum" (tabular numbers) assegna a ogni cifra la stessa larghezza evitando vibrazioni
                                style = (if (isCompact) {
                                    MaterialTheme.typography.labelSmall
                                } else {
                                    MaterialTheme.typography.labelLarge
                                }).copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.ExtraBold,
                                color = primaryContainer,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // Spazio fisso riservato alla medaglia per mantenere stabile la colonna testi a sinistra
                Box(
                    modifier = Modifier.size(medalSlotSize),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.WorkspacePremium,
                        contentDescription = null,
                        tint = onContainerColor,
                        modifier = Modifier
                            .size(medalIconSize)
                            // graphicsLayer esegue spostamento, rotazione e zoom sulla GPU a 120 FPS
                            .graphicsLayer {
                                translationY = medalFloatPhase * floatAmplitudePx // Sposta su e giù in pixel
                                rotationZ = medalSwayAngle                       // Ruota sull'asse Z in gradi
                                scaleX = emblemPulse                             // Scala orizzontale
                                scaleY = emblemPulse                             // Scala verticale
                            }
                    )
                }
            }
        }
    }
}