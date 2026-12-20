package by.burmaldaculator.app;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

final class Calculator {
    private final List<String> tokens = new ArrayList<>();
    private String previous;

    Calculator() { reset("0", ""); }

    void reset(String value, String equation) {
        tokens.clear();
        tokens.add(value);
        previous = equation;
    }

    static String format(String raw) {
        int end = raw.indexOf('.');
        if (end < 0) end = raw.replace("%", "").length();
        StringBuilder text = new StringBuilder(raw.replace('.', ',').replace('-', '−'));
        for (int i = end - 3; i > (raw.startsWith("-") ? 1 : 0); i -= 3) text.insert(i, ' ');
        return text.toString();
    }

    private boolean pending() { return tokens.size() % 2 == 0; }

    String formula() {
        if (!previous.isEmpty()) return previous;
        return tokens.size() == 1 && !tokens.get(0).endsWith("%") ? "" : expression();
    }

    private String expression() {
        List<String> parts = new ArrayList<>();
        for (String token : tokens) parts.add(format(token));
        return String.join(" ", parts);
    }

    // Store exact rational values until the user accepts a displayed result.
    private static final class Fraction {
        final BigInteger n, d;
        Fraction(BigInteger n, BigInteger d) {
            if (d.signum() == 0) throw new ArithmeticException("На ноль делить нельзя");
            BigInteger gcd = n.gcd(d);
            this.n = n.divide(gcd);
            this.d = d.divide(gcd);
        }

        static Fraction parse(String s) {
            BigDecimal x = new BigDecimal(s.replace("%", ""));
            return new Fraction(x.unscaledValue(), BigInteger.TEN.pow(x.scale() + (s.endsWith("%") ? 2 : 0)));
        }

        Fraction apply(String op, Fraction b) {
            switch (op) {
                case "+": return new Fraction(n.multiply(b.d).add(d.multiply(b.n)), d.multiply(b.d));
                case "−": return new Fraction(n.multiply(b.d).subtract(d.multiply(b.n)), d.multiply(b.d));
                case "×": return new Fraction(n.multiply(b.n), d.multiply(b.d));
                case "÷": return new Fraction(n.multiply(b.d), d.multiply(b.n));
                default: throw new IllegalArgumentException(op);
            }
        }

        String decimal() {
            BigDecimal x = new BigDecimal(n).divide(new BigDecimal(d), 12, RoundingMode.HALF_UP);
            if (x.signum() == 0 && n.signum() != 0) throw new ArithmeticException("Слишком малое число");
            if (x.precision() - x.scale() > 24) throw new ArithmeticException("Слишком большое число");
            return x.stripTrailingZeros().toPlainString();
        }
    }

    String value() {
        if (tokens.size() == 1 && !tokens.get(0).endsWith("%")) return tokens.get(0);
        Fraction sum = Fraction.parse("0"), term = Fraction.parse(tokens.get(0));
        String sign = "+";
        for (int i = 1; i + 1 < tokens.size(); i += 2) {
            String op = tokens.get(i), raw = tokens.get(i + 1);
            Fraction x = Fraction.parse(raw);
            if (op.equals("+") || op.equals("−")) {
                sum = sum.apply(sign, term);
                sign = op;
                term = raw.endsWith("%") ? sum.apply("×", x) : x;
            } else {
                term = term.apply(op, x);
            }
        }
        return sum.apply(sign, term).decimal();
    }

    // Returns the completed equation for history, or null while editing.
    String press(String key) {
        if (key.equals("=")) {
            if (pending() || !previous.isEmpty()) return null;
            String equation = expression() + " =";
            String result = value();
            if (tokens.size() == 1) result = Fraction.parse(result).decimal();
            reset(result, equation);
            return equation;
        }
        if (!previous.isEmpty() && "0123456789.".contains(key)) reset("0", "");
        previous = "";
        int i = tokens.size() - 1;
        String last = tokens.get(i);
        switch (key) {
            case "AC":
                reset("0", "");
                break;
            case "back":
                if (!pending() && last.replace("-", "").length() > 1)
                    tokens.set(i, last.substring(0, last.length() - 1));
                else if (i > 0) tokens.remove(i);
                else reset("0", "");
                break;
            case "+": case "−": case "×": case "÷":
                if (pending()) tokens.set(i, key);
                else if (tokens.size() < 51) tokens.add(key);
                else throw new ArithmeticException("Сначала нажмите =");
                break;
            case "±":
                if (pending()) tokens.add("-0");
                else tokens.set(i, last.startsWith("-") ? last.substring(1) : "-" + last);
                break;
            case "%":
                if (!pending()) tokens.set(i, last.endsWith("%") ? last.replace("%", "") : last + "%");
                break;
            default:
                if (pending()) tokens.add(key.equals(".") ? "0." : key);
                else if (!last.endsWith("%")) {
                    if (key.equals(".")) {
                        if (!last.contains(".")) tokens.set(i, last + ".");
                    } else if (last.replaceAll("[^0-9]", "").length() < 16) {
                        tokens.set(i, last.replaceFirst("^(-?)0$", "$1") + key);
                    }
                }
        }
        return null;
    }
}
