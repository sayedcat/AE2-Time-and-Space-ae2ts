package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.tags.BlockTags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.crystal.TimeCrystalGrowthRegistration;
import org.ae2ts.ae2ts.engraver.TimeEngraverRegistration;
import org.ae2ts.ae2ts.injector.TimeInjectorRegistration;
import org.ae2ts.ae2ts.motherrock.TimeCrystalMotherRockRegistration;
import org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MiningRulesGameTests {
    private static final BlockPos POS = new BlockPos(2, 2, 2);

    private static ItemStack enchanted(GameTestHelper h, Item tool,
                                        net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> enchantment,
                                        int level) {
        var stack = new ItemStack(tool);
        stack.enchant(h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchantment), level);
        return stack;
    }

    private static void exactDrop(GameTestHelper h, Block block, ItemStack tool, Item expected) {
        h.setBlock(POS.below(), Blocks.STONE);
        h.setBlock(POS, block);
        var drops = Block.getDrops(block.defaultBlockState(), h.getLevel(), h.absolutePos(POS),
                h.getLevel().getBlockEntity(h.absolutePos(POS)), null, tool);
        if (expected == null) {
            h.assertTrue(drops.isEmpty(), "No drops expected from " + block + " with " + tool + ": " + drops);
        } else {
            h.assertTrue(drops.size() == 1 && drops.getFirst().is(expected) && drops.getFirst().getCount() == 1,
                    "Exactly one " + expected + " expected from " + block + " with " + tool + ": " + drops);
        }
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void allRegisteredBlockStatesRequireIronPickaxe(GameTestHelper h) {
        int count = 0;
        for (var block : BuiltInRegistries.BLOCK) {
            if (!BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(Ae2ts.MOD_ID)) continue;
            count++;
            for (var state : block.getStateDefinition().getPossibleStates()) {
                h.assertTrue(state.requiresCorrectToolForDrops(), "Correct tool flag: " + state);
                h.assertTrue(state.is(BlockTags.MINEABLE_WITH_PICKAXE) && state.is(BlockTags.NEEDS_IRON_TOOL),
                        "Iron pickaxe mining tags: " + state);
                h.assertFalse(ItemStack.EMPTY.isCorrectToolForDrops(state), "Bare hands cannot harvest " + state);
                for (var tool : new Item[]{Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.GOLDEN_PICKAXE,
                        Items.IRON_AXE, Items.DIAMOND_SHOVEL}) {
                    h.assertFalse(new ItemStack(tool).isCorrectToolForDrops(state), "Wrong tool " + tool + " for " + state);
                }
                for (var tool : new Item[]{Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE}) {
                    h.assertTrue(new ItemStack(tool).isCorrectToolForDrops(state), "Valid tool " + tool + " for " + state);
                }
            }
        }
        h.assertTrue(count >= 15, "All registered mod blocks must be checked");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void motherRocksDegradeExactlyOneStageEvenWithEnchantments(GameTestHelper h) {
        var mothers = List.of(TimeCrystalMotherRockRegistration.ENTROPY_INCREASED_FLAWLESS.get(),
                TimeCrystalMotherRockRegistration.ENTROPY_REDUCED_FLAWED.get(),
                TimeCrystalMotherRockRegistration.ENTROPY_REDUCED_CRACKED.get(),
                TimeCrystalMotherRockRegistration.ENTROPY_REDUCED_DAMAGED.get());
        var targets = List.of(mothers.get(1).asItem(), mothers.get(2).asItem(), mothers.get(3).asItem(),
                AEBlocks.QUARTZ_BLOCK.asItem());
        var tools = List.of(new ItemStack(Items.IRON_PICKAXE),
                enchanted(h, Items.DIAMOND_PICKAXE, Enchantments.SILK_TOUCH, 1),
                enchanted(h, Items.NETHERITE_PICKAXE, Enchantments.FORTUNE, 3));
        for (int i = 0; i < mothers.size(); i++) {
            for (var tool : tools) exactDrop(h, mothers.get(i), tool, targets.get(i));
        }
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void immatureCrystalsDropDustAndClustersIgnoreFortune(GameTestHelper h) {
        var silk = enchanted(h, Items.IRON_PICKAXE, Enchantments.SILK_TOUCH, 1);
        var immature = List.of(TimeCrystalGrowthRegistration.SPORE.get(),
                TimeCrystalGrowthRegistration.SPROUT.get(), TimeCrystalGrowthRegistration.PLANT.get());
        for (var bud : immature) {
            exactDrop(h, bud, new ItemStack(Items.IRON_PICKAXE), org.ae2ts.ae2ts.crystal.SpatialCrystalRegistration.TIME_DUST.get());
            exactDrop(h, bud, silk, bud.asItem());
            for (int fortune = 1; fortune <= 5; fortune++) {
                exactDrop(h, bud, enchanted(h, Items.NETHERITE_PICKAXE, Enchantments.FORTUNE, fortune), org.ae2ts.ae2ts.crystal.SpatialCrystalRegistration.TIME_DUST.get());
            }
        }
        var cluster = TimeCrystalGrowthRegistration.CLUSTER.get();
        exactDrop(h, cluster, silk, cluster.asItem());
        exactDrop(h, cluster, new ItemStack(Items.IRON_PICKAXE), ModItem.Time_Crystal.get());
        for (int fortune = 1; fortune <= 5; fortune++) {
            for (int repeat = 0; repeat < 12; repeat++) {
                exactDrop(h, cluster, enchanted(h, Items.NETHERITE_PICKAXE, Enchantments.FORTUNE, fortune),
                        ModItem.Time_Crystal.get());
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void machinesProvidersAndCrystalBlocksStillDropThemselves(GameTestHelper h) {
        for (var block : List.of(TimeInjectorRegistration.BLOCK.get(), TimeEngraverRegistration.BLOCK.get(),
                ConjugatePatternProviderRegistration.BLOCK.get(), ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get(),
                Ae2ts.TIME_CRYSTAL_BLOCK.get(), Ae2ts.TIME_INJECTED_CRYSTAL_BLOCK.get())) {
            exactDrop(h, block, new ItemStack(Items.IRON_PICKAXE), block.asItem());
            exactDrop(h, block, enchanted(h, Items.DIAMOND_PICKAXE, Enchantments.SILK_TOUCH, 1), block.asItem());
        }
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void actualPlayerBreakRespectsToolAndCrystalRules(GameTestHelper h) {
        var player = GameTestPlayers.create(h);
        try {
            player.setGameMode(GameType.SURVIVAL);
            var absolute = h.absolutePos(POS);
            var area = new AABB(absolute).inflate(2);
            var blocks = List.of(TimeCrystalMotherRockRegistration.ENTROPY_INCREASED_FLAWLESS.get(),
                    TimeCrystalGrowthRegistration.CLUSTER.get(), TimeCrystalGrowthRegistration.SPORE.get(),
                    TimeCrystalGrowthRegistration.SPROUT.get(), TimeCrystalGrowthRegistration.PLANT.get(),
                    TimeInjectorRegistration.BLOCK.get(), ConjugatePatternProviderRegistration.BLOCK.get(),
                    ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get());
            for (var block : blocks) {
                for (var tool : List.of(new ItemStack(Items.STONE_PICKAXE),
                        enchanted(h, Items.STONE_PICKAXE, Enchantments.SILK_TOUCH, 1),
                        new ItemStack(Items.GOLDEN_PICKAXE), ItemStack.EMPTY)) {
                    h.setBlock(POS.below(), Blocks.STONE);
                    h.setBlock(POS, block);
                    player.setItemInHand(InteractionHand.MAIN_HAND, tool.copy());
                    h.assertTrue(player.gameMode.destroyBlock(absolute), "Player can break " + block);
                    var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, area);
                    h.assertTrue(drops.isEmpty(), "Wrong tool must produce no drops from " + block + ": " + drops);
                }
            }
            for (int mode = 0; mode < 3; mode++) {
                h.setBlock(POS, TimeCrystalGrowthRegistration.CLUSTER.get());
                var tool = mode == 0 ? new ItemStack(Items.IRON_PICKAXE)
                        : enchanted(h, Items.IRON_PICKAXE, mode == 1 ? Enchantments.FORTUNE : Enchantments.SILK_TOUCH,
                                mode == 1 ? 3 : 1);
                player.setItemInHand(InteractionHand.MAIN_HAND, tool);
                h.assertTrue(player.gameMode.destroyBlock(absolute), "Real player harvests the cluster");
                var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, area);
                var expected = mode == 2 ? TimeCrystalGrowthRegistration.CLUSTER_ITEM.get() : ModItem.Time_Crystal.get();
                h.assertTrue(drops.size() == 1 && drops.getFirst().getItem().is(expected)
                                && drops.getFirst().getItem().getCount() == 1,
                        "Actual cluster drop matches normal/Fortune/Silk rule: " + mode);
                drops.forEach(ItemEntity::discard);
            }
        } finally {
            h.getLevel().getServer().getPlayerList().remove(player);
        }
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void breakingMachinesKeepsTheirStoredContents(GameTestHelper h) {
        h.setBlock(POS, TimeInjectorRegistration.BLOCK.get());
        var injector = (org.ae2ts.ae2ts.injector.TimeInjectorBlockEntity) h.getBlockEntity(POS);
        injector.inventory().setStackInSlot(0, new ItemStack(AEItems.CERTUS_QUARTZ_CRYSTAL.asItem(), 17));
        injector.inventory().setStackInSlot(2, new ItemStack(AEItems.SPEED_CARD.asItem()));
        h.destroyBlock(POS);
        h.assertItemEntityCountIs(AEItems.CERTUS_QUARTZ_CRYSTAL.asItem(), POS, 2, 17);
        h.assertItemEntityCountIs(AEItems.SPEED_CARD.asItem(), POS, 2, 1);
        h.succeed();
    }

    private MiningRulesGameTests() {}
}
