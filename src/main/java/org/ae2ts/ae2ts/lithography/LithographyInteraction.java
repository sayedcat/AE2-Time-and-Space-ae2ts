package org.ae2ts.ae2ts.lithography;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid="ae2ts")
public final class LithographyInteraction {
 @SubscribeEvent public static void click(PlayerInteractEvent.RightClickBlock e){
  boolean retrieve=e.getEntity().isShiftKeyDown();
  if(retrieve&&(!e.getItemStack().isEmpty()||e.getHand()!=InteractionHand.MAIN_HAND))return;
  if(e.getItemStack().getItem() instanceof org.ae2ts.ae2ts.block.StructureSchedulerItem)return;
  if(!(e.getEntity() instanceof ServerPlayer p)||p.isSpectator()||!org.ae2ts.ae2ts.block.SpatialAccess.mayEdit(p,e.getPos()))return;
  var formed=LithographyStructure.find(e.getLevel(),e.getPos());if(formed==null)return;
  if(!(e.getLevel().getBlockEntity(formed.input()) instanceof LithographyInputEntity be))return;
  if(retrieve){
   if(!e.getPos().equals(formed.input())||be.rotors()==0)return;
   p.getInventory().placeItemBackInInventory(be.removeRotors());
   e.setCanceled(true);e.setCancellationResult(InteractionResult.CONSUME);
   return;
  }
  e.setCanceled(true);e.setCancellationResult(InteractionResult.CONSUME);
  var held=e.getItemStack();
  if(e.getPos().equals(formed.input())&&LithographyInputEntity.accepts(held)){
   var rest=net.neoforged.neoforge.items.ItemHandlerHelper.insertItemStacked(be.input(),held.copy(),false);
   if(!p.getAbilities().instabuild)held.shrink(held.getCount()-rest.getCount());
   return;
  }
  p.openMenu(new SimpleMenuProvider((id,inv,viewer)->new LithographyMenu(id,inv,be,e.getPos()),Component.translatable("menu.ae2ts.lithography")),b->{b.writeBlockPos(formed.input());b.writeBlockPos(e.getPos());});
 }
}
