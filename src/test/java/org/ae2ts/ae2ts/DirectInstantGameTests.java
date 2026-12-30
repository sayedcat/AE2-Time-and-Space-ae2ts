package org.ae2ts.ae2ts;

import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ae2ts_direct") @PrefixGameTestTemplate(false)
public final class DirectInstantGameTests {
    @GameTest(template="hollow_empty",templateNamespace="ae2ts_internal",batch="final_invalid",timeoutTicks=700)
    public static void intermediateInstantButInvalidFinalDispatches(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,false,true,24);}
    @GameTest(template="hollow_empty",templateNamespace="ae2ts_internal",batch="final_valid",timeoutTicks=700)
    public static void realFinalRecipeKeepsInstantCompletion(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,false,true,25);}
    @GameTest(template="hollow_empty",templateNamespace="ae2ts_internal",batch="display_queue",timeoutTicks=400)
    public static void finishedRowsMoveBackWithStepBreaths(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,false,true,23);}
    @GameTest(template="hollow_empty",templateNamespace="ae2ts_internal",batch="display_identity",timeoutTicks=400)
    public static void clickTimeRowsRetainOrderAcrossCompletion(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,false,true,22);}
    @GameTest(template="hollow_empty",templateNamespace="ae2ts_internal",batch="pause",timeoutTicks=400)
    public static void pauseResumesWithOriginalMaterials(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,false,true,20);}
    @GameTest(template="hollow_empty",templateNamespace="ae2ts_internal",batch="cancel_result",timeoutTicks=400)
    public static void cancelAfterConversionReturnsOnlyResults(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,false,true,21);}
    @GameTest(template="hollow_empty",templateNamespace="ae2ts_internal",batch="direct",timeoutTicks=400)
    public static void encodedPatternConsumesRealMaterials(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,false,true,16);}
    @GameTest(template="hollow_empty",templateNamespace="ae2ts_internal",batch="missing",timeoutTicks=400)
    public static void absentInputsNeverCreateOutput(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,false,true,17);}
    @GameTest(template="hollow_empty",templateNamespace="ae2ts_internal",batch="cancel",timeoutTicks=400)
    public static void cancelBeforeProcessingRefundsOnce(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,false,true,18);}
    @GameTest(template="hollow_empty",templateNamespace="ae2ts_internal",batch="short",timeoutTicks=400)
    public static void simulatedInfiniteStillNeedsRealDraw(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,false,true,19);}
    @GameTest(template="hollow_empty",templateNamespace="ae2ts_internal",batch="furnace",timeoutTicks=400)
    public static void ownedFurnaceInputRecallsOnce(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,false,true,13);}
    @GameTest(template="hollow_empty",templateNamespace="ae2ts_internal",batch="factory",timeoutTicks=400)
    public static void previousNativeQueueRecallsAndFinishes(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,false,true,4);}
    @GameTest(template="hollow_empty",templateNamespace="ae2ts_internal",batch="native",timeoutTicks=400)
    public static void nativeCpuReservationTransfersOnce(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,false,true,5);}
    @GameTest(template="hollow_empty",templateNamespace="ae2ts_internal",batch="workbench",timeoutTicks=400)
    public static void craftingKeepsRemaindersAndCounts(GameTestHelper h){OrderedMachineDispatchGameTests.run(h,false,true,8);}
}
