package org.delcom.ifs25024springbootcodebuddy.adapter.ai;

import org.delcom.ifs25024springbootcodebuddy.adapter.json.FindingsJson;
import org.delcom.ifs25024springbootcodebuddy.adapter.json.MiniJson;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.AiReviewResult;
import org.delcom.ifs25024springbootcodebuddy.domain.exception.AiServiceException;
import org.delcom.ifs25024springbootcodebuddy.domain.repository.ICodeReviewAiService;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Adapter layanan AI berbasis API kompatibel OpenAI ({@code POST {endpoint}/chat/completions}).
 * Endpoint, kunci, dan model dibaca dari konfigurasi (OPENAI_ENDPOINT, OPENAI_KEY, OPENAI_MODEL).
 */
public class OpenAiCodeReviewService implements ICodeReviewAiService {

    static final String SYSTEM_PROMPT = "Kamu adalah CodeBuddy, asisten code review yang teliti dan ramah. "
            + "Periksa kode yang diberikan pengguna: bug, celah keamanan, performa, keterbacaan, dan praktik terbaik. "
            + "Balas HANYA dengan satu objek JSON tanpa teks lain, berbentuk "
            + "{\"summary\": string ringkasan singkat dalam bahasa Indonesia, "
            + "\"score\": bilangan bulat 0 sampai 100 (semakin tinggi semakin baik), "
            + "\"findings\": [{\"severity\": \"INFO\" atau \"WARNING\" atau \"CRITICAL\", "
            + "\"category\": string, \"line\": nomor baris atau 0 bila umum, "
            + "\"message\": string penjelasan masalah, \"suggestion\": string saran perbaikan}]}. "
            + "Bila kode sudah baik, kembalikan findings berupa array kosong.";

    private final HttpClient client = HttpClient.newHttpClient();
    private final String endpoint;
    private final String apiKey;
    private final String model;

    public OpenAiCodeReviewService(String endpoint, String apiKey, String model) {
        this.endpoint = endpoint.endsWith("/") ? endpoint.substring(0, endpoint.length() - 1) : endpoint;
        this.apiKey = apiKey;
        this.model = model;
    }

    @Override
    public AiReviewResult review(String language, String sourceCode) throws AiServiceException {
        if (apiKey == null || apiKey.isBlank()) {
            throw new AiServiceException("OPENAI_KEY belum diatur");
        }
        String content = requestCompletion("Bahasa: " + language + "\n\nKode:\n" + sourceCode);
        try {
            return parseResult(content);
        } catch (IllegalArgumentException ex) {
            throw new AiServiceException("Jawaban AI tidak valid: " + ex.getMessage(), ex);
        }
    }

    private String requestCompletion(String prompt) throws AiServiceException {
        String body = "{\"model\":" + MiniJson.quote(model) + ",\"temperature\":0.2,\"messages\":["
                + "{\"role\":\"system\",\"content\":" + MiniJson.quote(SYSTEM_PROMPT) + "},"
                + "{\"role\":\"user\",\"content\":" + MiniJson.quote(prompt) + "}]}";
        HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint + "/chat/completions"))
                .timeout(Duration.ofSeconds(90))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response;
        try {
            response = client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AiServiceException("Permintaan ke layanan AI dibatalkan", ex);
        } catch (IOException ex) {
            throw new AiServiceException("Tidak dapat menghubungi layanan AI", ex);
        }
        if (response.statusCode() / 100 != 2) {
            throw new AiServiceException("Layanan AI menjawab status " + response.statusCode());
        }
        try {
            return extractContent(response.body());
        } catch (IllegalArgumentException ex) {
            throw new AiServiceException("Jawaban AI tidak valid: " + ex.getMessage(), ex);
        }
    }

    /** Mengambil teks choices[0].message.content dari jawaban chat completion. */
    @SuppressWarnings("unchecked")
    private static String extractContent(String responseBody) {
        Map<String, Object> root = MiniJson.cast(MiniJson.parse(responseBody), Map.class, "respons");
        List<Object> choices = MiniJson.cast(root.get("choices"), List.class, "choices");
        if (choices.isEmpty()) {
            throw new IllegalArgumentException("choices kosong");
        }
        Map<String, Object> first = MiniJson.cast(choices.get(0), Map.class, "choice");
        Map<String, Object> message = MiniJson.cast(first.get("message"), Map.class, "message");
        return MiniJson.cast(message.get("content"), String.class, "content");
    }

    /** Mengubah teks jawaban (objek JSON, boleh dibungkus code fence) menjadi hasil review. */
    @SuppressWarnings("unchecked")
    static AiReviewResult parseResult(String content) {
        Map<String, Object> root = MiniJson.cast(MiniJson.parse(stripCodeFence(content)), Map.class, "hasil review");
        String summary = MiniJson.cast(root.get("summary"), String.class, "summary").trim();
        int score = (int) Math.round(MiniJson.cast(root.get("score"), Double.class, "score"));
        List<Object> findings = MiniJson.cast(root.get("findings"), List.class, "findings");
        return new AiReviewResult(summary, score, FindingsJson.fromList(findings));
    }

    private static String stripCodeFence(String content) {
        String text = content.trim();
        if (text.startsWith("```")) {
            int firstNewline = text.indexOf('\n');
            int lastFence = text.lastIndexOf("```");
            if (firstNewline >= 0 && lastFence > firstNewline) {
                return text.substring(firstNewline + 1, lastFence).trim();
            }
        }
        return text;
    }
}
