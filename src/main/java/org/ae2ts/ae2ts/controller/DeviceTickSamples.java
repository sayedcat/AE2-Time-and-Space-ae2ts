package org.ae2ts.ae2ts.controller;
import appeng.api.networking.IGridNode;
import java.util.*;
public final class DeviceTickSamples {
 private static final Map<IGridNode,long[]> SAMPLES=new WeakHashMap<>();
 private static final Map<appeng.api.networking.IGrid,Long> WATCH=new WeakHashMap<>();
 private static final class Session {long start,end;final Map<IGridNode,Long> totals=new WeakHashMap<>();}
 private static final Map<appeng.api.networking.IGrid,Session> MANUAL=new WeakHashMap<>();
 public static void start(appeng.api.networking.IGrid grid,long tick){var session=MANUAL.get(grid);if(session!=null&&tick<session.end)return;session=new Session();session.start=tick;session.end=tick+600;MANUAL.put(grid,session);}
 public static boolean manualActive(appeng.api.networking.IGrid grid){var s=MANUAL.get(grid);if(s==null)return false;for(var node:grid.getNodes())return node.getLevel()!=null&&node.getLevel().getGameTime()<s.end;return false;}
 public static boolean sampled(appeng.api.networking.IGrid grid){return MANUAL.containsKey(grid);}
 public static void cableWork(appeng.api.networking.IGrid grid,long nanos){
  var cables=new ArrayList<IGridNode>();for(var n:grid.getNodes())if(n.getOwner() instanceof appeng.parts.networking.CablePart&&enabled(n))cables.add(n);
  if(cables.isEmpty())return;long share=nanos/cables.size(),extra=nanos%cables.size();for(var n:cables)record(n,share+(extra-->0?1:0));
 }
 public static int remaining(appeng.api.networking.IGrid grid,long tick){var s=MANUAL.get(grid);return s==null?0:(int)Math.max(0,(s.end-tick+19)/20);}
 public static void watch(appeng.api.networking.IGrid grid,long tick){WATCH.put(grid,tick+40);}
 public static boolean enabled(IGridNode node){return node.getLevel()!=null&&(WATCH.getOrDefault(node.getGrid(),Long.MIN_VALUE)>=node.getLevel().getGameTime()||remaining(node.getGrid(),node.getLevel().getGameTime())>0);}
 public static void record(IGridNode node,long nanos){long tick=node.getLevel().getGameTime();var session=MANUAL.get(node.getGrid());if(session!=null&&tick<session.end)session.totals.merge(node,Math.max(0,nanos),Long::sum);var a=SAMPLES.computeIfAbsent(node,n->new long[42]);int i=Math.floorMod(tick,20);if(a[i]!=tick){a[i]=tick;a[20+i]=0;}a[20+i]+=Math.max(0,nanos);a[40]=Math.max(a[40],nanos);a[41]=1;}
 public static double average(IGridNode node,long tick){var session=MANUAL.get(node.getGrid());if(session!=null){var total=session.totals.get(node);return total==null?-1:total/(double)Math.max(1,Math.min(tick,session.end)-session.start);}var a=SAMPLES.get(node);if(a==null)return -1;long sum=0;for(int i=0;i<20;i++)if(tick>=a[i]&&tick-a[i]<20)sum+=a[20+i];return sum/20d;}
 private DeviceTickSamples(){}
}
