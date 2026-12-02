# Auto App Switcher

Rotasi otomatis antar 1–10 aplikasi: Putaran 1 → Putaran 2 → Putaran 1 → ... sampai STOP.

## Build APK
**Opsi A – Android Studio:** File > Open folder ini, tunggu sync, lalu Build > Build APK(s).
APK: `app/build/outputs/apk/debug/app-debug.apk`

**Opsi B – GitHub (tanpa install apa pun):** upload folder ini ke repo GitHub baru →
tab Actions > "Build APK" > jalankan > unduh artifact `AutoAppSwitcher-APK`.

**Opsi C – Terminal:** JDK 17 + Android SDK 34 + Gradle 8.7 → `gradle assembleDebug`

## Pemakaian
1. Buka app, pilih aplikasi & atur durasi.
2. Aktifkan Accessibility Service "Auto App Switcher" dan/atau izin "Tampil di atas aplikasi lain".
3. Izinkan notifikasi (Android 13+).
4. Tekan START. Kontrol Pause/Resume/Stop juga ada di notifikasi.
