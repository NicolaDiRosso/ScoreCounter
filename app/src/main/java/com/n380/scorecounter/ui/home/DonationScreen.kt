package com.n380.scorecounter.ui.home

// ====================================================================
// 1. AREA IMPORTAZIONI E LIBRERIE
// ====================================================================
import android.content.Intent // Apertura link esterni (PayPal)
import android.content.res.Configuration // Rilevamento orientamento Portrait / Landscape
import android.net.Uri // Parsing URI PayPal
import androidx.activity.compose.BackHandler // Supporto gesture nativa "Indietro"
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.n380.scorecounter.R
import com.n380.scorecounter.ui.common.AppBackground
import com.n380.scorecounter.ui.common.AutoResizedText
import com.n380.scorecounter.viewmodel.MatchViewModel

// URL ufficiale per la donazione PayPal
private const val PAYPAL_DONATION_URL = "https://www.paypal.com/donate/?hosted_button_id=XJF97D5YQ5SXE"

/**
 * ====================================================================
 * SCHERMATA DEDICATA: DONAZIONI E SOSTENITORI (DonationScreen)
 * ====================================================================
 * Schermata a schermo intero integrata nel grafo di navigazione con
 * supporto alla gesture nativa "Indietro" (BackHandler).
 * Strutturata in 3 blocchi essenziali condivisi tra Portrait e
 * Landscape secondo il principio DRY e lo stile Material 3 Expressive,
 * affiancata da `DonationAnimatedComponents.kt` per le animazioni.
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
 * Utilizzata sia in `DonationScreen` sia in `AboutAppScreen`.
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
    modifier: Modifier = Modifier
) {
    val badgeSize = if (compact) 26.dp else 32.dp
    val iconSize = if (compact) 15.dp else 18.dp

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Riquadro icona con bordino sottile Material 3
        Surface(
            shape = RoundedCornerShape(9.dp),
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
 * BLOCCO 1: HERO CARD SVILUPPATORE + GARANZIA 100% AD-FREE
 * ====================================================================
 * Unisce in un'unica card compatta:
 * - L'avatar animato con foto profilo (`DeveloperAnimatedAvatar`).
 * - Il saluto e una presentazione diretta sul perché del progetto.
 * - La pillola evidenziata "100% senza pubblicità, per sempre".
 */
@Composable
private fun DeveloperHeroCard(
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val containerPadding = if (compact) 10.dp else 14.dp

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
                .padding(containerPadding),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
        ) {
            // Riga superiore: Avatar animato a sinistra + Saluto e presentazione a destra
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 12.dp)
            ) {
                DeveloperAnimatedAvatar(
                    avatarSize = if (compact) 50.dp else 64.dp
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    AutoResizedText(
                        text = stringResource(R.string.msg_donazione_saluto),
                        style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = primaryColor
                    )

                    Text(
                        text = stringResource(R.string.msg_donazione_intro_breve),
                        style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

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
                        .padding(
                            horizontal = if (compact) 10.dp else 12.dp,
                            vertical = if (compact) 6.dp else 9.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(if (compact) 15.dp else 18.dp)
                    )

                    AutoResizedText(
                        text = stringResource(R.string.msg_donazione_promessa),
                        style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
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
 * Sostituisce il lungo paragrafo testuale con:
 * 1. L'animazione vettoriale `CoffeeToSupporterShowcase` (tazza disegnata
 *    in Compose -> onda luminosa -> tessera mecenate con nickname).
 * 2. Tre righe sintetiche con icona per rendere immediati i passaggi.
 */
@Composable
private fun CoffeeSupportCard(
    compact: Boolean = false,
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
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 10.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp)
        ) {
            // Intestazione sezione "Offrimi un caffè"
            SectionTitleWithBorderedIcon(
                icon = Icons.Filled.LocalCafe,
                title = stringResource(R.string.titolo_donazione_caffe),
                iconTint = primaryColor,
                iconContainerColor = primaryColor.copy(alpha = 0.12f),
                iconBorderColor = primaryColor.copy(alpha = 0.35f),
                titleColor = primaryColor,
                titleStyle = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                compact = compact
            )

            // Animazione vettoriale Material You: Tazza Compose -> Albo Mecenati
            CoffeeToSupporterShowcase(compact = compact)

            // 3 micro-step visivi al posto del muro di testo
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
            ) {
                supportSteps.forEach { (stepIcon, stepText) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Pallino icona Material 3
                        Box(
                            modifier = Modifier
                                .size(if (compact) 19.dp else 22.dp)
                                .clip(CircleShape)
                                .background(primaryColor.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = stepIcon,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(if (compact) 11.dp else 13.dp)
                            )
                        }

                        Text(
                            text = stepText,
                            style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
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
 * Ispirata alle voci di navigazione delle Impostazioni ("Sfondo app"),
 * mostra sulla destra una pillola standard con il conteggio totale dei
 * sostenitori (o l'icona celebrativa se ancora a 0) e la freccia ">".
 */
@Composable
internal fun SupportersAccessCard(
    supportersCount: Int = SCORE_COUNTER_SUPPORTERS.size,
    onClick: () -> Unit,
    compact: Boolean = false,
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
        shape = RoundedCornerShape(20.dp),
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
                .padding(if (compact) 10.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 5.dp)
            ) {
                SectionTitleWithBorderedIcon(
                    icon = Icons.Filled.EmojiEvents,
                    title = stringResource(R.string.titolo_sostenitori),
                    iconTint = primaryColor,
                    iconContainerColor = primaryColor.copy(alpha = 0.12f),
                    iconBorderColor = primaryColor.copy(alpha = 0.35f),
                    titleColor = primaryColor,
                    titleStyle = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                    compact = compact
                )

                Text(
                    text = stringResource(R.string.desc_card_sostenitori),
                    style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Pillola di navigazione ispirata alla voce "Sfondo app" in SettingsScreen
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                ),
                modifier = Modifier.size(
                    width = if (compact) 64.dp else 72.dp,
                    height = if (compact) 36.dp else 40.dp
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = if (compact) 5.dp else 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Badge con il totale sostenitori oppure icona celebrativa se a zero
                    Box(
                        modifier = Modifier
                            .size(
                                width = if (compact) 32.dp else 36.dp,
                                height = if (compact) 24.dp else 26.dp
                            )
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .border(
                                width = 1.dp,
                                color = primaryColor.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(8.dp)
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
                                modifier = Modifier.size(if (compact) 15.dp else 16.dp)
                            )
                        }
                    }

                    // Freccia standard verso destra per indicare l'apertura della schermata
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(if (compact) 16.dp else 18.dp)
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
                modifier = Modifier.size(if (buttonHeight > 60.dp) 22.dp else 18.dp),
                tint = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.width(6.dp))
            AutoResizedText(
                text = stringResource(R.string.btn_donazione_chiudi),
                fontWeight = FontWeight.Bold,
                style = if (buttonHeight > 60.dp) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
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
                modifier = Modifier.size(if (buttonHeight > 60.dp) 28.dp else 24.dp),
                tint = Color.Unspecified
            )
            Spacer(Modifier.width(8.dp))
            AutoResizedText(
                text = stringResource(R.string.btn_donazione_paypal),
                fontWeight = FontWeight.Bold,
                style = if (buttonHeight > 60.dp) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium
            )
        }
    }
}

/**
 * ====================================================================
 * DOCK INFERIORE ANCORATO (Portrait e Landscape)
 * ====================================================================
 */
@Composable
private fun DonationBottomActionBar(
    onNavigateBack: () -> Unit,
    buttonHeight: Dp = 72.dp,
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
                    vertical = if (buttonHeight > 60.dp) 14.dp else 8.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            DonationActionButtonsRow(
                onNavigateBack = onNavigateBack,
                buttonHeight = buttonHeight,
                modifier = Modifier.widthIn(max = 760.dp)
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
private fun DonationScreenPortrait(
    onNavigateBack: () -> Unit,
    onNavigateToSupporters: () -> Unit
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

            // GRANDE TAVOLO CONTENITIVO (Outer Card) CON I 3 BLOCCHI RINNOVATI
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
                    // 1. Hero Card sviluppatore con foto profilo animata + garanzia Ad-Free
                    DeveloperHeroCard(compact = false)

                    // 2. Card Offrimi un caffè con tazza Compose animata + 3 micro-step
                    CoffeeSupportCard(compact = false)

                    // 3. Card accesso rapido all'Albo dei Mecenati
                    SupportersAccessCard(
                        onClick = onNavigateToSupporters,
                        compact = false
                    )
                }
            }
        }
    }
}

/**
 * ====================================================================
 * LAYOUT ORIZZONTALE (Landscape Split-Screen) — SMARTPHONE E TABLET
 * ====================================================================
 * Bilanciamento simmetrico 46% / 54% progettato per mostrare tutte e 3
 * le card a colpo d'occhio senza tagli né spazi vuoti:
 * - Colonna sinistra (`0.46f`): Hero Card Sviluppatore + Card "I mecenati".
 * - Colonna destra (`0.54f`): Card "Offrimi un caffè" (animazione + 3 step).
 */
@Composable
private fun DonationScreenLandscape(
    onNavigateBack: () -> Unit,
    onNavigateToSupporters: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val isTabletLandscape = configuration.screenWidthDp >= 840 && configuration.screenHeightDp >= 500
    val compactMode = !isTabletLandscape

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .displayCutoutPadding(),
        containerColor = Color.Transparent,
        bottomBar = {
            DonationBottomActionBar(
                onNavigateBack = onNavigateBack,
                buttonHeight = if (isTabletLandscape) 60.dp else 46.dp
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(
                    horizontal = 16.dp,
                    vertical = if (isTabletLandscape) 12.dp else 6.dp
                ),
            verticalArrangement = Arrangement.spacedBy(if (isTabletLandscape) 10.dp else 6.dp)
        ) {
            // TITOLO IN ALTO A SINISTRA CALIBRATO PER LANDSCAPE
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

            // TAVOLO CONTENITIVO SPLIT-SCREEN BILANCIATO (Landscape)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (isTabletLandscape) 16.dp else 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (isTabletLandscape) 16.dp else 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // COLONNA SINISTRA (46%): PRESENTAZIONE + ACCESSO ALBO MECENATI
                    Column(
                        modifier = Modifier
                            .weight(0.46f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(
                            space = if (isTabletLandscape) 12.dp else 8.dp,
                            alignment = Alignment.CenterVertically
                        )
                    ) {
                        DeveloperHeroCard(compact = compactMode)

                        SupportersAccessCard(
                            onClick = onNavigateToSupporters,
                            compact = compactMode
                        )
                    }

                    // COLONNA DESTRA (54%): OFFRIMI UN CAFFÈ (VETRINA ANIMATA + 3 STEP)
                    Column(
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.Center
                    ) {
                        CoffeeSupportCard(compact = compactMode)
                    }
                }
            }
        }
    }
}