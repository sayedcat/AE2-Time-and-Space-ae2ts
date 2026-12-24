package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.*;
import com.atir.molecularmanipulator.api.crafting.*;
import org.ae2ts.ae2ts.crafting.EulerBatchDispatch;
import org.ae2ts.ae2ts.compat.OmniBatchBridge;

@GameTestHolder("ae2ts_molecular") @PrefixGameTestTemplate(false)
public final class OmniBatchBridgeGameTests {
    @GameTest(template="empty",timeoutTicks=20)
    public static void countedOwnershipAndRefusal(GameTestHelper h){
        var iron=AEItemKey.of(Items.IRON_INGOT);var gold=AEItemKey.of(Items.GOLD_INGOT);
        IPatternDetails pattern=new IPatternDetails(){
            public AEItemKey getDefinition(){return iron;}
            public IInput[] getInputs(){return new IInput[1];}
            public List<GenericStack> getOutputs(){return List.of(new GenericStack(gold,3));}
        };
        class Provider implements OmniBatchCraftingProvider {
            boolean reject;long received;int closed;
            public List<IPatternDetails> getAvailablePatterns(){return List.of(pattern);}
            public boolean isBusy(){return false;}
            public boolean pushPattern(IPatternDetails p,KeyCounter[] in){return false;}
            public OmniBatchAdmission prepareOmniBatch(OmniBatchProbe probe){
                h.assertTrue(probe.oneCraftInputs().getFirst().amount()==2,"Probe holds one-copy quantities");
                return new OmniBatchAdmission(){
                    public long maxCrafts(){return 4096;}
                    public void close(){closed++;}
                    public void commit(OmniBatchDelivery d){
                        var r=d.request();h.assertTrue(r.craftCount()==4096&&r.inputs().getFirst().amount()==8192&&r.expectedOutputs().getFirst().amount()==12288,"Request carries exact batch totals");
                        if(reject)d.reject(OmniBatchDelivery.Rejection.reject(OmniBatchDelivery.RejectReason.CAPACITY_CHANGED));
                        else {received+=r.inputs().getFirst().amount();d.accept(new OmniBatchDelivery.Receipt(OmniBatchDelivery.Ownership.PERSISTED_PROVIDER_QUEUE,OmniBatchDelivery.Backpressure.RECHECK_NEXT_TICK));}
                    }
                };
            }
        }
        var provider=new Provider();var bridge=(EulerBatchDispatch.Receiver)OmniBatchBridge.wrap(provider,pattern);
        var slot=new KeyCounter();slot.add(iron,2);var unit=new KeyCounter[]{slot};
        h.assertTrue(bridge.pushCopies(pattern,unit,8192)==4096&&provider.received==8192,"Only admitted copies transfer ownership");
        provider.reject=true;
        h.assertTrue(bridge.pushCopies(pattern,unit,8192)==8192&&provider.received==8192,"Rejected copies stay at CPU");
        h.assertTrue(slot.get(iron)==2&&provider.closed==2,"Templates unchanged and admissions closed");
        h.succeed();
    }
}
