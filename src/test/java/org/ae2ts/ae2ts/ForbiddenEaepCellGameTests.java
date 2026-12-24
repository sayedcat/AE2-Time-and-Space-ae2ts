package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.stacks.*;
import appeng.api.storage.StorageCells;
import appeng.blockentity.storage.DriveBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.compat.faa.EssenceKey;
import static org.ae2ts.ae2ts.TimeAttachedProductionGameTests.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class ForbiddenEaepCellGameTests {
    private static ItemStack disk() { return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("extendedae_plus:infinity_biginteger_cell"))); }
    @GameTest(template="empty",timeoutTicks=180) public static void timeSpawnerIntoActualEaepDisk(GameTestHelper h) { produce(h,0); }
    @GameTest(template="empty",timeoutTicks=180) public static void catchupSpawnerIntoActualEaepDisk(GameTestHelper h) { produce(h,1); }
    @GameTest(template="empty",timeoutTicks=180) public static void surpassSpawnerIntoActualEaepDisk(GameTestHelper h) { produce(h,2); }
    private static void produce(GameTestHelper h,int tier) {
        var part=setup(h,tier,false);spawner(h,EntityType.BAT);rejectBoth(part);
        var drive=(DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
        var disk=disk();h.assertTrue(!disk.isEmpty(),"Real EAEP disk registered");drive.getInternalInventory().setItemDirect(1,disk);
        h.runAtTickTime(80,()->{
            fund(part,new long[]{30_000,300_000,1_000_000}[tier]);
            h.runAfterDelay(25,()->{
                var amounts=network(part).getAvailableStacks();
                for(var key:EssenceKey.VALUES)h.assertTrue(amounts.get(key)==new int[]{10,150,2000}[tier],"Actual EAEP drive contains generated "+key.name()+" got "+amounts.get(key));
                h.assertTrue(part.getReturnInventory().isEmpty(),"All paid products left return slots");
                var cell=StorageCells.getCellInventory(disk,null);
                for(var key:EssenceKey.VALUES)h.assertTrue(cell.extract(key,1,Actionable.SIMULATE,part.timeLogic().source())==1,"EAEP essence extractable");
                h.succeed();
            });
        });
    }
}
