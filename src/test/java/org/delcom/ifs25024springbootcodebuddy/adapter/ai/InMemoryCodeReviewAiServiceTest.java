package org.delcom.ifs25024springbootcodebuddy.adapter.ai;

import org.delcom.ifs25024springbootcodebuddy.domain.entity.AiReviewResult;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.Severity;
import org.delcom.ifs25024springbootcodebuddy.domain.exception.AiServiceException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryCodeReviewAiServiceTest {

    private final InMemoryCodeReviewAiService service = new InMemoryCodeReviewAiService();

    @Test
    void cleanCodeScoresHundred() throws Exception {
        AiReviewResult result = service.review("Java", "int a = 1;\nint b = 2;");

        assertEquals(100, result.score());
        assertTrue(result.findings().isEmpty());
        assertEquals("Kode Java terlihat bersih; tidak ada temuan.", result.summary());
    }

    @Test
    void detectsEachRuleWithLineNumber() throws Exception {
        String code = "ok\r\nString password = \"abc\";\nconsole.log(1);\n// TODO nanti";

        AiReviewResult result = service.review("JavaScript", code);

        assertEquals(3, result.findings().size());
        assertEquals(Severity.CRITICAL, result.findings().get(0).severity());
        assertEquals(2, result.findings().get(0).line());
        assertEquals(Severity.WARNING, result.findings().get(1).severity());
        assertEquals(3, result.findings().get(1).line());
        assertEquals(Severity.INFO, result.findings().get(2).severity());
        assertEquals(4, result.findings().get(2).line());
        assertEquals(100 - 25 - 10 - 3, result.score());
        assertEquals("Ditemukan 3 temuan pada kode JavaScript.", result.summary());
    }

    @Test
    void singleRulesAndAlternativeTriggers() throws Exception {
        assertEquals(90, service.review("Java", "System.out.println(1);").score());
        assertEquals(90, service.review("Python", "print(x)").score());
        assertEquals(97, service.review("Java", "// TODO nanti").score());
        assertEquals(100, service.review("Java", "password = 1").score());
        assertEquals(100, service.review("Java", "String password;").score());
        assertEquals(100, service.review("Java", "password \"x\"").score());
    }

    @Test
    void scoreNeverBelowZero() throws Exception {
        String code = "password = \"a\"\n".repeat(6);

        assertEquals(0, service.review("Java", code).score());
    }

    @Test
    void failureKeywordTriggersException() {
        AiServiceException ex = assertThrows(AiServiceException.class,
                () -> service.review("Java", "tolong GAGAL ya"));

        assertEquals("Layanan AI simulasi gagal", ex.getMessage());
    }
}
