package org.ae2ts.ae2ts;

import Item.ModItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.storage.ServerLevelData;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.assembly.SpacetimeAssemblyRegistration;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.lens.*;
import org.ae2ts.ae2ts.machine.BatchRecipe;

@GameTestHolder("ae2ts_molecular") @PrefixGameTestTemplate(false)
public class LaserAssemblySequenceGameTests {
    @GameTest(template="empty",timeoutTicks=80)
    public static void twoYellowExposuresWithContinuity(GameTestHelper h) {
        var l=h.getLevel();var origin=h.absolutePos(new BlockPos(8,12,8));
        for(var c:LaserProcessingCenterStructure.cells(4))l.setBlock(origin.offset(c.pos()),c.state(),3);
        SpectrumNetwork.refresh(l);
        var item=new ItemEntity(l,0,0,0,ModItem.CHIP_SUBSTRATE.toStack());
        var clock=(ServerLevelData)l.getLevelData();
        long initial=l.getGameTime();
        h.assertTrue(LaserAssemblySequence.STEPS.size()==2 && LaserAssemblySequence.TOTAL_TICKS==40,"Two 20-tick passes");
        try {
            for(int index=0;index<2;index++){
                var belt=origin.offset(index+1,1,1);
                item.setPos(belt.getX()+.5,belt.getY()+1.8/14.,belt.getZ()+.5);
                var laser=(LaserReceiverEntity)l.getBlockEntity(belt.above());
                var step=LaserAssemblySequence.STEPS.get(index);
                h.assertTrue(step.color()==1 && step.strength()==4 && step.ticks()==20 && step.energy().equals("28"),"Yellow 700, S4, 28 J");
                for(var bad:new SpectrumNetwork.Combined[]{new SpectrumNetwork.Combined(0,4),new SpectrumNetwork.Combined(1,5),new SpectrumNetwork.Combined(1,3)}) {
                    laser.received(bad);
                    clock.setGameTime(l.getGameTime()+1);
                    h.assertTrue(LaserConveyorProcessing.hold(item,belt) && laser.processingProgress==0,"Wrong input holds the substrate without progress");
                    h.assertTrue(LaserConveyorProcessing.awaitingExposure(item,belt),"Wrong light still blocks early collection");
                }
                laser.received(new SpectrumNetwork.Combined(1,4));
                clock.setGameTime(l.getGameTime()+1);
                LaserConveyorProcessing.hold(item,belt);LaserConveyorProcessing.hold(item,belt);
                h.assertTrue(laser.processingProgress==1,"Same tick counts once");
                clock.setGameTime(l.getGameTime()+2);
                LaserConveyorProcessing.hold(item,belt);
                h.assertTrue(laser.processingProgress==1,"Gap resets partial progress");
                laser.received(new SpectrumNetwork.Combined(1,3));
                clock.setGameTime(l.getGameTime()+1);
                h.assertTrue(LaserConveyorProcessing.hold(item,belt) && laser.processingProgress==0,"Mismatch clears progress and waits");
                laser.received(new SpectrumNetwork.Combined(1,4));
                for(int t=1;t<=20;t++){
                    clock.setGameTime(l.getGameTime()+1);
                    h.assertTrue(LaserConveyorProcessing.hold(item,belt),"Hold for entire exposure");
                    h.assertTrue(laser.processingProgress==t && laser.processingStep==index && laser.processingColor==1,"Animation follows actual step");
                    if(t<20)h.assertTrue(item.getItem().is(ModItem.CHIP_SUBSTRATE.get()),"No early product");
                }
                h.assertFalse(LaserConveyorProcessing.hold(item,belt),"No repeated exposure at the same station");
                if(index==0){
                    var tag=item.getItem().getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
                    h.assertTrue(item.getItem().is(ModItem.CHIP_SUBSTRATE.get()) && tag.getInt("MechanicalChipLaserStep")==1,"First exposure saved on substrate");
                    var saved=(net.minecraft.nbt.CompoundTag)item.getItem().save(l.registryAccess());
                    item=new ItemEntity(l,0,0,0,ItemStack.parseOptional(l.registryAccess(),saved));
                }
            }
            h.assertTrue(ItemStack.matches(item.getItem(),ModItem.MECHANICAL_CHIP.toStack()) && ConveyorTransport.count(item)==1,
                    "One clean, stackable mechanical chip");
        }finally{clock.setGameTime(initial);}
        h.succeed();
    }

    @GameTest(template="empty")
    public static void lightLossReleasesWithoutCompletingStep(GameTestHelper h) {
        var level=h.getLevel();
        var origin=h.absolutePos(new BlockPos(8,32,8));
        for(var cell:LaserProcessingCenterStructure.cells(4))level.setBlock(origin.offset(cell.pos()),cell.state(),3);
        var belt=origin.offset(1,1,1);
        var laser=(LaserReceiverEntity)level.getBlockEntity(belt.above());
        var next=(LaserReceiverEntity)level.getBlockEntity(belt.east().above());
        var item=new ItemEntity(level,belt.getX()+.5,belt.getY()+1.8/14.,belt.getZ()+.5,ModItem.CHIP_SUBSTRATE.toStack());
        SpectrumNetwork.refresh(level);
        var yellow=new SpectrumNetwork.Combined(1,4);
        laser.received(yellow);
        h.assertTrue(LaserConveyorProcessing.hold(item,belt) && laser.processingProgress==1,"Exposure starts");
        laser.received(null);
        h.assertFalse(LaserConveyorProcessing.awaitingExposure(item,belt),"Output may collect after light loss");
        ConveyorTransport.move(item);
        ConveyorTransport.holdQueue(item);
        h.assertTrue(item.getDeltaMovement().x>0 && laser.processingProgress==0,"Loss releases immediately and stops the scan");
        h.assertTrue(ItemStack.matches(item.getItem(),ModItem.CHIP_SUBSTRATE.toStack()),"Skipped step is not credited");
        laser.received(yellow);
        h.assertFalse(LaserConveyorProcessing.hold(item,belt),"Relighting cannot capture the same visit");
        next.received(yellow);
        item.setPos(item.getX()+1,item.getY(),item.getZ());
        h.assertTrue(LaserConveyorProcessing.hold(item,belt.east()) && next.processingStep==0 && next.processingProgress==1,
                "The next lit station starts the unfinished step from scratch");
        h.succeed();
    }

    @GameTest(template="empty")
    public static void assemblyUnitRemainsObtainable(GameTestHelper h) {
        var l=h.getLevel();var recipes=l.getRecipeManager();
        var e21=recipes.byKey(ResourceLocation.parse("ae2ts:progression/e21")).orElseThrow().value();
        h.assertTrue(e21 instanceof BatchRecipe r && r.machine().equals("engraver") && r.inputs().size()==6
                && r.inputs().get(1).count()==16 && r.inputs().get(1).ingredient().test(ModItem.MECHANICAL_CHIP.toStack())
                && r.inputs().stream().noneMatch(i->i.ingredient().test(appeng.core.definitions.AEBlocks.PATTERN_PROVIDER.stack()))
                && r.ticks()==1280 && r.energy()==1310720 && r.time()==0
                && ItemStack.matches(r.result(),SpacetimeAssemblyRegistration.ITEM.toStack()),"Engraver consumes 16 mechanical chips in place of the provider");
        var old=ModItem.UNFINISHED_SPACETIME_ASSEMBLY.toStack();
        CustomData.update(DataComponents.CUSTOM_DATA,old,t->t.putInt("AssemblyLaserStep",4));
        h.assertTrue(recipes.byKey(ResourceLocation.parse("ae2ts:finish_legacy_spacetime_assembly")).isEmpty(),"Legacy recipe removed");
        var input=CraftingInput.of(1,1,java.util.List.of(old));
        h.assertTrue(recipes.getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING,input,l).isEmpty(),
                "No crafting shortcut from a legacy workpiece");
        h.succeed();
    }
}
