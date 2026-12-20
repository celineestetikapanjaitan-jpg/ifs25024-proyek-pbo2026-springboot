package org.delcom.ifs25024springbootcodebuddy.config;

import org.delcom.ifs25024springbootcodebuddy.domain.entity.AiReviewResult;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.ReviewFinding;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.Severity;

import java.util.List;

/** Data contoh (seed) untuk demo: tiga review dengan penilaian Baik, Cukup, dan Perlu perbaikan. */
final class SampleReviews {

    /** Satu contoh review lengkap dengan hasil AI-nya. */
    record Sample(String title, String language, String sourceCode, AiReviewResult result) {
    }

    private SampleReviews() {
    }

    static List<Sample> all() {
        return List.of(
                new Sample("Fungsi pembagian", "Java",
                        "public int bagi(int a, int b) {\n    return a / b;\n}",
                        new AiReviewResult("Fungsi singkat dan jelas, tetapi belum menangani pembagi nol.", 72,
                                List.of(new ReviewFinding(Severity.WARNING, "Bug", 2,
                                        "Pembagian dengan b = 0 akan melempar ArithmeticException.",
                                        "Periksa b != 0 sebelum membagi atau lempar exception yang jelas.")))),
                new Sample("Koneksi database", "Java",
                        "String password = \"rahasia123\";\nSystem.out.println(password);",
                        new AiReviewResult("Ada kata sandi di dalam kode dan keluaran debug yang tertinggal.", 40,
                                List.of(new ReviewFinding(Severity.CRITICAL, "Keamanan", 1,
                                                "Kata sandi ditulis langsung di kode sumber.",
                                                "Simpan di environment variable atau secret manager."),
                                        new ReviewFinding(Severity.WARNING, "Keamanan", 2,
                                                "Kata sandi dicetak ke konsol.",
                                                "Hapus pencetakan atau gunakan logger tanpa data sensitif.")))),
                new Sample("Hitung rata-rata", "Python",
                        "def rata_rata(angka):\n    return sum(angka) / len(angka) if angka else 0",
                        new AiReviewResult("Kode ringkas, mudah dibaca, dan menangani daftar kosong.", 92,
                                List.of(new ReviewFinding(Severity.INFO, "Dokumentasi", 1,
                                        "Fungsi belum punya docstring.",
                                        "Tambahkan docstring singkat tentang parameter dan hasil."))))
        );
    }
}
