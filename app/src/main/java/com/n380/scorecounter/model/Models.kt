package com.n380.scorecounter.model

    import androidx.compose.runtime.getValue
    import androidx.compose.runtime.mutableIntStateOf
    import androidx.compose.runtime.mutableLongStateOf
    import androidx.compose.runtime.mutableStateListOf
    import androidx.compose.runtime.mutableStateOf
    import androidx.compose.runtime.setValue
    import kotlin.math.abs

    /**
     * ====================================================================
     * LIMITI DI LUNGHEZZA INPUT CENTRALIZZATI (InputLimits)
     * ====================================================================
     * Unica fonte di verità (Single Source of Truth) per la lunghezza massima
     * dei campi testuali salvati in DataStore/Gson o usati nella UI.
     * Previene crash loop all'avvio causati da stringhe enormi in persistenza locale
     * e garantisce coerenza tra validazione UI (Portrait/Landscape) e sanitizzazione.
     */
    object InputLimits {
        const val MAX_PLAYER_NAME_LENGTH = 40
        const val MAX_MATCH_TITLE_LENGTH = 40
        const val MAX_SEARCH_QUERY_LENGTH = 80
        const val MAX_NOTE_LENGTH = 300
        const val MAX_PRESET_NAME_LENGTH = 60
        const val MAX_TARGET_SCORE_DIGITS = 6 // Fino a 999.999 per evitare overflow Int e testi illeggibili

        /** Tronca la stringa al limite massimo specificato senza lanciare eccezioni. */
        fun clamp(value: String, maxLength: Int): String =
            if (value.length > maxLength) value.take(maxLength) else value

        /** Variante nullable per preservare la retrocompatibilità Gson dei campi opzionali. */
        fun clampOrNull(value: String?, maxLength: Int): String? =
            value?.let { clamp(it, maxLength) }
    }

// 1. IL MODELLO DATI (I Giocatori Attivi durante la partita corrente)
    // Usiamo "var name by mutableStateOf" invece del semplice "val".
    // Se fosse stato "val", Kotlin avrebbe vietato le modifiche testuali una volta creato l'oggetto.
    // "mutableStateOf" è lo Stato Magico di Compose: se tu cambi questo valore nel ViewModel,
    // Compose si accorge del cambiamento e ridisegna immediatamente l'interfaccia ovunque appaia questo nome.
    class Player(initialName: String, initialScore: Int = 0) {
        var name by mutableStateOf(initialName)
        var color by mutableStateOf(0xFF757575.toInt()) // Grigio di default
        var score by mutableIntStateOf(initialScore)

        // ---> STATO ON FIRE: Determina se il punteggio deve diventare arancione.
        // Viene gestito dal ViewModel in base alla sequenza di punti.
        var isOnFire by mutableStateOf(false)

        // ---> Il pallottoliere delle combo attivate in QUESTA partita
        var fireComboCount by mutableIntStateOf(0)

        // ---> TIMESTAMP ULTIMO AGGIORNAMENTO PUNTEGGIO:
        // Criterio di ordinamento secondario (tie-breaker) per l'ordinamento dinamico della classifica.
        // A parità di punteggio, il giocatore che ha ottenuto punti più recentemente viene posizionato in cima.
        var lastScoreUpdateTime by mutableLongStateOf(0L)

        // LA MEMORIA STORICA PER IL GRAFICO (inizializzata col punteggio iniziale)
        val scoreHistory = mutableStateListOf<Int>(initialScore)

        // 🧠 GESTIONE PUNTEGGI NEGATIVI:
        // Cambia il punteggio; se allowNegative è false e si stanno sottraendo punti (amount < 0),
        // impedisce che il punteggio scenda sotto lo zero.
        fun changeScore(amount: Int, allowNegative: Boolean = true) {
            val newScore = score + amount
            score = if (!allowNegative && amount < 0) newScore.coerceAtLeast(0) else newScore
            //scoreHistory.add(score) non salviamo più qui la cronologia perchè è un copito che spetta al ViewModel
        }
    }

    // ---> FOTOGRAFIA DEL GIOCATORE PER IL DATABASE <---
    // DataStore & Gson (il traduttore in file di testo) non supportano gli Stati animati di Compose.
    // Quindi creiamo una classe "Data" nuda e cruda che serve solo per essere scritta su disco e non per giocare in tempo reale.
    data class PlayerRecord(
        val name: String,
        val score: Int,
        // CORREZIONE SICUREZZA GSON: "scoreHistory" ha un punto di domanda (?).
        // Significa che per le vecchie partite salvate un anno fa, questo dato può essere "null" senza far crashare il telefono.
        val scoreHistory: List<Int>? = emptyList(),
        val fireComboCount: Int = 0, // Serve per salvare il conteggio sul disco fisso
        val color: Int = 0xFF757575.toInt()//campo colore per far capiere a Gson dove solvare il dato
    )

    // ---> IL MODELLO DATI DELLO STORICO (MatchRecord) <---
    // Una "data class" leggera che fotografa lo stato dell'intera partita al momento della fine.
    data class MatchRecord(
        val title: String,
        val winnerName: String,
        val winningScore: Int,
        val allPlayers: List<PlayerRecord>,
        // Salviamo la durata della partita (Il default 0L previene errori coi vecchi salvataggi!)
        val durationSeconds: Long = 0L,
        // ---> NUOVO: Salviamo il millisecondo esatto della chiusura della partita per ricavare la Data
        val timestamp: Long = 0L,
        // Criterio di vittoria: true se vince il punteggio minore, false se vince il punteggio maggiore
        val isLowestScoreWins: Boolean = false,
        // 🧠 RETROCOMPATIBILITÀ GSON:
        // Campo opzionale/nullable per la nota della partita.
        // Assegnando il valore di default `null`, Gson deserializza correttamente i vecchi salvataggi DataStore
        // e i file di backup JSON privi di questo campo senza generare errori o crash.
        val note: String? = null,
        // 🧠 RETROCOMPATIBILITÀ GSON & PINNING MATCH:
        // Se `isPinned == true`, la partita viene fissata in cima allo storico (max 2 sfide).
        // Default `false` garantisce retrocompatibilità totale con i vecchi salvataggi su disco e i file JSON di backup.
        val isPinned: Boolean = false
    )

    // 🧠 MODELLO DATI SERIALIZZABILE PER IL RIPRISTINO DELLA CRONOLOGIA AZIONI:
    // Questa data class converte l'oggetto runtime `ScoreAction` in un record idoneo alla serializzazione JSON su disco.
    // Memorizza indici, nomi, variazioni di punteggio (delta) e gli stati delle serie consecutive (combo) per l'Undo.
    data class ScoreActionRecord(
        val playerIndex: Int = -1,
        val playerName: String,
        val playerColor: Int,
        val delta: Int,
        val scoreAfter: Int,
        val matchDurationSeconds: Long,
        val previousScore: Int,
        val prevLastScoreUpdateTime: Long = 0L,
        val prevComboCount: Int = 0,
        val prevLastScorerIndex: Int = -1,
        val prevLastScorerName: String? = null,
        val prevLastScorerWasOnFire: Boolean = false,
        val prevPlayerFireComboCount: Int = 0
    )

    // ---> NUOVO: Modello per il backup salva-vita della partita in corso <---
    data class MatchBackup(
        val title: String,
        val target: String,
        val players: List<PlayerRecord>,
        val seconds: Long,
        // Criterio di vittoria per la partita in sospeso salvata nel backup
        val isLowestScoreWins: Boolean = false,
        // Cronologia serializzata delle variazioni di punteggio per preservare le mosse al ripristino del backup
        val scoreActions: List<ScoreActionRecord>? = emptyList(),
        // Stato delle serie consecutive e dell'ultimo marcatore attivo al momento del salva-vita
        val comboCount: Int = 0,
        val lastScorerIndex: Int = -1,
        // 🧠 CONTO ALLA ROVESCIA GLOBALE:
        // Durata massima opzionale della partita in secondi (default `null` per retrocompatibilità Gson)
        val maxDurationSeconds: Long? = null,
        // Flag modalità Overtime (tempo negativo proseguito) per non riaprire il dialog allo scadere
        val isOvertimeMode: Boolean = false,
        // Durata massima originale impostata in fase di creazione prima dell'aggiunta di minuti extra (per rivincita)
        val initialMaxDurationSeconds: Long? = null
    )

    // ====================================================================
    // MODELLO DATI PER GIOCATORE RAPIDO (PREFERITO) CON COLORE OPZIONALE
    // ====================================================================
    // 🧠 SPIEGAZIONE DIDATTICA:
    // Permette di associare opzionalmente un colore ARGB preferito a ciascun giocatore rapido.
    // Se 'color' è null (default), il giocatore adotta l'estetica neutra predefinita
    // e l'assegnazione automatica del colore al momento dell'ingresso al tavolo.
    data class FavoritePlayer(
        val name: String,
        val color: Int? = null // Colore ARGB salvato o null se non impostato
    )

    // ====================================================================
    // MODELLO DATI PER PRESET DI GIOCO PERSONALIZZATO
    // ====================================================================
    // 🧠 SPIEGAZIONE DIDATTICA:
    // Permette agli utenti di salvare e riutilizzare configurazioni rapide per i propri giochi preferiti.
    // Un preset definisce il nome della sfida, il punteggio iniziale dei giocatori,
    // l'obiettivo di vittoria (targetScore) e il criterio di vittoria (punteggio più alto o più basso).
    data class GamePreset(
        val id: String = java.util.UUID.randomUUID().toString(),
        val name: String,
        val initialScore: Int = 0,
        val targetScore: Int = 0,
        val isLowestScoreWins: Boolean = false,
        val iconKey: String = "dice",
        // 🧠 CONTO ALLA ROVESCIA GLOBALE PRESET:
        // Durata massima opzionale della sfida in secondi (default `null` per retrocompatibilità Gson/JSON)
        val maxDurationSeconds: Long? = null,
        // 🧠 GIOCATORI RAPIDI PREIMPOSTABILI NEL PRESET:
        // Lista di nomi dei giocatori rapidi associati (default `emptyList()` per retrocompatibilità Gson/JSON)
        val quickPlayerNames: List<String>? = emptyList()
    )

    // ====================================================================
    // MODELLO DATI PER IL BACKUP ED ESPORTAZIONE COMPLETA (JSON IN CHIARO)
    // ====================================================================
    // 🧠 SPIEGAZIONE DIDATTICA:
    // Questa data class racchiude l'intera memoria dell'applicazione in un unico contenitore.
    // Viene usata sia per generare il file di backup .json leggibile esternamente, sia per ripristinare
    // lo storico completo, i giocatori preferiti, i titoli personalizzati, i preset del timer e i preset di gioco
    // quando si reinstalla l'app.
    // Per garantire la massima retrocompatibilità con backup storici:
    // - 'favoriteNames' mantiene la lista di stringhe dei nomi per le versioni legacy.
    // - 'favoritePlayers' salva la struttura completa con l'eventuale colore preferito.
    // - 'gamePresets' salva la lista dei preset di gioco personalizzati creati dall'utente.
    data class ScoreCounterBackup(
        val version: Int = 1,                             // Versione del formato per controlli di compatibilità
        val timestamp: Long = System.currentTimeMillis(), // Millisecondi al momento della creazione del backup
        val history: List<MatchRecord> = emptyList(),    // Lista di tutte le partite storiche concluse
        val favoriteNames: List<String>? = emptyList(),   // Lista dei nomi per retrocompatibilità con vecchi backup
        val matchTitleHistory: List<String> = emptyList(),// Lista dei titoli delle sfide usati di frequente
        val timerPresets: List<String>? = emptyList(),    // Lista dei 4 preset personalizzati del timer
        val favoritePlayers: List<FavoritePlayer>? = emptyList(), // Nuova lista ricca con associazione nome-colore opzionale
        val allowNegativeScores: Boolean? = true,         // Preferenza opzionale per consentire o bloccare punteggi sotto lo zero
        val gamePresets: List<GamePreset>? = emptyList()  // Lista dei preset di gioco personalizzati per il ripristino
    )

    // ====================================================================
    // LOGICA CLASSIFICA E RICONOSCIMENTO DEL PAREGGIO (EX-AEQUO)
    // ====================================================================
    /**
     * 🧠 SPIEGAZIONE DIDATTICA DELL'ALGORITMO (Standard Competition Ranking "1224"):
     * Quando due o più giocatori ottengono lo stesso identico punteggio:
     * - Ricevono la stessa identica posizione in classifica (es. due primi posti `1°`).
     * - La posizione successiva "salta" in base al numero di concorrenti a pari merito
     *   (es. due `1°` posti seguiti da un `3°` posto, oppure tre `1°` posti seguiti da un `4°` posto).
     *
     * @param items Lista ordinata per punteggio (in ordine decrescente o crescente a seconda del criterio)
     * @param getScore Funzione lambda per estrarre il punteggio numerico di ciascun elemento
     * @return Lista di coppie Pair(elemento, posizioneCalcolata)
     */
    fun <T> calculateRankings(items: List<T>, getScore: (T) -> Int): List<Pair<T, Int>> {
        if (items.isEmpty()) return emptyList()
        var currentRank = 1
        return items.mapIndexed { index, item ->
            if (index > 0 && getScore(item) != getScore(items[index - 1])) {
                currentRank = index + 1
            }
            Pair(item, currentRank)
        }
    }

    /**
     * 🧠 RICONOSCIMENTO VINCITORI A PARI MERITO PER MatchRecord:
     * Restituisce tutti i giocatori che hanno terminato la partita con il punteggio migliore
     * in base al criterio della partita (minimo se isLowestScoreWins, massimo altrimenti).
     * Se allPlayers è vuoto, restituisce una lista vuota.
     */
    fun MatchRecord.getWinners(): List<PlayerRecord> {
        if (allPlayers.isEmpty()) return emptyList()
        val bestScore = if (isLowestScoreWins) {
            allPlayers.minOfOrNull { it.score }
        } else {
            allPlayers.maxOfOrNull { it.score }
        } ?: return emptyList()
        return allPlayers.filter { it.score == bestScore }
    }

    /**
     * Restituisce i nomi di tutti i vincitori a pari merito.
     * Gestisce sia i record completi con allPlayers, sia i vecchi record o backup
     * effettuando il parsing della stringa `winnerName` (es. "Marco, Daniele").
     */
    fun MatchRecord.getWinnerNames(): List<String> {
        val winners = getWinners()
        return if (winners.isNotEmpty()) {
            winners.map { it.name }
        } else {
            if (winnerName.isNotBlank()) {
                winnerName.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            } else {
                emptyList()
            }
        }
    }

    /**
     * Restituisce i nomi dei vincitori separati da virgola per la visualizzazione nelle card dello storico.
     */
    fun MatchRecord.getWinnerFormattedNames(): String {
        val names = getWinnerNames()
        return if (names.isNotEmpty()) names.joinToString(", ") else winnerName
    }

    /**
     * Restituisce la lista dei giocatori della partita ordinati con la posizione calcolata
     * tenendo conto del pareggio ex-aequo (1°, 1°, 3°...).
     */
    fun MatchRecord.getRankedPlayers(): List<Pair<PlayerRecord, Int>> {
        val sorted = if (isLowestScoreWins) {
            allPlayers.sortedBy { it.score }
        } else {
            allPlayers.sortedByDescending { it.score }
        }
        return calculateRankings(sorted) { it.score }
    }

    // ====================================================================
    // LOGICA STORICA: CALCOLO PREMI SUI SALVATAGGI (EXTENSION FUNCTIONS)
    // ====================================================================
    // 🧠 TEORIA KOTLIN: Le Extension Functions
    // Invece di sporcare il ViewModel con funzioni duplicate, Kotlin ci permette di "estendere"
    // una classe esistente (MatchRecord) aggiungendole nuove capacità.
    // Ora ogni variabile di tipo MatchRecord avrà i metodi .getHistoricalCecchino(), ecc.

    fun MatchRecord.getHistoricalCecchino(): Pair<PlayerRecord, Int>? {
        var sniper: PlayerRecord? = null
        var maxJump = 0

        for (player in allPlayers) {
            // 🧠 NULL SAFETY E RETROCOMPATIBILITÀ:
            // L'operatore Elvis '?:' dice: "Se scoreHistory è null (perché il salvataggio è vecchio),
            // non crashare, usa semplicemente una lista vuota e vai avanti".
            val history = player.scoreHistory ?: emptyList()
            if (history.size < 2) continue

            // 🧠 ADATTAMENTO PUNTEGGIO MINIMO:
            // In Punteggio Minimo (isLowestScoreWins == true), un colpo vincente è la massima RIDUZIONE di punti (prev - curr).
            // In Punteggio Massimo, è il massimo AUMENTO di punti (curr - prev).
            val maxPlayerJump = if (isLowestScoreWins) {
                history.zipWithNext { prev, curr -> prev - curr }.maxOrNull() ?: 0
            } else {
                history.zipWithNext { prev, curr -> curr - prev }.maxOrNull() ?: 0
            }

            if (maxPlayerJump > maxJump && maxPlayerJump > 0) {
                maxJump = maxPlayerJump
                sniper = player
            }
        }
        return if (sniper != null && maxJump > 0) Pair(sniper, maxJump) else null
    }

    fun MatchRecord.getHistoricalInarrestabile(): Pair<PlayerRecord, Int>? {
        var mvp: PlayerRecord? = null
        var maxCombo = 0
        for (player in allPlayers) {
            // fireComboCount ha un valore di default a 0 nei vecchi salvataggi,
            // quindi non rischiamo crash, varrà semplicemente 0.
            if (player.fireComboCount > maxCombo) {
                maxCombo = player.fireComboCount
                mvp = player
            }
        }
        return if (mvp != null && maxCombo > 0) Pair(mvp, maxCombo) else null
    }

    fun MatchRecord.getHistoricalGambero(): Pair<PlayerRecord, Int>? {
        var worstPlayer: PlayerRecord? = null
        var maxPointsLost = 0
        for (player in allPlayers) {
            val history = player.scoreHistory ?: emptyList()
            if (history.size < 2) continue

            // 🧠 ADATTAMENTO PUNTEGGIO MINIMO:
            // In Punteggio Minimo (isLowestScoreWins == true), il peggioramento è accumulare punti in aumento (curr - prev > 0).
            // In Punteggio Massimo, il peggioramento è perdere punti (curr - prev < 0).
            val pointsWorsened = if (isLowestScoreWins) {
                history.zipWithNext { prev, curr -> curr - prev }.filter { it > 0 }.sum()
            } else {
                history.zipWithNext { prev, curr -> curr - prev }.filter { it < 0 }.map { abs(it) }.sum()
            }

            if (pointsWorsened > maxPointsLost && pointsWorsened > 0) {
                maxPointsLost = pointsWorsened
                worstPlayer = player
            }
        }
        return if (worstPlayer != null && maxPointsLost > 0) Pair(worstPlayer, maxPointsLost) else null
    }

    fun MatchRecord.getHistoricalFenice(): Pair<PlayerRecord, Int>? {
        var comebackPlayer: PlayerRecord? = null
        var maxRecovery = 0
        for (player in allPlayers) {
            val history = player.scoreHistory ?: emptyList()
            if (history.isEmpty()) continue

            // 🧠 ADATTAMENTO PUNTEGGIO MINIMO:
            // In Punteggio Minimo (isLowestScoreWins == true), il punto peggiore toccato è il massimo (maxOrNull),
            // e la rimonta va calcolata dal punto massimo fino al punteggio finale inferiore: `worstScore - finalScore`.
            // In Punteggio Massimo, il punto peggiore è il minimo (minOrNull) e la rimonta è `finalScore - lowestScore`.
            val (worstScore, finalScore) = if (isLowestScoreWins) {
                val highest = history.maxOrNull() ?: 0
                Pair(highest, player.score)
            } else {
                val lowest = history.minOrNull() ?: 0
                Pair(lowest, player.score)
            }

            val recovery = if (isLowestScoreWins) worstScore - finalScore else finalScore - worstScore

            if (recovery > maxRecovery && recovery > 0) {
                maxRecovery = recovery
                comebackPlayer = player
            }
        }
        return if (comebackPlayer != null && maxRecovery > 0) Pair(comebackPlayer, maxRecovery) else null
    }

    /**
     * ====================================================================
     * LOGICA STORICA: IL DITTATORE 👑 (Extension Function per MatchRecord)
     * ====================================================================
     * 🧠 SPIEGAZIONE DIDATTICA DELL'ALGORITMO:
     * Il premio "Il Dittatore" viene assegnato al giocatore che è rimasto in 1ª posizione
     * (da solo o a pari merito) per il maggior numero di turni durante l'intera sfida.
     *
     * Passo-passo:
     * 1. Verifichiamo che la lista dei giocatori non sia vuota e che vi siano almeno 2 turni.
     * 2. Inizializziamo una mappa `turnsInFirst` dove la chiave è il giocatore e il valore è il contatore di turni in testa.
     * 3. Per ciascun turno `t` da 0 a `numTurns - 1`:
     *    - Calcoliamo il punteggio massimo registrato al turno `t` con `maxOfOrNull`.
     *    - Assegniamo +1 punto in classifica a tutti i giocatori che al turno `t` avevano quel punteggio massimo.
     * 4. Estraiamo il valore massimo di turni in testa (`maxTurns`). Se `maxTurns` è 0, nessuno ha guidato la partita.
     * 5. In caso di parità di turni in prima posizione tra due o più giocatori, applichiamo la regola di
     *    spareggio ufficiale: vince chi ha il punteggio finale complessivo più alto (`maxByOrNull { it.score }`).
     *
     * @return Una coppia `Pair(PlayerRecord, Int)` col giocatore e il numero di turni in testa, oppure `null`.
     */
    fun MatchRecord.getHistoricalDittatore(): Pair<PlayerRecord, Int>? {
        if (allPlayers.isEmpty()) return null
        val numTurns = allPlayers.first().scoreHistory?.size ?: 0
        if (numTurns < 2) return null

        val turnsInFirst = mutableMapOf<PlayerRecord, Int>()
        allPlayers.forEach { turnsInFirst[it] = 0 }

        for (t in 0 until numTurns) {
            // 🧠 ADATTAMENTO PUNTEGGIO MINIMO: Se vince chi fa meno punti, la 1ª posizione al turno t è chi ha il punteggio MINIMO.
            val bestScoreAtT = if (isLowestScoreWins) {
                allPlayers.minOfOrNull { it.scoreHistory?.getOrNull(t) ?: 0 } ?: 0
            } else {
                allPlayers.maxOfOrNull { it.scoreHistory?.getOrNull(t) ?: 0 } ?: 0
            }

            allPlayers.forEach { player ->
                if ((player.scoreHistory?.getOrNull(t) ?: 0) == bestScoreAtT) {
                    turnsInFirst[player] = turnsInFirst[player]!! + 1
                }
            }
        }

        val maxTurns = turnsInFirst.values.maxOrNull() ?: 0
        if (maxTurns == 0) return null

        val candidates = turnsInFirst.filterValues { it == maxTurns }.keys
        val dictator = if (isLowestScoreWins) {
            candidates.minByOrNull { it.score }
        } else {
            candidates.maxByOrNull { it.score }
        }

        return if (dictator != null) Pair(dictator, maxTurns) else null
    }

    /**
     * ====================================================================
     * LOGICA STORICA: IL PREDATORE 🐺 (Extension Function per MatchRecord)
     * ====================================================================
     * 🧠 SPIEGAZIONE DIDATTICA DELL'ALGORITMO:
     * Il premio "Il Predatore" celebra l'aggressività tattica: premia il giocatore che ha
     * compiuto il maggior numero di "sorpassi" diretti in classifica durante la partita.
     *
     * Definizione matematica di Sorpasso al turno `t`:
     * Un giocatore A effettua un sorpasso sul giocatore B al turno `t` se e solo se passa da una posizione peggiore ad una migliore.
     * - Se vince chi fa più punti: al turno `t - 1` A < B e al turno `t` A > B.
     * - Se vince chi fa meno punti: al turno `t - 1` A > B (peggiore) e al turno `t` A < B (migliore).
     *
     * @return Una coppia `Pair(PlayerRecord, Int)` col giocatore e il numero di sorpassi effettuati, oppure `null`.
     */
    fun MatchRecord.getHistoricalPredatore(): Pair<PlayerRecord, Int>? {
        if (allPlayers.size < 2) return null
        val numTurns = allPlayers.first().scoreHistory?.size ?: 0
        if (numTurns < 2) return null

        val overtakes = mutableMapOf<PlayerRecord, Int>()
        allPlayers.forEach { overtakes[it] = 0 }

        for (t in 1 until numTurns) {
            for (playerA in allPlayers) {
                for (playerB in allPlayers) {
                    if (playerA == playerB) continue
                    val scoreAtT = playerA.scoreHistory?.getOrNull(t) ?: 0
                    val scoreAtTMinus1 = playerA.scoreHistory?.getOrNull(t-1) ?: 0
                    val scoreBAtT = playerB.scoreHistory?.getOrNull(t) ?: 0
                    val scoreBAtTMinus1 = playerB.scoreHistory?.getOrNull(t-1) ?: 0

                    val isOvertake = if (isLowestScoreWins) {
                        scoreAtT < scoreBAtT && scoreAtTMinus1 > scoreBAtTMinus1
                    } else {
                        scoreAtT > scoreBAtT && scoreAtTMinus1 < scoreBAtTMinus1
                    }

                    if (isOvertake) {
                        overtakes[playerA] = overtakes[playerA]!! + 1
                    }
                }
            }
        }

        val maxOvertakes = overtakes.values.maxOrNull() ?: 0
        if (maxOvertakes == 0) return null

        val predator = if (isLowestScoreWins) {
            overtakes.filterValues { it == maxOvertakes }.keys.minByOrNull { it.score }
        } else {
            overtakes.filterValues { it == maxOvertakes }.keys.maxByOrNull { it.score }
        }
        
        return if (predator != null) Pair(predator, maxOvertakes) else null
    }

    /**
     * ====================================================================
     * LOGICA STORICA: TESTA A TESTA 🤝 (Extension Function per MatchRecord)
     * ====================================================================
     * 🧠 SPIEGAZIONE DIDATTICA DELL'ALGORITMO:
     * Questo è l'unico PREMIO CONDIVISO della partita. Viene assegnato CONTEMPORANEAMENTE
     * al 1° e al 2° classificato se e solo se la partita è stata tiratissima fino all'ultimo punto!
     *
     * Requisito Matematico:
     * Distacco finale tra il primo classificato (`p1`) e il secondo classificato (`p2`) <= 1 punto.
     *
     * @return Una coppia `Pair(PlayerRecord, PlayerRecord)` con i due giocatori del duello, oppure `null`.
     */
    fun MatchRecord.getHistoricalTestaATesta(): Pair<PlayerRecord, PlayerRecord>? {
        if (allPlayers.size < 2) return null
        val sortedPlayers = if (isLowestScoreWins) {
            allPlayers.sortedBy { it.score }
        } else {
            allPlayers.sortedByDescending { it.score }
        }
        val p1 = sortedPlayers[0]
        val p2 = sortedPlayers[1]

        val diff = if (isLowestScoreWins) p2.score - p1.score else p1.score - p2.score
        
        if (diff in 0..1) {
            return Pair(p1, p2)
        }
        return null
    }

    /**
     * ====================================================================
     * LOGICA STORICA: LA LUMACA 🐌 (Extension Function per MatchRecord)
     * ====================================================================
     * 🧠 SPIEGAZIONE DIDATTICA DELL'ALGORITMO:
     * Il premio "La Lumaca" identifica il giocatore più lento o passivo della partita.
     *
     * Criteri di calcolo sequenziali:
     * 1. Minor numero di variazioni di punteggio (conteggio delle volte in cui `scoreHistory[t] != scoreHistory[t-1]`).
     * 2. Primo criterio di spareggio: Maggior numero di turni CONSECUTIVI trascorsi fermo a zero variazioni.
     * 3. Secondo criterio di spareggio: Punteggio finale complessivo più basso (ritmo di crescita inferiore).
     *
     * @return Una coppia `Pair(PlayerRecord, Int)` col giocatore e il numero di variazioni effettuate, oppure `null`.
     */
    fun MatchRecord.getHistoricalLumaca(): Pair<PlayerRecord, Int>? {
        if (allPlayers.isEmpty()) return null
        val numTurns = allPlayers.first().scoreHistory?.size ?: 0
        if (numTurns < 2) return null

        var bestSnail: PlayerRecord? = null
        var minVariations = Int.MAX_VALUE
        var maxConsecutiveZerosTieBreak = -1
        var lowestScoreTieBreak = Int.MAX_VALUE

        for (player in allPlayers) {
            val history = player.scoreHistory ?: emptyList()
            var variations = 0
            var currentConsecutiveZeros = 0
            var maxConsecutiveZeros = 0

            for (t in 1 until history.size) {
                if (history[t] != history[t-1]) {
                    variations++
                    currentConsecutiveZeros = 0
                } else {
                    currentConsecutiveZeros++
                    if (currentConsecutiveZeros > maxConsecutiveZeros) {
                        maxConsecutiveZeros = currentConsecutiveZeros
                    }
                }
            }
            
            if (variations < minVariations || 
               (variations == minVariations && maxConsecutiveZeros > maxConsecutiveZerosTieBreak) ||
               (variations == minVariations && maxConsecutiveZeros == maxConsecutiveZerosTieBreak && player.score < lowestScoreTieBreak)) {
                
                minVariations = variations
                maxConsecutiveZerosTieBreak = maxConsecutiveZeros
                lowestScoreTieBreak = player.score
                bestSnail = player
            }
        }
        return if (bestSnail != null) Pair(bestSnail, minVariations) else null
    }

    /**
     * ====================================================================
     * LOGICA STORICA: IL DIESEL 🚂 (Extension Function per MatchRecord)
     * ====================================================================
     * 🧠 SPIEGAZIONE DIDATTICA DELL'ALGORITMO:
     * Premiamo il giocatore "a scoppio ritardato": colui che ha carburato tardi ma ha fatto
     * un'esplosione nel finale.
     *
     * Condizione vincolante:
     * Almeno il 75% dei punti totali guadagnati durante la partita deve essere stato
     * ottenuto nella SECONDA METÀ della cronologia dei turni.
     *
     * Calcolo Matematico:
     * - `halfIndex = numTurns / 2`
     * - `secondHalfPoints = history.last() - history[halfIndex]`
     * - `totalPoints = history.last() - history[0]`
     * - `percentage = secondHalfPoints / totalPoints`
     * - Se `percentage >= 0.75` (75%), il giocatore è idoneo!
     *
     * @return Una coppia `Pair(PlayerRecord, Int)` col giocatore e la percentuale in numero intero (es. 85%), oppure `null`.
     */
    fun MatchRecord.getHistoricalDiesel(): Pair<PlayerRecord, Int>? {
        if (allPlayers.isEmpty()) return null
        val numTurns = allPlayers.first().scoreHistory?.size ?: 0
        if (numTurns < 4) return null

        var bestDiesel: PlayerRecord? = null
        var maxSecondHalfPercentage = 0.0
        var maxSecondHalfPoints = 0
        
        val halfIndex = numTurns / 2

        for (player in allPlayers) {
            val history = player.scoreHistory ?: emptyList()
            if (history.size < numTurns) continue

            val secondHalfPoints = if (isLowestScoreWins) {
                history[halfIndex] - history.last()
            } else {
                history.last() - history[halfIndex]
            }

            val totalPoints = if (isLowestScoreWins) {
                history[0] - history.last()
            } else {
                history.last() - history[0]
            }
            
            if (totalPoints > 0 && secondHalfPoints > 0) {
                val percentage = secondHalfPoints.toDouble() / totalPoints.toDouble()
                if (percentage >= 0.75) {
                    if (percentage > maxSecondHalfPercentage || 
                       (percentage == maxSecondHalfPercentage && secondHalfPoints > maxSecondHalfPoints)) {
                        maxSecondHalfPercentage = percentage
                        maxSecondHalfPoints = secondHalfPoints
                        bestDiesel = player
                    }
                }
            }
        }
        
        return if (bestDiesel != null) Pair(bestDiesel, (maxSecondHalfPercentage * 100).toInt()) else null
    }

    // ====================================================================
    // MODELLO DATI PER L'AZIONE DI PUNTEGGIO E LA CRONOLOGIA MOSSE
    // ====================================================================
    // Rappresentazione di una singola variazione di punteggio effettuata durante la partita.
    // Include il riferimento al giocatore, i valori numerici prima e dopo l'operazione,
    // il momento temporale in cui e avvenuta e lo stato delle serie per consentire l'annullamento.
    data class ScoreAction(
        val player: Player,
        val playerName: String,
        val playerColor: Int,
        val delta: Int,
        val scoreAfter: Int,
        val matchDurationSeconds: Long,
        val previousScore: Int,
        val prevLastScoreUpdateTime: Long = 0L,
        val prevComboCount: Int = 0,
        val prevLastScorer: Player? = null,
        val prevLastScorerWasOnFire: Boolean = false,
        val prevPlayerFireComboCount: Int = 0
    )