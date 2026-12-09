# Portal Keselamatan Sudirman Hill Residences — Proyek Android APK

Proyek ini membungkus `index.html` ke dalam aplikasi Android (`app-debug.apk`) yang terhubung langsung ke Google Apps Script Web App Anda melalui `fetch()` (`POST`).

## Langkah 1 — Update Google Apps Script (`.gs`)
1. Buka proyek Google Apps Script Anda.
2. Buka file kode `.gs` (`backend`) Anda, scroll ke bagian **paling bawah**.
3. Tempel isi dari file `apps_script_doPost.gs` ke bagian paling bawah file `.gs` tersebut (pastikan tidak ada dua fungsi bernama `doPost`).
4. Klik **Save** (`Ctrl+S`).
5. Klik **Deploy** -> **Manage deployments** -> klik ikon pensil (**Edit**) pada deployment aktif Anda -> pada **Version** pilih **New version** -> klik **Deploy**.
   - Penting: Gunakan **Manage deployments -> Edit** agar URL Web App tidak berubah!

## Langkah 2 — Build `.apk` di GitHub Actions
1. Buat repository baru di GitHub (misalnya `portal-hse-shr-apk`, boleh *Public* atau *Private*).
2. Klik **uploading an existing file**, lalu **pilih dan drag semua isi di dalam folder `portal-keselamatan-apk`** (termasuk folder `.github`, folder `app`, `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`) ke halaman upload GitHub, lalu klik **Commit changes**.
3. Buka tab **Actions** di repository GitHub Anda -> tunggu proses **Build Android APK** selesai (sekitar 2–3 menit hingga muncul centang hijau).
4. Klik run yang sudah hijau -> scroll ke bagian **Artifacts** di bawah -> klik **`Portal-HSE-SHR-APK`** untuk mengunduh file `.zip` berisi `app-debug.apk`.
5. Ekstrak `.zip`, pindahkan `app-debug.apk` ke HP Android, lalu install!
