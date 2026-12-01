# Client Reply — Samsung Android 16 (`SM-A156L`) Screenshots

Hi,

Thank you for testing and sharing the screenshots!

As you can see in your second screenshot (**`OneTap Accessibility Service — Controlled by Restricted Setting`**), your Samsung device (`SM-A156L`, Android 16) is enforcing Android's OS-level **Restricted Settings** lock because the APK was installed via `com.google.android.packageinstaller` rather than Google Play.

To unlock and test the service on your Samsung device (the `⋮` menu in App info only appears *after* triggering the restriction):

1. In **Installed apps** (your 2nd screenshot), tap the greyed-out **`OneTap Accessibility Service`** row and tap **OK** on the *"Restricted setting"* popup.
2. Go back to **OneTap** and tap **2. Open App Info** — the **`⋮`** menu (top right) → **Allow restricted settings** will now appear. *(If it still doesn't appear on Samsung One UI, check **Settings → Security and privacy → Auto Blocker** and temporarily turn it off.)*
3. Tap **1. Open Accessibility Settings** → **Installed apps** → **`OneTap Accessibility Service`** and toggle it **ON**.

This confirms firsthand why a private-URL APK cannot skip **Allow restricted settings** on Android 16+. Please let me know if you'd like to proceed with **Google Play distribution** (true 1-tap toggle, no Restricted Settings), **Enterprise/MDM**, or this **Guided Sideloading UX**.

Best regards,  
Shweta
