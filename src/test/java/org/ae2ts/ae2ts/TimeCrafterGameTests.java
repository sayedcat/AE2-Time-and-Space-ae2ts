package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.*;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.compat.create.*;
import org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration;
import java.util.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class TimeCrafterGameTests {
    private static final BlockPos ORIGIN=new BlockPos(2,8,2);
    private static Block block(){return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:mechanical_crafter"));}
    private static net.minecraft.world.level.block.entity.BlockEntity crafter(GameTestHelper h,BlockPos p){return h.getBlockEntity(p);}
    private static void face(GameTestHelper h,BlockPos p,Direction pointing){
        var state=block().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH);
        var property=(net.minecraft.world.level.block.state.properties.EnumProperty)state.getBlock().getStateDefinition().getProperty("pointing");
        for(Object value:property.getPossibleValues()){
            var candidate=state.setValue(property,(Enum)value);
            try{var dir=(Direction)Class.forName("com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlock").getMethod("getTargetDirection",net.minecraft.world.level.block.state.BlockState.class).invoke(null,candidate);
            if(dir==pointing){h.setBlock(p,candidate);return;}}catch(Exception e){throw new RuntimeException(e);}
        }throw new AssertionError("No pointing "+pointing);
    }
    private record Fixture(TimeCrafterHost host,appeng.api.crafting.IPatternDetails pattern,KeyCounter[] inputs,List<BlockPos> cells,ItemStack result){}
    private static Fixture setup(GameTestHelper h,boolean extended){
        var holder=h.getLevel().getRecipeManager().getRecipes().stream().filter(r->r.id().toString().equals("create:mechanical_crafting/crushing_wheel")).findFirst().orElseThrow();
        var recipe=(ShapedRecipe)holder.value();var materials=new KeyCounter();var cells=new ArrayList<BlockPos>();
        // Full rectangle supports empty recipe slots using native powered-start.
        for(int y=0;y<recipe.getHeight();y++)for(int x=0;x<recipe.getWidth();x++){
            var p=ORIGIN.offset(x,-y,0);face(h,p,x<recipe.getWidth()-1?Direction.EAST:Direction.DOWN);cells.add(p);
            var ingredient=recipe.getIngredients().get(y*recipe.getWidth()+x);if(!ingredient.isEmpty())materials.add(AEItemKey.of(ingredient.getItems()[0]),1);
        }
        var host=(TimeCrafterHost)crafter(h,ORIGIN);var state=host.ae2ts$timeCrafter();state.infiltrated=true;
        var player=GameTestPlayers.create(h);
        try{state.install((extended?ConjugatePatternProviderRegistration.EXTENDED_ITEM:ConjugatePatternProviderRegistration.ITEM).toStack(),player);}finally{player.connection.disconnect(net.minecraft.network.chat.Component.literal("done"));}
        var result=recipe.getResultItem(h.getLevel().registryAccess());
        var encoded=PatternDetailsHelper.encodeProcessingPattern(java.util.stream.StreamSupport.stream(materials.spliterator(),false).map(e->new GenericStack(e.getKey(),e.getLongValue())).toList(),List.of(new GenericStack(AEItemKey.of(result),result.getCount())));
        state.logic().getPatternInv().setItemDirect(state.capacity()-1,encoded);state.logic().updatePatterns();
        var pattern=PatternDetailsHelper.decodePattern(encoded,h.getLevel());
        h.setBlock(ORIGIN.above(),AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(ORIGIN.offset(recipe.getWidth()-1,-recipe.getHeight(),0),Blocks.CHEST);
        return new Fixture(host,pattern,new KeyCounter[]{materials},cells,result);
    }
    @GameTest(template="empty",timeoutTicks=350)
    public static void realTwentyOneIngredientDistributionAndNativeCraft(GameTestHelper h){
        var f=setup(h,false);
        h.runAtTickTime(100,()->{
            h.assertTrue(f.host.getGridNode(Direction.UP)!=null&&f.host.getGridNode(Direction.UP).isActive(),"Embedded provider receives real channel and AE power");
            h.assertTrue(f.host.getLogic().getPatternInv().size()==36,"Base provider retains 36 patterns");
            var plan=CreateCrafterAccess.plan(f.host,f.pattern,f.inputs);
            h.assertTrue(plan.ready(),"Existing processing pattern finds native 5x5 recipe: "+plan.status());
            h.assertTrue(plan.slots().size()==21,"Recipe has exactly twenty-one ingredient positions");
            var chest=(net.minecraft.world.level.block.entity.ChestBlockEntity)h.getBlockEntity(ORIGIN.offset(4,-5,0));
            h.assertTrue(f.host.getLogic().pushPattern(f.pattern,f.inputs),"AE provider dispatches to native real slots");
            h.assertTrue(f.inputs[0].isEmpty(),"Accepted batch consumes exactly owned inputs");
            h.succeedWhen(()->{
                    h.assertTrue(returned(f.host,f.result)==2,"Create actually assembles two crushing wheels into provider return slots");
                h.assertTrue(chest.isEmpty(),"Original output chest remains empty");
                h.assertTrue(!f.host.ae2ts$timeCrafter().task.assigned(),"Task drive stops after successful return");
                for(var p:f.cells)h.assertTrue(rotation(crafter(h,p))==0,"Unpowered native crafters stop after the batch");
                assertNoWheelsOnGround(h,f.result);
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void missingGridBusyAndSavedProvider(GameTestHelper h){
        var f=setup(h,true);
        h.runAtTickTime(100,()->{
            h.assertTrue(f.host.getLogic().getPatternInv().size()==72,"Extended provider retains 72 patterns");
            var plan=CreateCrafterAccess.plan(f.host,f.pattern,f.inputs);h.assertTrue(plan.ready(),"Full grid recognizes recipe");
            h.destroyBlock(ORIGIN.offset(2,-2,0));
            var missing=CreateCrafterAccess.plan(f.host,f.pattern,f.inputs);h.assertTrue(missing.status().equals("missing"),"Missing ingredient crafter is diagnosed");
            h.assertFalse(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Missing grid never consumes a partial batch");
            h.assertTrue(java.util.stream.StreamSupport.stream(f.inputs[0].spliterator(),false).mapToLong(e->e.getLongValue()).sum()==21,"Rejected inputs remain exactly twenty-one");
            var saved=new net.minecraft.nbt.CompoundTag();f.host.ae2ts$timeCrafter().write(saved,h.getLevel().registryAccess(),false);
            h.assertTrue(saved.getCompound("Ae2tsTimeCrafter").getInt("Tier")==2,"Embedded provider tier survives NBT");
            h.assertTrue(saved.getCompound("Ae2tsTimeCrafter").contains("patterns"),"Real encoded patterns survive NBT");
            h.succeed();
        });
    }
    private static void speed(net.minecraft.world.level.block.entity.BlockEntity be){try{be.getClass().getMethod("setSpeed",float.class).invoke(be,256f);}catch(Exception e){throw new RuntimeException(e);}}
    private static float rotation(net.minecraft.world.level.block.entity.BlockEntity be){try{return ((Number)be.getClass().getMethod("getSpeed").invoke(be)).floatValue();}catch(Exception e){throw new RuntimeException(e);}}
    private static float nativeRotation(net.minecraft.world.level.block.entity.BlockEntity be){try{return ((Number)be.getClass().getMethod("getTheoreticalSpeed").invoke(be)).floatValue();}catch(Exception e){throw new RuntimeException(e);}}
    private static long returned(TimeCrafterHost host,ItemStack item){var inv=host.getLogic().getReturnInv();long count=0;for(int i=0;i<inv.size();i++)if(AEItemKey.of(item).equals(inv.getKey(i)))count+=inv.getAmount(i);return count;}
    private static void assertNoWheelsOnGround(GameTestHelper h,ItemStack result){h.assertTrue(h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(h.absolutePos(ORIGIN)).inflate(12)).stream().noneMatch(e->e.getItem().is(result.getItem())),"No crafted product drops into world");}
    @GameTest(template="empty",timeoutTicks=450)
    public static void fullReturnSlotsWaitAndTaskSurvivesNativeReload(GameTestHelper h){
        var f=setup(h,true);h.destroyBlock(ORIGIN.offset(4,-5,0));
        h.runAtTickTime(100,()->{
            var inv=f.host.getLogic().getReturnInv();for(int i=0;i<inv.size();i++)inv.setStack(i,new GenericStack(AEItemKey.of(Items.DIRT),64));
            h.assertTrue(f.host.getLogic().pushPattern(f.pattern,f.inputs),"No-shaft native grid starts from provider drive");
            for(var p:f.cells)h.assertTrue(rotation(crafter(h,p))==CreateCrafterAccess.maximumSpeed(),"Every task crafter receives configured maximum RPM");
            // Rebuild one real member from its complete native NBT during the batch.
            var p=ORIGIN.east();var be=crafter(h,p);var nbt=be.saveWithFullMetadata(h.getLevel().registryAccess());
            var replacement=net.minecraft.world.level.block.entity.BlockEntity.loadStatic(be.getBlockPos(),be.getBlockState(),nbt,h.getLevel().registryAccess());
            h.getLevel().removeBlockEntity(be.getBlockPos());h.getLevel().setBlockEntity(replacement);
            h.assertTrue(rotation(replacement)==CreateCrafterAccess.maximumSpeed(),"Native reloaded participant retains task drive ownership");
            h.runAfterDelay(160,()->{
                h.assertTrue(f.host.ae2ts$timeCrafter().task.assigned(),"Full return slots retain unfinished output task");
                h.assertTrue(returned(f.host,f.result)==0,"Full return inventory never overwrites existing stacks");assertNoWheelsOnGround(h,f.result);
                inv.setStack(0,null);
                h.succeedWhen(()->{h.assertTrue(returned(f.host,f.result)==2,"Opening a return slot recovers exact two products");h.assertTrue(!f.host.ae2ts$timeCrafter().task.assigned(),"Completed buffered task releases drive");assertNoWheelsOnGround(h,f.result);});
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=350)
    public static void externalSpeedRestoredAndOrdinaryCrafterUnaffected(GameTestHelper h){
        var f=setup(h,false);var other=ORIGIN.offset(9,0,0);face(h,other,Direction.DOWN);
        h.runAtTickTime(100,()->{
            for(var p:f.cells)try{crafter(h,p).getClass().getMethod("setSpeed",float.class).invoke(crafter(h,p),32f);}catch(Exception e){throw new RuntimeException(e);}
            h.assertTrue(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Externally powered grid starts task");
            h.assertTrue(rotation(crafter(h,ORIGIN))==CreateCrafterAccess.maximumSpeed(),"Task temporarily uses maximum RPM");
            h.assertTrue(rotation(crafter(h,other))==0,"Unrelated ordinary crafter gains no drive");
            h.succeedWhen(()->{h.assertTrue(returned(f.host,f.result)==2,"External-speed batch finishes into return inventory");h.assertTrue(!f.host.ae2ts$timeCrafter().task.assigned(),"Completed task releases drive ownership");h.assertTrue(rotation(crafter(h,ORIGIN))==nativeRotation(crafter(h,ORIGIN)),"Completion restores current native rotation without persisting task RPM");h.assertTrue(rotation(crafter(h,other))==0,"Unrelated crafter stays unchanged");});
        });
    }

    @GameTest(template="empty",timeoutTicks=140)
    public static void realInteractionSingleConversionAndMiningDrops(GameTestHelper h){
        face(h,ORIGIN,Direction.EAST);face(h,ORIGIN.east(),Direction.DOWN);
        var player=GameTestPlayers.create(h);player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,ModItem.MOLECULAR_SCISSORS.toStack());player.setShiftKeyDown(true);
        interact(h,player,ORIGIN);
        var state=((TimeCrafterHost)crafter(h,ORIGIN)).ae2ts$timeCrafter();
        h.assertTrue(state.infiltrated,"Sneak scissors interaction changes clicked crafter");
        h.assertFalse(((TimeCrafterHost)crafter(h,ORIGIN.east())).ae2ts$timeCrafter().infiltrated,"Adjacent crafter stays ordinary");
        player.setShiftKeyDown(false);
        var stack=ConjugatePatternProviderRegistration.EXTENDED_ITEM.toStack(2);player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,stack);
        interact(h,player,ORIGIN);
        h.assertTrue(state.installed()&&state.capacity()==72&&stack.getCount()==1,"Embedding extended provider consumes exactly one real item");
        interact(h,player,ORIGIN);
        h.assertTrue(stack.getCount()==1,"Second embedding is rejected");
        var encoded=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(AEItemKey.of(Items.OAK_LOG),1)),List.of(new GenericStack(AEItemKey.of(Items.OAK_PLANKS),4)));
        state.logic().getPatternInv().setItemDirect(71,encoded);
        state.logic().getReturnInv().insert(0,AEItemKey.of(Items.DIAMOND),7,appeng.api.config.Actionable.MODULATE);
        h.getLevel().destroyBlock(h.absolutePos(ORIGIN),true,player);
        var items=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(h.absolutePos(ORIGIN)).inflate(2));
        h.assertTrue(count(items,block().asItem())==1,"Mining drops original Create crafter");
        h.assertTrue(count(items,ConjugatePatternProviderRegistration.EXTENDED_ITEM.get())==1,"Mining returns correct embedded provider once");
        h.assertTrue(count(items,appeng.core.definitions.AEItems.PROCESSING_PATTERN.asItem())==1&&count(items,Items.DIAMOND)==7,"Mining preserves real pattern and return inventory without copies: "+items.stream().map(i->i.getItem().toString()).toList());
        player.connection.disconnect(net.minecraft.network.chat.Component.literal("done"));h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void nativeSaveReloadAndMenuPages(GameTestHelper h){
        var f=setup(h,true);
        h.runAtTickTime(80,()->{
            var be=f.host.getBlockEntity();var saved=be.saveWithFullMetadata(h.getLevel().registryAccess());
            var clone=net.minecraft.world.level.block.entity.BlockEntity.loadStatic(be.getBlockPos(),be.getBlockState(),saved,h.getLevel().registryAccess());
            h.assertTrue(clone instanceof TimeCrafterHost,"Native Create block entity deserializes with embedded host");
            var restored=((TimeCrafterHost)clone).ae2ts$timeCrafter();
            h.assertTrue(restored.infiltrated&&restored.installed()&&restored.capacity()==72,"Native save reload preserves transformation and tier: saved="+saved+" restored="+restored.infiltrated+"/"+restored.installed()+"/"+restored.capacity());
            h.assertTrue(!restored.logic().getPatternInv().getStackInSlot(71).isEmpty(),"Last extended pattern survives native NBT reload");
            var player=GameTestPlayers.create(h);
            try{
                var menu=new TimeCrafterMenu(TimeCrafterRegistration.MENU.get(),1,player.getInventory(),f.host);
                var slots=menu.getSlots(appeng.menu.SlotSemantics.ENCODED_PATTERN);
                h.assertTrue(slots.size()==72&&slots.stream().filter(s->s.isActive()).count()==36,"Extended menu exposes one page of 36 real pattern slots");
                menu.selectPage(1);h.assertTrue(slots.get(71).isActive()&&!slots.getFirst().isActive(),"Second page activates slots 37 through 72");
                menu.selectPage(2);h.assertTrue(menu.page==1,"Invalid page cannot expose extra slots");
            }finally{player.connection.disconnect(net.minecraft.network.chat.Component.literal("done"));restored.destroy();}
            h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void stoppedAndOccupiedNativeInventoryRejectAtomicBatch(GameTestHelper h){
        var f=setup(h,false);
        h.runAtTickTime(100,()->{
            var inventory=(net.neoforged.neoforge.items.IItemHandlerModifiable)CreateCrafterAccess.inventory(crafter(h,ORIGIN));
            inventory.setStackInSlot(0,Items.DIRT.getDefaultInstance());
            h.assertFalse(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Occupied crafters reject dispatch");
            h.assertTrue(inventory.getStackInSlot(0).is(Items.DIRT),"Existing machine contents are never overwritten");
            h.assertTrue(java.util.stream.StreamSupport.stream(f.inputs[0].spliterator(),false).mapToLong(e->e.getLongValue()).sum()==21,"Rejected batches retain all ingredients");
            h.succeed();
        });
    }
    private static long count(List<net.minecraft.world.entity.item.ItemEntity> items,net.minecraft.world.item.Item item){return items.stream().map(net.minecraft.world.entity.item.ItemEntity::getItem).filter(s->s.is(item)).mapToLong(ItemStack::getCount).sum();}
    @GameTest(template="empty",timeoutTicks=140)
    public static void exportedProviderSettingsDoNotMintPatterns(GameTestHelper h){
        face(h,ORIGIN,Direction.DOWN);var player=GameTestPlayers.create(h);player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);player.getInventory().clearContent();
        try{
            var encoded=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(AEItemKey.of(Items.OAK_LOG),1)),List.of(new GenericStack(AEItemKey.of(Items.OAK_PLANKS),4)));
            var provider=ConjugatePatternProviderRegistration.ITEM.toStack();
            provider.set(appeng.api.ids.AEComponents.EXPORTED_PATTERNS,net.minecraft.world.item.component.ItemContainerContents.fromItems(List.of(encoded)));
            var settings=provider.getComponents();
            var state=((TimeCrafterHost)crafter(h,ORIGIN)).ae2ts$timeCrafter();state.infiltrated=true;state.install(provider,player);
            h.assertTrue(state.logic().getPatternInv().getStackInSlot(0).isEmpty(),"Exported settings without blank patterns cannot mint free patterns");
            player.getInventory().add(appeng.core.definitions.AEItems.BLANK_PATTERN.stack());
            state.logic().importSettings(settings,player);
            h.assertTrue(state.logic().getPatternInv().getStackInSlot(0).is(appeng.core.definitions.AEItems.PROCESSING_PATTERN.asItem()),"Native settings restore uses one actual blank pattern");
            h.assertTrue(player.getInventory().countItem(appeng.core.definitions.AEItems.BLANK_PATTERN.asItem())==0,"Restored encoded pattern consumes native blank pattern payment");h.succeed();
        }finally{player.connection.disconnect(net.minecraft.network.chat.Component.literal("done"));}
    }
    @GameTest(template="empty",timeoutTicks=400)
    public static void aeOrderDispatchesNativeCraftAndWaitsForRealReturn(GameTestHelper h){
        var f=setup(h,false);h.setBlock(ORIGIN.above(2),AEBlocks.CRAFTING_STORAGE_1K.block());
        h.runAtTickTime(100,()->{
            var grid=f.host.getActionableNode().getGrid();var stored=new KeyCounter();stored.addAll(f.inputs[0]);
            grid.getStorageService().addGlobalStorageProvider(m->m.mount(new appeng.api.storage.MEStorage(){
                public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("Order fixture storage");}
                public void getAvailableStacks(KeyCounter out){out.addAll(stored);}
                public long extract(AEKey key,long n,appeng.api.config.Actionable mode,appeng.api.networking.security.IActionSource source){long take=Math.min(n,stored.get(key));if(mode==appeng.api.config.Actionable.MODULATE)stored.remove(key,take);return take;}
                public long insert(AEKey key,long n,appeng.api.config.Actionable mode,appeng.api.networking.security.IActionSource source){if(mode==appeng.api.config.Actionable.MODULATE)stored.add(key,n);return n;}
            }));
            var service=grid.getCraftingService();
            h.assertTrue(service.getCraftingFor(AEItemKey.of(f.result)).contains(f.pattern),"Embedded provider publishes real AE crafting pattern");
            var cpu=service.getCpus().stream().findFirst().orElseThrow();
            var plan=new appeng.crafting.CraftingPlan(new GenericStack(AEItemKey.of(f.result),2),64,false,false,f.inputs[0],new KeyCounter(),new KeyCounter(),Map.of(f.pattern,1L));
            h.assertTrue(service.submitJob(plan,null,cpu,false,appeng.api.networking.security.IActionSource.empty()).successful(),"Native AE CPU accepts order");
            var chest=(net.minecraft.world.level.block.entity.ChestBlockEntity)h.getBlockEntity(ORIGIN.offset(4,-5,0));
            h.succeedWhen(()->{
                h.assertTrue(!cpu.isBusy(),"AE order finishes after native products automatically return");
                h.assertTrue(chest.isEmpty(),"AE order needs no external output importer");
                h.assertTrue(stored.get(AEItemKey.of(f.result))==2,"Exactly two wheels reach network storage");
                for(var input:f.inputs[0])h.assertTrue(stored.get(input.getKey())==0,"Real network ingredients consumed once");
            });
        });
    }
    private static void interact(GameTestHelper h,net.minecraft.server.level.ServerPlayer player,BlockPos pos){
        var absolute=h.absolutePos(pos);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(player,net.minecraft.world.InteractionHand.MAIN_HAND,absolute,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(absolute),Direction.SOUTH,absolute,false)));
    }
    @GameTest(template="empty",timeoutTicks=350)
    public static void exactTwentyOneCrafterShapeWithNativeArrows(GameTestHelper h){
        var f=setup(h,false);var occupied=new HashSet<BlockPos>();var encoded=f.host.getLogic().getPatternInv().getStackInSlot(35).copy();
        var recipe=(ShapedRecipe)h.getLevel().getRecipeManager().byKey(ResourceLocation.parse("create:mechanical_crafting/crushing_wheel")).orElseThrow().value();
        for(int y=0;y<5;y++)for(int x=0;x<5;x++)if(!recipe.getIngredients().get(y*5+x).isEmpty())occupied.add(ORIGIN.offset(x,-y,0));
        for(var p:f.cells)if(!occupied.contains(p))h.destroyBlock(p);
        // Native arrow tree follows occupied recipe cells to the bottom-middle output.
        var end=ORIGIN.offset(2,-4,0);var directions=new HashMap<BlockPos,Direction>();var queue=new ArrayDeque<BlockPos>();queue.add(end);directions.put(end,Direction.DOWN);
        while(!queue.isEmpty()){var p=queue.remove();for(var d:List.of(Direction.EAST,Direction.WEST,Direction.UP,Direction.DOWN)){var q=p.relative(d);if(occupied.contains(q)&&!directions.containsKey(q)){directions.put(q,d.getOpposite());queue.add(q);}}}
        // Preserve installed host at the upper-left occupied position; original corner was empty.
        var anchor=ORIGIN.offset(1,0,0);
        for(var entry:directions.entrySet())face(h,entry.getKey(),entry.getValue());
        var host=(TimeCrafterHost)crafter(h,anchor);host.ae2ts$timeCrafter().infiltrated=true;var player=GameTestPlayers.create(h);
        try{host.ae2ts$timeCrafter().install(ConjugatePatternProviderRegistration.ITEM.toStack(),player);}finally{player.connection.disconnect(net.minecraft.network.chat.Component.literal("done"));}
        host.getLogic().getPatternInv().setItemDirect(35,encoded);host.getLogic().updatePatterns();
        h.setBlock(anchor.above(),AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(end.below(),Blocks.CHEST);
        h.runAtTickTime(100,()->{
            h.assertTrue(CreateCrafterAccess.chain(host).size()==21,"Only recipe's twenty-one native crafters are required");
            h.assertTrue(host.getLogic().pushPattern(f.pattern,f.inputs),"Irregular twenty-one-crafter arrangement accepts same processing pattern");
            var chest=(net.minecraft.world.level.block.entity.ChestBlockEntity)h.getBlockEntity(end.below());
            h.succeedWhen(()->{h.assertTrue(returned(host,f.result)==2,"Irregular native crafter shape automatically returns two wheels");h.assertTrue(chest.isEmpty(),"Irregular layout skips external output");});
        });
    }
}
