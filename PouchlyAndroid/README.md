# Pouchly Android (Native Kotlin + Jetpack Compose)

Aplikasi Android native **Pouchly — Raccoon AI Workspace** yang dibuat dengan **Kotlin**, **Jetpack Compose**, **Material 3**, **Clean Architecture + MVVM**, **Hilt**, **Room (SQLite)**, **DataStore**, **OkHttp SSE**, **Android Keystore (EncryptedSharedPreferences)**, **Navigation Compose**, dan **WorkManager**.

Tidak menggunakan WebView wrapper dan tidak mewajibkan login.

## Fitur Utama

- **AI Chat Workspace**: Streaming SSE real-time, hentikan generasi, buat ulang jawaban, salin, suka, hapus dengan konfirmasi inline, auto-scroll aman (`coerceIn`), indikator loading, estimator token, Markdown & syntax-highlighted code block, serta tombol buka ke panel Artefak.
- **Lampiran Gambar & File Nyata (Multimodal)**:
  - Gambar dikompresi/di-downscale dengan aman (`max 1600px`, JPEG quality 85, GIF <= 5 MB dipertahankan) dan disimpan secara privat di `filesDir/attachments/` (tidak membebani Room SQLite).
  - Dikirim sebagai payload gambar asli ke provider vision:
    - **Anthropic Messages API**: `content` block `type: "image"` (`source.type = "base64"`).
    - **Google Gemini**: `parts` dengan `inline_data` (`mime_type`, `data`).
    - **OpenAI-compatible**: `content` array `type: "image_url"` dengan data URL base64.
  - Pratinjau gambar nyata di `AttachmentViewerDialog`.
  - File gambar lokal otomatis dibersihkan saat lampiran draft/pesan/percakapan dihapus.
- **Multi-Model AI**: 19 provider (Anthropic, Google Gemini, OpenAI, Groq, Mistral, Cohere, OpenRouter, DeepSeek, xAI, Together AI, Cerebras, GitHub Models, Vercel AI, Ollama, LM Studio, llama.cpp, Jan, vLLM, dan endpoint Kustom).
  - ID model Claude yang digunakan: `claude-sonnet-4-5-20250929` (label Sonnet 5.5) dan `claude-haiku-4-5-20251001` (label Haiku 5.5).
- **Integrasi MCP (Model Context Protocol — Streamable HTTP JSON-RPC 2.0)**:
  - Siklus hidup lengkap: `initialize` (validasi `result`, `protocolVersion`, `serverInfo`) → notifikasi wajib `notifications/initialized` → `tools/list` → `tools/call`.
  - Pengelolaan header `Mcp-Session-Id` dan timeout khusus.
  - Respons tidak valid atau error JSON-RPC **tidak pernah** disenyapkan menjadi daftar tool kosong.
  - Transport legacy pure SSE GET (pra-Streamable HTTP) tidak didukung.
- **Keamanan**: Kunci API dan header otorisasi MCP dienkripsi menggunakan **Android Keystore (AES-256-GCM)**, tidak pernah disimpan di Room atau log, dan dikecualikan dari cloud backup (`backup_rules.xml` & `data_extraction_rules.xml`).

## Menghubungkan LLM Lokal dari Android

Android **tidak** memetakan `127.0.0.1` ke komputer host. Gunakan alamat berikut:

| Lingkungan | Base URL Ollama (contoh) | Base URL LM Studio (contoh) |
|---|---|---|
| **Android Emulator** | `http://10.0.2.2:11434/v1` | `http://10.0.2.2:1234/v1` |
| **Perangkat Android Fisik (Wi-Fi yang sama)** | `http://<IP-LAN-PC>:11434/v1` | `http://<IP-LAN-PC>:1234/v1` |

### Catatan Setup
1. **Ollama**: jalankan dengan `OLLAMA_HOST=0.0.0.0 ollama serve` agar menerima koneksi dari jaringan lokal/emulator.
2. **LM Studio**: aktifkan *Local Server* dan nyalakan opsi *Serve on Local Network*.
3. **HTTP Cleartext di HP Fisik**: secara default, `app/src/main/res/xml/network_security_config.xml` hanya mengizinkan HTTP untuk `localhost`, `127.0.0.1`, dan `10.0.2.2`. Untuk HP fisik lewat HTTP (bukan HTTPS), tambahkan IP LAN komputer Anda ke `<domain-config>` di file tersebut.

## Menjalankan & Build APK

### 1. Android Studio
1. Ekstrak `PouchlyAndroid-Fixed.zip`.
2. Buka folder `PouchlyAndroid` di **Android Studio (Ladybug / Meerkat atau lebih baru)** dengan JDK 17.
3. Biarkan Gradle Sync berjalan (Android Studio akan mengunduh Gradle `8.11.1` & dependensi otomatis).
4. Jalankan unit test: `./gradlew testDebugUnitTest` (atau `gradle testDebugUnitTest` jika tanpa wrapper JAR).
5. Build APK Debug: `Build > Build Bundle(s) / APK(s) > Build APK(s)`.

### 2. GitHub Actions CI
Workflow tersedia di `.github/workflows/android.yml` menggunakan `gradle/actions/setup-gradle@v4` dengan **Gradle 8.11.1** dan **JDK 17** (karena lingkungan sandbox offline tidak dapat mengunduh `gradle-wrapper.jar`).

## Catatan Keterbatasan Sandbox
- File `gradle/wrapper/gradle-wrapper.jar` tidak disertakan karena dibuat di lingkungan offline tanpa akses internet.
- Kompilasi Gradle, eksekusi JUnit runtime, dan build APK perlu dijalankan di Android Studio atau GitHub Actions yang memiliki Android SDK 35 dan akses internet.
