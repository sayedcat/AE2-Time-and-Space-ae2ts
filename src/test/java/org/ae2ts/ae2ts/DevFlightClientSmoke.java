package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.ae2ts.ae2ts.equipment.travel.*;
import org.ae2ts.ae2ts.genesis.*;

/** Real IDEA mod list and saved-world copy. No synthetic trigger calls. */
@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class DevFlightClientSmoke {
    private static boolean started,done;private static int stage,frames,moves;private static long deadline,maxMove;
    private static CompletableFuture<Void> work;private static final StringBuilder report=new StringBuilder();
    private static void check(boolean b,String text){if(!b)throw new AssertionError(text);report.append("PASS ").append(text).append('\n');}
    private static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> f){
        var mc=Minecraft.getInstance();var s=mc.getSingleplayerServer();var id=mc.player.getUUID();work=new CompletableFuture<>();
        s.execute(()->{try{f.accept(s.getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable t){work.completeExceptionally(t);}});
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event)throws Exception {
        if(done||!Boolean.getBoolean("ae2ts.devFlightSmoke"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try {
            if(!started&&mc.screen!=null&&mc.getOverlay()==null){started=true;deadline=System.nanoTime()+600_000_000_000L;mc.createWorldOpenFlows().openWorld("DevSource",mc::stop);return;}
            if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
            if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<10)return;frames=0;
            if(stage==0){mc.setScreen(null);server(p->{
                check(TravelArmorModules.tier(p.getItemBySlot(EquipmentSlot.CHEST))==4,"Original IDEA saved armor contains photon tier, which cannot trigger Genesis");
                var collapse=p.server.getLevel(org.ae2ts.ae2ts.dimension.TimeCollapseDimension.KEY);check(collapse!=null,"Actual development world has Collapse dimension");
                p.getInventory().setItem(0,new ItemStack(TravelArmorModules.module(5)));check(TravelArmorModules.handle(p,5,p.getItemBySlot(EquipmentSlot.CHEST).copy()),"Install actual FTL module through production installer in world copy");
                p.teleportTo(collapse,0.5,70,0.5,45,0);p.setOnGround(false);p.getAbilities().mayfly=true;p.getAbilities().flying=true;p.onUpdateAbilities();
                p.setHealth(20);p.setInvulnerable(true);for(int i=0;i<480;i++)TravelFtlFlight.advance(p);
                check(TravelFtlFlight.speed(p).intValueExact()==131072,"Production acceleration reaches threshold in actual development world");
            });stage=1;return;}
            if(stage==1){
                if(!mc.level.dimension().equals(org.ae2ts.ae2ts.dimension.TimeCollapseDimension.KEY)||TravelFtlClient.speed().intValue()<131072)return;
                var p=mc.player;p.setOnGround(false);p.getAbilities().flying=true;p.setYRot(45);p.setJumping(false);p.input.shiftKeyDown=false;
                var before=p.position();long start=System.nanoTime();p.travel(new Vec3(1,0,1));long elapsed=System.nanoTime()-start;maxMove=Math.max(maxMove,elapsed);
                check(p.position().distanceTo(before)<=16.000001,"Actual client high-speed diagonal travel remains bounded");
                if(++moves>=4){report.append("MEASURE max actual client travel ns=").append(maxMove).append('\n');stage=2;}
                return;
            }
            if(stage==2){
                if(mc.getSingleplayerServer().getWorldData().getLevelName().equals("创世纪")){
                    server(p->{check(p.level().dimension().equals(net.minecraft.world.level.Level.OVERWORLD),"Actual IDEA mod environment creates and enters new Genesis overworld");check(TravelArmorModules.tier(p.getItemBySlot(EquipmentSlot.CHEST))==5,"FTL equipment preserved");check(TravelFtlFlight.speed(p).intValueExact()==2,"Speed resets in Genesis");});stage=3;
                }
                return;
            }
            if(stage==3){Files.writeString(Path.of("result.txt"),report+"PASS completed\n");done=true;mc.stop();}
        }catch(Throwable t){t.printStackTrace();Files.writeString(Path.of("result.txt"),report+"FAIL stage="+stage+" "+t);done=true;mc.stop();}
    }
}
