package com.autoappswitcher

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

/**
 * Service ini tidak membaca layar. Fungsinya hanya agar Android mengizinkan
 * pembukaan aplikasi dari background (pembatasan Android 10+).
 */
class SwitcherAccessibilityService : AccessibilityService() {
    companion object {
        @Volatile var instance: SwitcherAccessibilityService? = null
    }

    override fun onServiceConnected() { instance = this }
    override fun onUnbind(intent: Intent?): Boolean { instance = null; return super.onUnbind(intent) }
    override fun onDestroy() { instance = null; super.onDestroy() }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}
}
