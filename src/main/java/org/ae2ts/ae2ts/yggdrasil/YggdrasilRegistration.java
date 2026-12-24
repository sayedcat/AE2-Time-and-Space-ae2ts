package org.ae2ts.ae2ts.yggdrasil;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
import org.ae2ts.ae2ts.Ae2ts;

/** World-tree materials, placeable sapling and the persistent heartcore lifecycle. */
public final class YggdrasilRegistration {
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,Ae2ts.MOD_ID);
    public static final DeferredBlock<YggdrasilSaplingBlock> SAPLING=Ae2ts.BLOCKS.register("yggdrasil_sapling",()->new YggdrasilSaplingBlock(
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING).noCollission().instabreak().lightLevel(state->13)));
    public static final DeferredBlock<FireproofWoodBlock> LOG=Ae2ts.BLOCKS.register("yggdrasil_log",()->new FireproofWoodBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG).lightLevel(state->13)));
    public static final DeferredBlock<FireproofLeavesBlock> LEAVES=Ae2ts.BLOCKS.register("yggdrasil_leaves",()->new FireproofLeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES).lightLevel(state->13)));
    public static final DeferredBlock<FireproofWoodBlock> ROOT=Ae2ts.BLOCKS.register("yggdrasil_spirit_root",()->new FireproofWoodBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG).lightLevel(state->13)));
    public static final DeferredBlock<YggdrasilHeartcoreBlock> HEARTCORE=Ae2ts.BLOCKS.register("yggdrasil_heartcore",()->new YggdrasilHeartcoreBlock(
            BlockBehaviour.Properties.of().mapColor(net.minecraft.world.level.material.MapColor.COLOR_PURPLE)
                    .strength(2F).sound(SoundType.WOOD).lightLevel(state->13).noOcclusion()));
    public static final DeferredItem<BlockItem> SAPLING_ITEM=Ae2ts.ITEMS.registerSimpleBlockItem(SAPLING);
    public static final DeferredItem<BlockItem> LOG_ITEM=Ae2ts.ITEMS.registerSimpleBlockItem(LOG);
    public static final DeferredItem<BlockItem> LEAVES_ITEM=Ae2ts.ITEMS.registerSimpleBlockItem(LEAVES);
    public static final DeferredItem<BlockItem> ROOT_ITEM=Ae2ts.ITEMS.registerSimpleBlockItem(ROOT);
    public static final DeferredItem<BlockItem> HEARTCORE_ITEM=Ae2ts.ITEMS.registerSimpleBlockItem(HEARTCORE);
    public static final java.util.List<DeferredItem<BlockItem>> ITEMS=java.util.List.of(SAPLING_ITEM,LOG_ITEM,LEAVES_ITEM,ROOT_ITEM,HEARTCORE_ITEM);
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<YggdrasilHeartcoreBlockEntity>> HEART_ENTITY=ENTITIES.register("yggdrasil_heartcore",
            ()->BlockEntityType.Builder.of(YggdrasilHeartcoreBlockEntity::new,HEARTCORE.get()).build(null));
    public static void register(IEventBus bus){
        ENTITIES.register(bus);
        bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event)->
                event.registerBlockEntity(appeng.api.AECapabilities.IN_WORLD_GRID_NODE_HOST,HEART_ENTITY.get(),(heart,side)->heart));
    }
    private YggdrasilRegistration(){}
}
