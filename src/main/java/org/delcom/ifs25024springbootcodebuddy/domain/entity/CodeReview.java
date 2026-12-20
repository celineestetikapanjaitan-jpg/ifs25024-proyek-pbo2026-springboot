package org.delcom.ifs25024springbootcodebuddy.domain.entity;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Entity inti: satu hasil review kode milik satu pengguna (kode asli, skor, ringkasan, dan temuan AI).
 * Berada di layer domain, bebas dari urusan tampilan maupun penyimpanan.
 */
public class CodeReview {
    private final int id;
    private final int userId;
    private String title;
    private final String language;
    private final String sourceCode;
    private final String summary;
    /** Skor kualitas kode, 0 sampai 100. */
    private final int score;
    private final List<ReviewFinding> findings;
    private final LocalDateTime createdAt;
    /** Jalur file gambar lampiran (mis. tangkapan layar kode atau error); null bila tidak ada. */
    private String imagePath;

    /** Membuat review baru yang dicatat pada waktu sekarang. */
    public CodeReview(int id, int userId, String title, String language, String sourceCode,
                      AiReviewResult result) {
        this(id, userId, title, language, sourceCode, result, LocalDateTime.now());
    }

    /** Membuat review dengan waktu pencatatan yang sudah ditentukan. */
    public CodeReview(int id, int userId, String title, String language, String sourceCode,
                      AiReviewResult result, LocalDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.title = title;
        this.language = language;
        this.sourceCode = sourceCode;
        this.summary = result.summary();
        this.score = result.score();
        this.findings = result.findings();
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public int getUserId() {
        return userId;
    }

    public String getTitle() {
        return title;
    }

    public String getLanguage() {
        return language;
    }

    public String getSourceCode() {
        return sourceCode;
    }

    public String getSummary() {
        return summary;
    }

    public int getScore() {
        return score;
    }

    public List<ReviewFinding> getFindings() {
        return findings;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void changeImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public void changeTitle(String title) {
        this.title = title;
    }

    /** Penilaian umum berdasarkan skor. */
    public ReviewLevel level() {
        return ReviewLevel.fromScore(score);
    }

    /** Jumlah temuan dengan tingkat keseriusan tertentu. */
    public long countFindings(Severity severity) {
        return findings.stream().filter(f -> f.severity() == severity).count();
    }

    /** Jumlah baris pada kode yang direview. */
    public long lineCount() {
        return sourceCode.lines().count();
    }
}
