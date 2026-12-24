package org.ae2ts.ae2ts.client;

import appeng.items.tools.powered.WirelessTerminalItem;
import appeng.util.SearchInventoryEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.PacketDistributor;

public final class EaepWirelessPick {
    private static Boolean needsEntryPoint;
    private EaepWirelessPick() {}

    public static boolean pick(Minecraft mc) {
        if (mc.player == null || mc.level == null || mc.gameMode == null || mc.player.isSpectator()
                || mc.gameMode.getPlayerMode().isCreative() || !(mc.hitResult instanceof BlockHitResult hit)
                || hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK
                || !ModList.get().isLoaded("extendedae_plus")) return false;
        if (needsEntryPoint == null) {
            // A future EAEP version may enable its original hook. Never send two requests.
            needsEntryPoint = java.util.Arrays.stream(Minecraft.class.getDeclaredMethods())
                    .noneMatch(method -> method.getName().contains("eap$pickFromAeWireless"));
        }
        if (!needsEntryPoint || !(mc.player.getOffhandItem().getItem() instanceof WirelessTerminalItem)
                && SearchInventoryEvent.getItems(mc.player).stream()
                .noneMatch(stack -> stack.getItem() instanceof WirelessTerminalItem)) return false;
        var state = mc.level.getBlockState(hit.getBlockPos());
        if (state.isAir()) return false;
        var picked = state.getBlock().getCloneItemStack(state, hit, mc.level, hit.getBlockPos(), mc.player);
        if (picked.isEmpty()) picked = state.getBlock().asItem().getDefaultInstance();
        if (picked.isEmpty() || mc.player.getInventory().findSlotMatchingItem(picked) >= 0) return false;
        if (wirelessTerminalsOwnsPick(mc)) return false;
        try {
            var type = Class.forName("com.extendedae_plus.network.PickFromWirelessC2SPacket");
            var packet = (CustomPacketPayload) type.getConstructor(net.minecraft.core.BlockPos.class,
                    net.minecraft.core.Direction.class, net.minecraft.world.phys.Vec3.class)
                    .newInstance(hit.getBlockPos(), hit.getDirection(), hit.getLocation());
            PacketDistributor.sendToServer(packet);
            return true;
        } catch (ReflectiveOperationException e) {
            needsEntryPoint = false;
            org.slf4j.LoggerFactory.getLogger(EaepWirelessPick.class).warn("EAEP wireless pick packet is incompatible", e);
            return false;
        }
    }

    private static boolean wirelessTerminalsOwnsPick(Minecraft mc) {
        if (!ModList.get().isLoaded("ae2wtlib")) return false;
        try {
            var handlerType = Class.forName("de.mari_023.ae2wtlib.wct.CraftingTerminalHandler");
            var handler = handlerType.getMethod("getCraftingTerminalHandler", net.minecraft.world.entity.player.Player.class)
                    .invoke(null, mc.player);
            var terminal = (net.minecraft.world.item.ItemStack) handlerType.getMethod("getCraftingTerminal").invoke(handler);
            if (terminal.isEmpty()) return false;
            @SuppressWarnings("unchecked")
            var setting = (net.minecraft.core.component.DataComponentType<Boolean>) Class
                    .forName("de.mari_023.ae2wtlib.api.AE2wtlibComponents").getField("PICK_BLOCK").get(null);
            // Let WTLib's original later hook send its one packet, including CRAFT_IF_MISSING.
            return terminal.getOrDefault(setting, false);
        } catch (ReflectiveOperationException | LinkageError incompatible) {
            return false;
        }
    }
}
