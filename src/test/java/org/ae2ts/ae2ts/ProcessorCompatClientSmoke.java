package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import appeng.api.stacks.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import mezz.jei.api.*;
import org.ae2ts.ae2ts.machine.*;
import org.ae2ts.ae2ts.engraver.*;

@JeiPlugin @EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class ProcessorCompatClientSmoke implements IModPlugin {
    static mezz.jei.api.runtime.IJeiRuntime jei;
    static boolean started,done,closing;static int stage,frames,index;static long deadline;
    static CompletableFuture<Void> work;static appeng.parts.encoding.PatternEncodingTerminalPart terminal;
    static final BlockPos POS=new BlockPos(160,180,160);static final StringBuilder report=new StringBuilder();
    static final String[] IDS={"time_engraving/simple_processor","time_engraving/omni_link_processor","time_engraving/complex_link_processor","time_engraving/multidimensional_expansion_processor","time_engraving/accumulation_processor","time_engraving/energy_processor","time_engraving/overload_processor","progression/e04"};
    public ResourceLocation getPluginUid(){return ResourceLocation.parse("ae2ts:processor_compat_smoke");}
    public void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime runtime){jei=runtime;}
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);report.append(message).append('\n');}
    static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> task){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{task.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable t){work.completeExceptionally(t);}});}
    @SuppressWarnings({"rawtypes","unchecked"}) static void transfer(){
        var mc=Minecraft.getInstance();var menu=(appeng.menu.me.items.PatternEncodingTermMenu)mc.player.containerMenu;
        var recipeId=ResourceLocation.parse("ae2ts:"+IDS[index]);
        Object raw=IDS[index].startsWith("time_engraving/")
                ?mc.level.getRecipeManager().getAllRecipesFor(TimeEngraverRegistration.RECIPE_TYPE.get()).stream().filter(h->h.id().equals(recipeId)).findFirst().orElseThrow().value()
                :mc.level.getRecipeManager().getAllRecipesFor(BatchRegistration.TYPE.get()).stream().filter(h->h.id().equals(recipeId)).findFirst().orElseThrow().value();
        if(raw instanceof TimeEngravingRecipe p)raw=view(p);
        String type=raw instanceof BatchRecipe b?"batch_"+b.machine():raw instanceof org.ae2ts.ae2ts.factory.FactoryRecipe?"factory_processing":"dimension_processing";
        var category=(mezz.jei.api.recipe.category.IRecipeCategory)jei.getRecipeManager().createRecipeCategoryLookup().get().filter(c->c.getRecipeType().getUid().equals(ResourceLocation.parse("ae2ts:"+type))).findFirst().orElseThrow();
        Object recipe=raw;
        if(raw instanceof org.ae2ts.ae2ts.factory.FactoryRecipe r)recipe=new NetworkRecipeJeiPlugin.View("factory",r.inputs(),r.outputs(),r.ticks(),r.aeEnergy());
        if(raw instanceof org.ae2ts.ae2ts.hollow.HollowRecipe r)recipe=new NetworkRecipeJeiPlugin.View("hollow",r.inputs(),r.outputs(),r.ticks(),r.aeEnergy());
        var layout=(mezz.jei.api.gui.IRecipeLayoutDrawable)jei.getRecipeManager().createRecipeLayoutDrawable(category,recipe,jei.getJeiHelpers().getFocusFactory().getEmptyFocusGroup()).orElseThrow();
        var handler=(mezz.jei.api.recipe.transfer.IRecipeTransferHandler)jei.getRecipeTransferManager().getRecipeTransferHandler(menu,category).orElseThrow();
        check(handler.getClass().getName().endsWith("CountedPatternTransfer"),"Specific counted transfer selected: "+IDS[index]);
        check(handler.transferRecipe(menu,recipe,layout.getRecipeSlotsView(),mc.player,false,false)==null,"Simulation accepted without sending: "+IDS[index]);
        check(handler.transferRecipe(menu,recipe,layout.getRecipeSlotsView(),mc.player,false,true)==null,"Real transfer: "+IDS[index]);
    }
    static void verify(net.minecraft.server.level.ServerPlayer p){
        var menu=(appeng.menu.me.items.PatternEncodingTermMenu)p.containerMenu;
        var recipe=p.level().getRecipeManager().byKey(ResourceLocation.parse("ae2ts:"+IDS[index])).orElseThrow().value();
        if(recipe instanceof TimeEngravingRecipe processor)recipe=view(processor);
        var expected=new KeyCounter();List<GenericStack> outputs;
        if(recipe instanceof BatchRecipe b){for(var in:b.inputs())expected.add(AEItemKey.of(in.ingredient().getItems()[0]),in.count());outputs=List.of(new GenericStack(AEItemKey.of(b.result()),b.result().getCount()));}
        else if(recipe instanceof org.ae2ts.ae2ts.factory.FactoryRecipe r){for(var in:r.inputs())if(in.what()!=org.ae2ts.ae2ts.substance.TimeKey.INSTANCE)expected.add(in.what(),in.amount());outputs=r.outputs();}
        else{var r=(org.ae2ts.ae2ts.hollow.HollowRecipe)recipe;for(var in:r.inputs())if(in.what()!=org.ae2ts.ae2ts.substance.TimeKey.INSTANCE)expected.add(in.what(),in.amount());outputs=r.outputs();}
        var actual=new KeyCounter();for(var slot:menu.getProcessingInputSlots()){var in=GenericStack.fromItemStack(slot.getItem());if(in!=null)actual.add(in.what(),in.amount());}
        for(var e:expected)check(actual.get(e.getKey())==e.getLongValue(),"Exact preview "+IDS[index]+": "+e.getKey()+"="+e.getLongValue());
        check(actual.keySet().equals(expected.keySet()),"No unexpected preview inputs");
        menu.encode();var encoded=terminal.getLogic().getEncodedPatternInv().getStackInSlot(0);
        var pattern=appeng.api.crafting.PatternDetailsHelper.decodePattern(encoded,p.level());
        var counts=new KeyCounter();for(var c:org.ae2ts.ae2ts.compat.create.CreateCrafterAccess.templateInputs(pattern))counts.addAll(c);
        for(var e:expected)check(counts.get(e.getKey())==e.getLongValue(),"Exact encoded input "+IDS[index]+": "+e.getLongValue());
        check(pattern.getOutputs().equals(outputs),"Exact encoded output "+IDS[index]);
        terminal.getLogic().getEncodedPatternInv().setItemDirect(0,ItemStack.EMPTY);
        terminal.getLogic().getBlankPatternInv().setItemDirect(0,appeng.core.definitions.AEItems.BLANK_PATTERN.stack());
    }

    static boolean sameInputs(ItemStack[] a,ItemStack[] b){return a.length==b.length&&java.util.stream.IntStream.range(0,a.length).allMatch(i->ItemStack.matches(a[i],b[i]));}
    static BatchRecipe view(TimeEngravingRecipe p){return new BatchRecipe("engraver",List.of(new BatchRecipe.Input(p.ingredient(),1)),p.result(),p.ticks(),TimeEngraverBlockEntity.TASK_ENERGY_FE,0);}
    static void review(){
        var manager=jei.getRecipeManager();var mc=Minecraft.getInstance();
        var type=mezz.jei.api.recipe.RecipeType.create("ae2ts","batch_engraver",BatchRecipe.class);
        var category=manager.getRecipeCategory(type);
        var categories=manager.createRecipeCategoryLookup().get().filter(c->c.getTitle().getString().equals(category.getTitle().getString())).toList();
        check(categories.size()==1,"Only one engraving category with this title");
        check(manager.createRecipeCategoryLookup().get().noneMatch(c->c.getRecipeType().getUid().equals(ResourceLocation.parse("ae2ts:time_engraving"))),"Legacy separate processor category absent");
        var recipes=manager.createRecipeLookup(type).get().toList();
        var nativeRecipes=mc.level.getRecipeManager().getAllRecipesFor(TimeEngraverRegistration.RECIPE_TYPE.get());
        long batches=mc.level.getRecipeManager().getAllRecipesFor(BatchRegistration.TYPE.get()).stream().filter(h->h.value().machine().equals("engraver")).count();
        check(recipes.size()==nativeRecipes.size()+batches,"Merged category contains every loaded processor and batch recipe exactly once");
        for(var holder:nativeRecipes){var p=holder.value();
            var matches=recipes.stream().filter(b->ItemStack.matches(b.result(),p.result())&&b.inputs().size()==1&&b.inputs().getFirst().count()==1&&sameInputs(b.inputs().getFirst().ingredient().getItems(),p.ingredient().getItems())).toList();
            check(matches.size()==1,"Exactly one native processor view: "+holder.id());
            var b=matches.getFirst();check(b.ticks()==p.ticks()&&b.energy()==TimeEngraverBlockEntity.TASK_ENERGY_FE&&b.time()==0,"Processor view keeps real duration and task energy");
        }
        for(var b:recipes){var layout=manager.createRecipeLayoutDrawable(category,b,jei.getJeiHelpers().getFocusFactory().getEmptyFocusGroup()).orElseThrow();
            check(layout.getRecipeSlotsView().getSlotViews(mezz.jei.api.recipe.RecipeIngredientRole.INPUT).size()==b.inputs().size(),"Actual unified layout input count");
        }
        check(manager.createRecipeCatalystLookup(type).get().anyMatch(i->i.getItemStack().map(st->st.is(TimeEngraverRegistration.ITEM.get())).orElse(false)),"Engraver catalyst opens unified category");
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.processorCompatSmoke"))return;var mc=Minecraft.getInstance();
        try{
            if(!started&&mc.screen!=null&&mc.getOverlay()==null){started=true;deadline=System.nanoTime()+300_000_000_000L;mc.options.pauseOnLostFocus=false;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
            if(closing){if(mc.getSingleplayerServer()==null){Files.writeString(Path.of("processor-compat-result.txt"),"PASSED\n"+report+"Clean save and disconnect completed\n");done=true;mc.stop();}return;}
            if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<25)return;frames=0;
            if(stage==0){server(p->{p.closeContainer();var l=p.serverLevel();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.teleportTo(160.5,181,158);l.getChunkAt(POS);
                for(var c:org.ae2ts.ae2ts.factory.FactoryStructure.cells())l.setBlock(c.at(POS,Direction.NORTH),c.block().defaultBlockState(),3);
                l.setBlock(POS.west().north(),appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
                var cable=POS.east(12);appeng.api.parts.PartHelper.setPart(l,cable,null,null,appeng.core.definitions.AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
                terminal=appeng.api.parts.PartHelper.setPart(l,cable,Direction.SOUTH,null,appeng.core.definitions.AEParts.PATTERN_ENCODING_TERMINAL.get());l.setBlock(cable.above(),appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
                terminal.getLogic().getBlankPatternInv().setItemDirect(0,appeng.core.definitions.AEItems.BLANK_PATTERN.stack());p.teleportTo(cable.getX()+.5,181,cable.getZ()+2);
            });stage=1;return;}
            if(stage==1){server(p->check(appeng.menu.MenuOpener.open(appeng.menu.me.items.PatternEncodingTermMenu.TYPE,p,appeng.menu.locator.MenuLocators.forPart(terminal)),"Open live pattern terminal"));stage=2;return;}
            if(stage==2){if(jei==null||!(mc.player.containerMenu instanceof appeng.menu.me.items.PatternEncodingTermMenu))return;review();transfer();stage=3;return;}
            if(stage==3){server(ProcessorCompatClientSmoke::verify);stage=4;return;}
            if(stage==4){if(++index<IDS.length){stage=2;return;}
                server(p->{p.closeContainer();var provider=(appeng.blockentity.crafting.PatternProviderBlockEntity)p.serverLevel().getBlockEntity(POS.west());check(provider.getMainNode().isActive(),"Formed provider powered before save");});stage=5;return;}
            if(stage==5){
                var type=mezz.jei.api.recipe.RecipeType.create("ae2ts","batch_engraver",BatchRecipe.class);
                var recipes=jei.getRecipeManager().createRecipeLookup(type).get().toList();
                var processor=recipes.stream().filter(b->b.result().is(appeng.core.definitions.AEItems.LOGIC_PROCESSOR.asItem())).findFirst().orElseThrow();
                var other=recipes.stream().filter(b->b.inputs().size()>1).findFirst().orElseThrow();
                jei.getRecipesGui().showRecipes(jei.getRecipeManager().getRecipeCategory(type),List.of(processor,other),List.of());stage=6;return;
            }
            if(stage==6){
                try(var shot=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){shot.writeToFile(Path.of("processor-compat.png"));}
                mc.level.disconnect();mc.disconnect();closing=true;
            }
        }catch(Throwable t){Files.writeString(Path.of("processor-compat-result.txt"),"FAILED stage "+stage+"\n"+report+"\n"+t);done=true;t.printStackTrace();mc.stop();}
    }
}

