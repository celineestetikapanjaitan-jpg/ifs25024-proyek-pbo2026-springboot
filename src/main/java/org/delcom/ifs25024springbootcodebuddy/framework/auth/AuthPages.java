package org.delcom.ifs25024springbootcodebuddy.framework.auth;

/**
 * HTML halaman login dan register yang ringan: satu respons berisi CSS inline, tanpa JavaScript
 * dan tanpa bundle Vaadin. Halaman publik inilah yang pertama dilihat pengunjung (dan Lighthouse),
 * sehingga FCP/LCP hampir seketika dan Total Blocking Time 0 ms.
 *
 * <p>ID elemen untuk pengujian otomatis ({@code login-username}, {@code login-password},
 * {@code login-submit}) dipasang langsung pada elemen {@code <input>} dan {@code <button>} asli.
 */
public final class AuthPages {

    /** CSP ketat untuk halaman statis: tidak ada skrip, hanya CSS inline dan ikon dari origin sendiri. */
    public static final String CONTENT_SECURITY_POLICY =
            "default-src 'none'; style-src 'unsafe-inline'; img-src 'self'; form-action 'self'; "
                    + "base-uri 'none'; frame-ancestors 'self'";

    private static final String CSS = """
            :root{color-scheme:light;--ink:#0f172a;--muted:#475569;--line:#64748b;--brand:#1d4ed8;--brand-dark:#1e40af}
            *{box-sizing:border-box}
            html{-webkit-text-size-adjust:100%}
            body{margin:0;background:#f1f5f9;color:var(--ink);font:16px/1.55 system-ui,-apple-system,"Segoe UI",Roboto,Helvetica,Arial,sans-serif}
            .shell{min-height:100vh;display:grid;grid-template-columns:minmax(0,1.05fr) minmax(0,1fr)}
            .hero{display:flex;flex-direction:column;justify-content:center;gap:1.5rem;padding:3rem 3.5rem;color:#fff;background:radial-gradient(120% 90% at 0% 0%,#4338ca 0%,rgba(67,56,202,0) 60%),linear-gradient(135deg,#1e3a8a 0%,#312e81 100%)}
            .brand{display:flex;align-items:center;gap:.75rem;font-size:1.35rem;font-weight:700;letter-spacing:-.01em}
            .brand svg{width:44px;height:44px;flex:none}
            .hero-title{margin:0;max-width:26ch;font-size:clamp(1.6rem,3.2vw,2.5rem);line-height:1.2;font-weight:800;letter-spacing:-.02em}
            .points{margin:0;padding:0;list-style:none;display:grid;gap:.85rem;max-width:40ch;color:#e0e7ff}
            .points li{display:flex;gap:.7rem;align-items:flex-start}
            .points li::before{content:"";flex:none;width:.6rem;height:.6rem;margin-top:.5rem;border-radius:50%;background:#a5b4fc}
            .panel{display:flex;align-items:center;justify-content:center;padding:2rem 1.25rem}
            .card{width:100%;max-width:420px;padding:2rem;background:#fff;border:1px solid #e2e8f0;border-radius:20px;box-shadow:0 20px 40px -24px rgba(15,23,42,.35)}
            h1{margin:0 0 .25rem;font-size:1.65rem;line-height:1.25;letter-spacing:-.02em}
            .lead{margin:0 0 1.25rem;color:var(--muted)}
            .field{display:block;margin:0 0 1rem}
            .field span{display:block;margin-bottom:.35rem;font-weight:600;font-size:.95rem}
            input{display:block;width:100%;height:48px;padding:0 .9rem;font:inherit;color:var(--ink);background:#fff;border:1px solid var(--line);border-radius:12px}
            input:focus-visible,button:focus-visible,a:focus-visible{outline:3px solid #2563eb;outline-offset:2px}
            button{display:block;width:100%;height:48px;margin-top:1.25rem;font:inherit;font-weight:700;color:#fff;background:var(--brand);border:0;border-radius:12px;cursor:pointer}
            button:hover{background:var(--brand-dark)}
            .notice{margin:0 0 1rem;padding:.75rem .9rem;border-radius:12px;font-size:.95rem}
            .notice.error{color:#7f1d1d;background:#fee2e2;border:1px solid #fca5a5}
            .notice.ok{color:#14532d;background:#dcfce7;border:1px solid #86efac}
            .switch{margin:1.25rem 0 0;text-align:center;color:var(--muted)}
            .switch a{display:inline-block;padding:.65rem .35rem;color:var(--brand);font-weight:600;text-decoration:underline}
            @media (max-width:860px){
              .shell{grid-template-columns:1fr}
              .hero{padding:1.5rem 1.25rem;gap:.75rem}
              .points{display:none}
              .hero-title{font-size:1.25rem;max-width:none}
              .brand svg{width:36px;height:36px}
              .panel{padding:1.25rem 1rem 2rem}
              .card{padding:1.5rem}
            }
            """;

    private static final String LOGO = "<svg viewBox=\"0 0 48 48\" aria-hidden=\"true\" focusable=\"false\">"
            + "<rect width=\"48\" height=\"48\" rx=\"12\" fill=\"#fff\" fill-opacity=\".16\"/>"
            + "<path d=\"M19 16 11 24l8 8M29 16l8 8-8 8M26 14l-4 20\" fill=\"none\" stroke=\"#fff\" "
            + "stroke-width=\"3.2\" stroke-linecap=\"round\" stroke-linejoin=\"round\"/></svg>";

    private static final String DESCRIPTION =
            "CodeBuddy: tempel kode, dapatkan review berbasis AI berupa skor dan temuan, lalu simpan riwayatnya.";

    private static final String USERNAME = "username";
    private static final String PASSWORD = "password";

    private AuthPages() {
    }

    /**
     * Halaman masuk. {@code error} boleh null; {@code registered} menampilkan info sukses.
     * Input pengguna sengaja tidak dipantulkan kembali ke HTML (aman dari XSS).
     */
    public static String loginPage(String error, boolean registered) {
        String notice = loginNotice(error, registered);
        String form = "<form method=\"post\" action=\"/auth/login\">"
                + field("login-username", USERNAME, "Username", "text", USERNAME, "autofocus")
                + field("login-password", PASSWORD, "Password", PASSWORD, "current-password", "")
                + "<button id=\"login-submit\" type=\"submit\">Masuk</button></form>";
        return page(new Content("Masuk | CodeBuddy", "Masuk ke CodeBuddy", "Review kode Anda dengan bantuan AI.",
                        notice, form),
                new SwitchLink("Belum punya akun?", "/register", "Daftar"));
    }

    private static String loginNotice(String error, boolean registered) {
        if (error != null) {
            return notice("error", error, true);
        }
        if (registered) {
            return notice("ok", "Registrasi berhasil. Silakan masuk.", false);
        }
        return "";
    }

    /** Halaman daftar. */
    public static String registerPage(String error) {
        String notice = error != null ? notice("error", error, true) : "";
        String form = "<form method=\"post\" action=\"/auth/register\">"
                + field("register-fullname", "fullName", "Nama lengkap", "text", "name", "autofocus")
                + field("register-username", USERNAME, "Username", "text", USERNAME, "")
                + field("register-password", PASSWORD, "Password (minimal 6 karakter)", PASSWORD, "new-password",
                        "minlength=\"6\"")
                + field("register-confirm", "confirm", "Ulangi password", PASSWORD, "new-password", "")
                + "<button id=\"register-submit\" type=\"submit\">Daftar</button></form>";
        return page(new Content("Daftar | CodeBuddy", "Buat akun CodeBuddy", "Gratis, hanya butuh satu menit.",
                        notice, form),
                new SwitchLink("Sudah punya akun?", "/login", "Masuk"));
    }

    /** Isi utama halaman: judul, kepala, teks pengantar, pemberitahuan, dan formulir. */
    private record Content(String title, String heading, String lead, String notice, String form) {
    }

    /** Tautan untuk berpindah antara halaman masuk dan daftar. */
    private record SwitchLink(String text, String href, String label) {
    }

    private static String page(Content content, SwitchLink link) {
        return "<!doctype html><html lang=\"id\"><head><meta charset=\"utf-8\">"
                + "<title>" + esc(content.title()) + "</title>"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">"
                + "<meta name=\"description\" content=\"" + esc(DESCRIPTION) + "\">"
                + "<meta name=\"theme-color\" content=\"#1e3a8a\">"
                + "<link rel=\"icon\" href=\"/icons/icon.png\" type=\"image/png\">"
                + "<style>" + CSS + "</style></head><body><main class=\"shell\">"
                + "<section class=\"hero\" aria-label=\"Tentang CodeBuddy\">"
                + "<div class=\"brand\">" + LOGO + "<span>CodeBuddy</span></div>"
                + "<p class=\"hero-title\">Review kode lebih cepat, skor dan saran langsung dari AI.</p>"
                + "<ul class=\"points\">"
                + "<li>Tempel kode, dapatkan skor 0-100 dalam hitungan detik.</li>"
                + "<li>Temuan dikelompokkan: info, peringatan, dan kritis, lengkap dengan saran perbaikan.</li>"
                + "<li>Riwayat review tersimpan rapi dan bisa dibuka kapan saja.</li></ul></section>"
                + "<section class=\"panel\" aria-label=\"Formulir\"><div class=\"card\">"
                + "<h1>" + esc(content.heading()) + "</h1><p class=\"lead\">" + esc(content.lead()) + "</p>"
                + content.notice() + content.form()
                + "<p class=\"switch\">" + esc(link.text()) + " <a href=\"" + link.href() + "\">" + esc(link.label())
                + "</a></p></div></section></main></body></html>";
    }

    private static String field(String id, String name, String label, String type, String autocomplete,
                                String extra) {
        return "<label class=\"field\" for=\"" + id + "\"><span>" + esc(label) + "</span>"
                + "<input id=\"" + id + "\" name=\"" + name + "\" type=\"" + type + "\" autocomplete=\""
                + autocomplete + "\" required"
                + (extra.isEmpty() ? "" : " " + extra) + "></label>";
    }

    private static String notice(String kind, String message, boolean alert) {
        return "<p class=\"notice " + kind + "\"" + (alert ? " role=\"alert\"" : " role=\"status\"") + ">"
                + esc(message) + "</p>";
    }

    /** Escape HTML untuk teks dan nilai atribut; null menjadi string kosong. */
    static String esc(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder out = new StringBuilder(text.length() + 16);
        for (char c : text.toCharArray()) {
            switch (c) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append("&quot;");
                case '\'' -> out.append("&#39;");
                default -> out.append(c);
            }
        }
        return out.toString();
    }
}
