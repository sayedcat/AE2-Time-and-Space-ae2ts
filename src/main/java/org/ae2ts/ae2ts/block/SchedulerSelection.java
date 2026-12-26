package org.ae2ts.ae2ts.block;
import net.minecraft.core.*;
import net.minecraft.network.*;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.ae2ts.ae2ts.Ae2ts;
@EventBusSubscriber(modid=Ae2ts.MOD_ID)
public final class SchedulerSelection {
 public record Select(int entry,int direction,boolean offhand) implements CustomPacketPayload{
  public static final Type<Select> TYPE=new Type<>(ResourceLocation.parse("ae2ts:scheduler_select"));
  public static final StreamCodec<RegistryFriendlyByteBuf,Select> CODEC=StreamCodec.of((b,v)->{b.writeVarInt(v.entry);b.writeVarInt(v.direction);b.writeBoolean(v.offhand);},b->new Select(b.readVarInt(),b.readVarInt(),b.readBoolean()));
  @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
 }
 public static void register(RegisterPayloadHandlersEvent e){e.registrar("1").playToServer(Select.TYPE,Select.CODEC,(v,c)->c.enqueueWork(()->{var p=c.player();var s=v.offhand?p.getOffhandItem():p.getMainHandItem();if(!(s.getItem() instanceof StructureSchedulerItem)||v.entry<0||v.entry>=SchedulerCatalog.entries().size()||v.direction<0||v.direction>=6)return;save(s,v.entry,Direction.values()[v.direction]);}));}
 public static int entry(ItemStack s){return s.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getInt("SchedulerEntry");}
 public static Direction facing(ItemStack s){return Direction.from3DDataValue(s.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getInt("SchedulerFacing"));}
 public static boolean selected(ItemStack s){return s.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().contains("SchedulerEntry");}
 public static void save(ItemStack s,int id,Direction f){CustomData.update(DataComponents.CUSTOM_DATA,s,t->{t.putInt("SchedulerEntry",id);t.putInt("SchedulerFacing",f.ordinal());});}
 @SubscribeEvent public static void click(PlayerInteractEvent.RightClickBlock e){if(!(e.getItemStack().getItem() instanceof StructureSchedulerItem))return;
 e.setCanceled(true);e.setCancellationResult(net.minecraft.world.InteractionResult.sidedSuccess(e.getLevel().isClientSide));
 if(!e.getEntity().isShiftKeyDown()){if(e.getLevel().isClientSide)org.ae2ts.ae2ts.block.client.SchedulerScreen.open(e.getHand());return;}
 if(e.getEntity() instanceof net.minecraft.server.level.ServerPlayer p){if(!selected(e.getItemStack()))return;var origin=e.getLevel().getBlockState(e.getPos()).canBeReplaced()?e.getPos():e.getPos().relative(e.getFace());SchedulerCatalog.build(p,entry(e.getItemStack()),facing(e.getItemStack()),origin);}}
}
