package org.ae2ts.ae2ts.crafting.memory;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import java.util.List;
import java.util.ArrayList;
import net.minecraft.network.*;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
public final class MemoryNetwork {
 public record Motion(int menu,ItemStack stack,int from,int to) implements CustomPacketPayload {
  public static final Type<Motion> TYPE=new Type<>(ResourceLocation.parse("ae2ts:memory_motion"));
  public static final StreamCodec<RegistryFriendlyByteBuf,Motion> CODEC=StreamCodec.of((b,p)->{b.writeVarInt(p.menu);ItemStack.STREAM_CODEC.encode(b,p.stack);b.writeInt(p.from);b.writeInt(p.to);},b->new Motion(b.readVarInt(),ItemStack.STREAM_CODEC.decode(b),b.readInt(),b.readInt()));
  public Type<? extends CustomPacketPayload> type(){return TYPE;}
 }
 private record Route(int menu,appeng.api.stacks.AEItemKey item,int from,int to){}
 private static final java.util.Map<ServerPlayer,java.util.Map<Route,Integer>> MOTIONS=new java.util.WeakHashMap<>();
 public static void motion(ServerPlayer p,appeng.menu.AEBaseMenu menu,ItemStack stack,int from,int to){if(!p.hasDisconnected()&&!stack.isEmpty())MOTIONS.computeIfAbsent(p,k->new java.util.LinkedHashMap<>()).merge(new Route(menu.containerId,appeng.api.stacks.AEItemKey.of(stack),from,to),stack.getCount(),(a,b)->Math.min(64,a+b));}
 public static void flushMotion(ServerPlayer player){var routes=MOTIONS.remove(player);if(routes==null||player.hasDisconnected())return;int sent=0;for(var entry:routes.entrySet()){if(sent++>=64)break;var r=entry.getKey();net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player,new Motion(r.menu,r.item.toStack(entry.getValue()),r.from,r.to));}}
 public record Selection(ResourceLocation recipe, ItemStack output) {}
 public record Sync(List<Selection> recipes) implements CustomPacketPayload {
  public static final Type<Sync> TYPE=new Type<>(ResourceLocation.parse("ae2ts:recipe_memory_sync"));
  public static final StreamCodec<RegistryFriendlyByteBuf,Sync> CODEC=StreamCodec.of((b,p)->{
   b.writeVarInt(p.recipes.size());
   for(var entry:p.recipes){
    b.writeResourceLocation(entry.recipe);
    ItemStack.STREAM_CODEC.encode(b,entry.output);
   }
  },b->{
   int n=b.readVarInt();
   if(n<0||n>RecipeMemory.LIMIT)throw new IllegalArgumentException("Memory limit");
   var list=new ArrayList<Selection>(n);
   for(int i=0;i<n;i++)list.add(new Selection(b.readResourceLocation(),ItemStack.STREAM_CODEC.decode(b)));
   return new Sync(list);
  });
  public Type<? extends CustomPacketPayload> type(){return TYPE;}
 }

 public record Toggle(ResourceLocation recipe, ItemStack output,
                      List<ItemStack> grid) implements CustomPacketPayload {
  public static final Type<Toggle> TYPE=new Type<>(ResourceLocation.parse("ae2ts:recipe_memory"));
  public static final StreamCodec<RegistryFriendlyByteBuf,Toggle> CODEC=StreamCodec.of((b,p)->{
   b.writeResourceLocation(p.recipe);
   ItemStack.STREAM_CODEC.encode(b,p.output);
   b.writeBoolean(!p.grid.isEmpty());
   for(var slot:p.grid)ItemStack.OPTIONAL_STREAM_CODEC.encode(b,slot);
  },b->{
   var id=b.readResourceLocation();
   var output=ItemStack.STREAM_CODEC.decode(b);
   var grid=new ArrayList<ItemStack>();
   if(b.readBoolean())for(int i=0;i<9;i++)grid.add(ItemStack.OPTIONAL_STREAM_CODEC.decode(b));
   return new Toggle(id,output,grid);
  });
  public Type<? extends CustomPacketPayload> type(){return TYPE;}
 }
 public static void send(ServerPlayer player){
  send(player,RecipeMemory.recipes(player));
 }
 static void send(ServerPlayer player,java.util.Map<appeng.api.stacks.AEItemKey,RecipeMemory.Route> routes){
  var recipes=routes.values().stream()
    .map(route->new Selection(route.holder().id(),route.output())).toList();
  net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player,new Sync(recipes));
 }
 public static void register(RegisterPayloadHandlersEvent event){
  event.registrar("1").playToClient(Motion.TYPE,Motion.CODEC,(p,c)->MemoryMotionClient.accept(p));
  var registrar=event.registrar("2");
  registrar.playToClient(Sync.TYPE,Sync.CODEC,(p,c)->MemoryClient.sync(p.recipes));
  registrar.playToServer(Toggle.TYPE,Toggle.CODEC,(p,c)->{
   if(c.player() instanceof ServerPlayer player){
    RecipeMemory.toggle(player,p.recipe,p.output,p.grid);
    if(player.containerMenu instanceof appeng.helpers.ICraftingGridMenu grid&&grid.getGridNode()!=null)
     RecipeMemory.prune(player,grid.getGridNode().getGrid().getCraftingService());
    send(player);
   }
  });
 }
}
