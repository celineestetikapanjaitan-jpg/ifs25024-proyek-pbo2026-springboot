package org.delcom.ifs25024springbootcodebuddy.adapter.json;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Parser dan penulis JSON minimal tanpa dependensi tambahan.
 * Hasil parse: Map (objek), List (larik), String, Double (angka), Boolean, atau null.
 */
public final class MiniJson {

    private final String source;
    private int pos;

    private MiniJson(String source) {
        this.source = source;
    }

    /** Mem-parse teks JSON; melempar {@link IllegalArgumentException} bila tidak valid. */
    public static Object parse(String text) {
        MiniJson parser = new MiniJson(text);
        Object value = parser.readValue();
        parser.skipSpaces();
        if (parser.pos != text.length()) {
            throw parser.error("karakter berlebih setelah nilai");
        }
        return value;
    }

    /** Mengubah teks menjadi literal string JSON lengkap dengan tanda kutip. */
    public static String quote(String text) {
        StringBuilder out = new StringBuilder("\"");
        for (char c : text.toCharArray()) {
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 0x20) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        return out.append('"').toString();
    }

    /** Mengubah Map, List, String, angka, Boolean, atau null menjadi teks JSON. */
    public static String toJson(Object value) {
        StringBuilder out = new StringBuilder();
        write(out, value);
        return out.toString();
    }

    private static void write(StringBuilder out, Object value) {
        if (value == null) {
            out.append("null");
        } else if (value instanceof String text) {
            out.append(quote(text));
        } else if (value instanceof Number || value instanceof Boolean) {
            out.append(value);
        } else if (value instanceof Map<?, ?> map) {
            writeObject(out, map);
        } else if (value instanceof List<?> list) {
            writeArray(out, list);
        } else {
            throw new IllegalArgumentException("Tipe " + value.getClass().getSimpleName() + " tidak didukung");
        }
    }

    private static void writeObject(StringBuilder out, Map<?, ?> map) {
        out.append('{');
        boolean first = true;
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (!first) {
                out.append(',');
            }
            first = false;
            out.append(quote(String.valueOf(entry.getKey()))).append(':');
            write(out, entry.getValue());
        }
        out.append('}');
    }

    private static void writeArray(StringBuilder out, List<?> list) {
        out.append('[');
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                out.append(',');
            }
            write(out, list.get(i));
        }
        out.append(']');
    }

    /** Memastikan nilai bertipe tertentu; melempar {@link IllegalArgumentException} bila tidak cocok. */
    public static <T> T cast(Object value, Class<T> type, String what) {
        if (!type.isInstance(value)) {
            throw new IllegalArgumentException("Format " + what + " tidak sesuai");
        }
        return type.cast(value);
    }

    private IllegalArgumentException error(String message) {
        return new IllegalArgumentException("JSON tidak valid: " + message + " (posisi " + pos + ")");
    }

    private void skipSpaces() {
        while (pos < source.length() && Character.isWhitespace(source.charAt(pos))) {
            pos++;
        }
    }

    private char peek() {
        skipSpaces();
        if (pos >= source.length()) {
            throw error("data berakhir terlalu cepat");
        }
        return source.charAt(pos);
    }

    private void expect(char expected) {
        if (peek() != expected) {
            throw error("diharapkan '" + expected + "'");
        }
        pos++;
    }

    private Object readValue() {
        char c = peek();
        if (c == '{') {
            return readObject();
        }
        if (c == '[') {
            return readArray();
        }
        if (c == '"') {
            return readString();
        }
        if (source.startsWith("true", pos)) {
            pos += 4;
            return Boolean.TRUE;
        }
        if (source.startsWith("false", pos)) {
            pos += 5;
            return Boolean.FALSE;
        }
        if (source.startsWith("null", pos)) {
            pos += 4;
            return null;
        }
        return readNumber();
    }

    private Map<String, Object> readObject() {
        Map<String, Object> map = new LinkedHashMap<>();
        expect('{');
        if (peek() == '}') {
            pos++;
            return map;
        }
        do {
            String key = readString();
            expect(':');
            map.put(key, readValue());
        } while (nextIsComma());
        expect('}');
        return map;
    }

    private List<Object> readArray() {
        List<Object> list = new ArrayList<>();
        expect('[');
        if (peek() == ']') {
            pos++;
            return list;
        }
        do {
            list.add(readValue());
        } while (nextIsComma());
        expect(']');
        return list;
    }

    private boolean nextIsComma() {
        if (peek() == ',') {
            pos++;
            return true;
        }
        return false;
    }

    private String readString() {
        if (peek() != '"') {
            throw error("diharapkan string");
        }
        pos++;
        StringBuilder out = new StringBuilder();
        while (pos < source.length()) {
            char c = source.charAt(pos++);
            if (c == '"') {
                return out.toString();
            }
            if (c == '\\') {
                out.append(readEscape());
            } else {
                out.append(c);
            }
        }
        throw error("string tidak ditutup");
    }

    private char readEscape() {
        if (pos >= source.length()) {
            throw error("escape tidak lengkap");
        }
        char e = source.charAt(pos++);
        return switch (e) {
            case 'n' -> '\n';
            case 't' -> '\t';
            case 'r' -> '\r';
            case 'b' -> '\b';
            case 'f' -> '\f';
            case 'u' -> readUnicode();
            case '"', '\\', '/' -> e;
            default -> throw error("escape tidak dikenal");
        };
    }

    private char readUnicode() {
        if (pos + 4 > source.length()) {
            throw error("escape unicode tidak lengkap");
        }
        try {
            char c = (char) Integer.parseInt(source.substring(pos, pos + 4), 16);
            pos += 4;
            return c;
        } catch (NumberFormatException ex) {
            throw error("escape unicode tidak valid");
        }
    }

    private Double readNumber() {
        int start = pos;
        while (pos < source.length() && "+-0123456789.eE".indexOf(source.charAt(pos)) >= 0) {
            pos++;
        }
        try {
            return Double.valueOf(source.substring(start, pos));
        } catch (NumberFormatException ex) {
            pos = start;
            throw error("nilai tidak dikenal");
        }
    }
}
