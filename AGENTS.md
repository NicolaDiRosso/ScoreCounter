# AGENTS.md - ScoreCounter Project Instructions

## Stack Tecnologico Reale
- **Linguaggio**: Kotlin 2.2.10
- **Build System**: Gradle con AGP 9.5.3 (`libs.versions.toml`)
- **SDK**: `minSdk` 34, `targetSdk` / `compileSdk` 36 (minorApiLevel 1)
- **UI Toolkit**: Jetpack Compose (Compose BOM 2024.09.00), Material 3 (`material3` 1.4.0, `androidx-compose-material3`), Material Icons Extended
- **Navigazione**: Jetpack Navigation Compose (2.7.7)
- **Persistenza & Stato**: DataStore Preferences (`datastore-preferences:1.0.0`), Gson 2.10.1 (per JSON export/import/backup e match history), `MatchViewModel` (2564 righe) centrale basato su MutableState/StateFlow.
- **Widget & Notifiche**: Jetpack Glance (`glance-appwidget:1.0.0`, `glance-material3:1.0.0`), AlarmManager / NotificationManager per timer e allarmi di gioco.

## Convenzioni di Codice & Architettura
- **Naming**: Classi in PascalCase (`MatchViewModel`, `CounterScreen`), funzioni e proprietà in camelCase (`isHapticFeedbackEnabled`, `changeScore`), file suffissati per schermata o componente (es. `HomeScreen.kt`, `HomeScreenLandscape.kt`).
- **Gestione dello Stato**: Architettura Single Source of Truth nel `MatchViewModel`. Gli oggetti runtime (`Player`) utilizzano delegati Compose (`mutableStateOf`, `mutableIntStateOf`, `mutableLongStateOf`) per la reattività istantanea.
- **Gestione Dipendenze**: Centralizzata in `gradle/libs.versions.toml` e `app/build.gradle.kts`. Nuove librerie richiedono approvazione esplicita.

## Vincoli Tassativi
1. **App 100% Locale**: Nessuna chiamata di rete, server remoto o API esterne. Funzionamento offline totale.
2. **Retrocompatibilità JSON & Backup**: Preservare rigorosamente la compatibilità di `MatchRecord`, `PlayerRecord`, `MatchBackup`, `ScoreActionRecord` con Gson (campi opzionali/nullable con valori di default per vecchi salvataggi).
3. **Niente Dipendenze Non Richieste**: Non aggiungere librerie esterne non concordate.
4. **Pianificazione Multi-file**: Prima di effettuare modifiche che coinvolgono più file, mostrare il piano dettagliato all'utente.
5. **Commenti Didattici**: I commenti nel codice devono essere utili per la comprensione e lo studio; **i vecchi commenti non devono mai essere cancellati** a meno che non siano tecnicamente obsoleti o errati.
6. **Prevenzione Conflitti Pulsanti & Race Condition**: Quando due o più pulsanti sono presenti nella stessa schermata, le relative azioni di tocco non devono mai entrare in conflitto o generare race condition. Occorre garantire il debounce o la disabilitazione temporanea dei pulsanti durante operazioni asincrone, transizioni di schermata o salvataggi di partita, prevenendo crash, salvataggi incompleti/corrotti o doppie invocazioni accidentali.
