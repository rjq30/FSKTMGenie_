package fskmgenie;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/** Small URL-encoded request parser using arrays instead of a collection. */
final class FormData {
    private final String[] names = new String[40];
    private final String[] values = new String[40];
    private int nameCount;
    private int valueCount;
    static FormData parse(String body) {
        FormData form = new FormData();
        if (body == null || body.isEmpty()) return form;
        for (String part : body.split("&")) {
            if (form.nameCount == form.names.length || form.valueCount == form.values.length) break;
            int at = part.indexOf('=');
            String key = at < 0 ? part : part.substring(0, at);
            String value = at < 0 ? "" : part.substring(at + 1);
            form.names[form.nameCount] = URLDecoder.decode(key, StandardCharsets.UTF_8);
            form.nameCount++;
            form.values[form.valueCount] = URLDecoder.decode(value, StandardCharsets.UTF_8);
            form.valueCount++;
        }
        return form;
    }
    String get(String name) { int searchableCount=Math.min(nameCount,valueCount);for(int i=0;i<searchableCount;i++)if(names[i].equals(name))return values[i];return ""; }
}
