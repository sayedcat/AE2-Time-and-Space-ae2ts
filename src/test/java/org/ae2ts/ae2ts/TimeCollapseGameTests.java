package org.ae2ts.ae2ts;

import org.ae2ts.ae2ts.block.FieldFoundationRegistration;
import org.ae2ts.ae2ts.dimension.TimeCollapseFoundation;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.dimension.TimeCollapseDimension;
import org.ae2ts.ae2ts.dimension.TimeCollapseState;

@GameTestHolder("ae2ts_time_collapse_tests")
@PrefixGameTestTemplate(false)
public final class TimeCollapseGameTests {
    private static net.minecraft.server.level.ServerLevel realm(GameTestHelper h) {
        var level = h.getLevel().getServer().getLevel(TimeCollapseDimension.KEY);
        h.assertTrue(level != null, "Dimension datapack must load on a real dedicated server");
        return level;
    }

    @GameTest(template = "empty")
    public static void blackVoidHasNoTerrainStructuresSpawnsOrSky(GameTestHelper h) {
        var level = realm(h);
        h.assertTrue(!level.dimensionType().hasSkyLight() && !level.dimensionType().natural()
                && level.dimensionType().effectsLocation().equals(TimeCollapseDimension.ID), "No skylight or normal sky");
        h.assertTrue(level.getMinBuildHeight() < -101 && level.getMaxBuildHeight() > 101, "Origin sphere fits inside build limits");
        var generator = (FlatLevelSource) level.getChunkSource().getGenerator();
        h.assertTrue(generator.settings().structureOverrides().orElseThrow().size() == 0, "No structure sets");
        h.assertTrue(generator.settings().getLayers().stream().allMatch(s -> s == null || s.isAir()), "Generator contains no solid layers");
        var biome = level.getBiome(BlockPos.ZERO).value();
        h.assertTrue(!biome.hasPrecipitation() && biome.getFogColor() == 0 && biome.getSkyColor() == 0, "Black sky/fog, no weather");
        for (var category : net.minecraft.world.entity.MobCategory.values()) {
            h.assertTrue(biome.getMobSettings().getMobs(category).isEmpty(), "No biome spawns in " + category);
        }
        for (var pos : new BlockPos[]{new BlockPos(48, 0, 48),new BlockPos(-48, -1, -48),new BlockPos(48, 100, -48)}) {
            h.assertTrue(level.isEmptyBlock(pos), "Void remains empty at " + pos);
        }
        var build = new BlockPos(30, 5, 30);
        level.setBlockAndUpdate(build, Blocks.COBBLESTONE.defaultBlockState());
        h.assertTrue(level.getBlockState(build).is(Blocks.COBBLESTONE), "Ordinary construction works");
        level.removeBlock(build, false);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void radiusUsesAllAxesAndStrictlyExceedsOneHundred(GameTestHelper h) {
        for (Vec3 v : new Vec3[]{Vec3.ZERO,new Vec3(100,0,0),new Vec3(0,-100,0),new Vec3(60,80,0)}) {
            h.assertTrue(!TimeCollapseDimension.isOutside(v), "Boundary is safe: " + v);
        }
        for (Vec3 v : new Vec3[]{new Vec3(100.001,0,0),new Vec3(0,0,-101),new Vec3(0,101,0),new Vec3(71,0,71)}) {
            h.assertTrue(TimeCollapseDimension.isOutside(v), "3D distance beyond boundary hurts: " + v);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void visitorAndFoundationStateSurviveSerialization(GameTestHelper h) {
        var original = new TimeCollapseState();
        var uuid = UUID.randomUUID();
        original.markVisited(uuid);
        original.markFoundation();
        var restored = TimeCollapseState.load(original.save(new CompoundTag(),h.getLevel().registryAccess()),h.getLevel().registryAccess());
        h.assertTrue(restored.hasVisited(uuid) && restored.hasFoundation()
                && restored.foundationVersion() == TimeCollapseFoundation.VERSION, "Arrival history survives reload");
        h.assertTrue(!restored.hasVisited(UUID.randomUUID()), "Each player's first arrival is independent");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void livingMobsAreBlockedButDroppedItemsStillWork(GameTestHelper h) {
        var level = realm(h);
        var mob = EntityType.ZOMBIE.create(level);
        mob.moveTo(40, 5, 40);
        h.assertTrue(!level.addFreshEntity(mob), "Mobs are rejected through real entity-add event");
        var item = new ItemEntity(level, 40, 5, 40, new ItemStack(Items.COBBLESTONE));
        h.assertTrue(level.addFreshEntity(item), "Dropped building materials remain usable");
        item.discard();
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void firstEntryCreatesEnclosedCoreAndRepeatEntryPreservesPlayerBuilds(GameTestHelper h) {
        var player = h.makeMockServerPlayerInLevel();
        var level = realm(h);
        try {
            player.teleportTo(level, 20, 20, 20, 0, 0);
            h.assertTrue(player.position().equals(Vec3.ZERO), "First real dimension transfer arrives at exactly 0,0,0");
            h.assertTrue(level.getBlockState(TimeCollapseDimension.FOUNDATION).is(FieldFoundationRegistration.FIELD_SHELL.get()), "Field shell beneath feet");
            int shells = 0;
            int cores = 0;
            for (BlockPos pos : BlockPos.betweenClosed(TimeCollapseFoundation.CORE.offset(-1,-1,-1),
                    TimeCollapseFoundation.CORE.offset(1,1,1))) {
                if (level.getBlockState(pos).is(FieldFoundationRegistration.FIELD_SHELL.get())) shells++;
                if (level.getBlockState(pos).is(FieldFoundationRegistration.BLACK_HOLE_NUCLEON.get())) cores++;
            }
            h.assertTrue(shells == 26 && cores == 1
                    && level.getBlockState(TimeCollapseFoundation.CORE).is(FieldFoundationRegistration.BLACK_HOLE_NUCLEON.get()),
                    "One central nucleon fully enclosed by 26 shell blocks");
            h.assertTrue(level.isEmptyBlock(BlockPos.ZERO) && level.isEmptyBlock(BlockPos.ZERO.above()), "Arrival space is empty");
            level.setBlockAndUpdate(TimeCollapseDimension.FOUNDATION, Blocks.STONE.defaultBlockState());
            player.teleportTo(h.getLevel(), 0, 100, 0, 0, 0);
            player.teleportTo(level, 7, 3, 7, 0, 0);
            h.assertTrue(player.position().equals(new Vec3(7,3,7)), "Later transfers preserve their destination");
            h.assertTrue(level.getBlockState(TimeCollapseDimension.FOUNDATION).is(Blocks.STONE), "No repeat foundation generation or player-block replacement");
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.hasChangedDimension(); // Simulate the client's normal respawn acknowledgement.
            player.setHealth(20);
            player.tickCount = 20;
            player.teleportTo(100,0,0);
            TimeCollapseDimension.tickPlayer(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(player));
            h.assertTrue(player.getHealth() == 20, "No boundary damage exactly at 100");
            player.teleportTo(101,0,0);
            TimeCollapseDimension.tickPlayer(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(player));
            h.assertTrue(player.getHealth() == 16, "Four points of real void damage beyond the radius, got " + player.getHealth());
            var chestplate=org.ae2ts.ae2ts.equipment.travel.TravelArmorRegistration.CHESTPLATE.toStack();
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST,chestplate);
            player.setHealth(20);player.invulnerableTime=0;
            for(var position:new Vec3[]{new Vec3(101,0,0),new Vec3(0,101,0),new Vec3(0,0,-101),new Vec3(71,0,71)}){
                player.teleportTo(position.x,position.y,position.z);
                TimeCollapseDimension.tickPlayer(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(player));
                h.assertTrue(player.getHealth()==20,"Bare chestplate protects all boundary directions without modules "+position);
            }
            player.hurt(player.damageSources().fellOutOfWorld(),4);
            h.assertTrue(player.getHealth()==16,"Direct void damage remains active despite boundary exemption");
            player.setHealth(20);player.invulnerableTime=0;
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST,ItemStack.EMPTY);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,chestplate);
            TimeCollapseDimension.tickPlayer(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(player));
            h.assertTrue(player.getHealth()==16,"Holding armor without wearing it restores original boundary damage");
            player.setHealth(20);player.invulnerableTime=0;
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST,new ItemStack(Items.DIAMOND_CHESTPLATE));
            TimeCollapseDimension.tickPlayer(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(player));
            h.assertTrue(player.getHealth()==16,"Other armor does not exempt boundary damage");
            level.setBlockAndUpdate(TimeCollapseDimension.FOUNDATION, FieldFoundationRegistration.FIELD_SHELL.get().defaultBlockState());
        } finally {
            h.getLevel().getServer().getPlayerList().remove(player);
        }
        h.succeed();
    }
}
