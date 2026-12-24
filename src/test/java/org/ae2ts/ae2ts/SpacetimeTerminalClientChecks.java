package org.ae2ts.ae2ts;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.terminal.*;
import java.nio.file.*;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class SpacetimeTerminalClientChecks {
    private static boolean done;
    private static boolean opened;
    private static int stage,frames;
    private static long deadline;
    private static long locatorStarted;
    private static java.util.concurrent.CompletableFuture<Void> work;
    private static SpacetimeInventoryTerminalPart terminal;
    private static volatile boolean liveFace,negativeFace;
    private static volatile boolean liveFE;
    private static appeng.api.stacks.AEKey feKey(){
        return com.glodblock.github.appflux.common.me.key.FluxKey.of(com.glodblock.github.appflux.common.me.key.type.EnergyType.FE);
    }
    @SubscribeEvent public static void traffic(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event){
        if(!Boolean.getBoolean("ae2ts.spacetimeTerminalChecks")||terminal==null)return;
        if(liveFE){
            var network=terminal.getMainNode().getGrid().getStorageService().getInventory();
            var source=appeng.api.networking.security.IActionSource.ofMachine(terminal);
            network.insert(feKey(),120,appeng.api.config.Actionable.MODULATE,source);
            network.extract(feKey(),20,appeng.api.config.Actionable.MODULATE,source);
        }
        if(!liveFace)return;
        long now=terminal.getLevel().getGameTime();
        var source=new TerminalFlowTracker.Source("live","Device","");
        terminal.flows().record(source,true,negativeFace?2:6,now);
        terminal.flows().record(source,false,negativeFace?6:2,now);
    }
    private static final StringBuilder report=new StringBuilder();
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);report.append("PASS ").append(message).append('\n');}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception {
        var mc=Minecraft.getInstance();
        if(done||!Boolean.getBoolean("ae2ts.spacetimeTerminalChecks")||mc.getOverlay()!=null)return;
        mc.options.pauseOnLostFocus=false;
        try {
            if(opened){
                if(System.nanoTime()>deadline)throw new AssertionError("Flow screen check timeout, stage="+stage);
                if(mc.player==null||mc.level==null)return;
                if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
                if(++frames<35)return;
                if(stage==14){
                    check(new net.minecraft.core.BlockPos(122,190,0).equals(TerminalFlowLocatorHighlight.highlightedPosition()),
                            "Pin click sends native menu request and server-selected block highlight reaches client");
                    capture("spacetime-flow-locator-menu.png");
                    server(p->{p.closeContainer();p.connection.teleport(122.5,188.88,3.5,180,0);});
                    locatorStarted=System.nanoTime();stage=15;return;
                }
                if(stage==15){
                    if(!TerminalFlowLocatorHighlight.visibleNow())return;
                    check(TerminalFlowLocatorHighlight.highlightedPosition()!=null,"Locator survives closing terminal UI");
                    capture("spacetime-flow-locator-world.png");stage=16;return;
                }
                if(stage==16){
                    if(System.nanoTime()-locatorStarted<10_100_000_000L)return;
                    check(TerminalFlowLocatorHighlight.highlightedPosition()==null,"Actual client locator clears after ten seconds");
                    server(p->appeng.menu.MenuOpener.open(SpacetimeInventoryTerminalRegistration.MENU.get(),p,appeng.menu.locator.MenuLocators.forPart(terminal)));
                    stage=17;return;
                }
                if(stage==18){
                    check(new net.minecraft.core.BlockPos(121,190,0).equals(TerminalFlowLocatorHighlight.highlightedPosition()),
                            "FE part row locates its actual cable host through the server packet");
                    capture("spacetime-flow-fe-locator-menu.png");
                    server(p->{p.closeContainer();p.connection.teleport(121.5,188.88,2.15,180,0);});
                    mc.options.hideGui=true;stage=12;return;
                }
                if(stage==12){
                    var host=appeng.api.parts.PartHelper.getPartHost(mc.level,new net.minecraft.core.BlockPos(121,190,0));
                    var client=(SpacetimeInventoryTerminalPart)host.getPart(net.minecraft.core.Direction.SOUTH);
                    if(!client.faceDisplay().netRate().startsWith("+"))return;
                    check(client.faceDisplay().item().equals(feKey())&&client.faceDisplay().unit().equals("FE"),"World face receives actual FE key and unit rather than wrapped item");
                    check(!client.faceDisplay().stock().equals("0"),"World face reports stored FE from actual AppFlux cell");
                    capture("spacetime-flow-world-fe.png");
                    server(p->{liveFE=false;terminal.marker().setItemDirect(0,ItemStack.EMPTY);});stage=13;return;
                }
                if(stage==13){done=true;finish();return;}
                if(stage==7){
                    var host=appeng.api.parts.PartHelper.getPartHost(mc.level,new net.minecraft.core.BlockPos(121,190,0));
                    var client=(SpacetimeInventoryTerminalPart)host.getPart(net.minecraft.core.Direction.SOUTH);
                    if(!client.faceDisplay().netRate().startsWith("+"))return;
                    check(client.faceDisplay().item()!=null&&client.faceDisplay().item().equals(appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.IRON_INGOT)),"World stream updates the actual client marker after GUI closes");
                    check(TerminalFlowDisplay.netColour(client.faceDisplay().netRate(),true)==TerminalFlowDisplay.FACE_POSITIVE,"Input surplus synchronizes green positive net throughput");
                    check(client.faceDisplay().stock().equals("12.3K"),"World centre synchronizes actual network stock independent of ledger totals");
                    check(client.getStaticModels().getModels().contains(SpacetimeInventoryTerminalPart.MARKED)&&client.requireDynamicRender(),"Marked terminal selects clean face and native dynamic render");
                    capture("spacetime-flow-world.png");
                    server(p->{
                        terminal.marker().setItemDirect(0,new ItemStack(net.minecraft.world.item.Items.GOLD_INGOT));
                        negativeFace=true;
                        terminal.getHost().markForUpdate();
                    });stage=9;return;
                }
                if(stage==9){
                    var host=appeng.api.parts.PartHelper.getPartHost(mc.level,new net.minecraft.core.BlockPos(121,190,0));
                    var client=(SpacetimeInventoryTerminalPart)host.getPart(net.minecraft.core.Direction.SOUTH);
                    if(!client.faceDisplay().netRate().startsWith("-"))return;
                    check(TerminalFlowDisplay.netColour(client.faceDisplay().netRate(),true)==TerminalFlowDisplay.FACE_NEGATIVE,"Output surplus synchronizes red negative net throughput");
                    check(client.faceDisplay().stock().equals("0"),"Switching to absent item clears stock instead of reusing previous item count");
                    capture("spacetime-flow-world-negative.png");
                    server(p->{liveFace=false;terminal.marker().setItemDirect(0,ItemStack.EMPTY);});stage=8;return;
                }
                if(stage==8){
                    var host=appeng.api.parts.PartHelper.getPartHost(mc.level,new net.minecraft.core.BlockPos(121,190,0));
                    var client=(SpacetimeInventoryTerminalPart)host.getPart(net.minecraft.core.Direction.SOUTH);
                    check(client.faceDisplay().item()==null&&client.getStaticModels().getModels().contains(SpacetimeInventoryTerminalPart.ON),"Clearing marker restores original black-hole world face");
                    capture("spacetime-flow-world-empty.png");
                    if(!net.neoforged.fml.ModList.get().isLoaded("appflux")){done=true;finish();return;}
                    mc.options.hideGui=false;
                    server(p->{
                        var drive=(appeng.blockentity.storage.DriveBlockEntity)p.serverLevel().getBlockEntity(new net.minecraft.core.BlockPos(122,190,0));
                        drive.getInternalInventory().setItemDirect(1,new ItemStack(com.glodblock.github.appflux.common.AFSingletons.FE_CELL_1k));
                        appeng.menu.MenuOpener.open(SpacetimeInventoryTerminalRegistration.MENU.get(),p,appeng.menu.locator.MenuLocators.forPart(terminal));
                    });stage=10;return;
                }
                if(stage==0){
                    if(mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen)mc.setScreen(null);
                    if(mc.screen!=null)return;
                    server(p->{
                        p.closeContainer();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);
                        p.connection.teleport(122.5,191,3.5,180,10);
                        var level=p.serverLevel();var pos=new net.minecraft.core.BlockPos(120,190,0);
                        level.setBlockAndUpdate(pos,appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());
                        appeng.api.parts.PartHelper.setPart(level,pos.east(),null,null,appeng.core.definitions.AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
                        var host=appeng.api.parts.PartHelper.getPartHost(level,pos.east());
                        if(host.getPart(net.minecraft.core.Direction.SOUTH)!=null)host.removePartFromSide(net.minecraft.core.Direction.SOUTH);
                        terminal=appeng.api.parts.PartHelper.setPart(level,pos.east(),net.minecraft.core.Direction.SOUTH,null,SpacetimeInventoryTerminalRegistration.ITEM.get());
                        level.setBlockAndUpdate(pos.east(2),appeng.core.definitions.AEBlocks.DRIVE.block().defaultBlockState());
                        var drive=(appeng.blockentity.storage.DriveBlockEntity)level.getBlockEntity(pos.east(2));
                        var cell=appeng.core.definitions.AEItems.ITEM_CELL_4K.stack();
                        var storage=appeng.api.storage.StorageCells.getCellInventory(cell,null);
                        storage.insert(appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.IRON_INGOT),12345,appeng.api.config.Actionable.MODULATE,appeng.api.networking.security.IActionSource.empty());
                        drive.getInternalInventory().setItemDirect(0,cell);
                        terminal.marker().setItemDirect(0,new ItemStack(net.minecraft.world.item.Items.IRON_INGOT));
                        var ledger=terminal.flows();
                        for(int i=0;i<5;i++){
                            String location=i==0?"minecraft:overworld [122, 190, 0]":i==1?"minecraft:overworld [121, 190, 0] / south":"Synthetic UI fixture "+i;
                            var source=new TerminalFlowTracker.Source("test"+i,"ME Device "+(i+1),location,i%2==0?"ae2:drive":"ae2ts:spacetime_inventory_management_terminal");
                            ledger.record(source,true,1200L*(i+1),level.getGameTime());ledger.record(source,false,600L*(i+1),level.getGameTime());
                        }
                    });stage=1;return;
                }
                if(stage==1){server(p->check(appeng.menu.MenuOpener.open(SpacetimeInventoryTerminalRegistration.MENU.get(),p,appeng.menu.locator.MenuLocators.forPart(terminal)),"Real dedicated menu opens over native AE packets"));stage=2;return;}
                if(!(mc.screen instanceof SpacetimeInventoryScreen screen))return;
                var menu=screen.getMenu();int x=screen.getGuiLeft(),y=screen.getGuiTop();
                if(stage==17){check(screen.mouseClicked(x+20,y+48,0),"Input header click is handled");stage=3;return;}
                if(stage==10){
                    var target=appeng.integration.modules.itemlists.DropTargets.getTargets(screen).getFirst();
                    check(target.drop(new appeng.api.stacks.GenericStack(feKey(),1000)),"AE ingredient drag accepts FE ghost marker through the actual packet");
                    server(p->liveFE=true);stage=11;return;
                }
                if(stage==11){
                    check(TerminalFlowDisplay.markerKey(menu.slots.getFirst().getItem()).equals(feKey()),"Client ghost marker decodes FE resource");
                    if(menu.inputTotal.equals("0"))return;
                    check(!menu.outputTotal.equals("0")&&!menu.displayRows().isEmpty(),"Real FE transactions reach dedicated menu totals and device rows");
                    capture("spacetime-flow-fe-open.png");
                    check(menu.displayRows().getFirst().locatable()&&screen.mouseClicked(x+126,y+74,0),"FE source part exposes working pin button");
                    stage=18;return;
                }
                if(stage==2){
                    check(menu.inputTotal.equals("18000")&&menu.outputTotal.equals("9000")&&menu.inputPages==3&&menu.outputPages==3,"Real menu packets synchronize per-device totals and independent page counts");
                    check(screen.deviceIcon(menu.displayRows().getFirst()).is(appeng.core.definitions.AEBlocks.DRIVE.asItem()),"Device rows resolve synchronized actual block icons");
                    check(menu.displayRows().stream().anyMatch(r->screen.deviceIcon(r).is(SpacetimeInventoryTerminalRegistration.ITEM.get())),"Part devices use their own part item icon rather than the cable");
                    check(menu.slots.getFirst().getItem().is(net.minecraft.world.item.Items.IRON_INGOT),"Native ghost slot syncs marker item");
                    check(menu.slots.getFirst().x==8&&menu.slots.getFirst().y==24,"Single marker sits at upper left");
                    check(appeng.integration.modules.itemlists.DropTargets.getTargets(screen).size()==1,"AE item-list drag integration exposes only the ghost marker");
                    org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().getWindow(),4,4);
                    capture("spacetime-flow-open.png");
                    check(menu.displayRows().getFirst().locatable(),"Real block row exposes enabled locator");
                    check(TerminalFlowLocatorHighlight.visibleAt(0)&&!TerminalFlowLocatorHighlight.visibleAt(500_000_000L)
                            &&TerminalFlowLocatorHighlight.visibleAt(1_000_000_000L)&&!TerminalFlowLocatorHighlight.visibleAt(10_000_000_000L),
                            "Highlight blinks every 500ms and stops exactly at ten seconds");
                    check(screen.mouseClicked(x+126,y+74,0),"Middle map-pin click is handled");stage=14;frames=0;return;
                }
                if(stage==3){
                    capture("spacetime-flow-folded.png");
                    check(screen.mouseClicked(x+258,y+66,0),"Output header follows folded input and page arrow remains clickable");stage=4;frames=0;return;
                }
                if(stage==4){
                    check(menu.outputPage==1&&menu.inputPage==0,"Native action packet changes output page independently");
                    check(menu.displayRows().stream().filter(r->!r.input()).allMatch(r->r.name().equals("ME Device 3")||r.name().equals("ME Device 4")),"Output page shows actual selected device rows");
                    screen.mouseClicked(x+20,y+48,0);stage=5;frames=0;return;
                }
                if(stage==5){capture("spacetime-flow-page.png");check(screen.getGuiTop()>=0,"Compact screen fits current client height");
                    var target=appeng.integration.modules.itemlists.DropTargets.getTargets(screen).getFirst();
                    check(target.drop(new appeng.api.stacks.GenericStack(appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.GOLD_INGOT),64)),"Actual AE ghost drop sends marker update packet");stage=6;frames=0;return;}
                if(stage==6){
                    check(menu.slots.getFirst().getItem().is(net.minecraft.world.item.Items.GOLD_INGOT)&&menu.slots.getFirst().getItem().getCount()==1,"Server returns normalized one-item ghost marker");
                    check(menu.inputTotal.equals("0")&&menu.outputTotal.equals("0")&&menu.displayRows().isEmpty(),"Marker change resets real server ledger and syncs empty statistics");
                    check(menu.getCarried().isEmpty(),"Ghost drop creates no carried item");
                    server(p->{
                        p.closeContainer();p.connection.teleport(121.5,188.88,2.15,180,0);
                        terminal.marker().setItemDirect(0,new ItemStack(net.minecraft.world.item.Items.IRON_INGOT));
                        liveFace=true;negativeFace=false;
                        terminal.getHost().markForUpdate();
                    });mc.options.hideGui=true;stage=7;frames=0;return;
                }
                return;
            }
            if(mc.screen==null)return;
            for(var id:java.util.List.of(SpacetimeInventoryTerminalPart.BASE,SpacetimeInventoryTerminalPart.ON,SpacetimeInventoryTerminalPart.OFF,SpacetimeInventoryTerminalPart.MARKED)){
                var model=mc.getModelManager().getModel(ModelResourceLocation.standalone(id));
                check(model!=mc.getModelManager().getMissingModel(),"Actual part model baked: "+id);
                var quads=model.getQuads(null,null,RandomSource.create());
                check(!quads.isEmpty(),"Model has actual geometry: "+id);
                check(quads.stream().noneMatch(q->q.isTinted()),"All baked faces ignore cable tint: "+id);
                if(id.equals(SpacetimeInventoryTerminalPart.ON)||id.equals(SpacetimeInventoryTerminalPart.MARKED)){
                    check(quads.size()==1,"Powered screen is a single static face");
                    var data=quads.getFirst().getVertices();
                    for(int v=0;v<4;v++)check((data[v*8+6]&0x00f000f0)==0x00f000f0,"Screen vertex is fullbright "+v);
                }
            }
            var item=mc.getItemRenderer().getModel(new ItemStack(SpacetimeInventoryTerminalRegistration.ITEM.get()),null,null,0);
            check(item!=mc.getModelManager().getMissingModel(),"Inventory item model loaded");
            check(item.getQuads(null,null,RandomSource.create()).stream().noneMatch(q->q.isTinted()),"Inventory item uses fixed colours");
            var name=new ItemStack(SpacetimeInventoryTerminalRegistration.ITEM.get()).getHoverName().getString();
            check(name.equals("超时空库存管理终端")||name.equals("Spacetime Inventory Management Terminal"),"Localized item name loaded: "+name);
            var style=appeng.client.gui.style.StyleManager.loadStyleDoc("/screens/terminals/ae2ts_spacetime_inventory.json");
            check(style!=null&&style.getGeneratedBackground().getWidth()==280&&style.getGeneratedBackground().getHeight()==232,"Compact dedicated flow layout loads");
            opened=true;deadline=System.nanoTime()+240_000_000_000L;
            mc.createWorldOpenFlows().openWorld("FlowScreenCheck",mc::stop);
            return;
        }catch(Throwable e){report.append("FAILED ").append(e).append('\n');e.printStackTrace();done=true;}
        finish();
    }
    private static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action){
        var mc=Minecraft.getInstance();var uuid=mc.player.getUUID();work=new java.util.concurrent.CompletableFuture<>();
        mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(uuid));work.complete(null);}catch(Throwable e){work.completeExceptionally(e);}});
    }
    private static void capture(String name)throws Exception{
        var mc=Minecraft.getInstance();try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of(name));}
    }
    private static void finish()throws Exception{
        Files.writeString(Path.of("spacetime-terminal-client-result.txt"),report.toString());
        Minecraft.getInstance().stop();
    }
}
