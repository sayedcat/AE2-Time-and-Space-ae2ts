package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import com.moakiee.thunderbolt.api.crafting.batch.IBatchCraftingProvider;
import java.util.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.amount.*;

@GameTestHolder(Ae2ts.MOD_ID) @PrefixGameTestTemplate(false)
public final class EulerThunderboltBatchGameTests {
    @GameTest(template="empty",batch="euler_thunderbolt",timeoutTicks=170)
    public static void actualThunderboltContractRemainderIsNotAcceptedCount(GameTestHelper h){
        var port=EulerTimeArrayGameTests.build(h);var iron=AEItemKey.of(Items.IRON_INGOT);var gold=AEItemKey.of(Items.GOLD_INGOT);
        h.runAtTickTime(90,()->{
            var grid=port.mainNode().getGrid();long[] stock={3_000_000_000L};boolean[] gate={false};long[] calls={0,0};
            grid.getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Finite optional batch stock");}
                public void getAvailableStacks(KeyCounter out){out.add(iron,stock[0]);}
                public long extract(AEKey key,long n,Actionable action,IActionSource src){long take=key.equals(iron)?Math.min(n,stock[0]):0;if(action==Actionable.MODULATE)stock[0]-=take;return take;}
            }));
            var pattern=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(iron,1)),List.of(new GenericStack(gold,1))),h.getLevel());
            grid.getCraftingService().addGlobalCraftingProvider(new IBatchCraftingProvider(){
                public List<IPatternDetails> getAvailablePatterns(){return List.of(pattern);}
                public boolean isBusy(){return !gate[0];}
                public long getBatchCapacity(IPatternDetails p){return Long.MAX_VALUE;}
                public long pushBatch(IPatternDetails p,KeyCounter[] template,long copies){
                    h.assertTrue(template[0].get(iron)==1&&copies==3_000_000_000L,"Real optional API receives huge count and one-copy template");
                    calls[0]++;calls[1]=copies;return 11;
                }
            });
            h.runAfterDelay(4,()->{
                var pool=port.craftingCpu();var plan=new ExactCraftingPlan(gold,ExactCount.of(3_000_000_000L),ExactCount.of(64),Map.of(iron,ExactCount.of(3_000_000_000L)),Map.of(),Map.of(),Map.of(pattern,ExactCount.of(3_000_000_000L)),Map.of(),false);
                h.assertTrue(pool.submitExact(grid,plan,IActionSource.empty()).successful(),"Optional bulk plan admitted");
                var child=pool.tasks().getFirst();var job=ExactCpuJob.get(child.cluster);gate[0]=true;job.dispatch(child.cluster.craftingLogic,1);gate[0]=false;
                h.assertTrue(calls[0]==1&&calls[1]==3_000_000_000L&&job.inventory.get(iron).compareTo(ExactCount.of(11))==0
                        &&job.tasks.get(pattern).compareTo(ExactCount.of(11))==0&&job.waiting.get(gold).compareTo(ExactCount.of(2_999_999_989L))==0,"Third-party leftover count settles exact ownership");
                child.cluster.cancelJob();h.succeed();
            });
        });
    }
}
