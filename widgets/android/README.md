# LCARS Weather Console (Android Widget)

A native Android home-screen widget companion app (`me.roskos.lcarsweather`, built with Kotlin + **Jetpack Glance 1.1.1** + **WorkManager**) styled with the `weewx-lcars` **Titan.DS** palette, targeting Pixel / Android 8–15 devices (including Pixel 9 Pro).

## Features

- **Resizable home-screen widget layouts**:
  - **Compact pill** (`2×1` / narrow): alert-colored LCARS cap (tap to sync), temperature & wind readout (tap to open your console/PWA), and right cap.
  - **Standard console** (`4×2`): top LCARS bar (`WX·01`, condition badge, `SYNC`, `WEB`), station header, 2×2 primary readings with LCARS slider gauges, and sunrise/sunset status bar.
  - **Expanded telemetry console** (`4×3` / `4×4`): adds the swept LCARS left rail, secondary sensor rows with coral highlight wire, and 3-day Open-Meteo projection.
- **Transparent backdrop by default (`0%–100%`)**: floats cleanly over your Pixel wallpaper at `0%` opacity, or darken up to `100%` solid black in the app's settings.
- **`current.json` + `index.html` fallback**: fetches `<siteUrl>/current.json` first and falls back to parsing `index.html` for older deployments.
- **Background refresh & alert states**: polls every 15–60 minutes via `WorkManager` (plus instant tap-to-sync on `SYNC`) and switches between **Nominal**, **Condition Amber**, and **Red Alert** from NWS alerts and forecast thresholds.

## Building with Podman (Recommended on Bazzite)

No local Java, Gradle, or Android SDK installation is needed. From the repository root:

```bash
# Build the APK (builds the Podman dev container on first run)
scripts/podman.sh build-android

# Run Android JVM unit tests
scripts/podman.sh test-android
```

The built APK is written to:
- `dist/weewx-lcars-android.apk`
- `dist/weewx-lcars-android-<version>.apk`

## Installing on Your Pixel 9 Pro

- **Via USB (`adb`)** (from inside the Podman container or host `adb`):
  ```bash
  adb install -r dist/weewx-lcars-android.apk
  ```
- **Direct sideload**: Copy `dist/weewx-lcars-android.apk` to your Pixel 9 Pro (or download it from GitHub Releases), open it in Files, and allow **Install unknown apps** when prompted.
- Long-press your home screen → **Widgets** → **LCARS Weather** → drag onto your home screen and tap **Save & Sync Now**.
