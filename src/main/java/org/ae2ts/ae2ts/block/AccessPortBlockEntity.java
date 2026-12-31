package org.ae2ts.ae2ts.block;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class AccessPortBlockEntity extends BlockEntity implements net.minecraft.world.MenuProvider, appeng.api.networking.IInWorldGridNodeHost, appeng.api.networking.security.IActionHost {
    private boolean stopping;
    private appeng.api.networking.IManagedGridNode node = createManagedNode();
    private appeng.api.networking.IManagedGridNode createManagedNode(){return appeng.api.networking.GridHelper.createManagedNode(this,
            new appeng.api.networking.IGridNodeListener<AccessPortBlockEntity>() {
                @Override public void onSaveChanges(AccessPortBlockEntity owner, appeng.api.networking.IGridNode gridNode) { owner.setChanged(); }
                @Override public void onGridChanged(AccessPortBlockEntity owner, appeng.api.networking.IGridNode gridNode) { owner.onGridStateChanged(); }
                @Override public void onStateChanged(AccessPortBlockEntity owner, appeng.api.networking.IGridNode gridNode, State state) { owner.onGridStateChanged(); }
            }).setInWorldNode(true).setFlags(appeng.api.networking.GridFlags.REQUIRE_CHANNEL)
            .setIdlePowerUsage(1.0).setExposedOnSides(java.util.EnumSet.noneOf(net.minecraft.core.Direction.class));}
    private void onGridStateChanged() {
        if (stopping || level == null || level.isClientSide || isRemoved()) return;
        if (isTimePort() && craftingCpu != null) craftingCpu.refresh();
    }
    private boolean switchedOn;
    public boolean switchedOn(){return switchedOn;}
    public void setSwitchedOn(boolean on){
        if(level==null||level.isClientSide||isSpatialPort()||switchedOn==on)return;
        switchedOn=on;shellBuilt=false;shellCheckTick=Long.MIN_VALUE;cubeAnimationStartTick=-1;storedCapacity=TimeCubeCapacity.Snapshot.EMPTY;
        if(!on){detachCraftingCpu();node.setExposedOnSides(java.util.EnumSet.noneOf(net.minecraft.core.Direction.class));}
        var rear=RecursiveTimeEntropyBlueprint.rear(this);
        if(level.hasChunkAt(rear)&&level.getBlockEntity(rear) instanceof TimeRearCoreEntity core)core.disconnect();
        setChanged();level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);
    }
    private CompoundTag spatialNodeSnapshot;
    private void stopSpatialNode(){
        if(spatial==null)return;
        if(node.isReady()){spatialNodeSnapshot=new CompoundTag();node.saveToNBT(spatialNodeSnapshot);}
        spatial.stop();
    }
    @Override public void clearRemoved(){
        stopping = false;
        super.clearRemoved();
        if(spatial!=null&&spatialNodeSnapshot!=null){
            node=createManagedNode().setFlags(appeng.api.networking.GridFlags.REQUIRE_CHANNEL,appeng.api.networking.GridFlags.DENSE_CAPACITY);
            node.loadFromNBT(spatialNodeSnapshot);spatialNodeSnapshot=null;spatial.attachNode();
        }
    }
    private TimeArrayCraftingCpu craftingCpu;
    private org.ae2ts.ae2ts.spatial.SpatialCraftingEngine spatial;
    public boolean isSpatialPort(){return getBlockState().is(AccessPortRegistration.SPATIAL_GEOMETRY.block().get());}
    public org.ae2ts.ae2ts.spatial.SpatialCraftingEngine spatial(){return spatial;}
    private boolean spatialVisualFormed;
    private long spatialVisualStart=-1;
    public boolean spatialVisualFormed(){return isSpatialPort()&&spatialVisualFormed;}
    public long spatialVisualStart(){return spatialVisualStart;}
    public void syncSpatialVisuals(boolean formed,long start){
        if(level==null||level.isClientSide||spatialVisualFormed==formed&&spatialVisualStart==start)return;
        spatialVisualFormed=formed;spatialVisualStart=start;
        level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
    }
    public TimeArrayCraftingCpu craftingCpu() {
        if(craftingCpu==null)craftingCpu=new TimeArrayCraftingCpu(this);
        return craftingCpu;
    }
    public void detachCraftingCpu() { if(craftingCpu!=null)craftingCpu.detach(); }
    public void releaseCraftingCpu() { if(craftingCpu!=null)craftingCpu.release(); }
    boolean replacesTimePortDrop() { return isTimePort() && craftingCpu!=null && craftingCpu.replacesPortDrop(); }
    @Override public appeng.api.networking.IGridNode getActionableNode() { return node.getNode(); }
    private boolean isTimePort() { return getBlockState().is(AccessPortRegistration.TIME_CUBE.block().get()); }
    public appeng.api.networking.IManagedGridNode mainNode() { return node; }
    @Override public appeng.api.networking.IGridNode getGridNode(net.minecraft.core.Direction side) { return isSpatialPort()||switchedOn?node.getNode():null; }
    @Override public appeng.api.util.AECableType getCableConnectionType(net.minecraft.core.Direction side) {
        return isSpatialPort()?appeng.api.util.AECableType.DENSE_COVERED:appeng.api.util.AECableType.COVERED;
    }
    public static boolean hasExternalNetwork(appeng.api.networking.IGrid grid) {
        if (grid == null) return false;
        for (var owner : grid.getMachineClasses()) {
            if (owner == AccessPortBlockEntity.class
                    || owner == TimeRearCoreEntity.class
                    || owner == org.ae2ts.ae2ts.spatial.SpatialModuleBlockEntity.class
                    || appeng.api.implementations.parts.ICablePart.class.isAssignableFrom(owner)
                    || appeng.blockentity.networking.CableBusBlockEntity.class.isAssignableFrom(owner)) {
                continue;
            }
            return true;
        }
        return false;
    }
    public boolean networkOnline() {
        var actual = node.getNode();
        return isTimePort() && switchedOn && actual != null
                && !actual.getConnections().isEmpty()
                && hasExternalNetwork(actual.getGrid())
                && actual.isOnline();
    }
    public boolean networkReadyForCpu() {
        var actual = node.getNode();
        return isTimePort() && switchedOn && actual != null && actual.getGrid() != null
                && !actual.getConnections().isEmpty()
                && hasExternalNetwork(actual.getGrid())
                && actual.isPowered() && actual.meetsChannelRequirements();
    }
    /** Display-only aggregate used by Jade; it never participates in CPU routing. */
    public boolean deviceOnline() { return cubeAnimationFormed() && networkOnline(); }
    @Override public void setRemoved() { stopping = true; TimeArrayImmediateInvalidation.remove(this); detachCraftingCpu(); stopSpatialNode(); node.destroy(); super.setRemoved(); }
    @Override public void onChunkUnloaded() { stopping = true; TimeArrayImmediateInvalidation.remove(this); detachCraftingCpu(); stopSpatialNode(); node.destroy(); super.onChunkUnloaded(); }
    public final TimeArrayModules modules=new TimeArrayModules(this);
    public void modulesChanged(){
        // Inventory callbacks must not scan the full array or send nested BE updates.
        storedCapacity=TimeCubeCapacity.Snapshot.EMPTY;
        craftingCpu().capacityChanged();
    }
    public void invalidateShell(){shellCheckTick=Long.MIN_VALUE;craftingCpu().invalidateImmediateExecution();}
    public int installed(int slot){return modules.getItem(slot).getCount();}
    public boolean modulesReady(){int core=RecursiveTimeEntropyBlueprint.core(this);for(int i=0;i<4;i++)if(!modules.getItem(i).isEmpty()&&!modules.canPlaceItem(i,modules.getItem(i)))return false;return core>=0&&installed(3)==50&&installed(0)+installed(1)+installed(2)<=26&&(installed(2)==0||core>=2&&installed(2)<=4);}
    public void dropModules(){modules.dropAll();}
    private boolean shellBuilt;
    private long shellCheckTick = Long.MIN_VALUE;
    private long cubeAnimationStartTick = -1;
    // The access port is the controller: this is the last server-authoritative
    // snapshot read from the head cube, used by its AE CPU.
    private TimeCubeCapacity.Snapshot storedCapacity = TimeCubeCapacity.Snapshot.EMPTY;
    public AccessPortBlockEntity(net.minecraft.core.BlockPos pos, BlockState state) {
        super(AccessPortRegistration.ENTITY.get(), pos, state);
        if(isSpatialPort()){
            node.setFlags(appeng.api.networking.GridFlags.REQUIRE_CHANNEL,appeng.api.networking.GridFlags.DENSE_CAPACITY);
            spatial=org.ae2ts.ae2ts.spatial.SpatialCraftingEngine.create(this);
        }
    }
    @Override public net.minecraft.network.chat.Component getDisplayName() {
        return net.minecraft.network.chat.Component.translatable(isSpatialPort()?"gui.ae2ts.spatial.title":"block.ae2ts.time_cube_access_port");
    }
    @Override public net.minecraft.world.inventory.AbstractContainerMenu createMenu(int id,
            net.minecraft.world.entity.player.Inventory inventory, net.minecraft.world.entity.player.Player player) {
        if(isSpatialPort())return new org.ae2ts.ae2ts.spatial.SpatialPortMenu(id,inventory,this);
        return getBlockState().is(AccessPortRegistration.TIME_CUBE.block().get()) ? new TimeAccessPortMenu(id, inventory, this) : null;
    }
    public boolean shellBuilt() { return shellBuilt; }
    public boolean cubeAnimationFormed() { return shellBuilt && cubeAnimationStartTick >= 0; }
    public long cubeAnimationStartTick() { return cubeAnimationStartTick; }
    /** Check on the server, without loading chunks; all clients share one persistent start tick. */
    public static void serverTick(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos,
            BlockState state, AccessPortBlockEntity port) {
        if (level.isClientSide) return;
        if(port.isSpatialPort()){
            port.node.setExposedOnSides(java.util.EnumSet.allOf(net.minecraft.core.Direction.class));
            if(!port.node.isReady()){port.node.setVisualRepresentation(AccessPortRegistration.SPATIAL_GEOMETRY.item().get());port.node.create(level,pos);}
            port.spatial.tick();return;
        }
        if(!port.switchedOn){
            port.modules.recoverExtras();
            return;
        }
        port.node.setExposedOnSides(java.util.EnumSet.allOf(net.minecraft.core.Direction.class));
        if (port.isTimePort() && !port.node.isReady()) {
            port.node.setVisualRepresentation(AccessPortRegistration.TIME_CUBE.item().get());
            port.node.create(level, pos);
        }
        if (Math.floorMod(level.getGameTime() + pos.asLong(), 10) != 0) return;
        port.refreshCubeAnimation();
        port.craftingCpu().refresh();
        if (Math.floorMod(level.getGameTime() + pos.asLong(), 20) == 0) port.craftingCpu().retryReturns();
    }
    public boolean refreshCubeAnimation() {
        if (level == null || level.isClientSide) return cubeAnimationFormed();
        if(!switchedOn)return false;
        if(isTimePort())TimeArrayImmediateInvalidation.register(this);
        boolean formed = getBlockState().is(AccessPortRegistration.TIME_CUBE.block().get())
                && isShellComplete() && modulesReady();
        if (formed != (cubeAnimationStartTick >= 0)) {
            cubeAnimationStartTick = formed ? level.getGameTime() : -1;
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
        storedCapacity = formed ? new TimeCubeCapacity.Snapshot(RecursiveTimeEntropyBlueprint.core(this),installed(0),installed(1),true) : TimeCubeCapacity.Snapshot.EMPTY;
        if(isTimePort())craftingCpu().capacityChanged();
        return formed;
    }
    public TimeCubeCapacity.Snapshot cubeCapacity() {
        return level != null && !level.isClientSide && cubeAnimationFormed()
                ? storedCapacity : TimeCubeCapacity.Snapshot.EMPTY;
    }
    /** Validate real blueprint cells; historical scheduler flags do not authorize access. */
    public boolean refreshShellState() {
        if (level == null || level.isClientSide) return shellBuilt;
        if(!switchedOn)return false;
        boolean complete = getBlockState().is(AccessPortRegistration.TIME_CUBE.block().get());
        var front=worldPosition.relative(getBlockState().getValue(AccessPortBlock.FACING));
        complete &= level.hasChunkAt(front) && level.getBlockState(front).isAir();
        if (complete) for (var cell : RecursiveTimeEntropyBlueprint.cells(getBlockState())) {
            var pos = worldPosition.offset(cell.offset());
            if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)
                    || !level.hasChunkAt(pos) || !RecursiveTimeEntropyBlueprint.matches(level.getBlockState(pos),cell,getBlockState())) {
                complete = false; break;
            }
        }
        shellCheckTick = level.getGameTime();
        if(shellBuilt&&!complete){setSwitchedOn(false);return false;}
        if (shellBuilt != complete) {
            shellBuilt = complete; setChanged();
            if (!complete) cubeAnimationStartTick = -1;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
        return complete;
    }
    public boolean isShellComplete() {
        if (level == null || !switchedOn) return false;
        if (!level.isClientSide && shellCheckTick != level.getGameTime()) return refreshShellState();
        return shellBuilt;
    }
    public String jadeStatusKey() { return shellBuilt ? "jade.ae2ts.entropy_array.partial" : "jade.ae2ts.entropy_array.waiting"; }
    public void markShellBuilt() {
        shellBuilt = switchedOn;
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }
    public int distanceToGround() {
        if (level == null) return 0;
        // Ignore the controller and its quartz support, which belong to the array.
        // Measure from the port bottom to the top of the first solid ground below.
        var probe = worldPosition.below(2).mutable();
        while (probe.getY() >= level.getMinBuildHeight()) {
            var state = level.getBlockState(probe);
            if (state.isFaceSturdy(level, probe, net.minecraft.core.Direction.UP))
                return worldPosition.getY() - (probe.getY() + 1);
            probe.move(net.minecraft.core.Direction.DOWN);
        }
        return -1;
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("SwitchedOn",switchedOn);
        tag.put("EmbeddedModules",modules.createTag(registries));
        tag.putBoolean("ShellBuilt", shellBuilt);
        tag.putLong("CubeAnimationStart", cubeAnimationStartTick);
        if (storedCapacity.available()) {
            tag.putInt("CubeCore", storedCapacity.coreIndex());
            tag.putInt("CubeMemory", storedCapacity.memoryUnits());
            tag.putInt("CubeParallel", storedCapacity.parallelUnits());
            tag.putBoolean("CubeEntropy", storedCapacity.entropyComplete());
        }
        if (isTimePort()) {
            node.saveToNBT(tag);
            if(craftingCpu!=null)craftingCpu.save(tag,registries);
        }
        if(spatial!=null){node.saveToNBT(tag);spatial.save(tag,registries);}
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        switchedOn=tag.getBoolean("SwitchedOn");
        modules.load(tag.getList("EmbeddedModules",10),registries);
        if(spatial!=null){if(!node.isReady())node.loadFromNBT(tag);spatial.load(tag,registries);}
        if (isTimePort() && !node.isReady()) node.loadFromNBT(tag);
        if(isTimePort() && (level==null || !level.isClientSide))craftingCpu().load(tag,registries);
        shellBuilt = level != null && level.isClientSide && tag.getBoolean("ShellBuilt"); // Servers revalidate historical shells.
        cubeAnimationStartTick = level!=null&&level.isClientSide&&tag.contains("CubeAnimationStart")?tag.getLong("CubeAnimationStart"):-1;
        spatialVisualFormed=tag.getBoolean("SpatialVisualFormed");
        spatialVisualStart=tag.contains("SpatialVisualStart")?tag.getLong("SpatialVisualStart"):-1;
        storedCapacity = TimeCubeCapacity.Snapshot.EMPTY;
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) { var tag=new CompoundTag();tag.putBoolean("SwitchedOn",switchedOn);tag.putBoolean("ShellBuilt",shellBuilt);tag.putLong("CubeAnimationStart",cubeAnimationStartTick);tag.putBoolean("SpatialVisualFormed",spatialVisualFormed);tag.putLong("SpatialVisualStart",spatialVisualStart);return tag; }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}


