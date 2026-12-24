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
public final class HyperCardGameTests {
    @GameTest(template="empty",timeoutTicks=180,batch="hyperCrystalLarge")
    public static void crystalRecipeAboveNativeBuffer(GameTestHelper h){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ae2cs:crystal_aggregator")));
        h.runAtTickTime(40,()->{var m=h.getBlockEntity(new BlockPos(2,1,1));((IUpgradeableObject)m).getUpgrades().insertItem(0,ModItem.HYPERSPACETIME_ACCELERATION_CARD.toStack(),false);MachineReflection.call(m,"injectAEPower",80000d,Actionable.MODULATE);
            var in=(appeng.api.inventories.InternalInventory)MachineReflection.call(m,"getInputInv");var out=(appeng.api.inventories.InternalInventory)MachineReflection.call(m,"getOutputInv");
            in.setItemDirect(0,AEItems.MATTER_BALL.stack(32));in.setItemDirect(1,AEItems.FLUIX_PEARL.stack());var tag=net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,ResourceLocation.parse("c:dusts/resonating"));in.setItemDirect(2,new ItemStack(BuiltInRegistries.ITEM.getTag(tag).orElseThrow().iterator().next().value()));
            MachineReflection.call(m,"serverTick");h.assertTrue(out.getStackInSlot(0).is(AEItems.SINGULARITY.asItem()),"320000 AE recipe finishes in 1 tick despite 80000 local buffer");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=180,batch="hyperSchedule")
    public static void liveGridSchedulingAndCardRemoval(GameTestHelper h){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,AEBlocks.INSCRIBER.block());
        h.runAtTickTime(40,()->{var m=(InscriberBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));var inv=m.getInternalInventory();
            m.getUpgrades().insertItem(0,ModItem.HYPERSPACETIME_ACCELERATION_CARD.toStack(),false);inv.setItemDirect(0,AEItems.LOGIC_PROCESSOR_PRESS.stack());inv.setItemDirect(2,new ItemStack(Items.GOLD_INGOT,16));
            h.runAfterDelay(6,()->{h.assertTrue(inv.getStackInSlot(3).getCount()>=5,"Live grid processes one task each world tick: "+inv.getStackInSlot(3));int before=inv.getStackInSlot(3).getCount();m.getUpgrades().clear();
                h.runAfterDelay(5,()->{h.assertTrue(inv.getStackInSlot(3).getCount()==before,"Removing card restores native time");h.succeed();});});
        });
    }
    @GameTest(template="empty",timeoutTicks=180,batch="hyperCrystal")
    public static void remainingCrystalMachinesAndRemoval(GameTestHelper h){
        String[] ids={"ae2cs:crystal_aggregator","ae2cs:circuit_etcher","ae2cs:crystal_growth_chamber","ae2cs:entropy_variation_reaction_chamber"};
        for(int i=0;i<ids.length;i++)h.setBlock(1+i*2,1,1,BuiltInRegistries.BLOCK.get(ResourceLocation.parse(ids[i])));
        h.runAtTickTime(40,()->{
            for(int i=0;i<ids.length;i++){
                var m=h.getBlockEntity(new BlockPos(1+i*2,1,1));((IUpgradeableObject)m).getUpgrades().insertItem(0,ModItem.HYPERSPACETIME_ACCELERATION_CARD.toStack(),false);
                MachineReflection.call(m,"injectAEPower",80000d,Actionable.MODULATE);
                if(i==0){var in=(appeng.api.inventories.InternalInventory)MachineReflection.call(m,"getInputInv");var out=(appeng.api.inventories.InternalInventory)MachineReflection.call(m,"getOutputInv");
                    in.setItemDirect(0,new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2:printed_logic_processor")),32));in.setItemDirect(1,new ItemStack(Items.REDSTONE,32));in.setItemDirect(2,new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2:printed_silicon")),32));MachineReflection.call(m,"serverTick");h.assertTrue(out.getStackInSlot(0).is(AEItems.LOGIC_PROCESSOR.asItem())&&out.getStackInSlot(0).getCount()==32,"Aggregator actual 32 processors in 1 tick");}
                if(i==1){var in=(appeng.api.inventories.InternalInventory)MachineReflection.call(m,"getInputInv");var out=(appeng.api.inventories.InternalInventory)MachineReflection.call(m,"getOutputInv");var recipe=h.getLevel().getRecipeManager().byKey(ResourceLocation.parse("ae2cs:circuit_etcher/logic_processor")).orElseThrow().value();int slot=0;for(Object ing:(java.util.List<?>)MachineReflection.call(recipe,"required")){var ingredient=(net.minecraft.world.item.crafting.Ingredient)MachineReflection.call(ing,"ingredient");in.setItemDirect(slot++,ingredient.getItems()[0].copyWithCount(((Number)MachineReflection.call(ing,"count")).intValue()));}MachineReflection.call(m,"serverTick");h.assertTrue(out.getStackInSlot(0).is(AEItems.LOGIC_PROCESSOR.asItem())&&out.getStackInSlot(0).getCount()==36,"Etcher actual 36 processors in 1 tick");}
                if(i==2){var inv=(appeng.api.inventories.InternalInventory)MachineReflection.call(m,"getInternalInventory");var seed=BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2cs:certus_quartz_seed"));inv.setItemDirect(0,new ItemStack(seed,16));MachineReflection.call(m,"serverTick");h.assertTrue(inv.getStackInSlot(0).is((Item)MachineReflection.call(seed,"getGrowTo"))&&inv.getStackInSlot(0).getCount()==16,"Growth full seed growth with stack retained in 1 tick: "+inv.getStackInSlot(0));}
                if(i==3){var in=(appeng.helpers.externalstorage.GenericStackInv)MachineReflection.call(m,"getInputInv");var out=(appeng.helpers.externalstorage.GenericStackInv)MachineReflection.call(m,"getOutputInv");in.setStack(0,new appeng.api.stacks.GenericStack(appeng.api.stacks.AEItemKey.of(Items.COBBLESTONE),1));MachineReflection.call(m,"serverTick");h.assertTrue(in.getStack(0)==null&&!out.isEmpty(),"Entropy actual heat recipe in 1 tick");}
            }
            var m=h.getBlockEntity(new BlockPos(1,1,1));((IUpgradeableObject)m).getUpgrades().clear();h.assertTrue(!HyperspacetimeCard.installed(m),"Removal immediately disables card");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=180,batch="hyper1")
    public static void optionalMachinesRealRecipeOneCall(GameTestHelper h){
        String[] ids={"extendedae:circuit_cutter","extendedae:crystal_assembler","extendedae_plus:circuit_cutter_plus","extendedae_plus:crystal_assembler_plus","advanced_ae:reaction_chamber","neoecoae:integrated_working_station","ae2lt:lightning_simulation_room","ae2lt:lightning_assembly_chamber","ae2lt:overload_processing_factory","ae2ts:spacetime_assembly_unit","extendedae:ex_inscriber"};
        for(int i=0;i<ids.length;i++){h.setBlock(1+i%4*3,1,1+i/4*3,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2+i%4*3,1,1+i/4*3,BuiltInRegistries.BLOCK.get(ResourceLocation.parse(ids[i])));if(ids[i].startsWith("ae2lt:"))h.setBlock(1+i%4*3,2,1+i/4*3,AEBlocks.DRIVE.block());}
        h.runAtTickTime(65,()->{for(int i=0;i<ids.length;i++){
            String id=ids[i];var m=h.getBlockEntity(new BlockPos(2+i%4*3,1,1+i/4*3));System.out.println("HYPER_RECIPE_CHECK "+id+" "+m.getClass().getName());try{
            if(m instanceof IUpgradeableObject u)u.getUpgrades().insertItem(0,ModItem.HYPERSPACETIME_ACCELERATION_CARD.toStack(),false);
            if(id.equals("extendedae:ex_inscriber")){
                var inv=(appeng.api.inventories.InternalInventory)MachineReflection.call(m,"getIndexInventory",0);inv.setItemDirect(0,AEItems.LOGIC_PROCESSOR_PRESS.stack());inv.setItemDirect(2,new ItemStack(Items.GOLD_INGOT));((appeng.api.networking.ticking.IGridTickable)m).tickingRequest(((appeng.api.networking.IManagedGridNode)MachineReflection.call(m,"getMainNode")).getNode(),1);h.assertTrue(inv.getStackInSlot(3).is(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2:printed_logic_processor"))),"Extended inscriber real thread one call");continue;
            }
            if(id.equals("ae2ts:spacetime_assembly_unit")){var a=(org.ae2ts.ae2ts.assembly.SpacetimeAssemblyBlockEntity)m;a.inventory().insertItem(10,ModItem.HYPERSPACETIME_ACCELERATION_CARD.toStack(),false);a.inventory().setStackInSlot(0,new ItemStack(Items.STICK));org.ae2ts.ae2ts.assembly.SpacetimeAssemblyBlockEntity.tick(h.getLevel(),a.getBlockPos(),a.getBlockState(),a);h.assertTrue(a.inventory().getStackInSlot(9).is(Items.DIAMOND),"Local assembly one call");continue;}
            if(id.startsWith("ae2lt:")){
                var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(new BlockPos(1+i%4*3,2,1+i/4*3));drive.getInternalInventory().setItemDirect(0,org.ae2ts.ae2ts.storage.cosmic.CosmicCellRegistration.ITEM.toStack());
                var inv=(net.neoforged.neoforge.items.IItemHandlerModifiable)MachineReflection.call(m,"getInventory");inv.setStackInSlot(0,new ItemStack(Items.STICK));
                try{var lightning=Class.forName("com.moakiee.ae2lt.me.key.LightningKey").getField("HIGH_VOLTAGE").get(null);var node=(appeng.api.networking.IManagedGridNode)MachineReflection.call(m,"getMainNode");node.getGrid().getStorageService().getInventory().insert((appeng.api.stacks.AEKey)lightning,100,Actionable.MODULATE,appeng.api.networking.security.IActionSource.ofMachine((appeng.api.networking.security.IActionHost)m));}catch(Exception e){throw new RuntimeException(e);}
                long nativeCapacity=((Number)MachineReflection.call(m,"getMachineEnergyCapacity")).longValue();Object energy=MachineReflection.call(m,"getMachineEnergyStorage");MachineReflection.call(energy,"loadStoredEnergy",128000000L);h.assertTrue(((Number)MachineReflection.call(m,"getMachineStoredEnergy")).longValue()==128000000,"High stored FE survives load before card update");MachineReflection.call(energy,"loadStoredEnergy",0L);((org.ae2ts.ae2ts.upgrade.HyperEnergyCapacity)energy).ae2ts$hyperCapacity(true);MachineReflection.call(energy,"receiveEnergy",128000000,false);h.assertTrue(((Number)MachineReflection.call(m,"getMachineStoredEnergy")).longValue()==128000000,"Whole high energy task fits card buffer");
                var logic=org.ae2ts.ae2ts.vector.work.OptionalWorkAdapters.field(m,"logic");((appeng.api.networking.ticking.IGridTickable)logic).tickingRequest(((appeng.api.networking.IManagedGridNode)MachineReflection.call(m,"getMainNode")).getNode(),1);
                h.assertTrue(inv.getStackInSlot(inv.getSlots()-1).is(Items.DIAMOND),"Lightning real recipe one call: "+id);h.assertTrue(inv.getStackInSlot(0).isEmpty(),"Lightning consumes once: "+id);h.assertTrue(((Number)MachineReflection.call(m,"getMachineStoredEnergy")).longValue()==0,"Full high energy cost consumed exactly once");((IUpgradeableObject)m).getUpgrades().clear();((appeng.api.networking.ticking.IGridTickable)logic).tickingRequest(((appeng.api.networking.IManagedGridNode)MachineReflection.call(m,"getMainNode")).getNode(),1);h.assertTrue(((Number)MachineReflection.call(m,"getMachineEnergyCapacity")).longValue()==nativeCapacity,"Native buffer restored after removal: "+id+" capacity="+MachineReflection.call(m,"getMachineEnergyCapacity"));continue;
            }
            appeng.api.inventories.InternalInventory in,out;
            if(id.startsWith("neoecoae:")){in=(appeng.api.inventories.InternalInventory)org.ae2ts.ae2ts.vector.work.OptionalWorkAdapters.field(m,"inputInv");out=(appeng.api.inventories.InternalInventory)org.ae2ts.ae2ts.vector.work.OptionalWorkAdapters.field(m,"outputInv");}
            else if(id.startsWith("extendedae_plus:")){in=(appeng.api.inventories.InternalInventory)org.ae2ts.ae2ts.vector.work.OptionalWorkAdapters.field(m,"input");out=(appeng.api.inventories.InternalInventory)org.ae2ts.ae2ts.vector.work.OptionalWorkAdapters.field(m,"output");}
            else{in=(appeng.api.inventories.InternalInventory)MachineReflection.call(m,"getInput");out=(appeng.api.inventories.InternalInventory)MachineReflection.call(m,"getOutput");}
            if(id.equals("advanced_ae:reaction_chamber")){var fluid=(appeng.helpers.externalstorage.GenericStackInv)org.ae2ts.ae2ts.vector.work.OptionalWorkAdapters.field(m,"fluidInv");fluid.setStack(1,new appeng.api.stacks.GenericStack(appeng.api.stacks.AEFluidKey.of(net.minecraft.world.level.material.Fluids.WATER),1000));}
            in.setItemDirect(0,new ItemStack(Items.STICK));((appeng.api.networking.ticking.IGridTickable)m).tickingRequest(((appeng.api.networking.IManagedGridNode)MachineReflection.call(m,"getMainNode")).getNode(),1);
            h.assertTrue(out.getStackInSlot(0).is(Items.DIAMOND),"Real one-call recipe: "+id);h.assertTrue(in.getStackInSlot(0).isEmpty(),"Consumes one real input: "+id);
            }catch(Throwable failure){failure.printStackTrace();throw failure;}
        }h.succeed();});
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
    @GameTest(template="empty",timeoutTicks=180,batch="hyper3")
    public static void allMachinesLoadAndSingleUpgradeLimit(GameTestHelper h){
        int i=0;var machines=new ArrayList<net.minecraft.world.level.block.entity.BlockEntity>();
        for(String id:HyperspacetimeCard.MACHINES){var key=ResourceLocation.parse(id);h.assertTrue(BuiltInRegistries.BLOCK.containsKey(key),"Installed machine exists: "+id);var p=new BlockPos(1+i%6,1,1+i/6);h.setBlock(p,BuiltInRegistries.BLOCK.get(key));machines.add(h.getBlockEntity(p));i++;}
        h.runAtTickTime(40,()->{for(var m:machines){h.assertTrue(m!=null,"Machine created");String id=BuiltInRegistries.BLOCK.getKey(m.getBlockState().getBlock()).toString();
            h.assertTrue(Upgrades.getMaxInstallable(ModItem.HYPERSPACETIME_ACCELERATION_CARD.get(),m.getBlockState().getBlock())==1,"Registered one card: "+id);
            if(m instanceof IUpgradeableObject u){var inv=u.getUpgrades();h.assertTrue(inv.insertItem(0,ModItem.HYPERSPACETIME_ACCELERATION_CARD.toStack(),false).isEmpty(),"First card accepted "+id);h.assertTrue(!inv.insertItem(1,ModItem.HYPERSPACETIME_ACCELERATION_CARD.toStack(),false).isEmpty(),"Second card rejected "+id);h.assertTrue(inv.getInstalledUpgrades(ModItem.HYPERSPACETIME_ACCELERATION_CARD.get())==1,"Count one "+id);}
            else{var inv=(net.neoforged.neoforge.items.ItemStackHandler)MachineReflection.call(m,"inventory");int first=id.contains("assembly")?10:2;h.assertTrue(inv.insertItem(first,ModItem.HYPERSPACETIME_ACCELERATION_CARD.toStack(),false).isEmpty(),"Local first card");h.assertTrue(!inv.insertItem(first+1,ModItem.HYPERSPACETIME_ACCELERATION_CARD.toStack(),false).isEmpty(),"Local duplicate rejected");}
        }h.succeed();});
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
    @GameTest(template="empty",timeoutTicks=180,batch="hyper5")
    public static void crystalPulverizerOneTickEnergyAndBlockedOutput(GameTestHelper h){
        var key=ResourceLocation.parse("ae2cs:crystal_pulverizer");h.setBlock(1,1,1,BuiltInRegistries.BLOCK.get(key));
        h.runAtTickTime(40,()->{var m=h.getBlockEntity(new BlockPos(1,1,1));var u=(IUpgradeableObject)m;u.getUpgrades().insertItem(0,ModItem.HYPERSPACETIME_ACCELERATION_CARD.toStack(),false);
            var in=(appeng.api.inventories.InternalInventory)MachineReflection.call(m,"getInputInv");var out=(appeng.api.inventories.InternalInventory)MachineReflection.call(m,"getOutputInv");
            in.setItemDirect(0,AEItems.CERTUS_QUARTZ_CRYSTAL.stack());MachineReflection.call(m,"serverTick");h.assertTrue(out.isEmpty()&&in.getStackInSlot(0).getCount()==1,"Unpowered card does nothing");
            MachineReflection.call(m,"injectAEPower",80000d,Actionable.MODULATE);MachineReflection.call(m,"serverTick");h.assertTrue(out.getStackInSlot(0).is(AEItems.CERTUS_QUARTZ_DUST.asItem()),"Crystal recipe completes in one tick");h.assertTrue(in.isEmpty(),"Exactly one input consumed");
            in.setItemDirect(0,AEItems.CERTUS_QUARTZ_CRYSTAL.stack());for(int j=0;j<out.size();j++)out.setItemDirect(j,new ItemStack(Items.COBBLESTONE,64));MachineReflection.call(m,"serverTick");h.assertTrue(in.getStackInSlot(0).getCount()==1,"Blocked output preserves input");h.succeed();});
    }
}
