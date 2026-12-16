package com.n380.scorecounter.ui.home

// ====================================================================
// 1. AREA IMPORTAZIONI E LIBRERIE
// ====================================================================
import android.content.res.Configuration
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.n380.scorecounter.R
import com.n380.scorecounter.ui.common.AppBackground
import com.n380.scorecounter.ui.common.AutoResizedText
import com.n380.scorecounter.ui.common.shareBackupJsonFile
import com.n380.scorecounter.viewmodel.MatchViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * HELPER PULIZIA EMOJI DALLE STRINGHE:
 * Rimuove eventuali emoji o simboli iniziali presenti nei titoli delle risorse XML
 * (es. "📤 Esporta salvataggi" -> "Esporta salvataggi") così da poterli affiancare
 * ad icone vettoriali Material 3 pulite.
 */
internal fun String.stripLeadingEmoji(): String =
    this.dropWhile { !it.isLetter() }.trim()

/**
 * Contenitore delle azioni di backup condivise tra Portrait e Landscape.
 */
internal class BackupActionsState(
    val triggerExportSave: () -> Unit,
    val triggerExportShare: () -> Unit,
    val triggerImportFile: () -> Unit
)

/**
 * ====================================================================
 * GESTIONE CONDIVISA LAUNCHER E DIALOGHI DI BACKUP
 * ====================================================================
 * Centralizza i launcher di sistema (`CreateDocument` / `OpenDocument`),
 * i Toast di esito, il feedback aptico e i dialoghi di conferma importazione
 * evitando duplicazioni tra `BackupScreenPortrait` e `BackupScreenLandscape`.
 */
@Composable
internal fun rememberBackupActionsState(
    viewModel: MatchViewModel
): BackupActionsState {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    var showReplaceWarningUri by remember { mutableStateOf<Uri?>(null) }
    var showIncompatibleFileError by remember { mutableStateOf(false) }

    val msgExportOk = stringResource(R.string.msg_backup_esportato_ok)
    val msgImportOkTemplate = stringResource(R.string.msg_backup_importato_ok)
    val msgErrorTemplate = stringResource(R.string.msg_backup_errore)

    // Launcher di sistema per salvare il file JSON sul dispositivo
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupToUri(
                context = context,
                uri = uri,
                onSuccess = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    Toast.makeText(context, msgExportOk, Toast.LENGTH_LONG).show()
                },
                onError = { errorMsg ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    Toast.makeText(context, String.format(msgErrorTemplate, errorMsg), Toast.LENGTH_LONG).show()
                }
            )
        }
    }

    // Launcher di sistema per selezionare un file JSON da importare
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingImportUri = uri
        }
    }

    // Dialoghi modali di conferma (Unisci / Sostituisci / Errore formato)
    BackupImportDialogs(
        pendingImportUri = pendingImportUri,
        onPendingImportUriChange = { pendingImportUri = it },
        showReplaceWarningUri = showReplaceWarningUri,
        onShowReplaceWarningUriChange = { showReplaceWarningUri = it },
        showIncompatibleFileError = showIncompatibleFileError,
        onShowIncompatibleFileErrorChange = { showIncompatibleFileError = it },
        viewModel = viewModel,
        onImportSuccess = { count ->
            Toast.makeText(context, String.format(msgImportOkTemplate, count), Toast.LENGTH_LONG).show()
        }
    )

    return remember(viewModel, msgExportOk, msgErrorTemplate) {
        BackupActionsState(
            triggerExportSave = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                exportLauncher.launch("ScoreCounter_Backup_$timeStamp.json")
            },
            triggerExportShare = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                val backupFileName = "ScoreCounter_Backup_$timeStamp.json"
                val jsonString = viewModel.generateBackupJsonString()
                shareBackupJsonFile(context, jsonString, backupFileName)
            },
            triggerImportFile = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            }
        )
    }
}

/**
 * ====================================================================
 * SCHERMATA DEDICATA: BACKUP E RIPRISTINO DATI (BackupScreen)
 * ====================================================================
 * Schermata a schermo intero integrata nel grafo di navigazione con
 * supporto alla gesture nativa "Indietro" (BackHandler) e animazioni
 * predittive del NavHost.
 *
 * Adotta il Design System Material 3 Expressive con tavola contenitiva
 * esterna (`surfaceVariant`) e card interne animate per l'esportazione
 * e l'importazione dei dati JSON, delegando il layout orizzontale
 * dedicato al file `BackupScreenLandscape.kt`.
 */
@Composable
fun BackupScreen(
    viewModel: MatchViewModel,
    onNavigateBack: () -> Unit
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    // BACKHANDLER NATIVO: Riconnette la gesture "Indietro" di Android per tornare indietro nel NavHost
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
                BackupScreenLandscape(
                    viewModel = viewModel,
                    onNavigateBack = onNavigateBack
                )
            } else {
                BackupScreenPortrait(
                    viewModel = viewModel,
                    onNavigateBack = onNavigateBack
                )
            }
        }
    }
}

/**
 * ====================================================================
 * CARD 1: ESPORTAZIONE SALVATAGGI (Con animazione flusso App -> .JSON)
 * ====================================================================
 */
@Composable
internal fun BackupExportCard(
    onExportSaveClick: () -> Unit,
    onExportShareClick: () -> Unit,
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
            // Su Tablet distribuisce gli elementi lungo l'altezza evitando spazi vuoti
            verticalArrangement = if (isTablet) {
                Arrangement.SpaceBetween
            } else {
                Arrangement.spacedBy(if (compact) 7.dp else 12.dp)
            }
        ) {
            SectionTitleWithBorderedIcon(
                icon = Icons.Filled.Upload,
                title = stringResource(R.string.titolo_esporta_backup).stripLeadingEmoji(),
                iconTint = primaryColor,
                iconContainerColor = primaryColor.copy(alpha = 0.12f),
                iconBorderColor = primaryColor.copy(alpha = 0.35f),
                titleColor = primaryColor,
                titleStyle = when {
                    isTablet -> MaterialTheme.typography.titleLarge
                    compact -> MaterialTheme.typography.titleSmall
                    else -> MaterialTheme.typography.titleMedium
                },
                compact = compact
            )

            // Illustrazione vettoriale animata del flusso App -> File .JSON protetto
            BackupExportFlowAnimation(
                compact = compact,
                isTablet = isTablet
            )

            Text(
                text = stringResource(R.string.msg_esporta_backup),
                style = when {
                    isTablet -> MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp)
                    compact -> MaterialTheme.typography.bodySmall
                    else -> MaterialTheme.typography.bodyMedium
                },
                color = MaterialTheme.colorScheme.onSurface
            )

            // Pulsanti affiancati: Salva sul dispositivo + Condividi file
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onExportSaveClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(if (isTablet) 50.dp else if (compact) 38.dp else 44.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.SaveAlt,
                        contentDescription = null,
                        modifier = Modifier.size(if (isTablet) 20.dp else if (compact) 15.dp else 18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    AutoResizedText(
                        text = stringResource(R.string.opt_salva_dispositivo),
                        fontWeight = FontWeight.Bold,
                        style = if (isTablet) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = onExportShareClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(if (isTablet) 50.dp else if (compact) 38.dp else 44.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, primaryColor),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(if (isTablet) 20.dp else if (compact) 15.dp else 18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    AutoResizedText(
                        text = stringResource(R.string.opt_condividi_backup),
                        fontWeight = FontWeight.Bold,
                        style = if (isTablet) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelLarge,
                        color = primaryColor
                    )
                }
            }
        }
    }
}

/**
 * ====================================================================
 * CARD 2: IMPORTAZIONE SALVATAGGI (Con animazione flusso .JSON -> App)
 * ====================================================================
 */
@Composable
internal fun BackupImportCard(
    onImportClick: () -> Unit,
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
            // Su Tablet allinea il pulsante al bordo inferiore della card
            verticalArrangement = if (isTablet) {
                Arrangement.SpaceBetween
            } else {
                Arrangement.spacedBy(if (compact) 7.dp else 12.dp)
            }
        ) {
            SectionTitleWithBorderedIcon(
                icon = Icons.Filled.Download,
                title = stringResource(R.string.titolo_importa_backup).stripLeadingEmoji(),
                iconTint = primaryColor,
                iconContainerColor = primaryColor.copy(alpha = 0.12f),
                iconBorderColor = primaryColor.copy(alpha = 0.35f),
                titleColor = primaryColor,
                titleStyle = when {
                    isTablet -> MaterialTheme.typography.titleLarge
                    compact -> MaterialTheme.typography.titleSmall
                    else -> MaterialTheme.typography.titleMedium
                },
                compact = compact
            )

            // Illustrazione vettoriale animata del ripristino dati dal file .JSON
            BackupImportFlowAnimation(
                compact = compact,
                isTablet = isTablet
            )

            Text(
                text = stringResource(R.string.msg_importa_backup),
                style = when {
                    isTablet -> MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp)
                    compact -> MaterialTheme.typography.bodySmall
                    else -> MaterialTheme.typography.bodyMedium
                },
                color = MaterialTheme.colorScheme.onSurface
            )

            Button(
                onClick = onImportClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isTablet) 50.dp else if (compact) 38.dp else 44.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.FolderZip,
                    contentDescription = null,
                    modifier = Modifier.size(if (isTablet) 20.dp else if (compact) 15.dp else 18.dp)
                )
                Spacer(Modifier.width(8.dp))
                AutoResizedText(
                    text = stringResource(R.string.btn_importa_file),
                    fontWeight = FontWeight.Bold,
                    style = if (isTablet) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

/**
 * ====================================================================
 * PULSANTE DI CHIUSURA CONDIVISO: "CHIUDI"
 * ====================================================================
 * Include la protezione `isClosing` per prevenire doppi click rapidi
 * durante l'animazione di uscita dal NavHost.
 */
@Composable
private fun BackupCloseButton(
    onNavigateBack: () -> Unit,
    buttonHeight: Dp = 52.dp,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var isClosing by remember { mutableStateOf(false) }

    OutlinedButton(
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
            text = stringResource(R.string.btn_chiudi_backup),
            fontWeight = FontWeight.Bold,
            style = if (buttonHeight > 58.dp) {
                MaterialTheme.typography.titleLarge
            } else {
                MaterialTheme.typography.titleMedium
            },
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * ====================================================================
 * DOCK INFERIORE ANCORATO (Condiviso tra Portrait e Landscape)
 * ====================================================================
 */
@Composable
internal fun BackupBottomActionBar(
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
            BackupCloseButton(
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
internal fun BackupScreenPortrait(
    viewModel: MatchViewModel,
    onNavigateBack: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val isTabletPortrait = configuration.screenWidthDp >= 600
    val backupActions = rememberBackupActionsState(viewModel = viewModel)

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .displayCutoutPadding(),
        containerColor = Color.Transparent,
        bottomBar = {
            BackupBottomActionBar(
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
            // TITOLO DEDICATO IN ALTO A SINISTRA ("Backup e ripristino dati")
            AutoResizedText(
                text = stringResource(R.string.titolo_backup_dialog),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            // GRANDE TAVOLO CONTENITIVO (Outer Card) CON LE 2 SCHEDE ANIMATE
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
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    BackupExportCard(
                        onExportSaveClick = backupActions.triggerExportSave,
                        onExportShareClick = backupActions.triggerExportShare,
                        compact = false
                    )

                    BackupImportCard(
                        onImportClick = backupActions.triggerImportFile,
                        compact = false
                    )
                }
            }
        }
    }
}

/**
 * ====================================================================
 * DIALOGHI MODALI DI CONFERMA PER IMPORTAZIONE (Unisci / Sostituisci / Avviso Errore)
 * ====================================================================
 */
@Composable
private fun BackupImportDialogs(
    pendingImportUri: Uri?,
    onPendingImportUriChange: (Uri?) -> Unit,
    showReplaceWarningUri: Uri?,
    onShowReplaceWarningUriChange: (Uri?) -> Unit,
    showIncompatibleFileError: Boolean,
    onShowIncompatibleFileErrorChange: (Boolean) -> Unit,
    viewModel: MatchViewModel,
    onImportSuccess: (Int) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    pendingImportUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { onPendingImportUriChange(null) },
            icon = {
                Icon(
                    imageVector = Icons.Filled.FolderZip,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.titolo_conferma_import),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.desc_dettagliata_import),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val importUri = uri
                            onPendingImportUriChange(null)
                            viewModel.importBackupFromUri(
                                context = context,
                                uri = importUri,
                                isMerge = true,
                                onSuccess = { count ->
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    onImportSuccess(count)
                                },
                                onError = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onShowIncompatibleFileErrorChange(true)
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        AutoResizedText(
                            text = stringResource(R.string.btn_unisci_dati),
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (viewModel.hasSavedData) {
                                onShowReplaceWarningUriChange(uri)
                                onPendingImportUriChange(null)
                            } else {
                                val importUri = uri
                                onPendingImportUriChange(null)
                                viewModel.importBackupFromUri(
                                    context = context,
                                    uri = importUri,
                                    isMerge = false,
                                    onSuccess = { count ->
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        onImportSuccess(count)
                                    },
                                    onError = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onShowIncompatibleFileErrorChange(true)
                                    }
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                    ) {
                        AutoResizedText(
                            text = stringResource(R.string.btn_sostituisci_dati),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onPendingImportUriChange(null)
                        },
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        AutoResizedText(
                            text = stringResource(R.string.btn_annulla),
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }

    showReplaceWarningUri?.let { uri ->
        AlertDialog(
            onDismissRequest = {
                onPendingImportUriChange(uri)
                onShowReplaceWarningUriChange(null)
            },
            icon = {
                Icon(imageVector = Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(38.dp))
            },
            title = {
                Text(text = stringResource(R.string.titolo_warning_sostituisci), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            },
            text = {
                Text(text = stringResource(R.string.msg_warning_sostituisci), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val importUri = uri
                            onShowReplaceWarningUriChange(null)
                            viewModel.importBackupFromUri(
                                context = context,
                                uri = importUri,
                                isMerge = false,
                                onSuccess = { count ->
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    onImportSuccess(count)
                                },
                                onError = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onShowIncompatibleFileErrorChange(true)
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        AutoResizedText(
                            text = stringResource(R.string.btn_procedi_sostituisci),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onError
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onPendingImportUriChange(uri)
                            onShowReplaceWarningUriChange(null)
                        },
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        AutoResizedText(
                            text = stringResource(R.string.btn_annulla),
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }

    if (showIncompatibleFileError) {
        AlertDialog(
            onDismissRequest = { onShowIncompatibleFileErrorChange(false) },
            icon = {
                Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(38.dp)
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.titolo_errore_import),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.msg_errore_import_file),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        onShowIncompatibleFileErrorChange(false)
                    },
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    AutoResizedText(
                        text = stringResource(R.string.btn_chiudi_backup),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }
}