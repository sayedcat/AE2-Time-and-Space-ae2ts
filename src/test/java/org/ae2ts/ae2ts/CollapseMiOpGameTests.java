package org.ae2ts.ae2ts;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.*;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.dimension.*;
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class CollapseMiOpGameTests {
 private static ServerLevel realm(GameTestHelper h){return h.getLevel().getServer().getLevel(TimeCollapseDimension.KEY);}
 private static Object place(ServerLevel l,BlockPos p,String id){var c=new ChunkPos(p);for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)l.setChunkForced(c.x+x,c.z+z,true);var b=BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));if(b==net.minecraft.world.level.block.Blocks.AIR)throw new AssertionError("Missing "+id);l.removeBlock(p,false);l.setBlock(p,b.defaultBlockState(),3);var be=l.getBlockEntity(p);if(id.startsWith("draconicevolution:"))be.loadWithComponents(be.saveWithoutMetadata(l.registryAccess()),l.registryAccess());return be;}
 private static Object call(Object o,String m,Class<?>[] types,Object... args)throws Exception{return o.getClass().getMethod(m,types).invoke(o,args);}
 @GameTest(template="empty",timeoutTicks=120,batch="collapse")
 public static void realMiEuCapabilityRetainsStoredCharge(GameTestHelper h){try{
  var l=realm(h);var p=new BlockPos(70,35,70);var machine=place(l,p,"modern_industrialization:electric_furnace");
  var energy=call(machine,"getEnergyComponent",new Class<?>[]{});var sim=Class.forName("aztech.modern_industrialization.util.Simulation");var act=Enum.valueOf((Class)sim,"ACT");call(energy,"insertEu",new Class<?>[]{long.class,sim},1000L,act);
  var api=(BlockCapability)Class.forName("aztech.modern_industrialization.api.energy.EnergyApi").getField("SIDED").get(null);var storage=l.getCapability(api,p,Direction.NORTH);
  h.assertTrue(storage!=null,"Real EU capability exists");var contract=api.typeClass();
  h.assertTrue((Long)contract.getMethod("receive",long.class,boolean.class).invoke(storage,100L,false)==0&&(Long)contract.getMethod("extract",long.class,boolean.class).invoke(storage,100L,false)==0,"MI EU receive/extract blocked");
  h.assertTrue((Long)call(energy,"getEu",new Class<?>[]{})==1000,"MI pre-existing EU preserved");
  var outside=h.absolutePos(new BlockPos(2,1,2));var normal=place(h.getLevel(),outside,"modern_industrialization:electric_furnace");var normalStorage=h.getLevel().getCapability(api,outside,Direction.NORTH);
  h.assertTrue((Long)contract.getMethod("receive",long.class,boolean.class).invoke(normalStorage,100L,false)==100,"Normal world MI transfer unchanged");
  l.removeBlock(p,false);h.succeed();
 }catch(Exception ex){throw new RuntimeException(ex);}}
 @GameTest(template="empty",timeoutTicks=150,batch="collapse")
 public static void realDraconicCrystalPrivateBalancingAndOpCapability(GameTestHelper h){try{
  var l=realm(h);var p=new BlockPos(-70,35,-70);var a=place(l,p,"draconicevolution:basic_relay_crystal");var b=place(l,p.east(3),"draconicevolution:basic_relay_crystal");
  var field=a.getClass().getSuperclass().getDeclaredField("opStorage");field.setAccessible(true);var charge=field.get(a);call(charge,"receiveOP",new Class<?>[]{long.class,boolean.class},500000L,false);h.assertTrue((Long)call(a,"getEnergyStored",new Class<?>[]{})==500000,"Seeded real OP source, got "+call(a,"getEnergyStored",new Class<?>[]{}));
  var link=Class.forName("com.brandon3055.draconicevolution.api.energy.ICrystalLink");call(a,"createLink",new Class<?>[]{link},b);call(b,"createLink",new Class<?>[]{link},a);
  call(a,"balanceLinkedDevices",new Class<?>[]{});call(a,"modifyEnergyStored",new Class<?>[]{long.class},100L);
  var caps=Class.forName("com.brandon3055.brandonscore.api.power.OPStorage");
  var capClass=Class.forName("com.brandon3055.brandonscore.capability.CapabilityOP");
  var api=(BlockCapability)capClass.getField("BLOCK").get(null);var ioPos=p.south(3);place(l,ioPos,"draconicevolution:basic_io_crystal");var storage=l.getCapability(api,ioPos,Direction.DOWN);var contract=api.typeClass();
  h.assertTrue(storage!=null,"Real OP capability exists");
  h.assertTrue((Long)contract.getMethod("receiveOP",long.class,boolean.class).invoke(storage,100L,false)==0&&(Long)contract.getMethod("extractOP",long.class,boolean.class).invoke(storage,100L,false)==0&&(Long)contract.getMethod("modifyEnergyStored",long.class).invoke(storage,100L)==0,"OP receive/extract/direct modifier blocked");
  h.runAfterDelay(60,()->{try{h.assertTrue((Long)call(a,"getEnergyStored",new Class<?>[]{})==500000&&(Long)call(b,"getEnergyStored",new Class<?>[]{})==0,"Actual linked crystals never balance during live ticks: source="+call(a,"getEnergyStored",new Class<?>[]{})+", receiver="+call(b,"getEnergyStored",new Class<?>[]{}));l.removeBlock(p,false);l.removeBlock(p.east(3),false);l.removeBlock(ioPos,false);h.succeed();}catch(Exception ex){throw new RuntimeException(ex);}});
 }catch(Exception ex){throw new RuntimeException(ex);}}
}
