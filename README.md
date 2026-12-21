# ifs25024-proyek-pbo2026-springboot-codebuddy

**CodeBuddy: Review Kode Berbasis AI** — Proyek Akhir PBO 2026 (Spring Boot 4.1.2, Vaadin 25.3.4, JDBC PostgreSQL, Integrasi AI).

Tempel kode, AI memberi skor 0-100 beserta temuan (info / peringatan / kritis) dan saran perbaikan; hasil dipratinjau lalu disimpan ke riwayat review.

## Menjalankan

1. Buat database: `CREATE DATABASE proyek_pbo2026_codebuddy;`
2. Salin `.env.example` menjadi `.env`, lalu isi `DB_PASSWORD` (dan `SESSION_SECRET`).
3. Jalankan:

```powershell
.\mvnw.cmd spring-boot:run
```

Buka http://localhost:8080. Login awal: `ROOT_USERNAME` / `ROOT_PASSWORD` dari `.env` (default `admin` / `admin`).

## Build dan test

```powershell
.\mvnw.cmd clean verify                 # test + Jacoco 100% (view/auth dikecualikan)
.\mvnw.cmd clean package -Pproduction   # JAR produksi
java -jar target\ifs25024-proyek-pbo2026-springboot-codebuddy-0.0.1-SNAPSHOT.jar
```

Unit test memakai repository in-memory, test JDBC dan `AppTest` memakai H2 (`src/test/resources/application-test.yaml`).

## Data contoh (seed)

Saat start, akun admin dibuat dari `ROOT_*` dan, bila riwayatnya masih kosong, diisi 3 review contoh (Baik, Cukup, Perlu perbaikan).

## CI/CD

`Jenkinsfile` memiliki 8 stage: Checkout, Build & Test (JaCoCo 100%), Trivy, SonarQube Analysis, Quality Gate, Package, Publish, Deploy (Delcom).

## Struktur

`domain` ← `usecase` ← `adapter` / `framework`; wiring di `config/AppConfig`.

| Rute | Akses |
| --- | --- |
| `/login`, `/register` | publik |
| `/`, `/profile` | USER dan ADMIN |
| `/users`, `/user-reviews?userId=N` (riwayat review pengguna, hanya baca) | ADMIN |
| `/uploads/**` | publik (foto profil dan lampiran gambar review) |

## Catatan performa

Skor Lighthouse yang rendah muncul bila aplikasi dijalankan dengan `spring-boot:run` (mode development: JavaScript tidak diminify dan memuat dev tools). Ukur performa memakai build produksi:

```powershell
.\mvnw.cmd clean package -Pproduction
java -jar target\ifs25024-proyek-pbo2026-springboot-codebuddy-0.0.1-SNAPSHOT.jar
```

## Integrasi AI

Di halaman **Review Kode**, klik **Review Kode Baru**, isi judul, pilih bahasa, tempel kode, lalu **Review dengan AI**.
Lampiran gambar (mis. tangkapan layar) bersifat opsional; klik thumbnail di tabel untuk zoom.
Hasil (ringkasan, skor, daftar temuan) dipratinjau dulu; **Simpan ke Riwayat** menyimpannya.
Riwayat dapat dicari, difilter berdasarkan penilaian (Baik >= 80, Cukup >= 50, Perlu perbaikan), diurutkan, diubah judulnya, dan dihapus.
Isi `.env` (dan environment server Delcom):

```
OPENAI_ENDPOINT=https://delcom.org/api/v1
OPENAI_KEY=<kunci API>
OPENAI_MODEL=<nama model>
```

Tes tidak memanggil AI asli (memakai server HTTP lokal palsu dan `InMemoryCodeReviewAiService`).

## Optimasi performa (Lighthouse)

- `/login` dan `/register` disajikan sebagai HTML statis satu respons (CSS inline, tanpa JavaScript, +-2 KB gzip) oleh `AuthPageFilter`, sehingga tidak memuat bundle Vaadin. Form mengirim POST ke `/auth/login` dan `/auth/register`; setelah login, pengguna dialihkan ke `/` yang memuat aplikasi Vaadin seperti biasa.
- Pengunjung anonim yang membuka `/`, `/profile`, `/users`, atau `/user-reviews` dialihkan ke `/login`.
- `WebOptimizationFilter`: cache 1 tahun (`immutable`) untuk `/VAADIN/build/**` (nama file ber-hash), cache 1 hari untuk `/icons/**`, serta header `X-Content-Type-Options`, `X-Frame-Options`, `Referrer-Policy`.
- ID `login-username`, `login-password`, `login-submit` kini ada langsung pada elemen `<input>`/`<button>` asli di halaman statis.
- `LoginView` / `RegisterView` Vaadin tetap ada sebagai cadangan bila sesi berakhir saat aplikasi sedang terbuka.
