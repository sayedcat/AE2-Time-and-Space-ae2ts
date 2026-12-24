package org.ae2ts.ae2ts.meinterface;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class InterfaceTransferConfig {
    public static double interval(TimeTechInterfaceHost host,boolean output){return host.timeLogic().transferInterval(output);}
    /** Legacy source compatibility only; global configuration is retired. */
    public static double interval(int tier,boolean output){return 10;}
    /** Per-host, per-direction phase; repeated callbacks cannot duplicate a game tick. */
    public static final class Clock {
        private long last=Long.MIN_VALUE;
        private double phase,previous=Double.NaN;
        public int due(long now,double interval){
            if(!Double.isFinite(interval)||interval<.1||interval>2147483647.0)interval=10;
            if(last==now)return 0;
            if(now<last||interval!=previous){phase=0;previous=interval;}
            last=now;
            // Advance only one active tick: unloaded/offline time never becomes a backlog.
            phase+=1;
            int count=(int)Math.floor((phase+1e-9)/interval);
            if(count>0)phase=Math.max(0,phase-count*interval);
            return Math.min(10,count);
        }
        public void reset(){last=Long.MIN_VALUE;phase=0;previous=Double.NaN;}
    }
    private InterfaceTransferConfig(){}
}
