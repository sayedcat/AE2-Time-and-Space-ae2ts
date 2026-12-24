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
import org.ae2ts.ae2ts.terminal.*;

@JeiPlugin @EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class UnifiedMachineClientSmoke implements IModPlugin {
    static mezz.jei.api.runtime.IJeiRuntime jei;static boolean started,done;static int stage,frames,index;static long deadline;
    static CompletableFuture<Void> work;static appeng.parts.encoding.PatternEncodingTerminalPart terminal;static SpacetimeInventoryTerminalPart monitor;
    static final BlockPos POS=new BlockPos(160,180,160);static final StringBuilder report=new StringBuilder();
    static final String[] MACHINES={"injector","engraver","assembly","factory","hollow"};
    public ResourceLocation getPluginUid(){return ResourceLocation.parse("ae2ts:unified_machine_smoke");}
    public void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime r){jei=r;}
    static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);report.append(msg).append('\n');}
    static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable ex){work.completeExceptionally(ex);}});}
    static String category(int tier){return tier<=3?"batch_"+MACHINES[tier-1]:tier==4?"factory_processing":"dimension_processing";}
    static TierRecipeCatalog.Entry entry(net.minecraft.world.level.Level level,int tier){return TierRecipeCatalog.forTier(level,tier).stream().filter(e->e.tier()==tier).findFirst().orElseThrow();}
    @SuppressWarnings({"rawtypes","unchecked"}) static Object recipe(int tier){
        var type=jei.getRecipeManager().getRecipeType(ResourceLocation.parse("ae2ts:"+category(tier))).orElseThrow();
        return jei.getRecipeManager().createRecipeLookup(type).get().findFirst().orElseThrow();
    }
    static List<GenericStack> outputs(Object r){return r instanceof BatchRecipe b?List.of(new GenericStack(AEItemKey.of(b.result()),b.result().getCount())):((NetworkRecipeJeiPlugin.View)r).outputs();}
    static List<GenericStack> inputs(Object r){return r instanceof BatchRecipe b?b.inputs().stream().map(i->new GenericStack(AEItemKey.of(i.ingredient().getItems()[0]),i.count())).toList():((NetworkRecipeJeiPlugin.View)r).materialInputs();}
    @SuppressWarnings({"rawtypes","unchecked"}) static void transfer(){
        var mc=Minecraft.getInstance();int tier=index+1;var manager=jei.getRecipeManager();var type=manager.getRecipeType(ResourceLocation.parse("ae2ts:"+category(tier))).orElseThrow();var category=(mezz.jei.api.recipe.category.IRecipeCategory)manager.getRecipeCategory(type);
        var recipes=manager.createRecipeLookup(type).get().toList();check(recipes.size()==TierRecipeCatalog.forTier(mc.level,tier).stream().filter(e->e.tier()==tier).count(),"Native recipes once, without inherited duplicates: "+tier);
        var catalysts=manager.createRecipeCatalystLookup(type).getItemStack().toList();check(catalysts.size()==6-tier,"JEI left rail contains all compatible machines: "+tier);
        for(int target=tier;target<=5;target++){var icon=MachineJeiPresentation.icon(target);check(catalysts.stream().anyMatch(s->s.is(icon.getItem())),"Compatible catalyst "+target+" on tier "+tier);}
        Object r=recipe(tier);var layout=(mezz.jei.api.gui.IRecipeLayoutDrawable)manager.createRecipeLayoutDrawable(category,r,jei.getJeiHelpers().getFocusFactory().getEmptyFocusGroup()).orElseThrow();
        var menu=(appeng.menu.me.items.PatternEncodingTermMenu)mc.player.containerMenu;var handler=(mezz.jei.api.recipe.transfer.IRecipeTransferHandler)jei.getRecipeTransferManager().getRecipeTransferHandler(menu,category).orElseThrow();
        check(handler.transferRecipe(menu,r,layout.getRecipeSlotsView(),mc.player,false,true)==null,"Real native recipe transfer "+tier);
        check(MachineJeiPresentation.energy(512).equals("512 FE")&&MachineJeiPresentation.energy(1.0625).equals("1.0625 FE"),"FE labels retain fractional costs");
    }
    static void verify(net.minecraft.server.level.ServerPlayer p){
        var client=Minecraft.getInstance();Object r=recipe(index+1);var menu=(appeng.menu.me.items.PatternEncodingTermMenu)p.containerMenu;
        menu.encode();var encoded=terminal.getLogic().getEncodedPatternInv().getStackInSlot(0);var pattern=appeng.api.crafting.PatternDetailsHelper.decodePattern(encoded,p.level());
        check(pattern!=null&&pattern.getOutputs().equals(outputs(r)),"Server encoded single-copy output "+(index+1));
        var actual=new KeyCounter();for(var c:org.ae2ts.ae2ts.compat.create.CreateCrafterAccess.templateInputs(pattern))actual.addAll(c);var expected=new KeyCounter();for(var s:inputs(r))expected.add(s.what(),s.amount());
        check(actual.keySet().equals(expected.keySet())&&actual.keySet().stream().allMatch(k->actual.get(k)==expected.get(k)),"Server encoded exact materials "+(index+1));
        terminal.getLogic().getEncodedPatternInv().setItemDirect(0,ItemStack.EMPTY);terminal.getLogic().getBlankPatternInv().setItemDirect(0,appeng.core.definitions.AEItems.BLANK_PATTERN.stack());
    }
    static void capture(String name)throws Exception{try(var image=net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){image.writeToFile(Path.of(name+".png"));}}
    @SuppressWarnings({"rawtypes","unchecked"}) static void showRecipe(int tier){var manager=jei.getRecipeManager();var type=manager.getRecipeType(ResourceLocation.parse("ae2ts:"+category(tier))).orElseThrow();jei.getRecipesGui().showRecipes((mezz.jei.api.recipe.category.IRecipeCategory)manager.getRecipeCategory(type),List.of(recipe(tier)),List.of());}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.unifiedMachineSmoke"))return;var mc=Minecraft.getInstance();
        try{
            if(!started&&mc.screen!=null&&mc.getOverlay()==null){started=true;deadline=System.nanoTime()+300_000_000_000L;mc.options.pauseOnLostFocus=false;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
            if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<35)return;frames=0;
            if(stage==0){server(p->{p.closeContainer();var l=p.serverLevel();appeng.api.parts.PartHelper.setPart(l,POS,null,null,appeng.core.definitions.AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));terminal=appeng.api.parts.PartHelper.setPart(l,POS,Direction.SOUTH,null,appeng.core.definitions.AEParts.PATTERN_ENCODING_TERMINAL.get());l.setBlock(POS.above(),appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);terminal.getLogic().getBlankPatternInv().setItemDirect(0,appeng.core.definitions.AEItems.BLANK_PATTERN.stack());p.teleportTo(160.5,181,162);});stage++;return;}
            if(stage==1){server(p->appeng.menu.MenuOpener.open(appeng.menu.me.items.PatternEncodingTermMenu.TYPE,p,appeng.menu.locator.MenuLocators.forPart(terminal)));stage++;return;}
            if(stage==2){if(jei==null||!(mc.player.containerMenu instanceof appeng.menu.me.items.PatternEncodingTermMenu))return;transfer();stage++;return;}
            if(stage==3){server(UnifiedMachineClientSmoke::verify);stage++;return;}
            if(stage==4){if(++index<5){stage=2;return;}showRecipe(1);stage++;return;}
            if(stage==5){capture("unified-jei-injector");showRecipe(4);stage++;return;}
            if(stage==6){capture("unified-jei-factory");server(p->{p.closeContainer();var l=p.serverLevel();var pos=POS.east(6);appeng.api.parts.PartHelper.setPart(l,pos,null,null,appeng.core.definitions.AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));monitor=appeng.api.parts.PartHelper.setPart(l,pos,Direction.SOUTH,null,SpacetimeInventoryTerminalRegistration.ITEM.get());l.setBlock(pos.above(),appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);var lava=AEFluidKey.of(net.minecraft.world.level.material.Fluids.LAVA);monitor.marker().setItemDirect(0,GenericStack.wrapInItemStack(new GenericStack(lava,1000)));p.connection.teleport(166.5,180.5,163,180,0);});stage=7;return;}
            if(stage==7){server(p->{var lava=AEFluidKey.of(net.minecraft.world.level.material.Fluids.LAVA);monitor.getMainNode().getGrid().getStorageService().addGlobalStorageProvider(m->m.mount(new appeng.api.storage.MEStorage(){public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("Lava fixture");}public void getAvailableStacks(KeyCounter out){out.add(lava,201744440);}}));p.connection.teleport(166.5,180.5,163,180,0);});stage=10;return;}
            if(stage==10){var part=(SpacetimeInventoryTerminalPart)appeng.api.parts.PartHelper.getPartHost(mc.level,POS.east(6)).getPart(Direction.SOUTH);check(part.faceDisplay().stock().equals("201.7K")&&part.faceDisplay().unit().equals("B"),"Actual world face synchronized in B");mc.options.hideGui=true;stage++;return;}
            if(stage==11){capture("unified-fluid-face");mc.options.hideGui=false;server(p->appeng.menu.MenuOpener.open(SpacetimeInventoryTerminalRegistration.MENU.get(),p,appeng.menu.locator.MenuLocators.forPart(monitor)));stage++;return;}
            if(stage==12){check(mc.screen instanceof SpacetimeInventoryScreen,"Actual monitor detail screen opens");var marker=mc.player.containerMenu.getSlot(0).getItem();var named=TerminalFlowDisplay.markerKey(marker);check(named instanceof AEFluidKey&&named.getDisplayName().getString().equals("熔岩"),"Wrapped lava marker resolves to localized lava name");check(!named.getDisplayName().equals(marker.getHoverName()),"Resource name is distinct from generic wrapper name");capture("unified-fluid-menu");Files.writeString(Path.of("unified-machine-result.txt"),"PASSED\n"+report);done=true;mc.stop();}
        }catch(Throwable ex){Files.writeString(Path.of("unified-machine-result.txt"),"FAILED stage "+stage+"\n"+report+ex);done=true;ex.printStackTrace();mc.stop();}
    }
}
