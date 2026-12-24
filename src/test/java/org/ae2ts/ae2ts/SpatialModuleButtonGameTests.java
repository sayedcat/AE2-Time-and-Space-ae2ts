package org.ae2ts.ae2ts;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.spatial.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SpatialModuleButtonGameTests {
    @GameTest(template="empty",timeoutTicks=120)
    public static void actualMenuBuildsFramesAndChargesOnlyInventory(GameTestHelper h){
        var level=h.getLevel();var origin=h.absolutePos(new BlockPos(8,80,8));
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)level.getChunk((origin.getX()>>4)+x,(origin.getZ()>>4)+z);
        level.setBlock(origin,AccessPortRegistration.SPATIAL_GEOMETRY.block().get().defaultBlockState(),3);
        var port=(AccessPortBlockEntity)level.getBlockEntity(origin);var player=GameTestPlayers.create(h);
        player.setGameMode(GameType.SURVIVAL);player.setPos(origin.getCenter());player.getInventory().clearContent();
        try{
            var menu=new SpatialPortMenu(7,player.getInventory(),port);player.containerMenu=menu;
            player.getInventory().setItem(0,new ItemStack(AeUnitRegistration.SPACETIME_PATTERN.block().get(),64));
            player.getInventory().setItem(1,new ItemStack(AeUnitRegistration.SPACETIME_PATTERN.block().get(),4));
            player.getInventory().setItem(2,new ItemStack(AeUnitRegistration.ZHONGTIAN_ASSEMBLY.block().get(),8));
            player.getInventory().setItem(3,new ItemStack(ConstraintCubeRegistration.TIME.get(),35));
            h.assertTrue(!menu.clickMenuButton(player,SpatialPortMenu.BUILD_MODULES),"Missing one material refuses whole build");
            h.assertTrue(player.getInventory().getItem(0).getCount()==64&&SpatialStructure.patternOffsets().stream().allMatch(p->level.getBlockState(origin.offset(p)).isAir()),"Insufficient materials leave inventory and frames unchanged");
            player.getInventory().getItem(3).grow(1);
            var obstruction=origin.offset(SpatialStructure.patternOffsets().getFirst());level.setBlock(obstruction,Blocks.DIRT.defaultBlockState(),3);
            h.assertTrue(!menu.clickMenuButton(player,SpatialPortMenu.BUILD_MODULES)&&player.getInventory().getItem(3).getCount()==36,"Obstruction refuses without charge");
            level.setBlock(obstruction,Blocks.AIR.defaultBlockState(),3);
            h.assertTrue(menu.clickMenuButton(player,SpatialPortMenu.BUILD_MODULES),"Real menu action builds both frames without outer shell");
            h.assertTrue(player.getInventory().isEmpty()&&SpatialStructure.inspect(level,origin).assemblers()==8,"Exactly 68 pattern, 8 assembly and 36 time cubes consumed");
            var module=(SpatialModuleBlockEntity)level.getBlockEntity(obstruction);module.patterns.setItemDirect(511,new ItemStack(Items.DIAMOND));
            h.assertTrue(menu.clickMenuButton(player,SpatialPortMenu.BUILD_MODULES)&&module.patterns.getStackInSlot(511).is(Items.DIAMOND),"Repeated click is free and preserves actual module inventory");
            var gap=origin.offset(SpatialStructure.optionalCells().getFirst().offset());var state=level.getBlockState(gap);level.setBlock(gap,Blocks.AIR.defaultBlockState(),3);
            player.getInventory().setItem(0,new ItemStack(state.getBlock(),2));
            h.assertTrue(menu.clickMenuButton(player,SpatialPortMenu.BUILD_MODULES)&&player.getInventory().getItem(0).getCount()==1,"Repair consumes only one missing block");
            player.setPos(origin.getCenter().add(20,0,0));
            h.assertTrue(!menu.clickMenuButton(player,SpatialPortMenu.BUILD_MODULES),"Stale remote menu refuses action");
            h.succeed();
        }finally{player.discard();}
    }
}
