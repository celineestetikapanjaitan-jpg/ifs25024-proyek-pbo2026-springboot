package org.delcom.ifs25024springbootcodebuddy.domain.repository;

import org.delcom.ifs25024springbootcodebuddy.domain.entity.AiReviewResult;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.CodeReview;

import java.util.List;

/**
 * Port spesifik review kode yang memperluas generic {@link IRepository}.
 * ID dibuat otomatis oleh implementasi, sehingga penyimpanan memakai method khusus.
 */
public interface ICodeReviewRepository extends IRepository<CodeReview, Integer> {

    /** Menyimpan review baru milik user dan mengembalikannya lengkap dengan ID. */
    CodeReview save(int userId, String title, String language, String sourceCode, AiReviewResult result);

    /** Mengambil semua review milik satu user, urut dari yang terbaru (created_at DESC, id DESC) pada implementasi JDBC. */
    List<CodeReview> findByUserId(int userId);
}
