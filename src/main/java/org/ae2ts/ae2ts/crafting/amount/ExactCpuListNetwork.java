package org.ae2ts.ae2ts.crafting.amount;

import java.util.*;
import appeng.menu.me.crafting.CraftingStatusMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public final class ExactCpuListNetwork {
    private ExactCpuListNetwork(){}
    public record Entry(ExactCount requested,ExactCount remaining){}
    public record Update(int container,Map<Integer,Entry> entries) implements CustomPacketPayload {
        public static final Type<Update> TYPE=new Type<>(ResourceLocation.parse("ae2ts:exact_cpu_list"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Update> CODEC=StreamCodec.of((b,v)->{
            b.writeVarInt(v.container);b.writeVarInt(v.entries.size());
            v.entries.forEach((serial,e)->{b.writeVarInt(serial);b.writeUtf(e.requested.encode(),65536);b.writeUtf(e.remaining.encode(),65536);});
        },b->{int id=b.readVarInt(),size=b.readVarInt();if(size<0||size>4096)throw new IllegalArgumentException("Invalid CPU count");
            var map=new HashMap<Integer,Entry>();for(int i=0;i<size;i++)map.put(b.readVarInt(),new Entry(ExactCount.decode(b.readUtf(65536)),ExactCount.decode(b.readUtf(65536))));return new Update(id,Map.copyOf(map));});
        @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public static void register(net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event){
        event.registrar("1").playToClient(Update.TYPE,Update.CODEC,(v,c)->ExactCpuListClient.receive(v));
    }
}
