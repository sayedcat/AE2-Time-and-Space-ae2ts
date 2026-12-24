package org.ae2ts.ae2ts.meinterface;

import appeng.blockentity.misc.InterfaceBlockEntity;
import appeng.menu.ISubMenu;
import appeng.menu.MenuOpener;
import appeng.menu.locator.MenuHostLocator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import appeng.api.behaviors.GenericInternalInventory;
import appeng.me.helpers.MachineSource;
import appeng.util.SettingsFrom;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public final class TimeTechInterfaceBlockEntity extends InterfaceBlockEntity implements TimeTechInterfaceHost {
    private final TimeInterfaceReturnInventory returns = new TimeInterfaceReturnInventory(this::saveChanges);
    private final GenericInternalInventory automation = new TimeInterfaceAutomationInventory(getStorage(), returns);
    private final GenericInternalInventory offlineVector = new OfflineVectorInventory(this);
    private static final String RETURN_TAG = "Ae2tsReturnBuffer";
    private final org.ae2ts.ae2ts.vector.VectorConnections vector = new org.ae2ts.ae2ts.vector.VectorConnections(this);
    private final TimeCropProduction crops = new TimeCropProduction(this);
    private final CollectorProduction collectors = new CollectorProduction(this);
    private boolean infinityMode;
    private static final String INFINITY_TAG = "Ae2tsPartInfinityMode";
    @Override public boolean infinityMode() { return supportsInfinityMode() && infinityMode; }
    @Override public void setInfinityMode(boolean enabled) {
        if (!supportsInfinityMode() || infinityMode == enabled) return;
        infinityMode = enabled;
        crops.modeChanged();
        saveChanges();
        getMainNode().ifPresent((grid, node) -> grid.getTickManager().wakeDevice(node));
    }
    public TimeCropProduction cropProduction() { return crops; }
    public org.ae2ts.ae2ts.vector.VectorConnections vectorConnections() { return vector; }
    private final org.ae2ts.ae2ts.vector.VectorEnergyBridge energyBridge = new org.ae2ts.ae2ts.vector.VectorEnergyBridge();
    public org.ae2ts.ae2ts.vector.VectorEnergyBridge energyBridge() { return energyBridge; }
    private final org.ae2ts.ae2ts.vector.VectorAirBridge airBridge = new org.ae2ts.ae2ts.vector.VectorAirBridge();
    public org.ae2ts.ae2ts.vector.VectorAirBridge airBridge() { return airBridge; }

    @Override public void onLoad() {
        super.onLoad();
        org.ae2ts.ae2ts.vector.VectorSignals.add(this);
        org.ae2ts.ae2ts.vector.work.WorkTimeCollection.refresh(this);
    }
    @Override public void setRemoved() {
        org.ae2ts.ae2ts.vector.VectorSignals.remove(this);
        crops.clear();
        org.ae2ts.ae2ts.vector.work.WorkTimeCollection.remove(this);
        super.setRemoved();
    }
    @Override public void onChunkUnloaded() {
        org.ae2ts.ae2ts.vector.VectorSignals.remove(this);
        crops.clear();
        org.ae2ts.ae2ts.vector.work.WorkTimeCollection.remove(this);
        super.onChunkUnloaded();
    }

    public TimeTechInterfaceBlockEntity(BlockPos pos, BlockState state) {
        super(TimeTechInterfaceRegistration.ENTITY.get(), pos, state);
    }

    @Override protected appeng.helpers.InterfaceLogic createLogic() {
        return new TimeTechInterfaceLogic(getMainNode(), this, getItemFromBlockEntity());
    }

    public TimeTechInterfaceLogic timeLogic() { return (TimeTechInterfaceLogic) getInterfaceLogic(); }

    public TimeInterfaceReturnInventory getReturnInventory() { return returns; }
    private final org.ae2ts.ae2ts.vector.VectorKeyTransfer keyTransfers = new org.ae2ts.ae2ts.vector.VectorKeyTransfer();
    public org.ae2ts.ae2ts.vector.VectorKeyTransfer keyTransfers() { return keyTransfers; }
    public GenericInternalInventory getAutomationInventory() { return automation; }
    public GenericInternalInventory getOfflineVectorInventory() { return offlineVector; }

    public void returnItemsToNetwork() {
        collectors.tick();
        timeLogic().returnCollapseTime();
        crops.tick();
        if (getLevel() != null && !getLevel().isClientSide() && !isRemoved()) vector.tick();
        if (getLevel() == null || getLevel().isClientSide() || isRemoved()
                || returns.isEmpty() || !getMainNode().isActive()) return;
        var grid = getMainNode().getGrid();
        if (grid != null) returns.returnToNetwork(grid.getStorageService().getInventory(),
                new MachineSource(getMainNode()::getNode));
    }

    @Override public void saveAdditional(CompoundTag data, HolderLookup.Provider registries) {
        super.saveAdditional(data, registries);
        returns.writeToChildTag(data, RETURN_TAG, registries);
        vector.save(data);
        data.putBoolean(INFINITY_TAG, infinityMode());
    }

    @Override public void loadTag(CompoundTag data, HolderLookup.Provider registries) {
        crops.clear();
        org.ae2ts.ae2ts.vector.work.WorkTimeCollection.remove(this);
        super.loadTag(data, registries);
        returns.readFromChildTag(data, RETURN_TAG, registries);
        vector.load(data);
        infinityMode = supportsInfinityMode() && data.getBoolean(INFINITY_TAG);
    }

    @Override protected void writeToStream(net.minecraft.network.RegistryFriendlyByteBuf data) {
        super.writeToStream(data);
        vector.write(data);
    }
    @Override protected boolean readFromStream(net.minecraft.network.RegistryFriendlyByteBuf data) {
        super.readFromStream(data);
        vector.read(data);
        return true;
    }

    @Override public void addAdditionalDrops(Level level, BlockPos pos, java.util.List<ItemStack> drops) {
        super.addAdditionalDrops(level, pos, drops);
        // A large buffer travels inside the dropped interface item. Splitting
        // billions of items into entities would freeze the server; AE's default
        // AEItemKey.addDrops would instead silently truncate after 1000 stacks.
        if (packReturnsInItem()) {
            var item = getMainMenuIcon();
            item.applyComponents(exportSettings(SettingsFrom.DISMANTLE_ITEM, null));
            var tag = new CompoundTag();
            tag.putBoolean(INFINITY_TAG, infinityMode());
            returns.writeToChildTag(tag, RETURN_TAG, level.registryAccess());
            timeLogic().getStorage().writeToChildTag(tag, "Ae2tsOwnedStock", level.registryAccess());
            item.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            drops.add(item);
            return;
        }
        for (int i = 0; i < returns.size(); i++) {
            var stack = returns.getStack(i);
            if (stack != null) stack.what().addDrops(stack.amount(), drops, level, pos);
        }
    }

    public boolean packReturnsInItem() {
        long count = 0;
        for (int i = 0; i < returns.size(); i++) count += returns.getAmount(i);
        boolean nonItems = false;
        for (int i = 0; i < returns.size(); i++)
            if (returns.getKey(i) != null && !(returns.getKey(i) instanceof appeng.api.stacks.AEItemKey)) nonItems = true;
        return count + timeLogic().ownedItemCount() > 4096 || timeLogic().ownsNonItems() || nonItems;
    }

    @Override public void exportSettings(SettingsFrom mode, DataComponentMap.Builder builder, Player player) {
        super.exportSettings(mode, builder, player);
        if (mode == SettingsFrom.DISMANTLE_ITEM && infinityMode()) {
            var tag = new CompoundTag();
            tag.putBoolean(INFINITY_TAG, true);
            builder.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
    }

    @Override public void importSettings(SettingsFrom mode, DataComponentMap input, Player player) {
        super.importSettings(mode, input, player);
        if (mode == SettingsFrom.DISMANTLE_ITEM && getLevel() != null) {
            var data = input.get(DataComponents.CUSTOM_DATA);
            setInfinityMode(data != null && data.copyTag().getBoolean(INFINITY_TAG));
            if (data != null && data.contains(RETURN_TAG))
                returns.readFromChildTag(data.copyTag(), RETURN_TAG, getLevel().registryAccess());
            if (data != null && data.contains("Ae2tsOwnedStock"))
                timeLogic().getStorage().readFromChildTag(data.copyTag(), "Ae2tsOwnedStock", getLevel().registryAccess());
        }
    }

    @Override public void clearContent() {
        infinityMode = false;
        crops.modeChanged();
        super.clearContent();
        returns.clear();
    }

    @Override
    protected Item getItemFromBlockEntity() {
        // The shared entity type must still use each variant's own upgrade rules,
        // name, network icon and saved settings source, including during construction.
        return getBlockState().getBlock().asItem();
    }

    @Override
    public ItemStack getMainMenuIcon() {
        return getItemFromBlockEntity().getDefaultInstance();
    }

    @Override
    public void openMenu(Player player, MenuHostLocator locator) {
        MenuOpener.open(TimeTechInterfaceRegistration.MENU.get(), player, locator);
    }

    @Override
    public void returnToMainMenu(Player player, ISubMenu subMenu) {
        MenuOpener.returnTo(TimeTechInterfaceRegistration.MENU.get(), player, subMenu.getLocator());
    }
}
