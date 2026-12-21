package org.delcom.ifs25024springbootcodebuddy.adapter.json;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MiniJsonTest {

    @Test
    void parsesObjectsArraysAndScalars() {
        Object value = MiniJson.parse(" {\"a\": [1, 2.5, -3e2], \"b\": {\"c\": true, \"d\": false, \"e\": null},"
                + " \"f\": \"x\", \"g\": [], \"h\": {} } ");

        Map<?, ?> map = (Map<?, ?>) value;
        assertEquals(List.of(1.0, 2.5, -300.0), map.get("a"));
        Map<?, ?> b = (Map<?, ?>) map.get("b");
        assertEquals(Boolean.TRUE, b.get("c"));
        assertEquals(Boolean.FALSE, b.get("d"));
        assertNull(b.get("e"));
        assertEquals("x", map.get("f"));
        assertEquals(List.of(), map.get("g"));
        assertEquals(Map.of(), map.get("h"));
    }

    @Test
    void parsesStringEscapes() {
        assertEquals("a\"b\\c/d\ne\tf\rg\bh\fié",
                MiniJson.parse("\"a\\\"b\\\\c\\/d\\ne\\tf\\rg\\bh\\fi\\u00e9\""));
        assertEquals("plain", MiniJson.parse("\"plain\""));
    }

    @Test
    void rejectsInvalidJson() {
        for (String bad : new String[]{"", "   ", "[1,", "{\"a\"}", "{\"a\":1", "{1:2}", "[1 2]", "tru", "abc",
                "\"abc", "\"a\\", "\"a\\x\"", "\"a\\u12\"", "\"a\\uZZZZ\"", "1 2", "{\"a\":1,}", "-", "1.2.3"}) {
            assertThrows(IllegalArgumentException.class, () -> MiniJson.parse(bad), bad);
        }
    }

    @Test
    void errorMessageMentionsPosition() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> MiniJson.parse("[1 2]"));

        assertEquals("JSON tidak valid: diharapkan ']' (posisi 3)", ex.getMessage());
    }

    @Test
    void quoteEscapesSpecialCharacters() {
        assertEquals("\"a\\\"b\\\\c\\nd\\re\\tf\\u0001g\"", MiniJson.quote("a\"b\\c\nd\re\tf\u0001g"));
        assertEquals("\"\"", MiniJson.quote(""));
        assertEquals("a\nb", MiniJson.parse(MiniJson.quote("a\nb")));
    }

    @Test
    void castChecksType() {
        assertEquals("x", MiniJson.cast("x", String.class, "teks"));
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> MiniJson.cast(1.0, String.class, "teks"));
        assertEquals("Format teks tidak sesuai", ex.getMessage());
        assertThrows(IllegalArgumentException.class, () -> MiniJson.cast(null, String.class, "teks"));
    }

    @Test
    void toJsonWritesAllSupportedTypes() {
        java.util.Map<String, Object> map = new java.util.LinkedHashMap<>();
        map.put("a", 1);
        map.put("b", "x\"y");
        map.put("c", true);
        map.put("d", null);
        map.put("e", List.of(1.5, List.of(), java.util.Map.of()));

        String json = MiniJson.toJson(map);

        assertEquals("{\"a\":1,\"b\":\"x\\\"y\",\"c\":true,\"d\":null,\"e\":[1.5,[],{}]}", json);
        assertEquals(map.get("b"), ((Map<?, ?>) MiniJson.parse(json)).get("b"));
        assertEquals("null", MiniJson.toJson(null));
    }

    @Test
    void toJsonRejectsUnsupportedType() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> MiniJson.toJson(List.of(new Object())));

        assertEquals("Tipe Object tidak didukung", ex.getMessage());
    }
}
