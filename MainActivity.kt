package com.autoappswitcher

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val h = Handler(Looper.getMainLooper())
    private val apps = mutableListOf<String>()

    private lateinit var tvStatus: TextView
    private lateinit var tvActive: TextView
    private lateinit var tvNext: TextView
    private lateinit var tvRound: TextView
    private lateinit var tvCountdown: TextView
    private lateinit var tvCount: TextView
    private lateinit var btnStart: Button
    private lateinit var btnPause: Button
    private lateinit var btnResume: Button
    private lateinit var btnStop: Button
    private lateinit var etD1: EditText
    private lateinit var etD2: EditText
    private lateinit var listBox: LinearLayout
    private lateinit var btnAdd: Button
    private lateinit var tvAcc: TextView
    private lateinit var tvOverlay: TextView
    private lateinit var tvNotif: TextView
    private var lastLocked: Boolean? = null

    private val refresher = object : Runnable {
        override fun run() { updateDash(); h.postDelayed(this, 300) }
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        apps.addAll(Prefs.getApps(this))
        buildUi()
        refreshList()
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
    }

    override fun onResume() { super.onResume(); updateDash(); h.post(refresher) }
    override fun onPause() { super.onPause(); h.removeCallbacks(refresher) }

    // ---------- UI helpers ----------
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun label(t: String, size: Float = 15f, bold: Boolean = false) = TextView(this).apply {
        text = t; textSize = size
        if (bold) setTypeface(typeface, Typeface.BOLD)
        setPadding(0, dp(3), 0, dp(3))
    }

    private fun head(t: String) = label(t, 18f, true).apply { setPadding(0, dp(20), 0, dp(6)) }

    private fun btn(t: String, f: () -> Unit) = Button(this).apply {
        text = t; isAllCaps = false; setOnClickListener { f() }
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(32))
        }
        root.addView(label("Auto App Switcher", 26f, true))

        // Dashboard
        root.addView(head("Dashboard"))
        tvStatus = label(""); tvActive = label("", 17f, true); tvNext = label("")
        tvRound = label(""); tvCount = label("")
        tvCountdown = label("-", 44f, true).apply { gravity = Gravity.CENTER }
        listOf(tvStatus, tvActive, tvNext, tvRound, tvCountdown, tvCount).forEach { root.addView(it) }

        // Kontrol
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        btnStart = btn("START") { doStart() }
        btnPause = btn("PAUSE") { send(SwitcherService.PAUSE) }
        btnResume = btn("RESUME") { send(SwitcherService.RESUME) }
        btnStop = btn("STOP") { send(SwitcherService.STOP) }
        listOf(btnStart, btnPause, btnResume, btnStop).forEach {
            it.textSize = 11f
            row.addView(it, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        root.addView(row)

        // Durasi
        root.addView(head("Durasi (detik per aplikasi)"))
        etD1 = numberField(Prefs.d1(this)); etD2 = numberField(Prefs.d2(this))
        root.addView(label("Putaran 1")); root.addView(etD1)
        root.addView(label("Putaran 2")); root.addView(etD2)

        // Daftar aplikasi
        root.addView(head("Aplikasi (urutan putaran)"))
        listBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(listBox)
        btnAdd = btn("+ Tambah Aplikasi") { pickApp(null) }
        root.addView(btnAdd)

        // Izin
        root.addView(head("Izin"))
        tvAcc = label(""); tvOverlay = label(""); tvNotif = label("")
        root.addView(tvAcc)
        root.addView(btn("Aktifkan Accessibility Service") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        root.addView(tvOverlay)
        root.addView(btn("Izinkan Tampil di Atas Aplikasi Lain") {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        })
        root.addView(tvNotif)

        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun numberField(v: Int) = EditText(this).apply {
        inputType = InputType.TYPE_CLASS_NUMBER
        setText(v.toString())
    }

    // ---------- Daftar aplikasi ----------
    private fun refreshList() {
        listBox.removeAllViews()
        val locked = Engine.status != Engine.Status.IDLE
        apps.forEachIndexed { i, pkg ->
            val r = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
            r.addView(label("${i + 1}. ${Launcher.label(this, pkg)}"),
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            fun small(t: String, f: () -> Unit) = btn(t, f).apply {
                minWidth = 0; minimumWidth = 0; isEnabled = !locked
                setPadding(dp(10), 0, dp(10), 0)
            }
            r.addView(small("▲") { if (i > 0) { apps.add(i - 1, apps.removeAt(i)); save() } })
            r.addView(small("▼") { if (i < apps.size - 1) { apps.add(i + 1, apps.removeAt(i)); save() } })
            r.addView(small("⇄") { pickApp(i) })
            r.addView(small("✕") { apps.removeAt(i); save() })
            listBox.addView(r)
        }
        btnAdd.isEnabled = !locked && apps.size < 10
        tvCount.text = "Aplikasi dipilih: ${apps.size}/10"
    }

    private fun save() { Prefs.setApps(this, apps); refreshList() }

    @Suppress("DEPRECATION")
    private fun pickApp(replaceIndex: Int?) {
        if (replaceIndex == null && apps.size >= 10) { toast("Maksimal 10 aplikasi"); return }
        val pm = packageManager
        val q = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val list = pm.queryIntentActivities(q, 0)
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .distinctBy { it.first }
            .filter { it.first != packageName && it.first !in apps }
            .sortedBy { it.second.lowercase() }
        if (list.isEmpty()) { toast("Tidak ada aplikasi tersedia"); return }
        AlertDialog.Builder(this)
            .setTitle(if (replaceIndex == null) "Tambah aplikasi" else "Ganti aplikasi")
            .setItems(list.map { it.second }.toTypedArray()) { _, w ->
                val p = list[w].first
                if (replaceIndex == null) apps.add(p) else apps[replaceIndex] = p
                save()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    // ---------- Kontrol ----------
    private fun send(action: String) {
        startService(Intent(this, SwitcherService::class.java).setAction(action))
    }

    private fun doStart() {
        val d1 = etD1.text.toString().toIntOrNull() ?: 0
        val d2 = etD2.text.toString().toIntOrNull() ?: 0
        if (apps.isEmpty()) { toast("Pilih minimal 1 aplikasi"); return }
        if (d1 < 1 || d2 < 1) { toast("Durasi minimal 1 detik"); return }
        Prefs.setDurations(this, d1, d2)
        val go = {
            startForegroundService(Intent(this, SwitcherService::class.java).setAction(SwitcherService.START))
        }
        if (SwitcherAccessibilityService.instance == null && !Settings.canDrawOverlays(this)) {
            AlertDialog.Builder(this)
                .setTitle("Izin belum aktif")
                .setMessage("Tanpa Accessibility Service atau izin 'Tampil di atas aplikasi lain', Android 10+ bisa memblokir perpindahan aplikasi dari background. Tetap mulai?")
                .setPositiveButton("Tetap mulai") { _, _ -> go() }
                .setNegativeButton("Batal", null)
                .show()
        } else go()
    }

    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_SHORT).show()

    // ---------- Dashboard ----------
    private fun updateDash() {
        val st = Engine.status
        val running = st != Engine.Status.IDLE
        tvStatus.text = "Status: " + when (st) {
            Engine.Status.RUNNING -> "Otomatis berjalan"
            Engine.Status.PAUSED -> "Dijeda"
            else -> "Berhenti"
        }
        if (running && Engine.idx < Engine.apps.size) {
            val dur = if (Engine.round == 1) Prefs.d1(this) else Prefs.d2(this)
            tvActive.text = "Aktif: " + Launcher.label(this, Engine.apps[Engine.idx])
            tvNext.text = "Berikutnya: " + Launcher.label(this, Engine.apps[Engine.nextIdx()]) +
                " (Putaran ${Engine.nextRound()})"
            tvRound.text = "Putaran ${Engine.round} • $dur dtk/aplikasi • aplikasi ${Engine.idx + 1}/${Engine.apps.size}"
            tvCountdown.text = "${(Engine.remainingMs() + 999) / 1000} dtk"
        } else {
            tvActive.text = "Aktif: -"; tvNext.text = "Berikutnya: -"
            tvRound.text = "Putaran: -"; tvCountdown.text = "-"
        }
        btnStart.isEnabled = !running
        btnPause.isEnabled = st == Engine.Status.RUNNING
        btnResume.isEnabled = st == Engine.Status.PAUSED
        btnStop.isEnabled = running

        if (lastLocked != running) {
            lastLocked = running
            etD1.isEnabled = !running; etD2.isEnabled = !running
            refreshList()
        }

        tvAcc.text = "Accessibility Service: " + if (SwitcherAccessibilityService.instance != null) "AKTIF ✓" else "belum aktif"
        tvOverlay.text = "Tampil di atas aplikasi lain: " + if (Settings.canDrawOverlays(this)) "DIIZINKAN ✓" else "belum diizinkan"
        val notifOk = Build.VERSION.SDK_INT < 33 ||
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        tvNotif.text = "Notifikasi: " + if (notifOk) "DIIZINKAN ✓" else "belum diizinkan (cek Pengaturan > Aplikasi)"
    }
}
