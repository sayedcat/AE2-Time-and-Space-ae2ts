package org.ae2ts.ae2ts;
@net.neoforged.fml.common.EventBusSubscriber(modid=Ae2ts.MOD_ID)
public final class BrainDamageConversion {
 @net.neoforged.bus.api.SubscribeEvent(priority=net.neoforged.bus.api.EventPriority.LOWEST)
 public static void damage(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event){
  if(event.isCanceled()||!(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player)||!BrainInterfaceManager.hasImplant(player))return;
  var cpu=BrainInterfaceManager.damageCpu(player);if(cpu!=null&&cpu.absorbDamage(event.getAmount()))event.setCanceled(true);
 }
 private BrainDamageConversion(){}
}
