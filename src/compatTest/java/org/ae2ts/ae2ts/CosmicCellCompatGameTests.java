package org.ae2ts.ae2ts;

import java.math.BigInteger;
import java.util.*;
import appeng.api.config.Actionable;
import appeng.api.stacks.*;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import net.minecraft.nbt.*;
import org.ae2ts.ae2ts.storage.cosmic.*;
import me.ramidzkh.mekae2.ae2.MekanismKey;
import mekanism.common.registries.MekanismChemicals;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CosmicCellCompatGameTests {
    private static void cycle(GameTestHelper h,AEKey key){
        var s=CosmicCellGameTests.disk();var c=CosmicCellGameTests.cell(s);
        long quantity=Long.MAX_VALUE;
        h.assertTrue(c.insert(key,quantity,Actionable.SIMULATE,CosmicCellGameTests.SOURCE)==quantity,"Simulate "+key);
        for(int i=0;i<3;i++)h.assertTrue(c.insert(key,quantity,Actionable.MODULATE,CosmicCellGameTests.SOURCE)==quantity,"Store "+key);
        var id=CosmicCellInventory.metadata(s).getUUID("Id");var ds=h.getLevel().getServer().overworld().getDataStorage();
        var name="ae2ts_cosmic_"+id.toString().replace("-","");
        var saved=ds.get(CosmicLedger.FACTORY,name).save(new CompoundTag(),h.getLevel().registryAccess());
        ds.set(name,CosmicLedger.FACTORY.deserializer().apply(saved,h.getLevel().registryAccess()));
        h.assertTrue(c.exactAmount(key).equals(BigInteger.valueOf(quantity).multiply(BigInteger.valueOf(3))),"Reload balance "+key);
        for(int i=0;i<3;i++)h.assertTrue(c.extract(key,quantity,Actionable.MODULATE,CosmicCellGameTests.SOURCE)==quantity,"Retrieve "+key);
        h.assertTrue(c.extract(key,1,Actionable.MODULATE,CosmicCellGameTests.SOURCE)==0,"Exhaust actual balance "+key);h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=100) public static void cosmicRadioactiveWaste(GameTestHelper h){cycle(h,MekanismKey.of(new mekanism.api.chemical.ChemicalStack(MekanismChemicals.NUCLEAR_WASTE.get(),1)));}
    @GameTest(template="empty",timeoutTicks=100) public static void cosmicRadioactiveSpentWaste(GameTestHelper h){cycle(h,MekanismKey.of(new mekanism.api.chemical.ChemicalStack(MekanismChemicals.SPENT_NUCLEAR_WASTE.get(),1)));}
    @GameTest(template="empty",timeoutTicks=100) public static void cosmicRadioactivePlutonium(GameTestHelper h){cycle(h,MekanismKey.of(new mekanism.api.chemical.ChemicalStack(MekanismChemicals.PLUTONIUM.get(),1)));}
    @GameTest(template="empty",timeoutTicks=100) public static void cosmicRadioactivePolonium(GameTestHelper h){cycle(h,MekanismKey.of(new mekanism.api.chemical.ChemicalStack(MekanismChemicals.POLONIUM.get(),1)));}
    @GameTest(template="empty",timeoutTicks=100) public static void cosmicNormalChemical(GameTestHelper h){cycle(h,MekanismKey.of(new mekanism.api.chemical.ChemicalStack(MekanismChemicals.HYDROGEN.get(),1)));}
    @GameTest(template="empty",timeoutTicks=100) public static void cosmicForgeEnergy(GameTestHelper h){cycle(h,com.glodblock.github.appflux.common.me.key.FluxKey.of(com.glodblock.github.appflux.common.me.key.type.EnergyType.FE));}
    @GameTest(template="empty",timeoutTicks=100) public static void cosmicPneumaticAir(GameTestHelper h){cycle(h,com.wintercogs.appliedpneumatics.common.me.keys.AirKey.INSTANCE);}
    @GameTest(template="empty",timeoutTicks=100) public static void cosmicArsSource(GameTestHelper h){cycle(h,gripe._90.arseng.me.key.SourceKey.KEY);}
    @GameTest(template="empty",timeoutTicks=100) public static void cosmicIndustrialSouls(GameTestHelper h){cycle(h,com.buuz135.soulplied_energistics.applied.SoulKey.INSTANCE);}
    @GameTest(template="empty",timeoutTicks=100) public static void cosmicHighLightning(GameTestHelper h){cycle(h,com.moakiee.ae2lt.me.key.LightningKey.HIGH_VOLTAGE);}
    @GameTest(template="empty",timeoutTicks=100) public static void cosmicExtremeLightning(GameTestHelper h){cycle(h,com.moakiee.ae2lt.me.key.LightningKey.EXTREME_HIGH_VOLTAGE);}
    @GameTest(template="empty",timeoutTicks=100) public static void cosmicRealBigApiHugeQuantity(GameTestHelper h){
        var s=CosmicCellGameTests.disk();var c=CosmicCellGameTests.cell(s);
        var wrapped=new appeng.me.storage.DriveWatcher(c,()->{});
        var big=(com.moakiee.thunderbolt.api.storage.BigMEStorage)(Object)wrapped;
        // Thunderbolt 2.0.3 itself caps individual API amounts at 16384 bits.
        var amount=BigInteger.TEN.pow(4000).add(BigInteger.valueOf(456));var key=AEItemKey.of(net.minecraft.world.item.Items.DIAMOND);
        h.assertTrue(big.insertBig(key,amount,Actionable.SIMULATE,CosmicCellGameTests.SOURCE).equals(amount)&&c.exactTotal().signum()==0,"Huge simulate no allocation of capacity");
        h.assertTrue(big.insertBig(key,amount,Actionable.MODULATE,CosmicCellGameTests.SOURCE).equals(amount),"Real optional Big API stores 4001-digit number in one operation");
        h.assertTrue(big.snapshotBig(CosmicCellGameTests.SOURCE).get(key).equals(amount),"Exact snapshot from real drive wrapper");
        h.assertTrue(big.extractBig(key,amount,Actionable.MODULATE,CosmicCellGameTests.SOURCE).equals(amount)&&c.exactTotal().signum()==0,"Huge precise extraction no loop");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=100) public static void cosmicRadioactiveTankActualRoundtrip(GameTestHelper h){
        var pos=new net.minecraft.core.BlockPos(3,1,3);
        h.setBlock(pos,mekanism.common.registries.MekanismBlocks.RADIOACTIVE_WASTE_BARREL.get());
        var tank=(mekanism.common.tile.TileEntityRadioactiveWasteBarrel)h.getBlockEntity(pos);
        h.runAfterDelay(10,()->{
            for(var chemical:List.of(MekanismChemicals.NUCLEAR_WASTE.get(),MekanismChemicals.SPENT_NUCLEAR_WASTE.get(),MekanismChemicals.PLUTONIUM.get(),MekanismChemicals.POLONIUM.get())){
                var key=MekanismKey.of(new mekanism.api.chemical.ChemicalStack(chemical,1));tank.getChemicalTank().setStack(key.withAmount(10000));
                var strategy=new me.ramidzkh.mekae2.ae2.stack.MekanismExternalStorageStrategy(h.getLevel(),tank.getBlockPos(),net.minecraft.core.Direction.UP);
                var external=strategy.createWrapper(false,()->{});h.assertTrue(external!=null,"Real MEK external adapter");
                var disk=CosmicCellGameTests.cell(CosmicCellGameTests.disk());
                long offered=external.extract(key,10000,Actionable.SIMULATE,CosmicCellGameTests.SOURCE);
                h.assertTrue(offered==10000,"Native radioactive tank extraction allowed");
                long removed=external.extract(key,offered,Actionable.MODULATE,CosmicCellGameTests.SOURCE);
                h.assertTrue(disk.insert(key,removed,Actionable.MODULATE,CosmicCellGameTests.SOURCE)==removed&&tank.getChemicalTank().isEmpty(),"Tank to disk conserved");
                long accepted=external.insert(key,disk.extract(key,10000,Actionable.MODULATE,CosmicCellGameTests.SOURCE),Actionable.MODULATE,CosmicCellGameTests.SOURCE);
                h.assertTrue(accepted==10000&&tank.getChemicalTank().getStored()==10000&&disk.exactTotal().signum()==0,"Disk to native radioactive tank conserved");
            }h.succeed();
        });
    }
}
