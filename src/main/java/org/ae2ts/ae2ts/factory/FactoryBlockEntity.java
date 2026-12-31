package org.ae2ts.ae2ts.factory;

import java.util.*;
import appeng.api.config.*;
import appeng.api.stacks.*;
import appeng.me.helpers.MachineSource;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.block.SpacetimeFactoryNucleusBlock;
import org.ae2ts.ae2ts.provider.*;

public final class FactoryBlockEntity extends BlockEntity {
    private boolean dirty=true,complete;
    private long nextCheck;
    private final org.ae2ts.ae2ts.machine.TierNetworkWork work=new org.ae2ts.ae2ts.machine.TierNetworkWork(4);
    public long stackCapacity(){return work.capacity();}
    public long concurrentRecipeLimit(){return work.taskLimit();}
    public int activeRecipes(){return work.taskCount();}
    public java.util.List<org.ae2ts.ae2ts.machine.TierNetworkWork.TaskView> taskViews(int offset,int limit){return work.taskViews(offset,limit);}
    public boolean controlTask(UUID id, org.ae2ts.ae2ts.machine.ProcessingTask.Action action) {
        return work.control(this, id, action);
    }
    public org.ae2ts.ae2ts.machine.TierNetworkWork recall(java.util.UUID owner){var recalled=work.recall(this,owner);workSide=work.side();return recalled;}
    public boolean acceptOrder(appeng.blockentity.crafting.PatternProviderBlockEntity inlet,appeng.api.crafting.IPatternDetails pattern,KeyCounter[] inputs){
        if(!formed()||!inlet.getMainNode().isActive()||!pattern.supportsPushInputsToExternalInventory())return false;
        int side=inlet==provider(-1)?-1:inlet==provider(1)?1:0;if(side==0)return false;
        var current=provider();if(hasContents()&&(current==null||current.getMainNode().getGrid()!=inlet.getMainNode().getGrid()))return false;
        boolean accepted=work.accept(this,side,pattern,inputs);if(accepted){
            workSide=work.side();
        }return accepted;
    }
    public void tickImmediate(java.util.UUID owner){
        if(owner==null||!online())return;var inlet=provider();if(inlet==null)return;var grid=inlet.getMainNode().getGrid();
        if(org.ae2ts.ae2ts.crafting.ImmediateOrderContext.requested(grid,owner))work.tickImmediate(this,grid,new MachineSource(inlet),owner);
    }
    public FactoryBlockEntity(BlockPos pos,BlockState state){super(FactoryRegistration.ENTITY.get(),pos,state);}
    public Direction facing(){return getBlockState().getValue(SpacetimeFactoryNucleusBlock.FACING);}
    public void invalidate(){dirty=true;}
    public boolean formed(){
        if(level==null||level.isClientSide||isRemoved())return false;
        FactoryInvalidation.register(this);
        if(!FactoryStructure.loaded(level,worldPosition,facing())){complete=false;dirty=true;return false;}
        if(dirty||level.getGameTime()>=nextCheck){
            dirty=false;nextCheck=level.getGameTime()+20;
            complete=FactoryStructure.matches(level,worldPosition,facing());
        }
        return complete;
    }
    private int workSide;
    public appeng.blockentity.crafting.PatternProviderBlockEntity provider(int side){return level==null?null:FactoryStructure.provider(level,worldPosition,facing(),side);}
    public appeng.blockentity.crafting.PatternProviderBlockEntity provider(){
        if(workSide!=0&&hasContents())return provider(workSide);
        var left=provider(-1);var right=provider(1);
        if(left!=null&&right!=null&&left.getMainNode().isActive()&&right.getMainNode().isActive())return (level.getGameTime()&1)==0?left:right;
        return left!=null&&(left.getMainNode().isActive()||right==null)?left:right;
    }
    public void refreshProviders(){for(int side:new int[]{-1,1}){var be=provider(side);if(be!=null)((ConjugatePatternProviderLogic)be.getLogic()).refreshFactoryMode();}}
    public boolean online(){var be=provider();return formed()&&be!=null&&be.getMainNode().isActive();}
    public Component status(){return Component.translatable(!formed()?"message.ae2ts.factory.incomplete":!online()?"message.ae2ts.factory.offline":hasContents()?"message.ae2ts.factory.working":"message.ae2ts.factory.ready");}
    public void tick(){
        org.ae2ts.ae2ts.vector.work.WorkTimeAcceleration.tick(this,this::tickWork);
    }
    private void tickWork(){
        formed();refreshProviders();var be=provider();if(!online())return;
        work.tick(this,be.getMainNode().getGrid(),new MachineSource(be));workSide=work.side();
    }
    public static KeyCounter counter(List<GenericStack> stacks){var result=new KeyCounter();for(var stack:stacks)result.add(stack.what(),stack.amount());return result;}
    public boolean hasContents(){return work.hasContents();}
    public int ticksLeft(){return work.ticksLeft();}
    public int ticksTotal(){return work.ticksTotal();}
    public int ticksDone(){return Math.max(0,ticksTotal()-ticksLeft());}
    public KeyCounter pendingReturns(){return work.pending();}
    public void dropPacked(){work.clear();workSide=0;setChanged();}
    @Override public void onLoad(){super.onLoad();if(deferredWork!=null&&level!=null){work.migrate(deferredWork,"Factory",level.registryAccess(),level);deferredWork=null;}if(level!=null&&!level.isClientSide){invalidate();FactoryInvalidation.register(this);}}
    @Override public void setRemoved(){super.setRemoved();FactoryInvalidation.remove(this);refreshProviders();}
    @Override public void onChunkUnloaded(){FactoryInvalidation.remove(this);super.onChunkUnloaded();}
    private CompoundTag deferredWork;
    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider registries){
        super.saveAdditional(tag,registries);tag.putInt("WorkSide",workSide);
        if(deferredWork!=null)tag.merge(deferredWork.copy());else work.save(tag,registries);
    }
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registries){
        super.loadAdditional(tag,registries);workSide=tag.getInt("WorkSide");dirty=true;
        if(level==null){deferredWork=tag.copy();work.load(tag,registries);}
        else {work.migrate(tag,"Factory",registries,level);deferredWork=null;}
    }
}
