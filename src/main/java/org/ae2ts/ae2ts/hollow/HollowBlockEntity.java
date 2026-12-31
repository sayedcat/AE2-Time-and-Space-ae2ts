package org.ae2ts.ae2ts.hollow;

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

import org.ae2ts.ae2ts.provider.*;

public final class HollowBlockEntity extends BlockEntity {
    private boolean dirty=true,complete;
    private long visualStart=-1;
    private boolean clientFormed;
    private long lastAuditTick=Long.MIN_VALUE;
    private int auditCursor;
    private int workSide;
    // Old saves may still own unpaid inputs or already-paid products. Return both, without running another recipe.
    private final KeyCounter legacyReturns = new KeyCounter();
    private int legacySide;
    private final org.ae2ts.ae2ts.machine.TierNetworkWork work=new org.ae2ts.ae2ts.machine.TierNetworkWork(5);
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
        if (!legacyReturns.isEmpty()) return false;
        var current=provider();if(hasContents()&&(current==null||current.getMainNode().getGrid()!=inlet.getMainNode().getGrid()))return false;
        boolean accepted=work.accept(this,side,pattern,inputs);if(accepted){
            workSide=work.side();
        }return accepted;
    }
    public void tickImmediate(java.util.UUID owner){
        if(owner==null||!online())return;var inlet=provider();if(inlet==null)return;var grid=inlet.getMainNode().getGrid();
        if(org.ae2ts.ae2ts.crafting.ImmediateOrderContext.requested(grid,owner))work.tickImmediate(this,grid,new MachineSource(inlet),owner);
    }
    public HollowBlockEntity(BlockPos pos,BlockState state){super(HollowRegistration.ENTITY.get(),pos,state);}
    public Direction facing(){return getBlockState().getValue(HollowBlock.FACING);}
    public void invalidate(){dirty=true;}
    private boolean legacy;
    public boolean legacy(){return legacy;}
    public HollowBlueprint blueprint(){return legacy ? HollowBlueprint.legacy() : HollowBlueprint.open();}
    public HollowBlueprint buildPlan(){
        if (level == null || level.isClientSide || !dirty) return blueprint();
        return HollowStructure.legacyBase(level,worldPosition,facing(),legacy)
                ? HollowBlueprint.legacy() : HollowBlueprint.open();
    }

    public boolean formed(){
        if(level==null||level.isClientSide||isRemoved())return false;
        HollowInvalidation.register(this);
        long now=level.getGameTime();
        if(!dirty&&lastAuditTick==now)return complete;
        lastAuditTick=now;
        boolean previous=legacy;
        if(dirty)legacy=HollowStructure.legacyBase(level,worldPosition,facing(),legacy);
        var plan=blueprint();
        if(legacy!=previous)auditCursor=0;
        boolean loaded=plan.loaded(level,worldPosition,facing());
        if(loaded&&complete&&!dirty){
            // Multiple consumers share one bounded audit per tick. Air is checked on invalidation.
            var cells=plan.cells();
            for(int i=0;i<64;i++){
                var cell=cells.get(auditCursor++);
                if(auditCursor==cells.size())auditCursor=0;
                if(!HollowStructure.matchesCell(level,worldPosition,facing(),cell)){dirty=true;break;}
            }
        }
        if(dirty||!loaded){
            dirty=!loaded;
            boolean next=loaded&&HollowStructure.matchesLoaded(plan,level,worldPosition,facing());
            if(next!=complete||legacy!=previous){
                if(next&&(visualStart<0||complete&&legacy!=previous))visualStart=now;
                if(!next&&loaded)visualStart=-1;
                complete=next;
                auditCursor=0;
                setChanged();
                level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),2);
            }
        }
        return complete;
    }
    public appeng.blockentity.crafting.PatternProviderBlockEntity provider(int side){return level==null?null:HollowStructure.provider(level,worldPosition,facing(),side);}
    public appeng.blockentity.crafting.PatternProviderBlockEntity provider(){
        if (!legacyReturns.isEmpty()) return provider(legacySide);
        if(workSide!=0&&work.hasContents())return provider(workSide);
        var left=provider(-1);var right=provider(1);
        if(left!=null&&right!=null&&left.getMainNode().isActive()&&right.getMainNode().isActive())return (level.getGameTime()&1)==0?left:right;
        return left!=null&&(left.getMainNode().isActive()||right==null)?left:right;
    }
    public void refreshProviders(){for(int side:new int[]{-1,1}){var be=provider(side);if(be!=null)((ConjugatePatternProviderLogic)be.getLogic()).refreshFactoryMode();}}
    public boolean visualFormed(){return level!=null&&level.isClientSide?clientFormed:formed();}
    public long visualStart(){return visualStart;}
    @Override public net.minecraft.nbt.CompoundTag getUpdateTag(HolderLookup.Provider registries){var tag=new CompoundTag();tag.putBoolean("Formed",complete);tag.putBoolean("LegacyCube",legacy);tag.putLong("VisualStart",visualStart);return tag;}
    @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket(){return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);}
    @Override public void handleUpdateTag(CompoundTag tag,HolderLookup.Provider registries){clientFormed=tag.getBoolean("Formed");legacy=!tag.contains("LegacyCube")||tag.getBoolean("LegacyCube");visualStart=tag.getLong("VisualStart");}
    @Override public void onDataPacket(net.minecraft.network.Connection connection,net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket packet,HolderLookup.Provider registries){
        // NeoForge's default packet handler calls loadAdditional, not handleUpdateTag.
        // Visual packets intentionally contain no inventories or persistent work data.
        handleUpdateTag(packet.getTag(),registries);
    }
    public boolean online(){var be=provider();return formed()&&be!=null&&be.getMainNode().isActive();}
    public Component status(){return Component.translatable(!formed()?"message.ae2ts.hollow.incomplete":!online()?"message.ae2ts.hollow.offline":hasContents()?"message.ae2ts.hollow.working":"message.ae2ts.hollow.ready");}
    public void tick(){org.ae2ts.ae2ts.vector.work.WorkTimeAcceleration.tick(this,this::tickWork);}
    private void tickWork(){
        formed();refreshProviders();
        var be=provider();if(!online())return;
        if (!legacyReturns.isEmpty()) {
            MolecularUnweaver.flushProvider(this, legacyReturns, be);
            return;
        }
        work.tick(this,be.getMainNode().getGrid(),new MachineSource(be));workSide=work.side();
    }
    public static KeyCounter counter(List<GenericStack> stacks){var result=new KeyCounter();for(var stack:stacks)result.add(stack.what(),stack.amount());return result;}
    public boolean hasContents(){return work.hasContents() || !legacyReturns.isEmpty();}
    public int ticksLeft(){return work.ticksLeft();}
    public int ticksTotal(){return work.ticksTotal();}
    public int ticksDone(){return Math.max(0,ticksTotal()-ticksLeft());}
    public KeyCounter pendingReturns(){var result=work.pending();result.addAll(legacyReturns);return result;}
    public void dropPacked(){MolecularUnweaver.dropStock(this, legacyReturns);work.clear();workSide=0;setChanged();}
    @Override public void onLoad(){super.onLoad();if(deferredWork!=null&&level!=null){work.migrate(deferredWork,"Hollow",level.registryAccess(),level);deferredWork=null;}if(level!=null&&!level.isClientSide){invalidate();HollowInvalidation.register(this);}}
    @Override public void setRemoved(){super.setRemoved();HollowInvalidation.remove(this);refreshProviders();}
    @Override public void onChunkUnloaded(){HollowInvalidation.remove(this);super.onChunkUnloaded();}
    private CompoundTag deferredWork;
    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider registries){
        super.saveAdditional(tag,registries);tag.putInt("WorkSide",workSide);tag.putBoolean("LegacyCube",legacy);tag.putLong("VisualStart",visualStart);
        if(deferredWork!=null)tag.merge(deferredWork.copy());else work.save(tag,registries);
        if (!legacyReturns.isEmpty()) {
            tag.putInt("LegacyReturnSide", legacySide);
            tag.put("LegacyUnweaveReturns", MolecularUnweaver.write(legacyReturns, registries));
        }
    }
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registries){
        super.loadAdditional(tag,registries);workSide=tag.getInt("WorkSide");legacy=tag.getBoolean("LegacyCube");auditCursor=0;visualStart=tag.contains("VisualStart")?tag.getLong("VisualStart"):-1;dirty=true;
        if (tag.contains("MolecularUnweaving")) {
            var old = tag.getCompound("MolecularUnweaving");
            legacySide = old.getInt("Side");
            MolecularUnweaver.read(legacyReturns, old.getList("Input", Tag.TAG_COMPOUND), registries);
            var paid = new KeyCounter();
            MolecularUnweaver.read(paid, old.getList("Returns", Tag.TAG_COMPOUND), registries);
            legacyReturns.addAll(paid);
        } else {
            legacySide = tag.getInt("LegacyReturnSide");
            MolecularUnweaver.read(legacyReturns, tag.getList("LegacyUnweaveReturns", Tag.TAG_COMPOUND), registries);
        }
        if(level==null){deferredWork=tag.copy();work.load(tag,registries);}
        else {work.migrate(tag,"Hollow",registries,level);deferredWork=null;}
    }
}
