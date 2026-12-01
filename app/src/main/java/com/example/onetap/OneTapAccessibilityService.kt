package com.example.onetap

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import java.lang.ref.WeakReference
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * AccessibilityService demo supporting ON/OFF Toast feedback, self-disable,
 * global actions, gesture dispatch, and a recent window-event ring buffer.
 */
class OneTapAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instanceRef = WeakReference(this)
        Toast.makeText(applicationContext, "OneTap Accessibility: ON", Toast.LENGTH_SHORT).show()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        val cls = event.className?.toString()?.substringAfterLast('.') ?: ""
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        recordEvent("$time  $pkg ($cls)")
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
        private const val MAX_EVENTS = 8
        private val recentEvents = ArrayDeque<String>()

        @Volatile
        private var instanceRef: WeakReference<OneTapAccessibilityService>? = null

        private fun recordEvent(entry: String) {
            synchronized(recentEvents) {
                if (recentEvents.size >= MAX_EVENTS) {
                    recentEvents.removeFirst()
                }
                recentEvents.addLast(entry)
            }
        }

        fun getRecentEvents(): List<String> = synchronized(recentEvents) {
            recentEvents.toList().asReversed()
        }

        fun requestDisable(): Boolean {
            val service = instanceRef?.get() ?: return false
            service.disableSelf()
            return true
        }

        fun performAction(globalAction: Int): Boolean {
            val service = instanceRef?.get() ?: return false
            return service.performGlobalAction(globalAction)
        }

        /**
         * Dispatches a short upward swipe gesture in the center of the screen.
         */
        fun performScrollGesture(onResult: (Boolean) -> Unit): Boolean {
            val service = instanceRef?.get() ?: return false
            val metrics = service.resources.displayMetrics
            val x = metrics.widthPixels / 2f
            val startY = metrics.heightPixels * 0.65f
            val endY = metrics.heightPixels * 0.35f

            val path = Path().apply {
                moveTo(x, startY)
                lineTo(x, endY)
            }
            val stroke = GestureDescription.StrokeDescription(path, 0L, 250L)
            val gesture = GestureDescription.Builder().addStroke(stroke).build()

            return service.dispatchGesture(
                gesture,
                object : GestureResultCallback() {
                    override fun onCompleted(gestureDescription: GestureDescription?) {
                        onResult(true)
                    }

                    override fun onCancelled(gestureDescription: GestureDescription?) {
                        onResult(false)
                    }
                },
                null
            )
        }
    }
}
