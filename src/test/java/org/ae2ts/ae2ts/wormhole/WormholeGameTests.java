package org.ae2ts.ae2ts.wormhole;

import Item.ModItem;
import appeng.core.definitions.AEItems;
import io.netty.buffer.Unpooled;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.GameTestPlayers;
import org.ae2ts.ae2ts.entity.LargeDrop;

@GameTestHolder("ae2ts")
@PrefixGameTestTemplate(false)
public final class WormholeGameTests {
    @GameTest(template="empty",batch="wormholeGraphics",timeoutTicks=160)
    public static void cableAndFenceSnapshot(GameTestHelper h) {
        var world=h.getLevel();
        var center=h.absolutePos(new BlockPos(2,18,4));
        var dest=GlobalPos.of(world.dimension(),center);
        for (int x=-1;x<=1;x++) for(int z=-1;z<=1;z++)
            world.getChunk((center.getX()>>4)+x,(center.getZ()>>4)+z);
        var cable=center.south(3);
        var item=appeng.core.definitions.AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.PINK);
        for (int x=-1;x<=1;x++) appeng.api.parts.PartHelper.setPart(world,cable.offset(x,0,0),null,null,item);
        var fence=center.north(3);
        for (int x=-1;x<=1;x++) world.setBlockAndUpdate(fence.offset(x,0,0),Blocks.OAK_FENCE.defaultBlockState()
                .setValue(net.minecraft.world.level.block.FenceBlock.WEST,x>-1)
                .setValue(net.minecraft.world.level.block.FenceBlock.EAST,x<1));
        world.setBlockAndUpdate(center.east(3),Blocks.SEA_LANTERN.defaultBlockState());
        h.runAfterDelay(28,()->{
            var view=WormholeView.capture(world,dest);
            h.assertTrue(view!=null && view.cables().size()==3,"All three cable cores captured");
            var buf=new RegistryFriendlyByteBuf(Unpooled.buffer(),world.registryAccess());
            WormholeView sample;
            try {
                WormholeView.CODEC.encode(buf,view);
                sample=WormholeView.CODEC.decode(buf);
                h.assertTrue(!buf.isReadable() && view.sameAs(sample),"Cable and lighting payload roundtrips");
            } finally {buf.release();}
            var pos=cable.getCenter();
            var front=pos.add(0,0,-1);
            var ray=new WormholeLens.Ray(null,0,front,new Vec3(0,0,1),2);
            var player=GameTestPlayers.create(h);
            var hit=ray.pick(sample,player);
            h.assertTrue(hit!=null && hit.getBlockPos().equals(cable) && Math.abs(hit.getLocation().z-pos.z+.125)<.001,
                    "Glass cable has a quarter-block diameter in snapshots");
            h.assertTrue(new WormholeLens.Ray(null,0,front.add(0,.3,0),ray.direction(),2).pick(sample,player)==null,
                    "Above the cable remains empty");
            int size=WormholeView.SIZE, mid=view.cells().length/2;
            int bits=sample.cables().get(mid+3*size);
            h.assertTrue(WormholeCable.color(bits)==appeng.api.util.AEColor.PINK
                    && WormholeCable.branch(bits,Direction.EAST)==appeng.api.util.AECableType.GLASS
                    && WormholeCable.branch(bits,Direction.WEST)==appeng.api.util.AECableType.GLASS,
                    "Cable dye and actual grid connections preserved");
            var rails=sample.getBlockState(fence);
            h.assertTrue(rails.getValue(net.minecraft.world.level.block.FenceBlock.WEST)
                    && rails.getValue(net.minecraft.world.level.block.FenceBlock.EAST),"Fence rail connections retained");
            int light=sample.cells()[mid+3];
            h.assertTrue(((light>>>4)&15)==15 && (light&15)==world.getBrightness(net.minecraft.world.level.LightLayer.SKY,center.east(3)),
                    "Block emission and sky stored independently");
            world.removeBlock(cable.east(),false);
            h.runAfterDelay(6,()->{
                var edited=WormholeView.capture(world,dest,view);
                h.assertTrue(edited!=view && WormholeCable.branch(edited.cables().get(mid+3*size),Direction.EAST)
                        ==appeng.api.util.AECableType.NONE && view.cables().get(mid+3*size)==bits,"Reconnect without mutating sent views");
                for (int x=-1;x<=1;x++) {
                    world.removeBlock(cable.offset(x,0,0),false);
                    world.removeBlock(fence.offset(x,0,0),false);
                }
                world.removeBlock(center.east(3),false);
                h.succeed();
            });
        });
    }

    @GameTest(template="empty")
    public static void restoreWormholes(GameTestHelper h) {
        var world=h.getLevel();
        var data=new WormholeData();
        var owner=UUID.randomUUID();
        var pos=new BlockPos(48015,150,-48001);
        var a=GlobalPos.of(Level.OVERWORLD,pos);
        var b=GlobalPos.of(Level.NETHER,pos);
        var pair=data.place(owner,data.place(owner,null,a),b);
        var open=data.place(owner,null,GlobalPos.of(Level.OVERWORLD,pos.east(32)));
        var saved=data.save(new CompoundTag(),world.registryAccess());
        var entries=saved.getList("Links",Tag.TAG_COMPOUND);
        var valid=entries.getCompound(0).contains("B") ? entries.getCompound(0) : entries.getCompound(1);
        var broken=valid.copy();
        broken.putUUID("Id",UUID.randomUUID());
        broken.putLong("APos",pos.south(16).asLong());
        broken.remove("BPos");
        entries.add(broken);
        var missing=broken.copy();
        missing.putUUID("Id",UUID.randomUUID());
        missing.remove("B");
        missing.remove("A");
        entries.add(missing);
        var conflict=valid.copy();
        conflict.putUUID("Id",UUID.randomUUID());
        conflict.putLong("APos",pos.north(16).asLong());
        entries.add(conflict);
        var overlap=valid.copy();
        overlap.putUUID("Id",UUID.randomUUID());
        overlap.putLong("APos",pos.west(12).asLong());
        overlap.putString("B","minecraft:overworld");
        overlap.putLong("BPos",pos.west(10).asLong());
        entries.add(overlap);
        entries.add(valid.copy());
        var restored=WormholeData.load(saved,world.registryAccess());
        h.assertTrue(pair.equals(restored.find(pair.id())) && open.equals(restored.find(open.id()))
                && restored.save(new CompoundTag(),world.registryAccess()).getList("Links",Tag.TAG_COMPOUND).size()==2,
                "keep valid cross-dimensional and pending records only");
        h.assertTrue(restored.nearby(b.dimension(),pos.getCenter(),1).size()==1
                && restored.nearby(a.dimension(),pos.getCenter(),1).getFirst().to().equals(b),
                "no conflicting endpoints in either index");
        h.assertTrue(world.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4)==null,
                "rebuilding the index does not force terrain loads");
        restored.remove(pair);
        h.assertTrue(!restored.overlaps(a) && !restored.overlaps(b) && restored.overlaps(open.first()),
                "removal after recovery affects only the correct link");
        h.succeed();
    }

    @GameTest(template="empty",batch="cold_wormhole",timeoutTicks=120)
    public static void coldExit(GameTestHelper h) {
        var world=h.getLevel();
        var p=GameTestPlayers.create(h);
        var retreat=GameTestPlayers.create(h);
        var data=new WormholeData();
        var a=h.absolutePos(new BlockPos(2,40,3));
        var b=new BlockPos(32015,170,-32001);
        floor(world,a);
        var source=GlobalPos.of(world.dimension(),a.above(2));
        var dest=GlobalPos.of(world.dimension(),b.above(2));
        var link=data.place(p.getUUID(),data.place(p.getUUID(),null,source),dest);
        var from=a.getBottomCenter().add(0,1,-2.5);
        var back=from.add(.7,0,1.4);
        p.setPos(from);
        retreat.setPos(from.add(.7,0,0));
        data.travel.update(p.server,data);
        p.setPos(from.add(0,0,5));
        retreat.setPos(back);
        data.travel.update(p.server,data);
        h.assertTrue(p.getX()==from.x && world.getChunkSource().getChunkNow(b.getX()>>4,b.getZ()>>4)==null,
                "fast sweep waits without synchronously loading an exit");
        retreat.setPos(back.add(0,0,-.12));
        data.travel.update(p.server,data);
        // Control the tick at which the test world supplies an intact landing. GameTestServer
        // runs ticks without sleeping, so terrain generation speed is tested independently below.
        h.runAfterDelay(2,()->{
            try {
                floor(world,b);
                data.travel.update(p.server,data);
                h.assertTrue(Math.abs(p.getX()-b.getX()-.5)<.001 && p.getZ()>b.getZ()+.5,
                        "a full sweep survives cold loading at a four-chunk corner");
                h.assertTrue(Math.abs(retreat.getX()-back.x)<.001,"backing up inside cancels a waiting transfer");
                data.travel.update(p.server,data);
                h.assertTrue(p.getX()>32000,"no duplicate transfer on next update");
                h.succeed();
            } finally {
                data.remove(link);
                p.server.getPlayerList().remove(p);
                p.server.getPlayerList().remove(retreat);
            }
        });
    }

    @GameTest(template="empty",batch="wormhole_wait",timeoutTicks=150)
    public static void boundedCrossingWait(GameTestHelper h) {
        var world=h.getLevel();
        var p=GameTestPlayers.create(h);
        var fast=GameTestPlayers.create(h);
        var data=new WormholeData();
        var a=h.absolutePos(new BlockPos(2,64,3));
        var b=new BlockPos(24015,170,24015);
        floor(world,a);
        var first=data.place(p.getUUID(),null,GlobalPos.of(world.dimension(),a.above(2)));
        var link=data.place(p.getUUID(),first,GlobalPos.of(world.dimension(),b.above(2)));
        var from=a.getBottomCenter().add(0,1,-2.5);
        var inside=from.add(.5,0,1.5);
        var past=from.add(0,0,5);
        // Replay the same pending movements with the landing supplied at two different times.
        var late=new WormholeTravel();
        p.setPos(from.add(.5,0,0));
        fast.setPos(from);
        data.travel.update(p.server,data);
        late.update(p.server,data);
        p.setPos(inside);
        fast.setPos(past);
        data.travel.update(p.server,data);
        late.update(p.server,data);
        h.runAfterDelay(50,()->{
            floor(world,b);
            p.setPos(inside);
            fast.setPos(past);
            data.travel.update(p.server,data);
            h.assertTrue(Math.abs(p.getX()-b.getX()-1)<.001 && Math.abs(fast.getX()-past.x)<.001,
                    "after 50 ticks only the player still in the entrance travels");
        });
        h.runAfterDelay(102,()->{
            try {
                floor(world,b);
                p.setPos(inside);
                fast.setPos(past);
                late.update(p.server,data);
                h.assertTrue(Math.abs(p.getX()-inside.x)<.001 && Math.abs(fast.getX()-past.x)<.001,
                        "expired transfers never fire even if an exit is now safe");
                h.succeed();
            } finally {
                data.remove(link);
                p.server.getPlayerList().remove(p);
                p.server.getPlayerList().remove(fast);
            }
        });
    }

    @GameTest(template="empty",batch="wormhole_tickets",timeoutTicks=1500)
    public static void warmExitWithoutForcedLoads(GameTestHelper h) {
        var world=h.getLevel();
        var p=GameTestPlayers.create(h);
        var data=WormholeData.get(p.server);
        var a=h.absolutePos(new BlockPos(2,52,3));
        var b=new BlockPos(-16001,170,16015);
        floor(world,a);
        var source=GlobalPos.of(world.dimension(),a.above(2));
        var dest=GlobalPos.of(world.dimension(),b.above(2));
        var link=data.place(p.getUUID(),data.place(p.getUUID(),null,source),dest);
        var from=a.getBottomCenter().add(0,1,-2.5);
        p.setPos(from);
        data.travel.update(p.server,data);
        h.assertTrue(world.getChunkSource().getChunkNow(b.getX()>>4,b.getZ()>>4)==null,
                "new connection does not synchronously generate a distant chunk");
        int start=p.server.getTickCount();
        long started=System.nanoTime();
        h.onEachTick(()->{
            if (WormholeView.capture(world,dest)==null) return;
            try {
                com.mojang.logging.LogUtils.getLogger().info("Wormhole 3x3 exit chunks ready after {} test ticks ({} ms)",
                        p.server.getTickCount()-start,(System.nanoTime()-started)/1_000_000);
                floor(world,b);
                p.setPos(from.add(0,0,5));
                data.travel.update(p.server,data);
                h.assertTrue(Math.abs(p.getX()-b.getX()-.5)<.001,"ticket warmed an actual corner exit for a fast crossing");
                h.succeed();
            } finally {
                data.remove(link);
                p.server.getPlayerList().remove(p);
            }
        });
    }

    @GameTest(template="empty", timeoutTicks=150)
    public static void singularityToss(GameTestHelper h) {
        var world=h.getLevel();
        var p=GameTestPlayers.create(h);
        var data=WormholeData.get(p.server);
        var a=h.absolutePos(new BlockPos(2,30,3));
        floor(world,a);
        var here=GlobalPos.of(world.dimension(),a.above(2));
        var there=GlobalPos.of(Level.NETHER,new BlockPos(183,85,396));
        var link=data.place(p.getUUID(),data.place(p.getUUID(),null,there),here);
        p.setGameMode(GameType.SURVIVAL);
        var start=a.getBottomCenter().add(0,1,-2.5);
        p.setPos(start);
        p.setXRot(0);p.setYRot(0);
        var guest=GameTestPlayers.create(h);
        try {
            guest.setGameMode(GameType.SURVIVAL);
            guest.setPos(start.add(1,0,0));
            var denied=guest.drop(AEItems.SINGULARITY.stack(),false);
            denied.setPos(here.pos().getCenter());
            var wrong=p.drop(AEItems.QUANTUM_ENTANGLED_SINGULARITY.stack(),false);
            wrong.setPos(here.pos().getCenter());
            var miss=p.drop(AEItems.SINGULARITY.stack(),false);
            miss.setPos(here.pos().getCenter().add(1.4,0,1.4));
            data.travel.update(p.server,data);
            h.assertTrue(data.find(link.id())!=null && denied.isAlive() && wrong.isAlive() && miss.isAlive(),
                    "guest, entangled singularity and corner outside sphere do not close or consume");
            denied.discard();wrong.discard();miss.discard();
        } finally {
            p.server.getPlayerList().remove(guest);
        }
        p.setItemInHand(InteractionHand.MAIN_HAND,AEItems.SINGULARITY.stack(5));
        h.assertTrue(p.drop(true),"ordinary player stack toss");
        var drops=world.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                p.getBoundingBox().inflate(1),e->e.isAlive() && e.getItem().is(AEItems.SINGULARITY.asItem()));
        h.assertTrue(drops.size()==1 && data.find(link.id())!=null,"toss alone is not a hit");
        var stack=drops.getFirst();
        h.runAfterDelay(10,()->{
            try {
                h.assertTrue(data.find(link.id())==null && data.nearby(there.dimension(),there.pos().getCenter(),1).isEmpty()
                        && data.nearby(here.dimension(),here.pos().getCenter(),1).isEmpty(),"flight into second endpoint closes both dimensions");
                h.assertTrue(stack.isAlive() && ((LargeDrop)stack).ae2ts$count()==4,"consume one from dropped stack");
                var saved=WormholeData.load(data.save(new CompoundTag(),world.registryAccess()),world.registryAccess());
                h.assertTrue(saved.find(link.id())==null,"closed pair remains removed after reload");
                var next=data.place(p.getUUID(),data.place(p.getUUID(),null,here),there);
                stack.setPos(here.pos().getCenter());
                data.travel.update(p.server,data);
                h.assertTrue(data.find(next.id())!=null && ((LargeDrop)stack).ae2ts$count()==4,"remaining stack cannot close another pair");
                stack.discard();
                var one=p.drop(AEItems.SINGULARITY.stack(),false);
                one.setPos(here.pos().getCenter());
                data.travel.update(p.server,data);
                h.assertTrue(!one.isAlive() && data.find(next.id())==null,"inventory toss at first endpoint consumes final singularity");
                var tool=new ItemStack(ModItem.SPATIAL_DISTORTER.get());
                p.setItemInHand(InteractionHand.MAIN_HAND,tool);
                place(p,a);
                h.assertTrue(!data.nearby(here.dimension(),here.pos().getCenter(),1).isEmpty(),"pending endpoint placed");
                var pile=p.drop(AEItems.SINGULARITY.stack(),false);
                pile.setPos(here.pos().getCenter());
                ((LargeDrop)pile).ae2ts$count(4096);
                data.travel.update(p.server,data);
                h.assertTrue(data.nearby(here.dimension(),here.pos().getCenter(),1).isEmpty()
                        && ((LargeDrop)pile).ae2ts$count()==4095
                        && !tool.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                                net.minecraft.world.item.component.CustomData.EMPTY).contains("ae2ts:open_wormhole"),
                        "pending endpoint cleared and large drop preserved");
                pile.discard();
                h.succeed();
            } finally {
                data.remove(link);
                p.server.getPlayerList().remove(p);
            }
        });
    }

    @GameTest(template="empty", timeoutTicks=300)
    public static void throughLens(GameTestHelper h) {
        var p=GameTestPlayers.create(h);
        var data=WormholeData.get(p.server);
        var world=h.getLevel();
        var a=h.absolutePos(new BlockPos(2,18,4));
        var b=a.east(22);
        var entrance=GlobalPos.of(world.dimension(),a.above(2));
        var exit=GlobalPos.of(world.dimension(),b.above(2));
        var pair=data.place(p.getUUID(),data.place(p.getUUID(),null,entrance),exit);
        try {
            // Even if the server switches a tick earlier than the interpolated
            // camera, the last view should line up with the exit, including strafe.
            var forward=new Vec3(0,0,1);
            for (double side : new double[]{-.65,0,.65}) {
                double half=Math.sqrt(WormholeData.RADIUS*WormholeData.RADIUS-side*side-.12*.12);
                var lastEye=entrance.pos().getCenter().add(side,.12,-half-.23);
                var sight=WormholeLens.project(new WormholeNetwork.Opening(entrance,exit),lastEye,forward,4.5);
                var onExit=exit.pos().getCenter().add(side,.12,half);
                h.assertTrue(sight!=null && sight.direction().distanceTo(forward)<1e-6
                        && sight.origin().distanceTo(onExit)<.15 && sight.origin().z<=onExit.z,
                        "walking view follows the exit chord before transfer");
                var atSurface=WormholeLens.camera(new Vec3(-side,-.12,half),forward);
                h.assertTrue(atSurface.distanceTo(new Vec3(side,.12,half))<1e-6,"exact off-center surface alignment");
                for (int sign : new int[]{-1,1}) {
                    var vertical=WormholeLens.camera(new Vec3(-side,sign*half,-.12),new Vec3(0,sign,0));
                    h.assertTrue(vertical.distanceTo(new Vec3(side,sign*half,.12))<1e-6,"vertical approach retains lateral offset");
                }
            }
            floor(world,a);floor(world,b);
            for(int dx=-1;dx<=1;dx++) for(int dz=-1;dz<=1;dz++) world.getChunk((b.getX()>>4)+dx,(b.getZ()>>4)+dz);
            var pos=b.above(2).south(3);
            var before=a.getBottomCenter().add(0,1,-2.8);
            p.setGameMode(GameType.SURVIVAL);
            p.setPos(before);p.setXRot(0);p.setYRot(0);p.setOnGround(true);
            p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            var barrel=Blocks.BARREL.defaultBlockState();
            world.setBlock(pos,barrel,3);
            var open=new WormholeNetwork.Act(entrance.pos(),pos,net.minecraft.world.level.block.Block.getId(barrel),false);
            var shield=a.above(2).north(2);
            world.setBlock(shield,Blocks.STONE.defaultBlockState(),3);
            WormholeInteraction.handle(p,open);
            h.assertTrue(p.containerMenu==p.inventoryMenu,"wall blocks remote use");
            world.removeBlock(shield,false);
            p.tickCount+=5;
            WormholeInteraction.handle(p,new WormholeNetwork.Act(entrance.pos(),pos.east(),open.stateId(),false));
            h.assertTrue(p.containerMenu==p.inventoryMenu,"client cannot pick an arbitrary block");
            p.tickCount+=5;
            WormholeInteraction.handle(p,open);
            h.assertTrue(p.containerMenu instanceof net.minecraft.world.inventory.ChestMenu,"remote barrel opens");
            h.assertTrue(p.position().equals(before) && p.getYRot()==0 && p.getXRot()==0 && p.level()==world,"pose restored");
            var menu=p.containerMenu;
            h.assertTrue(!menu.stillValid(p) && WormholeInteraction.inMenu(menu,p,()->menu.stillValid(p)),"validity scoped to link");
            menu.setCarried(new ItemStack(net.minecraft.world.item.Items.EMERALD,3));
            menu.clicked(0,0,net.minecraft.world.inventory.ClickType.PICKUP,p);
            h.assertTrue(((net.minecraft.world.Container)world.getBlockEntity(pos)).getItem(0).getCount()==3,"stack arrives once");
            p.setPos(before.add(0,0,-8));
            h.assertTrue(!WormholeInteraction.inMenu(menu,p,()->menu.stillValid(p)),"walking away revokes access");
            p.setPos(before);
            p.closeContainer();
            var stone=Blocks.STONE.defaultBlockState();
            world.setBlock(pos,stone,3);
            p.tickCount+=5;
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Blocks.DIRT,2));
            WormholeInteraction.handle(p,new WormholeNetwork.Act(entrance.pos(),pos,net.minecraft.world.level.block.Block.getId(stone),false));
            var placed=pos.north();
            h.assertTrue(world.getBlockState(placed).is(Blocks.DIRT) && p.getMainHandItem().getCount()==1,"place on front face, consume one");
            p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            var dig=new WormholeNetwork.Act(entrance.pos(),placed,net.minecraft.world.level.block.Block.getId(Blocks.DIRT.defaultBlockState()),true);
            p.tickCount+=5;
            for(int i=0;i<50;i++)WormholeInteraction.handle(p,dig);
            h.assertTrue(world.getBlockState(placed).is(Blocks.DIRT),"spam cannot insta-break");
            int ticks=(int)Math.ceil(1.0/Blocks.DIRT.defaultBlockState().getDestroyProgress(p,world,placed));
            h.assertTrue(ticks>1 && ticks<100,"sensible break time");
            for(int i=0;i<ticks+3;i++) { p.tickCount++; WormholeInteraction.handle(p,dig); }
            h.assertTrue(world.getBlockState(placed).isAir() && world.getBlockState(pos).is(Blocks.STONE),"normal survival mining and stale state protection");
            p.tickCount+=6;
            WormholeInteraction.handle(p,open);
            h.assertTrue(p.containerMenu==p.inventoryMenu,"stale barrel click after replacement rejected");
            world.removeBlock(pos,false);
            var side=pos.west();
            world.setBlock(side,barrel,3);
            // The curved ray, unlike a straight one, can see the barrel to the right of the axis.
            p.setYRot(14);
            var look=p.getLookAngle();
            var lens=WormholeLens.project(new WormholeNetwork.Opening(entrance,exit),p.getEyePosition(),look,4.5);
            var hit=lens.pick(world,p);
            h.assertTrue(hit!=null && hit.getBlockPos().equals(side),"off-axis lens targets adjacent barrel");
            p.tickCount+=5;
            WormholeInteraction.handle(p,new WormholeNetwork.Act(entrance.pos(),side,open.stateId(),false));
            var other=p.containerMenu;
            h.assertTrue(other instanceof net.minecraft.world.inventory.ChestMenu,"oblique remote use");
            data.remove(pair);
            h.assertTrue(!WormholeInteraction.inMenu(other,p,()->true),"removed link revokes the remote menu");
            p.closeContainer();
            h.succeed();
        } finally {
            data.remove(pair);
            p.server.getPlayerList().remove(p);
        }
    }
    private static void floor(ServerLevel world,BlockPos base) {
        for (var pos:BlockPos.betweenClosed(base.offset(-3,0,-3),base.offset(3,3,3)))
            world.setBlock(pos,pos.getY()==base.getY()?Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState(),2);
    }
    private static void place(ServerPlayer p,BlockPos pos) {
        p.setPos(pos.getBottomCenter().add(0,1,-2.7));
        var click=new UseOnContext(p,InteractionHand.MAIN_HAND,new BlockHitResult(pos.getCenter().add(0,.5,0),Direction.UP,pos,false));
        p.getMainHandItem().useOn(click);
    }

    @GameTest(template="empty", timeoutTicks=300)
    public static void spatialDistorter(GameTestHelper h) {
        ServerLevel world=h.getLevel();
        var p=GameTestPlayers.create(h);
        try {
            var a=h.absolutePos(new BlockPos(3,8,3));
            var b=a.east(10);
            floor(world,a); floor(world,b);
            p.setGameMode(GameType.CREATIVE);
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItem.SPATIAL_DISTORTER.get()));
            var data=WormholeData.get(p.server);
            place(p,a);
            var first=data.nearby(world.dimension(),a.above(2).getCenter(),1);
            h.assertTrue(first.size()==1&&first.getFirst().to()==null,"one unpaired mouth");
            place(p,a);
            world.setBlock(b.above(2),Blocks.GLASS.defaultBlockState(),2);
            place(p,b);
            h.assertTrue(data.nearby(world.dimension(),b.above(2).getCenter(),1).isEmpty(),"overlap/obstruction rejection");
            world.removeBlock(b.above(2),false);
            world.setBlock(a.above(2),Blocks.GLASS.defaultBlockState(),2);
            place(p,b);
            h.assertTrue(first.getFirst().link().equals(data.find(first.getFirst().link().id())),
                    "first end blocked after placement stays pending");
            world.removeBlock(a.above(2),false);
            world.removeBlock(a,false);
            place(p,b);
            h.assertTrue(data.nearby(world.dimension(),b.above(2).getCenter(),1).isEmpty(),
                    "missing support under original end prevents pairing");
            world.setBlock(a,Blocks.STONE.defaultBlockState(),2);
            place(p,b);
            var ga=GlobalPos.of(world.dimension(),a.above(2));
            var gb=GlobalPos.of(world.dimension(),b.above(2));
            var reloaded=WormholeData.load(data.save(new CompoundTag(),world.registryAccess()),world.registryAccess());
            h.assertTrue(gb.equals(reloaded.nearby(world.dimension(),ga.pos().getCenter(),1).getFirst().to())
                    && ga.equals(reloaded.nearby(world.dimension(),gb.pos().getCenter(),1).getFirst().to()),"two ends saved atomically");
            for (int dx=-1;dx<=1;dx++) for (int dz=-1;dz<=1;dz++) world.getChunk((b.getX()>>4)+dx,(b.getZ()>>4)+dz);
            var snap=WormholeView.capture(world,gb);
            h.assertTrue(snap!=null,"remote chunks ready");
            h.assertTrue(WormholeView.capture(world,gb,snap)==snap,"unchanged terrain reuses the published snapshot");
            var buf=new RegistryFriendlyByteBuf(Unpooled.buffer(),world.registryAccess());
            try {
                WormholeView.CODEC.encode(buf,snap);
                h.assertTrue(snap.sameAs(WormholeView.CODEC.decode(buf)) && !buf.isReadable(),"terrain payload roundtrip");
            } finally {buf.release();}
            world.setBlock(b.south(3).above(),Blocks.DIAMOND_BLOCK.defaultBlockState(),2);
            var edited=WormholeView.capture(world,gb,snap);
            h.assertTrue(!snap.sameAs(edited) && edited.getBlockState(b.south(3).above()).is(Blocks.DIAMOND_BLOCK)
                    && snap.getBlockState(b.south(3).above()).isAir(),"edits produce a new frame without mutating the old one");
            var from=a.getBottomCenter().add(.2,1,-1.7);
            p.setPos(from);p.setYRot(37);p.setXRot(8);
            data.travel.update(p.server,data);
            p.setDeltaMovement(.01,0,.2);
            p.setPos(from.add(0,0,.4));
            data.travel.update(p.server,data);
            h.assertTrue(p.getX()==from.x+10 && p.getZ()>b.getZ()+.5 && p.getY()==from.y,
                    "travel through and preserve lateral/vertical offsets: "+p.position());
            h.assertTrue(p.getYRot()==37 && p.getXRot()==8 && p.getDeltaMovement().z==.2,"orientation and momentum");
            var arrived=p.position();
            data.travel.update(p.server,data);
            h.assertTrue(p.position().equals(arrived),"no ping pong");
            p.setPos(arrived.add(0,0,-.51));
            data.travel.update(p.server,data);
            h.assertTrue(Math.abs(p.getX()-from.x)<.0001 && p.getZ()<a.getZ()+.5,"immediate reverse");
            var guest=GameTestPlayers.create(h);
            try {
                guest.setGameMode(GameType.SURVIVAL);
                guest.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItem.SPATIAL_DISTORTER.get()));
                guest.setShiftKeyDown(true);
                place(guest,a);
                h.assertTrue(data.nearby(world.dimension(),ga.pos().getCenter(),14).size()==2,"guest cannot close pair");
                guest.setShiftKeyDown(false);
                guest.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                guest.setPos(from.add(-.8,0,0));
                data.travel.update(p.server,data);
                guest.setPos(from.add(-.8,0,.55));
                data.travel.update(p.server,data);
                h.assertTrue(guest.getX()>b.getX()-1 && guest.getZ()>b.getZ()+.5,"second player walks through empty-handed");
                h.assertTrue(Math.abs(p.getX()-from.x)<.0001,"first player remains in place");
            } finally {
                p.server.getPlayerList().remove(guest);
            }
            for(var pos:BlockPos.betweenClosed(b.offset(-2,1,-2),b.offset(2,2,2))) world.setBlock(pos,Blocks.STONE.defaultBlockState(),2);
            p.setPos(from.add(0,0,.5));
            data.travel.update(p.server,data);
            h.assertTrue(Math.abs(p.getX()-from.x)<.0001,"blocked arrival does not move player into wall");
            var fast=WormholeTravel.crossing(new Vec3(0,0,-4),new Vec3(0,0,4),Vec3.ZERO);
            h.assertTrue(fast!=null && fast.z>1.5 && fast.z<2,"fast sweep exits near the sphere, not beyond a wall");
            h.assertTrue(WormholeTravel.crossing(new Vec3(0,0,-20),new Vec3(0,0,4),Vec3.ZERO)==null,"ignore unrelated long jumps");
            h.assertTrue(WormholeTravel.crossing(new Vec3(1.6,0,-4),new Vec3(1.6,0,4),Vec3.ZERO)==null,"near miss");
            floor(world,b);
            for (var pos:BlockPos.betweenClosed(b.offset(-2,0,-2),b.offset(2,0,2))) world.removeBlock(pos,false);
            p.setPos(from);
            p.setOnGround(false);
            p.getAbilities().flying=false;
            data.travel.update(p.server,data);
            p.setPos(from.add(0,.1,.5));
            data.travel.update(p.server,data);
            h.assertTrue(Math.abs(p.getX()-from.x)<.0001,"jumping into the gate cannot land over a hole");
            p.setShiftKeyDown(true);
            place(p,a);
            h.assertTrue(data.nearby(world.dimension(),ga.pos().getCenter(),14).isEmpty(),"both endpoints removed");
            h.succeed();
        } finally {
            p.server.getPlayerList().remove(p);
        }
    }
}
