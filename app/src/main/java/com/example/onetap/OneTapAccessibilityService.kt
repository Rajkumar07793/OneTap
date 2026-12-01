package com.example.onetap

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import java.lang.ref.WeakReference

/**
 * Minimal AccessibilityService placeholder for guided activation, status verification,
 * immediate ON/OFF Toast feedback, and in-app self-disable via [disableSelf].
 */
class OneTapAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instanceRef = WeakReference(this)
        Toast.makeText(applicationContext, "OneTap Accessibility: ON", Toast.LENGTH_SHORT).show()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Handle accessibility events for the app's legitimate accessibility feature.
    }

    override fun onInterrupt() {
        // Handle service interruption.
    }

    override fun onDestroy() {
        instanceRef?.clear()
        instanceRef = null
        Toast.makeText(applicationContext, "OneTap Accessibility: OFF", Toast.LENGTH_SHORT).show()
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var instanceRef: WeakReference<OneTapAccessibilityService>? = null

        /**
         * Disables this AccessibilityService immediately if currently connected.
         * Returns true if the disable call was dispatched, false otherwise.
         */
        fun requestDisable(): Boolean {
            val service = instanceRef?.get() ?: return false
            service.disableSelf()
            return true
        }
    }
}
