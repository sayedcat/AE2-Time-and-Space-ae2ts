package org.ae2ts.ae2ts.meinterface;

import appeng.api.networking.IManagedGridNode;
import appeng.api.stacks.AEKey;
import appeng.helpers.InterfaceLogic;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.mixin.TimeInterfaceLogicAccessor;

public final class TimeTechInterfaceLogic extends InterfaceLogic {
    private int inputTenths=100,outputTenths=100;
    public double transferInterval(boolean output){return (output?outputTenths:inputTenths)/10d;}
    public int transferTenths(boolean output){return output?outputTenths:inputTenths;}
    public void setTransferTenths(boolean output,int value){if(value<1||value>1000)return;inputTenths=outputTenths=value;host.saveChanges();}
    private int unlimitedBits;
    private final int units;
    private final TimeInterfaceStockInventory stock;
    private final CollapseInterfaceTimeProduction collapseProduction;

    public TimeTechInterfaceLogic(IManagedGridNode node, TimeTechInterfaceHost host, Item item) {
        super(node, host, item);
        collapseProduction = new CollapseInterfaceTimeProduction(host);
        units = TimeTechInterfaceRegistration.units(item);
        var access = (TimeInterfaceLogicAccessor) (Object) this;
        access.ae2ts$setConfig(new TimeInterfaceConfigInventory(this, getConfig().size(), access::ae2ts$configChanged));
        stock = new TimeInterfaceStockInventory(this, getStorage().size(), () -> {
            access.ae2ts$storageChanged();
            // Native stocking sleeps when the requested amount is reached. A part
            // still has adjacent input/output work after its stock is balanced.
            if (host instanceof TimeTechInterfacePart) notifyNeighbors();
        },
                access::ae2ts$allowed);
        access.ae2ts$setStorage(stock);
    }

    public long limit(AEKey key) { return (long) units * key.getAmountPerUnit(); }
    public int units() { return units; }
    public boolean supportsUnlimited() { return units > 2048; }
    public int unlimitedBits() { return unlimitedBits; }
    public long configuredTime() {
        long total = 0;
        for (int slot = 0; slot < getConfig().size(); slot++) {
            var stack = getConfig().getStack(slot);
            if (stack == null || stack.what() != org.ae2ts.ae2ts.substance.TimeKey.INSTANCE) continue;
            if (isUnlimited(slot)) return Long.MAX_VALUE;
            total += Math.min(Math.max(0, stack.amount()), Long.MAX_VALUE - total);
        }
        return total;
    }
    public boolean isUnlimited(int slot) { return supportsUnlimited() && slot >= 0 && slot < getConfig().size() && (unlimitedBits & (1 << slot)) != 0; }
    public void setUnlimited(int slot, boolean enabled) {
        if (slot < 0 || slot >= getConfig().size() || enabled && (!supportsUnlimited() || getConfig().getKey(slot) == null)) return;
        int next = enabled ? unlimitedBits | (1 << slot) : unlimitedBits & ~(1 << slot);
        if (next != unlimitedBits) {
            unlimitedBits = next;
            ((TimeInterfaceLogicAccessor) (Object) this).ae2ts$configChanged();
        }
    }

    public boolean online() { return mainNode.isActive(); }
    public void returnCollapseTime() { collapseProduction.tick(); }
    public boolean clientSide() { return host.getBlockEntity().getLevel() != null && host.getBlockEntity().getLevel().isClientSide(); }
    public appeng.api.networking.IGrid grid() { return mainNode.getGrid(); }
    public appeng.api.networking.security.IActionSource source() { return interfaceRequestSource; }
    public boolean hasPendingStockWork() { return hasWorkToDo(); }

    public static boolean isUnlimitedStock(appeng.api.behaviors.GenericInternalInventory inventory, int slot) {
        return inventory instanceof TimeInterfaceStockInventory stock && stock.virtual(slot);
    }

    public static long restoreTransferRemainder(appeng.api.behaviors.GenericInternalInventory inventory,
                                               int slot, AEKey key, long amount) {
        if (inventory instanceof TimeInterfaceStockInventory stock) return stock.restoreTransferRemainder(slot, key, amount);
        return inventory.insert(slot, key, amount, appeng.api.config.Actionable.MODULATE);
    }

    @Override public void writeToNBT(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeToNBT(tag, registries);
        tag.putInt("Ae2tsInputTenths",inputTenths);tag.putInt("Ae2tsOutputTenths",outputTenths);
        tag.putInt("Ae2tsUnlimitedSlots", unlimitedBits);
    }
    @Override public void readFromNBT(CompoundTag tag, HolderLookup.Provider registries) {
        inputTenths=tag.contains("Ae2tsInputTenths")?Math.clamp(tag.getInt("Ae2tsInputTenths"),1,1000):100;
        outputTenths=inputTenths;
        unlimitedBits = 0;
        super.readFromNBT(tag, registries);
        unlimitedBits = supportsUnlimited() ? tag.getInt("Ae2tsUnlimitedSlots") & ((1 << getConfig().size()) - 1) : 0;
        for (int i = 0; i < getConfig().size(); i++) {
            if (getConfig().getKey(i) == null) unlimitedBits &= ~(1 << i);
            var stack = getConfig().getStack(i);
            if (stack != null && stack.amount() > limit(stack.what())) {
                // Clamp configuration only; never discard real stored materials.
                getConfig().setStack(i, new appeng.api.stacks.GenericStack(stack.what(), limit(stack.what())));
            }
        }
        ((TimeInterfaceLogicAccessor) (Object) this).ae2ts$configChanged();
    }
    @Override public void addDrops(java.util.List<ItemStack> drops) {
        if (((TimeTechInterfaceHost) host).packReturnsInItem()) {
            for (var upgrade : getUpgrades()) if (!upgrade.isEmpty()) drops.add(upgrade);
            return;
        }
        // Network projections are never owned by this block and must not become drops.
        stock.withoutProjection(() -> super.addDrops(drops));
    }
    public long ownedItemCount() { return stock.ownedItemCount(); }
    public boolean ownsNonItems() { return stock.ownsNonItems(); }
    @Override public void clearContent() {
        unlimitedBits = 0;
        super.clearContent();
    }
}

