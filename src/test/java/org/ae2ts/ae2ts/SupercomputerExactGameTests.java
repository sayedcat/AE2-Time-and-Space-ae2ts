package org.ae2ts.ae2ts;

import appeng.api.config.*;
import appeng.api.crafting.*;
import appeng.api.networking.*;
import appeng.api.networking.crafting.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.MachineReflection;
import org.ae2ts.ae2ts.crafting.amount.*;
import java.lang.reflect.Proxy;
import java.util.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class SupercomputerExactGameTests {
    private static final AEItemKey IRON=AEItemKey.of(Items.IRON_INGOT),DIAMOND=AEItemKey.of(Items.DIAMOND);
    @GameTest(template="empty",timeoutTicks=250)
    public static void wheelPoolRealAdmissionSchedulingReloadCancel(GameTestHelper h){setup(h,true);}
    @GameTest(template="empty",timeoutTicks=250)
    public static void ecoRealAdmissionSchedulingReloadCancel(GameTestHelper h){setup(h,false);}
    private static void setup(GameTestHelper h,boolean wheel){
        if(wheel!=System.getProperty("ae2ts.supercomputerKind","wheel").equals("wheel")){h.succeed();return;}
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2,1,1,AEBlocks.INTERFACE.block());
        if(!wheel){
            String[] blocks={"computation_system_l4","computation_threading_core_l4","computation_drive"};
            for(int i=0;i<3;i++)h.setBlock(1+i,1,3,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("neoecoae:"+blocks[i])));
        }
        h.runAtTickTime(60,()->{
            var target=(appeng.blockentity.misc.InterfaceBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
            var grid=target.getActionableNode().getGrid();
            Object container;
            ICraftingCPU selector;
            if(wheel){
                try{
                    var hostType=Class.forName("com.moakiee.ae2lt.crafting.timewheel.TimeWheelCraftingCpuPoolHost");
                    Object[] pool={null};
                    var host=Proxy.newProxyInstance(hostType.getClassLoader(),new Class<?>[]{hostType},(proxy,method,args)->switch(method.getName()){
                        case "isCpuActive" -> true;case "getGrid" -> grid;case "getLevel" -> h.getLevel();
                        case "getActionSource" -> IActionSource.empty();case "getDisplayName" -> Component.literal("Exact pool test");
                        case "getTimeWheelCraftingCpuPool","getExtendedCraftingCpuCluster" -> pool[0];
                        case "markCpuDirty" -> null;
                        default -> java.lang.reflect.InvocationHandler.invokeDefault(proxy,method,args);
                    });
                    pool[0]=Class.forName("com.moakiee.ae2lt.crafting.timewheel.TimeWheelCraftingCpuPool")
                            .getConstructors()[0].newInstance(host,4096L,1,16L,false);
                    container=pool[0];selector=(ICraftingCPU)container;
                    var providerType=Class.forName("com.moakiee.thunderbolt.api.crafting.cpu.ExtendedCraftingCpuClusterProvider");
                    var managed=GridHelper.createManagedNode(new Object(),new IGridNodeListener<Object>(){public void onSaveChanges(Object owner,IGridNode node){}});
                    managed.addService((Class)providerType,(IGridNodeService)host).setExposedOnSides(EnumSet.noneOf(Direction.class));
                    managed.create(h.getLevel(),h.absolutePos(new BlockPos(2,2,1)));
                    GridHelper.createConnection(managed.getNode(),target.getActionableNode());
                }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
            }else{
                try{
                    var clusterType=Class.forName("cn.dancingsnow.neoecoae.multiblock.cluster.NEComputationCluster");
                    container=clusterType.getConstructor(BlockPos.class,BlockPos.class).newInstance(h.absolutePos(new BlockPos(1,1,3)),h.absolutePos(new BlockPos(3,1,3)));
                    for(int i=0;i<3;i++){
                        var be=h.getBlockEntity(new BlockPos(1+i,1,3));
                        MachineReflection.call(container,"addBlockEntity",be);MachineReflection.call(be,"updateCluster",container);
                        var managed=(IManagedGridNode)MachineReflection.call(be,"getMainNode");
                        GridHelper.createConnection(managed.getNode(),target.getActionableNode());
                    }
                    var drive=h.getBlockEntity(new BlockPos(3,1,3));
                    MachineReflection.call(drive,"setCellStack",new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("neoecoae:eco_computation_cell_l4"))));
                    MachineReflection.call(container,"updateFormed",true);
                    selector=(ICraftingCPU)MachineReflection.call(container,"getFakeCPU");
                }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
            }
            var stored=new KeyCounter();stored.add(IRON,100);
            boolean[] refuse={false};
            grid.getStorageService().addGlobalStorageProvider(mounts->mounts.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Conservation inventory");}
                public long insert(AEKey k,long n,Actionable m,IActionSource s){if(refuse[0])return 0;if(m==Actionable.MODULATE)stored.add(k,n);return n;}
                public long extract(AEKey k,long n,Actionable m,IActionSource s){long a=Math.min(n,stored.get(k));if(m==Actionable.MODULATE)stored.remove(k,a);return a;}
                public void getAvailableStacks(KeyCounter out){out.addAll(stored);}
            }));
            var pattern=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(IRON,1)),List.of(new GenericStack(DIAMOND,1))),h.getLevel());
            int[] pushes={0};boolean[] accept={false};
            grid.getCraftingService().addGlobalCraftingProvider(new ICraftingProvider(){
                public List<IPatternDetails> getAvailablePatterns(){return List.of(pattern);}
                public boolean isBusy(){return false;}
                public boolean pushPattern(IPatternDetails p,KeyCounter[] in){if(!accept[0])return false;h.assertTrue(in[0].get(IRON)==1,"Physical input per push");pushes[0]++;return true;}
            });
            h.runAfterDelay(10,()->exercise(h,wheel,container,selector,grid,stored,refuse,accept,pushes,pattern));
        });
    }
    private static ExactCraftingPlan plan(IPatternDetails p,int count){
        return new ExactCraftingPlan(DIAMOND,ExactCount.of(count),ExactCount.of(1024),Map.of(IRON,ExactCount.of(count)),Map.of(),Map.of(),Map.of(p,ExactCount.of(count)),Map.of(),false);
    }
    @SuppressWarnings("unchecked") private static List<ICraftingCPU> children(boolean wheel,Object pool){return (List<ICraftingCPU>)MachineReflection.call(pool,wheel?"getActiveCpus":"getActiveCPUs");}
    private static void exercise(GameTestHelper h,boolean wheel,Object pool,ICraftingCPU selector,IGrid grid,KeyCounter stored,boolean[] refuse,boolean[] accept,int[] pushes,IPatternDetails p){
        if(!wheel)appeng.me.cluster.MBCalculator.setModificationInProgress((appeng.me.cluster.IAECluster)pool);
        System.out.println("SUPERCOMPUTER fixture active="+MachineReflection.call(selector,"isActive")+" capacity="+selector.getAvailableStorage());
        if(!wheel){
            var node=(IGridNode)MachineReflection.call(pool,"getNode");System.out.println("SUPERCOMPUTER NODE powered="+node.isPowered()+" active="+node.isActive()+" grid="+(node.getGrid()==grid)+" boot="+node.hasGridBooted());
            for(var core:(List<?>)MachineReflection.call(pool,"getThreadingCores")){
                System.out.println("SUPERCOMPUTER core cluster matches="+(MachineReflection.call(core,"getCluster")==pool));
                MachineReflection.call(core,"updateCluster",pool);
            }
        }
        h.assertTrue(grid.getCraftingService().getCpus().contains(selector),"Real crafting service discovers selector "+wheel);
        long capacity=selector.getAvailableStorage();
        for(int i=0;i<2;i++){
            var result=ExactCpuJob.submit(selector,grid,plan(p,3),IActionSource.empty());
            System.out.println("SUPERCOMPUTER submit "+i+" result="+result.errorCode()+" active="+MachineReflection.call(selector,"isActive")+" cpu="+selector.getClass().getName());
            h.assertTrue(result.successful(),"Pool allocates native child "+wheel+": "+result.errorCode());
        }
        var unavailable=new ExactCraftingPlan(DIAMOND,ExactCount.ONE,ExactCount.ONE,Map.of(IRON,ExactCount.of(101)),Map.of(),Map.of(),Map.of(p,ExactCount.ONE),Map.of(),false);
        h.assertTrue(!ExactCpuJob.submit(selector,grid,unavailable,IActionSource.empty()).successful()&&stored.get(IRON)==94,"Missing input rolls back without partial debit");
        var cpus=children(wheel,pool);
        h.assertTrue(cpus.size()==2&&stored.get(IRON)==94,"Two orders reserve physical materials once");
        h.assertTrue(selector.getAvailableStorage()==capacity-2048,"Real byte reservation");
        var ids=new HashSet<UUID>();
        for(var cpu:cpus){
            var logic=ExactCpuJob.logic(cpu);var job=ExactCpuJob.get(cpu);
            h.assertTrue(job!=null&&job.requested.compareTo(ExactCount.of(3))==0&&cpu.isBusy(),"Child owns complete ledger");
            ids.add(((ICraftingLink)MachineReflection.call(logic,"getLastLink")).getCraftingID());
        }
        h.assertTrue(ids.size()==2,"Distinct native job links");
        if(wheel){
            var saved=new CompoundTag();MachineReflection.call(pool,"writeToNBT",saved,h.getLevel().registryAccess());
            MachineReflection.call(pool,"readFromNBT",saved,h.getLevel().registryAccess());
        }else for(var cpu:cpus){
            var saved=new CompoundTag();MachineReflection.call(cpu,"writeToNBT",saved,h.getLevel().registryAccess());
            MachineReflection.call(cpu,"readFromNBT",saved,h.getLevel().registryAccess());
        }
        cpus=children(wheel,pool);
        for(var cpu:cpus)h.assertTrue(ids.contains(((ICraftingLink)MachineReflection.call(ExactCpuJob.logic(cpu),"getLastLink")).getCraftingID())&&ExactCpuJob.get(cpu).inventory.get(IRON).compareTo(ExactCount.of(3))==0,"Reload preserves link and actual inputs");
        var canceled=cpus.get(1);refuse[0]=true;canceled.cancelJob();
        h.assertTrue(canceled.isBusy(),"Blocked refund retains native child");
        var saved=new CompoundTag();MachineReflection.call(canceled,"writeToNBT",saved,h.getLevel().registryAccess());
        MachineReflection.call(canceled,"readFromNBT",saved,h.getLevel().registryAccess());
        refuse[0]=false;
        MachineReflection.call(ExactCpuJob.logic(canceled),"tickCraftingLogic",grid.getEnergyService(),grid.getCraftingService());
        System.out.println("SUPERCOMPUTER refund busy="+canceled.isBusy()+" iron="+stored.get(IRON)+" ledger="+ExactCpuJob.get(canceled)+" physical="+MachineReflection.call(ExactCpuJob.logic(canceled),"getInventory"));
        accept[0]=true;
        var active=cpus.getFirst();
        if(wheel){
            int before=pushes[0];MachineReflection.call(pool,"tickCraftingLogic",grid.getEnergyService(),grid.getCraftingService());
            h.assertTrue(pushes[0]-before<=2&&pushes[0]>before,"Pool shared two-operation budget honored");
            MachineReflection.call(pool,"tickCraftingLogic",grid.getEnergyService(),grid.getCraftingService());
            h.assertTrue(pushes[0]-before<=2,"Repeated same-tick scheduling cannot exceed pool budget");
        }else MachineReflection.call(ExactCpuJob.logic(active),"tickCraftingLogic",grid.getEnergyService(),grid.getCraftingService());
        if(!wheel)appeng.me.cluster.MBCalculator.setModificationInProgress(null);
        h.runAfterDelay(3,()->{
            if(!wheel)appeng.me.cluster.MBCalculator.setModificationInProgress((appeng.me.cluster.IAECluster)pool);
            MachineReflection.call(ExactCpuJob.logic(canceled),"tickCraftingLogic",grid.getEnergyService(),grid.getCraftingService());
            h.assertTrue(!canceled.isBusy()&&stored.get(IRON)==97,"Cancel returns exactly three after reload");
            MachineReflection.call(ExactCpuJob.logic(active),"tickCraftingLogic",grid.getEnergyService(),grid.getCraftingService());
            h.assertTrue(pushes[0]==3,"One order dispatches exactly three physical patterns");
            var logic=ExactCpuJob.logic(active);
            h.assertTrue(((Number)MachineReflection.call(logic,"getWaitingFor",DIAMOND)).longValue()==3,"Waiting outputs published");
            if(wheel){
                long n=((Number)MachineReflection.call(pool,"insert",DIAMOND,3L,Actionable.MODULATE)).longValue();
                h.assertTrue(n==0,"Final output follows ME storage route");stored.add(DIAMOND,3);
            }else{
                var id=((ICraftingLink)MachineReflection.call(logic,"getLastLink")).getCraftingID();
                h.assertTrue(((Number)MachineReflection.call(logic,"insertForJob",UUID.randomUUID(),DIAMOND,3L,Actionable.MODULATE)).longValue()==0,"Wrong job cannot claim output");
                h.assertTrue(((Number)MachineReflection.call(logic,"insertForJob",id,DIAMOND,3L,Actionable.MODULATE)).longValue()==3,"Addressed output returns exactly once");
            }
            h.assertTrue(!active.isBusy()&&stored.get(DIAMOND)==3&&stored.get(IRON)==97,"Completion and cancellation conserve all materials");
            if(wheel)MachineReflection.call(pool,"resolvePendingLoad");else MachineReflection.call(pool,"pruneInactiveCPUs");
            h.assertTrue(selector.getAvailableStorage()==capacity,"All reservations released");
            largeAndRequester(h,wheel,pool,selector,grid,stored);
        });
    }
    private static void largeAndRequester(GameTestHelper h,boolean wheel,Object pool,ICraftingCPU selector,IGrid grid,KeyCounter stored){
        var huge=ExactCount.of(java.math.BigInteger.valueOf(Long.MAX_VALUE).add(java.math.BigInteger.ONE));
        var p=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(IRON,1)),List.of(new GenericStack(DIAMOND,1))),h.getLevel());
        var hugePlan=new ExactCraftingPlan(DIAMOND,huge,ExactCount.of(1024),Map.of(IRON,ExactCount.ONE),Map.of(),Map.of(),Map.of(p,huge),Map.of(),false);
        h.assertTrue(ExactCpuJob.submit(selector,grid,hugePlan,IActionSource.empty()).successful(),"Above-long order admitted as one job");
        var hugeCpu=children(wheel,pool).getFirst();
        var hugeLogic=ExactCpuJob.logic(hugeCpu);
        var saved=new CompoundTag();MachineReflection.call(hugeCpu,"writeToNBT",saved,h.getLevel().registryAccess());
        MachineReflection.call(hugeCpu,"readFromNBT",saved,h.getLevel().registryAccess());
        h.assertTrue(ExactCpuJob.get(hugeCpu).requested.compareTo(huge)==0&&ExactCpuJob.get(hugeCpu).tasks.get(p).compareTo(huge)==0,"Above-long quantity survives native serialization");
        hugeCpu.cancelJob();
        if(!wheel)MachineReflection.call(hugeLogic,"storeItemsForRemoval");
        h.assertTrue(stored.get(IRON)==97&&!hugeCpu.isBusy(),"Above-long cancel returns physical seed once");
        if(wheel)MachineReflection.call(pool,"resolvePendingLoad");else MachineReflection.call(pool,"pruneInactiveCPUs");
        final long[] received={0};final ICraftingLink[] requested={null};
        var node=grid.getNodes().iterator().next();
        var requester=new ICraftingRequester(){
            public com.google.common.collect.ImmutableSet<ICraftingLink> getRequestedJobs(){return requested[0]==null?com.google.common.collect.ImmutableSet.of():com.google.common.collect.ImmutableSet.of(requested[0]);}
            public long insertCraftedItems(ICraftingLink link,AEKey key,long amount,Actionable mode){h.assertTrue(key.equals(DIAMOND),"Requester key");if(mode==Actionable.MODULATE)received[0]+=amount;return amount;}
            public void jobStateChange(ICraftingLink link){}
            public IGridNode getActionableNode(){return node;}
        };
        var result=ExactCpuJob.submit(selector,grid,plan(p,1),IActionSource.empty(),requester);
        h.assertTrue(result.successful(),"Machine requester admitted");requested[0]=result.link();
        var cpu=children(wheel,pool).getFirst();var logic=ExactCpuJob.logic(cpu);var job=ExactCpuJob.get(cpu);
        job.waiting.put(DIAMOND,ExactCount.ONE);job.tasks.clear();job.inventory.clear();
        // This fixture accounts a completed external operation; dedicated tests above perform actual dispatch.
        long accepted=((Number)MachineReflection.call(logic,"insert",DIAMOND,1L,Actionable.SIMULATE)).longValue();
        h.assertTrue(accepted==1&&received[0]==0,"Requester simulation has no side effects");
        accepted=((Number)MachineReflection.call(logic,"insert",DIAMOND,1L,Actionable.MODULATE)).longValue();
        h.assertTrue(accepted==1&&received[0]==1&&!cpu.isBusy(),"Final output reaches native requester exactly once");
        h.assertTrue(stored.get(DIAMOND)==3&&stored.get(IRON)==96,"Requester result not duplicated into network");
        if(wheel)MachineReflection.call(pool,"resolvePendingLoad");else MachineReflection.call(pool,"pruneInactiveCPUs");
        if(!wheel){
            h.assertTrue(ExactCpuJob.submit(selector,grid,plan(p,2),IActionSource.empty()).successful(),"Claim API test order");
            var claimCpu=children(false,pool).getFirst();var claimLogic=ExactCpuJob.logic(claimCpu);var claimJob=ExactCpuJob.get(claimCpu);
            var link=(ICraftingLink)MachineReflection.call(claimLogic,"getLastLink");
            claimJob.tasks.clear();claimJob.inventory.clear();claimJob.waiting.put(DIAMOND,ExactCount.of(2));
            try{
                var type=Class.forName("cn.dancingsnow.neoecoae.api.me.output.ECOCraftingOutputClaimRequest");
                for(var mode:List.of(Actionable.SIMULATE,Actionable.MODULATE)){
                    var request=type.getConstructors()[0].newInstance(link.getCraftingID(),DIAMOND,DIAMOND,2L,mode);
                    var claim=MachineReflection.call(claimLogic,"claimCraftingOutput",request);
                    h.assertTrue(((Number)MachineReflection.call(claim,"claimedAmount")).longValue()==2&&((Number)MachineReflection.call(claim,"storedInCpu")).longValue()==2,"Claim describes actual CPU ownership");
                    if(mode==Actionable.SIMULATE)h.assertTrue(claimJob.remaining.compareTo(ExactCount.of(2))==0,"Claim simulation keeps ledger");
                }
            }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
            h.assertTrue(claimJob.inventory.get(DIAMOND).compareTo(ExactCount.of(2))==0&&claimJob.remaining.isZero(),"Claim holds physical output before finishing");
            MachineReflection.call(claimLogic,"tickCraftingLogic",grid.getEnergyService(),grid.getCraftingService());
            MachineReflection.call(claimLogic,"storeItemsForRemoval");
            h.assertTrue(!claimCpu.isBusy()&&stored.get(DIAMOND)==5,"Claim output returned once");
        }
        if(!wheel)appeng.me.cluster.MBCalculator.setModificationInProgress(null);
        System.out.println("SUPERCOMPUTER EXACT PASSED "+(wheel?"AE2LT_POOL":"ECO_CPU"));h.succeed();
    }
}
