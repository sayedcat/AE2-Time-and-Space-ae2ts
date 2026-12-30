package org.ae2ts.ae2ts.crafting;

import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ae2ts")
@PrefixGameTestTemplate(false)
public final class AdaptiveBatchGameTests {
    @GameTest(template="empty",timeoutTicks=20)
    public static void receiverFeedbackControlsGrowthAndBackpressure(GameTestHelper h){
        var s=new AdaptiveBatchDispatch.State();s.base=64;s.target=64;
        for(long next=64;next<=4096;next*=2){
            h.assertTrue(AdaptiveBatchDispatch.request(s,10000,1)==next,"Full acceptance grows next request to "+next);
            AdaptiveBatchDispatch.feedback(s,next,next,1);
        }
        h.assertTrue(s.target==4096,"Squared CPU configuration is the ceiling");
        AdaptiveBatchDispatch.feedback(s,4096,300,2);
        h.assertTrue(AdaptiveBatchDispatch.request(s,10000,2)==300,"Partial progress leaves the smaller lane available this tick");
        h.assertTrue(AdaptiveBatchDispatch.request(s,10000,3)==300,"Next tick uses actual receiver acceptance");
        AdaptiveBatchDispatch.feedback(s,300,0,3);
        h.assertTrue(AdaptiveBatchDispatch.request(s,10000,3)==0,"Zero progress stops the route for this tick");
        h.assertTrue(AdaptiveBatchDispatch.request(s,10000,4)==150,"Complete refusal halves batch");
        AdaptiveBatchDispatch.feedback(s,10,10,4);
        h.assertTrue(s.target==150,"Material-limited small success does not inflate target");
        var other=new AdaptiveBatchDispatch.State();other.base=64;other.target=64;
        h.assertTrue(AdaptiveBatchDispatch.request(other,10000,3)==64,"Independent branch is not blocked");
        AdaptiveBatchDispatch.feedback(s,2,0,5);
        h.assertTrue(AdaptiveBatchDispatch.request(s,10000,6)==1,"A refused pair recovers at one copy");
        AdaptiveBatchDispatch.feedback(s,1,1,6);
        h.assertTrue(AdaptiveBatchDispatch.request(s,10000,6)==2,"A single accepted copy restarts growth");
        s.base=Long.MAX_VALUE;s.target=Long.MAX_VALUE;
        AdaptiveBatchDispatch.feedback(s,Long.MAX_VALUE,Long.MAX_VALUE,5);
        h.assertTrue(s.target==Long.MAX_VALUE,"Large configuration multiplication saturates without overflow");
        h.succeed();
    }
}
