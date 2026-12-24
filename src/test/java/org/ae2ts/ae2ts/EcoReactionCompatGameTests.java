package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.config.*;
import appeng.api.inventories.InternalInventory;
import appeng.api.networking.*;
import appeng.api.networking.ticking.IGridTickable;
import appeng.api.upgrades.IUpgradeableObject;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.MachineReflection;
import org.ae2ts.ae2ts.upgrade.HyperspacetimeCard;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class EcoReactionCompatGameTests {
    @GameTest(template="empty",timeoutTicks=160)
    public static void realEcoAndAdvancedReactionCardBoundaries(GameTestHelper h){
        String[] ids={"neoecoae:integrated_working_station","advanced_ae:reaction_chamber"};
        for(int i=0;i<2;i++){
            h.setBlock(1,1,1+i*3,AEBlocks.CREATIVE_ENERGY_CELL.block());
            h.setBlock(2,1,1+i*3,BuiltInRegistries.BLOCK.get(ResourceLocation.parse(ids[i])));
        }
        h.runAtTickTime(60,()->{
            for(int i=0;i<2;i++){
                var m=h.getBlockEntity(new BlockPos(2,1,1+i*3));var eco=i==0;
                var managed=(IManagedGridNode)MachineReflection.call(m,"getMainNode");
                h.assertTrue(managed.isActive(),"Actual powered grid active "+ids[i]);
                var upgrades=((IUpgradeableObject)m).getUpgrades();
                var input=(InternalInventory)(eco?MachineReflection.get(m,"inputInv"):MachineReflection.call(m,"getInput"));
                var output=(InternalInventory)(eco?MachineReflection.get(m,"outputInv"):MachineReflection.call(m,"getOutput"));
                if(!eco){var fluid=(appeng.helpers.externalstorage.GenericStackInv)MachineReflection.get(m,"fluidInv");fluid.setStack(1,new appeng.api.stacks.GenericStack(appeng.api.stacks.AEFluidKey.of(net.minecraft.world.level.material.Fluids.WATER),4000));}
                MachineReflection.call(m,"injectAEPower",10000d,Actionable.MODULATE);
                input.setItemDirect(0,new ItemStack(Items.STICK));
                ((IGridTickable)m).tickingRequest(managed.getNode(),1);
                h.assertTrue(output.getStackInSlot(0).isEmpty()&&input.getStackInSlot(0).is(Items.STICK),"Without hyper card native duration remains "+ids[i]);
                h.assertTrue(upgrades.insertItem(0,ModItem.HYPERSPACETIME_ACCELERATION_CARD.toStack(),false).isEmpty()&&HyperspacetimeCard.installed(m),"Real card accepted "+ids[i]);
                ((IGridTickable)m).tickingRequest(managed.getNode(),1);
                h.assertTrue(output.getStackInSlot(0).is(Items.DIAMOND)&&output.getStackInSlot(0).getCount()==1&&input.getStackInSlot(0).isEmpty(),"Real recipe finishes exactly once with card "+ids[i]);
                double after=((Number)MachineReflection.call(m,"extractAEPower",10000d,Actionable.SIMULATE,PowerMultiplier.ONE)).doubleValue();
                h.assertTrue(Math.abs(after-8000)<0.1,"One recipe charges exactly 2000 AE "+ids[i]+": "+after);
                output.setItemDirect(0,new ItemStack(Items.COBBLESTONE,64));input.setItemDirect(0,new ItemStack(Items.STICK));
                ((IGridTickable)m).tickingRequest(managed.getNode(),1);
                double blocked=((Number)MachineReflection.call(m,"extractAEPower",10000d,Actionable.SIMULATE,PowerMultiplier.ONE)).doubleValue();
                h.assertTrue(input.getStackInSlot(0).getCount()==1&&Math.abs(after-blocked)<0.1,"Blocked output keeps input and energy "+ids[i]);
                output.setItemDirect(0,ItemStack.EMPTY);upgrades.clear();
                ((IGridTickable)m).tickingRequest(managed.getNode(),1);
                h.assertTrue(output.getStackInSlot(0).isEmpty()&&input.getStackInSlot(0).is(Items.STICK),"Removing card restores native delay "+ids[i]);
                upgrades.insertItem(0,ModItem.HYPERSPACETIME_ACCELERATION_CARD.toStack(),false);
                var saved=m.saveWithoutMetadata(h.getLevel().registryAccess());m.loadWithComponents(saved,h.getLevel().registryAccess());
                h.assertTrue(HyperspacetimeCard.installed(m),"Card survives real machine save load "+ids[i]);
                ((IGridTickable)m).tickingRequest(managed.getNode(),1);
                h.assertTrue(output.getStackInSlot(0).is(Items.DIAMOND)&&input.getStackInSlot(0).isEmpty(),"Saved partial recipe finishes once after card restored "+ids[i]);
                output.setItemDirect(0,ItemStack.EMPTY);input.setItemDirect(0,new ItemStack(Items.STICK));
                managed.destroy();MachineReflection.call(m,"extractAEPower",1000000d,Actionable.MODULATE,PowerMultiplier.ONE);
                ((IGridTickable)m).tickingRequest(null,1);
                h.assertTrue(output.getStackInSlot(0).isEmpty()&&input.getStackInSlot(0).getCount()==1,"Card never crafts without energy "+ids[i]);
            }
            h.succeed();
        });
    }
}
