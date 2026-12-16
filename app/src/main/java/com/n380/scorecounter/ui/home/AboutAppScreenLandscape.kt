    package com.n380.scorecounter.ui.home

    // ====================================================================
    // 1. AREA IMPORTAZIONI E LIBRERIE
    // ====================================================================
    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.layout.Arrangement
    import androidx.compose.foundation.layout.Column
    import androidx.compose.foundation.layout.Row
    import androidx.compose.foundation.layout.displayCutoutPadding
    import androidx.compose.foundation.layout.fillMaxHeight
    import androidx.compose.foundation.layout.fillMaxSize
    import androidx.compose.foundation.layout.fillMaxWidth
    import androidx.compose.foundation.layout.padding
    import androidx.compose.foundation.layout.statusBarsPadding
    import androidx.compose.foundation.layout.widthIn
    import androidx.compose.foundation.rememberScrollState
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.foundation.verticalScroll
    import androidx.compose.material3.Card
    import androidx.compose.material3.CardDefaults
    import androidx.compose.material3.MaterialTheme
    import androidx.compose.material3.Scaffold
    import androidx.compose.runtime.Composable
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.platform.LocalConfiguration
    import androidx.compose.ui.res.stringResource
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.unit.dp
    import com.n380.scorecounter.R
    import com.n380.scorecounter.ui.common.AutoResizedText

    /**
     * ====================================================================
     * LAYOUT ORIZZONTALE DEDICATO: INFO E SUPPORTO (AboutAppScreenLandscape)
     * ====================================================================
     * Replica l'architettura bilanciata di `DonationScreenLandscape.kt`
     * con titolo in alto a sinistra, contenitore unico (`surfaceVariant`)
     * e dock inferiore ancorato (`AboutBottomActionBar`), invertendo i
     * pannelli per dare pieno respiro alla vetrina interattiva:
     * - **Colonna sinistra**: Segnalazione bug (`AboutSupportCard`) +
     *   Trasparenza open source (`AboutTransparencyCard`).
     * - **Colonna destra**: Vetrina animata *"Cosa puoi fare"*
     *   (`AboutFeaturesCard`) estesa a tutta altezza.
     */
    @Composable
    internal fun AboutAppScreenLandscape(
        onNavigateBack: () -> Unit
    ) {
        val configuration = LocalConfiguration.current
        // Distingue i tablet orizzontali dagli smartphone ruotati in landscape
        val isTabletLandscape = configuration.screenWidthDp >= 840 && configuration.screenHeightDp >= 500

        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .displayCutoutPadding(),
            containerColor = Color.Transparent,
            bottomBar = {
                // Dock inferiore ancorato allo schermo con pulsante "Inizia a giocare!"
                AboutBottomActionBar(
                    onNavigateBack = onNavigateBack,
                    buttonHeight = if (isTabletLandscape) 62.dp else 46.dp,
                    maxContentWidth = if (isTabletLandscape) 920.dp else 760.dp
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
                // Intestazione "Info e supporto" allineata al bordo sinistro del contenitore principale
                Row(
                    modifier = Modifier
                        .widthIn(max = if (isTabletLandscape) 1140.dp else 960.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AutoResizedText(
                        text = stringResource(R.string.titolo_info_app),
                        style = if (isTabletLandscape) {
                            MaterialTheme.typography.headlineLarge
                        } else {
                            MaterialTheme.typography.headlineSmall
                        },
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // Tavolo contenitivo principale (Outer Card) con delega al form factor corrente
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
                        TabletLandscapeInfoBentoGrid()
                    } else {
                        SmartphoneLandscapeInfoSplitGrid()
                    }
                }
            }
        }
    }

    /**
     * ====================================================================
     * 1. GRIGLIA SMARTPHONE LANDSCAPE (45% SINISTRA / 55% DESTRA)
     * ====================================================================
     * - Colonna sinistra (`0.45f`): Card Supporto + Card Trasparenza impilate,
     *   con scroll di sicurezza per lingue più verbose o schermi molto bassi.
     * - Colonna destra (`0.55f`): Card "Cosa puoi fare" a tutta altezza
     *   affinché la vetrina animata sia interamente visibile senza tagli.
     */
    @Composable
    private fun SmartphoneLandscapeInfoSplitGrid() {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            // COLONNA SINISTRA (45%): SEGNALAZIONE BUG + TRASPARENZA OPEN SOURCE
            Column(
                modifier = Modifier
                    .weight(0.45f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AboutSupportCard(compact = true)

                AboutTransparencyCard(compact = true)
            }

            // COLONNA DESTRA (55%): VETRINA INTERATTIVA "COSA PUOI FARE"
            Column(
                modifier = Modifier
                    .weight(0.55f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center
            ) {
                AboutFeaturesCard(
                    compact = true,
                    modifier = Modifier.fillMaxHeight()
                )
            }
        }
    }

    /**
     * ====================================================================
     * 2. GRIGLIA BENTO TABLET LANDSCAPE (44% SINISTRA / 56% DESTRA)
     * ====================================================================
     * Riempie armoniosamente tutta l'altezza del contenitore senza spazi vuoti:
     * - Colonna sinistra (`0.44f`): Card Supporto (`weight(1f)`) e Card
     *   Trasparenza (`weight(1f)`) distribuite equamente in verticale.
     * - Colonna destra (`0.56f`): Card Vetrina "Cosa puoi fare" estesa a
     *   tutta altezza (`fillMaxHeight()`) con il carosello centrato.
     */
    @Composable
    private fun TabletLandscapeInfoBentoGrid() {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // COLONNA SINISTRA (44%): DUE CARD EQUILIBRATE A TUTTA ALTEZZA
            Column(
                modifier = Modifier
                    .weight(0.44f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AboutSupportCard(
                    compact = false,
                    isTablet = true,
                    modifier = Modifier.weight(1f)
                )

                AboutTransparencyCard(
                    compact = false,
                    isTablet = true,
                    modifier = Modifier.weight(1f)
                )
            }

            // COLONNA DESTRA (56%): VETRINA INTERATTIVA "COSA PUOI FARE" A TUTTA ALTEZZA
            AboutFeaturesCard(
                compact = false,
                isTablet = true,
                modifier = Modifier
                    .weight(0.56f)
                    .fillMaxHeight()
            )
        }
    }