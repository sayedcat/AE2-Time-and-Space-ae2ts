package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.stacks.AEItemKey;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.substance.TimeKey;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TimeCropCompatGameTests {
    @GameTest(template="empty",timeoutTicks=180)
    public static void actualArsMagebloomAndSourceberry(GameTestHelper h) {
        h.assertTrue(net.neoforged.fml.ModList.get().isLoaded("ars_nouveau"),"Real Ars Nouveau required");
        var pos=new BlockPos(3,2,3);
        h.setBlock(pos.below(),AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(pos,TimeTechInterfaceRegistration.TIME_BLOCK.get());
        h.setBlock(pos.above(),AEBlocks.DRIVE.block());
        var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(pos.above());
        drive.getInternalInventory().setItemDirect(0,Item.ModItem.TIME_STORAGE_CELL_256K.toStack());
        var targets=java.util.List.of(pos.east(),pos.west());
        var ids=java.util.List.of("magebloom_crop","sourceberry_bush");
        for(int i=0;i<2;i++) {
            var block=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ars_nouveau:"+ids.get(i)));
            h.assertTrue(block!=Blocks.AIR,"Real mod crop registered");
            h.setBlock(targets.get(i).below(),Blocks.FARMLAND);
            h.setBlock(targets.get(i),block);
        }
        var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(pos);
        h.runAtTickTime(80,()->{
            var inv=host.timeLogic().grid().getStorageService().getInventory();
            inv.insert(TimeKey.INSTANCE,600_000,Actionable.MODULATE,host.timeLogic().source());
            h.runAfterDelay(1+(int)Math.floorMod(-h.getLevel().getGameTime(),10),()->{
                host.returnItemsToNetwork();
                h.assertTrue(inv.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,host.timeLogic().source())==0,"Two real mod crops cost 600 B; balance="+inv.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,host.timeLogic().source()));
                for(var id:java.util.List.of("magebloom","magebloom_crop","sourceberry_bush")) {
                    var item=BuiltInRegistries.ITEM.get(ResourceLocation.parse("ars_nouveau:"+id));
                    long count=0;
                    for(int i=0;i<9;i++)if(AEItemKey.of(item).equals(host.getReturnInventory().getKey(i)))count+=host.getReturnInventory().getAmount(i);
                    h.assertTrue(count==1000,"Each real mod mature product is exactly 1000: "+id+"="+count);
                }
                for(var target:targets) {
                    var absolute=h.absolutePos(target);var state=h.getLevel().getBlockState(absolute);
                    h.assertTrue(TimeCropProduction.frozen(h.getLevel(),absolute),"Mod crop frozen for paid interval");
                    var age=(IntegerProperty)state.getBlock().getStateDefinition().getProperty("age");
                    int value=state.getValue(age);
                    h.getLevel().setBlock(absolute,state.setValue(age,value+1),2);
                    h.assertTrue(h.getLevel().getBlockState(absolute).getValue(age)==value,"Mod crop direct age growth blocked");
                }
                h.succeed();
            });
        });
    }
}
