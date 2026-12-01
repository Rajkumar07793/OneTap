# Android Accessibility — Complete Research & Architecture Notes

Reference notes compiled from AOSP research and real-device testing on Android 16 (`CPH2619`, Samsung `SM-A156L`) and Xiaomi (`M2010J19SI`).

---

## 1. How Accessibility State Is Stored & Observed

Accessibility activation state is **not** stored in app-local storage (`SharedPreferences` or app data). It is stored in Android's **system-protected `Settings.Secure` store** (managed by `system_server` under `/data/system/users/<userId>/settings_secure.xml`):

- **`enabled_accessibility_services`** — Colon-separated list of enabled service `ComponentName`s (e.g., `com.example.onetap/com.example.onetap.OneTapAccessibilityService`).
- **`accessibility_enabled`** — `"1"` or `"0"`.

### What an App Can and Cannot Do
- **Read / Observe state:** Allowed for normal apps via `AccessibilityManager.getEnabledAccessibilityServiceList(...)`, `AccessibilityManager.AccessibilityStateChangeListener` (only fires on 0 ↔ 1+ global service transitions), and `ContentObserver` on `Settings.Secure.getUriFor(Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)` (fires on any service toggle).
- **Turn OFF (`disableSelf()`):** Supported from API 24+ — an active `AccessibilityService` can call `disableSelf()` to turn itself OFF immediately.
- **Turn ON:** Blocked for normal apps — requires `WRITE_SECURE_SETTINGS` or user interaction in System Accessibility Settings.

---

## 2. How Android Identifies System Apps

`PackageManagerService` determines system status at boot based on **partition location** and **cryptographic signing**:

- **Read-Only OS Partitions:**
  - `/system/app`, `/vendor/app`, `/product/app` → `ApplicationInfo.FLAG_SYSTEM`
  - `/system/priv-app`, `/product/priv-app`, `/system_ext/priv-app` → `FLAG_SYSTEM` + `FLAG_PRIVILEGED`
  - Downloaded / sideloaded apps install into `/data/app` and never receive these flags.
- **Immutability & Verification:**
  - System partitions are read-only and verified at boot by **Android Verified Boot (dm-verity)**.
  - Normal apps cannot move themselves to `/system/priv-app`, spoof `FLAG_SYSTEM`, or obtain the OEM's private platform signing key.
  - `/etc/permissions/privapp-permissions-*.xml` is a read-only allowlist that only applies to apps already located on `/system/priv-app` (or equivalent privileged partitions).

---

## 3. How `WRITE_SECURE_SETTINGS` Works

`android.permission.WRITE_SECURE_SETTINGS` has `protectionLevel="signature|privileged|development"`:

- **Who can hold it:**
  1. **`signature`:** Apps signed with the device's OEM platform certificate.
  2. **`privileged`:** Apps in `/system/priv-app` allowlisted in `/etc/permissions/privapp-permissions-*.xml`.
  3. **`development` (ADB):** Granted manually from a connected PC via `adb shell pm grant <package> android.permission.WRITE_SECURE_SETTINGS`.
- **Enforcement:**
  - Calling `Settings.Secure.putString(...)` from a normal app (or running `pm grant` / `appops set` via `Runtime.getRuntime().exec()`) is rejected inside `system_server` (`SettingsProvider` / `AppOpsService`) with a **`SecurityException`**.
  - An unprivileged app cannot modify `system_server` or bypass this check on a non-rooted device.

---

## 4. How the System Accessibility Shortcut Works

- The floating **Accessibility button / shortcut** is owned and rendered by **Android SystemUI (`AccessibilityManagerService`)**, not the app.
- Once the user enables **Shortcut (Accessibility button)** in System Accessibility Settings, SystemUI toggles the service directly by adding/removing its `ComponentName` in `Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES`:
  - **Tap when OFF:** OS binds the service → `onServiceConnected()` fires.
  - **Tap when ON:** OS unbinds the service → `onDestroy()` fires.
- Apps cannot change the system shortcut icon image dynamically or trigger the shortcut programmatically.

---

## 5. Real-Device Android 13–16+ Findings (Sideloading)

1. **Google Play Protect Install Block (Observed on `CPH2619`, Android 16):**
   - Sideloading an APK with `BIND_ACCESSIBILITY_SERVICE` from Google Drive, Chrome, or Files triggers `PlayProtectDialogsActivity` (*"App blocked to protect your device"*), causing `PackageInstaller` to fail with `InstallFailed` / *"App not installed."*
2. **Restricted Settings / Enhanced Confirmation Mode (Observed on Samsung `SM-A156L`, Android 16):**
   - Sideloaded apps (`com.google.android.packageinstaller`) show `Controlled by Restricted Setting` in Accessibility Settings.
   - On Android 15/16, **⋮ → Allow restricted settings** in **App info** remains hidden until the user first taps the greyed-out Accessibility service to trigger the *"Restricted setting"* prompt (and on Samsung One UI, **Auto Blocker** may also need to be off).
3. **`AppOpsManager` Restriction on Android 16 (Observed on `CPH2619`, API 36):**
   - Calling `appOps.unsafeCheckOpNoThrow("android:access_restricted_settings", ...)` from a non-privileged app throws `SecurityException` on Android 16 (`AppOpsService.verifyIncomingOp` requires `MANAGE_APPOPS`, `GET_APP_OPS_STATS`, or `MANAGE_APP_OPS_MODES`). Wrap in `try/catch (SecurityException)` and treat as unknown/protected.
4. **OEM Confirmation Dialogs (Observed on Xiaomi `M2010J19SI`):**
   - Even when Restricted Settings is allowed (e.g., via ADB or Play Store), OEMs like Xiaomi MIUI/HyperOS still show a timed **"Danger"** confirmation dialog before enabling Accessibility.
5. **`DevicePolicyManager.setPermittedAccessibilityServices()` Rejection (Observed on `2afb64ab0721` / `M2010J19SI`):**
   - Calling `setPermittedAccessibilityServices()` without an active Device Owner / Profile Owner throws `SecurityException: No active admin ComponentInfo{...}` inside `system_server` (`DevicePolicyManagerService.getActiveAdminWithPolicyForUidLocked` / `setPermittedAccessibilityServices`). Basic Device Admin (`ACTION_ADD_DEVICE_ADMIN`) is not sufficient; **Device Owner** or **Profile Owner** enrollment is required.
6. **`Settings.Secure.putString()` Rejection (Observed on `2afb64ab0721` / `M2010J19SI`):**
   - Calling `Settings.Secure.putString(contentResolver, ENABLED_ACCESSIBILITY_SERVICES, ...)` throws `SecurityException: Permission denial: writing to settings requires:android.permission.WRITE_SECURE_SETTINGS` inside `system_server` (`SettingsProvider.enforceWritePermission` / `mutateSecureSetting`).
7. **Live System Inspection (`dumpsys` / `settings` / `appops` on `2afb64ab0721`):**
   - `dumpsys accessibility` exposes `installedServiceCount`, `Bound services`, `Enabled services`, `button target`, and `Registered clients`.
   - `settings list secure` tracks `accessibility_enabled`, `enabled_accessibility_services`, `accessibility_button_targets`, and `accessibility_shortcut_target_service`.
   - `dumpsys package com.example.onetap` confirms `pkgFlags=[ DEBUGGABLE HAS_CODE ALLOW_CLEAR_USER_DATA ]` (no `SYSTEM` or `PRIVILEGED` flag).

---

## 6. Rooted Devices

- **What it is:** A device with an unlocked bootloader and `root` (`uid 0`) access (e.g., Magisk), bypassing Android's app sandbox (voids warranty, breaks Play Integrity/banking apps, lowers security).
- **Capability:** A root-authorized process can write directly to `Settings.Secure`, update `AppOps`, or place APKs in `/system/priv-app`.
- **Limitation:** Standard consumer devices are not rooted, and an app cannot root a device.

---

## 7. Supported Production Distribution Paths

1. **Google Play Distribution (Single Manual Toggle):**
   - Trusted installer (`com.android.vending`) skips Play Protect sideload blocks and Restricted Settings.
   - Requires passing Google Play's **Accessibility Service Declaration** review.
   - Users still tap the Accessibility toggle once in System Settings (no zero-tap silent enablement).
2. **Android Enterprise / MDM (Managed Fleets):**
   - Corporate/kiosk devices enrolled as **Device Owner** (QR / Zero-Touch) deploy apps via **Managed Google Play** and whitelist services via `DevicePolicyManager.setPermittedAccessibilityServices()`.
3. **Guided Sideloading UX (Private URL Distribution):**
   - Deep-link users to Accessibility Settings → App Info → Accessibility Settings with OEM-specific instructions (as implemented in `OneTap`).

---

## 8. Verified Capabilities & Play Compliance Summary

- **Capabilities When Enabled:**
  - `performGlobalAction(...)` (Notifications, Recents, Back, Home) and `dispatchGesture(...)` (requires `android:canPerformGestures="true"` in `accessibility_service_config.xml`).
  - Window-change monitoring via `TYPE_WINDOW_STATE_CHANGED` in `onAccessibilityEvent(...)`.
- **Google Play Compliance & Alternatives:**
  - Non-disability apps using `AccessibilityService` must display an in-app **Prominent Disclosure** with affirmative consent before opening System Settings, and pass Play Console's Accessibility Declaration + demo video review (autonomous AI/UI-driving agents are prohibited).
  - Where full `AccessibilityService` is unnecessary, prefer policy-friendly APIs: `AutofillService`, `UsageStatsManager`, `CompanionDeviceManager`, or `NotificationListenerService` (see [PRODUCT_PLAYBOOK.md](PRODUCT_PLAYBOOK.md)).
