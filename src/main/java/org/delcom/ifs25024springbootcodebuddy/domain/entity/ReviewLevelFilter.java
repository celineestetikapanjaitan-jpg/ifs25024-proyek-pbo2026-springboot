package org.delcom.ifs25024springbootcodebuddy.domain.entity;

/** Filter penilaian untuk daftar review: semua, atau hanya satu penilaian. */
public enum ReviewLevelFilter {
    ALL(null),
    GOOD(ReviewLevel.GOOD),
    FAIR(ReviewLevel.FAIR),
    POOR(ReviewLevel.POOR);

    private final ReviewLevel level;

    ReviewLevelFilter(ReviewLevel level) {
        this.level = level;
    }

    /** True bila review lolos filter ini. */
    public boolean matches(CodeReview review) {
        return level == null || review.level() == level;
    }
}
