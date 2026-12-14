package com.n380.scorecounter.ui.home

import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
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
 * Landscape secondo il principio DRY e lo stile Material 3 Expressive.
 */
@Composable
fun DonationScreen(
    viewModel: MatchViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToSupporters: () -> Unit = {}
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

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
    val badgeSize = if (compact) 28.dp else 32.dp
    val iconSize = if (compact) 16.dp else 18.dp

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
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
 * BLOCCO 1: PRESENTAZIONE SVILUPPATORE
 * ====================================================================
 */
@Composable
private fun DeveloperIntroCard(
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val containerPadding = if (compact) 12.dp else 14.dp

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.25f))
    ) {
        Box(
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
                .padding(containerPadding)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
            ) {
                SectionTitleWithBorderedIcon(
                    icon = Icons.Filled.Code,
                    title = stringResource(R.string.msg_donazione_saluto),
                    iconTint = primaryColor,
                    iconContainerColor = primaryColor.copy(alpha = 0.12f),
                    iconBorderColor = primaryColor.copy(alpha = 0.35f),
                    titleColor = primaryColor, // 🧠 UNIFORMATO AL COLORE PRIMARIO MATERIAL 3
                    titleStyle = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                    compact = compact
                )

                Text(
                    text = stringResource(R.string.msg_donazione_intro),
                    style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface // 🧠 Contrasto pieno anziché grigio attenuato
                )
            }
        }
    }
}

/**
 * ====================================================================
 * BLOCCO 2: GARANZIA 100% SENZA PUBBLICITÀ
 * ====================================================================
 */
@Composable
private fun AdFreeGuaranteeCard(
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val contentColor = MaterialTheme.colorScheme.onPrimaryContainer

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 12.dp else 14.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            SectionTitleWithBorderedIcon(
                icon = Icons.Filled.VerifiedUser,
                title = stringResource(R.string.msg_donazione_promessa),
                iconTint = contentColor,
                iconContainerColor = contentColor.copy(alpha = 0.12f),
                iconBorderColor = contentColor.copy(alpha = 0.35f),
                titleColor = contentColor,
                titleStyle = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                compact = compact
            )
        }
    }
}

/**
 * ====================================================================
 * BLOCCO 3: OFFRIMI UN CAFFÈ E RICONOSCIMENTO SOSTENITORI
 * ====================================================================
 * 🧠 EVEDENZIAZIONE PAROLE CHIAVE (AnnotatedString):
 * Evidenzia in grassetto e col colore primario le frasi chiave che invogliano
 * l'utente alla donazione (in particolare che il nickname rimarrà per sempre nell'app).
 */
@Composable
private fun CoffeeSupportCard(
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val fullText = stringResource(R.string.msg_donazione_caffe)

    // 🧠 BUILD ANNOTATED STRING: Evidenzia le parole chiave in modo reattivo e resiliente alle traduzioni
    val annotatedText = remember(fullText, primaryColor) {
        buildAnnotatedString {
            append(fullText)

            // Frasi chiave da mettere in risalto visivo (Grassetto + Colore Primario)
            val keyPhrases = listOf(
                "1 €",
                "nickname",
                "il tuo nome verrà aggiunto per sempre nella sezione dedicata ai ringraziamenti dell'app",
                "per sempre",
                "your name will be added forever",
                "dein Name bei Angabe deines Nicknames für immer",
                "tu nombre se añadirá para siempre",
                "votre nom sera ajouté pour toujours",
                "आपका नाम हमेशा के लिए",
                "あなたの名前が永遠に"
            )

            keyPhrases.forEach { phrase ->
                var startIndex = fullText.indexOf(phrase)
                while (startIndex != -1) {
                    val endIndex = startIndex + phrase.length
                    addStyle(
                        style = SpanStyle(
                            fontWeight = FontWeight.Bold,
                            color = primaryColor
                        ),
                        start = startIndex,
                        end = endIndex
                    )
                    startIndex = fullText.indexOf(phrase, endIndex)
                }
            }
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 12.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
        ) {
            SectionTitleWithBorderedIcon(
                icon = Icons.Filled.LocalCafe,
                title = stringResource(R.string.titolo_donazione_caffe),
                iconTint = primaryColor,
                iconContainerColor = primaryColor.copy(alpha = 0.12f),
                iconBorderColor = primaryColor.copy(alpha = 0.35f),
                titleColor = primaryColor, // 🧠 UNIFORMATO AL COLORE PRIMARIO MATERIAL 3
                titleStyle = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                compact = compact
            )

            Text(
                text = annotatedText,
                style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface // 🧠 Contrasto pieno anziché grigio attenuato
            )
        }
    }
}

/**
 * ====================================================================
 * BLOCCO 4: CARD DI ACCESSO ALL'ALBO CELEBRATIVO DEI SOSTENITORI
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
                .padding(if (compact) 12.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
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
                modifier = Modifier.size(width = 72.dp, height = 40.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Badge con il totale sostenitori oppure icona celebrativa se a zero
                    Box(
                        modifier = Modifier
                            .size(width = 36.dp, height = 26.dp)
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
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Freccia standard verso destra per indicare l'apertura della schermata
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * COMPONENTI AZIONE CONDIVISI: PULSANTI "GRAZIE!" (0.38f) E "DONA CON PAYPAL" (0.62f)
 */
@Composable
private fun DonationActionButtonsRow(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    buttonHeight: Dp = 52.dp // Default 52.dp per Landscape
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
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
                modifier = Modifier.size(if (buttonHeight > 60.dp) 28.dp else 26.dp),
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
 * DOCK INFERIORE ANCORATO PER PORTRAIT
 */
@Composable
private fun DonationBottomActionBar(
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
        DonationActionButtonsRow(
            onNavigateBack = onNavigateBack,
            buttonHeight = 72.dp, // 🧠 ALTEZZA 72.dp IN PORTRAIT: Identica a "Nuova Sfida" della HomeScreen!
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        )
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
            DonationBottomActionBar(onNavigateBack = onNavigateBack)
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
                modifier = Modifier.padding(bottom = 4.dp)
            )

            // GRANDE TAVOLO CONTENITIVO (Outer Card) CON I BLOCCHI INFORMATIVI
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
                    DeveloperIntroCard(compact = false)

                    AdFreeGuaranteeCard(compact = false)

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

/**
 * ====================================================================
 * LAYOUT ORIZZONTALE (Landscape Split-Screen) — SMARTPHONE E TABLET
 * ====================================================================
 * 🧠 UNIFORMAZIONE DOCK: I PULSANTI "GRAZIE!" E "DONA CON PAYPAL"
 * SONO STATI ANCORATI ESCLUSIVAMENTE NEL DOCK INFERIORE DEL SCAFFOLD,
 * RIMUOVENDOLI DALL'INTERNO DELLA TAVOLA CONTENITIVA IN LANDSCAPE.
 */
@Composable
private fun DonationScreenLandscape(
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
            DonationBottomActionBar(onNavigateBack = onNavigateBack)
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // TITOLO IN ALTO A SINISTRA
            AutoResizedText(
                text = stringResource(R.string.titolo_donazione),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 2.dp)
            )

            // TAVOLO CONTENITIVO SPLIT-SCREEN (Landscape)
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
                        .padding(if (isTabletLandscape) 18.dp else 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (isTabletLandscape) 18.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // PANNELLO SINISTRO (38%): PRESENTAZIONE SVILUPPATORE
                    Box(
                        modifier = Modifier
                            .weight(0.38f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        DeveloperIntroCard(compact = !isTabletLandscape)
                    }

                    // PANNELLO DESTRO (62%): GARANZIA AD-FREE + OFFRIMI UN CAFFÈ + SOSTENITORI
                    Column(
                        modifier = Modifier
                            .weight(0.62f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(if (isTabletLandscape) 12.dp else 10.dp)
                    ) {
                        AdFreeGuaranteeCard(compact = !isTabletLandscape)

                        CoffeeSupportCard(compact = !isTabletLandscape)

                        SupportersAccessCard(
                            onClick = onNavigateToSupporters,
                            compact = !isTabletLandscape
                        )
                    }
                }
            }
        }
    }
}
