package org.ae2ts.ae2ts.block;
import net.minecraft.core.*;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
@EventBusSubscriber(modid="ae2ts")
public final class TimeArrayCoreLock {
 public static boolean locked(Level level,BlockPos pos){
  for(var d:Direction.values()){var q=pos.relative(d,15);if(level.hasChunkAt(q)&&level.getBlockEntity(q) instanceof AccessPortBlockEntity port&&!port.isSpatialPort()&&port.switchedOn()&&RecursiveTimeEntropyBlueprint.rear(port).equals(pos))return true;}
  return false;
 }
 @SubscribeEvent public static void broken(BlockEvent.BreakEvent e){if(e.getLevel() instanceof Level l&&locked(l,e.getPos())){e.setCanceled(true);e.getPlayer().displayClientMessage(net.minecraft.network.chat.Component.translatable("gui.ae2ts.time_port.modules_locked"),true);}}
}
