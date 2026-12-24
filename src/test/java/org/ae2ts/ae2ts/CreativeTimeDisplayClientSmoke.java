package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.*;
import appeng.api.storage.StorageCells;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.client.gui.me.common.*;
import appeng.core.definitions.*;
import appeng.menu.MenuOpener;
import appeng.menu.locator.MenuLocators;
import appeng.menu.me.common.MEStorageMenu;
import appeng.parts.reporting.ItemTerminalPart;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.storage.*;
import org.ae2ts.ae2ts.substance.TimeKey;
import java.nio.file.*;
import java.util.concurrent.CompletableFuture;

/** Actual terminal menu synchronization and rendering, including a saturated finite replacement. */
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class CreativeTimeDisplayClientSmoke {
    private static boolean started,done;
    private static int stage,frames;
    private static long deadline;
    private static CompletableFuture<Void> work;
    private static final BlockPos POS=new BlockPos(120,190,0);
    private static ItemTerminalPart terminal;
    private static void check(boolean value,String reason){if(!value)throw new AssertionError(reason);}
    private static void server(java.util.function.Consumer<ServerPlayer> action){
        var mc=Minecraft.getInstance();var uuid=mc.player.getUUID();work=new CompletableFuture<>();
        mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(uuid));work.complete(null);}catch(Throwable e){work.completeExceptionally(e);}});
    }
    private static String amount(MEStorageScreen<?> screen,AEKey key,long amount,AmountFormat format)throws Exception{
        var method=java.util.Arrays.stream(MEStorageScreen.class.getDeclaredMethods())
                .filter(m->m.getName().endsWith("ae2ts$amount")&&m.getParameterCount()==4).findFirst().orElseThrow();
        method.setAccessible(true);
        Operation<String> original=args->((AEKey)args[0]).formatAmount((Long)args[1],(AmountFormat)args[2]);
        return (String)method.invoke(screen,key,amount,format,original);
    }
    private static void capture(String filename,boolean tooltip)throws Exception{
        var mc=Minecraft.getInstance();var graphics=new GuiGraphics(mc,mc.renderBuffers().bufferSource());
        if(tooltip)graphics.renderTooltip(mc.font,ModItem.CREATIVE_TIME_CELL.toStack(),mc.getWindow().getGuiScaledWidth()/2+80,100);
        graphics.flush();
        try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of(filename));}
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.creativeDisplaySmoke"))return;
        var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("ArraySubmissionSmoke",mc::stop);}
            if(started)check(System.nanoTime()<deadline,"Timeout stage="+stage);
            if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<70)return;
            if(stage==0){
                server(p->{p.closeContainer();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);p.getAbilities().flying=true;p.onUpdateAbilities();p.connection.teleport(122.5,191,3.5,180,10);
                    var level=p.serverLevel();level.setBlockAndUpdate(POS,AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());
                    level.setBlockAndUpdate(POS.east(),AEBlocks.DRIVE.block().defaultBlockState());
                    PartHelper.setPart(level,POS.east(2),null,null,AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
                    terminal=PartHelper.setPart(level,POS.east(2),Direction.SOUTH,null,AEParts.TERMINAL.get());
                    ((DriveBlockEntity)level.getBlockEntity(POS.east())).getInternalInventory().setItemDirect(0,ModItem.CREATIVE_TIME_CELL.toStack());
                });stage=1;return;
            }
            if(stage==1){server(p->check(MenuOpener.open(MEStorageMenu.TYPE,p,MenuLocators.forPart(terminal)),"Open real terminal"));stage=2;return;}
            if(!(mc.screen instanceof MEStorageScreen<?> screen))return;
            var entry=screen.getMenu().slots.stream().filter(s->s instanceof RepoSlot r&&r.getEntry()!=null&&r.getEntry().getWhat()==TimeKey.INSTANCE).map(s->((RepoSlot)s).getEntry()).findFirst();
            if(entry.isEmpty())return;
            check(entry.get().getStoredAmount()==Long.MAX_VALUE,"Network long mB count is unchanged");
            var creative=((CreativeTimeDisplay)screen.getMenu()).ae2ts$hasCreativeTime();
            if(stage==2){
                check(creative,"Server creative source metadata synchronized to actual client menu");
                check(amount(screen,TimeKey.INSTANCE,Long.MAX_VALUE,AmountFormat.SLOT).equals(new CreativeTimeCellTooltip(Long.MAX_VALUE).amountLabel()),"Terminal and tooltip both 9.2E");
                check(amount(screen,TimeKey.INSTANCE,1000,AmountFormat.SLOT).equals("1"),"Finite quantities keep mB conversion");
                capture("creative-time-unified.png",true);
                server(p->{var stack=ModItem.TIME_STORAGE_CELL_LONG_MAX.toStack();StorageCells.getCellInventory(stack,null).insert(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.MODULATE,IActionSource.empty());
                    ((DriveBlockEntity)p.serverLevel().getBlockEntity(POS.east())).getInternalInventory().setItemDirect(0,stack);
                });stage=3;return;
            }
            if(stage==3){
                check(!creative,"Removing creative source clears client metadata even when amount stays Long.MAX_VALUE");
                check(amount(screen,TimeKey.INSTANCE,Long.MAX_VALUE,AmountFormat.SLOT).equals(TimeKey.INSTANCE.formatAmount(Long.MAX_VALUE,AmountFormat.SLOT)),"Saturated finite source retains true 9.2P");
                capture("finite-time-unified.png",false);
                server(p->{var inv=((DriveBlockEntity)p.serverLevel().getBlockEntity(POS.east())).getInternalInventory();inv.setItemDirect(0,ModItem.CREATIVE_TIME_CELL.toStack());inv.setItemDirect(1,ModItem.CREATIVE_TIME_CELL.toStack());});stage=4;return;
            }
            if(stage==4){
                check(creative&&amount(screen,TimeKey.INSTANCE,Long.MAX_VALUE,AmountFormat.SLOT).equals("9.2E"),"Multiple creative cells restore full B display without count overflow");
                Files.writeString(Path.of("creative-display-client-result.txt"),"PASSED: real terminal server/client GUI sync, 9.2E matches creative tooltip; actual long mB unchanged; removal and saturated finite replacement restores 9.2P; multiple creative cells restore 9.2E; screenshots captured.");done=true;mc.stop();
            }
        }catch(Throwable e){e.printStackTrace();Files.writeString(Path.of("creative-display-client-result.txt"),"FAILED stage="+stage+": "+e);done=true;mc.stop();}
    }
}
