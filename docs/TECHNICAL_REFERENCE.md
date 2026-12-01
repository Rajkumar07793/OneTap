# Android Restricted Settings & Enhanced Confirmation Mode — Technical Reference

> **Scope:** Purely explanatory technical reference for Android 13–16+ install-source provenance, Restricted Settings / Enhanced Confirmation Mode (ECM), OEM variations, AOSP components, and Android Enterprise (MDM/EMM) behavior.

---

## 1. How `getInstallSourceInfo()` Behaves Across Updates and Reinstalls

Introduced in Android 11 (API 30) to replace `getInstallerPackageName()`, `PackageManager.getInstallSourceInfo(String)` returns an `InstallSourceInfo` object with distinct provenance fields:

- **`getInstallingPackageName()`**: The package that performed the *most recent* install or update (e.g., `com.android.vending` for Google Play, or `com.google.android.packageinstaller` for manual APK installs). Returns `null` for ADB installs, pre-installed system apps never updated by a store, or if the original installer app was later uninstalled.
- **`getInitiatingPackageName()`**: The package that initiated the install request (e.g., a browser or file manager that downloaded the APK and handed it to the package installer).
- **`getOriginatingPackageName()`**: The upstream package on whose behalf the installation was requested (requires `INSTALL_PACKAGES`, typically privileged/system apps).
- **`getUpdateOwnerPackageName()`** *(API 34+)*: The package designated as the exclusive update owner when `PackageInstaller.SessionParams.setRequestUpdateOwnership` is used.

### Lifecycle Behavior

- **Same-store updates:** `getInstallingPackageName()` stays unchanged (e.g., remains `com.android.vending`).
- **Cross-installer updates (sideloading over a store install, or vice versa):** `getInstallingPackageName()` is overwritten by the *most recent* installer. Sideloading an APK update over a Play-installed app updates the install source to the manual installer/sideloaded origin.
- **Clean reinstall (after uninstall):** Uninstalling wipes the package's install metadata; a fresh install records the new installer.
- **Over-the-top reinstall (installing without uninstalling):** Treated by `PackageManager` as an update, so `getInstallingPackageName()` updates to the package that processed the reinstall.

---

## 2. OEM Skin Variations (Samsung One UI, Xiaomi MIUI / HyperOS)

OEMs layer additional controls or UI changes on top of AOSP Restricted Settings (Android 13+) and Enhanced Confirmation Mode (Android 15+):

- **Standard AOSP:** Blocking occurs via a *"Restricted setting. For your security, this setting is currently unavailable"* dialog when toggling Accessibility or Notification Listener access. Unlocking requires **Settings → Apps → [App] → ⋮ (top-right overflow menu) → Allow restricted settings** plus device PIN/biometric authentication.
- **Samsung One UI (6.0+):**
  - **Auto Blocker** (`Settings → Security and privacy → Auto Blocker`) adds an extra enforcement layer that blocks sideloaded APK installations from unauthorized sources and can interfere with restricted permissions unless disabled.
  - On newer One UI builds, the **Allow restricted settings** option may appear directly in the lower section of the **App Info** screen rather than exclusively in the 3-dot overflow menu.
- **Xiaomi MIUI / HyperOS:**
  - On several HyperOS builds, the top-right 3-dot menu is absent on the App Info screen; instead, **"Allow restricted settings"** appears as a button/toggle at the bottom of **App Info** (or under advanced app permissions), and often only becomes visible after the user first triggers the restriction dialog in Accessibility Settings.

---

## 3. Exact AOSP Source Files & Classes Involved

For auditing or inspecting how the platform enforces this behavior:

- **Enhanced Confirmation Mode (Android 15+ / `packages/modules/Permission`):**
  - `core/java/android/app/ecm/EnhancedConfirmationManager.java` — Public/system API (`android.app.ecm.EnhancedConfirmationManager`) that queries whether an app/setting is restricted and creates the restricted-setting confirmation intent (`createRestrictedSettingDialogIntent`).
  - `service/java/com/android/ecm/EnhancedConfirmationService.java` — System service in the Permission Mainline module that evaluates install provenance and enforces ECM state.
- **AppOps Enforcement (Android 13+):**
  - `AppOpsManager` (`OPSTR_ACCESS_RESTRICTED_SETTINGS` = `"android:access_restricted_settings"` / `OP_ACCESS_RESTRICTED_SETTINGS`) — Sideloaded apps from untrusted/non-store sources default to restricted mode (`MODE_IGNORED` / errored) for sensitive settings. Tapping **Allow restricted settings** flips this AppOp to `MODE_ALLOWED` after user authentication.

---

## 4. How Android Enterprise / Device Owner Provisioning Handles Accessibility

On corporate or dedicated fleets managed by an MDM/EMM (Device Owner or Profile Owner):

- **`DevicePolicyManager.setPermittedAccessibilityServices(ComponentName admin, List<String> packageNames)`** *(API 24+)* allows a Device Owner or Profile Owner to whitelist which non-system accessibility service packages are permitted on the device/profile (passing `null` clears the restriction; passing an empty list blocks all non-system services).
- In cloud EMM setups using the **Android Management API**, the equivalent policy field is `permittedAccessibilityServices.packageNames` in the device policy JSON.
- **Scope note:** `setPermittedAccessibilityServices` controls *which* accessibility services are permitted/allowed by enterprise policy (and managed enterprise provisioning avoids consumer browser-sideloading restrictions), but it does **not** silently toggle an arbitrary third-party accessibility service on without user or device-provisioning flow participation.

---

## 5. `PackageInstaller.SessionParams` & Android 16 ECM Hardening

- **`PackageInstaller.SessionParams.setPackageSource()`** *(API 33+)* accepts `PACKAGE_SOURCE_UNSPECIFIED`, `PACKAGE_SOURCE_STORE`, `PACKAGE_SOURCE_LOCAL_FILE`, `PACKAGE_SOURCE_DOWNLOADED_FILE`, and `PACKAGE_SOURCE_OTHER`.
- **No self-elevation or public bypass flag:** Non-privileged apps cannot use `SessionParams` to grant themselves `ACCESS_RESTRICTED_SETTINGS` (`OP_ACCESS_RESTRICTED_SETTINGS`) or bypass Enhanced Confirmation Mode for a direct single-APK web download. Privileged silent/unrestricted installs require `INSTALL_PACKAGES` (a signature/system-level permission) or an MDM/Device Owner context.
- **Android 15/16 ECM & Call Hardening:**
  - Android 15/16 tightens ECM evaluation using installer provenance and internal allowlists, closing historical session-based spoofing loopholes.
  - On Android 16, ECM also blocks sensitive permission/setting modifications (including Accessibility changes and install-unknown-apps toggles) during active phone calls to mitigate social-engineering attacks.
  - Legacy `Intent.ACTION_VIEW` (`application/vnd.android.package-archive`) installs from file managers can also cause the **Allow restricted settings** option in App Info to stay hidden until the user first taps the disabled Accessibility toggle to trigger the system block dialog.

