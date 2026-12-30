package org.ae2ts.ae2ts.crafting;

import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.KeyCounter;
import java.util.List;

/** Resolve an external CPU's scaled pushPattern against the actual encoded card.
 * Validate both the declared multiplier and the physical delivery before touching any slot. */
public record ScaledPatternInputs(IPatternDetails base,KeyCounter[] unit,long copies) {
    public static ScaledPatternInputs resolve(List<IPatternDetails> installed,IPatternDetails sent,KeyCounter[] actual){
        if(sent==null||actual==null||actual.length==0)return null;
        for(var base:installed){
            if(!base.getDefinition().equals(sent.getDefinition()))continue;
            var outputs=base.getOutputs();var scaled=sent.getOutputs();
            if(outputs.isEmpty()||outputs.size()!=scaled.size())return null;
            long copies=0;
            for(int i=0;i<outputs.size();i++){
                var a=outputs.get(i);var b=scaled.get(i);
                if(!a.what().equals(b.what())||a.amount()<=0||b.amount()<=0||b.amount()%a.amount()!=0)return null;
                long n=b.amount()/a.amount();
                if(n<2||i>0&&n!=copies)return null;
                copies=n;
            }
            var inputs=base.getInputs();var declared=sent.getInputs();
            if(inputs.length!=actual.length||declared.length!=inputs.length)return null;
            var unit=new KeyCounter[inputs.length];
            try{
                for(int i=0;i<inputs.length;i++){
                    var options=inputs[i].getPossibleInputs();var presented=declared[i].getPossibleInputs();
                    if(options.length!=1||presented.length!=1||actual[i]==null||actual[i].size()!=1)return null;
                    var key=options[0].what();
                    if(!key.equals(presented[0].what())||inputs[i].getRemainingKey(key)!=null
                            ||declared[i].getRemainingKey(key)!=null)return null;
                    long amount=Math.multiplyExact(options[0].amount(),inputs[i].getMultiplier());
                    long total=Math.multiplyExact(amount,copies);
                    if(amount<=0||total!=actual[i].get(key)
                            ||total!=Math.multiplyExact(presented[0].amount(),declared[i].getMultiplier()))return null;
                    unit[i]=new KeyCounter();unit[i].set(key,amount);
                }
            }catch(ArithmeticException overflow){return null;}
            return new ScaledPatternInputs(base,unit,copies);
        }
        return null;
    }
}
