    package com.n380.scorecounter.ui.home

    // ====================================================================
    // 1. AREA IMPORTAZIONI E LIBRERIE
    // ====================================================================
    import android.content.Context // Contesto Android per Intent di condivisione e risorse string
    import androidx.compose.animation.AnimatedContent
    import androidx.compose.animation.AnimatedVisibility
    import androidx.compose.animation.animateColorAsState
    import androidx.compose.animation.core.MutableTransitionState
    import androidx.compose.animation.core.Spring
    import androidx.compose.animation.core.spring
    import androidx.compose.animation.core.tween
    import androidx.compose.animation.fadeIn
    import androidx.compose.animation.fadeOut
    import androidx.compose.animation.scaleIn
    import androidx.compose.animation.scaleOut
    import androidx.compose.animation.togetherWith
    import androidx.compose.foundation.BorderStroke // Bordi sottili Material 3 Expressive
    import androidx.compose.foundation.ExperimentalFoundationApi // Supporto a combinedClickable sul grafico
    import androidx.compose.foundation.combinedClickable // Tap e pressione prolungata sul mini-grafico
    import androidx.compose.foundation.layout.* // Layout di base (Box, Row, Column, Spacer, Padding, Alignment)
    import androidx.compose.foundation.shape.RoundedCornerShape // Angoli arrotondati Material 3 Expressive
    import androidx.compose.material.icons.Icons // Catalogo icone vettoriali Material Design
    import androidx.compose.material.icons.filled.Delete // Icona eliminazione partita
    import androidx.compose.material.icons.filled.EmojiEvents // Icona trofeo vincitore / primo classificato
    import androidx.compose.material.icons.filled.Group // Icona numero partecipanti nella pillola metadati
    import androidx.compose.material.icons.filled.Insights // Icona intestazione grafico andamento punti
    import androidx.compose.material.icons.filled.OpenInFull // Icona espansione grafico a schermo intero
    import androidx.compose.material.icons.filled.PushPin
    import androidx.compose.material.icons.outlined.PushPin
    import androidx.compose.material.icons.filled.Schedule // Icona orologio per data e ora partita
    import androidx.compose.material.icons.filled.Share // Icona condivisione report e immagine grafico
    import androidx.compose.material.icons.filled.Timer // Icona cronometro durata partita
    import androidx.compose.material.icons.outlined.EditNote // Icona discreta presenza nota salvata nella partita
    import androidx.compose.material3.* // Componenti Material 3 (Card, Surface, Text, Icon)
    import androidx.compose.runtime.* // Gestione stato Compose (remember, mutableStateOf, getValue, setValue)
    import androidx.compose.ui.Alignment // Allineamento elementi negli assi X e Y
    import androidx.compose.ui.Modifier // Modificatori di dimensioni, spaziature, bordi e interazioni
    import androidx.compose.ui.draw.clip // Ritaglio angoli arrotondati per aree cliccabili
    import androidx.compose.ui.hapticfeedback.HapticFeedback // Interfaccia motore vibrazione aptica
    import androidx.compose.ui.hapticfeedback.HapticFeedbackType // Tipologie di feedback tattile
    import androidx.compose.ui.res.stringResource // Lettura stringhe localizzate da strings.xml
    import androidx.compose.ui.text.font.FontWeight // Pesi tipografici (Medium, SemiBold, Bold, ExtraBold)
    import androidx.compose.ui.text.style.TextOverflow // Troncamento pulito con puntini (...)
    import androidx.compose.ui.unit.dp // Unità Dp indipendente dalla densità
    import com.n380.scorecounter.R // Risorse XML del progetto
    import com.n380.scorecounter.model.MatchRecord // Modello dati della singola partita salvata
    import com.n380.scorecounter.model.getHistoricalCecchino // Calcolo premio storico Cecchino
    import com.n380.scorecounter.model.getHistoricalDiesel
    import com.n380.scorecounter.model.getHistoricalDittatore
    import com.n380.scorecounter.model.getHistoricalFenice // Calcolo premio storico Fenice
    import com.n380.scorecounter.model.getHistoricalGambero // Calcolo premio storico Gambero
    import com.n380.scorecounter.model.getHistoricalInarrestabile // Calcolo premio storico Inarrestabile
    import com.n380.scorecounter.model.getHistoricalLumaca
    import com.n380.scorecounter.model.getHistoricalPredatore
    import com.n380.scorecounter.model.getHistoricalTestaATesta
    import com.n380.scorecounter.model.getRankedPlayers // Calcolo classifica con gestione ex-aequo
    import com.n380.scorecounter.model.getWinnerFormattedNames // Formattazione nomi vincitori
    import com.n380.scorecounter.model.getWinnerNames // Lista nomi vincitori
    import com.n380.scorecounter.ui.common.AutoResizedText
    import com.n380.scorecounter.ui.common.ExpandableChevronBadge
    import com.n380.scorecounter.ui.common.ScoreChart
    import com.n380.scorecounter.ui.common.buildMatchShareText
    import com.n380.scorecounter.ui.common.formatDate
    import com.n380.scorecounter.ui.common.formatTime
    import com.n380.scorecounter.ui.common.shareMatchReport
    import kotlinx.coroutines.CoroutineScope // Scope coroutine per lancio Snackbar e condivisione
    import kotlinx.coroutines.launch // Avvio coroutine asincrone
    import java.text.SimpleDateFormat // Formattazione orario partita
    import java.util.Date // Conversione timestamp millisecondi in Date

    /**
     * ====================================================================
     * COMPONENTE UI: CARD PARTITA NELLO STORICO (MatchHistoryCard)
     * ====================================================================
     * Card unificata Material 3 Expressive per Portrait (compact = false)
     * e Landscape (compact = true).
     * - Stato chiuso: layout compatto a due righe con titolo adattivo,
     *   pillola durata con cifre tabulari, vincitore/i, badge nota (se presente),
     *   badge numero giocatori e freccia rotante.
     * - Stato aperto: classifica podio modulare, mini-grafico interattivo
     *   fotografabile come Bitmap e footer con azioni tonali Condividi/Elimina.
     */
    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    fun MatchHistoryCard(
        record: MatchRecord,
        timeFormatter: SimpleDateFormat,
        haptic: HapticFeedback,
        context: Context,
        coroutineScope: CoroutineScope,
        snackbarHostState: SnackbarHostState,
        onOpenFullChart: () -> Unit,
        onDeleteMatch: () -> Int,
        onRestoreMatch: (Int, MatchRecord) -> Unit,
        onTogglePin: (MatchRecord) -> Unit = {},
        compact: Boolean = false,
        modifier: Modifier = Modifier
    ) {
        // 🧠 GESTIONE STATO ESPANSIONE E TRANSIZIONE ANIMATA (MutableTransitionState):
        // Utilizziamo MutableTransitionState per tracciare con precisione lo stato dell'animazione.
        // 'expandedState.isIdle' indica se la transizione è ferma, permettendo di disabilitare
        // i pulsanti d'azione durante l'apertura/chiusura della card ed evitare tocchi accidentali.
        val expandedState = remember { MutableTransitionState(false) }
        val expanded = expandedState.targetState

        // 🧠 MODALITÀ EVIDENZIAZIONE PIN (isPinActionMode):
        // Rileva quando la card è stata premuta a lungo per fissarla/sbloccarla
        var isPinActionMode by remember { mutableStateOf(false) }

        val primaryColor = MaterialTheme.colorScheme.primary

        // Animazione fluida del bordo quando la card viene espansa o evidenziata per il pin
        val cardBorderColor by animateColorAsState(
            targetValue = when {
                isPinActionMode -> primaryColor
                expanded -> primaryColor.copy(alpha = 0.45f)
                record.isPinned -> primaryColor.copy(alpha = 0.45f)
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
            },
            animationSpec = tween(220),
            label = "historyCardBorder"
        )

        val cardBorderWidth = if (isPinActionMode) 2.dp else 1.dp

        val cardCornerRadius = if (compact) 16.dp else 18.dp
        // Padding differenziato (orizzontale più ampio, verticale compatto) per ridurre
        // l'altezza della card chiusa mantenendo respiro visivo e resistenza ai font grandi.
        val cardHorizontalPadding = if (compact) 10.dp else 14.dp
        val cardVerticalPadding = if (compact) 9.dp else 11.dp

        Card(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(cardCornerRadius))
                .combinedClickable(
                    onClick = {
                        if (isPinActionMode) {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            isPinActionMode = false
                        } else if (expandedState.isIdle) {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            expandedState.targetState = !expandedState.targetState
                        }
                    },
                    onLongClick = {
                        // combinedClickable attiva già automaticamente HapticFeedbackType.LongPress
                        // a livello di sistema: non va richiamato manualmente per evitare doppie vibrazioni.
                        isPinActionMode = !isPinActionMode
                    }
                ),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(cardCornerRadius),
            border = BorderStroke(width = cardBorderWidth, color = cardBorderColor)
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = cardHorizontalPadding,
                    vertical = cardVerticalPadding
                )
            ) {

                // ================================================================
                // PARTE SEMPRE VISIBILE DELLA CARD (STATO CHIUSO - COMPATTO)
                // ================================================================
                // RIGA 1: TITOLO SFIDA + INDICATORE PIN + PILLOLA DURATA / BADGE AZIONE PIN
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = if (expanded) Alignment.Top else Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = if (compact) 6.dp else 10.dp)
                    ) {
                        // 🧠 INDICATORE PERMANENTE CARD FISSATA:
                        // Se la partita è fissata (`record.isPinned == true`), mostra l'icona PushPin accanto al titolo
                        if (record.isPinned) {
                            Icon(
                                imageVector = Icons.Filled.PushPin,
                                contentDescription = stringResource(R.string.desc_fissa_partita),
                                tint = primaryColor,
                                modifier = Modifier.size(if (compact) 14.dp else 16.dp)
                            )
                        }

                        Text(
                            text = record.title,
                            style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            // A card chiusa limitiamo a 1 riga con puntini (...) per mantenere tutte le card
                            // uniformi e compatte; espandendo la card viene mostrato l'intero titolo.
                            maxLines = if (expanded) Int.MAX_VALUE else 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // 🧠 ANIMAZIONE MORBIDA D'INGRESSO ED USCITA (Pulsante Pin vs Pillola Durata):
                    // Transizione fluida e reattiva con scala elastica e dissolvenza incrociata rapida
                    AnimatedContent(
                        targetState = isPinActionMode,
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(100)) + scaleIn(
                                initialScale = 0.85f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )).togetherWith(
                                fadeOut(animationSpec = tween(120)) + scaleOut(
                                    targetScale = 0.85f,
                                    animationSpec = tween(100)
                                )
                            )
                        },
                        label = "pinButtonTransition"
                    ) { inPinMode ->
                        if (inPinMode) {
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    isPinActionMode = false
                                    onTogglePin(record)
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (record.isPinned) primaryColor else MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, primaryColor)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (record.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                        contentDescription = null,
                                        tint = if (record.isPinned) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    AutoResizedText(
                                        text = stringResource(if (record.isPinned) R.string.desc_rimuovi_pin else R.string.desc_fissa_partita),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (record.isPinned) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        } else if (record.durationSeconds > 0) {
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(
                                        horizontal = if (compact) 5.dp else 7.dp,
                                        vertical = if (compact) 2.dp else 3.dp
                                    ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Timer,
                                        contentDescription = null,
                                        modifier = Modifier.size(if (compact) 11.dp else 13.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = formatTime(record.durationSeconds),
                                        style = (if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium).copy(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                // RIGA 2: VINCITORE/I + BADGE NOTA + BADGE GIOCATORI + CHEVRON ROTANTE
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (compact) 4.dp else 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = if (expanded) Alignment.Top else Alignment.CenterVertically
                ) {
                    // 🧠 GESTIONE EX-AEQUO (PAREGGIO):
                    // Se ci sono 2 o più vincitori a pari merito, utilizziamo l'etichetta plurale "Vincitori: ..."
                    // altrimenti manteniamo la classica dicitura singolare "Vincitore: ...".
                    val winnerNames = record.getWinnerNames()
                    val isMultipleWinners = winnerNames.size > 1
                    val formattedWinners = record.getWinnerFormattedNames()
                    val labelRes = if (isMultipleWinners) R.string.label_vincitori else R.string.label_vincitore

                    // Il blocco dei badge a destra viene misurato per primo con larghezza fissa,
                    // mentre 'weight(1f)' assegna al testo del vincitore tutto lo spazio residuo
                    // evitandone la compressione anche in presenza di nomi lunghi o pareggi.
                    Text(
                        text = stringResource(labelRes, formattedWinners),
                        style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        // A card chiusa limitiamo a 1 riga con puntini (...); a card espansa mostra tutti i nomi.
                        maxLines = if (expanded) Int.MAX_VALUE else 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = if (compact) 6.dp else 8.dp)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
                    ) {
                        val hasNote = !record.note.isNullOrBlank()
                        val hasPlayers = record.allPlayers.isNotEmpty()

                        // Sotto-riga con IntrinsicSize.Min per uniformare al pixel l'altezza
                        // del badge nota con quella del badge partecipanti (anche con font ingranditi).
                        if (hasNote || hasPlayers) {
                            Row(
                                modifier = Modifier.height(IntrinsicSize.Min),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
                            ) {
                                // Pillola discreta con icona nota (visibile solo se è presente un appunto valido)
                                if (hasNote) {
                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .defaultMinSize(minHeight = if (compact) 18.dp else 20.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(
                                                horizontal = if (compact) 5.dp else 6.dp,
                                                vertical = 2.dp
                                            )
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.EditNote,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(if (compact) 13.dp else 15.dp)
                                            )
                                        }
                                    }
                                }

                                // Pillola discreta con il numero di partecipanti
                                if (hasPlayers) {
                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                        modifier = Modifier.fillMaxHeight()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(
                                                horizontal = if (compact) 5.dp else 6.dp,
                                                vertical = 2.dp
                                            ),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Group,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(if (compact) 11.dp else 13.dp)
                                            )
                                            Text(
                                                text = "${record.allPlayers.size}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 🧠 REFACTORING: Eredita il componente condiviso `ExpandableChevronBadge` (principio DRY).
                        // Sostituita la superficie custom con il badge tonale unificato con rotazione fluida.
                        ExpandableChevronBadge(
                            isExpanded = expanded,
                            size = if (compact) 22.dp else 26.dp,
                            iconSize = if (compact) 16.dp else 18.dp,
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                        )
                    }
                }

                // ================================================================
                // PARTE ESPANDIBILE (DETTAGLI E GRAFICO - MATERIAL 3 EXPRESSIVE)
                // ================================================================
                AnimatedVisibility(visibleState = expandedState) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = if (compact) 10.dp else 12.dp),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
                    ) {
                        // ==========================================================
                        // 1. MODULO CLASSIFICA E PODIO
                        // ==========================================================
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(if (compact) 14.dp else 16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(if (compact) 8.dp else 12.dp),
                                verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
                            ) {
                                // 🧠 GESTIONE CLASSIFICA CON EX-AEQUO:
                                // Calcola la posizione effettiva con standard ranking (es. due 1° posti seguiti da un 3°).
                                val rankedPlayersWithPositions = record.getRankedPlayers()

                                rankedPlayersWithPositions.forEach { (playerRecord, position) ->
                                    val isFirst = position == 1

                                    if (isFirst) {
                                        // Riquadro in evidenza per il primo classificato (o vincitori a pari merito)
                                        // Usa primaryContainer opaco + onPrimaryContainer per contrasto perfetto in ogni tema
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(if (compact) 10.dp else 12.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            border = BorderStroke(
                                                width = 1.dp,
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    // Stesso padding orizzontale delle righe 2°, 3°, ecc. per allineare badge e punteggi
                                                    .padding(
                                                        horizontal = if (compact) 4.dp else 6.dp,
                                                        vertical = if (compact) 6.dp else 8.dp
                                                    ),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .padding(end = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    // Badge "1°" identico per forma e misure a 2°/3°/4°,
                                                    // ma con colori invertiti rispetto alla riga (onPrimaryContainer / primaryContainer)
                                                    Surface(
                                                        shape = RoundedCornerShape(if (compact) 6.dp else 8.dp),
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.defaultMinSize(
                                                            minWidth = if (compact) 22.dp else 26.dp,
                                                            minHeight = if (compact) 22.dp else 26.dp
                                                        )
                                                    ) {
                                                        Box(
                                                            contentAlignment = Alignment.Center,
                                                            modifier = Modifier.padding(horizontal = 4.dp)
                                                        ) {
                                                            Text(
                                                                text = "$position°",
                                                                style = (if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium).copy(
                                                                    fontFeatureSettings = "tnum"
                                                                ),
                                                                fontWeight = FontWeight.Bold,
                                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                                maxLines = 1,
                                                                softWrap = false
                                                            )
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.width(if (compact) 6.dp else 10.dp))
                                                    // Usa playerRecord.name (al posto di R.string.label_classifica_primo) per non duplicare "1°"
                                                    Text(
                                                        text = playerRecord.name,
                                                        style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }

                                                // Punteggio diretto sulla riga (senza pillola di sfondo) per evitare il doppio riquadro
                                                // e mantenere la stessa gerarchia cromatica del nome del vincitore
                                                Text(
                                                    text = stringResource(
                                                        R.string.label_punti,
                                                        playerRecord.score
                                                    ),
                                                    style = (if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium).copy(
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(end = 4.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        // Riga pulita con badge posizione per 2°, 3°, ecc.
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = if (compact) 4.dp else 6.dp, vertical = 2.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(end = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(if (compact) 6.dp else 8.dp),
                                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                                    modifier = Modifier.defaultMinSize(
                                                        minWidth = if (compact) 22.dp else 26.dp,
                                                        minHeight = if (compact) 22.dp else 26.dp
                                                    )
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier.padding(horizontal = 4.dp)
                                                    ) {
                                                        Text(
                                                            text = "$position°",
                                                            style = (if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium).copy(
                                                                fontFeatureSettings = "tnum"
                                                            ),
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.width(if (compact) 6.dp else 10.dp))
                                                Text(
                                                    text = playerRecord.name,
                                                    style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyLarge,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Text(
                                                text = stringResource(
                                                    R.string.label_punti,
                                                    playerRecord.score
                                                ),
                                                style = (if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyLarge).copy(
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(end = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // ==========================================================
                        // 2. MODULO GRAFICO ANDAMENTO PUNTEGGI (INTERATTIVO)
                        // ==========================================================
                        val validHistory = record.allPlayers.any {
                            (it.scoreHistory ?: emptyList()).size > 1
                        }
                        if (validHistory) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(if (compact) 14.dp else 16.dp))
                                    .combinedClickable(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onOpenFullChart()
                                        },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onOpenFullChart()
                                        }
                                    ),
                                shape = RoundedCornerShape(if (compact) 14.dp else 16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(if (compact) 8.dp else 12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Insights,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(if (compact) 15.dp else 18.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.titolo_andamento_punteggi),
                                                style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(if (compact) 6.dp else 8.dp),
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.OpenInFull,
                                                contentDescription = stringResource(R.string.desc_espandi_grafico),
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .padding(if (compact) 4.dp else 5.dp)
                                                    .size(if (compact) 12.dp else 14.dp)
                                            )
                                        }
                                    }

                                    val chartHeight = if (compact) 100.dp else 120.dp
                                    val chartTopPadding = if (compact) 4.dp else 8.dp

                                    ScoreChart(
                                        players = record.allPlayers,
                                        showExpandButton = false, // 🧠 UNICITÀ PULSANTE ESPANSIONE: Disattiva l'icona interna di espansione fullscreen in ScoreChart per eliminare la duplicazione visiva nelle card della HomeScreen
                                        modifier = Modifier
                                            .height(chartHeight)
                                            .fillMaxWidth()
                                            .padding(top = chartTopPadding)
                                    )
                                }
                            }
                        }

                        // ==========================================================
                        // 3. FOOTER: DATA/ORA E PULSANTI AZIONE TONALI (CONDIVIDI / ELIMINA)
                        // ==========================================================
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // BLOCCO SINISTRO: ICONA OROLOGIO + ORA E DATA (Resiliente ai font ingranditi)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = if (compact) 8.dp else 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                    modifier = Modifier.size(if (compact) 14.dp else 16.dp)
                                )
                                Spacer(modifier = Modifier.width(if (compact) 4.dp else 6.dp))
                                Text(
                                    text = stringResource(
                                        R.string.label_data_ora_partita,
                                        timeFormatter.format(Date(record.timestamp)),
                                        if (record.timestamp > 0L) formatDate(record.timestamp) else ""
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // BLOCCO DESTRO: PULSANTI TONALI ARROTONDATI CONDIVIDI ED ELIMINA
                            val actionBtnSize = if (compact) 36.dp else 40.dp
                            val actionBtnRadius = if (compact) 10.dp else 12.dp
                            val actionIconSize = if (compact) 17.dp else 20.dp

                            // 🧠 INIBIZIONE TEMPORANEA PULSANTI DURANTE TRANSIZIONE ANIMATA:
                            // 'isActionsEnabled' è true SOLO quando la card ha completato la transizione ed è ferma e aperta
                            // (expandedState.isIdle && expandedState.currentState). Durante l'apertura o la chiusura della card,
                            // i tocchi accidentali sui pulsanti Condividi ed Elimina vengono ignorati per prevenire cancellazioni o condivisioni non intenzionali.
                            val isActionsEnabled = expandedState.isIdle && expandedState.currentState
                            val activeColorScheme = MaterialTheme.colorScheme

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
                            ) {
                                // Pulsante tonale Condividi (cattura Bitmap del grafico + testo report)
                                Surface(
                                    onClick = {
                                        if (!isActionsEnabled) return@Surface
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                                        val playersData = record.allPlayers.map { Pair(it.name, it.score) }
                                        val mappedCecchino = record.getHistoricalCecchino()?.let { Pair(it.first.name, it.second) }
                                        val mappedInarrestabile = record.getHistoricalInarrestabile()?.let { Pair(it.first.name, it.second) }
                                        val mappedGambero = record.getHistoricalGambero()?.let { Pair(it.first.name, it.second) }
                                        val mappedFenice = record.getHistoricalFenice()?.let { Pair(it.first.name, it.second) }
                                        val mappedDittatore = record.getHistoricalDittatore()?.let { Pair(it.first.name, it.second) }
                                        val mappedPredatore = record.getHistoricalPredatore()?.let { Pair(it.first.name, it.second) }
                                        val mappedTestaATesta = record.getHistoricalTestaATesta()?.let { Pair(it.first.name, it.second.name) }
                                        val mappedLumaca = record.getHistoricalLumaca()?.let { Pair(it.first.name, it.second) }
                                        val mappedDiesel = record.getHistoricalDiesel()?.let { Pair(it.first.name, it.second) }

                                        val shareText = buildMatchShareText(
                                            context = context,
                                            title = record.title,
                                            durationSeconds = record.durationSeconds,
                                            timestamp = record.timestamp,
                                            rankedPlayersData = playersData,
                                            cecchinoData = mappedCecchino,
                                            inarrestabileData = mappedInarrestabile,
                                            gamberoData = mappedGambero,
                                            feniceData = mappedFenice,
                                            dittatoreData = mappedDittatore,
                                            predatoreData = mappedPredatore,
                                            testaATestaData = mappedTestaATesta,
                                            lumacaData = mappedLumaca,
                                            dieselData = mappedDiesel,
                                            isLowestScoreWins = record.isLowestScoreWins,
                                            note = record.note
                                        )

                                        coroutineScope.launch {
                                            shareMatchReport(
                                                context = context,
                                                record = record,
                                                shareText = shareText,
                                                colorScheme = activeColorScheme
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(actionBtnRadius),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                    ),
                                    modifier = Modifier.size(actionBtnSize)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Share,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(actionIconSize)
                                        )
                                    }
                                }

                                // Pulsante tonale Elimina (eliminazione ottimistica con Undo Snackbar)
                                Surface(
                                    onClick = {
                                        if (!isActionsEnabled) return@Surface
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        val removedIndex = onDeleteMatch()

                                        coroutineScope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            val result = snackbarHostState.showSnackbar(
                                                message = context.getString(R.string.msg_partita_eliminata),
                                                actionLabel = context.getString(R.string.btn_annulla_undo),
                                                duration = SnackbarDuration.Short
                                            )
                                            if (result == SnackbarResult.ActionPerformed) {
                                                onRestoreMatch(removedIndex, record)
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(actionBtnRadius),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
                                    ),
                                    modifier = Modifier.size(actionBtnSize)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = stringResource(R.string.desc_elimina_icon),
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(actionIconSize)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }