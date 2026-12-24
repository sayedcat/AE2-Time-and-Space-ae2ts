package org.ae2ts.ae2ts;
import java.math.BigInteger;
import java.util.Random;
import org.ae2ts.ae2ts.crafting.amount.*;

public class ExactCountCheck {
    private static int checks;
    static void eq(ExactCount value, BigInteger expected) {
        if (!value.toBigInteger(20000).equals(expected)) throw new AssertionError(value.display() + " != " + expected);
        if (value.signum() != expected.signum()) throw new AssertionError("sign");
        if (!ExactCount.decode(value.encode()).toBigInteger(20000).equals(expected)) throw new AssertionError("save");
        checks++;
    }
    public static void main(String[] args) {
        Random random = new Random(3904);
        for (int i=0;i<500;i++) {
            BigInteger value = new BigInteger(200, random).subtract(new BigInteger(100, random));
            if (i % 3 == 0) value = value.negate();
            long divisor = random.nextInt(50000)+1;
            var exact = ExactCount.of(value);
            var quotient = value.divideAndRemainder(BigInteger.valueOf(divisor));
            var floor = quotient[0].subtract(quotient[1].signum()<0? BigInteger.ONE : BigInteger.ZERO);
            var ceil = quotient[0].add(quotient[1].signum()>0? BigInteger.ONE : BigInteger.ZERO);
            eq(exact.divideFloor(divisor), floor);
            eq(exact.divideCeiling(divisor), ceil);
            eq(exact.divideCeiling(divisor).multiply(divisor).subtract(exact), ceil.multiply(BigInteger.valueOf(divisor)).subtract(value));
            var second = exact.divideCeiling(divisor).divideCeiling(9).multiply(23).subtract(1);
            eq(second, ceil.add(BigInteger.valueOf(8)).divide(BigInteger.valueOf(9))
                    .subtract(ceil.add(BigInteger.valueOf(8)).signum()<0 && ceil.add(BigInteger.valueOf(8)).mod(BigInteger.valueOf(9)).signum()!=0 ? BigInteger.ONE:BigInteger.ZERO)
                    .multiply(BigInteger.valueOf(23)).subtract(BigInteger.ONE));
        }
        for (String text : new String[]{"1e65536", OrderAmount.REFERENCE_EXPRESSION, "9e((6.02e23)^(6.02e23)-1)","1e6.02e23",
                "2e((6.02e23)^(6.02e23))","1e((6.02e23)^(6.02e23)+1)","20e((6.02e23)^(6.02e23))",
                "2e((6.02e23)^(6.02e23)+65536)"}) {
            var value = ExactCount.of(OrderAmount.parse(text));
            if (!OrderAmount.parse(OrderAmount.parse(text).expression()).equals(OrderAmount.parse(text))) throw new AssertionError("roundtrip");
            var rest = value.subtract(Long.MAX_VALUE).subtract(1000);
            if (rest.compareTo(value)>=0 || rest.asLong().isPresent()) throw new AssertionError("range");
            if (!rest.add(Long.MAX_VALUE).add(1000).subtract(value).isZero()) throw new AssertionError("loss");
            if (ExactCount.decode(rest.encode()).compareTo(rest)!=0) throw new AssertionError("save huge");
            for (long divisor : new long[]{1,2,3,4,9,16,64,12345,2147483647L,Long.MAX_VALUE}) {
                var rounded = rest.divideCeiling(divisor);
                var excess = rounded.multiply(divisor).subtract(rest);
                if (excess.signum()<0 || excess.compareTo(ExactCount.of(divisor))>=0) throw new AssertionError("ceil "+divisor);
                if (ExactCount.decode(rounded.encode()).compareTo(rounded)!=0) throw new AssertionError("save divided");
                if (rounded.multiply(divisor).remainder(divisor)!=0) throw new AssertionError("remainder");
                checks++;
            }
        }
        var reference=ExactCount.of(OrderAmount.parse(OrderAmount.REFERENCE_EXPRESSION));
        for(String text:new String[]{"2e((6.02e23)^(6.02e23))","1e((6.02e23)^(6.02e23)+1)",
                "20e((6.02e23)^(6.02e23))","2e((6.02e23)^(6.02e23)+65536)"}) {
            if(ExactCount.of(OrderAmount.parse(text)).compareTo(reference)<=0)throw new AssertionError("Old ceiling retained: "+text);
            checks++;
        }
        for(int exponent=0;exponent<300;exponent++) {
            BigInteger power = BigInteger.TEN.pow(exponent);
            var a = ExactCount.of(exponent==0?OrderAmount.parse("1"):OrderAmount.parse("1e"+exponent));
            eq(a.subtract(ExactCount.of(power)),BigInteger.ZERO);
            eq(a.subtract(ExactCount.of(power.add(BigInteger.ONE))),BigInteger.ONE.negate());
            eq(a.add(1).subtract(ExactCount.of(power)),BigInteger.ONE);
        }
        eq(ExactCount.of(Long.MIN_VALUE),BigInteger.valueOf(Long.MIN_VALUE));
        eq(ExactCount.of(Long.MAX_VALUE),BigInteger.valueOf(Long.MAX_VALUE));
        if (ExactCount.of(Long.MAX_VALUE).add(1).asLong().isPresent())throw new AssertionError("overflow");
        if(ExactCount.of(Long.MIN_VALUE).subtract(1).asLong().isPresent())throw new AssertionError("underflow");
        for (String bad : new String[]{"2:1,|1:n:0,", "4:1,|4:n:0,", "|1:n:-1,", "|1:n:0,1:n:0,"}) {
            try { ExactCount.decode(bad);throw new AssertionError("Invalid accepted "+bad); } catch(IllegalArgumentException ok){}
        }
        System.out.println("Exact arithmetic assertions passed: "+checks);
    }
}
