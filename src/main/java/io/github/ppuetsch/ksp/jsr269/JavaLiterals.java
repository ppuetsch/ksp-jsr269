package io.github.ppuetsch.ksp.jsr269;

import java.util.Locale;

/**
 * Constants as Java source, the way {@code javac} writes them. Processors copy annotations and constants into the code
 * they generate with {@code AnnotationValue.toString()} and {@code Elements.getConstantExpression}, so a line break in
 * a string has to come out as an escape sequence.
 */
final class JavaLiterals {

    private static final char FIRST_PRINTABLE = ' ';
    private static final char LAST_PRINTABLE = '~';

    private JavaLiterals() {}

    static String literal(Object constant) {
        if (constant instanceof String string) {
            return '"' + escaped(string, '"') + '"';
        } else if (constant instanceof Character character) {
            return "'" + escaped(character.toString(), '\'') + "'";
        } else if (constant instanceof Integer || constant instanceof Boolean) {
            return constant.toString();
        }
        return suffixedOrCastNumber(constant);
    }

    private static String suffixedOrCastNumber(Object number) {
        if (number instanceof Long longValue) {
            return longValue + "L";
        } else if (number instanceof Float floatValue) {
            return floatLiteral(floatValue);
        } else if (number instanceof Double doubleValue) {
            return doubleLiteral(doubleValue);
        } else if (number instanceof Byte byteValue) {
            return String.format(Locale.ROOT, "(byte)0x%02x", byteValue);
        } else if (number instanceof Short shortValue) {
            return "(short)" + shortValue;
        }
        throw new IllegalArgumentException("Not a constant: " + number);
    }

    private static String floatLiteral(float value) {
        if (Float.isNaN(value)) {
            return "0.0f/0.0f";
        }
        if (Float.isInfinite(value)) {
            return value > 0 ? "1.0f/0.0f" : "-1.0f/0.0f";
        }
        return value + "f";
    }

    private static String doubleLiteral(double value) {
        if (Double.isNaN(value)) {
            return "0.0/0.0";
        }
        if (Double.isInfinite(value)) {
            return value > 0 ? "1.0/0.0" : "-1.0/0.0";
        }
        return Double.toString(value);
    }

    private static String escaped(String text, char quote) {
        final var escaped = new StringBuilder(text.length());
        for (int index = 0; index < text.length(); index++) {
            escaped.append(escaped(text.charAt(index), quote));
        }
        return escaped.toString();
    }

    private static String escaped(char character, char quote) {
        return switch (character) {
            case '\b' -> "\\b";
            case '\f' -> "\\f";
            case '\n' -> "\\n";
            case '\r' -> "\\r";
            case '\t' -> "\\t";
            case '\\' -> "\\\\";
            default -> escapedUnlessPrintable(character, quote);
        };
    }

    private static String escapedUnlessPrintable(char character, char quote) {
        if (character == quote) {
            return "\\" + quote;
        }
        final boolean printable = character >= FIRST_PRINTABLE && character <= LAST_PRINTABLE;
        return printable ? String.valueOf(character) : String.format(Locale.ROOT, "\\u%04x", (int) character);
    }
}
