package com.autoappswitcher

import android.content.Context

object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("ass", Context.MODE_PRIVATE)

    fun getApps(c: Context): List<String> =
        (sp(c).getString("apps", "") ?: "").split(",").filter { it.isNotBlank() }

    fun setApps(c: Context, apps: List<String>) =
        sp(c).edit().putString("apps", apps.joinToString(",")).apply()

    fun d1(c: Context) = sp(c).getInt("d1", 15)
    fun d2(c: Context) = sp(c).getInt("d2", 10)

    fun setDurations(c: Context, d1: Int, d2: Int) =
        sp(c).edit().putInt("d1", d1).putInt("d2", d2).apply()
}
