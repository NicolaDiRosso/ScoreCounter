package com.n380.scorecounter.ui.home

// ====================================================================
// 1. AREA IMPORTAZIONI E LIBRERIE
// ====================================================================
import android.content.Intent // Apertura client email e link esterni (GitHub / Privacy Policy)
import android.content.res.Configuration // Rilevamento orientamento schermo (Portrait / Landscape)
import android.net.Uri // Parsing URI mailto e link HTTPS
import androidx.activity.compose.BackHandler // Supporto tasto/gesture nativa "Indietro"
import androidx.compose.foundation.BorderStroke // Bordi sottili per Surface e pulsanti Material 3
import androidx.compose.foundation.background // Sfumatura sottile nelle card informative
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
 * esterna (`surfaceVariant`) e 3 card interne unificate, calibrato
 * sia per Smartphone sia per Tablet in Portrait e Landscape split-screen.
 */
@Composable
fun AboutAppScreen(
    viewModel: MatchViewModel,
    onNavigateBack: () -> Unit
) {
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
 * RIGA FUNZIONALITÀ CON MINI-BADGE ICONA (Gerarchia Tipografica Equilibrata)
 * ====================================================================
 * Sostituito il grassetto pesante ("SemiBold") con un peso normale ("Normal")
 * ed elevato il contrasto del testo al colore principale (`onSurface`),
 * garantendo leggibilità ottimale in tema chiaro e scuro senza effetto "muro di testo".
 */
@Composable
private fun AboutFeatureItem(
    icon: ImageVector,
    text: String,
    compact: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
    ) {
        Surface(
            modifier = Modifier.size(if (compact) 26.dp else 30.dp),
            shape = RoundedCornerShape(9.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.20f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(if (compact) 15.dp else 17.dp)
                )
            }
        }

        Text(
            text = text,
            style = if (compact) {
                MaterialTheme.typography.bodySmall
            } else {
                MaterialTheme.typography.bodyMedium
            },
            fontWeight = FontWeight.Normal, // 🧠 Gerarchia equilibrata (peso normale anziché tutto in grassetto)
            color = MaterialTheme.colorScheme.onSurface, // 🧠 Contrasto pieno adattivo
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * ====================================================================
 * CARD 1 UNIFICATA: INTRODUZIONE + SEZIONE "COSA PUOI FARE"
 * ====================================================================
 */
@Composable
private fun AboutFeaturesCard(
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
    ) {
        Column(
            modifier = Modifier.padding(if (compact) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
        ) {
            // Intestazione con icona incorniciata e titolo in colore primary
            SectionTitleWithBorderedIcon(
                icon = Icons.Filled.AutoAwesome,
                title = stringResource(R.string.sottotitolo_cosa_puoi_fare),
                iconTint = primaryColor,
                iconContainerColor = primaryColor.copy(alpha = 0.12f),
                iconBorderColor = primaryColor.copy(alpha = 0.35f),
                titleColor = primaryColor,
                titleStyle = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                compact = compact
            )

            // Frase di descrizione breve e incisiva con contrasto pieno (onSurface)
            Text(
                text = stringResource(R.string.desc_informazioni_app),
                style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface // 🧠 Contrasto pieno anziché grigio attenuato
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

            // Elenco delle funzionalità
            AboutFeatureItem(
                icon = Icons.Filled.Whatshot,
                text = stringResource(R.string.feature_registra_partite),
                compact = compact
            )
            AboutFeatureItem(
                icon = Icons.Filled.Insights,
                text = stringResource(R.string.feature_analizza_grafici),
                compact = compact
            )
            AboutFeatureItem(
                icon = Icons.Filled.EmojiEvents,
                text = stringResource(R.string.feature_assegna_titoli),
                compact = compact
            )
            AboutFeatureItem(
                icon = Icons.Filled.BarChart,
                text = stringResource(R.string.feature_statistiche_duelli),
                compact = compact
            )
            AboutFeatureItem(
                icon = Icons.Filled.Share,
                text = stringResource(R.string.feature_condividi_backup),
                compact = compact
            )
        }
    }
}

/**
 * ====================================================================
 * CARD 2: SUPPORTO, SEGNALAZIONE BUG E SUGGERIMENTI
 * ====================================================================
 */
@Composable
private fun AboutSupportCard(
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val emailSubject = stringResource(R.string.oggetto_email_feedback)
    val primaryColor = MaterialTheme.colorScheme.primary

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
        ) {
            SectionTitleWithBorderedIcon(
                icon = Icons.Filled.Email,
                title = stringResource(R.string.msg_vinca_il_migliore),
                iconTint = primaryColor,
                iconContainerColor = primaryColor.copy(alpha = 0.12f),
                iconBorderColor = primaryColor.copy(alpha = 0.35f),
                titleColor = primaryColor,
                titleStyle = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                compact = compact
            )

            // Paragrafo descrittivo a contrasto pieno (onSurface)
            Text(
                text = stringResource(R.string.msg_segnalazione_bug),
                style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface // 🧠 Contrasto pieno anziché grigio attenuato
            )

            // 🧠 RISALTO PULSANTE PRIMARIO: Sostituito OutlinedButton con Button solido tonale (primaryContainer)
            // per dare massima visibilità e importanza all'azione di invio segnalazione.
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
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
                    .height(if (compact) 40.dp else 46.dp),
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
                    modifier = Modifier.size(if (compact) 16.dp else 18.dp)
                )
                Spacer(Modifier.width(8.dp))
                AutoResizedText(
                    text = stringResource(R.string.btn_invia_segnalazione),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

/**
 * ====================================================================
 * CARD 3: TRASPARENZA DEL PROGETTO E LINK ESTERNI
 * ====================================================================
 */
@Composable
private fun AboutTransparencyCard(
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val primaryColor = MaterialTheme.colorScheme.primary

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
        ) {
            SectionTitleWithBorderedIcon(
                icon = Icons.Filled.VerifiedUser,
                title = stringResource(R.string.titolo_trasparenza_progetto),
                iconTint = primaryColor,
                iconContainerColor = primaryColor.copy(alpha = 0.12f),
                iconBorderColor = primaryColor.copy(alpha = 0.35f),
                titleColor = primaryColor,
                titleStyle = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                compact = compact
            )

            // Paragrafo descrittivo a contrasto pieno (onSurface)
            Text(
                text = stringResource(R.string.msg_trasparenza_progetto),
                style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface // 🧠 Contrasto pieno anziché grigio attenuato
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
                        .height(if (compact) 38.dp else 44.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Code,
                        contentDescription = null,
                        modifier = Modifier.size(if (compact) 15.dp else 17.dp),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.width(6.dp))
                    AutoResizedText(
                        text = stringResource(R.string.btn_github),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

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
                        .height(if (compact) 38.dp else 44.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Policy,
                        contentDescription = null,
                        modifier = Modifier.size(if (compact) 15.dp else 17.dp),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.width(6.dp))
                    AutoResizedText(
                        text = stringResource(R.string.btn_privacy_policy),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

/**
 * PULSANTE PRINCIPALE CONDIVISO: "INIZIA A GIOCARE!"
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
            defaultElevation = if (buttonHeight > 60.dp) 8.dp else 6.dp
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    ) {
        Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = null,
            modifier = Modifier.size(if (buttonHeight > 60.dp) 22.dp else 20.dp)
        )
        Spacer(Modifier.width(8.dp))
        AutoResizedText(
            text = stringResource(R.string.btn_inizia_a_giocare),
            fontWeight = FontWeight.Bold,
            style = if (buttonHeight > 60.dp) {
                MaterialTheme.typography.titleLarge
            } else {
                MaterialTheme.typography.titleMedium
            }
        )
    }
}

/**
 * DOCK INFERIORE ANCORATO PER PORTRAIT
 */
@Composable
private fun AboutBottomActionBar(
    onNavigateBack: () -> Unit,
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
                .padding(horizontal = 16.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            StartPlayingButton(
                onNavigateBack = onNavigateBack,
                buttonHeight = 72.dp,
                modifier = Modifier.widthIn(max = 680.dp)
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
            AboutBottomActionBar(onNavigateBack = onNavigateBack)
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

/**
 * ====================================================================
 * LAYOUT ORIZZONTALE (Landscape Split-Screen) — SMARTPHONE E TABLET
 * ====================================================================
 */
@Composable
internal fun AboutAppScreenLandscape(
    onNavigateBack: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val isTabletLandscape = configuration.screenWidthDp >= 840 && configuration.screenHeightDp >= 500
    val panelSpacing = if (isTabletLandscape) 16.dp else 14.dp

    Row(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(panelSpacing)
    ) {
        // PANNELLO SINISTRO (42%): TITOLO "Info e supporto", CARD FEATURES + CTA IN BASSO
        Column(
            modifier = Modifier
                .weight(0.42f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            AutoResizedText(
                text = stringResource(R.string.titolo_info_app),
                style = if (isTabletLandscape) {
                    MaterialTheme.typography.headlineLarge
                } else {
                    MaterialTheme.typography.headlineMedium
                },
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp, start = 2.dp)
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(bottom = 10.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (isTabletLandscape) 14.dp else 10.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    AboutFeaturesCard(compact = !isTabletLandscape)
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.95f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                StartPlayingButton(
                    onNavigateBack = onNavigateBack,
                    buttonHeight = 52.dp
                )
            }
        }

        // PANNELLO DESTRO (58%): CARD SUPPORTO + CARD TRASPARENZA
        Card(
            modifier = Modifier
                .weight(0.58f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (isTabletLandscape) 14.dp else 10.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(if (isTabletLandscape) 12.dp else 8.dp)
            ) {
                AboutSupportCard(compact = !isTabletLandscape)

                AboutTransparencyCard(compact = !isTabletLandscape)
            }
        }
    }
}
