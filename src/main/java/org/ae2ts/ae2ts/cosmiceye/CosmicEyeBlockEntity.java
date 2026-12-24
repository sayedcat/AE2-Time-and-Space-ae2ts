package org.ae2ts.ae2ts.cosmiceye;

import appeng.api.networking.*;
import appeng.api.networking.security.IActionHost;
import appeng.api.config.Actionable;
import appeng.api.stacks.AEItemKey;
import appeng.me.helpers.MachineSource;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.block.CosmicEyeRegistration;
import org.ae2ts.ae2ts.substance.TimeKey;

public final class CosmicEyeBlockEntity extends BlockEntity implements IInWorldGridNodeHost,IActionHost {
    private IManagedGridNode node=createNode();
    private CompoundTag nodeSnapshot;
    private boolean dirty=true,formed;
    private long lastCheck=Long.MIN_VALUE,lastPulse=Long.MIN_VALUE;
    private IManagedGridNode createNode(){return GridHelper.createManagedNode(this,new IGridNodeListener<CosmicEyeBlockEntity>(){
        @Override public void onSaveChanges(CosmicEyeBlockEntity be,IGridNode n){be.setChanged();}
    }).setInWorldNode(true).setFlags().setIdlePowerUsage(0).setExposedOnSides(java.util.EnumSet.allOf(Direction.class));}
    public CosmicEyeBlockEntity(BlockPos pos,BlockState state){super(CosmicEyeSystems.ENTITY.get(),pos,state);}
    public IManagedGridNode mainNode(){return node;}
    @Override public IGridNode getActionableNode(){return node.getNode();}
    @Override public IGridNode getGridNode(Direction side){return node.getNode();}
    @Override public appeng.api.util.AECableType getCableConnectionType(Direction side){return appeng.api.util.AECableType.COVERED;}
    public void invalidate(){dirty=true;formed=false;}
    public boolean formed(){
        if(level==null||level.isClientSide||isRemoved()||!CosmicEyeStructure.loaded(level,worldPosition))return false;
        long now=level.getGameTime();
        if(dirty&&(lastCheck==Long.MIN_VALUE||now-lastCheck>=20)){
            lastCheck=now;dirty=false;formed=CosmicEyeStructure.matches(level,worldPosition);
        }
        return formed;
    }
    public boolean daytime(){return level!=null&&Math.floorMod(level.getDayTime(),24000)<12000;}
    public void tick(){
        if(level==null||level.isClientSide||isRemoved()||level.getServer().isStopped())return;
        if(!node.isReady()){node.setVisualRepresentation(CosmicEyeRegistration.ITEM.get());node.create(level,worldPosition);}
        long now=level.getGameTime();
        if(lastPulse==Long.MIN_VALUE){lastPulse=now;return;}
        if(now<lastPulse){lastPulse=now;return;}
        if(now-lastPulse<20)return;
        lastPulse=now;
        if(!formed()||!node.isActive()||node.getGrid()==null)return;
        var storage=node.getGrid().getStorageService().getInventory();var source=new MachineSource(this);
        storage.insert(AEItemKey.of(daytime()?Item.ModItem.ALPHA_POSITIVE_PARTICLE.get():Item.ModItem.BETA_NEGATIVE_PARTICLE.get()),1024,Actionable.MODULATE,source);
        storage.insert(TimeKey.INSTANCE,512000,Actionable.MODULATE,source);
    }
    @Override public void onLoad(){super.onLoad();invalidate();if(level!=null&&!level.isClientSide)CosmicEyeInvalidation.register(this);}
    private void stop(){CosmicEyeInvalidation.remove(this);if(nodeSnapshot==null){nodeSnapshot=new CompoundTag();node.saveToNBT(nodeSnapshot);}node.destroy();invalidate();}
    @Override public void setRemoved(){stop();super.setRemoved();}
    @Override public void onChunkUnloaded(){stop();super.onChunkUnloaded();}
    @Override public void clearRemoved(){super.clearRemoved();if(nodeSnapshot!=null){node=createNode();node.loadFromNBT(nodeSnapshot);nodeSnapshot=null;}invalidate();lastCheck=Long.MIN_VALUE;lastPulse=Long.MIN_VALUE;}
    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider registries){super.saveAdditional(tag,registries);if(nodeSnapshot!=null)tag.merge(nodeSnapshot);else node.saveToNBT(tag);}
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registries){super.loadAdditional(tag,registries);if(!node.isReady())node.loadFromNBT(tag);invalidate();}
}
