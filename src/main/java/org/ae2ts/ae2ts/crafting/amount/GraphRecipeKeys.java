package org.ae2ts.ae2ts.crafting.amount;

@net.neoforged.fml.common.EventBusSubscriber(modid="ae2ts",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class GraphRecipeKeys {
 @net.neoforged.bus.api.SubscribeEvent(priority=net.neoforged.bus.api.EventPriority.HIGHEST)
 public static void key(net.neoforged.neoforge.client.event.ScreenEvent.KeyPressed.Pre event){
  if(event.getScreen() instanceof CycleGraphScreen screen&&screen.recipeKey(event.getKeyCode(),event.getScanCode()))event.setCanceled(true);
 }
}
