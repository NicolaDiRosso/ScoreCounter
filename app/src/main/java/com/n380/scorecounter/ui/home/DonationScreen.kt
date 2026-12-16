    package com.n380.scorecounter.ui.home

    // ====================================================================
    // 1. AREA IMPORTAZIONI E LIBRERIE
    // ====================================================================
    import android.content.Intent // Apertura link esterni (PayPal)
    import android.content.res.Configuration // Rilevamento orientamento Portrait / Landscape
    import android.net.Uri // Parsing URI PayPal
    import androidx.activity.compose.BackHandler // Supporto gesture nativa "Indietro"
    import androidx.compose.animation.core.Animatable
    import androidx.compose.animation.core.FastOutSlowInEasing
    import androidx.compose.animation.core.tween
    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.background
    import androidx.compose.foundation.border
    import androidx.compose.foundation.layout.Arrangement
    import androidx.compose.foundation.layout.Box
    import androidx.compose.foundation.layout.BoxWithConstraints
    import androidx.compose.foundation.layout.Column
    import androidx.compose.foundation.layout.PaddingValues
    import androidx.compose.foundation.layout.Row
    import androidx.compose.foundation.layout.Spacer
    import androidx.compose.foundation.layout.displayCutoutPadding
    import androidx.compose.foundation.layout.fillMaxSize
    import androidx.compose.foundation.layout.fillMaxWidth
    import androidx.compose.foundation.layout.height
    import androidx.compose.foundation.layout.navigationBarsPadding
    import androidx.compose.foundation.layout.offset
    import androidx.compose.foundation.layout.padding
    import androidx.compose.foundation.layout.size
    import androidx.compose.foundation.layout.statusBarsPadding
    import androidx.compose.foundation.layout.width
    import androidx.compose.foundation.layout.widthIn
    import androidx.compose.foundation.rememberScrollState
    import androidx.compose.foundation.shape.CircleShape
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.foundation.verticalScroll
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
    import androidx.compose.material.icons.filled.Badge
    import androidx.compose.material.icons.filled.Close
    import androidx.compose.material.icons.filled.EmojiEvents
    import androidx.compose.material.icons.filled.LocalCafe
    import androidx.compose.material.icons.filled.VerifiedUser
    import androidx.compose.material3.Button
    import androidx.compose.material3.ButtonDefaults
    import androidx.compose.material3.Card
    import androidx.compose.material3.CardDefaults
    import androidx.compose.material3.Icon
    import androidx.compose.material3.MaterialTheme
    import androidx.compose.material3.OutlinedButton
    import androidx.compose.material3.Scaffold
    import androidx.compose.material3.Surface
    import androidx.compose.material3.Text
    import androidx.compose.runtime.Composable
    import androidx.compose.runtime.remember
    import androidx.compose.runtime.rememberCoroutineScope
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.draw.clip
    import androidx.compose.ui.geometry.Offset
    import androidx.compose.ui.graphics.Brush
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.graphics.vector.ImageVector
    import androidx.compose.ui.hapticfeedback.HapticFeedbackType
    import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
    import androidx.compose.ui.input.nestedscroll.NestedScrollSource
    import androidx.compose.ui.input.nestedscroll.nestedScroll
    import androidx.compose.ui.platform.LocalConfiguration
    import androidx.compose.ui.platform.LocalContext
    import androidx.compose.ui.platform.LocalDensity
    import androidx.compose.ui.platform.LocalHapticFeedback
    import androidx.compose.ui.res.painterResource
    import androidx.compose.ui.res.stringResource
    import androidx.compose.ui.text.TextStyle
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.unit.Dp
    import androidx.compose.ui.unit.Velocity
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.lerp
    import androidx.compose.ui.unit.max
    import com.n380.scorecounter.R
    import com.n380.scorecounter.ui.common.AppBackground
    import com.n380.scorecounter.ui.common.AutoResizedText
    import com.n380.scorecounter.viewmodel.MatchViewModel
    import kotlinx.coroutines.launch

    // URL ufficiale per la donazione PayPal
    private const val PAYPAL_DONATION_URL = "https://www.paypal.com/donate/?hosted_button_id=XJF97D5YQ5SXE"

    /**
     * ====================================================================
     * SCHERMATA DEDICATA: DONAZIONI E SOSTENITORI (DonationScreen)
     * ====================================================================
     * Schermata a schermo intero integrata nel grafo di navigazione con
     * supporto alla gesture nativa "Indietro" (BackHandler).
     * Delega il layout orizzontale a `DonationScreenLandscape.kt` e
     * i componenti animati a `DonationAnimatedComponents.kt`.
     */
    @Composable
    fun DonationScreen(
        viewModel: MatchViewModel,
        onNavigateBack: () -> Unit,
        onNavigateToSupporters: () -> Unit = {}
    ) {
        // Rileva se il dispositivo è attualmente in orientamento orizzontale
        val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

        // Intercetta la gesture swipe o il tasto fisico Indietro
        BackHandler {
            onNavigateBack()
        }

        Box(modifier = Modifier.fillMaxSize()) {
            // SFONDO DINAMICO E ANIMATO DELL'APPLICAZIONE
            AppBackground(style = viewModel.backgroundStyle)

            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.Transparent
            ) {
                if (isLandscape) {
                    DonationScreenLandscape(
                        onNavigateBack = onNavigateBack,
                        onNavigateToSupporters = onNavigateToSupporters
                    )
                } else {
                    DonationScreenPortrait(
                        onNavigateBack = onNavigateBack,
                        onNavigateToSupporters = onNavigateToSupporters
                    )
                }
            }
        }
    }

    /**
     * ====================================================================
     * INTESTAZIONE SEZIONE CON ICONA INCORNICIATA CON BORDINO
     * ====================================================================
     * Utilizzata in `DonationScreen`, `DonationScreenLandscape` e `AboutAppScreen`.
     */
    @Composable
    internal fun SectionTitleWithBorderedIcon(
        icon: ImageVector,
        title: String,
        iconTint: Color,
        iconContainerColor: Color,
        iconBorderColor: Color,
        titleColor: Color,
        titleStyle: TextStyle,
        compact: Boolean = false,
        isTablet: Boolean = false,
        modifier: Modifier = Modifier
    ) {
        val badgeSize = when {
            isTablet -> 38.dp
            compact -> 25.dp
            else -> 32.dp
        }
        val iconSize = when {
            isTablet -> 21.dp
            compact -> 14.dp
            else -> 18.dp
        }

        Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isTablet) 12.dp else 10.dp)
        ) {
            // Riquadro icona con bordino sottile Material 3
            Surface(
                shape = RoundedCornerShape(if (isTablet) 11.dp else 9.dp),
                color = iconContainerColor,
                border = BorderStroke(1.dp, iconBorderColor),
                modifier = Modifier.size(badgeSize)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }

            // Titolo adattivo su una sola riga senza troncamenti
            AutoResizedText(
                text = title,
                style = titleStyle,
                fontWeight = FontWeight.ExtraBold,
                color = titleColor,
                modifier = Modifier.weight(1f)
            )
        }
    }

    /**
     * ====================================================================
     * HERO CARD COLLASSABILE ALLO SCROLL (PORTRAIT)
     * ====================================================================
     * - Quando `collapseProgress == 0f` (in cima): l'avatar è grande (`84.dp`)
     *   e centrato **sopra** "Ciao, sono Nicola! 👋", lasciando tutta la
     *   larghezza al testo introduttivo (che resta compatto su 3 righe).
     * - Quando l'utente scorre verso il basso (`collapseProgress -> 1f`):
     *   l'avatar si riduce fluidamente a `40.dp` e scivola **a sinistra** di
     *   "Ciao, sono Nicola! 👋", liberando spazio per le card sottostanti.
     */
    @Composable
    private fun CollapsingDeveloperHeroCard(
        collapseProgress: Float,
        modifier: Modifier = Modifier
    ) {
        val primaryColor = MaterialTheme.colorScheme.primary
        val progress = collapseProgress.coerceIn(0f, 1f)

        // Interpolazione fluida delle dimensioni dell'avatar (84.dp -> 40.dp)
        val avatarSize = lerp(84.dp, 40.dp, progress)
        // Dimensione effettiva del contenitore DeveloperAnimatedAvatar (avatarSize + 10.dp anello)
        val avatarBoxWidth = avatarSize + 10.dp
        val greetingRowHeight = 32.dp
        val verticalGapExpanded = 6.dp
        val horizontalGapCollapsed = 10.dp

        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.25f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = 0.10f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(lerp(10.dp, 8.dp, progress))
            ) {
                // Area intestazione morfica: Avatar centrato sopra -> Avatar compatto affiancato a sinistra
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val expandedHeaderHeight = avatarBoxWidth + verticalGapExpanded + greetingRowHeight
                    val collapsedHeaderHeight = max(avatarBoxWidth, greetingRowHeight)
                    val currentHeaderHeight = lerp(expandedHeaderHeight, collapsedHeaderHeight, progress)

                    // Posizione X dell'avatar: centrato a progress=0f, allineato a sinistra a progress=1f
                    val avatarX = lerp((maxWidth - avatarBoxWidth) / 2f, 0.dp, progress)

                    // Posizione e larghezza del titolo "Ciao, sono Nicola! 👋"
                    val greetingX = lerp(0.dp, avatarBoxWidth + horizontalGapCollapsed, progress)
                    val greetingY = lerp(
                        avatarBoxWidth + verticalGapExpanded,
                        ((collapsedHeaderHeight - greetingRowHeight) / 2f).coerceAtLeast(0.dp),
                        progress
                    )
                    val greetingWidth = lerp(
                        maxWidth,
                        (maxWidth - avatarBoxWidth - horizontalGapCollapsed).coerceAtLeast(80.dp),
                        progress
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(currentHeaderHeight)
                    ) {
                        // 1. Avatar animato che scivola e si ridimensiona
                        DeveloperAnimatedAvatar(
                            avatarSize = avatarSize,
                            modifier = Modifier.offset(x = avatarX, y = 0.dp)
                        )

                        // 2. Saluto che si affianca all'avatar man mano che si scorre
                        Box(
                            modifier = Modifier
                                .offset(x = greetingX, y = greetingY)
                                .width(greetingWidth)
                                .height(greetingRowHeight),
                            contentAlignment = if (progress < 0.45f) {
                                Alignment.Center
                            } else {
                                Alignment.CenterStart
                            }
                        ) {
                            AutoResizedText(
                                text = stringResource(R.string.msg_donazione_saluto),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = primaryColor
                            )
                        }
                    }
                }

                // Descrizione a tutta larghezza (molto più compatta e leggibile rispetto alla colonna stretta)
                Text(
                    text = stringResource(R.string.msg_donazione_intro_breve),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Pillola inferiore integrata: Garanzia 100% senza pubblicità, per sempre
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.30f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )

                        AutoResizedText(
                            text = stringResource(R.string.msg_donazione_promessa),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    /**
     * ====================================================================
     * BLOCCO 2: OFFRIMI UN CAFFÈ (VETRINA ANIMATA + 3 MICRO-STEP)
     * ====================================================================
     * Condiviso tra Portrait, Smartphone Landscape e Tablet Landscape.
     */
    @Composable
    internal fun CoffeeSupportCard(
        compact: Boolean = false,
        isTablet: Boolean = false,
        modifier: Modifier = Modifier
    ) {
        val primaryColor = MaterialTheme.colorScheme.primary

        // Elenco dei 3 passaggi chiave sintetici (Icona + Stringa localizzata)
        val supportSteps = listOf(
            Pair(Icons.Filled.LocalCafe, stringResource(R.string.step_donazione_importo)),
            Pair(Icons.Filled.Badge, stringResource(R.string.step_donazione_nickname)),
            Pair(Icons.Filled.EmojiEvents, stringResource(R.string.step_donazione_albo))
        )

        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(if (isTablet) 22.dp else 20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (isTablet) 18.dp else if (compact) 10.dp else 14.dp),
                verticalArrangement = if (isTablet) {
                    Arrangement.SpaceBetween
                } else {
                    Arrangement.spacedBy(if (compact) 7.dp else 10.dp)
                }
            ) {
                // Intestazione sezione "Offrimi un caffè"
                SectionTitleWithBorderedIcon(
                    icon = Icons.Filled.LocalCafe,
                    title = stringResource(R.string.titolo_donazione_caffe),
                    iconTint = primaryColor,
                    iconContainerColor = primaryColor.copy(alpha = 0.12f),
                    iconBorderColor = primaryColor.copy(alpha = 0.35f),
                    titleColor = primaryColor,
                    titleStyle = when {
                        isTablet -> MaterialTheme.typography.titleLarge
                        compact -> MaterialTheme.typography.titleSmall
                        else -> MaterialTheme.typography.titleMedium
                    },
                    compact = compact,
                    isTablet = isTablet
                )

                // Animazione vettoriale Material You: Tazza Compose -> Albo Mecenati
                CoffeeToSupporterShowcase(
                    compact = compact,
                    isTablet = isTablet
                )

                // 3 micro-step visivi al posto del muro di testo
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(if (isTablet) 10.dp else if (compact) 4.dp else 6.dp)
                ) {
                    supportSteps.forEach { (stepIcon, stepText) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (isTablet) 12.dp else 8.dp)
                        ) {
                            // Pallino icona Material 3
                            Box(
                                modifier = Modifier
                                    .size(if (isTablet) 28.dp else if (compact) 18.dp else 22.dp)
                                    .clip(CircleShape)
                                    .background(primaryColor.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = stepIcon,
                                    contentDescription = null,
                                    tint = primaryColor,
                                    modifier = Modifier.size(if (isTablet) 16.dp else if (compact) 11.dp else 13.dp)
                                )
                            }

                            Text(
                                text = stepText,
                                style = when {
                                    isTablet -> MaterialTheme.typography.bodyLarge
                                    compact -> MaterialTheme.typography.bodySmall
                                    else -> MaterialTheme.typography.bodyMedium
                                },
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }

    /**
     * ====================================================================
     * BLOCCO 3: CARD DI ACCESSO ALL'ALBO CELEBRATIVO DEI SOSTENITORI
     * ====================================================================
     * Condivisa tra Portrait, Smartphone Landscape e Tablet Landscape.
     */
    @Composable
    internal fun SupportersAccessCard(
        supportersCount: Int = SCORE_COUNTER_SUPPORTERS.size,
        onClick: () -> Unit,
        compact: Boolean = false,
        isTablet: Boolean = false,
        modifier: Modifier = Modifier
    ) {
        val haptic = LocalHapticFeedback.current
        val primaryColor = MaterialTheme.colorScheme.primary

        Surface(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                onClick()
            },
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(if (isTablet) 22.dp else 20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.25f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = 0.06f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(if (isTablet) 18.dp else if (compact) 9.dp else 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isTablet) 14.dp else 10.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(if (isTablet) 6.dp else if (compact) 2.dp else 5.dp)
                ) {
                    SectionTitleWithBorderedIcon(
                        icon = Icons.Filled.EmojiEvents,
                        title = stringResource(R.string.titolo_sostenitori),
                        iconTint = primaryColor,
                        iconContainerColor = primaryColor.copy(alpha = 0.12f),
                        iconBorderColor = primaryColor.copy(alpha = 0.35f),
                        titleColor = primaryColor,
                        titleStyle = when {
                            isTablet -> MaterialTheme.typography.titleLarge
                            compact -> MaterialTheme.typography.titleSmall
                            else -> MaterialTheme.typography.titleMedium
                        },
                        compact = compact,
                        isTablet = isTablet
                    )

                    Text(
                        text = stringResource(R.string.desc_card_sostenitori),
                        style = when {
                            isTablet -> MaterialTheme.typography.bodyLarge
                            compact -> MaterialTheme.typography.bodySmall
                            else -> MaterialTheme.typography.bodyMedium
                        },
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Pillola di navigazione ispirata alla voce "Sfondo app" in SettingsScreen
                Surface(
                    shape = RoundedCornerShape(if (isTablet) 16.dp else 14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier.size(
                        width = if (isTablet) 84.dp else if (compact) 62.dp else 72.dp,
                        height = if (isTablet) 46.dp else if (compact) 34.dp else 40.dp
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = if (isTablet) 7.dp else if (compact) 5.dp else 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Badge con il totale sostenitori oppure icona celebrativa se a zero
                        Box(
                            modifier = Modifier
                                .size(
                                    width = if (isTablet) 42.dp else if (compact) 30.dp else 36.dp,
                                    height = if (isTablet) 30.dp else if (compact) 22.dp else 26.dp
                                )
                                .clip(RoundedCornerShape(if (isTablet) 10.dp else 8.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .border(
                                    width = 1.dp,
                                    color = primaryColor.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(if (isTablet) 10.dp else 8.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (supportersCount > 0) {
                                AutoResizedText(
                                    text = supportersCount.toString(),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(if (isTablet) 19.dp else if (compact) 14.dp else 16.dp)
                                )
                            }
                        }

                        // Freccia standard verso destra per indicare l'apertura della schermata
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(if (isTablet) 20.dp else if (compact) 16.dp else 18.dp)
                        )
                    }
                }
            }
        }
    }

    /**
     * ====================================================================
     * COMPONENTI AZIONE CONDIVISI: "GRAZIE!" (0.38f) E "DONA CON PAYPAL" (0.62f)
     * ====================================================================
     */
    @Composable
    private fun DonationActionButtonsRow(
        onNavigateBack: () -> Unit,
        modifier: Modifier = Modifier,
        buttonHeight: Dp = 50.dp
    ) {
        val context = LocalContext.current
        val haptic = LocalHapticFeedback.current

        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Pulsante secondario di chiusura ("Grazie!")
            OutlinedButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    onNavigateBack()
                },
                modifier = Modifier
                    .weight(0.38f)
                    .height(buttonHeight),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = null,
                    modifier = Modifier.size(if (buttonHeight > 58.dp) 22.dp else 18.dp),
                    tint = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.width(6.dp))
                AutoResizedText(
                    text = stringResource(R.string.btn_donazione_chiudi),
                    fontWeight = FontWeight.Bold,
                    style = if (buttonHeight > 58.dp) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Pulsante primario CTA ("Dona con PayPal")
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(PAYPAL_DONATION_URL))
                    try {
                        context.startActivity(intent)
                    } catch (_: Exception) {
                    }
                },
                modifier = Modifier
                    .weight(0.62f)
                    .height(buttonHeight),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 10.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_paypal_logo),
                    contentDescription = null,
                    modifier = Modifier.size(if (buttonHeight > 58.dp) 28.dp else 24.dp),
                    tint = Color.Unspecified
                )
                Spacer(Modifier.width(8.dp))
                AutoResizedText(
                    text = stringResource(R.string.btn_donazione_paypal),
                    fontWeight = FontWeight.Bold,
                    style = if (buttonHeight > 58.dp) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium
                )
            }
        }
    }

    /**
     * ====================================================================
     * DOCK INFERIORE ANCORATO (Condiviso tra Portrait e Landscape)
     * ====================================================================
     */
    @Composable
    internal fun DonationBottomActionBar(
        onNavigateBack: () -> Unit,
        buttonHeight: Dp = 72.dp,
        maxContentWidth: Dp = 760.dp,
        modifier: Modifier = Modifier
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background.copy(alpha = 0.95f),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
            ),
            modifier = modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(
                        horizontal = 16.dp,
                        vertical = if (buttonHeight > 58.dp) 14.dp else 8.dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                DonationActionButtonsRow(
                    onNavigateBack = onNavigateBack,
                    buttonHeight = buttonHeight,
                    modifier = Modifier.widthIn(max = maxContentWidth)
                )
            }
        }
    }

    /**
     * ====================================================================
     * LAYOUT VERTICALE (Portrait) — SMARTPHONE E TABLET
     * ====================================================================
     * Gestisce il collasso progressivo della Hero Card tramite
     * `NestedScrollConnection` per evitare ogni tipo di scatto o rimbalzo
     * durante lo scorrimento verso le card inferiori.
     */
    @Composable
    private fun DonationScreenPortrait(
        onNavigateBack: () -> Unit,
        onNavigateToSupporters: () -> Unit
    ) {
        val configuration = LocalConfiguration.current
        val isTabletPortrait = configuration.screenWidthDp >= 600
        val density = LocalDensity.current
        val coroutineScope = rememberCoroutineScope()

        // Stato scroll delle card inferiori e stato animabile [0f..1f] del collasso avatar
        val cardsScrollState = rememberScrollState()
        val collapseAnimatable = remember { Animatable(0f) }
        val maxCollapseDistancePx = with(density) { 86.dp.toPx() }

        // Connessione NestedScroll per collassare prima la Hero Card e poi scorrere le card sottostanti
        val heroNestedScrollConnection = remember(maxCollapseDistancePx) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    val deltaY = available.y
                    // Quando si scorre verso il basso (deltaY < 0), collassa prima l'avatar
                    if (deltaY < 0f && collapseAnimatable.value < 1f) {
                        val currentPx = collapseAnimatable.value * maxCollapseDistancePx
                        val nextPx = (currentPx - deltaY).coerceIn(0f, maxCollapseDistancePx)
                        val consumedY = currentPx - nextPx
                        coroutineScope.launch {
                            collapseAnimatable.snapTo(nextPx / maxCollapseDistancePx)
                        }
                        return Offset(0f, consumedY)
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource
                ): Offset {
                    val deltaY = available.y
                    // Quando l'elenco sottostante è tornato in cima (scroll == 0), riespande l'avatar
                    if (deltaY > 0f && cardsScrollState.value == 0 && collapseAnimatable.value > 0f) {
                        val currentPx = collapseAnimatable.value * maxCollapseDistancePx
                        val nextPx = (currentPx - deltaY).coerceIn(0f, maxCollapseDistancePx)
                        val consumedY = currentPx - nextPx
                        coroutineScope.launch {
                            collapseAnimatable.snapTo(nextPx / maxCollapseDistancePx)
                        }
                        return Offset(0f, consumedY)
                    }
                    return Offset.Zero
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    // Aggancia fluidamente allo stato più vicino se l'utente rilascia a metà corsa
                    val current = collapseAnimatable.value
                    if (current > 0f && current < 1f) {
                        val target = if (available.y < -150f || current >= 0.45f) 1f else 0f
                        collapseAnimatable.animateTo(
                            targetValue = target,
                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                        )
                    }
                    return Velocity.Zero
                }
            }
        }

        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .displayCutoutPadding(),
            containerColor = Color.Transparent,
            bottomBar = {
                DonationBottomActionBar(
                    onNavigateBack = onNavigateBack,
                    buttonHeight = 72.dp // Identica a "Nuova Sfida" della HomeScreen
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // TITOLO DEDICATO IN ALTO A SINISTRA
                AutoResizedText(
                    text = stringResource(R.string.titolo_donazione),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 2.dp)
                )

                // GRANDE TAVOLO CONTENITIVO (Outer Card) CON HERO COLLASSABILE + CARD SCORREVOLI
                Card(
                    modifier = Modifier
                        .then(
                            if (isTabletPortrait) {
                                Modifier
                                    .widthIn(max = 680.dp)
                                    .fillMaxWidth(0.85f)
                                    .align(Alignment.CenterHorizontally)
                            } else {
                                Modifier.fillMaxWidth()
                            }
                        )
                        .weight(1f)
                        .nestedScroll(heroNestedScrollConnection),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 1. Hero Card sviluppatore che si compatta allo scroll
                        CollapsingDeveloperHeroCard(
                            collapseProgress = collapseAnimatable.value
                        )

                        // 2. Sezione inferiore scorrevole (Offrimi un caffè + I mecenati)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(cardsScrollState),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CoffeeSupportCard(compact = false)

                            SupportersAccessCard(
                                onClick = onNavigateToSupporters,
                                compact = false
                            )
                        }
                    }
                }
            }
        }
    }