package com.n380.scorecounter.ui.screens.landscape

import android.content.Context
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.view.drawToBitmap
import com.n380.scorecounter.R
import com.n380.scorecounter.model.getHistoricalCecchino
import com.n380.scorecounter.model.getHistoricalFenice
import com.n380.scorecounter.model.getHistoricalGambero
import com.n380.scorecounter.model.getHistoricalInarrestabile
import com.n380.scorecounter.model.getWinnerNames
import com.n380.scorecounter.model.getWinnerFormattedNames
import com.n380.scorecounter.model.getRankedPlayers
import com.n380.scorecounter.ui.components.AutoResizedText
import com.n380.scorecounter.ui.components.ClearInputButton
import com.n380.scorecounter.ui.components.ScoreChart
import com.n380.scorecounter.ui.components.SlideUpAnimatedVisibility
import com.n380.scorecounter.ui.components.buildMatchShareText
import com.n380.scorecounter.ui.components.formatDate
import com.n380.scorecounter.ui.components.formatTime
import com.n380.scorecounter.ui.components.launchShareIntent
import com.n380.scorecounter.ui.components.launchShareIntentWithImage
import com.n380.scorecounter.viewmodel.MatchViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date

/**
 * ====================================================================
 * SCHERMATA DIDATTICA: HomeScreenLandscape (Modalità Orizzontale Reattiva)
 * ====================================================================
 * 🧠 CONCETTI TEORICI CHIAVE DI JETPACK COMPOSE (SUDDIVISI PER L'INSEGNAMENTO):
 *
 * 1. LAYOUT RESPONSIVE ED ESPANSO (DISPOSIZIONE A 2 COLONNE):
 *    In orientamento Landscape (orizzontale), l'altezza dello schermo scende a ~360-400dp.
 *    I layout verticali a colonna singola soffrono perché gli elementi si schiacciano.
 *    Soluzione: Usiamo una `Row` per creare due pannelli affiancati:
 *    - Pannello Sinistro (weight = 0.38f): Comandi principali (Titolo, 3 Action Cards, Tasto Nuova Sfida).
 *    - Pannello Destro (weight = 0.62f): Tavolo dello storico con griglia di partite a 2 colonne.
 *
 * 2. WINDOW INSETS & HARDWARE CUTOUT (displayCutoutPadding):
 *    Gli smartphone moderni possiedono fori per la fotocamera (punch-hole) o tacche (notch)
 *    posizionati a sinistra, destra o al centro.
 *    Usando `Modifier.displayCutoutPadding()`, Android calcola la coordinata esatta dell'hardware
 *    e sposta la UI lontano dalla lente della fotocamera su QUALSIASI dispositivo!
 *
 * 3. GRIGLIA ADATTIVA E MULTI-DISPOSITIVO (GridCells.Adaptive):
 *    Invece di fissare il numero di colonne, `GridCells.Adaptive(minSize = 220.dp)` dice a Compose:
 *    "Crea quante colonne servono affinché ciascuna sia larga almeno 220dp".
 *    - Su uno smartphone landscape: crea 2 colonne perfette.
 *    - Su un Tablet landscape: crea 3 o 4 colonne in modo dinamico!
 *
 * 4. RIDIMENSIONAMENTO AUTOMATICO DEI TESTI (AutoResizedText):
 *    I testi usano `AutoResizedText` per calcolare lo spazio in Dp disponibile. Se l'utente imposta
 *    un font gigante dalle impostazioni Android, il testo riduce la sua dimensione sp per non tagliarsi.
 * ====================================================================
 */
@Composable
fun HomeScreenLandscape(
    viewModel: MatchViewModel,
    onNavigateToCreate: () -> Unit,
    onNavigateToStats: () -> Unit,
    onNavigateToSettings: () -> Unit = {},
    onShowDonationDialog: () -> Unit,
    onShowAboutDialog: () -> Unit,
    onShowBackupDialog: () -> Unit,
    expandedMatchIndex: Int,
    onExpandedMatchIndexChange: (Int) -> Unit,
    timeFormatter: SimpleDateFormat,
    haptic: HapticFeedback,
    context: Context,
    coroutineScope: CoroutineScope,
    snackbarHostState: SnackbarHostState,
    showNewMatchButton: Boolean,
    modifier: Modifier = Modifier
) {
    // 🧠 BOX IN OVERLAY: Permette di posizionare la SnackbarHost in basso al centro in modalità landscape
    Box(modifier = modifier.fillMaxSize()) {
        // 🧠 TEORIA: La Row dispone gli elementi da sinistra a destra (Asse X).
        Row(
            modifier = Modifier
                .fillMaxSize() // Occupa l'intero display del dispositivo
                // 🧠 TEORIA STATUS BARS PADDING:
                // .statusBarsPadding() garantisce che la UI non finisca sotto l'orologio e la batteria in alto.
                .statusBarsPadding()
                // 🧠 TEORIA NAVIGATION BARS PADDING:
                // .navigationBarsPadding() garantisce che la UI non finisca sotto la barra bianca dei gesti Android in basso.
                .navigationBarsPadding()
                // 📸 TEORIA PROTEZIONE FOTOCAMERA / PUNCH-HOLE:
                // .displayCutoutPadding() interroga il WindowManager di Android per ottenere il rettangolo esatto del foro
                // o tacca della fotocamera (a sinistra, a destra o al centro). Aggiunge il margine necessario solo sul lato
                // dove si trova la lente, spostando i pulsanti al sicuro ed evitando qualsiasi sovrapposizione!
                .displayCutoutPadding()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp) // Distanza tra pannello sinistro e destro
        ) {
            // ====================================================================
            // 🏛️ PANNELLO DI SINISTRA: TITOLO, TAVOLA CONTENITIVA E NUOVA SFIDA
            // ====================================================================
            Column(
                modifier = Modifier
                    .weight(0.38f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // TITOLO DELLA PAGINA "Storico Sfide"
                // 🧠 DESIGN ORIZZONTALE LANDSCAPE:
                // Nel pannello di sinistra della vista landscape, tutte le schede azione
                // (Statistiche Globali, Sostieni ScoreCounter, Info e Backup & Ripristino)
                // sono già chiaramente visibili ed estese all'interno della tavola contenitiva qui sotto.
                // Di conseguenza, l'intestazione rimane pulita con il solo titolo principale.
                AutoResizedText(
                    text = stringResource(R.string.titolo_storico_sfide),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp, start = 2.dp)
                )

                // ------------------------------------------------------------
                // TAVOLA CONTENITIVA (SURFACE VARIANT 24dp): RAGGRUPPA LE 3 SCHEDE AZIONE
                // ------------------------------------------------------------
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(bottom = 10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // ------------------------------------------------------------
                        // CARD AZIONE 1: STATISTICHE GLOBALI
                        // ------------------------------------------------------------
                        if (viewModel.history.isNotEmpty()) {
                            HomeLandscapeActionCard(
                                icon = Icons.Filled.BarChart,
                                title = stringResource(R.string.title_statistiche_landscape),
                                subtitle = stringResource(R.string.subtitle_statistiche_landscape),
                                containerColor = MaterialTheme.colorScheme.surface,
                                iconBackgroundColor = MaterialTheme.colorScheme.primary,
                                iconTintColor = MaterialTheme.colorScheme.onPrimary,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onNavigateToStats()
                                }
                            )
                        }

                        // ------------------------------------------------------------
                        // CARD AZIONE 2: IMPOSTAZIONI E PREFERENZE
                        // ------------------------------------------------------------
                        HomeLandscapeActionCard(
                            icon = Icons.Filled.Settings,
                            title = stringResource(R.string.titolo_impostazioni),
                            subtitle = stringResource(R.string.titolo_impostazioni_esteso),
                            containerColor = MaterialTheme.colorScheme.surface,
                            iconBackgroundColor = MaterialTheme.colorScheme.primaryContainer,
                            iconTintColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onNavigateToSettings()
                            }
                        )

                        // ------------------------------------------------------------
                        // CARD AZIONE 3: BACKUP E RIPRISTINO DATI
                        // ------------------------------------------------------------
                        HomeLandscapeActionCard(
                            icon = Icons.Filled.Storage,
                            title = stringResource(R.string.titolo_backup_dialog),
                            subtitle = stringResource(R.string.desc_backup_dialog),
                            containerColor = MaterialTheme.colorScheme.surface,
                            iconBackgroundColor = MaterialTheme.colorScheme.secondary,
                            iconTintColor = MaterialTheme.colorScheme.onSecondary,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onShowBackupDialog()
                            }
                        )

                        // ------------------------------------------------------------
                        // CARD AZIONE 4: SOSTIENI SCORECOUNTER (DONAZIONE)
                        // ------------------------------------------------------------
                        HomeLandscapeActionCard(
                            icon = Icons.Filled.Favorite,
                            title = stringResource(R.string.title_sostieni_landscape),
                            subtitle = stringResource(R.string.subtitle_sostieni_landscape),
                            containerColor = MaterialTheme.colorScheme.surface,
                            iconBackgroundColor = MaterialTheme.colorScheme.tertiary,
                            iconTintColor = MaterialTheme.colorScheme.onTertiary,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onShowDonationDialog()
                            }
                        )

                        // ------------------------------------------------------------
                        // CARD AZIONE 5: INFO APP & FEEDBACK
                        // ------------------------------------------------------------
                        HomeLandscapeActionCard(
                            icon = Icons.AutoMirrored.Filled.Help,
                            title = stringResource(R.string.title_info_landscape),
                            subtitle = stringResource(R.string.subtitle_info_landscape),
                            containerColor = MaterialTheme.colorScheme.surface,
                            iconBackgroundColor = MaterialTheme.colorScheme.primary,
                            iconTintColor = MaterialTheme.colorScheme.onPrimary,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onShowAboutDialog()
                            }
                        )
                    }
                }

                // ------------------------------------------------------------
                // PULSANTE + NUOVA SFIDA (Ancorato in Basso nel Pannello Sinistro)
                // ------------------------------------------------------------
                SlideUpAnimatedVisibility(
                    visible = showNewMatchButton
                ) {
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.clearMatch()
                            onNavigateToCreate()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(20.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(22.dp)
                        )
                        AutoResizedText(
                            text = stringResource(R.string.btn_nuova_sfida),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // ====================================================================
            // 📋 PANNELLO DI DESTRA: TAVOLO STORICO CON GRIGLIA MATCH A 2 COLONNE
            // ====================================================================
            // 🧠 TEORIA WEIGHT: Modifier.weight(0.62f) assegna il rimanente 62% di larghezza a questo contenitore.
            Card(
                modifier = Modifier
                    .weight(0.62f)
                    .fillMaxHeight(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(24.dp)
            ) {
                HomeHistoryGridTableContent(
                    viewModel = viewModel,
                    timeFormatter = timeFormatter,
                    haptic = haptic,
                    context = context,
                    coroutineScope = coroutineScope,
                    snackbarHostState = snackbarHostState,
                    onExpandMatch = onExpandedMatchIndexChange
                )
            }
        }

        // ==========================================================
        // HOST DELLE NOTIFICHE (SnackbarHost per la modalità Landscape)
        // ==========================================================
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
        )
    }
}

/**
 * ====================================================================
 * COMPONENTE DIDATTICO: HomeLandscapeActionCard
 * ====================================================================
 * Una Card d'azione orizzontale elegante che mostra una pillola circolare con l'icona
 * a sinistra, affiancata da Titolo e Sottotitolo adattivi a destra.
 * ====================================================================
 */
@Composable
private fun HomeLandscapeActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    containerColor: Color,
    iconBackgroundColor: Color,
    iconTintColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 🧠 TEORIA BORDURA MATERIAL YOU:
    // border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)):
    // Aggiunge un bordo sottile ed elegante attorno alla scheda che utilizza il colore 'outline'
    // del sistema Material 3 (Material You), garantendo distinzione visiva e coerenza col tema attivo.
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(
            width = 2.dp,//bordo dei 3 pulsanti (statistiche, sostieni e Info)
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Pillola dell'icona
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = iconBackgroundColor,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTintColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Colonna con Titolo e Sottotitolo (AutoResizedText previene tagli indesiderati)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                AutoResizedText(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                AutoResizedText(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }
        }
    }
}

/**
 * ====================================================================
 * COMPONENTE DIDATTICO: HomeHistoryGridTableContent
 * ====================================================================
 * 🧠 TEORIA GRIGLIE COMPOSE (LazyVerticalGrid & GridCells.Adaptive):
 * `LazyVerticalGrid` ordina gli elementi in una griglia multi-colonna invece che in una sola colonna.
 *
 * Usando `GridCells.Adaptive(minSize = 220.dp)`:
 * - Se lo spazio disponibile nel pannello è 480dp, crea 2 colonne da 240dp.
 * - Se lo spazio su un Tablet è 900dp, crea 3 o 4 colonne automaticamente!
 * ====================================================================
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeHistoryGridTableContent(
    viewModel: MatchViewModel,
    timeFormatter: SimpleDateFormat,
    haptic: HapticFeedback,
    context: Context,
    coroutineScope: CoroutineScope,
    snackbarHostState: SnackbarHostState,
    onExpandMatch: (Int) -> Unit
) {
    val focusManager = LocalFocusManager.current
    var searchQuery by rememberSaveable { mutableStateOf("") }

    // 🧠 TEORIA MEMOIZATION / CACHE (remember):
    // Ricalcola la lista filtrata solo quando cambia searchQuery o viewModel.history, risparmiando cicli CPU durante lo scroll.
    val filteredHistory = remember(searchQuery, viewModel.history) {
        if (searchQuery.isBlank()) {
            viewModel.history
        } else {
            viewModel.history.filter { match ->
                val titleMatches = match.title.contains(searchQuery, ignoreCase = true)
                val playerMatches = match.allPlayers.any { player ->
                    player.name.contains(searchQuery, ignoreCase = true)
                }
                titleMatches || playerMatches
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                // Tocco a vuoto per chiudere la tastiera
                detectTapGestures(onTap = {
                    focusManager.clearFocus()
                })
            }
    ) {
        // --------------------------------------------------------------------
        // BARRA DI RICERCA RIDIMENSIONATA ED ARMONIOSA
        // --------------------------------------------------------------------
        if (viewModel.history.isNotEmpty()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 2.dp),
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                placeholder = {
                    AutoResizedText(
                        text = stringResource(R.string.hint_cerca_sfida),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = stringResource(R.string.desc_cerca_icon),
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        ClearInputButton(
                            onClick = {
                                searchQuery = ""
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            },
                            contentDescription = stringResource(R.string.btn_cancella),
                            modifier = Modifier.padding(end = 6.dp)
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                shape = RoundedCornerShape(12.dp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                )
            )
        }

        // STATI VUOTI E GRIGLIA DEI MATCH
        if (viewModel.history.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        modifier = Modifier
                            .size(60.dp)
                            .padding(bottom = 12.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                    )
                    AutoResizedText(
                        text = stringResource(R.string.titolo_cronologia_vuota),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (filteredHistory.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                    AutoResizedText(
                        text = stringResource(R.string.titolo_nessun_risultato),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            // 🧠 TEORIA GRIDCELLS.ADAPTIVE:
            // GridCells.Adaptive(minSize = 220.dp) calcola dinamicamente la larghezza delle colonne.
            // Se lo schermo è stretto (smartphone) crea 2 colonne, se è largo (tablet) crea 3 o 4 colonne!
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 220.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredHistory) { record ->
                    var expanded by remember { mutableStateOf(false) }

                    // 📸 RIFERIMENTO VIEW PER CONDIVISIONE BITMAP
                    var chartViewByCard by remember { mutableStateOf<View?>(null) }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    expanded = !expanded
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onExpandMatch(viewModel.history.indexOf(record))
                                }
                            ),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AutoResizedText(
                                    text = record.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 6.dp)
                                )
                                if (record.durationSeconds > 0) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Filled.Timer, null,
                                            modifier = Modifier.size(14.dp).padding(end = 2.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = formatTime(record.durationSeconds),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // 🧠 GESTIONE EX-AEQUO (PAREGGIO):
                                // Se ci sono 2 o più vincitori a pari merito, utilizziamo l'etichetta plurale "Vincitori: ..."
                                // AutoResizedText garantisce un ridimensionamento fluido per evitare troncamenti bruschi dei nomi.
                                val winnerNames = record.getWinnerNames()
                                val isMultipleWinners = winnerNames.size > 1
                                val formattedWinners = record.getWinnerFormattedNames()
                                val labelRes = if (isMultipleWinners) R.string.label_vincitori else R.string.label_vincitore

                                AutoResizedText(
                                    text = stringResource(labelRes, formattedWinners),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f).padding(end = 4.dp)
                                )
                                Icon(
                                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            AnimatedVisibility(visible = expanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // ============================================================
                                    // 1. MODULO CLASSIFICA E PODIO
                                    // ============================================================
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            // 🧠 GESTIONE CLASSIFICA CON EX-AEQUO:
                                            // Calcola le posizioni tenendo conto del pareggio (1°, 1°, 3°...)
                                            val rankedPlayersWithPositions = record.getRankedPlayers()

                                            rankedPlayersWithPositions.forEach { (playerRecord, position) ->
                                                val isFirst = position == 1

                                                if (isFirst) {
                                                    Surface(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                                        border = BorderStroke(
                                                            width = 1.dp,
                                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                                        )
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 8.dp, vertical = 6.dp),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Row(
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .padding(end = 6.dp),
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Filled.EmojiEvents,
                                                                    contentDescription = null,
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier
                                                                        .size(16.dp)
                                                                        .padding(end = 4.dp)
                                                                )
                                                                Text(
                                                                    text = stringResource(
                                                                        R.string.label_classifica_primo,
                                                                        playerRecord.name
                                                                    ),
                                                                    style = MaterialTheme.typography.bodyMedium,
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }

                                                            Surface(
                                                                shape = RoundedCornerShape(6.dp),
                                                                color = MaterialTheme.colorScheme.primary
                                                            ) {
                                                                Text(
                                                                    text = stringResource(
                                                                        R.string.label_punti,
                                                                        playerRecord.score
                                                                    ),
                                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                                        fontFeatureSettings = "tnum"
                                                                    ),
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                } else {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 4.dp, vertical = 1.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .padding(end = 6.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Surface(
                                                                shape = RoundedCornerShape(6.dp),
                                                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                                                modifier = Modifier.size(20.dp)
                                                            ) {
                                                                Box(contentAlignment = Alignment.Center) {
                                                                    Text(
                                                                        text = "$position°",
                                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                                            fontFeatureSettings = "tnum"
                                                                        ),
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                                                    )
                                                                }
                                                            }
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            Text(
                                                                text = playerRecord.name,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                fontWeight = FontWeight.Medium,
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }

                                                        Text(
                                                            text = stringResource(
                                                                R.string.label_punti,
                                                                playerRecord.score
                                                            ),
                                                            style = MaterialTheme.typography.bodySmall.copy(
                                                                fontFeatureSettings = "tnum"
                                                            ),
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // ============================================================
                                    // 2. GRAFICO DELL'ANDAMENTO PUNTEGGI (SCORE CHART)
                                    // ============================================================
                                    val validHistory = record.allPlayers.any {
                                        (it.scoreHistory ?: emptyList()).size > 1
                                    }
                                    if (validHistory) {
                                        // 🧠 TEORIA AREA TATTILE & OVERLAY GRAFICO:
                                        // Racchiudiamo titolo del grafico e mini-grafico in una Surface con combinedClickable.
                                        // Toccando il grafico si innesca onExpandMatch, aprendo il grafico a schermo intero!
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .combinedClickable(
                                                    onClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        onExpandMatch(viewModel.history.indexOf(record))
                                                    },
                                                    onLongClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        onExpandMatch(viewModel.history.indexOf(record))
                                                    }
                                                ),
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                            border = BorderStroke(
                                                width = 1.dp,
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                            )
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Insights,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                        Text(
                                                            text = stringResource(R.string.titolo_andamento_punteggi),
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    }

                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.OpenInFull,
                                                            contentDescription = stringResource(R.string.desc_espandi_grafico),
                                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            modifier = Modifier
                                                                .padding(4.dp)
                                                                .size(12.dp)
                                                        )
                                                    }
                                                }

                                                // 🧠 TEORIA ANDROID VIEW WRAPPER PER CATTURA BITMAP:
                                                // Per poter fotografare il grafico come immagine (Bitmap) da condividere,
                                                // avvolgiamo ScoreChart in una ComposeView salvandone il riferimento in chartViewByCard.
                                                AndroidView(
                                                    factory = { ctx ->
                                                        ComposeView(ctx).apply {
                                                            chartViewByCard = this
                                                            setContent {
                                                                ScoreChart(
                                                                    players = record.allPlayers,
                                                                    modifier = Modifier
                                                                        .height(100.dp)
                                                                        .fillMaxWidth()
                                                                        .padding(top = 4.dp)
                                                                )
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    update = { view ->
                                                        (view as ComposeView).setContent {
                                                            ScoreChart(
                                                                players = record.allPlayers,
                                                                modifier = Modifier
                                                                    .height(100.dp)
                                                                    .fillMaxWidth()
                                                                    .padding(top = 4.dp)
                                                            )
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    // ============================================================
                                    // 3. DATA/ORA PARTITA E PULSANTI AZIONE TONALI (CONDIVIDI ED ELIMINA)
                                    // ============================================================
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Schedule,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            AutoResizedText(
                                                text = stringResource(
                                                    R.string.label_data_ora_partita,
                                                    timeFormatter.format(Date(record.timestamp)),
                                                    if (record.timestamp > 0L) formatDate(record.timestamp) else ""
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    val playersData = record.allPlayers.map { Pair(it.name, it.score) }
                                                    val mappedCecchino = record.getHistoricalCecchino()?.let { Pair(it.first.name, it.second) }
                                                    val mappedInarrestabile = record.getHistoricalInarrestabile()?.let { Pair(it.first.name, it.second) }
                                                    val mappedGambero = record.getHistoricalGambero()?.let { Pair(it.first.name, it.second) }
                                                    val mappedFenice = record.getHistoricalFenice()?.let { Pair(it.first.name, it.second) }

                                                    val shareText = buildMatchShareText(
                                                        context = context,
                                                        title = record.title,
                                                        durationSeconds = record.durationSeconds,
                                                        timestamp = record.timestamp,
                                                        rankedPlayersData = playersData,
                                                        cecchinoData = mappedCecchino,
                                                        inarrestabileData = mappedInarrestabile,
                                                        gamberoData = mappedGambero,
                                                        feniceData = mappedFenice
                                                    )

                                                    coroutineScope.launch {
                                                        try {
                                                            val bitmap = chartViewByCard?.drawToBitmap()
                                                            if (bitmap != null) {
                                                                launchShareIntentWithImage(context, shareText, bitmap)
                                                            } else {
                                                                launchShareIntent(context, shareText)
                                                            }
                                                        } catch (e: Exception) {
                                                            launchShareIntent(context, shareText)
                                                        }
                                                    }
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                                                border = BorderStroke(
                                                    width = 1.dp,
                                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                                ),
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Share,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }

                                            Surface(
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    val removedIndex = viewModel.history.indexOf(record)
                                                    viewModel.deleteMatch(record)

                                                    coroutineScope.launch {
                                                        snackbarHostState.currentSnackbarData?.dismiss()
                                                        val result = snackbarHostState.showSnackbar(
                                                            message = context.getString(R.string.msg_partita_eliminata),
                                                            actionLabel = context.getString(R.string.btn_annulla_undo),
                                                            duration = SnackbarDuration.Short
                                                        )
                                                        if (result == SnackbarResult.ActionPerformed) {
                                                            viewModel.restoreMatch(removedIndex, record)
                                                        }
                                                    }
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f),
                                                border = BorderStroke(
                                                    width = 1.dp,
                                                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
                                                ),
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Delete,
                                                        contentDescription = stringResource(R.string.desc_elimina_icon),
                                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                                        modifier = Modifier.size(16.dp)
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
            }
        }
    }
}
