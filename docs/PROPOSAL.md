# Job Application / Client Proposal — One-Tap Accessibility Activation (Android 16+)

## Can This Exact Workflow Be Achieved on Android 16+?

**No — not as a single-APK download from a private web URL on standard, non-rooted Android 16+ devices.**

Starting in Android 13 and reinforced in Android 15 and 16 via **Restricted Settings** (`AppOpsManager.OP_ACCESS_RESTRICTED_SETTINGS`) and **Enhanced Confirmation Mode (ECM)** (`EnhancedConfirmationManager` / `EnhancedConfirmationService`), Android enforces an OS-level security block on APKs installed from untrusted/non-store sources (such as a browser download from a private server URL):

- **Accessibility Services are locked by default** for sideloaded APKs. Attempting to toggle the service displays *"Restricted setting: For your security, this setting is currently unavailable."*
- **No self-elevation or `PackageInstaller` bypass exists:** A standalone APK cannot programmatically grant itself `ACCESS_RESTRICTED_SETTINGS`, and `PackageInstaller.SessionParams` has no public flag for non-privileged apps to bypass ECM (privileged silent/unrestricted installs require the system-level `INSTALL_PACKAGES` permission or enterprise Device Owner provisioning).
- **Android 16 hardening:** Android 15/16 tightened ECM evaluation around installer provenance, closed historical session-spoofing loopholes, and added call-time blocks on sensitive settings. On many Android 15/16 builds (and OEM skins like Xiaomi HyperOS and Samsung One UI with Auto Blocker), the **"Allow restricted settings"** option in **App Info** does not even appear until the user first taps the disabled Accessibility toggle to trigger the system block.

---

## Achievable Alternatives We Can Build

Depending on your distribution model, here are the three supported paths:

1. **Google Play Distribution (True One-Tap Accessibility Toggle)**
   - Apps installed from Google Play are treated as trusted-source installs and do **not** trigger Restricted Settings / ECM, allowing users to enable the Accessibility Service directly in Accessibility Settings (subject to Google Play's Accessibility Service policy review).
2. **Android Enterprise / MDM (Managed or Dedicated Devices)**
   - If the target devices are corporate, kiosk, or managed fleets, **Device Owner / Profile Owner** provisioning (via `DevicePolicyManager.setPermittedAccessibilityServices` / Android Management API) avoids consumer browser-sideloading restrictions.
3. **Guided Sideloading UX (If Private Server APK Distribution Is Mandatory)**
   - Keep direct APK distribution from your server URL, and build a streamlined onboarding flow in Kotlin/Java that:
     - Detects service state via `AccessibilityManager.getEnabledAccessibilityServiceList(...)`.
     - Deep-links directly to `Settings.ACTION_ACCESSIBILITY_SETTINGS` (with `ComponentName` fragment extras where supported) so the user triggers the restricted-setting prompt in one tap.
     - Deep-links to `Settings.ACTION_APPLICATION_DETAILS_SETTINGS` (`package:<appId>`) with clear OEM-aware instructions (e.g., Samsung One UI / HyperOS / Pixel) to enable **Allow restricted settings**, then returns them straight to the Accessibility toggle.

---

## Relevant Experience *(customize before sending)*

> `[Briefly list 1–2 Android projects where you implemented AccessibilityService, Settings deep-linking, PackageInstaller.Session self-updates, or enterprise/MDM deployments, and mention your Kotlin/Java and Android 13–16 experience.]`
