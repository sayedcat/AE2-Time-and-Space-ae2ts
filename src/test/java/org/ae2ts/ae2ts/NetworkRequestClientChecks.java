package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.core.definitions.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.*;
import net.minecraft.world.item.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.request.*;
import java.nio.file.*;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class NetworkRequestClientChecks {
    private static boolean done,opened;
    private static int stage,frames,observedStage=-1;
    private static long stageStarted,deadline;
    private static java.util.concurrent.CompletableFuture<Void> work;
    private static NetworkRequestBlockEntity host;
    private static final StringBuilder report=new StringBuilder();
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);report.append("PASS ").append(message).append('\n');}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        var mc=Minecraft.getInstance();
        if(done||!Boolean.getBoolean("ae2ts.networkRequestChecks")||mc.getOverlay()!=null)return;
        mc.options.pauseOnLostFocus=false;
        try{
            if(!opened){
                org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),1100,760);
                var item=mc.getItemRenderer().getModel(new ItemStack(NetworkRequestRegistration.ITEM.get()),null,null,0);
                check(item!=mc.getModelManager().getMissingModel(),"Confirmed block item model bakes");
                check(appeng.client.gui.style.StyleManager.loadStyleDoc("/screens/ae2ts_network_request.json")!=null,"Extended compact-list screen style loads");
                opened=true;deadline=System.nanoTime()+180_000_000_000L;
                mc.createWorldOpenFlows().openWorld("FlowScreenCheck",mc::stop);return;
            }
            if(System.nanoTime()>deadline)throw new AssertionError("Timeout at stage "+stage);
            if(mc.level==null||mc.player==null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(observedStage!=stage){observedStage=stage;stageStarted=System.nanoTime();frames=0;}
            if(++frames<40||System.nanoTime()-stageStarted<500_000_000L)return;
            if(stage==0){
                if(mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen)mc.setScreen(null);if(mc.screen!=null)return;
                server(p->{
                    p.closeContainer();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);
                    p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.STICK));p.connection.teleport(142.5,191,4.5,180,12);
                    var level=p.serverLevel();var pos=new BlockPos(140,190,0);
                    level.setBlockAndUpdate(pos,AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());
                    level.setBlockAndUpdate(pos.east(),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos.east(),NetworkRequestRegistration.BLOCK.get().defaultBlockState());
                    host=(NetworkRequestBlockEntity)level.getBlockEntity(pos.east());level.setBlockAndUpdate(pos.east(2),AEBlocks.DRIVE.block().defaultBlockState());
                    var drive=(appeng.blockentity.storage.DriveBlockEntity)level.getBlockEntity(pos.east(2));drive.getInternalInventory().setItemDirect(0,AEItems.ITEM_CELL_4K.stack());
                    host.markers.setItemDirect(0,new ItemStack(Items.IRON_INGOT));host.markers.setItemDirect(1,new ItemStack(Items.IRON_INGOT));host.configure(0,2,1000);host.configure(1,0,500);
                });stage=1;return;
            }
            if(stage==1){if(!mc.player.getMainHandItem().is(Items.STICK))return;rightClick(true);stage=2;return;}
            if(stage==20){if(mc.screen!=null)return;rightClick(true);stage=21;return;}
            if(stage==21){check(mc.screen instanceof NetworkRequestScreen,"Repeated held-item right-click still opens server menu");server(p->{p.closeContainer();p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,ItemStack.EMPTY);});stage=22;return;}
            if(stage==22){if(mc.screen!=null||!mc.player.getMainHandItem().isEmpty())return;rightClick(false);stage=23;return;}
            if(stage==23){check(mc.screen instanceof NetworkRequestScreen,"Empty-hand right-click opens server menu");server(p->{p.closeContainer();p.connection.teleport(141.5,188.88,3.5,180,0);});mc.options.hideGui=false;stage=24;return;}
            if(stage==24){if(!jadeStatus("online"))return;capture("network-request-jade-online.png");server(p->p.serverLevel().setBlockAndUpdate(new BlockPos(140,190,0),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()));stage=25;return;}
            if(stage==25){if(!jadeStatus("offline"))return;capture("network-request-jade-offline.png");done=true;finish();return;}
            if(!(mc.screen instanceof NetworkRequestScreen screen))return;
            var menu=screen.getMenu();int x=screen.getGuiLeft(),y=screen.getGuiTop();
            var boxes=screen.children().stream().filter(c->c instanceof EditBox).map(c->(EditBox)c).toList();
            if(stage==2){
                if(!menu.online||!menu.target(0).equals("1000")||!menu.target(1).equals("500")){
                    if(System.nanoTime()-stageStarted<5_000_000_000L)return;
                    check(false,"Authoritative state: online="+menu.online+", targets="+menu.target(0)+","+menu.target(1)+", data="+menu.ruleData);
                }
                check(true,"Authoritative online status and first pair synchronize");
                check(menu.slots.size()==106&&boxes.size()==64,"32 independent rules per side plus read-only cache and player slots");
                check(menu.slots.get(0).x==10&&menu.slots.get(1).x==164&&menu.slots.get(2).y==60,"Compact single-row rules align across both lists");
                check(menu.slots.get(0).getItem().is(Items.IRON_INGOT)&&menu.slots.get(1).getItem().is(Items.IRON_INGOT),"Markers preserve original two-slot settings");
                check(screen.getGuiTop()>=0,"Extended interface fits test window");
                boxes.get(0).setFocused(true);boxes.get(0).setValue("1500");click(screen,x+130,y+50);stage=3;return;
            }
            if(stage==3){
                check(menu.target(0).equals("1500")&&!menu.enabled(0)&&menu.enabled(1),"Toggle saves edited value and disables only selected incoming rule");
                check(screen.children().stream().anyMatch(c->c instanceof net.minecraft.client.gui.components.Button b&&b.visible&&b.getX()==x+118&&b.getY()==y+42&&b.getMessage().getString().equals("×")),"Disabled rule renders red-cross toggle rather than Apply");
                capture("network-request-toggle-disabled.png");click(screen,x+130,y+50);stage=30;return;
            }
            if(stage==30){
                check(menu.enabled(0),"Second click re-enables same rule and synchronizes server state");
                boxes.get(0).setFocused(true);boxes.get(0).setValue("1600");stage=31;return;
            }
            if(stage==31){
                if(!menu.target(0).equals("1600")&&System.nanoTime()-stageStarted<3_000_000_000L)return;
                check(menu.target(0).equals("1600")&&menu.enabled(0),"Quantity automatically saves without changing enabled state");
                boxes.get(0).setValue("1500");click(screen,x+105,y+50);stage=4;return;
            }
            if(stage==4){
                check(menu.rule(0)==NetworkRequestRule.AT_LEAST,"Compact comparison button cycles real rule");
                check(screen.mouseScrolled(x+60,y+90,0,-100),"Mouse wheel scrolls incoming list");
                check(menu.slots.get(62).isActive()&&!menu.slots.get(0).isActive()&&menu.slots.get(1).isActive(),"Incoming scroll reaches row32 independently of output list");
                var targets=appeng.integration.modules.itemlists.DropTargets.getTargets(screen);check(targets.size()==12,"Only12 visible markers are JEI drop targets");
                check(targets.get(11).drop(new GenericStack(AEItemKey.of(Items.GOLD_INGOT),64)),"JEI drop reaches final incoming marker after scrolling");
                boxes.get(62).setFocused(true);boxes.get(62).setValue("250");click(screen,x+130,y+140);stage=5;return;
            }
            if(stage==5){
                if(!menu.slots.get(62).getItem().is(Items.GOLD_INGOT)||!menu.target(62).equals("250")){
                    if(System.nanoTime()-stageStarted<3_000_000_000L)return;
                    capture("network-request-debug.png");check(false,"Row32 actual marker="+menu.slots.get(62).getItem()+", target="+menu.target(62)+", text="+boxes.get(62).getValue());
                }
                check(true,"Row32 marker and threshold synchronize without changing first row");
                check(menu.target(0).equals("1500"),"Offscreen first-row rule retains its value");
                click(screen,x+306,y+145);screen.mouseReleased(x+306,y+145,0);
                check(menu.slots.get(63).isActive()&&!menu.slots.get(1).isActive(),"Dragging output scrollbar reaches independent row32");
                server(p->{
                    host.configure(0,2,1500);var storage=host.node.getGrid().getStorageService().getInventory();
                    check(storage.insert(AEItemKey.of(Items.IRON_INGOT),1800,Actionable.MODULATE,IActionSource.empty())==1800,"Real transfer fills network and buffers excess");
                    host.buffer(AEFluidKey.of(net.minecraft.world.level.material.Fluids.WATER),12345,false);
                    host.buffer(AEItemKey.of(Items.DIAMOND),17,false);
                    int slot=2;for(var item:java.util.List.of(Items.DIAMOND,Items.COAL,Items.REDSTONE,Items.EMERALD,Items.LAPIS_LAZULI,Items.COPPER_INGOT,Items.QUARTZ,Items.GLOWSTONE_DUST)){
                        host.markers.setItemDirect(slot,new ItemStack(item));host.configure(slot,2,0);slot+=2;
                        if(item!=Items.DIAMOND&&item!=Items.QUARTZ&&item!=Items.GLOWSTONE_DUST)host.buffer(AEItemKey.of(item),23,false);
                    }
                });stage=6;return;
            }
            if(stage==6){capture("network-request-multi-rules.png");click(screen,x+290,y+13);stage=7;return;}
            if(stage==7){
                if((!menu.cacheView||menu.cacheSize!=8)&&System.nanoTime()-stageStarted<3_000_000_000L)return;
                check(menu.cacheView&&menu.cacheSize==8,"Top-right Buffer opens actual eight-resource cache list; view="+menu.cacheView+", size="+menu.cacheSize);
                check(menu.slots.get(64).getItem().is(Items.IRON_INGOT)&&GenericStack.fromItemStack(menu.slots.get(65).getItem())!=null&&GenericStack.fromItemStack(menu.slots.get(65).getItem()).what() instanceof AEFluidKey,"Item and fluid cache rows render distinct native icons: "+menu.slots.get(64).getItem()+", "+menu.slots.get(65).getItem());
                check(boxes.stream().noneMatch(b->b.visible)&&appeng.integration.modules.itemlists.DropTargets.getTargets(screen).stream().noneMatch(t->t.canDrop(new GenericStack(AEItemKey.of(Items.GOLD_INGOT),1))),"Cache page hides rule widgets and refuses ghost replacement");
                capture("network-request-cache.png");click(screen,x+258,y+50);stage=8;return;
            }
            if(stage==8){
                check(menu.cacheSize==7&&menu.slots.get(64).getItem().getItem()==appeng.core.definitions.AEItems.WRAPPED_GENERIC_STACK.asItem(),"Green check admits selected iron and removes completed cache row");
                server(p->check(NetworkRequestGate.stock((appeng.me.storage.NetworkStorage)host.node.getGrid().getStorageService().getInventory(),AEItemKey.of(Items.IRON_INGOT))==1800&&host.cached(AEItemKey.of(Items.IRON_INGOT))==0,"Manual admission exceeds configured cap once without losing material"));stage=9;return;
            }
            if(stage==9){click(screen,x+290,y+68);stage=10;return;}
            if(stage==10){
                check(menu.cacheSize==6,"Red cross removes only selected diamond cache");
                server(p->{check(host.cached(AEItemKey.of(Items.DIAMOND))==0&&host.cached(AEFluidKey.of(net.minecraft.world.level.material.Fluids.WATER))==12345,"Deletion preserves unselected fluid cache");host.buffer(AEItemKey.of(Items.QUARTZ),50,false);host.buffer(AEItemKey.of(Items.GLOWSTONE_DUST),50,false);});stage=11;return;
            }
            if(stage==11){screen.mouseScrolled(x+100,y+80,0,-100);stage=12;return;}
            if(stage==12){check(menu.cacheOffset==2,"Cache mouse wheel scrolls through all resource rows");capture("network-request-cache-scrolled.png");click(screen,x+310,y+45);stage=13;return;}
            if(stage==13){check(menu.cacheOffset==0,"Cache scrollbar returns to first row");click(screen,x+290,y+13);stage=14;return;}
            if(stage==14){
                check(!menu.cacheView&&menu.slots.get(62).isActive()&&menu.slots.get(63).isActive(),"Returning restores both independent rule scroll positions");
                screen.mouseScrolled(x+50,y+80,0,100);screen.mouseScrolled(x+220,y+80,0,100);capture("network-request-menu.png");
                server(p->{p.closeContainer();p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.STICK));});stage=20;
            }
        }catch(Throwable e){report.append("FAILED ").append(e).append('\n');e.printStackTrace();done=true;finish();}
    }
    private static void click(NetworkRequestScreen screen,int x,int y){check(screen.mouseClicked(x,y,0),"Native click handled at "+(x-screen.getGuiLeft())+","+(y-screen.getGuiTop()));screen.mouseReleased(x,y,0);}
    private static boolean jadeStatus(String expected){
        var accessor=snownee.jade.impl.ObjectDataCenter.get();if(!(accessor instanceof snownee.jade.api.BlockAccessor block)||!block.getPosition().equals(new BlockPos(141,190,0)))return false;
        var data=snownee.jade.impl.ObjectDataCenter.getServerData();if(data==null||!expected.equals(data.getString("ae2ts:device_status")))return false;
        var tooltip=new snownee.jade.impl.Tooltip();org.ae2ts.ae2ts.integration.jade.TimeMachineJadePlugin.Provider.INSTANCE.appendTooltip(tooltip,block,null);
        String label=(expected.equals("online")?appeng.core.localization.InGameTooltip.DeviceOnline:appeng.core.localization.InGameTooltip.DeviceOffline).text().getString();
        check(tooltip.getMessage().contains(label),"Jade localized "+expected+" follows synchronized server node");return true;
    }
    private static void rightClick(boolean held){
        var mc=Minecraft.getInstance();var pos=new BlockPos(141,190,0);var hit=new net.minecraft.world.phys.BlockHitResult(pos.getCenter().add(0,0,.5),Direction.SOUTH,pos,false);
        var result=mc.gameMode.useItemOn(mc.player,net.minecraft.world.InteractionHand.MAIN_HAND,hit);check(result.consumesAction(),(held?"Held-item":"Empty-hand")+" actual right-click completes client prediction safely");
    }
    private static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action){
        var mc=Minecraft.getInstance();var uuid=mc.player.getUUID();work=new java.util.concurrent.CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(uuid));work.complete(null);}catch(Throwable e){work.completeExceptionally(e);}});
    }
    private static void capture(String name)throws Exception{var mc=Minecraft.getInstance();try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of(name));}}
    private static void finish()throws Exception{Files.writeString(Path.of("network-request-client-result.txt"),report.toString());Minecraft.getInstance().stop();}
}
