package org.ae2ts.ae2ts.vector;

import appeng.api.config.Actionable;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import me.ramidzkh.mekae2.ae2.MekanismKey;
import mekanism.common.registries.MekanismChemicals;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.meinterface.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VectorKeyTransactionGameTests {
    @GameTest(template="empty") public static void chemicalActualRefusalRestoresRealStock(GameTestHelper h) {
        var key=MekanismKey.of(MekanismChemicals.HYDROGEN.asStack(1));
        h.setBlock(1,1,1,TimeTechInterfaceRegistration.TIME_BLOCK.get());
        var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(1,1,1));
        host.getStorage().setStack(0,new GenericStack(key,1000));
        VectorTransfer.send(host.getStorage(),0,key,700,n->123);
        h.assertTrue(host.getStorage().getAmount(0)==877,"Actual short acceptance restores rejected chemical quantity");
        VectorTransfer.send(host.getStorage(),0,key,700,n->0);
        h.assertTrue(host.getStorage().getAmount(0)==877,"Actual full refusal keeps original chemical stock");
        var actual=new KeyCounter();
        long accepted=host.getReturnInventory().receive(key,1000,n->{actual.add(key,Math.min(77,n));return Math.min(77,n);});
        h.assertTrue(accepted==77 && host.getReturnInventory().getAmount(0)==77 && actual.get(key)==77,"Return buffer records actual extracted amount rather than simulated request");
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=160) public static void unlimitedLargeRefusalKeepsEveryChemicalUnit(GameTestHelper h) {
        var key=MekanismKey.of(MekanismChemicals.HYDROGEN.asStack(1));
        h.setBlock(1,1,1,appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2,1,1,TimeTechInterfaceRegistration.SURPASS_BLOCK.get());
        var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
        h.runAtTickTime(80,()->{
            final long[] balance={20000000};
            host.timeLogic().grid().getStorageService().addGlobalStorageProvider(m->m.mount(new appeng.api.storage.MEStorage(){
                public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("Large chemical source");}
                public void getAvailableStacks(KeyCounter out){out.add(key,balance[0]);}
                public long extract(appeng.api.stacks.AEKey k,long n,Actionable a,appeng.api.networking.security.IActionSource s){long take=k.equals(key)?Math.min(n,balance[0]):0;if(a==Actionable.MODULATE)balance[0]-=take;return take;}
            }));
            host.getConfig().setStack(0,new GenericStack(key,1));host.timeLogic().setUnlimited(0,true);
            var external=host.getInterfaceLogic().getInventory();
            h.assertTrue(external.getAvailableStacks().get(key)==20000000,"Chemical ME listing exposes actual unlimited quantity");
            VectorTransfer.send(host.getStorage(),0,key,20000000,n->123);
            var saved=host.saveWithFullMetadata(h.getLevel().registryAccess());
            var copy=new TimeTechInterfaceBlockEntity(host.getBlockPos(),host.getBlockState());copy.setLevel(h.getLevel());
            try{
                copy.loadWithComponents(saved,h.getLevel().registryAccess());
                h.assertTrue(balance[0]==0 && copy.getStorage().getAmount(0)==19999877,"Actual large chemical rejection preserves overflow in complete native NBT");
                h.assertTrue(copy.getStorage().extract(0,key,20000000,Actionable.MODULATE)==19999877,"Offline reload extracts real overflow without loss or duplication");
            }finally{copy.setRemoved();}
            h.succeed();
        });
    }
}
