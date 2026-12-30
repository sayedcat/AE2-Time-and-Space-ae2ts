package org.ae2ts.ae2ts.compat;

import java.util.*;
import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.stacks.*;
import com.atir.molecularmanipulator.api.crafting.*;
import org.ae2ts.ae2ts.crafting.*;
import org.ae2ts.ae2ts.provider.ConjugatePatternProviderLogic;
import org.ae2ts.ae2ts.spatial.SpatialCraftingEngine;

/** Synchronous, all-or-nothing ownership bridge to Omni's public admission API. */
final class OmniBatchSupport {
    static void register(){
        OmniBatchProviderAdapterRegistry.register("ae2ts:machines",100,
                p->p instanceof ConjugatePatternProviderLogic||p instanceof SpatialCraftingEngine,Adapter::new);
    }
    static ICraftingProvider wrap(ICraftingProvider p,IPatternDetails pattern){
        if(p instanceof EulerBatchDispatch.Receiver||p instanceof SpatialCraftingEngine)return p;
        var target=OmniBatchProviderAdapterRegistry.resolve(p,pattern);
        if(target!=null)return new Outbound(p,target);
        return com.atir.molecularmanipulator.integration.ae2.MolecularBatchCraftingProvider.supports(p,pattern)?new Matrix(p):p;
    }
    private record Matrix(ICraftingProvider provider) implements EulerBatchDispatch.Receiver {
        public Object routeKey(){return provider;}
        public List<IPatternDetails> getAvailablePatterns(){return provider.getAvailablePatterns();}
        public boolean isBusy(){return provider.isBusy();}
        public boolean pushPattern(IPatternDetails p,KeyCounter[] in){return provider.pushPattern(p,in);}
        public long capacity(IPatternDetails p){return com.atir.molecularmanipulator.integration.ae2.MolecularBatchCraftingProvider.getBatchLimit(provider,p);}
        public long pushCopies(IPatternDetails pattern,KeyCounter[] unit,long copies){
            if(copies==1)return provider.pushPattern(pattern,ImmediateExecution.copyInputs(unit))?0:1;
            if(copies<2||copies>capacity(pattern))return copies;
            var scaled=ImmediateExecution.copyInputs(unit);
            for(var slot:scaled)for(var key:new ArrayList<>(slot.keySet()))slot.set(key,Math.multiplyExact(slot.get(key),copies));
            // Reflection keeps the optional Aelis interface on MolecularScaledPattern out of our linkage graph.
            final IPatternDetails wrapped;
            try{wrapped=(IPatternDetails)Class.forName("com.atir.molecularmanipulator.crafting.MolecularScaledPattern").getConstructor(IPatternDetails.class,long.class).newInstance(pattern,copies);}
            catch(ReflectiveOperationException failure){throw new IllegalStateException(failure);}
            boolean accepted=provider.pushPattern(wrapped,scaled);
            if(accepted)((OmniPostAccountingOutputProvider)provider).flushOutputsAfterCpuAccounting();
            return accepted?0:copies;
        }
    }
    private static KeyCounter[] slots(IPatternDetails pattern,List<OmniBatchProbe.Input> inputs){
        var result=new KeyCounter[pattern.getInputs().length];Arrays.setAll(result,i->new KeyCounter());
        for(var input:inputs){if(input.slot()<0||input.slot()>=result.length||input.amount()<=0)throw new IllegalArgumentException("Invalid slot");
            var slot=result[input.slot()];slot.set(input.key(),Math.addExact(slot.get(input.key()),input.amount()));}
        return result;
    }
    private record Adapter(ICraftingProvider provider) implements OmniBatchCraftingProvider {
        public List<IPatternDetails> getAvailablePatterns(){return provider.getAvailablePatterns();}
        public boolean isBusy(){return provider.isBusy();}
        public boolean pushPattern(IPatternDetails p,KeyCounter[] in){return provider.pushPattern(p,in);}
        public OmniBatchAdmission prepareOmniBatch(OmniBatchProbe probe){
            final KeyCounter[] unit;try{unit=slots(probe.pattern(),probe.oneCraftInputs());}catch(ArithmeticException|IllegalArgumentException bad){return null;}
            long capacity=provider instanceof ConjugatePatternProviderLogic p?p.capacity(probe.pattern()):((SpatialCraftingEngine)provider).batchCapacity(probe.pattern(),unit);
            long cap=Math.min(capacity,probe.requestedMaxCrafts());if(cap<2)return null;
            return new OmniBatchAdmission(){boolean used;
                public long maxCrafts(){return cap;}
                public void close(){used=true;}
                public void commit(OmniBatchDelivery delivery){
                    if(used)throw new IllegalStateException("Admission already closed");used=true;
                    var request=delivery.request();boolean valid=request.pattern().equals(probe.pattern())&&request.craftCount()>0&&request.craftCount()<=cap;
                    try{
                        var actual=new KeyCounter[unit.length];Arrays.setAll(actual,i->new KeyCounter());
                        for(var in:request.inputs()){if(in.slot()<0||in.slot()>=unit.length||in.amount()<=0){valid=false;break;}var s=actual[in.slot()];s.set(in.key(),Math.addExact(s.get(in.key()),in.amount()));}
                        for(int i=0;i<unit.length;i++){if(!unit[i].keySet().equals(actual[i].keySet()))valid=false;for(var e:unit[i])if(Math.multiplyExact(e.getLongValue(),request.craftCount())!=actual[i].get(e.getKey()))valid=false;}
                        var expected=new KeyCounter();for(var o:request.expectedOutputs())expected.set(o.what(),Math.addExact(expected.get(o.what()),o.amount()));
                        var declared=new KeyCounter();for(var o:probe.pattern().getOutputs())declared.set(o.what(),Math.addExact(declared.get(o.what()),Math.multiplyExact(o.amount(),request.craftCount())));
                        if(!expected.keySet().equals(declared.keySet()))valid=false;for(var e:declared)if(expected.get(e.getKey())!=e.getLongValue())valid=false;
                    }catch(ArithmeticException bad){valid=false;}
                    if(!valid){delivery.reject(OmniBatchDelivery.Rejection.reject(OmniBatchDelivery.RejectReason.UNSUPPORTED_INPUT));return;}
                    long n=request.craftCount();boolean accepted=ImmediateOrderContext.dispatch(request.craftingJobId(),provider,probe.pattern(),unit,n,
                            ()->provider instanceof ConjugatePatternProviderLogic p?p.pushCopies(probe.pattern(),unit,n)==0:((SpatialCraftingEngine)provider).pushFullBatch(probe.pattern(),unit,n));
                    if(accepted)delivery.accept(new OmniBatchDelivery.Receipt(OmniBatchDelivery.Ownership.TRANSFERRED_TO_DURABLE_TARGET,OmniBatchDelivery.Backpressure.RECHECK_NEXT_TICK));
                    else delivery.reject(OmniBatchDelivery.Rejection.reject(OmniBatchDelivery.RejectReason.CAPACITY_CHANGED));
                }
            };
        }
    }
    private record Outbound(ICraftingProvider provider,OmniBatchCraftingProvider target) implements EulerBatchDispatch.Receiver {
        public Object routeKey(){return provider;}
        public List<IPatternDetails> getAvailablePatterns(){return provider.getAvailablePatterns();}
        public boolean isBusy(){return provider.isBusy();}
        public boolean pushPattern(IPatternDetails p,KeyCounter[] in){return provider.pushPattern(p,in);}
        public long capacity(IPatternDetails p){return Long.MAX_VALUE;}
        public long pushCopies(IPatternDetails pattern,KeyCounter[] unit,long copies){
            if(copies==1)return provider.pushPattern(pattern,ImmediateExecution.copyInputs(unit))?0:1;
            var inputs=new ArrayList<OmniBatchProbe.Input>();for(int i=0;i<unit.length;i++)for(var e:unit[i])inputs.add(new OmniBatchProbe.Input(i,e.getKey(),e.getLongValue()));
            try(var admission=target.prepareOmniBatch(new OmniBatchProbe(pattern,inputs,copies))){
                if(admission==null)return copies;long n=Math.min(copies,admission.maxCrafts());if(n<2)return copies;
                var scaled=new ArrayList<OmniBatchRequest.Input>();for(var in:inputs)scaled.add(new OmniBatchRequest.Input(in.slot(),in.key(),Math.multiplyExact(in.amount(),n)));
                var outputs=pattern.getOutputs().stream().map(o->new GenericStack(o.what(),Math.multiplyExact(o.amount(),n))).toList();
                var request=new OmniBatchRequest(UUID.randomUUID(),ImmediateOrderContext.owner()==null?UUID.randomUUID():ImmediateOrderContext.owner(),pattern,n,scaled,outputs);
                class Delivery implements OmniBatchDelivery {int state;public OmniBatchRequest request(){return request;}public void accept(Receipt r){if(state!=0)throw new IllegalStateException("Duplicate receipt");state=1;}public void reject(Rejection r){if(state!=0)throw new IllegalStateException("Duplicate receipt");state=2;}}
                var delivery=new Delivery();admission.commit(delivery);if(delivery.state==0)throw new IllegalStateException("Missing ownership receipt");
                return delivery.state==1?copies-n:copies;
            }
        }
    }
}
