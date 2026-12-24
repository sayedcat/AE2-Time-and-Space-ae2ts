package org.ae2ts.ae2ts.terminal;

import appeng.api.stacks.AmountFormat;
import java.math.BigDecimal;
import java.text.NumberFormat;

public final class FluidBucketDisplay {
    public static String format(long milliBuckets, AmountFormat format) {
        if(format==AmountFormat.FULL){
            var numbers=NumberFormat.getNumberInstance();numbers.setMaximumFractionDigits(3);
            return numbers.format(BigDecimal.valueOf(milliBuckets,3))+" B";
        }
        return appeng.util.ReadableNumberConverter.format(milliBuckets/1000.0,format==AmountFormat.SLOT?4:3);
    }
    private FluidBucketDisplay(){}
}
