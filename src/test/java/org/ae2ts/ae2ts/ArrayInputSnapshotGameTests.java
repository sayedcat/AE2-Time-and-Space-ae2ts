package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.stacks.*;
import appeng.crafting.execution.CraftingCpuHelper;
import appeng.crafting.inv.ListCraftingInventory;
import java.util.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.CraftingInputSnapshot;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class ArrayInputSnapshotGameTests {
    private static final class Stock extends ListCraftingInventory {
        int reads,writes;
        Stock(){super(k->{});}
        @Override public long extract(AEKey key,long n,Actionable mode){
            if(mode==Actionable.MODULATE)writes++;else reads++;
            return super.extract(key,n,mode);
        }
    }
    private static KeyCounter[] extract(IPatternDetails p,appeng.crafting.inv.ICraftingInventory s,GameTestHelper h,KeyCounter o,KeyCounter c){
        return CraftingCpuHelper.extractPatternInputs(p,s,h.getLevel(),o,c);
    }
    private static boolean same(KeyCounter a,KeyCounter b){
        for(var e:a)if(b.get(e.getKey())!=e.getLongValue())return false;
        for(var e:b)if(a.get(e.getKey())!=e.getLongValue())return false;
        return true;
    }
    @GameTest(template="empty",batch="array_input_snapshot",timeoutTicks=30)
    public static void fuzzyComponentsContainersFailuresAndLargeInventory(GameTestHelper h){
        var cake=PatternDetailsHelper.decodePattern(EquivalentMatterGameTests.cake(h),h.getLevel());
        var gold=PatternDetailsHelper.decodePattern(EquivalentMatterGameTests.gold(h),h.getLevel());
        var slots=EquivalentMatterGameTests.slots();slots[0]=new ItemStack(Items.OAK_LOG);
        var plank=PatternDetailsHelper.decodePattern(EquivalentMatterGameTests.craft(h,"oak_planks",slots,new ItemStack(Items.OAK_PLANKS,4)),h.getLevel());
        for(int variant=0;variant<5;variant++){
            var source=new Stock();
            for(int i=0;i<4096;i++){
                var paper=new ItemStack(Items.PAPER);paper.set(DataComponents.CUSTOM_NAME,Component.literal("unrelated "+i));
                source.list.add(AEItemKey.of(paper),123);
            }
            source.list.add(AEItemKey.of(Items.MILK_BUCKET),variant==1?2:30);
            source.list.add(AEItemKey.of(Items.WHEAT),300);source.list.add(AEItemKey.of(Items.SUGAR),200);
            source.list.add(AEItemKey.of(Items.EGG),100);source.list.add(AEItemKey.of(Items.OAK_LOG),1000);
            var named=new ItemStack(Items.OAK_LOG);named.set(DataComponents.CUSTOM_NAME,Component.literal("component variant"));source.list.add(AEItemKey.of(named),1000);
            source.list.add(AEItemKey.of(Items.GOLD_BLOCK),Long.MAX_VALUE);
            var pattern=variant<2?cake:variant==2?gold:plank;
            var expected=new ListCraftingInventory(k->{});expected.list.addAll(source.list);
            var eo=new KeyCounter();var ec=new KeyCounter();var actualO=new KeyCounter();var actualC=new KeyCounter();
            var a=extract(pattern,expected,h,eo,ec);
            var b=extract(pattern,new CraftingInputSnapshot(source),h,actualO,actualC);
            h.assertTrue((a==null)==(b==null)&&same(eo,actualO)&&same(ec,actualC),"Original extraction success and products/containers match variant "+variant);
            if(a!=null)for(int i=0;i<a.length;i++)h.assertTrue(same(a[i],b[i]),"Fuzzy component key and slot ownership match");
            h.assertTrue(source.writes==0&&source.reads<30&&source.list.get(AEItemKey.of(Items.OAK_LOG))==1000,"Only needed keys probed; source never mutated");
        }
        h.succeed();
    }
    @GameTest(template="empty",batch="array_input_benchmark",timeoutTicks=30)
    public static void compareOriginalFullCopyWithPatternOnlyTrial(GameTestHelper h){
        var source=new ListCraftingInventory(k->{});source.list.add(AEItemKey.of(Items.GOLD_BLOCK),1000);
        for(int i=0;i<4096;i++){
            var paper=new ItemStack(Items.PAPER);paper.set(DataComponents.CUSTOM_NAME,Component.literal("benchmark "+i));source.list.add(AEItemKey.of(paper),100);
        }
        var pattern=PatternDetailsHelper.decodePattern(EquivalentMatterGameTests.gold(h),h.getLevel());
        var bean=(com.sun.management.ThreadMXBean)java.lang.management.ManagementFactory.getThreadMXBean();
        bean.setThreadAllocatedMemoryEnabled(true);long thread=Thread.currentThread().threadId();
        for(int pass=0;pass<3;pass++)for(boolean full:new boolean[]{true,false}){
            long bytes=bean.getThreadAllocatedBytes(thread),start=System.nanoTime();long total=0;
            for(int i=0;i<1000;i++){
                appeng.crafting.inv.ICraftingInventory trial;
                if(full){var copy=new ListCraftingInventory(k->{});copy.list.addAll(source.list);trial=copy;}
                else trial=new CraftingInputSnapshot(source);
                var out=new KeyCounter();var containers=new KeyCounter();var slots=extract(pattern,trial,h,out,containers);
                h.assertTrue(slots!=null,"Benchmark inputs extract");total+=out.get(AEItemKey.of(Items.GOLD_INGOT));
            }
            long elapsed=System.nanoTime()-start,allocated=bean.getThreadAllocatedBytes(thread)-bytes;
            h.assertTrue(total==9000&&source.list.get(AEItemKey.of(Items.GOLD_BLOCK))==1000,"Both trials produce identical plans without mutation");
            org.slf4j.LoggerFactory.getLogger(ArrayInputSnapshotGameTests.class).info("ARRAY_INPUT_BENCH pass={} fullCopy={} trials=1000 unrelated=4096 ns={} bytes={}",pass,full,elapsed,allocated);
        }
        h.succeed();
    }
    @GameTest(template="empty",batch="array_input_overlay",timeoutTicks=30)
    public static void repeatedIngredientReservationsAndRollbackDoNotReadTwice(GameTestHelper h){
        var source=new Stock();var key=AEItemKey.of(Items.IRON_INGOT);source.list.add(key,Long.MAX_VALUE);
        var trial=new CraftingInputSnapshot(source);
        h.assertTrue(trial.extract(key,Long.MAX_VALUE-2,Actionable.MODULATE)==Long.MAX_VALUE-2
                &&trial.extract(key,10,Actionable.MODULATE)==2&&trial.extract(key,1,Actionable.MODULATE)==0,"Repeated slots cannot reuse privately reserved ingredients");
        trial.insert(key,Long.MAX_VALUE,Actionable.MODULATE);
        h.assertTrue(trial.extract(key,Long.MAX_VALUE,Actionable.SIMULATE)==Long.MAX_VALUE&&source.reads==1&&source.writes==0,"Rollback restores trial only with one original read");h.succeed();
    }
}
