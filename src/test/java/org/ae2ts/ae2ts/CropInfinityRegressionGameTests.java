package org.ae2ts.ae2ts;

import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class CropInfinityRegressionGameTests {
    @GameTest(template="empty",timeoutTicks=240,batch="crop_infinity_limit")
    public static void fourCropsLongLimit(GameTestHelper h){CropInfinityFixture.blockInfinityCropThresholdLongCountsAndRange(h);}
    @GameTest(template="empty",timeoutTicks=240,batch="crop_infinity_partial")
    public static void partialAndOffline(GameTestHelper h){CropInfinityFixture.blockInfinityPartialAcceptanceFreezeResumeAndOffline(h);}
}
