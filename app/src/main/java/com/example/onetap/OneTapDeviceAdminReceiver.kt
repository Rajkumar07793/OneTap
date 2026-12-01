package com.example.onetap

import android.app.admin.DeviceAdminReceiver

/**
 * Minimal DeviceAdminReceiver used to construct a valid ComponentName for
 * testing DevicePolicyManager.setPermittedAccessibilityServices() behavior.
 */
class OneTapDeviceAdminReceiver : DeviceAdminReceiver()
