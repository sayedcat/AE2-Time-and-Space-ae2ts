package org.ae2ts.ae2ts.spatial;

import appeng.api.implementations.blockentities.PatternContainerGroup;
import appeng.api.inventories.InternalInventory;
import appeng.api.networking.*;
import appeng.api.stacks.AEItemKey;
import appeng.api.util.AECableType;
import appeng.helpers.patternprovider.PatternContainer;
import appeng.util.inv.AppEngInternalInventory;
import appeng.util.inv.filter.IAEItemFilter;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.block.AeUnitRegistration;

public final class SpatialModuleBlockEntity extends BlockEntity implements IInWorldGridNodeHost, PatternContainer, MenuProvider {
    public IManagedGridNode node=createNode();
    private IManagedGridNode createNode(){return GridHelper.createManagedNode(this,new IGridNodeListener<SpatialModuleBlockEntity>() {
        @Override public void onSaveChanges(SpatialModuleBlockEntity host,IGridNode n){host.setChanged();}
    }).setInWorldNode(true).setFlags(GridFlags.DENSE_CAPACITY).setIdlePowerUsage(0).setExposedOnSides(EnumSet.allOf(Direction.class));}
    private CompoundTag nodeSnapshot;
    public final AppEngInternalInventory patterns=new AppEngInternalInventory(null,isPattern()?512:0,1,new IAEItemFilter(){
        @Override public boolean allowInsert(InternalInventory inv,int slot,ItemStack stack){return SpatialPatternRules.accepts(stack);}
    }) {
        @Override protected void onContentsChanged(int slot){super.onContentsChanged(slot);revision++;setChanged();}
    };
    private long revision;
    public long revision(){return revision;}
    public void inventoryChanged(){revision++;setChanged();}
    public boolean isPattern(){return getBlockState().is(AeUnitRegistration.SPACETIME_PATTERN.block().get());}
    public SpatialModuleBlockEntity(BlockPos pos,BlockState state){super(SpatialRegistration.MODULE.get(),pos,state);}
    public static void tick(Level level,BlockPos pos,BlockState state,SpatialModuleBlockEntity be) {
        if(!level.isClientSide&&!be.node.isReady()) {
            be.node.setVisualRepresentation(state.getBlock().asItem());be.node.create(level,pos);
        }
    }
    @Override public IGridNode getGridNode(Direction side){return node.getNode();}
    @Override public AECableType getCableConnectionType(Direction side){return AECableType.DENSE_COVERED;}
    @Override public IGrid getGrid(){return node.getGrid();}
    @Override public boolean isVisibleInTerminal(){return isPattern();}
    @Override public InternalInventory getTerminalPatternInventory(){return patterns;}
    @Override public long getTerminalSortOrder(){return worldPosition.asLong();}
    @Override public PatternContainerGroup getTerminalGroup(){return new PatternContainerGroup(AEItemKey.of(getBlockState().getBlock().asItem()),getDisplayName(),List.of());}
    @Override public Component getDisplayName(){return isPattern()&&level!=null&&!level.isClientSide&&SpatialPatternGroup.find(this).controller()!=null?Component.translatable("gui.ae2ts.spatial.patterns_title"):getBlockState().getBlock().getName();}
    public boolean canOpen(){return isPattern()&&SpatialPatternGroup.find(this).controller()!=null;}
    @Override public AbstractContainerMenu createMenu(int id,Inventory inv,Player player){
        if(!canOpen())return null;var menu=new SpatialPatternMenu(id,inv,this);return menu.stillValid(player)?menu:null;
    }
    public void dropPatterns(){
        if(level==null||level.isClientSide)return;
        for(int i=0;i<patterns.size();i++) {
            var stack=patterns.getStackInSlot(i);patterns.setItemDirect(i,ItemStack.EMPTY);
            if(!stack.isEmpty())net.minecraft.world.Containers.dropItemStack(level,worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5,stack);
        }
    }
    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider registries){
        super.saveAdditional(tag,registries);node.saveToNBT(tag);if(isPattern())patterns.writeToNBT(tag,"Patterns",registries);
    }
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registries){
        super.loadAdditional(tag,registries);if(!node.isReady())node.loadFromNBT(tag);patterns.clear();patterns.readFromNBT(tag,"Patterns",registries);revision++;
    }
    private void stop(){if(node.isReady()){nodeSnapshot=new CompoundTag();node.saveToNBT(nodeSnapshot);}node.destroy();}
    @Override public void clearRemoved(){super.clearRemoved();if(nodeSnapshot!=null){node=createNode();node.loadFromNBT(nodeSnapshot);nodeSnapshot=null;}}
    @Override public void setRemoved(){stop();super.setRemoved();}
    @Override public void onChunkUnloaded(){stop();super.onChunkUnloaded();}
}
