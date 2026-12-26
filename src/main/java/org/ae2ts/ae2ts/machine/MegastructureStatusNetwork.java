package org.ae2ts.ae2ts.machine;

import java.util.*;
import appeng.api.stacks.GenericStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.ae2ts.ae2ts.block.SpatialAccess;
import org.ae2ts.ae2ts.factory.*;
import org.ae2ts.ae2ts.hollow.*;

/** Bounded read-only pages. Opening this view never changes task ownership or inventory. */
public final class MegastructureStatusNetwork {
    public static final int PAGE_SIZE=32;
    public record Row(ResourceLocation recipe,List<GenericStack> inputs,List<GenericStack> outputs,long remaining,int left,int total,boolean awaitingOutput){
        public Row{inputs=List.copyOf(inputs);outputs=List.copyOf(outputs);}
    }
    public record View(boolean hollow,long parallel,long taskLimit,int matched,int required,boolean formed,boolean loaded,boolean online,int totalTasks,int offset,List<Row> rows){
        public View{rows=List.copyOf(rows);}
    }
    public record Request(ResourceLocation dimension,BlockPos pos,int offset) implements CustomPacketPayload {
        public static final Type<Request> TYPE=new Type<>(ResourceLocation.parse("ae2ts:megastructure_status_request"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Request> CODEC=StreamCodec.of((b,p)->{b.writeResourceLocation(p.dimension);b.writeBlockPos(p.pos);b.writeVarInt(p.offset);},b->new Request(b.readResourceLocation(),b.readBlockPos(),b.readVarInt()));
        @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public record Update(ResourceLocation dimension,BlockPos pos,boolean open,View view) implements CustomPacketPayload {
        public static final Type<Update> TYPE=new Type<>(ResourceLocation.parse("ae2ts:megastructure_status"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Update> CODEC=StreamCodec.of((b,p)->{
            b.writeResourceLocation(p.dimension);b.writeBlockPos(p.pos);b.writeBoolean(p.open);var v=p.view;b.writeBoolean(v!=null);if(v==null)return;
            b.writeBoolean(v.hollow);b.writeLong(v.parallel);b.writeLong(v.taskLimit);b.writeVarInt(v.matched);b.writeVarInt(v.required);
            b.writeBoolean(v.formed);b.writeBoolean(v.loaded);b.writeBoolean(v.online);b.writeVarInt(v.totalTasks);b.writeVarInt(v.offset);b.writeVarInt(v.rows.size());
            for(var r:v.rows){b.writeResourceLocation(r.recipe);writeStacks(b,r.inputs);writeStacks(b,r.outputs);b.writeLong(r.remaining);b.writeVarInt(r.left);b.writeVarInt(r.total);b.writeBoolean(r.awaitingOutput);}
        },b->{
            var dim=b.readResourceLocation();var pos=b.readBlockPos();boolean open=b.readBoolean();if(!b.readBoolean())return new Update(dim,pos,open,null);
            boolean hollow=b.readBoolean();long parallel=b.readLong(),limit=b.readLong();int matched=b.readVarInt(),required=b.readVarInt();
            boolean formed=b.readBoolean(),loaded=b.readBoolean(),online=b.readBoolean();int total=b.readVarInt(),offset=b.readVarInt(),n=b.readVarInt();
            if(n<0||n>PAGE_SIZE)throw new IllegalArgumentException("Invalid task page");var rows=new ArrayList<Row>(n);
            for(int i=0;i<n;i++)rows.add(new Row(b.readResourceLocation(),readStacks(b),readStacks(b),b.readLong(),b.readVarInt(),b.readVarInt(),b.readBoolean()));
            return new Update(dim,pos,open,new View(hollow,parallel,limit,matched,required,formed,loaded,online,total,offset,rows));
        });
        @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    private static void writeStacks(RegistryFriendlyByteBuf b,List<GenericStack> stacks){b.writeVarInt(stacks.size());for(var s:stacks)GenericStack.STREAM_CODEC.encode(b,s);}
    private static List<GenericStack> readStacks(RegistryFriendlyByteBuf b){int n=b.readVarInt();if(n<0||n>64)throw new IllegalArgumentException("Invalid recipe display");var out=new ArrayList<GenericStack>(n);for(int i=0;i<n;i++)out.add(GenericStack.STREAM_CODEC.decode(b));return out;}
    public static void register(RegisterPayloadHandlersEvent event){var r=event.registrar("1");
        r.playToServer(Request.TYPE,Request.CODEC,(p,c)->{if(c.player() instanceof ServerPlayer player)refresh(player,p);});
        r.playToClient(Update.TYPE,Update.CODEC,(p,c)->MegastructureStatusScreen.receive(p));
    }
    public static boolean allowed(ServerPlayer player,BlockPos pos){return player.isAlive()&&player.serverLevel().hasChunkAt(pos)&&player.distanceToSqr(pos.getCenter())<=64&&SpatialAccess.mayEdit(player,pos);}
    public static void open(ServerPlayer player,BlockPos pos){
        if(!allowed(player,pos))return;var view=snapshot(player.serverLevel().getBlockEntity(pos),0);if(view!=null){player.closeContainer();send(player,pos,true,view);}
    }
    public static void refresh(ServerPlayer player,Request request){
        if(!player.level().dimension().location().equals(request.dimension)||!allowed(player,request.pos)){send(player,request.pos,false,null);return;}
        if(request.offset==-1){if(player.serverLevel().getBlockEntity(request.pos) instanceof HollowBlockEntity hollow)HollowBlock.open(player,hollow);return;}
        send(player,request.pos,false,snapshot(player.serverLevel().getBlockEntity(request.pos),request.offset));
    }
    private static void send(ServerPlayer player,BlockPos pos,boolean open,View view){if(player.connection.hasChannel(Update.TYPE))PacketDistributor.sendToPlayer(player,new Update(player.level().dimension().location(),pos,open,view));}
    public static View snapshot(BlockEntity host,int requestedOffset){
        if(host==null||host.isRemoved()||host.getLevel()==null||host.getLevel().isClientSide)return null;
        boolean hollow=host instanceof HollowBlockEntity;if(!hollow&&!(host instanceof FactoryBlockEntity))return null;
        var level=host.getLevel();var pos=host.getBlockPos();var facing=hollow?((HollowBlockEntity)host).facing():((FactoryBlockEntity)host).facing();
        var plan=hollow?((HollowBlockEntity)host).buildPlan():null;
        boolean loaded=hollow?plan.loaded(level,pos,facing):FactoryStructure.loaded(level,pos,facing);
        int matched=0,required=0;
        // Count physical blueprint blocks; required empty interior is reflected by the actual formed flag.
        if(hollow){for(var cell:plan.cells()){required++;var at=cell.at(pos,facing);if(!level.isOutsideBuildHeight(at)&&level.hasChunkAt(at)&&HollowStructure.matchesCell(level,pos,facing,cell))matched++;}}
        else {for(var cell:FactoryStructure.cells())if(!cell.block().defaultBlockState().isAir()){required++;var at=cell.at(pos,facing);if(!level.isOutsideBuildHeight(at)&&level.hasChunkAt(at)&&FactoryStructure.matchesCell(level,pos,facing,cell))matched++;}}
        int total=hollow?((HollowBlockEntity)host).activeRecipes():((FactoryBlockEntity)host).activeRecipes();
        int offset=Math.min(Math.max(0,requestedOffset),Math.max(0,total-1));
        var tasks=hollow?((HollowBlockEntity)host).taskViews(offset,PAGE_SIZE):((FactoryBlockEntity)host).taskViews(offset,PAGE_SIZE);
        var rows=new ArrayList<Row>();for(var t:tasks){var recipe=TierRecipeCatalog.find(level,t.recipe());
            var inputs=recipe==null?List.<GenericStack>of():recipe.inputs().stream().filter(i->!i.keys().isEmpty()).limit(64).map(i->new GenericStack(i.keys().getFirst(),i.count())).toList();
            var outputs=recipe==null?List.<GenericStack>of():recipe.outputs().stream().limit(64).toList();
            rows.add(new Row(t.recipe(),inputs,outputs,t.remaining(),t.left(),t.total(),t.awaitingOutput()));
        }
        boolean formed=hollow?((HollowBlockEntity)host).formed():((FactoryBlockEntity)host).formed();
        boolean online=hollow?((HollowBlockEntity)host).online():((FactoryBlockEntity)host).online();
        return new View(hollow,MachineTier.tasks(hollow?5:4),MachineTier.tasks(hollow?5:4),matched,required,formed,loaded,online,total,offset,rows);
    }
    private MegastructureStatusNetwork(){}
}
