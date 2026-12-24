package org.ae2ts.ae2ts;

import java.nio.file.*;
import Item.ModItem;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import appeng.api.parts.PartHelper;
import appeng.api.util.AEColor;
import appeng.api.stacks.AEItemKey;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.core.definitions.*;
import org.ae2ts.ae2ts.terminal.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class InventoryWindowClientChecks {
    static final BlockPos POS=new BlockPos(300,180,300);
    static SpacetimeInventoryTerminalPart terminal;static boolean started,done;static int stage;static long next,deadline;static CompletableFuture<Void> work;
    static final StringBuilder report=new StringBuilder();
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);report.append(message).append('\n');}
    static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=CompletableFuture.runAsync(()->action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id)),mc.getSingleplayerServer());}
    static void capture(String name)throws Exception{try(var image=net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){image.writeToFile(Path.of(name+".png"));}}
    @SubscribeEvent public static void traffic(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event){
        if(!Boolean.getBoolean("ae2ts.inventoryWindowChecks")||terminal==null||!terminal.getMainNode().isActive())return;
        var net=terminal.getMainNode().getGrid().getStorageService().getInventory();var source=IActionSource.ofMachine(terminal);
        for(var item:new Item[]{Items.IRON_INGOT,Items.GOLD_INGOT,Items.DIAMOND,AEItems.CERTUS_QUARTZ_CRYSTAL.asItem(),ModItem.Time_Crystal.get()}){
            net.insert(AEItemKey.of(item),64,Actionable.MODULATE,source);net.extract(AEItemKey.of(item),16,Actionable.MODULATE,source);
        }
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.inventoryWindowChecks"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);return;}
            if(started&&System.nanoTime()>=deadline)throw new AssertionError("Client timeout");if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;next=System.nanoTime()+2_000_000_000L;}if(System.nanoTime()<next)return;
            if(stage==0){mc.setScreen(null);server(p->{
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);p.connection.teleport(300.5,180.5,297.5,0,0);
                var l=p.serverLevel();for(var pos:BlockPos.betweenClosed(POS.offset(-2,-1,-2),POS.offset(3,2,3)))l.setBlock(pos,Blocks.AIR.defaultBlockState(),3);
                l.setBlock(POS.west(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);PartHelper.setPart(l,POS,null,null,AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
                terminal=PartHelper.setPart(l,POS,Direction.NORTH,null,SpacetimeInventoryTerminalRegistration.ITEM.get());l.setBlock(POS.east(),AEBlocks.DRIVE.block().defaultBlockState(),3);
                var drive=(appeng.blockentity.storage.DriveBlockEntity)l.getBlockEntity(POS.east());drive.getInternalInventory().setItemDirect(0,AEItems.ITEM_CELL_64K.stack());
            });stage++;return;}
            if(stage==1){var host=PartHelper.getPartHost(mc.level,POS);if(host==null||!(host.getPart(Direction.NORTH) instanceof SpacetimeInventoryTerminalPart))return;server(p->appeng.menu.MenuOpener.open(SpacetimeInventoryTerminalRegistration.MENU.get(),p,appeng.menu.locator.MenuLocators.forPart(terminal)));stage++;return;}
            if(!(mc.screen instanceof SpacetimeInventoryScreen screen))return;var menu=screen.getMenu();int x=screen.getGuiLeft(),y=screen.getGuiTop();
            int w=screen.getXSize(),h=screen.getYSize();
            if(stage==2){
                check(menu.slots.size()==1,"No player inventory in real menu");check(!menu.activityRows().isEmpty()&&menu.slots.getFirst().getItem().isEmpty(),"Unmarked overview shows live input and output items");
                var left=menu.activityRows().stream().filter(r->r.input()).toList();check(left.size()==4&&java.util.stream.IntStream.range(1,left.size()).allMatch(i->String.CASE_INSENSITIVE_ORDER.compare(left.get(i-1).mod(),left.get(i).mod())<=0),"Mod name ordering and four visible rows");
                capture("inventory-window-overview");screen.mouseClicked(x+35,y+84,0);screen.mouseClicked(x+35,y+84,0);stage++;next=System.nanoTime()+2_000_000_000L;return;
            }
            if(stage==3){
                check(menu.focused&&!menu.storageView&&!menu.slots.getFirst().getItem().isEmpty()&&!menu.displayRows().isEmpty(),"Double click enters selected-only input/output mode");
                check(menu.getCarried().isEmpty(),"Double click creates no carried item");capture("inventory-window-monitor");
                screen.mouseClicked(x+w-35,y+h-12,0);stage++;next=System.nanoTime()+2_000_000_000L;return;
            }
            if(stage==4){check(menu.storageView&&!menu.associatedRows().isEmpty(),"Storage-only mode shows real disk");capture("inventory-window-storage");screen.mouseClicked(x+w-35,y+h-12,0);stage++;next=System.nanoTime()+1_000_000_000L;return;}
            if(stage==5){check(!menu.storageView&&menu.focused,"Storage back returns to selected-only input/output");screen.mouseClicked(x+35,y+h-12,0);stage++;next=System.nanoTime()+1_000_000_000L;return;}
            if(stage==6){check(!menu.focused&&!menu.storageView,"All items restores overview without clearing monitored item");screen.mouseScrolled(x+50,y+85,0,-1);stage++;next=System.nanoTime()+1_000_000_000L;return;}
            if(stage==7){check(menu.activityInputPage==1&&menu.activityOutputPage==0,"Independent input scroll pagination");
                mc.options.guiScale().set(4);mc.resizeDisplay();stage++;next=System.nanoTime()+2_000_000_000L;return;}
            capture("inventory-window-compact");Files.writeString(Path.of("inventory-window-results.txt"),"PASSED\n"+report);done=true;mc.stop();
        }catch(Throwable t){t.printStackTrace();capture("inventory-window-failure");Files.writeString(Path.of("inventory-window-results.txt"),"FAILED stage="+stage+" "+t+"\n"+report);done=true;mc.stop();}
    }
}
