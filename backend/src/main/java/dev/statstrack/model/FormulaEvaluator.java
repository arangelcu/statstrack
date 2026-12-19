package dev.statstrack.model;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Tiny safe arithmetic evaluator for column formulas such as {@code [REAL] / [PLAN] * 100}.
 * Supports + - * / parentheses, unary minus, numbers and [COLUMN_CODE] references. No eval, no reflection.
 * Returns null when any referenced value is missing or on division by zero.
 */
public final class FormulaEvaluator {
    private static final Pattern REF = Pattern.compile("\\[([A-Za-z0-9_.]+)]");
    private final String src;
    private final Map<String, BigDecimal> vars;
    private int pos;

    private FormulaEvaluator(String src, Map<String, BigDecimal> vars) { this.src = src; this.vars = vars; }

    public static BigDecimal evaluate(String formula, Map<String, BigDecimal> vars) {
        FormulaEvaluator e = new FormulaEvaluator(formula, vars);
        Result r = e.expr();
        e.skip();
        if (e.pos != e.src.length()) throw new IllegalArgumentException("Unexpected token at " + e.pos);
        return r.missing ? null : r.value.setScale(4, RoundingMode.HALF_UP);
    }

    /** Throws IllegalArgumentException if the formula is malformed or references unknown columns. */
    public static void validate(String formula, java.util.Set<String> knownCodes) {
        Matcher m = REF.matcher(formula);
        Map<String, BigDecimal> probe = new java.util.HashMap<>();
        while (m.find()) {
            if (!knownCodes.contains(m.group(1))) throw new IllegalArgumentException("Unknown column [" + m.group(1) + "]");
            probe.put(m.group(1), BigDecimal.ONE);
        }
        evaluate(formula, probe);
    }

    private record Result(BigDecimal value, boolean missing) {}

    private void skip() { while (pos < src.length() && Character.isWhitespace(src.charAt(pos))) pos++; }
    private boolean eat(char c) { skip(); if (pos < src.length() && src.charAt(pos) == c) { pos++; return true; } return false; }

    private Result expr() {
        Result l = term();
        while (true) {
            if (eat('+')) l = combine(l, term(), '+');
            else if (eat('-')) l = combine(l, term(), '-');
            else return l;
        }
    }
    private Result term() {
        Result l = factor();
        while (true) {
            if (eat('*')) l = combine(l, factor(), '*');
            else if (eat('/')) l = combine(l, factor(), '/');
            else return l;
        }
    }
    private Result factor() {
        if (eat('-')) { Result f = factor(); return f.missing ? f : new Result(f.value.negate(), false); }
        if (eat('(')) { Result r = expr(); if (!eat(')')) throw new IllegalArgumentException("Missing )"); return r; }
        skip();
        if (pos < src.length() && src.charAt(pos) == '[') {
            int end = src.indexOf(']', pos);
            if (end < 0) throw new IllegalArgumentException("Missing ]");
            String code = src.substring(pos + 1, end);
            pos = end + 1;
            BigDecimal v = vars.get(code);
            return v == null ? new Result(null, true) : new Result(v, false);
        }
        int start = pos;
        while (pos < src.length() && (Character.isDigit(src.charAt(pos)) || src.charAt(pos) == '.')) pos++;
        if (start == pos) throw new IllegalArgumentException("Unexpected token at " + pos);
        return new Result(new BigDecimal(src.substring(start, pos)), false);
    }
    private static Result combine(Result a, Result b, char op) {
        if (a.missing || b.missing) return new Result(null, true);
        return switch (op) {
            case '+' -> new Result(a.value.add(b.value), false);
            case '-' -> new Result(a.value.subtract(b.value), false);
            case '*' -> new Result(a.value.multiply(b.value), false);
            default -> b.value.signum() == 0 ? new Result(null, true)
                : new Result(a.value.divide(b.value, MathContext.DECIMAL64), false);
        };
    }
}
