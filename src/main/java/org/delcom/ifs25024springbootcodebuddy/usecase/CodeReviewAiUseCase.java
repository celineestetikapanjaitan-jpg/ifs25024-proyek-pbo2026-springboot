package org.delcom.ifs25024springbootcodebuddy.usecase;

import org.delcom.ifs25024springbootcodebuddy.domain.entity.AiReviewResult;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.CodeReview;
import org.delcom.ifs25024springbootcodebuddy.domain.exception.AiServiceException;
import org.delcom.ifs25024springbootcodebuddy.domain.exception.ValidationException;
import org.delcom.ifs25024springbootcodebuddy.domain.repository.ICodeReviewAiService;

/**
 * Use case review kode oleh AI: meminta layanan AI me-review kode, merapikan hasilnya,
 * lalu menyimpannya lewat {@link CodeReviewUseCase} agar validasi dan aturan milik user tetap sama.
 */
public class CodeReviewAiUseCase {

    static final String EMPTY_SUMMARY = "AI tidak memberikan ringkasan.";

    private final ICodeReviewAiService aiService;
    private final CodeReviewUseCase reviewUseCase;

    public CodeReviewAiUseCase(ICodeReviewAiService aiService, CodeReviewUseCase reviewUseCase) {
        this.aiService = aiService;
        this.reviewUseCase = reviewUseCase;
    }

    /** Meminta AI me-review kode; hasilnya belum disimpan. Skor dipaksa berada di 0 sampai 100. */
    public AiReviewResult review(String language, String sourceCode) throws ValidationException, AiServiceException {
        reviewUseCase.validateCode(language, sourceCode);
        AiReviewResult raw = aiService.review(language, sourceCode);
        String summary = raw.summary() == null || raw.summary().isBlank() ? EMPTY_SUMMARY : raw.summary().trim();
        int score = Math.max(0, Math.min(100, raw.score()));
        return new AiReviewResult(summary, score, raw.findings());
    }

    /** Menyimpan hasil review sebagai review milik user dan mengembalikan hasil simpannya. */
    public CodeReview saveReview(int userId, String title, String language, String sourceCode,
                                 AiReviewResult result) throws ValidationException {
        return reviewUseCase.addReview(userId, title, language, sourceCode, result);
    }
}
