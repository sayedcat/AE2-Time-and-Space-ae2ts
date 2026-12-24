package org.ae2ts.ae2ts.block.client;

public final class TimeArrayVisualClock {
    private long start=Long.MIN_VALUE,lastNanos;
    private double seconds;
    public double sample(long startTick,double serverSeconds,long now,boolean paused){
        if(start!=startTick){start=startTick;seconds=Math.max(0,serverSeconds);lastNanos=now;return seconds;}
        double elapsed=Math.max(0,(now-lastNanos)/1_000_000_000.0);lastNanos=now;
        if(!paused){
            // Packet/tick timing corrections adjust speed gently, never rewind the rings.
            double correction=Math.clamp(serverSeconds-(seconds+elapsed),-elapsed*.1,elapsed*.1);
            seconds+=elapsed+correction;
        }
        return seconds;
    }
}
