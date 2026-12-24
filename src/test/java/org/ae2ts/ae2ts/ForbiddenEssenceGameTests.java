package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.*;
import appeng.api.util.AEColor;
import appeng.blockentity.networking.CableBusBlockEntity;
import appeng.core.definitions.*;
import appeng.parts.storagebus.StorageBusPart;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.compat.faa.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class ForbiddenEssenceGameTests {
    private static final IActionSource SOURCE=IActionSource.empty();
    static Object call(Object host,String name,Class<?>[] args,Object...values){try{return host.getClass().getMethod(name,args).invoke(host,values);}catch(Exception e){throw new RuntimeException(e);}}
    @SuppressWarnings({"rawtypes","unchecked"}) static BlockEntity jar(net.minecraft.server.level.ServerLevel level,BlockPos pos,EssenceKey key,int amount){
        var block=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("forbidden_arcanus:essence_utrem_jar"));
        var state=block.defaultBlockState();var property=(net.minecraft.world.level.block.state.properties.EnumProperty)state.getProperties().stream().filter(p->p.getName().equals("essence_type")).findFirst().orElseThrow();
        for(Object value:property.getPossibleValues())if(((net.minecraft.util.StringRepresentable)value).getSerializedName().equals(key.name()))state=state.setValue(property,(Enum)value);
        level.setBlockAndUpdate(pos,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos,state);var be=level.getBlockEntity(pos);call(be,"addEssence",new Class[]{int.class},amount);return be;
    }
    static StorageBusPart bus(net.minecraft.server.level.ServerLevel level,BlockPos cable){
        PartHelper.setPart(level,cable,null,null,AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
        PartHelper.setPart(level,cable,Direction.SOUTH,null,AEParts.STORAGE_BUS.get());
        level.setBlockAndUpdate(cable.above(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());
        return (StorageBusPart)((CableBusBlockEntity)level.getBlockEntity(cable)).getPart(Direction.SOUTH);
    }
    @GameTest(template="empty",timeoutTicks=30) public static void itemCellsMixEssencesWithItemsAndPersist(GameTestHelper h){
        for(var item:new appeng.core.definitions.ItemDefinition[]{AEItems.ITEM_CELL_1K,AEItems.ITEM_CELL_4K,AEItems.ITEM_CELL_16K,AEItems.ITEM_CELL_64K,AEItems.ITEM_CELL_256K}){
            var stack=item.stack();var inv=appeng.api.storage.StorageCells.getCellInventory(stack,null);
            var basic=(appeng.me.cells.BasicCellInventory)inv;
            h.assertTrue(inv.insert(AEItemKey.of(net.minecraft.world.item.Items.DIAMOND),64,Actionable.MODULATE,SOURCE)==64,"Ordinary item insertion unchanged");
            for(int i=0;i<4;i++){
                var key=EssenceKey.VALUES.get(i);long n=100+i;
                h.assertTrue(inv.insert(key,n,Actionable.SIMULATE,SOURCE)==n&&inv.getAvailableStacks().get(key)==0,"Essence insert simulation leaves cell unchanged");
                h.assertTrue(inv.insert(key,n,Actionable.MODULATE,SOURCE)==n,"Actual item cell accepts "+key.name());
            }
            h.assertTrue(basic.getStoredItemTypes()==5&&basic.getStoredItemCount()==470,"Items and four essences share type/count budget");
            h.assertTrue(basic.getUsedBytes()==5L*basic.getBytesPerType()+59,"Essences use same eight-units-per-byte capacity as items");
            var encoded=stack.save(h.getLevel().registryAccess());var restored=net.minecraft.world.item.ItemStack.parse(h.getLevel().registryAccess(),encoded).orElseThrow();
            var loaded=appeng.api.storage.StorageCells.getCellInventory(restored,null);
            for(int i=0;i<4;i++){
                var key=EssenceKey.VALUES.get(i);h.assertTrue(loaded.getAvailableStacks().get(key)==100+i,"Real cell data components survive full item NBT "+key.name());
                h.assertTrue(loaded.extract(key,17,Actionable.SIMULATE,SOURCE)==17&&loaded.getAvailableStacks().get(key)==100+i,"Extraction simulation is nonmutating");
                h.assertTrue(loaded.extract(key,17,Actionable.MODULATE,SOURCE)==17&&loaded.getAvailableStacks().get(key)==83+i,"Real extraction conserves stored amount");
            }
            h.assertTrue(loaded.getAvailableStacks().get(AEItemKey.of(net.minecraft.world.item.Items.DIAMOND))==64,"Mixed real item remains intact after essence transactions");
            h.assertTrue(inv.insert(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE,1000,Actionable.MODULATE,SOURCE)==0,"Machine-only time remains excluded");
        }
        var fluid=appeng.api.storage.StorageCells.getCellInventory(AEItems.FLUID_CELL_1K.stack(),null);
        for(var key:EssenceKey.VALUES)h.assertTrue(fluid.insert(key,10,Actionable.MODULATE,SOURCE)==0,"Fluid cell stays a fluid cell");
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=30) public static void itemCellCapacityPartitionAndUpgradesRemainNative(GameTestHelper h){
        var stack=AEItems.ITEM_CELL_1K.stack();var inv=(appeng.me.cells.BasicCellInventory)appeng.api.storage.StorageCells.getCellInventory(stack,null);
        long max=(inv.getTotalBytes()-inv.getBytesPerType())*8;
        h.assertTrue(inv.insert(EssenceKey.BLOOD,Long.MAX_VALUE,Actionable.SIMULATE,SOURCE)==max&&inv.getStoredItemTypes()==0,"Native capacity simulation for empty item cell");
        h.assertTrue(inv.insert(EssenceKey.BLOOD,Long.MAX_VALUE,Actionable.MODULATE,SOURCE)==max&&inv.getFreeBytes()==0,"Full item cell stops at real byte limit");
        h.assertTrue(inv.insert(EssenceKey.BLOOD,1,Actionable.MODULATE,SOURCE)==0&&inv.insert(EssenceKey.SOULS,1,Actionable.MODULATE,SOURCE)==0,"Full cells reject old and new essence types");
        h.assertTrue(inv.extract(EssenceKey.BLOOD,Long.MAX_VALUE,Actionable.MODULATE,SOURCE)==max&&inv.getStatus()==appeng.api.storage.cells.CellState.EMPTY,"Emptying frees native bytes and type overhead");
        for(int i=0;i<63;i++){
            AEKey key=i<4?EssenceKey.VALUES.get(i):AEItemKey.of(BuiltInRegistries.ITEM.get(ResourceLocation.parse("minecraft:"+new String[]{"stone","dirt","granite","diorite","andesite","sand","gravel"}[i%7])));
            // Unique data components give each ordinary item its own native type.
            if(i>=4){var item=((AEItemKey)key).toStack();item.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("type "+i));key=AEItemKey.of(item);}
            h.assertTrue(inv.insert(key,1,Actionable.MODULATE,SOURCE)==1,"Fill native item type "+i);
        }
        h.assertTrue(inv.getStoredItemTypes()==63&&inv.insert(AEItemKey.of(net.minecraft.world.item.Items.DIAMOND),1,Actionable.MODULATE,SOURCE)==0,"Four essence types participate in native 63-type limit");
        var filtered=AEItems.ITEM_CELL_1K.stack();var cellItem=(appeng.api.storage.cells.IBasicCellItem)filtered.getItem();var config=cellItem.getConfigInventory(filtered);
        config.setStack(0,new GenericStack(EssenceKey.SOULS,1));
        h.assertTrue(config.getKey(0)==EssenceKey.SOULS&&cellItem.getConfigInventory(filtered).getKey(0)==EssenceKey.SOULS,"Item cell essence partition marker persists");
        var white=appeng.api.storage.StorageCells.getCellInventory(filtered,null);
        h.assertTrue(white.insert(EssenceKey.SOULS,10,Actionable.MODULATE,SOURCE)==10&&white.insert(EssenceKey.BLOOD,10,Actionable.MODULATE,SOURCE)==0&&white.insert(AEItemKey.of(net.minecraft.world.item.Items.STONE),1,Actionable.MODULATE,SOURCE)==0,"Whitelist applies equally to essence and ordinary items");
        cellItem.getUpgrades(filtered).addItems(AEItems.INVERTER_CARD.stack());var black=appeng.api.storage.StorageCells.getCellInventory(filtered,null);
        h.assertTrue(black.insert(EssenceKey.SOULS,1,Actionable.MODULATE,SOURCE)==0&&black.insert(EssenceKey.AUREAL,10,Actionable.MODULATE,SOURCE)==10,"Inverter blacklist remains native");
        var distributed=AEItems.ITEM_CELL_1K.stack();var distributedItem=(appeng.api.storage.cells.IBasicCellItem)distributed.getItem();
        distributedItem.getConfigInventory(distributed).setStack(0,new GenericStack(EssenceKey.BLOOD,1));distributedItem.getConfigInventory(distributed).setStack(1,new GenericStack(EssenceKey.AUREAL,1));
        distributedItem.getUpgrades(distributed).addItems(AEItems.EQUAL_DISTRIBUTION_CARD.stack());var even=(appeng.me.cells.BasicCellInventory)appeng.api.storage.StorageCells.getCellInventory(distributed,null);
        long each=(even.getTotalBytes()-2L*even.getBytesPerType())*8/2;
        h.assertTrue(even.insert(EssenceKey.BLOOD,Long.MAX_VALUE,Actionable.MODULATE,SOURCE)==each&&even.insert(EssenceKey.AUREAL,Long.MAX_VALUE,Actionable.MODULATE,SOURCE)==each,"Distribution card splits native capacity between essence types");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=260) public static void actualIOTransfersJarEssencesIntoItemCellAndBack(GameTestHelper h){
        if(!net.neoforged.fml.ModList.get().isLoaded("forbidden_arcanus")){h.succeed();return;}
        var p=h.absolutePos(new BlockPos(2,3,2));var level=h.getLevel();
        level.setBlockAndUpdate(p,org.ae2ts.ae2ts.io.SpacetimeIOPortRegistration.BLOCK.get().defaultBlockState());
        var port=(org.ae2ts.ae2ts.io.SpacetimeIOPortBlockEntity)level.getBlockEntity(p);
        for(int i=0;i<4;i++){var cable=p.east(i+1);jar(level,cable.south(),EssenceKey.VALUES.get(i),100+i);bus(level,cable);}
        h.runAtTickTime(100,()->{
            var cells=port.getSubInventory(appeng.api.inventories.ISegmentedInventory.CELLS);
            var stack=AEItems.ITEM_CELL_1K.stack();cells.setItemDirect(0,stack);
            port.getConfigManager().putSetting(appeng.api.config.Settings.OPERATION_MODE,appeng.api.config.OperationMode.FILL);
            port.getConfigManager().putSetting(appeng.api.config.Settings.FULLNESS_MODE,appeng.api.config.FullnessMode.FULL);
            port.tickingRequest(port.getMainNode().getNode(),1);
            var disk=appeng.api.storage.StorageCells.getCellInventory(stack,null);
            for(int i=0;i<4;i++){
                var key=EssenceKey.VALUES.get(i);h.assertTrue(disk.getAvailableStacks().get(key)==100+i,"Actual IO fills item cell from native jar "+key.name());
                h.assertTrue((int)call(level.getBlockEntity(p.east(i+1).south()),"getAmount",new Class[]{})==0,"Native jar deducted exactly once");
            }
            port.getInternalInventory().clear();port.getConfigManager().putSetting(appeng.api.config.Settings.OPERATION_MODE,appeng.api.config.OperationMode.EMPTY);
            port.getConfigManager().putSetting(appeng.api.config.Settings.FULLNESS_MODE,appeng.api.config.FullnessMode.EMPTY);cells.setItemDirect(0,stack);
            port.tickingRequest(port.getMainNode().getNode(),1);
            for(int i=0;i<4;i++)h.assertTrue((int)call(level.getBlockEntity(p.east(i+1).south()),"getAmount",new Class[]{})==100+i,"Actual IO returns essence to correct native jar");
            h.assertTrue(appeng.api.storage.StorageCells.getCellInventory(stack,null).getAvailableStacks().isEmpty(),"Reverse IO leaves item cell empty with exact conservation");
            h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=240) public static void realDrivePublishesCellEssencesAndSurvivesReload(GameTestHelper h){
        var pos=new BlockPos(2,2,2);h.setBlock(pos,AEBlocks.DRIVE.block());h.setBlock(pos.above(),AEBlocks.CREATIVE_ENERGY_CELL.block());
        var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(pos);var stack=AEItems.ITEM_CELL_4K.stack();var inv=appeng.api.storage.StorageCells.getCellInventory(stack,null);
        for(var key:EssenceKey.VALUES)h.assertTrue(inv.insert(key,345,Actionable.MODULATE,SOURCE)==345,"Prepare real item disk");
        inv.insert(AEItemKey.of(net.minecraft.world.item.Items.DIAMOND),7,Actionable.MODULATE,SOURCE);drive.getInternalInventory().setItemDirect(0,stack);
        h.runAtTickTime(70,()->{
            var network=drive.getMainNode().getGrid().getStorageService().getInventory();
            for(var key:EssenceKey.VALUES){h.assertTrue(network.getAvailableStacks().get(key)==345,"Real drive publishes essence from item disk");h.assertTrue(network.extract(key,45,Actionable.MODULATE,SOURCE)==45,"Real network extracts from actual item disk");}
            drive.saveWithoutMetadata(h.getLevel().registryAccess());
            var removed=drive.getInternalInventory().getStackInSlot(0).copy();drive.getInternalInventory().setItemDirect(0,net.minecraft.world.item.ItemStack.EMPTY);
            var encoded=removed.save(h.getLevel().registryAccess());var restored=net.minecraft.world.item.ItemStack.parse(h.getLevel().registryAccess(),encoded).orElseThrow();
            var saved=appeng.api.storage.StorageCells.getCellInventory(restored,null);for(var key:EssenceKey.VALUES)h.assertTrue(saved.getAvailableStacks().get(key)==300,"Native drive save persists latest network extraction");
            h.runAfterDelay(20,()->{
                h.assertTrue(network.getAvailableStacks().isEmpty(),"Removing item disk clears actual network");drive.getInternalInventory().setItemDirect(0,restored);
                h.runAfterDelay(25,()->{for(var key:EssenceKey.VALUES)h.assertTrue(network.getAvailableStacks().get(key)==300,"Reinserted saved disk republishes exact essence count");h.assertTrue(network.getAvailableStacks().get(AEItemKey.of(net.minecraft.world.item.Items.DIAMOND))==7,"Ordinary item remains on mixed disk");h.succeed();});
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=20) public static void fourKeysSerializeWithoutSourceMod(GameTestHelper h){
        for(var k:EssenceKey.VALUES){
            h.assertTrue(AEKey.fromTagGeneric(h.getLevel().registryAccess(),k.toTagGeneric(h.getLevel().registryAccess()))==k,"Native key NBT roundtrip "+k.name());
            var buf=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
            try{AEKey.writeKey(buf,k);h.assertTrue(AEKey.readKey(buf)==k,"Native packet key roundtrip");}finally{buf.release();}
            var json=EssenceKey.CODEC.codec().encodeStart(com.mojang.serialization.JsonOps.INSTANCE,k).getOrThrow();
            h.assertTrue(EssenceKey.CODEC.codec().parse(com.mojang.serialization.JsonOps.INSTANCE,json).getOrThrow()==k,"Serializable JEI identity");
            h.assertTrue(k.getType()!=AEKeyType.fluids()&&k.getAmountPerUnit()==1,"Native units, no fake fluid");
        }
        h.assertFalse(ForbiddenEssenceStorage.supported(null),"Optional absence/null safe");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=30) public static void jarsUseNativeAmountsAndSimulation(GameTestHelper h){
        if(!net.neoforged.fml.ModList.get().isLoaded("forbidden_arcanus")){h.succeed();return;}
        for(int i=0;i<4;i++){
            var key=EssenceKey.VALUES.get(i);var be=jar(h.getLevel(),h.absolutePos(new BlockPos(i*2+1,2,2)),key,1234);var inv=new ForbiddenEssenceStorage(be);
            var counter=new KeyCounter();inv.getAvailableStacks(counter);h.assertTrue(counter.get(key)==1234,"Native jar publishes actual quantity "+key.name());
            h.assertTrue(inv.extract(key,2000,Actionable.SIMULATE,SOURCE)==1234&&inv.getStackInSlot(i).amount()==1234,"Simulation leaves native balance");
            h.assertTrue(inv.extract(key,34,Actionable.MODULATE,SOURCE)==34&&(int)call(be,"getAmount",new Class[]{})==1200,"Actual extraction uses native buffer");
            h.assertTrue(inv.insert(key,Long.MAX_VALUE,Actionable.SIMULATE,SOURCE)==8800&&inv.getStackInSlot(i).amount()==1200,"Capacity simulation is bounded");
            h.assertTrue(inv.insert(key,Long.MAX_VALUE,Actionable.MODULATE,SOURCE)==8800&&inv.insert(key,1,Actionable.MODULATE,SOURCE)==0,"Cannot exceed native jar limit");
            h.assertTrue(inv.insert(EssenceKey.VALUES.get((i+1)%4),20,Actionable.MODULATE,SOURCE)==0,"Cannot mix jar types");
            h.assertTrue(inv.extract(key,-1,Actionable.MODULATE,SOURCE)==0,"Negative request rejected");
            var nbt=be.saveWithFullMetadata(h.getLevel().registryAccess());var restored=BlockEntity.loadStatic(be.getBlockPos(),be.getBlockState(),nbt,h.getLevel().registryAccess());
            h.assertTrue((int)call(restored,"getAmount",new Class[]{})==10000,"Native save survives extraction and insert");
            h.getLevel().removeBlock(be.getBlockPos(),false);counter.clear();inv.getAvailableStacks(counter);h.assertTrue(counter.isEmpty(),"Removed jar cannot leave ghost balances");
        }h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=260) public static void actualBusReadsFourBalancesAndClearsRemovedJar(GameTestHelper h){
        if(!net.neoforged.fml.ModList.get().isLoaded("forbidden_arcanus")){h.succeed();return;}
        var buses=new java.util.ArrayList<StorageBusPart>();var jars=new java.util.ArrayList<BlockEntity>();
        for(int i=0;i<4;i++){
            var p=h.absolutePos(new BlockPos(1+i*3,2,2));jars.add(jar(h.getLevel(),p.south(),EssenceKey.VALUES.get(i),100+i));buses.add(bus(h.getLevel(),p));
        }
        h.runAtTickTime(100,()->{
            for(int i=0;i<4;i++){
                var grid=buses.get(i).getMainNode().getGrid();h.assertTrue(grid!=null&&buses.get(i).getMainNode().isActive(),"Real bus is powered with channel");
                var counts=grid.getStorageService().getInventory().getAvailableStacks();var key=EssenceKey.VALUES.get(i);
                h.assertTrue(counts.get(key)==100+i,"Real network publishes "+key.name()+": "+counts);
                h.assertTrue(java.util.stream.StreamSupport.stream(counts.spliterator(),false).noneMatch(e->e.getKey() instanceof AEFluidKey),"Packaged FAA view does not duplicate essence stock");
            }
            var be=jars.getFirst();call(be,"addEssence",new Class[]{int.class},23);be.getLevel().sendBlockUpdated(be.getBlockPos(),be.getBlockState(),be.getBlockState(),3);
        });
        h.runAtTickTime(170,()->{
            h.assertTrue(buses.getFirst().getMainNode().getGrid().getStorageService().getInventory().getAvailableStacks().get(EssenceKey.BLOOD)==123,"Native external changes refresh through real storage bus");
            h.getLevel().removeBlock(jars.getFirst().getBlockPos(),false);
        });
        h.runAtTickTime(230,()->{h.assertTrue(buses.getFirst().getMainNode().getGrid().getStorageService().getInventory().getAvailableStacks().get(EssenceKey.BLOOD)==0,"Removed container disappears from real network");h.succeed();});
    }
    @GameTest(template="empty",timeoutTicks=180) public static void nativeForgeExposesFourTypesAndKeepsItemStorage(GameTestHelper h){
        if(!net.neoforged.fml.ModList.get().isLoaded("forbidden_arcanus")){h.succeed();return;}
        var p=h.absolutePos(new BlockPos(2,2,2));var pos=p.south();h.getLevel().setBlockAndUpdate(pos,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("forbidden_arcanus:hephaestus_forge_tier_1")).defaultBlockState());
        var be=h.getLevel().getBlockEntity(pos);Object definition;
        try{definition=Class.forName("com.stal111.forbidden_arcanus.common.block.entity.forge.essence.EssencesDefinition").getConstructor(int.class,int.class,int.class,int.class).newInstance(110,220,330,440);}catch(Exception e){throw new RuntimeException(e);}
        try{var capacity=definition.getClass().getConstructor(int.class,int.class,int.class,int.class).newInstance(1000,1000,1000,1000);call(be,"setEssencesLimit",new Class[]{definition.getClass()},capacity);}catch(Exception e){throw new RuntimeException(e);}
        call(be,"setEssences",new Class[]{definition.getClass()},definition);
        var inv=new ForbiddenEssenceStorage(be);long[] counts={330,220,440,110};
        for(int i=0;i<4;i++){var k=EssenceKey.VALUES.get(i);h.assertTrue(inv.getStackInSlot(i).amount()==counts[i],"Native forge "+k.name());h.assertTrue(inv.extract(k,5,Actionable.MODULATE,SOURCE)==5&&inv.insert(k,5,Actionable.MODULATE,SOURCE)==5,"Forge actual native transfer "+k.name());}
        var itemHandler=h.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,pos,Direction.NORTH);
        var stack=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,3);int stored=0;
        if(itemHandler!=null)for(int i=0;i<itemHandler.getSlots();i++){var rem=itemHandler.insertItem(i,stack,false);if(rem.getCount()<3){stored=3-rem.getCount();break;}}
        final int expected=stored;var bus=bus(h.getLevel(),p);
        h.runAtTickTime(100,()->{var available=bus.getMainNode().getGrid().getStorageService().getInventory().getAvailableStacks();for(int i=0;i<4;i++)h.assertTrue(available.get(EssenceKey.VALUES.get(i))==counts[i],"Real forge bus publishes four native essences");h.assertTrue(available.get(AEItemKey.of(net.minecraft.world.item.Items.DIAMOND))==expected,"Forge bus still publishes ordinary item inventory");h.succeed();});
    }
}
