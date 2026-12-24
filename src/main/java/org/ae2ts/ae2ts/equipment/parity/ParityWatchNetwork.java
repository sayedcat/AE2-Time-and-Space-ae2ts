package org.ae2ts.ae2ts.equipment.parity;

import Item.ModItem;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class ParityWatchNetwork {
    public record Request(ResourceLocation dimension,int control,int value,long revision) implements CustomPacketPayload {
        public static final Type<Request> TYPE=new Type<>(ResourceLocation.parse("ae2ts:parity_watch_control"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Request> CODEC=StreamCodec.of((b,p)->{
            b.writeResourceLocation(p.dimension());b.writeVarInt(p.control());b.writeVarInt(p.value());b.writeLong(p.revision());
        },b->new Request(b.readResourceLocation(),b.readVarInt(),b.readVarInt(),b.readLong()));
        @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public record Update(ResourceLocation dimension,boolean daylight,boolean entities,boolean weather,int preset,float rate,long revision) implements CustomPacketPayload {
        public static final Type<Update> TYPE=new Type<>(ResourceLocation.parse("ae2ts:parity_watch_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Update> CODEC=StreamCodec.of((b,p)->{
            b.writeResourceLocation(p.dimension());b.writeBoolean(p.daylight());b.writeBoolean(p.entities());b.writeBoolean(p.weather());
            b.writeVarInt(p.preset());b.writeFloat(p.rate());b.writeLong(p.revision());
        },b->new Update(b.readResourceLocation(),b.readBoolean(),b.readBoolean(),b.readBoolean(),b.readVarInt(),b.readFloat(),b.readLong()));
        @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public record Areas(net.minecraft.nbt.CompoundTag data) implements CustomPacketPayload {
        public static final Type<Areas> TYPE=new Type<>(ResourceLocation.parse("ae2ts:parity_watch_areas"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Areas> CODEC=StreamCodec.of((b,p)->b.writeNbt(p.data()),b->new Areas(b.readNbt()));
        @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public static net.minecraft.world.item.ItemStack held(ServerPlayer p){return p.getMainHandItem().is(ModItem.PARITY_POCKET_WATCH.get())?p.getMainHandItem():p.getOffhandItem();}
    public static void register(RegisterPayloadHandlersEvent e){
        var registrar=e.registrar("3");
        registrar.playToServer(Request.TYPE,Request.CODEC,(p,c)->{if(c.player() instanceof ServerPlayer player)handle(player,p);});
        registrar.playToClient(Areas.TYPE,Areas.CODEC,(p,c)->ParityWatchClient.receiveAreas(p.data()));
        registrar.playToClient(Update.TYPE,Update.CODEC,(p,c)->ParityWatchClient.receive(p));
    }
    public static boolean holding(ServerPlayer p){return p.getMainHandItem().is(ModItem.PARITY_POCKET_WATCH.get())||p.getOffhandItem().is(ModItem.PARITY_POCKET_WATCH.get());}
    public static Update snapshot(net.minecraft.server.level.ServerLevel level){
        var s=ParityWatchState.get(level);
        float rate=level.getServer().tickRateManager().tickrate();int preset=-1;
        for(int i=0;i<ParityWatchState.TICK_RATES.length;i++)if(rate==ParityWatchState.TICK_RATES[i])preset=i;
        return new Update(level.dimension().location(),s.activated()?s.daylight():level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT),s.entities(),s.activated()?s.weather():level.getGameRules().getBoolean(GameRules.RULE_WEATHER_CYCLE),preset,rate,s.revision());
    }
    public static void send(ServerPlayer p){if(holding(p)&&p.connection.hasChannel(Areas.TYPE))PacketDistributor.sendToPlayer(p,new Areas(ParityWatchAreas.get(p.serverLevel()).snapshot(held(p))));if(p.connection.hasChannel(Update.TYPE))PacketDistributor.sendToPlayer(p,snapshot(p.serverLevel()));}
    public static void broadcast(net.minecraft.server.MinecraftServer server){for(var player:server.getPlayerList().getPlayers())send(player);}
    public static void handle(ServerPlayer p,Request request){
        if(!p.isAlive()||p.isSpectator()||!holding(p)||!p.level().dimension().location().equals(request.dimension()))return;
        var state=ParityWatchState.get(p.serverLevel());
        state.activate(p.serverLevel());
        if(request.control()==-1){send(p);return;}
        // Stale screens cannot overwrite another player's newer server-wide choice.
        if(request.revision()!=state.revision()){send(p);return;}
        if(request.control()>=4&&request.control()<=7){ParityWatchAreas.get(p.serverLevel()).control(held(p),request.control(),request.value());state.touch();broadcast(p.serverLevel().getServer());return;}
        if(!state.configure(request.control(),request.value()))return;
        if(request.control()==3)state.applyTickRate(p.serverLevel().getServer());
        if(request.control()==0)p.serverLevel().getServer().forceTimeSynchronization();
        broadcast(p.serverLevel().getServer());
    }
    private ParityWatchNetwork(){}
}
