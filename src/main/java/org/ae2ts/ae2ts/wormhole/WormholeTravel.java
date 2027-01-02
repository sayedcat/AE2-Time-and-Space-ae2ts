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
    private static final int SCAN_MARGIN = 8;
    private static final int MAX_ACTIVE_VIEWS = 6;
    private static final int INSIDE_WAIT_TICKS = 100;
    private static final int SWEEP_WAIT_TICKS = 40;
    private static final double EXIT_CLEARANCE = .055;
    private static final double MAX_OVERSHOOT = .25;
    private record Hit(double distance, Vec3 exit) {}
    private record Pending(Mouth mouth, Vec3 exit, Vec3 direction, int started) {}
    private static final class Traveller {
        ResourceKey<Level> dimension;
        Vec3 last;
        Pending waiting;
        Vec3 queried, scanCenter;
        long revision;
        List<Mouth> candidates = List.of();
        List<Mouth> mouths = List.of();
        List<Opening> visible = List.of();
        final WormholeStreaming stream = new WormholeStreaming();
        final Map<GlobalPos,WormholeView> sent = new HashMap<>();

        void changeDimension(ResourceKey<Level> next) {
            dimension=next;
            queried=null;
            scanCenter=null;
            last=null;
            waiting=null;
            sent.clear();
        }

        void observe(ServerPlayer p, WormholeData data, Vec3 eye, int now) {
            boolean changed=false;
            if (revision!=data.revision() || !eye.equals(queried)) {
                queried=eye;
                // Scan a wider area occasionally. The exact range and order still follow each step.
                if (revision!=data.revision() || scanCenter==null
                        || eye.distanceToSqr(scanCenter)>SCAN_MARGIN*SCAN_MARGIN) {
                    scanCenter=eye;
                    revision=data.revision();
                    candidates=data.nearby(dimension,eye,RANGE+SCAN_MARGIN);
                }
                List<Mouth> nearby=List.of();
                if (!candidates.isEmpty()) {
                    nearby=new ArrayList<>();
                    for (var m:candidates)
                        if (m.center().distanceToSqr(eye)<=RANGE*RANGE) nearby.add(m);
                    if (nearby.size()>1) nearby.sort(Comparator.comparingDouble(m->m.center().distanceToSqr(eye)));
                }
                if (!nearby.equals(mouths)) {
                    mouths=nearby;
                    var next=mouths.stream().limit(64).map(m->new Opening(m.at(),m.to())).toList();
                    if (!next.equals(visible)) {
                        visible=next;
                        changed=true;
                        send(p,new WormholeNetwork.Visible(visible));
                        sent.keySet().removeIf(at -> visible.stream().noneMatch(o -> at.equals(o.to())));
                    }
                }
            }
            if (changed || now%10==0) stream.update(p,visible);
        }
    }
    private static final class Camera {
        int lastSeen, refresh, ticket, landscapeRefresh, interval;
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
            if (server.getPlayerList().getPlayer(entry.getKey().getUUID())==entry.getKey()) return false;
            entry.getValue().stream.update(entry.getKey(),List.of());
            return true;
        });
        for (ServerPlayer p : List.copyOf(online)) {
            var state=players.computeIfAbsent(p,k->new Traveller());
            if (state.dimension!=p.level().dimension()) state.changeDimension(p.level().dimension());
            Vec3 eye=p.getEyePosition();
            state.observe(p,data,eye,now);
            // nearby() returns closest first. Keep the active area bounded even in a hub
            // full of gateways, and share tickets between players looking at the same exit.
            int active=0;
            for (Opening m : state.visible) {
                if (m.to()==null) continue;
                var dest=server.getLevel(m.to().dimension());
                if (dest==null) continue;
                if (++active>MAX_ACTIVE_VIEWS) break;
                var cam=cameras.computeIfAbsent(m.to(),k->new Camera());
                double distanceSqr=m.at().pos().getCenter().distanceToSqr(eye);
                int interval=distanceSqr<=10*10?6:distanceSqr<=24*24?12:24;
                if (cam.lastSeen!=now) cam.interval=interval;
                else cam.interval=Math.min(cam.interval,interval);
                cam.refresh=Math.min(cam.refresh,now+interval);
                cam.lastSeen=now;
                if (now>=cam.ticket) {
                    ChunkPos chunk=new ChunkPos(m.to().pos());
                    dest.getChunkSource().addRegionTicket(VIEW,chunk,1,chunk);
                    cam.ticket=now+20;
                }
                if (cam.view!=null && state.sent.put(m.to(),cam.view)!=cam.view) send(p,cam.view);
            }
            if (!p.isAlive() || p.isSleeping() || p.isPassenger() || p.isVehicle() || p.isChangingDimension()
                    || p.getCamera()!=p) {
                state.waiting=null;
                state.last=null;
                continue;
            }
            if (state.last!=null && (state.waiting!=null || !state.last.equals(eye))) {
                checkCrossing(p,state,eye,now);
            }
            if (state.dimension!=p.level().dimension()) state.changeDimension(p.level().dimension());
            state.last=p.getEyePosition();
        }
        if (data.isEmpty()) {
            players.clear();
            cameras.clear();
            return;
        }
        // Pick the two oldest due cameras in a single pass, shared by all observers.
        Map.Entry<GlobalPos,Camera> first=null, second=null;
        for (var it=cameras.entrySet().iterator();it.hasNext();) {
            var entry=it.next();
            var cam=entry.getValue();
            if (now-cam.lastSeen>40) { it.remove(); continue; }
            if (cam.lastSeen!=now || cam.refresh>now) continue;
            if (first==null || cam.refresh<first.getValue().refresh) {
                second=first;
                first=entry;
            } else if (second==null || cam.refresh<second.getValue().refresh) second=entry;
        }
        if (first!=null) refresh(server,first,now);
        if (second!=null) refresh(server,second,now);
    }

    private static void refresh(MinecraftServer server, Map.Entry<GlobalPos,Camera> entry, int now) {
        var cam=entry.getValue();
        var level=server.getLevel(entry.getKey().dimension());
        boolean landscape=cam.view==null || now>=cam.landscapeRefresh;
        var fresh=level==null?null:WormholeView.capture(level,entry.getKey(),cam.view,landscape);
        if (fresh!=null && landscape) cam.landscapeRefresh=now+40;
        cam.refresh=now+(fresh==null?3:cam.interval);
        if (fresh!=null) cam.view=fresh;
    }

    /** Exit on the far side of the same chord. Cap the remainder of a fast step so
     * a long sweep cannot skip a wall or escape the checked landing area. */
    public static Vec3 crossing(Vec3 before, Vec3 after, Vec3 center) {
        var hit=intersect(before,after,center);
        return hit==null ? null : hit.exit();
    }

    private static Hit intersect(Vec3 before, Vec3 after, Vec3 center) {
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
        return new Hit(projection-half,rel.add(dir.scale(projection+half+EXIT_CLEARANCE+Math.min(MAX_OVERSHOOT,remaining))));
    }

    private static void checkCrossing(ServerPlayer p,Traveller s,Vec3 eye,int now) {
        Vec3 step=eye.subtract(s.last);
        if (s.waiting!=null) {
            var pending=s.waiting;
            var offset=eye.subtract(pending.mouth().center());
            // A single fast step can cross the entire sphere before the exit has loaded.
            // Keep that crossing close to the far face only while the player isn't backing out.
            boolean outside=offset.lengthSqr()>R*R;
            if (!s.mouths.contains(pending.mouth()) || step.dot(pending.direction())<-.01
                    || (outside && (offset.dot(pending.direction())<=0 || offset.lengthSqr()>(R+3)*(R+3)))) {
                s.waiting=null;
            } else if (now-pending.started()>=(outside ? SWEEP_WAIT_TICKS : INSIDE_WAIT_TICKS)) {
                s.waiting=null;
                SpatialDistorterItem.info(p,"timeout");
                return;
            }
        }
        if (s.waiting==null) {
            if (step.lengthSqr()<1.e-10 || step.lengthSqr()>144) return;
            double earliest=Double.POSITIVE_INFINITY;
            for (Mouth m:s.mouths) {
                if (m.to()==null) continue;
                var hit=intersect(s.last,eye,m.center());
                if (hit!=null && hit.distance()<earliest) {
                    earliest=hit.distance();
                    s.waiting=new Pending(m,hit.exit(),step.normalize(),now);
                }
            }
        }
        if (s.waiting==null) return;
        var pending=s.waiting;
        Mouth m=pending.mouth();
        var target=p.server.getLevel(m.to().dimension());
        if (target==null || !target.isInWorldBounds(m.to().pos()) || !target.getWorldBorder().isWithinBounds(m.to().pos())) {
            s.waiting=null;
            SpatialDistorterItem.info(p,"blocked");
            return;
        }
        if (!ready(target,m.to().pos(),p)) {
            if ((now-pending.started())%20==0) {
                // Even a crossed mouth outside the active camera budget must warm its exit.
                var chunk=new ChunkPos(m.to().pos());
                target.getChunkSource().addRegionTicket(VIEW,chunk,1,chunk);
                SpatialDistorterItem.info(p,"warming");
            }
            return;
        }
        s.waiting=null;
        var center=m.to().pos().getCenter();
        Vec3 feet=center.add(pending.exit()).subtract(0,p.getEyeHeight(),0);
        // A steep downward approach cannot deposit a player beneath the supporting block.
        double floor=center.y-R;
        if (feet.y<floor || p.onGround()) feet=new Vec3(feet.x,floor,feet.z);
        if (!safeExit(target,p,feet,floor)) {
            feet=new Vec3(center.x,floor,center.z);
            if (!safeExit(target,p,feet,floor)) { SpatialDistorterItem.info(p,"blocked"); return; }
        }
        travel(p,m,feet,target,s.stream);
    }

    private static boolean ready(ServerLevel level, BlockPos center, ServerPlayer p) {
        // Include the player's width, capped overshoot and the adjacent blocks read by collision checks.
        int radius=(int)Math.floor(.5+R+EXIT_CLEARANCE+MAX_OVERSHOOT+p.getBbWidth()/2+1.0001);
        if (radius>16) return false;
        for (int x=(center.getX()-radius)>>4;x<=(center.getX()+radius)>>4;x++)
            for (int z=(center.getZ()-radius)>>4;z<=(center.getZ()+radius)>>4;z++)
                if (level.getChunkSource().getChunkNow(x,z)==null) return false;
        return true;
    }

    private static boolean safeExit(ServerLevel target, ServerPlayer p, Vec3 feet, double floor) {
        var box=p.getBoundingBox().move(feet.subtract(p.position())).deflate(.0001);
        var border=target.getWorldBorder();
        if (box.minY<target.getMinBuildHeight() || box.maxY>target.getMaxBuildHeight()
                || box.minX<border.getMinX() || box.maxX>border.getMaxX()
                || box.minZ<border.getMinZ() || box.maxZ>border.getMaxZ()
                || !target.noCollision(p,box) || target.containsAnyLiquid(box)) return false;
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
