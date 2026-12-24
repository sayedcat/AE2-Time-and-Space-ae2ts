package org.ae2ts.ae2ts;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.meinterface.TimeTechInterfaceBlockEntity;
import org.ae2ts.ae2ts.vector.*;
import java.nio.file.*;
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class VectorBarrelClientCheck {
 private static boolean started,done,pending;private static int frames,stage;private static long deadline;private static String baseline;
 @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
  if(done||!Boolean.getBoolean("ae2ts.vectorBarrelCheck"))return;
  var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
  if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("BarrelCompetition",mc::stop);}
  if(!started)return;
  if(System.nanoTime()>deadline){Files.writeString(Path.of("barrel-check.txt"),"TIMEOUT");done=true;mc.stop();return;}
  if(pending||mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
  if(mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen)mc.setScreen(null);
  if(++frames<180)return;
  pending=true;
  mc.getSingleplayerServer().execute(()->{
   StringBuilder out=new StringBuilder();
   try{
    var level=mc.getSingleplayerServer().overworld();var pos=new BlockPos(-12,-60,-33);
    var host=(TimeTechInterfaceBlockEntity)level.getBlockEntity(pos);
    out.append("host=").append(host).append("\n");
    var n=host.getMainNode();out.append("active=").append(n.isActive()).append(" powered=").append(n.isPowered()).append(" booted=").append(n.hasGridBooted()).append(" channels=").append(n.getNode().meetsChannelRequirements()).append("\n");
    var port=host.vectorConnections().get(6);out.append("port=").append(port).append(" settings=").append(host.vectorConnections().settings(port)).append("\n");
    for(String field:new String[]{"lastOutputTick","outputCursor","outputScans"}){var f=VectorConnections.class.getDeclaredField(field);f.setAccessible(true);out.append(field).append("=").append(f.get(host.vectorConnections())).append("\n");}
    out.append("time=").append(level.getGameTime()).append(" frozen=").append(level.tickRateManager().isFrozen()).append(" ticked=").append(level.shouldTickBlocksAt(pos)).append("\n");
    var barrel=(net.minecraft.world.level.block.entity.BarrelBlockEntity)level.getBlockEntity(port.target());
    int count=0;for(int i=0;i<barrel.getContainerSize();i++)count+=barrel.getItem(i).getCount();
    out.append("AUTOMATIC barrel count=").append(count).append("\n");
    out.append("barrel before=").append(barrel.isEmpty()).append(" stock=").append(host.getStorage().getAmount(0)).append("\n");
    out.append("item capability=").append(level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,port.target(),port.targetFace())).append(" generic=").append(level.getCapability(appeng.api.AECapabilities.GENERIC_INTERNAL_INV,port.target(),port.targetFace())).append("\n");
    if(stage==0){
     var neighbour=(TimeTechInterfaceBlockEntity)level.getBlockEntity(pos.west());
     out.append("neighbour ports=").append(neighbour.vectorConnections().ports()).append("\n");
     for(int i=0;i<4&&neighbour.vectorConnections().inputMode()!=VectorResourceMode.REJECT;i++)neighbour.vectorConnections().cycleMode(false);
     baseline=out.toString();stage=1;frames=0;pending=false;return;
    }
    out.insert(0,baseline+"\nAFTER DISABLING NEIGHBOUR INPUT:\n");
    if(count==0)throw new AssertionError("Barrel still empty after stopping competing input");
    out.append("PASS: automatic barrel output resumes when adjacent interface stops extracting source stock\n");
    out.append("ticker=").append(host.getBlockState().getTicker(level,host.getType())).append("\n");
   }catch(Throwable e){out.append(e);e.printStackTrace();}
   try{Files.writeString(Path.of("barrel-check.txt"),out.toString());}catch(Exception e){throw new RuntimeException(e);}
   mc.execute(()->{done=true;mc.stop();});
  });
 }
}
