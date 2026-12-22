<div align="center">

<img src="apk-distribution/gurda-saathi-icon-512x512.png" alt="Gurda Saathi App Icon" width="120" height="120" />

# Gurda Saathi

**Kidney & Dialysis Care Companion for Android**

Track daily fluids, medicine alarms, lab panels, dialysis machine readings via camera OCR, treatment budgets, and moments of spiritual comfort—safely synced to your personal Google account.

[Download Latest Release APK](https://github.com/abduls202/Gurda-Saathi/releases/latest/download/app-release.apk) · [View All Releases](https://github.com/abduls202/Gurda-Saathi/releases/latest) · [Privacy Policy](PRIVACY_POLICY.md)

![Android](https://img.shields.io/badge/Platform-Android%207.0%2B%20(API%2024%2B)-0F766E?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)
![Material 3](https://img.shields.io/badge/Design-Material%203-0EA5E9)

</div>

---

<p align="center">
  <img src="docs/assets/comfort-banner.jpg" alt="Gurda Saathi serene care banner" width="100%" />
</p>

## Why Gurda Saathi?

Managing dialysis sessions, strict fluid limits, lab results, medications, and ongoing treatment costs can feel overwhelming. **Gurda Saathi** brings every daily essential into one calm, fast, tablet- and landscape-friendly Android companion with swipeable navigation across tabs and automatic cloud backup so your records stay safe even if you switch phones or reinstall the app.

---

## Key Features

### Dialysis Machine OCR Scanner
- **Live CameraX + On-Device ML Kit OCR** tuned for dialysis screens (Fresenius 4008S / 5008S CorDiax, Nipro Surdial, B. Braun Dialog+, and Baxter/Gambro).
- **Hardware Volume-Down Shutter**: Press the physical Volume Down button while scanning to snap a high-resolution still frame without shaking the phone.
- **Tap-to-Focus & Zoom Presets** (`1x`, `1.5x`, `2x`) with flashlight toggle and lens switching.
- **Multi-Frame Metric Accumulation**: Combines steady frames to capture `Qb`, `Qd`, `UF Goal`, `UF Removed`, `UF Rate`, `ART`, `VEN`, `TMP`, `Conductivity`, `Temperature`, `Kt/V`, `Duration`, and `BP`.
- **Raw OCR Review & Full Editing**: Inspect/re-parse raw captured text, log pre/post weights and notes, and edit any saved dialysis session later.
- **Photo Picker Import**: Scan existing gallery photos without broad storage permissions.

### Care Hub (Fluids, Medicines & Labs)
- **Daily Fluid Tracker**: Monitor intake against your custom daily allowance with quick-add presets and periodic hydration check-ins.
- **Medicines & Chime Alarms**: Schedule exact daily dose reminders with soft chimes, boot-safe alarm rescheduling, and one-tap "Taken Today" tracking.
- **Lab Panels & Medical History**: Record renal labs (creatinine, potassium, sodium, hemoglobin, urea, calcium, phosphorus, albumin, eGFR) alongside your dry weight, access site, nephrologist, and emergency contacts.
- **Clinical PDF Export**: Generate and share structured PDF summaries ready for clinic visits.

### Spiritual Comfort
- Browse curated **Quranic Verses**, **Prophets' Trials**, and **Healing Duas** with Arabic text, transliteration, translation, reflection notes, and one-tap sharing.
- **Manual-Only Online Updates**: Refresh insights only when you tap **New Insights**; cached entries stay available offline.

### Budget & Savings Planner
- Track dialysis, medicine, lab, and transport expenses in `PKR`, `USD`, `EUR`, `GBP`, or `SAR`.
- Manage weekly or monthly allowances and savings jars to stay prepared for recurring care costs.

### Security, Sync & Backup
- **Google Sign-In Cloud Sync**: Backed by per-user isolated Firebase Firestore rules so only your signed-in account can read or modify your records across reinstalls and updates.
- **Biometric & PIN App Lock**: Protect your health log with fingerprint unlock or a 4–6 digit PIN.
- **Offline JSON Export & Restore**: Save portable JSON backups anytime and restore them directly into your account.
- **Adaptive Layout & Swipe Navigation**: Smooth left/right horizontal swiping across primary tabs (`Home`, `Care Log`, `Scan OCR`, `Comfort`, `Budget`), inner Care tabs, and Comfort sections, with Navigation Rail support on tablets and foldable/landscape screens.

---

## Download & Install

1. Open the [Latest Release](https://github.com/abduls202/Gurda-Saathi/releases/latest) page and download **`app-release.apk`** (or **`app-debug.apk`** for testing).
2. On your Android device (Android 7.0 / API 24 or newer), tap the downloaded file and allow installation from your browser or file manager if prompted.
3. Optional checksum verification: each release includes matching `.sha256` files so you can verify download integrity.

```bash
sha256sum -c app-release.apk.sha256
```

---

## Build from Source

### Prerequisites
- **JDK 21** (Temurin recommended)
- **Android SDK** with `platform-tools`, `build-tools;36.0.0`, and `platforms;android-36.1`
- **Gradle Wrapper** (bundled — Gradle 9.3.1)

### Common Commands

```bash
# Run unit & Robolectric tests
./gradlew :app:testDebugUnitTest

# Build Debug APK
./gradlew :app:assembleDebug

# Build Release APK (supply your upload keystore via environment variables)
KEYSTORE_PATH=/path/to/upload.jks \
STORE_PASSWORD=your_store_password \
KEY_PASSWORD=your_key_password \
./gradlew :app:assembleRelease
```

### GitHub Actions Automated Releases

The repository includes [`.github/workflows/publish-apk.yml`](.github/workflows/publish-apk.yml) to build, checksum-verify, upload workflow artifacts, and publish GitHub Releases on pushes to `main` / `master` or manual dispatch.

For consistent release signatures across updates and Google Sign-In registration, configure these repository secrets under **Settings → Secrets and variables → Actions**:
- `RELEASE_KEYSTORE_BASE64` — Base64-encoded PKCS12 keystore (key alias `upload`)
- `RELEASE_STORE_PASSWORD` — Keystore password
- `RELEASE_KEY_PASSWORD` — Key password (optional if identical to store password)

Also ensure **Settings → Actions → General → Workflow permissions** is set to **Read and write permissions**.

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| Language & UI | Kotlin, Jetpack Compose, Material 3, Adaptive Window Layouts |
| Camera & OCR | CameraX (`Preview`, `ImageAnalysis`, `ImageCapture`), ML Kit Text Recognition |
| Auth & Cloud Sync | Firebase Authentication (Google Sign-In via Credential Manager), Cloud Firestore |
| Local Storage | DataStore Preferences, Room cache |
| Alarms & Security | AlarmManager (exact reminders + boot receiver), AndroidX Biometric |
| Exports & CI | Android PDF generation, JSON backup/restore, GitHub Actions |

---

## Permissions Overview

- **Camera** — Used only during active dialysis screen OCR scanning.
- **Biometrics** — Optional fingerprint/device lock for opening the app.
- **Notifications & Exact Alarms** — Used for scheduled medicine reminders and hydration check-ins.
- **Internet & Network State** — Used for Google Sign-In cloud sync, optional comfort insight updates, and AdMob ads.
- Photo selection uses the zero-permission **Android Photo Picker** (no broad gallery access requested).

---

## Medical Disclaimer

Gurda Saathi is a personal organization and tracking companion only. It does **not** provide medical advice, diagnosis, or treatment. Always double-check OCR-captured dialysis machine readings against the machine screen and consult your nephrologist or qualified healthcare provider for all medical decisions.

---

## Support & Contact

Questions, bug reports, or privacy requests?
- Open an issue on [GitHub Issues](https://github.com/abduls202/Gurda-Saathi/issues)
- Email: `topcompilations12@gmail.com`
