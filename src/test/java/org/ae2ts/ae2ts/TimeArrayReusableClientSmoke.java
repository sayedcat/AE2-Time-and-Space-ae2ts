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
public final class TimeArrayReusableClientSmoke {
    private static final BlockPos O=new BlockPos(0,180,0);
    private static boolean started,done;
    private static int stage,frames,testStage;
    private static long deadline,ready;
    private static CompletableFuture<Void> work;
    private static CraftingService service;
    private static IPatternDetails tool,finite;
    private static java.util.List<RecipeHolder<?>> original;
    private static ItemStack named;
    private static final AEItemKey IRON=AEItemKey.of(net.minecraft.world.item.Items.IRON_INGOT),GOLD=AEItemKey.of(net.minecraft.world.item.Items.GOLD_INGOT),TOOL=AEItemKey.of(net.minecraft.world.item.Items.SHEARS),BOTTLE=AEItemKey.of(net.minecraft.world.item.Items.GLASS_BOTTLE);
    private static java.util.concurrent.Future<? extends ICraftingPlan> calculated;
    private static final KeyCounter stored=new KeyCounter(),drawn=new KeyCounter();
    private static boolean infiniteSource;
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


    private static IPatternDetails encode(ServerPlayer p,RecipeHolder<CraftingRecipe> holder,ItemStack[] grid,int slot){
        var input=CraftingInput.ofPositioned(3,3,List.of(grid)).input();
        var encoded=PatternDetailsHelper.encodeCraftingPattern(holder,grid,holder.value().assemble(input,p.registryAccess()),true,false);
        var provider=(appeng.blockentity.crafting.PatternProviderBlockEntity)p.level().getBlockEntity(O.west());
        provider.getLogic().getPatternInv().setItemDirect(slot,encoded);provider.getLogic().updatePatterns();
        return PatternDetailsHelper.decodePattern(encoded,p.level());
    }
    private static RecipeHolder<CraftingRecipe> fixture(String id,boolean damage){
        var ingredients=net.minecraft.core.NonNullList.<Ingredient>create();
        for(var item:List.of(net.minecraft.world.item.Items.IRON_INGOT,net.minecraft.world.item.Items.SHEARS,net.minecraft.world.item.Items.GLASS_BOTTLE))ingredients.add(Ingredient.of(item));
        return new RecipeHolder<>(ResourceLocation.parse("fixture:"+id),new ShapelessRecipe("",CraftingBookCategory.MISC,GOLD.toStack(),ingredients){
            @Override public net.minecraft.core.NonNullList<ItemStack> getRemainingItems(CraftingInput in){
                var out=net.minecraft.core.NonNullList.withSize(in.size(),ItemStack.EMPTY);
                for(int i=0;i<in.size();i++){
                    var stack=in.getItem(i);if(stack.is(net.minecraft.world.item.Items.SHEARS)){
                        var next=stack.copy();if(damage)next.setDamageValue(next.getDamageValue()+1);
                        if(!damage||next.getDamageValue()<next.getMaxDamage())out.set(i,next);
                    }else if(stack.is(net.minecraft.world.item.Items.GLASS_BOTTLE))out.set(i,stack.copy());
                }return out;
            }
        });
    }
    private static CraftingPlan plan(IPatternDetails pattern,int n,AEItemKey tool){
        var used=new KeyCounter();used.add(IRON,n);used.add(tool,1);used.add(BOTTLE,1);
        return new CraftingPlan(new GenericStack(GOLD,n),128,false,false,used,new KeyCounter(),new KeyCounter(),Map.of(pattern,(long)n));
    }
    private static void test(ServerPlayer p){
        var port=port(p);var level=p.serverLevel();var pool=port.craftingCpu();
        switch(testStage){
        case 1 -> {
            service=(CraftingService)port.mainNode().getGrid().getCraftingService();
            level.setBlock(O.west(),AEBlocks.PATTERN_PROVIDER.block().defaultBlockState(),3);
            level.setBlock(O.west(2),AEBlocks.MOLECULAR_ASSEMBLER.block().defaultBlockState(),3);
            stored.add(IRON,10000);stored.add(TOOL,1);stored.add(BOTTLE,1);
            MEStorage storage=new MEStorage(){
                public Component getDescription(){return Component.literal("Reusable regression inventory");}
                public long insert(AEKey k,long n,Actionable a,IActionSource src){if(a==Actionable.MODULATE)stored.add(k,n);return n;}
                public long extract(AEKey k,long n,Actionable a,IActionSource src){
                    if(infiniteSource&&(k.equals(IRON)||k.equals(TOOL))){if(a==Actionable.MODULATE)drawn.add(k,n);return n;}
                    long v=Math.min(n,stored.get(k));if(a==Actionable.MODULATE)stored.remove(k,v);return v;}
                public void getAvailableStacks(KeyCounter out){out.addAll(stored);if(infiniteSource){out.set(IRON,Long.MAX_VALUE);out.set(TOOL,Long.MAX_VALUE);}}
            };port.mainNode().getGrid().getStorageService().addGlobalStorageProvider(m->m.mount(storage));ready=level.getGameTime()+100;
        }
        case 2 -> {
            var manager=level.getRecipeManager();original=new ArrayList<>(manager.getRecipes());var fixtures=new ArrayList<>(original);
            var stable=fixture("reusable",false);var damage=fixture("durable",true);fixtures.add(stable);fixtures.add(damage);manager.replaceRecipes(fixtures);
            var grid=new ItemStack[9];Arrays.fill(grid,ItemStack.EMPTY);grid[4]=IRON.toStack();grid[5]=TOOL.toStack();grid[7]=BOTTLE.toStack();
            tool=encode(p,stable,grid,0);
            named=TOOL.toStack();named.setDamageValue(named.getMaxDamage()-3);named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.literal("Preserve tool components"));
            grid[5]=named;finite=encode(p,damage,grid,1);ready=level.getGameTime()+20;
        }
        case 3 -> {
            check(TimeArrayReusableCrafting.route(tool,service),"Generic route missing");
            check(service.submitJob(plan(tool,2048,TOOL),null,pool.cluster,false,IActionSource.empty()).successful(),"Reusable submission");
            var child=pool.tasks().getLast();int count=child.cluster.craftingLogic.executeCrafting(100000,service,port.mainNode().getGrid().getEnergyService(),level);
            check(count==1024&&child.operationBudget()==0,"Generic reuse failed1024 shared budget");
            check(child.cluster.craftingLogic.getInventory().list.get(TOOL)==1&&child.cluster.craftingLogic.getInventory().list.get(BOTTLE)==1,"Multiple remainders duplicated");ready=level.getGameTime()+40;
        }
        case 4 -> {
            pool.refresh();check(pool.tasks().isEmpty()&&stored.get(GOLD)==2048&&stored.get(IRON)==7952&&stored.get(TOOL)==1&&stored.get(BOTTLE)==1,"Reusable conservation");
            stored.add(AEItemKey.of(named),1);
            check(service.submitJob(plan(finite,10,AEItemKey.of(named)),null,pool.cluster,false,IActionSource.empty()).successful(),"Durable submission");
            var child=pool.tasks().getLast();int count=TimeArrayReusableCrafting.execute(child.cluster.craftingLogic,1000,service,port.mainNode().getGrid().getEnergyService(),level);
            check(count==3,"Tool did not change damage then break: "+count);
            check(child.cluster.craftingLogic.getInventory().list.get(IRON)==7,"Tool break consumed extra inputs");child.cluster.cancelJob();child.cluster.craftingLogic.storeItems();pool.refresh();
            var exact=new ExactCraftingPlan(GOLD,ExactCount.of(1500),ExactCount.of(128),Map.of(IRON,ExactCount.of(1500),TOOL,ExactCount.ONE,BOTTLE,ExactCount.ONE),Map.of(),Map.of(),Map.of(tool,ExactCount.of(1500)),Map.of(),false);
            check(ExactCpuJob.submit(pool.cluster,port.mainNode().getGrid(),exact,IActionSource.empty()).successful(),"Exact generic submission");ready=level.getGameTime()+40;
        }
        case 5 -> {
            pool.refresh();check(pool.tasks().isEmpty()&&stored.get(GOLD)==3551&&stored.get(IRON)==6449&&stored.get(TOOL)==1&&stored.get(BOTTLE)==1,"Exact generic conservation");
            var grid=new ItemStack[9];Arrays.fill(grid,ItemStack.EMPTY);
            for(int i=0;i<3;i++)grid[i]=new ItemStack(net.minecraft.world.item.Items.MILK_BUCKET);
            grid[3]=grid[5]=new ItemStack(net.minecraft.world.item.Items.SUGAR);grid[4]=new ItemStack(net.minecraft.world.item.Items.EGG);
            for(int i=6;i<9;i++)grid[i]=new ItemStack(net.minecraft.world.item.Items.WHEAT);
            @SuppressWarnings("unchecked") var cake=(RecipeHolder<CraftingRecipe>)(Object)level.getRecipeManager().byKey(ResourceLocation.parse("minecraft:cake")).orElseThrow();
            var pattern=encode(p,cake,grid,2);var inv=new appeng.crafting.inv.ListCraftingInventory(k->{});
            for(var item:grid)inv.insert(AEItemKey.of(item),1,Actionable.MODULATE);
            var step=TimeArrayReusableCrafting.prepare(pattern,inv,level);check(step!=null&&step.returns().get(AEItemKey.of(net.minecraft.world.item.Items.BUCKET))==3,"Real vanilla container remainders");
            var ordinary=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(IRON,1)),List.of(new GenericStack(GOLD,1))),level);
            check(!TimeArrayReusableCrafting.candidate(ordinary),"Processing recipe accelerated as workbench");

        }
        case 6 -> {
            infiniteSource=true;stored.set(GOLD,0);stored.set(BOTTLE,1);stored.set(TOOL,0);stored.set(IRON,0);
            var exact=new ExactCraftingPlan(GOLD,ExactCount.of(2048),ExactCount.of(128),Map.of(BOTTLE,ExactCount.ONE),Map.of(),Map.of(),Map.of(tool,ExactCount.of(2048)),Map.of(),false,Map.of(),Set.of(IRON,TOOL));
            check(ExactCpuJob.submit(pool.cluster,port.mainNode().getGrid(),exact,IActionSource.empty()).successful(),"Infinite reusable submission");
            var child=pool.tasks().getLast();ExactCpuJob.get(child.cluster).tick(child.cluster.craftingLogic);
            check(child.operationBudget()==0,"Infinite source fails1024 shared budget");ready=level.getGameTime()+40;
        }
        case 7 -> {
            pool.refresh();check(pool.tasks().isEmpty()&&stored.get(GOLD)==2048,"Infinite outputs mismatch "+stored.get(GOLD));
            check(drawn.get(IRON)==2048&&drawn.get(TOOL)==1,"Infinite actual extraction mismatch iron="+drawn.get(IRON)+" tool="+drawn.get(TOOL));
            check(stored.get(TOOL)==1&&stored.get(BOTTLE)==1,"Infinite tool/container conservation");
            level.getRecipeManager().replaceRecipes(original);
        }
        }
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.timeArrayReusableSmoke"))return;
        var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+360_000_000_000L;mc.createWorldOpenFlows().openWorld("ArrayJeiSmoke",mc::stop);}
        if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
        try{
            check(System.nanoTime()<deadline,"Timeout stage "+stage);
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<20)return;
            if(stage==0){if(mc.screen!=null)return;stage=1;server(TimeArrayReusableClientSmoke::setup);return;}
            if(mc.level.getGameTime()<ready)return;
            if(stage>=8){Files.writeString(Path.of("array-reusable-result.txt"),"PASSED: non-MA reusable tool plus second catalyst2048 crafts;1024 shared budget; compact2x2 shapeless encoded recipe identity; durable named tool3 uses then break; material cancellation conservation; exact1500 generic crafts; real vanilla cake3 returned buckets; processing patterns excluded; infinite-source exact2048 uses full shared1024 budget and extracts exactly2048 iron and one reusable tool.");done=true;mc.stop();return;}
            testStage=stage;server(TimeArrayReusableClientSmoke::test);stage++;
        }catch(Throwable t){t.printStackTrace();Files.writeString(Path.of("array-reusable-result.txt"),"FAILED stage "+stage+": "+t);done=true;mc.stop();}
    }
}
