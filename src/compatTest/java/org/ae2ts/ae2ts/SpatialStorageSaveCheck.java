package org.ae2ts.ae2ts;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.minecraft.core.*;
import net.minecraft.world.item.Items;
import appeng.api.stacks.AEItemKey;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import org.ae2ts.ae2ts.terminal.*;
@EventBusSubscriber(modid="ae2ts")
public final class SpatialStorageSaveCheck {
 static int ticks;
 @SubscribeEvent public static void tick(ServerTickEvent.Post event)throws Exception{
  if(!Boolean.getBoolean("ae2ts.storageSaveCheck"))return;
  var server=event.getServer();var level=server.overworld();
  if(++ticks==2)for(int x=-4;x<=5;x++)for(int z=-5;z<=4;z++)level.setChunkForced(x,z,true);
  if(ticks!=220)return;
  var out=new StringBuilder();var pos=new BlockPos(16,-59,-17);var part=appeng.api.parts.PartHelper.getPartHost(level,pos).getPart(Direction.WEST);
  var terminal=(SpacetimeInventoryTerminalPart)part;var grid=terminal.getMainNode().getGrid();var key=AEItemKey.of(Items.OAK_PLANKS);var net=grid.getStorageService().getInventory();
  out.append("GRID ").append(grid.getStorageService().getClass()).append(" NET ").append(net.getClass()).append(" online ").append(terminal.getMainNode().isActive()).append('\n');
  out.append("raw ").append(net.getAvailableStacks().get(key)).append(" cached ").append(grid.getStorageService().getCachedInventory().get(key)).append(" extract ").append(net.extract(key,Long.MAX_VALUE,Actionable.SIMULATE,IActionSource.empty())).append('\n');
  var associated=new TerminalAssociatedStorage();for(int i=0;i<50;i++)associated.update(terminal);out.append("ROWS ").append(associated.rows()).append('\n');
  if(grid.getStorageService() instanceof TerminalStorageView v)for(var p:v.ae2ts$storageProviders()){
   out.append("PROVIDER ").append(p.node()).append(" owner ").append(p.node().getOwner().getClass()).append(" active ").append(p.node().isActive()).append('\n');
   for(var s:p.inventories())out.append("  ").append(s.getClass()).append(" planks ").append(s.getAvailableStacks().get(key)).append('\n');
  }
  java.nio.file.Files.writeString(java.nio.file.Path.of("storage-save-results.txt"),out.toString());System.out.println(out);server.halt(false);
 }
}
