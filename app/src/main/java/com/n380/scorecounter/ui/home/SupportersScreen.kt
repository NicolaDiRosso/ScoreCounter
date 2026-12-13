package com.n380.scorecounter.ui.home

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.n380.scorecounter.R
import com.n380.scorecounter.ui.common.AppBackground
import com.n380.scorecounter.ui.common.AutoResizedText
import com.n380.scorecounter.viewmodel.MatchViewModel

/**
 * ====================================================================
 * ELENCO UFFICIALE DEI SOSTENITORI DI SCORECOUNTER
 * ====================================================================
 * Per aggiungere un nuovo sostenitore, inserisci qui il suo nickname
 * tra virgolette (separato da virgola). L'app aggiornerà in automatico:
 * - il contatore nella card di accesso in DonationScreen;
 * - il badge riepilogativo nell'intestazione di questa schermata;
 * - la vetrina delle card celebrative.
 *
 * Esempio:
 * internal val SCORE_COUNTER_SUPPORTERS: List<String> = listOf(
 *     "MarioRossi",
 *     "GiuliaBianchi"
 * )
 */
internal val SCORE_COUNTER_SUPPORTERS: List<String> = emptyList()

/**
 * ====================================================================
 * SCHERMATA DEDICATA: ALBO CELEBRATIVO DEI SOSTENITORI (SupportersScreen)
 * ====================================================================
 * Schermata a schermo intero integrata nel grafo di navigazione con
 * supporto alla gesture nativa "Indietro" (BackHandler), sfondo dinamico
 * (AppBackground) e layout adattivo Portrait / Landscape split-screen.
 */
@Composable
fun SupportersScreen(
    viewModel: MatchViewModel,
    onNavigateBack: () -> Unit
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    // Intercetta la gesture o il tasto fisico Indietro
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
                SupportersScreenLandscape(
                    supporters = SCORE_COUNTER_SUPPORTERS,
                    onNavigateBack = onNavigateBack
                )
            } else {
                SupportersScreenPortrait(
                    supporters = SCORE_COUNTER_SUPPORTERS,
                    onNavigateBack = onNavigateBack
                )
            }
        }
    }
}

/**
 * ====================================================================
 * BLOCCO 1: INTESTAZIONE CELEBRATIVA DI RINGRAZIAMENTO
 * ====================================================================
 */
@Composable
private fun SupportersCelebrationHeaderCard(
    supportersCount: Int,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val containerPadding = if (compact) 12.dp else 16.dp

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
                // Riutilizza l'intestazione standard con icona incorniciata definita in DonationScreen.kt
                SectionTitleWithBorderedIcon(
                    icon = Icons.Filled.Favorite,
                    title = stringResource(R.string.titolo_grazie_sostenitori),
                    iconTint = primaryColor,
                    iconContainerColor = primaryColor.copy(alpha = 0.12f),
                    iconBorderColor = primaryColor.copy(alpha = 0.35f),
                    titleColor = MaterialTheme.colorScheme.onSurface,
                    titleStyle = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                    compact = compact
                )

                Text(
                    text = stringResource(R.string.msg_ringraziamento_sostenitori),
                    style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (supportersCount > 0) {
                    val countText = if (supportersCount == 1) {
                        stringResource(R.string.label_un_sostenitore)
                    } else {
                        stringResource(R.string.label_totale_sostenitori, supportersCount)
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.30f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            AutoResizedText(
                                text = countText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * ====================================================================
 * BLOCCO 2A: CARD SINGOLO SOSTENITORE (Vetrina Celebrativa)
 * ====================================================================
 */
@Composable
private fun SupporterShowcaseCard(
    nickname: String,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
                .padding(if (compact) 10.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier.size(if (compact) 34.dp else 40.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.35f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(if (compact) 18.dp else 21.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                AutoResizedText(
                    text = nickname,
                    style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                AutoResizedText(
                    text = stringResource(R.string.label_badge_sostenitore),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor
                )
            }
        }
    }
}

/**
 * ====================================================================
 * BLOCCO 2B: GRIGLIA VETRINA DEI SOSTENITORI
 * ====================================================================
 */
@Composable
private fun SupportersShowcaseGrid(
    supporters: List<String>,
    columns: Int = 2,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val rows = remember(supporters, columns) { supporters.chunked(columns) }
    val spacing = if (compact) 8.dp else 10.dp

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        rows.forEach { rowSupporters ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing)
            ) {
                rowSupporters.forEach { nickname ->
                    SupporterShowcaseCard(
                        nickname = nickname,
                        compact = compact,
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(columns - rowSupporters.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * ====================================================================
 * BLOCCO 2C: STATO VUOTO ACCOGLIENTE (0 SOSTENITORI)
 * ====================================================================
 */
@Composable
private fun SupportersEmptyStateCard(
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary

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
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                            Color.Transparent
                        )
                    )
                )
                .padding(if (compact) 16.dp else 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 12.dp)
        ) {
            Surface(
                modifier = Modifier.size(if (compact) 50.dp else 62.dp),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.5.dp, primaryColor.copy(alpha = 0.40f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.LocalCafe,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(if (compact) 26.dp else 32.dp)
                    )
                }
            }

            Text(
                text = stringResource(R.string.titolo_albo_vuoto),
                style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = primaryColor,
                textAlign = TextAlign.Center
            )

            Text(
                text = stringResource(R.string.msg_albo_vuoto),
                style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * ====================================================================
 * DOCK INFERIORE ANCORATO PER IL RITORNO ALLA SCHERMATA PRECEDENTE
 * ====================================================================
 */
@Composable
private fun SupportersBottomActionBar(
    onNavigateBack: () -> Unit,
    buttonHeight: Dp,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var isClosing by remember { mutableStateOf(false) }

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
                .padding(horizontal = 16.dp, vertical = if (buttonHeight > 60.dp) 14.dp else 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Button(
                onClick = {
                    if (!isClosing) {
                        isClosing = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onNavigateBack()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .height(buttonHeight),
                shape = RoundedCornerShape(20.dp),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = if (buttonHeight > 60.dp) 8.dp else 6.dp
                ),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.btn_indietro),
                    modifier = Modifier.size(if (buttonHeight > 60.dp) 22.dp else 20.dp)
                )
                Spacer(Modifier.width(8.dp))
                AutoResizedText(
                    text = stringResource(R.string.btn_indietro),
                    fontWeight = FontWeight.Bold,
                    style = if (buttonHeight > 60.dp) {
                        MaterialTheme.typography.titleLarge
                    } else {
                        MaterialTheme.typography.titleMedium
                    }
                )
            }
        }
    }
}

/**
 * ====================================================================
 * LAYOUT VERTICALE (Portrait) — SMARTPHONE E TABLET
 * ====================================================================
 */
@Composable
internal fun SupportersScreenPortrait(
    supporters: List<String> = SCORE_COUNTER_SUPPORTERS,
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
            SupportersBottomActionBar(
                onNavigateBack = onNavigateBack,
                buttonHeight = 72.dp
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
            // TITOLO PRINCIPALE IN ALTO A SINISTRA FUORI DAL TAVOLO CONTENITIVO
            AutoResizedText(
                text = stringResource(R.string.titolo_sostenitori),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            // GRANDE TAVOLO CONTENITIVO (Outer Card)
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
                    SupportersCelebrationHeaderCard(
                        supportersCount = supporters.size,
                        compact = false
                    )

                    if (supporters.isEmpty()) {
                        SupportersEmptyStateCard(compact = false)
                    } else {
                        SupportersShowcaseGrid(
                            supporters = supporters,
                            columns = 2,
                            compact = false
                        )
                    }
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
internal fun SupportersScreenLandscape(
    supporters: List<String> = SCORE_COUNTER_SUPPORTERS,
    onNavigateBack: () -> Unit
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
            SupportersBottomActionBar(
                onNavigateBack = onNavigateBack,
                buttonHeight = 52.dp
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
            // TITOLO IN ALTO A SINISTRA FUORI DAL TAVOLO CONTENITIVO
            AutoResizedText(
                text = stringResource(R.string.titolo_sostenitori),
                style = if (isTabletLandscape) {
                    MaterialTheme.typography.headlineLarge
                } else {
                    MaterialTheme.typography.headlineMedium
                },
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
                    // PANNELLO SINISTRO (38%): INTESTAZIONE CELEBRATIVA
                    Box(
                        modifier = Modifier
                            .weight(0.38f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        SupportersCelebrationHeaderCard(
                            supportersCount = supporters.size,
                            compact = !isTabletLandscape
                        )
                    }

                    // PANNELLO DESTRO (62%): VETRINA SOSTENITORI O STATO VUOTO
                    Box(
                        modifier = Modifier
                            .weight(0.62f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        if (supporters.isEmpty()) {
                            SupportersEmptyStateCard(compact = !isTabletLandscape)
                        } else {
                            SupportersShowcaseGrid(
                                supporters = supporters,
                                columns = 2,
                                compact = !isTabletLandscape
                            )
                        }
                    }
                }
            }
        }
    }
}
