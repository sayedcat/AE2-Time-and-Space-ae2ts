package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.me.storage.NetworkStorage;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class EmptyNetworkTransferGameTests {
 @GameTest(template="empty") public static void emptyPickTransfersDoNotReachMountedStorage(GameTestHelper h){
  var network=new NetworkStorage();long[] balance={10};int[] calls={0};
  network.mount(0,new MEStorage(){
   public Component getDescription(){return Component.literal("Transfer witness");}
   public long insert(AEKey k,long n,Actionable a,IActionSource s){h.assertTrue(k!=null&&n>0,"Only valid inserts forwarded");calls[0]++;if(a==Actionable.MODULATE)balance[0]+=n;return n;}
   public long extract(AEKey k,long n,Actionable a,IActionSource s){h.assertTrue(k!=null&&n>0,"Only valid extracts forwarded");calls[0]++;long v=Math.min(n,balance[0]);if(a==Actionable.MODULATE)balance[0]-=v;return v;}
  });
  var source=IActionSource.empty();var key=AEItemKey.of(Items.IRON_INGOT);
  for(var mode:Actionable.values())for(long amount:new long[]{0,-1,1,64}){
   h.assertTrue(network.insert(null,amount,mode,source)==0&&network.extract(null,amount,mode,source)==0,"Null key no-op "+mode+" "+amount);
   if(amount<=0)h.assertTrue(network.insert(key,amount,mode,source)==0&&network.extract(key,amount,mode,source)==0,"Empty amount no-op");
  }
  h.assertTrue(calls[0]==0&&balance[0]==10,"Empty requests cannot mutate mounted storage");
  h.assertTrue(network.insert(key,4,Actionable.SIMULATE,source)==4&&balance[0]==10,"Valid simulation unchanged");
  h.assertTrue(network.insert(key,4,Actionable.MODULATE,source)==4&&balance[0]==14,"Valid insert unchanged");
  h.assertTrue(network.extract(key,3,Actionable.MODULATE,source)==3&&balance[0]==11,"Valid extract unchanged");
  h.succeed();
 }
}
