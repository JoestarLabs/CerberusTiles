<div style="text-align: center;">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher_cerberus_round.webp" alt="Cerberus Tiles app icon" width="150"/>
  <br>
  <span style="font-size: 30px;">Cerberus Tiles</span>
</div>

<p style="text-align: center;">
  <a href="https://app.codacy.com/gh/JoestarLabs/CerberusTiles/dashboard?utm_source=gh&utm_medium=referral&utm_content=&utm_campaign=Badge_grade"><img src="https://app.codacy.com/project/badge/Grade/c72ba249f62543e2946563b8bd01712c"/></a>
  <a href="https://github.com/JoestarLabs/CerberusTiles/actions/workflows/tests.yaml"><img src="https://github.com/JoestarLabs/CerberusTiles/actions/workflows/tests.yaml/badge.svg" alt="Build & Test"></a>
  <a href="https://github.com/JoestarLabs/CerberusTiles/actions/workflows/codeql.yml"><img src="https://github.com/JoestarLabs/CerberusTiles/actions/workflows/codeql.yml/badge.svg" alt="CodeQL"></a>
  <a href="https://github.com/JoestarLabs/CerberusTiles/releases"><img src="https://img.shields.io/github/downloads/JoestarLabs/CerberusTiles/total.svg" alt="Downloads"></a>
  <!-- Started counting 2025-07-28 -->
  <a href="https://hits.sh/github.com/JoestarLabs/CerberusTiles/"><img alt="Hits" src="https://hits.sh/github.com/JoestarLabs/CerberusTiles.svg?color=007ec6"/></a>
  <a href="https://shields.rbtlog.dev/com.bl4ckswordsman.cerberustiles"><img src="https://shields.rbtlog.dev/simple/com.bl4ckswordsman.cerberustiles" alt="RB Status"></a>
</p>

## Introduction

Pixel phones don't offer quick access to some core settings, unlike some other Android phone
manufacturers.

That's where Cerberus Tiles[^1] comes in, to add more quick settings tiles and shortcuts to your
Google Pixel.
Ideal to be used with the back tap gesture.
Tested in a Pixel 8 Pro.

<details>
  <summary> Screenshots (Click to expand)</summary>

<p>
  <img src="assets/screenshots/screenshot_1.png" width="165"  alt="Screenshot"/>
  <img src="assets/screenshots/screenshot_1_dark.png" width="165"  alt="Screenshot Dark"/>
  <img src="assets/screenshots/screenshot_2_settings.png" width="165"  alt="Screenshot Settings"/>
  <img src="assets/recording_1.gif" width="156"  alt="Animated GIF"/>

</p>
</details>

## Features

|                                              | In-app toggle | App shortcut | Quick Settings tile |
|:--------------------------------------------:|:-------------:|:------------:|:-------------------:|
|             Adaptive Brightness              |       ✅       |      ✅       |          ✅          |
|            Vibration Ringer Mode             |       ✅       |      ✅       |          -          |
|                Overlay dialog                |       -       |      ✅       |          -          |
| Limit Charge to 80%<br>*(requires adb perm)* |       ✅       |      -       |          -          |
|  Network Speed Limit<br>*(requires adb perm)* |       ✅       |      -       |          ✅          |
|                 Smart Pixels                 |       ✅       |      -       |          ✅          |

> [!NOTE]
> More features coming soon.

<!-- PERMISSIONS_START -->
## Permissions & Privacy

Cerberus Tiles operates with **zero internet access**, **zero analytics**, and **zero tracking**. All permissions are strictly optional and only prompted when you choose to enable the corresponding feature.

| Permission | Feature | Why It Is Needed | How It Is Granted |
| :--- | :--- | :--- | :--- |
| **Write System Settings** | Adaptive Brightness | Toggles adaptive brightness mode and adjusts screen brightness presets. | Standard system settings screen |
| **Notification Policy (DND)** | Vibration Ringer Mode | Prevents system crashes when switching ringer mode while Do Not Disturb is active. | Standard system settings screen |
| **Write Secure Settings** | Limit Charge to 80%, Network Speed Limit | Modifies secure system settings (charge_optimization_mode on Pixel devices, ingress_rate_limit_bytes_per_second for download rate limiting). | Shizuku (on-device) or one-time ADB command |
| **Accessibility Service** | Smart Pixels | Draws a hardware-accelerated true-black pixel grid over the display without blocking touch interaction. | Accessibility Settings |
| **Notifications** | Network Speed Limit | Displays a persistent status bar indicator with quick actions while a download speed limit is active. | Standard runtime prompt or app notification settings |

### Frequently Asked Questions

<details>
  <summary><strong>Why does Smart Pixels require an Accessibility Service?</strong></summary>

  To save battery on OLED displays, Smart Pixels renders an overlay of blacked-out pixels across the screen.
  - Using standard screen overlays (`TYPE_APPLICATION_OVERLAY`) causes Android to block touch inputs in secure apps (like GitHub, banking apps, and system dialogs) due to tapjacking protection (`filterTouchesWhenObscured`).
  - An Accessibility Overlay (`TYPE_ACCESSIBILITY_OVERLAY`) is treated by Android as a trusted visual layer, allowing 100% transparent touch pass-through across all apps and system bars.
</details>

<details>
  <summary><strong>Why does Android warn that the app has "full control of your device"?</strong></summary>

  This is Android's mandatory, static system warning shown for *all* accessibility services regardless of their actual declared capabilities. Cerberus Tiles' service is strictly hardened:
  - `canRetrieveWindowContent="false"`: Cannot read screen content, text, or passwords.
  - `canPerformGestures="false"`: Cannot simulate clicks, gestures, or taps.
  - `canRequestFilterKeyEvents="false"`: Cannot log or intercept keystrokes.
  - `canRequestTouchExplorationMode="false"`: Cannot intercept touch exploration.
  - **Zero Event Types**: Does not receive or listen to window or UI events.
</details>

<details>
  <summary><strong>How do I grant the Write Secure Settings permission?</strong></summary>

  The 80% charging limit and network speed limit modify secure/global system settings. You can grant this permission in two ways:
  - **Shizuku (recommended, no PC required):** Start Shizuku via Wireless Debugging on Android 11+, then tap **Grant via Shizuku** in the permission dialog.
  - **ADB (PC):** Run this one-time command:
  ```bash
  adb shell pm grant com.bl4ckswordsman.cerberustiles android.permission.WRITE_SECURE_SETTINGS
  ```
</details>

<details>
  <summary><strong>Does Cerberus Tiles collect any personal data?</strong></summary>

  No. The app does not request `INTERNET` permission in its manifest and has no ability to send data anywhere. Everything runs strictly on your device.
</details>
<!-- PERMISSIONS_END -->

## Download

Download from [GitHub Releases](https://github.com/JoestarLabs/CerberusTiles/releases/latest) or install via **Obtainium** or **IzzyOnDroid** — all channels serve the exact same signed APK (scanned by VirusTotal, attested with GitHub Build Provenance, and verified with Reproducible Builds):

<p>
  <a href="https://github.com/JoestarLabs/CerberusTiles/releases/latest"><img src="https://img.shields.io/github/v/release/JoestarLabs/CerberusTiles" alt="GitHub release (latest by date)"></a>
</p>

<p>
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/JoestarLabs/CerberusTiles/releases"><img src="assets/badge_obtainium.png" height="55" alt="Get it on Obtainium" /></a>
  <a href="https://apt.izzysoft.de/packages/com.bl4ckswordsman.cerberustiles"><img src="assets/IzzyOnDroidButtonGreyBorder_nofont.png" height="55" alt="IzzyOnDroid button" /></a>
</p>

<details>
<summary>Verify APK signature &amp; provenance</summary>

- **Package ID:** `com.bl4ckswordsman.cerberustiles`
- **Signing Certificate (SHA-256):** `D4:14:23:D8:61:4D:7B:B1:AF:B8:AC:13:FB:B9:AF:BD:42:FA:91:EB:36:3B:B5:4F:CC:12:DC:7C:C1:13:A8:A3` *(identical across GitHub Releases, Obtainium, and IzzyOnDroid via Reproducible Builds)*
- **Build Provenance:** [GitHub Attestations](https://github.com/JoestarLabs/CerberusTiles/attestations)

```bash
gh attestation verify cerberus_tiles-release-*.apk --repo JoestarLabs/CerberusTiles
```

</details>

### Kudos to

- [This cool Gradient Generator](https://doodad.dev/gradient-generator/) used in the app icon.
- [sameerasw/essentials](https://github.com/sameerasw/essentials) (Sameera Sandakelum) for the Smart Pixels feature and pattern rendering algorithm, licensed under the MIT License.

## Development & Verification

Build, lint, and run the unit test suite locally with the Gradle wrapper (requires JDK 21+ and Android SDK):

```bash
./gradlew testDebugUnitTest lintDebug
```

To run Compose instrumented UI tests on a connected Android device or emulator:

```bash
./gradlew connectedDebugAndroidTest
```

[^1]: Name inspired by the multi-headed hound of Hades that guards the underworld.
