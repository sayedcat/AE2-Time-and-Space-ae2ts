package org.ae2ts.ae2ts.integration.jade;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.ae2ts.ae2ts.yggdrasil.*;
import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;

/** Optional heartcore status, obtained from the same persisted lifecycle as repairs. */
@WailaPlugin
public final class YggdrasilJadePlugin implements IWailaPlugin {
    @Override public void register(IWailaCommonRegistration registration){
        registration.registerBlockDataProvider(Provider.INSTANCE,YggdrasilHeartcoreBlockEntity.class);
    }
    @Override public void registerClient(IWailaClientRegistration registration){
        registration.registerBlockComponent(Provider.INSTANCE,YggdrasilHeartcoreBlock.class);
    }
    public static Component status(boolean growing,boolean formed){
        boolean complete=formed&&!growing;
        return Component.translatable(complete?"gui.ae2ts.yggdrasil.finished":"gui.ae2ts.yggdrasil.growing")
                .withStyle(complete?ChatFormatting.GREEN:ChatFormatting.YELLOW);
    }
    public static Component networkStatus(boolean connected){
        return Component.translatable(connected?"gui.ae2ts.yggdrasil.network_rooted":"gui.ae2ts.yggdrasil.network_disconnected")
                .withStyle(connected?ChatFormatting.GREEN:ChatFormatting.GRAY);
    }
    public enum Provider implements IBlockComponentProvider,IServerDataProvider<BlockAccessor> {
        INSTANCE;
        @Override public ResourceLocation getUid(){return ResourceLocation.fromNamespaceAndPath("ae2ts","yggdrasil_status");}
        @Override public int getDefaultPriority(){return 1100;}
        @Override public void appendServerData(CompoundTag tag,BlockAccessor accessor){
            if(accessor.getBlockEntity() instanceof YggdrasilHeartcoreBlockEntity heart){
                if(heart.getLevel() instanceof net.minecraft.server.level.ServerLevel server){
                    var tree=YggdrasilGrowth.get(server).forHeart(heart.getBlockPos());
                    if(tree!=null)heart.refreshStatus(tree);
                }
                tag.putBoolean("ae2ts:ygg_growing",heart.growing());
                tag.putBoolean("ae2ts:ygg_formed",heart.formed());
                tag.putBoolean("ae2ts:ygg_network",heart.networkConnected());
            }
        }
        @Override public void appendTooltip(ITooltip tooltip,BlockAccessor accessor,IPluginConfig config){
            if(accessor.getBlockEntity() instanceof YggdrasilHeartcoreBlockEntity heart){
                var data=accessor.getServerData();
                tooltip.add(data.contains("ae2ts:ygg_formed")?status(data.getBoolean("ae2ts:ygg_growing"),data.getBoolean("ae2ts:ygg_formed")):status(heart.growing(),heart.formed()));
                tooltip.add(networkStatus(data.contains("ae2ts:ygg_network")?data.getBoolean("ae2ts:ygg_network"):heart.networkConnected()));
            }
        }
    }
}
