package org.ae2ts.ae2ts.port;

import appeng.api.stacks.*;
import com.mojang.serialization.MapCodec;
import java.util.List;
import mekanism.api.chemical.Chemical;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Menu and buffer representation for standalone Mekanism. With AppMek use its real network key. */
final class PortChemicalKey extends AEKey {
    static final AEKeyType TYPE = new AEKeyType(ResourceLocation.parse("ae2ts:port_chemical"),
            PortChemicalKey.class, Component.translatable("gui.ae2ts.port.chemical")) {
        @Override public MapCodec<PortChemicalKey> codec() {
            return Chemical.HOLDER_CODEC.xmap(PortChemicalKey::new, key -> key.chemical).fieldOf("id");
        }
        @Override public AEKey readFromPacket(RegistryFriendlyByteBuf buf) {
            return new PortChemicalKey(Chemical.HOLDER_STREAM_CODEC.decode(buf));
        }
        @Override public String getUnitSymbol() { return "B"; }
        @Override public int getAmountPerUnit() { return 1000; }
        @Override public int getAmountPerOperation() { return 1000; }
    };
    static void register(IEventBus bus) {
        var types = DeferredRegister.create(AEKeyType.REGISTRY_KEY, "ae2ts");
        types.register("port_chemical", () -> TYPE);
        types.register(bus);
    }

    final Holder<Chemical> chemical;
    PortChemicalKey(Holder<Chemical> chemical) { this.chemical = chemical; }
    @Override public AEKeyType getType() { return TYPE; }
    @Override public AEKey dropSecondary() { return this; }
    @Override public Object getPrimaryKey() { return chemical; }
    @Override public ResourceLocation getId() { return chemical.unwrapKey().orElseThrow().location(); }
    @Override public boolean hasComponents() { return false; }
    @Override public int hashCode() { return chemical.hashCode(); }
    @Override public boolean equals(Object o) { return o instanceof PortChemicalKey k && k.chemical == chemical; }
    @Override public void writeToPacket(RegistryFriendlyByteBuf b) { Chemical.HOLDER_STREAM_CODEC.encode(b, chemical); }
    @Override public CompoundTag toTag(HolderLookup.Provider registries) {
        var tag = new CompoundTag();
        tag.putString("id", getId().toString());
        return tag;
    }
    @Override protected Component computeDisplayName() { return chemical.value().getTextComponent(); }
    @Override public void addDrops(long n, List<ItemStack> drops, Level level, BlockPos pos) {}
}
