package com.example.onetap

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.AppOpsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityManager

/**
 * Helper for inspecting Accessibility Service state, Restricted Settings (AppOps) status,
 * install provenance, and building deep-link Intents for guided sideloaded onboarding.
 */
object AccessibilityOnboardingHelper {

    private const val OPSTR_ACCESS_RESTRICTED_SETTINGS = "android:access_restricted_settings"
    private const val EXTRA_FRAGMENT_ARG_KEY = ":settings:fragment_args_key"
    private const val EXTRA_SHOW_FRAGMENT_ARGS = ":settings:show_fragment_args"
    private const val PLAY_STORE_PACKAGE = "com.android.vending"

    data class OnboardingStatus(
        val isAccessibilityEnabled: Boolean,
        val isRestrictedSettingsAllowed: Boolean?,
        val installingPackageName: String?,
        val isStoreInstalled: Boolean
    )

    fun getStatus(
        context: Context,
        serviceClass: Class<out AccessibilityService>
    ): OnboardingStatus {
        val installingPkg = getInstallingPackageName(context)
        return OnboardingStatus(
            isAccessibilityEnabled = isAccessibilityServiceEnabled(context, serviceClass),
            isRestrictedSettingsAllowed = isRestrictedSettingsAllowed(context),
            installingPackageName = installingPkg,
            isStoreInstalled = installingPkg == PLAY_STORE_PACKAGE
        )
    }

    fun isAccessibilityServiceEnabled(
        context: Context,
        serviceClass: Class<out AccessibilityService>
    ): Boolean {
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
            ?: return false
        val target = ComponentName(context, serviceClass)
        val enabledServices = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        return enabledServices.any { info ->
            val serviceInfo = info.resolveInfo?.serviceInfo ?: return@any false
            ComponentName(serviceInfo.packageName, serviceInfo.name) == target
        }
    }

    /**
     * Returns true if allowed, false if restricted, or null if the OS blocks
     * non-privileged apps from reading this AppOp (observed on Android 16 / API 36).
     */
    fun isRestrictedSettingsAllowed(context: Context): Boolean? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return true
        }
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return null
        return try {
            val mode = appOps.unsafeCheckOpNoThrow(
                OPSTR_ACCESS_RESTRICTED_SETTINGS,
                context.applicationInfo.uid,
                context.packageName
            )
            mode == AppOpsManager.MODE_ALLOWED
        } catch (_: SecurityException) {
            null
        }
    }

    fun getInstallingPackageName(context: Context): String? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.packageManager.getInstallSourceInfo(context.packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getInstallerPackageName(context.packageName)
            }
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }

    /**
     * Deep-links to Accessibility Settings, passing the target service ComponentName
     * so supported Settings implementations highlight or open the service directly.
     */
    fun createAccessibilitySettingsIntent(
        context: Context,
        serviceClass: Class<out AccessibilityService>
    ): Intent {
        val component = ComponentName(context, serviceClass).flattenToString()
        val args = Bundle().apply {
            putString(EXTRA_FRAGMENT_ARG_KEY, component)
        }
        return Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            putExtra(EXTRA_FRAGMENT_ARG_KEY, component)
            putExtra(EXTRA_SHOW_FRAGMENT_ARGS, args)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /**
     * Deep-links to this app's System App Info page where the user can tap
     * "Allow restricted settings" (top-right ⋮ menu on AOSP, or bottom of App Info on some OEMs).
     */
    fun createAppInfoIntent(context: Context): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildOemGuidance(): String {
        val manufacturer = Build.MANUFACTURER.lowercase()
        return when {
            manufacturer.contains("samsung") ->
                "Samsung One UI:\n" +
                    "1. Open Accessibility Settings and tap OneTap (if blocked, tap OK to register the prompt).\n" +
                    "2. Open App Info -> tap ⋮ (or scroll to the bottom) -> 'Allow restricted settings'.\n" +
                    "3. If Auto Blocker is enabled in Security & privacy, it may also restrict sideloaded permissions."
            manufacturer.contains("xiaomi") || manufacturer.contains("redmi") || manufacturer.contains("poco") ->
                "Xiaomi MIUI / HyperOS:\n" +
                    "1. Open Accessibility Settings and tap OneTap first to trigger the Restricted Setting dialog.\n" +
                    "2. Open App Info -> look at the bottom of the screen (or ⋮ menu) -> 'Allow restricted settings'.\n" +
                    "3. Return to Accessibility Settings and toggle OneTap ON."
            else ->
                "Standard Android (13-16+):\n" +
                    "1. Open Accessibility Settings and tap OneTap (if greyed out, tap OK on the Restricted Setting dialog).\n" +
                    "2. Open App Info -> tap ⋮ (top-right) -> 'Allow restricted settings' and confirm PIN/biometrics.\n" +
                    "3. Return to Accessibility Settings and enable OneTap."
        }
    }
}
