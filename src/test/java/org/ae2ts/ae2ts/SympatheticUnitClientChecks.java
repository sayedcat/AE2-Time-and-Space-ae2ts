package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.neural.*;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class SympatheticUnitClientChecks {
    private static final BlockPos POS=new BlockPos(0,190,0);
    private static final StringBuilder report=new StringBuilder();private static CompletableFuture<Void> work;
    private static int stage;private static boolean started,done;private static long deadline,next;
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);report.append("PASS ").append(message).append('\n');}
    private static void server(java.util.function.Consumer<ServerPlayer> f){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{f.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable t){work.completeExceptionally(t);}});}
    private static void camera(){var mc=Minecraft.getInstance();var eye=new Vec3(.5,190.9,4.1);var v=Vec3.atCenterOf(POS).subtract(eye);mc.player.setPos(eye.x,eye.y-mc.player.getEyeHeight(),eye.z);mc.player.setDeltaMovement(Vec3.ZERO);mc.player.setYRot((float)Math.toDegrees(Math.atan2(-v.x,v.z)));mc.player.setXRot((float)-Math.toDegrees(Math.atan2(v.y,Math.sqrt(v.x*v.x+v.z*v.z))));}
    private static boolean jade(String status){
        if(!(snownee.jade.impl.ObjectDataCenter.get() instanceof snownee.jade.api.BlockAccessor accessor)||!accessor.getPosition().equals(POS))return false;
        var data=snownee.jade.impl.ObjectDataCenter.getServerData();if(data==null||!status.equals(data.getString("ae2ts:device_status")))return false;
        var tooltip=new snownee.jade.impl.Tooltip();org.ae2ts.ae2ts.integration.jade.TimeMachineJadePlugin.Provider.INSTANCE.appendTooltip(tooltip,accessor,null);
        var text=(status.equals("online")?appeng.core.localization.InGameTooltip.DeviceOnline:appeng.core.localization.InGameTooltip.DeviceOffline).text().getString();
        check(tooltip.getMessage().contains(text),"Actual Jade synchronized localized device "+status+" line");return true;
    }
    private static void capture(String file)throws Exception{try(var im=net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){im.writeToFile(Path.of(file));}}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.neuralCheck"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("NeuralCheck",mc::stop);return;}
            if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
            if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
            if(stage>0){camera();mc.setScreen(null);}
            if(work!=null){if(!work.isDone())return;work.join();work=null;next=System.nanoTime()+3_000_000_000L;}
            if(System.nanoTime()<next)return;
            if(stage==0){server(p->{
                var l=p.serverLevel();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);p.setInvulnerable(true);p.closeContainer();
                for(int x=-3;x<=4;x++)for(int y=188;y<=193;y++)for(int z=-3;z<=5;z++)l.setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),2);
                for(int x=-3;x<=4;x++)for(int z=-3;z<=5;z++)l.setBlock(new BlockPos(x,189,z),Blocks.SMOOTH_STONE.defaultBlockState(),2);
                l.setBlock(POS,SympatheticRegistration.BLOCK.get().defaultBlockState().setValue(org.ae2ts.ae2ts.neural.SympatheticBlock.FACING,Direction.SOUTH),3);
                l.setBlock(POS.below(),appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
                p.connection.teleport(.5,189.28,4.1,180,6);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,net.minecraft.world.item.ItemStack.EMPTY);
            });stage=1;return;}
            if(stage==1){
                var state=SympatheticRegistration.BLOCK.get().defaultBlockState();var names=new String[]{"bottom","top","front","back","left","right"};
                for(var dir:Direction.values()){
                    var model=mc.getBlockRenderer().getBlockModel(state);var quads=model.getQuads(state,dir,mc.level.random);
                    check(quads.size()==1&&quads.getFirst().getSprite().contents().name().toString().equals("ae2ts:block/me_sympathetic_unit/"+names[dir.ordinal()]),"Actual baked face sprite "+dir);
                }
                var item=mc.getItemRenderer().getModel(SympatheticRegistration.ITEM.toStack(),mc.level,mc.player,0);check(!item.isCustomRenderer()&&!item.getParticleIcon().contents().name().getPath().contains("missing"),"Native item model and particle resolve");
                long count=Ae2ts.EXAMPLE_TAB.get().getDisplayItems().stream().filter(s->s.is(SympatheticRegistration.ITEM.get())).count();
                // Rebuild creative contents before querying the current tab cache.
                net.minecraft.world.item.CreativeModeTabs.tryRebuildTabContents(mc.player.connection.enabledFeatures(),true,mc.level.registryAccess());
                count=Ae2ts.EXAMPLE_TAB.get().getDisplayItems().stream().filter(s->s.is(SympatheticRegistration.ITEM.get())).count();check(count==1,"Creative tab contains machine exactly once");
                var missing=(snownee.jade.api.BlockAccessor)java.lang.reflect.Proxy.newProxyInstance(SympatheticUnitClientChecks.class.getClassLoader(),new Class[]{snownee.jade.api.BlockAccessor.class},(p,m,a)->m.getName().equals("getServerData")?new net.minecraft.nbt.CompoundTag():m.getName().equals("getBlockEntity")?mc.level.getBlockEntity(POS):null);
                var tooltip=new snownee.jade.impl.Tooltip();org.ae2ts.ae2ts.integration.jade.TimeMachineJadePlugin.Provider.INSTANCE.appendTooltip(tooltip,missing,null);
                check(tooltip.getMessage().contains(appeng.core.localization.InGameTooltip.DeviceOffline.text().getString()),"Missing Jade server data defaults offline");stage=2;return;
            }
            if(stage==2){if(!jade("online"))return;capture("online.png");server(p->p.serverLevel().removeBlock(POS.below(),false));stage=3;return;}
            if(stage==3){if(!jade("offline"))return;capture("offline.png");Files.writeString(Path.of("result.txt"),report+"PASS completed\n");done=true;mc.stop();}
        }catch(Throwable t){t.printStackTrace();Files.writeString(Path.of("result.txt"),report+"FAILED "+t);done=true;mc.stop();}
    }
}
