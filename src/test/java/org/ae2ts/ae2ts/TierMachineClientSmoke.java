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

@JeiPlugin @EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class TierMachineClientSmoke implements IModPlugin {
    static mezz.jei.api.runtime.IJeiRuntime jei;
    static boolean started,done,closing;static int stage,frames,index;static long deadline;
    static CompletableFuture<Void> work;static appeng.parts.encoding.PatternEncodingTerminalPart terminal;
    static final BlockPos POS=new BlockPos(160,180,160);static final StringBuilder report=new StringBuilder();
    static final String[] MACHINES={"injector","engraver","assembly","factory","hollow"};
    static mezz.jei.api.gui.IRecipeLayoutDrawable<?> reviewLayout;
    static final class ReviewScreen extends net.minecraft.client.gui.screens.Screen {
        ReviewScreen(){super(net.minecraft.network.chat.Component.literal("Parallel review"));}
        @Override public void render(net.minecraft.client.gui.GuiGraphics g,int mx,int my,float partial){g.fill(0,0,width,height,0xffeeeeee);reviewLayout.setPosition(20,20);reviewLayout.drawRecipe(g,-1,-1);g.renderComponentTooltip(font,List.of(net.minecraft.network.chat.Component.literal("Lava: "+org.ae2ts.ae2ts.terminal.FluidBucketDisplay.format(189757300L,AmountFormat.FULL))),240,32);}
    }
    public ResourceLocation getPluginUid(){return ResourceLocation.parse("ae2ts:tier_machine_smoke");}
    public void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime runtime){jei=runtime;}
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);report.append(message).append('\n');}
    static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> task){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{task.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable t){work.completeExceptionally(t);}});}
    static String categoryId(String machine){return machine.equals("factory")?"factory_processing":machine.equals("hollow")?"dimension_processing":"batch_"+machine;}
    static Object recipe(net.minecraft.world.level.Level level,String machine){
        int tier=MachineTier.level(machine);var entry=TierRecipeCatalog.all(level).stream().filter(r->r.id().equals(ResourceLocation.parse("ae2ts:progression/i01"))).findFirst().orElseThrow();long n=1;
        if(tier<=3)return TierRecipeCatalog.localViews(level,machine).stream().filter(r->r.inputs().size()==1&&r.inputs().getFirst().count()==n&&AEItemKey.of(r.result()).equals(entry.outputs().getFirst().what())).findFirst().orElseThrow();
        return NetworkRecipeJeiPlugin.networkViews(level,machine).stream().filter(r->r.materialInputs().size()==1&&r.materialInputs().getFirst().amount()==n&&r.outputs().getFirst().what().equals(entry.outputs().getFirst().what())).findFirst().orElseThrow();
    }
    @SuppressWarnings({"rawtypes","unchecked"}) static void transfer(){
        var mc=Minecraft.getInstance();String machine=MACHINES[index];var raw=recipe(mc.level,machine);
        var category=(mezz.jei.api.recipe.category.IRecipeCategory)jei.getRecipeManager().createRecipeCategoryLookup().get().filter(c->c.getRecipeType().getUid().equals(ResourceLocation.parse("ae2ts:"+categoryId(machine)))).findFirst().orElseThrow();
        var registered=jei.getRecipeManager().createRecipeLookup(category.getRecipeType()).get().toList();int tier=MachineTier.level(machine);
        check(registered.size()==TierRecipeCatalog.forTier(mc.level,tier).size(),"Every inherited and native recipe shown once: "+machine);
        var base=TierRecipeCatalog.find(mc.level,ResourceLocation.parse("ae2ts:progression/i01"));
        check(raw instanceof BatchRecipe b?b.energy()==appeng.api.config.PowerUnit.AE.convertTo(appeng.api.config.PowerUnit.FE,base.energyAE()):((NetworkRecipeJeiPlugin.View)raw).energy()==base.energyAE(),"JEI keeps base recipe energy: "+machine);
        if(tier>=2){
            var processor=TierRecipeCatalog.all(mc.level).stream().filter(e->e.id().equals(ResourceLocation.parse("ae2ts:time_engraving/logic_processor"))).findFirst().orElseThrow();
            if(tier<=3)check(TierRecipeCatalog.localViews(mc.level,machine).stream().anyMatch(b->appeng.api.stacks.AEItemKey.of(b.result()).equals(processor.outputs().getFirst().what())&&b.energy()==16000000),"Processor inherited view keeps 16000000 FE: "+machine);
            else check(NetworkRecipeJeiPlugin.networkViews(mc.level,machine).stream().anyMatch(v->v.outputs().getFirst().what().equals(processor.outputs().getFirst().what())&&v.energy()==processor.energyAE()),"Processor inherited view keeps base AE energy: "+machine);
        }
        var layout=(mezz.jei.api.gui.IRecipeLayoutDrawable)jei.getRecipeManager().createRecipeLayoutDrawable(category,raw,jei.getJeiHelpers().getFocusFactory().getEmptyFocusGroup()).orElseThrow();
        if(machine.equals("factory"))reviewLayout=layout;
        var graphics=new net.minecraft.client.gui.GuiGraphics(mc,mc.renderBuffers().bufferSource());graphics.fill(10,10,235,150,0xffeeeeee);layout.setPosition(20,20);layout.drawRecipe(graphics,-1,-1);
        graphics.renderComponentTooltip(mc.font,List.of(net.minecraft.network.chat.Component.literal("Lava: "+org.ae2ts.ae2ts.terminal.FluidBucketDisplay.format(189757300L,AmountFormat.FULL))),245,32);graphics.flush();
        try(var shot=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){shot.writeToFile(Path.of("parallel-"+machine+".png"));}catch(Exception ex){throw new RuntimeException(ex);}
        var menu=(appeng.menu.me.items.PatternEncodingTermMenu)mc.player.containerMenu;var handler=(mezz.jei.api.recipe.transfer.IRecipeTransferHandler)jei.getRecipeTransferManager().getRecipeTransferHandler(menu,category).orElseThrow();
        check(handler.getClass().getName().endsWith("CountedPatternTransfer"),"Counted transfer selected: "+machine);
        check(handler.transferRecipe(menu,raw,layout.getRecipeSlotsView(),mc.player,false,false)==null,"Simulation accepted: "+machine);
        check(handler.transferRecipe(menu,raw,layout.getRecipeSlotsView(),mc.player,false,true)==null,"Real transfer sent: "+machine);
        if(raw instanceof BatchRecipe r)check(r.inputs().getFirst().count()==1&&r.result().getCount()==1&&r.ticks()==MachineTier.duration(640,1,tier),"Exact local batch and duration: "+machine);
        else{var r=(NetworkRecipeJeiPlugin.View)raw;check(r.materialInputs().getFirst().amount()==1&&r.outputs().getFirst().amount()==1&&r.ticks()==MachineTier.duration(640,1,tier),"Exact network batch and duration: "+machine);}
    }
    static void verify(net.minecraft.server.level.ServerPlayer p){
        String machine=MACHINES[index];int tier=MachineTier.level(machine);long n=1;var entry=TierRecipeCatalog.all(p.level()).stream().filter(r->r.id().equals(ResourceLocation.parse("ae2ts:progression/i01"))).findFirst().orElseThrow();
        var menu=(appeng.menu.me.items.PatternEncodingTermMenu)p.containerMenu;var actual=new KeyCounter();for(var slot:menu.getProcessingInputSlots()){var s=GenericStack.fromItemStack(slot.getItem());if(s!=null)actual.add(s.what(),s.amount());}
        check(actual.keySet().size()==1&&actual.get(entry.inputs().getFirst().keys().getFirst())==n,"Server preview exact input: "+machine+"="+n);
        menu.encode();var encoded=terminal.getLogic().getEncodedPatternInv().getStackInSlot(0);var pattern=appeng.api.crafting.PatternDetailsHelper.decodePattern(encoded,p.level());
        var counts=new KeyCounter();for(var c:org.ae2ts.ae2ts.compat.create.CreateCrafterAccess.templateInputs(pattern))counts.addAll(c);
        check(counts.keySet().size()==1&&counts.get(entry.inputs().getFirst().keys().getFirst())==n,"Encoded exact input: "+machine);
        check(pattern.getOutputs().size()==1&&pattern.getOutputs().getFirst().amount()==n&&pattern.getOutputs().getFirst().what().equals(entry.outputs().getFirst().what()),"Encoded exact output: "+machine);
        terminal.getLogic().getEncodedPatternInv().setItemDirect(0,ItemStack.EMPTY);terminal.getLogic().getBlankPatternInv().setItemDirect(0,appeng.core.definitions.AEItems.BLANK_PATTERN.stack());
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.tierMachineSmoke"))return;var mc=Minecraft.getInstance();
        try{
            if(!started&&mc.screen!=null&&mc.getOverlay()==null){started=true;deadline=System.nanoTime()+300_000_000_000L;mc.options.pauseOnLostFocus=false;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
            if(closing){if(mc.getSingleplayerServer()==null){Files.writeString(Path.of("tier-machine-result.txt"),"PASSED\n"+report+"Clean save completed\n");done=true;mc.stop();}return;}
            if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<25)return;frames=0;
            if(stage==0){server(p->{p.closeContainer();var l=p.serverLevel();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);l.getChunkAt(POS);
                appeng.api.parts.PartHelper.setPart(l,POS,null,null,appeng.core.definitions.AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));terminal=appeng.api.parts.PartHelper.setPart(l,POS,Direction.SOUTH,null,appeng.core.definitions.AEParts.PATTERN_ENCODING_TERMINAL.get());
                l.setBlock(POS.above(),appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);terminal.getLogic().getBlankPatternInv().setItemDirect(0,appeng.core.definitions.AEItems.BLANK_PATTERN.stack());p.teleportTo(160.5,181,162);
            });stage=1;return;}
            if(stage==1){server(p->check(appeng.menu.MenuOpener.open(appeng.menu.me.items.PatternEncodingTermMenu.TYPE,p,appeng.menu.locator.MenuLocators.forPart(terminal)),"Open live pattern terminal"));stage=2;return;}
            if(stage==2){if(jei==null||!(mc.player.containerMenu instanceof appeng.menu.me.items.PatternEncodingTermMenu))return;
                var key=AEFluidKey.of(net.minecraft.world.level.material.Fluids.LAVA);
                var method=Arrays.stream(appeng.client.gui.me.common.MEStorageScreen.class.getDeclaredMethods()).filter(m->m.getName().endsWith("ae2ts$amount")&&m.getParameterCount()==4).findFirst().orElseThrow();method.setAccessible(true);
                com.llamalad7.mixinextras.injector.wrapoperation.Operation<String> original=args->((AEKey)args[0]).formatAmount((Long)args[1],(AmountFormat)args[2]);
                check(method.invoke(mc.screen,key,1000L,AmountFormat.SLOT,original).equals("1"),"Transformed terminal fluid slot: 1000mB = 1B");
                check(method.invoke(mc.screen,key,1L,AmountFormat.FULL,original).equals("0.001 B"),"Fractional bucket retained");
                var tooltip=Arrays.stream(appeng.client.gui.me.common.MEStorageScreen.class.getDeclaredMethods()).filter(m->m.getName().endsWith("ae2ts$fullAmount")&&m.getParameterCount()==4).findFirst().orElseThrow();tooltip.setAccessible(true);
                com.llamalad7.mixinextras.injector.wrapoperation.Operation<net.minecraft.network.chat.Component> fallback=args->net.minecraft.network.chat.Component.literal("unconverted");
                var rendered=(net.minecraft.network.chat.Component)tooltip.invoke(mc.screen,appeng.core.localization.ButtonToolTips.StoredAmount,key,189757300L,fallback);
                check(rendered.getString().contains("189,757.3 B"),"Actual terminal tooltip uses B and exact conversion");
                check(jei.getRecipeManager().createRecipeCategoryLookup().get().noneMatch(c->Set.of("time_injection","time_engraving").contains(c.getRecipeType().getUid().getPath())),"No duplicate old machine categories");transfer();stage=3;return;}
            if(stage==3){server(TierMachineClientSmoke::verify);stage=4;return;}
            if(stage==4){if(++index<MACHINES.length){stage=2;return;}
                server(p->{p.closeContainer();var l=p.serverLevel();var at=POS.east(4);l.setBlock(at,org.ae2ts.ae2ts.engraver.TimeEngraverRegistration.BLOCK.get().defaultBlockState(),3);var be=(org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity)l.getBlockEntity(at);be.inventory().setStackInSlot(0,new ItemStack(net.minecraft.world.item.Items.BEDROCK,16384));p.openMenu(be,b->b.writeBlockPos(at));});stage=5;return;}
            if(stage==5){if(!(mc.player.containerMenu instanceof org.ae2ts.ae2ts.engraver.TimeEngraverMenu))return;check(mc.player.containerMenu.getSlot(0).getMaxStackSize()==16384&&mc.player.containerMenu.getSlot(0).getItem().getCount()==16384&&mc.player.containerMenu.getSlot(1).getMaxStackSize()==16384,"Real engraver menu synchronizes new capacity");
                try(var shot=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){shot.writeToFile(Path.of("tier-machine-engraver.png"));}mc.setScreen(new ReviewScreen());stage=6;return;
            }
            if(stage==6){mc.getMainRenderTarget().bindWrite(true);var reviewGraphics=new net.minecraft.client.gui.GuiGraphics(mc,mc.renderBuffers().bufferSource());mc.screen.render(reviewGraphics,-1,-1,0);reviewGraphics.flush();try(var shot=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){shot.writeToFile(Path.of("parallel-review.png"));}mc.level.disconnect();mc.disconnect();closing=true;}
        }catch(Throwable t){Files.writeString(Path.of("tier-machine-result.txt"),"FAILED stage "+stage+"\n"+report+"\n"+t);done=true;t.printStackTrace();mc.stop();}
    }
}
