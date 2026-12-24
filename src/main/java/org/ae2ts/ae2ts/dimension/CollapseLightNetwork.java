package org.ae2ts.ae2ts.dimension;

import java.util.*;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@EventBusSubscriber(modid="ae2ts")
public final class CollapseLightNetwork {
    public record Update(List<CollapseLight.Ray> rays) implements CustomPacketPayload {
        public static final Type<Update> TYPE=new Type<>(ResourceLocation.parse("ae2ts:collapse_light"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Update> CODEC=StreamCodec.of((b,u)->{
            b.writeVarInt(u.rays().size());for(var ray:u.rays()){b.writeByte(ray.direction().get3DDataValue());b.writeByte(ray.brightness());b.writeByte(ray.axis());}
        },b->{int count=b.readVarInt();if(count<0||count>18)throw new IllegalArgumentException("Invalid ray count");
            List<CollapseLight.Ray> rays=new ArrayList<>();for(int i=0;i<count;i++){
                int d=b.readByte(),light=b.readByte(),axis=b.readByte();
                if(d<0||d>5||light<1||light>15||(axis!=-1&&axis!=0&&axis!=2))throw new IllegalArgumentException("Invalid ray");
                rays.add(new CollapseLight.Ray(Direction.from3DDataValue(d),light,axis));}return new Update(List.copyOf(rays));});
        @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public static void register(RegisterPayloadHandlersEvent e){e.registrar("1").playToClient(Update.TYPE,Update.CODEC,
            (p,c)->org.ae2ts.ae2ts.dimension.client.CollapseLightRenderer.receive(p));}
    public static void send(ServerPlayer p,List<CollapseLight.Ray> rays){if(p.connection.hasChannel(Update.TYPE))PacketDistributor.sendToPlayer(p,new Update(rays));}
    private static void sync(Object entity){if(entity instanceof ServerPlayer p&&p.level().dimension().equals(TimeCollapseDimension.KEY))send(p,CollapseLight.rays(p.level()));}
    @SubscribeEvent public static void entered(PlayerEvent.PlayerChangedDimensionEvent e){sync(e.getEntity());}
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e){sync(e.getEntity());}
    private CollapseLightNetwork(){}
}
