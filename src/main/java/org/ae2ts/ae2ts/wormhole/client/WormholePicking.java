package org.ae2ts.ae2ts.wormhole.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.ae2ts.ae2ts.wormhole.SpatialDistorterItem;
import org.ae2ts.ae2ts.wormhole.WormholeLens;
import org.ae2ts.ae2ts.wormhole.WormholeNetwork.Act;
import org.ae2ts.ae2ts.wormhole.WormholeNetwork.Opening;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class WormholePicking {
    record Pick(Opening gate, BlockPos block, int id, AABB bounds) {}
    private static boolean held;
    private static int lastAttack=-1;

    static Pick pick(Minecraft mc) {
        var player=mc.player;
        if (player==null || mc.level==null || mc.screen!=null || mc.getCameraEntity()!=player ||
                player.isSpectator() || player.getMainHandItem().getItem() instanceof SpatialDistorterItem ||
                WormholeClient.openings.isEmpty()) return null;
        var eye=player.getEyePosition();
        var look=player.getLookAngle();
        double reach=WormholeLens.reach(player);
        double first=reach;
        Opening front=null;
        for (var gate:WormholeClient.openings) {
            if (gate.at().dimension()!=mc.level.dimension()) continue;
            double entry=WormholeLens.entry(eye,look,gate.at());
            if (entry<first) { first=entry; front=gate; }
        }
        if (front==null || front.to()==null) return null;
        if (mc.hitResult!=null && mc.hitResult.getType()!=HitResult.Type.MISS &&
                mc.hitResult.getLocation().distanceToSqr(eye)<first*first) return null;
        if (!WormholeLens.unobstructed(player,eye,look,first)) return null;
        var live=WormholeLiveView.level(front.to());
        net.minecraft.world.level.BlockGetter view=live!=null?live:WormholeClient.views.get(front.to());
        var ray=WormholeLens.project(front,eye,look,reach);
        if (ray!=null && view!=null) {
            var hit=ray.pick(view,player);
            if (hit!=null) {
                var pos=hit.getBlockPos().immutable();
                var state=view.getBlockState(pos);
                var shape=state.getShape(view,pos,CollisionContext.of(player));
                if (view instanceof org.ae2ts.ae2ts.wormhole.WormholeView snapshot) shape=snapshot.outline(pos,shape);
                var bounds=shape.isEmpty()?new AABB(pos):shape.bounds().move(pos);
                return new Pick(front,pos,Block.getId(state),bounds);
            }
        }
        // The portal also masks blocks behind it on a miss.
        return new Pick(front,null,0,null);
    }

    @SubscribeEvent public static void highlight(RenderHighlightEvent.Block e) {
        if (!WormholeClient.openings.isEmpty() && pick(Minecraft.getInstance())!=null) e.setCanceled(true);
    }

    private static void act(Minecraft mc, Pick pick, boolean attack) {
        if (pick.block()==null || (attack && lastAttack==mc.player.tickCount)) return;
        if (attack) lastAttack=mc.player.tickCount;
        PacketDistributor.sendToServer(new Act(pick.gate.at().pos(),pick.block,pick.id,attack));
        mc.player.swing(InteractionHand.MAIN_HAND);
    }

    @SubscribeEvent public static void key(InputEvent.InteractionKeyMappingTriggered e) {
        if ((!e.isAttack() && !e.isUseItem()) || e.getHand()!=InteractionHand.MAIN_HAND) return;
        var mc=Minecraft.getInstance();
        var pick=pick(mc);
        if (pick==null) return;
        e.setCanceled(true);
        e.setSwingHand(false);
        if (mc.gameMode!=null && mc.gameMode.isDestroying()) mc.gameMode.stopDestroyBlock();
        if (e.isAttack()) held=true;
        act(mc,pick,e.isAttack());
    }

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        if (!held) return;
        var mc=Minecraft.getInstance();
        var pick=mc.options.keyAttack.isDown()?pick(mc):null;
        if (pick==null || mc.player.isUsingItem()) { held=false; return; }
        act(mc,pick,true);
    }
    private WormholePicking() {}
}
