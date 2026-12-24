package org.ae2ts.ae2ts;

import java.util.List;
import java.util.Map;
import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.features.GridLinkables;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.blockentity.networking.WirelessAccessPointBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.crafting.CraftingPlan;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import appeng.me.service.CraftingService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public class BrainInterfaceGameTests {
    @GameTest(template = "empty", timeoutTicks = 500)
    public static void restorePlayerAndNetwork(GameTestHelper h) {
        h.setBlock(1, 1, 1, AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2, 1, 1, AEBlocks.WIRELESS_ACCESS_POINT.block());
        h.runAtTickTime(5, () -> connectTestNetwork(h));
        h.runAtTickTime(100, () -> {
            var ap = (WirelessAccessPointBlockEntity) h.getBlockEntity(new BlockPos(2, 1, 1));
            var player = GameTestPlayers.create(h);
            var stack = new ItemStack(Ae2ts.BRAIN_INTERFACE.get());
            new BrainInterfaceItem.LinkHandler().link(stack,
                    GlobalPos.of(h.getLevel().dimension(), ap.getBlockPos()));
            BrainInterfaceManager.install(player, stack);
            h.assertTrue(BrainInterfaceManager.hasImplant(player), "Install must succeed before restart");
            var damageCpu=BrainInterfaceManager.damageCpu(player);
            h.assertFalse(damageCpu.absorbDamage(513),"Over-capacity damage cannot be converted");
            h.assertTrue(damageCpu.absorbDamage(1)&&damageCpu.damageBytes()==1048576&&damageCpu.cluster.isBusy(),"One damage reserves one MiB and blocks CPU");
            h.assertFalse(damageCpu.absorbDamage(1),"Busy damage task cannot absorb another hit");
            // Restore the existing idle restart fixture after checking the persistent damage record.
            var damageSave=player.getPersistentData().getCompound("Ae2tsBrainImplant").getCompound("Cpu");
            h.assertTrue(damageSave.getLong("BrainDamageTicks")==1,"Damage duration follows ceil(MiB*5/33) ticks");
            org.ae2ts.ae2ts.crafting.MachineReflection.set(damageCpu,"damageTicks",0L);
            org.ae2ts.ae2ts.crafting.MachineReflection.set(damageCpu,"damageBytes",0L);damageCpu.save();

            var savedPlayer = player.saveWithoutId(new net.minecraft.nbt.CompoundTag());
            var profile = player.getGameProfile();
            h.getLevel().getServer().getPlayerList().remove(player);
            // Recreate the player and access point, as world loading does, rather than reusing either object.
            h.setBlock(1, 1, 1, net.minecraft.world.level.block.Blocks.AIR);
            h.setBlock(2, 1, 1, net.minecraft.world.level.block.Blocks.AIR);
            h.setBlock(2, 1, 1, AEBlocks.WIRELESS_ACCESS_POINT.block());
            ((WirelessAccessPointBlockEntity) h.getBlockEntity(new BlockPos(2, 1, 1)))
                    .getMainNode().setExposedOnSides(java.util.Set.of());
            var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(profile, false);
            var restored = new net.minecraft.server.level.ServerPlayer(h.getLevel().getServer(), h.getLevel(), profile,
                    cookie.clientInformation());
            restored.load(savedPlayer);
            var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
            new io.netty.channel.embedded.EmbeddedChannel(connection);
            net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(connection);
            h.getLevel().getServer().getPlayerList().placeNewPlayer(connection, restored, cookie);
            h.assertTrue(BrainInterfaceManager.hasImplant(restored), "Player NBT must retain the implant");
            // Grid removal and the small inherited energy buffer settle over several ticks.
            h.runAfterDelay(40, () -> {
                var loadingAp = (WirelessAccessPointBlockEntity) h.getBlockEntity(new BlockPos(2, 1, 1));
                var registered = ((org.ae2ts.ae2ts.mixin.CraftingServiceAccessor)
                        loadingAp.getGrid().getCraftingService()).ae2ts$getCpus();
                h.assertTrue(registered.size() == 1,
                        "Restored CPU must register while the access point is still offline");
                h.assertFalse(loadingAp.isActive(), "Access point must remain unpowered in the loading test");
            });
            h.runAfterDelay(60, () -> {
                h.setBlock(1, 1, 1, AEBlocks.CREATIVE_ENERGY_CELL.block());
                h.runAfterDelay(5, () -> connectTestNetwork(h));
            });
            h.runAfterDelay(160, () -> {
                var reloadedAp = (WirelessAccessPointBlockEntity) h.getBlockEntity(new BlockPos(2, 1, 1));
                var service = (CraftingService) reloadedAp.getGrid().getCraftingService();
                h.assertTrue(service.getCpus().size() == 1, "Restored player must register exactly one CPU after network startup");
                var cpu = (CraftingCPUCluster) service.getCpus().iterator().next();
                h.assertTrue(cpu.isActive() && !cpu.isBusy(), "Restored CPU must be online and idle");
                var plan = new CraftingPlan(new GenericStack(AEItemKey.of(Items.GOLD_INGOT), 1), 64, false, false,
                        new KeyCounter(), new KeyCounter(), new KeyCounter(), Map.of());
                BrainInterfaceManager.logout(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent(restored));
                h.assertTrue(((org.ae2ts.ae2ts.mixin.CraftingServiceAccessor) service).ae2ts$getCpus().isEmpty(),
                        "Clear runtime state before direct automatic submission");
                var result = service.submitJob(plan, null, null, false, IActionSource.ofPlayer(restored));
                h.assertTrue(result.successful(), "Automatic CPU selection after restart must accept a job: " + result.errorCode());
                BrainInterfaceManager.uninstall(restored);
                h.getLevel().getServer().getPlayerList().remove(restored);
                h.succeed();
            });
        });
    }

    private static void connectTestNetwork(GameTestHelper h) {
        var energy = (appeng.blockentity.networking.CreativeEnergyCellBlockEntity) h.getBlockEntity(new BlockPos(1, 1, 1));
        var ap = (WirelessAccessPointBlockEntity) h.getBlockEntity(new BlockPos(2, 1, 1));
        if (energy.getActionableNode().getGrid() != ap.getActionableNode().getGrid())
            appeng.api.networking.GridHelper.createConnection(energy.getActionableNode(), ap.getActionableNode());
    }


    @GameTest(template = "empty", timeoutTicks = 300)
    public static void installCraftRemove(GameTestHelper h) {
        h.setBlock(1, 1, 1, AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2, 1, 1, AEBlocks.WIRELESS_ACCESS_POINT.block());
        h.runAtTickTime(5, () -> {
            var energy = (appeng.blockentity.networking.CreativeEnergyCellBlockEntity) h.getBlockEntity(new BlockPos(1, 1, 1));
            var wireless = (WirelessAccessPointBlockEntity) h.getBlockEntity(new BlockPos(2, 1, 1));
            if (energy.getActionableNode().getGrid() != wireless.getActionableNode().getGrid())
                appeng.api.networking.GridHelper.createConnection(energy.getActionableNode(), wireless.getActionableNode());
        });
        h.runAtTickTime(100, () -> {
            var ap = (WirelessAccessPointBlockEntity) h.getBlockEntity(new BlockPos(2, 1, 1));
            h.assertTrue(ap.isActive(), "Access point must be powered and active");
            var player = GameTestPlayers.create(h);
            var stack = new ItemStack(Ae2ts.BRAIN_INTERFACE.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            h.assertTrue(BrainInterfaceItem.connection(stack) == null, "New item must be disconnected");
            h.assertTrue(stack.use(h.getLevel(), player, InteractionHand.MAIN_HAND).getResult() == net.minecraft.world.InteractionResult.FAIL,
                    "Disconnected item must refuse use");
            var handler = GridLinkables.get(stack.getItem());
            h.assertTrue(handler != null && handler.canLink(stack), "Access point linking slot must accept item");
            handler.link(stack, GlobalPos.of(h.getLevel().dimension(), h.absolutePos(new BlockPos(2, 1, 1))));
            h.assertTrue(BrainInterfaceItem.connection(stack) != null, "Binding must activate item");
            h.assertTrue(stack.getUseDuration(player) == 40, "Installation must require holding right-click for 2 seconds");
            stack.finishUsingItem(h.getLevel(), player);
            h.assertTrue(BrainInterfaceManager.hasImplant(player), "Player must have implant");
            h.assertTrue(stack.isEmpty(), "Installation must consume stack");
            var service = (CraftingService) ap.getGrid().getCraftingService();
            h.assertTrue(service.getCpus().size() == 1, "Network must contain exactly one real CPU");
            var cpu = (CraftingCPUCluster) service.getCpus().iterator().next();
            h.assertTrue(cpu.getAvailableStorage() == 512L * 1024 * 1024, "CPU must provide 512 MiB");
            h.assertTrue(cpu.getCoProcessors() + 1 == 33, "CPU must execute 33 parallel operations");
            h.assertTrue(cpu.getName() != null, "CPU must have a display name");
            var second = new ItemStack(Ae2ts.BRAIN_INTERFACE.get());
            handler.link(second, BrainInterfaceItem.connection(ItemStack.parseOptional(player.registryAccess(),
                    player.getPersistentData().getCompound("Ae2tsBrainImplant").getCompound("Stack"))));
            BrainInterfaceManager.install(player, second);
            h.assertTrue(second.getCount() == 1 && service.getCpus().size() == 1, "A second installation must be refused");

            // Supply a real AE2 processing pattern, a mounted inventory, and an immediate test machine.
            AEItemKey input = AEItemKey.of(Items.IRON_INGOT), output = AEItemKey.of(Items.GOLD_INGOT);
            KeyCounter inventory = new KeyCounter(); inventory.add(input, 1);
            MEStorage storage = new MEStorage() {
                @Override public Component getDescription() { return Component.literal("Test storage"); }
                @Override public long insert(AEKey what, long amount, Actionable mode, IActionSource src) {
                    if (mode == Actionable.MODULATE) inventory.add(what, amount);
                    return amount;
                }
                @Override public long extract(AEKey what, long amount, Actionable mode, IActionSource src) {
                    long taken = Math.min(amount, inventory.get(what));
                    if (mode == Actionable.MODULATE) inventory.remove(what, taken);
                    return taken;
                }
                @Override public void getAvailableStacks(KeyCounter out) { out.addAll(inventory); }
            };
            ap.getGrid().getStorageService().addGlobalStorageProvider(mounts -> mounts.mount(storage));
            IPatternDetails pattern = PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(
                    List.of(new GenericStack(input, 1)), List.of(new GenericStack(output, 1))), h.getLevel());
            ICraftingProvider machine = new ICraftingProvider() {
                @Override public List<IPatternDetails> getAvailablePatterns() { return List.of(pattern); }
                @Override public boolean isBusy() { return false; }
                @Override public boolean pushPattern(IPatternDetails details, KeyCounter[] inputs) {
                    h.runAfterDelay(1, () -> ap.getGrid().getStorageService().getInventory()
                            .insert(output, 1, Actionable.MODULATE, IActionSource.empty()));
                    return true;
                }
            };
            service.addGlobalCraftingProvider(machine);
            KeyCounter used = new KeyCounter(); used.add(input, 1);
            var plan = new CraftingPlan(new GenericStack(output, 1), 64, false, false,
                    used, new KeyCounter(), new KeyCounter(), Map.of(pattern, 1L));
            h.runAfterDelay(5, () -> {
                var result = service.submitJob(plan, null, cpu, false, IActionSource.empty());
                h.assertTrue(result.successful(), "Real AE2 crafting submission must succeed: " + result.errorCode());
                h.assertTrue(cpu.isBusy(), "CPU must actually run a job");
                h.runAfterDelay(15, () -> {
                    h.assertFalse(cpu.isBusy(), "CPU must finish the processing job");
                    h.assertTrue(inventory.get(output) == 1 && inventory.get(input) == 0,
                            "Crafting must consume input and return output to AE storage");
                    // A CPU list rebuild must retain the virtual CPU.
                    ap.getGrid().postEvent(new appeng.api.networking.events.GridCraftingCpuChange(ap.getActionableNode()));
                    h.runAfterDelay(2, () -> {
                        h.assertTrue(service.getCpus().contains(cpu), "Virtual CPU must survive network list rebuild");
                        // Simulate reconnect while keeping persisted implant data.
                        BrainInterfaceManager.logout(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent(player));
                        h.assertTrue(((org.ae2ts.ae2ts.mixin.CraftingServiceAccessor) service).ae2ts$getCpus().isEmpty(), "Logout must remove CPU from live network");
                        // A terminal may query the CPU before the manager's next server tick after loading.
                        h.assertTrue(service.getCpus().size() == 1,
                                "CPU query must restore the persisted implant before the next server tick");
                        // Removing with a full inventory must preserve the implant and its CPU.
                        for (int i = 0; i < player.getInventory().items.size(); i++) player.getInventory().items.set(i, new ItemStack(Items.COBBLESTONE, 64));
                        BrainInterfaceManager.uninstall(player);
                        h.assertTrue(BrainInterfaceManager.hasImplant(player) && service.getCpus().size() == 1,
                                "Full inventory must not destroy implant or CPU");
                        player.getInventory().items.set(0, ItemStack.EMPTY);
                        BrainInterfaceManager.uninstall(player);
                        h.assertFalse(BrainInterfaceManager.hasImplant(player), "Removal must clear player state");
                        h.assertTrue(service.getCpus().isEmpty(), "Removal must remove real CPU from network");
                        ItemStack returned = player.getInventory().items.stream().filter(s -> s.is(Ae2ts.BRAIN_INTERFACE.get())).findFirst().orElse(ItemStack.EMPTY);
                        h.assertTrue(!returned.isEmpty() && BrainInterfaceItem.connection(returned) != null,
                                "Removal must return connected item to inventory");
                        BrainInterfaceManager.install(player, returned);
                        h.assertTrue(service.getCpus().size() == 1, "Player must be able to reinstall after removal");
                        BrainInterfaceManager.uninstall(player);
                        h.succeed();
                    });
                });
            });
        });
    }
}




