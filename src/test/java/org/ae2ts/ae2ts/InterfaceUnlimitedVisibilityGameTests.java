package org.ae2ts.ae2ts;

import appeng.api.AECapabilities;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class InterfaceUnlimitedVisibilityGameTests {
    @GameTest(template="empty",timeoutTicks=240) public static void surpassBlockUnlimitedListing(GameTestHelper h){test(h,2,false);}
    @GameTest(template="empty",timeoutTicks=240) public static void catchupBlockUnlimitedListing(GameTestHelper h){test(h,1,false);}
    @GameTest(template="empty",timeoutTicks=240) public static void surpassPartUnlimitedListing(GameTestHelper h){test(h,2,true);}
    @GameTest(template="empty",timeoutTicks=240) public static void catchupPartUnlimitedListing(GameTestHelper h){test(h,1,true);}
    private static void test(GameTestHelper h,int tier,boolean part) {
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        var pos=new BlockPos(2,1,1);final TimeTechInterfaceHost host;
        if(part){
            PartHelper.setPart(h.getLevel(),h.absolutePos(pos),null,null,AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
            host=PartHelper.setPart(h.getLevel(),h.absolutePos(pos),Direction.UP,null,tier==2?TimeTechInterfaceRegistration.SURPASS_PART.get():TimeTechInterfaceRegistration.CATCHUP_PART.get());
        }else{
            h.setBlock(pos,tier==2?TimeTechInterfaceRegistration.SURPASS_BLOCK.get():TimeTechInterfaceRegistration.CATCHUP_BLOCK.get());
            host=(TimeTechInterfaceHost)h.getBlockEntity(pos);
        }
        h.runAtTickTime(80,()->{
            var keys=new AEKey[]{AEItemKey.of(Items.IRON_INGOT),AEFluidKey.of(Fluids.WATER)};
            var counts=new KeyCounter();for(var key:keys)counts.add(key,9000);
            host.timeLogic().grid().getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Unlimited visibility source");}
                public void getAvailableStacks(KeyCounter out){out.addAll(counts);}
                public long insert(AEKey k,long n,Actionable a,IActionSource s){if(a==Actionable.MODULATE)counts.add(k,n);return n;}
                public long extract(AEKey k,long n,Actionable a,IActionSource s){long take=Math.min(n,counts.get(k));if(a==Actionable.MODULATE)counts.remove(k,take);return take;}
            }));
            for(int i=0;i<keys.length;i++)host.getConfig().setStack(i,new GenericStack(keys[i],7));
            h.runAfterDelay(30,()->{
                var external=h.getLevel().getCapability(AECapabilities.ME_STORAGE,h.absolutePos(pos),part?Direction.UP:Direction.EAST);
                h.assertTrue(external!=null,"Actual exposed ME capability");
                for(var key:keys)h.assertTrue(external.getAvailableStacks().get(key)==7,"Finite listing reports old configured seven");
                for(int i=0;i<keys.length;i++)host.timeLogic().setUnlimited(i,true);
                for(var key:keys){
                    long visible=external.getAvailableStacks().get(key);
                    h.assertTrue(visible==9000,"Unlimited listing must immediately report actual network balance instead of old seven: "+visible);
                    long amount=external.extract(key,Math.min(1000,visible),Actionable.MODULATE,IActionSource.empty());
                    h.assertTrue(amount==1000 && counts.get(key)==8000,"Consumer driven by reported count transfers beyond old finite amount");
                }
                h.setBlock(4,1,1,TimeTechInterfaceRegistration.TIME_BLOCK.get());
                var target=(TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(4,1,1));
                for(var key:keys)counts.add(key,50000);
                org.ae2ts.ae2ts.vector.VectorTransfer.pushGeneric(host.getStorage(),target.getReturnInventory(),org.ae2ts.ae2ts.vector.VectorResourceMode.ITEMS);
                h.assertTrue(target.getReturnInventory().getAmount(0)==58000 && target.getReturnInventory().getAmount(1)==58000,
                        "Unlimited vector output is not clamped to physical finite stock capacity");
                for(var key:keys)counts.add(key,8000);
                host.getConfig().setStack(2,new GenericStack(keys[0],3));host.timeLogic().setUnlimited(2,true);
                h.assertTrue(external.getAvailableStacks().get(keys[0])==8000,"Duplicate configured keys do not multiply projected network balance");
                var grid=host.timeLogic().grid();
                grid.getStorageService().addGlobalStorageProvider(m->m.mount(external));
                h.assertTrue(grid.getStorageService().getInventory().getAvailableStacks().get(keys[0])==8000,"Same-network mounted interface cannot duplicate network resources or recurse");
                for(int i=0;i<3;i++)host.timeLogic().setUnlimited(i,false);
                h.assertTrue(external.getAvailableStacks().get(keys[0])==0,"Finite mode restores real local quantity");
                h.succeed();
            });
        });
    }
}
