package org.delcom.ifs25024springbootcodebuddy.adapter.presenter;

import org.delcom.ifs25024springbootcodebuddy.domain.entity.AiReviewResult;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.CodeReview;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.ReviewFinding;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.ReviewLevel;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.ReviewLevelFilter;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.Role;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.Severity;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.SortOption;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class ReviewPresenterTest {

    private final ReviewPresenter presenter = new ReviewPresenter();
    private final ReviewFinding critical =
            new ReviewFinding(Severity.CRITICAL, "Keamanan", 3, "Sandi bocor", "Pakai env");
    private final ReviewFinding general = new ReviewFinding(Severity.INFO, "Umum", 0, "Catatan", "");
    private final CodeReview review = new CodeReview(7, 1, "Login", "Java", "kode",
            new AiReviewResult("ringkas", 85, List.of(critical)), LocalDateTime.of(2026, 1, 2, 3, 4));

    @Test
    void formatsScoreRoleAndDate() {
        assertEquals("85/100", presenter.formatScore(85));
        assertEquals("Admin", presenter.formatRole(Role.ADMIN));
        assertEquals("Pengguna", presenter.formatRole(Role.USER));
        assertEquals("02/01/2026 03:04", presenter.formatCreatedAt(review));
    }

    @Test
    void everyEnumHasALabel() {
        for (SortOption option : SortOption.values()) {
            assertNotNull(presenter.formatSortOption(option));
        }
        for (ReviewLevelFilter filter : ReviewLevelFilter.values()) {
            assertNotNull(presenter.formatLevelFilter(filter));
        }
        for (ReviewLevel level : ReviewLevel.values()) {
            assertNotNull(presenter.formatLevel(level));
        }
        for (Severity severity : Severity.values()) {
            assertNotNull(presenter.formatSeverity(severity));
        }
        assertEquals("Skor terendah", presenter.formatSortOption(SortOption.SCORE_ASC));
        assertEquals("Perlu perbaikan", presenter.formatLevelFilter(ReviewLevelFilter.POOR));
        assertEquals("Baik", presenter.formatLevel(ReviewLevel.GOOD));
        assertEquals("Kritis", presenter.formatSeverity(Severity.CRITICAL));
    }

    @Test
    void formatsFindings() {
        assertEquals("Baris 3", presenter.formatLine(critical));
        assertEquals("Umum", presenter.formatLine(general));
        assertEquals("[Kritis] Keamanan (Baris 3): Sandi bocor", presenter.formatFinding(critical));
        assertEquals("[Kritis] Keamanan (Baris 3): Sandi bocor\n[Info] Umum (Umum): Catatan",
                presenter.formatFindings(List.of(critical, general)));
        assertEquals("- Tidak ada temuan", presenter.formatFindings(List.of()));
    }

    @Test
    void formatsUploadUrl() {
        assertNull(presenter.uploadUrl(null));
        assertNull(presenter.uploadUrl("  "));
        assertEquals("/uploads/a.png", presenter.uploadUrl("a.png"));
    }

    @Test
    void formatsMessages() {
        assertEquals("[7] Login | Java | 85/100 | [Baik]", presenter.format(review));
        assertEquals("Rata-rata skor: 68/100", presenter.showAverage(68));
        assertEquals("Berhasil menyimpan review: [7] Login | Java | 85/100 | [Baik]",
                presenter.showSaveSuccess(review));
        assertEquals("Berhasil menghapus review.", presenter.showRemoveSuccess());
        assertEquals("[!] Gagal menghapus review dengan ID: 9.", presenter.showRemoveFailed(9));
        assertEquals("[!] Judul tidak boleh kosong", presenter.showValidationError("Judul tidak boleh kosong"));
    }
}
