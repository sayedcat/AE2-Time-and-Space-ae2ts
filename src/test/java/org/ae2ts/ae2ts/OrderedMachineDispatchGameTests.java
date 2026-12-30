package org.ae2ts.ae2ts;

import java.util.*;
import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.networking.crafting.ICraftingCPU;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.crafting.*;
import org.ae2ts.ae2ts.crafting.amount.*;
import org.ae2ts.ae2ts.factory.*;
import org.ae2ts.ae2ts.hollow.*;
import org.ae2ts.ae2ts.machine.BatchRecipe;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class OrderedMachineDispatchGameTests {
    private static final AEItemKey IRON=AEItemKey.of(Items.IRON_INGOT),COPPER=AEItemKey.of(Items.COPPER_INGOT),
            GOLD=AEItemKey.of(Items.GOLD_INGOT),DIAMOND=AEItemKey.of(Items.DIAMOND),
            REDSTONE=AEItemKey.of(Items.REDSTONE),EMERALD=AEItemKey.of(Items.EMERALD);
    private static ItemStack encoded(AEItemKey out,AEItemKey... inputs){
        return PatternDetailsHelper.encodeProcessingPattern(Arrays.stream(inputs).map(k->new GenericStack(k,1)).toList(),List.of(new GenericStack(out,1)));
    }
    private static IPatternDetails pattern(GameTestHelper h,AEItemKey out,AEItemKey... inputs){return PatternDetailsHelper.decodePattern(encoded(out,inputs),h.getLevel());}
    private static RecipeHolder<?> recipe(String id,Item output,Item... inputs){
        return recipe(id,"injector",output,inputs);
    }
    private static RecipeHolder<?> recipe(String id,String machine,Item output,Item... inputs){
        var in=Arrays.stream(inputs).map(i->new GenericStack(AEItemKey.of(i),1)).toList();
        var out=List.of(new GenericStack(AEItemKey.of(output),1));
        Object recipe=switch(machine){
            case "factory"->new FactoryRecipe(in,out,3,1);
            case "hollow"->new HollowRecipe(in,out,3,1);
            default->new BatchRecipe(machine,Arrays.stream(inputs).map(i->new BatchRecipe.Input(Ingredient.of(i),1)).toList(),new ItemStack(output),3,1,1);
        };
        return new RecipeHolder<>(ResourceLocation.parse("ordered_machine:"+id),(net.minecraft.world.item.crafting.Recipe<?>)recipe);
    }
    @GameTest(template="empty",batch="native_recipe_reload",timeoutTicks=40)
    public static void nativeFinalRecipeRefreshesBeforeExternalIndex(GameTestHelper h){
        var level=h.getLevel();
        var manager=level.getRecipeManager();
        var original=new ArrayList<RecipeHolder<?>>(manager.getRecipes());
        var old=pattern(h,EMERALD,IRON);
        var updated=pattern(h,EMERALD,COPPER);
        try{
            var recipes=new ArrayList<>(original);
            recipes.add(recipe("refresh","factory",Items.EMERALD,Items.IRON_INGOT));
            manager.replaceRecipes(recipes);
            h.assertTrue(ServerInstantRecipes.match(level,old).kind()==ServerInstantRecipes.Kind.INTERNAL,
                    "Native positive does not wait for unrelated external recipes");
            recipes.set(recipes.size()-1,recipe("refresh","factory",Items.EMERALD,Items.COPPER_INGOT));
            manager.replaceRecipes(recipes);
            h.assertTrue(ServerInstantRecipes.match(level,old).kind()==ServerInstantRecipes.Kind.BUILDING,
                    "Changed inputs invalidate the old match without assuming an external miss");
            h.assertTrue(ServerInstantRecipes.match(level,updated).kind()==ServerInstantRecipes.Kind.INTERNAL,
                    "Same recipe ID now requires copper");
        }finally{manager.replaceRecipes(original);}
        h.succeed();
    }
    @GameTest(template="hollow_empty",batch="ordered_cursor",timeoutTicks=30)
    public static void cursorCompressionDependenciesAndReservations(GameTestHelper h){
        var a=pattern(h,GOLD,IRON);var b=pattern(h,REDSTONE,GOLD);var c=pattern(h,DIAMOND,COPPER);
        var shared=pattern(h,DIAMOND,IRON);var reverse=pattern(h,IRON,GOLD);
        var checker=new OrderedMachineDispatch();
        var steps=List.of(ExactSchedule.step(a,ExactCount.of(4096)),ExactSchedule.step(b,ExactCount.of(4096)),ExactSchedule.step(c,ExactCount.of(4096)));
        h.assertTrue(checker.reservations(steps,1)==null,"A consumer cannot overtake its producer");
        h.assertTrue(checker.reservations(steps,2).get(IRON) .compareTo(ExactCount.of(4096))==0,"Independent branch reserves all skipped inputs");
        h.assertTrue(checker.reservations(List.of(steps.getFirst(),ExactSchedule.step(shared,ExactCount.ONE)),1).get(IRON) .compareTo(ExactCount.of(4096))==0,"Shared consumable belongs to earlier work first");
        h.assertTrue(checker.reservations(List.of(steps.getFirst(),ExactSchedule.step(reverse,ExactCount.ONE)),1)==null,"Cycle seed and reverse dependency cannot overtake");
        var cursor=new ExactSchedule.Cursor(List.of(ExactSchedule.repeat(steps,ExactCount.of(java.math.BigInteger.TEN.pow(100)))));
        h.assertTrue(cursor.window(999).size()==64,"Lookahead remains bounded for huge repeated witnesses");
        cursor.dispatched(2,ExactCount.of(2048));
        var saved=cursor.save(h.getLevel().registryAccess());
        h.assertTrue(saved.toString().length()<100000,"Huge repeated tail remains compressed");
        var copy=ExactSchedule.Cursor.load(saved,h.getLevel().registryAccess(),h.getLevel());
        h.assertTrue(copy.window(64).get(2).count() .compareTo(ExactCount.of(2048))==0,"Non-head progress survives NBT");
        copy.dispatched(ExactCount.of(4096));h.assertTrue(copy.pattern().equals(b),"Head advances without replaying completed later work");
        var legacy=new ExactSchedule.Cursor(steps).save(h.getLevel().registryAccess());legacy.remove("pending");
        h.assertTrue(ExactSchedule.Cursor.load(legacy,h.getLevel().registryAccess(),h.getLevel()).pattern().equals(a),"Legacy frame-only saves still load");
        h.succeed();
    }
    @GameTest(template="hollow_empty",batch="ordered_hollow_wheel",timeoutTicks=300)
    public static void hollowWheelBranches(GameTestHelper h){run(h,true,false,0);}
    @GameTest(template="hollow_empty",batch="ordered_factory_wheel",timeoutTicks=300)
    public static void factoryWheelBranches(GameTestHelper h){run(h,false,false,0);}
    @GameTest(template="hollow_empty",batch="ordered_hollow_array",timeoutTicks=450)
    public static void hollowArrayImmediate(GameTestHelper h){run(h,true,true,0);}
    @GameTest(template="hollow_empty",batch="ordered_factory_array",timeoutTicks=450)
    public static void factoryArrayImmediate(GameTestHelper h){run(h,false,true,0);}
    @GameTest(template="hollow_empty",batch="ordered_hollow_native",timeoutTicks=450)
    public static void hollowArrayNative(GameTestHelper h){run(h,true,true,3);}
    @GameTest(template="hollow_empty",batch="ordered_factory_native",timeoutTicks=450)
    public static void factoryArrayNative(GameTestHelper h){run(h,false,true,3);}
    @GameTest(template="hollow_empty",batch="ordered_hollow_budget",timeoutTicks=300)
    public static void hollowWheelBudgetAndCancel(GameTestHelper h){run(h,true,false,1);}
    @GameTest(template="hollow_empty",batch="ordered_factory_budget",timeoutTicks=300)
    public static void factoryWheelBudgetAndCancel(GameTestHelper h){run(h,false,false,1);}
    @GameTest(template="hollow_empty",batch="ordered_hollow_live",timeoutTicks=300)
    public static void hollowLiveSourceDisappears(GameTestHelper h){run(h,true,false,2);}
    @GameTest(template="hollow_empty",batch="ordered_factory_live",timeoutTicks=300)
    public static void factoryLiveSourceDisappears(GameTestHelper h){run(h,false,false,2);}

    private static int fixtureIndex;
    static void run(GameTestHelper h,boolean hollow,boolean array,int mode){
        var level=h.getLevel();var origin=h.absolutePos(new BlockPos(2048+(fixtureIndex++)*512,3,2048));
        // Keep the controller inside the ticking area during bulk generation. The outer
        // row can have blocks and an active AE node before its entities are loaded.
        level.setChunkForced(origin.getX()>>4,origin.getZ()>>4,true);
        int front=hollow?Math.min(-32,HollowBlueprint.open().minDepth()):-32;
        for(int x=(origin.getX()-70)>>4;x<=(origin.getX()+70)>>4;x++)
            for(int z=(origin.getZ()+front)>>4;z<=(origin.getZ()+220)>>4;z++){level.setChunkForced(x,z,true);level.getChunk(x,z);}
        level.removeBlock(origin,false);
        if(hollow)for(var cell:HollowStructure.cells())level.setBlock(cell.at(origin,Direction.NORTH),cell.block().defaultBlockState(),3);
        else for(var cell:FactoryStructure.cells())level.setBlock(cell.at(origin,Direction.NORTH),cell.block().defaultBlockState(),3);
        var machine=level.getBlockEntity(origin);
        var provider=hollow?((HollowBlockEntity)machine).provider():((FactoryBlockEntity)machine).provider();
        level.setBlock(provider.getBlockPos().north(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        var encoded=List.of(encoded(GOLD,IRON),encoded(REDSTONE,GOLD),encoded(DIAMOND,COPPER),encoded(EMERALD,REDSTONE,DIAMOND));
        for(int i=0;i<encoded.size();i++)provider.getLogic().getPatternInv().setItemDirect(i,encoded.get(i));
        var recipes=new ArrayList<RecipeHolder<?>>(level.getRecipeManager().getRecipes());
        recipes.removeIf(r->Set.of("ordered_machine","tianshu_cube","direct_fixture","final_audit").contains(r.id().getNamespace()));
                // Use native tier-4/5 recipes for the immediate array cases. Their
                // one-copy machine batch makes the accelerated multi-batch path
                // observable without changing the production rules.
                String machineTier=array&&mode!=3&&mode!=7?(hollow?"hollow":"factory"):"injector";
                recipes.add(recipe("a",machineTier,Items.GOLD_INGOT,Items.IRON_INGOT));recipes.add(recipe("b",machineTier,Items.REDSTONE,Items.GOLD_INGOT));
                recipes.add(recipe("c",machineTier,Items.DIAMOND,Items.COPPER_INGOT));recipes.add(recipe("d",machineTier,Items.EMERALD,Items.REDSTONE,Items.DIAMOND));
        level.getRecipeManager().replaceRecipes(recipes);provider.getLogic().updatePatterns();
        AccessPortBlockEntity port;
        if(array){
            var pos=origin.offset(0,120,150);level.removeBlock(pos,false);
            level.setBlock(pos,AccessPortRegistration.TIME_CUBE.block().get().defaultBlockState(),3);
            port=(AccessPortBlockEntity)level.getBlockEntity(pos);var player=GameTestPlayers.create(h);
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);player.setPos(pos.getCenter());
            h.assertTrue(RecursiveTimeEntropyArrayStructure.tryBuild(player,port),"Current 19584-block array built");player.discard();
            level.setBlock(RecursiveTimeEntropyBlueprint.rear(port),TimeCoreRegistration.REVERSAL.block().get().defaultBlockState(),3);
            port.modules.setItem(0,new ItemStack(TimeUnitRegistration.MEMORY.item().get(),12));
            port.modules.setItem(1,new ItemStack(TimeUnitRegistration.PARALLEL.item().get(),10));
            port.modules.setItem(2,new ItemStack(AeUnitRegistration.INSTANT_EXECUTION.item().get(),4));
            port.modules.setItem(3,new ItemStack(TimeUnitRegistration.ENTROPY_REDUCTION.item().get(),50));
            port.setSwitchedOn(true);h.assertTrue(port.refreshCubeAnimation(),"Current reversal array forms with four instant units");
        }else port=null;
        h.runAtTickTime(80,()->{
            h.assertTrue(level.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(origin)),
                    "Machine chunk must tick before starting the order");
            var fixture=array?null:AddonFeedingGameTests.pool(h,"wheel",origin,provider);
            if(array){appeng.api.networking.GridHelper.createConnection(port.mainNode().getNode(),provider.getMainNode().getNode());port.craftingCpu().refresh();}
            else MachineReflection.call(fixture.pool(),"reconfigure",1_048_576L,65535,mode==1?16L:Long.MAX_VALUE,mode!=1);
            var grid=provider.getMainNode().getGrid();var stock=new KeyCounter();stock.set(IRON,4196);stock.set(COPPER,4196);var time=new org.ae2ts.ae2ts.storage.TimeStorageCellInventory(ModItem.TIME_STORAGE_CELL_1K.toStack(),null);
            grid.getStorageService().addGlobalStorageProvider(m->m.mount(time));
            if(!array)time.insert(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE,20000,Actionable.MODULATE,IActionSource.empty());
            boolean[] live={mode==2};
            grid.getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Ordered branch stock");}
                public long extract(AEKey key,long n,Actionable action,IActionSource source){
                    if(mode==2&&key.equals(IRON)){if(!live[0])return 0;return action==Actionable.SIMULATE?n:Math.min(128,n);}
                    long accepted=Math.min(n,stock.get(key));if(action==Actionable.MODULATE)stock.remove(key,accepted);return accepted;
                }
                public long insert(AEKey key,long n,Actionable action,IActionSource source){if(action==Actionable.MODULATE)stock.add(key,n);return n;}
                public void getAvailableStacks(KeyCounter out){out.addAll(stock);if(live[0])out.set(IRON,Long.MAX_VALUE);}
            }));provider.getLogic().updatePatterns();
            h.runAfterDelay(10,()->{
                if(mode==24||mode==25){
                    var intermediate=pattern(h,GOLD,IRON);
                    var definition=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(GOLD,16)),List.of(new GenericStack(DIAMOND,1)));
                    var last=PatternDetailsHelper.decodePattern(definition,level);
                    var localPos=origin.offset(30,0,0);level.setBlock(localPos,AEBlocks.PATTERN_PROVIDER.block().defaultBlockState(),3);
                    var local=(appeng.blockentity.crafting.PatternProviderBlockEntity)level.getBlockEntity(localPos);
                    level.setBlock(localPos.above(),net.minecraft.world.level.block.Blocks.BARREL.defaultBlockState(),3);
                    var barrel=(net.minecraft.world.level.block.entity.BarrelBlockEntity)level.getBlockEntity(localPos.above());
                    local.getLogic().getPatternInv().setItemDirect(0,definition);local.getLogic().updatePatterns();
                    if(mode==25){var updated=new ArrayList<RecipeHolder<?>>(level.getRecipeManager().getRecipes());updated.add(new RecipeHolder<>(ResourceLocation.parse("final_audit:valid"),new BatchRecipe("assembly",List.of(new BatchRecipe.Input(Ingredient.of(Items.GOLD_INGOT),16)),new ItemStack(Items.DIAMOND),1,0,0)));level.getRecipeManager().replaceRecipes(updated);}
                    h.runAfterDelay(10,()->{
                        appeng.api.networking.GridHelper.createConnection(provider.getMainNode().getNode(),local.getMainNode().getNode());
                        var tasks=new LinkedHashMap<IPatternDetails,ExactCount>();tasks.put(intermediate,ExactCount.of(16));tasks.put(last,ExactCount.ONE);
                        var plan=new ExactCraftingPlan(DIAMOND,ExactCount.ONE,ExactCount.of(1024),Map.of(IRON,ExactCount.of(16)),Map.of(),Map.of(),tasks,Map.of(),false);
                        h.assertTrue(port.craftingCpu().submitExact(grid,plan,IActionSource.empty(),null).successful(),"Final audit chain admitted");
                        var cpu=port.craftingCpu().tasks().getFirst().cluster;var logic=cpu.craftingLogic;
                        ((ImmediateExecutionBridge)logic).ae2ts$requestImmediateExecution();ImmediateExecution.start(logic,List.of(DIAMOND,GOLD,IRON));ImmediateExecution.tick(logic);
                        h.succeedWhen(()->{
                            if(mode==25){h.assertFalse(cpu.isBusy(),"Real final recipe still instantly completes");h.assertTrue(stock.get(DIAMOND)==1&&barrel.isEmpty(),"Verified final result produced without physical dispatch");}
                            else{
                                h.assertTrue(barrel.getItem(0).is(Items.GOLD_INGOT)&&barrel.getItem(0).getCount()==16,"Unchecked intermediate instant completes, all 16 items physically dispatched for invalid final step");
                                var job=ExactCpuJob.get(logic);h.assertTrue(job!=null&&job.waiting.getOrDefault(DIAMOND,ExactCount.ZERO).compareTo(ExactCount.ONE)==0,"Invalid final waits for real result");
                                h.assertTrue(stock.get(DIAMOND)==0&&job.inventory.getOrDefault(DIAMOND,ExactCount.ZERO).isZero(),"No CPU fabricated final result");
                                var saved=new net.minecraft.nbt.CompoundTag();cpu.writeToNBT(saved,level.registryAccess());cpu.readFromNBT(saved,level.registryAccess());ImmediateExecution.tick(logic);
                                h.assertTrue(barrel.getItem(0).getCount()==16,"Save/load does not dispatch twice or recall rejected final work");
                                cpu.cancelJob();MachineReflection.call(logic,"storeItems");h.assertTrue(stock.get(GOLD)==0&&barrel.getItem(0).getCount()==16,"Cancel does not refund already physically dispatched items");
                            }
                            h.assertTrue(stock.get(IRON)==4180,"Exactly 16 intermediate source inputs consumed");port.setSwitchedOn(false);
                        });
                    });return;
                }
                if(mode>=16&&mode<=23){
                    var verifiedRecipes=new ArrayList<RecipeHolder<?>>(level.getRecipeManager().getRecipes());
                    verifiedRecipes.add(new RecipeHolder<>(ResourceLocation.parse("direct_fixture:final"),new BatchRecipe("assembly",List.of(new BatchRecipe.Input(Ingredient.of(Items.IRON_INGOT),1)),new ItemStack(Items.DIAMOND),1,0,0)));
                    level.getRecipeManager().replaceRecipes(verifiedRecipes);
                    var direct=pattern(h,DIAMOND,IRON);
                    var plan=new ExactCraftingPlan(DIAMOND,ExactCount.of(100),ExactCount.of(1024),Map.of(IRON,ExactCount.of(100)),Map.of(),Map.of(),Map.of(direct,ExactCount.of(100)),Map.of(),false);
                    h.assertTrue(port.craftingCpu().submitExact(grid,plan,IActionSource.empty(),null).successful(),"Direct pattern order admitted");
                    var cpu=port.craftingCpu().tasks().getFirst().cluster;var logic=cpu.craftingLogic;var job=ExactCpuJob.get(logic);
                    if(mode==17){job.inventory.remove(IRON);stock.add(IRON,100);}
                    ((ImmediateExecutionBridge)logic).ae2ts$requestImmediateExecution();ImmediateExecution.start(logic,mode>=22?List.of(GOLD,DIAMOND,IRON):List.of(DIAMOND,IRON));
                    ServerInstantRecipes.match(level,direct);
                    for(int i=0;i<500&&ServerInstantRecipes.match(level,direct).kind()==ServerInstantRecipes.Kind.BUILDING;i++)ServerInstantRecipes.tick(new net.neoforged.neoforge.event.tick.ServerTickEvent.Post(()->true,level.getServer()));
                    if(mode==23){
                        var viewer=GameTestPlayers.create(h);var sounds=new ArrayList<Long>();
                        var menu=new appeng.menu.me.crafting.CraftingCPUMenu(appeng.menu.me.crafting.CraftingCPUMenu.TYPE,71,viewer.getInventory(),provider);
                        viewer.containerMenu=menu;MachineReflection.call(menu,"setCPU",cpu);
                        viewer.connection.getConnection().channel().pipeline().addLast(new io.netty.channel.ChannelOutboundHandlerAdapter(){
                            @Override public void write(io.netty.channel.ChannelHandlerContext context,Object message,io.netty.channel.ChannelPromise promise)throws Exception{
                                if(message instanceof net.minecraft.network.protocol.game.ClientboundSoundPacket packet&&packet.getSound().value()==net.minecraft.sounds.SoundEvents.UI_TOAST_IN&&packet.getSource()==net.minecraft.sounds.SoundSource.MASTER)sounds.add(level.getGameTime());
                                super.write(context,message,promise);
                            }
                        });
                        ImmediateExecution.tick(logic);
                        var status=InternalCpuSettlement.status(logic,false);var rows=status.getEntries();
                        h.assertTrue(rows.stream().map(appeng.menu.me.crafting.CraftingStatusEntry::getWhat).toList().equals(List.of(DIAMOND,IRON,GOLD)),"Completed row moves behind pending work and existing material");
                        var next=(ExactStatusEntry)rows.getFirst();var existing=(ExactStatusEntry)rows.get(1);var completed=(ExactStatusEntry)rows.get(2);
                        h.assertTrue(!next.pending.isZero()&&!next.completed,"Next product stays queued until its display turn even if arithmetic already finished");
                        h.assertTrue(!existing.stored.isZero()&&existing.pending.isZero()&&!existing.completed,"Initially owned material stays an existing-material row");
                        h.assertTrue(completed.completed,"Completed product keeps its identity at the tail");
                        var saved=new net.minecraft.nbt.CompoundTag();cpu.writeToNBT(saved,level.registryAccess());cpu.readFromNBT(saved,level.registryAccess());
                        h.assertTrue(InternalCpuSettlement.status(logic,false).getEntries().stream().map(appeng.menu.me.crafting.CraftingStatusEntry::getWhat).toList().equals(List.of(DIAMOND,IRON,GOLD)),"Queue/tail and stored classification survive reload");
                        h.runAfterDelay(15,()->{
                            h.assertFalse(cpu.isBusy(),"Display queue completes");
                            h.assertTrue(sounds.size()==2,"One breath packet per product step, none for existing input: "+sounds);
                            h.assertTrue(sounds.get(1)-sounds.getFirst()>=ImmediateExecution.PRODUCT_INTERVAL_TICKS,"Breaths follow display interval");
                            h.assertTrue(stock.get(DIAMOND)==100&&stock.get(IRON)==4096,"Presentation does not alter direct material conservation");
                            level.getServer().getPlayerList().remove(viewer);port.setSwitchedOn(false);h.succeed();
                        });return;
                    }
                    if(mode==22){
                        var status=InternalCpuSettlement.status(logic,false);
                        h.assertTrue(status.getEntries().stream().map(appeng.menu.me.crafting.CraftingStatusEntry::getWhat).toList().equals(List.of(GOLD,DIAMOND,IRON)),"A click-time row that already left the live ledger retains its original position");
                        var saved=new net.minecraft.nbt.CompoundTag();cpu.writeToNBT(saved,level.registryAccess());cpu.readFromNBT(saved,level.registryAccess());
                        h.assertTrue(InternalCpuSettlement.status(logic,false).getEntries().stream().map(appeng.menu.me.crafting.CraftingStatusEntry::getWhat).toList().equals(List.of(GOLD,DIAMOND,IRON)),"Click-time identities survive CPU save/load");
                        cpu.cancelJob();MachineReflection.call(logic,"storeItems");h.assertTrue(stock.get(GOLD)==0&&stock.get(IRON)==4196,"Retaining a display row never creates materials");port.setSwitchedOn(false);h.succeed();return;
                    }
                    if(mode==18){cpu.cancelJob();MachineReflection.call(logic,"storeItems");h.assertTrue(stock.get(IRON)==4196&&stock.get(DIAMOND)==0,"Cancel before settlement refunds reserved stock exactly once");port.setSwitchedOn(false);h.succeed();return;}
                    if(mode==19){
                        job.inventory.remove(IRON);stock.add(IRON,100);job.infinite.add(IRON);
                        boolean[] available={true};long[] extracted={0},returned={0};
                        grid.getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                            public Component getDescription(){return Component.literal("Short infinite source");}
                            public void getAvailableStacks(KeyCounter out){if(available[0])out.add(IRON,Long.MAX_VALUE);}
                            public long extract(AEKey key,long count,Actionable action,IActionSource source){if(!key.equals(IRON)||!available[0])return 0;if(action==Actionable.SIMULATE)return count;long n=Math.min(count,3);extracted[0]+=n;return n;}
                            public long insert(AEKey key,long count,Actionable action,IActionSource source){if(!key.equals(IRON))return 0;if(action==Actionable.MODULATE)returned[0]+=count;return count;}
                        }));
                        // Empty finite stock so only the lying source can answer the draw.
                        long finite=stock.get(IRON);stock.set(IRON,0);
                        h.assertFalse(ExactImmediate.direct(logic,direct),"Short real draw cannot complete direct pattern");
                        h.assertTrue(job.tasks.get(direct).compareTo(ExactCount.of(100))==0&&job.inventory.getOrDefault(DIAMOND,ExactCount.ZERO).isZero(),"Short draw leaves tasks and output untouched");
                        h.assertTrue(stock.get(IRON)+returned[0]+job.inventory.getOrDefault(IRON,ExactCount.ZERO).asLong().orElse(0)==extracted[0],"Every short-drawn item is refunded");
                        available[0]=false;stock.set(IRON,finite);cpu.cancelJob();port.setSwitchedOn(false);h.succeed();return;
                    }
                    if(mode==20){
                        logic.setJobSuspended(true);ImmediateExecution.tick(logic);
                        h.assertTrue(job.inventory.getOrDefault(DIAMOND,ExactCount.ZERO).isZero()&&job.inventory.get(IRON).compareTo(ExactCount.of(100))==0,"Pause keeps every reserved input unchanged");
                        logic.setJobSuspended(false);
                    }
                    ImmediateExecution.tick(logic);
                    if(mode==21){
                        h.assertTrue(job.inventory.getOrDefault(DIAMOND,ExactCount.ZERO).compareTo(ExactCount.of(100))==0,"Outputs belong to CPU before final display delivery");
                        cpu.cancelJob();MachineReflection.call(logic,"storeItems");
                        h.assertTrue(stock.get(DIAMOND)==100&&stock.get(IRON)==4096,"Cancel after conversion returns results without also refunding inputs");
                        port.setSwitchedOn(false);h.succeed();return;
                    }
                    var saved=new net.minecraft.nbt.CompoundTag();cpu.writeToNBT(saved,level.registryAccess());cpu.readFromNBT(saved,level.registryAccess());
                    h.runAfterDelay(30,()->{
                        if(mode==17){h.assertTrue(cpu.isBusy()&&stock.get(DIAMOND)==0,"Missing CPU inputs pause without drawing unrelated network stock");cpu.cancelJob();}
                        else{h.assertFalse(cpu.isBusy(),"Direct virtual pattern finishes without machine or recipe");h.assertTrue(stock.get(DIAMOND)==100&&stock.get(IRON)==4096,"100 real iron consumed for 100 encoded diamonds once across NBT");}
                        port.setSwitchedOn(false);h.succeed();
                    });return;
                }
                if(mode==15){
                    var holder=level.getRecipeManager().byKey(ResourceLocation.parse("ae2lt:overload_processing/overload_processor")).orElseThrow();
                    org.ae2ts.ae2ts.machine.TierRecipeCatalog.Entry equation;
                    try{var compile=ServerInstantRecipes.class.getDeclaredMethod("compile",net.minecraft.world.level.Level.class,RecipeHolder.class,Map.class);compile.setAccessible(true);equation=(org.ae2ts.ae2ts.machine.TierRecipeCatalog.Entry)compile.invoke(null,level,holder,Map.of());}
                    catch(ReflectiveOperationException error){throw new RuntimeException(error);}
                    h.assertTrue(equation!=null,"Recorded processor equation supported");
                    var localProviderPos=origin.offset(30,0,0);level.setBlock(localProviderPos,AEBlocks.PATTERN_PROVIDER.block().defaultBlockState(),3);
                    var local=(appeng.blockentity.crafting.PatternProviderBlockEntity)level.getBlockEntity(localProviderPos);
                    var input=new ArrayList<GenericStack>();var used=new LinkedHashMap<AEKey,ExactCount>();
                    for(var in:equation.inputs()){var key=in.keys().getFirst();input.add(new GenericStack(key,in.count()));used.merge(key,ExactCount.of(in.count()*1000),ExactCount::add);stock.add(key,in.count()*1000);}
                    for(var fee:equation.fees())stock.add(fee.what(),fee.amount()*1000);
                    var definition=PatternDetailsHelper.encodeProcessingPattern(input,equation.outputs());local.getLogic().getPatternInv().setItemDirect(0,definition);local.getLogic().updatePatterns();
                    h.runAfterDelay(120,()->{
                        appeng.api.networking.GridHelper.createConnection(provider.getMainNode().getNode(),local.getMainNode().getNode());
                        var pattern=PatternDetailsHelper.decodePattern(definition,level);var output=equation.outputs().getFirst();
                        h.assertTrue(ServerInstantRecipes.match(level,pattern).kind()==ServerInstantRecipes.Kind.INTERNAL,"Recorded lightning pattern enters internal path");
                        var plan=new ExactCraftingPlan(output.what(),ExactCount.of(output.amount()*1000),ExactCount.of(1024),used,Map.of(),Map.of(),Map.of(pattern,ExactCount.of(1000)),Map.of(),false);
                        h.assertTrue(port.craftingCpu().submitExact(grid,plan,IActionSource.empty(),null).successful(),"Recorded 1000-copy order admitted");
                        var cpu=port.craftingCpu().tasks().getFirst().cluster;var logic=cpu.craftingLogic;
                        ((ImmediateExecutionBridge)logic).ae2ts$requestImmediateExecution();ImmediateExecution.start(logic,List.of(output.what()));ImmediateExecution.tick(logic);
                        var saved=new net.minecraft.nbt.CompoundTag();cpu.writeToNBT(saved,level.registryAccess());cpu.readFromNBT(saved,level.registryAccess());
                        h.succeedWhen(()->{
                            h.assertFalse(cpu.isBusy(),"1000 recorded lightning recipes complete in CPU with no physical machine");
                            h.assertTrue(stock.get(output.what())==output.amount()*1000,"Exactly 36000 processors delivered once");
                            for(var fee:equation.fees())h.assertTrue(stock.get(fee.what())==0,"All 1000 recipe lightning fees paid exactly once");
                            for(var in:equation.inputs())h.assertTrue(stock.get(in.keys().getFirst())==0,"Recorded recipe materials fully consumed");
                            port.setSwitchedOn(false);
                        });
                    });return;
                }
                if(mode==11||mode==14){
                    var localProviderPos=origin.offset(30,0,0);
                    level.setBlock(localProviderPos,AEBlocks.PATTERN_PROVIDER.block().defaultBlockState(),3);
                    var localProvider=(appeng.blockentity.crafting.PatternProviderBlockEntity)level.getBlockEntity(localProviderPos);
                    var assemblyPos=localProviderPos.above();
                    level.setBlock(assemblyPos,org.ae2ts.ae2ts.assembly.SpacetimeAssemblyRegistration.BLOCK.get().defaultBlockState(),3);
                    var localRecipes=new ArrayList<RecipeHolder<?>>(level.getRecipeManager().getRecipes());
                    localRecipes.add(new RecipeHolder<>(ResourceLocation.parse("ordered_machine:assembly_paid"),new BatchRecipe("assembly",List.of(new BatchRecipe.Input(Ingredient.of(Items.IRON_INGOT),2)),new ItemStack(Items.GOLD_INGOT),200,100,3)));
                    level.getRecipeManager().replaceRecipes(localRecipes);
                    var localDefinition=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(IRON,2)),List.of(new GenericStack(GOLD,1)));
                    localProvider.getLogic().getPatternInv().setItemDirect(0,localDefinition);localProvider.getLogic().updatePatterns();
                    h.runAfterDelay(10,()->{
                        appeng.api.networking.GridHelper.createConnection(provider.getMainNode().getNode(),localProvider.getMainNode().getNode());
                        var localPattern=PatternDetailsHelper.decodePattern(localDefinition,level);
                        var plan=new ExactCraftingPlan(GOLD,ExactCount.of(100),ExactCount.of(1024),Map.of(IRON,ExactCount.of(200)),Map.of(),Map.of(),Map.of(localPattern,ExactCount.of(100)),Map.of(),false);
                        h.assertTrue(port.craftingCpu().submitExact(grid,plan,IActionSource.empty(),null).successful(),"Assembly exact order admitted");
                        var cpu=port.craftingCpu().tasks().getFirst().cluster;var logic=cpu.craftingLogic;
                        h.assertTrue(InternalCpuSettlement.paidPattern(logic,localPattern),"Assembly routes use native tier fee ledger");
                        ((ImmediateExecutionBridge)logic).ae2ts$requestImmediateExecution();ImmediateExecution.start(logic,List.of(GOLD,IRON));ImmediateExecution.tick(logic);
                        var saved=new net.minecraft.nbt.CompoundTag();cpu.writeToNBT(saved,level.registryAccess());cpu.readFromNBT(saved,level.registryAccess());
                        h.runAfterDelay(10,()->{
                            h.assertTrue(stock.get(GOLD)==0,"Missing time does not produce assembly outputs");
                            if(mode==14){cpu.cancelJob();MachineReflection.call(logic,"storeItems");h.assertTrue(stock.get(IRON)==4196&&stock.get(GOLD)==0,"Unpaid server settlement cancellation returns each reserved input once");port.setSwitchedOn(false);h.succeed();return;}
                            time.insert(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE,300,Actionable.MODULATE,IActionSource.empty());
                            h.succeedWhen(()->{
                                h.assertFalse(cpu.isBusy(),"Assembly internal settlement completes after payment");
                                h.assertTrue(stock.get(GOLD)==100&&stock.get(IRON)==3996,"Assembly exact material conservation");
                                h.assertTrue(time.amountMilliBuckets().signum()==0,"Assembly pays all 300 time units once");
                                var local=(org.ae2ts.ae2ts.assembly.SpacetimeAssemblyBlockEntity)level.getBlockEntity(assemblyPos);
                                h.assertTrue(local.inventory().getStackInSlot(0).isEmpty()&&local.inventory().getStackInSlot(9).isEmpty(),"No physical input or duplicate output on assembly machine");
                                port.setSwitchedOn(false);h.succeed();
                            });
                        });
                    });return;
                }
                if(mode==10||mode==12||mode==13){
                    var providerPos=origin.offset(30,1,0);level.setBlock(providerPos,AEBlocks.PATTERN_PROVIDER.block().defaultBlockState(),3);
                    var furnacePos=providerPos.below();level.setBlock(furnacePos,net.minecraft.world.level.block.Blocks.FURNACE.defaultBlockState(),3);
                    var realProvider=(appeng.blockentity.crafting.PatternProviderBlockEntity)level.getBlockEntity(providerPos);
                    var furnace=(net.minecraft.world.level.block.entity.FurnaceBlockEntity)level.getBlockEntity(furnacePos);
                    furnace.setItem(1,new ItemStack(Items.COAL));
                    var raw=AEItemKey.of(Items.RAW_GOLD);stock.set(raw,1);
                    var requestedOutput=mode==12?DIAMOND:GOLD;
                    var nativePattern=pattern(h,requestedOutput,raw);realProvider.getLogic().getPatternInv().setItemDirect(0,nativePattern.getDefinition().toStack());realProvider.getLogic().updatePatterns();
                    h.runAfterDelay(10,()->{
                        appeng.api.networking.GridHelper.createConnection(provider.getMainNode().getNode(),realProvider.getMainNode().getNode());
                        var plan=new ExactCraftingPlan(requestedOutput,ExactCount.ONE,ExactCount.of(1024),Map.of(raw,ExactCount.ONE),Map.of(),Map.of(),Map.of(nativePattern,ExactCount.ONE),Map.of(),false);
                        h.assertTrue(port.craftingCpu().submitExact(grid,plan,IActionSource.empty(),null).successful(),"Native furnace fallback order admitted");
                        var cpu=port.craftingCpu().tasks().getFirst().cluster;var logic=cpu.craftingLogic;
                        h.assertFalse(ImmediateExecution.validInternalProcessing(grid,nativePattern),"Unadapted furnace cannot synthesize output inside CPU");
                        if(mode==13){
                            h.assertTrue(ExactCpuJob.get(logic).dispatch(logic,1)==1,"Owned native order physically handed off before click");
                            h.assertTrue(furnace.getItem(0).is(Items.RAW_GOLD),"Real furnace holds reserved raw input");
                        }
                        ((ImmediateExecutionBridge)logic).ae2ts$requestImmediateExecution();ImmediateExecution.start(logic,List.of(GOLD,raw));ImmediateExecution.tick(logic);
                        h.runAfterDelay(15,()->{
                            if(mode!=12)return;
                            var job=ExactCpuJob.get(logic);h.assertTrue(job!=null&&job.tasks.isEmpty()&&job.waiting.getOrDefault(DIAMOND,ExactCount.ZERO).compareTo(ExactCount.ONE)==0,"Virtual pattern uses actual provider and waits for declared output");
                            h.assertTrue(stock.get(DIAMOND)==0,"No fabricated diamond from virtual pattern");
                            var saved=new net.minecraft.nbt.CompoundTag();cpu.writeToNBT(saved,level.registryAccess());
                            cpu.readFromNBT(saved,level.registryAccess());
                            h.assertTrue(ExactCpuJob.get(logic).waiting.getOrDefault(DIAMOND,ExactCount.ZERO).compareTo(ExactCount.ONE)==0,"Virtual dispatch waiting survives CPU reload");
                        });
                        h.runAfterDelay(235,()->{
                            if(mode!=12){
                                h.assertFalse(cpu.isBusy(),"Server recipe CPU order completes");
                                h.assertTrue(stock.get(GOLD)==1&&stock.get(raw)==0,"CPU conversion conserves real raw input");
                                h.assertTrue(furnace.getItem(0).isEmpty()&&furnace.getItem(2).isEmpty(),"Furnace retains neither raw input nor duplicate output");
                                port.setSwitchedOn(false);h.succeed();return;
                            }
                            // Remote fixture chunks are loaded but need not receive entity-ticking
                            // status on every GameTest runner. Complete only real furnace work.
                            for(int i=0;i<200&&furnace.getItem(2).isEmpty();i++)
                                net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity.serverTick(level,furnacePos,level.getBlockState(furnacePos),furnace);
                            var product=furnace.removeItem(2,1);h.assertTrue(product.is(Items.GOLD_INGOT)&&product.getCount()==1,"Real furnace smelts requested output");
                            var job=ExactCpuJob.get(logic);h.assertTrue(job!=null,"CPU retains native output ownership");
                            h.assertTrue(job.insertOwned(logic,GOLD,1,Actionable.MODULATE)==0,"Unrequested real gold cannot count as virtual diamond");
                            ImmediateExecution.tick(logic);
                            h.runAfterDelay(10,()->{h.assertTrue(stock.get(DIAMOND)==0&&stock.get(raw)==0,"Virtual dispatch never synthesizes requested diamond");cpu.cancelJob();port.setSwitchedOn(false);h.succeed();});
                        });
                    });return;
                }
                if(mode==9){
                    var forged=pattern(h,DIAMOND,IRON);
                    var plan=new ExactCraftingPlan(DIAMOND,ExactCount.ONE,ExactCount.of(1024),Map.of(IRON,ExactCount.ONE),Map.of(),Map.of(),Map.of(forged,ExactCount.ONE),Map.of(),false);
                    h.assertTrue(port.craftingCpu().submitExact(grid,plan,IActionSource.empty(),null).successful(),"Forged task admitted for rejection test");
                    var cpu=port.craftingCpu().tasks().getFirst().cluster;var logic=cpu.craftingLogic;
                    ((ImmediateExecutionBridge)logic).ae2ts$requestImmediateExecution();ImmediateExecution.start(logic,List.of(DIAMOND,IRON));ImmediateExecution.tick(logic);
                    h.runAfterDelay(20,()->{
                        h.assertTrue(stock.get(DIAMOND)==0,"Forged processing creates no diamond");
                        var job=ExactCpuJob.get(logic);h.assertTrue(job!=null&&!job.tasks.isEmpty(),"Invalid recipe remains pending");
                        cpu.cancelJob();MachineReflection.call(logic,"storeItems");
                        h.assertTrue(stock.get(IRON)==4196,"Invalid recipe consumes no reserved input");port.setSwitchedOn(false);h.succeed();
                    });return;
                }
                if(mode==8){
                    var items=new ArrayList<ItemStack>(Collections.nCopies(9,ItemStack.EMPTY));items.set(0,new ItemStack(Items.IRON_INGOT));
                    var input=CraftingInput.ofPositioned(3,3,items).input();
                    var holder=level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,input,level).orElseThrow();
                    var resultStack=holder.value().assemble(input,level.registryAccess());
                    var key=AEItemKey.of(resultStack);
                    var def=PatternDetailsHelper.encodeCraftingPattern(holder,items.toArray(ItemStack[]::new),resultStack,false,false);
                    var pattern=PatternDetailsHelper.decodePattern(def,level);
                    var finite=new KeyCounter();finite.set(IRON,4000);
                    h.assertTrue(port.craftingCpu().submit(grid,new appeng.crafting.CraftingPlan(new GenericStack(key,36000),1024,false,false,finite,new KeyCounter(),new KeyCounter(),Map.of(pattern,4000L)),IActionSource.empty(),null).successful(),"Native workbench order admitted");
                    var cpu=port.craftingCpu().tasks().getFirst().cluster;var logic=cpu.craftingLogic;
                    ((ImmediateExecutionBridge)logic).ae2ts$requestImmediateExecution();ImmediateExecution.start(logic,List.of(key,IRON));ImmediateExecution.tick(logic);
                    h.assertTrue(!cpu.isBusy()||ExactCpuJob.get(logic)!=null&&ExactCpuJob.get(logic).internalSettlement,"Native workbench completes immediately or uses internal CPU inventory");
                    h.assertFalse(((FactoryBlockEntity)machine).hasContents(),"No new physical machine handoff");
                    h.runAfterDelay(40,()->{h.assertFalse(cpu.isBusy(),"Workbench CPU order completes");h.assertTrue(stock.get(key)==36000&&stock.get(IRON)==196,"Live bulk recipe consumes 4000 iron and produces 36000 nuggets");port.setSwitchedOn(false);h.succeed();});return;
                }                var patterns=encoded.stream().map(p->PatternDetailsHelper.decodePattern(p,level)).toList();
                var tasks=new LinkedHashMap<IPatternDetails,ExactCount>();for(var pattern:patterns)tasks.put(pattern,ExactCount.of(4096));
                var steps=patterns.stream().map(p->ExactSchedule.step(p,ExactCount.of(4096))).toList();
                var used=new LinkedHashMap<AEKey,ExactCount>();if(mode!=2)used.put(IRON,ExactCount.of(4096));used.put(COPPER,ExactCount.of(4096));
                var plan=new ExactCraftingPlan(EMERALD,ExactCount.of(4096),ExactCount.of(1024),used,Map.of(),Map.of(),tasks,Map.of(),false,Map.of(),mode==2?Set.of(IRON):Set.of(),steps);
                if(mode>=4){
                    if(mode!=6)time.insert(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE,20000,Actionable.MODULATE,IActionSource.empty());
                    appeng.api.networking.crafting.ICraftingSubmitResult result;
                    if(mode==5){
                        var finite=new KeyCounter();finite.set(IRON,4096);finite.set(COPPER,4096);
                        var nativeTasks=new LinkedHashMap<IPatternDetails,Long>();patterns.forEach(p->nativeTasks.put(p,4096L));
                        result=port.craftingCpu().submit(grid,new appeng.crafting.CraftingPlan(new GenericStack(EMERALD,4096),1024,false,false,finite,new KeyCounter(),new KeyCounter(),nativeTasks),IActionSource.empty(),null);
                    }else result=port.craftingCpu().submitExact(grid,plan,IActionSource.empty());
                    h.assertTrue(result.successful(),"Internal order admitted");
                    var cpu=port.craftingCpu().tasks().getFirst().cluster;var logic=cpu.craftingLogic;
                    var ledger=ExactCpuJob.get(logic);
                    if(mode==4){
                        var handed=new KeyCounter();handed.set(IRON,4096);
                        boolean accepted=ImmediateOrderContext.dispatch(logic.getLastLink().getCraftingID(),()->hollow
                            ?((HollowBlockEntity)machine).acceptOrder(provider,patterns.getFirst(),new KeyCounter[]{handed})
                            :((FactoryBlockEntity)machine).acceptOrder(provider,patterns.getFirst(),new KeyCounter[]{handed}));
                        h.assertTrue(accepted,"Real receiver accepts pre-click handoff");
                        ledger.inventory.remove(IRON);ledger.tasks.remove(patterns.getFirst());
                        MachineReflection.call(ledger,"orderedDispatched",ExactCount.of(4096));
                        ledger.waiting.put(GOLD,ExactCount.of(4096));
                        h.assertTrue(hollow?((HollowBlockEntity)machine).hasContents():((FactoryBlockEntity)machine).hasContents(),"Physical task exists before click");
                    }
                    ((ImmediateExecutionBridge)logic).ae2ts$requestImmediateExecution();
                    ImmediateExecution.start(logic,List.of(EMERALD,DIAMOND,REDSTONE,GOLD,IRON,COPPER));ImmediateExecution.tick(logic);
                    h.assertFalse(hollow?((HollowBlockEntity)machine).hasContents():((FactoryBlockEntity)machine).hasContents(),"Click recalls owned machine tasks");
                    ledger=ExactCpuJob.get(logic);
                    h.assertTrue(ledger.dispatch(logic,100)==0,"All subsequent physical dispatch is stopped");
                    var saved=new net.minecraft.nbt.CompoundTag();cpu.writeToNBT(saved,level.registryAccess());
                    h.assertTrue(saved.contains("Ae2tsInternalSettlement"),"Internal custody and animation persist");
                    cpu.readFromNBT(saved,level.registryAccess());
                    if(mode==6){cpu.cancelJob();MachineReflection.call(logic,"storeItems");}
                    h.runAfterDelay(150,()->{
                        h.assertFalse(cpu.isBusy(),"Internal order finishes or cancels");
                        if(mode==6)h.assertTrue(stock.get(EMERALD)==0&&stock.get(IRON)==4196&&stock.get(COPPER)==4196,"Cancellation returns CPU-owned unpaid materials");
                        else h.assertTrue(stock.get(EMERALD)==4096&&stock.get(IRON)==100&&stock.get(COPPER)==100,"CPU settlement conserves inputs and final output after reload: "+stock);
                        if(mode==7)h.assertTrue(time.amountMilliBuckets().longValueExact()==3616,"CPU charges all 16384 recipe time units once");
                        h.assertFalse(hollow?((HollowBlockEntity)machine).hasContents():((FactoryBlockEntity)machine).hasContents(),"No delayed duplicate machine work");
                        port.setSwitchedOn(false);h.succeed();
                    });return;
                }                if(mode==3){
                    var nativeUsed=new KeyCounter();nativeUsed.set(IRON,4096);nativeUsed.set(COPPER,4096);
                    var nativeTasks=new LinkedHashMap<IPatternDetails,Long>();patterns.forEach(p->nativeTasks.put(p,4096L));
                    var nativePlan=new appeng.crafting.CraftingPlan(new GenericStack(EMERALD,4096),1024,false,false,nativeUsed,new KeyCounter(),new KeyCounter(),nativeTasks);
                    var nativeResult=port.craftingCpu().submit(grid,nativePlan,IActionSource.empty(),null);
                    h.assertTrue(nativeResult.successful(),"Native array job admitted "+nativeResult.errorCode());
                    var child=port.craftingCpu().tasks().getFirst();
                    var pendingOnly=new KeyCounter();var glass=AEItemKey.of(Items.GLASS);pendingOnly.set(glass,1);
                    var waitPlan=new appeng.crafting.CraftingPlan(new GenericStack(glass,1),64,false,false,new KeyCounter(),new KeyCounter(),pendingOnly,Map.of());
                    h.assertTrue(port.craftingCpu().submit(grid,waitPlan,IActionSource.empty(),null).successful(),"Waiting child admitted");
                    var waiter=port.craftingCpu().tasks().getLast();
                    h.assertTrue(!waiter.hasDispatchWork()&&waiter.operationBudget()==0&&child.operationBudget()==port.craftingCpu().parallelism(),
                            "A child only awaiting returns does not dilute active dispatch");
                    int before=child.operationBudget();
                    int calls=((Number)MachineReflection.call(child.cluster.craftingLogic,"executeCrafting",16,grid.getCraftingService(),grid.getEnergyService(),level)).intValue();
                    h.assertTrue(before-child.operationBudget()==calls,"Direct physical calls charged just once");
                    waiter.cluster.cancelJob();
                    h.runAfterDelay(10,()->{
                        var job=((org.ae2ts.ae2ts.mixin.CraftingCpuLogicAccessor)child.cluster.craftingLogic).ae2ts$getJob();
                        var pending=((org.ae2ts.ae2ts.mixin.ExecutingCraftingJobAccessor)job).ae2ts$getTasks();
                        h.assertTrue(!pending.containsKey(patterns.getFirst())&&!pending.containsKey(patterns.get(2)),"Native array hands off both complete independent branches before production resumes");
                        h.assertTrue(((org.ae2ts.ae2ts.mixin.CraftingTaskProgressAccessor)pending.get(patterns.get(1))).ae2ts$getValue()==4096,"Native dependent step waits for actual products");
                        time.insert(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE,512,Actionable.MODULATE,IActionSource.empty());
                    });
                    // Allow the newly linked networks to finish the normal AE channel boot cycle.
                    for(int delay:new int[]{15,25,45})h.runAfterDelay(delay,()->{
                        var TK=org.ae2ts.ae2ts.substance.TimeKey.INSTANCE;
                        long visible=grid.getStorageService().getInventory().extract(TK,4096,Actionable.SIMULATE,new appeng.me.helpers.MachineSource(provider));
                        System.out.println("CPU_PARTIAL_TIME delay="+delay+" hollow="+hollow+" cell="+time.amountMilliBuckets()
                                +" visible="+visible+" online="+provider.getMainNode().isActive()
                                +" views="+(hollow?((HollowBlockEntity)machine).taskViews(0,8):((FactoryBlockEntity)machine).taskViews(0,8)));
                    });
                    h.runAfterDelay(46,()->{
                        h.assertTrue(time.amountMilliBuckets().signum()==0,"Machine starts affordable 512-copy portion before the full 4096 are funded, cell="+time.amountMilliBuckets());
                        time.insert(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE,19488,Actionable.MODULATE,IActionSource.empty());
                    });
                    h.runAfterDelay(array?260:100,()->{
                        h.assertFalse(child.cluster.isBusy(),"Native array machine job completes stock="+stock+" machine="+(hollow?((HollowBlockEntity)machine).hasContents():((FactoryBlockEntity)machine).hasContents()));
                        h.assertTrue(stock.get(EMERALD)==4096&&stock.get(IRON)==100&&stock.get(COPPER)==100,"Native array bulk inputs and outputs conserved");
                    h.assertTrue(time.amountMilliBuckets().longValueExact()==(machineTier.equals("injector")?3616:20000),"Native processing pays its recipe-defined time cost");
                        port.setSwitchedOn(false);h.succeed();
                    });return;
                }
                var result=array?port.craftingCpu().submitExact(grid,plan,IActionSource.empty()):ExactCpuJob.submit(fixture.selector(),grid,plan,IActionSource.empty());
                h.assertTrue(result.successful(),"Ordered witness admitted "+result.errorCode());
                ICraftingCPU cpu=array?port.craftingCpu().tasks().getFirst().cluster:fixture.children().getFirst();
                var logic=ExactCpuJob.logic(cpu);var exact=ExactCpuJob.get(logic);
                if(mode==2){
                    // Simulated abundance must never turn a short real extraction into free input.
                    EulerBatchDispatch.integrated(logic,exact,patterns.getFirst(),ExactCount.of(4096),Map.of());
                    h.assertTrue(exact.inventory.getOrDefault(IRON,ExactCount.ZERO).isZero(),"Short extraction refunded to the network");
                    h.assertTrue(exact.tasks.get(patterns.getFirst()) .compareTo(ExactCount.of(4096))==0,"Short extraction cannot dispatch first branch");
                    live[0]=false;
                    EulerBatchDispatch.integrated(logic,exact,patterns.getFirst(),ExactCount.of(4096),Map.of());
                    h.assertTrue(exact.tasks.get(patterns.getFirst()) .compareTo(ExactCount.of(4096))==0,"Vanished infinite source cannot mint materials");
                    cpu.cancelJob();MachineReflection.call(logic,"storeItems");
                    h.assertTrue(stock.get(COPPER)==4196,"Cancellation returns any still-held finite branch inputs");
                    h.succeed();return;
                }
                if(array){
                    ((ImmediateExecutionBridge)logic).ae2ts$requestImmediateExecution();
                    // Exercise tickOrdered with an unrelated in-flight key already present.
                    exact.waiting.put(AEItemKey.of(Items.COAL),ExactCount.ONE);
                    ImmediateExecution.start((appeng.crafting.execution.CraftingCpuLogic)logic,List.of());
                    ImmediateExecution.tick((appeng.crafting.execution.CraftingCpuLogic)logic);
                    exact.waiting.remove(AEItemKey.of(Items.COAL));
                }else MachineReflection.call(fixture.pool(),"tickCraftingLogic",grid.getEnergyService(),grid.getCraftingService());
                if(mode==1){
                    h.assertTrue(exact.lastDispatchCopies()==16,"Actual copies charged to Tianshu's 16-copy allowance");
                    MachineReflection.call(fixture.pool(),"tickCraftingLogic",grid.getEnergyService(),grid.getCraftingService());
                    h.assertTrue(exact.tasks.get(patterns.getFirst()) .compareTo(ExactCount.of(4080))==0,"Repeated same-tick CPU calls cannot exceed copy budget, remaining="+exact.tasks.get(patterns.getFirst()).display()+" copies="+exact.lastDispatchCopies()+" budget="+MachineReflection.call(MachineReflection.get(logic,"tickBudget"),"remainingCopies"));
                    cpu.cancelJob();MachineReflection.call(logic,"storeItems");
                    h.assertTrue(stock.get(IRON)==4180&&stock.get(COPPER)==4196,"Cancel returns only unhanded materials once");
                    h.runAfterDelay(45,()->{h.assertTrue(stock.get(GOLD)==16,"Already handed work finishes once after cancellation");h.succeed();});return;
                }
                Runnable verify=()->{
                var machineProvider=(org.ae2ts.ae2ts.provider.ConjugatePatternProviderLogic)provider.getLogic();
                h.assertTrue(!exact.tasks.containsKey(patterns.getFirst())&&!exact.tasks.containsKey(patterns.get(2)),"Both independent 4096-copy branches are handed off before or while the dependent recipe advances: A="+exact.tasks.getOrDefault(patterns.getFirst(),ExactCount.ZERO).display()+" B="+exact.tasks.getOrDefault(patterns.get(1),ExactCount.ZERO).display()+" C="+exact.tasks.getOrDefault(patterns.get(2),ExactCount.ZERO).display()+" copies="+exact.lastDispatchCopies()+" allowed="+ImmediateExecutionAccess.allowed(cpu)+" budget="+(array?port.craftingCpu().tasks().getFirst().operationBudget():-1)+" time="+(array?ArrayDispatchWork.available(port.craftingCpu().tasks().getFirst()):true)+" providerBusy="+machineProvider.isBusy()+" providerCapacityC="+machineProvider.capacity(patterns.get(2))+" recipes="+(hollow?((HollowBlockEntity)machine).taskViews(0,8):((FactoryBlockEntity)machine).taskViews(0,8)));
                h.assertTrue(exact.tasks.getOrDefault(patterns.get(1),ExactCount.ZERO).compareTo(ExactCount.of(4096))<=0,"Dependent recipe never advances beyond the actually dispatched amount");
                time.insert(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE,20000,Actionable.MODULATE,IActionSource.empty());
                // Immediate execution can already have drained this child. Never resurrect it.
                if(ExactCpuJob.get(logic)==exact){
                    var saved=exact.save(level.registryAccess());
                    ((ExactCpuState)logic).ae2ts$exactJob(ExactCpuJob.load(saved,level.registryAccess(),level));
                }
                h.runAfterDelay(array?260:100,()->{
                    h.assertTrue(!cpu.isBusy(),"Ordered joined job finishes after cursor NBT recovery; remaining="+exact.remaining.display()+" tasks="+exact.tasks.size()+" waiting="+exact.waiting+" machine="+(hollow?((HollowBlockEntity)machine).taskViews(0,8):((FactoryBlockEntity)machine).taskViews(0,8))+" time="+time.amountMilliBuckets());
                    h.assertTrue(stock.get(IRON)==100&&stock.get(COPPER)==100&&stock.get(EMERALD)==4096
                            &&stock.get(GOLD)==0&&stock.get(DIAMOND)==0&&stock.get(REDSTONE)==0,"Every physical material and product conserved");
                    h.assertFalse(hollow?((HollowBlockEntity)machine).hasContents():((FactoryBlockEntity)machine).hasContents(),"Integrated machine queue drains");
                    boolean recipesChargeTime=!(array&&mode!=3);
                    h.assertTrue(time.amountMilliBuckets().longValueExact()==(recipesChargeTime?(array?3616:23616):20000),"All physical recipes retain their configured time costs");
                    if(array)port.setSwitchedOn(false);
                    System.out.println("ORDERED MACHINE PASSED hollow="+hollow+" array="+array+" copies=4096");h.succeed();
                });
                };if(array)h.runAfterDelay(10,verify);
                else {
                    // The shared 2 ms guard may yield while loading recipe classes. Give
                    // the real pool another pass on the same tick with its remaining quota.
                    if(exact.tasks.containsKey(patterns.get(2)))
                        MachineReflection.call(fixture.pool(),"tickCraftingLogic",grid.getEnergyService(),grid.getCraftingService());
                    verify.run();
                }
            });
        });
    }
}






