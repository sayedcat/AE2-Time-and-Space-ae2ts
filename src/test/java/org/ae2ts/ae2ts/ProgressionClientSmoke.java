package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import Item.ModItem;
import mezz.jei.api.*;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.injector.*;
import org.ae2ts.ae2ts.engraver.*;
import org.ae2ts.ae2ts.assembly.*;
import org.ae2ts.ae2ts.machine.*;

@JeiPlugin @EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class ProgressionClientSmoke implements IModPlugin {
    static final class TooltipReview extends net.minecraft.client.gui.screens.Screen {
        final mezz.jei.api.gui.IRecipeLayoutDrawable<NetworkRecipeJeiPlugin.View> layout;
        TooltipReview(mezz.jei.api.gui.IRecipeLayoutDrawable<NetworkRecipeJeiPlugin.View> layout){super(Component.literal("JEI hover review"));this.layout=layout;}
        @Override public void render(net.minecraft.client.gui.GuiGraphics g,int mx,int my,float partial){
            g.fill(0,0,width,height,0xffc6c6c6);
            layout.setPosition(20,20);layout.drawRecipe(g,-1,-1);
            g.flush();
            var slot=layout.getRecipeSlotsView().getSlotViews().getFirst();
            ((mezz.jei.api.gui.ingredient.IRecipeSlotDrawable)slot).drawTooltip(g,48,48);
        }
    }
    static IJeiRuntime jei;static boolean started,done;static int stage,frames;static long deadline;static CompletableFuture<Void> work;
    static final BlockPos POS=new BlockPos(160,180,160);static final StringBuilder report=new StringBuilder();
    public net.minecraft.resources.ResourceLocation getPluginUid(){return net.minecraft.resources.ResourceLocation.parse("ae2ts:progression_smoke");}
    public void onRuntimeAvailable(IJeiRuntime runtime){jei=runtime;}
    static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);report.append(msg).append('\n');}
    static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable e){work.completeExceptionally(e);}});}
    static void capture(String name)throws Exception{try(var img=net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){img.writeToFile(Path.of(name+".png"));}}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.progressionSmoke"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!started&&mc.screen!=null&&mc.getOverlay()==null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(started&&System.nanoTime()>deadline)throw new AssertionError("timeout stage "+stage);
            if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<(Boolean.getBoolean("ae2ts.beamReview")?8:40))return;frames=0;
            if(stage==0){mc.setScreen(null);server(p->{var l=p.serverLevel();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);p.teleportTo(160.5,181,158);l.getChunkAt(POS);l.setBlock(POS,TimeInjectorRegistration.BLOCK.get().defaultBlockState(),3);
                var m=(TimeInjectorBlockEntity)l.getBlockEntity(POS);var r=(BatchRecipe)l.getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.parse("ae2ts:progression/i06")).orElseThrow().value();
                for(int i=0;i<r.inputs().size();i++){var in=r.inputs().get(i);m.inventory().setStackInSlot(TimeInjectorBlockEntity.inputSlot(i),in.ingredient().getItems()[0].copyWithCount(in.count()));}
                p.openMenu(m,b->b.writeBlockPos(POS));});stage++;return;}
            if(stage==1){if(!(mc.screen instanceof TimeInjectorScreen))return;check(mc.player.containerMenu.slots.size()==45,"Actual injector four inputs and inventory synchronized");capture("recipes-injector-four-inputs");server(p->{p.closeContainer();p.serverLevel().setBlock(POS,TimeEngraverRegistration.BLOCK.get().defaultBlockState(),3);var m=(TimeEngraverBlockEntity)p.serverLevel().getBlockEntity(POS);p.openMenu(m,b->b.writeBlockPos(POS));});stage++;return;}
            if(stage==2){if(!(mc.screen instanceof TimeEngraverScreen))return;capture("recipes-engraver");server(p->{p.closeContainer();p.serverLevel().setBlock(POS,SpacetimeAssemblyRegistration.BLOCK.get().defaultBlockState(),3);var m=(SpacetimeAssemblyBlockEntity)p.serverLevel().getBlockEntity(POS);m.inventory().setStackInSlot(1,new ItemStack(org.ae2ts.ae2ts.crystal.SpatialCrystalRegistration.CRYSTAL.get(),100000));p.openMenu(m,b->b.writeBlockPos(POS));});stage++;return;}
            if(stage==3){if(!(mc.screen instanceof org.ae2ts.ae2ts.assembly.client.SpacetimeAssemblyScreen))return;check(mc.player.containerMenu.getSlot(1).getItem().getCount()==100000&&mc.player.containerMenu.getSlot(1).getMaxStackSize()==100000,"Actual assembly 100k crystal stack and slot capacity synchronized");capture("recipes-assembly-100k");server(p->p.closeContainer());stage++;return;}
            if(jei==null)return;
            if(stage==4){var type=mezz.jei.api.recipe.RecipeType.create("ae2ts","batch_assembly",BatchRecipe.class);var recipes=jei.getRecipeManager().createRecipeLookup(type).get().filter(r->r.result().is(ModItem.OPTICAL_FIBER.get())).toList();check(recipes.size()==1,"JEI fiber counted recipe registered");jei.getRecipesGui().showRecipes(jei.getRecipeManager().getRecipeCategory(type),recipes,List.of());stage++;return;}
            if(stage==5){capture("recipes-jei-fiber");var type=mezz.jei.api.recipe.RecipeType.create("ae2ts","dimension_processing",NetworkRecipeJeiPlugin.View.class);var recipes=jei.getRecipeManager().createRecipeLookup(type).get().toList();check(recipes.size()==5,"JEI all five dimension recipes registered");jei.getRecipesGui().showRecipes(jei.getRecipeManager().getRecipeCategory(type),List.of(recipes.get(1)),List.of());stage++;return;}
            if(stage==6){capture("recipes-jei-raw-budget");var type=mezz.jei.api.recipe.RecipeType.create("ae2ts","batch_assembly",BatchRecipe.class);var recipes=jei.getRecipeManager().createRecipeLookup(type).get().filter(r->r.result().is(org.ae2ts.ae2ts.block.DomeAssemblyUnitRegistration.ITEM.get())).toList();check(recipes.size()==1&&recipes.getFirst().inputs().stream().allMatch(i->i.count()<100000),"JEI dome recipe uses reduced intermediate costs");jei.getRecipesGui().showRecipes(jei.getRecipeManager().getRecipeCategory(type),recipes,List.of());stage++;return;}
            if(stage==7){capture("recipes-jei-dome-100k");var type=mezz.jei.api.recipe.RecipeType.create("ae2ts","batch_engraver",BatchRecipe.class);var recipes=jei.getRecipeManager().createRecipeLookup(type).get().filter(r->r.result().is(ModItem.VECTOR.get())).toList();check(recipes.size()==1&&recipes.getFirst().inputs().stream().mapToInt(BatchRecipe.Input::count).sum()==10,"JEI lower-cost vector");jei.getRecipesGui().showRecipes(jei.getRecipeManager().getRecipeCategory(type),recipes,List.of());stage++;return;}
            if(stage==8){
                capture("recipes-jei-vector");var type=mezz.jei.api.recipe.RecipeType.create("ae2ts","factory_processing",NetworkRecipeJeiPlugin.View.class);
                var recipes=jei.getRecipeManager().createRecipeLookup(type).get().filter(r->r.outputs().stream().anyMatch(o->o.what().equals(appeng.api.stacks.AEItemKey.of(ModItem.STELLAR_PULSATION.get())))).toList();
                check(recipes.size()==1,"JEI stellar pulse has one factory recipe");
                if(Boolean.getBoolean("ae2ts.timeCostReview")){
                    var view=recipes.getFirst();var manager=jei.getRecipeManager();var category=manager.getRecipeCategory(type);
                    var layout=manager.createRecipeLayoutDrawable(category,view,jei.getJeiHelpers().getFocusFactory().getEmptyFocusGroup()).orElseThrow();
                    check(view.timeCost()==262144000L&&view.inputs().stream().anyMatch(i->i.what()==org.ae2ts.ae2ts.substance.TimeKey.INSTANCE),"Time remains actual recipe resource with original cost");
                    check(layout.getRecipeSlotsView().getSlotViews(mezz.jei.api.recipe.RecipeIngredientRole.INPUT).size()==6,"Six real material slots, time excluded from grid");
                    check(layout.getRecipeSlotsView().getSlotViews().size()==7,"Six inputs plus stellar output only");
                    var without=new NetworkRecipeJeiPlugin.View(view.machine(),view.materialInputs(),view.outputs(),view.ticks(),view.energy());
                    check(without.timeCost()==0,"Zero-cost recipes have no resource line");
                }
                check(mc.level.getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.parse("ae2ts:progression/assembly_crafting_unit")).isEmpty(),"Removed screenshot recipe absent on client");
                jei.getRecipesGui().showRecipes(jei.getRecipeManager().getRecipeCategory(type),recipes,List.of());stage++;return;
            }
            if(stage==9){
                capture("recipes-jei-stellar");var type=mezz.jei.api.recipe.RecipeType.create("ae2ts","factory_processing",NetworkRecipeJeiPlugin.View.class);
                var category=jei.getRecipeManager().getRecipeCategory(type);var field=category.getClass().getDeclaredField("arrow");field.setAccessible(true);
                check(field.get(category) instanceof mezz.jei.api.gui.drawable.IDrawableAnimated,"Factory uses progressive arrow");
                var batchTypes=List.of("batch_injector","batch_engraver","batch_assembly");
                for(var id:batchTypes){
                    var c=jei.getRecipeManager().getRecipeCategory(mezz.jei.api.recipe.RecipeType.create("ae2ts",id,BatchRecipe.class));
                    var f=c.getClass().getDeclaredField("arrow");f.setAccessible(true);
                    check(id.equals("batch_engraver")?f.get(c) instanceof org.ae2ts.ae2ts.client.RecipeWorkIndicator:f.get(c) instanceof mezz.jei.api.gui.drawable.IDrawableAnimated,"Correct recipe indicator: "+id);
                }
                var dimension=jei.getRecipeManager().getRecipeCategory(mezz.jei.api.recipe.RecipeType.create("ae2ts","dimension_processing",NetworkRecipeJeiPlugin.View.class));
                var f=dimension.getClass().getDeclaredField("arrow");f.setAccessible(true);
                check(f.get(dimension) instanceof mezz.jei.api.gui.drawable.IDrawableAnimated,"Dimension uses progressive arrow");
                stage++;return;
            }
            if(stage==10&&Boolean.getBoolean("ae2ts.tooltipReview")){
                var type=mezz.jei.api.recipe.RecipeType.create("ae2ts","factory_processing",NetworkRecipeJeiPlugin.View.class);
                var recipe=jei.getRecipeManager().createRecipeLookup(type).get().filter(r->r.outputs().stream().anyMatch(o->o.what().equals(appeng.api.stacks.AEItemKey.of(ModItem.STELLAR_PULSATION.get())))).findFirst().orElseThrow();
                var layout=jei.getRecipeManager().createRecipeLayoutDrawable(jei.getRecipeManager().getRecipeCategory(type),recipe,jei.getJeiHelpers().getFocusFactory().getEmptyFocusGroup()).orElseThrow();
                var slot=(mezz.jei.api.gui.ingredient.IRecipeSlotDrawable)layout.getRecipeSlotsView().getSlotViews().getFirst();
                check(slot.getTooltip().stream().anyMatch(c->c.getString().equals(Long.toString(recipe.materialInputs().getFirst().amount()))),"Exact quantity remains in actual JEI tooltip");
                mc.setScreen(new TooltipReview(layout));stage++;return;
            }
            if(stage==10&&Boolean.getBoolean("ae2ts.interfaceFormsReview")){
                var type=mezz.jei.api.recipe.RecipeType.create("ae2ts","batch_engraver",BatchRecipe.class);
                var recipes=jei.getRecipeManager().createRecipeLookup(type).get().filter(r->r.result().is(org.ae2ts.ae2ts.meinterface.TimeTechInterfaceRegistration.TIME_ITEM.get())).toList();
                check(recipes.size()==1,"JEI time interface defaults to block");
                var assembly=mezz.jei.api.recipe.RecipeType.create("ae2ts","batch_assembly",BatchRecipe.class);
                var catchup=jei.getRecipeManager().createRecipeLookup(assembly).get().filter(r->r.result().is(org.ae2ts.ae2ts.meinterface.TimeTechInterfaceRegistration.CATCHUP_ITEM.get())).findFirst().orElseThrow();
                check(catchup.inputs().getFirst().ingredient().getItems().length==2,"Both input forms synchronized in batch JEI");
                var network=mezz.jei.api.recipe.RecipeType.create("ae2ts","dimension_processing",NetworkRecipeJeiPlugin.View.class);
                var surpass=jei.getRecipeManager().createRecipeLookup(network).get().filter(r->r.outputs().getFirst().what().equals(appeng.api.stacks.AEItemKey.of(org.ae2ts.ae2ts.meinterface.TimeTechInterfaceRegistration.SURPASS_ITEM.get()))).findFirst().orElseThrow();
                var layout=jei.getRecipeManager().createRecipeLayoutDrawable(jei.getRecipeManager().getRecipeCategory(network),surpass,jei.getJeiHelpers().getFocusFactory().getEmptyFocusGroup()).orElseThrow();
                check(layout.getRecipeSlotsView().getSlotViews().getFirst().getItemStacks().count()==2,"Network JEI shows both interface material forms");
                jei.getRecipesGui().showRecipes(jei.getRecipeManager().getRecipeCategory(type),recipes,List.of());stage++;return;
            }
            if(stage==11&&Boolean.getBoolean("ae2ts.interfaceFormsReview")){
                capture("recipes-jei-time-interface-block");
                var type=mezz.jei.api.recipe.RecipeType.create("ae2ts","batch_assembly",BatchRecipe.class);
                var recipes=jei.getRecipeManager().createRecipeLookup(type).get().filter(r->r.result().is(org.ae2ts.ae2ts.meinterface.TimeTechInterfaceRegistration.CATCHUP_ITEM.get())).toList();
                jei.getRecipesGui().showRecipes(jei.getRecipeManager().getRecipeCategory(type),recipes,List.of());stage++;return;
            }
            if(stage==12&&Boolean.getBoolean("ae2ts.interfaceFormsReview"))capture("recipes-jei-catchup-interface-block");
            if(stage==10&&Boolean.getBoolean("ae2ts.nestedReview")){
                capture("recipes-jei-stellar-arrow-later");
                var type=mezz.jei.api.recipe.RecipeType.create("ae2ts","dimension_processing",NetworkRecipeJeiPlugin.View.class);
                var recipes=jei.getRecipeManager().createRecipeLookup(type).get().filter(r->r.outputs().stream().anyMatch(o->o.what().equals(appeng.api.stacks.AEItemKey.of(org.ae2ts.ae2ts.yggdrasil.YggdrasilRegistration.SAPLING_ITEM.get())))).toList();
                check(recipes.size()==1&&recipes.getFirst().materialInputs().stream().allMatch(i->i.amount()<=128),"Terminal recipe shows only small intermediate counts");
                jei.getRecipesGui().showRecipes(jei.getRecipeManager().getRecipeCategory(type),recipes,List.of());stage++;return;
            }
            if(stage==11&&Boolean.getBoolean("ae2ts.nestedReview"))capture("recipes-jei-nested-tree");
            capture(Boolean.getBoolean("ae2ts.tooltipReview")?"recipes-tooltip-covered":"recipes-jei-stellar-arrow-later");Files.writeString(Path.of("recipes-client-results.txt"),"PASSED\n"+report);done=true;mc.stop();
        }catch(Throwable ex){ex.printStackTrace();capture("recipes-client-failure");Files.writeString(Path.of("recipes-client-results.txt"),"FAILED stage "+stage+" "+ex+"\n"+report);done=true;mc.stop();}
    }
}
