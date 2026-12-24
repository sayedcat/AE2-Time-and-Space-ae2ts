package org.ae2ts.ae2ts.compat.faa;

import appeng.api.stacks.AEKeyType;
import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public final class EssenceKeyType extends AEKeyType {
    public static final EssenceKeyType INSTANCE=new EssenceKeyType();
    private EssenceKeyType(){super(ResourceLocation.fromNamespaceAndPath("ae2ts","forbidden_essence"),EssenceKey.class,Component.translatable("substance.ae2ts.forbidden_essence"));}
    @Override public MapCodec<EssenceKey> codec(){return EssenceKey.CODEC;}
    @Override public EssenceKey readFromPacket(RegistryFriendlyByteBuf buffer){return EssenceKey.byName(buffer.readUtf());}
    @Override public int getAmountPerOperation(){return 1;}
    @Override public int getAmountPerByte(){return 8;}
}
