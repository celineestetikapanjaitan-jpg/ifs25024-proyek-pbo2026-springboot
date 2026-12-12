package org.delcom.ifs25024springbootcodebuddy.domain.entity;

import java.util.Comparator;

/**
 * Kriteria pengurutan review. Setiap opsi membawa comparator-nya sendiri
 * sehingga aturan pengurutan terpusat di domain.
 */
public enum SortOption {
    /** Review terbaru lebih dulu (default). */
    NEWEST_FIRST(Comparator.comparing(CodeReview::getCreatedAt).thenComparingInt(CodeReview::getId).reversed()),
    /** Review terlama lebih dulu. */
    OLDEST_FIRST(Comparator.comparing(CodeReview::getCreatedAt).thenComparingInt(CodeReview::getId)),
    /** Skor dari yang terendah. */
    SCORE_ASC(Comparator.comparingInt(CodeReview::getScore)),
    /** Skor dari yang tertinggi. */
    SCORE_DESC(Comparator.comparingInt(CodeReview::getScore).reversed()),
    /** Judul A sampai Z, tidak peduli huruf besar atau kecil. */
    TITLE_ASC(Comparator.comparing(CodeReview::getTitle, String.CASE_INSENSITIVE_ORDER));

    private final Comparator<CodeReview> comparator;

    SortOption(Comparator<CodeReview> comparator) {
        this.comparator = comparator;
    }

    /** Mengembalikan comparator yang sesuai dengan opsi ini. */
    public Comparator<CodeReview> comparator() {
        return comparator;
    }
}
