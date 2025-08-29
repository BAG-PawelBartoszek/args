package de.brockhausag.codingdojo;

import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class Args {

    private static final String DEFAULT_SCHEMA = "l:bool,p:int,d:string,g:string[],n:int[]";

    private static final Pattern FLAG_PATTERN = Pattern.compile("^-[A-Za-z]$");

    private final Schema schema;
    private final Map<Character, Object> values = new HashMap<>();

    private Args(Schema schema) {
        this.schema = schema;
    }

    public static Args fromSchema(String schemaText) {
        if (schemaText == null || schemaText.isBlank()) {
            schemaText = DEFAULT_SCHEMA;
        }

        return new Args(Schema.parse(schemaText));
    }

    public static Args fromSchema() {
        return fromSchema(DEFAULT_SCHEMA);
    }

    public void parse(String[] args) {
        values.clear();
        int i = 0;
        while (i < args.length) {
            String token = args[i];
            if (isFlagToken(token)) {
                char flag = token.charAt(1);
                Schema.ArgSpec spec = schema.spec(flag);

                if (values.containsKey(flag)) {
                    throw new ArgsException(ArgsException.ErrorCode.DUPLICATE_FLAG, flag,
                            "Flag -" + flag + " wurde mehrfach angegeben");
                }

                switch (spec.kind) {
                    case BOOLEAN -> {
                        // Boolean-Flag: Präsenz = true, keine Werte erlaubt
                        // Falls nächstes Token kein Flag ist, wäre das ein unerwarteter Wert
                        if (i + 1 < args.length && !isFlagToken(args[i + 1])) {
                            throw new ArgsException(ArgsException.ErrorCode.UNEXPECTED_VALUE, flag,
                                    "Flag -" + flag + " erwartet keinen Wert, erhielt '" + args[i + 1] + "'");
                        }
                        values.put(flag, Boolean.TRUE);
                    }
                    case INTEGER -> {
                        String v = nextValueOrThrow(args, i, flag, "int");
                        values.put(flag, parseIntStrict(v, flag));
                        i++; // wir haben einen Wert verbraucht
                    }
                    case STRING -> {
                        String v = nextValueOrThrow(args, i, flag, "string");
                        values.put(flag, v);
                        i++;
                    }
                    case STRING_LIST -> {
                        String v = nextValueOrThrow(args, i, flag, "string[]");
                        values.put(flag, parseStringList(v));
                        i++;
                    }
                    case INTEGER_LIST -> {
                        String v = nextValueOrThrow(args, i, flag, "int[]");
                        values.put(flag, parseIntList(v, flag));
                        i++;
                    }
                }
                i++; // zum nächsten Token
            } else {
                // Ein Wert ohne vorausgehendes Flag
                throw new ArgsException(ArgsException.ErrorCode.VALUE_WITHOUT_FLAG, null,
                        "Wert ohne zugehöriges Flag: '" + token + "'");
            }
        }
        // Fehlende Flags bleiben bei Default-Werten (keine Aktion nötig)
    }

    private static boolean isFlagToken(String token) {
        return FLAG_PATTERN.matcher(token).matches();
    }

    private static String nextValueOrThrow(String[] args, int flagIndex, char flag, String expectedType) {
        int valueIndex = flagIndex + 1;
        if (valueIndex >= args.length || isFlagToken(args[valueIndex])) {
            throw new ArgsException(ArgsException.ErrorCode.MISSING_VALUE, flag,
                    "Fehlender Wert für Flag -" + flag + " (erwartet: " + expectedType + ")");
        }
        return args[valueIndex];
    }

    private static int parseIntStrict(String v, char flag) {
        try {
            // erlaubt z. B. "-3", "0", "42"
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            throw new ArgsException(ArgsException.ErrorCode.INVALID_INTEGER, flag,
                    "Ungültiger Integer-Wert für Flag -" + flag + ": '" + v + "'");
        }
    }

    private static List<String> parseStringList(String v) {
        if (v.isEmpty()) {
            // leeres Token -> Liste mit einem leeren String (explizite Eingabe: -g "")
            return List.of("");
        }
        String[] parts = v.split(",");
        return Arrays.stream(parts)
                .map(String::trim)
                .toList();
    }

    private static List<Integer> parseIntList(String v, char flag) {
        if (v.isEmpty()) {
            // leeres Token -> nicht sinnvoll für Nummernliste
            throw new ArgsException(ArgsException.ErrorCode.INVALID_LIST, flag,
                    "Ungültige Integer-Liste für Flag -" + flag + ": leerer Wert");
        }
        String[] parts = v.split(",");
        List<Integer> list = new ArrayList<>(parts.length);
        for (String p : parts) {
            String s = p.trim();
            try {
                list.add(Integer.parseInt(s));
            } catch (NumberFormatException e) {
                throw new ArgsException(ArgsException.ErrorCode.INVALID_INTEGER, flag,
                        "Ungültiger Integer in Liste für Flag -" + flag + ": '" + s + "'");
            }
        }
        return List.copyOf(list);
    }

    // Zugriffe mit Defaults, falls Flag nicht gesetzt
    public boolean getBoolean(char flag) {
        Schema.ArgSpec spec = schema.spec(flag);
        ensureKind(spec, Schema.ValueKind.BOOLEAN);
        return (boolean) values.getOrDefault(flag, spec.defaultValue());
    }

    public int getInt(char flag) {
        Schema.ArgSpec spec = schema.spec(flag);
        ensureKind(spec, Schema.ValueKind.INTEGER);
        return (int) values.getOrDefault(flag, spec.defaultValue());
    }

    public String getString(char flag) {
        Schema.ArgSpec spec = schema.spec(flag);
        ensureKind(spec, Schema.ValueKind.STRING);
        return (String) values.getOrDefault(flag, spec.defaultValue());
    }

    @SuppressWarnings("unchecked")
    public List<String> getStringList(char flag) {
        Schema.ArgSpec spec = schema.spec(flag);
        ensureKind(spec, Schema.ValueKind.STRING_LIST);
        return (List<String>) values.getOrDefault(flag, spec.defaultValue());
    }

    @SuppressWarnings("unchecked")
    public List<Integer> getIntList(char flag) {
        Schema.ArgSpec spec = schema.spec(flag);
        ensureKind(spec, Schema.ValueKind.INTEGER_LIST);
        return (List<Integer>) values.getOrDefault(flag, spec.defaultValue());
    }

    private static void ensureKind(Schema.ArgSpec spec, Schema.ValueKind expected) {
        if (spec.kind != expected) {
            throw new IllegalStateException("Falscher Zugriffstyp für -" + spec.flag +
                    " (Schema: " + spec.kind + ", Zugriff: " + expected + ")");
        }
    }

    @Override
    public String toString() {
        return values.entrySet().stream()
                .map(e -> "-"+e.getKey() + "=" + e.getValue())
                .collect(Collectors.joining(" "));
    }
}
