package org.ae2ts.ae2ts.assembly;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

public final class MolecularDisassemblyMenu extends AbstractContainerMenu {
    private final MolecularDisassemblyBlockEntity workbench;
    private final ContainerData data;
    private final Player viewer;
    private java.util.List<MolecularDisassemblyBlockEntity.Flow> flows = java.util.List.of();
    public java.util.List<MolecularDisassemblyBlockEntity.Flow> flows() { return flows; }
    public void receiveFlows(java.util.List<MolecularDisassemblyBlockEntity.Flow> value) { flows = value; }

    public MolecularDisassemblyMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(id, inventory, inventory.player.level().getBlockEntity(buffer.readBlockPos())
                instanceof MolecularDisassemblyBlockEntity be ? be : null);
    }

    public MolecularDisassemblyMenu(int id, Inventory inventory, MolecularDisassemblyBlockEntity workbench) {
        super(MolecularDisassemblyRegistration.MENU.get(), id);
        this.workbench = workbench;
        this.viewer = inventory.player;
        data = workbench == null || inventory.player.level().isClientSide
                ? new SimpleContainerData(4) : workbench.data;
        addDataSlots(data);
    }

    public net.minecraft.core.Direction facing() {
        return workbench == null ? net.minecraft.core.Direction.NORTH
                : workbench.getBlockState().getValue(MolecularDisassemblyBlock.FACING);
    }

    public boolean hasNoFunctionalSlots() { return slots.isEmpty(); }

    @Override public void broadcastChanges() {
        super.broadcastChanges();
        if (workbench != null && viewer instanceof net.minecraft.server.level.ServerPlayer player) {
            var current = workbench.activeFlows();
            if (!current.equals(flows)) {
                flows = current;
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player,
                        new MolecularFlowNetwork.Update(containerId, current));
            }
        }
    }

    public int sideMode(int side) { return side >= 0 && side < 4 ? data.get(side) : 0; }

    @Override public boolean clickMenuButton(Player player, int id) {
        if (workbench == null || id < 0 || id >= 4 || player.level().isClientSide
                || player.isSpectator() || !player.mayBuild() || !stillValid(player)) return false;
        workbench.cycleSideMode(id);
        broadcastChanges();
        return true;
    }

    @Override public boolean stillValid(Player player) {
        return workbench != null && !workbench.isRemoved()
                && player.level().getBlockEntity(workbench.getBlockPos()) == workbench
                && player.distanceToSqr(workbench.getBlockPos().getCenter()) <= 64;
    }

    @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
}
