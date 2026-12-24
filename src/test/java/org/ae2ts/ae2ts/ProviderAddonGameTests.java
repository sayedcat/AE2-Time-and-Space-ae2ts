package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.GridHelper;
import appeng.api.networking.security.IActionHost;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.provider.*;
import java.util.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ProviderAddonGameTests {
    private static final BlockPos PROVIDER=new BlockPos(2,1,1), MACHINE=new BlockPos(4,1,1);
    @GameTest(template="empty",timeoutTicks=220) public static void ae2_inscriber_base(GameTestHelper h){audit(h,"ae2:inscriber",false);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2_inscriber_extended(GameTestHelper h){audit(h,"ae2:inscriber",true);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2_charger_base(GameTestHelper h){audit(h,"ae2:charger",false);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2_charger_extended(GameTestHelper h){audit(h,"ae2:charger",true);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2_molecular_assembler_base(GameTestHelper h){audit(h,"ae2:molecular_assembler",false);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2_molecular_assembler_extended(GameTestHelper h){audit(h,"ae2:molecular_assembler",true);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2ts_time_injector_base(GameTestHelper h){audit(h,"ae2ts:time_injector",false);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2ts_time_injector_extended(GameTestHelper h){audit(h,"ae2ts:time_injector",true);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2ts_time_engraver_base(GameTestHelper h){audit(h,"ae2ts:time_engraver",false);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2ts_time_engraver_extended(GameTestHelper h){audit(h,"ae2ts:time_engraver",true);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2ts_spacetime_assembly_unit_base(GameTestHelper h){audit(h,"ae2ts:spacetime_assembly_unit",false);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2ts_spacetime_assembly_unit_extended(GameTestHelper h){audit(h,"ae2ts:spacetime_assembly_unit",true);}
    @GameTest(template="empty",timeoutTicks=220) public static void extendedae_ex_inscriber_base(GameTestHelper h){audit(h,"extendedae:ex_inscriber",false);}
    @GameTest(template="empty",timeoutTicks=220) public static void extendedae_ex_inscriber_extended(GameTestHelper h){audit(h,"extendedae:ex_inscriber",true);}
    @GameTest(template="empty",timeoutTicks=220) public static void extendedae_ex_charger_base(GameTestHelper h){audit(h,"extendedae:ex_charger",false);}
    @GameTest(template="empty",timeoutTicks=220) public static void extendedae_ex_charger_extended(GameTestHelper h){audit(h,"extendedae:ex_charger",true);}
    @GameTest(template="empty",timeoutTicks=220) public static void extendedae_ex_molecular_assembler_base(GameTestHelper h){audit(h,"extendedae:ex_molecular_assembler",false);}
    @GameTest(template="empty",timeoutTicks=220) public static void extendedae_ex_molecular_assembler_extended(GameTestHelper h){audit(h,"extendedae:ex_molecular_assembler",true);}
    @GameTest(template="empty",timeoutTicks=220) public static void extendedae_crystal_assembler_base(GameTestHelper h){audit(h,"extendedae:crystal_assembler",false);}
    @GameTest(template="empty",timeoutTicks=220) public static void extendedae_crystal_assembler_extended(GameTestHelper h){audit(h,"extendedae:crystal_assembler",true);}
    @GameTest(template="empty",timeoutTicks=220) public static void extendedae_circuit_cutter_base(GameTestHelper h){audit(h,"extendedae:circuit_cutter",false);}
    @GameTest(template="empty",timeoutTicks=220) public static void extendedae_circuit_cutter_extended(GameTestHelper h){audit(h,"extendedae:circuit_cutter",true);}
    @GameTest(template="empty",timeoutTicks=220) public static void extendedae_crystal_fixer_base(GameTestHelper h){audit(h,"extendedae:crystal_fixer",false);}
    @GameTest(template="empty",timeoutTicks=220) public static void extendedae_crystal_fixer_extended(GameTestHelper h){audit(h,"extendedae:crystal_fixer",true);}
    @GameTest(template="empty",timeoutTicks=220) public static void extendedae_caner_base(GameTestHelper h){audit(h,"extendedae:caner",false);}
    @GameTest(template="empty",timeoutTicks=220) public static void extendedae_caner_extended(GameTestHelper h){audit(h,"extendedae:caner",true);}
    @GameTest(template="empty",timeoutTicks=220) public static void advanced_ae_reaction_chamber_base(GameTestHelper h){audit(h,"advanced_ae:reaction_chamber",false);}
    @GameTest(template="empty",timeoutTicks=220) public static void advanced_ae_reaction_chamber_extended(GameTestHelper h){audit(h,"advanced_ae:reaction_chamber",true);}
    @GameTest(template="empty",timeoutTicks=220) public static void advanced_ae_quantum_crafter_base(GameTestHelper h){audit(h,"advanced_ae:quantum_crafter",false);}
    @GameTest(template="empty",timeoutTicks=220) public static void advanced_ae_quantum_crafter_extended(GameTestHelper h){audit(h,"advanced_ae:quantum_crafter",true);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2cs_crystal_aggregator_base(GameTestHelper h){audit(h,"ae2cs:crystal_aggregator",false);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2cs_crystal_aggregator_extended(GameTestHelper h){audit(h,"ae2cs:crystal_aggregator",true);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2cs_circuit_etcher_base(GameTestHelper h){audit(h,"ae2cs:circuit_etcher",false);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2cs_circuit_etcher_extended(GameTestHelper h){audit(h,"ae2cs:circuit_etcher",true);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2cs_crystal_pulverizer_base(GameTestHelper h){audit(h,"ae2cs:crystal_pulverizer",false);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2cs_crystal_pulverizer_extended(GameTestHelper h){audit(h,"ae2cs:crystal_pulverizer",true);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2cs_crystal_growth_chamber_base(GameTestHelper h){audit(h,"ae2cs:crystal_growth_chamber",false);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2cs_crystal_growth_chamber_extended(GameTestHelper h){audit(h,"ae2cs:crystal_growth_chamber",true);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2cs_quartz_grindstone_base(GameTestHelper h){audit(h,"ae2cs:quartz_grindstone",false);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2cs_quartz_grindstone_extended(GameTestHelper h){audit(h,"ae2cs:quartz_grindstone",true);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2cs_entropy_variation_reaction_chamber_base(GameTestHelper h){audit(h,"ae2cs:entropy_variation_reaction_chamber",false);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2cs_entropy_variation_reaction_chamber_extended(GameTestHelper h){audit(h,"ae2cs:entropy_variation_reaction_chamber",true);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2lt_overload_processing_factory_base(GameTestHelper h){audit(h,"ae2lt:overload_processing_factory",false);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2lt_overload_processing_factory_extended(GameTestHelper h){audit(h,"ae2lt:overload_processing_factory",true);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2lt_pigmee_molecular_assembler_base(GameTestHelper h){audit(h,"ae2lt:pigmee_molecular_assembler",false);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2lt_pigmee_molecular_assembler_extended(GameTestHelper h){audit(h,"ae2lt:pigmee_molecular_assembler",true);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2lt_lightning_simulation_room_base(GameTestHelper h){audit(h,"ae2lt:lightning_simulation_room",false);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2lt_lightning_simulation_room_extended(GameTestHelper h){audit(h,"ae2lt:lightning_simulation_room",true);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2lt_lightning_assembly_chamber_base(GameTestHelper h){audit(h,"ae2lt:lightning_assembly_chamber",false);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2lt_lightning_assembly_chamber_extended(GameTestHelper h){audit(h,"ae2lt:lightning_assembly_chamber",true);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2lt_crystal_catalyzer_base(GameTestHelper h){audit(h,"ae2lt:crystal_catalyzer",false);}
    @GameTest(template="empty",timeoutTicks=220) public static void ae2lt_crystal_catalyzer_extended(GameTestHelper h){audit(h,"ae2lt:crystal_catalyzer",true);}
    @GameTest(template="empty",timeoutTicks=220) public static void neoecoae_integrated_working_station_base(GameTestHelper h){audit(h,"neoecoae:integrated_working_station",false);}
    @GameTest(template="empty",timeoutTicks=220) public static void neoecoae_integrated_working_station_extended(GameTestHelper h){audit(h,"neoecoae:integrated_working_station",true);}
    @GameTest(template="empty",timeoutTicks=220) public static void extendedae_plus_crystal_assembler_plus_base(GameTestHelper h){audit(h,"extendedae_plus:crystal_assembler_plus",false);}
    @GameTest(template="empty",timeoutTicks=220) public static void extendedae_plus_crystal_assembler_plus_extended(GameTestHelper h){audit(h,"extendedae_plus:crystal_assembler_plus",true);}
    @GameTest(template="empty",timeoutTicks=220) public static void extendedae_plus_circuit_cutter_plus_base(GameTestHelper h){audit(h,"extendedae_plus:circuit_cutter_plus",false);}
    @GameTest(template="empty",timeoutTicks=220) public static void extendedae_plus_circuit_cutter_plus_extended(GameTestHelper h){audit(h,"extendedae_plus:circuit_cutter_plus",true);}

    @GameTest(template="empty",timeoutTicks=220) public static void canerFillBucketBase(GameTestHelper h){caner(h,false);}
    @GameTest(template="empty",timeoutTicks=220) public static void canerFillBucketExtended(GameTestHelper h){caner(h,true);}
    private static void caner(GameTestHelper h,boolean extended){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(PROVIDER,extended?ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get():ConjugatePatternProviderRegistration.BLOCK.get());
        var block=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("extendedae:caner"));h.setBlock(MACHINE,block);
        h.runAtTickTime(10,()->GridHelper.createConnection(((PatternProviderBlockEntity)h.getBlockEntity(PROVIDER)).getActionableNode(),((IActionHost)h.getBlockEntity(MACHINE)).getActionableNode()));
        h.runAtTickTime(100,()->{
            var logic=(ConjugatePatternProviderLogic)((PatternProviderBlockEntity)h.getBlockEntity(PROVIDER)).getLogic();
            logic.getMachineMarker().setItemDirect(0,new ItemStack(block));logic.setNetworkBridge(true);
            var stored=new KeyCounter();
            ((PatternProviderBlockEntity)h.getBlockEntity(PROVIDER)).getMainNode().getGrid().getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Caner output storage");}
                public long insert(AEKey k,long n,Actionable a,IActionSource src){if(a==Actionable.MODULATE)stored.add(k,n);return n;}
                public void getAvailableStacks(KeyCounter out){out.addAll(stored);}
            }));
            var bucket=AEItemKey.of(Items.BUCKET);var water=AEFluidKey.of(net.minecraft.world.level.material.Fluids.WATER);
            var encoded=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(bucket,1),new GenericStack(water,1000)),List.of(new GenericStack(AEItemKey.of(Items.WATER_BUCKET),1)));
            logic.getPatternInv().setItemDirect(0,encoded);logic.updatePatterns();
            var input=new KeyCounter();input.add(bucket,1);var fluid=new KeyCounter();fluid.add(water,1000);
            h.assertTrue(logic.pushPattern(PatternDetailsHelper.decodePattern(encoded,h.getLevel()),new KeyCounter[]{input,fluid}),"Real caner bucket-and-water recipe uses atomic crafting API");
            h.runAfterDelay(30,()->{var be=h.getBlockEntity(MACHINE);try{var inv=(appeng.api.inventories.InternalInventory)be.getClass().getMethod("getContainer").invoke(be);h.assertTrue(inv.getStackInSlot(0).isEmpty()&&stored.get(AEItemKey.of(Items.WATER_BUCKET))==1,"Caner fills actual bucket and returns product remotely");h.succeed();}catch(ReflectiveOperationException ex){throw new RuntimeException(ex);}});
        });
    }
    private static void audit(GameTestHelper h,String id,boolean extended){
        var key=ResourceLocation.parse(id);
        h.assertTrue(BuiltInRegistries.BLOCK.containsKey(key),"Installed audit machine must exist: "+id);
        var block=BuiltInRegistries.BLOCK.get(key);
        h.assertTrue(ConjugatePatternProviderLogic.isMachineItem(new ItemStack(block)),"Machine tag accepts "+id);
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(PROVIDER,extended?ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get():ConjugatePatternProviderRegistration.BLOCK.get());
        h.setBlock(MACHINE,block);
        h.runAtTickTime(10,()->{
            var host=GridHelper.getNodeHost(h.getLevel(),h.absolutePos(MACHINE));
            h.assertTrue(host!=null,"Machine exposes real AE node: "+id);
            appeng.api.networking.IGridNode target=null;
            for(var face:Direction.values())if(host.getGridNode(face)!=null){target=host.getGridNode(face);break;}
            h.assertTrue(target!=null,"Machine node initialized: "+id);
            var provider=(PatternProviderBlockEntity)h.getBlockEntity(PROVIDER);
            if(target.getGrid()!=provider.getMainNode().getGrid())GridHelper.createConnection(provider.getMainNode().getNode(),target);
        });
        h.runAtTickTime(100,()->{
            var provider=(PatternProviderBlockEntity)h.getBlockEntity(PROVIDER);
            var logic=(ConjugatePatternProviderLogic)provider.getLogic();
            var machine=h.getBlockEntity(MACHINE);
            logic.getMachineMarker().setItemDirect(0,new ItemStack(block));logic.setNetworkBridge(true);
            h.assertTrue(logic.remoteTargets().size()==6,"Only actual same-grid machine targeted on six faces: "+id);
            var stored=new KeyCounter();
            provider.getMainNode().getGrid().getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Addon compatibility test");}
                public long insert(AEKey k,long n,Actionable a,IActionSource src){if(a==Actionable.MODULATE)stored.add(k,n);return n;}
                public void getAvailableStacks(KeyCounter out){out.addAll(stored);}
            }));
            // Real acceptance probes go through the same public, sided AE target API as production.
            ItemStack accepted=ItemStack.EMPTY;
            var probes=new java.util.ArrayList<net.minecraft.world.item.Item>(List.of(Items.IRON_INGOT,Items.REDSTONE,Items.DIAMOND,Items.COBBLESTONE,Items.QUARTZ,appeng.core.definitions.AEItems.CERTUS_QUARTZ_CRYSTAL.asItem(),ModItem.FIXED_TIME_CIRCUIT.get()));
            for(var candidate:List.of("ae2cs:certus_quartz_seed","ae2cs:purified_certus_quartz_crystal","ae2lt:overload_crystal")){var loc=ResourceLocation.parse(candidate);if(BuiltInRegistries.ITEM.containsKey(loc))probes.add(BuiltInRegistries.ITEM.get(loc));}
            for(var item:probes){
                for(var face:Direction.values()){
                    var adapter=appeng.helpers.patternprovider.PatternProviderTarget.get(h.getLevel(),machine.getBlockPos(),machine,face,IActionSource.empty());
                    if(adapter!=null&&adapter.insert(AEItemKey.of(item),1,Actionable.SIMULATE)==1){accepted=new ItemStack(item);break;}
                }
                if(!accepted.isEmpty())break;
            }
            boolean delivered=false;
            if(!accepted.isEmpty()&&!id.equals("extendedae:caner")){
                var encoded=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(AEItemKey.of(accepted),1)),List.of(new GenericStack(AEItemKey.of(Items.GOLD_NUGGET),1)));
                logic.getPatternInv().setItemDirect(0,encoded);logic.updatePatterns();
                var input=new KeyCounter();input.add(AEItemKey.of(accepted),1);
                delivered=logic.pushPattern(PatternDetailsHelper.decodePattern(encoded,h.getLevel()),new KeyCounter[]{input});
                h.assertTrue(delivered,"Actual complete processing delivery accepted: "+id);
            }
            final boolean sent=delivered;
            h.runAfterDelay(5,()->{
                if(sent)h.assertTrue(logic.pendingFor(machine).isEmpty(),"Dispatched ingredient reaches actual machine: "+id);
                try{
                    java.nio.file.Files.writeString(java.nio.file.Path.of("addon-routing-audit.tsv"),id+"\t"+(extended?"extended":"base")+"\t"+(sent?"INPUT_DELIVERED":"NO_GENERIC_INPUT")+"\n",java.nio.file.StandardOpenOption.CREATE,java.nio.file.StandardOpenOption.APPEND);
                }catch(java.io.IOException e){throw new RuntimeException(e);}
                h.succeed();
            });
        });
    }
}


