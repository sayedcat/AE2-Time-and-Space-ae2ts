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
        final TierNetworkWork serverWork=new TierNetworkWork(5);
        final List<TierNetworkWork> recoveredServerWork=new ArrayList<>();
        final LinkedHashMap<AEKey,ExactCount> rows=new LinkedHashMap<>();
        final List<AEKey> order=new ArrayList<>();
        final Set<AEKey> storedOnly=new HashSet<>();
        int shown;long nextTick;String reason="";
        int externalCursor;
        int internalCursor;
        long nextRecall;
        final Set<IPatternDetails> externalReported=new HashSet<>();
    }
    static void clear(){STATES.clear();}
    static void recovered(ImmediateCpu cpu,TierNetworkWork work){var state=STATES.get(cpu.logic);if(state==null)throw new IllegalStateException("Missing CPU custody");state.recoveredServerWork.add(work);}
    static void start(ImmediateCpu cpu,List<AEKey> order) {
        if(STATES.containsKey(cpu.logic))return;
        var job=cpu.original==null?cpu.exact():ExactCpuJob.internalize(cpu.original);
        if(job==null)return;job.internalSettlement=true;
        var state=new State();state.order.addAll(order);
        for(var key:job.keys())if(!state.order.contains(key))state.order.add(key);
        for(var key:state.order)state.rows.put(key,job.pending(key).add(job.waiting.getOrDefault(key,ExactCount.ZERO)).max(job.inventory.getOrDefault(key,ExactCount.ZERO)));
        for(var key:state.order)if(job.pending(key).isZero()&&job.waiting.getOrDefault(key,ExactCount.ZERO).isZero()
                &&!job.inventory.getOrDefault(key,ExactCount.ZERO).isZero())state.storedOnly.add(key);
        STATES.put(cpu.logic,state);cpu.dirty();
    }
    public static boolean paidPattern(Object logic,IPatternDetails pattern){return paidTier(new ImmediateCpu(ExactCpuJob.cpu(logic),logic),pattern)>0;}
    private static int paidTier(ImmediateCpu cpu,IPatternDetails pattern){
        int tier=0;
        for(var provider:((appeng.me.service.CraftingService)cpu.grid().getCraftingService()).getProviders(pattern)) {
            for(var target:ImmediateRoutes.targets(provider)){
                var machine=target.block();
                if(machine instanceof org.ae2ts.ae2ts.assembly.SpacetimeAssemblyBlockEntity)tier=Math.max(tier,3);
                else if(machine instanceof org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity)tier=Math.max(tier,2);
                else if(machine instanceof org.ae2ts.ae2ts.injector.TimeInjectorBlockEntity)tier=Math.max(tier,1);
            }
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
        var array=cpu.cpu instanceof org.ae2ts.ae2ts.block.TimeArrayCpuBridge bridge?bridge.ae2ts$arrayHost():null;
        if(array!=null&&!ArrayDispatchWork.available(array))return;
        try(var scope=array==null?null:ArrayDispatchWork.enter(array)){settle(cpu);}
    }
    private static void settle(ImmediateCpu cpu){
        var state=STATES.get(cpu.logic);if(state==null){start(cpu,List.of());state=STATES.get(cpu.logic);}
        var job=cpu.exact();if(state==null||job==null||!job.internallyReady())return;
        long now=cpu.level().getGameTime();
        var owner=cpu.link().getCraftingID();
        if(now>=state.nextRecall){
        state.nextRecall=now+20;
        var seen=Collections.newSetFromMap(new IdentityHashMap<Object,Boolean>());
        for(var node:cpu.grid().getNodes())if(node.getOwner() instanceof appeng.blockentity.crafting.PatternProviderBlockEntity inlet){
            var f=org.ae2ts.ae2ts.factory.FactoryStructure.owner(inlet);
            if(f!=null&&seen.add(f)){var work=f.recall(owner);if(work.hasContents())state.paid.add(work);}
            var c=org.ae2ts.ae2ts.hollow.HollowStructure.owner(inlet);
            if(c!=null&&seen.add(c)){var work=c.recall(owner);if(work.hasContents())state.paid.add(work);}
        }
        ImmediateExecution.recallChambers(cpu);
        }

        var host=((org.ae2ts.ae2ts.block.TimeArrayCpuBridge)cpu.cpu).ae2ts$arrayHost().port();
        var paymentSource=ExactCpuJob.source(cpu.logic);
        for(var work:List.copyOf(state.paid)) {
            PAYMENT.set(paymentSource);
            try{work.settleDirect(host,cpu.grid(),paymentSource,stack->job.insertOwned(cpu.logic,stack.what(),stack.amount(),Actionable.MODULATE),org.ae2ts.ae2ts.machine.TierRecipeCatalog.byId(cpu.level()));}
            finally{PAYMENT.remove();}
            if(!work.hasContents())state.paid.remove(work);
        }
        PAYMENT.set(paymentSource);
        try{state.serverWork.settleDirect(host,cpu.grid(),paymentSource,stack->job.insertOwned(cpu.logic,stack.what(),stack.amount(),Actionable.MODULATE),ServerInstantRecipes.legacyEntries(cpu.level(),state.serverWork));}
        finally{PAYMENT.remove();}
        for(var work:List.copyOf(state.recoveredServerWork)){
            PAYMENT.set(paymentSource);
            try{work.settleDirect(host,cpu.grid(),paymentSource,stack->job.insertOwned(cpu.logic,stack.what(),stack.amount(),Actionable.MODULATE),ServerInstantRecipes.legacyEntries(cpu.level(),work));}
            finally{PAYMENT.remove();}
            if(!work.hasContents())state.recoveredServerWork.remove(work);
        }
        int budget=256;long deadline=System.nanoTime()+2_000_000L;
        while(budget-->0&&System.nanoTime()<deadline){
            boolean progressed=false;
            var patterns=job.ordered()?job.orderedPattern()==null?List.<IPatternDetails>of():List.of(job.orderedPattern()):new ArrayList<>(job.tasks.keySet());
            for(int probe=0;probe<patterns.size()&&probe<64&&System.nanoTime()<deadline;probe++){
                var pattern=patterns.get(Math.floorMod(state.internalCursor++,patterns.size()));
                if(ExactImmediate.direct(cpu.logic,pattern)){progressed=true;break;}
                if(ServerInstantRecipes.finalStep(job,pattern)
                        &&ServerInstantRecipes.match(cpu.level(),pattern).kind()==ServerInstantRecipes.Kind.EXTERNAL
                        &&job.dispatchInternalExternal(cpu.logic,pattern)){progressed=true;break;}
            }
            if(!progressed)break;
        }
        boolean done=job.tasks.isEmpty()&&job.waiting.isEmpty()&&state.paid.isEmpty()&&!state.serverWork.hasContents()&&state.recoveredServerWork.isEmpty();
        String reason=done?"":!job.waiting.isEmpty()&&state.paid.isEmpty()&&!state.serverWork.hasContents()&&state.recoveredServerWork.isEmpty()?"等待外部机器交回本订单的材料或产物":!state.paid.isEmpty()||state.serverWork.hasContents()||!state.recoveredServerWork.isEmpty()?"正在 CPU 内直接结算撤回材料":"等待本订单材料";
        if(!reason.equals(state.reason)){
            state.reason=reason;
            if(!reason.isEmpty())org.slf4j.LoggerFactory.getLogger(InternalCpuSettlement.class).info("Internal instant order {}: {}; remaining={}, tasks={}, waiting={}, heldOutput={}",owner,reason,job.remaining.display(),job.tasks.size(),job.waiting.entrySet().stream().map(e->e.getKey()+"="+e.getValue().display()).toList(),job.inventory.getOrDefault(job.output,ExactCount.ZERO).display());
        }
        if(!done&&now%20<3&&cpu.level() instanceof net.minecraft.server.level.ServerLevel level)
            for(var player:level.players())if(player.containerMenu instanceof appeng.menu.me.crafting.CraftingCPUMenu menu
                    && ((SelectedCraftingCpu)menu).ae2ts$getSelectedCraftingCpu()==cpu.cpu)
                player.displayClientMessage(net.minecraft.network.chat.Component.literal("瞬发执行中"),true);
        // Existing materials are not processing steps. Finish the next product row,
        // then move that row behind the remaining work without changing its identity.
        while(state.shown<state.order.size()&&state.storedOnly.contains(state.order.get(state.shown)))state.shown++;
        if(now>=state.nextTick&&state.shown<state.order.size()){
            var key=state.order.get(state.shown);
            if(job.pending(key).isZero()&&job.waiting.getOrDefault(key,ExactCount.ZERO).isZero()){
                state.shown++;state.nextTick=now+ImmediateExecution.PRODUCT_INTERVAL_TICKS;
                if(cpu.level() instanceof net.minecraft.server.level.ServerLevel level)
                    for(var player:level.players())if(player.containerMenu instanceof appeng.menu.me.crafting.CraftingCPUMenu menu
                            &&((SelectedCraftingCpu)menu).ae2ts$getSelectedCraftingCpu()==cpu.cpu)
                        player.playNotifySound(net.minecraft.sounds.SoundEvents.UI_TOAST_IN,net.minecraft.sounds.SoundSource.MASTER,.5f,1.0f);
            }
        }
        if(done&&state.shown>=state.order.size()){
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
            boolean completed=i<s.shown&&!s.storedOnly.contains(key);
            if(s.storedOnly.contains(key)){
                stored=s.rows.getOrDefault(key,stored);active=ExactCount.ZERO;pending=ExactCount.ZERO;
            }else if(!completed){
                // Execution can finish ahead of the three-tick presentation. Keep future
                // rows yellow until their turn, rather than relabeling them as stored.
                stored=ExactCount.ZERO;
                pending=pending.max(s.rows.getOrDefault(key,ExactCount.ONE));
            }
            entries.add(new ExactStatusEntry(i,key,stored,active,pending,true,completed));
        }
        entries.sort((a,b)->a.compareTo(b));
        return new appeng.menu.me.crafting.CraftingStatus(true,0,ExactCpuJob.display(job.remaining),ExactCpuJob.display(job.requested),entries,suspended);
    }
    public static void save(Object logic,CompoundTag tag,net.minecraft.core.HolderLookup.Provider registries){
        var s=STATES.get(logic);if(s==null)return;var data=new CompoundTag();data.putInt("shown",s.shown);
        var level=ExactCpuJob.level(logic);if(level!=null)data.putInt("displayDelay",(int)Math.clamp(s.nextTick-level.getGameTime(),0,ImmediateExecution.PRODUCT_INTERVAL_TICKS));
        var rows=new ListTag();for(var k:s.order){var row=k.toTagGeneric(registries);row.putString("amount",s.rows.getOrDefault(k,ExactCount.ONE).encode());row.putBoolean("storedOnly",s.storedOnly.contains(k));rows.add(row);}data.put("rows",rows);
        var paid=new ListTag();for(var w:s.paid){var t=new CompoundTag();t.putInt("tier",w.tier());w.save(t,registries);paid.add(t);}data.put("paid",paid);tag.put("Ae2tsInternalSettlement",data);
        var serverWork=new CompoundTag();s.serverWork.save(serverWork,registries);data.put("ServerRecipes",serverWork);
        var recovered=new ListTag();for(var work:s.recoveredServerWork){var row=new CompoundTag();work.save(row,registries);recovered.add(row);}data.put("RecoveredServerRecipes",recovered);
    }
    public static void load(Object logic,CompoundTag tag,net.minecraft.core.HolderLookup.Provider registries){
        STATES.remove(logic);if(!tag.contains("Ae2tsInternalSettlement"))return;
        var data=tag.getCompound("Ae2tsInternalSettlement");var s=new State();
        for(var raw:data.getList("rows",10)){var row=(CompoundTag)raw;var k=AEKey.fromTagGeneric(registries,row);if(k!=null){s.order.add(k);s.rows.put(k,ExactCount.decode(row.getString("amount")));if(row.getBoolean("storedOnly"))s.storedOnly.add(k);}}
        s.shown=Math.clamp(data.getInt("shown"),0,s.order.size());
        var level=ExactCpuJob.level(logic);if(level!=null)s.nextTick=level.getGameTime()+Math.clamp(data.getInt("displayDelay"),0,ImmediateExecution.PRODUCT_INTERVAL_TICKS);
        if(data.contains("ServerRecipes"))s.serverWork.load(data.getCompound("ServerRecipes"),registries);
        for(var raw:data.getList("RecoveredServerRecipes",10)){var work=new TierNetworkWork(5);work.load((CompoundTag)raw,registries);s.recoveredServerWork.add(work);}
        for(var raw:data.getList("paid",10)){var t=(CompoundTag)raw;int tier=t.getInt("tier");if(tier<1||tier>5)throw new IllegalArgumentException("Invalid internal machine tier");var w=new TierNetworkWork(tier);w.load(t,registries);s.paid.add(w);}
        STATES.put(logic,s);
    }
    static void finish(ImmediateCpu cpu){
        var s=STATES.remove(cpu.logic);if(s==null)return;
        // Cancellation returns unconsumed materials and paid in-flight results, never both forms.
        var refund=new KeyCounter();for(var work:s.paid)work.releaseInternal(refund);
        s.serverWork.releaseInternal(refund);
        for(var work:s.recoveredServerWork)work.releaseInternal(refund);
        for(var e:refund)cpu.inventory().insert(e.getKey(),e.getLongValue(),Actionable.MODULATE);
    }
    public static void cancel(Object logic){
        if(logic instanceof appeng.crafting.execution.CraftingCpuLogic nativeLogic)finish(new ImmediateCpu(nativeLogic));
    }
    private InternalCpuSettlement(){}
}
