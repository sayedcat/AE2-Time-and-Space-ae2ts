package org.ae2ts.ae2ts.crafting.memory;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.Slot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class MemoryMotionClient {
 private record Flight(MemoryNetwork.Motion packet,long started){}
 private static final List<Flight> FLIGHTS=new ArrayList<>();
 public static void accept(MemoryNetwork.Motion packet){FLIGHTS.removeIf(f->f.packet.menu()==packet.menu()&&f.packet.from()==packet.from()&&f.packet.to()==packet.to()&&net.minecraft.world.item.ItemStack.isSameItemSameComponents(f.packet.stack(),packet.stack()));while(FLIGHTS.size()>=128)FLIGHTS.removeFirst();FLIGHTS.add(new Flight(packet,net.minecraft.Util.getMillis()));}
 @SubscribeEvent public static void render(ScreenEvent.Render.Post event){
  long now=net.minecraft.Util.getMillis();FLIGHTS.removeIf(f->now-f.started>90);
  if(!(event.getScreen() instanceof appeng.client.gui.me.common.MEStorageScreen<?> screen))return;
  var menu=screen.getMenu();var matrix=menu.slots.stream().filter(s->s instanceof appeng.menu.slot.CraftingMatrixSlot).toList();if(matrix.size()!=9)return;
  var output=menu.slots.stream().filter(s->s instanceof appeng.menu.slot.CraftingTermSlot&&s.isActive()).findFirst().orElse(null);if(output==null)return;
  var g=event.getGuiGraphics();g.pose().pushPose();g.pose().translate(screen.getGuiLeft(),screen.getGuiTop(),500);
  for(var flight:FLIGHTS){var p=flight.packet;if(p.menu()!=menu.containerId)continue;
   double[] a=point(screen,p.from(),matrix,output),b=p.to()>=0?new double[]{matrix.get(p.to()).x,matrix.get(p.to()).y}:network(screen);
   double t=Math.clamp((now-flight.started)/90d,0,1);double eased=t*t*(3-2*t);
   int x=(int)(a[0]+(b[0]-a[0])*eased),y=(int)(a[1]+(b[1]-a[1])*eased-Math.sin(t*Math.PI)*12);
   g.renderItem(p.stack(),x,y);g.renderItemDecorations(Minecraft.getInstance().font,p.stack(),x,y);
  }g.pose().popPose();
 }
 private static double[] point(appeng.client.gui.me.common.MEStorageScreen<?> screen,int source,List<Slot> matrix,Slot output){
  if(source==-2)return new double[]{output.x,output.y};if(source<=-3&&source>=-11){var s=matrix.get(-3-source);return new double[]{s.x,s.y};}
  if(source>=0)for(var s:screen.getMenu().slots)if(s.container==Minecraft.getInstance().player.getInventory()&&s.getContainerSlot()==source)return new double[]{s.x,s.y};
  return network(screen);
 }
 private static double[] network(appeng.client.gui.me.common.MEStorageScreen<?> screen){
  var slot=screen.getMenu().slots.stream().filter(s->s.getClass().getSimpleName().contains("ME")&&!(s instanceof appeng.menu.slot.CraftingMatrixSlot)).findFirst().orElse(null);
  return slot==null?new double[]{25,35}:new double[]{slot.x,slot.y};
 }
 private MemoryMotionClient(){}
}
