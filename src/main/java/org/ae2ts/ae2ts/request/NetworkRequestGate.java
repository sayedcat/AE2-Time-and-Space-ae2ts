package org.ae2ts.ae2ts.request;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.me.storage.NetworkStorage;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.lang.ref.WeakReference;
import java.util.*;

public final class NetworkRequestGate {
    private static final Map<NetworkStorage,List<WeakReference<NetworkRequestBlockEntity>>> GATES=new WeakHashMap<>();
    private static final ThreadLocal<Boolean> RELEASING=ThreadLocal.withInitial(()->false);
    private static final ThreadLocal<NetworkRequestBlockEntity> MANUAL_OWNER=new ThreadLocal<>();
    private record Rule(NetworkRequestBlockEntity owner,int index){
        NetworkRequestRule rule(){return owner.rule(index);}
        long target(){return owner.target(index);}
    }
    public static void attach(NetworkRequestBlockEntity be,NetworkStorage storage){
        detach(be);GATES.computeIfAbsent(storage,k->new ArrayList<>()).add(new WeakReference<>(be));
    }
    public static void detach(NetworkRequestBlockEntity be){
        GATES.values().removeIf(list->{list.removeIf(ref->ref.get()==null||ref.get()==be);return list.isEmpty();});
    }
    private static List<Rule> matching(NetworkStorage storage,AEKey key,int side){
        var refs=GATES.get(storage);if(refs==null)return List.of();
        var result=new ArrayList<Rule>();
        for(var ref:refs){var be=ref.get();if(be==null||!be.tracks(storage)||(side==0&&be==MANUAL_OWNER.get()))continue;
            for(int i=side;i<NetworkRequestBlockEntity.RULE_COUNT;i+=2)if(be.enabled(i)&&key.equals(be.key(i)))result.add(new Rule(be,i));}
        result.sort(Comparator.comparingLong((Rule r)->r.owner.getBlockPos().asLong()).thenComparingInt(Rule::index));return result;
    }
    public static long stock(NetworkStorage storage,AEKey key){
        var amounts=new KeyCounter();storage.getAvailableStacks(amounts);return Math.max(0,amounts.get(key));
    }
    public static long insert(NetworkStorage storage,AEKey key,long amount,Actionable mode,IActionSource source,Operation<Long> original){
        if(amount<=0)return original.call(key,amount,mode,source);
        var gates=matching(storage,key,0);if(gates.isEmpty())return original.call(key,amount,mode,source);
        long current=stock(storage,key),allowed=amount;
        for(var gate:gates)allowed=Math.min(allowed,gate.rule().incoming(current,gate.target(),amount));
        // Recheck the intersection: reducing a request to an upper cap may invalidate a lower/equal rule.
        for(var gate:gates)if(gate.rule().incoming(current,gate.target(),allowed)!=allowed){allowed=0;break;}
        if(allowed>0&&gates.stream().anyMatch(g->g.rule()!=NetworkRequestRule.AT_MOST)){
            long possible=original.call(key,allowed,Actionable.SIMULATE,source);
            for(var gate:gates)if(gate.rule().incoming(current,gate.target(),possible)!=possible){allowed=0;break;}
        }
        long stored=allowed==0?0:original.call(key,allowed,mode,source);
        // Full network storage is still the sender's responsibility; cache only what the rule withheld.
        long withheld=amount-allowed;
        if(RELEASING.get()||withheld==0)return stored;
        long buffered=0;
        var visited=new HashSet<NetworkRequestBlockEntity>();
        for(var gate:gates){
            if(!visited.add(gate.owner))continue;
            long accepted=gate.owner.buffer(key,withheld-buffered,mode==Actionable.SIMULATE);buffered+=accepted;
            if(buffered==withheld)break;
        }
        return stored+buffered;
    }
    public static long extract(NetworkStorage storage,AEKey key,long amount,Actionable mode,IActionSource source,Operation<Long> original){
        if(amount<=0)return original.call(key,amount,mode,source);
        var gates=matching(storage,key,1);if(gates.isEmpty())return original.call(key,amount,mode,source);
        long current=stock(storage,key);
        for(var gate:gates)if(!gate.rule().matches(current,gate.target()))return 0;
        return original.call(key,amount,mode,source);
    }
    public static long release(NetworkRequestBlockEntity owner,NetworkStorage storage,AEKey key,long amount){
        boolean previous=RELEASING.get();RELEASING.set(true);
        try{return storage.insert(key,amount,Actionable.MODULATE,IActionSource.ofMachine(owner));}
        finally{RELEASING.set(previous);}
    }
    public static long admit(NetworkRequestBlockEntity owner,NetworkStorage storage,AEKey key,long amount){
        var previous=MANUAL_OWNER.get();MANUAL_OWNER.set(owner);
        try{return release(owner,storage,key,amount);}
        finally{if(previous==null)MANUAL_OWNER.remove();else MANUAL_OWNER.set(previous);}
    }
    private NetworkRequestGate(){}
}
