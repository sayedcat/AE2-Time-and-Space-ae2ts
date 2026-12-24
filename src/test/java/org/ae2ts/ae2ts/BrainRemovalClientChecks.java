package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class BrainRemovalClientChecks {
    private static boolean opened,done,driving;
    private static int stage,ticks;private static long deadline;
    private static CompletableFuture<Void> work;private static final StringBuilder report=new StringBuilder();
    private static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);report.append("PASS ").append(text).append('\n');}
    private static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action){
        var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();
        mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable e){work.completeExceptionally(e);}});
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        if(!Boolean.getBoolean("ae2ts.brainRemovalChecks")||!driving||done)return;
        var mc=Minecraft.getInstance();mc.options.keyShift.setDown(true);mc.options.keyUse.setDown(true);
        if(mc.player!=null){mc.player.setShiftKeyDown(true);mc.player.setXRot(-90);}
        ticks++;
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(!Boolean.getBoolean("ae2ts.brainRemovalChecks")||done)return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!opened&&mc.screen!=null&&mc.getOverlay()==null){opened=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);return;}
            if(opened&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
            if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;}
            if(stage==0){mc.setScreen(null);server(p->{p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.getInventory().clearContent();p.setNoGravity(true);p.getAbilities().flying=true;p.onUpdateAbilities();p.connection.teleport(500,240,500,0,-90);
                var record=new net.minecraft.nbt.CompoundTag();record.put("Stack",new ItemStack(Ae2ts.BRAIN_INTERFACE.get()).save(p.registryAccess()));p.getPersistentData().put("Ae2tsBrainImplant",record);
            });stage=1;return;}
            if(stage==1){ticks=0;driving=true;stage=2;return;}
            if(stage==2&&ticks>=30){driving=false;mc.options.keyUse.setDown(false);server(p->check(BrainInterfaceManager.hasImplant(p),"Real held-key packets do not remove at 1.5 seconds"));stage=3;return;}
            if(stage==3){ticks=0;driving=true;stage=4;return;}
            if(stage==4&&ticks>=85){driving=false;mc.options.keyUse.setDown(false);mc.options.keyShift.setDown(false);server(p->{check(!BrainInterfaceManager.hasImplant(p),"Real client input and registered network packets remove after sustained 3 seconds");check(p.getInventory().items.stream().filter(s->s.is(Ae2ts.BRAIN_INTERFACE.get())).mapToInt(ItemStack::getCount).sum()==1,"Actual client/server removal returns exactly one item");});stage=5;return;}
            if(stage==5){Files.writeString(Path.of("brain-removal-results.txt"),"PASSED\n"+report);done=true;mc.stop();}
        }catch(Throwable ex){Files.writeString(Path.of("brain-removal-results.txt"),"FAILED "+ex+"\n"+report);ex.printStackTrace();done=true;mc.stop();}
    }
}
