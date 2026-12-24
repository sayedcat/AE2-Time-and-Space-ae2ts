package org.ae2ts.ae2ts.crafting;

import java.util.Map;
import java.util.WeakHashMap;
import java.lang.ref.WeakReference;
import org.ae2ts.ae2ts.block.TimeArrayCraftingCpu;

/** Active dispatch time shared by an array's children, including reentrant and repeated calls. */
public final class ArrayDispatchWork {
    public static final long NANOS_PER_TICK=2_000_000L;
    private static final Map<TimeArrayCraftingCpu,State> STATES=new WeakHashMap<>();
    private static final class State {
        long tick=Long.MIN_VALUE,spent,start;int depth;
        final Map<TimeArrayCraftingCpu,Long> children=new WeakHashMap<>();
        TimeArrayCraftingCpu active;
        WeakReference<TimeArrayCraftingCpu> next = new WeakReference<>(null);
        WeakReference<TimeArrayCraftingCpu> first = new WeakReference<>(null);
        WeakReference<TimeArrayCraftingCpu> last = new WeakReference<>(null);
    }
    private ArrayDispatchWork(){}
    private static State state(TimeArrayCraftingCpu host){
        if(host==null||host.port().getLevel()==null)return null;
        var server=host.port().getLevel().getServer();if(server==null)return null;
        var state=STATES.computeIfAbsent(host.pool(),s->new State());long tick=server.getTickCount();
        if(state.tick!=tick&&state.depth==0){
            state.tick=tick;state.spent=0;state.children.clear();
            state.first=state.next;state.next=new WeakReference<>(null);
        }
        return state;
    }
    public static boolean available(TimeArrayCraftingCpu host){
        var s=state(host);if(s==null)return true;
        var first=s.first.get();
        if(first!=null&&first!=host&&!first.cluster.craftingLogic.isJobSuspended()&&first.operationBudget()>0)return false;
        long current=s.depth==0?0:System.nanoTime()-s.start;
        boolean available=s.spent+current<NANOS_PER_TICK
                &&s.children.getOrDefault(host,0L)+(s.active==host?current:0)<host.dispatchTimeAllowance();
        if(!available&&s.spent+current>=NANOS_PER_TICK&&s.active!=host&&s.last.get()!=host&&s.next.get()==null)
            s.next=new WeakReference<>(host);
        return available;
    }
    public static Scope enter(TimeArrayCraftingCpu host){
        var s=state(host);if(s!=null&&s.depth++==0){s.first.clear();s.last=new WeakReference<>(host);s.start=System.nanoTime();s.active=host;}return new Scope(s);
    }
    public static final class Scope implements AutoCloseable {
        private final State state;
        private Scope(State state){this.state=state;}
        @Override public void close(){if(state!=null&&--state.depth==0){
            long elapsed=System.nanoTime()-state.start;state.spent+=elapsed;
            state.children.merge(state.active,elapsed,Long::sum);state.active=null;
        }}
    }
}
