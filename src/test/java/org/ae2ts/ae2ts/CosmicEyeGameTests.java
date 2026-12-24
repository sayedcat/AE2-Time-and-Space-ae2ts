package org.ae2ts.ae2ts;

import Item.ModItem;

import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class CosmicEyeGameTests {
    @GameTest(template="empty",timeoutTicks=120)
    public static void assemblyRecipeExactMaterialsCostsAndSave(GameTestHelper h){
        var level=h.getLevel();var pos=new BlockPos(2,1,2);
        h.setBlock(pos,org.ae2ts.ae2ts.assembly.SpacetimeAssemblyRegistration.BLOCK.get());
        h.setBlock(1,1,2,appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block());
        var be=(org.ae2ts.ae2ts.assembly.SpacetimeAssemblyBlockEntity)h.getBlockEntity(pos);
        var id=net.minecraft.resources.ResourceLocation.parse("ae2ts:progression/hyperspacetime_cosmic_eye");
        var recipe=(org.ae2ts.ae2ts.machine.BatchRecipe)level.getRecipeManager().byKey(id).orElseThrow().value();
        h.assertTrue(recipe.machine().equals("assembly")&&recipe.inputs().size()==4&&recipe.ticks()==1280&&recipe.energy()==10485760&&recipe.time()==128000&&recipe.result().is(CosmicEyeRegistration.ITEM.get())&&recipe.result().getCount()==1,"Exact recipe stage, output, duration and costs");
        String[] names={"ae2ts:time_constraint_cube","ae2ts:space_constraint_cube","ae2:spatial_cell_component_128","ae2ts:time_storage_cell_256k"};int[] counts={512,512,128,17};
        for(int i=0;i<4;i++){var input=recipe.inputs().get(i);h.assertTrue(input.count()==counts[i]&&net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(input.ingredient().getItems()[0].getItem()).toString().equals(names[i]),"Exact material "+names[i]);}
        h.assertTrue(org.ae2ts.ae2ts.machine.TierRecipeCatalog.find(level,id).tier()==3,"Assembly tier inherited by higher machines");
        h.runAtTickTime(60,()->{
            var time=new org.ae2ts.ae2ts.storage.TimeStorageCellInventory(ModItem.TIME_STORAGE_CELL_1K.toStack(),null);
            time.insert(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE,127999,appeng.api.config.Actionable.MODULATE,appeng.api.networking.security.IActionSource.empty());
            be.mainNode().getGrid().getStorageService().addGlobalStorageProvider(m->m.mount(time));
            var energy=new net.minecraft.nbt.CompoundTag();energy.putDouble("StoredEnergyFE",100000000);be.energyBuffer().load(energy);
            for(int i=0;i<4;i++)be.inventory().setStackInSlot(i,recipe.inputs().get(i).ingredient().getItems()[0].copyWithCount(counts[i]));
            for(int i=0;i<640;i++)org.ae2ts.ae2ts.assembly.SpacetimeAssemblyBlockEntity.tick(level,be.getBlockPos(),be.getBlockState(),be);
            var saved=be.saveWithoutMetadata(level.registryAccess());be.loadWithComponents(saved,level.registryAccess());
            for(int i=0;i<639;i++)org.ae2ts.ae2ts.assembly.SpacetimeAssemblyBlockEntity.tick(level,be.getBlockPos(),be.getBlockState(),be);
            h.assertTrue(be.inventory().getStackInSlot(9).isEmpty()&&be.data.get(7)==1279,"No early output, progress survives save");
            org.ae2ts.ae2ts.assembly.SpacetimeAssemblyBlockEntity.tick(level,be.getBlockPos(),be.getBlockState(),be);
            h.assertTrue(be.inventory().getStackInSlot(9).isEmpty()&&time.amountMilliBuckets().longValueExact()==127999,"Short one time unit refuses partial payment");
            time.insert(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE,1,appeng.api.config.Actionable.MODULATE,appeng.api.networking.security.IActionSource.empty());
            org.ae2ts.ae2ts.assembly.SpacetimeAssemblyBlockEntity.tick(level,be.getBlockPos(),be.getBlockState(),be);
            h.assertTrue(be.inventory().getStackInSlot(9).is(CosmicEyeRegistration.ITEM.get())&&be.inventory().getStackInSlot(9).getCount()==1&&time.amountMilliBuckets().signum()==0,"One eye for exact materials and 128B");
            for(int i=0;i<4;i++)h.assertTrue(be.inventory().getStackInSlot(i).isEmpty(),"No leftover recipe materials");
            h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=60)
    public static void staticCubePlacementFacingHarvestAndCreativeEntry(GameTestHelper h){
        var block=CosmicEyeRegistration.BLOCK.get();var item=CosmicEyeRegistration.ITEM.get();var pos=new BlockPos(2,1,2);
        h.assertTrue(Block.byItem(item)==block&&item.getDefaultInstance().getMaxStackSize()==64,"Registered placeable item, ordinary stack");
        var player=GameTestPlayers.create(h);
        try{
            player.setPos(h.absolutePos(pos).getCenter());
            for(var facing:Direction.Plane.HORIZONTAL){
                player.setYRot(facing.toYRot());player.setXRot(0);var context=new net.minecraft.world.item.context.BlockPlaceContext(player,net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(item),new net.minecraft.world.phys.BlockHitResult(h.absolutePos(pos).getCenter(),Direction.UP,h.absolutePos(pos).below(),false));
                var state=block.getStateForPlacement(context);h.assertTrue(state.getValue(CosmicEyeBlock.FACING)==facing.getOpposite(),"Eye faces placer "+facing);
                h.setBlock(pos,state);h.assertTrue(h.getLevel().getBlockEntity(h.absolutePos(pos)) instanceof org.ae2ts.ae2ts.cosmiceye.CosmicEyeBlockEntity,"Registered network core entity");
                h.assertTrue(Block.isShapeFullBlock(state.getShape(h.getLevel(),h.absolutePos(pos)))&&Block.isShapeFullBlock(state.getCollisionShape(h.getLevel(),h.absolutePos(pos))),"Full cube selection and collision");
                h.assertTrue(state.rotate(Rotation.CLOCKWISE_90).getValue(CosmicEyeBlock.FACING)==facing.getOpposite().getClockWise(),"Structure rotation");
                h.assertTrue(new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(state)&&!new ItemStack(Items.STONE_PICKAXE).isCorrectToolForDrops(state),"Iron pickaxe harvest");
                var drops=Block.getDrops(state,h.getLevel(),h.absolutePos(pos),null,null,new ItemStack(Items.IRON_PICKAXE));h.assertTrue(drops.size()==1&&drops.getFirst().is(item)&&drops.getFirst().getCount()==1,"Drops one self");
            }
            var tab=Ae2ts.EXAMPLE_TAB.get();tab.buildContents(new net.minecraft.world.item.CreativeModeTab.ItemDisplayParameters(net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS,true,h.getLevel().registryAccess()));
            h.assertTrue(tab.getDisplayItems().stream().filter(s->s.is(item)).count()==1,"One creative entry");
        }finally{h.getLevel().getServer().getPlayerList().remove(player);}
        h.succeed();
    }
}
