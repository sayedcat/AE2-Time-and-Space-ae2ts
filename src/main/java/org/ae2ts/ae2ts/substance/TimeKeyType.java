package org.ae2ts.ae2ts.substance;

import appeng.api.stacks.AEKeyType;
import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;

public final class TimeKeyType extends AEKeyType {
    public static final TimeKeyType INSTANCE = new TimeKeyType();
    private TimeKeyType() { super(TimeKey.ID, TimeKey.class, Component.translatable("substance.ae2ts.time")); }
    @Override public MapCodec<TimeKey> codec() { return TimeKey.MAP_CODEC; }
    @Override public TimeKey readFromPacket(RegistryFriendlyByteBuf buffer) { return TimeKey.INSTANCE; }
    @Override public String getUnitSymbol() { return "B"; }
    @Override public int getAmountPerUnit() { return 1000; }
    @Override public int getAmountPerOperation() { return 1000; }
    @Override public int getAmountPerByte() { return 8000; }
}
