package org.delcom.ifs25024springbootcodebuddy.domain.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntityTest {

    private static ReviewFinding finding(Severity severity) {
        return new ReviewFinding(severity, "Keamanan", 3, "pesan", "saran");
    }

    private static AiReviewResult result(int score, ReviewFinding... findings) {
        return new AiReviewResult("ringkasan", score, List.of(findings));
    }

    @Test
    void codeReviewKeepsFields() {
        LocalDateTime at = LocalDateTime.of(2026, 1, 2, 3, 4);
        CodeReview review = new CodeReview(1, 7, "Login", "Java", "a\nb\nc",
                result(90, finding(Severity.WARNING)), at);
        assertEquals(1, review.getId());
        assertEquals(7, review.getUserId());
        assertEquals("Login", review.getTitle());
        assertEquals("Java", review.getLanguage());
        assertEquals("a\nb\nc", review.getSourceCode());
        assertEquals("ringkasan", review.getSummary());
        assertEquals(90, review.getScore());
        assertEquals(1, review.getFindings().size());
        assertEquals(at, review.getCreatedAt());
        assertEquals(3L, review.lineCount());
        assertNotNull(new CodeReview(2, 7, "x", "Go", "x", result(10)).getCreatedAt());
    }

    @Test
    void codeReviewCanChangeTitleAndCountsFindings() {
        CodeReview review = new CodeReview(1, 1, "Lama", "Java", "x",
                result(40, finding(Severity.CRITICAL), finding(Severity.CRITICAL), finding(Severity.INFO)));
        assertNull(review.getImagePath());
        review.changeImagePath("a.png");
        assertEquals("a.png", review.getImagePath());
        review.changeTitle("Baru");
        assertEquals("Baru", review.getTitle());
        assertEquals(2L, review.countFindings(Severity.CRITICAL));
        assertEquals(1L, review.countFindings(Severity.INFO));
        assertEquals(0L, review.countFindings(Severity.WARNING));
        assertEquals(ReviewLevel.POOR, review.level());
    }

    @Test
    void aiReviewResultIsImmutableAndCounts() {
        List<ReviewFinding> source = new ArrayList<>(List.of(finding(Severity.WARNING)));
        AiReviewResult copy = new AiReviewResult("s", 70, source);
        source.add(finding(Severity.INFO));
        assertEquals(1, copy.findings().size());
        assertEquals(1L, copy.count(Severity.WARNING));
        assertEquals(0L, copy.count(Severity.CRITICAL));
        assertThrows(UnsupportedOperationException.class, () -> copy.findings().add(finding(Severity.INFO)));
        assertEquals(new AiReviewResult("s", 70, List.of(finding(Severity.WARNING))), copy);
    }

    @Test
    void reviewFindingKeepsValues() {
        ReviewFinding f = new ReviewFinding(Severity.CRITICAL, "Keamanan", 12, "SQL injection", "Pakai PreparedStatement");
        assertEquals(Severity.CRITICAL, f.severity());
        assertEquals("Keamanan", f.category());
        assertEquals(12, f.line());
        assertEquals("SQL injection", f.message());
        assertEquals("Pakai PreparedStatement", f.suggestion());
    }

    @Test
    void levelFromScoreUsesBoundaries() {
        assertEquals(ReviewLevel.GOOD, ReviewLevel.fromScore(100));
        assertEquals(ReviewLevel.GOOD, ReviewLevel.fromScore(80));
        assertEquals(ReviewLevel.FAIR, ReviewLevel.fromScore(79));
        assertEquals(ReviewLevel.FAIR, ReviewLevel.fromScore(50));
        assertEquals(ReviewLevel.POOR, ReviewLevel.fromScore(49));
        assertEquals(ReviewLevel.POOR, ReviewLevel.fromScore(0));
    }

    @Test
    void levelFilterMatchesReviews() {
        CodeReview good = new CodeReview(1, 1, "a", "Java", "x", result(95));
        CodeReview fair = new CodeReview(2, 1, "b", "Java", "x", result(60));
        CodeReview poor = new CodeReview(3, 1, "c", "Java", "x", result(10));
        assertTrue(ReviewLevelFilter.ALL.matches(good) && ReviewLevelFilter.ALL.matches(fair)
                && ReviewLevelFilter.ALL.matches(poor));
        assertTrue(ReviewLevelFilter.GOOD.matches(good));
        assertFalse(ReviewLevelFilter.GOOD.matches(fair));
        assertTrue(ReviewLevelFilter.FAIR.matches(fair));
        assertFalse(ReviewLevelFilter.FAIR.matches(poor));
        assertTrue(ReviewLevelFilter.POOR.matches(poor));
        assertFalse(ReviewLevelFilter.POOR.matches(good));
        assertEquals(ReviewLevelFilter.POOR, ReviewLevelFilter.valueOf("POOR"));
        assertEquals(4, ReviewLevelFilter.values().length);
    }

    @Test
    void sortOptionsOrderReviews() {
        CodeReview a = new CodeReview(1, 1, "beta", "Java", "x", result(70));
        CodeReview b = new CodeReview(2, 1, "Alpha", "Java", "x", result(30));
        CodeReview c = new CodeReview(3, 1, "gamma", "Java", "x", result(90));
        assertEquals(List.of(2, 1, 3), ids(sorted(SortOption.SCORE_ASC, a, b, c)));
        assertEquals(List.of(3, 1, 2), ids(sorted(SortOption.SCORE_DESC, a, b, c)));
        assertEquals(List.of(2, 1, 3), ids(sorted(SortOption.TITLE_ASC, a, b, c)));
    }

    @Test
    void newestAndOldestFirstUseCreatedAtThenId() {
        CodeReview old = new CodeReview(1, 1, "old", "Java", "x", result(1), LocalDateTime.of(2026, 1, 1, 8, 0));
        CodeReview newer = new CodeReview(2, 1, "new", "Java", "x", result(1), LocalDateTime.of(2026, 1, 2, 8, 0));
        CodeReview tie = new CodeReview(3, 1, "tie", "Java", "x", result(1), LocalDateTime.of(2026, 1, 2, 8, 0));
        assertEquals(List.of(3, 2, 1), ids(sorted(SortOption.NEWEST_FIRST, old, newer, tie)));
        assertEquals(List.of(1, 2, 3), ids(sorted(SortOption.OLDEST_FIRST, tie, newer, old)));
    }

    @Test
    void userKeepsFieldsAndCanChange() {
        User user = new User(3, "celine", "hash", "Celine", Role.USER, null);
        assertEquals(3, user.getId());
        assertEquals("celine", user.getUsername());
        assertEquals("hash", user.getPasswordHash());
        assertEquals("Celine", user.getFullName());
        assertEquals(Role.USER, user.getRole());
        assertNull(user.getPhotoPath());
        user.changePasswordHash("h2");
        user.changeFullName("C");
        user.changePhotoPath("p.png");
        assertEquals("h2", user.getPasswordHash());
        assertEquals("C", user.getFullName());
        assertEquals("p.png", user.getPhotoPath());
    }

    @Test
    void enumsHaveExpectedValues() {
        assertEquals(2, Role.values().length);
        assertEquals(Role.ADMIN, Role.valueOf("ADMIN"));
        assertEquals(3, Severity.values().length);
        assertEquals(Severity.CRITICAL, Severity.valueOf("CRITICAL"));
        assertEquals(ReviewLevel.GOOD, ReviewLevel.valueOf("GOOD"));
        assertEquals(SortOption.SCORE_ASC, SortOption.valueOf("SCORE_ASC"));
    }

    private static List<CodeReview> sorted(SortOption option, CodeReview... items) {
        List<CodeReview> list = new ArrayList<>(List.of(items));
        list.sort(option.comparator());
        return list;
    }

    private static List<Integer> ids(List<CodeReview> list) {
        return list.stream().map(CodeReview::getId).toList();
    }
}
