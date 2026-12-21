package org.delcom.ifs25024springbootcodebuddy.adapter.json;

import org.delcom.ifs25024springbootcodebuddy.domain.entity.ReviewFinding;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.Severity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Konversi daftar {@link ReviewFinding} dari dan ke JSON. Dipakai untuk menyimpan temuan di kolom
 * database dan untuk membaca jawaban AI, sehingga format temuan hanya didefinisikan di satu tempat.
 */
public final class FindingsJson {

    static final String DEFAULT_CATEGORY = "Umum";

    private static final String KEY_SEVERITY = "severity";
    private static final String KEY_CATEGORY = "category";
    private static final String KEY_LINE = "line";
    private static final String KEY_MESSAGE = "message";
    private static final String KEY_SUGGESTION = "suggestion";

    private FindingsJson() {
    }

    /** Mengubah daftar temuan menjadi teks JSON array. */
    public static String toJson(List<ReviewFinding> findings) {
        List<Object> array = new ArrayList<>();
        for (ReviewFinding finding : findings) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put(KEY_SEVERITY, finding.severity().name());
            item.put(KEY_CATEGORY, finding.category());
            item.put(KEY_LINE, finding.line());
            item.put(KEY_MESSAGE, finding.message());
            item.put(KEY_SUGGESTION, finding.suggestion());
            array.add(item);
        }
        return MiniJson.toJson(array);
    }

    /** Membaca teks JSON array menjadi daftar temuan; melempar {@link IllegalArgumentException} bila tidak valid. */
    public static List<ReviewFinding> fromJson(String json) {
        return fromList(MiniJson.cast(MiniJson.parse(json), List.class, "daftar temuan"));
    }

    /** Mengubah hasil parse JSON array menjadi daftar temuan. */
    @SuppressWarnings("unchecked")
    public static List<ReviewFinding> fromList(List<?> array) {
        List<ReviewFinding> result = new ArrayList<>();
        for (Object element : array) {
            Map<String, Object> item = MiniJson.cast(element, Map.class, "temuan");
            String message = MiniJson.cast(item.get(KEY_MESSAGE), String.class, KEY_MESSAGE).trim();
            if (message.isEmpty()) {
                throw new IllegalArgumentException("pesan temuan kosong");
            }
            result.add(new ReviewFinding(
                    parseSeverity(MiniJson.cast(item.get(KEY_SEVERITY), String.class, KEY_SEVERITY)),
                    optionalText(item.get(KEY_CATEGORY), DEFAULT_CATEGORY),
                    optionalLine(item.get(KEY_LINE)),
                    message,
                    optionalText(item.get(KEY_SUGGESTION), "")));
        }
        return result;
    }

    private static Severity parseSeverity(String text) {
        return switch (text.trim().toUpperCase(Locale.ROOT)) {
            case "INFO", "INFORMASI" -> Severity.INFO;
            case "WARNING", "PERINGATAN" -> Severity.WARNING;
            case "CRITICAL", "KRITIS" -> Severity.CRITICAL;
            default -> throw new IllegalArgumentException("tingkat keseriusan tidak dikenal: " + text);
        };
    }

    private static String optionalText(Object value, String fallback) {
        if (value instanceof String text && !text.isBlank()) {
            return text.trim();
        }
        return fallback;
    }

    private static int optionalLine(Object value) {
        if (value instanceof Number number) {
            return Math.max(0, (int) Math.round(number.doubleValue()));
        }
        return 0;
    }
}
