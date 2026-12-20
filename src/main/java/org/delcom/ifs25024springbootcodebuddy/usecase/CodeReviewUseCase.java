package org.delcom.ifs25024springbootcodebuddy.usecase;

import org.delcom.ifs25024springbootcodebuddy.domain.entity.AiReviewResult;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.CodeReview;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.ReviewLevel;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.ReviewLevelFilter;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.Severity;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.SortOption;
import org.delcom.ifs25024springbootcodebuddy.domain.exception.EntityNotFoundException;
import org.delcom.ifs25024springbootcodebuddy.domain.exception.ValidationException;
import org.delcom.ifs25024springbootcodebuddy.domain.repository.ICodeReviewRepository;

import java.util.List;
import java.util.Locale;

/**
 * Use case riwayat review kode. Semua operasi dibatasi per user: user hanya dapat
 * melihat, mengubah judul, dan menghapus review miliknya sendiri.
 * Tidak ada I/O di sini; kegagalan dilempar sebagai checked exception domain.
 */
public class CodeReviewUseCase {

    /** Bahasa pemrograman yang tersedia di pilihan. */
    public static final List<String> SUPPORTED_LANGUAGES = List.of(
            "Java", "Python", "JavaScript", "TypeScript", "C", "C++", "C#", "PHP", "Go", "SQL", "Lainnya");

    public static final int MAX_TITLE_LENGTH = 100;
    public static final int MAX_CODE_LENGTH = 20_000;

    private final ICodeReviewRepository repository;

    public CodeReviewUseCase(ICodeReviewRepository repository) {
        this.repository = repository;
    }

    /** Mengambil semua review milik user. */
    public List<CodeReview> getReviews(int userId) {
        return repository.findByUserId(userId);
    }

    /** Mengambil satu review milik user; melempar exception jika tidak ada atau bukan miliknya. */
    public CodeReview getReview(int userId, int id) throws EntityNotFoundException {
        return findOwned(userId, id);
    }

    /** Menyimpan hasil review AI sebagai review milik user setelah validasi. */
    public CodeReview addReview(int userId, String title, String language, String sourceCode,
                                AiReviewResult result) throws ValidationException {
        validateInput(title, language, sourceCode);
        if (result == null) {
            throw new ValidationException("Belum ada hasil review AI untuk disimpan");
        }
        return repository.save(userId, title.trim(), language, sourceCode, result);
    }

    /** Mengubah judul review milik user. */
    public CodeReview renameReview(int userId, int id, String title)
            throws ValidationException, EntityNotFoundException {
        CodeReview review = findOwned(userId, id);
        validateTitle(title);
        review.changeTitle(title.trim());
        repository.update(review);
        return review;
    }

    /** Memasang (atau mengganti) gambar lampiran pada review milik user; null berarti tanpa gambar. */
    public CodeReview attachImage(int userId, int id, String imagePath) throws EntityNotFoundException {
        CodeReview review = findOwned(userId, id);
        review.changeImagePath(imagePath);
        repository.update(review);
        return review;
    }

    /** Menghapus review milik user; melempar exception jika tidak ada atau bukan miliknya. */
    public void removeReview(int userId, int id) throws EntityNotFoundException {
        findOwned(userId, id);
        repository.deleteById(id);
    }

    /**
     * Daftar review user untuk tampilan: dicari dengan kata kunci pada judul atau bahasa (boleh kosong),
     * disaring menurut penilaian, lalu diurutkan. Urutan bawaan yang dipakai view adalah terbaru lebih dulu.
     */
    public List<CodeReview> listReviews(int userId, String keyword, ReviewLevelFilter levelFilter,
                                        SortOption sortOption) {
        String lowerKeyword = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        return repository.findByUserId(userId).stream()
                .filter(r -> r.getTitle().toLowerCase(Locale.ROOT).contains(lowerKeyword)
                        || r.getLanguage().toLowerCase(Locale.ROOT).contains(lowerKeyword))
                .filter(levelFilter::matches)
                .sorted(sortOption.comparator())
                .toList();
    }

    /** Rata-rata skor semua review user, dibulatkan; 0 bila belum ada review. */
    public int getAverageScore(int userId) {
        return (int) Math.round(repository.findByUserId(userId).stream()
                .mapToInt(CodeReview::getScore)
                .average()
                .orElse(0));
    }

    /** Jumlah review user dengan penilaian tertentu. */
    public long countByLevel(int userId, ReviewLevel level) {
        return repository.findByUserId(userId).stream().filter(r -> r.level() == level).count();
    }

    /** Jumlah seluruh temuan dengan tingkat keseriusan tertentu pada semua review user. */
    public long countFindings(int userId, Severity severity) {
        return repository.findByUserId(userId).stream().mapToLong(r -> r.countFindings(severity)).sum();
    }

    private CodeReview findOwned(int userId, int id) throws EntityNotFoundException {
        return repository.findById(id)
                .filter(r -> r.getUserId() == userId)
                .orElseThrow(() -> new EntityNotFoundException(id));
    }

    /** Memeriksa input review tanpa menyimpan apa pun. */
    public void validateInput(String title, String language, String sourceCode) throws ValidationException {
        validateTitle(title);
        validateCode(language, sourceCode);
    }

    /** Memeriksa judul: tidak kosong dan tidak lebih dari {@value #MAX_TITLE_LENGTH} karakter. */
    public void validateTitle(String title) throws ValidationException {
        if (title == null || title.trim().isEmpty()) {
            throw new ValidationException("Judul tidak boleh kosong");
        }
        if (title.trim().length() > MAX_TITLE_LENGTH) {
            throw new ValidationException("Judul maksimal " + MAX_TITLE_LENGTH + " karakter");
        }
    }

    /** Memeriksa bahasa dan kode: bahasa harus dipilih, kode tidak kosong dan tidak terlalu panjang. */
    public void validateCode(String language, String sourceCode) throws ValidationException {
        if (language == null || !SUPPORTED_LANGUAGES.contains(language)) {
            throw new ValidationException("Pilih bahasa pemrograman");
        }
        if (sourceCode == null || sourceCode.trim().isEmpty()) {
            throw new ValidationException("Kode tidak boleh kosong");
        }
        if (sourceCode.length() > MAX_CODE_LENGTH) {
            throw new ValidationException("Kode maksimal " + MAX_CODE_LENGTH + " karakter");
        }
    }
}
