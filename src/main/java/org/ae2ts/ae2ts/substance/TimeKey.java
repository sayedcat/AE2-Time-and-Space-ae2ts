package org.ae2ts.ae2ts.substance;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyType;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import java.util.List;

public final class TimeKey extends AEKey {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("ae2ts", "time");
    public static final TimeKey INSTANCE = new TimeKey();
    public static final MapCodec<TimeKey> MAP_CODEC = MapCodec.unit(INSTANCE);

    private TimeKey() { }
    @Override public AEKeyType getType() { return TimeKeyType.INSTANCE; }
    @Override public TimeKey dropSecondary() { return this; }
    @Override public CompoundTag toTag(HolderLookup.Provider registries) { return new CompoundTag(); }
    @Override public Object getPrimaryKey() { return ID; }
    @Override public ResourceLocation getId() { return ID; }
    @Override public void writeToPacket(RegistryFriendlyByteBuf buffer) { }
    @Override protected Component computeDisplayName() { return Component.translatable("substance.ae2ts.time"); }
    @Override public void addDrops(long amount, List<ItemStack> drops, Level level, BlockPos pos) { }
    @Override public boolean hasComponents() { return false; }
}
