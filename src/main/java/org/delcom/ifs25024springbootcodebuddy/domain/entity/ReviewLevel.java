package org.delcom.ifs25024springbootcodebuddy.domain.entity;

/** Penilaian umum sebuah review berdasarkan skornya. */
public enum ReviewLevel {
    /** Skor 80 ke atas. */
    GOOD,
    /** Skor 50 sampai 79. */
    FAIR,
    /** Skor di bawah 50. */
    POOR;

    public static final int GOOD_MIN_SCORE = 80;
    public static final int FAIR_MIN_SCORE = 50;

    /** Menentukan penilaian dari skor 0 sampai 100. */
    public static ReviewLevel fromScore(int score) {
        if (score >= GOOD_MIN_SCORE) {
            return GOOD;
        }
        return score >= FAIR_MIN_SCORE ? FAIR : POOR;
    }
}
