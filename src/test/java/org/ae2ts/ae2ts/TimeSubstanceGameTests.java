package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.StorageCells;
import appeng.core.definitions.AEItems;
import appeng.helpers.externalstorage.GenericStackInv;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.substance.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TimeSubstanceGameTests {
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void machineTransferPersistenceAndIsolation(GameTestHelper h) {
        var id = TimeKey.ID;
        h.assertTrue(!BuiltInRegistries.FLUID.containsKey(id) && !BuiltInRegistries.ITEM.containsKey(id)
                && !BuiltInRegistries.BLOCK.containsKey(id), "Time must not be a fluid, item or block");
        h.assertTrue(TimeKey.INSTANCE.getType() != AEKeyType.fluids() && TimeKey.INSTANCE.getAmountPerUnit() == 1000,
                "Time uses mB/B units but a distinct type");
        var source = new TimeStorage(4000, () -> { });
        var target = new TimeStorage(1500, () -> { });
        h.assertTrue(source.insert(3000, Actionable.MODULATE) == 3000, "Machine buffer accepts time");
        h.assertTrue(source.transferTo(target, 2000, Actionable.SIMULATE) == 1500
                && source.amount() == 3000 && target.amount() == 0, "Simulation preserves balances");
        h.assertTrue(source.transferTo(target, 2000, Actionable.MODULATE) == 1500
                && source.amount() == 1500 && target.amount() == 1500, "Machine transfer respects capacity");
        h.assertTrue(source.transferTo(source, Long.MAX_VALUE, Actionable.MODULATE) == 0,
                "Self transfer must not duplicate time");
        var restored = new TimeStorage(4000, () -> { });
        restored.load(source.save());
        h.assertTrue(restored.amount() == 1500, "Time buffer survives save/load");
        var tag = new CompoundTag();tag.putLong("Amount", -1);restored.load(tag);
        h.assertTrue(restored.amount() == 0, "Negative stored time is clamped");
        tag.putLong("Amount", Long.MAX_VALUE);restored.load(tag);
        h.assertTrue(restored.amount() == 4000 && restored.insert(Long.MAX_VALUE, Actionable.MODULATE) == 0,
                "Stored time cannot overflow capacity");
        h.assertTrue(source.insert(-1, Actionable.MODULATE) == 0 && source.extract(-1, Actionable.MODULATE) == 0,
                "Negative transactions cannot create time");
        h.succeed();
    }
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void serializationAndGenericStorageRejection(GameTestHelper h) {
        var key = TimeKey.INSTANCE;
        var registries = h.getLevel().registryAccess();
        h.assertTrue(AEKey.fromTagGeneric(registries, key.toTagGeneric(registries)) == key, "Time key survives NBT");
        var packet = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
        try {
            AEKey.writeKey(packet, key);
            h.assertTrue(AEKey.readKey(packet) == key, "Time key survives server/client synchronization");
        } finally { packet.release(); }
        var inv = new GenericStackInv(null, 36);
        h.assertTrue(inv.insert(key, 1000, Actionable.SIMULATE, IActionSource.empty()) == 0
                && inv.insert(key, 1000, Actionable.MODULATE, IActionSource.empty()) == 0,
                "Generic ingredient storage rejects time in simulation and execution");
        inv.setStack(0, new GenericStack(key, 1000));
        h.assertTrue(inv.getStack(0) == null, "Direct generic assignment must also reject time");
        for (var item : new net.minecraft.world.item.ItemStack[]{AEItems.FLUID_CELL_1K.stack(), AEItems.ITEM_CELL_1K.stack()}) {
            var cell = StorageCells.getCellInventory(item, null);
            h.assertTrue(cell != null && cell.insert(key, 1000, Actionable.MODULATE, IActionSource.empty()) == 0,
                    "Ordinary ME item/fluid cells cannot store time");
        }
        h.succeed();
    }
    @GameTest(template = "empty", timeoutTicks = 20)
    public static void optionalEaeIngredientBufferRejection(GameTestHelper h) {
        if (ModList.get().isLoaded("extendedae")) {
            var block = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("extendedae", "ingredient_buffer"));
            h.setBlock(new BlockPos(1, 1, 1), block);
            var be = h.getBlockEntity(new BlockPos(1, 1, 1));
            try {
                var inv = (GenericStackInv) be.getClass().getMethod("getGenericInv").invoke(be);
                h.assertTrue(inv.insert(TimeKey.INSTANCE, 1000, Actionable.SIMULATE, IActionSource.empty()) == 0
                        && inv.insert(TimeKey.INSTANCE, 1000, Actionable.MODULATE, IActionSource.empty()) == 0,
                        "The actual EAE ingredient buffer must reject time");
                inv.setStack(0, new GenericStack(TimeKey.INSTANCE, 1000));
                h.assertTrue(inv.getStack(0) == null, "EAE direct assignment must also reject time");
                h.assertTrue(inv.insert(AEItemKey.of(net.minecraft.world.item.Items.REDSTONE), 4,
                        Actionable.MODULATE, IActionSource.empty()) == 4, "Ordinary buffer ingredients remain usable");
            } catch (ReflectiveOperationException e) { throw new AssertionError("EAE buffer test failed", e); }
        }
        h.succeed();
    }
}
