package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import appeng.crafting.CraftingPlan;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.crafting.amount.*;



public final class UselessEulerFixture {
    private static final AEItemKey IRON=AEItemKey.of(Items.IRON_INGOT), GOLD=AEItemKey.of(Items.GOLD_INGOT);
    private static int fixture;
    static AccessPortBlockEntity build(GameTestHelper h) {
        var level=h.getLevel();var origin=h.absolutePos(new BlockPos(2+512*(++fixture),70,2));
        for(int x=(origin.getX()-32)>>4;x<=(origin.getX()+32)>>4;x++)
            for(int z=(origin.getZ()-32)>>4;z<=(origin.getZ()+32)>>4;z++)
                level.getChunkSource().updateChunkForced(new net.minecraft.world.level.ChunkPos(x,z),true);
        level.setBlock(origin,Blocks.AIR.defaultBlockState(),2);
        level.setBlock(origin,AccessPortRegistration.TIME_CUBE.block().get().defaultBlockState(),2);
        for(var c:RecursiveTimeEntropyBlueprint.cells())level.setBlock(origin.offset(c.offset()),c.block().defaultBlockState(),2);
        var center=TimeCoreAssembly.center(origin);
        for(int x=-3;x<=3;x++)for(int y=-3;y<=3;y++)for(int z=-3;z<=3;z++){
            var block=TimeCubeAssembly.enclosureBlock(x,y,z);
            if(block==null)block=x==0&&y==0&&z==0?TimeCoreRegistration.EULER.block().get()
                    :Math.abs(x)+Math.abs(y)+Math.abs(z)==1?TimeUnitRegistration.ENTROPY_REDUCTION.block().get():TimeUnitRegistration.MEMORY.block().get();
            level.setBlock(center.offset(x,y,z),block.defaultBlockState(),2);
        }
        level.setBlock(origin.east(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        var port=(AccessPortBlockEntity)level.getBlockEntity(origin);port.refreshCubeAnimation();return port;
    }
}
