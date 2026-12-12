package org.delcom.ifs25024springbootcodebuddy.adapter.json;

import org.delcom.ifs25024springbootcodebuddy.domain.entity.ReviewFinding;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.Severity;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FindingsJsonTest {

    @Test
    void roundTripKeepsAllFields() {
        List<ReviewFinding> findings = List.of(
                new ReviewFinding(Severity.CRITICAL, "Keamanan", 3, "Sandi \"bocor\"", "Pakai env"),
                new ReviewFinding(Severity.INFO, "Umum", 0, "Catatan", ""));

        assertEquals(findings, FindingsJson.fromJson(FindingsJson.toJson(findings)));
        assertEquals("[]", FindingsJson.toJson(List.of()));
        assertEquals(List.of(), FindingsJson.fromJson("[]"));
    }

    @Test
    void acceptsIndonesianAndMixedCaseSeverity() {
        List<ReviewFinding> result = FindingsJson.fromJson("["
                + "{\"severity\":\"informasi\",\"message\":\"a\"},"
                + "{\"severity\":\" Peringatan \",\"message\":\"b\"},"
                + "{\"severity\":\"KRITIS\",\"message\":\"c\"},"
                + "{\"severity\":\"info\",\"message\":\"d\"},"
                + "{\"severity\":\"warning\",\"message\":\"e\"},"
                + "{\"severity\":\"critical\",\"message\":\"f\"}]");

        assertEquals(List.of(Severity.INFO, Severity.WARNING, Severity.CRITICAL,
                Severity.INFO, Severity.WARNING, Severity.CRITICAL),
                result.stream().map(ReviewFinding::severity).toList());
    }

    @Test
    void appliesDefaultsForOptionalFields() {
        ReviewFinding minimal = FindingsJson.fromJson("[{\"severity\":\"INFO\",\"message\":\" pesan \"}]").get(0);
        assertEquals("Umum", minimal.category());
        assertEquals(0, minimal.line());
        assertEquals("pesan", minimal.message());
        assertEquals("", minimal.suggestion());

        ReviewFinding blank = FindingsJson.fromJson("[{\"severity\":\"INFO\",\"message\":\"m\","
                + "\"category\":\"  \",\"suggestion\":5,\"line\":\"7\"}]").get(0);
        assertEquals("Umum", blank.category());
        assertEquals("", blank.suggestion());
        assertEquals(0, blank.line());

        ReviewFinding filled = FindingsJson.fromJson("[{\"severity\":\"INFO\",\"message\":\"m\","
                + "\"category\":\" Gaya \",\"suggestion\":\" Ubah \",\"line\":12.4}]").get(0);
        assertEquals("Gaya", filled.category());
        assertEquals("Ubah", filled.suggestion());
        assertEquals(12, filled.line());

        assertEquals(0, FindingsJson.fromJson("[{\"severity\":\"INFO\",\"message\":\"m\",\"line\":-4}]")
                .get(0).line());
    }

    @Test
    void rejectsInvalidInput() {
        for (String bad : new String[]{"{}", "[1]", "[{}]", "[{\"severity\":1,\"message\":\"m\"}]",
                "[{\"severity\":\"INFO\"}]", "[{\"severity\":\"INFO\",\"message\":5}]",
                "[{\"severity\":\"INFO\",\"message\":\"  \"}]",
                "[{\"severity\":\"FATAL\",\"message\":\"m\"}]", "bukan json"}) {
            assertThrows(IllegalArgumentException.class, () -> FindingsJson.fromJson(bad), bad);
        }
    }

    @Test
    void privateConstructorCovered() throws Exception {
        Constructor<FindingsJson> constructor = FindingsJson.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        constructor.newInstance();
    }
}
