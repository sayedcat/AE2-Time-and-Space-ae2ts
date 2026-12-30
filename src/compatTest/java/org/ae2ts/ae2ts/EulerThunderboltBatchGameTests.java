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
import org.ae2ts.ae2ts.block.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;

@GameTestHolder(Ae2ts.MOD_ID) @PrefixGameTestTemplate(false)
public final class EulerThunderboltBatchGameTests {
    @GameTest(template="empty",batch="euler_thunderbolt",timeoutTicks=170)
    public static void actualThunderboltContractRemainderIsNotAcceptedCount(GameTestHelper h){
        checkBatch(h,false);
    }
    @GameTest(template="empty",batch="euler_thunderbolt_infinite",timeoutTicks=170)
    public static void infiniteSourceRetainsBatchProtocolAndRemainders(GameTestHelper h){
        checkBatch(h,true);
    }
    private static AccessPortBlockEntity buildArray(GameTestHelper h,boolean infinite){
        var level=h.getLevel();
        var pos=h.absolutePos(new BlockPos(infinite?1200:1600,140,1200));
        for(int x=(pos.getX()-72)>>4;x<=(pos.getX()+72)>>4;x++)
            for(int z=(pos.getZ()-72)>>4;z<=(pos.getZ()+72)>>4;z++){
                level.setChunkForced(x,z,true);level.getChunk(x,z);
            }
        level.setBlock(pos,AccessPortRegistration.TIME_CUBE.block().get().defaultBlockState(),3);
        var port=(AccessPortBlockEntity)level.getBlockEntity(pos);
        var player=GameTestPlayers.create(h);
        player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);player.setPos(pos.getCenter());
        h.assertTrue(RecursiveTimeEntropyArrayStructure.tryBuild(player,port),"Build current time array");
        player.discard();
        var rear=RecursiveTimeEntropyBlueprint.rear(port);
        level.setBlock(rear,TimeCoreRegistration.EULER.block().get().defaultBlockState(),3);
        level.setBlock(rear.relative(port.getBlockState().getValue(AccessPortBlock.FACING).getOpposite()),
                appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        port.modules.setItem(3,new ItemStack(TimeUnitRegistration.ENTROPY_REDUCTION.item().get(),50));
        port.setSwitchedOn(true);
        h.assertTrue(port.refreshCubeAnimation(),"Euler array forms with rear core");
        return port;
    }
    private static void checkBatch(GameTestHelper h,boolean infinite){
        var port=buildArray(h,infinite);var iron=AEItemKey.of(Items.IRON_INGOT);var gold=AEItemKey.of(Items.GOLD_INGOT);
        h.runAtTickTime(90,()->{
            var grid=port.mainNode().getGrid();long[] stock={3_000_000_000L};boolean[] gate={false};long[] calls={0,0};
            grid.getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Counted optional batch stock");}
                public void getAvailableStacks(KeyCounter out){out.set(iron,infinite?Long.MAX_VALUE:stock[0]);}
                public long extract(AEKey key,long n,Actionable action,IActionSource src){
                    long take=key.equals(iron)?(infinite?n:Math.min(n,stock[0])):0;
                    if(action==Actionable.MODULATE)stock[0]-=take;
                    return take;
                }
                public long insert(AEKey key,long n,Actionable action,IActionSource src){
                    if(!key.equals(iron))return 0;
                    if(action==Actionable.MODULATE)stock[0]+=n;
                    return n;
                }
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
                var pool=port.craftingCpu();
                var n=ExactCount.of(3_000_000_000L);
                var plan=new ExactCraftingPlan(gold,n,ExactCount.of(64),Map.of(iron,n),Map.of(),Map.of(),Map.of(pattern,n),
                        Map.of(),false,Map.of(),infinite?Set.of(iron):Set.of());
                h.assertTrue(pool.submitExact(grid,plan,IActionSource.empty()).successful(),"Optional bulk plan admitted");
                h.assertTrue(stock[0]==(infinite?3_000_000_000L:0L),"Only finite inputs reserved at admission");
                var child=pool.tasks().getFirst();var job=ExactCpuJob.get(child.cluster);gate[0]=true;job.dispatch(child.cluster.craftingLogic,1);gate[0]=false;
                h.assertTrue(calls[0]==1&&calls[1]==3_000_000_000L&&job.inventory.get(iron).compareTo(ExactCount.of(11))==0
                        &&job.tasks.get(pattern).compareTo(ExactCount.of(11))==0&&job.waiting.get(gold).compareTo(ExactCount.of(2_999_999_989L))==0,"Third-party leftover count settles exact ownership");
                h.assertTrue(stock[0]==0,"One real extraction");
                child.cluster.cancelJob();
                h.runAfterDelay(10,()->{h.assertTrue(stock[0]==11,"Cancel only returns unaccepted inputs");h.succeed();});
            });
        });
    }
}
