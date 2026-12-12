package org.delcom.ifs25024springbootcodebuddy.usecase;

import org.delcom.ifs25024springbootcodebuddy.adapter.ai.InMemoryCodeReviewAiService;
import org.delcom.ifs25024springbootcodebuddy.adapter.repository.CodeReviewRepository;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.AiReviewResult;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.CodeReview;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.Severity;
import org.delcom.ifs25024springbootcodebuddy.domain.exception.AiServiceException;
import org.delcom.ifs25024springbootcodebuddy.domain.exception.ValidationException;
import org.delcom.ifs25024springbootcodebuddy.domain.repository.ICodeReviewAiService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CodeReviewAiUseCaseTest {

    private static final int ME = 1;

    private CodeReviewUseCase reviews;
    private CodeReviewAiUseCase useCase;

    @BeforeEach
    void setUp() {
        reviews = new CodeReviewUseCase(new CodeReviewRepository());
        useCase = new CodeReviewAiUseCase(new InMemoryCodeReviewAiService(), reviews);
    }

    private CodeReviewAiUseCase withAnswer(AiReviewResult answer) {
        ICodeReviewAiService fixed = (language, code) -> answer;
        return new CodeReviewAiUseCase(fixed, reviews);
    }

    @Test
    void reviewReturnsResultWithoutSaving() throws Exception {
        AiReviewResult result = useCase.review("Java", "System.out.println(1);");
        assertEquals(1, result.findings().size());
        assertEquals(Severity.WARNING, result.findings().get(0).severity());
        assertEquals(90, result.score());
        assertTrue(reviews.getReviews(ME).isEmpty());
    }

    @Test
    void reviewRejectsInvalidCodeAndPropagatesAiFailure() {
        assertEquals("Kode tidak boleh kosong",
                assertThrows(ValidationException.class, () -> useCase.review("Java", null)).getMessage());
        assertThrows(ValidationException.class, () -> useCase.review("Java", "   "));
        assertThrows(ValidationException.class, () -> useCase.review("Bahasa Aneh", "x = 1"));
        assertThrows(AiServiceException.class, () -> useCase.review("Java", "ini akan GAGAL"));
    }

    @Test
    void reviewNormalizesScoreAndSummary() throws Exception {
        assertEquals(100, withAnswer(new AiReviewResult("ok", 250, List.of())).review("Java", "x").score());
        assertEquals(0, withAnswer(new AiReviewResult("ok", -5, List.of())).review("Java", "x").score());
        assertEquals(55, withAnswer(new AiReviewResult("ok", 55, List.of())).review("Java", "x").score());
        assertEquals("rapi", withAnswer(new AiReviewResult("  rapi  ", 5, List.of())).review("Java", "x").summary());
        assertEquals(CodeReviewAiUseCase.EMPTY_SUMMARY,
                withAnswer(new AiReviewResult("   ", 5, List.of())).review("Java", "x").summary());
        assertEquals(CodeReviewAiUseCase.EMPTY_SUMMARY,
                withAnswer(new AiReviewResult(null, 5, List.of())).review("Java", "x").summary());
    }

    @Test
    void saveReviewStoresForUserAndValidates() throws Exception {
        AiReviewResult result = useCase.review("Java", "// TODO nanti");
        CodeReview saved = useCase.saveReview(ME, "Catatan", "Java", "// TODO nanti", result);
        assertEquals(1, reviews.getReviews(ME).size());
        assertEquals(97, saved.getScore());
        assertThrows(ValidationException.class, () -> useCase.saveReview(ME, " ", "Java", "x", result));
        assertThrows(ValidationException.class, () -> useCase.saveReview(ME, "J", "Java", "x", null));
        assertEquals(1, reviews.getReviews(ME).size());
    }
}
