package org.ae2ts.ae2ts.wormhole;

import java.util.*;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.util.TriState;
import org.ae2ts.ae2ts.wormhole.WormholeData.Mouth;
import org.ae2ts.ae2ts.wormhole.WormholeNetwork.Act;
import org.ae2ts.ae2ts.wormhole.WormholeNetwork.Opening;
import org.ae2ts.ae2ts.wormhole.WormholeLens.Ray;

/** Server authoritative, single-hop interaction. No destination or hit face is accepted from the client. */
public final class WormholeInteraction {
    private record RemoteMenu(AbstractContainerMenu menu, Mouth mouth, Ray ray, BlockPos pos, Vec3 entry, double depth) {}
    private static final class Control {
        int lastPacket=Integer.MIN_VALUE, nextUse, nextBreak, lastDig=-100;
        GlobalPos mining;
        BlockState material;
        ItemStack tool=ItemStack.EMPTY;
        float progress;
        RemoteMenu remote;
    }
    private final Map<ServerPlayer,Control> controls=new IdentityHashMap<>();

    void prune(List<ServerPlayer> online) {
        controls.entrySet().removeIf(e -> {
            if (!online.contains(e.getKey())) return true;
            var s=e.getValue();
            if (s.remote!=null && e.getKey().containerMenu!=s.remote.menu()) s.remote=null;
            return s.remote==null && e.getKey().tickCount-s.lastPacket>30;
        });
    }

    private static boolean eligible(ServerPlayer p) {
        return p.isAlive() && !p.isSleeping() && !p.isPassenger() && !p.isSpectator()
                && p.getCamera()==p && !p.isChangingDimension();
    }

    public static void handle(ServerPlayer p,Act packet) {
        if (!eligible(p) || p.containerMenu!=p.inventoryMenu || p.isUsingItem() ||
                p.getMainHandItem().getItem() instanceof SpatialDistorterItem) return;
        var data=WormholeData.get(p.server);
        if (data.isEmpty()) return;
        var state=data.interaction.controls.computeIfAbsent(p,k->new Control());
        int now=p.tickCount;
        if (state.lastPacket==now || (packet.attack()?now<state.nextBreak:now<state.nextUse)) return;
        state.lastPacket=now;
        var eye=p.getEyePosition();
        var dir=p.getLookAngle();
        double reach=WormholeLens.reach(p);
        Mouth source=null;
        double first=reach;
        for (var m:data.nearby(p.level().dimension(),eye,reach+WormholeData.RADIUS)) {
            double entry=WormholeLens.entry(eye,dir,m.at());
            if (entry<first) { first=entry; source=m; }
        }
        if (source==null || source.to()==null || !source.at().pos().equals(packet.mouth())
                || !WormholeLens.unobstructed(p,eye,dir,first)) return;
        var ray=WormholeLens.project(new Opening(source.at(),source.to()),eye,dir,reach);
        var target=p.server.getLevel(source.to().dimension());
        if (ray==null || target==null || !ready(target,source.to().pos())) return;
        final Mouth gate=source;
        boolean changed=((WormholePose)p).ae2ts$atExit(target,ray.origin(),ray.direction(),()->{
            var hit=ray.pick(target,p);
            if (hit==null || !hit.getBlockPos().equals(packet.expected())) return false;
            var pos=hit.getBlockPos();
            var block=target.getBlockState(pos);
            if (Block.getId(block)!=packet.stateId() || !allowed(p,target,pos)
                    || !p.canInteractWithBlock(pos,0) || !block.getBlock().isEnabled(target.enabledFeatures())) return false;
            if (packet.attack()) return mine(p,state,target,hit,block,now);
            state.nextUse=now+4;
            state.mining=null;
            // Sleeping attaches the actual player to a bed in a different world.
            if (block.getBlock() instanceof BedBlock) return false;
            for (var hand:InteractionHand.values()) {
                var held=p.getItemInHand(hand);
                if (held.getItem() instanceof SpatialDistorterItem || !held.isItemEnabled(target.enabledFeatures())) continue;
                if (held.getItem() instanceof BlockItem && !allowed(p,target,pos.relative(hit.getDirection()))) continue;
                var result=p.gameMode.useItemOn(p,target,held,hand,hit);
                if (p.containerMenu!=p.inventoryMenu) {
                    state.remote=new RemoteMenu(p.containerMenu,gate,ray,pos.immutable(),eye.add(dir.scale(ray.entry())),
                            hit.getLocation().distanceTo(ray.origin()));
                    return true;
                }
                if (result.consumesAction()) return true;
                if (result==InteractionResult.FAIL) break;
            }
            return false;
        });
        if (changed) {
            p.resetLastActionTime();
            p.inventoryMenu.broadcastChanges();
            data.travel.changed(source.to());
        }
    }

    private static boolean allowed(ServerPlayer p,ServerLevel level,BlockPos pos) {
        return level.isInWorldBounds(pos) && level.getWorldBorder().isWithinBounds(pos)
                && level.hasChunkAt(pos) && level.mayInteract(p,pos);
    }

    private static boolean ready(ServerLevel level,BlockPos center) {
        for (int x=-1;x<=1;x++) for (int z=-1;z<=1;z++)
            if (level.getChunkSource().getChunkNow((center.getX()>>4)+x,(center.getZ()>>4)+z)==null) return false;
        return true;
    }

    private static boolean mine(ServerPlayer p,Control s,ServerLevel target,BlockHitResult hit,BlockState block,int now) {
        var pos=hit.getBlockPos();
        var key=GlobalPos.of(target.dimension(),pos);
        var tool=p.getMainHandItem();
        if (p.blockActionRestricted(target,pos,p.gameMode.getGameModeForPlayer())
                || !tool.getItem().canAttackBlock(block,target,pos,p)) return false;
        if (!key.equals(s.mining) || block!=s.material || now-s.lastDig>2 || !ItemStack.isSameItemSameComponents(tool,s.tool)) {
            s.mining=null;
            var event=CommonHooks.onLeftClickBlock(p,pos,hit.getDirection(),Action.START_DESTROY_BLOCK);
            if (event.isCanceled() || event.getUseItem()==TriState.FALSE) return false;
            if (!p.isCreative() && event.getUseBlock()!=TriState.FALSE) block.attack(target,pos,p);
            if (target.getBlockState(pos)!=block) return true;
            s.progress=0;
            s.mining=key;
            s.material=block;
            s.tool=tool.copy();
        }
        s.lastDig=now;
        s.progress+=block.getDestroyProgress(p,target,pos);
        if (!p.isCreative() && s.progress<1) return false;
        s.mining=null;
        s.nextBreak=now+5;
        // Vanilla destruction fires NeoForge break protection and accounts for drops/tool wear.
        return p.gameMode.destroyBlock(pos);
    }

    /** Only the exact menu opened through the link can borrow the projected pose.
     * The container still runs its own validity/permission checks on every invocation. */
    public static boolean inMenu(AbstractContainerMenu menu, Player player, BooleanSupplier original) {
        if (!(player instanceof ServerPlayer p) || menu==p.inventoryMenu) return original.getAsBoolean();
        var data=WormholeData.get(p.server);
        var control=data.interaction.controls.get(p);
        var remote=control==null?null:control.remote;
        if (remote==null || remote.menu()!=menu) return original.getAsBoolean();
        var m=remote.mouth();
        if (!eligible(p) || p.containerMenu!=menu || p.level().dimension()!=m.at().dimension()
                || !m.link().equals(data.find(m.link().id()))) return false;
        var dest=p.server.getLevel(m.to().dimension());
        var ray=remote.ray();
        var eye=p.getEyePosition();
        Vec3 path=remote.entry().subtract(eye);
        double length=path.length();
        if (dest==null || length+remote.depth()>WormholeLens.reach(p)+.5
                || eye.distanceToSqr(m.center())<WormholeData.RADIUS*WormholeData.RADIUS
                || !WormholeLens.unobstructed(p,eye,path.normalize(),length) || !ready(dest,m.to().pos())) return false;
        return ((WormholePose)p).ae2ts$atExit(dest,ray.origin(),ray.direction(),
                ()->allowed(p,dest,remote.pos()) && original.getAsBoolean());
    }
}
