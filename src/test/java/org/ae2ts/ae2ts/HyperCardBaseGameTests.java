package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.upgrades.*;
import appeng.core.definitions.*;
import appeng.blockentity.misc.InscriberBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.upgrade.HyperspacetimeCard;
import org.ae2ts.ae2ts.crafting.MachineReflection;
import java.util.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class HyperCardBaseGameTests {
    @GameTest(template="empty",timeoutTicks=180,batch="hyperSchedule")
    public static void liveGridSchedulingAndCardRemoval(GameTestHelper h){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,AEBlocks.INSCRIBER.block());
        h.runAtTickTime(40,()->{var m=(InscriberBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));var inv=m.getInternalInventory();
            m.getUpgrades().insertItem(0,ModItem.HYPERSPACETIME_ACCELERATION_CARD.toStack(),false);inv.setItemDirect(0,AEItems.LOGIC_PROCESSOR_PRESS.stack());inv.setItemDirect(2,new ItemStack(Items.GOLD_INGOT,16));
            h.runAfterDelay(6,()->{h.assertTrue(inv.getStackInSlot(3).getCount()>=5,"Live grid processes one task each world tick: "+inv.getStackInSlot(3));int before=inv.getStackInSlot(3).getCount();m.getUpgrades().clear();
                h.runAfterDelay(5,()->{h.assertTrue(inv.getStackInSlot(3).getCount()==before,"Removing card restores native time");h.succeed();});});
        });
    }
    @GameTest(template="empty",timeoutTicks=180,batch="hyper2")
    public static void localMachinesOneTickAndBlockedOutput(GameTestHelper h){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,org.ae2ts.ae2ts.injector.TimeInjectorRegistration.BLOCK.get());
        h.setBlock(1,1,3,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,3,org.ae2ts.ae2ts.engraver.TimeEngraverRegistration.BLOCK.get());
        h.runAtTickTime(50,()->{
            var injector=(org.ae2ts.ae2ts.injector.TimeInjectorBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));var engraver=(org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity)h.getBlockEntity(new BlockPos(2,1,3));
            injector.inventory().insertItem(2,ModItem.HYPERSPACETIME_ACCELERATION_CARD.toStack(),false);injector.inventory().setStackInSlot(0,ModItem.FIXED_TIME_CIRCUIT.toStack());org.ae2ts.ae2ts.injector.TimeInjectorBlockEntity.tick(h.getLevel(),injector.getBlockPos(),injector.getBlockState(),injector);
            h.assertTrue(injector.inventory().getStackInSlot(1).is(ModItem.TIME_INFUSED_CIRCUIT.get()),"Injector actual recipe completes one tick");
            engraver.inventory().insertItem(2,ModItem.HYPERSPACETIME_ACCELERATION_CARD.toStack(),false);engraver.inventory().setStackInSlot(0,new ItemStack(Items.GOLD_BLOCK));org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity.tick(h.getLevel(),engraver.getBlockPos(),engraver.getBlockState(),engraver);
            h.assertTrue(engraver.inventory().getStackInSlot(1).is(AEItems.LOGIC_PROCESSOR.asItem())&&engraver.inventory().getStackInSlot(1).getCount()==9,"Engraver actual nine outputs one tick");
            injector.inventory().setStackInSlot(1,new ItemStack(Items.COBBLESTONE,64));injector.inventory().setStackInSlot(0,ModItem.FIXED_TIME_CIRCUIT.toStack());org.ae2ts.ae2ts.injector.TimeInjectorBlockEntity.tick(h.getLevel(),injector.getBlockPos(),injector.getBlockState(),injector);h.assertTrue(injector.inventory().getStackInSlot(0).getCount()==1,"Local blocked output preserves input");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=180,batch="hyper4")
    public static void inscriberCompletesOneCallAndNoPowerDoesNotConsume(GameTestHelper h){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,AEBlocks.INSCRIBER.block());
        h.runAtTickTime(40,()->{var m=(InscriberBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));m.getUpgrades().insertItem(0,ModItem.HYPERSPACETIME_ACCELERATION_CARD.toStack(),false);
            var inv=m.getInternalInventory();inv.setItemDirect(0,AEItems.LOGIC_PROCESSOR_PRESS.stack());inv.setItemDirect(2,new ItemStack(Items.GOLD_INGOT));
            m.tickingRequest(m.getMainNode().getNode(),1);
            h.assertTrue(inv.getStackInSlot(3).is(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2:printed_logic_processor"))),"Real inscriber output in one call");h.assertTrue(inv.getStackInSlot(2).isEmpty()&&inv.getStackInSlot(0).is(AEItems.LOGIC_PROCESSOR_PRESS.asItem()),"One input consumed template retained");
            inv.setItemDirect(2,new ItemStack(Items.GOLD_INGOT));MachineReflection.set(m,"finalStep",8);m.setSmash(true);m.tickingRequest(m.getMainNode().getNode(),1);
            h.assertTrue(inv.getStackInSlot(2).getCount()==1&&inv.getStackInSlot(3).getCount()==1,"Installing during completed press animation cannot craft twice");
            var saved=m.saveWithFullMetadata(h.getLevel().registryAccess());m.getUpgrades().clear();m.loadWithComponents(saved,h.getLevel().registryAccess());h.assertTrue(HyperspacetimeCard.installed(m),"Card persists through machine NBT");
            m.getMainNode().destroy();m.extractAEPower(999999,Actionable.MODULATE,appeng.api.config.PowerMultiplier.ONE);
            inv.setItemDirect(3,ItemStack.EMPTY);inv.setItemDirect(2,new ItemStack(Items.GOLD_INGOT));m.tickingRequest(null,1);
            h.assertTrue(inv.getStackInSlot(2).getCount()==1&&inv.getStackInSlot(3).isEmpty(),"No power cannot consume or output");h.succeed();});
    }
}
