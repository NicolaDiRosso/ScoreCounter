    package com.n380.scorecounter.ui.home

    // ====================================================================
    // 1. AREA IMPORTAZIONI E LIBRERIE
    // ====================================================================
    import android.content.Intent // Apertura client email e link esterni (GitHub / Privacy Policy)
    import android.content.res.Configuration // Rilevamento orientamento schermo (Portrait / Landscape)
    import android.net.Uri // Parsing URI mailto e link HTTPS
    import androidx.activity.compose.BackHandler // Supporto tasto/gesture nativa "Indietro"
    import androidx.compose.foundation.BorderStroke // Bordi sottili per Surface e pulsanti Material 3
    import androidx.compose.foundation.layout.Arrangement
    import androidx.compose.foundation.layout.Box
    import androidx.compose.foundation.layout.Column
    import androidx.compose.foundation.layout.PaddingValues
    import androidx.compose.foundation.layout.Row
    import androidx.compose.foundation.layout.Spacer
    import androidx.compose.foundation.layout.displayCutoutPadding
    import androidx.compose.foundation.layout.fillMaxSize
    import androidx.compose.foundation.layout.fillMaxWidth
    import androidx.compose.foundation.layout.height
    import androidx.compose.foundation.layout.navigationBarsPadding
    import androidx.compose.foundation.layout.padding
    import androidx.compose.foundation.layout.size
    import androidx.compose.foundation.layout.statusBarsPadding
    import androidx.compose.foundation.layout.width
    import androidx.compose.foundation.layout.widthIn
    import androidx.compose.foundation.rememberScrollState
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.foundation.verticalScroll
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.filled.AutoAwesome
    import androidx.compose.material.icons.filled.Check
    import androidx.compose.material.icons.filled.Code
    import androidx.compose.material.icons.filled.Email
    import androidx.compose.material.icons.filled.Policy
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
    import androidx.compose.runtime.getValue
    import androidx.compose.runtime.mutableStateOf
    import androidx.compose.runtime.remember
    import androidx.compose.runtime.setValue
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.hapticfeedback.HapticFeedbackType
    import androidx.compose.ui.platform.LocalConfiguration
    import androidx.compose.ui.platform.LocalContext
    import androidx.compose.ui.platform.LocalHapticFeedback
    import androidx.compose.ui.res.stringResource
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.unit.Dp
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.sp
    import com.n380.scorecounter.R
    import com.n380.scorecounter.ui.common.AppBackground
    import com.n380.scorecounter.ui.common.AutoResizedText
    import com.n380.scorecounter.viewmodel.MatchViewModel

    // URL ufficiali del progetto
    private const val FEEDBACK_EMAIL_URI = "mailto:scorecounter.feedback@gmail.com"
    private const val GITHUB_REPO_URL = "https://github.com/NicolaDiRosso/ScoreCounter"
    private const val PRIVACY_POLICY_URL = "https://github.com/NicolaDiRosso/ScoreCounter/blob/master/PRIVACY_POLICY.md"

    /**
     * ====================================================================
     * SCHERMATA DEDICATA: INFO E SUPPORTO (AboutAppScreen)
     * ====================================================================
     * Schermata a schermo intero integrata nel grafo di navigazione con
     * supporto alla gesture nativa "Indietro" (BackHandler) e animazioni
     * predittive del NavHost.
     *
     * Adotta il Design System Material 3 Expressive con tavola contenitiva
     * esterna (`surfaceVariant`) e 3 card interne unificate, delegando il
     * layout orizzontale su misura al file `AboutAppScreenLandscape.kt`:
     * 1. `AboutFeaturesCard`: vetrina interattiva con 5 miniature vettoriali
     *    animate (`AboutAppShowcaseSection`).
     * 2. `AboutSupportCard`: segnalazione bug e invio suggerimenti via email.
     * 3. `AboutTransparencyCard`: informativa offline/open-source + link GitHub/Privacy.
     */
    @Composable
    fun AboutAppScreen(
        viewModel: MatchViewModel,
        onNavigateBack: () -> Unit
    ) {
        // Rileva se il dispositivo è attualmente in orientamento orizzontale
        val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

        // Intercettazione tasto fisico o gesture swipe "Indietro"
        BackHandler {
            onNavigateBack()
        }

        Box(modifier = Modifier.fillMaxSize()) {
            // SFONDO DINAMICO E ANIMATO DELL'APPLICAZIONE (riutilizzato da AppBackground.kt)
            AppBackground(style = viewModel.backgroundStyle)

            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.Transparent
            ) {
                if (isLandscape) {
                    AboutAppScreenLandscape(onNavigateBack = onNavigateBack)
                } else {
                    AboutAppScreenPortrait(onNavigateBack = onNavigateBack)
                }
            }
        }
    }

    /**
     * ====================================================================
     * CARD 1: VETRINA ANIMATA MATERIAL YOU ("COSA PUOI FARE")
     * ====================================================================
     * Ospita direttamente il carosello animato `AboutAppShowcaseSection`
     * (definito in `AboutAppShowcaseComponents.kt`) sotto l'intestazione.
     *
     * Il parametro `compact` riduce padding e font su smartphone Landscape,
     * mentre `isTablet` centra verticalmente la vetrina su schermi ampi.
     */
    @Composable
    internal fun AboutFeaturesCard(
        compact: Boolean = false,
        isTablet: Boolean = false,
        modifier: Modifier = Modifier
    ) {
        val primaryColor = MaterialTheme.colorScheme.primary

        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(if (isTablet) 22.dp else 20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (isTablet) 18.dp else if (compact) 10.dp else 16.dp),
                verticalArrangement = Arrangement.spacedBy(if (isTablet) 14.dp else if (compact) 6.dp else 12.dp)
            ) {
                // Intestazione con icona incorniciata e titolo in colore primary
                SectionTitleWithBorderedIcon(
                    icon = Icons.Filled.AutoAwesome,
                    title = stringResource(R.string.sottotitolo_cosa_puoi_fare),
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

                // Centra verticalmente il carosello animato quando la card occupa tutta l'altezza su Tablet
                if (isTablet) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        // Vetrina interattiva con 5 miniature animate adattate ai colori del tema
                        AboutAppShowcaseSection(compact = false)
                    }
                } else {
                    // Vetrina interattiva con 5 miniature animate adattate ai colori del tema
                    AboutAppShowcaseSection(compact = compact)
                }
            }
        }
    }

    /**
     * ====================================================================
     * CARD 2: SUPPORTO, SEGNALAZIONE BUG E SUGGERIMENTI
     * ====================================================================
     * Card condivisa tra Portrait, Smartphone Landscape e Tablet Landscape.
     */
    @Composable
    internal fun AboutSupportCard(
        compact: Boolean = false,
        isTablet: Boolean = false,
        modifier: Modifier = Modifier
    ) {
        val context = LocalContext.current
        val haptic = LocalHapticFeedback.current
        val emailSubject = stringResource(R.string.oggetto_email_feedback)
        val primaryColor = MaterialTheme.colorScheme.primary

        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(if (isTablet) 22.dp else 20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (isTablet) 18.dp else if (compact) 10.dp else 16.dp),
                // Su Tablet distribuisce gli elementi lungo l'altezza evitando spazi vuoti
                verticalArrangement = if (isTablet) {
                    Arrangement.SpaceBetween
                } else {
                    Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
                }
            ) {
                SectionTitleWithBorderedIcon(
                    icon = Icons.Filled.Email,
                    title = stringResource(R.string.msg_vinca_il_migliore),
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

                // Paragrafo descrittivo a contrasto pieno (onSurface)
                Text(
                    text = stringResource(R.string.msg_segnalazione_bug),
                    style = when {
                        isTablet -> MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp)
                        compact -> MaterialTheme.typography.bodySmall
                        else -> MaterialTheme.typography.bodyMedium
                    },
                    color = MaterialTheme.colorScheme.onSurface // Contrasto pieno anziché grigio attenuato
                )

                // Pulsante primario tonale (primaryContainer) per dare massimo risalto all'invio segnalazione
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        // Prepara l'intent mailto precompilando destinatario e oggetto
                        val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse(FEEDBACK_EMAIL_URI)
                            putExtra(Intent.EXTRA_SUBJECT, emailSubject)
                        }
                        try {
                            context.startActivity(emailIntent)
                        } catch (_: Exception) {
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isTablet) 50.dp else if (compact) 36.dp else 46.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Email,
                        contentDescription = null,
                        modifier = Modifier.size(if (isTablet) 20.dp else if (compact) 15.dp else 18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    AutoResizedText(
                        text = stringResource(R.string.btn_invia_segnalazione),
                        fontWeight = FontWeight.Bold,
                        style = if (isTablet) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }

    /**
     * ====================================================================
     * CARD 3: TRASPARENZA DEL PROGETTO E LINK ESTERNI
     * ====================================================================
     * Card condivisa tra Portrait, Smartphone Landscape e Tablet Landscape.
     */
    @Composable
    internal fun AboutTransparencyCard(
        compact: Boolean = false,
        isTablet: Boolean = false,
        modifier: Modifier = Modifier
    ) {
        val context = LocalContext.current
        val haptic = LocalHapticFeedback.current
        val primaryColor = MaterialTheme.colorScheme.primary

        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(if (isTablet) 22.dp else 20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (isTablet) 18.dp else if (compact) 10.dp else 16.dp),
                // Su Tablet allinea i pulsanti GitHub e Privacy Policy al bordo inferiore della card
                verticalArrangement = if (isTablet) {
                    Arrangement.SpaceBetween
                } else {
                    Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
                }
            ) {
                SectionTitleWithBorderedIcon(
                    icon = Icons.Filled.VerifiedUser,
                    title = stringResource(R.string.titolo_trasparenza_progetto),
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

                // Paragrafo descrittivo a contrasto pieno (onSurface)
                Text(
                    text = stringResource(R.string.msg_trasparenza_progetto),
                    style = when {
                        isTablet -> MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp)
                        compact -> MaterialTheme.typography.bodySmall
                        else -> MaterialTheme.typography.bodyMedium
                    },
                    color = MaterialTheme.colorScheme.onSurface // Contrasto pieno anziché grigio attenuato
                )

                // Riga inferiore con i due pulsanti affiancati (GitHub e Privacy Policy)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Apertura repository pubblica GitHub
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_REPO_URL))
                            try {
                                context.startActivity(intent)
                            } catch (_: Exception) {
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(if (isTablet) 48.dp else if (compact) 35.dp else 44.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Code,
                            contentDescription = null,
                            modifier = Modifier.size(if (isTablet) 19.dp else if (compact) 14.dp else 17.dp),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.width(6.dp))
                        AutoResizedText(
                            text = stringResource(R.string.btn_github),
                            style = if (isTablet) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Apertura documento Privacy Policy
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY_URL))
                            try {
                                context.startActivity(intent)
                            } catch (_: Exception) {
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(if (isTablet) 48.dp else if (compact) 35.dp else 44.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Policy,
                            contentDescription = null,
                            modifier = Modifier.size(if (isTablet) 19.dp else if (compact) 14.dp else 17.dp),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.width(6.dp))
                        AutoResizedText(
                            text = stringResource(R.string.btn_privacy_policy),
                            style = if (isTablet) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }

    /**
     * ====================================================================
     * PULSANTE PRINCIPALE CONDIVISO: "INIZIA A GIOCARE!"
     * ====================================================================
     * Include la protezione `isClosing` per prevenire doppi click rapidi
     * durante l'animazione di chiusura della schermata.
     */
    @Composable
    private fun StartPlayingButton(
        onNavigateBack: () -> Unit,
        buttonHeight: Dp,
        modifier: Modifier = Modifier
    ) {
        val haptic = LocalHapticFeedback.current
        var isClosing by remember { mutableStateOf(false) }

        Button(
            onClick = {
                if (!isClosing) {
                    isClosing = true
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    onNavigateBack()
                }
            },
            modifier = modifier
                .fillMaxWidth()
                .height(buttonHeight),
            shape = RoundedCornerShape(20.dp),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = if (buttonHeight > 58.dp) 8.dp else 4.dp
            ),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                modifier = Modifier.size(if (buttonHeight > 58.dp) 22.dp else 19.dp)
            )
            Spacer(Modifier.width(8.dp))
            AutoResizedText(
                text = stringResource(R.string.btn_inizia_a_giocare),
                fontWeight = FontWeight.Bold,
                style = if (buttonHeight > 58.dp) {
                    MaterialTheme.typography.titleLarge
                } else {
                    MaterialTheme.typography.titleMedium
                }
            )
        }
    }

    /**
     * ====================================================================
     * DOCK INFERIORE ANCORATO (Condiviso tra Portrait e Landscape)
     * ====================================================================
     * Adatta automaticamente altezza del pulsante, padding verticale e
     * larghezza massima del contenuto in base al form factor attivo.
     */
    @Composable
    internal fun AboutBottomActionBar(
        onNavigateBack: () -> Unit,
        buttonHeight: Dp = 72.dp,
        maxContentWidth: Dp = 680.dp,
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
                StartPlayingButton(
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
     */
    @Composable
    internal fun AboutAppScreenPortrait(
        onNavigateBack: () -> Unit
    ) {
        val configuration = LocalConfiguration.current
        val isTabletPortrait = configuration.screenWidthDp >= 600

        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .displayCutoutPadding(),
            containerColor = Color.Transparent,
            bottomBar = {
                AboutBottomActionBar(
                    onNavigateBack = onNavigateBack,
                    buttonHeight = 72.dp,
                    maxContentWidth = 680.dp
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
                // TITOLO DEDICATO IN ALTO A SINISTRA ("Info e supporto")
                AutoResizedText(
                    text = stringResource(R.string.titolo_info_app),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 4.dp)
                )

                // GRANDE TAVOLO CONTENITIVO (Outer Card) CON LE 3 SCHEDE INFORMATIVE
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
                        .weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AboutFeaturesCard(compact = false)

                        AboutSupportCard(compact = false)

                        AboutTransparencyCard(compact = false)
                    }
                }
            }
        }
    }