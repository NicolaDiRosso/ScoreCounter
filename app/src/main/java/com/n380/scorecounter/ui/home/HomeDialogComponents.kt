package com.n380.scorecounter.ui.home

// ====================================================================
// 1. AREA IMPORTAZIONI E LIBRERIE
// ====================================================================
import android.content.Intent // Apertura client email e link esterni (GitHub / Privacy Policy)
import android.content.res.Configuration // Rilevamento orientamento schermo (Portrait / Landscape)
import android.net.Uri // Parsing URI mailto e link HTTPS
import androidx.compose.foundation.BorderStroke // Bordi sottili per Surface e pulsanti Material 3
import androidx.compose.foundation.layout.* // Layout di base (Box, Row, Column, Spacer, Padding, Alignment)
import androidx.compose.foundation.rememberScrollState // Stato di scorrimento verticale di sicurezza
import androidx.compose.foundation.shape.RoundedCornerShape // Angoli arrotondati Material 3 Expressive
import androidx.compose.foundation.verticalScroll // Abilita lo scroll fluido nel corpo informativo
import androidx.compose.material.icons.Icons // Catalogo icone vettoriali Material Design
import androidx.compose.material.icons.filled.Check // Icona conferma/avvio gioco
import androidx.compose.material.icons.filled.Code // Icona repository GitHub
import androidx.compose.material.icons.filled.Email // Icona invio email feedback/bug
import androidx.compose.material.icons.filled.EmojiEvents // Icona trofeo per i titoli onorifici
import androidx.compose.material.icons.filled.Insights // Icona grafico per analisi andamento punti
import androidx.compose.material.icons.filled.Policy // Icona documento Privacy Policy
import androidx.compose.material.icons.filled.VideogameAsset // Icona principale ScoreCounter
import androidx.compose.material.icons.filled.Whatshot // Icona fiamma per punti e combo On Fire
import androidx.compose.material3.* // Componenti Material 3 (Surface, Text, Button, OutlinedButton, Icon)
import androidx.compose.runtime.Composable // Annotazione Composable
import androidx.compose.ui.Alignment // Allineamento elementi negli assi X e Y
import androidx.compose.ui.Modifier // Modificatori di dimensioni, spaziature, bordi e interazioni
import androidx.compose.ui.graphics.vector.ImageVector // Tipo icona vettoriale per le righe feature
import androidx.compose.ui.hapticfeedback.HapticFeedbackType // Feedback tattile alla pressione dei pulsanti
import androidx.compose.ui.platform.LocalConfiguration // Lettura dimensioni e orientamento del dispositivo
import androidx.compose.ui.platform.LocalContext // Contesto Android per avviare Intent esterni
import androidx.compose.ui.platform.LocalHapticFeedback // Motore di vibrazione aptica
import androidx.compose.ui.res.stringResource // Lettura stringhe localizzate da strings.xml
import androidx.compose.ui.text.font.FontWeight // Pesi tipografici (Medium, SemiBold, Bold, Black)
import androidx.compose.ui.text.style.TextAlign // Allineamento orizzontale del testo
import androidx.compose.ui.unit.dp // Unità Dp indipendente dalla densità
import androidx.compose.ui.window.Dialog // Finestra modale sovrapposta
import androidx.compose.ui.window.DialogProperties // Proprietà avanzate per la finestra Dialog
import com.n380.scorecounter.R // Risorse XML del progetto
import com.n380.scorecounter.ui.common.AutoResizedText

// URL ufficiali del progetto
private const val FEEDBACK_EMAIL_URI = "mailto:scorecounter.feedback@gmail.com"
private const val GITHUB_REPO_URL = "https://github.com/NicolaDiRosso/ScoreCounter"
private const val PRIVACY_POLICY_URL = "https://github.com/NicolaDiRosso/ScoreCounter/blob/master/PRIVACY_POLICY.md"

// ====================================================================================
// 🧠 COMPONENTE UI: DIALOGO INFORMAZIONI APP (ABOUT)
// ====================================================================================
/**
 * Componente scorporato dalla HomeScreen per presentare ScoreCounter, le sue
 * funzionalità principali, il canale feedback e i link a GitHub / Privacy Policy.
 * Adotta il Design System Material 3 Expressive con supporto reattivo
 * calibrato per Smartphone e Tablet sia in Portrait sia in Landscape.
 */
@Composable
fun AboutAppDialog(onDismiss: () -> Unit) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    if (isLandscape) {
        AboutAppDialogLandscape(onDismiss = onDismiss)
    } else {
        AboutAppDialogPortrait(onDismiss = onDismiss)
    }
}

/**
 * ====================================================================
 * BADGE TONALE CON ICONA APP (Hero Icon)
 * ====================================================================
 */
@Composable
private fun AboutAppHeroBadge(
    badgeSize: Int = 48,
    iconSize: Int = 26
) {
    // Sfondo traslucido leggero (primary al 12%) al posto di primaryContainer pieno:
    // mantiene l'ordine visivo senza sembrare un pulsante cliccabile.
    Surface(
        modifier = Modifier.size(badgeSize.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Filled.VideogameAsset,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(iconSize.dp)
            )
        }
    }
}

/**
 * ====================================================================
 * RIGA FUNZIONALITÀ CON MINI-BADGE ICONA (Anti "Muro di Testo")
 * ====================================================================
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
        // Anche per le 3 icone elenco usiamo una tinta traslucida delicata (10%)
        // invece del riempimento pieno stile tonal button.
        Surface(
            modifier = Modifier.size(if (compact) 26.dp else 30.dp),
            shape = RoundedCornerShape(9.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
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
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * ====================================================================
 * LAYOUT VERTICALE (Portrait) — SMARTPHONE E TABLET
 * ====================================================================
 */
@Composable
private fun AboutAppDialogPortrait(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val emailSubject = stringResource(R.string.oggetto_email_feedback)
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val isTabletPortrait = configuration.screenWidthDp >= 600

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        // Contenitore fisso a tutto schermo: garantisce apertura e chiusura fluide a 120 Hz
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
                    // 1. HERO HEADER (Badge Controller + Nome App + Sottotitolo)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AboutAppHeroBadge(badgeSize = 48, iconSize = 26)

                        Column(modifier = Modifier.weight(1f)) {
                            AutoResizedText(
                                text = stringResource(R.string.app_name),
                                fontWeight = FontWeight.Black,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.desc_informazioni_app_icon),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // 2. CORPO SCORREVOLE IN 3 SCHEDE GERARCHIZZATE
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Scheda 1: Descrizione Intro
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                        ) {
                            Text(
                                text = stringResource(R.string.desc_informazioni_app),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Start,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(14.dp)
                            )
                        }

                        // Scheda 2: Cosa puoi fare (3 righe visive con mini-badge icona)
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
                                Text(
                                    text = stringResource(R.string.sottotitolo_cosa_puoi_fare),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.labelLarge
                                )

                                AboutFeatureItem(
                                    icon = Icons.Filled.Whatshot,
                                    text = stringResource(R.string.feature_registra_partite)
                                )
                                AboutFeatureItem(
                                    icon = Icons.Filled.Insights,
                                    text = stringResource(R.string.feature_analizza_grafici)
                                )
                                AboutFeatureItem(
                                    icon = Icons.Filled.EmojiEvents,
                                    text = stringResource(R.string.feature_assegna_titoli)
                                )
                            }
                        }

                        // Scheda 3: Bug Report & Feedback con pulsante azione integrato
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = stringResource(R.string.msg_vinca_il_migliore),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        text = stringResource(R.string.msg_segnalazione_bug),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Start
                                    )
                                }

                                OutlinedButton(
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
                                        .height(42.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Email,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    AutoResizedText(
                                        text = stringResource(R.string.btn_invia_segnalazione),
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }

                    // 3. PULSANTI D'AZIONE INFERIORI (Link esterni + CTA Principale)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Riga con i due link esterni: GitHub e Informativa sulla Privacy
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
                                    .height(42.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Code,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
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
                                    .height(42.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Policy,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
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

                        // Azione Principale: Chiudi e torna a giocare
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onDismiss()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            AutoResizedText(
                                text = stringResource(R.string.btn_inizia_a_giocare),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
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
 * - Pannello Sinistro (35%): Identità app + link GitHub/Privacy + CTA principale.
 * - Pannello Destro (65%): Le 3 schede informative ben spaziate e scansionabili.
 */
@Composable
private fun AboutAppDialogLandscape(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val emailSubject = stringResource(R.string.oggetto_email_feedback)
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
                            Modifier.widthIn(max = 900.dp).fillMaxWidth(0.82f)
                        } else {
                            Modifier.widthIn(max = 800.dp).fillMaxWidth(0.92f)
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
                    // PANNELLO SINISTRO (35%): IDENTITÀ + LINK + CTA PRINCIPALE
                    // ============================================================
                    Column(
                        modifier = Modifier
                            .weight(0.35f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Blocco superiore: Badge Controller, Nome App e Sottotitolo
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(if (isTabletLandscape) 8.dp else 6.dp)
                        ) {
                            AboutAppHeroBadge(
                                badgeSize = if (isTabletLandscape) 56 else 44,
                                iconSize = if (isTabletLandscape) 30 else 24
                            )
                            AutoResizedText(
                                text = stringResource(R.string.app_name),
                                fontWeight = FontWeight.Black,
                                style = if (isTabletLandscape) {
                                    MaterialTheme.typography.titleLarge
                                } else {
                                    MaterialTheme.typography.titleMedium
                                },
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.desc_informazioni_app_icon),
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

                        // Blocco inferiore: Link esterni (GitHub & Privacy) + CTA Inizia a giocare
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                        .height(if (isTabletLandscape) 40.dp else 36.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    contentPadding = PaddingValues(horizontal = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Code,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    AutoResizedText(
                                        text = stringResource(R.string.btn_github),
                                        style = MaterialTheme.typography.labelSmall,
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
                                        .height(if (isTabletLandscape) 40.dp else 36.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    contentPadding = PaddingValues(horizontal = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Policy,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    AutoResizedText(
                                        text = stringResource(R.string.btn_privacy_policy),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (isTabletLandscape) 48.dp else 44.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                AutoResizedText(
                                    text = stringResource(R.string.btn_inizia_a_giocare),
                                    fontWeight = FontWeight.Bold,
                                    style = if (isTabletLandscape) {
                                        MaterialTheme.typography.titleSmall
                                    } else {
                                        MaterialTheme.typography.labelLarge
                                    }
                                )
                            }
                        }
                    }

                    // ============================================================
                    // PANNELLO DESTRO (65%): SCHEDE INFORMATIVE E FEEDBACK
                    // ============================================================
                    val cardPadding = if (isTabletLandscape) 14.dp else 10.dp

                    Column(
                        modifier = Modifier
                            .weight(0.65f)
                            .wrapContentHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(if (isTabletLandscape) 12.dp else 8.dp)
                    ) {
                        // Scheda 1: Descrizione Intro
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                        ) {
                            Text(
                                text = stringResource(R.string.desc_informazioni_app),
                                style = if (isTabletLandscape) {
                                    MaterialTheme.typography.bodyMedium
                                } else {
                                    MaterialTheme.typography.bodySmall
                                },
                                textAlign = TextAlign.Start,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(cardPadding)
                            )
                        }

                        // Scheda 2: Features con mini-badge icona
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                        ) {
                            Column(
                                modifier = Modifier.padding(cardPadding),
                                verticalArrangement = Arrangement.spacedBy(if (isTabletLandscape) 8.dp else 6.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.sottotitolo_cosa_puoi_fare),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    style = if (isTabletLandscape) {
                                        MaterialTheme.typography.labelLarge
                                    } else {
                                        MaterialTheme.typography.labelMedium
                                    }
                                )

                                AboutFeatureItem(
                                    icon = Icons.Filled.Whatshot,
                                    text = stringResource(R.string.feature_registra_partite),
                                    compact = !isTabletLandscape
                                )
                                AboutFeatureItem(
                                    icon = Icons.Filled.Insights,
                                    text = stringResource(R.string.feature_analizza_grafici),
                                    compact = !isTabletLandscape
                                )
                                AboutFeatureItem(
                                    icon = Icons.Filled.EmojiEvents,
                                    text = stringResource(R.string.feature_assegna_titoli),
                                    compact = !isTabletLandscape
                                )
                            }
                        }

                        // Scheda 3: Bug Report & Action affiancati
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(cardPadding),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.msg_vinca_il_migliore),
                                        style = if (isTabletLandscape) {
                                            MaterialTheme.typography.labelLarge
                                        } else {
                                            MaterialTheme.typography.labelMedium
                                        },
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = stringResource(R.string.msg_segnalazione_bug),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                OutlinedButton(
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
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Email,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.btn_invia_segnalazione),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}