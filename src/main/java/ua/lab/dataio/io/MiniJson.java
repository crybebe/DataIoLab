package ua.lab.dataio.io;

import ua.lab.dataio.validation.ValidationException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Мінімальний JSON-парсер і серіалізатор (без зовнішніх бібліотек).
 * Типи результату: Map (object), List (array), String, BigDecimal, Boolean, null.
 */
public final class MiniJson {

    private final String s;
    private int pos;

    private MiniJson(String s) { this.s = s; }

    public static Object parse(String text) throws ValidationException {
        MiniJson p = new MiniJson(text);
        p.skipWs();
        Object v = p.value();
        p.skipWs();
        if (p.pos != text.length()) throw p.error("зайві символи після JSON-значення");
        return v;
    }

    private ValidationException error(String msg) {
        int line = 1, col = 1;
        for (int i = 0; i < Math.min(pos, s.length()); i++) {
            if (s.charAt(i) == '\n') { line++; col = 1; } else col++;
        }
        return new ValidationException("JSON: " + msg + " (рядок " + line + ", позиція " + col + ")");
    }

    private void skipWs() {
        while (pos < s.length() && Character.isWhitespace(s.charAt(pos))) pos++;
    }

    private Object value() throws ValidationException {
        if (pos >= s.length()) throw error("несподіваний кінець тексту");
        char c = s.charAt(pos);
        switch (c) {
            case '{': return object();
            case '[': return array();
            case '"': return string();
            case 't': expect("true"); return Boolean.TRUE;
            case 'f': expect("false"); return Boolean.FALSE;
            case 'n': expect("null"); return null;
            default:
                if (c == '-' || Character.isDigit(c)) return number();
                throw error("неочікуваний символ '" + c + "'");
        }
    }

    private void expect(String word) throws ValidationException {
        if (!s.startsWith(word, pos)) throw error("очікувалось '" + word + "'");
        pos += word.length();
    }

    private Map<String, Object> object() throws ValidationException {
        Map<String, Object> map = new LinkedHashMap<>();
        pos++; // {
        skipWs();
        if (peek('}')) { pos++; return map; }
        while (true) {
            skipWs();
            if (!peek('"')) throw error("очікувався ключ у лапках");
            String key = string();
            skipWs();
            if (!peek(':')) throw error("очікувалась ':'");
            pos++;
            skipWs();
            map.put(key, value());
            skipWs();
            if (peek(',')) { pos++; continue; }
            if (peek('}')) { pos++; return map; }
            throw error("очікувалась ',' або '}'");
        }
    }

    private List<Object> array() throws ValidationException {
        List<Object> list = new ArrayList<>();
        pos++; // [
        skipWs();
        if (peek(']')) { pos++; return list; }
        while (true) {
            skipWs();
            list.add(value());
            skipWs();
            if (peek(',')) { pos++; continue; }
            if (peek(']')) { pos++; return list; }
            throw error("очікувалась ',' або ']'");
        }
    }

    private boolean peek(char c) { return pos < s.length() && s.charAt(pos) == c; }

    private String string() throws ValidationException {
        StringBuilder sb = new StringBuilder();
        pos++; // "
        while (pos < s.length()) {
            char c = s.charAt(pos++);
            if (c == '"') return sb.toString();
            if (c == '\\') {
                if (pos >= s.length()) break;
                char e = s.charAt(pos++);
                switch (e) {
                    case '"': sb.append('"'); break;
                    case '\\': sb.append('\\'); break;
                    case '/': sb.append('/'); break;
                    case 'b': sb.append('\b'); break;
                    case 'f': sb.append('\f'); break;
                    case 'n': sb.append('\n'); break;
                    case 'r': sb.append('\r'); break;
                    case 't': sb.append('\t'); break;
                    case 'u':
                        if (pos + 4 > s.length()) throw error("неповна \\u-послідовність");
                        try {
                            sb.append((char) Integer.parseInt(s.substring(pos, pos + 4), 16));
                        } catch (NumberFormatException ex) {
                            throw error("некоректна \\u-послідовність");
                        }
                        pos += 4;
                        break;
                    default: throw error("невідома escape-послідовність \\" + e);
                }
            } else sb.append(c);
        }
        throw error("незакритий рядок");
    }

    private BigDecimal number() throws ValidationException {
        int start = pos;
        if (peek('-')) pos++;
        while (pos < s.length() && "0123456789.eE+-".indexOf(s.charAt(pos)) >= 0) pos++;
        try {
            return new BigDecimal(s.substring(start, pos));
        } catch (NumberFormatException e) {
            pos = start;
            throw error("некоректне число");
        }
    }

    // ---------- запис ----------

    public static String quote(String str) {
        StringBuilder sb = new StringBuilder(str.length() + 2);
        sb.append('"');
        for (int i = 0; i < str.length(); i++) {
            char c = str.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
            }
        }
        return sb.append('"').toString();
    }
}
