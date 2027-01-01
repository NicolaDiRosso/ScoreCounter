<div align="center">
  <img src="https://github.com/user-attachments/assets/5ee5002c-346b-400e-b261-23239f55ca9b" width="120" height="120" alt="ScoreCounter Logo" />

  <h1>ScoreCounter</h1>

  <p>
    <a href="README-it.md">🇮🇹 Leggi in Italiano</a> ·
    <a href="#features">Features</a> ·
    <a href="#analysis">Analysis</a> ·
    <a href="#privacy">Privacy</a> ·
    <a href="#architecture">Architecture</a> ·
    <a href="#gallery">Gallery</a>
  </p>

  <p>
    <img src="https://img.shields.io/badge/Platform-Android-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Platform Android" />
    <img src="https://img.shields.io/badge/Language-Kotlin-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Language Kotlin" />
    <img src="https://img.shields.io/badge/UI-Material%20You-6750A4?style=flat-square&logo=materialdesign&logoColor=white" alt="Material You UI" />
    <img src="https://img.shields.io/badge/Offline-100%25-2ea44f?style=flat-square" alt="100% Offline" />
    <img src="https://img.shields.io/badge/Ads-None-2ea44f?style=flat-square" alt="Zero Ads" />
    <!-- Badge dinamici opzionali (sostituisci REPO_NAME con il nome esatto del repository):
    <img src="https://img.shields.io/github/v/release/NicolA380/REPO_NAME?style=flat-square&label=release&color=blue" alt="Latest Release" />
    <img src="https://img.shields.io/github/license/NicolA380/REPO_NAME?style=flat-square&color=orange" alt="License" />
    <img src="https://img.shields.io/github/downloads/NicolA380/REPO_NAME/total?style=flat-square&label=downloads&color=007ec6" alt="Downloads" />
    -->
  </p>

  <p>
    <!-- Pulsanti rapidi opzionali (sostituisci REPO_NAME e decommenta se vuoi aggiungerli alla riga):
    <a href="https://github.com/NicolA380/REPO_NAME/releases">
      <img src="https://img.shields.io/badge/Download_APK-181717?style=for-the-badge&logo=github&logoColor=white" alt="Download APK" />
    </a>
    <a href="https://github.com/NicolA380/REPO_NAME/issues">
      <img src="https://img.shields.io/badge/Report_a_Bug-555555?style=for-the-badge&logo=github&logoColor=white" alt="Report a Bug" />
    </a>
    -->
    <a href="#gallery">
      <img src="https://img.shields.io/badge/Screenshots-6750A4?style=for-the-badge&logo=materialdesign&logoColor=white" alt="Screenshots" />
    </a>
    <a href="https://www.paypal.com/donate/?hosted_button_id=XJF97D5YQ5SXE">
      <img src="https://img.shields.io/badge/Support_Me-0070BA?style=for-the-badge&logo=paypal&logoColor=white" alt="Support Me on PayPal" />
    </a>
  </p>

  <h3>A universal, transparent score counter in perfect Material You style.</h3>

  <p>Fast, 100% offline, and ad-free — built for board games, card tournaments, and friendly challenges.</p>
</div>

---

ScoreCounter was born with a clear philosophy: to offer a universal, quick, and fuss-free tool to track scores for any board game, card tournament, or friendly challenge. The goal is to let you focus on the game, delegating calculations to an interface designed to be immediate and intuitive.

Fully developed following the **Material Design 3 (Material You)** guidelines, the app dynamically adapts to your device's system colors, ensuring a consistent, modern visual experience enriched with haptic feedback (vibrations) for every interaction.

<a id="features"></a>
## 🎯 Game Experience
The app avoids unnecessary options that might distract from the game, offering exactly what you need when you need it:
- **Flexible Management:** Whether it is a two-player game or a group tournament, you can add an unlimited number of players. You can instantly recall players already saved in your contacts or create new ones on the spot, assigning scores without any numerical limit.
- **Tabletop Tools:** During the game, you have essential and non-intrusive tools at your disposal, such as a customizable timer to manage turns and a virtual die (also configurable) to resolve tie-breakers or decide who starts.
- **Everything Under Control:** The main interface is designed to allow quick and safe taps, minimizing typing errors during the most hectic phases.

<a id="analysis"></a>
## 📊 Analysis and Sharing
At the end of the game, ScoreCounter transforms simple numbers into a true match report:
- **Interactive Charts:** Analyze the game's progress through a detailed vector chart. The temporal zoom feature allows you to enlarge and analyze specific quarters of the game to study comebacks and overtaking.
- **Awards Assignment:** The internal engine mathematically evaluates the match and automatically awards fun titles based on actual performance (e.g., the highest hit, positive streak, biggest comeback).
- **Global Stats:** A dedicated section allows you to consult the history of all past games and view general statistics accumulated over time.
- **Sharing:** Final results, awards, and match progress can be easily shared with friends at the end of the challenge.

<a id="privacy"></a>
## 🛡️ Ethics, Privacy, and Transparency
ScoreCounter is built around absolute respect for the user.
- **100% Offline and Private:** The app does not require network permissions, does not use third-party cookies, and does not perform any tracking. Your data stays exclusively on your device.
- **Zero Ads, forever:** There are no banners, pop-ups, or ads of any kind.
- **Transparent Backups:** In line with the open philosophy, the save system allows you to export a complete backup of your data as a local **JSON file**. The files are unencrypted and fully readable, ensuring maximum transparency on what data the app is actually saving.

<a id="architecture"></a>
## 🛠️ Technical Architecture
Behind the simplicity of the interface lies a modern and solid Android architecture:
- **Language:** [Kotlin](https://kotlinlang.org/)
- **UI:** Native [Jetpack Compose](https://developer.android.com/jetpack/compose) (No XML).
- **Persistence:** DataStore and Gson for a lean and reliable state management.
- **Filesystem:** Storage Access Framework (SAF) for the secure export of JSON backups.

<a id="gallery"></a>
## 📸 Application Gallery

### 🏠 1. Home and History
*The command center: start quick challenges with a tap or relive past glories by exploring your personal Hall of Fame.*
<table>
  <tr>
    <td align="center">
      <b>Home page with history</b><br>
      <img src="https://github.com/user-attachments/assets/67ab53f4-2c22-48b6-ac90-c179a81d9096" width="250" alt="Home Screen with quick challenges"/>
    </td>
    <td align="center">
      <b>History for each game</b><br>
      <img src="https://github.com/user-attachments/assets/506edbc6-4ef4-4f22-8b65-b0bf575981e5" width="250" alt="Game history and absolute records"/>
    </td>
    <td align="center">
      <b>Global stats</b><br>
      <img src="https://github.com/user-attachments/assets/e02b7afa-c3c4-41bc-9f72-1158f90ab62b" width="250" alt="Global stats and records"/>
    </td>
  </tr>
</table>

### ⚙️ 2. Creating a challenge
*Add the challenge name, set your rules, add players and customize their colors.*
<table>
  <tr>
    <td align="center">
      <b>Configure the match</b><br>
      <img src="https://github.com/user-attachments/assets/290f2d9c-c380-46eb-8dfc-d12723c6c7ed" width="250" alt="Match creation screen"/>
    </td>
    <td align="center">
      <b>Customize players</b><br>
      <img src="https://github.com/user-attachments/assets/a70c98f6-f1ce-4741-89b6-8413c20d7d00" width="250" alt="Player customization"/>
    </td>
    <td align="center">
      <b>Manage favorites</b><br>
      <img src="https://github.com/user-attachments/assets/c5f97514-0ff7-433c-a2ca-65031391822d" width="250" alt="Favorite players management panel"/>
    </td>
  </tr>
</table>

### 🎲 3. The challenge (counter)
*"Table-First" design to never lose focus: manage points with ergonomics and use integrated tools.*
<table>
  <tr>
    <td align="center">
      <b>Keep track of points</b><br>
      <img src="https://github.com/user-attachments/assets/e438b75d-5b70-4297-b575-f995c1f68882" width="250" alt="Match in progress with On Fire effect"/>
    </td>
    <td align="center">
      <b>Manage game times</b><br>
      <img src="https://github.com/user-attachments/assets/8dcb6b9e-9822-46c6-a1d0-1c398abc4f5b" width="250" alt="Timer setup" />
    </td>
    <td align="center">
      <b>Resolve disputes</b><br>
      <img src="https://github.com/user-attachments/assets/ec919bd4-cbb9-4a87-93ec-701ff720a0f3" width="250" alt="Virtual die pop-up" />
    </td>
  </tr>
</table>

### 🏆 4. Results and analysis
*Much more than a simple score: discover special awards, analyze progress on the temporal chart and share the outcome.*
<table>
  <tr>
    <td align="center">
      <b>Analyze the match chart</b><br>
      <img src="https://github.com/user-attachments/assets/7459d6d8-1c6e-427c-a38e-d32de87ec638" width="250" alt="Final standings with match chart"/>
    </td>
    <td align="center">
      <b>Discover awarded medals</b><br>
      <img src="https://github.com/user-attachments/assets/23e2b841-a989-4a30-a0d9-2cffaa9b5151" width="250" alt="Special awards and medals"/>
    </td>
    <td align="center">
      <b>Understand awards</b><br>
      <img src="https://github.com/user-attachments/assets/d48ee88e-0428-47cb-9f65-5a0dda1b4006" width="250" alt="Detail of awarded prizes"/>
    </td>
  </tr>
</table>

### 🖥️ 5. Landscape and tablet layout
*Fully adaptive interface leveraging grids and split-screen to maximize space in landscape mode.*
<table>
  <tr>
    <td align="center">
      <b>Home in landscape</b><br>
      <img src="https://github.com/user-attachments/assets/5f5afa5a-317a-46a0-b093-ec552091d76b" width="300" alt="Home in landscape"/>
    </td>
    <td align="center">
      <b>Counter in landscape</b><br>
      <img src="https://github.com/user-attachments/assets/e00517fc-a5a1-4138-b898-1141c0ff0cc0" width="300" alt="Challenge in landscape"/>
    </td>
    <td align="center">
      <b>Expanded chart</b><br>
      <img src="https://github.com/user-attachments/assets/b0d9f03c-941e-4fd8-bc83-b060f7ed2e4e" width="300" alt="Results in landscape"/>
    </td>
  </tr>
</table>

---

<p align="center">© 2026 Created by NicolA380</p>
