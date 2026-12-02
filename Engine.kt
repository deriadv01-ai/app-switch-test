package com.autoappswitcher

import android.os.SystemClock

/** State bersama (semua diakses dari main thread). Hanya ada Putaran 1 dan Putaran 2. */
object Engine {
    enum class Status { IDLE, RUNNING, PAUSED }

    var status = Status.IDLE
    var apps: List<String> = emptyList()
    var idx = 0
    var round = 1          // 1 atau 2 saja
    var endAt = 0L         // elapsedRealtime saat giliran app berakhir
    var frozenMs = 0L      // sisa waktu saat pause

    fun remainingMs(): Long = when (status) {
        Status.RUNNING -> maxOf(0L, endAt - SystemClock.elapsedRealtime())
        Status.PAUSED -> frozenMs
        else -> 0L
    }

    private fun wraps() = idx + 1 >= apps.size
    fun nextIdx(): Int = if (wraps()) 0 else idx + 1
    fun nextRound(): Int = if (wraps()) (if (round == 1) 2 else 1) else round
}
