package com.n380.scorecounter.ui.counter

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape

// ---> IMPORT PER ANIMAZIONI E SHIMMER <---
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.zIndex
import com.n380.scorecounter.R
import com.n380.scorecounter.model.Player
import com.n380.scorecounter.ui.common.AutoResizedText
import com.n380.scorecounter.viewmodel.MatchViewModel

/**
 * ====================================================================
 * COMPONENTE: PlayerAtTableCard (Stile Material You Accent)
 * ====================================================================
 * Questa card viene usata nella schermata di Creazione Sfida.
 * Presenta uno sfondo neutro e una "Accent Bar" laterale che
 * mostra il colore del giocatore, per un design minimale e pulito.
 * ====================================================================
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlayerAtTableCard(
    player: Player,
    isFirst: Boolean, // Serve per disabilitare la freccia "Su" se è il primo
    isLast: Boolean,  // Serve per disabilitare la freccia "Giù" se è l'ultimo
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    //onColorChange: (Int) -> Unit
) {
    var haptic =
        LocalHapticFeedback.current //QUESTA VARIABILE DA PROBLEMI, LO DEVO RISOLVERE ALTRIMENTI MI RITROIVO DELLE VIBRAZIONI DOPPIE
    var showColorPalette by remember { mutableStateOf(false) }

    // Trasforma il colore salvato (Int) in un colore grafico (Color)
    val playerColor = Color(player.color)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        /*combinedClickable gestisce il tocco lungo sulla card per aprire la tavolozza dei colori
            .combinedClickable(
                onClick = {
                    showColorPalette = true
                }
            ),*/
        // ---> Sfondo Colorato Trasparente (Tonal Surface) <---
        // Prendiamo il colore del giocatore e lo rendiamo trasparente al 12% (0.12f)
        // Questo crea un "bagliore" del colore del giocatore molto elegante.
        colors = CardDefaults.cardColors(
            containerColor = playerColor.copy(alpha = 0.30f)
        ),

        // ---> Bordo coordinato <---
        // Anche il bordo lo facciamo del colore del giocatore ma un po' più visibile (20%)
        border = BorderStroke(1.dp, playerColor.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        // La riga principale che contiene tutto
        Row(
            modifier = Modifier.fillMaxWidth().height(64.dp), // Altezza fissa per coerenza
            verticalAlignment = Alignment.CenterVertically
        ) {

            // ---> IL BORDO LATERALE DI ACCENTO <---
            // Questo è il rettangolo colorato a sinistra (L'Accent Bar).
            // Lo ritagliamo (clip) in modo che segua la curva della Card, ma solo sul lato sinistro!
            Box(
                modifier = Modifier
                    .width(12.dp) // Spessore della barra laterale
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp))
                    .background(playerColor) // Colore puro del giocatore
            )

            // Il resto dei controlli (Frecce, Nome, Bottoni)
            // padding 12.dp per aggiungere un margine bilanciato tra la barra colorata di accento e i pulsanti delle frecce
            Row(
                modifier = Modifier.fillMaxSize().padding(start = 12.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. FRECCE SU/GIU STILIZZATE (Surface con bordo arrotondato e coerenza M3)
                // 🧠 SPIEGAZIONE DIDATTICA:
                // Sostituiamo i semplici IconButton nudi con componenti `Surface` interattivi dotati di:
                // - `RoundedCornerShape(8.dp)`: Stondatura coerente con il design system dell'app.
                // - `background`: Superficie traslucida per fondersi armoniosamente con il colore della card.
                // - `border`: Sottile bordo per evidenziare la cliccabilità dei pulsanti di riordinamento.
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            onMoveUp()
                        },
                        enabled = !isFirst,
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowUp,
                                contentDescription = "Sposta su",
                                tint = if (isFirst) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f) else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            onMoveDown()
                        },
                        enabled = !isLast,
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = "Sposta giù",
                                tint = if (isLast) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f) else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // 2. IL NOME DEL GIOCATORE
                AutoResizedText(
                    text = player.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    // padding 12.dp per aggiungere un margine di distanziamento simmetrico tra il nome e i pulsanti
                    modifier = Modifier.weight(1f).padding(start = 12.dp, end = 12.dp)
                )

                // ==========================================================
                // BOTTONI DISTINTI E ARMONIOSI
                // ==========================================================
                // Usiamo 'horizontalArrangement' per staccare nettamente le due azioni
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    // 3. TASTO MODIFICA (Matita)
                    // 🧠 LEZIONE DI GEOMETRIA UI (I Raggi Concentrici):
                    // Se il contenitore padre (La Card) ha una stondatura di 16.dp,
                    // i bottoni interni devono avere una stondatura leggermente inferiore
                    // (in questo caso 12.dp) per risultare armoniosi e paralleli all'occhio umano.
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp) // 🧠 DESIGN CHANGE: Aumentata dimensione da 42 a 48 per facilità di tocco
                            .clip(RoundedCornerShape(12.dp)) // Forma del bottone interno
                            // ---> IL SEGRETO DEL COLORE UNIVERSALE <---
                            // Usiamo il colore di superficie (Bianco/Nero a seconda del tema)
                            // rendendolo leggermente traslucido (Alpha 70%). Questo fa sì che
                            // il bottone sia leggibile e bellissimo QUALUNQUE sia il colore del giocatore sotto!
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onEdit()
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Modifica",
                            tint = MaterialTheme.colorScheme.primary, // Icona primario per azione costruttiva
                            modifier = Modifier.size(24.dp)// (misura standard Material) per proporzionarla al nuovo riquadro.
                        )
                    }

                    // 4. TASTO ELIMINA (Cestino)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp) // 🧠 DESIGN CHANGE: Aumentata dimensione da 42 a 48 per facilità di tocco
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                // Nessun haptic qui, perché la logica onRemove ha già la sua Snackbar di allerta
                                onRemove()
                            }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Elimina",
                            tint = MaterialTheme.colorScheme.error, // Icona rossa per azione distruttiva
                            modifier = Modifier.size(24.dp)// (misura standard Material) per proporzionarla al nuovo riquadro.
                        )
                    }
                }
            }
        }
    }
}

/**
 * ====================================================================
 * METRICHE CARD ESPANSA: Scala Proporzionale Adattiva
 * ====================================================================
 * Raggruppa i valori dimensionali dinamici per pulsanti, icone,
 * spessore accent bar e tipografia in base alle dimensioni reali assegnate alla card.
 * ====================================================================
 */
private data class ExpandedCardMetrics(
    val buttonWidth: Dp,
    val buttonHeight: Dp,
    val iconSize: Dp,
    val buttonCorner: Dp,
    val accentWidth: Dp,
    val nameStyle: TextStyle,
    val baseScoreFontSize: TextUnit
)

/**
 * Restituisce la lista giocatori nell'ordine di visualizzazione corrente:
 * ordinata dinamicamente per punteggio (e timestamp di aggiornamento a parità)
 * se `dynamicLeaderboardSorting` è attivo, altrimenti nell'ordine di inserimento.
 */
fun getDisplayedLeaderboardPlayers(viewModel: MatchViewModel): List<Player> {
    return if (viewModel.dynamicLeaderboardSorting) {
        viewModel.players.sortedWith(
            if (viewModel.isLowestScoreWins) {
                compareBy<Player> { it.score }
                    .thenByDescending { it.lastScoreUpdateTime }
            } else {
                compareByDescending<Player> { it.score }
                    .thenByDescending { it.lastScoreUpdateTime }
            }
        )
    } else {
        viewModel.players.toList()
    }
}

/**
 * ====================================================================
 * COMPONENTE: PlayerScoreCard (Stile Material You Accent)
 * ====================================================================
 * Questa card viene usata nella schermata della Sfida in corso.
 * Supporta una DOPPIA MODALITÀ ADATTIVA basata sullo spazio reale misurato:
 * - MODALITÀ ESPANSA (altezza assegnata >= 110.dp e larghezza >= 170.dp):
 *   Layout verticale arioso con nome in alto a sinistra, comandi ergonomici
 *   centrati e punteggio gigante in rilievo (ideale anche per griglie tablet multi-colonna).
 * - MODALITÀ COMPATTA (altezza assegnata < 110.dp o spazio ristretto):
 *   Layout su singola riga ad alta densità informativa che scala comunque
 *   pulsanti e testo in base all'altezza reale ricevuta (es. 5-8 giocatori su smartphone),
 *   riempiendo tutto lo spazio disponibile senza lasciare vuoti.
 * ====================================================================
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlayerScoreCard(
    player: Player,
    isLeader: Boolean = false,
    isRaffleHighlighted: Boolean = false,
    showStartBadge: Boolean = false,
    isScoreButtonsEnabled: Boolean = true,
    isReorderInputLocked: Boolean = false,
    positiveStep: Int = 10,
    negativeStep: Int = 5,
    totalPlayers: Int = 0,
    isExpandedMode: Boolean? = null,
    allowNegativeScores: Boolean = true,
    modifier: Modifier = Modifier,
    onScoreChange: (Int) -> Unit,
    onScoreClick: () -> Unit,
    onCardClick: (() -> Unit)? = null
) {
    // Estraiamo i motori di vibrazione e il colore originale del giocatore
    val haptic = LocalHapticFeedback.current
    val playerColor = Color(player.color)

    // 🧠 ANIMAZIONE SCALA SORTEGGIO ("ROULETTE"):
    // Quando la card viene illuminata durante la roulette del sorteggio casuale,
    // pulsa visivamente aumentando la propria scala al 103% (1.03f) tramite animateFloatAsState.
    val raffleScale by animateFloatAsState(
        targetValue = if (isRaffleHighlighted) 1.03f else 1.0f,
        animationSpec = tween(durationMillis = 120),
        label = "raffleScaleAnimation"
    )

    // 🧠 MISURAZIONE DINAMICA E RESPONSIVE DEI DPI DEL DISPOSITIVO
    // Utilizziamo `BoxWithConstraints` per misurare la larghezza e l'altezza assegnate alla card
    // sia nei layout verticali che nelle griglie orizzontali a colonne.
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val availableWidth = maxWidth
        val availableHeight = maxHeight
        val configuration = LocalConfiguration.current
        val fontScale = configuration.fontScale

        // 🧠 RILEVAZIONE ALTEZZA VINCOLATA:
        // Rileviamo se l'altezza assegnata alla card è finita/vincolata (es. tramite Modifier.weight(1f))
        val hasBoundedHeight = availableHeight < Dp.Infinity

        // 🧠 LOGICA ADATTIVA PURAMENTE GEOMETRICA (OTTIMIZZATA ANCHE PER GRIGLIE TABLET):
        // Abbassiamo la soglia minima di larghezza da 240.dp a 170.dp mantenendo l'altezza >= 110.dp:
        // - Su smartphone non cambia nulla (in portrait le card sono larghe >= 330.dp; in landscape con 5-8 giocatori
        //   l'altezza scende sotto 110.dp mantenendo il layout compatto orizzontale).
        // - Su tablet in landscape con 6, 7, 8+ giocatori su 3-4 colonne (larghezza ~200-235.dp e altezza ~170-360.dp),
        //   si attiva la modalità espansa evitando che il nome del giocatore venga schiacciato tra i tasti '-' e '+'!
        val canFitExpanded = availableWidth >= 170.dp && (!hasBoundedHeight || availableHeight >= 110.dp)
        val resolvedExpandedMode = (isExpandedMode ?: (hasBoundedHeight && canFitExpanded)) && canFitExpanded
        val isCompact = !resolvedExpandedMode

        // ====================================================================
        // 📏 MISURE E TOKEN DI DESIGN SCALABILI PER IL LAYOUT COMPATTO
        // ====================================================================
        // Scaliamo proporzionalmente i pulsanti in base all'altezza reale ricevuta dalla card
        // (es. 5 giocatori su smartphone ricevono ~95-105.dp, 6 giocatori ~82.dp, 8 giocatori ~58.dp).
        val buttonSize = when {
            !hasBoundedHeight -> 44.dp
            availableHeight >= 96.dp -> 54.dp
            availableHeight >= 82.dp -> 48.dp
            availableHeight >= 68.dp -> 44.dp
            else -> 38.dp
        }
        val iconSize = when {
            !hasBoundedHeight -> 22.dp
            availableHeight >= 96.dp -> 26.dp
            availableHeight >= 82.dp -> 24.dp
            availableHeight >= 68.dp -> 22.dp
            else -> 18.dp
        }
        val scoreBoxWidth = when {
            !hasBoundedHeight -> 50.dp
            availableHeight >= 96.dp -> 64.dp
            availableHeight >= 82.dp -> 58.dp
            availableHeight >= 68.dp -> 50.dp
            else -> 44.dp
        }
        val accentWidth = when {
            hasBoundedHeight && availableHeight >= 96.dp -> 10.dp
            isCompact -> 8.dp
            else -> 10.dp
        }
        val horizontalPadding = if (availableWidth < 280.dp) 10.dp else 12.dp
        val verticalPadding = when {
            hasBoundedHeight && availableHeight < 68.dp -> 5.dp
            isCompact -> 8.dp
            else -> 12.dp
        }

        // ====================================================================
        // 🎨 SCALA PROPORZIONALE ADATTIVA PER LA MODALITÀ ESPANSA
        // ====================================================================
        // 🧠 RISOLUZIONE PROBLEMA SPATIALE & ERGONOMICO (GEOMETRIA REALE):
        // Le dimensioni dei controlli dipendono esclusivamente dall'altezza e larghezza effettiva
        // della card (non da soglie fisse sul numero di giocatori), adattandosi automaticamente
        // a smartphone portrait, smartphone landscape e tablet multi-colonna:
        // - TIER 3 (h >= 190dp): Pulsanti squircle (86x74dp), icone 34dp, punteggio base 56sp
        // - TIER 2 (h in 135..189dp): Pulsanti medi (80x64dp), icone 30dp, punteggio base 48sp
        // - TIER 1 (h in 110..134dp): Pulsanti compatti (74x52dp), icone 26dp, punteggio base 38sp
        val rawExpandedMetrics = when {
            !hasBoundedHeight || availableHeight >= 190.dp -> ExpandedCardMetrics(
                buttonWidth = 86.dp,
                buttonHeight = 74.dp,
                iconSize = 34.dp,
                buttonCorner = 20.dp,
                accentWidth = 12.dp,
                nameStyle = when {
                    fontScale > 1.15f -> MaterialTheme.typography.headlineSmall
                    else -> MaterialTheme.typography.headlineMedium
                },
                baseScoreFontSize = 56.sp
            )
            availableHeight >= 135.dp -> ExpandedCardMetrics(
                buttonWidth = 80.dp,
                buttonHeight = 64.dp,
                iconSize = 30.dp,
                buttonCorner = 18.dp,
                accentWidth = 10.dp,
                nameStyle = when {
                    fontScale > 1.15f -> MaterialTheme.typography.titleLarge
                    else -> MaterialTheme.typography.headlineSmall
                },
                baseScoreFontSize = 48.sp
            )
            else -> ExpandedCardMetrics(
                buttonWidth = 74.dp,
                buttonHeight = 52.dp,
                iconSize = 26.dp,
                buttonCorner = 16.dp,
                accentWidth = 8.dp,
                nameStyle = when {
                    fontScale > 1.15f -> MaterialTheme.typography.titleMedium
                    else -> MaterialTheme.typography.titleLarge
                },
                baseScoreFontSize = 38.sp
            )
        }

        // 🧠 SALVAGUARDIA LARGHEZZA PER GRIGLIE TABLET A 3-4 COLONNE:
        // Riserva sempre almeno 64.dp al punteggio centrale affinché cifre multiple restino ben leggibili
        // e scala la larghezza dei pulsanti (fino a un minimo di 48.dp) sulle colonne più strette.
        val maxSafeButtonWidth = ((availableWidth - rawExpandedMetrics.accentWidth - (horizontalPadding * 2) - 64.dp) / 2f)
            .coerceAtLeast(48.dp)
        val expandedMetrics = rawExpandedMetrics.copy(
            buttonWidth = rawExpandedMetrics.buttonWidth.coerceAtMost(maxSafeButtonWidth)
        )

        // Lo spessore dell'Accent Bar laterale si adatta alla scala attiva
        val actualAccentWidth = if (resolvedExpandedMode) expandedMetrics.accentWidth else accentWidth

        Card(
            // 🧠 GESTIONE DIMENSIONE FISICA & APPLICAZIONE SCALA SORTEGGIO:
            // Appliciamo graphicsLayer { scaleX = raffleScale; scaleY = raffleScale } per la pulsazione della card estratta.
            // Integriamo inoltre .clickable per consentire al tocco dell'utente di disattivare l'evidenziazione.
            modifier = (if (hasBoundedHeight) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            })
                .graphicsLayer {
                    scaleX = raffleScale
                    scaleY = raffleScale
                }
                .clickable(enabled = onCardClick != null) { onCardClick?.invoke() },

            // Lo sfondo della card prende il colore del giocatore sbiadito al 30% (Effetto Vetro/Pastello)
            colors = CardDefaults.cardColors(containerColor = playerColor.copy(alpha = 0.30f)),

            // ----------------------------------------
            // Assegnazione Dinamica Bordo con "when"
            // ----------------------------------------
            // 1. Se la card è illuminata dal sorteggio, evidenzia con un bordo spesso (4.dp) del colore primario del tema.
            // 2. Se è in testa (isLeader), evidenzia col bordo spesso (4.dp) del colore puro del giocatore (regole classifica intatte!).
            // 3. Altrimenti mantiene il bordo sottile predefinito (1.dp) semi-trasparente.
            border = when {
                isRaffleHighlighted -> BorderStroke(4.dp, MaterialTheme.colorScheme.primary)
                isLeader -> BorderStroke(4.dp, playerColor)
                else -> BorderStroke(1.dp, playerColor.copy(alpha = 0.5f))
            },

            // Arrotondiamo gli angoli della card a 20 pixel di densità
            shape = RoundedCornerShape(20.dp)
        ) {
            Row(
                modifier = if (hasBoundedHeight) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                },
                verticalAlignment = Alignment.CenterVertically
            ) {

                // ---> IL BORDO LATERALE DI ACCENTO <---
                // Si allinea allo spessore dinamico per mantenere proporzioni perfette con la card
                Box(
                    modifier = Modifier
                        .width(actualAccentWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                        .background(playerColor)
                )

                // 🧠 SWITCH LOGICO DI RENDERING: MODALITÀ ESPANSA vs COMPATTA
                if (resolvedExpandedMode) {
                    ExpandedScoreCardContent(
                        player = player,
                        isCompact = isCompact,
                        availableHeight = availableHeight,
                        showStartBadge = showStartBadge,
                        isScoreButtonsEnabled = isScoreButtonsEnabled,
                        isReorderInputLocked = isReorderInputLocked,
                        horizontalPadding = horizontalPadding,
                        buttonWidth = expandedMetrics.buttonWidth,
                        buttonHeight = expandedMetrics.buttonHeight,
                        buttonCorner = expandedMetrics.buttonCorner,
                        iconSize = expandedMetrics.iconSize,
                        nameStyle = expandedMetrics.nameStyle,
                        baseScoreFontSize = expandedMetrics.baseScoreFontSize,
                        positiveStep = positiveStep,
                        negativeStep = negativeStep,
                        haptic = haptic,
                        allowNegativeScores = allowNegativeScores,
                        onScoreChange = onScoreChange,
                        onScoreClick = onScoreClick
                    )
                } else {
                    CompactScoreCardContent(
                        player = player,
                        isCompact = isCompact,
                        showStartBadge = showStartBadge,
                        isScoreButtonsEnabled = isScoreButtonsEnabled,
                        isReorderInputLocked = isReorderInputLocked,
                        hasBoundedHeight = hasBoundedHeight,
                        availableHeight = availableHeight,
                        fontScale = fontScale,
                        horizontalPadding = horizontalPadding,
                        verticalPadding = verticalPadding,
                        buttonSize = buttonSize,
                        iconSize = iconSize,
                        scoreBoxWidth = scoreBoxWidth,
                        positiveStep = positiveStep,
                        negativeStep = negativeStep,
                        haptic = haptic,
                        allowNegativeScores = allowNegativeScores,
                        onScoreChange = onScoreChange,
                        onScoreClick = onScoreClick
                    )
                }
            }
        }
    }
}

/**
 * ====================================================================
 * SUB-COMPONENTE: ExpandedScoreCardContent (Design Material 3 Expressive)
 * ====================================================================
 * Layout verticale arioso per la modalità espansa (altezza >= 110.dp).
 * Dispone:
 * 1. Nome giocatore in alto a sinistra con font ingrandito e dinamico
 *    per maggiore bilanciamento visivo con le dimensioni della card.
 * 2. Riga gamepad con pulsanti (+/-) e punteggio centrale che scalano proporzionalmente
 *    in base all'altezza della card, centrati verticalmente nello spazio restante
 *    tramite Box(Modifier.weight(1f)).
 * ====================================================================
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExpandedScoreCardContent(
    player: Player,
    isCompact: Boolean,
    availableHeight: Dp = Dp.Infinity,
    showStartBadge: Boolean = false,
    isScoreButtonsEnabled: Boolean = true,
    isReorderInputLocked: Boolean = false,
    horizontalPadding: Dp,
    buttonWidth: Dp,
    buttonHeight: Dp,
    buttonCorner: Dp,
    iconSize: Dp,
    nameStyle: TextStyle,
    baseScoreFontSize: TextUnit,
    positiveStep: Int,
    negativeStep: Int,
    haptic: HapticFeedback,
    allowNegativeScores: Boolean = true,
    onScoreChange: (Int) -> Unit,
    onScoreClick: () -> Unit
) {
    val buttonShape = RoundedCornerShape(buttonCorner)
    // 🧠 RESPIRO VERTICALE SU TABLET:
    // Quando la card dispone di un'altezza generosa (>= 220.dp, tipico dei tablet),
    // aumentiamo leggermente il padding superiore/inferiore per incorniciare meglio il nome.
    val verticalContentPadding = when {
        availableHeight < Dp.Infinity && availableHeight >= 220.dp -> 16.dp
        isCompact -> 10.dp
        else -> 12.dp
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = horizontalPadding,
                end = horizontalPadding,
                top = verticalContentPadding,
                bottom = verticalContentPadding
            )
    ) {
        // ---> 1. NOME DEL GIOCATORE (In alto a sinistra, proporzionato e leggibile) <---
        // Utilizziamo nameStyle calcolato dinamicamente e AutoResizedText per scalare
        // automaticamente se il nome è molto lungo, evitando overflow o a capo sgradevoli.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AutoResizedText(
                text = player.name,
                style = nameStyle,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f, fill = false)
            )

            // 🧠 BADGE "INIZIA!": Visualizzato affiancato al nome del primo giocatore estratto dal turno
            if (showStartBadge) {
                Spacer(modifier = Modifier.width(8.dp))
                StartPlayerBadge()
            }
        }

        // ---> 2. FASCIA PRINCIPALE: CONTROLLI GAMEPAD E PUNTEGGIO ADATTIVI <---
        // 🧠 CENTRATURA VERTICALE ARMONICA:
        // Box con weight(1f) garantisce che i pulsanti e il punteggio rimangano
        // sempre al centro dell'area vitale della card, mentre la loro scala aumentata
        // garantisce un perfetto equilibrio visivo ed ergonomico.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // PULSANTE MENO (Dinamico e proporzionato all'altezza della card)
                // 🧠 CORREZIONE VIVIDIZZA COLORE (TABLET & SMARTPHONE):
                // Usiamo 'MaterialTheme.colorScheme.error' e 'onError' (colore solido e saturo) al posto di 'errorContainer'
                // per evitare che il pulsante appaia sbiadito/grigio quando sovrapposto allo sfondo della card.
                // 🧠 SOGLIA PUNTEGGI NEGATIVI E BLOCCO RIORDINO:
                // - Se allowNegativeScores è false e il punteggio è <= 0, il pulsante meno viene disattivato anche visivamente.
                // - Se isReorderInputLocked è true (~300 ms durante uno scambio di classifica), disabilitiamo i controlli
                //   funzionalmente senza sfarfallii visivi per impedire tocchi accidentali sulla card sbagliata.
                val isControlsInteractive = isScoreButtonsEnabled && !isReorderInputLocked
                val canDecrease = allowNegativeScores || player.score > 0
                val isMinusButtonEnabled = isScoreButtonsEnabled && canDecrease
                val isMinusClickEnabled = isControlsInteractive && canDecrease
                Box(
                    modifier = Modifier
                        .width(buttonWidth)
                        .height(buttonHeight)
                        .clip(buttonShape)
                        .background(
                            when {
                                !isScoreButtonsEnabled -> MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                                !isMinusButtonEnabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                else -> MaterialTheme.colorScheme.error
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = if (isMinusButtonEnabled) MaterialTheme.colorScheme.onError.copy(alpha = 0.3f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                            shape = buttonShape
                        )
                        .combinedClickable(
                            enabled = isMinusClickEnabled,
                            onClick = {
                                onScoreChange(-1)
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onScoreChange(-negativeStep)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = "Diminuisci",
                        tint = if (isMinusButtonEnabled) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
                        modifier = Modifier.size(iconSize)
                    )
                }

                // PUNTEGGIO CENTRALE (Dinamico, enfatico, perfettamente centrato e protetto da troncamenti)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                        .clickable(enabled = isControlsInteractive) { onScoreClick() }
                ) {
                    AnimatedContent(
                        targetState = player.score,
                        modifier = Modifier.fillMaxWidth(),
                        transitionSpec = {
                            if (targetState > initialState) {
                                (slideInVertically(animationSpec = tween(300)) { height -> height } + fadeIn(
                                    animationSpec = tween(300)
                                )) togetherWith
                                        (slideOutVertically(animationSpec = tween(300)) { height -> -height } + fadeOut(
                                            animationSpec = tween(300)
                                        ))
                            } else {
                                (slideInVertically(animationSpec = tween(300)) { height -> -height } + fadeIn(
                                    animationSpec = tween(300)
                                )) togetherWith
                                        (slideOutVertically(animationSpec = tween(300)) { height -> height } + fadeOut(
                                            animationSpec = tween(300)
                                        ))
                            }
                        },
                        label = "ScoreAnimationExpanded"
                    ) { animatedScore ->
                        val scoreText = animatedScore.toString()
                        // 🧠 RIDUZIONE PROPORZIONALE PREVENTIVA DEL FONT:
                        // Calcoliamo la dimensione iniziale in base al numero di caratteri (gestendo valori negativi o 3+ cifre).
                        val targetFontSize = when {
                            scoreText.length <= 2 -> baseScoreFontSize
                            scoreText.length == 3 -> (baseScoreFontSize.value * 0.72f).sp
                            scoreText.length == 4 -> (baseScoreFontSize.value * 0.55f).sp
                            else -> (baseScoreFontSize.value * 0.42f).sp
                        }

                        // 🧠 PROTEZIONE ANTI-TRONCAMENTO (AutoResizedText):
                        // Se anche con la riduzione preventiva il testo supera la larghezza disponibile
                        // (es. display stretti o accessibility font scale alto), AutoResizedText riduce il font
                        // in modo reattivo garantendo che NESSUNA cifra venga mai tagliata!
                        AutoResizedText(
                            text = scoreText,
                            style = TextStyle(
                                fontSize = targetFontSize,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center
                            ),
                            color = if (player.isOnFire) Color(0xFFF3AF38) else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // PULSANTE PIÙ (Dinamico e proporzionato all'altezza della card)
                // 🧠 CORREZIONE VIVIDIZZA COLORE (TABLET & SMARTPHONE):
                // Usiamo 'MaterialTheme.colorScheme.primary' e 'onPrimary' (colore solido e saturo) al posto di 'primaryContainer'
                // per evitare che il pulsante appaia sbiadito/grigio quando sovrapposto allo sfondo della card.
                // 🧠 BLOCCO DURANTE SORTEGGIO / RIORDINO: enabled = isControlsInteractive disabilita la pressione (singola e prolungata)!
                Box(
                    modifier = Modifier
                        .width(buttonWidth)
                        .height(buttonHeight)
                        .clip(buttonShape)
                        .background(if (isScoreButtonsEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.3f),
                            shape = buttonShape
                        )
                        .combinedClickable(
                            enabled = isControlsInteractive,
                            onClick = {
                                onScoreChange(1)
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onScoreChange(positiveStep)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Aumenta",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
        }
    }
}

/**
 * ====================================================================
 * SUB-COMPONENTE: CompactScoreCardContent (Layout Compatto Adattivo)
 * ====================================================================
 * Layout orizzontale a riga singola quando l'altezza disponibile per card è < 110.dp.
 * Scala pulsanti, font e padding in base all'altezza reale assegnata alla card
 * per riempire armoniosamente lo spazio disponibile senza vuoti inferiori.
 * ====================================================================
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CompactScoreCardContent(
    player: Player,
    isCompact: Boolean,
    showStartBadge: Boolean = false,
    isScoreButtonsEnabled: Boolean = true,
    isReorderInputLocked: Boolean = false,
    hasBoundedHeight: Boolean = false,
    availableHeight: Dp = Dp.Infinity,
    fontScale: Float,
    horizontalPadding: Dp,
    verticalPadding: Dp,
    buttonSize: Dp,
    iconSize: Dp,
    scoreBoxWidth: Dp,
    positiveStep: Int,
    negativeStep: Int,
    haptic: HapticFeedback,
    allowNegativeScores: Boolean = true,
    onScoreChange: (Int) -> Unit,
    onScoreClick: () -> Unit
) {
    Row(
        modifier = if (hasBoundedHeight) {
            Modifier
                .fillMaxSize()
                .padding(horizontal = horizontalPadding, vertical = verticalPadding)
        } else {
            Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding, vertical = verticalPadding)
        },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. BLOCCO NOME E BADGE INIZIA
        // padding 8.dp per garantire un distanziamento minimo prima dei controlli del punteggio
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        ) {
            val nameStyle = when {
                hasBoundedHeight && availableHeight >= 96.dp && fontScale <= 1.15f -> MaterialTheme.typography.headlineSmall
                hasBoundedHeight && availableHeight >= 82.dp -> MaterialTheme.typography.titleLarge
                isCompact || fontScale > 1.15f -> MaterialTheme.typography.titleMedium
                else -> MaterialTheme.typography.titleLarge
            }

            AutoResizedText(
                text = player.name,
                style = nameStyle,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f, fill = false)
            )

            // 🧠 BADGE "INIZIA!": Visualizzato affiancato al nome del primo giocatore estratto dal sorteggio
            if (showStartBadge) {
                Spacer(modifier = Modifier.width(6.dp))
                StartPlayerBadge()
            }
        }

        // 2. BLOCCO CONTROLLI ANCORATO E OMOGENEO
        Row(verticalAlignment = Alignment.CenterVertically) {

            // PULSANTE MENO (Ancorato)
            // 🧠 SOGLIA PUNTEGGI NEGATIVI E BLOCCO RIORDINO:
            // - Se allowNegativeScores è false e il punteggio è <= 0, il pulsante meno viene disattivato anche visivamente.
            // - Se isReorderInputLocked è true (~300 ms durante lo scambio), disattiva il click senza sfarfallii.
            val isControlsInteractive = isScoreButtonsEnabled && !isReorderInputLocked
            val canDecrease = allowNegativeScores || player.score > 0
            val isMinusButtonEnabled = isScoreButtonsEnabled && canDecrease
            val isMinusClickEnabled = isControlsInteractive && canDecrease
            val buttonCorner = if (buttonSize >= 50.dp) 14.dp else 12.dp
            Box(
                modifier = Modifier
                    .size(buttonSize)
                    .clip(RoundedCornerShape(buttonCorner))
                    .background(
                        when {
                            !isScoreButtonsEnabled -> MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                            !isMinusButtonEnabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            else -> MaterialTheme.colorScheme.error
                        }
                    )
                    .border(
                        width = 1.dp,
                        color = if (isMinusButtonEnabled) MaterialTheme.colorScheme.onError.copy(alpha = 0.3f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(buttonCorner)
                    )
                    .combinedClickable(
                        enabled = isMinusClickEnabled,
                        onClick = {
                            onScoreChange(-1)
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onScoreChange(-negativeStep)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = "Diminuisci",
                    tint = if (isMinusButtonEnabled) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
                    modifier = Modifier.size(iconSize)
                )
            }

            // ---> PUNTEGGIO CON ANCORAGGIO FISSO (Zero Spostamenti e Auto-Resize) <---
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(scoreBoxWidth)
                    .padding(horizontal = 2.dp)
                    .clickable(enabled = isControlsInteractive) { onScoreClick() }
            ) {
                AnimatedContent(
                    targetState = player.score,
                    modifier = Modifier.fillMaxWidth(),
                    transitionSpec = {
                        if (targetState > initialState) {
                            (slideInVertically(animationSpec = tween(300)) { height -> height } + fadeIn(
                                animationSpec = tween(300)
                            )) togetherWith
                                    (slideOutVertically(animationSpec = tween(300)) { height -> -height } + fadeOut(
                                        animationSpec = tween(300)
                                    ))
                        } else {
                            (slideInVertically(animationSpec = tween(300)) { height -> -height } + fadeIn(
                                animationSpec = tween(300)
                            )) togetherWith
                                    (slideOutVertically(animationSpec = tween(300)) { height -> height } + fadeOut(
                                        animationSpec = tween(300)
                                    ))
                        }
                    },
                    label = "ScoreAnimation"
                ) { animatedScore ->
                    val scoreText = animatedScore.toString()
                    val scoreStyle = when {
                        hasBoundedHeight && availableHeight >= 96.dp -> when {
                            scoreText.length <= 2 -> MaterialTheme.typography.headlineLarge
                            scoreText.length == 3 -> MaterialTheme.typography.headlineSmall
                            else -> MaterialTheme.typography.titleMedium
                        }
                        hasBoundedHeight && availableHeight >= 82.dp -> when {
                            scoreText.length <= 2 -> MaterialTheme.typography.headlineMedium
                            scoreText.length == 3 -> MaterialTheme.typography.titleLarge
                            else -> MaterialTheme.typography.titleMedium
                        }
                        isCompact || fontScale > 1.15f -> when {
                            scoreText.length <= 2 -> MaterialTheme.typography.titleLarge
                            scoreText.length == 3 -> MaterialTheme.typography.titleMedium
                            else -> MaterialTheme.typography.bodyMedium
                        }
                        else -> when {
                            scoreText.length <= 2 -> MaterialTheme.typography.headlineMedium
                            scoreText.length == 3 -> MaterialTheme.typography.titleLarge
                            else -> MaterialTheme.typography.titleMedium
                        }
                    }

                    AutoResizedText(
                        text = scoreText,
                        style = scoreStyle.copy(textAlign = TextAlign.Center),
                        fontWeight = FontWeight.Black,
                        color = if (player.isOnFire) Color(0xFFF3AF38) else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // PULSANTE PIÙ (Ancorato)
            // 🧠 CORREZIONE VIVIDIZZA COLORE (TABLET & SMARTPHONE):
            // Usiamo 'MaterialTheme.colorScheme.primary' e 'onPrimary' (colore solido e saturo) al posto di 'primaryContainer'
            // per evitare che il pulsante appaia sbiadito/grigio quando sovrapposto allo sfondo della card.
            // 🧠 BLOCCO DURANTE SORTEGGIO / RIORDINO: enabled = isControlsInteractive impedisce tocchi accidentali!
            Box(
                modifier = Modifier
                    .size(buttonSize)
                    .clip(RoundedCornerShape(buttonCorner))
                    .background(if (isScoreButtonsEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.3f),
                        RoundedCornerShape(buttonCorner)
                    )
                    .combinedClickable(
                        enabled = isControlsInteractive,
                        onClick = {
                            onScoreChange(1)
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onScoreChange(positiveStep)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Aumenta",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}

/**
 * ====================================================================
 * COMPONENTE: PlayerResultCard (Stile Prestigio & Material You Accent)
 * ====================================================================
 * Card usata nella schermata della Classifica Finale.
 * Al 1° posto applica un effetto "Luce Passante" (Shimmer), elevation
 * e design pieno. Agli altri applica lo stile accent bar.
 * ====================================================================
 */
@Composable
fun PlayerResultCard(
    player: Player,
    position: Int, // 1 per il vincitore, 2 per il secondo, ecc.
    modifier: Modifier = Modifier
) {
    val playerColor = Color(player.color)
    val isWinner = position == 1

    // Il vincitore ha uno sfondo solido, gli altri hanno l'alpha al 30% (coerenza con la sfida)
    val cardBackground = if (isWinner) playerColor else playerColor.copy(alpha = 0.30f)
    // Ora tutti i giocatori (vincitore compreso) useranno lo stesso colore di testo!
    val textColor = MaterialTheme.colorScheme.onSurface

    // ====================================================================
    // LOGICA ANIMAZIONE SHIMMER (Riflesso di Luce)
    // ====================================================================
    // Questa animazione viene definita e calcolata SOLO se è il vincitore.
    val shimmerBrush = if (isWinner) {

        // rememberInfiniteTransition: Gestisce animazioni cicliche che non finiscono mai.
        val infiniteTransition = rememberInfiniteTransition(label = "WinnerLightAnimation")

        // animateFloat: Definisce una variabile numerica che fluttua nel tempo.
        val translationX by infiniteTransition.animateFloat(
            initialValue = -500f, // Parte molto a sinistra (fuori dalla card)
            targetValue = 1000f, // Arriva molto a destra (oltre la card)
            animationSpec = infiniteRepeatable(
                // tween(1500): La luce impiega 1 secondo e mezzo a passare.
                animation = tween(1500, delayMillis = 1000, easing = LinearEasing),
                // Restart: Quando finisce, ricomincia da sinistra.
                repeatMode = RepeatMode.Restart
            ),
            label = "XTranslation"
        )

        // ---> MODIFICA 2: LUCE UNIVERSALE <---
        // Usiamo un bianco puro (Color.White) semi-trasparente per l'effetto luce.
        // In questo modo il riflesso sarà sempre visibile e brillante,
        // indipendentemente dal colore di testo che abbiamo scelto sopra.
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.0f),
                Color.White.copy(alpha = 0.4f), // Luce più marcata al centro
                Color.White.copy(alpha = 0.0f),
            ),
            start = Offset(translationX, 0f),
            end = Offset(translationX + 300f, 300f)
        )
    } else {
        null // Se non è il vincitore, non creiamo nessun gradiente per risparmiare risorse
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = if (isWinner) 6.dp else 4.dp) // Più spazio verticale per il vincitore
            // zIndex(1f): Alza il livello di renderizzazione del vincitore per sovrapporre l'ombra perfettamente
            .zIndex(if (isWinner) 1f else 0f),

        colors = CardDefaults.cardColors(containerColor = cardBackground),
        // Il vincitore non ha bordo (è pieno), gli altri hanno il bordo al 50%
        border = if (isWinner) null else BorderStroke(1.dp, playerColor.copy(alpha = 0.5f)),

        // RISALTO STRUTTURALE: Forma più grande per il vincitore (24.dp vs 20.dp)
        shape = RoundedCornerShape(if (isWinner) 24.dp else 20.dp),

        // RISALTO STRUTTURALE (Elevation): Il vincitore è "alzato" (ombra). Gli altri sono "piatti".
        elevation = if (isWinner) CardDefaults.cardElevation(defaultElevation = 8.dp)
        else CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        // Usiamo Box per sovrapporre il gradiente della luce sopra il contenuto
        Box(modifier = Modifier.fillMaxWidth()) {

            // 1. IL CONTENUTO DELLA CARD (Identico a prima, ma con padding ritoccato per il vincitore)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically
            ) {

                // L'ACCENT BAR LATERALE (Visibile solo per chi NON vince)
                if (!isWinner) {
                    Box(
                        modifier = Modifier
                            .width(12.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                            .background(playerColor)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        // Il vincitore ha molto più "respiro" interno (padding)
                        .padding(horizontal = 16.dp, vertical = if (isWinner) 24.dp else 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // BLOCCO SINISTRA: Posizione + Nome + Trofeo
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    ) {
                        Text(
                            text = "$position°",
                            style = if (isWinner) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = textColor,
                            modifier = Modifier.padding(end = 12.dp)
                        )

                        Text(
                            text = player.name,
                            style = if (isWinner) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        if (isWinner) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = "Vincitore",
                                tint = Color(0xFFFFD700), // Trofeo Oro (Questo sta bene su tutti gli sfondi perché è un'icona, non un bordo!)
                                modifier = Modifier.padding(start = 8.dp).size(28.dp)
                            )
                        }
                    }

                    // BLOCCO DESTRA: Punteggio Gigante
                    Text(
                        text = "${player.score} pt",
                        style = if (isWinner) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        color = textColor,
                        maxLines = 1
                    )
                }
            } // <-- Fine Row contenuto

            // ====================================================================
            // 2. LO STRATO DELLA LUCE (Shimmer Overlay)
            // ====================================================================
            // Sovrapponiamo un Box vuoto che disegna solo il gradiente diagonale.
            if (isWinner && shimmerBrush != null) {
                Box(
                    modifier = Modifier
                        .matchParentSize() // Si adatta perfettamente alle dimensioni della card
                        // .then(if (isWinner)...) Applica lo sfondo del gradiente, che è animato!
                        .background(shimmerBrush)
                        // Aggiungiamo un leggero effetto blur lenticolare sul gradiente stesso (Premium feel)
                        .graphicsLayer { alpha = 0.7f }
                )
            }
        }
    }
}

// ====================================================================
// 🧠 COMPOSABLE DECOMPOSITION: LA CARD DEI PREMI (AwardCard)
// ====================================================================
// Abbiamo estratto la logica delle card dei premi (Cecchino, Gambero, ecc.)
// per renderla riutilizzabile sia in HomeScreen che in ResultsScreen.
// Questo si chiama "Principio DRY" (Don't Repeat Yourself).

@Composable
fun AwardCard(
    icon: String,           // L'emoji (es. "🎯")
    title: String,          // Il nome del premio (es. "Il Cecchino")
    playerName: String,     // Il nome del giocatore vincente
    playerColorInt: Int,    // Il colore del giocatore (Int ARGB)
    valueText: String,      // Il testo del punteggio da stampare nel badge (es. "+10 pt")
    modifier: Modifier = Modifier,
    description: String? = null // Opzionale: la descrizione personalizzata del premio
) {
    val playerColor = Color(playerColorInt)

    // Verifica booleana per determinare se il testo del badge esiste e non è vuoto (es. esclude il premio Testa a testa che non ha un valore numerico)
    val hasValue = valueText.isNotBlank()

    // 🧠 MECCANICA DI ESPANSIONE: Stato per gestire l'apertura/chiusura della card al tocco (di default chiusa)
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    // 🧠 RISOLUZIONE AUTOMATICA DESCRIZIONE:
    // Se non viene fornita una descrizione personalizzata, associamo l'icona emoji
    // alla risorsa stringa corrispondente già presente nelle risorse dell'app.
    val resolvedDescription = description ?: when (icon) {
        "🎯" -> stringResource(R.string.msg_cecchino)
        "🔥" -> stringResource(R.string.msg_inarrestabile)
        "🦞" -> stringResource(R.string.msg_gambero)
        "🦅" -> stringResource(R.string.msg_fenice)
        "👑" -> stringResource(R.string.msg_dittatore)
        "🐺" -> stringResource(R.string.msg_predatore)
        "🤝" -> stringResource(R.string.msg_testa_a_testa)
        "🐌" -> stringResource(R.string.msg_lumaca)
        "🚂" -> stringResource(R.string.msg_diesel)
        else -> null
    }

    // 🎨 MATERIAL 3 EXPRESSIVE: La Card dei Premi Espandibile
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                isExpanded = !isExpanded
            },
        colors = CardDefaults.cardColors(
            containerColor = playerColor.copy(alpha = 0.30f)
        ),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, playerColor.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            // ====================================================================
            // 🧠 LEZIONE TEORICA COMPOSE: LAYOUT A PESI PERCENTUALI FISSI (16% / 50% / 24%)
            // ====================================================================
            // Per garantire che la colonna dei testi si trovi sempre esattamente alla stessa
            // coordinata orizzontale su qualsiasi card e risoluzione (anche quando manca il badge numerico
            // come nel premio "Testa a testa"), manteniamo pesi percentuali fissi e costanti (16% / 50% / 24%),
            // lasciando lo spazio necessario a destra per l'indicatore di espansione.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. BLOCCO ICONA EMOJI (16% di larghezza della card)
                Box(
                    modifier = Modifier.weight(0.16f),
                    contentAlignment = Alignment.Center
                ) {
                    AutoResizedText(
                        text = icon,
                        style = MaterialTheme.typography.headlineMedium
                    )
                }

                // 2. BLOCCO TESTI E DETTAGLI (50% di larghezza della card, rigorosamente allineato)
                Column(
                    modifier = Modifier
                        .weight(0.50f)
                        .padding(horizontal = 6.dp)
                ) {
                    AutoResizedText(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    AutoResizedText(
                        text = playerName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Black
                    )
                }

                // 3. BLOCCO BADGE PUNTEGGIO/COMBO o Spaziatore Neutro (24% di larghezza della card)
                if (hasValue) {
                    Card(
                        modifier = Modifier.weight(0.24f),
                        colors = CardDefaults.cardColors(containerColor = playerColor),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AutoResizedText(
                                text = valueText,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                } else {
                    // Spaziatore invisibile con lo stesso peso (0.24f) per preservare l'allineamento geometrico perfetto della griglia
                    Spacer(modifier = Modifier.weight(0.24f))
                }

                // 4. INDICATORE VISIVO ESPANSIONE CIRCOLARE: Freccetta a destra racchiusa in un cerchio discreto e coerente con la Home
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .size(22.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // 🧠 SEZIONE ESPANDIBILE: Descrizione del premio con animazione fluida
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                resolvedDescription?.let { descriptionText ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, start = 4.dp, end = 4.dp, bottom = 2.dp)
                    ) {
                        // Sottile separatore orizzontale
                        HorizontalDivider(
                            modifier = Modifier.padding(bottom = 6.dp),
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                        )
                        // Descrizione corrispondente al premio ben leggibile e allineata a sinistra
                        Text(
                            text = descriptionText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Start
                        )
                    }
                }
            }
        }
    }
}

/**
 * ====================================================================
 * SUB-COMPONENTE DIDATTICO: StartPlayerBadge
 * ====================================================================
 * Piccolo badge Material 3 / Material You traslucido che reca
 * l'icona Play e la scritta "Inizia!" per indicare il primo giocatore estratto dal turno casuale.
 * ====================================================================
 */
@Composable
private fun StartPlayerBadge() {
    Surface(
        // Angoli arrotondati a 8.dp coerenti con la geometria delle card dell'app
        shape = RoundedCornerShape(8.dp),
        // Velatura neutra basata su onSurface (14%): crea uno stacco leggibile su qualsiasi colore
        // giocatore senza usare il riempimento pieno primary tipico dei pulsanti
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
        // Testo e icona in onSurface (bianco in dark mode, scuro in light mode) come i nomi dei giocatori
        contentColor = MaterialTheme.colorScheme.onSurface,
        // Nessun bordo e nessuna ombra: evita l'aspetto di un OutlinedButton e resta piatto sulla card
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = stringResource(R.string.badge_inizia),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}