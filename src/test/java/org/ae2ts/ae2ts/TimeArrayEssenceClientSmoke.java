package org.ae2ts.ae2ts;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.networking.crafting.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import appeng.crafting.CraftingPlan;
import appeng.me.service.CraftingService;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.crafting.*;
import org.ae2ts.ae2ts.crafting.amount.*;
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class TimeArrayEssenceClientSmoke {
    private static final BlockPos O=new BlockPos(0,180,0);
    private static boolean started,done;
    private static int stage,frames,testStage;
    private static long deadline,ready;
    private static CompletableFuture<Void> work;
    private static CraftingService service;
    private static IPatternDetails master,normal;
    private static java.util.concurrent.Future<? extends ICraftingPlan> calculated;
    private static final KeyCounter stored=new KeyCounter();
    private static AEItemKey key(String id){return AEItemKey.of(BuiltInRegistries.ITEM.get(ResourceLocation.parse("mysticalagriculture:"+id)));}
    private static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    private static AccessPortBlockEntity port(ServerPlayer p){return (AccessPortBlockEntity)p.level().getBlockEntity(O);}
    private static void server(java.util.function.Consumer<ServerPlayer> action){
        var mc=Minecraft.getInstance();var uuid=mc.player.getUUID();work=new CompletableFuture<>();
        mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(uuid));work.complete(null);}catch(Throwable e){work.completeExceptionally(e);}});
    }
    private static void capacities(ServerPlayer p,int core,int mem,int parallel){
        var level=p.serverLevel();level.setBlock(TimeCoreAssembly.center(O),TimeCoreAssembly.CORES.get(core).block().get().defaultBlockState(),2);
        var cells=TimeCubeUnitControl.cells(O);
        for(int i=0;i<20;i++)level.setBlock(cells.get(i),(i<mem?TimeUnitRegistration.MEMORY:i<mem+parallel?TimeUnitRegistration.PARALLEL:TimeUnitRegistration.MEMORY).block().get().defaultBlockState(),2);
        var port=port(p);port.refreshCubeAnimation();port.craftingCpu().refresh();
    }
    private static void setup(ServerPlayer p){
        var level=p.serverLevel();p.closeContainer();p.setInvulnerable(true);p.setNoGravity(true);p.teleportTo(.5,182,-3.5);
        level.removeBlock(O.east(),false);level.removeBlock(O,false);
        for(var c:RecursiveTimeEntropyBlueprint.cells())level.getChunkAt(O.offset(c.offset()));
        level.setBlock(O,AccessPortRegistration.TIME_CUBE.block().get().defaultBlockState(),2);
        for(var c:RecursiveTimeEntropyBlueprint.cells())level.setBlock(O.offset(c.offset()),c.block().defaultBlockState(),2);
        var center=TimeCoreAssembly.center(O);
        for(int x=-3;x<=3;x++)for(int y=-3;y<=3;y++)for(int z=-3;z<=3;z++){
            var block=TimeCubeAssembly.enclosureBlock(x,y,z);
            if(block==null)block=Math.abs(x)+Math.abs(y)+Math.abs(z)==1?TimeUnitRegistration.ENTROPY_REDUCTION.block().get():Blocks.AIR;
            level.setBlock(center.offset(x,y,z),block.defaultBlockState(),2);
        }
        capacities(p,0,1,1);
        level.setBlock(O.east(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        ready=level.getGameTime()+200;
    }

    @SuppressWarnings("unchecked")
    private static IPatternDetails pattern(ServerPlayer p,String input,String output,ItemStack crystal,int slot){
        var grid=new ItemStack[9];Arrays.fill(grid,ItemStack.EMPTY);
        for(int i:new int[]{1,3,5,7})grid[i]=key(input).toStack();grid[4]=crystal.copy();
        var holder=(RecipeHolder<CraftingRecipe>)(Object)p.level().getRecipeManager().byKey(ResourceLocation.parse("mysticalagriculture:"+output)).orElseThrow();
        var encoded=PatternDetailsHelper.encodeCraftingPattern(holder,grid,key(output).toStack(),true,false);
        var provider=(appeng.blockentity.crafting.PatternProviderBlockEntity)p.level().getBlockEntity(O.west());
        provider.getLogic().getPatternInv().setItemDirect(slot,encoded);provider.getLogic().updatePatterns();
        return PatternDetailsHelper.decodePattern(encoded,p.level());
    }
    private static CraftingPlan plan(IPatternDetails pattern,long n,AEItemKey crystal){
        var used=new KeyCounter();used.add(key("inferium_essence"),4*n);used.add(crystal,1);
        return new CraftingPlan(new GenericStack(key("prudentium_essence"),n),64,false,false,used,new KeyCounter(),new KeyCounter(),Map.of(pattern,n));
    }
    private static void test(ServerPlayer p){
        var port=port(p);var level=p.serverLevel();var pool=port.craftingCpu();
        var inferium=key("inferium_essence");var prudentium=key("prudentium_essence");var crystal=key("master_infusion_crystal");
        switch(testStage){
        case 1 -> {
            check(port.deviceOnline(),"Port offline");service=(CraftingService)port.mainNode().getGrid().getCraftingService();
            level.setBlock(O.west(),AEBlocks.PATTERN_PROVIDER.block().defaultBlockState(),3);
            level.setBlock(O.west(2),AEBlocks.MOLECULAR_ASSEMBLER.block().defaultBlockState(),3);
            stored.add(inferium,100000);stored.add(crystal,1);
            MEStorage storage=new MEStorage(){
                public Component getDescription(){return Component.literal("Essence regression inventory");}
                public long insert(AEKey k,long n,Actionable a,IActionSource src){if(a==Actionable.MODULATE)stored.add(k,n);return n;}
                public long extract(AEKey k,long n,Actionable a,IActionSource src){long taken=Math.min(n,stored.get(k));if(a==Actionable.MODULATE)stored.remove(k,taken);return taken;}
                public void getAvailableStacks(KeyCounter out){out.addAll(stored);}
            };
            port.mainNode().getGrid().getStorageService().addGlobalStorageProvider(m->m.mount(storage));ready=level.getGameTime()+100;
        }
        case 2 -> {
            master=pattern(p,"inferium_essence","prudentium_essence",crystal.toStack(),0);
            check(TimeArrayEssenceCrafting.prepare(master,new appeng.crafting.inv.ListCraftingInventory(k->{}),level)==null,"No materials accepted");
            ready=level.getGameTime()+20;
        }
        case 3 -> {
            check(TimeArrayEssenceCrafting.route(master,service),"Real provider/assembler route missing");
            var provider=(appeng.blockentity.crafting.PatternProviderBlockEntity)level.getBlockEntity(O.west());
            provider.getLogic().getConfigManager().putSetting(appeng.api.config.Settings.LOCK_CRAFTING_MODE,appeng.api.config.LockCraftingMode.LOCK_WHILE_LOW);
            check(!TimeArrayEssenceCrafting.route(master,service),"Locked provider accepted");
            provider.getLogic().getConfigManager().putSetting(appeng.api.config.Settings.LOCK_CRAFTING_MODE,appeng.api.config.LockCraftingMode.NONE);
            var scratch=new appeng.crafting.inv.ListCraftingInventory(k->{});scratch.insert(inferium,4,Actionable.MODULATE);
            check(TimeArrayEssenceCrafting.prepare(master,scratch,level)==null,"Missing crystal accepted");
            scratch.insert(crystal,1,Actionable.MODULATE);var step=TimeArrayEssenceCrafting.prepare(master,scratch,level);
            check(step!=null&&scratch.list.get(inferium)==4&&scratch.list.get(crystal)==1,"Preparation modified source");
            appeng.api.networking.energy.IEnergyService emptyEnergy=(appeng.api.networking.energy.IEnergyService)java.lang.reflect.Proxy.newProxyInstance(TimeArrayEssenceClientSmoke.class.getClassLoader(),new Class[]{appeng.api.networking.energy.IEnergyService.class},(o,m,a)->m.getReturnType()==double.class?0.0:null);
            check(!TimeArrayEssenceCrafting.pay(step,emptyEnergy),"Empty energy accepted");
            check(service.submitJob(plan(master,2048,crystal),null,pool.cluster,false,IActionSource.empty()).successful(),"Master submit failed");
            var child=pool.tasks().getLast();
            int n=child.cluster.craftingLogic.executeCrafting(100000,service,port.mainNode().getGrid().getEnergyService(),level);
            check(n==1024,"One crystal should execute1024 operations per shared window, actual="+n);
            check(child.cluster.craftingLogic.getInventory().list.get(crystal)==1,"Master crystal lost/duplicated");
            check(child.operationBudget()==0,"Shortcut escaped shared budget");
            check(child.cluster.craftingLogic.executeCrafting(100000,service,port.mainNode().getGrid().getEnergyService(),level)==0,"Second call exceeded budget");
            ready=level.getGameTime()+40;
        }
        case 4 -> {
            pool.refresh();check(pool.tasks().isEmpty(),"Master job stuck");
            check(stored.get(prudentium)==2048&&stored.get(inferium)==100000-8192&&stored.get(crystal)==1,"Master material conservation failed");
            var weak=key("infusion_crystal").toStack();weak.setDamageValue(weak.getMaxDamage()-1);
            normal=pattern(p,"inferium_essence","prudentium_essence",weak,1);
            // Follow the loaded recipe repeatedly to establish the exact durability/break behavior.
            var inv=new appeng.crafting.inv.ListCraftingInventory(k->{});inv.insert(inferium,40,Actionable.MODULATE);inv.insert(AEItemKey.of(weak),1,Actionable.MODULATE);
            int uses=0;for(;uses<10;uses++){
                var step=TimeArrayEssenceCrafting.prepare(normal,inv,level);if(step==null)break;
                for(var in:step.inputs())inv.extract(in.getKey(),in.getLongValue(),Actionable.MODULATE);
                for(var out:step.returns())inv.insert(out.getKey(),out.getLongValue(),Actionable.MODULATE);
            }
            check(uses>0&&uses<10,"Normal crystal durability never broke: "+uses);
            stored.add(AEItemKey.of(weak),1);
            check(service.submitJob(plan(normal,10,AEItemKey.of(weak)),null,pool.cluster,false,IActionSource.empty()).successful(),"Normal crystal submit failed");
            var child=pool.tasks().getLast();
            int actual=TimeArrayEssenceCrafting.execute(child.cluster.craftingLogic,1000,service,port.mainNode().getGrid().getEnergyService(),level);
            check(actual==uses,"Real normal crystal uses mismatch "+actual+"/"+uses);
            check(child.cluster.craftingLogic.getInventory().list.get(inferium)==40-4*uses,"Durability consumed extra essence");
            child.cluster.cancelJob();child.cluster.craftingLogic.storeItems();pool.refresh();
            check(stored.get(prudentium)==2048+uses&&stored.get(inferium)==100000-8192-4*uses,"Durability/cancel conservation");
            ready=level.getGameTime()+20;
        }
        case 5 -> {
            var exact=new ExactCraftingPlan(prudentium,ExactCount.of(1500),ExactCount.of(128),Map.of(inferium,ExactCount.of(6000),crystal,ExactCount.of(1)),Map.of(),Map.of(),Map.of(master,ExactCount.of(1500)),Map.of(),false);
            check(ExactCpuJob.submit(pool.cluster,port.mainNode().getGrid(),exact,IActionSource.empty()).successful(),"Exact essence submit failed");
            var child=pool.tasks().getLast();var job=ExactCpuJob.get(child.cluster);job.tick(child.cluster.craftingLogic);
            check(job.remaining.compareTo(ExactCount.of(476))==0,"Exact loop failed full1024 budget: "+job.remaining);
            check(child.operationBudget()==0,"Exact shortcut budget escaped");ready=level.getGameTime()+40;
        }
        case 6 -> {
            pool.refresh();check(pool.tasks().isEmpty(),"Exact essence job stuck");
            check(stored.get(crystal)==1&&stored.get(prudentium)>=3549,"Exact crystal/output lost");
            var tertiary=pattern(p,"prudentium_essence","tertium_essence",crystal.toStack(),2);
            var imperium=pattern(p,"tertium_essence","imperium_essence",crystal.toStack(),3);
            var supreme=pattern(p,"imperium_essence","supremium_essence",crystal.toStack(),4);
            var used=new KeyCounter();used.add(inferium,256);used.add(crystal,1);
            var chain=new CraftingPlan(new GenericStack(key("supremium_essence"),1),128,false,false,used,new KeyCounter(),new KeyCounter(),Map.of(master,64L,tertiary,16L,imperium,4L,supreme,1L));
            check(service.submitJob(chain,null,pool.cluster,false,IActionSource.empty()).successful(),"Chain submit failed");ready=level.getGameTime()+60;
        }
        case 7 -> {
            pool.refresh();check(pool.tasks().isEmpty()&&stored.get(key("supremium_essence"))==1&&stored.get(crystal)==1,"Four-tier single crystal chain stuck/lost catalyst");
            var provider=(appeng.blockentity.crafting.PatternProviderBlockEntity)level.getBlockEntity(O.west());
            provider.getLogic().getPatternInv().setItemDirect(1,ItemStack.EMPTY);provider.getLogic().updatePatterns();ready=level.getGameTime()+20;
        }
        case 8 -> {calculated=service.beginCraftingCalculation(level,new ICraftingSimulationRequester(){
                public IActionSource getActionSource(){return new appeng.me.helpers.MachineSource(port);}
                public appeng.api.networking.IGridNode getGridNode(){return port.mainNode().getNode();}
            },prudentium,512,CalculationStrategy.REPORT_MISSING_ITEMS);ready=level.getGameTime()+40;}
        case 9 -> {
            check(calculated.isDone(),"Real planner incomplete");
            try{var plan=calculated.get();var diagnostic=new StringBuilder();for(var entry:plan.missingItems())diagnostic.append(entry.getKey()).append(":").append(entry.getLongValue()).append(";");check(!plan.simulation(),"Real planner could not reuse crystal: "+diagnostic+";storage="+stored.get(crystal)+"/"+stored.get(inferium));
                check(service.submitJob(plan,null,pool.cluster,false,IActionSource.empty()).successful(),"Real calculated plan rejected");
            }catch(Exception e){throw new IllegalStateException(e);}ready=level.getGameTime()+40;
        }
        case 10 -> {pool.refresh();check(pool.tasks().isEmpty()&&stored.get(crystal)==1,"Real planner job stuck/crystal lost");}
        }
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.timeArrayEssenceSmoke"))return;
        var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        if(!started&&mc.getOverlay()==null&&(mc.screen!=null||mc.level==null)){started=true;deadline=System.nanoTime()+360_000_000_000L;mc.createWorldOpenFlows().openWorld("ArrayJeiSmoke",mc::stop);}
        if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
        try{
            check(System.nanoTime()<deadline,"Timeout stage "+stage);
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<20)return;
            if(stage==0){if(mc.screen!=null)return;stage=1;server(TimeArrayEssenceClientSmoke::setup);return;}
            if(mc.level.getGameTime()<ready)return;
            if(stage>=11){Files.writeString(Path.of("array-essence-result.txt"),"PASSED: real Mystical Agriculture crafting recipes and actual AE provider/assembler; single master crystal1024 operations per shared window; repeated calls cannot exceed budget;2048 products conserved; ordinary crystal actual durability/break and cancellation refund; exact1500 order uses full1024 budget; all four essence tiers share one crystal without duplication.");done=true;mc.stop();return;}
            testStage=stage;server(TimeArrayEssenceClientSmoke::test);stage++;
        }catch(Throwable t){t.printStackTrace();Files.writeString(Path.of("array-essence-result.txt"),"FAILED stage "+stage+": "+t);done=true;mc.stop();}
    }
}
