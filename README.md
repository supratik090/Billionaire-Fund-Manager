# Billionaire Fund: Tycoon Sim

**Billionaire Fund: Tycoon Sim** is an Android strategy and wealth-management simulation game built with **Kotlin**, **Jetpack Compose**, **Room**, and **Firebase Firestore**. Step into the shoes of a family office fund manager—deploy multi-million-dollar mandates across 8 global asset classes, navigate 6-month board reviews, manage risk, and build your career from **January 2020** through **December 2026**.

---

## Gameplay Details

### 1. Core Loop
1. **Create Profile / Log In**: Sign up with a player name, password, and recovery passphrase (synced to Room and Firebase Firestore).
2. **Choose a Family Office Mandate**: Pick from unlocked offices (Mumbai, London, Singapore, Toronto, Shanghai, Munich, New York) with different capital sizes (`$50M`–`$1B`), annual return targets, risk appetites, salaries, and bonus structures.
3. **First Board Meeting**: Review your mandate limits (6-month max drawdown, single-holding cap, safe-asset minimum, crypto cap) and 5 initial board objectives before deploying capital.
4. **Trade & Manage Portfolio**:
   - **Home Tab**: Track fund value, cash, P&L, annual return vs. target, live market news ticker, asset-class donut chart, and current objectives.
   - **Orders Tab**: Filter by asset class and country (`US`, `UK`, `China`, `India`, `Germany`, `Australia`, `Singapore`), place **Buy**, **Sell**, or **Short** orders with pre-trade limit checks, and manage pending orders.
   - **Research Tab**: View analyst Buy/Short/Exit/Book-Profit forecasts (tap any card for its full forecast thesis), Risk Team flags (including ≥ 5% projected fall warnings and Level 4+ entropy adjustments), market news, and Research Team upgrades (`0.1%` of fund size, Levels 1–5).
5. **Advance Weekly (`Next`)**: Each turn advances 1 week, executes queued orders, accrues income, updates mark-to-market P&L, and presents a **Weekly Settlement** report.

### 2. Asset Classes, Income & Settlement
- **8 Asset Classes**: `Shares`, `Bonds`, `Property`, `Commodities`, `Crypto`, `FX`, `Business`, and `Startups`.
- **Property**: Commercial and residential properties are bought and sold **outright** (1 whole property, no shares or shorting) and pay monthly rental income.
- **Periodic Income**:
  - **USD T-Bill interest** on uninvested cash
  - **Bond coupons**
  - **Quarterly share dividends** & **business cashflow profits**
  - **Monthly property rents**
- **Settlement & Exit Loads**: Liquid assets settle in 1 week; illiquid assets (`Property`, `Business`, `Startups`) take 6–12 weeks to settle on sale and carry exit loads.

### 3. Board Governance, Risk & Random Events
- **6-Month Board Reviews**: Every 26 weeks, the board evaluates your return target, drawdown limit, and objectives, updating **Board Confidence** (`0–100`).
- **Portfolio Risk**: High risky-asset exposure triggers **Orange** (≥ 50%) and **Red** (≥ 70%) warnings; staying in Red for 6 consecutive weeks deducts `2` confidence points.
- **Emergency Reviews & Firing**: A 20%+ fund loss triggers an emergency board meeting; dropping below **35/100** confidence ends your contract.
- **Random Events**: Up to 1 event per month (e.g., funding calls, trading freezes, tech outages, cyber ransoms) with countdown timers and confidence penalties if missed.

### 4. Career Timeline, Stars & Chairman Ending
- **Continuous Time**: Your career starts on **1 Jan 2020**. Resigning or completing a contract retains your in-game date, personal earnings, stars, and Room-backed **Resume** (`Board meetings survived`, job history, achievements, skills, and screenshot sharing).
- **Stars**: Completing every 2 years in a job awards **+1 ★**, unlocking higher-tier family offices.
- **Endgame (Dec 2026)**: Reaching **December 2026** promotes you to **Chairman** with a full career summary of total personal earnings, salary, bonuses, time served, and achievements.

---

## Tech Stack

- **Language & UI**: Kotlin, Jetpack Compose (Material 3)
- **Local Persistence**: Room Database (`fund_manager_simulator.db`, migrations v3→v9) + SharedPreferences
- **Cloud Sync**: Firebase Firestore (`users`, `app_reviews`)
- **Market Data**: Bundled CSV & JSON datasets in `android/app/src/main/assets/`

---

## Project Structure

```text
├── android/          # Android Gradle project (Kotlin + Jetpack Compose)
├── aso/              # Google Play Store ASO copy & captioned screenshots
├── data/             # Raw weekly market, property, business, startup & news datasets
└── scripts/          # Data preparation & verification scripts
```

---

## Setup, Build & Test on Local ADB Device

### 1. Prerequisites
- **JDK 17** (e.g. `/Library/Java/JavaVirtualMachines/jdk-17.jdk/Contents/Home`)
- **Android SDK** (`platform-tools` / `adb`, `compileSdk 35`)
- **Firebase Config**: Place your `google-services.json` at `android/app/google-services.json` (gitignored).

### 2. Build Debug APK
Using the cached Gradle 8.11.1 distribution with JDK 17:
```bash
JAVA_HOME="/Library/Java/JavaVirtualMachines/jdk-17.jdk/Contents/Home" \
/Users/supratikde/.gradle/wrapper/dists/gradle-8.11.1-bin/bpt9gzteqjrbo1mjrsomdt32c/gradle-8.11.1/bin/gradle \
-p "/Users/supratikde/Desktop/DEV/Family Office/android" assembleDebug
```
Output APK: `android/app/build/outputs/apk/debug/app-debug.apk`

For Google Play release bundle (`.aab`):
```bash
JAVA_HOME="/Library/Java/JavaVirtualMachines/jdk-17.jdk/Contents/Home" \
/Users/supratikde/.gradle/wrapper/dists/gradle-8.11.1-bin/bpt9gzteqjrbo1mjrsomdt32c/gradle-8.11.1/bin/gradle \
-p "/Users/supratikde/Desktop/DEV/Family Office/android" bundleRelease
```

### 3. Connect & Test on Local ADB Device
- **USB**: Enable *USB Debugging* in Developer Options on your phone and verify connection:
  ```bash
  ~/Library/Android/sdk/platform-tools/adb devices
  ```
- **Wireless Debugging** (Android 11+):
  ```bash
  ~/Library/Android/sdk/platform-tools/adb pair <DEVICE_IP>:<PAIRING_PORT>
  ~/Library/Android/sdk/platform-tools/adb connect <DEVICE_IP>:<CONNECT_PORT>
  ```

### 4. Install & Launch on Device
```bash
~/Library/Android/sdk/platform-tools/adb install -r \
  "/Users/supratikde/Desktop/DEV/Family Office/android/app/build/outputs/apk/debug/app-debug.apk"

~/Library/Android/sdk/platform-tools/adb shell am start \
  -n com.hos.games.fundmanager/.MainActivity
```

### 5. Useful ADB Testing Commands
- **View app logs**:
  ```bash
  ~/Library/Android/sdk/platform-tools/adb logcat | grep -i "fundmanager"
  ```
- **Take a screenshot from device**:
  ```bash
  ~/Library/Android/sdk/platform-tools/adb exec-out screencap -p > screen.png
  ```
