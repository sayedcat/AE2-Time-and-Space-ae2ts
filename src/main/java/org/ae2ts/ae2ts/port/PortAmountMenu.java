package org.ae2ts.ae2ts.port;

import appeng.api.stacks.GenericStack;
import appeng.menu.AEBaseMenu;
import appeng.menu.SlotSemantics;
import appeng.menu.slot.InaccessibleSlot;
import appeng.util.inv.AppEngInternalInventory;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.ae2ts.ae2ts.block.SpatialAccess;

/** An AE quantity sub-menu. Only the server knows which assembly and absolute slot to update. */
public final class PortAmountMenu extends AEBaseMenu {
    private final MEAssemblyEntity assembly;
    private final int index;
    final GenericStack sample;
    final long maximum;

    static void open(ServerPlayer player, MEAssemblyEntity assembly, int index, GenericStack sample) {
        long maximum = assembly.maximum(sample.what());
        player.openMenu(new SimpleMenuProvider((id, inventory, p) ->
                new PortAmountMenu(id, inventory, assembly, index, sample, maximum),
                assembly.getBlockState().getBlock().getName()), buf -> {
            GenericStack.STREAM_CODEC.encode(buf, sample);
            buf.writeVarLong(maximum);
        });
    }

    PortAmountMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(id, inventory, null, -1, GenericStack.STREAM_CODEC.decode(buf), buf.readVarLong());
    }

    private PortAmountMenu(int id, Inventory inventory, MEAssemblyEntity assembly, int index,
                           GenericStack sample, long maximum) {
        super(PortRegistration.AMOUNT.get(), id, inventory, assembly);
        this.assembly = assembly;
        this.index = index;
        this.sample = sample;
        this.maximum = maximum;
        var preview = new InaccessibleSlot(new AppEngInternalInventory(1), 0);
        addSlot(preview, SlotSemantics.MACHINE_OUTPUT);
        preview.set(sample.what().wrapForDisplayOrFilter());
        registerClientAction("amount", Long.class, this::confirm);
        registerClientAction("back", this::back);
    }

    @Override public boolean stillValid(Player player) {
        if (!super.stillValid(player) || player != getPlayer()) return false;
        if (assembly == null) return player.level().isClientSide;
        var pos = assembly.getBlockPos();
        return !assembly.isRemoved() && player.level() == assembly.getLevel()
                && player.distanceToSqr(pos.getCenter()) <= 64 && player.level().hasChunkAt(pos)
                && player.level().getBlockEntity(pos) == assembly && SpatialAccess.mayEdit(player, pos);
    }

    public void confirm(long amount) {
        if (amount < 0 || amount > maximum) return;
        if (isClientSide()) {
            sendClientAction("amount", amount);
        } else if (getPlayer().containerMenu == this && stillValid(getPlayer())) {
            if (sample.equals(assembly.sample(index)))
                assembly.configure(index, amount == 0 ? null : new GenericStack(sample.what(), amount));
            back();
        }
    }

    public void back() {
        if (isClientSide()) sendClientAction("back");
        else if (getPlayer() instanceof ServerPlayer player && player.containerMenu == this && stillValid(player))
            PortRegistration.openPage(player, assembly, index / MEAssemblyEntity.PAGE_SIZE);
    }
}
