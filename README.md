# MAGIC KALKULATOR (Native Android Kotlin)
Magic Kalkulator adalah aplikasi kalkulator seru dan penuh kejutan berbasis **Kotlin & Jetpack Compose**! Tidak hanya berfungsi untuk menghitung secara presisi dengan `BigDecimal`, aplikasi ini hadir dengan fitur unik: pesan ajaib (*custom text*) yang muncul saat kamu menggoyangkan (*shake*) perangkat! 🎉

## Konfigurasi & Fitur Rahasia
- **Mode Custom Text**: Tekan `1337` lalu tombol `=` untuk membuka editor pesan ajaib & pengaturan fitur shake.
- **Reveal Pesan Ajaib**: Goyangkan perangkat saat layar kalkulator bukan `0`.
- **Toggle Cepat Shake**: Tahan tombol `0` (*long press*) untuk mengaktifkan/menonaktifkan deteksi shake secara diam-diam.
- **Reset Cepat**: Tahan tombol `C` / `⌫` untuk menghapus seluruh perhitungan.

## Arsitektur
- **Pure Kotlin Engine** (`CalculatorEngine`): Reducer *stateless* + `BigDecimal` (bebas *floating-point drift* dan aman dari pembagian nol).
- **MVVM + StateFlow** (`CalculatorViewModel`): Unidirectional Data Flow.
- **Lifecycle-Aware Shake Detector** (`ShakeDetector.kt`): Berbasis `SensorManager` + `callbackFlow` yang otomatis berhenti saat aplikasi di *background*.
- **Jetpack Compose UI**: Tema gelap bergaya iOS dengan font `SF Pro Display` dan teks yang otomatis menyesuaikan ukuran.

## Build & Test
```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

<img src="record.gif" width="400"/>
