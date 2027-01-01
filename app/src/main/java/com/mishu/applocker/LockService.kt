package com.mishu.applocker

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.view.accessibility.AccessibilityEvent

class LockService : AccessibilityService() {
    companion object { var unlocked: String? = null }

    private val screenOff = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) { unlocked = null }
    }

    override fun onServiceConnected() {
        registerReceiver(screenOff, IntentFilter(Intent.ACTION_SCREEN_OFF))
    }

    override fun onAccessibilityEvent(e: AccessibilityEvent) {
        val pkg = e.packageName?.toString() ?: return
        if (pkg == packageName || pkg == unlocked) return
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val isHome = packageManager.resolveActivity(home, 0)?.activityInfo?.packageName == pkg
        // Keyboards and system popups must not relock the current app
        if (!isHome && packageManager.getLaunchIntentForPackage(pkg) == null) return
        unlocked = null
        if (pkg in Store.locked(this)) {
            startActivity(Intent(this, LockActivity::class.java)
                .putExtra("pkg", pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        runCatching { unregisterReceiver(screenOff) }
        super.onDestroy()
    }
}
