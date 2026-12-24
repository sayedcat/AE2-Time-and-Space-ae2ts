package org.ae2ts.ae2ts.mixin;

import appeng.api.stacks.*;
import appeng.crafting.pattern.AEProcessingPattern;
import appeng.api.crafting.IPatternDetails;
import org.ae2ts.ae2ts.compat.draconic.InjectorPatternMatching;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.List;

@Mixin(value=AEProcessingPattern.class,remap=false)
public abstract class DraconicInjectorProcessingMixin {
    @ModifyExpressionValue(method="<init>",at=@At(value="INVOKE",target="Lappeng/crafting/pattern/EncodedProcessingPattern;sparseOutputs()Ljava/util/List;"))
    private List<GenericStack> outputs(List<GenericStack> original){return InjectorPatternMatching.outputs(original);}
    @Inject(method="pushInputsToExternalInventory",at=@At("HEAD"),cancellable=true)
    private void push(KeyCounter[] inputs,IPatternDetails.PatternInputSink sink,CallbackInfo ci){
        var pattern=(AEProcessingPattern)(Object)this;
        if(pattern.getSparseInputs().stream().noneMatch(s->s!=null&&InjectorPatternMatching.injector(s.what())))return;
        var pool=new KeyCounter();for(var input:inputs)pool.addAll(input);
        for(var slot:pattern.getSparseInputs()){
            if(slot==null)continue;long left=slot.amount();
            for(var entry:pool){
                if(left==0)break;
                if(!entry.getKey().equals(slot.what())&&!InjectorPatternMatching.same(entry.getKey(),slot.what()))continue;
                long n=Math.min(left,entry.getLongValue());if(n<=0)continue;
                sink.pushInput(entry.getKey(),n);entry.setValue(entry.getLongValue()-n);left-=n;
            }
            if(left!=0)throw new IllegalStateException("Missing actual processing input: "+slot);
        }
        ci.cancel();
    }
}
