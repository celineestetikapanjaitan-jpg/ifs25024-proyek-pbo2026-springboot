package org.delcom.ifs25024springbootcodebuddy.adapter.presenter;

import org.delcom.ifs25024springbootcodebuddy.domain.entity.CodeReview;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.ReviewFinding;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.ReviewLevel;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.ReviewLevelFilter;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.Role;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.Severity;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.SortOption;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Presenter yang memformat data dari use case menjadi teks siap tampil.
 * Memisahkan urusan tampilan dari entity, use case, dan view.
 */
public class ReviewPresenter {

    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private static final Map<SortOption, String> SORT_LABELS = Map.of(
            SortOption.NEWEST_FIRST, "Terbaru",
            SortOption.OLDEST_FIRST, "Terlama",
            SortOption.SCORE_ASC, "Skor terendah",
            SortOption.SCORE_DESC, "Skor tertinggi",
            SortOption.TITLE_ASC, "Judul A-Z"
    );

    private static final Map<ReviewLevelFilter, String> FILTER_LABELS = Map.of(
            ReviewLevelFilter.ALL, "Semua",
            ReviewLevelFilter.GOOD, "Baik",
            ReviewLevelFilter.FAIR, "Cukup",
            ReviewLevelFilter.POOR, "Perlu perbaikan"
    );

    private static final Map<ReviewLevel, String> LEVEL_LABELS = Map.of(
            ReviewLevel.GOOD, "Baik",
            ReviewLevel.FAIR, "Cukup",
            ReviewLevel.POOR, "Perlu perbaikan"
    );

    private static final Map<Severity, String> SEVERITY_LABELS = Map.of(
            Severity.INFO, "Info",
            Severity.WARNING, "Peringatan",
            Severity.CRITICAL, "Kritis"
    );

    /** Skor ditampilkan dengan penyebut, mis. 85/100. */
    public String formatScore(int score) {
        return score + "/100";
    }

    /** Nama peran dalam bahasa Indonesia. */
    public String formatRole(Role role) {
        return role == Role.ADMIN ? "Admin" : "Pengguna";
    }

    /** Memformat waktu pencatatan. */
    public String formatCreatedAt(CodeReview review) {
        return review.getCreatedAt().format(DATE_TIME_FORMAT);
    }

    /** Label opsi pengurutan untuk ditampilkan di UI. */
    public String formatSortOption(SortOption option) {
        return SORT_LABELS.get(option);
    }

    /** Label filter penilaian untuk ditampilkan di UI. */
    public String formatLevelFilter(ReviewLevelFilter filter) {
        return FILTER_LABELS.get(filter);
    }

    /** Label penilaian (Baik, Cukup, Perlu perbaikan). */
    public String formatLevel(ReviewLevel level) {
        return LEVEL_LABELS.get(level);
    }

    /** Label tingkat keseriusan temuan. */
    public String formatSeverity(Severity severity) {
        return SEVERITY_LABELS.get(severity);
    }

    /** Lokasi temuan: "Baris 12", atau "Umum" bila berlaku untuk seluruh kode. */
    public String formatLine(ReviewFinding finding) {
        return finding.line() > 0 ? "Baris " + finding.line() : "Umum";
    }

    /** Satu temuan menjadi teks: [Kritis] Keamanan (Baris 3): pesan. */
    public String formatFinding(ReviewFinding finding) {
        return "[" + formatSeverity(finding.severity()) + "] " + finding.category()
                + " (" + formatLine(finding) + "): " + finding.message();
    }

    /** Daftar temuan menjadi teks multi-baris; pesan kosong jika tidak ada temuan. */
    public String formatFindings(List<ReviewFinding> findings) {
        if (findings.isEmpty()) {
            return "- Tidak ada temuan";
        }
        return findings.stream().map(this::formatFinding).collect(Collectors.joining("\n"));
    }

    /** URL publik file upload, atau null bila belum ada file. */
    public String uploadUrl(String path) {
        return path == null || path.isBlank() ? null : "/uploads/" + path;
    }

    /** Satu review menjadi baris teks: [id] judul | bahasa | skor | [penilaian]. */
    public String format(CodeReview review) {
        return String.format(
                "[%d] %s | %s | %s | [%s]",
                review.getId(),
                review.getTitle(),
                review.getLanguage(),
                formatScore(review.getScore()),
                formatLevel(review.level())
        );
    }

    /** Rata-rata skor: Rata-rata skor: 85/100 */
    public String showAverage(int average) {
        return "Rata-rata skor: " + formatScore(average);
    }

    /** Pesan sukses setelah menyimpan review. */
    public String showSaveSuccess(CodeReview review) {
        return "Berhasil menyimpan review: " + format(review);
    }

    /** Pesan sukses setelah menghapus review. */
    public String showRemoveSuccess() {
        return "Berhasil menghapus review.";
    }

    /** Pesan gagal saat menghapus review yang tidak ada. */
    public String showRemoveFailed(int id) {
        return String.format("[!] Gagal menghapus review dengan ID: %d.", id);
    }

    /** Pesan validasi dari domain. */
    public String showValidationError(String message) {
        return "[!] " + message;
    }
}
