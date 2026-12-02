package com.autoappswitcher

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock

class SwitcherService : Service() {
    companion object {
        const val START = "com.autoappswitcher.START"
        const val PAUSE = "com.autoappswitcher.PAUSE"
        const val RESUME = "com.autoappswitcher.RESUME"
        const val STOP = "com.autoappswitcher.STOP"
        private const val CH = "switcher"
        private const val NID = 1
    }

    private val h = Handler(Looper.getMainLooper())
    private var lastSec = -1L

    private val tick = object : Runnable {
        override fun run() {
            if (Engine.status != Engine.Status.RUNNING) return
            if (Engine.remainingMs() <= 0) advance()
            val s = (Engine.remainingMs() + 999) / 1000
            if (s != lastSec) { lastSec = s; notifyNow() }
            h.postDelayed(this, 250)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            START -> start()
            PAUSE -> pause()
            RESUME -> resume()
            STOP -> stopAll()
            else -> if (Engine.status == Engine.Status.IDLE) stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        h.removeCallbacks(tick)
        Engine.status = Engine.Status.IDLE
        super.onDestroy()
    }

    private fun durMs(): Long =
        (if (Engine.round == 1) Prefs.d1(this) else Prefs.d2(this)) * 1000L

    private fun start() {
        createChannel()
        enterForeground()
        val list = Prefs.getApps(this).filter { packageManager.getLaunchIntentForPackage(it) != null }.take(10)
        if (list.isEmpty()) { stopAll(); return }
        Engine.apps = list
        Engine.idx = 0
        Engine.round = 1
        Launcher.launch(this, list[0])
        Engine.endAt = SystemClock.elapsedRealtime() + durMs()
        Engine.status = Engine.Status.RUNNING
        h.removeCallbacks(tick)
        h.post(tick)
    }

    private fun advance() {
        Engine.round = Engine.nextRound()
        Engine.idx = Engine.nextIdx()
        Launcher.launch(this, Engine.apps[Engine.idx])
        Engine.endAt = SystemClock.elapsedRealtime() + durMs()
    }

    private fun pause() {
        if (Engine.status != Engine.Status.RUNNING) { if (Engine.status == Engine.Status.IDLE) stopSelf(); return }
        Engine.frozenMs = Engine.remainingMs()
        Engine.status = Engine.Status.PAUSED
        h.removeCallbacks(tick)
        notifyNow()
    }

    private fun resume() {
        if (Engine.status != Engine.Status.PAUSED) { if (Engine.status == Engine.Status.IDLE) stopSelf(); return }
        Launcher.launch(this, Engine.apps[Engine.idx])
        Engine.endAt = SystemClock.elapsedRealtime() + Engine.frozenMs
        Engine.status = Engine.Status.RUNNING
        h.removeCallbacks(tick)
        h.post(tick)
    }

    private fun stopAll() {
        h.removeCallbacks(tick)
        Engine.status = Engine.Status.IDLE
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    // ---------- Notifikasi ----------
    private fun createChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CH, "Auto App Switcher", NotificationManager.IMPORTANCE_LOW)
        )
    }

    private fun enterForeground() {
        val n = buildNotif()
        if (Build.VERSION.SDK_INT >= 34)
            startForeground(NID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(NID, n)
    }

    private fun notifyNow() =
        getSystemService(NotificationManager::class.java).notify(NID, buildNotif())

    private fun action(a: String, code: Int) = PendingIntent.getService(
        this, code, Intent(this, SwitcherService::class.java).setAction(a),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    @Suppress("DEPRECATION")
    private fun buildNotif(): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val b = Notification.Builder(this, CH)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(open)

        when (Engine.status) {
            Engine.Status.RUNNING -> {
                val sec = (Engine.remainingMs() + 999) / 1000
                b.setContentTitle("Putaran ${Engine.round} • ${Launcher.label(this, Engine.apps[Engine.idx])}")
                b.setContentText("Berikutnya: ${Launcher.label(this, Engine.apps[Engine.nextIdx()])} • $sec dtk")
                b.addAction(0, "Pause", action(PAUSE, 1))
            }
            Engine.Status.PAUSED -> {
                b.setContentTitle("Dijeda • Putaran ${Engine.round}")
                b.setContentText("${Launcher.label(this, Engine.apps[Engine.idx])} • sisa ${(Engine.frozenMs + 999) / 1000} dtk")
                b.addAction(0, "Resume", action(RESUME, 2))
            }
            else -> {
                b.setContentTitle("Auto App Switcher")
                b.setContentText("Memulai…")
            }
        }
        b.addAction(0, "Stop", action(STOP, 3))
        return b.build()
    }
}
