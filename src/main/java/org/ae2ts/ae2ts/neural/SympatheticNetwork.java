package org.ae2ts.ae2ts.neural;

import appeng.api.stacks.AEKey;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import java.util.*;

public final class SympatheticNetwork {
    public record Update(int menu,int revision,int totalNodes,int totalLinks,int nodeStart,int linkStart,
                         List<StorageGraph.Node> nodes,List<StorageGraph.Link> links,boolean online,boolean truncated) implements CustomPacketPayload {
        public static final Type<Update> TYPE=new Type<>(ResourceLocation.parse("ae2ts:sympathetic_graph"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Update> CODEC=StreamCodec.of((b,p)->{
            b.writeVarInt(p.menu);b.writeVarInt(p.revision);b.writeVarInt(p.totalNodes);b.writeVarInt(p.totalLinks);b.writeVarInt(p.nodeStart);b.writeVarInt(p.linkStart);
            b.writeBoolean(p.online);b.writeBoolean(p.truncated);b.writeVarInt(p.nodes.size());
            for(var node:p.nodes){b.writeUtf(node.source(),512);AEKey.writeKey(b,node.icon());b.writeUtf(node.name(),256);b.writeUtf(node.location(),512);b.writeBoolean(node.storage());}
            b.writeVarInt(p.links.size());for(var link:p.links){b.writeVarInt(link.storage());b.writeVarInt(link.resource());b.writeVarLong(link.amount());}
        },b->{
            int menu=b.readVarInt(),revision=b.readVarInt(),totalNodes=bounded(b.readVarInt(),StorageGraph.MAX_NODES),totalLinks=bounded(b.readVarInt(),StorageGraph.MAX_LINKS);
            int ns=bounded(b.readVarInt(),totalNodes),ls=bounded(b.readVarInt(),totalLinks);boolean online=b.readBoolean(),truncated=b.readBoolean();
            int n=bounded(b.readVarInt(),128);var nodes=new ArrayList<StorageGraph.Node>();
            for(int i=0;i<n;i++)nodes.add(new StorageGraph.Node(b.readUtf(512),Objects.requireNonNull(AEKey.readKey(b)),b.readUtf(256),b.readUtf(512),b.readBoolean()));
            int l=bounded(b.readVarInt(),512);var links=new ArrayList<StorageGraph.Link>();for(int i=0;i<l;i++)links.add(new StorageGraph.Link(b.readVarInt(),b.readVarInt(),b.readVarLong()));
            return new Update(menu,revision,totalNodes,totalLinks,ns,ls,List.copyOf(nodes),List.copyOf(links),online,truncated);
        });
        @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    private static int bounded(int n,int max){if(n<0||n>max)throw new IllegalArgumentException("Storage graph page limit");return n;}
    public enum Outcome { RUNNING, DONE, LIMITED, NO_MATCH, STALE }
    public record Flow(int from, int resource, int to, long amount) {}
    /** Indices refer to the confirmed pre-transfer graph. No item data needs to be sent again. */
    public record Progress(int menu, int revision, Outcome outcome, int transfers, List<Flow> flows)
            implements CustomPacketPayload {
        static final int MAX_FLOWS = 6;
        static final Type<Progress> TYPE = new Type<>(ResourceLocation.parse("ae2ts:sympathetic_progress"));
        static final StreamCodec<RegistryFriendlyByteBuf, Progress> CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.menu);
            b.writeVarInt(p.revision);
            b.writeEnum(p.outcome);
            b.writeVarInt(p.transfers);
            b.writeVarInt(p.flows.size());
            for (var f : p.flows) {
                b.writeVarInt(f.from);
                b.writeVarInt(f.resource);
                b.writeVarInt(f.to);
                b.writeVarLong(f.amount);
            }
        }, b -> {
            int menu = b.readVarInt(), revision = b.readVarInt();
            var outcome = b.readEnum(Outcome.class);
            int count = b.readVarInt(), n = bounded(b.readVarInt(), MAX_FLOWS);
            var flows = new ArrayList<Flow>(n);
            for (int i = 0; i < n; i++) {
                flows.add(new Flow(b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarLong()));
            }
            return new Progress(menu, revision, outcome, count, List.copyOf(flows));
        });
        @Override public Type<Progress> type() { return TYPE; }
    }
    public static void register(RegisterPayloadHandlersEvent event){
        var registrar=event.registrar("1");
        registrar.playToClient(Update.TYPE,Update.CODEC,
            (update,context)->{if(context.player().containerMenu instanceof SympatheticMenu menu)menu.receive(update);});
        registrar.playToClient(Progress.TYPE, Progress.CODEC,
            (progress,context)->{if(context.player().containerMenu instanceof SympatheticMenu menu)menu.receive(progress);});
    }
    public static void send(ServerPlayer player,int menu,int revision,StorageGraph graph){
        int node=0,link=0;
        var pages=new ArrayList<Update>();
        do{
            int end=Math.min(graph.nodes().size(),node+128),endLink=Math.min(graph.links().size(),link+512);
            var page=new Update(menu,revision,graph.nodes().size(),graph.links().size(),node,link,graph.nodes().subList(node,end),graph.links().subList(link,endLink),graph.online(),graph.truncated());
            // Components may be large; shrink node pages before reaching the payload cap.
            while(true){var buffer=new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),player.registryAccess());int bytes;
                try{Update.CODEC.encode(buffer,page);bytes=buffer.readableBytes();}
                catch(RuntimeException oversized){bytes=Integer.MAX_VALUE;}
                finally{buffer.release();}
                if(bytes<=200_000)break;
                if(end-node<=1){PacketDistributor.sendToPlayer(player,new Update(menu,revision,0,0,0,0,List.of(),List.of(),graph.online(),true));return;}
                end=node+(end-node)/2;page=new Update(menu,revision,graph.nodes().size(),graph.links().size(),node,link,graph.nodes().subList(node,end),graph.links().subList(link,endLink),graph.online(),graph.truncated());
            }
            pages.add(page);node=end;link=endLink;
        }while(node<graph.nodes().size()||link<graph.links().size());
        for(var page:pages)PacketDistributor.sendToPlayer(player,page);
    }
    private SympatheticNetwork(){}
}
