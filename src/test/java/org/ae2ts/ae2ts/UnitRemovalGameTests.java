package org.ae2ts.ae2ts;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.spatial.SpatialCapacity;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class UnitRemovalGameTests {
    @GameTest(template="empty",batch="unit_removal",timeoutTicks=100)
    public static void retiredRegistriesAndConversionRemoved(GameTestHelper h) {
        for(var name:new String[]{"equivalent_matter_unit","chiral_isomer_unit"}) {
            var id=ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID,name);
            h.assertTrue(!BuiltInRegistries.BLOCK.containsKey(id)&&!BuiltInRegistries.ITEM.containsKey(id),"Retired block and item absent: "+name);
        }
        h.assertTrue(TimeCubeUnitControl.units().size()==3
                &&TimeCubeUnitControl.units().get(1).item().get()==AeUnitRegistration.INSTANT_EXECUTION.item().get(),"Middle column is actual existing instant unit");
        net.minecraft.world.item.CreativeModeTabs.tryRebuildTabContents(h.getLevel().enabledFeatures(),true,h.getLevel().registryAccess());
        var tab=BuiltInRegistries.CREATIVE_MODE_TAB.stream().filter(t->t.getDisplayItems().stream()
                .anyMatch(s->s.is(TimeUnitRegistration.MEMORY.item().get()))).findFirst().orElseThrow();
        var items=tab.getDisplayItems().stream().map(ItemStack::getItem).toList();
        int index=items.indexOf(TimeUnitRegistration.PARALLEL.item().get());
        h.assertTrue(items.stream().filter(i->i==AeUnitRegistration.INSTANT_EXECUTION.item().get()).count()==1
                &&items.get(index+1)==AeUnitRegistration.INSTANT_EXECUTION.item().get()
                &&items.get(index+2)==TimeUnitRegistration.ENTROPY_REDUCTION.item().get(),"Creative tab has one instant unit at former chiral position");
        h.assertTrue(!new SpatialCapacity(true,1,8,6).equivalent(),"Legacy matter count cannot reactivate removed conversion");
        h.succeed();
    }
    @GameTest(template="empty",batch="unit_removal",timeoutTicks=150)
    public static void actualMenuCoreLimitsAndConservation(GameTestHelper h) {
        var port=EulerTimeArrayGameTests.build(h);var level=h.getLevel();
        var player=GameTestPlayers.create(h);player.setGameMode(GameType.SURVIVAL);player.setPos(port.getBlockPos().getCenter());
        var cells=TimeCubeUnitControl.cells(port.getBlockPos());
        for(int core=0;core<4;core++) {
            level.setBlock(TimeCoreAssembly.center(port.getBlockPos()),TimeCoreAssembly.CORES.get(core).block().get().defaultBlockState(),2);
            for(var pos:cells)level.setBlock(pos,Blocks.AIR.defaultBlockState(),2);
            player.getInventory().clearContent();player.getInventory().setItem(9,new ItemStack(AeUnitRegistration.INSTANT_EXECUTION.item().get(),6));
            var menu=new TimeAccessPortMenu(1,player.getInventory(),port);
            for(int count=0;count<5;count++) {
                h.assertTrue(menu.clickMenuButton(player,7),"Real middle plus button accepted");
                boolean allowed=core>=2&&count<4;
                h.assertTrue(menu.unitResult()==(allowed?1:10),"Core/count restriction result core="+core+" count="+count);
                int placed=core>=2?Math.min(count+1,4):0;
                h.assertTrue(menu.unitCount(1)==placed&&player.getInventory().getItem(9).getCount()==6-placed,"Actual world/menu/inventory counts conserve units");
            }
            // Fill the remaining cells with the supported modules and verify formed state.
            for(int i=0;i<cells.size();i++)if(level.getBlockState(cells.get(i)).isAir())
                level.setBlock(cells.get(i),(i%2==0?TimeUnitRegistration.MEMORY:TimeUnitRegistration.PARALLEL).block().get().defaultBlockState(),2);
            h.assertTrue(TimeCubeAssembly.complete(level,port.getBlockPos()),"Remaining cells accept memory/parallel");
            if(core>=2) {
                // A downgraded core must still allow retrieving the four existing units.
                level.setBlock(TimeCoreAssembly.center(port.getBlockPos()),TimeCoreAssembly.CORES.get(0).block().get().defaultBlockState(),2);
                for(int i=0;i<4;i++) {
                    h.assertTrue(menu.clickMenuButton(player,6)&&menu.unitResult()==2,"Downgrade does not trap existing units");
                }
                h.assertTrue(player.getInventory().getItem(9).getCount()==6&&menu.unitCount(1)==0,"Exact four returns, no duplication");
            }
        }
        player.containerMenu=player.inventoryMenu;level.getServer().getPlayerList().remove(player);h.succeed();
    }
}
