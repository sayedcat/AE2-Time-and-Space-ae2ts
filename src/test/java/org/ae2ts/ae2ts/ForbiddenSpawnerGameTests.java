package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.stacks.*;
import appeng.core.definitions.AEItems;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.compat.faa.*;
import org.ae2ts.ae2ts.meinterface.*;
import static org.ae2ts.ae2ts.TimeAttachedProductionGameTests.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class ForbiddenSpawnerGameTests {
    @GameTest(template="empty",timeoutTicks=230) public static void witchTwelveProductsDrainAndFreezeThenShulkerSwitches(GameTestHelper h){
        if(absent(h))return;var part=setup(h,0,true);spawner(h,EntityType.WITCH);
        h.runAtTickTime(80,()->{fund(part,300_000);cycle(h,()->{
            h.assertTrue(TimePartAttachedProduction.frozen(h.getLevel(),h.absolutePos(TARGET)),"Paid witch production suppresses native spawning");
            var tag=new net.minecraft.nbt.CompoundTag();part.writeToNBT(tag,h.getLevel().registryAccess());part.readFromNBT(tag,h.getLevel().registryAccess());
            h.runAfterDelay(15,()->{
                for(var item:java.util.List.of(Items.REDSTONE,Items.GLOWSTONE_DUST,Items.SUGAR,Items.GUNPOWDER,Items.SPIDER_EYE,Items.GLASS_BOTTLE,Items.STICK))
                    h.assertTrue(total(part,AEItemKey.of(item))>=1000,"Witch product returns across save/load: "+item);
                spawner(h,EntityType.SHULKER);cycle(h,()->{h.runAfterDelay(12,()->{
                    h.assertTrue(total(part,AEItemKey.of(Items.SHULKER_SHELL))>=1000,"Changed spawner returns shulker shells");h.succeed();
                });});
            });
        });});
    }
    private static final BlockPos TARGET=new BlockPos(2,2,1);
    private static AEItemKey scrap(){return AEItemKey.of(BuiltInRegistries.ITEM.get(ResourceLocation.parse("forbidden_arcanus:spawner_scrap")));}
    private static long buffered(TimeTechInterfacePart part,AEKey key){long n=0;for(int i=0;i<part.getReturnInventory().size();i++)if(key.equals(part.getReturnInventory().getKey(i)))n+=part.getReturnInventory().getAmount(i);return n;}
    private static long total(TimeTechInterfacePart part,AEKey key){return network(part).extract(key,Long.MAX_VALUE,Actionable.SIMULATE,part.timeLogic().source())+buffered(part,key);}
    private static boolean absent(GameTestHelper h){if(!ModList.get().isLoaded("forbidden_arcanus")){h.succeed();return true;}return false;}
    @GameTest(template="empty",timeoutTicks=200) public static void timeSpawnerFourEssences10Scrap1(GameTestHelper h){paid(h,0,30_000,10,1);}
    @GameTest(template="empty",timeoutTicks=200) public static void catchupSpawnerFourEssences150Scrap10(GameTestHelper h){paid(h,1,300_000,150,10);}
    @GameTest(template="empty",timeoutTicks=200) public static void surpassSpawnerFourEssences2000Scrap100(GameTestHelper h){paid(h,2,1_000_000,2000,100);}
    private static void paid(GameTestHelper h,int tier,long cost,int essence,int scraps){
        if(absent(h))return;var part=setup(h,tier,false);var sp=spawner(h,EntityType.SKELETON);rejectBoth(part);
        h.runAtTickTime(80,()->{
            fund(part,cost-1);cycle(h,()->{
                h.assertTrue(balance(part)==cost-1&&part.getReturnInventory().isEmpty(),"Short one time unit produces nothing");
                fund(part,1);cycle(h,()->{
                    part.attachedProduction().tick();part.attachedProduction().tick();
                    h.assertTrue(balance(part)==0,"Single original tier fee buys one combined batch");
                    for(var key:EssenceKey.VALUES)h.assertTrue(total(part,key)==essence,"Exact finite native essence yield "+key.name());
                    h.assertTrue(total(part,scrap())==scraps,"Exact native FAA spawner scrap yield");
                    h.assertTrue(total(part,AEItemKey.of(Items.BONE))==new int[]{1000,100_000,5_000_000}[tier],"Original mob drops are preserved");
                    h.assertTrue(TimePartAttachedProduction.frozen(h.getLevel(),h.absolutePos(TARGET)),"Paid batch freezes same actual spawner");
                    var saved=new CompoundTag();part.writeToNBT(saved,h.getLevel().registryAccess());part.getReturnInventory().clear();part.readFromNBT(saved,h.getLevel().registryAccess());
                    for(var key:EssenceKey.VALUES)h.assertTrue(buffered(part,key)==essence,"Actual abstract return inventory NBT persists "+key.name());
                    h.assertTrue(part.packReturnsInItem(),"Abstract products use lossless dismantle packing");
                    var drops=new java.util.ArrayList<ItemStack>();part.addPartDrop(drops,true);h.assertTrue(drops.size()==1,"Single packed dismantled interface");
                    part.getReturnInventory().clear();part.importSettings(appeng.util.SettingsFrom.DISMANTLE_ITEM,drops.getFirst().getComponents(),null);
                    for(var key:EssenceKey.VALUES)h.assertTrue(buffered(part,key)==essence,"Dismantle restores exact essence stock");
                    var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));var disk=AEItems.ITEM_CELL_64K.stack();var cell=(appeng.api.storage.cells.IBasicCellItem)disk.getItem();
                    for(int i=0;i<4;i++)cell.getConfigInventory(disk).setStack(i,new GenericStack(EssenceKey.VALUES.get(i),1));cell.getConfigInventory(disk).setStack(4,new GenericStack(scrap(),1));
                    drive.getInternalInventory().setItemDirect(1,disk);
                    h.runAfterDelay(15,()->{
                        part.returnItemsToNetwork();
                        for(var key:EssenceKey.VALUES)h.assertTrue(network(part).getAvailableStacks().get(key)==essence&&buffered(part,key)==0,"Real item disk receives generated abstract material "+key.name());
                        h.assertTrue(network(part).getAvailableStacks().get(scrap())==scraps,"Real item disk receives native FAA scraps");
                        h.assertTrue(!TimePartAttachedProduction.frozen(h.getLevel(),h.absolutePos(TARGET)),"Next unpaid interval resumes native spawning");
                        h.assertTrue(sp.getBlockState().is(Blocks.SPAWNER),"Production does not break or replace spawner");h.succeed();
                    });
                });
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=230) public static void combinedBatchSpaceReservedBeforeChargeAndPartialDiskKeepsRemainder(GameTestHelper h){
        if(absent(h))return;var part=setup(h,0,false);spawner(h,EntityType.SKELETON);rejectBoth(part);
        h.runAtTickTime(80,()->{
            // Skeleton needs two mob loot keys plus five FAA keys. Six free slots are insufficient.
            for(int i=0;i<3;i++)part.getReturnInventory().setStack(i,new GenericStack(AEItemKey.of(Items.COBBLESTONE),Integer.MAX_VALUE));fund(part,30_000);
            cycle(h,()->{
                h.assertTrue(balance(part)==30_000&&!TimePartAttachedProduction.frozen(h.getLevel(),h.absolutePos(TARGET)),"Combined mixed batch refuses payment when seventh type cannot fit");
                part.getReturnInventory().clear();cycle(h,()->{
                    h.assertTrue(balance(part)==0,"Freeing all slots resumes paid combined production");
                    var disk=AEItems.ITEM_CELL_1K.stack();var cell=(appeng.api.storage.cells.IBasicCellItem)disk.getItem();cell.getConfigInventory(disk).setStack(0,new GenericStack(EssenceKey.BLOOD,1));
                    var inv=appeng.api.storage.StorageCells.getCellInventory(disk,null);inv.insert(EssenceKey.BLOOD,Long.MAX_VALUE,Actionable.MODULATE,part.timeLogic().source());inv.extract(EssenceKey.BLOOD,4,Actionable.MODULATE,part.timeLogic().source());
                    var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));drive.getInternalInventory().setItemDirect(1,disk);
                    h.runAfterDelay(12,()->{
                        part.returnItemsToNetwork();h.assertTrue(buffered(part,EssenceKey.BLOOD)==6,"Only four accepted units leave buffer; six paid units remain");
                        for(var key:java.util.List.of(EssenceKey.SOULS,EssenceKey.EXPERIENCE,EssenceKey.AUREAL))h.assertTrue(buffered(part,key)==10,"Rejected key remains in real return slot");
                        h.assertTrue(buffered(part,scrap())==1&&balance(part)==0,"Rejected scrap preserved with no repeat charge");h.succeed();
                    });
                });
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180) public static void emptyLootSpawnerStillProducesPaidExtrasButOfflineAndMotherDoNot(GameTestHelper h){
        if(absent(h))return;var part=setup(h,0,false);spawner(h,EntityType.BAT);rejectBoth(part);
        h.runAtTickTime(80,()->{fund(part,30_000);cycle(h,()->{
            h.assertTrue(balance(part)==0&&buffered(part,EssenceKey.SOULS)==10&&buffered(part,scrap())==1,"Living spawner with no material loot still yields FAA resources");
            h.setBlock(TARGET,Blocks.BUDDING_AMETHYST);part.getReturnInventory().clear();fund(part,30_000);
            cycle(h,()->{
                h.assertTrue(balance(part)==0&&buffered(part,AEItemKey.of(Items.AMETHYST_SHARD))==1000&&buffered(part,EssenceKey.BLOOD)==0&&buffered(part,scrap())==0,"Mother rock never gains spawner-only extras");
                h.setBlock(1,1,1,Blocks.AIR);h.runAfterDelay(5,()->{part.getReturnInventory().clear();spawner(h,EntityType.ZOMBIE);h.runAfterDelay(12,()->{h.assertTrue(!part.getMainNode().isActive()&&part.getReturnInventory().isEmpty(),"Offline spawner attachment cannot create FAA material");h.succeed();});});
            });
        });});
    }
    @GameTest(template="empty",timeoutTicks=200) public static void infinitySpawnerExtrasStayFiniteAndPayOriginalFee(GameTestHelper h){
        if(absent(h))return;var part=setup(h,2,true);spawner(h,EntityType.SKELETON);rejectBoth(part);part.setInfinityMode(true);
        var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));drive.getInternalInventory().setItemDirect(0,ModItem.TIME_STORAGE_CELL_LONG_MAX.toStack());
        h.runAtTickTime(80,()->{
            // Enough for eligibility before and after one 10k B purchase, but no accidental second purchase.
            long funding=TimeInfinityOreProduction.TIME_THRESHOLD_MB+10_000_001;fund(part,funding);
            cycle(h,()->{
                h.assertTrue(balance(part)==funding-1_000_000,"Infinity base keeps threshold; extras still pay exactly original 10k B fee");
                for(var key:EssenceKey.VALUES)h.assertTrue(total(part,key)==2000,"Infinity never raises FAA extras to long maximum");
                h.assertTrue(total(part,scrap())==100,"Infinity produces finite native scraps");
                h.setBlock(TARGET,Blocks.STONE);h.runAfterDelay(12,()->{h.assertTrue(balance(part)==funding-1_000_000,"Removed spawner stops further extras charges");h.succeed();});
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=20) public static void optionalAddonBatchIsAbsentWithoutFAA(GameTestHelper h){
        for(int units:new int[]{2048,4096,8192})h.assertTrue(ForbiddenSpawnerProducts.batch(units).size()==(ModList.get().isLoaded("forbidden_arcanus")?5:0),"Optional native five-product batch follows actual mod presence");h.succeed();
    }
}
