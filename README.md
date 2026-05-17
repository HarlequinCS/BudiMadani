# BudiMadani

**BudiMadani** is an Android app that helps Malaysian drivers understand the **Program BUDI MADANI** fuel subsidy and estimate fill-up costs using **live petrol and diesel prices** from Malaysia’s open data portal.

Repository: [github.com/HarlequinCS/BudiMadani](https://github.com/HarlequinCS/BudiMadani)

---

## Overview

The Kerajaan MADANI **BUDI MADANI** programs subsidise RON95 petrol and diesel for eligible Malaysians. BudiMadani explains these programmes on the home screen and provides a **Smart Fuel Calculator** that:

- Fetches current **RON95**, **RON97**, **diesel**, and **BUDI 95** (`ron95_budi95`) prices from [data.gov.my](https://data.gov.my/data-catalogue/fuelprice)
- Estimates cost by **litres** or by **budget (RM)**
- Compares pump price vs subsidised price when **BUDI MADANI eligibility** is enabled (RON95 only)
- Shows savings, market cost, and extra litres gained from the subsidy

Sign-in uses **Google** via **Firebase Authentication** and the Android **Credential Manager** API so users can pick or add a Google account securely.

---

## Features

| Area | Description |
|------|-------------|
| **Home** | Programme overview (BUDI MADANI RON95 & Diesel), live subsidised RON95 highlight, quick link to calculator |
| **Calculator** | Fuel type selection, live prices with offline fallbacks, litre/budget modes, BUDI MADANI toggle |
| **About** | Developer info, GitHub link, Google account sign-out |
| **Auth** | Google Sign-In → Firebase Auth; session required before main app |
| **Theming** | Material Design 3, light/dark mode following system settings |

---

## Tech stack

- **Language:** Java 17  
- **UI:** XML layouts, View Binding, Material Components, Navigation Component  
- **Min SDK:** 25 (Android 7.1) · **Target SDK:** 36  
- **Networking:** OkHttp → [data.gov.my fuel price API](https://api.data.gov.my/data-catalogue?id=fuelprice)  
- **Auth:** Firebase Auth, Credential Manager, Google Identity (`googleid`)  
- **Build:** Gradle Kotlin DSL, Android Gradle Plugin 9.2.1  

---

## Project structure

```
app/src/main/java/com/example/budimadani/
├── BudiMadaniApp.java      # Application; night mode follows system
├── LoginActivity.java      # Google sign-in flow
├── MainActivity.java       # Bottom navigation host
├── HomeFragment.java       # BUDI MADANI programme landing
├── CalculatorFragment.java # Fuel calculator & live prices
├── AboutFragment.java      # Profile & sign-out
├── FuelPriceApi.java       # data.gov.my JSON client
├── FuelPrices.java         # Price model
├── NetworkUtils.java       # Connectivity checks
└── AuthNavigation.java     # Login / main navigation helpers
```

---

## Getting started

### Prerequisites

- [Android Studio](https://developer.android.com/studio) (recommended: latest stable)
- JDK 17+ (bundled with Android Studio)
- A **Firebase** project with:
  - Android app registered for package `chendawan.com.budimadani`
  - **Google Sign-In** enabled
  - `google-services.json` placed in `app/` (included in this repo for the course project)

### Build & run

1. Clone the repository:
   ```bash
   git clone https://github.com/HarlequinCS/BudiMadani.git
   cd BudiMadani
   ```
2. Open the project in Android Studio and let Gradle sync.
3. Connect a device or start an emulator (API 25+).
4. Run **app** (debug variant).

From the command line (Windows):

```bat
gradlew.bat assembleDebug
```

Install the APK from `app/build/outputs/apk/debug/` after a successful build.

### Firebase / Google Sign-In notes

- `app/google-services.json` configures Firebase for this app.
- Release builds need the correct **SHA-1** fingerprint registered in the Firebase console for Google Sign-In on physical devices.
- Internet permission is required for sign-in and live fuel prices.

---

## Data source

Fuel prices are loaded from the official open dataset:

- Catalogue: [data.gov.my – fuelprice](https://data.gov.my/data-catalogue/fuelprice)  
- API: `https://api.data.gov.my/data-catalogue?id=fuelprice&limit=20&sort=-date`  

The app selects the latest row where `series_type` is `level` and uses `ron95`, `ron97`, `diesel`, and `ron95_budi95` (with fallbacks if offline).

---

## Screenshots

_Add emulator or device screenshots here after your next release build._

---

## Author

**Muhammad Saiful Iqbal Abdul Rani**  
Matric: 2025101407  
CDCS251 Bachelor of Computer Science (Hons) — Netcentric Computing  

© 2026 Muhammad Saiful Iqbal Abdul Rani. All rights reserved.

---

## Licence

This project is submitted as academic coursework. Redistribution or reuse requires permission from the author unless a separate licence file is added later.
