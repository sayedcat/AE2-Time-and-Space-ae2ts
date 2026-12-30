package org.ae2ts.ae2ts;

import Item.ModItem;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.equipment.parity.*;
import org.ae2ts.ae2ts.vector.work.WorkTimeAcceleration;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public class JdtAccelerationCoverageGameTests {
    @GameTest(template="empty",timeoutTicks=100)
    public static void areaMachineAndTargetCropAgainstJdt(GameTestHelper h) throws Exception {
        var level=h.getLevel();var control=ParityWatchAreas.get(level);
        var player=GameTestPlayers.create(h);var watch=ModItem.PARITY_POCKET_WATCH.toStack();
        var furnacePos=h.absolutePos(new BlockPos(3,3,3));
        var cropPos=h.absolutePos(new BlockPos(6,3,3));
        try {
            // Use the actual controls to make a 256x machine area.
            control.control(watch,5,1);control.select(player,watch,furnacePos);control.select(player,watch,furnacePos);
            var saved=control.areas().stream().filter(a->a.watch().equals(ParityWatchAreas.identity(watch))).findFirst().orElseThrow();
            for(int i=0;i<6;i++)control.control(watch,6,saved.id());
            h.assertTrue(control.targetRate(level,furnacePos)==256,"Area applies 256x to machine");
            h.assertTrue(control.targetRate(level,furnacePos.east())==1,"Outside area unchanged");
            level.setBlock(furnacePos,Blocks.FURNACE.defaultBlockState(),3);
            var furnace=(FurnaceBlockEntity)level.getBlockEntity(furnacePos);
            furnace.setItem(0,new ItemStack(Items.IRON_ORE,64));furnace.setItem(1,new ItemStack(Items.COAL,64));
            WorkTimeAcceleration.tick(furnace,()->FurnaceBlockEntity.serverTick(level,furnacePos,level.getBlockState(furnacePos),furnace));
            h.assertTrue(furnace.getItem(2).getCount()==1,"Actual furnace completes recipe in one 256x area update");
            level.setBlock(furnacePos,Blocks.FURNACE.defaultBlockState(),3);furnace.clearContent();
            furnace.setItem(0,new ItemStack(Items.IRON_ORE,64));furnace.setItem(1,new ItemStack(Items.COAL,64));
            var jdt=Class.forName("com.direwolf20.justdirethings.util.MiscTools").getMethod("doExtraTicks",net.minecraft.server.level.ServerLevel.class,BlockPos.class,double.class);
            jdt.invoke(null,level,furnacePos,256d);
            h.assertTrue(furnace.getItem(2).getCount()>=1,"Real JDT helper also completes furnace recipe");
            control.control(watch,7,saved.id());
            control.control(watch,5,0);for(int i=0;i<5;i++)control.select(player,watch,cropPos);
            h.assertTrue(control.targetRate(level,cropPos)==1024&&control.randomRate(level,cropPos)==1,"Target does not contaminate regional random index");
            level.setBlock(cropPos.below(),Blocks.FARMLAND.defaultBlockState(),3);
            level.setBlock(cropPos.above(),Blocks.GLOWSTONE.defaultBlockState(),3);
            level.setBlock(cropPos,Blocks.WHEAT.defaultBlockState(),3);
            for(int i=0;i<200;i++)ParityWatchRandomTicks.tick(level,level.getChunkAt(cropPos),3);
            h.assertTrue(level.getBlockState(cropPos).getValue(CropBlock.AGE)>0,"Targeted crop receives extra random growth");
            h.succeed();
        } finally {
            for(var a:control.areas())if(a.watch().equals(ParityWatchAreas.identity(watch)))control.control(watch,7,a.id());
        }
    }
}
