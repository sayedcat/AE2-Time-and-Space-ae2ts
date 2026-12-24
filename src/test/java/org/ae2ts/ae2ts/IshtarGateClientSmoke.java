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
public final class IshtarGateClientSmoke implements IModPlugin {
    static mezz.jei.api.runtime.IJeiRuntime jei;
    static boolean started,done,closing;static int stage,frames,index;static long deadline;
    static CompletableFuture<Void> work;static appeng.parts.encoding.PatternEncodingTerminalPart terminal;
    static final BlockPos POS=new BlockPos(160,180,160);static final StringBuilder report=new StringBuilder();
    static final String[] IDS={"multiblock","progressive_spatial_entropy","spacetime_factory_structure","hollow_dimension_structure","cosmic_eye_structure","ishtar_gate_structure"};
    public ResourceLocation getPluginUid(){return ResourceLocation.parse("ae2ts:ishtar_gate_smoke");}
    public void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime runtime){jei=runtime;}
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);report.append(message).append('\n');}
    static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> task){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{task.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable t){work.completeExceptionally(t);}});}
    @SuppressWarnings({"rawtypes","unchecked"}) static void transfer(){
        var mc=Minecraft.getInstance();var menu=(appeng.menu.me.items.PatternEncodingTermMenu)mc.player.containerMenu;
        var category=(mezz.jei.api.recipe.category.IRecipeCategory)jei.getRecipeManager().createRecipeCategoryLookup().get().filter(c->c.getRecipeType().getUid().equals(ResourceLocation.parse("ae2ts:"+IDS[index]))).findFirst().orElseThrow();
        Object recipe=jei.getRecipeManager().createRecipeLookup(category.getRecipeType()).get().findFirst().orElseThrow();
        var layout=(mezz.jei.api.gui.IRecipeLayoutDrawable)jei.getRecipeManager().createRecipeLayoutDrawable(category,recipe,jei.getJeiHelpers().getFocusFactory().getEmptyFocusGroup()).orElseThrow();
        var handler=(mezz.jei.api.recipe.transfer.IRecipeTransferHandler)jei.getRecipeTransferManager().getRecipeTransferHandler(menu,category).orElseThrow();
        check(handler.getClass().getName().endsWith("CountedPatternTransfer"),"Specific counted transfer selected: "+IDS[index]);
        check(handler.transferRecipe(menu,recipe,layout.getRecipeSlotsView(),mc.player,false,false)==null,"Simulation accepted without sending: "+IDS[index]);
        check(handler.transferRecipe(menu,recipe,layout.getRecipeSlotsView(),mc.player,false,true)==null,"Real transfer: "+IDS[index]);
    }
    static void verify(net.minecraft.server.level.ServerPlayer p){
        var menu=(appeng.menu.me.items.PatternEncodingTermMenu)p.containerMenu;
        var expected=new KeyCounter();var materials=new LinkedHashMap<net.minecraft.world.level.block.Block,Integer>();
        net.minecraft.world.level.block.Block controller;
        switch(index){
            case 0->{for(var c:org.ae2ts.ae2ts.block.RecursiveTimeEntropyBlueprint.cells())materials.merge(c.block(),1,Integer::sum);controller=org.ae2ts.ae2ts.block.AccessPortRegistration.TIME_CUBE.block().get();materials.merge(controller,1,Integer::sum);}
            case 1->{for(var c:org.ae2ts.ae2ts.spatial.SpatialStructure.cells())materials.merge(c.block(),1,Integer::sum);controller=org.ae2ts.ae2ts.block.AccessPortRegistration.SPATIAL_GEOMETRY.block().get();materials.merge(controller,1,Integer::sum);materials.merge(org.ae2ts.ae2ts.block.ProgressiveSpatialCoreRegistration.BLOCK.get(),6,Integer::sum);}
            case 2->{for(var c:org.ae2ts.ae2ts.factory.FactoryStructure.cells())materials.merge(c.block(),1,Integer::sum);controller=org.ae2ts.ae2ts.block.SpacetimeFactoryNucleusRegistration.BLOCK.get();}
            case 3->{for(var c:org.ae2ts.ae2ts.hollow.HollowStructure.cells())materials.merge(c.block(),1,Integer::sum);controller=org.ae2ts.ae2ts.block.GeometricDeconstructionCubeRegistration.BLOCK.get();}
            case 4->{for(var c:org.ae2ts.ae2ts.cosmiceye.CosmicEyeStructure.cells())materials.merge(c.block(),1,Integer::sum);controller=org.ae2ts.ae2ts.block.CosmicEyeRegistration.BLOCK.get();}
            default->{materials.putAll(org.ae2ts.ae2ts.ishtar.IshtarGateStructure.materials());controller=org.ae2ts.ae2ts.block.SilverKeyholeRegistration.BLOCK.get();}
        }
        materials.forEach((block,count)->{if(block!=net.minecraft.world.level.block.Blocks.AIR)expected.add(AEItemKey.of(block),count);});
        var outputs=List.of(new GenericStack(AEItemKey.of(controller),1));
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
    static void uiChecks(){
        var spatial=new org.ae2ts.ae2ts.integration.jei.SpatialEntropyWidget();
        check(!spatial.mouseClicked(245,215,0),"Removed spatial rules button has no hit target");
        check(!new org.ae2ts.ae2ts.integration.jei.HollowStructureWidget().mouseClicked(245,215,0),"Removed hollow explanation button has no hit target");
        check(!new org.ae2ts.ae2ts.integration.jei.CosmicEyeStructureWidget().mouseClicked(245,215,0),"Removed cosmic explanation button has no hit target");
        for(int stage:new int[]{0,1,2,99})for(boolean online:new boolean[]{false,true}){
            var tag=new net.minecraft.nbt.CompoundTag();tag.putInt("ae2ts:spatial_stage",stage);tag.putBoolean("ae2ts:spatial_online",online);
            var lines=org.ae2ts.ae2ts.integration.jade.TimeMachineJadePlugin.Provider.spatialStatusLines(tag);
            check(lines.size()==2,"Spatial Jade exactly two lines: "+stage+"/"+online);
            check(lines.get(0).getString().equals(net.minecraft.network.chat.Component.translatable("gui.ae2ts.spatial.stage_"+(stage==2?2:0)).getString()),"Spatial formation is binary");
            check(lines.get(1).getString().equals((stage==2&&online?appeng.core.localization.InGameTooltip.DeviceOnline:appeng.core.localization.InGameTooltip.DeviceOffline).text().getString()),"Spatial online requires formed server data");
        }
        check(org.ae2ts.ae2ts.integration.jade.TimeMachineJadePlugin.Provider.spatialStatusLines(new net.minecraft.nbt.CompoundTag()).size()==2,"Missing Jade server data remains two lines");
    }
    static final class Preview extends net.minecraft.client.gui.screens.Screen {
        final org.ae2ts.ae2ts.integration.jei.IshtarGateStructureWidget widget=new org.ae2ts.ae2ts.integration.jei.IshtarGateStructureWidget();
        Preview(){super(net.minecraft.network.chat.Component.literal("Ishtar Gate JEI"));}
        public void render(net.minecraft.client.gui.GuiGraphics g,int x,int y,float partial){g.fill(0,0,width,height,0xff202a38);float scale=Math.min(width/380f,height/260f);g.pose().pushPose();g.pose().scale(scale,scale,1);g.pose().translate(10,10,0);widget.drawWidget(g,0,0);g.pose().popPose();}
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.ishtarGateSmoke"))return;var mc=Minecraft.getInstance();
        try{
            if(!started&&mc.screen!=null&&mc.getOverlay()==null){started=true;deadline=System.nanoTime()+300_000_000_000L;mc.options.pauseOnLostFocus=false;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
            if(closing){if(mc.getSingleplayerServer()==null){Files.writeString(Path.of("ishtar-gate-result.txt"),"PASSED\n"+report+"Clean save and disconnect completed\n");done=true;mc.stop();}return;}
            if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<25)return;frames=0;
            if(stage==0){server(p->{p.closeContainer();var l=p.serverLevel();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.teleportTo(160.5,181,158);l.getChunkAt(POS);

                l.setBlock(POS.west().north(),appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
                var cable=POS.east(12);appeng.api.parts.PartHelper.setPart(l,cable,null,null,appeng.core.definitions.AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
                terminal=appeng.api.parts.PartHelper.setPart(l,cable,Direction.SOUTH,null,appeng.core.definitions.AEParts.PATTERN_ENCODING_TERMINAL.get());l.setBlock(cable.above(),appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
                terminal.getLogic().getBlankPatternInv().setItemDirect(0,appeng.core.definitions.AEItems.BLANK_PATTERN.stack());p.teleportTo(cable.getX()+.5,181,cable.getZ()+2);
            });stage=1;return;}
            if(stage==1){server(p->check(appeng.menu.MenuOpener.open(appeng.menu.me.items.PatternEncodingTermMenu.TYPE,p,appeng.menu.locator.MenuLocators.forPart(terminal)),"Open live pattern terminal"));stage=2;return;}
            if(stage==2){if(jei==null||!(mc.player.containerMenu instanceof appeng.menu.me.items.PatternEncodingTermMenu))return;transfer();stage=3;return;}
            if(stage==3){server(IshtarGateClientSmoke::verify);stage=4;return;}
            if(stage==4){if(++index<IDS.length){stage=2;return;}
                server(p->p.closeContainer());stage=5;return;}
            if(stage==5){check(net.neoforged.fml.ModList.get().isLoaded("jei"),"JEI runtime present");mc.setScreen(new Preview());stage=6;return;}
            if(stage==6){try(var im=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){im.writeToFile(Path.of("ishtar-gate-jei.png"));}check(((Preview)mc.screen).widget.mouseClicked(201,215,0),"Layer control accepted");stage=7;return;}
            if(stage==7){try(var im=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){im.writeToFile(Path.of("ishtar-gate-layer.png"));}check(((Preview)mc.screen).widget.mouseClicked(60,215,0),"Cutaway control accepted");stage=8;return;}
            if(stage==8){try(var im=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){im.writeToFile(Path.of("ishtar-gate-cutaway.png"));}closing=true;mc.setScreen(null);mc.level.disconnect();mc.disconnect();}
        }catch(Throwable t){Files.writeString(Path.of("ishtar-gate-result.txt"),"FAILED stage "+stage+"\n"+report+"\n"+t);done=true;t.printStackTrace();mc.stop();}
    }
}
