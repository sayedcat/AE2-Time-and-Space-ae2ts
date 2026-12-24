package org.ae2ts.ae2ts;

import Item.ModItem;
import java.util.*;
import appeng.api.config.Actionable;
import appeng.api.stacks.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.substance.TimeKey;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class CropTreeGameTests {
    static final BlockPos POS=new BlockPos(3,2,3);
    static Set<AEItemKey> products(GameTestHelper h,Block block){return new HashSet<>(TimeCropProduction.products(h.getLevel(),h.absolutePos(POS.east()),block.defaultBlockState()));}
    static Set<AEItemKey> keys(Item... items){var set=new HashSet<AEItemKey>();for(var item:items)set.add(AEItemKey.of(item));return set;}
    @GameTest(template="empty",batch="crop_tree_catalog",timeoutTicks=100)
    public static void actualSaplingsMushroomsAndOptionalTrees(GameTestHelper h){
        for(var b:List.of(Blocks.OAK_SAPLING,Blocks.DARK_OAK_SAPLING))h.assertTrue(products(h,b).equals(keys(b.asItem(),b==Blocks.OAK_SAPLING?Items.OAK_LOG:Items.DARK_OAK_LOG,b==Blocks.OAK_SAPLING?Items.OAK_LEAVES:Items.DARK_OAK_LEAVES,Items.STICK,Items.APPLE)),"Oak species exact products and apples "+b);
        for(var b:List.of(Blocks.BIRCH_SAPLING,Blocks.SPRUCE_SAPLING,Blocks.JUNGLE_SAPLING,Blocks.ACACIA_SAPLING,Blocks.CHERRY_SAPLING,Blocks.MANGROVE_PROPAGULE,Blocks.AZALEA,Blocks.FLOWERING_AZALEA)){
            var list=products(h,b);h.assertTrue(list.contains(AEItemKey.of(Items.STICK))&&!list.contains(AEItemKey.of(Items.APPLE))&&list.stream().anyMatch(k->k.toStack().is(net.minecraft.tags.ItemTags.LOGS))&&list.stream().anyMatch(k->k.toStack().is(net.minecraft.tags.ItemTags.LEAVES)),"Real provider logs/leaves, no invented apple "+b);
        }
        for(var b:List.of(Blocks.BROWN_MUSHROOM,Blocks.RED_MUSHROOM))h.assertTrue(TimeCropProduction.crop(b.defaultBlockState())&&products(h,b).equals(keys(b.asItem())),"Mushroom exact product "+b);
        h.assertTrue(!TimeCropProduction.crop(Blocks.STONE.defaultBlockState()),"Unrelated block excluded");
        for(var b:List.of(Blocks.HAY_BLOCK,Blocks.DEAD_BUSH,Blocks.SUGAR_CANE))h.assertTrue(TimeCropProduction.crop(b.defaultBlockState())&&!products(h,b).isEmpty(),"Actual block/item c category tag accepted "+b);
        var menril=ResourceLocation.parse("integrateddynamics:menril_sapling");
        if(BuiltInRegistries.BLOCK.containsKey(menril)){
            var result=products(h,BuiltInRegistries.BLOCK.get(menril));
            for(String name:List.of("menril_sapling","menril_leaves","menril_log","menril_log_filled","menril_berries","crystalized_menril_chunk"))h.assertTrue(result.contains(AEItemKey.of(BuiltInRegistries.ITEM.get(ResourceLocation.parse("integrateddynamics:"+name)))),"Actual menril product "+name);
            h.assertTrue(!result.contains(AEItemKey.of(Items.APPLE)),"Menril does not invent apples");
        }
        for(var color:List.of("green","red","blue","purple")){
            var id=ResourceLocation.parse("ars_nouveau:"+color+"_archwood_sapling");if(!BuiltInRegistries.BLOCK.containsKey(id))continue;
            var result=products(h,BuiltInRegistries.BLOCK.get(id));
            for(String suffix:List.of("sapling","log","leaves"))h.assertTrue(result.contains(AEItemKey.of(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ars_nouveau:"+color+"_archwood_"+suffix)))),"Actual Ars provider "+color+"/"+suffix);
            h.assertTrue(result.contains(AEItemKey.of(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ars_nouveau:mendosteen_pod"))))==color.equals("green"),"Only flourishing sapling yields mendosteen");
        }
        h.succeed();
    }
    @GameTest(template="empty",batch="crop_tree_network",timeoutTicks=180)
    public static void paidSaplingBatchAndFreeze(GameTestHelper h){
        paid(h,Blocks.OAK_SAPLING,keys(Items.OAK_SAPLING,Items.OAK_LOG,Items.OAK_LEAVES,Items.STICK,Items.APPLE));
    }
    @GameTest(template="empty",batch="crop_menril_network",timeoutTicks=180)
    public static void paidActualMenrilBatch(GameTestHelper h){
        var id=ResourceLocation.parse("integrateddynamics:menril_sapling");if(!BuiltInRegistries.BLOCK.containsKey(id)){h.succeed();return;}
        var block=BuiltInRegistries.BLOCK.get(id);paid(h,block,products(h,block));
    }
    @GameTest(template="empty",batch="crop_ars_network",timeoutTicks=180)
    public static void paidActualMendosteenBatch(GameTestHelper h){
        var id=ResourceLocation.parse("ars_nouveau:green_archwood_sapling");if(!BuiltInRegistries.BLOCK.containsKey(id)){h.succeed();return;}
        var block=BuiltInRegistries.BLOCK.get(id);paid(h,block,products(h,block));
    }
    @GameTest(template="empty",batch="crop_mushroom_network",timeoutTicks=180)
    public static void paidMushroomBatch(GameTestHelper h){paid(h,Blocks.RED_MUSHROOM,keys(Items.RED_MUSHROOM));}
    @GameTest(template="empty",batch="crop_tag_network",timeoutTicks=180)
    public static void paidTaggedAnimalFoodBatch(GameTestHelper h){paid(h,Blocks.HAY_BLOCK,keys(Items.HAY_BLOCK));}
    @GameTest(template="empty",batch="crop_tree_catchup",timeoutTicks=180)
    public static void catchupTreeBatch(GameTestHelper h){paid(h,Blocks.OAK_SAPLING,keys(Items.OAK_SAPLING,Items.OAK_LOG,Items.OAK_LEAVES,Items.STICK,Items.APPLE),1);}
    @GameTest(template="empty",batch="crop_tree_surpass",timeoutTicks=180)
    public static void surpassTreeBatch(GameTestHelper h){paid(h,Blocks.OAK_SAPLING,keys(Items.OAK_SAPLING,Items.OAK_LOG,Items.OAK_LEAVES,Items.STICK,Items.APPLE),2);}
    static void paid(GameTestHelper h,Block plant,Set<AEItemKey> expected){
        paid(h,plant,expected,0);
    }
    static void paid(GameTestHelper h,Block plant,Set<AEItemKey> expected,int tier){
        long cost=tier==0?30_000:tier==1?300_000:1_000_000,yield=tier==0?1000:tier==1?100_000:5_000_000;
        h.getLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_RANDOMTICKING).set(0,h.getLevel().getServer());
        h.setBlock(POS.below(),appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(POS,tier==0?TimeTechInterfaceRegistration.TIME_BLOCK.get():tier==1?TimeTechInterfaceRegistration.CATCHUP_BLOCK.get():TimeTechInterfaceRegistration.SURPASS_BLOCK.get());h.setBlock(POS.above(),appeng.core.definitions.AEBlocks.DRIVE.block());
        var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(POS.above());drive.getInternalInventory().setItemDirect(0,ModItem.TIME_STORAGE_CELL_256K.toStack());
        h.setBlock(POS.east().below(),plant instanceof MushroomBlock?Blocks.MYCELIUM:Blocks.DIRT);h.setBlock(POS.east(),plant);
        var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(POS);var pos=h.absolutePos(POS.east());
        h.runAtTickTime(80,()->{
            var inv=host.timeLogic().grid().getStorageService().getInventory();var source=host.timeLogic().source();inv.insert(TimeKey.INSTANCE,cost,Actionable.MODULATE,source);
            int delay=(int)Math.floorMod(-h.getLevel().getGameTime(),10);
            h.runAfterDelay(delay==0?10:delay,()->{
                host.returnItemsToNetwork();host.returnItemsToNetwork();h.assertTrue(inv.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,source)==0,"One exact 30B payment; plant="+h.getLevel().getBlockState(pos)+" balance="+inv.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,source)+" products="+TimeCropProduction.products(h.getLevel(),pos,h.getLevel().getBlockState(pos))+" active="+host.getMainNode().isActive());
                for(var key:expected){
                    long count=0;for(int i=0;i<9;i++)if(key.equals(host.getReturnInventory().getKey(i)))count+=host.getReturnInventory().getAmount(i);
                    h.assertTrue(count==yield,"Each plant product exactly "+yield+" in real paid buffer "+key);
                }
                h.assertTrue(TimeCropProduction.frozen(h.getLevel(),pos),"Paid sapling freezes");
                var state=h.getLevel().getBlockState(pos);
                if(plant instanceof SaplingBlock sapling)sapling.advanceTree(h.getLevel(),pos,state,h.getLevel().random);
                if(plant instanceof MushroomBlock mushroom)h.assertTrue(!mushroom.growMushroom(h.getLevel(),pos,state,h.getLevel().random),"Paid mushroom cannot grow huge through bonemeal");
                h.assertTrue(h.getLevel().getBlockState(pos).equals(state),"Direct/bonemeal stage advance blocked");
                var saved=host.saveWithoutMetadata(h.getLevel().registryAccess());host.getReturnInventory().clear();host.loadTag(saved,h.getLevel().registryAccess());
                h.assertTrue(!host.getReturnInventory().isEmpty(),"Tree products survive NBT");
                h.runAfterDelay(10,()->{h.assertTrue(!TimeCropProduction.frozen(h.getLevel(),pos),"No fee means growth resumes");h.succeed();});
            });
        });
    }
}
