package org.ae2ts.ae2ts.compat.faa;

import appeng.api.stacks.*;
import com.mojang.serialization.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** A completed in-place upgrade, never a second physical forge block. */
public final class ForgeUpgradeKey extends AEKey {
    public static final ForgeUpgradeKey[] VALUES={new ForgeUpgradeKey(2),new ForgeUpgradeKey(3),new ForgeUpgradeKey(4),new ForgeUpgradeKey(5)};
    public static ForgeUpgradeKey of(int tier){return tier>=2&&tier<=5?VALUES[tier-2]:null;}
    public static final MapCodec<ForgeUpgradeKey> CODEC=Codec.intRange(2,5).xmap(ForgeUpgradeKey::of,ForgeUpgradeKey::tier).fieldOf("tier");
    public static final AEKeyType TYPE=new AEKeyType(ResourceLocation.parse("ae2ts:forge_upgrade"),ForgeUpgradeKey.class,Component.translatable("gui.ae2ts.forge_upgrade")){
        @Override public MapCodec<ForgeUpgradeKey> codec(){return ForgeUpgradeKey.CODEC;}
        @Override public AEKey readFromPacket(RegistryFriendlyByteBuf b){return of(b.readVarInt());}
        @Override public int getAmountPerOperation(){return 1;}
    };
    private final int tier;
    private final ResourceLocation id;
    private ForgeUpgradeKey(int tier){this.tier=tier;this.id=ResourceLocation.parse("ae2ts:forge_upgrade_"+tier);}
    public int tier(){return tier;}
    public net.minecraft.world.item.ItemStack icon(){return net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("forbidden_arcanus:hephaestus_forge_tier_"+tier)).getDefaultInstance();}
    @Override public AEKeyType getType(){return TYPE;}
    @Override public ForgeUpgradeKey dropSecondary(){return this;}
    @Override public CompoundTag toTag(HolderLookup.Provider r){var n=new CompoundTag();n.putInt("tier",tier);return n;}
    @Override public Object getPrimaryKey(){return id;}
    @Override public ResourceLocation getId(){return id;}
    @Override public void writeToPacket(RegistryFriendlyByteBuf b){b.writeVarInt(tier);}
    @Override protected Component computeDisplayName(){return Component.translatable("block.ae2ts.time_forge_tier_"+tier);}
    @Override public void addDrops(long n,java.util.List<net.minecraft.world.item.ItemStack> drops,net.minecraft.world.level.Level l,net.minecraft.core.BlockPos p){}
    @Override public boolean hasComponents(){return false;}
}
