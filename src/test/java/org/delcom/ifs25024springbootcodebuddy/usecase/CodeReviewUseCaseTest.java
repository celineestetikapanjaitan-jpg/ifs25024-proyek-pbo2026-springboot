package org.delcom.ifs25024springbootcodebuddy.usecase;

import org.delcom.ifs25024springbootcodebuddy.adapter.repository.CodeReviewRepository;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.AiReviewResult;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.CodeReview;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.ReviewFinding;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.ReviewLevel;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.ReviewLevelFilter;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.Severity;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.SortOption;
import org.delcom.ifs25024springbootcodebuddy.domain.exception.EntityNotFoundException;
import org.delcom.ifs25024springbootcodebuddy.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CodeReviewUseCaseTest {

    private static final int ME = 1;
    private static final int OTHER = 2;
    private static final String CODE = "int a = 1;";

    private CodeReviewUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new CodeReviewUseCase(new CodeReviewRepository());
    }

    private static AiReviewResult result(int score, Severity... severities) {
        return new AiReviewResult("ringkasan", score,
                java.util.Arrays.stream(severities)
                        .map(s -> new ReviewFinding(s, "Umum", 1, "pesan", "saran"))
                        .toList());
    }

    @Test
    void attachImageSetsReplacesAndClearsOnlyForOwner() throws Exception {
        CodeReview review = useCase.addReview(ME, "J", "Java", CODE, result(50));

        assertEquals("a.png", useCase.attachImage(ME, review.getId(), "a.png").getImagePath());
        assertEquals("b.png", useCase.attachImage(ME, review.getId(), "b.png").getImagePath());
        assertEquals(null, useCase.attachImage(ME, review.getId(), null).getImagePath());
        assertThrows(EntityNotFoundException.class, () -> useCase.attachImage(OTHER, review.getId(), "x.png"));
        assertThrows(EntityNotFoundException.class, () -> useCase.attachImage(ME, 99, "x.png"));
    }

    @Test
    void addReviewTrimsTitleAndStoresForUser() throws Exception {
        CodeReview review = useCase.addReview(ME, "  Login  ", "Java", CODE, result(88, Severity.INFO));
        assertEquals("Login", review.getTitle());
        assertEquals(ME, review.getUserId());
        assertEquals(88, review.getScore());
        assertEquals(1, useCase.getReviews(ME).size());
        assertTrue(useCase.getReviews(OTHER).isEmpty());
        assertEquals(review.getId(), useCase.getReview(ME, review.getId()).getId());
    }

    @Test
    void addReviewRejectsInvalidInput() {
        assertEquals("Judul tidak boleh kosong",
                assertThrows(ValidationException.class, () -> useCase.addReview(ME, null, "Java", CODE, result(1)))
                        .getMessage());
        assertThrows(ValidationException.class, () -> useCase.addReview(ME, "   ", "Java", CODE, result(1)));
        assertEquals("Judul maksimal 100 karakter", assertThrows(ValidationException.class,
                () -> useCase.addReview(ME, "x".repeat(101), "Java", CODE, result(1))).getMessage());
        assertEquals("Pilih bahasa pemrograman", assertThrows(ValidationException.class,
                () -> useCase.addReview(ME, "J", null, CODE, result(1))).getMessage());
        assertThrows(ValidationException.class, () -> useCase.addReview(ME, "J", "Brainfuck", CODE, result(1)));
        assertEquals("Kode tidak boleh kosong", assertThrows(ValidationException.class,
                () -> useCase.addReview(ME, "J", "Java", null, result(1))).getMessage());
        assertThrows(ValidationException.class, () -> useCase.addReview(ME, "J", "Java", "  \n ", result(1)));
        assertEquals("Kode maksimal 20000 karakter", assertThrows(ValidationException.class,
                () -> useCase.addReview(ME, "J", "Java", "x".repeat(20_001), result(1))).getMessage());
        assertEquals("Belum ada hasil review AI untuk disimpan", assertThrows(ValidationException.class,
                () -> useCase.addReview(ME, "J", "Java", CODE, null)).getMessage());
        assertTrue(useCase.getReviews(ME).isEmpty());
    }

    @Test
    void titleAndCodeAtLimitsAreAccepted() throws Exception {
        useCase.addReview(ME, "x".repeat(100), "Java", "x".repeat(20_000), result(1));
        assertEquals(1, useCase.getReviews(ME).size());
    }

    @Test
    void getReviewAndRemoveAreScopedToOwner() throws Exception {
        CodeReview mine = useCase.addReview(ME, "Milik saya", "Java", CODE, result(1));
        EntityNotFoundException ex = assertThrows(EntityNotFoundException.class,
                () -> useCase.getReview(OTHER, mine.getId()));
        assertEquals("Review dengan ID " + mine.getId() + " tidak ditemukan.", ex.getMessage());
        assertThrows(EntityNotFoundException.class, () -> useCase.removeReview(OTHER, mine.getId()));
        assertThrows(EntityNotFoundException.class, () -> useCase.removeReview(ME, 99));
        useCase.removeReview(ME, mine.getId());
        assertTrue(useCase.getReviews(ME).isEmpty());
    }

    @Test
    void renameReviewValidatesAndIsScopedToOwner() throws Exception {
        CodeReview mine = useCase.addReview(ME, "Lama", "Java", CODE, result(1));
        assertEquals("Baru", useCase.renameReview(ME, mine.getId(), "  Baru ").getTitle());
        assertEquals("Baru", useCase.getReview(ME, mine.getId()).getTitle());
        assertThrows(ValidationException.class, () -> useCase.renameReview(ME, mine.getId(), " "));
        assertThrows(EntityNotFoundException.class, () -> useCase.renameReview(OTHER, mine.getId(), "X"));
        assertEquals("Baru", useCase.getReview(ME, mine.getId()).getTitle());
    }

    @Test
    void listReviewsSearchesFiltersAndSorts() throws Exception {
        useCase.addReview(ME, "Validasi Login", "Java", CODE, result(90));
        useCase.addReview(ME, "Query laporan", "SQL", CODE, result(55));
        useCase.addReview(ME, "Parser JSON", "Python", CODE, result(20));
        useCase.addReview(OTHER, "Milik lain", "Java", CODE, result(90));

        assertEquals(3, useCase.listReviews(ME, null, ReviewLevelFilter.ALL, SortOption.NEWEST_FIRST).size());
        assertEquals(List.of("Parser JSON", "Query laporan", "Validasi Login"),
                titles(useCase.listReviews(ME, "", ReviewLevelFilter.ALL, SortOption.NEWEST_FIRST)));
        assertEquals(List.of("Validasi Login"),
                titles(useCase.listReviews(ME, " LOGIN ", ReviewLevelFilter.ALL, SortOption.NEWEST_FIRST)));
        assertEquals(List.of("Query laporan"),
                titles(useCase.listReviews(ME, "sql", ReviewLevelFilter.ALL, SortOption.NEWEST_FIRST)));
        assertEquals(List.of("Validasi Login"),
                titles(useCase.listReviews(ME, "", ReviewLevelFilter.GOOD, SortOption.NEWEST_FIRST)));
        assertEquals(List.of("Query laporan"),
                titles(useCase.listReviews(ME, "", ReviewLevelFilter.FAIR, SortOption.NEWEST_FIRST)));
        assertEquals(List.of("Parser JSON"),
                titles(useCase.listReviews(ME, "", ReviewLevelFilter.POOR, SortOption.NEWEST_FIRST)));
        assertEquals(List.of("Validasi Login", "Query laporan", "Parser JSON"),
                titles(useCase.listReviews(ME, "", ReviewLevelFilter.ALL, SortOption.SCORE_DESC)));
        assertTrue(useCase.listReviews(ME, "tidak ada", ReviewLevelFilter.ALL, SortOption.NEWEST_FIRST).isEmpty());
    }

    @Test
    void statisticsAreComputedPerUser() throws Exception {
        assertEquals(0, useCase.getAverageScore(ME));
        useCase.addReview(ME, "A", "Java", CODE, result(90, Severity.CRITICAL, Severity.WARNING));
        useCase.addReview(ME, "B", "Java", CODE, result(45, Severity.CRITICAL, Severity.INFO));
        useCase.addReview(OTHER, "C", "Java", CODE, result(10, Severity.CRITICAL));
        assertEquals(68, useCase.getAverageScore(ME));
        assertEquals(1L, useCase.countByLevel(ME, ReviewLevel.GOOD));
        assertEquals(1L, useCase.countByLevel(ME, ReviewLevel.POOR));
        assertEquals(0L, useCase.countByLevel(ME, ReviewLevel.FAIR));
        assertEquals(2L, useCase.countFindings(ME, Severity.CRITICAL));
        assertEquals(1L, useCase.countFindings(ME, Severity.WARNING));
        assertEquals(1L, useCase.countFindings(ME, Severity.INFO));
        assertEquals(0L, useCase.countFindings(999, Severity.INFO));
    }

    @Test
    void supportedLanguagesContainCommonOnes() {
        assertTrue(CodeReviewUseCase.SUPPORTED_LANGUAGES.contains("Java"));
        assertTrue(CodeReviewUseCase.SUPPORTED_LANGUAGES.contains("Lainnya"));
    }

    private static List<String> titles(List<CodeReview> reviews) {
        return reviews.stream().map(CodeReview::getTitle).toList();
    }
}
