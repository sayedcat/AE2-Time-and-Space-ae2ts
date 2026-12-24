package org.ae2ts.ae2ts;

import appeng.api.parts.PartHelper;
import appeng.core.definitions.*;
import appeng.menu.SlotSemantics;
import appeng.menu.locator.MenuLocators;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.substance.TimeKey;
import org.ae2ts.ae2ts.integration.jei.TimeJeiPlugin;
import java.nio.file.*;

/** Actual JEI ghost-drop -> packet -> saved config -> creative-drive stocking, in a disposable world. */
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class CreativeTimeStockClientSmoke {
    private static boolean started, setup, done;
    private static volatile boolean ready, complete;
    private static volatile Throwable failure;
    private static final java.util.List<TimeTechInterfaceHost> hosts=new java.util.ArrayList<>();
    private static int variant, stage, frames;
    private static void check(boolean test,String message){if(!test)throw new AssertionError(message);}
    private static void open(net.minecraft.server.MinecraftServer server){
        var player=server.getPlayerList().getPlayers().getFirst();
        var host=hosts.get(variant);
        host.openMenu(player,host instanceof TimeTechInterfacePart part?MenuLocators.forPart(part):MenuLocators.forBlockEntity(host.getBlockEntity()));
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.creativeStockSmoke"))return;
        var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(failure!=null)throw new AssertionError("Server check",failure);
            if(!started&&mc.getOverlay()==null){started=true;mc.createWorldOpenFlows().openWorld("ArraySubmissionSmoke",mc::stop);}
            if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
            if(!setup){
                setup=true;
                mc.getSingleplayerServer().execute(()->{
                    try{
                        var server=mc.getSingleplayerServer();var player=server.getPlayerList().getPlayers().getFirst();var level=player.serverLevel();
                        var base=player.blockPosition().offset(0,2,4);player.teleportTo(base.getX(),base.getY(),base.getZ()-2);
                        level.setBlockAndUpdate(base,AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());
                        var cablePos=base.east();
                        PartHelper.setPart(level,cablePos,null,null,AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
                        hosts.add(PartHelper.setPart(level,cablePos,Direction.UP,null,TimeTechInterfaceRegistration.TIME_PART.get()));
                        hosts.add(PartHelper.setPart(level,cablePos,Direction.NORTH,null,TimeTechInterfaceRegistration.CATCHUP_PART.get()));
                        hosts.add(PartHelper.setPart(level,cablePos,Direction.SOUTH,null,TimeTechInterfaceRegistration.SURPASS_PART.get()));
                        var blocks=java.util.List.of(TimeTechInterfaceRegistration.TIME_BLOCK.get(),TimeTechInterfaceRegistration.CATCHUP_BLOCK.get(),TimeTechInterfaceRegistration.SURPASS_BLOCK.get());
                        for(int i=0;i<3;i++){level.setBlockAndUpdate(base.east(i+2),blocks.get(i).defaultBlockState());hosts.add((TimeTechInterfaceBlockEntity)level.getBlockEntity(base.east(i+2)));}
                        level.setBlockAndUpdate(base.east(5),AEBlocks.DRIVE.block().defaultBlockState());
                        var drive=(appeng.blockentity.storage.DriveBlockEntity)level.getBlockEntity(base.east(5));
                        drive.getInternalInventory().setItemDirect(0,Item.ModItem.CREATIVE_TIME_CELL.toStack());
                        ready=true;
                    }catch(Throwable e){failure=e;}
                });return;
            }
            if(!ready)return;
            if(stage==0){
                if(++frames<180)return;frames=0;stage=1;
                mc.getSingleplayerServer().execute(()->{try{open(mc.getSingleplayerServer());}catch(Throwable e){failure=e;}});return;
            }
            if(stage==1){
                if(!(mc.screen instanceof TimeTechInterfaceScreen screen))return;
                var handlerClass=Class.forName("tamaized.ae2jeiintegration.integration.modules.jei.GhostIngredientHandler");
                var constructor=handlerClass.getDeclaredConstructor();constructor.setAccessible(true);var handler=constructor.newInstance();
                var method=handlerClass.getDeclaredMethod("getTargetsTyped",appeng.client.gui.AEBaseScreen.class,mezz.jei.api.ingredients.ITypedIngredient.class,boolean.class);method.setAccessible(true);
                var ingredient=new mezz.jei.api.ingredients.ITypedIngredient<TimeKey>(){
                    public mezz.jei.api.ingredients.IIngredientType<TimeKey> getType(){return TimeJeiPlugin.TYPE;}
                    public TimeKey getIngredient(){return TimeKey.INSTANCE;}
                    public mezz.jei.api.ingredients.ITypedIngredient<TimeKey> normalize(mezz.jei.api.ingredients.IIngredientHelper<TimeKey> helper){return this;}
                };
                @SuppressWarnings("unchecked") var targets=(java.util.List<mezz.jei.api.gui.handlers.IGhostIngredientHandler.Target<TimeKey>>)method.invoke(handler,screen,ingredient,false);
                check(targets.size()==9,"Time drag must expose all nine config slots, variant="+variant+" got="+targets.size());
                targets.getFirst().accept(TimeKey.INSTANCE);
                // A second drop must retain a meaningful request instead of clearing a zero-amount icon.
                targets.getFirst().accept(TimeKey.INSTANCE);
                stage=2;frames=0;return;
            }
            if(stage==2){
                if(++frames<180)return;stage=3;frames=0;
                mc.getSingleplayerServer().execute(()->{
                    try{
                        var host=hosts.get(variant);
                        check(host.getConfig().getKey(0)==TimeKey.INSTANCE&&host.getConfig().getAmount(0)==1000,"Ghost drop must save a 1 B time request on server");
                        check(host.getStorage().getKey(0)==TimeKey.INSTANCE&&host.getStorage().getAmount(0)==1000,"Creative drive must actually replenish requested time");
                        System.out.println("AE2TS_CREATIVE_TIME_GHOST_STOCK_PASSED "+variant);
                        complete=true;
                    }catch(Throwable e){failure=e;}
                });return;
            }
            if(stage==3&&complete){
                complete=false;
                if(++variant<6){stage=0;frames=150;return;}
                Files.writeString(Path.of("creative-time-stock-result.txt"),"PASSED: JEI time ghost drops save real 1 B configuration and automatically stock from a creative time cell for all three blocks and three parts, including repeated drops.");
                done=true;mc.stop();
            }
        }catch(Throwable e){e.printStackTrace();Files.writeString(Path.of("creative-time-stock-result.txt"),"FAILED variant="+variant+": "+e);done=true;mc.stop();}
    }
}
