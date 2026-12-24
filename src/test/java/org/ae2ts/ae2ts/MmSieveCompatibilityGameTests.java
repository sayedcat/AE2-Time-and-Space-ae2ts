package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.crafting.MachineReflection;
import org.ae2ts.ae2ts.meinterface.TimeTechInterfaceBlockEntity;
import org.ae2ts.ae2ts.meinterface.TimeTechInterfaceRegistration;
import org.ae2ts.ae2ts.vector.work.WorkTimeAcceleration;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

@GameTestHolder("ae2ts")
@PrefixGameTestTemplate(false)
public final class MmSieveCompatibilityGameTests {
    @GameTest(template = "empty", timeoutTicks = 180)
    public static void sieveNativeProgressFinalResetPowerLossAndCancellation(GameTestHelper h) {
        h.setBlock(1, 1, 1, AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2, 1, 1, TimeTechInterfaceRegistration.TIME_BLOCK.get());
        h.setBlock(5, 1, 1, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ae2mm:ae_sieve")));
        h.runAtTickTime(80, () -> {
            var collector = (TimeTechInterfaceBlockEntity) h.getBlockEntity(new BlockPos(2, 1, 1));
            var machine = h.getBlockEntity(new BlockPos(5, 1, 1));
            AddonWorkAuditGameTests.link(collector, machine);
            var inventory = (Container) machine;
            Object work = MachineReflection.get(machine, "work");
            try {
                // Fixture catalog isolates the native sieve processor from optional Ex Deorum recipes.
                var catalogType = Class.forName("com.appliedmoremachines.sieve.SieveRecipes$Catalog");
                Object catalog = catalogType.getDeclaredConstructors()[0]
                        .newInstance(Map.of(), Map.of(), Set.of(), List.of(), List.of());
                var dropType = Class.forName("com.appliedmoremachines.sieve.SieveRecipes$Drop");
                Object drop = dropType.getDeclaredConstructors()[0].newInstance(
                        ResourceLocation.parse("ae2ts:sieve_compat_test"), Ingredient.of(Items.GRAVEL),
                        new ItemStack(Items.DIAMOND), ConstantValue.exactly(1), false);
                Supplier<Object> context = () -> null; // Constant loot amount does not read context.
                Runnable tick = () -> WorkTimeAcceleration.tick(machine, () -> MachineReflection.call(work,
                        "tick", machine, 9, catalog, new ItemStack(Items.STICK), 64, 160, 0,
                        1000d, context, RandomSource.create(42)));
                for (int duration : new int[]{160, 20}) {
                    collector.getReturnInventory().clear();
                    inventory.clearContent();
                    inventory.setItem(0, new ItemStack(Items.GRAVEL));
                    MachineReflection.set(work, "input", new ItemStack(Items.GRAVEL));
                    MachineReflection.set(work, "mesh", new ItemStack(Items.STICK));
                    MachineReflection.set(work, "copies", 1);
                    MachineReflection.set(work, "base", 64);
                    MachineReflection.set(work, "duration", duration);
                    MachineReflection.set(work, "progress", 0);
                    MachineReflection.set(work, "drops", List.of(drop));
                    MachineReflection.set(work, "lastCatalog", catalog);
                    MachineReflection.set(work, "paidAtCompletion", 1000d);
                    tick.run();
                    h.assertTrue(AddonWorkAuditGameTests.time(collector) == 0,
                            "Unpowered native sieve does not collect time");
                    MachineReflection.call(MachineReflection.get(machine, "energy"),
                            "injectAEPower", 1000d, Actionable.MODULATE);
                    tick.run();
                    MachineReflection.call(MachineReflection.get(machine, "energy"),
                            "extractAEPower", 1000d, Actionable.MODULATE, appeng.api.config.PowerMultiplier.ONE);
                    long paused = AddonWorkAuditGameTests.time(collector);
                    tick.run();
                    h.assertTrue(AddonWorkAuditGameTests.time(collector) == paused,
                            "Power loss during active processing collects nothing");
                    MachineReflection.call(MachineReflection.get(machine, "energy"),
                            "injectAEPower", 1000d, Actionable.MODULATE);
                    for (int i = 1; i < duration - 1; i++) tick.run();
                    h.assertTrue(AddonWorkAuditGameTests.time(collector) == 80000L * (duration - 1) / duration,
                            "Native sieve progress is normalized to 160 base ticks");
                    tick.run();
                    h.assertTrue(AddonWorkAuditGameTests.time(collector) == 80000,
                            "Completion reset includes the final tick exactly once");
                    MachineReflection.call(machine, "flush", (Object) null);
                    h.assertTrue(inventory.getItem(0).isEmpty()
                                    && java.util.stream.IntStream.range(9, 25)
                                    .anyMatch(slot -> inventory.getItem(slot).is(Items.DIAMOND)),
                            "Native sieve consumes gravel, pays energy and creates its actual output");
                    h.assertTrue(((Number) MachineReflection.call(machine, "getAECurrentPower")).doubleValue() == 0,
                            "Completion pays the native energy fee");
                    tick.run();
                    h.assertTrue(AddonWorkAuditGameTests.time(collector) == 80000,
                            "Completed or unpowered work does not collect again");
                    MachineReflection.set(work, "copies", 1);
                    MachineReflection.set(work, "progress", duration / 2);
                    MachineReflection.call(work, "tick", machine, 9, catalog, ItemStack.EMPTY,
                            64, duration, 0, 1000d, context, RandomSource.create(42));
                    h.assertTrue(AddonWorkAuditGameTests.time(collector) == 80000
                                    && ((Number) MachineReflection.get(work, "progress")).intValue() == 0,
                            "Removing the mesh resets native work without collecting cancelled progress");
                }
                h.succeed();
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 180)
    public static void hammerNativeProgressOutputAndFinalReset(GameTestHelper h) {
        h.setBlock(1, 1, 1, AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2, 1, 1, TimeTechInterfaceRegistration.TIME_BLOCK.get());
        h.setBlock(5, 1, 1, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ae2mm:ae_hammer")));
        h.runAtTickTime(80, () -> {
            var collector = (TimeTechInterfaceBlockEntity) h.getBlockEntity(new BlockPos(2, 1, 1));
            var machine = h.getBlockEntity(new BlockPos(5, 1, 1));
            AddonWorkAuditGameTests.link(collector, machine);
            var inventory = (Container) machine;
            Object work = MachineReflection.get(machine, "hammer");
            try {
                var id = ResourceLocation.parse("ae2ts:hammer_compat_test");
                Object entry = Class.forName("com.appliedmoremachines.hammer.HammerRecipes$Entry")
                        .getDeclaredConstructors()[0].newInstance(id, Ingredient.of(Items.COBBLESTONE),
                                new ItemStack(Items.GRAVEL), ConstantValue.exactly(1), false);
                Object catalog = Class.forName("com.appliedmoremachines.hammer.HammerRecipes$Catalog")
                        .getDeclaredConstructors()[0].newInstance(Map.of(Items.COBBLESTONE, List.of(entry)),
                                List.of(), List.of(), List.of(entry));
                Supplier<Object> context = () -> null;
                Runnable tick = () -> WorkTimeAcceleration.tick(machine, () -> MachineReflection.call(work,
                        "tick", machine, 9, catalog, new ItemStack(Items.MACE), 20, 1000d, context));
                inventory.setItem(0, new ItemStack(Items.COBBLESTONE));
                tick.run();
                h.assertTrue(AddonWorkAuditGameTests.time(collector) == 0, "Unpowered hammer collects nothing");
                MachineReflection.call(MachineReflection.get(machine, "energy"),
                        "injectAEPower", 1000d, Actionable.MODULATE);
                for (int i = 0; i < 19; i++) tick.run();
                h.assertTrue(AddonWorkAuditGameTests.time(collector) == 76000,
                        "Native upgraded hammer progress is normalized to 160 ticks");
                tick.run();
                MachineReflection.call(machine, "flush", (Object) null);
                h.assertTrue(AddonWorkAuditGameTests.time(collector) == 80000 && inventory.getItem(0).isEmpty()
                                && java.util.stream.IntStream.range(9, 25)
                                .anyMatch(slot -> inventory.getItem(slot).is(Items.GRAVEL)),
                        "Hammer consumes its native input and produces gravel, including final reset once");
                tick.run();
                h.assertTrue(AddonWorkAuditGameTests.time(collector) == 80000,
                        "Completed hammer does not recollect time");
                h.succeed();
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        });
    }
}
