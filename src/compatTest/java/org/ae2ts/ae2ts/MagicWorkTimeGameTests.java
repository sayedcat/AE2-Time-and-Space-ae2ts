package org.ae2ts.ae2ts;

import Item.ModItem;

import com.hollingsworth.arsnouveau.common.block.tile.ImbuementTile;
import com.klikli_dev.occultism.common.blockentity.GoldenSacrificialBowlBlockEntity;
import com.klikli_dev.occultism.common.blockentity.SacrificialBowlBlockEntity;
import com.klikli_dev.occultism.crafting.recipe.RitualRecipe;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.substance.TimeKey;
import org.ae2ts.ae2ts.vector.VectorResourceMode;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MagicWorkTimeGameTests {
    private static ResourceLocation id(String id){return ResourceLocation.parse(id);}
    private static long amount(TimeTechInterfaceBlockEntity host){long n=0;for(int i=0;i<9;i++)if(host.getReturnInventory().getKey(i)==TimeKey.INSTANCE)n+=host.getReturnInventory().getAmount(i);return n;}
    private static TimeTechInterfaceBlockEntity collector(GameTestHelper h,BlockPos target){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,TimeTechInterfaceRegistration.TIME_BLOCK.get());
        var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
        while(host.vectorConnections().inputMode()!=VectorResourceMode.TIME)host.vectorConnections().cycleMode(false);
        host.vectorConnections().connect(host.vectorConnections().reserve(Direction.EAST),h.absolutePos(target),Direction.UP);
        return host;
    }
    @GameTest(template="empty",timeoutTicks=340)
    public static void realArsImbuementProducesExactlyFiftyBuckets(GameTestHelper h){
        var pos=new BlockPos(5,1,1);h.setBlock(pos,BuiltInRegistries.BLOCK.get(id("ars_nouveau:imbuement_chamber")));
        var host=collector(h,pos);var machine=(ImbuementTile)h.getBlockEntity(pos);
        h.runAtTickTime(80,()->{
            machine.setSource(100000);machine.setItem(0,new ItemStack(Items.AMETHYST_SHARD));
            h.runAfterDelay(120,()->{
                h.assertTrue(machine.getItem(0).is(BuiltInRegistries.ITEM.get(id("ars_nouveau:source_gem"))),"Real source gem recipe completed");
                h.assertTrue(amount(host)==50000,"100 actual countdown steps produce 50 B including completion, observed="+amount(host));
                h.runAfterDelay(20,()->{h.assertTrue(amount(host)==50000,"Idle imbuement never continues producing time");h.succeed();});
            });
        });
    }
    private static void accelerator(GameTestHelper h,TimeTechInterfaceBlockEntity host){
        host.getConfig().setStack(0,new appeng.api.stacks.GenericStack(TimeKey.INSTANCE,1_000_000));
        host.getStorage().setStack(0,new appeng.api.stacks.GenericStack(TimeKey.INSTANCE,1_000_000));
        var links=host.vectorConnections();
        while(links.inputMode()!=VectorResourceMode.REJECT)links.cycleMode(false);
        do{links.cycleMode(true);}while(links.outputMode()!=VectorResourceMode.TIME);
        h.setBlock(3,1,1,AEBlocks.DRIVE.block());
        var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
        drive.getInternalInventory().setItemDirect(0,ModItem.TIME_STORAGE_CELL_256K.toStack());
        var cell=(org.ae2ts.ae2ts.storage.TimeStorageCellInventory)appeng.api.storage.StorageCells.getCellInventory(drive.getInternalInventory().getStackInSlot(0),null);
        cell.insert(TimeKey.INSTANCE,200_000_000,appeng.api.config.Actionable.MODULATE,host.timeLogic().source());
    }
    @GameTest(template="empty",timeoutTicks=180,batch="arsAcceleration")
    public static void realArsImbuementAcceleration(GameTestHelper h){
        var pos=new BlockPos(5,1,1);h.setBlock(pos,BuiltInRegistries.BLOCK.get(id("ars_nouveau:imbuement_chamber")));
        var host=collector(h,pos);accelerator(h,host);var machine=(ImbuementTile)h.getBlockEntity(pos);
        h.runAtTickTime(80,()->{
            machine.setSource(100000);machine.setItem(0,new ItemStack(Items.AMETHYST_SHARD));
            h.runAfterDelay(4,()->{
                h.assertTrue(machine.getItem(0).is(BuiltInRegistries.ITEM.get(id("ars_nouveau:source_gem"))),"128x real imbuement completes 100 base ticks in <=4 ticks");
                h.assertTrue(amount(host)==0,"Output creates no collected time");h.succeed();
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180,batch="ritualAcceleration")
    public static void realOccultismRitualAcceleration(GameTestHelper h){
        var pos=new BlockPos(8,2,8);var host=collector(h,pos);accelerator(h,host);
        h.runAtTickTime(80,()->{
            var holder=h.getLevel().getRecipeManager().byKey(id("occultism:ritual/craft_fragile_soul_gem")).orElseThrow();
            var recipe=(RitualRecipe)holder.value();recipe.getPentacle().place(h.getLevel(),h.absolutePos(pos),Rotation.NONE);
            h.setBlock(pos,BuiltInRegistries.BLOCK.get(id("occultism:golden_sacrificial_bowl")));
            // Target-air validation correctly removed the pre-placement link while waiting.
            host.vectorConnections().connect(host.vectorConnections().reserve(Direction.EAST),h.absolutePos(pos),Direction.UP);
            var bowl=(GoldenSacrificialBowlBlockEntity)h.getBlockEntity(pos);int index=0;
            for(var ingredient:recipe.getIngredients()){
                var p=pos.offset(-2+index*2,0,0);if(p.equals(pos))p=pos.offset(0,0,2);
                h.setBlock(p,BuiltInRegistries.BLOCK.get(id("occultism:sacrificial_bowl")));
                ((SacrificialBowlBlockEntity)h.getBlockEntity(p)).itemStackHandler.setStackInSlot(0,ingredient.getItems()[0].copyWithCount(1));index++;
            }
            bowl.itemStackHandler.insertItem(0,recipe.getActivationItemStack()[0].copyWithCount(1),false);
            h.assertTrue(bowl.ritualActive,"Real ritual activated");
            h.assertTrue(host.timeLogic().online(),"Ritual acceleration host remains online after native pentacle placement");
            h.assertTrue(org.ae2ts.ae2ts.vector.work.WorkTimeCollection.watched(bowl),"Ritual acceleration subscription live after placement");
            h.assertTrue(!org.ae2ts.ae2ts.vector.work.WorkTimeCollection.participants(bowl,true).isEmpty(),"Ritual paid output participant live");
            h.runAfterDelay(2,()->{
                h.assertTrue(bowl.currentTime>=10||!bowl.ritualActive,"Per-machine clock advances ritual seconds without changing world time, actual="+bowl.currentTime);
                h.assertTrue(amount(host)==0,"Accelerated ritual generates no collected time");h.succeed();
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=400)
    public static void realOccultismRitualAdvancementAndPause(GameTestHelper h){
        var pos=new BlockPos(8,2,8);var host=collector(h,pos);
        h.runAtTickTime(80,()->{
            var holder=h.getLevel().getRecipeManager().byKey(id("occultism:ritual/craft_fragile_soul_gem")).orElseThrow();
            var recipe=(RitualRecipe)holder.value();
            recipe.getPentacle().place(h.getLevel(),h.absolutePos(pos),Rotation.NONE);
            h.setBlock(pos,BuiltInRegistries.BLOCK.get(id("occultism:golden_sacrificial_bowl")));
            host.vectorConnections().connect(host.vectorConnections().reserve(Direction.EAST),h.absolutePos(pos),Direction.UP);
            var bowl=(GoldenSacrificialBowlBlockEntity)h.getBlockEntity(pos);
            int index=0;
            for(var ingredient:recipe.getIngredients()){
                var p=pos.offset(-2+index*2,0,0);if(p.equals(pos))p=pos.offset(0,0,2);
                h.setBlock(p,BuiltInRegistries.BLOCK.get(id("occultism:sacrificial_bowl")));
                ((SacrificialBowlBlockEntity)h.getBlockEntity(p)).itemStackHandler.setStackInSlot(0,ingredient.getItems()[0].copyWithCount(1));index++;
            }
            h.assertTrue(recipe.getPentacle().validate(h.getLevel(),h.absolutePos(pos))!=null,"Real ritual pentacle valid");
            bowl.itemStackHandler.insertItem(0,recipe.getActivationItemStack()[0].copyWithCount(1),false);
            h.assertTrue(bowl.ritualActive,"Real ritual activated with real recipe, ingredients and structure");
            h.assertTrue(host.timeLogic().online(),"Ritual collection host remains online after native pentacle placement");
            h.assertTrue(org.ae2ts.ae2ts.vector.work.WorkTimeCollection.watched(bowl),"Ritual collection subscription live after placement");
            h.assertTrue(!org.ae2ts.ae2ts.vector.work.WorkTimeCollection.participants(bowl,false).isEmpty(),"Ritual collection participant live");
            h.runAfterDelay(45,()->{
                h.assertTrue(bowl.currentTime>0,"Ritual progresses in actual seconds");
                h.assertTrue(amount(host)==bowl.currentTime*20L*500,"Ritual seconds converted into base ticks, observed="+amount(host)+" seconds="+bowl.currentTime);
                long collected=amount(host);
                bowl.stopRitual(false);
                h.runAfterDelay(25,()->{h.assertTrue(amount(host)==collected,"Stopped ritual does not produce idle time");h.succeed();});
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=400)
    public static void realArsApparatusProgressIncludingFinalTick(GameTestHelper h){
        var pos=new BlockPos(5,2,5);h.setBlock(pos,BuiltInRegistries.BLOCK.get(id("ars_nouveau:enchanting_apparatus")));
        h.setBlock(pos.below(),BuiltInRegistries.BLOCK.get(id("ars_nouveau:arcane_core")));
        var pedestal=pos.offset(2,0,0);h.setBlock(pedestal,BuiltInRegistries.BLOCK.get(id("ars_nouveau:arcane_pedestal")));
        ((com.hollingsworth.arsnouveau.common.block.tile.ArcanePedestalTile)h.getBlockEntity(pedestal)).setStack(
                new ItemStack(BuiltInRegistries.ITEM.get(id("ars_nouveau:starbuncle_shards"))));
        var host=collector(h,pos);
        var machine=(com.hollingsworth.arsnouveau.common.block.tile.EnchantingApparatusTile)h.getBlockEntity(pos);
        h.runAtTickTime(80,()->{
            machine.setItem(0,new ItemStack(Items.PAINTING));
            h.assertTrue(machine.isCrafting,"Actual enchanting apparatus accepts painting recipe");
            h.runAfterDelay(230,()->{
                h.assertTrue(!machine.isCrafting,"Apparatus completed");
                h.assertTrue(amount(host)==210*500L,"Released 5.13.5 jar completes at counter >= 210, including completion tick, observed="+amount(host));
                h.succeed();
            });
        });
    }
}
