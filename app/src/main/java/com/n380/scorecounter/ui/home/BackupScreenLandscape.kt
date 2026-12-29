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
import com.n380.scorecounter.viewmodel.MatchViewModel

/**
 * ====================================================================
 * LAYOUT ORIZZONTALE DEDICATO: BACKUP E RIPRISTINO (BackupScreenLandscape)
 * ====================================================================
 * Segue l'architettura bilanciata di `AboutAppScreenLandscape.kt` e
 * `DonationScreenLandscape.kt` con titolo in alto a sinistra, tavolo
 * contenitivo unico (`surfaceVariant`) e dock inferiore ancorato:
 * - **Colonna sinistra (50%)**: Esportazione salvataggi (`BackupExportCard`)
 *   con animazione flusso verso `.json`.
 * - **Colonna destra (50%)**: Importazione salvataggi (`BackupImportCard`)
 *   con animazione ripristino da file `.json`.
 */
@Composable
internal fun BackupScreenLandscape(
    viewModel: MatchViewModel,
    onNavigateBack: () -> Unit
) {
    val configuration = LocalConfiguration.current
    // Distingue i tablet orizzontali dagli smartphone ruotati in landscape
    val isTabletLandscape = configuration.screenWidthDp >= 840 && configuration.screenHeightDp >= 500

    // Stato condiviso con launcher di sistema e dialoghi di conferma importazione;
    // passa `onNavigateBack` per chiudere automaticamente la schermata a importazione riuscita
    val backupActions = rememberBackupActionsState(
        viewModel = viewModel,
        onNavigateBack = onNavigateBack
    )

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .displayCutoutPadding(),
        containerColor = Color.Transparent,
        bottomBar = {
            // Dock inferiore ancorato allo schermo con pulsante "Chiudi" (maxContentWidth allineato al tavolo 960dp/1140dp)
            BackupBottomActionBar(
                onNavigateBack = onNavigateBack,
                buttonHeight = if (isTabletLandscape) 62.dp else 46.dp,
                maxContentWidth = if (isTabletLandscape) 1140.dp else 960.dp,
                isBusy = viewModel.isBackupOperationInProgress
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
            // Titolo principale allineato al bordo sinistro del contenitore
            Row(
                modifier = Modifier
                    .widthIn(max = if (isTabletLandscape) 1140.dp else 960.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AutoResizedText(
                    text = stringResource(R.string.titolo_backup_dialog),
                    style = if (isTabletLandscape) {
                        MaterialTheme.typography.headlineLarge
                    } else {
                        MaterialTheme.typography.headlineSmall
                    },
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Tavolo contenitivo principale (Outer Card) adattato al form factor attivo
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
                    TabletLandscapeBackupBentoGrid(
                        backupActions = backupActions,
                        isBusy = viewModel.isBackupOperationInProgress
                    )
                } else {
                    SmartphoneLandscapeBackupSplitGrid(
                        backupActions = backupActions,
                        isBusy = viewModel.isBackupOperationInProgress
                    )
                }
            }
        }
    }
}

/**
 * ====================================================================
 * 1. GRIGLIA SMARTPHONE LANDSCAPE (50% SINISTRA / 50% DESTRA)
 * ====================================================================
 * Affianca le due opzioni in modo simmetrico con layout compatto e
 * `verticalScroll` di sicurezza per schermi bassi o caratteri ingranditi.
 */
@Composable
private fun SmartphoneLandscapeBackupSplitGrid(
    backupActions: BackupActionsState,
    isBusy: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        // COLONNA SINISTRA (50%): ESPORTAZIONE SALVATAGGI
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center
        ) {
            BackupExportCard(
                onExportSaveClick = backupActions.triggerExportSave,
                onExportShareClick = backupActions.triggerExportShare,
                compact = true,
                isBusy = isBusy
            )
        }

        // COLONNA DESTRA (50%): IMPORTAZIONE SALVATAGGI
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center
        ) {
            BackupImportCard(
                onImportClick = backupActions.triggerImportFile,
                compact = true,
                isBusy = isBusy
            )
        }
    }
}

/**
 * ====================================================================
 * 2. GRIGLIA BENTO TABLET LANDSCAPE (50% SINISTRA / 50% DESTRA)
 * ====================================================================
 * Estende entrambe le card a tutta altezza (`fillMaxHeight()`) con
 * animazioni ampie al centro e pulsanti allineati sul bordo inferiore.
 */
@Composable
private fun TabletLandscapeBackupBentoGrid(
    backupActions: BackupActionsState,
    isBusy: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // COLONNA SINISTRA (50%): ESPORTAZIONE SALVATAGGI A TUTTA ALTEZZA
        BackupExportCard(
            onExportSaveClick = backupActions.triggerExportSave,
            onExportShareClick = backupActions.triggerExportShare,
            compact = false,
            isTablet = true,
            isBusy = isBusy,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )

        // COLONNA DESTRA (50%): IMPORTAZIONE SALVATAGGI A TUTTA ALTEZZA
        BackupImportCard(
            onImportClick = backupActions.triggerImportFile,
            compact = false,
            isTablet = true,
            isBusy = isBusy,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
    }
}