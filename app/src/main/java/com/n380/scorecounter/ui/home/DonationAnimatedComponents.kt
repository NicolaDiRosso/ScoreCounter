    package com.n380.scorecounter.ui.home

    // ====================================================================
    // 1. AREA IMPORTAZIONI E LIBRERIE
    // ====================================================================
    import androidx.compose.animation.core.FastOutSlowInEasing
    import androidx.compose.animation.core.LinearEasing
    import androidx.compose.animation.core.RepeatMode
    import androidx.compose.animation.core.animateFloat
    import androidx.compose.animation.core.infiniteRepeatable
    import androidx.compose.animation.core.rememberInfiniteTransition
    import androidx.compose.animation.core.tween
    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.Canvas
    import androidx.compose.foundation.Image
    import androidx.compose.foundation.layout.Arrangement
    import androidx.compose.foundation.layout.Box
    import androidx.compose.foundation.layout.Column
    import androidx.compose.foundation.layout.Row
    import androidx.compose.foundation.layout.fillMaxSize
    import androidx.compose.foundation.layout.fillMaxWidth
    import androidx.compose.foundation.layout.height
    import androidx.compose.foundation.layout.padding
    import androidx.compose.foundation.layout.size
    import androidx.compose.foundation.layout.width
    import androidx.compose.foundation.shape.CircleShape
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.automirrored.filled.ArrowForward
    import androidx.compose.material.icons.filled.Code
    import androidx.compose.material.icons.filled.Favorite
    import androidx.compose.material.icons.filled.MilitaryTech
    import androidx.compose.material3.Icon
    import androidx.compose.material3.MaterialTheme
    import androidx.compose.material3.Surface
    import androidx.compose.material3.Text
    import androidx.compose.runtime.Composable
    import androidx.compose.runtime.getValue
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.geometry.CornerRadius
    import androidx.compose.ui.geometry.Offset
    import androidx.compose.ui.geometry.Size
    import androidx.compose.ui.graphics.Brush
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.graphics.Path
    import androidx.compose.ui.graphics.StrokeCap
    import androidx.compose.ui.graphics.drawscope.Stroke
    import androidx.compose.ui.graphics.graphicsLayer
    import androidx.compose.ui.layout.ContentScale
    import androidx.compose.ui.res.painterResource
    import androidx.compose.ui.res.stringResource
    import androidx.compose.ui.semantics.contentDescription
    import androidx.compose.ui.semantics.semantics
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.unit.Dp
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.sp
    import com.n380.scorecounter.R
    import com.n380.scorecounter.ui.common.AutoResizedText
    import kotlin.math.PI
    import kotlin.math.sin

    /**
     * ====================================================================
     * AVATAR SVILUPPATORE CON ANELLO MATERIAL YOU ANIMATO
     * ====================================================================
     * Incornicia la foto profilo (`R.drawable.developer_avatar`) dentro un
     * anello gradiente rotante (`primary` -> `tertiary` -> `secondary`)
     * accompagnato da un micro-badge flottante con icona codice (`< />`).
     * Supporta dimensioni dinamiche fluide (es. da 84.dp a 40.dp allo scroll).
     */
    @Composable
    fun DeveloperAnimatedAvatar(
        avatarSize: Dp = 64.dp,
        modifier: Modifier = Modifier
    ) {
        // Colori dinamici estratti dal tema Material You corrente
        val primaryColor = MaterialTheme.colorScheme.primary
        val tertiaryColor = MaterialTheme.colorScheme.tertiary
        val secondaryColor = MaterialTheme.colorScheme.secondary

        // Transizione infinita per la rotazione dell'anello e il respiro del badge
        val infiniteTransition = rememberInfiniteTransition(label = "developerAvatarTransition")

        // Rotazione continua a 360° dell'anello luminoso esterno (8 secondi per giro)
        val ringRotation by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "avatarRingRotation"
        )

        // Lieve movimento verticale del badge flottante in basso a destra
        val badgeFloatOffset by infiniteTransition.animateFloat(
            initialValue = -1.5f,
            targetValue = 1.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "avatarBadgeFloat"
        )

        // Proporzioni adattive del micro-badge in base alla dimensione corrente dell'avatar
        val badgeSize = (avatarSize * 0.34f).coerceIn(16.dp, 28.dp)
        val badgeIconSize = (badgeSize * 0.56f).coerceIn(9.dp, 16.dp)
        val avatarDescription = stringResource(R.string.desc_foto_sviluppatore)

        Box(
            modifier = modifier
                .size(avatarSize + 10.dp)
                .semantics { contentDescription = avatarDescription },
            contentAlignment = Alignment.Center
        ) {
            // 1. Anello gradiente rotante disegnato su Canvas intorno alla foto
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = ringRotation }
            ) {
                val strokeWidth = if (avatarSize >= 70.dp) 3.dp.toPx() else 2.3.dp.toPx()
                val radius = (size.minDimension - strokeWidth) / 2f

                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            primaryColor,
                            tertiaryColor,
                            secondaryColor.copy(alpha = 0.45f),
                            primaryColor
                        )
                    ),
                    radius = radius,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }

            // 2. Foto profilo circolare centrata dentro l'anello animato
            Surface(
                modifier = Modifier.size(avatarSize),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.developer_avatar),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // 3. Micro-badge "Indie Dev" ancorato in basso a destra
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .graphicsLayer { translationY = badgeFloatOffset.dp.toPx() }
                    .size(badgeSize),
                shape = CircleShape,
                color = primaryColor,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Code,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(badgeIconSize)
                    )
                }
            }
        }
    }

    /**
     * ====================================================================
     * ILLUSTRAZIONE VETTORIALE COMPOSE: TAZZA DI CAFFÈ CON VAPORE ANIMATO
     * ====================================================================
     * Disegna interamente tramite `Canvas` una tazza calda su piattino:
     * - Corpo tazza arrotondato con riflesso chiaro sulla ceramica.
     * - Manico curvo sulla destra e piattino d'appoggio alla base.
     * - Tre scie di vapore sinusoidali animate in modo continuo.
     */
    @Composable
    private fun AnimatedCoffeeCupArtwork(
        steamPhase: Float,
        cupColor: Color,
        highlightColor: Color,
        steamColor: Color,
        modifier: Modifier = Modifier
    ) {
        Canvas(modifier = modifier) {
            val w = size.width
            val h = size.height

            // Area superiore (34% dell'altezza) dedicata alle 3 scie di vapore
            val steamAreaBottom = h * 0.34f
            val phaseRad = steamPhase * 2f * PI.toFloat()

            // Disegna 3 fili di vapore sfalsati che ondeggiano morbidamente verso l'alto
            listOf(0.30f, 0.46f, 0.62f).forEachIndexed { index, xRatio ->
                val baseX = w * xRatio
                val phaseOffset = index * 1.15f
                val waveAmp = 2.0.dp.toPx()

                val steamPath = Path().apply {
                    moveTo(baseX, steamAreaBottom)
                    cubicTo(
                        baseX + sin(phaseRad + phaseOffset) * waveAmp,
                        steamAreaBottom * 0.68f,
                        baseX - sin(phaseRad + phaseOffset) * waveAmp,
                        steamAreaBottom * 0.34f,
                        baseX + sin(phaseRad + phaseOffset) * (waveAmp * 0.75f),
                        h * 0.05f
                    )
                }

                drawPath(
                    path = steamPath,
                    color = steamColor.copy(alpha = 0.68f),
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Coordinate proporzionali del corpo della tazza
            val cupLeft = w * 0.16f
            val cupTop = h * 0.39f
            val cupWidth = w * 0.56f
            val cupHeight = h * 0.44f

            // Manico curvo della tazza sul lato destro
            val handleDiameter = cupHeight * 0.56f
            drawArc(
                color = cupColor,
                startAngle = -90f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(
                    x = cupLeft + cupWidth - (handleDiameter * 0.48f),
                    y = cupTop + (cupHeight - handleDiameter) / 2f
                ),
                size = Size(width = handleDiameter, height = handleDiameter),
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
            )

            // Corpo principale della tazza con angoli inferiori arrotondati
            val cupPath = Path().apply {
                val topRadius = 2.5.dp.toPx()
                val bottomRadius = 8.dp.toPx()
                moveTo(cupLeft + topRadius, cupTop)
                lineTo(cupLeft + cupWidth - topRadius, cupTop)
                quadraticTo(cupLeft + cupWidth, cupTop, cupLeft + cupWidth, cupTop + topRadius)
                lineTo(cupLeft + cupWidth, cupTop + cupHeight - bottomRadius)
                quadraticTo(
                    cupLeft + cupWidth,
                    cupTop + cupHeight,
                    cupLeft + cupWidth - bottomRadius,
                    cupTop + cupHeight
                )
                lineTo(cupLeft + bottomRadius, cupTop + cupHeight)
                quadraticTo(cupLeft, cupTop + cupHeight, cupLeft, cupTop + cupHeight - bottomRadius)
                lineTo(cupLeft, cupTop + topRadius)
                quadraticTo(cupLeft, cupTop, cupLeft + topRadius, cupTop)
                close()
            }
            drawPath(path = cupPath, color = cupColor)

            // Riflesso verticale morbido sul lato sinistro della ceramica
            drawLine(
                color = highlightColor.copy(alpha = 0.42f),
                start = Offset(cupLeft + cupWidth * 0.22f, cupTop + cupHeight * 0.18f),
                end = Offset(cupLeft + cupWidth * 0.22f, cupTop + cupHeight * 0.76f),
                strokeWidth = 1.8.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Piattino sottostante centrato sotto il corpo tazza
            val saucerWidth = cupWidth * 1.18f
            val saucerLeft = cupLeft - (saucerWidth - cupWidth) / 2f
            val saucerTop = cupTop + cupHeight + 2.2.dp.toPx()
            drawRoundRect(
                color = cupColor.copy(alpha = 0.85f),
                topLeft = Offset(saucerLeft, saucerTop),
                size = Size(width = saucerWidth, height = 2.6.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
        }
    }

    /**
     * ====================================================================
     * VETRINA ANIMATA: DAL CAFFÈ ALL'ALBO DEI MECENATI
     * ====================================================================
     * Mostra due card perfettamente allineate in altezza:
     * 1. A sinistra: riquadro Material You con la tazza disegnata in Compose.
     * 2. Al centro: connettore con onda luminosa continua verso destra.
     * 3. A destra: tessera celebrativa ("Il tuo nickname • Per sempre").
     */
    @Composable
    fun CoffeeToSupporterShowcase(
        compact: Boolean = false,
        isTablet: Boolean = false,
        modifier: Modifier = Modifier
    ) {
        val primaryColor = MaterialTheme.colorScheme.primary
        val tertiaryColor = MaterialTheme.colorScheme.tertiary

        // Ciclo continuo di 3,2 secondi che coordina vapore, onda luminosa e bagliore tessera
        val infiniteTransition = rememberInfiniteTransition(label = "coffeeShowcaseTransition")
        val cycle by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "coffeeShowcaseCycle"
        )

        // Fase di attivazione della tessera mecenate quando l'onda raggiunge la destinazione (0.48f..0.88f)
        val badgeHighlight = if (cycle in 0.48f..0.88f) {
            val localPhase = ((cycle - 0.48f) / 0.40f).coerceIn(0f, 1f)
            sin(localPhase * PI).toFloat()
        } else {
            0f
        }

        // Altezza identica per entrambi i riquadri (tazza a sinistra e tessera mecenate a destra)
        val itemCardHeight = when {
            isTablet -> 68.dp
            compact -> 44.dp
            else -> 56.dp
        }
        val outerHeight = when {
            isTablet -> 92.dp
            compact -> 58.dp
            else -> 74.dp
        }
        val accessibilityDesc = stringResource(R.string.desc_animazione_supporto)

        Surface(
            modifier = modifier
                .fillMaxWidth()
                .height(outerHeight)
                .semantics { contentDescription = accessibilityDesc },
            shape = RoundedCornerShape(if (isTablet) 16.dp else 14.dp),
            color = primaryColor.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.22f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (isTablet) 14.dp else if (compact) 8.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isTablet) 12.dp else if (compact) 6.dp else 8.dp)
            ) {
                // 1. RIQUADRO SINISTRO: TAZZA DI CAFFÈ DISEGNATA IN COMPOSE (STESSA ALTEZZA DEL BADGE)
                Surface(
                    modifier = Modifier.size(itemCardHeight),
                    shape = RoundedCornerShape(if (isTablet) 14.dp else 12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.35f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(if (isTablet) 8.dp else if (compact) 4.dp else 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedCoffeeCupArtwork(
                            steamPhase = cycle,
                            cupColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            highlightColor = MaterialTheme.colorScheme.primaryContainer,
                            steamColor = primaryColor,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // 2. CONNETTORE CENTRALE CON ONDA LUMINOSA CONTINUA
                Box(
                    modifier = Modifier.width(if (isTablet) 42.dp else if (compact) 24.dp else 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                    ) {
                        val shimmerCenter = size.width * ((cycle / 0.55f).coerceIn(0f, 1.2f) - 0.1f)
                        val span = size.width * 0.55f
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    primaryColor.copy(alpha = 0.15f),
                                    tertiaryColor.copy(alpha = 0.85f),
                                    primaryColor.copy(alpha = 0.15f)
                                ),
                                startX = shimmerCenter - span,
                                endX = shimmerCenter + span
                            ),
                            start = Offset(0f, size.height / 2f),
                            end = Offset(size.width, size.height / 2f),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    Surface(
                        modifier = Modifier.size(if (isTablet) 24.dp else if (compact) 17.dp else 20.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.30f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(if (isTablet) 14.dp else if (compact) 10.dp else 12.dp)
                            )
                        }
                    }
                }

                // 3. RIQUADRO DESTRO: TESSERA ANTEPRIMA ALBO MECENATI (ALTEZZA IDENTICA ALLA TAZZA)
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(itemCardHeight)
                        .graphicsLayer {
                            val pulseScale = 1f + (0.025f * badgeHighlight)
                            scaleX = pulseScale
                            scaleY = pulseScale
                        },
                    shape = RoundedCornerShape(if (isTablet) 14.dp else 12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = (1f + 0.9f * badgeHighlight).dp,
                        color = primaryColor.copy(alpha = 0.30f + 0.55f * badgeHighlight)
                    )
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Riflesso diagonale che attraversa la tessera quando il bordo si illumina
                        if (badgeHighlight > 0.01f) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val sweepX = size.width * ((cycle - 0.48f) / 0.40f).coerceIn(0f, 1f)
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            primaryColor.copy(alpha = 0.14f * badgeHighlight),
                                            Color.Transparent
                                        ),
                                        start = Offset(sweepX - size.width * 0.35f, 0f),
                                        end = Offset(sweepX + size.width * 0.35f, size.height)
                                    )
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = if (isTablet) 12.dp else if (compact) 7.dp else 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (isTablet) 10.dp else if (compact) 6.dp else 8.dp)
                        ) {
                            // Coccarda celebrativa
                            Surface(
                                modifier = Modifier.size(if (isTablet) 38.dp else if (compact) 25.dp else 30.dp),
                                shape = RoundedCornerShape(if (isTablet) 10.dp else 8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.MilitaryTech,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(if (isTablet) 22.dp else if (compact) 14.dp else 18.dp)
                                    )
                                }
                            }

                            // Testo anteprima nickname + stato "Per sempre"
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(if (isTablet) 3.dp else 1.dp)
                            ) {
                                AutoResizedText(
                                    text = stringResource(R.string.preview_badge_nickname),
                                    style = when {
                                        isTablet -> MaterialTheme.typography.titleMedium
                                        compact -> MaterialTheme.typography.labelMedium
                                        else -> MaterialTheme.typography.labelLarge
                                    },
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Favorite,
                                        contentDescription = null,
                                        tint = primaryColor,
                                        modifier = Modifier.size(if (isTablet) 13.dp else if (compact) 10.dp else 11.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.preview_badge_per_sempre),
                                        style = if (isTablet) {
                                            MaterialTheme.typography.labelMedium
                                        } else {
                                            MaterialTheme.typography.labelSmall.copy(
                                                fontSize = if (compact) 10.sp else 11.sp
                                            )
                                        },
                                        fontWeight = FontWeight.Bold,
                                        color = primaryColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }