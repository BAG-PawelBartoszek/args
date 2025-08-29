package de.brockhausag.codingdojo;

import java.util.*;

final class Schema {

    enum ValueKind {
        BOOLEAN, INTEGER, STRING, STRING_LIST, INTEGER_LIST
    }

    static final class ArgSpec {
        final char flag;
        final ValueKind kind;

        ArgSpec(char flag, ValueKind kind) {
            this.flag = flag;
            this.kind = kind;
        }

        Object defaultValue() {
            return switch (kind) {
                case BOOLEAN -> Boolean.FALSE;
                case INTEGER -> 0;
                case STRING -> "";
                case STRING_LIST, INTEGER_LIST -> List.of();
            };
        }
    }

    private final Map<Character, ArgSpec> specs;

    private Schema(Map<Character, ArgSpec> specs) {
        this.specs = Map.copyOf(specs);
    }

    static Schema parse(String schemaText) {
        Map<Character, ArgSpec> map = new HashMap<>();
        if (schemaText == null || schemaText.isBlank()) {
            return new Schema(map);
        }
        String[] entries = schemaText.split(",");
        for (String raw : entries) {
            String token = raw.trim();
            if (token.isEmpty()) continue;

            String[] parts = token.split(":", 2);
            if (parts.length != 2) {
                throw new ArgsException(ArgsException.ErrorCode.MALFORMED_SCHEMA, null,
                        "Fehler im Schema-Eintrag: '" + token + "' (fehlender Doppelpunkt)");
            }

            String flagPart = parts[0].trim();
            String typePart = parts[1].trim().toLowerCase(Locale.ROOT);

            if (flagPart.length() != 1 || !Character.isLetter(flagPart.charAt(0))) {
                throw new ArgsException(ArgsException.ErrorCode.MALFORMED_SCHEMA, null,
                        "Ungültiges Flag im Schema: '" + flagPart + "' (erwartet genau ein Buchstabe)");
            }
            char flag = flagPart.charAt(0);

            ValueKind kind = switch (typePart) {
                case "bool", "boolean" -> ValueKind.BOOLEAN;
                case "int", "integer" -> ValueKind.INTEGER;
                case "string" -> ValueKind.STRING;
                case "string[]" -> ValueKind.STRING_LIST;
                case "int[]", "integer[]" -> ValueKind.INTEGER_LIST;
                default -> throw new ArgsException(ArgsException.ErrorCode.MALFORMED_SCHEMA, flag,
                        "Unbekannter Typ für Flag -" + flag + ": '" + typePart + "'");
            };

            if (map.containsKey(flag)) {
                throw new ArgsException(ArgsException.ErrorCode.MALFORMED_SCHEMA, flag,
                        "Doppelter Schema-Eintrag für Flag -" + flag);
            }
            map.put(flag, new ArgSpec(flag, kind));
        }
        return new Schema(map);
    }

    boolean has(char flag) {
        return specs.containsKey(flag);
    }

    ArgSpec spec(char flag) {
        ArgSpec spec = specs.get(flag);
        if (spec == null) {
            throw new ArgsException(ArgsException.ErrorCode.UNEXPECTED_ARGUMENT, flag,
                    "Unerwartetes Flag: -" + flag + " (nicht im Schema)");
        }
        return spec;
    }

    Set<Character> flags() {
        return specs.keySet();
    }
}
