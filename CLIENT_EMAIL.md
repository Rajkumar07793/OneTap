# Client Email — OneTap PoC APK & Android 16+ Feasibility

**Subject:** One-Tap Accessibility Activation (Android 16+) — Feasibility & Test APK

Hi,

Thank you for sharing the requirements for the **One-Tap Accessibility Activation** project. Before we move into full development, I built a small proof-of-concept (PoC) app (**OneTap**) and tested it directly on Android 16 so you can see the exact platform behavior firsthand.

### Test APK (Google Drive)
You can download and test the PoC APK on your Android 16+ device here:  
**APK Link:** https://drive.google.com/file/d/1m0sPeYVPu3crelFh7PNcazhiX4MACBxx/view?usp=sharing

> **How to install the test APK (PoC testing only):**  
> When you tap the Drive APK, Google Play Protect will likely block installation (*"App blocked to protect your device"*), which demonstrates the first OS hurdle for private-URL Accessibility APKs. To proceed with testing the app UI:
> 1. Open **Google Play Store** → tap your **Profile icon** (top right) → **Play Protect** → **⚙️ (Settings)**.
> 2. Temporarily turn off **Scan apps with Play Protect**.
> 3. Install `OneTap-release.apk` from Drive/Files, then turn **Scan apps with Play Protect** back on afterward.
> *(Alternatively, if you prefer to test without changing device settings, I can share it via a private **Google Play Internal Testing** link.)*
>
> **How to enable Accessibility in the PoC (Android 13–16+):**
> 1. Open **OneTap** → tap **1. Open Accessibility Settings** → go to **Downloaded apps** (if shown) → tap **OneTap Accessibility Service** (this triggers the *"Restricted setting"* prompt, which is required on Android 15/16 before the unlock option appears).
> 2. Return to **OneTap** → tap **2. Open App Info (Allow Restricted Settings)** → tap **⋮** (top right, or scroll to the bottom on some phones) → **Allow restricted settings** and confirm your PIN/biometric.
> 3. Tap **1. Open Accessibility Settings** → **Downloaded apps** → **OneTap Accessibility Service** → toggle **OneTap Accessibility Service** ON.
> 4. *(Optional)* On the same screen, toggle **Shortcut (Accessibility button)** ON to add the floating Accessibility button — tapping it will toggle the service ON/OFF with instant `Toast` feedback and live UI updates.

### What You Will Observe When Testing
When installing and running a sideloaded APK (downloaded from a browser/Drive/URL rather than Google Play) on Android 16+:

1. **Google Play Protect Install Warning:**  
   Because the APK declares `BIND_ACCESSIBILITY_SERVICE` and is installed outside Google Play, Play Protect may block or warn during installation (*"App blocked to protect your device"*).
2. **Restricted Settings / Enhanced Confirmation Mode (Android 13–16+):**  
   Once installed, Android locks the Accessibility Service toggle by default for sideloaded apps. Tapping the toggle in **Accessibility Settings** displays *"Restricted setting: For your security, this setting is currently unavailable"* until the user manually opens **App Info → ⋮ (or bottom menu) → Allow restricted settings** and authenticates with their PIN/biometric.
3. **No Programmatic Bypass:**  
   On standard, non-rooted Android 16+ devices, there is no supported API or manifest flag for a standalone APK to skip **Allow restricted settings** or auto-enable Accessibility in a single tap.

### How the PoC Handles This (Guided Onboarding)
Inside the **OneTap** test app, I implemented the closest compliant UX for sideloaded builds:
- Live detection of **Accessibility Service** state, **Install Source**, and **Device/OS** info.
- One-tap deep links to **Accessibility Settings** and **App Info** with OEM-specific instructions (Standard Android, Samsung One UI, Xiaomi MIUI/HyperOS).

### Recommended Paths Forward
Depending on your target users and distribution model, we can proceed with any of the following supported options:
1. **Google Play Distribution:** Eliminates the sideloaded Restricted Settings lock so users can enable Accessibility directly (subject to Google Play's Accessibility Service policy review).
2. **Enterprise / MDM (Managed Devices):** Uses Android Enterprise (`DevicePolicyManager`) for managed corporate or kiosk fleets.
3. **Guided Sideloading UX + Website Download Guide (If Private URL Distribution Is Mandatory):** Keeps direct APK distribution from your server with a polished step-by-step onboarding flow inside the app (like the attached PoC) paired with clear visual setup instructions on your download webpage (covering *Install unknown apps* and *Allow restricted settings*). *(Note: Because Play Protect may still warn or block sideloaded Accessibility APKs on some devices, Google Play or MDM remains the smoothest option for non-technical users.)*

Please try the APK on your device and let me know which direction works best for your product.

**Best regards,  
Shweta**
