package org.ae2ts.ae2ts.crafting;

import java.util.*;
import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.*;
import net.minecraft.nbt.*;
import org.ae2ts.ae2ts.crafting.amount.*;
import org.ae2ts.ae2ts.machine.TierNetworkWork;

public final class InternalCpuSettlement {
    private static final Map<Object,State> STATES=new WeakHashMap<>();
    private static final ThreadLocal<appeng.api.networking.security.IActionSource> PAYMENT=new ThreadLocal<>();
    public static boolean paying(appeng.api.networking.security.IActionSource source){return source!=null&&PAYMENT.get()==source;}
    private static final class State {
        final List<TierNetworkWork> paid=new ArrayList<>();
        final LinkedHashMap<AEKey,ExactCount> rows=new LinkedHashMap<>();
        final List<AEKey> order=new ArrayList<>();
        int shown;long nextTick;String reason="";
    }
    static void clear(){STATES.clear();}
    static void start(ImmediateCpu cpu,List<AEKey> order) {
        if(STATES.containsKey(cpu.logic))return;
        var job=cpu.original==null?cpu.exact():ExactCpuJob.internalize(cpu.original);
        if(job==null)return;job.internalSettlement=true;
        var state=new State();state.order.addAll(order);
        for(var key:job.keys())if(!state.order.contains(key))state.order.add(key);
        for(var key:state.order)state.rows.put(key,job.pending(key).add(job.waiting.getOrDefault(key,ExactCount.ZERO)).max(job.inventory.getOrDefault(key,ExactCount.ZERO)));
        STATES.put(cpu.logic,state);cpu.dirty();
    }
    public static boolean paidPattern(Object logic,IPatternDetails pattern){return paidTier(new ImmediateCpu(ExactCpuJob.cpu(logic),logic),pattern)>0;}
    private static int paidTier(ImmediateCpu cpu,IPatternDetails pattern){
        int tier=0;
        for(var provider:((appeng.me.service.CraftingService)cpu.grid().getCraftingService()).getProviders(pattern)) {
            if(!(provider instanceof appeng.helpers.patternprovider.PatternProviderLogic p))continue;
            var host=((org.ae2ts.ae2ts.mixin.PatternProviderLogicAccessor)p).ae2ts$getHost();
            var block=host.getBlockEntity();
            if(block instanceof appeng.blockentity.crafting.PatternProviderBlockEntity inlet){
                if(org.ae2ts.ae2ts.hollow.HollowStructure.owner(inlet)!=null)tier=5;
                else if(org.ae2ts.ae2ts.factory.FactoryStructure.owner(inlet)!=null)tier=Math.max(tier,4);
            }
        }
        return tier;
    }
    static void tick(ImmediateCpu cpu) {
        var state=STATES.get(cpu.logic);if(state==null){start(cpu,List.of());state=STATES.get(cpu.logic);}
        var job=cpu.exact();if(state==null||job==null||!job.internallyReady())return;
        long now=cpu.level().getGameTime();if(now<state.nextTick)return;state.nextTick=now+ImmediateExecution.PRODUCT_INTERVAL_TICKS;
        var owner=cpu.link().getCraftingID();
        var seen=Collections.newSetFromMap(new IdentityHashMap<Object,Boolean>());
        for(var node:cpu.grid().getNodes())if(node.getOwner() instanceof appeng.blockentity.crafting.PatternProviderBlockEntity inlet){
            var f=org.ae2ts.ae2ts.factory.FactoryStructure.owner(inlet);
            if(f!=null&&seen.add(f)){var work=f.recall(owner);if(work.hasContents())state.paid.add(work);}
            var c=org.ae2ts.ae2ts.hollow.HollowStructure.owner(inlet);
            if(c!=null&&seen.add(c)){var work=c.recall(owner);if(work.hasContents())state.paid.add(work);}
        }
        ImmediateExecution.recallChambers(cpu);
        // A completed external machine can return through ordinary ME storage rather than
        // the crafting insertion route. Reconcile only by transferring real network stock.
        for(var entry:new ArrayList<>(job.waiting.entrySet())){
            var key=entry.getKey();
            if(key.equals(job.output))continue;
            long offered=entry.getValue().transferAmount(Long.MAX_VALUE);
            var storage=cpu.grid().getStorageService().getInventory();
            long extracted=storage.extract(key,offered,Actionable.MODULATE,ExactCpuJob.source(cpu.logic));
            if(extracted<=0)continue;
            long accepted=job.insertOwned(cpu.logic,key,extracted,Actionable.MODULATE);
            if(accepted<extracted){
                long rest=extracted-accepted;
                long returned=storage.insert(key,rest,Actionable.MODULATE,ExactCpuJob.source(cpu.logic));
                if(returned<rest)ExactCpuJob.add(job.inventory,key,ExactCount.of(rest-returned));
            }
        }

        var host=((org.ae2ts.ae2ts.block.TimeArrayCpuBridge)cpu.cpu).ae2ts$arrayHost().port();
        var paymentSource=ExactCpuJob.source(cpu.logic);
        for(var work:List.copyOf(state.paid)) {
            PAYMENT.set(paymentSource);
            try{work.settleInternal(host,cpu.grid(),paymentSource,stack->job.insertOwned(cpu.logic,stack.what(),stack.amount(),Actionable.MODULATE));}
            finally{PAYMENT.remove();}
            if(!work.hasContents())state.paid.remove(work);
        }
        State target=state;int budget=256;long deadline=System.nanoTime()+2_000_000;
        while(budget-->0&&System.nanoTime()<deadline){
            boolean progressed=false;
            var patterns=job.ordered()?job.orderedPattern()==null?List.<IPatternDetails>of():List.of(job.orderedPattern()):new ArrayList<>(job.tasks.keySet());
            for(var pattern:patterns)if(ExactImmediate.pendingInternal(cpu.logic,pattern,(p,inputs)->{
                int tier=paidTier(cpu,p);if(tier==0)return false;
                var work=new TierNetworkWork(tier);
                boolean accepted=ImmediateOrderContext.dispatch(owner,()->work.accept(host,1,p,inputs));
                if(accepted)target.paid.add(work);return accepted;
            })){progressed=true;break;}
            if(!progressed)break;
        }
        boolean done=job.tasks.isEmpty()&&job.waiting.isEmpty()&&state.paid.isEmpty();
        String reason=done?"":!state.paid.isEmpty()?"正在 CPU 内结算配方，等待所需能源或时间":!job.waiting.isEmpty()?"等待外部机器交回本订单的材料或产物":"等待原料、能源、时间或有效配方";
        if(!reason.equals(state.reason)){
            state.reason=reason;
            if(!reason.isEmpty())org.slf4j.LoggerFactory.getLogger(InternalCpuSettlement.class).info("Internal instant order {}: {}; remaining={}, tasks={}, waiting={}, heldOutput={}",owner,reason,job.remaining.display(),job.tasks.size(),job.waiting.entrySet().stream().map(e->e.getKey()+"="+e.getValue().display()).toList(),job.inventory.getOrDefault(job.output,ExactCount.ZERO).display());
        }
        if(!done&&now%20<3&&cpu.level() instanceof net.minecraft.server.level.ServerLevel level)
            for(var player:level.players())if(player.containerMenu instanceof appeng.menu.me.crafting.CraftingCPUMenu menu
                    && ((SelectedCraftingCpu)menu).ae2ts$getSelectedCraftingCpu()==cpu.cpu)
                player.displayClientMessage(net.minecraft.network.chat.Component.literal("瞬发执行中"),true);
        if(done){
            if(cpu.level() instanceof net.minecraft.server.level.ServerLevel level)
                for(var player:level.players())if(player.containerMenu instanceof appeng.menu.me.crafting.CraftingCPUMenu menu
                        &&((SelectedCraftingCpu)menu).ae2ts$getSelectedCraftingCpu()==cpu.cpu)
                    player.playNotifySound(net.minecraft.sounds.SoundEvents.UI_TOAST_IN,net.minecraft.sounds.SoundSource.PLAYERS,.5f,1.0f);
            job.finishInternal(cpu.logic);return;
        }
        job.revision++;cpu.dirty();
    }
    public static appeng.menu.me.crafting.CraftingStatus status(Object logic,boolean suspended){
        var s=STATES.get(logic);var job=ExactCpuJob.get(logic);if(s==null||job==null)return null;
        var entries=new ArrayList<appeng.menu.me.crafting.CraftingStatusEntry>();
        for(int i=0;i<s.order.size();i++){
            var key=s.order.get(i);
            var stored=job.inventory.getOrDefault(key,ExactCount.ZERO);
            var active=job.waiting.getOrDefault(key,ExactCount.ZERO);
            var pending=job.pending(key);
            if(!stored.isZero()||!active.isZero()||!pending.isZero())
                entries.add(new ExactStatusEntry(i,key,stored,active,pending,true));
        }
        return new appeng.menu.me.crafting.CraftingStatus(true,0,ExactCpuJob.display(job.remaining),ExactCpuJob.display(job.requested),entries,suspended);
    }
    public static void save(Object logic,CompoundTag tag,net.minecraft.core.HolderLookup.Provider registries){
        var s=STATES.get(logic);if(s==null)return;var data=new CompoundTag();data.putInt("shown",s.shown);
        var rows=new ListTag();for(var k:s.order){var row=k.toTagGeneric(registries);row.putString("amount",s.rows.getOrDefault(k,ExactCount.ONE).encode());rows.add(row);}data.put("rows",rows);
        var paid=new ListTag();for(var w:s.paid){var t=new CompoundTag();t.putInt("tier",w.tier());w.save(t,registries);paid.add(t);}data.put("paid",paid);tag.put("Ae2tsInternalSettlement",data);
    }
    public static void load(Object logic,CompoundTag tag,net.minecraft.core.HolderLookup.Provider registries){
        STATES.remove(logic);if(!tag.contains("Ae2tsInternalSettlement"))return;
        var data=tag.getCompound("Ae2tsInternalSettlement");var s=new State();
        for(var raw:data.getList("rows",10)){var row=(CompoundTag)raw;var k=AEKey.fromTagGeneric(registries,row);if(k!=null){s.order.add(k);s.rows.put(k,ExactCount.decode(row.getString("amount")));}}
        s.shown=Math.clamp(data.getInt("shown"),0,s.order.size());
        for(var raw:data.getList("paid",10)){var t=(CompoundTag)raw;int tier=t.getInt("tier");if(tier!=4&&tier!=5)throw new IllegalArgumentException("Invalid internal machine tier");var w=new TierNetworkWork(tier);w.load(t,registries);s.paid.add(w);}
        STATES.put(logic,s);
    }
    static void finish(ImmediateCpu cpu){
        var s=STATES.remove(cpu.logic);if(s==null)return;
        // Cancellation returns unconsumed materials and paid in-flight results, never both forms.
        var refund=new KeyCounter();for(var work:s.paid)work.releaseInternal(refund);
        for(var e:refund)cpu.inventory().insert(e.getKey(),e.getLongValue(),Actionable.MODULATE);
    }
    public static void cancel(Object logic){
        if(logic instanceof appeng.crafting.execution.CraftingCpuLogic nativeLogic)finish(new ImmediateCpu(nativeLogic));
    }
    private InternalCpuSettlement(){}
}
