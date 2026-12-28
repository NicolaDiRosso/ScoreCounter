# 02 - Design System, Filosofia Visiva e Vincoli UI

## Visione e Concetto dell'Applicazione
ScoreCounter è concepita come una plancia digitale segnapunti **estremamente reattiva, visiva ed espressiva**, progettata per sessioni da tavolo e sfide fisiche in tempo reale.
- **Estetica M3 Expressive**: Interfaccia basata su Material 3 Expressive, con Dynamic Color (Android 12+), bordi arrotondati, superfici tonali e micro-animazioni fluide.
- **Esperienza Immersiva e Sensoriale**: Il punteggio non è un semplice numero, ma un'esperienza visiva (effetto "On Fire", combo), tattile (aptica coordinata) e sonora (suoni ed allarmi timer).
- **Leggibilità a Distanza**: Il tabellone di gioco è ottimizzato per consentire ai giocatori di consultare il punteggio a colpo d'occhio da qualsiasi posizione attorno al tavolo.
- **Identità dello Sfondo (`AppBackground`)**: Sfondi non piatti con 18 stili configurabili (statici e animati: filigrane di icone, aurore Material You, reticolati a puntini/esagoni, particelle e onde).

---

## Vincoli di Design Tassativi (Regole Inviolabili)

1. **Continuità di Layout Adattivo (Portrait & Landscape obbligatori)**:
   - Ogni schermata e dialogo principale **deve tassativamente possedere o preservare la variante Landscape** (file suffissati `*Landscape.kt`).
   - La disposizione degli elementi in Landscape deve riorganizzarsi affiancando i controlli (es. due colonne, sidebar laterale) per sfruttare la larghezza dello schermo senza costringere a uno scroll verticale eccessivo.

2. **Leggibilità del Punteggio (`AutoResizedText`)**:
   - I numeri di punteggio nelle card non devono **mai tagliare le cifre né traboccare** fuori dal contenitore. È obbligatorio l'uso di `AutoResizedText` per adattare la dimensione del font al volo.

3. **Trasparenza Tonale dei Colori Giocatore**:
   - I colori di sfondo delle card giocatore non devono mai essere a tinta unita opaca al 100% se accecanti. Devono applicare superfici tonali a trasparenza controllata (`alpha` compreso tra `0.12f` e `0.30f`) con bordo coordinato per mantenere il contrasto del testo e il tema M3 attivo.

4. **Prevenzione del "Falso Fondo" nelle Liste Scorrevoli**:
   - Nelle liste orizzontali o griglie di opzioni (es. selettori di titoli o giocatori rapidi), è obbligatorio l'uso del wrapper `FadedRightEdgeWrapper` con sfumatura laterale per indicare visivamente la presenza di ulteriori elementi oltre il bordo.

5. **Rispetto delle Preferenze Aptiche e Sonore**:
   - Qualsiasi componente UI o micro-interazione che genera feedback aptico deve passare dal `customHaptic` fornito via `CompositionLocalProvider` in `MainActivity`, rispettando rigorosamente il flag `matchViewModel.isHapticFeedbackEnabled`.

6. **Stato "On Fire" e Segnalazione Sequenze**:
   - La card di un giocatore in serie positiva deve riflettere chiaramente lo stato "On Fire" (colore arancione sfumato e contatore `fireComboCount`), fornendo immediata percezione visiva del momento positivo della sfida.

7. **Protezione dei Clic Simultanei sui Pulsanti (Debouncing & Mutual Exclusion)**:
   - Nelle schermate con pulsanti multipli (es. salvataggio/fine partita, creazione sfide, import/export backup, pulsanti incremento/decremento rapidi), **l'evento di un pulsante non deve mai entrare in conflitto con un altro**.
   - I pulsanti di azione critica devono disabilitarsi temporaneamente al tocco o essere protetti da guardie di stato/debouncing per impedire che tocchi simultanei o doppi clic provocino crash, corruzione del salvataggio JSON o doppie transizioni di navigazione.

---

## Implementazione Tematica (Material 3 & Dynamic Color)

- **Theme Engine (`ui/theme/Theme.kt`)**:
  - `ScoreCounterTheme`: Gestisce il cambio dinamico Dark/Light in base al sistema o alla scelta dell'utente (`MatchViewModel.appTheme`).
  - `Build.VERSION.SDK_INT >= Build.VERSION_CODES.S`: Attiva `dynamicDarkColorScheme(context)` e `dynamicLightColorScheme(context)`.
- **Palette di Fallback (`ui/theme/Color.kt`)**:
  - `Primary`: `Purple80` (`#D0BCFF`) / `Purple40` (`#6650A4`)
  - `Secondary`: `PurpleGrey80` (`#CCC2DC`) / `PurpleGrey40` (`#625B71`)
  - `Tertiary`: `Pink80` (`#EFB8C8`) / `Pink40` (`#7D5260`)
- **Tipografia (`ui/theme/Type.kt`)**:
  - M3 Typography con `FontFamily.Default`, `bodyLarge` impostato a `16.sp`, `lineHeight = 24.sp`, `letterSpacing = 0.5.sp`.

---

## Componenti UI Riutilizzabili di Sistema

| Composable | Percorso File | Descrizione & Regola di Utilizzo |
|------------|---------------|----------------------------------|
| `ScoreCounterTheme` | `ui/theme/Theme.kt` | Root Theme Provider per stili, colori M3 e tipografia. |
| `AppBackground` | `ui/common/AppBackground.kt` | Sfondo parametrizzato (18 stili enum `BackgroundStyle`). |
| `FadedRightEdgeWrapper` | `ui/common/CommonUiComponents.kt` | Velo sfumato laterale per prevenire il "Falso Fondo". |
| `TonalActionPill` | `ui/common/CommonUiComponents.kt` | Bottone tonal per micro-azioni e configurazioni secondarie. |
| `AutoResizedText` | `ui/counter/PlayerCardComponents.kt` | Testo con ridimensionamento automatico per i punteggi. |
| `ScoreChart` | `ui/common/ScoreChart.kt` | Grafico canvas dell'andamento dei punteggi nel tempo. |
| `ScoreChartFullscreenDialog` | `ui/common/ScoreChartFullscreenDialog.kt` | Dialog fullscreen per analisi approfondita dei grafici. |
| `AnimatedParticipantTable` | `ui/common/AnimatedParticipantTable.kt` | Tabella animata riassuntiva di giocatori e punteggi. |
| `CelebrationEffects` | `ui/common/CelebrationEffects.kt` | Animazione di coriandoli e trionfo per la vittoria. |
| `MatchHistoryCard` | `ui/home/MatchHistoryCard.kt` | Card riassuntiva di una partita nello storico (con supporto note/pin). |
| `ChampionHeroCard` | `ui/stats/ChampionHeroCard.kt` | Card hero in evidenza nelle statistiche globali. |
| `ScoreWidget` | `widget/ScoreWidget.kt` | Widget Glance per la schermata home Android. |

---

## Layout Adattivo e Regole di Ridimensionamento

- **Visualizzazione Duello (2 Giocatori)**:
  - Le card occupano l'intera area visibile rispecchiandosi o affiancandosi con pulsanti di incremento/decremento sovradimensionati per l'uso a due mani.
- **Griglia Multigiocatore (3–5+ Giocatori)**:
  - Disposizione dinamica in colonne/griglie con altezze proporzionate per evitare lo scorrimento durante la partita attiva.
- **Spacing Standard**:
  - Margini e padding uniformi M3: `4.dp` micro-spacing, `8.dp` piccolo, `12.dp` medio, `16.dp` standard, `24.dp` sezioni/dialoghi.
- **Gestione Insets (Edge-to-Edge)**:
  - Abilitato in `MainActivity`. Tutti i contenitori radice devono gestire i `WindowInsets` di status bar e navigation bar senza sovrapposizioni visive.
