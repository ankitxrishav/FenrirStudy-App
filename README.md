<div align="center">
  <img src="docs/fenrir-logo.png" alt="FenrirStudy Logo" width="92" />
  <h1>FenrirStudy — Android</h1>
  <p>
    <strong>Calm, editorial focus rooms, shared study timers, habit routines & Focus Guard synced live with FenrirStudy Web.</strong>
  </p>
  <p>
    <a href="https://github.com/ankitxrishav/FenrirStudy-App/releases/latest/download/FenrirStudy-v1.4.0.apk">
      <img src="https://img.shields.io/badge/Download_APK-v1.4.0-F36B32?style=for-the-badge&logo=android&logoColor=white" alt="Download APK" />
    </a>
    <a href="https://github.com/ankitxrishav/FenrirStudy">
      <img src="https://img.shields.io/badge/Web_Repo-FenrirStudy-24201B?style=for-the-badge&logo=github&logoColor=FFF9EF" alt="Web Repository" />
    </a>
    <a href="https://fenrirstudy.vercel.app/">
      <img src="https://img.shields.io/badge/Live_Web-App-24201B?style=for-the-badge&logo=nextdotjs&logoColor=FFF9EF" alt="Live Web App" />
    </a>
    <img src="https://img.shields.io/badge/Min_SDK-Android_8.0_(API_26)-56745D?style=for-the-badge" alt="Min SDK 26" />
    <img src="https://img.shields.io/badge/License-MIT-F1EE91?style=for-the-badge" alt="MIT License" />
  </p>
</div>

<p align="center">
  <img src="docs/screenshots/hero-showcase.png" alt="FenrirStudy Android Showcase" width="100%" />
</p>

---

## Overview

**FenrirStudy Android** is a native Kotlin & Jetpack Compose companion built to work seamlessly alongside the [**FenrirStudy Web App**](https://github.com/ankitxrishav/FenrirStudy). Sign in once with the same Google or Email account on both desktop web and Android — your study rooms, live member clocks, inline chat, subjects, sessions, streaks, and daily routines update everywhere in real time over Firebase.

Zero ads, zero in-app purchases, zero coin bloatware — strictly focused study ergonomics in a calm warm-paper design.

---

## Features & Screens

### Shared Room Workspace & Inline Chat
- **Personal Room Timer on Top**: Switch between Pomodoro & Stopwatch, tag subjects, broadcast live session status to peers, or launch **Full-Screen Mode**.
- **Room Chat on the Same Page**: Message peers inline without switching views, quote replies, react with emojis, and keep synced with room participants.
- **Shared Synchronized Focus Below**: Host-controlled room Pomodoro timer with phase synchronization, configurable focus/break durations, goals, challenges, rankings, and analytics.
- **Direct Room Invite Sharing**: Share your 6-character code, invite details, and web join URL directly to any messaging app via Android Sharesheet.

<p align="center">
  <img src="docs/screenshots/screen-room-workspace.png" alt="Room Workspace and Inline Chat" width="88%" />
</p>

---

### Focus Timer & Distraction-Free Full-Screen
- Four switchable full-screen faces (**Flip**, **Digital**, **Minimal**, **Ring**) and three eye-friendly backdrops (**Cream**, **Sand**, **Dark**) with keep-screen-on wake locking and auto-hiding controls.
- Persistent studying foreground notification with live **Pause / Resume** and **Save & Stop** quick controls.

<p align="center">
  <img src="docs/screenshots/screen-timer-fullscreen.png" alt="Focus Timer and Full-Screen Mode" width="88%" />
</p>

---

### Analytics Overview & Daily Habit Routines
- Real-time focus KPIs (`Today`, `7D Active Avg`, `30D Active Avg`, `Avg Block`, `Longest Session`, `User Level`, `Streak`), 7-day focus histogram, subject balance with neglected-topic alerts, and 24-hour rhythm breakdown.
- Daily & weekday-scheduled **Routine / Habits** tracker with time windows and ordering synced seamlessly with Web.

<p align="center">
  <img src="docs/screenshots/screen-overview-routine.png" alt="Analytics Overview and Daily Habits" width="88%" />
</p>

---

### Focus Guard & Home-Screen Widgets
- **Allowed-Apps Focus Guard**: Whitelist essential reference apps and block distracting apps **only while your study timer is running**, powered cleanly via standard Android **Usage Access** and **Display Over Other Apps** (`SYSTEM_ALERT_WINDOW`).
- **Jetpack Glance Widgets**: Pin **Today Focus Time**, **Daily Routine Habits**, and **Study Room Members** right onto your launcher.

<p align="center">
  <img src="docs/screenshots/screen-focus-guard.png" alt="Focus Guard Allowed Apps and Highlights" width="88%" />
</p>

---

## Download & Sync With Web

1. Download the signed release APK from [**GitHub Releases (`FenrirStudy-v1.4.0.apk`)**](https://github.com/ankitxrishav/FenrirStudy-App/releases/latest/download/FenrirStudy-v1.4.0.apk) or via [**fenrirstudy.vercel.app/download**](https://fenrirstudy.vercel.app/download).
2. Install on any device running **Android 8.0+ (API 26+)**.
3. **Google Play Protect note**: On first sideload outside Google Play, Android shows *"App scan recommended — Play Protect hasn't seen this app before"*. Tap **Scan app** (recommended so Google verifies and remembers our signed APK) or **Install without scanning**.
4. Verify APK integrity (`SHA-256`):
   `f9e2f9ac2aa6d400fb03f3603d790def41c204c70d6bc0b4ee443d565b36a4ad`
5. Sign in with the same account used on [**FenrirStudy Web**](https://fenrirstudy.vercel.app/) ([**GitHub Repo**](https://github.com/ankitxrishav/FenrirStudy)) to sync your rooms, sessions, subjects, D-Days, to-dos, settings, and routines in real time.

---

## Build From Source (Open Source)

### Prerequisites
- Android Studio Ladybug / Narwhal or CLI with JDK 21 & Android SDK (`compileSdk = 36`, `targetSdk = 35`, `minSdk = 26`).
- Your own Firebase project with **Authentication** (Google + Email/Password), **Cloud Firestore**, and **Cloud Messaging**.

### Setup Steps
1. **Clone the repository:**
   ```bash
   git clone https://github.com/ankitxrishav/FenrirStudy-App.git
   cd FenrirStudy-App
   ```
2. **Add your Firebase Android configuration:**
   - Copy `app/google-services.json.example` to `app/google-services.json` and fill in your Firebase project details (or download `google-services.json` directly from Firebase Console for package `fenrir.build`).
   - Update the Web Client ID string in `AuthRepository.kt` if using Google Credential Manager against your own Firebase project.
3. **Configure optional release signing:**
   - Copy `keystore.properties.example` to `keystore.properties` (ignored by Git) to sign release APKs with your keystore, or build debug APKs directly without a custom keystore.
4. **Run unit tests & build:**
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ./gradlew assembleRelease
   ```

---

## v1.4.0 Release

- **YPT Local-First Timer Engine (`FenrirLocalStore`)**: Instant local SQLite timer state and offline session queue with background Firebase sync.
- **Room Chat Notifications & Force Ping**: Instant high-priority alerts for `@mentions`, `@everyone`, Force Ping messages, and wake nudges, plus inline room chat palette themes.
- **Clean Routine & Fixes**: Removed auto-seeded default habits, fixed Routine Subject To-Dos, added Android 13–15 Focus Guard Usage Access unlock guidance, refreshed dark theme green contrast, and added time-of-day greetings with study quotes (`versionCode 5` / `1.4.0`).

## v1.3.0 Release

- **3D Split-Flap Flip Clock & Timer Styles**: Mechanical 3D flip animation across Dashboard, Room, and Fullscreen timers with `200ms` aligned polling and instant style sync with Web.
- **Deep Analytics Dashboard**: Clear Overview cards plus Deep Analytics tabs covering Weekly Radar, Period Breakdown, Daily Timeline (0–24h), Subject To-Dos, D-Day Countdowns, and Manual Session & Break Logs.
- **Smooth Live Room Sync & Ambience**: Filtered local timestamp bounces, synchronized peer ticking, Ambient Sound mixer, and Wake Nudges (`versionCode 4` / `1.3.0`).

## v1.2.0 Upgrades

- **Cross-Midnight Engine (`StudyTimeEngine.kt`)**: Splits completed and live study intervals at local calendar midnight (`00:00:00`) and 24-hour boundaries to guarantee 1:1 daily, weekly, monthly, and hourly parity with FenrirStudy Web.
- **Event-Driven Live Room Sync**: Streams `studying`, `paused`, and `stopped` transitions immediately with a 25s heartbeat across all joined rooms, plus live 1-second peer timer ticking and date-stamped peer caches.
- **Calendar Analytics & Hourly Rhythm**: Interactive monthly study calendar with tap-a-day session slices, Today vs. Yesterday comparison deltas, 24h Hourly Rhythm, Personal Bests, and transactional deduplicated session writes (`versionCode 3` / `1.2.0`).

---

## Security & Sync Contract

- Firestore rules and data models align 1:1 with [`FenrirStudy`](https://github.com/ankitxrishav/FenrirStudy): `users`, `subjects`, `sessions`, `timerStates`, `habits`, `habitLogs`, `rooms/*`, and `sessionReactions`.
- Sensitive files (`keystore.properties`, `*.keystore`, `*.jks`, `app/google-services.json`) are excluded from version control via `.gitignore`.

## License

Released under the [MIT License](LICENSE).
