package org.ae2ts.ae2ts;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.gametest.*;
import appeng.api.config.*;
import appeng.api.networking.security.IActionSource;
import org.ae2ts.ae2ts.dimension.*;
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class CollapseOptionalEnergyGameTests {
 private static Block block(String id){return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));}
 private static ServerLevel realm(GameTestHelper h){return h.getLevel().getServer().getLevel(TimeCollapseDimension.KEY);}
 private static void force(ServerLevel l,BlockPos p){var c=new ChunkPos(p);for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)l.setChunkForced(c.x+x,c.z+z,true);}
 @GameTest(template="empty",timeoutTicks=180,batch="collapse")
 public static void realMekanismCubeCableFluxConnectorAndAppliedFluxResource(GameTestHelper h){try{
  var l=realm(h);var p=new BlockPos(-60,40,60);force(l,p);
  l.setBlock(p,block("mekanism:basic_energy_cube").defaultBlockState(),3);
  l.setBlock(p.east(),block("mekanism:basic_universal_cable").defaultBlockState(),3);
  l.setBlock(p.east(2),block("mekanism:basic_energy_cube").defaultBlockState(),3);
  var machine=l.getBlockEntity(p);var container=machine.getClass().getMethod("getEnergyContainer").invoke(machine);container.getClass().getMethod("setEnergy",long.class).invoke(container,100000L);
  var flux=p.north(3);l.setBlock(flux,block("fluxnetworks:flux_point").defaultBlockState(),3);var point=l.getBlockEntity(flux);
  Class<?> networkClass=Class.forName("sonar.fluxnetworks.common.connection.FluxNetwork");
  boolean connected=(Boolean)point.getClass().getMethod("connect",networkClass).invoke(point,new Object[]{null});h.assertTrue(!connected,"Flux endpoint cannot enter wireless routing inside realm");
  h.runAfterDelay(90,()->{try{
   var fe=l.getCapability(Capabilities.EnergyStorage.BLOCK,p,null);h.assertTrue(fe!=null&&fe.receiveEnergy(100,false)==0&&fe.extractEnergy(100,false)==0,"Actual Mekanism FE capability blocked");
   long stored=(Long)container.getClass().getMethod("getEnergy").invoke(container);h.assertTrue(stored==100000,"Mekanism source retains pre-existing energy");
   var receiver=l.getBlockEntity(p.east(2));var rc=receiver.getClass().getMethod("getEnergyContainer").invoke(receiver);h.assertTrue((Long)rc.getClass().getMethod("getEnergy").invoke(rc)==0,"Mekanism cable cannot send to receiver");
   Class<?> energyType=Class.forName("com.glodblock.github.appflux.common.me.key.type.EnergyType");Object enumFE=java.lang.Enum.valueOf((Class)energyType,"FE");
   var key=(appeng.api.stacks.AEKey)Class.forName("com.glodblock.github.appflux.common.me.key.FluxKey").getMethod("of",energyType).invoke(null,enumFE);
   var network=new appeng.me.storage.NetworkStorage();var owner=GameTestPlayers.create(h);owner.teleportTo(l,0,20,0,0,0);
   final long[] balance={1000};network.mount(0,new appeng.api.storage.MEStorage(){public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("Test");}public long insert(appeng.api.stacks.AEKey k,long n,Actionable a,IActionSource s){if(a==Actionable.MODULATE)balance[0]+=n;return n;}public long extract(appeng.api.stacks.AEKey k,long n,Actionable a,IActionSource s){if(a==Actionable.MODULATE)balance[0]-=n;return n;}});
   var source=IActionSource.ofPlayer(owner);
   var drivePos=p.west(3);l.setBlock(drivePos,appeng.core.definitions.AEBlocks.DRIVE.block().defaultBlockState(),3);
   var drive=(appeng.blockentity.storage.DriveBlockEntity)l.getBlockEntity(drivePos);drive.onReady();
   var realStorage=(appeng.me.storage.NetworkStorage)drive.getMainNode().getGrid().getStorageService().getInventory();
   h.assertTrue(CollapseEnergyStorage.blocked(realStorage,key,IActionSource.empty()),"Actual network binding blocks FE even with empty source");
   l.removeBlock(drivePos,false);h.assertTrue(network.extract(key,100,Actionable.MODULATE,source)==0&&network.insert(key,100,Actionable.SIMULATE,source)==0&&balance[0]==1000,"Applied Flux FE-as-resource cannot bypass cable rule");
   h.getLevel().getServer().getPlayerList().remove(owner);
   for(var q:new BlockPos[]{p,p.east(),p.east(2),flux})l.removeBlock(q,false);h.succeed();
  }catch(Exception ex){throw new RuntimeException(ex);}});
 }catch(Exception ex){throw new RuntimeException(ex);}}
}

