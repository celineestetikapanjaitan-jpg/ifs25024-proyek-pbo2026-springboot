package org.delcom.ifs25024springbootcodebuddy.domain.entity;

import java.util.List;

/**
 * Hasil review yang dihasilkan AI dan belum disimpan. Berupa record agar tidak berubah
 * selama dipratinjau pengguna.
 *
 * @param summary ringkasan penilaian
 * @param score   skor kualitas kode, 0 sampai 100
 * @param findings daftar temuan (boleh kosong bila kode sudah bagus)
 */
public record AiReviewResult(String summary, int score, List<ReviewFinding> findings) {

    public AiReviewResult {
        findings = List.copyOf(findings);
    }

    /** Jumlah temuan dengan tingkat keseriusan tertentu. */
    public long count(Severity severity) {
        return findings.stream().filter(f -> f.severity() == severity).count();
    }
}
