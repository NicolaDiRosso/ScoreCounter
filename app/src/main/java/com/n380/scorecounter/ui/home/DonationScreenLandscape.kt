    package com.n380.scorecounter.ui.home

    // ====================================================================
    // 1. AREA IMPORTAZIONI E LIBRERIE
    // ====================================================================
    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.background
    import androidx.compose.foundation.layout.Arrangement
    import androidx.compose.foundation.layout.Column
    import androidx.compose.foundation.layout.Row
    import androidx.compose.foundation.layout.Spacer
    import androidx.compose.foundation.layout.displayCutoutPadding
    import androidx.compose.foundation.layout.fillMaxHeight
    import androidx.compose.foundation.layout.fillMaxSize
    import androidx.compose.foundation.layout.fillMaxWidth
    import androidx.compose.foundation.layout.padding
    import androidx.compose.foundation.layout.size
    import androidx.compose.foundation.layout.statusBarsPadding
    import androidx.compose.foundation.layout.widthIn
    import androidx.compose.foundation.rememberScrollState
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.foundation.verticalScroll
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.filled.VerifiedUser
    import androidx.compose.material3.Card
    import androidx.compose.material3.CardDefaults
    import androidx.compose.material3.Icon
    import androidx.compose.material3.MaterialTheme
    import androidx.compose.material3.Scaffold
    import androidx.compose.material3.Surface
    import androidx.compose.material3.Text
    import androidx.compose.runtime.Composable
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.graphics.Brush
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.platform.LocalConfiguration
    import androidx.compose.ui.res.stringResource
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.text.style.TextAlign
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.sp
    import com.n380.scorecounter.R
    import com.n380.scorecounter.ui.common.AutoResizedText

    /**
     * ====================================================================
     * LAYOUT ORIZZONTALE DEDICATO (DonationScreenLandscape)
     * ====================================================================
     * Separa nettamente due esperienze su misura in base al form factor:
     * 1. **Smartphone Landscape**:
     *    - Colonna sinistra (`0.42f`): Hero Card profilo compatta e mai tagliata.
     *    - Colonna destra (`0.58f`): "Offrimi un caffè" + "I mecenati" impilati.
     * 2. **Tablet Landscape** (`width >= 840dp && height >= 500dp`):
     *    - Griglia Bento simmetrica a tutta altezza (`fillMaxHeight()`) con
     *      avatar grande centrato, tipografia Tablet e vetrina animata ampia.
     */
    @Composable
    internal fun DonationScreenLandscape(
        onNavigateBack: () -> Unit,
        onNavigateToSupporters: () -> Unit
    ) {
        val configuration = LocalConfiguration.current
        val isTabletLandscape = configuration.screenWidthDp >= 840 && configuration.screenHeightDp >= 500

        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .displayCutoutPadding(),
            containerColor = Color.Transparent,
            bottomBar = {
                DonationBottomActionBar(
                    onNavigateBack = onNavigateBack,
                    buttonHeight = if (isTabletLandscape) 62.dp else 46.dp,
                    maxContentWidth = if (isTabletLandscape) 1140.dp else 960.dp
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(
                        horizontal = if (isTabletLandscape) 24.dp else 16.dp,
                        vertical = if (isTabletLandscape) 14.dp else 6.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(if (isTabletLandscape) 12.dp else 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Intestazione allineata al bordo sinistro del contenitore principale
                Row(
                    modifier = Modifier
                        .widthIn(max = if (isTabletLandscape) 1140.dp else 960.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AutoResizedText(
                        text = stringResource(R.string.titolo_donazione),
                        style = if (isTabletLandscape) {
                            MaterialTheme.typography.headlineLarge
                        } else {
                            MaterialTheme.typography.headlineSmall
                        },
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // Contenitore principale (Outer Card) con delega al layout specifico
                Card(
                    modifier = Modifier
                        .widthIn(max = if (isTabletLandscape) 1140.dp else 960.dp)
                        .fillMaxWidth()
                        .weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                ) {
                    if (isTabletLandscape) {
                        TabletLandscapeBentoGrid(
                            onNavigateToSupporters = onNavigateToSupporters
                        )
                    } else {
                        SmartphoneLandscapeSplitGrid(
                            onNavigateToSupporters = onNavigateToSupporters
                        )
                    }
                }
            }
        }
    }

    /**
     * ====================================================================
     * 1. GRIGLIA SMARTPHONE LANDSCAPE (42% SINISTRA / 58% DESTRA)
     * ====================================================================
     * - Colonna sinistra: Hero Card sviluppatore completa, allineata in alto
     *   (`Arrangement.Top`) così il saluto non viene mai tagliato su schermi bassi.
     * - Colonna destra: "Offrimi un caffè" + "I mecenati" insieme.
     */
    @Composable
    private fun SmartphoneLandscapeSplitGrid(
        onNavigateToSupporters: () -> Unit
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            // COLONNA SINISTRA (42%): HERO CARD SVILUPPATORE COMPLETA
            Column(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Top
            ) {
                SmartphoneLandscapeHeroCard()
            }

            // COLONNA DESTRA (58%): OFFRIMI UN CAFFÈ + I MECENATI
            Column(
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CoffeeSupportCard(compact = true)

                SupportersAccessCard(
                    onClick = onNavigateToSupporters,
                    compact = true
                )
            }
        }
    }

    /**
     * ====================================================================
     * HERO CARD DEDICATA A SMARTPHONE LANDSCAPE
     * ====================================================================
     * Posiziona l'avatar compatto (`48.dp`) accanto al saluto in modo da
     * mostrare foto, descrizione completa e badge Ad-Free senza tagli verticali.
     */
    @Composable
    private fun SmartphoneLandscapeHeroCard() {
        val primaryColor = MaterialTheme.colorScheme.primary

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.25f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = 0.12f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Riga intestazione: Avatar + "Ciao, sono Nicola! 👋"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DeveloperAnimatedAvatar(avatarSize = 46.dp)

                    AutoResizedText(
                        text = stringResource(R.string.msg_donazione_saluto),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = primaryColor,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Testo introduttivo a tutta larghezza
                Text(
                    text = stringResource(R.string.msg_donazione_intro_breve),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Pillola inferiore: Garanzia 100% senza pubblicità, per sempre
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.30f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(15.dp)
                        )

                        AutoResizedText(
                            text = stringResource(R.string.msg_donazione_promessa),
                            style = MaterialTheme.typography.labelMedium,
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
     * 2. GRIGLIA BENTO TABLET LANDSCAPE (43% SINISTRA / 57% DESTRA)
     * ====================================================================
     * Riempie armoniosamente tutta l'altezza dell'Outer Card senza spazi vuoti:
     * - Colonna sinistra (`0.43f`): Card Profilo alta quanto l'intera griglia,
     *   con avatar grande centrato (`92.dp`), tipografia Tablet e garanzia
     *   Ad-Free ancorata in basso.
     * - Colonna destra (`0.57f`): "Offrimi un caffè" (`weight(1f)`) sopra +
     *   "I mecenati" allineato al bordo inferiore della colonna sinistra.
     */
    @Composable
    private fun TabletLandscapeBentoGrid(
        onNavigateToSupporters: () -> Unit
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // COLONNA SINISTRA (43%): HERO CARD TABLET A TUTTA ALTEZZA
            TabletLandscapeHeroCard(
                modifier = Modifier
                    .weight(0.43f)
                    .fillMaxHeight()
            )

            // COLONNA DESTRA (57%): OFFRIMI UN CAFFÈ + I MECENATI ALLINEATI AI BORDI
            Column(
                modifier = Modifier
                    .weight(0.57f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CoffeeSupportCard(
                    compact = false,
                    isTablet = true,
                    modifier = Modifier.weight(1f)
                )

                SupportersAccessCard(
                    onClick = onNavigateToSupporters,
                    compact = false,
                    isTablet = true
                )
            }
        }
    }

    /**
     * ====================================================================
     * HERO CARD DEDICATA A TABLET LANDSCAPE
     * ====================================================================
     */
    @Composable
    private fun TabletLandscapeHeroCard(
        modifier: Modifier = Modifier
    ) {
        val primaryColor = MaterialTheme.colorScheme.primary

        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.25f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = 0.12f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Spacer(modifier = Modifier.weight(0.35f))

                // Avatar grande centrato per valorizzare la foto su schermo Tablet
                DeveloperAnimatedAvatar(avatarSize = 92.dp)

                // Saluto grande centrato
                AutoResizedText(
                    text = stringResource(R.string.msg_donazione_saluto),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    color = primaryColor
                )

                // Descrizione ariosa con interlinea calibrata per Tablet
                Text(
                    text = stringResource(R.string.msg_donazione_intro_breve),
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.weight(0.65f))

                // Garanzia 100% senza pubblicità ancorata in basso
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.30f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )

                        AutoResizedText(
                            text = stringResource(R.string.msg_donazione_promessa),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }