# 01 - Architettura del Sistema

## Albero delle Cartelle e Package Principali (`app/src/main/java/com/n380/scorecounter/`)
```text
com/n380/scorecounter/
├── MainActivity.kt               # Entry point principale, gestione edge-to-edge, orientamento e intent di notifica/shortcut
├── model/
│   ├── Models.kt                 # Modelli dati core (Player, PlayerRecord, MatchRecord, ScoreActionRecord, MatchBackup, FavoritePlayer, GamePreset)
│   └── VsStatsEngine.kt          # Motore di calcolo statistiche testa a testa (Head-to-Head)
├── viewmodel/
│   └── MatchViewModel.kt         # ViewModel centrale (2564 righe): stato globale, persistenza DataStore/Gson, timer, undo, backup
├── ui/
│   ├── theme/                    # Theme.kt, Color.kt, Type.kt (Material 3 & Dynamic Color)
│   ├── home/                     # HomeScreen, BackupScreen, AboutAppScreen, DonationScreen, MatchHistoryCard, history/picker components
│   ├── counter/                  # CounterScreen, PlayerCardComponents, DiceDialog, TimerDialog, ScoreHistoryDialog, MatchDurationExpiredDialog
│   ├── results/                  # ResultsScreen, MatchNoteDialog, MatchAnalysisOverlay, ResultsComponents
│   ├── creatematch/              # CreateMatchScreen, GamePresetDialog, ManageFavoritesDialog
│   ├── stats/                    # GlobalStatsScreen, VsComparisonContent, ChampionHeroCard
│   ├── settings/                 # SettingsScreen, BackgroundSettingsScreen, ChartGuideDialog
│   └── common/                   # ScoreChart, AppBackground, AppInfoDialog, MatchShareUtils, CelebrationEffects, CommonUiComponents
├── widget/                       # ScoreWidget (Jetpack Glance) e ScoreWidgetReceiver
└── notifications/                # TimerAlarmStore, TimerAlarmReceiver, TimerAlarmScheduler, TimerNotificationManager
```

## Flusso dei Dati & Navigazione
- **Entry Point**: `MainActivity.kt` istanzia `MatchViewModel` tramite `viewModel()`, imposta `ScoreCounterTheme`, gestisce il flag `keepScreenOn`, orientamento e avvio da shortcut o notifiche.
- **Navigazione**: Basata su Jetpack Navigation Compose (`rememberNavController()`) con rotte gestite tramite `NavHost`.
- **Flusso Principale (User Journey)**:
  1. `HomeScreen`: Avvio rapido, ripristino partita in sospeso (MatchBackup), accesso allo storico, statistiche e impostazioni.
  2. `CreateMatchScreen` / `GamePresetDialog`: Configurazione giocatori, colori, punteggio iniziale/target e timer.
  3. `CounterScreen`: Area di gioco attiva con tabellone interattivo (`PlayerCardComponents`), pulsanti di modifica rapida, dadi (`DiceDialog`), timer (`TimerDialog`), cronologia azioni e undo.
  4. `ResultsScreen`: Podio, vincitore, statistiche di fine partita, analisi avanzate (`MatchAnalysisOverlay`), condivisione (`MatchShareUtils`) e salvataggio automatico nello storico (`MatchRecord`).

## Modelli Dati Centrali & Struttura JSON (Backup / Storico)
- **`Player`**: Oggetto runtime con stati Compose (`name`, `color`, `score`, `isOnFire`, `fireComboCount`, `lastScoreUpdateTime`, `scoreHistory`).
- **`PlayerRecord`**: Versione serializzabile (Gson) di un giocatore (`name`, `score`, `scoreHistory`, `fireComboCount`, `color`).
- **`MatchRecord`**: Fotografia di una partita conclusa (`title`, `winnerName`, `winningScore`, `allPlayers`, `durationSeconds`, `timestamp`, `isLowestScoreWins`, `note`, `isPinned`).
- **`ScoreActionRecord`**: Dati serializzati per la cronologia azioni e undo (`playerIndex`, `playerName`, `playerColor`, `delta`, `scoreAfter`, `matchDurationSeconds`, `previousScore`, `prevLastScoreUpdateTime`, `prevComboCount`, ecc.).
- **`MatchBackup`**: Snapshot della partita in corso per il ripristino salva-vita (`title`, `target`, `players`, `seconds`, `isLowestScoreWins`, `scoreActions`, `comboCount`, `lastScorerIndex`, `maxDurationSeconds`, `isOvertimeMode`, `initialMaxDurationSeconds`).
- **`GamePreset` & `FavoritePlayer`**: Configurazioni salvate per match rapidi e preferiti.

## Accoppiamenti Critici & Gestione della Concorrenza
During i refactor, prestare particolare attenzione alla robustezza e ai seguenti file voluminosi (>600 righe):
- **Protezione Clic Simultanei & Race Condition**: `MatchViewModel` esegue transizioni delicate (scrittura salvataggi DataStore, export/import JSON, salvataggio storico, reset partita). La UI deve impedire che il tocco simultaneo su più pulsanti scateni chiamate concorrenti che corrompano il salvataggio o causino crash della navigazione.
- **`MatchViewModel.kt`** (~2564 righe): Contiene la logica di business globale, la gestione delle preferenze DataStore, la serializzazione Gson, il timer di gioco e la gestione dello stato delle schermate.
- **`SettingsScreen.kt`** (~1872 righe): Gestione complessa di preferenze, temi, suoni, haptic e guide.
- **`HomeScreen.kt`** (~883 righe) & **`BackupScreen.kt`** (~1193 righe): Logica di gestione home, filtri storico e backup/ripristino file JSON.
- **`CounterScreen.kt`** (~1420 righe) & **`PlayerCardComponents.kt`** (~1433 righe): UI interattiva del tabellone di gioco, swipe/tap e gestione timer/dadi.
- **`VsComparisonContent.kt`** (~1873 righe) & **`GlobalStatsScreen.kt`** (~1180 righe): Calcoli statistici avanzati e grafici testa a testa.
- **`GamePresetDialog.kt`** (~1616 righe) & **`CreateMatchComponents.kt`** (~1222 righe): Preset e setup match.
