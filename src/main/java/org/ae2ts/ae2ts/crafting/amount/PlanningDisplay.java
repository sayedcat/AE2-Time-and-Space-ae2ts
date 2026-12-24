package org.ae2ts.ae2ts.crafting.amount;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class PlanningDisplay {
    private static final String[] UNITS={"","K","M","G","T","P","E"};
    public static String quantity(ExactCount amount){
        var value=amount.asLong();if(value.isEmpty())return amount.display();
        long n=value.getAsLong();if(n<10_000&&n>-10_000)return Long.toString(n);
        var scaled=BigDecimal.valueOf(n);int unit=0;
        while(scaled.abs().compareTo(BigDecimal.valueOf(1000))>=0&&unit<UNITS.length-1){scaled=scaled.movePointLeft(3);unit++;}
        return scaled.setScale(2,RoundingMode.DOWN).stripTrailingZeros().toPlainString()+UNITS[unit];
    }
    public static String phaseKey(int state){return "gui.ae2ts.time_planning."+(state==1?"reading":state==3?"compatibility":"calculating");}
    private PlanningDisplay(){}
}
