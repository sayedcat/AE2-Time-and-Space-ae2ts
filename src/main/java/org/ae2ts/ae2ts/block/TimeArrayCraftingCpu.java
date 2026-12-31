package org.ae2ts.ae2ts.block;

import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.security.IActionSource;
import appeng.crafting.CraftingLink;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import appeng.me.helpers.MachineSource;
import appeng.me.service.CraftingService;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import org.ae2ts.ae2ts.mixin.CraftingServiceAccessor;

/** Persistent dynamically allocated AE executors sharing one access port capacity and operation budget. */
public final class TimeArrayCraftingCpu {
    public static final int EULER_DISPATCH_PER_TICK = 65_536;
    private final AccessPortBlockEntity port;
    public final CraftingCPUCluster cluster;
    private final IActionSource source;
    private IGrid attached;
    private TimeCubeCapacity.Snapshot capacity = TimeCubeCapacity.Snapshot.EMPTY;
    private boolean loading;
    private boolean submitting, advertised;
    private CompoundTag pending;
    private final TimeArrayCraftingCpu parent;
    private final TimeArrayReturns returns;
    private boolean droppedPort;
    private final java.util.List<TimeArrayCraftingCpu> children=new java.util.ArrayList<>();
    private long reservedBytes;
    private long serial,nextSerial=1;
    private final long[] operationTicks={Long.MIN_VALUE,Long.MIN_VALUE,Long.MIN_VALUE};
    private final int[] operations=new int[3];
    private long personalTick=Long.MIN_VALUE;
    private boolean externalHandoff;
    public void beginExternalHandoff(){root().externalHandoff=true;}
    public void endExternalHandoff(){root().externalHandoff=false;}
    private int personalOperations;
    public boolean isPool(){return parent==null;}
    public boolean isSubmitting(){return submitting;}
    public java.util.List<TimeArrayCraftingCpu> tasks(){return java.util.List.copyOf(children);}
    private TimeArrayCraftingCpu root(){return parent==null?this:parent;}
    public TimeArrayCraftingCpu pool(){return root();}
    public long freeMemory(){
        if (euler()) return Long.MAX_VALUE;
        long remaining=capacity.memoryBytes();
        for(var child:children)remaining=Math.max(0,remaining-child.reservedBytes);
        return remaining;
    }
    public boolean euler() { return root().capacity.available() && root().capacity.euler(); }
    private long immediateCheckTick=Long.MIN_VALUE;
    private boolean immediateReady;
    public void invalidateImmediateExecution(){root().immediateCheckTick=Long.MIN_VALUE;}
    public boolean immediateExecutionReady(boolean force) {
        var pool=root();var level=port.getLevel();
        if (level==null||level.isClientSide||isPool())return false;
        if(force||pool.immediateCheckTick==Long.MIN_VALUE||level.getGameTime()-pool.immediateCheckTick>=10) {
            port.refreshCubeAnimation();
            pool.immediateCheckTick=level.getGameTime();
            pool.immediateReady=port.cubeAnimationFormed()&&pool.capacity.coreIndex()>=2
                    &&port.installed(2)==4;
        }
        return !port.isRemoved()&&pool.immediateReady&&active()&&cluster.isBusy();
    }
    private boolean reservationsFit() {
        if (euler()) return true;
        long remaining = root().capacity.memoryBytes();
        for (var child : root().children) {
            if (child.reservedBytes > remaining) return false;
            remaining -= child.reservedBytes;
        }
        return true;
    }
    public appeng.api.networking.crafting.ICraftingSubmitResult submit(appeng.api.networking.IGrid grid,
            appeng.api.networking.crafting.ICraftingPlan plan,IActionSource src,
            appeng.api.networking.crafting.ICraftingRequester requester){
        // A terminal may submit between the port's ten-tick structural scans.
        // The port is authoritative, so take a fresh head-cube snapshot at the
        // actual admission boundary instead of relying on an animation flag or
        // a stale CPU-local value.
        if (isPool() && port.getLevel() != null && !port.getLevel().isClientSide)
            port.refreshCubeAnimation();
        refresh();
        var actualNode=node();
        var actualGrid=actualNode==null?null:actualNode.getGrid();
        // The terminal can retain a CPU object across an AE grid merge/split.
        // The access port is authoritative, so submit against its current grid
        // instead of rejecting the stale service-grid reference as offline.
        if(!active()||actualGrid==null||actualGrid!=grid)return appeng.crafting.execution.CraftingSubmitResult.CPU_OFFLINE;
        grid=actualGrid;
        if(plan.simulation())return appeng.crafting.execution.CraftingSubmitResult.INCOMPLETE_PLAN;
        if(plan.bytes()<0||plan.bytes()>freeMemory())return appeng.crafting.execution.CraftingSubmitResult.CPU_TOO_SMALL;
        var child=new TimeArrayCraftingCpu(port,this,Math.max(1,plan.bytes()),nextSerial++);
        if(child.reservedBytes>freeMemory())return appeng.crafting.execution.CraftingSubmitResult.CPU_TOO_SMALL;
        children.add(child);
        child.submitting=true;
        try {
            var result=child.cluster.submitJob(actualGrid,plan,src,requester);
            if(result.successful()){
                child.refresh();
                // CraftingService ticks only clusters in its registered CPU
                // set. Register each split task after its native job owns the
                // plan, while retaining the root as the remaining-capacity
                // entry.
                child.register(actualGrid);
                dirty();
            }else children.remove(child);
            return result;
        } catch(RuntimeException failure) {
            // Retain a partially initialized task if it already owns materials; never orphan its buffer.
            if(child.drained())children.remove(child);else{child.refresh();dirty();}
            throw failure;
        } finally {child.submitting=false;}
    }
    public appeng.api.networking.crafting.ICraftingSubmitResult submitExact(appeng.api.networking.IGrid grid,
            org.ae2ts.ae2ts.crafting.amount.ExactCraftingPlan plan,IActionSource src){
        return submitExact(grid,plan,src,null);
    }
    public appeng.api.networking.crafting.ICraftingSubmitResult submitExact(appeng.api.networking.IGrid grid,
            org.ae2ts.ae2ts.crafting.amount.ExactCraftingPlan plan,IActionSource src,
            appeng.api.networking.crafting.ICraftingRequester requester){
        if (isPool() && port.getLevel() != null && !port.getLevel().isClientSide)
            port.refreshCubeAnimation();
        refresh();
        var actualNode=node();
        var actualGrid=actualNode==null?null:actualNode.getGrid();
        if(!active()||actualGrid==null||actualGrid!=grid)return appeng.crafting.execution.CraftingSubmitResult.CPU_OFFLINE;
        var bytes=plan.bytes().asLong();
        if(plan.bytes().signum()<0 || (!euler() && (bytes.isEmpty()||Math.max(1,bytes.getAsLong())>freeMemory())))
            return appeng.crafting.execution.CraftingSubmitResult.CPU_TOO_SMALL;
        long reservation=bytes.isPresent()?Math.max(1,bytes.getAsLong()):Long.MAX_VALUE;
        var child=new TimeArrayCraftingCpu(port,this,reservation,nextSerial++);children.add(child);
        child.submitting=true;
        try {
            var result=org.ae2ts.ae2ts.crafting.amount.ExactCpuJob.submit(child.cluster,actualGrid,plan,src,requester);
            if(result.successful()){
                child.refresh();
                // Exact jobs use the same native shell as ordinary plans, but
                // the exact path can return before the regular CraftingService
                // CPU enumeration runs. Advertise the child immediately so a
                // terminal/listener sees the newly allocated executor and its
                // reserved memory without waiting for the next service tick.
                if (child.active() && actualGrid != null) child.register(actualGrid);
                dirty();
            }else children.remove(child);
            return result;
        } catch(RuntimeException failure) {
            if(child.drained())children.remove(child);else{child.refresh();dirty();}
            throw failure;
        } finally {child.submitting=false;}
    }
    /** Shared rolling AE operation window plus per-task fair share; splitting never duplicates throughput. */
    public boolean hasDispatchWork(){
        if(!cluster.isBusy()||cluster.craftingLogic.isJobSuspended())return false;
        var exact=org.ae2ts.ae2ts.crafting.amount.ExactCpuJob.get(cluster.craftingLogic);
        if(exact!=null)return !exact.tasks.isEmpty();
        var job=((org.ae2ts.ae2ts.mixin.CraftingCpuLogicAccessor)cluster.craftingLogic).ae2ts$getJob();
        return job!=null&&!((org.ae2ts.ae2ts.mixin.ExecutingCraftingJobAccessor)job).ae2ts$getTasks().isEmpty();
    }
    public long dispatchTimeAllowance(){
        int count=0;for(var child:root().children)if(child.hasDispatchWork())count++;
        return Math.max(1,org.ae2ts.ae2ts.crafting.ArrayDispatchWork.NANOS_PER_TICK/Math.max(1,count));
    }
    public int operationBudget(){
        if(isPool()||root().externalHandoff||!active()||!cluster.isBusy())return 0;
        var pool=root();long now=port.getLevel().getGameTime();
        if(personalTick!=now){personalTick=now;personalOperations=0;}
        int window=euler()?1:3;
        long used=0;for(int i=0;i<3;i++)if(pool.operationTicks[i]>now-window)used+=pool.operations[i];
        int count=0,index=-1;
        for(var child:pool.children)if(child.hasDispatchWork()){
            if(child==this)index=count;
            count++;
        }
        if(index<0)return 0;
        int total=(int)Math.min(euler()?EULER_DISPATCH_PER_TICK:Integer.MAX_VALUE,pool.parallelism());
        int rotated=Math.floorMod((long)index-now,count);
        int share=total/count+(rotated<total%count?1:0);
        return (int)Math.max(0,Math.min((long)share-personalOperations,(long)total-used));
    }
    public void usedOperations(int n){
        if(n<=0||isPool())return;
        var pool=root();long now=port.getLevel().getGameTime();int slot=Math.floorMod(now,3);
        if(pool.operationTicks[slot]!=now){pool.operationTicks[slot]=now;pool.operations[slot]=0;}
        pool.operations[slot]+=n;personalOperations+=n;
    }
    private boolean drained(){
        return !submitting&&!cluster.isBusy()&&cluster.craftingLogic.getInventory().list.isEmpty()
                && org.ae2ts.ae2ts.crafting.amount.ExactCpuJob.get(cluster)==null;
    }
    public TimeArrayCraftingCpu(AccessPortBlockEntity port) {
        this(port,null,0,0);
    }
    private TimeArrayCraftingCpu(AccessPortBlockEntity port,TimeArrayCraftingCpu parent,long bytes,long serial){
        this.port = port;this.parent=parent;reservedBytes=bytes;this.serial=serial;
        returns = parent == null ? new TimeArrayReturns() : parent.returns;
        source = new MachineSource(port);
        cluster = new CraftingCPUCluster(port.getBlockPos(), port.getBlockPos());
        ((TimeArrayCpuBridge)(Object)cluster).ae2ts$arrayHost(this);
    }
    public AccessPortBlockEntity port() { return port; }
    /** Stable across task save/load; pool serial zero is distinct from every child. */
    public String stableIdentity() {
        return "ae2ts:time_array:" + port.getLevel().dimension().location() + ":"
                + port.getBlockPos().asLong() + ":" + serial;
    }
    public IGridNode node() { return port.isRemoved() ? null : port.mainNode().getNode(); }
    public IActionSource source() { return source; }
    public long memory() { return euler()?Long.MAX_VALUE:isPool()?freeMemory():reservedBytes; }
    public long parallelism() { return isPool()?capacity.parallelism():parent.parallelism(); }
    public boolean active() {
        var n = node();
        // The port's online state is AE's powered/channel-connected state.
        // Do not additionally require IGridNode.hasGridBooted(): that transient
        // boot flag is stricter than the device state shown by Jade and caused
        // a formed, powered array to be reported as an offline CPU.
        return n != null && port.networkReadyForCpu()
                && root().capacity.available() && root().capacity.memoryBytes() > 0 && parallelism() > 0
                && (isPool() || reservationsFit());
    }
    public void capacityChanged() {
        capacity = port.cubeCapacity();
        immediateCheckTick=Long.MIN_VALUE;
    }
    public void refresh() {
        // The menu reads cubeCapacity() directly, while the CPU keeps a cached
        // snapshot for fast scheduling. Refresh that snapshot at the same
        // boundary AE uses to enumerate/select CPUs; otherwise a cube that was
        // completed after the port was created can show capacity in the GUI but
        // still be rejected as offline by the cached executor.
        if (isPool() && port.getLevel() != null && !port.getLevel().isClientSide)
            capacity = port.cubeCapacity();
        if(pending!=null && port.getLevel()!=null){
            loading=true;
            try{
                var data=pending;pending=null;
                if(data.contains("SplitTasks")){
                    nextSerial=Math.max(1,data.getLong("NextSerial"));
                    cluster.getConfigManager().readFromNBT(data.getCompound("PoolSettings"),port.getLevel().registryAccess());
                    for(var entry:data.getList("SplitTasks",10)){
                        var record=(CompoundTag)entry;
                        var child=new TimeArrayCraftingCpu(port,this,Math.max(1,record.getLong("Bytes")),record.getLong("Serial"));
                        children.add(child);child.cluster.readFromNBT(record.getCompound("State"),port.getLevel().registryAccess());
                        nextSerial=Math.max(nextSerial,child.serial+1);
                    }
                }else{
                    // Preserve previous single-CPU worlds as one task with a conservative reservation.
                    var child=new TimeArrayCraftingCpu(port,this,Long.MAX_VALUE,nextSerial++);
                    child.cluster.readFromNBT(data,port.getLevel().registryAccess());
                    if(!child.drained())children.add(child);
                }
            }
            finally{loading=false;}
        }
        var n = node();
        IGrid next = n == null ? null : n.getGrid();
        if (attached != next) { detach(); attached = next; }
        if(isPool()){
            for(var child:new java.util.ArrayList<>(children)){
                if(child.drained()){child.detach();children.remove(child);dirty();}
                else child.refresh();
            }
        }
        // Do not advertise a CPU while the physical array is incomplete, has
        // no recognized core, or has no memory/parallel capacity.
        // Leaving it in AE's CPU set makes the terminal offer a selectable CPU
        // that can only fail later with CPU_OFFLINE. Keep its tasks on the port
        // and re-register automatically when the structure is repaired.
        if (attached != null) {
            if (!active()) { detach(); return; }
            register(attached);
        }
    }
    private void register(IGrid grid) {
        var service = (CraftingService)grid.getCraftingService();
        if (((CraftingServiceAccessor)service).ae2ts$getCpus().add(cluster)) {
            if (cluster.craftingLogic.getLastLink() instanceof CraftingLink link) service.addLink(link);
            // AE terminals cache the CPU set. Notify the grid whenever this
            // array transitions from unavailable to available so a terminal
            // does not retain the old offline cluster instance.
            if(!advertised)grid.postEvent(new appeng.api.networking.events.GridCraftingCpuChange(node()));
            advertised=true;
        }
    }
    public void detach() {
        if (attached != null) {
            var grid = attached;
            if (((CraftingServiceAccessor)grid.getCraftingService()).ae2ts$getCpus().remove(cluster))
                grid.postEvent(new appeng.api.networking.events.GridCraftingCpuChange(node()));
        }
        attached = null;
        advertised=false;
        if(isPool())for(var child:children)child.detach();
    }
    public static void collect(IGrid grid) {
        // Snapshot iteration: refreshing may move a CPU out of its previous grid's set.
        for (var port : grid.getMachines(AccessPortBlockEntity.class)) {
            if (!port.isRemoved() && port.getBlockState().is(AccessPortRegistration.TIME_CUBE.block().get()))
                port.craftingCpu().refresh();
        }
    }
    public static TimeArrayCraftingCpu livePool(IGrid grid) {
        if (grid == null) return null;
        for (var port : grid.getMachines(AccessPortBlockEntity.class)) {
            if (port.isRemoved() || !port.getBlockState().is(AccessPortRegistration.TIME_CUBE.block().get())) continue;
            var pool=port.craftingCpu();
            pool.refresh();
            if (pool.active()) return pool;
        }
        return null;
    }
    /**
     * True when this network exposes a formed recursive-time array CPU.  The
     * planner uses this as a routing hint only; it never makes the array a
     * prerequisite for ordinary AE planning.
     */
    public static boolean presentOn(IGrid grid) {
        if (grid == null) return false;
        for (var port : grid.getMachines(AccessPortBlockEntity.class))
            if(!port.isRemoved() && port.cubeAnimationFormed()
                    && port.networkReadyForCpu() && port.cubeCapacity().available()) return true;
        return false;
    }
    public void dirty() { if (!loading) port.setChanged(); }
    public void save(CompoundTag tag, HolderLookup.Provider registries) {
        var cpu = pending==null?new CompoundTag():pending.copy();
        if(pending==null){
            var list=new net.minecraft.nbt.ListTag();
            for(var child:children){
                var record=new CompoundTag();record.putLong("Bytes",child.reservedBytes);record.putLong("Serial",child.serial);
                var state=new CompoundTag();child.cluster.writeToNBT(state,registries);record.put("State",state);list.add(record);
            }
            cpu.put("SplitTasks",list);cpu.putLong("NextSerial",nextSerial);
            var settings=new CompoundTag();cluster.getConfigManager().writeToNBT(settings,registries);cpu.put("PoolSettings",settings);
        }
        tag.put("ArrayCraftingCpu",cpu);
        returns.save(tag,registries);
    }
    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        pending=tag.contains("ArrayCraftingCpu")?tag.getCompound("ArrayCraftingCpu").copy():null;
        returns.load(tag,registries);
    }
    void retryReturns() {
        returns.retry(port,source);
    }
    // Level.destroyBlock queries loot before onRemove, while a survival harvest queries it afterwards.
    boolean replacesPortDrop() {
        if (droppedPort || !returns.isEmpty() || !children.isEmpty() || !drained()) return true;
        return pending != null && !pending.isEmpty()
                && (!pending.contains("SplitTasks") || !pending.getList("SplitTasks",10).isEmpty());
    }
    public void release() {
        if (droppedPort) return;
        boolean replaceDrop = isPool() && replacesPortDrop();
        refresh();
        if(isPool())for(var child:new java.util.ArrayList<>(children))child.release();
        cluster.cancelJob();
        cluster.craftingLogic.storeItems();
        returns.collect(cluster.craftingLogic);
        detach();
        if(isPool()){
            children.clear();
            if(replaceDrop || !returns.isEmpty()){
                droppedPort=true;
                returns.dropPort(port);
            }
        }
    }
    public net.minecraft.network.chat.Component name(){
        var label=net.minecraft.network.chat.Component.translatable("cpu.ae2ts.recursive_time_entropy_array");
        return serial==0?label:label.append(" #"+serial);
    }
}
