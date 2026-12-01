# OneTap — Product & Architecture Playbook

Comprehensive guide for building, complying, and shipping Android Accessibility or alternative-API products across Google Play, Enterprise/MDM, and OEMs.

---

## 1. Google Play Accessibility Review Checklist

Google Play strictly regulates `AccessibilityService` usage under its **Accessibility API** policy:

### A. Classification (`isAccessibilityTool`)
- **Primary Disability / Assistive Tools (`android:isAccessibilityTool="true"`):** For apps whose core purpose is assisting users with disabilities (screen readers, switch access, voice control). Exempt from non-accessibility prominent disclosure, but requires manual Google Play verification + demo video.
- **Utility / Automation / Non-Disability Tools:** Cannot set `isAccessibilityTool="true"`. Must satisfy all Prominent Disclosure and scope rules below.

### B. In-App Prominent Disclosure (Mandatory for Non-Accessibility Tools)
- Must appear **inside the app** (not only in Play Store text or a web privacy policy).
- Must appear **before** opening System Accessibility Settings or collecting any data.
- Must clearly state:
  1. **Why** `AccessibilityService` is needed.
  2. **What data** is accessed, collected, or shared (and what is *not* collected).
- Must require **affirmative user consent** (e.g., tapping **Agree / Continue**) before launching `Settings.ACTION_ACCESSIBILITY_SETTINGS`.

### C. Play Console & Functional Rules
- **App Content → Accessibility Declaration:** Explain the feature and upload a short **demo video** showing the prominent disclosure, user consent, Accessibility toggle, and the feature working.
- **Store Listing Alignment:** Explicitly mention Accessibility API usage and its purpose in the Play Store description.
- **Strict Prohibitions:** Autonomous AI/LLM agents that read screens and drive arbitrary UI flows, autonomous purchasing/messaging, and remote call audio recording are **prohibited**. Only deterministic, user-defined rule-based automation is permitted for non-accessibility utilities.
- **Minimal Config:** Only request the `accessibilityEventTypes` and `accessibilityFlags` actually required in `accessibility_service_config.xml`.

---

## 2. Lighter, Policy-Friendly Alternatives to `AccessibilityService`

Before committing to `AccessibilityService`, check whether a dedicated Android API solves the client's real requirement with far less friction:

| Use Case | Legacy / High-Risk | Recommended Android API | Permission / Setup |
| :--- | :--- | :--- | :--- |
| **Password / Form Autofill** | `AccessibilityService` node scraping | **`AutofillService`** | Manifest service declaration (native autofill UX) |
| **App Blocking / Screen Time** | `AccessibilityService` window events | **`UsageStatsManager`** + Foreground Service | `PACKAGE_USAGE_STATS` (user opt-in in Usage Access) |
| **Peripheral / Watch Pairing** | `AccessibilityService` dialog clicks | **`CompanionDeviceManager`** | Companion device profile / BLE |
| **Notification Reading** | `AccessibilityService` toast/UI text | **`NotificationListenerService`** | Notification Access setting |

---

## 3. OEM Deep Links & Edge Cases (Android 15/16)

| OEM / Skin | Navigation Path to Service | Key Quirks Observed / Known |
| :--- | :--- | :--- |
| **Google Pixel / AOSP** | Accessibility → Downloaded apps → Service | `⋮ → Allow restricted settings` in App info appears **only after** tapping the greyed-out service first. |
| **Samsung One UI (7/8)** | Accessibility → **Installed apps** → Service | Shows `Controlled by Restricted Setting`. **Auto Blocker** (`Security and privacy → Auto Blocker`) can block sideloaded installs/permissions; `Allow restricted settings` may be in `⋮` or at the bottom of App info. |
| **Oppo / OnePlus (ColorOS / OxygenOS 16)** | Accessibility → **Downloaded apps** → Service | `⋮` in App info is hidden until triggered; **AppOps** `android:access_restricted_settings` throws `SecurityException` on API 36 for non-privileged callers; supports **Shortcut (Accessibility button)** toggle. |
| **Xiaomi (MIUI / HyperOS)** | Accessibility → Downloaded apps → Service | Shows a timed **"Danger"** confirmation dialog even when Restricted Settings is allowed; `Allow restricted settings` is often at the bottom of App info rather than `⋮`. |

---

## 4. Android Enterprise / MDM Provisioning Guide

For **company-owned, kiosk, or dedicated fleets** (not consumer web downloads):

1. **Device Owner Enrollment (QR / Zero-Touch):**
   - Factory-reset device → tap welcome screen 6 times → scan EMM provisioning QR code (or use Zero-Touch Enrollment).
   - Device installs the EMM Device Policy Controller (DPC) as **Device Owner** and pulls cloud policies.
2. **Whitelisting Accessibility Services:**
   - **Android Management API (JSON Policy):**
     ```json
     {
       "permittedAccessibilityServices": {
         "packageNames": ["com.example.onetap"]
       }
     }
     ```
   - **Custom DPC (`DevicePolicyManager`):**
     `dpm.setPermittedAccessibilityServices(adminComponent, listOf("com.example.onetap"))`
3. **Key Benefit & Limit:**
   - Apps deploy via **Managed Google Play**, bypassing consumer browser-sideloading restrictions (`Play Protect` sideload blocks and `Restricted Settings`).
   - Whitelisting *permits* the service; silent auto-enabling without user action still depends on OEM/system-level extensions.
