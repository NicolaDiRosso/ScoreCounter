# 03 - Feature Map & Indice dei Componenti Kotlin

Tabella riassuntiva dei file sorgente Kotlin suddivisi per area funzionale, con indicazione approssimativa delle righe, responsabilità e dipendenze chiave.

## 1. Core & Viewmodel
| Percorso File | Righe Approx | Responsabilità (1 riga) | Funzioni / Elementi Chiave |
|---------------|--------------|--------------------------|---------------------------|
| `MainActivity.kt` | ~380 | Entry point dell'app, gestione edge-to-edge, orientamento e intent esterni. | `MainActivity`, `onCreate`, `onNewIntent` |
| `model/Models.kt` | ~644 | Definizione di tutti i modelli dati di runtime e serializzazione (`Player`, `MatchRecord`, `MatchBackup`, ecc.). | `Player`, `MatchRecord`, `MatchBackup`, `GamePreset` |
| `model/VsStatsEngine.kt` | ~403 | Motore di calcolo delle statistiche testa a testa (Head-to-Head). | `VsStatsEngine`, calcolo vittorie/medie |
| `viewmodel/MatchViewModel.kt` | ~2564 | State holder centrale, persistenza DataStore/Gson, timer, undo e logica di gioco. | `MatchViewModel`, gestione stato partite |

## 2. Schermata Home & Backup (`ui/home/`)
| Percorso File | Righe Approx | Responsabilità (1 riga) | Funzioni / Elementi Chiave |
|---------------|--------------|--------------------------|---------------------------|
| `ui/home/HomeScreen.kt` | ~883 | Schermata principale (avvio, storico recente, ripristino partita in sospeso). | `HomeScreen` |
| `ui/home/HomeScreenLandscape.kt` | ~545 | Variante landscape della schermata principale. | `HomeScreenLandscape` |
| `ui/home/BackupScreen.kt` | ~1193 | Gestione schermata backup e ripristino dati JSON. | `BackupScreen` |
| `ui/home/BackupScreenLandscape.kt` | ~217 | Variante landscape della schermata backup. | `BackupScreenLandscape` |
| `ui/home/BackupAnimatedComponents.kt` | ~684 | Componenti animati per la sezione backup/export. | `BackupAnimatedComponents` |
| `ui/home/MatchHistoryCard.kt` | ~846 | Card riassuntiva delle partite concluse nello storico. | `MatchHistoryCard` |
| `ui/home/HistoryDatePickerPage.kt` | ~1393 | Selettore di date per il filtraggio dello storico partite. | `HistoryDatePickerPage` |
| `ui/home/HistoryTimePickerPage.kt` | ~36 | Selettore ora per il filtraggio storico. | `HistoryTimePickerPage` |
| `ui/home/HistoryFilterComponents.kt` | ~2024 | Componenti avanzati per filtri e ricerca nello storico. | Componenti di filtro storico |
| `ui/home/AboutAppScreen.kt` | ~592 | Schermata informativa sull'app. | `AboutAppScreen` |
| `ui/home/AboutAppScreenLandscape.kt` | ~216 | Variante landscape della schermata info. | `AboutAppScreenLandscape` |
| `ui/home/AboutAppShowcaseComponents.kt` | ~2074 | Componenti vetrina e tutorial per la schermata info. | Showcase UI |
| `ui/home/DonationScreen.kt` | ~865 | Schermata donazioni e supporto sviluppatore. | `DonationScreen` |
| `ui/home/DonationScreenLandscape.kt` | ~410 | Variante landscape donazioni. | `DonationScreenLandscape` |
| `ui/home/DonationAnimatedComponents.kt` | ~534 | Animazioni e UI interattiva per le donazioni. | Componenti donazione |
| `ui/home/SupportersScreen.kt` | ~646 | Schermata elenco sostenitori. | `SupportersScreen` |

## 3. Schermata Partita / Tabellone (`ui/counter/`)
| Percorso File | Righe Approx | Responsabilità (1 riga) | Funzioni / Elementi Chiave |
|---------------|--------------|--------------------------|---------------------------|
| `ui/counter/CounterScreen.kt` | ~1420 | Tabellone di gioco principale e interazione con i punteggi. | `CounterScreen` |
| `ui/counter/CounterScreenLandscape.kt` | ~596 | Variante landscape del tabellone di gioco. | `CounterScreenLandscape` |
| `ui/counter/PlayerCardComponents.kt` | ~1433 | Card interattive dei singoli giocatori nel tabellone. | `PlayerCard` |
| `ui/counter/DiceDialog.kt` | ~1298 | Dialogo interattivo per il lancio di dadi in-game. | `DiceDialog` |
| `ui/counter/DiceDialogLandscape.kt` | ~721 | Variante landscape del dialogo dadi. | `DiceDialogLandscape` |
| `ui/counter/TimerDialog.kt` | ~989 | Dialogo timer e conto alla rovescia di partita. | `TimerDialog` |
| `ui/counter/TimerDialogLandscape.kt` | ~509 | Variante landscape del timer. | `TimerDialogLandscape` |
| `ui/counter/ScoreHistoryDialog.kt` | ~739 | Cronologia dettagliata delle azioni di punteggio con Undo. | `ScoreHistoryDialog` |
| `ui/counter/ScoreEditDialogComponents.kt` | ~924 | Componenti per la modifica manuale dei punteggi. | Componenti modifica score |
| `ui/counter/MatchDurationExpiredDialog.kt` | ~556 | Dialogo notifica fine tempo/overtime. | `MatchDurationExpiredDialog` |

## 4. Schermata Risultati (`ui/results/`)
| Percorso File | Righe Approx | Responsabilità (1 riga) | Funzioni / Elementi Chiave |
|---------------|--------------|--------------------------|---------------------------|
| `ui/results/ResultsScreen.kt` | ~677 | Schermata podio, vincitore e riepilogo fine partita. | `ResultsScreen` |
| `ui/results/ResultsScreenLandscape.kt` | ~489 | Variante landscape dei risultati. | `ResultsScreenLandscape` |
| `ui/results/ResultsComponents.kt` | ~815 | Componenti grafici e tabellari dei risultati. | Componenti podio/stats |
| `ui/results/MatchNoteDialog.kt` | ~745 | Dialogo per l'aggiunta/modifica note sulla partita. | `MatchNoteDialog` |
| `ui/results/MatchNoteDialogLandscape.kt` | ~395 | Variante landscape note partita. | `MatchNoteDialogLandscape` |
| `ui/results/MatchAnalysisOverlay.kt` | ~420 | Overlay per analisi dettagliata della partita. | `MatchAnalysisOverlay` |
| `ui/results/MatchAnalysisOverlayLandscape.kt` | ~437 | Variante landscape analisi partita. | `MatchAnalysisOverlayLandscape` |
| `ui/results/AwardsGuideDialogLandscape.kt` | ~426 | Guida ai premi e riconoscimenti in landscape. | `AwardsGuideDialogLandscape` |

## 5. Creazione Partita & Preset (`ui/creatematch/`)
| Percorso File | Righe Approx | Responsabilità (1 riga) | Funzioni / Elementi Chiave |
|---------------|--------------|--------------------------|---------------------------|
| `ui/creatematch/CreateMatchScreen.kt` | ~471 | Schermata di configurazione nuova partita. | `CreateMatchScreen` |
| `ui/creatematch/CreateMatchScreenLandscape.kt` | ~389 | Variante landscape creazione partita. | `CreateMatchScreenLandscape` |
| `ui/creatematch/CreateMatchComponents.kt` | ~1222 | Componenti input giocatori, colori e regole. | Componenti setup match |
| `ui/creatematch/GamePresetDialog.kt` | ~1616 | Gestione e selezione preset di giochi salvati. | `GamePresetDialog` |
| `ui/creatematch/GamePresetDialogLandscape.kt` | ~947 | Variante landscape preset di gioco. | `GamePresetDialogLandscape` |
| `ui/creatematch/ManageFavoritesDialog.kt` | ~1124 | Gestione giocatori preferiti e rapidi. | `ManageFavoritesDialog` |

## 6. Statistiche & Impostazioni (`ui/stats/`, `ui/settings/`)
| Percorso File | Righe Approx | Responsabilità (1 riga) | Funzioni / Elementi Chiave |
|---------------|--------------|--------------------------|---------------------------|
| `ui/stats/GlobalStatsScreen.kt` | ~1180 | Schermata statistiche globali dell'app. | `GlobalStatsScreen` |
| `ui/stats/GlobalStatsScreenLandscape.kt` | ~1042 | Variante landscape statistiche globali. | `GlobalStatsScreenLandscape` |
| `ui/stats/VsComparisonContent.kt` | ~1873 | Contenuto di confronto testa a testa (Head-to-Head). | `VsComparisonContent` |
| `ui/stats/VsComparisonContentLandscape.kt` | ~245 | Variante landscape confronto testa a testa. | `VsComparisonContentLandscape` |
| `ui/stats/ChampionHeroCard.kt` | ~445 | Card campione per le statistiche. | `ChampionHeroCard` |
| `ui/settings/SettingsScreen.kt` | ~1872 | Schermata impostazioni generali (temi, suoni, haptic). | `SettingsScreen` |
| `ui/settings/BackgroundSettingsScreen.kt` | ~519 | Personalizzazione sfondi dell'app. | `BackgroundSettingsScreen` |
| `ui/settings/BackgroundSettingsScreenLandscape.kt` | ~456 | Variante landscape impostazioni sfondo. | `BackgroundSettingsScreenLandscape` |
| `ui/settings/ChartGuideDialog.kt` | ~339 | Guida alla lettura dei grafici statistici. | `ChartGuideDialog` |

## 7. Tema, Componenti Comuni, Widget & Notifiche (`ui/theme/`, `ui/common/`, `widget/`, `notifications/`)
| Percorso File | Righe Approx | Responsabilità (1 riga) | Funzioni / Elementi Chiave |
|---------------|--------------|--------------------------|---------------------------|
| `ui/theme/Theme.kt` | ~57 | Definizione del tema `ScoreCounterTheme` M3 con Dynamic Color. | `ScoreCounterTheme` |
| `ui/theme/Color.kt` | ~11 | Token di colore statici per i temi di fallback (Purple/Pink). | `Purple80`, `Purple40`, ecc. |
| `ui/theme/Type.kt` | ~34 | Definizione della tipografia Material 3. | `Typography` |
| `ui/common/AppBackground.kt` | ~1305 | Sfondo grafico personalizzabile e animato. | `AppBackground` |
| `ui/common/ScoreChart.kt` | ~622 | Grafico andamento punteggi in-game e storico. | `ScoreChart` |
| `ui/common/ScoreChartFullscreenDialog.kt` | ~321 | Visualizzazione grafico a schermo intero. | `ScoreChartFullscreenDialog` |
| `ui/common/AppInfoDialog.kt` | ~881 | Dialoghi informativi generali. | `AppInfoDialog` |
| `ui/common/MatchShareUtils.kt` | ~712 | Utility di formattazione e condivisione risultati. | `MatchShareUtils` |
| `ui/common/CelebrationEffects.kt` | ~363 | Effetti visivi celebrativi (vittoria). | `CelebrationEffects` |
| `ui/common/CommonUiComponents.kt` | ~660 | Componenti UI atomici condivisi. | Componenti comuni |
| `ui/common/AnimationComponents.kt` | ~399 | Wrapper di animazione riutilizzabili. | Componenti animazione |
| `ui/common/FormatAndBackupUtils.kt` | ~85 | Utility di formattazione dati e backup. | Funzioni di supporto backup |
| `ui/common/DialogAnimatedContent.kt` | ~82 | Contenuto animato per dialoghi. | `DialogAnimatedContent` |
| `ui/common/AnimatedParticipantTable.kt` | ~287 | Tabella animata partecipanti. | `AnimatedParticipantTable` |
| `ui/common/ScoreCounterTimePickerPage.kt` | ~1066 | Selettore temporale personalizzato. | `ScoreCounterTimePickerPage` |
| `widget/ScoreWidget.kt` | ~208 | Widget Jetpack Glance per la schermata home. | `ScoreWidget` |
| `widget/ScoreWidgetReceiver.kt` | ~45 | BroadcastReceiver per aggiornamento widget. | `ScoreWidgetReceiver` |
| `notifications/TimerAlarmStore.kt` | ~222 | Store persistente per stati timer e allarmi. | `TimerAlarmStore` |
| `notifications/TimerAlarmReceiver.kt` | ~109 | Ricevitore alarm manager per timer di gioco. | `TimerAlarmReceiver` |
| `notifications/TimerAlarmScheduler.kt` | ~138 | Pianificatore allarmi timer. | `TimerAlarmScheduler` |
| `notifications/TimerNotificationManager.kt` | ~421 | Gestione notifiche timer e allarmi scaduti. | `TimerNotificationManager` |
| `notifications/TimerNotificationConstants.kt` | ~48 | Costanti per notifiche e azioni timer. | Costanti notifiche |
