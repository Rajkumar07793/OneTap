package com.example.onetap

import android.content.Context
import android.content.res.ColorStateList
import android.database.ContentObserver
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton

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

        openAccessibilityButton.setOnClickListener {
            val isEnabled = AccessibilityOnboardingHelper.isAccessibilityServiceEnabled(
                this,
                OneTapAccessibilityService::class.java
            )
            if (isEnabled && OneTapAccessibilityService.requestDisable()) {
                refreshOnboardingState()
            } else {
                startActivity(
                    AccessibilityOnboardingHelper.createAccessibilitySettingsIntent(
                        this,
                        OneTapAccessibilityService::class.java
                    )
                )
            }
        }

        openAppInfoButton.setOnClickListener {
            startActivity(AccessibilityOnboardingHelper.createAppInfoIntent(this))
        }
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
            heroIcon.setImageResource(android.R.drawable.checkbox_on_background)
            applyTint(heroIcon, R.color.status_active_bg, R.color.status_active_fg)
            applyPill(accessibilityPill, "ENABLED", R.color.status_active_bg, R.color.status_active_fg)
        } else {
            heroTitle.text = "Setup Required"
            heroSubtitle.text = "Enable Accessibility using the guided steps below."
            heroIcon.setImageResource(android.R.drawable.ic_lock_idle_lock)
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
