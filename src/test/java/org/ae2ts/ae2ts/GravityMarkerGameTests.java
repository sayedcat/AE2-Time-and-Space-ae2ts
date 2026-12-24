package org.ae2ts.ae2ts;

import Item.ModItem;
import java.util.*;
import appeng.api.config.Actionable;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.api.networking.security.IActionSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.substance.TimeKey;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public class GravityMarkerGameTests {
 @GameTest(template="empty",batch="gravity_marker_0",timeoutTicks=180) public static void timeMarkerRules(GameTestHelper h){run(h,0,1000,30000);}
 @GameTest(template="empty",batch="gravity_marker_1",timeoutTicks=180) public static void catchupMarkerRules(GameTestHelper h){run(h,1,100000,300000);}
 @GameTest(template="empty",batch="gravity_marker_2",timeoutTicks=180) public static void surpassMarkerRules(GameTestHelper h){run(h,2,5000000,1000000);}
 private static void run(GameTestHelper h,int tier,long yield,long fee){
  var part=TimeAttachedProductionGameTests.setup(h,tier,false);TimeAttachedProductionGameTests.rejectBoth(part);
  var level=h.getLevel();var target=h.absolutePos(new BlockPos(2,2,1));
  h.runAtTickTime(80,()->{
   var markerStack=new ItemStack(Items.COBBLESTONE);markerStack.set(DataComponents.CUSTOM_NAME,Component.literal("Crystal fuel"));var marker=AEItemKey.of(markerStack);var plain=AEItemKey.of(Items.COBBLESTONE);
   var stock=new KeyCounter();boolean[] shortItem={false},rejectRefund={false},reenter={false};
   part.timeLogic().grid().getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
    public Component getDescription(){return Component.literal("Finite exact marker source");}
    public void getAvailableStacks(KeyCounter out){out.addAll(stock);}
    public long extract(AEKey k,long n,Actionable a,IActionSource s){
     long got=Math.min(n,stock.get(k));if(a==Actionable.MODULATE){if(k.equals(marker)&&shortItem[0])got=Math.max(0,got-1);stock.remove(k,got);if(k.equals(marker)&&reenter[0]){part.attachedProduction().clear();part.attachedProduction().tick();}}
     return got;
    }
    public long insert(AEKey k,long n,Actionable a,IActionSource s){if(rejectRefund[0]||!k.equals(marker)&&!k.equals(plain))return 0;if(a==Actionable.MODULATE)stock.add(k,n);return n;}
   }));
   long old=level.getGameTime();long[] now={old-old%10+10};long need=yield*1000;
   Runnable tick=()->{level.getServer().getWorldData().overworldData().setGameTime(now[0]);now[0]+=10;part.attachedProduction().tick();};
   try{
    level.setBlock(target,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ae2_gvt:damaged_budding_paradox")).defaultBlockState(),3);
    var product=TimePartAttachedProduction.motherProduct(level,level.getBlockState(target));
    TimeAttachedProductionGameTests.fund(part,fee);stock.set(marker,need);stock.set(plain,need);tick.run();
    h.assertTrue(part.getReturnInventory().isEmpty()&&stock.get(marker)==need,"Missing item configuration cannot produce or consume");
    part.timeLogic().getConfig().setStack(0,new GenericStack(marker,1));stock.set(marker,need-1);tick.run();
    h.assertTrue(part.getReturnInventory().isEmpty()&&stock.get(marker)==need-1&&TimeAttachedProductionGameTests.balance(part)==fee,"Short one exact marker refuses without consuming time; plain components cannot substitute");
    stock.set(marker,need);shortItem[0]=true;rejectRefund[0]=true;tick.run();
    h.assertTrue(part.getReturnInventory().isEmpty()&&TimeAttachedProductionGameTests.balance(part)==fee,"Short actual extraction never produces");
    var saved=new net.minecraft.nbt.CompoundTag();part.attachedProduction().save(saved,level.registryAccess());
    part.attachedProduction().load(saved,level.registryAccess());shortItem[0]=false;rejectRefund[0]=false;part.timeLogic().getConfig().clear();tick.run();tick.run();tick.run();
    long refund=0;for(int i=0;i<part.getReturnInventory().size();i++)if(marker.equals(part.getReturnInventory().getKey(i)))refund+=part.getReturnInventory().getAmount(i);
    h.assertTrue(refund==need-1,"Refused refund remains durable across NBT, including five-billion input: expected="+(need-1)+" actual="+refund+" saved="+saved+" stock="+stock.get(marker));part.getReturnInventory().clear();
    part.timeLogic().getConfig().setStack(0,new GenericStack(marker,1));stock.set(marker,need);TimeAttachedProductionGameTests.network(part).extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.MODULATE,part.timeLogic().source());TimeAttachedProductionGameTests.fund(part,fee-1);tick.run();
    h.assertTrue(stock.get(marker)==need&&part.getReturnInventory().isEmpty(),"Short time fee never consumes markers");
    TimeAttachedProductionGameTests.fund(part,1);
    h.assertTrue(stock.get(marker)==need&&TimeAttachedProductionGameTests.balance(part)==fee&&part.getReturnInventory().isEmpty(),"Restored time fee leaves marker untouched until next attempt");
    stock.set(marker,need);part.timeLogic().getConfig().setStack(0,new GenericStack(plain,1));part.timeLogic().getConfig().setStack(1,new GenericStack(marker,1));stock.set(plain,need-1);
    for(int i=0;i<part.getReturnInventory().size();i++)part.getReturnInventory().setStack(i,new GenericStack(AEItemKey.of(Items.DIRT),Integer.MAX_VALUE));
    tick.run();h.assertTrue(stock.get(marker)==need&&TimeAttachedProductionGameTests.balance(part)==fee,"Full return buffer never consumes markers or time");part.getReturnInventory().clear();
    reenter[0]=true;tick.run();reenter[0]=false;
    long produced=0;for(int i=0;i<part.getReturnInventory().size();i++)if(product.equals(part.getReturnInventory().getKey(i)))produced+=part.getReturnInventory().getAmount(i);
    h.assertTrue(produced==yield&&stock.get(marker)==0&&stock.get(plain)==need-1&&TimeAttachedProductionGameTests.balance(part)==0,"Next configured exact marker funds one full batch despite reentry; long marker cost preserved");
    part.getReturnInventory().clear();part.timeLogic().getConfig().clear();
    if(tier==2){
     part.setInfinityMode(true);var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));drive.getInternalInventory().setItemDirect(0,ModItem.CREATIVE_TIME_CELL.toStack());
     var received=new long[1];part.timeLogic().grid().getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){public Component getDescription(){return Component.literal("Infinity real room");}public long insert(AEKey k,long n,Actionable a,IActionSource s){long got=k.equals(product)?Math.min(n,123-received[0]):0;if(a==Actionable.MODULATE)received[0]+=got;return got;}}));
     stock.clear();tick.run();h.assertTrue(received[0]==123&&stock.get(marker)==0,"Infinity needs no marker and fills only actual accepted room: "+received[0]);
    }
    h.succeed();
   }finally{level.getServer().getWorldData().overworldData().setGameTime(old);level.removeBlock(target,false);}
  });
 }
}

