package org.ae2ts.ae2ts.crafting.amount;

import java.math.BigInteger;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalLong;
import java.util.TreeMap;

/**
 * Exact integer arithmetic for the order ledger. A sparse decimal numerator over a factored
 * denominator avoids expanding huge quantities, including those above the historical limit. Division rounds only
 * when explicitly requested, for example to calculate the number of recipe invocations.
 * This type has no saturating conversion to an AE long quantity.
 */
public final class ExactCount implements Comparable<ExactCount> {
    private static final BigInteger TEN = BigInteger.TEN;
    private static final BigInteger TWO = BigInteger.TWO;
    // Pure divisor structure only. Never caches order quantities or inventory-dependent results.
    private static final Map<Long,Map<BigInteger,Integer>> DIVISOR_FACTORS=java.util.Collections.synchronizedMap(
            new java.util.LinkedHashMap<>(256,0.75f,true){
                @Override protected boolean removeEldestEntry(Map.Entry<Long,Map<BigInteger,Integer>> eldest){return size()>1024;}
            });
    private static final Comparator<OrderAmount.Exponent> EXPONENTS = (a, b) -> {
        if (a.maximumPower() != b.maximumPower()) return a.maximumPower() ? 1 : -1;
        return a.value().compareTo(b.value());
    };
    public static final int MAX_TERMS = 4096;
    public static final int MAX_COMPONENT_DIGITS = 20000;
    private static final OrderAmount.Exponent UNITS = OrderAmount.Exponent.ordinary(BigInteger.ZERO);
    public static final ExactCount ZERO = new ExactCount(Map.of(), Map.of());
    public static final ExactCount ONE = new ExactCount(Map.of(UNITS, BigInteger.ONE), Map.of());
    private final TreeMap<OrderAmount.Exponent, BigInteger> numerator;
    private final TreeMap<BigInteger, Integer> factors;
    private final BigInteger denominator;
    // Most ledger entries are ordinary integers. Keep their value alongside the
    // sparse representation so comparisons and rounding do not expand a tree.
    private final BigInteger integer;

    private ExactCount(Map<OrderAmount.Exponent, BigInteger> numerator, Map<BigInteger, Integer> factors) {
        this.numerator = new TreeMap<>(EXPONENTS);
        numerator.forEach((exponent, coefficient) -> {
            Objects.requireNonNull(exponent);
            Objects.requireNonNull(coefficient);
            if (!exponent.maximumPower() && exponent.value().signum() < 0)
                throw new IllegalArgumentException("Negative decimal exponent");
            if (exponent.value().abs().toString().length() > OrderAmount.MAX_INPUT_LENGTH)
                throw new IllegalArgumentException("Exponent exceeds ledger bounds");
            if (coefficient.signum() != 0) this.numerator.merge(exponent, coefficient, BigInteger::add);
        });
        this.numerator.values().removeIf(n -> n.signum() == 0);
        if (this.numerator.size() > MAX_TERMS) throw new IllegalArgumentException("Quantity expression is too complex");
        this.factors = new TreeMap<>(factors);
        if (this.factors.size() > 256) throw new IllegalArgumentException("Too many denominator factors");
        if (this.numerator.isEmpty()) this.factors.clear();
        // Reduce using coefficients without ever expanding the powers of ten.
        BigInteger common = BigInteger.ZERO;
        for (var n : this.numerator.values()) {
            checkDigits(n);
            common = common.gcd(n.abs());
        }
        for (var it = this.factors.entrySet().iterator(); it.hasNext();) {
            var entry = it.next();
            int removed = 0;
            while (removed < entry.getValue() && common.signum() > 0
                    && common.mod(entry.getKey()).signum() == 0) {
                common = common.divide(entry.getKey());
                var prime = entry.getKey();
                this.numerator.replaceAll((e, c) -> c.divide(prime));
                removed++;
            }
            if (removed == entry.getValue()) it.remove();
            else entry.setValue(entry.getValue() - removed);
        }
        BigInteger divisor = BigInteger.ONE;
        for (var entry : this.factors.entrySet()) {
            if (entry.getValue() <= 0 || entry.getValue() > 65536)
                throw new IllegalArgumentException("Invalid denominator factor");
            if ((long) entry.getKey().bitLength() * entry.getValue() > MAX_COMPONENT_DIGITS * 4L)
                throw new IllegalArgumentException("Denominator is too large");
            divisor = divisor.multiply(entry.getKey().pow(entry.getValue()));
            checkDigits(divisor);
        }
        denominator = divisor;
        integer = this.numerator.isEmpty() ? BigInteger.ZERO
                : this.numerator.size() == 1 && this.factors.isEmpty() ? this.numerator.get(UNITS) : null;
    }

    public static ExactCount of(long value) { return of(BigInteger.valueOf(value)); }
    public static ExactCount of(BigInteger value) {
        if (value.signum() == 0) return ZERO;
        if (value.equals(BigInteger.ONE)) return ONE;
        return new ExactCount(Map.of(UNITS, value), Map.of());
    }
    public static ExactCount of(OrderAmount amount) {
        return new ExactCount(Map.of(amount.exponent(), amount.coefficient()), Map.of());
    }
    public ExactCount add(ExactCount other) {
        if (other.numerator.isEmpty()) return this;
        if (numerator.isEmpty()) return other;
        if (integer != null && other.integer != null) return of(integer.add(other.integer));
        var mergedFactors = new TreeMap<>(factors);
        other.factors.forEach((prime, power) -> mergedFactors.merge(prime, power, Math::max));
        var gcd = denominator.gcd(other.denominator);
        var leftScale = other.denominator.divide(gcd);
        var rightScale = denominator.divide(gcd);
        var terms = new TreeMap<OrderAmount.Exponent, BigInteger>(EXPONENTS);
        numerator.forEach((e, c) -> terms.merge(e, c.multiply(leftScale), BigInteger::add));
        other.numerator.forEach((e, c) -> terms.merge(e, c.multiply(rightScale), BigInteger::add));
        return new ExactCount(terms, mergedFactors);
    }
    public ExactCount add(long value) { return add(of(value)); }
    public ExactCount subtract(ExactCount other) {
        if (this == other) return ZERO;
        if (integer != null && other.integer != null) return of(integer.subtract(other.integer));
        return add(other.multiply(-1));
    }
    public ExactCount subtract(long value) { return add(of(value).multiply(-1)); }
    public ExactCount multiply(long value) { return multiply(BigInteger.valueOf(value)); }
    public ExactCount multiply(BigInteger value) {
        checkDigits(value);
        if (value.signum() == 0 || numerator.isEmpty()) return ZERO;
        if (value.equals(BigInteger.ONE)) return this;
        if (integer != null) return of(integer.multiply(value));
        var terms = new TreeMap<OrderAmount.Exponent, BigInteger>(EXPONENTS);
        numerator.forEach((e, c) -> terms.put(e, c.multiply(value)));
        return new ExactCount(terms, factors);
    }

    public long remainder(long divisor) {
        if (divisor <= 0) throw new IllegalArgumentException("Divisor must be positive");
        if (Thread.currentThread().isInterrupted()) throw new java.util.concurrent.CancellationException("Exact calculation canceled");
        if (integer != null) return integer.mod(BigInteger.valueOf(divisor)).longValueExact();
        var newFactors = multiplyFactors(factors, divisor);
        var modulus = denominator.multiply(BigInteger.valueOf(divisor));
        var residue = numeratorRemainder(modulus, newFactors);
        var result = residue.divideAndRemainder(denominator);
        if (result[1].signum() != 0) throw new IllegalStateException("Ledger does not represent an integer");
        return result[0].longValueExact();
    }
    public ExactCount divideFloor(long divisor) {
        if(divisor==1)return this;
        long remainder = remainder(divisor);
        if (integer != null) return of(integer.subtract(BigInteger.valueOf(remainder)).divide(BigInteger.valueOf(divisor)));
        var reduced = subtract(remainder);
        return new ExactCount(reduced.numerator, multiplyFactors(reduced.factors, divisor));
    }
    public ExactCount divideCeiling(long divisor) {
        if(divisor==1)return this;
        long remainder = remainder(divisor);
        if (integer != null) return of(integer.add(BigInteger.valueOf(remainder == 0 ? 0 : divisor - remainder))
                .divide(BigInteger.valueOf(divisor)));
        var adjusted = remainder == 0 ? this : add(divisor - remainder);
        return new ExactCount(adjusted.numerator, multiplyFactors(adjusted.factors, divisor));
    }
    public int signum() { return integer != null ? integer.signum() : numeratorSign(numerator); }
    public boolean isZero() { return signum() == 0; }
    public ExactCount min(ExactCount other) { return compareTo(other) <= 0 ? this : other; }
    public ExactCount max(ExactCount other) { return compareTo(other) >= 0 ? this : other; }
    @Override public int compareTo(ExactCount other) {
        if (this == other) return 0;
        if (integer != null && other.integer != null) return integer.compareTo(other.integer);
        return subtract(other).signum();
    }

    public long transferAmount(long maximum) {
        if (maximum < 0 || signum() < 0) throw new IllegalArgumentException("Negative transfer");
        return compareTo(of(maximum)) >= 0 ? maximum : asLong().orElseThrow();
    }
    public OptionalLong asLong() {
        if (integer != null) return integer.bitLength() <= 63 ? OptionalLong.of(integer.longValue()) : OptionalLong.empty();
        if (compareForLong(Long.MIN_VALUE) < 0 || compareForLong(Long.MAX_VALUE) > 0) return OptionalLong.empty();
        // Cancel equal decimal powers and expand only after proving the result is bounded.
        return OptionalLong.of(toBigInteger(MAX_COMPONENT_DIGITS).longValueExact());
    }
    private int compareForLong(long value) { return subtract(value).signum(); }

    public BigInteger toBigInteger(int maximumDigits) {
        if (maximumDigits < 1 || maximumDigits > MAX_COMPONENT_DIGITS)
            throw new IllegalArgumentException("Invalid expansion bound");
        var terms = collapsedTerms(numerator);
        BigInteger result = BigInteger.ZERO;
        for (var entry : terms.entrySet()) {
            var exponent = entry.getKey();
            if (exponent.maximumPower() || exponent.value().compareTo(BigInteger.valueOf(maximumDigits)) > 0)
                throw new IllegalArgumentException("Quantity is too large to expand");
            int zeros = exponent.value().intValueExact();
            if ((long) entry.getValue().abs().toString().length() + zeros > (long) maximumDigits + denominator.toString().length())
                throw new IllegalArgumentException("Quantity is too large to expand");
            result = result.add(entry.getValue().multiply(TEN.pow(zeros)));
        }
        var quotient = result.divideAndRemainder(denominator);
        if (quotient[1].signum() != 0) throw new IllegalStateException("Ledger does not represent an integer");
        if (quotient[0].abs().toString().length() > maximumDigits)
            throw new IllegalArgumentException("Quantity is too large to expand");
        return quotient[0];
    }

    /** Deterministic, lossless representation for persistent task ledgers. Not a display approximation. */
    public String encode() {
        var text = new StringBuilder();
        factors.forEach((prime, power) -> text.append(prime).append(':').append(power).append(','));
        text.append('|');
        numerator.forEach((e, c) -> text.append(c).append(':').append(e.maximumPower() ? 'm' : 'n')
                .append(':').append(e.value()).append(','));
        return text.toString();
    }
    public static ExactCount decode(String text) {
        if (text == null || text.length() > 2_000_000) throw new IllegalArgumentException("Invalid ledger length");
        var sections = text.split("\\|", -1);
        if (sections.length != 2) throw new IllegalArgumentException("Invalid ledger");
        var factors = new TreeMap<BigInteger, Integer>();
        if (!sections[0].isEmpty()) for (var factor : sections[0].split(",")) {
            var parts = factor.split(":", -1);
            if (parts.length != 2 || parts[0].length() > 19 || parts[1].length() > 5)
                throw new IllegalArgumentException("Invalid denominator");
            var prime = new BigInteger(parts[0]);
            int power = Integer.parseInt(parts[1]);
            if (prime.compareTo(TWO) < 0 || prime.bitLength() > 63 || !prime.isProbablePrime(80)
                    || power <= 0 || power > 65536 || factors.put(prime, power) != null)
                throw new IllegalArgumentException("Invalid denominator");
        }
        var terms = new TreeMap<OrderAmount.Exponent, BigInteger>(EXPONENTS);
        if (!sections[1].isEmpty()) for (var term : sections[1].split(",")) {
            var parts = term.split(":", -1);
            if (parts.length != 3 || parts[0].length() > MAX_COMPONENT_DIGITS + 1
                    || parts[2].length() > OrderAmount.MAX_INPUT_LENGTH + 1 || !List.of("m", "n").contains(parts[1]))
                throw new IllegalArgumentException("Invalid numerator");
            var exponent = new OrderAmount.Exponent(parts[1].equals("m"), new BigInteger(parts[2]));
            if (terms.put(exponent, new BigInteger(parts[0])) != null || terms.size() > MAX_TERMS)
                throw new IllegalArgumentException("Invalid numerator");
        }
        var result = new ExactCount(terms, factors);
        if (result.numeratorRemainder(result.denominator, result.factors).signum() != 0)
            throw new IllegalArgumentException("Nonintegral ledger");
        return result;
    }

    public String display() {
        var small = asLong();
        if (small.isPresent()) return Long.toString(small.getAsLong());
        var result = new StringBuilder();
        for (var entry : numerator.descendingMap().entrySet()) {
            var c = entry.getValue();
            if (!result.isEmpty() && c.signum() > 0) result.append('+');
            result.append(c);
            if (entry.getKey().maximumPower() || entry.getKey().value().signum() != 0)
                result.append('e').append(entry.getKey());
        }
        return denominator.equals(BigInteger.ONE) ? result.toString() : "(" + result + ")/" + denominator;
    }

    private BigInteger numeratorRemainder(BigInteger modulus, Map<BigInteger, Integer> factorization) {
        if (modulus.equals(BigInteger.ONE)) return BigInteger.ZERO;
        var phi = modulus;
        for (var prime : factorization.keySet()) phi = phi.divide(prime).multiply(prime.subtract(BigInteger.ONE));
        BigInteger result = BigInteger.ZERO;
        for (var entry : numerator.entrySet()) {
            var exponent = entry.getKey();
            var power = exponent.value();
            if (exponent.maximumPower()) {
                // Generalized Euler reduction: A^A is above every prime-power threshold.
                power = OrderAmount.AVOGADRO.modPow(OrderAmount.AVOGADRO, phi)
                        .add(power).mod(phi).add(phi);
            }
            result = result.add(entry.getValue().mod(modulus).multiply(TEN.modPow(power, modulus))).mod(modulus);
        }
        return result;
    }

    private static int numeratorSign(Map<OrderAmount.Exponent, BigInteger> source) {
        var terms = collapsedTerms(source);
        return terms.isEmpty() ? 0 : terms.lastEntry().getValue().signum();
    }
    private static TreeMap<OrderAmount.Exponent, BigInteger> collapsedTerms(Map<OrderAmount.Exponent, BigInteger> source) {
        var sorted = new TreeMap<OrderAmount.Exponent, BigInteger>(EXPONENTS);
        sorted.putAll(source);
        sorted.values().removeIf(n -> n.signum() == 0);
        if (sorted.size() < 2) return sorted;
        // Beyond this separation, even all lower coefficients together cannot cancel the leading term.
        int separation = sorted.values().stream().mapToInt(n -> n.abs().toString().length()).max().orElse(1)
                + Integer.toString(sorted.size()).length() + 1;
        var result = new TreeMap<OrderAmount.Exponent, BigInteger>(EXPONENTS);
        Map.Entry<OrderAmount.Exponent, BigInteger> current = null;
        for (var entry : sorted.descendingMap().entrySet()) {
            if (current == null || current.getValue().signum() == 0) { current = Map.entry(entry.getKey(), entry.getValue()); continue; }
            var high = current.getKey();
            var low = entry.getKey();
            var difference = high.maximumPower() == low.maximumPower() ? high.value().subtract(low.value()) : null;
            if (difference != null && difference.compareTo(BigInteger.valueOf(separation)) <= 0) {
                var combined = current.getValue().multiply(TEN.pow(difference.intValueExact())).add(entry.getValue());
                current = Map.entry(low, combined);
            } else {
                result.put(high, current.getValue());
                current = Map.entry(low, entry.getValue());
            }
        }
        if (current != null && current.getValue().signum() != 0) result.put(current.getKey(), current.getValue());
        return result;
    }
    private static Map<BigInteger, Integer> multiplyFactors(Map<BigInteger, Integer> existing, long divisor) {
        if (divisor <= 0) throw new IllegalArgumentException("Divisor must be positive");
        var result = new TreeMap<>(existing);
        if(Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException("Exact calculation canceled");
        var factors=DIVISOR_FACTORS.get(divisor);
        if(factors==null){
            var computed=new TreeMap<BigInteger,Integer>();
            factor(BigInteger.valueOf(divisor),prime->computed.merge(prime,1,Math::addExact));
            factors=Map.copyOf(computed);DIVISOR_FACTORS.put(divisor,factors);
        }
        factors.forEach((prime,power)->result.merge(prime,power,Math::addExact));
        return result;
    }
    private static void factor(BigInteger number, java.util.function.Consumer<BigInteger> accept) {
        if (number.equals(BigInteger.ONE)) return;
        if (!number.testBit(0)) { accept.accept(TWO); factor(number.shiftRight(1), accept); return; }
        if (number.isProbablePrime(80)) { accept.accept(number); return; }
        // Pollard rho only factors a recipe's signed-long output count, never the enormous order.
        for (int attempt = 1; attempt <= 32; attempt++) {
            var c = BigInteger.valueOf(attempt);
            var x = TWO; var y = TWO; var divisor = BigInteger.ONE;
            for (int step = 0; step < 200000 && divisor.equals(BigInteger.ONE); step++) {
                if ((step & 255) == 0 && Thread.currentThread().isInterrupted())
                    throw new IllegalArgumentException("Calculation canceled");
                x = x.multiply(x).add(c).mod(number);
                y = y.multiply(y).add(c).mod(number);
                y = y.multiply(y).add(c).mod(number);
                divisor = x.subtract(y).abs().gcd(number);
            }
            if (!divisor.equals(BigInteger.ONE) && !divisor.equals(number)) {
                factor(divisor, accept); factor(number.divide(divisor), accept); return;
            }
        }
        throw new IllegalArgumentException("Recipe count cannot be factored within the calculation budget");
    }
    private static void checkDigits(BigInteger value) {
        if (value.abs().toString().length() > MAX_COMPONENT_DIGITS)
            throw new IllegalArgumentException("Quantity expression is too complex");
    }
}
