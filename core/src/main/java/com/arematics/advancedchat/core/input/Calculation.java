package com.arematics.advancedchat.core.input;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Solves a calculation with + - * / % ^ and parentheses. A multiplication can also be written as "3x64". */
final class Calculation {

    private static final int DIGITS = 15;
    private static final int DECIMALS = 8;
    /** Above this not every whole number is exact any more. */
    private static final double LIMIT = 1e15;

    private final String text;
    private int position;
    private int operations;

    private Calculation(String text) {
        this.text = text;
    }

    /** @return the result, or null if this is no calculation or has no useful result */
    static @Nullable String solve(@NotNull String text) {
        // "1,5" is common in many languages, then the result is written the same way
        boolean comma = text.contains(",");
        if (comma && text.contains(".")) return null;

        Calculation calculation = new Calculation(text.replace(',', '.'));
        double result;
        try {
            result = calculation.sum();
        } catch (NumberFormatException exception) {
            return null;
        }
        calculation.skipSpaces();
        boolean complete = calculation.position == text.length() && calculation.operations > 0;
        if (!complete || Double.isNaN(result) || Math.abs(result) >= LIMIT) return null;

        String written = write(result);
        return comma ? written.replace('.', ',') : written;
    }

    private static String write(double value) {
        BigDecimal rounded = new BigDecimal(value, new MathContext(DIGITS));
        if (rounded.scale() > DECIMALS) rounded = rounded.setScale(DECIMALS, RoundingMode.HALF_UP);
        return rounded.signum() == 0 ? "0" : rounded.stripTrailingZeros().toPlainString();
    }

    private double sum() {
        double value = product();
        while (true) {
            if (reads('+')) {
                value += product();
            } else if (reads('-')) {
                value -= product();
            } else {
                return value;
            }
            operations++;
        }
    }

    private double product() {
        double value = signed();
        while (true) {
            if (reads('*') || reads('x') || reads('×')) {
                value *= signed();
            } else if (reads('/')) {
                value /= signed();
            } else if (reads('%')) {
                value %= signed();
            } else {
                return value;
            }
            operations++;
        }
    }

    private double signed() {
        if (reads('-')) return -signed();
        return power();
    }

    private double power() {
        double base = single();
        if (!reads('^')) return base;

        operations++;
        // The sign belongs to the exponent, and "2^3^2" is "2^(3^2)"
        return Math.pow(base, signed());
    }

    private double single() {
        if (reads('(')) {
            double value = sum();
            if (!reads(')')) throw new NumberFormatException("Missing parenthesis");
            return value;
        }

        skipSpaces();
        int start = position;
        while (position < text.length() && isPartOfNumber(text.charAt(position))) position++;
        return Double.parseDouble(text.substring(start, position));
    }

    private static boolean isPartOfNumber(char character) {
        return character >= '0' && character <= '9' || character == '.';
    }

    private boolean reads(char expected) {
        skipSpaces();
        if (position == text.length() || text.charAt(position) != expected) return false;

        position++;
        return true;
    }

    private void skipSpaces() {
        while (position < text.length() && text.charAt(position) == ' ') position++;
    }

}
