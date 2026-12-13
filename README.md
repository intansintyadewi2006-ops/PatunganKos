# Patungan Kos

Aplikasi Android untuk mencatat pengeluaran bersama, menghitung pembagian patungan secara otomatis, dan memantau status pelunasan penghuni kos secara *real-time* berbasis **Cloud Firestore**.

---

## Pratinjau Desain UI/UX

![Patungan Kos UI Preview](design/PatunganKos_UI_Bara_Preview.png)

File sumber desain Affinity Designer tersedia di [`design/PatunganKos_UI_Bara.afdesign`](design/PatunganKos_UI_Bara.afdesign).

---

## Fitur Utama

1. **Login Sederhana (Nama & Password)**
   - Masuk menggunakan nama penghuni kos dan password yang tersimpan di koleksi `anggota` pada Cloud Firestore (tanpa autentikasi email).
   - Sesi pengguna aktif disimpan secara lokal melalui `SharedPreferences` (`sesi`).
2. **Ringkasan Tagihan Real-Time**
   - Menampilkan sapaan pengguna aktif, tanggal hari ini, total tagihan, jumlah tagihan belum lunas, serta daftar penalang aktif secara langsung.
3. **Split Bill Otomatis**
   - Menghitung nominal patungan per orang secara otomatis (`totalHarga / jumlahPenghuni`) saat tagihan baru ditambahkan.
4. **Pelunasan 3 Tahap (Tanpa Upload Foto)**
   - Mendukung alur transaksi pelunasan berbasis Firestore Transaction:
     - `BELUM_BAYAR` — Status awal anggota pembayar.
     - `MENUNGGU_VALIDASI` — Anggota telah menekan konfirmasi bayar dan menunggu validasi dari penalang.
     - `LUNAS` — Divalidasi lunas oleh penalang (penalang otomatis berstatus `LUNAS` sejak tagihan dibuat).
5. **Kelola Anggota Kos**
   - Menambah anggota kos baru (dengan pengecekan duplikat nama), melihat daftar penghuni beserta peran (`Admin` / `Anggota`), serta menghapus anggota.

---

## Tech Stack

- **Bahasa:** Kotlin (JVM target 11)
- **UI Framework:** Android View System (XML) + Material Components for Android (`Theme.Material3.DayNight.NoActionBar`), `ConstraintLayout`, `RecyclerView`
- **Backend & Database:** Firebase Cloud Firestore (`com.google.firebase:firebase-bom:33.7.0`)
- **Desain UI/UX:** Affinity Designer (`design/PatunganKos_UI_Bara.afdesign`)
- **Konfigurasi SDK:** `minSdk 26`, `targetSdk 37`

---

## Pembagian Peran Tim

| Anggota | Peran | Cakupan Pekerjaan |
|---|---|---|
| **Intan** | Project Lead & Backend/Auth Developer | Struktur proyek Android & Firebase, `google-services.json`, model data (`Tagihan.kt`, `Anggota.kt`), `FirebaseHelper.kt`, `LoginActivity.kt`, `AnggotaActivity.kt`, `AnggotaAdapter.kt`, `AndroidManifest.xml` |
| **Bara** | UI/UX Designer & XML Frontend Developer | Desain 5 artboard Affinity Designer (`design/`), palet warna (`colors.xml`), drawable pastel (`res/drawable/`), dan seluruh layout XML (`activity_login.xml`, `activity_main.xml`, `item_tagihan.xml`, `dialog_tambah_tagihan.xml`, `activity_anggota.xml`, `item_anggota.xml`) |
| **Windu** | Feature & Real-Time Integration Developer | Implementasi `MainActivity.kt` (ringkasan dinamis Firestore, daftar tagihan real-time, tambah tagihan, pembaruan status, dan sesi logout) |

---

## Struktur Direktori Utama

```text
PatunganKos/
├── app/
│   ├── build.gradle.kts
│   ├── google-services.json
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/example/patungankos/
│       │   ├── Anggota.kt
│       │   ├── AnggotaActivity.kt
│       │   ├── AnggotaAdapter.kt
│       │   ├── FirebaseHelper.kt
│       │   ├── LoginActivity.kt
│       │   ├── MainActivity.kt
│       │   └── Tagihan.kt
│       └── res/
│           ├── drawable/
│           ├── layout/
│           │   ├── activity_anggota.xml
│           │   ├── activity_login.xml
│           │   ├── activity_main.xml
│           │   ├── dialog_tambah_tagihan.xml
│           │   ├── item_anggota.xml
│           │   └── item_tagihan.xml
│           └── values/
│               ├── colors.xml
│               ├── strings.xml
│               └── themes.xml
├── design/
│   ├── PatunganKos_UI_Bara.afdesign
│   └── PatunganKos_UI_Bara_Preview.png
├── build.gradle.kts
└── README.md
```

---

## Cara Menjalankan Proyek

1. Clone repositori dan pastikan berada di branch `main`:
   ```bash
   git clone https://github.com/intansintyadewi2006-ops/PatunganKos.git
   cd PatunganKos
   ```
2. Sesuaikan lokasi Android SDK pada file `local.properties` di root proyek sesuai komputer lokal (contoh Windows):
   ```properties
   sdk.dir=D\:\\AndroidSDK
   ```
3. Build APK debug melalui Gradle Wrapper:
   ```bash
   ./gradlew assembleDebug
   ```
4. Output APK debug akan dihasilkan di `app/build/outputs/apk/debug/app-debug.apk`.
