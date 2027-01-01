package org.ae2ts.ae2ts.machine;

import java.util.*;
import appeng.api.stacks.GenericStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.ae2ts.ae2ts.block.SpatialAccess;
import org.ae2ts.ae2ts.block.UnificationControllerEntity;
import org.ae2ts.ae2ts.block.UnificationStructure;
import org.ae2ts.ae2ts.factory.*;
import org.ae2ts.ae2ts.hollow.*;

/** Snapshots are read-only. Changes require a separate validated server action. */
public final class MegastructureStatusNetwork {
    public static final int PAGE_SIZE=32;
    public static final int RIPPER_ROWS = 4;
    public record Row(ResourceLocation recipe,List<GenericStack> inputs,List<GenericStack> outputs,long remaining,int left,int total,boolean awaitingOutput,ProcessingTask control){
        public Row{inputs=List.copyOf(inputs);outputs=List.copyOf(outputs);}
    }
    public record View(boolean hollow,long parallel,long taskLimit,int matched,int required,boolean formed,boolean loaded,boolean online,int totalTasks,int offset,List<Row> rows, ReverseView reverse){
        public View{rows=List.copyOf(rows);}
    }
    // Serialize the path browser once per page, independently of the number of work rows.
    public record ReverseView(List<ReverseRow> rows, MolecularPaths.Page paths) {
        public ReverseView { rows = List.copyOf(rows); }

        static ReverseView of(UnificationControllerEntity host, int offset, MolecularPaths.Query query) {
            var rows = host.unweaver().jobs(offset, RIPPER_ROWS).stream().map(ReverseRow::of).toList();
            return new ReverseView(rows, MolecularPaths.snapshot(host, query));
        }

        void write(RegistryFriendlyByteBuf b) {
            b.writeVarInt(rows.size());
            for (var row : rows) row.write(b);
            b.writeBoolean(paths != null);
            if (paths != null) paths.write(b);
        }

        static ReverseView read(RegistryFriendlyByteBuf b) {
            int count = b.readVarInt();
            if (count < 0 || count > RIPPER_ROWS) throw new IllegalArgumentException("Invalid unweaving page");
            var rows = new ArrayList<ReverseRow>(count);
            for (int i=0; i<count; i++) rows.add(ReverseRow.read(b));
            return new ReverseView(rows, b.readBoolean() ? MolecularPaths.Page.read(b) : null);
        }
    }

    public record ReverseRow(boolean portOutput, ResourceLocation item, long count,
                              ResourceLocation selection, int required, boolean missingEntropy, boolean returning,
                              boolean locked, boolean unavailable, boolean toPort, List<GenericStack> products,
                              boolean online, ProcessingTask control) {
        static ReverseRow of(MolecularUnweaver.Job state) {
            boolean invalid = state.invalidOrder();
            var selected = invalid ? null : state.selected();
            var products = state.returning() || state.task() != null && state.task().refunding() ? state.bufferedProducts()
                    : state.count() > 0 && selected != null ? selected.materials() : List.<GenericStack>of();
            return new ReverseRow(state.portOutput(), state.target(), state.count(),
                    selected == null ? null : selected.id(), selected == null ? 0 : selected.required(),
                    state.missingEntropy(), state.returning(), state.ordered() && selected != null,
                    invalid || state.recipes().isEmpty(), state.routesToPort(), products,
                    state.online(), state.task());
        }
        void write(RegistryFriendlyByteBuf b) {
            b.writeBoolean(portOutput);
            b.writeNullable(item, (buf, id) -> buf.writeResourceLocation(id));
            b.writeVarLong(count);
            b.writeNullable(selection, (buf, id) -> buf.writeResourceLocation(id));
            b.writeVarInt(required); b.writeBoolean(missingEntropy); b.writeBoolean(returning); b.writeBoolean(locked);
            b.writeBoolean(unavailable); b.writeBoolean(toPort);
            writeStacks(b, products);
            b.writeBoolean(online);
            control.write(b);
        }
        static ReverseRow read(RegistryFriendlyByteBuf b) {
            return new ReverseRow(b.readBoolean(), b.readNullable(buf -> buf.readResourceLocation()),
                    b.readVarLong(), b.readNullable(buf -> buf.readResourceLocation()), b.readVarInt(),
                    b.readBoolean(), b.readBoolean(), b.readBoolean(), b.readBoolean(), b.readBoolean(),
                    readStacks(b), b.readBoolean(), ProcessingTask.read(b));
        }
    }
    public enum Action { CHOOSE, WITHDRAW }
    public record Control(ResourceLocation dimension, BlockPos pos, Action action, ResourceLocation item,
                          ResourceLocation recipe, UUID taskId, int offset) implements CustomPacketPayload {
        public Control(ResourceLocation dimension, BlockPos pos, Action action, ResourceLocation item, ResourceLocation recipe) {
            this(dimension, pos, action, item, recipe, null, 0);
        }
        public static final Type<Control> TYPE = new Type<>(ResourceLocation.parse("ae2ts:bond_ripper_control"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Control> CODEC = StreamCodec.of((b, p) -> {
            b.writeResourceLocation(p.dimension); b.writeBlockPos(p.pos); b.writeEnum(p.action);
            b.writeNullable(p.item, (buf, id) -> buf.writeResourceLocation(id));
            b.writeNullable(p.recipe, (buf, id) -> buf.writeResourceLocation(id));
            b.writeNullable(p.taskId, (buf, id) -> buf.writeUUID(id));
            b.writeVarInt(p.offset);
        }, b -> new Control(b.readResourceLocation(), b.readBlockPos(), b.readEnum(Action.class),
                b.readNullable(buf -> buf.readResourceLocation()), b.readNullable(buf -> buf.readResourceLocation()),
                b.readNullable(buf -> buf.readUUID()), b.readVarInt()));
        public Type<Control> type() { return TYPE; }
    }
    public static void control(ServerPlayer player, Control p) {
        if (!player.level().dimension().location().equals(p.dimension) || !allowed(player, p.pos)
                || player.containerMenu != player.inventoryMenu
                || !(player.serverLevel().getBlockEntity(p.pos) instanceof UnificationControllerEntity host)) return;
        var state = host.unweaver();
        boolean ok = switch (p.action) {
            case CHOOSE -> state.choose(p.item, p.recipe);
            case WITHDRAW -> state.withdraw(player, p.item, p.taskId);
        };
        if (!ok) player.displayClientMessage(Component.translatable("gui.ae2ts.unweave.rejected"), true);
        send(player, p.pos, false, snapshot(host, p.offset));
    }

    public record TaskCommand(ResourceLocation dimension, BlockPos pos, UUID taskId, ProcessingTask.Action action,
                              int offset) implements CustomPacketPayload {
        public static final Type<TaskCommand> TYPE = new Type<>(ResourceLocation.parse("ae2ts:processing_task"));
        public static final StreamCodec<RegistryFriendlyByteBuf, TaskCommand> CODEC = StreamCodec.of((b, p) -> {
            b.writeResourceLocation(p.dimension);
            b.writeBlockPos(p.pos);
            b.writeUUID(p.taskId);
            b.writeEnum(p.action);
            b.writeVarInt(p.offset);
        }, b -> new TaskCommand(b.readResourceLocation(), b.readBlockPos(), b.readUUID(),
                b.readEnum(ProcessingTask.Action.class), b.readVarInt()));
        @Override public Type<TaskCommand> type() { return TYPE; }
    }

    public static void controlTask(ServerPlayer player, TaskCommand p) {
        if (!player.level().dimension().location().equals(p.dimension) || !allowed(player, p.pos)
                || player.containerMenu != player.inventoryMenu) return;
        var host = player.serverLevel().getBlockEntity(p.pos);
        if (host instanceof FactoryBlockEntity f) f.controlTask(p.taskId, p.action);
        else if (host instanceof HollowBlockEntity h) h.controlTask(p.taskId, p.action);
        else if (host instanceof UnificationControllerEntity r) r.unweaver().controlTask(p.taskId, p.action);
        else return;
        // A stale command only refreshes the page. Offset never identifies a task.
        send(player, p.pos, false, snapshot(host, p.offset));
    }

    public record Request(ResourceLocation dimension, BlockPos pos, int offset, MolecularPaths.Query paths) implements CustomPacketPayload {
        public Request(ResourceLocation dimension, BlockPos pos, int offset) { this(dimension, pos, offset, null); }
        public static final Type<Request> TYPE = new Type<>(ResourceLocation.parse("ae2ts:megastructure_status_request"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC = StreamCodec.of((b,p) -> {
            b.writeResourceLocation(p.dimension);
            b.writeBlockPos(p.pos);
            b.writeVarInt(p.offset);
            b.writeNullable(p.paths, (buf,q) -> q.write(buf));
        }, b -> new Request(b.readResourceLocation(), b.readBlockPos(), b.readVarInt(), b.readNullable(MolecularPaths.Query::read)));
        @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public record Update(ResourceLocation dimension,BlockPos pos,boolean open,View view) implements CustomPacketPayload {
        public static final Type<Update> TYPE=new Type<>(ResourceLocation.parse("ae2ts:megastructure_status"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Update> CODEC=StreamCodec.of((b,p)->{
            b.writeResourceLocation(p.dimension);b.writeBlockPos(p.pos);b.writeBoolean(p.open);var v=p.view;b.writeBoolean(v!=null);if(v==null)return;
            b.writeBoolean(v.hollow);b.writeLong(v.parallel);b.writeLong(v.taskLimit);b.writeVarInt(v.matched);b.writeVarInt(v.required);
            b.writeBoolean(v.formed);b.writeBoolean(v.loaded);b.writeBoolean(v.online);b.writeVarInt(v.totalTasks);b.writeVarInt(v.offset);b.writeVarInt(v.rows.size());
            for(var r:v.rows){b.writeResourceLocation(r.recipe);writeStacks(b,r.inputs);writeStacks(b,r.outputs);b.writeLong(r.remaining);b.writeVarInt(r.left);b.writeVarInt(r.total);b.writeBoolean(r.awaitingOutput);r.control.write(b);}
            b.writeBoolean(v.reverse != null);
            if (v.reverse != null) v.reverse.write(b);
        },b->{
            var dim=b.readResourceLocation();var pos=b.readBlockPos();boolean open=b.readBoolean();if(!b.readBoolean())return new Update(dim,pos,open,null);
            boolean hollow=b.readBoolean();long parallel=b.readLong(),limit=b.readLong();int matched=b.readVarInt(),required=b.readVarInt();
            boolean formed=b.readBoolean(),loaded=b.readBoolean(),online=b.readBoolean();int total=b.readVarInt(),offset=b.readVarInt(),n=b.readVarInt();
            if(n<0||n>PAGE_SIZE)throw new IllegalArgumentException("Invalid task page");var rows=new ArrayList<Row>(n);
            for(int i=0;i<n;i++)rows.add(new Row(b.readResourceLocation(),readStacks(b),readStacks(b),b.readLong(),b.readVarInt(),b.readVarInt(),b.readBoolean(),ProcessingTask.read(b)));
            return new Update(dim,pos,open,new View(hollow,parallel,limit,matched,required,formed,loaded,online,total,offset,rows,b.readBoolean() ? ReverseView.read(b) : null));
        });
        @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    static void writeStacks(RegistryFriendlyByteBuf b,List<GenericStack> stacks){b.writeVarInt(stacks.size());for(var s:stacks)GenericStack.STREAM_CODEC.encode(b,s);}
    static List<GenericStack> readStacks(RegistryFriendlyByteBuf b){int n=b.readVarInt();if(n<0||n>64)throw new IllegalArgumentException("Invalid recipe display");var out=new ArrayList<GenericStack>(n);for(int i=0;i<n;i++)out.add(GenericStack.STREAM_CODEC.decode(b));return out;}
    public static void register(RegisterPayloadHandlersEvent event){var r=event.registrar("5");
        r.playToServer(TaskCommand.TYPE,TaskCommand.CODEC,(p,c)->{if(c.player() instanceof ServerPlayer player)controlTask(player,p);});
        event.registrar("5").playToServer(Control.TYPE,Control.CODEC,(p,c)->{if(c.player() instanceof ServerPlayer player)control(player,p);});
        r.playToServer(Request.TYPE,Request.CODEC,(p,c)->{if(c.player() instanceof ServerPlayer player)refresh(player,p);});
        event.registrar("6").playToClient(Update.TYPE,Update.CODEC,(p,c)->MegastructureStatusScreen.receive(p));
    }
    public static boolean allowed(ServerPlayer player,BlockPos pos){return player.isAlive()&&player.serverLevel().hasChunkAt(pos)&&player.distanceToSqr(pos.getCenter())<=64&&SpatialAccess.mayEdit(player,pos);}
    public static void open(ServerPlayer player,BlockPos pos){
        if(!allowed(player,pos))return;var view=snapshot(player.serverLevel().getBlockEntity(pos),0);if(view!=null){player.closeContainer();send(player,pos,true,view);}
    }
    public static void refresh(ServerPlayer player,Request request){
        if(!player.level().dimension().location().equals(request.dimension)||!allowed(player,request.pos)){send(player,request.pos,false,null);return;}
        if(request.offset==-1){if(player.serverLevel().getBlockEntity(request.pos) instanceof HollowBlockEntity hollow)HollowBlock.open(player,hollow);return;}
        send(player,request.pos,false,snapshot(player.serverLevel().getBlockEntity(request.pos), request.offset, request.paths));
    }
    private static void send(ServerPlayer player,BlockPos pos,boolean open,View view){if(player.connection.hasChannel(Update.TYPE))PacketDistributor.sendToPlayer(player,new Update(player.level().dimension().location(),pos,open,view));}
    public static View snapshot(BlockEntity host,int requestedOffset){
        return snapshot(host, requestedOffset, null);
    }
    public static View snapshot(BlockEntity host,int requestedOffset, MolecularPaths.Query paths){
        if(host==null||host.isRemoved()||host.getLevel()==null||host.getLevel().isClientSide)return null;
        if (host instanceof UnificationControllerEntity ripper) {
            var state = ripper.unweaver();
            int offset = Math.clamp(requestedOffset, 0, Math.max(0, state.taskCount()-1));
            var reverse = ReverseView.of(ripper, offset, paths);
            int size = UnificationStructure.cells().size();
            boolean complete = ripper.formed();
            var progress = complete ? new UnificationStructure.Progress(size, true)
                    : UnificationStructure.progress(host.getLevel(), host.getBlockPos());
            return new View(false, MolecularUnweaver.WORK_PARALLEL, MolecularUnweaver.CROSS_THREAD_PARALLEL,
                    progress.matched(), size, complete, progress.loaded(), state.controllerOnline(),
                    state.taskCount(), offset, List.of(), reverse);
        }
        boolean hollow=host instanceof HollowBlockEntity;if(!hollow&&!(host instanceof FactoryBlockEntity))return null;
        var level=host.getLevel();var pos=host.getBlockPos();var facing=hollow?((HollowBlockEntity)host).facing():((FactoryBlockEntity)host).facing();
        var plan=hollow?((HollowBlockEntity)host).buildPlan():null;
        boolean loaded=hollow?plan.loaded(level,pos,facing):FactoryStructure.loaded(level,pos,facing);
        int matched=0,required=0;
        // Count physical blueprint blocks; required empty interior is reflected by the actual formed flag.
        if (hollow) {
            required = plan.cells().size();
            if (((HollowBlockEntity)host).formed()) matched = required;
            else for (var cell : plan.cells()) {
                var at = cell.at(pos, facing);
                if (!level.isOutsideBuildHeight(at) && level.hasChunkAt(at) && HollowStructure.matchesCell(level,pos,facing,cell))
                    matched++;
            }
        }
        else {for(var cell:FactoryStructure.cells())if(!cell.block().defaultBlockState().isAir()){required++;var at=cell.at(pos,facing);if(!level.isOutsideBuildHeight(at)&&level.hasChunkAt(at)&&FactoryStructure.matchesCell(level,pos,facing,cell))matched++;}}
        int total=hollow?((HollowBlockEntity)host).activeRecipes():((FactoryBlockEntity)host).activeRecipes();
        int offset=Math.min(Math.max(0,requestedOffset),Math.max(0,total-1));
        var tasks=hollow?((HollowBlockEntity)host).taskViews(offset,PAGE_SIZE):((FactoryBlockEntity)host).taskViews(offset,PAGE_SIZE);
        var rows=new ArrayList<Row>();for(var t:tasks){var recipe=TierRecipeCatalog.find(level,t.recipe());
            var inputs=recipe==null?List.<GenericStack>of():recipe.inputs().stream().filter(i->!i.keys().isEmpty()).limit(64).map(i->new GenericStack(i.keys().getFirst(),i.count())).toList();
            var outputs=recipe==null?List.<GenericStack>of():recipe.outputs().stream().limit(64).toList();
            rows.add(new Row(t.recipe(),inputs,outputs,t.remaining(),t.left(),t.total(),t.awaitingOutput(),t.control()));
        }
        boolean formed=hollow?((HollowBlockEntity)host).formed():((FactoryBlockEntity)host).formed();
        boolean online=hollow?((HollowBlockEntity)host).online():((FactoryBlockEntity)host).online();
        return new View(hollow,MachineTier.tasks(hollow?5:4),MachineTier.tasks(hollow?5:4),matched,required,formed,loaded,online,total,offset,rows,null);
    }
    private MegastructureStatusNetwork(){}
}
