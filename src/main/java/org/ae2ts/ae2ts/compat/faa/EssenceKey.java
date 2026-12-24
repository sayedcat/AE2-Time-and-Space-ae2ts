package org.ae2ts.ae2ts.compat.faa;

import appeng.api.stacks.*;
import com.mojang.serialization.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import java.util.*;

public final class EssenceKey extends AEKey {
    public static final EssenceKey BLOOD=new EssenceKey("blood"), SOULS=new EssenceKey("souls"),
            EXPERIENCE=new EssenceKey("experience"), AUREAL=new EssenceKey("aureal");
    public static final List<EssenceKey> VALUES=List.of(BLOOD,SOULS,EXPERIENCE,AUREAL);
    public static final MapCodec<EssenceKey> CODEC=Codec.STRING.comapFlatMap(name->{
        var key=byName(name);return key==null?DataResult.error(()->"Unknown essence: "+name):DataResult.success(key);
    },EssenceKey::name).fieldOf("essence");
    private final String name;
    private final ResourceLocation id;
    private EssenceKey(String name){this.name=name;id=ResourceLocation.fromNamespaceAndPath("ae2ts",name);}
    public String name(){return name;}
    public static EssenceKey byName(String name){return VALUES.stream().filter(k->k.name.equals(name)).findFirst().orElse(null);}
    @Override public AEKeyType getType(){return EssenceKeyType.INSTANCE;}
    @Override public EssenceKey dropSecondary(){return this;}
    @Override public CompoundTag toTag(HolderLookup.Provider registries){var tag=new CompoundTag();tag.putString("essence",name);return tag;}
    @Override public Object getPrimaryKey(){return id;}
    @Override public ResourceLocation getId(){return id;}
    @Override public void writeToPacket(RegistryFriendlyByteBuf buffer){buffer.writeUtf(name);}
    @Override protected Component computeDisplayName(){return Component.translatable("substance.ae2ts."+name);}
    @Override public void addDrops(long amount,List<ItemStack> drops,Level level,BlockPos pos){}
    @Override public boolean hasComponents(){return false;}
}
