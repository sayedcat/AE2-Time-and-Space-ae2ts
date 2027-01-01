package org.ae2ts.ae2ts.wormhole;

import appeng.core.definitions.AEItems;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheCenterPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.ae2ts.ae2ts.entity.LargeDrop;
import org.ae2ts.ae2ts.wormhole.WormholeData.Mouth;
import org.ae2ts.ae2ts.wormhole.WormholeNetwork.Opening;
import org.ae2ts.ae2ts.wormhole.WormholeNetwork.Transfer;
import static org.ae2ts.ae2ts.wormhole.WormholeNetwork.send;

@EventBusSubscriber(modid="ae2ts")
public final class WormholeTravel {
    private static final TicketType<ChunkPos> VIEW = TicketType.create("ae2ts_wormhole",
            Comparator.comparingLong(ChunkPos::toLong), 50);
    private static final double R = WormholeData.RADIUS;
    private static final int RANGE = 40;
    private static final int MAX_ACTIVE_VIEWS = 6;
    private static final class Traveller {
        ResourceKey<Level> dimension;
        Vec3 last;
        Mouth waiting;
        Vec3 exit;
        List<Opening> visible = List.of();
        final WormholeStreaming stream = new WormholeStreaming();
        final Map<GlobalPos,WormholeView> sent = new HashMap<>();
    }
    private static final class Camera {
        int lastSeen, refresh, ticket;
        WormholeView view;
    }
    private final Map<ServerPlayer,Traveller> players = new IdentityHashMap<>();
    private final Map<GlobalPos,Camera> cameras = new HashMap<>();
    private final Map<ItemEntity,UUID> thrown = new IdentityHashMap<>();

    // Track intentional player tosses only. Inventory drops may lack a vanilla thrower.
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void toss(ItemTossEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)
                || !event.getEntity().getItem().is(AEItems.SINGULARITY.asItem())) return;
        var data=WormholeData.get(player.server);
        if (!data.isEmpty()) data.travel.thrown.put(event.getEntity(),player.getUUID());
    }

    private void closeByToss(MinecraftServer server,WormholeData data) {
        if (thrown.isEmpty()) return;
        thrown.entrySet().removeIf(entry -> {
            var item=entry.getKey();
            if (data.isEmpty() || !item.isAlive() || !item.isAddedToLevel()
                    || !item.getItem().is(AEItems.SINGULARITY.asItem())) return true;
            var player=server.getPlayerList().getPlayer(entry.getValue());
            if (player==null) return true;
            var box=item.getBoundingBox();
            var center=box.getCenter();
            for (var mouth:data.nearby(item.level().dimension(),center,R+box.getSize())) {
                if (box.distanceToSqr(mouth.center())>R*R) continue;
                if (SpatialDistorterItem.closeLink(data,player,mouth.link())) {
                    var drop=(LargeDrop)item;
                    drop.ae2ts$count(drop.ae2ts$count()-1);
                    if (drop.ae2ts$count()==0) item.discard();
                }
                // One throw can close at most one link, even with a stack.
                return true;
            }
            return item.onGround() && item.getDeltaMovement().horizontalDistanceSqr()<1.e-5;
        });
    }

    void changed(GlobalPos exit) {
        var camera=cameras.get(exit);
        if (camera!=null) camera.refresh=0;
    }

    void invalidate(WormholeData.Link link) {
        cameras.remove(link.first());
        if (link.second()!=null) cameras.remove(link.second());
    }

    @SubscribeEvent public static void tick(ServerTickEvent.Post event) {
        var server=event.getServer();
        var data=WormholeData.get(server);
        data.travel.update(server,data);
    }

    void update(MinecraftServer server,WormholeData data) {
        closeByToss(server,data);
        data.interaction.prune(server.getPlayerList().getPlayers());
        if (data.isEmpty() && players.isEmpty()) return;
        int now=server.getTickCount();
        var online=server.getPlayerList().getPlayers();
        players.entrySet().removeIf(entry -> {
            if (online.contains(entry.getKey())) return false;
            entry.getValue().stream.update(entry.getKey(),List.of());
            return true;
        });
        for (ServerPlayer p : List.copyOf(online)) {
            var state=players.computeIfAbsent(p,k->new Traveller());
            if (state.dimension!=p.level().dimension()) {
                state.dimension=p.level().dimension();
                state.last=null;
                state.waiting=null;
                state.sent.clear();
            }
            Vec3 eye=p.getEyePosition();
            var mouths=data.nearby(state.dimension,eye,RANGE);
            List<Opening> visible=mouths.stream().limit(64).map(m->new Opening(m.at(),m.to())).toList();
            boolean changed=!visible.equals(state.visible);
            if (changed || now%10==0) state.stream.update(p,visible);
            if (changed) {
                state.visible=visible;
                send(p,new WormholeNetwork.Visible(visible));
                state.sent.keySet().removeIf(at -> visible.stream().noneMatch(o -> at.equals(o.to())));
            }
            // nearby() returns closest first. Keep the active area bounded even in a hub
            // full of gateways, and share tickets between players looking at the same exit.
            int active=0;
            for (Opening m : visible) {
                if (m.to()==null) continue;
                var dest=server.getLevel(m.to().dimension());
                if (dest==null) continue;
                if (++active>MAX_ACTIVE_VIEWS) break;
                var cam=cameras.computeIfAbsent(m.to(),k->new Camera());
                cam.lastSeen=now;
                if (now>=cam.ticket) {
                    ChunkPos chunk=new ChunkPos(m.to().pos());
                    dest.getChunkSource().addRegionTicket(VIEW,chunk,1,chunk);
                    cam.ticket=now+20;
                }
                if (cam.view!=null && state.sent.put(m.to(),cam.view)!=cam.view) send(p,cam.view);
            }
            if (p.isAlive()&&!p.isSleeping()&&!p.isPassenger()&&!p.isVehicle()&&!p.isChangingDimension()
                    && p.getCamera()==p && state.last!=null) {
                checkCrossing(p,state,eye,mouths);
            }
            state.last=p.getEyePosition();
            state.dimension=p.level().dimension();
        }
        if (data.isEmpty()) players.clear();
        cameras.values().removeIf(c -> now-c.lastSeen>40);
        // Share each sample among all observers. Bound work even if many doors become visible together.
        cameras.entrySet().stream().filter(e -> e.getValue().lastSeen==now && e.getValue().refresh<=now)
                .sorted(Comparator.comparingInt(e->e.getValue().refresh)).limit(2).forEach(entry -> {
                    var cam=entry.getValue();
                    var level=server.getLevel(entry.getKey().dimension());
                    WormholeView fresh=level==null?null:WormholeView.capture(level,entry.getKey());
                    cam.refresh=now+(fresh==null?3:6);
                    if (fresh!=null && !fresh.sameAs(cam.view)) cam.view=fresh;
                });
    }

    /** Exit on the far side of the same chord. Cap the remainder of a fast step so
     * a long sweep cannot skip a wall or escape the checked landing area. */
    public static Vec3 crossing(Vec3 before, Vec3 after, Vec3 center) {
        Vec3 step=after.subtract(before);
        double length=step.length();
        if (length<1.e-5 || length>12) return null;
        Vec3 dir=step.scale(1/length);
        Vec3 rel=before.subtract(center);
        double offset=rel.lengthSqr()-R*R;
        double projection=-rel.dot(dir);
        double disc=projection*projection-offset;
        if (offset<0 || projection<=0 || disc<=0) return null;
        double half=Math.sqrt(disc), remaining=length-(projection-half);
        if (remaining<0) return null;
        return rel.add(dir.scale(projection+half+.055+Math.min(.25,remaining)));
    }

    private static void checkCrossing(ServerPlayer p,Traveller s,Vec3 eye,List<Mouth> mouths) {
        if (s.waiting!=null && (!mouths.contains(s.waiting) || s.waiting.center().distanceToSqr(eye)>R*R)) s.waiting=null;
        if (s.waiting==null) {
            double earliest=Double.POSITIVE_INFINITY;
            Vec3 step=eye.subtract(s.last);
            for (Mouth m:mouths) {
                if (m.to()==null) continue;
                var exit=crossing(s.last,eye,m.center());
                if (exit==null) continue;
                double order=m.center().subtract(s.last).dot(step);
                if (order<earliest) { earliest=order; s.waiting=m; s.exit=exit; }
            }
        }
        if (s.waiting==null) return;
        Mouth m=s.waiting;
        var target=p.server.getLevel(m.to().dimension());
        if (target==null) { s.waiting=null; return; }
        if (!ready(target,m.to().pos())) {
            if (p.tickCount%20==0) SpatialDistorterItem.info(p,"warming");
            return;
        }
        s.waiting=null;
        var center=m.to().pos().getCenter();
        Vec3 feet=center.add(s.exit).subtract(0,p.getEyeHeight(),0);
        // A steep downward approach cannot deposit a player beneath the supporting block.
        double floor=center.y-R;
        if (feet.y<floor || p.onGround()) feet=new Vec3(feet.x,floor,feet.z);
        if (!safeExit(target,p,feet,floor)) {
            feet=new Vec3(center.x,floor,center.z);
            if (!safeExit(target,p,feet,floor)) { SpatialDistorterItem.info(p,"blocked"); return; }
        }
        travel(p,m,feet,target,s.stream);
    }

    private static boolean ready(ServerLevel level, BlockPos center) {
        for (int x : new int[]{-2,2}) for (int z : new int[]{-2,2})
            if (level.getChunkSource().getChunkNow((center.getX()+x)>>4,(center.getZ()+z)>>4)==null) return false;
        return true;
    }

    private static boolean safeExit(ServerLevel target, ServerPlayer p, Vec3 feet, double floor) {
        var box=p.getBoundingBox().move(feet.subtract(p.position())).deflate(.0001);
        if (box.minY<target.getMinBuildHeight() || box.maxY>target.getMaxBuildHeight()
                || !target.getWorldBorder().isWithinBounds(box) || !target.noCollision(p,box) || target.containsAnyLiquid(box)) return false;
        var base=BlockPos.containing(feet.x,floor-.01,feet.z);
        if (!p.getAbilities().flying && !target.getBlockState(base).isFaceSturdy(target,base,net.minecraft.core.Direction.UP)) return false;
        for (var pos:BlockPos.betweenClosed(BlockPos.containing(box.minX,box.minY,box.minZ),
                BlockPos.containing(box.maxX,box.maxY,box.maxZ)))
            if (target.getBlockState(pos).is(net.minecraft.tags.BlockTags.FIRE)) return false;
        return true;
    }

    private static void travel(ServerPlayer player, Mouth m, Vec3 feet, ServerLevel target, WormholeStreaming stream) {
        var velocity=player.getDeltaMovement();
        var chunk=new ChunkPos(BlockPos.containing(feet));
        boolean remote=player.level()!=target || !player.getChunkTrackingView().contains(chunk)
                || player.connection.chunkSender.isPending(chunk.toLong());
        send(player,new Transfer(m.at(),m.to(),true));
        try {
            boolean streamed=stream.transfer(player,m.to(),target,feet);
            if (!streamed) player.teleportTo(target,feet.x,feet.y,feet.z,player.getYRot(),player.getXRot());
            if (player.level()!=target) return; // Dimension travel can be vetoed by another mod.
            player.setDeltaMovement(velocity);
            player.fallDistance=0;
            if (remote && !streamed) {
                player.connection.send(new ClientboundSetChunkCacheCenterPacket(chunk.x,chunk.z));
                var landing=target.getChunkSource().getChunkNow(chunk.x,chunk.z);
                if (landing!=null) player.connection.send(landing.getAuxLightManager(chunk).sendLightDataTo(
                        new ClientboundLevelChunkWithLightPacket(landing,target.getLightEngine(),null,null)));
            }
        } finally {
            send(player,new Transfer(m.at(),m.to(),false));
        }
    }
}
