package org.ae2ts.ae2ts.compat.client;

import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class TimeWorkstationModels {
 @SubscribeEvent public static void models(ModelEvent.RegisterAdditional event){
  if(!net.neoforged.fml.ModList.get().isLoaded("neoecoae"))return;
  for(String state:new String[]{"off","on"})event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("ae2ts","block/time_workstation_"+state)));
 }
 private TimeWorkstationModels(){}
}
