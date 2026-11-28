package com.n380.scorecounter.ui.components

import android.content.res.Configuration
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.n380.scorecounter.R
import com.n380.scorecounter.ui.screens.landscape.BackupRestoreDialogLandscape
import com.n380.scorecounter.viewmodel.MatchViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * ====================================================================
 * STATO DELLA NAVIGAZIONE INTERNA AL DIALOGO DI BACKUP
 * ====================================================================
 * - MAIN: Vista principale con le schede di esportazione e importazione.
 * - EXPORT_CHOICE: Sotto-vista animata per la scelta tra "Salva sul dispositivo" e "Condividi file".
 *
 * Visibilità 'internal' per essere condiviso tra il layout Portrait e il file Landscape separato.
 */
internal enum class ExportScreen { MAIN, EXPORT_CHOICE }

/**
 * 🧠 HELPER PULIZIA EMOJI DALLE STRINGHE:
 * Rimuove eventuali emoji o simboli iniziali presenti nei titoli delle risorse XML
 * (es. "📤 Esporta salvataggi" -> "Esporta salvataggi") così da poterli affiancare
 * a icone vettoriali Material 3 pulite senza toccare i file strings.xml.
 */
internal fun String.stripLeadingEmoji(): String =
    this.dropWhile { !it.isLetter() }.trim()

/**
 * ====================================================================
 * COMPONENTE UI: DIALOGO BACKUP E RIPRISTINO DATI (JSON)
 * ====================================================================
 * Gestisce l'intero flusso di esportazione e importazione dei salvataggi dell'app
 * con navigazione interna a scorrimento orizzontale (AnimatedContent) e altezza dinamica,
 * delegando la presentazione ai layout dedicati Portrait e Landscape (Smartphone/Tablet).
 */
@Composable
fun BackupRestoreDialog(
    viewModel: MatchViewModel,
    onDismiss: () -> Unit,
    onImportSuccess: (String) -> Unit
) {
    // LocalContext.current fornisce l'accesso al contesto fisico di Android per avviare Activity o Toast
    val context = LocalContext.current

    // LocalHapticFeedback.current fornisce il motore delle vibrazioni del dispositivo per un feedback tattile fluido
    val haptic = LocalHapticFeedback.current

    // LocalConfiguration.current legge le informazioni hardware dello schermo in tempo reale (orientamento, altezza, larghezza)
    val configuration = LocalConfiguration.current

    // Identifichiamo se lo schermo è in orientamento Orizzontale (Landscape)
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    // --------------------------------------------------------------------
    // STATI REATTIVI LOCALI PER IL FLUSSO DEI SOTTO-DIALOGHI
    // --------------------------------------------------------------------
    // `pendingImportUri`: Conserva l'URI del file selezionato dall'utente fino a quando non sceglie la modalità di ripristino
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }

    // `showReplaceWarningUri`: Conserva l'URI se l'utente sceglie di sovrascrivere i dati e l'app contiene già delle partite
    var showReplaceWarningUri by remember { mutableStateOf<Uri?>(null) }

    // `showIncompatibleFileError`: Flag booleano attivato se il file selezionato dall'utente non è un JSON valido di ScoreCounter
    var showIncompatibleFileError by remember { mutableStateOf(false) }

    // Stringhe di notifica pre-calcolate nel contesto Composable per la formattazione dei messaggi
    val msgExportOk = stringResource(R.string.msg_backup_esportato_ok)
    val msgImportOkTemplate = stringResource(R.string.msg_backup_importato_ok)
    val msgErrorTemplate = stringResource(R.string.msg_backup_errore)

    // --------------------------------------------------------------------
    // 🧠 LAUNCHER DI SISTEMA PER L'ESPORTAZIONE DEL FILE (CreateDocument)
    // --------------------------------------------------------------------
    // `ActivityResultContracts.CreateDocument("application/json")` chiede ad Android di aprire
    // il gestore file nativo con il tasto "Salva". Restituisce l'URI del nuovo file creato.
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        // Se l'utente non ha annullato l'operazione ed ha scelto dove salvare il file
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

    // --------------------------------------------------------------------
    // 🧠 LAUNCHER DI SISTEMA PER L'IMPORTAZIONE DEL FILE (OpenDocument)
    // --------------------------------------------------------------------
    // `ActivityResultContracts.OpenDocument()` apre il selettore file nativo di Android per scegliere un file esistente.
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        // Se l'utente ha selezionato un file, salviamo il suo indirizzo URI nello stato per aprire la schermata di scelta
        if (uri != null) {
            pendingImportUri = uri
        }
    }

    // RENDER PRINCIPALE IN BASE ALL'ORIENTAMENTO
    if (isLandscape) {
        BackupRestoreDialogLandscape(
            onExportSaveClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                exportLauncher.launch("ScoreCounter_Backup_$timeStamp.json")
            },
            onExportShareClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                val backupFileName = "ScoreCounter_Backup_$timeStamp.json"
                val jsonString = viewModel.generateBackupJsonString()
                shareBackupJsonFile(context, jsonString, backupFileName)
            },
            onImportClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onDismiss = onDismiss
        )
    } else {
        BackupRestoreDialogPortrait(
            onExportSaveClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                exportLauncher.launch("ScoreCounter_Backup_$timeStamp.json")
            },
            onExportShareClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                val backupFileName = "ScoreCounter_Backup_$timeStamp.json"
                val jsonString = viewModel.generateBackupJsonString()
                shareBackupJsonFile(context, jsonString, backupFileName)
            },
            onImportClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onDismiss = onDismiss
        )
    }

    // SOTTO-DIALOGO 1: SCELTA MODALITÀ DI RIPRISTINO (Unisci vs Sostituisci)
    pendingImportUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImportUri = null },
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
                            pendingImportUri = null
                            viewModel.importBackupFromUri(
                                context = context,
                                uri = importUri,
                                isMerge = true,
                                onSuccess = { count ->
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    onImportSuccess(String.format(msgImportOkTemplate, count))
                                },
                                onError = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    showIncompatibleFileError = true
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
                        AutoResizedText(text = stringResource(R.string.btn_unisci_dati), fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (viewModel.hasSavedData) {
                                showReplaceWarningUri = uri
                                pendingImportUri = null
                            } else {
                                val importUri = uri
                                pendingImportUri = null
                                viewModel.importBackupFromUri(
                                    context = context,
                                    uri = importUri,
                                    isMerge = false,
                                    onSuccess = { count ->
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        onImportSuccess(String.format(msgImportOkTemplate, count))
                                    },
                                    onError = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        showIncompatibleFileError = true
                                    }
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                    ) {
                        AutoResizedText(text = stringResource(R.string.btn_sostituisci_dati), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                    }

                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            pendingImportUri = null
                        },
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        AutoResizedText(text = stringResource(R.string.btn_annulla), fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }

    // SOTTO-DIALOGO 2: AVVISO SOSTITUZIONE DATI ESISTENTI
    showReplaceWarningUri?.let { uri ->
        AlertDialog(
            onDismissRequest = {
                pendingImportUri = uri
                showReplaceWarningUri = null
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
                            showReplaceWarningUri = null
                            viewModel.importBackupFromUri(
                                context = context,
                                uri = importUri,
                                isMerge = false,
                                onSuccess = { count ->
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    onImportSuccess(String.format(msgImportOkTemplate, count))
                                },
                                onError = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    showIncompatibleFileError = true
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        AutoResizedText(text = stringResource(R.string.btn_procedi_sostituisci), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onError)
                    }

                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            pendingImportUri = uri
                            showReplaceWarningUri = null
                        },
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        AutoResizedText(text = stringResource(R.string.btn_annulla), fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }

    // SOTTO-DIALOGO 3: AVVISO FILE CORROTTO / NON COMPATIBILE
    if (showIncompatibleFileError) {
        AlertDialog(
            onDismissRequest = { showIncompatibleFileError = false },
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
                        showIncompatibleFileError = false
                    },
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    AutoResizedText(
                        text = stringResource(R.string.btn_ho_capito),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }
}

/**
 * ====================================================================
 * LAYOUT VERTICALE (Portrait) PER IL DIALOGO PRINCIPALE
 * ====================================================================
 * Con navigazione interna animata (AnimatedContent + GPU graphicsLayer)
 * tra vista principale e sotto-menu di esportazione.
 */
@Composable
private fun BackupRestoreDialogPortrait(
    onExportSaveClick: () -> Unit,
    onExportShareClick: () -> Unit,
    onImportClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    // Su tablet in verticale limitiamo la larghezza massima a 520.dp per non allargare eccessivamente il modale
    val isTabletPortrait = configuration.screenWidthDp >= 600
    val haptic = LocalHapticFeedback.current

    var currentScreen by remember { mutableStateOf(ExportScreen.MAIN) }

    // Intercettazione del tasto Back di sistema per tornare alla vista principale invece di chiudere il dialogo
    BackHandler(enabled = currentScreen == ExportScreen.EXPORT_CHOICE) {
        currentScreen = ExportScreen.MAIN
    }

    Dialog(
        onDismissRequest = onDismiss,
        // 🧠 PROTEZIONE TOCCO INVOLONTARIO:
        // `dismissOnClickOutside = false` impedisce la chiusura accidentale del dialogo se l'utente tocca lo sfondo scuro esterno.
        // L'unico modo per uscire è premere il tasto Chiudi/Indietro o il comando Indietro di Android.
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        Surface(
            modifier = Modifier
                .then(
                    if (isTabletPortrait) {
                        Modifier.widthIn(max = 520.dp).fillMaxWidth(0.75f)
                    } else {
                        Modifier.fillMaxWidth(0.92f)
                    }
                )
                .wrapContentHeight()
                .heightIn(max = screenHeight * 0.88f),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.background,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
        ) {
            AnimatedContent(
                targetState = currentScreen,
                // 🧠 OTTIMIZZAZIONE PRESTAZIONI (Accelerazione Hardware GPU):
                // `Modifier.graphicsLayer()` forza il rendering off-screen su GPU durante lo slide,
                // garantendo 60/120 FPS stabili senza ricalcoli CPU per ogni pixel spostato.
                modifier = Modifier.graphicsLayer(),
                transitionSpec = {
                    val slideTween = tween<IntOffset>(200, easing = FastOutSlowInEasing)
                    val fadeTween = tween<Float>(180, easing = FastOutSlowInEasing)

                    val contentTransform = if (targetState == ExportScreen.EXPORT_CHOICE) {
                        (slideInHorizontally(animationSpec = slideTween) { width -> width / 5 } + fadeIn(animationSpec = fadeTween)) togetherWith
                                (slideOutHorizontally(animationSpec = slideTween) { width -> -width / 5 } + fadeOut(animationSpec = fadeTween))
                    } else {
                        (slideInHorizontally(animationSpec = slideTween) { width -> -width / 5 } + fadeIn(animationSpec = fadeTween)) togetherWith
                                (slideOutHorizontally(animationSpec = slideTween) { width -> width / 5 } + fadeOut(animationSpec = fadeTween))
                    }

                    // 🧠 FIX DEFINITIVO SCATTI & RITARDO PULSANTE "CHIUDI" (snap SizeTransform):
                    // Interpolare gradualmente l'altezza dentro un Dialog Android costringe il WindowManager
                    // a ridimensionare la finestra di sistema su ogni singolo frame (IPC bloccante) e schiaccia
                    // temporaneamente la colonna centrale di MAIN, facendo comparire il tasto Chiudi in ritardo.
                    // Con `snap()`, la finestra assume subito l'altezza finale al Frame 0 in un unico passaggio
                    // e l'intera schermata (incluso Chiudi) entra fluida senza alcun lag.
                    contentTransform.using(
                        SizeTransform(clip = false) { _, _ -> snap() }
                    )
                },
                label = "BackupPortraitAnimation"
            ) { screen ->
                when (screen) {
                    ExportScreen.MAIN -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentHeight()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Intestazione con l'icona originale dei tre dischi impilati (Icons.Filled.Storage)
                            // Senza riquadri colorati attorno all'icona, per non farla sembrare un pulsante.
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Storage,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .padding(end = 10.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.titolo_backup_dialog),
                                        fontWeight = FontWeight.Black,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = stringResource(R.string.desc_backup_dialog),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Scheda 1: Esporta salvataggi (Icona Material pulita accanto al titolo)
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Upload,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.titolo_esporta_backup).stripLeadingEmoji(),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                        }
                                        Text(
                                            text = stringResource(R.string.msg_esporta_backup),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Button(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                                currentScreen = ExportScreen.EXPORT_CHOICE
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(44.dp),
                                            shape = RoundedCornerShape(16.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        ) {
                                            Icon(Icons.Filled.Upload, null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = stringResource(R.string.btn_esporta_backup),
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                // Scheda 2: Importa salvataggi (Icona Material pulita accanto al titolo)
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Download,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.titolo_importa_backup).stripLeadingEmoji(),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                        }
                                        Text(
                                            text = stringResource(R.string.msg_importa_backup),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        OutlinedButton(
                                            onClick = onImportClick,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(44.dp),
                                            shape = RoundedCornerShape(16.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                        ) {
                                            Icon(Icons.Filled.Download, null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = stringResource(R.string.btn_importa_file),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            // Tasto Chiudi
                            OutlinedButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Icon(Icons.Filled.Close, null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.btn_chiudi_backup),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    ExportScreen.EXPORT_CHOICE -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentHeight()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Intestazione con icona Material pulita (senza riquadri colorati)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Upload,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = stringResource(R.string.titolo_dialog_esporta_scelta),
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Corpo opzioni
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Opzione 1: Salva sul dispositivo
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        onExportSaveClick()
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.SaveAlt,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(26.dp)
                                        )

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.opt_salva_dispositivo),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = stringResource(R.string.desc_salva_dispositivo),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                // Opzione 2: Condividi file
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        onExportShareClick()
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Share,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(26.dp)
                                        )

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.opt_condividi_backup),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = stringResource(R.string.desc_condividi_backup),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            // Tasto Indietro
                            OutlinedButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    currentScreen = ExportScreen.MAIN
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.btn_indietro),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}