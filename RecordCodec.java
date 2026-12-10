package fskmgenie;

/** Escapes delimiter, backslash, and line breaks for safe one-record-per-line TXT files. */
public final class RecordCodec {
    private RecordCodec() { }

    public static String encode(String[] fields) {
        StringBuilder row = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) row.append('|');
            String value = fields[i] == null ? "" : fields[i];
            for (int j = 0; j < value.length(); j++) {
                char c = value.charAt(j);
                if (c == '\\') row.append("\\\\");
                else if (c == '|') row.append("\\|");
                else if (c == '\n') row.append("\\n");
                else if (c == '\r') row.append("\\r");
                else row.append(c);
            }
        }
        return row.toString();
    }

    public static String[] decode(String row, int expectedFields) {
        String[] fields = new String[expectedFields];
        StringBuilder value = new StringBuilder();
        int field = 0;
        boolean escaped = false;
        for (int i = 0; i < row.length(); i++) {
            char c = row.charAt(i);
            if (escaped) {
                if (c == 'n') value.append('\n');
                else if (c == 'r') value.append('\r');
                else value.append(c);
                escaped = false;
            } else if (c == '\\') escaped = true;
            else if (c == '|' && field < expectedFields - 1) { fields[field++] = value.toString(); value.setLength(0); }
            else value.append(c);
        }
        if (escaped) value.append('\\');
        if (field != expectedFields - 1) throw new IllegalArgumentException("Wrong field count");
        fields[field] = value.toString();
        return fields;
    }
}
