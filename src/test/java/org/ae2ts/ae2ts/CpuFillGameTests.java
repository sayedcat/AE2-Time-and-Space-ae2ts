package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.blockentity.crafting.CraftingBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.crafting.CraftingPlan;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import appeng.me.service.CraftingService;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.crafting.*;
import org.ae2ts.ae2ts.crafting.amount.*;
import org.ae2ts.ae2ts.crafting.spacetime.SpacetimeCraftingRegistration;
import org.ae2ts.ae2ts.mixin.*;
import org.ae2ts.ae2ts.spatial.*;

@GameTestHolder("ae2ts")
@PrefixGameTestTemplate(false)
public final class CpuFillGameTests {
    static final AEItemKey LOG=AEItemKey.of(Items.OAK_LOG),PLANK=AEItemKey.of(Items.OAK_PLANKS);

    static IPatternDetails scaled(IPatternDetails base,AEKey in,long amount,AEKey out,long result,GameTestHelper h){
        var details=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(
                List.of(new GenericStack(in,amount)),List.of(new GenericStack(out,result))),h.getLevel());
        return new IPatternDetails(){
            public AEItemKey getDefinition(){return base.getDefinition();}
            public IInput[] getInputs(){return details.getInputs();}
            public List<GenericStack> getOutputs(){return details.getOutputs();}
        };
    }
    static KeyCounter stock(CraftingCPUCluster cpu,long logs){
        var items=new KeyCounter();items.set(LOG,logs);
        cpu.getGrid().getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
            public Component getDescription(){return Component.literal("Dispatch fixture");}
            public void getAvailableStacks(KeyCounter out){out.addAll(items);}
            public long extract(AEKey key,long n,Actionable mode,IActionSource src){
                long taken=Math.min(n,items.get(key));
                if(mode==Actionable.MODULATE)items.remove(key,taken);
                return taken;
            }
            public long insert(AEKey key,long n,Actionable mode,IActionSource src){
                if(mode==Actionable.MODULATE)items.add(key,n);
                return n;
            }
        }));
        return items;
    }
    static void submit(GameTestHelper h,CraftingCPUCluster cpu,IPatternDetails pattern,long n){
        var used=new KeyCounter();used.set(LOG,n);
        var plan=new CraftingPlan(new GenericStack(PLANK,n*4),64,false,false,used,new KeyCounter(),new KeyCounter(),Map.of(pattern,n));
        h.assertTrue(cpu.submitJob(cpu.getGrid(),plan,IActionSource.empty(),null).successful(),"Native job admitted");
    }
    static ExecutingCraftingJobAccessor state(CraftingCPUCluster cpu){
        return (ExecutingCraftingJobAccessor)((CraftingCpuLogicAccessor)cpu.craftingLogic).ae2ts$getJob();
    }

    private static final class Lane implements EulerBatchDispatch.Receiver {
        final IPatternDetails pattern;
        boolean reject,partial=true;long limit=16;
        int attempts;
        final List<Long> offers=new ArrayList<>();
        long accepted;
        Lane(IPatternDetails pattern){this.pattern=pattern;}
        public List<IPatternDetails> getAvailablePatterns(){return List.of(pattern);}
        public boolean isBusy(){return false;}
        public long capacity(IPatternDetails p){return limit;}
        public boolean pushPattern(IPatternDetails p,KeyCounter[] in){throw new AssertionError("Bypassed batch route");}
        public long pushCopies(IPatternDetails p,KeyCounter[] template,long copies){
            attempts++;offers.add(copies);
            if(template.length!=1||template[0].get(LOG)!=1)throw new AssertionError("Scaled template");
            if(reject)return copies;
            long n=partial&&attempts==1?Math.min(copies,3):copies;
            accepted+=n;
            return copies-n;
        }
    }

    @GameTest(template="empty",batch="cpu_fill_brain",timeoutTicks=160)
    public static void brainCpuFillsWithRealWirelessNode(GameTestHelper h){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2,1,1,AEBlocks.WIRELESS_ACCESS_POINT.block());
        h.runAtTickTime(5,()->{
            var energy=(appeng.blockentity.networking.CreativeEnergyCellBlockEntity)h.getBlockEntity(new BlockPos(1,1,1));
            var ap=(appeng.blockentity.networking.WirelessAccessPointBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
            if(energy.getActionableNode().getGrid()!=ap.getActionableNode().getGrid())
                appeng.api.networking.GridHelper.createConnection(energy.getActionableNode(),ap.getActionableNode());
        });
        h.runAtTickTime(95,()->{
            var ap=(appeng.blockentity.networking.WirelessAccessPointBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
            var player=GameTestPlayers.create(h);player.setPos(ap.getBlockPos().getCenter());
            var implant=new ItemStack(Ae2ts.BRAIN_INTERFACE.get());
            new BrainInterfaceItem.LinkHandler().link(implant,net.minecraft.core.GlobalPos.of(h.getLevel().dimension(),ap.getBlockPos()));
            BrainInterfaceManager.install(player,implant);
            var cpu=BrainInterfaceManager.damageCpu(player).cluster;
            h.assertTrue(cpu.isActive()&&cpu.getCoProcessors()==32,"Real linked brain CPU");
            var grid=cpu.getGrid();var service=(CraftingService)grid.getCraftingService();
            var items=stock(cpu,1101);
            var encoded=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(LOG,1)),List.of(new GenericStack(PLANK,4)));
            var pattern=PatternDetailsHelper.decodePattern(encoded,h.getLevel());
            var lane=new Lane(pattern);lane.limit=Long.MAX_VALUE;lane.partial=false;
            service.addGlobalCraftingProvider(lane);submit(h,cpu,pattern,1100);
            cpu.craftingLogic.tickCraftingLogic(grid.getEnergyService(),service);
            h.assertTrue(lane.offers.equals(List.of(33L,66L,132L,264L,528L,77L))&&lane.accepted==1100
                    &&items.get(LOG)==1&&state(cpu).ae2ts$getWaitingFor().list.get(PLANK)==4400,
                    "Real brain CPU doubles across native handoffs "+lane.offers);
            cpu.cancelJob();BrainInterfaceManager.uninstall(player);player.discard();h.succeed();
        });
    }
    @GameTest(template="empty",batch="cpu_fill_native",timeoutTicks=160)
    public static void nativeRefusalPartialAndGrowth(GameTestHelper h){routes(h,0);}
    @GameTest(template="empty",batch="cpu_fill_exact",timeoutTicks=160)
    public static void exactRefusalPartialAndGrowth(GameTestHelper h){routes(h,1);}
    @GameTest(template="empty",batch="cpu_fill_ordered",timeoutTicks=160)
    public static void orderedRefusalPartialAndGrowth(GameTestHelper h){routes(h,2);}
    static void routes(GameTestHelper h,int kind){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2,1,1,SpacetimeCraftingRegistration.BLOCK.get());
        h.runAtTickTime(80,()->{
            var cpu=((CraftingBlockEntity)h.getBlockEntity(new BlockPos(2,1,1))).getCluster();
            var grid=cpu.getGrid();var service=(CraftingService)grid.getCraftingService();
            var items=stock(cpu,44);
            var encoded=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(LOG,1)),List.of(new GenericStack(PLANK,4)));
            var pattern=PatternDetailsHelper.decodePattern(encoded,h.getLevel());
            var a=new Lane(pattern);var b=new Lane(pattern);
            service.addGlobalCraftingProvider(a);service.addGlobalCraftingProvider(b);
            // AE supplies a rotating iterator. Read the entire turn to preserve its next start.
            var lanes=com.google.common.collect.ImmutableList.copyOf(service.getProviders(pattern));
            var first=(Lane)lanes.getFirst();first.reject=true;
            var second=first==a?b:a;
            if(kind==0){
                submit(h,cpu,pattern,40);
                cpu.craftingLogic.tickCraftingLogic(grid.getEnergyService(),service);
                var job=state(cpu);
                h.assertTrue(job.ae2ts$getTasks().isEmpty()&&job.ae2ts$getWaitingFor().list.get(PLANK)==160
                        &&cpu.craftingLogic.getInventory().list.get(LOG)==0,"Native ownership after partial and refusal: "+second.offers);
            }else{
                var n=ExactCount.of(40);
                var plan=new ExactCraftingPlan(PLANK,ExactCount.of(160),ExactCount.of(64),Map.of(LOG,n),
                        Map.of(),Map.of(),Map.of(pattern,n),Map.of(),false,Map.of(),Set.of(),
                        kind==2?List.of(ExactSchedule.step(pattern,n)):List.of());
                h.assertTrue(ExactCpuJob.submit(cpu,grid,plan,IActionSource.empty()).successful(),"Exact order admitted");
                var job=ExactCpuJob.get(cpu);
                // A cold JVM may spend the entire cooperative 2 ms slice on class loading.
                // Keep the same game tick and deduct prior calls/copies from both budgets.
                int used=0;long copies=0;
                while(used<8&&copies<40){
                    int calls=job.dispatch(cpu.craftingLogic,8-used,40-copies);
                    if(calls==0)break;
                    used+=calls;copies+=job.lastDispatchCopies();
                }
                h.assertTrue(used==6&&copies==40&&job.tasks.isEmpty()&&job.inventory.isEmpty()
                        &&job.waiting.get(PLANK).compareTo(ExactCount.of(160))==0,
                        "Exact handoffs "+used+" accepted="+copies+" offers="+second.offers);
            }
            h.assertTrue(first.attempts==1&&second.accepted==40&&second.offers.equals(List.of(16L,3L,6L,12L,16L))
                    &&items.get(LOG)==4,"Refusal once then 3+3+6+12+16 with no duplicate: "+first.attempts+" "+second.offers);
            cpu.cancelJob();h.succeed();
        });
    }

    @GameTest(template="empty",batch="cpu_fill_spatial",timeoutTicks=210)
    public static void spatialBatchAndSingleCopiesConservePaidWork(GameTestHelper h){
        var level=h.getLevel();var origin=h.absolutePos(new BlockPos(512,92,512));
        for(int x=(origin.getX()-50)>>4;x<=(origin.getX()+50)>>4;x++)
            for(int z=(origin.getZ()-40)>>4;z<=(origin.getZ()+40)>>4;z++){
                level.setChunkForced(x,z,true);level.getChunk(x,z);
            }
        level.setBlock(origin,AccessPortRegistration.SPATIAL_GEOMETRY.block().get().defaultBlockState(),3);
        for(var cell:SpatialStructure.constructionCells())level.setBlock(origin.offset(cell.offset()),cell.block().defaultBlockState(),2);
        level.setBlock(origin.east(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        level.setBlock(origin.west(),SpacetimeCraftingRegistration.BLOCK.get().defaultBlockState(),3);
        var port=(AccessPortBlockEntity)level.getBlockEntity(origin);
        h.setBlock(1,1,1,AEBlocks.CRAFTING_STORAGE_64K.block());
        for(int x=2;x<=4;x++)h.setBlock(x,1,1,AEBlocks.CRAFTING_ACCELERATOR.block());
        h.runAtTickTime(20,()->{
            var regular=((CraftingBlockEntity)h.getBlockEntity(new BlockPos(1,1,1))).getCluster();
            appeng.api.networking.GridHelper.createConnection(regular.getNode(),port.mainNode().getNode());
        });
        var module=(SpatialModuleBlockEntity)level.getBlockEntity(origin.offset(SpatialStructure.patternOffsets().getFirst()));
        var items=new ArrayList<ItemStack>(Collections.nCopies(9,ItemStack.EMPTY));items.set(0,new ItemStack(Items.OAK_LOG));
        var recipe=level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,CraftingInput.ofPositioned(3,3,items).input(),level).orElseThrow();
        var encoded=PatternDetailsHelper.encodeCraftingPattern(recipe,items.toArray(ItemStack[]::new),new ItemStack(Items.OAK_PLANKS,4),false,false);
        module.patterns.setItemDirect(511,encoded);module.inventoryChanged();
        var pattern=PatternDetailsHelper.decodePattern(encoded,level);
        h.runAtTickTime(100,()->{
            var engine=port.spatial();var cpu=((CraftingBlockEntity)level.getBlockEntity(origin.west())).getCluster();
            h.assertTrue(engine.online()&&engine.getAvailablePatterns().contains(pattern)&&cpu.isActive(),"Powered spatial frame and CPU");
            var grid=cpu.getGrid();var service=(CraftingService)grid.getCraftingService();
            System.out.println("Spatial fill recipe="+recipe.id()+" type="+recipe.value().getClass()
                    +" eligible="+SpatialBatchDispatch.eligible(pattern,level)+" adaptive="+AdaptiveBatchDispatch.enabled(cpu)
                    +" providers="+com.google.common.collect.ImmutableList.copyOf(service.getProviders(pattern))
                    +" power="+grid.getEnergyService().extractAEPower(500000,Actionable.SIMULATE,appeng.api.config.PowerMultiplier.CONFIG));
            var stock=stock(cpu,4105);
            var regular=((CraftingBlockEntity)h.getBlockEntity(new BlockPos(1,1,1))).getCluster();
            h.assertTrue(regular.getCoProcessors()==3&&regular.getGrid()==grid,"Four ordinary AE lanes on shared network");
            submit(h,regular,pattern,8);
            regular.craftingLogic.tickCraftingLogic(grid.getEnergyService(),service);
            h.assertTrue(engine.activeCrafts()==4&&regular.craftingLogic.getInventory().list.get(LOG)==4
                    &&state(regular).ae2ts$getWaitingFor().list.get(PLANK)==16,"Ordinary CPU spends exactly four lanes");
            regular.cancelJob();
            submit(h,cpu,pattern,4096);
            cpu.craftingLogic.tickCraftingLogic(grid.getEnergyService(),service);
            h.assertTrue(engine.activeCrafts()==4100&&state(cpu).ae2ts$getTasks().isEmpty()&&state(cpu).ae2ts$getWaitingFor().list.get(PLANK)==16384,
                    "One tick hands off 4096 real crafts, got "+engine.activeCrafts());
            for(int i=0;i<300;i++){
                var unit=new KeyCounter();unit.set(LOG,1);
                h.assertTrue(engine.pushPattern(pattern,new KeyCounter[]{unit})&&unit.isEmpty(),"Single handoff "+i);
            }
            long additional=net.neoforged.fml.ModList.get().isLoaded("thunderbolt")?ThunderboltCheck.check(h,engine,pattern):0;
            var delivered=new KeyCounter();delivered.set(LOG,17);
            h.assertTrue(!engine.pushPattern(scaled(pattern,LOG,17,PLANK,72,h),new KeyCounter[]{delivered})
                    &&delivered.get(LOG)==17,"Mismatched outputs cannot consume physical inputs");
            h.assertTrue(engine.pushPattern(scaled(pattern,LOG,17,PLANK,68,h),new KeyCounter[]{delivered})
                    &&delivered.isEmpty(),"Scaled CPU delivery accepted atomically");
            var tag=new CompoundTag();engine.save(tag,level.registryAccess());
            var queue=tag.getList("SpatialWork",Tag.TAG_COMPOUND);
            long n=4+4096+300+additional+17;
            h.assertTrue(queue.size()==1&&queue.getCompound(0).getLong("Copies")==n&&engine.activeCrafts()==n,"Coalesced work is durable");
            engine.tick();
            var last=new KeyCounter();last.set(LOG,1);
            h.assertTrue(engine.pushPattern(pattern,new KeyCounter[]{last}),"New single craft");
            engine.save(tag,level.registryAccess());
            h.assertTrue(tag.getList("SpatialWork",Tag.TAG_COMPOUND).size()==2,"Different remaining durations never combine");
            h.runAfterDelay(20,()->{
                h.assertTrue(stock.get(LOG)==5&&stock.get(PLANK)==4*(n+1)&&engine.activeCrafts()==0&&!cpu.isBusy(),
                        "Every log returned exactly four planks "+stock+" active="+engine.activeCrafts());
                h.succeed();
            });
        });
    }
    private static class ThunderboltCheck {
        static long check(GameTestHelper h,SpatialCraftingEngine engine,IPatternDetails pattern){
            var api=(com.moakiee.thunderbolt.api.crafting.batch.IBatchCraftingProvider)engine;
            var unit=new KeyCounter();unit.set(LOG,1);
            h.assertTrue(api.getBatchCapacity(pattern)==engine.room()&&api.pushBatch(pattern,new KeyCounter[]{unit},1024)==0
                    &&unit.get(LOG)==1,"Thunderbolt accepts without mutating template");
            unit.set(LOG,2);
            h.assertTrue(api.pushBatch(pattern,new KeyCounter[]{unit},64)==64&&unit.get(LOG)==2,"Invalid unit returns all copies");
            return 1024;
        }
    }
}
