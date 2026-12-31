package org.ae2ts.ae2ts.machine;

import java.util.*;
import appeng.api.config.*;
import appeng.api.stacks.*;
import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.security.IActionSource;
import appeng.api.storage.MEStorage;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.substance.TimeKey;

/** Only real paid orders occupy task records. Logical thread capacity never preallocates memory. */
public final class TierNetworkWork {
    private static final int IMMEDIATE_BATCHES_PER_TICK=256;
    private static final class Task {
        UUID owner;
        ProcessingTask control;
        Task() { this(ProcessingTask.start()); }
        Task(ProcessingTask control) { this.control = control; }
        ResourceLocation recipe;long remaining;int side,left,total;double energy;long timePaid;
        String equation="";
        final KeyCounter materials=new KeyCounter(),output=new KeyCounter(),activeMaterials=new KeyCounter();
    }
    private final int tier;
    private long immediateBudgetTick=Long.MIN_VALUE;
    private int immediateBatchesLeft;
    private int immediateCursor;
    private record TaskKey(ResourceLocation recipe,UUID owner){}
    private final LinkedHashMap<TaskKey,Task> tasks=new LinkedHashMap<>();
    private final KeyCounter returns=new KeyCounter();
    private static final Map<TierRecipeCatalog.Entry,String> EQUATIONS=Collections.synchronizedMap(new WeakHashMap<>());
    public TierNetworkWork(int tier){this.tier=tier;}
    public boolean hasContents(){return !tasks.isEmpty()||!returns.isEmpty();}
    public long taskLimit(){return MachineTier.tasks(tier);}
    public long capacity(){return MachineTier.capacity(tier);}
    public int taskCount(){return tasks.size();}
    public record TaskView(ResourceLocation recipe,long remaining,int left,int total,boolean awaitingOutput,ProcessingTask control){}
    /** Read-only page in durable acceptance order; never copies materials or changes processing. */
    public List<TaskView> taskViews(int offset,int limit){
        return tasks.values().stream().skip(Math.max(0,offset)).limit(Math.max(0,limit))
                .map(t->new TaskView(t.recipe,t.remaining,t.left,t.total,t.left==0&&!t.output.isEmpty(),t.control)).toList();
    }
    public boolean control(BlockEntity host, UUID id, ProcessingTask.Action action) {
        for (var task : tasks.values()) {
            if (!task.control.id().equals(id)) continue;
            var next = task.control.change(action);
            if (next == task.control) return false;
            task.control = next;
            if (next.refunding()) {
                // Output is precomputed at batch start. Only completed output is real.
                // Legacy paid batches without an input ledger can only return the saved product.
                if (task.left > 0 && !task.activeMaterials.isEmpty()) task.output.clear();
                task.remaining = 0;
                task.left = task.total = 0;
                task.energy = 0;
            }
            host.setChanged();
            return true;
        }
        return false;
    }

    // Keep separate counters: queued and active amounts of the same key can exceed a long together.
    private boolean refund(BlockEntity host, Task task) {
        var inlet = host instanceof org.ae2ts.ae2ts.factory.FactoryBlockEntity factory ? factory.provider(task.side)
                : host instanceof org.ae2ts.ae2ts.hollow.HollowBlockEntity cube ? cube.provider(task.side) : null;
        if (inlet == null || !inlet.getMainNode().isActive()) return false;
        var source = new appeng.me.helpers.MachineSource(inlet);
        var storage = inlet.getMainNode().getGrid().getStorageService().getInventory();
        // A cancelled order can hold billions of queued copies. Offer each key once,
        // with ME storage deciding how much fits, independent of the production batch size.
        flush(host, task.materials, storage, source, Long.MAX_VALUE);
        flush(host, task.activeMaterials, storage, source, Long.MAX_VALUE);
        flush(host, task.output, storage, source, Long.MAX_VALUE);
        if (task.timePaid > 0) {
            long moved = storage.insert(TimeKey.INSTANCE, task.timePaid, Actionable.MODULATE, source);
            if (moved > 0) {
                task.timePaid -= moved;
                host.setChanged();
            }
        }
        return task.materials.isEmpty() && task.activeMaterials.isEmpty() && task.output.isEmpty() && task.timePaid == 0;
    }

    public int side(){return tasks.isEmpty()?0:tasks.values().iterator().next().side;}
    public int ticksLeft(){return tasks.isEmpty()?0:tasks.values().iterator().next().left;}
    public int ticksTotal(){return tasks.isEmpty()?0:tasks.values().iterator().next().total;}
    // A display counter may saturate; authoritative per-task quantities remain exact.
    public KeyCounter pending() {
        var result = new KeyCounter();
        displayAdd(result, returns);
        for (var t : tasks.values()) {
            if (t.left == 0) displayAdd(result, t.output);
            if (t.control.refunding()) {
                displayAdd(result, t.materials);
                displayAdd(result, t.activeMaterials);
                if (t.timePaid > 0) result.add(TimeKey.INSTANCE, Math.min(t.timePaid, Long.MAX_VALUE-result.get(TimeKey.INSTANCE)));
            }
        }
        return result;
    }
    private static void displayAdd(KeyCounter target,KeyCounter source){for(var e:source)target.add(e.getKey(),Math.min(e.getLongValue(),Long.MAX_VALUE-target.get(e.getKey())));}
    public void clear(){tasks.clear();returns.clear();}
    public TierNetworkWork recall(BlockEntity host,UUID owner) {
        var result=new TierNetworkWork(tier);
        for(var entry:new ArrayList<>(tasks.entrySet()))if(owner.equals(entry.getValue().owner)
                &&entry.getValue().control.phase()==ProcessingTask.Phase.RUNNING
                &&(entry.getValue().left==0||entry.getValue().energy==0||!entry.getValue().activeMaterials.isEmpty())) {
            result.tasks.put(entry.getKey(),entry.getValue());tasks.remove(entry.getKey());
        }
        if(result.hasContents())host.setChanged();return result;
    }
    public void settleInternal(BlockEntity host,appeng.api.networking.IGrid grid,IActionSource source,
            java.util.function.ToLongFunction<GenericStack> deliver) {
        settleInternal(host,grid,source,deliver,TierRecipeCatalog.byId(host.getLevel()));
    }
    public void settleInternal(BlockEntity host,appeng.api.networking.IGrid grid,IActionSource source,
            java.util.function.ToLongFunction<GenericStack> deliver,Map<ResourceLocation,TierRecipeCatalog.Entry> catalog) {
        var network=grid.getStorageService().getInventory();
        MEStorage storage=new MEStorage(){
            public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("CPU internal settlement");}
            public void getAvailableStacks(KeyCounter out){}
            public long insert(AEKey key,long amount,Actionable mode,IActionSource ignored){return mode==Actionable.SIMULATE?0:deliver.applyAsLong(new GenericStack(key,amount));}
            public long extract(AEKey key,long amount,Actionable mode,IActionSource ignored){return network.extract(key,amount,mode,source);}
        };
        int budget=256;long deadline=System.nanoTime()+1_000_000L;
        for(var entry:new ArrayList<>(tasks.entrySet())) {
            var task=entry.getValue();
            while(budget-->0&&System.nanoTime()<deadline&&advance(host,grid,source,storage,catalog,task,true)) {
                if(task.left==0&&task.remaining==0&&task.output.isEmpty()&&task.materials.isEmpty()){tasks.remove(entry.getKey());break;}
            }
            if(task.left==0&&task.remaining==0&&task.output.isEmpty()&&task.materials.isEmpty())tasks.remove(entry.getKey());
            if(budget<=0||System.nanoTime()>=deadline)break;
        }
        // Only failed time extraction refunds enter returns; return them to the original network.
        flush(host,returns,network,source);
    }
    public int tier(){return tier;}
    /** Finish only materials already in this ledger; used when switching old saves to direct mode. */
    public void settleDirect(BlockEntity host,appeng.api.networking.IGrid grid,IActionSource source,java.util.function.ToLongFunction<GenericStack> deliver,
            Map<ResourceLocation,TierRecipeCatalog.Entry> catalog){
        long deadline=System.nanoTime()+1_000_000L;int budget=256;
        for(var entry:new ArrayList<>(tasks.entrySet())){
            var task=entry.getValue();if(task.control.phase()!=ProcessingTask.Phase.RUNNING)continue;
            var recipe=catalog.get(task.recipe);
            if(task.remaining>0&&recipe!=null){
                long count=recipe.available(task.materials,task.remaining);
                if(count>0){
                    try{
                        var products=recipe.products(count);var needed=recipe.allocate(task.materials,count);
                        for(var e:products)Math.addExact(task.output.get(e.getKey()),e.getLongValue());
                        for(var e:needed)task.materials.remove(e.getKey(),e.getLongValue());
                        task.materials.removeZeros();task.remaining-=count;task.output.addAll(products);
                    }catch(ArithmeticException overflow){/* Preserve custody for cancellation. */}
                }
            }
            task.left=0;task.energy=0;task.timePaid=0;task.activeMaterials.clear();
            var copy=new KeyCounter();copy.addAll(task.output);
            for(var e:copy){long accepted=deliver.applyAsLong(new GenericStack(e.getKey(),e.getLongValue()));if(accepted>0)task.output.remove(e.getKey(),accepted);}
            task.output.removeZeros();
            if(task.remaining==0&&task.materials.isEmpty()&&task.output.isEmpty())tasks.remove(entry.getKey());
            host.setChanged();if(--budget<=0||System.nanoTime()>=deadline)break;
        }
        flush(host,returns,grid.getStorageService().getInventory(),source);
    }
    public void releaseInternal(KeyCounter refund){
        for(var t:tasks.values()){
            refund.addAll(t.materials);
            if(t.left>0&&t.energy>0){refund.addAll(t.activeMaterials);if(t.timePaid>0)refund.add(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE,t.timePaid);}
            else refund.addAll(t.output);
        }
        refund.addAll(returns);clear();
    }
    private static boolean same(KeyCounter a,KeyCounter b){return a.keySet().equals(b.keySet())&&a.keySet().stream().allMatch(k->a.get(k)==b.get(k));}
    private static KeyCounter counter(List<GenericStack> stacks){var c=new KeyCounter();for(var s:stacks)c.add(s.what(),s.amount());return c;}
    private static long patternCopies(IPatternDetails pattern,TierRecipeCatalog.Entry recipe,KeyCounter outputs){
        var unit=counter(recipe.outputs());
        if(!unit.keySet().equals(outputs.keySet()))return 0;
        long copies=0;
        for(var e:unit){
            long amount=outputs.get(e.getKey()),base=e.getLongValue();
            if(base<=0||amount<=0||amount%base!=0)return 0;
            long n=amount/base;if(copies!=0&&copies!=n)return 0;copies=n;
        }
        if(copies==0)return 0;
        var declared=new KeyCounter();
        try{
            for(var input:pattern.getInputs()){
                var options=input.getPossibleInputs();if(options.length==0)return 0;
                var primary=options[0];long n=Math.multiplyExact(primary.amount(),input.getMultiplier());
                if(n<=0)return 0;Math.addExact(declared.get(primary.what()),n);declared.add(primary.what(),n);
            }
        }catch(ArithmeticException overflow){return 0;}
        var allocation=recipe.allocate(declared,copies);
        return allocation!=null&&same(declared,allocation)?copies:0;
    }
    public boolean accept(BlockEntity host,int side,IPatternDetails pattern,KeyCounter[] inputs){
        return accept(host,side,pattern,inputs,TierRecipeCatalog.forTier(host.getLevel(),tier));
    }
    public static boolean matches(IPatternDetails pattern,TierRecipeCatalog.Entry recipe){
        try{return patternCopies(pattern,recipe,counter(pattern.getOutputs()))>0;}
        catch(RuntimeException unsupported){return false;}
    }
    // A delivery must be consumed in full. Its total fixes the only possible
    // number of crafts, including recipes with overlapping alternative inputs.
    private static long deliveredCopies(TierRecipeCatalog.Entry recipe,KeyCounter actual){
        try{
            long total=0,unit=0;
            for(var e:actual)total=Math.addExact(total,e.getLongValue());
            for(var input:recipe.inputs())unit=Math.addExact(unit,input.count());
            return unit>0&&total%unit==0?total/unit:0;
        }catch(ArithmeticException overflow){
            return recipe.available(actual,Long.MAX_VALUE);
        }
    }
    public boolean accept(BlockEntity host,int side,IPatternDetails pattern,KeyCounter[] inputs,List<TierRecipeCatalog.Entry> recipes){
        var actual=new KeyCounter();for(var c:inputs)for(var e:c){if(e.getLongValue()<=0||e.getLongValue()>Long.MAX_VALUE-actual.get(e.getKey()))return false;actual.add(e.getKey(),e.getLongValue());}
        var outputs=counter(pattern.getOutputs());
        // Preserve exact native recipe identity before considering scaled equivalents.
        for(int pass=0;pass<2;pass++)for(var recipe:recipes){
            if(same(outputs,counter(recipe.outputs()))!=(pass==0))continue;
            long ratio=patternCopies(pattern,recipe,outputs);if(ratio==0)continue;
            long n=deliveredCopies(recipe,actual);if(n<=0||n%ratio!=0)continue;
            var allocation=recipe.allocate(actual,n);if(allocation==null||!same(actual,allocation))continue;
            var owner=org.ae2ts.ae2ts.crafting.ImmediateOrderContext.owner();
            var taskKey=new TaskKey(recipe.id(),owner);
            Task old=tasks.get(taskKey);if(old==null&&(long)tasks.size()>=taskLimit())return false;
            if(old!=null&&(old.control.phase()!=ProcessingTask.Phase.RUNNING||n>Long.MAX_VALUE-old.remaining))return false;
            if(old!=null&&actual.keySet().stream().anyMatch(k->actual.get(k)>Long.MAX_VALUE-old.materials.get(k)))return false;
            try{recipe.products(Math.min(n,recipe.maxCopies(tier)));Math.multiplyExact(recipe.time(),Math.min(n,recipe.maxCopies(tier)));}catch(ArithmeticException overflow){return false;}
            String equation=equation(recipe,host.getLevel().registryAccess());
            if(old!=null&&!old.equation.isEmpty()&&!old.equation.equals(equation))return false;
            var t=old==null?new Task():old;t.recipe=recipe.id();t.equation=equation;t.owner=owner;if(old==null)t.side=side;t.remaining+=n;t.materials.addAll(actual);tasks.putIfAbsent(taskKey,t);
            for(var input:inputs)input.clear();host.setChanged();return true;
        }return false;
    }
    private void flush(BlockEntity host, KeyCounter buffer, MEStorage storage, IActionSource source) {
        flush(host, buffer, storage, source, capacity());
    }

    private static void flush(BlockEntity host, KeyCounter buffer, MEStorage storage, IActionSource source, long limit) {
        if (buffer.isEmpty()) return;
        var copy = new KeyCounter();
        copy.addAll(buffer);
        for (var entry : copy) {
            long offered = Math.min(limit, entry.getLongValue());
            long moved = storage.insert(entry.getKey(), offered, Actionable.MODULATE, source);
            if (moved > 0) {
                buffer.remove(entry.getKey(), moved);
                host.setChanged();
            }
        }
        buffer.removeZeros();
    }
    public void tick(BlockEntity host,appeng.api.networking.IGrid grid,IActionSource source){
        var storage=grid.getStorageService().getInventory();flush(host,returns,storage,source);
        var catalog=TierRecipeCatalog.byId(host.getLevel());
        // Scan the CPU pool once per machine update, shared by all sparse recipe tasks.
        var immediateOwners=tasks.values().stream().anyMatch(t->t.owner!=null)
                ?org.ae2ts.ae2ts.crafting.ImmediateOrderContext.requestedOwners(grid):Set.<UUID>of();
        resetImmediateBudget(host);
        tickImmediateOwners(host,grid,source,immediateOwners,catalog);
        for(var iterator=tasks.values().iterator();iterator.hasNext();){var t=iterator.next();
            if(t.control.refunding()){
                if(refund(host,t)){iterator.remove();host.setChanged();}
                continue;
            }
            if(t.control.paused())continue;
            boolean immediate=t.owner!=null&&immediateOwners.contains(t.owner);
            if(immediate)continue;
            advance(host,grid,source,storage,catalog,t,false);
            if(t.left==0&&t.remaining==0&&t.output.isEmpty()&&t.materials.isEmpty()){iterator.remove();host.setChanged();}
        }
    }
    public void tickImmediate(BlockEntity host,appeng.api.networking.IGrid grid,IActionSource source,UUID owner){
        if(owner==null||grid==null||host.getLevel()==null||host.getLevel().isClientSide)return;
        resetImmediateBudget(host);if(immediateBatchesLeft<=0)return;
        tickImmediateOwners(host,grid,source,Set.of(owner),TierRecipeCatalog.byId(host.getLevel()));
    }
    private void tickImmediateOwners(BlockEntity host,appeng.api.networking.IGrid grid,IActionSource source,
            Set<UUID> owners,Map<ResourceLocation,TierRecipeCatalog.Entry> catalog){
        if(immediateBatchesLeft<=0||owners.isEmpty())return;
        var storage=grid.getStorageService().getInventory();
        var owned=new ArrayList<Map.Entry<TaskKey,Task>>();
        for(var entry:tasks.entrySet())if(entry.getValue().owner!=null&&owners.contains(entry.getValue().owner)&&entry.getValue().control.phase()==ProcessingTask.Phase.RUNNING)owned.add(Map.entry(entry.getKey(),entry.getValue()));
        if(owned.isEmpty())return;
        int cursor=Math.floorMod(immediateCursor,owned.size()),stalled=0;
        while(immediateBatchesLeft>0&&!owned.isEmpty()&&stalled<owned.size()){
            var row=owned.get(cursor);var task=row.getValue();
            if(advance(host,grid,source,storage,catalog,task,true)){
                immediateBatchesLeft--;stalled=0;
                if(task.left==0&&task.remaining==0&&task.output.isEmpty()&&task.materials.isEmpty()){
                    tasks.remove(row.getKey(),task);owned.remove(cursor);host.setChanged();
                    if(owned.isEmpty())break;
                    cursor=Math.floorMod(cursor,owned.size());
                }else cursor=(cursor+1)%owned.size();
            }else {stalled++;cursor=(cursor+1)%owned.size();}
        }
        immediateCursor=owned.isEmpty()?0:cursor;
    }
    private void resetImmediateBudget(BlockEntity host){
        long now=host.getLevel().getGameTime();
        if(immediateBudgetTick!=now){immediateBudgetTick=now;immediateBatchesLeft=IMMEDIATE_BATCHES_PER_TICK;}
    }
    private boolean advance(BlockEntity host,appeng.api.networking.IGrid grid,IActionSource source,MEStorage storage,
            Map<ResourceLocation,TierRecipeCatalog.Entry> catalog,Task t,boolean immediate){
        if(t.control.phase()!=ProcessingTask.Phase.RUNNING)return false;
        if(t.left==0){
            flush(host,t.output,storage,source);
            if(!t.output.isEmpty())return false;
        }
        var r=catalog.get(t.recipe);if(r!=null&&(r.tier()>tier||!t.equation.isEmpty()&&!t.equation.equals(equation(r,host.getLevel().registryAccess()))))r=null;
        if(t.left==0&&t.remaining>0){
            if(r==null)return false;
            long count=Math.min(t.remaining,r.maxCopies(tier));
            // Expose completed batches instead of reserving millions of copies behind one
            // enormous energy debt. Never spend more than the selected real recipe requires.
            if(r.perCopyEnergy()){
                count=Math.min(count,1024);
                if(r.energyAE()>0){
                    double available=grid.getEnergyService().extractAEPower(r.energyAE()*count,Actionable.SIMULATE,PowerMultiplier.CONFIG);
                    count=Math.min(count,Math.max(1,(long)Math.floor(available/r.energyAE())));
                }
                for(var extra:r.fees())count=Math.min(count,storage.extract(extra.what(),Long.MAX_VALUE,Actionable.SIMULATE,source)/extra.amount());
                if(count==0)return false;
            }
            // Start the affordable part of a queued order, retaining the rest for later.
            if(r.time()>0){
                count=Math.min(count,Long.MAX_VALUE/r.time());
                long wanted=count*r.time();
                long available=storage.extract(TimeKey.INSTANCE,wanted,Actionable.SIMULATE,source);
                count=Math.min(count,available/r.time());
                if(count<=0)return false;
            }
            var needed=r.allocate(t.materials,count);if(needed==null)return false;
            long fee;KeyCounter result;
            try{fee=Math.multiplyExact(r.time(),count);result=r.products(count);}catch(ArithmeticException overflow){return false;}
            double energy=r.energyAE()*(r.perCopyEnergy()?count:1);
            if(!Double.isFinite(energy)||energy<0)return false;
            var paidFees=new KeyCounter();
            for(var extra:r.fees()){
                long amount;try{amount=Math.multiplyExact(extra.amount(),count);}catch(ArithmeticException overflow){return false;}
                long paid=storage.extract(extra.what(),amount,Actionable.MODULATE,source);
                if(paid>0)paidFees.add(extra.what(),paid);
                if(paid!=amount){returns.addAll(paidFees);host.setChanged();return false;}
            }
            if(fee>0){
                if(storage.extract(TimeKey.INSTANCE,fee,Actionable.SIMULATE,source)!=fee){returns.addAll(paidFees);return false;}
                long paid=storage.extract(TimeKey.INSTANCE,fee,Actionable.MODULATE,source);
                if(paid!=fee){returns.addAll(paidFees);if(paid>0){returns.add(TimeKey.INSTANCE,paid);host.setChanged();}return false;}
            }
            for(var e:needed)t.materials.remove(e.getKey(),e.getLongValue());
            t.materials.removeZeros();t.remaining-=count;t.total=t.left=r.duration(tier);
            t.energy=energy;t.timePaid=fee;t.activeMaterials.clear();t.activeMaterials.addAll(needed);t.activeMaterials.addAll(paidFees);t.output.addAll(result);host.setChanged();
        }
        if(t.left<=0)return false;
        if(t.energy>0){
            double paid=PowerUnit.FE.convertTo(PowerUnit.AE,MachineNetworkEnergy.extractFE(grid,source,PowerUnit.AE.convertTo(PowerUnit.FE,t.energy)));
            t.energy=Math.max(0,t.energy-paid);if(paid>0)host.setChanged();
            if(t.energy>0.000001)return false;
        }
        if(immediate)t.left=1;
        t.left--;host.setChanged();
        if(t.left==0){t.timePaid=0;t.activeMaterials.clear();flush(host,t.output,storage,source);}
        return true;
    }
    private static String equation(TierRecipeCatalog.Entry r,HolderLookup.Provider registries){
        return EQUATIONS.computeIfAbsent(r,key->{
            var parts=new ArrayList<String>();
            for(var in:r.inputs())parts.add(in.count()+":"+in.keys().stream().map(k->k.toTagGeneric(registries).toString()).sorted().toList());
            var products=r.outputs().stream().map(s->s.amount()+":"+s.what().toTagGeneric(registries)).sorted().toList();
            return parts+"->"+products+"/"+r.energyAE()+"/"+r.time()+"/"+r.perCopyEnergy()+(r.fees().isEmpty()?"":"/"+r.fees().stream().map(s->s.amount()+":"+s.what().toTagGeneric(registries)).sorted().toList());
        });
    }
    private static ListTag write(KeyCounter values,HolderLookup.Provider registry){var list=new ListTag();for(var e:values)list.add(GenericStack.writeTag(registry,new GenericStack(e.getKey(),e.getLongValue())));return list;}
    private static void read(KeyCounter values,ListTag list,HolderLookup.Provider registry){values.clear();for(var raw:list){var s=GenericStack.readTag(registry,(CompoundTag)raw);if(s!=null&&s.amount()>0)values.add(s.what(),s.amount());}}
    public void save(CompoundTag tag,HolderLookup.Provider registry){var data=new CompoundTag();data.putInt("Version",1);data.put("Returns",write(returns,registry));var list=new ListTag();
        for(var t:tasks.values()){var row=new CompoundTag();t.control.save(row);row.putString("Recipe",t.recipe.toString());row.putString("Equation",t.equation);if(t.owner!=null)row.putUUID("Owner",t.owner);row.putLong("Count",t.remaining);row.putInt("Side",t.side);row.putInt("Left",t.left);row.putInt("Total",t.total);row.putDouble("Energy",t.energy);row.putLong("TimePaid",t.timePaid);row.put("ActiveMaterials",write(t.activeMaterials,registry));row.put("Materials",write(t.materials,registry));row.put("Output",write(t.output,registry));list.add(row);}data.put("Tasks",list);tag.put("TierNetworkWork",data);}
    public void load(CompoundTag tag,HolderLookup.Provider registry){clear();var data=tag.getCompound("TierNetworkWork");if(data.getInt("Version")!=1)return;
        read(returns,data.getList("Returns",10),registry);for(var raw:data.getList("Tasks",10)){var row=(CompoundTag)raw;var id=ResourceLocation.tryParse(row.getString("Recipe"));var owner=row.hasUUID("Owner")?row.getUUID("Owner"):null;var key=new TaskKey(id,owner);if(id==null||tasks.containsKey(key)||(long)tasks.size()>=taskLimit())continue;
            var t=new Task(ProcessingTask.load(row));t.recipe=id;t.equation=row.getString("Equation");t.owner=owner;t.remaining=Math.max(0,row.getLong("Count"));t.side=row.getInt("Side")==-1?-1:1;t.left=Math.max(0,row.getInt("Left"));t.total=Math.max(t.left,row.getInt("Total"));double e=row.getDouble("Energy");t.energy=Double.isFinite(e)?Math.max(0,e):0;t.timePaid=Math.max(0,row.getLong("TimePaid"));read(t.activeMaterials,row.getList("ActiveMaterials",10),registry);read(t.materials,row.getList("Materials",10),registry);read(t.output,row.getList("Output",10),registry);tasks.put(key,t);}
    }
    public void migrate(CompoundTag tag,String prefix,HolderLookup.Provider registry,net.minecraft.world.level.Level level){
        if(tag.contains("TierNetworkWork")){load(tag,registry);return;}clear();if(tag.getInt(prefix+"OrderVersion")!=1)return;
        var supplied=new KeyCounter();read(supplied,tag.getList(prefix+"Supplied",10),registry);read(returns,tag.getList(prefix+"Returns",10),registry);
        for(var raw:tag.getList(prefix+"Orders",10)){var row=(CompoundTag)raw;var id=ResourceLocation.tryParse(row.getString("Recipe"));if(id==null)continue;var t=tasks.computeIfAbsent(new TaskKey(id,null),k->new Task());t.recipe=id;t.remaining=Math.addExact(t.remaining,Math.max(0,row.getLong("Count")));t.side=row.getInt("Side")==-1?-1:1;}
        // Old aggregate stock is assigned to its actual recipe, preserving forms.
        if(level!=null)for(var t:tasks.values())for(var r:TierRecipeCatalog.forTier(level,tier))if(r.id().equals(t.recipe)){var allocation=r.allocate(supplied,t.remaining);if(allocation!=null){t.materials.addAll(allocation);for(var e:allocation)supplied.remove(e.getKey(),e.getLongValue());}}
        if(!supplied.isEmpty())returns.addAll(supplied);
        var product=new KeyCounter();read(product,tag.getList(prefix+"Products",10),registry);
        if(!product.isEmpty()){
            ResourceLocation id=ResourceLocation.parse("ae2ts:legacy_paid_"+prefix.toLowerCase(Locale.ROOT));
            int originalTotal=0;
            if(level!=null)for(var r:TierRecipeCatalog.forTier(level,tier))if(same(counter(r.outputs()),product)){id=r.id();originalTotal=r.ticks();break;}
            var t=tasks.computeIfAbsent(new TaskKey(id,null),k->new Task());t.recipe=id;t.side=tag.getInt("WorkSide")==-1?-1:1;t.output.addAll(product);t.left=Math.max(0,tag.getInt(prefix+"Ticks"));t.total=Math.max(t.left,tag.contains(prefix+"TotalTicks")?tag.getInt(prefix+"TotalTicks"):originalTotal);t.energy=Math.max(0,tag.getDouble(prefix+"Energy"));
        }
    }
}
