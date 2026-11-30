package com.n380.scorecounter.ui.home

// ====================================================================
// 1. AREA IMPORTAZIONI E LIBRERIE
// ====================================================================
import android.content.Intent // Apertura link esterno PayPal nel browser o nell'app PayPal
import android.content.res.Configuration // Rilevamento orientamento schermo (Portrait / Landscape)
import android.net.Uri // Parsing dell'URL di donazione PayPal
import androidx.compose.foundation.BorderStroke // Bordi sottili per Surface e pulsanti Material 3
import androidx.compose.foundation.layout.* // Layout di base (Box, Row, Column, Spacer, Padding, Alignment)
import androidx.compose.foundation.rememberScrollState // Stato di scorrimento verticale di sicurezza
import androidx.compose.foundation.shape.RoundedCornerShape // Angoli arrotondati Material 3 Expressive
import androidx.compose.foundation.verticalScroll // Abilita lo scroll fluido nel corpo del messaggio
import androidx.compose.material.icons.Icons // Catalogo icone vettoriali Material Design
import androidx.compose.material.icons.filled.AutoAwesome // Icona vettoriale per l'obiettivo/crescita dell'app
import androidx.compose.material.icons.filled.Close // Icona chiusura finestra dialogo
import androidx.compose.material.icons.filled.Favorite // Icona cuore per intestazione supporto
import androidx.compose.material.icons.filled.VerifiedUser // Icona scudo/garanzia per la promessa "Senza pubblicità"
import androidx.compose.material3.* // Componenti Material 3 (Surface, Text, Button, OutlinedButton, Icon)
import androidx.compose.runtime.Composable // Annotazione Composable
import androidx.compose.ui.Alignment // Allineamento elementi negli assi X e Y
import androidx.compose.ui.Modifier // Modificatori di dimensioni, spaziature, bordi e interazioni
import androidx.compose.ui.graphics.Color // Rappresentazione colori RGB/ARGB
import androidx.compose.ui.hapticfeedback.HapticFeedbackType // Feedback tattile alla pressione dei pulsanti
import androidx.compose.ui.platform.LocalConfiguration // Lettura dimensioni e orientamento del dispositivo
import androidx.compose.ui.platform.LocalContext // Contesto Android per avviare l'Intent PayPal
import androidx.compose.ui.platform.LocalHapticFeedback // Motore di vibrazione aptica
import androidx.compose.ui.res.painterResource // Caricamento logo vettoriale PayPal da res/drawable
import androidx.compose.ui.res.stringResource // Lettura stringhe localizzate da strings.xml
import androidx.compose.ui.text.font.FontWeight // Pesi tipografici (Medium, SemiBold, Bold, Black)
import androidx.compose.ui.text.style.TextAlign // Allineamento orizzontale del testo
import androidx.compose.ui.unit.dp // Unità Dp indipendente dalla densità
import androidx.compose.ui.window.Dialog // Finestra modale sovrapposta
import androidx.compose.ui.window.DialogProperties // Proprietà avanzate per la finestra Dialog
import com.n380.scorecounter.R // Risorse XML del progetto
import com.n380.scorecounter.ui.common.AutoResizedText

// URL ufficiale per la donazione PayPal
private const val PAYPAL_DONATION_URL = "https://www.paypal.com/donate/?hosted_button_id=XJF97D5YQ5SXE"

// Colore accento dedicato al cuore di supporto
private val HeartAccentColor = Color(0xFFE91E63)

/**
 * ====================================================================
 * COMPONENTE UI: DIALOGO DONAZIONI E SUPPORTO (DonationDialog)
 * ====================================================================
 * Adotta il Design System Material 3 Expressive di ScoreCounter con
 * contrasto adattivo al tema (Chiaro/Scuro/Dynamic Color) e layout
 * calibrati separatamente per Smartphone e Tablet in Portrait e Landscape.
 */
@Composable
fun DonationDialog(onDismiss: () -> Unit) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    if (isLandscape) {
        DonationDialogLandscape(onDismiss = onDismiss)
    } else {
        DonationDialogPortrait(onDismiss = onDismiss)
    }
}

/**
 * ====================================================================
 * BADGE TONALE CON ICONA CUORE (Hero Icon)
 * ====================================================================
 */
@Composable
private fun DonationHeartBadge(
    badgeSize: Int = 48,
    iconSize: Int = 26
) {
    Surface(
        modifier = Modifier.size(badgeSize.dp),
        shape = RoundedCornerShape(16.dp),
        color = HeartAccentColor.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, HeartAccentColor.copy(alpha = 0.35f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = HeartAccentColor,
                modifier = Modifier.size(iconSize.dp)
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
private fun DonationDialogPortrait(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val isTabletPortrait = configuration.screenWidthDp >= 600

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        // Contenitore fisso a tutto schermo: previene micro-lag di ridimensionamento OS a 120 Hz
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .then(
                        if (isTabletPortrait) {
                            Modifier.widthIn(max = 520.dp).fillMaxWidth(0.76f)
                        } else {
                            Modifier.widthIn(max = 430.dp).fillMaxWidth(0.92f)
                        }
                    )
                    .wrapContentHeight()
                    .heightIn(max = screenHeight * 0.88f),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.background,
                shadowElevation = 12.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. HERO HEADER (Badge Cuore + Titolo + Saluto personale)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DonationHeartBadge(badgeSize = 48, iconSize = 26)

                        Column(modifier = Modifier.weight(1f)) {
                            AutoResizedText(
                                text = stringResource(R.string.titolo_donazione),
                                fontWeight = FontWeight.Black,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.msg_donazione_saluto),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // 2. CORPO SCORREVOLE CON GERARCHIA VISIVA IN 3 SCHEDE
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Scheda 1: Storia e messaggio personale dello sviluppatore
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                        ) {
                            Text(
                                text = stringResource(R.string.msg_donazione_intro),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Start,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(14.dp)
                            )
                        }

                        // Scheda 2: Pilastro "100% Senza Pubblicità"
                        // 🧠 CONTRASTO TEMA: primaryContainer viene usato OPACO (senza alpha) insieme a
                        // onPrimaryContainer per garantire leggibilità perfetta sia in tema chiaro sia scuro.
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.VerifiedUser,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = stringResource(R.string.msg_donazione_promessa),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Scheda 3: Obiettivo del supporto e ringraziamento finale
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(18.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.msg_donazione_scopo),
                                        style = MaterialTheme.typography.bodyMedium,
                                        textAlign = TextAlign.Start,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

                                Text(
                                    text = stringResource(R.string.msg_donazione_grazie),
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Start,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // 3. PULSANTI D'AZIONE INFERIORI
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Azione Principale: Donazione tramite PayPal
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
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_paypal_logo),
                                contentDescription = null,
                                modifier = Modifier.size(28.dp),
                                tint = Color.Unspecified
                            )
                            Spacer(Modifier.width(8.dp))
                            AutoResizedText(
                                text = stringResource(R.string.btn_donazione_paypal),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        // Azione Secondaria: Chiudi senza pressione
                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onDismiss()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.width(6.dp))
                            AutoResizedText(
                                text = stringResource(R.string.btn_donazione_chiudi),
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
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
 * LAYOUT ORIZZONTALE (Landscape Split-Screen) — SMARTPHONE E TABLET
 * ====================================================================
 * Ottimizzato per evitare vuoti a sinistra e testo schiacciato a destra:
 * - Pannello Sinistro (36%): Intestazione con cuore + entrambi i pulsanti d'azione.
 * - Pannello Destro (64%): Le 3 schede informative a piena larghezza senza scroll
 *   su smartphone standard e con spaziatura ampia su tablet.
 */
@Composable
private fun DonationDialogLandscape(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    // Distingue i veri tablet (altezza >= 500dp) dagli smartphone larghi in orizzontale
    val isTabletLandscape = configuration.screenWidthDp >= 840 && configuration.screenHeightDp >= 500

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .then(
                        if (isTabletLandscape) {
                            Modifier.widthIn(max = 880.dp).fillMaxWidth(0.80f)
                        } else {
                            Modifier.widthIn(max = 780.dp).fillMaxWidth(0.92f)
                        }
                    )
                    .wrapContentHeight()
                    .heightIn(max = screenHeight * 0.90f),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.background,
                shadowElevation = 12.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max)
                        .padding(if (isTabletLandscape) 22.dp else 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (isTabletLandscape) 22.dp else 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // ============================================================
                    // PANNELLO SINISTRO (36%): IDENTITÀ + PULSANTI AZIONE
                    // ============================================================
                    Column(
                        modifier = Modifier
                            .weight(0.36f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Blocco superiore: Badge Cuore, Titolo e Saluto
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(if (isTabletLandscape) 8.dp else 6.dp)
                        ) {
                            DonationHeartBadge(
                                badgeSize = if (isTabletLandscape) 56 else 44,
                                iconSize = if (isTabletLandscape) 30 else 24
                            )
                            AutoResizedText(
                                text = stringResource(R.string.titolo_donazione),
                                fontWeight = FontWeight.Black,
                                style = if (isTabletLandscape) {
                                    MaterialTheme.typography.titleLarge
                                } else {
                                    MaterialTheme.typography.titleMedium
                                },
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.msg_donazione_saluto),
                                style = if (isTabletLandscape) {
                                    MaterialTheme.typography.bodyMedium
                                } else {
                                    MaterialTheme.typography.bodySmall
                                },
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Blocco inferiore: Pulsante principale PayPal + Tasto Chiudi
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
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
                                    .fillMaxWidth()
                                    .height(if (isTabletLandscape) 48.dp else 44.dp),
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_paypal_logo),
                                    contentDescription = null,
                                    modifier = Modifier.size(if (isTabletLandscape) 26.dp else 22.dp),
                                    tint = Color.Unspecified
                                )
                                Spacer(Modifier.width(6.dp))
                                AutoResizedText(
                                    text = stringResource(R.string.btn_donazione_paypal),
                                    fontWeight = FontWeight.Bold,
                                    style = if (isTabletLandscape) {
                                        MaterialTheme.typography.titleSmall
                                    } else {
                                        MaterialTheme.typography.labelLarge
                                    }
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (isTabletLandscape) 44.dp else 40.dp),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.width(6.dp))
                                AutoResizedText(
                                    text = stringResource(R.string.btn_donazione_chiudi),
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // ============================================================
                    // PANNELLO DESTRO (64%): 3 SCHEDE MESSAGGIO A PIENA LARGHEZZA
                    // ============================================================
                    val cardPadding = if (isTabletLandscape) 14.dp else 11.dp
                    val contentTextStyle = if (isTabletLandscape) {
                        MaterialTheme.typography.bodyMedium
                    } else {
                        MaterialTheme.typography.bodySmall
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.64f)
                            .wrapContentHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(if (isTabletLandscape) 12.dp else 8.dp)
                    ) {
                        // Scheda 1: Messaggio Intro Nicola
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                        ) {
                            Text(
                                text = stringResource(R.string.msg_donazione_intro),
                                style = contentTextStyle,
                                textAlign = TextAlign.Start,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(cardPadding)
                            )
                        }

                        // Scheda 2: Promessa Ad-Free ad alto contrasto (primaryContainer opaco)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(cardPadding),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f),
                                    modifier = Modifier.size(if (isTabletLandscape) 36.dp else 30.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.VerifiedUser,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(if (isTabletLandscape) 20.dp else 17.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = stringResource(R.string.msg_donazione_promessa),
                                    style = if (isTabletLandscape) {
                                        MaterialTheme.typography.titleSmall
                                    } else {
                                        MaterialTheme.typography.labelLarge
                                    },
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Scheda 3: Obiettivo & Ringraziamenti
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                        ) {
                            Column(
                                modifier = Modifier.padding(cardPadding),
                                verticalArrangement = Arrangement.spacedBy(if (isTabletLandscape) 10.dp else 7.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(if (isTabletLandscape) 18.dp else 15.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.msg_donazione_scopo),
                                        style = contentTextStyle,
                                        textAlign = TextAlign.Start,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

                                Text(
                                    text = stringResource(R.string.msg_donazione_grazie),
                                    style = contentTextStyle,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}