package org.ae2ts.ae2ts.request;

/** All arithmetic uses subtraction to avoid overflow near long capacity. */
public enum NetworkRequestRule {
    AT_LEAST(">="),EQUAL("="),AT_MOST("<=");
    public final String symbol;
    NetworkRequestRule(String symbol){this.symbol=symbol;}
    public boolean matches(long stock,long target){return switch(this){
        case AT_LEAST->stock>=target;case EQUAL->stock==target;case AT_MOST->stock<=target;
    };}
    public long incoming(long stock,long target,long requested){
        if(requested<=0)return 0;
        return switch(this){
            case AT_MOST->stock>=target?0:Math.min(requested,target-stock);
            case EQUAL->stock>=target||requested<target-stock?0:target-stock;
            case AT_LEAST->stock>=target||requested>=target-stock?requested:0;
        };
    }
    public static NetworkRequestRule at(int value){return values()[Math.clamp(value,0,2)];}
}
