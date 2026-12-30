package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.*;
import appeng.api.stacks.*;
import appeng.client.gui.me.crafting.CraftingCPUScreen;
import appeng.client.gui.style.StyleManager;
import appeng.menu.me.crafting.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.crafting.amount.*;
import org.ae2ts.ae2ts.mixin.CraftingCPUScreenAccessor;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class InstantStatusClientChecks {
    static boolean started,done;static int stage,frames;static long deadline;static CraftingCPUScreen<?> screen;
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.instantStatusChecks"))return;
        var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+180_000_000_000L;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(started)check(System.nanoTime()<deadline,"Client timed out");
            if(mc.player==null||mc.level==null||mc.getOverlay()!=null||++frames<20)return;frames=0;
            var iron=AEItemKey.of(Items.IRON_INGOT);var gold=AEItemKey.of(Items.GOLD_INGOT);var diamond=AEItemKey.of(Items.DIAMOND);var zero=ExactCount.ZERO;
            if(stage++==0){
                var host=appeng.core.definitions.AEBlocks.INTERFACE.block().newBlockEntity(BlockPos.ZERO,appeng.core.definitions.AEBlocks.INTERFACE.block().defaultBlockState());
                var menu=new CraftingCPUMenu(CraftingCPUMenu.TYPE,70,mc.player.getInventory(),host);mc.player.containerMenu=menu;
                screen=new CraftingCPUScreen<>(menu,mc.player.getInventory(),Component.literal("Instant status identity"),StyleManager.loadStyleDoc("/screens/crafting_cpu.json"));mc.setScreen(screen);
                screen.postUpdate(new CraftingStatus(true,0,100,100,List.of(new CraftingStatusEntry(0,iron,100,0,0),new CraftingStatusEntry(1,gold,0,0,100),new CraftingStatusEntry(2,diamond,0,0,100)),false));
                return;
            }
            // Reuse native serials with a different visual order, as happens at the click.
            var completed=new ExactStatusEntry(0,gold,zero,zero,zero,true,true);
            var pending=new ExactStatusEntry(1,diamond,zero,zero,ExactCount.of(100),true);
            var stored=new ExactStatusEntry(2,iron,ExactCount.of(100),zero,zero,true);
            var rows=new ArrayList<CraftingStatusEntry>(List.of(completed,pending,stored));Collections.sort(rows);
            check(rows.equals(List.of(pending,stored,completed)),"Completed entries sort after unfinished entries, preserving within-group serials");
            var buffer=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),mc.level.registryAccess());
            try{new CraftingStatus(true,0,100,100,rows,true).write(buffer);screen.postUpdate(CraftingStatus.read(buffer));}finally{buffer.release();}
            var actual=((CraftingCPUScreenAccessor)screen).ae2ts$getVisualEntries();
            check(actual.stream().map(CraftingStatusEntry::getWhat).toList().equals(List.of(diamond,iron,gold)),"Full snapshot replaces old icons and keeps completed entries at the tail");
            check(actual.getLast() instanceof ExactStatusEntry exact&&exact.completed,"Completed metadata survives real screen update");
            var tableField=CraftingCPUScreen.class.getDeclaredField("table");tableField.setAccessible(true);var table=tableField.get(screen);
            var color=table.getClass().getDeclaredMethod("getEntryBackgroundColor",CraftingStatusEntry.class);color.setAccessible(true);
            check((int)color.invoke(table,pending)==(appeng.api.util.AEColor.YELLOW.blackVariant|0x5A000000),"Queued is yellow");
            check((int)color.invoke(table,stored)==0,"Existing material uses base gray");
            check((int)color.invoke(table,completed)==(appeng.api.util.AEColor.GREEN.blackVariant|0x5A000000),"Completed is green");
            check(((CraftingCPUScreenAccessor)screen).ae2ts$getSuspendButton().getMessage().getString().equals(appeng.core.localization.GuiText.Resume.text().getString()),"Resume button still updates");
            screen.postUpdate(new CraftingStatus(true,0,100,100,rows,false));
            check(((CraftingCPUScreenAccessor)screen).ae2ts$getVisualEntries().stream().map(CraftingStatusEntry::getWhat).toList().equals(List.of(diamond,iron,gold)),"Repeated snapshots retain queue and completed tail");
            screen.postUpdate(CraftingStatus.EMPTY);
            check(((CraftingCPUScreenAccessor)screen).ae2ts$getVisualEntries().isEmpty(),"End/switch clears previous icons");
            Files.writeString(Path.of("instant-status-results.txt"),"PASSED: actual screen/codec queue order, completed tail, yellow queued/gray stored/green completed, icon identities, resume and clear verified\n");done=true;mc.stop();
        }catch(Throwable error){error.printStackTrace();Files.writeString(Path.of("instant-status-results.txt"),"FAILED "+error);done=true;mc.stop();}
    }
}
