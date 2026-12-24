package org.ae2ts.ae2ts;

import appeng.api.parts.PartHelper;
import appeng.core.definitions.*;
import appeng.menu.MenuOpener;
import appeng.menu.locator.MenuLocators;
import appeng.menu.me.items.PatternEncodingTermMenu;
import appeng.parts.encoding.PatternEncodingTerminalPart;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import java.nio.file.*;
import java.util.concurrent.CompletableFuture;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class PatternTerminalOpenClientSmoke {
    private static boolean started,done;private static int stage,frames;private static long deadline;
    private static CompletableFuture<Void> work;private static PatternEncodingTerminalPart terminal;
    private static final StringBuilder report=new StringBuilder();
    private static final BlockPos POS=new BlockPos(300,190,0);
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);report.append("PASS ").append(message).append('\n');}
    private static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action){
        var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();
        mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable e){e.printStackTrace();work.completeExceptionally(e);}});
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.patternTerminalSmoke"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+180_000_000_000L;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(!started||mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
            if(System.nanoTime()>deadline)throw new AssertionError("Timeout stage="+stage+", screen="+mc.screen);
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<60)return;frames=0;
            if(stage==0){server(p->{p.closeContainer();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.connection.teleport(300.5,191,5.5,180,0);var pos=new BlockPos(300,190,0);
                PartHelper.setPart(p.serverLevel(),pos,null,null,AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
                terminal=PartHelper.setPart(p.serverLevel(),pos,Direction.SOUTH,null,AEParts.PATTERN_ENCODING_TERMINAL.get());
                p.level().setBlockAndUpdate(pos.above(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());
                p.level().setBlockAndUpdate(pos.west(),AEBlocks.DRIVE.block().defaultBlockState());
                ((appeng.blockentity.storage.DriveBlockEntity)p.level().getBlockEntity(pos.west())).getInternalInventory().setItemDirect(0,Item.ModItem.CREATIVE_TIME_CELL.toStack());
                p.level().setBlockAndUpdate(pos.east(),AEBlocks.WIRELESS_ACCESS_POINT.block().defaultBlockState());
                var ap=(appeng.blockentity.networking.WirelessAccessPointBlockEntity)p.level().getBlockEntity(pos.east());
                appeng.api.orientation.BlockOrientation.get(Direction.EAST).setOn(ap);
            });stage=1;return;}
            if(stage==1){server(p->{check(MenuOpener.open(PatternEncodingTermMenu.TYPE,p,MenuLocators.forPart(terminal)),"Actual wired menu opened on server");});stage=2;return;}
            if(stage==2){check(mc.screen instanceof appeng.client.gui.me.items.PatternEncodingTermScreen,"Actual wired screen remains open after synchronization");
                check(((org.ae2ts.ae2ts.storage.CreativeTimeDisplay)mc.player.containerMenu).ae2ts$hasCreativeTime(),"Wired creative time flag synchronized alongside BatchCraft fields");
                try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("wired.png"));}
                server(p->{check(p.containerMenu instanceof PatternEncodingTermMenu,"Server menu remains open");encode(p);p.closeContainer();
                    var item=(net.minecraft.world.item.Item)ClassFor.field("de.mari_023.ae2wtlib.AE2wtlibItems","PATTERN_ENCODING_TERMINAL");
                    var stack=new net.minecraft.world.item.ItemStack(item);
                    ((appeng.items.tools.powered.WirelessTerminalItem)item).injectAEPower(stack,100000,appeng.api.config.Actionable.MODULATE);
                    appeng.items.tools.powered.WirelessTerminalItem.LINKABLE_HANDLER.link(stack,GlobalPos.of(p.level().dimension(),POS.east()));
                    p.getInventory().setItem(0,stack);p.getInventory().selected=0;
                });stage=3;return;}
            if(stage==3){server(p->{p.getMainHandItem().getItem().use(p.level(),p,net.minecraft.world.InteractionHand.MAIN_HAND);check(p.containerMenu instanceof PatternEncodingTermMenu,"Real wireless item use opens encoding menu");});stage=4;return;}
            if(stage==4){check(mc.player.containerMenu.getClass().getName().equals("de.mari_023.ae2wtlib.wet.WETMenu"),"Actual wireless menu remains open after synchronization");
                check(mc.screen instanceof appeng.client.gui.me.items.PatternEncodingTermScreen,"Actual wireless screen rendered");
                check(((org.ae2ts.ae2ts.storage.CreativeTimeDisplay)mc.player.containerMenu).ae2ts$hasCreativeTime(),"Wireless creative time flag synchronized");
                try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("wireless.png"));}
                server(p->{encode(p);((appeng.blockentity.storage.DriveBlockEntity)p.level().getBlockEntity(POS.west())).getInternalInventory().clear();});stage=5;return;}
            if(stage==5){check(!((org.ae2ts.ae2ts.storage.CreativeTimeDisplay)mc.player.containerMenu).ae2ts$hasCreativeTime(),"Removing creative cell clears wireless client flag");done=true;Files.writeString(Path.of("result.txt"),report);mc.stop();}
        }catch(Throwable e){e.printStackTrace();done=true;Files.writeString(Path.of("result.txt"),report+"FAILED stage="+stage+" "+e);mc.stop();}
    }
    private static void encode(net.minecraft.server.level.ServerPlayer p){
        var menu=(PatternEncodingTermMenu)p.containerMenu;var host=(appeng.helpers.IPatternTerminalMenuHost)menu.getHost();var logic=host.getLogic();
        logic.setMode(appeng.parts.encoding.EncodingMode.PROCESSING);menu.broadcastChanges();
        logic.getEncodedInputInv().setStack(0,new appeng.api.stacks.GenericStack(appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.COBBLESTONE),1));
        logic.getEncodedOutputInv().setStack(0,new appeng.api.stacks.GenericStack(appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.STONE),1));
        logic.getBlankPatternInv().setItemDirect(0,AEItems.BLANK_PATTERN.stack());menu.encode();
        var pattern=appeng.api.crafting.PatternDetailsHelper.decodePattern(logic.getEncodedPatternInv().getStackInSlot(0),p.level());
        check(pattern!=null&&pattern.getPrimaryOutput().what().equals(appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.STONE)),"Actual processing pattern encodes on "+menu.getClass().getSimpleName());
    }
    private static final class ClassFor {static Object field(String name,String field){try{return Class.forName(name).getField(field).get(null);}catch(ReflectiveOperationException e){throw new RuntimeException(e);}}}
}

