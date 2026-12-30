package org.ae2ts.ae2ts.spatial;

import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.KeyCounter;
import com.moakiee.thunderbolt.api.crafting.batch.IBatchCraftingProvider;
import org.ae2ts.ae2ts.block.AccessPortBlockEntity;
import org.ae2ts.ae2ts.crafting.ImmediateExecution;

/** Thunderbolt lends a one-copy template and expects the number of unaccepted copies. */
final class ThunderboltSpatialEngine extends SpatialCraftingEngine implements IBatchCraftingProvider {
    ThunderboltSpatialEngine(AccessPortBlockEntity host){super(host);}

    @Override public long getBatchCapacity(IPatternDetails pattern){
        if(isBusy()||!getAvailablePatterns().contains(pattern))return 0;
        return SpatialBatchDispatch.eligible(pattern,host().getLevel())?room():1;
    }

    @Override public long pushBatch(IPatternDetails pattern,KeyCounter[] template,long copies){
        if(copies<1||template==null||template.length!=pattern.getInputs().length)return copies;
        for(var slot:template)if(slot==null)return copies;
        return copies-pushCopies(pattern,ImmediateExecution.copyInputs(template),copies);
    }
}
