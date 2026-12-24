package org.ae2ts.ae2ts.crafting.amount;

import java.util.*;
import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.AEKey;
import appeng.crafting.pattern.AEProcessingPattern;

public final class OrderedMachineDispatch {
    private record Footprint(Map<AEKey,java.math.BigInteger> inputs,Set<AEKey> outputs){}
    private final Map<IPatternDetails,Optional<Footprint>> cache=new HashMap<>();
    private Footprint footprint(IPatternDetails pattern){
        return cache.computeIfAbsent(pattern,p->{
            if(p.getClass()!=AEProcessingPattern.class)return Optional.empty();
            var inputs=new LinkedHashMap<AEKey,java.math.BigInteger>();var outputs=new HashSet<AEKey>();
            for(var input:p.getInputs()){
                var choices=input.getPossibleInputs();
                if(choices.length!=1||choices[0].amount()<=0||input.getMultiplier()<=0
                        ||input.getRemainingKey(choices[0].what())!=null)return Optional.empty();
                inputs.merge(choices[0].what(),java.math.BigInteger.valueOf(choices[0].amount())
                        .multiply(java.math.BigInteger.valueOf(input.getMultiplier())),java.math.BigInteger::add);
            }
            for(var output:p.getOutputs())outputs.add(output.what());
            if(!Collections.disjoint(inputs.keySet(),outputs))return Optional.empty();
            return Optional.of(new Footprint(inputs,outputs));
        }).orElse(null);
    }
    public Map<AEKey,ExactCount> reservations(List<ExactSchedule.Part> window,int index){
        var candidate=footprint(window.get(index).pattern());if(candidate==null)return null;
        var reserved=new LinkedHashMap<AEKey,ExactCount>();
        for(int i=0;i<index;i++){
            var part=window.get(i);var earlier=footprint(part.pattern());
            if(earlier==null||!Collections.disjoint(earlier.outputs,candidate.inputs.keySet())
                    ||!Collections.disjoint(earlier.inputs.keySet(),candidate.outputs))return null;
            earlier.inputs.forEach((key,n)->ExactCpuJob.add(reserved,key,part.count().multiply(n)));
        }
        return reserved;
    }
}
