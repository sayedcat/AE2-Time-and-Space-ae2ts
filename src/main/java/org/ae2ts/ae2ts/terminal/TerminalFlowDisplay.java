package org.ae2ts.ae2ts.terminal;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import net.minecraft.world.item.ItemStack;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;

/** Small public face summary; never contains device histories or inventories. */
public record TerminalFlowDisplay(AEKey item, String input, String output, String inputRate, String outputRate,
        String stock, String netRate) {
    public static final TerminalFlowDisplay EMPTY = new TerminalFlowDisplay(null,"0","0","0","0","0","0");

    public static TerminalFlowDisplay of(AEKey item, TerminalFlowTracker.Ledger ledger, long tick) {
        return of(item,ledger,tick,0);
    }
    public static TerminalFlowDisplay of(AEKey item, TerminalFlowTracker.Ledger ledger, long tick, long stock) {
        return of(item,ledger,tick,stock,true);
    }
    public static TerminalFlowDisplay of(AEKey item, TerminalFlowTracker.Ledger ledger, long tick, long stock, boolean online) {
        String in=online?ledger.input.rate(tick).toString():"0",out=online?ledger.output.rate(tick).toString():"0";
        return item==null?EMPTY:new TerminalFlowDisplay(item,quantity(item,ledger.input.total.toString()),
                quantity(item,ledger.output.total.toString()),quantity(item,in),
                quantity(item,out),quantity(item,Long.toString(stock)),
                signedNet(item,in,out));
    }

    public static AEKey markerKey(ItemStack stack){
        var generic=GenericStack.fromItemStack(stack);
        return generic==null?null:generic.what();
    }
    public static String unit(AEKey key){
        if(key instanceof appeng.api.stacks.AEFluidKey||key==org.ae2ts.ae2ts.substance.TimeKey.INSTANCE)return "B";
        return key!=null&&key.getId().toString().equals("appflux:fe")?"FE":"";
    }
    public String unit(){return unit(item);}

    public static final int NEGATIVE=0xffbf4242, POSITIVE=0xff24803e, NEUTRAL=0xff4c626c;
    public static final int FACE_NEGATIVE=0xffff9c9c, FACE_POSITIVE=0xffa1edb3, FACE_NEUTRAL=0xffd9e3e9;
    public static int netColour(String value,boolean face){
        return value.startsWith("-")?(face?FACE_NEGATIVE:NEGATIVE):value.startsWith("+")
                ?(face?FACE_POSITIVE:POSITIVE):(face?FACE_NEUTRAL:NEUTRAL);
    }
    public static String signedNet(String input,String output){
        return signed(new BigInteger(input).subtract(new BigInteger(output)));
    }
    public static String signedNet(AEKey key,String input,String output){
        var value=new BigInteger(input).subtract(new BigInteger(output));
        return (value.signum()>0?"+":value.signum()<0?"-":"")+quantity(key,value.abs().toString());
    }
    public static String exact(AEKey key,String amount){
        return new BigDecimal(new BigInteger(amount),bucket(key)?3:0).stripTrailingZeros().toPlainString();
    }
    private static boolean bucket(AEKey key){return key instanceof appeng.api.stacks.AEFluidKey||key==org.ae2ts.ae2ts.substance.TimeKey.INSTANCE;}
    public static String quantity(AEKey key,String value){
        if(!bucket(key))return quantity(value);
        var amount=new BigInteger(value);
        if(amount.abs().compareTo(BigInteger.valueOf(1_000_000))<0)return exact(key,value);
        return quantity(amount.divide(BigInteger.valueOf(1000)).toString());
    }
    public static String signed(BigInteger value){
        return (value.signum()>0?"+":value.signum()<0?"-":"")+quantity(value.abs().toString());
    }
    public static String directed(String value,boolean input){
        return (input?"+":"-")+quantity(value);
    }
    public static int directionColour(boolean input){return input?POSITIVE:NEGATIVE;}

    public static String quantity(String value) {
        try {
            var number=new BigInteger(value);
            int digits=number.toString().length();
            if(digits>21)return new BigDecimal(number).movePointLeft(digits-1).setScale(1,RoundingMode.DOWN)
                    .stripTrailingZeros().toPlainString()+"e"+(digits-1);
            String[] units={"","K","M","G","T","P","E"};
            int unit=Math.min(6,Math.max(0,(digits-1)/3));
            return unit==0?number.toString():new BigDecimal(number).movePointLeft(unit*3)
                    .setScale(1,RoundingMode.DOWN).stripTrailingZeros().toPlainString()+units[unit];
        } catch(NumberFormatException e) {return "0";}
    }
}
