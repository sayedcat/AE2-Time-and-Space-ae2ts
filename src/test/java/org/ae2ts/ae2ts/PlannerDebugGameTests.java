package org.ae2ts.ae2ts;

import appeng.api.networking.GridHelper;
import appeng.api.networking.crafting.ICraftingCPU;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import java.util.List;
import appeng.blockentity.misc.InterfaceBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.menu.locator.MenuLocators;
import appeng.menu.me.crafting.CraftAmountMenu;
import appeng.menu.me.crafting.CraftConfirmMenu;
import appeng.menu.me.crafting.CraftingCPUMenu;
import org.ae2ts.ae2ts.crafting.MachineReflection;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.crafting.amount.*;
import org.ae2ts.ae2ts.crafting.spacetime.SpacetimeCraftingRegistration;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PlannerDebugGameTests {
    private record Order(ServerPlayer player, InterfaceBlockEntity host, EquivalentMatterGameTests.Fixture fixture) {
        CraftConfirmMenu next(String amount) {
            return next(AEItemKey.of(Items.GOLD_INGOT), amount);
        }
        CraftConfirmMenu next(AEItemKey key, String amount) {
            CraftAmountMenu.open(player, MenuLocators.forBlockEntity(host), key, 1);
            OrderAmountNetwork.handle(player, new OrderAmountNetwork.Request(player.containerMenu.containerId, amount, false, false));
            return (CraftConfirmMenu) player.containerMenu;
        }
        String text() { return PlannerDebug.report(player); }
    }

    private static void setup(GameTestHelper h, int assemblers, Consumer<Order> ready) {
        EquivalentMatterGameTests.setup(h, 0, assemblers, true, f -> {
            f.publish(EquivalentMatterGameTests.gold(h));
            f.stock().add(AEItemKey.of(Items.GOLD_BLOCK), 20);
            var port = f.port().getBlockPos();
            var terminal = port.offset(5, 0, 0);
            h.getLevel().setBlock(terminal, AEBlocks.INTERFACE.block().defaultBlockState(), 3);
            h.getLevel().setBlock(port.offset(3, 0, -1), SpacetimeCraftingRegistration.BLOCK.get().defaultBlockState(), 3);
            h.runAfterDelay(5, () -> {
                var host = (InterfaceBlockEntity) h.getLevel().getBlockEntity(terminal);
                GridHelper.createConnection(f.port().getActionableNode(), host.getActionableNode());
                h.runAfterDelay(55, () -> {
                    h.assertTrue(TimePlanning.available(f.grid()), "Time planner enabled");
                    var player = GameTestPlayers.create(h);
                    player.setPos(terminal.getCenter());
                    h.assertTrue(PlannerDebug.report(player).isEmpty(), "No history for a fresh player");
                    ready.accept(new Order(player, host, f));
                });
            });
        });
    }

    private static void preview(GameTestHelper h, CraftConfirmMenu menu, Runnable ready) {
        menu.broadcastChanges();
        h.assertTrue(menu.isValidMenu(), "Valid confirmation");
        if (menu.getPlan() != null) ready.run();
        else h.runAfterDelay(1, () -> preview(h, menu, ready));
    }

    @GameTest(template = "empty", timeoutTicks = 480, batch = "planner_debug")
    public static void cancelledAndCompletedOrders(GameTestHelper h) {
        setup(h, 7, order -> {
            var first = order.next("9");
            preview(h, first, () -> {
                h.assertTrue(order.text().contains("状态=PREVIEW") && order.text().contains("expression=9")
                        && order.text().contains("catalogKeys=") && order.text().contains("solver=")
                        && order.text().contains("minecraft:gold_block"), "Full preview data " + order.text());
                first.startJob();
                h.assertTrue(order.text().contains("状态=RUNNING"), "Tracked standalone job " + order.text());
                var active = order.fixture.grid().getCraftingService().getCpus().stream().filter(ICraftingCPU::isBusy)
                        .findFirst().orElseThrow();
                var status = new CraftingCPUMenu(CraftingCPUMenu.TYPE, 47, order.player.getInventory(), order.host);
                MachineReflection.call(status, "setCPU", active);
                order.player.containerMenu = status;
                status.toggleScheduling();
                status.toggleScheduling();
                status.cancelCrafting();
                h.assertTrue(order.text().contains("CPU 暂停") && order.text().contains("CPU 继续")
                        && order.text().contains("玩家在合成状态界面点击取消"), "Manual CPU actions " + order.text());
                h.assertTrue(order.text().contains("状态=CANCELLED") && order.text().contains("CPU 任务已取消"),
                        "CPU cancellation " + order.text());
                h.runAfterDelay(10, () -> {
                    var second = order.next("18");
                    preview(h, second, () -> {
                        second.startJob();
                        h.runAfterDelay(70, () -> {
                            String text = order.text();
                            org.slf4j.LoggerFactory.getLogger("PlannerDebugTest").info("{}", text);
                            h.assertTrue(text.contains("状态=COMPLETED") && text.contains("expression=18")
                                    && text.contains("CPU 接单") && text.contains("CPU 回料") && !text.contains("状态=CANCELLED")
                                    && text.contains("空间阵列@") && text.contains("请求=2 接收=2")
                                    && text.contains("最近发配刻=") && text.contains("操作额度=256 剩余并行=255")
                                    && text.contains("目标=阵列内部") && text.contains("允许替代=")
                                    && text.contains("流体替代=") && text.contains("记录异常=0")
                                    && !text.contains("expression=9 "), "Latest order completed " + text);
                            h.assertTrue(order.fixture.stock().get(AEItemKey.of(Items.GOLD_INGOT)) == 18, "Actual output");
                            var other = GameTestPlayers.create(h);
                            h.assertTrue(PlannerDebug.report(other).isEmpty(), "No other player's history");
                            other.discard();
                            order.player.discard();
                            h.succeed();
                        });
                    });
                });
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 540, batch = "planner_delivery")
    public static void actualInventoryAndBuffer(GameTestHelper h) {
        setup(h, 7, order -> {
            var level = h.getLevel();
            var source = order.host.getBlockPos().east(3);
            var destination = source.above();
            level.setBlock(source, AEBlocks.PATTERN_PROVIDER.block().defaultBlockState(), 3);
            level.setBlock(destination, Blocks.CHEST.defaultBlockState(), 3);
            var iron = AEItemKey.of(Items.IRON_INGOT);
            var emerald = AEItemKey.of(Items.EMERALD);
            order.fixture.stock().add(iron, 100);
            var chest = (ChestBlockEntity) level.getBlockEntity(destination);
            for (int i = 1; i < chest.getContainerSize(); i++) chest.setItem(i, new ItemStack(Items.STONE, 64));
            chest.setItem(0, iron.toStack(61));
            h.runAfterDelay(5, () -> {
                var be = (PatternProviderBlockEntity) level.getBlockEntity(source);
                GridHelper.createConnection(order.host.getActionableNode(), be.getActionableNode());
                var provider = be.getLogic();
                provider.setPriority(37);
                provider.getPatternInv().setItemDirect(2, PatternDetailsHelper.encodeProcessingPattern(
                        List.of(new GenericStack(iron, 5)), List.of(new GenericStack(emerald, 1))));
                provider.updatePatterns();
                h.runAfterDelay(50, () -> {
                    var menu = order.next(emerald, "4");
                    preview(h, menu, () -> {
                        menu.startJob();
                        h.runAfterDelay(25, () -> {
                            String text = order.text();
                            String item = "ae2:i/minecraft:iron_ingot#" + Integer.toHexString(iron.hashCode());
                            h.assertTrue(chest.getItem(0).getCount() == 64 && provider.isBusy()
                                    && text.contains("优先级=37") && text.contains("阻挡=false") && text.contains("合成锁=NONE")
                                    && text.contains("ae2:pattern_provider@minecraft:overworld(" + source.toShortString() + ")")
                                    && text.contains("minecraft:chest@minecraft:overworld(" + destination.toShortString() + ") 接收面=down")
                                    && text.contains("送达=[" + item + "×3] 暂存=[" + item + "×2]")
                                    && text.contains("匹配样板槽=[3]") && text.contains("输入=[1=" + item + "×5")
                                    && text.contains("记录异常=0"), "Actual partial delivery " + text);
                            provider.setPriority(53);
                            chest.setItem(0, ItemStack.EMPTY);
                            h.runAfterDelay(80, () -> {
                                var active = order.fixture.grid().getCraftingService().getCpus().stream().filter(ICraftingCPU::isBusy)
                                        .findFirst().orElseThrow();
                                active.cancelJob();
                                String result = order.text();
                                org.slf4j.LoggerFactory.getLogger("PlannerDeliveryTest").info("{}", result);
                                h.assertTrue(chest.getItem(0).getCount() == 17 && !provider.isBusy()
                                        && result.contains("D1 供应器1 样板2 缓冲补投")
                                        && result.contains("送达=[" + item + "×2]") && result.contains("优先级=53")
                                        && result.contains("接收份数=3") && result.contains("送达=[" + item + "×15]")
                                        && result.contains("状态=CANCELLED") && result.contains("交接编号数=2 记录异常=0"),
                                        "Buffered retry and batch totals " + result);
                                order.player.discard();
                                h.succeed();
                            });
                        });
                    });
                });
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 540, batch = "planner_delivery_wireless")
    public static void wirelessTarget(GameTestHelper h) {
        if (!net.neoforged.fml.ModList.get().isLoaded("ae2lt")) { h.succeed(); return; }
        addonTarget(h, false);
    }

    @GameTest(template = "empty", timeoutTicks = 540, batch = "planner_delivery_directional")
    public static void directionalTarget(GameTestHelper h) {
        if (!net.neoforged.fml.ModList.get().isLoaded("advanced_ae")) { h.succeed(); return; }
        addonTarget(h, true);
    }

    private static void addonTarget(GameTestHelper h, boolean advanced) {
        setup(h, 7, order -> {
            var level = h.getLevel();
            var source = order.host.getBlockPos().east(3);
            var destination = source.above(advanced ? 1 : 4);
            var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(
                    net.minecraft.resources.ResourceLocation.parse(advanced ? "advanced_ae:adv_pattern_provider" : "ae2lt:overloaded_pattern_provider"));
            level.setBlock(source, block.defaultBlockState(), 3);
            level.setBlock(destination, Blocks.CHEST.defaultBlockState(), 3);
            var iron = AEItemKey.of(Items.IRON_INGOT);
            var diamond = AEItemKey.of(Items.DIAMOND);
            order.fixture.stock().add(iron, 20);
            h.runAfterDelay(5, () -> {
                var be = level.getBlockEntity(source);
                GridHelper.createConnection(order.host.getActionableNode(), ((appeng.api.networking.security.IActionHost)be).getActionableNode());
                var inputs = List.of(new GenericStack(iron, 3));
                var outputs = List.of(new GenericStack(diamond, 1));
                var card = PatternDetailsHelper.encodeProcessingPattern(inputs, outputs);
                if (advanced) {
                    card = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                            net.minecraft.resources.ResourceLocation.parse("advanced_ae:adv_processing_pattern")));
                    try {
                        Class.forName("net.pedroksl.advanced_ae.common.patterns.AdvProcessingPattern")
                                .getMethod("encode", ItemStack.class, List.class, List.class, java.util.HashMap.class)
                                .invoke(null, card, inputs, outputs, new java.util.HashMap<>(java.util.Map.of(iron, net.minecraft.core.Direction.EAST)));
                    } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
                } else org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.wireless(be, List.of(level.getBlockEntity(destination)));
                var logic = MachineReflection.call(be,"getLogic");
                ((appeng.api.inventories.InternalInventory) MachineReflection.call(logic,"getPatternInv")).setItemDirect(0,card);
                MachineReflection.call(logic,"updatePatterns");
                h.runAfterDelay(50, () -> {
                    var menu = order.next(diamond, "1");
                    preview(h, menu, () -> {
                        menu.startJob();
                        h.runAfterDelay(35, () -> {
                            String text = order.text();
                            org.slf4j.LoggerFactory.getLogger(advanced ? "PlannerAdvancedTest" : "PlannerWirelessTest").info("{}", text);
                            h.assertTrue(((ChestBlockEntity)level.getBlockEntity(destination)).getItem(0).getCount() == 3
                                    && (advanced ? text.contains("定向输入=") && text.contains("→east") : text.contains("getProviderMode=WIRELESS"))
                                    && text.contains("记录异常=0")
                                    && text.contains("目标=minecraft:chest@minecraft:overworld(" + destination.toShortString() + ")")
                                    && text.contains("送达=[ae2:i/minecraft:iron_ingot#") && text.contains("×3]"),
                                    "Addon target and receipt " + text);
                            order.fixture.grid().getCraftingService().getCpus().stream().filter(ICraftingCPU::isBusy)
                                    .forEach(ICraftingCPU::cancelJob);
                            order.player.discard();
                            h.succeed();
                        });
                    });
                });
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 480, batch = "planner_debug_replan")
    public static void replanAndEarlyClose(GameTestHelper h) {
        setup(h, 7, order -> {
            var first = order.next("27");
            order.player.closeContainer();
            h.assertTrue(order.text().contains("状态=CANCELLED") && order.text().contains("SNAPSHOT"),
                    "Close before solver starts " + order.text());
            h.runAfterDelay(10, () -> {
                var next = order.next("36");
                preview(h, next, () -> {
                    String id = order.text().split("trace=")[1].split(" ")[0];
                    next.setPlan(null);
                    next.replan();
                    preview(h, next, () -> {
                        h.assertTrue(order.text().contains(id) && order.text().contains("revision=2")
                                && order.text().contains("请求重新规划") && !order.text().contains("expression=27"),
                                "One order across recalculation " + order.text());
                        next.goBack();
                        order.player.discard();
                        h.succeed();
                    });
                });
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 600, batch = "planner_debug_stall")
    public static void stalledCpuReportsWait(GameTestHelper h) {
        setup(h, 7, order -> {
            var menu = order.next("9");
            preview(h, menu, () -> {
                menu.startJob();
                var active = order.fixture.grid().getCraftingService().getCpus().stream().filter(ICraftingCPU::isBusy)
                        .findFirst().orElseThrow();
                var status = new CraftingCPUMenu(CraftingCPUMenu.TYPE, 52, order.player.getInventory(), order.host);
                MachineReflection.call(status, "setCPU", active);
                order.player.containerMenu = status;
                status.toggleScheduling();
                h.runAfterDelay(265, () -> {
                    status.cancelCrafting();
                    var text = order.text();
                    h.assertTrue(text.contains("suspended=true") && text.contains("无变化刻数=200")
                            && text.contains("状态=CANCELLED"), "Stalled CPU history " + text);
                    order.player.discard();
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 480, batch = "planner_debug_back")
    public static void missingBackAndInstant(GameTestHelper h) {
        setup(h, 8, order -> {
            var menu = order.next("3000000000");
            preview(h, menu, () -> {
                h.assertTrue(order.text().contains("amount=3000000000") && order.text().contains("simulation=true")
                        && order.text().contains("缺失"), "Large missing-material preview " + order.text());
                menu.goBack();
                h.assertTrue(order.text().contains("状态=CANCELLED") && order.text().contains("玩家返回"), "Back before submit");
                h.runAfterDelay(10, () -> {
                    var newMenu = order.next("9");
                    preview(h, newMenu, () -> {
                        newMenu.startJob();
                        h.assertTrue(order.text().contains("状态=COMPLETED") && order.text().contains("空间阵列直接结算")
                                        && order.text().contains("请求=1 接收=1") && order.text().contains("空间阵列内部直接结算")
                                        && order.text().contains("折算输入=[ae2:i/minecraft:gold_block"),
                                "Instant settlement " + order.text());
                        order.player.discard();
                        h.succeed();
                    });
                });
            });
        });
    }
}
