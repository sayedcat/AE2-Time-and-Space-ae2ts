package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.stacks.AEItemKey;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.TimePartAttachedProduction;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class SpawnerLootGameTests {
    @GameTest(template="empty")
    public static void vanillaLootBranchesAreEnumerated(GameTestHelper h){
        if(Boolean.getBoolean("ae2ts.wearableShellTest"))h.assertTrue(new net.minecraft.world.item.ItemStack(Items.SHULKER_SHELL).is(net.minecraft.tags.ItemTags.HEAD_ARMOR),"Fixture actually makes shulker shells head armor");
        h.assertTrue(!TimePartAttachedProduction.equipment(new net.minecraft.world.item.ItemStack(Items.SHULKER_SHELL)),"Wearable crafting shells remain valid loot");
        h.assertTrue(TimePartAttachedProduction.equipment(new net.minecraft.world.item.ItemStack(Items.DIAMOND_HELMET)),"Actual armor remains excluded");
        var pos=h.absolutePos(new BlockPos(1,1,1));h.setBlock(1,1,1,Blocks.SPAWNER);
        var spawner=(SpawnerBlockEntity)h.getLevel().getBlockEntity(pos);
        for(var type:List.of(EntityType.SHULKER,EntityType.WITCH,EntityType.SKELETON)){
            spawner.setEntityId(type,h.getLevel().getRandom());
            var products=TimePartAttachedProduction.spawnerProducts(h.getLevel(),pos,spawner);
            var expected=type==EntityType.SHULKER?List.of(Items.SHULKER_SHELL):type==EntityType.WITCH
                    ?List.of(Items.REDSTONE,Items.GLOWSTONE_DUST,Items.SUGAR,Items.GUNPOWDER,Items.SPIDER_EYE,Items.GLASS_BOTTLE,Items.STICK)
                    :List.of(Items.BONE,Items.ARROW);
            for(var item:expected)h.assertTrue(products.contains(AEItemKey.of(item)),"Missing "+item+" from "+type+": "+products);
        }
        h.succeed();
    }
}
