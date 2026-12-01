# Reusable Prompt & Client Templates — Android Accessibility Projects

---

## 1. AI / Antigravity Prompt Template (For Future Projects)

Use this prompt when evaluating a new Android Accessibility / Sideloading client requirement:

```text
Evaluate this Android Accessibility requirement against Android 13–16+ platform rules:
[Paste client job description / requirements here]

Please verify and answer:
1. Is the requested installation + Accessibility activation flow possible on standard, non-rooted Android 16+ devices?
2. Which OS gates apply? (Google Play Protect sideload blocking, Restricted Settings / Enhanced Confirmation Mode, AppOpsManager restrictions on API 36, OEM dialogs like Samsung Auto Blocker / Xiaomi HyperOS).
3. Which supported path fits best?
   - Google Play Distribution (single manual toggle in Accessibility Settings, subject to Accessibility policy review)
   - Android Enterprise / MDM (Device Owner / DevicePolicyManager)
   - Guided Sideloading UX (deep links to Accessibility Settings + App Info + OEM-aware instructions + disableSelf() for turning OFF)
4. Draft a concise, transparent client response explaining what is and isn't possible, and recommend the best supported alternative.
```

---

## 2. Client Feasibility & Discovery Reply Template

Use this template when a client asks for **automatic / zero-step / bypass-restricted-settings Accessibility activation** on Android 13–16+:

```text
Hi [Client Name],

Thank you for sharing the requirements for [Project Name]. Before we proceed, I want to be transparent about an important Android platform rule for Accessibility Services on Android 13–16+:

- **No Automatic / Zero-Step Activation:** On standard, non-rooted Android devices, an app cannot silently enable its own Accessibility Service or bypass Android's System Accessibility Settings. Only rooted devices or OEM system-signed firmware can do that.
- **Sideloaded APK Restrictions (Private URL / Drive):** APKs installed outside Google Play trigger **Google Play Protect** install warnings/blocks and **Restricted Settings / Enhanced Confirmation Mode**, which require the user to manually unlock **App Info → Allow restricted settings** before Accessibility can be toggled ON.

**Supported Ways We Can Build This:**
1. **Google Play Distribution (Recommended for Consumer Apps):** Eliminates Play Protect sideload blocks and the "Allow restricted settings" step, leaving a single manual toggle in Accessibility Settings (requires Google Play Accessibility policy approval).
2. **Android Enterprise / MDM (For Managed / Kiosk Fleets):** Uses Device Owner provisioning (`DevicePolicyManager`) for managed corporate devices.
3. **Guided Sideloading UX (If Private URL Distribution Is Mandatory):** Keeps direct APK distribution with an in-app guided onboarding flow (deep links to Accessibility Settings & App Info, live status detection, and OEM-specific instructions).

Please let me know which distribution approach fits your use case, and I'd be happy to share a PoC or architecture plan.

Best regards,
[Your Name]
```

---

## 3. Knowledge Base Update Prompt Template

Use this prompt at the end of a research or debugging session to update `docs/ANDROID_ACCESSIBILITY_NOTES.md` (or any project knowledge doc) with new verified findings:

```text
Update @docs/ANDROID_ACCESSIBILITY_NOTES.md to incorporate all new technical findings, AOSP/OS behaviors, and real-device test results verified in this conversation (keep existing accurate notes, avoid duplicates, and clearly separate verified facts, device-specific observations, and supported production paths).
```
