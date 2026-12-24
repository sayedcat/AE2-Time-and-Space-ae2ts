package org.ae2ts.ae2ts;

import java.lang.management.ManagementFactory;
import java.util.Arrays;
import org.ae2ts.ae2ts.block.client.TimePolyhedronAnimation;
import org.ae2ts.ae2ts.block.client.TimeStarRingAnimation;

/** Repeatable headless CPU/allocation probe; no client launch or FPS claims. */
public final class TimeArrayAnimationBenchmark {
    private static volatile Object sink;
    private static void measure(String label,java.util.function.IntFunction<Object> work,int count) {
        var bean=(com.sun.management.ThreadMXBean)ManagementFactory.getThreadMXBean();
        bean.setThreadAllocatedMemoryEnabled(true);
        for(int i=0;i<20;i++)sink=work.apply(i);
        long thread=Thread.currentThread().threadId(),before=bean.getThreadAllocatedBytes(thread);
        long[] times=new long[count];
        for(int i=0;i<count;i++){long start=System.nanoTime();sink=work.apply(i);times[i]=System.nanoTime()-start;}
        long allocated=bean.getThreadAllocatedBytes(thread)-before;Arrays.sort(times);
        System.out.printf(java.util.Locale.ROOT,"%s: median=%.3f ms p95=%.3f ms allocated=%.1f KB/sample%n",label,times[count/2]/1e6,times[(int)(count*.95)]/1e6,allocated/(1024.0*count));
    }
    public static void main(String[] args) {
        var clock=new org.ae2ts.ae2ts.block.client.TimeArrayVisualClock();long now=1_000_000_000L;
        double last=clock.sample(10,20,now,false);
        for(int i=1;i<=600;i++){
            now+=16_666_667;double server=20+i/60.0+(i%50==0?-.15:0);
            double value=clock.sample(10,server,now,false),delta=value-last;
            if(delta<.0149||delta>.0184)throw new AssertionError("Visual clock jerk "+delta);last=value;
        }
        if(clock.sample(10,30,now+1_000_000_000L,true)!=last)throw new AssertionError("Pause advanced visual clock");
        if(clock.sample(11,0,now+2_000_000_000L,false)!=0)throw new AssertionError("New formation did not restart");
        TimePolyhedronGeometryCheck.main(new String[0]);
        System.out.println("PASS visual clock: delayed ticks never rewind; pause and formation restart preserved");
        measure("star sample",i->TimeStarRingAnimation.sample(20+i/30.0),160);
        measure("star renderer reused poses",i->{double time=20+i/30.0;for(var arc:TimeStarRingAnimation.arcsView())if(TimeStarRingAnimation.trackOpacity(arc.track().index(),time)>0)sink=TimeStarRingAnimation.rotation(arc.track(),time);return sink;},300);
        measure("curved shell cache miss",i->TimePolyhedronAnimation.sample(37+i/120.0),60);
        measure("shared shell cache hit",i->TimePolyhedronAnimation.sampleCached(37),300);
    }
}
