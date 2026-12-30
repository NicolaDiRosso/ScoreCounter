    package com.n380.scorecounter.ui.common

    import androidx.compose.animation.animateColorAsState
    import androidx.compose.animation.core.FastOutSlowInEasing
    import androidx.compose.animation.core.Spring
    import androidx.compose.animation.core.animateDpAsState
    import androidx.compose.animation.core.animateFloatAsState
    import androidx.compose.animation.core.spring
    import androidx.compose.animation.core.tween
    import androidx.compose.foundation.BorderStroke
    import androidx.compose.foundation.background
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.shape.CircleShape
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.filled.Clear
    import androidx.compose.material.icons.filled.ExpandMore
    import androidx.compose.material3.FilterChip
    import androidx.compose.material3.FilterChipDefaults
    import androidx.compose.material3.Icon
    import androidx.compose.material3.MaterialTheme
    import androidx.compose.material3.Snackbar
    import androidx.compose.material3.SnackbarHost
    import androidx.compose.material3.SnackbarHostState
    import androidx.compose.material3.Surface
    import androidx.compose.material3.Text
    import androidx.compose.runtime.*
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.draw.drawWithContent
    import androidx.compose.ui.draw.rotate
    import androidx.compose.ui.graphics.Brush // Serve per la sfumatura laterale
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.graphics.graphicsLayer
    import androidx.compose.ui.graphics.vector.ImageVector
    import androidx.compose.ui.hapticfeedback.HapticFeedbackType
    import androidx.compose.ui.platform.LocalHapticFeedback
    import androidx.compose.ui.text.TextStyle
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.text.style.TextAlign
    import androidx.compose.ui.unit.Dp
    import androidx.compose.ui.unit.TextUnit
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.isSpecified
    import androidx.compose.ui.unit.sp

    // ====================================================================
    // 🧠 COMPONENTE WRAPPER: SFUMATURA LATERALE (Faded Right Edge)
    // ====================================================================
    // Questo componente agisce come una "cornice magica". Applica il principio DRY (Don't Repeat Yourself).
    // Qualsiasi cosa tu ci metta dentro (il parametro 'content'), riceverà automaticamente
    // un elegante effetto sfumato sul bordo destro, prevenendo il problema del "Falso Fondo" nelle liste scorrevoli.
    @Composable
    fun FadedRightEdgeWrapper(
        modifier: Modifier = Modifier,
        fadeWidth: Dp = 40.dp, // Larghezza predefinita del velo sfumato
        fadeColor: Color = MaterialTheme.colorScheme.surface, // Il colore verso cui sfumare
        content: @Composable () -> Unit // Questo è lo "Slot API": il buco dove infileremo le nostre LazyRow
    ) {
        // 1. Il Box principale che tiene insieme tutto
        Box(modifier = modifier) {

            // 2. Disegniamo prima il contenuto passato da chi usa la funzione (es. la lista dei titoli)
            content()

            // 3. Disegniamo sopra al contenuto il velo sfumato
            Box(
                modifier = Modifier.matchParentSize() // Si adatta alle esatte dimensioni del contenuto
            ) {
                Spacer(
                    modifier = Modifier
                        .width(fadeWidth)
                        .fillMaxHeight() // Copre tutta l'altezza del contenitore
                        .align(Alignment.CenterEnd) // Lo blocchiamo a destra
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent, // Parte trasparente che mostra gli elementi sotto
                                    fadeColor // Colore solido che copre l'ultimo pezzetto
                                )
                            )
                        )
                )
            }
        }
    }

    // ======================================================================================
    // TonalActionPill (Bottone per micro-azioni come quello "GESTISCI" di gestisci giocatori rapidi)
    // ======================================================================================
    /**
     * Crea un pulsante "Tonal" (sfondo neutro/scuro del contenitore e bordo sottile).
     * È lo standard del nostro Design System per le azioni secondarie o le impostazioni.
     *
     * @param onClick L'azione da eseguire quando viene premuto.
     * @param modifier Permette di aggiungere padding o allineamenti dall'esterno.
     * @param containerColor Colore di sfondo del contenitore (default surfaceContainerHigh).
     * @param borderColor Colore del bordo perimetrale (default outlineVariant).
     * @param content Contenuto grafico interno del pulsante (es. Icon e Text).
     */
    @Composable
    fun TonalActionPill(
        onClick: () -> Unit, // funzione onClick che non richiede dati in ingresso, ed esegue un'azione senza restituire un risultato matematico
        modifier: Modifier = Modifier,
        containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f),
        borderColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        content: @Composable RowScope.() -> Unit
    ) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(16.dp),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = modifier
        ) {
            // 2. L'IMPALCATURA INTERNA (Come vengono disposti gli elementi)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 11.dp),
                content = content
            )
        }
    }

    // ====================================================================
    // COMPONENTE RIUSABILE: FilledActionPill (Bottone Solido e Pieno)
    // ====================================================================
    @Composable
    fun FilledActionPill(
        onClick: () -> Unit,
        modifier: Modifier = Modifier,
        // Di default usa il colore Primario solido
        containerColor: Color = MaterialTheme.colorScheme.primary,
        content: @Composable RowScope.() -> Unit
    ) {
        Surface(
            onClick = onClick,
            // 🧠 DESIGN CHANGE: Stondatura aumentata a 20.dp per coerenza
            shape = RoundedCornerShape(20.dp),
            // 🎨 Niente '.copy(alpha = ...)'! Il colore qui è pieno al 100%
            color = containerColor,
            // Niente bordino, non serve su un pulsante pieno
            modifier = modifier
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                content = content
            )
        }
    }

    /**
     * Pulsante compatto quadrato-stondato (8.dp) progettato per stare dentro i campi di testo
     * con shape RoundedCornerShape(12.dp) o pulsanti selezionabili con shape 16.dp, mantenendo la
     * bordatura distintiva di ScoreCounter senza creare conflitti geometrici con gli angoli esterni.
     * I parametri cromatici opzionali permettono di adattarne il contrasto quando poggia su sfondi pieni
     * come `primaryContainer` (es. il pulsante `Durata sfida` attivo).
     */
    @Composable
    fun ClearInputButton(
        onClick: () -> Unit,
        contentDescription: String,
        modifier: Modifier = Modifier,
        tint: Color = MaterialTheme.colorScheme.primary,
        containerColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
        borderColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    ) {
        Surface(
            onClick = onClick,
            modifier = modifier.size(32.dp),
            shape = RoundedCornerShape(8.dp),
            color = containerColor,
            border = BorderStroke(
                width = 1.dp,
                color = borderColor
            )
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Clear,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }

    // ====================================================================
    // COMPONENTE: SELETTORE COLORI (ColorPicker)
    // ====================================================================
    /**
     * playerPalette: Una lista fissa di colori vibranti in stile Material 3 Expressive.
     * Questi colori sono stati scelti per garantire un ottimo contrasto visivo tra i giocatori.
     */
    val playerPalette = listOf(
        Color(0xFFE53935), Color(0xFFD81B60), Color(0xFFC972F5), Color(0xFF8349EF),
        Color(0xFF1E88E5), Color(0xFF039BE5), Color(0xFF00ACC1), Color(0xFF00897B),
        Color(0xFF43A047), Color(0xFFC0AC29), Color(0xFFFB8C00), Color(0xFFF4511E)
    )

    // ====================================================================
    // COMPONENTE CUSTOM: TESTO AUTO-ADATTIVO (Architettura Reattiva Iterativa)
    // ====================================================================
    @Composable
    fun AutoResizedText(
        text: String,
        modifier: Modifier = Modifier,
        style: TextStyle = MaterialTheme.typography.titleMedium,
        color: Color = style.color,
        fontWeight: FontWeight? = style.fontWeight,
        textAlign: TextAlign? = style.textAlign,
        maxLines: Int = 1
    ) {
        // 🧠 SICUREZZA DIMENSIONE FONT (PROTEZIONE ANTI-CRASH):
        // Se `style.fontSize` non è specificato (Unspecified), impostiamo una dimensione base di 16.sp
        // prima di eseguire operazioni matematiche di riduzione percentuale (fontSize * 0.92f).
        val initialFontSize = if (style.fontSize.isSpecified) style.fontSize else 16.sp

        // 🧠 PREVENZIONE FLICKERING SU TESTO IN CONTINUO AGGIORNAMENTO (Es. Cronometri):
        // Manteniamo la memoria di `resizedStyle` agganciata allo `style` base anziché al valore del `text`.
        // In questo modo, quando il testo varia ogni secondo (es. da "00:01" a "00:02"), il componente
        // non azzera la variabile `readyToDraw` mantenendo attivo il disegno continuo senza alcun fotogramma bianco (flickering).
        var resizedStyle by remember(style, textAlign) {
            mutableStateOf(
                style.copy(
                    fontSize = initialFontSize,
                    lineHeight = TextUnit.Unspecified,
                    textAlign = textAlign ?: style.textAlign
                )
            )
        }

        var readyToDraw by remember(style) {
            mutableStateOf(true)
        }

        Text(
            text = text,
            modifier = modifier.drawWithContent {
                if (readyToDraw) {
                    drawContent()
                }
            },
            style = resizedStyle,
            color = color,
            fontWeight = fontWeight,
            softWrap = maxLines > 1,
            maxLines = maxLines,
            onTextLayout = { result ->
                if (result.hasVisualOverflow) {
                    if (resizedStyle.fontSize.isSpecified && resizedStyle.fontSize.value > 8f) {
                        resizedStyle = resizedStyle.copy(
                            fontSize = resizedStyle.fontSize * 0.92f
                        )
                    } else {
                        readyToDraw = true
                    }
                } else {
                    readyToDraw = true
                }
            }
        )
    }

    // ====================================================================================
    // GRAFICA E FUNZIONAMENTO BOTTONI DEI TITOLI E GIOCATORI RAPIDI IN CREATEMATCHSCREEN
    // ====================================================================================
    /**
     * Funzione Composable riutilizzabile che incapsula e personalizza il FilterChip nativo.
     * Utilizziamo questo componente per garantire che tutti i pulsanti di selezione rapida
     * abbiano lo stesso stile, altezza e comportamento tipografico in tutta l'applicazione.
     *
     * @param text La scritta da mostrare (es. il nome del giocatore o del titolo)
     * @param isSelected Booleana che determina se il chip è colorato (attivo) o vuoto
     * @param onClick La funzione da eseguire quando l'utente tocca il chip
     * @param leadingIcon Un'icona opzionale da mostrare a sinistra del testo
     */
    @Composable
    fun CustomSelectableChip(
        text: String,
        isSelected: Boolean,
        onClick: () -> Unit,
        leadingIcon: ImageVector? = null
    ) {
        val haptic = LocalHapticFeedback.current

        // ====================================================================================
        // 🧠 FIX UI: SURFACE WRAPPER PER L'EFFETTO "SOLLEVATO"
        // ====================================================================
        // Avvolgiamo il FilterChip in una Surface. In Jetpack Compose, la Surface è il modo
        // migliore per dare "corpo fisico" a un componente e proiettare un'ombra reale
        // (Elevation) sul bordo esterno, proprio come abbiamo fatto per le card di gestione.
        Surface(
            // Usiamo il colore 'surface' pulito per far risaltare il pulsante sopra
            // lo sfondo 'surfaceVariant' più scuro del tavolo.
            color = MaterialTheme.colorScheme.surface,
            // 🧠 DESIGN CHANGE: Stondatura aumentata a 20.dp (stile Input precedente) per un look più tondo.
            shape = RoundedCornerShape(20.dp),
            // 🎨 EFFETTO OMBRA: Impostiamo un'elevazione di 4.dp per creare un distacco
            // visibile e premium dallo sfondo, dando l'effetto che la card sia "sollevata".
            shadowElevation = 4.dp,
            // tonalElevation aggiunge una leggera tinta del colore primario allo sfondo (Material 3)
            tonalElevation = 2.dp
        ) {
            // IL COMPONENTE NATIVO FILTERCHIP (Material 3):
            // È un costrutto standard di Google nato specificamente per gestire selezioni binarie (on/off).
            // Riceve il parametro 'selected' e gestisce in autonomia le transizioni cromatiche e le animazioni
            // di riempimento, sollevando lo sviluppatore dal dover calcolare manualmente i cambi di layout visivi.
            FilterChip(
                // Sincronizziamo lo stato visivo interno del chip con la variabile booleana passata come argomento.
                selected = isSelected,

                // Colleghiamo l'evento di pressione fisica dello schermo alla Lambda ricevuta dall'esterno.
                // 🧠 FEEDBACK APTICO NATIVO: Eseguiamo la vibrazione al tocco prima di lanciare la callback di business logic.
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    onClick()
                },

                // Specifichiamo una dimensione minima verticale di 48.dp. Questa misura rispetta le regole
                // globali di accessibilità Android (Touch Target) per garantire una pressione comoda con il pollice.
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),

                // Slot dedicato al contenuto testuale. Iniettiamo l'AutoResizedText custom del progetto:
                // se l'utente scrive un nome o un titolo molto lungo, il font scala matematicamente verso il basso
                // impedendo la collisione visiva o la rottura dei confini fisici del chip.
                label = {
                    // Utilizziamo AutoResizedText per gestire nomi o titoli lunghi,
                    // evitando che il testo esca dai confini del pulsante o si sovrapponga.
                    AutoResizedText(
                        text = text,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                },

                // 🧠 DESIGN CHANGE: Ripetiamo la forma a 20.dp per far combaciare perfettamente il chip alla Surface.
                shape = RoundedCornerShape(20.dp),

                // 🧠 RENDERING CONDIZIONALE DELL'ELEMENTO ICONA:
                // Eseguiamo una valutazione logica 'if' direttamente all'interno dello slot della proprietà.
                // - Se leadingIcon contiene dati (not null), Compose alloca la struttura grafica 'Icon' a 18.dp.
                // - Se leadingIcon è null, la proprietà riceve il valore null e Compose salta completamente
                //   il disegno dell'oggetto, ottimizzando l'uso della memoria e lo spazio a schermo.
                leadingIcon = if (leadingIcon != null) {
                    { Icon(imageVector = leadingIcon, contentDescription = null, modifier = Modifier.size(18.dp)) }
                } else null,

                // Configurazione dei colori: abbiamo rimosso l'override del labelColor
                // per ripristinare il colore predefinito del tema (onSurfaceVariant/onSurface),
                // mantenendo invece il colore di accento per lo stato selezionato.
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),

                // 🧠 MODULAZIONE DINAMICA DEL CONTORNO (Micro-interazione visiva):
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    // Se il chip è disattivato, disegna una linea perimetrale sottile del colore primario dell'app.
                    borderColor = MaterialTheme.colorScheme.primary,
                    // Se il chip viene selezionato, il bordo diventa totalmente trasparente, poiché il corpo
                    // del pulsante si riempie visivamente in modalità solida (Color.Transparent evita sovrapposizioni).
                    selectedBorderColor = Color.Transparent
                )
            )
        }
    }

    /**
     * ====================================================================
     * CONTENITORE ANIMATO RIUTILIZZABILE: AnimatedSelectableSurface
     * ====================================================================
     * 🧠 PRINCIPIO DRY & COERENZA DEL DESIGN SYSTEM (Material 3 Expressive):
     * Estrae la base grafica e le animazioni dei pulsanti selezionabili (precedentemente
     * racchiuse solo in `AnimatedSelectableChip`) affinché lo stesso identico linguaggio visivo
     * possa essere condiviso tra chip compatti (`Titoli recenti`, `Giocatori rapidi`) e pulsanti
     * più alti con layout interno personalizzato (es. `Durata sfida` in `CreateMatchComponents.kt`).
     *
     * Quando `isSelected` passa da false a true (o viceversa):
     * 1. `animateFloatAsState` (Scale Bounce): scala elastica fino a `selectedScale` con molla morbida.
     * 2. `animateColorAsState` (Colore Sfondo): da `surfaceVariant` (60%) a `primaryContainer` (o `customColor`).
     * 3. `animateColorAsState` (Colore Bordo): da `outline` (30%) a `primary` (o `customColor`).
     * 4. `animateDpAsState` (Spessore Bordo): da `1.dp` inattivo a `2.dp` attivo.
     * 5. `animateColorAsState` (Colore Contenuto): passato allo slot `content` per garantire contrasto
     *    omogeneo su testo, icone ed eventuali pulsanti interni (es. reset rapido).
     */
    @Composable
    fun AnimatedSelectableSurface(
        isSelected: Boolean,                              // Stato booleano che indica se questo pulsante è attualmente attivo/selezionato
        onClick: () -> Unit,                              // Callback lambda eseguita quando l'utente tocca il pulsante
        modifier: Modifier = Modifier,                    // Modificatore Compose per layout, padding, altezza o larghezza esterna
        shapeRadius: Dp = 16.dp,                          // Raggio di arrotondamento degli angoli (default 16.dp per stile Material You)
        selectedScale: Float = 1.04f,                     // Fattore di zoom elastico quando selezionato (default 1.04f = +4%)
        customColor: Color? = null,                       // Colore preferito opzionale (null = colori standard Material 3 del tema)
        content: @Composable (contentColor: Color) -> Unit // Slot contenuto che riceve il colore ad alto contrasto animato
    ) {
        // Otteniamo il riferimento al servizio di vibrazione aptica del sistema
        val haptic = LocalHapticFeedback.current

        // 🧠 ANIMATE FLOAT AS STATE: Anima il fattore di scala (zoom) con una molla elastica
        val cardScale by animateFloatAsState(
            targetValue = if (isSelected) selectedScale else 1.0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy, // Rigidità dello smorzamento elastico (effetto rimbalzo gradevole)
                stiffness = Spring.StiffnessLow                 // Rigidità bassa per un movimento morbido e fluido
            ),
            label = "AnimatedSelectableScale"
        )

        // 🧠 GESTIONE CROMATICA DINAMICA (Colore Preferito vs Colore Standard del Tema):
        // - Se il pulsante ha un colore preferito (`customColor != null`):
        //   • Quando è attivo (`isSelected = true`): sfondo pieno all'85% di opacità per evidenziarlo chiaramente.
        //   • Quando non è attivo (`isSelected = false`): tinta leggera al 28% per anticipare il suo colore.
        // - Se non ha un colore preferito (`customColor == null`): mantiene i colori standard Material 3.
        val targetBgColor = if (customColor != null) {
            if (isSelected) customColor.copy(alpha = 0.85f) else customColor.copy(alpha = 0.28f)
        } else {
            if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        }

        // 🧠 ANIMATE COLOR AS STATE: Anima il colore dello sfondo in modo fluido (tween di 250ms)
        val animatedBgColor by animateColorAsState(
            targetValue = targetBgColor,
            animationSpec = tween(durationMillis = 250),
            label = "AnimatedSelectableBgColor"
        )

        // 🧠 ANIMATE COLOR AS STATE: Anima il colore del bordo perimetrale
        val targetBorderColor = if (customColor != null) {
            if (isSelected) customColor else customColor.copy(alpha = 0.5f)
        } else {
            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        }

        val animatedBorderColor by animateColorAsState(
            targetValue = targetBorderColor,
            animationSpec = tween(durationMillis = 250),
            label = "AnimatedSelectableBorderColor"
        )

        // 🧠 ANIMATE DP AS STATE: Anima lo spessore del bordo (1.dp inattivo, 2.dp attivo)
        val animatedBorderWidth by animateDpAsState(
            targetValue = if (isSelected) 2.dp else 1.dp,
            animationSpec = tween(durationMillis = 250),
            label = "AnimatedSelectableBorderWidth"
        )

        // 🧠 CONTRASTO TIPOGRAFICO E ICONOGRAFICO GARANTITO (con transizione cromatica fluida):
        // Se lo sfondo è colorato pieno (`customColor != null && isSelected`), forziamo il contenuto a Bianco puro
        // per garantire la massima leggibilità su qualsiasi tonalità scelta dall'utente (rosso, viola, verde, ecc.).
        val targetContentColor = when {
            customColor != null && isSelected -> Color.White
            isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }

        val animatedContentColor by animateColorAsState(
            targetValue = targetContentColor,
            animationSpec = tween(durationMillis = 250),
            label = "AnimatedSelectableContentColor"
        )

        // Superficie interattiva di Material 3 con forma, scala e colori dinamici
        Surface(
            onClick = {
                // Esegue un feedback aptico di conferma al tocco
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                // Esegue l'azione di click passata dall'esterno
                onClick()
            },
            modifier = modifier
                .graphicsLayer {
                    // Applica l'effetto di scala calcolato da animateFloatAsState (solo in fase di draw)
                    scaleX = cardScale
                    scaleY = cardScale
                },
            shape = RoundedCornerShape(shapeRadius), // Arrotondamento degli angoli
            color = animatedBgColor,                // Colore di sfondo animato
            border = BorderStroke(width = animatedBorderWidth, color = animatedBorderColor) // Bordo animato
        ) {
            content(animatedContentColor)
        }
    }

    /**
     * ====================================================================
     * COMPONENTE ANIMATO RIUTILIZZABILE: AnimatedSelectableChip
     * ====================================================================
     * Chip di selezione rapida con testo auto-ridimensionabile ed eventuale elemento trailing
     * (es. matita di modifica). Delega sfondo, bordi, scala elastica e aptica al contenitore
     * condiviso `AnimatedSelectableSurface` per evitare duplicazioni nel Design System.
     */
    @Composable
    fun AnimatedSelectableChip(
        text: String,                                     // Il testo o etichetta da visualizzare all'interno del chip
        isSelected: Boolean,                              // Stato booleano che indica se questo specifico chip è attualmente attivo/selezionato
        onClick: () -> Unit,                              // Callback lambda eseguita quando l'utente tocca il chip
        modifier: Modifier = Modifier,                    // Modificatore Compose per personalizzare layout, padding o larghezza esterna
        height: Dp? = 46.dp,                              // Altezza fissa opzionale del chip (null per consentire fillMaxHeight in landscape)
        shapeRadius: Dp = 16.dp,                          // Raggio di arrotondamento degli angoli (default 16.dp per stile Material You)
        textStyle: TextStyle = MaterialTheme.typography.titleMedium, // Stile tipografico predefinito con dimensione definita
        customColor: Color? = null,                       // Colore preferito opzionale del giocatore rapido (null = comportamento standard)
        trailingContent: @Composable (() -> Unit)? = null // Slot opzionale in alto a destra per elementi aggiuntivi (es. tasto matita)
    ) {
        AnimatedSelectableSurface(
            isSelected = isSelected,
            onClick = onClick,
            modifier = modifier.run { if (height != null) height(height) else this }, // Imposta l'altezza fissa solo se specificata
            shapeRadius = shapeRadius,
            customColor = customColor
        ) { chipTextColor ->
            // Contenitore interno centrato per il testo e l'eventuale contenuto secondario
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                // 🧠 PREVENZIONE SOVRAPPOSIZIONE TESTO-ICONA:
                // Se è presente un elemento trailing (es. la matita di modifica in alto a destra),
                // isoliamo il testo applicando un padding bilanciato a destra e a sinistra (22.dp).
                // In questo modo AutoResizedText misura solo lo spazio libero a disposizione e riduce il font
                // senza mai sovrapporsi o compenetrarsi con l'icona!
                val sidePadding = if (trailingContent != null) 22.dp else 4.dp

                AutoResizedText(
                    text = text,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium, // Grassetto marcato se selezionato
                    style = textStyle,
                    color = chipTextColor,
                    modifier = Modifier.padding(start = sidePadding, end = sidePadding)
                )

                // Rendering opzionale dell'elemento in alto a destra se fornito dallo slot
                if (trailingContent != null) {
                    Box(modifier = Modifier.align(Alignment.TopEnd)) {
                        trailingContent()
                    }
                }
            }
        }
    }

    /**
     * ====================================================================
     * PULSANTE ICONA NEL CLASSICO RIQUADRO SQUADRATO CON ANGOLI STONDATI
     * ====================================================================
     */
    @Composable
    fun RoundedSquareIconButton(
        icon: ImageVector,
        contentDescription: String,
        tint: Color,
        containerColor: Color,
        borderColor: Color,
        onClick: () -> Unit,
        modifier: Modifier = Modifier,
        buttonSize: Dp = 36.dp
    ) {
        Surface(
            onClick = onClick,
            modifier = modifier.size(buttonSize),
            shape = RoundedCornerShape(10.dp),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(if (buttonSize < 34.dp) 16.dp else 18.dp)
                )
            }
        }
    }

    // ====================================================================
    // COMPONENTE UNIFICATO: HOST NOTIFICHE SNACKBAR (AppSnackbarHost)
    // ====================================================================
    /**
     * Encapsula ed uniforma l'aspetto grafico degli Snackbar / messaggi temporanei di UNDO
     * in tutto il progetto, applicando la stessa identica stondatura a 14.dp, lo sfondo
     * ad alto contrasto `inverseSurface` e i colori d'azione `inversePrimary` definiti in `GamePresetDialog`.
     *
     * @param hostState Lo stato dello SnackbarHost per coordinare l'esposizione delle notifiche.
     * @param modifier Modificatore Compose opzionale per allineamento e padding esterno.
     */
    @Composable
    fun AppSnackbarHost(
        hostState: SnackbarHostState,
        modifier: Modifier = Modifier
    ) {
        SnackbarHost(
            hostState = hostState,
            modifier = modifier
        ) { snackbarData ->
            Snackbar(
                snackbarData = snackbarData,
                shape = RoundedCornerShape(14.dp),
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                actionColor = MaterialTheme.colorScheme.inversePrimary
            )
        }
    }

    // ====================================================================
    // COMPONENTE UNIFICATO: CHEVRON ROTANTE ESPANDIBILE (ExpandableChevronBadge)
    // ====================================================================
    /**
     * Visualizza in modo elegante il badge tonale con la freccia di espansione `ExpandMore` rotante,
     * mantenendo lo stile grafico a superficie arrotondata Material 3 Expressive condiviso tra
     * `HomeScreen` (MatchHistoryCard), `GlobalStatsScreen` e `AppInfoDialog`.
     *
     * @param isExpanded Stato booleano che determina se la card è espansa (180°) o chiusa (0°).
     * @param modifier Modificatore Compose opzionale.
     * @param size Dimensione della superficie esterna (default 22.dp).
     * @param iconSize Dimensione dell'icona della freccia (default 16.dp).
     * @param tint Colore dell'icona freccia.
     * @param containerColor Colore dello sfondo del badge.
     */
    @Composable
    fun ExpandableChevronBadge(
        isExpanded: Boolean,
        modifier: Modifier = Modifier,
        size: Dp = 22.dp,
        iconSize: Dp = 16.dp,
        tint: Color = MaterialTheme.colorScheme.primary,
        containerColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    ) {
        val arrowRotation by animateFloatAsState(
            targetValue = if (isExpanded) 180f else 0f,
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
            label = "chevronBadgeRotation"
        )

        Surface(
            shape = CircleShape,
            color = containerColor,
            modifier = modifier.size(size)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier
                        .size(iconSize)
                        .rotate(arrowRotation)
                )
            }
        }
    }

    /**
     * ====================================================================
     * DIALOGO DI CONFERMA CONDIVISO (M3 Expressive — DRY)
     * ====================================================================
     * Riutilizza esattamente la grafica dei dialog di conferma di `CounterScreen`:
     * icona centrale (36.dp), titolo in grassetto, testo giustificato e coppia
     * di pulsanti full-width `OutlinedButton` + `Button` (altezza 48.dp, angoli 20.dp).
     */
    @Composable
    fun ExpressiveConfirmDialog(
        icon: androidx.compose.ui.graphics.vector.ImageVector,
        title: String,
        message: String,
        dismissLabel: String,
        confirmLabel: String,
        onDismissRequest: () -> Unit,
        onDismissClick: () -> Unit,
        onConfirmClick: () -> Unit,
        iconTint: Color = MaterialTheme.colorScheme.primary,
        dismissContentColor: Color = MaterialTheme.colorScheme.error,
        dismissBorderColor: Color = MaterialTheme.colorScheme.error,
        confirmContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
        confirmContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        var isProcessingAction by remember { mutableStateOf(false) }

        androidx.compose.material3.AlertDialog(
            onDismissRequest = {
                if (!isProcessingAction) {
                    onDismissRequest()
                }
            },
            icon = {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = message,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Justify
                )
            },
            confirmButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // PULSANTE SINISTRO: OUTLINED (Stile "Cancella" con bordo e testo colorato)
                    androidx.compose.material3.OutlinedButton(
                        enabled = !isProcessingAction,
                        onClick = {
                            if (isProcessingAction) return@OutlinedButton
                            isProcessingAction = true
                            onDismissClick()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                            contentColor = dismissContentColor
                        ),
                        border = BorderStroke(1.dp, dismissBorderColor)
                    ) {
                        AutoResizedText(
                            text = dismissLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = dismissContentColor
                        )
                    }

                    // PULSANTE DESTRO: FILLED (Stile primario pieno)
                    androidx.compose.material3.Button(
                        enabled = !isProcessingAction,
                        onClick = {
                            if (isProcessingAction) return@Button
                            isProcessingAction = true
                            onConfirmClick()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = confirmContainerColor,
                            contentColor = confirmContentColor
                        )
                    ) {
                        AutoResizedText(
                            text = confirmLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        )
    }