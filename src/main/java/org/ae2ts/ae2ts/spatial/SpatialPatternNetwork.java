package org.ae2ts.ae2ts.spatial;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Search and filtering never grant access to a different inventory or controller. */
public final class SpatialPatternNetwork {
    public record View(int containerId,String query,boolean hideEmpty,java.util.List<ResourceLocation> localizedItems) implements CustomPacketPayload {
        public static final Type<View> TYPE=new Type<>(ResourceLocation.parse("ae2ts:spatial_pattern_view"));
        public static final StreamCodec<RegistryFriendlyByteBuf,View> CODEC=StreamCodec.of((buf,v)->{
            buf.writeVarInt(v.containerId);buf.writeUtf(v.query,128);buf.writeBoolean(v.hideEmpty);
            buf.writeCollection(v.localizedItems,(b,id)->b.writeResourceLocation(id));
        },buf->{
            int id=buf.readVarInt();String query=buf.readUtf(128);boolean hide=buf.readBoolean();int size=buf.readVarInt();
            if(size<0||size>8192)throw new io.netty.handler.codec.DecoderException("Too many localized search items");
            var items=new java.util.ArrayList<ResourceLocation>(size);for(int i=0;i<size;i++)items.add(buf.readResourceLocation());
            return new View(id,query,hide,java.util.List.copyOf(items));
        });
        @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public static void register(RegisterPayloadHandlersEvent event){
        event.registrar("1").playToServer(View.TYPE,View.CODEC,(v,context)->{
            var player=context.player();
            if(player.containerMenu instanceof SpatialPatternMenu menu&&menu.containerId==v.containerId())menu.setView(player,v.query(),v.hideEmpty(),java.util.Set.copyOf(v.localizedItems()));
        });
    }
    private SpatialPatternNetwork(){}
}
