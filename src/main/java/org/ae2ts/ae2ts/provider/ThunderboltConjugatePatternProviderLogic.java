package org.ae2ts.ae2ts.provider;

import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.IManagedGridNode;
import appeng.api.stacks.KeyCounter;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import com.moakiee.thunderbolt.api.crafting.batch.IBatchCraftingProvider;

/** Optional Thunderbolt bridge using the same atomic handoff as the Euler CPU. */
public final class ThunderboltConjugatePatternProviderLogic extends ConjugatePatternProviderLogic
        implements IBatchCraftingProvider {
    public ThunderboltConjugatePatternProviderLogic(IManagedGridNode node,PatternProviderLogicHost host,int size){
        super(node,host,size);
    }

    @Override public long getBatchCapacity(IPatternDetails pattern){
        // Capacity <= 1 selects Thunderbolt's ordinary path, preserving remote routes
        // and custom patterns that do not support arithmetic batching.
        return Math.max(1,capacity(pattern));
    }

    @Override public long pushBatch(IPatternDetails pattern,KeyCounter[] template,long copies){
        // Thunderbolt supplies a one-copy template and expects the unaccepted count.
        // pushCopies leaves that shared template unchanged on both success and refusal.
        return pushCopies(pattern,template,copies);
    }
}
