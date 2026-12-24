package org.ae2ts.ae2ts;

import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.substance.TimeKey;

@GameTestHolder(Ae2ts.MOD_ID) @PrefixGameTestTemplate(false)
public final class TimeDiscountGameTests {
    @GameTest(template="empty",timeoutTicks=60)
    public static void allDiscountedRecipesActuallyLoad(GameTestHelper h) {
        assertFee(h,"progression/a01",32000L);
        assertFee(h,"progression/a02_1",2000L);
        assertFee(h,"progression/a02_2",4000L);
        assertFee(h,"progression/a02_3",4000L);
        assertFee(h,"progression/a02_4",8000L);
        assertFee(h,"progression/a02_5",8000L);
        assertFee(h,"progression/a03_1",32000L);
        assertFee(h,"progression/a03_2",64000L);
        assertFee(h,"progression/a03_3",128000L);
        assertFee(h,"progression/a03_4",256000L);
        assertFee(h,"progression/a03_5",512000L);
        assertFee(h,"progression/a04",128000L);
        assertFee(h,"progression/a08",128000L);
        assertFee(h,"progression/a09",256000L);
        assertFee(h,"progression/a10",1024000L);
        assertFee(h,"progression/a11",2048000L);
        assertFee(h,"progression/cosmic_singularity_disc",16384000L);
        assertFee(h,"progression/d01",262144000L);
        assertFee(h,"progression/d02",131072000L);
        assertFee(h,"progression/d03",262144000L);
        assertFee(h,"progression/d04",524288000L);
        assertFee(h,"progression/d05",1048576000L);
        assertFee(h,"progression/e05",2048000L);
        assertFee(h,"progression/f02",4096000L);
        assertFee(h,"progression/f03",16384000L);
        assertFee(h,"progression/f04",65536000L);
        assertFee(h,"progression/stellar_pulsation",4096000L);
        h.succeed();
    }
    private static void assertFee(GameTestHelper h,String id,long expected) {
        var r=h.getLevel().getRecipeManager().byKey(ResourceLocation.parse("ae2ts:"+id)).orElseThrow().value();
        long actual;
        if(r instanceof org.ae2ts.ae2ts.machine.BatchRecipe b)actual=b.time();
        else if(r instanceof org.ae2ts.ae2ts.factory.FactoryRecipe f)actual=f.inputs().stream().filter(s->s.what()==TimeKey.INSTANCE).mapToLong(appeng.api.stacks.GenericStack::amount).sum();
        else if(r instanceof org.ae2ts.ae2ts.hollow.HollowRecipe d)actual=d.inputs().stream().filter(s->s.what()==TimeKey.INSTANCE).mapToLong(appeng.api.stacks.GenericStack::amount).sum();
        else throw new AssertionError("Unexpected recipe type: "+r);
        h.assertTrue(actual==expected,"Exact discounted time for "+id+": "+actual+" expected "+expected);
    }
    @GameTest(template="empty",timeoutTicks=60)
    public static void displayedAndVectorCostsMatchRuntime(GameTestHelper h) {
        long[] costs={500,1000,2000,4000};String[] labels={"0.5","1","2","4"};
        for(int tier=0;tier<4;tier++) {
            h.assertTrue(org.ae2ts.ae2ts.vector.work.WorkTimeAcceleration.costMilliBuckets(tier)==costs[tier],"Exact mB fee");
            h.assertTrue(org.ae2ts.ae2ts.vector.work.WorkTimeAcceleration.costBucketsLabel(tier).equals(labels[tier]),"Exact decimal B label");
        }
        h.succeed();
    }
}
