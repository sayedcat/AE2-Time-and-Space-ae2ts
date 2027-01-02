package org.ae2ts.ae2ts;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.security.IActionSource;
import appeng.blockentity.networking.WirelessAccessPointBlockEntity;
import appeng.crafting.CraftingLink;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import appeng.me.service.CraftingService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.ae2ts.ae2ts.mixin.CraftingServiceAccessor;

@EventBusSubscriber(modid = Ae2ts.MOD_ID)
public final class BrainInterfaceManager {
    private static final String IMPLANT = "Ae2tsBrainImplant";
    private static final Map<UUID, RuntimeCpu> LIVE = new HashMap<>();
    private BrainInterfaceManager() {}

    public static boolean hasImplant(Player player) { return player.getPersistentData().contains(IMPLANT); }

    public static void install(ServerPlayer player, ItemStack stack) {
        if (hasImplant(player)) { message(player, "already_used"); return; }
        var ap = accessPoint(player, stack);
        if (ap == null || !ap.isActive()) { message(player, "unavailable"); return; }
        ItemStack installed = stack.copyWithCount(1);
        CompoundTag record = new CompoundTag();
        record.put("Stack", installed.save(player.registryAccess()));
        // CPU contents follow the item when it is removed and installed again.
        CompoundTag custom = installed.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (custom.contains("BrainCpu")) record.put("Cpu", custom.getCompound("BrainCpu").copy());
        player.getPersistentData().put(IMPLANT, record);
        stack.shrink(1); // Creative mode also consumes exactly one: installation must not duplicate the item.
        RuntimeCpu cpu = new RuntimeCpu(player, installed);
        LIVE.put(player.getUUID(), cpu);
        cpu.refresh(); cpu.save();
        BrainInterfaceNetwork.sync(player);
    }

    public static void uninstall(ServerPlayer player) {
        if (!hasImplant(player)) return;
        // Keep the implant installed if there is no room, so no item is lost or thrown on the ground.
        if (player.getInventory().getFreeSlot() < 0) { message(player, "inventory_full"); return; }
        RuntimeCpu cpu = LIVE.get(player.getUUID());
        if (cpu != null) {
            cpu.cluster.cancelJob(); // Return buffered materials to the network first.
            cpu.save();
        }
        CompoundTag record = player.getPersistentData().getCompound(IMPLANT);
        ItemStack returned = ItemStack.parseOptional(player.registryAccess(), record.getCompound("Stack"));
        if (record.contains("Cpu")) {
            CustomData.update(DataComponents.CUSTOM_DATA, returned, tag -> tag.put("BrainCpu", record.getCompound("Cpu").copy()));
        }
        if (returned.isEmpty() || !player.getInventory().add(returned)) return;
        if (cpu != null) cpu.detach();
        LIVE.remove(player.getUUID());
        player.getPersistentData().remove(IMPLANT);
        BrainInterfaceNetwork.sync(player);
        player.getInventory().setChanged();
        message(player, "removed");
    }

    private static WirelessAccessPointBlockEntity accessPoint(ServerPlayer player, ItemStack stack) {
        var pos = BrainInterfaceItem.connection(stack);
        if (pos == null) return null;
        ServerLevel level = player.server.getLevel(pos.dimension());
        if (level == null || !level.hasChunkAt(pos.pos())) return null;
        if (level.getBlockEntity(pos.pos()) instanceof WirelessAccessPointBlockEntity ap) return ap;
        return null;
    }

    public static void collect(IGrid grid, Set<CraftingCPUCluster> cpus) {
        restoreOnlineCpus();
        for (RuntimeCpu cpu : LIVE.values()) {
            if (cpu.grid == grid) {
                cpus.add(cpu.cluster);
                // Rebuilding AE2's CPU list must also restore the saved job's requester link.
                if (cpu.cluster.craftingLogic.getLastLink() instanceof CraftingLink link)
                    ((CraftingService) grid.getCraftingService()).addLink(link);
            }
        }
    }

    // Terminals and AE2 may query the list before our post-tick handler after loading a world.
    // Reconcile from player NBT at the point of use as well as during regular server ticks.
    public static void restoreOnlineCpus() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || !server.isSameThread()) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) restore(player);
    }

    public static RuntimeCpu damageCpu(ServerPlayer player){restore(player);return LIVE.get(player.getUUID());}
    private static void restore(ServerPlayer player) {
        RuntimeCpu cpu = LIVE.get(player.getUUID());
        if (!hasImplant(player)) {
            if (cpu != null) { cpu.detach(); LIVE.remove(player.getUUID()); }
            return;
        }
        if (cpu == null || cpu.player != player) {
            if (cpu != null) { cpu.save(); cpu.detach(); }
            cpu = new RuntimeCpu(player, ItemStack.parseOptional(player.registryAccess(),
                    player.getPersistentData().getCompound(IMPLANT).getCompound("Stack")));
            LIVE.put(player.getUUID(), cpu);
        }
        cpu.refresh();
    }

    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            restore(player);
            BrainInterfaceNetwork.sync(player);
        }
    }

    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) BrainInterfaceNetwork.sync(player);
    }

    static ItemStack installedStack(ServerPlayer player) {
        if (!hasImplant(player)) return ItemStack.EMPTY;
        var cpu = LIVE.get(player.getUUID());
        if (cpu == null || cpu.player != player) {
            restore(player);
            cpu = LIVE.get(player.getUUID());
        }
        return cpu == null ? ItemStack.EMPTY : cpu.stack;
    }

    static void saveInstalledStack(ServerPlayer player, ItemStack stack) {
        if (!stack.isEmpty() && installedStack(player) == stack) LIVE.get(player.getUUID()).saveStack();
    }

    // Keep a single live matrix even while switching between the terminal, its submenus and compact mode.
    static appeng.util.inv.AppEngInternalInventory craftingMatrix(ServerPlayer player, ItemStack stack) {
        var cpu = LIVE.get(player.getUUID());
        if (cpu == null || cpu.player != player || cpu.stack != stack)
            throw new IllegalStateException("Brain interface is no longer installed");
        if (cpu.matrix == null) {
            cpu.matrix = new appeng.util.inv.AppEngInternalInventory(new appeng.util.inv.InternalInventoryHost() {
                @Override public boolean isClientSide() { return false; }
                @Override public void saveChangedInventory(appeng.util.inv.AppEngInternalInventory inv) {
                    cpu.matrixDirty = true;
                }
            }, 9);
            cpu.matrix.fromItemContainerContents(stack.getOrDefault(appeng.api.ids.AEComponents.CRAFTING_INV,
                    net.minecraft.world.item.component.ItemContainerContents.EMPTY));
        }
        return cpu.matrix;
    }

    static IGridNode terminalNode(ServerPlayer player, ItemStack stack) {
        if (!player.isAlive() || player.isSpectator() || installedStack(player) != stack) return null;
        var ap = accessPoint(player, stack);
        var node = ap == null || !ap.isActive() ? null : ap.getActionableNode();
        return node != null && node.isActive() ? node : null;
    }

    @SubscribeEvent public static void beforeTick(ServerTickEvent.Pre event) {
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) restore(player);
    }

    @SubscribeEvent public static void tick(ServerTickEvent.Post event) {
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            restore(player);
            // AE2 does not mark every execution tick dirty. Persist the complete job, not just installation state.
            RuntimeCpu cpu = LIVE.get(player.getUUID());
            if (cpu != null) {cpu.tickDamage();cpu.save();}
        }
    }

    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        RuntimeCpu cpu = LIVE.remove(event.getEntity().getUUID());
        if (cpu != null) { cpu.save(); cpu.detach(); }
    }

    @SubscribeEvent public static void clonePlayer(PlayerEvent.Clone event) {
        RuntimeCpu cpu = LIVE.remove(event.getOriginal().getUUID());
        if (cpu != null) { cpu.save(); cpu.detach(); }
        if (hasImplant(event.getOriginal())) event.getEntity().getPersistentData().put(IMPLANT,
                event.getOriginal().getPersistentData().getCompound(IMPLANT).copy());
    }

    @SubscribeEvent public static void stopping(ServerStoppingEvent event) {
        for (RuntimeCpu cpu : LIVE.values()) { cpu.save(); cpu.detach(); }
        LIVE.clear();
    }

    private static void message(ServerPlayer player, String suffix) {
        player.displayClientMessage(Component.translatable("message.ae2ts.brain_interface." + suffix), true);
    }

    public static final class RuntimeCpu {
        private ServerPlayer player;
        private final ItemStack stack;
        public final CraftingCPUCluster cluster;
        private IGrid grid;
        private IGridNode node;
        private ServerLevel level;
        private boolean loaded;
        private appeng.util.inv.AppEngInternalInventory matrix;
        private boolean matrixDirty;
        private long damageBytes,damageTicks;
        public long damageBytes(){return damageBytes;}
        public boolean damageBusy(){return damageTicks>0;}
        public boolean absorbDamage(float amount){
            if(!Float.isFinite(amount)||amount<=0||node==null||!node.isActive()||cluster.isBusy())return false;
            double bytes=Math.ceil((double)amount*1048576d);
            if(bytes>512L*1024*1024)return false;
            damageBytes=(long)bytes;damageTicks=Math.max(1,(long)Math.ceil((double)damageBytes/1048576d*5d/33d));save();return true;
        }
        private void tickDamage(){if(damageTicks>0&&node!=null&&node.isActive()){damageTicks--;if(damageTicks==0)damageBytes=0;}}


        private RuntimeCpu(ServerPlayer player, ItemStack stack) {
            this.player = player;
            this.stack = stack;
            this.level = player.serverLevel();
            cluster = new CraftingCPUCluster(BlockPos.ZERO, BlockPos.ZERO);
            ((BrainCpuBridge) (Object) cluster).ae2ts$setHost(this);
        }
        public IGridNode node() { return node; }
        public String stableIdentity() { return "ae2ts:brain:" + player.getUUID(); }
        public ServerLevel level() { return level; }
        public IActionSource source() { return IActionSource.ofPlayer(player); }

        private void refresh() {
            var ap = accessPoint(player, stack);
            IGridNode nextNode = ap == null ? null : ap.getActionableNode();
            IGrid nextGrid = nextNode == null ? null : nextNode.getGrid();
            if (grid != nextGrid) {
                save(); detach();
                node = nextNode;
                grid = nextGrid;
            } else node = nextNode;
            if (ap != null) level = (ServerLevel) ap.getLevel();
            if (grid == null) return;
            if (!loaded) {
                CompoundTag record = player.getPersistentData().getCompound(IMPLANT);
                // Loading settings calls markDirty; do not save over partially restored CPU state.
                if (record.contains("Cpu")) {
                    var saved=record.getCompound("Cpu");
                    damageBytes=Math.clamp(saved.getLong("BrainDamageBytes"),0,512L*1024*1024);
                    damageTicks=Math.max(0,saved.getLong("BrainDamageTicks"));
                    if(damageTicks==0)damageBytes=0;
                    cluster.readFromNBT(saved.copy(), player.registryAccess());
                }
                loaded = true;
            }
            var service = (CraftingService) grid.getCraftingService();
            if (((CraftingServiceAccessor) service).ae2ts$getCpus().add(cluster)
                    && cluster.craftingLogic.getLastLink() instanceof CraftingLink link) service.addLink(link);
        }

        private void detach() {
            if (grid != null) ((CraftingServiceAccessor) grid.getCraftingService()).ae2ts$getCpus().remove(cluster);
            grid = null; node = null;
        }

        private void saveStack() {
            if (matrixDirty) {
                stack.set(appeng.api.ids.AEComponents.CRAFTING_INV, matrix.toItemContainerContents());
                matrixDirty = false;
            }
            player.getPersistentData().getCompound(IMPLANT).put("Stack", stack.save(player.registryAccess()));
        }

        public void save() {
            if (matrixDirty && hasImplant(player)) saveStack();
            if (!loaded || !hasImplant(player)) return;
            CompoundTag data = new CompoundTag();
            cluster.writeToNBT(data, player.registryAccess());
            data.putLong("BrainDamageBytes",damageBytes);data.putLong("BrainDamageTicks",damageTicks);
            player.getPersistentData().getCompound(IMPLANT).put("Cpu", data);
        }
    }
}

