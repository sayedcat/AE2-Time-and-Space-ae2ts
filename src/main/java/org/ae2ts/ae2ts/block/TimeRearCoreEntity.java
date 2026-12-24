package org.ae2ts.ae2ts.block;
import appeng.api.networking.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
public final class TimeRearCoreEntity extends BlockEntity implements IInWorldGridNodeHost {
    private final IManagedGridNode node=GridHelper.createManagedNode(this,new IGridNodeListener<TimeRearCoreEntity>(){
        @Override public void onSaveChanges(TimeRearCoreEntity o,IGridNode n){o.setChanged();}
    }).setInWorldNode(true).setIdlePowerUsage(0).setExposedOnSides(java.util.EnumSet.allOf(Direction.class));
    private IGridConnection link;private AccessPortBlockEntity linked;
    public TimeRearCoreEntity(BlockPos p,BlockState s){super(AccessPortRegistration.REAR_ENTITY.get(),p,s);}
    @Override public IGridNode getGridNode(Direction side){return linked!=null&&linked.switchedOn()?node.getNode():null;}
    @Override public appeng.api.util.AECableType getCableConnectionType(Direction side){return appeng.api.util.AECableType.COVERED;}
    public void disconnect(){unlink();node.setExposedOnSides(java.util.EnumSet.noneOf(Direction.class));}
    private void unlink(){if(link!=null){link.destroy();link=null;}linked=null;}
    public static void tick(Level l,BlockPos p,BlockState s,TimeRearCoreEntity e){
        if(Math.floorMod(l.getGameTime()+p.asLong(),10)!=0)return;
        AccessPortBlockEntity found=null;
        for(var d:Direction.values()){
            var q=p.relative(d,15);
            if(l.hasChunkAt(q)&&l.getBlockEntity(q) instanceof AccessPortBlockEntity port
                    &&!port.isSpatialPort()&&port.switchedOn()&&RecursiveTimeEntropyBlueprint.rear(port).equals(p)&&port.isShellComplete()){
                if(found!=null){found=null;break;}found=port;
            }
        }
        if(found!=e.linked||found==null||found.isRemoved()||e.link!=null&&found.mainNode().getNode()!=e.link.getOtherSide(e.node.getNode())){e.unlink();}
        if(found==null){e.disconnect();return;}
        e.node.setExposedOnSides(java.util.EnumSet.allOf(Direction.class));
        if(!e.node.isReady()){e.node.setVisualRepresentation(s.getBlock().asItem());e.node.create(l,p);}
        if(found!=null&&e.link==null&&found.mainNode().getNode()!=null&&e.node.getNode()!=null){
            e.link=GridHelper.createConnection(e.node.getNode(),found.mainNode().getNode());e.linked=found;
        }
    }
    @Override public void setRemoved(){unlink();node.destroy();super.setRemoved();}
    @Override public void onChunkUnloaded(){unlink();node.destroy();super.onChunkUnloaded();}
    @Override protected void saveAdditional(CompoundTag t,HolderLookup.Provider r){super.saveAdditional(t,r);node.saveToNBT(t);}
    @Override protected void loadAdditional(CompoundTag t,HolderLookup.Provider r){super.loadAdditional(t,r);if(!node.isReady())node.loadFromNBT(t);}
}
