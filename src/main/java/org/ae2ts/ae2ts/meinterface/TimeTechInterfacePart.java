package org.ae2ts.ae2ts.meinterface;

import appeng.api.behaviors.GenericInternalInventory;
import appeng.api.networking.IGridNode;
import appeng.api.networking.ticking.*;
import appeng.api.parts.*;
import appeng.helpers.InterfaceLogic;
import appeng.menu.ISubMenu;
import appeng.menu.MenuOpener;
import appeng.menu.locator.MenuHostLocator;
import appeng.parts.PartModel;
import appeng.parts.misc.InterfacePart;
import appeng.util.SettingsFrom;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.ae2ts.ae2ts.mixin.TimeInterfaceLogicAccessor;

public final class TimeTechInterfacePart extends InterfacePart implements TimeTechInterfaceHost {
    private final org.ae2ts.ae2ts.vector.VectorKeyTransfer keyTransfers = new org.ae2ts.ae2ts.vector.VectorKeyTransfer();
    public org.ae2ts.ae2ts.vector.VectorKeyTransfer keyTransfers() { return keyTransfers; }
    private final java.util.UUID timeIdentity = java.util.UUID.randomUUID();
    private org.ae2ts.ae2ts.vector.VectorResourceMode inputMode = org.ae2ts.ae2ts.vector.VectorResourceMode.BOTH;
    private org.ae2ts.ae2ts.vector.VectorResourceMode outputMode = org.ae2ts.ae2ts.vector.VectorResourceMode.REJECT;
    private long inputScan, outputScan, lastTransfer = Long.MIN_VALUE;
    private final InterfaceTransferConfig.Clock inputClock=new InterfaceTransferConfig.Clock(),outputClock=new InterfaceTransferConfig.Clock();
    private int accelerationTier;
    private boolean infinityMode;
    private final InterfaceFluxAccess fluxAccess = new InterfaceFluxAccess(this);
    private final CollectorProduction collectors = new CollectorProduction(this);
    public InterfaceFluxAccess fluxAccess() { return fluxAccess; }
    public boolean supportsInfinityMode() { return timeLogic().units() == 8192; }
    public boolean infinityMode() { return supportsInfinityMode() && infinityMode; }
    public void setInfinityMode(boolean enabled) {
        if (!supportsInfinityMode() || infinityMode == enabled) return;
        infinityMode = enabled;
        attachedProduction.modeChanged();
        saveChanges();
        wakeAttachedWork();
    }
    private final TimeInfinityOreProduction infinityProduction = new TimeInfinityOreProduction(this);
    public TimeInfinityOreProduction infinityProduction() { return infinityProduction; }
    private final TimePartAttachedProduction attachedProduction = new TimePartAttachedProduction(this);
    public TimePartAttachedProduction attachedProduction() { return attachedProduction; }
    private final TimeCropProduction cropProduction = new TimeCropProduction(this);
    public TimeCropProduction cropProduction() { return cropProduction; }
    public int accelerationTier() { return accelerationTier; }
    public int accelerationMask() { return timeLogic().units() <= 2048 ? 1 : timeLogic().units() <= 4096 ? 7 : 15; }
    public boolean supportsAcceleration(int tier) { return tier >= 0 && tier < 4 && (accelerationMask() & (1 << tier)) != 0; }
    public long configuredTime() {
        return timeLogic().configuredTime();
    }
    public boolean canAccelerate(int tier) { return supportsAcceleration(tier); }
    public boolean setAccelerationTier(int tier) {
        if (!canAccelerate(tier)) return false;
        accelerationTier = tier;
        saveChanges();
        getMainNode().ifPresent((grid, node) -> grid.getTickManager().wakeDevice(node));
        org.ae2ts.ae2ts.vector.work.WorkTimeCollection.refresh(this);
        return true;
    }
    public org.ae2ts.ae2ts.vector.VectorResourceMode resourceMode(boolean output) { return output ? outputMode : inputMode; }
    public boolean toggleAcceleration(int tier) {
        if(!supportsAcceleration(tier))return false;
        boolean selected=outputMode.accepts(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE)&&accelerationTier==tier;
        if(!selected&&!canAccelerate(tier))return false;
        boolean items=outputMode==org.ae2ts.ae2ts.vector.VectorResourceMode.ITEMS||outputMode==org.ae2ts.ae2ts.vector.VectorResourceMode.BOTH;
        outputMode=org.ae2ts.ae2ts.vector.VectorResourceMode.output(items,!selected);accelerationTier=tier;
        modesChanged();return true;
    }
    public void cycleOutputItems() {
        boolean items=outputMode==org.ae2ts.ae2ts.vector.VectorResourceMode.ITEMS||outputMode==org.ae2ts.ae2ts.vector.VectorResourceMode.BOTH;
        outputMode=org.ae2ts.ae2ts.vector.VectorResourceMode.output(!items,outputMode.accepts(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE));modesChanged();
    }
    private void modesChanged() {
        saveChanges();getMainNode().ifPresent((grid,node)->grid.getTickManager().wakeDevice(node));
        org.ae2ts.ae2ts.vector.work.WorkTimeCollection.refresh(this);
    }
    public void cycleMode(boolean output) {
        if (output) outputMode = outputMode.next(); else inputMode = inputMode.next();
        saveChanges();
        getMainNode().ifPresent((grid, node) -> grid.getTickManager().wakeDevice(node));
        org.ae2ts.ae2ts.vector.work.WorkTimeCollection.refresh(this);
    }
    public org.ae2ts.ae2ts.vector.VectorConnections.Port adjacentPort() {
        return new org.ae2ts.ae2ts.vector.VectorConnections.Port(1, getSide(),
                getBlockEntity().getBlockPos().relative(getSide()), getSide().getOpposite());
    }
    @Override public java.util.UUID timeIdentity() { return timeIdentity; }
    @Override public java.util.Set<net.minecraft.core.BlockPos> timeTargets() {
        return java.util.Set.of(adjacentPort().target());
    }
    @Override public boolean transfersTime(net.minecraft.core.BlockPos target, boolean output) {
        if(!adjacentPort().target().equals(target))return false;
        boolean accelerating=outputMode.accepts(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE)&&canAccelerate(accelerationTier);
        // One adjacent machine cannot collect time and consume accelerated time at once.
        // Keep the chosen input mode, so cancelling acceleration restores collection.
        return output?accelerating:!accelerating&&inputMode.accepts(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE);
    }
    @Override public int timeAccelerationTier(net.minecraft.core.BlockPos target) {
        return transfersTime(target, true) && canAccelerate(accelerationTier) ? accelerationTier : -1;
    }
    @Override public void addToWorld() {
        super.addToWorld();
        org.ae2ts.ae2ts.vector.work.WorkTimeCollection.refresh(this);
    }
    private void wakeAttachedWork() {
        if (!isClientSide()) getMainNode().ifPresent((grid, node) -> grid.getTickManager().wakeDevice(node));
    }
    @Override public void onNeighborChanged(net.minecraft.world.level.BlockGetter level,
            net.minecraft.core.BlockPos pos, net.minecraft.core.BlockPos neighbor) {
        super.onNeighborChanged(level, pos, neighbor);
        if (adjacentPort().target().equals(neighbor)) wakeAttachedWork();
    }
    @Override public void onUpdateShape(net.minecraft.core.Direction side) {
        super.onUpdateShape(side);
        if (side == getSide()) wakeAttachedWork();
    }
    @Override public void removeFromWorld() {
        infinityProduction.clear();
        attachedProduction.clear();
        org.ae2ts.ae2ts.vector.work.WorkTimeCollection.remove(this);
        super.removeFromWorld();
    }
    public void transferAdjacent() {
        if (getLevel() == null || isClientSide() || !getMainNode().isActive()) return;
        long now = getLevel().getGameTime();
        if (lastTransfer == now) return;
        lastTransfer = now;
        var port = adjacentPort();
        int inputs=inputClock.due(now,InterfaceTransferConfig.interval(this,false));
        int outputs=outputClock.due(now,InterfaceTransferConfig.interval(this,true));
        for(int i=0;i<inputs;i++)org.ae2ts.ae2ts.vector.VectorTransfer.pull(this, port, inputScan++, inputMode);
        for(int i=0;i<outputs;i++)org.ae2ts.ae2ts.vector.VectorTransfer.push(this, port, outputScan++, outputMode);
    }
    private void writeModes(CompoundTag tag) {
        tag.putBoolean("Ae2tsPartInfinityMode", infinityMode());
        tag.putInt("Ae2tsPartInputMode", inputMode.ordinal());
        tag.putInt("Ae2tsPartOutputMode", outputMode.ordinal());
        tag.putInt("Ae2tsPartAccelerationTier", accelerationTier);
    }
    private void readModes(CompoundTag tag) {
        infinityMode = supportsInfinityMode() && tag.getBoolean("Ae2tsPartInfinityMode");
        int tier = tag.getInt("Ae2tsPartAccelerationTier");
        accelerationTier = supportsAcceleration(tier) ? tier : 0;
        inputMode = tag.contains("Ae2tsPartInputMode") ? org.ae2ts.ae2ts.vector.VectorResourceMode.fromId(tag.getInt("Ae2tsPartInputMode")) : org.ae2ts.ae2ts.vector.VectorResourceMode.BOTH;
        outputMode = tag.contains("Ae2tsPartOutputMode") ? org.ae2ts.ae2ts.vector.VectorResourceMode.fromId(tag.getInt("Ae2tsPartOutputMode")) : org.ae2ts.ae2ts.vector.VectorResourceMode.REJECT;
    }
    private static final String RETURN_TAG = "Ae2tsReturnBuffer";
    private static final String STOCK_TAG = "Ae2tsOwnedStock";
    private final TimeInterfaceReturnInventory returns = new TimeInterfaceReturnInventory(this::returnsChanged);
    private final GenericInternalInventory automation = new TimeInterfaceAutomationInventory(getStorage(), returns);
    private static ResourceLocation base(String kind) { return ResourceLocation.fromNamespaceAndPath("ae2ts", "part/me_" + kind + "_interface"); }
    private static final ResourceLocation[] BASES = {base("time"), base("catchup"), base("surpass")};
    private static final PartModel[][] MODELS = new PartModel[3][3];
    static {
        String[] states = {"off", "on", "has_channel"};
        for (int tier = 0; tier < 3; tier++) for (int state = 0; state < 3; state++)
            MODELS[tier][state] = new PartModel(BASES[tier], ResourceLocation.fromNamespaceAndPath("ae2", "part/interface_" + states[state]));
    }
    public static void registerModels() { PartModels.registerModels(BASES); }
    public static boolean blocksVector(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, net.minecraft.core.Direction face) {
        return level != null && level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof IPartHost host
                && host.getPart(face) instanceof TimeTechInterfacePart;
    }
    public TimeTechInterfacePart(IPartItem<?> item) {
        super(item);
        // Replace AE's stocking ticker with one also servicing the return row.
        // A pending return stays awake, even when all configuration slots are empty.
        getMainNode().addService(IGridTickable.class, new IGridTickable() {
            public TickingRequest getTickingRequest(IGridNode node) {
                return new TickingRequest(1, 1, false);
            }
            public TickRateModulation tickingRequest(IGridNode node, int elapsed) {
                if (getMainNode().isActive()) {
                    ((TimeInterfaceLogicAccessor)(Object)timeLogic()).ae2ts$updateStorage();
                    transferAdjacent();
                    attachedProduction.tick();
                    infinityProduction.tick();
                    fluxAccess.tick();
                    returnItemsToNetwork();
                }
                return org.ae2ts.ae2ts.dimension.CollapseRules.inside(getLevel())
                        || fluxAccess.supported() || infinityMode() || attachedProduction.hasTarget() || collectors.hasTarget()
                        || inputMode != org.ae2ts.ae2ts.vector.VectorResourceMode.REJECT || outputMode != org.ae2ts.ae2ts.vector.VectorResourceMode.REJECT
                        || !returns.isEmpty() || attachedProduction.hasPending() || timeLogic().hasPendingStockWork() ? TickRateModulation.URGENT : TickRateModulation.SLEEP;
            }
        });
    }
    @Override protected InterfaceLogic createLogic() {
        return new TimeTechInterfaceLogic(getMainNode(), this, getPartItem().asItem());
    }
    @Override public TimeTechInterfaceLogic timeLogic() { return (TimeTechInterfaceLogic)getInterfaceLogic(); }
    @Override public TimeInterfaceReturnInventory getReturnInventory() { return returns; }
    public GenericInternalInventory getAutomationInventory() { return automation; }
    private void returnsChanged() {
        if (getHost() == null) return;
        saveChanges();
        getMainNode().ifPresent((grid, node) -> grid.getTickManager().wakeDevice(node));
    }
    public void returnItemsToNetwork() {
        collectors.tick();
        timeLogic().returnCollapseTime();
        if (!isClientSide() && getMainNode().isActive() && !returns.isEmpty() && getMainNode().getGrid() != null)
            returns.returnToNetwork(getMainNode().getGrid().getStorageService().getInventory(), timeLogic().source());
    }
    @Override public IPartModel getStaticModels() {
        int tier = timeLogic().units() == 8192 ? 2 : timeLogic().units() == 4096 ? 1 : 0;
        return MODELS[tier][isPowered() ? isActive() ? 2 : 1 : 0];
    }
    @Override public void writeToNBT(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeToNBT(tag, registries);
        returns.writeToChildTag(tag, RETURN_TAG, registries);
        attachedProduction.save(tag,registries);
        writeModes(tag);
    }
    @Override public void readFromNBT(CompoundTag tag, HolderLookup.Provider registries) {
        infinityProduction.clear();
        attachedProduction.clear();
        super.readFromNBT(tag, registries);
        returns.readFromChildTag(tag, RETURN_TAG, registries);
        attachedProduction.load(tag,registries);
        readModes(tag);
        lastTransfer = Long.MIN_VALUE;inputClock.reset();outputClock.reset();
        if (getHost() != null) {
            org.ae2ts.ae2ts.vector.work.WorkTimeCollection.refresh(this);
            getMainNode().ifPresent((grid, node) -> grid.getTickManager().wakeDevice(node));
        }
    }
    @Override public boolean packReturnsInItem() {
        if(attachedProduction.hasPending())return true;
        long count = timeLogic().ownedItemCount();
        for (int i = 0; i < returns.size(); i++) {
            if (returns.getKey(i) != null && !(returns.getKey(i) instanceof appeng.api.stacks.AEItemKey)) return true;
            count += returns.getAmount(i);
        }
        return count > 4096 || timeLogic().ownsNonItems();
    }
    @Override public void exportSettings(SettingsFrom mode, DataComponentMap.Builder builder) {
        super.exportSettings(mode, builder);
        if (mode == SettingsFrom.DISMANTLE_ITEM) {
            var tag = new CompoundTag();
            if (infinityMode()) tag.putBoolean("Ae2tsPartInfinityMode", true);
            if (inputMode != org.ae2ts.ae2ts.vector.VectorResourceMode.BOTH) tag.putInt("Ae2tsPartInputMode", inputMode.ordinal());
            if (outputMode != org.ae2ts.ae2ts.vector.VectorResourceMode.REJECT) tag.putInt("Ae2tsPartOutputMode", outputMode.ordinal());
            if (accelerationTier != 0) tag.putInt("Ae2tsPartAccelerationTier", accelerationTier);
            if (packReturnsInItem()) {
                returns.writeToChildTag(tag, RETURN_TAG, getLevel().registryAccess());
                attachedProduction.save(tag,getLevel().registryAccess());
                getStorage().writeToChildTag(tag, STOCK_TAG, getLevel().registryAccess());
            }
            if (!tag.isEmpty()) builder.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
    }
    @Override public void importSettings(SettingsFrom mode, DataComponentMap input, Player player) {
        super.importSettings(mode, input, player);
        if (mode == SettingsFrom.DISMANTLE_ITEM && getBlockEntity() != null) {
            var data = input.get(DataComponents.CUSTOM_DATA);
            if (data != null) {
                readModes(data.copyTag());
                if (data.contains(RETURN_TAG)) returns.readFromChildTag(data.copyTag(), RETURN_TAG, getLevel().registryAccess());
                attachedProduction.load(data.copyTag(),getLevel().registryAccess());
                if (data.contains(STOCK_TAG)) getStorage().readFromChildTag(data.copyTag(), STOCK_TAG, getLevel().registryAccess());
                getMainNode().ifPresent((grid, node) -> grid.getTickManager().wakeDevice(node));
            }
        }
    }
    @Override public void addAdditionalDrops(java.util.List<ItemStack> drops, boolean wrenched) {
        super.addAdditionalDrops(drops, wrenched);
        if (packReturnsInItem()) return;
        for (int i = 0; i < returns.size(); i++) {
            var stack = returns.getStack(i);
            if (stack != null) stack.what().addDrops(stack.amount(), drops, getLevel(), getBlockEntity().getBlockPos());
        }
    }
    @Override public void clearContent() { infinityMode = false; super.clearContent(); returns.clear(); attachedProduction.clearContents(); }
    @Override public void openMenu(Player player, MenuHostLocator locator) {
        MenuOpener.open(TimeTechInterfaceRegistration.MENU.get(), player, locator);
    }
    @Override public void returnToMainMenu(Player player, ISubMenu submenu) {
        MenuOpener.returnTo(TimeTechInterfaceRegistration.MENU.get(), player, submenu.getLocator());
    }
}
