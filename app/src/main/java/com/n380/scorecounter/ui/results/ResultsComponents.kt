    package com.n380.scorecounter.ui.results

    import androidx.compose.animation.AnimatedVisibility
    import androidx.compose.animation.core.LinearEasing
    import androidx.compose.animation.core.RepeatMode
    import androidx.compose.animation.core.animateFloat
    import androidx.compose.animation.core.infiniteRepeatable
    import androidx.compose.animation.core.rememberInfiniteTransition
    import androidx.compose.animation.core.tween
    import androidx.compose.animation.expandVertically
    import androidx.compose.animation.fadeIn
    import androidx.compose.animation.fadeOut
    import androidx.compose.animation.shrinkVertically
    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.background
    import androidx.compose.foundation.layout.Arrangement
    import androidx.compose.foundation.layout.Box
    import androidx.compose.foundation.layout.BoxWithConstraints
    import androidx.compose.foundation.layout.Column
    import androidx.compose.foundation.layout.IntrinsicSize
    import androidx.compose.foundation.layout.Row
    import androidx.compose.foundation.layout.Spacer
    import androidx.compose.foundation.layout.fillMaxHeight
    import androidx.compose.foundation.layout.fillMaxWidth
    import androidx.compose.foundation.layout.height
    import androidx.compose.foundation.layout.padding
    import androidx.compose.foundation.layout.size
    import androidx.compose.foundation.layout.width
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.automirrored.filled.TrendingDown
    import androidx.compose.material.icons.automirrored.filled.TrendingUp
    import androidx.compose.material.icons.filled.Flag
    import androidx.compose.material.icons.filled.Schedule
    import androidx.compose.material.icons.filled.Timer
    import androidx.compose.material3.Card
    import androidx.compose.material3.CardDefaults
    import androidx.compose.material3.HorizontalDivider
    import androidx.compose.material3.Icon
    import androidx.compose.material3.MaterialTheme
    import androidx.compose.material3.Surface
    import androidx.compose.material3.Text
    import androidx.compose.runtime.Composable
    import androidx.compose.runtime.getValue
    import androidx.compose.runtime.mutableStateOf
    import androidx.compose.runtime.saveable.rememberSaveable
    import androidx.compose.runtime.setValue
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.draw.clip
    import androidx.compose.ui.geometry.Offset
    import androidx.compose.ui.graphics.Brush
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.graphics.graphicsLayer
    import androidx.compose.ui.graphics.vector.ImageVector
    import androidx.compose.ui.hapticfeedback.HapticFeedbackType
    import androidx.compose.ui.platform.LocalDensity
    import androidx.compose.ui.platform.LocalHapticFeedback
    import androidx.compose.ui.res.pluralStringResource
    import androidx.compose.ui.res.stringResource
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.text.style.TextAlign
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.zIndex
    import com.n380.scorecounter.R
    import com.n380.scorecounter.model.MatchRecord
    import com.n380.scorecounter.model.Player
    import com.n380.scorecounter.model.PlayerRecord
    import com.n380.scorecounter.model.getHistoricalCecchino
    import com.n380.scorecounter.model.getHistoricalDiesel
    import com.n380.scorecounter.model.getHistoricalDittatore
    import com.n380.scorecounter.model.getHistoricalFenice
    import com.n380.scorecounter.model.getHistoricalGambero
    import com.n380.scorecounter.model.getHistoricalInarrestabile
    import com.n380.scorecounter.model.getHistoricalLumaca
    import com.n380.scorecounter.model.getHistoricalPredatore
    import com.n380.scorecounter.model.getHistoricalTestaATesta
    import com.n380.scorecounter.ui.common.AutoResizedText
    import com.n380.scorecounter.ui.common.ExpandableChevronBadge
    import com.n380.scorecounter.ui.common.formatTime

    /**
     * ====================================================================
     * COMPONENTI VISIVI DEDICATI A RESULTS SCREEN (Portrait & Landscape)
     * ====================================================================
     * Raccolti qui per uniformare estetica Material 3 Expressive tra verticale
     * e orizzontale senza alterare `PlayerResultCard` / `AwardCard` usate in
     * altre schermate dell'app.
     */

    // Colori metallici sobrii per i badge posizione del podio (1° / 2° / 3°)
    private val MedalGold = Color(0xFFFFD700)
    private val MedalSilver = Color(0xFFC0C5CE)
    private val MedalBronze = Color(0xFFCD7F32)
    // Sfondo scuro neutro ad alto contrasto per il badge 1° posto (leggibile anche su giallo/colori chiari)
    private val FirstPlaceBadgeBackground = Color(0xFF1F1F24)

    /**
     * Footer informativo discreto integrato dentro la `MatchSectionCard` di "Classifica finale".
     * Mostra criterio di vittoria (sempre) ed eventuale traguardo (solo se impostato > 0), senza
     * bordi né sfondi a pillola così da risultare chiaramente di sola lettura e non cliccabile.
     *
     * - Usa [AutoResizedText] su tutte le voci per evitare tagli con traduzioni lunghe o font ingranditi.
     * - Su Portrait con larghezza sufficiente e scala font normale dispone le due voci affiancate
     *   con un sottile divisore verticale centrale; in Landscape (`compact = true`), su schermi
     *   stretti (`< 270.dp`) o con font ingranditi (`>= 1.2f`) le impila in colonna allineate a sinistra.
     */
    @Composable
    internal fun ResultsStandingsFooter(
        isLowestScoreWins: Boolean,
        targetScore: String,
        modifier: Modifier = Modifier,
        compact: Boolean = false
    ) {
        val parsedTarget = targetScore.trim().toIntOrNull()
        val hasTarget = parsedTarget != null && parsedTarget > 0

        val criterionIcon = if (isLowestScoreWins) {
            Icons.AutoMirrored.Filled.TrendingDown
        } else {
            Icons.AutoMirrored.Filled.TrendingUp
        }
        val criterionText = stringResource(
            if (isLowestScoreWins) R.string.badge_punteggio_minimo else R.string.badge_punteggio_massimo
        )
        val criterionTint = if (isLowestScoreWins) {
            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.85f)
        } else {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
        }

        Column(modifier = modifier.fillMaxWidth()) {
            Spacer(modifier = Modifier.height(if (compact) 8.dp else 10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f))
            Spacer(modifier = Modifier.height(if (compact) 7.dp else 9.dp))

            if (!hasTarget) {
                // Solo criterio di vittoria: centrato e ridimensionabile in automatico se il testo eccede la riga
                ResultsInlineMetadataItem(
                    icon = criterionIcon,
                    text = criterionText,
                    iconTint = criterionTint,
                    compact = compact,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                val targetText = stringResource(R.string.desc_obbiettivo, parsedTarget.toString())

                // Valuta spazio reale e scala font: in Landscape (colonna 40%), schermi stretti o font grandi
                // passa alla disposizione verticale così i due testi non vengono rimpiccioliti eccessivamente.
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val fontScale = LocalDensity.current.fontScale
                    val stackVertically = compact || fontScale >= 1.2f || maxWidth < 270.dp

                    if (stackVertically) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            ResultsInlineMetadataItem(
                                icon = criterionIcon,
                                text = criterionText,
                                iconTint = criterionTint,
                                compact = compact,
                                horizontalArrangement = Arrangement.Start,
                                modifier = Modifier.fillMaxWidth()
                            )
                            ResultsInlineMetadataItem(
                                icon = Icons.Filled.Flag,
                                text = targetText,
                                iconTint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f),
                                compact = compact,
                                tabularNumbers = true,
                                horizontalArrangement = Arrangement.Start,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ResultsInlineMetadataItem(
                                icon = criterionIcon,
                                text = criterionText,
                                iconTint = criterionTint,
                                compact = compact,
                                horizontalArrangement = Arrangement.Start,
                                modifier = Modifier.weight(1f)
                            )
                            // Sottile divisore verticale centrale per separare visivamente le due informazioni
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(14.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                            )
                            ResultsInlineMetadataItem(
                                icon = Icons.Filled.Flag,
                                text = targetText,
                                iconTint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f),
                                compact = compact,
                                tabularNumbers = true,
                                horizontalArrangement = Arrangement.End,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }

    /**
     * Footer informativo discreto integrato dentro la `MatchSectionCard` di "Andamento punteggi".
     * Mostra la durata della partita (e l'eventuale timer massimo impostato) sotto il grafico,
     * mantenendo la stessa grammatura tipografica piatta del footer della classifica.
     * Se né il timer massimo né la durata risultano > 0, non occupa alcuno spazio.
     */
    @Composable
    internal fun ResultsChartDurationFooter(
        durationSeconds: Long,
        maxDurationSeconds: Long?,
        modifier: Modifier = Modifier,
        compact: Boolean = false
    ) {
        val hasMaxDuration = maxDurationSeconds != null && maxDurationSeconds > 0L
        if (!hasMaxDuration && durationSeconds <= 0L) return

        val durationText = if (hasMaxDuration) {
            "${formatTime(durationSeconds)} / ${formatTime(maxDurationSeconds)}"
        } else {
            formatTime(durationSeconds)
        }
        val durationIcon = if (hasMaxDuration) Icons.Filled.Timer else Icons.Filled.Schedule

        Column(modifier = modifier.fillMaxWidth()) {
            Spacer(modifier = Modifier.height(if (compact) 6.dp else 8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f))
            Spacer(modifier = Modifier.height(if (compact) 6.dp else 8.dp))
            ResultsInlineMetadataItem(
                icon = durationIcon,
                text = durationText,
                iconTint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                compact = compact,
                tabularNumbers = true,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    /**
     * Singola voce informativa piatta (solo icona discreta + [AutoResizedText], nessuna cornice).
     * `Modifier.weight(1f, fill = false)` assicura che l'icona non esca mai dai bordi della card
     * e che il testo riceva sempre un limite massimo di larghezza su cui ridimensionarsi.
     */
    @Composable
    private fun ResultsInlineMetadataItem(
        icon: ImageVector,
        text: String,
        iconTint: Color,
        modifier: Modifier = Modifier,
        compact: Boolean = false,
        tabularNumbers: Boolean = false,
        horizontalArrangement: Arrangement.Horizontal = Arrangement.Start
    ) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = horizontalArrangement
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(if (compact) 14.dp else 15.dp)
            )
            Spacer(modifier = Modifier.width(if (compact) 4.dp else 5.dp))
            AutoResizedText(
                text = text,
                style = (if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium).let {
                    if (tabularNumbers) it.copy(fontFeatureSettings = "tnum") else it
                },
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Start,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
    }

    /**
     * Card classifica dedicata a ResultsScreen:
     * - Preserva integralmente lo shimmer animato diagonale sul 1° classificato (inclusi ex-aequo).
     * - Mostra badge posizione puliti ad alto contrasto per 1° (oro), 2° (argento) e 3° (bronzo),
     *   evitando la coppa ridondante accanto al nome già rappresentata dal podio e dall'header.
     */
    @Composable
    internal fun ResultPlayerRow(
        player: Player,
        position: Int,
        modifier: Modifier = Modifier,
        compact: Boolean = false
    ) {
        val playerColor = Color(player.color)
        val isWinner = position == 1

        val cardBackground = if (isWinner) playerColor else playerColor.copy(alpha = 0.24f)
        val textColor = MaterialTheme.colorScheme.onSurface

        // Animazione shimmer preservata fedelmente sul 1° classificato
        val shimmerBrush = if (isWinner) {
            val infiniteTransition = rememberInfiniteTransition(label = "WinnerLightAnimation")
            val translationX by infiniteTransition.animateFloat(
                initialValue = -500f,
                targetValue = 1000f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1500, delayMillis = 1000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "XTranslation"
            )
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.0f),
                    Color.White.copy(alpha = 0.4f),
                    Color.White.copy(alpha = 0.0f)
                ),
                start = Offset(translationX, 0f),
                end = Offset(translationX + 300f, 300f)
            )
        } else {
            null
        }

        Card(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = if (isWinner) 4.dp else 2.dp)
                .zIndex(if (isWinner) 1f else 0f),
            colors = CardDefaults.cardColors(containerColor = cardBackground),
            border = if (isWinner) {
                BorderStroke(1.5.dp, Color.White.copy(alpha = 0.35f))
            } else {
                BorderStroke(1.dp, playerColor.copy(alpha = 0.42f))
            },
            shape = RoundedCornerShape(if (isWinner) 20.dp else 16.dp),
            elevation = if (isWinner) CardDefaults.cardElevation(defaultElevation = 6.dp)
            else CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Barra d'accento laterale per le posizioni successive al 1° posto
                    if (!isWinner) {
                        Box(
                            modifier = Modifier
                                .width(10.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp))
                                .background(playerColor)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (compact) 12.dp else 14.dp,
                                vertical = when {
                                    isWinner && compact -> 15.dp
                                    isWinner -> 19.dp
                                    compact -> 10.dp
                                    else -> 12.dp
                                }
                            ),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        ) {
                            // Badge posizione (oro / argento / bronzo / neutro)
                            PositionBadge(
                                position = position,
                                isWinner = isWinner,
                                compact = compact
                            )

                            Spacer(modifier = Modifier.width(if (compact) 8.dp else 10.dp))

                            AutoResizedText(
                                text = player.name,
                                style = when {
                                    isWinner && compact -> MaterialTheme.typography.titleMedium
                                    isWinner -> MaterialTheme.typography.titleLarge
                                    compact -> MaterialTheme.typography.bodyLarge
                                    else -> MaterialTheme.typography.titleMedium
                                },
                                fontWeight = if (isWinner) FontWeight.ExtraBold else FontWeight.Bold,
                                color = textColor,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }

                        // Punteggio finale con cifre tabulari allineate
                        Text(
                            text = "${player.score} pt",
                            style = (when {
                                isWinner && compact -> MaterialTheme.typography.titleLarge
                                isWinner -> MaterialTheme.typography.headlineSmall
                                compact -> MaterialTheme.typography.titleMedium
                                else -> MaterialTheme.typography.titleLarge
                            }).copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Black,
                            color = textColor,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Strato shimmer animato preservato integralmente sul vincitore
                if (isWinner && shimmerBrush != null) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(shimmerBrush)
                            .graphicsLayer { alpha = 0.7f }
                    )
                }
            }
        }
    }

    /**
     * Badge numerico per la posizione in classifica (1° oro, 2° argento, 3° bronzo, altri neutri).
     * Garantisce contrasto elevato su qualsiasi colore giocatore e supporto naturale agli ex-aequo.
     */
    @Composable
    private fun PositionBadge(
        position: Int,
        isWinner: Boolean,
        compact: Boolean
    ) {
        val badgeSize = when {
            isWinner && compact -> 30.dp
            isWinner -> 34.dp
            compact -> 26.dp
            else -> 28.dp
        }

        val (containerColor, borderColor, contentColor) = when (position) {
            1 -> Triple(
                FirstPlaceBadgeBackground.copy(alpha = 0.86f),
                MedalGold.copy(alpha = 0.85f),
                MedalGold
            )
            2 -> Triple(
                MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                MedalSilver.copy(alpha = 0.90f),
                MaterialTheme.colorScheme.onSurface
            )
            3 -> Triple(
                MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                MedalBronze.copy(alpha = 0.85f),
                MaterialTheme.colorScheme.onSurface
            )
            else -> Triple(
                MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Surface(
            modifier = Modifier.size(badgeSize),
            shape = RoundedCornerShape(10.dp),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Box(contentAlignment = Alignment.Center) {
                AutoResizedText(
                    text = "$position°",
                    style = (if (isWinner) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium).copy(
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Black,
                    color = contentColor
                )
            }
        }
    }

    /**
     * Modello unificato di un premio di partita per evitare duplicazioni tra Portrait e Landscape.
     */
    internal data class ResultAwardItem(
        val key: String,
        val icon: String,
        val title: String,
        val playerName: String,
        val playerColorInt: Int,
        val valueText: String,
        val description: String
    )

    /**
     * Costruisce l'elenco ordinato dei premi attivi per la partita corrente.
     */
    @Composable
    internal fun buildActiveResultAwards(
        isLowestScoreWins: Boolean,
        cecchinoStat: Pair<Player, Int>?,
        inarrestabileStat: Pair<Player, Int>?,
        gamberoStat: Pair<Player, Int>?,
        feniceStat: Pair<Player, Int>?,
        dittatoreStat: Pair<Player, Int>?,
        predatoreStat: Pair<Player, Int>?,
        testaATestaStat: Pair<Player, Player>?,
        lumacaStat: Pair<Player, Int>?,
        dieselStat: Pair<Player, Int>?
    ): List<ResultAwardItem> = buildList {
        cecchinoStat?.let { (p, maxJump) ->
            add(
                ResultAwardItem(
                    key = "cecchino",
                    icon = "🎯",
                    title = stringResource(R.string.premio_cecchino),
                    playerName = p.name,
                    playerColorInt = p.color,
                    valueText = stringResource(
                        if (isLowestScoreWins) R.string.label_punti_negativi else R.string.label_punti_positivi,
                        maxJump
                    ),
                    description = stringResource(R.string.msg_cecchino)
                )
            )
        }
        inarrestabileStat?.let { (p, combo) ->
            add(
                ResultAwardItem(
                    key = "inarrestabile",
                    icon = "🔥",
                    title = stringResource(R.string.premio_inarrestabile),
                    playerName = p.name,
                    playerColorInt = p.color,
                    valueText = stringResource(R.string.label_combo, combo),
                    description = stringResource(R.string.msg_inarrestabile)
                )
            )
        }
        gamberoStat?.let { (p, lost) ->
            add(
                ResultAwardItem(
                    key = "gambero",
                    icon = "🦞",
                    title = stringResource(R.string.premio_gambero),
                    playerName = p.name,
                    playerColorInt = p.color,
                    valueText = stringResource(
                        if (isLowestScoreWins) R.string.label_punti_positivi else R.string.label_punti_negativi,
                        lost
                    ),
                    description = stringResource(R.string.msg_gambero)
                )
            )
        }
        feniceStat?.let { (p, recovery) ->
            add(
                ResultAwardItem(
                    key = "fenice",
                    icon = "🦅",
                    title = stringResource(R.string.premio_fenice),
                    playerName = p.name,
                    playerColorInt = p.color,
                    valueText = stringResource(
                        if (isLowestScoreWins) R.string.label_punti_negativi else R.string.label_punti_positivi,
                        recovery
                    ),
                    description = stringResource(R.string.msg_fenice)
                )
            )
        }
        dittatoreStat?.let { (p, turns) ->
            add(
                ResultAwardItem(
                    key = "dittatore",
                    icon = "👑",
                    title = stringResource(R.string.premio_dittatore),
                    playerName = p.name,
                    playerColorInt = p.color,
                    valueText = pluralStringResource(R.plurals.plural_turni, turns, turns),
                    description = stringResource(R.string.msg_dittatore)
                )
            )
        }
        predatoreStat?.let { (p, overtakes) ->
            add(
                ResultAwardItem(
                    key = "predatore",
                    icon = "🐺",
                    title = stringResource(R.string.premio_predatore),
                    playerName = p.name,
                    playerColorInt = p.color,
                    valueText = pluralStringResource(R.plurals.plural_sorpassi, overtakes, overtakes),
                    description = stringResource(R.string.msg_predatore)
                )
            )
        }
        testaATestaStat?.let { (p1, p2) ->
            add(
                ResultAwardItem(
                    key = "testaatesta",
                    icon = "🤝",
                    title = stringResource(R.string.premio_testa_a_testa),
                    playerName = stringResource(R.string.label_testa_a_testa_valore, p1.name, p2.name),
                    playerColorInt = p1.color,
                    valueText = "",
                    description = stringResource(R.string.msg_testa_a_testa)
                )
            )
        }
        lumacaStat?.let { (p, variations) ->
            add(
                ResultAwardItem(
                    key = "lumaca",
                    icon = "🐌",
                    title = stringResource(R.string.premio_lumaca),
                    playerName = p.name,
                    playerColorInt = p.color,
                    valueText = pluralStringResource(R.plurals.plural_variazioni, variations, variations),
                    description = stringResource(R.string.msg_lumaca)
                )
            )
        }
        dieselStat?.let { (p, percentage) ->
            add(
                ResultAwardItem(
                    key = "diesel",
                    icon = "🚂",
                    title = stringResource(R.string.premio_diesel),
                    playerName = p.name,
                    playerColorInt = p.color,
                    valueText = stringResource(R.string.label_percentuale, percentage),
                    description = stringResource(R.string.msg_diesel)
                )
            )
        }
    }

/**
 * Adatta i 9 premi storici di un [MatchRecord] (usati da `MatchAnalysisOverlay` portrait/landscape)
 * nello stesso elenco unificato [ResultAwardItem], delegando a [buildActiveResultAwards] per
 * evitare qualsiasi duplicazione di stringhe, icone o descrizioni.
 */
@Composable
internal fun buildHistoricalResultAwards(match: MatchRecord): List<ResultAwardItem> {
    fun PlayerRecord.asTempPlayer(): Player = Player(name, score).apply { color = this@asTempPlayer.color }

    return buildActiveResultAwards(
        isLowestScoreWins = match.isLowestScoreWins,
        cecchinoStat = match.getHistoricalCecchino()?.let { (p, v) -> p.asTempPlayer() to v },
        inarrestabileStat = match.getHistoricalInarrestabile()?.let { (p, v) -> p.asTempPlayer() to v },
        gamberoStat = match.getHistoricalGambero()?.let { (p, v) -> p.asTempPlayer() to v },
        feniceStat = match.getHistoricalFenice()?.let { (p, v) -> p.asTempPlayer() to v },
        dittatoreStat = match.getHistoricalDittatore()?.let { (p, v) -> p.asTempPlayer() to v },
        predatoreStat = match.getHistoricalPredatore()?.let { (p, v) -> p.asTempPlayer() to v },
        testaATestaStat = match.getHistoricalTestaATesta()?.let { (p1, p2) -> p1.asTempPlayer() to p2.asTempPlayer() },
        lumacaStat = match.getHistoricalLumaca()?.let { (p, v) -> p.asTempPlayer() to v },
        dieselStat = match.getHistoricalDiesel()?.let { (p, v) -> p.asTempPlayer() to v }
    )
}

/**
 * Riga premio tinteggiata con lo stesso stile traslucido di `VsBiggestMarginCard` ("Scarto record"
     * in Duelli): sfondo del colore giocatore al 15% e bordo al 75% (1.5.dp) con raggio 14.dp,
     * eliminando il vecchio pallino colorato e preservando il ripple nativo e l'espansione fluida
     * con `ExpandableChevronBadge`.
     */
    @Composable
    internal fun ResultAwardRow(
        award: ResultAwardItem,
        modifier: Modifier = Modifier,
        compact: Boolean = false
    ) {
        val playerColor = Color(award.playerColorInt)
        var isExpanded by rememberSaveable(award.key) { mutableStateOf(false) }
        val haptic = LocalHapticFeedback.current

        Surface(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                isExpanded = !isExpanded
            },
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            // Stessa velatura e bordatura di `VsBiggestMarginCard` (Scarto record) su `surface`
            color = playerColor.copy(alpha = 0.15f),
            border = BorderStroke(1.5.dp, playerColor.copy(alpha = 0.75f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (compact) 10.dp else 12.dp,
                        vertical = if (compact) 8.dp else 10.dp
                    )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
                ) {
                    // Micro-badge su `surface` semitrasparente per far risaltare l'emoji su qualsiasi colore
                    Surface(
                        modifier = Modifier.size(if (compact) 36.dp else 40.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, playerColor.copy(alpha = 0.35f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = award.icon,
                                style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge
                            )
                        }
                    }

                    // Titolo premio (neutro ad alto contrasto su ogni tinta) + nome vincitore
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        AutoResizedText(
                            text = award.title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        AutoResizedText(
                            text = award.playerName,
                            style = if (compact) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Pillola del valore numerico (es. "+10 pt", "3 combo") su `surface` leggibile
                    if (award.valueText.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, playerColor.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = award.valueText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = (if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge).copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Chevron rotante unificato del Design System con contrasto garantito sulla card colorata
                    ExpandableChevronBadge(
                        isExpanded = isExpanded,
                        size = 24.dp,
                        iconSize = 16.dp,
                        tint = MaterialTheme.colorScheme.onSurface,
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                    )
                }

                AnimatedVisibility(
                    visible = isExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, start = 2.dp, end = 2.dp)
                    ) {
                        HorizontalDivider(
                            modifier = Modifier.padding(bottom = 6.dp),
                            color = playerColor.copy(alpha = 0.30f)
                        )
                        Text(
                            text = award.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Start
                        )
                    }
                }
            }
        }
    }