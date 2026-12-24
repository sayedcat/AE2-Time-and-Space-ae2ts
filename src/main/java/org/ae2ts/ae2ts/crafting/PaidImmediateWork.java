package org.ae2ts.ae2ts.crafting;

import java.util.*;
import appeng.api.networking.IGrid;
import appeng.api.networking.IManagedGridNode;
import appeng.api.networking.crafting.ICraftingProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.vector.work.OptionalWorkAdapters;

public final class PaidImmediateWork {
    private static final String TAG="Ae2tsPaidImmediateOwner";
    private static final Map<BlockEntity,UUID> OWNERS=new WeakHashMap<>();
    private static final Map<BlockEntity,Object> EXPECTED=new WeakHashMap<>();
    private static final Map<Object,Map<Long,Integer>> BUDGETS=new WeakHashMap<>();
    private static final ThreadLocal<BlockEntity> CURRENT=new ThreadLocal<>();
    private static final Set<String> PREFIXES=Set.of("com.appliedmoremachines.","io.github.lounode.ae2cs.common.block.entity.",
            "cn.dancingsnow.neoecoae.blocks.entity.","com.glodblock.github.extendedae.common.tileentities.matrix.",
            "com.extendedae_plus.content.matrix.supermatrix.","com.atir.molecularmanipulator.blockentity.",
            "com.moakiee.ae2lt.blockentity.","com.lumina.ae2_gvt.blockentities.","com.sorrowmist.useless.content.blockentities.");
    private static final Set<String> TYPES=Set.of("CircuitEtcherBlockEntity","CrystalPulverizerBlockEntity","CrystalGrowthChamberBlockEntity",
            "QuartzGrindstoneBlockEntity","EntropyVariationReactionChamberBlockEntity","LightningSimulationChamberBlockEntity",
            "LightningAssemblyChamberBlockEntity","ECOIntegratedWorkingStationBlockEntity","ECOLargeIntegratedWorkingStationBlockEntity",
            "AdvancedAlloyFurnaceBlockEntity","MultiblockAlloyFurnaceCoreBlockEntity","OmniversalAlloyFurnaceBlockEntity","MatterFabricationBlockEntity",
            "MolecularCenterBlockEntity","FoldingAssemblerBlockEntity","AssemblerMatrixMolecularCoreBlockEntity",
            "SuperAssemblerMatrixBlockEntity","TileAssemblerMatrixCrafter","GravityFactoryBlockEntity","MatrixControllerBlockEntity",
            "ECOCraftingWorkerBlockEntity");
    private static final Set<String> MM_TYPES=Set.of("SieveBlockEntity","HammerBlockEntity","TimeCrystalGrowerBlockEntity",
            "DissolutionChamberBlockEntity","AEBrewingBlockEntity","AEEnergizingBlockEntity","InfusionPedestaBlockEntity",
            "CraftingCoreBlockEntity","EmpowererBlockEntity","ReconstructorBlockEntity","BeeNestBlockEntity","BeeGeneBankBlockEntity",
            "WorldInteractionBlockEntity","ParallelInscriberBlockEntity",
            "AdaptiveCompactFactoryBlockEntity","LatexExtractionProcessorBlockEntity");
    private PaidImmediateWork(){}
    public static boolean pumping(BlockEntity block){return CURRENT.get()==block;}
    public static boolean pumping(){return CURRENT.get()!=null;}
    public static boolean supported(BlockEntity block){
        if(block==null)return false;
        for(Class<?> c=block.getClass();c!=null;c=c.getSuperclass()){
            if(c.getName().startsWith("com.appliedmoremachines.")&&MM_TYPES.contains(c.getSimpleName()))return true;
            if(TYPES.contains(c.getSimpleName())&&PREFIXES.stream().anyMatch(c.getName()::startsWith))return true;
        }
        return false;
    }
    private static Object field(Object o,String name){return OptionalWorkAdapters.field(o,name);}
    private static final ClassValue<Map<String,List<java.lang.reflect.Method>>> METHODS=new ClassValue<>(){
        protected Map<String,List<java.lang.reflect.Method>> computeValue(Class<?> type){
            var result=new HashMap<String,List<java.lang.reflect.Method>>();
            try {
                for(var c=type;c!=null;c=c.getSuperclass())for(var m:c.getDeclaredMethods())try {
                    if(m.trySetAccessible())result.computeIfAbsent(m.getName(),k->new ArrayList<>()).add(m);
                } catch (RuntimeException inaccessible) { /* Optional introspection stays closed. */ }
                for(var m:type.getMethods())result.computeIfAbsent(m.getName(),k->new ArrayList<>()).add(m);
            } catch (LinkageError unavailableApi) { return Map.of(); }
            return result;
        }
    };
    private static Object call(Object o,String name,Object... args){
        if(o==null)return null;
        for(var m:METHODS.get(o.getClass()).getOrDefault(name,List.of())){
            var types=m.getParameterTypes();if(types.length!=args.length)continue;boolean match=true;
            for(int i=0;i<types.length;i++)if(args[i]!=null&&!types[i].isInstance(args[i])){match=false;break;}
            if(!match)continue;
            try{return m.invoke(o,args);}catch(IllegalAccessException e){return null;}
            catch(java.lang.reflect.InvocationTargetException e){throw new IllegalStateException("Native machine call failed: "+name,e.getCause());}
        }
        return null;
    }
    private static BlockEntity block(Object o){
        if(o instanceof BlockEntity b)return b;
        var b=call(o,"getBlockEntity");return b instanceof BlockEntity be?be:null;
    }
    private static BlockEntity providerBlock(Object provider,int depth){
        if(provider==null||depth>3)return null;
        var direct=block(provider);if(direct!=null)return direct;
        for(var key:List.of("host","owner","machine","assembly","controller","this$0","base")){
            var b=providerBlock(field(provider,key),depth+1);if(b!=null)return b;
        }
        if(java.lang.reflect.Proxy.isProxyClass(provider.getClass())){
            var handler=java.lang.reflect.Proxy.getInvocationHandler(provider);
            for(var f:handler.getClass().getDeclaredFields())try{
                if(f.trySetAccessible()){var b=providerBlock(f.get(handler),depth+1);if(b!=null)return b;}
            }catch(IllegalAccessException ignored){}
        }
        return null;
    }
    private static BlockEntity controller(BlockEntity b){
        var superCluster=call(b,"eap$getSuperMatrixCluster");var superCore=field(superCluster,"core");
        if(superCore instanceof BlockEntity be)return be;
        var c=call(b,"getController");if(c instanceof BlockEntity be)return be;
        c=call(b,"linkedController");if(c instanceof BlockEntity be)return be;
        var cluster=call(b,"getCluster");c=call(cluster,"getController");return c instanceof BlockEntity be?be:b;
    }
    public record Before(BlockEntity block,boolean idle,Object state){}
    public static List<Before> before(ICraftingProvider provider){
        var blocks=Collections.newSetFromMap(new IdentityHashMap<BlockEntity,Boolean>());
        for(var route:ImmediateRoutes.targets(provider)){var b=controller(route.block());if(supported(b))blocks.add(b);}
        var direct=providerBlock(provider,0);
        if(direct!=null){
            boolean matrixPatterns=false;
            for(Class<?> type=direct.getClass();type!=null;type=type.getSuperclass())
                if(type.getName().equals("com.glodblock.github.extendedae.common.tileentities.matrix.TileAssemblerMatrixPattern"))matrixPatterns=true;
            if(matrixPatterns){
                var cluster=call(direct,"getCluster");var iterator=call(cluster,"getBlockEntities");
                if(iterator instanceof Iterator<?> all)while(all.hasNext()){var entry=all.next();if(entry instanceof BlockEntity be&&supported(be))blocks.add(be);}
            }
            direct=controller(direct);if(supported(direct))blocks.add(direct);
        }
        var result=new ArrayList<Before>();for(var b:blocks)if(supported(b)&&b.getLevel()!=null&&!b.isRemoved())
            result.add(new Before(b,idle(b),snapshot(b)));
        return result;
    }
    public static void accepted(UUID owner,List<Before> before){
        if(owner==null)return;
        for(var row:before){var b=row.block();if(b.isRemoved())continue;
            if(!row.state().equals(snapshot(b))){
                var previous=OWNERS.get(b);
                if(b.getClass().getSimpleName().equals("ECOCraftingWorkerBlockEntity"))continue; // Authoritative per-thread UUID below.
                if(row.idle()||owner.equals(previous)&&row.state().equals(EXPECTED.get(b))){OWNERS.put(b,owner);EXPECTED.put(b,snapshot(b));b.setChanged();}
                else release(b);
            }
        }
    }
    public static boolean nativeOnly(BlockEntity b){return supported(b);}
    public static void forget(List<Before> rows){for(var row:rows)release(row.block());}
    private static void release(BlockEntity b){if(OWNERS.remove(b)!=null)b.setChanged();EXPECTED.remove(b);}
    public static void begin(BlockEntity b){
        if(pumping()||!OWNERS.containsKey(b))return;
        var expected=EXPECTED.get(b);
        if(expected!=null&&!expected.equals(snapshot(b)))release(b);
    }
    public static void end(BlockEntity b){
        if(pumping()||!OWNERS.containsKey(b))return;
        if(!hasWork(b)||!safe(b))release(b);else EXPECTED.put(b,snapshot(b));
    }
    private record Identity(Object value){
        @Override public boolean equals(Object other){return other instanceof Identity identity&&identity.value==value;}
        @Override public int hashCode(){return System.identityHashCode(value);}
    }
    private record ItemState(Object item,int count,Identity components){}
    private record ThreadState(Identity plan,ItemState pattern,double progress,boolean awake,List<ItemState> inventory){}
    private record MatrixCrafterState(List<ThreadState> threads,long buffered,List<String> outputs){}
    private static ItemState itemState(Object value){
        if(!(value instanceof net.minecraft.world.item.ItemStack stack))return new ItemState(null,0,new Identity(null));
        return stack.isEmpty()?new ItemState(null,0,new Identity(null)):
                new ItemState(stack.getItem(),stack.getCount(),new Identity(stack.getComponents()));
    }
    /** EAE matrix threads serialize their full processing pattern ItemStack to NBT. Avoid doing that on each CPU dispatch or tick. */
    private static MatrixCrafterState matrixCrafterSnapshot(BlockEntity b){
        var states=new ArrayList<ThreadState>();var threads=field(b,"threads");
        if(threads instanceof Object[] all)for(var thread:all){
            var inventory=call(thread,"getInternalInventory");var items=new ArrayList<ItemState>();
            if(inventory instanceof appeng.api.inventories.InternalInventory inv)for(var stack:inv)items.add(itemState(stack));
            Object plan=field(thread,"myPlan"),pattern=field(thread,"myPattern");
            Object progress=field(thread,"progress"),awake=call(thread,"isAwake");
            states.add(new ThreadState(new Identity(plan),itemState(pattern),progress instanceof Number n?n.doubleValue():0,
                    Boolean.TRUE.equals(awake),List.copyOf(items)));
        }
        Object outputBuffer=field(b,"outputBuffer");Object rawBuffer=field(outputBuffer,"buffer");var outputs=new ArrayList<String>();
        if(rawBuffer instanceof Map<?,?> map)for(var entry:map.entrySet())outputs.add(String.valueOf(entry.getKey())+"="+entry.getValue());
        outputs.sort(String::compareTo);
        return new MatrixCrafterState(List.copyOf(states),OptionalWorkAdapters.number(outputBuffer,"size",0),List.copyOf(outputs));
    }
    private static Object snapshot(BlockEntity b){
        if(b.getClass().getSimpleName().equals("TileAssemblerMatrixCrafter")
                &&b.getClass().getName().startsWith("com.glodblock.github.extendedae.common.tileentities.matrix."))
            return matrixCrafterSnapshot(b);
        var tag=b.saveWithoutMetadata(b.getLevel().registryAccess());tag.remove(TAG);
        // Network identity and externally supplied power may change without changing recipe custody.
        for(var key:List.of("proxy","MainNode","node","mainNode","stored_energy","StoredAE","internalCurrentPower","energy","Energy","processingFeBuffer"))tag.remove(key);
        var processor=call(b,"processor");var saved=call(processor,"save");
        if(saved instanceof net.minecraft.nbt.Tag extra)tag.put("Ae2tsNativeWork",extra);
        var cluster=field(b,"superCluster");
        if(cluster!=null){var work=new CompoundTag();work.putString("state",runtimeState(cluster,0).toString());tag.put("Ae2tsNativeMatrix",work);}
        if(b.getClass().getSimpleName().equals("MatrixControllerBlockEntity")){
            var work=new CompoundTag();MachineReflection.call(field(b,"cluster"),"writeEngineTo",work,b.getLevel().registryAccess());
            // Heat/dispatch counters do not change recipe custody; the actual pending outputs do.
            tag.put("Ae2tsNativeMatrix",work.getCompound("pending").copy());
        }
        return tag;
    }
    private static boolean empty(Object value){
        if(value==null)return true;
        if(value instanceof Collection<?> c)return c.isEmpty()||c.stream().allMatch(PaidImmediateWork::empty);if(value instanceof Map<?,?> m)return m.isEmpty();
        if(value instanceof net.minecraft.world.item.ItemStack s)return s.isEmpty();
        if(value instanceof appeng.helpers.externalstorage.GenericStackInv inv)return inv.isEmpty();
        if(value instanceof net.neoforged.neoforge.fluids.FluidStack s)return s.isEmpty();
        if(value instanceof net.neoforged.neoforge.fluids.capability.IFluidHandler tank){for(int i=0;i<tank.getTanks();i++)if(!tank.getFluidInTank(i).isEmpty())return false;return true;}
        if(value instanceof net.neoforged.neoforge.items.IItemHandler inv){for(int i=0;i<inv.getSlots();i++)if(!inv.getStackInSlot(i).isEmpty())return false;return true;}
        if(value instanceof appeng.api.inventories.InternalInventory inv){for(var s:inv)if(!s.isEmpty())return false;return true;}
        if(value instanceof net.minecraft.world.Container inv){for(int i=0;i<inv.getContainerSize();i++)if(!inv.getItem(i).isEmpty())return false;return true;}
        var e=call(value,"isEmpty");return Boolean.TRUE.equals(e);
    }
    private static boolean idle(BlockEntity b){
        return safe(b)&&!hasWork(b)&&outputsEmpty(b);
    }
    private static boolean safe(BlockEntity b){
        if(!supported(b))return false;
        // Passive supply and unrelated lifecycle work cannot be attributed to the selected CPU.
        for(var key:List.of("passive","autoInputEnabled","building","dismantling","updatingStructure","structureUpdating","autoPullTeslaDust"))
            if(Boolean.TRUE.equals(field(b,key)))return false;
        if(!empty(field(b,"passiveChoice")))return false;
        if(b.getClass().getSimpleName().equals("LatexExtractionProcessorBlockEntity")&&OptionalWorkAdapters.number(b,"mode",0)!=2)return false;
        if(b.getClass().getName().startsWith("io.github.lounode.ae2cs.")
                &&snapshot(b) instanceof CompoundTag saved&&saved.getBoolean("side_config_auto_import"))return false;
        var research=call(b,"research");if(Boolean.TRUE.equals(call(research,"valid")))return false;
        var auto=call(b,"getAutoCrafter");var slots=field(auto,"scheduledSlots");if(slots instanceof int[] all&&all.length>0)return false;
        if(b.getClass().getSimpleName().equals("AdaptiveCompactFactoryBlockEntity")){
            var kind=call(b,"kind");if(Boolean.TRUE.equals(call(kind,"isSelf"))||Boolean.TRUE.equals(call(kind,"isFusion")))return false;
        }
        var manager=field(b,"aeManager");if(manager!=null){
            if(field(b,"currentRecipe")!=null)return false;
            var handler=call(b,"getItemHandler");var from=call(b,"getInputSlotsStart");var count=call(b,"getInputSlotsCount");
            if(handler instanceof net.neoforged.neoforge.items.IItemHandler inv&&from instanceof Number start&&count instanceof Number size)
                for(int i=start.intValue();i<start.intValue()+size.intValue();i++)if(!inv.getStackInSlot(i).isEmpty())return false;
        }
        return true;
    }
    private static boolean range(net.minecraft.world.Container inv,int from,int to){
        for(int i=from;i<Math.min(to,inv.getContainerSize());i++)if(!inv.getItem(i).isEmpty())return true;
        return false;
    }
    private static boolean hasWork(BlockEntity b){
        var simple=b.getClass().getSimpleName();
        if(simple.equals("ECOCraftingWorkerBlockEntity"))return Boolean.TRUE.equals(call(b,"isWorking"));
        if(simple.equals("ECOLargeIntegratedWorkingStationBlockEntity")&&Boolean.TRUE.equals(field(b,"formed")))return !empty(field(b,"pendingBatches"));
        if(simple.equals("MatrixControllerBlockEntity")){
            var count=call(field(b,"cluster"),"threadsInFlight");return count instanceof Number n&&n.longValue()>0;
        }
        if(simple.equals("MolecularCenterBlockEntity")||simple.equals("AssemblerMatrixMolecularCoreBlockEntity")){
            return field(b,"activeReusableBatch")!=null||!empty(field(b,"bufferedOutputs"))||!empty(field(b,"pendingPrimaryOutputs"))||!empty(field(b,"pendingByproducts"));
        }
        if(simple.startsWith("SuperAssemblerMatrix"))return Boolean.TRUE.equals(call(field(b,"superCluster"),"hasPendingWork"));
        var processor=call(b,"processor");if(Boolean.TRUE.equals(call(processor,"hasWork")))return true;
        var threads=field(b,"threads");if(threads instanceof Object[] all)for(var t:all)if(!empty(call(t,"getInternalInventory")))return true;
        if(Boolean.TRUE.equals(call(field(b,"batch"),"hasWork")))return true;
        for(var name:List.of("pendingBatches","pending","orders","work","hammer","processing","batchQueue","fallbackThreads","activeBatch","reserved")){
            var value=field(b,name);if(value==null)continue;
            if(value instanceof Collection<?>||value instanceof Map<?,?>||value instanceof net.minecraft.world.item.ItemStack){if(!empty(value))return true;}
            else {var has=call(value,"hasWork");if(Boolean.TRUE.equals(has)||Boolean.TRUE.equals(call(value,"working")))return true;
                var copies=field(value,"copies");if(copies instanceof Number n&&n.longValue()>0)return true;
                for(var key:List.of("workRecipe","reserved","logs")){var v=field(value,key);if(v!=null&&!empty(v))return true;}
            }
        }
        var manager=field(b,"aeManager");if(manager!=null)return Boolean.TRUE.equals(call(manager,"hasWork"));
        for(var method:List.of("getInputInv","getInputs","getInput","getWorkingInv")){var inv=call(b,method);if(inv!=null&&!empty(inv))return true;}
        for(var name:List.of("inputInv","inputTank")){var inv=field(b,name);if(inv!=null&&!empty(inv))return true;}
        if(simple.equals("CrystalGrowthChamberBlockEntity")){
            var inv=(appeng.api.inventories.InternalInventory)call(b,"getInternalInventory");
            for(var s:inv)if(!s.isEmpty()&&s.getItem().getClass().getName().equals("io.github.lounode.ae2cs.common.item.CrystalSeedItem"))return true;
            return false;
        }
        if(simple.equals("LightningSimulationChamberBlockEntity")||simple.equals("LightningAssemblyChamberBlockEntity")){
            var inv=(net.neoforged.neoforge.items.IItemHandler)call(b,"getInventory");int count=inv.getSlots()-2;
            for(int i=0;i<count;i++)if(!inv.getStackInSlot(i).isEmpty())return true;return field(b,"lockedRecipe")!=null;
        }
        if(b instanceof net.minecraft.world.Container inv){
            if(simple.equals("CraftingCoreBlockEntity")&&!Boolean.TRUE.equals(call(b,"isResult"))&&range(inv,17,18))return true;
            int count=switch(simple){
                case "SieveBlockEntity","HammerBlockEntity","WorldInteractionBlockEntity","AdaptiveCompactFactoryBlockEntity"->9;
                case "AEEnergizingBlockEntity","InfusionPedestaBlockEntity"->0;
                case "TimeCrystalGrowerBlockEntity","ReconstructorBlockEntity","LatexExtractionProcessorBlockEntity"->1;
                case "BeeNestBlockEntity"->3;case "BeeGeneBankBlockEntity"->2;case "DissolutionChamberBlockEntity"->8;
                case "AEBrewingBlockEntity"->4;case "CraftingCoreBlockEntity"->16;case "EmpowererBlockEntity"->5;
                default->0;
            };
            if(range(inv,0,count))return true;
            if(simple.equals("AEEnergizingBlockEntity")&&range(inv,16,25))return true;
            if(simple.equals("InfusionPedestaBlockEntity")&&(range(inv,0,3)||range(inv,8,14)))return true;
            if(field(b,"batch")!=null&&!simple.equals("MatterFabricationBlockEntity"))return true;
        }
        if(b instanceof appeng.blockentity.misc.InscriberBlockEntity inscriber){
            return !inscriber.getInternalInventory().getStackInSlot(2).isEmpty();
        }
        return false;
    }
    private static boolean outputsEmpty(BlockEntity b){
        var name=b.getClass().getSimpleName();
        if(b instanceof appeng.blockentity.misc.InscriberBlockEntity inscriber
                &&!inscriber.getInternalInventory().getStackInSlot(3).isEmpty())return false;
        if(b instanceof net.minecraft.world.Container inv){
            int start=switch(name){case "SieveBlockEntity","HammerBlockEntity"->9;case "TimeCrystalGrowerBlockEntity","ReconstructorBlockEntity","LatexExtractionProcessorBlockEntity"->1;
                case "BeeNestBlockEntity"->3;case "BeeGeneBankBlockEntity"->2;case "AEBrewingBlockEntity"->4;case "InfusionPedestaBlockEntity"->3;
                case "DissolutionChamberBlockEntity"->8;case "EmpowererBlockEntity"->5;case "CraftingCoreBlockEntity"->17;
                case "AEEnergizingBlockEntity"->25;case "WorldInteractionBlockEntity","AdaptiveCompactFactoryBlockEntity"->9;default->0;};
            int end=switch(name){case "SieveBlockEntity","HammerBlockEntity"->25;case "AEBrewingBlockEntity","DissolutionChamberBlockEntity"->start+3;
                case "WorldInteractionBlockEntity"->12;default->start+1;};
            if(range(inv,start,end))return false;
        }
        for(var method:List.of("getOutputInv","getOutputs","getOutput")){var inv=call(b,method);if(inv!=null&&!empty(inv))return false;}
        for(var key:List.of("outputInv","outputTank","pending","outputBuffer")){
            var value=field(b,key);if(value==null)continue;
            if(value instanceof Collection<?>||value instanceof Map<?,?>||value instanceof appeng.api.inventories.InternalInventory
                    ||value instanceof net.neoforged.neoforge.fluids.capability.IFluidHandler){if(!empty(value))return false;}
            else if(!empty(field(value,"buffer")))return false;
        }
        return true;
    }
    public static IGrid grid(BlockEntity b){
        var node=call(b,"getMainNode");if(node instanceof IManagedGridNode managed)return managed.getGrid();
        for(var method:List.of("getAeGrid","getGrid")){var grid=call(b,method);if(grid instanceof IGrid g)return g;}
        if(b!=null&&b.getClass().getSimpleName().equals("MatrixControllerBlockEntity")){
            var port=call(b,"getLinkedPort");var grid=call(port,"getGrid");if(grid instanceof IGrid g)return g;
        }
        return null;
    }
    public static void run(BlockEntity machine,Runnable nativeStep){
        if(pumping()||machine==null||machine.getLevel()==null||machine.getLevel().isClientSide||!supported(machine))return;
        var owner=OWNERS.get(machine);if(owner==null)return;
        var processor=call(machine,"processor");
        var jobs=field(processor,"jobCounts");if(jobs instanceof Map<?,?> map&&map.keySet().stream().anyMatch(id->!owner.equals(id))){release(machine);return;}
        if(!safe(machine)||!hasWork(machine)){release(machine);return;}
        var grid=grid(machine);if(!ImmediateOrderContext.requested(grid,owner))return;
        var server=machine.getLevel().getServer();if(server==null)return;
        long tick=machine.getLevel().getGameTime();var budget=BUDGETS.computeIfAbsent(server,s->new HashMap<>());
        budget.keySet().removeIf(t->t!=tick);int left=budget.getOrDefault(tick,2048);if(left<=0)return;
        long deadline=System.nanoTime()+2_000_000L;CURRENT.set(machine);
        try{
            for(int n=0;n<256&&left>0;n++){
                if(!owner.equals(OWNERS.get(machine))||machine.isRemoved()||machine.getLevel().getBlockEntity(machine.getBlockPos())!=machine
                        ||n%16==0&&!ImmediateOrderContext.requested(grid,owner))break;
                var before=progress(machine);step(machine,nativeStep);left--;
                if(!hasWork(machine)){release(machine);break;}
                if(before.equals(progress(machine))||System.nanoTime()-deadline>=0)break;
            }
        }finally{CURRENT.remove();budget.put(tick,left);if(OWNERS.containsKey(machine))EXPECTED.put(machine,snapshot(machine));}
    }
    /** Only the fabrication batch and AE furnace manager are replayed, never research/manual auto IO. */
    private static void step(BlockEntity b,Runnable fallback){
        var name=b.getClass().getSimpleName();
        if(name.equals("MatterFabricationBlockEntity")){MachineReflection.call(b,"processBatch");return;}
        if(name.equals("MatrixControllerBlockEntity")){
            if(Boolean.TRUE.equals(call(b,"isFormed")))MachineReflection.call(field(b,"cluster"),"tryReleaseOutputs");return;
        }
        if(name.equals("MolecularCenterBlockEntity")){
            var time=b.getLevel().getGameTime();MachineReflection.call(b,"processReusableBatch",time);MachineReflection.call(b,"flushOutputsAfterCpuAccounting");return;
        }
        if(name.equals("AssemblerMatrixMolecularCoreBlockEntity")){
            MachineReflection.call(b,"processReusableBatch");MachineReflection.call(b,"flushOutputsAfterCpuAccounting");return;
        }
        var manager=field(b,"aeManager");
        if(manager!=null){
            var enabled=call(b,"isTaskExecutionEnabled");if(Boolean.FALSE.equals(enabled)||Boolean.TRUE.equals(call(b,"isRedstoneBlocked")))return;
            MachineReflection.call(b,"drawEnergyFromAeNetwork");MachineReflection.call(manager,"flushAEBatches");
            MachineReflection.call(manager,"tickAETasks");MachineReflection.call(manager,"tickQueuedCraftingOutputs");return;
        }
        var processor=call(b,"processor");
        if(processor!=null){MachineReflection.call(processor,"tick",b);return;}
        fallback.run();
    }
    private static List<Object> progress(BlockEntity b){
        var state=new ArrayList<Object>(runtimeState(b,0));
        var processor=call(b,"processor");if(processor!=null)state.addAll(runtimeState(processor,1));
        return state;
    }
    private static List<Object> runtimeState(Object target,int depth){
        var result=new ArrayList<Object>();if(target==null||depth>4)return result;
        for(var key:List.of("progress","elapsed","recipeProgress","processingTime","consumedEnergy","processingTicksSpent","ticks","pending","batchSize","outputAmount",
                "workTickCountDown","copies","crafts","craftCount","paid","paidAE","extractionTicks","rubberTicks","accumulatedEnergy","isBusy","outputsReady","processingComplete")){
            var v=field(target,key);if(v instanceof Number||v instanceof Boolean)result.add(v);
        }
        for(var key:List.of("superCluster","activeBatch","threads","craftingThreads","pendingBatches","work","hammer","processing","aeManager","activeTasks","batch","fallbackThreads","batchQueue","outputBuffer")){
            var v=field(target,key);if(v==null)continue;
            if(v instanceof Map<?,?> map){result.add(map.size());for(var e:map.entrySet()){
                result.add(e.getKey());
                if(e.getValue() instanceof Number)result.add(e.getValue());else result.addAll(runtimeState(e.getValue(),depth+1));
            }}
            else if(v instanceof Collection<?> all){result.add(all.size());for(var e:all)result.addAll(runtimeState(e,depth+1));}
            else if(v instanceof Object[] all){for(var e:all)result.addAll(runtimeState(e,depth+1));}
            else result.addAll(runtimeState(v,depth+1));
        }
        return result;
    }
    public static boolean owns(BlockEntity b,UUID owner){return owner!=null&&owner.equals(OWNERS.get(b));}
    public static void threadStep(BlockEntity machine,UUID owner,Runnable nativeStep,java.util.function.BooleanSupplier working,
            java.util.function.Supplier<Object> progress){
        if(pumping()||owner==null||machine.getLevel()==null||!ImmediateOrderContext.requested(grid(machine),owner))return;
        var server=machine.getLevel().getServer();if(server==null)return;
        long tick=machine.getLevel().getGameTime();var budget=BUDGETS.computeIfAbsent(server,s->new HashMap<>());
        budget.keySet().removeIf(t->t!=tick);int left=budget.getOrDefault(tick,2048);
        long deadline=System.nanoTime()+2_000_000L;CURRENT.set(machine);
        try{for(int n=0;n<256&&left>0&&working.getAsBoolean();n++){
            if(machine.isRemoved()||machine.getLevel().getBlockEntity(machine.getBlockPos())!=machine
                    ||n%16==0&&!ImmediateOrderContext.requested(grid(machine),owner))break;
            var before=progress.get();nativeStep.run();left--;
            if(Objects.equals(before,progress.get())||System.nanoTime()-deadline>=0)break;
        }}finally{CURRENT.remove();budget.put(tick,left);}
    }
    public static void save(BlockEntity b,CompoundTag tag){var owner=OWNERS.get(b);if(owner!=null)tag.putUUID(TAG,owner);}
    public static void load(BlockEntity b,CompoundTag tag){release(b);if(supported(b)&&tag.hasUUID(TAG)){OWNERS.put(b,tag.getUUID(TAG));if(b.getLevel()!=null)EXPECTED.put(b,snapshot(b));}}
}
