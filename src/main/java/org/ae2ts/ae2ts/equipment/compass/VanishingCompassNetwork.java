package org.ae2ts.ae2ts.equipment.compass;

import Item.ModItem;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@EventBusSubscriber(modid="ae2ts")
public final class VanishingCompassNetwork {
    public record Update(ResourceLocation dimension,BlockPos target) implements CustomPacketPayload {
        public static final Type<Update> TYPE=new Type<>(ResourceLocation.parse("ae2ts:vanishing_compass_target"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Update> CODEC=StreamCodec.of((b,p)->{b.writeResourceLocation(p.dimension());b.writeBoolean(p.target()!=null);if(p.target()!=null)b.writeBlockPos(p.target());},b->new Update(b.readResourceLocation(),b.readBoolean()?b.readBlockPos():null));
        public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public static void register(RegisterPayloadHandlersEvent event){event.registrar("1").playToClient(Update.TYPE,Update.CODEC,(p,c)->VanishingCompassClient.receive(p));}
    private static final Map<ServerPlayer,FallenStarCompassSearch> SEARCHES=new WeakHashMap<>();
    private static int rotation;
    public static boolean carries(ServerPlayer player){return player.getInventory().contains(new net.minecraft.world.item.ItemStack(ModItem.VANISHING_COMPASS.get()))||player.containerMenu.getCarried().is(ModItem.VANISHING_COMPASS.get());}
    @SubscribeEvent public static void tick(ServerTickEvent.Post e){
        var players=e.getServer().getPlayerList().getPlayers();SEARCHES.keySet().removeIf(p->!players.contains(p));if(players.isEmpty())return;
        long deadline=System.nanoTime()+2_000_000L;int budget=4;
        for(int i=0;i<players.size();i++){
            var p=players.get(Math.floorMod(rotation+i,players.size()));boolean active=carries(p)&&p.level().dimension()==Level.OVERWORLD;
            if(!active){if(SEARCHES.remove(p)!=null||p.tickCount%20==0)send(p,null);continue;}
            var search=SEARCHES.get(p);
            if(search==null||search.level()!=p.serverLevel()||search.stale(p.blockPosition())){search=new FallenStarCompassSearch(p.serverLevel(),p.blockPosition());SEARCHES.put(p,search);}
            var target=search.target();if(target!=null){var chunk=p.serverLevel().getChunkSource().getChunkNow(target.getX()>>4,target.getZ()>>4);if(chunk!=null&&!FallenStarCompassData.isCore(chunk.getBlockState(target))){FallenStarCompassData.get(p.serverLevel()).remove(target);search=new FallenStarCompassSearch(p.serverLevel(),p.blockPosition());SEARCHES.put(p,search);}}
            if(budget>0&&System.nanoTime()<deadline){search.step();budget--;}
            if(p.tickCount%5==0)send(p,search.target());
        }rotation++;
    }
    private static void send(ServerPlayer p,BlockPos target){if(p.connection.hasChannel(Update.TYPE))PacketDistributor.sendToPlayer(p,new Update(p.level().dimension().location(),target));}
}
