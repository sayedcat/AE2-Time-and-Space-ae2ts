package org.ae2ts.ae2ts.neural;

import java.util.EnumSet;
import appeng.api.networking.*;
import appeng.api.util.AECableType;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Standard eight-channel, six-sided AE conductor with a persistent node identity. */
public final class SympatheticBlockEntity extends BlockEntity implements IInWorldGridNodeHost,appeng.api.networking.security.IActionHost {
    public IManagedGridNode node=createNode();
    private CompoundTag nodeSnapshot;
    public SympatheticBlockEntity(BlockPos pos,BlockState state){super(SympatheticRegistration.ENTITY.get(),pos,state);}
    private IManagedGridNode createNode(){
        return GridHelper.createManagedNode(this,new IGridNodeListener<SympatheticBlockEntity>(){
            @Override public void onSaveChanges(SympatheticBlockEntity host,IGridNode node){host.setChanged();}
        }).setInWorldNode(true).setIdlePowerUsage(0).setExposedOnSides(EnumSet.allOf(Direction.class));
    }
    public static void tick(Level level,BlockPos pos,SympatheticBlockEntity be){
        if(!level.isClientSide&&!be.node.isReady()){
            be.node.setVisualRepresentation(SympatheticRegistration.ITEM.get());be.node.create(level,pos);
        }
    }
    public boolean online(){return !isRemoved()&&node.isOnline();}
    @Override public IGridNode getActionableNode(){return node.getNode();}
    @Override public IGridNode getGridNode(Direction side){return node.getNode();}
    @Override public AECableType getCableConnectionType(Direction side){return AECableType.COVERED;}
    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider registries){super.saveAdditional(tag,registries);node.saveToNBT(tag);}
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registries){super.loadAdditional(tag,registries);if(!node.isReady())node.loadFromNBT(tag);}
    private void stop(){if(node.isReady()){nodeSnapshot=new CompoundTag();node.saveToNBT(nodeSnapshot);}node.destroy();}
    @Override public void clearRemoved(){
        super.clearRemoved();
        if(nodeSnapshot!=null){node=createNode();node.loadFromNBT(nodeSnapshot);nodeSnapshot=null;}
    }
    @Override public void setRemoved(){stop();super.setRemoved();}
    @Override public void onChunkUnloaded(){stop();super.onChunkUnloaded();}
}
