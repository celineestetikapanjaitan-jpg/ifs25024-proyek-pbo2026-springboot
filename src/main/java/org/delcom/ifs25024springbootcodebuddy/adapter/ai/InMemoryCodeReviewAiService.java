package org.delcom.ifs25024springbootcodebuddy.adapter.ai;

import org.delcom.ifs25024springbootcodebuddy.domain.entity.AiReviewResult;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.ReviewFinding;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.Severity;
import org.delcom.ifs25024springbootcodebuddy.domain.exception.AiServiceException;
import org.delcom.ifs25024springbootcodebuddy.domain.repository.ICodeReviewAiService;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Implementasi AI palsu untuk unit test dan demo tanpa jaringan. Memakai aturan sederhana per baris
 * (bukan AI sungguhan); kode berisi "gagal" memicu kegagalan layanan.
 */
public class InMemoryCodeReviewAiService implements ICodeReviewAiService {

    @Override
    public AiReviewResult review(String language, String sourceCode) throws AiServiceException {
        if (sourceCode.toLowerCase(Locale.ROOT).contains("gagal")) {
            throw new AiServiceException("Layanan AI simulasi gagal");
        }
        List<ReviewFinding> findings = new ArrayList<>();
        String[] lines = sourceCode.split("\\R", -1);
        for (int i = 0; i < lines.length; i++) {
            inspect(lines[i], i + 1, findings);
        }
        int penalty = 0;
        for (ReviewFinding finding : findings) {
            penalty += switch (finding.severity()) {
                case CRITICAL -> 25;
                case WARNING -> 10;
                case INFO -> 3;
            };
        }
        int score = Math.max(0, 100 - penalty);
        String summary = findings.isEmpty()
                ? "Kode " + language + " terlihat bersih; tidak ada temuan."
                : "Ditemukan " + findings.size() + " temuan pada kode " + language + ".";
        return new AiReviewResult(summary, score, findings);
    }

    private static void inspect(String line, int number, List<ReviewFinding> findings) {
        String lower = line.toLowerCase(Locale.ROOT);
        if (lower.contains("password") && line.contains("=") && line.contains("\"")) {
            findings.add(new ReviewFinding(Severity.CRITICAL, "Keamanan", number,
                    "Kata sandi tampaknya ditulis langsung di kode.",
                    "Simpan rahasia di environment variable atau secret manager."));
        }
        if (line.contains("System.out.println") || line.contains("console.log") || lower.contains("print(")) {
            findings.add(new ReviewFinding(Severity.WARNING, "Gaya", number,
                    "Ada keluaran debug yang tertinggal.",
                    "Gunakan logger, atau hapus sebelum rilis."));
        }
        if (line.contains("TODO")) {
            findings.add(new ReviewFinding(Severity.INFO, "Pemeliharaan", number,
                    "Masih ada catatan TODO.",
                    "Selesaikan atau jadikan tugas terpisah."));
        }
    }
}
