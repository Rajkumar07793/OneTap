package com.example.onetap

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.View
import android.view.accessibility.AccessibilityManager
import android.view.autofill.AutofillManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class MainActivity : AppCompatActivity() {

    private lateinit var heroIcon: ImageView
    private lateinit var heroTitle: TextView
    private lateinit var heroSubtitle: TextView
    private lateinit var accessibilityPill: TextView
    private lateinit var restrictedPill: TextView
    private lateinit var installSourceValue: TextView
    private lateinit var deviceValue: TextView
    private lateinit var instructionsText: TextView
    private lateinit var openAccessibilityButton: MaterialButton
    private lateinit var openAppInfoButton: MaterialButton
    private lateinit var testDpmButton: MaterialButton
    private lateinit var testSecureSettingsButton: MaterialButton
    private lateinit var testShellCommandButton: MaterialButton
    private lateinit var listServicesButton: MaterialButton
    private lateinit var activateDeviceAdminButton: MaterialButton
    private lateinit var showEventsButton: MaterialButton
    private lateinit var usageAccessButton: MaterialButton
    private lateinit var foregroundAppsButton: MaterialButton
    private lateinit var autofillServiceButton: MaterialButton
    private lateinit var actionNotificationsButton: MaterialButton
    private lateinit var actionRecentsButton: MaterialButton
    private lateinit var actionGestureButton: MaterialButton
    private lateinit var dpmResultText: TextView

    private val accessibilityStateListener =
        AccessibilityManager.AccessibilityStateChangeListener {
            runOnUiThread { refreshOnboardingState() }
        }

    private val enabledServicesObserver =
        object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                refreshOnboardingState()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val container = findViewById<LinearLayout>(R.id.contentContainer)
        val basePadding = resources.displayMetrics.density.let { (20 * it).toInt() }
        ViewCompat.setOnApplyWindowInsetsListener(container) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                basePadding + bars.left,
                basePadding + bars.top,
                basePadding + bars.right,
                basePadding + bars.bottom
            )
            insets
        }

        heroIcon = findViewById(R.id.heroIcon)
        heroTitle = findViewById(R.id.heroTitle)
        heroSubtitle = findViewById(R.id.heroSubtitle)
        accessibilityPill = findViewById(R.id.accessibilityPill)
        restrictedPill = findViewById(R.id.restrictedPill)
        installSourceValue = findViewById(R.id.installSourceValue)
        deviceValue = findViewById(R.id.deviceValue)
        instructionsText = findViewById(R.id.instructionsText)
        openAccessibilityButton = findViewById(R.id.openAccessibilityButton)
        openAppInfoButton = findViewById(R.id.openAppInfoButton)
        testDpmButton = findViewById(R.id.testDpmButton)
        testSecureSettingsButton = findViewById(R.id.testSecureSettingsButton)
        testShellCommandButton = findViewById(R.id.testShellCommandButton)
        listServicesButton = findViewById(R.id.listServicesButton)
        activateDeviceAdminButton = findViewById(R.id.activateDeviceAdminButton)
        showEventsButton = findViewById(R.id.showEventsButton)
        usageAccessButton = findViewById(R.id.usageAccessButton)
        foregroundAppsButton = findViewById(R.id.foregroundAppsButton)
        autofillServiceButton = findViewById(R.id.autofillServiceButton)
        actionNotificationsButton = findViewById(R.id.actionNotificationsButton)
        actionRecentsButton = findViewById(R.id.actionRecentsButton)
        actionGestureButton = findViewById(R.id.actionGestureButton)
        dpmResultText = findViewById(R.id.dpmResultText)

        openAccessibilityButton.setOnClickListener {
            val isEnabled = AccessibilityOnboardingHelper.isAccessibilityServiceEnabled(
                this,
                OneTapAccessibilityService::class.java
            )
            if (isEnabled && OneTapAccessibilityService.requestDisable()) {
                refreshOnboardingState()
            } else {
                showProminentDisclosureAndOpenSettings()
            }
        }

        openAppInfoButton.setOnClickListener {
            startActivity(AccessibilityOnboardingHelper.createAppInfoIntent(this))
        }

        testDpmButton.setOnClickListener {
            testDevicePolicyManager()
        }

        testSecureSettingsButton.setOnClickListener {
            testWriteSecureSettings()
        }

        testShellCommandButton.setOnClickListener {
            testShellPmGrant()
        }

        listServicesButton.setOnClickListener {
            listEnabledAccessibilityServices()
        }

        activateDeviceAdminButton.setOnClickListener {
            requestBasicDeviceAdmin()
        }

        showEventsButton.setOnClickListener {
            showRecentWindowEvents()
        }

        usageAccessButton.setOnClickListener {
            startActivity(UsageStatsHelper.createUsageAccessIntent(this))
        }

        foregroundAppsButton.setOnClickListener {
            showUsageStatsForegroundApps()
        }

        autofillServiceButton.setOnClickListener {
            requestSetAutofillService()
        }

        actionNotificationsButton.setOnClickListener {
            val ok = OneTapAccessibilityService.performAction(
                AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS
            )
            showDiagOutput("GLOBAL_ACTION_NOTIFICATIONS -> $ok")
        }

        actionRecentsButton.setOnClickListener {
            val ok = OneTapAccessibilityService.performAction(
                AccessibilityService.GLOBAL_ACTION_RECENTS
            )
            showDiagOutput("GLOBAL_ACTION_RECENTS -> $ok")
        }

        actionGestureButton.setOnClickListener {
            val dispatched = OneTapAccessibilityService.performScrollGesture { completed ->
                runOnUiThread {
                    showDiagOutput("Swipe Up gesture completed=$completed")
                }
            }
            if (!dispatched) {
                showDiagOutput("Swipe Up gesture failed to dispatch")
            }
        }
    }

    private fun testDevicePolicyManager() {
        val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val adminComponent = ComponentName(this, OneTapDeviceAdminReceiver::class.java)
        val isDeviceOwner = dpm.isDeviceOwnerApp(packageName)
        val isProfileOwner = dpm.isProfileOwnerApp(packageName)
        val isAdminActive = dpm.isAdminActive(adminComponent)

        val output = try {
            val allowed = dpm.setPermittedAccessibilityServices(
                adminComponent,
                listOf("com.example.onetap")
            )
            "DeviceOwner=$isDeviceOwner, ProfileOwner=$isProfileOwner, AdminActive=$isAdminActive\n" +
                "Result: setPermittedAccessibilityServices() returned $allowed"
        } catch (e: Exception) {
            Log.e("OneTapDPM", "setPermittedAccessibilityServices failed", e)
            "DeviceOwner=$isDeviceOwner, ProfileOwner=$isProfileOwner, AdminActive=$isAdminActive\n" +
                "Exception: ${e.javaClass.simpleName}: ${e.message}"
        }

        dpmResultText.visibility = View.VISIBLE
        dpmResultText.text = output
    }

    private fun testWriteSecureSettings() {
        val component = ComponentName(this, OneTapAccessibilityService::class.java).flattenToString()
        val output = try {
            val wrote = Settings.Secure.putString(
                contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                component
            )
            "Settings.Secure.putString() returned $wrote"
        } catch (e: Exception) {
            Log.e("OneTapDiag", "Settings.Secure.putString failed", e)
            "Exception: ${e.javaClass.simpleName}: ${e.message}"
        }
        showDiagOutput(output)
    }

    private fun testShellPmGrant() {
        val output = try {
            val process = Runtime.getRuntime().exec(
                arrayOf("pm", "grant", packageName, "android.permission.WRITE_SECURE_SETTINGS")
            )
            val errLines = process.errorStream.bufferedReader().readLines()
            val err = errLines.take(5).joinToString("\n") +
                if (errLines.size > 5) "\n... (${errLines.size - 5} more lines in logcat)" else ""
            val out = process.inputStream.bufferedReader().readText().trim()
            val code = process.waitFor()
            "exitCode=$code\nstdout=${out.ifEmpty { "<empty>" }}\nstderr=${err.ifEmpty { "<empty>" }}"
        } catch (e: Exception) {
            Log.e("OneTapDiag", "Runtime.exec(pm grant) failed", e)
            "Exception: ${e.javaClass.simpleName}: ${e.message}"
        }
        showDiagOutput(output)
    }

    private fun listEnabledAccessibilityServices() {
        val am = getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        val enabled = am?.getEnabledAccessibilityServiceList(
            AccessibilityServiceInfo.FEEDBACK_ALL_MASK
        ).orEmpty()
        val rawSetting = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: "<null>"
        val listText = if (enabled.isEmpty()) {
            "None"
        } else {
            enabled.joinToString("\n") { "- ${it.id} (flags=${it.flags})" }
        }
        showDiagOutput("ENABLED_ACCESSIBILITY_SERVICES:\n$rawSetting\n\nActive (${enabled.size}):\n$listText")
    }

    private fun showDiagOutput(text: String) {
        dpmResultText.visibility = View.VISIBLE
        dpmResultText.text = text
    }

    private fun showProminentDisclosureAndOpenSettings() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Accessibility Service Disclosure")
            .setMessage(
                "OneTap uses Android's AccessibilityService API only to:\n\n" +
                    "• Show live Accessibility activation status and recent window-change events locally on your device.\n" +
                    "• Perform demo actions (Notifications, Recents, Swipe Up) when you tap those buttons.\n\n" +
                    "No keystrokes, passwords, or personal screen data are collected, stored, or shared."
            )
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Agree & Continue") { _, _ ->
                startActivity(
                    AccessibilityOnboardingHelper.createAccessibilitySettingsIntent(
                        this,
                        OneTapAccessibilityService::class.java
                    )
                )
            }
            .show()
    }

    private fun requestBasicDeviceAdmin() {
        val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val adminComponent = ComponentName(this, OneTapDeviceAdminReceiver::class.java)
        if (dpm.isAdminActive(adminComponent)) {
            showDiagOutput(
                "Basic Device Admin is already ACTIVE.\n" +
                    "DeviceOwner=${dpm.isDeviceOwnerApp(packageName)}\n" +
                    "Now tap '3. Test DevicePolicyManager (DPC)' to see it still requires Device Owner."
            )
            return
        }
        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Demo: activates basic Device Admin to compare against Device Owner."
            )
        }
        startActivity(intent)
    }

    private fun showRecentWindowEvents() {
        val events = OneTapAccessibilityService.getRecentEvents()
        val body = if (events.isEmpty()) {
            "No window events recorded yet.\nEnable OneTap Accessibility Service and switch screens."
        } else {
            events.joinToString("\n")
        }
        showDiagOutput("Recent Window Events (${events.size}):\n$body")
    }

    private fun showUsageStatsForegroundApps() {
        if (!UsageStatsHelper.hasUsageStatsPermission(this)) {
            showDiagOutput(
                "PACKAGE_USAGE_STATS is not granted.\n" +
                    "Tap 'Usage Access' to enable it (no Accessibility or Restricted Settings required)."
            )
            return
        }
        val apps = UsageStatsHelper.getRecentForegroundApps(this)
        val body = if (apps.isEmpty()) {
            "No foreground app transitions in the last 15 minutes."
        } else {
            apps.joinToString("\n")
        }
        showDiagOutput("Foreground Apps via UsageStatsManager (${apps.size}):\n$body")
    }

    private fun requestSetAutofillService() {
        val afm = getSystemService(AutofillManager::class.java)
        if (afm != null && afm.hasEnabledAutofillServices()) {
            afm.disableAutofillServices()
            showDiagOutput("OneTap AutofillService disabled.")
            refreshOnboardingState()
            return
        }
        val intent = Intent(Settings.ACTION_REQUEST_SET_AUTOFILL_SERVICE).apply {
            data = Uri.fromParts("package", packageName, null)
        }
        startActivity(intent)
    }

    override fun onResume() {
        super.onResume()
        val am = getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        am?.addAccessibilityStateChangeListener(accessibilityStateListener)
        contentResolver.registerContentObserver(
            Settings.Secure.getUriFor(Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES),
            false,
            enabledServicesObserver
        )
        refreshOnboardingState()
    }

    override fun onPause() {
        val am = getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        am?.removeAccessibilityStateChangeListener(accessibilityStateListener)
        contentResolver.unregisterContentObserver(enabledServicesObserver)
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            refreshOnboardingState()
        }
    }

    private fun refreshOnboardingState() {
        val status = AccessibilityOnboardingHelper.getStatus(
            this,
            OneTapAccessibilityService::class.java
        )

        if (status.isAccessibilityEnabled) {
            heroTitle.text = "Accessibility Active"
            heroSubtitle.text = "OneTap Accessibility Service is running."
            heroIcon.setImageResource(R.drawable.ic_check)
            applyTint(heroIcon, R.color.status_active_bg, R.color.status_active_fg)
            applyPill(accessibilityPill, "ENABLED", R.color.status_active_bg, R.color.status_active_fg)
        } else {
            heroTitle.text = "Setup Required"
            heroSubtitle.text = "Enable Accessibility using the guided steps below."
            heroIcon.setImageResource(R.drawable.ic_lock)
            applyTint(heroIcon, R.color.status_warn_bg, R.color.status_warn_fg)
            applyPill(accessibilityPill, "DISABLED", R.color.status_warn_bg, R.color.status_warn_fg)
        }

        when (status.isRestrictedSettingsAllowed) {
            true -> applyPill(restrictedPill, "ALLOWED", R.color.status_active_bg, R.color.status_active_fg)
            false -> applyPill(restrictedPill, "LOCKED", R.color.status_warn_bg, R.color.status_warn_fg)
            null -> applyPill(restrictedPill, "PROTECTED (API 36)", R.color.status_info_bg, R.color.status_info_fg)
        }

        installSourceValue.text = when (status.installingPackageName) {
            "com.android.vending" -> "Google Play"
            null -> "Unknown / ADB"
            else -> status.installingPackageName
        }
        deviceValue.text = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) • ${Build.MODEL}"

        instructionsText.text = when {
            status.isAccessibilityEnabled ->
                "All set. OneTap Accessibility Service is active and ready."
            status.isRestrictedSettingsAllowed == true || status.isStoreInstalled ->
                "Restricted settings are already unlocked (or store-installed). Tap '1. Open Accessibility Settings' and toggle OneTap ON."
            else ->
                AccessibilityOnboardingHelper.buildOemGuidance()
        }

        openAppInfoButton.isEnabled =
            !status.isAccessibilityEnabled && status.isRestrictedSettingsAllowed != true
        openAccessibilityButton.isEnabled = true
        openAccessibilityButton.text = if (status.isAccessibilityEnabled) {
            "Disable Accessibility Service"
        } else {
            "1. Open Accessibility Settings"
        }
        actionNotificationsButton.isEnabled = status.isAccessibilityEnabled
        actionRecentsButton.isEnabled = status.isAccessibilityEnabled
        actionGestureButton.isEnabled = status.isAccessibilityEnabled

        val afm = getSystemService(AutofillManager::class.java)
        autofillServiceButton.text = if (afm?.hasEnabledAutofillServices() == true) {
            "Disable Autofill"
        } else {
            "Set Autofill"
        }
    }

    private fun applyPill(view: TextView, label: String, bgRes: Int, fgRes: Int) {
        view.text = label
        view.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, bgRes))
        view.setTextColor(ContextCompat.getColor(this, fgRes))
    }

    private fun applyTint(view: ImageView, bgRes: Int, fgRes: Int) {
        view.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, bgRes))
        view.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(this, fgRes))
    }
}
