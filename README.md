# OneTap — Android 16+ Accessibility Onboarding Prototype

A minimal Android (Kotlin, `compileSdk = 36`, `targetSdk = 36`) prototype and technical reference demonstrating compliant **guided Accessibility Service onboarding** for sideloaded APKs on Android 13–16+.

---

## Project Structure

- **`app/src/main/java/com/example/onetap/MainActivity.kt`** — Displays live Accessibility Service state, `AppOpsManager` Restricted Settings status, and install provenance, updating automatically in `onResume()`.
- **`app/src/main/java/com/example/onetap/AccessibilityOnboardingHelper.kt`** — Inspects `AccessibilityManager`, `"android:access_restricted_settings"` (`AppOpsManager`), and `PackageManager.getInstallSourceInfo()`, builds deep-link intents to Accessibility Settings and System App Info, and provides OEM-specific guidance (Samsung One UI, Xiaomi MIUI/HyperOS, standard Android).
- **`app/src/main/java/com/example/onetap/OneTapAccessibilityService.kt`** — Minimal `AccessibilityService` registered in `AndroidManifest.xml`.
- **`TECHNICAL_REFERENCE.md`** — Explanatory reference on `getInstallSourceInfo()`, OEM variations, AOSP ECM/AppOps classes, Android Enterprise (`DevicePolicyManager`), and `PackageInstaller.SessionParams`.
- **`PROPOSAL.md`** — Client/job proposal template explaining the Android 16+ Restricted Settings / ECM limitation and supported alternatives.

---

## Build & Run

1. Ensure `local.properties` points to your Android SDK:
   ```properties
   sdk.dir=/Users/rajkumar/Library/Android/sdk
   ```
2. Connect a device or start an emulator (`adb devices`), then build, install, and launch:
   ```zsh
   ./gradlew installDebug
   adb shell am start -n com.example.onetap/.MainActivity
   ```

### Build Signed Release APK

1. Ensure `key.properties` and your keystore (e.g., `app/onetap-release.jks`) are configured:
   ```properties
   storePassword=<your_store_password>
   keyPassword=<your_key_password>
   keyAlias=<your_key_alias>
   storeFile=onetap-release.jks
   ```
2. Build the signed release APK:
   ```zsh
   ./gradlew assembleRelease
   ```
   Output: `app/build/outputs/apk/release/app-release.apk`

---

## Testing the Real Sideloaded "Restricted Settings" Flow

Installing via `adb` marks the app as a developer install (`Restricted Settings Allowed: YES`). To test the actual sideloaded **Allow restricted settings** behavior on Android 13–16+:

1. Uninstall the ADB-installed build:
   ```zsh
   adb uninstall com.example.onetap
   ```
2. Build the debug APK and push it to Downloads:
   ```zsh
   ./gradlew assembleDebug
   adb push app/build/outputs/apk/debug/app-debug.apk /sdcard/Download/OneTap-debug.apk
   ```
3. Install `OneTap-debug.apk` from the device's **Files** app or **Chrome**, then open **OneTap** and follow the two-step unlock flow.
