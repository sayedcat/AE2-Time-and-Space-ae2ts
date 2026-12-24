package org.ae2ts.ae2ts.crafting.amount;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalLong;
import java.util.regex.Pattern;

/** Exact decimal coefficient/exponent representation. Never expand an unbounded exponent. */
public record OrderAmount(BigInteger coefficient, Exponent exponent) {
    public static final int MAX_INPUT_LENGTH = 256;
    public static final int MAX_COEFFICIENT_DIGITS = 20000;
    public static final BigInteger AVOGADRO = new BigInteger("602000000000000000000000");
    public static final String REFERENCE_EXPRESSION = "10^((6.02e23)^(6.02e23))";
    private static final Pattern DECIMAL = Pattern.compile("[+]?(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)");
    private static final Map<Character, Integer> UNITS = Map.ofEntries(
            Map.entry('k', 3), Map.entry('m', 6), Map.entry('g', 9), Map.entry('b', 9),
            Map.entry('t', 12), Map.entry('p', 15), Map.entry('e', 18),
            Map.entry('z', 21), Map.entry('y', 24), Map.entry('r', 27), Map.entry('q', 30));

    /** Either an ordinary integer exponent, or the legacy A^A reference plus an exact offset.
     * The historical maximumPower flag is retained for persistent ledger compatibility;
     * it does not impose an upper bound on the quantity or the offset.
     */
    public record Exponent(boolean maximumPower, BigInteger value) {
        public Exponent { java.util.Objects.requireNonNull(value); }
        public static Exponent ordinary(BigInteger value) { return new Exponent(false, value); }
        public Exponent add(BigInteger delta) { return new Exponent(maximumPower, value.add(delta)); }
        @Override public String toString() {
            if (!maximumPower) return value.toString();
            return "((6.02e23)^(6.02e23)" + (value.signum() == 0 ? "" : value.signum() > 0 ? "+" + value : value) + ")";
        }
    }

    public OrderAmount {
        java.util.Objects.requireNonNull(coefficient);
        java.util.Objects.requireNonNull(exponent);
        if (coefficient.signum() <= 0) throw new IllegalArgumentException("Quantity must be positive");
        if (coefficient.toString().length() > MAX_COEFFICIENT_DIGITS)
            throw new IllegalArgumentException("Coefficient is too long");
        if (exponent.value().abs().toString().length() > MAX_INPUT_LENGTH)
            throw new IllegalArgumentException("Exponent expression is too long");
        if (coefficient.mod(BigInteger.TEN).signum() == 0)
            throw new IllegalArgumentException("Coefficient must be normalized");
        // Input/ledger complexity stays bounded; the numeric quantity has no fixed ceiling.
        // The reference power dwarfs all representable offsets, including negative ones.
        if (!exponent.maximumPower() && exponent.value().signum() < 0)
            throw new IllegalArgumentException("An item quantity must be a whole number");
    }

    public static OrderAmount parse(String input) {
        if (input == null || input.length() > MAX_INPUT_LENGTH) throw new IllegalArgumentException("Quantity expression is too long");
        String text = input.replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
        if (text.startsWith("=")) text = text.substring(1);
        if (text.isEmpty()) throw new IllegalArgumentException("Enter a quantity");
        try { return parseQuantity(text, 0); }
        catch (IllegalArgumentException original) {
            // Preserve AE's existing small arithmetic entry (64*9, 1000-1, etc.) on both sides.
            // Scientific notation never falls back to a parser that could expand its exponent.
            if (text.matches("[0-9.()+*/^\\-]+")) {
                try { return fromDecimal(new SmallArithmetic(text).parse(), Exponent.ordinary(BigInteger.ZERO)); }
                catch (RuntimeException invalid) { throw original; }
            }
            throw original;
        }
    }

    private static final class SmallArithmetic {
        final String text; int cursor; int depth;
        SmallArithmetic(String text) { this.text = text; }
        BigDecimal parse() {
            var value = sum();
            if (cursor != text.length()) throw new IllegalArgumentException("Invalid expression");
            return value.stripTrailingZeros();
        }
        BigDecimal sum() {
            var value = product();
            while (cursor < text.length() && (text.charAt(cursor) == '+' || text.charAt(cursor) == '-')) {
                char sign = text.charAt(cursor++); var right = product();
                value = sign == '+' ? value.add(right) : value.subtract(right);
                check(value);
            }
            return value;
        }
        BigDecimal product() {
            var value = power();
            while (cursor < text.length() && (text.charAt(cursor) == '*' || text.charAt(cursor) == '/')) {
                char sign = text.charAt(cursor++); var right = power();
                value = sign == '*' ? value.multiply(right) : value.divide(right,8,java.math.RoundingMode.FLOOR);
                check(value);
            }
            return value;
        }
        BigDecimal power() {
            var value = atom();
            while (cursor < text.length() && text.charAt(cursor) == '^') {
                cursor++; var exponent = atom().intValueExact();
                if (exponent < 0 || exponent > 30 || value.abs().compareTo(BigDecimal.valueOf(1_000_000_000)) > 0)
                    throw new IllegalArgumentException("Power exceeds arithmetic bound");
                value = value.pow(exponent); check(value);
            }
            return value;
        }
        BigDecimal atom() {
            if (++depth > 12) throw new IllegalArgumentException("Expression too deeply nested");
            try {
                if (cursor < text.length() && text.charAt(cursor) == '-') { cursor++; return atom().negate(); }
                if (cursor < text.length() && text.charAt(cursor) == '(') {
                    cursor++; var value = sum();
                    if (cursor >= text.length() || text.charAt(cursor++) != ')') throw new IllegalArgumentException("Mismatched parentheses");
                    return value;
                }
                int start = cursor;
                while (cursor < text.length() && (Character.isDigit(text.charAt(cursor)) || text.charAt(cursor) == '.')) cursor++;
                if (start == cursor) throw new IllegalArgumentException("Expected number");
                return new BigDecimal(text.substring(start,cursor));
            } finally { depth--; }
        }
        void check(BigDecimal value) {
            if (value.precision() > 4096 || Math.abs((long)value.scale()) > 4096) throw new IllegalArgumentException("Expression too complex");
        }
    }

    private static OrderAmount parseQuantity(String source, int depth) {
        if (depth > 12) throw new IllegalArgumentException("Quantity expression is too deeply nested");
        String text = unwrap(source);
        int power = outside(text, '^');
        if (power >= 0) {
            var base = parseQuantity(text.substring(0, power), depth + 1);
            var exp = parseExponent(text.substring(power + 1), depth + 1);
            if (!exp.maximumPower() && exp.value().signum() < 0)
                throw new IllegalArgumentException("An item quantity must be a whole number");
            // Powers of ten can stay symbolic without any loss of precision.
            if (base.coefficient.equals(BigInteger.ONE) && !base.exponent.maximumPower()
                    && base.exponent.value().equals(BigInteger.ONE)) return normalize(BigInteger.ONE, exp);
            if (exp.maximumPower() || exp.value().compareTo(BigInteger.valueOf(4096)) > 0)
                throw new IllegalArgumentException("Use scientific notation for a large quantity");
            var ordinaryBase = base.toBigInteger(4096);
            if (ordinaryBase.bitLength() * (long) exp.value().intValueExact() > 65536)
                throw new IllegalArgumentException("Use scientific notation for a large quantity");
            return normalize(ordinaryBase.pow(exp.value().intValueExact()), Exponent.ordinary(BigInteger.ZERO));
        }
        int scientific = outside(text, 'e');
        if (scientific > 0 && scientific < text.length() - 1) {
            String mantissa = unwrap(text.substring(0, scientific));
            if (!DECIMAL.matcher(mantissa).matches()) throw new IllegalArgumentException("Invalid scientific mantissa");
            return fromDecimal(new BigDecimal(mantissa), parseExponent(text.substring(scientific + 1), depth + 1));
        }
        int scale = 0;
        if (!text.isEmpty() && UNITS.containsKey(text.charAt(text.length() - 1))) {
            scale = UNITS.get(text.charAt(text.length() - 1));
            text = text.substring(0, text.length() - 1);
        }
        if (!DECIMAL.matcher(text).matches()) throw new IllegalArgumentException("Invalid quantity");
        return fromDecimal(new BigDecimal(text), Exponent.ordinary(BigInteger.valueOf(scale)));
    }

    private static Exponent parseExponent(String source, int depth) {
        if (depth > 12) throw new IllegalArgumentException("Quantity expression is too deeply nested");
        String text = unwrap(source);
        for (char sign : new char[]{'+', '-'}) {
            int split = outside(text, sign);
            if (split > 0) {
                String offset = text.substring(split + 1);
                if (!offset.matches("[0-9]+")) throw new IllegalArgumentException("Invalid exponent offset");
                var delta = new BigInteger(offset);
                return parseExponent(text.substring(0, split), depth + 1).add(sign == '+' ? delta : delta.negate());
            }
        }
        int power = outside(text, '^');
        if (power >= 0) {
            var left = parseQuantity(text.substring(0, power), depth + 1).toBigInteger(256);
            var right = parseQuantity(text.substring(power + 1), depth + 1).toBigInteger(256);
            if (left.equals(AVOGADRO) && right.equals(AVOGADRO)) return new Exponent(true, BigInteger.ZERO);
            if (right.compareTo(BigInteger.valueOf(4096)) > 0 || left.bitLength() * right.longValue() > 800)
                throw new IllegalArgumentException("Exponent expression is too complex; use scientific notation");
            return Exponent.ordinary(left.pow(right.intValueExact()));
        }
        if (text.matches("[+-]?[0-9]+")) return Exponent.ordinary(new BigInteger(text));
        // Right-associative scientific exponents: 1e6.02e23 means 10^(6.02*10^23).
        return Exponent.ordinary(parseQuantity(text, depth + 1).toBigInteger(256));
    }

    private static OrderAmount fromDecimal(BigDecimal decimal, Exponent power) {
        if (decimal.signum() <= 0) throw new IllegalArgumentException("Quantity must be positive");
        decimal = decimal.stripTrailingZeros();
        return normalize(decimal.unscaledValue(), power.add(BigInteger.valueOf(-decimal.scale())));
    }

    private static OrderAmount normalize(BigInteger coefficient, Exponent power) {
        if (coefficient.signum() <= 0) throw new IllegalArgumentException("Quantity must be positive");
        while (coefficient.mod(BigInteger.TEN).signum() == 0) {
            coefficient = coefficient.divide(BigInteger.TEN);
            power = power.add(BigInteger.ONE);
        }
        return new OrderAmount(coefficient, power);
    }

    public OptionalLong asLong() {
        if (exponent.maximumPower() || exponent.value().compareTo(BigInteger.valueOf(18)) > 0) return OptionalLong.empty();
        var value = coefficient.multiply(BigInteger.TEN.pow(exponent.value().intValueExact()));
        return value.compareTo(BigInteger.valueOf(Long.MAX_VALUE)) <= 0 ? OptionalLong.of(value.longValueExact()) : OptionalLong.empty();
    }

    public BigInteger toBigInteger(int maximumDigits) {
        if (exponent.maximumPower() || exponent.value().compareTo(BigInteger.valueOf(maximumDigits)) > 0)
            throw new IllegalArgumentException("Quantity is too large to expand");
        int zeros = exponent.value().intValueExact();
        if ((long) coefficient.toString().length() + zeros > maximumDigits)
            throw new IllegalArgumentException("Quantity is too large to expand");
        return coefficient.multiply(BigInteger.TEN.pow(zeros));
    }

    public String expression() {
        return exponent.value().signum() == 0 && !exponent.maximumPower() ? coefficient.toString()
                : coefficient + "e" + exponent;
    }

    public String display() {
        var ordinary = asLong();
        return ordinary.isPresent() ? Long.toString(ordinary.getAsLong()) : expression();
    }

    public String tooltipDisplay() {
        var ordinary = asLong();
        if (ordinary.isPresent()) {
            long amount = ordinary.getAsLong();
            if (amount <= 9_999_000L) return Long.toString(amount);
            String[] units = {"", "K", "M", "B", "T", "P", "E"};
            int unit = 0;
            for (long scaled = amount; scaled >= 1000 && unit < units.length - 1; scaled /= 1000) unit++;
            // Decimal scaling keeps every digit; hovering never overstates the order.
            return BigDecimal.valueOf(amount).movePointLeft(unit * 3).stripTrailingZeros().toPlainString() + units[unit];
        }
        String digits = coefficient.toString();
        String mantissa = digits.length() == 1 ? digits : digits.charAt(0) + "." + digits.substring(1);
        // Shift the exponent symbolically, including the historical reference power.
        return mantissa + "e" + exponent.add(BigInteger.valueOf(digits.length() - 1L));
    }

    private static int outside(String text, char wanted) {
        int depth = 0;
        int found = -1;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '(') depth++;
            else if (c == ')') { if (--depth < 0) throw new IllegalArgumentException("Mismatched parentheses"); }
            else if (depth == 0 && c == wanted && found < 0) found = i;
        }
        if (depth != 0) throw new IllegalArgumentException("Mismatched parentheses");
        return found;
    }

    private static String unwrap(String text) {
        while (text.startsWith("(") && text.endsWith(")")) {
            int depth = 0; boolean outer = true;
            for (int i = 0; i < text.length() - 1; i++) {
                if (text.charAt(i) == '(') depth++;
                else if (text.charAt(i) == ')' && --depth == 0) { outer = false; break; }
            }
            if (!outer) break;
            text = text.substring(1, text.length() - 1);
        }
        return text;
    }
}
