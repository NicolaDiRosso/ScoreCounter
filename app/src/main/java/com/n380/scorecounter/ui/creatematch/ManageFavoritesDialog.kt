    package com.n380.scorecounter.ui.creatematch

    import android.content.res.Configuration
    import androidx.compose.animation.AnimatedVisibility
    import androidx.compose.animation.core.Spring
    import androidx.compose.animation.core.spring
    import androidx.compose.animation.core.tween
    import androidx.compose.animation.expandVertically
    import androidx.compose.animation.fadeIn
    import androidx.compose.animation.fadeOut
    import androidx.compose.animation.shrinkVertically
    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.background
    import androidx.compose.foundation.border
    import androidx.compose.foundation.clickable
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.lazy.LazyColumn
    import androidx.compose.foundation.lazy.itemsIndexed
    import androidx.compose.foundation.lazy.rememberLazyListState
    import androidx.compose.foundation.shape.CircleShape
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.foundation.text.KeyboardActions
    import androidx.compose.foundation.text.KeyboardOptions
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.filled.*
    import androidx.compose.material3.*
    import androidx.compose.runtime.*
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.draw.clip
    import androidx.compose.ui.focus.FocusRequester
    import androidx.compose.ui.focus.focusRequester
    import androidx.compose.ui.graphics.Brush
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.graphics.compositeOver
    import androidx.compose.ui.graphics.toArgb
    import androidx.compose.ui.hapticfeedback.HapticFeedbackType
    import androidx.compose.ui.platform.LocalConfiguration
    import androidx.compose.ui.platform.LocalFocusManager
    import androidx.compose.ui.platform.LocalHapticFeedback
    import androidx.compose.ui.res.stringResource
    import androidx.compose.ui.text.TextRange
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.text.input.ImeAction
    import androidx.compose.ui.text.input.TextFieldValue
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.window.Dialog
    import androidx.compose.ui.window.DialogProperties
    import androidx.compose.ui.zIndex
    import com.n380.scorecounter.R
    import com.n380.scorecounter.model.FavoritePlayer
    import com.n380.scorecounter.ui.common.AppSnackbarHost
    import com.n380.scorecounter.ui.common.AutoResizedText
    import com.n380.scorecounter.ui.common.playerPalette
    import com.n380.scorecounter.viewmodel.MatchViewModel
    import kotlinx.coroutines.delay
    import kotlinx.coroutines.launch

    /**
     * ====================================================================
     * DIALOG: GESTIONE GIOCATORI RAPIDI (PREFERITI) - SMARTPHONE & TABLET
     * ====================================================================
     * Estratto da CreateMatchScreen.kt per mantenere il codice modulare e snello.
     * Uniforma l'intestazione con il badge icona tonale Material 3 Expressive,
     * gestisce sia Smartphone che Tablet (limiti di larghezza massima su schermi grandi)
     * e preserva integralmente l'estetica delle card dei giocatori preferiti.
     */
    @Composable
    fun ManageFavoritesDialog(
        viewModel: MatchViewModel,
        onEditFavorite: (FavoritePlayer) -> Unit,
        onDismiss: () -> Unit
    ) {
        var newFavName by remember { mutableStateOf("") }
        val haptic = LocalHapticFeedback.current
        val focusManager = LocalFocusManager.current
        val coroutineScope = rememberCoroutineScope()

        // Gestore di notifiche locale al Dialog (Z-Index superiore rispetto allo Scaffold)
        val dialogSnackbarHostState = remember { SnackbarHostState() }

        val configuration = LocalConfiguration.current
        val isDialogLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val isTablet = configuration.screenWidthDp >= 600

        Dialog(
            onDismissRequest = onDismiss,
            // Disabilita il padding laterale nativo di Android per dimensionare il popup su misura
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    // Su tablet limitiamo la larghezza massima per evitare dialoghi dispersivi
                    .widthIn(max = if (isDialogLandscape) 860.dp else 560.dp)
                    .fillMaxWidth(if (isTablet) 0.85f else 0.94f)
                    .fillMaxHeight(if (isDialogLandscape) 0.88f else 0.84f),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.background,
                shadowElevation = 12.dp,
                tonalElevation = 2.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (isDialogLandscape) {
                        // ====================================================================
                        // 🧠 LAYOUT ORIZZONTALE: 2-Column Split Dialog per Landscape
                        // ====================================================================
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // COLONNA SINISTRA: Intestazione, Input nuovo preferito e Tasto Chiudi
                            Column(
                                modifier = Modifier
                                    .weight(0.45f)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Intestazione con badge icona tonale
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            modifier = Modifier.size(38.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.ManageAccounts,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                        AutoResizedText(
                                            text = stringResource(R.string.desc_gestisci_rapidi_icon),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    // Modulo inserimento nuovo giocatore rapido
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Min),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = newFavName,
                                            onValueChange = { newFavName = com.n380.scorecounter.model.InputLimits.clamp(it, com.n380.scorecounter.model.InputLimits.MAX_PLAYER_NAME_LENGTH) },
                                            modifier = Modifier.weight(1f),
                                            label = {
                                                AutoResizedText(
                                                    text = stringResource(R.string.hint_nuovo_nome),
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Filled.Person,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                                        )

                                        val isAddFavEnabled = newFavName.trim().isNotEmpty() && viewModel.favoriteNames.none {
                                            it.equals(newFavName.trim(), ignoreCase = true)
                                        }

                                        Button(
                                            onClick = {
                                                if (isAddFavEnabled) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                                    viewModel.addFavorite(newFavName.trim())
                                                    newFavName = ""
                                                }
                                            },
                                            modifier = Modifier
                                            .fillMaxHeight()
                                            .padding(top = 8.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp), // <-- Riduce i 24.dp di default di Material 3
                                            shape = RoundedCornerShape(20.dp),


                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isAddFavEnabled) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                                                contentColor = if (isAddFavEnabled) MaterialTheme.colorScheme.onPrimary
                                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                            )
                                        ) {
                                            Text(
                                                text = stringResource(R.string.btn_aggiungi),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                // Pulsante Chiudi ancorato in basso a sinistra
                                Button(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        onDismiss()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.desc_chiudi_icon),
                                        modifier = Modifier
                                            .padding(end = 6.dp)
                                            .size(20.dp)
                                    )
                                    AutoResizedText(
                                        text = stringResource(R.string.btn_chiudi_gestione),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // COLONNA DESTRA: Lista giocatori preferiti a tutta altezza
                            FavoritesListContainer(
                                viewModel = viewModel,
                                isCompact = true,
                                onEditFavorite = onEditFavorite,
                                dialogSnackbarHostState = dialogSnackbarHostState,
                                modifier = Modifier
                                    .weight(0.55f)
                                    .fillMaxHeight()
                            )
                        }
                    } else {
                        // ====================================================================
                        // 🧠 LAYOUT VERTICALE (Portrait Smartphone & Tablet)
                        // ====================================================================
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Intestazione con badge icona tonale
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.size(40.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.ManageAccounts,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }

                                AutoResizedText(
                                    text = stringResource(R.string.desc_gestisci_rapidi_icon),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // Campo inserimento nuovo preferito
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = newFavName,
                                    onValueChange = { newFavName = com.n380.scorecounter.model.InputLimits.clamp(it, com.n380.scorecounter.model.InputLimits.MAX_PLAYER_NAME_LENGTH) },
                                    modifier = Modifier.weight(1f),
                                    label = { AutoResizedText(stringResource(R.string.hint_nuovo_nome)) },
                                    shape = RoundedCornerShape(12.dp),
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Person,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                                )

                                val isAddFavEnabled = newFavName.trim().isNotEmpty() && viewModel.favoriteNames.none {
                                    it.equals(newFavName.trim(), ignoreCase = true)
                                }

                                Button(
                                    onClick = {
                                        if (isAddFavEnabled) {
                                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                            viewModel.addFavorite(newFavName.trim())
                                            newFavName = ""
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .padding(top = 8.dp),
                                    shape = RoundedCornerShape(20.dp),
                                    border = if (isAddFavEnabled) null else BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                                    ),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isAddFavEnabled) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                                        contentColor = if (isAddFavEnabled) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                    )
                                ) {
                                    Text(
                                        text = stringResource(R.string.btn_aggiungi),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Contenitore lista preferiti
                            FavoritesListContainer(
                                viewModel = viewModel,
                                isCompact = false,
                                onEditFavorite = onEditFavorite,
                                dialogSnackbarHostState = dialogSnackbarHostState,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )

                            // Pulsante chiusura in basso
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.desc_chiudi_icon),
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .size(22.dp)
                                )
                                Text(
                                    text = stringResource(R.string.btn_chiudi_gestione),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Host notifiche ancorato sul fondo del Dialog
                    AppSnackbarHost(
                        hostState = dialogSnackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp)
                    )
                }
            }
        }
    }

    /**
     * Contenitore interno della lista dei giocatori preferiti con Empty State,
     * card invariate e animazione fluida Material 3 Expressive al riordino/rimozione.
     */
    @Composable
    private fun FavoritesListContainer(
        viewModel: MatchViewModel,
        isCompact: Boolean,
        onEditFavorite: (FavoritePlayer) -> Unit,
        dialogSnackbarHostState: SnackbarHostState,
        modifier: Modifier = Modifier
    ) {
        val haptic = LocalHapticFeedback.current
        val coroutineScope = rememberCoroutineScope()
        val listState = rememberLazyListState()

        // Traccia l'ultimo preferito spostato per dargli priorità visiva (zIndex) durante lo scambio
        var lastMovedFavName by remember { mutableStateOf<String?>(null) }

        Card(
            modifier = modifier,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        ) {
            if (viewModel.favoritePlayers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PersonAdd,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = stringResource(R.string.msg_nessun_giocatore_rapido),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (isCompact) 10.dp else 12.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp)
                ) {
                    // 🧠 CONCETTO DIDATTICO (key + Modifier.animateItem + Anchor Lock):
                    // Passando una `key` univoca basata sul nome del preferito, Compose associa
                    // ogni nodo UI all'entità specifica anziché all'indice posizionale. Quando
                    // l'utente preme Su/Giù, `animateItem` interpola fluidamente lo scambio
                    // tramite fisica `spring`, mentre `scrollToItem(anchorIndex, anchorOffset)`
                    // impedisce alla LazyColumn di seguire la vecchia prima card fuori schermo.
                    itemsIndexed(
                        items = viewModel.favoritePlayers,
                        key = { _, favPlayer -> favPlayer.name }
                    ) { index, favPlayer ->
                        val msgFavRimosso = stringResource(R.string.msg_rapido_rimosso, favPlayer.name)
                        val btnAnnullaFav = stringResource(R.string.btn_annulla_undo)
                        val playerColor = favPlayer.color?.let { Color(it) }
                        val isPriorityMover = lastMovedFavName == favPlayer.name

                        // 🧠 FIX GRAFICO COMPOSITEOVER (Niente rettangoli scuri interni):
                        // Fondiamo matematicamente la tinta colorata al 24% sopra la superficie opaca
                        // della card ed azzeriamo l'ombra, evitando artefatti visivi in trasparenza.
                        val cardContainerColor = if (playerColor != null) {
                            playerColor.copy(alpha = 0.24f).compositeOver(MaterialTheme.colorScheme.surface)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }

                        val cardCorner = if (isCompact) 14.dp else 16.dp

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                // La card appena spostata mantiene zIndex superiore così scivola sopra l'altra
                                .zIndex(if (isPriorityMover) 1f else 0f)
                                .animateItem(
                                    fadeInSpec = tween(durationMillis = 220),
                                    fadeOutSpec = tween(durationMillis = 180),
                                    placementSpec = spring(
                                        dampingRatio = 0.82f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ),
                            colors = CardDefaults.cardColors(containerColor = cardContainerColor),
                            shape = RoundedCornerShape(cardCorner),
                            elevation = CardDefaults.cardElevation(
                                defaultElevation = if (playerColor != null) 0.dp else 2.dp
                            ),
                            border = if (playerColor != null) {
                                BorderStroke(1.dp, playerColor.copy(alpha = 0.50f))
                            } else {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.30f))
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Barra verticale colorata a sinistra (coerente con PlayerAtTableCard)
                                if (playerColor != null) {
                                    Box(
                                        modifier = Modifier
                                            .width(8.dp)
                                            .fillMaxHeight()
                                            .clip(
                                                RoundedCornerShape(
                                                    topStart = cardCorner,
                                                    bottomStart = cardCorner
                                                )
                                            )
                                            .background(playerColor)
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(
                                            horizontal = if (isCompact) 12.dp else 14.dp,
                                            vertical = if (isCompact) 6.dp else 8.dp
                                        ),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Tasti ordinamento Su/Giù squadrati
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Surface(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                val anchorIndex = listState.firstVisibleItemIndex
                                                val anchorOffset = listState.firstVisibleItemScrollOffset
                                                val targetIndex = index - 1
                                                lastMovedFavName = favPlayer.name
                                                viewModel.moveFavorite(index, targetIndex)
                                                if (index == anchorIndex || targetIndex == anchorIndex) {
                                                    coroutineScope.launch {
                                                        listState.scrollToItem(anchorIndex, anchorOffset)
                                                    }
                                                }
                                            },
                                            enabled = index > 0,
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                                            border = BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                            ),
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.KeyboardArrowUp,
                                                    contentDescription = "Sposta su",
                                                    tint = if (index > 0) MaterialTheme.colorScheme.onSurface
                                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }

                                        Surface(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                val anchorIndex = listState.firstVisibleItemIndex
                                                val anchorOffset = listState.firstVisibleItemScrollOffset
                                                val targetIndex = index + 1
                                                lastMovedFavName = favPlayer.name
                                                viewModel.moveFavorite(index, targetIndex)
                                                if (index == anchorIndex || targetIndex == anchorIndex) {
                                                    coroutineScope.launch {
                                                        listState.scrollToItem(anchorIndex, anchorOffset)
                                                    }
                                                }
                                            },
                                            enabled = index < viewModel.favoritePlayers.size - 1,
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                                            border = BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                            ),
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                                    contentDescription = "Sposta giù",
                                                    tint = if (index < viewModel.favoritePlayers.size - 1)
                                                        MaterialTheme.colorScheme.onSurface
                                                    else
                                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }

                                    // Nome del giocatore preferito
                                    Text(
                                        text = favPlayer.name,
                                        style = if (isCompact) MaterialTheme.typography.bodyMedium
                                        else MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(start = 12.dp)
                                    )

                                    // Tasto Modifica
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
                                            .border(
                                                width = 1.dp,
                                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                                onEditFavorite(favPlayer)
                                            }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = stringResource(R.string.desc_modifica_icon),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(6.dp))

                                    // Tasto Elimina
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
                                            .border(
                                                width = 1.dp,
                                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                                val removedIndex = index
                                                val removedFav = favPlayer
                                                viewModel.removeFavorite(favPlayer)
                                                coroutineScope.launch {
                                                    dialogSnackbarHostState.currentSnackbarData?.dismiss()
                                                    val result = dialogSnackbarHostState.showSnackbar(
                                                        message = msgFavRimosso,
                                                        actionLabel = btnAnnullaFav,
                                                        duration = SnackbarDuration.Short
                                                    )
                                                    if (result == SnackbarResult.ActionPerformed) {
                                                        val anchorIndex = listState.firstVisibleItemIndex
                                                        val anchorOffset = listState.firstVisibleItemScrollOffset
                                                        viewModel.restoreFavorite(removedIndex, removedFav)
                                                        if (removedIndex == anchorIndex) {
                                                            listState.scrollToItem(anchorIndex, anchorOffset)
                                                        }
                                                    }
                                                }
                                            }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = stringResource(R.string.desc_elimina_icon),
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(22.dp)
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

    /**
     * ====================================================================
     * COMPONENTE RIUTILIZZABILE: DIALOG UNIFICATO MODIFICA GIOCATORE / PREFERITO
     * ====================================================================
     * 🧠 SPIEGAZIONE DIDATTICA (Principio DRY - Don't Repeat Yourself):
     * Incapsula l'intera finestra di dialogo con griglia simmetrica 2x7,
     * selettore sfumatura HSL a contrasto protetto e campo testo di rinomina.
     */
    @Composable
    fun EditPlayerDialog(
        dialogTitle: String,
        colorSectionLabel: String,
        initialName: String,
        initialColor: Int?,
        savedCustomColor: Int,
        allowNoColor: Boolean,
        isNameDuplicate: (String) -> Boolean = { false },
        onDismiss: () -> Unit,
        onSave: (newName: String, newColor: Int?, isCustomColorFromSliderPicked: Boolean) -> Unit
    ) {
        val haptic = LocalHapticFeedback.current
        val focusManager = LocalFocusManager.current

        var editedName by remember {
            mutableStateOf(
                TextFieldValue(
                    text = initialName,
                    selection = TextRange(initialName.length)
                )
            )
        }
        var editedColor by remember { mutableStateOf<Int?>(initialColor) }

        // Stato slider HSL personalizzato (Hue 0°..360°)
        var showCustomHueSlider by remember { mutableStateOf(false) }
        var customHue by remember { mutableFloatStateOf(180f) }

        // Diventa TRUE solo se l'utente seleziona una sfumatura tramite la barra HSL (14ª casella)
        var isCustomColorFromSliderPicked by remember { mutableStateOf(false) }

        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            if (allowNoColor) {
                delay(100)
                focusRequester.requestFocus()
            }
        }

        val trimmedName = editedName.text.trim()
        val canSave = trimmedName.isNotEmpty() && !isNameDuplicate(trimmedName)

        AlertDialog(
            onDismissRequest = onDismiss,
            title = {
                AutoResizedText(
                    text = dialogTitle,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AutoResizedText(
                        text = colorSectionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    // GRIGLIA SIMMETRICA A 14 CASELLE (2 RIGHE X 7 COLONNE)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // RIGA 1 (7 CASELLE): I primi 7 colori predefiniti della palette
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            playerPalette.take(7).forEach { color ->
                                val colorInt = color.toArgb()
                                val isSelected = (colorInt == editedColor)

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(color)
                                        .border(
                                            width = if (isSelected) 3.dp else 0.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            editedColor = colorInt
                                            isCustomColorFromSliderPicked = false
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // RIGA 2 (7 CASELLE): 5 colori predefiniti + 13ª casella adattiva + 14ª casella selettore HSL
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            playerPalette.drop(7).forEach { color ->
                                val colorInt = color.toArgb()
                                val isSelected = (colorInt == editedColor)

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(color)
                                        .border(
                                            width = if (isSelected) 3.dp else 0.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            editedColor = colorInt
                                            isCustomColorFromSliderPicked = false
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            // 13ª casella adattiva
                            if (allowNoColor) {
                                val isNoColorSelected = (editedColor == null)

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (isNoColorSelected)
                                                MaterialTheme.colorScheme.primaryContainer
                                            else
                                                MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .border(
                                            width = if (isNoColorSelected) 3.dp else 1.dp,
                                            color = if (isNoColorSelected)
                                                MaterialTheme.colorScheme.primary
                                            else
                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            editedColor = null
                                            isCustomColorFromSliderPicked = false
                                            showCustomHueSlider = false
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Block,
                                        contentDescription = stringResource(R.string.label_nessun_colore),
                                        tint = if (isNoColorSelected)
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        else
                                            MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else {
                                val savedCustomColorObj = Color(savedCustomColor)
                                val isCustomSelected = (savedCustomColor == editedColor)

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(savedCustomColorObj)
                                        .border(
                                            width = if (isCustomSelected) 3.dp else 1.dp,
                                            color = if (isCustomSelected) MaterialTheme.colorScheme.onSurface
                                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            editedColor = savedCustomColor
                                            isCustomColorFromSliderPicked = false
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isCustomSelected) Icons.Filled.Check else Icons.Filled.Tune,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            // 14ª casella: Ruota cromatica circolare (Sweep Gradient)
                            val sweepRainbowGradient = remember {
                                Brush.sweepGradient(
                                    colors = listOf(
                                        Color(0xFFE53935),
                                        Color(0xFFFB8C00),
                                        Color(0xFFFFEB3B),
                                        Color(0xFF43A047),
                                        Color(0xFF00ACC1),
                                        Color(0xFF1E88E5),
                                        Color(0xFF8349EF),
                                        Color(0xFFD81B60),
                                        Color(0xFFE53935)
                                    )
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(sweepRainbowGradient)
                                    .border(
                                        width = if (showCustomHueSlider) 3.dp else 1.dp,
                                        color = if (showCustomHueSlider) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        showCustomHueSlider = !showCustomHueSlider
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .background(Color.Black.copy(alpha = 0.35f), CircleShape)
                                        .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Palette,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }

                    // BARRA COLORE PERSONALIZZATO INLINE (CON CONTRASTO PROTETTO HSL)
                    AnimatedVisibility(
                        visible = showCustomHueSlider,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            AutoResizedText(
                                text = stringResource(R.string.label_seleziona_sfumatura),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )

                            val rainbowSpectrum = remember {
                                (0..360 step 30).map { hue ->
                                    Color.hsl(hue.toFloat(), 0.82f, 0.55f)
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(14.dp)
                                        .padding(horizontal = 10.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(Brush.horizontalGradient(rainbowSpectrum))
                                        .border(
                                            1.dp,
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                            RoundedCornerShape(7.dp)
                                        )
                                )

                                Slider(
                                    value = customHue,
                                    onValueChange = { newHue ->
                                        customHue = newHue
                                        val newHslColor = Color.hsl(newHue, 0.82f, 0.55f)
                                        editedColor = newHslColor.toArgb()
                                        isCustomColorFromSliderPicked = true
                                    },
                                    valueRange = 0f..360f,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color.hsl(customHue, 0.82f, 0.55f),
                                        activeTrackColor = Color.Transparent,
                                        inactiveTrackColor = Color.Transparent
                                    )
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = editedName,
                        onValueChange = { if (it.text.length <= com.n380.scorecounter.model.InputLimits.MAX_PLAYER_NAME_LENGTH) editedName = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                        label = { AutoResizedText(stringResource(R.string.hint_nuovo_nome)) },
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                    )
                }
            },
            confirmButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Text(
                            text = stringResource(R.string.btn_annulla),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Button(
                        onClick = {
                            if (canSave) {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                onSave(trimmedName, editedColor, isCustomColorFromSliderPicked)
                            }
                        },
                        enabled = canSave,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.btn_salva),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            dismissButton = null,
            shape = RoundedCornerShape(24.dp)
        )
    }