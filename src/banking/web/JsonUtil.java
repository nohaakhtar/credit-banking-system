package banking.web;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Deliberately minimal JSON helper -- no external dependency, since this
 * project only ever sends/receives small flat objects (strings and numbers).
 * Not a general-purpose JSON library; just enough to serve this API cleanly
 * without pulling in Gson/Jackson for a handful of fields.
 */
public final class JsonUtil {

    private JsonUtil() {}

    public static String escape(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }

    /** Builds a JSON object string from an ordered map of key -> raw JSON value. */
    public static String object(Map<String, String> fields) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, String> e : fields.entrySet()) {
            if (!first) sb.append(",");
            first = false;
            sb.append("\"").append(escape(e.getKey())).append("\":").append(e.getValue());
        }
        sb.append("}");
        return sb.toString();
    }

    public static String str(String value) {
        return value == null ? "null" : "\"" + escape(value) + "\"";
    }

    public static String num(double value) {
        // Trim trailing ".0" for whole numbers so amounts look clean in the UI
        if (value == Math.floor(value) && !Double.isInfinite(value)) {
            return String.valueOf((long) value);
        }
        return String.valueOf(value);
    }

    /**
     * Extremely small parser for flat JSON objects of the form
     * {"key": "string or number", ...} -- sufficient for this API's request
     * bodies (holderName, openingBalance, creditLimit, amount).
     */
    public static Map<String, String> parseFlatObject(String json) {
        Map<String, String> result = new LinkedHashMap<>();
        if (json == null) return result;
        String trimmed = json.trim();
        if (trimmed.isEmpty()) return result;
        if (trimmed.startsWith("{")) trimmed = trimmed.substring(1);
        if (trimmed.endsWith("}")) trimmed = trimmed.substring(0, trimmed.length() - 1);

        int i = 0;
        int len = trimmed.length();
        while (i < len) {
            while (i < len && (trimmed.charAt(i) == ',' || Character.isWhitespace(trimmed.charAt(i)))) i++;
            if (i >= len) break;
            if (trimmed.charAt(i) != '"') break;
            int keyStart = ++i;
            while (i < len && trimmed.charAt(i) != '"') i++;
            String key = trimmed.substring(keyStart, i);
            i++; // skip closing quote
            while (i < len && (trimmed.charAt(i) == ':' || Character.isWhitespace(trimmed.charAt(i)))) i++;

            String value;
            if (i < len && trimmed.charAt(i) == '"') {
                int valStart = ++i;
                while (i < len && trimmed.charAt(i) != '"') i++;
                value = trimmed.substring(valStart, i);
                i++;
            } else {
                int valStart = i;
                while (i < len && trimmed.charAt(i) != ',' && trimmed.charAt(i) != '}') i++;
                value = trimmed.substring(valStart, i).trim();
            }
            result.put(key, value);
        }
        return result;
    }
}
