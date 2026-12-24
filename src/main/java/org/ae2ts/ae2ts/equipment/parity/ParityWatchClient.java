package org.ae2ts.ae2ts.equipment.parity;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** A server connection owns its client snapshot; a different world or connection never inherits it. */
public final class ParityWatchClient {
    private static net.minecraft.client.multiplayer.ClientPacketListener connection;
    private static Level world;
    private static ParityWatchNetwork.Update state;
    public static void receive(ParityWatchNetwork.Update update){
        var mc=Minecraft.getInstance();if(mc.level==null||!mc.level.dimension().location().equals(update.dimension()))return;
        connection=mc.getConnection();world=mc.level;state=update;
        if(mc.screen instanceof ParityPocketWatchScreen screen)screen.receive(update);
    }
    private static net.minecraft.nbt.CompoundTag areas=new net.minecraft.nbt.CompoundTag();
    public static void receiveAreas(net.minecraft.nbt.CompoundTag tag){areas=tag;var mc=Minecraft.getInstance();if(mc.screen instanceof ParityPocketWatchScreen screen)screen.receiveAreas(tag);}
    public static net.minecraft.nbt.CompoundTag areas(){return areas;}
    public static boolean frozen(Level level,Entity entity){
        var mc=Minecraft.getInstance();return !(entity instanceof Player)&&state!=null&&connection==mc.getConnection()
                &&level==world&&level==mc.level&&level.dimension().location().equals(state.dimension())&&!state.entities();
    }
    private ParityWatchClient(){}
}
