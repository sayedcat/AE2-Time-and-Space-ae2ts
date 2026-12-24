package org.ae2ts.ae2ts.storage.cosmic;

import java.math.BigInteger;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Capacity stays symbolic: expanding its 646-million-digit decimal is never necessary. */
public final class CosmicAmounts {
    public static final int CAPACITY_BITS = Integer.MAX_VALUE;
    public static final String CAPACITY = "2^2147483647−1";
    private static final String[] UNITS = {"", "K", "M", "G", "T", "P", "E", "Z", "Y", "R", "Q"};
    private static final BigInteger Q = BigInteger.TEN.pow(30);
    private static final BigInteger SCIENCE_THRESHOLD = Q.multiply(BigInteger.valueOf(9999)).divide(BigInteger.TEN);
    public static boolean fits(BigInteger amount) { return amount.signum() >= 0 && amount.bitLength() <= CAPACITY_BITS; }
    public static String format(BigInteger amount) {
        if (amount.compareTo(SCIENCE_THRESHOLD) > 0) {
            String digits=amount.toString();
            int exponent=digits.length()-1-30;
            String lead=digits.substring(0,Math.min(4,digits.length()));
            return new BigDecimal(new BigInteger(lead),lead.length()-1).stripTrailingZeros().toPlainString()+"e"+exponent+" Q";
        }
        int unit=0; BigInteger divisor=BigInteger.ONE;
        while(unit<UNITS.length-1 && amount.compareTo(divisor.multiply(BigInteger.valueOf(1000)))>=0) {
            divisor=divisor.multiply(BigInteger.valueOf(1000)); unit++;
        }
        if(unit==0)return amount.toString();
        return new BigDecimal(amount).divide(new BigDecimal(divisor),1,RoundingMode.DOWN).stripTrailingZeros().toPlainString()+UNITS[unit];
    }
    private CosmicAmounts() {}
}
