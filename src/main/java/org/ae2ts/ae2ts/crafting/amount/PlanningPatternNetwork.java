package org.ae2ts.ae2ts.crafting.amount;

import appeng.api.stacks.AEKey;
import appeng.menu.me.crafting.CraftConfirmMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import java.util.*;

public final class PlanningPatternNetwork {
    public record CreateResult(int menu,AEKey key,String message) implements CustomPacketPayload {
        public static final Type<CreateResult> TYPE=new Type<>(ResourceLocation.parse("ae2ts:planning_pattern_create_result"));
        public static final StreamCodec<RegistryFriendlyByteBuf,CreateResult> CODEC=StreamCodec.of((b,p)->{b.writeVarInt(p.menu);AEKey.writeKey(b,p.key);b.writeUtf(p.message,2048);},b->new CreateResult(b.readVarInt(),AEKey.readKey(b),b.readUtf(2048)));
        public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public record Create(int menu,AEKey key,int slots,List<ItemStack> inputs,List<ItemStack> outputs,List<ResourceLocation> machines) implements CustomPacketPayload {
        public static final Type<Create> TYPE=new Type<>(ResourceLocation.parse("ae2ts:planning_pattern_create"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Create> CODEC=StreamCodec.of((b,p)->{b.writeVarInt(p.menu);AEKey.writeKey(b,p.key);b.writeVarInt(p.slots);Edit.stacks(b,p.inputs);Edit.stacks(b,p.outputs);b.writeVarInt(p.machines.size());for(var id:p.machines)b.writeResourceLocation(id);},b->{int menu=b.readVarInt();var key=AEKey.readKey(b);int slots=b.readVarInt();var in=Edit.stacks(b);var out=Edit.stacks(b);int n=b.readVarInt();if(n<0||n>128)throw new IllegalArgumentException("Machine limit");var machines=new ArrayList<ResourceLocation>();for(int i=0;i<n;i++)machines.add(b.readResourceLocation());return new Create(menu,key,slots,in,out,List.copyOf(machines));});
        public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    private static final java.util.Map<ServerPlayer,Long> BRANCH_REQUESTS=new java.util.WeakHashMap<>();
    public record Branch(int menu,appeng.api.stacks.AEItemKey pattern,AEKey output,String amount) implements CustomPacketPayload {
        public static final Type<Branch> TYPE=new Type<>(ResourceLocation.parse("ae2ts:planning_branch_amount"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Branch> CODEC=StreamCodec.of((b,p)->{b.writeVarInt(p.menu);AEKey.writeKey(b,p.pattern);AEKey.writeKey(b,p.output);b.writeUtf(p.amount,256);},b->new Branch(b.readVarInt(),(appeng.api.stacks.AEItemKey)AEKey.readKey(b),AEKey.readKey(b),b.readUtf(256)));
        public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public record Edit(int menu,int revision,int handle,ItemStack expected,List<ItemStack> inputs,List<ItemStack> outputs,boolean substitute,boolean fluids) implements CustomPacketPayload {
        public static final Type<Edit> TYPE=new Type<>(ResourceLocation.parse("ae2ts:planning_pattern_edit"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Edit> CODEC=StreamCodec.of((b,p)->{
            b.writeVarInt(p.menu);b.writeVarInt(p.revision);b.writeVarInt(p.handle);ItemStack.STREAM_CODEC.encode(b,p.expected);
            stacks(b,p.inputs);stacks(b,p.outputs);b.writeBoolean(p.substitute);b.writeBoolean(p.fluids);
        },b->new Edit(b.readVarInt(),b.readVarInt(),b.readVarInt(),ItemStack.STREAM_CODEC.decode(b),stacks(b),stacks(b),b.readBoolean(),b.readBoolean()));
        private static void stacks(RegistryFriendlyByteBuf b,List<ItemStack> values){b.writeVarInt(values.size());for(var s:values)ItemStack.OPTIONAL_STREAM_CODEC.encode(b,s);}
        private static List<ItemStack> stacks(RegistryFriendlyByteBuf b){int size=b.readVarInt();if(size<0||size>81)throw new IllegalArgumentException("Pattern slots");var out=new ArrayList<ItemStack>();for(int i=0;i<size;i++)out.add(ItemStack.OPTIONAL_STREAM_CODEC.decode(b));return out;}
        public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public record Request(int menu,int revision,int action,AEKey key,int value,boolean input) implements CustomPacketPayload {
        public static final Type<Request> TYPE=new Type<>(ResourceLocation.parse("ae2ts:planning_patterns_request"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Request> CODEC=StreamCodec.of((b,p)->{
            b.writeVarInt(p.menu);b.writeVarInt(p.revision);b.writeVarInt(p.action);AEKey.writeOptionalKey(b,p.key);b.writeVarInt(p.value);b.writeBoolean(p.input);
        },b->new Request(b.readVarInt(),b.readVarInt(),b.readVarInt(),AEKey.readOptionalKey(b),b.readVarInt(),b.readBoolean()));
        public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public record Response(int menu,PlanningPatterns.View view) implements CustomPacketPayload {
        public static final Type<Response> TYPE=new Type<>(ResourceLocation.parse("ae2ts:planning_patterns_view"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Response> CODEC=StreamCodec.of((b,p)->{
            b.writeVarInt(p.menu);var v=p.view;b.writeVarInt(v.revision());AEKey.writeKey(b,v.key());b.writeBoolean(v.scanning());
            b.writeVarInt(v.outputPage());b.writeVarInt(v.inputPage());b.writeVarInt(v.outputCount());b.writeVarInt(v.inputCount());b.writeBoolean(v.changed());
            write(b,v.outputs());write(b,v.inputs());
        },b->{int menu=b.readVarInt(),rev=b.readVarInt();var key=AEKey.readKey(b);boolean scanning=b.readBoolean();
            int op=b.readVarInt(),ip=b.readVarInt(),oc=b.readVarInt(),ic=b.readVarInt();boolean changed=b.readBoolean();
            return new Response(menu,new PlanningPatterns.View(rev,key,scanning,op,ip,oc,ic,read(b),read(b),changed));});
        public Type<? extends CustomPacketPayload> type(){return TYPE;}
        private static void write(RegistryFriendlyByteBuf b,List<PlanningPatterns.Entry> entries){b.writeVarInt(entries.size());for(var e:entries){b.writeVarInt(e.handle());ItemStack.STREAM_CODEC.encode(b,e.stack());b.writeUtf(e.provider().substring(0,Math.min(256,e.provider().length())),256);}}
        private static List<PlanningPatterns.Entry> read(RegistryFriendlyByteBuf b){int n=b.readVarInt();if(n<0||n>PlanningPatterns.PAGE_SIZE)throw new IllegalArgumentException("Pattern page size");var out=new ArrayList<PlanningPatterns.Entry>();for(int i=0;i<n;i++)out.add(new PlanningPatterns.Entry(b.readVarInt(),ItemStack.STREAM_CODEC.decode(b),b.readUtf(256)));return List.copyOf(out);}
    }
    private PlanningPatternNetwork() {}
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(CreateResult.TYPE,CreateResult.CODEC,(p,c)->PlanningPatternClient.receiveCreateResult(p));
        event.registrar("1").playToServer(Create.TYPE,Create.CODEC,(p,c)->{if(c.player() instanceof ServerPlayer player&&player.containerMenu instanceof CraftConfirmMenu menu&&menu.containerId==p.menu)PlanningPatternCreate.handle(menu,player,p);});
        event.registrar("1").playToServer(Branch.TYPE,Branch.CODEC,(p,c)->{
            if(c.player() instanceof ServerPlayer player&&player.containerMenu instanceof CraftConfirmMenu menu&&menu.containerId==p.menu&&PlanningPatterns.allowed(menu,player)){
                var pattern=branchPattern(menu,p.pattern,p.output);if(pattern==null)return;
                long unit=0;for(var out:pattern.getOutputs())if(out.what().equals(p.output))unit=Math.addExact(unit,out.amount());if(unit<=0)return;
                long now=menu.getLevel().getGameTime();var previous=BRANCH_REQUESTS.get(player);if(previous!=null&&now>=previous&&now-previous<5)return;
                try{var value=p.amount.trim().equals("0")?ExactCount.ZERO:ExactCount.of(OrderAmount.parse(p.amount));
                    BRANCH_REQUESTS.put(player,now);((ExactOrderConfirmation)menu).ae2ts$branchCount(p.pattern,p.output,value.divideCeiling(unit));
                }catch(IllegalArgumentException invalid){player.displayClientMessage(net.minecraft.network.chat.Component.literal("数量无效"),true);}
            }
        });
        event.registrar("1").playToServer(Edit.TYPE,Edit.CODEC,(p,c)->{if(c.player() instanceof ServerPlayer player
                &&player.containerMenu instanceof CraftConfirmMenu menu&&menu.containerId==p.menu&&PlanningPatterns.allowed(menu,player)){
            var session=((PlanningPatternMenu)menu).ae2ts$patternSession();
            if(session!=null){boolean success=session.edit(menu,player,p.revision,p.handle,p.expected,p.inputs,p.outputs,p.substitute,p.fluids);
                player.displayClientMessage(net.minecraft.network.chat.Component.literal(success?"样板已修改，正在重新规划":"无法修改：样板已变化、已离线或编码无效"),true);send(menu,session);}
        }});
        event.registrar("1").playToServer(Request.TYPE,Request.CODEC,(p,c)->{if(c.player() instanceof ServerPlayer player)handle(player,p);});
        event.registrar("1").playToClient(Response.TYPE,Response.CODEC,(p,c)->PlanningPatternClient.receive(p));
    }
    public static appeng.api.crafting.IPatternDetails branchPattern(CraftConfirmMenu menu,
            appeng.api.stacks.AEItemKey definition,AEKey output){
        var summary=menu.getPlan();if(summary==null||output==null||definition==null)return null;
        var graph=PlanRelationships.graph(summary);int material=graph.materials().indexOf(output);
        if(material<0||graph.recipes().stream().noneMatch(r->definition.equals(r.pattern())
                &&r.outputs().stream().anyMatch(link->link.material()==material)))return null;
        var grid=PlanningPatterns.grid(menu);if(grid==null)return null;
        var decoded=appeng.api.crafting.PatternDetailsHelper.decodePattern(definition.toStack(),menu.getLevel());
        if(decoded==null)return null;
        return grid.getCraftingService().getCraftingFor(decoded.getPrimaryOutput().what()).stream()
                .filter(p->definition.equals(p.getDefinition())&&p.getOutputs().stream().anyMatch(s->s.what().equals(output)))
                .findFirst().orElse(null);
    }
    public static void handle(ServerPlayer player,Request p) {
        if(!(player.containerMenu instanceof CraftConfirmMenu menu)||menu.containerId!=p.menu||!PlanningPatterns.allowed(menu,player))return;
        var bridge=(PlanningPatternMenu)menu;var session=bridge.ae2ts$patternSession();
        if(p.action==0) {
            if(p.key==null){bridge.ae2ts$patternSession(null);return;}
            if(session!=null&&p.revision<=session.revision)return;
            session=PlanningPatterns.select(menu,p.key,p.revision);bridge.ae2ts$patternSession(session);
            if(session!=null)session.advance(menu);
        } else {
            if(session==null||session.revision!=p.revision)return;
            if(p.action==1)session.page(p.input,p.value);
            else if(p.action==2&&p.input)session.take(menu,player,p.revision,p.value,true);
            else return;
        }
        if(session!=null)send(menu,session);
    }
    public static void send(CraftConfirmMenu menu,PlanningPatterns.Session session) {
        var view=session.view();if(((PlanningPatternMenu)menu).ae2ts$patternView()==view)return;
        ((PlanningPatternMenu)menu).ae2ts$patternView(view);
        PacketDistributor.sendToPlayer((ServerPlayer)menu.getPlayer(),new Response(menu.containerId,view));
    }
}
