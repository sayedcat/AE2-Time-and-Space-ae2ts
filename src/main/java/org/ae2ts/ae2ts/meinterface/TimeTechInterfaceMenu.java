package org.ae2ts.ae2ts.meinterface;

import appeng.menu.implementations.InterfaceMenu;
import net.minecraft.world.entity.player.Inventory;
import appeng.menu.SlotSemantic;
import appeng.menu.SlotSemantics;
import appeng.menu.slot.AppEngSlot;
import appeng.menu.guisync.GuiSync;
import appeng.api.config.Actionable;
import appeng.api.stacks.AEItemKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.entity.player.Player;

public final class TimeTechInterfaceMenu extends InterfaceMenu {
    @GuiSync(20) public int unlimitedBits;
    @GuiSync(21) public int vectorInputMode = 2;
    @GuiSync(22) public int vectorOutputMode = 2;
    @GuiSync(23) public boolean vectorOutput;
    @GuiSync(24) public boolean vectorInput = true;
    @GuiSync(25) public String vectorPageData = "[]";
    @GuiSync(26) public int vectorPageCount = 1;
    @GuiSync(27) public int vectorPage;
    @GuiSync(28) public boolean vectorViewOpen;
    @GuiSync(29) public int vectorAccelerationTier;
    @GuiSync(30) public long vectorConfiguredTime;
    @GuiSync(31) public int vectorAccelerationMask;
    @GuiSync(32) public boolean infinityMode;
    @GuiSync(33) public int inputTransferTenths=100;
    @GuiSync(34) public int outputTransferTenths=100;
    @GuiSync(35) public boolean vectorDisplay = true;
    public void setTransferInterval(boolean output,int tenths){
        if(tenths<1||tenths>1000)return;
        if(isClientSide()){sendClientAction("ae2tsTransferInterval",(output?"1:":"0:")+tenths);return;}
        var player=getPlayer();var pos=timeHost.getBlockEntity().getBlockPos();
        if(player.containerMenu!=this||!stillValid(player)||!player.mayBuild()||!player.level().mayInteract(player,pos)||!player.mayUseItemAt(pos,net.minecraft.core.Direction.UP,ItemStack.EMPTY))return;
        timeHost.timeLogic().setTransferTenths(output,tenths);broadcastChanges();
    }
    private void transferAction(String value){if(value==null||value.length()>6)return;var a=value.split(":");if(a.length!=2||!a[0].equals("0")&&!a[0].equals("1"))return;try{setTransferInterval(a[0].equals("1"),Integer.parseInt(a[1]));}catch(NumberFormatException ignored){}}
    public static final int VECTOR_PAGE_SIZE = 4;
    private int vectorRefresh;
    private final TimeTechInterfaceHost timeHost;
    private final TimeTechInterfaceBlockEntity vectorHost;
    public static final SlotSemantic RETURN = SlotSemantics.register("ae2ts_INTERFACE_RETURN", false, -100);
    public TimeTechInterfaceMenu(int id, Inventory inventory, TimeTechInterfaceHost host) {
        super(TimeTechInterfaceRegistration.MENU.get(), id, inventory, host);
        timeHost = host;
        vectorHost = host instanceof TimeTechInterfaceBlockEntity block ? block : null;
        registerClientAction("ae2tsTransferInterval",String.class,this::transferAction);
        registerClientAction("ae2tsToggleUnlimited", Integer.class, this::toggleUnlimited);
        registerClientAction("ae2tsVectorMode", Boolean.class, this::cycleVectorMode);
        registerClientAction("ae2tsVectorView", Boolean.class, this::setVectorView);
        registerClientAction("ae2tsVectorDisplay", Boolean.class, this::setVectorDisplay);
        registerClientAction("ae2tsVectorPage", Integer.class, this::setVectorPage);
        registerClientAction("ae2tsVectorDisconnect", Integer.class, this::disconnectVector);
        registerClientAction("ae2tsVectorPortSetting", String.class, this::changeVectorPort);
        registerClientAction("ae2tsPartAcceleration", Integer.class, this::setPartAcceleration);
        registerClientAction("ae2tsPartInfinityMode", Boolean.class, this::setInfinityMode);
        var wrapper = host.getReturnInventory().createMenuWrapper();
        for (int i = 0; i < wrapper.size(); i++) {
            var slot = new AppEngSlot(wrapper, i);
            addSlot(slot, RETURN);
        }
    }

    public boolean supportsUnlimited() { return timeHost.timeLogic().supportsUnlimited(); }
    public boolean supportsVector() { return vectorHost != null; }
    public boolean supportsInfinityMode() {
        return timeHost.supportsInfinityMode();
    }
    public void setInfinityMode(boolean enabled) {
        if (!supportsInfinityMode()) return;
        if (isClientSide()) { sendClientAction("ae2tsPartInfinityMode", enabled); return; }
        var player = getPlayer();
        var pos = timeHost.getBlockEntity().getBlockPos();
        var side = timeHost instanceof TimeTechInterfacePart part ? part.getSide() : net.minecraft.core.Direction.UP;
        if (player.containerMenu != this || !stillValid(player) || !player.mayBuild()
                || !player.level().mayInteract(player, pos)
                || !player.mayUseItemAt(pos, side, ItemStack.EMPTY)) return;
        timeHost.setInfinityMode(enabled);
        broadcastChanges();
    }
    public void setPartAcceleration(int tier) {
        if (!(timeHost instanceof TimeTechInterfacePart part)) return;
        if (isClientSide()) { sendClientAction("ae2tsPartAcceleration", tier); return; }
        var player = getPlayer();
        var pos = part.getBlockEntity().getBlockPos();
        if (player.containerMenu!=this || !stillValid(player) || !player.mayBuild() || !player.level().mayInteract(player, pos)
                || !player.mayUseItemAt(pos, part.getSide(), ItemStack.EMPTY)) return;
        part.toggleAcceleration(tier);
        broadcastChanges();
    }
    public ItemStack vectorSourceIcon() { return timeHost.getMainMenuIcon(); }
    public void setVectorView(boolean open) {
        if (!supportsVector()) return;
        if (isClientSide()) { sendClientAction("ae2tsVectorView", open); return; }
        if (!stillValid(getPlayer())) return;
        vectorViewOpen = open; vectorRefresh = 0;
        if (open) vectorPage = 0;
        broadcastChanges();
    }
    public void setVectorDisplay(boolean visible) {
        if (!supportsVector()) return;
        if (isClientSide()) { sendClientAction("ae2tsVectorDisplay", visible); return; }
        var player = getPlayer();
        if (player.containerMenu != this || !stillValid(player) || !player.mayBuild()
                || !player.level().mayInteract(player, vectorHost.getBlockPos())) return;
        vectorHost.vectorConnections().setDisplay(visible);
        broadcastChanges();
    }
    public void setVectorPage(int page) {
        if (!supportsVector()) return;
        if (isClientSide()) { sendClientAction("ae2tsVectorPage", page); return; }
        if (!vectorViewOpen || !stillValid(getPlayer())) return;
        vectorPage = Math.clamp(page, 0, vectorPageCount - 1); vectorRefresh = 0;
        broadcastChanges();
    }
    public void disconnectVector(int number) {
        if (!supportsVector()) return;
        if (isClientSide()) { sendClientAction("ae2tsVectorDisconnect", number); return; }
        var player = getPlayer();
        if (!vectorViewOpen || !stillValid(player) || !player.mayBuild()
                || !player.level().mayInteract(player, vectorHost.getBlockPos())
                || !player.mayUseItemAt(vectorHost.getBlockPos(), net.minecraft.core.Direction.UP, ItemStack.EMPTY)) return;
        // The active menu identifies the source; no client-provided positions or other interfaces are trusted.
        if (vectorHost.vectorConnections().disconnect(number)) { vectorRefresh = 0; broadcastChanges(); }
    }
    private void refreshVectorPage() {
        var links = vectorHost.vectorConnections().ports().stream().filter(org.ae2ts.ae2ts.vector.VectorConnections.Port::connected).toList();
        vectorPageCount = Math.max(1, (links.size() + VECTOR_PAGE_SIZE - 1) / VECTOR_PAGE_SIZE);
        vectorPage = Math.clamp(vectorPage, 0, vectorPageCount - 1);
        var rows = new com.google.gson.JsonArray();
        var level = vectorHost.getLevel();
        for (int i = vectorPage * VECTOR_PAGE_SIZE; i < Math.min(links.size(), (vectorPage + 1) * VECTOR_PAGE_SIZE); i++) {
            var port = links.get(i); var row = new com.google.gson.JsonObject();
            row.addProperty("number", port.number());
            row.addProperty("x", port.target().getX()); row.addProperty("y", port.target().getY()); row.addProperty("z", port.target().getZ());
            row.addProperty("face", port.targetFace().getSerializedName());
            var own = vectorHost.vectorConnections().settings(port);
            row.addProperty("input", own.input().ordinal()); row.addProperty("output", own.output().ordinal());
            row.addProperty("inputEnabled", own.inputEnabled()); row.addProperty("outputEnabled", own.outputEnabled());
            row.addProperty("tier", own.tier());
            if (level != null && level.hasChunkAt(port.target()))
                row.addProperty("block", net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(port.target()).getBlock()).toString());
            rows.add(row);
        }
        vectorPageData = rows.toString();
    }
    public void cycleVectorMode(boolean output) {
        if (isClientSide()) { sendClientAction("ae2tsVectorMode", output); return; }
        var player=getPlayer();var pos=timeHost.getBlockEntity().getBlockPos();
        if (player.containerMenu!=this||!stillValid(player)||!player.mayBuild()||!player.level().mayInteract(player,pos)) return;
        if (timeHost instanceof TimeTechInterfacePart part) {if(output)part.cycleOutputItems();else part.cycleMode(false);}
        else {if(output)vectorHost.vectorConnections().cycleOutputItems();else vectorHost.vectorConnections().cycleMode(false);}
        broadcastChanges();
    }
    public void changeVectorPort(String request) {
        if (!supportsVector()) return;
        if (request == null || request.length() > 48) return;
        if (isClientSide()) { sendClientAction("ae2tsVectorPortSetting", request); return; }
        var player = getPlayer();
        if (!vectorViewOpen || !stillValid(player) || !player.mayBuild()
                || !player.level().mayInteract(player, vectorHost.getBlockPos())
                || !player.mayUseItemAt(vectorHost.getBlockPos(), net.minecraft.core.Direction.UP, ItemStack.EMPTY)) return;
        try {
            var parts = request.split(":", -1); if (parts.length != 3) return;
            int number = Integer.parseInt(parts[0]), field = Integer.parseInt(parts[1]), value = Integer.parseInt(parts[2]);
            var port = vectorHost.vectorConnections().get(number);
            // Only the displayed page can be edited; disconnected/stale rows cannot affect a replacement target.
            var visible = vectorHost.vectorConnections().ports().stream().filter(org.ae2ts.ae2ts.vector.VectorConnections.Port::connected).toList();
            int index = visible.indexOf(port);
            if (index < vectorPage * VECTOR_PAGE_SIZE || index >= (vectorPage+1) * VECTOR_PAGE_SIZE) return;
            boolean changed = field == 2 ? vectorHost.vectorConnections().togglePortAcceleration(number,value)
                    : value == 0 && (field == 0 ? vectorHost.vectorConnections().cyclePortMode(number,false):field == 1 && vectorHost.vectorConnections().cyclePortItems(number));
            if (changed) { vectorRefresh = 0; broadcastChanges(); }
        } catch (NumberFormatException ignored) { }
    }
    public boolean isUnlimited(int slot) { return supportsUnlimited() && slot >= 0 && slot < 9 && (unlimitedBits & (1 << slot)) != 0; }
    public net.minecraft.network.chat.Component configuredTimeLabel() {
        return net.minecraft.network.chat.Component.translatable("gui.ae2ts.vector.manager.configured",
                vectorConfiguredTime == Long.MAX_VALUE ? "∞" : Long.toString(vectorConfiguredTime / 1000));
    }
    public void toggleUnlimited(int slot) {
        if (!supportsUnlimited() || slot < 0 || slot >= 9) return;
        if (isClientSide()) { sendClientAction("ae2tsToggleUnlimited", slot); return; }
        if (!stillValid(getPlayer()) || timeHost.getConfig().getKey(slot) == null) return;
        timeHost.timeLogic().setUnlimited(slot, !timeHost.timeLogic().isUnlimited(slot));
        broadcastChanges();
    }
    @Override public void broadcastChanges() {
        if (!isClientSide()) {
            inputTransferTenths=timeHost.timeLogic().transferTenths(false);outputTransferTenths=timeHost.timeLogic().transferTenths(true);
            unlimitedBits = timeHost.timeLogic().unlimitedBits();
            infinityMode = timeHost.infinityMode();
            if (supportsVector()) {
                if (vectorViewOpen && vectorRefresh-- <= 0) { refreshVectorPage(); vectorRefresh = 10; }
                vectorInputMode = vectorHost.vectorConnections().inputMode().ordinal();
                vectorOutputMode = vectorHost.vectorConnections().outputMode().ordinal();
                vectorOutput = vectorHost.vectorConnections().output();
                vectorInput = vectorHost.vectorConnections().inputEnabled();
                vectorAccelerationTier = vectorHost.vectorConnections().accelerationTier();
                vectorConfiguredTime = vectorHost.vectorConnections().configuredTime();
                vectorAccelerationMask = vectorHost.vectorConnections().accelerationMask();
                vectorDisplay = vectorHost.vectorConnections().display();
            } else {
                vectorViewOpen = false; vectorPageData = "[]";
                vectorDisplay = false;
                var part = (TimeTechInterfacePart)timeHost;
                vectorAccelerationTier = part.accelerationTier();
                vectorConfiguredTime = part.configuredTime();
                vectorAccelerationMask = part.accelerationMask();
                vectorInputMode = part.resourceMode(false).ordinal();
                vectorOutputMode = part.resourceMode(true).ordinal();
                vectorInput = part.resourceMode(false) != org.ae2ts.ae2ts.vector.VectorResourceMode.REJECT;
                vectorOutput = part.resourceMode(true) != org.ae2ts.ae2ts.vector.VectorResourceMode.REJECT;
            }
        }
        super.broadcastChanges();
    }
    @Override public void openSetAmountMenu(int slot) {
        if (slot < 0 || slot >= 9) return;
        if (!isClientSide()) {
            if (!stillValid(getPlayer())) return;
            timeHost.timeLogic().setUnlimited(slot, false);
        }
        super.openSetAmountMenu(slot);
    }

    private int stockIndex(int slotId) {
        if (slotId < 0 || slotId >= slots.size()) return -1;
        return getSlots(SlotSemantics.STORAGE).indexOf(slots.get(slotId));
    }
    @Override public boolean canDragTo(net.minecraft.world.inventory.Slot slot) {
        return !getSlots(SlotSemantics.STORAGE).contains(slot) && super.canDragTo(slot);
    }
    @Override public void swapSlotContents(int a, int b) {
        int stock = stockIndex(a) >= 0 ? a : stockIndex(b) >= 0 ? b : -1;
        int other = stock == a ? b : a;
        if (stock < 0) { super.swapSlotContents(a, b); return; }
        if (other >= 0 && other < slots.size() && isPlayerSideSlot(slots.get(other))) {
            int inventorySlot = slots.get(other).getContainerSlot();
            if (inventorySlot >= 0 && inventorySlot < 9) clicked(stock, inventorySlot, ClickType.SWAP, getPlayer());
        }
    }
    @Override protected boolean isValidQuickMoveDestination(net.minecraft.world.inventory.Slot slot, ItemStack stack, boolean fromPlayer) {
        return !getSlots(SlotSemantics.STORAGE).contains(slot) && super.isValidQuickMoveDestination(slot, stack, fromPlayer);
    }
    @Override public void clicked(int slotId, int button, ClickType type, Player player) {
        int stockSlot = stockIndex(slotId);
        if (stockSlot < 0) { super.clicked(slotId, button, type, player); return; }
        if (isClientSide() || !stillValid(player)) return;
        var stock = timeHost.getStorage();
        var key = stock.getKey(stockSlot);
        // Fluid/time container operations remain in AE's generic inventory action handler.
        if (type == ClickType.QUICK_MOVE) { quickMoveStack(player, slotId); return; }
        if (type == ClickType.PICKUP && (button == 0 || button == 1)) {
            var held = getCarried();
            if (!held.isEmpty()) {
                var heldKey = AEItemKey.of(held);
                long inserted = stock.insert(stockSlot, heldKey, button == 1 ? 1 : held.getCount(), Actionable.MODULATE);
                if (inserted > 0) { var remaining = held.copy(); remaining.shrink((int) inserted); setCarried(remaining); }
            } else if (key instanceof AEItemKey item) {
                long count = stock.getAmount(stockSlot);
                int requested = (int) Math.min(item.getMaxStackSize(), button == 1 ? (count / 2 + count % 2) : count);
                long extracted = stock.extract(stockSlot, item, requested, Actionable.MODULATE);
                if (extracted > 0) setCarried(item.toStack((int) extracted));
            }
        } else if (type == ClickType.THROW && getCarried().isEmpty() && key instanceof AEItemKey item) {
            long extracted = stock.extract(stockSlot, item, button == 0 ? 1 : item.getMaxStackSize(), Actionable.MODULATE);
            if (extracted > 0) player.drop(item.toStack((int) extracted), true);
        } else if (type == ClickType.SWAP && button >= 0 && button <= 8) {
            var held = player.getInventory().getItem(button);
            if (held.isEmpty() && key instanceof AEItemKey item) {
                long extracted = stock.extract(stockSlot, item, item.getMaxStackSize(), Actionable.MODULATE);
                if (extracted > 0) player.getInventory().setItem(button, item.toStack((int) extracted));
            } else if (!held.isEmpty()) {
                long inserted = stock.insert(stockSlot, AEItemKey.of(held), held.getCount(), Actionable.MODULATE);
                held.shrink((int) inserted);
            }
        } else if (type == ClickType.CLONE && player.isCreative() && getCarried().isEmpty() && key instanceof AEItemKey item) {
            setCarried(item.toStack(item.getMaxStackSize()));
        }
        broadcastChanges();
    }

    @Override public ItemStack quickMoveStack(Player player, int slotId) {
        if (slotId < 0 || slotId >= slots.size()) return ItemStack.EMPTY;
        int index = stockIndex(slotId);
        if (index < 0) {
            if (!isClientSide() && slotId >= 0 && slotId < slots.size() && isPlayerSideSlot(slots.get(slotId)) && stillValid(player)) {
                var source = slots.get(slotId);
                var stack = source.getItem();
                if (getSlots(SlotSemantics.UPGRADE).stream().anyMatch(s -> s.mayPlace(stack)))
                    return super.quickMoveStack(player, slotId);
                if (!stack.isEmpty()) {
                    int moved = 0;
                    for (int i = 0; i < timeHost.getStorage().size() && moved < stack.getCount(); i++)
                        moved += (int) timeHost.getStorage().insert(i, AEItemKey.of(stack), stack.getCount() - moved, Actionable.MODULATE);
                    if (moved > 0) source.remove(moved);
                }
            }
            return super.quickMoveStack(player, slotId);
        }
        if (isClientSide() || !stillValid(player)) return ItemStack.EMPTY;
        var stock = timeHost.getStorage();
        if (!(stock.getKey(index) instanceof AEItemKey item)) return ItemStack.EMPTY;
        int wanted = (int) Math.min(stock.getAmount(index), item.getMaxStackSize());
        if (wanted <= 0) return ItemStack.EMPTY;
        // Simulate destination room before touching real network materials.
        int room = 0;
        for (int i = 0; i < 36; i++) {
            var existing = player.getInventory().getItem(i);
            if (existing.isEmpty()) room += item.getMaxStackSize();
            else if (item.matches(existing)) room += Math.max(0, existing.getMaxStackSize() - existing.getCount());
        }
        int extracted = (int) stock.extract(index, item, Math.min(wanted, room), Actionable.MODULATE);
        if (extracted == 0) return ItemStack.EMPTY;
        var result = item.toStack(extracted);
        player.getInventory().add(result);
        if (!result.isEmpty()) player.drop(result, false);
        broadcastChanges();
        return ItemStack.EMPTY;
    }
}


