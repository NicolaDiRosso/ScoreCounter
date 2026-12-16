package com.n380.scorecounter.ui.settings

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Gradient
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.StayCurrentLandscape
import androidx.compose.material.icons.filled.StayCurrentPortrait
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Hexagon
import androidx.compose.material.icons.filled.Radar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.n380.scorecounter.R
import com.n380.scorecounter.ui.common.AnimatedSelectableChip
import com.n380.scorecounter.ui.common.AutoResizedText
import com.n380.scorecounter.ui.common.BackgroundStyle
import com.n380.scorecounter.viewmodel.MatchViewModel

/**
 * ====================================================================
 * SCHERMATA IMPOSTAZIONI E PREFERENZE (SettingsScreen)
 * ====================================================================
 * 🧠 GUIDA DIDATTICA E ARCHITETTURA JETPACK COMPOSE:
 * Questa schermata gestisce tutte le preferenze globali dell'applicazione.
 *
 * Pattern Architetturali Applicati:
 * 1. STATE HOISTING & VIEWMODEL BINDING: Le preferenze vengono lette e salvate
 *    direttamente nel [MatchViewModel] tramite DataStore in modo reattivo.
 * 2. LAYOUT GERARCHICO (Outer Card & Tables): Speculare a [com.n380.scorecounter.ui.creatematch.CreateMatchScreen],
 *    presenta un grande tavolo contenitivo esterno (`surfaceVariant`) e tabelle
 *    figlie separate (`surface`) per raggruppare le opzioni in modo ordinato.
 * 3. COMPONENTI MODULARI:
 *    - [SettingsSectionCard]: Tabella/card contenitrice di sezione.
 *    - [SettingsDropdownItem]: Voce con menu a tendina e icona di stato.
 *    - [SettingsClickableItem]: Voce cliccabile per l'apertura di dialog modali.
 *    - [SettingsSwitchItem]: Voce con interruttore (Switch on/off).
 * ====================================================================
 */
@Composable
fun SettingsScreen(
    viewModel: MatchViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToBackgroundSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    // Prevenzione del doppio click accidentale sul pulsante di chiusura
    var isClosing by remember { mutableStateOf(false) }

    // ====================================================================
    // 🧠 STATI LOCALI DI APERTURA (UI State Flags)
    // ====================================================================
    // Gestiscono la visibilità dei menu a tendina e dei dialoghi modali.
    var showThemeDropdown by remember { mutableStateOf(false) }
    var showLanguageDropdown by remember { mutableStateOf(false) }
    var showOrientationDropdown by remember { mutableStateOf(false) }
    var showScreenKeepOnDropdown by remember { mutableStateOf(false) }

    var showPositiveStepDialog by remember { mutableStateOf(false) }
    var showNegativeStepDialog by remember { mutableStateOf(false) }
    var showInitialScoreDialog by remember { mutableStateOf(false) }
    var showResetSettingsDialog by remember { mutableStateOf(false) }

    // ====================================================================
    // 🧠 RENDER DIALOGHI MODALI (Incremento / Decremento Prolungato / Reset)
    // ====================================================================
    if (showPositiveStepDialog) {
        PositiveStepDialog(
            initialValue = viewModel.longPressPositiveStep,
            onDismiss = { showPositiveStepDialog = false },
            onConfirm = { step -> viewModel.updateLongPressPositiveStep(step) }
        )
    }

    if (showNegativeStepDialog) {
        NegativeStepDialog(
            initialValue = viewModel.longPressNegativeStep,
            onDismiss = { showNegativeStepDialog = false },
            onConfirm = { step -> viewModel.updateLongPressNegativeStep(step) }
        )
    }

    if (showInitialScoreDialog) {
        InitialScoreDialog(
            initialValue = viewModel.initialScore,
            onDismiss = { showInitialScoreDialog = false },
            onConfirm = { score -> viewModel.updateInitialScore(score) }
        )
    }

    if (showResetSettingsDialog) {
        ResetSettingsDialog(
            onDismiss = { showResetSettingsDialog = false },
            onConfirm = {
                viewModel.resetDefaultSettings()
                val localeManager = context.getSystemService(Context.LOCALE_SERVICE) as? LocaleManager
                localeManager?.applicationLocales = LocaleList.getEmptyLocaleList()
            }
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .displayCutoutPadding(),
        containerColor = Color.Transparent,

        // ====================================================================
        // DOCK INFERIORE ANCORATO (Pulsante Chiudi)
        // ====================================================================
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.95f),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = if (isLandscape) 10.dp else 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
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
                            .widthIn(max = 700.dp)
                            .height(if (isLandscape) 52.dp else 64.dp),
                        shape = RoundedCornerShape(20.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.btn_chiudi_impostazioni),
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(24.dp)
                        )
                        AutoResizedText(
                            text = stringResource(R.string.btn_chiudi_impostazioni),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        // ====================================================================
        // STRUTTURA PRINCIPALE (Speculare a CreateMatchScreen)
        // ====================================================================
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. TITOLO PRINCIPALE FISSO IN CIMA
            Spacer(modifier = Modifier.height(16.dp))
            AutoResizedText(
                text = stringResource(R.string.titolo_impostazioni_esteso),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 700.dp)
                    .padding(bottom = 16.dp)
            )

            // 2. IL GRANDE TAVOLO CONTENITIVO (Outer Card)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 700.dp)
                    .weight(1f)
                    .padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(24.dp)
            ) {
                // 3. AREA SCORREVOLE INTERNA (Contiene le tabelle figlie di sezione)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    // ================================================================
                    // 📁 SEZIONE A: INTERFACCIA E ASPETTO
                    // ================================================================
                    SettingsSectionCard(
                        title = stringResource(R.string.sez_interfaccia_aspetto),
                        icon = Icons.Filled.Palette
                    ) {
                        // ------------------------------------------------------------
                        // A.1: TEMA APP (Gestisce Sistema / Scuro / Chiaro)
                        // ------------------------------------------------------------
                        val themeLabels = listOf(
                            stringResource(R.string.opt_tema_sistema) to Icons.Filled.BrightnessAuto,
                            stringResource(R.string.opt_tema_scuro) to Icons.Filled.DarkMode,
                            stringResource(R.string.opt_tema_chiaro) to Icons.Filled.LightMode
                        )
                        val safeThemeIndex = viewModel.appTheme.coerceIn(0, themeLabels.size - 1)

                        SettingsDropdownItem(
                            title = stringResource(R.string.opt_tema_app),
                            subtitle = stringResource(R.string.desc_tema_app),
                            currentSelectionText = themeLabels[safeThemeIndex].first,
                            currentSelectionIcon = themeLabels[safeThemeIndex].second,
                            showTextInCollapsed = false, // Mostra solo l'icona quando chiuso
                            isExpanded = showThemeDropdown,
                            onExpandRequest = { showThemeDropdown = true },
                            onDismissRequest = { showThemeDropdown = false }
                        ) {
                            themeLabels.forEachIndexed { index, (label, icon) ->
                                val isSelected = safeThemeIndex == index
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    text = {
                                        Text(
                                            text = label,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    trailingIcon = {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    },
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        showThemeDropdown = false
                                        viewModel.setAppThemePreference(index)
                                    }
                                )
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )

                        // ------------------------------------------------------------
                        // A.2: SFONDO APP (Navigazione verso la schermata dedicata Sfondo App)
                        // ------------------------------------------------------------
                        // 🧠 SPIEGAZIONE DIDATTICA:
                        // Usiamo la stessa identica pillola standard da 72.dp x 40.dp delle altre
                        // opzioni per garantire un allineamento verticale perfetto.
                        // Al suo interno mostriamo un mini-riquadro che riflette lo stile attivo:
                        // - ICONS: mostra al centro una piccola icona tematica in filigrana
                        // - SOLID: mostra il solo colore pulito del tema (chiaro/scuro/Material You)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    onNavigateToBackgroundSettings()
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AutoResizedText(
                                    text = stringResource(R.string.label_sfondo_app),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.desc_sfondo_app),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                    softWrap = true,
                                    maxLines = 3,
                                    lineHeight = 16.sp
                                )
                            }

                            // Pillola standardizzata (width = 72.dp, height = 40.dp) allineata alle altre voci
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier
                                    .size(width = 72.dp, height = 40.dp)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        onNavigateToBackgroundSettings()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    // Mini-riquadro con lo sfondo del tema e il simbolo rappresentativo centrato
                                    Box(
                                        modifier = Modifier
                                            .size(width = 36.dp, height = 26.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.background)
                                            .border(
                                                width = 1.dp,
                                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                                shape = RoundedCornerShape(8.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when (viewModel.backgroundStyle) {
                                            BackgroundStyle.ICONS -> {
                                                // 1. ICONS: Piccola icona tematica centrata che richiama la trama di sfondo
                                                Icon(
                                                    imageVector = Icons.Filled.SportsEsports,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f),
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                            BackgroundStyle.SOLID -> {
                                                // 2. SOLID: Riquadro pulito a tinta unita basato sul colore di sfondo del tema attivo
                                            }
                                            BackgroundStyle.GRADIENT -> {
                                                // 3. GRADIENT (Aurora): Bagliore sfumato radiale che richiama le sfumature cromatiche dell'aurora
                                                val primaryGlow = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(
                                                            brush = Brush.radialGradient(
                                                                colors = listOf(primaryGlow, Color.Transparent)
                                                            )
                                                        )
                                                )
                                            }
                                            BackgroundStyle.DOTS -> {
                                                // 4. DOTS (Taccuino): Griglia minimale 3x2 di puntini ben proporzionati
                                                val dotColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f)
                                                Canvas(modifier = Modifier.fillMaxSize()) {
                                                    val radiusPx = 1.4.dp.toPx()
                                                    val cols = 3
                                                    val rows = 2
                                                    val dx = size.width / (cols + 1)
                                                    val dy = size.height / (rows + 1)
                                                    for (r in 1..rows) {
                                                        for (c in 1..cols) {
                                                            drawCircle(
                                                                color = dotColor,
                                                                radius = radiusPx,
                                                                center = Offset(c * dx, r * dy)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            BackgroundStyle.GEOMETRIC -> {
                                                // 5. GEOMETRIC (Plancia): Reticolato minimale a rombi/diagonali incrociate
                                                val gridColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.25f)
                                                Canvas(modifier = Modifier.fillMaxSize()) {
                                                    val strokePx = 1.dp.toPx()
                                                    val w = size.width
                                                    val h = size.height

                                                    // Linee diagonali discendenti
                                                    drawLine(gridColor, Offset(0f, 0f), Offset(w, h), strokeWidth = strokePx)
                                                    drawLine(gridColor, Offset(0f, h * 0.5f), Offset(w * 0.5f, h), strokeWidth = strokePx)
                                                    drawLine(gridColor, Offset(w * 0.5f, 0f), Offset(w, h * 0.5f), strokeWidth = strokePx)

                                                    // Linee diagonali ascendenti
                                                    drawLine(gridColor, Offset(0f, h), Offset(w, 0f), strokeWidth = strokePx)
                                                    drawLine(gridColor, Offset(0f, h * 0.5f), Offset(w * 0.5f, 0f), strokeWidth = strokePx)
                                                    drawLine(gridColor, Offset(w * 0.5f, h), Offset(w, h * 0.5f), strokeWidth = strokePx)
                                                }
                                            }
                                            BackgroundStyle.WAVES -> {
                                                // 6. WAVES (Onde): Due piccole onde sinusoidali sovrapposte nella metà inferiore del riquadrino
                                                val waveColor1 = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
                                                val waveColor2 = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                                Canvas(modifier = Modifier.fillMaxSize()) {
                                                    val w = size.width
                                                    val h = size.height
                                                    val strokePx = 1.2.dp.toPx()

                                                    val path1 = Path().apply {
                                                        moveTo(0f, h * 0.55f)
                                                        cubicTo(w * 0.25f, h * 0.40f, w * 0.75f, h * 0.70f, w, h * 0.55f)
                                                    }
                                                    drawPath(path1, waveColor1, style = Stroke(width = strokePx))

                                                    val path2 = Path().apply {
                                                        moveTo(0f, h * 0.70f)
                                                        cubicTo(w * 0.30f, h * 0.85f, w * 0.70f, h * 0.55f, w, h * 0.70f)
                                                    }
                                                    drawPath(path2, waveColor2, style = Stroke(width = strokePx))
                                                }
                                            }
                                            BackgroundStyle.ANIMATED_ICONS -> {
                                                // 7. ANIMATED_ICONS: Mini icona animata
                                                Icon(
                                                    imageVector = Icons.Filled.Animation,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f),
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                            BackgroundStyle.ANIMATED_NUMBERS -> {
                                                // 8. ANIMATED_NUMBERS: Mini icona pin
                                                Icon(
                                                    imageVector = Icons.Filled.Pin,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f),
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                            BackgroundStyle.ANIMATED_PARTICLES -> {
                                                // 9. ANIMATED_PARTICLES (Lucciole): Mini icona particelle
                                                Icon(
                                                    imageVector = Icons.Filled.BlurOn,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f),
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                            BackgroundStyle.ANIMATED_WAVES -> {
                                                // 10. ANIMATED_WAVES (Onde vive): Mini icona onde
                                                Icon(
                                                    imageVector = Icons.Filled.Waves,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f),
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                            BackgroundStyle.ANIMATED_AURORA -> {
                                                // 11. ANIMATED_AURORA (Aurora viva): Mini icona gradiente
                                                Icon(
                                                    imageVector = Icons.Filled.Gradient,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f),
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                            BackgroundStyle.ANIMATED_STARS -> {
                                                // 12. ANIMATED_STARS (Stelle): Mini icona stelle
                                                Icon(
                                                    imageVector = Icons.Filled.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f),
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                            BackgroundStyle.HEXAGONS -> {
                                                Icon(
                                                    imageVector = Icons.Filled.Hexagon,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f),
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                            BackgroundStyle.CONCENTRIC_RINGS -> {
                                                Icon(
                                                    imageVector = Icons.Filled.Radar,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f),
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                            BackgroundStyle.PLUS_GRID -> {
                                                Icon(
                                                    imageVector = Icons.Filled.Palette,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f),
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                            BackgroundStyle.ANIMATED_HEXAGONS -> {
                                                Icon(
                                                    imageVector = Icons.Filled.Hexagon,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f),
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                            BackgroundStyle.ANIMATED_RINGS -> {
                                                Icon(
                                                    imageVector = Icons.Filled.Radar,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f),
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                            BackgroundStyle.ANIMATED_SHAPES -> {
                                                Icon(
                                                    imageVector = Icons.Filled.Category,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f),
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                    }

                                    // Freccia standard verso destra che indica l'apertura di una nuova pagina
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )

                        // ------------------------------------------------------------
                        // A.3: LINGUA APP (Gestisce le 7 lingue supportate + bandiere)
                        // ------------------------------------------------------------
                        val supportedLanguages = listOf(
                            Triple("it", "Italiano", "🇮🇹"),
                            Triple("en", "English", "🇬🇧"),
                            Triple("de", "Deutsch", "🇩🇪"),
                            Triple("es", "Español", "🇪🇸"),
                            Triple("fr", "Français", "🇫🇷"),
                            Triple("hi", "हिन्दी", "🇮🇳"),
                            Triple("ja", "日本語", "🇯🇵")
                        )

                        val currentSystemLang = configuration.locales[0]?.language ?: "it"
                        val effectiveLangCode = if (viewModel.appLanguage == "system") {
                            if (supportedLanguages.any { it.first == currentSystemLang }) currentSystemLang else "it"
                        } else {
                            viewModel.appLanguage
                        }

                        val currentLang = supportedLanguages.firstOrNull { it.first == effectiveLangCode }
                            ?: supportedLanguages[0]

                        SettingsDropdownItem(
                            title = stringResource(R.string.opt_lingua_app),
                            subtitle = stringResource(R.string.desc_lingua_app),
                            currentSelectionText = "${currentLang.second} ${currentLang.third}",
                            currentSelectionFlag = currentLang.third, // Mostra solo la bandiera emoji quando chiuso
                            showTextInCollapsed = false,
                            isExpanded = showLanguageDropdown,
                            onExpandRequest = { showLanguageDropdown = true },
                            onDismissRequest = { showLanguageDropdown = false }
                        ) {
                            supportedLanguages.forEach { (code, name, flag) ->
                                val isSelected = effectiveLangCode == code
                                DropdownMenuItem(
                                    leadingIcon = { Text(text = flag, fontSize = 18.sp) },
                                    text = {
                                        Text(
                                            text = name,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    trailingIcon = {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    },
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        showLanguageDropdown = false
                                        viewModel.setAppLanguagePreference(code)
                                        val localeManager = context.getSystemService(Context.LOCALE_SERVICE) as? LocaleManager
                                        localeManager?.applicationLocales = LocaleList.forLanguageTags(code)
                                    }
                                )
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )

                        // ------------------------------------------------------------
                        // A.4: BLOCCO ORIENTAMENTO (Auto, Orizzontale, Verticale)
                        // ------------------------------------------------------------
                        val orientationOptions = listOf(
                            stringResource(R.string.opt_orientamento_auto) to Icons.Filled.ScreenRotation,
                            stringResource(R.string.opt_orientamento_orizzontale) to Icons.Filled.StayCurrentLandscape,
                            stringResource(R.string.opt_orientamento_verticale) to Icons.Filled.StayCurrentPortrait
                        )
                        val safeOrientationIndex = viewModel.appOrientation.coerceIn(0, orientationOptions.size - 1)

                        SettingsDropdownItem(
                            title = stringResource(R.string.opt_orientamento_schermo),
                            subtitle = stringResource(R.string.desc_orientamento_schermo),
                            currentSelectionText = orientationOptions[safeOrientationIndex].first,
                            currentSelectionIcon = orientationOptions[safeOrientationIndex].second,
                            showTextInCollapsed = false, // Mostra solo l'icona quando chiuso
                            isExpanded = showOrientationDropdown,
                            onExpandRequest = { showOrientationDropdown = true },
                            onDismissRequest = { showOrientationDropdown = false }
                        ) {
                            orientationOptions.forEachIndexed { index, (label, icon) ->
                                val isSelected = safeOrientationIndex == index
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    text = {
                                        Text(
                                            text = label,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    trailingIcon = {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    },
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        showOrientationDropdown = false
                                        viewModel.setAppOrientationPreference(index)
                                    }
                                )
                            }
                        }
                    }

                    // ================================================================
                    // 📁 SEZIONE B: SCHERMO E COMPORTAMENTO
                    // ================================================================
                    SettingsSectionCard(
                        title = stringResource(R.string.sez_schermo_comportamento),
                        icon = Icons.Filled.WbSunny
                    ) {
                        // ------------------------------------------------------------
                        // B.1: SCHERMO SEMPRE ATTIVO (Solo in partita, Sempre, Disattivato)
                        // ------------------------------------------------------------
                        val screenKeepOnOptions = listOf(
                            stringResource(R.string.opt_schermo_solo_partita) to Icons.Filled.SportsEsports,
                            stringResource(R.string.opt_schermo_sempre) to Icons.Filled.Visibility,
                            stringResource(R.string.opt_schermo_disattivato) to Icons.Filled.Close
                        )
                        val safeKeepOnIndex = viewModel.keepScreenOnMode.coerceIn(0, screenKeepOnOptions.size - 1)

                        SettingsDropdownItem(
                            title = stringResource(R.string.opt_schermo_attivo),
                            subtitle = stringResource(R.string.desc_schermo_attivo),
                            currentSelectionText = screenKeepOnOptions[safeKeepOnIndex].first,
                            currentSelectionIcon = screenKeepOnOptions[safeKeepOnIndex].second,
                            showTextInCollapsed = false, // Mostra solo l'icona quando chiuso
                            isExpanded = showScreenKeepOnDropdown,
                            onExpandRequest = { showScreenKeepOnDropdown = true },
                            onDismissRequest = { showScreenKeepOnDropdown = false }
                        ) {
                            screenKeepOnOptions.forEachIndexed { index, (label, icon) ->
                                val isSelected = safeKeepOnIndex == index
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    text = {
                                        Text(
                                            text = label,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    trailingIcon = {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    },
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        showScreenKeepOnDropdown = false
                                        viewModel.setKeepScreenOnPreference(index)
                                    }
                                )
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )

                        // ------------------------------------------------------------
                        // B.2: CONFERMA AZIONI RAPIDE (Interruttore Switch On/Off)
                        // ------------------------------------------------------------
                        SettingsSwitchItem(
                            title = stringResource(R.string.opt_conferma_azioni),
                            subtitle = stringResource(R.string.desc_conferma_azioni),
                            isChecked = viewModel.confirmQuickActions,
                            onCheckedChange = { checked ->
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                viewModel.setConfirmQuickActionsPreference(checked)
                            }
                        )

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )

                        // ------------------------------------------------------------
                        // B.3: FEEDBACK APTICO GLOBALE (Interruttore Switch On/Off)
                        // ------------------------------------------------------------
                        SettingsSwitchItem(
                            title = stringResource(R.string.opt_feedback_aptico),
                            subtitle = stringResource(R.string.desc_feedback_aptico),
                            isChecked = viewModel.isHapticFeedbackEnabled,
                            onCheckedChange = { checked ->
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                viewModel.setHapticFeedbackPreference(checked)
                            }
                        )
                    }

                    // ================================================================
                    // 📁 SEZIONE C: PERSONALIZZAZIONE GIOCO
                    // ================================================================
                    SettingsSectionCard(
                        title = stringResource(R.string.sez_personalizzazione_gioco),
                        icon = Icons.Filled.SportsEsports
                    ) {
                        // ------------------------------------------------------------
                        // C.1: INCREMENTO PROLUNGATO (+) (Apre PositiveStepDialog)
                        // ------------------------------------------------------------
                        SettingsClickableItem(
                            title = stringResource(R.string.opt_incremento_lungo),
                            subtitle = stringResource(R.string.desc_incremento_lungo),
                            currentSelectionText = "+${viewModel.longPressPositiveStep}",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                showPositiveStepDialog = true
                            }
                        )

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )

                        // ------------------------------------------------------------
                        // C.2: DECREMENTO PROLUNGATO (-) (Apre NegativeStepDialog)
                        // ------------------------------------------------------------
                        SettingsClickableItem(
                            title = stringResource(R.string.opt_decremento_lungo),
                            subtitle = stringResource(R.string.desc_decremento_lungo),
                            currentSelectionText = "-${viewModel.longPressNegativeStep}",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                showNegativeStepDialog = true
                            }
                        )

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )

                        // ------------------------------------------------------------
                        // C.2b: PUNTEGGIO INIZIALE (Apre InitialScoreDialog)
                        // ------------------------------------------------------------
                        SettingsClickableItem(
                            title = stringResource(R.string.opt_punteggio_iniziale),
                            subtitle = stringResource(R.string.desc_punteggio_iniziale),
                            currentSelectionText = "${viewModel.initialScore}",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                showInitialScoreDialog = true
                            }
                        )

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )

                        // ------------------------------------------------------------
                        // C.3: ORDINAMENTO DINAMICO CLASSIFICA (Interruttore Switch On/Off)
                        // ------------------------------------------------------------
                        SettingsSwitchItem(
                            title = stringResource(R.string.opt_ordinamento_classifica),
                            subtitle = stringResource(R.string.desc_ordinamento_classifica),
                            isChecked = viewModel.dynamicLeaderboardSorting,
                            onCheckedChange = { checked ->
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                viewModel.setDynamicLeaderboardSortingPreference(checked)
                            }
                        )

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )

                        // ------------------------------------------------------------
                        // C.4: NASCONDI PREMI DI PARTITA (Interruttore Switch On/Off)
                        // ------------------------------------------------------------
                        SettingsSwitchItem(
                            title = stringResource(R.string.opt_nascondi_premi),
                            subtitle = stringResource(R.string.desc_nascondi_premi),
                            isChecked = viewModel.hideMatchAwards,
                            onCheckedChange = { checked ->
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                viewModel.setHideMatchAwardsPreference(checked)
                            }
                        )

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )

                        // ------------------------------------------------------------
                        // C.4b: ANIMAZIONE CORIANDOLI CELEBRATIVI (Interruttore Switch On/Off)
                        // ------------------------------------------------------------
                        SettingsSwitchItem(
                            title = stringResource(R.string.opt_coriandoli_vittoria),
                            subtitle = stringResource(R.string.desc_coriandoli_vittoria),
                            isChecked = viewModel.showMatchConfetti,
                            onCheckedChange = { checked ->
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                viewModel.setShowMatchConfettiPreference(checked)
                            }
                        )

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )

                        // ------------------------------------------------------------
                        // C.5: PUNTEGGI NEGATIVI (Interruttore Switch On/Off)
                        // ------------------------------------------------------------
                        SettingsSwitchItem(
                            title = stringResource(R.string.titolo_punteggi_negativi),
                            subtitle = stringResource(R.string.desc_punteggi_negativi),
                            isChecked = viewModel.allowNegativeScores,
                            onCheckedChange = { checked ->
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                viewModel.setAllowNegativeScoresPreference(checked)
                            }
                        )
                    }

                    // ================================================================
                    // 📁 SCHEDA RIPRISTINO IMPOSTAZIONI PREDEFINITE
                    // ================================================================
                    // 🧠 SPIEGAZIONE DIDATTICA:
                    // Adotta la stessa struttura a card (`surface` + angoli da 20.dp +
                    // badge icona arrotondato) delle tabelle superiori, così da integrarsi
                    // armoniosamente nel layout senza apparire come un pulsante isolato.
                    ResetSettingsCard(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            showResetSettingsDialog = true
                        }
                    )

                    // Testo di copyright posizionato in fondo alla schermata, fuori dalle card delle sezioni
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.testo_copyright),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/**
 * ====================================================================
 * COMPONENTE SCHEDA RIPRISTINO IMPOSTAZIONI (ResetSettingsCard)
 * ====================================================================
 * 🧠 SPIEGAZIONE DIDATTICA:
 * Card dedicata che rispecchia lo stile delle schede di impostazione
 * (sfondo `surface`, angoli da `20.dp`, icona badge a sinistra e pillola
 * d'azione a destra) con titolo conciso e sottotitolo esplicativo.
 */
@Composable
private fun ResetSettingsCard(
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.error.copy(alpha = 0.28f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // Titolo breve (così mantiene la stessa dimensione delle altre voci) e sottotitolo esplicativo
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AutoResizedText(
                    text = stringResource(R.string.btn_ripristina_impostazioni),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
                Text(
                    text = stringResource(R.string.desc_ripristina_impostazioni),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    softWrap = true,
                    maxLines = 3,
                    lineHeight = 16.sp
                )
            }

            // Pillola standardizzata (width = 72.dp, height = 40.dp) allineata alle altre voci
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.3f)
                ),
                modifier = Modifier.size(width = 72.dp, height = 40.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * ====================================================================
 * DIALOG DI PERSONALIZZAZIONE INCREMENTO (+)
 * ====================================================================
 */
@Composable
private fun PositiveStepDialog(
    initialValue: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var textInput by remember { mutableStateOf(initialValue.toString()) }
    val quickPresets = listOf(1, 2, 5, 10, 15, 20, 50, 100)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            AutoResizedText(
                text = stringResource(R.string.opt_incremento_lungo),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = stringResource(R.string.desc_dialog_passo),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val rows = quickPresets.chunked(4)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { preset ->
                                val isSelected = textInput.toIntOrNull() == preset
                                AnimatedSelectableChip(
                                    text = "+$preset",
                                    isSelected = isSelected,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        textInput = preset.toString()
                                    },
                                    height = 42.dp,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                OutlinedTextField(
                    value = textInput,
                    onValueChange = { if (it.all { char -> char.isDigit() }) textInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.hint_valore_personalizzato)) },
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(20.dp),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        onDismiss()
                    }
                ) {
                    Text(stringResource(R.string.btn_annulla))
                }

                Button(
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(20.dp),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        val value = textInput.toIntOrNull() ?: initialValue
                        if (value > 0) {
                            onConfirm(value)
                        }
                        onDismiss()
                    }
                ) {
                    Text(stringResource(R.string.btn_applica))
                }
            }
        },
        dismissButton = null,
        shape = RoundedCornerShape(24.dp)
    )
}

/**
 * ====================================================================
 * DIALOG DI PERSONALIZZAZIONE DECREMENTO (-)
 * ====================================================================
 */
@Composable
private fun NegativeStepDialog(
    initialValue: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var textInput by remember { mutableStateOf(initialValue.toString()) }
    val quickPresets = listOf(1, 2, 3, 5, 10, 15, 20, 50)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            AutoResizedText(
                text = stringResource(R.string.opt_decremento_lungo),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = stringResource(R.string.desc_dialog_passo),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val rows = quickPresets.chunked(4)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { preset ->
                                val isSelected = textInput.toIntOrNull() == preset
                                AnimatedSelectableChip(
                                    text = "-$preset",
                                    isSelected = isSelected,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        textInput = preset.toString()
                                    },
                                    height = 42.dp,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                OutlinedTextField(
                    value = textInput,
                    onValueChange = { if (it.all { char -> char.isDigit() }) textInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.hint_valore_personalizzato)) },
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(20.dp),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        onDismiss()
                    }
                ) {
                    Text(stringResource(R.string.btn_annulla))
                }

                Button(
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(20.dp),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        val value = textInput.toIntOrNull() ?: initialValue
                        if (value > 0) {
                            onConfirm(value)
                        }
                        onDismiss()
                    }
                ) {
                    Text(stringResource(R.string.btn_applica))
                }
            }
        },
        dismissButton = null,
        shape = RoundedCornerShape(24.dp)
    )
}

/**
 * ====================================================================
 * DIALOG DI PERSONALIZZAZIONE PUNTEGGIO INIZIALE
 * ====================================================================
 * 🧠 SPIEGAZIONE DIDATTICA:
 * Ricicla la stessa struttura Material 3 di PositiveStepDialog e NegativeStepDialog:
 * - Titolo "Punteggio iniziale" e sottotitolo descrittivo.
 * - Griglia 4×2 di AnimatedSelectableChip con i valori rapidi puliti (0, 10, 20, 25, 40, 50, 100, 300).
 * - Campo di testo numerico OutlinedTextField per l'inserimento di un valore personalizzato.
 * - Validazione: Accetta qualsiasi numero intero >= 0 (incluso lo 0).
 */
@Composable
private fun InitialScoreDialog(
    initialValue: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var textInput by remember { mutableStateOf(initialValue.toString()) }
    val quickPresets = listOf(0, 10, 20, 25, 40, 50, 100, 300)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            AutoResizedText(
                text = stringResource(R.string.opt_punteggio_iniziale),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = stringResource(R.string.desc_dialog_passo),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val rows = quickPresets.chunked(4)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { preset ->
                                val isSelected = textInput.toIntOrNull() == preset
                                AnimatedSelectableChip(
                                    text = "$preset",
                                    isSelected = isSelected,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        textInput = preset.toString()
                                    },
                                    height = 42.dp,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                OutlinedTextField(
                    value = textInput,
                    onValueChange = { if (it.all { char -> char.isDigit() }) textInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.hint_valore_personalizzato)) },
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(20.dp),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        onDismiss()
                    }
                ) {
                    Text(stringResource(R.string.btn_annulla))
                }

                Button(
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(20.dp),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        val value = textInput.toIntOrNull() ?: initialValue
                        if (value >= 0) {
                            onConfirm(value)
                        }
                        onDismiss()
                    }
                ) {
                    Text(stringResource(R.string.btn_applica))
                }
            }
        },
        dismissButton = null,
        shape = RoundedCornerShape(24.dp)
    )
}

/**
 * ====================================================================
 * DIALOG DI CONFERMA RIPRISTINO IMPOSTAZIONI PREDEFINITE
 * ====================================================================
 * 🧠 SPIEGAZIONE DIDATTICA:
 * AlertDialog Material 3 Expressive con badge icona circolare superiore,
 * corpo del messaggio giustificato (`TextAlign.Justify`) e pulsanti dotati
 * di [AutoResizedText] per impedire qualsiasi troncamento su schermi stretti.
 */
@Composable
private fun ResetSettingsDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        },
        title = {
            AutoResizedText(
                text = stringResource(R.string.titolo_dialog_ripristino),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Text(
                text = stringResource(R.string.desc_dialog_ripristino),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Justify,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        onDismiss()
                    }
                ) {
                    AutoResizedText(
                        text = stringResource(R.string.btn_annulla),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Button(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onConfirm()
                        onDismiss()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(18.dp)
                    )
                    AutoResizedText(
                        text = stringResource(R.string.btn_ripristina),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        dismissButton = null,
        shape = RoundedCornerShape(24.dp)
    )
}

/**
 * ====================================================================
 * COMPONENTE SCHEDA SEZIONE IMPOSTAZIONI (Tabella Figlia)
 * ====================================================================
 */
@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                AutoResizedText(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            content()
        }
    }
}

/**
 * ====================================================================
 * COMPONENTE VOCE IMPOSTAZIONI CLICCABILE (Per Apertura Dialog Modali)
 * ====================================================================
 * 🧠 DIDATTICA KOTLIN / COMPOSE:
 * Utilizza [AutoResizedText] per il titolo (resilient scale) e [Text] multiriga
 * con softWrap abilitato per il sottotitolo, garantendo assenza di troncamenti.
 */
@Composable
private fun SettingsClickableItem(
    title: String,
    subtitle: String,
    currentSelectionText: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Colonna testi: Titolo sopra, Sottotitolo multiriga sotto con spaziatura di 4.dp
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AutoResizedText(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                softWrap = true,
                maxLines = 3,
                lineHeight = 16.sp
            )
        }

        // Pillola interattiva con dimensione standardizzata (width = 72.dp, height = 40.dp)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
            ),
            modifier = Modifier
                .size(width = 72.dp, height = 40.dp)
                .clickable { onClick() }
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = currentSelectionText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

/**
 * ====================================================================
 * COMPONENTE VOCE IMPOSTAZIONI CON TENDINA A DISCESA (Dropdown)
 * ====================================================================
 * 🧠 DIDATTICA KOTLIN / COMPOSE:
 * Mostra solo l'icona o la bandiera quando chiuso (`showTextInCollapsed = false`),
 * espandendo il menu a tendina al click.
 */
@Composable
private fun SettingsDropdownItem(
    title: String,
    subtitle: String,
    currentSelectionText: String,
    currentSelectionIcon: ImageVector? = null,
    currentSelectionFlag: String? = null,
    showTextInCollapsed: Boolean = true,
    isExpanded: Boolean,
    onExpandRequest: () -> Unit,
    onDismissRequest: () -> Unit,
    dropdownContent: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onExpandRequest() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Colonna testi: Titolo sopra, Sottotitolo multiriga sotto con spaziatura di 4.dp
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AutoResizedText(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                softWrap = true,
                maxLines = 3,
                lineHeight = 16.sp
            )
        }

        Box {
            // Pillola con dimensione standardizzata (width = 72.dp, height = 40.dp)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                ),
                modifier = Modifier
                    .size(width = 72.dp, height = 40.dp)
                    .clickable { onExpandRequest() }
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (currentSelectionFlag != null) {
                        Text(
                            text = currentSelectionFlag,
                            fontSize = 16.sp
                        )
                    } else if (currentSelectionIcon != null) {
                        Icon(
                            imageVector = currentSelectionIcon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (showTextInCollapsed) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = currentSelectionText,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = isExpanded,
                onDismissRequest = onDismissRequest,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                        shape = RoundedCornerShape(16.dp)
                    ),
                shape = RoundedCornerShape(16.dp)
            ) {
                dropdownContent()
            }
        }
    }
}

/**
 * ====================================================================
 * COMPONENTE VOCE IMPOSTAZIONI CON INTERRUTTORE (Switch)
 * ====================================================================
 */
@Composable
private fun SettingsSwitchItem(
    title: String,
    subtitle: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!isChecked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Colonna testi: Titolo sopra, Sottotitolo multiriga sotto con spaziatura di 4.dp
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AutoResizedText(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                softWrap = true,
                maxLines = 3,
                lineHeight = 16.sp
            )
        }

        Switch(
            checked = isChecked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.primary,
                checkedTrackColor = MaterialTheme.colorScheme.primaryContainer,
                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )
        )
    }
}