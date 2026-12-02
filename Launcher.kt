package com.autoappswitcher

import android.content.Context
import android.content.Intent

object Launcher {
    /** Membawa aplikasi ke depan tanpa menutup aplikasi sebelumnya (tetap di background). */
    fun launch(ctx: Context, pkg: String): Boolean {
        val i = ctx.packageManager.getLaunchIntentForPackage(pkg) ?: return false
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            val acc = SwitcherAccessibilityService.instance
            if (acc != null) acc.startActivity(i) else ctx.startActivity(i)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun label(ctx: Context, pkg: String): String = try {
        val pm = ctx.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    } catch (e: Exception) {
        pkg
    }
}
