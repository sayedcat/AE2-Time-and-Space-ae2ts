package org.ae2ts.ae2ts;

import appeng.api.stacks.*;
import com.mojang.serialization.*;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Test-only protocol fixture for the resource field confirmed in DE 3.4.5 source; not the DE mod. */
@EventBusSubscriber(modid="ae2ts",bus=EventBusSubscriber.Bus.MOD)
public final class YggdrasilDataCodecFixture {
    private static final ResourceLocation ID=ResourceLocation.parse("data_energistics:data_flow");
    private static final Key KEY=new Key();
    private static final MapCodec<Key> CODEC=ResourceLocation.CODEC.fieldOf("resource").flatXmap(
            id->id.equals(ID)?DataResult.success(KEY):DataResult.error(()->"Unknown resource"),
            key->DataResult.success(ID));
    private static final AEKeyType TYPE=new AEKeyType(ResourceLocation.parse("data_energistics:digitalization"),Key.class,Component.literal("Data protocol fixture")){
        public MapCodec<Key> codec(){return YggdrasilDataCodecFixture.CODEC;}
        public AEKey readFromPacket(RegistryFriendlyByteBuf buffer){return KEY;}
    };
    @SubscribeEvent public static void register(RegisterEvent event){
        if(Boolean.getBoolean("ae2ts.yggDataFixture")&&event.getRegistryKey().equals(AEKeyType.REGISTRY_KEY))
            event.register(AEKeyType.REGISTRY_KEY,TYPE.getId(),()->TYPE);
    }
    private static final class Key extends AEKey {
        public AEKeyType getType(){return TYPE;}
        public AEKey dropSecondary(){return this;}
        public CompoundTag toTag(HolderLookup.Provider registries){var tag=new CompoundTag();tag.putString("resource",ID.toString());return tag;}
        public Object getPrimaryKey(){return ID;}
        public ResourceLocation getId(){return ID;}
        public void writeToPacket(RegistryFriendlyByteBuf buffer){}
        protected Component computeDisplayName(){return Component.literal("Data Flow protocol fixture");}
        public void addDrops(long amount,List<ItemStack> drops,Level level,BlockPos pos){}
        public boolean hasComponents(){return false;}
    }
}
