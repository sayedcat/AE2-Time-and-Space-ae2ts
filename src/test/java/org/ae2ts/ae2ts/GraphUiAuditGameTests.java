package org.ae2ts.ae2ts;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.*;
import appeng.core.definitions.AEBlocks;
import appeng.menu.me.crafting.CraftConfirmMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.amount.*;
import java.util.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class GraphUiAuditGameTests {
    @GameTest(template="empty",timeoutTicks=160)
    public static void readingPublishesOnlyChangedViewsAndPagesStillUpdate(GameTestHelper h){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2,1,1,org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get());
        h.setBlock(3,1,1,AEBlocks.INTERFACE.block());
        h.runAtTickTime(60,()->{
            var host=(appeng.blockentity.misc.InterfaceBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
            var provider=(appeng.blockentity.crafting.PatternProviderBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
            var iron=AEItemKey.of(Items.IRON_INGOT);
            var pattern=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(AEItemKey.of(Items.GOLD_INGOT),2)),List.of(new GenericStack(iron,3)));
            for(int i=0;i<72;i++)provider.getLogic().getPatternInv().setItemDirect(i,pattern.copy());
            var player=GameTestPlayers.create(h);var pos=h.absolutePos(new BlockPos(3,1,1));player.teleportTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5);
            var menu=new CraftConfirmMenu(84,player.getInventory(),host);player.containerMenu=menu;
            menu.setPlan(new ExactPlanSummary(ExactCount.ONE,"1",false,List.of(new ExactPlanSummary.Entry(iron,ExactCount.ZERO,ExactCount.ZERO,ExactCount.ONE))).asTimePlan());
            try{
                var session=PlanningPatterns.select(menu,iron,1);h.assertTrue(session!=null,"Real online pattern session");
                var initial=session.view();h.assertTrue(session.view()==initial,"No copied view or repeated packet before changes");
                long start=System.nanoTime();int slices=0;while(session.scanning()&&slices++<100)session.advance(menu);
                h.assertTrue(!session.scanning()&&session.view().outputCount()==72,"72 physical provider slots read exactly once");
                var ready=session.view();h.assertTrue(ready!=initial&&session.view()==ready&&!ready.scanning(),"Completion published once and unchanged result reused");
                session.page(false,8);var page=session.view();h.assertTrue(page!=ready&&page.outputs().size()==8&&page.outputPage()==8,"Page switch invalidates view");
                provider.getMainNode().destroy();h.assertTrue(!session.take(menu,player,1,page.outputs().getFirst().handle(),true),"Cached display never bypasses live offline check");
                System.out.println("GRAPH_UI_READ physicalSlots=72 slices="+slices+" elapsedNs="+(System.nanoTime()-start));
                h.succeed();
            }finally{player.containerMenu=player.inventoryMenu;h.getLevel().getServer().getPlayerList().remove(player);}
        });
    }
}
