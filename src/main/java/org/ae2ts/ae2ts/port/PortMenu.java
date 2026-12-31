package org.ae2ts.ae2ts.port;

import appeng.api.stacks.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.block.SpatialAccess;

public final class PortMenu extends AbstractContainerMenu {
    public enum Kind {
        INPUT, OUTPUT, ME;
        static Kind of(BlockState state) {
            if (state.is(Ae2ts.ME_INTERFACE_ASSEMBLY.get())) return ME;
            return state.is(Ae2ts.TIME_INPUT_PORT.get()) ? INPUT : OUTPUT;
        }
        public ItemStack icon() {
            return switch (this) {
                case INPUT -> Ae2ts.TIME_INPUT_PORT_ITEM.toStack();
                case OUTPUT -> Ae2ts.TIME_OUTPUT_PORT_ITEM.toStack();
                case ME -> Ae2ts.ME_INTERFACE_ASSEMBLY_ITEM.toStack();
            };
        }
    }

    public static final int MODE = 0, PREVIOUS = 1, NEXT = 2, TANK = 4, CONFIG = 16, CLEAR = 32;
    private final Kind kind;
    private final BlockEntity host;
    private final Inventory inventory;
    private final DataSlot mode = DataSlot.standalone(), page = DataSlot.standalone(), online = DataSlot.standalone();
    private final DataSlot held = DataSlot.standalone();
    private final int playerStart, displayStart;
    private final SimpleContainer display;
    private final GenericStack[] snapshot;
    private long lastRead = Long.MIN_VALUE, revision = -1;

    public PortMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(id, inventory, null, buffer.readEnum(Kind.class));
    }
    public PortMenu(int id, Inventory inventory, BlockEntity host) {
        this(id, inventory, host, Kind.of(host.getBlockState()));
    }
    private PortMenu(int id, Inventory inventory, BlockEntity host, Kind kind) {
        super(PortRegistration.MENU.get(), id);
        this.host = host;
        this.kind = kind;
        this.inventory = inventory;
        if (kind != Kind.ME) {
            var items = host instanceof TimePortEntity port ? port.inventory() : new ItemStackHandler(TimePortEntity.SLOTS);
            for (int i = 0; i < TimePortEntity.SLOTS; i++) {
                addSlot(new SlotItemHandler(items, i, 11 + i % 6 * 18, 38 + i / 6 * 18) {
                    @Override public boolean mayPlace(ItemStack stack) {
                        return kind == Kind.INPUT && super.mayPlace(stack);
                    }
                    @Override public void setChanged() {
                        super.setChanged();
                        if (host != null) host.setChanged();
                    }
                });
            }
        }
        playerStart = slots.size();
        for (int i = 0; i < 27; i++)
            addSlot(new Slot(inventory, 9 + i, 11 + i % 9 * 18, 161 + i / 9 * 18));
        for (int i = 0; i < 9; i++) addSlot(new Slot(inventory, i, 11 + i * 18, 219));
        displayStart = slots.size();

        // Use menu slot delta synchronization for AE keys and 64-bit amounts. Never expose a real stack.
        snapshot = new GenericStack[kind == Kind.ME ? MEAssemblyEntity.PAGE_SIZE : TimePortEntity.TANKS];
        display = new SimpleContainer(snapshot.length);
        for (int i = 0; i < snapshot.length; i++) {
            addSlot(new Slot(display, i, -1000, -1000) {
                @Override public boolean isActive() { return false; }
                @Override public boolean mayPlace(ItemStack stack) { return false; }
                @Override public boolean mayPickup(Player player) { return false; }
                @Override public ItemStack remove(int count) { return ItemStack.EMPTY; }
            });
        }
        addDataSlot(page);
        addDataSlot(mode);
        addDataSlot(online);
        if (kind == Kind.ME) addDataSlot(held);
        refresh();
    }

    public Kind kind() { return kind; }
    public int page() { return page.get(); }
    public int mode() { return mode.get(); }
    public boolean held(int slot) { return (held.get() & (1 << slot)) != 0; }
    public boolean online() { return online.get() != 0; }
    public GenericStack display(int slot) { return GenericStack.unwrapItemStack(display.getItem(slot)); }

    private void refresh() {
        if (host == null || host.isRemoved() || host.getLevel() == null) return;
        if (host instanceof TimePortEntity port) {
            mode.set(port.automatic() ? 1 : 0);
            for (int i = 0; i < snapshot.length; i++) {
                var stack = port.tank(i).getFluid();
                snapshot[i] = stack.isEmpty() ? null : new GenericStack(AEFluidKey.of(stack), stack.getAmount());
            }
        } else if (host instanceof MEAssemblyEntity assembly) {
            long now = host.getLevel().getGameTime();
            boolean active = assembly.node().isActive();
            if (lastRead != Long.MIN_VALUE && now >= lastRead && now - lastRead < 10
                    && revision == assembly.revision() && active == online()) return;
            mode.set(assembly.mode().ordinal());
            online.set(active ? 1 : 0);
            held.set(assembly.heldOnPage(page()));
            assembly.readPage(page(), snapshot);
            revision = assembly.revision();
            lastRead = now;
        }
        for (int i = 0; i < snapshot.length; i++) {
            if (!java.util.Objects.equals(snapshot[i], display(i)))
                display.setItem(i, GenericStack.wrapInItemStack(snapshot[i]));
        }
    }

    @Override public void broadcastChanges() { refresh(); super.broadcastChanges(); }
    @Override public boolean stillValid(Player p) {
        if (host == null) return p.level().isClientSide;
        var pos = host.getBlockPos();
        return p == inventory.player && !host.isRemoved() && p.level() == host.getLevel()
                && p.distanceToSqr(pos.getCenter()) <= 64 && p.level().hasChunkAt(pos)
                && p.level().getBlockEntity(pos) == host && SpatialAccess.mayEdit(p, pos);
    }
    private static AEKey filterKey(ItemStack stack) {
        if (stack.isEmpty()) return null;
        var fluid = FluidUtil.getFluidContained(stack);
        if (fluid.isPresent()) return AEFluidKey.of(fluid.get());
        var generic = GenericStack.fromItemStack(stack);
        return generic == null ? null : generic.what();
    }
    @Override public boolean clickMenuButton(Player player, int button) {
        if (host == null || player.containerMenu != this || !stillValid(player)) return false;
        if (host instanceof TimePortEntity port) {
            if (button == MODE) port.toggle();
            else if (button >= TANK && button < TANK + TimePortEntity.TANKS) {
                var held = getCarried();
                if (held.isEmpty()) return false;
                var tank = port.tank(button - TANK);
                boolean pour = FluidUtil.getFluidContained(held).isPresent();
                if (pour && kind == Kind.OUTPUT) return false;
                var result = pour ? FluidUtil.tryEmptyContainer(held, tank, Integer.MAX_VALUE, player, true)
                        : FluidUtil.tryFillContainer(held, tank, Integer.MAX_VALUE, player, true);
                if (!result.isSuccess()) return false;
                if (held.getCount() == 1) setCarried(result.getResult());
                else {
                    setCarried(held.copyWithCount(held.getCount() - 1));
                    player.getInventory().placeItemBackInInventory(result.getResult());
                }
            } else return false;
        } else if (host instanceof MEAssemblyEntity assembly) {
            if (button == MODE) assembly.nextMode();
            else if (button == PREVIOUS && page() > 0) page.set(page() - 1);
            else if (button == NEXT && page() < MEAssemblyEntity.PAGES - 1) page.set(page() + 1);
            else if (button >= CONFIG && button < CLEAR + MEAssemblyEntity.PAGE_SIZE
                    && assembly.mode() == MEAssemblyEntity.Mode.MANUAL) {
                boolean clear = button >= CLEAR;
                int slot = page() * MEAssemblyEntity.PAGE_SIZE + button - (clear ? CLEAR : CONFIG);
                assembly.configure(slot, clear ? null : filterKey(getCarried()));
            } else return false;
            lastRead = Long.MIN_VALUE;
        } else return false;
        broadcastChanges();
        return true;
    }

    @Override public void clicked(int slot, int button, ClickType type, Player player) {
        if (slot >= displayStart || !stillValid(player)) return;
        super.clicked(slot, button, type, player);
    }
    @Override public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != display && super.canTakeItemForPickAll(stack, slot);
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= displayStart || !stillValid(player)) return ItemStack.EMPTY;
        var from = getSlot(index);
        if (!from.hasItem() || !from.mayPickup(player)) return ItemStack.EMPTY;
        var stack = from.getItem();
        if (kind == Kind.ME) {
            if (host instanceof MEAssemblyEntity assembly && assembly.mode() == MEAssemblyEntity.Mode.MANUAL) {
                for (int i = 0; i < snapshot.length; i++) if (display(i) == null) {
                    assembly.configure(page() * MEAssemblyEntity.PAGE_SIZE + i, filterKey(stack));
                    broadcastChanges();
                    break;
                }
            }
            return ItemStack.EMPTY; // Marking a sample transfers no items.
        }
        var original = stack.copy();
        if (index < playerStart) moveItemStackTo(stack, playerStart, displayStart, true);
        else if (kind == Kind.INPUT) moveItemStackTo(stack, 0, playerStart, false);
        if (stack.getCount() >= original.getCount()) return ItemStack.EMPTY;
        if (stack.isEmpty()) from.set(ItemStack.EMPTY);
        else from.setChanged();
        from.onTake(player, stack);
        return original;
    }
}
