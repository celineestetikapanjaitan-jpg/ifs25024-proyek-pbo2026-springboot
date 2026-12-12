package org.delcom.ifs25024springbootcodebuddy.adapter.ai;

import com.sun.net.httpserver.HttpServer;
import org.delcom.ifs25024springbootcodebuddy.adapter.json.MiniJson;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.AiReviewResult;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.ReviewFinding;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.Severity;
import org.delcom.ifs25024springbootcodebuddy.domain.exception.AiServiceException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tes adapter AI memakai server HTTP lokal palsu; tidak pernah menghubungi layanan AI asli. */
class OpenAiCodeReviewServiceTest {

    private static final String RESULT = "{\"summary\":\" Cukup baik \",\"score\":81.6,\"findings\":["
            + "{\"severity\":\"WARNING\",\"category\":\"Gaya\",\"line\":4,\"message\":\"Nama buruk\","
            + "\"suggestion\":\"Ganti nama\"}]}";

    private HttpServer server;
    private int status;
    private String responseBody;
    private final AtomicReference<String> requestBody = new AtomicReference<>();
    private final AtomicReference<String> authHeader = new AtomicReference<>();
    private final AtomicReference<String> requestPath = new AtomicReference<>();

    @BeforeEach
    void startServer() throws IOException {
        status = 200;
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            requestPath.set(exchange.getRequestURI().getPath());
            authHeader.set(exchange.getRequestHeaders().getFirst("Authorization"));
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] bytes = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/v1";
    }

    private static String completion(String content) {
        return "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":" + MiniJson.quote(content) + "}}]}";
    }

    @Test
    void sendsChatCompletionRequestAndParsesAnswer() throws Exception {
        responseBody = completion(RESULT);

        AiReviewResult result = new OpenAiCodeReviewService(url() + "/", "secret", "gpt-x")
                .review("Java", "String s = \"x\";");

        assertEquals("Cukup baik", result.summary());
        assertEquals(82, result.score());
        assertEquals(List.of(new ReviewFinding(Severity.WARNING, "Gaya", 4, "Nama buruk", "Ganti nama")),
                result.findings());
        assertEquals("/v1/chat/completions", requestPath.get());
        assertEquals("Bearer secret", authHeader.get());
        assertTrue(requestBody.get().contains("\"model\":\"gpt-x\""));
        assertTrue(requestBody.get().contains("Bahasa: Java"));
        assertTrue(requestBody.get().contains("String s = \\\"x\\\";"));
        assertTrue(requestBody.get().contains("CodeBuddy"));
    }

    @Test
    void acceptsEndpointWithoutTrailingSlashAndCodeFence() throws Exception {
        responseBody = completion("```json\n{\"summary\":\"ok\",\"score\":100,\"findings\":[]}\n```");

        AiReviewResult result = new OpenAiCodeReviewService(url(), "k", "m").review("Java", "x");

        assertEquals(100, result.score());
        assertTrue(result.findings().isEmpty());
    }

    @Test
    void rejectsMissingApiKeyBeforeAnyRequest() {
        requestPath.set(null);

        assertEquals("OPENAI_KEY belum diatur", assertThrows(AiServiceException.class,
                () -> new OpenAiCodeReviewService(url(), null, "m").review("Java", "x")).getMessage());
        assertThrows(AiServiceException.class,
                () -> new OpenAiCodeReviewService(url(), "  ", "m").review("Java", "x"));
        assertNull(requestPath.get());
    }

    @Test
    void reportsHttpErrorStatus() {
        status = 401;
        responseBody = "{\"error\":\"unauthorized\"}";

        assertEquals("Layanan AI menjawab status 401", assertThrows(AiServiceException.class,
                () -> new OpenAiCodeReviewService(url(), "k", "m").review("Java", "x")).getMessage());
    }

    @Test
    void reportsMalformedEnvelope() {
        OpenAiCodeReviewService service = new OpenAiCodeReviewService(url(), "k", "m");
        for (String body : List.of("bukan json", "[]", "{}", "{\"choices\":[]}", "{\"choices\":[1]}",
                "{\"choices\":[{}]}", "{\"choices\":[{\"message\":{}}]}",
                "{\"choices\":[{\"message\":{\"content\":5}}]}")) {
            responseBody = body;
            assertTrue(assertThrows(AiServiceException.class, () -> service.review("Java", "x"))
                    .getMessage().startsWith("Jawaban AI tidak valid"), body);
        }
    }

    @Test
    void reportsInvalidResultContent() {
        OpenAiCodeReviewService service = new OpenAiCodeReviewService(url(), "k", "m");
        for (String content : List.of("teks biasa", "[]", "{}", "{\"summary\":1,\"score\":1,\"findings\":[]}",
                "{\"summary\":\"a\",\"findings\":[]}", "{\"summary\":\"a\",\"score\":\"1\",\"findings\":[]}",
                "{\"summary\":\"a\",\"score\":1}", "{\"summary\":\"a\",\"score\":1,\"findings\":{}}",
                "{\"summary\":\"a\",\"score\":1,\"findings\":[{\"severity\":\"X\",\"message\":\"m\"}]}")) {
            responseBody = completion(content);
            assertTrue(assertThrows(AiServiceException.class, () -> service.review("Java", "x"))
                    .getMessage().startsWith("Jawaban AI tidak valid"), content);
        }
    }

    @Test
    void parsesCodeFenceVariants() {
        String item = "{\"summary\":\"a\",\"score\":1,\"findings\":[]}";

        assertEquals(1, OpenAiCodeReviewService.parseResult("```\n" + item + "```").score());
        assertThrows(IllegalArgumentException.class, () -> OpenAiCodeReviewService.parseResult("```" + item));
        assertThrows(IllegalArgumentException.class, () -> OpenAiCodeReviewService.parseResult("```\n" + item));
    }

    @Test
    void reportsConnectionFailure() throws IOException {
        int closedPort;
        try (java.net.ServerSocket socket = new java.net.ServerSocket(0)) {
            closedPort = socket.getLocalPort();
        }

        AiServiceException ex = assertThrows(AiServiceException.class,
                () -> new OpenAiCodeReviewService("http://127.0.0.1:" + closedPort, "k", "m").review("Java", "x"));

        assertEquals("Tidak dapat menghubungi layanan AI", ex.getMessage());
        assertTrue(!Thread.currentThread().isInterrupted());
    }

    @Test
    void keepsInterruptFlagWhenInterrupted() {
        responseBody = completion(RESULT);
        OpenAiCodeReviewService service = new OpenAiCodeReviewService(url(), "k", "m");

        Thread.currentThread().interrupt();
        try {
            AiServiceException ex = assertThrows(AiServiceException.class, () -> service.review("Java", "x"));
            assertEquals("Permintaan ke layanan AI dibatalkan", ex.getMessage());
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted(); // bersihkan flag agar tes lain tidak terganggu
        }
    }
}
